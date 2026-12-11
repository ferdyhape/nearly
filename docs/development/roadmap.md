# Development Roadmap — Nearly

**Status:** Draft · **Related:** [checklist.md](checklist.md), [git-workflow.md](git-workflow.md), [revision-log.md](revision-log.md)

Phases are ordered by **module dependency**, not by business priority. The release plan is phased (3 releases) and was confirmed by the owner on 2026-12-09.

## How to Use

- Each phase has a goal, PRD modules, dependencies, and a Definition of Done.
- Per-phase tracking here; task detail in [checklist.md](checklist.md); decisions go to the revision log BEFORE coding; progress goes to the work log.
- Tasks below come from the PRD and the ADR. If a task turns out to need an unmade decision, stop and ask (see AGENTS.md section 5).

## Phase 0 — Setup

**Goal:** the app, the backend, and the server can talk to each other over HTTPS, and every pull request is checked automatically.

- [x] Create the Android project in `android/` (Kotlin, Android 10 minimum) — created with Android Studio, builds, and has Hilt, ktlint, and detekt wired in (2026-12-09). The MVVM package structure grows with the modules.
- [x] Create the Go backend skeleton in `backend/` (health endpoint, configuration from the environment, tests) — 2026-12-09.
- [x] Choose the Go libraries, Android UI toolkit, and dependency injection, and record them in [the ADR](../architecture/00-tech-stack-adr.md) — 2026-12-09.
- [ ] On the VPS: check the firewall for port 3306, create the Nearly database with its own limited user (not yet done, see ADR action items).
- [ ] Create `nearly.ferdyhape.com` and set how Cloudflare connects to the server (decision pending in the ADR).
- [ ] Create the FCM project and send a test push to a phone. (Code done; waiting for the owner deploy and a real test, see fcm-setup.md.)
- [x] Add GitHub Actions on every PR (`.github/workflows/ci.yml`): backend job (gofmt, `go vet`, `go test`, golangci-lint, govulncheck) and Android job (ktlint, detekt, unit tests, Android Lint, build). Both jobs were green on pull request 1 (2026-12-09). Keep the tool versions current whenever Go or the Android toolchain is upgraded.
- [x] Choose and add the Android dependency vulnerability scan — OWASP Dependency-Check Gradle plugin 13.0.0, wired into the Android CI job (2026-12-09). Faster/more reliable with an `NVD_API_KEY` repo secret (owner action, not yet set).
- [x] Decide how sample/test data is created — a Go seed command, built alongside the storage layer in Phase 1 (no schema exists yet to seed), that refuses to run unless the configured database connection is local or a named test environment (2026-12-09).

**Dependency:** none · **Definition of Done:** a request from the app reaches the backend at `nearly.ferdyhape.com` over HTTPS, a test push arrives on a real phone, and a pull request shows the automatic checks passing.

## Phase 1 — Release 1: Pairing, Location, Places, Battery

**PRD modules:** [01 Pairing & Account](../prd/01-pairing-and-account.md), [02 Location & Map](../prd/02-location-and-map.md), [03 Named Places & Alerts](../prd/03-named-places-and-alerts.md), battery part of [05 Status](../prd/05-status.md).

- [x] Accounts and pairs: link code (10 minutes, single use), no password, recovery key, data visible only inside the pair (backend F1–F5 done, 2026-12-09, including unlink and move-to-a-new-phone). Local-only so far: developed and tested against a local MySQL database, not yet deployed to the VPS (that part of Phase 0 is deferred, owner's choice 2026-12-09). No Android UI yet.
- [ ] Power-saving location collection (about every 15 minutes) with points kept on the phone while offline.
- [ ] Map showing the partner's location with last-update time, accuracy radius, distance, and an "old" label after 30 minutes.
- [ ] Shared list of marked places (150 m default area) and arrive/leave detection.
- [ ] Arrive and leave notifications to the partner.
- [ ] Battery level and the low-battery alert at 15%.

**Dependency:** Phase 0 · **Definition of Done:** two real phones are paired; each sees the other's location with its age and accuracy; crossing a marked place sends an arrive or leave notification to the partner; a partner's battery at 15% sends an alert.

**Checkpoint after Phase 1 (decided 2026-12-09):** both partners use Release 1 for a few days. Then the owner judges the success criteria in [PRD overview](../prd/00-overview.md) (easy to use, no hotter phone or faster battery drain, accurate location, reliable arrive/leave alerts, partner willing to use it) and decides to continue to Phase 2, adjust, or stop. Phase 2 and Phase 3 do not start before this decision. Possible adjustments: a shorter update interval, a longer live session, or a simpler off-the-shelf tracker as a fallback.

## Phase 2 — Release 2: Live Mode, Status, Privacy Controls

**PRD modules:** [04 Live Mode](../prd/04-live-mode.md), rest of [05 Status](../prd/05-status.md), [08 Privacy Controls](../prd/08-privacy-controls.md).

- [ ] Live request: partner's phone starts precise tracking for 5 minutes and then stops by itself; a second request during a session is ignored; no record of requests is kept.
- [ ] Clear failure message plus last known location when the partner's phone cannot be reached.
- [ ] "Moving" or "stationary" status (more than 200 m between updates) and dwell time (after 10 minutes), calculated on the server.
- [ ] "Phone last used" (the phone was unlocked).
- [ ] Pause sharing: 1 hour, 3 hours, until tomorrow, or manual; everything stops; the partner sees "paused"; a 12-hour reminder to the paused partner.

**Dependency:** Phase 1 and its checkpoint · **Definition of Done:** a live request makes the partner's phone track precisely for 5 minutes and then return to power-saving mode; status and dwell time appear; pausing stops all data and the partner sees "paused"; resuming works for timed and manual pauses.

## Phase 3 — Release 3: History and Widget

**PRD modules:** [06 History](../prd/06-history.md), [07 Widget](../prd/07-widget.md).

- [ ] History: store every point sent, show a trail, delete points past retention (default 30 days, maximum 6 months, one setting for both partners).
- [ ] Backup: GPX export and a monthly reminder.
- [ ] Home-screen widget with distance, status, and battery, updated only when distance changes by more than 1 km or 10%, or status or battery changes.

**Dependency:** Phase 2 (the widget shows the moving/stationary status) · **Definition of Done:** the trail for a past day can be viewed; points older than the retention setting disappear; a GPX file can be exported; the widget on a real phone shows distance, status, and battery and does not refresh when nothing changed.

## Release 1.2 — Places on the map, self card, updates, accounts (planned, not started)

**Source:** owner revisions of 2026-12-10/11. **Mockup:** [redesign-mockup-v3-2.html](../../html-playground/redesign-mockup-v3-2.html) (section "New in this round"). **Status:** mockup done, waiting for owner approval; no code yet. Behavior changes need the PRD, spec, and revision-log updates first (AGENTS.md rule 6).

Suggested order (each slice ends with automatic checks and an owner check):

- [ ] A. Places on the map (PRD 03): marker for every place; area circles are hidden by default with a map toggle to show them (a selected place always shows its circle); tapping a place in the list opens the map focused on it; Edit button on each place; creator shown as "Added by you/<partner>" on the place card with a small user icon, no profile photo circle (needs `created_by` in the places API if missing); radius chips 50, 75, 100, 150, 200, 300 m plus typed 50–2000 m (typed value done in code, not committed); optional place icon stored in the backend (nullable `icon` key, server-validated list), icon-only picker with about 6 common icons and "Show all", no name auto-fill, unknown key falls back to the generic pin, the map pin uses the chosen icon too, confirmed (see revision-log "Place icon stored in the backend").
- [ ] B. Self point (PRD 02): profile circle for your own point; tapping it shows your own details card; the partner card stays the default.
- [ ] C. Auto update and Check for updates (new, Decision #57 allows small free libraries): public `GET /app/version`, release script, in-app check on open (no polling), dismissible dialog, download over HTTPS with checksum, system installer, `REQUEST_INSTALL_PACKAGES`; same signing key required. Touches the server: ask before changing ports or configuration (rule 10).
- [ ] D. Accounts by Google or email (PRD 01 rework): email + password + 6-digit email code at sign-up (skipped for Google), sign-in, SMTP and Google Client ID supplied by the owner through server environment only (never in the repository). Do last, after SMTP and Google are ready.

**Open decisions (owner):** fate of existing recovery-key accounts; whether the recovery key stays; forgot password; sign-in for old accounts. Ask using the AGENTS.md question format before slice D.

**Also pending (older):** address shows "-" sometimes (timeout, retry, fallback, log); place labels (deferred); feature discovery; Places input options (long-press, pick a point, search address); commit radius change and docs; work-log; version bump to 1.2.0 and APK.

### Release 1.2 execution plan

Moved to its own file with its own checklist: **[docs/plans/release-1.2.md](../plans/release-1.2.md)** (steps 0–12, working rules, per-step checklists). Keep status there only.

## Last Phase — Release or Handoff

Status: not confirmed. The owner has not said whether a release or handoff step exists beyond the three releases above; there are no outside parties, so no sign-off step is planned. Not applicable unless the owner states otherwise.
