package com.bilispeed.app.web

import android.webkit.JavascriptInterface

data class MediaPlaybackState(
    val hasVideo: Boolean = false,
    val isPlaying: Boolean = false,
    val actualSpeed: Float = 1.0f,
    val mediaCount: Int = 0
)

class BiliWebBridge(
    private val onStateUpdate: (MediaPlaybackState) -> Unit
) {
    @JavascriptInterface
    fun onMediaState(hasVideo: Boolean, isPlaying: Boolean, actualSpeed: Float, mediaCount: Int) {
        onStateUpdate(
            MediaPlaybackState(
                hasVideo = hasVideo,
                isPlaying = isPlaying,
                actualSpeed = actualSpeed,
                mediaCount = mediaCount
            )
        )
    }
}
