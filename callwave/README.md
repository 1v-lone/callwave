# CallWave 0.3.0

Android 13 / Samsung Galaxy A52 development prototype.

## Included
- Dark UI
- WAV/MP3/M4A document picker with persisted URI permission
- Active subscription listing and SIM 1/SIM 2 selection
- Per-subscription cellular call-state monitoring while the app is open
- Telephony output inspection
- GitHub Actions debug APK build

## Important limitation
Qualcomm `incall_music_uplink` is vendor-specific. Android's public MediaPlayer/AudioTrack APIs do not provide a supported app-level way to request the private `AUDIO_OUTPUT_FLAG_INCALL_MUSIC` path. This project does not yet implement a privileged native HAL integration. Playback controls remain disabled; no audio is injected into calls in this version. Root access alone does not establish access to the vendor HAL or bypass SELinux.

## Build
GitHub Actions -> Build CallWave APK -> Run workflow. Download `CallWave-0.3.0-debug-apk` from the run artifacts.
