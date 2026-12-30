package com.example.tvsmart.epg

import android.content.Context
import android.util.Base64
import com.example.tvsmart.epg.model.EpgProgramItem
import com.example.tvsmart.model.ChannelItem
import com.example.tvsmart.model.EpgProgram
import com.example.tvsmart.xtream.XtreamManager
import com.google.gson.JsonElement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.InputStream
import java.io.PushbackInputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

/**
 * Guía de programación real.
 *
 * - Por defecto usa `get_short_epg` del propio servidor Xtream por canal (liviano y exacto).
 * - "Sincronizar XMLTV" descarga la guía completa, pero solo guarda los canales de la lista y
 *   una ventana de -6 h / +24 h, para no agotar la memoria del TV box.
 * - Si no hay guía, la interfaz muestra "Sin información de guía" (ya no inventa programas).
 */
object EpgManager {

    private val epgCache = ConcurrentHashMap<String, List<EpgProgramItem>>()
    private val lastShortFetch = ConcurrentHashMap<String, Long>()
    private const val SHORT_EPG_REFRESH_MS = 20 * 60 * 1000L

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    private fun keysFor(channel: ChannelItem): List<String> =
        listOfNotNull(channel.epgChannelId?.takeIf { it.isNotBlank() }, "sid:${channel.id}")

    private fun cachedPrograms(channel: ChannelItem): List<EpgProgramItem>? {
        for (key in keysFor(channel)) {
            val list = epgCache[key]
            if (!list.isNullOrEmpty() && list.any { it.endTimeEpoch > System.currentTimeMillis() }) return list
        }
        return null
    }

    /** Descarga (si hace falta) la guía corta del canal. Devuelve la programación disponible. */
    suspend fun loadForChannel(channel: ChannelItem): List<EpgProgramItem> {
        if (!channel.isLive) return emptyList()
        cachedPrograms(channel)?.let { return it }
        val key = "sid:${channel.id}"
        val last = lastShortFetch[key] ?: 0L
        if (System.currentTimeMillis() - last < SHORT_EPG_REFRESH_MS) return emptyList()
        lastShortFetch[key] = System.currentTimeMillis()

        val result = withContext(Dispatchers.IO) { XtreamManager.getShortEpg(channel.id) }
        val programs = result.getOrNull()?.listings?.let { parseShortEpg(it, key) }.orEmpty()
        if (programs.isNotEmpty()) epgCache[key] = programs
        return programs
    }

    private fun parseShortEpg(listings: JsonElement, channelKey: String): List<EpgProgramItem> {
        if (!listings.isJsonArray) return emptyList()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val items = mutableListOf<EpgProgramItem>()
        for (el in listings.asJsonArray) {
            if (!el.isJsonObject) continue
            val obj = el.asJsonObject
            fun s(name: String): String? = obj.get(name)?.takeIf { it.isJsonPrimitive }?.asString
            val start = s("start_timestamp")?.toLongOrNull()?.times(1000)
                ?: s("start")?.let { runCatching { dateFormat.parse(it)?.time }.getOrNull() }
                ?: continue
            val end = s("stop_timestamp")?.toLongOrNull()?.times(1000)
                ?: s("end")?.let { runCatching { dateFormat.parse(it)?.time }.getOrNull() }
                ?: continue
            if (end <= start) continue
            val title = decode(s("title"))
            if (title.isBlank()) continue
            items += EpgProgramItem(
                channelId = channelKey,
                title = title,
                description = decode(s("description")).ifBlank { null },
                startTimeEpoch = start,
                endTimeEpoch = end
            )
        }
        return items.sortedBy { it.startTimeEpoch }
    }

    /** Los títulos de get_short_epg llegan en Base64; si no lo están se devuelven tal cual. */
    private fun decode(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return try {
            val bytes = Base64.decode(raw, Base64.DEFAULT)
            val text = String(bytes, Charsets.UTF_8)
            if (text.any { it.isISOControl() && it != '\n' && it != '\r' && it != '\t' }) raw else text.trim()
        } catch (_: Exception) {
            raw.trim()
        }
    }

    suspend fun syncXmltv(
        context: Context,
        serverUrl: String,
        username: String,
        password: String,
        wantedChannelIds: Set<String>? = null
    ): Result<Int> = withContext(Dispatchers.IO) {
        val cleanUrl = serverUrl.trimEnd('/')
        val xmltvUrl = "$cleanUrl/xmltv.php?username=$username&password=$password"

        try {
            val userAgent = com.example.tvsmart.util.UserAgentManager.getUserAgent(context)
            val request = Request.Builder()
                .url(xmltvUrl)
                .addHeader("User-Agent", userAgent)
                .build()

            httpClient.newCall(request).execute().use { response ->
                val body = response.body
                if (!response.isSuccessful || body == null) {
                    return@withContext Result.failure(Exception("Error al descargar EPG: HTTP ${response.code}"))
                }
                val now = System.currentTimeMillis()
                val parsed = XmltvParser.parse(
                    getDecompressedStream(body.byteStream()),
                    wantedChannelIds,
                    fromMs = now - 6 * 3600_000L,
                    toMs = now + 24 * 3600_000L
                )
                epgCache.putAll(parsed)
                Result.success(parsed.values.sumOf { it.size })
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun getDecompressedStream(input: InputStream): InputStream {
        val pb = PushbackInputStream(input, 2)
        val signature = ByteArray(2)
        val read = pb.read(signature)
        if (read > 0) {
            pb.unread(signature, 0, read)
        }
        val isGzip = read == 2 && signature[0] == 0x1f.toByte() && signature[1] == 0x8b.toByte()
        return if (isGzip) GZIPInputStream(pb) else pb
    }

    /** Resumen "ahora / siguiente" del canal, o null si no hay guía. */
    fun getEpgSummary(channel: ChannelItem): EpgProgram? {
        val programs = cachedPrograms(channel) ?: return null
        val now = System.currentTimeMillis()
        val current = programs.firstOrNull { now in it.startTimeEpoch until it.endTimeEpoch }
            ?: programs.firstOrNull { it.startTimeEpoch > now }
            ?: return null
        val next = programs.firstOrNull { it.startTimeEpoch >= current.endTimeEpoch }
        return EpgProgram(
            currentTitle = current.title,
            currentTimeRange = current.formattedTimeRange,
            progressPercent = current.progressPercent,
            nextTitle = next?.title ?: "Sin información",
            nextTimeRange = next?.formattedTimeRange ?: "--:--"
        )
    }

    /** Programación disponible para el diálogo de guía (puede estar vacía). */
    fun getDaySchedule(channel: ChannelItem): List<EpgProgramItem> = cachedPrograms(channel).orEmpty()

    fun hasCachedEpg(): Boolean = epgCache.isNotEmpty()

    fun clear() {
        epgCache.clear()
        lastShortFetch.clear()
    }
}
