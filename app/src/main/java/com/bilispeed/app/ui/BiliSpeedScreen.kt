package com.bilispeed.app.ui

import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.bilispeed.app.BuildConfig
import com.bilispeed.app.data.SpeedPrefs
import com.bilispeed.app.ui.theme.ActiveGreen
import com.bilispeed.app.ui.theme.BiliCyan
import com.bilispeed.app.ui.theme.BiliPink
import com.bilispeed.app.ui.theme.SurfaceCard
import com.bilispeed.app.ui.theme.SurfaceDark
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
    val fullscreenView: View? = null
)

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
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var showBoostPickerDialog by remember { mutableStateOf(false) }
    var showFineSlider by remember { mutableStateOf(false) }
    var fullscreenMenuExpanded by remember { mutableStateOf(false) }

    val effectiveSpeed = uiState.targetSpeed

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceDark)
    ) {
        // Main non-fullscreen layout (kept mounted so WebView stays alive)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top compact toolbar
            TopToolbar(
                title = uiState.pageTitle.ifBlank { uiState.currentUrl },
                canGoBack = uiState.canGoBack,
                desktopMode = uiState.desktopMode,
                isLoggedIn = uiState.isLoggedIn,
                onBack = onNavigateBack,
                onHome = onNavigateHome,
                onReload = onReload,
                onOpenUrlDialog = { showUrlDialog = true },
                onToggleDesktopMode = onToggleDesktopMode,
                onClickLogin = {
                    if (uiState.isLoggedIn) {
                        showAccountDialog = true
                    } else {
                        onOpenLogin()
                    }
                },
                onOpenSettings = { showSettingsDialog = true }
            )

            // Thin page loading bar
            if (uiState.loadProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { uiState.loadProgress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = BiliPink,
                    trackColor = SurfaceElevated
                )
            }

            // Clipboard Bilibili link suggestion banner
            AnimatedVisibility(
                visible = uiState.clipboardHintUrl != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                uiState.clipboardHintUrl?.let { hintUrl ->
                    ClipboardBanner(
                        url = hintUrl,
                        speed = uiState.targetSpeed,
                        onPlay = onAcceptClipboardUrl,
                        onDismiss = onDismissClipboardUrl
                    )
                }
            }

            // WebView container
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
            }

            // Bottom quick speed control dock
            SpeedControlDock(
                targetSpeed = uiState.targetSpeed,
                effectiveSpeed = effectiveSpeed,
                boostSpeed = uiState.boostSpeed,
                longPressBoostEnabled = uiState.longPressBoostEnabled,
                mediaState = uiState.mediaState,
                showFineSlider = showFineSlider,
                onToggleFineSlider = { showFineSlider = !showFineSlider },
                onSelectSpeed = onSelectSpeed,
                onOpenBoostPicker = { showBoostPickerDialog = true },
                onSeekDelta = onSeekDelta
            )
        }

        // Fullscreen video container + unobtrusive floating speed overlay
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
                    effectiveSpeed = effectiveSpeed,
                    targetSpeed = uiState.targetSpeed,
                    boostSpeed = uiState.boostSpeed,
                    longPressBoostEnabled = uiState.longPressBoostEnabled,
                    expanded = fullscreenMenuExpanded,
                    onExpandedChange = { fullscreenMenuExpanded = it },
                    onSelectSpeed = onSelectSpeed,
                    onOpenBoostPicker = { showBoostPickerDialog = true },
                    onSeekDelta = onSeekDelta,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 14.dp, end = 16.dp)
                )
            }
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

    if (showSettingsDialog) {
        SettingsDialog(
            uiState = uiState,
            onToggleLockSpeed = onToggleLockSpeed,
            onToggleLongPressBoost = onToggleLongPressBoost,
            onTogglePreservePitch = onTogglePreservePitch,
            onToggleBlockAppPrompts = onToggleBlockAppPrompts,
            onToggleDesktopMode = onToggleDesktopMode,
            onToggleAutoClipboard = onToggleAutoClipboard,
            onToggleKeepScreenOn = onToggleKeepScreenOn,
            onBoostSpeedChange = onBoostSpeedChange,
            onUpdateSourceChange = onUpdateSourceChange,
            onDownloadProxyChange = onDownloadProxyChange,
            onToggleAutoCheckUpdate = onToggleAutoCheckUpdate,
            onCheckUpdateNow = onCheckUpdateNow,
            onOpenLogin = {
                showSettingsDialog = false
                onOpenLogin()
            },
            onLogout = onLogout,
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showBoostPickerDialog) {
        BoostSpeedPickerDialog(
            boostSpeed = uiState.boostSpeed,
            enabled = uiState.longPressBoostEnabled,
            onToggleEnabled = onToggleLongPressBoost,
            onSelectBoostSpeed = onBoostSpeedChange,
            onDismiss = { showBoostPickerDialog = false }
        )
    }

    if (showAccountDialog) {
        AccountDialog(
            onReLogin = {
                showAccountDialog = false
                onOpenLogin()
            },
            onLogout = {
                showAccountDialog = false
                onLogout()
            },
            onDismiss = { showAccountDialog = false }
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
private fun TopToolbar(
    title: String,
    canGoBack: Boolean,
    desktopMode: Boolean,
    isLoggedIn: Boolean,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onReload: () -> Unit,
    onOpenUrlDialog: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onClickLogin: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceCard)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        ToolbarIconChip(
            label = "←",
            enabled = canGoBack,
            onClick = onBack
        )
        ToolbarIconChip(
            label = "主页",
            onClick = onHome
        )

        // Clickable address / BV / search pill
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(34.dp)
                .clip(RoundedCornerShape(17.dp))
                .clickable(onClick = onOpenUrlDialog),
            color = SurfaceElevated,
            shape = RoundedCornerShape(17.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        ToolbarIconChip(
            label = "↻",
            onClick = onReload
        )

        // Login status / quick login button
        Surface(
            modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClickLogin),
            color = if (isLoggedIn) ActiveGreen.copy(alpha = 0.16f) else BiliPink.copy(alpha = 0.22f),
            border = BorderStroke(1.dp, if (isLoggedIn) ActiveGreen.copy(alpha = 0.7f) else BiliPink),
            shape = RoundedCornerShape(8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isLoggedIn) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(ActiveGreen)
                    )
                }
                Text(
                    text = if (isLoggedIn) "已登" else "登录",
                    color = if (isLoggedIn) ActiveGreen else BiliPink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Surface(
            modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onToggleDesktopMode),
            color = if (desktopMode) BiliCyan.copy(alpha = 0.22f) else SurfaceElevated,
            border = if (desktopMode) BorderStroke(1.dp, BiliCyan) else null,
            shape = RoundedCornerShape(8.dp)
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (desktopMode) "桌面" else "移动",
                    color = if (desktopMode) BiliCyan else TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        ToolbarIconChip(
            label = "设置",
            onClick = onOpenSettings
        )
    }
}

@Composable
private fun ToolbarIconChip(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick),
        color = SurfaceElevated,
        shape = RoundedCornerShape(8.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (enabled) TextPrimary else TextSecondary.copy(alpha = 0.4f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ClipboardBanner(
    url: String,
    speed: Float,
    onPlay: () -> Unit,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BiliPink.copy(alpha = 0.16f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "检测到剪贴板 B 站链接（${formatSpeed(speed)}）",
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
            Text("立即播放", fontSize = 12.sp, color = Color.White)
        }
        Text(
            text = "✕",
            color = TextSecondary,
            fontSize = 14.sp,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onDismiss)
                .padding(6.dp)
        )
    }
}

@Composable
private fun SpeedControlDock(
    targetSpeed: Float,
    effectiveSpeed: Float,
    boostSpeed: Float,
    longPressBoostEnabled: Boolean,
    mediaState: MediaPlaybackState,
    showFineSlider: Boolean,
    onToggleFineSlider: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onOpenBoostPicker: () -> Unit,
    onSeekDelta: (Float) -> Unit
) {
    Surface(
        color = SurfaceCard,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            // Optional fine-tuning slider panel
            AnimatedVisibility(visible = showFineSlider) {
                Column(modifier = Modifier.padding(bottom = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "自定义倍速：${formatSpeed(targetSpeed)}",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniActionButton("-0.1x") {
                                onSelectSpeed((targetSpeed - 0.1f).coerceAtLeast(SpeedPrefs.MIN_SPEED))
                            }
                            MiniActionButton("+0.1x") {
                                onSelectSpeed((targetSpeed + 0.1f).coerceAtMost(SpeedPrefs.MAX_SPEED))
                            }
                            MiniActionButton("重置 1x") {
                                onSelectSpeed(1.0f)
                            }
                        }
                    }
                    Slider(
                        value = targetSpeed,
                        onValueChange = { raw ->
                            val snapped = (raw * 20f).roundToInt() / 20f
                            onSelectSpeed(snapped)
                        },
                        valueRange = 0.5f..8.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = BiliPink,
                            activeTrackColor = BiliPink,
                            inactiveTrackColor = SurfaceElevated
                        ),
                        modifier = Modifier.height(32.dp)
                    )
                    if (targetSpeed > 4.0f) {
                        Text(
                            text = "提示：部分 Android WebView 在超过 4.0x 时可能自动静音，4.0x 以内有声最稳定",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    HorizontalDivider(
                        color = SurfaceElevated,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }

            // Status + Seek + Hold-to-boost row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Live takeover indicator
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (mediaState.hasVideo) ActiveGreen else TextSecondary.copy(alpha = 0.4f))
                )
                Text(
                    text = if (mediaState.hasVideo) {
                        "已接管 · ${formatSpeed(mediaState.actualSpeed)}"
                    } else {
                        "待播 · ${formatSpeed(effectiveSpeed)}"
                    },
                    color = if (mediaState.hasVideo) TextPrimary else TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                MiniActionButton("-10s") { onSeekDelta(-10f) }
                MiniActionButton("+10s") { onSeekDelta(10f) }

                // Clickable long-press speed config chip (long-press anywhere on video surface to trigger!)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (longPressBoostEnabled) BiliCyan.copy(alpha = 0.18f) else SurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (longPressBoostEnabled) BiliCyan.copy(alpha = 0.75f) else TextSecondary.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenBoostPicker)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (longPressBoostEnabled) "长按 ${formatSpeed(boostSpeed)}" else "长按关",
                            color = if (longPressBoostEnabled) BiliCyan else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                MiniActionButton(
                    label = if (showFineSlider) "收起" else "微调",
                    highlighted = showFineSlider,
                    onClick = onToggleFineSlider
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Horizontal preset speed pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpeedPrefs.PRESET_SPEEDS.forEach { speed ->
                    val selected = kotlin.math.abs(targetSpeed - speed) < 0.03f
                    SpeedChip(
                        label = formatSpeed(speed),
                        selected = selected,
                        onClick = { onSelectSpeed(speed) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FullscreenSpeedOverlay(
    effectiveSpeed: Float,
    targetSpeed: Float,
    boostSpeed: Float,
    longPressBoostEnabled: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onOpenBoostPicker: () -> Unit,
    onSeekDelta: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End
    ) {
        if (!expanded) {
            // Subtle floating speed pill in fullscreen corner
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Black.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, BiliPink.copy(alpha = 0.75f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onExpandedChange(true) }
            ) {
                Text(
                    text = "⚡ ${formatSpeed(effectiveSpeed)}",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceCard.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, SurfaceElevated)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "倍速控制 · ${formatSpeed(effectiveSpeed)}",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        MiniActionButton("-0.25x") {
                            onSelectSpeed((targetSpeed - 0.25f).coerceAtLeast(SpeedPrefs.MIN_SPEED))
                        }
                        MiniActionButton("+0.25x") {
                            onSelectSpeed((targetSpeed + 0.25f).coerceAtMost(SpeedPrefs.MAX_SPEED))
                        }
                        MiniActionButton("-10s") { onSeekDelta(-10f) }
                        MiniActionButton("+10s") { onSeekDelta(10f) }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (longPressBoostEnabled) BiliCyan.copy(alpha = 0.24f) else SurfaceElevated,
                            border = BorderStroke(1.dp, if (longPressBoostEnabled) BiliCyan else TextSecondary.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .height(26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenBoostPicker)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (longPressBoostEnabled) "长按 ${formatSpeed(boostSpeed)}" else "长按关",
                                    color = if (longPressBoostEnabled) BiliCyan else TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        MiniActionButton("收起") { onExpandedChange(false) }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SpeedPrefs.PRESET_SPEEDS.forEach { speed ->
                            val selected = kotlin.math.abs(targetSpeed - speed) < 0.03f
                            SpeedChip(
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
private fun SpeedChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        color = if (selected) BiliPink else SurfaceElevated,
        shape = RoundedCornerShape(10.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) Color.White else TextPrimary,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun MiniActionButton(
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        color = if (highlighted) BiliPink.copy(alpha = 0.25f) else SurfaceElevated,
        border = if (highlighted) BorderStroke(1.dp, BiliPink) else null,
        shape = RoundedCornerShape(8.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (highlighted) BiliPink else TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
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
                text = "打开 B 站链接 / BV号 / 搜索",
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
                            "粘贴 B 站分享文案、b23.tv、BV号或关键词",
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
                    OutlinedButton(
                        onClick = { text = "" }
                    ) {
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
private fun SettingsDialog(
    uiState: PlayerUiState,
    onToggleLockSpeed: (Boolean) -> Unit,
    onToggleLongPressBoost: (Boolean) -> Unit,
    onTogglePreservePitch: (Boolean) -> Unit,
    onToggleBlockAppPrompts: (Boolean) -> Unit,
    onToggleDesktopMode: () -> Unit,
    onToggleAutoClipboard: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onBoostSpeedChange: (Float) -> Unit,
    onUpdateSourceChange: (String) -> Unit,
    onDownloadProxyChange: (String) -> Unit,
    onToggleAutoCheckUpdate: (Boolean) -> Unit,
    onCheckUpdateNow: () -> Unit,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Text(
                text = "极速播设置 · v${BuildConfig.VERSION_NAME}",
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Bilibili account login card
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (uiState.isLoggedIn) "B 站账号：已登录" else "B 站账号：未登录",
                                color = if (uiState.isLoggedIn) ActiveGreen else BiliPink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (uiState.isLoggedIn) {
                                    "已解锁 1080P 高画质（切桌面版可选完整清晰度）"
                                } else {
                                    "未登录会被 B 站限流至 360P/480P，建议登录一次"
                                },
                                color = TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 14.sp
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
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("去登录", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }

                SettingSwitchRow(
                    title = "锁定目标倍速",
                    subtitle = "切换分P、清晰度或跳转时自动保持倍速不被重置",
                    checked = uiState.lockSpeed,
                    onCheckedChange = onToggleLockSpeed
                )
                SettingSwitchRow(
                    title = "保持人声原调",
                    subtitle = "高倍速播放时不变成尖细音色",
                    checked = uiState.preservePitch,
                    onCheckedChange = onTogglePreservePitch
                )
                SettingSwitchRow(
                    title = "隐藏「打开 App」弹窗",
                    subtitle = "屏蔽移动端网页反复诱导跳转官方客户端的横幅",
                    checked = uiState.blockAppPrompts,
                    onCheckedChange = onToggleBlockAppPrompts
                )
                SettingSwitchRow(
                    title = "桌面版网页模式",
                    subtitle = "切换为 PC 网页版，更容易选 1080P 与完整分P列表",
                    checked = uiState.desktopMode,
                    onCheckedChange = { onToggleDesktopMode() }
                )
                SettingSwitchRow(
                    title = "剪贴板自动识别",
                    subtitle = "从官方 B 站复制链接切回本 App 时弹出快捷播放条",
                    checked = uiState.autoDetectClipboard,
                    onCheckedChange = onToggleAutoClipboard
                )
                SettingSwitchRow(
                    title = "播放时屏幕常亮",
                    subtitle = "防止看长视频时手机自动息屏",
                    checked = uiState.keepScreenOn,
                    onCheckedChange = onToggleKeepScreenOn
                )

                HorizontalDivider(color = SurfaceElevated)

                SettingSwitchRow(
                    title = "长按视频画面加速",
                    subtitle = "在视频任意区域长按 0.3 秒临时加速，松手恢复原倍速",
                    checked = uiState.longPressBoostEnabled,
                    onCheckedChange = onToggleLongPressBoost
                )
                Text(
                    text = "长按画面目标倍速：${formatSpeed(uiState.boostSpeed)}",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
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

                HorizontalDivider(color = SurfaceElevated)

                Text(
                    text = "应用内自动更新",
                    color = BiliPink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                SettingSwitchRow(
                    title = "启动时自动检查更新",
                    subtitle = "填写下方更新源后，打开 App 时静默检查新版本",
                    checked = uiState.autoCheckUpdate,
                    onCheckedChange = onToggleAutoCheckUpdate
                )
                OutlinedTextField(
                    value = uiState.updateSource,
                    onValueChange = onUpdateSourceChange,
                    label = { Text("更新源（GitHub 仓库或 JSON 链接）", fontSize = 12.sp) },
                    placeholder = {
                        Text("如 yourname/BiliSpeed 或 https://.../version.json", fontSize = 12.sp)
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uiState.downloadProxyPrefix,
                    onValueChange = onDownloadProxyChange,
                    label = { Text("自定义下载加速代理（可选）", fontSize = 12.sp) },
                    placeholder = {
                        Text("留空默认启用内置国内多线路自动加速", fontSize = 12.sp)
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val statusText = when (val st = uiState.updateState) {
                    UpdateUiState.Idle -> "当前版本：v${BuildConfig.VERSION_NAME}（code ${BuildConfig.VERSION_CODE}）"
                    UpdateUiState.Checking -> "正在检查新版本..."
                    is UpdateUiState.UpToDate -> "已是最新版本（v${st.version}）"
                    is UpdateUiState.Available -> "发现新版本：v${st.release.versionName}"
                    is UpdateUiState.Downloading -> "正在下载更新 v${st.release.versionName}..."
                    is UpdateUiState.ReadyToInstall -> "v${st.release.versionName} 已下载完成，等待安装"
                    is UpdateUiState.Error -> "检查失败：${st.message}"
                }
                Text(
                    text = statusText,
                    color = if (uiState.updateState is UpdateUiState.Error) BiliPink else TextSecondary,
                    fontSize = 12.sp
                )
                OutlinedButton(
                    onClick = onCheckUpdateNow,
                    enabled = uiState.updateState !is UpdateUiState.Checking &&
                        uiState.updateState !is UpdateUiState.Downloading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (uiState.updateState is UpdateUiState.Checking) "检查中..." else "立即检查更新",
                        color = BiliCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Text(
                    text = "小贴士：在官方 B 站点击「分享 → 更多 → 哔哩极速播」可直接跳转播放；如需 1080P 画质，在网页内登录一次 B 站账号即可持久化保存。",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = BiliPink)
            ) {
                Text("完成", color = Color.White)
            }
        }
    )
}

@Composable
private fun BoostSpeedPickerDialog(
    boostSpeed: Float,
    enabled: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectBoostSpeed: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Text(
                text = "长按视频画面倍速",
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingSwitchRow(
                    title = "启用长按画面加速",
                    subtitle = "在视频画面任意位置长按约 0.3 秒即可加速，松手恢复原倍速",
                    checked = enabled,
                    onCheckedChange = onToggleEnabled
                )

                Text(
                    text = "当前长按倍速：${formatSpeed(boostSpeed)}",
                    color = BiliCyan,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SpeedPrefs.BOOST_PRESET_SPEEDS.forEach { speed ->
                        val selected = kotlin.math.abs(boostSpeed - speed) < 0.03f
                        SpeedChip(
                            label = formatSpeed(speed),
                            selected = selected,
                            onClick = { onSelectBoostSpeed(speed) }
                        )
                    }
                }

                Slider(
                    value = boostSpeed,
                    onValueChange = { raw ->
                        val snapped = (raw * 4f).roundToInt() / 4f
                        onSelectBoostSpeed(snapped)
                    },
                    valueRange = 1.5f..8.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = BiliCyan,
                        activeTrackColor = BiliCyan,
                        inactiveTrackColor = SurfaceElevated
                    )
                )

                if (boostSpeed > 4.0f) {
                    Text(
                        text = "提示：部分系统 WebView 超过 4.0x 时可能自动静音，2.5x ~ 4.0x 为最佳有声体验。",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = BiliPink)
            ) {
                Text("确定", color = Color.White)
            }
        }
    )
}

@Composable
private fun AccountDialog(
    onReLogin: () -> Unit,
    onLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Text(
                text = "B 站账号已登录",
                color = ActiveGreen,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Text(
                text = "你的 B 站登录状态已保存在本机，可解锁 1080P 高画质。若在手机版网页上看不到 1080P 选项，点击顶部「移动 → 桌面」切换到桌面版即可选择完整清晰度。",
                color = TextPrimary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = BiliPink)
            ) {
                Text("知道了", color = Color.White)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onReLogin) {
                    Text("切换账号", color = BiliCyan)
                }
                TextButton(onClick = onLogout) {
                    Text("退出登录", color = TextSecondary)
                }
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
                            text = "当前版本：v${BuildConfig.VERSION_NAME} → 最新版本：v${updateState.release.versionName}",
                            color = BiliCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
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
                        if (updateState.needsInstallPermission) {
                            Text(
                                text = "安装包已下载完成！首次应用内更新需要在系统设置中开启「允许安装未知应用」，开启后返回本页面即可一键安装。",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        } else {
                            Text(
                                text = "安装包已校验通过，点击下方按钮立即覆盖安装（B 站登录状态和倍速配置不会丢失）。",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        }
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

private fun formatMb(bytes: Long): String =
    String.format(Locale.US, "%.2f MB", bytes / (1024f * 1024f))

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
            Text(text = subtitle, color = TextSecondary, fontSize = 11.sp, lineHeight = 14.sp)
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
