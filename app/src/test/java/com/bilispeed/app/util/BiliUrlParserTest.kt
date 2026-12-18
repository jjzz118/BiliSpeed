package com.bilispeed.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BiliUrlParserTest {

    @Test
    fun extractBilibiliUrl_parsesShareTextWithB23ShortLink() {
        val share = "【耗时3个月做完的教程！】 https://b23.tv/AbCd123"
        assertEquals(
            "https://b23.tv/AbCd123",
            BiliUrlParser.extractBilibiliUrl(share, desktopMode = false)
        )
    }

    @Test
    fun extractBilibiliUrl_parsesDesktopUrlAndAdaptsToMobileMode() {
        val share = "看这个视频 https://www.bilibili.com/video/BV1xx411c7mD?p=2&t=35！"
        assertEquals(
            "https://m.bilibili.com/video/BV1xx411c7mD?p=2&t=35",
            BiliUrlParser.extractBilibiliUrl(share, desktopMode = false)
        )
        assertEquals(
            "https://www.bilibili.com/video/BV1xx411c7mD?p=2&t=35",
            BiliUrlParser.extractBilibiliUrl(share, desktopMode = true)
        )
    }

    @Test
    fun extractBilibiliUrl_parsesBareBvAndAvIds() {
        assertEquals(
            "https://m.bilibili.com/video/BV1xx411c7mD",
            BiliUrlParser.extractBilibiliUrl("推荐视频 BV1xx411c7mD 快看", desktopMode = false)
        )
        assertEquals(
            "https://www.bilibili.com/video/av170001",
            BiliUrlParser.extractBilibiliUrl("av170001", desktopMode = true)
        )
    }

    @Test
    fun extractBilibiliUrl_ignoresUnrelatedText() {
        assertNull(BiliUrlParser.extractBilibiliUrl("今天吃什么好呢"))
        assertNull(BiliUrlParser.extractBilibiliUrl("https://example.com/hello"))
    }

    @Test
    fun parseUserInput_fallsBackToBilibiliSearch() {
        val mobileSearch = BiliUrlParser.parseUserInput("高等数学", desktopMode = false)
        assertTrue(mobileSearch.startsWith("https://m.bilibili.com/search?keyword="))

        val desktopSearch = BiliUrlParser.parseUserInput("高等数学", desktopMode = true)
        assertTrue(desktopSearch.startsWith("https://search.bilibili.com/all?keyword="))

        // Keywords containing dots (anime titles, decimals, version strings) must search instead of opening bogus URLs
        assertTrue(BiliUrlParser.parseUserInput("Dr.Stone", desktopMode = true).startsWith("https://search.bilibili.com/all?keyword="))
        assertTrue(BiliUrlParser.parseUserInput("3.14", desktopMode = true).startsWith("https://search.bilibili.com/all?keyword="))
        assertTrue(BiliUrlParser.parseUserInput("v2.6.1", desktopMode = true).startsWith("https://search.bilibili.com/all?keyword="))

        // Real bare domains still open as https URLs
        assertEquals("https://example.com/hello", BiliUrlParser.parseUserInput("example.com/hello", desktopMode = true))
        assertEquals("https://www.foo.bar", BiliUrlParser.parseUserInput("www.foo.bar", desktopMode = true))
    }

    @Test
    fun isExternalAppScheme_blocksBilibiliAndIntentSchemes() {
        assertTrue(BiliUrlParser.isExternalAppScheme("bilibili://video/170001"))
        assertTrue(BiliUrlParser.isExternalAppScheme("intent://scan/#Intent;end"))
        assertFalse(BiliUrlParser.isExternalAppScheme("https://m.bilibili.com/video/BV1xx411c7mD"))
        assertFalse(BiliUrlParser.isExternalAppScheme("http://b23.tv/abc"))
    }
}
