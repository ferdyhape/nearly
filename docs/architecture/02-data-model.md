# Data Model — Nearly

**Status:** Draft · **Related:** [00-tech-stack-adr.md](00-tech-stack-adr.md), [docs/prd/](../prd/README.md)

> Names below are proposals until confirmed; update this document in the same change whenever the implemented schema deviates.

## 1. Overview

Structured data lives in the MySQL-compatible database on the VPS. Points that have not yet been sent are kept temporarily on the phone while it is offline (decided 2026-12-08). No data is stored by third parties except the push token handled by FCM. A live request is not stored as a record (decided 2026-12-08: no audit log).

## 2. Entities and Relationships

```mermaid
erDiagram
    USER ||--o{ DEVICE : has
    PAIR ||--|{ USER : "links exactly two"
    PAIR ||--o{ PLACE : shares
    USER ||--o{ LOCATION_POINT : produces
    USER ||--o{ STATUS_SNAPSHOT : produces
    USER ||--o| PAUSE : "may have"
    PAIR ||--|| PAIR_SETTINGS : has
```

Not drawn: how a user signs in and how a pair is created, because those are still open ([PRD 01](../prd/01-pairing-and-account.md)).

## 3. Details per Entity

**USER** — one partner. Belongs to exactly one pair. `(assumed, confirm)` fields such as display name; sign-in data depends on the open sign-in question.

**DEVICE** — a phone of a user, holding the push token needed to reach it. `(assumed, confirm)` a user may have more than one device (for example after replacing a phone).

**PAIR** — links exactly two users (spec Decision #10, `(assumed, confirm)`).

**PAIR_SETTINGS** — settings shared by both partners. Holds the retention setting: default 30 days, maximum 6 months (spec Decisions #4, #15, #16).

**PLACE** — a named place with a location and an area. One shared list per pair; either partner can edit (spec Decision #12).

**LOCATION_POINT** — a recorded position of a user at a time, with its accuracy. Append-only; deleted when older than the retention setting. Moving/stationary status and dwell time are computed from these points, not stored as measured speed (spec Decision #5).

**STATUS_SNAPSHOT** — battery level and, when decided, last phone use, at a time. Battery 15% or lower triggers an alert (spec Decision #17). Retention follows the same setting. `(assumed, confirm)`

**ADDRESS_CACHE** — looked-up street addresses for coordinates, so the same place is not asked twice. `(assumed, confirm)` Removed with the location data it relates to.

**PAUSE** — whether a user's sharing is paused, until when, or manual. While active, no points or status are recorded (spec Decisions #18, #19).

**Principles on the data:**

- Retention: every point and snapshot is removed after the retention period; a backup (export) is offered first (spec Decision #15).
- No record of live requests is kept (spec Decision #14).
- Only the two users of a pair can read the pair's data.
