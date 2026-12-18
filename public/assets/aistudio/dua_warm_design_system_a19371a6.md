---
name: "Dua Warm — Aibo UI Kit"
description: "Dua AI × Aibo Design System: Warm Paper canvas (#FAF9F5), Neutral-200 tonal cards (#ECEAE7), Brand Clay (#D97757) + Brand Ink (#141413) primary CTAs, verified AA borders (#9A8F7F), frosted capsule chrome, and exact Android shapes.css primitives."
---

## Overview

Dua Warm follows the **Dua AI × Aibo Design System** (`tokens.css` + `components.css` + `shapes.css`):

1. **Warm Paper Canvas, Not Pure White:** Base is `#FAF9F5` (`--color-brand-paper` light, `#141413` dark). Tonal cards and agent bubbles use `#ECEAE7` (`surface-muted`) borderless surfaces (`22px` radius), while floating chrome uses translucent white (`rgba(255, 255, 255, 0.94)`) with `1px solid #E3DACC` hairlines.
2. **Clay + Ink Primary CTA:** `components.css` pairs Brand Clay (`#D97757`) with Brand Ink (`#141413`) text on primary buttons, hovering to Ember (`#FFA359`), while secondary/chrome actions use Brand Ink (`#141413`).
3. **Verified AA Borders:** Interactive inputs and floating chrome use `--color-border-strong` (`#9A8F7F`, `3.02:1` on paper) with `3px` clay focus rings and warm `#E3DACC` (`--color-neutral-300`) hairlines.
4. **Frosted Capsule Chrome:** Mobile navigation orbs, intent bar, and bottom dock float as `9999px` capsules with warm `#E3DACC` hairlines and soft ambient shadow.
5. **Exact Shape Primitives:** `shapes.css` locks Android surfaces (`4px` Sentry input, `5px` Glance progress, `6px` CCR code block, `10px` activity row) alongside `22px` cards/bubbles and `28px` sheets.

## Colors

Every foreground role meets WCAG AA contrast (`>= 4.5:1` for text, `>= 3:1` for large UI elements) against its intended surface, synced directly with `tokens.css` and `components.css`.

- **Surfaces:** `canvas-bg` (`#FAF9F5` / `#141413`), `surface-muted` (`#ECEAE7` / `#21201E`), `surface-card` (`#FFFFFF` / `#262522`), `chrome-active` (`#E3DACC` / `#34322E`), and `user-bubble-bg` / `accent-soft` (`#F6E3DB` / `#362219`).
- **Status & Danger:** `status-error` (`#B3262E` light, `#FF6762` dark) is reserved for stop kill-switches and negative scope chips (`Cannot`). Semantic statuses always pair with an icon and label—never color alone.
- **Code & Terminal:** Syntax colors reuse system hues (`code-keyword`, `code-string`, `code-type`, `code-number`, `code-comment`), while `terminal-bg` remains `#141413` in both themes.
- **Widget Surfaces:** Android home-screen widgets use saturated color-blocked surfaces (`widget-ocean`, `widget-violet`, `widget-forest`, `widget-blush`, `widget-lime`, `widget-plum`, `widget-tangerine`, `widget-gold`, `widget-cobalt`, `widget-slate`) with high-contrast foreground ink.
- **Alpha & Overlay Values (CSS Reference):** `chrome` uses `rgba(255, 255, 255, 0.94)` (light) / `rgba(38, 37, 34, 0.92)` (dark); `scrim` uses `rgba(20, 20, 19, 0.40)` (light) / `rgba(0, 0, 0, 0.60)` (dark).

```yaml
colors:
  accent-brand: "#D97757"
  on-accent: "#FFFFFF"
  viewer-bg: "#141413"
  viewer-text: "#FAF9F5"
  tile-mint: "#9BE3B8"
  tile-cyan: "#3EC0EA"
  tile-yellow: "#FFD452"
  tile-violet: "#9D6AFB"
  tile-ink: "#141413"
  tile-brown: "#9A8F7F"
  tile-red: "#D52C36"
  tile-blue: "#1A85D4"
  tile-pink: "#D32A61"
  widget-ocean: "#007A85"
  widget-ocean-deep: "#005560"
  widget-sea-mint: "#6FE9DA"
  widget-violet: "#693ACF"
  widget-forest: "#1B5E3A"
  widget-blush: "#FFD6DF"
  widget-lime: "#C6F279"
  widget-plum: "#A631BE"
  widget-tangerine: "#D97757"
  widget-gold: "#FFD452"
  widget-cobalt: "#1A70E5"
  widget-slate: "#263238"
  widget-sun: "#FFD23F"
  light:
    primary: "#D97757"
    on-primary: "#141413"
    accent-brand-text: "#A33F24"
    accent-soft: "#F6E3DB"
    action-black: "#141413"
    on-action: "#FFFFFF"
    canvas-bg: "#FAF9F5"
    surface: "#FFFFFF"
    on-surface: "#141413"
    surface-card: "#FFFFFF"
    surface-muted: "#ECEAE7"
    chrome-active: "#E3DACC"
    user-bubble-bg: "#F6E3DB"
    hairline-border: "#E3DACC"
    active-border: "#141413"
    text-primary: "#141413"
    text-secondary: "#5E5E63"
    status-success: "#0F6B2C"
    status-success-bg: "#E6F4EA"
    status-info: "#0B4F80"
    status-info-bg: "#E4F1FB"
    status-amber: "#8A6A00"
    status-amber-bg: "#FBF3D9"
    status-error: "#B3262E"
    on-error: "#FFFFFF"
    status-error-bg: "#FBE7E8"
    code-keyword: "#A33F24"
    code-string: "#8A6A00"
    code-type: "#0B4F80"
    code-number: "#693ACF"
    code-comment: "#5E5E63"
    terminal-bg: "#141413"
    terminal-text: "#FAF9F5"
    terminal-dim: "#ADADB1"
    terminal-success: "#5ECC71"
    terminal-error: "#FF6762"
  dark:
    primary: "#D97757"
    on-primary: "#141413"
    accent-brand-text: "#FFA359"
    accent-soft: "#362219"
    action-black: "#FAF9F5"
    on-action: "#141413"
    canvas-bg: "#141413"
    surface: "#262522"
    on-surface: "#FAF9F5"
    surface-card: "#262522"
    surface-muted: "#21201E"
    chrome-active: "#34322E"
    user-bubble-bg: "#362219"
    hairline-border: "#363430"
    active-border: "#FAF9F5"
    text-primary: "#FAF9F5"
    text-secondary: "#ADADB1"
    status-success: "#5ECC71"
    status-success-bg: "#12301C"
    status-info: "#69B1FF"
    status-info-bg: "#0E2A3D"
    status-amber: "#FFD452"
    status-amber-bg: "#33290A"
    status-error: "#FF6762"
    on-error: "#141413"
    status-error-bg: "#3A1417"
    code-keyword: "#FFA359"
    code-string: "#FFD452"
    code-type: "#69B1FF"
    code-number: "#9D6AFB"
    code-comment: "#ADADB1"
    terminal-bg: "#141413"
    terminal-text: "#FAF9F5"
    terminal-dim: "#ADADB1"
    terminal-success: "#5ECC71"
    terminal-error: "#FF6762"
```

## Typography

Dua Warm pairs **Plus Jakarta Sans** across all UI headings, card titles, body copy, and chips (avoiding stock Roboto), with **Newsreader** reserved for optional editorial display greetings and **JetBrains Mono** (`--font-mono`) for code, diffs, and terminal output. Scale: Screen Title `28px` SemiBold (`-0.5px` tracking), Card Title `16px` SemiBold, Body `15px` Regular (`22px` line-height), and Labels/Chips `12px` Medium.

```yaml
typography:
  display-serif:
    fontFamily: "Newsreader"
    fontSize: 30px
    fontWeight: 500
    lineHeight: 36px
    letterSpacing: -0.4px
  headline-medium:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 28px
    fontWeight: 600
    lineHeight: 34px
    letterSpacing: -0.5px
  title-large:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: -0.2px
  title-medium:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-large:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 15px
    fontWeight: 400
    lineHeight: 22px
    letterSpacing: 0px
  body-medium:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  label-medium:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0px
  widget-hero:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 34px
    fontWeight: 700
    lineHeight: 40px
    letterSpacing: 0px
  widget-hero-mobile:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: 0px
  widget-fine:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 13px
    fontWeight: 500
    lineHeight: 18px
    letterSpacing: 0px
  code-medium:
    fontFamily: "JetBrains Mono"
    fontSize: 13px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  code-small:
    fontFamily: "JetBrains Mono"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

Dua Warm uses a **Floating Shell** architecture: content scrolls edge-to-edge on `canvas-bg` underneath a floating top bar (`44px` circular menu and profile buttons) and a floating 3+1 bottom navigation bar (`58px` capsule + detached `58px` utility circle).

- **Side & Card Insets:** `16px` (`screen-horizontal` and `card-padding`).
- **Scroll Clearances:** Lists add `84px` top clearance (`top-bar-clearance`) and `104px` bottom clearance (`bottom-bar-clearance`), increasing to `148px` when a `+` FAB floats above the nav (`fab-bottom-clearance`) or `172px` when the quick-add bar is present (`quickadd-bottom-clearance`).
- **Touch Targets:** Minimum `48px` × `48px` interactive hit area even when the visual button is `44px` (`size-circle`).

```yaml
spacing:
  screen-horizontal: 16px
  card-padding: 16px
  top-bar-clearance: 84px
  bottom-bar-clearance: 104px
  fab-bottom-clearance: 148px
  quickadd-bottom-clearance: 172px
  nav-gap: 12px
  list-gap: 20px
  icon-text-gap: 12px
  filter-gap: 16px
  grid-gap: 12px
  tile-padding: 14px
  settings-row-x: 16px
  settings-row-y: 14px
  sheet-section-gap: 18px
  touch-target: 48px
```

## Elevation & Depth

**Tonal separation first, subtle ambient lift for floating chrome.** Tonal cards (`#EFECE6` light, `#1F1E1C` dark) stay flat and borderless. Floating capsules (top orbs, composer bar, chips, and bottom dock) receive a `1px` stroke in `hairline-border` and a soft `6–8%` ambient shadow:

- **Floating Nav & Quick-Add Bar (`4dp`):** `0 4px 12px rgba(22, 22, 21, 0.08)` in light mode; `0 4px 14px rgba(0, 0, 0, 0.45)` in dark mode.
- **Floating Circle Buttons (`3dp`):** `0 3px 9px rgba(22, 22, 21, 0.06)` in light mode; `0 3px 10px rgba(0, 0, 0, 0.40)` in dark mode.
- **Raised Content (`2dp`):** Nested doc cards and source badges use `0 2px 6px rgba(22, 22, 21, 0.06)` in light mode; `0 2px 6px rgba(0, 0, 0, 0.35)` in dark mode.
- **Dark Mode Separation:** In dark mode, hairlines (`#35332E`) do most of the visual separation alongside deeper black shadows.

## Shapes

Shapes are soft and generous: `22px` for cards and chat bubbles, `28px` on the top corners of bottom sheets, and full `CircleShape` pills (`9999px`) for floating bars, chips, and buttons.

```yaml
rounded:
  DEFAULT: 22px
  card: 22px
  bubble: 22px
  sheet: 28px
  pill: 9999px
  filter: 10px
  doc: 18px
  thumb: 12px
  badge: 7px
  code: 14px
  inline-code: 6px
```

## Motion & Micro-interaction

Movement is calm and quick, never exceeding `400ms`. Five duration tokens scale with the distance and size of the surface moving.

- **Easing:** `ease-enter` (`cubic-bezier(0.05, 0.7, 0.1, 1)`) for arriving surfaces, `ease-exit` (`cubic-bezier(0.3, 0, 0.8, 0.15)`) for leaving surfaces, `ease-standard` (`cubic-bezier(0.2, 0, 0, 1)`) for in-place state changes, and `linear` strictly for progress indicators.
- **Patterns:** Sheets slide up; toasts rise; dialogs fade and scale gently; new screens fade through without sideways sliding.
- **Haptics & Reduced Motion:** Haptics are reserved for Confirm, LongPress, Toggle, SegmentTick, threshold ticks, and Reject—never during typing, scrolling, or streaming. `prefers-reduced-motion` disables movement and presents states immediately in words.

```yaml
motion:
  instant:
    duration: 120ms
    delay: 0ms
    timingFunction: linear
  quick:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  standard:
    duration: 200ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  calm:
    duration: 250ms
    delay: 0ms
    timingFunction: cubic-bezier(0.05, 0.7, 0.1, 1)
  gentle:
    duration: 400ms
    delay: 0ms
    timingFunction: cubic-bezier(0.05, 0.7, 0.1, 1)
```

## Voice & Content Strategy

- **Tone:** Calm, direct, and reassuring. Speak plainly without technical jargon or exclamation marks.
- **Capitalisation:** Sentence case across all headings, buttons, tabs, and menu items.
- **Action Labels:** Use concise verb phrases that name the outcome ("New chat", "Retry", "Not now", "Show full answer", "Delete"). Destructive actions name themselves ("Delete") and use `status-error` + `on-error`.
- **States:** Empty states pair an icon tile, a friendly title, one line of help, and one primary forward action. Errors state what happened in plain language and offer a single recovery action ("Try again").

## Android Widgets & Iconography

Home-screen widgets follow the Glance/Compose widget DSL (`prelude.js`) with adaptive sizing (`small`, `wide`, `tall`, `large`), `ColorProvider(light, dark)` paired palettes, and `fontFeatureSettings: "tnum"` (tabular numerals) for metrics, clocks (`TextClock`), and countdowns (`Chronometer`).

- **Widget Hierarchy:** `16dp`–`20dp` outer padding; `20dp` header icon + `15sp` soft label; bold hero KPI (`34sp` stepping down to `28sp`); embedded sub-cards (`16dp` radius) for lists, charts (`Chart`, `Dots`, `Canvas`), or tactile objects (folded sticky notes, serrated receipts, stacked envelopes, tide/wave fills).
- **Canonical Iconography:** `icon-names.txt` defines the 378 supported `Icon(name)` glyphs rendered at `20dp` standard (`14dp` inside `20dp` check circles), mapped to Material Symbols Outlined in HTML previews.
- **Reference Archetypes:** `surf` (tide curve + 24h swell bars), `calendar` (countdown banner + event pills), `chat_replies` (stacked reply pills), `clocks` (day/night world clock tiles), `meeting_prep` (folded note card), `shopping` (serrated receipt checklist), `sprint` (burndown area chart + issue rows), `trip` (route progress + packing list), `unread_mail` (stacked envelope), and `water` (wave fill + undo/add controls).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Banner** → `@components/banner.html` — `banner-info`, `banner-with-action`, `banner-dismissible`
- **Button** → `@components/button.html` — `button-primary`, `button-secondary`, `button-destructive`, `button-primary-disabled`, `button-icon`, `button-icon-send`, `button-icon-fab`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-filled-assistant`, `card-filled-user`, `card-action`, `card-interactive`, `card-interactive-2`
- **Checkbox** → `@components/checkbox.html` — `checkbox-standard`, `checkbox-group`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-error`, `input-field-disabled`, `input-field-icon`
- **Radio** → `@components/radio.html` — `radio-standard`
- **Tabs** → `@components/tabs.html` — `tabs-horizontal`, `tabs-with-icon`
- **Toast** → `@components/toast.html` — `toast-success`
- **Toggle** → `@components/toggle.html` — `toggle-standard`, `toggle-standard-on`, `toggle-standard-disabled`, `toggle-label`, `toggle-description`
- **Typography** → `@components/typography.html` — `typography-display-serif`, `typography-display`, `typography-title-large`, `typography-title-medium`, `typography-body`, `typography-body-medium`, `typography-label`, `typography-widget-hero`, `typography-widget-fine`, `typography-code-medium`, `typography-code-small`
- **Widget Card** → `@components/widget-card.html` — `widget-surf-tide`, `widget-water-tracker`, `widget-meeting-note`, `widget-sprint-pace`
