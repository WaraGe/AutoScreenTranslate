#!/usr/bin/env bash
set -euo pipefail
pkg=io.github.warage.autoscreentranslate
adb wait-for-device
adb install --no-incremental /tmp/AutoScreenTranslate-0.1.2.apk
adb shell input keyevent 82
adb shell am start -W -n "$pkg/.MainActivity" | grep 'Status: ok'
adb shell dumpsys package "$pkg" > /tmp/before.txt
grep -F 'versionCode=3 ' /tmp/before.txt
adb shell appops set "$pkg" SYSTEM_ALERT_WINDOW allow
bash tests/device.sh
adb shell dumpsys package "$pkg" > /tmp/after.txt
version=$(jq -r .version distribution/release.json)
grep -F "versionName=$version" /tmp/after.txt
echo "In-place upgrade from fixed v0.1.2 to $version passed"
