# PRD: Live Mode

**Status:** Draft · **Source:** Spec section 5 · See [00-overview.md](00-overview.md)

## 1. Overview

**Problem Statement:** In power-saving mode a partner's location can be minutes old, which is not good enough when one partner needs to see where the other is right now.
**Proposed Solution:** On request, the partner's phone tracks precisely for 5 minutes and then returns to power-saving mode.
**Success metric trace:** none defined.

## 2. User Stories & Acceptance Criteria

**US1 — See my partner right now**
As a partner, I want to request a live view, so that I see my partner's precise, current location.

- [ ] A live request makes the other partner's phone start precise tracking.
- [ ] The session lasts 5 minutes, then the phone returns to power-saving mode automatically (resolved 2026-12-08, spec Decision #13).
- [ ] The tracked partner is not notified that a live session is running (resolved 2026-12-08, spec Decision #14).
- [ ] No record of live requests is kept or shown (resolved 2026-12-08: no audit log). Spec Decision #56 adds a technical server log kept 7 days; the app and the partner never see it.
- [ ] The requester sees the live location while the session is active. It updates about every second: the tracked phone sends a precise position every 2 s only when it moved (keep-alive every 15 s when still), and the requester's map polls the latest point every 1 s only while the map is visible (spec Decision #59).
- [ ] If the partner's phone cannot be reached, the requester sees a clear message plus the last known location and its age (resolved 2026-12-09, Decision #28).
- [ ] A second live request during an active session is ignored (resolved 2026-12-09, Decision #38).
- [ ] Precise tracking never runs outside a live session (spec Decision #6).
- [ ] A live request does nothing while sharing is paused, and the requester sees "paused" (see [08](08-privacy-controls.md)).

## 3. Functional Requirements

**Must-have (P0):** F1 request a live session; F2 the partner's phone starts and stops precise tracking by itself; F3 deliver the request even when the app is closed; F4 report failure to the requester.
**Should-have (P1):** none.

## 4. Non-Functional Requirements

- A session must stop at its time limit even if the connection is lost.
- Request delivery uses a push channel (an outside service the owner accepts, spec Decision #7).

## 5. Dependencies

Depends on [01](01-pairing-and-account.md) and [02](02-location-and-map.md). Blocked by pause in [08](08-privacy-controls.md).

- Proposed, not scheduled (spec Decision #53): one-tap SOS that sends precise location once, with no log.

## 6. Open Questions

None — answered by the owner (resolved 2026-12-09).

## Assumptions and gaps

- Silent live mode and no audit log are the owner's decisions. They sit in tension with the "honest data" principle and with the visible pause (spec Decision #14); revisit if they feel wrong in use.

- 2026-12-10 (mockup 3.2 alignment): the requester can stop a live session early (button shows the countdown and Stop). Backend: DELETE /live clears the live window (204, idempotent) and writes no record, so there is still no audit log. Known gap: the live banner also shows on the requester side. See revision-log.
