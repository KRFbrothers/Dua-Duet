# Aibo Design System

A clean, organized design system extracted from the app's raw asset dump
(`assets.zip` — 1,005 files, 9.1 MB). Everything here is production-ready:
standard SVG icons, design tokens, fonts, illustrations and reusable styles.

---

## What was done

| Step | Result |
|------|--------|
| De-duplicated input | Both uploaded zips were byte-identical (same MD5) → processed once |
| Decoded Android binary XML (AXML) | 271 vector drawables → standard SVG |
| Removed junk / unused | 13 files removed (test placeholder, duplicates, non-design assets) |
| Extracted shape/gradient styles | 18 reusable CSS styles |
| Extracted design tokens | Colors, typography, spacing, radii, elevation, motion |
| Organized | 16 icon categories, fonts, illustrations, tokens, styles |

**Before:** 1,005 files, flat Android resource dump (binary XML, no structure)
**After:** 271 clean files, 3.8 MB, organized design-system tree

---

## Structure

```
design-system/
├── README.md
├── manifest.json              # full inventory + removed-items report
├── tokens/
│   ├── tokens.css             # CSS custom properties (drop into any project)
│   ├── colors.json            # semantic palette + extracted frequency
│   ├── typography.json        # font families + type scale
│   └── spacing.json           # spacing, radii, stroke, icon sizes
├── styles/
│   └── shapes.css             # 18 reusable shape / gradient / layer-list styles
├── fonts/
│   ├── anthropic_sans.ttf / _italic.ttf
│   ├── anthropic_serif.ttf / _italic.ttf
│   ├── jetbrains_mono.ttf
│   ├── app_text.ttf
│   ├── trimmed_math.otf
│   └── cds_icon_symbols.ttf
├── illustrations/             # 17 webp (light + dark variants)
└── icons/
    ├── channel-glyphs/line/   # 33 line glyphs
    ├── channel-glyphs/wash/   # 33 wash glyphs
    ├── file-types/light/      # 53 file-type icons
    ├── file-types/dark/       # 50 dark-mode variants
    ├── ui/                    # 18 UI icons (edit, code, mic, play, …)
    ├── notifications/         # 11 notification marks
    ├── brands/link-marks/     # 8 (chrome, gmail, notion, slack, …)
    ├── brands/payment/        # 9 (visa, mastercard, amex, …)
    ├── brands/logos/          # 4 (google docs/sheets/slides, microsoft 365)
    ├── brands/plugins/        # 1 (salesforce)
    ├── brands/shop/           # 1
    ├── mascot/                # 7
    ├── showcase/              # 7
    ├── call/                  # 3
    ├── security/              # 1
    └── branding/              # 1
```

---

## Design tokens

### Color

**Brand** — the app's signature warm palette

| Token | Hex |
|-------|-----|
| `--color-brand-clay` | `#D97757` |
| `--color-brand-clay-dark` | `#BF360C` |
| `--color-brand-ember` | `#FFA359` |
| `--color-brand-amber` | `#D47628` |
| `--color-brand-ink` | `#141413` |
| `--color-brand-paper` | `#FAF9F5` |

**Accent** — 8 hue pairs (base + light)

| Hue | Base | Light |
|-----|------|-------|
| Blue | `#1A85D4` | `#69B1FF` |
| Violet | `#693ACF` | `#9D6AFB` |
| Teal | `#17A5AF` | `#64D1DB` |
| Green | `#199F43` | `#5ECC71` |
| Pink | `#D32A61` | `#FF678D` |
| Magenta | `#A631BE` | `#D568EA` |
| Red | `#D52C36` | `#FF6762` |
| Yellow | `#D5A910` | `#FFD452` |

**Neutral** — 12-step grayscale (`--color-neutral-0` → `--color-neutral-1000`)

**Semantic** — `success #199F43`, `warning #D5A910`, `error #D52C36`, `info #1A85D4`

### Typography

| Family | Role | File |
|--------|------|------|
| Anthropic Sans | UI / body | `fonts/anthropic_sans.ttf` |
| Anthropic Serif | editorial / headings | `fonts/anthropic_serif.ttf` |
| JetBrains Mono | code | `fonts/jetbrains_mono.ttf` |
| App Text | system fallback | `fonts/app_text.ttf` |

Scale: `12 / 14 / 16 / 18 / 20 / 24 / 30 / 36` px · weights `400 / 500 / 600 / 700`

### Spacing & shape

- Base unit **4px** — `4, 8, 12, 16, 24, 32, 48, 64`
- Radii — `4, 5, 6, 10, 16, 9999`
- Stroke — `1, 1.6, 2.5, 5`
- Icon sizes — `16, 20, 24, 32`

---

## Usage

```html
<link rel="stylesheet" href="tokens/tokens.css">
<link rel="stylesheet" href="styles/shapes.css">

<button style="
  background: var(--color-brand-clay);
  color: var(--color-neutral-0);
  border-radius: var(--radius-xl);
  padding: var(--space-3) var(--space-4);
  font-family: var(--font-sans);
  font-size: var(--text-base);
">Get started</button>
```

Icons ship in two forms:

- **Icon font** — `fonts/aibo-icons.ttf` (240 glyphs, Private Use Area U+E000–U+E0EF).
  Load it and use the class names from `fonts/aibo-icons.json`:

  The ready-made stylesheet is **`fonts/aibo-icons.css`** — it contains the
  `@font-face`, the `.ai` base class, size helpers (`.ai--sm/md/lg/xl`) and all
  240 glyph rules. Just link it:

  ```html
  <link rel="stylesheet" href="fonts/aibo-icons.css">
  <i class="ai ai-ui__edit" aria-hidden="true"></i>
  <i class="ai ai--lg ai-ui__code" aria-hidden="true"></i>
  ```

  (Or copy the `@font-face` + `.ai` rules and add your own
  `.ai-ui__edit::before { content:"\e0a1"; }` from `fonts/aibo-icons.json`.)

  ```html
  <i class="ai ai-ui__edit" aria-hidden="true"></i>
  ```

  The font is monochrome and inherits `color`, so it recolors automatically in light and dark themes.

- **SVG** — `icons/**/*.svg` for inline use or `<img src="icons/ui/edit.svg">`.
  Recolor by editing the `fill` attribute (all icons ship with the app's ink `#141413`).

The preview page (`index.html`) renders all 240 icons from the font.

---

## Components

`styles/components.css` ships ready-to-use, theme-aware component classes built
only on the tokens (so they follow `[data-theme="dark"]` automatically):

| Component | Classes |
|-----------|---------|
| Button | `.btn` + `.btn--primary` / `--secondary` / `--ghost` / `--danger`, sizes `.btn--sm` / `--lg` / `--icon` |
| Form field | `.field`, `.field__label`, `.field__hint`, `.field__error`, `.input`, `.select`, `.textarea` |
| Form validation | `.field--error` / `--success` / `--warning`, `.input--error` / `--success` / `--warning` (same for `.select--*`, `.textarea--*`), `.field__msg`, `.field__success`, `.field__warning`, `.field__required`, `.field__counter`, `.input-wrap` + `.input-wrap__icon` / `__suffix`, `.check--error`, `:disabled` / `:read-only` |
| Card | `.card`, `.card--hover`, `.card__title`, `.card__body`, `.card__footer` |
| Badge | `.badge` + `.badge--success` / `--warning` / `--error` / `--info` |
| Alert | `.alert` + `.alert--success` / `--warning` / `--error` / `--info`, `.alert__icon`, `.alert__title`, `.alert__text` |
| Tabs | `.tabs`, `.tab` (`aria-selected="true"`) |
| Avatar | `.avatar`, `.avatar--sm` / `--lg` / `--neutral` |
| Toggle | `.switch`, `.switch__track` |
| Checkbox / radio | `.check` |
| Tooltip | `.tooltip`, `.tooltip__bubble` |
| Progress | `.progress`, `.progress__bar` |
| Skeleton | `.skeleton` (respects `prefers-reduced-motion`) |
| List | `.list`, `.list__item` |
| Divider | `.divider` |

```html
<link rel="stylesheet" href="tokens/tokens.css">
<link rel="stylesheet" href="fonts/aibo-icons.css">
<link rel="stylesheet" href="styles/components.css">

<button class="btn btn--primary">Get started</button>
<div class="card"><h4 class="card__title">Title</h4><p class="card__body">Body</p></div>
```

Live examples of every component are in the **Components** section of
`index.html`, and on the dedicated `components.html` page (sidebar navigation,
one panel per component with its HTML snippet).

```html
<!-- or open components.html directly -->
```

`components.html` also includes a **Live validation demo** section: email,
password, username, note and terms fields validate on every keystroke
(border + message + icon + `aria-invalid`, `aria-live="polite"` messages).

The sidebar has a **search box** that filters sections and nav links as you
type (shows "No components match." when nothing hits), and every HTML snippet
has a **Copy** button (clipboard API with a `execCommand` fallback, "Copied!"
confirmation for 1.5s).

### Form validation states

```html
<div class="field field--error">
  <label class="field__label" for="email">Email <span class="field__required">*</span></label>
  <div class="input-wrap input-wrap--error">
    <i class="ai ai-ui__globe input-wrap__icon" aria-hidden="true"></i>
    <input class="input input--error" id="email" type="email" aria-invalid="true"
           aria-describedby="email-msg" required>
  </div>
  <span class="field__msg field__error" id="email-msg" role="alert">
    <i class="ai ai-notifications__block" aria-hidden="true"></i>Enter a valid email address.
  </span>
</div>
```

States: `--error` (red border + message), `--success` (green), `--warning` (amber),
plus native `:disabled` / `:read-only` and the `:user-invalid` / `:user-valid`
progressive-enhancement hooks. Message text uses the accessible
`--color-error-text` / `--color-success-text` / `--color-warning-text` tokens
(6.16:1, 6.31:1, 4.81:1 on paper; dark overrides 9.08:1, 11.72:1, 12.98:1).

---

## Removed items (13)

| Item | Reason |
|------|--------|
| `abc_vector_test` | test placeholder |
| `file_type_icon_claude_dark` | duplicate of `file_type_icon_claude` |
| `file_type_icon_cpp` | duplicate of `file_type_icon_c` |
| `file_type_icon_cpp_dark` | duplicate of `file_type_icon_c_dark` |
| `aibo_shortcut_agent` | adaptive-icon wrapper (not standalone art) |
| `aibo_shortcut_converse` | adaptive-icon wrapper |
| `aibo_shortcut_talk` | adaptive-icon wrapper |
| `aibo_shortcut_text` | adaptive-icon wrapper |
| `aibo_mascot_splash_icon` | inset wrapper (not standalone art) |
| `aibo_widget_preview_background` | adaptive-icon wrapper |
| `aibo_widget_talk_disc` | shape with unresolved theme color |
| `glance_button_ripple` | Android Glance widget plumbing |
| `glance_ripple` | Android Glance widget plumbing |

Full list with reasons: `manifest.json → removed`.

---

## Accessibility (WCAG AA contrast)

**Method** — WCAG 2.1: 4.5:1 for normal text, 3:1 for large text and non-text UI.

**Result** — 54 foreground/background pairs checked across the light and dark
themes; all pass.

**New tokens** (added to `tokens/tokens.css`, with dark overrides in
`index.html`):

| Token | Light | Dark |
|-------|-------|------|
| `--color-text-muted` | `#727278` | `#ADADB1` |
| `--color-text-subtle` | `#717177` | `#8A8A86` |
| `--color-border-strong` | `#9A8F7F` | `#696964` |
| `--color-border-on-fill` | `#918574` | `#84847E` |
| `--color-brand-clay-text` | `#C0502B` | `#FFA359` |

**Dark mode** — all text pairs pass. Border pairs were below 3:1 and were
raised: card border `#696964` (3.34:1 on ink, 3.03:1 on card), radius-box
border `#84847E` (3.03:1 on the neutral-200 fill).

**Files** — `tokens/contrast-report.json` (full per-pair data),
`work/contrast/check_contrast.py` (the audit script).

---

## Notes

- All SVGs use `viewBox` and are scalable; default size is 24×24 unless the
  source vector specified otherwise.
- `illustrations/` keeps light/dark pairs prefixed `light_` / `dark_`.
- `tokens/colors.json → extracted_frequency` lists every color found in the
  source drawables with its usage count, for reference.

---

## Performance / loading notes (v10)

The preview pages no longer inline their assets. Earlier versions embedded a
~450 KB base64 icon font and 17 base64 illustrations inside `preview.html`,
which made the file ~2 MB and caused the page to paint progressively (a
washed-out / faded look on mobile).

Now:

- `preview.html` and `components.html` are ~105 KB / ~74 KB and load
  `design-system/fonts/*.ttf` and `design-system/illustrations/*.webp` as
  normal external files.
- `design-system/index.html` and `design-system/components.html` reference
  `fonts/` and `illustrations/` relatively (they live inside the folder).
- Icon-grid labels use `--color-neutral-700` at 11px (was 10px muted) so they
  stay crisp on small screens.
- Wide tables are wrapped in `.table-wrap` (`overflow-x:auto`) so the page
  never scrolls horizontally on a phone.
