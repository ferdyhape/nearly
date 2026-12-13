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

One repository, `android/` and `backend/` (decided in Phase 0). The backend follows handler → service → storage (handlers in `internal/httpapi`, rules in a package per module such as `internal/pairing`, queries in `internal/storage`). Current layout: `docs/development/codebase-map.md`.

## 4. Interfaces

- App ↔ backend over HTTPS (decided). JSON request/response bodies; a device authenticates every request after the first with `Authorization: Bearer <device token>` (decided with Pairing & Account, PRD 01, 2026-12-09 — the device token is the only "session"; sign-in is Google or email + password, spec Decision #62, which replaced #22).
- Pairing & Account (PRD 01), decided 2026-12-09:
  - Accounts (spec Decision #62, 2026-12-12), no auth: `POST /auth/register` `{email, password}` (sends a 6-digit code), `POST /auth/register/verify` `{email, code}` → `{device_token}`, `POST /auth/login` `{email, password}` → `{device_token}`, `POST /auth/google` `{id_token}` → `{device_token}`, `POST /auth/password/forgot` and `/auth/password/reset` (code + new password; signs out old phones). Authenticated: `GET /accounts/me`, `POST /auth/logout`. The device token authenticates this device from then on.
  - `POST /pairs/links` (authenticated) → `{code, expires_at}`. Creates a 10-minute, single-use link code for the caller's partner to redeem.
  - `POST /pairs/links/redeem` (authenticated) `{code}` → links the caller with the code's creator into a pair.
  - `GET /pairs/me` (authenticated) → `{pair_id}`, or 404 once unlinked or if never paired.
  - `DELETE /pairs/me` (authenticated) → 204. Ends the caller's active pair (F4); the pair's data stays accessible to both former partners (spec Decisions #32, #36), and either may link with someone new right away (spec Decision #46).
  - Moving to a new phone is just signing in again (the recovery key and `POST /devices/recovery` were removed by Decision #62).
- Profile (PRD 01 US2, spec Decision #52), all authenticated:
  - `GET /profile/me` and `GET /profile/partner` → `{name, photo_version}` (`photo_version` 0 = no photo). The partner profile is 404 unless the caller has an active pair.
  - `PUT /profile/me` `{name}` → 204; the name is trimmed, 1–30 characters, no control characters, otherwise 400.
  - `PUT /profile/photo` (raw JPEG body) → 204. 413 above 200 KB, 400 if it is not a JPEG or a side is above 1024 px. The server decodes and re-encodes it, which removes metadata.
  - `DELETE /profile/photo` → 204.
  - `GET /profile/me/photo` and `GET /profile/partner/photo` → `image/jpeg`, 404 without a photo (or, for the partner, without an active pair).
- Backend → partner's phone via FCM push (decided).
- No other interface is decided.

## 5. Non-Functional Requirements

- Power-saving by default; precise tracking only in live sessions (spec Decision #6).
- No ads, analytics or tracking SDKs. Other third-party libraries only if small and free, noted in the revision log (spec Decisions #7, #57).
- Data in transit uses HTTPS; no end-to-end encryption for now (decided 2026-12-08).
- Data is kept for a limited time (spec Decisions #4 and #9).
- Offline: points are kept on the phone and sent when online (decided 2026-12-08).

## 6. Error Handling

Not decided yet. At minimum, the requirements say a live request that cannot be delivered must be reported to the requester ([04](../prd/04-live-mode.md)), and stale data must be labelled as old ([02](../prd/02-location-and-map.md)).

## 7. Scale & Reliability

Two users and one or two phones. Memory on the host is limited (see ADR consequences). Backup of the database is not decided yet. A separate small VPS is the fallback if this host is too tight.
