# ADR draft — DD4: Times are shown in 12-hour format

- **Status:** Draft, not decided. Decision owner: Person 1. Consulted: Person 2.
- **Decides:** DESIGN.md §16 DD4 (referenced in §14.4)

## Context

Options: A) 12-hour · B) 24-hour · C) user setting. Recommendation: **A**, which is more common in everyday use in India.

## Proposed decision

Option **A**: "8:00 PM". The API keeps sending and receiving 24-hour `HH:mm` (API.md §2.2), and only the frontend
formats.

## Consequences

- All formatting goes through `frontend/src/lib/format` (`formatTime`), so option B is a one-function change.
- Option C needs a new `Me` field and endpoint change from Person 2, plus a Settings control.
- Push and email text built by the backend must also use 12-hour times. Person 2 should confirm.
