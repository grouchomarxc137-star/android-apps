# Lovi Lists
The Android APK bundles the exact responsive list interface in public/. The same backend serves the browser and the Android sync API. Home-screen widget layouts, Trading 212 and appearance settings remain on each Android device.
Node 24 (built-in SQLite), one persistent volume at /data, one service. Configure the two profile access-code SHA-256 hashes as Railway environment variables. Do not commit access codes or session tokens. The service uses no external DB or extra process.
Android local lists are preserved during upgrade and only imported when the owner connects. Lists are private by default and can be explicitly shared. Completed items are removed after 24 hours; old history without timestamps receives a 24-hour grace period on migration.
Browser notifications require an open page; Android schedules reminders using locally synced data and the user's alarm/notification permissions. Android background synchronization follows OS job scheduling and may be delayed. Daily/weekly repetition is interval-based.
Tests: npm test.

## Widget gestures
Tap the checkbox to complete an item; tap its text, deadline or star to open the shared quick editor. Tap the widget title to reorder items in a compact sheet, since the Android launcher owns widget long presses. The same row gestures and sheet dismissal work in the app and browser. Personal and shared lists can be pinned from list settings (Android launcher confirmation required). Appearance stays device-local; update checks are separate from appearance. The optional Chrome UI test uses a mock native bridge, not actual users or personal data.
