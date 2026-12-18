package com.bilispeed.app.util

object BiliUrlParser {
    const val MOBILE_HOME = "https://m.bilibili.com/"
    const val DESKTOP_HOME = "https://www.bilibili.com/"

    private val URL_REGEX = Regex(
        """https?://[^\s"'<>）)】\]，,；;]+""",
        RegexOption.IGNORE_CASE
    )

    private val BILI_HOST_REGEX = Regex(
        """^https?://([a-z0-9-]+\.)?(bilibili\.com|b23\.tv)(/|$|\?)""",
        RegexOption.IGNORE_CASE
    )

    private val BV_REGEX = Regex("""\b(BV[0-9A-Za-z]{10})\b""")
    private val AV_REGEX = Regex("""\b(av\d{4,12})\b""", RegexOption.IGNORE_CASE)
    private val BANGUMI_REGEX = Regex("""\b((?:ep|ss)\d{3,10})\b""", RegexOption.IGNORE_CASE)
    private val BARE_DOMAIN_REGEX = Regex(
        """^(?:www\.[a-z0-9-]+(?:\.[a-z0-9-]+)+|[a-z0-9-]+(?:\.[a-z0-9-]+)*\.(?:com|cn|net|org|tv|io|me|cc|co|app|dev|edu|gov|gg|xyz|top|vip|hk|tw|jp|uk|de|fr|us|ai|info|biz|site|online|store|live|pro|im|so))(?::\d{1,5})?(?:/.*)?$""",
        RegexOption.IGNORE_CASE
    )

    fun homeUrl(desktopMode: Boolean): String =
        if (desktopMode) DESKTOP_HOME else MOBILE_HOME

    /**
     * Strictly extracts a Bilibili URL or ID from arbitrary shared text / clipboard content.
     * Returns null if no Bilibili link or video ID is found.
     */
    fun extractBilibiliUrl(rawText: String?, desktopMode: Boolean = false): String? {
        if (rawText.isNullOrBlank()) return null
        val trimmed = rawText.trim()

        // 1. Look for explicit Bilibili / b23.tv URLs
        val urlMatches = URL_REGEX.findAll(trimmed)
        for (match in urlMatches) {
            val cleaned = cleanTrailingPunctuation(match.value)
            if (BILI_HOST_REGEX.containsMatchIn(cleaned)) {
                return normalizeProtocolAndHost(cleaned, desktopMode)
            }
        }

        // 2. Look for bare BV id (e.g. BV1xx411c7mD)
        val bv = BV_REGEX.find(trimmed)?.groupValues?.get(1)
        if (bv != null) {
            val host = if (desktopMode) "www.bilibili.com" else "m.bilibili.com"
            return "https://$host/video/$bv"
        }

        // 3. Look for bare av id (e.g. av170001)
        val av = AV_REGEX.find(trimmed)?.groupValues?.get(1)?.lowercase()
        if (av != null) {
            val host = if (desktopMode) "www.bilibili.com" else "m.bilibili.com"
            return "https://$host/video/$av"
        }

        // 4. Look for bare ep / ss bangumi id
        val bangumi = BANGUMI_REGEX.find(trimmed)?.groupValues?.get(1)?.lowercase()
        if (bangumi != null) {
            val host = if (desktopMode) "www.bilibili.com" else "m.bilibili.com"
            return "https://$host/bangumi/play/$bangumi"
        }

        return null
    }

    /**
     * Parses manual input from the address/search bar.
     * Supports Bilibili links, BV/av IDs, generic http(s) URLs, or Bilibili search keywords.
     */
    fun parseUserInput(input: String, desktopMode: Boolean): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return homeUrl(desktopMode)

        extractBilibiliUrl(trimmed, desktopMode)?.let { return it }

        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }

        if (!trimmed.contains(' ') && BARE_DOMAIN_REGEX.matches(trimmed)) {
            return "https://$trimmed"
        }

        // Otherwise treat as a Bilibili search keyword
        val encoded = java.net.URLEncoder.encode(trimmed, "UTF-8")
        return if (desktopMode) {
            "https://search.bilibili.com/all?keyword=$encoded"
        } else {
            "https://m.bilibili.com/search?keyword=$encoded"
        }
    }

    /**
     * Converts between mobile (m.bilibili.com) and desktop (www.bilibili.com) URLs when toggling mode.
     */
    fun convertUrlForMode(url: String, desktopMode: Boolean): String {
        if (url.isBlank()) return homeUrl(desktopMode)
        val httpsUrl = if (url.startsWith("http://", ignoreCase = true)) {
            "https://" + url.substring(7)
        } else {
            url
        }

        return when {
            desktopMode && httpsUrl.startsWith("https://m.bilibili.com", ignoreCase = true) -> {
                httpsUrl.replaceFirst("https://m.bilibili.com", "https://www.bilibili.com", ignoreCase = true)
            }
            !desktopMode && httpsUrl.startsWith("https://www.bilibili.com", ignoreCase = true) -> {
                httpsUrl.replaceFirst("https://www.bilibili.com", "https://m.bilibili.com", ignoreCase = true)
            }
            else -> httpsUrl
        }
    }

    fun isExternalAppScheme(url: String): Boolean {
        val lower = url.lowercase()
        return !(lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("about:") ||
            lower.startsWith("blob:") ||
            lower.startsWith("data:") ||
            lower.startsWith("javascript:"))
    }

    private fun normalizeProtocolAndHost(url: String, desktopMode: Boolean): String {
        val httpsUrl = if (url.startsWith("http://", ignoreCase = true)) {
            "https://" + url.substring(7)
        } else {
            url
        }
        // Keep b23.tv short links untouched so WebView follows redirects natively
        if (httpsUrl.contains("://b23.tv", ignoreCase = true)) {
            return httpsUrl
        }
        return convertUrlForMode(httpsUrl, desktopMode)
    }

    private fun cleanTrailingPunctuation(url: String): String {
        var result = url
        while (result.isNotEmpty() && result.last() in charArrayOf('.', ',', ';', '!', '?', ')', ']', '}', '。', '，', '！', '？', '】', '）')) {
            result = result.dropLast(1)
        }
        return result
    }
}
