# ADR 0014 — API6: A rotated refresh token works for 10 more seconds

- **Status:** Accepted by the decision owner (Person 2), 24 December 2026. Confirmed by the team, 25 December 2026 (consulted: Person 1).
- **Decides:** API.md §15 API6

## Decision

Option **A**: a refresh token presented again within **10 seconds** of its rotation returns the same new refresh token, so tabs that refresh at the same time do not log the user out. After that, reuse revokes the whole session (theft detection).

## Consequences

- Each rotated token is derived from the previous one with HMAC-SHA256 and the server's `JWT_SECRET`. The server can return the same token again while still storing only hashes, and an old token alone does not reveal the new one.
- Changing `JWT_SECRET` during the 10 seconds makes the second tab log in again.
- A token stolen and used within those 10 seconds is not detected at that moment; it is detected at the next reuse.
