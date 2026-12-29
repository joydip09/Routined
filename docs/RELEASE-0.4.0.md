# Routined v0.4.0 — Live widgets and one-off schedule changes

Routined is an offline Android class planner. Choose a Markdown timetable to see your classes, browse courses and faculty, and get reminders. No account required.

## What's new

- **Now and next on the 4×2 widget.** While a class is running, a second, tappable line shows the next start time, course code and room. Between classes, the next class gets the full widget.
- **One-off schedule changes.** Cancel a class, change rooms or add a makeup session without rewriting your weekly timetable. Optional recurring days off are supported too.
- **Smarter reminders.** See the next planned alert in Settings. Tap a notification or widget to open the class for that date, including any room change.
- **Easier file recovery.** If an edit fails, Routined keeps the last valid schedule visible and highlights the problem line when available. Fix the file and tap Retry.

## Install

1. On Android 8.0 or newer, download `Routined-0.4.0-release.apk` from Assets and install it.
2. Choose your Markdown routine. Existing v1 files work unchanged. See `FORMAT.md` in the repository for a sample and the optional `Changes` table.
3. Enable notifications for reminders and allow precise alarms if you want more accurate timing. Reopen the app or tap Refresh after editing the file.

**Upgrading from a test build?** Earlier debug-signed builds cannot be updated in place with this APK. Back up your Markdown file and note your settings before uninstalling a test build. After installing, select the file again and restore permissions and widgets.

## Verification

47 unit tests and 3 isolated Android device tests passed. Android may delay alerts, especially without precise alarm access.

SHA-256 for `Routined-0.4.0-release.apk`:

```text
d6a1b8307a23ad29ddabdb7af7b12828c8571e0d8a3a30a522ec3c34594c176b
```
