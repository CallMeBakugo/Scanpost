#!/usr/bin/env bash
set -eu -o pipefail
cd "$(dirname "$0")"
: "${ANDROID_JAR:?Specify the platform android.jar}"
: "${BUILD_TOOLS:?Specify the Android build-tools directory}"
unsigned=false
if [[ ${1:-} == --unsigned ]]; then
    unsigned=true
    shift
else
    : "${SCANPOST_KEYSTORE:?Specify your private signing keystore}"
    : "${SCANPOST_SIGN_PASS:?Specify the signing password}"
fi
if "$unsigned"; then
    dest=${1:-DigitalReceipts-unsigned.apk}
else
    dest=${1:-DigitalReceipts.apk}
fi
tmp=$(mktemp -d)
trap 'rm -rf -- "$tmp"' EXIT
mkdir -p "$tmp/classes" "$tmp/dex"
javac --release 17 -classpath "$ANDROID_JAR" -d "$tmp/classes" src/app/scanpost/*.java
jar cf "$tmp/app.jar" -C "$tmp/classes" .
"$BUILD_TOOLS/d8" --release --min-api 33 --lib "$ANDROID_JAR" --output "$tmp/dex" "$tmp/app.jar"
"$BUILD_TOOLS/aapt2" compile --dir res -o "$tmp/res.zip"
"$BUILD_TOOLS/aapt2" link -I "$ANDROID_JAR" --manifest AndroidManifest.xml --min-sdk-version 33 --target-sdk-version 36 -o "$tmp/base.apk" "$tmp/res.zip"
(cd "$tmp/dex" && zip -q "$tmp/base.apk" classes.dex)
"$BUILD_TOOLS/zipalign" -f 4 "$tmp/base.apk" "$tmp/aligned.apk"
if "$unsigned"; then
    install -m 644 "$tmp/aligned.apk" "$dest"
    exit 0
fi
"$BUILD_TOOLS/apksigner" sign --ks "$SCANPOST_KEYSTORE" --ks-pass env:SCANPOST_SIGN_PASS --out "$dest" "$tmp/aligned.apk"
"$BUILD_TOOLS/apksigner" verify "$dest"
