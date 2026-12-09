# Open Questions & Assumptions

## Resolved

| # | Module | Question | Decision (who, date) |
| --- | --- | --- | --- |
| 1 | All | Roles? | No roles; two equal partners (owner, 2026-12-08) |
| 2 | Overview | Release approach? | Phased (owner, 2026-12-08) |
| 3 | Overview | Minimum Android version? | Android 10+ (owner, 2026-12-08) |
| 4 | 02 | Offline behaviour? | Keep points on the phone, send when online (owner, 2026-12-08) |
| 5 | Overview | Measure battery against Love8? | No; not baselined, judged by felt use (owner, 2026-12-08) |
| 6 | 03 | Who edits named places? | One shared list, either partner (owner, 2026-12-08) |
| 7 | 04 | Live session length? | 5 minutes (owner, 2026-12-08) |
| 8 | 04 | Notify the tracked partner of a live session? | No, silent (owner, 2026-12-08) |
| 9 | 04 | Audit log of live requests? | No (owner, 2026-12-08) |
| 10 | 06 | Retention maximum and who sets it? | Max 6 months, default 30 days, one setting for both, with backup option and reminder (owner, 2026-12-08) |
| 11 | 05 | Low-battery threshold? | 15% (owner, 2026-12-08) |
| 12 | 08 | Does a pause end by itself? | Chosen duration (auto-resume) or manual (owner, 2026-12-08) |
| 13 | 08 | What stops during a pause? | Everything; partner only sees "paused" (owner, 2026-12-08) |
| 14 | 08 | Is a pause visible to the partner? | Yes (owner, 2026-12-08) |
| 15 | 01 | How do two people link? | 6-character code, short-lived (owner, 2026-12-09; spec #21) |
| 16 | 01 | How does a partner sign in, and how is a new phone added? | No password; recovery key restores the account on a new phone (owner, 2026-12-09; spec #22) |
| 17 | 01 | What happens to data on unlink? | Kept until the retention period ends (owner, 2026-12-09; spec #32) |
| 18 | 02 | Update frequency and what counts as "old"? | About every 15 minutes; old after 30 minutes (owner, 2026-12-09; spec #23, #24) |
| 19 | 03 | Alert delay, area size, directions? | A few minutes of delay is OK; 150 m default, adjustable per place; arrive and leave for all places (owner, 2026-12-09; spec #26, #34) |
| 20 | 04 | What does the requester see when the partner's phone is unreachable? | A clear message plus the last known location and its age (owner, 2026-12-09; spec #28) |
| 21 | 05 | "Moving", dwell start, "phone last used"? | Moving: more than 200 m between updates; dwell counts after 10 minutes; last used: phone unlocked (owner, 2026-12-09; spec #25, #27) |
| 22 | 06 | Backup reminder and format? | Monthly reminder; GPX file (owner, 2026-12-09; spec #29) |
| 23 | 07 | Widget update threshold? | Distance change over 1 km or 10%, or status or battery change (owner, 2026-12-09; spec #30) |
| 24 | 08 | Pause durations and notifying the partner? | 1 hour, 3 hours, until tomorrow, manual; no notification, state visible in the app and widget (owner, 2026-12-09; spec #31, #33) |
| 25 | Overview | Interaction features? | Deferred (owner, 2026-12-09; spec #35) |
| 26 | Overview | Is Nearly only for the two partners? | Yes, not a product (owner, 2026-12-09; spec #35) |
| 27 | 01 | After unlink, can the former partners still read the old pair's data? | Yes, until retention ends (owner, 2026-12-09; spec #36). Privacy trade-off noted |
| 28 | 01 | How long is the link code valid? | 10 minutes, single use (owner, 2026-12-09; spec #37) |
| 29 | 04 | Second live request during an active session? | Ignored (owner, 2026-12-09; spec #38) |
| 30 | 06 | Every point or a simplified trail? | Every point that is sent (owner, 2026-12-09; spec #39) |
| 31 | 08 | Reminder for a long manual pause? | Yes, to the paused partner after 12 hours; the other partner is not notified (owner, 2026-12-09; spec #40) |
| 32 | 02 | Which map provider? | OpenStreetMap data with MapLibre and a free tile provider (owner, 2026-12-09; spec #41) |
| 33 | 02 | Show street addresses, and from which location? | Yes, from the exact location with no rounding (owner, 2026-12-09; spec #42) |
| 36 | Overview | What makes Nearly a successful replacement for Love8? | Easy to use, not hotter or faster battery drain, accurate location, reliable arrive/leave alerts, partner willing to use it; judged by feel (owner, 2026-12-09; spec #43) |
| 37 | Overview | Is there a checkpoint before Releases 2 and 3? | Yes, after Release 1 (owner, 2026-12-09; spec #44) |
| 38 | Overview | Which phone does the partner use? | Android (owner, 2026-12-09; spec #45) |
| 39 | 01 | After unlink, can a former partner link with someone new right away? | Yes (owner, 2026-12-09; spec #46). Needed to build F4 (unlink) |

## Still Open

| # | Module | Question | Why it matters |
| --- | --- | --- | --- |
| 34 | 02 | Is the address lookup done from the backend with caching and only for the latest point and displayed stops? Assumed yes `(assumed, confirm)` | The owner chose no rounding; the other limits were part of the recommendation they did not explicitly confirm |
| 35 | 02 | Which tile provider, and does its free plan fit the use? | MapTiler chosen (owner, 2026-12-10; spec #50); whether its free monthly limit fits two users is still to be checked `[hunch]` |
