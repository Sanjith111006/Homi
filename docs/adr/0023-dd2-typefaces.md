# ADR 0023 — DD2: Fraunces for display, DM Sans for everything else

- **Status:** Accepted by the decision owner (Person 1), 25 December 2026. To be confirmed at the next weekly sync (consulted: —).
- **Decides:** DESIGN.md §16 DD2 (referenced in §4.1)

## Context

Options: A) Fraunces + DM Sans · B) DM Sans only · C) system fonts only (fastest load). Recommendation: **A**, or B
if the team finds the serif too decorative. Both fonts are free (Open Font License).

## Decision

Option **A**. Fraunces only for display and page titles, DM Sans for body and UI text.

## Consequences

- Fonts load from Google Fonts with `display=swap` (`frontend/index.html`), so text shows at once in the fallback
  font. Self-hosting the two files would remove the third-party request; that is a later performance task.
- Option B or C is a one-line change to the font tokens and the `<link>` in `index.html`.
