# FitPulse specification (draft)

Draft built from the first part of the brief. The brief was cut off in Section 0, so later requirements are missing.

## Features and acceptance
| Feature | Done when |
|---|---|
| Food photo calories | A photo gives an editable estimate; unsupported devices can still log manually. |
| Band sync | Steps, sleep, heart rate and workouts read from Health Connect, with last-sync time shown. |
| Home exercises | Random equipment-free deck with a demo per exercise; banned ones never appear; favorites can be filtered. |
| Trajectory | Weight history charted; BMI and BMR calculated (Mifflin-St Jeor proposed). |
| Hydration | Reminders adjust to intake so far and respect quiet hours. |
| Sedentary alerts | WorkManager alert after inactivity, suppressed when data is stale. |

## Open decisions
1. Food scanning engine: on-device only, or with a cloud fallback (needs a key and sends photos off the phone).
2. Exercise demo media source.
3. Distribution: personal sideload or Google Play.
4. Visual direction (voting card).

## Unknown
Phone model, band model, and everything after the cut-off in the brief.
