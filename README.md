# Kampus Kaki

Offline-first Android app for UTeM students. Tracks deadlines, finals, marks, classes and campus buses, and sends a reminder before each one.

[Download](https://github.com/pirnporb-eng/kampus-kaki/releases/latest) · [Changelog](CHANGELOG.md)

<img src="docs/home-1.6.5.png" alt="Kampus Kaki home screen" width="700">

## Features

- Reminders for submissions, tests, finals, classes and buses
- W1–W14 semester progress with mid-semester break support
- Marks tracking with the UTeM grade scale and the score needed on the final
- Overdue list with submit, reschedule and missed actions
- Daily check-ins and a weekly schedule reminder
- Optional sync across devices with Google sign-in
- In-app updates from GitHub releases
- Light and dark themes, three colour schemes

Requires Android 14 (API 34) or newer.

## Tech stack

- Kotlin 1.9, Jetpack Compose, Material 3
- `AlarmManager` for exact reminders
- Local JSON storage with `AtomicFile`
- Firebase Auth and Cloud Firestore for sync, Credential Manager for sign-in
- JUnit 4

## Building

```bash
git clone https://github.com/pirnporb-eng/kampus-kaki.git
cd kampus-kaki
./gradlew assembleDebug
```

Needs JDK 17 and Android SDK 34. The debug build installs as **Kaki Test** (`com.joe.week14.test`), next to the release app.

Sync is off without a Firebase config. To enable it, add your own `google-services.json` to `app/`.

Run the tests:

```bash
./gradlew testDebugUnitTest
```

## Project structure

```
app/src/main/java/com/joe/week14
├── data        models, JSON format, storage
├── logic       weeks, marks, buses, overdue rules, merging (no Android dependencies)
├── reminders   alarms, notifications, phone settings check
├── sync        sign-in, Firestore, sync manager
├── update      update check, download and install
└── ui          Compose screens and theme
```

## How it works

**Reminders.** Only the next alarm is ever scheduled. When it fires, `ReminderScheduler` shows everything that is due and schedules the one after it. Alarms are restored after a reboot or an app update.

**Sync.** The device always holds the full data set. Changes are written locally first, then merged with Firestore using a three-way merge against the last synced copy (`logic/Merge.kt`).

**Updates.** `Updater` checks the latest GitHub release each time the app opens. The APK must match the SHA-256 digest from GitHub, the package name and the signing key, and have a higher version code, before it goes to `PackageInstaller`. The release asset has to be named `KampusKaki-<version>.apk`.

**Data format.** New saved fields must be optional when reading old files. Bump `DATA_FORMAT` in `sync/OnlineCopy.kt` when adding one, so older versions stop syncing instead of dropping it.

## Security

- Firestore rules limit each user to their own document (`firebase/firestore.rules`)
- No cleartext traffic
- `google-services.json` and signing keys are not in the repo
