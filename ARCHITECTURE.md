# Architecture

Single `app` module, packaged by feature. Split into Gradle modules only when build time or boundaries require it.

```
com.fitzy.fitpulse
  ui/theme
  core/{database,healthconnect,notifications}
  feature/{exercise,nutrition,weight,water}
```

- Stack: Compose, Material 3, Navigation 3, ViewModel + StateFlow, Room, DataStore, Hilt, WorkManager, CameraX, Health Connect, Glance.
- Flow: Screen, ViewModel, repository, Room or Health Connect.
- Interfaces for Health Connect, food recognizer, clock and random source.
- minSdk 28. Versions are re-verified before the first build (see `docs/AUDIT.md`, finding 7).
