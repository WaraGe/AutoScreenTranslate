#!/bin/bash
set -eu
mkdir -p results
end=1798432200
pkg=io.github.warage.autoscreentranslate
i=0
fail=0
while (( $(date +%s) < end )); do
  tag=$(gh release view --json tagName -q .tagName || true)
  if [[ "$tag" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ && ! -f "AutoScreenTranslate-${tag#v}.apk" ]]; then
    mkdir -p /tmp/ast-download
    if gh release download "$tag" -p "AutoScreenTranslate-${tag#v}.apk" -D /tmp/ast-download --clobber; then
      apk="AutoScreenTranslate-${tag#v}.apk"
      "$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --print-certs "/tmp/ast-download/$apk" | grep -F 'certificate SHA-256 digest: 76822943f6c61c19bb0e6e0e657f924f86fb20b51681de451a116115f5fa58f6'
      rm -f AutoScreenTranslate-*.apk
      mv "/tmp/ast-download/$apk" .
    fi
  fi
  compgen -G 'AutoScreenTranslate-*.apk' >/dev/null || exit 1
  i=$((i+1))
  adb uninstall test.ast.fixture >/dev/null || true
  adb uninstall "$pkg" >/dev/null || true
  adb shell wm size reset
  adb shell wm density reset
  log="results/$i.log"
  if timeout 200 bash tests/device.sh >"$log" 2>&1; then
    outcome=PASS
  else
    fail=$((fail+1))
    outcome=FAIL
    tail -60 "$log"
  fi
  echo "$(date -u) $i $(echo AutoScreenTranslate-*.apk) $outcome failures=$fail" | tee -a results/summary "$GITHUB_STEP_SUMMARY"
done
(( i > 0 && fail == 0 ))
