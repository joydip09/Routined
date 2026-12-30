# Routined

An offline class planner for **Android 8.0+**. Keep your timetable in one Markdown file. Routined shows what’s happening now, where to go next, and how much time you have between classes. No account or server required.

[Download the APK](https://github.com/joydip09/Routined/releases/latest) · [Example timetable](FORMAT.md) · [Release notes](docs/RELEASE-0.5.1.md)

## Install

1. Open [GitHub Releases](https://github.com/joydip09/Routined/releases/latest) on your phone. Under **Assets**, download the file ending in **`-release.apk`**, not a source archive.
2. Open the APK and tap **Install**. If Android asks, allow installation from the browser or file manager you used. You can turn that permission off afterward.
3. Copy the [example timetable](FORMAT.md) into a file named `Routine.md`. Replace the sample courses, lecturers, dates and timezone with your own. Use one row per class session.
4. Open Routined, tap **Choose routine**, and select the file.

> **Coming from a debug-signed test build?** Back up your Markdown file and note your settings before uninstalling it. The release APK uses a different signing key. After installing, select your file again and restore your widgets.

## Alarm screen fix in 0.5.1

For automatic full-screen alarms while locked or using another app, open **Settings → First class alarm** and allow **Full-screen alarms** and **Display over other apps**. The phone stays locked, and the notification remains available even if Android blocks the alarm screen.

## New in 0.5.0

- **First class alarm:** In Settings, choose 30, 40 or 50 minutes before the day’s first class. This ringing alarm is off by default and separate from reminders. Allow notifications and precise alarms. Use **Test alarm** to check the sound or **Skip next alarm** for one day.
- **Vacation:** Add [two dates](FORMAT.md#vacation-optional-routined-050) to your Markdown settings to pause classes and automatic alerts through the last date, including makeup sessions. Refresh after editing.
- **Battery:** The dashboard clock pauses off-screen. Unchanged reminders no longer need to be rescheduled on every visit.

See [alarm controls and edge cases](docs/PLAN-0.5.0.md).

## Everyday use

- **Reminders:** Open **Settings → Class reminders** to change the default 10-minute lead time or check the next alert. Allow notifications. Without precise alarm access, Android may delay reminders.
- **Widgets:** Long-press an empty spot on your home screen and choose **Widgets → Routined**. The **Details (4×2)** widget shows a tappable **Next** row during class. Between classes, the next class gets the full card.
- **Schedule changes:** Add a cancellation, room change or makeup session to the [optional Changes table](FORMAT.md#one-off-changes-optional-routined-040). Save the file, then reopen Routined or tap **Refresh**. Edits aren’t monitored continuously.
- **If an edit fails:** Routined keeps the last valid schedule visible. Fix the reported line and tap **Retry**. If file access was lost, use **Settings → Choose file**.

## Build from source

With a JDK and Android SDK configured, run `./gradlew :app:testDebugUnitTest :app:assembleDebug`. See the [development guide](DEVELOPMENT.md) for setup and signing, or the [testing guide](docs/TESTING.md) for device checks.
