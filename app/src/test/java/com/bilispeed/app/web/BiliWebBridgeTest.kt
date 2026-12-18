package com.bilispeed.app.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test

class BiliWebBridgeTest {

    @Test
    fun parseChapters_sortsDeduplicatesAndFindsActiveChapter() {
        val raw = "120::性能实测||0::开场介绍||300::总结建议||120.2::重复时间"
        val chapters = BiliWebBridge.parseChapters(raw)

        assertEquals(3, chapters.size)
        assertEquals("开场介绍", chapters[0].title)
        assertEquals(0.0, chapters[0].startSec, 0.01)
        assertEquals("性能实测", chapters[1].title)
        assertEquals(120.0, chapters[1].startSec, 0.01)
        assertEquals("总结建议", chapters[2].title)
        assertEquals(300.0, chapters[2].startSec, 0.01)

        val state = MediaPlaybackState(chapters = chapters)
        assertEquals(0, state.activeChapterIndexAt(15.0))
        assertEquals(1, state.activeChapterIndexAt(120.0))
        assertEquals(1, state.activeChapterIndexAt(299.0))
        assertEquals(2, state.activeChapterIndexAt(305.0))
        assertEquals(-1, MediaPlaybackState().activeChapterIndexAt(10.0))
    }

    @Test
    fun onMediaState_memoizesUnchangedLists() {
        val received = mutableListOf<MediaPlaybackState>()
        val bridge = BiliWebBridge { received.add(it) }

        val qualities = "0::1080P 高清::1||1::720P::0"
        val subtitles = "0::中文::1"
        val episodes = "0::P1 第一集::1||1::P2 第二集::0"
        val chapters = "0::开场||60::正文"

        bridge.onMediaState(
            true, true, false, 2.0f, 1, 10.0, 120.0, 30.0, 1920, 1080, "Title",
            true, "1080P", qualities, true, true, "中文", subtitles, true, episodes, chapters
        )
        bridge.onMediaState(
            true, true, false, 2.0f, 1, 10.4, 120.0, 31.0, 1920, 1080, "Title",
            true, "1080P", qualities, true, true, "中文", subtitles, true, episodes, chapters
        )
        bridge.onMediaState(
            true, true, false, 2.0f, 1, 10.8, 120.0, 32.0, 1920, 1080, "Title",
            true, "720P", "0::1080P 高清::0||1::720P::1", true, true, "中文", subtitles, true, episodes, chapters
        )

        assertEquals(3, received.size)
        assertSame(received[0].qualities, received[1].qualities)
        assertSame(received[0].subtitles, received[1].subtitles)
        assertSame(received[0].episodes, received[1].episodes)
        assertSame(received[0].chapters, received[1].chapters)
        assertNotSame(received[1].qualities, received[2].qualities)
        assertSame(received[1].episodes, received[2].episodes)
    }
}
