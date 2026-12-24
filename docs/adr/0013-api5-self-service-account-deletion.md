# ADR 0013 — API5: Users can delete their own account

- **Status:** Accepted by the decision owner (Person 2), 24 December 2026. To be confirmed at the next weekly sync (consulted: Person 3).
- **Decides:** API.md §15 API5

## Decision

Option **A**: `DELETE /me` is in the MVP and needs the user's password.

## Consequences

- An Owner with other members gets `409 OWNER_MUST_TRANSFER`. A sole member's household is deleted with the account.
- Personal data is deleted; shared household data stays and shows "Former member" (DATABASE.md §5.1, DR-03). Clothing photos are deleted after commit.
- Limited to 5 attempts per hour per user, because the request contains the password.
