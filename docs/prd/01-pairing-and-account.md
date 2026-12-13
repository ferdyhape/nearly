# PRD: Pairing & Account

**Status:** Draft · **Source:** Spec section 2 · See [00-overview.md](00-overview.md)

## 1. Overview

**Problem Statement:** Nothing can be shared between two partners until each of them is known to the system and the two are linked, and only those two may see each other's data.
**Proposed Solution:** Each partner has an account; two accounts are linked into one pair; data is visible only inside the pair.
**Success metric trace:** none defined.

## 2. User Stories & Acceptance Criteria

**US1 — Link with my partner**
As a partner, I want to link my account with my partner's, so that we see each other's data.

- [ ] Two accounts can be linked into exactly one pair.
- [ ] After linking, each partner sees only the other partner's data.
- [ ] A person outside the pair can never see the pair's data.
- [ ] Both partners have equal rights after linking (resolved 2026-12-08: no roles).
- [ ] One partner creates a 6-character code and the other enters it to link; the code is valid for 10 minutes and single use (resolved 2026-12-09, Decisions #21 and #37).
- [ ] While the creator's code screen is visible, the app checks every ~3 seconds whether the partner has redeemed the code and then shows "paired" by itself; it stops when the screen is hidden or the code expires (resolved 2026-12-09, Decision #47).
- [ ] While the paired screen is visible, the app checks every ~3 seconds whether the partner has unlinked and then returns to the link screen by itself; it stops when the screen is hidden (resolved 2026-12-09, Decision #48).
- [ ] An account is created and signed in with Google, or with email + password; email sign-up is confirmed with a 6-digit code (10 minutes, 5 tries, single use). "Forgot password" sends a code and signs out the old phones. There is no recovery key; a new phone just signs in (resolved 2026-12-12, Decision #62, replaces #22).
- [ ] Passwords are at least 8 characters and stored only as hashes; codes and sign-in attempts are rate limited.
- [ ] When a pair is unlinked, its data is kept until the retention period ends, and both former partners can still read it until then (resolved 2026-12-09, Decisions #32 and #36).

**US2 — Have a profile** (resolved 2026-12-10, Decision #52)
As a partner, I want a name and photo, so that my partner recognises me on the map.

- [x] After creating the account and before the link code step, the app asks for a name (required, max 30 characters) and an optional photo.
- [ ] The photo is chosen with the system photo picker (no extra permission), resized on the phone to 256 px JPEG, and replaces any earlier photo.
- [x] The server refuses a photo above 200 KB and any file that is not JPEG. Only the pair can read it.
- [x] Without a photo, the initials of the name are shown in a coloured circle.
- [ ] Name and photo can be changed later on the Connection page.
- [ ] Photo storage on the VPS (writable folder, size limit at the web server) is prepared in documents only; the server is not touched without asking (hard constraint #10).

## 3. Functional Requirements

**Must-have (P0):** F1 create an account (Google, or email + password + emailed code); F2 link two accounts into a pair; F3 restrict all data to the pair.
**Should-have (P1):** F4 unlink the pair; F5 move to a new phone by signing in (Google, or email + password; forgot password by emailed code).

## 4. Non-Functional Requirements

- Data is sent over a secure connection (spec Decision #9).
- Google sign-in and an SMTP mail server are used only for accounts (spec Decision #62); no analytics service is used (Decision #7). Their keys live only in the server environment.

## 5. Dependencies

Every other module depends on this one: [02](02-location-and-map.md), [03](03-named-places-and-alerts.md), [04](04-live-mode.md), [05](05-status.md), [06](06-history.md), [07](07-widget.md), [08](08-privacy-controls.md).

## 6. Open Questions

None — answered by the owner (resolved 2026-12-09). Including: after unlink, either former partner can link with someone new right away (spec Decision #46).

## Assumptions and gaps

- The pair is exactly two people (resolved 2026-12-09, Decision #35).

- 2026-12-10 (mockup 3.2 alignment): onboarding has a name step; the notification permission is asked through an in-app dialog before the system prompt; the app language can be set per app from Profile (system default, English, Indonesian) with no backend or database change. See revision-log.
