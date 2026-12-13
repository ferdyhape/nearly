# Design System — Nearly

**Status:** Draft — redesign built in five slices (section 7), not yet checked on a device; sections 2 to 6 above still describe the pre-redesign look and need a rewrite after the owner's device check

The owner has not decided any visual direction. Sections are marked "Not decided" instead of inventing values.

## 1. Principles

- Light and fast: the app should feel small and not use heavy animation (`PROJECT_BRIEF.md`: "animation minimal").
- Honest data: every location shows its age and accuracy (spec Decision #8), and paused or old data is clearly labelled.
- Status is shown with text as well as color `(assumed, confirm)`.
- Easy to use is a stated goal of the project (owner, 2026-12-09), judged by the owner and the partner at the checkpoint after Release 1.
- Other principles: Not decided.

## 2. Layout

Owner-confirmed 2026-12-09 (implemented on the Pairing screen): plain pale background; content centered vertically; a centered header (icon in a circle, title, optional subtitle); flat sections directly on the background (cards only for highlighted content such as codes); full-width pill buttons; confirmations are centered dialogs, not bottom sheets. Other screens: Not decided.

### 2.1 Button and action rules (from the owner's `design-principles` skill, ferdy-craft)

Rules only, not shapes. Owner re-stated these on 2026-12-09 after full-width buttons were overused; read them before adding any control:

- **One filled primary per screen** (BTN-2). Everything else is secondary (tonal) or tertiary (text). Do not make every action a full-width pill; full width is for the single primary on a form or onboarding step.
- **Icon first when the meaning is clear** (BTN-5): Refresh, Open in Maps, Edit use an icon button with a `contentDescription` (EN+ID string). Icon-only is fine for familiar glyphs; keep a text label when the icon is ambiguous.
- **Do not highlight what need not be highlighted** (CORE-1, CORE-5): rare or low-stakes actions (Unlink, debug tools, Back) are text buttons at their natural width, never filled or outlined full-width.
- **Danger** actions (Unlink) are text-styled in the error color and always ask for confirmation (BTN-2).
- **Touch target** at least `Dimens.MinTouch` (48dp), one line, never wrapping (BTN-3). Sizes and gaps come from `Dimens` (CORE-4).
- While busy, a button is disabled and its label may become a progressive verb (BTN-7).
- Before building any screen, re-read the skill: `skills/design-principles` in `ferdyhape/ferdy-craft` (foundations, structure, states-and-verification). Verify on the emulator by looking (CORE-12).

### 2.2 Rules adopted from the owner's Kantong Ajaib design system (rules only, not components)

Source: `Kantong-Ajaib/docs/architecture/04-design-system.md` section 7 (latest on `main`, 2026-12-04). The web look (PWA, gradients, cards) is NOT copied; only these rules apply to Nearly. Owner asked to write them down on 2026-12-09 so they are not forgotten.

- **Tokens only.** Colors, spacing, radii, text sizes, weights, elevations go through `ui/theme/` (`Dimens`, `Color`, `Type`). No raw dp, hex, or weights in screens; if the scale lacks a value, add the token first. One style per role; do not invent a new variant.
- **Information priority.** Per screen: (1) main number/status, (2) main action, (3) 3-4 rows or one chart, (4) a "See all" link. Parent is brief, detail is complete; never cram a screen. One screen, one purpose.
- **Persistent navigation lives outside content.** Entry points to other areas (Profile, Connection) are round icon buttons on the screen's top bar or corner, each with a `contentDescription` and `MinTouch` target; the order is stable. Do not bury them inside another page.
- **Icons replace text on parent screens** when the meaning is universal and one icon means one thing app-wide; same icon set. Never rely on an icon or color alone for critical info (distance, stale, danger): add text.
- **Typography hierarchy.** Not everything bold; at most 2-3 weights per screen; size follows priority; one focal point. Numbers use tabular figures.
- **Alignment.** Centered content screens (Pairing style) center all text; do not mix left-aligned text with centered controls.
- **Honest states.** Empty (icon or sentence plus an action), failed (retry), loading skeleton shaped like the real layout; one screen, one skeleton; zero shows 0, unknown shows a dash.
- **Long text is hostile.** Names of 30+ characters or unbroken words: wrap or ellipsize (max 2 lines), never widen the layout; amounts do not wrap.
- **Fields.** Choose the control by data type (pick, tap, stepper, type last). Floating or fixed label, inline error below the field in the error color, counter for limits. Sheets and dialogs sit above the keyboard (`imePadding`); the main action is in the thumb zone.
- **Sub-screen back.** A back control returns to where the user came from, with a short label; new sub-screens register their parent.
- **Verify by looking** at 360dp width, large font, dark theme, keyboard open, no network, and long text; report only what was actually seen.
- **Deviations:** ask first, log in the revision log.

### 2.3 Spacing (padding and margin)

All spacing comes from `Dimens` (CORE-4); screens never use raw dp.

| Token | dp | Use |
| --- | --- | --- |
| `ScreenPadding` | 24 | Outer padding of every full page |
| `GapSection` | 24 | Space between sections of a page |
| `GapField` | 16 | Between fields, buttons and text in one section; margin of controls floating over the map |
| `CardPadding` | 16 | Inside a card or the map panel |
| `GapTight` | 8 | Between closely related items (icon buttons in a row, text lines in one block) |
| `MinTouch` | 48 | Minimum size of every tappable control |

Rules: space between items of one group is smaller than space between groups; floating controls keep `GapField` from every screen edge; padding is symmetric unless a keyboard or system bar inset is applied (`imePadding`, system bars); if a spacing is needed that is not in the table, add a token first and list it here.

### 2.4 Long text and stress tests

- A highlighted value (distance, title) may wrap to at most 2 lines, then ends with an ellipsis; the full text belongs in a detail view.
- Secondary single-line text that is not highlighted and may be too long (status lines, labels) scrolls sideways with `basicMarquee()` instead of wrapping or clipping.
- Under a large system font (scale above 1.3) a row of text plus buttons becomes a column: text gets the full width and the buttons go below it (`InfoPanel`).
- User text fields cap their length (name: 30) and never push other content off screen.
- Stress checklist per screen (from ferdy-craft S1-S18, mobile subset): 200+ character and unbroken words, empty/1/many items, widths 320/360/412 dp, font scale 1.0/1.5/2.0, light and dark theme, second language (Indonesian is longer), failed network, keyboard open, double tap.

### 2.5 Consistency status

- Tokens: screens under `ui/` use `Dimens`/theme only. Audit 2026-12-10 found one raw value left, `CODE_LETTER_SPACING = 4.sp` in `PairingContent.kt` (to move into `Dimens`).
- Same role, same style: map icon buttons (Profile, Connection) share `MapIconButton`; panel actions share `FilledTonalIconButton`; every full page uses `ScreenHeader`.
- Checked by looking on the emulator (2026-12-10): map, profile, linked page and forced location page in light theme at default size; map and profile in dark theme with font scale 1.5; profile with the keyboard open. Notes: the map tiles stay light in dark theme (only the chrome follows the theme). Stress (320 dp, font 2.0, Indonesian): map panel and Connection and Profile pages checked after the large-font layout fix. At 360dp width: map and profile fit, and a 30-character name without spaces stays inside the field (capped at 30). Not yet checked: every other form with the keyboard open.
- Screens added 2026-12-10 (Places, History, controls/live/pause on the map, widget, moving/stationary line): checked by uiautomator dump on the emulator, not by pixel. History: font 2.0, 840 px wide, Indonesian, every button reachable by scroll. Map panel status line: "Stationary · N min · place · Battery" scrolls instead of wrapping. Widget: light and dark, font 2.0 (text capped at 1.3x, so distance, battery and time all fit). Not yet checked: History in dark theme, widget in paused state, Places/History with the keyboard open on a narrow screen.
- Any new screen must be added here with its check result.

## 3. Visual Tokens

Owner-confirmed 2026-12-09 (implemented): soft plum primary with orchid accents on a pale petal base (revised after the owner's reference image), light and dark following the system, no dynamic color; shapes 12/20/28dp. Values live in `ui/theme/` (`Color.kt`, `Theme.kt`, `Dimens.kt`, `Type.kt`). Fonts beyond the system default: Not decided.

## 4. Core Components and Reuse Rules

Not decided. Known screens that will exist, from the PRD: map, status, places list, history, pause control, widget.

## 5. Accessibility and Language

The app has two UI languages, English (default) and Indonesian, through `strings.xml` and `values-in/strings.xml` (owner, 2026-12-09). Which one is the product default is still not decided.

## 6. Not Yet Decided

- Visual direction and tokens.
- App display language.
- Dark mode.
- Widget sizes.

## 7. Redesign and tokens (2026-12-10, spec Decision #54)

The owner approved the mockup `html-playground/redesign-mockup-v3-2.html` (not part of the app) and asked that every screen be built on tokens. Work is sliced; this section is the target, and each slice updates section 2.5 with what was checked.

**Look:** plum primary, pale petal background, pill buttons, filled Material icons, pairing-style centred pages, one focal number per screen (the distance on the map), one filled button per screen, tinted soft shadows, animation allowed (stops under the system reduced-motion setting).

**Token files (`ui/theme/`):**

| Kind | Where | Values |
| --- | --- | --- |
| Palette and roles | `Color.kt`, `NearlyColors.kt`, `Theme.kt` | Existing plum/orchid/aubergine set, plus NEW Moss (ok), Amber (warn), Berry (error), Sky ("self": the person using the phone), `PlumOutlineStrong` (form control border). Material error roles use Berry. `MaterialTheme.nearly` gives ok, warn, self and control border. |
| Space | `Dimens.kt` | 4, 8, 12, 16, 24 in use (`GapTight` 8, `GapField` 16, `GapSection` 24, `ScreenPadding` 24, `CardPadding` 16, plus `Space4` and `Space12`); 32, 48, 64, 96 are added only when a screen needs them |
| Radius | `Dimens.kt` | 12 (`RadiusSmall`), 20 (`RadiusMedium`), 28 (`RadiusLarge`), pill and circle for buttons, chips and people |
| Type | `Type.kt` | 4 sizes (caption 12/16, body 16/24, title 24/32, display 48/48), 2 weights (Normal, SemiBold). Every Material slot maps to one of them. Code and recovery key use the monospace styles. |
| Sizes | `Dimens.kt` | Touch 48 (`MinTouch`), button 56 (`ButtonHeight`), row 56 and 72, chip 40 (draws 40, keeps a 48 touch area), badge 24, icons 16/20/24/32, avatars 24/32/40/48/96, hero 64 and 112, trail 200 (the bottom bar is Material's own 80 dp) |
| Elevation | `Dimens.kt` | `ElevationNone` 0, `ElevationCard` 1, `ElevationFloating` 8 |
| Motion | `Motion.kt` | `FAST` 150, `BASE` 250, `SLOW` 400, `GLIDE` 800, `LOOP` 1600, `STAGGER` 50 (ms); `Standard` and `EaseOut` easings |

**Rules (unchanged and still binding):** a screen never uses a raw dp, hex, weight or millisecond value; if the scale lacks a value, add the token first and list it here. New UI text needs English and Indonesian strings.

**Structure changes:** Map, Places and History are bottom tabs (`ui/components/NearlyNavigationBar`); Profile and Connection stay as round buttons on the map's top bar with a Back button; pausing is the "Sharing on" pill; "Ask for live position" is the one filled button of the map sheet (spec Decisions #51, #52, #54).

**Slices:** (1) tokens, theme, bottom navigation, map screen: built 2026-12-10. (2) Places, History: built 2026-12-10. (3) Profile, Connection: built 2026-12-10. (4) Pairing and onboarding screens: built 2026-12-10. (5) Dialogs, notifications, widget: built 2026-12-10.

**Known gaps after slice 1:** partner name and photo are not loaded by the app yet (the sheet shows the generic partner label and its initial); "phone last used" and the 12 h pause and monthly backup reminders from the PRDs are not built, so they are not designed in yet; the map focus buttons stay three buttons (PRD 02 US3) instead of the mockup's single cycling button; large-font and 320 dp checks are still to be done on the emulator.

**Slice 2 notes (Places, History):** content pages use a centred `PageHeader` (64 dp icon circle, title, subtitle); lists are cards with an icon tile; ranges and "partner or me" are `SegmentedControl`s; empty and failed states are `StatePanel`s with a retry or add action; backup, retention and delete sit in a collapsible "Manage history" section. Left out on purpose because the app has no data for them: the "place type" picker (home, work, café) and the "Today" timeline of arrive and leave events from the mockup. Both need an owner decision and a data-model or inbox change first.

**Slice 3 notes (Profile, Connection):** the Connection page shows a `LinkThread` (two dots joined by a solid line once linked), the title, a `SettingRow` card for location access (icon tile, "Allowed all the time" or the permission text, an On or Off `StatusChip`) with the permission button under it when needed, and Unlink as a red text button with the existing confirmation dialog. The profile avatar uses the "self" colour (initials on blue) so "me" and "partner" read the same way as on the map; photo actions are a tonal "Add a photo" button and a red "Remove photo"; the name field uses the strong control border token.

**Slice 4 notes (pairing and onboarding):** the first-run steps share a `StepBar` (5 bars: recovery key, name, link, then the two location steps). The link step opens with a `LinkThread` (dashed line and an empty dot while not linked) instead of the hero mark; the link code is a `CodeCard` with a copy icon and a `CountdownChip` that turns amber in the last minute; an expired code shows an error chip and a tonal "Create a new code" button; "or" is an `OrDivider`. All text fields use `nearlyFieldColors()` (strong border) and the 12 dp shape. The welcome, recovery-key and permission pages keep the existing centred `ScreenHeader` with its drawn hero mark (owner-confirmed 2026-12-09). The Connection page's thread fills in when the page opens.

**Slice 5 notes (dialogs, notifications, widget):**
- Theme: the Material surface-container roles are now set (white and petal in light, aubergine in dark), so dialogs and sheets use the app's surfaces instead of the Material baseline tint. Dialogs keep the 28 dp corner (`NearlyShapes.extraLarge`).
- Pause sheet: choices are tonal rows (12 dp radius, 56 dp tall).
- Place form: a centred dialog (28 dp radius) instead of a bottom sheet, as design system 2.1 asks for non-sheet confirmations; delete still asks for confirmation.
- Notifications: both the alert notifications and the live-sharing notification use the plum accent (`R.color.notification_accent`).
- Widget: 28 dp corners, white or aubergine surface, a 24 sp distance and one 12 sp detail line (battery and "as of" joined by a dot); a paused partner shows in the amber colour. RemoteViews cannot read Compose tokens, so `res/values/widget.xml` and `res/values-night/widget.xml` repeat the token values and must be kept in step with `Color.kt` and `Dimens.kt`. No animation is possible in a widget.

**After the five slices:** the redesign is built and passes the automatic checks, but nobody has looked at it on a device yet. Open items: owner check on the emulator or phone (proportions, dark theme, large font, 320 dp), then a rewrite of sections 2 to 6 of this document to match, partner name and photo (needs data), place types and the Today timeline (need data and an owner decision).

**Token clean-up (2026-12-10):** tokens that no screen used were removed (space 32 to 96, icon 48, avatar 56, nav height, the 3 dp stroke, the old code letter spacing) and the unused `places_empty` string was dropped. `Motion.GLIDE`, `LOOP` and `STAGGER` stay defined for the planned pin and pulse animations on the map, which are not built yet.

