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
| `journeys/` | One spec per journey. `pending.spec.ts` lists journeys whose backend is not built yet (`test.fixme`). |
| `screens/` | The mock-mode screen sweep (`playwright.screens.config.ts`). |

## Status

| Journey | State |
|---|---|
| J1 Onboarding | Create, join with code, wrong code |
| J2 What can I cook tonight? | Pending: recipes, pantry, shopping (Person 3) |
| J3 Grocery restock | Pending: shopping, pantry (Person 3) |
| J4 Laundry | Covered except the "Dry reminder in 60 min" suggestion (API does not send `NEXT_STEP_REMINDER` yet) |
| J5 Household chores | Covered except the reminder push and end-of-day overdue (need a controllable clock) |
| J6 Morning routine | Pending: briefing, What's Next (Person 4) |
| J7 Getting dressed | Pending: wardrobe, outfits (Person 4) |
| J8 Missed task recovery | Covered with "Tomorrow"; "Later today" depends on the time of day |

## Notes

- Sign-up and login are limited to 10 a minute per client IP (API.md §12.1). Builders wait for
  `retryAfterSeconds`, and the sign-up page object waits and resubmits when the page says "Too many
  requests", so a full run takes about two minutes. Keep `workers` low.
- Every household is created in `Asia/Kolkata` and the browser runs in the same zone, so "today" matches.
