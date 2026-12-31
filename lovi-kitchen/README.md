# Lovi Kitchen 1.0.1

A private shared cookbook for Principessa and Príncipe. The Android app packages its UI and local storage in a small native APK using Android WebView; the only always-available infrastructure is a single Python + SQLite service on Railway.

## Install and pair
1. Download Lovi-Kitchen-1.0.1.apk from the official release folder or the private Library delivery.
2. Open it on each phone and approve Android's install-from-unknown-source permission if prompted.
3. In Kitchen → Connect, choose the correct profile and enter the same private kitchen pairing code on both phones. Do not share that code publicly. The code is not embedded in source or in the APK.
4. Save a recipe on one phone and open the other. The foreground app polls automatically; offline edits are queued until connectivity returns. If the app is closed, it synchronises next time it opens.
5. For Lovi Widgets, Settings → Connect Lovi Widgets: enter the site URL and your own profile code, then choose a shared list. Only a scoped session token is retained locally.
6. Settings → Check for updates checks the GitHub JSON release manifest, verifies the downloaded APK SHA-256, and opens Android's installer. A non-Play Store app cannot silently install updates without privileged access. Always sign updates with the same private key.

## Features
- Add/edit/delete/restore/archive recipes, photos, ingredients, categories, favourites, searches, order, notes, costs, three edit versions, recipe history and ratings.
- Portion scaling and reverse ingredient amount calculator; checklist, recipe steps, timers, voice commands, screen-awake cooking mode.
- Pantry matches and substitution hints; shared week planner and dinner votes; per-person shared cooking progress; recipe suggestions, shake shortcut; drag meal onto a day.
- Ingredients go directly to a connected shared Lovi Widgets list, after user selects missing items.
- Recipe import from supported HTTPS website structured Recipe data, Android share, dictation, pasted text. Local printed-text OCR (English, Italian, Portuguese): first scan downloads pinned, SHA-256-verified Tesseract assets. Photos are processed locally. One optional ChatGPT shortcut copies a recipe prompt and launches ChatGPT with a prefilled query when supported. No paid AI API or automatic question submission.
- Fixed honey-gold and soft mandarin palette, 35px corners, system/light/dark, haptics, biometric app launch, dinner/favourites/random home widget, backup/restore and printable HTML cookbook.

## Privacy and sync
Server stores only the single shared household records in a persistent SQLite database. Authentication uses a SHA-256 digest of a high-entropy shared code, transmitted only over HTTPS. The code and session data are stored in the application's private storage; backups exclude authentication credentials. Local data stays on your phone. The server is not end-to-end encrypted. Simultaneous conflicting edits are preserved as recovered copies; a conflicting deletion does not overwrite newer records. Deleted items retain tombstones and can be restored. Keep regular JSON backups.

## Hosting
Railway project: Lovi Kitchen, service lovi-kitchen-sync, 512 MB persistent volume mounted as /data; one replica; sleep enabled; 0.25 vCPU, 0.25 GB memory maximum. No separate database container or AI API. Actual costs depend on usage and workspace plan. The API requires KITCHEN_TOKEN_SHA256 and uses PORT, DATA_DIR. Never commit the pairing code or the signing key.

## Rebuild
Set ANDROID_JAR (Android SDK 35 platform), BUILD_TOOLS (Android build-tools 34+), SIGNING_KEY (private release PKCS12), KEYSTORE_PASS (from private key backup), optionally ECJ_JAR when javac is unavailable. Run ./build.sh. Update versionCode/versionName in the manifest, JavaScript update check and manifest metadata for a future release. Retain the application ID com.lovi.kitchen.

## Verification
- Python server tests exercise idempotency, conflicts and tombstones.
- Browser UI tests cover recipe creation, search, serving calculations, ticking ingredients, cooking steps, memories, planning, and persistence.
- Separate local two-client integration test exercises create, photo transfer, offline edit and replacement, retry and deletion. Browser tests also cover navigation history, nested sheets, photo actions, fixed themes and shake routing; synthetic Java sensor samples test shake discrimination and cooldown.
- Local OCR engine tested on printed sample in Chromium. Real Android WebView, camera/gallery, physical shake, voice input, notifications, biometric, widget and update installer require a physical-device acceptance test. Android can delay inexact background alarms. Website imports require structured recipe markup; OCR needs internet for first language download and may misread handwriting. Voice recognition depends on installed Android speech provider. AI handoff is not an embedded AI API.
