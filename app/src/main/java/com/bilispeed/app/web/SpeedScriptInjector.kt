package com.bilispeed.app.web

import java.util.Locale

object SpeedScriptInjector {

    const val MOBILE_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    /**
     * Installs or updates the persistent playback speed controller + open-app nag blocker inside the page.
     */
    fun buildInitAndApplyScript(
        speed: Float,
        lockSpeed: Boolean,
        preservePitch: Boolean,
        blockAppPrompts: Boolean
    ): String {
        val speedStr = String.format(Locale.US, "%.2f", speed)
        return """
            (function() {
                try {
                    window.__biliSpeedCfg = {
                        speed: $speedStr,
                        lock: $lockSpeed,
                        preservePitch: $preservePitch,
                        blockAppPrompts: $blockAppPrompts
                    };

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
                        var target = cfg.speed;
                        if (force || cfg.lock) {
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
                                if (window.__biliSpeedCfg && window.__biliSpeedCfg.lock) {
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

                    if (!window.__biliSpeedInstalled) {
                        window.__biliSpeedInstalled = true;
                        // Periodic guard for SPA transitions & quality switches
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
        lockSpeed: Boolean,
        preservePitch: Boolean,
        blockAppPrompts: Boolean
    ): String {
        val speedStr = String.format(Locale.US, "%.2f", speed)
        return """
            (function() {
                if (window.__biliSpeedCfg && window.__biliSpeedApply) {
                    window.__biliSpeedCfg.speed = $speedStr;
                    window.__biliSpeedCfg.lock = $lockSpeed;
                    window.__biliSpeedCfg.preservePitch = $preservePitch;
                    window.__biliSpeedCfg.blockAppPrompts = $blockAppPrompts;
                    window.__biliSpeedApply(true);
                } else {
                    ${buildInitAndApplyScript(speed, lockSpeed, preservePitch, blockAppPrompts)}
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
