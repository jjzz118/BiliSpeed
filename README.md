# 哔哩极速播（BiliSpeed）

[![Release](https://img.shields.io/github/v/release/jjzz118/BiliSpeed?color=FB7299&label=Release)](https://github.com/jjzz118/BiliSpeed/releases/latest)
[![Build](https://img.shields.io/github/actions/workflow/status/jjzz118/BiliSpeed/release.yml?label=CI)](https://github.com/jjzz118/BiliSpeed/actions)
[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![License](https://img.shields.io/github/license/jjzz118/BiliSpeed?color=00AEEC)](LICENSE)

一款轻量级 Android 端 B 站高倍速播放工具，突破官方客户端 2.0x 倍速上限，支持 `0.5x ~ 8.0x` 自由调速与无感联动官方 B 站。

## 核心特性

- **自由高倍速 & 防重置**：内置 `1.0x / 1.5x / 2.0x / 2.5x / 3.0x / 3.5x / 4.0x / 5.0x` 快捷档位与 `0.5x ~ 8.0x` 精细滑块；支持长按临时加速、保持人声原调，切换分 P 或画质时不掉速。
- **全屏横屏悬浮倍速条**：视频全屏自动切换横屏沉浸模式，右上角常驻可折叠半透明倍速控制胶囊，无需退出全屏即可调速或快进/快退 10 秒。
- **无缝衔接官方 B 站**：支持从官方 B 站「分享 → 更多 → 哔哩极速播」一键直达，自动识别剪贴板中的 `b23.tv`、`BV号`、`av号` 及番剧链接。
- **清爽看片体验**：自动拦截外链跳转官方 App 协议并隐藏「打开 App」诱导横幅；支持一键切换移动版 / 桌面版网页（方便开启 1080P 与完整分 P 列表）。
- **应用内自动更新**：内置国内多线路自动故障转移加速通道，检测到新版本后可在应用内直接下载并一键覆盖升级。

## 下载安装

前往 **[Releases](https://github.com/jjzz118/BiliSpeed/releases/latest)** 下载最新 `.apk` 安装包安装（支持 Android 7.0 及以上系统）。

### 使用提示
1. 如需观看 1080P 高画质，在应用内网页登录一次 B 站账号即可自动保持登录态。
2. 部分系统自带的 WebView 内核在超过 `4.0x` 时可能自动静音，`2.0x ~ 4.0x` 为最佳有声播放区间。

## 从源码构建

### 环境要求
- JDK 17+（推荐 JDK 21）
- Android SDK（`compileSdk 37`）
- Gradle 9.9.1

### 本地编译
1. 如需打正式签名包，参考 `keystore.properties.example` 在根目录创建 `keystore.properties`（已被 `.gitignore` 忽略），或通过环境变量 `SIGNING_KEYSTORE_PATH` / `SIGNING_STORE_PASSWORD` / `SIGNING_KEY_ALIAS` / `SIGNING_KEY_PASSWORD` 注入。
2. 在 Windows 下运行 `.\build-release.ps1`，或直接执行：
   ```bash
   gradle testDebugUnitTest assembleRelease
   ```

## 免责声明

本项目仅供个人学习与交流使用，基于系统 WebView 加载公开网页并提供标准 HTML5 播放倍速控制，不破解、不绕过任何付费或版权限制。所有视频内容及版权均归原作者与哔哩哔哩（Bilibili）所有。
