# Development plan

## Constraints

- Personal Android application; no distribution, backend, Android Studio or emulator required.
- Physical phone is the primary integration-test device.
- The earlier project-local tool isolation requirement has been revoked. Reuse the system JDK and ADB and the SDK/Gradle installed under the user's home directory on the root filesystem; keep project files and build outputs in the project directory.
- Use Markdown as source of truth. Room is only a regenerable last-valid cache.

## 1. Specify data and behavior

- Document a versioned Markdown schema with explicit 24-hour start/end times, timezone, start/end dates, courses, faculty, location and weekly classes. Define identifiers, required fields and error reporting.
- Decide semantics for multiple lecturer separators (`+` versus `/`), unknown faculty, repeated periods, overlaps and term dates. Do not guess ambiguous data in the provided routine.
- Decide exception support: holidays, cancellations and one-off changes; until implemented, communicate that recurring classes do not know about holidays.
- Produce sample/fixture data without publishing personal phone numbers by default.

**Acceptance:** representative sample parses, ambiguous input reports actionable errors, and consecutive lab periods become one event only when the merge is unambiguous.

## 2. Prepare command-line tooling

- Android command-line tools, SDK platform 36, build-tools 36.0.0 and Gradle 8.13 are installed under the user's home directory. Reuse system JDK 21 and ADB; choose compatible plugin versions when creating the project.
- Use a Gradle wrapper for the project and configure the SDK location. Tool and dependency caches may reside on the root partition. Keep the project and its build outputs in the project directory.
- No emulator images or Android Studio. Verify the phone remains authorized and test NTFS compatibility.

**Acceptance:** a minimal debug APK builds from the command line, installs on the phone and launches.

## 3. Implement source and domain

- Select a document via Android's document picker and retain read permission where offered. Parse and validate away from the UI thread.
- Normalize classes, courses, faculty and settings; atomically replace cached data only after successful validation. Preserve the last valid schedule on parse/permission failure.
- Refresh on selection, app launch/resume and manual request. Investigate provider-dependent background detection without guaranteeing immediate updates; show source, last successful sync and errors.
- Compute current/next and today/week views with explicit time-zone and term boundaries.

**Acceptance:** parser/domain tests cover sample data, invalid references, empty days, lab merging, day/term transitions and time zones; source edits propagate after a successful refresh and errors do not destroy cached data.

## 4. Build the app UI

- Implement Today, Routine, Courses/Faculty and Settings, with class details, accessible text and empty/error states.
- Apply system/light/dark modes and selected accent consistently. Provide file, sync, time and reminder controls.

**Acceptance:** on the physical phone, views agree with the source and cache, respond to file edits, and remain usable with large text and dark mode.

## 5. Notifications and widgets

- Default to a single notification 10 minutes before each merged class; allow lead time and notifications to be disabled. Handle notification and exact-alarm access, app restart, reboot, timezone/time changes, file refresh and stale alarms.
- Show accurate permission state and explain any inexact fallback. Provide small/expanded widgets, shared theme and class-boundary refreshes; handle launcher and OS scheduling delays.

**Acceptance:** on the physical phone, verify timing, content, tap actions, changing source and reminders, reboot recovery, denied permissions and widget transitions. Record measured timing and limitations rather than promising strict real-time behavior.

## 6. Performance and polish

- Define startup metric as time to usable cached dashboard, hardware/build state, cold versus warm launch and sample count. Benchmark release-like builds on the phone; optimize and consider baseline profiles.
- Test scrolling, accessibility, recovery from inaccessible source and offline operation. Document limits, setup and backup.

**Acceptance:** target <0.5 s to usable cached dashboard on the chosen device and measured conditions; record results and failures honestly. No universal speed guarantee.
