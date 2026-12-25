# Lovi Pods 1.1.0 — Samsung AirPods companion

Independent, root-free GPL-3.0-or-later fork of [LibrePods](https://github.com/librepods-org/librepods).
Upstream snapshot: 89356c08cea3db0b6b54792d9329d09a87cc85fa (16 October 2026).
Modified 18 December 2026. Copyright of the original project remains with the LibrePods contributors.

## Target and compatibility
For a Samsung Galaxy S25 running Android 17 / One UI 9 and AirPods 4 with ANC.
The upstream `RootlessSupport.kt` accepts Android SDK >= 37. Earlier Samsung firmware is not declared supported.
The `AirPods4ANC` definition identifies hardware A3056, A3055, A3057, and declares listening mode,
Conversation Awareness, head gestures, Adaptive Audio, sleep detection, adaptive volume and stem configuration.
This is source evidence, not proof on a specific device. Real connection reliability can depend on firmware,
Bluetooth state, the Samsung background policy, and whether another AirPods controller is running.

### Retained
- Upstream BLE scanner, native Bluetooth L2CAP socket, AACP protocol, ATT plumbing and control repositories.
- Automatic connection, foreground service, boot restart after onboarding, reconnection, media pause/resume,
  conversation volume/pause behavior, ANC, Transparency, Adaptive Audio, model-supported stem and head gestures.
- Quick Settings tile (cycle listening modes), battery widget (tap opens Lovi Pods), noise control widget (direct actions).
- Optional animated bottom connection panel and top floating connection pill; Android overlay permission required.
- Local settings, additional compatible model-dependent controls.

### Not included or not promised
- Root, Xposed, VendorID spoofing, native Android Settings/AOSP battery metadata privileges, privileged audio routing.
- Hearing aid / transparency tuning / Bluetooth multipoint that require VendorID spoofing.
- True Apple spatial audio/Find My, Apple-account integration, native system overlays, or a guaranteed connection
  when Samsung Android kills the service. No changes to Knox, bootloader, firmware, or system configuration.
- No physical Samsung/AirPods test has been performed here; battery drain and behavior under screen-off and long
  sessions require testing. The battery percentages show an unavailable mark rather than guessing absent values.

## Fork changes
- Separate package `com.lovissimi.pods`, original app icon, font-neutral native design, neutral light/charcoal theme,
  original earbud artwork and clips; retained source namespace for code/JNI compatibility.
- The Bluetooth protocol and native socket implementation were not rewritten.
- FOSS features unlocked locally without a billing purchase. No root-module registration or privileged permissions;
  no executable root diagnostic paths; root-specific functions excluded from the built native library.
- Rootless connection help and improved activity/service binding, boot permission check, widget placeholders,
  reduced widget periodic wakeups, app-private internal command receivers.

## Build
Install JDK 21, Android SDK Platform 37.0, Build Tools 36.0.0 (or AGP-selected version),
NDK 30.0.16248370 and CMake 3.22.1. From android:
```sh
./gradlew :app:assembleFossDebug
```
The arm64-v8a APK is in app/build/outputs/apk/foss/debug. Debug build is suitable for the first install and
hardware testing. The delivered APK is re-signed with a dedicated Lovi Pods key; the separate private key backup is necessary for in-place upgrades. Keep it private.
No private server, subscription, root, Shizuku or ADB is required to use the app. Updates use public GitHub releases.

## Samsung setup and physical validation
1. Pair the AirPods normally through Bluetooth settings; stop any competing LibrePods instance.
2. Install Lovi Pods, grant Nearby devices and Notifications. Optional: display over other apps, phone permissions
   if needed for overlays and call gestures. Keep overlay permission off if overlays are unwanted.
3. Settings > Apps > Lovi Pods > Battery > Unrestricted. Add Lovi Pods to Never auto sleeping apps if necessary.
4. Open and close case: confirm both earbuds and case readings, reconnection and overlay behavior.
5. Cycle Noise Cancellation, Transparency, Adaptive from app, QS and listening mode widget. Verify change physically.
6. Start media, remove/reinsert one earbud, test pause/resume, then check Conversation Awareness.
7. Test a normal screen-off listening session, Bluetooth off/on, leaving and returning to range, and reboot.
8. Verify stem long-press options and optional head gesture/call permissions for the actual firmware.
9. Add battery widget and confirm it displays real levels; case value can be unavailable with lid shut.
10. If connection fails, check Android version, permissions, firmware and competing apps before retrying. Do not root.

## Licence
See LICENSE and the original README.md and source notices. The modified Android source is distributed under
GPL-3.0-or-later; existing dependency licences are retained. The name Lovi Pods is not an affiliation or endorsement.

## Version 1.1.0
- Compact neutral cards, typography, thinner separators and battery bars, smaller header, blue accent, theme-aware widgets, neutral connection animation backgrounds.
- Settings > Appearance: follow system, light, dark. Manual choice overrides Compose app UI; widget and overlay resources follow the Android system theme. Material 3 option remains available.
- Software update screen: check manually, optionally check once daily on app launch, download & install. HTTPS, bounded downloads, SHA-256, exact package name, version and installed signing certificate checks. Permission to install unknown apps and Android installation confirmation may be required.
- Existing app ID and signing key are retained. The Bluetooth, reconnection, widget command, ear detection and AACP logic are unchanged in 1.1.0.

## Publishing updates
The independent public release channel is https://github.com/grouchomarxc137-star/android-apps/releases .
Create a new release with tag `lovi-pods-v1.1.0` and upload the following three assets:
- `Lovi-Pods-1.1.0.apk`
- `lovi-pods-update.json` (generated from the final signed APK)
- `Lovi-Pods-1.1.0-source.zip` (GPL corresponding source)

For subsequent versions increment versionCode, set versionName to the new numeric X.Y.Z, sign with the same private key,
and use release tag `lovi-pods-vX.Y.Z`, APK asset `Lovi-Pods-X.Y.Z.apk`, and the same manifest name.
The manifest is JSON with versionName, versionCode, sha256 (hex digest of *signed* APK) and size (byte length).
Publish as a normal public release, not a draft or prerelease. Do not upload the signing key/password.
The channel will show no releases until compatible assets are published; publication is not included in the APK build.

## Version 1.2.0
- 228 × 52 dp non-modal connection pill with compact status, AirPod art and percentage. A 230 ms entrance and 170 ms exit replace the video surface and fullscreen stretching. Retains upward dismissal, downward app launch and the transfer undo action. It closes automatically after 4.2 seconds.
- Compact battery card (up to 320 dp wide) with individual left/right/case values, model-specific artwork, system light/dark palette, 260 ms entrance, 180 ms exit, outside-touch dismissal and 8.5-second timeout. Unknown or disconnected battery values display a dash. No video playback, immersive flags, or dim layer.
- Overlay operations are serialized on the UI looper. Duplicate windows, stale timers and receivers are cleaned up on lid close, disconnection, timeout and service destruction. Only app-scoped battery broadcasts are accepted.
- Head gesture detection is initialized before testing, resets sample state between sessions, serializes sample processing and times out rather than reporting a false result. A reconnect cleanup timer no longer stops an active gesture session. Stem configurations are reapplied after the delayed handshake; correction to the unset left double-press default. Phone call callback registration is retried when the service is started with permission.
- No new Android permissions, root integration, or native Bluetooth changes. This release's arm64 Bluetooth library is byte-identical to the previous signed build.
- Physical Samsung/AirPods testing is still needed. The head gesture changes address source-level lifecycle and detector problems; AirPods firmware behavior and rootless AACP delivery can vary. The preview is illustrative, not a device screenshot.

### 1.2.0 release assets
Use release tag `lovi-pods-v1.2.0` with `Lovi-Pods-1.2.0.apk`, `Lovi-Pods-1.2.0-source.zip`, and `lovi-pods-update.json`.

## Version 1.3.0
- The existing ANC Quick Settings tile retains its single-tap cycle. Android's system-managed `ACTION_QS_TILE_PREFERENCES` launches a new compact, translucent Noise Control picker on long press. Off (if enabled in settings), Transparency, Adaptive (if supported), and Noise Cancellation appear together. The current mode is highlighted; selecting a supported mode sends its existing AACP command and dismisses the picker. Conversation Awareness and Ear Detection can also be toggled. No new overlay, accessibility or background service is needed. The activity is protected with the system `BIND_QUICK_SETTINGS_TILE` permission. One UI controls whether its notification shade collapses.
- One Lovi appearance: Follow system, Light, Dark. The old Material 3 Expressive selection is removed from Settings and migrated away on launch, while retaining Material 3 switch interactions, with neutral/off and green/on colors. The established application layout, connection island, battery popup, widgets, existing settings and Quick Settings single-tap route are unchanged.
- Head gestures: explicit stream lifecycle, one bounded automatic fallback between the existing alternate and standard start/stop packet variants if no usable samples are received, and retry after reconnection. Motion replies shorter than the former 70-byte filter reach diagnostics; samples are decoded only if they match the known motion header and contain signed little-endian axes at bytes 51–54. Missing/short/out-of-range data is reported separately. Avoid rebuilding the foreground notification for each full-rate motion report. The detector's existing conservative call-gesture thresholds remain unchanged.
- The Head Gestures screen includes live control-connection status, request type/status, packet and usable sample counters, movement count, the most recent axes, Phone permissions and last test result. Retry stream restarts the motion subscription; Copy diagnostic copies an identifier-free local text report. Test is limited to 15 seconds and does not issue a call action. The service retries existing call-listener registration when the user enters the screen. Real call actions require the existing Phone permissions.
- Fixed the cached AACP control state so a changed identifier replaces its previous value, rather than accumulating stale values.
- No new requested Android permissions; no root, Xposed, vendor spoofing or changes to Knox. Native Bluetooth libraries are unchanged from 1.2.0. No physical Galaxy S25/AirPods 4 ANC test was available during development; the retry and diagnostics are an evidence-driven fix, not a guarantee of AirPods firmware behavior.

### 1.3.0 manual validation
1. Install over 1.2.0 and verify existing app settings and overlays are intact.
2. Connect AirPods, open Samsung Quick Settings, single-tap the ANC tile, then hold it. Verify the compact selector opens, shows available modes, and a selection actually changes the earbuds' mode. Verify the Conversation Awareness and Ear Detection switches.
3. Wear both AirPods. Open Head Gestures, wait for the control connection, then press Test Head Gestures and nod or shake your head. The Motion connection section should report usable samples and motion changes if the data arrives. If no gesture is recognized, copy the diagnostic and share it with the maintainer. A zero packet count after both variants distinguishes a stream delivery problem from detector recognition.
4. Only after the local test recognizes movements, test answering/rejecting a normal incoming phone call with the existing Phone permissions granted. VoIP calls and firmware-specific rootless motion behavior are not guaranteed.

Use release tag `lovi-pods-v1.3.0` with `Lovi-Pods-1.3.0.apk`, `Lovi-Pods-1.3.0-source.zip`, and `lovi-pods-update.json`.

## Version 1.3.1
- Retains all 1.3.0 functionality, package ID and the original dedicated signing key.
- Enables the existing daily launch-time update check by default for users without an explicit preference. An existing off setting remains off.
- GitHub Actions builds this source on approved main changes, verifies the original Lovi Pods signing certificate, then publishes the signed APK, SHA-256 manifest and corresponding GPL source ZIP in its own versioned release channel. Other apps' release channels are unaffected.
- Existing in-app updater verifies download size, digest, package, version and signer; Android may ask for installation confirmation. No background installation or new permissions.
- Repository source excludes upstream README-only screenshots in android/imgs (available in the upstream project); all build input resources and notices are included.

- CI uses the stable NDK r30 30.0.16248370 in place of the previous r30 release-candidate toolchain; Bluetooth C/C++ source is unchanged.
