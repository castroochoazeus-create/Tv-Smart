package com.example.tvsmart.player

import androidx.media3.common.C
import androidx.media3.common.Format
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
        val tracks = mutableListOf<TrackOption>()
        val hasOverride = player.trackSelectionParameters.overrides.keys.any { it.type == C.TRACK_TYPE_VIDEO }
        for (group in player.currentTracks.groups) {
            if (group.type != C.TRACK_TYPE_VIDEO) continue
            for (i in 0 until group.length) {
                if (!group.isTrackSupported(i)) continue
                val format = group.getTrackFormat(i)
                if (format.height <= 0) continue
                val trackGroup = group.mediaTrackGroup
                tracks += TrackOption(
                    "${format.height}p" + if (format.bitrate > 0) " · ${format.bitrate / 1000} kbps" else "",
                    hasOverride && group.isTrackSelected(i)
                ) { p ->
                    p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                        .setOverrideForType(TrackSelectionOverride(trackGroup, i))
                        .build()
                }
            }
        }
        if (tracks.size <= 1) return emptyList()
        return listOf(TrackOption("Automática", !hasOverride) { p ->
            p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                .build()
        }) + tracks
    }

    /** Insignia de calidad real del video que se está reproduciendo. */
    fun qualityBadge(player: Player): String? {
        val height = player.videoSize.height
        if (height <= 0) return null
        return when {
            height >= 2000 -> "4K UHD"
            height >= 1000 -> "1080p FHD"
            height >= 700 -> "720p HD"
            else -> "${height}p SD"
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
