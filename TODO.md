# TODO

## Decisions

- [ ] Specify and version the Markdown format; decide which parts of the supplied routine are imported automatically.
- [ ] Clarify `+` vs `/` lecturer semantics, unknown `X`, term end date, location overrides and holidays.
- [ ] Choose minimum Android version and compatible SDK, AGP, Gradle, Kotlin and Java versions.
- [ ] Define benchmark procedure and precise <0.5 s startup measurement conditions.

## Command-line setup

- [x] Install Android SDK command-line tools, platform 36 and build-tools 36.0.0 under the user's home directory.
- [x] Install Gradle 8.13 under the user's home directory; reuse the system JDK and ADB. No Android Studio or emulator.
- [ ] Re-check free space and phone using `adb devices -l` before development.
- [x] Build and verify a temporary Kotlin/Compose debug APK with the installed command-line toolchain.
- [ ] Choose final app versions, generate the app project and Gradle wrapper, and configure the SDK location.
- [ ] Test project filesystem compatibility with the final app build.
- [ ] Build, install and launch the actual app on the connected physical device.

## App

- [ ] Implement versioned schema, sample without sensitive contact details, parser and validation diagnostics.
- [ ] Add parser tests for times, references, multiple lecturers, labs, overlaps and malformed documents.
- [ ] Select document and retain read permission where supported; expose refresh and source status.
- [ ] Implement atomic last-valid Room cache and DataStore preferences.
- [ ] Implement time-zone-aware recurrence and current/next-class logic, with tests.
- [ ] Implement Today dashboard, routine, courses, faculty, class details and settings.
- [ ] Implement light/dark/system themes, accents and accessible states.
- [ ] Implement configurable 10-minute reminders, permissions and alarm reconciliation.
- [ ] Implement compact and expanded widgets with shared theme.
- [ ] Add sync failure, stale cache, permission and no-class states.

## Device verification

- [ ] Verify external Markdown edits and manual/app-resume sync, including inaccessible or invalid file recovery.
- [ ] Test class timing, merged labs, term boundaries, timezone and schedule changes.
- [ ] Test notification permission, exact-alarm permission/fallback, reboot and class reminders.
- [ ] Test widget transitions, source changes, themes, launcher behavior and OS delays.
- [ ] Benchmark cold/warm startup on the physical phone and record results; test scrolling and large text.
- [ ] Document observed limitations, setup and backup instructions.
