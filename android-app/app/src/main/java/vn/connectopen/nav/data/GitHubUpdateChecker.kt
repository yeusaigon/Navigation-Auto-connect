package vn.connectopen.nav.data

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import javax.net.ssl.SSLException

data class AppReleaseUpdate(
    val currentVersion: String,
    val latestVersion: String,
    val releaseNotes: String,
    val downloadUrl: String
)

sealed class UpdateCheckOutcome {
    data class UpdateAvailable(val update: AppReleaseUpdate) : UpdateCheckOutcome()
    data object UpToDate : UpdateCheckOutcome()
    data class Error(val reason: String) : UpdateCheckOutcome()
}

/**
 * Connect Open standard GitHub Releases updater pointing to yeusaigon/Navigation-Auto-connect.
 * Tries GitHub REST API first, then automatically falls back to GitHub Web redirect + expanded_assets
 * when API rate limits (HTTP 403/429) or transient failures occur.
 */
object GitHubUpdateChecker {

    private const val REPO_URL = "https://github.com/yeusaigon/Navigation-Auto-connect"
    private const val RELEASES_API =
        "https://api.github.com/repos/yeusaigon/Navigation-Auto-connect/releases/latest"
    const val RELEASES_HTML = "$REPO_URL/releases"
    private const val RELEASES_LATEST_WEB = "$REPO_URL/releases/latest"
    private const val EXPANDED_ASSETS_PREFIX = "$REPO_URL/releases/expanded_assets/"
    private const val TIMEOUT_MS = 10_000

    fun checkLatestSync(currentVersion: String): AppReleaseUpdate? =
        (checkLatestOutcome(currentVersion) as? UpdateCheckOutcome.UpdateAvailable)?.update

    fun checkLatestOutcome(currentVersion: String): UpdateCheckOutcome {
        val cleanCurrent = normalizeVersion(currentVersion)
        val apiOutcome = fetchViaApi(currentVersion)
        if (apiOutcome !is UpdateCheckOutcome.Error) {
            return apiOutcome
        }
        val webOutcome = fetchViaWebRedirect(cleanCurrent)
        return if (webOutcome !is UpdateCheckOutcome.Error) webOutcome else apiOutcome
    }

    private fun fetchViaApi(currentVersion: String): UpdateCheckOutcome {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(RELEASES_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                useCaches = false
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "NavConnect/$currentVersion (Android)")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return UpdateCheckOutcome.Error("GitHub HTTP $code")
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(body)
            val rawTag = root.optString("tag_name").trim()
            if (rawTag.isEmpty()) return UpdateCheckOutcome.Error("Empty release tag")
            val parsed = parseReleaseJson(body, currentVersion)
            if (parsed != null) UpdateCheckOutcome.UpdateAvailable(parsed) else UpdateCheckOutcome.UpToDate
        } catch (e: Exception) {
            UpdateCheckOutcome.Error(describeNetworkError(e))
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchViaWebRedirect(cleanCurrent: String): UpdateCheckOutcome {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(RELEASES_LATEST_WEB).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "NavConnect/$cleanCurrent (Android)")
            }
            val code = conn.responseCode
            val location = conn.getHeaderField("Location").orEmpty()
            val rawTag = extractTagFromLocationUrl(location)
                ?: return UpdateCheckOutcome.Error("Web redirect HTTP $code")
            val cleanLatest = normalizeVersion(rawTag)
            if (!isNewerVersion(cleanLatest, cleanCurrent)) {
                return UpdateCheckOutcome.UpToDate
            }
            val apkUrl = fetchApkUrlFromExpandedAssets(rawTag, cleanCurrent)
                ?: "$REPO_URL/releases/tag/$rawTag"
            UpdateCheckOutcome.UpdateAvailable(
                AppReleaseUpdate(
                    currentVersion = cleanCurrent,
                    latestVersion = cleanLatest,
                    releaseNotes = "",
                    downloadUrl = apkUrl
                )
            )
        } catch (e: Exception) {
            UpdateCheckOutcome.Error(describeNetworkError(e))
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchApkUrlFromExpandedAssets(tag: String, currentVersion: String): String? {
        var conn: HttpURLConnection? = null
        return runCatching {
            conn = (URL("$EXPANDED_ASSETS_PREFIX$tag").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("User-Agent", "NavConnect/$currentVersion (Android)")
            }
            if (conn!!.responseCode !in 200..299) return@runCatching null
            val html = conn!!.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            extractApkUrlFromExpandedAssetsHtml(html)
        }.getOrNull().also {
            conn?.disconnect()
        }
    }

    internal fun extractTagFromLocationUrl(location: String?): String? {
        if (location.isNullOrBlank()) return null
        val marker = "/releases/tag/"
        val idx = location.indexOf(marker)
        if (idx < 0) return null
        return location.substring(idx + marker.length)
            .substringBefore('?')
            .substringBefore('#')
            .substringBefore('/')
            .trim()
            .takeIf { it.isNotEmpty() }
    }

    internal fun extractApkUrlFromExpandedAssetsHtml(html: String): String? {
        val regex = Regex(
            """/yeusaigon/Navigation-Auto-connect/releases/download/[^"'\s<>]+\.apk""",
            RegexOption.IGNORE_CASE
        )
        val match = regex.find(html)?.value ?: return null
        return "https://github.com$match"
    }

    private fun describeNetworkError(e: Exception): String = when (e) {
        is UnknownHostException -> "Offline"
        is SocketTimeoutException -> "Timeout"
        is SSLException -> "SSL"
        else -> e.javaClass.simpleName
    }

    fun parseReleaseJson(jsonText: String, currentVersion: String): AppReleaseUpdate? {
        return try {
            val root = JSONObject(jsonText)
            if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) return null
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
