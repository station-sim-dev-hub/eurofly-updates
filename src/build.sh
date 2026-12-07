#!/usr/bin/env bash
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
SDK="${ANDROID_SDK:?ANDROID_SDK is required}"
BT="$SDK/build-tools/34.0.0"
AJ="$SDK/platforms/android-35/android.jar"
KS="${KS:?KS keystore path required}"
KS_PASS_FILE="${KS_PASS_FILE:?KS_PASS_FILE required}"
KEY_ALIAS="${KEY_ALIAS:-eurofly}"
OUT="$HERE/build"
rm -rf "$OUT" && mkdir -p "$OUT/classes" "$OUT/dex" "$HERE/gen"
"$BT/aapt2" compile --dir "$HERE/res" -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$AJ" --manifest "$HERE/AndroidManifest.xml" --java "$HERE/gen" --min-sdk-version 21 --target-sdk-version 35 "$OUT/res.zip"
javac -encoding UTF-8 -source 8 -target 8 -nowarn -classpath "$AJ" -d "$OUT/classes" $(find "$HERE/src" "$HERE/gen" -name '*.java')
"$BT/d8" --lib "$AJ" --min-api 21 --release --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q -X ../unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
"$BT/apksigner" sign --ks "$KS" --ks-key-alias "$KEY_ALIAS" --ks-pass "file:$KS_PASS_FILE" --out "$OUT/EuroflyAR.apk" "$OUT/aligned.apk"
"$BT/apksigner" verify --print-certs "$OUT/EuroflyAR.apk"
sha256sum "$OUT/EuroflyAR.apk"
