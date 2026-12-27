#!/usr/bin/env bash
set -euo pipefail
export PATH="$ANDROID_HOME/platform-tools:$PATH"
pkg=com.lovissimi.widgets
before="$RUNNER_TEMP/lovi-before/app/build/outputs/apk"
after=app/build/outputs/apk
report(){ adb logcat -d -s 'AndroidRuntime:V' 'chromium:E' '*:S' | tail -160 || true; }
trap report ERR
adb shell input keyevent 82
adb install -r "$before/debug/app-debug.apk"
adb install -r "$before/androidTest/debug/app-debug-androidTest.apk"
adb shell am instrument -w -e class com.lovissimi.widgets.WorkspaceStartupTest "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee /tmp/lovi-before-test.txt
grep -q 'OK (1 test)' /tmp/lovi-before-test.txt
# Test an actual version upgrade, preserving data. Never clear or uninstall the target.
adb shell am force-stop "$pkg"
adb install -r "$after/debug/app-debug.apk"
adb install -r "$after/androidTest/debug/app-debug-androidTest.apk"
adb shell am instrument -w -e class com.lovissimi.widgets.WorkspaceRecoveryTest "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee /tmp/lovi-recovery-test.txt
grep -q 'OK (1 test)' /tmp/lovi-recovery-test.txt
echo 'PASS: actual build-27 to build-28 replacement; linked lists and encrypted preferences retained; restored UI launched'
