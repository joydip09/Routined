# Architecture

## Scope and principles

Routined is a personal, offline-first Android app. The selected Markdown document is authoritative; cached data is derived and replaceable. The app should remain useful with its last valid schedule when the document is offline, inaccessible or invalid, and must make that stale state visible.

## Planned components

1. **Presentation:** Kotlin + Jetpack Compose screens using Material 3 and ViewModels. Main destinations: Today, Routine, Courses/Faculty and Settings. UI state includes loading, stale data, permissions and validation issues.
2. **Domain:** pure Kotlin models and operations for class intervals, recurrence, time zones, current/next class, conflict checks and normalized lab blocks. Keep this testable without Android.
3. **Source and parser:** Android Storage Access Framework document URI with persistable read permission when supported; provider stream -> CommonMark-compatible parser with table support -> versioned schema validation -> normalized domain model. Format is still to be specified.
4. **Repository and storage:** repository coordinates source and Room cache. Commit only a fully valid revision atomically; store source URI, last-success timestamp and content identity as appropriate. DataStore holds user preferences, including reminder and theme settings. Cache can be regenerated from the source.
5. **Notifications:** schedule one alarm per class event with configurable offset, default 10 minutes. Restore/reconcile alarms on data and configuration changes, reboot and relevant clock/timezone changes. Respect notification/exact-alarm permissions; communicate failure or inexact fallback.
6. **Widgets:** Glance reads persisted schedule/theme, renders current/next class and links to the app. Update on relevant schedule/settings changes and class boundaries, subject to launcher/OS restrictions. Widget is not the authoritative data source.

## Data flow and failure behavior

```text
Markdown document -> read -> parse -> validate -> normalized schedule
                                              -> atomic Room cache
                                              -> alarm reconciliation
                                              -> widget refresh
Room cache + settings -> dashboard / routine / widget
```

Read and parse off the main thread. On successful refresh, replace the valid snapshot then reconcile alarms and widget; on failure, retain the old snapshot and present the error and last successful sync. Handle the case where the source changes again during processing, and make reconciliation idempotent. Keep permission and source-read errors distinct from schema errors.

A file provider may not signal changes reliably in the background. Refresh on document selection, app launch/resume and manual request; only add background refresh after verifying provider and OS behavior. State clearly that the widget and reminders can lag behind an external edit until a successful refresh.

## Schedule semantics to settle

- Explicit 24-hour times, schedule timezone and term dates; dates and local class times must be interpreted together.
- Preserve different lecturer relations (`+`, `/`) and unresolved entries such as `X`; do not silently invent meanings.
- Merge contiguous class periods only when course, location, lecturer relationship and other relevant fields match unambiguously. Gaps and different metadata require explicit handling.
- Define overlapping classes, midnight boundaries, holiday/cancellation exceptions and daylight-saving transitions. Initial weekly recurrence must not imply holiday awareness.

## Command-line build environment

Develop using the Android SDK command-line tools, a compatible JDK and Gradle. Use the system ADB and a physical device; neither Android Studio nor an emulator is required. Choose compatible SDK, plugin and Gradle versions and use a project Gradle wrapper, retaining its scripts, JAR and configuration in version control. Keep machine-specific SDK configuration, caches, signing keys and build outputs out of version control. Tool and dependency caches may grow outside the repository.

Test executable permissions, file locking, symbolic links, case sensitivity and performance on the actual project filesystem; do not assume full POSIX behavior.

## Performance and security

Show cached data first; do not block initial rendering on reading or parsing a document. Measure time to usable dashboard on a release-like physical-device build and distinguish cold and warm starts. The <0.5-second startup target is a benchmark goal, not a guarantee.

Minimize stored permissions and do not upload user data. Treat Markdown and contact information as potentially private; avoid committing real contact data and keystores. Keep signing keys out of version control and back them up separately if needed.
