#!/usr/bin/env bash
# Starts the phone + Wear OS emulators used for manual sync debugging.
# Requires the AVDs to already exist and be paired once via Android Studio's
# Device Manager (see CLAUDE.md for the pairing gotchas).
set -euo pipefail

PHONE_AVD="pixel_playstore"
WEAR_AVD="wear_test"

start_avd() {
  local avd="$1"
  local log="/tmp/emulator_${avd}.log"
  if emulator -list-avds | grep -qx "$avd"; then
    echo "Starting $avd (log: $log)"
    nohup emulator -avd "$avd" > "$log" 2>&1 &
    disown
  else
    echo "AVD '$avd' not found (available: $(emulator -list-avds | tr '\n' ' '))" >&2
    exit 1
  fi
}

start_avd "$PHONE_AVD"
start_avd "$WEAR_AVD"

echo "Waiting for devices to come online..."
adb wait-for-device

for serial in $(adb devices | awk 'NR>1 && $1 ~ /emulator/ {print $1}'); do
  echo "Waiting for boot to complete on $serial..."
  adb -s "$serial" shell 'while [[ -z $(getprop sys.boot_completed) ]]; do sleep 1; done'
done

echo
adb devices -l
echo "Done. Pair the Wear emulator to the phone in Android Studio's Device Manager if not already paired."
