# Among Us Detective

A fair-play companion for recording and reviewing visible Among Us gameplay. It never reads private game memory, reveals hidden roles, or automates gameplay.

[![Download latest APK](https://img.shields.io/badge/Download-Android%20APK-65d8d5?style=for-the-badge&logo=android&logoColor=07141b)](https://github.com/blaznar-helpering/among-us-detective-android/releases/download/latest-test-apk/app-debug.apk)

**[⬇️ DOWNLOAD LATEST ANDROID APK](https://github.com/blaznar-helpering/among-us-detective-android/releases/download/latest-test-apk/app-debug.apk)** · [Open PC/browser version](https://cdn.jsdelivr.net/gh/blaznar-helpering/among-us-detective-android@main/site/index.html) · [Build history](../../actions)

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

## Permanent APK signing (one-time setup)

Signed releases are published only after the four GitHub Actions repository secrets below are configured. **Never commit the keystore or paste its passwords into chat.**

1. On a trusted computer, create one upload/signing keystore with Android Studio's signing tools or `keytool`. Keep a secure offline backup; losing it prevents future APK updates.
2. Base64-encode the keystore file and add these repository secrets under **Settings → Secrets and variables → Actions → New repository secret**:
   - `ANDROID_KEYSTORE_BASE64` — base64 text of the keystore file.
   - `ANDROID_KEY_ALIAS` — alias chosen when creating it.
   - `ANDROID_KEYSTORE_PASSWORD` — keystore password.
   - `ANDROID_KEY_PASSWORD` — key password.
3. Re-run the **Build Android APK and publish signed update** workflow. It publishes the signed `app-release.apk` only when all four secrets are present. Debug builds remain test artifacts and are not published as updates.

**Important migration note:** an APK already installed from the old debug workflow may have a different signing certificate. Android will not update it in place with the new permanent key. Export your case backup first; the first signed release may require uninstalling the old app and installing the signed release. Uninstalling removes local app data, so verify your backup before doing this.

## Install Android

The latest workflow currently provides a **debug/testing APK artifact**, not a signed update release. Open the build link above, scroll to **Artifacts**, and download `app-debug`. The ZIP contains the APK. Do not install it over an existing app unless you have confirmed the signing certificate matches; Android may reject it as an update. A permanent signed release will appear here only after the four signing secrets above are configured.

1. Download and extract the testing APK.
2. Open it on Android and follow the installer prompts.
3. Allow **Display over other apps** to enable the floating detective bubble.
4. Start a match in the app and register the lobby.
5. Tap the floating bubble during gameplay to open its quick-action panel.
6. Start screen sharing only when wanted; Android will show its own consent prompt.

## Build and automated checks

Every push to main runs web-app JavaScript syntax/feature checks and builds a debug APK with JDK 17. Once signing secrets are configured, the workflow also builds and publishes a permanently signed release APK.

You can test the browser version on a PC without installing the APK. Browser data is local to that browser profile.

## Privacy

No hidden game-data access, covert screen capture, or gameplay automation. Screen capture requires Android's visible permission flow and can be stopped by the user.