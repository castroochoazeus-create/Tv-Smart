package com.example.tvsmart.update

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.net.toUri
import com.example.tvsmart.BuildConfig
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * Gestiona la comprobación, descarga e instalación de actualizaciones publicadas
 * en GitHub Releases para Android TV.
 */
object GitHubUpdateManager {

    private const val PREFS_NAME = "github_update_prefs"
    private const val KEY_AUTO_CHECK = "auto_check_enabled"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val KEY_SKIPPED_VERSION = "skipped_version"
    private const val AUTO_CHECK_INTERVAL_MS = 60 * 1000L
    private const val AUTO_CHECK_INTERVAL_AUTH_MS = 30 * 1000L
    private const val UPDATES_DIR = "updates"

    data class ReleaseInfo(
        val tagName: String,
        val versionName: String,
        val releaseName: String,
        val notes: String,
        val apkUrl: String,
        val apkName: String,
        val apkSizeBytes: Long,
        val htmlUrl: String,
    )

    sealed class UpdateCheckResult {
        data object NotConfigured : UpdateCheckResult()
        /** No se consultó GitHub porque el intervalo mínimo entre comprobaciones aún no se cumple. */
        data object NotChecked : UpdateCheckResult()
        data class UpToDate(val currentVersion: String) : UpdateCheckResult()
        data class UpdateAvailable(val currentVersion: String, val release: ReleaseInfo) : UpdateCheckResult()
        data class Error(val message: String) : UpdateCheckResult()
    }

    /** Valida si el token tiene formato válido de GitHub (ghp_, github_pat_, gho_, ghu_, ghs_, ghr_). */
    private fun isValidGitHubToken(token: String): Boolean {
        return token.startsWith("ghp_") || token.startsWith("github_pat_") ||
               token.startsWith("gho_") || token.startsWith("ghu_") ||
               token.startsWith("ghs_") || token.startsWith("ghr_")
    }

    private val apiClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "TvSmart-AndroidTV/${BuildConfig.VERSION_NAME}")
                    .apply {
                        val token = BuildConfig.GITHUB_TOKEN
                        if (token.isNotBlank() && isValidGitHubToken(token)) {
                            header("Authorization", "Bearer $token")
                        }
                    }
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Accept", "application/octet-stream")
                    .header("User-Agent", "TvSmart-AndroidTV/${BuildConfig.VERSION_NAME}")
                    .apply {
                        val token = BuildConfig.GITHUB_TOKEN
                        if (token.isNotBlank() && isValidGitHubToken(token)) {
                            header("Authorization", "Bearer $token")
                        }
                    }
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun githubOwner(): String = BuildConfig.GITHUB_OWNER.trim()

    fun githubRepo(): String = BuildConfig.GITHUB_REPO.trim()

    fun isConfigured(): Boolean = githubOwner().isNotEmpty() && githubRepo().isNotEmpty()

    fun repositorySlug(): String = if (isConfigured()) "${githubOwner()}/${githubRepo()}" else ""

    fun isAutoCheckEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTO_CHECK, true)

    fun setAutoCheckEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_AUTO_CHECK, enabled) }
    }

    fun getSkippedVersion(context: Context): String? =
        prefs(context).getString(KEY_SKIPPED_VERSION, null)

    fun skipVersion(context: Context, versionName: String) {
        prefs(context).edit { putString(KEY_SKIPPED_VERSION, normalizeVersion(versionName)) }
    }

    private fun hasValidToken(): Boolean {
        val token = BuildConfig.GITHUB_TOKEN
        return token.isNotBlank() && isValidGitHubToken(token)
    }

    fun autoCheckIntervalMs(): Long =
        if (hasValidToken()) AUTO_CHECK_INTERVAL_AUTH_MS else AUTO_CHECK_INTERVAL_MS

    fun shouldAutoCheckNow(context: Context, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!isAutoCheckEnabled(context) || !isConfigured()) return false
        val lastCheck = prefs(context).getLong(KEY_LAST_CHECK_MS, 0L)
        return (nowMs - lastCheck) >= autoCheckIntervalMs()
    }

    fun currentVersionName(context: Context): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: BuildConfig.VERSION_NAME
    } catch (_: Exception) {
        BuildConfig.VERSION_NAME
    }

    suspend fun checkForUpdates(context: Context, force: Boolean): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext UpdateCheckResult.NotConfigured
            if (!force && !shouldAutoCheckNow(context)) {
                return@withContext UpdateCheckResult.NotChecked
            }

            val url = "https://api.github.com/repos/${githubOwner()}/${githubRepo()}/releases/latest"
            val request = Request.Builder()
                .url(url)
                .build()

            try {
                apiClient.newCall(request).execute().use { response ->
                    prefs(context).edit { putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis()) }

                    // Si 401/403 y teníamos token, reintentar SIN token (para repos públicos con token expirado)
                    if (response.code in setOf(401, 403)) {
                        val token = BuildConfig.GITHUB_TOKEN
                        if (token.isNotBlank() && isValidGitHubToken(token)) {
                            response.close()
                            return@withContext retryWithoutAuth(url, context, force)
                        }
                        return@withContext UpdateCheckResult.Error(
                            "Error de autenticación (HTTP ${response.code}). " +
                            "Verifica que el GITHUB_TOKEN tenga ámbito 'repo' y sea válido."
                        )
                    }
                    when (response.code) {
                        404 -> {
                            val token = BuildConfig.GITHUB_TOKEN
                            val msg = if (token.isBlank()) {
                                "No se encontró un lanzamiento publicado en GitHub (${repositorySlug()})."
                            } else {
                                "No se encontró un lanzamiento publicado en GitHub (${repositorySlug()}). " +
                                "Si el repositorio es privado, verifica que el token tenga ámbito 'repo' y acceso al repositorio."
                            }
                            return@withContext UpdateCheckResult.Error(msg)
                        }
                        else -> {
                            if (!response.isSuccessful) {
                                return@withContext UpdateCheckResult.Error(
                                    "GitHub respondió con HTTP ${response.code}."
                                )
                            }
                        }
                    }
                    val body = response.body?.string().orEmpty()
                    val parsed = parseReleaseJson(body, currentVersionName(context))
                    if (!force && parsed is UpdateCheckResult.UpdateAvailable) {
                        val skipped = getSkippedVersion(context)
                        if (skipped != null && skipped == normalizeVersion(parsed.release.versionName)) {
                            return@withContext UpdateCheckResult.UpToDate(parsed.currentVersion)
                        }
                    }
                    parsed
                }
            } catch (e: Exception) {
                prefs(context).edit { putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis()) }
                UpdateCheckResult.Error(
                    e.message ?: "No se pudo conectar con GitHub para buscar actualizaciones."
                )
            }
        }

    /** Reintenta la petición SIN autenticación (para repos públicos con token expirado/inválido). */
    private suspend fun retryWithoutAuth(url: String, context: Context, force: Boolean): UpdateCheckResult = withContext(Dispatchers.IO) {
        val noAuthRequest = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "TvSmart-AndroidTV/${BuildConfig.VERSION_NAME}")
            .build()
        try {
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build()
                .newCall(noAuthRequest).execute().use { response ->
                    prefs(context).edit { putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis()) }
                    if (response.code == 404) {
                        return@withContext UpdateCheckResult.Error("No se encontró un lanzamiento publicado en GitHub (${repositorySlug()}).")
                    }
                    if (!response.isSuccessful) {
                        return@withContext UpdateCheckResult.Error("GitHub respondió con HTTP ${response.code} (reintento sin token).")
                    }
                    val body = response.body?.string().orEmpty()
                    val parsed = parseReleaseJson(body, currentVersionName(context))
                    if (!force && parsed is UpdateCheckResult.UpdateAvailable) {
                        val skipped = getSkippedVersion(context)
                        if (skipped != null && skipped == normalizeVersion(parsed.release.versionName)) {
                            return@withContext UpdateCheckResult.UpToDate(parsed.currentVersion)
                        }
                    }
                    parsed
                }
            } catch (e: Exception) {
                UpdateCheckResult.Error("Reintento sin token fallido: ${e.message ?: "error desconocido"}. El token puede haber expirado.")
            }
        }

    suspend fun downloadApk(
        context: Context,
        release: ReleaseInfo,
        onProgress: (percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, UPDATES_DIR).apply { mkdirs() }
        val safeName = sanitizeApkFileName(release.apkName)
        val targetFile = File(updatesDir, safeName)
        val tempFile = File(updatesDir, "$safeName.tmp")

        try {
            updatesDir.listFiles()?.forEach { existing ->
                if (existing.name != tempFile.name) existing.delete()
            }

            val request = Request.Builder()
                .url(release.apkUrl)
                .build()

            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errorMsg = when (response.code) {
                        401, 403 -> "Error de autenticación al descargar (HTTP ${response.code}). " +
                            "Si el repositorio es público, el token puede haber expirado. " +
                            "Si es privado, verifica que el token tenga ámbito 'repo' y acceso al asset."
                        404 -> "Asset no encontrado (HTTP 404). El release puede no tener archivos .apk adjuntos."
                        else -> "Error al descargar APK (HTTP ${response.code})."
                    }
                    return@withContext Result.failure(IllegalStateException(errorMsg))
                }
                val body = response.body ?: return@withContext Result.failure(
                    IllegalStateException("La respuesta de descarga está vacía.")
                )
                val totalBytes = if (body.contentLength() > 0L) body.contentLength() else release.apkSizeBytes
                var downloaded = 0L
                var lastPercent = -1

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            if (!currentCoroutineContext().isActive) {
                                tempFile.delete()
                                return@withContext Result.failure(IllegalStateException("Descarga cancelada."))
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val percent = if (totalBytes > 0L) {
                                ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            } else {
                                -1
                            }
                            if (percent != lastPercent || read == 0) {
                                lastPercent = percent
                                withContext(Dispatchers.Main) {
                                    onProgress(percent, downloaded, totalBytes)
                                }
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            Result.success(targetFile)
        } catch (e: Exception) {
            tempFile.delete()
            Result.failure(e)
        }
    }

    fun canInstallPackages(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    fun createUnknownSourcesIntent(context: Context): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                "package:${context.packageName}".toUri()
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun createInstallIntent(context: Context, apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    internal fun parseReleaseJson(json: String, currentVersion: String): UpdateCheckResult {
        return try {
            val root = JsonParser.parseString(json).asJsonObject
            if (root["draft"]?.asBoolean == true) {
                return UpdateCheckResult.UpToDate(currentVersion)
            }
            val tagName = root.get("tag_name")?.asString?.trim().orEmpty()
            if (tagName.isEmpty()) {
                return UpdateCheckResult.Error("El lanzamiento de GitHub no contiene tag_name.")
            }
            val versionName = normalizeVersion(tagName)
            if (!isNewerVersion(versionName, currentVersion)) {
                return UpdateCheckResult.UpToDate(currentVersion)
            }

            val assets = root.getAsJsonArray("assets")
            val apkAsset = selectBestApkAsset(assets)
                ?: return UpdateCheckResult.Error("La versión $tagName en GitHub no incluye ningún archivo .apk.")

            val apkUrl = apkAsset.get("browser_download_url")?.asString?.trim().orEmpty()
            if (apkUrl.isEmpty()) {
                return UpdateCheckResult.Error("El asset APK en GitHub no tiene URL de descarga.")
            }

            val releaseName = root.get("name")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                .ifEmpty { tagName }
            val notes = root.get("body")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                .ifEmpty { "Mejoras de estabilidad, rendimiento y compatibilidad para Android TV." }
            val apkName = apkAsset.get("name")?.asString?.trim().orEmpty().ifEmpty { "tv-smart-$versionName.apk" }
            val apkSize = apkAsset.get("size")?.takeIf { !it.isJsonNull }?.asLong ?: -1L
            val htmlUrl = root.get("html_url")?.takeIf { !it.isJsonNull }?.asString.orEmpty()

            UpdateCheckResult.UpdateAvailable(
                currentVersion = currentVersion,
                release = ReleaseInfo(
                    tagName = tagName,
                    versionName = versionName,
                    releaseName = releaseName,
                    notes = notes,
                    apkUrl = apkUrl,
                    apkName = apkName,
                    apkSizeBytes = apkSize,
                    htmlUrl = htmlUrl
                )
            )
        } catch (_: Exception) {
            UpdateCheckResult.Error("No se pudo interpretar la respuesta de GitHub.")
        }
    }

    private fun selectBestApkAsset(assets: com.google.gson.JsonArray?): com.google.gson.JsonObject? {
        if (assets == null || assets.size() == 0) return null
        val apkAssets = assets.mapNotNull { element ->
            if (!element.isJsonObject) return@mapNotNull null
            val obj = element.asJsonObject
            val name = obj.get("name")?.asString.orEmpty()
            if (name.endsWith(".apk", ignoreCase = true)) obj else null
        }
        return apkAssets.firstOrNull {
            val name = it.get("name")?.asString.orEmpty()
            !name.contains("unsigned", ignoreCase = true)
        } ?: apkAssets.firstOrNull()
    }

    internal fun normalizeVersion(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V").trim()

    internal fun isNewerVersion(candidateRaw: String, currentRaw: String): Boolean {
        val candidate = normalizeVersion(candidateRaw)
        val current = normalizeVersion(currentRaw)
        if (candidate.isEmpty()) return false
        if (current.isEmpty()) return true

        val (candidateNums, candidatePre) = splitVersion(candidate)
        val (currentNums, currentPre) = splitVersion(current)
        val maxLen = maxOf(candidateNums.size, currentNums.size)
        for (i in 0 until maxLen) {
            val c = candidateNums.getOrElse(i) { 0 }
            val cur = currentNums.getOrElse(i) { 0 }
            if (c != cur) return c > cur
        }
        // Si la versión numérica coincide, una versión estable es más reciente que una pre-release.
        return candidatePre == null && currentPre != null
    }

    private data class ParsedVersion(val numbers: List<Int>, val preRelease: String?)

    private fun splitVersion(version: String): ParsedVersion {
        val withoutBuild = version.substringBefore('+')
        val dashIdx = withoutBuild.indexOf('-')
        val core = if (dashIdx >= 0) withoutBuild.substring(0, dashIdx) else withoutBuild
        val pre = if (dashIdx >= 0) withoutBuild.substring(dashIdx + 1).ifBlank { null } else null
        val numbers = core.split('.').map { segment ->
            segment.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
        return ParsedVersion(numbers, pre)
    }

    private fun sanitizeApkFileName(name: String): String {
        val clean = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return if (clean.endsWith(".apk", ignoreCase = true)) clean else "$clean.apk"
    }

    fun formatSizeMb(bytes: Long): String {
        if (bytes <= 0L) return "Tamaño desconocido"
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(java.util.Locale.US, "%.1f MB", mb)
    }
}
