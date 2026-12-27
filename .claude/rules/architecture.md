# Architecture rules
- Unidirectional data flow: ViewModel exposes StateFlow; UI collects with `collectAsStateWithLifecycle()`.
- Organize by feature. Pin every version in `gradle/libs.versions.toml`.
- Put Health Connect, the food recognizer and the clock behind interfaces so tests can fake them.
- Edge-to-edge, 48dp minimum touch targets, 8dp grid.
