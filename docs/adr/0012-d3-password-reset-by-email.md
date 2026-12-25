# ADR 0012 — D3: Password reset by email is in the MVP

- **Status:** Accepted by the decision owner (Person 2), 24 December 2026. Confirmed by the team, 25 December 2026 (consulted: Person 3).
- **Decides:** PRD §14 D3

## Decision

Option **A**: users can reset a forgotten password through a link sent by email over SMTP.

## Consequences

- `POST /auth/password-reset/request` always answers `202` with the same message; `POST /auth/password-reset/confirm` sets the password and ends every session (API.md §8.1).
- Links are single use and valid for 30 minutes. Only a SHA-256 hash is stored, in `password_reset_tokens`.
- Adds the dependency `spring-boot-starter-mail` (version managed by Spring Boot).
- `MAIL_ENABLED` is `false` by default. Until SMTP settings are provided, requests are accepted but no email is sent, so the app starts without a mail provider.
- The frontend needs a "Forgot password?" link and the `/reset-password` page (Person 1).
