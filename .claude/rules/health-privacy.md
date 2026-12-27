---
paths:
  - "**/*.kt"
  - "**/AndroidManifest.xml"
  - "**/*.gradle.kts"
---
# Health data rules
- Health data and food photos stay on the device unless SPEC.md records a decision to send them.
- Never log health values, tokens or keys.
- No API key in the repository or the APK.
- Calorie, BMI and BMR figures are labelled as estimates, not medical advice.
