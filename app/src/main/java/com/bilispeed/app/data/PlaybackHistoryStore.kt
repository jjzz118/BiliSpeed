package com.bilispeed.app.data

import android.content.Context
import android.content.SharedPreferences
import java.util.Locale

data class PlaybackRecord(
    val videoKey: String,
    val positionSec: Double,
    val durationSec: Double,
    val updatedAtMs: Long
)

/**
 * Persists local playback progress for up to [MAX_ENTRIES] recently watched Bilibili videos
 * (keyed by BV/av/ep + part number) so users can resume seamlessly across app restarts even
 * without logging in.
 */
class PlaybackHistoryStore(context: Context) {
    private val appContext = context.applicationContext
    private var prefs: SharedPreferences? = null
    private var loaded = false
    private val cache = LinkedHashMap<String, PlaybackRecord>()

    /**
     * Preloads SharedPreferences off the main thread during cold start so onCreate() never blocks on disk I/O.
     */
    @Synchronized
    fun preload() {
        ensureLoaded()
    }

    @Synchronized
    fun getRecord(videoKey: String): PlaybackRecord? {
        if (videoKey.isBlank()) return null
        ensureLoaded()
        return cache[videoKey]
    }

    @Synchronized
    fun saveProgress(videoKey: String, positionSec: Double, durationSec: Double) {
        if (videoKey.isBlank() || durationSec < MIN_DURATION_SEC) return
        ensureLoaded()
        if (positionSec >= durationSec - END_CLEAR_MARGIN_SEC) {
            if (cache.remove(videoKey) != null) persist()
            return
        }
        if (positionSec < MIN_SAVE_POSITION_SEC) return

        cache.remove(videoKey)
        cache[videoKey] = PlaybackRecord(
            videoKey = videoKey,
            positionSec = positionSec,
            durationSec = durationSec,
            updatedAtMs = System.currentTimeMillis()
        )
        while (cache.size > MAX_ENTRIES) {
            val oldestKey = cache.keys.firstOrNull() ?: break
            cache.remove(oldestKey)
        }
        persist()
    }

    @Synchronized
    fun clearRecord(videoKey: String) {
        ensureLoaded()
        if (cache.remove(videoKey) != null) {
            persist()
        }
    }

    private fun ensureLoaded() {
        if (loaded) return
        loaded = true
        val sp = appContext.getSharedPreferences("bilispeed_history", Context.MODE_PRIVATE)
        prefs = sp
        val raw = sp.getString(KEY_RECORDS_JSON, null)
        cache.putAll(parseRecordsJson(raw))
    }

    private fun persist() {
        prefs?.edit()?.putString(KEY_RECORDS_JSON, serializeRecords(cache.values.toList()))?.apply()
    }

    companion object {
        const val MAX_ENTRIES = 50
        const val MIN_DURATION_SEC = 45.0
        const val MIN_SAVE_POSITION_SEC = 10.0
        const val END_CLEAR_MARGIN_SEC = 10.0

        private const val KEY_RECORDS_JSON = "records_v1"

        private val BV_REGEX = Regex("""/video/(BV[0-9A-Za-z]+)""", RegexOption.IGNORE_CASE)
        private val AV_REGEX = Regex("""/video/(av\d+)""", RegexOption.IGNORE_CASE)
        private val EP_REGEX = Regex("""/bangumi/play/(ep\d+|ss\d+)""", RegexOption.IGNORE_CASE)
        private val PART_REGEX = Regex("""[?&]p=(\d+)""", RegexOption.IGNORE_CASE)

        fun extractVideoKey(url: String?): String? {
            if (url.isNullOrBlank()) return null
            val part = PART_REGEX.find(url)?.groupValues?.get(1)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
            BV_REGEX.find(url)?.let { return "${it.groupValues[1]}_p$part" }
            AV_REGEX.find(url)?.let { return "${it.groupValues[1].lowercase()}_p$part" }
            EP_REGEX.find(url)?.let { return it.groupValues[1].lowercase() }
            return null
        }

        fun serializeRecords(records: List<PlaybackRecord>): String {
            return records.takeLast(MAX_ENTRIES).joinToString("\n") { r ->
                val cleanKey = r.videoKey.replace("|", "").replace("\n", "")
                String.format(Locale.US, "%s|%.2f|%.2f|%d", cleanKey, r.positionSec, r.durationSec, r.updatedAtMs)
            }
        }

        fun parseRecordsJson(raw: String?): LinkedHashMap<String, PlaybackRecord> {
            val map = LinkedHashMap<String, PlaybackRecord>()
            if (raw.isNullOrBlank()) return map
            raw.lineSequence().forEach { line ->
                val parts = line.split('|')
                if (parts.size < 4) return@forEach
                val key = parts[0].trim()
                val pos = parts[1].toDoubleOrNull() ?: return@forEach
                val dur = parts[2].toDoubleOrNull() ?: return@forEach
                val ts = parts[3].toLongOrNull() ?: 0L
                if (key.isNotEmpty() && pos.isFinite() && pos >= 0.0 && dur.isFinite() && dur > 0.0) {
                    map[key] = PlaybackRecord(key, pos, dur, ts)
                }
            }
            return map
        }
    }
}
