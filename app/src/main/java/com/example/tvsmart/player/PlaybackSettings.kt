package com.example.tvsmart.player

import android.content.Context

/**
 * Preferencias de reproducción compartidas por Ajustes, Detalles y los reproductores.
 * Todo lo que se elige en esas pantallas se aplica realmente al crear el ExoPlayer.
 */
object PlaybackSettings {
    private const val PREFS = "playback_prefs"

    private const val KEY_AUTOPLAY = "autoplay"
    private const val KEY_HW_DECODE = "hw_decode"
    private const val KEY_PREFER_HEVC = "prefer_hevc"
    private const val KEY_BUFFER = "buffer_index"
    private const val KEY_QUALITY = "video_quality_index"
    private const val KEY_AUDIO_LANG = "audio_lang"
    private const val KEY_SUB_LANG = "sub_lang"
    private const val KEY_TIMEOUT = "network_timeout_index"

    val BUFFER_LABELS = arrayOf("Bajo (15s) · equipos con poca memoria", "Normal (30s)", "Alto (60s) · conexiones inestables", "Máximo (90s) · redes muy inestables")
    val BUFFER_SHORT = arrayOf("15s", "30s", "60s", "90s")
    private val BUFFER_MS = intArrayOf(15_000, 30_000, 60_000, 90_000)

    val QUALITY_LABELS = arrayOf("Auto (Máxima HD / H.265)", "1080p (Full HD)", "720p (HD)", "480p (SD)")
    val QUALITY_SHORT = arrayOf("Auto HD", "1080p", "720p", "480p")
    private val QUALITY_HEIGHT = intArrayOf(Int.MAX_VALUE, 1080, 720, 480)
    private val QUALITY_WIDTH = intArrayOf(Int.MAX_VALUE, 1920, 1280, 854)

    val AUDIO_LABELS = arrayOf("Automático (pista original)", "Español", "Inglés", "Portugués")
    private val AUDIO_CODES = arrayOf("", "es", "en", "pt")

    val SUB_LABELS = arrayOf("Desactivados", "Español", "Inglés", "Portugués")
    private val SUB_CODES = arrayOf("", "es", "en", "pt")

    val TIMEOUT_LABELS = arrayOf("Rápido (10s)", "Normal (20s)", "Paciente (40s)")
    val TIMEOUT_SHORT = arrayOf("10s", "20s", "40s")
    private val TIMEOUT_MS = intArrayOf(10_000, 20_000, 40_000)

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isAutoplay(c: Context) = prefs(c).getBoolean(KEY_AUTOPLAY, true)
    fun setAutoplay(c: Context, v: Boolean) = prefs(c).edit().putBoolean(KEY_AUTOPLAY, v).apply()

    fun isHwDecode(c: Context) = prefs(c).getBoolean(KEY_HW_DECODE, true)
    fun setHwDecode(c: Context, v: Boolean) = prefs(c).edit().putBoolean(KEY_HW_DECODE, v).apply()

    fun isPreferHevc(c: Context) = prefs(c).getBoolean(KEY_PREFER_HEVC, true)
    fun setPreferHevc(c: Context, v: Boolean) = prefs(c).edit().putBoolean(KEY_PREFER_HEVC, v).apply()

    fun bufferIndex(c: Context) = prefs(c).getInt(KEY_BUFFER, 1).coerceIn(0, BUFFER_MS.size - 1)
    fun setBufferIndex(c: Context, i: Int) = prefs(c).edit().putInt(KEY_BUFFER, i).apply()
    fun bufferMs(c: Context) = BUFFER_MS[bufferIndex(c)]

    fun qualityIndex(c: Context) = prefs(c).getInt(KEY_QUALITY, 0).coerceIn(0, QUALITY_HEIGHT.size - 1)
    fun setQualityIndex(c: Context, i: Int) = prefs(c).edit().putInt(KEY_QUALITY, i).apply()
    fun maxVideoHeight(c: Context) = QUALITY_HEIGHT[qualityIndex(c)]
    fun maxVideoWidth(c: Context) = QUALITY_WIDTH[qualityIndex(c)]

    fun audioIndex(c: Context): Int {
        val code = prefs(c).getString(KEY_AUDIO_LANG, "") ?: ""
        return AUDIO_CODES.indexOf(code).coerceAtLeast(0)
    }
    fun setAudioIndex(c: Context, i: Int) =
        prefs(c).edit().putString(KEY_AUDIO_LANG, AUDIO_CODES[i.coerceIn(0, AUDIO_CODES.size - 1)]).apply()
    fun audioLanguage(c: Context): String? = AUDIO_CODES[audioIndex(c)].ifBlank { null }

    fun subtitleIndex(c: Context): Int {
        val code = prefs(c).getString(KEY_SUB_LANG, "") ?: ""
        return SUB_CODES.indexOf(code).coerceAtLeast(0)
    }
    fun setSubtitleIndex(c: Context, i: Int) =
        prefs(c).edit().putString(KEY_SUB_LANG, SUB_CODES[i.coerceIn(0, SUB_CODES.size - 1)]).apply()
    fun subtitleLanguage(c: Context): String? = SUB_CODES[subtitleIndex(c)].ifBlank { null }

    val ASPECT_LABELS = arrayOf("Ajustar (16:9)", "Zoom (recortar)", "Estirar (llenar pantalla)")
    val ASPECT_SHORT = arrayOf("16:9", "Zoom", "Estirar")
    private const val KEY_ASPECT = "aspect_index"
    fun aspectIndex(c: Context) = prefs(c).getInt(KEY_ASPECT, 0).coerceIn(0, ASPECT_LABELS.size - 1)
    fun setAspectIndex(c: Context, i: Int) = prefs(c).edit().putInt(KEY_ASPECT, i).apply()

    fun timeoutIndex(c: Context) = prefs(c).getInt(KEY_TIMEOUT, 1).coerceIn(0, TIMEOUT_MS.size - 1)
    fun setTimeoutIndex(c: Context, i: Int) = prefs(c).edit().putInt(KEY_TIMEOUT, i).apply()
    fun timeoutMs(c: Context) = TIMEOUT_MS[timeoutIndex(c)]
}
