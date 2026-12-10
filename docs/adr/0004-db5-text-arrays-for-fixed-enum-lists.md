# ADR 0004 — DB5: `text[]` columns for fixed enum lists

- **Status:** Accepted by the decision owner (Person 3), 10 December 2026.
- **Decides:** DATABASE.md §14 DB5 (refines ARCHITECTURE.md §8.1)

## Decision

Option **A**: small, fixed enum lists (recipe meal types, recipe and template steps, clothing occasions and seasons, disabled rules and notification types, preferred cuisines) are stored as `text[]` with a check constraint that the array is a non-empty subset of the allowed values where required. Anything that refers to another entity uses a real foreign key or join table.

## Consequences

- 4–6 fewer join tables. Filtering on these columns happens in application memory over small sets.
- A subset check is written as `col <@ ARRAY[...]::text[]`.
