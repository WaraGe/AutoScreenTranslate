<div align="center">

<img src="assets/banner.svg" alt="AutoScreenTranslate — 스크롤이 멈추면, 화면이 한국어로" width="860">

**한국어** | [English](docs/README.en.md) | [简体中文](docs/README.zh-CN.md) | [繁體中文](docs/README.zh-TW.md) | [日本語](docs/README.ja.md) | [ไทย](docs/README.th.md)

# AutoScreenTranslate

**선택한 앱에서 스크롤을 멈추면 한국어·영어·일본어·중국어를 기기 안에서 인식해 선택한 언어로 번역합니다.** 다시 스크롤하면 번역이 사라집니다.

Android 11+ · v0.3.2

[![APK 다운로드](https://img.shields.io/badge/APK_%EB%8B%A4%EC%9A%B4%EB%A1%9C%EB%93%9C-0.3.2-1766CA?style=for-the-badge&logo=android&logoColor=white)](https://github.com/WaraGe/AutoScreenTranslate/releases/download/v0.3.2/AutoScreenTranslate-0.3.2.apk)　[![최신 릴리스](https://img.shields.io/github/v/release/WaraGe/AutoScreenTranslate?style=for-the-badge&label=Latest&color=087B76)](https://github.com/WaraGe/AutoScreenTranslate/releases/latest)

[화면](#앱-화면) · [설치](#설치) · [주요 기능](#features) · [문제 해결](#help) · [변경 이력](https://github.com/WaraGe/AutoScreenTranslate/releases)

</div>

## 앱 화면

<div align="center">

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/ast-01-translate.png" width="200" alt="화면 번역 탭"><br><sub>화면 번역</sub></td>
    <td align="center"><img src="docs/screenshots/ast-02-shopping.png" width="200" alt="쇼핑 도구 탭"><br><sub>쇼핑 도구</sub></td>
    <td align="center"><img src="docs/screenshots/ast-03-history.png" width="200" alt="번역 기록 탭"><br><sub>번역 기록</sub></td>
    <td align="center"><img src="docs/screenshots/ast-04-settings.png" width="200" alt="앱 설정 탭"><br><sub>앱 설정</sub></td>
  </tr>
</table>

<img src="docs/screenshots/ast-tour.gif" width="220" alt="탭 이동 시연 GIF">

<sub>실제 Android 에뮬레이터에서 v0.3.0 APK를 실행해 캡처한 화면과 탭 이동 GIF입니다.</sub>

</div>

## 앱 아이콘

<div align="center">

<table align="center">
  <tr>
    <td align="center"><img src="assets/icons/ic_launcher_main.svg" width="72" alt="메인 아이콘"><br><sub>메인 (틸)</sub></td>
    <td align="center"><img src="assets/icons/ic_launcher_alt1.svg" width="72" alt="대안 아이콘 1"><br><sub>대안 1 (오렌지)</sub></td>
    <td align="center"><img src="assets/icons/ic_launcher_alt2.svg" width="72" alt="대안 아이콘 2"><br><sub>대안 2 (블루)</sub></td>
    <td align="center"><img src="assets/icons/ic_launcher_alt3.svg" width="72" alt="대안 아이콘 3"><br><sub>대안 3 (다크)</sub></td>
    <td align="center"><img src="assets/icons/ic_launcher_alt4.svg" width="72" alt="대안 아이콘 4"><br><sub>대안 4 (퍼플)</sub></td>
    <td align="center"><img src="assets/icons/ic_launcher_alt5.svg" width="72" alt="대안 아이콘 5"><br><sub>대안 5 (그린)</sub></td>
  </tr>
</table>

<sub>설정에서 메인 아이콘과 대안 5종 중 하나를 고를 수 있습니다. 고른 아이콘은 덮어설치 후에도 유지됩니다.</sub>

</div>

<a id="features"></a>

## 주요 기능

| 기능 | 설명 |
| --- | --- |
| **스크롤 멈춤 자동 번역** | 약 0.6초 멈추면 자동으로 번역하고, 다시 스크롤하면 즉시 숨깁니다. |
| **온디바이스 OCR·번역** | ML Kit로 네 언어 사이의 12가지 번역 방향을 지원합니다. 모델을 한 번 받으면 오프라인에서도 동작합니다. |
| **원위치 번역 라벨** | 번역을 원문 위치 위에 겹쳐 표시하며 터치를 가리지 않습니다. **원문 / 번역** 전환으로 라벨을 숨기거나 되돌릴 수 있습니다. |
| **대상 앱 선택** | 기본은 타오바오·티몰이며, 핀둬둬·1688이나 추가 앱(리더·게임 등), 모든 앱에서 동작하도록 설정할 수 있습니다. |
| **플로팅 버튼** | 짧게 누르면 자동 번역 켜기/끄기, 길게 누르면 현재 화면을 한 번 번역합니다. |
| **쇼핑 도우미(중국어)** | 위안화 가격 환산(기본 1위안=190원), 斤→kg 단위 환산, 옵션·가격 A/B 비교(최대 4개 선택), 개인 용어집. |
| **편의 기능** | 번역 기록·즐겨찾기, 음성 읽기, 라벨 크기·투명도·제외 영역 조절, 테마(자동/라이트/다크), 런처 아이콘 6종, 인앱 업데이트 알림. |

<details>
<summary><b>쇼핑 도우미 자세히 보기</b></summary>

- **가격 환산** — `299元起`처럼 끝에 `起`가 붙은 시작가를 `≈56,810원부터`로 표시합니다(1위안당 190원 기준). 환율은 **쇼핑** 탭에서 바꾸고 **환율 저장**을 눌러야 번역에 적용됩니다.
- **단위 환산** — `100斤至120斤`은 `50-60kg`, `XL 100至120斤`은 `XL 50-60kg`으로 표시합니다. 판매자가 적은 체중 범위만 환산하며 사이즈를 추정하지 않습니다.
- **A/B 비교** — **비교**에서 옵션과 가격을 4개까지 선택해 A로, 다른 옵션을 B로 저장합니다. 같은 화면의 `65W`/`100W`, `120Hz`/`144Hz`처럼 한 줄씩 표시된 값도 각각 선택할 수 있습니다.
- **개인 용어집** — 자주 쓰는 상품·옵션 용어를 등록해 번역을 우선 적용합니다. 전체 문구에 등록한 사용자 번역이 활성화돼 있으면 그 번역을 우선합니다.
- **번역 영역** — 화면 네 가장자리에서 제외할 비율을 조절하면 잘라낸 영역 안에서만 글자를 인식합니다.

</details>

## 지원 환경

| 항목 | 내용 |
| --- | --- |
| 기기 | Android 11 이상 (접근성 화면 캡처 API 사용) |
| 원문 언어 | 한국어, 중국어, 일본어, 영어 중 두 언어 선택 |
| 네트워크 | 번역 모델 최초 다운로드와 업데이트 확인에만 사용 (이후 오프라인 가능) |
| 화면 | 세로 화면 기준. 세로쓰기 전용 인식은 지원하지 않음 |

<a id="설치"></a>

## 설치 및 사용법

1. [Releases](https://github.com/WaraGe/AutoScreenTranslate/releases/latest)에서 최신 APK를 받아 설치합니다.
2. 앱을 열고 안내에 따라 권한 두 가지를 허용합니다. **접근성 서비스**(스크롤 감지·화면 캡처)와 **다른 앱 위에 표시**(번역 라벨·플로팅 버튼)입니다.
3. **화면 번역** 탭에서 **원문 언어 → 번역 언어**를 고르고 **번역 모델 다운로드**를 누릅니다. 언어별 최초 1회이며 Wi-Fi 연결을 권장합니다.
4. 타오바오 등 대상 앱을 열고 스크롤하다가 멈추면 번역이 표시됩니다. 다른 앱도 쓰려면 설정의 **추가 앱 선택**에서 고르세요.
5. 화면 변화가 감지되지 않으면 플로팅 버튼을 길게 눌러 한 번 번역합니다.

### 언어 전환과 오프라인 팩

- **⇄** 버튼으로 두 언어를 맞바꿉니다. 반대쪽과 같은 언어를 선택해도 방향이 바뀝니다.
- **오프라인 언어팩 관리**에서 언어별 설치 상태를 확인하고 필요한 팩을 미리 받습니다. 영어는 기본 제공됩니다. 사용 중인 언어팩은 다른 언어로 바꾼 뒤 삭제할 수 있습니다.
- Wi-Fi 자동 받기는 접근성 서비스가 켜져 있을 때 동작합니다. 직접 다운로드하면 모바일 데이터를 사용할 수 있습니다. 출국 전 양쪽 모두 준비 완료인지 확인하세요.
- 쇼핑 용어집을 켜면 장바구니 등 자주 쓰는 표제어 15개를 모델 없이도 인식해 번역합니다. 중국어 → 한국어에서는 기존 상세 용어집과 개인 용어집·원화 환산을 사용합니다.
- 기록과 즐겨찾기는 원문 언어와 번역 언어를 함께 구분합니다. 예를 들어 같은 한자를 중국어 → 한국어와 일본어 → 한국어로 번역해도 두 결과가 따로 남습니다. 원문 언어 정보가 없는 기존 항목은 ‘이전 기록’으로 표시하고 새 번역과 분리합니다. 듣기에는 해당 언어의 기기 내 오프라인 음성이 필요합니다.

### 만화·게임 번역 팁

1. **화면 번역 → 원문 언어**에서 일본어나 영어를 선택하고 **번역 모델 다운로드**를 누릅니다. 기존 원문 설정은 유지되며 기본 번역 언어는 한국어입니다.
2. **모든 앱에서 동작**은 끈 상태로 **추가 앱 선택**에서 원하는 리더나 게임에 체크하고 저장하세요. 기본 쇼핑 앱은 계속 포함됩니다.
3. 작은 글씨가 뭉개지면 **작은 글씨 정밀 인식**을 켭니다. 인식 너비 상한이 1,200px에서 2,048px로 늘어나며 처리 시간과 메모리 사용량도 늘 수 있습니다.
4. 서로 다른 메뉴 항목이 합쳐지면 **한 줄씩 따로 번역**을 켜세요.

## 권한 안내

| 권한 | 용도 |
| --- | --- |
| 접근성 서비스 | 스크롤 감지, 멈췄을 때 화면 1회 캡처, 비밀번호 입력란 확인 |
| 다른 앱 위에 표시 | 번역 라벨과 플로팅 버튼 표시 |
| 인터넷 | 번역 모델 최초 다운로드, 업데이트 확인 (HTTPS) |

<details>
<summary><b>주의사항 · 개인정보</b></summary>

- 캡처한 화면은 메모리에서만 처리하고 OCR 직후 폐기하며, 번역도 기기 안에서 처리합니다. 화면 내용이 서버로 전송되지 않습니다.
- 비밀번호 입력란이 보이는 화면은 캡처하지 않으며, 화면이 잠기면 번역 표시와 비교 창을 닫고 임시 A/B 선택을 지웁니다. 저장한 번역 기록과 설정은 유지합니다.
- 기본 동작 대상은 타오바오·티몰뿐이며 앱 자체 화면은 제외됩니다. 번역 캐시는 메모리 전용이라 앱을 종료하면 사라집니다.
- 세로쓰기(만화 세로 대사) 전용 인식은 지원하지 않습니다. 가격 환산과 쇼핑 용어집은 중국어 모드에서만 적용됩니다.
- 쇼핑 비교는 자동 가격 판정이 아니므로 할인 조건과 수량을 직접 확인하세요.
- 번역 결과·기록·설정은 기기 안에만 저장됩니다. 앱 데이터 백업과 평문(HTTP) 통신은 사용하지 않습니다.
- 계속 화면을 찍지 않고 **스크롤이 멈출 때 한 번만** 캡처·번역하므로 쇼핑 중 배터리 소모는 크지 않은 편입니다. 처리 중 여러 번 스크롤하면 마지막 요청만 대기시킵니다.

</details>

<a id="help"></a>

## 문제 해결

<details>
<summary><b>번역이 안 뜰 때</b></summary>

플로팅 버튼을 길게 눌러 현재 화면을 한 번 번역해 보세요. 원문 언어와 번역 모델이 준비됐는지 **화면 번역** 탭에서 확인하세요. 자동 번역을 끈 상태에서 한 번 번역한 뒤 상품 카드나 선택한 옵션이 바뀌면 이전 라벨이 닫히므로, 플로팅 버튼을 다시 길게 누르세요.

</details>

<details>
<summary><b>작은 글씨가 뭉개질 때</b></summary>

**작은 글씨 정밀 인식**을 켜면 인식 너비가 최대 2,048px로 늘어납니다. 처리 시간과 메모리 사용량도 늘 수 있습니다.

</details>

<details>
<summary><b>메뉴가 한 줄로 합쳐질 때</b></summary>

**한 줄씩 따로 번역**을 켜세요.

</details>

<details>
<summary><b>접근성 서비스가 자꾸 꺼질 때</b></summary>

OPPO 등 백그라운드 제한이 강한 기기는 배터리 설정에서 이 앱을 ‘제한 없음’으로 바꾸세요.

</details>

## 변경 이력

[GitHub Releases](https://github.com/WaraGe/AutoScreenTranslate/releases) — 버전별 변경 사항과 이전 APK · [docs/CHANGELOG.md](docs/CHANGELOG.md)

- 패키지: `io.github.warage.autoscreentranslate` · 버전 0.3.2 (versionCode 67)
- APK: [AutoScreenTranslate-0.3.2.apk](https://github.com/WaraGe/AutoScreenTranslate/releases/download/v0.3.2/AutoScreenTranslate-0.3.2.apk) · [SHA-256](https://github.com/WaraGe/AutoScreenTranslate/releases/download/v0.3.2/AutoScreenTranslate-0.3.2.apk.sha256)
- 라이선스: [GPL-3.0-only](LICENSE) · ML Kit 등 서드파티 라이브러리는 각자의 라이선스를 따릅니다.

<details>
<summary><b>개발 · 직접 빌드</b></summary>

Gradle 없이 Android SDK 도구만으로 빌드합니다 (JDK 17 + SDK 35).

```bash
export ANDROID_HOME=/path/to/android-sdk
AST_TEST_ONLY=1 bash build.sh
# -> AutoScreenTranslate-0.3.2-test.apk (+ .sha256)
```

`tools/fetch_deps.py`가 ML Kit 라이브러리를 Google Maven에서 받아오고, `tools/merge_manifest.py`가 매니페스트를 병합합니다. GitHub Actions(`build.yml`)가 push/PR마다 빌드를 검증하며, 정식 APK는 [고정 키 배포 절차](docs/signing.md)에 따라 서명합니다.

</details>
