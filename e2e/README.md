# HOMI end-to-end tests

Playwright runs of the PRD journeys J1–J8 against the full stack, with an axe-core accessibility check on
every screen they visit (ARCHITECTURE.md §16.1, DESIGN.md §13.5). Page objects (`pages/`) belong to
Person 1; journey specs (`journeys/`) are shared with Person 4 (TEAM.md §3).

## Run

```sh
npm ci
npx playwright install chromium        # once; or set E2E_CHANNEL=chrome to use installed Google Chrome

# Full stack in Docker (default target, http://localhost:8080)
docker compose --profile full up --build -d     # from the repo root
npm test

# While developing: backend on :8080 plus `npm run dev:api` in frontend/
E2E_BASE_URL=http://localhost:5173 npm test
```

Both projects run: `desktop` (1280 px) and `mobile` (360 px, DESIGN.md §13.5).

### Screen sweep (mock mode)

Visits every screen S1–S33 and the main sheets against the frontend in mock mode, so it works before the backend
exists. Three sizes: desktop, 360 px and 200% zoom. On each it checks axe (serious or critical, colour contrast
included), sideways scrolling and that there is exactly one h1. A second test tabs through every app screen and
fails if a focused element has no visible focus ring.

```sh
cd ../frontend && npm run dev          # mock mode on :5173
cd ../e2e && npm run test:screens
```

## Layout

| Folder | What |
|---|---|
| `pages/` | One object per screen. Locators use roles and accessible names only, so a broken locator usually means a lost label. |
| `support/api.ts` | Test-data builders through the real API. Tests create their own users and households; they never use the demo seed. |
| `support/fixtures.ts` | `expectAccessible(page, screen)`: fails on any serious or critical axe issue. |
| `journeys/` | One spec per journey, plus `live-screens.spec.ts` (every screen against the real API with real data, failing on any 4xx/5xx, console error or crash) and `undo-linked-changes.spec.ts`. |
| `screens/` | The mock-mode screen sweep (`playwright.screens.config.ts`). |

## Status

| Journey | State |
|---|---|
| J1 Onboarding | Create, join with code, wrong code |
| J2 What can I cook tonight? | Covered: plan, missing item on the list, cooking task, "Update pantry?" deduction |
| J3 Grocery restock | Covered: tick, Done shopping, restock into the pantry |
| J4 Laundry | Covered, including the "Dry in 60 min" reminder suggestion (R7) |
| J5 Household chores | Covered except the reminder push and end-of-day overdue (need a controllable clock) |
| J6 Morning routine | Covered: What's Next and the briefing card. The 7:30 AM push is a backend scheduler test |
| J7 Getting dressed | Covered: photo upload, suggestions for an occasion, Wear today, "Iron outfit" offer (R10) |
| J8 Missed task recovery | Covered with "Tomorrow"; "Later today" depends on the time of day |
| Custom recipe (US-44) | Covered: add with a photo, remove it, and a conflicting edit |
| Undo (PRD §9.8) | Covered for a planned meal: the toast, its cooking task and its shopping items. Other actions are backend integration tests |

## Notes

- Sign-up and login are limited to 10 a minute per client IP (API.md §12.1). Builders wait for
  `retryAfterSeconds`, and the sign-up page object waits and resubmits when the page says "Too many
  requests", so a full run takes about two minutes. Keep `workers` low.
- Every household is created in `Asia/Kolkata` and the browser runs in the same zone, so "today" matches.
