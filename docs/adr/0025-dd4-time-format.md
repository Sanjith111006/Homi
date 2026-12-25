# ADR 0025 — DD4: Times are shown in 12-hour format

- **Status:** Accepted by the decision owner (Person 1), 25 December 2026. To be confirmed at the next weekly sync (still to consult: Person 2).
- **Decides:** DESIGN.md §16 DD4 (referenced in §14.4)

## Context

Options: A) 12-hour · B) 24-hour · C) user setting. Recommendation: **A**, which is more common in everyday use in India.

## Decision

Option **A**: "8:00 PM". The API keeps sending and receiving 24-hour `HH:mm` (API.md §2.2), and only the frontend
formats.

## Consequences

- All formatting goes through `frontend/src/lib/format` (`formatTime`), so option B is a one-function change.
- Option C needs a new `Me` field and endpoint change from Person 2, plus a Settings control.
- Text built by the backend must also use 12-hour times. What's Next and linked changes already do. `TaskReminders` and
  `ChoreReminders` still write `HH:mm`; Person 2 needs to change them.
