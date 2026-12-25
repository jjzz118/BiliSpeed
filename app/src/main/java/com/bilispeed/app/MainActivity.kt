package com.bilispeed.app

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.bilispeed.app.data.PlaybackHistoryStore
import com.bilispeed.app.data.SpeedPrefs
import com.bilispeed.app.ui.BiliSpeedScreen
import com.bilispeed.app.ui.PlayerUiState
import com.bilispeed.app.ui.UpdateUiState
import com.bilispeed.app.ui.theme.BiliSpeedTheme
import com.bilispeed.app.ui.theme.LocalBiliColors
import com.bilispeed.app.update.AppUpdater
import com.bilispeed.app.update.ReleaseInfo
import com.bilispeed.app.update.UpdateCheckResult
import com.bilispeed.app.util.BiliUrlParser
import com.bilispeed.app.web.BiliAccountDanmakuApi
import com.bilispeed.app.web.BiliWebBridge
import com.bilispeed.app.web.CloudDanmakuResult
import com.bilispeed.app.web.CloudDanmakuRule
import com.bilispeed.app.web.MediaPlaybackState
import com.bilispeed.app.web.PlayerDisplayConfig
import com.bilispeed.app.web.SpeedScriptInjector
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    private lateinit var prefs: SpeedPrefs
    private lateinit var historyStore: PlaybackHistoryStore
    private lateinit var webView: WebView

    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var lastHandledClipboardUrl: String? = null
    private var lastResumedVideoKey: String? = null
    private var lastCommittedDuration = 0.0
    private var lastCommittedTime = 0.0
    private var pendingSwitchKey: String? = null
    private var pendingSwitchSinceMs = 0L
    private var lastSavedHistoryMs = 0L
    private var resumePromptHideJob: Job? = null
    private var updateDownloadJob: Job? = null
    private var pendingInstallApk: File? = null
    private var pendingInstallRelease: ReleaseInfo? = null
    private var awaitingInstallPermission = false
    private var lastAppliedBrightness = -1f
    private var lastBrightnessApplyMs = 0L
    private var cachedAudioManager: AudioManager? = null
    private var cachedMaxMusicVolume = -1
    private var lastAppliedVolumeStep = -1

    private var uiState by mutableStateOf(PlayerUiState())
    private var mediaState by mutableStateOf(MediaPlaybackState())
    private var noisyReceiverRegistered = false
    private var hasAudioFocus = false
    private var pausedByTransientFocusLoss = false
    private var audioFocusRequest: AudioFocusRequest? = null

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        runOnUiThread {
            when (focusChange) {
                AudioManager.AUDIOFOCUS_LOSS -> {
                    hasAudioFocus = false
                    pausedByTransientFocusLoss = false
                    if (mediaState.hasVideo && mediaState.isPlaying) {
                        mediaState = mediaState.copy(isPlaying = false)
                        webView.evaluateJavascript(SpeedScriptInjector.buildPauseAllMediaScript(), null)
                    }
                }
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                    if (mediaState.hasVideo && mediaState.isPlaying) {
                        pausedByTransientFocusLoss = true
                        mediaState = mediaState.copy(isPlaying = false)
                        webView.evaluateJavascript(SpeedScriptInjector.buildPauseAllMediaScript(), null)
                    }
                }
                AudioManager.AUDIOFOCUS_GAIN -> {
                    hasAudioFocus = true
                    if (pausedByTransientFocusLoss && mediaState.hasVideo) {
                        pausedByTransientFocusLoss = false
                        mediaState = mediaState.copy(isPlaying = true)
                        webView.evaluateJavascript(SpeedScriptInjector.buildKeepBackgroundPlaybackScript(), null)
                    }
                }
            }
        }
    }

    // Automatically pause playback if wired headset is unplugged or Bluetooth earbuds disconnect
    private val audioBecomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY &&
                mediaState.hasVideo &&
                mediaState.isPlaying
            ) {
                mediaState = mediaState.copy(isPlaying = false)
                abandonMediaAudioFocus()
                webView.evaluateJavascript(SpeedScriptInjector.buildPauseAllMediaScript(), null)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Hardware volume keys always control media volume (never ringtone) while in BiliSpeed
        volumeControlStream = AudioManager.STREAM_MUSIC

        prefs = SpeedPrefs(this)
        historyStore = PlaybackHistoryStore(this)
        lifecycleScope.launch(Dispatchers.IO) {
            historyStore.preload()
        }
        uiState = PlayerUiState(
            targetSpeed = prefs.targetSpeed,
            boostSpeed = prefs.boostSpeed,
            longPressBoostEnabled = prefs.longPressBoostEnabled,
            lockSpeed = prefs.lockSpeed,
            desktopMode = prefs.desktopMode,
            blockAppPrompts = prefs.blockAppPrompts,
            preservePitch = prefs.preservePitch,
            keepScreenOn = prefs.keepScreenOn,
            autoDetectClipboard = prefs.autoDetectClipboard,
            zoneDoubleTapSeek = prefs.zoneDoubleTapSeek,
            autoNextEpisode = prefs.autoNextEpisode,
            rememberPlaybackProgress = prefs.rememberPlaybackProgress,
            backgroundAudioEnabled = prefs.backgroundAudioEnabled,
            themeMode = prefs.themeMode,
            fullscreenBadgeMode = prefs.fullscreenBadgeMode,
            displayConfig = PlayerDisplayConfig(
                subtitleBottomPx = prefs.subtitleBottomPx,
                subtitleBgAlpha = prefs.subtitleBgAlpha,
                subtitleFontScale = prefs.subtitleFontScale,
                videoFillCover = prefs.videoFillCover,
                danmakuOpacity = prefs.danmakuOpacity,
                danmakuAreaPercent = prefs.danmakuAreaPercent,
                danmakuFontScale = prefs.danmakuFontScale,
                danmakuSpeedScale = prefs.danmakuSpeedScale,
                danmakuAvoidSubtitle = prefs.danmakuAvoidSubtitle,
                danmakuBlockTop = prefs.danmakuBlockTop,
                danmakuBlockBottom = prefs.danmakuBlockBottom,
                danmakuBlockScroll = prefs.danmakuBlockScroll,
                danmakuBlockColor = prefs.danmakuBlockColor,
                danmakuBlockKeywordsEnabled = prefs.danmakuBlockKeywordsEnabled,
                danmakuBlockKeywords = prefs.danmakuBlockKeywords
            ),
            updateSource = prefs.updateSource,
            downloadProxyPrefix = prefs.downloadProxyPrefix,
            autoCheckUpdate = prefs.autoCheckUpdate
        )

        applyKeepScreenOn(uiState.keepScreenOn)
        webView = createConfiguredWebView()
        refreshLoginState()
        ContextCompat.registerReceiver(
            this,
            audioBecomingNoisyReceiver,
            IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        noisyReceiverRegistered = true

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    when {
                        uiState.isFullscreen -> exitFullscreen()
                        uiState.immersiveMode -> uiState = uiState.copy(immersiveMode = false)
                        webView.canGoBack() -> webView.goBack()
                        else -> {
                            isEnabled = false
                            onBackPressedDispatcher.onBackPressed()
                        }
                    }
                }
            }
        )

        val initialUrl = extractUrlFromIntent(intent) ?: BiliUrlParser.homeUrl(uiState.desktopMode)
        loadUrl(initialUrl)

        if (uiState.autoCheckUpdate && uiState.updateSource.isNotBlank()) {
            checkForAppUpdate(silent = true)
        }

        setContent {
            BiliSpeedTheme(themeMode = uiState.themeMode) {
                val colors = LocalBiliColors.current
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    val lightIcons = !colors.isDark && !uiState.isFullscreen
                    controller.isAppearanceLightStatusBars = lightIcons
                    controller.isAppearanceLightNavigationBars = lightIcons
                }
                BiliSpeedScreen(
                    uiState = uiState,
                    mediaStateProvider = { mediaState },
                    webView = webView,
                    onNavigateBack = {
                        if (webView.canGoBack()) webView.goBack()
                    },
                    onNavigateHome = {
                        loadUrl(BiliUrlParser.homeUrl(uiState.desktopMode))
                    },
                    onReload = {
                        webView.reload()
                    },
                    onLoadInput = { input ->
                        val url = BiliUrlParser.parseUserInput(input, uiState.desktopMode)
                        loadUrl(url)
                    },
                    onReadClipboardText = { readClipboardText() },
                    onSelectSpeed = { speed -> updateTargetSpeed(speed) },
                    onToggleLongPressBoost = { enabled ->
                        prefs.longPressBoostEnabled = enabled
                        uiState = uiState.copy(longPressBoostEnabled = enabled)
                        pushSpeedConfigToPage()
                    },
                    onBoostSpeedChange = { speed -> updateBoostSpeed(speed) },
                    onSeekDelta = { delta ->
                        webView.evaluateJavascript(SpeedScriptInjector.buildSeekScript(delta), null)
                    },
                    onSeekTo = { seconds ->
                        webView.evaluateJavascript(SpeedScriptInjector.buildSetTimeScript(seconds), null)
                    },
                    onTogglePlay = {
                        mediaState = mediaState.copy(isPlaying = !mediaState.isPlaying)
                        webView.evaluateJavascript(SpeedScriptInjector.buildTogglePlayScript(), null)
                    },
                    onExitFullscreen = {
                        exitFullscreen()
                    },
                    onToggleFullscreenOrientation = {
                        val nextPortrait = !uiState.isPortraitFullscreen
                        uiState = uiState.copy(isPortraitFullscreen = nextPortrait)
                        requestedOrientation = if (nextPortrait) {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        }
                    },
                    onRestartFromZero = {
                        resumePromptHideJob?.cancel()
                        uiState = uiState.copy(resumePromptSec = null)
                        val key = PlaybackHistoryStore.extractVideoKey(webView.url ?: uiState.currentUrl)
                        if (key != null) historyStore.clearRecord(key)
                        webView.evaluateJavascript(SpeedScriptInjector.buildSetTimeScript(0.0), null)
                    },
                    onDismissResumePrompt = {
                        resumePromptHideJob?.cancel()
                        uiState = uiState.copy(resumePromptSec = null)
                    },
                    onLongPressBoostOverride = { active ->
                        webView.evaluateJavascript(SpeedScriptInjector.buildSetBoostOverrideScript(active), null)
                    },
                    onToggleDanmaku = { visible ->
                        mediaState = mediaState.copy(danmakuVisible = visible)
                        webView.evaluateJavascript(SpeedScriptInjector.buildSetDanmakuVisibleScript(visible), null)
                    },
                    onSelectQuality = { index ->
                        webView.evaluateJavascript(SpeedScriptInjector.buildSelectQualityScript(index), null)
                    },
                    onSelectSubtitle = { index ->
                        webView.evaluateJavascript(SpeedScriptInjector.buildSelectSubtitleScript(index), null)
                    },
                    onUpdateDisplayConfig = { next ->
                        updateDisplayConfig(next)
                    },
                    onRefreshCloudDanmakuRules = {
                        refreshCloudDanmakuRules(force = true)
                    },
                    onAddCloudDanmakuRules = { raw ->
                        addCloudDanmakuRules(raw)
                    },
                    onDeleteCloudDanmakuRule = { rule ->
                        deleteCloudDanmakuRule(rule)
                    },
                    onFsControlsVisibleChange = { visible ->
                        webView.evaluateJavascript(SpeedScriptInjector.buildSetFsControlsVisibleScript(visible), null)
                    },
                    onSelectEpisode = { index ->
                        webView.evaluateJavascript(SpeedScriptInjector.buildSelectEpisodeScript(index), null)
                    },
                    onNextEpisode = {
                        webView.evaluateJavascript(SpeedScriptInjector.buildNextEpisodeScript(), null)
                    },
                    getBrightness = { readCurrentBrightness() },
                    setBrightness = { fraction -> applyScreenBrightness(fraction) },
                    getVolume = { readCurrentMediaVolume() },
                    setVolume = { fraction -> applyMediaVolume(fraction) },
                    onToggleImmersiveMode = {
                        uiState = uiState.copy(immersiveMode = !uiState.immersiveMode)
                    },
                    onToggleDesktopMode = { toggleDesktopMode() },
                    onThemeModeChange = { mode ->
                        prefs.themeMode = mode
                        uiState = uiState.copy(themeMode = mode)
                    },
                    onToggleLockSpeed = { enabled ->
                        prefs.lockSpeed = enabled
                        uiState = uiState.copy(lockSpeed = enabled)
                        pushSpeedConfigToPage()
                    },
                    onToggleBlockAppPrompts = { enabled ->
                        prefs.blockAppPrompts = enabled
                        uiState = uiState.copy(blockAppPrompts = enabled)
                        pushSpeedConfigToPage()
                    },
                    onTogglePreservePitch = { enabled ->
                        prefs.preservePitch = enabled
                        uiState = uiState.copy(preservePitch = enabled)
                        pushSpeedConfigToPage()
                    },
                    onToggleKeepScreenOn = { enabled ->
                        prefs.keepScreenOn = enabled
                        uiState = uiState.copy(keepScreenOn = enabled)
                        applyKeepScreenOn(enabled)
                    },
                    onToggleAutoClipboard = { enabled ->
                        prefs.autoDetectClipboard = enabled
                        uiState = uiState.copy(
                            autoDetectClipboard = enabled,
                            clipboardHintUrl = if (enabled) uiState.clipboardHintUrl else null
                        )
                    },
                    onToggleZoneDoubleTapSeek = { enabled ->
                        prefs.zoneDoubleTapSeek = enabled
                        uiState = uiState.copy(zoneDoubleTapSeek = enabled)
                    },
                    onToggleAutoNextEpisode = { enabled ->
                        prefs.autoNextEpisode = enabled
                        uiState = uiState.copy(autoNextEpisode = enabled)
                    },
                    onToggleRememberPlayback = { enabled ->
                        prefs.rememberPlaybackProgress = enabled
                        uiState = uiState.copy(
                            rememberPlaybackProgress = enabled,
                            resumePromptSec = if (enabled) uiState.resumePromptSec else null
                        )
                    },
                    onToggleBackgroundAudio = { enabled ->
                        prefs.backgroundAudioEnabled = enabled
                        uiState = uiState.copy(backgroundAudioEnabled = enabled)
                    },
                    onRefreshCacheSize = { refreshWebCacheSize() },
                    onClearWebCache = { clearWebCacheKeepingCookies() },
                    onAcceptClipboardUrl = {
                        val url = uiState.clipboardHintUrl
                        uiState = uiState.copy(clipboardHintUrl = null)
                        if (!url.isNullOrBlank()) {
                            lastHandledClipboardUrl = url
                            loadUrl(url)
                        }
                    },
                    onDismissClipboardUrl = {
                        lastHandledClipboardUrl = uiState.clipboardHintUrl
                        uiState = uiState.copy(clipboardHintUrl = null)
                    },
                    onUpdateSourceChange = { value ->
                        prefs.updateSource = value
                        uiState = uiState.copy(updateSource = value)
                    },
                    onDownloadProxyChange = { value ->
                        prefs.downloadProxyPrefix = value
                        uiState = uiState.copy(downloadProxyPrefix = value)
                    },
                    onToggleAutoCheckUpdate = { enabled ->
                        prefs.autoCheckUpdate = enabled
                        uiState = uiState.copy(autoCheckUpdate = enabled)
                    },
                    onCheckUpdateNow = {
                        checkForAppUpdate(silent = false)
                    },
                    onStartDownloadUpdate = { release ->
                        startUpdateDownload(release)
                    },
                    onCancelDownloadUpdate = {
                        cancelUpdateDownload()
                    },
                    onOpenBrowserDownload = { release ->
                        AppUpdater.openExternalDownload(this, release, uiState.downloadProxyPrefix)
                    },
                    onInstallDownloadedApk = {
                        triggerPendingApkInstall()
                    },
                    onOpenInstallPermissionSettings = {
                        awaitingInstallPermission = true
                        startActivity(AppUpdater.createUnknownSourcesSettingsIntent(this))
                    },
                    onDismissUpdateDialog = {
                        uiState = uiState.copy(showUpdateDialog = false)
                    },
                    onOpenLogin = {
                        openBilibiliLogin()
                    },
                    onLogout = {
                        logoutBilibili()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val url = extractUrlFromIntent(intent)
        if (!url.isNullOrBlank()) {
            if (uiState.isFullscreen) exitFullscreen()
            loadUrl(url)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            if (uiState.isFullscreen) {
                hideSystemBars()
            }
            if (uiState.autoDetectClipboard) {
                checkClipboardForBilibiliLink()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
        if (awaitingInstallPermission) {
            awaitingInstallPermission = false
            val apk = pendingInstallApk
            val release = pendingInstallRelease
            if (apk != null && apk.exists() && release != null) {
                val canInstall = AppUpdater.canRequestPackageInstalls(this)
                uiState = uiState.copy(
                    updateState = UpdateUiState.ReadyToInstall(
                        release = release,
                        apkFile = apk,
                        needsInstallPermission = !canInstall
                    ),
                    showUpdateDialog = true
                )
                if (canInstall) {
                    AppUpdater.installApk(this, apk)
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { CookieManager.getInstance().flush() }
        }
        val keepAudioInBg = uiState.backgroundAudioEnabled && mediaState.hasVideo && mediaState.isPlaying
        if (keepAudioInBg) {
            // Keep WebView media pipeline running in background / screen-off when opted in
            webView.postDelayed({
                if (uiState.backgroundAudioEnabled && mediaState.hasVideo && mediaState.isPlaying) {
                    webView.evaluateJavascript(SpeedScriptInjector.buildKeepBackgroundPlaybackScript(), null)
                }
            }, 220L)
        } else {
            abandonMediaAudioFocus()
            webView.onPause()
        }
    }

    override fun onDestroy() {
        abandonMediaAudioFocus()
        if (noisyReceiverRegistered) {
            runCatching { unregisterReceiver(audioBecomingNoisyReceiver) }
            noisyReceiverRegistered = false
        }
        updateDownloadJob?.cancel()
        if (uiState.isFullscreen) {
            customViewCallback?.onCustomViewHidden()
            customViewCallback = null
        }
        webView.stopLoading()
        webView.removeJavascriptInterface("BiliSpeedBridge")
        webView.destroy()
        super.onDestroy()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(): WebView {
        return WebView(this).apply {
            val webViewInstance = this
            // Suppress Android WebView's native long-press selection / popup menu on video areas
            // while still allowing long-press paste inside editable text fields.
            isHapticFeedbackEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            setOnLongClickListener { view ->
                val hit = (view as? WebView)?.hitTestResult
                val isEditable = hit?.type == WebView.HitTestResult.EDIT_TEXT_TYPE
                !isEditable
            }
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                cacheMode = WebSettings.LOAD_DEFAULT
                mediaPlaybackRequiresUserGesture = false
                useWideViewPort = true
                loadWithOverviewMode = true
                builtInZoomControls = true
                displayZoomControls = false
                allowContentAccess = true
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                userAgentString = if (uiState.desktopMode) {
                    SpeedScriptInjector.DESKTOP_USER_AGENT
                } else {
                    SpeedScriptInjector.MOBILE_USER_AGENT
                }
            }

            CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(webViewInstance, true)
            }

            addJavascriptInterface(
                BiliWebBridge { state ->
                    runOnUiThread {
                        mediaState = state
                        if (state.hasVideo && state.isPlaying) {
                            requestMediaAudioFocus()
                        } else if (!state.hasVideo || (!state.isPlaying && !pausedByTransientFocusLoss)) {
                            abandonMediaAudioFocus()
                        }
                        if (state.videoTitle.isNotBlank() && state.videoTitle != uiState.pageTitle) {
                            uiState = uiState.copy(pageTitle = state.videoTitle)
                        }
                        handleLocalPlaybackMemory(state)
                    }
                },
                "BiliSpeedBridge"
            )

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val url = request?.url?.toString() ?: return false
                    // Block bilibili://, intent://, market:// etc. so we stay in BiliSpeed
                    return BiliUrlParser.isExternalAppScheme(url)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    uiState = uiState.copy(
                        currentUrl = url.orEmpty(),
                        canGoBack = view?.canGoBack() == true
                    )
                    refreshLoginState()
                    injectSpeedScript(view)
                }

                override fun doUpdateVisitedHistory(
                    view: WebView?,
                    url: String?,
                    isReload: Boolean
                ) {
                    super.doUpdateVisitedHistory(view, url, isReload)
                    uiState = uiState.copy(
                        currentUrl = url.orEmpty(),
                        canGoBack = view?.canGoBack() == true
                    )
                    refreshLoginState()
                    injectSpeedScript(view)
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    if (newProgress != uiState.loadProgress) {
                        uiState = uiState.copy(loadProgress = newProgress)
                    }
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank() && title != uiState.pageTitle) {
                        uiState = uiState.copy(pageTitle = title)
                    }
                }

                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (view == null) return
                    if (uiState.isFullscreen) {
                        callback?.onCustomViewHidden()
                        return
                    }
                    customViewCallback = callback
                    val portraitVideo = mediaState.isPortraitVideo
                    uiState = uiState.copy(
                        isFullscreen = true,
                        isPortraitFullscreen = portraitVideo,
                        fullscreenView = view
                    )
                    requestedOrientation = if (portraitVideo) {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    }
                    hideSystemBars()
                    webView.evaluateJavascript(SpeedScriptInjector.buildSetNativeFsModeScript(true), null)
                }

                override fun onHideCustomView() {
                    exitFullscreen()
                }
            }
        }
    }

    private fun exitFullscreen() {
        val cb = customViewCallback
        customViewCallback = null
        uiState = uiState.copy(
            isFullscreen = false,
            isPortraitFullscreen = false,
            fullscreenView = null
        )
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        // Restore system brightness management when leaving fullscreen player
        lastAppliedBrightness = -1f
        lastAppliedVolumeStep = -1
        window.attributes = window.attributes.apply {
            screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        showSystemBars()
        webView.evaluateJavascript(SpeedScriptInjector.buildSetNativeFsModeScript(false), null)
        cb?.onCustomViewHidden()
    }

    private fun readCurrentBrightness(): Float {
        val current = window.attributes.screenBrightness
        if (current in 0f..1f) return current
        return try {
            val sys = Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
            (sys / 255f).coerceIn(0.05f, 1.0f)
        } catch (_: Exception) {
            0.5f
        }
    }

    private fun applyScreenBrightness(fraction: Float) {
        val clamped = fraction.coerceIn(0.02f, 1.0f)
        val now = android.os.SystemClock.uptimeMillis()
        val isBoundary = clamped <= 0.025f || clamped >= 0.995f
        if (!isBoundary &&
            lastAppliedBrightness >= 0f &&
            (abs(clamped - lastAppliedBrightness) < 0.015f || now - lastBrightnessApplyMs < 24L)
        ) {
            return
        }
        lastAppliedBrightness = clamped
        lastBrightnessApplyMs = now
        val lp = window.attributes
        lp.screenBrightness = clamped
        window.attributes = lp
    }

    private fun getMusicAudioManager(): AudioManager? {
        if (cachedAudioManager == null) {
            cachedAudioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        }
        return cachedAudioManager
    }

    @Suppress("DEPRECATION")
    private fun requestMediaAudioFocus() {
        if (hasAudioFocus) return
        val am = getMusicAudioManager() ?: return
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                        .build()
                )
                .setOnAudioFocusChangeListener(audioFocusChangeListener)
                .build()
                .also { audioFocusRequest = it }
            am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            am.requestAudioFocus(
                audioFocusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
        hasAudioFocus = granted
    }

    @Suppress("DEPRECATION")
    private fun abandonMediaAudioFocus() {
        if (!hasAudioFocus && audioFocusRequest == null) return
        val am = getMusicAudioManager()
        if (am != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                am.abandonAudioFocus(audioFocusChangeListener)
            }
        }
        hasAudioFocus = false
        pausedByTransientFocusLoss = false
    }

    private fun readCurrentMediaVolume(): Float {
        val am = getMusicAudioManager() ?: return 0.5f
        if (cachedMaxMusicVolume <= 0) {
            cachedMaxMusicVolume = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        }
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        lastAppliedVolumeStep = cur
        return (cur.toFloat() / cachedMaxMusicVolume.toFloat()).coerceIn(0f, 1f)
    }

    private fun applyMediaVolume(fraction: Float) {
        val am = getMusicAudioManager() ?: return
        if (cachedMaxMusicVolume <= 0) {
            cachedMaxMusicVolume = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        }
        val target = (fraction.coerceIn(0f, 1f) * cachedMaxMusicVolume)
            .roundToInt()
            .coerceIn(0, cachedMaxMusicVolume)
        if (target == lastAppliedVolumeStep) return
        lastAppliedVolumeStep = target
        am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    private fun showSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.show(WindowInsetsCompat.Type.systemBars())
    }

    private fun applyKeepScreenOn(enabled: Boolean) {
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun loadUrl(url: String) {
        uiState = uiState.copy(currentUrl = url)
        webView.loadUrl(url)
    }

    private fun updateTargetSpeed(speed: Float) {
        val clamped = speed.coerceIn(SpeedPrefs.MIN_SPEED, SpeedPrefs.MAX_SPEED)
        prefs.targetSpeed = clamped
        uiState = uiState.copy(targetSpeed = clamped)
        pushSpeedConfigToPage()
    }

    private fun updateBoostSpeed(speed: Float) {
        val clamped = speed.coerceIn(SpeedPrefs.MIN_SPEED, SpeedPrefs.MAX_SPEED)
        prefs.boostSpeed = clamped
        uiState = uiState.copy(boostSpeed = clamped)
        pushSpeedConfigToPage()
    }

    private fun toggleDesktopMode() {
        val nextDesktop = !uiState.desktopMode
        prefs.desktopMode = nextDesktop
        uiState = uiState.copy(desktopMode = nextDesktop)

        webView.settings.userAgentString = if (nextDesktop) {
            SpeedScriptInjector.DESKTOP_USER_AGENT
        } else {
            SpeedScriptInjector.MOBILE_USER_AGENT
        }

        val current = webView.url ?: uiState.currentUrl
        val targetUrl = BiliUrlParser.convertUrlForMode(current, nextDesktop)
        loadUrl(targetUrl)
    }

    private fun updateDisplayConfig(next: PlayerDisplayConfig) {
        val sanitized = next.copy(
            subtitleBottomPx = next.subtitleBottomPx.coerceIn(0, 180),
            subtitleBgAlpha = next.subtitleBgAlpha.coerceIn(0f, 0.85f),
            subtitleFontScale = next.subtitleFontScale.coerceIn(0.75f, 1.5f),
            danmakuOpacity = next.danmakuOpacity.coerceIn(0.10f, 1.0f),
            danmakuAreaPercent = next.danmakuAreaPercent.coerceIn(25, 100),
            danmakuFontScale = next.danmakuFontScale.coerceIn(0.60f, 1.50f),
            danmakuSpeedScale = next.danmakuSpeedScale.coerceIn(0.50f, 2.00f),
            danmakuBlockKeywords = SpeedPrefs.sanitizeDanmakuKeywords(next.danmakuBlockKeywords)
        )
        prefs.subtitleBottomPx = sanitized.subtitleBottomPx
        prefs.subtitleBgAlpha = sanitized.subtitleBgAlpha
        prefs.subtitleFontScale = sanitized.subtitleFontScale
        prefs.videoFillCover = sanitized.videoFillCover
        prefs.danmakuOpacity = sanitized.danmakuOpacity
        prefs.danmakuAreaPercent = sanitized.danmakuAreaPercent
        prefs.danmakuFontScale = sanitized.danmakuFontScale
        prefs.danmakuSpeedScale = sanitized.danmakuSpeedScale
        prefs.danmakuAvoidSubtitle = sanitized.danmakuAvoidSubtitle
        prefs.danmakuBlockTop = sanitized.danmakuBlockTop
        prefs.danmakuBlockBottom = sanitized.danmakuBlockBottom
        prefs.danmakuBlockScroll = sanitized.danmakuBlockScroll
        prefs.danmakuBlockColor = sanitized.danmakuBlockColor
        prefs.danmakuBlockKeywordsEnabled = sanitized.danmakuBlockKeywordsEnabled
        prefs.danmakuBlockKeywords = sanitized.danmakuBlockKeywords
        uiState = uiState.copy(displayConfig = sanitized)
        pushSpeedConfigToPage()
    }

    private fun effectiveDisplayConfigForPage(): PlayerDisplayConfig {
        val base = uiState.displayConfig
        val localList = if (base.danmakuBlockKeywordsEnabled) base.danmakuBlockKeywords else emptyList()
        val cloudList = uiState.cloudDanmakuRules
            .filter { it.isKeywordOrRegex }
            .map { it.displayText }
        val merged = SpeedPrefs.sanitizeDanmakuKeywords(localList + cloudList)
        return base.copy(
            danmakuBlockKeywordsEnabled = merged.isNotEmpty(),
            danmakuBlockKeywords = merged
        )
    }

    private fun injectSpeedScript(view: WebView?) {
        view?.evaluateJavascript(
            SpeedScriptInjector.buildInitAndApplyScript(
                speed = uiState.targetSpeed,
                boostSpeed = uiState.boostSpeed,
                longPressBoostEnabled = uiState.longPressBoostEnabled,
                lockSpeed = uiState.lockSpeed,
                preservePitch = uiState.preservePitch,
                blockAppPrompts = uiState.blockAppPrompts,
                display = effectiveDisplayConfigForPage()
            ),
            null
        )
    }

    private fun pushSpeedConfigToPage() {
        webView.evaluateJavascript(
            SpeedScriptInjector.buildUpdateConfigScript(
                speed = uiState.targetSpeed,
                boostSpeed = uiState.boostSpeed,
                longPressBoostEnabled = uiState.longPressBoostEnabled,
                lockSpeed = uiState.lockSpeed,
                preservePitch = uiState.preservePitch,
                blockAppPrompts = uiState.blockAppPrompts,
                display = effectiveDisplayConfigForPage()
            ),
            null
        )
    }

    private fun extractUrlFromIntent(intent: Intent?): String? {
        if (intent == null) return null
        return when (intent.action) {
            Intent.ACTION_SEND -> {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                BiliUrlParser.extractBilibiliUrl(sharedText, uiState.desktopMode)
            }
            Intent.ACTION_VIEW -> {
                val data = intent.dataString
                BiliUrlParser.extractBilibiliUrl(data, uiState.desktopMode) ?: data
            }
            else -> null
        }
    }

    private fun readClipboardText(): String? {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0).coerceToText(this)?.toString()
    }

    private fun checkClipboardForBilibiliLink() {
        val raw = readClipboardText() ?: return
        val extracted = BiliUrlParser.extractBilibiliUrl(raw, uiState.desktopMode) ?: return
        if (extracted != lastHandledClipboardUrl && extracted != uiState.currentUrl) {
            uiState = uiState.copy(clipboardHintUrl = extracted)
        }
    }

    private fun checkForAppUpdate(silent: Boolean) {
        val source = uiState.updateSource.trim()
        if (source.isEmpty()) {
            if (!silent) {
                uiState = uiState.copy(
                    updateState = UpdateUiState.Error("请先在上方填写更新源（如 GitHub 仓库 user/BiliSpeed 或 version.json 链接）")
                )
            }
            return
        }

        if (!silent) {
            uiState = uiState.copy(updateState = UpdateUiState.Checking)
        }

        lifecycleScope.launch {
            when (
                val result = AppUpdater.checkForUpdate(
                    source = source,
                    proxyPrefix = uiState.downloadProxyPrefix,
                    currentVersionName = BuildConfig.VERSION_NAME,
                    currentVersionCode = BuildConfig.VERSION_CODE
                )
            ) {
                is UpdateCheckResult.UpdateAvailable -> {
                    uiState = uiState.copy(
                        updateState = UpdateUiState.Available(result.release),
                        showUpdateDialog = true
                    )
                }
                is UpdateCheckResult.UpToDate -> {
                    if (!silent) {
                        uiState = uiState.copy(
                            updateState = UpdateUiState.UpToDate(result.latestVersion)
                        )
                    }
                }
                UpdateCheckResult.NotConfigured -> {
                    if (!silent) {
                        uiState = uiState.copy(
                            updateState = UpdateUiState.Error("更新源格式不正确，请填写 owner/repo 或完整的 http(s) 链接")
                        )
                    }
                }
                is UpdateCheckResult.Error -> {
                    if (!silent) {
                        uiState = uiState.copy(
                            updateState = UpdateUiState.Error(result.message)
                        )
                    }
                }
            }
        }
    }

    private fun startUpdateDownload(release: ReleaseInfo) {
        updateDownloadJob?.cancel()
        uiState = uiState.copy(
            updateState = UpdateUiState.Downloading(release, 0L, -1L),
            showUpdateDialog = true
        )

        updateDownloadJob = lifecycleScope.launch {
            try {
                val apkFile = AppUpdater.downloadApk(
                    context = this@MainActivity,
                    release = release,
                    customProxyPrefix = uiState.downloadProxyPrefix,
                    onProgress = { progress ->
                        runOnUiThread {
                            uiState = uiState.copy(
                                updateState = UpdateUiState.Downloading(
                                    release = release,
                                    downloadedBytes = progress.downloadedBytes,
                                    totalBytes = progress.totalBytes,
                                    speedBytesPerSec = progress.speedBytesPerSec,
                                    activeHost = progress.activeHost,
                                    statusHint = progress.statusHint
                                )
                            )
                        }
                    }
                )
                pendingInstallApk = apkFile
                pendingInstallRelease = release
                val canInstall = AppUpdater.canRequestPackageInstalls(this@MainActivity)
                uiState = uiState.copy(
                    updateState = UpdateUiState.ReadyToInstall(
                        release = release,
                        apkFile = apkFile,
                        needsInstallPermission = !canInstall
                    ),
                    showUpdateDialog = true
                )
                if (canInstall) {
                    AppUpdater.installApk(this@MainActivity, apkFile)
                }
            } catch (_: CancellationException) {
                uiState = uiState.copy(
                    updateState = UpdateUiState.Available(release),
                    showUpdateDialog = false
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    updateState = UpdateUiState.Error(
                        message = e.message ?: "下载更新失败，请重试",
                        release = release
                    ),
                    showUpdateDialog = true
                )
            }
        }
    }

    private fun cancelUpdateDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
    }

    private fun triggerPendingApkInstall() {
        val apk = pendingInstallApk ?: return
        if (!apk.exists()) {
            uiState = uiState.copy(
                updateState = UpdateUiState.Error("安装包缓存已失效，请重新下载", pendingInstallRelease),
                showUpdateDialog = true
            )
            return
        }
        if (AppUpdater.canRequestPackageInstalls(this)) {
            AppUpdater.installApk(this, apk)
        } else {
            awaitingInstallPermission = true
            startActivity(AppUpdater.createUnknownSourcesSettingsIntent(this))
        }
    }

    private fun readBilibiliCookieHeader(): String {
        val cm = CookieManager.getInstance()
        val www = cm.getCookie("https://www.bilibili.com").orEmpty()
        if (www.contains("SESSDATA=")) return www
        val api = cm.getCookie("https://api.bilibili.com").orEmpty()
        if (api.contains("SESSDATA=")) return api
        return cm.getCookie("https://m.bilibili.com").orEmpty()
    }

    private fun refreshCloudDanmakuRules(force: Boolean = false) {
        if (!uiState.isLoggedIn) {
            uiState = uiState.copy(
                cloudDanmakuRules = emptyList(),
                cloudDanmakuLoading = false,
                cloudDanmakuStatus = null
            )
            return
        }
        if (uiState.cloudDanmakuLoading && !force) return
        val cookie = readBilibiliCookieHeader()
        if (!cookie.contains("SESSDATA=")) {
            uiState = uiState.copy(cloudDanmakuStatus = "未检测到登录凭证，请重新登录")
            return
        }
        uiState = uiState.copy(cloudDanmakuLoading = true, cloudDanmakuStatus = null)
        lifecycleScope.launch {
            when (val res = BiliAccountDanmakuApi.fetchRules(cookie)) {
                is CloudDanmakuResult.Success -> {
                    uiState = uiState.copy(
                        cloudDanmakuRules = res.value,
                        cloudDanmakuLoading = false,
                        cloudDanmakuStatus = null
                    )
                    pushSpeedConfigToPage()
                }
                is CloudDanmakuResult.Error -> {
                    uiState = uiState.copy(
                        cloudDanmakuLoading = false,
                        cloudDanmakuStatus = res.message
                    )
                }
            }
        }
    }

    private fun addCloudDanmakuRules(rawInput: String) {
        val items = SpeedPrefs.parseDanmakuKeywordsInput(rawInput)
        if (items.isEmpty()) return
        val cookie = readBilibiliCookieHeader()
        if (!cookie.contains("SESSDATA=")) {
            uiState = uiState.copy(cloudDanmakuStatus = "请先登录 B 站账号后再同步至云端")
            return
        }
        uiState = uiState.copy(cloudDanmakuLoading = true, cloudDanmakuStatus = null)
        lifecycleScope.launch {
            var lastError: String? = null
            for (item in items) {
                when (val res = BiliAccountDanmakuApi.addRule(cookie, item)) {
                    is CloudDanmakuResult.Success -> Unit
                    is CloudDanmakuResult.Error -> lastError = res.message
                }
            }
            when (val fetched = BiliAccountDanmakuApi.fetchRules(cookie)) {
                is CloudDanmakuResult.Success -> {
                    uiState = uiState.copy(
                        cloudDanmakuRules = fetched.value,
                        cloudDanmakuLoading = false,
                        cloudDanmakuStatus = lastError
                    )
                    pushSpeedConfigToPage()
                }
                is CloudDanmakuResult.Error -> {
                    uiState = uiState.copy(
                        cloudDanmakuLoading = false,
                        cloudDanmakuStatus = lastError ?: fetched.message
                    )
                }
            }
        }
    }

    private fun deleteCloudDanmakuRule(rule: CloudDanmakuRule) {
        val cookie = readBilibiliCookieHeader()
        if (!cookie.contains("SESSDATA=")) {
            uiState = uiState.copy(cloudDanmakuStatus = "请先登录 B 站账号")
            return
        }
        uiState = uiState.copy(cloudDanmakuLoading = true, cloudDanmakuStatus = null)
        lifecycleScope.launch {
            when (val res = BiliAccountDanmakuApi.deleteRule(cookie, rule.id)) {
                is CloudDanmakuResult.Success -> {
                    val remaining = uiState.cloudDanmakuRules.filterNot { it.id == rule.id }
                    uiState = uiState.copy(
                        cloudDanmakuRules = remaining,
                        cloudDanmakuLoading = false,
                        cloudDanmakuStatus = null
                    )
                    pushSpeedConfigToPage()
                }
                is CloudDanmakuResult.Error -> {
                    uiState = uiState.copy(
                        cloudDanmakuLoading = false,
                        cloudDanmakuStatus = res.message
                    )
                }
            }
        }
    }

    private fun refreshLoginState() {
        val cm = CookieManager.getInstance()
        val cookies = cm.getCookie("https://www.bilibili.com").orEmpty() +
            ";" + cm.getCookie("https://m.bilibili.com").orEmpty()
        val loggedIn = cookies.contains("SESSDATA=")
        if (loggedIn != uiState.isLoggedIn) {
            uiState = uiState.copy(
                isLoggedIn = loggedIn,
                cloudDanmakuRules = if (loggedIn) uiState.cloudDanmakuRules else emptyList(),
                cloudDanmakuStatus = if (loggedIn) uiState.cloudDanmakuStatus else null
            )
            if (loggedIn) {
                lifecycleScope.launch(Dispatchers.IO) {
                    runCatching { cm.flush() }
                }
                refreshCloudDanmakuRules(force = true)
            }
        }
    }

    private fun openBilibiliLogin() {
        val current = webView.url ?: uiState.currentUrl
        val returnUrl = if (current.isNotBlank() &&
            !current.contains("passport.bilibili.com", ignoreCase = true)
        ) {
            current
        } else {
            BiliUrlParser.homeUrl(uiState.desktopMode)
        }
        val encoded = java.net.URLEncoder.encode(returnUrl, "UTF-8")
        loadUrl("https://passport.bilibili.com/login?gourl=$encoded")
    }

    private fun handleLocalPlaybackMemory(state: MediaPlaybackState) {
        if (!state.hasVideo) {
            // Reset resume key when leaving video pages so re-opening the same video resumes properly
            lastResumedVideoKey = null
            lastCommittedDuration = 0.0
            lastCommittedTime = 0.0
            pendingSwitchKey = null
            pendingSwitchSinceMs = 0L
            if (uiState.resumePromptSec != null) {
                resumePromptHideJob?.cancel()
                uiState = uiState.copy(resumePromptSec = null)
            }
            return
        }
        if (!uiState.rememberPlaybackProgress || state.duration < PlaybackHistoryStore.MIN_DURATION_SEC) {
            return
        }
        val activeUrl = uiState.currentUrl.ifBlank { webView.url.orEmpty() }
        val videoKey = PlaybackHistoryStore.extractVideoKey(activeUrl) ?: return
        val now = android.os.SystemClock.uptimeMillis()

        if (videoKey != lastResumedVideoKey) {
            if (uiState.resumePromptSec != null) {
                resumePromptHideJob?.cancel()
                uiState = uiState.copy(resumePromptSec = null)
            }
            // Guard against SPA transition window where webView.url already points to Video B
            // while <video> is still reporting Video A's old currentTime & duration.
            val looksLikePreviousVideo = lastResumedVideoKey != null &&
                state.currentTime >= 8.0 &&
                lastCommittedDuration > 0.0 &&
                abs(state.duration - lastCommittedDuration) < 1.0 &&
                abs(state.currentTime - lastCommittedTime) < 3.0

            if (looksLikePreviousVideo) {
                if (pendingSwitchKey != videoKey) {
                    pendingSwitchKey = videoKey
                    pendingSwitchSinceMs = now
                }
                if (now - pendingSwitchSinceMs < 2_500L) {
                    return
                }
            }

            pendingSwitchKey = null
            pendingSwitchSinceMs = 0L
            lastResumedVideoKey = videoKey
            lastCommittedDuration = state.duration
            lastCommittedTime = state.currentTime

            val saved = historyStore.getRecord(videoKey)
            if (saved != null &&
                saved.positionSec >= 12.0 &&
                saved.positionSec < state.duration - 12.0 &&
                state.currentTime < 8.0
            ) {
                webView.evaluateJavascript(SpeedScriptInjector.buildSetTimeScript(saved.positionSec), null)
                uiState = uiState.copy(resumePromptSec = saved.positionSec)
                resumePromptHideJob?.cancel()
                resumePromptHideJob = lifecycleScope.launch {
                    delay(6_500L)
                    uiState = uiState.copy(resumePromptSec = null)
                }
                return
            }
        }

        lastCommittedDuration = state.duration
        lastCommittedTime = state.currentTime
        if (state.isEnded || now - lastSavedHistoryMs >= 4_000L) {
            lastSavedHistoryMs = now
            historyStore.saveProgress(videoKey, state.currentTime, state.duration)
        }
    }

    private fun refreshWebCacheSize() {
        lifecycleScope.launch(Dispatchers.IO) {
            val bytes = calculateWebCacheBytes()
            val formatted = formatBytesHuman(bytes)
            withContext(Dispatchers.Main) {
                uiState = uiState.copy(
                    webCacheSizeText = formatted,
                    cacheClearNotice = null
                )
            }
        }
    }

    private fun clearWebCacheKeepingCookies() {
        lifecycleScope.launch {
            val beforeBytes = withContext(Dispatchers.IO) { calculateWebCacheBytes() }
            webView.clearCache(true)
            withContext(Dispatchers.IO) {
                deleteWebCacheFiles()
            }
            val afterBytes = withContext(Dispatchers.IO) { calculateWebCacheBytes() }
            val freed = (beforeBytes - afterBytes).coerceAtLeast(0L)
            uiState = uiState.copy(
                webCacheSizeText = formatBytesHuman(afterBytes),
                cacheClearNotice = "已清理 ${formatBytesHuman(freed)} 缓存（已保留 B 站登录态）"
            )
        }
    }

    private fun getWebCacheDirs(): List<File> {
        val list = mutableListOf<File>()
        cacheDir.listFiles()?.forEach { child ->
            if (child.name != "updates") list.add(child)
        }
        val webViewDir = File(dataDir, "app_webview")
        listOf(
            File(webViewDir, "Default/Cache"),
            File(webViewDir, "Default/Code Cache"),
            File(webViewDir, "Default/GPUCache"),
            File(webViewDir, "Cache")
        ).forEach { dir ->
            if (dir.exists()) list.add(dir)
        }
        return list
    }

    private fun calculateWebCacheBytes(): Long {
        fun dirSize(f: File): Long {
            if (!f.exists()) return 0L
            if (f.isFile) return f.length()
            return f.listFiles()?.sumOf { dirSize(it) } ?: 0L
        }
        return getWebCacheDirs().sumOf { dirSize(it) }
    }

    private fun deleteWebCacheFiles() {
        getWebCacheDirs().forEach { target ->
            try {
                if (target.isDirectory) {
                    target.deleteRecursively()
                } else {
                    target.delete()
                }
            } catch (_: Exception) {
                // Ignore locked files
            }
        }
    }

    private fun formatBytesHuman(bytes: Long): String = when {
        bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
        bytes >= 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024f)
        else -> "0 KB"
    }

    private fun logoutBilibili() {
        val cm = CookieManager.getInstance()
        cm.removeAllCookies {
            cm.flush()
            runOnUiThread {
                uiState = uiState.copy(
                    isLoggedIn = false,
                    cloudDanmakuRules = emptyList(),
                    cloudDanmakuLoading = false,
                    cloudDanmakuStatus = null
                )
                pushSpeedConfigToPage()
                webView.reload()
            }
        }
    }
}
