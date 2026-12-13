# CallWave (experimental)

A dark-themed Android call-audio player prototype for rooted devices. Target test device: Samsung Galaxy A52 SM-A525F, Android 13, Magisk Alpha.

## Important compatibility note

This is **not confirmed to work on the SM-A525F**. The code only attempts Android's `TYPE_TELEPHONY` output route. A route being visible to the app does not prove the Samsung audio HAL/modem sends the stream to the remote party. Do not rely on it for important calls. Test only with a consenting second phone. The app does not replace Samsung Phone and does not use the loudspeaker as a fallback.

EchoCast reports a successful test on the *A52s* (SM-A528B), not the A52 (SM-A525F). BCP explicitly says it only works on phones that implement the telephony output device. This project is an experimental prototype, not a device compatibility claim.

## Build

### Cloud build (no local Gradle required)

1. Create a new GitHub repository and upload the contents of this project folder (the `app`, `magisk`, `.github`, and Gradle files).
2. In GitHub, open **Actions** → **Build CallWave APK** → **Run workflow**.
3. When the workflow finishes, open its run and download the `CallWave-0.1.0-build` artifact. It contains the debug APK and an experimental Magisk ZIP.

### Local build

Open this folder in Android Studio (Hedgehog or newer), install Android SDK 35 and JDK 17, then Build > Build APK(s). This source archive does not include `gradlew.bat`; use Android Studio's Gradle integration or install Gradle 8.7 separately.

The app APK is at `app/build/outputs/apk/debug/app-debug.apk`.

## Magisk system-app packaging

1. Build the APK.
2. Copy it to `magisk/system/priv-app/CallWave/CallWave.apk`.
3. Zip the contents of `magisk/` (module.prop must be at ZIP root).
4. Flash the ZIP in Magisk Alpha > Modules and reboot.
5. Open CallWave and press **Test audio route**.

The module grants `MODIFY_PHONE_STATE` through a privileged-permission allowlist. Android's permission enforcement and Samsung's Telecom implementation may still prevent the service or route from working. If the app does not appear, check Magisk module status and the package installation path before changing any system files.

## Current prototype features

- Dark UI
- Select a local audio file using Android's document picker (persisted URI permission)
- Detect an active call through `InCallService` when Telecom binds the service
- Check for `TYPE_TELEPHONY`
- Attempt to route MediaPlayer voice audio to that device
- No speaker fallback

## Not implemented yet

- Automatic playback on call connect
- Playlist / multiple greetings
- Per-SIM selection
- PCM/WAV-specific direct AudioTrack engine, mixing, and gain controls
- Robust foreground notification and call-state diagnostics
- Verified Samsung A525F support

## Safety

Use only with the knowledge and consent of the other call participant where required. The app is intended for transparent playback of greetings and accessibility/announcements, not impersonation or covert recording.
