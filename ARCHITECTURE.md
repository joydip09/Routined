# Architecture

Schema 3 auto-migrates from schema 2. The first transactional read matches legacy history by source, course, date and unambiguous staff snapshot. Attribution is 0 before migration, 1 for known assignments (including an empty list), 2 for manual review. Stable teacher IDs live in `Past`; `StudyState` holds the private minimum and any ongoing transfer snapshot. `Study.kt` resolves the calendar once per report on a worker. `Registers.kt` groups by course and teacher independently of the course total; `Eligibility.kt` compares integer counts at both bounds of incomplete records. `SlidingBar.kt` tracks fractional pager position rather than waiting for selected-tab semantics.

## Scope and principles

One local Room database owns one active semester. Markdown is an optional exchange format, not a live source. A 0.5.x snapshot is read only until the first successful database commit. No account or network is required.

Schema 2 adds `Past`, `Memo` and `StudyState` via Room auto-migration. `Study.kt` resolves dated events through class end, retaining the slot ID, occurrence date and original details across schedule edits. The cutoff prevents a changed series from manufacturing past sessions. Marks and notes use revision-checked transactions. Explicit replacement resets study data or takes it from a validated private archive.

`NoteAlarms.kt` registers only the next personal deadline and groups simultaneous notes. Armed and posted timestamps are local delivery state, not backup data. Class reminders and wake alarms keep separate identities and vacation rules. `DisplayTime.kt` formats presentation only.

## Current components

1. **Presentation:** Kotlin + Jetpack Compose screens using Material 3. Main destinations are Today, Routine, Courses/Faculty and Settings. State is currently held by `MainActivity`, not ViewModels.
2. **Domain:** pure Kotlin models and operations for class intervals, recurrence, time zones, current/next class and conflict checks.
3. **Exchange:** `Transfer` reads classic CommonMark/GFM tables, the Markdown v2 embedded plan and private JSON backups. Android document pickers are used only on request. See [formats](FORMAT.md).
4. **Storage:** `PlannerDb` stores Term, Course, Teacher, Slot, BreakPeriod, Skip and Revision. Ordered teacher IDs and weekly days off are JSON lists on their owning rows. Plan validation checks references before writes. SharedPreferences holds appearance and alarm settings.
5. **Notifications:** schedule one alarm per class event with configurable offset, default 10 minutes. Restore/reconcile alarms on data and configuration changes, reboot and relevant clock/timezone changes. Respect notification/exact-alarm permissions; communicate failure or inexact fallback.
6. **Widgets:** Glance reads persisted schedule/theme, renders current/next class and links to the app. Update on relevant schedule/settings changes and class boundaries, subject to launcher/OS restrictions. Widget is not the authoritative data source.

## Data flow and failure behavior

```text
Editor or confirmed import -> Plan.schedule() -> transaction + pending revision
Room + preferences -> dated schedule -> UI, alarms, widgets
Successful reconciliation -> acknowledge the matching revision
```

Each write checks the expected revision, replaces one small semester and reads it back inside the transaction. Stale writes and validation failures leave the previous semester intact. The revision also records setup progress and any pending preference restore. Reapplying restore settings is idempotent if the process stops between database and preference writes.

`PlannerStore` reads the legacy snapshot only when no revision exists. Conversion retains hidden weekly rows and maps matching cancellations. After confirmation, background consumers use Room without a document URI. Weekly slots use stable IDs; dated replacements mask an original slot/date and can move to another day. A makeup has no origin. Archive hides a directory item from new assignments without deleting its existing sessions.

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

Load Room off the UI thread. Measure time to usable dashboard on a release-like physical-device build and distinguish cold and warm starts. The <0.5-second startup target is a benchmark goal, not a guarantee.

Minimize stored permissions and do not upload user data. Treat Markdown and contact information as potentially private; avoid committing real contact data and keystores. Keep signing keys out of version control and back them up separately if needed.
