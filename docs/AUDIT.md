# Phase 1 architectural audit (2026-12-27)

Tags: ESTABLISHED, PLAUSIBLE, UNCERTAIN, UNKNOWN.

## Repository
- ESTABLISHED: `main` held one commit with a README only. There was no CLAUDE.md, SPEC.md, FEATURE_PROGRESS.md or code, so this is a new build.
- ESTABLISHED: the GitHub repository is public.

## Findings
1. **Food scanning.** ESTABLISHED: ML Kit's Prompt API runs Gemini Nano on device, accepts images, needs API 26+, has a per-app quota, is unsupported on unlocked bootloaders, and reports unsupported devices through `checkStatus()`. PLAUSIBLE: many phones will not have it, so a manual entry or cloud fallback is needed. UNKNOWN: how accurate its calorie estimates are, and whether the owner's phone supports it. Source: https://developers.google.com/ml-kit/genai/prompt/android/get-started
2. **Xiaomi band.** UNCERTAIN, third-party source, verify on the real phone: Mi Fitness can share steps, sleep, heart rate and workouts to Health Connect. PLAUSIBLE: data arrives only after the band syncs to Mi Fitness, so it is not live. Source: https://www.reaction-club.com/guides/xiaomi-health-connect
3. **Health Connect library.** ESTABLISHED: connect-client stable is 1.1.0; 1.2.0 is alpha. Use stable. Source: https://developer.android.com/jetpack/androidx/releases/health-connect
4. **Sedentary alerts.** ESTABLISHED: periodic WorkManager jobs have a 15 minute minimum and can be deferred; background Health Connect reads need `READ_HEALTH_DATA_IN_BACKGROUND`. PLAUSIBLE: band sync delay can cause false "you have been sitting" alerts, so alerts need a data-freshness check or the phone's own step sensor.
5. **Health permissions.** ESTABLISHED per the drjacky permissions reference: apps declaring health read permissions must provide a privacy policy screen. Publishing on Google Play adds a data safety form and health declarations.
6. **Exercise demos.** ESTABLISHED: free-exercise-db text data is public domain (Unlicense). Its README says not to assume the images are. A count of `dist/exercises.json` found 191 "body only" exercises, mostly with two still JPGs and no animation. The demo media source is therefore an open decision. Source: https://github.com/yuhonas/free-exercise-db
7. **Toolchain.** ESTABLISHED from the drjacky template, not checked against Google's release pages: AGP 9.3.1, Kotlin 2.3.21, Compose BOM 2026.06.01, WorkManager 2.11.2, compile/target SDK 37. Re-verify before the first build.

## Findings from the full brief
8. **Background vibration.** ESTABLISHED: background vibration needs vibration attributes and only attentional haptics are supported. Use the notification channel. Source: https://developer.android.com/develop/ui/views/haptics/haptics-apis
9. **Active calories.** UNCERTAIN: the one Mi Fitness guide checked does not list active calories among shared types. Verify in Health Connect on the phone.
10. **Cost.** PLAUSIBLE: a cloud or FatSecret fallback needs a server-held key, which contradicts "zero cloud costs".

## Proposed architecture
See `ARCHITECTURE.md`.
