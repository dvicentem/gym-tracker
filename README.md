# Gym Tracker

![Kotlin](https://img.shields.io/badge/Kotlin-2.3.20-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202026.08.00-4285F4?logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)
![Wear OS](https://img.shields.io/badge/Wear%20OS-3%2B%20(API%2030)-4285F4?logo=wearos&logoColor=white)
![No backend](https://img.shields.io/badge/backend-none%2C%20fully%20local-lightgrey)

An Android app for building gym routines on your phone and following them on your Wear OS watch
during a workout. No backend, no cloud — everything is stored locally on each device and kept in sync
directly between the phone and the watch over Bluetooth (Wear OS Data Layer API).

- **Phone**: create routines — name, exercises, target weight/reps/sets per exercise.
- **Watch**: pick a synced routine and work through it — mark sets complete, adjust weight/reps on the
  fly, everything is saved as you go. At the end, the completed session (actual weights/reps per set) is
  sent back to the phone.

## Requirements

- Android Studio (any recent stable version) — needed for the Wear OS emulator pairing assistant even
  if you otherwise build from the command line.
- JDK 17.
- A phone running Android 8.0+ (API 26) and a watch running Wear OS 3+ (API 30+) — either real devices
  paired via Bluetooth, or two emulators (see below).

## Project layout

```
app/   phone application module
wear/  watch application module
data/  shared Room database (routines, exercises, workout sessions) — used by both apps
sync/  Wear Data Layer plumbing (DTOs, JSON codec, senders) — used by both apps
```

See `CLAUDE.md` for a deeper look at how the modules fit together and how sync works.

## Building

```bash
./gradlew :app:assembleDebug     # phone APK  → app/build/outputs/apk/debug/app-debug.apk
./gradlew :wear:assembleDebug    # watch APK  → wear/build/outputs/apk/debug/wear-debug.apk
```

## Running on real devices

1. Pair your watch with your phone as usual (Wear OS / Galaxy Wearable app, Bluetooth).
2. Enable USB debugging on the phone, and ADB debugging on the watch (Settings → System → About →
   tap the build number a few times → Developer options → ADB debugging; the watch usually needs to be
   reached over Wi-Fi debugging since it has no USB port worth using).
3. `adb install app/build/outputs/apk/debug/app-debug.apk` targeting the phone, and the equivalent for
   the watch APK targeting the watch.
4. Create a routine on the phone — it should appear on the watch within a few seconds.

## Running on emulators

You need **two** emulators — a phone and a Wear OS one — paired through Android Studio, since there is
no reliable command-line way to bridge Bluetooth between two emulators.

1. **Create the emulators** (Android Studio's Device Manager, or `avdmanager`/`sdkmanager` from the
   command line):
   - Phone: a system image with **Google Play**, e.g. `system-images;android-35;google_apis_playstore;arm64-v8a`
     — a plain `google_apis` image (no Play Store) will not show up as a valid pairing target later.
   - Watch: any `android-wear` system image, e.g. `system-images;android-34;android-wear;arm64-v8a`.
2. **If you created the phone AVD with `avdmanager`**, open its `~/.android/avd/<name>.avd/config.ini`
   and check `PlayStore.enabled=yes` — the CLI tool doesn't set this even for a Play Store image, and
   the pairing assistant checks it. Also set `hw.keyboard=yes` if you'll need to type on it.
3. **Boot both emulators**, then on the phone:
   - Sign in with a Google account (Settings → Accounts → Add account).
   - Install **Wear OS** (the Google app, not a manufacturer one) from the Play Store and open it once.
4. **Pair them**: Android Studio → Device Manager → find the watch emulator → ⋮ menu → **Pair Wearable**
   → select the phone emulator → Finish. This installs a small companion bridge app on the phone; give
   it a minute.
5. **Install both APKs** with `adb -s <phone-serial> install ...` / `adb -s <watch-serial> install ...`
   (`adb devices` to find the serials). Create a routine on the phone; it should show up on the watch.

If the watch shows "Aún no ha llegado ninguna rutina del teléfono" after a minute, check `adb logcat`
on the phone for `RoutineSyncSender` warnings — sync failures are caught and logged rather than
crashing the app, so a stuck Wearable API connection fails silently unless you go looking.
