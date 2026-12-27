# 화면 번역 앱 기능 요청 조사 (2026-12-27)

다른 화면 번역 앱/사이트의 사용자 리뷰·댓글·GitHub 이슈에서 반복되는
요청과 불만을 모아, AutoScreenTranslate에 없는 기능을 추렸다.
각 기능은 설정 토글로 켜고 끌 수 있게 모듈식으로 구현한다.

## 반복되는 요청·불만

| 요청/불만 | 근거 | 우리 앱 상태 → 조치 |
|---|---|---|
| 번역 상자가 너무 작아 읽기 어렵다, 글자 크기 조절/확대 원함 | Screen Translator 리뷰 "text box is really small" [1], Translate On Screen 리뷰 분석의 zoom 요청 [2] | 라벨 글자 크기 배율 설정 추가 (v0.1.1) |
| 자동 발음/TTS가 없거나 원문 대신 번역만 읽음 | Screen Translator 리뷰 [1], Instant Translate 리뷰의 Auto TTS 불만 [3], Bubble 업데이트 노트 TTS 수정 [4] | 기록에서 한국어 TTS 읽어주기 토글 (v0.1.1) |
| 플로팅 버튼이 사라지거나 화면 밖으로 밀려남, 다시 켜야 함 | Screen Translator 리뷰 [1], Bubble 리뷰 "floating icon moves up and will eventually go off screen" [4], Instant Translate 리뷰 요약 [5] | 버튼 드래그 이동 + 위치 저장, 위치 잠금 토글 (v0.1.1) |
| 번역 창이 겹쳐 읽기 어려움, 오버레이가 터치를 막음 | Instant Translate 리뷰 [3][5] | 라벨 투명도 조절, 상·하단 제외 영역 토글 (v0.1.1) |
| 자동 번역이 손가락을 대면 바로 사라졌으면 | Instant Translate 리뷰 제안 [5] | 스크롤 재개 시 즉시 숨김은 이미 구현. 멈춤 감지 시간 조절 추가 (v0.1.1) |
| 번역 기록·즐겨찾기·복사/공유 | Instant Translate의 단어 백업/복원 호평 [3], GitHub OneBox 이슈: 화면 텍스트 추출·복사·공유 요청 [6], ScreenLingo 길게 눌러 복사 [7] | opt-in 기록·즐겨찾기·복사 (v0.1.1, 기본 꺼짐) |
| 가격 옆에 자국 통화 환산 표시 | 타오바오 번역 도구들은 ¥ 가격 옆 환산이 핵심 기능 [8][9] | 위안→원 환산 라벨 + 환율 직접 입력 (v0.1.1) |
| 영역 지정 번역, 만화/세로쓰기, 자막 모드 | Instant Translate 모드 구성 [3], overlay-translator 기능 [10] | 로드맵 유지 (0.1.8) |
| 언어 자동 감지, 일본어·영어·번체 중국어 추가 | Screen Translator 일본어 인식 실패 리뷰 [1], TapTranslate 번체 요청 [11] | 로드맵 유지 (0.1.3) |
| 광고·구독 강요, 무료 범위 불명확 | Bubble/Instant/Translate On Screen 리뷰 공통 불만 [2][4][5] | 광고 없음 유지, Pro 범위를 설정에 명시 |
| 오프라인·온디바이스, 개인정보 | Instant Translate 장점 평가 [3], ScreenLingo privacy-first [7] | 이미 온디바이스. 기록도 opt-in 로컬만 |
| 단위·통화 자동 감지 | Bubble Smart Detect (단위/25개 통화) [12] | 斤/两 등 중국 단위 환산 (v0.1.1) |
| 배경색에 맞춘 라벨, 대비 | ScreenLingo background-matched boxes [7], Bubble adaptive overlay [12] | 후보 (다음 버전) |
| 빠른 설정 타일/알림 버튼 | ScreenLingo [7] | 후보 (다음 버전) |
| 입력창 텍스트 번역 (Magic Dot) | Instant Translate [3] | 후보. 비밀번호 화면 중단 원칙과 충돌 검토 필요 |

## v0.1.1 구현 선택

쇼핑(타오바오) 사용 맥락에서 가치가 크고 온디바이스로 가능한 것부터:
가격 환산, 쇼핑 용어집, 단위 환산, 기록/즐겨찾기/복사/TTS,
라벨 크기·투명도, 멈춤 감지 시간, 제외 영역, 플로팅 버튼 이동/위치 저장.
전부 설정 토글 또는 값 조절로 끌 수 있다.

## 출처

1. https://www.appbrain.com/app/screen-translate/com.screen.translate.google
2. https://insightly.top/shared-app-report/879f09166f96f342f72f94dcf0c6d6dd
3. https://www.appbrain.com/app/instant-translate-on-screen/com.spaceship.screen.textcopy
4. https://apppage.net/preview/com.niven.translator
5. https://chrome-stats.com/d/com.spaceship.screen.textcopy/reviews
6. https://github.com/wangzhishou/OneBox/issues/52
7. https://github.com/Hafij-DEU/live-translate
8. https://kakoguide.com/guides/how-to-translate-taobao-to-english
9. https://chromewebstore.google.com/detail/taobao-price-converter/eokhbnhecohkillmbcaicicmlnokeame
10. https://github.com/ciddwd/overlay-translator/blob/HEAD/README.en.md
11. https://apps.apple.com/us/app/screen-translator-taptranslate/id6743629024?platform=ipad
12. https://github.com/AprionoN-Officials/Bubble-Android.git
