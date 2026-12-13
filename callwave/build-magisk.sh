#!/usr/bin/env bash
set -euo pipefail
./gradlew assembleDebug
mkdir -p magisk/system/priv-app/CallWave
cp app/build/outputs/apk/debug/app-debug.apk magisk/system/priv-app/CallWave/CallWave.apk
(cd magisk && zip -qr ../CallWave-Magisk.zip .)
echo "Created CallWave-Magisk.zip"
