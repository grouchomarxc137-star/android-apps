# Lovi Updater — Widgets pilot

Lovi Widgets 1.6.5 (code 20) includes the complete saved 1.6.4 source. No app ID changes. Existing installed data should be retained when updating in place with the original certificate. Do not uninstall the current app.

- An automatic check runs when Lovi Studio opens.
- When a newer Widgets release exists, the button changes to Install update. On first use Android may ask to allow this specific app to install unknown apps. The installer asks for confirmation if the platform requires it.
- No separate updater application, root, Shizuku, or background service. Full background installs are deliberately deferred until foreground installation succeeds on the actual phones.
- Release tags are Widgets-specific legacy `build-N` and the asset is `Lovissimi-Widgets.apk`; other apps must have separate tag prefixes and filenames. The updater ignores drafts, prereleases, unrelated tags/assets, downgrades and invalid/missing hashes. It verifies the size, SHA-256, package, version and signing certificate before handing the APK to Android.
- The release workflow compiles pull requests without signing or publishing. A main branch merge builds, signs using the existing secret, verifies the signer against the saved 1.6.4 APK, and creates a release only if that version was not already published. Every release needs an incremented versionCode.

## Before first release
Review the source and build job. Confirm the permanent signing secret is still configured. Merge only after successful compilation; the main branch release job will refuse to publish if the signing certificate differs. Existing 1.6.4 uses the repository-wide latest release; the new build must be marked latest for this migration.

## Test on phones
1. Open Lovi Studio 1.6.4 and tap Check for updates once the signed build-20 is published. If Android asks, allow app installations for Lovi Widget only. If the old updater fails, install the signed release APK over the existing app; do not uninstall.
2. Open the updated app, confirm lists, widgets, trading settings and the version remain intact.
3. Build and approve a small follow-up version, then test the new Install update button. If Android prompts, confirm; never bypass security settings or uninstall.
4. Repeat on the Galaxy S25 and HONOR; firmware policies may differ.
