<div align="center">

<p align="center">
  <img src="../assets/banner.svg" alt="AutoScreenTranslate" width="860" />
</p>

[한국어](../README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | **繁體中文** | [日本語](README.ja.md) | [ไทย](README.th.md)

# AutoScreenTranslate

**在選取的 App 中停止捲動時，於裝置上辨識中文、日文或英文，並在原文上方顯示韓語翻譯。** 再次捲動時翻譯立即消失。

Android 11+ · v0.3.0

[![下載 APK](https://img.shields.io/badge/%E4%B8%8B%E8%BC%89_APK-0.3.0-1766CA?style=for-the-badge&logo=android&logoColor=white)](https://github.com/WaraGe/AutoScreenTranslate/releases/download/v0.3.0/AutoScreenTranslate-0.3.0.apk)　[![最新版本](https://img.shields.io/github/v/release/WaraGe/AutoScreenTranslate?style=for-the-badge&label=Latest&color=087B76)](https://github.com/WaraGe/AutoScreenTranslate/releases/latest)

</div>

## 主要功能

- **停止捲動自動翻譯** — 停止約 0.6 秒後自動翻譯，再次捲動時立即隱藏。
- **裝置端 OCR 與翻譯** — 使用 ML Kit 辨識中文、日文或英文並翻譯為韓語。下載模型後可離線使用。
- **原位翻譯標籤** — 翻譯疊加顯示在原文位置，不阻擋觸控。
- **選擇目標 App** — 預設淘寶、天貓；可加入拼多多、1688 或其他 App(閱讀器、遊戲等)，也可對全部 App 生效。
- **懸浮按鈕** — 點按開關自動翻譯，長按對目前畫面翻譯一次。
- **購物助手(中文)** — 人民幣價格換算(預設 1 元 = 190 韓元)、斤→kg 單位換算、選項與價格 A/B 比較、個人術語表。
- **其他** — 翻譯紀錄與收藏、語音朗讀、標籤大小/透明度/排除區域、主題(自動/淺色/深色)、6 種啟動圖示、應用程式內更新提示。

## 支援環境

| 項目 | 說明 |
| --- | --- |
| 裝置 | Android 11 以上(使用無障礙螢幕擷取 API) |
| 原文語言 | 中文、日文、英文 → 韓語 |
| 網路 | 僅用於首次下載翻譯模型與檢查更新(之後可離線) |

<a id="설치"></a>

## 安裝與使用

1. 從 [Releases](https://github.com/WaraGe/AutoScreenTranslate/releases/latest) 下載最新 APK 並安裝。
2. 開啟 App，依指示允許兩項權限：**無障礙服務**(偵測捲動、擷取畫面)與**顯示在其他應用程式上層**(翻譯標籤、懸浮按鈕)。
3. 在**畫面翻譯**分頁選擇原文語言(中文、日文或英文)，點**下載翻譯模型**。每種語言首次一次，建議使用 Wi-Fi。
4. 開啟淘寶等目標 App，捲動後停下即顯示翻譯。要用於其他 App，請在設定中的**選擇其他 App**加入。
5. 若未偵測到畫面變化，長按懸浮按鈕翻譯一次。

## 更新紀錄

[GitHub Releases](https://github.com/WaraGe/AutoScreenTranslate/releases) — 各版本變更與舊版 APK

<details>
<summary><b>權限說明</b></summary>

| 權限 | 用途 |
| --- | --- |
| 無障礙服務 | 偵測捲動、停止時擷取一次畫面、檢查密碼輸入框 |
| 顯示在其他應用程式上層 | 顯示翻譯標籤與懸浮按鈕 |
| 網際網路 | 首次下載翻譯模型、檢查更新 (HTTPS) |

</details>

<details>
<summary><b>注意事項 · 隱私</b></summary>

- 擷取的畫面僅在記憶體中處理，OCR 後立即丟棄，翻譯也在裝置上完成。畫面內容不會傳送到伺服器。
- 顯示密碼輸入框的畫面不會擷取；螢幕鎖定時關閉翻譯標籤與比較視窗。
- 預設僅對淘寶、天貓生效，App 自身畫面被排除。翻譯快取僅存於記憶體，退出 App 即清除。
- 不支援直排文字(漫畫直排台詞)專用辨識。價格換算與購物術語表僅在中文模式生效。
- 購物比較不是自動的價格判斷，請自行確認優惠條件與數量。
- 翻譯結果、紀錄與設定僅保存在裝置內。不使用應用程式資料備份與明文(HTTP)通訊。

</details>

<details>
<summary><b>疑難排解</b></summary>

- **沒有顯示翻譯** — 長按懸浮按鈕對目前畫面翻譯一次。在**畫面翻譯**分頁確認原文語言與模型狀態。
- **小字模糊不清** — 開啟**小字精細辨識**可將辨識寬度提高到最大 2,048px，處理時間與記憶體用量也可能增加。
- **選單被合併成一行** — 開啟**逐行分別翻譯**。
- **無障礙服務總是被關閉** — OPPO 等背景限制較強的裝置，請在電池設定中將此 App 設為「不限制」。

</details>

<details>
<summary><b>開發 · 自行編譯</b></summary>

不需 Gradle，僅使用 Android SDK 工具編譯(JDK 17 + SDK 35)。

```bash
export ANDROID_HOME=/path/to/android-sdk
AST_TEST_ONLY=1 bash build.sh
# -> AutoScreenTranslate-0.3.0-test.apk (+ .sha256)
```

`tools/fetch_deps.py` 從 Google Maven 下載 ML Kit 程式庫，`tools/merge_manifest.py` 合併清單。正式 APK 依[固定金鑰發布流程](signing.md)簽署。

- 套件：`io.github.warage.autoscreentranslate` · 版本 0.3.0 (versionCode 65)
- APK：[AutoScreenTranslate-0.3.0.apk](https://github.com/WaraGe/AutoScreenTranslate/releases/download/v0.3.0/AutoScreenTranslate-0.3.0.apk) · [SHA-256](https://github.com/WaraGe/AutoScreenTranslate/releases/download/v0.3.0/AutoScreenTranslate-0.3.0.apk.sha256)
- 授權：[GPL-3.0-only](../LICENSE) · 歷史版本：[GitHub Releases](https://github.com/WaraGe/AutoScreenTranslate/releases)

</details>
