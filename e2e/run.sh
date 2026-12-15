#!/bin/bash
# Builds the app as it is released, installs it with the tests on one device and runs them.
# Usage: e2e/run.sh [device] [TestClass[#method]]
set -euo pipefail
cd "$(dirname "$0")/.."
adb=${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb
device=${1:-$("$adb" devices | awk 'NR>1 && $2=="device" {print $1; exit}')}
on() { "$adb" -s "$device" "$@"; }
./gradlew -q :app:assembleE2eRelease :e2e:tests:assembleE2eRelease
app=$(ls app/build/outputs/apk/e2e/release/*.apk); tests=$(ls e2e/tests/build/outputs/apk/e2e/release/*.apk)
on uninstall com.nmp90.mysimplediary.e2e >/dev/null 2>&1 || true
on install -r "$app" >/dev/null; on install -r -t "$tests" >/dev/null; on push "$app" /data/local/tmp/diary-new.apk >/dev/null
only=${2:+-e class com.nmp90.mysimplediary.e2e.$2}
out=$(on shell am instrument -w $only com.nmp90.mysimplediary.e2e.tests/androidx.test.runner.AndroidJUnitRunner); echo "$out"
grep -q '^OK (' <<<"$out"
