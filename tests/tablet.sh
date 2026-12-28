#!/usr/bin/env bash
set -euo pipefail
export AST_TABLET=1
adb shell settings put system accelerometer_rotation 0
adb shell wm size 1600x2560
adb shell wm density 280
adb shell wm user-rotation lock 1
sleep 3
adb shell dumpsys window displays | grep -E 'cur=|mRotation=' | head -10 || true
bash tests/device.sh
