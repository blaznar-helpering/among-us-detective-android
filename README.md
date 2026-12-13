# Among Us Detective — Android companion

A fair-play Android helper for manually recording Among Us sightings. It does not automate gameplay, inspect hidden game data, or read other apps' content.

## Features
- Android's explicit **Display over other apps** permission for a floating detective bubble.
- Android's official MediaProjection consent prompt for optional screen sharing.
- Persistent Android notification while screen sharing is active; stop from the app at any time.
- No frame recording, processing, or upload is implemented in this starter build.

## Build an APK
Every push to `main` runs **Build Android APK**. You can also run it manually from the Actions tab. Download `app-debug.apk` from the workflow run's Artifacts section.

## Build locally
Install JDK 17 and Android SDK platform/build-tools 35, then run:

```bash
gradle assembleDebug
```

The first version is a minimal native scaffold. Test permissions and device behavior before relying on it. Android vendors may apply additional background and overlay restrictions.
