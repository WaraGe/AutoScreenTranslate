<div align="center">

<p align="center">
  <img src="assets/banner.svg" alt="AutoScreenTranslate" width="860" />
</p>

**한국어** | [English](docs/README.en.md) | [简体中文](docs/README.zh-CN.md) | [繁體中文](docs/README.zh-TW.md) | [日本語](docs/README.ja.md) | [ไทย](docs/README.th.md)

# AutoScreenTranslate

**선택한 앱에서 스크롤을 멈추면 중국어·일본어·영어를 기기 안에서 인식·번역해 원문 위에 한국어 번역을 표시합니다.** 다시 스크롤하면 번역이 사라집니다.

Android 11+ · v0.3.0

[![APK 다운로드](https://img.shields.io/badge/APK_%EB%8B%A4%EC%9A%B4%EB%A1%9C%EB%93%9C-0.3.0-1766CA?style=for-the-badge&logo=android&logoColor=white)](https://github.com/WaraGe/AutoScreenTranslate/releases/download/v0.3.0/AutoScreenTranslate-0.3.0.apk)　[![최신 릴리스](https://img.shields.io/github/v/release/WaraGe/AutoScreenTranslate?style=for-the-badge&label=Latest&color=087B76)](https://github.com/WaraGe/AutoScreenTranslate/releases/latest)

</div>

## 주요 기능

- **스크롤 멈춤 자동 번역** — 약 0.6초 멈추면 자동으로 번역하고, 다시 스크롤하면 즉시 숨깁니다.
- **온디바이스 OCR·번역** — 중국어·일본어·영어를 ML Kit로 인식해 한국어로 번역합니다. 모델을 한 번 받으면 오프라인에서도 동작합니다.
- **원위치 번역 라벨** — 번역을 원문 위치 위에 겹쳐 표시하며 터치를 가리지 않습니다.
- **대상 앱 선택** — 기본은 타오바오·티몰이며, 핀둬둬·1688이나 추가 앱(리더·게임 등), 모든 앱에서 동작하도록 설정할 수 있습니다.
- **플로팅 버튼** — 짧게 누르면 자동 번역 켜기/끄기, 길게 누르면 현재 화면을 한 번 번역합니다.
- **쇼핑 도우미(중국어)** — 위안화 가격 환산(기본 1위안=190원), 斤→kg 단위 환산, 옵션·가격 A/B 비교, 개인 용어집.
- **편의 기능** — 번역 기록·즐겨찾기, 음성 읽기, 라벨 크기·투명도·제외 영역 조절, 테마(자동/라이트/다크), 런처 아이콘 6종, 인앱 업데이트 알림.

## 지원 환경

| 항목 | 내용 |
| --- | --- |
| 기기 | Android 11 이상 (접근성 화면 캡처 API 사용) |
| 원문 언어 | 중국어, 일본어, 영어 → 한국어 |
| 네트워크 | 번역 모델 최초 다운로드와 업데이트 확인에만 사용 (이후 오프라인 가능) |

<a id="설치"></a>

## 설치 및 사용법

1. [Releases](https://github.com/WaraGe/AutoScreenTranslate/releases/latest)에서 최신 APK를 받아 설치합니다.
2. 앱을 열고 안내에 따라 권한 두 가지를 허용합니다. **접근성 서비스**(스크롤 감지·화면 캡처)와 **다른 앱 위에 표시**(번역 라벨·플로팅 버튼)입니다.
3. **화면 번역** 탭에서 원문 언어(중국어·일본어·영어 중 하나)를 고르고 **번역 모델 다운로드**를 누릅니다. 언어별 최초 1회이며 Wi-Fi 연결을 권장합니다.
4. 타오바오 등 대상 앱을 열고 스크롤하다가 멈추면 번역이 표시됩니다. 다른 앱도 쓰려면 설정의 **추가 앱 선택**에서 고르세요.
5. 화면 변화가 감지되지 않으면 플로팅 버튼을 길게 눌러 한 번 번역합니다.

## 변경 이력

[GitHub Releases](https://github.com/WaraGe/AutoScreenTranslate/releases) — 버전별 변경 사항과 이전 APK

<details>
<summary><b>권한 안내</b></summary>

| 권한 | 용도 |
| --- | --- |
| 접근성 서비스 | 스크롤 감지, 멈췄을 때 화면 1회 캡처, 비밀번호 입력란 확인 |
| 다른 앱 위에 표시 | 번역 라벨과 플로팅 버튼 표시 |
| 인터넷 | 번역 모델 최초 다운로드, 업데이트 확인 (HTTPS) |

</details>

<details>
<summary><b>주의사항 · 개인정보</b></summary>

- 캡처한 화면은 메모리에서만 처리하고 OCR 직후 폐기하며, 번역도 기기 안에서 처리합니다. 화면 내용이 서버로 전송되지 않습니다.
- 비밀번호 입력란이 보이는 화면은 캡처하지 않으며, 화면이 잠기면 번역 표시와 비교 창을 닫습니다.
- 기본 동작 대상은 타오바오·티몰뿐이며 앱 자체 화면은 제외됩니다. 번역 캐시는 메모리 전용이라 앱을 종료하면 사라집니다.
- 세로쓰기(만화 세로 대사) 전용 인식은 지원하지 않습니다. 가격 환산과 쇼핑 용어집은 중국어 모드에서만 적용됩니다.
- 쇼핑 비교는 자동 가격 판정이 아니므로 할인 조건과 수량을 직접 확인하세요.
- 번역 결과·기록·설정은 기기 안에만 저장됩니다. 앱 데이터 백업과 평문(HTTP) 통신은 사용하지 않습니다.

</details>

<details>
<summary><b>문제 해결</b></summary>

- **번역이 안 뜰 때** — 플로팅 버튼을 길게 눌러 현재 화면을 한 번 번역해 보세요. 원문 언어와 번역 모델이 준비됐는지 **화면 번역** 탭에서 확인하세요.
- **작은 글씨가 뭉개질 때** — **작은 글씨 정밀 인식**을 켜면 인식 너비가 최대 2,048px로 늘어납니다. 처리 시간과 메모리 사용량도 늘 수 있습니다.
- **메뉴가 한 줄로 합쳐질 때** — **한 줄씩 따로 번역**을 켜세요.
- **접근성 서비스가 자꾸 꺼질 때** — OPPO 등 백그라운드 제한이 강한 기기는 배터리 설정에서 이 앱을 ‘제한 없음’으로 바꾸세요.

</details>

<details>
<summary><b>개발 · 직접 빌드</b></summary>

Gradle 없이 Android SDK 도구만으로 빌드합니다 (JDK 17 + SDK 35).

```bash
export ANDROID_HOME=/path/to/android-sdk
AST_TEST_ONLY=1 bash build.sh
# -> AutoScreenTranslate-0.3.0-test.apk (+ .sha256)
```

`tools/fetch_deps.py`가 ML Kit 라이브러리를 Google Maven에서 받아오고, `tools/merge_manifest.py`가 매니페스트를 병합합니다. 정식 APK는 [고정 키 배포 절차](docs/signing.md)에 따라 서명합니다.

- 패키지: `io.github.warage.autoscreentranslate` · 버전 0.3.0 (versionCode 65)
- APK: [AutoScreenTranslate-0.3.0.apk](https://github.com/WaraGe/AutoScreenTranslate/releases/download/v0.3.0/AutoScreenTranslate-0.3.0.apk) · [SHA-256](https://github.com/WaraGe/AutoScreenTranslate/releases/download/v0.3.0/AutoScreenTranslate-0.3.0.apk.sha256)
- 라이선스: [GPL-3.0-only](LICENSE) · 버전별 변경 내역은 [고정 릴리스](https://github.com/WaraGe/AutoScreenTranslate/releases) 참고

</details>
