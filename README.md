# Routined

An offline class planner for **Android 8.0+**. Routined shows what’s happening now, where to go next, and how much time you have between classes. No account or server required.

[Published APKs](https://github.com/joydip09/Routined/releases) · [Example timetable](FORMAT.md) · [Release notes](docs/RELEASE-0.7.2.md) · [Changelog](CHANNELOG.md)

**New to Routined?** Follow the [Starter Guide](docs/Starter_Guide.md) to schedule your first class, change one date, record attendance and choose alerts. Teachers and notifications are optional.

## Interface preview

| Today | Routine | Attendance by teacher |
|:---:|:---:|:---:|
| [![Current class, time remaining and next room](docs/screenshots/today.png)](docs/screenshots/today.png) | [![Weekly timetable with attendance controls](docs/screenshots/routine.png)](docs/screenshots/routine.png) | [![Course total, individual teacher records and a next-absence warning](docs/screenshots/attendance.png)](docs/screenshots/attendance.png) |

<details>
<summary>More screenshots: courses, class editor and settings</summary>

| Courses | Edit a weekly class | Settings |
|:---:|:---:|:---:|
| [![Course directory with attendance percentages](docs/screenshots/courses.png)](docs/screenshots/courses.png) | [![Weekly class editor with day, time, teacher and room](docs/screenshots/class-editor.png)](docs/screenshots/class-editor.png) | [![Semester dates, clock format and color choices](docs/screenshots/settings.png)](docs/screenshots/settings.png) |

</details>

*Captured on Android using a fictional semester. Select any screenshot to view it full size.*

## Daily use · 0.7.2

**Courses → a course → By teacher** shows separate registers alongside the overall total. Set **Minimum attendance (%)** in **Settings → Semester & weekly days off** (default 60%). Red warnings highlight a shortfall or a next absence that would put you below the minimum. Add an end date for recovery targets. See the [attendance guide](docs/Starter_Guide.md#record-attendance).

- Swipe between tabs or tap the navigation bar. **Routine** stays in the selected Sunday–Saturday week. **Today** returns to the current week. **+ Class** defaults to Weekly from a weekday and One date from the date picker.
- After a session ends, tap **Attended** or **Absent**. Use **More** for a class that was canceled. Review unmarked sessions together or correct a mark from history. No answer is treated as an automatic absence.
- Open a course for attendance, history and private notes. The percentage is attended divided by held, provisional until all held sessions are marked. Set a semester end to see remaining classes. Personal reminders use semester time and work independently of class alerts, even during vacations.
- **Settings → Appearance** switches between 12 and 24 hours without moving alerts. Save a private backup before replacing your routine; shared timetables omit notes and attendance.

## Standalone planner · since 0.6.0

Start with **Create a routine**, **Import from Markdown** or **Restore backup**. Set the semester, add courses and teachers, then schedule classes. Skip optional steps and finish later. Upgrading from 0.5.1? Choose **Use saved routine** to copy the last valid timetable and matching cancellations. The original document is not edited or synced.

- **Semester:** Pick a start and either enter a whole number of weeks, choose the last day, or leave the end open. The calculated end includes the last day of the final week. Weekends and vacations count toward the duration.
- **Routine:** Choose a weekday or date. Use **+ Class** to add sessions. Tap a class to change one date or its weekly series. Manage classes and makeups even on days hidden by a vacation.
- **Courses:** Manage courses, teachers and archived entries. In **Settings**, change weekly days off, vacation ranges and alerts.
- **Data management:** Save a private JSON backup before uninstalling or replacing your semester. Restore replaces rather than merges. Recheck alarm access and select your sound again. [Markdown exports](FORMAT.md) are for sharing, not complete backups.

## Install v0.7.2

1. Use `Routined-0.7.2-release.apk` from the maintainer or the matching GitHub release when available. Install over the official app without uninstalling. The database upgrades automatically. Review any earlier sessions whose teacher could not be matched.
2. Open the APK and tap **Install**. If Android asks, allow installation from the browser or file manager you used. You can turn that permission off afterward.
3. Open Routined. From 0.6.0, no import is needed. From 0.5.x, review **Use saved routine** or import your original Markdown file if no saved copy is available.

> **Coming from a debug-signed test build?** A different signing key prevents an in-place update. Before uninstalling, save a private backup if available, or keep the original Markdown and record your settings. Uninstalling deletes local data.

## Alarm screen fix in 0.5.1

For automatic full-screen alarms while locked or using another app, open **Settings → First class alarm** and allow **Full-screen alarms** and **Display over other apps**. The phone stays locked, and the notification remains available even if Android blocks the alarm screen.

## New in 0.5.0

- **First class alarm:** In Settings, choose 30, 40 or 50 minutes before the day’s first class. This ringing alarm is off by default and separate from reminders. Allow notifications and precise alarms. Use **Test alarm** to check the sound or **Skip next alarm** for one day.
- **Vacation:** In 0.6.0, add vacation ranges in Settings. Each pauses classes and automatic alerts through the last date, including makeup sessions.
- **Battery:** The dashboard clock pauses off-screen. Unchanged reminders no longer need to be rescheduled on every visit.

See [alarm controls and edge cases](docs/PLAN-0.5.0.md).

## Everyday use

- **Reminders:** Open **Settings → Class reminders** to change the default 10-minute lead time or check the next alert. Allow notifications. Without precise alarm access, Android may delay reminders.
- **Widgets:** Long-press an empty spot on your home screen and choose **Widgets → Routined**. The **Details (4×2)** widget shows a tappable **Next** row during class. Between classes, the next class gets the full card.
- **Schedule changes:** Edit a dated class or the weekly series. Use **Routine → Manage classes & makeups** to find hidden classes or add an extra session.
- **If an edit fails:** Correct the reported conflict or invalid field and save again. A failed validation does not replace your routine.

## New in 0.7.1

The [first-use update](docs/PLAN-0.7.1.md) adds a setup recap, live class previews, clearer actions and optional tips. If you skip setup, choose **Add first class** on Today. Open **Settings → Help → Getting started** for offline instructions. Existing routines open without a tour.

## Build from source

With a JDK and Android SDK configured, run `./gradlew :app:testDebugUnitTest :app:assembleDebug`. See the [development guide](DEVELOPMENT.md) for setup and signing, or the [testing guide](docs/TESTING.md) for device checks.
