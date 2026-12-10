# Development Checklist — Nearly

**Status:** Draft · **Related:** [roadmap.md](roadmap.md), [git-workflow.md](git-workflow.md)

Two parts: (1) a template Definition of Done reused for every module, (2) a status tracker.

## 1. Per-Module Definition of Done

- [ ] Implementation in dependency order: backend first (database, logic, request handling), then the Android app.
- [ ] The documented data model matches what was built; if it deviates, [02-data-model.md](../architecture/02-data-model.md) is updated in the same change.
- [ ] Access check: only the two users of a pair can read the pair's data; a user outside the pair gets nothing (PRD 01).
- [ ] Logging/audit: Not applicable — decided 2026-12-09 by the owner (no audit log of live requests).
- [ ] Backend tests: `go test ./...` passes and covers the module's server logic (for example moving/stationary, dwell time, retention, pause).
- [ ] Android: the module's manual test steps were run on a real phone and the result is written in the work log. For location work, confirm precise tracking does not run outside a live session.
- [ ] Automatic checks on the pull request are green (Phase 0 sets them up): formatting, linters, Android Lint, and the dependency vulnerability scan.
- [ ] Code follows the [engineering standards](../architecture/00-tech-stack-adr.md#engineering-standards): layered structure, parameterized queries with input validation, rate limiting where codes or sign-in are involved, and no secrets in code.
- [ ] Sample data is used only in local or test environments, never on the real server.
- [ ] Every requirement and acceptance criterion in the module PRD is checked one by one.
- [ ] Any deviation from documents is logged in [revision-log.md](revision-log.md) BEFORE the change is handed over.
- [ ] [work-log.md](work-log.md) updated.

## 2. Status Tracker

| Phase | Module | Status | PR | Notes |
| --- | --- | --- | --- | --- |
| 0 | Setup | 🟡 In progress | #1 merged, #3 open | Backend skeleton, Android project, CI, Android vulnerability scan, and sample-data policy done; open: server database and firewall, subdomain and Cloudflare, FCM, NVD API key (blocks PR #3) |
| 1 | 01 Pairing & Account | 🟡 In progress | | Backend F1–F5 done (create account, link code/redeem, isolated pair read, unlink, recovery-key device restore) against a local MySQL database; Android client (repository, token store, pairing screen for F1–F5) done, local ktlint/detekt/unit tests/Android Lint/build pass; open: manual real-phone test (needs a reachable backend), VPS deployment; two-emulator manual test and automated HTTP flow tests passed (2026-12-09) |
| 1 | 02 Location & Map | 🟡 In progress | | Slice 1 backend done (points API, retention purge, HTTP tests); slice 2 Android collection done (15-minute worker while paired, offline queue, permission card, unit tests, emulator-tested); slice 3 map done (MapLibre + MapTiler, full-screen map, distance, old label, Open in Maps); profile (name + photo, PRD 01 US2) in progress on `feat/profile` (backend done and tested, Android next); then map polish (line, cards, focus, dark style; PRD 02 US3), then address |
| 1 | 03 Named Places & Alerts | ⬜ Not started | | |
| 1 | 05 Status (battery part) | ⬜ Not started | | |
| 1 → 2 | Checkpoint: judge Release 1 against the success criteria | ⬜ Not started | | Owner decides: continue, adjust, or stop |
| 2 | 04 Live Mode | ⬜ Not started | | |
| 2 | 05 Status (rest) | ⬜ Not started | | |
| 2 | 08 Privacy Controls | ⬜ Not started | | |
| 3 | 06 History | ⬜ Not started | | |
| 3 | 07 Widget | ⬜ Not started | | |

**Legend:** ⬜ Not started · 🟡 In progress · 🟢 Done (passed part 1) · 🔴 Blocked (reason in Notes + revision log)

Update at the start (🟡, before coding) and at the end (🟢) of every phase.
