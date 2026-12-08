# Version Control — Nearly

**Status:** Draft · **Related:** [roadmap.md](roadmap.md), [checklist.md](checklist.md), [revision-log.md](revision-log.md)

All rules below were confirmed by the owner on 2026-12-09.

## 1. Repository and History

- One repository on GitHub: `ferdyhape/nearly`. The Android app lives in `android/` and the Go backend in `backend/`, next to `docs/`, so one change can touch both.
- Long-lived branch: `main` only. Work happens on short feature branches named `feat/<topic>`, `fix/<topic>`, or `docs/<topic>`, and goes into `main` through a pull request.
- Merge method: squash merge, so one pull request becomes one commit on `main`.
- Automatic checks (`go test` and an Android build) run on every pull request through GitHub Actions; they are set up in Phase 0. A pull request with failing checks is not merged.

## 2. Commit Messages

Conventional Commits in English: `type(scope): short summary`. Types in use: `feat`, `fix`, `docs`, `chore`. Example: `feat(location): send stored points when back online`.

## 3. Review, Integration, and Agent Handoff

- The owner decides and is the only person who reviews and merges.
- An agent never pushes or merges to `main`. It works on a branch and opens a pull request.
- When work is ready, the agent hands over: the pull request, a short summary of what changed, which tests and manual checks were run and their result (or what was not run), and which documents were updated (including the revision log and work log).
- **Concept conflicts** (two changes assume different things) always apply: stop, record the open question, ask, then continue.
