# CallWave 0.2.0 (SM-A525F research build)

Dark Android prototype for Samsung Galaxy A52 (SM-A525F), Android 13. Keeps Samsung Phone as the default dialer.

## What this build does
- Selects and remembers an audio file (WAV/MP3/M4A) using Android's document picker.
- Requests `READ_PHONE_STATE` and monitors active subscriptions while the app is open.
- Shows SIM call-state changes and checks whether Android exposes a telephony output device.
- Uses no loudspeaker fallback and does not replace Samsung Phone.

## What it does NOT do
- It does **not** inject audio into cellular calls.
- The Play button is deliberately disabled. Android's public `MediaPlayer`/`AudioTrack` APIs do not expose the vendor-only `AUDIO_OUTPUT_FLAG_INCALL_MUSIC` flag as a normal app option.
- The Qualcomm in-call music usecase and mixer paths found in the supplied SM-A525F diagnostics prove that the firmware declares this feature; they do not prove a third-party process can open it or that the modem transmits its PCM stream.
- No Magisk module is included. Installing an ordinary APK as a privileged app or granting `MODIFY_PHONE_STATE` is not a safe substitute for a correctly implemented vendor-HAL integration.

A future injection engine needs a device-specific native integration with the Samsung/Qualcomm audio HAL, correct SELinux permissions, stream lifecycle handling, and recipient-side tests. Root access alone does not guarantee that access.

## Build APK on GitHub (no local Gradle needed)
1. Create/open your GitHub repository.
2. Upload the **contents** of this project folder to the repository root (you should see `app/`, `.github/`, `build.gradle.kts`, and `settings.gradle.kts` at the top level).
3. Commit to the `main` branch.
4. Open **Actions** → **Build CallWave APK** → **Run workflow** (or let the push trigger it).
5. Open the completed workflow run → **Summary** → **Artifacts** → `CallWave-0.2.0-debug-apk`.
6. Download and extract the ZIP; install `app-debug.apk` on the A52. Allow installation from this source if Android asks.

## Local build
Open the folder in Android Studio with JDK 17 and Android SDK 35, then run `assembleDebug`. The output is `app/build/outputs/apk/debug/app-debug.apk`.

## Safety
Only test call-audio features with the other participant's knowledge and consent. This build does not record calls or transmit audio.
