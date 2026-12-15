# AGENTS.md — AI 协作与开发指南

本文件用于帮助任何 AI 助手快速理解 **哔哩极速播（BiliSpeed）** 工程结构、本地构建环境与关键约束。

## 1. 技术栈与本地构建环境（Windows）

- **语言与框架**：Kotlin + Jetpack Compose（Material 3）+ Android `WebView`
- **Gradle / AGP**：Gradle `9.9.1` + AGP `9.5.1` + Kotlin Compose Plugin `2.4.21`
- **注意（AGP 9.x & 中文路径约束）**：
  - AGP 9 已内置 Kotlin 支持，**不要**在 `app/build.gradle.kts` 中再引入 `org.jetbrains.kotlin.android` 插件，否则会报错。
  - 由于项目位于中文目录 `E:\哔哩极速播`，`gradle.properties` 中必须保留 `android.overridePathCheck=true`。
- **本机 SDK 与 JDK 路径**：
  - `JAVA_HOME`: `E:\Android Studio\jbr`（OpenJDK 25）
  - `ANDROID_HOME`: `E:\Android Studio Date\Sdk`（Platform `android-37.0`, Build Tools `36.0.0`）
  - `GRADLE_USER_HOME`: `E:\Android Studio Date\Gradle`
  - Gradle 可执行文件：`E:\Android Studio Date\Gradle\wrapper\dists\gradle-9.9.1-bin\abslneqcpnpttav41b584krh9\gradle-9.9.1\bin\gradle.bat`
- **编译与测试命令**：
  - 运行单元测试 + 打正式版签名 APK：
    ```powershell
    powershell -ExecutionPolicy Bypass -File .\build-release.ps1 -Changelog "更新说明"
    ```
  - 仅跑单元测试：
    ```powershell
    $env:JAVA_HOME="E:\Android Studio\jbr"; $env:ANDROID_HOME="E:\Android Studio Date\Sdk"; $env:GRADLE_USER_HOME="E:\Android Studio Date\Gradle"
    & "E:\Android Studio Date\Gradle\wrapper\dists\gradle-9.9.1-bin\abslneqcpnpttav41b584krh9\gradle-9.9.1\bin\gradle.bat" testDebugUnitTest --no-daemon
    ```

## 2. 关键模块说明

- `MainActivity.kt`：
  - 持有单个 `WebView` 实例，Manifest 中配置了 `configChanges="orientation|screenSize|screenLayout|keyboardHidden|smallestScreenSize|uiMode"`，横竖屏与全屏切换不会重载视频。
  - 处理 `ACTION_SEND` / `ACTION_VIEW` 分享跳转、`onWindowFocusChanged` 剪贴板识别、全屏 `onShowCustomView/onHideCustomView` 以及应用内更新生命周期。
- `web/SpeedScriptInjector.kt`：
  - 递归查找 `document`、`shadowRoot` 与同源 `iframe` 中的 `<video>/<audio>`，监听媒体事件并带 500ms 守护轮询和 350ms 节流 `MutationObserver`（注意保持节流，避免弹幕高频 DOM 变更引起掉帧）。
  - 注入 CSS 屏蔽 B 站移动端「打开 App」诱导横幅。
- `util/BiliUrlParser.kt`：
  - 从 B 站分享文案提取 `b23.tv` / `bilibili.com` / `BV` / `av` / `ep` / `ss`，以及移动端/桌面端 URL 互转和外链协议拦截判定。
- `update/UpdateParser.kt` & `update/AppUpdater.kt`：
  - 内置默认更新仓库：`jjzz118/BiliSpeed`（见 `SpeedPrefs.DEFAULT_UPDATE_SOURCE`）。
  - 支持 GitHub Releases API 与自定义 `version.json`；下载 APK 到 `cacheDir/updates/`，校验 ZIP 魔数 `PK\x03\x04` 后通过 `FileProvider` 拉起系统安装器。

## 3. 安全与发版约定

- **发版方式（全自动 GitHub Actions）**：
  - `.github/workflows/release.yml` 会在推送到 `main`/`master` 时自动读取 `app/build.gradle.kts` 中的 `versionName`；若 GitHub 尚无对应 `v<versionName>` Release，则自动跑单测、使用 GitHub Secrets 中的签名证书编译正式版 APK，并以最新 commit message 作为更新日志自动发布 Release。
  - 若本次推送未修改 `versionName`，仅运行单元测试，不重复发版。
- **严禁提交签名文件**：`keystore/` 与 `keystore.properties` 已在 `.gitignore` 中排除，切勿提交到公开 Git 仓库。
- **覆盖升级要求**：正式版始终使用 `keystore/bilispeed-release.jks` 签名，且每次发版需递增 `app/build.gradle.kts` 中的 `versionCode`。
- **改动后必做**：修改代码后至少运行 `testDebugUnitTest` 和 `assembleRelease`（或 `.\build-release.ps1`）确认编译、Lint 与单元测试全部通过。
