# PRD: Location & Map

**Status:** Draft · **Source:** Spec section 3 (and 1, 8) · See [00-overview.md](00-overview.md)

## 1. Overview

**Problem Statement:** Partners see a location that is late or wrong with no sign that it is, which leads to wrong conclusions and arguments.
**Proposed Solution:** Show the partner's location on a map together with how old it is and how accurate it is, and the distance between the partners.
**Success metric trace:** none defined (overview: not baselined).

## 2. User Stories & Acceptance Criteria

**US1 — See where my partner is**
As a partner, I want to see my partner's location on a map, so that I know roughly where they are.

- [ ] The map shows the partner's last known location.
- [ ] The location shows when it was last updated (for example "updated 12 minutes ago").
- [ ] The location shows an accuracy radius.
- [ ] The distance between the two partners is shown.
- [ ] The map is based on OpenStreetMap data (resolved 2026-12-09, Decision #41), drawn with MapLibre Native and MapTiler tiles, and shows street and place names.
- [ ] An "Open in Maps" button opens the partner's point in the maps app on the phone (Android `geo:` intent; OpenStreetMap web link if no maps app exists). Nearly sends nothing itself (resolved 2026-12-10, Decision #50).
- [ ] The street address of the partner's latest location is shown next to the point, looked up from the exact location (resolved 2026-12-09, Decision #42).
- [x] At a marked place the place name is shown; elsewhere the address is shown. (confirmed 2026-12-09)
- [ ] A location more than 30 minutes old is labelled as old instead of being presented as current (resolved 2026-12-09, Decision #24; spec Decision #8).
- [ ] The app does not state "together" or "on a trip" from a single point (spec Decision #8).

**US3 — A map that is clear at a glance** (resolved 2026-12-10, Decisions #51 and #52)
As a partner, I want the map to be the main screen and show who is where, so that I understand it without reading.

- [ ] After linking and before the map, a forced full page asks for location access in two steps: while using the app, then all the time. Both are required (owner, 2026-12-10; order changed to follow mockup 3.2: key, name, link, location 1, location 2).
- [ ] After linking, the app opens a full-screen map with one bottom panel; account and permission details are on a separate Connection page.
- [ ] Layout (redesign, 2026-12-10, Decision #54): the map is one of three bottom tabs (Map, Places, History); Profile and Connection are round buttons on the map's top bar; pausing is a "Sharing on" pill; the bottom panel carries the one filled button, "Ask for live position".
- [ ] Each person is shown by their photo, or initials in a coloured circle, with their name.
- [ ] A dashed line joins the two points with the distance on it.
- [ ] Tapping a point opens a detail card (name, accuracy, age of position, address when available) and focuses the camera on it.
- [ ] Buttons focus the map on me, my partner, or both.
- [ ] The map style follows the phone's light or dark theme.
- [ ] Proposed, not scheduled (Decision #53): a short note on the map; "meet in the middle"; walking and driving distance estimates from straight-line distance, with no routing.

**US2 — Keep location current without draining the battery**
As a partner, I want my phone to share location in a power-saving way by default, so that my battery and temperature are not affected.

- [ ] By default the phone does not run precise tracking continuously (spec Decision #6).
- [ ] Points collected while offline are kept on the phone and sent when the connection returns (resolved 2026-12-08).

## 3. Functional Requirements

**Must-have (P0):** F1 shared map with the partner's location; F2 last-update time; F3 accuracy radius; F4 distance; F5 power-saving collection as default; F6 store points offline and send later.
**Should-have (P1):** F7 an "approximate / old" label for stale data.

## 4. Non-Functional Requirements

- Power-saving by default; precise tracking only in live sessions (see [04](04-live-mode.md)).
- Update interval in power-saving mode: about every 15 minutes (resolved 2026-12-09, Decision #23).
- Works on Android 10 and newer.
- Outside services used by this module: a map tile provider and an address lookup service. The address lookup is called from the backend; the owner chose exact coordinates (no rounding) on 2026-12-09, accepting that the address service receives the partner's exact location. Caching of looked-up addresses and limiting lookups to displayed points are confirmed (2026-12-09).

## 5. Dependencies

Depends on [01 Pairing](01-pairing-and-account.md). Used by [03 Named Places](03-named-places-and-alerts.md), [04 Live Mode](04-live-mode.md), [05 Status](05-status.md), [06 History](06-history.md), [07 Widget](07-widget.md). Paused by [08 Privacy Controls](08-privacy-controls.md).

## 6. Open Questions

None — answered by the owner (resolved 2026-12-09).

## Assumptions and gaps

- None.

- 2026-12-10 (mockup 3.2 alignment): the map has a single focus button instead of separate target buttons; the full address is shown in the partner sheet. See revision-log.
