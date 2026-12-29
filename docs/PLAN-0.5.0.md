# Routined v0.5.0 — Smart alarms, vacations & battery optimization

Implementation reference for [v0.5.0](RELEASE-0.5.0.md). See [verification and remaining manual checks](TESTING.md). Markdown v1 supports optional vacation dates; existing files remain valid. No backend, account or database migration. Attendance, semester progress, backup and further startup work stay in [Later](../TODO.md#later).

## 1. Schedule only what changed

Compute the desired reminders, wake-ups and widget boundaries from the same last-valid dated schedule. Compare them with the registered plan by type, occurrence, trigger time and delivery mode. Keep separate identities so one type cannot overwrite another. Serialize updates and reject stale refreshes.

- Unchanged resume or theme change: no alarm churn. A theme change may still redraw widgets.
- Add, remove or move a session: change only affected entries. A room or lecturer edit must update displayed details without shifting the trigger. Recheck the current occurrence at delivery and on tap.
- Lead time or toggle changes: update only that feature. Extend the scheduling window as time passes. If a refresh fails, retain the last valid plan and show the existing Retry flow.
- Reboot, app update, clock or timezone change, lost/restored permissions or uncertain registration: reconcile fully. Never assume a saved ID proves an OS alarm still exists. Preserve fired and skipped dates through recovery.

### Vacation dates in the source Markdown

Add these optional rows to the existing `## Settings` table when needed. Omit both for no vacation.

```markdown
| vacation_start | 2027-01-10 |
| vacation_end | 2027-01-20 |
```

- Both dates are inclusive in the routine timezone. Equal dates mean one day off. Reject missing, malformed or reversed dates with a line-specific error and keep the last valid schedule.
- Vacation overrides even explicit makeup classes. Today, Routine and widgets must skip affected sessions. Suppress alarms and reminders for those classes, even if due the night before. Do not ring, snooze or notify during vacation, even for an early class the next day.
- On successful refresh, apply edited or removed dates and cancel affected pending alerts. Resume automatically after the end date, even for breaks longer than the scheduling window. Never replay missed alerts.
- See [vacation syntax](../FORMAT.md#vacation-optional-routined-050). Leaving expired dates in the file must not shorten later alarms.

## 2. Dashboard and widgets

Run the dashboard clock only while Today is visible and the screen is active. Pause on other tabs, backgrounding and lock. Recompute from the current instant on return; do not replay missed ticks. Wake for the next displayed countdown change, progress update, class boundary or date rollover. Settings can update its next-alert text independently. Widgets must still refresh at class boundaries, after edits and after cancellations even with the app closed or both alert toggles off.

## 3. First-class rules

Use the routine timezone and inclusive term dates. Apply weekly days off, Markdown changes and local cancellations before selecting the earliest session of the **whole class day**, not the next remaining session each time the app opens. Schedule one automatic wake-up per class date. Ordinary reminders remain independent for every class, including the first.

| Situation | Expected result |
| --- | --- |
| No classes, outside term, holiday or all sessions canceled | No wake-up. An explicit makeup on a day off still counts. |
| First class canceled before ringing | Move the alarm to the new first class if its wake-up time is still ahead; otherwise remove it. |
| Undo, earlier makeup, time edit or refreshed file | Recalculate the first class. Replace the old trigger, never leave duplicates. |
| First class already started or wake-up time passed | No catch-up ring and no promotion of an ordinary later class just because the first ended. |
| Alarm already fired, dismissed or timed out | Do not ring again for that class date after changes, restart or clock rollback. Only an explicit snooze may repeat. |
| Lead time crosses midnight | Ring on the previous evening but associate the alarm with the class date. Check timezone and daylight-saving transitions. |
| Skip next alarm | Skip that class date, including a replacement first class. Preserve later days and all ordinary reminders. Show the next eligible date. |
| Test alarm | Preview sound, vibration and controls without consuming, skipping or rescheduling a real alarm. |
| Alarm disabled or session removed while snoozed | Clear obsolete snoozes. Revalidate before ringing; never snooze into or beyond class start. |
| Regular reminders disabled | Wake-ups still work when enabled, and vice versa. Neither toggle disables widgets. |

## 4–5. Ringing and settings

Routined owns the ringing alarm; do not create entries in the phone’s Clock app. Use `AlarmManager.setAlarmClock()` for the user-visible wake-up, alarm audio rather than a notification sound, device default sound initially, optional vibration, Dismiss, Snooze and a configurable timeout. Stop sound and vibration on every exit. Provide accessible controls while locked and a notification fallback when full-screen presentation is unavailable.

Add **First class alarm** beside **Class reminders**. Default off on fresh installs and upgrades. Offer 30, 40 and 50 minutes (default 40). Show the next scheduled wake-up date/time and first class in Settings and a compact indicator on Today. Example: 08:50 class → 08:10 wake-up; the default 10-minute reminder remains at 08:40. Prioritize **Test alarm** and **Skip next alarm**.

Precise access and enabled wake notifications are required. Full-screen access is separate; notification actions remain available without it. Ordinary reminders retain their inexact fallback. Snooze lasts five minutes and must end before class. Automatic ringing stops after 1, 3 (default) or 5 minutes, or earlier at class start. Test alarm stops after 15 seconds and cannot be snoozed.

## 6. Verification checklist (release work requires separate approval)

- Unit-test the table above, unchanged-plan no-ops, reminder changes, stale edits, term boundaries and timezone changes.
- Use an isolated app and fictional schedule on the physical phone. Check actual ringing and controls awake, locked, idle and with the UI closed. Test permission denial and restoration, skips, snooze, timeout, reboot recovery and no duplicate rings. Ask before rebooting or changing device-wide settings.
- Verify timer pause/resume, all four widget boundaries and ordinary reminders independently. Record observed delivery separately from scheduled times. Run unit/device tests, lint and release build; verify alignment and signing continuity with v0.4.1. Keep private data and signing material out of Git.
