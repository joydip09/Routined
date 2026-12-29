# Routined

Routined is an Android routine app under development. A user-selected Markdown file is the source of truth for courses, faculty and recurring classes. Editing the file should update the app after synchronization, without requiring an account or server.

> **Personal release 0.4.0.** See [release notes](docs/RELEASE-0.4.0.md), [test results](docs/TESTING.md) and [remaining work](TODO.md). Not published.

Use the optional [Changes table](FORMAT.md) for cancellations, room changes and makeup classes. Settings → Class reminders shows the next planned alert. On Details (4×2), tap the main card for the displayed class or the Next line for the following one. If an edit fails, correct the reported row and tap Retry.

Under **Settings → Appearance**, choose System, Light or Dark. The separate **System** color palette follows the device on Android 12 and later. Choose Ocean, Violet, Forest or Coral to override colors without changing brightness. Older Android versions default to Ocean. Live widgets share these settings.

## Intended features

- Today dashboard with current and upcoming classes, time, location and lecturers.
- Day/week routine, course details and faculty directory.
- Local notification 10 minutes before each class by default; configurable lead time.
- Compact and expanded home-screen widgets showing current/next class, sharing the app's theme.
- Settings for selecting the Markdown file, synchronization, reminders, display and theme.
- Last-valid cached schedule and useful errors if the source cannot be read or validated.

The versioned Markdown format and a fictional example are in [FORMAT.md](FORMAT.md). Each row is one complete session; the older grid format is not imported automatically.

**Privacy:** Do not commit real routine files, contacts, credentials, signing keys or machine-specific configuration. The ignore rules cover common generated and sensitive files, but review the files and Git diff before every push; ignore rules cannot detect every private document or protect against force-adds.

## Planned stack

Kotlin, Jetpack Compose, Material 3, Glance, Android document picker, AlarmManager, notifications and CommonMark with GFM table support. The current app uses an atomic last-valid Markdown snapshot and local preferences; Room and DataStore are planned rather than implemented. Android Studio and an emulator are not required.

## Storage and tool policy

Keep project files and build outputs in the project directory. Reuse the installed JDK, ADB, Android SDK and Gradle; build tools and their caches do not need to be isolated in the repository. Machine-specific configuration must stay untracked. Track the Gradle wrapper when it is created.

## Phone

Use a physical Android device for installation, UI, notification and widget testing. Confirm it is authorized with `adb devices -l` before testing.

## Documentation

- [docs/TESTING.md](docs/TESTING.md): installed build, verified behavior and a safe phone-testing checklist.
- [DEVELOPMENT.md](DEVELOPMENT.md): developer handoff, source map, build and verification.
- [DESIGN.md](DESIGN.md): finalized baseline design decisions and current scope.
- [FORMAT.md](FORMAT.md): versioned Markdown format and fictional example.
- [PLAN.md](PLAN.md): development phases and acceptance criteria.
- [ARCHITECTURE.md](ARCHITECTURE.md): design, data flow and tool locations.
- [TODO.md](TODO.md): actionable work, including unresolved decisions.

## Build

With a compatible Android SDK and JDK installed, run `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease`. Set the SDK location locally through the standard Android SDK configuration; do not commit machine-specific configuration. Gradle produces an unsigned release APK; a stable release signing key must be configured separately. A debug-key-signed release build is for personal testing only and is not a production signing solution.

## Using reminders and widgets

Choose a v1 routine file from Settings. Reminders default to 10 minutes before a class; select the desired lead time in Settings. When needed, the app explains notification and precise-alarm access; Android controls the actual permissions. Settings also offers access to these controls. If precise alarms are unavailable, Android may deliver alarms late; reminders that arrive after class starts are discarded. External Markdown edits are detected on app resume or manual refresh, not continuously.

The launcher offers Strip (4×1), Details (4×2), Studio (3×2), and Compact (2×2). The widgets follow app theme settings. Picker previews show fictional sample data and a fixed dark theme; live widgets reflect the selected routine and app theme. Launcher cell dimensions and Android background scheduling may vary.
