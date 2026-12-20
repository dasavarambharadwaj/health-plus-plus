---
idea: "Cross-platform (Android + iOS) third-party health app connecting to Google Health / Fitbit accounts via Google APIs to deliver a Whoop/old-Fitbit-grade UX and community features"
goal: "Test whether the idea holds up and clarify the vague vision"
status: open
---

## Locked
- Start under 100 users (OAuth testing mode) to validate before incurring annual CASA security audit costs.
- Primary wedge is cross-ecosystem community/accountability sitting alongside Google Health (not replacing first-party hardware sync).

## Rejected
- Competing purely as a standalone "prettier Google Health dashboard" replacement (users still need Google Health for Fitbit Air pairing/sync, making a second solo dashboard weak against week-two churn).

## Weak points
- Scaling beyond 100 users via server-side Google Health API requires OAuth restricted-scope verification and annual CASA audits (~$500–$5,400+/yr).

## Open
- What specific community mechanic differentiates this from Strava / WhatsApp groups (e.g., 24/7 sleep/steps/recovery challenges vs workout-only feeds), and who are the first <100 users?
- Data ingestion scope: Google Health API cloud vs on-device Health Connect (Android) + Apple HealthKit (iOS) to support Apple Watch/Garmin friends without CASA overhead.
- Monetization / sustainability once scaling past 100 users.
