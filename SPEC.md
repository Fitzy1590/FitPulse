# FitPulse specification

Package `com.fitzy.fitpulse`. Native Android, Kotlin, Jetpack Compose, Material 3. Built from the owner's full brief.

## Vote (2026-12-27)
Option A (full suite), Obsidian Bento theme, cloud food fallback.

## 1. Exercise engine (`feature/exercise`)
- Room seed of 15: Wall Sits, Jumping Jacks, Desk Stretches, Bodyweight Squats, High Knees, Chair Dips, Plank Holds, Glute Bridges, Mountain Climbers, Arm Circles, Standing Calf Raises, Lunges, Side Planks, Bicycle Crunches, Doorway Chest Stretch.
- Flags `is_favorite`, `is_banned`. Favorites form a priority deck; banned exercises are never rolled.
- Demo per exercise (Compose Canvas or Lottie), muscle overlay, form steps, timer with `TextToSpeech` counts.
- Accept: 1,000 seeded rolls contain no banned item.

## 2. Food scanner (`feature/nutrition`)
- CameraX capture, multi-item parse with Gemini Nano (ML Kit Prompt API) where `checkStatus()` allows.
- Contract: `meal_name`, `estimated_calories`, `carbs_g`, `protein_g`, `fat_g`, `volume_cm3`, `confidence_score`.
- Portion slider 0.5x to 2.0x, meal history, barcode fallback with Google Code Scanner.
- Fallback for unsupported phones: cloud analysis (decision 1). Manual entry always works.
- Accept: invalid JSON never saves; slider rescales calories and macros.

## 3. Health Connect (`core/healthconnect`)
- Read `ActiveCaloriesBurnedRecord`, `StepsRecord`, `HeartRateRecord`, `ExerciseSessionRecord`.
- Net calories = consumed (logged) - active burned - BMR.
- BMR is a full day, so before evening the figure is low. Label it "against full-day BMR".
- Accept: missing data shows "no data", not 0.

## 4. Weight, BMI, BMR (`feature/weight`)
- BMR = 10 x kg + 6.25 x cm - 5 x age + 5 (male) or - 161 (female).
- BMI = kg / m^2. Bands: <18.5, 18.5 to <25, 25 to <30, 30 and up.
- 30 and 90 day charts (Compose Canvas), target weight progress.
- Accept: unit tests for formulas and boundaries.

## 5. Hydration (`feature/water`)
- Goal mL = kg x 35 + active workout minutes x 10.
- Quick add 250, 500, 750, custom; wave fill; reminders stop at goal and in quiet hours.

## 6. Sedentary alerts (`core/notifications`)
- Hourly `PeriodicWorkRequest`; alert when the last 60 minutes hold fewer than 50 steps.
- No alert when step data is stale or absent. Vibration comes from the notification channel.
- Timing is approximate: Android may defer the job.

## 7. UI (`ui/theme`)
- Obsidian bento by default: background `#0B0E14`, emerald `#10B981`, water `#00F2FE`. The voting card may change it.
- Edge-to-edge, Glance widgets, touch targets 48dp (covers the brief's 44dp minimum).

## Open decisions
1. Decided: cloud fallback. Assumed design: the owner enters their own Gemini API key in the app, stored encrypted with Android Keystore. Calls use the Interactions API with `store: false`. No key in the repo or APK and no server. Meal photos are sent to Google only after in-app consent. Usage limits and price are not yet verified.
2. Barcode nutrition source: Google Code Scanner returns the code only. Proposed: Open Food Facts (sends the barcode off the phone).
3. Demo art. Recommended: original Compose Canvas figures.
4. Distribution: sideload or Google Play.

## Unknown
Phone model and band model.

## 0.2.0 (owner's vote, 2026-12-27)
Slate Glass default with Obsidian, Ember and Frost Light options (Haze blur). Fixes F1 to F4. Features: calorie and macro budget, gram portions with recent and favourite foods, meal editing and past days, Trends tab, routines and workout history, sleep and resting heart rate, widget actions, paced water reminders and first-run setup. Movement reminder with a user-set interval (15 to 480 minutes). The exercise list now holds 51 moves, which replaces the seed of 15 above. Database version 2 (additive migration).

## 0.3.0 design pass
- No monospaced or computer-style fonts. Each theme has its own colours, typefaces, corner radius and backdrop.
- Slate Glass (Bricolage Grotesque, Figtree), Neon Pulse (Urbanist), Ember (Fraunces, Figtree), Frost (Nunito). Replaces the Outfit and JetBrains Mono rule.
- A saved "OBSIDIAN" theme maps to Neon Pulse.

## 0.3.1 calories
- Each move shows estimated kcal per 30 s: MET (2024 Adult Compendium) x 3.5 x kg / 200 / 2. Latest weight, else 70 kg.
- Flame marks the highest-burning Light moves (requested by the user).

## 0.4.0 daily tracking
- Sunlight: minutes logged against a target from skin group, coverage and today's UV (2024 Australian sun exposure position statement). High skin cancer risk: shade or early daylight only.
- UV: manual (below 3 / 3 or more) or Open-Meteo forecast for a typed city. Only city name and coordinates leave the phone.
- Daily goals: fruit and vegetables 5 portions (WHO 400 g), active minutes 22 (WHO 150 a week), strength 2 days a week (WHO), sleep 7 h (CDC).
- Visuals: no pulse or shape backdrop; soft colour washes per theme.
- Database version 3 adds `habits`; included in backups.

## 0.5.0
- Sun timer: survives closing the app, one session logs at most 180 min, notifies at the day's target.
- Evening reminder (default 19:00, 17:00 to 21:00): lists unfinished goals; daylight only before 19:00; unknown data is left out.

## 0.6.0
- 59 Light moves (sitting and standing). Separate random pick for Light, Moderate and Hard; bans and the favorites filter apply.
- Move names are common ones, checked against NHS sitting exercises; steps and drawings are our own.
- MET: stretches 2.3 (02101), seated movement 2.5 (02140), standing movement 2.8 (02024).

## 0.7.0 audit pass (2026-12-30)
- Obsidian theme is the default; earlier themes stay. The newer brief replaces the no-monospace rule for this theme only.
- Trends "This week": daily averages against the week before, plus water, fruit and vegetable and workout streaks.
- Diagnostics: off by default, redacted, exported as one text file.
- Move list is lazy. Restore ignores out-of-range values.
- Out of scope: TV D-pad focus and desktop shortcuts (phone app).
