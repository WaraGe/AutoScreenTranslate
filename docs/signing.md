# 정식 배포

인증서 SHA-256은 `76822943f6c61c19bb0e6e0e657f924f86fb20b51681de451a116115f5fa58f6`입니다. 별칭은 `autoscreentranslate`입니다. 서명키와 비밀번호는 저장소에 넣지 않습니다. 앱 ID는 `io.github.warage.autoscreentranslate`입니다.

1. AndroidManifest.xml의 versionCode를 올리고 versionName, build.sh 기본값, UpdateChecker.CURRENT_VERSION을 일치시킵니다. PR의 Build에서 생성한 테스트 APK를 배포하지 않습니다.
2. 같은 소스의 Build에서 offline-signing 아티팩트를 받아 별도 작업 폴더에 풀고 SHA-256을 빌드 로그와 대조합니다. 공식 Android SDK의 apksigner로 아래처럼 서명합니다. 키가 없으면 중단합니다.
3. 서명된 패치와 지문을 아래 절차로 준비합니다. 이 패치에는 공개 서명과 ZIP 정렬 변경만 들어갑니다. 새 버전에서는 최초 테스트판 삭제 코드를 실행하지 않습니다.

```bash
# 작업 폴더에서 실행. KEYSTORE는 보관한 p12의 경로입니다.
set -eu
apksigner sign --ks "$KEYSTORE" --ks-key-alias autoscreentranslate --out signed.apk build/aligned.apk
apksigner verify --verbose --print-certs signed.apk
git diff --no-index --binary build/aligned.apk signed.apk > delta || test $? = 1
sed '1s@b/signed.apk@b/build/aligned.apk@' delta > signed.patch
sha256sum build/aligned.apk signed.apk
```

4. distribution/signed.patch와 distribution/release.json을 함께 갱신합니다. version은 v 없는 버전, run은 원본 Build 실행 ID, source는 원본 커밋, base와 sha256은 위 순서대로의 해시입니다. distribution/notes.md의 AST-SIGNER 줄을 유지하세요. 앱에서 예전 테스트판을 업데이트로 인식하지 않도록 하는 표식입니다.
5. Signed release 작업은 보관 기한 안에 원본을 받아 서명 패치를 적용하고 인증서와 버전을 확인합니다. Android 11·15 테스트를 통과하고 main에 반영되면 APK와 SHA-256을 게시합니다. 원본 아티팩트가 만료되면 다시 빌드해 같은 키로 새로 서명합니다.
