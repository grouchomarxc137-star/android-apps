#!/usr/bin/env bash
set -euo pipefail
export PATH="$ANDROID_HOME/platform-tools:$PATH"
pkg=com.lovissimi.widgets
before="$RUNNER_TEMP/lovi-before/app/build/outputs/apk"
recovery="$RUNNER_TEMP/lovi-recovery/app/build/outputs/apk"
after=app/build/outputs/apk
report(){ adb logcat -d -s 'AndroidRuntime:V' 'chromium:E' 'AppWidgetServiceImpl:V' 'LoviWidgetTest:V' '*:S' | tail -180 || true; }
trap report ERR
test_class(){
 adb shell am instrument -w -e class "com.lovissimi.widgets.$1" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee /tmp/lovi-test.txt
 grep -q 'OK (1 test)' /tmp/lovi-test.txt
}
install_pair(){
 adb install -r "$1/debug/app-debug.apk"
 # Test APK itself has no user data. Allow downgrade of test-only package when transitioning versions.
 adb install -r -d "$1/androidTest/debug/app-debug-androidTest.apk"
}
adb shell input keyevent 82
install_pair "$before"
test_class WorkspaceStartupTest
adb shell am force-stop "$pkg"
install_pair "$recovery"
test_class WorkspaceRecoveryTest
adb shell am force-stop "$pkg"
install_pair "$after"
# This verifies real existing data without reseeding after update.
test_class WorkspaceRecoveryTest
echo 'PASS: build 28 to 31 in-place upgrade with existing linked data'
test_class WorkspaceRebuildTest
adb shell cmd appwidget grantbind --user 0 --package "$pkg" || true
test_class WidgetRebuildTest
adb logcat -d -s 'LoviWidgetTest:V' '*:S' | tail -20
