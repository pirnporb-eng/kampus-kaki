# Kampus Kaki

An offline-first Android app for UTeM students. It keeps track of deadlines, final papers, marks, classes and campus buses, and reminds the student before each one.

**Current version:** 1.6.5 (`versionCode 12`) · **Android:** 14 or newer · [Changelog](CHANGELOG.md)

### [⬇ Download the app (KampusKaki-1.6.5.apk, 10 MB)](https://github.com/pirnporb-eng/kampus-kaki/raw/downloads/KampusKaki-1.6.5.apk)

<img src="docs/home-1.6.5.png" alt="Home screen of Kampus Kaki 1.6.5: the overdue list, an opened task and the light background" width="700">

## Features
- Reminders before submissions, tests, final papers, classes and buses, plus daily check-ins
- W1 to W14 progress, with an optional mid-semester break
- Marks, UTeM grades, and what is needed on the final for a target grade
- Overdue work that can be marked as submitted, moved or missed
- Optional online sync between phones with Google sign-in

## Tech stack

| Part | Used |
| --- | --- |
| Language | Kotlin 1.9.0 |
| Interface | Jetpack Compose (BOM 2024.04.01), Material 3 |
| Storage | One JSON file per account, written with `AtomicFile` |
| Reminders | `AlarmManager` exact alarms and notification channels |
| Sync | Firebase Auth and Cloud Firestore (BOM 33.7.0), Credential Manager 1.3.0 |
| Build | Android Gradle Plugin 8.5.1, Java 17, SDK 34 |
| Tests | JUnit 4 |

## Project structure
Everything is in `app/src/main/java/com/joe/week14`.

| Folder | What is in it |
| --- | --- |
| `ui` | Compose screens and the theme |
| `logic` | Rules with no Android code, such as weeks, marks, buses, overdue work and merging. Most tests cover this folder. |
| `data` | The data model, JSON format and storage |
| `reminders` | The alarm, notifications and the check for phone settings that block reminders |
| `sync` | Sign-in, the internet check and Firestore |

`AppViewModel` connects them. Every change goes through its `change()` function, which saves on the phone, sets the next alarm and then syncs.

Three decisions worth knowing before changing the code:
- **Only one alarm is set at a time**, for the next reminder. When it rings, the app shows what is due and sets the one after it.
- **The phone is always complete.** Firestore holds a copy, and `logic/Merge.kt` does a three-way merge against the last synced state.
- **A new saved field needs a higher `DATA_FORMAT`** in `sync/OnlineCopy.kt`, so that an older app cannot erase it. It also has to be optional when an old file is loaded.

## Build
1. Open the folder in Android Studio and wait for the Gradle sync.
2. Press Run, or use the command line:

```bash
./gradlew assembleDebug        # test app "Kaki Test", installs next to the real one
./gradlew testDebugUnitTest    # 73 unit tests
```

Two private files are left out on purpose:
- **`google-services.json`** connects the app to Firebase. Without it the app builds and runs, but it cannot sync. To turn sync on, put your own copy in the `app` folder. Git ignores it, so it does not get uploaded.
- **The signing key.** A build made on another computer has a different key, so it cannot update the released app.

## Security
- `firebase/firestore.rules` lets each signed-in student read and write only their own document.
- No passwords are in the code. The admin login for testing exists only in the debug build.

## Versions
The number goes up in `app/build.gradle.kts` (`versionCode` and `versionName`), and every release gets an entry in [CHANGELOG.md](CHANGELOG.md). The folder and package are still named Week14, so that updates keep everyone's saved data.
