---
paths:
  - "**/data/**"
  - "**/*Dao.kt"
  - "**/*Entity.kt"
  - "**/*Database.kt"
---
# Room
- DAOs expose `Flow` and `suspend` functions.
- Export schemas and test every migration; no destructive fallback.
- Seed data is idempotent and never overwrites favorite or banned flags.
