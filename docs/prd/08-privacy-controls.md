# PRD: Privacy Controls

**Status:** Draft · **Source:** Spec section 11 (and 1, 6) · See [00-overview.md](00-overview.md)

## 1. Overview

**Problem Statement:** Partners sometimes need to stop sharing for a while (for example to prepare a surprise), and need control over their data.
**Proposed Solution:** Either partner can pause sharing, and the partner sees that it is paused. Data can be deleted.
**Success metric trace:** none defined.

## 2. User Stories & Acceptance Criteria

**US1 — Pause sharing**
As a partner, I want to pause sharing for a while, so that my partner cannot see my data for that time.

- [ ] Either partner can pause sharing (resolved 2026-12-08, spec Decision #3).
- [ ] When pausing, I choose a duration, after which sharing resumes automatically, or "until I turn it back on" (resolved 2026-12-08, spec Decision #18).
- [ ] While paused, location, battery, and activity status all stop (resolved 2026-12-08, spec Decision #19).
- [ ] The partner sees only that sharing is paused, and no other data (resolved 2026-12-08).
- [ ] While paused, arrive and leave alerts and live requests do nothing.
- [ ] The partner is not notified when a pause starts or ends; the state is visible when opening the app or widget (resolved 2026-12-09, Decision #33).
- [ ] A manual pause sends a reminder to the paused partner after 12 hours; the other partner is not notified (resolved 2026-12-09, Decision #40).
- [ ] Pause durations offered: 1 hour, 3 hours, until tomorrow, and manual (resolved 2026-12-09, Decision #31).

**US2 — Delete my data**
As a partner, I want to delete my data, so that it does not remain stored.

- [ ] A partner can delete their stored data from within the app. `(assumed, confirm)` this is implied by "limited time" in spec Decision #9.

## 3. Functional Requirements

**Must-have (P0):** F1 pause with duration or manual; F2 show paused state to the partner; F3 stop all data while paused.
**Should-have (P1):** F4 delete my data; F5 resume early.
**Added in 1.2 (spec Decisions #60, #61):** F6 Settings page (language, theme, default place radius, backup reminder, per-type notification switches, low-battery threshold); F7 "Check for updates" in About, which downloads and installs a newer signed APK from the owner's release endpoint (`/app/version`) after the user confirms.

## 4. Non-Functional Requirements

- When a pause ends, collection resumes without opening the app.

## 5. Dependencies

Depends on [01](01-pairing-and-account.md). Affects [02](02-location-and-map.md), [03](03-named-places-and-alerts.md), [04](04-live-mode.md), [05](05-status.md), [06](06-history.md), [07](07-widget.md).


- Proposed, not scheduled (spec Decision #53): export my own data (profile and my location points) as a file.

## 6. Open Questions

None — answered by the owner (resolved 2026-12-09).

## Assumptions and gaps

- Data deletion scope is assumed (assumed, confirm).
