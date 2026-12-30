package com.example.tvsmart.player

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer

/**
 * Mantiene la reproducción fluida y estable frente a fluctuaciones de red e IPTV:
 * - Reintenta tras un error real de red con espera progresiva.
 * - En TV en vivo, evita reconexiones forzadas cuando la reproducción está activa para prevenir cortes.
 * - Si el búfer se detiene por completo durante un largo periodo en red débil, reconecta suavemente.
 * - Si el directo HLS queda fuera de la ventana (BEHIND_LIVE_WINDOW) salta al punto en vivo.
 */
@OptIn(UnstableApi::class)
class PlayerRecovery(
    private val player: ExoPlayer,
    private val isLive: () -> Boolean,
    private val onStatus: (String) -> Unit = {},
    private val onGiveUp: (() -> Unit)? = null
) : Player.Listener {

    private val handler = Handler(Looper.getMainLooper())

    var currentUrl: String? = null
        private set
    private var retryCount = 0
    private var bufferingSince = 0L
    private var lastKnownPosition = 0L
    private var pendingRetry: Runnable? = null
    private var watching = false
    private var released = false

    private val watchdog = object : Runnable {
        override fun run() {
            if (released || !watching) return
            checkForStall()
            handler.postDelayed(this, WATCHDOG_INTERVAL_MS)
        }
    }

    init {
        player.addListener(this)
    }

    /** Carga y reproduce [url]. [startPositionMs] permite reanudar películas/episodios. */
    fun play(url: String, startPositionMs: Long = 0L) {
        if (released || url.isBlank()) return
        cancelPendingRetry()
        retryCount = 0
        currentUrl = url
        lastKnownPosition = startPositionMs
        bufferingSince = 0L
        load(url, startPositionMs)
        resume()
    }

    /** Detiene la reproducción actual (libera la red y el decodificador). */
    fun stop() {
        cancelPendingRetry()
        currentUrl = null
        player.stop()
        player.clearMediaItems()
    }

    /** Reintenta ahora mismo (por ejemplo, cuando vuelve la conexión a Internet). */
    fun retryNow() {
        val url = currentUrl ?: return
        if (player.playbackState == Player.STATE_IDLE || player.playerError != null) {
            cancelPendingRetry()
            retryCount = 0
            load(url, if (isLive()) 0L else lastKnownPosition)
        }
    }

    /** Activa el vigilante de bloqueos (llamar en onResume). */
    fun resume() {
        if (released || watching) return
        watching = true
        bufferingSince = 0L
        handler.postDelayed(watchdog, WATCHDOG_INTERVAL_MS)
    }

    /** Pausa el vigilante y cancela reintentos pendientes (llamar en onPause). */
    fun pause() {
        watching = false
        handler.removeCallbacks(watchdog)
        cancelPendingRetry()
    }

    fun release() {
        released = true
        pause()
        cancelPendingRetry()
        handler.removeCallbacksAndMessages(null)
        player.removeListener(this)
    }

    // ---------------------------------------------------------------------------------------

    override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState == Player.STATE_READY) {
            retryCount = 0
            bufferingSince = 0L
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        if (released) return
        if (!isLive()) {
            val pos = player.currentPosition
            if (pos > 0) lastKnownPosition = pos
        }
        if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
            player.seekToDefaultPosition()
            player.prepare()
            return
        }
        scheduleRetry()
    }

    private fun scheduleRetry() {
        val url = currentUrl ?: return
        if (pendingRetry != null) return
        val live = isLive()
        retryCount++

        val maxRetries = if (live) MAX_LIVE_RETRIES else MAX_VOD_RETRIES
        if (retryCount > maxRetries) {
            onStatus(if (live) "Canal no disponible" else "No se pudo reproducir el contenido")
            onGiveUp?.invoke()
            return
        }

        val delay = (1_000L shl (retryCount - 1).coerceAtMost(4)).coerceAtMost(MAX_BACKOFF_MS)
        onStatus("Reconectando…")

        val task = Runnable {
            pendingRetry = null
            if (released || currentUrl == null) return@Runnable
            load(url, if (live) 0L else lastKnownPosition)
        }
        pendingRetry = task
        handler.postDelayed(task, delay)
    }

    private fun load(url: String, startPositionMs: Long) {
        try {
            val item = MediaItem.fromUri(url)
            if (startPositionMs > 0L) {
                player.setMediaItem(item, startPositionMs)
            } else {
                player.setMediaItem(item)
            }
            player.prepare()
            player.playWhenReady = true
            bufferingSince = 0L
        } catch (_: Throwable) {
            scheduleRetry()
        }
    }

    private fun checkForStall() {
        if (currentUrl == null || pendingRetry != null) {
            bufferingSince = 0L
            return
        }
        val now = SystemClock.elapsedRealtime()
        val state = player.playbackState

        // Únicamente si lleva STATE_BUFFERING prolongado (sin red por más de 45s) se reconecta.
        // Nunca interrumpe la reproducción cuando el estado es STATE_READY o el vídeo está sonando.
        if (state == Player.STATE_BUFFERING && player.playWhenReady) {
            val timeout = if (isLive()) LIVE_STALL_TIMEOUT_MS else VOD_STALL_TIMEOUT_MS
            if (bufferingSince == 0L) {
                bufferingSince = now
            } else if (now - bufferingSince > timeout) {
                forceReconnect()
            }
        } else {
            bufferingSince = 0L
        }
    }

    private fun forceReconnect() {
        bufferingSince = 0L
        if (!isLive()) {
            val pos = player.currentPosition
            if (pos > 0) lastKnownPosition = pos
        }
        player.stop()
        scheduleRetry()
    }

    private fun cancelPendingRetry() {
        pendingRetry?.let { handler.removeCallbacks(it) }
        pendingRetry = null
    }

    companion object {
        private const val WATCHDOG_INTERVAL_MS = 3_000L
        private const val LIVE_STALL_TIMEOUT_MS = 45_000L
        private const val VOD_STALL_TIMEOUT_MS = 45_000L
        private const val MAX_BACKOFF_MS = 10_000L
        private const val MAX_VOD_RETRIES = 5
        private const val MAX_LIVE_RETRIES = 10
    }
}
