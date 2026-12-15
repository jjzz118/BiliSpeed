package com.bilispeed.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateParserTest {

    @Test
    fun resolveEndpoint_supportsOwnerRepoAndGitHubUrlAndCustomJson() {
        val fromShort = UpdateParser.resolveEndpoint("alice/BiliSpeed")
        assertEquals(
            "https://api.github.com/repos/alice/BiliSpeed/releases/latest",
            fromShort?.url
        )
        assertEquals(UpdateSourceType.GITHUB_RELEASES, fromShort?.type)

        val fromGhUrl = UpdateParser.resolveEndpoint("https://github.com/alice/BiliSpeed/releases")
        assertEquals(
            "https://api.github.com/repos/alice/BiliSpeed/releases/latest",
            fromGhUrl?.url
        )
        assertEquals(UpdateSourceType.GITHUB_RELEASES, fromGhUrl?.type)

        val fromCustom = UpdateParser.resolveEndpoint("https://cdn.example.com/bilispeed/version.json")
        assertEquals("https://cdn.example.com/bilispeed/version.json", fromCustom?.url)
        assertEquals(UpdateSourceType.CUSTOM_JSON, fromCustom?.type)

        assertNull(UpdateParser.resolveEndpoint("not a valid source"))
    }

    @Test
    fun applyProxyPrefix_prefixesOnlyGitHubUrls() {
        val gh = "https://github.com/alice/BiliSpeed/releases/download/v1.2.0/app-release.apk"
        assertEquals(
            "https://gh-proxy.com/$gh",
            UpdateParser.applyProxyPrefix(gh, "https://gh-proxy.com")
        )
        assertEquals(
            gh,
            UpdateParser.applyProxyPrefix(gh, "")
        )
        val nonGh = "https://my-server.com/app-release.apk"
        assertEquals(
            nonGh,
            UpdateParser.applyProxyPrefix(nonGh, "https://gh-proxy.com/")
        )
    }

    @Test
    fun isNewerVersion_comparesVersionCodeAndSemVerCorrectly() {
        assertTrue(UpdateParser.isNewerVersion("1.2.0", null, "1.1.0", 2))
        assertTrue(UpdateParser.isNewerVersion("v1.10.0", null, "1.2.0", 2))
        assertFalse(UpdateParser.isNewerVersion("v1.1.0", null, "1.1.0", 2))
        assertFalse(UpdateParser.isNewerVersion("1.0.9", null, "1.1.0", 2))

        // versionCode takes precedence when present
        assertTrue(UpdateParser.isNewerVersion("1.1.0", 3, "1.1.0", 2))
        assertFalse(UpdateParser.isNewerVersion("2.0.0", 2, "1.1.0", 2))
    }
}
