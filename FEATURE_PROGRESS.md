# Progress
- [x] Skill ingestion (`docs/SKILLS.md`)
- [x] Phase 1 audit (`docs/AUDIT.md`)
- [x] Path-scoped rules, settings, build hook
- [x] SPEC.md and ARCHITECTURE.md
- [x] VOTING_CARD.html
- [x] Owner's vote: A, Obsidian Bento, cloud
- [x] `:domain` logic with unit tests
- [x] `:app`: Today, food scan, exercise, water, body, settings, Health Connect, workers, widget
- [x] JVM tests, lint, debug APK, screenshots
- [x] 0.2.0: glass themes, voted fixes and features, movement reminder
- [ ] Verify on the real phone and band: Health Connect data, Gemini Nano, cloud scan, barcode, notifications, TTS, widget

## 0.3.0 (design pass)
- Done: new typefaces, four themed looks, calorie gauge, stat icons, filled fields, meal rows, icon day stepper.
- Not tried on a phone.

## 0.3.1
- Done: calories per move, flame markers. Not tried on a phone.

## 0.4.0
- Done: sun tracker, daily goals, calmer backdrop. Not tried on a phone.

## 0.5.0
- Done: sun timer, evening reminder. Not tried on a phone.

## 0.5.1
- Fixed: the chosen theme was never applied (not on tap, not at launch).

## 0.6.0
- Done: 42 more light moves, random pick per level.

## 0.7.0
- Done, verified by JVM tests, lint and screenshots: weekly summary and streaks, diagnostics export, Obsidian theme, lazy Move list.
- Fixed, not all covered by tests: camera tap before ready, crash from a bad backup, unhandled scan and save errors, stale widget, double-saved sun session, food day after midnight, false "active minutes" reminder.
- Not tried on a phone.

## Release build (2026-12-30)
- Release APK signed with its own key, kept outside the repository. Minification off. Backup and restore covered by a test.
