<div align="center">

<p align="center">
  <img src="../assets/banner.svg" alt="AutoScreenTranslate" width="860" />
</p>

[한국어](../README.md) | **English** | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

# AutoScreenTranslate

**Pause scrolling in a selected app and AutoScreenTranslate reads Chinese, Japanese or English on the device and shows Korean translation over the original text.** Scroll again and the translation disappears.

Android 11+ · v0.3.0

[![Download APK](https://img.shields.io/badge/Download_APK-0.3.0-1766CA?style=for-the-badge&logo=android&logoColor=white)](https://github.com/WaraGe/AutoScreenTranslate/releases/download/v0.3.0/AutoScreenTranslate-0.3.0.apk)　[![Latest release](https://img.shields.io/github/v/release/WaraGe/AutoScreenTranslate?style=for-the-badge&label=Latest&color=087B76)](https://github.com/WaraGe/AutoScreenTranslate/releases/latest)

</div>

## Features

- **Translate when scrolling stops** — Translates after about 0.6 seconds of pause and hides immediately when you scroll again.
- **On-device OCR and translation** — Recognizes Chinese, Japanese or English with ML Kit and translates to Korean. Works offline once the model is downloaded.
- **In-place labels** — Translation is drawn over the original text and does not block touches.
- **Choose target apps** — Taobao and Tmall by default; add Pinduoduo, 1688 or any other app (readers, games) or allow all apps.
- **Floating button** — Tap to turn automatic translation on/off, long-press to translate the current screen once.
- **Shopping tools (Chinese)** — CNY price conversion (default 1 CNY = 190 KRW), 斤 to kg conversion, A/B comparison of prices and options, personal glossary.
- **Extras** — Translation history and favorites, read aloud, label size/opacity/excluded areas, theme (auto/light/dark), six launcher icons, in-app update notice.

## Requirements

| Item | Details |
| --- | --- |
| Device | Android 11 or later (uses the accessibility screen capture API) |
| Source language | Chinese, Japanese or English → Korean |
| Network | Used only for the first model download and update checks (offline afterwards) |

<a id="설치"></a>

## Install and use

1. Download the latest APK from [Releases](https://github.com/WaraGe/AutoScreenTranslate/releases/latest) and install it.
2. Open the app and allow two permissions: **Accessibility service** (detect scrolling and capture the screen) and **Display over other apps** (translation labels and floating button).
3. On the **Screen translation** tab, choose the source language (Chinese, Japanese or English) and tap **Download translation model**. Once per language; Wi-Fi is recommended.
4. Open Taobao or another target app, scroll and pause. To translate other apps, add them in **Select additional apps**.
5. If screen changes are not detected, long-press the floating button to translate once.

## Changelog

[GitHub Releases](https://github.com/WaraGe/AutoScreenTranslate/releases) — changes and previous APKs

<details>
<summary><b>Permissions</b></summary>

| Permission | Purpose |
| --- | --- |
| Accessibility service | Detect scrolling, capture the screen once on pause, check password fields |
| Display over other apps | Show translation labels and the floating button |
| Internet | First translation model download, update checks (HTTPS) |

</details>

<details>
<summary><b>Notes and privacy</b></summary>

- Captured screens are processed in memory only, discarded right after OCR, and translation runs on the device. Screen content is not sent to a server.
- Screens with a visible password field are never captured; the labels and comparison window close when the screen locks.
- Taobao and Tmall are the only default targets; the app's own screens are excluded. The translation cache is memory-only and clears when the app exits.
- Vertical text (vertical manga dialogue) is not specifically recognized. Price conversion and the shopping glossary apply in Chinese mode only.
- Shopping comparison is not an automatic price verdict; check discount conditions and quantities yourself.
- Translation results, history and settings stay on the device. App data backup and cleartext (HTTP) traffic are disabled.

</details>

<details>
<summary><b>Troubleshooting</b></summary>

- **Nothing is translated** — Long-press the floating button to translate the current screen once. Check the source language and that the model is ready on the **Screen translation** tab.
- **Small text looks blurred** — Turn on **Detailed OCR for small text** to raise the recognition width up to 2,048 px. Processing time and memory use may increase.
- **Menu items are merged into one line** — Turn on **Translate line by line**.
- **The accessibility service keeps turning off** — On devices with strict background limits (such as OPPO), set this app to ‘Unrestricted’ in battery settings.

</details>

<details>
<summary><b>Build from source</b></summary>

Built with Android SDK tools only, without Gradle (JDK 17 + SDK 35).

```bash
export ANDROID_HOME=/path/to/android-sdk
AST_TEST_ONLY=1 bash build.sh
# -> AutoScreenTranslate-0.3.0-test.apk (+ .sha256)
```

`tools/fetch_deps.py` downloads ML Kit libraries from Google Maven and `tools/merge_manifest.py` merges their manifests. Release APKs are signed following the [fixed-key release procedure](signing.md).

- Package: `io.github.warage.autoscreentranslate` · version 0.3.0 (versionCode 65)
- APK: [AutoScreenTranslate-0.3.0.apk](https://github.com/WaraGe/AutoScreenTranslate/releases/download/v0.3.0/AutoScreenTranslate-0.3.0.apk) · [SHA-256](https://github.com/WaraGe/AutoScreenTranslate/releases/download/v0.3.0/AutoScreenTranslate-0.3.0.apk.sha256)
- License: [GPL-3.0-only](../LICENSE) · Version history: [GitHub Releases](https://github.com/WaraGe/AutoScreenTranslate/releases)

</details>
