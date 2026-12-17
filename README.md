# 哔哩极速播（BiliSpeed）

[![Release](https://img.shields.io/github/v/release/jjzz118/BiliSpeed?color=FB7299&label=Release)](https://github.com/jjzz118/BiliSpeed/releases/latest)
[![Build](https://img.shields.io/github/actions/workflow/status/jjzz118/BiliSpeed/release.yml?label=CI)](https://github.com/jjzz118/BiliSpeed/actions)
[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![License](https://img.shields.io/github/license/jjzz118/BiliSpeed?color=00AEEC)](LICENSE)

一款轻量级 Android 端 B 站高倍速播放工具，突破官方客户端 2.0x 倍速上限，支持跟随系统/浅色/深色主题、`0.5x ~ 8.0x` 自由调速、沉浸式长按画面极速播放与无感联动官方 B 站。

## 核心特性

- **自由高倍速 & 防重置锁定**：底部单行快捷倍速栏一键切换，支持 `0.5x ~ 8.0x` 精细滑块与 `±0.1x` 微调；支持保持人声原调，切换分 P、画质或自动连播时不掉速。
- **沉浸式长按画面加速**：无论竖屏还是横屏全屏，在视频画面任意区域长按约 0.3 秒即可临时切换至自定义目标倍速（`1.5x ~ 8.0x` 自由设定），极简微透明顶部提示不挡视野，自动屏蔽系统菜单、文本选中与网页悬停控制条，松手即恢复原速且不误暂停。
- **自研原生全屏播放器（零原网页干扰）**：进入横屏全屏后彻底隐藏 B 站原 PC 端控件并适配横屏挖孔安全区，切换为专为手机打造的沉浸式原生全屏界面——支持**单击显隐控制栏（3.5 秒自动淡出且字幕自动上移避让）、双击播放/暂停、长按任意位置极速播放、左右滑精细拖动进度、进度条缓冲段与 B 站同款上次位置标记点（支持连续回翻不丢原点、拖动磁吸吸附与左下角一键跳转）、左半屏滑亮度、右半屏滑音量、防误触锁屏、多 P 选集（自动定位当前集数）与下一集、画面适应/铺满切换、清晰度切换、原生级弹幕设置（开关、不透明度、1/4 屏至满屏区域、字号与屏蔽滚动/顶部/底部/彩色弹幕），以及 CC / AI 字幕开关与个性化外观（高度位置、全透明无底背景、字号大小实时预览）**。
- **多主题适配 & 丝滑微动效**：支持**跟随系统 / 浅色 / 深色**三档外观主题，配备弹簧按压反馈、倍速数字滚动与流畅转场动效。
- **默认桌面版 & 一键登录解锁 1080P**：默认启用桌面版网页，顶部与设置页内置 B 站账号快捷登录入口与实时登录态检测，登录一次持久化保存 Cookie，轻松开启 1080P 高画质与完整分 P 列表。
- **无缝联动官方 B 站**：支持从官方 B 站「分享 → 更多 → 哔哩极速播」一键直达，自动识别剪贴板中的 `b23.tv`、`BV号`、`av号` 及番剧链接，并拦截跳转官方 App 弹窗。
- **应用内免代理自动更新**：内置国内多线路自动故障转移加速通道，检测到新版本后可在应用内直接下载、校验完整性并一键无损覆盖升级。

## 下载安装

前往 **[Releases](https://github.com/jjzz118/BiliSpeed/releases/latest)** 下载最新 `.apk` 安装包安装（支持 Android 7.0 及以上系统）。

### 使用提示
1. 首次使用建议点击顶部右上角账号图标登录一次 B 站账号，即可持久化解锁 1080P 高画质。
2. 点击底部倍速值胶囊可打开控制抽屉，自由调节常规倍速与**长按视频画面目标倍速**。
3. 部分系统自带的 WebView 内核在超过 `4.0x` 时可能自动静音，`2.0x ~ 4.0x` 为最佳有声播放区间。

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
