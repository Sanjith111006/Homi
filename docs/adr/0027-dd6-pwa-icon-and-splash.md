# ADR 0027 — DD6: App icon is an "H" on curry-leaf green

- **Status:** Accepted by the decision owner (Person 1), 25 December 2026. To be confirmed at the next weekly sync (consulted: —).
- **Decides:** DESIGN.md §16 DD6 (depends on D6, ADR 0021)

## Context

Options: A) wordmark "H" on curry-leaf green · B) commission a simple logo. Recommendation: **A** for the MVP.

## Decision

Option **A**. A white "H" on `#2E6A4F`, rounded for the standard icon and full-bleed for the maskable one.

## Consequences

- Files: `frontend/public/icons/icon.svg`, `icon-maskable.svg`, and PNGs rendered from them (`icon-192.png`,
  `icon-512.png`, `icon-maskable-512.png`, `apple-touch-icon.png`).
- Android builds the splash screen from the manifest name, `background_color` (`#FAF7F2`) and icon. No separate
  splash images are needed. iOS shows the background colour while starting.
- A commissioned logo later replaces only the two SVGs, after which the PNGs are re-rendered.
