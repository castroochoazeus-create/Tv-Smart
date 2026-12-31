package com.example.tvsmart.player

import android.content.Context
import android.media.MediaCodecList
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory
import com.example.tvsmart.util.UserAgentManager
import java.util.Locale

/**
 * Construye todos los ExoPlayer de la app con máxima calidad y fluidez para IPTV en vivo y VOD:
 * - Prioriza H.265 (HEVC) con respaldo automático a H.264 según soporte real del dispositivo.
 * - Arranca flujos adaptativos en alta definición (15 Mbps iniciales) y se adapta si baja la red.
 * - Respeta la preferencia de decodificación por hardware (HW) o software (SW) con fallback.
 */
@OptIn(UnstableApi::class)
object PlayerFactory {

    /** Estimación inicial alta para que HLS/DASH en vivo arranquen en HD/FHD en lugar de SD. */
    private const val INITIAL_BITRATE_ESTIMATE_BPS = 15_000_000L

    private val hardwareHevcSupported: Boolean by lazy { detectHardwareHevcDecoder() }

    fun create(context: Context, isLive: Boolean): ExoPlayer {
        val appContext = context.applicationContext
        val userTimeout = PlaybackSettings.timeoutMs(appContext)
        val preferHwDecode = PlaybackSettings.isHwDecode(appContext)

        val connectTimeout = maxOf(userTimeout, 15_000)
        val readTimeout = maxOf(userTimeout, 30_000)
        val userAgent = UserAgentManager.getUserAgent(appContext)

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(userAgent)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(connectTimeout)
            .setReadTimeoutMs(readTimeout)
            .setDefaultRequestProperties(
                mapOf(
                    "Connection" to "keep-alive",
                    "Accept" to "*/*",
                    "User-Agent" to userAgent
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
        val minBuffer = if (isLive) 15_000 else maxOf(userBuffer, 15_000)
        val maxBuffer = if (isLive) 60_000 else maxOf(userBuffer * 2, 60_000)
        val playbackBuffer = 3_000
        val rebufferBuffer = if (isLive) 5_000 else 5_000

        // Configuración de búfer calibrada para fluidez continua sin micro-cortes repetitivos
        // Live: buffer mayor para absorber variaciones de red y segmentos HLS lentos
        val loadControl = DefaultLoadControl.Builder()
            .setPrioritizeTimeOverSizeThresholds(true)
            .setBackBuffer(if (isLive) 0 else 30_000, false)
            .setBufferDurationsMs(
                minBuffer,
                maxBuffer,
                playbackBuffer,
                rebufferBuffer
            )
            // Para live, permitir que el buffer se llene más agresivamente al inicio
            .setTargetBufferBytes(-1)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val codecSelector = MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
            val decoders = MediaCodecSelector.DEFAULT.getDecoderInfos(
                mimeType,
                requiresSecureDecoder,
                requiresTunnelingDecoder
            )
            if (decoders.size <= 1) return@MediaCodecSelector decoders
            val hwFirst = if (preferHwDecode) {
                decoders.sortedBy { if (isSoftwareCodec(it.name, it.softwareOnly)) 1 else 0 }
            } else {
                decoders.sortedBy { if (isSoftwareCodec(it.name, it.softwareOnly)) 0 else 1 }
            }
            hwFirst
        }

        val renderersFactory = DefaultRenderersFactory(appContext)
            .setMediaCodecSelector(codecSelector)
            .setAllowedVideoJoiningTimeMs(5_000L)
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)

        val trackSelector = DefaultTrackSelector(appContext).apply {
            parameters = buildUponParameters()
                .setExceedRendererCapabilitiesIfNecessary(false)
                .build()
        }

        val bandwidthMeter = DefaultBandwidthMeter.Builder(appContext)
            .setInitialBitrateEstimate(INITIAL_BITRATE_ESTIMATE_BPS)
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(if (isLive) C.AUDIO_CONTENT_TYPE_UNKNOWN else C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val player = ExoPlayer.Builder(appContext, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setTrackSelector(trackSelector)
            .setBandwidthMeter(bandwidthMeter)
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

    /** Aplica idioma de audio, subtítulos, preferencia H.265 y resolución máxima guardados. */
    fun applyTrackPreferences(context: Context, player: Player) {
        val builder = player.trackSelectionParameters.buildUpon()
            .setViewportSizeToPhysicalDisplaySize(context, true)

        val preferredMimes = buildPreferredVideoMimeTypes(
            preferHevc = PlaybackSettings.isPreferHevc(context),
            hwDecode = PlaybackSettings.isHwDecode(context),
            hasHardwareHevc = hardwareHevcSupported
        )
        builder.setPreferredVideoMimeTypes(*preferredMimes)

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

        val qualityIdx = PlaybackSettings.qualityIndex(context)
        val maxH = PlaybackSettings.maxVideoHeight(context)
        if (maxH == Int.MAX_VALUE) {
            builder.clearVideoSizeConstraints()
                .setForceHighestSupportedBitrate(false)
        } else {
            builder.setMaxVideoSize(PlaybackSettings.maxVideoWidth(context), maxH)
                .setForceHighestSupportedBitrate(qualityIdx == 1 || qualityIdx == 2)
        }
        player.trackSelectionParameters = builder.build()
    }

    fun hasHardwareHevcDecoder(): Boolean = hardwareHevcSupported

    /**
     * Prioriza H.265 (HEVC) cuando el usuario lo activa y el hardware lo soporta (o cuando se
     * permite decodificación por software). Siempre mantiene H.264 como respaldo.
     */
    internal fun buildPreferredVideoMimeTypes(
        preferHevc: Boolean,
        hwDecode: Boolean,
        hasHardwareHevc: Boolean
    ): Array<String> {
        return if (preferHevc && (hasHardwareHevc || !hwDecode)) {
            arrayOf(MimeTypes.VIDEO_H265, MimeTypes.VIDEO_H264)
        } else {
            arrayOf(MimeTypes.VIDEO_H264)
        }
    }

    internal fun isSoftwareCodec(name: String, isSoftwareOnly: Boolean? = null): Boolean {
        if (isSoftwareOnly == true) return true
        val lower = name.lowercase(Locale.ROOT)
        return lower.startsWith("omx.google.") ||
            lower.startsWith("c2.android.") ||
            lower.contains(".sw.") ||
            lower.contains("ffmpeg") ||
            lower.startsWith("omx.ffmpeg.")
    }

    private fun detectHardwareHevcDecoder(): Boolean {
        return try {
            val infos = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            infos.any { info ->
                if (info.isEncoder) return@any false
                if (info.supportedTypes.none { it.equals(MimeTypes.VIDEO_H265, ignoreCase = true) }) return@any false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    info.isHardwareAccelerated && !info.isSoftwareOnly
                } else {
                    !isSoftwareCodec(info.name)
                }
            }
        } catch (_: Throwable) {
            false
        }
    }
}
