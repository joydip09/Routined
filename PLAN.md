# Routined — development plan from RC1 to personal 1.0

**Starting point:** 0.3.0-rc1 is installed for personal testing. The question for 1.0 is whether the right class, room and reminder remain available through edits, Android lifecycle changes and upgrades. A successful APK build alone does not answer it.

**Historical reference only.** The phase IDs and release criteria below belong to the old production plan. For personal use, follow the short [everyday improvements list](TODO.md) instead. See [UI audit](docs/UI_AUDIT.md), [testing](docs/TESTING.md) and [development](DEVELOPMENT.md) for details.

## Scope and constraints

- Personal, local-first Android app. No publication, account, backend, emulator or Android Studio required. Use the physical phone for integration and launcher checks.
- Reuse the system JDK, Android SDK, Gradle caches and ADB. Use the Gradle wrapper. Keep source, design resources and build outputs in the project; keep local configuration, secrets, personal documents and private screenshots out of Git.
- [Markdown v1](FORMAT.md) remains authoritative. Every row is a complete session, not a time slot to merge. The atomic last-valid snapshot is the current cache, not a second source of truth. Room/DataStore is a decision in 2E, not an existing dependency or a prerequisite for release.
- Keep the default ten-minute lead, shared theme, all four widget sizes, and the distinction between a scheduled alarm and an observed notification. File changes take effect after successful sync. Do not promise continuous provider monitoring or precise inexact alarms.

## Sequence and handoffs

| Phase | Work and dependencies | Evidence required to move on |
|---|---|---|
| 0 · Baseline | Retain the working RC1 and its historical tests. | Installed version and known gaps recorded. Do not count old results as final acceptance. |
| 1 · Safe test setup | Start with 1A–1B. Capture startup before optimization. Decide the signing path before planning any upgrade. | Reproducible build, isolated fixtures, triaged warnings, benchmark baseline and documented update strategy. |
| 2 · Schedule and source | Fix parsing, recurrence, file switching and recovery before relying on any downstream display. Decide whether storage changes are justified. | A bad or obsolete read cannot replace valid data. All consumers agree on the same fixture after restart, including edge dates and labs. |
| 3 · Reminders | Use the verified occurrences from Phase 2. Begin long-running phone tests early. | Delivery, cancellation, permission recovery and rescheduling are observed. Document delayed or unavailable modes and user actions. |
| 4 · Interface and widgets | Navigation, text and contrast work can run alongside Phase 3. Validate live widgets only after the source and scheduling paths are stable. | Each layout is checked in the launcher, timing and date are unambiguous, and core actions remain usable with large text and assistive navigation. |
| 5 · Qualification | Combine Phases 2–4 on a release-like build and compare with 1D. | Repeatable benchmark results, full-cycle observations and an end-to-end pass covering recovery, permissions, reminders, widgets and persisted settings. |
| 6 · Personal 1.0 | Freeze only after qualification. Sign and test the actual artifact, then make the release decision. | Verified APK, safe upgrade or agreed migration, recovery instructions, privacy review, release notes and explicit go/no-go. Nothing is published. |
| 7 · Optional enhancements | Prioritize exceptions, break information and exact-class links before personalization and optional integrations. | Each addition has its own fixtures, compatibility checks and rerun of affected release gates. No change silently rewrites a v1 source. |

## Release criteria

1. **Correctness and recovery:** no known data loss, incorrect active class, stale reminder after a confirmed change, or duplicate alert. Invalid input leaves a clearly identified usable snapshot. A user can recover without clearing app data.
2. **Device behavior:** verify exact and fallback behavior, reboot and permission transitions on the target phone. Record OS restrictions rather than treating them as app guarantees. Compare all four live widgets with their layouts and test class boundaries, themes and accessibility.
3. **Responsiveness:** proposed gate is p95 below 500 ms to usable cached content for both cold and warm groups under the conditions in 5A. A slow external refresh must not block cached content. An unmeasured target is not a pass.
4. **Build and privacy:** no failing required tests or lint errors; explain remaining warnings. Verify the final signed artifact, upgrade path and key recovery. No private data, machine paths or signing material in the repository.
5. **Sign-off:** log each gate as pass, fail or blocked with the build and evidence. If core checks fail or are blocked, remain on an RC. A missing optional provider or secondary device limits the compatibility claim; document it explicitly. Keep optional features out of the release gate.

## Working agreement

For each task, reproduce the issue with fictional data, add the smallest relevant test, implement, then verify on the appropriate surface. Record the task ID, build, environment, expected and observed behavior, and residual risk in [the test log](docs/TESTING.md). Reopen a task when its acceptance check regresses. Do not clear personal data, reboot the phone, change its clock, move widgets or change signing identity without approval.
