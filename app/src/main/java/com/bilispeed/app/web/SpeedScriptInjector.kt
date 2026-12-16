package com.bilispeed.app.web

import java.util.Locale

object SpeedScriptInjector {

    const val MOBILE_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    /**
     * Installs or updates the persistent playback speed controller, direct video-surface
     * long-press speed boost (like native Bilibili mobile app), and open-app nag blocker.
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

                    function applyCleanCss() {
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
                                    'top: 18px',
                                    'left: 50%',
                                    'transform: translateX(-50%)',
                                    'z-index: 2147483647',
                                    'background: rgba(18, 19, 24, 0.86)',
                                    'color: #FFFFFF',
                                    'border: 1.5px solid #FB7299',
                                    'border-radius: 999px',
                                    'padding: 7px 18px',
                                    'font-size: 14px',
                                    'font-weight: 700',
                                    'letter-spacing: 0.3px',
                                    'box-shadow: 0 4px 16px rgba(0,0,0,0.45)',
                                    'pointer-events: none',
                                    'user-select: none',
                                    'white-space: nowrap'
                                ].join(';');
                            }
                            if (hud.parentNode !== host) {
                                host.appendChild(hud);
                            }
                            hud.textContent = '⚡ 正在 ' + formatSpeedLabel(speedVal) + ' 极速播放 >>';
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

                        // 1. Check direct bounding box of any active <video> element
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

                        // 2. Fallback: Bilibili desktop / mobile video area wrappers
                        if (target && target.closest) {
                            return !!target.closest(
                                '.bpx-player-video-wrap, .bpx-player-video-area, .bpx-player-video-perch, ' +
                                '.bilibili-player-video-wrap, .mplayer-video-wrap, bwp-video'
                            );
                        }
                        return false;
                    }

                    function installLongPressHandler() {
                        if (window.__biliSpeedLongPressInstalled) return;
                        window.__biliSpeedLongPressInstalled = true;

                        var holdTimer = null;
                        var startX = 0;
                        var startY = 0;
                        var suppressNextClick = false;
                        var suppressTimer = null;

                        function clearHoldTimer() {
                            if (holdTimer) {
                                clearTimeout(holdTimer);
                                holdTimer = null;
                            }
                        }

                        function startBoost() {
                            if (!window.__biliSpeedCfg || !window.__biliSpeedCfg.longPressBoost) return;
                            window.__biliSpeedBoosting = true;
                            suppressNextClick = true;
                            if (suppressTimer) {
                                clearTimeout(suppressTimer);
                                suppressTimer = null;
                            }
                            showBoostHud(window.__biliSpeedCfg.boostSpeed);
                            if (window.__biliSpeedApply) window.__biliSpeedApply(true);
                        }

                        function stopBoost() {
                            clearHoldTimer();
                            if (!window.__biliSpeedBoosting) return;
                            window.__biliSpeedBoosting = false;
                            hideBoostHud();
                            if (window.__biliSpeedApply) window.__biliSpeedApply(true);
                            // Prevent synthetic click after long-press release from pausing the video
                            suppressTimer = setTimeout(function() {
                                suppressNextClick = false;
                            }, 450);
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
                            holdTimer = setTimeout(startBoost, 300);
                        }, { capture: true, passive: true });

                        document.addEventListener('touchmove', function(e) {
                            if (!holdTimer || !e.touches || e.touches.length !== 1) return;
                            var dx = e.touches[0].clientX - startX;
                            var dy = e.touches[0].clientY - startY;
                            if (Math.hypot(dx, dy) > 14) {
                                clearHoldTimer();
                            }
                        }, { capture: true, passive: true });

                        document.addEventListener('touchend', function() {
                            stopBoost();
                        }, { capture: true, passive: true });

                        document.addEventListener('touchcancel', function() {
                            stopBoost();
                        }, { capture: true, passive: true });

                        // Suppress browser context menu while holding on video
                        document.addEventListener('contextmenu', function(e) {
                            if (window.__biliSpeedBoosting || holdTimer) {
                                e.preventDefault();
                                e.stopPropagation();
                            }
                        }, true);

                        // Suppress accidental click-to-pause right after releasing long-press boost
                        document.addEventListener('click', function(e) {
                            if (suppressNextClick) {
                                e.preventDefault();
                                e.stopPropagation();
                                suppressNextClick = false;
                                if (suppressTimer) {
                                    clearTimeout(suppressTimer);
                                    suppressTimer = null;
                                }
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
                        applyCleanCss();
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
                }
            } catch (_) {}
        })();
    """.trimIndent()
}
