package com.moneytrack.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppReleaseInfo(
    val tagName: String,
    val title: String,
    val changelog: String,
    val apkDownloadUrl: String,
    val htmlUrl: String
)

object AppUpdateChecker {

    private const val RELEASES_LATEST_URL =
        "https://api.github.com/repos/Sagarchauhan08/Moneytrack/releases/latest"

    /**
     * Fetches the latest GitHub release and compares its tag against [currentVersionName].
     * Returns [AppReleaseInfo] only when a newer release exists.
     */
    suspend fun checkForUpdate(currentVersionName: String): Result<AppReleaseInfo?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val connection = (URL(RELEASES_LATEST_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "MoneyTrack-Android")
                }

                val code = connection.responseCode
                if (code != HttpURLConnection.HTTP_OK) {
                    return@runCatching null
                }

                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tagName = json.optString("tag_name", "").trim()
                if (tagName.isBlank() || !isNewerVersion(tagName, currentVersionName)) {
                    return@runCatching null
                }

                val releaseTitle = json.optString("name", tagName).ifBlank { tagName }
                val changelog = json.optString("body", "Bug fixes and UI improvements.")
                    .ifBlank { "Bug fixes and UI improvements." }
                val htmlUrl = json.optString("html_url", "https://github.com/Sagarchauhan08/Moneytrack/releases")

                var apkUrl = ""
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url", "")
                            break
                        }
                    }
                }

                AppReleaseInfo(
                    tagName = tagName,
                    title = releaseTitle,
                    changelog = changelog,
                    apkDownloadUrl = apkUrl,
                    htmlUrl = htmlUrl
                )
            }
        }

    /**
     * Downloads the APK directly inside the app's cache folder with progress callbacks (0f..1f),
     * then launches Android's package installer without opening an external browser.
     */
    suspend fun downloadAndInstallApk(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (Float) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val downloadUrl = release.apkDownloadUrl
            require(downloadUrl.isNotBlank()) { "No APK asset found in release ${release.tagName}." }

            // Ensure Android permits this app to install unknown packages
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                withContext(Dispatchers.Main) {
                    val permIntent = Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    ).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(permIntent)
                }
                error("Please allow 'Install unknown apps' for MoneyTrack, then tap Download & Install again.")
            }

            // Follow GitHub release asset redirects cleanly
            var currentUrl = downloadUrl
            var connection: HttpURLConnection
            var redirects = 0
            while (true) {
                connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", "MoneyTrack-Android")
                }
                val responseCode = connection.responseCode
                if (responseCode in 300..399) {
                    val location = connection.getHeaderField("Location")
                        ?: error("Redirect location missing while downloading update.")
                    connection.disconnect()
                    currentUrl = location
                    redirects++
                    require(redirects <= 5) { "Too many redirects while downloading update." }
                } else {
                    break
                }
            }

            require(connection.responseCode == HttpURLConnection.HTTP_OK) {
                "Download failed (HTTP ${connection.responseCode})."
            }

            val totalBytes = connection.contentLengthLong
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { it.delete() }
            val apkFile = File(updatesDir, "MoneyTrack_${release.tagName}.apk")

            connection.inputStream.use { input ->
                FileOutputStream(apkFile).use { output ->
                    val buffer = ByteArray(8 * 1024)
                    var downloaded = 0L
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            val pct = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            withContext(Dispatchers.Main) { onProgress(pct) }
                        }
                    }
                    output.flush()
                }
            }
            connection.disconnect()

            withContext(Dispatchers.Main) {
                onProgress(1f)
                val apkUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    apkFile
                )
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(apkUri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(installIntent)
            }
        }
    }

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remoteParts = remoteTag.removePrefix("v").removePrefix("V")
            .split(".", "-")
            .mapNotNull { it.toIntOrNull() }
        val localParts = currentVersion.removePrefix("v").removePrefix("V")
            .split(".", "-")
            .mapNotNull { it.toIntOrNull() }

        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }
}
