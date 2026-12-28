# Routine format v1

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
- A file with invalid tables, identifiers, dates, time zone or overlaps is rejected and the last valid cache is retained. Use escaped `\|` for literal pipe characters inside table cells.
- The v1 weekly format does not yet express holidays, one-off changes, overnight sessions, or term exceptions. Do not assume a class is cancelled on a holiday. Automatic import of the older grid format is not implemented; convert it to the explicit v1 table.

This is a format contract for the current parser. The first development release includes a dashboard, weekly routine, settings, widgets and reminders; exact-alarm and notification permissions plus additional device verification are needed. Background file synchronization is not continuous.
