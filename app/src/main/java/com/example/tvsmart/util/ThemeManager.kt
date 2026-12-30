package com.example.tvsmart.util

import android.app.Activity
import android.content.Context
import com.example.tvsmart.R

/**
 * Preferencias de Apariencia: tema de color (acento), formato del reloj y logos de canales.
 * Cada Activity llama a [apply] antes de setContentView y a [needsRecreate] en onResume.
 */
object ThemeManager {
    private const val PREFS = "appearance_prefs"
    private const val KEY_THEME = "theme_index"
    private const val KEY_CLOCK_24H = "clock_24h"
    private const val KEY_SHOW_LOGOS = "show_channel_logos"

    val THEME_NAMES = arrayOf(
        "Azul Clásico (Predeterminado)",
        "Dorado / Ámbar",
        "Verde Esmeralda",
        "Cian Neón"
    )

    private val THEME_STYLES = intArrayOf(
        R.style.Theme_TvSmart,
        R.style.Theme_TvSmart_Gold,
        R.style.Theme_TvSmart_Green,
        R.style.Theme_TvSmart_Cyan
    )

    private val ACCENTS = intArrayOf(
        0xFF1A73E8.toInt(),
        0xFFFFA800.toInt(),
        0xFF00A651.toInt(),
        0xFF00A8C6.toInt()
    )

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun themeIndex(context: Context): Int =
        prefs(context).getInt(KEY_THEME, 0).coerceIn(0, THEME_STYLES.size - 1)

    fun setThemeIndex(context: Context, index: Int) {
        prefs(context).edit().putInt(KEY_THEME, index.coerceIn(0, THEME_STYLES.size - 1)).apply()
    }

    /** Aplica el tema guardado y devuelve su índice para detectar cambios después. */
    fun apply(activity: Activity): Int {
        val index = themeIndex(activity)
        activity.setTheme(THEME_STYLES[index])
        com.example.tvsmart.epg.model.EpgProgramItem.timePattern = clockPattern(activity)
        return index
    }

    fun needsRecreate(activity: Activity, appliedIndex: Int): Boolean =
        themeIndex(activity) != appliedIndex

    fun accentColor(context: Context): Int = ACCENTS[themeIndex(context)]

    fun is24h(context: Context): Boolean = prefs(context).getBoolean(KEY_CLOCK_24H, false)

    fun set24h(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_CLOCK_24H, enabled).apply()
    }

    fun clockPattern(context: Context): String = if (is24h(context)) "HH:mm" else "hh:mm a"

    fun showChannelLogos(context: Context): Boolean = prefs(context).getBoolean(KEY_SHOW_LOGOS, true)

    fun setShowChannelLogos(context: Context, show: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHOW_LOGOS, show).apply()
    }
}
