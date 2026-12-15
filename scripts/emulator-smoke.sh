#!/usr/bin/env bash
# Use a fresh, disposable API 35 AVD. Never touch a connected physical phone.
set -euo pipefail
trap 'echo "::error::Smoke check failed on line $LINENO"' ERR
: "${ANDROID_SERIAL:?Choose one disposable emulator, e.g. emulator-5554}"
[[ "$ANDROID_SERIAL" =~ ^emulator-[0-9]+$ ]]
[[ "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]]
[[ "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" == 35 ]]
apk=${1:?Supply signed release APK}
previous=${2:-}
package=sk.cockpit
out=$(mktemp -d)
if [[ "${GITHUB_ACTIONS:-}" == true ]]; then out=build/avd; mkdir -p "$out"; fi
echo "Temporary smoke test files: $out"
if adb shell pm path "$package" | grep -q '^package:'; then
    echo "Use a clean AVD, Cockpit is already installed." >&2
    exit 1
fi
if [[ -n "$previous" ]]; then
    adb install --no-incremental "$previous"
    adb shell dumpsys package "$package" >"$out/before.txt"
else
    adb install --no-incremental "$apk"
fi
adb shell am start -W -n "$package/.Dashboard"
adb exec-out screencap -p >"$out/first.png"
adb shell pm grant "$package" android.permission.READ_MEDIA_AUDIO
for sample in 440.mp3 660.mp3 770.flac 880.m4a; do
    note=${sample%.*}
    file="Cockpit-$sample"
    ffmpeg -loglevel error -f lavfi -i "sine=frequency=$note:duration=90" -filter:a volume=0.15 \
        -metadata title="Cockpit $note" -metadata album="Cockpit demo" -metadata artist="Test" "$out/$file"
    ffprobe -v error -select_streams a:0 -show_entries stream=codec_name -of csv=p=0 "$out/$file" | grep -Fx "$(case "$sample" in
        *.m4a) echo aac ;;
        *) echo "${sample##*.}" ;;
    esac)"
    adb push "$out/$file" "/sdcard/Music/$file"
    adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file:///sdcard/Music/$file"
done
for attempt in {1..30}; do
    songs=$(adb shell content query --uri content://media/external/audio/media --projection title:is_music)
    if [[ $(grep -Ec 'Cockpit (440|660|770|880).*is_music=1' <<<"$songs") == 4 ]]; then break; fi
    sleep 2
done
for note in 440 660 770 880; do
    grep "Cockpit $note.*is_music=1" <<<"$songs"
done
if [[ -n "$previous" ]]; then
    adb install --no-incremental -r "$apk"
    adb shell dumpsys package "$package" >"$out/package.txt"
    grep 'READ_MEDIA_AUDIO: granted=true' "$out/package.txt"
fi
adb shell am start -W -S -n "$package/.Dashboard"
adb shell dumpsys package "$package" >"$out/version.txt"
grep 'versionName=' "$out/version.txt"
for attempt in {1..30}; do
    adb shell dumpsys media_session >"$out/session.txt"
    if grep -q 'sk.cockpit' "$out/session.txt"; then break; fi
    sleep 2
done
grep -q 'sk.cockpit' "$out/session.txt"
adb shell dumpsys activity activities >"$out/activity.txt"
grep -E 'ResumedActivity.*sk.cockpit|topResumedActivity.*sk.cockpit' "$out/activity.txt"
adb exec-out screencap -p >"$out/installed.png"
echo "Cockpit activity and session detected."
CHECK_OUTPUT="$out" python3 scripts/playback-check.py
