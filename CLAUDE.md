# FitPulse (com.fitzy.fitpulse)

Native Android health app. Kotlin, Jetpack Compose, Material 3.

## Read first
- `SPEC.md`: requirements and open decisions.
- `FEATURE_PROGRESS.md`: current state.
- `.claude/rules/`: architecture, health-privacy, per-feature rules.

## Commands
- Verify: `./gradlew test lintDebug assembleDebug`
- Screenshots: `./gradlew testDebugUnitTest -Pscreenshots` (PNGs in `app/build/screenshots`)
- Release: `./gradlew assembleRelease -PreleaseSigning=<private release.properties>`; never commit the key.
- Needs Android SDK platform 37.1 and JDK 21. APK: `app/build/outputs/apk/debug/`.
