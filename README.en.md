<div align="center">

<p align="center">
  <img src="assets/banner.svg" alt="AutoScreenTranslate" width="860" />
</p>

# AutoScreenTranslate

[한국어](README.md) · **English**

[![Build](https://github.com/WaraGe/AutoScreenTranslate/actions/workflows/build.yml/badge.svg)](https://github.com/WaraGe/AutoScreenTranslate/actions/workflows/build.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-11%2B-green.svg)](#설치)
[![Release](https://img.shields.io/github/v/release/WaraGe/AutoScreenTranslate)](https://github.com/WaraGe/AutoScreenTranslate/releases)

Choose Chinese, Japanese or English on the translation tab. Pause scrolling in a selected app to see Korean labels over the original text. The labels disappear when you scroll again.

<p align="center">
  <img src="assets/icons/ic_launcher_main.svg" width="96" alt="메인 아이콘" />
  <img src="assets/icons/ic_launcher_alt1.svg" width="96" alt="대안 아이콘 1" />
  <img src="assets/icons/ic_launcher_alt2.svg" width="96" alt="대안 아이콘 2" />
  <img src="assets/icons/ic_launcher_alt3.svg" width="96" alt="대안 아이콘 3" />
  <img src="assets/icons/ic_launcher_alt4.svg" width="96" alt="대안 아이콘 4" />
  <img src="assets/icons/ic_launcher_alt5.svg" width="96" alt="대안 아이콘 5" />
</p>

## Reading options in 0.3.0

Leave all-app access off and select individual readers or games in addition to the default shops. Enable detailed OCR for small print (up to 2048 px wide). Use separate lines for menus, or leave it off for wrapped dialogue. Shopping conversions and glossary entries apply only in Chinese mode. Vertical manga text is not specifically supported.

## Features

After a pause of about 0.6 seconds, ML Kit reads the selected language and translates it on the device. Once the model is downloaded, translation works offline.

Tap the floating button to pause or resume automatic translation. Long-press to translate the current screen once, even when paused. Settings let you enable other apps, follow the system theme or choose light or dark mode, switch between six icons and check for updates. Automatic checks run daily.

### Shopping tools

Enable price and unit conversion, a shopping glossary, translation history, favorites and text-to-speech as needed. Adjust label size and opacity, the delay after scrolling, excluded areas and the floating button position.

<a id="설치"></a>

## Installation

<div align="left">

1. Download the latest APK from [Releases](https://github.com/WaraGe/AutoScreenTranslate/releases) and install it on Android 11 or later.
2. Enable the accessibility service to detect scrolling and capture a single screen. Allow display over other apps for labels and the floating button.
3. Download the selected translation model on the translation tab. Wi-Fi is recommended.
4. Open Taobao, scroll and pause.

</div>

The new 0.1.0 uses a fixed release certificate. Save important data and uninstall the old debug build once before installing. Pinduoduo and 1688 are optional. Set screen margins for OCR, switch between original and translated text, and select prices and specs for A/B comparison.

## Permissions and privacy

Screen captures stay in memory and are discarded after OCR. Translation runs locally. The app skips screens with visible password fields and excludes its own window. Only Taobao and Tmall are enabled by default.

The translation cache clears when the app exits. Internet access is used for the model download and HTTPS release checks. Android backups and cleartext traffic are disabled.

## Battery use

The app skips unchanged screens, caches translations and limits the number of blocks processed at once. If your device repeatedly stops the accessibility service, check background battery restrictions.

## Build

Use JDK 17 and Android SDK 35. Gradle is not required.

<div align="left">

```bash
export ANDROID_HOME=/path/to/android-sdk
AST_TEST_ONLY=1 bash build.sh
# -> AutoScreenTranslate-0.1.0-test.apk (+ .sha256)
```

</div>

`tools/fetch_deps.py` retrieves ML Kit libraries from Google Maven. `tools/merge_manifest.py` merges their manifests. GitHub Actions checks pushes and pull requests. See [release signing](docs/signing.md) for the offline release process. Each release increments `versionCode`. After 0.1.9 the next version is 0.2.0.

## Roadmap

Chinese-to-Korean translation in Taobao and Tmall stays free. Planned improvements include price and option labels, more apps and additional languages. Locked Pro options are previews. Automatic retranslation, subtitles, history export and sync, AI translation and region selection are under consideration. Billing is undecided.

## License

[GPL-3.0-only](LICENSE). Third-party libraries, including ML Kit, retain their own licenses.

</div>
