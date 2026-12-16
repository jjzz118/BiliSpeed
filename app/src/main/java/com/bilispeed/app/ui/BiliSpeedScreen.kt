package com.bilispeed.app.ui

import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.bilispeed.app.BuildConfig
import com.bilispeed.app.data.SpeedPrefs
import com.bilispeed.app.ui.components.BackIcon
import com.bilispeed.app.ui.components.BoltIcon
import com.bilispeed.app.ui.components.CloseIcon
import com.bilispeed.app.ui.components.FullscreenIcon
import com.bilispeed.app.ui.components.HomeIcon
import com.bilispeed.app.ui.components.ImmersiveIcon
import com.bilispeed.app.ui.components.RefreshIcon
import com.bilispeed.app.ui.components.SearchIcon
import com.bilispeed.app.ui.components.SlidersIcon
import com.bilispeed.app.ui.components.UserIcon
import com.bilispeed.app.ui.theme.ActiveGreen
import com.bilispeed.app.ui.theme.BiliCyan
import com.bilispeed.app.ui.theme.BiliCyanSoft
import com.bilispeed.app.ui.theme.BiliPink
import com.bilispeed.app.ui.theme.BiliPinkSoft
import com.bilispeed.app.ui.theme.BorderSubtle
import com.bilispeed.app.ui.theme.SurfaceCard
import com.bilispeed.app.ui.theme.SurfaceDark
import com.bilispeed.app.ui.theme.SurfaceDeep
import com.bilispeed.app.ui.theme.SurfaceElevated
import com.bilispeed.app.ui.theme.TextPrimary
import com.bilispeed.app.ui.theme.TextSecondary
import com.bilispeed.app.update.ReleaseInfo
import com.bilispeed.app.web.MediaPlaybackState
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

sealed class UpdateUiState {
    data object Idle : UpdateUiState()
    data object Checking : UpdateUiState()
    data class UpToDate(val version: String) : UpdateUiState()
    data class Available(val release: ReleaseInfo) : UpdateUiState()
    data class Downloading(
        val release: ReleaseInfo,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateUiState()
    data class ReadyToInstall(
        val release: ReleaseInfo,
        val apkFile: File,
        val needsInstallPermission: Boolean
    ) : UpdateUiState()
    data class Error(val message: String, val release: ReleaseInfo? = null) : UpdateUiState()
}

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
    val updateSource: String = "",
    val downloadProxyPrefix: String = "",
    val autoCheckUpdate: Boolean = true,
    val updateState: UpdateUiState = UpdateUiState.Idle,
    val showUpdateDialog: Boolean = false,
    val mediaState: MediaPlaybackState = MediaPlaybackState(),
    val isLoggedIn: Boolean = false,
    val clipboardHintUrl: String? = null,
    val isFullscreen: Boolean = false,
    val fullscreenView: View? = null,
    val immersiveMode: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BiliSpeedScreen(
    uiState: PlayerUiState,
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
    onRequestFullscreen: () -> Unit,
    onToggleImmersiveMode: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onToggleLockSpeed: (Boolean) -> Unit,
    onToggleBlockAppPrompts: (Boolean) -> Unit,
    onTogglePreservePitch: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleAutoClipboard: (Boolean) -> Unit,
    onAcceptClipboardUrl: () -> Unit,
    onDismissClipboardUrl: () -> Unit,
    onUpdateSourceChange: (String) -> Unit,
    onDownloadProxyChange: (String) -> Unit,
    onToggleAutoCheckUpdate: (Boolean) -> Unit,
    onCheckUpdateNow: () -> Unit,
    onStartDownloadUpdate: (ReleaseInfo) -> Unit,
    onCancelDownloadUpdate: () -> Unit,
    onInstallDownloadedApk: () -> Unit,
    onOpenInstallPermissionSettings: () -> Unit,
    onDismissUpdateDialog: () -> Unit,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit
) {
    var showUrlDialog by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var fullscreenMenuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceDeep)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Sleek minimalist top bar (collapses smoothly in Immersive Mode)
            AnimatedVisibility(
                visible = !uiState.immersiveMode,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                TopCinemaBar(
                    title = uiState.pageTitle.ifBlank { uiState.currentUrl },
                    canGoBack = uiState.canGoBack,
                    isLoggedIn = uiState.isLoggedIn,
                    onBack = onNavigateBack,
                    onHome = onNavigateHome,
                    onOpenUrlDialog = { showUrlDialog = true },
                    onClickAccount = {
                        if (uiState.isLoggedIn) {
                            showSettingsSheet = true
                        } else {
                            onOpenLogin()
                        }
                    },
                    onOpenSettings = { showSettingsSheet = true }
                )
            }

            // Ultra-thin glowing load progress indicator
            if (uiState.loadProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { uiState.loadProgress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = BiliPink,
                    trackColor = SurfaceCard
                )
            }

            // Clipboard Bilibili link smart banner
            AnimatedVisibility(
                visible = uiState.clipboardHintUrl != null && !uiState.immersiveMode,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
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

            // Main WebView viewport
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

                // Subtle floating edge pill in Immersive Mode (tap to restore chrome or tune speed)
                if (uiState.immersiveMode && !uiState.isFullscreen) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SurfaceDeep.copy(alpha = 0.62f),
                            border = BorderStroke(1.dp, BiliPink.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { showSpeedSheet = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                BoltIcon(color = BiliPink, size = 13.dp)
                                Text(
                                    text = formatSpeed(uiState.targetSpeed),
                                    color = TextPrimary.copy(alpha = 0.92f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = SurfaceDeep.copy(alpha = 0.62f),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onToggleImmersiveMode)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                SlidersIcon(color = TextPrimary.copy(alpha = 0.85f), size = 15.dp)
                            }
                        }
                    }
                }
            }

            // Sleek single-row bottom cinema dock (collapses smoothly in Immersive Mode)
            AnimatedVisibility(
                visible = !uiState.immersiveMode,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                BottomCinemaDock(
                    targetSpeed = uiState.targetSpeed,
                    mediaState = uiState.mediaState,
                    onSelectSpeed = onSelectSpeed,
                    onOpenSpeedSheet = { showSpeedSheet = true },
                    onRequestFullscreen = onRequestFullscreen,
                    onEnterImmersive = onToggleImmersiveMode
                )
            }
        }

        // Fullscreen HTML5 video container + minimalist floating speed capsule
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

                FullscreenSpeedOverlay(
                    targetSpeed = uiState.targetSpeed,
                    boostSpeed = uiState.boostSpeed,
                    longPressBoostEnabled = uiState.longPressBoostEnabled,
                    expanded = fullscreenMenuExpanded,
                    onExpandedChange = { fullscreenMenuExpanded = it },
                    onSelectSpeed = onSelectSpeed,
                    onOpenSpeedSheet = {
                        fullscreenMenuExpanded = false
                        showSpeedSheet = true
                    },
                    onSeekDelta = onSeekDelta,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 14.dp, end = 18.dp)
                )
            }
        }
    }

    if (showSpeedSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSpeedSheet = false },
            sheetState = sheetState,
            containerColor = SurfaceDark,
            scrimColor = Color.Black.copy(alpha = 0.55f)
        ) {
            SpeedControlSheetContent(
                uiState = uiState,
                onSelectSpeed = onSelectSpeed,
                onToggleLongPressBoost = onToggleLongPressBoost,
                onBoostSpeedChange = onBoostSpeedChange,
                onSeekDelta = onSeekDelta
            )
        }
    }

    if (showSettingsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = sheetState,
            containerColor = SurfaceDark,
            scrimColor = Color.Black.copy(alpha = 0.55f)
        ) {
            SettingsSheetContent(
                uiState = uiState,
                onReload = {
                    showSettingsSheet = false
                    onReload()
                },
                onToggleDesktopMode = onToggleDesktopMode,
                onToggleLockSpeed = onToggleLockSpeed,
                onToggleLongPressBoost = onToggleLongPressBoost,
                onTogglePreservePitch = onTogglePreservePitch,
                onToggleBlockAppPrompts = onToggleBlockAppPrompts,
                onToggleAutoClipboard = onToggleAutoClipboard,
                onToggleKeepScreenOn = onToggleKeepScreenOn,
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
    onOpenUrlDialog: () -> Unit,
    onClickAccount: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(SurfaceDeep, SurfaceDark))
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CircleIconButton(enabled = canGoBack, onClick = onBack) {
            BackIcon(
                color = if (canGoBack) TextPrimary else TextSecondary.copy(alpha = 0.35f),
                size = 18.dp
            )
        }

        CircleIconButton(onClick = onHome) {
            HomeIcon(color = TextPrimary, size = 17.dp)
        }

        // Sleek search / address capsule
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(36.dp)
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onOpenUrlDialog),
            color = SurfaceCard,
            border = BorderStroke(1.dp, BorderSubtle),
            shape = RoundedCornerShape(18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                SearchIcon(color = TextSecondary, size = 14.dp)
                Text(
                    text = title.ifBlank { "搜索视频或粘贴 BV 号" },
                    color = TextPrimary.copy(alpha = 0.92f),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Account status button (subtle badge dot)
        Box {
            CircleIconButton(
                containerColor = if (isLoggedIn) ActiveGreen.copy(alpha = 0.14f) else BiliPinkSoft,
                borderColor = if (isLoggedIn) ActiveGreen.copy(alpha = 0.45f) else BiliPink.copy(alpha = 0.6f),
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
            SlidersIcon(color = TextPrimary, size = 17.dp)
        }
    }
}

@Composable
private fun BottomCinemaDock(
    targetSpeed: Float,
    mediaState: MediaPlaybackState,
    onSelectSpeed: (Float) -> Unit,
    onOpenSpeedSheet: () -> Unit,
    onRequestFullscreen: () -> Unit,
    onEnterImmersive: () -> Unit
) {
    Surface(
        color = SurfaceDark,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            HorizontalDivider(color = BorderSubtle, thickness = 0.5.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Active speed pill (opens Speed & Long-Press bottom sheet)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (mediaState.hasVideo) BiliPinkSoft else SurfaceCard,
                    border = BorderStroke(
                        1.dp,
                        if (mediaState.hasVideo) BiliPink.copy(alpha = 0.7f) else BorderSubtle
                    ),
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenSpeedSheet)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (mediaState.hasVideo) ActiveGreen else TextSecondary.copy(alpha = 0.45f))
                        )
                        Text(
                            text = formatSpeed(if (mediaState.hasVideo) mediaState.actualSpeed else targetSpeed),
                            color = if (mediaState.hasVideo) BiliPink else TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Clean scrollable quick speed selector
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val dockPresets = listOf(1.0f, 1.5f, 2.0f, 2.5f, 3.0f, 3.5f, 4.0f)
                    dockPresets.forEach { speed ->
                        val selected = kotlin.math.abs(targetSpeed - speed) < 0.03f
                        SpeedPill(
                            label = formatSpeed(speed),
                            selected = selected,
                            onClick = { onSelectSpeed(speed) }
                        )
                    }
                }

                // One-tap Fullscreen button
                CircleIconButton(onClick = onRequestFullscreen) {
                    FullscreenIcon(color = TextPrimary, size = 16.dp)
                }

                // One-tap Immersive Chrome Hide button
                CircleIconButton(onClick = onEnterImmersive) {
                    ImmersiveIcon(color = TextSecondary, size = 16.dp)
                }
            }
        }
    }
}

@Composable
private fun FullscreenSpeedOverlay(
    targetSpeed: Float,
    boostSpeed: Float,
    longPressBoostEnabled: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onOpenSpeedSheet: () -> Unit,
    onSeekDelta: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End
    ) {
        if (!expanded) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = SurfaceDeep.copy(alpha = 0.50f),
                border = BorderStroke(1.dp, BiliPink.copy(alpha = 0.55f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onExpandedChange(true) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BoltIcon(color = BiliPink, size = 13.dp)
                    Text(
                        text = formatSpeed(targetSpeed),
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfaceDark.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BoltIcon(color = BiliPink, size = 14.dp)
                        Text(
                            text = "倍速 ${formatSpeed(targetSpeed)}",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        SmallGlassChip("-10s") { onSeekDelta(-10f) }
                        SmallGlassChip("+10s") { onSeekDelta(10f) }
                        SmallGlassChip(
                            label = if (longPressBoostEnabled) "长按 ${formatSpeed(boostSpeed)}" else "长按关",
                            accent = longPressBoostEnabled,
                            onClick = onOpenSpeedSheet
                        )
                        CircleIconButton(size = 28.dp, onClick = { onExpandedChange(false) }) {
                            CloseIcon(color = TextSecondary, size = 13.dp)
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SpeedPrefs.PRESET_SPEEDS.forEach { speed ->
                            val selected = kotlin.math.abs(targetSpeed - speed) < 0.03f
                            SpeedPill(
                                label = formatSpeed(speed),
                                selected = selected,
                                onClick = { onSelectSpeed(speed) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedControlSheetContent(
    uiState: PlayerUiState,
    onSelectSpeed: (Float) -> Unit,
    onToggleLongPressBoost: (Boolean) -> Unit,
    onBoostSpeedChange: (Float) -> Unit,
    onSeekDelta: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Sheet header with live video status + quick seek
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
                        .background(if (uiState.mediaState.hasVideo) ActiveGreen else TextSecondary.copy(alpha = 0.45f))
                )
                Text(
                    text = if (uiState.mediaState.hasVideo) {
                        "倍速控制 · 当前 ${formatSpeed(uiState.mediaState.actualSpeed)}"
                    } else {
                        "倍速控制 · 目标 ${formatSpeed(uiState.targetSpeed)}"
                    },
                    color = TextPrimary,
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
                Text("常规播放倍速", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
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

            // 4x2 grid of preset pills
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
                    inactiveTrackColor = SurfaceElevated
                )
            )
            if (uiState.targetSpeed > 4.0f) {
                Text(
                    text = "提示：部分手机系统 WebView 超过 4.0x 时可能自动静音，4.0x 内有声最稳。",
                    color = TextSecondary,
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
                Text("长按目标倍速", color = TextSecondary, fontSize = 13.sp)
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
                    inactiveTrackColor = SurfaceElevated
                )
            )
        }
    }
}

@Composable
private fun SettingsSheetContent(
    uiState: PlayerUiState,
    onReload: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onToggleLockSpeed: (Boolean) -> Unit,
    onToggleLongPressBoost: (Boolean) -> Unit,
    onTogglePreservePitch: (Boolean) -> Unit,
    onToggleBlockAppPrompts: (Boolean) -> Unit,
    onToggleAutoClipboard: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onUpdateSourceChange: (String) -> Unit,
    onDownloadProxyChange: (String) -> Unit,
    onToggleAutoCheckUpdate: (Boolean) -> Unit,
    onCheckUpdateNow: () -> Unit,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit
) {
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
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    color = TextSecondary,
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
                        .background(if (uiState.isLoggedIn) ActiveGreen.copy(alpha = 0.16f) else BiliPinkSoft),
                    contentAlignment = Alignment.Center
                ) {
                    UserIcon(color = if (uiState.isLoggedIn) ActiveGreen else BiliPink, size = 19.dp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (uiState.isLoggedIn) "B 站账号已登录" else "未登录 B 站账号",
                        color = if (uiState.isLoggedIn) ActiveGreen else TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (uiState.isLoggedIn) {
                            "已持久化登录态，桌面版可选 1080P 高画质"
                        } else {
                            "未登录最高限 360P/480P，建议登录一次解锁 1080P"
                        },
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                if (uiState.isLoggedIn) {
                    OutlinedButton(
                        onClick = onLogout,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("退出", color = TextSecondary, fontSize = 12.sp)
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

        // Card 2: Quick Browser Mode & Refresh
        SheetCard {
            Text("网页浏览模式", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                RefreshIcon(color = TextPrimary, size = 15.dp)
                Spacer(modifier = Modifier.width(6.dp))
                Text("刷新当前页面", color = TextPrimary, fontSize = 13.sp)
            }
        }

        // Card 3: Playback Preferences
        SheetCard {
            SettingSwitchRow(
                title = "锁定播放倍速",
                subtitle = "切分 P、切画质或自动连播时保持倍速不被重置",
                checked = uiState.lockSpeed,
                onCheckedChange = onToggleLockSpeed
            )
            HorizontalDivider(color = BorderSubtle, thickness = 0.5.dp)
            SettingSwitchRow(
                title = "长按视频画面加速",
                subtitle = "当前长按倍速 ${formatSpeed(uiState.boostSpeed)}，沉浸无弹窗",
                checked = uiState.longPressBoostEnabled,
                onCheckedChange = onToggleLongPressBoost
            )
            HorizontalDivider(color = BorderSubtle, thickness = 0.5.dp)
            SettingSwitchRow(
                title = "保持人声原调",
                subtitle = "高倍速播放时不变成尖细音色",
                checked = uiState.preservePitch,
                onCheckedChange = onTogglePreservePitch
            )
            HorizontalDivider(color = BorderSubtle, thickness = 0.5.dp)
            SettingSwitchRow(
                title = "屏蔽「打开 App」弹窗",
                subtitle = "隐藏诱导跳转官方客户端的横幅和悬浮窗",
                checked = uiState.blockAppPrompts,
                onCheckedChange = onToggleBlockAppPrompts
            )
            HorizontalDivider(color = BorderSubtle, thickness = 0.5.dp)
            SettingSwitchRow(
                title = "剪贴板自动识别链接",
                subtitle = "复制官方 B 站分享链接切回后自动弹出播放条",
                checked = uiState.autoDetectClipboard,
                onCheckedChange = onToggleAutoClipboard
            )
            HorizontalDivider(color = BorderSubtle, thickness = 0.5.dp)
            SettingSwitchRow(
                title = "播放时屏幕常亮",
                subtitle = "防止看长视频期间手机自动锁屏",
                checked = uiState.keepScreenOn,
                onCheckedChange = onToggleKeepScreenOn
            )
        }

        // Card 4: Auto Update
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
                color = if (uiState.updateState is UpdateUiState.Error) BiliPink else TextSecondary,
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
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderSubtle),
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
    val bg by animateColorAsState(if (selected) BiliCyanSoft else SurfaceElevated, label = "segBg")
    Surface(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        color = bg,
        border = BorderStroke(1.dp, if (selected) BiliCyan else BorderSubtle),
        shape = RoundedCornerShape(10.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (selected) BiliCyan else TextSecondary,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun CircleIconButton(
    enabled: Boolean = true,
    size: androidx.compose.ui.unit.Dp = 34.dp,
    containerColor: Color = SurfaceCard,
    borderColor: Color = BorderSubtle,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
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
    val bg by animateColorAsState(
        targetValue = if (selected) activeColor else SurfaceCard,
        label = "speedPillBg"
    )
    Surface(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = bg,
        border = if (selected) null else BorderStroke(1.dp, BorderSubtle),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) Color.White else TextPrimary.copy(alpha = 0.88f),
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
    Surface(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        color = if (accent) BiliCyanSoft else SurfaceElevated,
        border = BorderStroke(1.dp, if (accent) BiliCyan.copy(alpha = 0.7f) else BorderSubtle),
        shape = RoundedCornerShape(9.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (accent) BiliCyan else TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ClipboardSuggestionBanner(
    url: String,
    speed: Float,
    onPlay: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        color = BiliPinkSoft,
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
                    color = TextSecondary,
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
                CloseIcon(color = TextSecondary, size = 13.dp)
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
    var text by remember { mutableStateOf(initialUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Text(
                text = "搜索或打开 B 站链接",
                color = TextPrimary,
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
                            color = TextSecondary,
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
                        Text("清空", color = TextSecondary, fontSize = 13.sp)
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
                Text("取消", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun UpdateDialog(
    updateState: UpdateUiState,
    onStartDownload: (ReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallApk: () -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDownloading = updateState is UpdateUiState.Downloading
    AlertDialog(
        onDismissRequest = {
            if (!isDownloading) onDismiss()
        },
        containerColor = SurfaceCard,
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
                color = TextPrimary,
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
                            color = TextPrimary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                    is UpdateUiState.Downloading -> {
                        val total = updateState.totalBytes
                        val downloaded = updateState.downloadedBytes
                        if (total > 0L) {
                            val ratio = (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = BiliPink,
                                trackColor = SurfaceElevated
                            )
                            Text(
                                text = "已下载 ${formatMb(downloaded)} / ${formatMb(total)}（${(ratio * 100).roundToInt()}%）",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = BiliPink,
                                trackColor = SurfaceElevated
                            )
                            Text(
                                text = "已下载 ${formatMb(downloaded)}...",
                                color = TextSecondary,
                                fontSize = 12.sp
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
                            color = TextPrimary,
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
                        Text("取消下载", color = TextSecondary)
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
                    Text("稍后再说", color = TextSecondary)
                }
            } else if (updateState is UpdateUiState.Error && updateState.release != null) {
                TextButton(onClick = onDismiss) {
                    Text("关闭", color = TextSecondary)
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = TextSecondary, fontSize = 11.sp, lineHeight = 15.sp)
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
