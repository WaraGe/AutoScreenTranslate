<p align="center">
  <img src="assets/banner.svg" alt="AutoScreenTranslate" width="860" />
</p>

# AutoScreenTranslate

[![Build](https://github.com/WaraGe/AutoScreenTranslate/actions/workflows/build.yml/badge.svg)](https://github.com/WaraGe/AutoScreenTranslate/actions/workflows/build.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-11%2B-green.svg)](#설치)
[![Release](https://img.shields.io/github/v/release/WaraGe/AutoScreenTranslate)](https://github.com/WaraGe/AutoScreenTranslate/releases)

**스크롤이 멈추면, 화면이 한국어로.**

타오바오·티몰에서 중국어를 볼 때마다 서클투서치로 번역하는 게 번거로워서 만든
자동 화면 번역 앱입니다. 스크롤하다 멈추면 화면을 한 번 캡처해 중국어를
인식(OCR)하고, 기기 안에서 한국어로 번역해 원래 글자 위에 라벨로 덮어 보여줍니다.
다시 스크롤하면 라벨은 즉시 사라집니다.

<p align="center">
  <img src="assets/icons/ic_launcher_main.svg" width="96" alt="메인 아이콘" />
  <img src="assets/icons/ic_launcher_alt1.svg" width="96" alt="대안 아이콘 1" />
  <img src="assets/icons/ic_launcher_alt2.svg" width="96" alt="대안 아이콘 2" />
  <img src="assets/icons/ic_launcher_alt3.svg" width="96" alt="대안 아이콘 3" />
  <img src="assets/icons/ic_launcher_alt4.svg" width="96" alt="대안 아이콘 4" />
  <img src="assets/icons/ic_launcher_alt5.svg" width="96" alt="대안 아이콘 5" />
</p>

## 기능

- **스크롤 멈춤 자동 번역**: 약 0.6초 멈추면 자동 실행, 스크롤 재개 시 즉시 숨김
- **온디바이스 OCR + 번역**: ML Kit 중국어 문자 인식 + 중국어→한국어 번역 모델.
  번역은 기기 안에서 처리되어 오프라인에서도 동작합니다
- **원위치 라벨**: 번역 결과를 원래 중국어 위치 위에 겹쳐 표시 (터치 통과)
- **대상 앱 제한**: 기본은 타오바오·티몰만. 설정에서 전체 앱 허용 가능
- **플로팅 버튼**: 화면 위 버튼으로 켜기/끄기
- **테마**: 시스템 자동 / 라이트 / 다크 — 설정 화면과 번역 라벨 모두 반영
- **런처 아이콘 교체**: 메인 아이콘 + 대안 5종, 설정에서 바로 변경
- **인앱 업데이트 알림**: 하루 한 번 GitHub 릴리즈를 확인해 새 버전이 있으면
  팝업으로 알리고 다운로드로 바로 이동 (수동 확인 버튼도 있음)

## 설치

1. [Releases](https://github.com/WaraGe/AutoScreenTranslate/releases)에서 최신 APK 다운로드
2. APK 설치 (Android 11 이상 필요 — 접근성 화면 캡처 API 때문)
3. 앱을 열고 안내에 따라 권한 2가지 허용
   - **접근성 서비스**: 스크롤 멈춤 감지와 화면 캡처
   - **다른 앱 위에 표시**: 번역 라벨과 플로팅 버튼
4. 설정에서 **번역 모델 다운로드** (중국어 모델, 수십 MB — Wi-Fi 권장, 최초 1회)
5. 타오바오를 열고 스크롤 → 멈추면 자동 번역

> APK는 디버그 키로 서명되어 있습니다. 개인 사용·사이드로딩용이며,
> 업데이트 시 같은 서명의 APK로 덮어 설치하면 됩니다.

## 권한

| 권한 | 용도 |
|---|---|
| 접근성 서비스 | 스크롤 이벤트 감지, 멈췄을 때 화면 1회 캡처, 비밀번호 필드 확인 |
| 다른 앱 위에 표시 | 번역 라벨 오버레이, 플로팅 켜기/끄기 버튼 |
| 인터넷 | 번역 모델 최초 다운로드, 업데이트 확인 (HTTPS만) |

## 개인정보 · 보안

- 캡처 이미지는 **메모리에서만** 처리하고 OCR 직후 폐기합니다. 저장·전송하지 않습니다.
- 번역은 온디바이스 모델로 수행합니다. 화면 내용이 서버로 가지 않습니다.
- **비밀번호 입력 필드가 보이는 화면에서는 캡처하지 않습니다.**
- 기본 동작 대상은 타오바오·티몰뿐입니다. 본인 앱 화면은 제외됩니다.
- 번역 캐시는 메모리 전용이라 앱을 종료하면 사라집니다.
- `allowBackup=false`, 평문(cleartext) 트래픽 금지, 내보낸 컴포넌트 최소화.
- 업데이트 확인은 GitHub Releases API(HTTPS)만 호출하고 응답을 검증합니다.

## 배터리

계속 화면을 찍는 방식이 아니라 **스크롤이 멈출 때 한 번만** 캡처·번역합니다.
같은 화면이면 해시 비교로 재번역을 건너뛰고, 번역 결과는 캐시하며,
한 번에 번역하는 텍스트 블록 수도 제한합니다. 쇼핑 중 사용 기준 배터리
소모는 크지 않은 편입니다. (기기·사용 패턴에 따라 다를 수 있습니다.)

OPPO 등 일부 기기는 백그라운드 앱을 강하게 제한할 수 있습니다.
접근성 서비스가 자꾸 꺼지면 배터리 설정에서 이 앱을 "제한 없음"으로 바꿔보세요.

## 빌드

Gradle 없이 Android SDK 도구만으로 빌드합니다 (JDK 17 + SDK 35).

```bash
export ANDROID_HOME=/path/to/android-sdk
./build.sh
# -> AutoScreenTranslate-0.1.0.apk (+ .sha256)
```

`tools/fetch_deps.py`가 ML Kit AAR 의존성을 Google Maven에서 받아오고,
`tools/merge_manifest.py`가 라이브러리 매니페스트를 병합합니다.
GitHub Actions(`build.yml`)가 push/PR마다 빌드를 검증하고,
`v*` 태그를 push하면 `release.yml`이 APK와 SHA256을 릴리즈에 자동 업로드합니다.

## 버전 규칙

- `0.1.0`부터 시작해 패치를 `0.1.1`, `0.1.2`, … `0.1.9`까지 올리고,
  그다음은 `0.2.0`으로 올립니다.
- `versionCode`는 릴리즈마다 1씩 증가합니다. (0.1.0 = 1, 0.1.1 = 2, …)
- 릴리즈는 `v0.1.0` 같은 태그 push로 자동 생성됩니다.

## 무료 / Pro 계획

핵심 자동 번역(타오바오·티몰, 중국어→한국어)은 무료로 유지합니다.
유사 앱들이 유료로 파는 기능을 참고해, 아래를 Pro 후보로 준비 중입니다.
(앱 설정 화면의 Pro 섹션에 잠금 표시로 미리 보여줍니다.)

- 자동 재번역·자막 모드 (화면 변화 감지, 영상 자막 따라가기)
- AI 번역 엔진 (문맥 번역 — 본인 API 키 사용 방식 검토)
- 기록 내보내기·동기화
- 영역 지정 번역, 만화 모드 (세로쓰기)
- 일본어·영어 등 추가 언어팩

### 결제 방식 선택지 (아직 결정 전)

| 방식 | 장점 | 단점 |
|---|---|---|
| Play 스토어 출시 + 인앱결제 | 결제·환불·복원이 가장 쉬움, 신뢰도 | 개발자 계정($25), 접근성 정책 심사, 수수료 15~30% |
| 라이선스 키 (외부 결제) | 스토어 심사 없음, 수수료 낮음 | 키 발급·검증 서버 필요, 환불·사기 대응 직접 |
| 후원 (GitHub Sponsors 등) | 구현 가장 쉬움, 오픈소스와 잘 맞음 | 수익 예측 어려움, 기능 잠금과 연결 약함 |
| 일회성 Pro APK 분리 배포 | 단순함 | 복제 방지 어려움, 업데이트 관리 번거로움 |

참고: 유사 앱들은 구독(월 $2~20) 또는 일회성($2.99~29.99) 모델이 많고,
"구독 없는 일회성"을 차별점으로 내세우는 앱도 있습니다.

## 로드맵

- **0.1.1** — ✅ 가격 환산·쇼핑 용어집·단위 환산, 기록/즐겨찾기/TTS, 라벨 크기·투명도, 멈춤 시간 조절, 제외 영역, 버튼 이동 (전부 토글식)
- **0.1.2** — 대상 앱 확장: 핀둬둬·징둥 프리셋, 앱별 켜기/끄기, 제외 앱 목록
- **0.1.3** — 언어 확장: 일본어·영어 OCR/번역 선택, 언어 자동 감지
- **0.1.4** — 라벨 상호작용: 길게 눌러 원문 보기, 번역 복사·공유
- **0.1.5** — 세부 설정: 스크롤 멈춤 시간, 라벨 투명도·글자 크기, 플로팅 버튼 위치 저장
- **0.1.6** — Pro 1차: 자동 재번역·자막 모드, 번역 기록 (결제 방식 결정 후)
- **0.1.7** — Pro 2차: AI 번역 엔진(본인 API 키), TTS 읽어주기
- **0.1.8** — 만화 모드(세로쓰기), 영역 지정 번역
- **0.1.9** — 안정화: OPPO 등 기기별 백그라운드 제한 대응, 배터리 최적화
- **0.2.0** — 실기기 피드백 반영 안정화 릴리즈, Play 출시 검토

## 라이선스

[GPL-3.0-only](LICENSE). ML Kit 등 서드파티 라이브러리는 각자의 라이선스를 따릅니다.
