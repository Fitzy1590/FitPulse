# Architecture

`app` (Android, packaged by feature) and `domain` (pure Kotlin logic).

```
com.fitzy.fitpulse
  ui/theme
  core/{database,healthconnect,notifications}
  feature/{exercise,nutrition,weight,water}
```

- Stack: Compose, Material 3, ViewModel + StateFlow, Room, DataStore, WorkManager, CameraX, Health Connect, Glance. Dependencies are wired by hand in `FitPulseApp`; tabs are plain state (no Hilt or Navigation library yet).
- Flow: Screen, ViewModel, repository, Room or Health Connect.
- Interfaces for Health Connect and the food recognizer.
- minSdk 28, compileSdk 37.1. Versions are pinned in `gradle/libs.versions.toml`.
