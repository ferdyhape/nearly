# PRD: Nearly — Overview

**Status:** Draft · **Source:** [Specification](../spec/specification.md) · **Reviewer (if any):** None (decided 2026-12-08 by the owner: no outside parties)
**Release scope:** Phased, 3 releases (see [README](README.md#release-scope)).

## 1. Overview

**Problem Statement:** Couples who share their location through Love8 see positions that are late or wrong, phones that run warm, and a large app that sends their data to many ad and analytics services; the cost is arguments over wrong locations, drained batteries, and data leaving the couple's control.

**Proposed Solution:** A lightweight, ad-free Android app that shares location, battery, and status between two partners. It is power-saving by default, shows how fresh and how accurate each location is, and uses precise tracking only during short on-demand live sessions.

**Success Metrics:** Not baselined. The owner chose not to measure battery against Love8 (decided 2026-12-08); success is judged by felt use. `[hunch]`: the app should not make the phone noticeably warm or drain the battery noticeably faster.

## 2. Context & Background

- The owner uses Love8 and finds it heavy: phones get warm, the iOS app is about 536 MB, and it ships many ad and analytics SDKs (see `Riset aplikasi Love8.md`).
- Requirements come from the owner's kickoff answers (2026-12-08), `PROJECT_BRIEF.md`, and the research report. The report's technical findings about why Love8 heats up are inference, not measurement.

## 3. Actors

One kind of user: a partner, with two equal partners linked to each other. No roles ([Decision #1](../spec/specification.md#13-appendix-decision-history)).

## 4. Scope

In scope: the 8 modules in the [module list](README.md#module-list).
Out of scope: virtual pets and games, iOS, ads and third-party advertising/analytics SDKs, and interaction features (a "miss you" button, anniversary countdown, photo timeline), which are deferred ([Decision #11](../spec/specification.md#13-appendix-decision-history)).

## 5. Environment Assumptions

- Android 10 or newer (decided 2026-12-08).
- Mobile connectivity may drop. While a phone is offline, its location points are kept on the phone and sent when it is online again (decided 2026-12-08).
- Two users, one or two phones in total.
