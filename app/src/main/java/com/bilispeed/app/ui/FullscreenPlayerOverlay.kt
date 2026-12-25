package com.bilispeed.app.ui

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilispeed.app.data.PlaybackHistoryStore
import com.bilispeed.app.data.SpeedPrefs
import com.bilispeed.app.ui.components.BackIcon
import com.bilispeed.app.ui.components.BoltIcon
import com.bilispeed.app.ui.components.LockIcon
import com.bilispeed.app.ui.components.PauseIcon
import com.bilispeed.app.ui.components.PlayIcon
import com.bilispeed.app.ui.components.SlidersIcon
import com.bilispeed.app.ui.components.SunIcon
import com.bilispeed.app.ui.components.VolumeIcon
import com.bilispeed.app.ui.theme.BiliCyan
import com.bilispeed.app.ui.theme.BiliPink
import com.bilispeed.app.web.ChapterOption
import com.bilispeed.app.web.CloudDanmakuRule
import com.bilispeed.app.web.EpisodeOption
import com.bilispeed.app.web.MediaPlaybackState
import com.bilispeed.app.web.PlayerDisplayConfig
import com.bilispeed.app.web.QualityOption
import com.bilispeed.app.web.SubtitleOption
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val FsEaseOut = CubicBezierEasing(0.18f, 1.0f, 0.30f, 1.0f)
private val FsEaseIn = CubicBezierEasing(0.25f, 0.0f, 0.45f, 1.0f)

private enum class DragGestureMode {
    NONE,
    SEEK,
    BRIGHTNESS,
    VOLUME
}

private enum class FullscreenModal {
    NONE,
    SPEED,
    QUALITY,
    SUBTITLE,
    DANMAKU,
    EPISODE,
    CHAPTER
}

@Immutable
private data class FullscreenCoarseMedia(
    val hasVideo: Boolean,
    val isPlaying: Boolean,
    val isEnded: Boolean,
    val actualSpeed: Float,
    val videoTitle: String,
    val danmakuVisible: Boolean,
    val currentQualityLabel: String,
    val qualities: List<QualityOption>,
    val hasSubtitles: Boolean,
    val subtitleEnabled: Boolean,
    val subtitles: List<SubtitleOption>,
    val hasNextEpisode: Boolean,
    val episodes: List<EpisodeOption>,
    val chapters: List<ChapterOption>
)

@Composable
fun CustomFullscreenPlayerOverlay(
    title: String,
    currentUrl: String,
    mediaStateProvider: () -> MediaPlaybackState,
    targetSpeed: Float,
    boostSpeed: Float,
    longPressBoostEnabled: Boolean,
    zoneDoubleTapSeek: Boolean,
    autoNextEpisode: Boolean,
    isPortraitFullscreen: Boolean,
    isLoggedIn: Boolean = false,
    cloudDanmakuRules: List<CloudDanmakuRule> = emptyList(),
    cloudDanmakuLoading: Boolean = false,
    cloudDanmakuStatus: String? = null,
    resumePromptSec: Double?,
    displayConfig: PlayerDisplayConfig,
    getBrightness: () -> Float,
    setBrightness: (Float) -> Unit,
    getVolume: () -> Float,
    setVolume: (Float) -> Unit,
    onExitFullscreen: () -> Unit,
    onToggleFullscreenOrientation: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekDelta: (Float) -> Unit,
    onSeekTo: (Double) -> Unit,
    onRestartFromZero: () -> Unit,
    onDismissResumePrompt: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectBoostSpeed: (Float) -> Unit,
    onLongPressBoostChange: (Boolean) -> Unit,
    onToggleDanmaku: (Boolean) -> Unit,
    onSelectQuality: (Int) -> Unit,
    onSelectSubtitle: (Int) -> Unit,
    onUpdateDisplayConfig: (PlayerDisplayConfig) -> Unit,
    onRefreshCloudDanmakuRules: () -> Unit = {},
    onAddCloudDanmakuRules: (String) -> Unit = {},
    onDeleteCloudDanmakuRule: (CloudDanmakuRule) -> Unit = {},
    onControlsVisibleChange: (Boolean) -> Unit,
    onSelectEpisode: (Int) -> Unit,
    onNextEpisode: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    // Coarse playback metadata excludes 350ms currentTime/duration/bufferedEnd ticks so
    // hidden-controls fullscreen playback runs at 0 recompositions/sec!
    val coarse by remember(mediaStateProvider) {
        derivedStateOf {
            val m = mediaStateProvider()
            FullscreenCoarseMedia(
                hasVideo = m.hasVideo,
                isPlaying = m.isPlaying,
                isEnded = m.isEnded,
                actualSpeed = m.actualSpeed,
                videoTitle = m.videoTitle,
                danmakuVisible = m.danmakuVisible,
                currentQualityLabel = m.currentQualityLabel,
                qualities = m.qualities,
                hasSubtitles = m.hasSubtitles,
                subtitleEnabled = m.subtitleEnabled,
                subtitles = m.subtitles,
                hasNextEpisode = m.hasNextEpisode,
                episodes = m.episodes,
                chapters = m.chapters
            )
        }
    }
    val effectiveTitle = coarse.videoTitle.ifBlank { title }
    val activeEpisodeIdx = remember(coarse.episodes) { coarse.episodes.indexOfFirst { it.active } }
    val videoIdentityKey = remember(currentUrl, activeEpisodeIdx, effectiveTitle) {
        val urlKey = PlaybackHistoryStore.extractVideoKey(currentUrl) ?: currentUrl
        "$urlKey|ep=$activeEpisodeIdx|t=$effectiveTitle"
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var lockButtonVisible by remember { mutableStateOf(false) }
    var activeModal by remember { mutableStateOf(FullscreenModal.NONE) }
    var interactionTick by remember { mutableIntStateOf(0) }

    // Live gesture HUD states
    var isLongPressBoosting by remember { mutableStateOf(false) }
    var dragMode by remember { mutableStateOf(DragGestureMode.NONE) }
    var seekPreviewTime by remember { mutableDoubleStateOf(0.0) }
    var seekDeltaPreview by remember { mutableDoubleStateOf(0.0) }
    var brightnessPreview by remember { mutableFloatStateOf(0.5f) }
    var volumePreview by remember { mutableFloatStateOf(0.5f) }
    var doubleTapHudVisible by remember { mutableStateOf(false) }
    var doubleTapHudTick by remember { mutableIntStateOf(0) }
    var lastDoubleTapIsPlay by remember { mutableStateOf(true) } // true=resumed playing, false=paused
    var lastDoubleTapSeekDelta by remember { mutableIntStateOf(0) } // 0=play/pause, -10/10=zone seek

    // Auto-next episode countdown when video reaches the end
    var autoNextCountdown by remember { mutableStateOf<Int?>(null) }
    var autoNextCancelledForKey by remember { mutableStateOf<String?>(null) }

    // Slider local drag state so scrubbing feels instantaneous without jitter from 350ms JS bridge ticks
    var isScrubbingSlider by remember { mutableStateOf(false) }
    var sliderDragSeconds by remember { mutableDoubleStateOf(0.0) }
    var sliderDragStartSeconds by remember { mutableDoubleStateOf(0.0) }
    var isSnappedToAnchor by remember { mutableStateOf(false) }
    var lastScrubChapterIdx by remember { mutableIntStateOf(-1) }

    // Bilibili-native playback memory:
    // Keeps an anchor dot right on the seekbar at your original spot (preserved across repeated backward scrubs),
    // supports magnetic snap when dragging near the dot, and auto-clears once you return or play past it.
    var anchorTime by remember { mutableStateOf<Double?>(null) }
    var anchorSetAtMs by remember { mutableLongStateOf(0L) }
    var anchorBannerVisible by remember { mutableStateOf(false) }
    var anchorBannerTick by remember { mutableIntStateOf(0) }

    // Reset anchor & auto-next cancel guard when switching to a different video OR multi-P episode
    LaunchedEffect(videoIdentityKey) {
        anchorTime = null
        anchorBannerVisible = false
        isSnappedToAnchor = false
        autoNextCountdown = null
        autoNextCancelledForKey = null
    }

    // Auto-next 3-second countdown when a multi-episode video finishes playing
    LaunchedEffect(coarse.isEnded, coarse.hasNextEpisode, autoNextEpisode, autoNextCancelledForKey, videoIdentityKey) {
        if (coarse.isEnded &&
            coarse.hasNextEpisode &&
            autoNextEpisode &&
            autoNextCancelledForKey != videoIdentityKey
        ) {
            for (sec in 3 downTo 1) {
                autoNextCountdown = sec
                delay(1000)
            }
            autoNextCountdown = null
            onNextEpisode()
        } else {
            autoNextCountdown = null
        }
    }

    // Auto-clear anchor dot once normal playback catches back up to the remembered position
    // (only observes currentTime while an anchor dot actually exists!)
    LaunchedEffect(anchorTime, isScrubbingSlider, dragMode) {
        val anchor = anchorTime ?: return@LaunchedEffect
        if (isScrubbingSlider || dragMode == DragGestureMode.SEEK) return@LaunchedEffect
        snapshotFlow { mediaStateProvider().currentTime }.collect { ct ->
            if (System.currentTimeMillis() - anchorSetAtMs > 4_000L && abs(ct - anchor) <= 2.5) {
                anchorTime = null
                anchorBannerVisible = false
            }
        }
    }

    // Auto-hide the bottom-left floating banner after 7s when controls are hidden
    // (the dot on the seekbar & strip above the seekbar remain available whenever controls are shown)
    LaunchedEffect(anchorBannerVisible, anchorBannerTick) {
        if (anchorBannerVisible) {
            delay(7000)
            anchorBannerVisible = false
        }
    }

    fun seekWithMemory(fromSec: Double, toSec: Double) {
        val delta = toSec - fromSec
        val existing = anchorTime
        when {
            // Seeking backward >= 10s: preserve the furthest pre-seek point so repeated backward scrubs never lose it
            delta <= -10.0 && fromSec > 3.0 -> {
                anchorTime = if (existing != null) maxOf(existing, fromSec) else fromSec
                anchorSetAtMs = System.currentTimeMillis()
                anchorBannerVisible = true
                anchorBannerTick++
            }
            // Seeking forward back to (or past) the remembered anchor: mission accomplished, clear dot
            existing != null && toSec >= existing - 6.0 -> {
                anchorTime = null
                anchorBannerVisible = false
            }
            // Accidental forward skip >= 15s when no anchor exists: also leave an anchor behind
            delta >= 15.0 && existing == null && fromSec > 3.0 -> {
                anchorTime = fromSec
                anchorSetAtMs = System.currentTimeMillis()
                anchorBannerVisible = true
                anchorBannerTick++
            }
        }
        onSeekTo(toSec)
    }

    fun jumpBackToAnchor() {
        val target = anchorTime ?: return
        anchorTime = null
        anchorBannerVisible = false
        isSnappedToAnchor = false
        onSeekTo(target)
    }

    fun clearAnchor() {
        anchorTime = null
        anchorBannerVisible = false
        isSnappedToAnchor = false
    }

    // Keep fresh references inside pointerInput
    val latestMediaProvider by rememberUpdatedState(mediaStateProvider)
    val latestLocked by rememberUpdatedState(isLocked)
    val latestLongPressEnabled by rememberUpdatedState(longPressBoostEnabled)
    val latestZoneDoubleTap by rememberUpdatedState(zoneDoubleTapSeek)
    val latestActiveModal by rememberUpdatedState(activeModal)

    // Pressing Back closes an open fullscreen panel first before exiting fullscreen
    BackHandler(enabled = activeModal != FullscreenModal.NONE) {
        activeModal = FullscreenModal.NONE
    }

    // Sync control-bar visibility with JS so subtitles smoothly lift up to avoid the bottom bar
    val barsVisible = controlsVisible && !isLocked && activeModal == FullscreenModal.NONE
    LaunchedEffect(barsVisible) {
        onControlsVisibleChange(barsVisible)
    }

    // Auto-fetch user's Bilibili cloud danmaku rules when opening the Danmaku drawer
    LaunchedEffect(activeModal, isLoggedIn) {
        if (activeModal == FullscreenModal.DANMAKU && isLoggedIn && cloudDanmakuRules.isEmpty() && !cloudDanmakuLoading) {
            onRefreshCloudDanmakuRules()
        }
    }

    // Auto-hide controls after 3.5s of inactivity when playing
    LaunchedEffect(controlsVisible, interactionTick, activeModal, isScrubbingSlider, coarse.isPlaying) {
        if (controlsVisible && activeModal == FullscreenModal.NONE && !isScrubbingSlider && coarse.isPlaying) {
            delay(3500)
            controlsVisible = false
        }
    }

    // Auto-hide unlock icon when screen is locked
    LaunchedEffect(lockButtonVisible, isLocked) {
        if (isLocked && lockButtonVisible) {
            delay(2800)
            lockButtonVisible = false
        }
    }

    // Auto-clear double-tap feedback badge without collapsing its content during fade-out
    LaunchedEffect(doubleTapHudVisible, doubleTapHudTick) {
        if (doubleTapHudVisible) {
            delay(700)
            doubleTapHudVisible = false
        }
    }

    var pendingSingleTapJob by remember { mutableStateOf<Job?>(null) }
    var lastTapTimeMs by remember { mutableLongStateOf(0L) }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Full-screen native gesture capture surface (replaces Bilibili's touch handling 100%)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    val touchSlopPx = viewConfiguration.touchSlop.coerceAtLeast(16f)
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startPos = down.position
                        val viewW = size.width.coerceAtLeast(1).toFloat()
                        val viewH = size.height.coerceAtLeast(1).toFloat()

                        var currentMode = DragGestureMode.NONE
                        var movedBeyondSlop = false
                        var boostTriggered = false
                        var startBrightness = 0.5f
                        var startVolume = 0.5f
                        val downMedia = latestMediaProvider()
                        var startVideoTime = downMedia.currentTime
                        val totalDur = downMedia.duration

                        // Start 260ms long-press timer when unlocked & no modal open
                        var holdJob: Job? = if (!latestLocked && latestLongPressEnabled && latestActiveModal == FullscreenModal.NONE) {
                            scope.launch {
                                delay(260)
                                pendingSingleTapJob?.cancel()
                                pendingSingleTapJob = null
                                lastTapTimeMs = 0L
                                boostTriggered = true
                                isLongPressBoosting = true
                                controlsVisible = false
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPressBoostChange(true)
                            }
                        } else {
                            null
                        }

                        var totalDx = 0f
                        var totalDy = 0f
                        var dragOriginDx = 0f
                        var dragOriginDy = 0f
                        var completedNormally = false

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val activeChanges = event.changes
                                if (activeChanges.all { !it.pressed }) {
                                    break
                                }
                                if (activeChanges.size > 1) {
                                    holdJob?.cancel()
                                    holdJob = null
                                    continue
                                }

                                val change = activeChanges[0]
                                val delta = change.positionChange()
                                totalDx += delta.x
                                totalDy += delta.y

                                if (boostTriggered) {
                                    change.consume()
                                    continue
                                }

                                if (!movedBeyondSlop && (abs(totalDx) > touchSlopPx || abs(totalDy) > touchSlopPx)) {
                                    movedBeyondSlop = true
                                    dragOriginDx = totalDx
                                    dragOriginDy = totalDy
                                    pendingSingleTapJob?.cancel()
                                    pendingSingleTapJob = null
                                    lastTapTimeMs = 0L
                                    holdJob?.cancel()
                                    holdJob = null

                                    if (!latestLocked && latestActiveModal == FullscreenModal.NONE) {
                                        if (abs(totalDx) > abs(totalDy) && totalDur > 0.0) {
                                            currentMode = DragGestureMode.SEEK
                                            startVideoTime = latestMediaProvider().currentTime
                                            seekPreviewTime = startVideoTime
                                            seekDeltaPreview = 0.0
                                            dragMode = DragGestureMode.SEEK
                                        } else if (abs(totalDy) >= abs(totalDx)) {
                                            if (startPos.x < viewW * 0.5f) {
                                                currentMode = DragGestureMode.BRIGHTNESS
                                                startBrightness = getBrightness()
                                                brightnessPreview = startBrightness
                                                dragMode = DragGestureMode.BRIGHTNESS
                                            } else {
                                                currentMode = DragGestureMode.VOLUME
                                                startVolume = getVolume()
                                                volumePreview = startVolume
                                                dragMode = DragGestureMode.VOLUME
                                            }
                                        }
                                    }
                                }

                                if (movedBeyondSlop && currentMode != DragGestureMode.NONE) {
                                    change.consume()
                                    val effDx = totalDx - dragOriginDx
                                    val effDy = totalDy - dragOriginDy
                                    when (currentMode) {
                                        DragGestureMode.SEEK -> {
                                            val scrubSpan = totalDur.coerceAtMost(180.0)
                                            val deltaSec = (effDx / viewW) * scrubSpan
                                            val nextTime = (startVideoTime + deltaSec).coerceIn(0.0, totalDur)
                                            seekPreviewTime = nextTime
                                            seekDeltaPreview = nextTime - startVideoTime
                                        }
                                        DragGestureMode.BRIGHTNESS -> {
                                            val nextB = (startBrightness - (effDy / (viewH * 0.65f))).coerceIn(0.02f, 1.0f)
                                            brightnessPreview = nextB
                                            setBrightness(nextB)
                                        }
                                        DragGestureMode.VOLUME -> {
                                            val nextV = (startVolume - (effDy / (viewH * 0.65f))).coerceIn(0.0f, 1.0f)
                                            volumePreview = nextV
                                            setVolume(nextV)
                                        }
                                        DragGestureMode.NONE -> Unit
                                    }
                                }
                            }
                            completedNormally = true
                        } finally {
                            // Guaranteed cleanup even if a phone call / system dialog cancels pointerInput
                            holdJob?.cancel()
                            if (boostTriggered) {
                                isLongPressBoosting = false
                                onLongPressBoostChange(false)
                            }
                            if (!completedNormally && currentMode != DragGestureMode.NONE) {
                                dragMode = DragGestureMode.NONE
                            }
                        }

                        // Pointer lifted normally
                        if (boostTriggered) {
                            // Already restored in finally block above
                        } else if (currentMode == DragGestureMode.SEEK) {
                            seekWithMemory(startVideoTime, seekPreviewTime)
                            dragMode = DragGestureMode.NONE
                        } else if (currentMode != DragGestureMode.NONE) {
                            dragMode = DragGestureMode.NONE
                        } else if (!movedBeyondSlop) {
                            // Clean tap (distinguish single-tap vs double-tap)
                            if (latestLocked) {
                                lockButtonVisible = !lockButtonVisible
                            } else if (latestActiveModal != FullscreenModal.NONE) {
                                activeModal = FullscreenModal.NONE
                            } else {
                                val now = System.currentTimeMillis()
                                if (now - lastTapTimeMs < 195L) {
                                    pendingSingleTapJob?.cancel()
                                    pendingSingleTapJob = null
                                    lastTapTimeMs = 0L
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (latestZoneDoubleTap && startPos.x < viewW * 0.30f) {
                                        lastDoubleTapSeekDelta = -10
                                        doubleTapHudVisible = true
                                        doubleTapHudTick++
                                        onSeekDelta(-10f)
                                    } else if (latestZoneDoubleTap && startPos.x > viewW * 0.70f) {
                                        lastDoubleTapSeekDelta = 10
                                        doubleTapHudVisible = true
                                        doubleTapHudTick++
                                        onSeekDelta(10f)
                                    } else {
                                        lastDoubleTapSeekDelta = 0
                                        lastDoubleTapIsPlay = !latestMediaProvider().isPlaying
                                        doubleTapHudVisible = true
                                        doubleTapHudTick++
                                        onTogglePlay()
                                    }
                                } else {
                                    lastTapTimeMs = now
                                    pendingSingleTapJob?.cancel()
                                    pendingSingleTapJob = scope.launch {
                                        delay(195L)
                                        controlsVisible = !controlsVisible
                                        interactionTick++
                                    }
                                }
                            }
                        }
                    }
                }
        )

        // 2. Ultra-clean Long-Press Boost HUD (only visible while holding; zero clutter!)
        AnimatedVisibility(
            visible = isLongPressBoosting,
            enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.92f, animationSpec = tween(160)),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.94f, animationSpec = tween(120)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0x78000000),
                border = BorderStroke(1.dp, Color(0x30FFFFFF))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BoltIcon(color = BiliPink, size = 12.dp)
                    LongPressBoostTimeLabel(
                        boostSpeed = boostSpeed,
                        mediaStateProvider = mediaStateProvider
                    )
                }
            }
        }

        // 3. Center Gesture HUD (Seek / Brightness / Volume / Double-Tap Play-Pause)
        AnimatedVisibility(
            visible = dragMode != DragGestureMode.NONE || doubleTapHudVisible,
            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.92f),
            exit = fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xB811141C),
                border = BorderStroke(1.dp, Color(0x28FFFFFF))
            ) {
                when (dragMode) {
                    DragGestureMode.SEEK -> {
                        SeekPreviewHudContent(
                            seekPreviewTime = seekPreviewTime,
                            seekDeltaPreview = seekDeltaPreview,
                            mediaStateProvider = mediaStateProvider
                        )
                    }
                    DragGestureMode.BRIGHTNESS -> {
                        MeterHudRow(
                            icon = { SunIcon(color = Color.White, size = 18.dp) },
                            label = "亮度",
                            fraction = brightnessPreview,
                            accent = BiliPink
                        )
                    }
                    DragGestureMode.VOLUME -> {
                        MeterHudRow(
                            icon = { VolumeIcon(color = Color.White, size = 18.dp) },
                            label = "音量",
                            fraction = volumePreview,
                            accent = BiliCyan
                        )
                    }
                    DragGestureMode.NONE -> {
                        if (lastDoubleTapSeekDelta != 0) {
                            val label = if (lastDoubleTapSeekDelta < 0) "◀◀ -10 秒" else "▶▶ +10 秒"
                            Box(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier.padding(18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (lastDoubleTapIsPlay) {
                                    PlayIcon(color = Color.White, size = 28.dp)
                                } else {
                                    PauseIcon(color = Color.White, size = 28.dp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3b. Bilibili-native bottom-left floating anchor toast (never overlaps bottom-center subtitles)
        val floatingAnchor = anchorTime
        AnimatedVisibility(
            visible = floatingAnchor != null && anchorBannerVisible && !barsVisible && !isLocked && activeModal == FullscreenModal.NONE,
            enter = fadeIn(tween(180, easing = FsEaseOut)) + scaleIn(
                initialScale = 0.94f,
                transformOrigin = TransformOrigin(0f, 1f),
                animationSpec = tween(190, easing = FsEaseOut)
            ),
            exit = fadeOut(tween(160, easing = FsEaseIn)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .displayCutoutPadding()
                .padding(start = 20.dp, bottom = 22.dp)
        ) {
            if (floatingAnchor != null) {
                BiliAnchorReturnStrip(
                    anchorSeconds = floatingAnchor,
                    snapped = false,
                    onJump = { jumpBackToAnchor() },
                    onDismiss = { clearAnchor() }
                )
            }
        }

        // 3c. Cross-session resume toast (bottom-left, hidden when anchor toast is showing so they never overlap)
        AnimatedVisibility(
            visible = resumePromptSec != null &&
                !(floatingAnchor != null && anchorBannerVisible) &&
                !barsVisible &&
                !isLocked &&
                activeModal == FullscreenModal.NONE,
            enter = fadeIn(tween(180, easing = FsEaseOut)),
            exit = fadeOut(tween(160, easing = FsEaseIn)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .displayCutoutPadding()
                .padding(start = 20.dp, bottom = 22.dp)
        ) {
            resumePromptSec?.let { sec ->
                BiliResumePromptStrip(
                    resumedSeconds = sec,
                    onRestart = onRestartFromZero,
                    onDismiss = onDismissResumePrompt
                )
            }
        }

        // 3d. Auto-next episode countdown banner when video reaches the end
        val countdown = autoNextCountdown
        AnimatedVisibility(
            visible = countdown != null && !isLocked && activeModal == FullscreenModal.NONE,
            enter = fadeIn(tween(180, easing = FsEaseOut)),
            exit = fadeOut(tween(150, easing = FsEaseIn)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .displayCutoutPadding()
                .padding(start = 20.dp, bottom = if (barsVisible) 104.dp else 24.dp)
        ) {
            if (countdown != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xDC151822),
                    border = BorderStroke(1.dp, BiliPink.copy(alpha = 0.72f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${countdown} 秒后播放下一集",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "立即播放",
                            color = BiliPink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    autoNextCountdown = null
                                    onNextEpisode()
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                        Text(
                            text = "取消",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    autoNextCancelledForKey = videoIdentityKey
                                    autoNextCountdown = null
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // 4. Left-Center Lock / Unlock button (consistent muscle memory in one clean spot)
        AnimatedVisibility(
            visible = (isLocked && lockButtonVisible) || barsVisible,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .displayCutoutPadding()
                .padding(start = 18.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isLocked) Color(0xCC11141C) else Color(0x66000000),
                border = BorderStroke(
                    1.dp,
                    if (isLocked) BiliPink.copy(alpha = 0.72f) else Color(0x30FFFFFF)
                ),
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (isLocked) {
                            isLocked = false
                            lockButtonVisible = false
                            controlsVisible = true
                            interactionTick++
                        } else {
                            isLocked = true
                            controlsVisible = false
                            lockButtonVisible = true
                        }
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    LockIcon(
                        color = if (isLocked) BiliPink else Color.White,
                        locked = isLocked,
                        size = 18.dp
                    )
                }
            }
        }

        // 5. Custom Top Control Bar (airy fade + subtle 10% drift, cutout-safe)
        AnimatedVisibility(
            visible = barsVisible,
            enter = slideInVertically(tween(200, easing = FsEaseOut)) { -it / 8 } +
                fadeIn(tween(185, easing = FsEaseOut)),
            exit = slideOutVertically(tween(145, easing = FsEaseIn)) { -it / 8 } +
                fadeOut(tween(135, easing = FsEaseIn)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xC4000000), Color.Transparent))
                    )
                    .displayCutoutPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0x38FFFFFF),
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onExitFullscreen)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        BackIcon(color = Color.White, size = 18.dp)
                    }
                }

                Text(
                    text = effectiveTitle.ifBlank { "正在播放" },
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                // Live wall-clock time & battery indicator (landscape only for clean portrait space)
                if (!isPortraitFullscreen) {
                    FullscreenStatusPill()
                }

                // CC / AI Subtitle toggle & personalized style drawer pill
                val subText = when {
                    coarse.subtitleEnabled -> "字幕 开"
                    coarse.hasSubtitles -> "字幕 关"
                    else -> "字幕"
                }
                PlayerTopPill(
                    text = subText,
                    accent = false,
                    cyanAccent = coarse.subtitleEnabled,
                    onClick = {
                        interactionTick++
                        activeModal = FullscreenModal.SUBTITLE
                    }
                )

                // Video aspect fill toggle (contain vs cover)
                PlayerTopPill(
                    text = if (displayConfig.videoFillCover) "铺满" else "适应",
                    accent = false,
                    cyanAccent = displayConfig.videoFillCover,
                    onClick = {
                        interactionTick++
                        onUpdateDisplayConfig(displayConfig.copy(videoFillCover = !displayConfig.videoFillCover))
                    }
                )

                // Manual landscape / portrait orientation toggle
                PlayerTopPill(
                    text = if (isPortraitFullscreen) "横屏" else "竖屏",
                    accent = false,
                    onClick = {
                        interactionTick++
                        onToggleFullscreenOrientation()
                    }
                )
            }
        }

        // 6. Custom Bottom Control Bar (airy fade + subtle 10% drift)
        AnimatedVisibility(
            visible = barsVisible,
            enter = slideInVertically(tween(200, easing = FsEaseOut)) { it / 8 } +
                fadeIn(tween(185, easing = FsEaseOut)),
            exit = slideOutVertically(tween(145, easing = FsEaseIn)) { it / 8 } +
                fadeOut(tween(135, easing = FsEaseIn)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color(0xD4000000)))
                    )
                    .displayCutoutPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FullscreenSeekbarSection(
                    mediaStateProvider = mediaStateProvider,
                    anchorTime = anchorTime,
                    isScrubbingSlider = isScrubbingSlider,
                    sliderDragSeconds = sliderDragSeconds,
                    isSnappedToAnchor = isSnappedToAnchor,
                    onJumpAnchor = {
                        interactionTick++
                        jumpBackToAnchor()
                    },
                    onClearAnchor = {
                        interactionTick++
                        clearAnchor()
                    },
                    onOpenChapters = {
                        interactionTick++
                        activeModal = FullscreenModal.CHAPTER
                    },
                    onScrubStart = { frac, snapped, curTime, dur, activeChap ->
                        sliderDragStartSeconds = curTime
                        isScrubbingSlider = true
                        isSnappedToAnchor = snapped
                        sliderDragSeconds = if (snapped && anchorTime != null) anchorTime!! else frac * dur
                        lastScrubChapterIdx = activeChap
                        interactionTick++
                    },
                    onScrubMove = { frac, snapped, dur, nextChapIdx ->
                        if ((snapped && !isSnappedToAnchor) ||
                            (nextChapIdx >= 0 && lastScrubChapterIdx >= 0 && nextChapIdx != lastScrubChapterIdx)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        lastScrubChapterIdx = nextChapIdx
                        isSnappedToAnchor = snapped
                        sliderDragSeconds = if (snapped && anchorTime != null) anchorTime!! else frac * dur
                        interactionTick++
                    },
                    onScrubEnd = { frac, snapped, dur ->
                        val targetSec = if (snapped && anchorTime != null) anchorTime!! else frac * dur
                        seekWithMemory(sliderDragStartSeconds, targetSec)
                        isScrubbingSlider = false
                        isSnappedToAnchor = false
                        lastScrubChapterIdx = -1
                        interactionTick++
                    }
                )

                // Bottom action row: Left (Play / Next / Danmaku) — Right (Episodes / Quality / Speed)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = BiliPink,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable {
                                    interactionTick++
                                    onTogglePlay()
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (coarse.isPlaying) {
                                    PauseIcon(color = Color.White, size = 17.dp)
                                } else {
                                    PlayIcon(color = Color.White, size = 17.dp)
                                }
                            }
                        }

                        if (coarse.hasNextEpisode) {
                            PlayerTopPill(text = "下一集", accent = false) {
                                interactionTick++
                                onNextEpisode()
                            }
                        }

                        // Native-style Danmaku split capsule: left toggles ON/OFF, right opens full Danmaku settings
                        DanmakuSplitCapsule(
                            enabled = coarse.danmakuVisible,
                            onToggle = {
                                interactionTick++
                                onToggleDanmaku(!coarse.danmakuVisible)
                            },
                            onOpenSettings = {
                                interactionTick++
                                activeModal = FullscreenModal.DANMAKU
                            }
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (coarse.episodes.size > 1) {
                            PlayerTopPill(
                                text = "选集",
                                accent = false,
                                onClick = {
                                    interactionTick++
                                    activeModal = FullscreenModal.EPISODE
                                }
                            )
                        }

                        if (coarse.qualities.isNotEmpty()) {
                            val label = coarse.currentQualityLabel.ifBlank {
                                coarse.qualities.firstOrNull { it.active }?.label ?: "画质"
                            }
                            PlayerTopPill(
                                text = label,
                                accent = false,
                                onClick = {
                                    interactionTick++
                                    activeModal = FullscreenModal.QUALITY
                                }
                            )
                        }

                        // Speed & Long-press boost modal trigger
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BiliPink,
                            modifier = Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    interactionTick++
                                    activeModal = FullscreenModal.SPEED
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                BoltIcon(color = Color.White, size = 12.dp)
                                Text(
                                    text = formatSpeed(if (coarse.hasVideo) coarse.actualSpeed else targetSpeed),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. In-Fullscreen Speed & Long-Press Picker Modal (anchored bloom from bottom-right speed pill)
        AnimatedVisibility(
            visible = activeModal == FullscreenModal.SPEED,
            enter = fadeIn(tween(185, easing = FsEaseOut)),
            exit = fadeOut(tween(140, easing = FsEaseIn))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { activeModal = FullscreenModal.NONE }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xF2151822),
                    border = BorderStroke(1.dp, Color(0x2EFFFFFF)),
                    modifier = Modifier
                        .animateEnterExit(
                            enter = scaleIn(
                                initialScale = 0.88f,
                                transformOrigin = TransformOrigin(0.84f, 0.90f),
                                animationSpec = tween(200, easing = FsEaseOut)
                            ),
                            exit = scaleOut(
                                targetScale = 0.90f,
                                transformOrigin = TransformOrigin(0.84f, 0.90f),
                                animationSpec = tween(145, easing = FsEaseIn)
                            )
                        )
                        .padding(horizontal = 24.dp, vertical = 14.dp)
                        .widthIn(min = 320.dp, max = 460.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "播放倍速 · ${formatSpeed(targetSpeed)}",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = BiliPink,
                                modifier = Modifier
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { activeModal = FullscreenModal.NONE }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("完成", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        SpeedPrefs.PRESET_SPEEDS.chunked(4).forEach { rowSpeeds ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowSpeeds.forEach { sp ->
                                    val selected = abs(targetSpeed - sp) < 0.03f
                                    val bg by animateColorAsState(
                                        targetValue = if (selected) BiliPink else Color(0x1FFFFFFF),
                                        animationSpec = tween(160),
                                        label = "fsModalSpeedBg"
                                    )
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSelectSpeed(sp)
                                            },
                                        color = bg,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = formatSpeed(sp),
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "长按画面加速倍速 · ${formatSpeed(boostSpeed)}",
                            color = BiliCyan,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            SpeedPrefs.BOOST_PRESET_SPEEDS.forEach { sp ->
                                val selected = abs(boostSpeed - sp) < 0.03f
                                val bg by animateColorAsState(
                                    targetValue = if (selected) BiliCyan else Color(0x1FFFFFFF),
                                    animationSpec = tween(160),
                                    label = "fsModalBoostBg"
                                )
                                Surface(
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectBoostSpeed(sp) },
                                    color = bg,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = formatSpeed(sp),
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 8. In-Fullscreen Quality Switcher Modal (anchored right-edge bloom)
        AnimatedVisibility(
            visible = activeModal == FullscreenModal.QUALITY,
            enter = fadeIn(tween(185, easing = FsEaseOut)),
            exit = fadeOut(tween(140, easing = FsEaseIn))
        ) {
            QualityPickerModal(
                qualities = coarse.qualities,
                drawerModifier = Modifier.animateEnterExit(
                    enter = scaleIn(
                        initialScale = 0.92f,
                        transformOrigin = TransformOrigin(1.0f, 0.5f),
                        animationSpec = tween(200, easing = FsEaseOut)
                    ),
                    exit = scaleOut(
                        targetScale = 0.93f,
                        transformOrigin = TransformOrigin(1.0f, 0.5f),
                        animationSpec = tween(145, easing = FsEaseIn)
                    )
                ),
                onSelect = { idx ->
                    onSelectQuality(idx)
                    activeModal = FullscreenModal.NONE
                },
                onDismiss = { activeModal = FullscreenModal.NONE }
            )
        }

        // 9. In-Fullscreen Subtitle & Style Personalization Modal (light backdrop for live preview)
        AnimatedVisibility(
            visible = activeModal == FullscreenModal.SUBTITLE,
            enter = fadeIn(tween(185, easing = FsEaseOut)),
            exit = fadeOut(tween(140, easing = FsEaseIn))
        ) {
            SubtitlePickerModal(
                hasSubtitles = coarse.hasSubtitles,
                subtitleEnabled = coarse.subtitleEnabled,
                subtitles = coarse.subtitles,
                subtitleBottomPx = displayConfig.subtitleBottomPx,
                subtitleBgAlpha = displayConfig.subtitleBgAlpha,
                subtitleFontScale = displayConfig.subtitleFontScale,
                drawerModifier = Modifier.animateEnterExit(
                    enter = scaleIn(
                        initialScale = 0.92f,
                        transformOrigin = TransformOrigin(1.0f, 0.25f),
                        animationSpec = tween(200, easing = FsEaseOut)
                    ),
                    exit = scaleOut(
                        targetScale = 0.93f,
                        transformOrigin = TransformOrigin(1.0f, 0.25f),
                        animationSpec = tween(145, easing = FsEaseIn)
                    )
                ),
                onSelect = { idx ->
                    onSelectSubtitle(idx)
                },
                onBottomPxChange = { px ->
                    onUpdateDisplayConfig(displayConfig.copy(subtitleBottomPx = px))
                },
                onBgAlphaChange = { alpha ->
                    onUpdateDisplayConfig(displayConfig.copy(subtitleBgAlpha = alpha))
                },
                onFontScaleChange = { scale ->
                    onUpdateDisplayConfig(displayConfig.copy(subtitleFontScale = scale))
                },
                onResetStyle = {
                    onUpdateDisplayConfig(
                        displayConfig.copy(
                            subtitleBottomPx = 16,
                            subtitleBgAlpha = 0.0f,
                            subtitleFontScale = 1.0f
                        )
                    )
                },
                onDismiss = { activeModal = FullscreenModal.NONE }
            )
        }

        // 10. In-Fullscreen Native-Grade Danmaku Settings Modal (live preview)
        AnimatedVisibility(
            visible = activeModal == FullscreenModal.DANMAKU,
            enter = fadeIn(tween(185, easing = FsEaseOut)),
            exit = fadeOut(tween(140, easing = FsEaseIn))
        ) {
            DanmakuSettingsModal(
                danmakuEnabled = coarse.danmakuVisible,
                displayConfig = displayConfig,
                isLoggedIn = isLoggedIn,
                cloudDanmakuRules = cloudDanmakuRules,
                cloudDanmakuLoading = cloudDanmakuLoading,
                cloudDanmakuStatus = cloudDanmakuStatus,
                drawerModifier = Modifier.animateEnterExit(
                    enter = scaleIn(
                        initialScale = 0.92f,
                        transformOrigin = TransformOrigin(1.0f, 0.75f),
                        animationSpec = tween(200, easing = FsEaseOut)
                    ),
                    exit = scaleOut(
                        targetScale = 0.93f,
                        transformOrigin = TransformOrigin(1.0f, 0.75f),
                        animationSpec = tween(145, easing = FsEaseIn)
                    )
                ),
                onToggleDanmaku = onToggleDanmaku,
                onUpdateDisplayConfig = onUpdateDisplayConfig,
                onRefreshCloudRules = onRefreshCloudDanmakuRules,
                onAddCloudRules = onAddCloudDanmakuRules,
                onDeleteCloudRule = onDeleteCloudDanmakuRule,
                onDismiss = { activeModal = FullscreenModal.NONE }
            )
        }

        // 11. In-Fullscreen Episode Picker Modal (multi-P / collection / bangumi)
        AnimatedVisibility(
            visible = activeModal == FullscreenModal.EPISODE,
            enter = fadeIn(tween(185, easing = FsEaseOut)),
            exit = fadeOut(tween(140, easing = FsEaseIn))
        ) {
            EpisodePickerModal(
                episodes = coarse.episodes,
                drawerModifier = Modifier.animateEnterExit(
                    enter = scaleIn(
                        initialScale = 0.92f,
                        transformOrigin = TransformOrigin(1.0f, 0.75f),
                        animationSpec = tween(200, easing = FsEaseOut)
                    ),
                    exit = scaleOut(
                        targetScale = 0.93f,
                        transformOrigin = TransformOrigin(1.0f, 0.75f),
                        animationSpec = tween(145, easing = FsEaseIn)
                    )
                ),
                onSelect = { idx ->
                    onSelectEpisode(idx)
                    activeModal = FullscreenModal.NONE
                },
                onDismiss = { activeModal = FullscreenModal.NONE }
            )
        }

        // 12. In-Fullscreen Chapter Picker Modal (Bilibili viewpoint chapters with auto-scroll & jump-back memory)
        AnimatedVisibility(
            visible = activeModal == FullscreenModal.CHAPTER,
            enter = fadeIn(tween(185, easing = FsEaseOut)),
            exit = fadeOut(tween(140, easing = FsEaseIn))
        ) {
            ChapterPickerModalHost(
                mediaStateProvider = mediaStateProvider,
                drawerModifier = Modifier.animateEnterExit(
                    enter = scaleIn(
                        initialScale = 0.92f,
                        transformOrigin = TransformOrigin(1.0f, 0.8f),
                        animationSpec = tween(200, easing = FsEaseOut)
                    ),
                    exit = scaleOut(
                        targetScale = 0.93f,
                        transformOrigin = TransformOrigin(1.0f, 0.8f),
                        animationSpec = tween(145, easing = FsEaseIn)
                    )
                ),
                onSelect = { curTime, chapter ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    seekWithMemory(curTime, chapter.startSec)
                    activeModal = FullscreenModal.NONE
                },
                onDismiss = { activeModal = FullscreenModal.NONE }
            )
        }
    }
}

@Composable
private fun LongPressBoostTimeLabel(
    boostSpeed: Float,
    mediaStateProvider: () -> MediaPlaybackState
) {
    val m = mediaStateProvider()
    Text(
        text = if (m.duration > 0.0) {
            "▶▶ ${formatSpeed(boostSpeed)} · ${formatTime(m.currentTime)}"
        } else {
            "▶▶ ${formatSpeed(boostSpeed)}"
        },
        color = Color.White,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun SeekPreviewHudContent(
    seekPreviewTime: Double,
    seekDeltaPreview: Double,
    mediaStateProvider: () -> MediaPlaybackState
) {
    val m = mediaStateProvider()
    val sign = if (seekDeltaPreview >= 0) "+" else ""
    val previewChapter = m.activeChapterIndexAt(seekPreviewTime)
        .takeIf { it >= 0 }
        ?.let { m.chapters.getOrNull(it) }
    Column(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "${formatTime(seekPreviewTime)} / ${formatTime(m.duration)}",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "${sign}${seekDeltaPreview.roundToInt()} 秒",
            color = BiliPink,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        if (previewChapter != null) {
            Text(
                text = previewChapter.title,
                color = BiliCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 220.dp)
            )
        }
    }
}

@Composable
private fun FullscreenSeekbarSection(
    mediaStateProvider: () -> MediaPlaybackState,
    anchorTime: Double?,
    isScrubbingSlider: Boolean,
    sliderDragSeconds: Double,
    isSnappedToAnchor: Boolean,
    onJumpAnchor: () -> Unit,
    onClearAnchor: () -> Unit,
    onOpenChapters: () -> Unit,
    onScrubStart: (fraction: Float, snapped: Boolean, currentTime: Double, duration: Double, activeChapterIdx: Int) -> Unit,
    onScrubMove: (fraction: Float, snapped: Boolean, duration: Double, nextChapterIdx: Int) -> Unit,
    onScrubEnd: (fraction: Float, snapped: Boolean, duration: Double) -> Unit
) {
    // Isolated leaf composable: ONLY this seekbar section recomposes on 350ms playback time ticks
    val mediaState = mediaStateProvider()
    val duration = mediaState.duration.coerceAtLeast(1.0)
    val displayTime = if (isScrubbingSlider) sliderDragSeconds else mediaState.currentTime.coerceIn(0.0, duration)
    val sliderFraction = (displayTime / duration).toFloat().coerceIn(0f, 1f)
    val bufferedFraction = (mediaState.bufferedEnd / duration).toFloat().coerceIn(0f, 1f)
    val anchorFraction = anchorTime?.let { (it / duration).toFloat().coerceIn(0f, 1f) }
    val chapterFractions = remember(mediaState.chapters, duration) {
        if (mediaState.chapters.size <= 1 || duration <= 1.0) {
            emptyList()
        } else {
            mediaState.chapters.mapNotNull { ch ->
                if (ch.startSec > 1.0 && ch.startSec < duration - 1.0) {
                    (ch.startSec / duration).toFloat().coerceIn(0.01f, 0.99f)
                } else {
                    null
                }
            }
        }
    }
    val activeChapterIdx = mediaState.activeChapterIndexAt(displayTime)
    val activeChapter = if (activeChapterIdx >= 0) mediaState.chapters.getOrNull(activeChapterIdx) else null

    if (anchorTime != null || activeChapter != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (anchorTime != null) {
                BiliAnchorReturnStrip(
                    anchorSeconds = anchorTime,
                    snapped = isSnappedToAnchor,
                    onJump = onJumpAnchor,
                    onDismiss = onClearAnchor
                )
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            if (activeChapter != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xCC151822),
                    border = BorderStroke(
                        1.dp,
                        if (isScrubbingSlider) BiliCyan.copy(alpha = 0.8f) else Color(0x28FFFFFF)
                    ),
                    modifier = Modifier
                        .widthIn(max = 220.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenChapters)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "章节",
                            color = BiliCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = activeChapter.title,
                            color = Color.White.copy(alpha = 0.94f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = "▾",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = formatTime(displayTime),
            color = if (isSnappedToAnchor) BiliCyan else Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        BiliNativeSeekBar(
            progress = sliderFraction,
            buffered = bufferedFraction,
            anchorFraction = anchorFraction,
            chapterFractions = chapterFractions,
            isDragging = isScrubbingSlider,
            isSnappedToAnchor = isSnappedToAnchor,
            onScrubStart = { frac, snapped ->
                val nextSec = if (snapped && anchorTime != null) anchorTime else frac * duration
                onScrubStart(frac, snapped, mediaState.currentTime, duration, mediaState.activeChapterIndexAt(nextSec))
            },
            onScrubMove = { frac, snapped ->
                val nextSec = if (snapped && anchorTime != null) anchorTime else frac * duration
                onScrubMove(frac, snapped, duration, mediaState.activeChapterIndexAt(nextSec))
            },
            onScrubEnd = { frac, snapped ->
                onScrubEnd(frac, snapped, duration)
            },
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
        )
        Text(
            text = formatTime(mediaState.duration),
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 12.sp
        )
    }
}

@Composable
private fun ChapterPickerModalHost(
    mediaStateProvider: () -> MediaPlaybackState,
    drawerModifier: Modifier,
    onSelect: (currentTime: Double, chapter: ChapterOption) -> Unit,
    onDismiss: () -> Unit
) {
    val m = mediaStateProvider()
    ChapterPickerModal(
        chapters = m.chapters,
        activeIndex = m.activeChapterIndexAt(m.currentTime),
        drawerModifier = drawerModifier,
        onSelect = { ch -> onSelect(m.currentTime, ch) },
        onDismiss = onDismiss
    )
}

@Composable
private fun SubtitlePickerModal(
    hasSubtitles: Boolean,
    subtitleEnabled: Boolean,
    subtitles: List<SubtitleOption>,
    subtitleBottomPx: Int,
    subtitleBgAlpha: Float,
    subtitleFontScale: Float,
    drawerModifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
    onBottomPxChange: (Int) -> Unit,
    onBgAlphaChange: (Float) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onResetStyle: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.08f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.CenterEnd
    ) {
        Surface(
            color = Color(0xE0151822),
            border = BorderStroke(1.dp, Color(0x28FFFFFF)),
            modifier = drawerModifier
                .fillMaxHeight()
                .width(264.dp)
                .displayCutoutPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "字幕与样式",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BiliCyan.copy(alpha = 0.24f),
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onDismiss)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("完成", color = BiliCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (hasSubtitles) {
                    // Off option
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (!subtitleEnabled) BiliCyan.copy(alpha = 0.24f) else Color(0x18FFFFFF),
                        border = if (!subtitleEnabled) BorderStroke(1.dp, BiliCyan) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(-1) }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "关闭字幕",
                                color = if (!subtitleEnabled) BiliCyan else Color.White,
                                fontSize = 13.sp,
                                fontWeight = if (!subtitleEnabled) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }

                    if (subtitles.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (subtitleEnabled) BiliCyan.copy(alpha = 0.24f) else Color(0x18FFFFFF),
                            border = if (subtitleEnabled) BorderStroke(1.dp, BiliCyan) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelect(0) }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = "开启默认字幕",
                                    color = if (subtitleEnabled) BiliCyan else Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = if (subtitleEnabled) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    } else {
                        subtitles.forEach { s ->
                            val active = subtitleEnabled && s.active
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) BiliCyan.copy(alpha = 0.24f) else Color(0x18FFFFFF),
                                border = if (active) BorderStroke(1.dp, BiliCyan) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelect(s.index) }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = s.label,
                                        color = if (active) BiliCyan else Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "当前视频暂未检测到 CC / AI 字幕，下方样式调整将自动应用到所有带字幕的视频。",
                        color = Color.White.copy(alpha = 0.68f),
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }

                HorizontalDivider(
                    color = Color(0x26FFFFFF),
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "个性化外观（实时预览）",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "恢复默认",
                        color = BiliPink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onResetStyle)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                // Vertical bottom position slider
                SubtitleStyleSlider(
                    title = "字幕位置（距底边）",
                    valueLabel = "${subtitleBottomPx}px",
                    value = subtitleBottomPx.toFloat(),
                    valueRange = 0f..180f,
                    onValueChange = { onBottomPxChange(it.roundToInt()) }
                )

                // Background transparency slider
                SubtitleStyleSlider(
                    title = "背景不透明度",
                    valueLabel = if (subtitleBgAlpha < 0.02f) "完全透明" else "${(subtitleBgAlpha * 100).roundToInt()}%",
                    value = subtitleBgAlpha,
                    valueRange = 0f..0.85f,
                    onValueChange = { raw ->
                        val snapped = if (raw < 0.03f) 0f else (raw * 20f).roundToInt() / 20f
                        onBgAlphaChange(snapped)
                    }
                )

                // Font scale slider
                SubtitleStyleSlider(
                    title = "字号大小",
                    valueLabel = "${(subtitleFontScale * 100).roundToInt()}%",
                    value = subtitleFontScale,
                    valueRange = 0.75f..1.5f,
                    onValueChange = { raw ->
                        val snapped = (raw * 20f).roundToInt() / 20f
                        onFontScaleChange(snapped)
                    }
                )
            }
        }
    }
}

@Composable
private fun SubtitleStyleSlider(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            Text(text = valueLabel, color = BiliCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = BiliCyan,
                activeTrackColor = BiliCyan,
                inactiveTrackColor = Color(0x38FFFFFF)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
        )
    }
}

@Composable
private fun ChapterPickerModal(
    chapters: List<ChapterOption>,
    activeIndex: Int,
    drawerModifier: Modifier = Modifier,
    onSelect: (ChapterOption) -> Unit,
    onDismiss: () -> Unit
) {
    val initialIndex = (activeIndex - 2).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)

    LaunchedEffect(activeIndex, chapters.size) {
        if (activeIndex >= 0) {
            withFrameNanos { }
            listState.scrollToItem((activeIndex - 2).coerceAtLeast(0))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.40f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.CenterEnd
    ) {
        Surface(
            color = Color(0xEB151822),
            border = BorderStroke(1.dp, Color(0x28FFFFFF)),
            modifier = drawerModifier
                .fillMaxHeight()
                .width(276.dp)
                .displayCutoutPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "视频章节 (${chapters.size})",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (activeIndex >= 0) {
                        Text(
                            text = "第 ${activeIndex + 1} 章",
                            color = BiliCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(chapters, key = { it.index }) { ch ->
                        val isActive = ch.index == activeIndex
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isActive) BiliCyan.copy(alpha = 0.24f) else Color(0x18FFFFFF),
                            border = if (isActive) BorderStroke(1.dp, BiliCyan) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelect(ch) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Text(
                                    text = formatTime(ch.startSec),
                                    color = if (isActive) BiliCyan else Color.White.copy(alpha = 0.62f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = ch.title,
                                    color = if (isActive) BiliCyan else Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isActive) {
                                    Text(
                                        text = "当前",
                                        color = BiliCyan,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodePickerModal(
    episodes: List<EpisodeOption>,
    drawerModifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val activeIdx = remember(episodes) { episodes.indexOfFirst { it.active } }
    val initialIndex = (activeIdx - 2).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)

    LaunchedEffect(activeIdx, episodes.size) {
        if (activeIdx >= 0) {
            withFrameNanos { }
            listState.scrollToItem((activeIdx - 2).coerceAtLeast(0))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.40f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.CenterEnd
    ) {
        Surface(
            color = Color(0xEB151822),
            border = BorderStroke(1.dp, Color(0x28FFFFFF)),
            modifier = drawerModifier
                .fillMaxHeight()
                .width(268.dp)
                .displayCutoutPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "选集 (${episodes.size})",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (activeIdx >= 0) {
                        Text(
                            text = "当前 P${activeIdx + 1}",
                            color = BiliPink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(episodes, key = { it.index }) { ep ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (ep.active) BiliPink.copy(alpha = 0.25f) else Color(0x18FFFFFF),
                            border = if (ep.active) BorderStroke(1.dp, BiliPink) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelect(ep.index) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "P${ep.index + 1}",
                                    color = if (ep.active) BiliPink else Color.White.copy(alpha = 0.6f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = ep.label,
                                    color = if (ep.active) BiliPink else Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = if (ep.active) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (ep.active) {
                                    Text(
                                        text = "播放中",
                                        color = BiliPink,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QualityPickerModal(
    qualities: List<QualityOption>,
    drawerModifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.40f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.CenterEnd
    ) {
        Surface(
            color = Color(0xEB151822),
            border = BorderStroke(1.dp, Color(0x28FFFFFF)),
            modifier = drawerModifier
                .fillMaxHeight()
                .width(220.dp)
                .displayCutoutPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "切换清晰度",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                qualities.forEach { q ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (q.active) BiliPink.copy(alpha = 0.25f) else Color(0x18FFFFFF),
                        border = if (q.active) BorderStroke(1.dp, BiliPink) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(q.index) }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = q.label,
                                color = if (q.active) BiliPink else Color.White,
                                fontSize = 13.sp,
                                fontWeight = if (q.active) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DanmakuSplitCapsule(
    enabled: Boolean,
    onToggle: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val bg = if (enabled) BiliPink.copy(alpha = 0.26f) else Color(0x36FFFFFF)
    val borderColor = if (enabled) BiliPink.copy(alpha = 0.72f) else Color(0x38FFFFFF)
    val fg = if (enabled) BiliPink else Color.White

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(999.dp))
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clickable(onClick = onToggle)
                    .padding(start = 11.dp, end = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (enabled) "弹幕 开" else "弹幕 关",
                    color = fg,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(14.dp)
                    .background(if (enabled) BiliPink.copy(alpha = 0.45f) else Color(0x40FFFFFF))
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clickable(onClick = onOpenSettings)
                    .padding(start = 8.dp, end = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                SlidersIcon(color = fg, size = 13.dp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DanmakuSettingsModal(
    danmakuEnabled: Boolean,
    displayConfig: PlayerDisplayConfig,
    isLoggedIn: Boolean,
    cloudDanmakuRules: List<CloudDanmakuRule>,
    cloudDanmakuLoading: Boolean,
    cloudDanmakuStatus: String?,
    drawerModifier: Modifier = Modifier,
    onToggleDanmaku: (Boolean) -> Unit,
    onUpdateDisplayConfig: (PlayerDisplayConfig) -> Unit,
    onRefreshCloudRules: () -> Unit,
    onAddCloudRules: (String) -> Unit,
    onDeleteCloudRule: (CloudDanmakuRule) -> Unit,
    onDismiss: () -> Unit
) {
    var keywordDraft by remember { mutableStateOf("") }
    var saveToCloud by remember(isLoggedIn) { mutableStateOf(isLoggedIn) }
    val cloudTextRules = remember(cloudDanmakuRules) {
        cloudDanmakuRules.filter { it.isKeywordOrRegex }
    }
    val cloudUserRuleCount = remember(cloudDanmakuRules) {
        cloudDanmakuRules.count { it.isUserRule }
    }

    fun submitKeywordDraft() {
        val parsed = SpeedPrefs.parseDanmakuKeywordsInput(keywordDraft)
        if (parsed.isEmpty()) return
        if (isLoggedIn && saveToCloud) {
            onAddCloudRules(keywordDraft)
        } else {
            val merged = SpeedPrefs.sanitizeDanmakuKeywords(displayConfig.danmakuBlockKeywords + parsed)
            onUpdateDisplayConfig(
                displayConfig.copy(
                    danmakuBlockKeywordsEnabled = true,
                    danmakuBlockKeywords = merged
                )
            )
        }
        keywordDraft = ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.08f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.CenterEnd
    ) {
        Surface(
            color = Color(0xE0151822),
            border = BorderStroke(1.dp, Color(0x28FFFFFF)),
            modifier = drawerModifier
                .fillMaxHeight()
                .width(288.dp)
                .displayCutoutPadding()
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "弹幕设置",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "重置",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    onUpdateDisplayConfig(
                                        displayConfig.copy(
                                            danmakuOpacity = 0.85f,
                                            danmakuAreaPercent = 100,
                                            danmakuFontScale = 1.0f,
                                            danmakuSpeedScale = 1.0f,
                                            danmakuAvoidSubtitle = true,
                                            danmakuBlockTop = false,
                                            danmakuBlockBottom = false,
                                            danmakuBlockScroll = false,
                                            danmakuBlockColor = false
                                        )
                                    )
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BiliPink.copy(alpha = 0.25f),
                            modifier = Modifier
                                .height(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onDismiss)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("完成", color = BiliPink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Master Danmaku switch
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x18FFFFFF),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (danmakuEnabled) "弹幕已开启" else "弹幕已关闭",
                            color = if (danmakuEnabled) BiliPink else Color.White.copy(alpha = 0.78f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Switch(
                            checked = danmakuEnabled,
                            onCheckedChange = onToggleDanmaku,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = BiliPink,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0x44FFFFFF)
                            )
                        )
                    }
                }

                // Opacity slider
                DanmakuPinkSlider(
                    title = "弹幕不透明度",
                    valueLabel = "${(displayConfig.danmakuOpacity * 100).roundToInt()}%",
                    value = displayConfig.danmakuOpacity,
                    valueRange = 0.10f..1.0f,
                    onValueChange = { raw ->
                        val snapped = (raw * 20f).roundToInt() / 20f
                        onUpdateDisplayConfig(displayConfig.copy(danmakuOpacity = snapped.coerceIn(0.10f, 1.0f)))
                    }
                )

                // Font scale slider
                DanmakuPinkSlider(
                    title = "弹幕字号",
                    valueLabel = "${(displayConfig.danmakuFontScale * 100).roundToInt()}%",
                    value = displayConfig.danmakuFontScale,
                    valueRange = 0.60f..1.50f,
                    onValueChange = { raw ->
                        val snapped = (raw * 20f).roundToInt() / 20f
                        onUpdateDisplayConfig(displayConfig.copy(danmakuFontScale = snapped.coerceIn(0.60f, 1.50f)))
                    }
                )

                // Danmaku scroll speed slider (0.5x ~ 2.0x)
                DanmakuPinkSlider(
                    title = "弹幕速度",
                    valueLabel = String.format(Locale.US, "%.1fx", displayConfig.danmakuSpeedScale),
                    value = displayConfig.danmakuSpeedScale,
                    valueRange = 0.50f..2.00f,
                    onValueChange = { raw ->
                        val snapped = (raw * 10f).roundToInt() / 10f
                        onUpdateDisplayConfig(displayConfig.copy(danmakuSpeedScale = snapped.coerceIn(0.50f, 2.00f)))
                    }
                )

                // Display area selector
                Text(
                    text = "显示区域",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val areas = listOf(25 to "1/4屏", 50 to "半屏", 75 to "3/4屏", 100 to "满屏")
                    areas.forEach { (pct, label) ->
                        val selected = displayConfig.danmakuAreaPercent == pct
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) BiliPink.copy(alpha = 0.28f) else Color(0x18FFFFFF),
                            border = if (selected) BorderStroke(1.dp, BiliPink) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onUpdateDisplayConfig(displayConfig.copy(danmakuAreaPercent = pct))
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    color = if (selected) BiliPink else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                // Anti-subtitle-overlap toggle
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0x16FFFFFF),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 11.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "智能防挡字幕",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "避让底部字幕区，减少弹幕遮挡",
                                color = Color.White.copy(alpha = 0.58f),
                                fontSize = 10.sp
                            )
                        }
                        Switch(
                            checked = displayConfig.danmakuAvoidSubtitle,
                            onCheckedChange = { enabled ->
                                onUpdateDisplayConfig(displayConfig.copy(danmakuAvoidSubtitle = enabled))
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = BiliCyan,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0x44FFFFFF)
                            )
                        )
                    }
                }

                HorizontalDivider(color = Color(0x24FFFFFF))

                Text(
                    text = "按类型屏蔽",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DanmakuFilterChip(
                        label = "屏蔽滚动",
                        active = displayConfig.danmakuBlockScroll,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onUpdateDisplayConfig(displayConfig.copy(danmakuBlockScroll = !displayConfig.danmakuBlockScroll))
                        }
                    )
                    DanmakuFilterChip(
                        label = "屏蔽顶部",
                        active = displayConfig.danmakuBlockTop,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onUpdateDisplayConfig(displayConfig.copy(danmakuBlockTop = !displayConfig.danmakuBlockTop))
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DanmakuFilterChip(
                        label = "屏蔽底部",
                        active = displayConfig.danmakuBlockBottom,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onUpdateDisplayConfig(displayConfig.copy(danmakuBlockBottom = !displayConfig.danmakuBlockBottom))
                        }
                    )
                    DanmakuFilterChip(
                        label = "屏蔽彩色",
                        active = displayConfig.danmakuBlockColor,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onUpdateDisplayConfig(displayConfig.copy(danmakuBlockColor = !displayConfig.danmakuBlockColor))
                        }
                    )
                }

                HorizontalDivider(color = Color(0x24FFFFFF))

                // 1) Bilibili Account Cloud Blocked Keywords
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "B 站账号屏蔽词 (${cloudTextRules.size})",
                        color = BiliCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (isLoggedIn) {
                        Text(
                            text = if (cloudDanmakuLoading) "同步中..." else "刷新",
                            color = BiliCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(enabled = !cloudDanmakuLoading, onClick = onRefreshCloudRules)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (!isLoggedIn) {
                    Text(
                        text = "登录 B 站账号后可同步查看并增删账号云端屏蔽词。",
                        color = Color.White.copy(alpha = 0.56f),
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                } else {
                    if (!cloudDanmakuStatus.isNullOrBlank()) {
                        Text(
                            text = cloudDanmakuStatus,
                            color = BiliPink,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    } else if (cloudTextRules.isEmpty() && !cloudDanmakuLoading) {
                        Text(
                            text = if (cloudUserRuleCount > 0) {
                                "暂无云端关键词（已屏蔽 $cloudUserRuleCount 位用户）"
                            } else {
                                "当前账号暂无云端屏蔽词"
                            },
                            color = Color.White.copy(alpha = 0.56f),
                            fontSize = 11.sp
                        )
                    }

                    if (cloudTextRules.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            cloudTextRules.forEach { rule ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = BiliCyan.copy(alpha = 0.20f),
                                    border = BorderStroke(1.dp, BiliCyan.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = !cloudDanmakuLoading) {
                                            onDeleteCloudRule(rule)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = rule.displayText,
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 180.dp)
                                        )
                                        Text(
                                            text = "×",
                                            color = BiliCyan,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        if (cloudUserRuleCount > 0) {
                            Text(
                                text = "另含 $cloudUserRuleCount 条账号屏蔽用户规则",
                                color = Color.White.copy(alpha = 0.52f),
                                fontSize = 10.sp
                            )
                        }
                    }

                    // Target selector: sync to Bilibili cloud vs local-only
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = if (saveToCloud) BiliCyan.copy(alpha = 0.25f) else Color(0x18FFFFFF),
                            border = if (saveToCloud) BorderStroke(1.dp, BiliCyan) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .clickable { saveToCloud = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "同步至 B 站账号",
                                    color = if (saveToCloud) BiliCyan else Color.White.copy(alpha = 0.72f),
                                    fontSize = 11.sp,
                                    fontWeight = if (saveToCloud) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = if (!saveToCloud) BiliPink.copy(alpha = 0.25f) else Color(0x18FFFFFF),
                            border = if (!saveToCloud) BorderStroke(1.dp, BiliPink) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .clickable { saveToCloud = false }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "仅存本机",
                                    color = if (!saveToCloud) BiliPink else Color.White.copy(alpha = 0.72f),
                                    fontSize = 11.sp,
                                    fontWeight = if (!saveToCloud) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                // Shared input row for cloud or local keyword addition
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = Color(0x20FFFFFF),
                        border = BorderStroke(1.dp, Color(0x30FFFFFF)),
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (keywordDraft.isEmpty()) {
                                Text(
                                    text = if (isLoggedIn && saveToCloud) "输入屏蔽词（同步到账号）" else "输入屏蔽词或 /正则/",
                                    color = Color.White.copy(alpha = 0.45f),
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                            BasicTextField(
                                value = keywordDraft,
                                onValueChange = { keywordDraft = it },
                                singleLine = true,
                                textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                                cursorBrush = SolidColor(if (isLoggedIn && saveToCloud) BiliCyan else BiliPink),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { submitKeywordDraft() }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (isLoggedIn && saveToCloud) BiliCyan else BiliPink,
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(enabled = !cloudDanmakuLoading) { submitKeywordDraft() }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "添加",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // 2) Local Additional Blocked Keywords
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "本机追加屏蔽词 (${displayConfig.danmakuBlockKeywords.size})",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (displayConfig.danmakuBlockKeywords.isNotEmpty()) {
                            Text(
                                text = "清空",
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        onUpdateDisplayConfig(displayConfig.copy(danmakuBlockKeywords = emptyList()))
                                    }
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Switch(
                        checked = displayConfig.danmakuBlockKeywordsEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateDisplayConfig(displayConfig.copy(danmakuBlockKeywordsEnabled = enabled))
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = BiliPink,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color(0x44FFFFFF)
                        )
                    )
                }

                if (displayConfig.danmakuBlockKeywords.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        displayConfig.danmakuBlockKeywords.forEach { kw ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (displayConfig.danmakuBlockKeywordsEnabled) {
                                    BiliPink.copy(alpha = 0.22f)
                                } else {
                                    Color(0x18FFFFFF)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (displayConfig.danmakuBlockKeywordsEnabled) {
                                        BiliPink.copy(alpha = 0.65f)
                                    } else {
                                        Color(0x28FFFFFF)
                                    }
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onUpdateDisplayConfig(
                                            displayConfig.copy(
                                                danmakuBlockKeywords = displayConfig.danmakuBlockKeywords.filterNot { it == kw }
                                            )
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = kw,
                                        color = if (displayConfig.danmakuBlockKeywordsEnabled) Color.White else Color.White.copy(alpha = 0.55f),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 180.dp)
                                    )
                                    Text(
                                        text = "×",
                                        color = if (displayConfig.danmakuBlockKeywordsEnabled) BiliPink else Color.White.copy(alpha = 0.5f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "支持逗号批量添加或 /正则/；点标签即可删除。",
                    color = Color.White.copy(alpha = 0.52f),
                    fontSize = 10.sp,
                    lineHeight = 14.sp
                )
            }
        }
    }
}

@Composable
private fun DanmakuPinkSlider(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            Text(text = valueLabel, color = BiliPink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = BiliPink,
                activeTrackColor = BiliPink,
                inactiveTrackColor = Color(0x38FFFFFF)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
        )
    }
}

@Composable
private fun DanmakuFilterChip(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (active) BiliPink.copy(alpha = 0.28f) else Color(0x18FFFFFF),
        border = if (active) BorderStroke(1.dp, BiliPink) else null,
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (active) BiliPink else Color.White,
                fontSize = 12.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun PlayerTopPill(
    text: String,
    accent: Boolean,
    cyanAccent: Boolean = false,
    onClick: () -> Unit
) {
    val bg = when {
        accent -> BiliPink.copy(alpha = 0.28f)
        cyanAccent -> BiliCyan.copy(alpha = 0.24f)
        else -> Color(0x36FFFFFF)
    }
    val fg = when {
        accent -> BiliPink
        cyanAccent -> BiliCyan
        else -> Color.White
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = when {
            accent -> BorderStroke(1.dp, BiliPink.copy(alpha = 0.7f))
            cyanAccent -> BorderStroke(1.dp, BiliCyan.copy(alpha = 0.65f))
            else -> null
        },
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 11.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = fg,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FullscreenStatusPill() {
    val context = LocalContext.current
    var clockText by remember { mutableStateOf("") }
    var batteryPct by remember { mutableIntStateOf(-1) }
    var isCharging by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            clockText = fmt.format(Date())
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (intent != null) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                if (level >= 0) {
                    batteryPct = (level * 100 / scale).coerceIn(0, 100)
                }
                isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            }
            delay(15_000)
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        if (batteryPct >= 0) {
            val fillColor = when {
                isCharging -> Color(0xFF3DDC84)
                batteryPct <= 15 -> Color(0xFFFF5252)
                else -> Color.White.copy(alpha = 0.88f)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Canvas(modifier = Modifier.size(width = 18.dp, height = 10.dp)) {
                    val bodyW = size.width - 2.5.dp.toPx()
                    val strokeW = 1.dp.toPx()
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.72f),
                        topLeft = Offset(0f, 0.5.dp.toPx()),
                        size = Size(bodyW, size.height - 1.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                        style = Stroke(width = strokeW)
                    )
                    // Battery cap
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.72f),
                        topLeft = Offset(bodyW + 0.8.dp.toPx(), size.height * 0.28f),
                        size = Size(1.6.dp.toPx(), size.height * 0.44f),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                    )
                    // Charge level fill
                    val innerPad = 2.dp.toPx()
                    val availW = (bodyW - innerPad * 2f).coerceAtLeast(0f)
                    val fillW = availW * (batteryPct / 100f)
                    if (fillW > 0.5f) {
                        drawRoundRect(
                            color = fillColor,
                            topLeft = Offset(innerPad, innerPad),
                            size = Size(fillW, (size.height - innerPad * 2f).coerceAtLeast(1f)),
                            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                        )
                    }
                }
                Text(
                    text = if (isCharging) "⚡$batteryPct%" else "$batteryPct%",
                    color = fillColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        if (clockText.isNotEmpty()) {
            Text(
                text = clockText,
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun BiliResumePromptStrip(
    resumedSeconds: Double,
    onRestart: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xCC151822),
        border = BorderStroke(1.dp, Color(0x28FFFFFF))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                    .clickable(onClick = onDismiss)
                    .padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
            ) {
                Text(
                    text = "×",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(12.dp)
                    .background(Color(0x2EFFFFFF))
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                    .clickable(onClick = onRestart)
                    .padding(start = 9.dp, end = 11.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "已为您续播至 ${formatTime(resumedSeconds)}",
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "重头播放",
                    color = BiliPink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun BiliAnchorReturnStrip(
    anchorSeconds: Double,
    snapped: Boolean,
    onJump: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xCC151822),
        border = BorderStroke(
            1.dp,
            if (snapped) BiliCyan.copy(alpha = 0.8f) else Color(0x28FFFFFF)
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                    .clickable(onClick = onDismiss)
                    .padding(start = 10.dp, end = 8.dp, top = 5.dp, bottom = 5.dp)
            ) {
                Text(
                    text = "×",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(12.dp)
                    .background(Color(0x2EFFFFFF))
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                    .clickable(onClick = onJump)
                    .padding(start = 9.dp, end = 11.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (snapped) {
                        "已吸附至上次观看 ${formatTime(anchorSeconds)}"
                    } else {
                        "上次看到 ${formatTime(anchorSeconds)}"
                    },
                    color = if (snapped) BiliCyan else Color.White.copy(alpha = 0.92f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                if (!snapped) {
                    Text(
                        text = "跳转",
                        color = BiliPink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun BiliNativeSeekBar(
    progress: Float,
    buffered: Float,
    anchorFraction: Float?,
    chapterFractions: List<Float> = emptyList(),
    isDragging: Boolean,
    isSnappedToAnchor: Boolean,
    onScrubStart: (fraction: Float, snapped: Boolean) -> Unit,
    onScrubMove: (fraction: Float, snapped: Boolean) -> Unit,
    onScrubEnd: (fraction: Float, snapped: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestAnchor by rememberUpdatedState(anchorFraction)
    val latestOnScrubStart by rememberUpdatedState(onScrubStart)
    val latestOnScrubMove by rememberUpdatedState(onScrubMove)
    val latestOnScrubEnd by rememberUpdatedState(onScrubEnd)

    fun resolveFraction(x: Float, widthPx: Float, hPadPx: Float): Pair<Float, Boolean> {
        val span = (widthPx - hPadPx * 2f).coerceAtLeast(1f)
        val raw = ((x - hPadPx) / span).coerceIn(0f, 1f)
        val anchor = latestAnchor
        return if (anchor != null && abs(raw - anchor) <= 0.024f) {
            anchor to true
        } else {
            raw to false
        }
    }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                val hPadPx = 8.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val w = size.width.coerceAtLeast(1).toFloat()
                    var last = resolveFraction(down.position.x, w, hPadPx)
                    latestOnScrubStart(last.first, last.second)

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                            last = resolveFraction(change.position.x, w, hPadPx)
                            latestOnScrubMove(last.first, last.second)
                        }
                    } finally {
                        latestOnScrubEnd(last.first, last.second)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerY = size.height / 2f
            val hPad = 8.dp.toPx()
            val startX = hPad
            val endX = (size.width - hPad).coerceAtLeast(startX + 1f)
            val span = endX - startX
            val trackH = if (isDragging) 4.5.dp.toPx() else 3.dp.toPx()

            // Base track
            drawLine(
                color = Color(0x45FFFFFF),
                start = Offset(startX, centerY),
                end = Offset(endX, centerY),
                strokeWidth = trackH,
                cap = StrokeCap.Round
            )

            // Buffered track
            val bufX = startX + span * buffered.coerceIn(0f, 1f)
            if (bufX > startX) {
                drawLine(
                    color = Color(0x70FFFFFF),
                    start = Offset(startX, centerY),
                    end = Offset(bufX, centerY),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round
                )
            }

            // Played progress track
            val progX = startX + span * progress.coerceIn(0f, 1f)
            if (progX > startX) {
                drawLine(
                    color = BiliPink,
                    start = Offset(startX, centerY),
                    end = Offset(progX, centerY),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round
                )
            }

            // Bilibili-native chapter divider ticks along the seekbar
            if (chapterFractions.isNotEmpty()) {
                val tickHalfH = (trackH * 0.85f).coerceAtLeast(3.dp.toPx())
                val tickW = 1.8.dp.toPx()
                for (cf in chapterFractions) {
                    val cx = startX + span * cf.coerceIn(0.01f, 0.99f)
                    drawLine(
                        color = Color(0xE60B0D14),
                        start = Offset(cx, centerY - tickHalfH),
                        end = Offset(cx, centerY + tickHalfH),
                        strokeWidth = tickW,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Bilibili-native anchor dot marking previous watch position
            if (anchorFraction != null) {
                val anchorX = startX + span * anchorFraction.coerceIn(0f, 1f)
                drawCircle(
                    color = if (isSnappedToAnchor) BiliCyan.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.34f),
                    radius = if (isSnappedToAnchor) 7.5.dp.toPx() else 6.dp.toPx(),
                    center = Offset(anchorX, centerY)
                )
                drawCircle(
                    color = if (isSnappedToAnchor) BiliCyan else Color.White,
                    radius = if (isSnappedToAnchor) 4.5.dp.toPx() else 3.5.dp.toPx(),
                    center = Offset(anchorX, centerY)
                )
            }

            // Thumb
            val thumbR = if (isDragging) 7.5.dp.toPx() else 5.5.dp.toPx()
            drawCircle(
                color = Color.White,
                radius = thumbR,
                center = Offset(progX, centerY)
            )
            drawCircle(
                color = if (isSnappedToAnchor) BiliCyan else BiliPink,
                radius = thumbR,
                center = Offset(progX, centerY),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

@Composable
private fun MeterHudRow(
    icon: @Composable () -> Unit,
    label: String,
    fraction: Float,
    accent: Color
) {
    // Direct 1:1 finger-tracking bar (zero restarting-tween choppiness during 120Hz vertical drag)
    val clamped = fraction.coerceIn(0f, 1f)
    Row(
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        icon()
        Text(text = label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Box(
            modifier = Modifier
                .width(116.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0x38FFFFFF))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clamped)
                    .clip(RoundedCornerShape(3.dp))
                    .background(accent)
            )
        }
        Text(
            text = "${(clamped * 100).roundToInt()}%",
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.widthIn(min = 34.dp)
        )
    }
}

private fun formatTime(seconds: Double): String {
    if (!seconds.isFinite() || seconds <= 0.0) return "00:00"
    val total = seconds.toLong()
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}
