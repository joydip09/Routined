# Routined — everyday improvements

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

- [ ] **Semester progress:** Count completed and remaining sessions by course when a term end is set.
- [ ] **Absences:** Mark a missed class Absent, separately from a lecturer cancellation. Allow corrections.
- [ ] **Attendance:** Show attended / held and percentage per course. Exclude canceled and future sessions; flag unmarked classes.
- [ ] **Backup:** Export and restore local cancellations and attendance alongside the Markdown routine.
- [ ] **Startup:** Reduce first-launch delays after install and retest with a full semester and a slow file provider.
