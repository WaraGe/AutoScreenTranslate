#!/usr/bin/env bash
# Runs inside reactivecircus/android-emulator-runner (a booted Android emulator is attached).
# Captures real emulator pixels of the published AutoScreenTranslate APK:
#   docs/screenshots/ast-01-translate.png ... ast-04-settings.png  (four tabs)
#   docs/screenshots/ast-tour.gif                                  (tab tour, screenrecord or crossfade)
# Everything else (UI dumps, logs, raw mp4) goes to capture-debug/ for troubleshooting.
set -uo pipefail

PKG=io.github.warage.autoscreentranslate
SERVICE="$PKG/.TranslateAccessibilityService"
OUT=docs/screenshots
DBG=capture-debug
APK="${APK_PATH:-}"

mkdir -p "$OUT" "$DBG"
rm -f "$OUT"/ast-*.png "$OUT"/ast-tour.gif "$DBG"/ui-*.xml "$DBG"/tour.mp4

log() { printf '[capture] %s\n' "$*"; }
warn() { printf '[capture] WARN: %s\n' "$*" >&2; }

# The runner image may not ship ffmpeg; the GIF step needs ffmpeg + ffprobe.
ensure_ffmpeg() {
  if command -v ffmpeg >/dev/null 2>&1 && command -v ffprobe >/dev/null 2>&1; then return 0; fi
  log "ffmpeg not found - installing it with apt-get"
  sudo apt-get update -qq > "$DBG/apt-update.log" 2>&1 || true
  sudo DEBIAN_FRONTEND=noninteractive apt-get install -y -qq ffmpeg > "$DBG/apt-ffmpeg.log" 2>&1 || true
  if command -v ffmpeg >/dev/null 2>&1 && command -v ffprobe >/dev/null 2>&1; then
    log "ffmpeg installed: $(ffmpeg -version 2>/dev/null | head -1)"
    return 0
  fi
  warn "ffmpeg is still unavailable after apt-get"
  return 1
}

# ---------------------------------------------------------------- emulator ready
adb wait-for-device
for _ in $(seq 1 150); do
  [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] && break
  sleep 2
done
[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] || { warn "emulator did not finish booting"; exit 1; }
log "boot completed"
sleep 6
adb shell input keyevent KEYCODE_WAKEUP >/dev/null 2>&1 || true
adb shell wm dismiss-keyguard >/dev/null 2>&1 || true
adb shell input keyevent 82 >/dev/null 2>&1 || true
sleep 2

ensure_ffmpeg || true

# ---------------------------------------------------------------- UI helpers
dump_ui() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
  adb exec-out cat /sdcard/ui.xml > "$DBG/ui.xml" 2>/dev/null || true
  [ -s "$DBG/ui.xml" ] || return 1
  grep -q '<hierarchy' "$DBG/ui.xml"
}

ui_has() { grep -qF -- "$1" "$DBG/ui.xml" 2>/dev/null; }

# find_center <exact text or content-desc> -> "x y"
find_center() {
  python3 - "$1" "$DBG/ui.xml" <<'PY'
import re, sys, xml.etree.ElementTree as ET
want, path = sys.argv[1], sys.argv[2]
try:
    root = ET.parse(path).getroot()
except Exception:
    sys.exit(1)
for n in root.iter('node'):
    if (n.get('text') or '') == want or (n.get('content-desc') or '') == want:
        b = [int(v) for v in re.findall(r'-?\d+', n.get('bounds', ''))]
        if len(b) == 4:
            print((b[0] + b[2]) // 2, (b[1] + b[3]) // 2)
            sys.exit(0)
sys.exit(1)
PY
}

# tab_centers <label>... -> writes "<label> <x> <y>" lines into $DBG/tabs.txt
tab_centers() {
  python3 - "$DBG/ui.xml" "$@" <<'PY' > "$DBG/tabs.txt"
import re, sys, xml.etree.ElementTree as ET
path, wants = sys.argv[1], sys.argv[2:]
try:
    root = ET.parse(path).getroot()
except Exception:
    sys.exit(1)
found = {}
for n in root.iter('node'):
    t = n.get('text') or ''
    d = n.get('content-desc') or ''
    for w in wants:
        if w not in found and w in (t, d):
            b = [int(v) for v in re.findall(r'-?\d+', n.get('bounds', ''))]
            if len(b) == 4:
                found[w] = ((b[0] + b[2]) // 2, (b[1] + b[3]) // 2)
for w in wants:
    if w in found:
        print(w, found[w][0], found[w][1])
PY
  cat "$DBG/tabs.txt"
}

center_of() { # center_of <label> ; reads $DBG/tabs.txt
  grep -m1 "^$1 " "$DBG/tabs.txt" 2>/dev/null | awk '{print $2, $3}'
}

tap_xy() { # tap_xy <x> <y>
  [ -n "${1:-}" ] && [ -n "${2:-}" ] || return 1
  adb shell input tap "$1" "$2"
}

tap_label() { # tap_label <label> [tries]
  local want="$1" tries="${2:-6}" xy
  for _ in $(seq 1 "$tries"); do
    dump_ui || true
    if xy=$(find_center "$want"); then
      adb shell input tap $xy
      return 0
    fi
    sleep 1
  done
  warn "could not find on screen: $want"
  return 1
}

shot() { # shot <name> -> docs/screenshots/<name>.png
  local name="$1"
  for _ in 1 2 3; do
    adb shell screencap -p /sdcard/shot.png >/dev/null 2>&1 || true
    adb pull /sdcard/shot.png "$OUT/$name.png" >/dev/null 2>&1 || true
    if [ -s "$OUT/$name.png" ] && [ "$(file -b --mime-type "$OUT/$name.png" 2>/dev/null)" = "image/png" ]; then
      log "saved $name.png ($(stat -c%s "$OUT/$name.png") bytes)"
      return 0
    fi
    sleep 1
  done
  warn "failed to save $name.png"
  rm -f "$OUT/$name.png"
  return 1
}

# ---------------------------------------------------------------- install
# APK source: APK_PATH env (if a previous step downloaded it) > AutoScreenTranslate-*.apk in the
# workspace root > the published release asset (public URL, SHA-256 checked against the release).
AST_VERSION="${AST_VERSION:-0.3.0}"
resolve_apk() {
  if [ -n "${APK_PATH:-}" ] && [ -f "${APK_PATH}" ]; then APK="$APK_PATH"; return 0; fi
  local local_apk
  local_apk=$(ls AutoScreenTranslate-*.apk 2>/dev/null | head -1 || true)
  if [ -n "$local_apk" ] && [ -f "$local_apk" ]; then APK="$local_apk"; return 0; fi
  local base="https://github.com/WaraGe/AutoScreenTranslate/releases/download/v$AST_VERSION"
  local name="AutoScreenTranslate-$AST_VERSION.apk"
  mkdir -p apk
  APK="apk/$name"
  log "downloading $base/$name"
  curl -fsSL --retry 3 -o "$APK" "$base/$name" || return 1
  if curl -fsSL --retry 3 -o "$APK.sha256" "$base/$name.sha256"; then
    local want got
    want=$(awk '{print $1}' "$APK.sha256")
    got=$(sha256sum "$APK" | awk '{print $1}')
    if [ "$want" != "$got" ]; then warn "APK sha256 mismatch: $got != $want"; return 1; fi
    log "APK sha256 verified: $got"
  else
    warn "release .sha256 was not available - continuing without verification"
  fi
  [ -s "$APK" ]
}
resolve_apk || { warn "could not obtain the release APK"; exit 1; }
log "installing $APK ($(stat -c%s "$APK") bytes)"
adb install --no-incremental -r "$APK" 2>&1 | tee "$DBG/install.log"
# Read the package list into a file first: grepping a live adb pipe with -q can
# close the pipe early and fail under `set -o pipefail`.
adb shell pm list packages 2>&1 | tr -d '\r' > "$DBG/packages.txt" || true
pkg_found=0
for _ in 1 2 3 4 5; do
  if grep -qx "package:$PKG" "$DBG/packages.txt"; then pkg_found=1; break; fi
  sleep 2
  adb shell pm list packages 2>&1 | tr -d '\r' > "$DBG/packages.txt" || true
done
if [ "$pkg_found" != 1 ]; then
  if grep -q 'Success' "$DBG/install.log"; then
    warn "install reported Success but $PKG was not listed by pm - continuing and logging"
    grep -i 'warage\|translate' "$DBG/packages.txt" > "$DBG/packages-match.txt" || true
  else
    warn "package $PKG is not installed"
    exit 1
  fi
else
  log "package $PKG is installed"
fi

# ---------------------------------------------------------------- permissions
# Grant overlay + accessibility up front so the main tab opens in its "ready" state.
log "granting overlay and accessibility permissions"
adb shell appops set "$PKG" SYSTEM_ALERT_WINDOW allow >/dev/null 2>&1 || true
adb shell settings put secure enabled_accessibility_services "$SERVICE" >/dev/null 2>&1 || true
adb shell settings put secure accessibility_enabled 1 >/dev/null 2>&1 || true
sleep 3

# ---------------------------------------------------------------- launch
launch() {
  adb shell am start -W -n "$PKG/.MainActivity" > "$DBG/start.log" 2>&1 || true
  sleep 5
}

dismiss_obstruction() {
  # A freshly booted launcher sometimes shows an ANR dialog over the app.
  if ui_has "isn't responding" || ui_has "응답하지 않음"; then
    log "dismissing a system dialog"
    adb shell am force-stop com.google.android.apps.nexuslauncher >/dev/null 2>&1 || true
    adb shell am force-stop com.android.launcher3 >/dev/null 2>&1 || true
    adb shell input keyevent KEYCODE_BACK >/dev/null 2>&1 || true
    sleep 2
  fi
}

ready=0
for attempt in 1 2 3; do
  launch
  dump_ui || true
  dismiss_obstruction
  dump_ui || true
  if ui_has "화면 번역"; then ready=1; break; fi
  log "home screen not detected yet (attempt $attempt)"
  sleep 3
done
if [ "$ready" != 1 ]; then
  warn "AutoScreenTranslate main screen did not come to the foreground"
  cp "$DBG/ui.xml" "$DBG/ui-failed-home.xml" 2>/dev/null || true
  adb shell dumpsys window windows 2>/dev/null | grep -E 'mCurrentFocus|mFocusedApp' > "$DBG/focus.txt" || true
  exit 1
fi
cp "$DBG/ui.xml" "$DBG/ui-home.xml"
if ui_has "권한 준비 완료"; then log "ready state shown"; else warn "home does not show the ready state"; fi

# Tab bar labels: 번역 / 쇼핑 / 기록 / 설정
tab_centers 번역 쇼핑 기록 설정
if [ "$(wc -l < "$DBG/tabs.txt")" -lt 4 ]; then
  warn "tab bar labels were not all found in the UI dump; falling back to text search"
fi

# ---------------------------------------------------------------- still captures
shot ast-01-translate

tap_tab() { # tap_tab <label> ; returns non-zero when the label is unknown
  local xy
  xy=$(center_of "$1")
  if [ -n "$xy" ]; then adb shell input tap $xy; return $?; fi
  tap_label "$1"
}

tap_tab 쇼핑 && sleep 1.4
dump_ui || true; ui_has "쇼핑 도구" || warn "쇼핑 heading not found"
cp "$DBG/ui.xml" "$DBG/ui-shopping.xml" 2>/dev/null || true
shot ast-02-shopping

tap_tab 기록 && sleep 1.4
dump_ui || true; ui_has "번역 기록" || warn "번역 기록 heading not found"
cp "$DBG/ui.xml" "$DBG/ui-history.xml" 2>/dev/null || true
shot ast-03-history

tap_tab 설정 && sleep 1.4
dump_ui || true; ui_has "앱 설정" || warn "앱 설정 heading not found"
cp "$DBG/ui.xml" "$DBG/ui-settings.xml" 2>/dev/null || true
shot ast-04-settings

tap_tab 번역 && sleep 1.4

# ---------------------------------------------------------------- tour GIF
# Primary source: real screen recording while the tabs are tapped.
# Fallback: crossfade between the four captured PNGs (still real emulator pixels).
record_tour() {
  command -v ffprobe >/dev/null 2>&1 || { warn "ffprobe missing"; return 1; }
  local xy
  adb shell rm -f /sdcard/tour.mp4 >/dev/null 2>&1 || true
  adb shell screenrecord --bit-rate 4000000 --time-limit 9 /sdcard/tour.mp4 >/dev/null 2>&1 &
  local rec=$!
  sleep 1.0
  xy=$(center_of 쇼핑); [ -n "$xy" ] && adb shell input tap $xy; sleep 1.5
  xy=$(center_of 기록); [ -n "$xy" ] && adb shell input tap $xy; sleep 1.5
  xy=$(center_of 설정); [ -n "$xy" ] && adb shell input tap $xy; sleep 1.5
  xy=$(center_of 번역); [ -n "$xy" ] && adb shell input tap $xy
  wait "$rec" 2>/dev/null || true
  sleep 1
  adb pull /sdcard/tour.mp4 "$DBG/tour.mp4" >/dev/null 2>&1 || true
  local dur
  dur=$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$DBG/tour.mp4" 2>/dev/null | cut -d. -f1)
  log "screenrecord duration: ${dur:-none}s"
  [ -n "$dur" ] && [ "$dur" -ge 4 ] || return 1
  ffmpeg -y -v error -t 7.4 -i "$DBG/tour.mp4" \
    -vf "fps=10,scale=360:-2:flags=lanczos,split[a][b];[a]palettegen=max_colors=128:stats_mode=diff[p];[b][p]paletteuse=dither=bayer:bayer_scale=3:diff_mode=rectangle" \
    -loop 0 "$OUT/ast-tour.gif" || return 1
  [ -s "$OUT/ast-tour.gif" ]
}

crossfade_tour() {
  local imgs=() f
  for f in ast-01-translate ast-02-shopping ast-03-history ast-04-settings; do
    [ -s "$OUT/$f.png" ] && imgs+=("$OUT/$f.png")
  done
  [ "${#imgs[@]}" -ge 2 ] || { warn "not enough PNGs for a GIF"; return 1; }
  local args=() i n=${#imgs[@]}
  for i in "${!imgs[@]}"; do args+=(-loop 1 -t 2.0 -i "${imgs[$i]}"); done
  local fc=""
  for ((i = 0; i < n; i++)); do
    fc+="[$i:v]scale=360:-2:flags=lanczos,fps=12,format=yuv420p,settb=AVTB[v$i];"
  done
  local prev="v0" off last
  for ((i = 1; i < n; i++)); do
    # each clip is 2.0s and every fade is 0.4s: fade starts at 1.6 + (i-1)*1.6s
    off=$(awk -v k="$i" 'BEGIN{printf "%.2f", k * 1.6}')
    if [ "$i" -eq $((n - 1)) ]; then last="out"; else last="x$i"; fi
    fc+="[$prev][v$i]xfade=transition=fade:duration=0.4:offset=$off[$last];"
    prev="x$i"
  done
  fc+="[out]split[s0][s1];[s0]palettegen=max_colors=128[p];[s1][p]paletteuse=dither=bayer:bayer_scale=3"
  ffmpeg -y -v error "${args[@]}" -filter_complex "$fc" -loop 0 "$OUT/ast-tour.gif" || return 1
  [ -s "$OUT/ast-tour.gif" ]
}

gif_source="screenrecord"
if ! record_tour; then
  warn "screenrecord clip unusable - building the tour GIF from the captured PNGs"
  gif_source="crossfade"
  crossfade_tour || warn "failed to build the tour GIF"
fi

if [ -s "$OUT/ast-tour.gif" ]; then
  log "ast-tour.gif ($(stat -c%s "$OUT/ast-tour.gif") bytes, source: $gif_source)"
  # Keep the README GIF light: re-encode smaller when it exceeds 6 MB.
  size=$(stat -c%s "$OUT/ast-tour.gif")
  if [ "$size" -gt 6000000 ]; then
    log "GIF is ${size} bytes - re-encoding at 320px / 8 fps"
    if [ "$gif_source" = "screenrecord" ]; then
      ffmpeg -y -v error -t 7.4 -i "$DBG/tour.mp4" \
        -vf "fps=8,scale=320:-2:flags=lanczos,split[a][b];[a]palettegen=max_colors=96:stats_mode=diff[p];[b][p]paletteuse=dither=bayer:bayer_scale=3:diff_mode=rectangle" \
        -loop 0 "$OUT/ast-tour.gif" || true
    fi
  fi
fi

# ---------------------------------------------------------------- report
log "captured files:"
ls -la "$OUT" | tee "$DBG/files.txt"
adb shell dumpsys window windows 2>/dev/null | grep -E 'mCurrentFocus' > "$DBG/focus.txt" || true
echo "=== capture finished (gif source: $gif_source) ==="
