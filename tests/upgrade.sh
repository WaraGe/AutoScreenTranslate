#!/usr/bin/env bash
set -euo pipefail
pkg=io.github.warage.autoscreentranslate
adb wait-for-device
adb install --no-incremental /tmp/AutoScreenTranslate-0.3.1.apk
adb shell input keyevent 82
adb shell am start -W -n "$pkg/.MainActivity" | grep 'Status: ok'
adb shell dumpsys package "$pkg" > /tmp/before.txt
grep -F 'versionCode=66 ' /tmp/before.txt
adb shell appops set "$pkg" SYSTEM_ALERT_WINDOW allow
bash tests/fixture.sh
adb shell am instrument -w -e upgradeMode seed test.ast.fixture/.Probe | tee /tmp/seed-settings
grep -q UPGRADE_SETTINGS_OK /tmp/seed-settings
adb install --no-incremental -r AutoScreenTranslate-*.apk
# Launch the explicit alias verified by the fixture, as a home screen does.
# A package-only start requires CATEGORY_DEFAULT, absent from launcher filters.
adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$pkg/.LauncherAlt1" | grep 'Status: ok'
adb shell am instrument -w -e upgradeMode verify test.ast.fixture/.Probe | tee /tmp/verify-settings
grep -q UPGRADE_SETTINGS_OK /tmp/verify-settings
grep -q PAIR_UPGRADE_OK /tmp/verify-settings
grep -q LAUNCHER_UPGRADE_OK /tmp/verify-settings
# The probe loads app classes. Stop the app only after the probe exits,
# otherwise Android also kills the dependent instrumentation process.
adb shell am force-stop "$pkg"
adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$pkg/.LauncherMain" | grep 'Status: ok'
adb shell am instrument -w -e upgradeMode restored test.ast.fixture/.Probe | tee /tmp/restored-settings
grep -q UPGRADE_SETTINGS_OK /tmp/restored-settings
grep -q LAUNCHER_RESTORED_OK /tmp/restored-settings
if adb logcat -b crash -d | grep -q "$pkg"; then exit 1; fi
AST_FIXTURE_READY=1 bash tests/device.sh
adb shell dumpsys package "$pkg" > /tmp/after.txt
version=$(jq -r .version distribution/release.json)
grep -F "versionName=$version" /tmp/after.txt
echo "In-place upgrade from fixed v0.3.1 to $version passed"
