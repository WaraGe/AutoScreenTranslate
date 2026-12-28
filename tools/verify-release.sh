#!/usr/bin/env bash
set -euo pipefail
tools="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?}}/build-tools/35.0.0"
cert=$("$tools/apksigner" verify --verbose --print-certs "$1" | awk '/^Signer #[0-9]+ certificate SHA-256 digest:/ {print $NF}')
[[ "$cert" == '76822943f6c61c19bb0e6e0e657f924f86fb20b51681de451a116115f5fa58f6' ]] || { echo 'Wrong release certificate'; exit 1; }
"$tools/aapt" dump badging "$1" > "$1.badging"
grep -F "package: name='io.github.warage.autoscreentranslate' versionCode='$(sed -n 's/.*android:versionCode="\([0-9]*\)".*/\1/p' AndroidManifest.xml)' versionName='${VERSION:?}'" "$1.badging"
echo "Verified release certificate $cert"
