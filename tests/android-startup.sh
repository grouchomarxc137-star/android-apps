#!/usr/bin/env bash
# Launch actual Android/WebView, not only a mocked browser bridge.
set -euo pipefail
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
image='system-images;android-35;google_apis;x86_64'
if [[ ! -d "$ANDROID_HOME/system-images/android-35/google_apis/x86_64" ]]; then
  sdkmanager "$image" </dev/null
fi
test -e /dev/kvm
sudo chmod a+rw /dev/kvm
echo no | avdmanager create avd --force --name lovi-startup --package "$image"
emulator -avd lovi-startup -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 2048 > "$RUNNER_TEMP/lovi-emulator.log" 2>&1 &
emu=$!
trap 'adb emu kill >/dev/null 2>&1 || kill "$emu" >/dev/null 2>&1 || true' EXIT
timeout 240 adb wait-for-device
for i in {1..120}; do
  [[ "$(adb shell getprop sys.boot_completed | tr -d '\r')" == 1 ]] && break
  sleep 2
done
[[ "$(adb shell getprop sys.boot_completed | tr -d '\r')" == 1 ]]
adb shell input keyevent 82
apk=app/build/outputs/apk/debug/app-debug.apk
pkg=com.lovissimi.widgets
adb install -r "$apk"
launch() {
  adb shell am force-stop "$pkg"
  adb logcat -c
  adb shell am start -W -n "$pkg/.WorkspaceActivity" | tee /tmp/lovi-launch.txt
  grep -q 'Status: ok' /tmp/lovi-launch.txt
  for i in {1..30}; do
    if adb logcat -d -s 'LoviStartup:I' '*:S' | grep -q 'Workspace ready'; then
      adb shell pidof "$pkg"
      adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity' | grep -q "$pkg/.WorkspaceActivity"
      return 0
    fi
    sleep 1
  done
  adb logcat -d -s 'LoviStartup:V' 'AndroidRuntime:E' 'chromium:E' '*:S'
  return 1
}
launch
# Preserve a real local data directory across a replacement install.
adb shell run-as "$pkg" test -f shared_prefs/lovi_workspace_v2.xml
adb install -r "$apk"
launch
adb shell run-as "$pkg" test -f shared_prefs/lovi_workspace_v2.xml
echo 'PASS: actual Android cold startup and launch after an in-place replacement'
