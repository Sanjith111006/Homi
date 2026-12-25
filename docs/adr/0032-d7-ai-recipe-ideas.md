# ADR 0032 — D7: AI recipe ideas in Find a recipe

- **Status:** Accepted at the maintainer's request, 25 December 2026. To be confirmed at the next weekly sync.
- **Decides:** part of PRD §14 D7. Natural-language pantry input stays post-MVP.

## Decision

Find a recipe can ask Claude for new recipes that suit the household's pantry, diet, meal and wish. It is optional: HOMI works fully without it.

- `POST /recipes/ideas` returns ideas and saves nothing. The user saves one through the normal `POST /recipes`.
- The household's own recipes come first. HOMI asks for ideas by itself only when the household has none of its own.
- The API is called with Spring's `RestClient`, so there is no new dependency. The port is `RecipeIdeaGenerator`; tests use a fake.
- `AI_ENABLED`, `AI_API_KEY` and `AI_MODEL` configure it. It is off by default.

## Consequences

- Each request costs money. The limit is 20 a day per user, and an identical request is cached in the browser.
- Ingredient names, stock state, diet, favourite cuisines and the typed wish go to the provider. Names, emails and IDs do not.
- The default model, Claude Opus 5.6, requires 30-day data retention at the provider. Set `AI_MODEL` to use another.
- Answers are checked on the server (schema, limits, units, diet), but AI can still be wrong. The idea sheet asks people to check for allergies.
