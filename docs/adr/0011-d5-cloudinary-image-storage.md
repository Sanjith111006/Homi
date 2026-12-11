# ADR 0011 — D5: Clothing photos are stored in Cloudinary

- **Status:** Accepted by the decision owner (Person 4), 11 December 2026. To be confirmed at the next weekly sync (consulted: team).
- **Decides:** PRD §14 D5

## Decision

Option **A**: Cloudinary free tier, configured by `CLOUDINARY_URL`.

- The backend calls Cloudinary's signed REST API with Spring's `RestClient`; no SDK is added.
- Photos are stored under `homi/<householdId>/wardrobe`, limited to 1600 px, and delivered at 800 px (300 px thumbnails) with automatic format and quality.
- Upload: 15 s timeout, 1 retry. Delete: 5 s timeout, 2 retries. After 5 failures in a row, calls are skipped for 60 s.

## Consequences

- `demo` and `prod` refuse to start without `CLOUDINARY_URL`. In `dev` and tests, photos are written to a local folder and served under `/dev-images/`.
- A failed upload never loses the item: the API returns the unchanged item with the warning `IMAGE_UPLOAD_FAILED` (PRD INT-02).
- Photos are deleted from Cloudinary only after the database change commits; a failed delete leaves a harmless orphan and is logged.
