# Routined changelog

Changes are listed newest first. Dates for tagged versions come from Git. Each version links to its release notes, including installation instructions and the APK checksum. For current instructions, see the [Starter Guide](docs/Starter_Guide.md).

## [v0.7.2](docs/RELEASE-0.7.2.md) — 2026-12-31

**Teacher attendance and sliding navigation**

- Added individual teacher registers alongside course totals, automatic makeup attribution and per-session teacher corrections with Undo.
- Added a semester minimum (default 60%), next-miss warnings and remaining-class targets. Weekly transfers preserve earlier attendance.
- Added private JSON v3 backups, with earlier versions still readable. Neither Markdown format includes personal attendance data.
- Replaced separate tab highlights with one pill that follows the page during taps and swipes.

## [v0.7.1](docs/RELEASE-0.7.1.md) — 2026-12-30

**Easier setup and clearer controls**

- Added a setup recap and an **Add first class** shortcut for anyone who finishes setup with an empty timetable.
- Show the selected dates or weekdays and times before saving a class. Explain when an extra session adds to the schedule rather than replacing a class.
- Added dismissible first-use tips and an offline guide under **Settings → Help → Getting started**. Existing users can continue without a tour.
- Made actions easier to spot with chevrons, disclosure arrows, underlined controls and clearer alert permission messages.

## [v0.7.0](docs/RELEASE-0.7.0.md) — 2026-12-30

**Attendance, semester progress and private notes**

- Added **Attended**, **Absent** and **Unmarked** for completed classes. Users can correct earlier marks and exclude canceled sessions without recording an absence.
- Added per-course attendance history and percentages, marked provisional while records are incomplete. Semesters with an end date also show completed and remaining sessions.
- Added private course notes with optional reminders that work independently of class alerts, including during vacations. Notification previews keep note text private.
- Added swipe navigation and a 12/24-hour display preference across the app, alerts and widgets.
- Fixed earlier weekdays opening in the following week, including across New Year.
- Updated private backups to include attendance, notes, reminders and clock format. Older backups remain readable; shared Markdown excludes these personal records.

## [v0.6.0](docs/RELEASE-0.6.0.md) — 2026-12-30

**Standalone offline planner**

- Made the on-device database the primary timetable. Users can create and edit a routine without a source file, account or internet connection.
- Added guided setup, semester dates or duration in weeks, weekly days off and multiple vacation ranges.
- Added course and teacher management, contact details, archiving, multi-day scheduling, conflict checks and edits to a single date or a weekly series.
- Added Markdown v2 sharing, classic Markdown export and private JSON backups. Saved changes update Today, widgets, reminders and wake-ups.
- **Upgrade change:** Earlier users can adopt their last valid timetable and matching cancellations. The original Markdown file is no longer monitored or edited.

## [v0.5.1](docs/RELEASE-0.5.1.md) — 2026-12-30

**Automatic alarm screen**

- Fixed scheduled alarms ringing with the display off or showing only a notification while another app was open. With full-screen and overlay access, the alarm screen opens without a tap.
- Kept the phone locked and retained **Dismiss** and **Snooze** in the notification if Android blocks the alarm screen.

## [v0.5.0](docs/RELEASE-0.5.0.md) — 2026-12-29

**First-class alarms and vacation mode**

- Added an optional wake-up 30, 40 or 50 minutes before the first class of the day, adjusted for cancellations and makeups. Regular class reminders remain separate.
- Added sound, vibration, five-minute snooze, timeout, alarm preview and **Skip next alarm**.
- Added inclusive vacation dates to Markdown. Classes, makeups, class reminders and wake-ups pause through the last day.
- Reduced background work by updating only changed alarm registrations and pausing the Today timer when hidden.

## [v0.4.1](docs/RELEASE-0.4.1.md) — 2026-12-29

**Cancel a session from the app**

- Added **Mark canceled** for an upcoming or ongoing class and **Undo** until its scheduled end. A cancellation survives restart and refresh without editing the source file or affecting next week.
- Updated the countdown, widgets and reminders to skip canceled sessions.
- Changed startup to show the saved timetable while checking the file in the background. Unchanged files no longer need to be parsed and saved again.

## [v0.4.0](docs/RELEASE-0.4.0.md) — 2026-12-29

**Dated timetable changes and live widgets**

- Added recurring days off and dated Markdown changes for cancellations, room changes and makeup classes.
- Added a tappable next-class row to the **Details (4×2)** widget during class. Widget and notification taps open the correct dated session.
- Added the next planned alert to Settings and improved invalid-file recovery with line-specific errors, **Retry** and the last valid timetable.
- **Signing change:** The release APK uses a different certificate from earlier debug-signed builds. Those test builds cannot be updated in place with the release APK.

## Early builds

These milestones predate the tagged releases. The entries below summarize the [test records](docs/TESTING.md), [UI audit](docs/UI_AUDIT.md) and early project history.

### v0.3.0-rc2 — 2026-12-29

- Enlarged widget text, reduced unused space and added dates and matching picker previews across all four sizes.
- Showed time remaining in a break and the next room on Today. Kept weekday tabs visible while scrolling and returned to the first class when switching days.

### v0.3.0-rc1 — 2026-12-29

- Improved active-class contrast and supported system and custom color palettes across Today, Routine, Courses and Settings.
- Generated widget picker previews from the actual layouts using fictional schedules.

### v0.2.0-dev — 2026-12-29

- Supported class notifications, permission guidance and four home-screen widget layouts.
- Switched Today to tomorrow’s schedule after the final class and guarded against outdated file refreshes overwriting newer results.

### v0.1.0 — Initial development build

- Introduced selection, validation and local caching of a Markdown v1 timetable.
- Displayed current and upcoming classes on Today and provided a weekly routine view.
