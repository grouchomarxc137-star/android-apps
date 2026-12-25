# Lovi Android app development standard

All new Lovi apps and all future Android app releases must support the built-in Lovi update workflow. Do not rely on manual APK-only deliveries.

- Preserve the exact installed APK application ID, its signing identity and stored data. Sign with the app's original key, never a debug or substitute key for production distribution. Store private keys/passwords only in secure GitHub Actions secrets and private backups; never commit them to Git or release assets.
- Each app gets an independent release channel and predictable APK/metadata names. Never interpret another app's repository-wide latest release as its own update. Bump versionCode for every release and versionName consistently.
- In the app, provide Settings / Software update, an automatic check at most once daily on opening the app by default (honor explicit opt-out), and a manual check and install action. Verify size, SHA-256, exact package ID, strictly newer version and matching installed signing certificate before requesting Android installation. Use a user-visible confirmation if Android requires it. Do not request root, Shizuku, accessibility, device-owner privileges or disable OS security.
- Build tests on pull requests without signing or publishing. After an approved change reaches the app's release branch, CI builds, signs, verifies its known original signer, and publishes only the new app-specific release; do not overwrite existing release versions.
- Ensure any required open-source notices and corresponding source are included (Lovi Pods uses GPL-3.0-or-later). Do not publish private app source, keys, API secrets, account data or personal information. For private projects keep repository/source private; design a separate authorized distribution mechanism.
- Before first deployment, verify the release asset and test installation over the existing installed version without uninstalling. A new APK once may be needed for apps without the updater. Full unattended updates are optional and must be tested separately on both devices; never promise Android will always waive confirmation.

Widgets: release tags build-N with asset Lovissimi-Widgets.apk; validated in-app by user on 25 December 2026.
Pods: tags lovi-pods-vX.Y.Z with Lovi-Pods-X.Y.Z.apk, lovi-pods-update.json and GPL source ZIP.
Future/current apps (e.g. Camera, Music, Connect, Twogether, Neuroscience): apply this same standard on the next authorized app update, each with its own signing identity and release channel. Do not change unrelated production backends or publish private code.
