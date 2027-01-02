<div align="center">

<p align="center">
  <img src="../assets/banner.svg" alt="AutoScreenTranslate" width="860" />
</p>

[한국어](../README.md) | [English](README.en.md) | **简体中文** | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

# AutoScreenTranslate

**在所选 App 中停止滚动时，在设备上识别中文、日文或英文，并在原文上方显示韩语翻译。** 再次滚动时翻译立即消失。

Android 11+ · v0.3.0

[![下载 APK](https://img.shields.io/badge/%E4%B8%8B%E8%BD%BD_APK-0.3.0-1766CA?style=for-the-badge&logo=android&logoColor=white)](https://github.com/WaraGe/AutoScreenTranslate/releases/download/v0.3.0/AutoScreenTranslate-0.3.0.apk)　[![最新版本](https://img.shields.io/github/v/release/WaraGe/AutoScreenTranslate?style=for-the-badge&label=Latest&color=087B76)](https://github.com/WaraGe/AutoScreenTranslate/releases/latest)

</div>

## 主要功能

- **停止滚动自动翻译** — 停止约 0.6 秒后自动翻译，再次滚动时立即隐藏。
- **设备端 OCR 与翻译** — 使用 ML Kit 识别中文、日文或英文并翻译为韩语。下载模型后可离线使用。
- **原位翻译标签** — 翻译叠加显示在原文位置，不阻挡触摸。
- **选择目标 App** — 默认淘宝、天猫；可添加拼多多、1688 或其他 App(阅读器、游戏等)，也可对全部 App 生效。
- **悬浮按钮** — 点按开关自动翻译，长按对当前画面翻译一次。
- **购物助手(中文)** — 人民币价格换算(默认 1 元 = 190 韩元)、斤→kg 单位换算、选项与价格 A/B 比较、个人术语表。
- **其他** — 翻译记录与收藏、语音朗读、标签大小/透明度/排除区域、主题(自动/浅色/深色)、6 种启动图标、应用内更新提示。

## 支持环境

| 项目 | 说明 |
| --- | --- |
| 设备 | Android 11 及以上(使用无障碍屏幕截图 API) |
| 原文语言 | 中文、日文、英文 → 韩语 |
| 网络 | 仅用于首次下载翻译模型和检查更新(之后可离线) |

<a id="설치"></a>

## 安装与使用

1. 从 [Releases](https://github.com/WaraGe/AutoScreenTranslate/releases/latest) 下载最新 APK 并安装。
2. 打开 App，按提示允许两项权限：**无障碍服务**(检测滚动、截取屏幕)与**显示在其他应用上层**(翻译标签、悬浮按钮)。
3. 在**画面翻译**标签中选择原文语言(中文、日文或英文)，点按**下载翻译模型**。每种语言首次一次，建议使用 Wi-Fi。
4. 打开淘宝等目标 App，滚动后停下即显示翻译。要用于其他 App，请在设置中的**选择其他 App**里添加。
5. 若未检测到画面变化，长按悬浮按钮翻译一次。

## 更新记录

[GitHub Releases](https://github.com/WaraGe/AutoScreenTranslate/releases) — 各版本变更与旧版 APK

<details>
<summary><b>权限说明</b></summary>

| 权限 | 用途 |
| --- | --- |
| 无障碍服务 | 检测滚动、停止时截取一次屏幕、检查密码输入框 |
| 显示在其他应用上层 | 显示翻译标签与悬浮按钮 |
| 互联网 | 首次下载翻译模型、检查更新 (HTTPS) |

</details>

<details>
<summary><b>注意事项 · 隐私</b></summary>

- 截图仅在内存中处理，OCR 后立即丢弃，翻译也在设备上完成。画面内容不会发送到服务器。
- 显示密码输入框的画面不会截图；屏幕锁定时关闭翻译标签与比较窗口。
- 默认仅对淘宝、天猫生效，App 自身画面被排除。翻译缓存仅存于内存，退出 App 即清除。
- 不支持竖排文字(漫画竖排台词)专用识别。价格换算和购物术语表仅在中文模式下生效。
- 购物比较不是自动的价格判断，请自行确认优惠条件与数量。
- 翻译结果、记录与设置仅保存在设备内。不使用应用数据备份与明文(HTTP)通信。

</details>

<details>
<summary><b>故障排查</b></summary>

- **没有显示翻译** — 长按悬浮按钮对当前画面翻译一次。在**画面翻译**标签确认原文语言与模型状态。
- **小字模糊不清** — 开启**小字精细识别**可将识别宽度提高到最大 2,048px，处理时间和内存占用也可能增加。
- **菜单被合并成一行** — 开启**逐行分别翻译**。
- **无障碍服务总是被关闭** — OPPO 等后台限制较强的设备，请在电池设置中把此 App 设为‘不限制’。

</details>

<details>
<summary><b>开发 · 自行编译</b></summary>

无需 Gradle，仅使用 Android SDK 工具编译(JDK 17 + SDK 35)。

```bash
export ANDROID_HOME=/path/to/android-sdk
AST_TEST_ONLY=1 bash build.sh
# -> AutoScreenTranslate-0.3.0-test.apk (+ .sha256)
```

`tools/fetch_deps.py` 从 Google Maven 下载 ML Kit 库，`tools/merge_manifest.py` 合并清单。正式 APK 按[固定密钥发布流程](signing.md)签名。

- 包名：`io.github.warage.autoscreentranslate` · 版本 0.3.0 (versionCode 65)
- APK：[AutoScreenTranslate-0.3.0.apk](https://github.com/WaraGe/AutoScreenTranslate/releases/download/v0.3.0/AutoScreenTranslate-0.3.0.apk) · [SHA-256](https://github.com/WaraGe/AutoScreenTranslate/releases/download/v0.3.0/AutoScreenTranslate-0.3.0.apk.sha256)
- 许可：[GPL-3.0-only](../LICENSE) · 历史版本：[GitHub Releases](https://github.com/WaraGe/AutoScreenTranslate/releases)

</details>
