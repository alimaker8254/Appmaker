# WRON LOCK

A starter Android App Locker built with Kotlin and Jetpack Compose.

## Build APK with GitHub Actions
1. Open the **Actions** tab.
2. Select **Build WRON LOCK APK**.
3. Press **Run workflow** (or push a commit to main).
4. Open the completed run and download **WRON-LOCK-debug-apk** from Artifacts.

## Requirements
- Android 12 (API 31) or newer
- JDK 17 / Android SDK 35 for local builds

## First launch
1. Create a PIN (4–8 digits) or an alphanumeric password.
2. Select the apps to protect.
3. Tap the accessibility setup button and explicitly enable WRON LOCK in Android Settings.

## Limitations
This is an initial sideload/debug build and has not been validated on every device. Android may delay or restrict Accessibility events and background launches. It cannot guarantee protection against force-stop, uninstall, Safe Mode, or other OS-level bypasses. QUERY_ALL_PACKAGES and Accessibility use are subject to Google Play policy. The service only observes window-state package changes and does not request window-content access.
