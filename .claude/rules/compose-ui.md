---
paths:
  - "**/ui/**/*.kt"
  - "**/feature/**/*.kt"
---
# Compose UI
- Collect state with `collectAsStateWithLifecycle()`; hoist state.
- Colors come from the selected theme in `ui/theme/`; no hard-coded colors in screens. See `ui-system.md`.
- Touch targets 48dp or more; 8dp grid; edge-to-edge with insets.
- Charts and animations use Compose Canvas.
