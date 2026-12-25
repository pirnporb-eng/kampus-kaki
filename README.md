# Kampus Kaki

An Android app for UTeM students. It keeps track of deadlines, final papers, marks, classes and campus buses,
and reminds you before each one.

<img src="docs/home-1.6.5.png" alt="Home screen of Kampus Kaki 1.6.5" width="600">

The newest version is **1.6.5**. [CHANGELOG.md](CHANGELOG.md) lists every improvement since the first version.

## What it does
- Reminds you before submissions, tests, final papers, classes and buses
- Shows how far you are from W1 to W14
- Works out the marks you need on the final for your target grade
- Shows late work and lets you mark it as submitted, moved or missed
- Works without internet, and syncs online if you sign in with Google

## Open it in Android Studio
1. Download this project and open the folder in Android Studio.
2. Wait for Gradle to finish, then press Run. The phone needs Android 14 or newer.

Two private files are left out on purpose:
- **`google-services.json`** connects the app to Firebase. Without it the app still runs, but it cannot sync.
  To turn sync on, copy your own file into the `app` folder. Never upload it.
- **The signing key** proves that an update comes from the same maker. An app you build yourself has a different
  key, so it cannot be installed over the released app.

## Where things are
Everything is in `app/src/main/java/com/joe/week14`.

| Folder | What is in it |
| --- | --- |
| `ui` | The screens |
| `logic` | The rules, such as marks, weeks, buses and overdue work |
| `data` | What the app saves, and how |
| `reminders` | Alarms and notifications |
| `sync` | Google sign-in and online sync |

The tests are in `app/src/test`. The database rules are in `firebase/firestore.rules`.
The folder and package are still named Week14, so that updates keep everyone's saved data.
