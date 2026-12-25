# ADR 0021 — D6: Platform is a responsive web app plus an installable PWA

- **Status:** Accepted by the decision owner (Person 1), 25 December 2026. To be confirmed at the next weekly sync (still to consult: Person 2).
- **Decides:** PRD.md §14 D6

## Context

PRD D6 options: A) responsive web app only · B) web app + installable PWA · C) native mobile.
Recommendation: **B**, because a PWA adds little effort and improves push notifications on Android.

## Decision

Option **B**. One React app serves phone, tablet and desktop. It is installable through a web app manifest. A
minimal service worker receives push messages only, with no offline caching (ARCHITECTURE.md §5.5).

## Consequences

- Already built: `frontend/public/manifest.webmanifest` (PNG and SVG icons, maskable icon), `firebase-messaging-sw.js`
  (data-only push, API.md §8.12), and the push permission flow in Settings.
- Offline mode stays out of scope. The app shows the offline banner and disables writes (DESIGN §10.3).
- iOS push works only for a PWA added to the home screen (iOS 16.4+). This is a platform limit, not a bug.
- Option A would only remove the manifest and icons. Option C would replace the frontend entirely.
