#!/usr/bin/env bash
# Resolve the test runtime before starting Robolectric so transient errors are retryable.
set -euo pipefail
version=15-robolectric-12650502-i7
file="android-all-instrumented-$version.jar"
dir="$RUNNER_TEMP/robolectric"
mkdir -p "$dir"
cd "$dir"
for repo in https://repo.maven.apache.org/maven2 https://maven-central.storage-download.googleapis.com/maven2; do
    if curl --fail --location --retry 2 --retry-max-time 30 --max-time 100 \
        "$repo/org/robolectric/android-all-instrumented/$version/$file" -o "$file" &&
        echo "33c2d7cc4186d4605269d5d411fa1818972c5b30a9f70bfbbd3d430b076af52f  $file" | sha256sum --check; then
        echo "ROBOLECTRIC_SDK_DIR=$dir" >> "$GITHUB_ENV"
        exit 0
    fi
done
exit 1
