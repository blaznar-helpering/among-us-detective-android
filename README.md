# Among Us Detective — Android companion

A fair-play helper for manually recording Among Us sightings. It does not automate gameplay, inspect hidden game data, or read another app's private data.

[![Download latest APK](https://img.shields.io/badge/Download-Android%20APK-65d8d5?style=for-the-badge&logo=android&logoColor=07141b)](https://github.com/blaznar-helpering/among-us-detective-android/releases/download/latest-apk/app-debug.apk)

**[⬇️ DOWNLOAD LATEST APK](https://github.com/blaznar-helpering/among-us-detective-android/releases/download/latest-apk/app-debug.apk)** · [View build history](../../actions)

## Hybrid app design

- The Android APK contains the native permission and service layer (floating bubble and Android MediaProjection consent).
- The app interface is loaded from the repository's `site/index.html` through jsDelivr's CDN, which serves it as HTML (no GitHub Pages setup required). Interface updates can be published from the repository without reinstalling the APK.
- Native Android capabilities remain in the installed APK and require explicit user permission.
- The current screen-sharing service requests Android's MediaProjection permission and starts a capture service; it does not yet analyse, store, or upload frames.
- Match roster and sighting entries are saved locally in the app's WebView storage, so they survive reloads on the same installation. They are not synced to GitHub or a cloud account; clearing app data or uninstalling can erase them.

## Install

1. Download the APK using the button above.
2. Open the downloaded APK on Android and follow the installer prompts.
3. Launch **Among Us Detective**.
4. Allow the overlay permission, then show the bubble.
5. Start screen sharing only when you want it; Android will show its own consent prompt.

## Build

Every push to `main` builds a debug APK and updates the latest APK release. The workflow artifact is also attached to each run in GitHub Actions.

Install JDK 17 and Android SDK platform/build-tools 35 to build locally:

```bash
gradle assembleDebug
```

## Privacy

No automatic gameplay control, hidden game-data access, or covert screen capture. Android permission prompts remain under the user's control.
