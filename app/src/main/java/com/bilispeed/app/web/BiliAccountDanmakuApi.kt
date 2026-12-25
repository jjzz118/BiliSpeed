package com.bilispeed.app.web

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

@Immutable
data class CloudDanmakuRule(
    val id: Long,
    val type: Int,
    val filter: String
) {
    val isRegex: Boolean get() = type == 1
    val isUserRule: Boolean get() = type == 2
    val isKeywordOrRegex: Boolean get() = type == 0 || type == 1

    /**
     * Formatted pattern compatible with both display chips and local JS real-time filter.
     */
    val displayText: String
        get() = when (type) {
            1 -> if (filter.startsWith("/") && filter.endsWith("/") && filter.length >= 2) filter else "/$filter/"
            else -> filter
        }
}

sealed class CloudDanmakuResult<out T> {
    data class Success<T>(val value: T) : CloudDanmakuResult<T>()
    data class Error(val message: String, val notLoggedIn: Boolean = false) : CloudDanmakuResult<Nothing>()
}

/**
 * Interfaces with Bilibili's official web account danmaku filter endpoints using the user's
 * existing WebView session cookies (never stores or transmits credentials elsewhere).
 */
object BiliAccountDanmakuApi {
    private const val LIST_URL = "https://api.bilibili.com/x/dm/filter/user"
    private const val ADD_URL = "https://api.bilibili.com/x/dm/filter/user/add"
    private const val DEL_URL = "https://api.bilibili.com/x/dm/filter/user/del"
    private const val TIMEOUT_MS = 8_000

    suspend fun fetchRules(cookieHeader: String): CloudDanmakuResult<List<CloudDanmakuRule>> =
        withContext(Dispatchers.IO) {
            if (extractCookieValue(cookieHeader, "SESSDATA").isNullOrBlank()) {
                return@withContext CloudDanmakuResult.Error("请先登录 B 站账号", notLoggedIn = true)
            }
            try {
                val body = requestText(
                    urlString = LIST_URL,
                    method = "GET",
                    cookieHeader = cookieHeader,
                    formBody = null
                )
                parseListResponse(body)
            } catch (e: Exception) {
                CloudDanmakuResult.Error(e.message ?: "获取账号屏蔽词失败")
            }
        }

    suspend fun addRule(
        cookieHeader: String,
        rawInput: String
    ): CloudDanmakuResult<Unit> = withContext(Dispatchers.IO) {
        val csrf = extractCookieValue(cookieHeader, "bili_jct")
        if (extractCookieValue(cookieHeader, "SESSDATA").isNullOrBlank() || csrf.isNullOrBlank()) {
            return@withContext CloudDanmakuResult.Error("登录态不完整，请重新登录 B 站账号", notLoggedIn = true)
        }
        val (type, filterValue) = toCloudAddSpec(rawInput)
            ?: return@withContext CloudDanmakuResult.Error("请输入有效的屏蔽词")

        try {
            val form = "type=$type&filter=${urlEncode(filterValue)}&csrf=${urlEncode(csrf)}"
            val body = requestText(
                urlString = ADD_URL,
                method = "POST",
                cookieHeader = cookieHeader,
                formBody = form
            )
            parseSimpleWriteResponse(body, "添加账号屏蔽词失败")
        } catch (e: Exception) {
            CloudDanmakuResult.Error(e.message ?: "添加账号屏蔽词失败")
        }
    }

    suspend fun deleteRule(
        cookieHeader: String,
        ruleId: Long
    ): CloudDanmakuResult<Unit> = withContext(Dispatchers.IO) {
        val csrf = extractCookieValue(cookieHeader, "bili_jct")
        if (extractCookieValue(cookieHeader, "SESSDATA").isNullOrBlank() || csrf.isNullOrBlank()) {
            return@withContext CloudDanmakuResult.Error("登录态不完整，请重新登录 B 站账号", notLoggedIn = true)
        }
        try {
            val formIds = "ids=$ruleId&csrf=${urlEncode(csrf)}"
            val body1 = requestText(
                urlString = DEL_URL,
                method = "POST",
                cookieHeader = cookieHeader,
                formBody = formIds
            )
            val code1 = extractJsonInt(body1, "code")
            if (code1 == 0) return@withContext CloudDanmakuResult.Success(Unit)

            // Fallback to singular `id` param if endpoint rejects `ids` with -400
            if (code1 == -400) {
                val formId = "id=$ruleId&csrf=${urlEncode(csrf)}"
                val body2 = requestText(
                    urlString = DEL_URL,
                    method = "POST",
                    cookieHeader = cookieHeader,
                    formBody = formId
                )
                return@withContext parseSimpleWriteResponse(body2, "删除账号屏蔽词失败")
            }

            parseSimpleWriteResponse(body1, "删除账号屏蔽词失败")
        } catch (e: Exception) {
            CloudDanmakuResult.Error(e.message ?: "删除账号屏蔽词失败")
        }
    }

    internal fun extractCookieValue(cookieHeader: String?, name: String): String? {
        if (cookieHeader.isNullOrBlank()) return null
        val prefix = "$name="
        for (segment in cookieHeader.split(';')) {
            val trimmed = segment.trim()
            if (trimmed.startsWith(prefix)) {
                return trimmed.substring(prefix.length).trim().takeIf { it.isNotEmpty() }
            }
        }
        return null
    }

    /**
     * Converts user input into Bilibili cloud filter `(type, filter)`:
     * - `/pattern/` or `/pattern/i` -> `type = 1` (regex), inner pattern
     * - plain text -> `type = 0` (keyword)
     */
    internal fun toCloudAddSpec(rawInput: String): Pair<Int, String>? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.length >= 3 && trimmed.startsWith("/")) {
            val inner = when {
                trimmed.endsWith("/i") && trimmed.length >= 4 -> trimmed.substring(1, trimmed.length - 2)
                trimmed.endsWith("/") -> trimmed.substring(1, trimmed.length - 1)
                else -> null
            }
            if (!inner.isNullOrBlank()) {
                return 1 to inner
            }
        }
        return 0 to trimmed
    }

    internal fun parseListResponse(jsonText: String): CloudDanmakuResult<List<CloudDanmakuRule>> {
        val code = extractJsonInt(jsonText, "code")
            ?: return CloudDanmakuResult.Error("账号屏蔽词接口返回格式异常")
        if (code == -101) {
            return CloudDanmakuResult.Error("登录状态已过期，请重新登录 B 站", notLoggedIn = true)
        }
        if (code != 0) {
            val msg = extractJsonString(jsonText, "message").orEmpty().ifBlank { "错误码 $code" }
            return CloudDanmakuResult.Error("获取账号屏蔽词失败：$msg")
        }

        val rules = parseRuleArray(jsonText)
        return CloudDanmakuResult.Success(rules)
    }

    internal fun parseSimpleWriteResponse(jsonText: String, fallbackMsg: String): CloudDanmakuResult<Unit> {
        val code = extractJsonInt(jsonText, "code")
            ?: return CloudDanmakuResult.Error(fallbackMsg)
        if (code == 0) return CloudDanmakuResult.Success(Unit)
        if (code == -101 || code == -111) {
            return CloudDanmakuResult.Error("登录状态或校验已过期，请刷新或重新登录", notLoggedIn = code == -101)
        }
        val msg = extractJsonString(jsonText, "message").orEmpty().ifBlank { "错误码 $code" }
        return CloudDanmakuResult.Error(msg)
    }

    /**
     * Pure-Kotlin parser for `"rule":[{...},{...}]` so unit tests run cleanly on JVM
     * without Android `org.json` stub limitations.
     */
    internal fun parseRuleArray(jsonText: String): List<CloudDanmakuRule> {
        val ruleKeyIdx = jsonText.indexOf("\"rule\"")
        if (ruleKeyIdx < 0) return emptyList()
        val arrStart = jsonText.indexOf('[', startIndex = ruleKeyIdx)
        if (arrStart < 0) return emptyList()

        val objects = splitTopLevelObjectsInArray(jsonText, arrStart)
        val out = ArrayList<CloudDanmakuRule>(objects.size)
        for (obj in objects) {
            val id = extractJsonLong(obj, "id") ?: continue
            val type = extractJsonInt(obj, "type") ?: 0
            val filter = extractJsonString(obj, "filter").orEmpty().trim()
            if (filter.isEmpty()) continue
            out.add(CloudDanmakuRule(id = id, type = type, filter = filter))
        }
        return out
    }

    private fun splitTopLevelObjectsInArray(text: String, arrStart: Int): List<String> {
        val result = ArrayList<String>()
        var inString = false
        var escaped = false
        var depth = 0
        var objStart = -1

        var i = arrStart + 1
        while (i < text.length) {
            val c = text[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (c == '\\') {
                    escaped = true
                } else if (c == '"') {
                    inString = false
                }
            } else {
                when (c) {
                    '"' -> inString = true
                    '{' -> {
                        if (depth == 0) objStart = i
                        depth++
                    }
                    '}' -> {
                        depth--
                        if (depth == 0 && objStart >= 0) {
                            result.add(text.substring(objStart, i + 1))
                            objStart = -1
                        }
                    }
                    ']' -> if (depth == 0) break
                }
            }
            i++
        }
        return result
    }

    private fun extractJsonInt(obj: String, key: String): Int? =
        extractJsonLong(obj, key)?.toInt()

    private fun extractJsonLong(obj: String, key: String): Long? {
        val match = Regex(""""$key"\s*:\s*(-?\d+)""").find(obj) ?: return null
        return match.groupValues[1].toLongOrNull()
    }

    private fun extractJsonString(obj: String, key: String): String? {
        val marker = "\"$key\""
        var idx = obj.indexOf(marker)
        while (idx >= 0) {
            var p = idx + marker.length
            while (p < obj.length && obj[p].isWhitespace()) p++
            if (p < obj.length && obj[p] == ':') {
                p++
                while (p < obj.length && obj[p].isWhitespace()) p++
                if (p < obj.length && obj[p] == '"') {
                    return readJsonStringLiteral(obj, p)
                }
                return null
            }
            idx = obj.indexOf(marker, startIndex = idx + marker.length)
        }
        return null
    }

    private fun readJsonStringLiteral(text: String, quoteStart: Int): String {
        val sb = StringBuilder()
        var i = quoteStart + 1
        while (i < text.length) {
            val c = text[i]
            if (c == '\\' && i + 1 < text.length) {
                when (val next = text[i + 1]) {
                    '"' -> { sb.append('"'); i += 2 }
                    '\\' -> { sb.append('\\'); i += 2 }
                    '/' -> { sb.append('/'); i += 2 }
                    'b' -> { sb.append('\b'); i += 2 }
                    'f' -> { sb.append('\u000C'); i += 2 }
                    'n' -> { sb.append('\n'); i += 2 }
                    'r' -> { sb.append('\r'); i += 2 }
                    't' -> { sb.append('\t'); i += 2 }
                    'u' -> {
                        if (i + 5 < text.length) {
                            val hex = text.substring(i + 2, i + 6)
                            val cp = hex.toIntOrNull(16)
                            if (cp != null) sb.append(cp.toChar())
                            i += 6
                        } else {
                            i += 2
                        }
                    }
                    else -> { sb.append(next); i += 2 }
                }
            } else if (c == '"') {
                break
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    private fun requestText(
        urlString: String,
        method: String,
        cookieHeader: String,
        formBody: String?
    ): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", SpeedScriptInjector.DESKTOP_USER_AGENT)
            setRequestProperty("Referer", "https://www.bilibili.com/")
            setRequestProperty("Origin", "https://www.bilibili.com")
            setRequestProperty("Cookie", cookieHeader)
            setRequestProperty("Accept", "application/json, text/plain, */*")
            if (formBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            }
        }
        try {
            if (formBody != null) {
                conn.outputStream.use { out ->
                    out.write(formBody.toByteArray(Charsets.UTF_8))
                    out.flush()
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val text = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (code !in 200..299 && text.isBlank()) {
                throw IOException("HTTP $code")
            }
            return text
        } finally {
            conn.disconnect()
        }
    }

    private fun urlEncode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
