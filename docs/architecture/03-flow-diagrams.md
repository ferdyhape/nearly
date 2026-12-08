# Flow Diagrams — Nearly

**Status:** Draft

Only flows that are prone to misunderstanding are drawn. Undecided branches are drawn as a box "undecided, see open question".

## 1. Live mode

```mermaid
sequenceDiagram
    participant A as Partner A (requester)
    participant S as Backend
    participant F as FCM
    participant B as Partner B (tracked)
    A->>S: Request live view
    alt B is paused
        S-->>A: Paused (no tracking)
    else B not paused
        S->>F: Push to B's phone
        F->>B: Wake the app
        B->>B: Start precise tracking (5 min limit)
        loop up to 5 minutes
            B->>S: Precise points
            S-->>A: Live location
        end
        B->>B: Stop precise tracking, return to power-saving
    end
    Note over S,A: If B is unreachable, A sees a message and B's last location with its age (Decision #28)
```

**Source requirement:** [PRD 04 Live Mode](../prd/04-live-mode.md) US1.
**Implementation note:** B is not notified (Decision #14) and no record of the request is kept. The session ends by its own time limit even if the connection is lost.

## 2. Arrive / leave alert

```mermaid
sequenceDiagram
    participant B as Partner B's phone
    participant S as Backend
    participant F as FCM
    participant A as Partner A's phone
    B->>B: Geofence detects arrival or departure at a marked place
    B->>S: Report event
    alt B is paused
        S->>S: Do nothing
    else not paused
        S->>F: Push notification for A
        F->>A: "B arrived at <place>"
    end
```

**Source requirement:** [PRD 03 Named Places & Alerts](../prd/03-named-places-and-alerts.md) US2.
**Implementation note:** detection is power-saving by design, so alerts may arrive a few minutes late, which the owner accepted (spec Decision #34). Geofence detection does not use continuous precise tracking.

## 3. Pause and resume

```mermaid
stateDiagram-v2
    [*] --> Sharing
    Sharing --> PausedTimed: pause with a duration
    Sharing --> PausedManual: pause until I turn it back on
    PausedTimed --> Sharing: duration ends
    PausedTimed --> Sharing: resume early
    PausedManual --> Sharing: I turn it back on
```

**Source requirement:** [PRD 08 Privacy Controls](../prd/08-privacy-controls.md) US1.
**Implementation note:** while paused, location, battery, and activity status all stop and the partner only sees "paused" (Decision #19).
