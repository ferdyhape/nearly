# AGENTS.md — Nearly

Instructions for any AI coding agent working on this project. This file is the SINGLE SOURCE of agent instructions; other agent files (`CLAUDE.md`, etc.) only point here.

> **Section rule:** if a section or item does not apply to this project, write `Not applicable — decided YYYY-MM-DD by <who>` and log it in [revision-log.md](docs/development/revision-log.md). Never delete silently, never fill by guessing.

## 1. Project Snapshot

<!-- FILL: what the system is, one paragraph, from the user. -->
Stack: <!-- FILL: from the user, or "not decided". -->
This text is a snapshot and is not auto-updated. The real status is the tracker in [checklist.md](docs/development/checklist.md).

## 2. MUST Read Before Starting (in this order)

1. [docs/INDEX.md](docs/INDEX.md) — map of all documentation.
2. [docs/development/checklist.md](docs/development/checklist.md) part 2 — status tracker.
3. [docs/development/roadmap.md](docs/development/roadmap.md) — the phase to work on and its dependencies.
4. The related module PRD in [docs/prd/](docs/prd/) — ALL of it.
5. Relevant parts of [docs/architecture/](docs/architecture/).
6. [docs/development/codebase-map.md](docs/development/codebase-map.md) — if the task touches code.
7. [docs/development/revision-log.md](docs/development/revision-log.md) — latest entries.

**Documentation checkpoint:** every ~0.5–1 roadmap phase, and before the next slice, re-read items 2–5 and 7. If implementation and documents disagree, stop and fix the documentation direction before coding.

**If any item is unread, do NOT start coding.**

## 3. Working Flow

1. Pick a task from the roadmap in order; check its dependencies.
2. Mark the tracker in progress BEFORE coding.
3. If the project uses branches, follow [git-workflow.md](docs/development/git-workflow.md); otherwise skip.
4. Work through the module checklist in [checklist.md](docs/development/checklist.md) part 1 (only items the user confirmed apply).
5. On an ambiguous or contradictory requirement: **do not assume.** Ask using section 5; log the answer in the revision log BEFORE coding.
6. If the project has tests, they pass; the checklist is complete → update [work-log.md](docs/development/work-log.md); set the tracker to done.
7. If [git-workflow.md](docs/development/git-workflow.md) defines a handoff rule, follow it; if it says Not applicable, there is nothing to hand over.

## 4. Hard Constraints (non-negotiable)

<!-- FILL: ONLY constraints the user stated or confirmed, one per line, each with its source (spec/ADR/decision). If the user has stated none, write "None stated yet." Do not copy generic rules from other projects. -->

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
