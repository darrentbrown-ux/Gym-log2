# Gym Log 2

Rebuild of Gym Log (v1.5.4). Kotlin + Jetpack Compose + Room. New package
(`com.gymlog2.app`) and database (`gym_log2.db`), so it installs side-by-side
with Gym Log 1.

## What's new in 2.0.0

- **First-launch import** — Welcome screen offers to import a JSON backup from
  Gym Log 1 (Settings → Backup in v1), or start fresh. Import is also available
  from Home and Settings at any time.
- **Add exercises mid-workout** — the new exercise appears in the live list
  and the screen scrolls to it; no closing/reopening the workout.
- **New sets pre-fill from the previous set** — weight, reps, duration,
  distance and machine settings are copied; the new set starts uncompleted.
- **Backup round-trip fixed** — v1 dropped preferred setting values
  (`MachineSettingDef.value`) and preset default envelopes (`PresetExercise.notes`)
  on export; both are preserved now, and v1 files import fine.
- **Theme** — teal/amber Material 3 scheme.
- **Release signing** — `assembleRelease` produces a signed, installable
  `app-release.apk` using the debug keystore.

## Features (carried over)

- Exercises in four categories: weight machines, cardio, calisthenics, free weights.
- Per-exercise machine-setting fields (seat height, speed, incline, …) with
  preferred values shown while logging.
- Preset routines with per-set defaults; start a workout from a routine.
- History, rest timer, CSV export, JSON backup/restore.

## Build

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk
./gradlew assembleRelease
# APK -> app/build/outputs/apk/release/app-release.apk
adb install -r app/build/outputs/apk/release/app-release.apk
```

Requirements: JDK 17, Android SDK platform 36 and build-tools 35.0.0.

## Layout

```
app/src/main/java/com/gymlog2/app/
  data/                # Room entities, DAOs, JSON/CSV codecs, repository
  ui/                  # ViewModel, navigation, theme
    components/        # shared composables
    screens/           # one Composable per screen
  MainActivity.kt      # entry point
```

## Stack

- Kotlin 2.0.21, AGP 8.7.3, Gradle 8.9, JDK 17
- Compose BOM 2024.12.01 (Material 3), Room 2.6.1, Navigation Compose 2.8.5
- minSdk 26, targetSdk 36, compileSdk 36
