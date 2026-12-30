# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

Gym Tracker: a phone app (Jetpack Compose) for building workout routines, paired with a Wear OS app
(Wear Compose) that walks through a routine during a workout and logs the sets performed. The two
devices sync over the Wear OS Data Layer API — there is no backend/cloud component. Data is local to
each device's Room database; the phone and watch are simply two writers of the same schema kept in
sync by the `sync` module.

## Build system

Gradle multi-module Kotlin project (Kotlin 2.3.20, AGP 9.4.0, Compose BOM 2026.08.00), built with the
version catalog at `gradle/libs.versions.toml`. GitHub Actions (`.github/workflows/tests.yml`) runs the
`data`, `app` and `wear` unit tests on every pull request and on every push to `main`.

### Common commands

```bash
./gradlew :app:assembleDebug          # phone app APK
./gradlew :wear:assembleDebug         # watch app APK
./gradlew assembleDebug               # both

./gradlew :app:installDebug           # install phone app on a connected/booted device or emulator
./gradlew :wear:installDebug          # install watch app

./gradlew wrapper --gradle-version <version>   # regenerate the Gradle wrapper after touching AGP/Kotlin versions

./gradlew :data:testDebugUnitTest :app:testDebugUnitTest :wear:testDebugUnitTest   # plain JUnit unit tests (no emulator needed)
```

There is no lint configuration in this repository yet, and CI only runs the unit tests — don't assume `./gradlew lint` does anything
meaningful. `data`, `app` and `wear` do have JUnit unit tests under `src/test/`, covering pure-Kotlin/JVM
logic (deterministic set-log IDs and session-apply idempotency in `data`, numeric input sanitizing on the
phone, `ActiveWorkoutViewModel`'s state machine on the watch via a `FakeSessionDao`). `data` also has
Robolectric tests that run the repositories against a real in-memory `GymDatabase` — use those, not a fake
DAO, for anything that depends on foreign keys (`app` has them too, for `RoutineImporter`). `wear` has one Compose test, `WearNavHostTest`, that walks
through whole workouts in the real navigation graph (also on Robolectric). On the phone, only the import flow
has one (`RoutineImportScreenTest`).

### Running and testing on emulators

There is no scripted setup for emulators/AVDs. To exercise the sync features end-to-end you need one
phone emulator and one Wear OS emulator, paired through Android Studio's Device Manager (⋮ menu on the
Wear device → "Pair Wearable") — emulator-to-emulator Bluetooth is only bridged that way, there is no
adb/CLI equivalent. Requirements that are easy to miss and will silently make the phone AVD show up as
"unavailable" in the pairing assistant:

- The phone AVD must use a **Google Play** system image (`google_apis_playstore`, not plain
  `google_apis`) — the Wear pairing assistant will not offer plain `google_apis` phones.
- If the AVD was created with `avdmanager` (not Android Studio's UI), check `PlayStore.enabled` in the
  AVD's `config.ini` — `avdmanager` does not set it to `yes` even for a Play Store image, and the
  pairing assistant reads this flag.
- The phone needs a Google account added (Settings → Accounts) and the **Wear OS** companion app
  installed from the Play Store, signed in — the pairing assistant requires both before it will treat
  the phone as a valid target.
- `hw.keyboard=yes` in the phone AVD's `config.ini` if you need to type into it (e.g. to sign into the
  Google account) — some AVDs are created with the hardware keyboard disabled.
- `com.google.android.gms.wearable.DataClient` calls throw
  `ApiException: API_UNAVAILABLE` on a phone with no Wearable module (e.g. a `google_apis` image, or
  Play Services not fully initialized) — `RoutineSyncSender`/`SessionSyncSender` wrap every call in
  `runCatching` for exactly this reason. Don't remove that: sync must always be best-effort and never
  crash a save that already succeeded locally.
- If clicking the crown/app-list button in Android Studio's emulator toolbar doesn't open the Wear app
  list (it sometimes doesn't register on emulator-to-emulator setups), open it from adb instead:
  `adb -s <wear-emulator-serial> shell am start -a android.intent.action.ALL_APPS` — this hits the
  same `RecentsActivity` the crown launches and lists installed apps (e.g. Gym Tracker) to tap into.
- `app` and `wear` share the same `applicationId` (`com.dvicentem.gymtracker`) by design (see
  Architecture below), so `./gradlew :app:installDebug`/`:wear:installDebug` install on *every*
  connected device, not just the one you meant — if both emulators are attached, installing one
  module's APK silently overwrites the other module's app on whichever emulator it lands on. Symptom:
  tapping the watch's Gym Tracker icon just falls back to the watch face, and
  `am start -n com.dvicentem.gymtracker/com.dvicentem.gymtracker.wear.MainActivity` reports
  `Error: Activity class ... does not exist` (the phone's `app-debug.apk` got installed over the
  watch's `wear-debug.apk`, and vice versa). Fix: `adb -s <serial> install -r <module>/build/outputs/apk/debug/<module>-debug.apk`
  targeting only the affected device, instead of the Gradle `installDebug` task, whenever both
  emulators are running at once.

## Architecture

Four Gradle modules. `data` and `sync` are plain library modules with no UI; `app` (phone) and `wear`
(watch) are separate Android application modules that both depend on `data` and `sync` but never on
each other — they only communicate through the Data Layer API.

```
app/   → phone application (applicationId com.dvicentem.gymtracker)
wear/  → watch application (applicationId com.dvicentem.gymtracker, separate APK/device)
data/  → shared Room schema, DAOs, repositories (no Android UI)
sync/  → Data Layer plumbing: DTOs, JSON codec, path constants, senders
```

### `data`: shared Room schema

Both apps run their own instance of the **same** `GymDatabase` (`data/src/main/java/.../db/`).
Routines are authored only on the phone; workout sessions are authored only on the watch — each entity
type has exactly one writer, so there is no bidirectional conflict resolution to worry about.

- `RoutineEntity` / `RoutineExerciseEntity` / `ExerciseEntity`: a routine is a name plus an ordered list
  of exercises, each with a target weight/reps/sets. `RoutineRepository.saveRoutine` is the phone's
  entry point (auto-generates ids); `RoutineRepository.upsertSyncedRoutine` is what the watch calls when
  it receives a routine over sync — it writes to an explicit id instead of generating one, so repeated
  syncs of the same routine overwrite the same rows. `RoutineRepository.importRoutines` saves routines read
  from a file on the phone in one transaction, matching exercises by name; `RoutineImporter` (`app/.../import/`)
  calls it and then pushes each routine to the watch.
- `WorkoutSessionEntity` / `SessionSetLogEntity`: a session is a routine's name snapshot plus a list of
  completed sets (actual weight/reps, not the target). `SessionRepository.startSession`/`recordSet` are
  called by the watch as the workout progresses; `SessionRepository.finishSession` reads back the full
  session for sending; `applySyncedSession` is what the phone calls on receipt.
- Schema changes need a version bump, a migration and a case in `GymDatabaseMigrationTest`, which builds the
  old database from the exported `data/schemas/`. The phone and the watch update separately, so new sync DTO
  fields also need a default value.
- `RoutineExerciseEntity` has a foreign key to `ExerciseEntity`. Because the watch has its own, initially
  empty `exercises` table, `RoutineSyncListenerService` (wear) must upsert every referenced exercise
  *before* upserting the routine, or the FK insert fails.
- Use `@Upsert`, never `@Insert(onConflict = REPLACE)`, on tables that others reference: REPLACE deletes the
  old row first, which fires `CASCADE`/`SET_NULL` on the rows pointing at it.
- IDs: routines/exercises use Room's `autoGenerate` `Long` (phone-authored, then propagated verbatim to
  the watch). `WorkoutSessionEntity.id` is a client-generated `UUID` string (created independently on
  the watch with no coordinating writer). `SessionSetLogEntity.id` is instead a deterministic
  `"$sessionId:$exerciseIndex:$exerciseId:$setNumber"` key (`exerciseIndex` is the exercise's position in the
  routine, since a routine can repeat an exercise; sets recorded before schema version 2 have no index and
  keep the old three-part key) — re-applying the same set (a Data Layer redelivery, a
  future retry, or the user going back with `previousExercise()` to redo a set) replaces the row via
  Room's `OnConflictStrategy.REPLACE` instead of creating a duplicate. Don't switch it back to a random
  UUID default — that was a real bug (see Hito 6 in `TODO.md`).

### `sync`: Data Layer plumbing

Uses the raw `com.google.android.gms.wearable` APIs (mainly `DataClient`) directly rather than
Horologist: Horologist's DataLayer library pulls in a Protobuf/gRPC/DataStore toolchain for a use case
that plain `DataItem` payloads handle fine.

- `SyncPaths`: path constants/builders. All sync traffic is `DataItem`-only, persisted by the Data
  Layer API and delivered automatically whenever the peer (re)connects: routines live at
  `/routines/{routineId}` (phone→watch), finished sessions at `/session-results/{sessionId}`
  (watch→phone), and session-received acks at `/session-acks/{sessionId}` (phone→watch, see below).
  There is deliberately no `MessageClient`/`NodeClient` path anywhere — during a workout the watch and
  phone are normally *not* connected (the phone is usually left in a locker), so a "send now while
  connected" message path mostly no-ops and, worse, used to cause duplicate session data when it *did*
  fire alongside the `DataItem` backup. `DataItem`s give the same "eventually delivered" guarantee
  whether or not the devices are connected right now, with no extra code needed.
- `SyncCodec`: `RoutineSyncDto`/`SessionResultSyncDto` ↔ JSON bytes (kotlinx.serialization). These DTOs
  are the wire format, deliberately separate from the Room entities. The `/session-acks/` DataItem
  carries no payload (the session id is already in the path), so it has no DTO/codec of its own.
- `RoutineSyncSender` (used by `app`) and `SessionSyncSender` (used by `wear`) are the two "new data to
  push" senders, and the only pieces outside the listener services that touch `DataClient` directly.
  Every call is wrapped in `runCatching` — see the emulator note above for why.
- `FinishedSessionSender` (`wear/.../sync/`) finishes a session and sends it when the summary opens, and on
  every app start resends the finished sessions still in the watch's Room — the phone's ack deletes them, so
  those are the unconfirmed ones. `SessionResultSyncDto.sentAtEpochMillis` makes each send's bytes different,
  because the Data Layer doesn't notify a `DataItem` rewritten with identical content.
  It also closes interrupted sessions: on a fresh start `tidyUpOpenSessions()` leaves at most one open session
  with sets, which `RoutineSelectionScreen` offers to continue or finish before showing the routines.
- Receivers are `WearableListenerService` subclasses declared per-app, not in `sync`:
  `wear/.../sync/RoutineSyncListenerService` (routines in), `wear/.../sync/SessionAckListenerService`
  (session acks in) and `app/.../sync/SessionResultListenerService` (session results in), each
  registered in their module's `AndroidManifest.xml` with intent-filters matching the paths above. They
  call `runBlocking { ... }` around suspend repository calls because `WearableListenerService` callbacks
  run on a background binder thread already, not the main thread. Both `SessionResultListenerService`
  (on the phone) and `SessionAckListenerService` (on the watch) delete the `DataItem` they just acted on
  right after processing it, and `SessionResultListenerService` also writes the `/session-acks/`
  confirmation itself — directly via `Wearable.getDataClient(...)`, with no dedicated sender class, same
  as its own cleanup call — once it has successfully applied a session, so the watch knows it's safe to
  delete its local copy (`SessionRepository.deleteSession`, cascades to set-logs via the FK). None of
  this accumulates indefinitely on either device, and re-processing the same ack twice is a harmless
  no-op (deleting an already-deleted session).

### `app` / `wear`: parallel structure, no DI framework

Both apps use the same hand-rolled pattern instead of Hilt/Koin: an `Application` subclass
(`GymTrackerApplication` / `GymTrackerWearApplication`) constructs `GymDatabase.getInstance(this)` once
and exposes repositories/senders as public `lateinit var`s; screens read them via
`LocalContext.current.applicationContext as GymTrackerApplication` and build ViewModels through a
one-line `ViewModelFactory { ... }` (`di/ViewModelFactory.kt`, duplicated in both modules) that just
wraps a lambda. Navigation is a single `NavHost`/`SwipeDismissableNavHost` per app
(`AppNavHost.kt` / `WearNavHost.kt`) with routes built from string templates, not typed nav args — put
only ids in them, never user-entered text such as a routine name, which can be empty or contain `/`.

Phone screens: `RoutineListScreen` → `RoutineEditorScreen` (+ `ExercisePickerSheet` bottom sheet) →
saving pushes to the watch via `RoutineSyncSender`. `RoutineListScreen` → `RoutineImportScreen` picks a file,
previews what `parseRoutineImport` read from it (accepted formats: see `RoutineImportSchema.kt`) and saves on
confirmation via `RoutineImporter`.

Watch screens: `RoutineSelectionScreen` (routines synced from the phone, read from local Room — no
network calls, purely local DB) → `ActiveWorkoutScreen` (walks exercises/sets, adjustable weight/reps,
persists every completed set to Room *immediately*, not just at the end, so progress survives a mid-
workout restart) → `WorkoutSummaryScreen` (opening it marks the session finished and sends it to the phone; its
button only leaves the screen).
The session UUID is generated when navigating and travels in the `activeWorkout` route, so a screen restored
after process death continues the same session (`resumePosition` works out where from its set logs).
`ActiveWorkoutViewModel` queues its database writes so they run in order: the session row before its sets, and
all the sets before the summary opens.

Wear Compose screens use `ScalingLazyColumn`, not a plain `Column` — round watch faces clip content near
the top/bottom of a plain `Column`, which is why `ActiveWorkoutScreen` is built the way it is.
