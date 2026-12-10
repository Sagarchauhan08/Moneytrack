package com.moneytrack.data.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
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
