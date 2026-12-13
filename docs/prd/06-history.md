# PRD: History

**Status:** Draft · **Source:** Spec section 6 · See [00-overview.md](00-overview.md)

## 1. Overview

**Problem Statement:** A single latest location cannot answer where a partner has been during the day, and old locations should not be kept forever.
**Proposed Solution:** Keep a trail of recent movements for a limited, configurable time, with a way to back it up before it is deleted.
**Success metric trace:** none defined.

## 2. User Stories & Acceptance Criteria

**US1 — See where my partner has been**
As a partner, I want to see my partner's recent trail, so that I understand their day.

- [ ] A trail of recent movements can be viewed.
- [ ] History older than the retention limit is deleted.
- [ ] Every point that is sent is kept, with no simplification (resolved 2026-12-09, Decision #39).

**US1b — See today's visits**
As a partner, I want a short list of the saved places my partner visited today, so that I can read the day at a glance (resolved 2026-12-10).

- [ ] A "Today" timeline lists visits to saved places with start and end time; an open visit is marked as ongoing.
- [ ] A visit needs at least two consecutive points inside the same place (spec Decision #8).
- [ ] Visits are computed on request from stored points, with no extra table, so they follow the retention setting.

**US2 — Choose how long data is kept**
As a partner, I want to choose how long history is kept, so that data does not stay longer than we want.

- [ ] The retention default is 30 days (spec Decision #4).
- [ ] The maximum is 6 months (resolved 2026-12-08, spec Decision #15).
- [ ] There is one retention setting for both partners (resolved 2026-12-08, spec Decision #16).

**US3 — Back up before data is deleted**
As a partner, I want a way to back up the history and a reminder to do so, so that I do not lose data I want to keep.

- [ ] History can be exported as a backup (resolved 2026-12-08, spec Decision #15).
- [ ] The app reminds the user to back up monthly (resolved 2026-12-09, Decision #29).
- [ ] The backup is a GPX file (resolved 2026-12-09, Decision #29).

## 3. Functional Requirements

**Must-have (P0):** F1 store points; F2 view trail; F3 delete data past retention; F4 retention setting (default 30 days, max 6 months).
**Should-have (P1):** F5 export; F6 backup reminder.

## 4. Non-Functional Requirements

- Stored data is limited in time and sent over a secure connection (spec Decision #9).
- Storage size is small at this scale (two users).

## 5. Dependencies

Depends on [01](01-pairing-and-account.md) and [02](02-location-and-map.md). Pause in [08](08-privacy-controls.md) leaves a gap in the trail.

- Proposed, not scheduled (spec Decision #53): a thin trail of today's points only, not a second-by-second track.

## 6. Open Questions

None — answered by the owner (resolved 2026-12-09).

## Assumptions and gaps

- None.

- 2026-12-10 (mockup 3.2 alignment): History shows one trail for the selected period with a legend, instead of separate trails. See revision-log.
