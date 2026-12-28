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
- [x] Build and install the first debug-key-signed release APK on the connected phone.
- [ ] Configure, securely back up and document a durable release signing key before relying on future upgrades.
- [ ] Automate generating picker previews from the shared Glance layouts and fictional sample data.

## App

- [x] Define v1 schema, fictional sample and baseline parser with validation diagnostics.
- [ ] Expand parser tests for time zones, malformed documents and additional edge cases.
- [x] Select document, retain read permission and expose manual refresh and source status; tested using a local Downloads provider.
- [ ] Verify synchronization with additional document providers, especially cloud-backed files.
- [ ] Replace the initial atomic raw Markdown cache with a normalized Room cache and DataStore preferences.
- [x] Implement baseline time-zone-aware weekly recurrence and current/next-class logic, with unit tests.
- [x] Add basic Today dashboard and weekly routine view.
- [x] Add Today dashboard, daily navigation, searchable courses and faculty, class details and file settings.
- [x] Add light/dark/system themes and accent selection shared with widgets; broader accessibility testing remains.
- [x] Implement configurable reminders and alarm reconciliation; end-to-end delivery and reboot tests remain.
- [x] Implement four widget layouts and picker previews; launcher resizing and boundary transitions remain to be tested.
- [ ] Add an in-app permission onboarding popup for notification and exact-alarm access.
- [ ] Expand sync failure, stale cache and permission UX.

## Device verification

- [x] Verify local Downloads file edits, manual refresh, invalid-file recovery and cached data after restart; additional providers remain untested.
- [ ] Verify app-resume sync and inaccessible file recovery across additional providers.
- [ ] Test class timing, explicit lab sessions, term boundaries, timezone and schedule changes on the physical phone.
- [ ] Test notification permission, exact-alarm permission/fallback, reboot and class reminders.
- [ ] Test widget transitions, source changes, themes, launcher behavior and OS delays.
- [ ] Benchmark cold/warm startup on the physical phone and record results; test scrolling and large text.
- [ ] Document observed limitations, setup and backup instructions.

## Fix Issues

- [ ] In Today page Today should turn into Tomorrow after a the last class ends and show tommorows schedule
