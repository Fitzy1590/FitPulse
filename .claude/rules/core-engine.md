---
paths:
  - "**/*.kt"
---
# Core engine
- Read before editing; smallest diff; no speculative abstractions.
- Pure logic goes in `:domain` with a test.
- Unknown data is null, never zero.
- Coroutines: rethrow `CancellationException`; guard read-then-write with a `Mutex`.
- Glance content collects flows inside `provideContent`.
