# ADR 0033 — Food photos ship with the app

- **Status:** Accepted at the maintainer's request, 25 December 2026. To be confirmed at the next weekly sync.
- **Changes:** ADR 0007 ("images are not seeded") and DESIGN.md §6.3 ("never a stock photo").

## Decision

HOMI ships photos of common ingredients and dishes as small WebP files in `frontend/public/food`. The frontend finds them by name (`src/lib/food/photos.ts`), so custom items and AI ideas get one too. A photo the household uploads always wins.

## Consequences

- No database change, no Cloudinary use, no new CSP host and no requests to other sites while the app runs.
- Sources are Wikimedia Commons, Flickr (openly licensed photos only) and TheMealDB. Every photo is credited in `public/food/credits.html`, linked from Settings. Keep that page complete when a photo is added: most Commons licences require it.
- TheMealDB asks for a paid plan before its images are used in an app published in an app store. HOMI is a web app (ADR 0021); check this before publishing it in a store.
- Items without a good photo keep the category icon. Add one by placing `{slug}.webp` in the folder and its slug in `photoManifest.ts`; a test checks that both exist.
