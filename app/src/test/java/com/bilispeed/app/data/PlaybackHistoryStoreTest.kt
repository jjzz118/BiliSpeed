package com.bilispeed.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackHistoryStoreTest {

    @Test
    fun extractVideoKey_handlesBvMultiPartAvAndBangumi() {
        assertEquals(
            "BV1xx411c7mD_p1",
            PlaybackHistoryStore.extractVideoKey("https://www.bilibili.com/video/BV1xx411c7mD/")
        )
        assertEquals(
            "BV1xx411c7mD_p12",
            PlaybackHistoryStore.extractVideoKey("https://www.bilibili.com/video/BV1xx411c7mD/?p=12&vd_source=abc")
        )
        assertEquals(
            "av170001_p3",
            PlaybackHistoryStore.extractVideoKey("https://m.bilibili.com/video/AV170001?p=3")
        )
        assertEquals(
            "ep456789",
            PlaybackHistoryStore.extractVideoKey("https://www.bilibili.com/bangumi/play/ep456789")
        )
        assertNull(PlaybackHistoryStore.extractVideoKey("https://www.bilibili.com/"))
        assertNull(PlaybackHistoryStore.extractVideoKey(null))
    }

    @Test
    fun serializeAndParseRecords_roundTripsAndCapsAtMaxEntries() {
        val sample = (1..60).map { i ->
            PlaybackRecord(
                videoKey = "BV1test0000$i",
                positionSec = i * 10.0,
                durationSec = 1000.0,
                updatedAtMs = 1000L + i
            )
        }
        val json = PlaybackHistoryStore.serializeRecords(sample)
        val parsed = PlaybackHistoryStore.parseRecordsJson(json)
        assertEquals(PlaybackHistoryStore.MAX_ENTRIES, parsed.size)
        assertNull(parsed["BV1test00001"])
        assertEquals(600.0, parsed["BV1test000060"]!!.positionSec, 0.01)
    }
}
