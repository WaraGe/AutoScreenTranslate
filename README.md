<div align="center">

<p align="center">
  <img src="assets/banner.svg" alt="AutoScreenTranslate" width="860" />
</p>

# AutoScreenTranslate

**한국어** · [English](README.en.md)

[![Build](https://github.com/WaraGe/AutoScreenTranslate/actions/workflows/build.yml/badge.svg)](https://github.com/WaraGe/AutoScreenTranslate/actions/workflows/build.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-11%2B-green.svg)](#설치)
[![Release](https://img.shields.io/github/v/release/WaraGe/AutoScreenTranslate)](https://github.com/WaraGe/AutoScreenTranslate/releases)

타오바오·티몰에서 스크롤을 멈추면 중국어를 인식해 원문 위에 한국어 번역을 표시합니다. 화면 인식과 번역은 기기 안에서 처리하며, 다시 스크롤하면 번역이 사라집니다.

<p align="center">
  <img src="assets/icons/ic_launcher_main.svg" width="96" alt="메인 아이콘" />
  <img src="assets/icons/ic_launcher_alt1.svg" width="96" alt="대안 아이콘 1" />
  <img src="assets/icons/ic_launcher_alt2.svg" width="96" alt="대안 아이콘 2" />
  <img src="assets/icons/ic_launcher_alt3.svg" width="96" alt="대안 아이콘 3" />
  <img src="assets/icons/ic_launcher_alt4.svg" width="96" alt="대안 아이콘 4" />
  <img src="assets/icons/ic_launcher_alt5.svg" width="96" alt="대안 아이콘 5" />
</p>

## 기능

<div align="left">

- **스크롤 멈춤 자동 번역**: 약 0.6초 멈추면 자동 실행, 스크롤 재개 시 즉시 숨김
- **온디바이스 OCR + 번역**: ML Kit 중국어 문자 인식 + 중국어→한국어 번역 모델.
  번역은 기기 안에서 처리되어 오프라인에서도 동작합니다
- **원위치 라벨**: 번역 결과를 원래 중국어 위치 위에 겹쳐 표시 (터치 통과)
- **대상 앱 제한**: 기본은 타오바오·티몰만. 설정에서 전체 앱 허용 가능
- **플로팅 버튼**: 짧게 누르면 자동 번역 켜기/끄기, 길게 누르면 OFF 상태에서도 현재 화면 한 번 번역
- **테마**: 시스템 자동 / 라이트 / 다크 — 설정 화면과 번역 라벨 모두 반영
- **런처 아이콘 교체**: 메인 아이콘 + 대안 5종, 설정에서 바로 변경
- **인앱 업데이트 알림**: 하루 한 번 GitHub 릴리즈를 확인해 새 버전이 있으면
  팝업으로 알리고 다운로드로 바로 이동 (수동 확인 버튼도 있음)

</div>

### 쇼핑 비교와 번역 영역

가격·단위 환산을 켜면 `100斤至120斤`처럼 양 끝에 같은 단위가 붙은 범위도 `50-60kg`으로 표시합니다. 여러 줄로 표시된 범위는 **비교**에서 각각 선택할 수 있습니다.

같은 화면에 `65W`와 `100W` 또는 `120Hz`와 `144Hz`가 한 줄씩 표시되면 **비교**에서 각각 선택할 수 있습니다. 가격 환산과 용어 사전을 꺼도 동작합니다. 전체 문구에 등록한 사용자 번역이 활성화돼 있으면 그 번역을 우선합니다.

설정에서 핀둬둬와 1688을 개별로 추가할 수 있습니다. 번역 영역을 켜고 네 가장자리에서 제외할 비율을 조절하세요. 잘라낸 영역 안에서만 글자를 인식합니다.

자동 번역을 끈 상태에서 한 번만 번역한 뒤 상품 카드가 교체되면 이전 라벨과 열린 비교 창을 닫습니다. 새 상품을 번역하려면 플로팅 버튼을 다시 길게 누르세요.

번역 후 **원문**을 누르면 번역 라벨이 숨겨집니다. **번역**으로 복귀하세요. **비교**에서 옵션과 가격을 4개까지 선택해 A로 저장하고 다른 옵션을 B로 저장하세요. 비교는 자동 가격 판정이 아니므로 할인 조건과 수량을 직접 확인하세요. 앱을 전환하거나 비밀번호 입력 화면이 감지되면 임시 A/B 선택이 지워집니다. 다른 앱 위에 표시 권한을 해제해도 임시 선택은 복구되지 않습니다. 저장한 번역 기록과 즐겨찾기는 유지됩니다.

### 설정

화면을 회전해도 개인 용어집 편집 내용과 기록의 즐겨찾기 필터가 유지됩니다. 저장하지 않은 용어는 메모리에서만 유지되며, 취소하거나 앱 프로세스가 종료되면 사라집니다.

가격·단위 환산, 쇼핑 용어집, 번역 기록과 즐겨찾기, 음성 읽기를 필요에 따라 켤 수 있습니다. 기록 저장을 켜고 환율이나 개인 용어집을 수정한 뒤 같은 원문을 다시 번역하면 해당 기록만 최신 결과로 바뀝니다. 즐겨찾기는 유지됩니다. 라벨 크기와 투명도, 스크롤을 멈춘 뒤 대기 시간, 번역 제외 영역과 버튼 위치도 조절할 수 있습니다.

## 설치

<div align="left">

1. [Releases](https://github.com/WaraGe/AutoScreenTranslate/releases)에서 최신 APK 다운로드
2. APK 설치 (Android 11 이상 필요 — 접근성 화면 캡처 API 때문)
3. 앱을 열고 안내에 따라 권한 2가지 허용
   - **접근성 서비스**: 스크롤 멈춤 감지와 화면 캡처
   - **다른 앱 위에 표시**: 번역 라벨과 플로팅 버튼
4. 설정에서 **번역 모델 다운로드** (중국어 모델, 수십 MB — Wi-Fi 권장, 최초 1회)
5. 타오바오를 열고 스크롤 → 멈추면 자동 번역

</div>

> 2026년 12월 28일 새 고정 서명으로 다시 시작합니다. 구 테스트판은 필요한 내용을 먼저 보관한 뒤 삭제해야 합니다. 삭제하면 설정과 번역 기록도 사라집니다. 새 0.1.0 이후에는 동일한 배포 인증서를 사용합니다.

## 권한

| 권한 | 용도 |
|---|---|
| 접근성 서비스 | 스크롤 이벤트 감지, 멈췄을 때 화면 1회 캡처, 비밀번호 필드 확인 |
| 다른 앱 위에 표시 | 번역 라벨 오버레이, 플로팅 켜기/끄기 버튼 |
| 인터넷 | 번역 모델 최초 다운로드, 업데이트 확인 (HTTPS만) |

## 개인정보 · 보안

<div align="left">

- 캡처 이미지는 **메모리에서만** 처리하고 OCR 직후 폐기합니다. 저장·전송하지 않습니다.
- 번역은 온디바이스 모델로 수행합니다. 화면 내용이 서버로 가지 않습니다.
- 화면이 꺼지거나 잠기면 번역 표시와 비교 창을 닫고 임시 A/B 선택을 지웁니다. 저장한 번역 기록과 설정은 유지합니다. 잠금 중에는 화면을 캡처하지 않습니다.
- **비밀번호 입력 필드가 보이는 화면에서는 캡처하지 않습니다.**
- 기본 동작 대상은 타오바오·티몰뿐입니다. 본인 앱 화면은 제외됩니다.
- 번역 캐시는 메모리 전용이라 앱을 종료하면 사라집니다.
- `allowBackup=false`, 평문(cleartext) 트래픽 금지, 내보낸 컴포넌트 최소화.
- 업데이트 확인은 GitHub Releases API(HTTPS)만 호출하고 응답을 검증합니다.

</div>

## 배터리

계속 화면을 찍는 방식이 아니라 **스크롤이 멈출 때 한 번만** 캡처·번역합니다.
처리 중 여러 번 스크롤하면 마지막 요청만 대기시킵니다. 번역 결과는 메모리에 캐시하며,
한 번에 번역하는 텍스트 블록 수도 제한합니다. 쇼핑 중 사용 기준 배터리
소모는 크지 않은 편입니다. (기기·사용 패턴에 따라 다를 수 있습니다.)

OPPO 등 일부 기기는 백그라운드 앱을 강하게 제한할 수 있습니다.
접근성 서비스가 자꾸 꺼지면 배터리 설정에서 이 앱을 "제한 없음"으로 바꿔보세요.

## 빌드

Gradle 없이 Android SDK 도구만으로 빌드합니다 (JDK 17 + SDK 35).

<div align="left">

```bash
export ANDROID_HOME=/path/to/android-sdk
AST_TEST_ONLY=1 bash build.sh
# -> AutoScreenTranslate-0.1.0-test.apk (+ .sha256)
```

</div>

`tools/fetch_deps.py`가 ML Kit AAR 의존성을 Google Maven에서 받아오고,
`tools/merge_manifest.py`가 라이브러리 매니페스트를 병합합니다.
GitHub Actions(`build.yml`)가 push/PR마다 빌드를 검증하고,
정식 APK는 [고정 키 배포 절차](docs/signing.md)에 따라 별도 서명하고 테스트합니다.

## 버전 규칙

<div align="left">

- `0.1.0`부터 시작해 패치를 `0.1.1`, `0.1.2`, … `0.1.9`까지 올리고,
  그다음은 `0.2.0`으로 올립니다.
- `versionCode`는 릴리즈마다 1씩 증가합니다. (0.1.0 = 1, 0.1.1 = 2, …)
- 서명과 에뮬레이터 검증이 끝난 뒤에만 릴리스합니다.

</div>

## 개발 계획

타오바오·티몰의 중국어 → 한국어 자동 번역은 무료로 유지합니다. 가격과 옵션 표시를 개선하고 대상 앱과 언어를 늘릴 계획입니다.

설정에서 잠금 표시가 있는 Pro 기능은 아직 개발 계획 단계입니다. 자동 재번역, 자막 모드, 기록 내보내기·동기화, AI 번역을 검토하고 있으며 결제 방식은 정해지지 않았습니다.

## 라이선스

[GPL-3.0-only](LICENSE). ML Kit 등 서드파티 라이브러리는 각자의 라이선스를 따릅니다.

</div>
