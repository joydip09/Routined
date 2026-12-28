# Routined

A planned, personal, local-first Android routine app. A user-selected Markdown file is the source of truth for courses, faculty and recurring classes. Editing the file should update the app after synchronization, without requiring an account or server.

> **Status:** App planning only; no app or project build scripts exist yet. Android command-line tools and Gradle are installed on the system for future development.

## Intended features

- Today dashboard with current and upcoming classes, time, location and lecturers.
- Day/week routine, course details and faculty directory.
- Local notification 10 minutes before each class by default; configurable lead time.
- Compact and expanded home-screen widgets showing current/next class, sharing the app's theme.
- Settings for selecting the Markdown file, synchronization, reminders, display and theme.
- Last-valid cached schedule and useful errors if the source cannot be read or validated.

The Markdown format will be specified and versioned before implementation. The supplied routine is the reference for an importer, but the app will not promise to understand arbitrary Markdown. Consecutive identical lab periods should become one class when unambiguous; distinctions such as `+` and `/` in lecturer names must be preserved until their meaning is established.

**Privacy:** Do not commit real routine files, contacts, credentials, signing keys or machine-specific configuration. The ignore rules cover common generated and sensitive files, but review the files and Git diff before every push; ignore rules cannot detect every private document or protect against force-adds.

## Planned stack

Kotlin, Jetpack Compose, Material 3, Room, DataStore, Glance widgets, Android document picker, AlarmManager and local notifications. A CommonMark-compatible parser with table support is planned. Actual library and build-tool versions will be selected and checked for compatibility during setup. Android Studio and an emulator are not required.

## Storage and tool policy

Keep project files and build outputs in the project directory. Reuse the installed JDK, ADB, Android SDK and Gradle; build tools and their caches do not need to be isolated in the repository. Machine-specific configuration must stay untracked. Track the Gradle wrapper when it is created.

## Phone

Use a physical Android device for installation, UI, notification and widget testing. Confirm it is authorized with `adb devices -l` before testing.

## Documentation

- [PLAN.md](PLAN.md): development phases and acceptance criteria.
- [ARCHITECTURE.md](ARCHITECTURE.md): design, data flow and tool locations.
- [TODO.md](TODO.md): actionable work, including unresolved decisions.

The app project and build scripts have not yet been created.
