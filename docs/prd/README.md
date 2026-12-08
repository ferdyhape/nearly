# PRD: Nearly

> Part of the project documentation — see [docs/INDEX.md](../INDEX.md).

Requirements translated from the [specification](../spec/specification.md), split per module.

**Start here:** [00-overview.md](00-overview.md).

**Open question status:** see [99-open-questions-and-assumptions.md](99-open-questions-and-assumptions.md) for the current resolved and still-open counts.

## Module List

| # | File | Module | Source spec section |
| --- | --- | --- | --- |
| 00 | [00-overview.md](00-overview.md) | Overview | — |
| 01 | [01-pairing-and-account.md](01-pairing-and-account.md) | Pairing & Account | §2 |
| 02 | [02-location-and-map.md](02-location-and-map.md) | Location & Map | §3 |
| 03 | [03-named-places-and-alerts.md](03-named-places-and-alerts.md) | Named Places & Alerts | §4 |
| 04 | [04-live-mode.md](04-live-mode.md) | Live Mode | §5 |
| 05 | [05-status.md](05-status.md) | Status (battery, movement, dwell, activity) | §7, §8, §9 |
| 06 | [06-history.md](06-history.md) | History | §6 |
| 07 | [07-widget.md](07-widget.md) | Widget | §10 |
| 08 | [08-privacy-controls.md](08-privacy-controls.md) | Privacy Controls | §11 |
| 99 | [99-open-questions-and-assumptions.md](99-open-questions-and-assumptions.md) | Open questions & assumptions | — |

## Structure of every module file

Overview → User Stories & Acceptance Criteria → Functional Requirements → Non-Functional Requirements → Dependencies → Open Questions → Assumptions and gaps.

## Release scope

Phased, confirmed by the owner (approach 2026-12-08, content of each release 2026-12-09). The order is set in the [roadmap](../development/roadmap.md) (Phase 0 Setup, then three releases):

- **Release 1:** Pairing, Location & Map, Named Places & Alerts, battery (part of Status).
- **Release 2:** Live Mode, rest of Status (movement, dwell, activity), Privacy Controls.
- **Release 3:** History, Widget.
