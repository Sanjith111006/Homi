# ADR 0028 — DD7: No emoji in UI copy

- **Status:** Accepted by the decision owner (Person 1), 25 December 2026. To be confirmed at the next weekly sync (still to consult: team).
- **Decides:** DESIGN.md §16 DD7

## Context

Options: A) none in the UI, as DESIGN.md does · B) allow emoji in empty states, as the PRD copy does.
Recommendation: **A**, and update the PRD copy to match.

## Decision

Option **A**. Empty states use a Lucide icon in a circle instead of an emoji (DESIGN §10.2).

## Consequences

- The frontend has no emoji in UI text.
- PRD §13.2 empty-state lines with emoji (for example "You're all caught up 🎉") need the emoji removed by the PRD owner.
- Screen readers read emoji names aloud ("broom"), which is one reason for A.
