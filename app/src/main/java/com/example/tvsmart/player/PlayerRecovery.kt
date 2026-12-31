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
 * - Detecta buffer vacío en READY (decoder starvation).
 * - Fuerza recarga de playlist HLS cada 3 min para evitar expiración de segmentos.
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
    private var lastBufferCheck = 0L

    private val watchdog = object : Runnable {
        override fun run() {
            if (released || !watching) return
            checkForStall()
            checkForSilentFreeze()
            checkForEmptyBuffer()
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
        lastBufferCheck = 0L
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
            lastBufferCheck = 0L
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
        lastBufferCheck = 0L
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
            lastBufferCheck = 0L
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
     * Detección de buffer vacío (decoder starvation): STATE_READY pero bufferedPercentage == 0%
     * durante [EMPTY_BUFFER_TIMEOUT_MS]. El decodificador no tiene datos para reproducir.
     */
    private fun checkForEmptyBuffer() {
        if (currentUrl == null || pendingRetry != null || !isLive()) return
        if (!player.playWhenReady) return

        val state = player.playbackState
        if (state != Player.STATE_READY) return

        val now = SystemClock.elapsedRealtime()
        val buffered = player.bufferedPercentage

        if (buffered == 0) {
            if (lastBufferCheck == 0L) {
                lastBufferCheck = now
            } else if (now - lastBufferCheck > EMPTY_BUFFER_TIMEOUT_MS) {
                onStatus("Reconectando canal (buffer vacío)…")
                forceReconnect()
                lastBufferCheck = 0L
            }
        } else {
            lastBufferCheck = 0L
        }
    }

    /**
     * Fuerza recarga de la playlist HLS cada [PLAYLIST_REFRESH_INTERVAL_MS]
     * para evitar expiración de segmentos (live window sliding).
     * Usa seekToDefaultPosition() que obliga a ExoPlayer a recargar el manifest.
     */
    private fun refreshHlsPlaylistIfNeeded() {
        if (!isLive() || currentUrl == null) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastPlaylistRefresh < PLAYLIST_REFRESH_INTERVAL_MS) return
        lastPlaylistRefresh = now

        // Forzar recarga del manifest HLS buscando al punto en vivo
        // Esto evita que los segmentos expiren sin que ExoPlayer lo detecte
        if (player.playbackState == Player.STATE_READY && player.playWhenReady) {
            try {
                player.seekToDefaultPosition()
            } catch (_: Throwable) {
                // Si falla, forzar reconexión completa en la próxima iteración
                lastPlaylistRefresh = 0L
            }
        }
    }

    private fun forceReconnect() {
        bufferingSince = 0L
        positionStallSince = 0L
        lastReportedPosition = -1L
        lastBufferCheck = 0L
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
        // Detectar congelamiento silencioso tras 15s sin avance de posición en live (reducido de 30s)
        private const val SILENT_FREEZE_TIMEOUT_MS = 15_000L
        // Detectar buffer vacío tras 10s en READY sin datos
        private const val EMPTY_BUFFER_TIMEOUT_MS = 10_000L
        // Forzar recarga de playlist HLS cada 3 minutos (reducido de 5 min)
        private const val PLAYLIST_REFRESH_INTERVAL_MS = 3 * 60 * 1000L
        private const val MAX_BACKOFF_MS = 10_000L
        private const val MAX_VOD_RETRIES = 5
        private const val MAX_LIVE_RETRIES = 10
    }
}
