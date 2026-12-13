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

## 9. UI/UX corrections to look for (the redesign has its own list in section 10)
- Touch targets at least 48dp, text never clipped at font 2.0, snackbars above the keyboard.
- Record anything off here and report it.

## 10. Redesign check (spec Decision #54, design system section 7)
Run on a phone or emulator, light and dark theme, English and Indonesian, font scale 1.0, 1.5 and 2.0, and at 320 dp width (Developer options, smallest width). Nothing below has been looked at on a device yet; the agent only ran the automatic checks (ktlint, detekt, unit tests, lint, assemble).

**Look and proportions (all screens)**
- Text uses only four sizes; secondary text is now 16 or 12 sp (was 14). Look for clipped or overlapping text, especially on the map sheet, Places cards, History controls, Connection, and the link step.
- Buttons are pills and at least 48 dp tall; full-width form buttons are 56 dp. Cards are 20 dp, sheets and dialogs 28 dp, fields 12 dp.
- Dark theme: dialogs, sheets, the bottom bar and the widget use the aubergine surfaces (no lavender tint). The strong field border is visible on both themes.
- Contrast: status chips (green, amber, red), grey captions on the cards, and the text on the filled button are readable.

**Navigation**
- Map, Places and History are bottom tabs; the selected tab keeps its state when you switch. Back from a tab returns to the map.
- Profile and Connection are round buttons on the map and open pages with a "Back to map" button (no bottom bar there).
- The bottom bar is hidden on the onboarding steps and on the forced location page.

**Map (PRD 02, 04, 08)**
- "Sharing on" pill pauses (opens the choice sheet) and, while paused, shows "Paused" and resumes on tap.
- The sheet shows partner header and status chip (Moving, Stationary N min, Old position, Paused), distance as the big number, three fact tiles (Near or Address, Battery, Accuracy), and one filled button: "Ask for live position", or "Resume" while you are paused.
- States: partner paused (note instead of numbers), nothing shared yet, failed load with retry, no map key message.
- Tapping a point opens the detail card; focus buttons (me, partner, both) still move the camera.
- Large font: the main button goes full width and the two icon buttons drop below it.

**Places and History (PRD 03, 06)**
- Places: header, cards with area, empty state with an add button, failed state with retry, add button disabled at 50 places. The add and edit form is now a centred dialog; delete still asks first.
- History: "Partner or me" and range controls, trail in the right colour (partner primary, me blue), empty and failed states, "Manage history" opens and closes with a slide and contains backup, retention and delete. The backup-due note shows outside it.

**Profile, Connection, onboarding (PRD 01, 02)**
- Connection: link thread fills in when the page opens; location row shows On or Off with the permission button when needed; Unlink asks first.
- Profile: avatar (initials on blue), add, change and remove photo, name counter, error under the field.
- Onboarding step bar (5 bars) on recovery key, name, link, and the two location steps. Link step: dashed thread, code card with copy icon, countdown chip turning amber in the last minute, expired state with a tonal "Create a new code" button.

**Notifications and widget (PRD 03, 05, 07)**
- Alert and live-sharing notifications show the plum accent colour.
- Widget: 24 sp distance, one detail line "Battery N% · As of time", amber text when the partner is paused, readable in dark theme, still capped at font 1.3x. An already installed widget updates on its next change.

**Motion**
- Sheet resize, segmented control, step bar, chevron, thread line and "Manage history" animate; with system animations turned off (Developer options, animator duration scale off) they do not animate and nothing breaks.

## 11. Notifications (release 1.2, needs a real phone)
Emulators do not deliver geofence events (Geofence Manager stays "unregistered"), so these need two real phones:
- Arrive and leave a place with the partner's app killed and the screen off: one notification each, never a second "arrived" while staying inside (also after the 15-minute sync).
- Low battery at the owner's threshold; the partner's switch off in Settings means no notification.
- Live request: partner gets the request, and the live banner counts down.

## Not done by the agent
- Real-device test, VPS deployment, Cloudflare, FCM (optional, `google-services.json` kept local only).

## 12. Accounts (release 1.2, spec Decision #62)

- Sign up with email + password: a 6-digit code arrives by email; wrong code, expired code (10 min) and 5 wrong tries are rejected.
- Sign in with email + password; wrong password shows an error.
- Forgot password: code, new password, old phones signed out.
- Google sign-in (needs a Google account on the device and an Android client with the matching SHA-1).
- Sign out from Settings returns to the sign-in page.

