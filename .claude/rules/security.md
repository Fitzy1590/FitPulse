---
paths:
  - "**/*.kt"
  - "**/AndroidManifest.xml"
---
# Security
- Restored files, model replies and web replies are untrusted: validate ranges.
- Diagnostics stay off by default, pass through `redact()`, and hold no logged values.
- The signing key and API keys never enter the repository.
