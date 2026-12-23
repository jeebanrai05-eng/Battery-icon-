package com.example.data.update

import java.io.File

data class InstalledAppVersion(
    val versionName: String,
    val versionCode: Long
)

data class GitHubRepoConfig(
    val owner: String,
    val repo: String
) {
    val slug: String get() = "$owner/$repo"
    val isValid: Boolean
        get() = OWNER_REPO_REGEX.matches(owner) && OWNER_REPO_REGEX.matches(repo)

    companion object {
        private val OWNER_REPO_REGEX = Regex("^[A-Za-z0-9][A-Za-z0-9_.-]{0,99}$")

        fun parseSlug(raw: String): GitHubRepoConfig? {
            val cleaned = raw.trim()
                .removePrefix("https://github.com/")
                .removePrefix("http://github.com/")
                .removePrefix("github.com/")
                .removeSuffix(".git")
                .trim('/')
            val parts = cleaned.split('/')
            if (parts.size != 2) return null
            val candidate = GitHubRepoConfig(parts[0].trim(), parts[1].trim())
            return candidate.takeIf { it.isValid }
        }
    }
}

data class UpdateReleaseInfo(
    val versionCode: Long,
    val versionName: String,
    val tagName: String,
    val apkUrl: String,
    val apkSha256: String?,
    val apkSizeBytes: Long,
    val releaseNotes: String,
    val forceUpdate: Boolean,
    val minSupportedVersionCode: Long,
    val releasePageUrl: String?,
    val publishedAt: String?
) {
    /**
     * Returns true when this build must be installed before continuing.
     * Supports explicit forceUpdate flag as well as minSupportedVersionCode gating.
     */
    fun isMandatoryFor(installedVersionCode: Long): Boolean =
        forceUpdate || installedVersionCode < minSupportedVersionCode

    /**
     * True when this update fixes bugs without changing the visible versionName.
     */
    fun isSameVersionNameBuild(installedVersionName: String): Boolean =
        versionName.trim().equals(installedVersionName.trim(), ignoreCase = true)

    fun formattedSize(): String {
        if (apkSizeBytes <= 0L) return "Unknown size"
        val mb = apkSizeBytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) "%.1f MB".format(mb) else "${(apkSizeBytes / 1024L).coerceAtLeast(1)} KB"
    }
}

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object NotConfigured : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val installed: InstalledAppVersion, val checkedAtMillis: Long) : UpdateUiState
    data class Available(
        val info: UpdateReleaseInfo,
        val installed: InstalledAppVersion,
        val isForced: Boolean
    ) : UpdateUiState
    data class Downloading(
        val info: UpdateReleaseInfo,
        val isForced: Boolean,
        val bytesDownloaded: Long,
        val totalBytes: Long
    ) : UpdateUiState {
        val progress: Float
            get() = if (totalBytes > 0L) (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else -1f
        val percent: Int
            get() = if (totalBytes > 0L) ((bytesDownloaded * 100L) / totalBytes).toInt().coerceIn(0, 100) else 0
    }
    data class Verifying(
        val info: UpdateReleaseInfo,
        val isForced: Boolean
    ) : UpdateUiState
    data class NeedsInstallPermission(
        val info: UpdateReleaseInfo,
        val apkFile: File,
        val isForced: Boolean
    ) : UpdateUiState
    data class ReadyToInstall(
        val info: UpdateReleaseInfo,
        val apkFile: File,
        val isForced: Boolean
    ) : UpdateUiState
    data class Error(
        val message: String,
        val info: UpdateReleaseInfo? = null,
        val isForced: Boolean = false,
        val canRetry: Boolean = true,
        val isInstallFailure: Boolean = false
    ) : UpdateUiState
}
