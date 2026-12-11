# AGENTS.md — Nearly

Instructions for any AI coding agent working on this project. This file is the SINGLE SOURCE of agent instructions; other agent files (`CLAUDE.md`, etc.) only point here.

## 1. Project Snapshot

Nearly is an Android app that lets a couple see each other's location, battery, and status, built to be light on battery and free of ads. It is for two partners only and is a personal project; the owner decides and merges everything. Work is split into phases (Setup, then three releases) in the roadmap.

Stack: Kotlin native Android app (Android 10+), Go backend, MySQL-compatible database (MariaDB on the owner's VPS), FCM for push, HTTPS only. One repository: `android/`, `backend/`, `docs/`. See [the ADR](docs/architecture/00-tech-stack-adr.md).
This text is a snapshot and is not auto-updated. The real status is the tracker in [checklist.md](docs/development/checklist.md).

## 2. MUST Read Before Starting (in this order)

1. [docs/INDEX.md](docs/INDEX.md) — map of all documentation.
2. [docs/development/checklist.md](docs/development/checklist.md) part 2 — status tracker.
3. [docs/development/roadmap.md](docs/development/roadmap.md) — the phase to work on and its dependencies. Every concrete plan lives in its own file under [docs/plans/](docs/plans/) with its own checklist; never merge a plan into the roadmap.
4. The related module PRD in [docs/prd/](docs/prd/) — ALL of it.
5. Relevant parts of [docs/architecture/](docs/architecture/).
6. [docs/development/codebase-map.md](docs/development/codebase-map.md) — if the task touches code.
7. [docs/development/revision-log.md](docs/development/revision-log.md) — latest entries.

**Documentation checkpoint:** every ~0.5–1 roadmap phase, and before the next slice, re-read items 2–5 and 7. If implementation and documents disagree, stop and fix the documentation direction before coding.

**If any item is unread, do NOT start coding.**

## 3. Working Flow

1. Pick a task from the roadmap in order; check its dependencies. Do not start Phase 2 before the owner has passed the checkpoint after Phase 1.
2. Mark the tracker in progress BEFORE coding.
3. If the project uses branches, follow [git-workflow.md](docs/development/git-workflow.md); otherwise skip.
4. Work through the module checklist in [checklist.md](docs/development/checklist.md) part 1 (only items the user confirmed apply).
5. On an ambiguous or contradictory requirement: **do not assume.** Ask using section 5; log the answer in the revision log BEFORE coding.
6. If the project has tests, they pass; the checklist is complete → update [work-log.md](docs/development/work-log.md); set the tracker to done.
7. If [git-workflow.md](docs/development/git-workflow.md) defines a handoff rule, follow it; if it says Not applicable, there is nothing to hand over.

## 4. Hard Constraints (non-negotiable)

Confirmed by the owner on 2026-12-09:

1. Never add ads, analytics, or tracking SDKs. Other third-party SDKs or libraries are allowed only if small and free, with a revision-log note (name, size, why). Existing outside services: FCM, the map library with its OpenStreetMap-based tile provider, and the address lookup service called from the backend (spec Decisions #7, #41, #42, #57).
2. Never run precise location tracking outside a live-mode session (spec Decision #6).
3. Never add constant polling or unnecessary background work on the main screen, the widget, or background sync; they update only when data changes (spec Decisions #6, #30). Light polling on other screens is allowed only while that screen is visible and cheap, and the agent MUST ask the owner before adding it (spec Decision #49).
4. Never keep or show a record of live requests; there is no audit log (spec Decisions #14, #20).
5. Never put passwords, keys, tokens, server addresses, or `.env` files in the repository. `docs/development/server-access.md` must never be committed.
6. Never change behavior documented in a PRD without asking first, logging it in the revision log, and updating the spec and PRD (spec Decision History; two-way rule).
7. Never push or merge directly to `main`. Open a pull request; the owner merges ([git-workflow.md](docs/development/git-workflow.md)).
8. Never conclude "together" or "on a trip" from a single location point (spec Decision #8).
9. Never keep location data longer than the retention setting (spec Decisions #4, #9, #15).
10. Never touch server ports or server configuration without asking first; the VPS is shared with many other sites ([ADR](docs/architecture/00-tech-stack-adr.md)).
11. Always follow the [engineering standards](docs/architecture/00-tech-stack-adr.md#engineering-standards): layered structure, parameterized queries and validated input, rate limiting for codes and sign-in, secrets only from the environment, and all automatic checks passing (confirmed 2026-12-09).

## 5. When to Ask vs When You May Decide

- **May decide alone:** naming, internal structure inside one area, choosing between equally valid technical approaches, small refactors with no behavior change.
- **MUST ask first:** ambiguous business requirements, changes that deviate from a documented data model or structure (if one exists), new dependencies with cost or vendor impact, anything that changes behavior documented in a PRD, conflicts between two documents.

### Clarification question format

Separate what is written from what you infer. Each question contains: **source context** (what is already written), **what is unclear** and why it matters, a **concrete example** with real numbers, **options with impact** (a recommendation is allowed), and **one direct question**. After the answer: summarize once, log it in the revision log and the source docs, then change behavior.

## 6. Quick Reference

| Need to know… | Open |
| --- | --- |
| Requirement of a module | `docs/prd/<NN>-<module>.md` |
| Order & dependencies | `docs/development/roadmap.md` |
| Definition of done / status | `docs/development/checklist.md` |
| Branch / commit / review rules | `docs/development/git-workflow.md` |
| Latest progress | `docs/development/work-log.md` + tracker |
| Decisions before coding | `docs/spec/` Decision History |
| Decisions during coding | `docs/development/revision-log.md` |
| Optional documents (data model, flows, design system, UAT, …) | listed in `docs/INDEX.md` if they exist |
