# Getting started with Routined

**For v0.7.2.** You only need a semester, a course and a class. Teachers, rooms, attendance and alerts can wait. Everything works offline without an account. Open **Settings → Help → Getting started** for short answers in the app.

[First class](#add-your-first-class) · [Schedule changes](#change-the-right-class) · [Attendance](#record-attendance) · [Alerts](#choose-your-alerts) · [Backups](#keep-a-private-backup)

## Choose where to start

- **Starting from scratch?** Tap **Create a routine** and follow the example below.
- **Someone shared a timetable?** Choose **Import from Markdown**, select a [compatible file](../FORMAT.md) and check the preview before confirming. Editing the file later won't update the app.
- **Moving phones?** Choose **Restore backup** and select your private Routined JSON file. Check alert permissions and choose your alarm sound again.
- **Already see Today?** You're set up. Go to **Routine → + Class** to add a class. You don't need to import again after updating from v0.6.0.

> Import and restore **replace** an existing routine, including attendance and notes. [Save a backup](#keep-a-private-backup) first if you have anything to keep.

## Add your first class

Suppose Algebra meets every Monday and Wednesday from 9:00 to 10:00. Use your own details as you go.

1. **Semester:** Give it a name and check the start date. It defaults to today. If the semester has already started, choose its actual first day to include earlier sessions in attendance. Add an end date **or** a duration in weeks if you want remaining class counts. Otherwise leave both blank. Check the timezone and weekly days off, then tap **Continue**.
2. **Add courses:** Tap **+ Add course**, enter *Algebra*, then **Save course → Continue**. The course is the subject; it doesn't have a time yet.
3. **Add teachers:** Tap **Continue without a teacher** to go straight to scheduling. **Finish setup later** takes you to alerts instead. On v0.7.0 the same choices are **Continue** and **Skip for now**.
4. **Schedule classes:** Tap **+ Add class → Weekly**. Select **Mon** and **Wed** only, check the start and end times, select Algebra and tap **Save class**. One save covers both weekdays. Tap **Finish setup**.
5. **Stay on schedule:** Check the class count and next class if shown. Use **Back to classes** to make corrections. Choose your alerts and tap **Enable selected**, or choose **Not now** to use the timetable without alerts.

**Check your work:** Open **Routine**. Choose a Monday inside the semester, outside a vacation. You should see Algebra at 9:00. Check Wednesday too. If you stopped setup early, tap **Add first class** on Today or **Routine → + Class**. You can use **+ New course** right in the editor.

In v0.7.1, a chevron opens details, a down arrow expands a section and an underlined word is an action. First-use tips are optional. Tap the × to dismiss one; it stays dismissed after restart.

## Find your way around

Tap the bottom tabs or swipe sideways. You don't need to learn any gestures.

| Tab | What to do there |
|---|---|
| **Today** | Check your next class, time and room. Tap a class for details. After the last class, check the date in the heading: it may show tomorrow. |
| **Routine** | Browse a week, pick a date, add or change classes, and mark attendance. The **Today** button inside Routine returns to the current date. |
| **Courses** | Tap a course for progress, attendance history and notes. Switch to **Teachers** for teacher details. |
| **Settings** | Change semester dates, days off, vacations, appearance, alerts or backup options. For AM/PM, choose **Appearance → Time format → 12-hour**. |

## Change the right class

**Adding an extra class and moving an existing one are different.** If Monday's lecture moves to Thursday, edit Monday's class. Adding Thursday separately would leave Monday on the timetable.

| I want to… | What to tap |
|---|---|
| Add a repeating class | **Routine → weekday → + Class → Weekly**. Check the selected days. |
| Add an extra class just once | **Routine → Date → choose the date → + Class → One date**. |
| Change one week's room or move a lecture | Tap the upcoming weekly class on its original date → **Edit or reschedule this date**. |
| Change the repeating timetable | Tap the weekly class → **Edit weekly series**. Check the scope before confirming. |
| Cancel an upcoming or ongoing session | Tap the session → **Mark canceled**. Use **Undo** before it ends if needed. |
| Find a hidden class | **Routine → Manage classes & makeups**. Check semester dates, weekly days off and vacations. |

The weekday and date-picker paths set different defaults. You can switch **Weekly / One date** before saving. Opening the form doesn't change anything.

**Days off vs. vacations:** Weekly days off hide regular classes but allow one-off extras. **Settings → Vacations** pauses all classes, including makeups, and their alerts through the last vacation date. Personal note reminders still work.

## Record attendance

**Check a teacher’s register:** Tap **Courses → a course → By teacher**. The main total counts a joint class once. Each listed teacher gets the same mark, including for a makeup. Tap a teacher for their dates. A weekly transfer leaves past and ongoing classes with their original teachers. If a substitute taught one date, open **More** or **Change → Who taught this class?**, select everyone who taught it, then **Save teachers**. Use **Undo** immediately if needed. Older dates that cannot be matched safely appear under **Review teacher**.

**Set your minimum:** Open **Settings → Semester & weekly days off → Minimum attendance (%)**. Enter a whole percentage from 1 to 100, then **Save semester**. The default is 60%. Exactly meeting the minimum is enough. The minimum applies separately to every teacher in each course.

**Read a warning:** A red warning can mean the next absence would put you below your minimum, or that you’re already below it. For example, 5 of 8 is 62.5%. One more miss would put you at 55.6%. With two sessions left you can still reach 60% by attending one. Set the semester end for recovery targets. A teacher’s record stays visible after their final class. Review missing marks and teacher assignments before relying on projections. These estimates use your saved schedule; they are not an official exam decision.

After a class ends, open **Routine** and select its date.

- **Attended:** You went to class.
- **Absent:** Class happened, but you missed it.
- **More → Class was canceled:** Class did not happen. Confirm **Exclude class**. This won't count against attendance.
- **Not sure?** Leave it unmarked. **Review unmarked** (formerly **Review**) shows outstanding marks. Use **Change** to correct a mark, **Clear** to remove it or **Restore** to reverse an exclusion.

Open **Courses → select a course → Attendance history** to review older sessions. Attendance is attended divided by classes held. Unmarked sessions count as held, not absent, so the percentage is **provisional** until you mark them. A dash means no classes have been held yet.

**Missing semester progress?** Set an end date under **Settings → Semester & weekly days off**. Completed classes include those you missed; progress is not your attendance score.

## Choose your alerts

| Need | Where to go |
|---|---|
| A notification before each class | **Settings → Class reminders**. Choose a lead time and check the next planned alert. |
| A ringing alarm before the first class of the day | **Settings → First class alarm**. Enable it, check access and use **Test alarm** to try the sound. **Skip next alarm** skips just one wake-up. |
| A reminder about an assignment | **Courses → select a course → + Add note**. Enter your note, turn on **Remind me**, choose a future date and time, then **Save note**. Tap the note to edit, complete or delete it. |

Alerts use the semester timezone. Allow notifications for alerts. Without precise alarm access, ordinary reminders may be delayed; the first-class alarm needs precise access. For an automatic alarm screen, check full-screen and display-over-other-apps access in **First class alarm**. If Android blocks the screen, use the notification controls.

**Want the next class on your home screen?** Long-press an empty area of your phone's home screen, choose **Widgets → Routined** and pick a layout.

## Keep a private backup

Go to **Settings → Data management → Save private backup**. Save the JSON file somewhere safe before uninstalling, changing phones or replacing your routine. It includes personal records and is **not encrypted**.

To share just the timetable, choose **Export Markdown v2** instead. It leaves out attendance, notes, teacher contact fields and personal cancellations. Check the names, times and rooms before sending. A shared timetable is not a backup.
