package com.bilispeed.app.web

import org.junit.Assert.assertEquals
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
}
