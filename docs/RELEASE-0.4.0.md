# Routined 0.4.0 — personal release

29 December 2026 · Version code 5 · Not published

## What changed

- **Details (4×2):** During class, the main card shows the class in progress. A separate one-line Next row gives the following start time, course code and room. It includes a date when the next class is on another day. Tap either part to open its own class. Between classes, the original next-only layout remains. If there is no later class, the row is omitted.
- **Reminders:** Settings → Class reminders shows the next planned alert with its course, local date, time and timezone when reminders and notifications are enabled. Tapping a reminder or widget looks up that dated class in the current schedule, including room changes. A removed class shows an explanation rather than another class.
- **File recovery:** Invalid rows now report their Markdown line when available. The last valid routine stays visible. Correct the source, save, and use Retry. If access was lost, choose the file again.
- **One-off changes:** Cancel a session, move it to another room or add a makeup without changing the repeating timetable. Refresh to update Today, Routine, alarms and widgets. Recurring days off are optional. Existing v1 files need no changes.

## Example

Append a single section like this to the Markdown file. Replace sample dates, codes, start times and initials with those from your file. See [FORMAT.md](../FORMAT.md) for the complete matching sample.

```markdown
## Changes
| Date | Action | Start | End | Course | Lecturers | Location |
| --- | --- | --- | --- | --- | --- | --- |
| 2027-01-03 | cancel | 08:50 | | ENG 100 | | |
| 2027-01-03 | room | 10:40 | | LAB 101 | | Lab 2 |
| 2027-01-04 | makeup | 14:00 | 14:50 | ENG 100 | AA | Room 3 |
```

## Which APK?

Both APKs are non-debuggable release builds of the same code. They use different certificates. Use only one signing track at a time.

- **Already using the RC series:** `Routined-0.4.0-rc-update.apk` uses the original Android debug signing identity. It can update that installation in place. Future updates on this track need the same old key.
- **Fresh install or planned migration:** `Routined-0.4.0-release.apk` uses the dedicated private release key (PKCS12, alias `routined`). Retain that key and its password separately outside Git. This APK will not update an old-key installation in place. Before switching, verify a readable backup of the Markdown file and note your preferences and widget layout. Removing the old installation clears its local data and widgets. After installing, reselect the file, set permissions and preferences and add widgets again.

## Checks and limits

47 unit tests and three isolated Android tests passed. Verified both widget actions, reminder delivery with the revised room and its tap action, disabling reminders, and all four widget layouts. Checked file recovery and the planned alert on the phone. Both APKs passed alignment and v2/v3 signature verification. The new-key APK was not installed over the personal app. Android can defer alarms, especially without exact-alarm access. File edits are read on resume or refresh, not continuously. The startup speed target remains separate work.

## APK SHA-256

```text
d6a1b8307a23ad29ddabdb7af7b12828c8571e0d8a3a30a522ec3c34594c176b  Routined-0.4.0-release.apk
ec1bba3b4f3cf3ad09b3946c74cddee78f2a98284d2b94d64111116a83de62e4  Routined-0.4.0-rc-update.apk
```
