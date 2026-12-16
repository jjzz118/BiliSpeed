package com.bilispeed.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateParserTest {

    @Test
    fun resolveEndpoint_supportsOwnerRepoAndGitHubUrlAndCustomJson() {
        val fromShort = UpdateParser.resolveEndpoint("jjzz118/BiliSpeed")
        assertEquals(
            "https://api.github.com/repos/jjzz118/BiliSpeed/releases/latest",
            fromShort?.url
        )
        assertEquals(UpdateSourceType.GITHUB_RELEASES, fromShort?.type)
        assertEquals("jjzz118/BiliSpeed", fromShort?.githubRepo)

        val fromGhUrl = UpdateParser.resolveEndpoint("https://github.com/jjzz118/BiliSpeed/releases")
        assertEquals(
            "https://api.github.com/repos/jjzz118/BiliSpeed/releases/latest",
            fromGhUrl?.url
        )
        assertEquals(UpdateSourceType.GITHUB_RELEASES, fromGhUrl?.type)

        val fromCustom = UpdateParser.resolveEndpoint("https://cdn.example.com/bilispeed/version.json")
        assertEquals("https://cdn.example.com/bilispeed/version.json", fromCustom?.url)
        assertEquals(UpdateSourceType.CUSTOM_JSON, fromCustom?.type)

        assertNull(UpdateParser.resolveEndpoint("not a valid source"))
    }

    @Test
    fun buildCheckCandidates_prioritizesChinaMirrorsThenDirectThenApi() {
        val endpoint = UpdateParser.resolveEndpoint("jjzz118/BiliSpeed")!!
        val candidates = UpdateParser.buildCheckCandidates(endpoint)

        assertEquals(
            "https://hk.gh-proxy.org/https://github.com/jjzz118/BiliSpeed/releases/latest/download/version.json",
            candidates[0].first
        )
        assertEquals(UpdateSourceType.CUSTOM_JSON, candidates[0].second)
        assertTrue(candidates.any { it.first.startsWith("https://cdn.gh-proxy.org/") })
        assertTrue(candidates.any { it.first.startsWith("https://gh-proxy.org/") })
        assertEquals(
            "https://api.github.com/repos/jjzz118/BiliSpeed/releases/latest",
            candidates.last().first
        )
        assertEquals(UpdateSourceType.GITHUB_RELEASES, candidates.last().second)
    }

    @Test
    fun buildDownloadCandidates_includesCustomAndChinaProxiesAndDirect() {
        val raw = "https://github.com/jjzz118/BiliSpeed/releases/download/v1.1.1/BiliSpeed-v1.1.1-release.apk"
        val candidates = UpdateParser.buildDownloadCandidates(raw, "https://my-proxy.example.com")

        assertEquals("https://my-proxy.example.com/$raw", candidates[0])
        assertEquals("https://hk.gh-proxy.org/$raw", candidates[1])
        assertEquals("https://cdn.gh-proxy.org/$raw", candidates[2])
        assertEquals("https://gh-proxy.org/$raw", candidates[3])
        assertEquals(raw, candidates.last())
    }

    @Test
    fun applyProxyPrefix_prefixesOnlyGitHubUrls() {
        val gh = "https://github.com/jjzz118/BiliSpeed/releases/download/v1.2.0/app-release.apk"
        assertEquals(
            "https://gh-proxy.com/$gh",
            UpdateParser.applyProxyPrefix(gh, "https://gh-proxy.com")
        )
        assertEquals(gh, UpdateParser.applyProxyPrefix(gh, ""))

        val nonGh = "https://my-server.com/app-release.apk"
        assertEquals(nonGh, UpdateParser.applyProxyPrefix(nonGh, "https://gh-proxy.com/"))
    }

    @Test
    fun isNewerVersion_comparesVersionCodeAndSemVerCorrectly() {
        assertTrue(UpdateParser.isNewerVersion("1.2.0", null, "1.1.0", 2))
        assertTrue(UpdateParser.isNewerVersion("v1.10.0", null, "1.2.0", 2))
        assertFalse(UpdateParser.isNewerVersion("v1.1.0", null, "1.1.0", 2))
        assertFalse(UpdateParser.isNewerVersion("1.0.9", null, "1.1.0", 2))

        // versionCode takes precedence when present
        assertTrue(UpdateParser.isNewerVersion("1.1.1", 3, "1.1.0", 2))
        assertFalse(UpdateParser.isNewerVersion("2.0.0", 2, "1.1.0", 2))
    }
}
