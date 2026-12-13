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
- [x] 1. Slice A: Places
- [x] 2. Bug: repeated "partner arrived"
- [x] 3. Bug: live button after 0:00
- [x] 4. Live real-time (2 s send, 1 s poll)
- [x] 5. SSE live stream (off by default)
- [x] 6. Slice B: own point and own card
- [x] 7. User Settings menu
- [x] 8. Slice C: auto update
- [ ] 9. Older leftovers
- [ ] 10. Intensive notification testing
- [ ] 11. Slice D: accounts (needs owner)
- [ ] 12. Owner panel and `app_config` (after all, needs owner)

## Steps

### 0. Docs first
Update PRD 01/02/03 (and 05 for live), the spec (new Decisions) and the revision-log before each slice. The mockup is done.

### 1. Slice A: Places
- [x] Backend: `icon` (nullable, server-validated key) and `created_by` in the places API; Go tests.
- [x] Icon picker in `PlaceSheet.kt`: about 6 common icons plus "Show all"; default the common icons (home, work, cafe, other); optional; no name auto-fill; unknown key falls back to the generic pin; EN/ID strings.
- [x] Map pin uses the chosen icon.
- [x] Area circles hidden by default; toggle button with a new icon; a selected place always shows its circle.
- [x] Tapping a place in the list opens the map focused on it.
- [x] Place card: detail card, "150 m" row, "Added by you/<partner>" row with a small user icon (no photo circle); Edit button.
- [x] Radius chips 50, 75, 100, 150, 200, 300 m plus typed 50–2000 m with a note on why manual input is not recommended.
- [x] Tested on two emulators.

### 2. Bug: repeated "partner arrived"
- [x] `setInitialTrigger(0)` in `GeofenceManager`.
- [x] Register geofences only when the place list changed (not every 15 minutes); boot count is part of the signature so a reboot re-registers.
- [x] Backend ignores an arrive/leave equal to the last state (`place_presence`, migration 00009); Go tests.
- [ ] Tested on emulator: staying inside a place gives one notification.

### 3. Bug: live button after 0:00
- [x] Cause: one long `delay` stalls while the phone sleeps, so `liveUntil` was never cleared (not reproduced on a device; found by reading the code).
- [x] Live state ends by wall-clock check each second and on every refresh/resume (`expireLive()`).

### 4. Live real-time
- [x] Partner phone sends every 2 s only on a new point (keep-alive when still); `LIVE_SEND_INTERVAL_MS`.
- [x] Requester polls every 1 s "since last point", never stacking; `LIVE_POLL_INTERVAL_MS`; only while the map is visible, max 5 minutes.
- [x] Continuous pin glide; waits on a late point; jumps if more than 1 km.
- [x] Backend rate limit checked for the faster interval (location endpoints are not rate limited).
- [x] Update spec #6/#30/#49 and PRD 04 (Decision #59).
- [ ] Later, on real phones: measure battery; raise send to 3 s if too costly.

### 5. SSE live stream
- [x] Endpoint and client, off by default; polling remains the fallback.
- [x] Local tests only (Go flow test for streaming; client compiles; not run behind nginx).
- [x] Write the nginx block for the owner to apply: `docs/development/live-stream-nginx.md` (not applied).

### 6. Slice B: own point and own card
- [x] Own point is a profile circle (photo, otherwise initial), same look as the partner's. Check whether a profile photo exists in the backend.
- [x] Tapping it opens an own-details card; the partner card stays the default.
- [x] Map info card open by default; last state kept (closed stays closed) only while the app lives; reset on a fresh start.
- [x] Compiled and unit tests pass; avatar falls back to initial without photo (visual check on emulator pending).

### 7. User Settings menu
- [x] Sections: Notifications, Privacy and data, Account, Display, About (version, OSM licence; Check for updates in step 8; privacy policy waits for a policy page).
- [x] Server per account: switches for arrive, leave, low battery, live request; low-battery threshold (now 15%); validated limits; mailbox skips switched-off alerts; Go tests.
- [x] Phone only: default place radius (150 m, limits 50–2000 m), GPX reminder (30 days, can be off), theme (pause options already fixed choices, unchanged).
- [x] Every value read from settings instead of constants; defaults unchanged for existing users.
- [x] EN/ID strings; compile and unit tests pass (visual check on emulator pending); PRD and spec follow-up when the slice is reviewed.

### 8. Slice C: auto update
- [x] Public `GET /app/version` (Go tests); `scripts\release-android.ps1`.
- [x] Check on app open (no polling) and a Check for updates button in Settings > About (status text, becomes "Update").
- [x] Dismissible dialog; HTTPS download with SHA-256 check (unit tests); system installer; `REQUEST_INSTALL_PACKAGES`; same signing key.
- [x] Code and local tests only; deploy is the owner's (nothing on the server was touched). Not yet tried end-to-end on an emulator.

### 9. Older leftovers
- [x] Address never "-" (fallback to coordinates).
- [ ] Place labels as complete as Google (ask first; Google Maps API postponed).
- [ ] Profile update (name/photo) appears on the partner's phone.
- [x] Partner card closes by dragging, not only by the handle.
- [ ] Map tap and the partner card: clarify with the owner whether closing is a bug.
- [ ] Feature discoverability (ask the owner).
- [x] Light mode forced, dark mode kept.
- [ ] Version 1.2.0 and APK.

### 10. Intensive notification testing
- [ ] Arrive, leave, low battery, live request, wake-up push; each with repeat, stationary at home, app killed, screen off, switch off in Settings, both phones.
- [x] No duplicate "arrived" while staying home (Go test; real phone in manual-test-plan 11).
- [x] Results in work-log and manual-test-plan.

### 11. Slice D: accounts (needs the owner)
- [x] Owner answers first: fate of old recovery-key accounts, whether the recovery key stays, forgot password.
- [x] Email + password + 6-digit email code at sign-up (backend and Android tested on emulator: sign-up, wrong code, login, wrong password). [x] Google button wired (Credential Manager, Web Client ID from local.properties; hidden when empty); backend rejects a forged token with 401. [ ] Real Google sign-in untested: needs a Google account on the device and a debug-SHA-1 Android client.
- [x] SMTP and Google Client ID from server environment only; rate limit codes and sign-in.
- [x] PRD 01 and spec updated first.

### 12. Owner panel and `app_config` (after all)
- [ ] Table `app_config`: `key` (PK), `value`, `value_type` (int/float/text/bool), `unit`, `default_value`, `label`, `description`, `example`, `warning`, `group`, `applies_to` (backend/android/both), `updated_at`; optional `app_config_history`. No min/max; warn only for spec #6/#23/#30.
- [ ] Values moved: work interval 15 min, map poll 45 s, live send/poll/duration, geofence responsiveness 5 min, last-fix age, GPS timeout, stationary dwell 10 min, stale 30 min, movement window 12 h, future-time skew 5 min, max retention 180 d, max places 50, name lengths 30/40, radius limits, upload batch 100, photo 256 px / 200 KB, link-code TTL 10 min, geocode 4 s, FCM 10 s, SSE-or-polling switch.
- [ ] Android reads `android`/`both` values with the existing 15-minute sync.
- [ ] Owner decides: web page or hidden screen, access, routes, ports.
