#!/usr/bin/env bash
# Everything we check on an emulator: a walk through the main screens, then random taps.
# Usage: bash tools/emulator_check.sh <app.apk>
set -euo pipefail
cd "$(dirname "$0")/.."

# The first screen needs many small graphics programs. An emulator has no graphics chip and takes 2 to 8 seconds to make
# them, and Android calls 5 seconds without an answer a freeze. This is Android's own setting for slow, simulated devices:
# a freeze then means 15 seconds. It can only be set before Android's own services start, so they are started again.
if [ "$(adb shell getprop ro.build.version.sdk)" -ge 31 ]; then
  adb root; sleep 2; adb wait-for-device
  adb shell 'setprop ro.hw_timeout_multiplier 3; setprop sys.boot_completed 0; stop; start'
  for _ in $(seq 1 90); do [ "$(adb shell getprop sys.boot_completed)" = 1 ] && break; sleep 2; done
  [ "$(adb shell getprop ro.hw_timeout_multiplier)" = 3 ] || { echo "::error::could not set the time limit"; exit 1; }
  adb unroot; sleep 2; adb wait-for-device
fi

python3 -I tools/device_walk.py "$1"
bash tools/device_smoke.sh "$1" org.navgurukul.geometry 400
