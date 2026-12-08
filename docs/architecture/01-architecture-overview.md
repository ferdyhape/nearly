# Architecture Overview — Nearly

**Status:** Draft · **Related:** [00-tech-stack-adr.md](00-tech-stack-adr.md)

## 1. Components

```mermaid
flowchart LR
    A[Phone A: Nearly app] -- HTTPS --> CF[Cloudflare]
    B[Phone B: Nearly app] -- HTTPS --> CF
    CF --> N[Nginx on VPS]
    N --> API[Go backend]
    API --> DB[(MySQL / MariaDB)]
    API -- push request --> FCM[FCM]
    API -- address lookup --> GEO[Address service]
    A -- map tiles --> TILES[Tile provider]
    B -- map tiles --> TILES
    FCM -- wake / notify --> A
    FCM -- wake / notify --> B
```

- **Nearly app (Kotlin, Android):** collects location in power-saving mode, runs geofences for marked places, receives pushes, shows the map and status, and provides the widget.
- **Backend (Go):** receives points and status, stores them, computes "moving or stationary" and dwell time from recorded points, decides which partner to notify, and sends pushes. Retention cleanup runs here.
- **Database (MySQL / MariaDB):** accounts, pairs, places, points, status, pause state.
- **Map tile provider and address service:** outside services for the map and for street addresses. The address lookup is called from the backend (spec Decision #42).
- **FCM:** delivers pushes to wake the partner's phone for live mode and to deliver notifications.
- **Cloudflare / Nginx:** public entry point at `nearly.ferdyhape.com` and TLS.

Only the pieces above are decided. Details of the protocol between app and backend are not decided yet.

## 2. Module → Component Mapping

| PRD module | Component / code area | Notes |
| --- | --- | --- |
| 01 Pairing & Account | App (sign-in, linking UI) + backend (accounts, pairs) | linking method still open |
| 02 Location & Map | App (power-saving collection, map) + backend (store, serve) | offline points kept on the phone, sent later |
| 03 Named Places & Alerts | App (geofences) + backend (shared place list, notify partner) | geofence events become push notifications |
| 04 Live Mode | Backend (request, push) + app (push receiver, time-limited precise tracking) | the only precise tracking; 5 minutes |
| 05 Status | App (battery, activity) + backend (moving/stationary and dwell from points) | no extra background work |
| 06 History | Backend (retention, trail) + app (view, export) | retention max 6 months |
| 07 Widget | App (widget), updated on change via push | no polling |
| 08 Privacy Controls | App (pause) + backend (pause state, deletion) | pause stops all data |

## 3. Code Structure

Not decided yet. Two code areas are expected: an Android app and a Go backend. Whether they live in one repository or two is not decided. The folder layout is recorded in `docs/development/codebase-map.md` once code exists.

## 4. Interfaces

- App ↔ backend over HTTPS (decided). Request and response shapes are not decided yet.
- Backend → partner's phone via FCM push (decided).
- No other interface is decided.

## 5. Non-Functional Requirements

- Power-saving by default; precise tracking only in live sessions (spec Decision #6).
- No third-party SDKs besides FCM (spec Decision #7).
- Data in transit uses HTTPS; no end-to-end encryption for now (decided 2026-12-08).
- Data is kept for a limited time (spec Decisions #4 and #9).
- Offline: points are kept on the phone and sent when online (decided 2026-12-08).

## 6. Error Handling

Not decided yet. At minimum, the requirements say a live request that cannot be delivered must be reported to the requester ([04](../prd/04-live-mode.md)), and stale data must be labelled as old ([02](../prd/02-location-and-map.md)).

## 7. Scale & Reliability

Two users and one or two phones. Memory on the host is limited (see ADR consequences). Backup of the database is not decided yet. A separate small VPS is the fallback if this host is too tight.
