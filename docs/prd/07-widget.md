# PRD: Widget

**Status:** Draft · **Source:** Spec section 10 · See [00-overview.md](00-overview.md)

## 1. Overview

**Problem Statement:** Opening the app just to check on a partner costs a step and battery each time.
**Proposed Solution:** A home-screen widget showing distance, status, and battery, updated when the data changes.
**Success metric trace:** none defined.

## 2. User Stories & Acceptance Criteria

**US1 — Glance at my partner**
As a partner, I want a home-screen widget, so that I see my partner's distance, status, and battery without opening the app.

- [ ] The widget shows the distance to the partner.
- [ ] The widget shows the partner's status (moving or stationary).
- [ ] The widget shows the partner's battery.
- [ ] The widget updates when distance changes by more than 1 km or 10%, or the status or battery changes; there is no constant polling (resolved 2026-12-09, Decision #30).
- [ ] The widget shows when its data was last updated.

## 3. Functional Requirements

**Must-have (P0):** F1 widget on the home screen; F2 distance, status, battery; F3 update on change.
**Should-have (P1):** F4 tap to open the map.

## 4. Non-Functional Requirements

- No periodic refresh that wakes the phone for nothing. `(assumed, confirm)`

## 5. Dependencies

Depends on [02](02-location-and-map.md) and [05 Status](05-status.md). Shows "paused" while sharing is paused ([08](08-privacy-controls.md)).

- Proposed, not scheduled (spec Decision #53): show the partner's photo on the widget (distance, status and battery already exist).

- Proposed, not scheduled (spec Decision #53): a one-tap SOS widget that triggers the SOS in [04](04-live-mode.md).

## 6. Open Questions

None — answered by the owner (resolved 2026-12-09).

## Assumptions and gaps

- None.
