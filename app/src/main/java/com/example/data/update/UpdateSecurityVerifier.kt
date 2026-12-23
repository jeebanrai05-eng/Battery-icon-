package com.example.data.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import java.io.File
import java.io.FileInputStream
import java.net.URI
import java.security.MessageDigest

/**
 * Verifies download URLs, private cache path confinement, SHA-256 integrity,
 * package identity, version upgrade direction, and signing certificate compatibility.
 */
object UpdateSecurityVerifier {

    private val ALLOWED_HOSTS = setOf(
        "api.github.com",
        "github.com",
        "raw.githubusercontent.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "codeload.github.com"
    )

    private val SHA256_REGEX = Regex("^[a-fA-F0-9]{64}$")

    fun validateAllowedHttpsUrl(rawUrl: String): Result<URI> {
        return try {
            val uri = URI(rawUrl.trim())
            val scheme = uri.scheme?.lowercase()
            val host = uri.host?.lowercase()
            when {
                scheme != "https" -> Result.failure(SecurityException("Only HTTPS update URLs are allowed."))
                host.isNullOrBlank() -> Result.failure(SecurityException("Update URL is missing a valid host."))
                !ALLOWED_HOSTS.contains(host) -> Result.failure(
                    SecurityException("Blocked untrusted download host: $host")
                )
                else -> Result.success(uri)
            }
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Invalid update URL format."))
        }
    }

    fun isValidSha256(raw: String?): Boolean = !raw.isNullOrBlank() && SHA256_REGEX.matches(raw.trim())

    fun normalizeSha256(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().removePrefix("sha256:").removePrefix("SHA256:").trim()
        return cleaned.lowercase().takeIf { SHA256_REGEX.matches(it) }
    }

    fun resolveConfinedFile(baseDir: File, fileName: String): File {
        if (!baseDir.exists()) baseDir.mkdirs()
        val safeName = File(fileName).name
        val resolved = File(baseDir, safeName).canonicalFile
        val baseCanonical = baseDir.canonicalPath
        if (!resolved.path.startsWith(baseCanonical + File.separator)) {
            throw SecurityException("Refused unsafe update file path.")
        }
        return resolved
    }

    fun computeFileSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun constantTimeEquals(expectedHex: String, actualHex: String): Boolean {
        val a = expectedHex.lowercase().toByteArray(Charsets.US_ASCII)
        val b = actualHex.lowercase().toByteArray(Charsets.US_ASCII)
        return MessageDigest.isEqual(a, b)
    }

    /**
     * Full pre-install integrity and certificate compatibility check:
     * 1. Non-empty file and optional/expected SHA-256 match
     * 2. Valid APK archive readable by PackageManager
     * 3. Matching application packageName
     * 4. Strictly higher versionCode than currently installed app
     * 5. Compatible signing certificate SHA-256 fingerprint
     */
    fun verifyApkForInstall(
        context: Context,
        apkFile: File,
        expectedSha256: String?,
        installedVersionCode: Long
    ): Result<Unit> {
        if (!apkFile.exists() || apkFile.length() < 10_000L) {
            return Result.failure(IllegalStateException("Downloaded APK is incomplete or corrupted."))
        }

        val normalizedExpected = normalizeSha256(expectedSha256)
        if (normalizedExpected != null) {
            val actualHash = computeFileSha256(apkFile)
            if (!constantTimeEquals(normalizedExpected, actualHash)) {
                return Result.failure(
                    SecurityException("APK checksum verification failed. Please retry the download.")
                )
            }
        }

        val pm = context.packageManager
        val flags = signatureFlags()
        val archiveInfo = getPackageArchiveInfoCompat(pm, apkFile.absolutePath, flags)
            ?: return Result.failure(
                IllegalStateException("Downloaded file is not a valid Android APK package.")
            )

        if (archiveInfo.packageName != context.packageName) {
            return Result.failure(
                SecurityException("APK package name mismatch (${archiveInfo.packageName}). Update aborted.")
            )
        }

        val archiveVersionCode = PackageInfoCompat.getLongVersionCode(archiveInfo)
        if (archiveVersionCode <= installedVersionCode) {
            return Result.failure(
                IllegalStateException(
                    "Downloaded APK build ($archiveVersionCode) is not newer than installed build ($installedVersionCode)."
                )
            )
        }

        val installedInfo = getInstalledPackageInfoCompat(pm, context.packageName, flags)
            ?: return Result.failure(IllegalStateException("Could not read installed app signature."))

        val installedDigests = extractSignerSha256Digests(installedInfo)
        val archiveDigests = extractSignerSha256Digests(archiveInfo)

        if (installedDigests.isEmpty() || archiveDigests.isEmpty()) {
            return Result.failure(
                SecurityException("Unable to verify signing certificates. Update cancelled for safety.")
            )
        }

        val compatible = archiveDigests.any { installedDigests.contains(it) }
        if (!compatible) {
            return Result.failure(
                SecurityException(
                    "Signing certificate mismatch. This update was signed with a different key and cannot safely upgrade your installed app."
                )
            )
        }

        return Result.success(Unit)
    }

    @Suppress("DEPRECATION")
    private fun signatureFlags(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }

    @Suppress("DEPRECATION")
    private fun getPackageArchiveInfoCompat(pm: PackageManager, path: String, flags: Int): PackageInfo? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(path, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            pm.getPackageArchiveInfo(path, flags)
        }

    @Suppress("DEPRECATION")
    private fun getInstalledPackageInfoCompat(pm: PackageManager, pkg: String, flags: Int): PackageInfo? =
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                pm.getPackageInfo(pkg, flags)
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }

    @Suppress("DEPRECATION")
    private fun extractSignerSha256Digests(info: PackageInfo): Set<String> {
        val signatures: Array<out Signature>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo ?: return emptySet()
            if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
        } else {
            info.signatures
        }
        if (signatures.isNullOrEmpty()) return emptySet()

        val md = MessageDigest.getInstance("SHA-256")
        return signatures.mapTo(mutableSetOf()) { sig ->
            md.reset()
            md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }
    }
}
