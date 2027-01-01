package com.bukas.app.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.bukas.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val apkName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val sha256DownloadUrl: String?,
    val publishedAt: String
)

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class UpToDate(val checkedAtMs: Long) : AppUpdateState
    data class Available(val release: AppReleaseInfo) : AppUpdateState
    data class Downloading(
        val release: AppReleaseInfo,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : AppUpdateState
    data class Verifying(val release: AppReleaseInfo) : AppUpdateState
    data class ReadyToInstall(
        val release: AppReleaseInfo,
        val apkPath: String,
        val sha256Verified: Boolean
    ) : AppUpdateState
    data class NeedsInstallPermission(
        val release: AppReleaseInfo,
        val apkPath: String,
        val sha256Verified: Boolean
    ) : AppUpdateState
    data class Error(
        val message: String,
        val release: AppReleaseInfo? = null
    ) : AppUpdateState
}

object AppUpdateValidator {
    private val TRUSTED_EXACT_HOSTS = setOf(
        "api.github.com",
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com"
    )
    private val HEX_64_REGEX = Regex("(?i)\\b([0-9a-f]{64})\\b")

    fun parseSemVer(raw: String): Triple<Int, Int, Int>? {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()
        if (cleaned.isEmpty()) return null
        val parts = cleaned.split('.')
        if (parts.isEmpty() || parts.size > 3) return null
        val nums = parts.map { it.toIntOrNull() ?: return null }
        if (nums.any { it < 0 }) return null
        return Triple(nums.getOrElse(0) { 0 }, nums.getOrElse(1) { 0 }, nums.getOrElse(2) { 0 })
    }

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remote = parseSemVer(remoteTag) ?: return false
        val current = parseSemVer(currentVersion) ?: return false
        if (remote.first != current.first) return remote.first > current.first
        if (remote.second != current.second) return remote.second > current.second
        return remote.third > current.third
    }

    fun isTrustedGitHubUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        return try {
            val uri = URI(trimmed)
            if (!uri.scheme.equals("https", ignoreCase = true)) return false
            if (uri.userInfo != null) return false
            val host = uri.host?.lowercase() ?: return false
            host in TRUSTED_EXACT_HOSTS || host.endsWith(".githubusercontent.com")
        } catch (_: Exception) {
            false
        }
    }

    fun parseSha256Text(raw: String): String? {
        return HEX_64_REGEX.find(raw.trim())?.groupValues?.get(1)?.lowercase()
    }
}

object AppUpdateManager {
    const val LATEST_RELEASE_URL = "https://api.github.com/repos/krsendev/BuKas/releases/latest"
    private const val MAX_APK_BYTES = 100L * 1024L * 1024L
    private const val MAX_JSON_BYTES = 2L * 1024L * 1024L
    private const val MAX_SHA_BYTES = 4096L
    private const val MAX_REDIRECTS = 5
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_JSON_TIMEOUT_MS = 15_000
    private const val READ_APK_TIMEOUT_MS = 30_000
    private const val AUTO_CHECK_INTERVAL_MS = 12L * 60L * 60L * 1000L

    private const val PREFS_NAME = "bukas_updater"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val KEY_DISMISSED_TAG = "dismissed_tag"
    private const val UPDATE_CACHE_DIR = "apk_updates"

    sealed interface CheckResult {
        data class UpdateAvailable(val release: AppReleaseInfo) : CheckResult
        data object UpToDate : CheckResult
        data class Failure(val message: String) : CheckResult
    }

    data class VerifiedApk(
        val apkFile: File,
        val sha256Verified: Boolean
    )

    fun shouldAutoCheck(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val last = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
        return (System.currentTimeMillis() - last) >= AUTO_CHECK_INTERVAL_MS
    }

    fun markCheckedNow(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis())
            .apply()
    }

    fun getDismissedTag(context: Context): String? {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_DISMISSED_TAG, null)
            ?.takeIf { it.isNotBlank() }
    }

    fun setDismissedTag(context: Context, tag: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DISMISSED_TAG, tag)
            .apply()
    }

    fun cleanupOldApks(context: Context) {
        val dir = File(context.cacheDir, UPDATE_CACHE_DIR)
        if (!dir.exists()) return
        dir.listFiles()?.forEach { runCatching { it.delete() } }
    }

    suspend fun checkLatestRelease(currentVersionName: String): CheckResult =
        withContext(Dispatchers.IO) {
            try {
                val conn = openTrustedConnection(
                    url = LATEST_RELEASE_URL,
                    accept = "application/vnd.github+json",
                    readTimeoutMs = READ_JSON_TIMEOUT_MS
                )
                try {
                    val code = conn.responseCode
                    if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                        return@withContext CheckResult.UpToDate
                    }
                    if (code !in 200..299) {
                        val msg = if (code == 403 || code == 429) {
                            "Batas akses GitHub tercapai. Coba beberapa saat lagi."
                        } else {
                            "Gagal memeriksa pembaruan (kode $code)."
                        }
                        return@withContext CheckResult.Failure(msg)
                    }
                    val body = readBoundedUtf8(conn, MAX_JSON_BYTES)
                    val obj = JSONObject(body)
                    if (obj.optBoolean("draft", false) || obj.optBoolean("prerelease", false)) {
                        return@withContext CheckResult.UpToDate
                    }
                    val tagName = obj.optString("tag_name", "").trim()
                    if (tagName.isEmpty()) {
                        return@withContext CheckResult.UpToDate
                    }
                    if (!AppUpdateValidator.isNewerVersion(tagName, currentVersionName)) {
                        return@withContext CheckResult.UpToDate
                    }

                    val assets = obj.optJSONArray("assets") ?: return@withContext CheckResult.UpToDate
                    var selectedApkName: String? = null
                    var selectedApkUrl: String? = null
                    var selectedApkSize = 0L
                    val shaAssets = mutableMapOf<String, String>()

                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "").trim()
                        val dlUrl = asset.optString("browser_download_url", "").trim()
                        val size = asset.optLong("size", 0L)
                        if (name.isEmpty() || !AppUpdateValidator.isTrustedGitHubUrl(dlUrl)) continue
                        if (name.lowercase().endsWith(".apk.sha256")) {
                            shaAssets[name.removeSuffix(".sha256")] = dlUrl
                        } else if (name.lowercase().endsWith(".apk")) {
                            val isPreferred = name.startsWith("BuKas", ignoreCase = true)
                            val prevPreferred = selectedApkName?.startsWith("BuKas", ignoreCase = true) == true
                            if (selectedApkName == null || (isPreferred && !prevPreferred)) {
                                selectedApkName = name
                                selectedApkUrl = dlUrl
                                selectedApkSize = size
                            }
                        }
                    }

                    if (selectedApkName == null || selectedApkUrl == null) {
                        return@withContext CheckResult.UpToDate
                    }

                    val shaUrl = shaAssets[selectedApkName] ?: shaAssets.values.firstOrNull()
                    val htmlUrl = obj.optString("html_url", "").trim().ifEmpty {
                        "https://github.com/krsendev/BuKas/releases/latest"
                    }
                    val release = AppReleaseInfo(
                        tagName = tagName,
                        versionName = tagName.removePrefix("v").removePrefix("V"),
                        title = obj.optString("name", "").trim().ifEmpty { "BuKas $tagName" },
                        notes = obj.optString("body", "").trim(),
                        htmlUrl = htmlUrl,
                        apkName = selectedApkName,
                        apkDownloadUrl = selectedApkUrl,
                        apkSizeBytes = selectedApkSize,
                        sha256DownloadUrl = shaUrl,
                        publishedAt = obj.optString("published_at", "").trim()
                    )
                    CheckResult.UpdateAvailable(release)
                } finally {
                    conn.disconnect()
                }
            } catch (e: SecurityException) {
                CheckResult.Failure(e.message ?: "URL pembaruan tidak tepercaya.")
            } catch (_: Exception) {
                CheckResult.Failure("Tidak dapat terhubung ke GitHub. Periksa koneksi internet.")
            }
        }

    suspend fun downloadAndVerifyApk(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): VerifiedApk = withContext(Dispatchers.IO) {
        if (!AppUpdateValidator.isTrustedGitHubUrl(release.apkDownloadUrl)) {
            throw SecurityException("Sumber unduhan APK tidak tepercaya.")
        }

        val dir = File(context.cacheDir, UPDATE_CACHE_DIR).apply { mkdirs() }
        dir.listFiles()?.forEach { runCatching { it.delete() } }

        val safeFileName = release.apkName
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .let { if (it.lowercase().endsWith(".apk")) it else "$it.apk" }
        val tmpFile = File(dir, "$safeFileName.tmp")
        val finalFile = File(dir, safeFileName)

        try {
            val expectedSha = release.sha256DownloadUrl?.let { shaUrl ->
                val shaConn = openTrustedConnection(
                    url = shaUrl,
                    accept = "text/plain",
                    readTimeoutMs = READ_JSON_TIMEOUT_MS
                )
                try {
                    if (shaConn.responseCode !in 200..299) {
                        throw SecurityException("Gagal mengunduh file checksum SHA-256.")
                    }
                    val text = readBoundedUtf8(shaConn, MAX_SHA_BYTES)
                    AppUpdateValidator.parseSha256Text(text)
                        ?: throw SecurityException("Format checksum SHA-256 tidak valid.")
                } finally {
                    shaConn.disconnect()
                }
            }

            val conn = openTrustedConnection(
                url = release.apkDownloadUrl,
                accept = "application/octet-stream",
                readTimeoutMs = READ_APK_TIMEOUT_MS
            )
            val actualShaHex: String
            try {
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("Gagal mengunduh APK (kode ${conn.responseCode}).")
                }
                val reportedLen = conn.contentLengthLong
                val totalBytes = when {
                    reportedLen > 0L -> reportedLen
                    release.apkSizeBytes > 0L -> release.apkSizeBytes
                    else -> -1L
                }
                if (totalBytes > MAX_APK_BYTES) {
                    throw SecurityException("Ukuran APK melebihi batas aman.")
                }

                val digest = MessageDigest.getInstance("SHA-256")
                var downloaded = 0L
                var lastReportMs = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            downloaded += n
                            if (downloaded > MAX_APK_BYTES) {
                                throw SecurityException("Ukuran unduhan APK melebihi batas aman.")
                            }
                            digest.update(buf, 0, n)
                            output.write(buf, 0, n)
                            val now = System.currentTimeMillis()
                            if (now - lastReportMs >= 120L || (totalBytes > 0L && downloaded >= totalBytes)) {
                                lastReportMs = now
                                onProgress(downloaded, totalBytes)
                            }
                        }
                    }
                }
                if (downloaded <= 0L) {
                    throw IllegalStateException("File APK kosong.")
                }
                actualShaHex = digest.digest().joinToString("") { "%02x".format(it) }
            } finally {
                conn.disconnect()
            }

            val shaVerified = if (expectedSha != null) {
                val ok = MessageDigest.isEqual(
                    actualShaHex.lowercase().toByteArray(Charsets.US_ASCII),
                    expectedSha.lowercase().toByteArray(Charsets.US_ASCII)
                )
                if (!ok) {
                    throw SecurityException("Verifikasi integritas SHA-256 gagal. Unduhan dibatalkan.")
                }
                true
            } else {
                false
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tmpFile.renameTo(finalFile)) {
                tmpFile.copyTo(finalFile, overwrite = true)
                tmpFile.delete()
            }

            verifyApkPackageAndSigner(context, finalFile)
            VerifiedApk(apkFile = finalFile, sha256Verified = shaVerified)
        } catch (e: Throwable) {
            runCatching { tmpFile.delete() }
            runCatching { finalFile.delete() }
            throw e
        }
    }

    private fun verifyApkPackageAndSigner(context: Context, apkFile: File) {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }

        val archiveInfo: PackageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(
                apkFile.absolutePath,
                PackageManager.PackageInfoFlags.of(flags.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
        } ?: throw SecurityException("File APK rusak atau tidak valid.")

        if (archiveInfo.packageName != context.packageName) {
            throw SecurityException("ID paket APK tidak cocok dengan BuKas.")
        }

        if (!BuildConfig.DEBUG) {
            val installedInfo: PackageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(flags.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, flags)
            }

            val archiveVer = packageVersionCode(archiveInfo)
            val currentVer = packageVersionCode(installedInfo)
            if (archiveVer < currentVer) {
                throw SecurityException("Versi APK lebih lama dari yang terpasang.")
            }

            val installedDigests = signerDigests(installedInfo)
            val archiveDigests = signerDigests(archiveInfo)
            if (installedDigests.isEmpty() || archiveDigests.isEmpty() || installedDigests.intersect(archiveDigests).isEmpty()) {
                throw SecurityException("Tanda tangan APK tidak cocok dengan BuKas resmi.")
            }
        }
    }

    private fun packageVersionCode(info: PackageInfo): Long {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
    }

    private fun signerDigests(info: PackageInfo): Set<String> {
        val sigBytes: List<ByteArray> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo ?: return emptySet()
            val sigs = if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
            sigs?.map { it.toByteArray() } ?: emptyList()
        } else {
            @Suppress("DEPRECATION")
            info.signatures?.map { it.toByteArray() } ?: emptyList()
        }
        return sigBytes.map { bytes ->
            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    fun canInstallPackages(context: Context): Boolean {
        return context.packageManager.canRequestPackageInstalls()
    }

    fun createInstallPermissionIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        )
    }

    fun launchInstaller(context: Context, apkFile: File): Boolean {
        if (!canInstallPackages(context)) return false
        if (!apkFile.isFile) return false
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return true
    }

    private fun openTrustedConnection(
        url: String,
        accept: String,
        readTimeoutMs: Int
    ): HttpURLConnection {
        var currentUrl = url
        repeat(MAX_REDIRECTS + 1) {
            if (!AppUpdateValidator.isTrustedGitHubUrl(currentUrl)) {
                throw SecurityException("URL pengalihan tidak berasal dari domain GitHub resmi.")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = readTimeoutMs
                setRequestProperty("Accept", accept)
                setRequestProperty("User-Agent", "BuKas-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_MOVED_PERM ||
                code == HttpURLConnection.HTTP_MOVED_TEMP ||
                code == HttpURLConnection.HTTP_SEE_OTHER ||
                code == 307 ||
                code == 308
            ) {
                val loc = conn.getHeaderField("Location")?.trim().orEmpty()
                conn.disconnect()
                if (loc.isEmpty()) {
                    throw SecurityException("Redirect tidak valid dari server pembaruan.")
                }
                currentUrl = URI(currentUrl).resolve(loc).toString()
            } else {
                return conn
            }
        }
        throw SecurityException("Terlalu banyak pengalihan saat menghubungi GitHub.")
    }

    private fun readBoundedUtf8(conn: HttpURLConnection, maxBytes: Long): String {
        return conn.inputStream.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0L
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                total += n
                if (total > maxBytes) {
                    throw SecurityException("Respons server terlalu besar.")
                }
                out.write(buf, 0, n)
            }
            out.toString(Charsets.UTF_8.name())
        }
    }
}
