#!/usr/bin/env bash
set -euo pipefail
pkg=io.github.warage.autoscreentranslate
adb wait-for-device
adb install --no-incremental /tmp/AutoScreenTranslate-0.2.44.apk
adb shell input keyevent 82
adb shell am start -W -n "$pkg/.MainActivity" | grep 'Status: ok'
adb shell dumpsys package "$pkg" > /tmp/before.txt
grep -F 'versionCode=55 ' /tmp/before.txt
adb shell appops set "$pkg" SYSTEM_ALERT_WINDOW allow
bash tests/fixture.sh
adb shell am instrument -w -e upgradeMode seed test.ast.fixture/.Probe | tee /tmp/seed-settings
grep -q UPGRADE_SETTINGS_OK /tmp/seed-settings
adb install --no-incremental -r AutoScreenTranslate-*.apk
adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -p "$pkg" | grep 'Status: ok'
adb shell am instrument -w -e upgradeMode verify test.ast.fixture/.Probe | tee /tmp/verify-settings
grep -q UPGRADE_SETTINGS_OK /tmp/verify-settings
grep -q LAUNCHER_UPGRADE_OK /tmp/verify-settings
AST_FIXTURE_READY=1 bash tests/device.sh
adb shell dumpsys package "$pkg" > /tmp/after.txt
version=$(jq -r .version distribution/release.json)
grep -F "versionName=$version" /tmp/after.txt
echo "In-place upgrade from fixed v0.2.44 to $version passed"
