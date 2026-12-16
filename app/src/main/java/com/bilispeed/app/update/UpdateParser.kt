package com.bilispeed.app.update

import org.json.JSONObject

data class ReleaseInfo(
    val versionName: String,
    val versionCode: Int?,
    val apkUrl: String,
    val releaseNotes: String,
    val publishedAt: String = ""
)

enum class UpdateSourceType {
    GITHUB_RELEASES,
    CUSTOM_JSON
}

data class ResolvedUpdateEndpoint(
    val url: String,
    val type: UpdateSourceType,
    val githubRepo: String? = null
)

object UpdateParser {

    val DEFAULT_CHINA_PROXIES = listOf(
        "https://hk.gh-proxy.org/",
        "https://cdn.gh-proxy.org/",
        "https://gh-proxy.org/",
        "https://edgeone.gh-proxy.org/",
        "https://hk.gh-proxy.com/",
        "https://gh-proxy.com/"
    )

    private val OWNER_REPO_REGEX = Regex("""^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$""")
    private val GITHUB_URL_REGEX = Regex(
        """^https?://github\.com/([A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+?)(?:\.git)?(?:/.*)?$""",
        RegexOption.IGNORE_CASE
    )
    private val GITHUB_API_REGEX = Regex(
        """^https?://api\.github\.com/repos/([A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+)/releases""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Resolves user-configured update source:
     * - "owner/repo" or "https://github.com/owner/repo" -> GitHub Releases
     * - Any other http(s) URL -> Custom version.json manifest URL
     */
    fun resolveEndpoint(rawSource: String): ResolvedUpdateEndpoint? {
        val trimmed = rawSource.trim()
        if (trimmed.isEmpty()) return null

        if (OWNER_REPO_REGEX.matches(trimmed)) {
            return ResolvedUpdateEndpoint(
                url = "https://api.github.com/repos/$trimmed/releases/latest",
                type = UpdateSourceType.GITHUB_RELEASES,
                githubRepo = trimmed
            )
        }

        val ghMatch = GITHUB_URL_REGEX.find(trimmed)
        if (ghMatch != null && !trimmed.contains("/raw/", ignoreCase = true) && !trimmed.endsWith(".json", ignoreCase = true)) {
            val repo = ghMatch.groupValues[1]
            return ResolvedUpdateEndpoint(
                url = "https://api.github.com/repos/$repo/releases/latest",
                type = UpdateSourceType.GITHUB_RELEASES,
                githubRepo = repo
            )
        }

        val apiMatch = GITHUB_API_REGEX.find(trimmed)
        if (apiMatch != null) {
            return ResolvedUpdateEndpoint(
                url = trimmed,
                type = UpdateSourceType.GITHUB_RELEASES,
                githubRepo = apiMatch.groupValues[1]
            )
        }

        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return ResolvedUpdateEndpoint(url = trimmed, type = UpdateSourceType.CUSTOM_JSON)
        }

        return null
    }

    /**
     * Builds ordered candidate manifest URLs for checking updates, prioritizing China-accessible
     * release download mirrors (which avoid api.github.com 403 rate limits) with automatic fallback.
     */
    fun buildCheckCandidates(
        endpoint: ResolvedUpdateEndpoint,
        customProxyPrefix: String = ""
    ): List<Pair<String, UpdateSourceType>> {
        val out = LinkedHashSet<Pair<String, UpdateSourceType>>()
        val proxies = buildProxyList(customProxyPrefix)

        if (endpoint.type == UpdateSourceType.GITHUB_RELEASES && !endpoint.githubRepo.isNullOrBlank()) {
            val repo = endpoint.githubRepo
            val releaseManifestUrl = "https://github.com/$repo/releases/latest/download/version.json"
            // 1. China-friendly proxy mirrors for latest release version.json (no API 403 limit)
            for (proxy in proxies) {
                out.add(applyProxyPrefix(releaseManifestUrl, proxy) to UpdateSourceType.CUSTOM_JSON)
            }
            // 2. Direct release version.json
            out.add(releaseManifestUrl to UpdateSourceType.CUSTOM_JSON)
            // 3. Fallback to official GitHub Releases API (for repos without version.json asset)
            out.add(endpoint.url to UpdateSourceType.GITHUB_RELEASES)
        } else {
            if (isGitHubDownloadableUrl(endpoint.url)) {
                for (proxy in proxies) {
                    out.add(applyProxyPrefix(endpoint.url, proxy) to UpdateSourceType.CUSTOM_JSON)
                }
            }
            out.add(endpoint.url to UpdateSourceType.CUSTOM_JSON)
        }

        return out.toList()
    }

    /**
     * Builds ordered candidate APK download URLs (custom proxy -> built-in China proxies -> direct).
     */
    fun buildDownloadCandidates(rawApkUrl: String, customProxyPrefix: String = ""): List<String> {
        val cleanUrl = stripKnownProxyPrefix(rawApkUrl)
        val out = LinkedHashSet<String>()
        if (isGitHubDownloadableUrl(cleanUrl)) {
            for (proxy in buildProxyList(customProxyPrefix)) {
                out.add(applyProxyPrefix(cleanUrl, proxy))
            }
        }
        out.add(cleanUrl)
        return out.toList()
    }

    fun applyProxyPrefix(downloadUrl: String, proxyPrefix: String): String {
        val prefix = proxyPrefix.trim()
        if (prefix.isEmpty()) return downloadUrl
        if (!isGitHubDownloadableUrl(downloadUrl)) {
            return downloadUrl
        }
        val normalizedPrefix = if (prefix.endsWith("/")) prefix else "$prefix/"
        return normalizedPrefix + downloadUrl
    }

    fun parseGitHubReleaseJson(jsonText: String): ReleaseInfo? {
        val root = JSONObject(jsonText)
        val tagName = root.optString("tag_name").trim()
        val versionName = tagName.ifEmpty { root.optString("name").trim() }
        if (versionName.isEmpty()) return null

        val body = root.optString("body").trim().ifEmpty { "修复已知问题并优化播放体验。" }
        val publishedAt = root.optString("published_at").trim()
        val assets = root.optJSONArray("assets") ?: return null

        var fallbackApkUrl: String? = null
        var preferredApkUrl: String? = null

        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name").lowercase()
            val url = asset.optString("browser_download_url").trim()
            if (name.endsWith(".apk") && url.isNotEmpty()) {
                if (fallbackApkUrl == null) fallbackApkUrl = url
                if (name.contains("release") || !name.contains("debug")) {
                    preferredApkUrl = url
                    break
                }
            }
        }

        val apkUrl = preferredApkUrl ?: fallbackApkUrl ?: return null
        return ReleaseInfo(
            versionName = cleanVersionLabel(versionName),
            versionCode = null,
            apkUrl = stripKnownProxyPrefix(apkUrl),
            releaseNotes = body,
            publishedAt = publishedAt
        )
    }

    fun parseCustomManifestJson(jsonText: String): ReleaseInfo? {
        val root = JSONObject(jsonText)
        val versionName = root.optString("versionName")
            .ifBlank { root.optString("version") }
            .ifBlank { root.optString("tag_name") }
            .trim()
        val versionCode = if (root.has("versionCode") && !root.isNull("versionCode")) {
            root.optInt("versionCode", -1).takeIf { it > 0 }
        } else {
            null
        }
        val apkUrl = root.optString("apkUrl")
            .ifBlank { root.optString("downloadUrl") }
            .ifBlank { root.optString("url") }
            .trim()
        if (apkUrl.isEmpty() || (versionName.isEmpty() && versionCode == null)) return null

        val notes = root.optString("changelog")
            .ifBlank { root.optString("releaseNotes") }
            .ifBlank { root.optString("body") }
            .trim()
            .ifEmpty { "新版本已发布，建议立即更新。" }

        return ReleaseInfo(
            versionName = cleanVersionLabel(versionName.ifEmpty { "build-$versionCode" }),
            versionCode = versionCode,
            apkUrl = stripKnownProxyPrefix(apkUrl),
            releaseNotes = notes,
            publishedAt = root.optString("publishedAt").trim()
        )
    }

    fun isNewerVersion(
        remoteVersionName: String,
        remoteVersionCode: Int?,
        currentVersionName: String,
        currentVersionCode: Int
    ): Boolean {
        if (remoteVersionCode != null && remoteVersionCode > 0) {
            return remoteVersionCode > currentVersionCode
        }
        return compareSemVer(remoteVersionName, currentVersionName) > 0
    }

    fun compareSemVer(remote: String, current: String): Int {
        val rParts = parseNumericParts(remote)
        val cParts = parseNumericParts(current)
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val rv = rParts.getOrElse(i) { 0 }
            val cv = cParts.getOrElse(i) { 0 }
            if (rv != cv) return rv.compareTo(cv)
        }
        return 0
    }

    fun cleanVersionLabel(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V")

    fun extractHostLabel(url: String): String {
        return try {
            java.net.URI(url).host?.lowercase().orEmpty().ifBlank { url }
        } catch (_: Exception) {
            url
        }
    }

    private fun buildProxyList(customProxyPrefix: String): List<String> {
        val list = LinkedHashSet<String>()
        val custom = customProxyPrefix.trim()
        if (custom.isNotEmpty()) {
            list.add(if (custom.endsWith("/")) custom else "$custom/")
        }
        list.addAll(DEFAULT_CHINA_PROXIES)
        return list.toList()
    }

    private fun isGitHubDownloadableUrl(url: String): Boolean =
        url.startsWith("https://github.com/", ignoreCase = true) ||
            url.startsWith("https://raw.githubusercontent.com/", ignoreCase = true)

    private fun stripKnownProxyPrefix(url: String): String {
        val idx = url.indexOf("https://github.com/", startIndex = 1, ignoreCase = true)
        if (idx > 0) return url.substring(idx)
        val rawIdx = url.indexOf("https://raw.githubusercontent.com/", startIndex = 1, ignoreCase = true)
        if (rawIdx > 0) return url.substring(rawIdx)
        return url
    }

    private fun parseNumericParts(version: String): List<Int> {
        val core = cleanVersionLabel(version).substringBefore('-').substringBefore('+')
        return core.split('.').mapNotNull { segment ->
            val digits = segment.takeWhile { it.isDigit() }
            digits.toIntOrNull()
        }
    }
}
