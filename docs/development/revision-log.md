# Revision Log — Nearly

**Status:** Living document · **Related:** [roadmap.md](roadmap.md), [checklist.md](checklist.md), [work-log.md](work-log.md)

Log for **statements, concept revisions, or new decisions** that arise DURING development — not progress (that is [work-log.md](work-log.md)). Continues the pattern of the spec's Decision History, which records decisions made before coding.

## When an Entry Is Mandatory

- The user states something that changes or clarifies an existing requirement.
- A developer/agent finds an ambiguous/contradictory requirement while implementing (DO NOT assume; ask first, then log the answer).
- A technical design decision deviates from [docs/architecture/](../architecture/).
- Scope changes.

**Mandatory order:** ask/clarify → get answer → log here → ONLY THEN continue coding. Never code first and log later "for formality".

## After Logging

An entry MUST be propagated to the source documents:
- Business requirement change → update the PRD module + add a Decision History entry in the spec.
- Data/architecture change → update whichever affected architecture documents exist (ADR, overview, and the data-model or flow documents if the project has them).
This file is a chronological INDEX pointing to those changes, not a substitute for them.

## How to Fill (newest first: insert new entries at the TOP, below the `---`)

```markdown
## YYYY-MM-DD — <short topic>

**Type:** decision · scope change · dropped/not-applicable document or section · assumption withdrawn · other
**Context:** what was being done when this came up.
**Statement/revision:** exactly what was stated or changed (quote if relevant).
**Decision:** the outcome.
**Documents updated:** links to PRD/architecture/spec files touched.
**Code impact:** files/modules to adjust (if code already exists).
```

-----

## 2026-12-12 — Accounts with Google/email, no recovery key (owner-decided, slice D)

**Type:** decision · scope change · assumption withdrawn (#22)
**Context:** Slice D of release 1.2.
**Statement/revision:** Owner chose: both Google and email; old (recovery-key) accounts are discarded, everyone signs up again; recovery key removed; forgot password wanted; SMTP taken from the owner's Laravel project `.env` (from-name changed to Nearly), used locally now and on the server later (owner adds it there).
**Decision:** See spec Decision #62. Email sign-up: password + 6-digit code. New libraries: bcrypt (`golang.org/x/crypto`, small, free); Android Credential Manager + Google ID helper (needed for Google sign-in, no analytics). The SMTP password never enters the repository; the local copy is in the gitignored `scripts/.env.dev`. Google Client ID is not available yet, so the Google button stays hidden until `nearly.googleClientId` (Android) and `GOOGLE_CLIENT_ID` (server) are set.
**Documents updated:** spec #22 note and #62, PRD 01, this log.
**Code impact:** migration `00011_accounts.sql`, `internal/auth`, `/auth/*` routes, removal of `POST /accounts` and `POST /devices/recovery`; Android sign-in/sign-up screens replace welcome + recovery key.

-----

## 2026-12-11 — Settings menu and in-app update (owner-decided, release 1.2)

**Type:** decision · scope change
**Context:** Release 1.2 adds a Settings screen and a self-update path for sideloaded builds.
**Statement/revision:** Owner asked for a Settings menu (notifications, theme, language, about) and a "Check for updates" button (slice C); asked to proceed without waiting for approval, except slice D.
**Decision:** (1) Settings: per-user notification switches stored server-side (`GET/PUT /settings`), theme (light by default, dark/system opt-in), language, default place radius, backup reminder. See spec Decision #60. (2) Update: public `GET /app/version` (404 until a release file is configured via `NEARLY_APP_RELEASE_FILE`), checked once when the app opens and on the "Check for updates" row (no polling); dismissible dialog; APK downloaded over HTTPS (no cross-host token), SHA-256 verified, then the system installer opens (`REQUEST_INSTALL_PACKAGES`). See Decision #61. (3) No new third-party library. (4) Server configuration for the release file and hosting the APK is the owner's step (rule 10).
**Documents updated:** spec #60, #61; [release plan](../plans/release-1.2.md); this log.

-----

## 2026-12-11 — Place icon stored in the backend, icon-only picker (owner-decided, in progress)

**Type:** decision · scope change
**Context:** The Home/Work/Cafe/Other chips in the place dialog were only a shortcut (places store no type), so the list and map showed one generic pin while the mockup showed per-type icons.
**Statement/revision:** "kita simpan iconnya di backend, di frontend kita sajikan input icon yang sifatnya opsional ... defaultnya menampilkan beberapa tapi ada button show all ... tetap opsional ... home, work, cafe dan other itu tidak perlu tulisannya, jadi full icon ... input yang lainnya tetap". "oke, catat itu ke revisi, jangan progress dulu".
**Decision:** (1) Places get an optional `icon` field in the backend: a short key such as `home` or `cafe`, empty means the generic pin; the server validates it against an allowed list. (2) The place dialog shows an icon-only row (no text) with about 6 common icons by default (home, work, cafe, food, shopping, generic pin) and a "Show all" control for the full set (about 30–40); choosing is optional. (3) Choosing an icon no longer fills in the name. (4) The app maps the key to an icon; an unknown key falls back to the generic pin. (5) Existing places stay valid (empty icon). (6) Other dialog inputs are unchanged. (7) Confirmed by the owner: the map pin also uses the chosen icon, as do the list and the place card.
**Documents updated:** [roadmap.md](roadmap.md) slice A, mockup `html-playground/redesign-mockup-v3-2.html` (icon-only picker: 6 common icons by default, "Show all" for 10 more, 40 px icon chips, tap the selected icon again to clear, no name auto-fill, chosen icon used on list, place card and map pin; the final set will grow to about 30–40 icons), this log. PRD 03 US1 and spec Decision #58 were updated when slice A started.

**Progress (slice A, part 1):** backend migration `00008_place_icon.sql` (nullable `icon`), a fixed list of 16 keys validated server-side (unknown key → 400), `icon` and `created_by_me` in the places API, flow test added; Android model, picker in the place dialog (6 defaults + "Show all", tap again to clear), places list with the chosen icon and icon-only area/creator meta. The creator is shown as "You" / "Partner" (the API returns `created_by_me`, not a name). Still to do in slice A: manual check on the emulators.

**Progress (slice A, part 2):** places load on the map once when it returns to the front (no new timer). Pins use the chosen icon (generic pin when none); radius circles are hidden by default with a round toggle in the top bar; tapping a pin shows a place card (icon, name, area, creator, Edit, close); tapping a place in the list opens the map focused on it, and Edit/delete now live on the map card. Compile and unit tests pass; not yet tried on an emulator.
-----

## 2026-12-11 — Own-position card: remember folded/open state (owner-decided, planned for slice B)

**Type:** decision · behavior detail
**Context:** The map's info sheet is open by default. The owner asked how it should behave across visits.
**Statement/revision:** "tambahkan di kartu diri, meskipun defaultnya card info di menu map itu terbuka, tapi jika state terakhirnya tertutup maka ya tetap tertutup, begitu sebaliknya, pun baru aplikasi dibuka baru ikut ke default lagi".
**Decision:** The map info card is open by default. Folding or opening it is remembered while the app stays open (leaving the map tab and coming back keeps the last state). A fresh app start goes back to the default (open). Applies to the info card in slice B (own card with profile photo/initials on my dot).
**Documents updated:** this log. PRD 02 and the mockup to be updated when slice B starts.
**Code impact:** none yet. Later: hoist the `folded` state in `PartnerMapScreen.kt` out of the composable so it survives tab switches (process-level, not saved to disk).

-----

## 2026-12-11 — Bug: repeated "partner arrived" notifications (found in old build, planned)

**Type:** bug (no PRD behavior change)
**Context:** On an old build the partner stayed home (status "Diam · 3 j" was correct), yet the owner kept getting "Pasanganmu tiba di rumah".
**Cause (read from code, not yet reproduced):** `GeofenceManager.register()` removes and re-adds all geofences every ~15 min (`LocationWorker` → `syncFromServer()`) and on each places load. `GeofencingRequest` has no `setInitialTrigger`, so the default `INITIAL_TRIGGER_ENTER` fires ENTER at once when the phone is already inside. `GeofenceReceiver` posts it to `/places/events`, and the backend sends "arrive" with no duplicate check.
**Planned fix:** (1) `setInitialTrigger(0)`; (2) re-register only when the place list actually changed; (3) backend ignores `arrive` when the last event of that user and place is already `arrive` (and the same for `leave`). Add a backend test for (3).
**Documents updated:** this log. PRD 03 states "arrive" means entering a place; no wording change needed.
**Code impact:** none yet. Later: `GeofenceManager.kt`, `PlacesViewModel.kt`, `location/controls.go` and storage (last-event state), flow test.

-----

## 2026-12-11 — Intensive notification testing after the revisions (owner-directed, planned)

**Type:** test plan
**Context:** The owner asked for intensive notification testing, done after all release 1.2 revisions are finished.
**Statement/revision:** "nanti juga test secara intens ya notifikasinya, catat itu di revisi, test after-nya revisi".
**Decision:** After the revisions (including the repeated-arrival fix above), run an intensive manual test of all four alerts on two devices: arrive, leave, low battery, live request. Cover at least: partner staying inside a place for hours with no repeat "arrive", real enter/leave, app closed or killed, phone idle (Doze), offline then back online (inbox delivered once, not twice), notifications turned off in settings, alert switches per type. Record results in the work-log.
**Documents updated:** this log.
**Code impact:** none (test task).

-----

## 2026-12-11 — User Settings menu and later owner panel (owner-directed, planned)

**Type:** scope change (new behavior; PRD and spec to be updated before coding)
**Context:** Many values are hardcoded. Owner: "yang memungkinkan di pengaturan user maka masukkan ke pengaturan user" and "nanti kita buat panel khusus untuk diriku untuk mengatur yang hardcode2 itu... NANTINYA juga akan dibuat dinamis".
**Decision (part 1, release 1.2):** Add a Settings menu. Existing Profile and Connection screens stay; Settings holds the new items:
- Alerts: on/off per type (arrive, leave, low battery, live request); low-battery threshold (now fixed at 15%). Stored on the server per account, because the backend decides whether to send the alert.
- Default radius for a new place (now 150 m; limits 50–2000 m stay).
- Pause choices (now 1 h / 3 h / until 06:00) and GPX backup reminder (now every 30 days, can be turned off). On the phone only.
- Theme: light / dark / follow system (now forced light). On the phone only.
- Location-history retention (already exists, moved or linked here).
- About: app version and update check (slice C).
**Backend impact:** a per-user settings record (alert switches, low-battery threshold) with validated limits; the mailbox skips alerts the receiver switched off. Phone-only values stay in local preferences.
**Built (2026-12-12):** `GET/PUT /settings` (switches, threshold 5–50), migration 00010; the receiver's switch filters the mailbox, the sender's threshold drives the low-battery alert. Android `SettingsPage` (gear on the map top bar), `LocalSettings` (default radius 50–2000 m, GPX reminder switch, theme Light default / Dark / System, live-alert mirror). The pause options already offer fixed choices and stay as they are; the privacy-policy row waits until a policy page exists; "Check for updates" arrives with slice C.
**Decision (part 2, after everything else is done):** An owner-only panel for the hardcoded values that are NOT user settings (nothing listed in part 1 goes here): work interval (15 min), map poll (45 s), live interval/duration (15 s / 5 min), geofence responsiveness (5 min), last-fix age and GPS timeout, "stationary" dwell time (10 min), "stale" age (30 min), movement window (12 h), future-time skew (5 min), max retention (180 days), max places (50), name lengths (30/40), radius limits (50–2000 m), upload batch (100), photo size (256 px / 200 KB), link-code TTL (10 min), network timeouts (geocode 4 s, FCM 10 s). Values live in the database table `app_config` with NO min/max limits (owner decision: "buat agar tanpa batas saja"); the owner is trusted. Each row carries description fields so the panel can explain every value. Fields of `app_config`: `key` (PK), `value`, `value_type` (int/float/text/bool), `unit`, `default_value` (for "reset"), `label`, `description`, `example`, `warning`, `group`, `applies_to` (backend/android/both), `updated_at`; texts are seeded by the migration. Optional later: `app_config_history`. Android receives `android`/`both` values with the existing 15-minute sync (no new polling). The panel should still warn, not block, when a value touches spec Decisions #6, #23, #30. Access, routes and ports need the owner's answer first (shared VPS, AGENTS.md rule 10); open question: separate web page or hidden screen.
**Documents updated:** this log. PRD, spec Decision History and checklist to be updated when each part starts.
**Code impact:** none yet.

-----

## 2026-12-11 — Live request: countdown end and no movement while live (owner-reported, planned)

**Type:** bug + behavior question
**Context:** Owner, requesting my partner's live position: (1) at 0:00 the button does not switch back until tapped again (as "stop"); (2) during live the partner's dot does not move until a manual refresh; the owner expects a light app normally, but smooth movement in live mode.
**Findings (from code, not yet reproduced):**
1. The button shows "stop" while `liveClock != null`. `liveUntil` in `MapControlsViewModel.trackLive` is cleared only by a coroutine `delay(...)`, not derived from the wall clock. `delay` uses the monotonic clock, so it stalls when the screen is off or the phone dozes, while the countdown text already shows 0:00 from wall time. How the partner's phone ends the session (`LiveService`: 15 s interval, 5 min cap or server `liveUntil`) is not checked on a real device.
2. The map polls only every 45 s (`MAP_POLL_INTERVAL_MS`, Decision #49) and the partner dot is placed, not animated. The partner phone sends a point every 15 s in live, but the requester does not fetch it faster.
**Planned fix:** (1) derive "live is running" from `Instant.now() < liveUntil`; when the countdown reaches 0 (and on resume) the state flips by itself, so the button returns without a tap. (2) Owner-approved: during a live session the partner phone sends a point every 5 s (own value, e.g. `LIVE_SEND_INTERVAL_MS`) and the requester's phone polls every 5 s (a separate value, `LIVE_POLL_INTERVAL_MS`), both only for the session (max 5 min) and only while the map is visible; the dot moves with an animation between points. Both values are candidates for the future owner panel. Owner wish: truly real-time; option to evaluate later is a server push stream (SSE/WebSocket) instead of polling, which needs an owner decision on server/ports (rule 10) and battery impact.
**Owner decision (2026-12-11):** polling in live is allowed ("poin 2 ya, boleh"), at 5 s for both sides. Spec Decisions #6/#30/#49 and PRD 05 to be updated when this is built (live interval was 15 s).
**Revised owner decision (2026-12-11, later):** both transports are built. (a) Polling, the default: partner phone sends every 2 s (`LIVE_SEND_INTERVAL_MS`), requester polls every 1 s (`LIVE_POLL_INTERVAL_MS`), separate values. (b) SSE push stream from the server to the requester during live, built but off by default; polling remains as fallback. Switching the default to SSE happens from the future owner panel (stored in `app_config`), after benchmarking on the real server. The SSE endpoint needs an nginx location block (`proxy_buffering off`, long `proxy_read_timeout`, keep-alive ping about every 25 s for Cloudflare) on the shared VPS: per rule 10 it is not applied without the owner's go-ahead; the exact block is handed over for the owner to apply. VPS has about 957 MB RAM, so test memory and battery for both modes. Animation: continuous per-frame glide between points (no stop between points), mockup updated.
**Live rules added (2026-12-11):** 2 s send / 1 s poll is the starting default. The partner phone sends only when there is a new GPS point (no repeats; a keep-alive every few seconds when stationary). The requester polls "since the last point" and never stacks requests (skip if the previous one is still running). If a point arrives late the dot waits, it does not jump. Before the values are final, measure battery on real phones; if too costly, raise send to 3 s.
**Documents updated:** this log.
**Code impact (built 2026-12-11, polling transport; SSE is step 5):** `MapControlsViewModel.expireLive()` (wall-clock end, fixes the 0:00 button), `LiveService` (2 s send, end check every 10 s), `LocationRepository.collectAndSend(onlyIfMoved)` (skip under 2 m, keep-alive 15 s), `PartnerMapViewModel.refreshLive()` + `LiveRefreshEffect` (1 s, non-stacking, only on a new point), glide in `PartnerMapView`. Spec Decision #59, PRD 04 updated. Not yet measured: battery on real phones; the late-point "wait, do not jump" rule is satisfied because the dot only moves when a new point arrives.

-----

**Type:** scope change
**Context:** The owner sent a batch of revisions and asked to record them in the plan before any coding; the mockup was updated first.
**Statement/revision:** "oke, catat dulu revisi ini ke dokumen plan kita, jangan progress dulu".
**Decision:** Release 1.2 holds: (1) places shown on the map with area circles; (2) tapping a place opens the map focused on it; (3) Edit button per place and creator shown on the place card; (4) tapping your own point shows your details card, partner card stays default; (5) your own point is a profile circle; (6) auto update plus a Check for updates button; (7) sign up or sign in with Google, or email + password + email OTP. Open: old recovery-key accounts, recovery key fate, forgot password. No PRD behavior is changed yet; PRDs 01, 02, 03 and the spec get their updates when the owner approves the mockup, before each slice.
**Documents updated:** [roadmap.md](roadmap.md) (Release 1.2), [checklist.md](checklist.md) tracker, mockup `html-playground/redesign-mockup-v3-2.html`, this log.
**Code impact:** none yet.

-----

## 2026-12-11 — Place area circles hidden by default; creator with small user icon (owner-directed)

**Type:** decision
**Context:** Reviewing the Release 1.2 mockup.
**Statement/revision:** "lingkaran radius dari place di peta bisa di hide, defaultnya di hide saja" and "di places added by itu tidak perlu lingkaran profilnya".
**Decision:** On the map, place area circles are hidden by default and a toggle button shows them; a selected place always shows its circle. The "Added by" line on place cards is a small user icon plus text (no profile photo circle).
**Documents updated:** [roadmap.md](roadmap.md) slice A, mockup `html-playground/redesign-mockup-v3-2.html`, this log.
**Code impact:** none yet.

-----

## 2026-12-11 — Third-party SDK rule relaxed (owner-decided)

**Type:** decision
**Context:** Planning in-app auto update; the owner wanted the "no third-party SDKs" limit looser.
**Statement/revision:** "revisi batasan mengenai 'tanpa SDK pihak ketiga' ini menjadi lebih longgar, jika itu kecil dan masih gratis maka itu tidak masalah".
**Decision:** Small, free libraries are allowed; ads, analytics and tracking stay forbidden. Each new dependency gets a revision-log note.
**Documents updated:** spec Decision #57 (refines #7), AGENTS.md hard constraint #1, architecture overview, this log.
**Code impact:** none yet.

-----

## 2026-12-11 — Smaller place areas and typed radius (owner-directed)

**Type:** decision
**Context:** The owner found 100 m (the smallest chip) too wide for a single house.
**Statement/revision:** "bisakah ditambah chip 50-75 dan juga dinamis input number tapi ada keterangannya mengapa tidak dianjurkan input manual".
**Decision:** The area chips are 50, 75, 100, 150, 200 and 300 m (default stays 150 m, Decision #26). A number field accepts 50 to 2000 m (the backend's existing limits) with a note that below 100 m GPS drift can cause false arrive or leave alerts. The save button stays off while the value is outside the limits.
**Documents updated:** [PRD 03](../prd/03-named-places-and-alerts.md) (US1), this log.
**Code impact:** `ui/places/PlaceSheet.kt`, string resources (en, in). No backend change.

## 2026-12-11 — Partner pin, live sheet drag, light theme, server log (owner-directed)

**Type:** decision
**Context:** Manual testing on two phones showed the partner's profile never refreshing, a plain dot on the map, a sheet that only moved after the finger lifted, and a sheet that stayed open when the map was tapped. A production 500 on linking was also traced.
**Statement/revision:** "titik itu bukankah harusnya nama inisial bulat ... jika ada fotonya maka diganti fotonya"; "card profile partner dapat digeser"; "ketika klik map maka otomatis card ... tertutup"; "force ke light mode dulu ... jangan dihapus".
**Decision:**
- The partner's name and photo are re-read on every map refresh; the photo only downloads when its version changes (no new polling, Decision #49 unchanged).
- The partner's map pin is a round avatar (photo, or initial on the brand colour) with a white ring.
- The bottom sheet follows the finger while dragging and settles open or folded. Tapping empty map folds it; tapping the partner's pin opens it (my choice, owner may change it).
- The app is forced to light mode (`FORCE_LIGHT_THEME` in `Theme.kt`); dark theme code and the night widget colours are kept in `android/app/disabled/`.
- Backend logging of all events with 7-day deletion is Decision #56. The database connection now always sets `parseTime=true` because production's DSN lacked it (fixes the 500 on redeeming a link code).
**Documents updated:** this log.
**Code impact:** `ui/map/*` (AvatarMarker, PartnerMapView, PartnerSheet, PartnerMapScreen, PartnerMapViewModel), `data/ProfileRepository.kt`, `data/network/NearlyApi.kt`, `ui/theme/Theme.kt`, `backend/internal/storage/store.go`.

## 2026-12-10 — UI redesign direction approved (mockup v3-2) and design tokens

**Type:** decision
**Context:** The owner asked for a visual redesign and reviewed HTML mockups in `html-playground/` (v1 to v3-2, kept out of the app). The owner approved the v3 look (plum palette, pill buttons, filled icons) as rebuilt on one token set in `redesign-mockup-v3-2.html`, and asked to start the Kotlin work "based on tokens". The owner also said animation is fine and new UI strings (English and Indonesian) will be added as the work goes.
**Statement/revision:** "gunakan redesign-mockup-v3-2.html ... pastikan berbasis token tetap"; "mengenai animasi tidak ada masalah, pun juga string ... kita tambahkan nanti"; if a mockup needs new tokens, create them and base everything on tokens.
**Decision:**
- Token rule stays: screens use only `ui/theme` tokens. New tokens were added for what the mockup needs: status colours (moss, amber, berry), a "self" colour (sky), a strong control border, extra space/icon/avatar/hero sizes, a 4-size 2-weight type scale (12/16/24/48 sp; 400/600), and motion durations.
- Type scale change: title 26 sp bold becomes 24 sp semibold; secondary text 14 sp becomes 12 sp captions where it is a caption, 16 sp where it is body.
- Navigation: Map, Places and History become three bottom tabs; Profile and Connection stay as round buttons on the map's top bar (replaces the Places and History round buttons of Decisions #51/#52; their other behaviour is unchanged).
- Pausing moves into a "Sharing on" pill at the top left; "Ask for live position" becomes the one filled button on the map panel (live behaviour of PRD 04 unchanged).
- Motion is allowed and uses the new duration tokens; it must stop under the system reduced-motion setting.
- Delivered in slices. Slice 1 (this change): tokens, theme, bottom navigation, and the map screen. Later slices: Places, History, Profile and Connection, pairing and onboarding screens, dialogs, widget.
- Not changed: PRDs behaviour, data model, backend. Partner name and photo are not loaded by the app yet, so the panel shows the generic partner label and initial.
**Documents updated:** [spec](../spec/specification.md) (Decision #54), [PRD 02](../prd/02-location-and-map.md) (US3 layout line), [design system](../architecture/04-design-system.md) (section 7, tokens and redesign), [manual test plan](manual-test-plan.md) (section 10), [checklist](checklist.md) (tracker row), this log.
**Code impact:** `ui/theme/*` (Color, Dimens, Type, new Motion, Theme), new `ui/components`, `ui/pairing/PairingScreen.kt`, `ui/map/*`, `ui/profile/Avatar.kt`, string resources (en, in).

## 2026-12-10 — Location "all the time" is required (owner)

**Type:** decision
**Context:** Open question from the permission gate.
**Statement/revision:** Owner: "izin all the time wajib".
**Decision:** The forced location page blocks until access is "all the time": step 1 asks while-using, step 2 (own title and text) sends the user to settings on Android 11+. Verified on Device 2 by revoking background access.
**Documents updated:** [PRD 02](../prd/02-location-and-map.md) US3, [04-design-system](../architecture/04-design-system.md) 2.3.
**Code impact:** `PairingScreen.kt`, `LocationPermissionStatus.kt`, strings.

-

## 2026-12-10 — Profile from the map, centered text, location timeout (owner-directed)

**Type:** correction
**Context:** Owner reviewed the screens: Profile must be reachable from outside Connection, text must be centered, and the partner point never appeared after re-linking.
**Statement/revision:** The map shows two round icon buttons at the top right: Profile (left) and Connection (right). Connection no longer has an Edit profile button; Back from Profile returns to the map. Map panel and linked page text are centered. `LocationSource.currentFix()` now gives up the fused request after 15 s and falls back to the platform last location, because the fused request could hang (for example after the dev script force-stops Play services) and nothing was sent. The owner also pointed to the Kantong Ajaib design system (latest `main`); its rules (not components) are written in design system 2.2.
**Decision:** As stated. Points of an unlinked pair are not shown after re-linking (by design); a new send is needed.
**Documents updated:** [04-design-system](../architecture/04-design-system.md) 2.2.
**Code impact:** `ui/map/PartnerMapScreen.kt`, `ui/pairing/PairingScreen.kt`, `PairingContent.kt`, `data/location/LocationSource.kt`, strings (`map_profile`).

---

## 2026-12-10 — Profile implementation choices

**Type:** decision
**Context:** Building PRD 01 US2 (spec Decision #52).
**Statement/revision:** Photos are decoded with the platform `ImageDecoder` (handles rotation, no new dependency). The profile endpoints live in their own Retrofit interface `ProfileApi` (detekt function limit). The profile step is a new state `NeedsProfile` shown after account creation and whenever an account has no name. The photo is uploaded as soon as it is picked; the name is saved with the button. The photo is cached in memory only for now.
**Decision:** As stated; no PRD behaviour changed.
**Documents updated:** [codebase-map](codebase-map.md), [work-log](work-log.md).
**Code impact:** `ui/profile`, `data/ProfileRepository.kt`, `data/PhotoEncoder.kt`, `data/network/NearlyApi.kt`.

---

## 2026-12-10 — Forced location step and separate profile page (owner-directed)

**Type:** correction
**Context:** The first profile build put the edit form and the permission card on the Connection page, breaking one focal point per screen. The owner asked for the permission to be its own forced page after the name step, and the profile to be its own page.
**Statement/revision:** Order is now account, recovery key, name, a full "Share where you are" page, then link or map. The page blocks everything until at least "while using the app" is granted; "all the time" is still asked right after but never blocks. Connection only has an "Edit profile" button that opens a separate profile page (Back returns to Connection).
**Decision:** As stated. Gate checks "while using" only; confirm with the owner if "all the time" should also be required.
**Documents updated:** [work-log](work-log.md).
**Code impact:** `ui/pairing/PairingScreen.kt`, `PairingContent.kt`, `ui/location/LocationPermissionStatus.kt` (`rememberLocationPermission`, `LocationRequiredContent`), `HeroIcon.kt`.

---

## 2026-12-10 — Automatic first send and own-only map (owner-directed)

**Type:** decision
**Context:** The owner asked why the debug button was needed to share a first position, and wanted the map to show only the user's own point while the partner has not shared yet.
**Statement/revision:** Once linked and location access is granted, the app queues one immediate send (`LocationScheduler.syncNow`, one-time work) on top of the 15-minute run; no polling is added. If the partner has no point yet but this phone has a recent fix, the map shows only the own point with the message "Your partner hasn't shared a location yet." A linked account always finished the name and location steps first, so a half-set-up partner cannot be in the link.
**Decision:** As stated; the debug button stays for development only.
**Documents updated:** [work-log](work-log.md).
**Code impact:** `data/location/LocationScheduler.kt`, `ui/location/InitialLocationViewModel.kt`, `ui/map/*`.

## 2026-12-10 — Button rules written down, lighter actions (owner-directed)

**Type:** decision
**Context:** The owner found full-width buttons everywhere and asked that the rules from `design-principles` (ferdy-craft) be written into the project so they are not forgotten.
**Statement/revision:** One filled primary per screen; secondary actions use icons when clear (Refresh, Open in Maps, Edit) or text buttons at natural width (Unlink in error color, debug, Back). Rules added as section 2.1 of the design system. New dependency `androidx.compose.material:material-icons-core` (AndroidX, free, BOM-managed) for the icons. Dev script gets menu `L` (random Indonesian locations).
**Decision:** As stated. No `.design-principles/` folder created.
**Documents updated:** [design system](../architecture/04-design-system.md), [local-testing](local-testing.md).
**Code impact:** `ui/map/PartnerMapScreen.kt`, `ui/pairing/PairingContent.kt`, `DebugLocationViewModel.kt`, `ui/theme/Dimens.kt` (`IconInline`), `libs.versions.toml`, `app/build.gradle.kts`.

---

## 2026-12-10 — Richer map, profile, idea backlog (owner-directed)

**Type:** decision
**Context:** After seeing the full-screen map the owner asked for a line and distance between points, per-person icons, tappable points and a richer main screen, comparable to Love8 and its premium tier. A feature survey of Love8, Life360, Google Location Sharing, Between and Locket was done.
**Decision:** Spec Decisions #52 and #53. Profile (required name, optional photo, initials fallback) is made after account creation, before the link code (PRD 01 US2). Map gets line, distance label, detail cards, focus buttons, dark style (PRD 02 US3). Photos: 256 px JPEG, server limit 200 KB, stored as files on the VPS, documented only for now. Other ideas are proposals in the PRD of the module that owns the data. "Approximate location" declined. Duplicate check (2026-12-10): low-battery reminder and live-mode speed already exist in PRD 05, and the widget already shows distance, so they were removed or reduced (widget photo only).
**Docs updated:** spec #52 and #53, PRD 01 US2, PRD 02 US3, proposals in PRD 03, 04, 05, 07, 08.

## 2026-12-10 — Linked screen split: full-screen map, Connection page

**Type:** decision (owner-directed)
**Context:** Slice 3 stacked the header, map, distance, buttons, permission card, debug and Unlink on one page. The owner asked for the design-principles split (one focal point per screen).
**Decision:** Once linked, the app opens a full-screen map with one bottom panel (distance, age, Open in Maps, Refresh). A "Connection" pill opens the previous "You're linked" page (permission card, Unlink, debug) with "Back to map". Plain in-memory state, no new navigation dependency. Reload on resume and Refresh only; no new polling.

## 2026-12-10 — Module 02 map: MapLibre Native, MapTiler, "Open in Maps"

**Type:** decision
**Context:** Starting slice 3 (map). The owner wants a light, cool-running map with street and place names like Google Maps, and asked whether a link could open the point in a maps app to cover OpenStreetMap's thinner place data.
**Statement/revision:** Owner approved: (1) MapLibre Native as the map library (new dependency) with OpenStreetMap data and MapTiler as the tile/style provider (free plan; API key kept in `local.properties`, never in the repository); (2) an "Open in Maps" button that hands the partner's point to the maps app installed on the phone through the Android `geo:` intent, with an OpenStreetMap web link as fallback when no maps app exists. Nothing is sent by Nearly itself; the coordinates go only to the app the user picks, only when the button is tapped.
**Decision:** Adopted as stated. Refines spec #41 (provider chosen); adds spec #50. No Google Maps SDK, no analytics, no polling on the map. The map redraws only on interaction or when new data arrives.
**Documents updated:** [specification.md](../spec/specification.md) (#50), [02-location-and-map.md](../prd/02-location-and-map.md), [00-tech-stack-adr.md](../architecture/00-tech-stack-adr.md), [99-open-questions-and-assumptions.md](../prd/99-open-questions-and-assumptions.md).
**Code impact:** `android/gradle/libs.versions.toml`, `android/app/build.gradle.kts`, `local.properties` key `nearly.mapKey` (gitignored), new map screen and `GET /locations/partner` client.

---

## 2026-12-09 — Module 02 Android: location, scheduling, queue, permission

**Type:** decision
**Context:** Slice 2 (power-saving collection) needs new Android dependencies, which require owner approval.
**Statement/revision:** Owner approved: FusedLocationProvider (`play-services-location`, free to use; needs Google Play services on the phone), WorkManager for the ~15-minute schedule, Room for the offline point queue, and a permission flow that asks "while using the app" first, then "Allow all the time" (background) from an explanation screen.
**Decision:** Adopted as stated. No analytics/ads SDKs added; the only Google dependency is the location API already named in the ADR.
**Documents updated:** this log (ADR already lists FusedLocationProvider).
**Code impact:** `android/gradle/libs.versions.toml`, `android/app/build.gradle.kts`, manifest permissions, new location collection and queue code.

## 2026-12-09 — Module 02: confirmed assumptions and build order

**Type:** decision
**Context:** Starting Phase 1 module 02 (Location & Map); PRD 02 had three `(assumed, confirm)` items.
**Statement/revision:** Owner confirmed (1) at a marked place the place name is shown, elsewhere the address; (2) looked-up addresses are cached and looked up only for displayed points; (3) build order: backend store/read of location plus tests, then Android power-saving collection, then map with distance and old label, then address.
**Decision:** All three adopted as assumed. The "(assumed, confirm)" markers in PRD 02 and the data model are resolved.
**Documents updated:** [02-location-and-map.md](../prd/02-location-and-map.md), [02-data-model.md](../architecture/02-data-model.md).
**Code impact:** new backend location store/API (next), then Android.

## 2026-12-09 — Visual direction: indigo, soft gradient, rounded cards

**Type:** decision
**Context:** The Pairing screen looked plain white; the owner asked for a more modern but still simple look.
**Statement/revision:** Owner chose: indigo as the one accent color, "soft" style (faint gradient background, icon in a circle, flat layout with no per-section cards; only the code display is a card), no dynamic color, and a global theme that other screens will reuse.
**Decision:** Fixed brand palette (light and dark, following the system) in `ui/theme/Color.kt` and `Theme.kt`; shapes 12/20/28dp; pill buttons 56dp high; a centered header (icon, title, subtitle) on each screen. Split cards looked like a web dashboard on mobile, so sections sit directly on the background. Dynamic color is turned off.
**Documents updated:** [04-design-system.md](../architecture/04-design-system.md).
**Code impact:** `ui/theme/*`, `ui/pairing/*` (split into screen, content, components, hero icon), `res/values*/strings.xml` (`pairing_or`).

## 2026-12-09 — Visual direction revised: soft plum/orchid, centered content, dialog

**Type:** decision
**Context:** The indigo look was still rejected; the owner supplied a reference image (soft plum and orchid on a pale lilac background) and then asked why content hugged the top and why the unlink confirmation came from the bottom.
**Statement/revision:** Replaces the indigo/gradient entry above. Owner chose: plum primary with orchid accents on a pale petal background (no gradient), pill buttons, a white code panel with a hairline border, content centered vertically, and a centered AlertDialog for unlink confirmation instead of a bottom sheet.
**Decision:** Palette and tokens in `ui/theme/` updated; the countdown moved into the code card caption (no separate chip); Unlink is a small red text button. No behavior or polling change. A partner name/avatar on the linked screen was proposed but not built: it needs data the backend does not return (would change PRD 01).
**Documents updated:** [04-design-system.md](../architecture/04-design-system.md).
**Code impact:** `ui/theme/*`, `ui/pairing/*`.

## 2026-12-09 — Pairing screen design pass and two UI languages

**Type:** decision
**Context:** The owner asked for a design pass on the Pairing screen; the design system document is still "Not decided".
**Statement/revision:** Owner chose: apply all findings, UI in both English and Indonesian ("dual bahasa"), and show a local expiry countdown.
**Decision:** Use Material theme roles with no new colors (visual direction stays undecided); UI text goes through `strings.xml` with `values-in` for Indonesian. The countdown is local only (no polling change). Unlinking asks for confirmation. The raw pair id is no longer shown.
**Documents updated:** [04-design-system.md](../architecture/04-design-system.md) §5.
**Code impact:** `ui/pairing/*`, `ui/theme/Dimens.kt`, `ui/theme/Type.kt`, `res/values*/strings.xml`.

## 2026-12-09 — Auto-update of the link-code screen

**Type:** decision
**Context:** Manual emulator test: after the partner redeemed the code, the creator's screen stayed on "Link with your partner" until the app was reopened. The owner asked for it to update by itself.
**Statement/revision:** "seharusnya itu otomatis ... toh itu kan tidak memakan banyak resource saat di layar itu". Owner chose: light polling only while the code screen is visible.
**Decision:** Poll `GET /pairs/me` every ~3 s only while the code screen is visible (app in foreground) and the code is valid; stop on background or expiry. Narrow exception to Decisions #6/#30.
**Documents updated:** [PRD 01](../prd/01-pairing-and-account.md), spec Decision #47.
**Code impact:** `PairingScreen.kt`, `PairingViewModel.kt` (`checkRedeemed`).

## 2026-12-09 — Auto-update of the paired screen after the partner unlinks

**Type:** decision
**Context:** Manual emulator test 1 (unlink): B unlinked and returned to the link screen, but A stayed on "You're paired" until the app was reopened.
**Statement/revision:** "harusnya juga polling teratur seperti konsep tadi saat satunya paired tadi lho". The owner wants the same light polling as Decision #47.
**Decision:** Poll `GET /pairs/me` every ~3 s only while the paired screen is visible (app in foreground); on "no pair" return to the link screen. Stops in the background. Extends the exception in Decision #47.
**Documents updated:** [PRD 01](../prd/01-pairing-and-account.md), spec Decision #48.
**Code impact:** `PairingScreen.kt`, `PairingViewModel.kt` (`checkStillPaired`).

## 2026-12-09 — Polling rule clarified

**Type:** decision
**Context:** The owner explained what the "no constant polling" rule is meant to cover.
**Statement/revision:** "proses polling ini diperbolehkan jika memang itu berpotensi untuk kemudahan user, aku melarang polling terus terusan adalah pada menu utama app nya ... sebaiknya hal polling ini selalu ditanyakan ke user/developer/aku".
**Decision:** The ban covers the main screen (location, widget, sync). Light polling on other screens is allowed while the screen is visible, but must always be asked to the owner first.
**Documents updated:** [AGENTS.md](../../AGENTS.md) constraint 3, spec Decision #49.
**Code impact:** none.

## 2026-12-09 — Pairing & Account schema reworked for F4/F5

**Type:** decision
**Context:** Building F4 (unlink) and F5 (move to a new phone) on the schema from the earlier entry (`users.pair_id`) could not express "both former partners keep access to a pair after unlinking, and either can join a new pair right away" (spec Decision #46) — a mutable `pair_id` on `users` can only ever point at one pair.
**Statement/revision:** Replaced `users.pair_id` with an append-only `pair_members (pair_id, user_id, joined_at)` table. A user's current, active pair is found by joining to `pairs` where `unlinked_at IS NULL`; unlinking sets `unlinked_at` and leaves the membership row in place. This was a pre-merge schema edit (migration `00001` rewritten in place, local dev/test databases dropped and recreated), not a new migration, since nothing outside this development machine depended on the earlier version yet. Also added `UNIQUE` on `users.recovery_key_hash` (needed for F5's lookup) and dropped the unused `BINARY`/`pair_id` leftovers.
**Decision:** Proceed with F4 (`DELETE /pairs/me`) and F5 (`POST /devices/recovery`) on this schema. Documented a forward-looking note in the data model for Location & Map and History: store `pair_id` on each data row at write time, not derived later through a user's current pair.
**Documents updated:** [02-data-model.md](../architecture/02-data-model.md), [01-architecture-overview.md](../architecture/01-architecture-overview.md), [codebase-map.md](codebase-map.md), [roadmap.md](roadmap.md), [checklist.md](checklist.md).
**Code impact:** `backend/internal/storage/migrations/00001_pairing_and_account.sql` (rewritten), `backend/internal/storage/pairing.go`, `backend/internal/pairing/service.go`, `backend/internal/httpapi/pairing.go`, `backend/internal/httpapi/server.go`.

## 2026-12-09 — Re-pairing after unlink answered

**Type:** decision
**Context:** F4 (unlink) could not be built without knowing whether a former partner may link with someone new right away, or must wait out the retention period.
**Statement/revision:** The owner answered: either former partner can link with someone new right away. The old pair's data is unaffected and stays readable by both former partners until retention ends (unchanged, spec Decisions #32, #36).
**Decision:** Spec Decision #46 added; proceed to build F4 on this basis.
**Documents updated:** [spec](../spec/specification.md), [PRD 01](../prd/01-pairing-and-account.md), [open-questions log](../prd/99-open-questions-and-assumptions.md).
**Code impact:** `backend/internal/storage`, `backend/internal/pairing`, `backend/internal/httpapi` (F4/F5, next entry).

## 2026-12-09 — Pairing & Account (PRD 01) schema and API designed

**Type:** decision
**Context:** Implementing F1–F3 of PRD 01. [01-architecture-overview.md](../architecture/01-architecture-overview.md) said the request/response shapes were "not decided yet", and [02-data-model.md](../architecture/02-data-model.md)'s entities were only a proposal (no PAIR_SETTINGS detail, no code/token storage).
**Statement/revision:** Designed and built: `POST /accounts` (create account, F1), `POST /pairs/links` + `POST /pairs/links/redeem` (link by code, F2), `GET /pairs/me` (a user can only read their own pair, F3). Device token, link code, and recovery key are all high-entropy random secrets, stored as a SHA-256 hash (not bcrypt — that is for user-chosen passwords, which these are not). `pair_settings` was merged into `pairs.retention_days` rather than kept as a separate 1:1 table. User/device/pair ids are `CHAR(36)` UUID strings, not `BINARY(16)`. F4 (unlink) and F5 (move to a new phone via the recovery key) were left out of this change — F4 raises an undecided question (can a user who unlinks pair with someone new?) that is not in the PRD or open-questions log, and F5 is a separable, self-contained addition; both are better as a focused follow-up than folded into an already-large first slice.
**Decision:** Proceed as above; ask the owner about re-pairing-after-unlink when F4 is built, rather than guessing now.
**Documents updated:** [01-architecture-overview.md](../architecture/01-architecture-overview.md), [02-data-model.md](../architecture/02-data-model.md), [codebase-map.md](codebase-map.md), [roadmap.md](roadmap.md), [checklist.md](checklist.md).
**Code impact:** `backend/internal/storage` (migration + `PairingStore`), `backend/internal/pairing` (`Service`), `backend/internal/ratelimit`, `backend/internal/httpapi/pairing.go`, `backend/internal/config`, `backend/cmd/server/main.go`.

## 2026-12-09 — VPS deployment deferred; develop against a local database

**Type:** scope change
**Context:** Phase 0's remaining items (VPS firewall/database user, `nearly.ferdyhape.com`/Cloudflare, FCM) all need the owner's server/account access and were blocking further backend work.
**Statement/revision:** The owner chose to skip the VPS/Cloudflare/FCM setup for now and develop against a local MySQL 8 database instead, so backend modules (starting with Pairing & Account) can proceed without waiting on server access.
**Decision:** Phase 0's VPS/Cloudflare/FCM tasks stay open and deferred, not abandoned. Phase 1 backend work proceeds locally in the meantime. `backend/.env` (gitignored) holds the local `DATABASE_URL`; a dedicated `nearly_dev` MySQL user and database were created on the development machine (never the shared root account, never the production VPS).
**Documents updated:** [roadmap.md](roadmap.md), [checklist.md](checklist.md).
**Code impact:** none directly; enables the Pairing & Account work below.

## 2026-12-09 — Sample/test data approach decided

**Type:** decision
**Context:** Phase 0 roadmap task "decide how sample/test data is created" was still open; no database schema exists yet (Phase 1 builds the storage layer).
**Statement/revision:** Sample/test data will be created by a Go seed command, built alongside the storage layer when Phase 1's Pairing & Account module adds the first schema. The command refuses to run unless the database connection is local (`localhost`/`127.0.0.1`) or an explicitly named test environment, so it can never touch the production VPS database.
**Decision:** Recorded as an engineering standard in the ADR; no code yet, since there is no schema to seed.
**Documents updated:** [ADR](../architecture/00-tech-stack-adr.md), [roadmap](roadmap.md), [checklist](checklist.md).
**Code impact:** none yet; applies when Phase 1 builds the storage layer.

## 2026-12-09 — Android dependency vulnerability scan chosen

**Type:** decision
**Context:** Phase 0 roadmap task "choose and add the Android dependency vulnerability scan" was still open; backend already has `govulncheck` for the same role.
**Statement/revision:** Chose the OWASP Dependency-Check Gradle plugin (`org.owasp.dependencycheck` 13.0.0) over GitHub-native alternatives (Dependabot alerts, `actions/dependency-review-action`) because it fails the CI build directly, like `govulncheck`, without requiring GitHub Advanced Security. Configured `failBuildOnCVSS = 7.0` (high/critical only); disabled analyzers for ecosystems the project does not use and the OSS Index analyzer (it needs a separate Sonatype account). CI caches the NVD database between runs; a free `NVD_API_KEY` repo secret speeds it up further but is not required for the scan to run.
**Decision:** Plugin added to `android/app/build.gradle.kts`; CI runs `dependencyCheckAnalyze` as its own step.
**Documents updated:** [ADR](../architecture/00-tech-stack-adr.md), [roadmap](roadmap.md), [checklist](checklist.md).
**Code impact:** `android/gradle/libs.versions.toml`, `android/build.gradle.kts`, `android/app/build.gradle.kts`, `.github/workflows/ci.yml`.

## 2026-12-09 — PRD open questions answered

**Type:** decision
**Context:** The owner answered the 12 open PRD questions (cards with examples and recommendations).
**Statement/revision:** Pairing by 6-character code; no password with a recovery key; updates about every 15 minutes; old after 30 minutes; moving over 200 m; dwell after 10 minutes; place area 150 m; last used = unlocked; failed live request shows a message and last location; monthly GPX backup reminder; widget thresholds; pause durations; no notification on pause; unlink keeps data until retention ends; interaction features deferred; two users only.
**Decision:** Spec Decisions #21–#35 added. Five items remain open (see the PRD log, #27–#31).
**Documents updated:** [spec](../spec/specification.md), [PRD modules 01–08](../prd/README.md), [open-questions log](../prd/99-open-questions-and-assumptions.md).
**Code impact:** none yet.

## 2026-12-09 — Android quality tooling versions

**Type:** decision
**Context:** Adding the confirmed Hilt, ktlint, and detekt to the Android project on AGP 9.5.3 (built-in Kotlin) and JDK 25.
**Statement/revision:** Hilt needs KSP, not kapt. KSP 2.2.10-2.0.2 failed and 2.3.15 works. The stable detekt 1.23.8 cannot run on JDK 25, so the detekt 2.0 alpha is used instead.
**Decision:** Use detekt 2.0.0-alpha.7 and KSP 2.3.15. The alpha status of detekt is a known trade-off; revisit when a stable 2.x exists.
**Documents updated:** [ADR](../architecture/00-tech-stack-adr.md), [roadmap](roadmap.md), [codebase-map](codebase-map.md), [work-log](work-log.md).
**Code impact:** `android/` build files and `.github/workflows/ci.yml`.

## 2026-12-09 — Success criteria and checkpoint after Release 1

**Type:** scope change
**Context:** The owner asked what happens if Nearly does not meet its original purpose of being an alternative to Love8. The PRD had no definition of success.
**Statement/revision:** Success criteria: easy UI/UX, no hotter phone or faster battery drain, accurate and non-misleading location, reliable arrive/leave notifications, and the partner willing to use it. The partner uses Android. A checkpoint after Release 1 decides continue, adjust, or stop.
**Decision:** Spec Decisions #43–#45; success metrics in the PRD overview; checkpoint added to the roadmap and tracker; AGENTS.md says not to start Phase 2 before the checkpoint passes.
**Documents updated:** [spec](../spec/specification.md), [PRD overview](../prd/00-overview.md), [open-questions log](../prd/99-open-questions-and-assumptions.md), [roadmap](roadmap.md), [checklist](checklist.md), [design system](../architecture/04-design-system.md), [AGENTS.md](../../AGENTS.md).
**Code impact:** none.

## 2026-12-09 — Map and street address decided

**Type:** decision
**Context:** The owner asked whether Nearly shows a map and address details; neither the map provider nor addresses were decided.
**Statement/revision:** Map uses OpenStreetMap data with MapLibre and a free tile provider. The street address of the partner's latest location is shown, looked up from the exact location; the owner chose this over the recommended rounded lookup.
**Decision:** Spec Decisions #41 and #42; AGENTS.md constraint 1 now names the allowed outside services (FCM, map tiles, address lookup). The exact-coordinate lookup is recorded as a privacy trade-off.
**Documents updated:** [spec](../spec/specification.md), [PRD 02](../prd/02-location-and-map.md), [PRD 04](../prd/04-live-mode.md), [open-questions log](../prd/99-open-questions-and-assumptions.md), [ADR](../architecture/00-tech-stack-adr.md), [overview](../architecture/01-architecture-overview.md), [data model](../architecture/02-data-model.md), [AGENTS.md](../../AGENTS.md).
**Code impact:** none yet.

## 2026-12-09 — Phase 0 technology choices

**Type:** decision
**Context:** Phase 0 needed library and toolkit choices before code, as required for new dependencies.
**Statement/revision:** Go backend uses the standard library for routing plus `go-sql-driver/mysql`, `goose`, and the Firebase Admin SDK; Android uses Jetpack Compose, Glance, and Hilt; the owner installs Android Studio for the Android build environment.
**Decision:** Recorded in the ADR; dependencies are added when the code that needs them is written.
**Documents updated:** [ADR](../architecture/00-tech-stack-adr.md), [roadmap](roadmap.md), [codebase-map](codebase-map.md), [work-log](work-log.md).
**Code impact:** `backend/` skeleton and `.github/workflows/ci.yml` added.

## 2026-12-09 — Engineering standards adopted

**Type:** decision
**Context:** The owner asked to apply best practices when writing code.
**Statement/revision:** Layered structure (Android MVVM with repositories; Go handler → service → storage); automatic checks on every pull request (Go and Android linters and formatters, plus a dependency vulnerability scan); security basics (parameterized queries with input validation, rate limiting for codes and sign-in, secrets only from the environment). A "no coordinates in logs" rule was not selected and stays undecided.
**Decision:** Recorded as engineering standards in the ADR, checklist items, a Phase 0 task, and AGENTS.md constraint 11.
**Documents updated:** [ADR](../architecture/00-tech-stack-adr.md), [checklist](checklist.md), [roadmap](roadmap.md), [AGENTS.md](../../AGENTS.md).
**Code impact:** none yet.

## 2026-12-09 — Development process decided (Gate 4)

**Type:** decision
**Context:** Gate 4 intake for the roadmap, checklist, git workflow, codebase map, and agent instructions.
**Statement/revision:** Phase 0 Setup plus three release phases; one repository with `android/` and `backend/`; Conventional Commits; branch names `feat/`, `fix/`, `docs/` with squash merge; backend tests with `go test` and manual Android tests on a real phone; GitHub Actions on every pull request; agents write the work log at the end of each session; sample data for local/test use only; all 10 candidate agent constraints accepted. The release/handoff step stays unconfirmed.
**Decision:** Roadmap, checklist, git-workflow, codebase-map, and AGENTS.md written from these answers.
**Documents updated:** [roadmap](roadmap.md), [checklist](checklist.md), [git-workflow](git-workflow.md), [codebase-map](codebase-map.md), [AGENTS.md](../../AGENTS.md), [PRD README](../prd/README.md).
**Code impact:** none yet.

## 2026-12-09 — Remaining PRD questions answered

**Type:** decision
**Context:** Four of the five remaining open PRD questions were answered.
**Statement/revision:** After unlink both former partners can still read the old data until retention ends (owner chose this over the recommended closed access); link code valid 10 minutes, single use; a second live request is ignored; history keeps every point sent.
**Decision:** Spec Decisions #36–#40 added (the fifth question, a reminder for a long manual pause, was answered afterwards: yes, after 12 hours, to the paused partner only). No PRD questions remain open.
**Documents updated:** [spec](../spec/specification.md), [PRD modules 01, 04, 06](../prd/README.md), [open-questions log](../prd/99-open-questions-and-assumptions.md).
**Code impact:** none yet.

## 2026-12-09 — Architecture decisions after PRD

**Type:** decision
**Context:** Gate 3 (architecture) intake and a read-only inspection of VPS Personal.
**Statement/revision:** The owner chose Kotlin native + Go + MySQL (MariaDB on the VPS), HTTPS only, no audit log, VPS Personal first, `nearly.ferdyhape.com` with TLS through Cloudflare. The inspection found about 957 MB RAM (roughly 210 MB available, active swap), MariaDB 10.11 listening on port 3306 on all interfaces, and Go not installed.
**Decision:** Use the existing VPS first; fall back to a separate small VPS if memory is too tight. Check the firewall for port 3306 and use a dedicated database user before storing any data.
**Documents updated:** [ADR](../architecture/00-tech-stack-adr.md), [overview](../architecture/01-architecture-overview.md), [data model](../architecture/02-data-model.md), [flows](../architecture/03-flow-diagrams.md), [design system](../architecture/04-design-system.md), [PRD](../prd/README.md), [spec](../spec/specification.md) (Decision #20).
**Code impact:** none yet (no code exists).

## 2026-12-08 — Spec and PRD written from kickoff answers

**Type:** decision
**Context:** Gate 0–2 intake with the owner.
**Statement/revision:** Spec Decisions #1–#19 and PRD modules 01–08 were written from the owner's answers, `PROJECT_BRIEF.md`, and the research report. Open items are listed in [99-open-questions-and-assumptions.md](../prd/99-open-questions-and-assumptions.md).
**Decision:** Phased release; Android 10+; offline points kept on the phone.
**Documents updated:** [spec](../spec/specification.md), [PRD](../prd/README.md).
**Code impact:** none yet.

---

### 2026-12-10 - Light poll of the partner point on the map (owner approved, Decision #49)

- The map screen reloads the partner point every 45 s, only while the screen is visible (STARTED); no background work. The Updated ... ago text now ticks with the clock; before, it only changed when the partner's data changed.

- 2026-12-10: Phase 2/3 modules built in one pass at owner request; 22 self-made decisions listed in autonomous-decisions.md. PRD behavior unchanged.

### 2026-12-10 - UI consistency pass from mockup 3.2 (no PRD behavior change)

- Places: floating Add button (only when places exist); top padding 48 on tab pages; short celebration when the pair links; live pulse on the partner pin; note when the partner phone is unreachable after live ends; smaller Distance unknown text; fact tiles equal height. Dev script: menu S (scenarios) seeds the dev DB for manual tests.
- Not done, needs owner decision first: History Today timeline, Phone last used (privacy/retention).

### 2026-12-10 - History Today timeline and Phone last used (owner approved)

- Today timeline: new GET /locations/timeline (who, hours). Visits are computed from stored points and saved places on request (no new table, so retention applies); a visit needs at least 2 consecutive points in one place (Decision #8). History shows today's visits only.
- Phone last used: the phone records unlock time (USER_PRESENT broadcast, no polling) and sends it only with a location point while sharing is active. Shown on the partner card. Limit: unlocks while the app process is dead are not recorded.
- PRD 05 and 06 updated.


### 2026-12-10 - Mockup 3.2 alignment pass (owner approved each item)

- Map: one focus button cycles both -> partner -> me (replaces three buttons; PRD 02 US3). New "Live m:ss - Stop" button; stopping calls new `DELETE /live` (204, idempotent, clears the live window, no inbox entry, no log, Decision #14/#20). `LiveService` re-reads controls every 15 s only during a running live session and stops early.
- History: one trail card draws partner and me together with a legend; the Partner/Me toggle is removed (PRD 06). Today timeline still uses the partner.
- Onboarding: new name step (backend already supports display name); notification permission asks through a dialog first, then the system prompt, once (Android 13+); scrim token; link-thread initials and fill animation; celebrate 1500 ms.
- Language: per-app language (System / English / Bahasa Indonesia) in Profile edit. Uses `AppCompatDelegate.setApplicationLocales`; no backend, no database. New dependency `androidx.appcompat:appcompat:1.7.0`; theme parent is now `Theme.AppCompat.Light.NoActionBar`; `locales_config.xml` added.
- Global mockup-style toast and centered pause modal; `EnterMotion` helpers (rise/slide, reduced motion respected).
- Kept as the owner decided: full-width Address tile, card/sheet fold animation, 24sp distance text, Moving rule, Today timeline, Phone last used.
- Verified on emulator by looking: map, History, Places, Profile + language dialog, Connection + Unlink dialog, Indonesian UI. Not yet seen: onboarding steps, notification dialog, Live Stop on a live backend (local server needs a restart), toast capture.

- 2026-12-10 — Toast texts shortened on owner request (3 words or fewer where possible). Verified on two emulators: Live request and Stop with toasts. Open finding: live banner shows on the requester side (shared live clock); awaiting owner decision. New dependency androidx.appcompat 1.7.0 (per-app language) and theme parent change.

- 2026-12-10 - Onboarding order now follows mockup 3.2 (key, name, link, location step 1, location step 2); owner chose this over the earlier 'location before link' rule. Location pages are required after linking and before the map (PRD 02 updated).
- 2026-12-10 - Live banner fixed per role: the requester no longer sees the 'sharing your exact position' banner (only the tracked phone does); the requester's Live button keeps the countdown. Verified onboarding through the map on a fresh device; banner per role not yet verified on two devices.
- 2026-12-10 - Live banner per role verified on two emulators: requester shows only the 'Live m:ss - Stop' button; the tracked phone shows the 'Sharing your exact position' banner with the same countdown.

- 2026-12-10: Places screen with no places is vertically centered (owner decision, whitespace audit; deviates from mockup top-aligned layout). Banner visibility on the tracked side already refreshes through the existing visible-only 45s poll of the map screen (Decision #49), no new polling added.

- 2026-12-10 - FCM wake-up push added (spec Decision #7, no behavior change). The push is data-only and carries no content: it only tells the phone to pull its inbox, so the inbox stays delete-after-pull (Decision #14) and nothing readable passes through Google. One token per user (`push_tokens`, migration 00007; `PUT/DELETE /push-token`). Backend sends with the stdlib (no Firebase Admin SDK) and only if `FCM_SERVICE_ACCOUNT_FILE` is set; a failed push never fails the request, and an invalid token is deleted. Android: `NearlyMessagingService` pulls the inbox on wake; `PushRegistrar` registers the token on each inbox pull when it changed. `allowBackup` set to false. No polling added.
