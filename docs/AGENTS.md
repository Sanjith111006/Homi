# AGENTS.md — Rules for Coding Agents Working on HOMI

These rules apply to **every** change you make in this repository, however small. Read this file at the start of every session. If a rule here conflicts with a direct instruction from a human maintainer in the current task, follow the human and mention the conflict in your summary.

---

## 0. The Non-Negotiables

1. **Read before you write.** Inspect the existing code, tests and the relevant project documents before changing anything.
2. **Follow the documents.** The five project documents are the source of truth. Do not invent features, endpoints, tables, screens or styles they don't define.
3. **Reuse before you create.** Use existing components, services, utilities and patterns. Create something new only when nothing existing fits.
4. **Stay in scope.** Change only what the task needs. No drive-by refactors, renames, reformatting or "improvements" to unrelated code.
5. **No new dependencies without approval.** Use what is already in `pom.xml` and `package.json`.
6. **Never expose secrets.** No secrets in code, tests, logs, commits, frontend bundles or examples.
7. **Authorization is enforced on the server, scoped by household, every time.**
8. **Every change is tested.** New behaviour gets tests; changed behaviour gets updated tests; all tests pass before you finish.
9. **Never decide an open decision.** Items marked `[… DECISION NEEDED]` are not yours to resolve (Section 2.3).
10. **Report honestly.** Say what you changed, what you tested, what you could not verify and what you assumed.
11. **Stay in your owner's lane.** Change only the modules owned by the team member you are working for. Other owners' modules need their approval first (Section 2.6).

---

## 1. Project Documents

### 1.1 Where they are

| Document | Location | Authority |
|---|---|---|
| `PRD.md` | `docs/PRD.md` | **What** to build: features, user stories, requirements (FR-…), journeys (J1–J8), rules (R1–R11), scope |
| `DESIGN.md` | `docs/DESIGN.md` | **How it looks and behaves**: tokens, components, states, motion, accessibility, copy |
| `ARCHITECTURE.md` | `docs/ARCHITECTURE.md` | **How it's built**: stack, modules, layers, folder structure, auth model, testing and deployment |
| `DATABASE.md` | `docs/DATABASE.md` | **Data model**: tables, columns, constraints, indexes, ownership, migrations |
| `API.md` | `docs/API.md` | **Contracts**: endpoints, schemas, errors, integrations, rate limits, environment variables |
| `TEAM.md` | `docs/TEAM.md` | **Who owns what**: module ownership, reviewers, decision owners, dependencies between people |
| `AGENTS.md` | repository root | **How you work** (this file) |
| ADRs | `docs/adr/` | Approved decisions that resolve `[… DECISION NEEDED]` items |

### 1.2 Precedence when documents disagree

1. An approved ADR in `docs/adr/` wins over the item it decides.
2. Each document is authoritative for its own area (table above). Product behaviour follows the PRD; visual and UX details follow DESIGN.md; and so on.
3. Items marked **[ARCH UPDATE]** in DATABASE.md or API.md override the matching part of ARCHITECTURE.md (e.g. migration naming, `text[]` enum columns, separate migration database user).
4. If a conflict is still unresolved, **stop and ask** (Section 2.4). Do not pick one silently.

### 1.3 How to use them

- Before starting a task, find the requirement IDs it touches (e.g. `FR-PAN-07`, `US-43`, `S17`, `R2`) and read those sections in every relevant document.
- Reference those IDs in code comments only where they explain a non-obvious rule, in test names and in commit messages.
- If a task requires something the documents don't cover, propose a document change first (Section 10.2). Don't build it on assumption.

---

## 2. How to Work

### 2.1 Standard workflow for every task

1. **Understand the task.** Restate it to yourself with its requirement IDs. Identify the module(s) affected.
2. **Inspect.**
   - Read the relevant document sections.
   - Read the existing code in the affected module(s), including tests.
   - Search for existing implementations of similar things: components, services, validators, formatters, error codes, test builders.
   - Check the git log for recent changes in those files.
3. **Plan.** Decide the smallest set of changes that fully meets the requirement. List the files you expect to touch. For non-trivial tasks, write the plan in your working notes or summary before editing.
4. **Implement** following Sections 3–9.
5. **Test.** Add or update tests (Section 9). Run the checks in Section 2.5.
6. **Self-review the diff** (Section 11.4): every changed line must be needed by the task.
7. **Update documentation** if behaviour, contracts or schema changed (Section 10).
8. **Summarise** (Section 11.5).

### 2.2 Inspect before changing: specific checks

| Before you… | You must first… |
|---|---|
| Create a component | Search `frontend/src/design-system/components/` and the feature's `components/` folder. Check DESIGN.md §7 for the defined component |
| Create a service, utility or helper | Search the module and `common/` (backend) or `lib/` (frontend) for an existing one |
| Add an endpoint | Confirm it is in API.md §8. Check for an existing controller in that module |
| Add or change a table or column | Confirm it is in DATABASE.md §4. Read the latest migrations |
| Add an error code | Check API.md §5.4 and `common/error` |
| Add a format for dates, quantities or times | Use `frontend/src/lib/format/` (DESIGN.md §14.4) |
| Add a dependency | Read Section 5; it almost certainly isn't needed |
| Change existing behaviour | Read its tests first. Understand why it works the way it does |

### 2.3 Open decisions

Several documents contain items marked `[DECISION NEEDED: Dx]`, `[DESIGN DECISION NEEDED: DDx]`, `[ARCH DECISION NEEDED: ADx]`, `[DB DECISION NEEDED: DBx]` or `[API DECISION NEEDED: APIx]`.

- Check `docs/adr/` to see whether the item has been decided.
- If it **has** been decided, follow the ADR.
- If it **has not**, do not implement anything that depends on it. Tell the maintainer which decision is blocking, and quote the documented recommendation. You may build the parts of the task that don't depend on it.
- Never treat "Recommendation" as approval.

### 2.4 Stop and ask when

- The task conflicts with a project document, or two documents conflict.
- The task needs a new dependency, table, endpoint, screen, environment variable or external service not in the documents.
- The task depends on an unresolved open decision.
- A change would alter a public API contract, a database migration already merged to `main`, authentication or authorization behaviour, or data deletion behaviour.
- You would need to delete or substantially rewrite existing working code.
- Tests fail for reasons unrelated to your change.
- You are unsure what the requirement means.

When you ask, give: what you found, the options, the trade-offs and your recommendation.

### 2.5 Required checks before finishing

Run every check that applies to the files you changed. All must pass.

| Area | Checks |
|---|---|
| Backend | Compile; unit tests; integration tests (Testcontainers); ArchUnit boundary test |
| Frontend | Type-check; lint; unit/component tests; production build |
| Contract | Regenerate OpenAPI types; no unexpected diff in `frontend/src/api/generated/` |
| Migrations | Migrations apply cleanly to an empty database **and** to the previous schema |
| UI changes | The DESIGN.md §17 review checklist |

Use the commands documented in `README.md`. If a check cannot be run in your environment, say so explicitly in your summary. Never claim a check passed if you did not run it.

### 2.6 Working for a team member

HOMI is built by four people, each owning specific modules (`docs/TEAM.md` §2–3).

- **Know who you work for.** At the start of every session, the human tells you which person you are working for (e.g. "You are working for Person 3"). If they don't, ask before making any change.
- **Stay inside their areas.** Only change files in the modules, folders and documents that `TEAM.md` §3 assigns to that person.
- **Other people's modules are read-only.** You may read another owner's code and use its public interfaces (API.md §9.1) and events (API.md §9.2). You must not edit it.
- **Need a change elsewhere? Stop and report.** If the task needs a change in another person's module, a shared file (TEAM.md §3.5) or the API contract, do not make it. Report:
  - which owner must approve it (TEAM.md §3 and §6.2),
  - exactly what change is needed and why,
  - whether you can continue meanwhile with a mock or fake adapter.
  Make the change only after the human confirms that the owner has approved it.
- **Missing dependencies.** If something the task depends on isn't delivered yet (TEAM.md §4), use the documented mock or fake adapter and say so in your summary. Don't build the other person's part yourself.
- **Decisions.** When a task is blocked by an open decision, name its decision owner from TEAM.md §5.
- **Reviewers.** List the required reviewers for your change (TEAM.md §6) in your final summary and pull-request description.

---

## 3. Code Quality and Naming

### 3.1 General quality

- Write clear, boring, readable code. Prefer explicit over clever.
- One responsibility per class, function and component. If it needs "and" to describe, split it.
- Keep functions short (guideline: under about 40 lines). Extract well-named private methods rather than writing comments to explain long blocks.
- No dead code, commented-out code, unused imports, unused parameters or `TODO`s without a linked issue.
- No magic numbers or strings. Business constants (e.g. "expiring soon = 2 days", "match threshold = 40%", "undo window = 30 minutes") live in one named constant or configuration value per module, with the requirement ID in a short comment.
- No duplicated logic. If the same rule appears twice, extract it. Business rules exist in exactly one place on the backend.
- Comments explain **why**, not **what**. Public interfaces of each module get brief Javadoc/TSDoc.
- Follow the existing formatter and linter configuration. Do not reformat files you are not otherwise changing.

### 3.2 Backend naming (Java)

| Element | Convention | Example |
|---|---|---|
| Packages | `com.homi.<module>.<layer>`, lowercase | `com.homi.pantry.application` |
| Classes | PascalCase nouns | `PantryItemService` |
| Controllers | `<Resource>Controller` | `PantryItemController` |
| Services (use cases) | `<Resource>Service`; module public interfaces as named in API.md §9.1 | `PantryQueryService` |
| Repositories | `<Entity>Repository` | `PantryBatchRepository` |
| Entities | Singular table name in PascalCase | `PantryBatch` |
| Request DTOs | `<Action><Resource>Request` | `CreatePantryItemRequest`, `AdjustPantryItemRequest` |
| Response DTOs | Schema name from API.md §7 | `PantryItem`, `RecipeCard` (in the `api` package; never confused with entities, which live in `domain`) |
| Domain events | Past-tense names from API.md §9.2 | `RecipeScheduled` |
| Rules | `R<n><ShortName>Rule` | `R2AddMissingIngredientsRule` |
| Policies | `<Resource>Policy` | `ChorePolicy` |
| Exceptions | `<Meaning>Exception` | `StepLockedException` |
| Constants | UPPER_SNAKE_CASE | `EXPIRING_SOON_DAYS` |
| Methods | camelCase verbs; queries start with `find`/`get`/`list`/`count`, commands with a verb (`create`, `complete`, `adjust`) | `completeOccurrence` |
| Booleans | `is`/`has`/`can` prefix | `isEssential`, `canComplete` |

### 3.3 Frontend naming (TypeScript/React)

| Element | Convention | Example |
|---|---|---|
| Component files and names | PascalCase, one component per file | `QuantityStepper.tsx` |
| Component folders | PascalCase, with an `index.ts` | `design-system/components/QuantityStepper/` |
| CSS Modules | `<Component>.module.css` next to the component | `QuantityStepper.module.css` |
| Hooks | `use` + camelCase | `usePantryItems`, `useCookRecipe` |
| Pages | `<Name>Page` | `PantryPage` |
| Non-component modules | camelCase files | `apiClient.ts`, `formatQuantity.ts` |
| Types | PascalCase; generated API types are imported, not redefined | `PantryItem` |
| Zod schemas | `<name>Schema` | `createTaskSchema` |
| Query keys | Defined once per feature in `api/queryKeys.ts` | `pantryKeys.list(filters)` |
| Event handlers | `handle<Event>` for handlers, `on<Event>` for props | `handleComplete`, `onComplete` |

### 3.4 Database naming

Follow DATABASE.md §2.1 exactly (snake_case, plural tables, `ix_`/`uq_`/`ck_`/`fk_` prefixes).

### 3.5 Product language

Use the fixed terminology from DESIGN.md §14.3 in UI text **and** in code names where reasonable: Task (not Todo), Step (not Subtask), Chore, Pantry (not Inventory), Shopping list, Wardrobe, Outfit, Household, Member, "What's Next?", Morning briefing.

---

## 4. Project and Folder Structure

### 4.1 Follow the defined structure

The repository, backend and frontend layouts are defined in ARCHITECTURE.md §7. Do not add top-level folders, new modules or new layers without approval.

### 4.2 Backend rules

- Every business module has exactly four layers: `api`, `application`, `domain`, `persistence` (ARCHITECTURE.md §4.2). `intelligence` additionally has `rules`; `notifications` additionally has `push`.
- **Controllers** validate input, call one service method and map the result. No business logic, no repository calls.
- **Services** own transactions (`@Transactional`), authorization checks, business rules and event publishing.
- **Pure business calculations** (match score, ranking, outfit rules, recurrence, step locking, What's Next priority) live in plain Java classes with no Spring or database dependencies.
- **Entities never leave the module** and are never returned from controllers.
- **Module boundaries** (ARCHITECTURE.md §4.3):
  - Use another module **only** through its public interfaces (API.md §9.1) or its events (API.md §9.2).
  - Never import another module's repositories, entities or internal classes.
  - No JPA relationships across modules; reference by ID.
  - `common` contains no business logic and depends on no business module.
- The ArchUnit test enforces these rules. **Never weaken or skip it** to make a build pass.

### 4.3 Frontend rules

- Organise by feature: `src/features/<feature>/{pages,components,api,schemas}` (ARCHITECTURE.md §5.1).
- A feature must not import another feature's internals. Shared UI → `design-system`; shared logic → `lib`.
- `design-system` contains no API calls and no business logic.
- Pages compose components; data fetching happens only through the feature's `api/` hooks (TanStack Query).
- Routes and paths follow PRD §10.2.

### 4.4 Where new things go

| New thing | Location |
|---|---|
| A reusable visual component from DESIGN.md §7 | `frontend/src/design-system/components/<Name>/` |
| A feature-specific component | `frontend/src/features/<feature>/components/` |
| A formatter (date, time, quantity) | `frontend/src/lib/format/` |
| A backend endpoint | `<module>/api/` controller for that resource |
| Business logic | `<module>/application/` service or a pure class in `<module>/domain/` |
| A query | `<module>/persistence/` repository |
| A cross-module reaction | A rule class in `intelligence/rules/`, listening to an event |
| An error code | `common/error/` catalogue (and API.md §5.4) |
| A migration | `backend/src/main/resources/db/migration/` |
| Seed data | `backend/src/main/resources/db/seed/` (or `db/demo/` for demo data only) |

---

## 5. Dependency Management

- **Default answer: no new dependency.** The approved stack is listed in ARCHITECTURE.md §2. Solve problems with the framework and libraries already present.
- Adding, removing or upgrading a major version of any dependency (Maven or npm) requires **explicit human approval** in the task. If you believe one is needed, stop and propose it with: the problem, why existing tools can't solve it, size, licence, maintenance status, and alternatives.
- Explicitly not allowed without an approved ADR: UI component libraries (MUI, Chakra, etc.), Tailwind, Redux or other global state libraries, Lombok, ORMs other than JPA/Hibernate, date libraries beyond the platform's `java.time` and the existing frontend formatter, HTTP client libraries beyond `fetch` and Spring's built-in clients, Redis, message brokers, AI SDKs.
- Use exact, pinned versions; commit lock files (`package-lock.json`); never edit lock files by hand.
- Use the Spring Boot dependency management versions; do not override them without reason.
- Never copy code from external sources with incompatible licences. Small snippets from official documentation are fine.
- Do not add scripts, tools or CI steps that download and run code from untrusted URLs.

---

## 6. Type Safety and Validation

### 6.1 Frontend (TypeScript)

- `strict` mode stays enabled. Never relax `tsconfig` settings.
- No `any`. Use `unknown` and narrow it. No `@ts-ignore`; `@ts-expect-error` only with a comment explaining why, and only in tests.
- No non-null assertions (`!`) except where the guarantee is obvious within the same few lines.
- **API types come from `src/api/generated/`** (generated from OpenAPI). Never hand-write duplicates of API types. If the generated type is wrong, fix the backend contract.
- Use discriminated unions and exhaustive `switch` checks for enums from the API (status values, notification types).
- Form input is validated with Zod schemas that mirror server rules (API.md §7). The server remains the authority.

### 6.2 Backend (Java)

- Use Java records for DTOs, events and value objects.
- Use enums for all enumerations in DATABASE.md §2.5; persist them as strings.
- Validate every request DTO with Bean Validation annotations matching API.md (lengths, ranges, required fields). Reject unknown JSON fields.
- Use `BigDecimal` for quantities (never `double`/`float`). Use `java.time` types: `Instant` for instants, `LocalDate`/`LocalTime` for user-chosen dates and times, `ZoneId` for the household timezone.
- Always use the injected `Clock`. Never call `Instant.now()`, `LocalDate.now()` or similar without it (ARCHITECTURE.md §4.6).
- Avoid `null` returns from public methods; return `Optional` for single lookups and empty collections for lists.

### 6.3 Database

- Every invariant in DATABASE.md §6.2 is a real database constraint. Never remove or loosen a constraint to make code work.

---

## 7. Error Handling

### 7.1 Backend

- Throw the typed exceptions from `common/error` (ARCHITECTURE.md §14.1). Each maps to one HTTP status and an error code from API.md §5.4.
- All errors are returned as Problem Details (API.md §5.2) by the global exception handler. Never build error responses by hand in controllers.
- Never return stack traces, SQL, class names, secrets or other users' data in an error.
- Never swallow exceptions silently. Either handle them meaningfully or let them propagate. If you catch, log with context (request ID, IDs involved; no personal data).
- Unique-constraint violations from idempotency keys mean "already done", not an error (ARCHITECTURE.md §14.1).
- **External service failures must not fail the main action** when the PRD says they degrade (API.md §14.2). Return the success response with `warnings`.
- **No external call inside a database transaction.**
- Cross-module actions (Cook this, cooked confirmation, Done shopping, undo) are all-or-nothing in one transaction.

### 7.2 Frontend

- Use the API client in `lib/apiClient.ts` for every request. Never call `fetch` directly from features.
- Map error `code` and `fieldErrors` to the messages in PRD §13 and DESIGN.md §10.3. Never display raw server messages for unknown errors.
- Every screen implements loading, empty, filtered-empty and error states with the design-system components (DESIGN.md §10).
- Optimistic updates must roll back on failure with an error toast.
- Each route has an error boundary.

### 7.3 Logging

- Use the existing logger configuration. Log levels: `INFO` business events, `WARN` handled problems, `ERROR` unexpected failures.
- **Never log**: passwords, tokens, cookies, `Authorization` headers, reset links, FCM tokens, request bodies containing personal data, or full emails (mask them).
- Include the request ID in logs (the filter already does this; don't bypass it).

---

## 8. Security and Secrets

### 8.1 Secrets

- **Never** put a secret, credential, API key, token, private key, password or real connection string in code, tests, fixtures, comments, documentation, commit messages, logs or the frontend.
- Secrets come only from environment variables (API.md §13.1). Add new variable **names** to `.env.example` with fake values and to API.md §13 (with approval).
- Only the public values in API.md §13.2 may have a `VITE_` prefix. Never create a `VITE_` variable for anything secret.
- Never commit `.env`, Firebase service account files, database dumps or any file containing real user data.
- If you find a secret already committed, stop, do not copy it anywhere, and report it to the maintainer so it can be rotated.
- Test and demo data use fictional names and `@example.com` emails only.

### 8.2 Authentication and authorization

- Use the existing security configuration and `HouseholdContext`. Never write a second auth mechanism.
- **Every non-public endpoint requires authentication.** New endpoints are secure by default. Only the PUBLIC endpoints in API.md §8 are open.
- **Household and user IDs come from `HouseholdContext`, never from request bodies, paths or query parameters.**
- Enforce every permission in PRD §6.2 / API.md §4.3 in the service layer through the module's `Policy` class, even if the UI hides the action.
- Resources outside the user's scope return `404`, not `403` (API.md §4.1).
- Access tokens stay in memory on the frontend. Never store tokens in `localStorage`, `sessionStorage` or non-httpOnly cookies.
- Do not change token lifetimes, cookie attributes, password hashing, lockout rules or CORS/CSRF settings without approval.

### 8.3 Input and output safety

- Validate all input on the server (types, lengths, ranges, enums).
- Never render user-provided content as raw HTML. No `dangerouslySetInnerHTML`.
- Never build SQL by string concatenation. Use parameter binding only.
- Uploaded files: enforce size and check the real content type on the server (API.md §8.9).
- Notification links and redirects must be internal paths starting with `/`.
- Never put personal data (emails, tokens) in URLs or query strings.

---

## 9. Database and API Access

### 9.1 Database access

- **Every query on household-owned data includes `household_id` from `HouseholdContext`.** Repository methods take the scope as a parameter (e.g. find by ID **and** household ID). Finding household data by ID alone is forbidden (DATABASE.md §8.3).
- Private data (tasks, wardrobe, favourites, notifications) is also filtered by `user_id`.
- Use Spring Data derived queries and JPQL. Native SQL only where DATABASE.md or ARCHITECTURE.md allows it, kept in the repository.
- Avoid N+1 queries: use fetch joins or projections for lists. Check the SQL log in `dev`.
- Paginate lists that API.md marks as paginated.
- Pantry quantity changes are **deltas** applied under a row lock, and every change writes a `pantry_log` row in the same transaction (DATABASE.md §6.3).
- Rule-created records always set `source_key`; notifications always set `dedupe_key`.
- `open-in-view` stays disabled.

### 9.2 Migrations

- Schema changes **only** through new Flyway migrations, following DATABASE.md §11 (naming per the approved DB3 decision).
- **Never edit a migration that has been merged to `main`.** Fix forward with a new migration.
- Migrations must be backward-compatible with the previous release (add before use, remove later).
- Each migration is one logical change and must match DATABASE.md. If DATABASE.md doesn't describe the change, update it first (with approval).
- Seed data is idempotent (insert-or-update by seed key) and never deletes rows. Demo data goes only in `db/demo/`.
- Never run destructive operations (`DROP`, `TRUNCATE`, mass `DELETE`) against any shared database.

### 9.3 API changes

- Endpoints, schemas, status codes and error codes must match API.md exactly.
- Follow API.md conventions: `/api/v1`, camelCase JSON, UPPER_SNAKE enums, ISO dates, Problem Details errors, `version` for optimistic locking, `Idempotency-Key` where marked IK, `ActionResult` where marked AR.
- Breaking changes (removing or renaming fields, changing types or meanings) are not allowed in `v1`. Additive changes need API.md updated in the same change.
- After any backend contract change, regenerate the frontend types and fix all resulting type errors.
- Never add an endpoint "for convenience" that the documents don't define.

### 9.4 External services

- Call external services only through their port interfaces (ARCHITECTURE.md §11.1), with the timeouts, retries and fallbacks in API.md §10.
- Use the fake adapters in `dev` and `test`. Tests never call real external services.

---

## 10. Component and Pattern Reuse (Frontend and Backend)

### 10.1 UI reuse

- Build UI **only** from the design-system components and tokens defined in DESIGN.md §7 and §3–5.
- No raw hex colours, pixel sizes or spacing values in feature code. Use the CSS variables from `tokens.css`.
- If a component in DESIGN.md §7 doesn't exist yet, create it in `design-system` (generic, no business logic, fully accessible) so others can reuse it. Do not build a one-off inside a feature.
- If you need a pattern that DESIGN.md doesn't define, stop and propose adding it to DESIGN.md first (DESIGN.md opening note).
- Use one icon set (Lucide), the icon meanings in DESIGN.md §6.2, and the copy and terminology rules in DESIGN.md §14.
- Accessibility (DESIGN.md §13) is part of "done": labels, focus states, keyboard support, 44 × 44 px targets, reduced motion.

### 10.2 Backend reuse

- Reuse the existing base classes, error types, policy pattern, event publishing, `ActionBatchRecorder`, test builders and Testcontainers base class.
- New rules follow the existing rule class structure (ARCHITECTURE.md §4.4): event type, enabled check, idempotency key, action, execution log.
- Match the style of the surrounding code even if you would personally write it differently.

---

## 11. Testing

### 11.1 What to test

| Change | Required tests |
|---|---|
| Pure business logic (ranking, match score, outfits, recurrence, step locking, What's Next, briefing) | Unit tests covering normal, boundary and edge cases |
| Intelligence rule (R1–R11) | Unit test of the rule + integration test of the full flow, including idempotency (run twice → no duplicates) |
| Endpoint | Integration test: success, validation failure, unauthenticated (`401`), wrong role (`403`), **other household's resource (`404`)** |
| Cross-module action (Cook this, cooked confirmation, Done shopping, undo) | Integration test proving all-or-nothing behaviour and the `linkedChanges` response |
| Scheduled job | Integration test with a fixed clock, including "runs twice" |
| Migration | Applies on an empty database and on the previous schema (CI) |
| Design-system component | Component test: states, keyboard interaction, accessible name |
| Feature screen | Component test with MSW: loading, empty, error and success states |
| User journey affected (J1–J8) | Update the Playwright test for that journey |
| Bug fix | A test that fails before the fix and passes after |

### 11.2 Testing rules

- Coverage target: ≥ 60% of backend `application` and `domain` packages (NFR-MAIN-01). Never reduce it.
- Test names describe behaviour and reference the requirement: e.g. "deducts from earliest-expiring batch first (FR-PAN-07)".
- Tests create their own data with the existing builders. Never depend on seed or demo data contents.
- Use the fixed clock for anything time-based. No `sleep` in tests.
- Tests never call real external services or use real credentials.
- **Never delete, skip, disable or weaken a test to make the build pass.** If a test seems wrong, explain why and ask.
- Don't mock what you own across a whole flow. Integration tests use the real database (Testcontainers) and real module wiring.
- Keep tests deterministic and independent of execution order.

---

## 12. Documentation

### 12.1 Keep documents in sync

Update the relevant document **in the same change** when you:

| You changed | Update |
|---|---|
| An endpoint, schema, error code, rate limit or environment variable | `API.md` (and `.env.example` for variables) |
| A table, column, constraint, index or retention rule | `DATABASE.md` |
| Module structure, layering, infrastructure or a cross-cutting pattern | `ARCHITECTURE.md` |
| A component, token, state or interaction pattern | `DESIGN.md` |
| Product behaviour | Don't. Product behaviour changes require the maintainer to update `PRD.md` first |
| How to run, build or test the project | `README.md` |

Document changes that alter behaviour, contracts or schema need human approval, like code.

### 12.2 Decisions

- When a maintainer resolves a `[… DECISION NEEDED]` item, record it as a short ADR in `docs/adr/` (`NNNN-short-title.md`: context, decision, consequences) and update the source document to reference it.

### 12.3 In code

- Each module's public interfaces have brief doc comments.
- Non-obvious business rules get a one-line comment with the requirement ID.
- Keep the OpenAPI annotations accurate: summaries, error responses and examples without real data.

---

## 13. Git and Change Discipline

### 13.1 Scope

- **One task, one focused change.** Do not mix features, refactors, dependency updates and formatting.
- **No unrelated changes**: no renaming, reformatting, reordering imports, "tidying" or fixing unrelated warnings in files you touch for other reasons. If you spot a problem outside your task, mention it in your summary instead of fixing it.
- **No large rewrites.** Prefer the smallest change that fully solves the task. Rewriting a working file or module requires approval.
- **Do not delete files or code you don't understand.** Investigate first, then ask.
- Generated files (`api/generated/`, build output, `static/` React build) are never edited by hand. Only regenerated files from intended contract changes may appear in a diff.

### 13.2 Branches and commits

- Never commit directly to `main`. Work on `feature/<module>-<short-description>` (or `fix/…`).
- Make small, logical commits that each build and pass tests.
- Commit message format:
  - First line ≤ 72 characters, imperative mood, starting with the requirement ID where one applies: `FR-PAN-07: deduct earliest-expiring batch first`.
  - A blank line, then a body explaining **why** (and anything a reviewer should know).
- Never commit secrets, `.env` files, credentials, database dumps, large binaries or personal data.
- Never rewrite published history (`push --force` on shared branches) unless a maintainer asks.
- Only commit or push when the task asks you to.

### 13.3 Pull requests

- Every pull request must pass CI and receive one human review (NFR-MAIN-04).
- Description: what changed, why, requirement IDs, how it was tested, screenshots for UI changes (360 px and desktop), document updates, and any assumptions or follow-ups.
- UI pull requests include the completed DESIGN.md §17 checklist.

### 13.4 Self-review before finishing

Review your own diff and confirm:

- [ ] Every changed line is needed for the task
- [ ] No unrelated formatting, renames or refactors
- [ ] No secrets, personal data or debug output (`console.log`, `System.out`, temporary logs)
- [ ] No new dependencies (or explicit approval given)
- [ ] Household/user scoping and authorization on every new data access
- [ ] Errors use existing types and codes; states handled in the UI
- [ ] Tests added/updated and all checks in Section 2.5 run and passing
- [ ] Relevant documents updated
- [ ] Naming and structure match existing patterns

### 13.5 Final summary

End every task with a short summary containing:

1. **What changed** and why, with requirement IDs.
2. **Files touched** (grouped by module).
3. **Tests** added or updated, and which checks you ran with their results. Say clearly if any check could not be run.
4. **Documents updated.**
5. **Assumptions and open questions**, including any blocking `[… DECISION NEEDED]` items.
6. **Out-of-scope issues noticed** but not fixed.
7. **Ownership:** the person you worked for, the required reviewers (TEAM.md §6), and any changes needed in other owners' modules.

---

## 14. Quick Reference: Things You Must Never Do

- Commit or log a secret, token, password or real personal data.
- Put a secret in a `VITE_` variable or anywhere in frontend code.
- Accept a `householdId` or `userId` from the client to decide data access.
- Query household data without the household ID.
- Return a JPA entity from a controller.
- Call another module's repository or entity.
- Make an external call inside a database transaction.
- Edit a merged migration, or remove a database constraint to make code pass.
- Add a dependency, endpoint, table, screen or environment variable not defined in the documents without approval.
- Resolve a `[… DECISION NEEDED]` item yourself.
- Use raw colours, spacing or one-off components instead of the design system.
- Use `any`, `@ts-ignore`, `double` for quantities, or the system clock directly.
- Skip, delete or weaken tests to get a green build.
- Make unrelated changes, mass reformatting or large rewrites.
- Edit another team member's module, a shared file or the API contract without that owner's approval.
- Claim something was tested when it wasn't.
