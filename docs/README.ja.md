<div align="center">

<p align="center">
  <img src="../assets/banner.svg" alt="AutoScreenTranslate" width="860" />
</p>

[한국어](../README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | **日本語** | [ไทย](README.th.md)

# AutoScreenTranslate

**選んだアプリでスクロールを止めると、中国語・日本語・英語を端末内で認識・翻訳し、原文の上に韓国語の翻訳を表示します。** もう一度スクロールすると翻訳は消えます。

Android 11+ · v0.3.0

[![APK をダウンロード](https://img.shields.io/badge/APK_%E3%83%80%E3%82%A6%E3%83%B3%E3%83%AD%E3%83%BC%E3%83%89-0.3.0-1766CA?style=for-the-badge&logo=android&logoColor=white)](https://github.com/WaraGe/AutoScreenTranslate/releases/download/v0.3.0/AutoScreenTranslate-0.3.0.apk)　[![最新リリース](https://img.shields.io/github/v/release/WaraGe/AutoScreenTranslate?style=for-the-badge&label=Latest&color=087B76)](https://github.com/WaraGe/AutoScreenTranslate/releases/latest)

</div>

## 主な機能

- **スクロール停止で自動翻訳** — 約 0.6 秒止まると自動で翻訳し、再びスクロールするとすぐ隠れます。
- **オンデバイス OCR・翻訳** — 中国語・日本語・英語を ML Kit で認識し韓国語に翻訳します。モデルを一度ダウンロードするとオフラインでも動作します。
- **原文位置のラベル** — 翻訳を原文の位置に重ねて表示し、タッチを通します。
- **対象アプリの選択** — 既定はタオバオ・Tmall。Pinduoduo・1688 や追加アプリ(リーダー・ゲームなど)、すべてのアプリでの動作を設定できます。
- **フローティングボタン** — 短押しで自動翻訳のオン/オフ、長押しで現在の画面を一度だけ翻訳します。
- **ショッピング補助(中国語)** — 人民元の価格換算(既定 1 元 = 190 ウォン)、斤→kg の単位換算、オプションと価格の A/B 比較、個人用語集。
- **その他** — 翻訳履歴・お気に入り、読み上げ、ラベルのサイズ・透明度・除外範囲、テーマ(自動/ライト/ダーク)、ランチャーアイコン 6 種、アプリ内更新通知。

## 対応環境

| 項目 | 内容 |
| --- | --- |
| 端末 | Android 11 以上(アクセシビリティ画面キャプチャ API を使用) |
| 原文の言語 | 中国語・日本語・英語 → 韓国語 |
| ネットワーク | 翻訳モデルの初回ダウンロードと更新確認のみ(以降はオフライン可) |

<a id="설치"></a>

## インストールと使い方

1. [Releases](https://github.com/WaraGe/AutoScreenTranslate/releases/latest) から最新 APK をダウンロードしてインストールします。
2. アプリを開き、案内に従って 2 つの権限を許可します：**アクセシビリティサービス**(スクロール検出・画面キャプチャ)と**他のアプリの上に重ねて表示**(翻訳ラベル・フローティングボタン)。
3. **画面翻訳**タブで原文の言語(中国語・日本語・英語)を選び、**翻訳モデルをダウンロード**を押します。言語ごとに初回 1 回、Wi-Fi 接続を推奨します。
4. タオバオなどの対象アプリを開き、スクロールして止まると翻訳が表示されます。他のアプリにも使う場合は設定の**追加アプリ選択**で追加します。
5. 画面の変化が検出されない場合は、フローティングボタンを長押しして一度翻訳します。

## 更新履歴

[GitHub Releases](https://github.com/WaraGe/AutoScreenTranslate/releases) — バージョンごとの変更と過去の APK

<details>
<summary><b>権限について</b></summary>

| 権限 | 用途 |
| --- | --- |
| アクセシビリティサービス | スクロール検出、停止時の画面 1 回キャプチャ、パスワード欄の確認 |
| 他のアプリの上に重ねて表示 | 翻訳ラベルとフローティングボタンの表示 |
| インターネット | 翻訳モデルの初回ダウンロード、更新確認 (HTTPS) |

</details>

<details>
<summary><b>注意事項・プライバシー</b></summary>

- キャプチャした画面はメモリ内だけで処理し、OCR 直後に破棄します。翻訳も端末内で行い、画面の内容はサーバーに送信されません。
- パスワード入力欄が見える画面はキャプチャしません。画面がロックされると翻訳ラベルと比較ウィンドウを閉じます。
- 既定の対象はタオバオ・Tmall のみで、アプリ自身の画面は除外されます。翻訳キャッシュはメモリ専用で、アプリを終了すると消えます。
- 縦書き(漫画の縦書き台詞)専用の認識には対応しません。価格換算とショッピング用語集は中国語モードでのみ適用されます。
- ショッピング比較は自動の価格判定ではないため、割引条件と数量はご自身で確認してください。
- 翻訳結果・履歴・設定は端末内にのみ保存されます。アプリデータのバックアップと平文(HTTP)通信は使いません。

</details>

<details>
<summary><b>トラブルシューティング</b></summary>

- **翻訳が表示されない** — フローティングボタンを長押しして現在の画面を一度翻訳してみてください。**画面翻訳**タブで原文の言語とモデルの状態を確認します。
- **小さい文字がつぶれる** — **小さい文字の精密認識**をオンにすると認識幅が最大 2,048px に増えます。処理時間とメモリ使用量も増えることがあります。
- **メニューが 1 行にまとまる** — **1 行ずつ個別に翻訳**をオンにします。
- **アクセシビリティサービスがよく切れる** — OPPO などバックグラウンド制限が強い端末では、バッテリー設定でこのアプリを「制限なし」にしてください。

</details>

<details>
<summary><b>開発 · 自分でビルド</b></summary>

Gradle を使わず Android SDK ツールのみでビルドします(JDK 17 + SDK 35)。

```bash
export ANDROID_HOME=/path/to/android-sdk
AST_TEST_ONLY=1 bash build.sh
# -> AutoScreenTranslate-0.3.0-test.apk (+ .sha256)
```

`tools/fetch_deps.py` が ML Kit ライブラリを Google Maven から取得し、`tools/merge_manifest.py` がマニフェストを統合します。正式 APK は[固定キー配布手順](signing.md)に従って署名します。

- パッケージ: `io.github.warage.autoscreentranslate` · バージョン 0.3.0 (versionCode 65)
- APK: [AutoScreenTranslate-0.3.0.apk](https://github.com/WaraGe/AutoScreenTranslate/releases/download/v0.3.0/AutoScreenTranslate-0.3.0.apk) · [SHA-256](https://github.com/WaraGe/AutoScreenTranslate/releases/download/v0.3.0/AutoScreenTranslate-0.3.0.apk.sha256)
- ライセンス: [GPL-3.0-only](../LICENSE) · 履歴: [GitHub Releases](https://github.com/WaraGe/AutoScreenTranslate/releases)

</details>
