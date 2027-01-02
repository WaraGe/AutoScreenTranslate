#!/usr/bin/env bash
set -euo pipefail
pkg=io.github.warage.autoscreentranslate
adb wait-for-device
adb logcat -c
trap 'set +e; adb shell dumpsys window windows | grep -E "mCurrentFocus|mFrame|TouchableRegion" | tail -45; adb logcat -d | grep -E "occlusion|obscur|Untrusted|ShopProbe" | tail -35; adb logcat -d -s ShopProbe AndroidRuntime MLKit TextRecognizer NativePipeline | tail -80; adb logcat -d -b crash | tail -100' EXIT
adb install --no-incremental -r AutoScreenTranslate-*.apk
adb shell input keyevent 82
launch() {
  adb shell am start -W -n "$pkg/.MainActivity" | tee /tmp/start.txt
  grep -q 'Status: ok' /tmp/start.txt
  sleep 5
  adb shell uiautomator dump /sdcard/start.xml
  adb exec-out cat /sdcard/start.xml > /tmp/view.xml
  if grep -Eq "(Pixel Launcher|Quickstep) isn" /tmp/view.xml; then
    if grep -q "Quickstep isn" /tmp/view.xml; then
      adb shell am force-stop com.android.launcher3
    else
      adb shell am force-stop com.google.android.apps.nexuslauncher
    fi
    sleep 4
    adb shell uiautomator dump /sdcard/start.xml
    adb exec-out cat /sdcard/start.xml > /tmp/view.xml
  fi
  grep -o 'text="[^"]*"' /tmp/view.xml | cut -c1-100 | head -25 || true
  grep -q "$pkg" /tmp/view.xml
  grep -q 'AutoScreenTranslate' /tmp/view.xml
  adb shell pidof "$pkg"
}
launch
adb shell am force-stop "$pkg"
launch
adb install --no-incremental -r AutoScreenTranslate-*.apk
launch
if [[ "${AST_FIXTURE_READY:-0}" != 1 ]]; then bash tests/fixture.sh; fi
if [[ "${AST_TABLET:-0}" != 1 ]]; then
  adb shell wm size 1080x2400
  adb shell wm density 360
fi
sleep 3
adb shell appops set "$pkg" SYSTEM_ALERT_WINDOW default
adb shell settings put secure enabled_accessibility_services "$pkg/.TranslateAccessibilityService"
adb shell settings put secure accessibility_enabled 1
sleep 4
adb shell appops set "$pkg" SYSTEM_ALERT_WINDOW allow
sleep 2
adb shell dumpsys accessibility > /tmp/accessibility
grep -i 'TranslateAccessibilityService' /tmp/accessibility | cut -c1-200
adb shell dumpsys window windows > /tmp/window
grep -i "$pkg" /tmp/window | head -15 || true
adb shell pidof "$pkg"
adb shell am instrument -w -e tablet "${AST_TABLET:-0}" test.ast.fixture/.Probe | tee /tmp/probe
mkdir -p previews
for page in home shopping history settings; do adb pull "/sdcard/$page.png" previews/ || true; done
grep -q GLOSSARY_ROTATION_OK /tmp/probe
grep -q RATE_ROTATION_OK /tmp/probe
grep -q TAB_RELEASE_OK /tmp/probe
grep -q TAB_KEYBOARD_OK /tmp/probe
grep -q HISTORY_VOICE_OK /tmp/probe
grep -q HISTORY_REFRESH_OK /tmp/probe
grep -q HISTORY_PAIR_OK /tmp/probe
grep -q KEEP_FAVORITES_OK /tmp/probe
if [[ "${AST_TABLET:-0}" != 1 ]]; then
    grep -q HISTORY_SPEECH_TOGGLE_OK /tmp/probe
    grep -q PRIVATE_WINDOWS_OK /tmp/probe
    grep -q HISTORY_RATE_OK /tmp/probe
    grep -q KEEP_WHILE_OFF_OK /tmp/probe
    grep -q HISTORY_FILTER_ROTATION_OK /tmp/probe
fi
grep -q PASSWORD_RESET_OK /tmp/probe
grep -q OVERLAY_RESET_OK /tmp/probe
grep -q SOURCE_SWITCH_OK /tmp/probe
grep -q PAIR_SWITCH_OK /tmp/probe
grep -q PACK_LIST_OK /tmp/probe
grep -q KOREAN_OCR_CART_OK /tmp/probe
grep -q MODEL_RECOVERY_OK /tmp/probe
grep -q PRICE_RANGE_ROWS_OK /tmp/probe
grep -q STARTING_PRICE_ROWS_OK /tmp/probe
grep -q WEIGHT_RANGE_ROWS_OK /tmp/probe
grep -q REPEATED_UNITS_OK /tmp/probe
grep -q COLOR_DEADLINE_OK /tmp/probe
grep -q SHOP_CHECKS_OK /tmp/probe
grep -q UPDATE_ASSET_OK /tmp/probe
grep -q CAPACITY_ROWS_OK /tmp/probe
grep -q SPEC_ROWS_OK /tmp/probe
grep -q SIZE_ROWS_OK /tmp/probe
grep -q MANUAL_SUBTREE_RESET_OK /tmp/probe
grep -q MANUAL_WINDOW_OK /tmp/probe
grep -q MANUAL_PICTURE_RESET_OK /tmp/probe
grep -q AUTO_PICTURE_REFRESH_OK /tmp/probe
grep -q MANUAL_SELECTION_RESET_OK /tmp/probe
grep -q AUTO_SELECTION_REFRESH_OK /tmp/probe
grep -q REVEALED_PASSWORD_OK /tmp/probe
grep -q LABEL_FIT_OK /tmp/probe
grep -q DOCK_RELEASE_OK /tmp/probe
grep -q LAUNCHER_SWITCH_OK /tmp/probe
adb shell am force-stop "$pkg"
# Launch the explicit alias verified by the fixture, as a home screen does.
# A package-only start requires CATEGORY_DEFAULT, absent from launcher filters.
adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$pkg/.LauncherAlt1" | tee /tmp/launcher.txt
grep -F 'Status: ok' /tmp/launcher.txt
sleep 3
adb shell uiautomator dump /sdcard/launcher.xml
adb exec-out cat /sdcard/launcher.xml > /tmp/launcher.xml
grep -q "$pkg" /tmp/launcher.xml
grep -q 'AutoScreenTranslate' /tmp/launcher.xml
echo 'Launcher cold start passed'
if adb logcat -b crash -d | grep -q "$pkg"; then exit 1; fi
echo "Device smoke checks passed"
