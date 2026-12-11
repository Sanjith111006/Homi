# ADR 0010 — D1: Simulated Smart Home is in the MVP

- **Status:** Accepted by the decision owner (Person 4), 11 December 2026. To be confirmed at the next weekly sync (consulted: team).
- **Decides:** PRD §14 D1

## Decision

Option **A**: module M9 Smart Home (simulated) is in the MVP as P1: virtual devices with on/off state, an activity log and weekly schedules (API.md §8.10). No real hardware is contacted.

## Consequences

- Backend module `devices` and screens S28–S29 are built. Every device is returned with `simulated: true`.
- Schedules are applied every minute by `DeviceScheduleRunner`; due rows are claimed with `FOR UPDATE SKIP LOCKED`, so a run never applies a schedule twice.
- It remains the first feature to cut if the team falls behind.
