# HOMI — Team Ownership

**Document status:** Draft v1.0, fill in names and confirm
**Last updated:** 10 December 2026
**Location:** `docs/TEAM.md`
**Related:** `PRD.md`, `DESIGN.md`, `ARCHITECTURE.md`, `DATABASE.md`, `API.md`, `AGENTS.md`

> This document defines who owns which part of HOMI, who reviews what, and who decides each open decision. Humans and coding agents use it to know whose area a change belongs to. If ownership changes, update this file first.

---

## 1. Team Members

| Person | Role | Name | GitHub username |
|---|---|---|---|
| **Person 1** | Frontend Lead | _(fill in)_ | _(fill in)_ |
| **Person 2** | Backend Core Lead | _(fill in)_ | _(fill in)_ |
| **Person 3** | Database & Kitchen Engine Lead | _(fill in)_ | _(fill in)_ |
| **Person 4** | Intelligence & Wardrobe Lead | _(fill in)_ | _(fill in)_ |
| **Project lead** | Runs the weekly sync, final tie-breaker on decisions | _(one of the four)_ | — |

---

## 2. Ownership at a Glance

| | Person 1: Frontend | Person 2: Backend Core | Person 3: Database & Kitchen | Person 4: Intelligence & Wardrobe |
|---|---|---|---|---|
| **PRD modules** | All screens (S1–S33) | M0 Accounts & Household, M1 My Day, M2 HomeCare, M8 Notifications | M3 Smart Pantry, M4 What's Cooking?, M5 Shopping List | M6 Wardrobe, M7 Intelligence Engine, M9 Smart Home |
| **Backend modules** | — | `accounts`, `household`, `tasks`, `homecare`, `notifications`, `common` | `pantry`, `recipes`, `shopping` | `intelligence`, `wardrobe`, `devices` |
| **Data** | — | Tables for own modules (designed with Person 3) | **All schema, migrations, seeds and indexes**; pantry, recipe and shopping tables | Tables for own modules (designed with Person 3) |
| **Integrations** | Firebase web client, service worker | FCM sending, email (if D3 = A) | — | Cloudinary, weather (if D4 = A), AI (post-MVP) |
| **Infrastructure** | Vite build, frontend CI steps | Security configuration, OpenAPI generation, hosting, production deployment, backups | Docker, CI/CD pipeline, database | End-to-end test suite |
| **Owned document** | `DESIGN.md` | `ARCHITECTURE.md`, `API.md` | `DATABASE.md` | — (contributes rule and engine sections) |
| **Demo section** | UI/UX walkthrough | Architecture, auth and task system | Database design and recipe algorithm | Intelligence engine and wardrobe |

---

## 3. Detailed Ownership

### 3.1 Person 1: Frontend Lead

| Area | Owns |
|---|---|
| Folders | `frontend/` (all of it), `e2e/` UI page objects |
| Design system | `frontend/src/design-system/`: tokens and every component in DESIGN.md §7 |
| App shell | Routing, guards, bottom tab bar, sidebar, page header, toasts (`frontend/src/app/`) |
| Screens | All of S1–S33, built against the API contract with MSW mocks first |
| Frontend libraries | `frontend/src/lib/`: API client, auth token handling, formatters, error mapping, push registration |
| PWA | Manifest, service worker, push permission flow |
| Quality | Accessibility (DESIGN.md §13), responsive behaviour, loading/empty/error states, component tests |
| Document | `DESIGN.md` |

### 3.2 Person 2: Backend Core Lead

| Area | Owns |
|---|---|
| Modules | `accounts`, `household`, `tasks`, `homecare`, `notifications` |
| Shared backend | `common/` (security, `HouseholdContext`, error handling, request ID, clock, configuration) |
| Features | Sign up/login/refresh/logout, password change and reset, households, invite codes, roles, member management, tasks, steps, templates, recurrence, rescheduling, chores and occurrences, notification centre, reminder scheduler, push sending (FCM), daily rollover for tasks and chores |
| API sections | API.md §3–§6 (cross-cutting conventions), §8.1–§8.5, §8.12 |
| Seeds | Task templates |
| Infrastructure | Hosting (Render web service, managed Neon database, environment variables), production deployment, daily database backups during the evaluation period, restore drill (DATABASE.md §13) |
| Quality | Cross-household security tests on every endpoint (with each module owner), ArchUnit boundary test |
| Documents | `ARCHITECTURE.md`, `API.md` (contract owner; each module owner updates their own endpoint sections) |

### 3.3 Person 3: Database & Kitchen Engine Lead

| Area | Owns |
|---|---|
| Database | All Flyway migrations and repeatable seeds, schema review, indexes, roles and grants, retention cleanup queries |
| Modules | `pantry`, `recipes`, `shopping` |
| Features | Ingredient catalogue, pantry items and batches, delta adjustments, expiry logic, pantry log, recipe library, **recipe match score and ranking**, Cook this endpoint, meal plans, deduction preview, cooked confirmation, shopping list, Done shopping |
| API sections | API.md §8.6–§8.8, §8.13 |
| Seeds | Ingredient catalogue (≥ 200), system recipes (≥ 60), demo household data (with input from all) |
| Infrastructure | `Dockerfile`, `docker-compose.yml`, `.github/workflows/`, `.env.example`, `README.md` run instructions |
| Document | `DATABASE.md` |

### 3.4 Person 4: Intelligence & Wardrobe Lead

| Area | Owns |
|---|---|
| Modules | `intelligence`, `wardrobe`, `devices` |
| Features | Rule engine and rules R1–R11, action batches and undo, rule execution log, rule settings, What's Next, Morning Briefing (content and send job), wardrobe items and photos, outfit engine and colour compatibility, outfits and wear log, simulated devices and schedules |
| API sections | API.md §8.9–§8.11, §9 (internal module contracts), §10.3–§10.4, §10.6 |
| Integrations | Cloudinary adapter, weather adapter (if D4 = A), AI adapter (post-MVP) |
| Quality | End-to-end tests for journeys J1–J8 (Playwright, with Person 1), integration tests of every cross-module flow |
| Documents | Contributes ARCHITECTURE.md §4.4 and API.md §9 (reviewed by Person 2) |

### 3.5 Shared ownership

| Item | Owners | Rule |
|---|---|---|
| `PRD.md` | Whole team | Changes need agreement at the weekly sync; project lead records them |
| `AGENTS.md`, `TEAM.md` | Whole team | Any member may propose changes; one approval from another member |
| `docs/adr/` | Whoever owns the decision (Section 5) | One ADR per decision |
| Tables used by several modules | Person 3 + the module owner | Person 3 writes or reviews every migration |
| OpenAPI-generated frontend types | Generated; nobody edits by hand | Regenerated by whoever changes the contract |
| `README.md` | Person 3 (run/build/deploy); each owner adds their module's notes | — |

---

## 4. Dependencies Between People

Each person provides things others depend on. These must be ready by the stated week (from the agreed timeline) so nobody is blocked.

| Provider | Delivers | Needed by | By end of week |
|---|---|---|---|
| Everyone | Wireframes, API contract draft in OpenAPI, ER diagram, event list | Everyone | 1 |
| Person 3 | Initial migrations for all modules, ingredient seed | Persons 2, 4 | 1–2 |
| Person 2 | `HouseholdContext`, security filter, error handling, test base classes | Persons 3, 4 | 2 |
| Person 1 | Design-system core components (Button, ListRow, Checkbox, Sheet, Toast, EmptyState, Skeleton) | Person 1's screens; demo | 3 |
| Person 3 | `PantryQueryService`, `PantryCommandService`, `ShoppingCommandService` (API.md §9.1) | Person 4 (R1, R2, R5, R9) | 3 |
| Person 2 | `TaskCommandService`, `TaskQueryService`, `ChoreQueryService`, `NotificationService` | Person 4 (R3, R7, R8, R11, What's Next) | 4 |
| Person 4 | `ActionBatchRecorder`, rule framework | Persons 2, 3 (to return `linkedChanges`) | 3 |
| Person 3 | Recipe ranking + Cook this endpoint | Person 4 (J2 flow), Person 1 (S16–S18) | 5 |
| Person 4 | What's Next and Briefing endpoints | Person 1 (dashboard S6) | 7 |
| Person 2 | Deployed `demo` environment | Everyone (integration week) | 7 |
| Everyone | Real APIs replacing mocks | Integration week | 8 |

If a dependency will be late, the provider tells the team at the next sync. The consumer continues with a mock or fake adapter.

---

## 5. Decision Owners

The decision owner researches the options, proposes a choice at the weekly sync, and writes the ADR once agreed. **No decision is final until its ADR exists in `docs/adr/`** (AGENTS.md §2.3).

### 5.1 Product decisions (PRD.md §14)

| ID | Decision | Owner | Consulted |
|---|---|---|---|
| D1 | Smart Home (simulated) in MVP | Person 4 | Team |
| D2 | Child role | Person 2 | Team |
| D3 | Password reset by email | Person 2 | Person 3 (hosting/email) |
| D4 | Weather-aware outfits | Person 4 | Person 3 (schema) |
| D5 | Image storage provider | Person 4 | Person 3 |
| D6 | Platform (web / PWA) | Person 1 | Person 2 (push) |
| D7 | Natural-language input timing | Person 4 | Person 3 (pantry) |
| D8 | Recipe data source | Person 3 | Team |
| D9 | Personal task visibility | Person 2 | Team |
| D10 | Deployment target | Person 3 | Team |
| D11 | App name | Project lead | Team |

### 5.2 Design decisions (DESIGN.md §16)

| ID | Decision | Owner | Consulted |
|---|---|---|---|
| DD1 | Dark mode | Person 1 | — |
| DD2 | Typefaces | Person 1 | — |
| DD3 | Icon set | Person 1 | — |
| DD4 | Time format | Person 1 | Person 2 |
| DD5 | Brand colour | Person 1 | Team |
| DD6 | PWA icon and splash | Person 1 | — |
| DD7 | Emoji in copy (updates PRD copy) | Person 1 | Team |

### 5.3 Architecture decisions (ARCHITECTURE.md §17)

| ID | Decision | Owner | Consulted |
|---|---|---|---|
| AD1 | Single deployable | Person 3 | Persons 1, 2 |
| AD2 | Build tool | Person 2 | — |
| AD3 | Hosting provider | Person 3 | Team |
| AD4 | TypeScript | Person 1 | — |
| AD5 | Styling approach | Person 1 | — |
| AD6 | Migration numbering (superseded by DB3) | Person 3 | — |
| AD7 | Undo window | Person 4 | Person 1 |

### 5.4 Database decisions (DATABASE.md §14)

| ID | Decision | Owner | Consulted |
|---|---|---|---|
| DB1 | Diet and cuisines on household | Person 3 | Person 2 |
| DB2 | Row-level security | Person 3 | Person 2 |
| DB3 | Migration numbering | Person 3 | Team |
| DB4 | Colour compatibility in code | Person 4 | Person 3 |
| DB5 | Arrays for fixed enum lists | Person 3 | — |
| DB6 | Retention periods | Person 3 | Person 4 |
| DB7 | Separate migration database user | Person 3 | Person 2 |

### 5.5 API decisions (API.md §15)

| ID | Decision | Owner | Consulted |
|---|---|---|---|
| API1 | Members' email visibility | Person 2 | Team |
| API2 | Clothing photo privacy | Person 4 | Person 2 |
| API3 | Custom shopping items on Done shopping | Person 3 | Person 1 |
| API4 | Household city for weather | Person 4 | Person 3 |
| API5 | Self-service account deletion | Person 2 | Person 3 |
| API6 | Refresh-token grace window | Person 2 | Person 1 |

---

## 6. Code Review

### 6.1 Primary reviewers

Every pull request needs **one approval from someone in a different role** (NFR-MAIN-04). The primary reviewer is the default; anyone else may review if the primary is unavailable.

| Author | Primary reviewer | Why |
|---|---|---|
| Person 1 | Person 2 | Checks correct use of the API contract and auth handling |
| Person 2 | Person 3 | Checks queries, scoping and migrations |
| Person 3 | Person 4 | Checks pantry, recipe and shopping services used by the rules |
| Person 4 | Person 1 | Checks that `linkedChanges`, suggestions and outfit data fit the UI |

### 6.2 Required additional reviewers

| If the pull request touches… | Must also be approved by |
|---|---|
| A migration or seed file | Person 3 |
| Security, authentication, authorization or `common/` | Person 2 |
| The API contract (any endpoint, schema or error code) | Person 2 and Person 1 |
| `design-system/` or design tokens | Person 1 |
| Rules, events or internal module contracts (API.md §9) | Person 4 |
| CI/CD, Docker, environment variables or dependencies | Person 3 |
| Another owner's module | That module's owner |

The future `CODEOWNERS` file must mirror Sections 3 and 6.2 so GitHub requests these reviewers automatically.

---

## 7. Working Agreements

| Agreement | Detail |
|---|---|
| Weekly sync | 30 minutes, same day each week: progress against Section 4, blockers, decisions due, demo of what works |
| Daily check-in | Short written update in the team chat: done yesterday, doing today, blocked by |
| Changing another person's module | Ask the owner first. Small fixes are fine with their review; anything larger is done by the owner or agreed at the sync |
| Contract changes | Announce in the team chat before merging. Additive only in `v1` (API.md §2.1) |
| Integration | Merge to `main` at least twice a week to avoid big-bang integration |
| Absence | Tell the team in advance; the primary reviewer becomes temporary owner for urgent fixes |
| Disagreements | Discuss with the documents as reference; if unresolved, the project lead decides and the decision owner writes the ADR |

---

## 8. Timeline by Person

From the agreed 10–11 week plan.

| Weeks | Person 1 (Frontend) | Person 2 (Backend Core) | Person 3 (DB & Kitchen) | Person 4 (Intelligence & Wardrobe) |
|---|---|---|---|---|
| **1 (together)** | Wireframes, design tokens | Spring Boot setup, package structure, security skeleton | ER diagram, schema, Flyway, Docker Compose | Event list, rule format, wardrobe data model |
| **2–3** | Design-system core, auth screens, dashboard shell, My Day UI (mock data) | Auth, households, task and chore APIs | Pantry APIs, expiry tracking, ingredient and recipe seeds | Rule framework, action batches, R1, wardrobe item and photo API |
| **4–5** | Pantry, recipe, shopping screens | Recurring tasks, dependencies, scheduler, reminders | Recipe ranking, Cook this, shopping automation | R2–R5 and R9 flows, outfit engine |
| **6–7** | Wardrobe, HomeCare, device screens | Push notifications, rescheduling, notification centre | Meal plans, cooked confirmation, deployment pipeline | What's Next, Morning Briefing, simulated devices, R6–R8, R10–R11 |
| **8 (together)** | **Integration week**: replace mocks with real APIs, fix bugs, first full demo | | | |
| **9–10** | Polish, accessibility pass, responsive checks | Security hardening, cross-household tests, API docs, production deployment, backups, restore drill | — | End-to-end tests J1–J8, natural-language input only if D7 approved |
| **11** | **Buffer week**: final fixes, demo rehearsal | | | |

---

## 9. Using This File with Coding Agents

When a team member works with a coding agent, they start the session by telling it who they are, for example: *"You are working for Person 3 (Database & Kitchen Engine Lead)."* The agent then:

1. Treats that person's areas (Section 3) as **in scope**.
2. Treats every other area as **owned by someone else**. It may read that code, and use its public interfaces and events, but must not change it. If a change there is needed, it stops and reports which owner must approve it (AGENTS.md §2.4).
3. Does not resolve any decision listed in Section 5. It names the decision owner when a task is blocked.
4. Lists the required reviewers from Section 6 in its pull-request summary.
5. Flags any dependency from Section 4 that is missing, and uses the documented mock or fake adapter in the meantime.
