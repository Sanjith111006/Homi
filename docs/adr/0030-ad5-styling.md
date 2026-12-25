# ADR 0030 — AD5: CSS Modules with CSS custom properties for styling

- **Status:** Accepted by the decision owner (Person 1), 25 December 2026. To be confirmed at the next weekly sync (consulted: —).
- **Decides:** ARCHITECTURE.md §17 AD5 (referenced in §2.2)

## Context

Options: A) CSS Modules + CSS variables · B) Tailwind CSS with the DESIGN tokens in its config.
Recommendation: **A**: there's no extra tool to learn, and the tokens map one to one onto CSS variables.

## Decision

Option **A**. DESIGN tokens live in `design-system/tokens.css` as custom properties; each component has a
`*.module.css`. Tailwind is not allowed without an approved ADR (AGENTS.md).

## Consequences

- The frontend uses this throughout, with no styling dependency beyond Vite's built-in CSS Modules.
- Moving to B would mean rewriting every component's styles: roughly a week, with no user-visible gain.
