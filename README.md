# Among Us Detective

A fair-play companion for recording and reviewing visible Among Us gameplay. It never reads private game memory, reveals hidden roles, or automates gameplay.

[![Download latest APK](https://img.shields.io/badge/Download-Android%20APK-65d8d5?style=for-the-badge&logo=android&logoColor=07141b)](https://github.com/blaznar-helpering/among-us-detective-android/releases/download/latest-apk/app-debug.apk)

**[⬇️ DOWNLOAD LATEST ANDROID APK](https://github.com/blaznar-helpering/among-us-detective-android/releases/download/latest-apk/app-debug.apk)** · [Open PC/browser version](https://cdn.jsdelivr.net/gh/blaznar-helpering/among-us-detective-android@main/site/index.html) · [Build history](../../actions)

## Included features

- Match setup with up to 15 registered player colours and selectable maps.
- Manual sightings with location, elapsed time, notes and confidence.
- Meeting, body-report, Noisemaker and other event logging.
- Map room selector and observed-sighting route timeline.
- Local gameplay-video preview, frame thumbnails and manual video observations.
- Player dossiers with neutral investigation status, notes and cross-case evidence summaries.
- Evidence replay timeline with previous/next and timed playback.
- Completed-match archive, JSON backup export/import, and mystery clues every 20 completed matches.
- Android floating bubble with a native quick-action panel for players, sightings, event reports and evidence status.
- Android MediaProjection permission flow for screen sharing.
- PC/browser layout with the same investigation features supported by the web app.

## Important implementation boundaries

- Player recognition, automatic position tracking, automatic route reconstruction and automated gameplay analysis are **not implemented**. The app only uses evidence you enter or manually review.
- Screen sharing currently establishes an Android capture session; captured frames are not yet analysed or saved as evidence.
- Overlay quick entries are queued in Android storage and imported when the main app syncs. Case data is otherwise stored locally in the WebView/browser; it is not cloud-synchronised between phone and PC.
- The room board is a selectable room index, not a pixel-accurate map.
- Mystery clues are evidence summaries, not a deduction engine or proof of a player's role.

## Install Android

1. Download the APK above.
2. Open it on Android and follow the installer prompts.
3. Allow **Display over other apps** to enable the floating detective bubble.
4. Start a match in the app and register the lobby.
5. Tap the floating bubble during gameplay to open its quick-action panel.
6. Start screen sharing only when wanted; Android will show its own consent prompt.

## Build and automated checks

Every push to main runs web-app JavaScript syntax/feature checks and builds a debug APK with JDK 17. The APK is uploaded as a workflow artifact and the latest download release is updated.

You can test the browser version on a PC without installing the APK. Browser data is local to that browser profile.

## Privacy

No hidden game-data access, covert screen capture, or gameplay automation. Screen capture requires Android's visible permission flow and can be stopped by the user.