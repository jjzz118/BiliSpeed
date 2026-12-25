package com.bilispeed.app.ui

import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.bilispeed.app.BuildConfig
import com.bilispeed.app.data.SpeedPrefs
import com.bilispeed.app.ui.components.AnchoredPopPanel
import com.bilispeed.app.ui.components.BackIcon
import com.bilispeed.app.ui.components.BoltIcon
import com.bilispeed.app.ui.components.CloseIcon
import com.bilispeed.app.ui.components.HomeIcon
import com.bilispeed.app.ui.components.RefreshIcon
import com.bilispeed.app.ui.components.SearchIcon
import com.bilispeed.app.ui.components.SlidersIcon
import com.bilispeed.app.ui.components.UserIcon
import com.bilispeed.app.ui.theme.ActiveGreen
import com.bilispeed.app.ui.theme.BiliCyan
import com.bilispeed.app.ui.theme.BiliPink
import com.bilispeed.app.ui.theme.LocalBiliColors
import com.bilispeed.app.update.ReleaseInfo
import com.bilispeed.app.web.CloudDanmakuRule
import com.bilispeed.app.web.MediaPlaybackState
import com.bilispeed.app.web.PlayerDisplayConfig
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@Immutable
sealed class UpdateUiState {
    data object Idle : UpdateUiState()
    data object Checking : UpdateUiState()
    data class UpToDate(val version: String) : UpdateUiState()
    data class Available(val release: ReleaseInfo) : UpdateUiState()
    data class Downloading(
        val release: ReleaseInfo,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long = 0L,
        val activeHost: String = "",
        val statusHint: String = ""
    ) : UpdateUiState()
    data class ReadyToInstall(
        val release: ReleaseInfo,
        val apkFile: File,
        val needsInstallPermission: Boolean
    ) : UpdateUiState()
    data class Error(val message: String, val release: ReleaseInfo? = null) : UpdateUiState()
}

@Immutable
data class PlayerUiState(
    val currentUrl: String = "",
    val pageTitle: String = "哔哩极速播",
    val loadProgress: Int = 100,
    val canGoBack: Boolean = false,
    val targetSpeed: Float = SpeedPrefs.DEFAULT_SPEED,
    val boostSpeed: Float = SpeedPrefs.DEFAULT_BOOST_SPEED,
    val longPressBoostEnabled: Boolean = true,
    val lockSpeed: Boolean = true,
    val desktopMode: Boolean = true,
    val blockAppPrompts: Boolean = true,
    val preservePitch: Boolean = true,
    val keepScreenOn: Boolean = true,
    val autoDetectClipboard: Boolean = true,
    val zoneDoubleTapSeek: Boolean = false,
    val autoNextEpisode: Boolean = true,
    val rememberPlaybackProgress: Boolean = true,
    val backgroundAudioEnabled: Boolean = false,
    val themeMode: Int = SpeedPrefs.THEME_SYSTEM,
    val fullscreenBadgeMode: Int = SpeedPrefs.BADGE_AUTO_EDGE,
    val displayConfig: PlayerDisplayConfig = PlayerDisplayConfig(),
    val updateSource: String = "",
    val downloadProxyPrefix: String = "",
    val autoCheckUpdate: Boolean = true,
    val updateState: UpdateUiState = UpdateUiState.Idle,
    val showUpdateDialog: Boolean = false,
    val isLoggedIn: Boolean = false,
    val clipboardHintUrl: String? = null,
    val isFullscreen: Boolean = false,
    val isPortraitFullscreen: Boolean = false,
    val fullscreenView: View? = null,
    val immersiveMode: Boolean = false,
    val resumePromptSec: Double? = null,
    val webCacheSizeText: String = "",
    val cacheClearNotice: String? = null,
    val cloudDanmakuRules: List<CloudDanmakuRule> = emptyList(),
    val cloudDanmakuLoading: Boolean = false,
    val cloudDanmakuStatus: String? = null
)

private val SmoothEaseOut = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
private val SmoothEaseIn = CubicBezierEasing(0.36f, 0.0f, 0.72f, 1.0f)

@Composable
fun BiliSpeedScreen(
    uiState: PlayerUiState,
    mediaStateProvider: () -> MediaPlaybackState,
    webView: WebView,
    onNavigateBack: () -> Unit,
    onNavigateHome: () -> Unit,
    onReload: () -> Unit,
    onLoadInput: (String) -> Unit,
    onReadClipboardText: () -> String?,
    onSelectSpeed: (Float) -> Unit,
    onToggleLongPressBoost: (Boolean) -> Unit,
    onBoostSpeedChange: (Float) -> Unit,
    onSeekDelta: (Float) -> Unit,
    onSeekTo: (Double) -> Unit,
    onTogglePlay: () -> Unit,
    onExitFullscreen: () -> Unit,
    onToggleFullscreenOrientation: () -> Unit,
    onRestartFromZero: () -> Unit,
    onDismissResumePrompt: () -> Unit,
    onLongPressBoostOverride: (Boolean) -> Unit,
    onToggleDanmaku: (Boolean) -> Unit,
    onSelectQuality: (Int) -> Unit,
    onSelectSubtitle: (Int) -> Unit,
    onUpdateDisplayConfig: (PlayerDisplayConfig) -> Unit,
    onRefreshCloudDanmakuRules: () -> Unit,
    onAddCloudDanmakuRules: (String) -> Unit,
    onDeleteCloudDanmakuRule: (CloudDanmakuRule) -> Unit,
    onFsControlsVisibleChange: (Boolean) -> Unit,
    onSelectEpisode: (Int) -> Unit,
    onNextEpisode: () -> Unit,
    getBrightness: () -> Float,
    setBrightness: (Float) -> Unit,
    getVolume: () -> Float,
    setVolume: (Float) -> Unit,
    onToggleImmersiveMode: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onThemeModeChange: (Int) -> Unit,
    onToggleLockSpeed: (Boolean) -> Unit,
    onToggleBlockAppPrompts: (Boolean) -> Unit,
    onTogglePreservePitch: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleAutoClipboard: (Boolean) -> Unit,
    onToggleZoneDoubleTapSeek: (Boolean) -> Unit,
    onToggleAutoNextEpisode: (Boolean) -> Unit,
    onToggleRememberPlayback: (Boolean) -> Unit,
    onToggleBackgroundAudio: (Boolean) -> Unit,
    onRefreshCacheSize: () -> Unit,
    onClearWebCache: () -> Unit,
    onAcceptClipboardUrl: () -> Unit,
    onDismissClipboardUrl: () -> Unit,
    onUpdateSourceChange: (String) -> Unit,
    onDownloadProxyChange: (String) -> Unit,
    onToggleAutoCheckUpdate: (Boolean) -> Unit,
    onCheckUpdateNow: () -> Unit,
    onStartDownloadUpdate: (ReleaseInfo) -> Unit,
    onCancelDownloadUpdate: () -> Unit,
    onOpenBrowserDownload: (ReleaseInfo) -> Unit,
    onInstallDownloadedApk: () -> Unit,
    onOpenInstallPermissionSettings: () -> Unit,
    onDismissUpdateDialog: () -> Unit,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit
) {
    val colors = LocalBiliColors.current
    var showUrlDialog by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgDeep)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            AnimatedVisibility(
                visible = !uiState.immersiveMode,
                enter = expandVertically(
                    animationSpec = tween(220, easing = SmoothEaseOut)
                ) + fadeIn(tween(180, easing = SmoothEaseOut)),
                exit = shrinkVertically(
                    animationSpec = tween(170, easing = SmoothEaseIn)
                ) + fadeOut(tween(140, easing = SmoothEaseIn))
            ) {
                TopCinemaBar(
                    title = uiState.pageTitle.ifBlank { uiState.currentUrl },
                    canGoBack = uiState.canGoBack,
                    isLoggedIn = uiState.isLoggedIn,
                    onBack = onNavigateBack,
                    onHome = onNavigateHome,
                    onReload = onReload,
                    onOpenUrlDialog = { showUrlDialog = true },
                    onClickAccount = {
                        if (uiState.isLoggedIn) {
                            onRefreshCacheSize()
                            if (uiState.cloudDanmakuRules.isEmpty()) onRefreshCloudDanmakuRules()
                            showSettingsSheet = true
                        } else {
                            onOpenLogin()
                        }
                    },
                    onOpenSettings = {
                        onRefreshCacheSize()
                        if (uiState.isLoggedIn && uiState.cloudDanmakuRules.isEmpty()) onRefreshCloudDanmakuRules()
                        showSettingsSheet = true
                    }
                )
            }

            // Smooth animated loading bar that fades out gently when complete
            val smoothProgress by animateFloatAsState(
                targetValue = (uiState.loadProgress / 100f).coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                label = "pageLoadProgress"
            )
            AnimatedVisibility(
                visible = uiState.loadProgress in 1..99,
                enter = fadeIn(tween(120)),
                exit = fadeOut(tween(280))
            ) {
                LinearProgressIndicator(
                    progress = { smoothProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = BiliPink,
                    trackColor = colors.bgCard
                )
            }

            AnimatedVisibility(
                visible = uiState.clipboardHintUrl != null && !uiState.immersiveMode,
                enter = expandVertically(tween(200, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(160, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
            ) {
                uiState.clipboardHintUrl?.let { hintUrl ->
                    ClipboardSuggestionBanner(
                        url = hintUrl,
                        speed = uiState.targetSpeed,
                        onPlay = onAcceptClipboardUrl,
                        onDismiss = onDismissClipboardUrl
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AndroidView(
                    factory = {
                        (webView.parent as? ViewGroup)?.removeView(webView)
                        webView
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Portrait cross-session resume toast (bottom-left)
                androidx.compose.animation.AnimatedVisibility(
                    visible = !uiState.isFullscreen && uiState.resumePromptSec != null,
                    enter = fadeIn(tween(180, easing = SmoothEaseOut)),
                    exit = fadeOut(tween(150, easing = SmoothEaseIn)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, bottom = if (uiState.immersiveMode) 56.dp else 14.dp)
                ) {
                    uiState.resumePromptSec?.let { sec ->
                        BiliResumePromptStrip(
                            resumedSeconds = sec,
                            onRestart = onRestartFromZero,
                            onDismiss = onDismissResumePrompt
                        )
                    }
                }

                // Conflict-free bottom-center restore capsule with crisp ease-out motion
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.immersiveMode && !uiState.isFullscreen,
                    enter = slideInVertically(
                        animationSpec = tween(220, easing = SmoothEaseOut)
                    ) { it / 3 } + fadeIn(tween(190, easing = SmoothEaseOut)),
                    exit = slideOutVertically(
                        animationSpec = tween(160, easing = SmoothEaseIn)
                    ) { it / 3 } + fadeOut(tween(140, easing = SmoothEaseIn)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xB811141C),
                            border = BorderStroke(1.dp, BiliPink.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .bounceClickable { showSpeedSheet = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                BoltIcon(color = BiliPink, size = 12.dp)
                                AnimatedSpeedLabel(
                                    text = "${formatSpeed(uiState.targetSpeed)} ▾",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xB811141C),
                            border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .bounceClickable(onClick = onToggleImmersiveMode)
                        ) {
                            Text(
                                text = "展开工具栏",
                                color = Color.White.copy(alpha = 0.94f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !uiState.immersiveMode,
                enter = expandVertically(
                    animationSpec = tween(220, easing = SmoothEaseOut)
                ) + fadeIn(tween(180, easing = SmoothEaseOut)),
                exit = shrinkVertically(
                    animationSpec = tween(170, easing = SmoothEaseIn)
                ) + fadeOut(tween(140, easing = SmoothEaseIn))
            ) {
                BottomCinemaDock(
                    targetSpeed = uiState.targetSpeed,
                    mediaStateProvider = mediaStateProvider,
                    onSelectSpeed = onSelectSpeed,
                    onOpenSpeedSheet = { showSpeedSheet = true },
                    onToggleImmersiveMode = onToggleImmersiveMode
                )
            }
        }

        // Custom Native Fullscreen Player (completely replaces Bilibili's desktop fullscreen UI)
        if (uiState.isFullscreen && uiState.fullscreenView != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = { context ->
                        FrameLayout(context).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { container ->
                        val target = uiState.fullscreenView
                        if (container.childCount == 0 || container.getChildAt(0) != target) {
                            container.removeAllViews()
                            (target.parent as? ViewGroup)?.removeView(target)
                            container.addView(
                                target,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                FullscreenOverlayHost(
                    uiState = uiState,
                    mediaStateProvider = mediaStateProvider,
                    getBrightness = getBrightness,
                    setBrightness = setBrightness,
                    getVolume = getVolume,
                    setVolume = setVolume,
                    onExitFullscreen = onExitFullscreen,
                    onToggleFullscreenOrientation = onToggleFullscreenOrientation,
                    onTogglePlay = onTogglePlay,
                    onSeekDelta = onSeekDelta,
                    onSeekTo = onSeekTo,
                    onRestartFromZero = onRestartFromZero,
                    onDismissResumePrompt = onDismissResumePrompt,
                    onSelectSpeed = onSelectSpeed,
                    onSelectBoostSpeed = onBoostSpeedChange,
                    onLongPressBoostChange = onLongPressBoostOverride,
                    onToggleDanmaku = onToggleDanmaku,
                    onSelectQuality = onSelectQuality,
                    onSelectSubtitle = onSelectSubtitle,
                    onUpdateDisplayConfig = onUpdateDisplayConfig,
                    onRefreshCloudDanmakuRules = onRefreshCloudDanmakuRules,
                    onAddCloudDanmakuRules = onAddCloudDanmakuRules,
                    onDeleteCloudDanmakuRule = onDeleteCloudDanmakuRule,
                    onControlsVisibleChange = onFsControlsVisibleChange,
                    onSelectEpisode = onSelectEpisode,
                    onNextEpisode = onNextEpisode
                )
            }
        }
        // Anchored Popover Panels ("指哪出哪"): zero full-screen sliding, zero first-frame jump
        AnchoredPopPanel(
            visible = showSpeedSheet,
            alignment = Alignment.BottomStart,
            transformOrigin = TransformOrigin(0.14f, 1.0f),
            enterDriftY = 8.dp,
            maxWidth = 390.dp,
            outerPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 56.dp, bottom = 54.dp),
            onDismissRequest = { showSpeedSheet = false }
        ) {
            SpeedControlSheetContent(
                uiState = uiState,
                mediaStateProvider = mediaStateProvider,
                onSelectSpeed = onSelectSpeed,
                onToggleLongPressBoost = onToggleLongPressBoost,
                onBoostSpeedChange = onBoostSpeedChange,
                onSeekDelta = onSeekDelta,
                onToggleImmersiveMode = {
                    showSpeedSheet = false
                    onToggleImmersiveMode()
                }
            )
        }

        AnchoredPopPanel(
            visible = showSettingsSheet,
            alignment = Alignment.TopEnd,
            transformOrigin = TransformOrigin(0.92f, 0.0f),
            enterDriftY = (-8).dp,
            maxWidth = 370.dp,
            outerPadding = PaddingValues(start = 14.dp, end = 10.dp, top = 54.dp, bottom = 28.dp),
            onDismissRequest = { showSettingsSheet = false }
        ) {
            SettingsSheetContent(
                uiState = uiState,
                onReload = {
                    showSettingsSheet = false
                    onReload()
                },
                onThemeModeChange = onThemeModeChange,
                onToggleDesktopMode = onToggleDesktopMode,
                onToggleLockSpeed = onToggleLockSpeed,
                onToggleLongPressBoost = onToggleLongPressBoost,
                onTogglePreservePitch = onTogglePreservePitch,
                onToggleBlockAppPrompts = onToggleBlockAppPrompts,
                onToggleAutoClipboard = onToggleAutoClipboard,
                onToggleKeepScreenOn = onToggleKeepScreenOn,
                onToggleZoneDoubleTapSeek = onToggleZoneDoubleTapSeek,
                onToggleAutoNextEpisode = onToggleAutoNextEpisode,
                onToggleRememberPlayback = onToggleRememberPlayback,
                onToggleBackgroundAudio = onToggleBackgroundAudio,
                onUpdateDisplayConfig = onUpdateDisplayConfig,
                onRefreshCloudDanmakuRules = onRefreshCloudDanmakuRules,
                onAddCloudDanmakuRules = onAddCloudDanmakuRules,
                onDeleteCloudDanmakuRule = onDeleteCloudDanmakuRule,
                onClearWebCache = onClearWebCache,
                onUpdateSourceChange = onUpdateSourceChange,
                onDownloadProxyChange = onDownloadProxyChange,
                onToggleAutoCheckUpdate = onToggleAutoCheckUpdate,
                onCheckUpdateNow = onCheckUpdateNow,
                onOpenLogin = {
                    showSettingsSheet = false
                    onOpenLogin()
                },
                onLogout = onLogout
            )
        }
    }

    if (showUrlDialog) {
        UrlInputDialog(
            initialUrl = uiState.currentUrl,
            onReadClipboard = onReadClipboardText,
            onDismiss = { showUrlDialog = false },
            onSubmit = { text ->
                showUrlDialog = false
                onLoadInput(text)
            }
        )
    }

    if (uiState.showUpdateDialog) {
        UpdateDialog(
            updateState = uiState.updateState,
            onStartDownload = onStartDownloadUpdate,
            onCancelDownload = onCancelDownloadUpdate,
            onOpenBrowserDownload = onOpenBrowserDownload,
            onInstallApk = onInstallDownloadedApk,
            onOpenPermissionSettings = onOpenInstallPermissionSettings,
            onDismiss = onDismissUpdateDialog
        )
    }
}

@Composable
private fun TopCinemaBar(
    title: String,
    canGoBack: Boolean,
    isLoggedIn: Boolean,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onReload: () -> Unit,
    onOpenUrlDialog: () -> Unit,
    onClickAccount: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalBiliColors.current
    Column(modifier = Modifier.background(colors.bgSurface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CircleIconButton(enabled = canGoBack, onClick = onBack) {
                BackIcon(
                    color = if (canGoBack) colors.textPrimary else colors.textSecondary.copy(alpha = 0.35f),
                    size = 18.dp
                )
            }

            CircleIconButton(onClick = onHome) {
                HomeIcon(color = colors.textPrimary, size = 17.dp)
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(18.dp)),
                color = colors.bgCard,
                border = BorderStroke(1.dp, colors.borderSubtle),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable(onClick = onOpenUrlDialog),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        SearchIcon(color = colors.textSecondary, size = 14.dp)
                        Text(
                            text = title.ifBlank { "搜索视频或粘贴 BV 号" },
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .bounceClickable(onClick = onReload),
                        contentAlignment = Alignment.Center
                    ) {
                        RefreshIcon(color = colors.textSecondary, size = 14.dp)
                    }
                }
            }

            Box {
                CircleIconButton(
                    containerColor = if (isLoggedIn) colors.greenSoft else colors.pinkSoft,
                    borderColor = if (isLoggedIn) ActiveGreen.copy(alpha = 0.5f) else BiliPink.copy(alpha = 0.6f),
                    onClick = onClickAccount
                ) {
                    UserIcon(
                        color = if (isLoggedIn) ActiveGreen else BiliPink,
                        size = 17.dp
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isLoggedIn) ActiveGreen else BiliPink)
                )
            }

            CircleIconButton(onClick = onOpenSettings) {
                SlidersIcon(color = colors.textPrimary, size = 17.dp)
            }
        }
        HorizontalDivider(color = colors.borderSubtle, thickness = 0.5.dp)
    }
}

@Composable
private fun FullscreenOverlayHost(
    uiState: PlayerUiState,
    mediaStateProvider: () -> MediaPlaybackState,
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
    onRefreshCloudDanmakuRules: () -> Unit,
    onAddCloudDanmakuRules: (String) -> Unit,
    onDeleteCloudDanmakuRule: (CloudDanmakuRule) -> Unit,
    onControlsVisibleChange: (Boolean) -> Unit,
    onSelectEpisode: (Int) -> Unit,
    onNextEpisode: () -> Unit
) {
    // Isolates 350ms mediaState recompositions inside fullscreen overlay only;
    // BiliSpeedScreen, TopCinemaBar, AndroidView, and MainActivity SideEffect never recompose on ticks.
    CustomFullscreenPlayerOverlay(
        title = uiState.pageTitle,
        currentUrl = uiState.currentUrl,
        mediaStateProvider = mediaStateProvider,
        targetSpeed = uiState.targetSpeed,
        boostSpeed = uiState.boostSpeed,
        longPressBoostEnabled = uiState.longPressBoostEnabled,
        zoneDoubleTapSeek = uiState.zoneDoubleTapSeek,
        autoNextEpisode = uiState.autoNextEpisode,
        isPortraitFullscreen = uiState.isPortraitFullscreen,
        isLoggedIn = uiState.isLoggedIn,
        cloudDanmakuRules = uiState.cloudDanmakuRules,
        cloudDanmakuLoading = uiState.cloudDanmakuLoading,
        cloudDanmakuStatus = uiState.cloudDanmakuStatus,
        resumePromptSec = uiState.resumePromptSec,
        displayConfig = uiState.displayConfig,
        getBrightness = getBrightness,
        setBrightness = setBrightness,
        getVolume = getVolume,
        setVolume = setVolume,
        onExitFullscreen = onExitFullscreen,
        onToggleFullscreenOrientation = onToggleFullscreenOrientation,
        onTogglePlay = onTogglePlay,
        onSeekDelta = onSeekDelta,
        onSeekTo = onSeekTo,
        onRestartFromZero = onRestartFromZero,
        onDismissResumePrompt = onDismissResumePrompt,
        onSelectSpeed = onSelectSpeed,
        onSelectBoostSpeed = onSelectBoostSpeed,
        onLongPressBoostChange = onLongPressBoostChange,
        onToggleDanmaku = onToggleDanmaku,
        onSelectQuality = onSelectQuality,
        onSelectSubtitle = onSelectSubtitle,
        onUpdateDisplayConfig = onUpdateDisplayConfig,
        onRefreshCloudDanmakuRules = onRefreshCloudDanmakuRules,
        onAddCloudDanmakuRules = onAddCloudDanmakuRules,
        onDeleteCloudDanmakuRule = onDeleteCloudDanmakuRule,
        onControlsVisibleChange = onControlsVisibleChange,
        onSelectEpisode = onSelectEpisode,
        onNextEpisode = onNextEpisode
    )
}

@Composable
private fun BottomCinemaDock(
    targetSpeed: Float,
    mediaStateProvider: () -> MediaPlaybackState,
    onSelectSpeed: (Float) -> Unit,
    onOpenSpeedSheet: () -> Unit,
    onToggleImmersiveMode: () -> Unit
) {
    val colors = LocalBiliColors.current
    Surface(
        color = colors.bgSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            HorizontalDivider(color = colors.borderSubtle, thickness = 0.5.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LiveDockSpeedBadge(
                    targetSpeed = targetSpeed,
                    mediaStateProvider = mediaStateProvider,
                    onClick = onOpenSpeedSheet
                )

                // Scrollable quick speed chips with subtle haptic feedback
                val haptic = LocalHapticFeedback.current
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val dockPresets = listOf(1.0f, 1.5f, 2.0f, 2.5f, 3.0f, 3.5f, 4.0f)
                    dockPresets.forEach { speed ->
                        val selected = kotlin.math.abs(targetSpeed - speed) < 0.03f
                        SpeedPill(
                            label = formatSpeed(speed),
                            selected = selected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectSpeed(speed)
                            }
                        )
                    }
                }

                // Clear labeled Immersive Mode toggle with spring press feedback
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.bgCard,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .bounceClickable(onClick = onToggleImmersiveMode)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "沉浸",
                            color = colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveDockSpeedBadge(
    targetSpeed: Float,
    mediaStateProvider: () -> MediaPlaybackState,
    onClick: () -> Unit
) {
    val colors = LocalBiliColors.current
    // Only recomposes when hasVideo or actualSpeed changes — zero recompositions on 350ms playback time ticks
    val badgeStatus by remember(mediaStateProvider) {
        derivedStateOf {
            val m = mediaStateProvider()
            m.hasVideo to m.actualSpeed
        }
    }
    val hasVideo = badgeStatus.first
    val actualSpeed = badgeStatus.second

    val badgeBg by animateColorAsState(
        targetValue = if (hasVideo) colors.pinkSoft else colors.bgCard,
        animationSpec = tween(220),
        label = "badgeBg"
    )
    val badgeBorder by animateColorAsState(
        targetValue = if (hasVideo) BiliPink.copy(alpha = 0.65f) else colors.borderSubtle,
        animationSpec = tween(220),
        label = "badgeBorder"
    )
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = badgeBg,
        border = BorderStroke(1.dp, badgeBorder),
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(12.dp))
            .bounceClickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val dotColor by animateColorAsState(
                targetValue = if (hasVideo) ActiveGreen else colors.textSecondary.copy(alpha = 0.45f),
                animationSpec = tween(250),
                label = "dotColor"
            )
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            AnimatedSpeedLabel(
                text = "${formatSpeed(if (hasVideo) actualSpeed else targetSpeed)} ▾",
                color = if (hasVideo) BiliPink else colors.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SpeedControlSheetContent(
    uiState: PlayerUiState,
    mediaStateProvider: () -> MediaPlaybackState,
    onSelectSpeed: (Float) -> Unit,
    onToggleLongPressBoost: (Boolean) -> Unit,
    onBoostSpeedChange: (Float) -> Unit,
    onSeekDelta: (Float) -> Unit,
    onToggleImmersiveMode: () -> Unit
) {
    val colors = LocalBiliColors.current
    val liveStatus by remember(mediaStateProvider) {
        derivedStateOf {
            val m = mediaStateProvider()
            m.hasVideo to m.actualSpeed
        }
    }
    val hasVideo = liveStatus.first
    val actualSpeed = liveStatus.second
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (hasVideo) ActiveGreen else colors.textSecondary.copy(alpha = 0.45f))
                )
                Text(
                    text = if (hasVideo) {
                        "倍速控制 · 当前 ${formatSpeed(actualSpeed)}"
                    } else {
                        "倍速控制 · 目标 ${formatSpeed(uiState.targetSpeed)}"
                    },
                    color = colors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallGlassChip("-10s") { onSeekDelta(-10f) }
                SmallGlassChip("+10s") { onSeekDelta(10f) }
            }
        }

        // Card 1: Regular Playback Speed
        SheetCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("常规播放倍速", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallGlassChip("-0.1x") {
                        onSelectSpeed((uiState.targetSpeed - 0.1f).coerceAtLeast(SpeedPrefs.MIN_SPEED))
                    }
                    SmallGlassChip("+0.1x") {
                        onSelectSpeed((uiState.targetSpeed + 0.1f).coerceAtMost(SpeedPrefs.MAX_SPEED))
                    }
                    SmallGlassChip("1.0x") { onSelectSpeed(1.0f) }
                }
            }

            val rows = SpeedPrefs.PRESET_SPEEDS.chunked(4)
            rows.forEach { rowSpeeds ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowSpeeds.forEach { speed ->
                        val selected = kotlin.math.abs(uiState.targetSpeed - speed) < 0.03f
                        SpeedPill(
                            label = formatSpeed(speed),
                            selected = selected,
                            onClick = { onSelectSpeed(speed) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Slider(
                value = uiState.targetSpeed,
                onValueChange = { raw ->
                    val snapped = (raw * 20f).roundToInt() / 20f
                    onSelectSpeed(snapped)
                },
                valueRange = 0.5f..8.0f,
                colors = SliderDefaults.colors(
                    thumbColor = BiliPink,
                    activeTrackColor = BiliPink,
                    inactiveTrackColor = colors.bgElevated
                )
            )
            if (uiState.targetSpeed > 4.0f) {
                Text(
                    text = "提示：部分手机系统 WebView 超过 4.0x 时可能自动静音，4.0x 内有声最稳。",
                    color = colors.textSecondary,
                    fontSize = 11.sp
                )
            }
        }

        // Card 2: Immersive Screen Long-Press Boost Speed
        SheetCard {
            SettingSwitchRow(
                title = "长按视频画面加速（沉浸无弹窗）",
                subtitle = "按住视频任意区域约 0.3 秒临时加速，松手恢复原倍速",
                checked = uiState.longPressBoostEnabled,
                onCheckedChange = onToggleLongPressBoost
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("长按目标倍速", color = colors.textSecondary, fontSize = 13.sp)
                Text(
                    text = formatSpeed(uiState.boostSpeed),
                    color = BiliCyan,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SpeedPrefs.BOOST_PRESET_SPEEDS.forEach { speed ->
                    val selected = kotlin.math.abs(uiState.boostSpeed - speed) < 0.03f
                    SpeedPill(
                        label = formatSpeed(speed),
                        selected = selected,
                        activeColor = BiliCyan,
                        onClick = { onBoostSpeedChange(speed) }
                    )
                }
            }

            Slider(
                value = uiState.boostSpeed,
                onValueChange = { raw ->
                    val snapped = (raw * 4f).roundToInt() / 4f
                    onBoostSpeedChange(snapped)
                },
                valueRange = 1.5f..8.0f,
                colors = SliderDefaults.colors(
                    thumbColor = BiliCyan,
                    activeTrackColor = BiliCyan,
                    inactiveTrackColor = colors.bgElevated
                )
            )
        }

        // Clear, labeled immersive chrome toggle (replaces the unlabeled mystery square!)
        OutlinedButton(
            onClick = onToggleImmersiveMode,
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (uiState.immersiveMode) "展开上下工具栏" else "收起上下栏（进入沉浸模式，点底部居中胶囊恢复）",
                color = colors.textPrimary,
                fontSize = 12.sp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsSheetContent(
    uiState: PlayerUiState,
    onReload: () -> Unit,
    onThemeModeChange: (Int) -> Unit,
    onToggleDesktopMode: () -> Unit,
    onToggleLockSpeed: (Boolean) -> Unit,
    onToggleLongPressBoost: (Boolean) -> Unit,
    onTogglePreservePitch: (Boolean) -> Unit,
    onToggleBlockAppPrompts: (Boolean) -> Unit,
    onToggleAutoClipboard: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleZoneDoubleTapSeek: (Boolean) -> Unit,
    onToggleAutoNextEpisode: (Boolean) -> Unit,
    onToggleRememberPlayback: (Boolean) -> Unit,
    onToggleBackgroundAudio: (Boolean) -> Unit,
    onUpdateDisplayConfig: (PlayerDisplayConfig) -> Unit,
    onRefreshCloudDanmakuRules: () -> Unit,
    onAddCloudDanmakuRules: (String) -> Unit,
    onDeleteCloudDanmakuRule: (CloudDanmakuRule) -> Unit,
    onClearWebCache: () -> Unit,
    onUpdateSourceChange: (String) -> Unit,
    onDownloadProxyChange: (String) -> Unit,
    onToggleAutoCheckUpdate: (Boolean) -> Unit,
    onCheckUpdateNow: () -> Unit,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit
) {
    val colors = LocalBiliColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "设置与工具",
                color = colors.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.bgCard,
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Card 1: Bilibili Account
        SheetCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (uiState.isLoggedIn) colors.greenSoft else colors.pinkSoft),
                    contentAlignment = Alignment.Center
                ) {
                    UserIcon(color = if (uiState.isLoggedIn) ActiveGreen else BiliPink, size = 19.dp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (uiState.isLoggedIn) "B 站账号已登录" else "未登录 B 站账号",
                        color = if (uiState.isLoggedIn) ActiveGreen else colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (uiState.isLoggedIn) {
                            "已持久化登录态，桌面版可选 1080P 高画质"
                        } else {
                            "未登录最高限 360P/480P，建议登录一次解锁 1080P"
                        },
                        color = colors.textSecondary,
                        fontSize = 11.sp
                    )
                }
                if (uiState.isLoggedIn) {
                    OutlinedButton(
                        onClick = onLogout,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("退出", color = colors.textSecondary, fontSize = 12.sp)
                    }
                } else {
                    Button(
                        onClick = onOpenLogin,
                        colors = ButtonDefaults.buttonColors(containerColor = BiliPink),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("去登录", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Card 2: Appearance Theme
        SheetCard {
            Text("外观主题", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SegmentedModeButton(
                    label = "跟随系统",
                    selected = uiState.themeMode == SpeedPrefs.THEME_SYSTEM,
                    onClick = { onThemeModeChange(SpeedPrefs.THEME_SYSTEM) },
                    modifier = Modifier.weight(1f)
                )
                SegmentedModeButton(
                    label = "浅色",
                    selected = uiState.themeMode == SpeedPrefs.THEME_LIGHT,
                    onClick = { onThemeModeChange(SpeedPrefs.THEME_LIGHT) },
                    modifier = Modifier.weight(1f)
                )
                SegmentedModeButton(
                    label = "深色",
                    selected = uiState.themeMode == SpeedPrefs.THEME_DARK,
                    onClick = { onThemeModeChange(SpeedPrefs.THEME_DARK) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Card 3: Browser Mode & Refresh
        SheetCard {
            Text("网页浏览模式", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SegmentedModeButton(
                    label = "桌面版（推荐 1080P）",
                    selected = uiState.desktopMode,
                    onClick = { if (!uiState.desktopMode) onToggleDesktopMode() },
                    modifier = Modifier.weight(1f)
                )
                SegmentedModeButton(
                    label = "移动版",
                    selected = !uiState.desktopMode,
                    onClick = { if (uiState.desktopMode) onToggleDesktopMode() },
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedButton(
                onClick = onReload,
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                RefreshIcon(color = colors.textPrimary, size = 15.dp)
                Spacer(modifier = Modifier.width(6.dp))
                Text("刷新当前页面", color = colors.textPrimary, fontSize = 13.sp)
            }
        }

        // Card 4: Playback Preferences
        SheetCard {
            SettingSwitchRow(
                title = "锁定播放倍速",
                subtitle = "切分 P、切画质或自动连播时保持倍速不被重置",
                checked = uiState.lockSpeed,
                onCheckedChange = onToggleLockSpeed
            )
            HorizontalDivider(color = colors.borderSubtle, thickness = 0.5.dp)
            SettingSwitchRow(
                title = "长按视频画面加速",
                subtitle = "当前长按倍速 ${formatSpeed(uiState.boostSpeed)}，沉浸无弹窗",
                checked = uiState.longPressBoostEnabled,
                onCheckedChange = onToggleLongPressBoost
            )
            HorizontalDivider(color = colors.borderSubtle, thickness = 0.5.dp)
            SettingSwitchRow(
                title = "保持人声原调",
                subtitle = "高倍速播放时不变成尖细音色",
                checked = uiState.preservePitch,
                onCheckedChange = onTogglePreservePitch
            )
            HorizontalDivider(color = colors.borderSubtle, thickness = 0.5.dp)
            SettingSwitchRow(
                title = "屏蔽「打开 App」弹窗",
                subtitle = "隐藏诱导跳转官方客户端的横幅和悬浮窗",
                checked = uiState.blockAppPrompts,
                onCheckedChange = onToggleBlockAppPrompts
            )
            HorizontalDivider(color = colors.borderSubtle, thickness = 0.5.dp)
            SettingSwitchRow(
                title = "剪贴板自动识别链接",
                subtitle = "复制官方 B 站分享链接切回后自动弹出播放条",
                checked = uiState.autoDetectClipboard,
                onCheckedChange = onToggleAutoClipboard
            )
            HorizontalDivider(color = colors.borderSubtle, thickness = 0.5.dp)
            SettingSwitchRow(
                title = "播放时屏幕常亮",
                subtitle = "防止看长视频期间手机自动锁屏",
                checked = uiState.keepScreenOn,
                onCheckedChange = onToggleKeepScreenOn
            )
            HorizontalDivider(color = colors.borderSubtle, thickness = 0.5.dp)
            SettingSwitchRow(
                title = "本地断点续播记忆",
                subtitle = "自动记住最近 50 个视频的观看进度，未登录也能续播",
                checked = uiState.rememberPlaybackProgress,
                onCheckedChange = onToggleRememberPlayback
            )
            HorizontalDivider(color = colors.borderSubtle, thickness = 0.5.dp)
            SettingSwitchRow(
                title = "播完自动播放下一集",
                subtitle = "多 P 与合集播完后 3 秒倒计时自动续播（可随时取消）",
                checked = uiState.autoNextEpisode,
                onCheckedChange = onToggleAutoNextEpisode
            )
            HorizontalDivider(color = colors.borderSubtle, thickness = 0.5.dp)
            SettingSwitchRow(
                title = "全屏分区双击快退 / 快进",
                subtitle = "开启后双击左侧 -10 秒、中间暂停、右侧 +10 秒",
                checked = uiState.zoneDoubleTapSeek,
                onCheckedChange = onToggleZoneDoubleTapSeek
            )
            HorizontalDivider(color = colors.borderSubtle, thickness = 0.5.dp)
            SettingSwitchRow(
                title = "退后台 / 锁屏继续播音频",
                subtitle = "切应用或息屏时保持高倍速音频播放，拔耳机/断蓝牙自动暂停",
                checked = uiState.backgroundAudioEnabled,
                onCheckedChange = onToggleBackgroundAudio
            )
        }

        // Card 4a: Danmaku Blocked Keywords Manager (Bilibili Account Cloud + Local)
        SheetCard {
            var keywordInput by remember { mutableStateOf("") }
            var saveToCloud by remember(uiState.isLoggedIn) { mutableStateOf(uiState.isLoggedIn) }
            val cfg = uiState.displayConfig
            val cloudTextRules = remember(uiState.cloudDanmakuRules) {
                uiState.cloudDanmakuRules.filter { it.isKeywordOrRegex }
            }
            val cloudUserRuleCount = remember(uiState.cloudDanmakuRules) {
                uiState.cloudDanmakuRules.count { it.isUserRule }
            }

            fun submitKeywords() {
                val parsed = SpeedPrefs.parseDanmakuKeywordsInput(keywordInput)
                if (parsed.isEmpty()) return
                if (uiState.isLoggedIn && saveToCloud) {
                    onAddCloudDanmakuRules(keywordInput)
                } else {
                    val merged = SpeedPrefs.sanitizeDanmakuKeywords(cfg.danmakuBlockKeywords + parsed)
                    onUpdateDisplayConfig(
                        cfg.copy(
                            danmakuBlockKeywordsEnabled = true,
                            danmakuBlockKeywords = merged
                        )
                    )
                }
                keywordInput = ""
            }

            // Bilibili Account Cloud Blocklist Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "B 站账号云端屏蔽词 (${cloudTextRules.size})",
                        color = BiliCyan,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = when {
                            !uiState.isLoggedIn -> "登录 B 站账号后可同步查看并管理账号屏蔽词"
                            uiState.cloudDanmakuLoading -> "正在同步 B 站账号屏蔽词..."
                            !uiState.cloudDanmakuStatus.isNullOrBlank() -> uiState.cloudDanmakuStatus
                            cloudUserRuleCount > 0 -> "已同步账号屏蔽词（另含 $cloudUserRuleCount 条屏蔽用户）"
                            cloudTextRules.isEmpty() -> "当前 B 站账号暂无云端关键词屏蔽规则"
                            else -> "点标签可从 B 站账号删除，支持逗号批量添加与 /正则/"
                        },
                        color = if (!uiState.cloudDanmakuStatus.isNullOrBlank()) BiliPink else colors.textSecondary,
                        fontSize = 11.sp
                    )
                }
                if (uiState.isLoggedIn) {
                    SmallGlassChip(
                        label = if (uiState.cloudDanmakuLoading) "同步中" else "刷新",
                        accent = true,
                        onClick = onRefreshCloudDanmakuRules
                    )
                }
            }

            if (uiState.isLoggedIn && cloudTextRules.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    cloudTextRules.forEach { rule ->
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = colors.cyanSoft,
                            border = BorderStroke(1.dp, BiliCyan.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .clickable(enabled = !uiState.cloudDanmakuLoading) {
                                    onDeleteCloudDanmakuRule(rule)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = rule.displayText,
                                    color = colors.textPrimary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 200.dp)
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
            }

            if (uiState.isLoggedIn) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SegmentedModeButton(
                        label = "添加到 B 站账号",
                        selected = saveToCloud,
                        onClick = { saveToCloud = true },
                        modifier = Modifier.weight(1f)
                    )
                    SegmentedModeButton(
                        label = "仅存本机",
                        selected = !saveToCloud,
                        onClick = { saveToCloud = false },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = keywordInput,
                    onValueChange = { keywordInput = it },
                    placeholder = {
                        Text(
                            text = if (uiState.isLoggedIn && saveToCloud) "输入屏蔽词或 /正则/（同步至 B 站）" else "输入本地屏蔽词或 /正则/",
                            fontSize = 12.sp
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitKeywords() }),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { submitKeywords() },
                    enabled = !uiState.cloudDanmakuLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (uiState.isLoggedIn && saveToCloud) BiliCyan else BiliPink
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("添加", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            HorizontalDivider(color = colors.borderSubtle, thickness = 0.5.dp)

            SettingSwitchRow(
                title = "本机追加屏蔽词 (${cfg.danmakuBlockKeywords.size})",
                subtitle = "仅存本机，未登录也生效，与账号云端屏蔽词叠加",
                checked = cfg.danmakuBlockKeywordsEnabled,
                onCheckedChange = { enabled ->
                    onUpdateDisplayConfig(cfg.copy(danmakuBlockKeywordsEnabled = enabled))
                }
            )

            if (cfg.danmakuBlockKeywords.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    cfg.danmakuBlockKeywords.forEach { kw ->
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (cfg.danmakuBlockKeywordsEnabled) colors.pinkSoft else colors.bgElevated,
                            border = BorderStroke(
                                1.dp,
                                if (cfg.danmakuBlockKeywordsEnabled) BiliPink.copy(alpha = 0.6f) else colors.borderSubtle
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .clickable {
                                    onUpdateDisplayConfig(
                                        cfg.copy(
                                            danmakuBlockKeywords = cfg.danmakuBlockKeywords.filterNot { it == kw }
                                        )
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = kw,
                                    color = if (cfg.danmakuBlockKeywordsEnabled) colors.textPrimary else colors.textSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 200.dp)
                                )
                                Text(
                                    text = "×",
                                    color = if (cfg.danmakuBlockKeywordsEnabled) BiliPink else colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "清空本机屏蔽词",
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                onUpdateDisplayConfig(cfg.copy(danmakuBlockKeywords = emptyList()))
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // Card 4b: Storage & WebView Cache Cleaner (keeps Bilibili login cookies intact)
        SheetCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("网页缓存清理", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = uiState.cacheClearNotice
                            ?: "当前缓存 ${uiState.webCacheSizeText.ifBlank { "计算中..." }}（清理保留 B 站登录态）",
                        color = if (uiState.cacheClearNotice != null) ActiveGreen else colors.textSecondary,
                        fontSize = 11.sp
                    )
                }
                OutlinedButton(
                    onClick = onClearWebCache,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("一键清理", color = colors.textPrimary, fontSize = 12.sp)
                }
            }
        }

        // Card 5: Auto Update
        SheetCard {
            Text("应用内更新", color = BiliPink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            SettingSwitchRow(
                title = "启动时静默检查更新",
                subtitle = "已内置国内多线路自动加速，免代理直连检查与下载",
                checked = uiState.autoCheckUpdate,
                onCheckedChange = onToggleAutoCheckUpdate
            )
            OutlinedTextField(
                value = uiState.updateSource,
                onValueChange = onUpdateSourceChange,
                label = { Text("更新源（GitHub 仓库或 JSON）", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = uiState.downloadProxyPrefix,
                onValueChange = onDownloadProxyChange,
                label = { Text("自定义加速代理（可选）", fontSize = 12.sp) },
                placeholder = { Text("留空默认启用内置国内多线路自动加速", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val statusText = when (val st = uiState.updateState) {
                UpdateUiState.Idle -> "当前版本：v${BuildConfig.VERSION_NAME}（code ${BuildConfig.VERSION_CODE}）"
                UpdateUiState.Checking -> "正在通过国内加速线路检查新版本..."
                is UpdateUiState.UpToDate -> "已是最新版本（v${st.version}）"
                is UpdateUiState.Available -> "发现新版本：v${st.release.versionName}"
                is UpdateUiState.Downloading -> "正在下载 v${st.release.versionName}..."
                is UpdateUiState.ReadyToInstall -> "v${st.release.versionName} 已下载就绪"
                is UpdateUiState.Error -> "检查失败：${st.message}"
            }
            Text(
                text = statusText,
                color = if (uiState.updateState is UpdateUiState.Error) BiliPink else colors.textSecondary,
                fontSize = 12.sp
            )
            Button(
                onClick = onCheckUpdateNow,
                enabled = uiState.updateState !is UpdateUiState.Checking &&
                    uiState.updateState !is UpdateUiState.Downloading,
                colors = ButtonDefaults.buttonColors(containerColor = BiliCyan),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (uiState.updateState is UpdateUiState.Checking) "检查中..." else "立即检查更新",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SheetCard(content: @Composable () -> Unit) {
    val colors = LocalBiliColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.bgCard,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SegmentedModeButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalBiliColors.current
    val bg by animateColorAsState(
        targetValue = if (selected) colors.cyanSoft else colors.bgElevated,
        animationSpec = tween(180),
        label = "segBg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) BiliCyan else colors.borderSubtle,
        animationSpec = tween(180),
        label = "segBorder"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) BiliCyan else colors.textSecondary,
        animationSpec = tween(180),
        label = "segFg"
    )
    Surface(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .bounceClickable(onClick = onClick),
        color = bg,
        border = BorderStroke(1.dp, border),
        shape = RoundedCornerShape(10.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = fg,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CircleIconButton(
    enabled: Boolean = true,
    size: Dp = 34.dp,
    containerColor: Color? = null,
    borderColor: Color? = null,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = LocalBiliColors.current
    Surface(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .bounceClickable(enabled = enabled, onClick = onClick),
        color = containerColor ?: colors.bgCard,
        border = BorderStroke(1.dp, borderColor ?: colors.borderSubtle),
        shape = CircleShape
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun SpeedPill(
    label: String,
    selected: Boolean,
    activeColor: Color = BiliPink,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalBiliColors.current
    val bg by animateColorAsState(
        targetValue = if (selected) activeColor else colors.bgCard,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "speedPillBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else colors.textPrimary,
        animationSpec = tween(180),
        label = "speedPillFg"
    )
    Surface(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(12.dp))
            .bounceClickable(onClick = onClick),
        color = bg,
        border = if (selected) null else BorderStroke(1.dp, colors.borderSubtle),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = fg,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun SmallGlassChip(
    label: String,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalBiliColors.current
    Surface(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(9.dp))
            .bounceClickable(onClick = onClick),
        color = if (accent) colors.cyanSoft else colors.bgElevated,
        border = BorderStroke(1.dp, if (accent) BiliCyan.copy(alpha = 0.7f) else colors.borderSubtle),
        shape = RoundedCornerShape(9.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (accent) BiliCyan else colors.textPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun AnimatedSpeedLabel(
    text: String,
    color: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    fontWeight: FontWeight
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically(tween(160)) { it / 3 } + fadeIn(tween(160))) togetherWith
                (slideOutVertically(tween(140)) { -it / 3 } + fadeOut(tween(120)))
        },
        label = "speedTicker"
    ) { value ->
        Text(
            text = value,
            color = color,
            fontSize = fontSize,
            fontWeight = fontWeight,
            maxLines = 1
        )
    }
}

private fun Modifier.bounceClickable(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 720f),
        label = "pressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

@Composable
private fun ClipboardSuggestionBanner(
    url: String,
    speed: Float,
    onPlay: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalBiliColors.current
    Surface(
        color = colors.pinkSoft,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BoltIcon(color = BiliPink, size = 16.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "检测到剪贴板 B 站链接 · ${formatSpeed(speed)} 播放",
                    color = BiliPink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = url,
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onPlay,
                colors = ButtonDefaults.buttonColors(containerColor = BiliPink),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Text("播放", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                CloseIcon(color = colors.textSecondary, size = 13.dp)
            }
        }
    }
}

@Composable
private fun UrlInputDialog(
    initialUrl: String,
    onReadClipboard: () -> String?,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val colors = LocalBiliColors.current
    var text by remember { mutableStateOf(initialUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.bgSurface,
        title = {
            Text(
                text = "搜索或打开 B 站链接",
                color = colors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = {
                        Text(
                            "粘贴分享文案、b23.tv、BV号或搜索关键词",
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                    },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val clip = onReadClipboard()
                            if (!clip.isNullOrBlank()) {
                                text = clip
                                onSubmit(clip)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("粘贴并播放", color = BiliPink, fontSize = 13.sp)
                    }
                    OutlinedButton(onClick = { text = "" }) {
                        Text("清空", color = colors.textSecondary, fontSize = 13.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(text) },
                colors = ButtonDefaults.buttonColors(containerColor = BiliPink)
            ) {
                Text("前往", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = colors.textSecondary)
            }
        }
    )
}

@Composable
private fun UpdateDialog(
    updateState: UpdateUiState,
    onStartDownload: (ReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onOpenBrowserDownload: (ReleaseInfo) -> Unit,
    onInstallApk: () -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalBiliColors.current
    val isDownloading = updateState is UpdateUiState.Downloading
    AlertDialog(
        onDismissRequest = {
            if (!isDownloading) onDismiss()
        },
        containerColor = colors.bgSurface,
        title = {
            val titleText = when (updateState) {
                is UpdateUiState.Available -> "发现新版本 v${updateState.release.versionName}"
                is UpdateUiState.Downloading -> "正在下载 v${updateState.release.versionName}"
                is UpdateUiState.ReadyToInstall -> "新版本 v${updateState.release.versionName} 已就绪"
                is UpdateUiState.Error -> "更新出错"
                else -> "应用更新"
            }
            Text(
                text = titleText,
                color = colors.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (updateState) {
                    is UpdateUiState.Available -> {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} → v${updateState.release.versionName}",
                            color = BiliCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = updateState.release.releaseNotes,
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                    is UpdateUiState.Downloading -> {
                        val total = updateState.totalBytes
                        val downloaded = updateState.downloadedBytes
                        val speedLabel = if (updateState.speedBytesPerSec > 0L) {
                            " · ${formatRate(updateState.speedBytesPerSec)}"
                        } else {
                            ""
                        }
                        if (total > 0L) {
                            val ratio = (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = BiliPink,
                                trackColor = colors.bgElevated
                            )
                            Text(
                                text = "已下载 ${formatMb(downloaded)} / ${formatMb(total)}（${(ratio * 100).roundToInt()}%）$speedLabel",
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = BiliPink,
                                trackColor = colors.bgElevated
                            )
                            Text(
                                text = updateState.statusHint.ifBlank { "已下载 ${formatMb(downloaded)}$speedLabel..." },
                                color = colors.textPrimary,
                                fontSize = 12.sp
                            )
                        }
                        if (updateState.activeHost.isNotBlank()) {
                            Text(
                                text = "加速线路：${updateState.activeHost}（低速自动切换）",
                                color = colors.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    is UpdateUiState.ReadyToInstall -> {
                        Text(
                            text = if (updateState.needsInstallPermission) {
                                "安装包已下载完成！首次应用内更新需要在系统设置中开启「允许安装未知应用」，开启后返回自动安装。"
                            } else {
                                "安装包已校验通过，点击下方按钮立即无损覆盖安装。"
                            },
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                    is UpdateUiState.Error -> {
                        Text(
                            text = updateState.message,
                            color = BiliPink,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                    else -> Unit
                }
            }
        },
        confirmButton = {
            when (updateState) {
                is UpdateUiState.Available -> {
                    Button(
                        onClick = { onStartDownload(updateState.release) },
                        colors = ButtonDefaults.buttonColors(containerColor = BiliPink)
                    ) {
                        Text("立即下载更新", color = Color.White)
                    }
                }
                is UpdateUiState.Downloading -> {
                    OutlinedButton(onClick = onCancelDownload) {
                        Text("取消下载", color = colors.textSecondary)
                    }
                }
                is UpdateUiState.ReadyToInstall -> {
                    if (updateState.needsInstallPermission) {
                        Button(
                            onClick = onOpenPermissionSettings,
                            colors = ButtonDefaults.buttonColors(containerColor = BiliCyan)
                        ) {
                            Text("去开启安装权限", color = Color.White)
                        }
                    } else {
                        Button(
                            onClick = onInstallApk,
                            colors = ButtonDefaults.buttonColors(containerColor = BiliPink)
                        ) {
                            Text("立即安装", color = Color.White)
                        }
                    }
                }
                is UpdateUiState.Error -> {
                    val retryRelease = updateState.release
                    if (retryRelease != null) {
                        Button(
                            onClick = { onStartDownload(retryRelease) },
                            colors = ButtonDefaults.buttonColors(containerColor = BiliPink)
                        ) {
                            Text("重试下载", color = Color.White)
                        }
                    } else {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = BiliPink)
                        ) {
                            Text("知道了", color = Color.White)
                        }
                    }
                }
                else -> Unit
            }
        },
        dismissButton = {
            if (!isDownloading && updateState !is UpdateUiState.Error) {
                TextButton(onClick = onDismiss) {
                    Text("稍后再说", color = colors.textSecondary)
                }
            } else if (updateState is UpdateUiState.Error && updateState.release != null) {
                TextButton(onClick = { onOpenBrowserDownload(updateState.release) }) {
                    Text("浏览器下载", color = BiliCyan)
                }
            } else if (updateState is UpdateUiState.Downloading) {
                TextButton(onClick = {
                    onCancelDownload()
                    onOpenBrowserDownload(updateState.release)
                }) {
                    Text("浏览器下载", color = BiliCyan)
                }
            }
        }
    )
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalBiliColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = colors.textSecondary, fontSize = 11.sp, lineHeight = 15.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = BiliPink
            )
        )
    }
}

private fun formatMb(bytes: Long): String =
    String.format(Locale.US, "%.2f MB", bytes / (1024f * 1024f))

private fun formatRate(bytesPerSec: Long): String = when {
    bytesPerSec >= 1024L * 1024L -> String.format(Locale.US, "%.2f MB/s", bytesPerSec / (1024f * 1024f))
    bytesPerSec >= 1024L -> String.format(Locale.US, "%.0f KB/s", bytesPerSec / 1024f)
    else -> "${bytesPerSec} B/s"
}

fun formatSpeed(speed: Float): String {
    val rounded = (speed * 100f).roundToInt() / 100f
    return when {
        kotlin.math.abs(rounded - rounded.roundToInt()) < 0.005f ->
            "${rounded.roundToInt()}.0x"
        kotlin.math.abs(rounded * 10f - (rounded * 10f).roundToInt()) < 0.05f ->
            String.format(Locale.US, "%.1fx", rounded)
        else ->
            String.format(Locale.US, "%.2fx", rounded)
    }
}
