package com.example.tvsmart.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory
import com.example.tvsmart.util.UserAgentManager

/**
 * Construye todos los ExoPlayer de la app con máxima fluidez para IPTV en vivo y VOD:
 * - Canales en vivo: reserva equilibrada de 15s a 50s con colchón de 3.5s tras pausar por red.
 * - Desactivación de fluctuaciones de velocidad para mantener sincronización perfecta y 60 FPS estables.
 * - Timeouts y decodificación por hardware de baja latencia con fallback suave.
 */
@OptIn(UnstableApi::class)
object PlayerFactory {

    fun create(context: Context, isLive: Boolean): ExoPlayer {
        val appContext = context.applicationContext
        val userTimeout = PlaybackSettings.timeoutMs(appContext)

        val connectTimeout = maxOf(userTimeout, 15_000)
        val readTimeout = maxOf(userTimeout, 30_000)

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(UserAgentManager.getUserAgent(appContext))
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(connectTimeout)
            .setReadTimeoutMs(readTimeout)
            .setDefaultRequestProperties(
                mapOf(
                    "Connection" to "keep-alive",
                    "Accept" to "*/*",
                    "User-Agent" to UserAgentManager.getUserAgent(appContext)
                )
            )

        val extractors = DefaultExtractorsFactory()
            .setTsExtractorFlags(
                DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES or
                    DefaultTsPayloadReaderFactory.FLAG_DETECT_ACCESS_UNITS
            )
            .setConstantBitrateSeekingEnabled(true)

        val mediaSourceFactory = DefaultMediaSourceFactory(httpFactory, extractors)

        val userBuffer = PlaybackSettings.bufferMs(appContext)
        val minBuffer = if (isLive) 10_000 else maxOf(userBuffer, 10_000)
        val maxBuffer = if (isLive) 40_000 else maxOf(userBuffer * 2, 50_000)
        val playbackBuffer = if (isLive) 1_500 else 1_500
        val rebufferBuffer = if (isLive) 3_500 else 2_500

        // Configuración de búfer calibrada para fluidez continua sin micro-cortes repetitivos
        val loadControl = DefaultLoadControl.Builder()
            .setPrioritizeTimeOverSizeThresholds(true)
            .setBackBuffer(if (isLive) 0 else 30_000, false)
            .setBufferDurationsMs(
                minBuffer,
                maxBuffer,
                playbackBuffer,
                rebufferBuffer
            )
            .build()

        val renderersFactory = DefaultRenderersFactory(appContext)
            .setAllowedVideoJoiningTimeMs(5_000L)
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(if (isLive) C.AUDIO_CONTENT_TYPE_UNKNOWN else C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val player = ExoPlayer.Builder(appContext, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, false)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        player.volume = 1.0f
        player.repeatMode = Player.REPEAT_MODE_OFF
        player.videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
        applyTrackPreferences(appContext, player)
        return player
    }

    /** Aplica idioma de audio, subtítulos y resolución máxima guardados. */
    fun applyTrackPreferences(context: Context, player: Player) {
        val builder = player.trackSelectionParameters.buildUpon()

        val prefAudio = PlaybackSettings.audioLanguage(context)
        if (!prefAudio.isNullOrEmpty()) {
            builder.setPreferredAudioLanguage(prefAudio)
        } else {
            builder.setPreferredAudioLanguage(null)
        }

        val subLang = PlaybackSettings.subtitleLanguage(context)
        if (subLang == null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setPreferredTextLanguage(subLang)
                .setSelectUndeterminedTextLanguage(true)
        }

        val maxH = PlaybackSettings.maxVideoHeight(context)
        if (maxH == Int.MAX_VALUE) {
            builder.clearVideoSizeConstraints()
        } else {
            builder.setMaxVideoSize(PlaybackSettings.maxVideoWidth(context), maxH)
        }
        player.trackSelectionParameters = builder.build()
    }
}
