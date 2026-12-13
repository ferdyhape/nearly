# Development Checklist — Nearly

**Status:** Draft · **Related:** [roadmap.md](roadmap.md), [git-workflow.md](git-workflow.md)

Two parts: (1) a template Definition of Done reused for every module, (2) a status tracker.

## 1. Per-Module Definition of Done

- [ ] Implementation in dependency order: backend first (database, logic, request handling), then the Android app.
- [ ] The documented data model matches what was built; if it deviates, [02-data-model.md](../architecture/02-data-model.md) is updated in the same change.
- [ ] Access check: only the two users of a pair can read the pair's data; a user outside the pair gets nothing (PRD 01).
- [ ] Logging/audit: no product audit log of live requests (decided 2026-12-09). A technical server log kept 7 days exists for troubleshooting (spec Decision #56, 2026-12-10).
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
| 1 | 02 Location & Map | 🟢 Built, owner test pending | | Points API, worker, map, profile, polish, address all built and emulator-tested (2026-12-10) |
| 1 | 03 Named Places & Alerts | 🟢 Built, owner test pending | | Places + geofence arrive/leave via server inbox; emulator-tested add/edit; arrive notification verified on emulator; leave not verified |
| 1 | 05 Status (battery part) | 🟢 Built, owner test pending | | Battery shown on map panel |
| 1 → 2 | Checkpoint: judge Release 1 against the success criteria | ⬜ Not started | | Owner decides: continue, adjust, or stop |
| 2 | 04 Live Mode | 🟢 Built, owner test pending | | Foreground service live mode, 5-minute cap; emulator-verified 2026-12-10: request, partner notification, foreground service, auto-stop after 5 min, 409 message |
| 2 | 05 Status (rest) | 🟢 Built, owner test pending | | Moving/stationary status (backend-tested; Moving not seen on emulator) |
| 2 | 08 Privacy Controls | 🟢 Built, owner test pending | | Pause, delete history, shared retention; 12 h pause reminder deferred |
| 3 | 06 History | 🟢 Built, owner test pending | | Trail sketch, retention, GPX export; dark mode not viewed |
| 3 | 07 Widget | 🟢 Built, owner test pending | | RemoteViews widget; light/dark verified; light/dark and font 2.0 verified (font capped at 1.3x); paused not verified |
| – | UI redesign (spec #54) | 🟡 Built, owner device check pending | | Five slices built on design tokens (tokens, bottom tabs and map, Places and History, Profile and Connection, pairing and onboarding, dialogs, notifications and widget); automatic checks pass; mockup 3.2 alignment pass done 2026-12-10 (single focus button, Live Stop with DELETE /live, single history trail, onboarding name step, notification dialog, per-app language, mockup-style toast and pause modal) and checked on two emulators except the onboarding steps after the recovery key; open: live banner also shows on the requester side. Checks to run: [manual-test-plan.md](manual-test-plan.md) section 10; open items in [04-design-system.md](../architecture/04-design-system.md) section 7 |
| 1.2 | Places on map, self card, auto update, Google/email accounts | 🟡 In progress | | Places, live, settings, auto update, email/Google accounts coded; open items in [plans/release-1.2.md](../plans/release-1.2.md) |

**Legend:** ⬜ Not started · 🟡 In progress · 🟢 Done (passed part 1) · 🔴 Blocked (reason in Notes + revision log)

Update at the start (🟡, before coding) and at the end (🟢) of every phase.
