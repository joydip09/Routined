# Routined 0.3.0-rc1 · Bugs and improvement ideas

29 December 2026 · Personal release candidate. For test results see [Testing](TESTING.md). Priorities reflect the consequences of a wrong schedule or missed class, not the effort involved.

## Findings

| Priority | Status | Finding and how to check it |
|---|---|---|
| High | Open: timing target not established | After installing the final APK, Android reported a warm launch of 837 ms, over the 500 ms goal. A previous warm return took 139 ms. Neither measures exactly when cached classes are usable. Measure cold starts and warm returns separately with the same file, recording first usable content and reporting median and slowest samples. |
| Medium | Open: code review | In Routine, pick a day other than today, scroll down, then change days. The day selector scrolls away with the list. Returning to the top is necessary to switch. Pin the selector and reset scroll on day changes; test a long day and landscape. |
| Medium | Open: code review | The 4×2 Details layout limits the title to one line below 155 dp high and names to one line below 195 dp. Long course names or multiple lecturers may be cut off. Try both with larger text on the launcher. Prioritize names over the room and decoration when height is limited. |
| Medium | Open: code review | The 4×1 Strip shows a weekday but drops the date. With a future term, the next Tuesday on the schedule need not be this coming Tuesday. Show a short absolute date for distant events and test a term starting two weeks ahead. |
| Medium | Fixed | The active row could use a low-contrast secondary text color over a light dynamic container in dark mode. It now uses the matching foreground color. Inspected the corrected row on the phone. |
| Medium | Fixed | Alternative lecturers could appear as joint lecturers in widget initials. A regression test now checks that slash-separated initials retain the slash. |
| Low | Fixed | Settings could show a stale hard-coded version. It now reads the build version; the installed screen showed 0.3.0-rc1. |

The previous notification report was closed by user confirmation. Delayed alarms under battery restrictions are a test gap, not a newly observed failure.

## Suggested improvements, in order

1. **Reminder diagnostics.** Put the next planned notification time, schedule time zone and permission state together in Settings. Offer a clearly labeled test notification. Distinguish planned from delivered.
2. **One-off exceptions.** Add dated cancellations, room changes and makeup sessions to a versioned Markdown extension. Check Today, reminders and every widget against the same resulting occurrences. Keep the current file format valid.
3. **Safer file recovery.** When an edit fails, show the last successful source and time, the failing row and a Retry action. Preview a different file before switching so cached data cannot be mistaken for its contents.
4. **Better use of gaps.** Between classes, show the break length and next room. Let tapping a widget open that occurrence rather than the general dashboard. Keep the full location in the detail sheet.
5. **Accessibility and navigation.** Test TalkBack, large fonts and narrow landscape. Give each weekday a full-size target, use a scrollable row if needed, and retain search and position when returning from a detail sheet.
6. **Widget customization.** Offer a preview with fictional data, per-widget room versus lecturer priority, and an optional privacy mode that shows only code and time.

## Before treating this as production-ready

- Compare all four sizes in the actual launcher with the picker, including resize, light/dark transitions, wallpaper changes, long titles and class boundaries. A rendered test image is not a launcher screenshot.
- Verify delivery after reboot, in idle mode, with precise alarms denied and after restoring permission. Retest file revocation and replacement using a disposable file.
- Run the startup measurements above and accessibility checks, review release lint warnings and test the non-dynamic fallback on an older Android device.
- Decide how to retain and back up the signing identity before relying on long-term upgrades. Do not put a signing key in the repository. A different key may require reinstalling and reselecting the file.
