# Testing Routined

## 0.3.0-rc1 · 2026-12-29

The release variant (version code 3) was aligned, signed with the existing Android debug key for personal use, verified with APK signature schemes v2 and v3 and installed in place on Android 17. The installed version and foreground activity were checked. Nothing was published.

- 40 unit tests passed, none skipped. Debug lint: 32 warnings. Release lint: 24 warnings. Neither reported errors. `python3 tools/check_ui.py` passed.
- Two isolated Android tests passed: synthetic exact reminder delivery and cancellation, and rendering all four Glance designs. The integration packages were removed. The final active-row contrast change was subsequently checked on the installed app.
- Inspected Today, Routine, Courses and Settings. Tried Light and Ocean and restored System brightness and System palette. The phone supplied a neutral palette. A screenshot confirmed the active row was legible after the contrast correction.
- All four picker PNGs came from the production layout with fictional data. The launcher registered four providers; final placement and resizing of every design remain unverified. See [audit](UI_AUDIT.md) for startup measurements and other outstanding checks.

## Previous build: 0.2.0-dev

Development version **0.2.0-dev**, version code 2, is a debuggable Android build signed with the local Android debug key. It is for personal testing, not publication. Install updates using the same signing key; an APK signed by a different key cannot normally update it in place. Do not commit keys or passwords.

On 2026-12-29, a debug build was installed on the connected Android 17 phone using `adb install -r`. The installed package reported version 0.2.0-dev and the activity launched. The `-r` option requests an in-place update; verify your own selected file and settings after opening the app.

## What has been verified

- The debug build completed. The full local unit suite reported 39 tests, 0 failures and 0 errors; debug lint reported 0 errors and 31 warnings. The SDK tools also emitted an XML-version compatibility warning.
- Two Android instrumentation tests passed on the connected phone using a separate, temporary `app.routined.integration` application and fictional data. One test verified that a cached synthetic schedule rebuilt exact reminders, that a 10-minute-lead notification appeared, and that disabling reminders removed a later alarm from the app's scheduled-alarm state. The other rendered all four Glance layouts and checked their expected text. This does not prove alarm cancellation under every system race or that a home-screen launcher updates at boundaries.
- Earlier manual testing verified the basic document selection and local Downloads edit/refresh/invalid-file fallback flow. The current build's newer sync-generation guard and permission onboarding have unit tests, but their complete interactive flows still need phone testing.
- The Today-to-Tomorrow rule, permission-onboarding decision, notification-access decision and stale-sync guard have local unit tests. A passing unit test is not proof of on-device presentation or Android permission behavior.

## Before testing

1. Open Routined and check that your existing file selection, theme and reminder settings are still as expected. If needed, copy the private, ignored `docs/Sample_Routine.md` to your phone and select it in **Settings**. The app reads the file on the phone/provider; a file left only on the computer is not automatically available to it.
2. For experiments, make a **separate copy** of your routine and select that copy. Do not delete or overwrite the real document. Record your original selection so you can restore it. While the test copy is selected, reminders and widgets use that copy after synchronization, not your normal routine.
3. Keep the phone's real clock and time zone unchanged. Use a temporary class with the correct weekday and times instead. Ensure its start is within the test term, its end is later than its start, and it does not overlap another class.

## Manual functional checklist

### Source and last-valid data

- [ ] Select the test copy in Settings. Confirm the dashboard, course names, faculty, room and weekly schedule match it; check the displayed sync status.
- [ ] Edit a visible course name in the same test file. Return to the app or use **Refresh** and verify the new name appears in the app and widgets. External changes are not watched continuously; provider and Android background restrictions can delay updates until a successful sync.
- [ ] Introduce an invalid value in the test file, for example change a class start from `08:50` to `8:50`. Refresh. Confirm an error appears and the last valid schedule remains visible. Restore the valid value and verify a successful sync.
- [ ] If using a cloud provider, test it separately. Replacing a file can invalidate its persisted URI even when its name is the same; if access is lost, select the document again. Do not infer cloud-provider behavior from local Downloads testing.

### Reminders

- [ ] In your separate test copy, add a non-overlapping class for today starting at least 20 minutes from now. Set reminders to 10 minutes, select/refresh the file, and leave the app. Confirm a notification arrives around 10 minutes before the class, with the correct course, time, lecturer and room. Tap it and confirm it opens Routined.
- [ ] Disable reminders before another future test class. Confirm its notification does not arrive, then restore the setting. Android can delay inexact alarms; if precise-alarm access is denied, a reminder may arrive late or be discarded once the class has started.
- [ ] If you choose to test permissions, note their current settings first. Test notification access and precise-alarm access separately, return to the app and check Settings displays the correct status. The explanation is shown once when needed and can be dismissed; an already-dismissed explanation is not expected to reappear. Use Settings to restore access afterward. Do not clear app data merely to retest onboarding, because that removes the selected source and local settings.
- [ ] At a convenient time, test a reminder after a normal phone reboot and check any device-specific battery restrictions. This has not yet been verified.

### Dashboard and widgets

- [ ] Check current and next classes before, during and after a temporary class. After the last class of the day ends, the dashboard should show tomorrow's date and schedule; on a day with no classes it remains on today.
- [ ] Add the Strip (4×1), Details (4×2), Studio (3×2) and Compact (2×2) widgets as desired. Check course code/name, lecturer, time and room where that design has room for them. Check the transition around a class start/end and note any delay.
- [ ] Change the app's light/dark mode or accent and check the live widgets update. Picker previews are static fictional examples with a fixed dark palette, so their colours and data do not track your settings.
- [ ] Record any launcher resizing or clipping issue for the separate UI session. Do not assume the automated Glance-rendering test exercised your launcher.

### Finish

- [ ] Reselect and refresh your original routine. Confirm its classes, reminder settings and widgets are restored. Remove only the temporary test document and widgets you no longer want.
- [ ] If anything fails, record the approximate time, expected and actual behavior, whether notifications/exact alarms were enabled, and the source provider. Avoid sharing your private routine or contacts in public reports.

## User feedback: 2026-12-29

On 0.2.0-dev, the user reports source and sync checks, widget functionality, the Today-to-Tomorrow behavior, permissions, and **notification delivery working**. Widget design changes are deferred to the UI-polish phase. After an initial report of a missing reminder, a read-only inspection found the selected test class was still in the future and Android had an exact alarm registered for 10 minutes before it; notification permission and the exact-alarm app operation were allowed. The user subsequently confirmed that the notification worked. The user did not specify the exact arrival time, so this confirmation alone does not establish its precision or long-term reliability.

## Remaining work

Reboot and inexact-alarm behavior, permission-dialog interaction, widget boundary updates in a real launcher, broader provider compatibility, long-term OEM background restrictions, accessibility and the 0.5-second startup target remain to be tested. Holidays and one-off cancellations are not represented in the v1 weekly format. Room/DataStore migration and UI refinement remain future work; they are not required to read the current Markdown snapshot.

For build details, source map, automated tests, signing and privacy guidance see `DEVELOPMENT.md`, `FORMAT.md`, `ARCHITECTURE.md` and `TODO.md`. Automated device tests use a separate application ID and should not be run if that test ID contains data to keep.
