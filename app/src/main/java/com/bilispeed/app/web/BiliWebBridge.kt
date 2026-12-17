package com.bilispeed.app.web

import android.webkit.JavascriptInterface

data class QualityOption(
    val index: Int,
    val label: String,
    val active: Boolean
)

data class SubtitleOption(
    val index: Int,
    val label: String,
    val active: Boolean
)

data class EpisodeOption(
    val index: Int,
    val label: String,
    val active: Boolean
)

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
    val episodes: List<EpisodeOption> = emptyList()
) {
    val isPortraitVideo: Boolean
        get() = videoWidth > 0 && videoHeight > videoWidth
}

class BiliWebBridge(
    private val onStateUpdate: (MediaPlaybackState) -> Unit
) {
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
        episodesSerialized: String
    ) {
        val qualities = parseOptions(qualitiesSerialized) { idx, label, active ->
            QualityOption(idx, label, active)
        }
        val subtitles = parseOptions(subtitlesSerialized) { idx, label, active ->
            SubtitleOption(idx, label, active)
        }
        val episodes = parseOptions(episodesSerialized) { idx, label, active ->
            EpisodeOption(idx, label, active)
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
                episodes = episodes
            )
        )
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
