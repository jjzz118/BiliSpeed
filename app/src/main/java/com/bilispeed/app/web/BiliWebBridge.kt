package com.bilispeed.app.web

import android.webkit.JavascriptInterface
import androidx.compose.runtime.Immutable

@Immutable
data class QualityOption(
    val index: Int,
    val label: String,
    val active: Boolean
)

@Immutable
data class SubtitleOption(
    val index: Int,
    val label: String,
    val active: Boolean
)

@Immutable
data class EpisodeOption(
    val index: Int,
    val label: String,
    val active: Boolean
)

@Immutable
data class ChapterOption(
    val index: Int,
    val startSec: Double,
    val title: String
)

@Immutable
data class MediaPlaybackState(
    val hasVideo: Boolean = false,
    val isPlaying: Boolean = false,
    val isEnded: Boolean = false,
    val actualSpeed: Float = 1.0f,
    val mediaCount: Int = 0,
    val currentTime: Double = 0.0,
    val duration: Double = 0.0,
    val bufferedEnd: Double = 0.0,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val videoTitle: String = "",
    val danmakuVisible: Boolean = true,
    val currentQualityLabel: String = "",
    val qualities: List<QualityOption> = emptyList(),
    val hasSubtitles: Boolean = false,
    val subtitleEnabled: Boolean = false,
    val currentSubtitleLabel: String = "",
    val subtitles: List<SubtitleOption> = emptyList(),
    val hasNextEpisode: Boolean = false,
    val episodes: List<EpisodeOption> = emptyList(),
    val chapters: List<ChapterOption> = emptyList()
) {
    val isPortraitVideo: Boolean
        get() = videoWidth > 0 && videoHeight > videoWidth

    fun activeChapterIndexAt(seconds: Double): Int {
        if (chapters.isEmpty()) return -1
        var matched = 0
        for (i in chapters.indices) {
            if (chapters[i].startSec <= seconds + 0.5) {
                matched = i
            } else {
                break
            }
        }
        return matched
    }
}

class BiliWebBridge(
    private val onStateUpdate: (MediaPlaybackState) -> Unit
) {
    // Memoize serialized metadata strings so 350ms playback ticks reuse immutable List instances
    // (cuts per-second GC allocations and lets Compose skip unchanged list subtrees via reference equality).
    private var lastQualitiesRaw: String? = null
    private var lastQualities: List<QualityOption> = emptyList()
    private var lastSubtitlesRaw: String? = null
    private var lastSubtitles: List<SubtitleOption> = emptyList()
    private var lastEpisodesRaw: String? = null
    private var lastEpisodes: List<EpisodeOption> = emptyList()
    private var lastChaptersRaw: String? = null
    private var lastChapters: List<ChapterOption> = emptyList()

    @JavascriptInterface
    fun onMediaState(
        hasVideo: Boolean,
        isPlaying: Boolean,
        isEnded: Boolean,
        actualSpeed: Float,
        mediaCount: Int,
        currentTime: Double,
        duration: Double,
        bufferedEnd: Double,
        videoWidth: Int,
        videoHeight: Int,
        videoTitle: String,
        danmakuVisible: Boolean,
        currentQualityLabel: String,
        qualitiesSerialized: String,
        hasSubtitles: Boolean,
        subtitleEnabled: Boolean,
        currentSubtitleLabel: String,
        subtitlesSerialized: String,
        hasNextEpisode: Boolean,
        episodesSerialized: String,
        chaptersSerialized: String
    ) {
        val qualities: List<QualityOption>
        val subtitles: List<SubtitleOption>
        val episodes: List<EpisodeOption>
        val chapters: List<ChapterOption>
        synchronized(this) {
            if (qualitiesSerialized != lastQualitiesRaw) {
                lastQualitiesRaw = qualitiesSerialized
                lastQualities = parseOptions(qualitiesSerialized) { idx, label, active ->
                    QualityOption(idx, label, active)
                }
            }
            qualities = lastQualities

            if (subtitlesSerialized != lastSubtitlesRaw) {
                lastSubtitlesRaw = subtitlesSerialized
                lastSubtitles = parseOptions(subtitlesSerialized) { idx, label, active ->
                    SubtitleOption(idx, label, active)
                }
            }
            subtitles = lastSubtitles

            if (episodesSerialized != lastEpisodesRaw) {
                lastEpisodesRaw = episodesSerialized
                lastEpisodes = parseOptions(episodesSerialized) { idx, label, active ->
                    EpisodeOption(idx, label, active)
                }
            }
            episodes = lastEpisodes

            if (chaptersSerialized != lastChaptersRaw) {
                lastChaptersRaw = chaptersSerialized
                lastChapters = parseChapters(chaptersSerialized)
            }
            chapters = lastChapters
        }
        onStateUpdate(
            MediaPlaybackState(
                hasVideo = hasVideo,
                isPlaying = isPlaying,
                isEnded = isEnded,
                actualSpeed = actualSpeed,
                mediaCount = mediaCount,
                currentTime = currentTime.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                duration = duration.takeIf { it.isFinite() && it > 0.0 } ?: 0.0,
                bufferedEnd = bufferedEnd.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                videoWidth = videoWidth.coerceAtLeast(0),
                videoHeight = videoHeight.coerceAtLeast(0),
                videoTitle = videoTitle.trim(),
                danmakuVisible = danmakuVisible,
                currentQualityLabel = currentQualityLabel.trim(),
                qualities = qualities,
                hasSubtitles = hasSubtitles || subtitles.isNotEmpty(),
                subtitleEnabled = subtitleEnabled,
                currentSubtitleLabel = currentSubtitleLabel.trim(),
                subtitles = subtitles,
                hasNextEpisode = hasNextEpisode || episodes.size > 1,
                episodes = episodes,
                chapters = chapters
            )
        )
    }

    companion object {
        fun parseChapters(serialized: String): List<ChapterOption> {
            if (serialized.isBlank()) return emptyList()
            val raw = serialized.split("||").mapNotNull { entry ->
                val parts = entry.split("::")
                if (parts.size < 2) return@mapNotNull null
                val startSec = parts[0].toDoubleOrNull() ?: return@mapNotNull null
                val title = parts[1].trim()
                if (!startSec.isFinite() || startSec < 0.0 || title.isEmpty()) return@mapNotNull null
                startSec to title
            }.sortedBy { it.first }

            val deduped = mutableListOf<ChapterOption>()
            for ((sec, title) in raw) {
                if (deduped.isNotEmpty() && kotlin.math.abs(deduped.last().startSec - sec) < 0.5) {
                    continue
                }
                deduped.add(ChapterOption(index = deduped.size, startSec = sec, title = title))
            }
            return deduped
        }
    }

    private fun <T> parseOptions(
        serialized: String,
        builder: (Int, String, Boolean) -> T
    ): List<T> {
        if (serialized.isBlank()) return emptyList()
        return serialized.split("||").mapNotNull { entry ->
            val parts = entry.split("::")
            if (parts.size < 3) return@mapNotNull null
            val idx = parts[0].toIntOrNull() ?: return@mapNotNull null
            val label = parts[1].trim()
            if (label.isEmpty()) return@mapNotNull null
            val active = parts[2] == "1"
            builder(idx, label, active)
        }
    }
}
