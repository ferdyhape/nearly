# PRD: Status

**Status:** Draft · **Source:** Spec sections 7, 8, 9 · See [00-overview.md](00-overview.md)

Covers battery, movement and dwell time, and activity status.

## 1. Overview

**Problem Statement:** Location alone does not say whether a partner is reachable, travelling, or resting, and a dead phone looks the same as a silent partner.
**Proposed Solution:** Show the partner's battery, a movement status and dwell time, and when the phone was last used.
**Success metric trace:** none defined.

## 2. User Stories & Acceptance Criteria

**US1 — Know my partner's battery**
As a partner, I want to see my partner's battery and be warned when it is low, so that I can reach them before the phone dies.

- [ ] The partner's battery level is visible.
- [ ] A notification is sent when the battery is 15% or lower (resolved 2026-12-08, spec Decision #17).
- [ ] Battery data is sent together with other updates and does not add extra wake-ups. `(assumed, confirm)`

**US2 — Know if my partner is moving**
As a partner, I want to see whether my partner is moving or stationary and for how long they have stayed, so that I understand their situation.

- [ ] In power-saving mode the status reads "moving" or "stationary", not km/h (resolved 2026-12-08, spec Decision #5).
- [ ] A partner counts as "moving" after moving more than 200 m between updates (resolved 2026-12-09, Decision #25).
- [ ] Exact speed is shown only when precise data exists, such as during live mode.
- [ ] Dwell time (how long they have stayed at one place) is shown, and starts counting after 10 minutes at one place (resolved 2026-12-09, Decision #25).
- [ ] Speed and dwell time are calculated from recorded points, not from continuous tracking.
- [ ] The status never claims "together" or "on a trip" from a single point (spec Decision #8).

**US3 — See if my partner's phone is active**
As a partner, I want to see when my partner's phone was last used, so that I can tell if they are asleep or active.

- [ ] The last time the phone was used is visible; "used" means the phone was unlocked (resolved 2026-12-09, Decision #27).
- [ ] The unlock time is recorded on the phone from the unlock broadcast (no polling) and sent only together with a location point while sharing is active (resolved 2026-12-10).

## 3. Functional Requirements

**Must-have (P0):** F1 battery level; F2 low-battery alert at 15%; F3 moving/stationary status; F4 dwell time.
**Should-have (P1):** F5 last-used time; F6 exact speed during live mode.

## 4. Non-Functional Requirements

- No extra background work is added only to produce these values.

## 5. Dependencies

Depends on [01](01-pairing-and-account.md) and [02](02-location-and-map.md). Exact speed relies on [04 Live Mode](04-live-mode.md). All values stop while sharing is paused ([08](08-privacy-controls.md); spec Decision #19).

- Proposed, not scheduled (spec Decision #53): one-tap "miss you"; relationship-day counter.

## 6. Open Questions

None — answered by the owner (resolved 2026-12-09).

## Assumptions and gaps

- None beyond the open questions.
