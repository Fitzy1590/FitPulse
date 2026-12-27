---
paths:
  - "**/core/healthconnect/**"
---
# Health Connect
- Use stable `connect-client` behind an interface.
- Request only permissions a shipped feature uses; handle denial and missing provider.
- Missing data is "no data", never zero. Show last-sync time.
- Background reads need `READ_HEALTH_DATA_IN_BACKGROUND` and a feature availability check.
