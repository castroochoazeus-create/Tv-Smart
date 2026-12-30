package com.example.tvsmart.xtream.model

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class XtreamCredentials(
    val serverUrl: String,
    val username: String,
    val password: String
) {
    val cleanServerUrl: String
        get() = serverUrl.trimEnd('/')

    fun getLiveStreamUrl(streamId: Int, extension: String = "m3u8"): String {
        return "$cleanServerUrl/live/$username/$password/$streamId.$extension"
    }

    fun getLiveTsStreamUrl(streamId: Int): String {
        return "$cleanServerUrl/live/$username/$password/$streamId.ts"
    }

    fun getVodStreamUrl(streamId: Int, extension: String = "mp4"): String {
        return "$cleanServerUrl/movie/$username/$password/$streamId.$extension"
    }
}

data class XtreamAuthResponse(
    @SerializedName("user_info")
    val userInfo: XtreamUserInfo? = null,
    @SerializedName("server_info")
    val serverInfo: XtreamServerInfo? = null
)

data class XtreamUserInfo(
    @SerializedName("username")
    val username: String? = null,
    @SerializedName("password")
    val password: String? = null,
    @SerializedName("message")
    val message: String? = null,
    @SerializedName("auth")
    val auth: Any? = null,
    @SerializedName("status")
    val status: String? = null,
    @SerializedName("exp_date")
    val expDate: Any? = null,
    @SerializedName("is_trial")
    val isTrial: Any? = null,
    @SerializedName("active_cons")
    val activeCons: Any? = null,
    @SerializedName("created_at")
    val createdAt: Any? = null,
    @SerializedName("max_connections")
    val maxConnections: Any? = null,
    @SerializedName("allowed_output_formats")
    val allowedOutputFormats: List<String>? = null
) {
    val isAuthenticated: Boolean
        get() {
            val authInt = when (auth) {
                is Number -> auth.toInt()
                is String -> auth.toIntOrNull() ?: if (auth.equals("true", true)) 1 else 0
                else -> 1
            }
            val statusActive = status == null || status.equals("Active", true) || status.equals("1", true)
            return authInt != 0 && statusActive
        }

    val formattedExpDate: String
        get() {
            val raw = expDate?.toString() ?: return "Ilimitada"
            if (raw.isBlank() || raw == "null" || raw == "0") return "Ilimitada"
            return try {
                val longVal = raw.toLongOrNull()
                if (longVal != null) {
                    val millis = if (longVal < 10000000000L) longVal * 1000 else longVal
                    val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                    sdf.format(java.util.Date(millis))
                } else {
                    raw
                }
            } catch (_: Exception) {
                raw
            }
        }
}

data class XtreamServerInfo(
    @SerializedName("url")
    val url: String? = null,
    @SerializedName("port")
    val port: String? = null,
    @SerializedName("https_port")
    val httpsPort: String? = null,
    @SerializedName("server_protocol")
    val serverProtocol: String? = null,
    @SerializedName("timezone")
    val timezone: String? = null,
    @SerializedName("timestamp_now")
    val timestampNow: Long? = null,
    @SerializedName("time_now")
    val timeNow: String? = null
)

data class XtreamCategory(
    @SerializedName("category_id")
    val categoryId: String? = null,
    @SerializedName("category_name")
    val categoryName: String? = null,
    @SerializedName("parent_id")
    val parentId: Any? = null
) {
    val id: String get() = categoryId.orEmpty()
    val name: String get() = categoryName?.trim().orEmpty().ifBlank { "Sin nombre" }
}

/*
 * Todos los campos que vienen del servidor son anulables: muchos paneles Xtream envían null,
 * números como texto o listas vacías en lugar de objetos. Antes un "name": null cerraba la app.
 */

data class XtreamVodStream(
    @SerializedName("stream_id") val streamId: Int = 0,
    @SerializedName("name") val name: String? = null,
    @SerializedName("stream_icon") val streamIcon: String? = null,
    @SerializedName("rating") val rating: String? = null,
    @SerializedName("category_id") val categoryId: String? = null,
    @SerializedName("container_extension") val containerExtension: String? = null,
    @SerializedName("added") val added: String? = null
)

data class XtreamSeries(
    @SerializedName("series_id") val seriesId: Int = 0,
    @SerializedName("name") val name: String? = null,
    @SerializedName("cover") val cover: String? = null,
    @SerializedName("rating") val rating: String? = null,
    @SerializedName("category_id") val categoryId: String? = null,
    @SerializedName("plot") val plot: String? = null,
    @SerializedName("cast") val cast: String? = null,
    @SerializedName("director") val director: String? = null,
    @SerializedName("genre") val genre: String? = null,
    @SerializedName("releaseDate") val releaseDate: String? = null,
    @SerializedName("last_modified") val lastModified: String? = null
)

data class XtreamLiveStream(
    @SerializedName("num")
    val num: Int? = null,
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("stream_type")
    val streamType: String? = "live",
    @SerializedName("stream_id")
    val streamId: Int = 0,
    @SerializedName("stream_icon")
    val streamIcon: String? = null,
    @SerializedName("epg_channel_id")
    val epgChannelId: String? = null,
    @SerializedName("category_id")
    val categoryId: String? = null,
    @SerializedName("custom_sid")
    val customSid: String? = null,
    @SerializedName("tv_archive")
    val tvArchive: Int? = null,
)

/** get_series_info: "episodes" e "info" pueden llegar como objeto o como lista vacía. */
data class XtreamSeriesInfo(
    @SerializedName("episodes") val episodes: JsonElement? = null,
    @SerializedName("info") val info: JsonElement? = null
)

/** get_vod_info */
data class XtreamVodInfo(
    @SerializedName("info") val info: JsonElement? = null,
    @SerializedName("movie_data") val movieData: JsonElement? = null
)

/** get_short_epg */
data class XtreamShortEpg(
    @SerializedName("epg_listings") val listings: JsonElement? = null
)
