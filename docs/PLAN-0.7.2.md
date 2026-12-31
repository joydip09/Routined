# Routined v0.7.2 — Attendance by teacher and sliding navigation

**Design record.** See [verification and manual checks](TESTING.md) for tested coverage. [Roadmap](../TODO.md) · [Current attendance behavior](Starter_Guide.md#record-attendance)

This update has two independent parts: [teacher attendance](#attendance-by-teacher) and the [sliding navigation indicator](#sliding-navigation-indicator). Test them separately so navigation polish cannot change attendance calculations.

## Attendance by teacher

A student should be able to answer two different questions: “What happens if I miss the next class?” and “Can I still meet the minimum with this teacher?” Show both answers without making the student keep two sets of marks. This is an attendance estimate, not an official exam decision.

### Semester details → Minimum attendance (%)

- Add an editable whole-number field in **Settings → Semester & weekly days off → Semester details** and the initial semester form. Default to **60%** without requiring input. Accept 1–100 inclusive; show inline feedback for blank, fractional or out-of-range values. Keep the last saved value on cancel.
- One minimum per semester applies separately to each teacher in every course. Save once to recalculate current risk, next-miss warnings and final targets immediately, even for former teachers. Never change attendance marks, totals or scheduled alerts. Equality meets the minimum. No semester end is required to configure it.
- Persist the value in the private semester study settings, not the shared timetable. Include it in private backups; default to 60% for existing installs, older backups and newly imported Markdown routines. Neither Classic v1 nor Markdown v2 should export the value.
- All percentages in example warnings below use the default. Substitute the saved minimum in every label, warning, projection and help example that describes the user's own semester.

## What the student sees

Keep **Courses → course → Attendance** as the main entry point. Leave the existing whole-course total and semester progress at the top. Add **By teacher** below it. Sort warnings first, then by next class and name. Avoid repeating identical numbers in a single-teacher course: show the teacher name and one shared summary when the records are identical. Keep notes accessible below, collapsing long lists behind **Show all teachers** without hiding warnings.

Example: two teachers take separate sessions of the same course. All past marks are complete.

| Register | Attended / held | Current | Remaining | Needed to finish at 60% or above |
|---|---:|---:|---:|---:|
| Algebra overall | 15 / 18 | 83.3% | 6 | 0 of 6 for the overall figure only |
| Dr. Rahman | 5 / 8 | 62.5% | 2 | 1 of 2 |
| Dr. Sen | 10 / 10 | 100% | 4 | 0 of 4 |

**Red warning with an alert icon:** “Dr. Rahman: Missing the next class would drop your attendance to 55.6%, below 60%.”

**Supporting line:** “Attend at least 1 of the 2 remaining classes to finish at 60% or above.” If the student misses the next class but attends the last, they finish at exactly 60%. Missing Dr. Sen’s next class does not have the same effect.

- **Courses list:** Keep the overall number. Add a compact named risk line even when the course average is high. If several teachers are at risk, show the highest-priority one and how many others. Never show a course-wide “safe to miss” claim based on the average.
- **Course details:** Show each teacher’s attended, held, absent, unmarked and remaining counts. Tap a teacher to filter the existing history by course and teacher. Show the next affected date and recovery target. Show a final estimate only if the schedule has a known end. No new tab.
- **Today and Routine:** Put a short warning on the affected upcoming session, not on unrelated classes. For an ongoing class use “If you miss this class…” and never count it as already held. Tap for details. Do not block marking Absent, add a modal, vibrate or send notifications. Use accessible error colors, icon and text, not red alone. Keep the regular attendance actions visible.
- **Former teacher:** Keep the row and warning for anyone with held classes, even if archived or no longer on the timetable. With none left show “Below 60% · No more classes scheduled with this teacher” rather than advising attendance at a nonexistent class. Give a direct history review action.

## Which register gets the mark?

1. A completed, non-canceled occurrence counts **once for the course** and once for each distinct teacher assigned to that occurrence. Never sum teacher totals to produce the course figure. Never average percentages. Calculate independently for each semester, course and stable teacher ID. A teacher’s other courses cannot compensate for this one.
2. With two or more listed teachers, default to all, regardless of how names are displayed. The usual one-tap Attended/Absent action still works. Offer **Who taught this class?** under More/Change and in history. Preselect the saved teachers; allow a subset or a substitute from the directory, including someone not on this course’s usual schedule. One attendance mark applies to all selected teachers. Explain “Counts once for the course and once for each selected teacher.”
3. A **one-date change** uses the teachers saved on that occurrence only. A replacement masks the original; a makeup counts under its own teachers. Canceled, vacation-suppressed and out-of-term occurrences count in neither held nor future projections. Restoring a canceled session restores its teacher mapping and prior mark.
4. A **weekly transfer** changes only not-yet-started occurrences of that series. Before saving, show the old and new names, first affected date, and affected future count if known. Keep earlier and in-progress assignments intact, even if still unmarked. Recheck the start boundary at commit in the semester timezone. Explicit dated teacher assignments take precedence; list exceptions in the preview. Do not silently change another weekly slot just because it has the same course.
5. A **past correction** changes only the selected occurrence. Show “Move this session from A to B? Your attendance mark stays the same.” Save atomically and offer Undo. Remove the contribution from A and add it to B, including an absence or unmarked record. The course total, class time and other dates stay unchanged. Repeated saves cannot duplicate a contribution.
6. An unassigned session counts for the course, not a fictional teacher. Show **Teacher not set** and allow assignment later. An explicit correction replaces the default, not adds to it. If historical attribution is uncertain, flag it for review rather than guessing or implying clearance.

## Warning and projection rules

Use the actual resolved schedule, not a count of weekly slots or the reminder horizon. Apply the same calculations to the course summary and each teacher, but a single teacher below the threshold always surfaces independently. The overall figure is informational, not an additional exam rule. Let `T` be the semester minimum in percentage points. Compare integer counts, not rounded percentages. Use “<T%” if rounding would hide a shortfall.

For a register with all marks known, let `A` be attended, `H` held, `R` remaining through the inclusive semester end. Future sessions are never treated as absences or added to current attendance. The calculation assumes the remaining schedule runs as saved.

| Question | Calculation |
|---|---|
| Currently below? | `H > 0` and `100 × A < T × H` |
| Would the next miss cross the line? | A real next session exists, `H > 0`, and `T × H ≤ 100 × A < T × (H + 1)` |
| Minimum future attendances needed | `max(0, ceil(T × (H + R) / 100) − A)`; use integer ceiling and wide integers |
| Best possible finish | `(A + R) / (H + R)` when the denominator is positive |
| Could missing the next one make recovery impossible? | `R > 0` and required future attendances equal `R` |

**Priority and wording:**

1. If required exceeds remaining: **red** “Even attending all remaining classes would reach only 50%. Review your records.” Never claim official disqualification. With zero left, show the actual final standing and no next-miss alert.
2. Already below: **red** “Currently below 60%.” Add the recovery target. If all remaining classes are required, say so explicitly. Do not say “would drop below” when already below.
3. At or above but one miss away: **red** show the teacher, next-miss percentage and minimum remaining target. If missing that class makes 60% unreachable, say so. Never describe a temporary dip as permanent.
4. Otherwise use neutral counts. With no held sessions show a dash, not 0% or an imminent-drop warning. If there are future classes, a final target may still be shown. No sessions at all means no target.

**Unmarked:** Preserve the current provisional attended/held display. With `U` unmarked, evaluate both `A` and `A + U` against the same `H`. For future targets show the range from best to worst case. Give a definite warning only for a conclusion true at both bounds. If the range straddles a boundary, show an amber “Review unmarked classes” action with possible outcomes instead of assuming absences. If the next miss is below 60% in both cases but current status differs, say “After a miss you’d be below 60%” rather than claiming a new crossing. Unresolved historical teacher mappings also require a review state for affected registers; never use uncertain data to assert an irreversible result.

**Open semester:** Compute current risk and the next-miss warning if a real next session can be resolved for that teacher. Use a bounded, teacher-specific occurrence lookup that handles dated extras and long breaks. No invented remaining count or final prediction. Offer **Set semester end**. Do not confuse an unknown future with zero classes left.

**Multiple teachers and remaining classes:** A joint class can satisfy multiple individual requirements. Never add those targets together. A session-specific warning considers every teacher on that occurrence; show the most serious risk and make the others expandable. Recompute after attendance changes, assignment changes, cancellations, restores, makeups, date/term edits, vacation changes, session boundaries and resume. Don't cache stale warning text or display future classes as held.

## Storage and compatibility

- Today `Slot.teachers` contains stable IDs, while `Past.staff` is a display string and `Progress.future` is keyed only by course. Extend `Study.kt` with a single pass over resolved occurrences, keyed by course and teacher. Keep existing course totals as the independent reference. Run projection work off the UI thread.
- Add a non-destructive Room migration from schema 2. Store the effective teacher IDs and attribution state for historical occurrences keyed by semester, slot and date. Keep display snapshots as fallback. Capture the old assignment for an in-progress session when a series transfer occurs, without marking it held early. Reuse the existing revision check and transaction. Keep teacher IDs resolvable after rename or archival; block hard deletion of referenced teachers and offer Archive.
- For legacy frozen history, use a source slot only when its course and teacher attribution can be verified against the stored snapshot. Never split display strings blindly, infer from initials alone or relabel the past from the latest timetable. Ambiguous names, deleted series and mismatches go to **Review teacher**. Keep every old mark and overall total, even before review. Derive non-frozen occurrences from their resolved slots as before.
- Version private backups to carry assignments, corrections and unresolved states. Continue accepting v1/v2 and validate references before replacement. No attendance history, teacher corrections or warnings in either shared Markdown format. Normal teacher assignments in the shared timetable stay intact. No new permissions or alert scheduling changes.

## Sliding navigation indicator

**Current behavior:** In `ScheduleViews.kt`, each `NavigationBarItem` owns its indicator and selection depends on `pager.settledPage`. The page starts moving first; the highlight switches only once scrolling finishes. Keep settled-page logic for screen behavior, but separate it from the moving highlight.

**Design:** Keep the existing four tabs, icon sizes, labels, spacing and rounded pill. Draw a single opaque pill behind the icons, not the labels. Keep the current theme color (white where the existing theme uses white) and contrasting icon tint. No fading out, shrinking, bouncing, duplicate pills or moving the icons themselves.

| Interaction | Expected behavior |
|---|---|
| Tap Routine from Today | The pill starts moving with the first frame of page motion. It glides directly to Routine and stops as the page settles. No second animation afterward. |
| Swipe slowly, pause or reverse | The pill follows the page continuously. Halfway through the swipe it sits halfway between the icons. A canceled swipe returns it along the same path. |
| Jump from Today to Settings | Make one uninterrupted glide. Do not stop at, select or announce intermediate tabs. If the pager skips intermediate frames on long jumps, animate the pill from its actual visible position to the final icon over the same transition. |
| Tap rapidly or interrupt a glide | Retarget from the current position without snapping back, queuing old taps or letting a canceled animation overwrite the latest destination. Tapping the active tab at rest does nothing. |
| Back, notification or widget | Follow existing navigation. Animated moves glide; instant jumps, initial layout and restored state position the pill immediately without sweeping across unrelated tabs. |

**Implementation notes:**

- Use one shared drawing layer inside the bottom bar. Suppress each item's built-in indicator, retaining tap feedback, full touch targets, labels and accessibility actions. Measure actual icon centers after insets and layout; do not assume fixed screen widths. Re-anchor on resize, font or layout-direction changes.
- For drags and normal page animations, interpolate between neighboring icon centers using `currentPage + currentPageOffsetFraction`, clamped to the tab range. Read motion in the bar's drawing layer, not the entire dashboard. Do not start a second easing animation on every swipe frame. Keep long-jump handling interruptible and hand control back to the pager when dragged.
- Keep glyphs readable as the pill passes under them. Use a contrasting foreground clipped to the moving pill over the normal icon tint; avoid delayed item color fades. Keep label baselines and widths stable. Preserve one logical selected tab and announce only the final destination. The pill is decorative, not an additional accessibility node.
- Honor Android animation settings. With animations disabled, taps switch directly; finger-driven drags still track position without extra settling effects. No continuous work when idle, changes to page state, or new dependencies.

**Navigation acceptance checks**

- [ ] Inspect a slow recording of adjacent taps, long jumps and partial swipes. Verify one visible pill throughout, no delayed start or trailing fade, and alignment with the final icon.
- [ ] Test rapid retargeting, canceled drags, repeated taps, Back, deep links, rotation and restart. Confirm the page and selected tab agree, and Routine retains its date and scroll position.
- [ ] Check light, dark and dynamic palettes, large text, narrow screens, reversed layout direction, TalkBack and disabled animations. Confirm no extra touch target or intermediate selection announcements.

## Attendance acceptance checks before release

- [ ] Change 60% to 75%: 6/8 meets the new minimum but the next miss crosses it; both remaining sessions are needed if two remain. Check 1%, 100%, invalid input, cancel, restart, private backup round-trip, old defaults and both shared exports.

- [ ] Separate teachers: 5/8 and 10/10 give 15/18 overall, with a red warning only for the first teacher’s next class. Same teacher in a different course remains independent.
- [ ] Boundaries: 6/10 passes but a miss drops below; 6/9 becomes exactly 6/10 after a miss, so no warning. 59/99 is below even if rounded to 60%. No division by zero.
- [ ] Recovery: 4/8 with two left needs both; 3/8 with two left can reach only 50%. Test zero left, no end, future-only, unmarked and ambiguous assignments, long vacations and canceled future sessions.
- [ ] Joint session: both teachers default, correction to one or to a substitute, Undo, cancel and restore. Verify the course still counts once. Exercise both Attended and Absent.
- [ ] Transfer a series before, during and after a class. Check unmarked history, past corrections, dated overrides, makeups, another slot on the same course and a departed teacher below 60%. Verify after restart.
- [ ] Upgrade a populated isolated v0.7.1 install, including renamed/archived teachers and detached history. Test old/new archive restore, invalid references, rollback, Markdown privacy and no repeated hints.
- [ ] Verify readable warnings in both themes, large text and TalkBack, no blocking alerts, and no regressions in notes, alarms, widgets, backups or navigation. Update the starter guide only once the UI exists.
