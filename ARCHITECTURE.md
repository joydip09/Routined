# Architecture

## Scope and principles

Routined is a personal, offline-first Android app. The selected Markdown document is authoritative; cached data is derived and replaceable. The app should remain useful with its last valid schedule when the document is offline, inaccessible or invalid, and must make that stale state visible.

## Current components

1. **Presentation:** Kotlin + Jetpack Compose screens using Material 3. Main destinations are Today, Routine, Courses/Faculty and Settings. State is currently held by `MainActivity`, not ViewModels.
2. **Domain:** pure Kotlin models and operations for class intervals, recurrence, time zones, current/next class and conflict checks.
3. **Source and parser:** Android Storage Access Framework document URI with persisted read access; provider stream -> CommonMark/GFM tables -> versioned schema validation. The v1 format is documented in FORMAT.md.
4. **Storage:** an atomic last-valid raw Markdown snapshot and Android shared preferences. `SyncRequestGate` prevents obsolete concurrent reads replacing newer selections. Room and DataStore are deferred, not present.
5. **Notifications:** schedule one alarm per class event with configurable offset, default 10 minutes. Restore/reconcile alarms on data and configuration changes, reboot and relevant clock/timezone changes. Respect notification/exact-alarm permissions; communicate failure or inexact fallback.
6. **Widgets:** Glance reads persisted schedule/theme, renders current/next class and links to the app. Update on relevant schedule/settings changes and class boundaries, subject to launcher/OS restrictions. Widget is not the authoritative data source.

## Data flow and failure behavior

```text
Markdown document -> read -> parse -> validate -> atomic raw Markdown snapshot
                                             -> alarm reconciliation
                                             -> widget refresh
Snapshot + preferences -> dashboard / routine / widget
```

Read and parse off the main thread. On successful refresh, replace the valid snapshot then reconcile alarms and widget; on failure, retain the old snapshot and present the error and last successful sync. Handle the case where the source changes again during processing, and make reconciliation idempotent. Keep permission and source-read errors distinct from schema errors.

A file provider may not signal changes reliably in the background. Refresh on document selection, app launch/resume and manual request; only add background refresh after verifying provider and OS behavior. State clearly that the widget and reminders can lag behind an external edit until a successful refresh.

## 0.5.0 scheduling

`Schedule.lessonsOn` masks vacation dates before returning any weekly or dated classes. The timeline jumps past long vacations. Alert planners check the trigger date separately from the class date. The wake planner selects only the earliest session of each eligible day; stored skipped/fired dates prevent duplicates. A five-minute snooze is revalidated against that session.

The scheduler reconciles per-class reminders, one first-class wake-up and one widget boundary independently. On normal refresh it reuses matching pending intents; system recovery events force re-registration. The wake service is private, holds a bounded wake lock during alarm playback and stops audio and vibration on exit. Regular reminders may use inexact delivery; first-class alarms never silently downgrade.

## Schedule semantics

- Explicit 24-hour times, schedule timezone and term dates are required; the term end is optional and inclusive.
- Preserve different lecturer relations (`+`, `/`) and unresolved entries such as `X`; do not silently invent meanings.
- v1 represents each entire class or lab as one row; it does not merge rows. An older grid must be converted explicitly.
- Overnight or overlapping sessions are rejected. Days off, dated edits, local cancellations and inclusive vacation dates are explicit; no public holiday calendar is inferred.

## Command-line build environment

Develop using the Android SDK command-line tools, a compatible JDK and Gradle. Use the system ADB and a physical device; neither Android Studio nor an emulator is required. Choose compatible SDK, plugin and Gradle versions and use a project Gradle wrapper, retaining its scripts, JAR and configuration in version control. Keep machine-specific SDK configuration, caches, signing keys and build outputs out of version control. Tool and dependency caches may grow outside the repository.

Test executable permissions, file locking, symbolic links, case sensitivity and performance on the actual project filesystem; do not assume full POSIX behavior.

## Performance and security

Show cached data first; do not block initial rendering on reading or parsing a document. Measure time to usable dashboard on a release-like physical-device build and distinguish cold and warm starts. The <0.5-second startup target is a benchmark goal, not a guarantee.

Minimize stored permissions and do not upload user data. Treat Markdown and contact information as potentially private; avoid committing real contact data and keystores. Keep signing keys out of version control and back them up separately if needed.
