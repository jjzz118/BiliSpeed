# AGENTS.md

Development and architecture notes for contributors and AI coding assistants working on **BiliSpeed**.

## Tech Stack & Build Constraints

- **Language & UI**: Kotlin + Jetpack Compose (Material 3) + Android `WebView`
- **Build System**: Gradle `9.9.1`, AGP `9.5.1`, Kotlin Compose Plugin `2.4.21`
- **AGP 9.x Note**: Kotlin support is built into AGP 9. Do **not** apply `org.jetbrains.kotlin.android` in `app/build.gradle.kts`.
- **Non-ASCII Path Support**: `android.overridePathCheck=true` is enabled in `gradle.properties` to support builds under non-ASCII directories on Windows.
- **Verification**: Always run `testDebugUnitTest` and `assembleRelease` (or `.\build-release.ps1` on Windows) before committing.

## Architecture Overview

- `MainActivity.kt`
  - Owns a single `WebView` instance across configuration changes (`configChanges` prevents video reload during fullscreen/rotation).
  - Handles `ACTION_SEND` / `ACTION_VIEW` intents, clipboard Bilibili link detection (`onWindowFocusChanged`), HTML5 fullscreen (`onShowCustomView` / `onHideCustomView`), and in-app update lifecycle.
- `ui/FullscreenPlayerOverlay.kt`
  - Custom native Jetpack Compose fullscreen player that completely replaces Bilibili's desktop web fullscreen controls (hidden via `html.bilispeed-custom-fs` / `:fullscreen` CSS while keeping `<video>` and danmaku visible).
  - Handles native single-tap, double-tap play/pause, long-press custom speed boost, horizontal seek scrubbing, left-side brightness, right-side volume, screen lock, danmaku toggle, and Bilibili quality switching.
- `web/SpeedScriptInjector.kt`
  - Recursively locates `<video>` / `<audio>` across `document`, open `shadowRoot`s, and same-origin `iframe`s.
  - Enforces target `playbackRate` and `preservesPitch` via media events, a 500ms guard interval, and a 350ms-throttled `MutationObserver` (keep throttling enabled to avoid jank during dense danmaku).
- `util/BiliUrlParser.kt`
  - Parses Bilibili share texts, `b23.tv` short links, `BV` / `av` / `ep` / `ss` identifiers, mobile/desktop URL conversion, and external app scheme filtering.
- `update/UpdateParser.kt` & `update/AppUpdater.kt`
  - Default update repository: `jjzz118/BiliSpeed` (`SpeedPrefs.DEFAULT_UPDATE_SOURCE`).
  - Supports multi-mirror automatic failover for China-direct connectivity (custom proxy -> built-in mirrors -> direct GitHub / Releases API), ZIP magic header (`PK\x03\x04`) verification, and `FileProvider` APK installation.

## Release & Security Rules

- **Automated CI Release**: `.github/workflows/release.yml` reads `versionName` and `versionCode` from `app/build.gradle.kts` on push to `main`/`master`. If `v<versionName>` does not yet exist in GitHub Releases, CI runs tests, builds the signed Release APK using repository Secrets, generates `version.json`, and publishes both assets automatically.
- **Mandatory Release Checklist (Every Version Update)**:
  1. Increment `versionCode` (+1) and bump `versionName` using SemVer (`x.y.z`) in `app/build.gradle.kts`.
  2. Run `testDebugUnitTest` and `assembleRelease` (or `.\build-release.ps1`) and verify zero build errors/warnings.
  3. Update `README.md` whenever user-facing features or usage flows change; update `AGENTS.md` and unit tests whenever architecture, permissions, or core parsing logic changes.
  4. Provide ready-to-copy GitHub Desktop **Summary** (`feat:`/`fix:`/`chore:`) and bulleted **Description** (`### 更新内容`) matching the release changes.
- **Never Commit Secrets**: `keystore/`, `*.jks`, `keystore.properties`, and `local.properties` are gitignored and must never be committed.
