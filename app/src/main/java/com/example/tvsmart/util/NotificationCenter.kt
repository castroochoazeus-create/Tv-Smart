package com.example.tvsmart.util

import android.content.Context
import com.example.tvsmart.model.MediaItemModel
import com.example.tvsmart.xtream.XtreamManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Avisos de la app:
 * - Series seguidas (botón "Notificaciones" en Detalles): avisa cuando el servidor agrega episodios.
 * - Vencimiento próximo de la cuenta.
 * - Mensajes emergentes de carga (se pueden desactivar).
 * Las preferencias se configuran en Ajustes > Notificaciones.
 */
object NotificationCenter {

    private const val PREFS = "notification_prefs"
    private const val KEY_NEW_EPISODES = "notify_new_episodes"
    private const val KEY_EXPIRY = "notify_expiry"
    private const val KEY_TOASTS = "notify_toasts"
    private const val KEY_FOLLOWED_PREFIX = "followed_"

    data class FollowedSeries(
        val seriesId: String,
        val title: String,
        val posterUrl: String?,
        val episodeCount: Int
    )

    data class NewEpisodesAlert(val series: FollowedSeries, val newCount: Int)

    private val gson = Gson()

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun newEpisodesEnabled(c: Context) = prefs(c).getBoolean(KEY_NEW_EPISODES, true)
    fun setNewEpisodesEnabled(c: Context, v: Boolean) = prefs(c).edit().putBoolean(KEY_NEW_EPISODES, v).apply()

    fun expiryEnabled(c: Context) = prefs(c).getBoolean(KEY_EXPIRY, true)
    fun setExpiryEnabled(c: Context, v: Boolean) = prefs(c).edit().putBoolean(KEY_EXPIRY, v).apply()

    fun toastsEnabled(c: Context) = prefs(c).getBoolean(KEY_TOASTS, true)
    fun setToastsEnabled(c: Context, v: Boolean) = prefs(c).edit().putBoolean(KEY_TOASTS, v).apply()

    private fun followedKey(c: Context) = KEY_FOLLOWED_PREFIX + XtreamManager.getContentScopeId(c)

    fun getFollowed(c: Context): List<FollowedSeries> {
        val raw = prefs(c).getString(followedKey(c), null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<FollowedSeries>>() {}.type
            gson.fromJson<List<FollowedSeries>>(raw, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveFollowed(c: Context, list: List<FollowedSeries>) {
        prefs(c).edit().putString(followedKey(c), gson.toJson(list)).apply()
    }

    fun isFollowing(c: Context, seriesId: String) = getFollowed(c).any { it.seriesId == seriesId }

    fun follow(c: Context, item: MediaItemModel) {
        val count = item.seasons.values.sumOf { it.size }
        val list = getFollowed(c).filterNot { it.seriesId == item.id } +
            FollowedSeries(item.id, item.title, item.posterUrl, count)
        saveFollowed(c, list)
    }

    fun unfollow(c: Context, seriesId: String) {
        saveFollowed(c, getFollowed(c).filterNot { it.seriesId == seriesId })
    }

    /** Actualiza el conteo conocido cuando el usuario abre la serie (marca los avisos como vistos). */
    fun markSeen(c: Context, item: MediaItemModel) {
        val count = item.seasons.values.sumOf { it.size }
        if (count <= 0) return
        val list = getFollowed(c)
        if (list.none { it.seriesId == item.id }) return
        saveFollowed(c, list.map { if (it.seriesId == item.id) it.copy(episodeCount = count) else it })
    }

    /** Consulta el servidor por cada serie seguida y devuelve las que tienen episodios nuevos. */
    suspend fun checkNewEpisodes(c: Context): List<NewEpisodesAlert> = withContext(Dispatchers.IO) {
        if (!newEpisodesEnabled(c)) return@withContext emptyList()
        val alerts = mutableListOf<NewEpisodesAlert>()
        for (followed in getFollowed(c)) {
            val base = MediaItemModel(id = followed.seriesId, title = followed.title, isSeries = true)
            val details = try {
                XtreamManager.loadSeriesDetails(base)
            } catch (_: Exception) {
                continue
            }
            val count = details.seasons.values.sumOf { it.size }
            if (count > followed.episodeCount && followed.episodeCount > 0) {
                alerts += NewEpisodesAlert(followed, count - followed.episodeCount)
            }
        }
        alerts
    }

    /** Mensaje de vencimiento si faltan 7 días o menos. */
    fun expiryWarning(c: Context): String? {
        if (!expiryEnabled(c)) return null
        val days = XtreamManager.daysUntilExpiration(c) ?: return null
        return when {
            days < 0 -> "Tu suscripción IPTV está vencida."
            days == 0L -> "Tu suscripción IPTV vence hoy."
            days <= 7 -> "Tu suscripción IPTV vence en $days día(s)."
            else -> null
        }
    }
}
