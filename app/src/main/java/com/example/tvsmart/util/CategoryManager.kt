package com.example.tvsmart.util

import android.content.Context

/**
 * Categorías ocultas por el usuario (Ajustes > Reproducción > Gestionar Categorías).
 *
 * Las categorías del servidor se guardan con su tipo ("live", "vod", "series") porque los ids
 * de TV, películas y series pueden repetirse entre sí. Las secciones del menú lateral usan el
 * tipo "menu".
 */
object CategoryManager {
    private const val PREFS_NAME = "category_prefs"

    const val TYPE_MENU = "menu"
    const val TYPE_LIVE = "live"
    const val TYPE_VOD = "vod"
    const val TYPE_SERIES = "series"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isHidden(context: Context, type: String, categoryId: String): Boolean {
        val p = prefs(context)
        if (p.contains("hidden_${type}_$categoryId")) return p.getBoolean("hidden_${type}_$categoryId", false)
        // Compatibilidad con la versión anterior (clave sin tipo).
        return p.getBoolean("hidden_$categoryId", false)
    }

    fun setHidden(context: Context, type: String, categoryId: String, hidden: Boolean) {
        prefs(context).edit()
            .putBoolean("hidden_${type}_$categoryId", hidden)
            .remove("hidden_$categoryId")
            .apply()
    }

    @Deprecated("Usa isHidden(context, type, id)")
    fun isCategoryHidden(context: Context, categoryId: String): Boolean =
        prefs(context).getBoolean("hidden_$categoryId", false)

    @Deprecated("Usa setHidden(context, type, id, hidden)")
    fun setCategoryHidden(context: Context, categoryId: String, hidden: Boolean) {
        prefs(context).edit().putBoolean("hidden_$categoryId", hidden).apply()
    }
}
