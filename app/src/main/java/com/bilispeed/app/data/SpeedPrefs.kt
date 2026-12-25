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

    // Native-grade Danmaku settings
    var danmakuOpacity: Float
        get() = prefs.getFloat(KEY_DM_OPACITY, 0.85f).coerceIn(0.10f, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_DM_OPACITY, value.coerceIn(0.10f, 1.0f)).apply()

    var danmakuAreaPercent: Int
        get() = prefs.getInt(KEY_DM_AREA_PERCENT, 100).coerceIn(25, 100)
        set(value) = prefs.edit().putInt(KEY_DM_AREA_PERCENT, value.coerceIn(25, 100)).apply()

    var danmakuFontScale: Float
        get() = prefs.getFloat(KEY_DM_FONT_SCALE, 1.0f).coerceIn(0.60f, 1.50f)
        set(value) = prefs.edit().putFloat(KEY_DM_FONT_SCALE, value.coerceIn(0.60f, 1.50f)).apply()

    var danmakuSpeedScale: Float
        get() = prefs.getFloat(KEY_DM_SPEED_SCALE, 1.0f).coerceIn(0.50f, 2.00f)
        set(value) = prefs.edit().putFloat(KEY_DM_SPEED_SCALE, value.coerceIn(0.50f, 2.00f)).apply()

    var danmakuAvoidSubtitle: Boolean
        get() = prefs.getBoolean(KEY_DM_AVOID_SUBTITLE, true)
        set(value) = prefs.edit().putBoolean(KEY_DM_AVOID_SUBTITLE, value).apply()

    var danmakuBlockTop: Boolean
        get() = prefs.getBoolean(KEY_DM_BLOCK_TOP, false)
        set(value) = prefs.edit().putBoolean(KEY_DM_BLOCK_TOP, value).apply()

    var danmakuBlockBottom: Boolean
        get() = prefs.getBoolean(KEY_DM_BLOCK_BOTTOM, false)
        set(value) = prefs.edit().putBoolean(KEY_DM_BLOCK_BOTTOM, value).apply()

    var danmakuBlockScroll: Boolean
        get() = prefs.getBoolean(KEY_DM_BLOCK_SCROLL, false)
        set(value) = prefs.edit().putBoolean(KEY_DM_BLOCK_SCROLL, value).apply()

    var danmakuBlockColor: Boolean
        get() = prefs.getBoolean(KEY_DM_BLOCK_COLOR, false)
        set(value) = prefs.edit().putBoolean(KEY_DM_BLOCK_COLOR, value).apply()

    var danmakuBlockKeywordsEnabled: Boolean
        get() = prefs.getBoolean(KEY_DM_BLOCK_KEYWORDS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_DM_BLOCK_KEYWORDS_ENABLED, value).apply()

    var danmakuBlockKeywords: List<String>
        get() {
            val raw = prefs.getString(KEY_DM_BLOCK_KEYWORDS, "").orEmpty()
            if (raw.isBlank()) return emptyList()
            return sanitizeDanmakuKeywords(raw.lineSequence().toList())
        }
        set(value) {
            val clean = sanitizeDanmakuKeywords(value)
            prefs.edit().putString(KEY_DM_BLOCK_KEYWORDS, clean.joinToString("\n")).apply()
        }

    // Optional zone double-tap: left -10s / center play-pause / right +10s
    var zoneDoubleTapSeek: Boolean
        get() = prefs.getBoolean(KEY_ZONE_DOUBLE_TAP_SEEK, false)
        set(value) = prefs.edit().putBoolean(KEY_ZONE_DOUBLE_TAP_SEEK, value).apply()

    // Auto-countdown to next episode when video ends
    var autoNextEpisode: Boolean
        get() = prefs.getBoolean(KEY_AUTO_NEXT_EPISODE, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_NEXT_EPISODE, value).apply()

    // Local resume-playback history toggle
    var rememberPlaybackProgress: Boolean
        get() = prefs.getBoolean(KEY_REMEMBER_PLAYBACK, true)
        set(value) = prefs.edit().putBoolean(KEY_REMEMBER_PLAYBACK, value).apply()

    // Keep WebView audio playing when switching apps or turning screen off
    var backgroundAudioEnabled: Boolean
        get() = prefs.getBoolean(KEY_BACKGROUND_AUDIO, false)
        set(value) = prefs.edit().putBoolean(KEY_BACKGROUND_AUDIO, value).apply()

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

        const val MAX_DANMAKU_KEYWORDS = 100
        const val MAX_DANMAKU_KEYWORD_LEN = 40

        fun sanitizeDanmakuKeywords(raw: List<String>): List<String> {
            val seenLower = HashSet<String>()
            val out = ArrayList<String>()
            for (item in raw) {
                val clean = item.replace('\r', ' ').replace('\n', ' ').trim().take(MAX_DANMAKU_KEYWORD_LEN)
                if (clean.isEmpty()) continue
                val key = clean.lowercase()
                if (seenLower.add(key)) {
                    out.add(clean)
                    if (out.size >= MAX_DANMAKU_KEYWORDS) break
                }
            }
            return out
        }

        fun parseDanmakuKeywordsInput(rawInput: String): List<String> {
            if (rawInput.isBlank()) return emptyList()
            val parts = rawInput.split('\n', '\r', ',', '，', ';', '；')
            return sanitizeDanmakuKeywords(parts)
        }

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
        private const val KEY_DM_OPACITY = "dm_opacity"
        private const val KEY_DM_AREA_PERCENT = "dm_area_percent"
        private const val KEY_DM_FONT_SCALE = "dm_font_scale"
        private const val KEY_DM_SPEED_SCALE = "dm_speed_scale"
        private const val KEY_DM_AVOID_SUBTITLE = "dm_avoid_subtitle"
        private const val KEY_DM_BLOCK_TOP = "dm_block_top"
        private const val KEY_DM_BLOCK_BOTTOM = "dm_block_bottom"
        private const val KEY_DM_BLOCK_SCROLL = "dm_block_scroll"
        private const val KEY_DM_BLOCK_COLOR = "dm_block_color"
        private const val KEY_DM_BLOCK_KEYWORDS_ENABLED = "dm_block_keywords_enabled"
        private const val KEY_DM_BLOCK_KEYWORDS = "dm_block_keywords"
        private const val KEY_ZONE_DOUBLE_TAP_SEEK = "zone_double_tap_seek"
        private const val KEY_AUTO_NEXT_EPISODE = "auto_next_episode"
        private const val KEY_REMEMBER_PLAYBACK = "remember_playback_progress"
        private const val KEY_BACKGROUND_AUDIO = "background_audio_enabled"
    }
}
