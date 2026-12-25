# ADR 0024 — DD3: Lucide is the only icon set

- **Status:** Accepted by the decision owner (Person 1), 25 December 2026. To be confirmed at the next weekly sync (consulted: —).
- **Decides:** DESIGN.md §16 DD3 (referenced in §6.1)

## Context

Options: A) Lucide · B) Phosphor · C) Material Symbols. Recommendation: **A**.

## Decision

Option **A**, through `lucide-react`. Outline style, stroke 1.75, 20 px by default (DESIGN §6.1). Icons are imported
one by one, so only the icons used are bundled.

## Consequences

- Every icon in the frontend is Lucide; icon-only buttons always carry an accessible label (`IconButton`).
- Switching sets means replacing every icon import, roughly one day.
