#!/usr/bin/env bash
# GitHub-hosted Linux runner. Keep the runner's installed SDK when available.
set -euo pipefail
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-"$RUNNER_TEMP/android-sdk"}}
tools="$sdk/cmdline-tools/latest/bin"
if [[ ! -x "$tools/sdkmanager" ]]; then
    archive="$RUNNER_TEMP/android-commandline.zip"
    curl --fail --location --retry 3 https://dl.google.com/android/repository/commandlinetools-linux-13114758_latest.zip -o "$archive"
    # Checksum published in Google's Android SDK repository manifest.
    echo "5fdcc763663eefb86a5b8879697aa6088b041e70  $archive" | sha1sum -c -
    temp=$(mktemp -d)
    unzip -q "$archive" -d "$temp"
    mkdir -p "$sdk/cmdline-tools"
    mv "$temp/cmdline-tools" "$sdk/cmdline-tools/latest"
fi
echo "ANDROID_HOME=$sdk" >> "$GITHUB_ENV"
echo "ANDROID_SDK_ROOT=$sdk" >> "$GITHUB_ENV"
printf '%s\n' "$tools" "$sdk/platform-tools" "$sdk/emulator" >> "$GITHUB_PATH"
"$tools/sdkmanager" --sdk_root="$sdk" --version
