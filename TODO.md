# TODO

## Decisions

- [x] Specify and version the Markdown format; use explicit sessions rather than automatic legacy-grid import.
- [x] Preserve `+` and `/` as literal separators; require explicit unknown faculty and location; support optional inclusive term end; defer holidays.
- [x] Select minimum API 26, compile/target API 36, AGP 8.11.1, Gradle 8.13, Kotlin 2.2.0 and Java bytecode 17.
- [x] Define startup target as time to usable cached dashboard on a release-like build, reporting cold and warm samples separately; select sample count when benchmarking.

## Command-line setup

- [x] Install Android SDK command-line tools, platform 36 and build-tools 36.0.0 under the user's home directory.
- [x] Install Gradle 8.13 under the user's home directory; reuse the system JDK and ADB. No Android Studio or emulator.
- [ ] Re-check free space and phone using `adb devices -l` before development.
- [x] Build and verify a temporary Kotlin/Compose debug APK with the installed command-line toolchain.
- [ ] Choose final app versions, generate the app project and Gradle wrapper, and configure the SDK location.
- [ ] Test project filesystem compatibility with the final app build.
- [ ] Build, install and launch the actual app on the connected physical device.

## App

- [x] Define v1 schema, fictional sample and baseline parser with validation diagnostics.
- [ ] Expand parser tests for time zones, malformed documents and additional edge cases.
- [x] Select document, retain read permission and expose manual refresh and source status; tested using a local Downloads provider.
- [ ] Verify synchronization with additional document providers, especially cloud-backed files.
- [ ] Replace the initial atomic raw Markdown cache with a normalized Room cache and DataStore preferences.
- [x] Implement baseline time-zone-aware weekly recurrence and current/next-class logic, with unit tests.
- [x] Add basic Today dashboard and weekly routine view.
- [ ] Complete the Today dashboard, day/week navigation, courses, faculty, class details and settings.
- [ ] Implement light/dark/system themes, accents and accessible states.
- [ ] Implement configurable 10-minute reminders, permissions and alarm reconciliation.
- [ ] Implement compact and expanded widgets with shared theme.
- [ ] Add sync failure, stale cache, permission and no-class states.

## Device verification

- [x] Verify local Downloads file edits, manual refresh, invalid-file recovery and cached data after restart; additional providers remain untested.
- [ ] Verify app-resume sync and inaccessible file recovery across additional providers.
- [ ] Test class timing, explicit lab sessions, term boundaries, timezone and schedule changes on the physical phone.
- [ ] Test notification permission, exact-alarm permission/fallback, reboot and class reminders.
- [ ] Test widget transitions, source changes, themes, launcher behavior and OS delays.
- [ ] Benchmark cold/warm startup on the physical phone and record results; test scrolling and large text.
- [ ] Document observed limitations, setup and backup instructions.
