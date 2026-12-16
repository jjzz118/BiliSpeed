package com.bilispeed.app.web

import java.util.Locale

object SpeedScriptInjector {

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
        subtitleBottomPx: Int,
        subtitleBgAlpha: Float,
        subtitleFontScale: Float,
        videoFillCover: Boolean
    ): String {
        val speedStr = String.format(Locale.US, "%.2f", speed)
        val boostStr = String.format(Locale.US, "%.2f", boostSpeed)
        val bgAlphaStr = String.format(Locale.US, "%.2f", subtitleBgAlpha)
        val fontScaleStr = String.format(Locale.US, "%.2f", subtitleFontScale)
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
                        subBottomPx: $subtitleBottomPx,
                        subBgAlpha: $bgAlphaStr,
                        subFontScale: $fontScaleStr,
                        videoFillCover: $videoFillCover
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

                    function collectMedia(root, out) {
                        if (!root) return;
                        try {
                            var list = root.querySelectorAll ? root.querySelectorAll('video, audio') : [];
                            for (var i = 0; i < list.length; i++) {
                                out.push(list[i]);
                            }
                            var all = root.querySelectorAll ? root.querySelectorAll('*') : [];
                            for (var j = 0; j < all.length; j++) {
                                var el = all[j];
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
                            if (list[i].tagName === 'VIDEO') {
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
                            var btn = document.querySelector('.bpx-player-ctrl-subtitle');
                            if (btn) {
                                hasSub = true;
                            }
                            var nodes = document.querySelectorAll('.bpx-player-ctrl-subtitle-language-item');
                            if (hasSub && nodes.length === 0 && btn && !window.__biliSpeedSubProbed) {
                                window.__biliSpeedSubProbed = true;
                                btn.dispatchEvent(new MouseEvent('mouseenter', { bubbles: true }));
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
                                var subPanel = document.querySelector('.bpx-player-subtitle-panel-text');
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
                            '.bpx-player-ctrl-eplist-menu-item',
                            '.video-pod__list .video-pod__item',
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
                            var limit = Math.min(ep.nodes.length, 80);
                            for (var i = 0; i < limit; i++) {
                                var n = ep.nodes[i];
                                var titleEl = n.querySelector('.title, .part, .ep-title, .video-episode-card__info-title') || n;
                                var label = (titleEl.textContent || '').replace(/\s+/g, ' ').trim();
                                var active = n.classList.contains('bpx-state-active') ||
                                    n.classList.contains('on') ||
                                    n.classList.contains('active') ||
                                    n.getAttribute('data-active') === 'true' ||
                                    !!n.querySelector('.active, .playing-gif, .stat-playing');
                                if (label) {
                                    items.push(i + '::' + label.replace(/\|\||::/g, '').slice(0, 48) + '::' + (active ? '1' : '0'));
                                }
                            }
                            if (items.length > 1) hasNext = true;
                        } catch (_) {}
                        return { hasNext: hasNext, serialized: items.join('||') };
                    }

                    function applyPitch(media, preserve) {
                        try {
                            if ('preservesPitch' in media) media.preservesPitch = preserve;
                            if ('webkitPreservesPitch' in media) media.webkitPreservesPitch = preserve;
                            if ('mozPreservesPitch' in media) media.mozPreservesPitch = preserve;
                        } catch (_) {}
                    }

                    function enforceOnMedia(media, force) {
                        var cfg = window.__biliSpeedCfg;
                        if (!cfg || !media) return;
                        applyPitch(media, cfg.preservePitch);
                        var target = getActiveTargetSpeed();
                        if (force || cfg.lock || window.__biliSpeedBoosting) {
                            if (Math.abs(media.playbackRate - target) > 0.01) {
                                try {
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
                            }, { passive: true });
                        });
                    }

                    function reportState() {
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
                                var qInfo = readQualityInfo();
                                var sInfo = readSubtitleInfo();
                                var eInfo = readEpisodeInfo();
                                window.BiliSpeedBridge.onMediaState(
                                    true,
                                    !primary.paused && !primary.ended,
                                    Number(primary.playbackRate) || 1.0,
                                    found.count,
                                    ct,
                                    isFinite(dur) ? dur : 0,
                                    isFinite(bufEnd) ? bufEnd : 0,
                                    readDanmakuEnabled(),
                                    qInfo.currentLabel,
                                    qInfo.serialized,
                                    sInfo.hasSub,
                                    sInfo.enabled,
                                    sInfo.currentLabel,
                                    sInfo.serialized,
                                    eInfo.hasNext,
                                    eInfo.serialized
                                );
                            } else {
                                window.BiliSpeedBridge.onMediaState(false, false, 1.0, 0, 0, 0, 0, true, '', '', false, false, '', '', false, '');
                            }
                        } catch (_) {}
                    }

                    function applyDynamicSubtitleAndVideoStyle() {
                        try {
                            var cfg = window.__biliSpeedCfg;
                            if (!cfg) return;
                            var styleId = 'bilispeed-subtitle-custom-style';
                            var style = document.getElementById(styleId);
                            if (!style) {
                                style = document.createElement('style');
                                style.id = styleId;
                                (document.head || document.documentElement).appendChild(style);
                            }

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
                            var outlineShadow = alpha < 0.35
                                ? '0 1px 3px rgba(0,0,0,0.96), 0 0 6px rgba(0,0,0,0.88), 1px 0 1px rgba(0,0,0,0.92), -1px 0 1px rgba(0,0,0,0.92), 0 -1px 1px rgba(0,0,0,0.92)'
                                : '0 1px 2px rgba(0,0,0,0.75)';
                            var textStroke = alpha < 0.35 ? '0.4px rgba(0,0,0,0.85)' : '0px transparent';
                            var bgRgba = 'rgba(0, 0, 0, ' + alpha.toFixed(2) + ')';
                            var radiusPx = alpha > 0.02 ? '6px' : '0px';
                            var padVal = alpha > 0.02 ? '2px 8px' : '1px 4px';
                            var fitMode = cfg.videoFillCover ? 'cover' : 'contain';

                            style.textContent = [
                                '/* Fullscreen subtitle wrapper: full viewport reference frame so bottom offset works accurately */',
                                'html.bilispeed-custom-fs .bpx-player-subtitle-wrap,',
                                ':fullscreen .bpx-player-subtitle-wrap,',
                                ':-webkit-full-screen .bpx-player-subtitle-wrap,',
                                'html.bilispeed-custom-fs .bpx-player-subtitle-panel,',
                                ':fullscreen .bpx-player-subtitle-panel,',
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
                                '/* Real Bilibili positioning container (.bpx-player-subtitle-panel-position) */',
                                'html.bilispeed-custom-fs .bpx-player-subtitle-panel-position,',
                                'html.bilispeed-custom-fs .bpx-player-subtitle-panel-position[data-position],',
                                ':fullscreen .bpx-player-subtitle-panel-position,',
                                ':fullscreen .bpx-player-subtitle-panel-position[data-position],',
                                ':-webkit-full-screen .bpx-player-subtitle-panel-position,',
                                ':-webkit-full-screen .bpx-player-subtitle-panel-position[data-position] {',
                                '  position: absolute !important;',
                                '  bottom: ' + effectiveBottom + 'px !important;',
                                '  top: auto !important;',
                                '  left: 50% !important;',
                                '  right: auto !important;',
                                '  margin: 0 !important;',
                                '  padding: 0 !important;',
                                '  width: auto !important;',
                                '  max-width: 92% !important;',
                                '  transform: translateX(-50%) scale(' + scale.toFixed(2) + ') !important;',
                                '  transform-origin: bottom center !important;',
                                '  transition: bottom 0.22s cubic-bezier(0.2, 0.85, 0.25, 1), transform 0.16s ease !important;',
                                '}',
                                '/* Clear outer wrapper backgrounds so alpha never double-stacks */',
                                '.bpx-player-subtitle-panel-position,',
                                '.bpx-player-subtitle-panel-major-group,',
                                '.bpx-player-subtitle-panel-minor-group,',
                                '.bpx-player-subtitle-panel-item {',
                                '  background: transparent !important;',
                                '  background-color: transparent !important;',
                                '  box-shadow: none !important;',
                                '}',
                                '/* Apply personalized background alpha & crisp cinema outline directly to subtitle text */',
                                '.bpx-player-subtitle-panel-text,',
                                '.bpx-player-subtitle-panel-major-group > span,',
                                '.bpx-player-subtitle-panel-minor-group > span {',
                                '  background: ' + bgRgba + ' !important;',
                                '  background-color: ' + bgRgba + ' !important;',
                                '  text-shadow: ' + outlineShadow + ' !important;',
                                '  -webkit-text-stroke: ' + textStroke + ' !important;',
                                '  border-radius: ' + radiusPx + ' !important;',
                                '  padding: ' + padVal + ' !important;',
                                '  box-shadow: none !important;',
                                '}',
                                '.bpx-player-subtitle-panel-text *,',
                                '.bpx-player-subtitle-panel-major-group > span *,',
                                '.bpx-player-subtitle-panel-minor-group > span * {',
                                '  background: transparent !important;',
                                '  background-color: transparent !important;',
                                '  text-shadow: inherit !important;',
                                '}',
                                'video::cue {',
                                '  background-color: ' + bgRgba + ' !important;',
                                '  text-shadow: ' + outlineShadow + ' !important;',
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
                            ].join('\n');

                            // Also directly sync live DOM nodes to override any inline !important styles Bilibili writes per cue
                            var posNodes = document.querySelectorAll('.bpx-player-subtitle-panel-position');
                            for (var p = 0; p < posNodes.length; p++) {
                                var ps = posNodes[p].style;
                                if (window.__biliSpeedNativeFsActive) {
                                    ps.setProperty('position', 'absolute', 'important');
                                    ps.setProperty('bottom', effectiveBottom + 'px', 'important');
                                    ps.setProperty('top', 'auto', 'important');
                                    ps.setProperty('left', '50%', 'important');
                                    ps.setProperty('right', 'auto', 'important');
                                    ps.setProperty('transform', 'translateX(-50%) scale(' + scale.toFixed(2) + ')', 'important');
                                    ps.setProperty('transform-origin', 'bottom center', 'important');
                                } else {
                                    ps.removeProperty('bottom');
                                    ps.removeProperty('top');
                                    ps.removeProperty('left');
                                    ps.removeProperty('right');
                                    ps.removeProperty('transform');
                                    ps.removeProperty('transform-origin');
                                }
                            }
                            var textNodes = document.querySelectorAll(
                                '.bpx-player-subtitle-panel-text, .bpx-player-subtitle-panel-major-group > span, .bpx-player-subtitle-panel-minor-group > span'
                            );
                            for (var t = 0; t < textNodes.length; t++) {
                                var ts = textNodes[t].style;
                                ts.setProperty('background', bgRgba, 'important');
                                ts.setProperty('background-color', bgRgba, 'important');
                                ts.setProperty('text-shadow', outlineShadow, 'important');
                                ts.setProperty('-webkit-text-stroke', textStroke, 'important');
                                ts.setProperty('border-radius', radiusPx, 'important');
                                ts.setProperty('padding', padVal, 'important');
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
                                '/* Keep danmaku canvas/layer visible without breaking Bilibili flex/canvas display modes */',
                                'html.bilispeed-custom-fs:not(.bilispeed-hide-danmaku) .bpx-player-dm-wrap,',
                                'html.bilispeed-custom-fs:not(.bilispeed-hide-danmaku) .bpx-player-row-dm-wrap,',
                                'html.bilispeed-custom-fs:not(.bilispeed-hide-danmaku) .bpx-player-dm-canvas {',
                                '  opacity: 1 !important;',
                                '  visibility: visible !important;',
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
                                '/* Custom danmaku & subtitle visibility toggles */',
                                'html.bilispeed-hide-danmaku .bpx-player-dm-wrap,',
                                'html.bilispeed-hide-danmaku .bpx-player-row-dm-wrap,',
                                'html.bilispeed-hide-danmaku .bpx-player-dm-canvas,',
                                'html.bilispeed-hide-danmaku .b-danmaku,',
                                'html.bilispeed-hide-danmaku .mplayer-danmaku {',
                                '  opacity: 0 !important;',
                                '  visibility: hidden !important;',
                                '}',
                                'html.bilispeed-hide-subtitle .bpx-player-subtitle-wrap,',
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
                            hud.textContent = '▶▶ ' + formatSpeedLabel(speedVal);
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
                            if (m.tagName !== 'VIDEO') continue;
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

                        function clearHoldTimer() {
                            if (holdTimer) {
                                clearTimeout(holdTimer);
                                holdTimer = null;
                            }
                        }

                        function forceResetBoost() {
                            clearHoldTimer();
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

                        document.addEventListener('touchmove', function(e) {
                            if (window.__biliSpeedNativeFsActive) return;
                            if (window.__biliSpeedBoosting) {
                                e.preventDefault();
                                return;
                            }
                            if (!holdTimer || !e.touches || e.touches.length !== 1) return;
                            var dx = e.touches[0].clientX - startX;
                            var dy = e.touches[0].clientY - startY;
                            if (Math.hypot(dx, dy) > 14) {
                                clearHoldTimer();
                            }
                        }, { capture: true, passive: false });

                        document.addEventListener('touchend', function(e) {
                            if (window.__biliSpeedNativeFsActive) return;
                            if (window.__biliSpeedBoosting) {
                                e.preventDefault();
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
                        }, { capture: true, passive: false });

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

                    window.__biliSpeedApply = function(force) {
                        var list = [];
                        collectMedia(document, list);
                        for (var i = 0; i < list.length; i++) {
                            bindMedia(list[i]);
                            enforceOnMedia(list[i], force);
                        }
                        applyBaseStyles();
                        reportState();
                    };

                    installLongPressHandler();

                    if (!window.__biliSpeedInstalled) {
                        window.__biliSpeedInstalled = true;
                        setInterval(function() {
                            if (window.__biliSpeedApply) {
                                window.__biliSpeedApply(false);
                            }
                        }, 350);

                        if (window.MutationObserver && document.documentElement) {
                            var pending = false;
                            var observer = new MutationObserver(function() {
                                if (pending) return;
                                pending = true;
                                setTimeout(function() {
                                    pending = false;
                                    if (window.__biliSpeedApply) {
                                        window.__biliSpeedApply(false);
                                    }
                                }, 350);
                            });
                            observer.observe(document.documentElement, { childList: true, subtree: true });
                        }
                    }

                    window.__biliSpeedApply(true);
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
        subtitleBottomPx: Int,
        subtitleBgAlpha: Float,
        subtitleFontScale: Float,
        videoFillCover: Boolean
    ): String {
        val speedStr = String.format(Locale.US, "%.2f", speed)
        val boostStr = String.format(Locale.US, "%.2f", boostSpeed)
        val bgAlphaStr = String.format(Locale.US, "%.2f", subtitleBgAlpha)
        val fontScaleStr = String.format(Locale.US, "%.2f", subtitleFontScale)
        return """
            (function() {
                if (window.__biliSpeedCfg && window.__biliSpeedApply) {
                    window.__biliSpeedCfg.speed = $speedStr;
                    window.__biliSpeedCfg.boostSpeed = $boostStr;
                    window.__biliSpeedCfg.longPressBoost = $longPressBoostEnabled;
                    window.__biliSpeedCfg.lock = $lockSpeed;
                    window.__biliSpeedCfg.preservePitch = $preservePitch;
                    window.__biliSpeedCfg.blockAppPrompts = $blockAppPrompts;
                    window.__biliSpeedCfg.subBottomPx = $subtitleBottomPx;
                    window.__biliSpeedCfg.subBgAlpha = $bgAlphaStr;
                    window.__biliSpeedCfg.subFontScale = $fontScaleStr;
                    window.__biliSpeedCfg.videoFillCover = $videoFillCover;
                    window.__biliSpeedApply(true);
                } else {
                    ${buildInitAndApplyScript(speed, boostSpeed, longPressBoostEnabled, lockSpeed, preservePitch, blockAppPrompts, subtitleBottomPx, subtitleBgAlpha, subtitleFontScale, videoFillCover)}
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
                        list = Array.prototype.slice.call(document.querySelectorAll('video'));
                    }
                    var target = null;
                    for (var i = 0; i < list.length; i++) {
                        if (list[i].tagName === 'VIDEO' && (!target || !list[i].paused)) target = list[i];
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
                        list = Array.prototype.slice.call(document.querySelectorAll('video'));
                    }
                    var target = null;
                    for (var i = 0; i < list.length; i++) {
                        if (list[i].tagName === 'VIDEO' && (!target || !list[i].paused)) target = list[i];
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
                    list = Array.prototype.slice.call(document.querySelectorAll('video'));
                }
                var target = null;
                for (var i = 0; i < list.length; i++) {
                    if (list[i].tagName === 'VIDEO' && (!target || !list[i].paused)) target = list[i];
                }
                if (target) {
                    if (target.paused) target.play(); else target.pause();
                    if (window.__biliSpeedReportState) window.__biliSpeedReportState();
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
                    if (window.__biliSpeedReportState) window.__biliSpeedReportState();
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
                    if (window.__biliSpeedReportState) window.__biliSpeedReportState();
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
                    setTimeout(function() {
                        if (window.__biliSpeedApply) window.__biliSpeedApply(true);
                    }, 500);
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
                    setTimeout(function() {
                        if (window.__biliSpeedApply) window.__biliSpeedApply(true);
                    }, 500);
                    return;
                }
                var ep = window.__biliSpeedFindEpisodeNodes ? window.__biliSpeedFindEpisodeNodes() : { nodes: [] };
                for (var i = 0; i < ep.nodes.length - 1; i++) {
                    var n = ep.nodes[i];
                    var active = n.classList.contains('bpx-state-active') || n.classList.contains('on') || n.classList.contains('active');
                    if (active) {
                        var nextNode = ep.nodes[i + 1];
                        (nextNode.querySelector('a') || nextNode).click();
                        break;
                    }
                }
            } catch (_) {}
        })();
    """.trimIndent()
}
