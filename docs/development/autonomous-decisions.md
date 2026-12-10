# Autonomous Decisions

Decisions the agent made alone during the unattended "marathon" (owner asleep). The owner should review each one; any can be reversed.

| # | Decision | Why |
| --- | --- | --- |
| 1 | Added `material-icons-extended` | Needed icons (history, places, sensors). |
| 2 | Map camera framed once, not on every poll | Avoids fighting the user's pan/zoom. |
| 3 | One icon, one meaning | Design rule. |
| 4 | Phase 2/3 built without a formal Phase 1 checkpoint | Owner asked to continue to the end. |
| 5 | Alerts, live requests, and push go through a server inbox table, pulled on the visible-map poll (45 s) and the 15-minute worker, shown as local notifications. FCM not built | Keeps battery use low; FCM optional. |
| 6 | Address via public Nominatim from the backend, lazy and cached | Spec #42. |
| 7 | "Last used" ordering deferred | Not required for release. |
| 8 | Room destructive migration | Cache only. |
| 9 | Moving/stationary computed in the backend from stored points: last step over 200 m means moving; dwell of 10 min or more means stationary since; needs 2+ points | Never infers "together" or "on a trip" (spec #8). |
| 10 | Worker interval 15 minutes | Android minimum for periodic work. |
| 11 | Pause "until tomorrow" ends at 06:00 | Sensible default. |
| 12 | Live mode is a foreground service: precise fix every 15 s, max 5 minutes | Spec #6. |
| 13 | Controls and inbox ride the existing 45 s poll | No new polling loop (Decision #49 honored by reuse). |
| 14 | 12-hour manual-pause reminder deferred | Optional. |
| 15 | Places added from the current position; radius by chips | Simplest, no map picking. |
| 16 | Geofences synced when Places opens and in the worker | Battery. |
| 17 | Places errors shown inside the sheet | Visible above keyboard. |
| 18 | Emulator falls back to last known fix | Testing only. |
| 19 | History: Canvas sketch without tiles, retention via `PUT /controls/retention`, backup note on the page, GPX through FileProvider | No extra tile traffic. |
| 20 | Widget: plain RemoteViews (no Glance); redraws only when change passes a threshold; label "As of HH:MM" | Spec #30. Widget does not show moving/stationary. |
| 21 | Point counts use plurals | Correct EN/ID grammar. |
| 22 | Map panel shows "Moving" or "Stationary · N min" as a line above place and battery | Status line fits the existing panel. |
