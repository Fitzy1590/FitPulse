---
paths:
  - "**/*.kt"
  - "**/AndroidManifest.xml"
  - "**/*.gradle.kts"
---
# Health data rules
- Health data stays on the device. Food photos leave it only through the consented cloud fallback in SPEC.md.
- Never log health values, tokens or keys.
- No API key in the repository or the APK.
- Calorie, BMI and BMR figures are labelled as estimates, not medical advice.
