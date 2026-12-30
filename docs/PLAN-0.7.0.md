# Routined v0.7.0 — Attendance and semester progress

**Implementation and acceptance plan.** [Verification record](TESTING.md) · [Roadmap](../TODO.md) · [Storage and scheduling](../ARCHITECTURE.md) · [Current backup format](../FORMAT.md)

The daily workflow: open Routine, confirm which classes you attended, then check progress in Courses. Keep Today focused on the next class. No account, network, mandatory prompts or new permission for tracking attendance.

## 1. Fix Weekly Routine first

The weekday tabs currently choose the next occurrence of a weekday. This can point a past attendance action at a future class. Use a single Sunday–Saturday week in the semester timezone for the tabs, dots, date label, class list, exceptions and actions.

- By default, anchor the week to today. On Wednesday, December 30, 2026 in Asia/Dhaka, Sunday is December 27, Monday is December 28, Tuesday is December 29 and Saturday is January 2, 2027. Monday must not open January 4.
- Picking a date opens that date and anchors the tabs to its week. A weekday tap stays in that week. Today resets both the week and the selection. At midnight, follow today only in automatic mode; preserve deliberate history browsing.
- Keep **+ Class** defaults: weekday tab → Weekly, explicit date picker → One date. Show the intended recurrence and date before save. Never silently move an edit to another week.
- Test each weekday, both sides of the year boundary, device timezone different from semester timezone, vacation, cancellation, room change, makeup and term limits. Check that Today, alarm and widget **next-class** searches still look forward independently.

## 2. Routine → attendance feedback

- Once a class ends, show **Attended** and **Absent** on its dated Routine card. Before then, show schedule information only. Refresh at the end boundary and on resume without background polling.
- After a tap, show the selected status immediately, allow Undo, and make the status tappable to change or clear it later. On save failure, restore the previous status and offer Retry. Use text and icons as well as color.
- Show a compact **Unmarked** count for the selected day and a link to review older unmarked sessions by course. The date picker remains the route to any past day. No automatic absences, full-screen prompts or attendance notifications.
- **Canceled** means the class was not held. **Absent** means it was held but the student missed it. Provide a separate confirmed correction for a past class that was actually canceled, with a way to restore it. Never silently delete a prior mark or retrigger a past alert.

## 3. Courses → progress and attendance

Use the same dated occurrences as Routine, not an estimate based on weekly row counts. Count each class once, including a long lab. Exclude canceled, replaced, vacation and out-of-term occurrences. Include a valid makeup even on a weekly day off. Count a moved class only on its new date, under the course that ran.

| Metric | Proposed rule |
|---|---|
| Held / completed | Eligible sessions whose end has passed, including unmarked sessions. |
| Remaining | Eligible sessions not yet ended, including an ongoing one. Only show a total and remaining count when the term has an end. |
| Attendance | Attended divided by held. Show attended / held, percentage, absent and unmarked counts. Show a dash when held is zero. |
| Incomplete records | Label the percentage **provisional** while any held class is unmarked. Never label unmarked as absent. Tap to review missing marks. |

With no end date, keep attendance through today and offer **Set semester end** for progress. Use inclusive term dates, avoid an unbounded date scan, calculate off the UI thread and refresh on edits, relevant time boundaries and resume. Do not use the short upcoming-alert window for semester totals.

## 4. Protect history and backups

- Add a tested Room migration from schema 1, not a destructive reset. Scope attendance to semester, stable session ID and occurrence date. Keep historical course identity and time for completed sessions; never key marks by a mutable title, weekday or display time.
- Preserve completed history across later series edits, deletion, vacation changes and archiving. Seed past eligible classes as **unmarked** on upgrade, not attended or absent. Keep an explicit historical correction separate from changes to future schedules. Preview conflicts before an edit would remove or reassign recorded history.
- Keep attendance, notes and personal reminders separate from the existing semester replacement writes. Test that ordinary edits cannot erase them. On full replacement, warn about personal records, offer backup first and never attach records to a different imported semester by matching names.
- Version private JSON backups to include history, marks, notes, reminders and time preference. Continue reading v0.6.0 backups with empty personal records and compatible defaults. Validate IDs, dates, references and versions before committing. Exclude personal records from **both** Markdown formats and previews. Do not restore system permissions or deliver expired reminders.

## 5. Courses → notes and reminders

- Add a private notes list per course. Create, edit and delete individual notes; optionally set one dated reminder in the semester timezone. Show upcoming and overdue items and allow completion, rescheduling or removal.
- Use a distinct notification channel and stable reminder identity. Tapping opens the correct course and note. Keep note contents private on the lock screen. Saving notes must work even when notifications are denied; show delivery status and a settings shortcut.
- Personal reminders are independent of class reminders and wake-ups. Proposed default: keep explicitly scheduled personal reminders during vacations, but never sound a wake-up for a note. Cancel stale registrations on edit, completion, deletion or semester replacement. Reconcile after reboot, clock changes and restore without duplicates. No new exact-alarm requirement.

## 6. Appearance and navigation

- **Settings → Appearance → Time format:** 24-hour or 12-hour with AM/PM. Default to the current 24-hour display on upgrade. Apply consistently to pickers, Today, Routine, Courses, notes, alarms, notifications and widgets. Keep stored times and Markdown in 24-hour form. Test midnight, noon and afternoon; changing format must not shift alert times.
- Support horizontal swipes between Today, Routine, Courses and Settings in navigation order. Keep taps, selected tab, Back behavior, deep links, scroll positions and selected dates consistent. Do not page while editing, using a picker or interacting with a horizontal control.
- Use short transitions for page changes, details and attendance feedback. Honor disabled animations and reduced motion. Keep buttons accessible without gestures. Off-screen pages must not run Today’s timer.

## 7. Delivery order and acceptance checks

1. Reproduce the weekly bug in a failing test, then verify all seven dates, dots and actions together.
2. Define occurrence identity, history rules and course totals. Test zero held, incomplete marking, corrections, substitutions, canceled makeups, multiple classes on one day, open terms, completed terms and edits after marking.
3. Migrate a populated isolated v0.6.0 database. Test interrupted writes, restart, old and new backup restore, malformed inputs, replacement and Markdown privacy.
4. Build Routine feedback and Courses summaries. On a phone, mark a past class, correct it, clear it and verify totals after restart. Confirm attendance changes do not change alarms or widgets.
5. Add notes and reminders. Check delivery, notification taps, blocked permissions, edits, deletion, restore and no duplicate scheduling.
6. Apply time formatting and navigation transitions. Check all four widget layouts, large text, gesture conflicts, reduced motion, reminder taps and alarm controls.
7. Run unit tests, lint and isolated debug phone checks. Update user and developer docs with actual results. Ask separately before rebooting a personal phone or building a release.

**Deferred to v0.8.0:** semester switching and archives, duplicate classes, copy days, time presets, custom colors and user-facing “this and following” edits. See [TODO](../TODO.md).
