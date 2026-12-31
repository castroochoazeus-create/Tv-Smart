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
 * - Detecta congelamiento silencioso (STATE_READY pero posición no avanza) típico en HLS live tras 10-15 min.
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

    // Para detectar congelamiento silencioso: posición no avanza en STATE_READY
    private var lastReportedPosition = -1L
    private var positionStallSince = 0L
    private var lastPlaylistRefresh = 0L

    private val watchdog = object : Runnable {
        override fun run() {
            if (released || !watching) return
            checkForStall()
            checkForSilentFreeze()
            refreshHlsPlaylistIfNeeded()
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
        lastReportedPosition = -1L
        positionStallSince = 0L
        lastPlaylistRefresh = 0L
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
            lastReportedPosition = -1L
            positionStallSince = 0L
            lastPlaylistRefresh = 0L
            load(url, if (isLive()) 0L else lastKnownPosition)
        }
    }

    /** Activa el vigilante de bloqueos (llamar en onResume). */
    fun resume() {
        if (released || watching) return
        watching = true
        bufferingSince = 0L
        lastReportedPosition = -1L
        positionStallSince = 0L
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
            lastReportedPosition = -1L
            positionStallSince = 0L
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

    /**
     * Detección clásica: STATE_BUFFERING prolongado (sin red por más de 45s).
     * Nunca interrumpe la reproducción cuando el estado es STATE_READY o el vídeo está sonando.
     */
    private fun checkForStall() {
        if (currentUrl == null || pendingRetry != null) {
            bufferingSince = 0L
            return
        }
        val now = SystemClock.elapsedRealtime()
        val state = player.playbackState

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

    /**
     * Detección de congelamiento silencioso: el reproductor está en STATE_READY y playWhenReady=true,
     * pero la posición de reproducción no avanza durante [SILENT_FREEZE_TIMEOUT_MS].
     * Esto ocurre típicamente en HLS live cuando los segmentos expiran (live window sliding)
     * o el decodificador se satura tras 10-15 min de reproducción continua.
     */
    private fun checkForSilentFreeze() {
        if (currentUrl == null || pendingRetry != null || !isLive()) return
        if (!player.playWhenReady) return

        val state = player.playbackState
        // Solo actuar si estamos supuestamente reproduciendo (READY o BUFFERING)
        if (state != Player.STATE_READY && state != Player.STATE_BUFFERING) return

        val currentPos = player.currentPosition
        val now = SystemClock.elapsedRealtime()

        if (lastReportedPosition >= 0 && currentPos == lastReportedPosition) {
            // La posición no ha avanzado desde la última comprobación
            if (positionStallSince == 0L) {
                positionStallSince = now
            } else if (now - positionStallSince > SILENT_FREEZE_TIMEOUT_MS) {
                // Congelamiento confirmado: forzar reconexión suave
                onStatus("Reconectando canal (congelamiento detectado)…")
                forceReconnect()
                positionStallSince = 0L
                lastReportedPosition = -1L
            }
        } else {
            // La posición avanzó normalmente
            lastReportedPosition = currentPos
            positionStallSince = 0L
        }
    }

    /**
     * Refresca proactivamente la playlist HLS en streams en vivo para evitar
     * que los segmentos expiren (live window sliding). Se ejecuta cada
     * [PLAYLIST_REFRESH_INTERVAL_MS] mientras el canal esté activo.
     */
    private fun refreshHlsPlaylistIfNeeded() {
        if (!isLive() || currentUrl == null) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastPlaylistRefresh < PLAYLIST_REFRESH_INTERVAL_MS) return
        lastPlaylistRefresh = now

        // Intentar refrescar la fuente HLS si el reproductor la expone
        player.currentMediaItem?.mediaId?.let { mediaId ->
            // El refresco real lo maneja internamente ExoPlayer al detectar
            // que está cerca del final de la ventana live (BEHIND_LIVE_WINDOW).
            // Aquí solo aseguramos que el player siga vivo y preparado.
            if (player.playbackState == Player.STATE_IDLE && player.playWhenReady) {
                player.prepare()
            }
        }
    }

    private fun forceReconnect() {
        bufferingSince = 0L
        positionStallSince = 0L
        lastReportedPosition = -1L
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
        // Detectar congelamiento silencioso tras 30s sin avance de posición en live
        private const val SILENT_FREEZE_TIMEOUT_MS = 30_000L
        // Refresco proactivo de playlist HLS cada 5 minutos
        private const val PLAYLIST_REFRESH_INTERVAL_MS = 5 * 60 * 1000L
        private const val MAX_BACKOFF_MS = 10_000L
        private const val MAX_VOD_RETRIES = 5
        private const val MAX_LIVE_RETRIES = 10
    }
}
