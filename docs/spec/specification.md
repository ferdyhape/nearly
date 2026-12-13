# Nearly Specification

_Basis for the PRD; distilled from the user's kickoff answers (2026-12-08), `PROJECT_BRIEF.md`, and `Riset aplikasi Love8.md`._

> Part of the project documentation — see [docs/INDEX.md](../INDEX.md).

## 1. System Summary

Nearly lets two partners see where each other is, with accurate and honestly labelled location data, without draining the phone battery, showing ads, or sending data to third parties. It exists because Love8 heats up phones, is bloated (about 536 MB on iOS), carries many ad and analytics SDKs, and often shows location that is late or wrong. Nearly is Android only for now.

Core principles:

- **Power-saving is the default.** Precise tracking runs only during a time-limited live session (see Decision #6).
- **No ads and no third-party analytics.** The outside services allowed are the push channel that wakes the partner's phone, a map provider for the map, and an address lookup service (see Decisions #7, #41, #42).
- **Honest data.** Every location shows when it was last updated and how accurate it is. The app never claims more than the data supports (see Decision #8).
- **Location data is kept for a limited time only** and is sent over a secure connection (see Decision #9).

**Success criteria.** Nearly counts as a worthy replacement for Love8 when all of these hold (see Decision #43):

- It is easy to use: the user interface and experience are simple and pleasant.
- The phone does not feel hotter and the battery does not drain faster than with Love8.
- The partner's location is accurate enough and does not mislead.
- Arrive and leave notifications are reliable.
- The partner feels it is enough and is willing to use it.

These are judged by the owner and the partner after using Nearly, at the checkpoint after the first release (Decision #44). They are not measured against numeric targets.

## 2. Actors & Access

There are no roles. Both users are equal partners and have the same rights. See Decision #1.

- Two users are linked to each other. Each sees the other's shared data.
- Both partners use Android phones (Decision #45).
- Nearly is for the two partners only and is not planned as a product. See Decisions #10 and #35.
- Partners link with a 6-character code created by one partner and entered by the other; the code is valid for 10 minutes and can be used once. See Decisions #21 and #37.
- Each partner signs up with Google or with email + password (confirmed by an emailed code); there is no recovery key. See Decision #62 (replaces #22).
- When a pair is unlinked, its data is kept until the retention period ends, and both former partners can still read it until then. See Decisions #32 and #36.

## 3. Location & Distance

- Each partner sees the other's location on a shared map.
- The map shows when the location was last updated and the accuracy radius of that location.
- The distance between the two partners is shown.
- The map is based on OpenStreetMap data. See Decision #41.
- The street address of the partner's latest location is shown next to the map point. The address is looked up from the exact location, not a rounded one. See Decision #42.
- Marked places keep their own names (for example "Office"); an address is shown when the partner is not at a marked place. `(assumed, confirm)`
- In power-saving mode the location is updated about every 15 minutes. See Decision #23.
- A location more than 30 minutes old is labelled as old. See Decision #24.

## 4. Named Places: Arrive & Leave Alerts

- A user can mark places such as home, office, or campus.
- When a partner arrives at or leaves a marked place, the other partner receives a notification.
- There is one shared list of marked places. Either partner can add or edit a place, and arrive/leave alerts work for both. See Decision #12.
- A place has an area of 150 m by default, adjustable per place. See Decision #26.
- A place can have an optional icon chosen from a fixed list. See Decision #58.
- Arrive and leave alerts apply to every marked place; a delay of a few minutes is acceptable. See Decision #34.

## 5. Live Mode

- A partner can request live mode on demand.
- During live mode the other partner's phone tracks precisely for a few minutes, then returns to power-saving mode automatically.
- A live session lasts 5 minutes. See Decision #13.
- The partner whose phone is tracked is **not** notified that a live session is running. See Decision #14.
- A second live request during an active session is ignored; a new session can be requested after the current one ends. See Decision #38.
- If the partner's phone cannot be reached, the requester sees a clear message plus the last known location and its age. See Decision #28.

## 6. Travel History

- The app keeps a trail of each partner's recent movements.
- How long the history is kept is configurable. The default is 30 days and the maximum is 6 months. See Decisions #4 and #15.
- There is one retention setting for both partners. See Decision #16.
- Every point that is sent is kept, with no simplification. See Decision #39.
- The app offers a backup (export) of the history as a GPX file and reminds the user to back up monthly. See Decisions #15 and #29.

## 7. Battery

- Each partner sees the other's battery level.
- A low-battery alert is sent to the other partner.
- A battery of 15% or lower counts as low. See Decision #17.

## 8. Speed & Dwell Time

- Speed and dwell time (how long a partner has stayed at a place) are calculated from the recorded points, not from continuous tracking.
- In power-saving mode the status shows "moving" or "stationary", not a number in km/h.
- Exact speed is shown only when precise data exists, for example during live mode. See Decision #5.
- A partner counts as "moving" after moving more than 200 m between updates. Dwell time starts counting after 10 minutes at one place. See Decision #25.
- The app does not conclude "they are together" or "on a trip" from a single noisy point (principle from the research report, see Decision #8).

## 9. Activity Status

- The app shows when the partner's phone was last used, as an indication of asleep or active. "Used" means the phone was unlocked. See Decision #27.

## 10. Home-Screen Widget

- A home-screen widget shows the partner's distance, status, and battery.
- The widget updates when the data changes, not by constant polling: when distance changes by more than 1 km or 10%, or the status or battery changes. See Decision #30.

## 11. Pausing Sharing

- Either partner can pause sharing their location.
- While paused, the other partner sees that sharing is paused. See Decision #3.
- When pausing, the user chooses a duration (sharing resumes automatically afterwards) or "until I turn it back on" (manual). See Decision #18.
- While paused, location, battery, and activity status all stop. The partner sees only that sharing is paused. See Decision #19.
- If a manual pause lasts 12 hours, the paused partner gets a reminder; the other partner is not notified. See Decision #40.
- Pause durations offered: 1 hour, 3 hours, until tomorrow, and manual. The partner is not notified when a pause starts or ends; the state is visible when opening the app or widget. See Decisions #31 and #33.

## 12. Out of Scope (for now)

- Virtual pets and games.
- iOS.
- Ads and third-party advertising or analytics SDKs.
- Interaction features (a "miss you" button, anniversary countdown, photo timeline): **deferred**. See Decisions #11 and #35.

## Glossary

- **Power-saving mode:** the default mode. Location is updated infrequently and in batches to save battery.
- **Live mode:** a short, on-demand session during which the partner's phone tracks precisely, then returns to power-saving mode.
- **Marked place:** a named place (home, office, campus) that triggers arrive and leave alerts.
- **Dwell time:** how long a partner has stayed at one place.
- **Accuracy radius:** the circle around a shown location within which the real position probably lies.

## 13. Appendix: Decision History

Numbered, append-only. A correction is a new entry that cites the old one.

1. 2026-12-08 — **No roles.** Both users are equal partners. Affects §2.
2. 2026-12-08 — **Android only** for this stage; iOS is out of scope. Affects §12.
3. 2026-12-08 — **Pausing sharing is allowed, and the partner sees that sharing is paused.** Affects §11.
4. 2026-12-08 — **History retention is configurable, default 30 days.** No upper limit decided yet. Affects §6.
5. 2026-12-08 — **In power-saving mode speed is shown as "moving" or "stationary", not km/h.** Speed and dwell time are calculated from recorded points. Affects §8.
6. 2026-12-08 — **Power-saving is the default; precise tracking only in time-limited live sessions.** Affects §1, §5.
7. 2026-12-08 — **No ads and no third-party SDKs** other than the push channel needed for live mode. Affects §1, §12.
8. 2026-12-08 — **Location is always shown with last-update time and accuracy radius;** the app does not infer "together" or "on a trip" from a single point. Affects §1, §3, §8.
9. 2026-12-08 — **Location data is sent over a secure connection and kept for a limited time.** Affects §1, §6.
10. 2026-12-08 — **Users: only the two partners** `(assumed, confirm)`; the user said there are no outside parties. Productisation is not planned. Affects §2.
11. 2026-12-08 — **Interaction features are undecided** (not needed or deferred). Affects §12.
12. 2026-12-08 — **One shared list of marked places;** either partner can add or edit. Affects §4.
13. 2026-12-08 — **Live session length is 5 minutes.** Affects §5.
14. 2026-12-08 — **A live session is silent:** the tracked partner is not notified. Affects §5. Note: this sits in tension with principle "Honest data" and Decision #3 (pausing is visible); revisit if it feels wrong in use.
15. 2026-12-08 — **History retention maximum is 6 months,** with a backup (export) option and a reminder to back up. Refines #4. Affects §6.
16. 2026-12-08 — **One retention setting for both partners.** Affects §6.
17. 2026-12-08 — **Low battery threshold is 15%.** Affects §7.
18. 2026-12-08 — **Pausing offers a chosen duration (auto-resume) or manual "until I turn it back on".** Refines #3. Affects §11.
19. 2026-12-08 — **While paused, location, battery, and activity status all stop;** the partner only sees "paused". Affects §11.
20. 2026-12-09 — **No record of live requests is kept or shown** (no audit log). Refines #14. Affects §5.
21. 2026-12-09 — **Linking uses a short-lived 6-character code.** Affects §2.
22. 2026-12-09 — **No password;** a recovery key given at first setup restores the account on a new phone. Affects §2. **Superseded by #62.**
23. 2026-12-09 — **Power-saving updates about every 15 minutes.** Affects §3.
24. 2026-12-09 — **A location older than 30 minutes is labelled as old.** Affects §3.
25. 2026-12-09 — **"Moving" means more than 200 m between updates; dwell time counts after 10 minutes.** Affects §8.
26. 2026-12-09 — **Place area is 150 m by default, adjustable per place.** Affects §4.
27. 2026-12-09 — **"Phone last used" means the phone was unlocked.** Affects §9.
28. 2026-12-09 — **A failed live request shows a clear message and the last known location with its age.** Affects §5.
29. 2026-12-09 — **Backup reminder is monthly; backup file is GPX.** Refines #15. Affects §6.
30. 2026-12-09 — **Widget updates when distance changes by more than 1 km or 10%, or status or battery changes.** Affects §10.
31. 2026-12-09 — **Pause durations: 1 hour, 3 hours, until tomorrow, manual.** Refines #18. Affects §11.
32. 2026-12-09 — **On unlink, the pair's data is kept until the retention period ends.** Affects §2, §6.
33. 2026-12-09 — **The partner is not notified when a pause starts or ends;** the state is visible in the app and widget. Affects §11.
34. 2026-12-09 — **Arrive and leave alerts apply to all marked places; a delay of a few minutes is accepted.** Affects §4.
35. 2026-12-09 — **Interaction features are deferred, and Nearly is only for the two partners** (not a product). Resolves #10 and #11. Affects §2, §12.
36. 2026-12-09 — **After unlink, both former partners can still read the old pair's data until retention ends.** Owner's choice, noted as a privacy trade-off against the recommended closed access. Refines #32. Affects §2.
37. 2026-12-09 — **A link code is valid for 10 minutes and single use.** Refines #21. Affects §2.
38. 2026-12-09 — **A second live request during an active session is ignored.** Affects §5.
39. 2026-12-09 — **History keeps every point that is sent.** Affects §6.
40. 2026-12-09 — **A manual pause sends a reminder to the paused partner after 12 hours;** the other partner is not notified. Refines #33. Affects §11.
41. 2026-12-09 — **The map uses OpenStreetMap data (MapLibre with a free tile provider), not Google Maps.** The map library and tile provider are outside services the owner accepts. Refines #7. Affects §1, §3.
42. 2026-12-09 — **The street address of the partner's latest location is shown, looked up from the exact (unrounded) location.** Chosen by the owner over the recommended rounded lookup; the lookup sends the partner's exact coordinates to an outside address service. Refines #7 and #9. Affects §3.
43. 2026-12-09 — **Success criteria for replacing Love8:** easy to use (UI/UX), no hotter phone or faster battery drain, accurate and non-misleading location, reliable arrive/leave notifications, and the partner is willing to use it. Judged by feel, not numeric targets. Affects §1.
44. 2026-12-09 — **Checkpoint after the first release:** both partners use Release 1 for a few days, then the owner decides to continue to Releases 2 and 3, adjust, or stop. Affects the roadmap.
45. 2026-12-09 — **Both partners use Android phones.** Android-only is therefore workable. Affects §2.
46. 2026-12-09 — **After unlinking, either former partner can link with someone new right away.** The old pair's data is unaffected and stays readable by both former partners until retention ends (#32, #36). Affects §2.
47. 2026-12-09 — **Narrow exception to "no constant polling" for linking:** only while the code screen is visible and the code is valid (max 10 minutes), the app checks every ~3 seconds whether the partner redeemed it. It stops in the background and after expiry. Everything else still follows Decisions #6 and #30. Affects PRD 01.
48. 2026-12-09 — **Same narrow exception for the paired screen:** only while the paired screen is visible, the app checks every ~3 seconds whether the partner has unlinked, and returns to the link screen by itself. It stops in the background. Extends #47; everything else still follows Decisions #6 and #30. Affects PRD 01.
49. 2026-12-09 — **Polling rule clarified by the owner:** the ban on constant polling applies to the main app screen (location, widget, sync), not to every screen. A light, cheap poll on another screen is allowed while that screen is visible when it clearly helps the user, but the developer or agent must ask the owner each time before adding one, so the owner can judge the cost. Clarifies #6, #30, #47, #48.
50. 2026-12-10 — **Map implementation and "Open in Maps".** The map uses MapLibre Native with OpenStreetMap data and MapTiler as the tile/style provider (free plan, API key kept out of the repository). Because OpenStreetMap has fewer named places than Google Maps in some areas, the map screen has an "Open in Maps" button that opens the partner's point in the maps app installed on the phone (Android `geo:` intent, OpenStreetMap web link as fallback). Nothing is sent by Nearly; the user picks the app and taps the button. Refines #41. Affects PRD 02.
51. 2026-12-10 — **Linked screen split.** Once linked, the app opens a full-screen map with one bottom panel; account, location permission and Unlink live on a separate "Connection" page one tap away. Affects PRD 01, PRD 02.
52. 2026-12-10 — **Richer map and profile (owner-directed).** The map draws a dashed line between the two points with the distance on it; tapping either point opens a detail card (name, accuracy, age of position, address once available) and focuses the camera; buttons focus on me, my partner or both. Each person has a profile made at account creation (before the link code step): a required name (max 30 characters) and an optional photo; initials in a coloured circle are shown when there is no photo. The photo is resized on the phone (256 px, JPEG, about 40 KB), the server refuses files above 200 KB, one photo per person (a new one replaces the old). Photos are stored as files on the VPS; this is only prepared in documents until the VPS is discussed (hard constraint #10). Dark map style follows the phone theme. Extends #50. Affects PRD 01, PRD 02.
53. 2026-12-10 — **Ideas recorded as proposals, not yet scheduled.** Each is placed in the module that owns its data and needs that module's own implementation and approval: a "partner is near" notification (03; arrive/leave alerts already exist in PRD 03 US2); a short note on the map, "meet in the middle" and walking/driving distance estimates computed from straight-line distance without routing (02); partner photo on the widget (07; the widget already shows distance, status and battery); one-tap "miss you" and relationship-day counter (05); one-tap SOS (04) that can also be a home-screen widget (07), with no location audit log (#14/#20). "Pause sharing for a set time" (auto-resume) was declined by the owner; the existing manual pause in PRD 08 is unchanged. Also added 2026-12-10: a thin trail of today's points (06) and export of my own data (08). "Approximate location" was declined by the owner. Checked 2026-12-10 against existing PRDs: the low-battery reminder (05 US1, #17) and speed during live mode (05 US2/F6) already exist, so they are not proposals. Related to #6, #8, #14, #20.
54. 2026-12-10 — **UI redesign on design tokens (owner-approved from mockup v3-2).** Look: plum palette, pill buttons, filled icons, pairing-style centred pages; one token set drives colours, space, radius, type (4 sizes, 2 weights), sizes and motion. Map, Places and History are bottom tabs; Profile and Connection stay as round buttons on the map; pausing is a "Sharing on" pill; "Ask for live position" is the map panel's one filled button. Animation is allowed and respects reduced motion. Extends #51 and #52 (their behaviour stays; only where the buttons live changes). Affects PRD 02 US3 (layout), design system.
55. 2026-12-10 — **Mockup 3.2 alignment details (owner-approved).** Single map focus button; requester can stop live early (DELETE /live, no audit log, no new polling); History shows one trail; onboarding has a name step and an in-app notification dialog; per-app language (system/English/Indonesian) with no backend change; toasts are short, mockup-style; pause confirmation is a centered modal. Details in revision-log.
56. 2026-12-10 — **Server operational log for troubleshooting (owner-decided, refines #14/#20).** The backend writes one log line per request (every endpoint, live included): method, path, status, duration, and the user id. It never records the query string, headers, bodies, tokens, coordinates, or message content, and internal (5xx) errors are logged with their cause. Files are daily (`nearly-YYYY-MM-DD.log` in `NEARLY_LOG_DIR`, default `logs`) and the backend deletes files older than 7 days. This is a server-side log for the owner only: the partner and the app never see it, so "no record of live requests is kept or shown" now means no product-level record or history; a live request can appear in the technical log for up to 7 days. Related to #14, #20.
57. 2026-12-11 — **Third-party libraries relaxed (owner-decided, refines #7).** A third-party SDK or library is allowed when it is small, free, and not an ad, analytics or tracking tool. Ads, analytics and tracking SDKs stay forbidden. A new dependency still needs a short note in the revision log (name, size, why).
58. 2026-12-11 — **Place icon (owner-decided, refines #12).** A place can have an optional icon, stored on the server as a short key from a fixed list (unknown keys fall back to a generic pin; no icon is valid). The app shows icon-only choices (a few common ones, with "Show all"); there are no Home/Work/Cafe/Other labels and the name is never filled from the icon. The icon is used in the places list, the place card and the map pin. Place area circles on the map are hidden by default and shown by a toggle. The list and card show the area and the creator as small icons instead of the words "Area around it" and "Added by".
59. 2026-12-11 — **Live is near real-time (owner-decided, refines #6, #30, #49).** During a live session (max 5 minutes) the tracked phone reads a precise position every 2 seconds and sends it only when it moved at least 2 m, plus a keep-alive every 15 seconds when it stands still. The requester's map polls only the latest point every 1 second, only while the map is visible and the session runs, never stacking requests, and the partner's dot glides to each new point. Outside live nothing changes: no new polling on the main screen beyond the existing 45 s visible-only poll, and no precise tracking. The live button ends by wall-clock time, not by a timer.
60. 2026-12-12 — **Settings menu (owner-decided).** One Settings page (gear on the map) holds: notification switches for arrive, leave, low battery and live, and the low-battery threshold (5–50 %, owned by the battery owner), stored on the server per user; the default place radius, the backup reminder and the theme (Light default, Dark, System) stored on the phone only; links to Profile, Connection and History; language; version and the map license. Turning a notification kind off stops the server from queueing it for that user; the live switch only hides the notification on the phone. No new polling and no tracking.
61. 2026-12-12 — **In-app update (owner-decided, refines #57).** The server publishes the newest APK in a small JSON file served publicly as `GET /app/version` (version, version code, HTTPS APK URL, SHA-256, notes). The app checks once when it opens and when the user taps "Check for updates" in Settings, never on a timer. A newer version code shows a dismissible dialog; Update downloads over HTTPS (the device token is never sent to the download host), verifies the SHA-256 and hands the file to the system installer, which also requires the same signing key. Needs `REQUEST_INSTALL_PACKAGES`. The release script writes the file; uploading it is the owner's step.
62. 2026-12-12 — **Sign-up and sign-in with Google or email (owner-decided, replaces #22).** An account is created with Google, or with email + password confirmed by a 6-digit code sent to that email (valid 10 minutes, 5 tries, single use). Sign-in is Google or email + password. "Forgot password" sends a 6-digit code to the email; the new password signs the phone in and signs out the old phones. Passwords are stored only as bcrypt hashes (minimum 8 characters). The recovery key is removed: moving to a new phone is just signing in. Accounts made before this change (no email) are discarded; everyone signs up again (dev data only). The server reads SMTP settings and the Google Web Client ID only from its environment; codes and sign-in attempts are rate limited. Google sign-in is hidden in the app until a Client ID is configured. Adds one small library (bcrypt, from `golang.org/x/crypto`) and, on Android, Google's Credential Manager libraries.
