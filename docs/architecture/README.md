# Architecture & Technical Design — Nearly

> Part of the project documentation — see [docs/INDEX.md](../INDEX.md).

Technical reference, separate from the requirements in [docs/prd/](../prd/README.md) and rules in [docs/spec/](../spec/).

## Documents

1. [00-tech-stack-adr.md](00-tech-stack-adr.md) — technology decision record.
2. [01-architecture-overview.md](01-architecture-overview.md) — components and structure.

Optional documents (data model, flow diagrams, design system) exist only if listed in [INDEX.md](../INDEX.md).

## Status

- **Confirmed by the owner (2026-12-08):** Kotlin native app, Go backend, MySQL-compatible database, FCM, existing VPS Personal, HTTPS only, no audit log, address `nearly.ferdyhape.com` with TLS via Cloudflare.
- **Pending:** Go libraries, Cloudflare-to-origin TLS mode, firewall check for the database port, app-to-backend protocol, database backup, repository layout (one repo or two).

**Review boundary:** decisions with cost/vendor/product-direction impact need the user's confirmation and a record. Pure implementation details are developer judgment and are not reviewed one by one.

If a requirement change affects the architecture, update this folder in the same change.
