#!/usr/bin/env bash
# The emulator runner boots Android. This script exercises the actual installed APK.
set -euo pipefail
export PATH="$ANDROID_HOME/platform-tools:$PATH"
apk=app/build/outputs/apk/debug/app-debug.apk
pkg=com.lovissimi.widgets
dump_log(){ adb logcat -d -s 'LoviStartup:V' 'AndroidRuntime:V' 'chromium:E' 'ActivityTaskManager:W' '*:S' | tail -250 || true; }
trap 'dump_log' ERR
adb shell input keyevent 82
adb install -r "$apk"
launch() {
  adb shell am force-stop "$pkg"
  adb logcat -c
  adb shell am start -W -n "$pkg/.WorkspaceActivity" | tee /tmp/lovi-launch.txt
  grep -q 'Status: ok' /tmp/lovi-launch.txt
  for i in {1..30}; do
    if adb logcat -d -s 'LoviStartup:I' '*:S' | grep -q 'Workspace ready'; then
      adb shell pidof "$pkg"
      adb shell dumpsys activity activities > /tmp/lovi-activities.txt
      grep -E 'mResumedActivity|topResumedActivity' /tmp/lovi-activities.txt | grep -q "$pkg/.WorkspaceActivity"
      sleep 12
      adb shell pidof "$pkg"
      if adb logcat -d -s 'AndroidRuntime:E' '*:S' | grep -q "Process: $pkg"; then dump_log; return 1; fi
      return 0
    fi
    sleep 1
  done
  dump_log
  return 1
}
launch
adb shell run-as "$pkg" test -f shared_prefs/lovi_workspace_v2.xml
adb install -r "$apk"
launch
adb shell run-as "$pkg" test -f shared_prefs/lovi_workspace_v2.xml
echo 'PASS: actual Android cold startup and launch after an in-place replacement'
