# ADR 0022 — DD1: No dark mode in the MVP; tokens stay theme-ready

- **Status:** Accepted by the decision owner (Person 1), 25 December 2026. To be confirmed at the next weekly sync (consulted: —).
- **Decides:** DESIGN.md §16 DD1 (referenced in §3.6)

## Context

Options: A) not in MVP, tokens ready · B) build for MVP. Recommendation: **A**.

## Decision

Option **A**. Ship the light theme only. Every colour in components comes from a CSS variable in
`design-system/tokens.css`, so a dark theme later means one extra token block (`[data-theme="dark"]`).

## Consequences

- The frontend follows this. No component CSS uses a raw hex value: the last five, on the toast and the landing
  page phone frame, were moved into tokens. Clothing swatch colours in `features/wardrobe/components/colours.ts`
  are data, not theme, and stay literal.
- Option B would add a dark token set, a theme setting and contrast checks for both themes: roughly 2–3 days.
