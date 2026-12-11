# ADR 0008 — AD7: Linked changes can be undone for 30 minutes

- **Status:** Accepted by the decision owner (Person 4), 11 December 2026. To be confirmed at the next weekly sync (consulted: team).
- **Decides:** ARCHITECTURE.md §17 AD7

## Decision

Option **A**: an action batch can be undone for **30 minutes** after it was created (`action_batches.undo_expires_at = created_at + 30 min`), from the toast or later from the item's menu.

## Consequences

- `POST /action-batches/{id}/undo` returns `409 UNDO_EXPIRED` after 30 minutes or when the batch was already undone (API.md §8.11).
- Only the user who triggered the action or an Owner may undo (`403 FORBIDDEN_ACTION` otherwise).
- Every change in a batch is checked before any is reversed; a change that can no longer be reversed safely gives `409 UNDO_CONFLICT` and nothing is undone.
- The constant lives in `intelligence.domain.ActionBatch.UNDO_WINDOW`.
