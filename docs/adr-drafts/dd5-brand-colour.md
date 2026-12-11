# ADR draft — DD5: Brand colour is curry-leaf green #2E6A4F

- **Status:** Draft, not decided. Decision owner: Person 1. Consulted: team.
- **Decides:** DESIGN.md §16 DD5 (referenced in §3.2)

## Context

Options: A) curry-leaf green `#2E6A4F` · B) an alternative to be proposed. Recommendation: **A**.

## Proposed decision

Option **A**. `--color-primary: #2E6A4F` on the warm off-white canvas. White text on it is 6.4:1 (WCAG AA for
body text).

## Consequences

- Used in tokens, `manifest.webmanifest` (`theme_color`), `index.html` and the app icons.
- Changing it means editing the primary tokens, re-rendering the icons and rechecking contrast. The automated
  axe sweep (`e2e/screens`) catches contrast failures.
