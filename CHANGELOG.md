# Changelog

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Planned
- Enable R8 for release builds
- Move to a dedicated release signing key

## [1.6.9] - 2026-12-27

Test release for the What's new list on the update card. No code changes since 1.6.8.

## [1.6.8] - 2026-12-27

### Added
- What's new list on the update card, taken from the release notes (up to four points)

### Changed
- Update check runs every time the app opens instead of once a day
- File size and digest are read again right before a download, so a replaced release file still installs
- Later hides the update card until the app is opened again, not until the next version

### Fixed
- The update card did not show for a new release until the next day, unless Check for updates was used

The 1.6.7 APK was rebuilt with these changes, without the What's new list.

## [1.6.7] - 2026-12-27

### Added
- In-app updates from GitHub releases, with download progress, cancel and retry
- App version and a Check for updates button in Settings
- Unit tests for version comparison and release parsing

### Security
- Updates are checked against the SHA-256 digest, package name, version code and signing key before they are installed

### Compatibility
- 1.6.6 and older have no updater. Install this version manually once.

## [1.6.6] - 2026-12-26

### Changed
- Deadline reminders that fire together are grouped into one notification, with a line for each deadline
- Deadline reminders between 10 PM and 7 AM fire at 10 PM instead
- A check-in due at the same time is merged into the deadline notification
- The real notification test in Settings shows the grouped version

### Fixed
- Work due at 11:59 PM or midnight sent its reminders around midnight

## [1.6.5] - 2026-12-25

### Changed
- Overdue items use the same compact rows as the rest of the home screen, with a "2 days late" label
- Submitted, New due date and Missed it only show on the selected row
- Overdue list moved directly above the other lists

### Removed
- Overdue summary card

## [1.6.4] - 2026-12-25

### Added
- Overdue section with Submitted, New due date and Missed it actions
- Daily overdue reminder at 6 PM, configurable in Settings
- Missed list with undo
- Unit tests for the overdue rules

### Changed
- Missed work counts as 0 until marks are entered, and ends the on-time streak
- Check-ins skip overdue items while the overdue reminder is on
- Changing the due date of a missed item reopens it

### Fixed
- Firestore listener stayed open while the app was in the background

### Compatibility
- Data format 3. Devices on 1.6.3 or older must update before they can sync with an account saved by this version.

## [1.6.3] - 2026-12-24

### Added
- Cancel button and progress bar while signing in
- Separate error messages for no internet, Google and Firebase failures

### Changed
- `INTERNET` and `ACCESS_NETWORK_STATE` are declared in the app manifest

### Fixed
- Sign-in hung without a working connection. It now checks the connection first (6 s) and times out on Google (10 s) and Firebase (15 s).
- A cancelled or timed out sign-in could still complete later and replace the data on screen

## [1.6.2] - 2026-12-24

### Added
- Loading screen after sign-in, with retry and back options

### Fixed
- A failed load was treated as a new account and opened setup

### Known issues
- Sign-in can hang without internet. Fixed in 1.6.3.

## [1.6.1] - 2026-12-23

### Changed
- Empty tabs show the mascot and a short message
- The add button collapses to an icon while scrolling

### Fixed
- Keyboard covered text fields on the welcome, setup and Settings screens
- Low contrast on selected buttons, tabs and the add button in dark mode
- Long names and titles were cut off
- Layout broke with large text and on small screens

## [1.6] - 2026-12-23

### Added
- Welcome screen on first launch and after signing out
- Use without an account. Local data moves to the next account that signs in.
- Background setting: same as phone, light or dark
- Pick a subject's colour and icon while adding a deadline or class
- Erase account data from Settings

### Changed
- More subject names get a matching icon, including Malay ones

### Security
- Accounts on the same phone shared one data file. Each account now has its own.

## [1.5] - 2026-12-22

### Added
- Daily check-ins at 7 AM, 12 PM, 5 PM and 10 PM, configurable in Settings
- "Will reminders ring?" check for notification, alarm, battery and sound settings
- PNG launcher icons and a large notification icon for watches

### Changed
- All reminders vibrate and show as heads-up notifications. Channel IDs changed, so custom notification sounds need to be set again.

### Fixed
- Delayed reminders were dropped if the app was opened first

### Compatibility
- Data format 2

## [1.4] - 2026-12-22

### Added
- Online sync with Google sign-in and Cloud Firestore
- Editable name on the home screen
- Bus types: Hop On Campus, Kampus Teknologi and Emerald Park
- Real notification test that goes through an alarm
- Separate debug app with its own application ID

### Changed
- Renamed from Task Checker to Kampus Kaki, with a new icon
- Distributed as a release build

### Fixed
- Slow scrolling on the Bus tab

### Security
- Firestore rules limited to the signed-in user's document
- `protobuf-javalite` updated to 3.25.5
- Sign-in data excluded from backups, cleartext traffic disabled

### Known issues
- Accounts on the same phone share data. Fixed in 1.6.

## [1.3] - 2026-12-21

### Added
- Bus tab with the UTeM timetable for Semester 1 2026/2027, a countdown and reminders
- Semester progress ring and a header that changes with the time of day
- Kaki the mascot, confetti and on-time streaks
- Colours and icons for subjects
- Optional jokes in reminders

### Changed
- Target grade is picked from a dropdown

## [1.2] - 2026-12-21

### Added
- Midterm test, lab test and tutorial task types. Tutorials are not graded.

### Changed
- Task type is picked from a dropdown

## [1.1] - 2026-12-20

### Added
- Marks, weightage and the UTeM grade scale
- Target grade per subject, with the score needed on the final
- Weekly timetable with class reminders
- Page and list animations

### Changed
- Renamed from Week14 to Task Checker

## [1.0] - 2026-12-20

### Added
- Deadlines with reminders 3 days, 1 day and 3 hours before
- W1–W14 progress with an optional mid-semester break
- Final papers with a countdown and earlier reminders
- Weekly reminder to update the schedule
- Navy, Forest and Berry colour schemes, dark mode

---

The original source for 1.0–1.2 and 1.4–1.6.1 is no longer available.

[Unreleased]: https://github.com/pirnporb-eng/kampus-kaki/compare/v1.6.9...main
[1.6.9]: https://github.com/pirnporb-eng/kampus-kaki/compare/v1.6.8...v1.6.9
[1.6.8]: https://github.com/pirnporb-eng/kampus-kaki/compare/v1.6.7...v1.6.8
[1.6.7]: https://github.com/pirnporb-eng/kampus-kaki/compare/v1.6.6...v1.6.7
[1.6.6]: https://github.com/pirnporb-eng/kampus-kaki/compare/bd233a5...v1.6.6
[1.6.5]: https://github.com/pirnporb-eng/kampus-kaki/compare/c8d3ba3...bd233a5
[1.6.4]: https://github.com/pirnporb-eng/kampus-kaki/compare/31c4b91...c8d3ba3
[1.6.3]: https://github.com/pirnporb-eng/kampus-kaki/compare/v1.6.2...31c4b91
[1.6.2]: https://github.com/pirnporb-eng/kampus-kaki/releases/tag/v1.6.2
[1.3]: https://github.com/pirnporb-eng/kampus-kaki/releases/tag/v1.3
