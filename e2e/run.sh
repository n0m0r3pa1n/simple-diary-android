#!/bin/bash
# Builds the app as it is released, installs it with the tests on one device and runs them.
# Usage: e2e/run.sh [device] [TestClass[#method]]
# With PART=0/3 it runs the first of three parts of all tests.
set -euo pipefail
cd "$(dirname "$0")/.."
adb=${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb
device=${1:-$("$adb" devices | awk 'NR>1 && $2=="device" {print $1; exit}')}
on() { "$adb" -s "$device" "$@"; }
# With DIARY_BUILT=1 it takes what is built already, so that several devices can go at once.
[ -n "${DIARY_BUILT:-}" ] || ./gradlew -q :app:assembleE2eRelease :e2e:tests:assembleE2eRelease
app=$(ls app/build/outputs/apk/e2e/release/*.apk); tests=$(ls e2e/tests/build/outputs/apk/e2e/release/*.apk)
on shell rm -f "/sdcard/Download/e2e-*" || true
on uninstall com.nmp90.mysimplediary.e2e >/dev/null 2>&1 || true
on install -r "$app" >/dev/null; on install -r -t "$tests" >/dev/null; on push "$app" /data/local/tmp/diary-new.apk >/dev/null
only=${2:+-e class com.nmp90.mysimplediary.e2e.$2}
part=${PART:+-e numShards ${PART#*/} -e shardIndex ${PART%/*}}
out=$(on shell am instrument -w $only $part com.nmp90.mysimplediary.e2e.tests/androidx.test.runner.AndroidJUnitRunner); echo "$out"
if ! grep -q '^OK (' <<<"$out"; then
  # What the phone showed when a test failed: pictures, the words on screen and the system's log.
  seen=e2e/tests/build/reports/seen; mkdir -p "$seen"; echo "$out" > "$seen/result.txt"
  for f in $(on shell ls /sdcard/Download 2>/dev/null | tr -d '\r' | grep '^e2e-' || true); do on pull "/sdcard/Download/$f" "$seen/" >/dev/null || true; done
  on logcat -d -t 4000 > "$seen/logcat.txt" || true
  exit 1
fi
