package com.bilispeed.app.data

import android.content.Context
import android.content.SharedPreferences

class SpeedPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("bilispeed_prefs", Context.MODE_PRIVATE)

    var targetSpeed: Float
        get() = prefs.getFloat(KEY_TARGET_SPEED, DEFAULT_SPEED).coerceIn(MIN_SPEED, MAX_SPEED)
        set(value) = prefs.edit().putFloat(KEY_TARGET_SPEED, value.coerceIn(MIN_SPEED, MAX_SPEED)).apply()

    var boostSpeed: Float
        get() = prefs.getFloat(KEY_BOOST_SPEED, DEFAULT_BOOST_SPEED).coerceIn(MIN_SPEED, MAX_SPEED)
        set(value) = prefs.edit().putFloat(KEY_BOOST_SPEED, value.coerceIn(MIN_SPEED, MAX_SPEED)).apply()

    var lockSpeed: Boolean
        get() = prefs.getBoolean(KEY_LOCK_SPEED, true)
        set(value) = prefs.edit().putBoolean(KEY_LOCK_SPEED, value).apply()

    var desktopMode: Boolean
        get() = prefs.getBoolean(KEY_DESKTOP_MODE_V2, true)
        set(value) = prefs.edit().putBoolean(KEY_DESKTOP_MODE_V2, value).apply()

    var longPressBoostEnabled: Boolean
        get() = prefs.getBoolean(KEY_LONG_PRESS_BOOST_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_LONG_PRESS_BOOST_ENABLED, value).apply()

    var blockAppPrompts: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_APP_PROMPTS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_APP_PROMPTS, value).apply()

    var preservePitch: Boolean
        get() = prefs.getBoolean(KEY_PRESERVE_PITCH, true)
        set(value) = prefs.edit().putBoolean(KEY_PRESERVE_PITCH, value).apply()

    var keepScreenOn: Boolean
        get() = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)
        set(value) = prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, value).apply()

    var autoDetectClipboard: Boolean
        get() = prefs.getBoolean(KEY_AUTO_CLIPBOARD, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_CLIPBOARD, value).apply()

    var updateSource: String
        get() = prefs.getString(KEY_UPDATE_SOURCE, DEFAULT_UPDATE_SOURCE) ?: DEFAULT_UPDATE_SOURCE
        set(value) = prefs.edit().putString(KEY_UPDATE_SOURCE, value.trim()).apply()

    var downloadProxyPrefix: String
        get() = prefs.getString(KEY_DOWNLOAD_PROXY, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_DOWNLOAD_PROXY, value.trim()).apply()

    var autoCheckUpdate: Boolean
        get() = prefs.getBoolean(KEY_AUTO_CHECK_UPDATE, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_CHECK_UPDATE, value).apply()

    var themeMode: Int
        get() = prefs.getInt(KEY_THEME_MODE, THEME_SYSTEM).coerceIn(THEME_SYSTEM, THEME_DARK)
        set(value) = prefs.edit().putInt(KEY_THEME_MODE, value.coerceIn(THEME_SYSTEM, THEME_DARK)).apply()

    var fullscreenBadgeMode: Int
        get() = prefs.getInt(KEY_FULLSCREEN_BADGE_MODE, BADGE_AUTO_EDGE).coerceIn(BADGE_AUTO_EDGE, BADGE_HIDDEN)
        set(value) = prefs.edit().putInt(KEY_FULLSCREEN_BADGE_MODE, value.coerceIn(BADGE_AUTO_EDGE, BADGE_HIDDEN)).apply()

    // Subtitle vertical offset from bottom in px (0..180, default 16)
    var subtitleBottomPx: Int
        get() = prefs.getInt(KEY_SUBTITLE_BOTTOM_PX, 16).coerceIn(0, 180)
        set(value) = prefs.edit().putInt(KEY_SUBTITLE_BOTTOM_PX, value.coerceIn(0, 180)).apply()

    // Subtitle background alpha (0f = fully transparent with clean outline, up to 0.85f)
    var subtitleBgAlpha: Float
        get() = prefs.getFloat(KEY_SUBTITLE_BG_ALPHA, 0.0f).coerceIn(0f, 0.85f)
        set(value) = prefs.edit().putFloat(KEY_SUBTITLE_BG_ALPHA, value.coerceIn(0f, 0.85f)).apply()

    // Subtitle font scale (0.75f..1.5f)
    var subtitleFontScale: Float
        get() = prefs.getFloat(KEY_SUBTITLE_FONT_SCALE, 1.0f).coerceIn(0.75f, 1.5f)
        set(value) = prefs.edit().putFloat(KEY_SUBTITLE_FONT_SCALE, value.coerceIn(0.75f, 1.5f)).apply()

    // Video aspect fill mode in fullscreen: false = contain (fit), true = cover (fill screen)
    var videoFillCover: Boolean
        get() = prefs.getBoolean(KEY_VIDEO_FILL_COVER, false)
        set(value) = prefs.edit().putBoolean(KEY_VIDEO_FILL_COVER, value).apply()

    companion object {
        const val MIN_SPEED = 0.25f
        const val MAX_SPEED = 8.0f
        const val DEFAULT_SPEED = 2.5f
        const val DEFAULT_BOOST_SPEED = 4.0f
        const val DEFAULT_UPDATE_SOURCE = "jjzz118/BiliSpeed"

        const val THEME_SYSTEM = 0
        const val THEME_LIGHT = 1
        const val THEME_DARK = 2

        const val BADGE_AUTO_EDGE = 0
        const val BADGE_ALWAYS = 1
        const val BADGE_HIDDEN = 2

        val PRESET_SPEEDS = listOf(1.0f, 1.5f, 2.0f, 2.5f, 3.0f, 3.5f, 4.0f, 5.0f)
        val BOOST_PRESET_SPEEDS = listOf(2.0f, 2.5f, 3.0f, 3.5f, 4.0f, 5.0f, 6.0f)

        private const val KEY_TARGET_SPEED = "target_speed"
        private const val KEY_BOOST_SPEED = "boost_speed"
        private const val KEY_LOCK_SPEED = "lock_speed"
        private const val KEY_DESKTOP_MODE_V2 = "desktop_mode_v2"
        private const val KEY_LONG_PRESS_BOOST_ENABLED = "long_press_boost_enabled"
        private const val KEY_BLOCK_APP_PROMPTS = "block_app_prompts"
        private const val KEY_PRESERVE_PITCH = "preserve_pitch"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_AUTO_CLIPBOARD = "auto_clipboard"
        private const val KEY_UPDATE_SOURCE = "update_source"
        private const val KEY_DOWNLOAD_PROXY = "download_proxy"
        private const val KEY_AUTO_CHECK_UPDATE = "auto_check_update"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_FULLSCREEN_BADGE_MODE = "fullscreen_badge_mode"
        private const val KEY_SUBTITLE_BOTTOM_PX = "subtitle_bottom_px"
        private const val KEY_SUBTITLE_BG_ALPHA = "subtitle_bg_alpha"
        private const val KEY_SUBTITLE_FONT_SCALE = "subtitle_font_scale"
        private const val KEY_VIDEO_FILL_COVER = "video_fill_cover"
    }
}
