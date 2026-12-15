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
    val type: UpdateSourceType
)

object UpdateParser {

    private val OWNER_REPO_REGEX = Regex("""^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$""")
    private val GITHUB_URL_REGEX = Regex(
        """^https?://github\.com/([A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+?)(?:\.git)?(?:/.*)?$""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Resolves user-configured update source:
     * - "owner/repo" or "https://github.com/owner/repo" -> GitHub Releases API
     * - Any other http(s) URL -> Custom version.json manifest URL
     */
    fun resolveEndpoint(rawSource: String): ResolvedUpdateEndpoint? {
        val trimmed = rawSource.trim()
        if (trimmed.isEmpty()) return null

        if (OWNER_REPO_REGEX.matches(trimmed)) {
            return ResolvedUpdateEndpoint(
                url = "https://api.github.com/repos/$trimmed/releases/latest",
                type = UpdateSourceType.GITHUB_RELEASES
            )
        }

        val ghMatch = GITHUB_URL_REGEX.find(trimmed)
        if (ghMatch != null && !trimmed.contains("/raw/", ignoreCase = true) && !trimmed.endsWith(".json", ignoreCase = true)) {
            val repo = ghMatch.groupValues[1]
            return ResolvedUpdateEndpoint(
                url = "https://api.github.com/repos/$repo/releases/latest",
                type = UpdateSourceType.GITHUB_RELEASES
            )
        }

        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            val type = if (trimmed.contains("api.github.com/repos/", ignoreCase = true)) {
                UpdateSourceType.GITHUB_RELEASES
            } else {
                UpdateSourceType.CUSTOM_JSON
            }
            return ResolvedUpdateEndpoint(url = trimmed, type = type)
        }

        return null
    }

    fun applyProxyPrefix(downloadUrl: String, proxyPrefix: String): String {
        val prefix = proxyPrefix.trim()
        if (prefix.isEmpty()) return downloadUrl
        if (!downloadUrl.startsWith("https://github.com", ignoreCase = true) &&
            !downloadUrl.startsWith("https://raw.githubusercontent.com", ignoreCase = true)
        ) {
            return downloadUrl
        }
        val normalizedPrefix = if (prefix.endsWith("/")) prefix else "$prefix/"
        return normalizedPrefix + downloadUrl
    }

    fun parseGitHubReleaseJson(jsonText: String, proxyPrefix: String = ""): ReleaseInfo? {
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
            apkUrl = applyProxyPrefix(apkUrl, proxyPrefix),
            releaseNotes = body,
            publishedAt = publishedAt
        )
    }

    fun parseCustomManifestJson(jsonText: String, proxyPrefix: String = ""): ReleaseInfo? {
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
            apkUrl = applyProxyPrefix(apkUrl, proxyPrefix),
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

    private fun parseNumericParts(version: String): List<Int> {
        val core = cleanVersionLabel(version).substringBefore('-').substringBefore('+')
        return core.split('.').mapNotNull { segment ->
            val digits = segment.takeWhile { it.isDigit() }
            digits.toIntOrNull()
        }
    }
}
