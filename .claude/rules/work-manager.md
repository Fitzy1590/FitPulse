---
paths:
  - "**/core/notifications/**"
  - "**/*Worker.kt"
---
# WorkManager
- Periodic work is deferrable, not exact. Use unique work.
- Vibrate through the notification channel, not `Vibrator` from the background.
- Suppress sedentary alerts when step data is stale or absent.
- Handle `POST_NOTIFICATIONS` denial; respect quiet hours.
