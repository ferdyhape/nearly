# feat(ui): redesign on design tokens (slices 1 to 5)

Branch: `feat/redesign-tokens` (not pushed). Draft PR description, not committed.

## What changed

The owner approved the mockup `redesign-mockup-v3-2.html` and asked for the Kotlin UI to be built on tokens (spec Decision #54, revision log 2026-12-10). Five slices, one branch:

1. **Tokens, tab bar, map.** New colour roles (status, "self", strong control border), space, icon, avatar, hero and component sizes, a 4-size 2-weight type scale, motion durations. Map, Places and History are bottom tabs; Profile and Connection stay round buttons. Map: "Sharing on" pill, partner sheet (status chip, 48 sp distance, three fact tiles, one filled button).
2. **Places and History.** Shared `PageHeader`, `SegmentedControl`, `StatePanel`, `InfoNote`; place cards; trail with partner and "me" colours; collapsible "Manage history".
3. **Profile and Connection.** `LinkThread`, `SettingRow`; location access as a card with an On or Off chip; avatar in the "self" colour.
4. **Pairing and onboarding.** Step bar, link step header and code card with countdown chip, `OrDivider`, shared field colours.
5. **Dialogs, notifications, widget.** Surface-container roles so dialogs follow the app surfaces; tonal pause choices; place form as a centred dialog; plum accent on notifications; widget on token colours and sizes (values repeated in `widget.xml`, RemoteViews cannot read Compose tokens).

Housekeeping: unused tokens and the orphaned `places_empty` string were removed.

## Checks run (in the owner's terminal)

`ktlintCheck`, `detekt`, `testDebugUnitTest`, `lintDebug`, `assembleDebug`: all pass on the final state.

## Not verified

- Nothing has been looked at on a phone or emulator. See `docs/development/manual-test-plan.md` section 10 for what to check (light and dark, English and Indonesian, font scale 1.0 to 2.0, 320 dp).
- Text sizes changed app-wide (secondary text 14 sp becomes 16 or 12 sp): other screens may clip.
- No UI component tests exist for the new components.

## Not built (needs data or an owner decision)

Partner name and photo, place types and the "Today" timeline, "phone last used", the 12 h pause and monthly backup reminders, map pin glide and live pulse animations, skeleton shimmer, a single cycling focus button (kept three buttons per PRD 02 US3).

## Documents updated

Spec Decision #54, PRD 02 US3 layout line, `04-design-system.md` section 7, `codebase-map.md`, `revision-log.md`, `work-log.md`, `checklist.md` (tracker row), `manual-test-plan.md` (section 10).

## Do not commit

`android/.kotlin/` (Gradle artefact) and `html-playground/` (mockups and this draft).

🤖 Generated with [Claude Code](https://claude.com/claude-code)
