# Work Log — Nearly

**Status:** Living document · **Related:** [roadmap.md](roadmap.md), [checklist.md](checklist.md)

Chronological record of progress: "what was done", not "what was decided" (that belongs in [revision-log.md](revision-log.md)). Add a new entry after every work session, **newest on TOP**. Never delete old entries; this is history, not current status (current status is the [checklist.md](checklist.md) tracker).

## How to Fill

```markdown
## YYYY-MM-DD — <Person / Agent> — <Phase/Module>

**Done:**
- Summary of what was completed.

**Files changed (if any):**
- `path/to/file` — short description.

**Status:** 🟡 In progress / 🟢 Done (also update the checklist tracker, if one is used)

**Verification (if any):** how it was checked, and the result

**Blockers/notes (optional):**
- …

```

---

## 2026-12-13 — Copilot — Release 1.2 (accounts, Google, UI audit)

**Done:**
- Slice D: sign-up and sign-in with email + password + 6-digit code, and Google (Decision #62); recovery key removed. Backend and Android tested (sign-up, wrong code, login, wrong password).
- UI consistency audit of the new screens against the design tokens: Google button, update dialog (`NearlyDialog`), place sheet Save (`BusyButton`), auth hints.
- Version 1.2.1 (code 5); release APK built (`release-out`), not uploaded.

**Status:** 🟡 In progress (plan steps 0, 9, 10, 12 open; see `docs/plans/release-1.2.md`)

**Verification:** compile, unit tests, `assembleDebug`, backend Go tests. Real Google sign-in and visual check of Places/Settings/Update dialog are not done.

**Blockers/notes:**
- Owner must upload the APK, set `NEARLY_APP_RELEASE_FILE`, `GOOGLE_CLIENT_ID` and SMTP on the server.

## 2026-12-11 — Agent — Release 1.2: bug fixes, live, settings, auto update

**Done:**
- Repeated "arrived" fix, live button, real-time live (optional SSE), own avatar and own card.
- Settings screen (backend `/settings`, theme, language, notification switches) and in-app update (`/app/version`, `AppUpdater`, dialog, "Check for updates", release script).
- Tested on two emulators: Settings screen, update dialog and failure path. Real APK download over HTTPS not yet tested (needs a hosted release).

- Slice A tested on emulators (icons, radius chips, place card, focus from list). Version bumped to 1.2.0 (code 4). PRD 08 lists Settings and update.
- Notification test (step 10): live request reached the partner emulator end to end (banner counting down). Arrive/leave could not be driven on emulators (no geofence delivery); duplicate "arrived" is covered by the Go test `controls_flow_test.go`. Real-phone checks listed in manual-test-plan section 11.

**Next:** signed release APK (needs the owner's keystore), slice D with the owner.

---

## 2026-12-11 — Agent — Map revisions, light theme, server log, release 1.1.1

**Done:**
- Partner name and photo refresh on every map refresh; round avatar pin (photo or initial); sheet follows the finger; tapping the map folds it.
- Forced light theme (dark code kept); server access/error logs with 7-day deletion (Decision #56); `parseTime=true` fix; ignored deploy script `scripts/deploy-backend.ps1`.
- Version 1.1.1 (code 3); signed APK at `backend/bin/nearly-1.1.1.apk` (ignored).

**Files changed (if any):**
- `android/app/src/main/java/com/ferdyhape/nearly/ui/map/*`, `data/ProfileRepository.kt`, `data/network/NearlyApi.kt`, `ui/theme/Theme.kt`, `backend/internal/{applog,httpapi,storage,config}`, docs.

**Status:** 🟡 In progress (device check and backend redeploy pending; slice 7 "feature discovery" not started)

**Verification (if any):** compile, unit tests and release signing check pass; pin, drag and map tap not yet tried on a device.

---

## 2026-12-10 — Agent — UI redesign, slice 5 (dialogs, notifications, widget)

**Done:**
- Theme: surface-container roles set so dialogs and sheets follow the app's surfaces.
- Pause sheet choices as tonal rows; place form as a centred dialog.
- Notification accent colour on alert and live-sharing notifications.
- Widget: new radius, surface, 24 sp distance and one detail line; amber text when the partner is paused; light and dark colours in `widget.xml` and `values-night/widget.xml`.

**Files changed (if any):**
- `ui/theme/Theme.kt`, `ui/map/PauseSheet.kt`, `ui/places/PlaceSheet.kt`, `data/alerts/AlertNotifier.kt`, `data/live/LiveService.kt`, `data/widget/PartnerWidgetProvider.kt`, `res/layout/widget_partner.xml`, `res/values/widget.xml`, `res/values-night/widget.xml`, `res/values/colors.xml`.
- Docs: design system (slice 5 notes and open items), this log.

**Status:** 🟡 In progress (redesign built; owner device check pending)

**Verification (if any):** see the pull request description for the check results. Not yet looked at on a phone or emulator.

**Blockers/notes (optional):**
- Widget text ids changed (`widget_battery` and `widget_as_of` became `widget_detail`); an installed widget refreshes on its next update.

## 2026-12-10 — Agent — UI redesign, slice 4 (pairing and onboarding)

**Done:**
- New shared components: `StepBar`, `OrDivider`, `nearlyFieldColors()` (in `ui/components/FormComponents.kt`).
- Link step: link thread header, code card with a copy icon button and a countdown chip, expired state with an error chip and a tonal button, divider, partner code field in the code text style.
- Recovery key: step bar, card with a tonal copy button (key still marked sensitive).
- Name step and location steps show the step bar; every text field (welcome, link, profile, place) uses the strong border and the small shape.
- English and Indonesian strings for the new text.

**Files changed (if any):**
- `ui/components/FormComponents.kt`, `ui/pairing/PairingContent.kt`, `ui/pairing/PairingComponents.kt`, `ui/profile/ProfileSection.kt`, `ui/location/LocationPermissionStatus.kt`, `ui/places/PlaceSheet.kt`, `res/values*/strings.xml`.
- Docs: design system (slice 4 notes), this log.

**Status:** 🟡 In progress (slice 5 remains)

**Verification (if any):** see the pull request description for the check results. Not yet looked at on a phone or emulator.

**Blockers/notes (optional):**
- The "restore with recovery key" input stays inline on the welcome page (the mockup used a dialog); changing it would change the flow.

## 2026-12-10 — Agent — UI redesign, slice 3 (Profile and Connection)

**Done:**
- New shared components: `LinkThread` and `SettingRow` (in `ui/components`), a `ThreadWidth` token.
- Connection page: link thread, title, location access as a setting card with an On or Off chip, Unlink unchanged in behaviour.
- Profile form: avatar in the "self" colour at 96 dp, tonal photo button with an icon and a red remove button, name field with the strong control border, skeleton sized from tokens.
- English and Indonesian strings for the new text.

**Files changed (if any):**
- `ui/components/NearlyComponents.kt`, `ui/pairing/PairingContent.kt` (PairedContent), `ui/location/LocationPermissionStatus.kt`, `ui/profile/ProfileSection.kt`, `ui/profile/Avatar.kt`, `ui/theme/Dimens.kt`, `res/values*/strings.xml`.
- Docs: design system (slice 3 notes), this log.

**Status:** 🟡 In progress (slices 4 and 5 remain)

**Verification (if any):** see the pull request description for the check results. Not yet looked at on a phone or emulator.

**Blockers/notes (optional):**
- The link thread dots carry no initials because the app does not load the partner's name yet.

## 2026-12-10 — Agent — UI redesign, slice 2 (Places and History)

**Done:**
- New shared components: `PageHeader`, `SegmentedControl`, `InfoNote`, `StatePanel` (in `ui/components`), plus a `RowHeightLarge` token.
- Places page: centred header, place cards with an icon tile and area, guided empty state with an add button, failed state with retry, add button disabled at the 50-place limit.
- History page: centred header, segmented "partner or me" and range controls, trail card (partner in the primary colour, me in the "self" colour), empty and failed states, and a collapsible "Manage history" section (backup, retention, delete) with a slide animation.
- English and Indonesian strings for the new text.

**Files changed (if any):**
- `ui/components/NearlyComponents.kt`, `ui/places/PlacesPage.kt`, `ui/history/HistoryPage.kt`, `ui/map/PartnerSheet.kt` and `SheetParts.kt` (note moved to `InfoNote`), `ui/theme/Dimens.kt`, `res/values*/strings.xml`.
- Docs: design system (slice 2 notes), this log.

**Status:** 🟡 In progress (slices 3 to 5 remain)

**Verification (if any):** see the pull request description for the ktlint, detekt, unit test, lint and assemble results. Not yet looked at on a phone or emulator.

**Blockers/notes (optional):**
- The mockup's place-type picker and "Today" timeline are not built: the app has no place type and no event history (needs an owner decision and a data change).

## 2026-12-10 — Agent — UI redesign, slice 1 (tokens, bottom navigation, map)

**Done:**
- Logged the owner's approval of mockup v3-2 and the token rule (revision log, spec Decision #54, design system section 7).
- Added tokens: status and "self" colours with `MaterialTheme.nearly`, space, size, elevation and motion tokens, a 4-size 2-weight type scale, new error roles; wired in `Theme.kt`.
- Added bottom navigation (Map, Places, History) in `PairingScreen`; Profile and Connection stay as round buttons.
- Rebuilt the map screen: "Sharing on" pill, top round buttons, bottom sheet with partner header and status chip, 48 sp distance, three fact tiles, one filled "Ask for live position" button (or "Resume" while paused), restyled banner and detail card, sheet size animation.
- Added English and Indonesian strings for the new text.

**Files changed (if any):**
- `ui/theme/*` (Color, NearlyColors, Dimens, Type, Motion, Theme), `ui/components/NearlyComponents.kt`, `ui/map/*` (PartnerMapScreen, PartnerSheet, SheetParts, MapSharingUi, MapOverlays), `ui/pairing/PairingScreen.kt`, `ui/profile/Avatar.kt`, `res/values*/strings.xml`.
- Docs: revision log, spec, design system, codebase map.

**Status:** 🟡 In progress (slices 2 to 5 remain)

**Verification (if any):** `compileDebugKotlin` passes. Full checks (ktlint, detekt, unit tests, lint, assemble) are reported in the pull request. Not yet looked at on a phone or emulator.

**Blockers/notes (optional):**
- Gradle cannot run inside the agent's sandbox (no loopback networking); builds were run in the owner's terminal.
- Text sizes changed app-wide (secondary text is now 16 or 12 sp instead of 14); other screens need their own slice and an emulator check at large font.

## 2026-12-10 — Agent — Phase 1 Profile (PRD 01 US2)

**Done:**
- Backend: migration `00003_user_profile.sql`, `profile` service, `/profile/*` routes, photo files under `NEARLY_PHOTO_DIR`; tests for names, photos, pair isolation.
- Android: `ProfileApi`, `ProfileRepository`, `PhotoEncoder` (256 px JPEG), `ProfileViewModel`, `Avatar`, `ProfileSection` (setup after account creation; edit on its own page opened from Connection), forced full-page location step after the name (`LocationRequiredContent`), new `PairingUiState.NeedsProfile`, EN/ID strings, unit tests for photo geometry and initials. Verified on emulator 5554: welcome, recovery key, name, location gate, system dialog, link page. Not verified: edit profile page, photo picker, large font, dark mode.

**Status:** 🟡 In progress (on-device check not finished)

**Verification:** backend `go vet`, `go test -p 1 ./...`, golangci-lint 0 issues. Android `ktlintCheck`, `detekt`, `testDebugUnitTest`, `lintDebug`, `assembleDebug` pass. NOT verified on a device: the setup and edit screens, photo picker, keyboard, large font, dark mode (the emulator was showing another build when checked).

**Blockers/notes:**
- Photo cache is in memory only; the partner's photo and map markers come with the map polish.

## 2026-12-10 — Agent — Phase 1 Location & Map (slice 3: map)

**Done:**
- Partner map on the Paired screen: MapLibre Native + MapTiler tiles, partner dot with accuracy circle, own dot, distance, "Updated X ago" with an "Old position" label after 30 minutes, "Open in Maps" (`geo:` intent, OSM web fallback) and Refresh. Loads on resume and on tap only, no polling.
- Client for `GET /locations/partner`; `LocationSource.lastKnownFix()` for the own position; EN and ID strings; distance unit test.

**Files changed:** `ui/map/*`, `data/location/PartnerLocationRepository.kt`, `NearlyApi.kt`, `LocationSource.kt`, `PairingContent.kt`, `build.gradle.kts`, `libs.versions.toml`, strings.

**Status:** 🟡 In progress (slice 4, address, remains)

**Verification:** ktlint, detekt, unit tests and `assembleDebug` pass. On two emulators with mocked locations: 3.2 km apart, tiles with street and station names, both dots, "Updated 1 min ago". Not verified: "Open in Maps" (no maps app or browser on the emulator), the stale label, dark mode, small screens.

**Blockers/notes:**
- Needs `nearly.mapKey` in `android/local.properties` (gitignored).

---

## 2026-12-10 — Agent — Phase 1 Location & Map (map screen split)

**Done:**
- The map is now a full-screen page with one bottom panel; the "You're linked" content (debug tools, Unlink) moved to a separate "Connection" page opened from a pill, with a Back button (spec Decision #51, design rule one focus per screen). `PartnerMapCard` replaced by `PartnerMapScreen`.
- MapLibre logo hidden; the attribution button stays above the panel (OSM and MapTiler attribution is required).
- Docs only: profile, richer map and idea backlog recorded (spec #52–#53, PRD 01 US2, PRD 02 US3, proposals in PRD 03–08). No code yet for these.

**Files changed:** `ui/map/PartnerMapScreen.kt`, `PartnerMapView.kt`, `ui/pairing/PairingScreen.kt`, `PairingContent.kt`, strings.

**Status:** 🟡 In progress (next: profile, map polish, then address)

**Verification:** ktlint, detekt, unit tests and `assembleDebug` pass; checked by screenshot on an emulator. Not verified: tapping the attribution button, dark mode, small screens.

---

## 2026-12-10 — Agent — Phase 1 Location & Map (slice 2: Android collection)

**Done:**
- Android collection (PRD 02 F5–F6): `LocationWorker` runs every 15 minutes only while paired (`LocationScheduler`, started and stopped from `PairingViewModel`); one balanced-power reading per run through `FusedLocationSource`; points queue in Room (`PendingPoint`) and are sent oldest first by `LocationRepository`. Accepted or rejected (400) batches are dropped; offline, 401, 409 and 5xx keep the points. Unlinking cancels the work and clears the queue.
- Two-step location permission card on the Paired screen (while using, then all the time), re-read on resume.
- Debug-only helpers: "[debug] Send location now" button on the Paired screen and `SyncNowReceiver` (`am broadcast`), both running the same worker code path.
- Unit tests for `LocationRepository` (send, offline retry, 401/409/5xx, 400, queue clear).

**Files changed:** `android/app/src/main/.../data/location`, `ui/location`, `ui/pairing`, `src/debug`, `src/test/.../data/location`, `build.gradle.kts` (unit tests return default values for `Log`), docs.

**Status:** 🟡 In progress (map, distance, old label, address still to do)

**Verification:** ktlint, detekt, unit tests, debug build pass. Manual on three emulators against the real backend and database: points from changing mock locations reached `location_points`; backend stopped → `IOException`, point kept, then sent with its original time; unlink emptied the queue; revoked permission → no point sent, no crash; regranted → sends again. Emulator mock tip: see [local-testing.md](local-testing.md).

**Notes:** not yet tested on a real phone.

---

## 2026-12-09 — Agent — Phase 1 Location & Map (slice 1: backend)


**Done:**
- Table `location_points` (migration 00002), `storage.LocationStore`, `location.Service`, and endpoints `POST /locations` (batch of 1–100 points, idempotent retry) and `GET /locations/partner` (partner's latest point; 404 if none). Points are stored under the active pair's id; unpaired upload → 409.
- Hourly server-side purge of points older than the pair's `retention_days`.
- HTTP flow tests (`location_flow_test.go`): share/read, offline batch + retry, validation, auth, unlink, retention.

**Files changed:** `backend/internal/{location,storage,httpapi}`, `backend/cmd/server/main.go`, docs.

**Status:** 🟡 In progress (Android collection, map/distance/old label, address still to do)

**Verification:** `go vet ./...` and `go test ./... -p 1` on `nearly_test`: pass.

**Notes:** no "together"/"on a trip" inference; only raw points are stored.

## 2026-12-09 — Agent — Phase 1 Pairing & Account (automated flow tests)

**Done:**
- HTTP flow tests for PRD 01 against a real database: link/unlink, wrong/expired/used codes, third account, already-paired (409), recovery, pair isolation, missing/bad token (401). They replace the manual test cases except UI checks.

**Files changed (if any):**
- `backend/internal/httpapi/pairing_flow_test.go` (new), `docs/development/local-testing.md`.

**Status:** 🟡 In progress

**Verification (if any):** `go test ./... -p 1`, `go vet` pass with `TEST_DATABASE_URL` pointing at `nearly_test`.

**Blockers/notes (optional):**
- Tests refuse database names not ending in `_test`. Still manual: UI checks and a real phone/VPS run.

## 2026-12-09 — Agent — Phase 1 Pairing & Account (Pairing screen UI polish)

**Done:**
- Design pass on the Pairing screen: keyboard-safe snackbar and scrollable content, skeleton while loading, a "Try again" error state, inline errors under the code and recovery-key fields, busy buttons (no double submit), copy buttons, a local expiry countdown for the link code, and an unlink confirmation sheet.
- Restyle (owner choice): indigo palette, no dynamic color, soft gradient background, hero icon, pill buttons, flat layout without per-section cards; recovery key shown in 4×4 groups; global theme in `ui/theme/`. Checked at 720×1500 with 1.6× font; dark mode and the other states are not yet verified.
- Restyle revised (owner reference image): soft plum/orchid palette, white code card with countdown caption, vertically centered content, centered unlink dialog (replaces the bottom sheet), small red Unlink text button.
- UI text moved to `strings.xml` (English) and `values-in/strings.xml` (Indonesian).

**Files changed (if any):**
- `android/app/src/main/java/com/ferdyhape/nearly/ui/pairing/` — `PairingScreen.kt` (host and polling), new `PairingContent.kt`, `PairingViewModel.kt` (`LoadFailed`, `error`/`fieldError`/`busy`).
- `ui/theme/Dimens.kt` (new), `ui/theme/Type.kt`, `res/values*/strings.xml`.

**Status:** 🟡 In progress

**Verification (if any):** ktlint, detekt, unit tests, Android Lint, and debug build pass. Seen on an emulator: skeleton and the load-failed state. Not yet seen: keyboard with snackbar, code screen, countdown, unlink sheet, dark mode, large font, 320dp width, Indonesian locale.

**Blockers/notes (optional):**
- No PRD behavior changed; polling is unchanged (Decisions #47–#49). The countdown is a local timer with no network calls.

## 2026-12-09 — Agent — Phase 1 Pairing & Account (Android client)

**Done:**
- Committed the owner's Android pairing client (`b95ce4c`): Retrofit network layer, encrypted token store, repository, `PairingViewModel` and `PairingScreen` covering create account, recovery key, link code, redeem, unlink, and device recovery. Debug builds allow plain HTTP to a local backend (`nearly.baseUrl` in gitignored `local.properties`).
- Re-ran the checks on this branch.

**Files changed:**
- `docs/development/checklist.md`, `docs/development/work-log.md`.

**Status:** 🟡 In progress

**Verification:** `go test ./...` passes; `./gradlew ktlintCheck detekt testDebugUnitTest lintDebug assembleDebug` passes (JDK from Android Studio). Lint shows warnings only (outdated dependency versions, unused template colors, `SharedPreferences.edit` KTX in `TokenStore`, debug-only cleartext config). Not verified: the app on a real phone, the CI run on GitHub.

**Blockers/notes:**
- The manual real-phone test needs a reachable backend and database (local MySQL or the VPS, which needs the owner's approval).
- `backend/server.*.log` are untracked and should be gitignored.

## 2026-12-09 — Agent — Phase 1 Pairing & Account (F4–F5, backend)

**Done:**
- Got the owner's answer on re-pairing after unlink (yes, right away); logged as spec Decision #46.
- Reworked the schema: `users.pair_id` → append-only `pair_members`, so unlinking and re-pairing don't lose a user's access to their old pair. Dropped and recreated the local dev/test databases to apply this (pre-merge edit to migration `00001`, not a new migration).
- Added F4 (`DELETE /pairs/me`, unlink) and F5 (`POST /devices/recovery`, add a device via the recovery key; the key is not rotated).
- Added tests: unlink then re-pair with a third account (different pair id than before), unlink when not paired, recover a device and confirm it authenticates as the same user, reject an unknown recovery key.
- Updated docs (data model, architecture overview, codebase map, roadmap, checklist, revision log) and the spec/PRD/open-questions log for the re-pairing decision.

**Files changed:**
- `backend/internal/storage/migrations/00001_pairing_and_account.sql`, `backend/internal/storage/pairing.go`, `backend/internal/pairing/service.go` + test, `backend/internal/httpapi/pairing.go`, `backend/internal/httpapi/server.go`.
- `docs/spec/specification.md`, `docs/prd/01-pairing-and-account.md`, `docs/prd/99-open-questions-and-assumptions.md`, `docs/architecture/01-architecture-overview.md`, `docs/architecture/02-data-model.md`, `docs/development/codebase-map.md`, `docs/development/roadmap.md`, `docs/development/checklist.md`, `docs/development/revision-log.md`.

**Status:** 🟡 In progress (Phase 1, 01 Pairing & Account — backend done, Android UI not started)

**Verification:** `gofmt -l .`, `go vet ./...`, `golangci-lint`, `go test ./...` all pass locally against the local test database. Smoke-tested the full flow on a running server: pair two accounts, unlink, confirm `/pairs/me` 404s for both, recover a device with the original recovery key, confirm the recovered device authenticates as the same (still-unlinked) user. Not yet pushed/run in CI.

**Blockers/notes:**
- No Android UI for this module yet; the module isn't 🟢 Done until that exists and has been manually tested on a real phone (checklist Definition of Done).
- Still deferred: VPS/Cloudflare/FCM (owner's choice), and the `NVD_API_KEY` secret blocking the Android CI check.

## 2026-12-09 — Agent — Phase 1 Pairing & Account (F1–F3, backend)

**Done:**
- Set up a local MySQL 8 database for development (dedicated `nearly_dev` user/database, not root, not the VPS); owner provided the local root password once to create it.
- Added `backend/internal/storage`: goose SQL migration creating `users`, `devices`, `pairs`, `link_codes`; `PairingStore` with parameterized queries, including a transactional `RedeemLinkCode` that cannot double-use a code or double-pair a user.
- Added `backend/internal/pairing`: `Service` for F1 (create account), F2 (create/redeem link code), F3 (read only your own pair); device tokens, link codes, and recovery keys are random, SHA-256-hashed secrets.
- Added `backend/internal/ratelimit`: per-IP rate limiting on `POST /accounts` and `POST /pairs/links/redeem`.
- Added `backend/internal/httpapi/pairing.go`: `POST /accounts`, `POST /pairs/links`, `POST /pairs/links/redeem`, `GET /pairs/me`, with bearer-token auth middleware.
- `backend/internal/config` now requires `DATABASE_URL`; `cmd/server/main.go` opens and migrates the database at startup.
- Added a `mysql:8.0` CI service container so `internal/pairing`'s database-backed tests run in CI, not just locally.
- Updated docs: architecture overview (interfaces, code structure), data model (deviations: merged `pair_settings` into `pairs`, `CHAR(36)` ids, new `LINK_CODE` entity), codebase map, roadmap, checklist.

**Files changed:**
- `backend/internal/storage/` (new), `backend/internal/pairing/` (new), `backend/internal/ratelimit/` (new), `backend/internal/httpapi/pairing.go`, `backend/internal/httpapi/context.go`, `backend/internal/httpapi/server.go` + test, `backend/internal/config/config.go` + test, `backend/cmd/server/main.go`, `backend/go.mod`, `.github/workflows/ci.yml`.
- `docs/architecture/01-architecture-overview.md`, `docs/architecture/02-data-model.md`, `docs/development/codebase-map.md`, `docs/development/roadmap.md`, `docs/development/checklist.md`, `docs/development/revision-log.md`.

**Status:** 🟡 In progress (Phase 1, 01 Pairing & Account)

**Verification:** `gofmt -l .`, `go vet ./...`, `go test ./...` all pass locally against the local test database (`nearly_test`), including the full create-account → link-code → redeem → shared pair flow and its rejection cases (reused code, self-pairing, already paired, unknown code). Also smoke-tested by running the real server and calling every endpoint with `curl`/`Invoke-RestMethod`, confirming `/pairs/me` requires auth and only shows the caller's own pair. Not yet run in CI (not pushed yet).

**Blockers/notes:**
- F4 (unlink) and F5 (move to a new phone via the recovery key) are not built; F4 needs an owner decision first (can a user re-pair after unlinking? — not in the PRD or open-questions log).
- No Android UI yet for this module.
- VPS/Cloudflare/FCM Phase 0 items remain deferred (owner's choice, see the revision log); this module was built and tested only against a local database.

## 2026-12-09 — Agent — Phase 0 Setup (Android dependency vulnerability scan)

**Done:**
- Added the OWASP Dependency-Check Gradle plugin (13.0.0) to `android/`, configured to fail on CVSS ≥ 7.0, with unused-ecosystem and OSS Index analyzers disabled.
- Added a CI step running `./gradlew dependencyCheckAnalyze`, with the NVD database cached between runs.
- Updated the ADR, roadmap, and checklist tracker.

**Files changed:**
- `android/gradle/libs.versions.toml`, `android/build.gradle.kts`, `android/app/build.gradle.kts` — plugin and config.
- `.github/workflows/ci.yml` — cache step and scan step.
- `docs/architecture/00-tech-stack-adr.md`, `docs/development/roadmap.md`, `docs/development/checklist.md`, `docs/development/revision-log.md`.

**Status:** 🟡 In progress (Phase 0)

**Verification:** CI ran on pull request #3. Fixed two bugs found there: an unresolved `carthageEnabled` Kotlin DSL property, and an empty-string `NVD_API_KEY` being rejected as an invalid key. The scan itself (`:app:dependencyCheckAnalyze`) still fails: NVD now refuses unauthenticated requests outright (`NvdApiException: Invalid API Key, length of 0`), so a real key is mandatory, not just faster.

**Blockers/notes:**
- 🔴 Blocking: the owner must register a free NVD API key at nvd.nist.gov and set it as the `NVD_API_KEY` GitHub Actions secret (`gh secret set NVD_API_KEY --repo ferdyhape/nearly`) before the Android CI check can pass.
- Still open in Phase 0: VPS firewall and database user, `nearly.ferdyhape.com` with Cloudflare, FCM project and test push, sample-data approach.

## 2026-12-09 — Agent — Dev environment moved to Windows

**Done:**
- Development moved from the owner's Ubuntu device to a Windows machine (Windows 11, corporate laptop).
- Verified `backend/`: Go 1.26.2 is installed; `go build ./...` and `go test ./...` pass unchanged.
- Installed Android Studio Rabbit 3 on Windows; SDK installed at `%LOCALAPPDATA%\Android\Sdk`. Opened `android/`, Gradle sync succeeded, `local.properties` generated automatically.
- `assembleDebug` succeeds when run from Android Studio's own Build menu (1m 56s).
- `gradlew`/`gradlew.bat` run from an agent-driven terminal (outside Android Studio) fail with `java.io.IOException: Unable to establish loopback connection` — traced to the coding-agent tool's sandboxed process spawning, not a project or Windows Firewall issue. Builds and `gradlew` commands going forward are run from Android Studio's own terminal or Build menu, not through the agent's shell.

**Files changed:** none (environment-only; `android/local.properties` is gitignored).

**Status:** 🟡 In progress (Phase 0)

**Verification:** `go test ./...` passed locally. Android `assembleDebug` passed via Android Studio's Build menu on a real Windows machine.

**Blockers/notes:**
- `android/gradlew` has CRLF line endings on this checkout (`git config core.autocrlf=true`); harmless on Windows (`gradlew.bat` is used), would need `.gitattributes` with `* text=auto` + `gradlew text eol=lf` if the project is ever built from a Unix shell on a Windows checkout.
- `google-services.json` (gitignored) was not carried over from the Ubuntu device; still needed before FCM-dependent code can run locally.

## 2026-12-09 — Agent — Phase 0 Setup (pull request 1 merged)

**Done:**
- Pull request 1 (`feat/phase-0-setup`) was merged into `main` by the owner as a merge commit (`d174d43`); the git workflow expects a squash merge, so this is a one-time deviation.
- The last CI run on the pull request branch (`14757c3`) was green on both jobs: backend (format, vet, tests, golangci-lint v2.15, govulncheck v1.10.0) and Android (ktlint, detekt, tests, lint, build).
- Updated the roadmap and tracker to show what Phase 0 has and has not finished.

**Files changed:**
- `docs/development/roadmap.md`, `docs/development/checklist.md`, `docs/development/work-log.md`.

**Status:** 🟡 In progress (Phase 0)

**Verification:** CI result read from the GitHub API for the pull request run. The run on `main` after the merge was still running when checked.

**Blockers/notes:**
- Phase 0 is not finished. Open: firewall check for port 3306 and a database with its own user on the VPS; the subdomain `nearly.ferdyhape.com` and how Cloudflare connects to the server; the FCM project and a test push; the Android vulnerability scan; the sample-data approach.
- The first three of those touch accounts or the shared server, so they need the owner's action or approval.

## 2026-12-09 — Agent — Phase 0 Setup (third CI run)

**Done:**
- Third CI run: the Lint step now passes with golangci-lint v2.15. The Android job passed earlier; this run it was still running when checked.
- The vulnerability scan failed with exit code 1 (the tool failed, not a vulnerability finding). Cause (inferred, the log could not be read): `govulncheck` v1.1.4 is from December 2024 and the latest stable Go is now 1.27.5.
- Updated `govulncheck` to v1.10.0 (the current release).

**Files changed:**
- `.github/workflows/ci.yml` — govulncheck version.

**Status:** 🟡 In progress

**Verification:** not verified; needs another CI run.

**Blockers/notes:**
- The development computer still has Go 1.24.1; the owner should update it.

## 2026-12-09 — Agent — Phase 0 Setup (second CI run)

**Done:**
- Second CI run (after switching the backend to the latest stable Go): the vulnerability scan problem was addressed, but the Lint step failed with golangci-lint exit code 3. Cause (inferred from the exit code and the timing, not from the full log): golangci-lint v1.64 was built with an older Go than the one CI now uses, so it cannot analyze the project.
- Moved the backend lint step to golangci-lint v2.15 with action v9 (the current releases).

**Files changed:**
- `.github/workflows/ci.yml` — golangci-lint action and version.

**Status:** 🟡 In progress

**Verification:** not verified; needs another CI run. The golangci-lint log itself could not be read (job logs need a login), so the cause above is an inference.

## 2026-12-09 — Agent — Phase 0 Setup (first CI run)

**Done:**
- Read the first CI run on pull request 1 through the public GitHub API. The Android job passed all steps. The backend job passed formatting, vet, tests, and lint; only the vulnerability scan failed.
- Cause: `govulncheck` found vulnerabilities in the Go standard library of the Go version CI used (reproduced locally on Go 1.24.1: 33 affecting the code). It is not a defect in Nearly's code.
- Changed the backend job to use the latest stable Go (`go-version: stable`) instead of the version in `go.mod`.

**Files changed:**
- `.github/workflows/ci.yml` — backend job Go version.

**Status:** 🟡 In progress

**Verification:** the Android job result is from GitHub. The fix has NOT been verified yet: it needs a new CI run (no newer Go is installed locally to test it).

**Blockers/notes:**
- The development computer has Go 1.24.1, which has known standard-library vulnerabilities; the owner should update it.
- GitHub warns that Node.js 20 actions are deprecated (checkout, setup-go, golangci-lint-action); harmless for now.

## 2026-12-09 — Agent — Phase 0 Setup (Android quality tools and Hilt)

**Done:**
- Added Hilt 2.61 with KSP 2.3.15 (`NearlyApplication`, `@AndroidEntryPoint` on `MainActivity`); confirmed Hilt generated its classes.
- Added ktlint (plugin 15.0.0, ktlint 1.7.0) and detekt (2.0.0-alpha.7), with Compose-friendly naming exceptions; formatted the template code and removed two wildcard imports.
- Added the Android job to the CI workflow.

**Files changed:**
- `android/gradle/libs.versions.toml`, `android/build.gradle.kts`, `android/app/build.gradle.kts` — plugins and dependencies.
- `android/app/src/main/...` — `NearlyApplication.kt`, `MainActivity.kt`, manifest, formatted theme files; tests formatted.
- `android/.editorconfig`, `android/config/detekt/detekt.yml` — style configuration.
- `.github/workflows/ci.yml`, ADR, roadmap, codebase map.

**Status:** 🟡 In progress

**Verification:** `./gradlew ktlintCheck detekt testDebugUnitTest lintDebug assembleDebug` passes locally with the JDK bundled in Android Studio (JDK 25). Not verified: the CI workflow on GitHub, the app on a real phone, the instrumented test.

**Blockers/notes:**
- KSP `2.2.10-2.0.2` (pinned by AGP 9.5) failed with built-in Kotlin; KSP 2.3.15 works. detekt 1.23.8 failed on JDK 25; the 2.0 alpha is used (alpha release, flagged to the owner).
- Still open in Phase 0: Android dependency vulnerability scan tool, VPS firewall and database, `nearly.ferdyhape.com` with Cloudflare, FCM, sample-data approach.

## 2026-12-09 — Agent — Phase 0 Setup (Android project)

**Done:**
- The owner installed Android Studio Rabbit 3 (archive checksum matched the official page) and the Android SDK (platform 37.0, build-tools 36.0.0).
- The owner generated the `android/` project (Empty Activity, Compose, package `com.ferdyhape.nearly`, minimum SDK 29).
- Built it from the terminal with the owner's permission to download build dependencies: `./gradlew assembleDebug` succeeds (APK about 29 MB).

**Files changed:**
- `android/` — new generated project (Gradle wrapper, version catalog, `app` module with template code).
- `docs/development/roadmap.md`, `docs/development/codebase-map.md`, `docs/architecture/00-tech-stack-adr.md`, `docs/development/work-log.md`.

**Status:** 🟡 In progress

**Verification:** `./gradlew assembleDebug` with Studio's JDK 25: BUILD SUCCESSFUL in 3m 17s. Not run: the app on a phone, unit tests, Android Lint, ktlint, detekt.

**Blockers/notes:**
- Gradle needs JDK 25 (the system JDK is 17); local builds use the JDK bundled with Android Studio.
- Gradle cache is now about 1.8 GB in `~/.gradle`.
- Still to add: Hilt, ktlint, detekt, MVVM structure, the Android CI job, and the vulnerability scan tool.

## 2026-12-09 — Agent — Phase 0 Setup

**Done:**
- Created branch `feat/phase-0-setup` and marked Phase 0 in progress.
- Added the Go backend skeleton in `backend/` (health endpoint, environment configuration, graceful shutdown).
- Added the GitHub Actions workflow for the backend (formatting, vet, tests, lint, vulnerability scan).
- Extended `.gitignore` for Go, Android, and secrets.
- Recorded the Phase 0 technology choices in the ADR.

**Files changed:**
- `backend/` — new Go module with config and httpapi packages and tests.
- `.github/workflows/ci.yml` — new CI workflow (backend job only).
- `.gitignore`, `docs/architecture/00-tech-stack-adr.md`, `docs/development/roadmap.md`, `docs/development/codebase-map.md`, `docs/development/checklist.md`, `docs/development/revision-log.md`.

**Status:** 🟡 In progress

**Verification:** `gofmt -l`, `go vet ./...`, and `go test ./...` pass locally (Go 1.24.1). The workflow has NOT run on GitHub yet; golangci-lint and govulncheck are not installed locally and were not run.

**Blockers/notes:**
- Android SDK and Gradle are not on this computer; the owner installs Android Studio, then the Android project is created.
- Still open in Phase 0: VPS firewall and database user, `nearly.ferdyhape.com` with Cloudflare, FCM project and test push, Android project and Android CI job, sample-data approach.

## 2026-12-10 — Agent — Profile follow-ups and design checks

**Done:**
- Profile moved out of Connection: round icon buttons (Profile, Connection) on the map; centered text; forced two-step location permission (`LocationRequiredContent`, "all the time" required); light 45 s map poll only while the map is visible (owner approved, Decision #49); own-position fallback so distance is not lost when the system cache expires; `Dimens.CodeLetterSpacing`; spacing rules and consistency status in `04-design-system.md`.
- Verified on emulator by looking: map, Profile, linked page, forced location page; dark mode and font 1.5 (map, Profile); 360dp width and a 30-character name without spaces.

**Status:** 🟡 In progress

**Notes:** map tiles stay light in dark theme; photo picker and the other forms with the keyboard open are not yet checked.

- Moving/stationary status (backend + map panel), History, Widget done; see autonomous-decisions.md and manual-test-plan.md.


## 2026-12-10 - Agent - Mockup 3.2 alignment

**Done:** single focus button, Live Stop (`DELETE /live` + Android), one History trail, onboarding name step and notification dialog, per-app language, toast and modal styling. Build, detekt, ktlint, unit and backend tests pass.

**Status:** In progress

**Notes:** onboarding and Live Stop still need a manual look; see revision-log entry of the same date.


## 2026-12-10 - Agent - FCM wake-up push

**Done:** backend FCM sender, token endpoints and storage, wake-ups on live request, place event and low battery; Android messaging service and token registration; owner guide `fcm-setup.md`. Backend `go test ./...` and Android ktlint, detekt, unit tests and assembleDebug pass.

**Status:** In progress

**Notes:** not yet tried with a real push. Owner must set the env var, deploy, and test live with the partner app closed (see fcm-setup.md). Check that a live item shows a notification only as Decision #14 allows.
