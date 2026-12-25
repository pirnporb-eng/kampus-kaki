# Changelog

All notable changes to Kampus Kaki are listed here, newest first. The layout follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

| Version | Date | Main change | Code |
| --- | --- | --- | --- |
| [1.6.5](#165---2026-12-25) | 2026-12-25 | Compact overdue list | [`711db6f`][c165] |
| [1.6.4](#164---2026-12-25) | 2026-12-25 | Overdue work, data format 3, less background work | [`488d7c4`][c164] |
| [1.6.3](#163---2026-12-24) | 2026-12-24 | Sign-in can no longer hang | [`155cb5e`][c163] |
| [1.6.2](#162---2026-12-24) | 2026-12-24 | Loading state after sign-in | [`18c8a9e`][c162] |
| [1.6.1](#161---2026-12-23) | 2026-12-23 | Keyboard, contrast and large text fixes | not kept |
| [1.6](#16---2026-12-23) | 2026-12-23 | Separate data for each account | not kept |
| [1.5](#15---2026-12-22) | 2026-12-22 | Daily check-ins, stronger notifications, data format 2 | not kept |
| [1.4](#14---2026-12-22) | 2026-12-22 | Firebase sync, new name, release build | not kept |
| [1.3](#13---2026-12-21) | 2026-12-21 | Buses, mascot, subject styles | [`27e6cd0`][c13] |
| [1.2](#12---2026-12-21) | 2026-12-21 | More task types | not kept |
| [1.1](#11---2026-12-20) | 2026-12-20 | Marks and timetable | not kept |
| [1.0](#10---2026-12-20) | 2026-12-20 | First version | not kept |

**About the versions marked "not kept".** Their source was deleted before this repository was created. Their entries come from the release notes written at the time, and from the next version whose code was kept (1.3 for 1.0 to 1.2, and 1.6.2 for 1.4 to 1.6.1). They have less detail, and the exact lines that changed can no longer be shown. All the code was uploaded together on 2026-12-25, so the commit dates differ from the dates in this file.

## [Unreleased]

### Planned
- Turn on R8 (`isMinifyEnabled`) for the release build, so the shipped code is smaller and harder to read. Google sign-in has to be tested again on a real phone afterwards.
- Replace the development signing key before the app is shared widely. Everyone will have to reinstall once, and Firebase will need the new SHA-1.

## [1.6.5] - 2026-12-25

`versionCode 12` · [code][c165] · [all changes since 1.6.4][d165]

The overdue cards from 1.6.4 took up most of the home screen. This version keeps their features in the compact list from before.

### Changed
- Overdue work uses the same rows as the other lists, with a label such as "2 days late". `OverdueRow` replaces `OverdueCard` in `ui/OverdueSection.kt` and reuses `DeadlineRow`.
- Submitted, New due date and Missed it show only on the row that was tapped. `HomeScreen` remembers which one is open in `openedId`, saved with `rememberSaveable` so it survives a screen rotation.
- On an opened row, a pencil that opens the edit page replaces the tick box, because Submitted already does what the tick box does.
- The overdue list sits directly above the other lists again.
- `HomeScreen.kt`: the heading and row layout moved to one shared `section()` function, used by every list.

### Removed
- The red summary card (`OverdueSummary`).

### Compatibility
- Saved data and sync are unchanged (still data format 3).

## [1.6.4] - 2026-12-25

`versionCode 11` · [code][c164] · [all changes since 1.6.3][d164]

### Added
- **Overdue work.** Late work shows how late it is and has three actions: Submitted, New due date and Missed it. The rules are in the new `logic/Overdue.kt`. Quizzes and exams never count as overdue, because students sit for them instead of handing them in.
- **Overdue reminder.** One notification a day at 6 PM while something is late, on its own `overdue` channel. The time and the switch are in Settings. It disappears once nothing is late.
- **Missed list with Undo.** `Deadline.isMissed` marks work that will not be handed in, and `Deadline.isOpen` now means "not done and not missed".
- 10 unit tests, most of them in the new `OverdueTest.kt`.

### Changed
- Missed work earns 0 of its weightage until marks are typed in (`earnedPercent` in `logic/Marks.kt`). It also ends the on-time streak.
- The daily check-ins leave out late work while the overdue reminder is on, so it is not repeated in every notification.
- Changing the due date of missed work makes it open again, and its reminders start again.

### Performance
- The live Firestore listener closes when the app leaves the screen and opens again on return (`SyncManager.pause()`, called from `MainActivity.onStop`). Before, the app could hold its connection open in the background. Reminders are not affected, because they use alarms and not the internet.

### Compatibility
- **Data format 3.** New saved fields: `isMissed` on each deadline, and `overdueReminder`. Older files still load, with nothing missed and the reminder on at 6 PM.
- **Update every phone that uses the same account.** Once 1.6.4 has saved to an account, 1.6.3 and older stop syncing with it and ask for an update. This keeps an old version from erasing the new fields.

## [1.6.3] - 2026-12-24

`versionCode 10` · [code][c163] · [all changes since 1.6.2][d163]

### Fixed
- **Signing in without internet hung forever.** The app waited for Google and Firebase with no time limit, so the sign-in button stayed grey. Every step now has a limit:

  | Step | Limit | Where |
  | --- | --- | --- |
  | Check that the internet really works | 6 s | `sync/InternetCheck.kt` |
  | Google's account sheet does not appear | 10 s | `Account.askGoogle` |
  | Firebase does not answer | 15 s | `Account.finishSignIn` |

- **A sign-in could finish after the app had stopped waiting for it.** That account would then have opened by itself and taken the data on the phone. `AppViewModel.dropUnfinishedSignIn` now signs it out again.

### Added
- `InternetCheck` looks for a connection first, then requests Google's `generate_204` page. This also catches Wi-Fi that is connected but has no internet.
- A Cancel button and a progress bar while signing in, and a separate message for each problem.

### Changed
- `INTERNET` and `ACCESS_NETWORK_STATE` are now written in the app's own manifest. Firebase already added both, so the app asks for nothing new.
- The admin login in the test app uses the same steps as Google sign-in.

### Compatibility
- Saved data and sync are unchanged (data format 2).

## [1.6.2] - 2026-12-24

`versionCode 9` · [code][c162] · [all changes since 1.3][d162]

The comparison link also covers 1.4 to 1.6.1, because their code was not kept.

### Added
- A loading page between signing in and the home screen, shown until the online data has arrived (`AppViewModel.isLoadingAccount`). Normal starts skip it, because the phone already has the data.
- "Try again" and "Back to the welcome page" when loading is slow or fails. If the phone already has the account's data, it can be used right away.

### Fixed
- **A failed load could look like a new account** and send the student to setup, which put their online data at risk. An error no longer ends the loading state, so setup only opens after the server has answered.

### Known issues
- Sign-in had no time limit and could hang without internet. Fixed in 1.6.3.

## [1.6.1] - 2026-12-23

*Code not kept. Based on the release notes and the 1.6.2 code.*

### Fixed
- The keyboard covered text boxes on the welcome, setup and Settings pages. They now use `imePadding()`, like the edit pages already did.
- Dark mode contrast: chosen buttons, the selected tab and the Add button now have their own colour in each look (`darkLook` in `ui/Theme.kt`).
- Long names and titles were cut off too early.
- Buttons, dates and times were squashed with large text or on small phones. Above a font scale of 1.2, items that sat side by side go under each other (`isLargeText`).

### Changed
- Empty tabs show the mascot with a message.
- The Add button shrinks to a "+" while scrolling. The shared pieces are in `ui/Shared.kt`.

## [1.6] - 2026-12-23

*Code not kept. Based on the release notes and the 1.6.2 code.*

### Security
- **Two accounts on one phone shared the same data.** In 1.4 and 1.5, signing in with a second account copied the first account's data into it. Each account now has its own file, `accounts/<id>.json`, and signing out also removes that account's reminders from the phone.

### Added
- A welcome page on first start and after signing out. New accounts go to setup, and accounts with data go straight to their home screen.
- "Use without an account". Anything added that way moves into the next account that signs in.
- Background setting: Same as phone, Light or Dark. It is saved per phone and does not sync.
- A subject's colour and icon can be picked while adding a deadline or a class.
- "Erase this account's data" in Settings, under Online sync.

### Changed
- More subject names get a matching icon, including Malay ones such as Kimia, Fizik and Bengkel (`logic/SubjectStyles.kt`).

### Compatibility
- Data from before 1.6 moves once, into the account that synced last on that phone. Changes that were not online yet are kept through a sign-out.

## [1.5] - 2026-12-22

*Code not kept. Based on the release notes and the 1.6.2 code.*

### Added
- Four daily check-ins (7 AM, 12 PM, 5 PM and 10 PM) with the classes left and what is due next. Each can be moved or turned off. One that is more than an hour late is skipped (`logic/CheckIns.kt`).
- "Will reminders ring?" in Settings. `reminders/PhoneCheck.kt` looks at notification permission, silent channels, exact alarms, battery limits, silent mode and Do Not Disturb, and links to the phone setting that fixes each one.
- PNG launcher icons and a large notification icon, as an attempt to show the logo on Huawei watches. It is not confirmed that this works.

### Changed
- Every type of reminder now vibrates and pops up. Android does not change a channel that already exists, so the channels have new ids (such as `deadlines2`) and the old ones are deleted. A sound chosen for an old channel has to be set again.

### Fixed
- **A delayed reminder was lost if the app was opened first.** Opening the app marked all reminders up to that moment as checked, without showing them. `ReminderScheduler.catchUp` now shows what is due before it sets the next alarm.

### Compatibility
- **Data format 2**, which adds `checkIns`. Older files get the normal four check-ins. Phones that share an account should all have 1.5 or newer.

## [1.4] - 2026-12-22

*Code not kept. Based on the release notes and the 1.6.2 code.*

The app was renamed from Task Checker to **Kampus Kaki**, with a new icon. The package is still `com.joe.week14`, so it installs as an update.

### Added
- **Online sync** with Firebase (Google sign-in through Credential Manager, and Cloud Firestore). The phone keeps a full copy, so the app still works offline.
  - Each student has one document, `users/{uid}`, saved in a transaction so two phones cannot overwrite each other.
  - Conflicts use a three-way merge against the last synced copy (`logic/Merge.kt`). When both sides changed the same thing, the phone wins, except on its first sync, when the online copy wins.
- "Welcome, (name)" on the home screen, which can be edited.
- Bus types: Hop On Campus, Kampus Teknologi and Emerald Park.
- A real notification test. It sends the student's own next reminders through an alarm after 10 seconds, without touching the normal reminders.
- A separate test app (`com.joe.week14.test`) that installs next to the real one. Its admin login exists only in `src/debug`, and no password is in the code.

### Changed
- The Bus page draws its short list all at once instead of row by row while scrolling, which was slow.

### Security
- The app is now shipped as a release build. The earlier debug builds let someone with an unlocked phone and a USB cable read the app's data.
- Firestore rules let each signed-in student read and write only their own document, and limit its fields and size (`firebase/firestore.rules`).
- `protobuf-javalite` is set to 3.25.5, which fixes a known security problem in the version Firebase used.
- Phone backups contain only the app's own data files and no sign-in details (`xml/backup_rules.xml`). Unencrypted web traffic is blocked.

### Known issues
- Two accounts on the same phone shared data. Fixed in 1.6.

## [1.3] - 2026-12-21

`versionCode 4` · [code][c13]

This is the oldest version whose code was kept, so there is no comparison with 1.2.

### Added
- **Bus tab** with UTeM's Semester 1 2026/2027 times, a countdown to the next bus, and reminders 30 and 15 minutes before. Only the 7:15 AM Satria bell is on at first. Bus reminders ring only in W1 to W14 (`logic/UtemBuses.kt`).
- W1 to W14 progress ring, and header colours that change from morning to night.
- Kaki the mascot, with four moods based on what is due (`logic/Mascot.kt`), plus confetti and an on-time streak.
- A colour and an icon for each subject.
- Jokes in reminders, after what is due and when. They can be turned off.

### Changed
- The target grade is picked from a dropdown.

### Compatibility
- Adds `styles`, `buses`, `busLeadTimes`, `isFunny` and `doneAt` to the saved file. Older files still load.

### Known issues
- Slow scrolling on the Bus page. Changed in 1.4.
- Shipped as a debug build. Fixed in 1.4.

## [1.2] - 2026-12-21

*Code not kept, and only a few details are known.*

### Added
- Task types: midterm test, lab test and tutorial. A tutorial has reminders but no marks, so it does not count toward the grade.

### Changed
- The task type is picked from a dropdown instead of a row of buttons.

### Compatibility
- Deadlines saved by 1.0 still load. Changing marked work into a tutorial removes its marks.

## [1.1] - 2026-12-20

*Code not kept. Based on the release notes and the 1.3 code.*

The app was renamed from Week14 to **Task Checker**.

### Added
- **Marks.** Weightage and marks for each piece of work, a running total, and the UTeM grade scale (`logic/Grades.kt`).
- **Target grade.** Each subject has a goal, 80 plus 5 spare marks at first, and the app works out what is needed on the final exam or final assessment. Unmarked coursework is assumed to reach the goal (`finalNeed` in `logic/Marks.kt`).
- **Timetable.** Weekly classes with rooms, and reminders 1 hour and 30 minutes before. No class reminders during the mid-semester break or after W14.
- Spring animations for pages, rows and bars (`ui/Motion.kt`).

### Compatibility
- Files saved by 1.0 still load. Missing marks stay empty, and class reminders start with the normal times.

## [1.0] - 2026-12-20

*Code not kept. Based on the release notes and the 1.3 code.*

The first version, named **Week14**.

### Added
- Deadlines for assignments, quizzes, tests, lab reports and projects, with reminders 3 days, 1 day and 3 hours before.
- W1 to W14 progress with an optional mid-semester break (`logic/SemesterCalendar.kt`).
- Final papers with a countdown and extra reminders 2 weeks and 1 week before.
- A weekly "update your schedule" reminder, on Sunday at 8 PM at first.
- Three looks (Navy, Forest and Berry), dark mode and a test notification.
- Offline storage in one JSON file. Reminders use a single alarm for whatever comes next, and any missed while the phone was off show after a restart.

[Unreleased]: https://github.com/pirnporb-eng/kampus-kaki/compare/711db6f90c292ddb60fc3289e0b48797337a264c...main
[1.6.5]: https://github.com/pirnporb-eng/kampus-kaki/tree/711db6f90c292ddb60fc3289e0b48797337a264c
[1.6.4]: https://github.com/pirnporb-eng/kampus-kaki/tree/488d7c427279ec072589ffb0ba8a1262d08ec054
[1.6.3]: https://github.com/pirnporb-eng/kampus-kaki/tree/155cb5e94fce1d049b4d2e0d4041c6cdd18c2456
[1.6.2]: https://github.com/pirnporb-eng/kampus-kaki/tree/18c8a9edabf8b83d355ff74672de4284625c082a
[1.3]: https://github.com/pirnporb-eng/kampus-kaki/tree/27e6cd0d3c760bff6299b0038349754b89fcc4a4
[c165]: https://github.com/pirnporb-eng/kampus-kaki/tree/711db6f90c292ddb60fc3289e0b48797337a264c
[c164]: https://github.com/pirnporb-eng/kampus-kaki/tree/488d7c427279ec072589ffb0ba8a1262d08ec054
[c163]: https://github.com/pirnporb-eng/kampus-kaki/tree/155cb5e94fce1d049b4d2e0d4041c6cdd18c2456
[c162]: https://github.com/pirnporb-eng/kampus-kaki/tree/18c8a9edabf8b83d355ff74672de4284625c082a
[c13]: https://github.com/pirnporb-eng/kampus-kaki/tree/27e6cd0d3c760bff6299b0038349754b89fcc4a4
[d165]: https://github.com/pirnporb-eng/kampus-kaki/compare/488d7c427279ec072589ffb0ba8a1262d08ec054...711db6f90c292ddb60fc3289e0b48797337a264c
[d164]: https://github.com/pirnporb-eng/kampus-kaki/compare/155cb5e94fce1d049b4d2e0d4041c6cdd18c2456...488d7c427279ec072589ffb0ba8a1262d08ec054
[d163]: https://github.com/pirnporb-eng/kampus-kaki/compare/18c8a9edabf8b83d355ff74672de4284625c082a...155cb5e94fce1d049b4d2e0d4041c6cdd18c2456
[d162]: https://github.com/pirnporb-eng/kampus-kaki/compare/27e6cd0d3c760bff6299b0038349754b89fcc4a4...18c8a9edabf8b83d355ff74672de4284625c082a
