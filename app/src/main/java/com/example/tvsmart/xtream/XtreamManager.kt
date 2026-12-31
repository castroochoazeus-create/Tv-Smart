package com.example.tvsmart.xtream

import android.content.Context
import android.content.SharedPreferences
import com.example.tvsmart.model.ChannelItem
import com.example.tvsmart.model.EpisodeModel
import com.example.tvsmart.model.MediaItemModel
import com.example.tvsmart.xtream.api.XtreamCodesApi
import com.example.tvsmart.xtream.model.XtreamAuthResponse
import com.example.tvsmart.xtream.model.XtreamCategory
import com.example.tvsmart.xtream.model.XtreamCredentials
import com.example.tvsmart.xtream.model.XtreamLiveStream
import com.example.tvsmart.xtream.model.XtreamSeries
import com.example.tvsmart.xtream.model.XtreamServerProfile
import com.example.tvsmart.xtream.model.XtreamShortEpg
import com.example.tvsmart.xtream.model.XtreamVodStream
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

object XtreamManager {

    private const val PREFS_XTREAM = "xtream_credentials"
    private const val KEY_SERVER_URL = "xtream_server_url"
    private const val KEY_USERNAME = "xtream_username"
    private const val KEY_PASSWORD = "xtream_password"
    private const val KEY_EXP_DATE = "xtream_exp_date"
    private const val KEY_STATUS = "xtream_status"
    private const val KEY_MAX_CONNECTIONS = "xtream_max_connections"
    private const val KEY_ACTIVE_CONNECTIONS = "xtream_active_connections"

    // Multi-server storage
    private const val KEY_SERVERS_JSON = "xtream_servers_json"
    private const val KEY_ACTIVE_SERVER_ID = "xtream_active_server_id"
    /** true cuando el usuario cerró la sesión: hay servidores guardados pero ninguno activo. */
    private const val KEY_LOGGED_OUT = "xtream_logged_out"
    private const val KEY_LEGACY_CLEANED = "legacy_cache_cleaned_v2"

    /** Scope used by favorites/history while no server is connected. */
    const val DEMO_SCOPE_ID = "__demo__"

    /** Tiempo que se reutilizan en memoria las listas descargadas del servidor. */
    private const val CATALOG_TTL_MS = 30 * 60 * 1000L

    private val gson = Gson()

    private var activeApi: XtreamCodesApi? = null
    private var activeCredentials: XtreamCredentials? = null
    private val apiCache = ConcurrentHashMap<String, XtreamCodesApi>()

    @Volatile
    private var currentUserAgent: String = com.example.tvsmart.util.UserAgentManager.DEFAULT_USER_AGENT

    fun updateUserAgent(ua: String) {
        currentUserAgent = ua
    }

    /*
     * Nota: ya no se registra el tráfico HTTP. El interceptor anterior escribía en logcat las URLs
     * completas, que incluyen usuario y contraseña del cliente.
     */
    private val okHttpClient: OkHttpClient by lazy {
        // Muchos servidores IPTV usan certificados autofirmados.
        val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
        })

        val sslContext = SSLContext.getInstance("TLS").apply {
            init(null, trustAllCerts, SecureRandom())
        }

        OkHttpClient.Builder()
            .sslSocketFactory(sslContext.socketFactory, trustAllCerts[0] as X509TrustManager)
            .hostnameVerifier { _, _ -> true }
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", currentUserAgent)
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    /** Las instancias de Retrofit se reutilizan: antes se creaba una nueva en cada llamada. */
    private fun getApi(serverUrl: String): XtreamCodesApi {
        val baseUrl = if (serverUrl.endsWith("/")) serverUrl else "$serverUrl/"
        return apiCache.getOrPut(baseUrl) {
            Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(XtreamCodesApi::class.java)
        }
    }

    // ---------------------------------------------------------------------------------------
    // Multi-server management
    // ---------------------------------------------------------------------------------------

    private fun prefs(context: Context): SharedPreferences {
        val prefs = context.getSharedPreferences(PREFS_XTREAM, Context.MODE_PRIVATE)
        cleanLegacyCache(prefs)
        return prefs
    }

    /**
     * Las versiones anteriores guardaban la lista completa de canales (miles de entradas) dentro
     * de este SharedPreferences. Eso hacía lenta cada lectura de credenciales; se elimina una vez.
     */
    private fun cleanLegacyCache(prefs: SharedPreferences) {
        if (prefs.getBoolean(KEY_LEGACY_CLEANED, false)) return
        val editor = prefs.edit()
        prefs.all.keys
            .filter { it.startsWith("channels_cache_") || it == "cached_recommendations_json" }
            .forEach { editor.remove(it) }
        editor.putBoolean(KEY_LEGACY_CLEANED, true).apply()
    }

    /**
     * Returns every saved account. The old single-account storage is migrated transparently on
     * first use so users do not lose their current session or favorites.
     */
    fun getServers(context: Context): List<XtreamServerProfile> {
        val prefs = prefs(context)
        val raw = prefs.getString(KEY_SERVERS_JSON, null)
        if (!raw.isNullOrBlank()) {
            return try {
                val type = object : TypeToken<List<XtreamServerProfile>>() {}.type
                gson.fromJson<List<XtreamServerProfile>>(raw, type)?.filterNotNull() ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        }
        return migrateLegacyAccount(prefs)
    }

    private fun migrateLegacyAccount(prefs: SharedPreferences): List<XtreamServerProfile> {
        val server = prefs.getString(KEY_SERVER_URL, null)
        val user = prefs.getString(KEY_USERNAME, null)
        val pass = prefs.getString(KEY_PASSWORD, null)
        if (server.isNullOrBlank() || user.isNullOrBlank() || pass.isNullOrBlank()) {
            return emptyList()
        }

        // Empty id = account migrated from the old single-server version. This keeps the
        // favorites/history rows created by previous versions linked to this account.
        val legacy = XtreamServerProfile(
            id = "",
            serverUrl = server.trimEnd('/'),
            username = user,
            password = pass,
            expDate = prefs.getString(KEY_EXP_DATE, null),
            status = prefs.getString(KEY_STATUS, null),
            maxConnections = prefs.getString(KEY_MAX_CONNECTIONS, null),
            activeConnections = prefs.getString(KEY_ACTIVE_CONNECTIONS, null)
        )
        persistServers(prefs, listOf(legacy), legacy.id)
        return listOf(legacy)
    }

    private fun persistServers(
        prefs: SharedPreferences,
        servers: List<XtreamServerProfile>,
        activeId: String?
    ) {
        val editor = prefs.edit()
        editor.putString(KEY_SERVERS_JSON, gson.toJson(servers))
        if (activeId == null) {
            editor.remove(KEY_ACTIVE_SERVER_ID)
        } else {
            editor.putString(KEY_ACTIVE_SERVER_ID, activeId)
        }
        editor.apply()
    }

    fun isLoggedOut(context: Context): Boolean = prefs(context).getBoolean(KEY_LOGGED_OUT, false)

    fun getActiveServerId(context: Context): String? = getActiveServer(context)?.id

    /** Favorites/history scope for the currently active server. */
    fun getContentScopeId(context: Context): String =
        getActiveServerId(context) ?: DEMO_SCOPE_ID

    /** Identifica la conexión activa; cambia si se editan servidor, usuario o contraseña. */
    fun getActiveConnectionKey(context: Context): String {
        val profile = getActiveServer(context) ?: return DEMO_SCOPE_ID
        return "${profile.id}|${profile.serverUrl}|${profile.username}|${profile.password}"
    }

    fun getActiveServer(context: Context): XtreamServerProfile? {
        val prefs = prefs(context)
        if (prefs.getBoolean(KEY_LOGGED_OUT, false)) return null
        val servers = getServers(context)
        if (servers.isEmpty()) return null
        val activeId = prefs.getString(KEY_ACTIVE_SERVER_ID, null)
        val active = servers.firstOrNull { it.id == activeId } ?: servers.first()
        if (active.id != activeId) {
            persistServers(prefs, servers, active.id)
        }
        return active
    }

    fun getSavedCredentials(context: Context): XtreamCredentials? {
        updateUserAgent(com.example.tvsmart.util.UserAgentManager.getUserAgent(context))
        val profile = getActiveServer(context)
        if (profile == null) {
            activeCredentials = null
            activeApi = null
            return null
        }
        val creds = profile.toCredentials()
        if (activeCredentials != creds) {
            clearCatalogCache()
        }
        activeCredentials = creds
        activeApi = getApi(creds.cleanServerUrl)
        return creds
    }

    fun saveCredentials(
        context: Context,
        credentials: XtreamCredentials,
        auth: XtreamAuthResponse?
    ): XtreamServerProfile {
        val cleanUrl = credentials.cleanServerUrl
        val prefs = prefs(context)
        val servers = getServers(context).toMutableList()

        val existingIndex = servers.indexOfFirst {
            it.serverUrl.trimEnd('/').equals(cleanUrl, ignoreCase = true) &&
                it.username.equals(credentials.username, ignoreCase = true)
        }
        val id = if (existingIndex >= 0) {
            servers[existingIndex].id
        } else {
            buildServerId(cleanUrl, credentials.username)
        }

        val profile = XtreamServerProfile(
            id = id,
            serverUrl = cleanUrl,
            username = credentials.username,
            password = credentials.password,
            expDate = auth?.userInfo?.expDate?.toString(),
            status = auth?.userInfo?.status?.toString(),
            maxConnections = auth?.userInfo?.maxConnections?.toString(),
            activeConnections = auth?.userInfo?.activeCons?.toString()
        )

        if (existingIndex >= 0) {
            servers[existingIndex] = profile
        } else {
            servers.add(profile)
        }
        persistServers(prefs, servers, profile.id)
        prefs.edit().putBoolean(KEY_LOGGED_OUT, false).apply()

        clearCatalogCache()
        activeCredentials = credentials.copy(serverUrl = cleanUrl)
        activeApi = getApi(cleanUrl)
        return profile
    }

    /** Edita los datos de un servidor guardado conservando su id, favoritos e historial. */
    fun updateServer(
        context: Context,
        serverId: String,
        credentials: XtreamCredentials,
        auth: XtreamAuthResponse?
    ): XtreamServerProfile {
        val prefs = prefs(context)
        val servers = getServers(context).toMutableList()
        val index = servers.indexOfFirst { it.id == serverId }
        if (index < 0) return saveCredentials(context, credentials, auth)

        val cleanUrl = credentials.cleanServerUrl
        val wasActive = getActiveServerId(context) == serverId
        val updated = servers[index].copy(
            serverUrl = cleanUrl,
            username = credentials.username,
            password = credentials.password,
            expDate = auth?.userInfo?.expDate?.toString(),
            status = auth?.userInfo?.status?.toString(),
            maxConnections = auth?.userInfo?.maxConnections?.toString(),
            activeConnections = auth?.userInfo?.activeCons?.toString()
        )
        servers[index] = updated
        persistServers(prefs, servers, prefs.getString(KEY_ACTIVE_SERVER_ID, null))
        deleteChannelCacheFile(context, serverId)
        if (wasActive) {
            clearCatalogCache()
            activeCredentials = credentials.copy(serverUrl = cleanUrl)
            activeApi = getApi(cleanUrl)
            updateUserAgent(com.example.tvsmart.util.UserAgentManager.getUserAgent(context))
        }
        return updated
    }

    /** Actualiza desde el servidor estado, vencimiento y conexiones de la cuenta activa. */
    suspend fun refreshActiveServerInfo(context: Context): XtreamServerProfile? {
        val activeId = getActiveServerId(context) ?: return null
        val profile = getServers(context).firstOrNull { it.id == activeId } ?: return null
        val creds = profile.toCredentials()
        val auth = authenticate(creds.serverUrl, creds.username, creds.password).getOrNull() ?: return profile
        val prefs = prefs(context)
        val servers = getServers(context).toMutableList()
        val index = servers.indexOfFirst { it.id == activeId }
        if (index < 0) return profile
        val current = servers[index]
        val userInfo = auth.userInfo
        val updated = current.copy(
            expDate = userInfo?.expDate?.toString() ?: current.expDate,
            status = userInfo?.status?.toString() ?: current.status,
            maxConnections = userInfo?.maxConnections?.toString() ?: current.maxConnections,
            activeConnections = userInfo?.activeCons?.toString() ?: current.activeConnections
        )
        servers[index] = updated
        persistServers(prefs, servers, prefs.getString(KEY_ACTIVE_SERVER_ID, null))
        return updated
    }

    /** Switches the active account and reloads the API client for it. */
    fun setActiveServer(context: Context, serverId: String): Boolean {
        val prefs = prefs(context)
        val servers = getServers(context)
        val profile = servers.firstOrNull { it.id == serverId } ?: return false
        persistServers(prefs, servers, profile.id)
        prefs.edit().putBoolean(KEY_LOGGED_OUT, false).apply()

        clearCatalogCache()
        val creds = profile.toCredentials()
        activeCredentials = creds
        activeApi = getApi(creds.cleanServerUrl)
        updateUserAgent(com.example.tvsmart.util.UserAgentManager.getUserAgent(context))
        return true
    }

    /**
     * Removes an account from storage (logout). Call [purgeServerContent] to also delete the
     * favorites/history that belong to it.
     */
    fun removeServer(context: Context, serverId: String): XtreamServerProfile? {
        val prefs = prefs(context)
        val servers = getServers(context).toMutableList()
        val removed = servers.firstOrNull { it.id == serverId } ?: return null
        val wasActive = getActiveServerId(context) == serverId

        servers.removeAll { it.id == serverId }
        val newActiveId = when {
            servers.isEmpty() -> null
            wasActive -> servers.first().id
            else -> prefs.getString(KEY_ACTIVE_SERVER_ID, null)
        }
        persistServers(prefs, servers, newActiveId)
        deleteChannelCacheFile(context, serverId)

        if (wasActive) {
            clearCatalogCache()
            val newActive = servers.firstOrNull { it.id == newActiveId }
            if (newActive != null) {
                val creds = newActive.toCredentials()
                activeCredentials = creds
                activeApi = getApi(creds.cleanServerUrl)
            } else {
                activeCredentials = null
                activeApi = null
            }
        }
        return removed
    }

    /** Deletes all favorites/history belonging to a server (called right after logout). */
    suspend fun purgeServerContent(context: Context, serverId: String) {
        val dao = com.example.tvsmart.db.AppDatabase.getInstance(context).appDao()
        dao.clearFavoritesForServer(serverId)
        dao.clearHistoryForServer(serverId)
    }

    /**
     * Cierra la sesión activa SIN borrar el servidor ni su contenido. Antes solo quitaba el id
     * activo y la app volvía a tomar el primer servidor, así que la sesión nunca se cerraba.
     */
    fun logoutActiveServer(context: Context) {
        prefs(context).edit().putBoolean(KEY_LOGGED_OUT, true).apply()
        clearCatalogCache()
        activeCredentials = null
        activeApi = null
    }

    // ---------------------------------------------------------------------------------------
    // Caché de canales en archivo (fuera del hilo principal)
    // ---------------------------------------------------------------------------------------

    private fun channelCacheFile(context: Context, serverId: String): File {
        val name = "channels_" + sha1(serverId.ifBlank { "legacy" }) + ".json"
        return File(context.filesDir, name)
    }

    private fun deleteChannelCacheFile(context: Context, serverId: String) {
        try {
            channelCacheFile(context, serverId).delete()
        } catch (_: Exception) {
        }
    }

    suspend fun cacheChannels(context: Context, serverId: String, channels: List<ChannelItem>) =
        withContext(Dispatchers.IO) {
            try {
                val file = channelCacheFile(context, serverId)
                val tmp = File(file.parentFile, file.name + ".tmp")
                tmp.writeText(gson.toJson(channels.map { it.copy(media = null) }))
                if (!tmp.renameTo(file)) {
                    file.writeText(tmp.readText())
                    tmp.delete()
                }
            } catch (_: Exception) {
            }
        }

    suspend fun getCachedChannels(context: Context, serverId: String): List<ChannelItem> =
        withContext(Dispatchers.IO) {
            try {
                val file = channelCacheFile(context, serverId)
                if (!file.exists()) return@withContext emptyList()
                val type = object : TypeToken<List<ChannelItem>>() {}.type
                gson.fromJson<List<ChannelItem>>(file.readText(), type)
                    ?.filter { it.id.isNotBlank() && it.streamUrl.isNotBlank() }
                    ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        }

    private fun buildServerId(cleanUrl: String, username: String): String =
        "$cleanUrl|$username"

    private fun sha1(text: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(text.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    // ---------------------------------------------------------------------------------------
    // Account information
    // ---------------------------------------------------------------------------------------

    fun formatExpirationDate(expStr: String?): String {
        if (expStr.isNullOrBlank() || expStr == "null" || expStr == "0") return "Ilimitada"
        return try {
            val longVal = expStr.toDoubleOrNull()?.toLong()
            if (longVal != null) {
                val millis = if (longVal < 10000000000L) longVal * 1000 else longVal
                val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                sdf.format(java.util.Date(millis))
            } else {
                expStr
            }
        } catch (_: Exception) {
            expStr
        }
    }

    /** Días que faltan para el vencimiento de la cuenta activa, o null si es ilimitada. */
    fun daysUntilExpiration(context: Context): Long? {
        val raw = getActiveServer(context)?.expDate ?: return null
        val longVal = raw.toDoubleOrNull()?.toLong() ?: return null
        if (longVal <= 0) return null
        val millis = if (longVal < 10000000000L) longVal * 1000 else longVal
        return (millis - System.currentTimeMillis()) / (24 * 60 * 60 * 1000L)
    }

    fun getAccountInfo(context: Context): Map<String, String?> {
        val profile = getActiveServer(context)
        if (profile == null) {
            return mapOf(
                "server" to null,
                "username" to null,
                "exp_date" to null,
                "status" to null,
                "max_connections" to null,
                "active_connections" to null,
                "servers_count" to getServers(context).size.toString()
            )
        }
        return mapOf(
            "server" to profile.serverUrl,
            "username" to profile.username,
            "exp_date" to formatExpirationDate(profile.expDate),
            "status" to profile.status,
            "max_connections" to profile.maxConnections,
            "active_connections" to profile.activeConnections,
            "servers_count" to getServers(context).size.toString()
        )
    }

    /** Removes every saved account. Kept for compatibility; the UI logs out one server at a time. */
    fun clearCredentials(context: Context) {
        activeCredentials = null
        activeApi = null
        clearCatalogCache()
        prefs(context).edit().clear().apply()
    }

    suspend fun authenticate(
        serverUrl: String,
        username: String,
        password: String
    ): Result<XtreamAuthResponse> {
        return try {
            var cleanUrl = serverUrl.trim().trimEnd('/')
            if (!cleanUrl.startsWith("http://", true) && !cleanUrl.startsWith("https://", true)) {
                cleanUrl = "http://$cleanUrl"
            }
            val api = getApi(cleanUrl)
            val response = api.authenticate(username, password)
            val body = response.body()
            if (response.isSuccessful && body != null) {
                if (body.userInfo?.isAuthenticated == true) {
                    Result.success(body)
                } else {
                    val msg = body.userInfo?.message ?: "Usuario o contraseña inválidos"
                    Result.failure(Exception(msg))
                }
            } else {
                Result.failure(Exception("Error de servidor HTTP ${response.code()}"))
            }
        } catch (e: Throwable) {
            Result.failure(Exception(friendlyError(e)))
        }
    }

    /** Normaliza la URL escrita por el usuario (agrega http:// si falta). */
    fun normalizeServerUrl(serverUrl: String): String {
        var clean = serverUrl.trim().trimEnd('/')
        if (!clean.startsWith("http://", true) && !clean.startsWith("https://", true)) {
            clean = "http://$clean"
        }
        return clean
    }

    private fun friendlyError(e: Throwable): String = when (e) {
        is java.net.UnknownHostException -> "No se encontró el servidor. Revisa la URL o tu conexión."
        is java.net.SocketTimeoutException -> "El servidor tardó demasiado en responder (servidor saturado)."
        is java.net.ConnectException -> "No se pudo conectar con el servidor."
        is javax.net.ssl.SSLException -> "Error de conexión segura (SSL) con el servidor."
        is com.google.gson.JsonParseException, is com.google.gson.stream.MalformedJsonException -> "Respuesta inválida del servidor."
        else -> e.message ?: "Error de conexión"
    }

    // ---------------------------------------------------------------------------------------
    // Catálogo (con caché en memoria para no descargar lo mismo una y otra vez)
    // ---------------------------------------------------------------------------------------

    private data class CacheEntry<T>(val data: T, val time: Long)

    private val catalogCache = ConcurrentHashMap<String, CacheEntry<Any>>()
    private val catalogMutex = Mutex()

    private fun clearCatalogCache() {
        catalogCache.clear()
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T : Any> cached(
        key: String,
        loader: suspend () -> Result<T>
    ): Result<T> {
        val now = System.currentTimeMillis()
        (catalogCache[key])?.let { entry ->
            if (now - entry.time < CATALOG_TTL_MS) return Result.success(entry.data as T)
        }
        return catalogMutex.withLock {
            (catalogCache[key])?.let { entry ->
                if (System.currentTimeMillis() - entry.time < CATALOG_TTL_MS) {
                    return@withLock Result.success(entry.data as T)
                }
            }
            val result = try { loader() } catch (e: Throwable) { Result.failure(e) }
            result.onSuccess { catalogCache[key] = CacheEntry(it as Any, System.currentTimeMillis()) }
            result
        }
    }

    /** Fuerza a descargar de nuevo el catálogo la próxima vez (botón "actualizar"). */
    fun invalidateCatalog() = clearCatalogCache()

    private suspend fun <T> call(
        errorLabel: String,
        block: suspend (XtreamCodesApi, XtreamCredentials) -> Response<T>
    ): Result<T> {
        val creds = activeCredentials ?: return Result.failure(Exception("Sin credenciales activas"))
        val api = activeApi ?: return Result.failure(Exception("API no inicializada"))
        return try {
            val response = block(api, creds)
            val body = response.body()
            if (response.isSuccessful && body != null) {
                Result.success(body)
            } else {
                Result.failure(Exception("$errorLabel: HTTP ${response.code()}"))
            }
        } catch (e: Throwable) {
            Result.failure(Exception(friendlyError(e)))
        }
    }

    suspend fun getLiveCategories(): Result<List<XtreamCategory>> = cached("live_cats") {
        call("Error al cargar categorías") { api, c -> api.getLiveCategories(c.username, c.password) }
    }

    suspend fun getVodCategories(): Result<List<XtreamCategory>> = cached("vod_cats") {
        call("Error al cargar categorías de películas") { api, c -> api.getVodCategories(c.username, c.password) }
    }

    suspend fun getSeriesCategories(): Result<List<XtreamCategory>> = cached("series_cats") {
        call("Error al cargar categorías de series") { api, c -> api.getSeriesCategories(c.username, c.password) }
    }

    suspend fun getLiveStreams(categoryId: String? = null): Result<List<XtreamLiveStream>> =
        cached("live_${categoryId.orEmpty()}") {
            call("Error al cargar canales") { api, c ->
                api.getLiveStreams(username = c.username, password = c.password, categoryId = categoryId)
            }
        }

    suspend fun getVodStreams(categoryId: String? = null): Result<List<XtreamVodStream>> =
        cached("vod_${categoryId.orEmpty()}") {
            call("Error al cargar películas") { api, c ->
                api.getVodStreams(c.username, c.password, categoryId = categoryId)
            }
        }

    suspend fun getSeriesStreams(categoryId: String? = null): Result<List<XtreamSeries>> =
        cached("series_${categoryId.orEmpty()}") {
            call("Error al cargar series") { api, c ->
                api.getSeries(c.username, c.password, categoryId = categoryId)
            }
        }

    suspend fun getSeriesInfo(seriesId: String): Result<com.example.tvsmart.xtream.model.XtreamSeriesInfo> =
        call("Error al cargar info de serie") { api, c ->
            api.getSeriesInfo(c.username, c.password, seriesId = seriesId)
        }

    suspend fun getShortEpg(streamId: String): Result<XtreamShortEpg> =
        call("Error al cargar EPG") { api, c -> api.getShortEpg(c.username, c.password, streamId = streamId) }

    fun mapToChannelItems(
        streams: List<XtreamLiveStream>,
        credentials: XtreamCredentials
    ): List<ChannelItem> {
        val badgeColors = listOf(
            "#8E24AA", "#D32F2F", "#0288D1", "#37474F",
            "#1565C0", "#00838F", "#C2185B", "#E65100"
        )

        return streams
            .filter { it.streamId > 0 }
            .mapIndexed { index, stream ->
                val name = stream.name?.trim().orEmpty().ifBlank { "Canal ${stream.streamId}" }
                ChannelItem(
                    id = stream.streamId.toString(),
                    name = name,
                    badgeText = extractBadgeText(name),
                    badgeColorHex = badgeColors[index % badgeColors.size],
                    streamUrl = credentials.getLiveStreamUrl(stream.streamId, "ts"),
                    logoUrl = stream.streamIcon?.takeIf { it.isNotBlank() },
                    categoryId = stream.categoryId?.takeIf { it.isNotBlank() } ?: "tv",
                    epgChannelId = stream.epgChannelId?.takeIf { it.isNotBlank() }
                )
            }
    }

    private fun extractBadgeText(channelName: String): String {
        val words = channelName.trim().split(" ", ":", "|", "-", "/")
            .filter {
                it.isNotBlank() && !it.equals("HD", true) && !it.equals("FHD", true) &&
                    !it.equals("4K", true) && !it.equals("VIP", true)
            }
        return if (words.isNotEmpty()) words[0].take(7).uppercase() else "TV"
    }

    fun cleanRating(raw: String?): String {
        val value = raw?.trim()?.replace(',', '.')?.toDoubleOrNull() ?: return ""
        if (value <= 0.0) return ""
        val normalized = if (value > 10.0) value / 10.0 else value
        return String.format(java.util.Locale.US, "%.1f", normalized)
    }

    fun mapVodToMediaItems(
        vods: List<XtreamVodStream>,
        credentials: XtreamCredentials
    ): List<MediaItemModel> {
        return vods.filter { it.streamId > 0 }.map { vod ->
            val ext = vod.containerExtension?.takeIf { it.isNotBlank() } ?: "mp4"
            MediaItemModel(
                id = vod.streamId.toString(),
                title = vod.name?.trim().orEmpty().ifBlank { "Película ${vod.streamId}" },
                rating = cleanRating(vod.rating),
                posterUrl = vod.streamIcon?.takeIf { it.isNotBlank() },
                streamUrl = credentials.getVodStreamUrl(vod.streamId, ext),
                isSeries = false,
                categoryId = vod.categoryId,
                containerExtension = ext
            )
        }
    }

    fun mapSeriesToMediaItems(
        seriesList: List<XtreamSeries>,
        @Suppress("UNUSED_PARAMETER") credentials: XtreamCredentials
    ): List<MediaItemModel> {
        return seriesList.filter { it.seriesId > 0 }.map { series ->
            MediaItemModel(
                id = series.seriesId.toString(),
                title = series.name?.trim().orEmpty().ifBlank { "Serie ${series.seriesId}" },
                rating = cleanRating(series.rating),
                releaseDate = series.releaseDate.orEmpty(),
                genres = splitList(series.genre),
                director = series.director.orEmpty(),
                actors = series.cast.orEmpty(),
                synopsis = series.plot.orEmpty(),
                posterUrl = series.cover?.takeIf { it.isNotBlank() },
                // Las series no tienen URL propia: se reproduce el episodio elegido.
                streamUrl = "",
                isSeries = true,
                categoryId = series.categoryId
            )
        }
    }

    // ---------------------------------------------------------------------------------------
    // Detalles reales (get_vod_info / get_series_info)
    // ---------------------------------------------------------------------------------------

    /** Completa la película con sinopsis, reparto, director, géneros, fondo, etc. */
    suspend fun loadMovieDetails(item: MediaItemModel): MediaItemModel {
        val creds = activeCredentials ?: return item
        val result = call("Error al cargar película") { api, c ->
            api.getVodInfo(c.username, c.password, vodId = item.id)
        }
        val body = result.getOrNull() ?: return item
        val info = body.info.asObjectOrNull()
        val movieData = body.movieData.asObjectOrNull()

        val ext = movieData.str("container_extension") ?: item.containerExtension ?: "mp4"
        val streamId = movieData.str("stream_id")?.toIntOrNull() ?: item.id.toIntOrNull()
        val streamUrl = if (streamId != null) creds.getVodStreamUrl(streamId, ext) else item.streamUrl

        if (info == null) return item.copy(streamUrl = streamUrl)
        val backdrop = firstUrl(info.get("backdrop_path")) ?: info.str("cover_big")
        return item.copy(
            title = item.title.ifBlank { info.str("name").orEmpty() },
            rating = cleanRating(info.str("rating")).ifBlank { item.rating },
            country = info.str("country").orEmpty(),
            releaseDate = info.str("releasedate", "release_date", "releaseDate").orEmpty(),
            originalTitle = info.str("o_name", "original_name")?.takeIf { !it.equals(item.title, true) },
            genres = splitList(info.str("genre")),
            director = info.str("director").orEmpty(),
            actors = info.str("cast", "actors").orEmpty(),
            synopsis = info.str("plot", "description").orEmpty(),
            posterUrl = item.posterUrl ?: info.str("movie_image", "cover_big"),
            backdropUrl = backdrop ?: item.posterUrl,
            streamUrl = streamUrl,
            durationText = info.str("duration").orEmpty(),
            containerExtension = ext,
            hasCc = false
        )
    }

    /** Completa la serie con sus temporadas y episodios (incluye la temporada en cada episodio). */
    suspend fun loadSeriesDetails(item: MediaItemModel): MediaItemModel {
        val creds = activeCredentials ?: return item
        val body = getSeriesInfo(item.id).getOrNull() ?: return item
        val info = body.info.asObjectOrNull()
        val seasons = parseSeriesEpisodes(body.episodes, creds)
        val firstSeasonKey = seasons.keys.minByOrNull { it.toIntOrNull() ?: Int.MAX_VALUE }
        val backdrop = info?.let { firstUrl(it.get("backdrop_path")) }
        return item.copy(
            rating = cleanRating(info.str("rating")).ifBlank { item.rating },
            releaseDate = info.str("releaseDate", "release_date", "releasedate").orEmpty().ifBlank { item.releaseDate },
            genres = splitList(info.str("genre")).ifEmpty { item.genres },
            director = info.str("director").orEmpty().ifBlank { item.director },
            actors = info.str("cast").orEmpty().ifBlank { item.actors },
            synopsis = info.str("plot").orEmpty().ifBlank { item.synopsis },
            posterUrl = item.posterUrl ?: info.str("cover"),
            backdropUrl = backdrop ?: item.posterUrl ?: info.str("cover"),
            seasons = seasons,
            episodes = firstSeasonKey?.let { seasons[it] } ?: emptyList()
        )
    }

    fun parseSeriesEpisodes(raw: JsonElement?, creds: XtreamCredentials): Map<String, List<EpisodeModel>> {
        val seasonsMap = sortedMapOf<Int, MutableList<EpisodeModel>>()
        fun addEpisode(seasonHint: Int?, element: JsonElement?) {
            val obj = element.asObjectOrNull() ?: return
            val epId = obj.str("id") ?: return
            val season = obj.str("season")?.toIntOrNull() ?: seasonHint ?: 1
            val number = obj.str("episode_num")?.toIntOrNull()
                ?: ((seasonsMap[season]?.size ?: 0) + 1)
            val ext = obj.str("container_extension") ?: "mp4"
            val epInfo = obj.get("info").asObjectOrNull()
            val title = obj.str("title")?.takeIf { it.isNotBlank() } ?: "Episodio $number"
            seasonsMap.getOrPut(season) { mutableListOf() }.add(
                EpisodeModel(
                    episodeNumber = number,
                    title = title,
                    streamUrl = "${creds.cleanServerUrl}/series/${creds.username}/${creds.password}/$epId.$ext",
                    season = season,
                    episodeId = epId,
                    plot = epInfo.str("plot").orEmpty(),
                    durationText = epInfo.str("duration").orEmpty(),
                    imageUrl = epInfo.str("movie_image")
                )
            )
        }

        try {
            when {
                raw == null || raw.isJsonNull -> Unit
                raw.isJsonObject -> raw.asJsonObject.entrySet().forEach { (key, value) ->
                    val seasonHint = key.toIntOrNull()
                    if (value.isJsonArray) value.asJsonArray.forEach { addEpisode(seasonHint, it) }
                }
                raw.isJsonArray -> raw.asJsonArray.forEach { element ->
                    if (element.isJsonArray) {
                        element.asJsonArray.forEach { addEpisode(null, it) }
                    } else {
                        addEpisode(null, element)
                    }
                }
            }
        } catch (_: Exception) {
        }

        val result = linkedMapOf<String, List<EpisodeModel>>()
        seasonsMap.forEach { (season, eps) ->
            result[season.toString()] = eps.distinctBy { it.episodeId }.sortedBy { it.episodeNumber }
        }
        return result
    }

    // ---------------------------------------------------------------------------------------
    // Utilidades JSON tolerantes
    // ---------------------------------------------------------------------------------------

    private fun JsonElement?.asObjectOrNull(): JsonObject? =
        if (this != null && this.isJsonObject) this.asJsonObject else null

    private fun JsonObject?.str(vararg keys: String): String? {
        if (this == null) return null
        for (key in keys) {
            val el = this.get(key) ?: continue
            if (el.isJsonNull) continue
            val value = try {
                if (el.isJsonPrimitive) el.asString else null
            } catch (_: Exception) {
                null
            }
            if (!value.isNullOrBlank() && value != "null") return value.trim()
        }
        return null
    }

    private fun firstUrl(element: JsonElement?): String? {
        if (element == null || element.isJsonNull) return null
        return try {
            when {
                element.isJsonArray -> element.asJsonArray
                    .mapNotNull { if (it.isJsonPrimitive) it.asString else null }
                    .firstOrNull { it.startsWith("http") }
                element.isJsonPrimitive -> element.asString.takeIf { it.startsWith("http") }
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun splitList(raw: String?): List<String> =
        raw?.split(',', '/', '|')
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.distinct()
            ?.take(5)
            ?: emptyList()
}
