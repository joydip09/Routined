# Testing Routined

## 0.7.2 · Attendance by teacher and sliding navigation

- All 96 JVM tests passed in both debug and release. All 11 isolated Android tests passed. No skips. Debug/release lint: 36/33 warnings, no errors. Signature v2/v3, alignment, unchanged permissions and signing continuity verified.
- Upgraded a populated v0.7.1 test app on a physical phone. Preserved 13 of 16 attended and a private note, separated 5/8 from 8/8, checked the next-miss warning in Today, Routine and Courses, moved one absence to the other teacher and undid the correction. Rejected 101%, saved 75% and verified after restart. Transferred three future sessions and verified the prior teacher retained 5/8 and a final warning with none remaining.
- Inspected dark-theme phone screenshots and sampled navigation motion. The white indicator remained present throughout a 422-frame recording of taps, a long jump, partial and full swipes and rapid retargeting. JVM tests cover reversed coordinates; the large-text device test exercises the shared action row.
- Still manual: full TalkBack walkthrough, disabled-animation and narrow-screen matrix, real file-picker round trips, and prolonged standby/reboot. Backup compatibility, private field redaction and correction persistence were exercised in code.

## 0.7.1 · First use and clearer controls

Isolated debug build, version code 11. All 85 JVM and 10 connected Android tests passed without skips. Debug lint: 36 warnings, no errors. Debug APK and test assembly, UI wiring and whitespace checks passed.

- Fresh setup on a physical phone: resumed after restart, added a course without a teacher, switched between Weekly and One date, saved two weekdays, checked the recap, declined alerts and corrected attendance. Dismissed tips stayed dismissed after restart. Separately skipped setup, then created a course inside Add first class. Checked empty teachers, unmatched search, offline help and light/dark layouts.
- Upgraded an isolated v0.7.0 fixture containing two weekly slots, a mark and a note. Compared semester, course, slots, history, note, study settings, revision, app and wake preferences, and scheduler state. Only the registration operation counter changed. No active snooze was in this fixture. Existing users saw no tips. Rechecked the Monday date across New Year.
- Instrumentation exercised a large-text row at 2× font scale via Android accessibility, checked its minimum height and single activation, and verified reminder and note delivery, wake/snooze, widgets and database transactions.
- [Release APK](RELEASE-0.7.1.md): 85 release unit tests passed. Release lint: 33 warnings, no errors. Alignment and v2/v3 signatures verified; certificate matches v0.7.0. No release installation performed.
- Still manual: uncoached first-time user timing, full TalkBack and reduced-motion walkthroughs, rotation with drafts, permission revocation, end-to-end file picker and restore flows, and upgrading during an active snooze. No measured speedup claim.

## 0.7.0 · Isolated debug build

81 JVM tests and 9 Android 17 phone tests passed, no skips. Debug lint: 36 warnings, no errors. Debug assembly, UI wiring and whitespace checks passed.

The [signed release](RELEASE-0.7.0.md) passed alignment and v2/v3 verification. Release lint: 33 warnings, no errors. The signing certificate matched the installed v0.6.0. A separate in-place upgrade to version code 10 preserved the app ID and first installation timestamp. The phone APK hash matched the release and the activity launched successfully.

- Upgraded a populated isolated 0.6.0 database in place. Confirmed Monday December 28 in the week of December 30, 2026. Exercised Absent → Attended, course totals, note creation, restart, 12-hour display, swipe, cancellation and restoration.
- Tested simultaneous class and private note notifications, both tap destinations, hidden note content, wake/snooze behavior, widget taps and all four widget layouts in both clock formats. Database tests cover marks and notes across deletion and replacement; JVM tests cover both archive versions, date boundaries and history.
- Still manual: real reboot and prolonged idle, locked-screen matrix, end-to-end system file picker round trips and large-font/reduced-motion checks. The test package was removed.

## 0.6.0 · Standalone planner

70 JVM tests and 8 isolated Android 17 tests passed with no failures, errors or skips. Lint: no errors; 36 debug and 33 release warnings. The [release APK](RELEASE-0.6.0.md) is non-debuggable, version code 9. Alignment and v2/v3 signatures passed; its signing certificate matches 0.5.1.

- Fresh install: created a semester without a file, restarted during setup, added a course, teacher and two weekdays, declined alerts and checked saved classes after restart.
- Upgrade: canceled a fictional class in 0.5.1, updated the isolated app in place, confirmed migration, removed the test snapshot and restarted. The cancellation persisted and Undo restored the original room.
- Regression coverage: transaction rollback, stale writes, backup preferences, missing IDs and collections, share privacy, multiple teachers, date limits, closures, import preview, reminder delivery, wake-up and snooze, four widget layouts and current/next taps.
- Not repeated on this build: reboot, prolonged idle, the full lock-screen matrix and end-to-end file picker trials. The signed APK was not installed on the personal app.

## 0.5.1 · Scheduled alarm screen

The [release APK](RELEASE-0.5.1.md) is non-debuggable, version code 8. Alignment and v2/v3 signature verification passed. Its signer matches v0.5.0. Release lint: 36 warnings, no errors. The checks below used the isolated debug package, not an in-place release upgrade.

On Android 17 the original scheduled alarm posted a notification with full-screen access granted but did not focus the alarm screen while unlocked. The foreground preview was not an equivalent test. The original screen-off failure was reported by the user; the exact system decision was not captured.

With both full-screen and display-over-other-apps access, three silent scheduled trials passed: unlocked on Home, locked with the display lit, and locked with the display off. Before delivery the test checked display and lock state. After delivery it checked an interactive display, focused `WakeActivity`, active notification and retained keyguard where applicable. Notification Dismiss closed both. With both grants denied, a separate unlocked trial verified the notification fallback. No notification tap was used to open the screen.

59 unit and 6 standard isolated device tests passed; debug lint had 39 warnings and no errors. These trials do not measure audible playback, overnight idle or behavior on other devices.

## 0.5.0 · December 29, 2026

59 unit tests and 6 isolated Android 17 debug tests passed with no failures, errors or skips. Debug and release lint: 0 errors, 42 and 34 warnings respectively. UI wiring and whitespace checks passed.

The [signed release](RELEASE-0.5.0.md) is non-debuggable, package `app.routined`, version code 7. Alignment and v2/v3 signature checks passed. The certificate matches the official v0.4.1 APK. The previous artifact's checksum was unchanged. The release APK was not installed or upgrade-tested on the personal phone.

- **Vacation:** Inclusive dates, a single day, invalid pairs, overlapping makeups, long closures, removal and previous-evening triggers. The sample example was enabled in memory only. A phone regression reproduced a wake-up that was scheduled but stopped immediately because a past vacation start capped its duration. The fixed service stayed active after the break with both rows still present.
- **Wake planning:** Earliest class only, cancellation and replacement, skipped or fired dates, no catch-up, makeup-only schedules, term limits, midnight, timezone and daylight-saving transitions. Snooze must still target the first class and precede its start.
- **Phone:** A silent exact wake-up produced foreground controls. Snooze registered a new trigger; disabling cleared it. Re-enabling advanced beyond that class. Dismiss and the 15-second test timeout preserved the next real alarm. Identical and room-only changes did not reschedule alarms. Changing reminder lead time updated only reminders. Vacation insertion and removal moved and restored the wake-up.
- **Regressions:** Actual ordinary reminder delivery, source-specific cancellation, all four widget renders and separate current/next widget taps passed in the disposable package. See [test procedure](../DEVELOPMENT.md#reproducible-physical-device-tests).

**Manual checks still open:** Audible sound and vibration, full automatic ring duration, snooze re-delivery, lock screen, extended idle, reboot, permission revocation/restoration, dashboard pause/resume and real launcher transitions. Ask before rebooting or changing device-wide settings. These tests do not quantify battery savings.

## 0.4.1 · Cancellations and cached startup

48 unit tests and four isolated Android 17 tests passed. Debug and release lint found no errors (34 and 26 warnings respectively). The release APK passed alignment and v2/v3 signature verification. Its signing certificate matches the v0.4.0 release. An in-place upgrade was not tested on the personal installation.

Open an ongoing or upcoming session from Today or Routine and tap **Mark canceled**. The session is skipped on this device only. **Undo** is available until its scheduled end. The weekly Markdown file is not edited. The local decision follows the selected document, course and start instant, not a replacement file or a rescheduled start.

On Android 17, an isolated two-class fixture confirmed the countdown moved to the next class, cancellation survived a cold restart, and Undo worked for ongoing and upcoming sessions. Reloading the unchanged file preserved the cached file’s inode and timestamp.

For startup, an isolated release variant reported fully drawn after the cached dashboard was ready. Five force-stopped starts with a local source measured **861, 471, 473, 513, 530 ms** (median **513 ms**). After explicitly requesting Android `speed-profile` compilation, five measured **567, 471, 472, 504, 477 ms** (median **477 ms**). The 500 ms goal is not consistent, especially on first launch. These are not measurements of a full semester, a cloud provider or first-time setup.

## 0.4.0 · 2026-12-29

47 unit tests and three isolated Android 17 tests passed. The delivery test used a dated room change, observed its synthetic alert 175 ms after the planned instant, opened the revised class and checked the later reminder was removed when disabled. This is one observation, not a delivery guarantee. The widget tests rendered four sizes and invoked both the current and following class actions on an inflated Details widget. All four next-only images matched the picker PNGs byte for byte.

An isolated phone check used a deliberately invalid local fixture. Line 18 was identified, the saved room stayed visible, and Retry loaded the corrected one-off room. Settings showed the planned 14:50 UTC alert for the 15:00 fixture. No personal file was edited. Debug and release lint reported zero errors, with 32 and 24 warnings respectively. Both release APKs passed alignment and signature checks. See [release notes](RELEASE-0.4.0.md) for the signing distinction.

## 0.3.0-rc2 · 2026-12-29

Installed the signed personal update in place. The selected routine loaded. All 41 unit tests passed, including adjacent-class widget transitions. Debug lint reported 32 warnings and no errors.

On the phone, an isolated schedule with 14 classes per day showed the break countdown and next room. After scrolling, weekdays stayed visible and switching days returned to the first class. The widget test rendered upcoming and in-progress examples at 350×116, 350×247, 258×247 and 167×247 dp. It checked the text span, dates, long names and clipping. Re-rendered previews matched all four source PNGs byte for byte.

The Compact picker preview was visible. No Routined widgets were placed during the check. Android registered the next exact widget alarm for the next class start; actual launcher refresh timing remains unverified.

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

Reboot and inexact-alarm behavior, broader provider compatibility, long-term OEM background restrictions, accessibility and the 0.5-second startup target have not been fully characterized. The optional Changes table and weekly days off are supported from 0.4.0.

For build details, source map, automated tests, signing and privacy guidance see `DEVELOPMENT.md`, `FORMAT.md`, `ARCHITECTURE.md` and `TODO.md`. Automated device tests use a separate application ID and should not be run if that test ID contains data to keep.
