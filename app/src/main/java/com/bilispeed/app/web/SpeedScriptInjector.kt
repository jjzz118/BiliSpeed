package com.bilispeed.app.web

import java.util.Locale

object SpeedScriptInjector {

    const val MOBILE_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    /**
     * Installs or updates:
     * 1. Persistent playbackRate + pitch preservation across Shadow DOM & iframes
     * 2. Safe, non-freezing immersive video-surface long-press boost (auto-resets on rotation/resize)
     * 3. Desktop Bilibili homepage symmetrical alignment polish + open-app nag blocker
     */
    fun buildInitAndApplyScript(
        speed: Float,
        boostSpeed: Float,
        longPressBoostEnabled: Boolean,
        lockSpeed: Boolean,
        preservePitch: Boolean,
        blockAppPrompts: Boolean
    ): String {
        val speedStr = String.format(Locale.US, "%.2f", speed)
        val boostStr = String.format(Locale.US, "%.2f", boostSpeed)
        return """
            (function() {
                try {
                    window.__biliSpeedCfg = {
                        speed: $speedStr,
                        boostSpeed: $boostStr,
                        longPressBoost: $longPressBoostEnabled,
                        lock: $lockSpeed,
                        preservePitch: $preservePitch,
                        blockAppPrompts: $blockAppPrompts
                    };

                    if (typeof window.__biliSpeedBoosting !== 'boolean') {
                        window.__biliSpeedBoosting = false;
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

                        ['loadedmetadata', 'loadeddata', 'canplay', 'play', 'playing', 'ratechange'].forEach(function(evt) {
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
                            var list = [];
                            collectMedia(document, list);
                            var primary = null;
                            for (var i = 0; i < list.length; i++) {
                                if (list[i].tagName === 'VIDEO') {
                                    if (!primary || !list[i].paused) primary = list[i];
                                }
                            }
                            if (!primary && list.length > 0) primary = list[0];
                            if (primary) {
                                window.BiliSpeedBridge.onMediaState(
                                    true,
                                    !primary.paused && !primary.ended,
                                    Number(primary.playbackRate) || 1.0,
                                    list.length
                                );
                            } else {
                                window.BiliSpeedBridge.onMediaState(false, false, 1.0, 0);
                            }
                        } catch (_) {}
                    }

                    function applyBaseStyles() {
                        // 1. Immersive video surface + Desktop Bilibili homepage symmetry polish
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
                                '/* Desktop Bilibili homepage: hide right floating sidebar without touching html/body scroll */',
                                'html.bilispeed-desktop-home .palette-button-wrap,',
                                'html.bilispeed-desktop-home .fixed-sidenav-storage {',
                                '  display: none !important;',
                                '}',
                                'html.bilispeed-desktop-home .bili-feed4-layout,',
                                'html.bilispeed-desktop-home .feed2 {',
                                '  margin-left: auto !important;',
                                '  margin-right: auto !important;',
                                '}'
                            ].join('\n');
                            (document.head || document.documentElement).appendChild(baseStyle);
                        }

                        // Toggle desktop-home alignment class only on www.bilibili.com homepage
                        try {
                            var isDesktopHome = (location.hostname === 'www.bilibili.com') &&
                                (location.pathname === '/' || location.pathname === '/index.html');
                            if (document.documentElement) {
                                document.documentElement.classList.toggle('bilispeed-desktop-home', isDesktopHome);
                            }
                        } catch (_) {}

                        // 2. Optional open-app nag blocker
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
                                    'transform: translateX(-50%)',
                                    'z-index: 2147483647',
                                    'background: rgba(0, 0, 0, 0.44)',
                                    'backdrop-filter: blur(6px)',
                                    '-webkit-backdrop-filter: blur(6px)',
                                    'color: rgba(255, 255, 255, 0.92)',
                                    'border: 1px solid rgba(255, 255, 255, 0.16)',
                                    'border-radius: 999px',
                                    'padding: 3px 10px',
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
                        } catch (_) {}
                    }

                    function hideBoostHud() {
                        try {
                            var hud = document.getElementById('bilispeed-hold-hud');
                            if (hud) hud.style.display = 'none';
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
                            window.__biliSpeedBoosting = false;
                            suppressClickUntil = 0;
                            hideBoostHud();
                            if (document.documentElement) {
                                document.documentElement.classList.remove('bilispeed-holding');
                            }
                            if (window.__biliSpeedApply) window.__biliSpeedApply(true);
                        }

                        function startBoost() {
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
                            // Only suppress the single synthetic click right after releasing long-press
                            suppressClickUntil = Date.now() + 350;
                            // Keep hiding Bilibili's auto-shown progress bar until its ~3.5s hover timer expires
                            // (an intentional short tap clears this immediately so normal taps still show controls)
                            if (holdClassTimer) clearTimeout(holdClassTimer);
                            holdClassTimer = setTimeout(function() {
                                holdClassTimer = null;
                                if (!window.__biliSpeedBoosting && document.documentElement) {
                                    document.documentElement.classList.remove('bilispeed-holding');
                                }
                            }, 4200);
                        }

                        document.addEventListener('touchstart', function(e) {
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
                            if (window.__biliSpeedBoosting) {
                                e.preventDefault();
                                stopBoost();
                                return;
                            }
                            clearHoldTimer();
                            // User performed a normal short tap: immediately allow player controls to show again
                            if (holdClassTimer) {
                                clearTimeout(holdClassTimer);
                                holdClassTimer = null;
                                if (document.documentElement) {
                                    document.documentElement.classList.remove('bilispeed-holding');
                                }
                            }
                        }, { capture: true, passive: false });

                        document.addEventListener('touchcancel', function() {
                            stopBoost();
                        }, { capture: true, passive: true });

                        // Always reset boost state on rotation / resize / fullscreen / tab switch so touch never locks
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

                        // Only swallow the synthetic click right after releasing long-press (never block pointerdown/mousedown!)
                        document.addEventListener('click', function(e) {
                            if (Date.now() < suppressClickUntil) {
                                e.preventDefault();
                                e.stopImmediatePropagation();
                                suppressClickUntil = 0;
                            }
                        }, true);
                    }

                    window.__biliSpeedCollectMedia = collectMedia;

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
                        }, 500);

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
        blockAppPrompts: Boolean
    ): String {
        val speedStr = String.format(Locale.US, "%.2f", speed)
        val boostStr = String.format(Locale.US, "%.2f", boostSpeed)
        return """
            (function() {
                if (window.__biliSpeedCfg && window.__biliSpeedApply) {
                    window.__biliSpeedCfg.speed = $speedStr;
                    window.__biliSpeedCfg.boostSpeed = $boostStr;
                    window.__biliSpeedCfg.longPressBoost = $longPressBoostEnabled;
                    window.__biliSpeedCfg.lock = $lockSpeed;
                    window.__biliSpeedCfg.preservePitch = $preservePitch;
                    window.__biliSpeedCfg.blockAppPrompts = $blockAppPrompts;
                    window.__biliSpeedApply(true);
                } else {
                    ${buildInitAndApplyScript(speed, boostSpeed, longPressBoostEnabled, lockSpeed, preservePitch, blockAppPrompts)}
                }
            })();
        """.trimIndent()
    }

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
                    }
                } catch (_) {}
            })();
        """.trimIndent()
    }

    /**
     * Toggles true edge-to-edge web-fullscreen for Bilibili video pages.
     * Returns "ok" if a video/player was found and toggled, or "no_video" when called on non-video pages.
     */
    fun buildSetNativeFullscreenScript(enabled: Boolean): String = """
        (function() {
            try {
                var styleId = 'bilispeed-native-full-style';
                if (!document.getElementById(styleId)) {
                    var style = document.createElement('style');
                    style.id = styleId;
                    style.textContent = [
                        'html.bilispeed-native-full, html.bilispeed-native-full body {',
                        '  overflow: hidden !important;',
                        '  background: #000 !important;',
                        '}',
                        'html.bilispeed-native-full #bilibili-player,',
                        'html.bilispeed-native-full .bpx-player-container,',
                        'html.bilispeed-native-full .mplayer,',
                        'html.bilispeed-native-full .player-container {',
                        '  position: fixed !important;',
                        '  top: 0 !important;',
                        '  left: 0 !important;',
                        '  right: 0 !important;',
                        '  bottom: 0 !important;',
                        '  width: 100vw !important;',
                        '  height: 100vh !important;',
                        '  max-width: 100vw !important;',
                        '  max-height: 100vh !important;',
                        '  margin: 0 !important;',
                        '  padding: 0 !important;',
                        '  z-index: 2147483640 !important;',
                        '  background: #000 !important;',
                        '}',
                        'html.bilispeed-native-full .bpx-player-video-area,',
                        'html.bilispeed-native-full .bpx-player-video-wrap,',
                        'html.bilispeed-native-full .mplayer-video-wrap {',
                        '  width: 100% !important;',
                        '  height: 100% !important;',
                        '}',
                        'html.bilispeed-native-full video {',
                        '  width: 100% !important;',
                        '  height: 100% !important;',
                        '  object-fit: contain !important;',
                        '}'
                    ].join('\n');
                    (document.head || document.documentElement).appendChild(style);
                }

                var root = document.documentElement;
                var webBtn = document.querySelector('.bpx-player-ctrl-web');
                var container = document.querySelector('#bilibili-player, .bpx-player-container, .mplayer, .player-container');
                var videos = [];
                if (window.__biliSpeedCollectMedia) {
                    window.__biliSpeedCollectMedia(document, videos);
                } else {
                    videos = Array.prototype.slice.call(document.querySelectorAll('video'));
                }
                var hasVideo = !!(container || videos.some(function(v) { return v.tagName === 'VIDEO'; }));
                var isWebFull = !!(
                    (container && container.getAttribute('data-screen') === 'web') ||
                    (document.body && document.body.classList.contains('webscreen-fix'))
                );

                if ($enabled) {
                    if (!hasVideo) return 'no_video';
                    if (root) root.classList.add('bilispeed-native-full');
                    if (webBtn && !isWebFull) {
                        webBtn.click();
                    }
                    window.dispatchEvent(new Event('resize'));
                    return 'ok';
                } else {
                    if (root) root.classList.remove('bilispeed-native-full');
                    if (webBtn && isWebFull) {
                        webBtn.click();
                    }
                    window.dispatchEvent(new Event('resize'));
                    return 'ok';
                }
            } catch (_) {
                return 'error';
            }
        })();
    """.trimIndent()
}
