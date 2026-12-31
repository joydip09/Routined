# Routined — everyday improvements

## v0.7.2 — Attendance by teacher and sliding navigation

[Attendance plan](docs/PLAN-0.7.2.md) · [Sliding navigation indicator](docs/PLAN-0.7.2.md#sliding-navigation-indicator)

- [x] Separate teacher registers with joint sessions, makeups, dated corrections and Undo.
- [x] Configurable minimum (default 60%), next-miss warnings and recovery targets.
- [x] Transfer future classes without changing earlier records. Keep personal settings and teacher corrections in private backups only.
- [x] Slide one continuous highlight across navigation icons during taps and swipes.

## v0.7.1 — First use and clearer controls

[Plan and acceptance checks](docs/PLAN-0.7.1.md) · [Current starter guide](docs/Starter_Guide.md)

- [x] **UX:** Help new users schedule a first class, understand one-off changes and find essential features. Use clear defaults, optional hints and helpful empty states, not a forced tour.
- [x] **UI:** Make tappable options recognizable with consistent rows, icons, chevrons and feedback. Reserve filled buttons for primary actions.
- [x] **Regression checks:** Fresh setup, large-text action, isolated v0.7.0 upgrade, alerts and widgets. [Test record and remaining manual checks](docs/TESTING.md).

## v0.7.0

[Implementation plan](docs/PLAN-0.7.0.md) · [Verification and remaining device checks](docs/TESTING.md)

- [x] **Time:** Choose 12/24-hour display in Settings → Appearance.
- [x] **Semester progress:** Count completed and remaining sessions by course when a term end is set.
- [x] **Absences:** Mark or correct attendance in Routine, separately from lecturer cancellations.
- [x] **Attendance:** Show attended / held and percentage per course. Exclude canceled and future sessions; flag unmarked classes.
- [x] **Notes:** Save course notes and reminders locally and include them in private backups.
- [x] **Animations:** Add subtle transitions and swipe navigation between tabs.

## Fixed in v0.7.0

- [x] **Weekly Routine:** Keep earlier weekdays in the selected Sunday–Saturday week. On Wednesday, December 30, 2026 (Asia/Dhaka), Monday and Tuesday are December 28 and 29, not January 4 and 5, 2027.

## v0.6.0 — Standalone, offline planner

**Create, manage and use a complete routine without a source file, account or internet connection.** [Implementation plan, migration and acceptance tests](docs/PLAN-0.6.0.md)

- [x] Create, import, restore or migrate a routine into Room without a permanent file link.
- [x] Set semester dates or duration in weeks, timezone, days off and multiple vacations.
- [x] Manage courses, teachers, contacts and archived records.
- [x] Schedule multiple days, check conflicts, edit one date or a series, cancel, undo or add makeups.
- [x] Connect the local schedule to Today, widgets, reminders and wake-ups.
- [x] Separate shared Markdown timetables from private JSON backups.
- [x] Check setup, upgrade, rollback, alerts and widgets in the isolated app. [Test record and remaining checks](docs/TESTING.md)
- [ ] Check recovery after a real reboot and prolonged idle on the personal device.

## 0.5.1 · Alarm screen fix

- [x] Open scheduled alarms automatically when locked, screen off or unlocked with permission. Retain notification controls. [Release notes](docs/RELEASE-0.5.1.md)

## 0.5.0 · Signed release build

**Smart alarms, vacations & battery optimization** · [Decisions, edge cases and phone checks](docs/PLAN-0.5.0.md)

- [x] Update changed alarms only; rebuild on system recovery events.
- [x] Skip classes, reminders and wake-ups throughout an [inclusive vacation](FORMAT.md#vacation-optional-routined-050).
- [x] Pause the Today timer when hidden. Keep widget scheduling independent.
- [x] Wake once per class day, 30, 40 or 50 minutes early. Respect cancellations and makeups.
- [x] Add sound, vibration, Dismiss, Snooze, timeout, Test alarm and Skip next alarm. Show the next alarm in Settings and Today.
- [x] Build and verify the [signed APK](docs/RELEASE-0.5.0.md) against the v0.4.1 certificate.
- [x] Complete [manual phone checks](docs/TESTING.md).

## Done in 0.4.1

- [x] **Canceled classes:** Mark an ongoing or upcoming session canceled from its details. Skip it in the countdown, reminders and widgets. Offer Undo until it ends.
- [x] **Speed:** Show the saved schedule first, then refresh in the background. Reuse unchanged data. See [startup measurements](docs/TESTING.md) for the 0.5-second goal.

## Done in 0.4.0

- [x] Show the next planned alert in Settings. Open the dated class from a reminder or widget.
- [x] Keep the last good schedule visible, report invalid rows by line and offer Retry.
- [x] Apply [dated cancellations, room changes and makeup classes](FORMAT.md) to the dashboard, widgets and reminders.
- [x] Details 4×2 shows a tappable next-class line during a class and the original next-only layout otherwise.
- [x] **Home screen:** Place all four redesigned widgets and confirm they update at class start and end.

## Done in 0.3.0-rc2

- [x] Larger widget text, less empty space, dates on all sizes and matching picker previews.
- [x] Today shows time left in a break and the next room.
- [x] Weekdays stay visible while scrolling. Changing days starts at the first class.

## Later

- [ ] **v0.8.0 · Routine management:** Archive and switch semesters, duplicate classes, copy days, reuse time slots, customize colors and edit this and following sessions.
