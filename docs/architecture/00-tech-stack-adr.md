# ADR-001: Technology Decisions — Nearly

**Status:** Accepted (core stack); details pending (see Action Items) · **Date:** 2026-12-08 · **Decided by:** the owner

## Context

Nearly must be light on battery and phone temperature, free of ads and third-party SDKs, and run on a server the owner already has. The owner is new to mobile development and works with AI agents; the owner reviews and merges the changes. The research behind these choices is in `Riset aplikasi Love8.md` (technical claims about why Love8 heats up are inference, not measurement).

Constraints imposed by the owner (these are constraints, not options):

- Android only, Android 10 or newer.
- No ads and no third-party analytics SDKs. Outside services the owner accepts: FCM (push), a map library with an OpenStreetMap-based tile provider, and an address lookup service.
- Backend owned by the owner, hosted on the existing "VPS Personal" managed with aaPanel.
- Data is sent over HTTPS; no end-to-end encryption for now.
- No audit log of live requests in the product. A technical server log (method, path, status, user id; no bodies or coordinates) is kept for 7 days for troubleshooting (spec Decision #56).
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
| Map | OpenStreetMap data with MapLibre Native; MapTiler as tile/style provider (free plan, API key in `local.properties`); "Open in Maps" hands a point to the phone's maps app via `geo:` | owner, 2026-12-09 and 2026-12-10 |
| Street address | Reverse geocoding from the backend using the exact location (public OpenStreetMap-based service suggested) | owner, 2026-12-09 |

## Options Considered

Decided by the owner on 2026-12-08, so only the outcome is kept here.

- **Android app:** Kotlin native (chosen), against a native app reading from OwnTracks, and against Flutter. Kotlin was chosen because location, geofencing, and widgets are native Android APIs, and iOS is out of scope.
- **Backend:** Go (chosen), against Kotlin (Ktor), Node.js, Python (FastAPI), and Rust. Go was chosen for low memory use, a single binary, easy to read code, and an official FCM server library. Ktor was rejected because it needs Java on a small server. Rust was rejected for its steeper learning curve and the missing official FCM library `[hunch]`.
- **Database:** MySQL (chosen), against SQLite. SQLite was the recommendation for two users; the owner preferred MySQL because aaPanel already manages it `[hunch]` about aaPanel details.

## Libraries / Dependencies

Only these are confirmed:

- FCM (push), from the brief.
- Android location APIs: FusedLocationProvider and the Geofencing API, from the brief.

Confirmed by the owner on 2026-12-09 (Phase 0):

- Go backend: the Go standard library for HTTP routing (no framework), `go-sql-driver/mysql` for the database, `goose` for database migrations, and the official Firebase Admin SDK for Go for push. They are added when the code that needs them is written.
- Android: Jetpack Compose for screens, Glance for the home-screen widget, and Hilt for dependency injection.
- Quality tools: `golangci-lint` for Go linting and `govulncheck` for the Go vulnerability scan (set up in CI); for Android, ktlint (plugin `org.jlleitschuh.gradle.ktlint` 15.0.0 with ktlint 1.7.0), detekt 2.0.0-alpha.7 (plugin `dev.detekt`), Android Lint, and the OWASP Dependency-Check Gradle plugin 13.0.0 (`org.owasp.dependencycheck`) for the Android vulnerability scan, chosen 2026-12-09. It fails the build on a CVSS score of 7.0 or higher (high/critical); ecosystem analyzers for languages the project does not use (Node, .NET, Ruby, Go, Swift/Cocoapods/Carthage, C/C++) are disabled, as is the OSS Index analyzer (it needs its own Sonatype account). An NVD API key, set as the `NVD_API_KEY` GitHub Actions secret, is required — the scan fails without one (NVD no longer serves its CVE data to unauthenticated clients, confirmed 2026-12-09 by a failing CI run: `NvdApiException: Invalid API Key`). Registering the free key at nvd.nist.gov and setting the secret is an owner action (not done yet); until then this CI check stays red.
- Android versions verified by a working build (2026-12-09): Hilt 2.61 with KSP 2.3.15 (not kapt, which is incompatible with built-in Kotlin). detekt 1.23.8 (the stable line) failed on JDK 25, so the 2.0 alpha is used even though it is an alpha release.

Generic needs (such as password hashing or request routing) must use proven libraries and must not be hand-rolled.

**Sample/test data (decided 2026-12-09):** created by a Go seed command, built alongside the storage layer when the first module needing a schema (Phase 1, Pairing & Account) is implemented — there is no schema yet to seed. The command refuses to run unless the configured database connection is local (`localhost`/`127.0.0.1`) or an explicitly named test environment; it never runs against the production VPS database.

## Map and Address Privacy Note

The map tile provider sees which map areas the app loads. The address service receives the partner's exact coordinates, because the owner chose no rounding on 2026-12-09 (the recommended approach was rounding to about 100 m). This sits in tension with the principle that location data stays under the owner's control (spec Decision #9) and is recorded as a conscious trade-off. Limiting lookups to the latest point and displayed stops, doing them from the backend, and caching results are the intended mitigations `(assumed, confirm)`. Public address services have usage limits (low request rate, an identifying user agent); verify the current policy before building.

## Engineering Standards

Confirmed by the owner on 2026-12-09. They apply to all code and are checked in review and in the checklist.

**Code structure**
- Android: MVVM with a repository layer (Google's official app architecture guidance). Screens show data from a ViewModel; the ViewModel calls repositories; repositories talk to the network and storage.
- Go backend: handler → service → storage, with dependencies pointing one way only. Handlers stay thin; rules (moving/stationary, dwell, retention, pause) live in the service layer so they can be tested alone.

**Automatic checks on every pull request (all must pass before merge)**
- Go: formatting check, `go vet`, and a linter.
- Android: ktlint, detekt, and Android Lint.
- A dependency vulnerability scan for both sides.
- The specific tools are chosen in Phase 0 and recorded here.

**Security basics**
- Database queries are parameterized and every input from the app is validated.
- Link codes and sign-in attempts are rate limited, so a 6-character code cannot be guessed by repeated tries.
- Secrets (keys, tokens, database passwords) come from the environment, never from code or the repository.

Not adopted as a rule yet: a rule that logs never contain coordinates or tokens (the owner did not select it). Decide when logging is designed.

## Consequences & Action Items

- **Server memory is tight.** VPS Personal has about 957 MB RAM with roughly 210 MB available and active swap. Nearly's Go service is small, but the box also runs about 29 other sites. Watch memory; the fallback is a separate small VPS. Decided by the owner on 2026-12-08: use this VPS first.
- **Database exposure.** MariaDB on this VPS listens on port 3306 on all interfaces. Before any Nearly data is stored, confirm the firewall blocks outside access, and create a dedicated database user for Nearly with limited rights. Status: not yet checked.
- **TLS.** `nearly.ferdyhape.com` must be created, with certificates managed through Cloudflare. How Cloudflare connects to the origin (for example full strict with an origin certificate) is not decided yet.
- **Foreground-service and location permissions on Android 10+** need to be reviewed against current Android documentation when the app is built.
- **Backend runs as a binary behind Nginx** (aaPanel). The exact setup (process manager, reverse proxy) is decided when the backend is built.
- **Libraries** for the Go backend are chosen at setup and recorded in this file.
- **Pending:** how CI gets `google-services.json` (it is gitignored) for the Android build. The Android CI job is written but has not run on GitHub yet (it needs JDK 25 and downloads the Android platform it compiles against).
- **Android toolchain (2026-12-09):** the project was generated by Android Studio Rabbit 3 (2026.2.3) with Gradle 9.6.0, Android Gradle Plugin 9.5.3, Kotlin 2.2.10, and the Compose BOM 2026.02.01; compile and target SDK 37, minimum SDK 29. Gradle must run on JDK 25 (`gradle/gradle-daemon-jvm.properties`); the JDK bundled with Android Studio is used locally, and CI must provide JDK 25. AGP 9.5 pins KSP to `2.2.10-2.0.2` by default, but that version failed with built-in Kotlin (it adds Kotlin source sets, which are not allowed); KSP 2.3.15 works.
- **Android build environment:** the owner installs Android Studio (SDK and Gradle are not yet on the development computer, 2026-12-09); the Android project is created in `android/` after that.
- Revisions go in a `> Revision YYYY-MM-DD` block at the top.
