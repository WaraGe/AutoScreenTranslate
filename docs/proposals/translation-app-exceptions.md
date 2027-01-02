# ‘모든 앱’ 모드에서도 특정 앱은 화면 캡처 전에 제외

우선순위 높음 · 구현 난이도 중간 · [조사 기준 fbefe13](https://github.com/WaraGe/AutoScreenTranslate/commit/fbefe135ba4bb30fd2afd85a1bfb657bc37fb6ef)

자동 번역은 계속 쓰면서 은행·메신저·업무 앱은 사용자가 미리 제외할 수 있게 한다. 일반 텍스트에 민감한 정보가 있으면 비밀번호 필드 검사만으로는 구분하기 어렵다.

## 현재 동작과 근거

- [TranslateAccessibilityService.java L496–515](https://github.com/WaraGe/AutoScreenTranslate/blob/fbefe135ba4bb30fd2afd85a1bfb657bc37fb6ef/src/io/github/warage/autoscreentranslate/TranslateAccessibilityService.java#L496-L515) isTargetApp에서 전체 앱·사용자 목록·기본 쇼핑 앱을 합친다. safeScreen도 이 함수를 다시 사용한다.
- [TranslateAccessibilityService.java L266–312](https://github.com/WaraGe/AutoScreenTranslate/blob/fbefe135ba4bb30fd2afd85a1bfb657bc37fb6ef/src/io/github/warage/autoscreentranslate/TranslateAccessibilityService.java#L266-L312) 설정 리스너와 clearSession이 이전 비교 선택과 메모리 캐시를 비우는 경로다.
- [TranslateAccessibilityService.java L917–932](https://github.com/WaraGe/AutoScreenTranslate/blob/fbefe135ba4bb30fd2afd85a1bfb657bc37fb6ef/src/io/github/warage/autoscreentranslate/TranslateAccessibilityService.java#L917-L932) 비동기 결과가 기록으로 넘어가는 마지막 경계다.
- [Prefs.java L14–19](https://github.com/WaraGe/AutoScreenTranslate/blob/fbefe135ba4bb30fd2afd85a1bfb657bc37fb6ef/src/io/github/warage/autoscreentranslate/Prefs.java#L14-L19) 번역 기록은 이미 기본 비활성이다. 기록 동의와 화면 캡처 제외를 구분한다.

## 비교 자료에서 가져올 점

Firefox 번역의 ‘이 사이트 번역 안 함’처럼 넓은 기본값 위에 명시적인 예외를 두는 방식이다. 앱 패키지를 기준으로 적용하고 같은 브라우저 안의 도메인이나 입력 내용을 검사하지 않는다.

## 구현 제안

1. 설정에 로컬 제외 집합과 ‘현재 앱 제외’ 확인 절차를 추가한다. 기존 패키지 선택 범위를 사용하고 앱 목록 전체에 대한 새 권한을 요구하지 않는다.
2. 자동·수동·기본 쇼핑 앱보다 차단을 먼저 평가한다. 설정이 바뀌면 대기 작업을 취소하고 clearSession 및 플로팅 버튼 상태 갱신을 수행한다. 이미 시작된 OCR은 결과를 폐기하고 자원을 반환한다.
3. 화면 캡처 요청 직전과 결과 반영·기록 전 현재 창과 세대가 맞는지 다시 본다. 창 전환 경합으로 이미 시작한 캡처까지 막을 수 있다고 보장하지 않는다. 기존 기록 삭제는 별도 사용자 선택으로 둔다.

아래는 검토용 예시다. 실제 적용 전 최신 브랜치의 호출부와 타입을 다시 확인한다.

```java
// isTargetApp의 앞부분. excluded는 설정 변경 시 새로 복사한 Set<String>.
if (pkg == null || pkg.isEmpty() || getPackageName().equals(pkg)) return false;
if (excluded.contains(pkg)) return false;
// 이후 기존 전체 앱, 개별 허용, ShopSettings 조건을 그대로 평가
```

## 다음 구현에서 확인할 조건

- [ ] 전체 모드, 허용 목록, 기본 쇼핑 앱이 모두 켜져도 제외 앱에서 새 캡처 요청은 0건이다. 길게 누른 수동 동작도 포함한다.
- [ ] 번역 도중 제외를 켜면 이전 결과·음성·라벨·A/B·기록이 추가되지 않는다. 재허용하면 같은 화면도 새로 처리한다.
- [ ] 기존 암호 필드·보호 화면 차단은 그대로 유지한다. TalkBack으로 제외 상태와 해제 방법을 읽을 수 있다.

## 참고 자료

- [Firefox 번역의 사이트 예외](https://support.mozilla.org/en-US/kb/website-translation?redirectlocale=en-US&redirectslug=website-translation-redirect-3)
- [Android 패키지 가시성](https://developer.android.com/training/package-visibility/declaring)

이 PR에는 조사 문서 한 개만 포함한다. 예시는 직접 작성했으며 외부 소스나 바이너리를 가져오지 않았다. 제품에 적용하거나 배포하지 않았다.
