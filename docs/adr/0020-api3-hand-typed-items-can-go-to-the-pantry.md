# ADR 0020 — API3: Hand-typed shopping items can be added to the pantry

- **Status:** Accepted by the decision owner (Person 3), 24 December 2026. Confirmed by the team, 25 December 2026 (consulted: Person 1).
- **Decides:** API.md §15 API3

## Decision

Option **B**: on Done shopping, the user can choose to add an item they typed in by hand to the pantry. If they do not, it is only removed from the list, as before.

- `POST /shopping/complete` items take two optional fields for these items: `addToPantry` (default `false`) and `category` (default `OTHER`).
- With `addToPantry: true`, `quantity` is required. An ingredient with that name is reused, ignoring case; otherwise a custom ingredient is created with the quantity's unit as its canonical unit.
- Everything happens in the one Done shopping transaction, and undo takes the stock out again. The custom ingredient stays, so it can be searched next time.

## Consequences

- The change is additive: clients that do not send the new fields behave as before.
- The Restock sheet (S23, Person 1) needs the choice in its UI before users can use this.
