# 哔哩极速播（BiliSpeed）

轻量级 Android B 站高倍速播放客户端（基于 WebView + Jetpack Compose），用于突破官方 B 站客户端 2.0x 倍速上限。

## 主要功能

- **高倍速控制与防重置**：预设 `1.0x ~ 5.0x` 一键切换 + `0.5x ~ 8.0x` 微调滑块 + 长按临时加速（默认 `4.0x`）；自动监听分 P / 画质 / Shadow DOM 变化，防止倍速被网页重置，支持保持人声原调。
- **全屏横屏控制浮窗**：HTML5 全屏自动横屏沉浸模式，右上角常驻可折叠半透明倍速控制胶囊，无需退出全屏即可切倍速或快进/快退 10 秒。
- **联动官方 B 站**：支持系统分享（官方 B 站「分享 → 更多 → 哔哩极速播」）、剪贴板自动识别 `b23.tv` / `BV号` / `av号` / 番剧 `ep/ss` 链接。
- **纯净看片优化**：自动拦截 `bilibili://` / `intent://` 跳转协议、隐藏「打开 App」弹窗横幅，支持一键切换「移动版 / 桌面版」与持久化 Cookie 登录。
- **应用内自动更新**：支持配置 GitHub Releases 仓库（如 `owner/repo`）或自定义 `version.json` 直链，可选 GitHub 加速代理，内置下载进度条、APK 完整性校验与一键覆盖安装。

## 目录结构

```text
E:\哔哩极速播
├── app/
│   ├── build.gradle.kts              # 应用配置、版本号与 Release 签名配置
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml   # 权限、分享 Intent、FileProvider
│       │   ├── java/com/bilispeed/app/
│       │   │   ├── MainActivity.kt              # WebView 生命周期、全屏、分享、更新调度
│       │   │   ├── data/SpeedPrefs.kt           # SharedPreferences 持久化
│       │   │   ├── ui/BiliSpeedScreen.kt        # Compose 界面、倍速栏、设置与更新弹窗
│       │   │   ├── ui/theme/Theme.kt            # 深色主题配色
│       │   │   ├── update/UpdateParser.kt       # 版本比对、GitHub / JSON 解析
│       │   │   ├── update/AppUpdater.kt         # APK 下载、ZIP 校验、FileProvider 安装
│       │   │   ├── util/BiliUrlParser.kt        # B 站链接 / BV号提取与模式转换
│       │   │   └── web/
│       │   │       ├── BiliWebBridge.kt         # JS -> Android 播放状态桥接
│       │   │       └── SpeedScriptInjector.kt   # 倍速注入与弹窗隐藏 JS
│       │   └── res/                             # 图标、主题、FileProvider 路径配置
│       └── test/java/com/bilispeed/app/         # 单元测试
├── keystore/bilispeed-release.jks    # 正式版固定签名证书（勿公开提交，请自行备份）
├── keystore.properties               # 签名配置（已在 .gitignore 排除）
├── build-release.ps1                 # 一键测试 + 打包正式版 APK + 生成 version.json
├── releases/                         # 产出的正式版 APK 与 version.json
└── AGENTS.md                         # 给 AI 编程助手的接手指南
```

## 本地构建与发布

### 一键打包正式版（推荐）
在项目根目录运行：

```powershell
powershell -ExecutionPolicy Bypass -File .\build-release.ps1 -Changelog "本次更新说明"
```

输出位置：
- 正式版安装包：`releases/BiliSpeed-v<versionName>-release.apk`
- 更新清单文件：`releases/version.json`

### 发版流程
1. 修改 `app/build.gradle.kts` 中的 `versionCode`（每次递增）和 `versionName`（如 `"1.2.0"`）。
2. 运行 `.\build-release.ps1`。
3. 将生成的 APK 上传至 GitHub Releases（Tag 填 `v1.2.0`），或连同 `version.json` 上传至自定义服务器。
4. 在 App「设置 → 更新源」填写 `你的用户名/仓库名` 或 `version.json` 直链即可实现应用内一键更新。
