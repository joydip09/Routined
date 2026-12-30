# Routined v0.7.1 — Easier first use and clearer controls

**Implemented in the development build.** This document records the original design targets; see [test results and outstanding manual checks](TESTING.md) for coverage and the [starter guide](Starter_Guide.md) for current labels. [Roadmap](../TODO.md) · [Design decisions](../DESIGN.md)

A first-time user should be able to schedule one real class, find it and change one date without reading a manual. A returning user should reach the same dashboard and perform familiar tasks without extra taps. Keep the four tabs, visual identity and offline model. No forced tour, new permissions, account, sample data or required checklist.

## 1. UX: teach at the point of need

### First class before full configuration

- Keep **Create a routine** primary. Keep **Import from Markdown** and **Restore backup** visible, with plain descriptions: “Use a shared timetable” and “Bring back your private data.” Retain previews, cancellation and explicit replacement warnings. Neither path should enter manual setup after success.
- Keep the existing setup sequence and saved checkpoints. Start with semester name and start date. Show the device timezone as an editable summary; explain that an optional end date or duration unlocks remaining-class counts. Keep days off visible. Never change an existing user's dates, clock choice or timezone.
- Explain “A course is a subject. A class is when it meets.” Make **Continue** with no teacher read **Continue without a teacher**. Keep its existing next step. Rename the broader **Skip for now** to **Finish setup later** and say “Go to alert choices now. Add classes later in Routine.” Do not imply a saved wizard will reopen after finishing.
- In the class form, show a live sentence beneath the recurrence selector using the actual date, days and clock format: “Every Monday and Wednesday” or “Only Thursday, 7 January.” Explain that an extra class does not replace another. For edits, distinguish “This date only” from “Weekly series” before Save. Keep current defaults and confirmations. Explain missing required fields beside the disabled Save action.
- Show a compact recap on the existing final screen, not another step: saved class count, next scheduled session if available and how to go back. Keep **Not now** as easy to find as **Enable selected**. Don't request access until a user chooses an alert feature.

### Guidance that gets out of the way

| Situation | Proposed response | When to stop |
|---|---|---|
| No classes configured | Today: “No classes added yet” and **Add first class** using the existing editor. Mention **+ New course** if necessary. No competing checklist. | Replace immediately after the first saved class. |
| Classes exist but none today | Distinguish a day off, vacation, future start and ended term. Show the relevant date or next class when known. | Never offer first-time setup based only on an empty day. |
| First visit to a populated Routine | One inline line: “Tap a class to change one date or the weekly series.” | Retire after a class is opened or the hint is dismissed. |
| First completed class | Keep Attended and Absent visible. Explain “Absent means class happened. If it didn't, choose More → Class was canceled.” | Retire after the first mark, exclusion or dismissal. Never prompt for each missed class. |
| Courses | Explain once that opening a course reveals history, progress and notes. Empty directory: offer the relevant Add action. Show “No matches” only for an active search. | Retire after opening a course or dismissal. |
| Alerts | Under the chosen feature, say **Off**, **Needs access**, **May be delayed**, **No upcoming class** or show the next scheduled time, based on actual state. Explain sound vs automatic alarm screen. Link directly to the missing setting. | Recheck on return. Never equate permission with guaranteed delivery or repeatedly prompt after denial. |

Prefer clearer labels over hints. At most one optional hint on screen; never cover or move the current class, steal focus, interrupt editing or gate a feature. No timed dismissal, recurring nags, completion score or background tracking. Save dismissals locally, separate from the routine and backup. Do not replay first-use tips on an existing install, import or restore. If first-use status is uncertain, stay quiet. Provide **Settings → Help → Getting started** as an optional offline, task-based reference derived from the starter guide. Keep it available even after all hints disappear. No separate tutorial flow or Markdown engine needed.

## 2. UI: make actions recognizable before a tap

Use the existing Courses list as the model: a clear label, optional summary, consistent alignment and one trailing cue. **Bold text is a heading, not the sole sign of an action.** Avoid turning a screen into a grid of pills.

| Behavior | Visual treatment | Examples |
|---|---|---|
| Opens another screen or details | Whole row tappable; trailing chevron, optional secondary text. Group related rows with spacing or thin dividers, not nested cards. | Semester & weekly days off, Vacations, Archived, course notes, Manage classes & makeups |
| Opens a picker or Android settings | Show the current value with a calendar, clock, sound or external-settings icon. Distinguish leaving the app from opening a local detail. | Alarm sound, date/time, notification access |
| Expands in place | Labeled disclosure with down/up caret and announced state. | More details / Hide details |
| Performs an immediate action | Short verb with a recognizable icon or underlined action label. Keep the target large even if the visual is small. No navigation arrow. | Undo, Clear, Restore, Retry, Edit, Today |
| Toggles or selects | Keep switches and selected markers. Use chips for actual choices only. Never attach a chevron to a switch. | Reminders, weekday selection, time format |
| Main commitment | One visually dominant action per task; leave secondary actions quieter. Keep paired attendance choices equally discoverable. | Create, Save class, Save private backup |
| Destructive or replacing | Separate from normal rows, use an explicit verb and explanation, keep confirmation. Never rely on red alone. | Delete note, replace routine |
| Informational only | Plain text with no arrow, ripple or button styling. | Titles, counts, next alert time, attendance percentage |

**Example: Settings, not a new screen**

```text
Semester
Semester & weekly days off          ›
  Spring · Mon–Fri
─────────────────────────────────────
Vacations                        2  ›

Class reminders               [ On ]
Next alert: Monday, 8:50 AM
Notification settings              ↗
```

Use familiar icons with visible words, not unexplained symbols. For file actions, pair a direction-specific icon with **Import timetable**, **Restore private backup**, **Save private backup** or **Export timetable** and retain the format choices. Separate sharing from replacement. Keep dialog actions such as **Cancel** and **Done** simple where the action area already makes them clear.

### Screen-by-screen pass

1. **Welcome and forms** (`PlannerEditor.kt`, `ClassEditor.kt`): fix skip wording, show recurrence scope, make `Item` rows and disclosures recognizable, separate delete from save.
2. **Today and Routine** (`ScheduleViews.kt`, `StudyViews.kt`): retain schedule priority. Mark tappable class surfaces consistently; keep **Manage**, **Review unmarked**, **History** and **Today** recognizable at narrow widths. Distinguish a saved status from **Change** and **Clear**. No duplicate click targets inside cards.
3. **Courses**: keep the existing directory chevrons. Carry them through to notes and weekly entries. Give **Archived**, **Edit course** and **Set semester end** clear action cues. Don't make passive stats look tappable.
4. **Settings** (`ScheduleViews.kt`, `WakeControls.kt`, `PermissionOnboardingDialog.kt`): group semester, alert access, sound and file actions by intent. Keep permission status separate from the action that resolves it. Correct vacation wording: class alerts pause; personal note reminders do not.

## 3. Protect working behavior

- First capture v0.7.0 screen states and tap outcomes using fictional data. Change presentation and copy in small passes. Reuse existing handlers, validators, pickers, scheduling and save paths. One tap must invoke one action. No database migration, backup format change, new library, network access or release work.
- Preserve weekday vs date-picker defaults, Sunday–Saturday navigation, selected dates, scroll position, draft values, Back behavior, attendance math, historical corrections and archived links. Never save on navigation. Canceling a picker, dismissing a hint or viewing help must not alter the routine or reschedule alarms.
- Use at least 48 dp touch targets, visible pressed/focus feedback, logical TalkBack order and meaningful names, roles and state. Decorative icons must not be announced twice. Wrap or stack actions at large font sizes. Check light, dark and dynamic colors, reduced motion and gesture navigation. Keep taps as alternatives to swipes.
- Leave semester switching, duplication, copying days, time presets, custom course colors and “this and following” edits to v0.8.0.

## 4. Acceptance checks before calling it done

- [ ] Observe a first-time user without coaching: create a class on two weekdays without a teacher, find it, move one date without changing the series, and explain the difference between absent and canceled. Then find a note, a private backup and the next reminder. Record hesitation, wrong taps and time to first correct class; compare with v0.7.0 rather than assuming a speedup.
- [ ] Before tapping, ask which rows open, which change a value and which are read-only. Revise any ambiguous row. Repeat with large text and TalkBack; no clipped controls or gesture-only tasks.
- [ ] Exercise empty, skipped, interrupted and completed setup; no search results; future, vacation and ended semesters; denied and revoked permissions; canceled imports; old and new backups. Check dismissals after restart, rotation and upgrade. Existing users must reach their usual page without a new prompt.
- [ ] On a populated isolated v0.7.0 upgrade, compare schedules, history, notes, settings, widget and notification targets, alarm and snooze state before and after. Check both clocks and cross-year dates. No personal-install changes.
- [x] Run JVM, isolated device, debug build and lint checks. Recheck real reminder delivery, alarm controls and all widget layouts. Update the guide to match final labels only after implementation. Record results and untested cases in [TESTING.md](TESTING.md).
