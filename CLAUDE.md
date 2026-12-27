# FitPulse (com.fitzy.fitpulse)

Native Android health app. Kotlin, Jetpack Compose, Material 3.

## Gate
Passed 2026-12-27: Option A, Obsidian Bento, cloud food fallback.

## Read first
- `SPEC.md`: requirements and open decisions.
- `FEATURE_PROGRESS.md`: current state.
- `.claude/rules/`: architecture, health-privacy.

## Commands
Test: `./gradlew test`. Only `:domain` (pure Kotlin) exists; `:app` needs `dl.google.com` access.
