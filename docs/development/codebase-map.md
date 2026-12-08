# Codebase Map

Guide to finding entry points and responsibilities in the code, without listing every file. Paths are relative to the repository root.

No code exists yet. This file is a stub and is filled as code is added (Phase 0 onward).

## Entry Points

Not applicable yet — no code exists. Planned: `android/` (the Android app) and `backend/` (the Go service). Their entry points are recorded here when they are created.

## Areas and Responsibilities

Planned, not yet built (from the [architecture overview](../architecture/01-architecture-overview.md)):

- **Android app (`android/`):** location collection in power-saving mode, places and geofences, push receiving, map and status screens, history view and export, pause control, widget.
- **Backend (`backend/`):** receives points and status, stores them, computes moving/stationary and dwell time, decides who to notify, sends pushes, removes data past retention.

## Tests

Not applicable yet. Backend tests will run with `go test ./...` from `backend/`. Android is tested manually on a real phone (steps in the checklist and work log).

## Maintenance

Update this file in the SAME change that adds or removes an entry point or changes a core file's responsibility. Describe responsibilities and relationships, not file lists.
