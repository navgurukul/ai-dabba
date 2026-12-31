#!/usr/bin/env bash
# On a running emulator: installs the check build and the second app, and lets the second app use the first
# (client/src/androidTest). The numbers it measured go to the run's summary. Used by device-tests.yml.
set -euo pipefail
out=check-out; mkdir -p "$out"
app=org.navgurukul.aidabba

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

# Pictures for the store page, at a real phone's size, when the run asks for them.
if [ "${STORE_PICTURES:-false}" = "true" ]; then
  adb shell wm size 1080x1920; adb shell wm density 400
  adb shell settings put global sysui_demo_allowed 1
  adb shell am broadcast -a com.android.systemui.demo -e command enter >/dev/null
  adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 1000 >/dev/null
  adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false >/dev/null
  adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false >/dev/null
  timeout 420 adb shell am instrument -w -r -e pictures yes -e class $app.client.StorePictures \
    $app.client.test/androidx.test.runner.AndroidJUnitRunner | tee "$out/pictures.txt" || true
  adb pull /sdcard/Android/data/$app.client/files/store "$out/"
  grep -qE "^OK \(1 test\)" "$out/pictures.txt" || { echo "::error::The store pictures were not all taken."; exit 1; }
fi
