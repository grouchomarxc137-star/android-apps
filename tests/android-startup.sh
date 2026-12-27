#!/usr/bin/env bash
set -euo pipefail
export PATH="$ANDROID_HOME/platform-tools:$PATH"
pkg=com.lovissimi.widgets
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e class com.lovissimi.widgets.WorkspaceRebuildTest "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee /tmp/lovi-rebuild-test.txt
grep -q 'OK (1 test)' /tmp/lovi-rebuild-test.txt
if [[ "$GITHUB_REF_NAME" == "lovi-rebuild-widgets" ]]; then
  adb shell cmd appwidget grantbind --package "$pkg" --user 0
  adb shell am instrument -w -e class com.lovissimi.widgets.WidgetRebuildTest "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee /tmp/lovi-widget-test.txt
  grep -q 'OK (1 test)' /tmp/lovi-widget-test.txt
fi
