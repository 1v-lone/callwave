# CallWave 0.3.1

Android 13 / Samsung Galaxy A52 development prototype. The selected microphone behavior is **REPLACE**: the intended native engine will temporarily replace live microphone audio with the greeting and restore the microphone when stopped.

## Included
- Dark UI
- WAV/MP3/M4A document picker with persisted URI permission
- Active subscription listing and SIM 1/SIM 2 selection
- Per-subscription cellular call-state monitoring while the app is open
- Telephony output inspection
- Optional Magisk `su` authorization check (prompts for root when tapped)
- GitHub Actions debug APK build

## Important limitation
This is not yet the completed audio-injection release. Qualcomm `incall_music_uplink` is vendor-specific. Android's public MediaPlayer/AudioTrack APIs do not provide a supported app-level way to request the private `AUDIO_OUTPUT_FLAG_INCALL_MUSIC` path. This project does not yet implement a privileged native HAL integration or Magisk module. Playback controls remain disabled; no audio is injected into calls in this version. Root access alone does not establish access to the vendor HAL or bypass SELinux. The root button only checks whether Magisk grants this app a root shell; it does not install or modify anything.

## Build
GitHub Actions -> Build CallWave APK -> Run workflow. Download `CallWave-0.3.1-debug-apk` from the run artifacts.
