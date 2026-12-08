# Codebase Map

Guide to finding entry points and responsibilities in the code, without listing every file. Paths are relative to the repository root.

Only the backend skeleton exists so far; this file grows as code is added.

## Entry Points

- **Backend:** `backend/cmd/server/main.go` starts the HTTP server, reads configuration, and shuts down gracefully on a stop signal.
- **Android app:** `android/` does not exist yet (the owner installs Android Studio first).

## Areas and Responsibilities

Backend areas that exist (Phase 0): `backend/internal/config` (reads settings from the environment) and `backend/internal/httpapi` (thin HTTP handlers; only the health endpoint so far). Service and storage layers are added with the modules.

Planned, not yet built (from the [architecture overview](../architecture/01-architecture-overview.md)):

- **Android app (`android/`):** location collection in power-saving mode, places and geofences, push receiving, map and status screens, history view and export, pause control, widget.
- **Backend (`backend/`):** receives points and status, stores them, computes moving/stationary and dwell time, decides who to notify, sends pushes, removes data past retention.

## Tests

Backend tests live next to the code (`*_test.go`) and run with `go test ./...` from `backend/`. Android is tested manually on a real phone (steps in the checklist and work log).

## Maintenance

Update this file in the SAME change that adds or removes an entry point or changes a core file's responsibility. Describe responsibilities and relationships, not file lists.
