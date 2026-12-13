# Data Model — Nearly

**Status:** Draft · **Related:** [00-tech-stack-adr.md](00-tech-stack-adr.md), [docs/prd/](../prd/README.md)

> Names below are proposals until confirmed; update this document in the same change whenever the implemented schema deviates.

## 1. Overview

Structured data lives in the MySQL-compatible database on the VPS. Points that have not yet been sent are kept temporarily on the phone while it is offline (decided 2026-12-08). No data is stored by third parties except the push token handled by FCM. A live request is not stored as a record (decided 2026-12-08: no audit log); only the 7-day technical server log mentions it (spec Decision #56).

## 2. Entities and Relationships

```mermaid
erDiagram
    USER ||--o{ DEVICE : has
    USER ||--o| LINK_CODE : creates
    USER ||--o{ PAIR_MEMBER : "is/was a member via"
    PAIR ||--|{ PAIR_MEMBER : "links exactly two users via"
    PAIR ||--o{ PLACE : shares
    USER ||--o{ LOCATION_POINT : produces
    USER ||--o{ STATUS_SNAPSHOT : produces
    USER ||--o| PAUSE : "may have"
```

Built so far (Pairing & Account, PRD 01; profile columns on USER are in migration `00003`): USER, DEVICE, PAIR, PAIR_MEMBER, LINK_CODE, in `backend/internal/storage/migrations/00001_pairing_and_account.sql`. Everything else below is still only a proposal.

## 3. Details per Entity

**USER** — one partner. `id` (`CHAR(36)` UUID, not `BINARY(16)` — simpler to read and debug for a two-row table; deviation from the original proposal), `recovery_key_hash` (SHA-256 of the recovery key: high-entropy and random, not a user-chosen password, so a fast deterministic hash is appropriate, unlike a password hash; unique, so F5 can look a user up by it). Profile (PRD 01 US2, migration `00003_user_profile.sql`): `display_name` (`VARCHAR(30)`, nullable until the user sets it) and `photo_version` (`BIGINT`, the time the photo last changed in ms; 0 means no photo, and the app uses it to refresh its cached copy). The photo itself is a file, one JPEG per user (`<NEARLY_PHOTO_DIR>/<user id>.jpg`, at most 200 KB), not a database column, so the database stays small. Does **not** hold a `pair_id` (deviation from the original proposal — see PAIR_MEMBER).

**DEVICE** — a phone of a user. `id`, `user_id`, `token_hash` (SHA-256 of the bearer token every authenticated request presents), `push_token` (nullable; set once FCM is wired up), `last_seen_at`. A user may have more than one device (confirmed by building it this way: nothing makes `user_id` unique on `devices`) — F5 (move to a new phone) adds a device to an existing user rather than replacing one.

**LINK_CODE** — a short-lived, single-use code a user creates for their partner to redeem (F2). Not in the original proposal; added because the 6-character code needs somewhere to live, with an expiry and a used/unused state. `code_hash` (SHA-256; same reasoning as device tokens), `user_id` (the creator), `expires_at` (created + 10 minutes, spec Decision #37), `used_at` (nullable).

**PAIR** — links exactly two users (spec Decision #10). `id`, `retention_days` (default 30; spec Decisions #4, #15, #16), `unlinked_at` (nullable; set by F4). The retention setting lives directly on `pairs` rather than a separate PAIR_SETTINGS table, since it is the only pair-wide setting so far and a 1:1 table would only add a join (deviation from the original proposal; revisit if more pair-wide settings are added).

**PAIR_MEMBER** — not in the original proposal; added when building F4. Append-only join of `pair_id` and `user_id`: every pair a user has ever been part of, never updated or deleted. A user's *current, active* pair is the one `pair_member` row whose `pairs.unlinked_at IS NULL`; after unlinking (F4), the row stays, so both former partners keep whatever access this module's future siblings (location, history, ...) give a pair's members, and either can join a new pair right away (spec Decision #46). **Forward note for Location & Map, History, and any other module that stores per-pair data:** store `pair_id` directly on each row at write time (denormalized), rather than deriving "the pair" later by joining through a user's *current* pair — a user's current pair changes after they re-pair, but which pair a past data point belongs to must not.

**PLACE** — a named place with a location and an area. One shared list per pair; either partner can edit (spec Decision #12).

**LOCATION_POINT** — a recorded position of a user at a time, with its accuracy. Append-only; deleted when older than the retention setting. Moving/stationary status and dwell time are computed from these points, not stored as measured speed (spec Decision #5).

**STATUS_SNAPSHOT** — battery level and, when decided, last phone use, at a time. Battery 15% or lower triggers an alert (spec Decision #17). Retention follows the same setting. `(assumed, confirm)`

**ADDRESS_CACHE** — looked-up street addresses for coordinates, so the same place is not asked twice (confirmed 2026-12-09). Removed with the location data it relates to.

**PAUSE** — whether a user's sharing is paused, until when, or manual. While active, no points or status are recorded (spec Decisions #18, #19).

**Principles on the data:**

- Retention: every point and snapshot is removed after the retention period; a backup (export) is offered first (spec Decision #15).
- No record of live requests is kept (spec Decision #14).
- Only the two users of a pair can read the pair's data.
