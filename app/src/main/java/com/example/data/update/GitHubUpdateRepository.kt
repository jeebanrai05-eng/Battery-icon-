package com.example.data.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Result of checking GitHub Releases & version.json against the installed app version.
 */
sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class UpdateAvailable(val info: UpdateReleaseInfo) : UpdateCheckResult
    data class NewerVersionNeedsHigherBuildCode(
        val info: UpdateReleaseInfo,
        val installed: InstalledAppVersion
    ) : UpdateCheckResult
}

/**
 * Production GitHub Releases + version.json/update.json self-update repository.
 * Zero external HTTP/JSON libraries to keep APK size minimal.
 */
class GitHubUpdateRepository(private val context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val updatesDir: File
        get() = File(context.cacheDir, "updates").apply { if (!exists()) mkdirs() }

    fun getInstalledVersion(): InstalledAppVersion {
        return try {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            InstalledAppVersion(
                versionName = info.versionName ?: BuildConfig.VERSION_NAME,
                versionCode = PackageInfoCompat.getLongVersionCode(info)
            )
        } catch (_: Exception) {
            InstalledAppVersion(
                versionName = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE.toLong()
            )
        }
    }

    /**
     * Resolves active GitHub repo configuration:
     * 1. User-saved override in app settings (so any already-installed APK can connect)
     * 2. BuildConfig.GITHUB_OWNER / GITHUB_REPO (auto-injected by GitHub Actions on release builds)
     */
    fun getRepoConfig(): GitHubRepoConfig? {
        val savedOwner = prefs.getString(KEY_REPO_OWNER, null)?.trim().orEmpty()
        val savedRepo = prefs.getString(KEY_REPO_NAME, null)?.trim().orEmpty()
        if (savedOwner.isNotEmpty() && savedRepo.isNotEmpty()) {
            GitHubRepoConfig(savedOwner, savedRepo).takeIf { it.isValid }?.let { return it }
        }
        val builtOwner = BuildConfig.GITHUB_OWNER.trim()
        val builtRepo = BuildConfig.GITHUB_REPO.trim()
        if (builtOwner.isNotEmpty() && builtRepo.isNotEmpty()) {
            return GitHubRepoConfig(builtOwner, builtRepo).takeIf { it.isValid }
        }
        return null
    }

    fun isBuiltInRepoConfigured(): Boolean =
        BuildConfig.GITHUB_OWNER.isNotBlank() && BuildConfig.GITHUB_REPO.isNotBlank()

    fun saveRepoConfig(config: GitHubRepoConfig) {
        prefs.edit()
            .putString(KEY_REPO_OWNER, config.owner.trim())
            .putString(KEY_REPO_NAME, config.repo.trim())
            .remove(KEY_LAST_CHECK_MS)
            .apply()
    }

    fun clearRepoOverride() {
        prefs.edit()
            .remove(KEY_REPO_OWNER)
            .remove(KEY_REPO_NAME)
            .remove(KEY_LAST_CHECK_MS)
            .apply()
    }

    fun getLastCheckedMillis(): Long = prefs.getLong(KEY_LAST_CHECK_MS, 0L)

    fun shouldAutoCheckNow(): Boolean {
        val last = getLastCheckedMillis()
        if (last <= 0L) return true
        return System.currentTimeMillis() - last >= AUTO_CHECK_INTERVAL_MS
    }

    fun dismissOptionalUpdate(versionCode: Long) {
        prefs.edit().putLong(KEY_DISMISSED_VERSION_CODE, versionCode).apply()
    }

    fun isOptionalUpdateDismissed(versionCode: Long): Boolean =
        prefs.getLong(KEY_DISMISSED_VERSION_CODE, -1L) == versionCode

    fun clearStaleUpdateFiles() {
        try {
            updatesDir.listFiles()?.forEach { file ->
                if (file.isFile && (file.name.endsWith(".apk") || file.name.endsWith(".part"))) {
                    file.delete()
                }
            }
        } catch (_: Exception) {
        }
    }

    fun isNetworkAvailable(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    suspend fun checkForUpdate(
        config: GitHubRepoConfig
    ): Result<UpdateCheckResult> = withContext(Dispatchers.IO) {
        if (!config.isValid) {
            return@withContext Result.failure(IllegalArgumentException("Invalid GitHub owner/repository name."))
        }
        if (!isNetworkAvailable()) {
            return@withContext Result.failure(IOException("No internet connection. Please connect and try again."))
        }

        try {
            val candidates = mutableListOf<UpdateReleaseInfo>()
            var lastHttpError: HttpStatusException? = null
            var lastParseError: Exception? = null

            // 1. Inspect recent GitHub Releases (includes pre-releases, skips drafts)
            try {
                candidates += fetchFromReleasesList(config)
            } catch (e: HttpStatusException) {
                if (e.code == 403 || e.code == 429) {
                    lastHttpError = e
                } else {
                    lastHttpError = e
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastParseError = e
            }

            // 2. Also inspect raw version.json / update.json with CDN cache-busting so neither hides the other
            try {
                fetchFromRawVersionJson(config)?.let { candidates += it }
            } catch (e: HttpStatusException) {
                if (lastHttpError == null) lastHttpError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (lastParseError == null) lastParseError = e
            }

            if (candidates.isEmpty()) {
                lastHttpError?.let { throw it }
                lastParseError?.let { throw it }
                throw HttpStatusException(404)
            }

            // Pick best candidate: highest versionCode first, then highest SemVer versionName
            val bestCandidate = candidates.maxWith(
                Comparator { a, b ->
                    val codeCmp = a.versionCode.compareTo(b.versionCode)
                    if (codeCmp != 0) codeCmp else compareSemVer(a.versionName, b.versionName)
                }
            )

            prefs.edit().putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis()).apply()

            val installed = getInstalledVersion()
            return@withContext when {
                bestCandidate.versionCode > installed.versionCode -> {
                    UpdateSecurityVerifier.validateAllowedHttpsUrl(bestCandidate.apkUrl).getOrElse {
                        return@withContext Result.failure(it)
                    }
                    Result.success(UpdateCheckResult.UpdateAvailable(bestCandidate))
                }
                compareSemVer(bestCandidate.versionName, installed.versionName) > 0 -> {
                    Result.success(
                        UpdateCheckResult.NewerVersionNeedsHigherBuildCode(
                            info = bestCandidate,
                            installed = installed
                        )
                    )
                }
                else -> {
                    clearStaleUpdateFiles()
                    Result.success(UpdateCheckResult.UpToDate)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpStatusException) {
            val friendly = when (e.code) {
                404 -> "No public release or version.json found for ${config.slug}. If the repo is Private, make it Public or publish a Release."
                403, 429 -> "GitHub rate limit reached. Please try again in a few minutes."
                else -> "GitHub update check failed (HTTP ${e.code})."
            }
            Result.failure(IOException(friendly))
        } catch (_: UnknownHostException) {
            Result.failure(IOException("Unable to reach GitHub. Check your internet connection."))
        } catch (_: SocketTimeoutException) {
            Result.failure(IOException("Connection timed out while checking GitHub Releases."))
        } catch (e: Exception) {
            Result.failure(IOException(e.message ?: "Failed to check for updates."))
        }
    }

    private fun fetchFromReleasesList(config: GitHubRepoConfig): List<UpdateReleaseInfo> {
        val apiUrl = "https://api.github.com/repos/${config.owner}/${config.repo}/releases?per_page=10"
        val responseText = fetchTextStrict(apiUrl, accept = "application/vnd.github+json")
        val releases = JSONArray(responseText)
        val parsed = mutableListOf<UpdateReleaseInfo>()

        for (rIdx in 0 until releases.length()) {
            val releaseJson = releases.optJSONObject(rIdx) ?: continue
            if (releaseJson.optBoolean("draft", false)) continue

            val candidate = parseSingleReleaseObject(releaseJson)
            if (candidate != null) {
                parsed += candidate
            }
        }
        return parsed
    }

    private fun parseSingleReleaseObject(releaseJson: JSONObject): UpdateReleaseInfo? {
        val assets = releaseJson.optJSONArray("assets")
        var manifestAssetUrl: String? = null
        var apkAssetUrl: String? = null
        var apkAssetName: String? = null
        var apkAssetSize = 0L
        var apkDigestFromAsset: String? = null

        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                val lower = name.lowercase()
                val downloadUrl = asset.optString("browser_download_url", "")
                if ((lower == MANIFEST_FILE_NAME || lower == VERSION_FILE_NAME) && downloadUrl.isNotBlank()) {
                    // Prefer version.json or update.json; keep whichever is found
                    if (manifestAssetUrl == null || lower == MANIFEST_FILE_NAME) {
                        manifestAssetUrl = downloadUrl
                    }
                } else if (lower.endsWith(".apk") && apkAssetUrl == null && downloadUrl.isNotBlank()) {
                    apkAssetUrl = downloadUrl
                    apkAssetName = name
                    apkAssetSize = asset.optLong("size", 0L)
                    val rawDigest = asset.optString("digest", "")
                    apkDigestFromAsset = UpdateSecurityVerifier.normalizeSha256(rawDigest)
                }
            }
        }

        val tagName = releaseJson.optString("tag_name", "").trim()
        val releaseNotesFallback = releaseJson.optString("body", "").trim()
        val releasePageUrl = releaseJson.optString("html_url", "").takeIf { it.startsWith("https://") }
        val publishedAt = releaseJson.optString("published_at", "").takeIf { it.isNotBlank() }

        return try {
            if (manifestAssetUrl != null) {
                val manifestText = fetchTextStrict(manifestAssetUrl, accept = "application/json")
                parseManifestJson(
                    manifestJson = JSONObject(manifestText),
                    fallbackTag = tagName,
                    fallbackNotes = releaseNotesFallback,
                    fallbackApkUrl = apkAssetUrl,
                    fallbackApkSize = apkAssetSize,
                    fallbackSha256 = apkDigestFromAsset,
                    releasePageUrl = releasePageUrl,
                    publishedAt = publishedAt
                )
            } else {
                parseReleaseFallback(
                    releaseJson = releaseJson,
                    apkAssetUrl = apkAssetUrl,
                    apkAssetName = apkAssetName,
                    apkAssetSize = apkAssetSize,
                    apkSha256 = apkDigestFromAsset,
                    releasePageUrl = releasePageUrl,
                    publishedAt = publishedAt
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchFromRawVersionJson(config: GitHubRepoConfig): UpdateReleaseInfo? {
        val cacheBust = System.currentTimeMillis()
        val candidates = listOf(
            "https://raw.githubusercontent.com/${config.owner}/${config.repo}/main/$VERSION_FILE_NAME?t=$cacheBust",
            "https://raw.githubusercontent.com/${config.owner}/${config.repo}/master/$VERSION_FILE_NAME?t=$cacheBust",
            "https://raw.githubusercontent.com/${config.owner}/${config.repo}/main/$MANIFEST_FILE_NAME?t=$cacheBust",
            "https://raw.githubusercontent.com/${config.owner}/${config.repo}/master/$MANIFEST_FILE_NAME?t=$cacheBust"
        )
        for (url in candidates) {
            try {
                val jsonText = fetchTextStrict(url, accept = "application/json")
                val json = JSONObject(jsonText)
                return parseManifestJson(
                    manifestJson = json,
                    fallbackTag = "",
                    fallbackNotes = "",
                    fallbackApkUrl = null,
                    fallbackApkSize = 0L,
                    fallbackSha256 = null,
                    releasePageUrl = "https://github.com/${config.slug}/releases",
                    publishedAt = null
                )
            } catch (e: HttpStatusException) {
                if (e.code == 404) continue
                throw e
            } catch (_: org.json.JSONException) {
                continue
            } catch (_: IllegalStateException) {
                continue
            }
        }
        return null
    }

    suspend fun downloadAndVerifyApk(
        info: UpdateReleaseInfo,
        onProgress: (downloaded: Long, total: Long) -> Unit,
        onVerifying: () -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val partFile = UpdateSecurityVerifier.resolveConfinedFile(updatesDir, "sabita_misha_update.apk.part")
        val finalFile = UpdateSecurityVerifier.resolveConfinedFile(updatesDir, "sabita_misha_update.apk")

        try {
            if (partFile.exists()) partFile.delete()
            if (finalFile.exists()) finalFile.delete()

            val conn = openSafeConnection(
                rawUrl = info.apkUrl,
                accept = "application/vnd.android.package-archive, application/octet-stream, */*",
                readTimeoutMs = DOWNLOAD_TIMEOUT_MS
            )
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw HttpStatusException(code)
                }

                val reportedLength = conn.contentLengthLong
                val totalBytes = when {
                    reportedLength > 0L -> reportedLength
                    info.apkSizeBytes > 0L -> info.apkSizeBytes
                    else -> -1L
                }

                var downloaded = 0L
                var lastEmitMs = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= 100L || (totalBytes > 0L && downloaded >= totalBytes)) {
                                lastEmitMs = now
                                onProgress(downloaded, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }
                onProgress(downloaded, if (totalBytes > 0L) totalBytes else downloaded)
            } finally {
                conn.disconnect()
            }

            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }

            onVerifying()
            val installed = getInstalledVersion()
            UpdateSecurityVerifier.verifyApkForInstall(
                context = context,
                apkFile = finalFile,
                expectedSha256 = info.apkSha256,
                installedVersionCode = installed.versionCode
            ).getOrElse { err ->
                finalFile.delete()
                return@withContext Result.failure(err)
            }

            Result.success(finalFile)
        } catch (e: CancellationException) {
            partFile.delete()
            finalFile.delete()
            throw e
        } catch (e: HttpStatusException) {
            partFile.delete()
            finalFile.delete()
            Result.failure(IOException("APK download failed (HTTP ${e.code}). Please try again."))
        } catch (_: UnknownHostException) {
            partFile.delete()
            finalFile.delete()
            Result.failure(IOException("Download interrupted: no internet connection."))
        } catch (_: SocketTimeoutException) {
            partFile.delete()
            finalFile.delete()
            Result.failure(IOException("Download timed out. Please retry on a stable connection."))
        } catch (e: Exception) {
            partFile.delete()
            finalFile.delete()
            Result.failure(e)
        }
    }

    fun canRequestPackageInstalls(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    fun createInstallPermissionIntent(): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun launchApkInstaller(apkFile: File): Result<Unit> {
        return try {
            if (!apkFile.exists()) {
                return Result.failure(IOException("Update APK file is missing. Please download again."))
            }
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (_: ActivityNotFoundException) {
            Result.failure(IOException("No Android package installer found on this device."))
        } catch (e: Exception) {
            Result.failure(IOException(e.message ?: "Failed to open Android APK installer."))
        }
    }

    private fun parseManifestJson(
        manifestJson: JSONObject,
        fallbackTag: String,
        fallbackNotes: String,
        fallbackApkUrl: String?,
        fallbackApkSize: Long,
        fallbackSha256: String?,
        releasePageUrl: String?,
        publishedAt: String?
    ): UpdateReleaseInfo {
        val versionCode = manifestJson.optLong("versionCode", -1L)
            .takeIf { it > 0L }
            ?: manifestJson.optLong("version_code", -1L)
        if (versionCode <= 0L) {
            throw IllegalStateException("version.json is missing a valid positive 'versionCode'.")
        }
        val versionName = listOf("versionName", "version_name")
            .firstNotNullOfOrNull { key -> manifestJson.optString(key, "").trim().takeIf { it.isNotEmpty() } }
            ?: fallbackTag.removePrefix("v").removePrefix("V").ifBlank { "1.0" }

        val apkUrl = listOf("apkUrl", "apk_url", "downloadUrl", "download_url")
            .firstNotNullOfOrNull { key -> manifestJson.optString(key, "").trim().takeIf { it.isNotEmpty() } }
            ?: fallbackApkUrl.orEmpty()
        if (apkUrl.isBlank()) {
            throw IllegalStateException("version.json does not specify an APK download URL.")
        }

        val shaCandidate = listOf("apkSha256", "apk_sha256", "sha256")
            .firstNotNullOfOrNull { key -> manifestJson.optString(key, "").trim().takeIf { it.isNotEmpty() } }
        val sha256 = UpdateSecurityVerifier.normalizeSha256(shaCandidate) ?: fallbackSha256

        val sizeBytes = manifestJson.optLong("apkSizeBytes", 0L).takeIf { it > 0L }
            ?: manifestJson.optLong("apk_size_bytes", 0L).takeIf { it > 0L }
            ?: fallbackApkSize
        val notes = listOf("releaseNotes", "release_notes", "notes")
            .firstNotNullOfOrNull { key -> manifestJson.optString(key, "").trim().takeIf { it.isNotEmpty() } }
            ?: fallbackNotes.ifBlank { "Bug fixes and performance improvements." }
        val forceUpdate = if (manifestJson.has("forceUpdate")) {
            manifestJson.optBoolean("forceUpdate", false)
        } else {
            manifestJson.optBoolean("force_update", false)
        }
        val minSupported = (
            if (manifestJson.has("minSupportedVersionCode")) {
                manifestJson.optLong("minSupportedVersionCode", 0L)
            } else {
                manifestJson.optLong("min_supported_version_code", 0L)
            }
        ).coerceAtLeast(0L)

        return UpdateReleaseInfo(
            versionCode = versionCode,
            versionName = versionName,
            tagName = fallbackTag.ifBlank { "v$versionName" },
            apkUrl = apkUrl,
            apkSha256 = sha256,
            apkSizeBytes = sizeBytes,
            releaseNotes = notes,
            forceUpdate = forceUpdate,
            minSupportedVersionCode = minSupported,
            releasePageUrl = releasePageUrl,
            publishedAt = publishedAt
        )
    }

    private fun parseReleaseFallback(
        releaseJson: JSONObject,
        apkAssetUrl: String?,
        apkAssetName: String?,
        apkAssetSize: Long,
        apkSha256: String?,
        releasePageUrl: String?,
        publishedAt: String?
    ): UpdateReleaseInfo {
        if (apkAssetUrl.isNullOrBlank()) {
            throw IllegalStateException("Latest GitHub release has no .apk file or version.json attached.")
        }
        val tagName = releaseJson.optString("tag_name", "").trim()
        val body = releaseJson.optString("body", "").trim()

        // Extract build number from body, tag, OR APK filename (e.g. SabitaMisha-v2.0.1-b3.apk)
        val bodyCode = Regex("(?i)(?:versionCode|version_code|build)\\s*[:=]?\\s*(\\d+)").find(body)?.groupValues?.get(1)?.toLongOrNull()
        val tagCode = Regex("(?i)(?:\\+|[-_.]b|build[-_]?)(\\d+)$").find(tagName)?.groupValues?.get(1)?.toLongOrNull()
        val apkFileCode = apkAssetName?.let {
            Regex("(?i)(?:\\+|[-_.]b|build[-_]?)(\\d+)(?=\\.apk$)").find(it)?.groupValues?.get(1)?.toLongOrNull()
        }
        val versionCode = bodyCode ?: tagCode ?: apkFileCode
            ?: getInstalledVersion().versionCode
        val versionName = tagName
            .removePrefix("v").removePrefix("V")
            .replace(Regex("(?i)(?:\\+|[-_.]b|build[-_]?)\\d+$"), "")
            .trim()
            .ifBlank { "1.0" }
        val force = body.contains("[force]", ignoreCase = true) ||
            body.contains("forceUpdate: true", ignoreCase = true)
        val minSupported = Regex("(?i)(?:minSupportedVersionCode|min_supported_version_code)\\s*[:=]\\s*(\\d+)")
            .find(body)?.groupValues?.get(1)?.toLongOrNull() ?: 0L

        return UpdateReleaseInfo(
            versionCode = versionCode,
            versionName = versionName,
            tagName = tagName.ifBlank { "v$versionName" },
            apkUrl = apkAssetUrl,
            apkSha256 = apkSha256,
            apkSizeBytes = apkAssetSize,
            releaseNotes = body.ifBlank { "Performance improvements and bug fixes." },
            forceUpdate = force,
            minSupportedVersionCode = minSupported,
            releasePageUrl = releasePageUrl,
            publishedAt = publishedAt
        )
    }

    private fun compareSemVer(a: String, b: String): Int {
        val partsA = a.removePrefix("v").removePrefix("V")
            .substringBefore("-").substringBefore("+")
            .split(".").map { it.trim().toIntOrNull() ?: 0 }
        val partsB = b.removePrefix("v").removePrefix("V")
            .substringBefore("-").substringBefore("+")
            .split(".").map { it.trim().toIntOrNull() ?: 0 }
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    private fun fetchTextStrict(rawUrl: String, accept: String): String {
        val conn = openSafeConnection(rawUrl, accept, readTimeoutMs = CHECK_TIMEOUT_MS)
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw HttpStatusException(code)
            }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val text = reader.readText()
                if (text.length > MAX_JSON_CHARS) {
                    throw IOException("Update metadata response exceeded safe size limit.")
                }
                text
            }
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Opens HTTPS connection following redirects manually so EVERY hop is checked against
     * the GitHub host allowlist and HTTPS-only policy.
     */
    private fun openSafeConnection(
        rawUrl: String,
        accept: String,
        readTimeoutMs: Int
    ): HttpURLConnection {
        var currentUrl = rawUrl
        var redirects = 0
        while (redirects <= MAX_REDIRECTS) {
            val validated = UpdateSecurityVerifier.validateAllowedHttpsUrl(currentUrl).getOrElse { throw it }
            val conn = (validated.toURL().openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = readTimeoutMs
                requestMethod = "GET"
                setRequestProperty("Accept", accept)
                setRequestProperty("User-Agent", "SabitaMisha-Android-Updater/${BuildConfig.VERSION_NAME}")
                setRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate")
                setRequestProperty("Pragma", "no-cache")
                if (validated.host.equals("api.github.com", ignoreCase = true)) {
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                }
                useCaches = false
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val nextLocation = conn.getHeaderField("Location")
                conn.disconnect()
                if (nextLocation.isNullOrBlank()) {
                    throw IOException("Redirect response missing Location header.")
                }
                currentUrl = validated.resolve(nextLocation).toString()
                redirects++
                continue
            }
            return conn
        }
        throw IOException("Too many redirects while contacting GitHub.")
    }

    private class HttpStatusException(val code: Int) : IOException("HTTP $code")

    companion object {
        private const val PREFS_NAME = "sabita_misha_update_prefs"
        private const val KEY_REPO_OWNER = "github_owner"
        private const val KEY_REPO_NAME = "github_repo"
        private const val KEY_LAST_CHECK_MS = "last_check_ms"
        private const val KEY_DISMISSED_VERSION_CODE = "dismissed_version_code"

        private const val MANIFEST_FILE_NAME = "update.json"
        private const val VERSION_FILE_NAME = "version.json"
        private const val AUTO_CHECK_INTERVAL_MS = 15L * 60L * 1000L // 15 minutes
        private const val CONNECT_TIMEOUT_MS = 12_000
        private const val CHECK_TIMEOUT_MS = 15_000
        private const val DOWNLOAD_TIMEOUT_MS = 45_000
        private const val MAX_REDIRECTS = 5
        private const val MAX_JSON_CHARS = 512 * 1024
    }
}
