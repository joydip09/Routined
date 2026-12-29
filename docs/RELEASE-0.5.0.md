# Routined v0.5.0 — First class alarms and vacation mode

## Wake up for your first class

Turn on **Settings → First class alarm** to wake up 30, 40 or 50 minutes before your first class of the day. The alarm is off by default and works independently of class reminders. For an 08:50 class, the default wake-up is 08:10 and the usual reminder is 08:40.

Routined adjusts for cancellations and makeup classes. Choose a sound, toggle vibration, snooze for five minutes or skip the next alarm. **Test alarm** previews your settings without changing your next wake-up.

Allow notifications and precise alarms, then check the next wake-up in Today or Settings. If full-screen alarms are unavailable, use the notification to dismiss or snooze.

## Take a vacation

Add two rows to the **Settings** table in your Markdown file and tap **Refresh**:

```markdown
| vacation_start | 2027-01-10 |
| vacation_end   | 2027-01-20 |
```

From January 10 through January 20, Routined skips all classes, including makeups, and pauses automatic alarms and reminders. Scheduling resumes January 21 without removing the rows. Remove both rows and refresh to end the break early.

## Less background work

The Today clock pauses when hidden. Routined keeps unchanged alarms in place instead of rescheduling them every time you open the app.

## Install or update

Download **`Routined-0.5.0-release.apk`** from Assets on Android 8.0 or newer. Install it over the official v0.4.1 release. Existing Markdown files work without changes.

Debug-signed test or RC builds use a different signing key. Back up your Markdown file and note your settings before uninstalling one.

## Verification

59 unit tests and 6 isolated Android 17 tests passed. The APK is signed with the same release certificate as v0.4.1. The wake-up test used silent audio; check sound and lock-screen behavior on your phone before relying on it overnight.

**APK SHA-256**

```text
a0bd66658a4a1a33be20e8583b8ca880482562ca2829ad194ab5bb1436aebcfc
```
