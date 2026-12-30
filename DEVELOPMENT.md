# Development handoff

**[Routined 0.5.1](docs/RELEASE-0.5.1.md).** See [alarm behavior](docs/PLAN-0.5.0.md), [previous release](docs/RELEASE-0.5.0.md), [verification](docs/TESTING.md) and [remaining work](TODO.md). `tools/icons.py` and `tools/check_ui.py` are optional artwork and wiring tools.

## Current state

Routined is personal and local-first. On 0.2.0-dev the user confirmed a real reminder worked, without measuring its exact arrival time. That confirmation is separate from the isolated device tests.

## Start here

1. Read README.md for use and build instructions, FORMAT.md for the Markdown contract, DESIGN.md for behavior and decisions, and TODO.md for unfinished work.
2. Install a compatible Android SDK and JDK, and configure the SDK using Android's normal local configuration. Do not commit machine-specific configuration or signing keys.
3. Run `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`. Do not build or sign a release until separately authorized. Use the isolated package for device work.
4. Test on an authorized physical Android phone. Never assume an APK build proves reminder delivery, widget rendering, reboot behavior or startup performance.

The release key is external to Git (PKCS12, alias `routined`). Align before signing. Run `apksigner sign --ks "$KEYSTORE" --ks-key-alias routined --out "$APK" "$ALIGNED"` and enter the password at the prompt. Run `apksigner verify --verbose --print-certs "$APK"` and compare the certificate to the previous release. Keep the old debug-key-compatible APK separate. Never commit keys, passwords, real routine files or contacts.

## Source map

- `app/src/main/java/app/routined/RoutineParser.kt`: CommonMark/GFM table parser, v1 validation and domain objects. Faculty initials are retained separately from displayed names.
- `ScheduleTimeline.kt`: pure time-zone-aware current/next/today calculation. `ReminderPlanner.kt`: pure generation of upcoming reminder times.
- `MainActivity.kt`: document picker, persistable access, serialized source reads, atomic last-valid snapshot, preference handling and sync state. `SyncRequestGate.kt` prevents an obsolete request from committing after a newer one begins.
- `ScheduleViews.kt` and `Theme.kt`: Compose screens, navigation, course/faculty and class details, source/reminder settings, light/dark/accent themes.
- `RoutineWidget.kt` and `WidgetPresenter.kt`: four Glance providers, shared rendering, theme and display summaries. Static widget-picker preview assets are in the drawable resources; their sample content is fictional.
- `RoutineAlarms.kt`: incremental reminder, widget and first-class registrations, delivery checks and recovery broadcasts.
- `WakePlanner.kt`: earliest eligible session, snooze, skip and vacation rules. `WakeSettings.kt` and `WakeControls.kt`: preferences, permissions, sound picker and alarm status. `WakeService.kt`: alarm playback, controls and lock-screen activity.
- `app/src/test`: local JVM tests for the parser, schedule calculation, reminder planning and widget summary.

## Data and refresh

The selected Markdown document is authoritative. On selection, app resume or manual refresh, the app reads and validates it off the UI thread; a successful result replaces an internal last-valid snapshot atomically. An inaccessible or invalid file leaves the last valid snapshot in place and displays an error. Widgets and scheduled alarms use the snapshot, not a continuous live file observer. Provider URIs can become invalid if a document is replaced; the user must reselect it. Background changes and cloud-provider behavior are not guaranteed.

The snapshot is currently the raw validated Markdown, not a Room database. Appearance, source and reminder preferences currently use Android shared preferences, not DataStore. Preserve these facts when changing the design or doing migrations; avoid deleting user state or claiming a migration has occurred.

## Scheduling and permissions

The optional first-class wake-up uses `setAlarmClock`, not the reminder fallback. Require precise access and enabled alarm notifications. On Android 14+ check full-screen access separately. The media playback foreground service owns audio, vibration and the bounded wake lock. The `wake` preferences hold consumed class dates and a possible snooze. `scheduled_alarms` stores registration signatures; handle recovery broadcasts even when these match.

Reminders default to 10 minutes before a class and offer several lead times. Android notification permission and precise-alarm access are separate. When a valid routine exists and reminders are enabled, a one-time in-app explanation appears if either access is missing; it links to the relevant permission prompt or settings and can be dismissed. Settings retains manual controls. Notification status also checks whether the class-reminders channel is blocked. Without precise-alarm access, alarms use an inexact fallback and may be late. A notification that arrives after the class start is discarded. Alarms are reconciled after source/settings changes and on relevant broadcasts. An isolated phone test delivered one synthetic exact reminder; reboot, inexact fallback, permission transitions, OEM battery restrictions and sustained reliability need further tests.

Widget refresh is requested on source/theme changes and around the next known class boundary, with a launcher periodic fallback. OS scheduling and launcher behavior can delay it. Glance update calls do not restart an already-active composition: the widget also observes an in-process revision signal so source/theme changes propagate during active sessions. A new process loads the current snapshot and preferences. Check both cases when modifying updates.

## Widget designs and previews

- Strip: 4×1, next/current class and compact details.
- Details: 4×2, full course and lecturer names, time and room.
- Studio: 3×2, large course code and lecturer initials.
- Compact: 2×2, concise course, time and initials.

The same Glance layout code renders each live widget. Picker PNGs are static fictional examples rendered from those same layouts on an Android device and have rounded alpha masks. They use a fixed dark sample palette; they cannot follow a user's live theme or real data. Launchers may size or crop previews differently. If layouts change, regenerate all previews from `WidgetLayout` using a fictional `WidgetSummary`, then visually compare each preview and live widget at its intended grid size. `WidgetRenderingDeviceTest` writes strip.png, standard.png, funky.png and compact.png to the isolated app’s files directory. Before uninstalling that test package, use `adb exec-out run-as app.routined.integration cat files/strip.png > app/src/main/res/drawable-nodpi/widget_preview_strip.png` for Strip and substitute the other names for each design. Check the PNGs before rebuilding.

## Reproducible physical-device tests

With one authorized phone connected, run:

```sh
./gradlew -PisolatedDeviceTest=true :app:connectedDebugAndroidTest
```

This installs and removes a **separate** `app.routined.integration` test app. Do not run it if that application ID contains data you want to keep: the test writes and deletes its own private fixture and preferences. It does not use the personal app's routine. It grants notification/exact-alarm access to the test package, creates a silent test channel, waits for a synthetic 10-minute-lead reminder, checks the rebuild and disable flow, and renders all four Glance layouts from fictional data. It may take around two minutes. Glance rendering does not prove that a particular launcher refreshes widgets at class boundaries. Check the Android test report for failures; preserve the distinction between this isolated debug test and the signed release build.

`WakeDeviceTest` checks independent scheduling, unchanged and room-only edits, vacation changes, reminder lead changes and skipped dates. `WakeDeliveryDeviceTest` leaves expired vacation rows in the fixture, waits for an actual OS trigger and checks that the foreground alarm stays active. It uses a silent WAV and disabled vibration to exercise Snooze, disabling, preview dismissal and preview timeout. A silent test does not measure sound, vibration or locked-device behavior.

### Opt-in alarm screen checks (after 0.5.0)

The alarm notification remains active. Android can show a banner instead of launching its full-screen intent while unlocked. With both full-screen access and **Display over other apps** enabled, the ringing service also opens the same single-task activity directly. It never dismisses keyguard. Use Settings → First class alarm to manage the grants; on some phones select Routined in the system list.

With permission to interrupt the phone, add `-Pandroid.testInstrumentationRunnerArguments.class=app.routined.WakeDeliveryDeviceTest -Pandroid.testInstrumentationRunnerArguments.alarmScreen=unlocked` to the isolated test command. Run `unlocked` and `fallback` first, starting unlocked. Only with explicit consent use `locked` or `off`: both put the device to sleep and may leave it locked. The test grants or denies special access only for the disposable package. Use a scheduled trigger, not Test alarm, to verify background presentation.

## Verification and privacy checklist

- Run the full unit suite and Android lint; inspect warnings rather than reporting a warning-free build.
- On the phone, test source selection, edit/refresh, invalid-file fallback and restart, each widget size, light/dark/accent changes, and real reminder delivery with permissions both allowed and denied.
- Test reboot/timezone/time changes and scheduling under battery restrictions. Do not change the user's clock, delete data, or reposition their widgets without consent.
- Measure cold and warm time-to-usable-dashboard on a specified device and release-like build; the 0.5-second target is unverified.
- Review the staged diff for private information and machine paths before pushing. Ignore rules do not prevent force-adds or detect every private document.
