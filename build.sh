#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# AutoScreenTranslate build without Gradle:
#   fetch ML Kit AARs -> merge manifests/resources -> aapt2 -> javac -> d8
#   -> zipalign -> apksigner (fixed release certificate)
# Requires: JDK 17, Android SDK platform 35 + build-tools 35.0.0,
# python3 + Pillow (icon generation; icons are text source, not committed PNGs).
# Env: ANDROID_HOME (required), JAVA_HOME (optional), VERSION (default 0.3.2)
set -euo pipefail
cd "$(dirname "$0")"

VERSION="${VERSION:-0.3.2}"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Set ANDROID_HOME}}"
TOOLS="$SDK/build-tools/35.0.0"
ANDROID_JAR="$SDK/platforms/android-35/android.jar"
JAVAC="${JAVA_HOME:+$JAVA_HOME/bin/}javac"
[ -n "${JAVA_HOME:-}" ] && export PATH="$JAVA_HOME/bin:$PATH"
KEYTOOL="${JAVA_HOME:+$JAVA_HOME/bin/}keytool"
WORK="build"
DEPS=".deps-cache"
OUT="AutoScreenTranslate-${VERSION}.apk"

rm -rf "$WORK"
mkdir -p "$WORK"/{classes,dex,gen,libs,assets,merged-res}

# Run request ordering checks before downloading dependencies.
"$JAVAC" -encoding UTF-8 --release 8 -d "$WORK/tests" \
    src/io/github/warage/autoscreentranslate/ReadingMode.java src/io/github/warage/autoscreentranslate/QuickTerms.java tests/ReadingModeTest.java \
    src/io/github/warage/autoscreentranslate/CaptureQueue.java src/io/github/warage/autoscreentranslate/TranslationDispatch.java tests/CaptureQueueTest.java \
    src/io/github/warage/autoscreentranslate/ShopSettings.java tests/ShopSettingsTest.java \
    src/io/github/warage/autoscreentranslate/ShoppingTools.java tests/ShoppingToolsTest.java \
    src/io/github/warage/autoscreentranslate/UpdateRelease.java \
    src/io/github/warage/autoscreentranslate/UpdateSchedule.java tests/UpdateScheduleTest.java \
    src/io/github/warage/autoscreentranslate/ModelRefresh.java tests/ModelRefreshTest.java \
    src/io/github/warage/autoscreentranslate/SpeechSession.java tests/SpeechSessionTest.java \
    src/io/github/warage/autoscreentranslate/LauncherIcons.java tests/LauncherIconsTest.java \
    src/io/github/warage/autoscreentranslate/DockPosition.java tests/DockPositionTest.java
java -ea -cp "$WORK/tests" io.github.warage.autoscreentranslate.ReadingModeTest
java -ea -cp "$WORK/tests" io.github.warage.autoscreentranslate.ShoppingToolsTest
java -ea -cp "$WORK/tests" io.github.warage.autoscreentranslate.UpdateScheduleTest
java -ea -cp "$WORK/tests" io.github.warage.autoscreentranslate.ModelRefreshTest
java -ea -cp "$WORK/tests" io.github.warage.autoscreentranslate.SpeechSessionTest
java -ea -cp "$WORK/tests" io.github.warage.autoscreentranslate.DockPositionTest
java -ea -cp "$WORK/tests" io.github.warage.autoscreentranslate.LauncherIconsTest
java -ea -cp "$WORK/tests" io.github.warage.autoscreentranslate.CaptureQueueTest
java -ea -cp "$WORK/tests" io.github.warage.autoscreentranslate.ShopSettingsTest

# Launcher icons are generated from text source (no binary PNGs in git).
python3 tools/generate_icons.py

python3 tools/fetch_deps.py "$DEPS"

# Unpack AARs: classes.jar, res/, AndroidManifest.xml, jni/, assets/
python3 - "$DEPS" "$WORK" <<'PY'
import json, os, shutil, sys, zipfile
deps_dir, work = sys.argv[1], sys.argv[2]
deps = json.load(open(os.path.join(deps_dir, "deps.json")))
for d in deps:
    path = os.path.join(deps_dir, d["file"])
    name = d["file"].rsplit(".", 1)[0]
    if d["file"].endswith(".jar"):
        shutil.copy(path, os.path.join(work, "libs", d["file"]))
        continue
    with zipfile.ZipFile(path) as z:
        for info in z.infolist():
            n = info.filename
            if n == "classes.jar":
                open(os.path.join(work, "libs", name + ".jar"), "wb").write(z.read(n))
            elif n.startswith("libs/") and n.endswith(".jar"):
                open(os.path.join(work, "libs", name + "-" + os.path.basename(n)), "wb").write(z.read(n))
            elif n == "AndroidManifest.xml":
                dest = os.path.join(work, "merged-res", name)
                os.makedirs(dest, exist_ok=True)
                open(os.path.join(dest, "AndroidManifest.xml"), "wb").write(z.read(n))
            elif n.startswith("res/") and not n.endswith("/"):
                dest = os.path.join(work, "merged-res", name, n)
                os.makedirs(os.path.dirname(dest), exist_ok=True)
                open(dest, "wb").write(z.read(n))
            elif n.startswith("jni/") and n.endswith(".so"):
                dest = os.path.join(work, "native", n[4:])
                os.makedirs(os.path.dirname(dest), exist_ok=True)
                open(dest, "wb").write(z.read(n))
            elif n.startswith("assets/") and not n.endswith("/"):
                dest = os.path.join(work, "assets", n[7:])
                os.makedirs(os.path.dirname(dest), exist_ok=True)
                open(dest, "wb").write(z.read(n))
print("AARs unpacked")
PY

LIB_MANIFESTS=$(find "$WORK/merged-res" -name AndroidManifest.xml | sort)
EXTRA_PKGS=$(python3 tools/merge_manifest.py AndroidManifest.xml "$WORK/AndroidManifest.xml" $LIB_MANIFESTS)

# Compile resources (app + libraries), then link.
RES_ZIPS=()
"$TOOLS/aapt2" compile --dir res -o "$WORK/res-app.zip"
RES_ZIPS+=("$WORK/res-app.zip")
for d in "$WORK"/merged-res/*/res; do
    [ -d "$d" ] || continue
    zip="$WORK/res-$(basename "$(dirname "$d")").zip"
    "$TOOLS/aapt2" compile --dir "$d" -o "$zip" 2>/dev/null || continue
    RES_ZIPS+=("$zip")
done
# Library assets (ML Kit models metadata etc.) ride along via -A.
"$TOOLS/aapt2" link -I "$ANDROID_JAR" \
    --manifest "$WORK/AndroidManifest.xml" \
    --java "$WORK/gen" \
    --extra-packages "$EXTRA_PKGS" \
    --auto-add-overlay \
    -A "$WORK/assets" \
    -o "$WORK/base.apk" \
    "${RES_ZIPS[@]}"

CP="$ANDROID_JAR:$(find "$WORK/libs" -name '*.jar' | sort | tr '\n' ':')"
find src "$WORK/gen" -name '*.java' > "$WORK/sources.txt"
"$JAVAC" -encoding UTF-8 --release 8 -cp "$CP" -d "$WORK/classes" @"$WORK/sources.txt"

# shellcheck disable=SC2046
"$TOOLS/d8" --min-api 30 --lib "$ANDROID_JAR" --output "$WORK/dex" \
    $(find "$WORK/classes" -name '*.class') $(find "$WORK/libs" -name '*.jar')

ABIS="${ABIS:-arm64-v8a armeabi-v7a}"
python3 - "$WORK/base.apk" "$WORK/dex" "$WORK/native" "$ABIS" <<'PY'
import os, sys, zipfile
apk, dex_dir, native_dir = sys.argv[1], sys.argv[2], sys.argv[3]
abis = set(sys.argv[4].split())
with zipfile.ZipFile(apk, "a", zipfile.ZIP_DEFLATED) as z:
    for f in sorted(os.listdir(dex_dir)):
        if f.endswith(".dex"):
            z.write(os.path.join(dex_dir, f), f)
    if os.path.isdir(native_dir):
        for root, _, files in os.walk(native_dir):
            for f in files:
                full = os.path.join(root, f)
                rel = os.path.relpath(full, native_dir)
                if rel.split(os.sep)[0] not in abis:
                    continue
                arc = "lib/" + rel
                z.write(full, arc, compress_type=zipfile.ZIP_STORED)
print("dex + native libs added")
PY

"$TOOLS/zipalign" -f -p 4 "$WORK/base.apk" "$WORK/aligned.apk"

# Test builds are explicitly separated from distributable builds.
if [[ "${AST_TEST_ONLY:-0}" == 1 ]]; then
    OUT="AutoScreenTranslate-${VERSION}-test.apk"
    "$KEYTOOL" -genkeypair -keystore "$WORK/debug.keystore" -storepass android -keypass android \
        -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
    "$TOOLS/apksigner" sign --ks "$WORK/debug.keystore" --ks-pass pass:android \
        --key-pass pass:android --out "$OUT" "$WORK/aligned.apk"
else
    : "${KEYSTORE:?Provide the existing private PKCS12 path outside build/}"
    : "${AST_PASSWORD:?Set signing password}"
    "$TOOLS/apksigner" sign --ks "$KEYSTORE" --ks-key-alias autoscreentranslate \
        --ks-pass env:AST_PASSWORD --key-pass env:AST_PASSWORD --out "$WORK/release.apk" "$WORK/aligned.apk"
    VERSION="$VERSION" bash tools/verify-release.sh "$WORK/release.apk"
    mv "$WORK/release.apk" "$OUT"
fi

sha256sum "$OUT" | tee "$OUT.sha256"
"$TOOLS/aapt" dump badging "$OUT" | sed -n '1,5p'
ls -lh "$OUT"
