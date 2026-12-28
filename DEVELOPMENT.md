# Development handoff

## Current state

Routined is a personal, local-first Android app. Version 0.1.0 is a **development release**, not a production-verified release. The app, four widget providers and reminder scheduling build successfully. Actual notification delivery, reboot recovery, long-term widget transitions, diverse Android versions and provider behavior have not all been verified. See TODO.md before picking up work.

## Start here

1. Read README.md for use and build instructions, FORMAT.md for the Markdown contract, DESIGN.md for behavior and decisions, and TODO.md for unfinished work.
2. Install a compatible Android SDK and JDK, and configure the SDK using Android's normal local configuration. Do not commit machine-specific configuration or signing keys.
3. Run `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`. The unsigned release APK and debug APK are under the app module's generated build outputs. `assembleRelease` does **not** configure a release signing key.
4. Test on an authorized physical Android phone. Never assume an APK build proves reminder delivery, widget rendering, reboot behavior or startup performance.

The first installable release was signed separately with the existing Android **debug key** to allow a personal test install and update the previous debug build. It is not signed with a durable production release key. Before relying on future upgrades, establish and back up a stable release key; changing signing identities can prevent an in-place update. Never commit private keys, passwords, real routine files or contacts.

## Source map

- `app/src/main/java/app/routined/RoutineParser.kt`: CommonMark/GFM table parser, v1 validation and domain objects. Faculty initials are retained separately from displayed names.
- `ScheduleTimeline.kt`: pure time-zone-aware current/next/today calculation. `ReminderPlanner.kt`: pure generation of upcoming reminder times.
- `MainActivity.kt`: document picker, persistable access, serialized source reads, atomic last-valid snapshot, preference handling and sync state.
- `ScheduleViews.kt` and `Theme.kt`: Compose screens, navigation, course/faculty and class details, source/reminder settings, light/dark/accent themes.
- `RoutineWidget.kt` and `WidgetPresenter.kt`: four Glance providers, shared rendering, theme and display summaries. Static widget-picker preview assets are in the drawable resources; their sample content is fictional.
- `RoutineAlarms.kt`: AlarmManager reconciliation, notification delivery, widget-boundary updates and relevant system-broadcast handling.
- `app/src/test`: local JVM tests for the parser, schedule calculation, reminder planning and widget summary.

## Data and refresh

The selected Markdown document is authoritative. On selection, app resume or manual refresh, the app reads and validates it off the UI thread; a successful result replaces an internal last-valid snapshot atomically. An inaccessible or invalid file leaves the last valid snapshot in place and displays an error. Widgets and scheduled alarms use the snapshot, not a continuous live file observer. Provider URIs can become invalid if a document is replaced; the user must reselect it. Background changes and cloud-provider behavior are not guaranteed.

The snapshot is currently the raw validated Markdown, not a Room database. Appearance, source and reminder preferences currently use Android shared preferences, not DataStore. Preserve these facts when changing the design or doing migrations; avoid deleting user state or claiming a migration has occurred.

## Scheduling and permissions

Reminders default to 10 minutes before a class and offer several lead times. Android notification permission and precise-alarm access are separate; the Settings screen exposes controls for both. User-requested automatic permission onboarding is still to be designed. Without precise-alarm access, alarms use an inexact fallback and may be late. A notification that arrives after the class start is discarded. Alarms are reconciled after source/settings changes and on relevant broadcasts, but reboot, process death, permission changes, OEM battery restrictions, DST edge cases and real-world delivery timing need further tests.

Widget refresh is requested on source/theme changes and around the next known class boundary, with a launcher periodic fallback. OS scheduling and launcher behavior can delay it. Glance update calls do not restart an already-active composition: the widget also observes an in-process revision signal so source/theme changes propagate during active sessions. A new process loads the current snapshot and preferences. Check both cases when modifying updates.

## Widget designs and previews

- Strip: 4×1, next/current class and compact details.
- Details: 4×2, full course and lecturer names, time and room.
- Studio: 3×2, large course code and lecturer initials.
- Compact: 2×2, concise course, time and initials.

The same Glance layout code renders each live widget. Picker PNGs are static fictional examples rendered from those same layouts on an Android device and have rounded alpha masks. They use a fixed dark sample palette; they cannot follow a user's live theme or real data. Launchers may size or crop previews differently. If layouts change, regenerate all previews from `WidgetLayout` using a fictional `WidgetSummary`, then visually compare each preview and live widget at its intended grid size. Automating this regeneration is still on TODO.md.

## Verification and privacy checklist

- Run the full unit suite and Android lint; inspect warnings rather than reporting a warning-free build.
- On the phone, test source selection, edit/refresh, invalid-file fallback and restart, each widget size, light/dark/accent changes, and real reminder delivery with permissions both allowed and denied.
- Test reboot/timezone/time changes and scheduling under battery restrictions. Do not change the user's clock, delete data, or reposition their widgets without consent.
- Measure cold and warm time-to-usable-dashboard on a specified device and release-like build; the 0.5-second target is unverified.
- Review the staged diff for private information and machine paths before pushing. Ignore rules do not prevent force-adds or detect every private document.
