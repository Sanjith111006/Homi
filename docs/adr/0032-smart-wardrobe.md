# ADR 0032 — Smart wardrobe: automatic tags, live weather and the travel backpack

- **Status:** Proposed, 25 December 2026. Built at the product owner's request; the team has not confirmed it yet.
- **Decides:** PRD D4 (now option A), API.md §15 API4 (a third option), and an exception to ARCHITECTURE.md §12.1 "no AI in the MVP"

## Decision

**Adding clothes.** The user gives a photo, the category and, for tops, outerwear and accessories, the type. The server works out colour, pattern, occasions, seasons, warmth and rain-readiness (`POST /wardrobe/items/from-photo`), in this order:

1. With `AI_ENABLED=true` and `AI_API_KEY`, the photo goes to the Claude Messages API behind the `GarmentAnalyzer` port. The answer must match a fixed JSON schema and is checked again before use.
2. Without a key, or when that call fails, `PhotoTagger` measures colour and pattern from the pixels and infers the rest from the type, or from the category and colour. These items get `needsReview: true`, shown as "Check tags".

The user can correct every tag. Correcting or saving an item clears `needsReview`.

**Types.** `ClothingType` says what a piece is within its category, such as a crop top or earrings. The category still decides the outfit's structure, so the types add no new outfit rules. Kurta and kurti sets are a category of their own (`KURTA_SET`) that works like a dress. Shoes stay a category, not an accessory type, because every outfit needs them. An outfit can have up to 3 accessories of different kinds, so it has 2–7 pieces.

**Outfit options.** `Stylist` (plain Java) scores each valid outfit on weather, colour, occasion, freshness and the user's request, and returns up to 3 varied options with pros and at least one con. When strict FR-WARD-04 outfits are fewer than 3, it tops up with recently worn clothes, then with outfits that borrow one piece from a related occasion; the cons say so. Typed requests are read with word lists (`StyleRequestParser`) and never leave the server.

**Weather.** Open-Meteo, without a key. The city belongs to each user (`weather_cities`), not the household as API4 proposed: `PATCH /household` is Owner-only, and members of one home can be in different cities. Beyond the 14-day forecast, trips use the same dates of last year, marked `TYPICAL`.

**Travel.** A trip stores its city, dates, bag, occasion per day and ticked items. The outfits and packing list are worked out on every read, so they follow the forecast and the wardrobe.

## Consequences

- Photos leave HOMI for Anthropic only while AI is enabled. They are re-encoded first, which removes location and camera data. Only the photo, category and type are sent. The privacy notice must say this before AI is switched on for real users.
- The default model, Claude Opus 5.6, needs 30-day data retention at Anthropic. Set `AI_MODEL` to use another one.
- Without a key, fabric, gym wear and waterproofing cannot be recognised; the user sets those.
- A failed weather or AI call never blocks saving clothes or getting outfits (INT-04). No external call runs inside a database transaction.
- `GET /outfits/suggestions` and the Morning Briefing keep the earlier engine and do not use the weather yet.
