# PRD: Named Places & Alerts

**Status:** Draft · **Source:** Spec section 4 · See [00-overview.md](00-overview.md)

## 1. Overview

**Problem Statement:** Partners want to know when the other arrives somewhere or leaves it without watching the map all day.
**Proposed Solution:** The couple keeps one shared list of named places; arriving at or leaving a place notifies the other partner.
**Success metric trace:** none defined.

## 2. User Stories & Acceptance Criteria

**US1 — Mark a place**
As a partner, I want to mark places such as home, office, or campus, so that arrive and leave alerts can work.

- [ ] A place has a name and a location with an area around it.
- [ ] There is one shared list of places for both partners (resolved 2026-12-08, spec Decision #12).
- [ ] Either partner can add, edit, or remove a place (resolved 2026-12-08).
- [ ] A place has an area of 150 m by default, adjustable per place (resolved 2026-12-09, Decision #26). Quick choices are 50, 75, 100, 150, 200 and 300 m; a number can also be typed (50 to 2000 m) with a note that small areas can give false alerts (owner-directed 2026-12-11).
- [ ] A place can have an optional icon from a fixed list, shown icon-only (a few common ones plus "Show all"; no Home/Work/Cafe/Other labels, name not auto-filled). The icon appears in the list, the place card and the map pin (owner-decided 2026-12-11, Decision #58).
- [ ] Area circles are hidden on the map by default and shown with a toggle; the list and card show the area and creator as small icons (owner-decided 2026-12-11).

**US2 — Be told when my partner arrives or leaves**
As a partner, I want a notification when my partner arrives at or leaves a place, so that I know without checking the map.

- [ ] Arriving at a marked place sends a notification to the other partner.
- [ ] Leaving a marked place sends a notification to the other partner.
- [ ] Arrive and leave alerts apply to every marked place; there is no per-place arrive-only or leave-only setting (resolved 2026-12-09, Decision #34).
- [ ] Alerts work for both partners.
- [ ] Alerts do not rely on continuous precise tracking (spec Decision #6).

## 3. Functional Requirements

**Must-have (P0):** F1 manage a shared list of places; F2 arrive alert; F3 leave alert.
**Should-have (P1):** F4 adjustable area size per place.

## 4. Non-Functional Requirements

- Alerts may arrive a few minutes late; this is accepted (resolved 2026-12-09, Decision #34).

## 5. Dependencies

Depends on [01 Pairing](01-pairing-and-account.md) and [02 Location](02-location-and-map.md). Alerts are suppressed while sharing is paused ([08](08-privacy-controls.md)).

- Proposed, not scheduled (spec Decision #53): a "partner is near" notification (below a chosen distance), using system geofences with no new tracking. Arrive and leave alerts already exist in US2.

## 6. Open Questions

None — answered by the owner (resolved 2026-12-09).

## Assumptions and gaps

- None.
