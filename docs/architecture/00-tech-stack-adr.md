# ADR-001: Technology Decisions — Nearly

**Status:** Accepted (core stack); details pending (see Action Items) · **Date:** 2026-12-08 · **Decided by:** the owner

## Context

Nearly must be light on battery and phone temperature, free of ads and third-party SDKs, and run on a server the owner already has. The owner is new to mobile development and works with AI agents; the owner reviews and merges the changes. The research behind these choices is in `Riset aplikasi Love8.md` (technical claims about why Love8 heats up are inference, not measurement).

Constraints imposed by the owner (these are constraints, not options):

- Android only, Android 10 or newer.
- No ads and no third-party analytics SDKs; the push channel (FCM) is the only outside service.
- Backend owned by the owner, hosted on the existing "VPS Personal" managed with aaPanel.
- Data is sent over HTTPS; no end-to-end encryption for now.
- No audit log of live requests.
- Public address for the backend: `nearly.ferdyhape.com`; TLS is managed through Cloudflare.

## Decision

**Chosen option:** native Android app in Kotlin + a small Go backend + MySQL-compatible database (MariaDB already on the VPS) + FCM for push. All chosen by the owner on 2026-12-08.

| Part | Choice | Source |
| --- | --- | --- |
| Android app | Kotlin, native | owner, 2026-12-08 |
| Backend | Go | owner, 2026-12-08 |
| Database | MySQL (the VPS runs MariaDB 10.11, which is compatible) | owner, 2026-12-08 |
| Push | FCM | `PROJECT_BRIEF.md` |
| Location | FusedLocationProvider with a balanced power/accuracy setting, plus the Geofencing API | `PROJECT_BRIEF.md` |
| Hosting | existing VPS Personal, aaPanel, Nginx | owner, 2026-12-08 |
| Transport security | HTTPS only; TLS via Cloudflare | owner, 2026-12-08 |

## Options Considered

Decided by the owner on 2026-12-08, so only the outcome is kept here.

- **Android app:** Kotlin native (chosen), against a native app reading from OwnTracks, and against Flutter. Kotlin was chosen because location, geofencing, and widgets are native Android APIs, and iOS is out of scope.
- **Backend:** Go (chosen), against Kotlin (Ktor), Node.js, Python (FastAPI), and Rust. Go was chosen for low memory use, a single binary, easy to read code, and an official FCM server library. Ktor was rejected because it needs Java on a small server. Rust was rejected for its steeper learning curve and the missing official FCM library `[hunch]`.
- **Database:** MySQL (chosen), against SQLite. SQLite was the recommendation for two users; the owner preferred MySQL because aaPanel already manages it `[hunch]` about aaPanel details.

## Libraries / Dependencies

Only these are confirmed:

- FCM (push), from the brief.
- Android location APIs: FusedLocationProvider and the Geofencing API, from the brief.

Proposed, to be confirmed when setting up the code `(assumed, confirm)`: the official Firebase Admin library for Go and a MySQL driver for Go. Generic needs (such as password hashing or request routing) must use proven libraries and must not be hand-rolled; the specific libraries are chosen at setup and recorded here.

## Consequences & Action Items

- **Server memory is tight.** VPS Personal has about 957 MB RAM with roughly 210 MB available and active swap. Nearly's Go service is small, but the box also runs about 29 other sites. Watch memory; the fallback is a separate small VPS. Decided by the owner on 2026-12-08: use this VPS first.
- **Database exposure.** MariaDB on this VPS listens on port 3306 on all interfaces. Before any Nearly data is stored, confirm the firewall blocks outside access, and create a dedicated database user for Nearly with limited rights. Status: not yet checked.
- **TLS.** `nearly.ferdyhape.com` must be created, with certificates managed through Cloudflare. How Cloudflare connects to the origin (for example full strict with an origin certificate) is not decided yet.
- **Foreground-service and location permissions on Android 10+** need to be reviewed against current Android documentation when the app is built.
- **Backend runs as a binary behind Nginx** (aaPanel). The exact setup (process manager, reverse proxy) is decided when the backend is built.
- **Libraries** for the Go backend are chosen at setup and recorded in this file.
- Revisions go in a `> Revision YYYY-MM-DD` block at the top.
