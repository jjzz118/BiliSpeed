package com.bilispeed.app.web

import com.bilispeed.app.data.SpeedPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DanmakuKeywordFilterTest {

    @Test
    fun parseAndSanitizeDanmakuKeywords_deduplicatesCaseInsensitivelyAndSplitsDelimiters() {
        val parsed = SpeedPrefs.parseDanmakuKeywordsInput(" 剧透 , 前方高能，Spoiler;spoiler；/第\\d+集/ \n  ")
        assertEquals(
            listOf("剧透", "前方高能", "Spoiler", "/第\\d+集/"),
            parsed
        )
    }

    @Test
    fun sanitizeDanmakuKeywords_capsCountAndLength() {
        val longKw = "a".repeat(60)
        val many = (1..120).map { "kw$it" }
        val sanitizedLong = SpeedPrefs.sanitizeDanmakuKeywords(listOf(longKw))
        assertEquals(SpeedPrefs.MAX_DANMAKU_KEYWORD_LEN, sanitizedLong.first().length)

        val sanitizedMany = SpeedPrefs.sanitizeDanmakuKeywords(many)
        assertEquals(SpeedPrefs.MAX_DANMAKU_KEYWORDS, sanitizedMany.size)
    }

    @Test
    fun encodeJsStringArray_escapesQuotesBackslashesAndHtmlTagOpeners() {
        val encoded = SpeedScriptInjector.encodeJsStringArray(
            listOf("剧透", "a\"b\\c", "</script>", "/^\\d+$/")
        )
        assertEquals(
            """["剧透","a\"b\\c","\u003c/script>","/^\\d+$/"]""",
            encoded
        )
        assertEquals("[]", SpeedScriptInjector.encodeJsStringArray(emptyList()))
    }

    @Test
    fun buildUpdateConfigScript_includesKeywordSpeedAndAvoidSubtitleConfig() {
        val script = SpeedScriptInjector.buildUpdateConfigScript(
            speed = 2.0f,
            boostSpeed = 4.0f,
            longPressBoostEnabled = true,
            lockSpeed = true,
            preservePitch = true,
            blockAppPrompts = true,
            display = PlayerDisplayConfig(
                danmakuSpeedScale = 1.4f,
                danmakuAvoidSubtitle = true,
                danmakuBlockKeywordsEnabled = true,
                danmakuBlockKeywords = listOf("剧透", "/^刷屏$/")
            )
        )
        assertTrue(script.contains("dmSpeedScale = 1.40;"))
        assertTrue(script.contains("dmAvoidSubtitle = true;"))
        assertTrue(script.contains("dmBlockKeywordsEnabled = true;"))
        assertTrue(script.contains("""dmBlockKeywords = ["剧透","/^刷屏$/"];"""))

        val pauseScript = SpeedScriptInjector.buildPauseAllMediaScript()
        assertTrue(pauseScript.contains(".pause()"))
        assertTrue(pauseScript.contains("bwp-video"))

        val bgPlayScript = SpeedScriptInjector.buildKeepBackgroundPlaybackScript()
        assertTrue(bgPlayScript.contains(".play()"))
    }
}
