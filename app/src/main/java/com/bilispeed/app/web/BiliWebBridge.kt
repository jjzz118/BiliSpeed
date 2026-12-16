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

data class MediaPlaybackState(
    val hasVideo: Boolean = false,
    val isPlaying: Boolean = false,
    val actualSpeed: Float = 1.0f,
    val mediaCount: Int = 0,
    val currentTime: Double = 0.0,
    val duration: Double = 0.0,
    val bufferedEnd: Double = 0.0,
    val danmakuVisible: Boolean = true,
    val currentQualityLabel: String = "",
    val qualities: List<QualityOption> = emptyList(),
    val hasSubtitles: Boolean = false,
    val subtitleEnabled: Boolean = false,
    val currentSubtitleLabel: String = "",
    val subtitles: List<SubtitleOption> = emptyList()
)

class BiliWebBridge(
    private val onStateUpdate: (MediaPlaybackState) -> Unit
) {
    @JavascriptInterface
    fun onMediaState(
        hasVideo: Boolean,
        isPlaying: Boolean,
        actualSpeed: Float,
        mediaCount: Int,
        currentTime: Double,
        duration: Double,
        bufferedEnd: Double,
        danmakuVisible: Boolean,
        currentQualityLabel: String,
        qualitiesSerialized: String,
        hasSubtitles: Boolean,
        subtitleEnabled: Boolean,
        currentSubtitleLabel: String,
        subtitlesSerialized: String
    ) {
        val qualities = parseQualities(qualitiesSerialized)
        val subtitles = parseSubtitles(subtitlesSerialized)
        onStateUpdate(
            MediaPlaybackState(
                hasVideo = hasVideo,
                isPlaying = isPlaying,
                actualSpeed = actualSpeed,
                mediaCount = mediaCount,
                currentTime = currentTime.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                duration = duration.takeIf { it.isFinite() && it > 0.0 } ?: 0.0,
                bufferedEnd = bufferedEnd.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                danmakuVisible = danmakuVisible,
                currentQualityLabel = currentQualityLabel.trim(),
                qualities = qualities,
                hasSubtitles = hasSubtitles || subtitles.isNotEmpty(),
                subtitleEnabled = subtitleEnabled,
                currentSubtitleLabel = currentSubtitleLabel.trim(),
                subtitles = subtitles
            )
        )
    }

    private fun parseQualities(serialized: String): List<QualityOption> {
        if (serialized.isBlank()) return emptyList()
        return serialized.split("||").mapNotNull { entry ->
            val parts = entry.split("::")
            if (parts.size < 3) return@mapNotNull null
            val idx = parts[0].toIntOrNull() ?: return@mapNotNull null
            val label = parts[1].trim()
            if (label.isEmpty()) return@mapNotNull null
            val active = parts[2] == "1"
            QualityOption(index = idx, label = label, active = active)
        }
    }

    private fun parseSubtitles(serialized: String): List<SubtitleOption> {
        if (serialized.isBlank()) return emptyList()
        return serialized.split("||").mapNotNull { entry ->
            val parts = entry.split("::")
            if (parts.size < 3) return@mapNotNull null
            val idx = parts[0].toIntOrNull() ?: return@mapNotNull null
            val label = parts[1].trim()
            if (label.isEmpty()) return@mapNotNull null
            val active = parts[2] == "1"
            SubtitleOption(index = idx, label = label, active = active)
        }
    }
}
