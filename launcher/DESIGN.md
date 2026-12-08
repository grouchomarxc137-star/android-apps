# Lovi Launcher — design baseline
Design review before native implementation. Independent package com.lovissimi.launcher; no modification to Lovi Camera or Widget.

## Appearance
- Home screen: 4 columns by default, optional 5 columns, true squircle-style icon masks, large/no-label option, adjustable density.
- Wallpaper-led design, glass-inspired dock and folders with legible labels; avoid default Android buttons and arbitrary oversized controls.
- Original app icons retained unless user chooses a theme. Light, dark, tinted and clear-inspired appearances; custom tint and reduced transparency.
- Edge-to-edge with real Android insets; respect cutouts and navigation gestures.
- Real widgets via AppWidgetHost, including interactive Lovi Groceries and To do. Do not substitute screenshots or fake widgets.
- Smooth motion with spring-like easing, respect Android animation/reduced-motion preferences and haptics settings.

## Interaction
- Swipe horizontally through pages; first page rightward opens Today view, past final page leftward opens App Library.
- Swipe down on workspace for local app search; search input and results animate in. Respect system edge/notification gestures.
- Tap app to launch, long press for context menu, long press blank space for edit mode; draggable icons, folder creation, removable home-screen shortcuts (not uninstall).
- Animated folder opening/closing, editable folder names, grid paging.
- Appearance editor as a live bottom sheet with instant preview and restore defaults.
- App Library categories and alphabetical search, using actual installed apps; no network needed for search.
- Widget picker, host binding consent, resize and placement; preserve active widget IDs across normal app restarts.
- Persistent layout, safe default-home selection and simple return to stock launcher.

## Safety and compatibility
Use supported Android Home role, LauncherApps and AppWidgetHost APIs. No root, accessibility service or broad notification access required for baseline. Do not imitate system security dialogs. Do not promise OEM-controlled Recents, lock screen or app-return transitions. Test HONOR 600 Lite MagicOS and Galaxy S25 One UI separately.
Store data locally by default. Include independent update channel with signature/package/version verification. Do not publish unfinished builds. Native implementation and device tests are pending design approval.
