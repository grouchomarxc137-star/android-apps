# Lovi Lists
The Android APK bundles the exact responsive list interface in public/. The same backend serves the browser and the Android sync API. Home-screen widget layouts, Trading 212 and appearance settings remain on each Android device.
Node 24 (built-in SQLite), one persistent volume at /data, one service. Configure the two profile access-code SHA-256 hashes as Railway environment variables. Do not commit access codes or session tokens. The service uses no external DB or extra process.
Android local lists are preserved during upgrade and only imported when the owner connects. Lists are private by default and can be explicitly shared. Completed items are removed after 24 hours; old history without timestamps receives a 24-hour grace period on migration.
Browser notifications require an open page; Android schedules reminders using locally synced data and the user's alarm/notification permissions. Android background synchronization follows OS job scheduling and may be delayed. Daily/weekly repetition is interval-based.
Tests: npm test.

## Widget gestures
Tap the checkbox to complete an item; tap its text, deadline or star to open the shared quick editor. Tap the widget title to reorder items in a compact sheet, since the Android launcher owns widget long presses. The same row gestures and sheet dismissal work in the app and browser. Personal and shared lists can be pinned from list settings (Android launcher confirmation required). Appearance stays device-local; update checks are separate from appearance. The optional Chrome UI test uses a mock native bridge, not actual users or personal data.

## 2.2 polish
A widget completion is locally staged for 2.2 seconds so it can be undone without generating a repeat occurrence. The widget shows a faded, crossed-out item; actual transition smoothness and fallback alarm timing are controlled by Android's launcher and system scheduling. Shared and repeat icons match each widget's own palette. The app supports contextual hold menus and atomic permission-checked item moves. Assignment is hidden for now; existing metadata remains backward-compatible. The profile code is kept encrypted in Android Keystore and visible only from the secure profile-access screen; previously connected phones must save their existing code once. The server still stores only profile-code hashes.
