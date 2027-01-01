package com.example.tvsmart.player

import android.media.MediaFormat
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.video.VideoFrameMetadataListener

/**
 * Mantiene la reproducción fluida y estable frente a fluctuaciones de red e IPTV:
 * - Reintenta tras un error real de red con espera progresiva.
 * - En TV en vivo, evita reconexiones forzadas cuando la reproducción está activa para prevenir cortes.
 * - Si el búfer se detiene por completo durante un largo periodo en red débil, reconecta suavemente.
 * - Si el directo HLS queda fuera de la ventana (BEHIND_LIVE_WINDOW) salta al punto en vivo.
 * - Detecta congelamiento silencioso (posición y/o video sin avanzar mientras el reproductor
 *   indica que está reproduciendo), típico de streams en vivo tras 10-15 minutos.
 */
@OptIn(UnstableApi::class)
class PlayerRecovery(
    private val player: ExoPlayer,
    private val isLive: () -> Boolean,
    private val onStatus: (String) -> Unit = {},
    private val onGiveUp: (() -> Unit)? = null
) : Player.Listener, VideoFrameMetadataListener {

    private val handler = Handler(Looper.getMainLooper())

    var currentUrl: String? = null
        private set
    private var retryCount = 0
    private var bufferingSince = 0L
    private var lastKnownPosition = 0L
    private var pendingRetry: Runnable? = null
    private var watching = false
    private var released = false

    // Congelamiento silencioso: posición de reproducción sin avanzar en STATE_READY
    private var lastReportedPosition = -1L
    private var positionStallSince = 0L

    // Congelamiento de video: el decodificador deja de entregar fotogramas aunque el reloj avance
    @Volatile
    private var lastVideoFrameAt = 0L
    private var hasSelectedVideo = false

    private val watchdog = object : Runnable {
        override fun run() {
            if (released || !watching) return
            checkForStall()
            checkForSilentFreeze()
            checkForVideoFreeze()
            handler.postDelayed(this, WATCHDOG_INTERVAL_MS)
        }
    }

    init {
        player.addListener(this)
        player.setVideoFrameMetadataListener(this)
    }

    override fun onVideoFrameAboutToBeRendered(
        presentationTimeUs: Long,
        releaseTimeNs: Long,
        format: Format,
        mediaFormat: MediaFormat?
    ) {
        lastVideoFrameAt = SystemClock.elapsedRealtime()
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
        lastVideoFrameAt = 0L
        hasSelectedVideo = false
        load(url, startPositionMs)
        resume()
    }

    /** Detiene la reproducción actual (libera la red y el decodificador). */
    fun stop() {
        cancelPendingRetry()
        currentUrl = null
        lastVideoFrameAt = 0L
        hasSelectedVideo = false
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
            lastVideoFrameAt = 0L
            hasSelectedVideo = false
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
        lastVideoFrameAt = 0L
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
        player.clearVideoFrameMetadataListener(this)
        player.removeListener(this)
    }

    // ---------------------------------------------------------------------------------------

    override fun onTracksChanged(tracks: Tracks) {
        hasSelectedVideo = tracks.groups.any { group ->
            group.type == C.TRACK_TYPE_VIDEO && group.isSelected
        }
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState == Player.STATE_READY) {
            retryCount = 0
            bufferingSince = 0L
            lastReportedPosition = -1L
            positionStallSince = 0L
            lastVideoFrameAt = SystemClock.elapsedRealtime()
        } else if (playbackState == Player.STATE_ENDED && isLive() && currentUrl != null) {
            // En directo el servidor puede cerrar la conexión tras varios minutos; si el flujo
            // termina sin error, ExoPlayer queda en STATE_ENDED y la imagen se congela.
            onStatus("Reconectando canal…")
            scheduleRetry()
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
            lastVideoFrameAt = 0L
            hasSelectedVideo = false
        } catch (_: Throwable) {
            scheduleRetry()
        }
    }

    /**
     * Detección clásica: STATE_BUFFERING prolongado (sin red).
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
     * Detección de congelamiento silencioso: el reproductor indica que está reproduciendo
     * (STATE_READY e isPlaying) pero la posición de reproducción no avanza durante
     * [SILENT_FREEZE_TIMEOUT_MS].
     */
    private fun checkForSilentFreeze() {
        if (currentUrl == null || pendingRetry != null || !isLive()) return
        if (!player.playWhenReady || !player.isPlaying) return
        if (player.playbackState != Player.STATE_READY) return

        val currentPos = player.currentPosition
        val now = SystemClock.elapsedRealtime()

        if (lastReportedPosition >= 0 && currentPos == lastReportedPosition) {
            if (positionStallSince == 0L) {
                positionStallSince = now
            } else if (now - positionStallSince > SILENT_FREEZE_TIMEOUT_MS) {
                onStatus("Reconectando canal (congelamiento detectado)…")
                forceReconnect()
            }
        } else {
            lastReportedPosition = currentPos
            positionStallSince = 0L
        }
    }

    /**
     * Detección de congelamiento de video: el reproductor sigue en reproducción (el reloj o el
     * audio avanzan) pero el decodificador no entrega fotogramas durante [VIDEO_FREEZE_TIMEOUT_MS].
     * Solo se aplica cuando la pista de video está seleccionada y ya se recibió algún fotograma.
     */
    private fun checkForVideoFreeze() {
        if (currentUrl == null || pendingRetry != null || !isLive()) return
        if (!player.playWhenReady || !player.isPlaying) return
        if (player.playbackState != Player.STATE_READY) return
        if (!hasSelectedVideo) return

        val now = SystemClock.elapsedRealtime()
        if (lastVideoFrameAt == 0L) {
            lastVideoFrameAt = now
            return
        }
        if (now - lastVideoFrameAt > VIDEO_FREEZE_TIMEOUT_MS) {
            onStatus("Reconectando canal (video congelado)…")
            forceReconnect()
        }
    }

    private fun forceReconnect() {
        bufferingSince = 0L
        positionStallSince = 0L
        lastReportedPosition = -1L
        lastVideoFrameAt = 0L
        hasSelectedVideo = false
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
        private const val WATCHDOG_INTERVAL_MS = 2_000L
        private const val LIVE_STALL_TIMEOUT_MS = 20_000L
        private const val VOD_STALL_TIMEOUT_MS = 45_000L
        // Posición sin avanzar mientras está reproduciendo (congelamiento total)
        private const val SILENT_FREEZE_TIMEOUT_MS = 12_000L
        // Sin fotogramas de video mientras el reproductor sigue activo (video congelado)
        private const val VIDEO_FREEZE_TIMEOUT_MS = 8_000L
        private const val MAX_BACKOFF_MS = 10_000L
        private const val MAX_VOD_RETRIES = 5
        private const val MAX_LIVE_RETRIES = 10
    }
}
