# Routined v0.5.1 — Alarm screen fix

Scheduled first-class alarms could ring without waking the display or show only a notification while the phone was unlocked. With both permissions below enabled, the alarm screen now opens automatically without a tap, even over other apps.

- Wakes the display without unlocking the phone.
- Keeps the screen on while the alarm controls are visible.
- Keeps Dismiss and Snooze available from the notification if Android blocks the full-screen view.

## After updating

Install `Routined-0.5.1-release.apk` over the official v0.5.0 release. No Markdown changes are needed.

Open **Settings → First class alarm**. Check that **Full-screen alarms** is allowed, then tap **Allow display over other apps** and select Routined. This new permission is optional. Without it, Android may show only a notification while you’re using the phone.

## Verification

Silent scheduled alarms were tested on Android 17 with the screen off, locked and lit, and unlocked. The notification fallback was also tested with both permissions denied. The APK uses the same signing certificate as v0.5.0.

**APK SHA-256**

```text
6d3dc2a7d3240dd159acdcc14a60aa8ddc6a9d200e3e22fe58e0bd4183dceb81
```
