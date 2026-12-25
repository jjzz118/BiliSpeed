package com.bilispeed.app.web

import androidx.compose.runtime.Immutable
import java.util.Locale

@Immutable
data class PlayerDisplayConfig(
    val subtitleBottomPx: Int = 16,
    val subtitleBgAlpha: Float = 0.0f,
    val subtitleFontScale: Float = 1.0f,
    val videoFillCover: Boolean = false,
    val danmakuOpacity: Float = 0.85f,
    val danmakuAreaPercent: Int = 100,
    val danmakuFontScale: Float = 1.0f,
    val danmakuSpeedScale: Float = 1.0f,
    val danmakuAvoidSubtitle: Boolean = true,
    val danmakuBlockTop: Boolean = false,
    val danmakuBlockBottom: Boolean = false,
    val danmakuBlockScroll: Boolean = false,
    val danmakuBlockColor: Boolean = false,
    val danmakuBlockKeywordsEnabled: Boolean = true,
    val danmakuBlockKeywords: List<String> = emptyList()
)

object SpeedScriptInjector {

    internal fun encodeJsStringArray(items: List<String>): String {
        if (items.isEmpty()) return "[]"
        val sb = StringBuilder("[")
        items.forEachIndexed { idx, raw ->
            if (idx > 0) sb.append(',')
            sb.append('"')
            for (ch in raw) {
                when (ch) {
                    '\\' -> sb.append("\\\\")
                    '"' -> sb.append("\\\"")
                    '\n' -> sb.append("\\n")
                    '\r' -> sb.append("\\r")
                    '\t' -> sb.append("\\t")
                    '<' -> sb.append("\\u003c")
                    '\u2028' -> sb.append("\\u2028")
                    '\u2029' -> sb.append("\\u2029")
                    else -> sb.append(ch)
                }
            }
            sb.append('"')
        }
        sb.append(']')
        return sb.toString()
    }

    const val MOBILE_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    fun buildInitAndApplyScript(
        speed: Float,
        boostSpeed: Float,
        longPressBoostEnabled: Boolean,
        lockSpeed: Boolean,
        preservePitch: Boolean,
        blockAppPrompts: Boolean,
        display: PlayerDisplayConfig = PlayerDisplayConfig()
    ): String {
        val speedStr = String.format(Locale.US, "%.2f", speed)
        val boostStr = String.format(Locale.US, "%.2f", boostSpeed)
        val bgAlphaStr = String.format(Locale.US, "%.2f", display.subtitleBgAlpha)
        val fontScaleStr = String.format(Locale.US, "%.2f", display.subtitleFontScale)
        val dmOpacityStr = String.format(Locale.US, "%.2f", display.danmakuOpacity)
        val dmFontScaleStr = String.format(Locale.US, "%.2f", display.danmakuFontScale)
        val dmSpeedScaleStr = String.format(Locale.US, "%.2f", display.danmakuSpeedScale)
        val dmKeywordsJson = encodeJsStringArray(display.danmakuBlockKeywords)
        return """
            (function() {
                try {
                    window.__biliSpeedCfg = {
                        speed: $speedStr,
                        boostSpeed: $boostStr,
                        longPressBoost: $longPressBoostEnabled,
                        lock: $lockSpeed,
                        preservePitch: $preservePitch,
                        blockAppPrompts: $blockAppPrompts,
                        subBottomPx: ${display.subtitleBottomPx},
                        subBgAlpha: $bgAlphaStr,
                        subFontScale: $fontScaleStr,
                        videoFillCover: ${display.videoFillCover},
                        dmOpacity: $dmOpacityStr,
                        dmAreaPercent: ${display.danmakuAreaPercent},
                        dmFontScale: $dmFontScaleStr,
                        dmSpeedScale: $dmSpeedScaleStr,
                        dmAvoidSubtitle: ${display.danmakuAvoidSubtitle},
                        dmBlockTop: ${display.danmakuBlockTop},
                        dmBlockBottom: ${display.danmakuBlockBottom},
                        dmBlockScroll: ${display.danmakuBlockScroll},
                        dmBlockColor: ${display.danmakuBlockColor},
                        dmBlockKeywordsEnabled: ${display.danmakuBlockKeywordsEnabled},
                        dmBlockKeywords: $dmKeywordsJson
                    };

                    if (typeof window.__biliSpeedBoosting !== 'boolean') {
                        window.__biliSpeedBoosting = false;
                    }
                    if (typeof window.__biliSpeedNativeFsActive !== 'boolean') {
                        window.__biliSpeedNativeFsActive = false;
                    }
                    if (typeof window.__biliSpeedFsControlsVisible !== 'boolean') {
                        window.__biliSpeedFsControlsVisible = false;
                    }

                    function getActiveTargetSpeed() {
                        var cfg = window.__biliSpeedCfg;
                        if (!cfg) return 1.0;
                        return window.__biliSpeedBoosting ? cfg.boostSpeed : cfg.speed;
                    }

                    function formatSpeedLabel(val) {
                        var n = Number(val) || 1.0;
                        if (Math.abs(n - Math.round(n)) < 0.005) return Math.round(n) + '.0x';
                        if (Math.abs(n * 10 - Math.round(n * 10)) < 0.05) return n.toFixed(1) + 'x';
                        return n.toFixed(2) + 'x';
                    }

                    function isVideoElement(el) {
                        return !!(el && (el.tagName === 'VIDEO' || el.tagName === 'BWP-VIDEO'));
                    }

                    function collectMedia(root, out) {
                        if (!root) return;
                        try {
                            var list = root.querySelectorAll ? root.querySelectorAll('video, audio, bwp-video') : [];
                            for (var i = 0; i < list.length; i++) {
                                out.push(list[i]);
                            }
                            // Only inspect shadowRoots on player hosts instead of scanning all 6000+ page DOM nodes
                            var hosts = root.querySelectorAll
                                ? root.querySelectorAll('.bpx-player-container, #bilibili-player, bwp-video, [id*="player"]')
                                : [];
                            for (var j = 0; j < hosts.length; j++) {
                                var el = hosts[j];
                                if (el && el.shadowRoot) {
                                    collectMedia(el.shadowRoot, out);
                                }
                            }
                            var iframes = root.querySelectorAll ? root.querySelectorAll('iframe') : [];
                            for (var k = 0; k < iframes.length; k++) {
                                try {
                                    if (iframes[k].contentDocument) {
                                        collectMedia(iframes[k].contentDocument, out);
                                    }
                                } catch (_) {}
                            }
                        } catch (_) {}
                    }

                    function findPrimaryVideo() {
                        var list = [];
                        collectMedia(document, list);
                        var primary = null;
                        for (var i = 0; i < list.length; i++) {
                            if (isVideoElement(list[i])) {
                                if (!primary || !list[i].paused) primary = list[i];
                            }
                        }
                        if (!primary && list.length > 0) primary = list[0];
                        return { primary: primary, count: list.length };
                    }

                    function findAllDanmakuCheckboxes() {
                        var nodes = [];
                        try {
                            var found = document.querySelectorAll(
                                '.bpx-player-dm-switch input[type="checkbox"], ' +
                                '.bui-danmaku-switch-input, ' +
                                '.bpx-player-dm-root input[type="checkbox"], ' +
                                '.bpx-player-ctrl-dm input[type="checkbox"], ' +
                                '[class*="danmaku-switch"] input[type="checkbox"]'
                            );
                            for (var i = 0; i < found.length; i++) {
                                nodes.push(found[i]);
                            }
                        } catch (_) {}
                        return nodes;
                    }

                    function findDanmakuCheckbox() {
                        var list = findAllDanmakuCheckboxes();
                        return list.length > 0 ? list[0] : null;
                    }

                    function readDanmakuEnabled() {
                        try {
                            if (window.__biliSpeedDanmakuLockUntil && Date.now() < window.__biliSpeedDanmakuLockUntil) {
                                return !!window.__biliSpeedDanmakuTarget;
                            }
                            var hiddenByUs = !!(document.documentElement && document.documentElement.classList.contains('bilispeed-hide-danmaku'));
                            if (hiddenByUs) return false;
                            var list = findAllDanmakuCheckboxes();
                            if (list.length > 0) {
                                for (var i = 0; i < list.length; i++) {
                                    if (list[i].checked) return true;
                                }
                                return false;
                            }
                            if (typeof window.__biliSpeedDanmakuTarget === 'boolean') {
                                return window.__biliSpeedDanmakuTarget;
                            }
                            return true;
                        } catch (_) {
                            return true;
                        }
                    }

                    function readQualityInfo() {
                        var currentLabel = '';
                        var items = [];
                        try {
                            var curEl = document.querySelector('.bpx-player-ctrl-quality-result');
                            if (curEl) currentLabel = (curEl.textContent || '').trim();
                            var nodes = document.querySelectorAll('.bpx-player-ctrl-quality-menu-item');
                            for (var i = 0; i < nodes.length; i++) {
                                var n = nodes[i];
                                var textNode = n.querySelector('.bpx-player-ctrl-quality-text') || n;
                                var label = (textNode.textContent || '').replace(/\s+/g, ' ').trim();
                                var isVip = !!n.querySelector('.bpx-player-ctrl-quality-badge-bigvip');
                                if (isVip && label.indexOf('大会员') === -1) {
                                    label = label + ' VIP';
                                }
                                var active = n.classList.contains('bpx-state-active');
                                if (active && !currentLabel) currentLabel = label;
                                if (label) {
                                    items.push(i + '::' + label.replace(/\|\||::/g, '') + '::' + (active ? '1' : '0'));
                                }
                            }
                        } catch (_) {}
                        return { currentLabel: currentLabel, serialized: items.join('||') };
                    }

                    function readSubtitleInfo() {
                        var hasSub = false;
                        var enabled = false;
                        var currentLabel = '';
                        var items = [];
                        try {
                            var urlKey = location.pathname + location.search;
                            var btn = document.querySelector('.bpx-player-ctrl-subtitle');
                            if (btn) {
                                hasSub = true;
                            }
                            var nodes = document.querySelectorAll('.bpx-player-ctrl-subtitle-language-item');
                            if (hasSub && nodes.length === 0 && btn && window.__biliSpeedSubProbedUrl !== urlKey) {
                                window.__biliSpeedSubProbedUrl = urlKey;
                                btn.dispatchEvent(new MouseEvent('mouseenter', { bubbles: true }));
                                nodes = document.querySelectorAll('.bpx-player-ctrl-subtitle-language-item');
                            }
                            var closeBtn = document.querySelector('.bpx-player-ctrl-subtitle-close-switch');
                            var closedByBili = !!(closeBtn && closeBtn.classList.contains('bpx-state-active'));
                            var hiddenByUs = !!(document.documentElement && document.documentElement.classList.contains('bilispeed-hide-subtitle'));

                            for (var i = 0; i < nodes.length; i++) {
                                var n = nodes[i];
                                var label = (n.textContent || '').replace(/\s+/g, ' ').trim();
                                var active = n.classList.contains('bpx-state-active') && !closedByBili && !hiddenByUs;
                                if (active) {
                                    enabled = true;
                                    currentLabel = label;
                                }
                                if (label) {
                                    hasSub = true;
                                    items.push(i + '::' + label.replace(/\|\||::/g, '') + '::' + (active ? '1' : '0'));
                                }
                            }
                            if (!enabled && !closedByBili && !hiddenByUs) {
                                var subPanel = document.querySelector(
                                    '.bili-subtitle-x-subtitle-panel-text, .bpx-player-subtitle-panel-text, [class*="subtitle-panel-text"]'
                                );
                                if (subPanel && (subPanel.textContent || '').trim().length > 0) {
                                    hasSub = true;
                                    enabled = true;
                                }
                            }
                        } catch (_) {}
                        return {
                            hasSub: hasSub,
                            enabled: enabled,
                            currentLabel: currentLabel,
                            serialized: items.join('||')
                        };
                    }

                    function findEpisodeNodes() {
                        var selectors = [
                            '.bpx-player-ctrl-eplist-multi-menu-item',
                            '.bpx-player-ctrl-eplist-menu-item',
                            '.video-pod__list .video-pod__item',
                            '.video-pod__list .simple-base-item',
                            '.multip .cur-list .list-box li',
                            '.video-episode-card',
                            '.ep-list-wrapper .ep-item'
                        ];
                        for (var s = 0; s < selectors.length; s++) {
                            var found = document.querySelectorAll(selectors[s]);
                            if (found && found.length > 1) {
                                return { selector: selectors[s], nodes: found };
                            }
                        }
                        return { selector: '', nodes: [] };
                    }

                    function readEpisodeInfo() {
                        var hasNext = false;
                        var items = [];
                        try {
                            var nextBtn = document.querySelector('.bpx-player-ctrl-next');
                            if (nextBtn) hasNext = true;
                            var ep = findEpisodeNodes();
                            var limit = Math.min(ep.nodes.length, 300);
                            var parsed = [];
                            var anyActive = false;

                            var currentBvMatch = /\/video\/(BV[0-9A-Za-z]+)/i.exec(location.pathname || '');
                            var currentBv = currentBvMatch ? currentBvMatch[1].toLowerCase() : '';
                            var pageTitleEl = document.querySelector('.video-title, h1.video-title');
                            var pageTitle = ((pageTitleEl && pageTitleEl.textContent) || document.title || '')
                                .replace(/_哔哩哔哩_bilibili/gi, '')
                                .replace(/\s+/g, ' ')
                                .trim();

                            var distinctKeys = {};
                            var distinctKeyCount = 0;

                            for (var i = 0; i < limit; i++) {
                                var n = ep.nodes[i];
                                var titleEl = n.querySelector('.title-txt, .title, .part, .ep-title, .video-episode-card__info-title') || n;
                                var label = (titleEl.textContent || '').replace(/\s+/g, ' ').trim();
                                var active = n.classList.contains('bpx-state-active') ||
                                    n.classList.contains('bpx-state-multi-active-item') ||
                                    n.classList.contains('on') ||
                                    n.classList.contains('active') ||
                                    n.classList.contains('active-item') ||
                                    n.classList.contains('is-active') ||
                                    n.classList.contains('playing') ||
                                    n.getAttribute('data-active') === 'true' ||
                                    !!n.querySelector('.active, .on, .playing, .playing-gif, .stat-playing, .bpx-state-active, .bpx-state-multi-active-item, img[src*="playing"]');

                                var dataKey = (n.getAttribute('data-key') || '').toLowerCase();
                                var linkEl = n.tagName === 'A' ? n : n.querySelector('a[href]');
                                var href = linkEl ? (linkEl.getAttribute('href') || '').toLowerCase() : '';
                                var keyBv = '';
                                if (dataKey.indexOf('bv') === 0) {
                                    keyBv = dataKey;
                                } else {
                                    var hm = /(bv[0-9a-z]+)/i.exec(href);
                                    if (hm) keyBv = hm[1].toLowerCase();
                                }
                                if (keyBv && !distinctKeys[keyBv]) {
                                    distinctKeys[keyBv] = true;
                                    distinctKeyCount++;
                                }

                                if (active) anyActive = true;
                                if (label) {
                                    parsed.push({
                                        idx: i,
                                        label: label.replace(/\|\||::/g, '').slice(0, 48),
                                        active: active,
                                        keyBv: keyBv,
                                        dataP: n.getAttribute('data-p') || ''
                                    });
                                }
                            }

                            // Fallback 1: Match current BV in collection/合集 playlists where each episode has its own BV
                            if (!anyActive && currentBv && distinctKeyCount > 1) {
                                for (var k = 0; k < parsed.length; k++) {
                                    if (parsed[k].keyBv === currentBv) {
                                        parsed[k].active = true;
                                        anyActive = true;
                                        break;
                                    }
                                }
                            }

                            // Fallback 2: Match URL ?p=N for multi-P videos
                            if (!anyActive && parsed.length > 1) {
                                var pm = /[?&]p=(\d+)/i.exec(location.search || '');
                                if (pm) {
                                    var pNum = pm[1];
                                    var pIdx = parseInt(pNum, 10) - 1;
                                    for (var q = 0; q < parsed.length; q++) {
                                        if (parsed[q].dataP === pNum) {
                                            parsed[q].active = true;
                                            anyActive = true;
                                            break;
                                        }
                                    }
                                    if (!anyActive && pIdx >= 0 && pIdx < parsed.length) {
                                        parsed[pIdx].active = true;
                                        anyActive = true;
                                    }
                                }
                            }

                            // Fallback 3: Match current page video title against episode labels
                            if (!anyActive && pageTitle.length >= 4) {
                                for (var t = 0; t < parsed.length; t++) {
                                    if (parsed[t].label === pageTitle ||
                                        (parsed[t].label.length >= 6 && pageTitle.indexOf(parsed[t].label) !== -1)) {
                                        parsed[t].active = true;
                                        anyActive = true;
                                        break;
                                    }
                                }
                            }

                            if (!anyActive && parsed.length > 0) {
                                parsed[0].active = true;
                            }

                            for (var m = 0; m < parsed.length; m++) {
                                items.push(parsed[m].idx + '::' + parsed[m].label + '::' + (parsed[m].active ? '1' : '0'));
                            }
                            if (items.length > 1) hasNext = true;
                        } catch (_) {}
                        return { hasNext: hasNext, serialized: items.join('||') };
                    }

                    function applyPitch(media, preserve) {
                        try {
                            if ('preservesPitch' in media && media.preservesPitch !== preserve) {
                                media.preservesPitch = preserve;
                            }
                            if ('webkitPreservesPitch' in media && media.webkitPreservesPitch !== preserve) {
                                media.webkitPreservesPitch = preserve;
                            }
                            if ('mozPreservesPitch' in media && media.mozPreservesPitch !== preserve) {
                                media.mozPreservesPitch = preserve;
                            }
                        } catch (_) {}
                    }

                    function enforceOnMedia(media, force) {
                        var cfg = window.__biliSpeedCfg;
                        if (!cfg || !media) return;
                        applyPitch(media, cfg.preservePitch);
                        var target = getActiveTargetSpeed();
                        var curUrlKey = location.pathname + location.search;
                        if (window.__biliSpeedLastRateUrl !== curUrlKey) {
                            window.__biliSpeedLastRateUrl = curUrlKey;
                            window.__biliSpeedLastApiRate = null;
                        }
                        if (force || cfg.lock || window.__biliSpeedBoosting) {
                            if (Math.abs(media.playbackRate - target) > 0.01) {
                                try {
                                    // Sync Bilibili's internal player clock when within native 2.0x range so DASH buffering scales cleanly
                                    if (target <= 2.0 && window.player && typeof window.player.setPlaybackRate === 'function' && (force || window.__biliSpeedLastApiRate !== target)) {
                                        window.__biliSpeedLastApiRate = target;
                                        window.player.setPlaybackRate(target);
                                    }
                                    media.defaultPlaybackRate = target;
                                    media.playbackRate = target;
                                } catch (_) {}
                            }
                        }
                    }

                    function bindMedia(media) {
                        if (!window.__biliSpeedBound) {
                            window.__biliSpeedBound = new WeakSet();
                        }
                        if (window.__biliSpeedBound.has(media)) return;
                        window.__biliSpeedBound.add(media);

                        ['loadedmetadata', 'loadeddata', 'canplay', 'play', 'playing', 'pause', 'ended', 'seeked', 'ratechange'].forEach(function(evt) {
                            media.addEventListener(evt, function() {
                                if (window.__biliSpeedCfg && (window.__biliSpeedCfg.lock || window.__biliSpeedBoosting)) {
                                    enforceOnMedia(media, false);
                                }
                                reportState();
                                if (window.__biliSpeedRescheduleTick) {
                                    window.__biliSpeedRescheduleTick();
                                }
                            }, { passive: true });
                        });
                    }

                    function formatClock(sec) {
                        if (!isFinite(sec) || sec <= 0) return '00:00';
                        var total = Math.floor(sec);
                        var h = Math.floor(total / 3600);
                        var m = Math.floor((total % 3600) / 60);
                        var s = total % 60;
                        var mm = (m < 10 ? '0' : '') + m;
                        var ss = (s < 10 ? '0' : '') + s;
                        return h > 0 ? (h + ':' + mm + ':' + ss) : (mm + ':' + ss);
                    }

                    function parseTimestampToSeconds(raw) {
                        if (!raw) return -1;
                        var m = /(?:(\d{1,2}):)?(\d{1,2}):(\d{2})/.exec(String(raw));
                        if (!m) return -1;
                        var h = m[1] ? parseInt(m[1], 10) : 0;
                        var min = parseInt(m[2], 10) || 0;
                        var sec = parseInt(m[3], 10) || 0;
                        return h * 3600 + min * 60 + sec;
                    }

                    function readChapterInfo() {
                        var items = [];
                        try {
                            var urlKey = location.pathname + location.search;
                            var vpBtn = document.querySelector('.bpx-player-ctrl-viewpoint');
                            var nodes = document.querySelectorAll('.bpx-player-ctrl-viewpoint-menu-item');
                            if (vpBtn && nodes.length === 0 && window.__biliSpeedVpProbedUrl !== urlKey) {
                                window.__biliSpeedVpProbedUrl = urlKey;
                                vpBtn.dispatchEvent(new MouseEvent('mouseenter', { bubbles: true }));
                                nodes = document.querySelectorAll('.bpx-player-ctrl-viewpoint-menu-item');
                            }

                            var limit = Math.min(nodes.length, 80);
                            for (var i = 0; i < limit; i++) {
                                var n = nodes[i];
                                var sec = -1;
                                var attrFrom = n.getAttribute('data-from') || n.getAttribute('data-time');
                                if (attrFrom !== null && attrFrom !== '' && !isNaN(Number(attrFrom))) {
                                    sec = Number(attrFrom);
                                }
                                var timeEl = n.querySelector(
                                    '.bpx-player-ctrl-viewpoint-menu-item-time, .bpx-player-ctrl-viewpoint-menu-item-info, [class*="viewpoint"][class*="time"]'
                                );
                                var rawTimeText = timeEl ? (timeEl.textContent || '') : (n.textContent || '');
                                if (sec < 0) {
                                    sec = parseTimestampToSeconds(rawTimeText);
                                }
                                var titleEl = n.querySelector(
                                    '.bpx-player-ctrl-viewpoint-menu-item-content, .bpx-player-ctrl-viewpoint-menu-item-title, [class*="viewpoint"][class*="content"]'
                                );
                                var title = titleEl
                                    ? (titleEl.textContent || '')
                                    : (n.textContent || '').replace(/(?:\d{1,2}:)?\d{1,2}:\d{2}/g, '');
                                title = title.replace(/\s+/g, ' ').replace(/\|\||::/g, '').trim().slice(0, 44);
                                if (sec >= 0 && title) {
                                    items.push(Math.round(sec) + '::' + title);
                                }
                            }

                            // Fallback: read from player JS API view_points if DOM menu hasn't mounted yet
                            if (items.length === 0 && window.player) {
                                var vps = null;
                                try {
                                    if (typeof window.player.getManifest === 'function') {
                                        var mf = window.player.getManifest();
                                        if (mf && Array.isArray(mf.view_points)) vps = mf.view_points;
                                    }
                                    if (!vps && Array.isArray(window.player.viewPoints)) {
                                        vps = window.player.viewPoints;
                                    }
                                } catch (_) {}
                                if (vps && vps.length > 0) {
                                    var vLimit = Math.min(vps.length, 80);
                                    for (var v = 0; v < vLimit; v++) {
                                        var vp = vps[v];
                                        if (!vp) continue;
                                        var fromSec = Number(vp.from);
                                        var content = String(vp.content || vp.title || '').replace(/\s+/g, ' ').replace(/\|\||::/g, '').trim().slice(0, 44);
                                        if (!isNaN(fromSec) && fromSec >= 0 && content) {
                                            items.push(Math.round(fromSec) + '::' + content);
                                        }
                                    }
                                }
                            }
                        } catch (_) {}
                        return items.join('||');
                    }

                    function readLiveVideoTitle() {
                        try {
                            var el = document.querySelector('.video-title, h1.video-title, .mediainfo_mediaTitle__Zyiqh');
                            var raw = (el && el.textContent) ? el.textContent : (document.title || '');
                            return raw.replace(/_哔哩哔哩_bilibili/gi, '').replace(/\s+/g, ' ').trim();
                        } catch (_) {
                            return '';
                        }
                    }

                    function reportState(forceMeta) {
                        try {
                            if (!window.BiliSpeedBridge || !window.BiliSpeedBridge.onMediaState) return;
                            var found = findPrimaryVideo();
                            var primary = found.primary;
                            if (primary) {
                                var ct = Number(primary.currentTime) || 0;
                                var dur = Number(primary.duration) || 0;
                                var bufEnd = 0;
                                try {
                                    if (primary.buffered && primary.buffered.length > 0) {
                                        for (var b = 0; b < primary.buffered.length; b++) {
                                            if (primary.buffered.start(b) <= ct + 1 && primary.buffered.end(b) > bufEnd) {
                                                bufEnd = primary.buffered.end(b);
                                            }
                                        }
                                        if (bufEnd === 0) bufEnd = primary.buffered.end(primary.buffered.length - 1);
                                    }
                                } catch (_) {}
                                var vw = Number(primary.videoWidth) || Number(primary.clientWidth) || 0;
                                var vh = Number(primary.videoHeight) || Number(primary.clientHeight) || 0;
                                var isEnded = !!primary.ended || (isFinite(dur) && dur > 10 && ct >= dur - 0.8 && !!primary.paused);

                                // Cache heavy menu DOM queries (qualities, subtitles, 300 episodes, 80 chapters)
                                // for 1500ms unless URL changed or forceMeta is requested — cuts playback DOM work by >90%.
                                var nowMs = Date.now();
                                var curUrl = location.pathname + location.search;
                                var mc = window.__biliSpeedMetaCache;
                                if (forceMeta || !mc || mc.url !== curUrl || (nowMs - mc.ts >= 1500)) {
                                    mc = {
                                        ts: nowMs,
                                        url: curUrl,
                                        q: readQualityInfo(),
                                        s: readSubtitleInfo(),
                                        e: readEpisodeInfo(),
                                        ch: readChapterInfo(),
                                        title: readLiveVideoTitle()
                                    };
                                    window.__biliSpeedMetaCache = mc;
                                }
                                var qInfo = mc.q;
                                var sInfo = mc.s;
                                var eInfo = mc.e;
                                var chaptersSerialized = mc.ch;
                                var liveTitle = mc.title;
                                // Keep portrait boost HUD live timestamp updated while holding
                                if (window.__biliSpeedBoosting && !window.__biliSpeedNativeFsActive) {
                                    var hud = document.getElementById('bilispeed-hold-hud');
                                    if (hud && window.__biliSpeedCfg) {
                                        hud.textContent = '▶▶ ' + formatSpeedLabel(window.__biliSpeedCfg.boostSpeed) + ' · ' + formatClock(ct);
                                    }
                                }
                                var isPlayingNow = !primary.paused && !primary.ended;
                                var dmEnabledNow = readDanmakuEnabled();
                                var curRateNow = Number(primary.playbackRate) || 1.0;
                                // Skip redundant JNI bridge calls when paused and nothing changed (saves CPU & battery)
                                var pausedSig = (!isPlayingNow && !forceMeta)
                                    ? [
                                        1, isEnded ? 1 : 0, curRateNow.toFixed(2), found.count,
                                        ct.toFixed(1), isFinite(dur) ? dur.toFixed(1) : '0',
                                        isFinite(bufEnd) ? bufEnd.toFixed(1) : '0',
                                        Math.round(vw), Math.round(vh), liveTitle, dmEnabledNow ? 1 : 0,
                                        qInfo.currentLabel, qInfo.serialized, sInfo.hasSub ? 1 : 0,
                                        sInfo.enabled ? 1 : 0, sInfo.serialized, eInfo.serialized, chaptersSerialized
                                      ].join('|')
                                    : null;
                                if (pausedSig !== null && window.__biliSpeedLastReportSig === pausedSig) {
                                    return;
                                }
                                window.__biliSpeedLastReportSig = pausedSig || ('PLAY|' + nowMs);
                                window.BiliSpeedBridge.onMediaState(
                                    true,
                                    isPlayingNow,
                                    isEnded,
                                    curRateNow,
                                    found.count,
                                    ct,
                                    isFinite(dur) ? dur : 0,
                                    isFinite(bufEnd) ? bufEnd : 0,
                                    Math.round(vw),
                                    Math.round(vh),
                                    liveTitle,
                                    dmEnabledNow,
                                    qInfo.currentLabel,
                                    qInfo.serialized,
                                    sInfo.hasSub,
                                    sInfo.enabled,
                                    sInfo.currentLabel,
                                    sInfo.serialized,
                                    eInfo.hasNext,
                                    eInfo.serialized,
                                    chaptersSerialized
                                );
                            } else {
                                // Only notify Android once when transitioning to non-video page (zero homepage bridge wakeups!)
                                if (forceMeta || window.__biliSpeedLastReportSig !== 'NONE') {
                                    window.__biliSpeedLastReportSig = 'NONE';
                                    window.BiliSpeedBridge.onMediaState(
                                        false, false, false, 1.0, 0, 0, 0, 0, 0, 0, '', true, '', '', false, false, '', '', false, '', ''
                                    );
                                }
                            }
                        } catch (_) {}
                    }

                    function collectAllRoots(root, out) {
                        if (!root) return;
                        out.push(root);
                        try {
                            var hosts = root.querySelectorAll
                                ? root.querySelectorAll('.bpx-player-container, #bilibili-player, bwp-video')
                                : [];
                            for (var i = 0; i < hosts.length; i++) {
                                if (hosts[i] && hosts[i].shadowRoot) {
                                    collectAllRoots(hosts[i].shadowRoot, out);
                                }
                            }
                        } catch (_) {}
                    }

                    function syncNativeDanmakuBlockButtons(cfg) {
                        try {
                            var urlKey = location.pathname + location.search;
                            var settingTrigger = document.querySelector('.bpx-player-dm-setting');
                            var buttons = document.querySelectorAll('.bpx-player-block-filter-type');
                            if (settingTrigger && buttons.length === 0 && window.__biliSpeedDmSettingProbedUrl !== urlKey) {
                                window.__biliSpeedDmSettingProbedUrl = urlKey;
                                settingTrigger.dispatchEvent(new MouseEvent('mouseenter', { bubbles: true }));
                                buttons = document.querySelectorAll('.bpx-player-block-filter-type');
                            }
                            if (!buttons || buttons.length === 0) return;
                            var desiredMap = {
                                'scroll': !!cfg.dmBlockScroll,
                                'top': !!cfg.dmBlockTop,
                                'bottom': !!cfg.dmBlockBottom,
                                'color': !!cfg.dmBlockColor
                            };
                            for (var i = 0; i < buttons.length; i++) {
                                var b = buttons[i];
                                var ftype = (b.getAttribute('data-ftype') || '').toLowerCase();
                                if (!(ftype in desiredMap)) continue;
                                var wantBlocked = desiredMap[ftype];
                                var isBlocked = b.classList.contains('bpx-player-active') ||
                                    b.classList.contains('bpx-state-active') ||
                                    b.classList.contains('active');
                                if (isBlocked !== wantBlocked) {
                                    b.click();
                                }
                            }
                        } catch (_) {}
                    }

                    function compileDanmakuKeywordRules(cfg) {
                        var enabled = !!(cfg && cfg.dmBlockKeywordsEnabled);
                        var list = (enabled && cfg && Array.isArray(cfg.dmBlockKeywords)) ? cfg.dmBlockKeywords : [];
                        var sig = (enabled ? '1:' : '0:') + list.join('\u0001');
                        if (window.__biliSpeedDmKwCache && window.__biliSpeedDmKwCache.sig === sig) {
                            return window.__biliSpeedDmKwCache.rules;
                        }
                        var rules = [];
                        for (var i = 0; i < list.length; i++) {
                            var kw = String(list[i] || '').trim();
                            if (!kw) continue;
                            if (kw.length >= 3 && kw.charAt(0) === '/' && (kw.charAt(kw.length - 1) === '/' || kw.slice(-2) === '/i')) {
                                var body = kw.slice(-2) === '/i' ? kw.slice(1, -2) : kw.slice(1, -1);
                                if (body) {
                                    try {
                                        rules.push({ isRegex: true, re: new RegExp(body, 'i') });
                                        continue;
                                    } catch (_) {}
                                }
                            }
                            rules.push({ isRegex: false, val: kw.toLowerCase() });
                        }
                        window.__biliSpeedDmKwCache = { sig: sig, rules: rules };
                        return rules;
                    }

                    function matchesDanmakuKeyword(text, rules) {
                        if (!text || !rules || rules.length === 0) return false;
                        var lower = text.toLowerCase();
                        for (var i = 0; i < rules.length; i++) {
                            var r = rules[i];
                            if (r.isRegex) {
                                if (r.re.test(text)) return true;
                            } else if (lower.indexOf(r.val) !== -1) {
                                return true;
                            }
                        }
                        return false;
                    }

                    function filterDanmakuNodeByKeyword(node, rules) {
                        if (!node || node.nodeType !== 1) return;
                        var blocked = rules.length > 0 && matchesDanmakuKeyword(node.textContent || '', rules);
                        if (blocked) {
                            node.setAttribute('data-bs-kw-blocked', '1');
                            node.style.setProperty('display', 'none', 'important');
                        } else if (node.getAttribute('data-bs-kw-blocked') === '1') {
                            node.removeAttribute('data-bs-kw-blocked');
                            node.style.removeProperty('display');
                        }
                    }

                    function applyDanmakuSpeedToNode(node, dmSpeed) {
                        if (!node || node.nodeType !== 1) return;
                        try {
                            if (typeof node.getAnimations === 'function') {
                                var anims = node.getAnimations();
                                if (anims && anims.length > 0) {
                                    for (var a = 0; a < anims.length; a++) {
                                        if (Math.abs((anims[a].playbackRate || 1.0) - dmSpeed) > 0.02) {
                                            anims[a].playbackRate = dmSpeed;
                                        }
                                    }
                                    return;
                                }
                            }
                            if (Math.abs(dmSpeed - 1.0) > 0.02 || node.dataset.bsBaseDur) {
                                var baseDur = Number(node.dataset.bsBaseDur);
                                if (!baseDur || isNaN(baseDur)) {
                                    var cs = window.getComputedStyle(node);
                                    var parsed = parseFloat(cs.transitionDuration) || parseFloat(cs.animationDuration) || 0;
                                    if (parsed > 0.5) {
                                        baseDur = parsed;
                                        node.dataset.bsBaseDur = String(baseDur);
                                    }
                                }
                                if (baseDur > 0.5) {
                                    if (Math.abs(dmSpeed - 1.0) > 0.02) {
                                        var nextDur = (baseDur / dmSpeed).toFixed(2) + 's';
                                        node.style.setProperty('transition-duration', nextDur, 'important');
                                        node.style.setProperty('animation-duration', nextDur, 'important');
                                    } else {
                                        node.style.removeProperty('transition-duration');
                                        node.style.removeProperty('animation-duration');
                                    }
                                }
                            }
                        } catch (_) {}
                    }

                    function styleDanmakuItem(item, cfg, kwRules, dmScale, dmSpeed, dmNodeSig) {
                        if (!item || item.nodeType !== 1) return;
                        if (item.__bsDmSig === dmNodeSig) return;
                        item.__bsDmSig = dmNodeSig;
                        if (Math.abs(dmScale - 1.0) > 0.02 || item.dataset.bsBaseFs) {
                            var baseFs = Number(item.dataset.bsBaseFs);
                            if (!baseFs || isNaN(baseFs)) {
                                var cs = window.getComputedStyle(item);
                                baseFs = parseFloat(cs.fontSize) || 25;
                                item.dataset.bsBaseFs = String(baseFs);
                            }
                            if (Math.abs(dmScale - 1.0) > 0.02) {
                                item.style.setProperty('font-size', (baseFs * dmScale).toFixed(1) + 'px', 'important');
                            } else {
                                item.style.removeProperty('font-size');
                            }
                        }
                        var hideByType = false;
                        if (item.classList.contains('bili-danmaku-x-center') || item.classList.contains('bili-dm-center')) {
                            var parentH = (item.parentElement && item.parentElement.clientHeight) || window.innerHeight || 360;
                            var topVal = parseFloat(item.style.top) || item.offsetTop || 0;
                            var isTopHalf = topVal < (parentH * 0.5);
                            hideByType = (isTopHalf && cfg.dmBlockTop) || (!isTopHalf && cfg.dmBlockBottom);
                        }
                        var hideByKw = kwRules.length > 0 && matchesDanmakuKeyword(item.textContent || '', kwRules);
                        if (hideByKw) {
                            item.setAttribute('data-bs-kw-blocked', '1');
                        } else {
                            item.removeAttribute('data-bs-kw-blocked');
                        }
                        if (hideByType || hideByKw) {
                            item.style.setProperty('display', 'none', 'important');
                        } else if (item.style.display === 'none') {
                            item.style.removeProperty('display');
                        }
                        applyDanmakuSpeedToNode(item, dmSpeed);
                    }

                    function ensureDanmakuKeywordObserver(cfg, rules, dmScale, dmSpeed, dmNodeSig) {
                        try {
                            if (!window.MutationObserver) return;
                            var needSpeed = typeof dmSpeed === 'number' && Math.abs(dmSpeed - 1.0) > 0.02;
                            var needScale = typeof dmScale === 'number' && Math.abs(dmScale - 1.0) > 0.02;
                            var needCenter = !!(cfg && (cfg.dmBlockTop || cfg.dmBlockBottom));
                            var needKw = !!(rules && rules.length > 0);
                            if (!needKw && !needSpeed && !needScale && !needCenter) {
                                if (window.__biliSpeedDmKwObserver) {
                                    window.__biliSpeedDmKwObserver.disconnect();
                                    window.__biliSpeedDmKwObserver = null;
                                    window.__biliSpeedDmKwTarget = null;
                                }
                                return;
                            }
                            var container = document.querySelector('.bpx-player-render-dm-wrap, .bpx-player-dm-wrap, .bpx-player-row-dm-wrap');
                            if (!container) return;
                            if (window.__biliSpeedDmKwObserver && window.__biliSpeedDmKwTarget === container) {
                                return;
                            }
                            if (window.__biliSpeedDmKwObserver) {
                                window.__biliSpeedDmKwObserver.disconnect();
                            }
                            var dmSel = '.bili-danmaku-x-dm, .bili-dm, .b-danmaku, .bpx-player-dm-item';
                            var obs = new MutationObserver(function(mutations) {
                                var cfgNow = window.__biliSpeedCfg;
                                if (!cfgNow) return;
                                var activeRules = compileDanmakuKeywordRules(cfgNow);
                                var scaleNow = (typeof cfgNow.dmFontScale === 'number' && !isNaN(cfgNow.dmFontScale))
                                    ? Math.max(0.60, Math.min(1.50, cfgNow.dmFontScale))
                                    : 1.0;
                                var speedNow = (typeof cfgNow.dmSpeedScale === 'number' && !isNaN(cfgNow.dmSpeedScale))
                                    ? Math.max(0.50, Math.min(2.00, cfgNow.dmSpeedScale))
                                    : 1.0;
                                var kwSigNow = (window.__biliSpeedDmKwCache && window.__biliSpeedDmKwCache.sig) || '';
                                var sigNow = scaleNow.toFixed(2) + '|' + speedNow.toFixed(2) + '|' + (cfgNow.dmBlockTop ? 1 : 0) + '|' + (cfgNow.dmBlockBottom ? 1 : 0) + '|' + kwSigNow;
                                for (var m = 0; m < mutations.length; m++) {
                                    var rec = mutations[m];
                                    if (rec.type === 'characterData') {
                                        var p = rec.target && rec.target.parentElement;
                                        var dm = p && p.closest ? p.closest(dmSel) : p;
                                        if (dm) {
                                            dm.__bsDmSig = '';
                                            styleDanmakuItem(dm, cfgNow, activeRules, scaleNow, speedNow, sigNow);
                                        }
                                    } else if (rec.addedNodes && rec.addedNodes.length > 0) {
                                        for (var a = 0; a < rec.addedNodes.length; a++) {
                                            var n = rec.addedNodes[a];
                                            if (!n || n.nodeType !== 1) continue;
                                            if (n.matches && n.matches(dmSel)) {
                                                n.__bsDmSig = '';
                                                styleDanmakuItem(n, cfgNow, activeRules, scaleNow, speedNow, sigNow);
                                            } else if (n.querySelectorAll) {
                                                var nested = n.querySelectorAll(dmSel);
                                                for (var k = 0; k < nested.length; k++) {
                                                    nested[k].__bsDmSig = '';
                                                    styleDanmakuItem(nested[k], cfgNow, activeRules, scaleNow, speedNow, sigNow);
                                                }
                                            }
                                        }
                                    }
                                }
                            });
                            obs.observe(container, { childList: true, subtree: true, characterData: true });
                            window.__biliSpeedDmKwObserver = obs;
                            window.__biliSpeedDmKwTarget = container;
                        } catch (_) {}
                    }

                    function applyDynamicSubtitleAndVideoStyle() {
                        try {
                            var cfg = window.__biliSpeedCfg;
                            if (!cfg) return;

                            var baseBottom = (typeof cfg.subBottomPx === 'number' && !isNaN(cfg.subBottomPx))
                                ? Math.max(0, Math.min(180, cfg.subBottomPx))
                                : 16;
                            var effectiveBottom = (window.__biliSpeedNativeFsActive && window.__biliSpeedFsControlsVisible)
                                ? Math.max(baseBottom, 96)
                                : baseBottom;
                            var alpha = (typeof cfg.subBgAlpha === 'number' && !isNaN(cfg.subBgAlpha))
                                ? Math.max(0, Math.min(0.85, cfg.subBgAlpha))
                                : 0;
                            var scale = (typeof cfg.subFontScale === 'number' && !isNaN(cfg.subFontScale))
                                ? Math.max(0.75, Math.min(1.5, cfg.subFontScale))
                                : 1.0;
                            var dmOpacity = (typeof cfg.dmOpacity === 'number' && !isNaN(cfg.dmOpacity))
                                ? Math.max(0.10, Math.min(1.0, cfg.dmOpacity))
                                : 0.85;
                            var dmArea = (typeof cfg.dmAreaPercent === 'number' && !isNaN(cfg.dmAreaPercent))
                                ? Math.max(25, Math.min(100, cfg.dmAreaPercent))
                                : 100;
                            var dmScale = (typeof cfg.dmFontScale === 'number' && !isNaN(cfg.dmFontScale))
                                ? Math.max(0.60, Math.min(1.50, cfg.dmFontScale))
                                : 1.0;
                            var dmSpeed = (typeof cfg.dmSpeedScale === 'number' && !isNaN(cfg.dmSpeedScale))
                                ? Math.max(0.50, Math.min(2.00, cfg.dmSpeedScale))
                                : 1.0;

                            var outlineShadow = '0 1px 2px rgba(0,0,0,0.88), 0 2px 6px rgba(0,0,0,0.58)';
                            var bgRgba = 'rgba(0, 0, 0, ' + alpha.toFixed(2) + ')';
                            var radiusPx = alpha > 0.02 ? '6px' : '0px';
                            var padVal = alpha > 0.02 ? '2px 8px' : '1px 4px';
                            var subFontVw = (2.35 * scale).toFixed(2) + 'vw';
                            var fitMode = cfg.videoFillCover ? 'cover' : 'contain';
                            var userClipBottomPct = Math.max(0, 100 - dmArea);
                            var subSafeBottomPct = 0;
                            if (cfg.dmAvoidSubtitle) {
                                var vhPx = Math.max(window.innerHeight || 360, 320);
                                var dynamicSubPct = Math.min(34, Math.round(((baseBottom + 56) / vhPx) * 100));
                                subSafeBottomPct = Math.max(18, dynamicSubPct);
                            }
                            var clipBottomPct = Math.max(userClipBottomPct, subSafeBottomPct);
                            var clipVal = clipBottomPct > 0 ? ('inset(0 0 ' + clipBottomPct + '% 0)') : 'none';

                            // Cache generated CSS by config signature so steady-state playback allocates 0 CSS strings
                            var cssSig = [
                                effectiveBottom, alpha.toFixed(2), scale.toFixed(2), dmOpacity.toFixed(2),
                                clipBottomPct, fitMode,
                                cfg.dmBlockColor ? 1 : 0, cfg.dmBlockScroll ? 1 : 0,
                                cfg.dmBlockTop ? 1 : 0, cfg.dmBlockBottom ? 1 : 0,
                                window.__biliSpeedNativeFsActive ? 1 : 0
                            ].join('|');

                            var cssText;
                            if (window.__biliSpeedCssCache && window.__biliSpeedCssCache.sig === cssSig) {
                                cssText = window.__biliSpeedCssCache.css;
                            } else {
                                var cssLines = [
                                '/* Fullscreen subtitle wrapper: full viewport frame covering BOTH bili-subtitle-x and bpx-player-subtitle */',
                                'html.bilispeed-custom-fs .bpx-player-subtitle-wrap,',
                                'html.bilispeed-custom-fs .bili-subtitle-x-subtitle-panel,',
                                'html.bilispeed-custom-fs .bpx-player-subtitle-panel,',
                                ':fullscreen .bpx-player-subtitle-wrap,',
                                ':fullscreen .bili-subtitle-x-subtitle-panel,',
                                ':fullscreen .bpx-player-subtitle-panel,',
                                ':-webkit-full-screen .bpx-player-subtitle-wrap,',
                                ':-webkit-full-screen .bili-subtitle-x-subtitle-panel,',
                                ':-webkit-full-screen .bpx-player-subtitle-panel {',
                                '  position: absolute !important;',
                                '  top: 0 !important;',
                                '  bottom: 0 !important;',
                                '  left: 0 !important;',
                                '  right: 0 !important;',
                                '  width: 100% !important;',
                                '  height: 100% !important;',
                                '  margin: 0 !important;',
                                '  padding: 0 !important;',
                                '  overflow: visible !important;',
                                '  pointer-events: none !important;',
                                '  z-index: 25 !important;',
                                '}',
                                '/* Position container: works for bili-subtitle-x-subtitle-panel-position AND bpx-player-subtitle-panel-position */',
                                'html.bilispeed-custom-fs .bili-subtitle-x-subtitle-panel-position,',
                                'html.bilispeed-custom-fs .bpx-player-subtitle-panel-position,',
                                'html.bilispeed-custom-fs [class*="subtitle-panel-position"],',
                                ':fullscreen .bili-subtitle-x-subtitle-panel-position,',
                                ':fullscreen .bpx-player-subtitle-panel-position,',
                                ':fullscreen [class*="subtitle-panel-position"],',
                                ':-webkit-full-screen .bili-subtitle-x-subtitle-panel-position,',
                                ':-webkit-full-screen .bpx-player-subtitle-panel-position,',
                                ':-webkit-full-screen [class*="subtitle-panel-position"] {',
                                '  position: absolute !important;',
                                '  bottom: ' + effectiveBottom + 'px !important;',
                                '  top: auto !important;',
                                '  left: 50% !important;',
                                '  right: auto !important;',
                                '  margin: 0 !important;',
                                '  padding: 0 !important;',
                                '  width: auto !important;',
                                '  max-width: 92% !important;',
                                '  transform: translateX(-50%) !important;',
                                '  transition: bottom 0.22s cubic-bezier(0.2, 0.85, 0.25, 1) !important;',
                                '}',
                                '/* Clear outer wrapper backgrounds so transparency is 100% clean */',
                                '.bili-subtitle-x-subtitle-panel-position,',
                                '.bili-subtitle-x-subtitle-panel-major-group,',
                                '.bili-subtitle-x-subtitle-panel-minor-group,',
                                '.bpx-player-subtitle-panel-position,',
                                '.bpx-player-subtitle-panel-major-group,',
                                '.bpx-player-subtitle-panel-minor-group,',
                                '.bpx-player-subtitle-panel-item,',
                                '[class*="subtitle-panel-position"],',
                                '[class*="subtitle-panel-major-group"],',
                                '[class*="subtitle-panel-minor-group"] {',
                                '  background: transparent !important;',
                                '  background-color: transparent !important;',
                                '  box-shadow: none !important;',
                                '}',
                                '/* Personalized subtitle text background opacity & cinema outline */',
                                '.bili-subtitle-x-subtitle-panel-text,',
                                '.bpx-player-subtitle-panel-text,',
                                '[class*="subtitle-panel-text"],',
                                '.bili-subtitle-x-subtitle-panel-major-group > span,',
                                '.bili-subtitle-x-subtitle-panel-minor-group > span,',
                                '.bpx-player-subtitle-panel-major-group > span,',
                                '.bpx-player-subtitle-panel-minor-group > span {',
                                '  background: ' + bgRgba + ' !important;',
                                '  background-color: ' + bgRgba + ' !important;',
                                '  text-shadow: ' + outlineShadow + ' !important;',
                                '  -webkit-text-stroke: 0px transparent !important;',
                                '  -webkit-font-smoothing: antialiased !important;',
                                '  font-weight: 500 !important;',
                                '  border-radius: ' + radiusPx + ' !important;',
                                '  padding: ' + padVal + ' !important;',
                                '  box-shadow: none !important;',
                                '}',
                                '.bili-subtitle-x-subtitle-panel-text *,',
                                '.bpx-player-subtitle-panel-text *,',
                                '[class*="subtitle-panel-text"] * {',
                                '  background: transparent !important;',
                                '  background-color: transparent !important;',
                                '  text-shadow: inherit !important;',
                                '}',
                                '/* Fullscreen direct font-size scaling (clean, zero transform conflict) */',
                                'html.bilispeed-custom-fs .bili-subtitle-x-subtitle-panel-text,',
                                'html.bilispeed-custom-fs .bpx-player-subtitle-panel-text,',
                                'html.bilispeed-custom-fs [class*="subtitle-panel-text"],',
                                ':fullscreen .bili-subtitle-x-subtitle-panel-text,',
                                ':fullscreen [class*="subtitle-panel-text"],',
                                ':-webkit-full-screen .bili-subtitle-x-subtitle-panel-text,',
                                ':-webkit-full-screen [class*="subtitle-panel-text"] {',
                                '  font-size: ' + subFontVw + ' !important;',
                                '  line-height: 1.32 !important;',
                                '}',
                                'video::cue {',
                                '  background-color: ' + bgRgba + ' !important;',
                                '  text-shadow: ' + outlineShadow + ' !important;',
                                '}',
                                '/* Native-grade Danmaku opacity & display area (works on both DOM and Canvas layers) */',
                                'html:not(.bilispeed-hide-danmaku) .bpx-player-render-dm-wrap,',
                                'html:not(.bilispeed-hide-danmaku) .bpx-player-dm-wrap {',
                                '  opacity: ' + dmOpacity.toFixed(2) + ' !important;',
                                '  visibility: visible !important;',
                                '  pointer-events: none !important;',
                                '  clip-path: ' + clipVal + ' !important;',
                                '  -webkit-clip-path: ' + clipVal + ' !important;',
                                '}',
                                '/* Fullscreen video aspect fill (contain vs cover) */',
                                'html.bilispeed-custom-fs video,',
                                'html.bilispeed-custom-fs bwp-video,',
                                ':fullscreen video,',
                                ':fullscreen bwp-video,',
                                ':-webkit-full-screen video,',
                                ':-webkit-full-screen bwp-video {',
                                '  object-fit: ' + fitMode + ' !important;',
                                '  width: 100% !important;',
                                '  height: 100% !important;',
                                '}'
                            ];

                            if (cfg.dmBlockColor) {
                                cssLines.push(
                                    '.bili-danmaku-x-dm, .bili-dm, .b-danmaku, .bpx-player-dm-item, .bpx-player-row-dm-wrap *, .bpx-player-bas-dm-wrap * {',
                                    '  color: #FFFFFF !important;',
                                    '  --color: #FFFFFF !important;',
                                    '}'
                                );
                            }
                            if (cfg.dmBlockScroll) {
                                cssLines.push(
                                    '.bili-danmaku-x-roll, .bili-dm-roll, [class*="danmaku-x-roll"], [class*="dm-roll"] {',
                                    '  display: none !important;',
                                    '}'
                                );
                            }
                            if (cfg.dmBlockTop) {
                                cssLines.push(
                                    '.bili-dm-top, [class*="dm-top"] { display: none !important; }'
                                );
                            }
                                if (cfg.dmBlockBottom) {
                                    cssLines.push(
                                        '.bili-dm-bottom, [class*="dm-bottom"] { display: none !important; }'
                                    );
                                }
                                cssText = cssLines.join('\n');
                                window.__biliSpeedCssCache = { sig: cssSig, css: cssText };
                            }

                            var kwRules = compileDanmakuKeywordRules(cfg);
                            var kwSig = (window.__biliSpeedDmKwCache && window.__biliSpeedDmKwCache.sig) || '';
                            var dmNodeSig = dmScale.toFixed(2) + '|' + dmSpeed.toFixed(2) + '|' + (cfg.dmBlockTop ? 1 : 0) + '|' + (cfg.dmBlockBottom ? 1 : 0) + '|' + kwSig;

                            var roots = [];
                            collectAllRoots(document, roots);

                            for (var r = 0; r < roots.length; r++) {
                                var root = roots[r];
                                try {
                                    var styleId = 'bilispeed-subtitle-custom-style';
                                    var style = root.getElementById
                                        ? root.getElementById(styleId)
                                        : root.querySelector('#' + styleId);
                                    if (!style) {
                                        style = document.createElement('style');
                                        style.id = styleId;
                                        var mount = (root === document) ? (document.head || document.documentElement) : root;
                                        if (mount) mount.appendChild(style);
                                    }
                                    if (style.textContent !== cssText) {
                                        style.textContent = cssText;
                                    }

                                    // Direct DOM sync for subtitle position (handles bili-subtitle-x with or without -position wrapper)
                                    var posNodes = root.querySelectorAll(
                                        '.bili-subtitle-x-subtitle-panel-position, .bpx-player-subtitle-panel-position, [class*="subtitle-panel-position"]'
                                    );
                                    if (!posNodes || posNodes.length === 0) {
                                        posNodes = root.querySelectorAll(
                                            '.bili-subtitle-x-subtitle-panel-major-group, .bpx-player-subtitle-panel-major-group, [class*="subtitle-panel-major-group"]'
                                        );
                                    }
                                    for (var p = 0; p < posNodes.length; p++) {
                                        var ps = posNodes[p].style;
                                        if (window.__biliSpeedNativeFsActive) {
                                            ps.setProperty('position', 'absolute', 'important');
                                            ps.setProperty('bottom', effectiveBottom + 'px', 'important');
                                            ps.setProperty('top', 'auto', 'important');
                                            ps.setProperty('left', '50%', 'important');
                                            ps.setProperty('right', 'auto', 'important');
                                            ps.setProperty('transform', 'translateX(-50%)', 'important');
                                            ps.setProperty('background', 'transparent', 'important');
                                            ps.setProperty('background-color', 'transparent', 'important');
                                        } else {
                                            ps.removeProperty('position');
                                            ps.removeProperty('bottom');
                                            ps.removeProperty('top');
                                            ps.removeProperty('left');
                                            ps.removeProperty('right');
                                            ps.removeProperty('transform');
                                        }
                                    }

                                    // Direct DOM sync for subtitle text background, outline & font size
                                    var textNodes = root.querySelectorAll(
                                        '.bili-subtitle-x-subtitle-panel-text, .bpx-player-subtitle-panel-text, [class*="subtitle-panel-text"], ' +
                                        '.bili-subtitle-x-subtitle-panel-major-group > span, .bili-subtitle-x-subtitle-panel-minor-group > span, ' +
                                        '.bpx-player-subtitle-panel-major-group > span, .bpx-player-subtitle-panel-minor-group > span'
                                    );
                                    for (var t = 0; t < textNodes.length; t++) {
                                        var ts = textNodes[t].style;
                                        ts.setProperty('background', bgRgba, 'important');
                                        ts.setProperty('background-color', bgRgba, 'important');
                                        ts.setProperty('text-shadow', outlineShadow, 'important');
                                        ts.setProperty('-webkit-text-stroke', '0px transparent', 'important');
                                        ts.setProperty('font-weight', '500', 'important');
                                        ts.setProperty('border-radius', radiusPx, 'important');
                                        ts.setProperty('padding', padVal, 'important');
                                        if (window.__biliSpeedNativeFsActive) {
                                            ts.setProperty('font-size', subFontVw, 'important');
                                            ts.setProperty('line-height', '1.32', 'important');
                                        } else {
                                            ts.removeProperty('font-size');
                                            ts.removeProperty('line-height');
                                        }
                                    }

                                    // Direct DOM sync for Danmaku items (O(1) signature skip eliminates 850ms layout thrashing!)
                                    var dmItems = root.querySelectorAll(
                                        '.bili-danmaku-x-dm, .bili-dm, .b-danmaku, .bpx-player-dm-item'
                                    );
                                    for (var d = 0; d < dmItems.length; d++) {
                                        styleDanmakuItem(dmItems[d], cfg, kwRules, dmScale, dmSpeed, dmNodeSig);
                                    }
                                } catch (_) {}
                            }

                            ensureDanmakuKeywordObserver(cfg, kwRules, dmScale, dmSpeed, dmNodeSig);
                            var nativeDmSig = (location.pathname + location.search) + '|' + (cfg.dmBlockScroll ? 1 : 0) + '|' + (cfg.dmBlockTop ? 1 : 0) + '|' + (cfg.dmBlockBottom ? 1 : 0) + '|' + (cfg.dmBlockColor ? 1 : 0);
                            if (window.__biliSpeedLastNativeDmSig !== nativeDmSig) {
                                window.__biliSpeedLastNativeDmSig = nativeDmSig;
                                syncNativeDanmakuBlockButtons(cfg);
                            }
                        } catch (_) {}
                    }

                    function applyBaseStyles() {
                        var baseId = 'bilispeed-immersive-style';
                        if (!document.getElementById(baseId)) {
                            var baseStyle = document.createElement('style');
                            baseStyle.id = baseId;
                            baseStyle.textContent = [
                                'video, bwp-video, .bpx-player-video-wrap, .bpx-player-video-area,',
                                '.bpx-player-video-perch, .bilibili-player-video-wrap, .mplayer-video-wrap {',
                                '  -webkit-user-select: none !important;',
                                '  user-select: none !important;',
                                '  -webkit-touch-callout: none !important;',
                                '  -webkit-tap-highlight-color: transparent !important;',
                                '}',
                                '/* Hide Bilibili built-in fullscreen controls cleanly (zero visual/layout footprint while keeping internal switch/menu nodes clickable via JS) */',
                                'html.bilispeed-custom-fs .bpx-player-control-wrap,',
                                'html.bilispeed-custom-fs .bpx-player-control-bottom,',
                                'html.bilispeed-custom-fs .bpx-player-sending-area,',
                                ':fullscreen .bpx-player-control-wrap,',
                                ':fullscreen .bpx-player-control-bottom,',
                                ':fullscreen .bpx-player-sending-area,',
                                ':-webkit-full-screen .bpx-player-control-wrap,',
                                ':-webkit-full-screen .bpx-player-control-bottom,',
                                ':-webkit-full-screen .bpx-player-sending-area {',
                                '  opacity: 0 !important;',
                                '  visibility: hidden !important;',
                                '  pointer-events: none !important;',
                                '  height: 0 !important;',
                                '  min-height: 0 !important;',
                                '  max-height: 0 !important;',
                                '  overflow: hidden !important;',
                                '}',
                                'html.bilispeed-custom-fs .bpx-player-top-wrap,',
                                'html.bilispeed-custom-fs .bpx-player-state-wrap,',
                                'html.bilispeed-custom-fs .bpx-player-contextmenu,',
                                'html.bilispeed-custom-fs .bpx-player-toast-wrap,',
                                'html.bilispeed-custom-fs .bpx-player-dialog-wrap,',
                                'html.bilispeed-custom-fs .bpx-player-dm-tip-wrap,',
                                'html.bilispeed-custom-fs .bpx-player-ending-wrap,',
                                'html.bilispeed-custom-fs .bpx-player-shadow-progress-area,',
                                'html.bilispeed-custom-fs .mplayer-control-wrap,',
                                'html.bilispeed-custom-fs .mplayer-header,',
                                'html.bilispeed-custom-fs .mplayer-footer,',
                                ':fullscreen .bpx-player-top-wrap,',
                                ':fullscreen .bpx-player-state-wrap,',
                                ':fullscreen .bpx-player-contextmenu,',
                                ':fullscreen .bpx-player-toast-wrap,',
                                ':fullscreen .bpx-player-shadow-progress-area,',
                                ':-webkit-full-screen .bpx-player-top-wrap,',
                                ':-webkit-full-screen .bpx-player-state-wrap,',
                                ':-webkit-full-screen .bpx-player-contextmenu,',
                                ':-webkit-full-screen .bpx-player-toast-wrap,',
                                ':-webkit-full-screen .bpx-player-shadow-progress-area {',
                                '  display: none !important;',
                                '  pointer-events: none !important;',
                                '}',
                                'html.bilispeed-holding .bpx-player-control-wrap,',
                                'html.bilispeed-holding .bpx-player-control-bottom,',
                                'html.bilispeed-holding .bpx-player-top-wrap,',
                                'html.bilispeed-holding .bpx-player-state-wrap,',
                                'html.bilispeed-holding .bpx-player-contextmenu,',
                                'html.bilispeed-holding .bpx-player-toast-wrap,',
                                'html.bilispeed-holding .bpx-player-dialog-wrap,',
                                'html.bilispeed-holding .mplayer-control-wrap,',
                                'html.bilispeed-holding .mplayer-header,',
                                'html.bilispeed-holding .mplayer-footer {',
                                '  opacity: 0 !important;',
                                '  visibility: hidden !important;',
                                '  pointer-events: none !important;',
                                '  transition: none !important;',
                                '}',
                                '/* Custom danmaku & subtitle visibility toggles (covers all bpx-player + bili-danmaku-x + bili-subtitle-x layers) */',
                                'html.bilispeed-hide-danmaku .bpx-player-render-dm-wrap,',
                                'html.bilispeed-hide-danmaku .bpx-player-dm-wrap,',
                                'html.bilispeed-hide-danmaku .bpx-player-row-dm-wrap,',
                                'html.bilispeed-hide-danmaku .bpx-player-bas-dm-wrap,',
                                'html.bilispeed-hide-danmaku .bpx-player-adv-dm-wrap,',
                                'html.bilispeed-hide-danmaku .bpx-player-cmd-dm-wrap,',
                                'html.bilispeed-hide-danmaku .bpx-player-dm-mask-wrap,',
                                'html.bilispeed-hide-danmaku .bpx-player-dm-canvas,',
                                'html.bilispeed-hide-danmaku .bili-danmaku-x-dm,',
                                'html.bilispeed-hide-danmaku .bili-dm,',
                                'html.bilispeed-hide-danmaku .b-danmaku,',
                                'html.bilispeed-hide-danmaku .bpx-player-dm-item,',
                                'html.bilispeed-hide-danmaku .mplayer-danmaku {',
                                '  opacity: 0 !important;',
                                '  visibility: hidden !important;',
                                '}',
                                'html.bilispeed-hide-subtitle .bpx-player-subtitle-wrap,',
                                'html.bilispeed-hide-subtitle .bili-subtitle-x-subtitle-panel,',
                                'html.bilispeed-hide-subtitle .bpx-player-subtitle-panel {',
                                '  opacity: 0 !important;',
                                '  visibility: hidden !important;',
                                '}',
                                '/* Desktop Bilibili homepage: sync body & feed min-width to header (1100px) so 0px right gutter */',
                                'html.bilispeed-desktop-home body,',
                                'html.bilispeed-desktop-home #i_cecream,',
                                'html.bilispeed-desktop-home .bili-feed4 {',
                                '  min-width: 1100px !important;',
                                '  width: 100% !important;',
                                '}',
                                'html.bilispeed-desktop-home .palette-button-wrap,',
                                'html.bilispeed-desktop-home .fixed-sidenav-storage {',
                                '  display: none !important;',
                                '}',
                                'html.bilispeed-desktop-home .feed-roll-btn,',
                                'html.bilispeed-desktop-home .roll-btn-wrap {',
                                '  right: 8px !important;',
                                '  transform: none !important;',
                                '}',
                                'html.bilispeed-desktop-home .bili-header__channel,',
                                'html.bilispeed-desktop-home .bili-feed4-layout,',
                                'html.bilispeed-desktop-home .feed2 {',
                                '  width: 100% !important;',
                                '  max-width: 100% !important;',
                                '  margin-left: auto !important;',
                                '  margin-right: auto !important;',
                                '  padding-left: 36px !important;',
                                '  padding-right: 36px !important;',
                                '  box-sizing: border-box !important;',
                                '}',
                                'html.bilispeed-desktop-home .recommended-container_floor-aside,',
                                'html.bilispeed-desktop-home .recommended-container_floor-aside .container,',
                                'html.bilispeed-desktop-home .bili-feed4-layout .container {',
                                '  width: 100% !important;',
                                '  max-width: 100% !important;',
                                '  margin-left: auto !important;',
                                '  margin-right: auto !important;',
                                '  padding-left: 0 !important;',
                                '  padding-right: 0 !important;',
                                '  box-sizing: border-box !important;',
                                '}'
                            ].join('\n');
                            (document.head || document.documentElement).appendChild(baseStyle);
                        }

                        try {
                            var isDesktopHome = (location.hostname === 'www.bilibili.com') &&
                                (location.pathname === '/' || location.pathname === '/index.html');
                            if (document.documentElement) {
                                document.documentElement.classList.toggle('bilispeed-desktop-home', isDesktopHome);
                            }
                        } catch (_) {}

                        applyDynamicSubtitleAndVideoStyle();

                        var styleId = 'bilispeed-clean-style';
                        var existing = document.getElementById(styleId);
                        var shouldBlock = window.__biliSpeedCfg && window.__biliSpeedCfg.blockAppPrompts;
                        if (!shouldBlock) {
                            if (existing) existing.remove();
                            return;
                        }
                        if (!existing) {
                            var style = document.createElement('style');
                            style.id = styleId;
                            style.textContent = [
                                '.m-navbar-open, .open-app-btn, .launch-app-btn, .m-float-openapp,',
                                '.m-video-open-app, .bili-open-app, .openapp-dialog, .open-app-dialog,',
                                '.v-dialog-open-app, .m-home-openapp, .open-app-bar, .m-video2-awaken-btn,',
                                '.m-video-part-openapp, .awaken-btn, .callapp-btn, [class*="open-app"],',
                                '[class*="openApp"], [class*="OpenApp"], [class*="awaken-btn"] {',
                                '  display: none !important;',
                                '  visibility: hidden !important;',
                                '  pointer-events: none !important;',
                                '}'
                            ].join('\n');
                            (document.head || document.documentElement).appendChild(style);
                        }
                    }

                    function showBoostHud(speedVal) {
                        if (window.__biliSpeedNativeFsActive) return;
                        try {
                            var host = document.fullscreenElement || document.webkitFullscreenElement || document.body || document.documentElement;
                            if (!host) return;
                            var hud = document.getElementById('bilispeed-hold-hud');
                            if (!hud) {
                                hud = document.createElement('div');
                                hud.id = 'bilispeed-hold-hud';
                                hud.style.cssText = [
                                    'position: fixed',
                                    'top: 10px',
                                    'left: 50%',
                                    'transform: translateX(-50%) translateY(-6px) scale(0.94)',
                                    'opacity: 0',
                                    'transition: opacity 0.16s ease, transform 0.18s cubic-bezier(0.2, 0.85, 0.25, 1)',
                                    'z-index: 2147483647',
                                    'background: rgba(0, 0, 0, 0.46)',
                                    'backdrop-filter: blur(8px)',
                                    '-webkit-backdrop-filter: blur(8px)',
                                    'color: rgba(255, 255, 255, 0.94)',
                                    'border: 1px solid rgba(255, 255, 255, 0.16)',
                                    'border-radius: 999px',
                                    'padding: 3px 11px',
                                    'font-size: 11px',
                                    'font-weight: 600',
                                    'letter-spacing: 0.3px',
                                    'pointer-events: none',
                                    'user-select: none',
                                    'white-space: nowrap'
                                ].join(';');
                            }
                            if (hud.parentNode !== host) {
                                host.appendChild(hud);
                            }
                            var found = findPrimaryVideo();
                            var ct = (found && found.primary) ? (Number(found.primary.currentTime) || 0) : 0;
                            hud.textContent = ct > 0
                                ? ('▶▶ ' + formatSpeedLabel(speedVal) + ' · ' + formatClock(ct))
                                : ('▶▶ ' + formatSpeedLabel(speedVal));
                            hud.style.display = 'block';
                            requestAnimationFrame(function() {
                                hud.style.opacity = '1';
                                hud.style.transform = 'translateX(-50%) translateY(0) scale(1)';
                            });
                        } catch (_) {}
                    }

                    function hideBoostHud() {
                        try {
                            var hud = document.getElementById('bilispeed-hold-hud');
                            if (hud) {
                                hud.style.opacity = '0';
                                hud.style.transform = 'translateX(-50%) translateY(-6px) scale(0.94)';
                            }
                        } catch (_) {}
                    }

                    function isControlElement(target) {
                        if (!target || !target.closest) return false;
                        return !!target.closest(
                            'button, a, input, textarea, select, [role="button"], [role="slider"], ' +
                            '.bpx-player-control-wrap, .bpx-player-control-bottom, .bpx-player-ctrl-btn, ' +
                            '.bpx-player-progress-wrap, .bpx-player-sending-area, .bpx-player-top-wrap, ' +
                            '.mplayer-control-wrap, .mplayer-footer, .mplayer-header'
                        );
                    }

                    function isPointOnVideo(clientX, clientY, target) {
                        if (isControlElement(target)) return false;

                        var list = [];
                        collectMedia(document, list);
                        for (var i = 0; i < list.length; i++) {
                            var m = list[i];
                            if (!isVideoElement(m)) continue;
                            var rect = m.getBoundingClientRect();
                            if (rect.width > 80 && rect.height > 60 &&
                                clientX >= rect.left && clientX <= rect.right &&
                                clientY >= rect.top && clientY <= rect.bottom) {
                                return true;
                            }
                        }

                        if (target && target.closest) {
                            return !!target.closest(
                                '.bpx-player-video-wrap, .bpx-player-video-area, .bpx-player-video-perch, ' +
                                '.bilibili-player-video-wrap, .mplayer-video-wrap, bwp-video'
                            );
                        }
                        return false;
                    }

                    function clearAnyTextSelection() {
                        try {
                            if (window.getSelection) {
                                var sel = window.getSelection();
                                if (sel && sel.removeAllRanges) sel.removeAllRanges();
                            }
                        } catch (_) {}
                    }

                    function installLongPressHandler() {
                        if (window.__biliSpeedLongPressInstalled) return;
                        window.__biliSpeedLongPressInstalled = true;

                        var holdTimer = null;
                        var startX = 0;
                        var startY = 0;
                        var suppressClickUntil = 0;
                        var holdClassTimer = null;
                        var boostBlockerActive = false;

                        function blockTouchWhileBoosting(e) {
                            if (window.__biliSpeedBoosting && !window.__biliSpeedNativeFsActive) {
                                e.preventDefault();
                            }
                        }

                        function setBoostTouchBlocker(active) {
                            if (active === boostBlockerActive) return;
                            boostBlockerActive = active;
                            // Attach on window (capture) so preventDefault() ALWAYS runs BEFORE document passive touchend!
                            if (active) {
                                window.addEventListener('touchmove', blockTouchWhileBoosting, { capture: true, passive: false });
                                window.addEventListener('touchend', blockTouchWhileBoosting, { capture: true, passive: false });
                            } else {
                                window.removeEventListener('touchmove', blockTouchWhileBoosting, true);
                                window.removeEventListener('touchend', blockTouchWhileBoosting, true);
                            }
                        }

                        function clearHoldTimer() {
                            if (holdTimer) {
                                clearTimeout(holdTimer);
                                holdTimer = null;
                            }
                        }

                        function forceResetBoost() {
                            clearHoldTimer();
                            setBoostTouchBlocker(false);
                            if (holdClassTimer) {
                                clearTimeout(holdClassTimer);
                                holdClassTimer = null;
                            }
                            if (!window.__biliSpeedNativeFsActive) {
                                window.__biliSpeedBoosting = false;
                            }
                            suppressClickUntil = 0;
                            hideBoostHud();
                            if (document.documentElement) {
                                document.documentElement.classList.remove('bilispeed-holding');
                            }
                            if (window.__biliSpeedApply) window.__biliSpeedApply(true);
                        }

                        function startBoost() {
                            if (window.__biliSpeedNativeFsActive) return;
                            if (!window.__biliSpeedCfg || !window.__biliSpeedCfg.longPressBoost) return;
                            if (holdClassTimer) {
                                clearTimeout(holdClassTimer);
                                holdClassTimer = null;
                            }
                            window.__biliSpeedBoosting = true;
                            setBoostTouchBlocker(true);
                            clearAnyTextSelection();
                            if (document.documentElement) {
                                document.documentElement.classList.add('bilispeed-holding');
                            }
                            showBoostHud(window.__biliSpeedCfg.boostSpeed);
                            if (window.__biliSpeedApply) window.__biliSpeedApply(true);
                        }

                        function dismissPlayerHoverControls() {
                            try {
                                var nodes = document.querySelectorAll(
                                    '.bpx-player-container, .bpx-player-video-area, .bpx-player-primary-area, .mplayer'
                                );
                                for (var i = 0; i < nodes.length; i++) {
                                    nodes[i].dispatchEvent(new MouseEvent('mouseleave', { bubbles: false }));
                                    nodes[i].dispatchEvent(new MouseEvent('mouseout', { bubbles: true }));
                                    if (typeof PointerEvent === 'function') {
                                        nodes[i].dispatchEvent(new PointerEvent('pointerleave', { bubbles: false }));
                                        nodes[i].dispatchEvent(new PointerEvent('pointerout', { bubbles: true }));
                                    }
                                }
                            } catch (_) {}
                        }

                        function stopBoost() {
                            clearHoldTimer();
                            setBoostTouchBlocker(false);
                            if (!window.__biliSpeedBoosting) return;
                            window.__biliSpeedBoosting = false;
                            hideBoostHud();
                            clearAnyTextSelection();
                            dismissPlayerHoverControls();
                            if (window.__biliSpeedApply) window.__biliSpeedApply(true);
                            suppressClickUntil = Date.now() + 350;
                            if (holdClassTimer) clearTimeout(holdClassTimer);
                            holdClassTimer = setTimeout(function() {
                                holdClassTimer = null;
                                if (!window.__biliSpeedBoosting && document.documentElement) {
                                    document.documentElement.classList.remove('bilispeed-holding');
                                }
                            }, 4200);
                        }

                        document.addEventListener('touchstart', function(e) {
                            if (window.__biliSpeedNativeFsActive) return;
                            if (!window.__biliSpeedCfg || !window.__biliSpeedCfg.longPressBoost) return;
                            if (!e.touches || e.touches.length !== 1) {
                                stopBoost();
                                return;
                            }
                            var touch = e.touches[0];
                            if (!isPointOnVideo(touch.clientX, touch.clientY, e.target)) return;

                            startX = touch.clientX;
                            startY = touch.clientY;
                            clearHoldTimer();
                            holdTimer = setTimeout(startBoost, 280);
                        }, { capture: true, passive: true });

                        // Passive listener so Chromium 120Hz GPU compositor scrolls never block on JS main thread!
                        document.addEventListener('touchmove', function(e) {
                            if (window.__biliSpeedNativeFsActive || window.__biliSpeedBoosting) return;
                            if (!holdTimer || !e.touches || e.touches.length !== 1) return;
                            var dx = e.touches[0].clientX - startX;
                            var dy = e.touches[0].clientY - startY;
                            if (Math.hypot(dx, dy) > 14) {
                                clearHoldTimer();
                            }
                        }, { capture: true, passive: true });

                        document.addEventListener('touchend', function() {
                            if (window.__biliSpeedNativeFsActive) return;
                            if (window.__biliSpeedBoosting) {
                                stopBoost();
                                return;
                            }
                            clearHoldTimer();
                            if (holdClassTimer) {
                                clearTimeout(holdClassTimer);
                                holdClassTimer = null;
                                if (document.documentElement) {
                                    document.documentElement.classList.remove('bilispeed-holding');
                                }
                            }
                        }, { capture: true, passive: true });

                        document.addEventListener('touchcancel', function() {
                            if (!window.__biliSpeedNativeFsActive) stopBoost();
                        }, { capture: true, passive: true });

                        window.addEventListener('resize', forceResetBoost, { passive: true });
                        window.addEventListener('orientationchange', forceResetBoost, { passive: true });
                        window.addEventListener('blur', forceResetBoost, { passive: true });
                        document.addEventListener('fullscreenchange', forceResetBoost, { passive: true });
                        document.addEventListener('visibilitychange', forceResetBoost, { passive: true });

                        ['contextmenu', 'selectstart'].forEach(function(evt) {
                            document.addEventListener(evt, function(e) {
                                if (window.__biliSpeedBoosting || holdTimer || Date.now() < suppressClickUntil) {
                                    e.preventDefault();
                                    e.stopImmediatePropagation();
                                }
                            }, true);
                        });

                        document.addEventListener('click', function(e) {
                            if (Date.now() < suppressClickUntil) {
                                e.preventDefault();
                                e.stopImmediatePropagation();
                                suppressClickUntil = 0;
                            }
                        }, true);
                    }

                    window.__biliSpeedCollectMedia = collectMedia;
                    window.__biliSpeedReportState = reportState;
                    window.__biliSpeedApplySubStyle = applyDynamicSubtitleAndVideoStyle;
                    window.__biliSpeedFindEpisodeNodes = findEpisodeNodes;
                    window.__biliSpeedFindDanmakuCheckbox = findDanmakuCheckbox;
                    window.__biliSpeedFindAllDanmakuCheckboxes = findAllDanmakuCheckboxes;

                    function scheduleAdaptiveTick() {
                        if (window.__biliSpeedTickTimer) {
                            clearTimeout(window.__biliSpeedTickTimer);
                            window.__biliSpeedTickTimer = null;
                        }
                        var found = findPrimaryVideo();
                        var p = found.primary;
                        var activePlaying = !!(p && !p.paused && !p.ended);
                        // Active playback: 350ms responsive ticks; paused / homepage / hidden: 1500ms low-power cadence
                        var delayMs = (activePlaying && !document.hidden) ? 350 : 1500;
                        window.__biliSpeedTickTimer = setTimeout(function() {
                            window.__biliSpeedTickTimer = null;
                            if (window.__biliSpeedApply) {
                                window.__biliSpeedApply(false);
                            }
                            scheduleAdaptiveTick();
                        }, delayMs);
                    }

                    window.__biliSpeedRescheduleTick = scheduleAdaptiveTick;

                    window.__biliSpeedApply = function(force) {
                        var list = [];
                        collectMedia(document, list);
                        for (var i = 0; i < list.length; i++) {
                            bindMedia(list[i]);
                            enforceOnMedia(list[i], force);
                        }
                        var now = Date.now();
                        if (force || !window.__biliSpeedLastStyleSync || (now - window.__biliSpeedLastStyleSync >= 850)) {
                            window.__biliSpeedLastStyleSync = now;
                            applyBaseStyles();
                        }
                        reportState(!!force);
                    };

                    installLongPressHandler();

                    if (!window.__biliSpeedInstalled) {
                        window.__biliSpeedInstalled = true;
                        scheduleAdaptiveTick();
                        document.addEventListener('visibilitychange', function() {
                            if (window.__biliSpeedRescheduleTick) window.__biliSpeedRescheduleTick();
                        }, { passive: true });
                    }

                    window.__biliSpeedApply(true);
                    scheduleAdaptiveTick();
                } catch (_) {}
            })();
        """.trimIndent()
    }

    fun buildUpdateConfigScript(
        speed: Float,
        boostSpeed: Float,
        longPressBoostEnabled: Boolean,
        lockSpeed: Boolean,
        preservePitch: Boolean,
        blockAppPrompts: Boolean,
        display: PlayerDisplayConfig = PlayerDisplayConfig()
    ): String {
        val speedStr = String.format(Locale.US, "%.2f", speed)
        val boostStr = String.format(Locale.US, "%.2f", boostSpeed)
        val bgAlphaStr = String.format(Locale.US, "%.2f", display.subtitleBgAlpha)
        val fontScaleStr = String.format(Locale.US, "%.2f", display.subtitleFontScale)
        val dmOpacityStr = String.format(Locale.US, "%.2f", display.danmakuOpacity)
        val dmFontScaleStr = String.format(Locale.US, "%.2f", display.danmakuFontScale)
        val dmSpeedScaleStr = String.format(Locale.US, "%.2f", display.danmakuSpeedScale)
        val dmKeywordsJson = encodeJsStringArray(display.danmakuBlockKeywords)
        return """
            (function() {
                if (window.__biliSpeedCfg && window.__biliSpeedApply) {
                    window.__biliSpeedCfg.speed = $speedStr;
                    window.__biliSpeedCfg.boostSpeed = $boostStr;
                    window.__biliSpeedCfg.longPressBoost = $longPressBoostEnabled;
                    window.__biliSpeedCfg.lock = $lockSpeed;
                    window.__biliSpeedCfg.preservePitch = $preservePitch;
                    window.__biliSpeedCfg.blockAppPrompts = $blockAppPrompts;
                    window.__biliSpeedCfg.subBottomPx = ${display.subtitleBottomPx};
                    window.__biliSpeedCfg.subBgAlpha = $bgAlphaStr;
                    window.__biliSpeedCfg.subFontScale = $fontScaleStr;
                    window.__biliSpeedCfg.videoFillCover = ${display.videoFillCover};
                    window.__biliSpeedCfg.dmOpacity = $dmOpacityStr;
                    window.__biliSpeedCfg.dmAreaPercent = ${display.danmakuAreaPercent};
                    window.__biliSpeedCfg.dmFontScale = $dmFontScaleStr;
                    window.__biliSpeedCfg.dmSpeedScale = $dmSpeedScaleStr;
                    window.__biliSpeedCfg.dmAvoidSubtitle = ${display.danmakuAvoidSubtitle};
                    window.__biliSpeedCfg.dmBlockTop = ${display.danmakuBlockTop};
                    window.__biliSpeedCfg.dmBlockBottom = ${display.danmakuBlockBottom};
                    window.__biliSpeedCfg.dmBlockScroll = ${display.danmakuBlockScroll};
                    window.__biliSpeedCfg.dmBlockColor = ${display.danmakuBlockColor};
                    window.__biliSpeedCfg.dmBlockKeywordsEnabled = ${display.danmakuBlockKeywordsEnabled};
                    window.__biliSpeedCfg.dmBlockKeywords = $dmKeywordsJson;
                    window.__biliSpeedApply(true);
                } else {
                    ${buildInitAndApplyScript(speed, boostSpeed, longPressBoostEnabled, lockSpeed, preservePitch, blockAppPrompts, display)}
                }
            })();
        """.trimIndent()
    }

    fun buildSetNativeFsModeScript(active: Boolean): String = """
        (function() {
            try {
                window.__biliSpeedNativeFsActive = $active;
                if (!$active) {
                    window.__biliSpeedBoosting = false;
                    window.__biliSpeedFsControlsVisible = false;
                }
                if (document.documentElement) {
                    document.documentElement.classList.toggle('bilispeed-custom-fs', $active);
                    document.documentElement.classList.remove('bilispeed-holding');
                }
                var hud = document.getElementById('bilispeed-hold-hud');
                if (hud) hud.style.opacity = '0';
                if (window.__biliSpeedApplySubStyle) window.__biliSpeedApplySubStyle();
                if (window.__biliSpeedApply) window.__biliSpeedApply(true);
                setTimeout(function() {
                    try {
                        window.dispatchEvent(new Event('resize'));
                        if (window.__biliSpeedApplySubStyle) window.__biliSpeedApplySubStyle();
                    } catch (_) {}
                }, 150);
                setTimeout(function() {
                    try {
                        window.dispatchEvent(new Event('resize'));
                        if (window.__biliSpeedApplySubStyle) window.__biliSpeedApplySubStyle();
                    } catch (_) {}
                }, 480);
            } catch (_) {}
        })();
    """.trimIndent()

    fun buildSetFsControlsVisibleScript(visible: Boolean): String = """
        (function() {
            try {
                window.__biliSpeedFsControlsVisible = $visible;
                if (window.__biliSpeedApplySubStyle) window.__biliSpeedApplySubStyle();
            } catch (_) {}
        })();
    """.trimIndent()

    fun buildSetBoostOverrideScript(active: Boolean): String = """
        (function() {
            try {
                window.__biliSpeedBoosting = $active;
                if (window.__biliSpeedApply) window.__biliSpeedApply(true);
            } catch (_) {}
        })();
    """.trimIndent()

    fun buildSeekScript(deltaSeconds: Float): String {
        val delta = String.format(Locale.US, "%.1f", deltaSeconds)
        return """
            (function() {
                try {
                    var list = [];
                    if (window.__biliSpeedCollectMedia) {
                        window.__biliSpeedCollectMedia(document, list);
                    } else {
                        list = Array.prototype.slice.call(document.querySelectorAll('video, bwp-video'));
                    }
                    var target = null;
                    for (var i = 0; i < list.length; i++) {
                        if ((list[i].tagName === 'VIDEO' || list[i].tagName === 'BWP-VIDEO') && (!target || !list[i].paused)) target = list[i];
                    }
                    if (target && !isNaN(target.currentTime)) {
                        var next = Math.max(0, target.currentTime + ($delta));
                        if (!isNaN(target.duration) && target.duration > 0) {
                            next = Math.min(target.duration - 0.1, next);
                        }
                        target.currentTime = next;
                        if (window.__biliSpeedReportState) window.__biliSpeedReportState();
                    }
                } catch (_) {}
            })();
        """.trimIndent()
    }

    fun buildSetTimeScript(seconds: Double): String {
        val secStr = String.format(Locale.US, "%.2f", seconds.coerceAtLeast(0.0))
        return """
            (function() {
                try {
                    var list = [];
                    if (window.__biliSpeedCollectMedia) {
                        window.__biliSpeedCollectMedia(document, list);
                    } else {
                        list = Array.prototype.slice.call(document.querySelectorAll('video, bwp-video'));
                    }
                    var target = null;
                    for (var i = 0; i < list.length; i++) {
                        if ((list[i].tagName === 'VIDEO' || list[i].tagName === 'BWP-VIDEO') && (!target || !list[i].paused)) target = list[i];
                    }
                    if (target && !isNaN(target.duration) && target.duration > 0) {
                        target.currentTime = Math.min(target.duration - 0.1, Math.max(0, $secStr));
                        if (window.__biliSpeedReportState) window.__biliSpeedReportState();
                    }
                } catch (_) {}
            })();
        """.trimIndent()
    }

    fun buildTogglePlayScript(): String = """
        (function() {
            try {
                var list = [];
                if (window.__biliSpeedCollectMedia) {
                    window.__biliSpeedCollectMedia(document, list);
                } else {
                    list = Array.prototype.slice.call(document.querySelectorAll('video, bwp-video'));
                }
                var target = null;
                for (var i = 0; i < list.length; i++) {
                    if ((list[i].tagName === 'VIDEO' || list[i].tagName === 'BWP-VIDEO') && (!target || !list[i].paused)) target = list[i];
                }
                if (target) {
                    if (target.paused) target.play(); else target.pause();
                    if (window.__biliSpeedReportState) window.__biliSpeedReportState();
                }
            } catch (_) {}
        })();
    """.trimIndent()

    fun buildPauseAllMediaScript(): String = """
        (function() {
            try {
                var list = [];
                if (window.__biliSpeedCollectMedia) {
                    window.__biliSpeedCollectMedia(document, list);
                } else {
                    list = Array.prototype.slice.call(document.querySelectorAll('video, audio, bwp-video'));
                }
                for (var i = 0; i < list.length; i++) {
                    if (list[i] && !list[i].paused && typeof list[i].pause === 'function') {
                        list[i].pause();
                    }
                }
                if (window.__biliSpeedReportState) window.__biliSpeedReportState(true);
            } catch (_) {}
        })();
    """.trimIndent()

    fun buildKeepBackgroundPlaybackScript(): String = """
        (function() {
            try {
                var list = [];
                if (window.__biliSpeedCollectMedia) {
                    window.__biliSpeedCollectMedia(document, list);
                } else {
                    list = Array.prototype.slice.call(document.querySelectorAll('video, bwp-video'));
                }
                for (var i = 0; i < list.length; i++) {
                    var m = list[i];
                    if (m && (m.tagName === 'VIDEO' || m.tagName === 'BWP-VIDEO') && m.paused && !m.ended) {
                        var p = m.play();
                        if (p && typeof p.catch === 'function') p.catch(function() {});
                    }
                }
            } catch (_) {}
        })();
    """.trimIndent()

    /**
     * Multi-channel danmaku toggle:
     * 1) Optimistic lock window so 350ms polling never flickers the UI back
     * 2) CSS visibility layer (bilispeed-hide-danmaku) for instant visual effect
     * 3) Bilibili JS API (window.player) if exposed
     * 4) Click all matching Bilibili danmaku switch inputs / wrapper containers
     * 5) Fallback to Bilibili's native 'D' keyboard shortcut if checkbox state didn't flip
     */
    fun buildSetDanmakuVisibleScript(visible: Boolean): String = """
        (function() {
            try {
                window.__biliSpeedDanmakuTarget = $visible;
                window.__biliSpeedDanmakuLockUntil = Date.now() + 1200;

                if (document.documentElement) {
                    document.documentElement.classList.toggle('bilispeed-hide-danmaku', !$visible);
                }

                // Channel 1: Try Bilibili desktop player JS API if available
                try {
                    if (window.player) {
                        if (typeof window.player.setDanmakuEnable === 'function') {
                            window.player.setDanmakuEnable($visible);
                        } else if (window.player.danmaku) {
                            if ($visible && typeof window.player.danmaku.open === 'function') {
                                window.player.danmaku.open();
                            } else if (!$visible && typeof window.player.danmaku.close === 'function') {
                                window.player.danmaku.close();
                            } else if (typeof window.player.danmaku.visible === 'function') {
                                window.player.danmaku.visible($visible);
                            }
                        }
                    }
                } catch (_) {}

                // Channel 2: Toggle all Bilibili danmaku switch checkboxes / containers
                var list = window.__biliSpeedFindAllDanmakuCheckboxes
                    ? window.__biliSpeedFindAllDanmakuCheckboxes()
                    : Array.prototype.slice.call(document.querySelectorAll(
                        '.bpx-player-dm-switch input[type="checkbox"], .bui-danmaku-switch-input, .bpx-player-dm-root input[type="checkbox"]'
                    ));

                for (var i = 0; i < list.length; i++) {
                    var cb = list[i];
                    if (!!cb.checked !== $visible) {
                        cb.click();
                    }
                    if (!!cb.checked !== $visible) {
                        var wrap = cb.closest('.bpx-player-dm-switch, .bui-danmaku-switch, .bui-switch, label');
                        if (wrap && wrap !== cb) wrap.click();
                    }
                }

                // Channel 3: Fallback to Bilibili's official 'D' hotkey if checkbox still didn't flip
                var synced = list.length === 0;
                for (var j = 0; j < list.length; j++) {
                    if (!!list[j].checked === $visible) {
                        synced = true;
                        break;
                    }
                }
                if (!synced) {
                    var target = document.querySelector('.bpx-player-container') || document.body || document;
                    var ev = new KeyboardEvent('keydown', {
                        key: 'd',
                        code: 'KeyD',
                        keyCode: 68,
                        which: 68,
                        bubbles: true,
                        cancelable: true
                    });
                    target.dispatchEvent(ev);
                }

                if ($visible) {
                    setTimeout(function() {
                        try { window.dispatchEvent(new Event('resize')); } catch (_) {}
                    }, 100);
                }
                setTimeout(function() {
                    if (window.__biliSpeedReportState) window.__biliSpeedReportState(true);
                }, 180);
            } catch (_) {}
        })();
    """.trimIndent()

    fun buildSelectQualityScript(index: Int): String = """
        (function() {
            try {
                var nodes = document.querySelectorAll('.bpx-player-ctrl-quality-menu-item');
                if (nodes && nodes[$index]) {
                    nodes[$index].click();
                    setTimeout(function() {
                        if (window.__biliSpeedApply) window.__biliSpeedApply(true);
                    }, 400);
                }
            } catch (_) {}
        })();
    """.trimIndent()

    fun buildSelectSubtitleScript(index: Int): String = """
        (function() {
            try {
                var root = document.documentElement;
                if ($index < 0) {
                    if (root) root.classList.add('bilispeed-hide-subtitle');
                    var closeBtn = document.querySelector('.bpx-player-ctrl-subtitle-close-switch');
                    if (closeBtn && !closeBtn.classList.contains('bpx-state-active')) {
                        closeBtn.click();
                    }
                } else {
                    if (root) root.classList.remove('bilispeed-hide-subtitle');
                    var btn = document.querySelector('.bpx-player-ctrl-subtitle');
                    var nodes = document.querySelectorAll('.bpx-player-ctrl-subtitle-language-item');
                    if (nodes.length === 0 && btn) {
                        btn.dispatchEvent(new MouseEvent('mouseenter', { bubbles: true }));
                        nodes = document.querySelectorAll('.bpx-player-ctrl-subtitle-language-item');
                    }
                    if (nodes && nodes[$index]) {
                        nodes[$index].click();
                    } else if (btn) {
                        btn.click();
                    }
                }
                setTimeout(function() {
                    if (window.__biliSpeedApplySubStyle) window.__biliSpeedApplySubStyle();
                    if (window.__biliSpeedReportState) window.__biliSpeedReportState(true);
                }, 250);
            } catch (_) {}
        })();
    """.trimIndent()

    fun buildSelectEpisodeScript(index: Int): String = """
        (function() {
            try {
                var ep = window.__biliSpeedFindEpisodeNodes ? window.__biliSpeedFindEpisodeNodes() : { nodes: [] };
                if (ep.nodes && ep.nodes[$index]) {
                    var target = ep.nodes[$index];
                    var clickable = target.querySelector('a') || target;
                    clickable.click();
                    [450, 1200].forEach(function(ms) {
                        setTimeout(function() {
                            if (window.__biliSpeedApplySubStyle) window.__biliSpeedApplySubStyle();
                            if (window.__biliSpeedApply) window.__biliSpeedApply(true);
                        }, ms);
                    });
                }
            } catch (_) {}
        })();
    """.trimIndent()

    fun buildNextEpisodeScript(): String = """
        (function() {
            try {
                var nextBtn = document.querySelector('.bpx-player-ctrl-next');
                if (nextBtn) {
                    nextBtn.click();
                    [450, 1200].forEach(function(ms) {
                        setTimeout(function() {
                            if (window.__biliSpeedApplySubStyle) window.__biliSpeedApplySubStyle();
                            if (window.__biliSpeedApply) window.__biliSpeedApply(true);
                        }, ms);
                    });
                    return;
                }
                var ep = window.__biliSpeedFindEpisodeNodes ? window.__biliSpeedFindEpisodeNodes() : { nodes: [] };
                for (var i = 0; i < ep.nodes.length - 1; i++) {
                    var n = ep.nodes[i];
                    var active = n.classList.contains('bpx-state-active') ||
                        n.classList.contains('bpx-state-multi-active-item') ||
                        n.classList.contains('on') ||
                        n.classList.contains('active');
                    if (active) {
                        var nextNode = ep.nodes[i + 1];
                        (nextNode.querySelector('a') || nextNode).click();
                        [450, 1200].forEach(function(ms) {
                            setTimeout(function() {
                                if (window.__biliSpeedApplySubStyle) window.__biliSpeedApplySubStyle();
                                if (window.__biliSpeedApply) window.__biliSpeedApply(true);
                            }, ms);
                        });
                        break;
                    }
                }
            } catch (_) {}
        })();
    """.trimIndent()
}
