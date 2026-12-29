package vn.connectopen.nav.data

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppReleaseUpdate(
    val currentVersion: String,
    val latestVersion: String,
    val releaseNotes: String,
    val downloadUrl: String
)

/**
 * Connect Open standard GitHub Releases updater pointing to yeusaigon/Navigation-Auto-connect.
 * Strips Markdown formatting and technical tokens per Connect-Family-Standards.
 */
object GitHubUpdateChecker {

    private const val RELEASES_API =
        "https://api.github.com/repos/yeusaigon/Navigation-Auto-connect/releases/latest"
    const val RELEASES_HTML =
        "https://github.com/yeusaigon/Navigation-Auto-connect/releases"

    fun checkLatestSync(currentVersion: String): AppReleaseUpdate? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(RELEASES_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 5_000
                useCaches = false
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "NavConnect/$currentVersion")
            }
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseReleaseJson(body, currentVersion)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    fun parseReleaseJson(jsonText: String, currentVersion: String): AppReleaseUpdate? {
        return try {
            val root = JSONObject(jsonText)
            val rawTag = root.optString("tag_name").trim()
            if (rawTag.isEmpty()) return null
            val cleanLatest = normalizeVersion(rawTag)
            val cleanCurrent = normalizeVersion(currentVersion)
            if (!isNewerVersion(cleanLatest, cleanCurrent)) return null

            var downloadUrl = root.optString("html_url").ifBlank { RELEASES_HTML }
            val assets = root.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    val browserUrl = asset.optString("browser_download_url")
                    if (name.endsWith(".apk", ignoreCase = true) && browserUrl.isNotBlank()) {
                        downloadUrl = browserUrl
                        break
                    }
                }
            }

            val cleanNotes = cleanReleaseNotes(root.optString("body"))
            AppReleaseUpdate(
                currentVersion = cleanCurrent,
                latestVersion = cleanLatest,
                releaseNotes = cleanNotes,
                downloadUrl = downloadUrl
            )
        } catch (_: Exception) {
            null
        }
    }

    fun normalizeVersion(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V").substringBefore('-')

    fun isNewerVersion(latest: String, current: String): Boolean {
        val lParts = latest.split('.').map { it.toIntOrNull() ?: 0 }
        val cParts = current.split('.').map { it.toIntOrNull() ?: 0 }
        val len = maxOf(lParts.size, cParts.size)
        for (i in 0 until len) {
            val l = lParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }

    fun cleanReleaseNotes(rawBody: String): String {
        if (rawBody.isBlank()) return ""
        val lines = rawBody.lines()
            .map { it.trim() }
            .filter { line ->
                line.isNotEmpty() &&
                    !line.startsWith("#") &&
                    !line.contains("SHA-256", ignoreCase = true) &&
                    !line.contains(".kt") &&
                    !line.contains(".xml")
            }
            .map { line ->
                line.replace(Regex("`[^`]*`"), "")
                    .replace("**", "")
                    .replace(Regex("^[-*•]\\s*"), "• ")
                    .replace(Regex("\\s{2,}"), " ")
                    .trim()
            }
            .filter { it.length > 2 }
            .take(3)
        val joined = lines.joinToString("\n")
        return if (joined.length <= 220) joined else joined.take(217).trimEnd() + "..."
    }
}
