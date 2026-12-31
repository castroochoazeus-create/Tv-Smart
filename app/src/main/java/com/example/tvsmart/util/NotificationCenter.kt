package com.example.tvsmart.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.tvsmart.model.MediaItemModel
import com.example.tvsmart.update.GitHubUpdateManager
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
 * - Actualizaciones de la app (nueva versión disponible).
 * Las preferencias se configuran en Ajustes > Notificaciones.
 */
object NotificationCenter {

    private const val PREFS = "notification_prefs"
    private const val KEY_NEW_EPISODES = "notify_new_episodes"
    private const val KEY_EXPIRY = "notify_expiry"
    private const val KEY_TOASTS = "notify_toasts"
    private const val KEY_FOLLOWED_PREFIX = "followed_"
    private const val KEY_EPISODE_ALERTS = "episode_alerts"
    // App update notifications
    private const val KEY_UPDATE_AVAILABLE = "update_available"
    private const val KEY_UPDATE_VERSION = "update_version"
    private const val KEY_UPDATE_NOTES = "update_notes"
    private const val KEY_UPDATE_APK_URL = "update_apk_url"
    private const val KEY_UPDATE_APK_NAME = "update_apk_name"
    private const val KEY_UPDATE_APK_SIZE = "update_apk_size"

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
        saveEpisodeAlerts(c, getEpisodeAlerts(c).filterNot { it.series.seriesId == seriesId })
    }

    /** Actualiza el conteo conocido cuando el usuario abre la serie (marca los avisos como vistos). */
    fun markSeen(c: Context, item: MediaItemModel) {
        val count = item.seasons.values.sumOf { it.size }
        if (count <= 0) return
        val list = getFollowed(c)
        if (list.none { it.seriesId == item.id }) return
        saveFollowed(c, list.map { if (it.seriesId == item.id) it.copy(episodeCount = count) else it })
        saveEpisodeAlerts(c, getEpisodeAlerts(c).filterNot { it.series.seriesId == item.id })
    }

    fun getEpisodeAlerts(c: Context): List<NewEpisodesAlert> {
        val raw = prefs(c).getString(KEY_EPISODE_ALERTS, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<NewEpisodesAlert>>() {}.type
            gson.fromJson<List<NewEpisodesAlert>>(raw, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveEpisodeAlerts(c: Context, alerts: List<NewEpisodesAlert>) {
        if (alerts.isEmpty()) {
            prefs(c).edit().remove(KEY_EPISODE_ALERTS).apply()
        } else {
            prefs(c).edit().putString(KEY_EPISODE_ALERTS, gson.toJson(alerts)).apply()
        }
    }

    fun clearEpisodeAlerts(c: Context) {
        prefs(c).edit().remove(KEY_EPISODE_ALERTS).apply()
    }

    /** Hay avisos pendientes: actualización de la app, vencimiento próximo o episodios nuevos. */
    fun hasNotifications(c: Context): Boolean =
        isUpdateAvailable(c) || expiryWarning(c) != null || getEpisodeAlerts(c).isNotEmpty()

    /**
     * Consulta el servidor para las series seguidas y guarda los avisos para el indicador de la
     * pantalla principal. Si no hay red o falla una serie, conserva el aviso ya conocido.
     */
    suspend fun refreshEpisodeAlerts(c: Context): List<NewEpisodesAlert> = withContext(Dispatchers.IO) {
        val followed = getFollowed(c)
        if (!newEpisodesEnabled(c) || followed.isEmpty()) {
            saveEpisodeAlerts(c, emptyList())
            return@withContext emptyList()
        }
        if (!hasInternet(c)) return@withContext getEpisodeAlerts(c)
        if (XtreamManager.getSavedCredentials(c) == null) {
            saveEpisodeAlerts(c, emptyList())
            return@withContext emptyList()
        }
        val previous = getEpisodeAlerts(c).associateBy { it.series.seriesId }
        val alerts = mutableListOf<NewEpisodesAlert>()
        for (item in followed) {
            val base = MediaItemModel(id = item.seriesId, title = item.title, isSeries = true)
            val details = try {
                XtreamManager.loadSeriesDetails(base)
            } catch (_: Exception) {
                previous[item.seriesId]?.let { alerts += it }
                continue
            }
            if (details.seasons.isEmpty()) {
                previous[item.seriesId]?.let { alerts += it }
                continue
            }
            val count = details.seasons.values.sumOf { it.size }
            if (count > item.episodeCount && item.episodeCount > 0) {
                alerts += NewEpisodesAlert(item, count - item.episodeCount)
            }
        }
        saveEpisodeAlerts(c, alerts)
        alerts
    }

    private fun hasInternet(c: Context): Boolean {
        val cm = c.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** Consulta el servidor por cada serie seguida y devuelve las que tienen episodios nuevos. */
    suspend fun checkNewEpisodes(c: Context): List<NewEpisodesAlert> = withContext(Dispatchers.IO) {
        if (!newEpisodesEnabled(c)) return@withContext emptyList()
        if (getFollowed(c).isEmpty()) return@withContext emptyList()
        if (XtreamManager.getSavedCredentials(c) == null) return@withContext emptyList()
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

    // ==================== APP UPDATE NOTIFICATIONS ====================

    /** Guarda que hay una actualización disponible para mostrar badge y diálogo. */
    fun setUpdateAvailable(
        c: Context,
        versionName: String,
        notes: String,
        apkUrl: String,
        apkName: String,
        apkSizeBytes: Long
    ) {
        prefs(c).edit()
            .putBoolean(KEY_UPDATE_AVAILABLE, true)
            .putString(KEY_UPDATE_VERSION, versionName)
            .putString(KEY_UPDATE_NOTES, notes)
            .putString(KEY_UPDATE_APK_URL, apkUrl)
            .putString(KEY_UPDATE_APK_NAME, apkName)
            .putLong(KEY_UPDATE_APK_SIZE, apkSizeBytes)
            .apply()
    }

    /** Verifica si hay una actualización pendiente de mostrar. */
    fun isUpdateAvailable(c: Context): Boolean = prefs(c).getBoolean(KEY_UPDATE_AVAILABLE, false)

    /** Obtiene la versión de la actualización disponible. */
    fun getUpdateVersion(c: Context): String? = prefs(c).getString(KEY_UPDATE_VERSION, null)

    /** Obtiene las notas de la actualización. */
    fun getUpdateNotes(c: Context): String? = prefs(c).getString(KEY_UPDATE_NOTES, null)

    /** Obtiene la URL del APK. */
    fun getUpdateApkUrl(c: Context): String? = prefs(c).getString(KEY_UPDATE_APK_URL, null)

    /** Obtiene el nombre del archivo APK. */
    fun getUpdateApkName(c: Context): String? = prefs(c).getString(KEY_UPDATE_APK_NAME, null)

    /** Obtiene el tamaño del APK en bytes. */
    fun getUpdateApkSize(c: Context): Long = prefs(c).getLong(KEY_UPDATE_APK_SIZE, -1L)

    /** Reconstruye la información de la actualización guardada para mostrarla de nuevo. */
    fun getUpdateRelease(c: Context): GitHubUpdateManager.ReleaseInfo? {
        val version = getUpdateVersion(c)?.takeIf { it.isNotBlank() } ?: return null
        val apkUrl = getUpdateApkUrl(c)?.takeIf { it.isNotBlank() } ?: return null
        return GitHubUpdateManager.ReleaseInfo(
            tagName = "v$version",
            versionName = version,
            releaseName = "v$version",
            notes = getUpdateNotes(c).orEmpty(),
            apkUrl = apkUrl,
            apkName = getUpdateApkName(c)?.takeIf { it.isNotBlank() } ?: "tv-smart-$version.apk",
            apkSizeBytes = getUpdateApkSize(c),
            htmlUrl = ""
        )
    }

    /** Limpia la notificación de actualización (cuando se instala o se descarta). */
    fun clearUpdateAvailable(c: Context) {
        prefs(c).edit()
            .remove(KEY_UPDATE_AVAILABLE)
            .remove(KEY_UPDATE_VERSION)
            .remove(KEY_UPDATE_NOTES)
            .remove(KEY_UPDATE_APK_URL)
            .remove(KEY_UPDATE_APK_NAME)
            .remove(KEY_UPDATE_APK_SIZE)
            .apply()
    }

    /** Formatea el tamaño en MB. */
    fun formatSizeMb(bytes: Long): String {
        if (bytes <= 0L) return "Tamaño desconocido"
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(java.util.Locale.US, "%.1f MB", mb)
    }
}
