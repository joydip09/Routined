# Routined — everyday improvements

## Next

- [x] **Home screen:** Place all four redesigned widgets and confirm they update at class start and end.
- [x] **Canceled classes:** Mark an ongoing or upcoming session canceled from its details. Skip it in the countdown, reminders and widgets. Offer Undo until it ends.
- [x] **Speed:** Show the saved schedule first, then refresh in the background. Reuse unchanged data. See [startup measurements](docs/TESTING.md) for the 0.5-second goal.

## Done in 0.4.0

- [x] Show the next planned alert in Settings. Open the dated class from a reminder or widget.
- [x] Keep the last good schedule visible, report invalid rows by line and offer Retry.
- [x] Apply [dated cancellations, room changes and makeup classes](FORMAT.md) to the dashboard, widgets and reminders.
- [x] Details 4×2 shows a tappable next-class line during a class and the original next-only layout otherwise.

## Done in 0.3.0-rc2

- [x] Larger widget text, less empty space, dates on all sizes and matching picker previews.
- [x] Today shows time left in a break and the next room.
- [x] Weekdays stay visible while scrolling. Changing days starts at the first class.

## Later

- [ ] **Semester progress:** Count completed and remaining sessions by course when a term end is set.
- [ ] **Absences:** Mark a missed class Absent, separately from a lecturer cancellation. Allow corrections.
- [ ] **Attendance:** Show attended / held and percentage per course. Exclude canceled and future sessions; flag unmarked classes.
- [ ] **Backup:** Export and restore local cancellations and attendance alongside the Markdown routine.
- [ ] **Battery:** Stop the dashboard timer off-screen. Refresh on return and at the next visible countdown change.
- [ ] **Reminders:** Update only changed alarms instead of canceling and rebuilding every alarm on resume.
- [ ] **Startup:** Reduce first-launch delays after install and retest with a full semester and a slow file provider.
