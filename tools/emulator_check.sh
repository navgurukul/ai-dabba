#!/usr/bin/env bash
# On a running emulator: installs the check build and the second app, and lets the second app use the first
# (client/src/androidTest). The numbers it measured go to the run's summary. Used by device-tests.yml.
set -euo pipefail
out=check-out; mkdir -p "$out"
app=org.navgurukul.aidabba
python3 -m http.server 8000 --directory packs >"$out/server.txt" 2>&1 &
server=$!
trap 'kill $server 2>/dev/null || true' EXIT

adb wait-for-device
adb install -r app/build/outputs/apk/check/app-check.apk
adb install -r -g client/build/outputs/apk/debug/client-debug.apk
adb install -r -g client/build/outputs/apk/androidTest/debug/client-debug-androidTest.apk
adb logcat -G 8M; adb logcat -c

set +e
timeout 1500 adb shell am instrument -w -r $app.client.test/androidx.test.runner.AndroidJUnitRunner | tee "$out/tests.txt"
set -e
adb logcat -d >"$out/logcat.txt" || true
adb pull /sdcard/Android/data/$app.client/files/screens "$out/" >/dev/null 2>&1 || true

{
  echo "### Another app, on an Android 14 emulator"
  grep -oE "AiDabbaCheck: .*" "$out/logcat.txt" | sed 's/^AiDabbaCheck: /- /'
} | tee -a "${GITHUB_STEP_SUMMARY:-/dev/null}"

grep -qE "^OK \([1-9][0-9]* tests?\)" "$out/tests.txt" || {
  echo "::error::The second app's tests did not pass."
  grep -B2 -A25 -E "FATAL EXCEPTION|Fatal signal|VoiceService|ListenService|ModelStore" "$out/logcat.txt" | head -120
  exit 1
}
