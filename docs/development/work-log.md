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
