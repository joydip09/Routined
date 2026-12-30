# Routined v0.6.0 — Fully standalone, offline planner

**Status: implemented; original design targets below.** See [actual storage model](../ARCHITECTURE.md), [test coverage and remaining checks](TESTING.md), [exchange formats](../FORMAT.md) and [roadmap](../TODO.md). The app stores one semester, ordered teacher IDs on slots and replacement links on dated slots. A whole-week duration resolves to an inclusive end date.

**Release test:** A new user in airplane mode can create a semester, add courses, teachers and classes, change tomorrow’s schedule, set an alarm, restart the phone and continue using the routine without ever choosing a file. An existing user can do the same after migrating, even if the original Markdown document is gone.

## 1. Everyday experience

Keep Today, Routine, Courses and Settings. Do not add a separate administration screen.

| Where | What the user can do |
| --- | --- |
| First launch | Choose **Create routine**, **Import Markdown** or **Restore backup**. Offer **Use saved routine** first if upgrading. Never require a document or notification permission to reach the planner. |
| Setup | Name the semester, confirm timezone and start date, optionally set an inclusive end and days off. Add courses, teachers and classes now or later. Save progress and allow an empty timetable. |
| Today | Keep the countdown, alarm indicator, class details, cancellation and Undo. Provide a useful Add class action when empty. |
| Routine | Choose a weekday or date. Add classes using time pickers, multiple weekdays, course, teacher list, location and type. Create a missing course or teacher inline without losing the draft. |
| Courses | Manage courses and faculty. Show linked sessions before archiving, deleting or reassigning a record. |
| Settings | Edit semester, timezone, holidays, vacation ranges, appearance and alerts. Put import, share and backup under **Data** instead of source status and Refresh. |

For recurring classes, distinguish **Only this date** from **Weekly series**. Show affected dates and exceptions before a series change. Never silently drop exceptions or move an already recorded occurrence. Defer **This and following** series splitting to v0.7.0.

## 2. Local data model

Use Room for routine data, with one active semester in v0.6.0. Keep existing device preferences for appearance, alarm settings and onboarding. No backend, sign-in, network dependency, broad storage permission or background file watcher.

| Record | Fields and relationships |
| --- | --- |
| Semester | Stable ID, name, start, optional end, timezone, weekly days off, active flag. |
| Course | ID, semester ID, name, optional code, type and credits. Nonblank codes must be unique within a semester. |
| Teacher | Reusable ID, name, optional initials, department, designation, phone, email and office. Do not use display names as keys. |
| Weekly session | ID, semester and course references, weekday, local start/end, optional room and type. Create one linked session per selected weekday in one transaction. |
| Session teachers | Ordered links for zero, one or many teachers. Preserve imported `+` and `/` labels. |
| Dated change | ID, source session and original date for overrides; replacement date, time, course, teachers or room as needed. Makeups can exist without a source session. Distinguish reversible user cancellations from imported cancellations. |
| Vacation | ID, semester ID, optional name and inclusive start/end dates. Support multiple ranges. |

Use stable IDs for relationships, not course codes, room names or timestamps. Identify a recurring occurrence by session ID and original local date; use a separate ID for a makeup. Adapt old tap targets during migration so a stale notification cannot open an unrelated replacement. Archive linked entries rather than cascading deletion. Test database schema migrations; never use destructive fallback for user data.

## 3. Save and scheduling rules

1. Validate the complete proposed edit before saving. Require a course and same-day positive duration. Allow back-to-back sessions, missing teachers and unassigned rooms. Reject overlaps with the conflicting class and time shown. Check all selected days and affected dated changes; never partially save a multi-day entry.
2. Commit related rows and a schedule revision in one transaction. A failed edit leaves the previous schedule and alarms intact. Discarding a draft has no side effects.
3. Build a consistent dated schedule from the repository. Reuse the timeline, reminder and wake planners, widget presenter and alarm service. Extend the existing single-vacation model for multiple ranges and support optional fields without inventing stored teachers or rooms.
4. Apply term limits, weekly days off, dated changes and local cancellations. Explicit makeups can run on weekly days off. Vacations override everything, including makeups. Preserve masked sessions for later restoration. Check both the class date and the alert date, including midnight crossings and snoozes.
5. After commit, refresh the UI and widgets and reconcile changed registrations only. Persist the pending revision until reconciliation succeeds; recover interrupted work on startup or system recovery. Serialize updates and reject stale results. A failed registration must be visible and retryable without losing saved edits.
6. Receivers, services and widgets must load committed data without MainActivity, a running process or a document provider. Revalidate notification taps, alarm delivery and snoozes against current data. Preserve skipped/fired dates, independent toggles, notification fallback and the v0.5.1 alarm screen behavior.

Test timezone changes, daylight-saving gaps and overlaps, term boundaries, consecutive and overlapping vacations, long breaks, earlier makeups, deleting the last class, canceling the first class and Undo. A change must not replay past alerts.

## 4. Upgrade from v0.5.1

- Detect legacy data before showing blank setup. Prefer the internal last-valid Markdown snapshot. Preview semester, courses, faculty, sessions, holidays, vacation and dated changes. Never assume the external URI still works.
- Import the underlying weekly rows, not just the visible week. Preserve rows hidden by days off, vacations and cancellations. Map local cancellations only from the matching valid source. Flag ambiguous or unmatched records for review.
- Compare resolved dates before and after conversion, including overrides and the next eligible alerts. Write the imported records and migration marker atomically. Retrying after a crash must not create duplicates. Keep the old cache and preferences until verification succeeds; never modify the original document.
- Retain appearance, alarm sound, lead times, consumed dates, valid snoozes, widget receiver identities and existing permission state. Replace obsolete registrations once, without duplicate rings. Preserve package name and signing identity.
- On failure or deferral, keep the last working schedule and alerts available. Offer Retry, manual import or restore. Require confirmation before replacing existing data. Once migration succeeds, stop provider refreshes and never reimport automatically.

## 5. Sharing and recovery

**Share timetable (Markdown):** Keep reading v1. Preview imports and show line-specific errors and a replacement summary. In this release, import into an empty routine or replace after confirmation; no automatic merge. Never retain a live link to an imported file. Exclude private contacts, notes, personal cancellations and device settings from shared exports by default.

**Format compatibility:** v1 requires identifiers, teachers and locations and allows only one vacation range. Define and document a versioned extension for optional fields, multiple vacations and richer dated edits before exporting them. Offer v1 only when the shared schedule is representable; explain incompatibilities rather than silently dropping data. Test export → import for equivalent dated classes.

**Private backup (versioned JSON):** Include stable IDs, all routine data, contacts, local cancellations, consumed dates and portable preferences. Warn that the file contains private data. Use the system file picker only on demand. Validate schema version, relationships and time conflicts before transactional restore. Reject unsupported or damaged files without touching existing data. Never restore OS permissions, pending intents, active ringing or stale snoozes. Recheck permissions and sound availability, then recompute future alarms. Explain that uninstalling without a backup can lose local data.

## 6. Implementation order and release gates

- [x] **Storage:** Export schema 1. Test transaction rollback, readback and stale revision rejection.
- [x] **Migration:** Upgrade an isolated 0.5.1 install, retain a cancellation, remove the old snapshot, restart and undo.
- [x] **Editors:** Exercise fresh setup, saved step recovery and multi-day scheduling. Validate conflicts and exceptions.
- [x] **Integration:** Exercise reminder and alarm delivery, snooze, widget rendering and taps against the local planner.
- [x] **Portability:** Check Markdown round trips, private field exclusion, backup restore and invalid backup rejection.
- [ ] **Extended device checks:** Reboot recovery, prolonged idle, lock-screen matrix on 0.6.0 and end-to-end picker trials. Request permission before disrupting a personal phone.

## Beyond v0.6.0

- **[v0.7.0](PLAN-0.7.0.md):** Weekly date correction, attendance, semester progress, course notes and reminders, time format and navigation transitions.
- **v0.8.0:** Semester switching and archives, copy days, duplicate sessions, time presets, course colors and future-only series edits.
- **v1.0.0:** Recovery, accessibility, performance and permission onboarding review. Keep optional polish separate from the standalone release gate.
