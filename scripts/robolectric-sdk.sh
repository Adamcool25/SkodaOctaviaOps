#!/usr/bin/env bash
# Resolve the test runtime before starting Robolectric so transient errors are retryable.
set -euo pipefail
# The music app tests use Robolectric 4.14.1. androidx.car.app:app-testing 1.8.0 raises
# the ONO module to 4.16.1, which needs a newer Android runtime.
dir="$RUNNER_TEMP/robolectric"
mkdir -p "$dir"
cd "$dir"
fetch() {
    local version=$1 sum=$2
    local file="android-all-instrumented-$version.jar"
    for repo in https://repo.maven.apache.org/maven2 https://maven-central.storage-download.googleapis.com/maven2; do
        if curl --fail --location --retry 2 --retry-max-time 60 --max-time 200 \
            "$repo/org/robolectric/android-all-instrumented/$version/$file" -o "$file" &&
            echo "$sum  $file" | sha256sum --check; then
            return 0
        fi
    done
    return 1
}
fetch 15-robolectric-12650502-i7 33c2d7cc4186d4605269d5d411fa1818972c5b30a9f70bfbbd3d430b076af52f
fetch 15-robolectric-13954326-i7 06c4c8602d6db7486266a982bc55834ed6dfebd62a0b88daca204139ecf142cb
echo "ROBOLECTRIC_SDK_DIR=$dir" >> "$GITHUB_ENV"
