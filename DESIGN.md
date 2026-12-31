# Design decisions

**v0.7.2:** Keep a single highlight behind stationary navigation icons. Follow the pager during taps and drags. Show a named attendance warning on the next affected session without prompting or blocking a mark. Distinguish incomplete records from confirmed shortfalls.

**v0.7.1:** [First-use guidance and clearer controls](docs/PLAN-0.7.1.md). Use `NavRow` for destinations and disclosures, `LinkAction` for immediate secondary actions, and filled buttons for the main task. Only a newly created semester opts into inline guidance. Dismissal and task completion retire tips in local preferences outside backups. Existing installs and imports stay quiet. See the [Starter Guide](docs/Starter_Guide.md).

## Attendance and navigation

Routine offers inline feedback only after class ends. Leave unmarked sessions visible without blocking Today. Distinguish missing a held class from a cancellation, and make both reversible. Courses explains provisional percentages and separates attendance from semester completion. Show no percentage before the first session. Notification previews never contain note text. Horizontal paging supplements the navigation buttons; use native Compose motion for paging, feedback and progress.

## Product and visual direction

Routined is Android-only and local-first. Start with an empty semester, import Markdown or restore a backup. Existing users can review and adopt their saved schedule. Each completed setup step is saved; class details and permissions can wait. Today, Routine, Courses and Settings remain the four destinations. Today prioritizes the current or next class, then the day's timeline. Material 3 surfaces and widgets share the selected theme and accent.

## Data contract

Markdown format v1 is documented in FORMAT.md. Each class row represents one full session. The original grid is not automatically imported. `+` and `/` remain literal lecturer separators; unknown lecturers require an explicit faculty entry. Term end is optional and inclusive. Overnight and overlapping sessions are rejected. Optional weekly days off and a dated Changes table are explicit; no public holiday calendar is assumed.

## Platform and architecture

Minimum API 26, compile/target API 36, Kotlin 2.2.0, Gradle 8.13, Android Gradle Plugin 8.11.1 and JDK 21 with Java/Kotlin bytecode target 17 are the development baseline. Use Android's document picker only for explicit import, export and backup operations.

Room is primary storage. Keep preference keys compatible with existing installs. Full-screen forms use native date and time pickers. A duration in whole weeks calculates an inclusive end date, not a second schedule limit. Explicit dated changes keep their original links. Reject conflicting saves rather than dropping sessions. Reconcile AlarmManager and refresh Glance after a successful save.

## Recurrence and daylight saving

Class occurrences are calculated in the schedule's IANA time zone within inclusive term dates. A class is current from its start up to, but not including, its end. Java's zone rules shift nonexistent local times forward through daylight-saving gaps and choose the earlier offset for repeated local times. Nonpositive occurrences are skipped. Dashboard, widgets, taps and reminders resolve the same dated schedule. The next-class search extends past consecutive weeks of cancellations. The directory still describes the normal weekly pattern.

## Performance and verification

Target under 0.5 seconds to a usable cached dashboard, not completion of a network-backed document refresh. Measure on the physical phone with a release-like build; report cold and warm measurements separately with device, sample count and percentiles. This is a target, not a guaranteed value. Test reminders, widget and file providers on the physical device and document actual OS limitations.

## Current development and remaining work

Today uses the resolved schedule, switches to tomorrow after the last class, and shows the next registered wake-up. While visible it updates at minute boundaries, with a ten-second progress update during class. Pausing the activity or leaving Today stops the dashboard timer. Glance widgets use independent class boundaries and the app theme. Picker previews use fixed fictional data.

The [first-class alarm](docs/PLAN-0.5.0.md) is opt-in and independent of ordinary reminders. Vacation dates override even makeup classes. The weekly directory still describes the repeating pattern, not a promise that a class runs on a particular date.

Reminder and widget boundary scheduling is implemented using AlarmManager, with a default 10-minute reminder and configurable alternatives. A one-time in-app prompt explains missing notification and exact-alarm access; users can also manage access in Settings. Inexact alarms can be late, and a reminder arriving after its class starts is discarded. An isolated phone test verified a synthetic exact reminder and rendering of four widget layouts. **Reboot recovery, widget boundary updates in a launcher, permission flows and OEM background restrictions still require physical-device testing.** Room/DataStore migration, legacy-grid import, broader accessibility checks and performance benchmarking remain future work. File checks happen on resume or manual refresh, not continuously.
