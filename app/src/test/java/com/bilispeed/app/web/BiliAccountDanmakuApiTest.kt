package com.bilispeed.app.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BiliAccountDanmakuApiTest {

    @Test
    fun extractCookieValue_parsesSessdataAndBiliJct() {
        val cookie = "buvid3=abc; SESSDATA=secret_val%2C123; bili_jct=csrf_token_999; DedeUserID=42"
        assertEquals("secret_val%2C123", BiliAccountDanmakuApi.extractCookieValue(cookie, "SESSDATA"))
        assertEquals("csrf_token_999", BiliAccountDanmakuApi.extractCookieValue(cookie, "bili_jct"))
        assertNull(BiliAccountDanmakuApi.extractCookieValue(cookie, "missing"))
    }

    @Test
    fun toCloudAddSpec_distinguishesPlainTextAndRegex() {
        assertEquals(0 to "剧透", BiliAccountDanmakuApi.toCloudAddSpec("  剧透  "))
        assertEquals(1 to "第\\d+集", BiliAccountDanmakuApi.toCloudAddSpec("/第\\d+集/"))
        assertEquals(1 to "spoiler+", BiliAccountDanmakuApi.toCloudAddSpec("/spoiler+/i"))
        assertNull(BiliAccountDanmakuApi.toCloudAddSpec("   "))
    }

    @Test
    fun parseListResponse_extractsTextRegexAndUserRules() {
        val json = """
            {
              "code": 0,
              "message": "0",
              "data": {
                "rule": [
                  {"id": 1001, "mid": 99, "type": 0, "filter": "剧透\"慎入\"", "ctime": 1732273559},
                  {"id": 1002, "mid": 99, "type": 1, "filter": "^前方高能.*", "ctime": 1732273600},
                  {"id": 1003, "mid": 99, "type": 2, "filter": "a1b2c3d4", "ctime": 1732273601}
                ]
              }
            }
        """.trimIndent()

        val result = BiliAccountDanmakuApi.parseListResponse(json)
        assertTrue(result is CloudDanmakuResult.Success)
        val rules = (result as CloudDanmakuResult.Success).value
        assertEquals(3, rules.size)

        assertEquals(1001L, rules[0].id)
        assertEquals(0, rules[0].type)
        assertEquals("剧透\"慎入\"", rules[0].filter)
        assertEquals("剧透\"慎入\"", rules[0].displayText)

        assertEquals(1002L, rules[1].id)
        assertTrue(rules[1].isRegex)
        assertEquals("/^前方高能.*/", rules[1].displayText)

        assertEquals(1003L, rules[2].id)
        assertTrue(rules[2].isUserRule)
    }

    @Test
    fun parseListResponse_detectsNotLoggedIn() {
        val json = """{"code":-101,"message":"账号未登录"}"""
        val result = BiliAccountDanmakuApi.parseListResponse(json)
        assertTrue(result is CloudDanmakuResult.Error)
        assertTrue((result as CloudDanmakuResult.Error).notLoggedIn)
    }

    @Test
    fun parseSimpleWriteResponse_handlesSuccessAndCsrfError() {
        val ok = BiliAccountDanmakuApi.parseSimpleWriteResponse("""{"code":0,"message":"0"}""", "err")
        assertTrue(ok is CloudDanmakuResult.Success)

        val bad = BiliAccountDanmakuApi.parseSimpleWriteResponse("""{"code":-111,"message":"csrf 校验失败"}""", "err")
        assertTrue(bad is CloudDanmakuResult.Error)
    }
}
