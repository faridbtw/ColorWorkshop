#!/usr/bin/env bash
set -euo pipefail

project="$(cd "$(dirname "$0")" && pwd)"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
: "${sdk:?Set ANDROID_HOME or ANDROID_SDK_ROOT to your Android SDK}"
tools="$sdk/build-tools/${ANDROID_BUILD_TOOLS:-36.0.0}"
android="$sdk/platforms/${ANDROID_PLATFORM:-android-37.0}/android.jar"
if [[ -n "${JAVA_HOME:-}" ]]; then
    export PATH="$JAVA_HOME/bin:$PATH"
fi
output="${1:-$project/build/ColorWorkshop-unsigned.apk}"
if [[ -n "${COLORWORKSHOP_KEYSTORE:-}" ]]; then
    : "${COLORWORKSHOP_STOREPASS_FILE:?Provide a file containing the keystore password}"
    output="${1:-$project/build/ColorWorkshop.apk}"
fi

work="$(mktemp -d "${TMPDIR:-/tmp}/colorworkshop-build.XXXXXX")"
trap 'rm -rf -- "$work"' EXIT
mkdir "$work/classes" "$work/bridge-classes" "$work/dex" "$work/assets"
cp "$project/assets/noto-emoji-OFL.txt" "$work/assets/"
javac --release 17 -cp "$android" -d "$work/bridge-classes" \
    "$project/bridge/local/farid/emojiworkshop/ApplyWallpaper.java"
"$tools/d8" --lib "$android" --min-api 36 --output "$work/assets/wallpaper-bridge.jar" \
    "$work/bridge-classes/local/farid/emojiworkshop/ApplyWallpaper.class"
javac --release 17 -cp "$android" -d "$work/classes" "$project/src/local/farid/emojiworkshop/"*.java
"$tools/d8" --lib "$android" --min-api 36 --output "$work/dex" "$work/classes/local/farid/emojiworkshop/"*.class
"$tools/aapt" package -f -M "$project/AndroidManifest.xml" -S "$project/res" \
    -A "$work/assets" -I "$android" -F "$work/base.apk"
(cd "$work/dex" && "$tools/aapt" add "$work/base.apk" classes.dex)
"$tools/zipalign" -f 4 "$work/base.apk" "$work/aligned.apk"
mkdir -p "$(dirname "$output")"
if [[ -n "${COLORWORKSHOP_KEYSTORE:-}" ]]; then
    "$tools/apksigner" sign --ks "$COLORWORKSHOP_KEYSTORE" \
        --ks-key-alias "${COLORWORKSHOP_KEY_ALIAS:-emoji-workshop}" \
        --ks-pass "file:$COLORWORKSHOP_STOREPASS_FILE" --out "$output" "$work/aligned.apk"
    "$tools/apksigner" verify --min-sdk-version 36 "$output"
else
    cp "$work/aligned.apk" "$output"
fi
printf '%s\n' "$output"
