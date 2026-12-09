# Design System — Nearly

**Status:** Draft — mostly not decided

The owner has not decided any visual direction. Sections are marked "Not decided" instead of inventing values.

## 1. Principles

- Light and fast: the app should feel small and not use heavy animation (`PROJECT_BRIEF.md`: "animation minimal").
- Honest data: every location shows its age and accuracy (spec Decision #8), and paused or old data is clearly labelled.
- Status is shown with text as well as color `(assumed, confirm)`.
- Easy to use is a stated goal of the project (owner, 2026-12-09), judged by the owner and the partner at the checkpoint after Release 1.
- Other principles: Not decided.

## 2. Layout

Owner-confirmed 2026-12-09 (implemented on the Pairing screen): plain pale background; content centered vertically; a centered header (icon in a circle, title, optional subtitle); flat sections directly on the background (cards only for highlighted content such as codes); full-width pill buttons; confirmations are centered dialogs, not bottom sheets. Other screens: Not decided.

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
