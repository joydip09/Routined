# Routined

Routined is an Android routine app under development. A user-selected Markdown file is the source of truth for courses, faculty and recurring classes. Editing the file should update the app after synchronization, without requiring an account or server.

> **Status:** Early development. A v1 Markdown file can be selected, validated and cached; Today shows current/next classes and a weekly routine view is available. Reminders, widgets and settings are not implemented yet.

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

Kotlin, Jetpack Compose, Material 3, Room, DataStore, Glance widgets, Android document picker, AlarmManager and local notifications. A CommonMark-compatible parser with table support is planned. Actual library and build-tool versions will be selected and checked for compatibility during setup. Android Studio and an emulator are not required.

## Storage and tool policy

Keep project files and build outputs in the project directory. Reuse the installed JDK, ADB, Android SDK and Gradle; build tools and their caches do not need to be isolated in the repository. Machine-specific configuration must stay untracked. Track the Gradle wrapper when it is created.

## Phone

Use a physical Android device for installation, UI, notification and widget testing. Confirm it is authorized with `adb devices -l` before testing.

## Documentation

- [DESIGN.md](DESIGN.md): finalized baseline design decisions and current scope.
- [FORMAT.md](FORMAT.md): versioned Markdown format and fictional example.
- [PLAN.md](PLAN.md): development phases and acceptance criteria.
- [ARCHITECTURE.md](ARCHITECTURE.md): design, data flow and tool locations.
- [TODO.md](TODO.md): actionable work, including unresolved decisions.

## Build

With a compatible Android SDK and JDK installed, run `./gradlew :app:testDebugUnitTest :app:assembleDebug`. Set the SDK location locally through the standard Android SDK configuration; do not commit machine-specific configuration. The debug APK is generated under the app module's build outputs.
