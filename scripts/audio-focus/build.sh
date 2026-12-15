#!/usr/bin/env bash
# Compile a standalone test application with a disposable signing key.
set -euo pipefail
src="$(cd "$(dirname "$0")" && pwd)"
sdk="$ANDROID_HOME/platforms/android-35/android.jar"
export PATH="$ANDROID_HOME/build-tools/35.0.0:$PATH"
mkdir -p build/focus
target="$(cd build/focus && pwd)"
temp="$(mktemp -d)"
cd "$temp"
javac --release 17 -cp "$sdk" -d . "$src/FocusActivity.java" "$src/PanelTest.java" "$src/CatalogPrivacyTest.java"
d8 --min-api 34 --lib "$sdk" test/cockpit/focus/*.class
aapt package -M "$src/AndroidManifest.xml" -I "$sdk" -F probe.apk
aapt add probe.apk classes.dex
zipalign 4 probe.apk aligned.apk
keytool -genkeypair -alias probe -keyalg RSA -keystore probe.p12 -storepass testonly -validity 1 -dname "CN=Emulator Test"
apksigner sign --ks probe.p12 --ks-pass pass:testonly --out "$target/probe.apk" aligned.apk
apksigner verify "$target/probe.apk"
