# Development Checklist — Nearly

**Status:** Draft · **Related:** [roadmap.md](roadmap.md), [git-workflow.md](git-workflow.md)

Two parts: (1) a template Definition of Done reused for every module, (2) a status tracker.

> **Section rule:** every item in part 1 is a CANDIDATE. Keep an item only if the user confirmed it applies; write `Not applicable — decided …` for the rest. Add items the user asks for.

## 1. Per-Module Definition of Done

- [ ] <!-- FILL: implementation items, in the order of the confirmed stack/architecture -->
- [ ] <!-- FILL: authorization/access checks, if the project has any -->
- [ ] <!-- FILL: logging/audit items, if wanted -->
- [ ] <!-- FILL: tests (command and what must be covered) -->
- [ ] Every requirement and acceptance criterion in the module PRD is checked one by one.
- [ ] Any deviation from documents is logged in [revision-log.md](revision-log.md) BEFORE the change is handed over.
- [ ] [work-log.md](work-log.md) updated.

## 2. Status Tracker

| Phase | Module | Status | Notes |
| --- | --- | --- | --- |
| <!-- FILL: one row per confirmed phase --> | | ⬜ Not started | |

**Legend:** ⬜ Not started · 🟡 In progress · 🟢 Done (passed part 1) · 🔴 Blocked (reason in Notes + revision log)

Update at the start (🟡, before coding) and at the end (🟢) of every phase.
