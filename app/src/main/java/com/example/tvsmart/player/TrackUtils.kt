package com.example.tvsmart.player

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import java.util.Locale

/** Una opción seleccionable de pista (audio, subtítulo o calidad de video). */
data class TrackOption(
    val label: String,
    val selected: Boolean,
    val onSelect: (Player) -> Unit
)

/**
 * Lee las pistas REALES que trae el stream (antes el diálogo de audio era un texto fijo)
 * y permite elegirlas.
 */
object TrackUtils {

    private val spanish = Locale("es")

    fun audioOptions(player: Player): List<TrackOption> {
        val options = mutableListOf<TrackOption>()
        var index = 1
        for (group in player.currentTracks.groups) {
            if (group.type != C.TRACK_TYPE_AUDIO) continue
            for (i in 0 until group.length) {
                if (!group.isTrackSupported(i)) continue
                val format = group.getTrackFormat(i)
                val label = describeAudio(format, index++)
                val trackGroup = group.mediaTrackGroup
                options += TrackOption(label, group.isTrackSelected(i)) { p ->
                    p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                        .setOverrideForType(TrackSelectionOverride(trackGroup, i))
                        .build()
                }
            }
        }
        return options
    }

    fun textOptions(player: Player): List<TrackOption> {
        val textDisabled = player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
        val options = mutableListOf<TrackOption>()
        var anySelected = false
        var index = 1
        for (group in player.currentTracks.groups) {
            if (group.type != C.TRACK_TYPE_TEXT) continue
            for (i in 0 until group.length) {
                if (!group.isTrackSupported(i)) continue
                val format = group.getTrackFormat(i)
                val selected = !textDisabled && group.isTrackSelected(i)
                anySelected = anySelected || selected
                val label = format.label ?: languageName(format.language) ?: "Subtítulo $index"
                index++
                val trackGroup = group.mediaTrackGroup
                options += TrackOption(label, selected) { p ->
                    p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .setOverrideForType(TrackSelectionOverride(trackGroup, i))
                        .build()
                }
            }
        }
        options.add(0, TrackOption("Desactivados", !anySelected) { p ->
            p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .build()
        })
        return options
    }

    fun videoOptions(player: Player): List<TrackOption> {
        data class Candidate(val height: Int, val isHevc: Boolean, val bitrate: Int, val option: TrackOption)

        val candidates = mutableListOf<Candidate>()
        val hasOverride = player.trackSelectionParameters.overrides.keys.any { it.type == C.TRACK_TYPE_VIDEO }
        for (group in player.currentTracks.groups) {
            if (group.type != C.TRACK_TYPE_VIDEO) continue
            for (i in 0 until group.length) {
                if (!group.isTrackSupported(i)) continue
                val format = group.getTrackFormat(i)
                if (format.height <= 0) continue
                val trackGroup = group.mediaTrackGroup
                val codec = codecLabel(format.sampleMimeType) ?: codecLabel(format.codecs)
                val parts = buildList {
                    add("${format.height}p")
                    if (codec != null) add(codec)
                    if (format.bitrate > 0) add("${format.bitrate / 1000} kbps")
                }
                val isHevc = codec == "H.265"
                candidates += Candidate(
                    height = format.height,
                    isHevc = isHevc,
                    bitrate = format.bitrate,
                    option = TrackOption(
                        parts.joinToString(" · "),
                        hasOverride && group.isTrackSelected(i)
                    ) { p ->
                        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                            .setOverrideForType(TrackSelectionOverride(trackGroup, i))
                            .build()
                    }
                )
            }
        }
        if (candidates.size <= 1) return emptyList()
        val sorted = candidates
            .sortedWith(
                compareByDescending<Candidate> { it.height }
                    .thenByDescending { it.isHevc }
                    .thenByDescending { it.bitrate }
            )
            .map { it.option }
        return listOf(TrackOption("Automática (HD / H.265)", !hasOverride) { p ->
            p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                .build()
        }) + sorted
    }

    /** Insignia de calidad y códec real del video que se está reproduciendo. */
    fun qualityBadge(player: Player): String? {
        val height = player.videoSize.height
        if (height <= 0) return null
        val resolution = when {
            height >= 2000 -> "4K UHD"
            height >= 1000 -> "1080p FHD"
            height >= 700 -> "720p HD"
            else -> "${height}p SD"
        }
        val codec = selectedVideoCodecLabel(player)
        return if (codec != null) "$resolution · $codec" else resolution
    }

    /** Etiqueta legible del códec de video seleccionado actualmente. */
    fun selectedVideoCodecLabel(player: Player): String? {
        for (group in player.currentTracks.groups) {
            if (group.type != C.TRACK_TYPE_VIDEO) continue
            for (i in 0 until group.length) {
                if (!group.isTrackSelected(i)) continue
                val f = group.getTrackFormat(i)
                return codecLabel(f.sampleMimeType) ?: codecLabel(f.codecs)
            }
        }
        return null
    }

    internal fun codecLabel(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val lower = raw.lowercase(Locale.ROOT)
        return when {
            lower == MimeTypes.VIDEO_H265 || lower.contains("hevc") || lower.contains("hvc1") || lower.contains("hev1") -> "H.265"
            lower == MimeTypes.VIDEO_H264 || lower.contains("avc") || lower.contains("h264") -> "H.264"
            lower == MimeTypes.VIDEO_AV1 || lower.contains("av01") -> "AV1"
            lower == MimeTypes.VIDEO_VP9 || lower.contains("vp9") || lower.contains("vp09") -> "VP9"
            lower == MimeTypes.VIDEO_MPEG2 || lower.contains("mpeg2") -> "MPEG-2"
            else -> null
        }
    }

    /** Insignia de audio real (idioma y canales) de la pista seleccionada. */
    fun audioBadge(player: Player): String? {
        for (group in player.currentTracks.groups) {
            if (group.type != C.TRACK_TYPE_AUDIO) continue
            for (i in 0 until group.length) {
                if (!group.isTrackSelected(i)) continue
                val f = group.getTrackFormat(i)
                val channels = channelsLabel(f.channelCount)
                val lang = f.language?.takeIf { it.isNotBlank() && it != C.LANGUAGE_UNDETERMINED }
                    ?.uppercase(Locale.ROOT)
                return listOfNotNull(lang, channels).joinToString(" · ").ifBlank { null }
            }
        }
        return null
    }

    private fun describeAudio(format: Format, index: Int): String {
        val name = format.label ?: languageName(format.language) ?: "Pista $index"
        val channels = channelsLabel(format.channelCount)
        return if (channels != null) "$name ($channels)" else name
    }

    private fun channelsLabel(count: Int): String? = when {
        count <= 0 -> null
        count == 1 -> "Mono"
        count == 2 -> "Estéreo"
        count == 6 -> "5.1"
        count == 8 -> "7.1"
        else -> "$count canales"
    }

    private fun languageName(code: String?): String? {
        if (code.isNullOrBlank() || code == C.LANGUAGE_UNDETERMINED) return null
        val name = Locale(code).getDisplayLanguage(spanish)
        if (name.isBlank() || name.equals(code, ignoreCase = true)) return code.uppercase(Locale.ROOT)
        return name.replaceFirstChar { if (it.isLowerCase()) it.titlecase(spanish) else it.toString() }
    }
}
