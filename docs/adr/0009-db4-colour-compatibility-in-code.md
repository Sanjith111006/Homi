# ADR 0009 — DB4: The colour compatibility table is an application constant

- **Status:** Accepted by the decision owner (Person 4), 11 December 2026. To be confirmed at the next weekly sync (consulted: team).
- **Decides:** DATABASE.md §9 DB4

## Decision

Option **A**: the colour compatibility table of FR-WARD-04 is kept in code, in `wardrobe.domain.ColourCompatibility`, not in a seeded table.

- Neutrals (black, white, grey, navy, beige) go with every colour: score 100.
- Listed good pairs score 90, any other pair 70, the same colour twice 60.
- Listed clashing pairs score 0 and are never combined.
- An outfit scores as its weakest pair.

## Consequences

- No migration and no reference data to seed; the table is unit tested (`ColourCompatibilityTest`).
- Changing the table needs a code change and a release. Users never edit it, so this is acceptable.
