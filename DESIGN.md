# Design decisions

## Product and visual direction

Routined is Android-only and local-first. The first-run state asks for a routine file rather than showing invented classes. The final navigation is Today, Routine, Courses and Settings; faculty is reachable from courses and class details. Today prioritizes current or next class, then the day's timeline. Cards use Material 3, clear typography and accessible contrast. Light/dark/system mode and one shared accent should apply to both app and widget; widget transparency may be configured separately.

## Data contract

Markdown format v1 is documented in FORMAT.md. Each class row represents one full session. The original grid is not automatically imported. `+` and `/` remain literal lecturer separators; unknown lecturers require an explicit faculty entry. Term end is optional and inclusive. Overnight and overlapping sessions are rejected. Optional weekly days off and a dated Changes table are explicit; no public holiday calendar is assumed.

## Platform and architecture

Minimum API 26, compile/target API 36, Kotlin 2.2.0, Gradle 8.13, Android Gradle Plugin 8.11.1 and JDK 21 with Java/Kotlin bytecode target 17 are the development baseline. Use Android Storage Access Framework with persisted read access, offline last-valid data and explicit sync state. Refresh on selection, resume and manual action; background file-change detection cannot be guaranteed across document providers.

Use Compose and Material 3 for UI, Room for the durable normalized cache and DataStore for settings in the completed app, CommonMark with GFM tables for parsing, and Glance for widgets. The first development slice uses an atomically stored raw last-valid snapshot instead of Room; this is temporary. Reminders should use AlarmManager, default 10 minutes before each complete class session, with notification/exact-alarm permission states and rescheduling on relevant changes. Widgets share the persisted theme and show current/next class, but their refresh timing is subject to Android scheduling.

## Recurrence and daylight saving

Class occurrences are calculated in the schedule's IANA time zone within inclusive term dates. A class is current from its start up to, but not including, its end. Java's zone rules shift nonexistent local times forward through daylight-saving gaps and choose the earlier offset for repeated local times. Nonpositive occurrences are skipped. Dashboard, widgets, taps and reminders resolve the same dated schedule. The next-class search extends past consecutive weeks of cancellations. The directory still describes the normal weekly pattern.

## Performance and verification

Target under 0.5 seconds to a usable cached dashboard, not completion of a network-backed document refresh. Measure on the physical phone with a release-like build; report cold and warm measurements separately with device, sample count and percentiles. This is a target, not a guaranteed value. Test reminders, widget and file providers on the physical device and document actual OS limitations.

## Current development and remaining work

Today uses a cached v1 document, switches to tomorrow after the last class, and shows the next registered wake-up. While visible it updates at minute boundaries, with a ten-second progress update during class. Pausing the activity or leaving Today stops the dashboard timer. Glance widgets use independent class boundaries and the app theme. Picker previews use fixed fictional data.

The [first-class alarm](docs/PLAN-0.5.0.md) is opt-in and independent of ordinary reminders. Vacation dates override even makeup classes. The weekly directory still describes the repeating pattern, not a promise that a class runs on a particular date.

Reminder and widget boundary scheduling is implemented using AlarmManager, with a default 10-minute reminder and configurable alternatives. A one-time in-app prompt explains missing notification and exact-alarm access; users can also manage access in Settings. Inexact alarms can be late, and a reminder arriving after its class starts is discarded. An isolated phone test verified a synthetic exact reminder and rendering of four widget layouts. **Reboot recovery, widget boundary updates in a launcher, permission flows and OEM background restrictions still require physical-device testing.** Room/DataStore migration, legacy-grid import, broader accessibility checks and performance benchmarking remain future work. File checks happen on resume or manual refresh, not continuously.
