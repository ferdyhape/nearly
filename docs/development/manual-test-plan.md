# Manual Test Plan

Use two devices or emulators (see [local-testing.md](local-testing.md)). Run each in light and dark theme, English and Indonesian, font scale 1.0 and 2.0.

## 1. Pairing and account (PRD 01)
- Wrong code, expired code, used code: clear error, visible above the keyboard.
- Third account tries a taken code: refused.
- Recovery on a new device.
- Code field accepts 6 characters only (agent verified: 8 typed, 6 kept).
- Agent verified on a third emulator: wrong code shows "That code is invalid, expired, or already used." under the field (same message for expired, used, taken, by design). Used/expired/third-account rules are covered by backend HTTP flow tests.
- Note: three emulators at once make the system slow (ANR in system UI); not an app bug.

## 2. Map and location (PRD 02, 03)
- Distance, battery, "Updated N min ago" update on the 45 s poll and on refresh.
- Position older than 15 minutes shows the old-position warning.
- Long place names scroll (marquee), nothing is cut off.
- Permission "all the time" is required; denial blocks with an explanation.

## 3. Privacy and pause (PRD 08)
- Pause sharing: partner sees "paused", no data collected. Resume works.
- Delete my history clears points (check "Me" chip shows 0 afterwards; a single re-sent point may appear, to be confirmed).

## 4. Live request (PRD 04)
- Request, partner gets notification, accept, precise fixes for max 5 minutes, session ends.
- Pause or already-live gives a clear message. No record of requests is kept.
- Agent verified on emulators: request, partner notification, tap starts foreground service, service stops after 5 minutes, second request shows "already running".

## 5. Places (PRD 05)
- Add a place from the current position, choose a radius.
- Arrive notified the partner on the emulator; leave not yet verified. Errors appear inside the sheet.

## 6. Status (PRD 05)
- Moving a few hundred metres shows "Moving". Staying put 10+ minutes shows "Stationary · N min".
- Not verified by the agent end to end: "Moving" (backend unit-tested only).

## 7. History (PRD 06)
- Partner and "Me" trails, retention chips, delete dialog, GPX export share sheet.
- Dark mode not yet viewed.

## 8. Widget (PRD 07)
- Add the widget; check distance, battery, "As of" time.
- Agent saw: light and dark OK. Font scale 2.0 fixed (text capped at 1.3x) and verified. Paused state not verified.

## 9. UI/UX corrections to look for
- Touch targets at least 48dp, text never clipped at font 2.0, snackbars above the keyboard.
- Record anything off here and report it.

## Not done by the agent
- Real-device test, VPS deployment, Cloudflare, FCM (optional, `google-services.json` kept local only).
