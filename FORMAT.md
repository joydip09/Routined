# Routine import, export and backup

## Standalone planner (v0.7.0)

Whole-week durations are saved as inclusive end dates. One week beginning Monday ends Sunday. Leave the end unset for an open semester. There is no separate `weeks` row.

Files are optional. Use **Import from Markdown** or **Restore backup** on first launch, or **Settings → Data management** later. Review before replacing a routine; this is not a merge. Editing or deleting the file later does not change the app.

- **Export Markdown v2:** A readable timetable preview followed by a fenced `routined-v2` JSON block. The block, not the preview, is authoritative. It contains `term`, `courses`, `teachers`, `slots`, `breaks` and `skips`. A dated slot can replace a weekly slot by `origin` and `original` date. Empty dates denote weekly recurrence. The block supports unassigned rooms/teachers and multiple vacation ranges. Contact fields and personal cancellations are excluded. Check names, titles and locations for private text before sharing.
- **Classic v1:** Use the tables below for hand editing or compatibility. Export is for simple schedules with codes, teacher initials and rooms. Use v2 for richer edits. Neither Markdown format is a full personal backup.
- **Save private backup:** JSON v3 retains `routine`, `preferences`, `study` and `twelve`. It adds the semester minimum and the snapshot of an ongoing transfer in `study`, and teacher IDs and attribution in each history row. Versions 1 and 2 still import with a 60% minimum. Version 1 starts with no study records and 24-hour display. Version 2 keeps marks and notes; unresolved historical teachers need review. Neither Markdown export includes private study data or the minimum. Times in files remain 24-hour. Personal reminders use local date and time in the semester zone and are not class alerts.
- **Keep backups private:** Files are unencrypted and include contacts, archived entries, cancellations, appearance, alert preferences and consumed wake dates. Restore resets sound to device default and excludes active snoozes and system grants. Recheck alarm access afterward. Back up before uninstalling.

## Routine format v1

Routined reads a UTF-8 Markdown file. Version 1 requires the four level-2 headings and GitHub-style tables shown below. Column names and order are fixed; heading and column names are case-insensitive. Other Markdown can be present but is not used. The sample is fictional and contains no personal data.

```markdown
# Example routine

## Settings
| Key | Value |
| --- | --- |
| version | 1 |
| timezone | Asia/Dhaka |
| start | 2026-12-20 |
| end | 2027-04-30 |

## Courses
| Code | Name |
| --- | --- |
| ENG 100 | Example Engineering |
| LAB 101 | Example Laboratory |

## Faculty
| Initial | Name |
| --- | --- |
| AA | Lecturer A |
| BB | Lecturer B |
| X | Not specified |

## Classes
| Day | Start | End | Course | Lecturers | Location |
| --- | --- | --- | --- | --- | --- |
| Sunday | 08:50 | 09:40 | ENG 100 | AA | Room 1 |
| Sunday | 10:40 | 13:10 | LAB 101 | AA + BB | Lab 1 |
```

- `version`, `timezone` (IANA zone, e.g. `Asia/Dhaka`), and `start` (ISO date) are required. `end` is optional and, when present, inclusive. Classes recur on their weekdays within these dates. Times use 24-hour `HH:mm`; a class must end the same day and strictly after it starts.
- Each class row is **one complete session**. Write a three-period lab as one row with its full start and end time; the app does not silently merge rows. Classes may touch at boundaries but must not overlap on the same weekday.
- Course codes and faculty initials are case-sensitive unique identifiers. Every class must reference an existing course and faculty entry; location must not be empty. For an unknown lecturer, explicitly define an entry such as `X` above. `+` and `/` are displayed as written between resolved names; `/` is not interpreted as a rotation.
- An invalid table, identifier, date, time zone or overlap rejects the import without replacing your routine. Use escaped `\|` for literal pipe characters inside table cells.
- Overnight sessions and automatic import of the older grid format are not supported.

## Vacation (optional, Routined 0.5.0+)

To pause the schedule, insert both rows directly inside the `## Settings` table, with no blank line before them:

```markdown
| vacation_start | 2027-01-10 |
| vacation_end   | 2027-01-20 |
```

This example silences January 10 through January 20 **inclusive** in the routine timezone. Normal scheduling resumes January 21. Use the same date twice for one day off. Remove both rows to clear the vacation. Only one range is supported. Missing, invalid or reversed dates fail validation; the last valid schedule stays active.

Vacation overrides even makeup classes. No automatic wake-up, snooze or reminder may fire during the break, including one for an early class the following morning. A class inside the break cannot trigger an alert the night before. In 0.6.0, edit vacations directly in Settings; 0.5.x users refresh the file.

## One-off changes (optional, Routined 0.4.0+)

Keep the normal weekly rows. Append this section once, using dates in the routine timezone. This example works with the sample above:

```markdown
## Changes
| Date | Action | Start | End | Course | Lecturers | Location |
| --- | --- | --- | --- | --- | --- | --- |
| 2027-01-03 | cancel | 08:50 | | ENG 100 | | |
| 2027-01-03 | room | 10:40 | | LAB 101 | | Lab 2 |
| 2027-01-04 | makeup | 14:00 | 14:50 | ENG 100 | AA | Room 3 |
```

- For `cancel` or `room`, match the original course and start time on that date. Leave End and Lecturers blank. Only `room` takes a new location.
- For `makeup`, fill every cell. To reschedule, cancel the original and add a makeup. Cancellations apply first, so the new class can reuse the old slot. Duplicate edits, overlaps and dates outside the term are rejected.
- For recurring days off, optionally add `| holidays | Friday, Saturday |` inside the Settings table. It excludes normal classes on those weekdays. A dated makeup can still run then. Omit this setting if the weekly table already reflects your days off.
- For v0.6.0, import the file once and edit classes in the app. Fix invalid rows before importing again. Failed validation leaves the existing routine intact.

In 0.5.x file checks happen on selection, resume or manual refresh. Alarm lead times, sound, skipped alarms and in-app cancellations are not Markdown rows.
