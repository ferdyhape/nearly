# Plan: Release 1.2

Standalone plan with its own checklist. Source: owner revisions of 2026-12-10/11 ([revision-log.md](../development/revision-log.md)). Mockup: [redesign-mockup-v3-2.html](../../html-playground/redesign-mockup-v3-2.html). Roadmap entry: [roadmap.md](../development/roadmap.md) (Release 1.2).

**Status:** not started (waiting for the owner's "mulai").

## Working rules for this plan

- Each step is tested (unit tests, build, two emulators) before the next one. Tick the checklist only after that.
- No commit or push unless the owner asks. Server, ports and nginx are never changed without the owner (AGENTS.md rule 10).
- When unsure, take the best option and record it in [autonomous-decisions.md](../development/autonomous-decisions.md).
- A finished feature gets many scenarios including stress tests (long text, extreme data, offline); update [manual-test-plan.md](../development/manual-test-plan.md) so the owner can run a full test.
- UI follows the design system and the mockup; at most 3 attempts on a problem, then research.
- Actions without a page change give a short toast. The production base URL is only for the release APK. Light mode is forced; dark mode is disabled, not deleted. Keep `scripts/dev-emulators.ps1` updated with scenarios for new features.
- Stop and ask only at: place labels, Slice D, owner panel.

## Checklist

- [ ] 0. Docs first (PRD 01/02/03/05, spec Decisions, revision-log), before each slice
- [ ] 1. Slice A: Places
- [ ] 2. Bug: repeated "partner arrived"
- [ ] 3. Bug: live button after 0:00
- [ ] 4. Live real-time (2 s send, 1 s poll)
- [ ] 5. SSE live stream (off by default)
- [ ] 6. Slice B: own point and own card
- [ ] 7. User Settings menu
- [ ] 8. Slice C: auto update
- [ ] 9. Older leftovers
- [ ] 10. Intensive notification testing
- [ ] 11. Slice D: accounts (needs owner)
- [ ] 12. Owner panel and `app_config` (after all, needs owner)

## Steps

### 0. Docs first
Update PRD 01/02/03 (and 05 for live), the spec (new Decisions) and the revision-log before each slice. The mockup is done.

### 1. Slice A: Places
- [ ] Backend: `icon` (nullable, server-validated key) and `created_by` in the places API; Go tests.
- [ ] Icon picker in `PlaceSheet.kt`: about 6 common icons plus "Show all"; default the common icons (home, work, cafe, other); optional; no name auto-fill; unknown key falls back to the generic pin; EN/ID strings.
- [ ] Map pin uses the chosen icon.
- [ ] Area circles hidden by default; toggle button with a new icon; a selected place always shows its circle.
- [ ] Tapping a place in the list opens the map focused on it.
- [ ] Place card: detail card, "150 m" row, "Added by you/<partner>" row with a small user icon (no photo circle); Edit button.
- [ ] Radius chips 50, 75, 100, 150, 200, 300 m plus typed 50–2000 m with a note on why manual input is not recommended.
- [ ] Tested on two emulators.

### 2. Bug: repeated "partner arrived"
- [ ] `setInitialTrigger(0)` in `GeofenceManager`.
- [ ] Register geofences only when the place list changed (not every 15 minutes).
- [ ] Backend ignores an arrive/leave equal to the last state; Go tests.
- [ ] Tested on emulator: staying inside a place gives one notification.

### 3. Bug: live button after 0:00
- [ ] Reproduce first (screen off, doze).
- [ ] Live state derived from `Instant.now() < liveUntil`; flips by itself at 0 and on resume.

### 4. Live real-time
- [ ] Partner phone sends every 2 s only on a new point (keep-alive when still); `LIVE_SEND_INTERVAL_MS`.
- [ ] Requester polls every 1 s "since last point", never stacking; `LIVE_POLL_INTERVAL_MS`; only while the map is visible, max 5 minutes.
- [ ] Continuous pin glide; waits on a late point; jumps if more than 1 km.
- [ ] Backend rate limit checked for the faster interval.
- [ ] Update spec #6/#30/#49 and PRD 05.
- [ ] Later, on real phones: measure battery; raise send to 3 s if too costly.

### 5. SSE live stream
- [ ] Endpoint and client, off by default; polling remains the fallback.
- [ ] Local tests only (memory, reconnect).
- [ ] Write the nginx block (`proxy_buffering off`, long `proxy_read_timeout`, ping about 25 s) for the owner to apply.

### 6. Slice B: own point and own card
- [ ] Own point is a profile circle (photo, otherwise initial), same look as the partner's. Check whether a profile photo exists in the backend.
- [ ] Tapping it opens an own-details card; the partner card stays the default.
- [ ] Map info card open by default; last state kept (closed stays closed) only while the app lives; reset on a fresh start.
- [ ] Tested with and without photo and with long names.

### 7. User Settings menu
- [ ] Sections: Notifications, Privacy and data, Account, Display, About (version, Check for updates, privacy policy, OSM licence).
- [ ] Server per account: switches for arrive, leave, low battery, live request; low-battery threshold (now 15%); validated limits; mailbox skips switched-off alerts; Go tests.
- [ ] Phone only: default place radius (150 m, limits 50–2000 m), pause options (1 h / 3 h / until 06:00), GPX reminder (30 days, can be off), theme.
- [ ] Every value read from settings instead of constants; defaults unchanged for existing users.
- [ ] EN/ID strings; PRD and spec updated.

### 8. Slice C: auto update
- [ ] Public `GET /app/version`; release script.
- [ ] Check on app open (no polling) and a Check for updates button (status text, becomes "Update").
- [ ] Dismissible dialog; HTTPS download with checksum; system installer; `REQUEST_INSTALL_PACKAGES`; same signing key.
- [ ] Code and local tests only; deploy is the owner's.

### 9. Older leftovers
- [ ] Address never "-" (fallback).
- [ ] Place labels as complete as Google (ask first; Google Maps API postponed).
- [ ] Profile update (name/photo) appears on the partner's phone.
- [ ] Partner card closes by dragging, not only by the handle.
- [ ] Map tap and the partner card: clarify with the owner whether closing is a bug.
- [ ] Feature discoverability (ask the owner).
- [ ] Light mode forced, dark mode kept.
- [ ] Version 1.2.0 and APK.

### 10. Intensive notification testing
- [ ] Arrive, leave, low battery, live request, wake-up push; each with repeat, stationary at home, app killed, screen off, switch off in Settings, both phones.
- [ ] No duplicate "arrived" while staying home.
- [ ] Results in work-log and manual-test-plan.

### 11. Slice D: accounts (needs the owner)
- [ ] Owner answers first: fate of old recovery-key accounts, whether the recovery key stays, forgot password.
- [ ] Google sign-up/sign-in, or email + password + 6-digit email code at sign-up.
- [ ] SMTP and Google Client ID from server environment only; rate limit codes and sign-in.
- [ ] PRD 01 and spec updated first.

### 12. Owner panel and `app_config` (after all)
- [ ] Table `app_config`: `key` (PK), `value`, `value_type` (int/float/text/bool), `unit`, `default_value`, `label`, `description`, `example`, `warning`, `group`, `applies_to` (backend/android/both), `updated_at`; optional `app_config_history`. No min/max; warn only for spec #6/#23/#30.
- [ ] Values moved: work interval 15 min, map poll 45 s, live send/poll/duration, geofence responsiveness 5 min, last-fix age, GPS timeout, stationary dwell 10 min, stale 30 min, movement window 12 h, future-time skew 5 min, max retention 180 d, max places 50, name lengths 30/40, radius limits, upload batch 100, photo 256 px / 200 KB, link-code TTL 10 min, geocode 4 s, FCM 10 s, SSE-or-polling switch.
- [ ] Android reads `android`/`both` values with the existing 15-minute sync.
- [ ] Owner decides: web page or hidden screen, access, routes, ports.
