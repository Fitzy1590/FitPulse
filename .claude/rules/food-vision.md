---
paths:
  - "**/feature/nutrition/**"
---
# Food vision
- Recognizer sits behind an interface; check `checkStatus()` before Gemini Nano.
- Parse the JSON contract in SPEC.md; reject invalid or negative values.
- Every estimate is editable before saving and labelled as an estimate.
- Cloud fallback uses the user's own key (Keystore encrypted) and needs in-app consent before a photo is sent. No key in the repo or APK.
