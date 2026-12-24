---
name: "Zest"
description: "Bold and playful light-mode design system with chunky display type, pill buttons, big soft corners, and vivid electric violet, amber, and cyan accents."
---

## Overview

Zest is a bold, playful, and approachable design system crafted for **DevPortfolio** — a developer and AI engineer portfolio showcasing full-stack web apps, side projects, and intelligent LLM systems. It pairs chunky, expressive display typography (**Bricolage Grotesque**) with crisp, highly legible geometric sans-serif body copy (**Plus Jakarta Sans**), pill-shaped interactive actions, generous soft corners, and vivid colour accents on a clean, airy lavender-tinted light canvas.

## Colors

The palette anchors on a vivid electric violet primary (`#853EFE`) against an airy lavender-white background (`#F6F5FF`) and crisp white card surfaces (`#FEFEFF`). Warm amber (`#F49900`) and bright cyan (`#00A3DD`) provide playful secondary and tertiary accents for tags, charts, and category highlights, while deep plum-ink (`#221D35`) keeps typography sharp and readable.

```yaml
colors:
  primary: "#853EFE"
  on-primary: "#FFFFFF"
  primary-soft: "#E9E4FF"
  on-primary-soft: "#221D35"
  secondary: "#F49900"
  on-secondary: "#221D35"
  tertiary: "#00A3DD"
  on-tertiary: "#313131"
  background: "#F6F5FF"
  on-background: "#221D35"
  surface: "#FEFEFF"
  on-surface: "#221D35"
  surface-2: "#EEEBFF"
  on-surface-2: "#221D35"
  ink: "#221D35"
  ink-2: "#5F5B6E"
  line: "#DDDAEB"
  inverse: "#2F2054"
  on-inverse: "#FFFFFF"
  success: "#217B44"
  on-success: "#FFFFFF"
  warning: "#AB6C00"
  on-warning: "#0D0D0D"
  danger: "#BE423F"
  on-danger: "#FFFFFF"
```

## Typography

**Bricolage Grotesque** drives all display, headline, and title levels with chunky, expressive character and tight tracking. **Plus Jakarta Sans** handles body copy, UI labels, metadata, and form inputs with open counters and clean legibility across desktop and mobile viewports.

```yaml
typography:
  display-lg:
    fontFamily: "Bricolage Grotesque"
    fontSize: 56px
    fontWeight: 800
    lineHeight: 62px
    letterSpacing: -1.2px
  display-lg-mobile:
    fontFamily: "Bricolage Grotesque"
    fontSize: 32px
    fontWeight: 800
    lineHeight: 38px
    letterSpacing: -0.6px
  display-md:
    fontFamily: "Bricolage Grotesque"
    fontSize: 44px
    fontWeight: 700
    lineHeight: 50px
    letterSpacing: -0.8px
  display-md-mobile:
    fontFamily: "Bricolage Grotesque"
    fontSize: 30px
    fontWeight: 700
    lineHeight: 36px
    letterSpacing: -0.5px
  headline-lg:
    fontFamily: "Bricolage Grotesque"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 42px
    letterSpacing: -0.6px
  headline-lg-mobile:
    fontFamily: "Bricolage Grotesque"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.4px
  headline-md:
    fontFamily: "Bricolage Grotesque"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.4px
  headline-sm:
    fontFamily: "Bricolage Grotesque"
    fontSize: 22px
    fontWeight: 700
    lineHeight: 28px
    letterSpacing: -0.2px
  title-lg:
    fontFamily: "Bricolage Grotesque"
    fontSize: 20px
    fontWeight: 700
    lineHeight: 26px
    letterSpacing: -0.2px
  title-md:
    fontFamily: "Bricolage Grotesque"
    fontSize: 18px
    fontWeight: 700
    lineHeight: 24px
    letterSpacing: -0.1px
  body-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 18px
    fontWeight: 400
    lineHeight: 28px
    letterSpacing: 0px
  body-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-sm:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 15px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0px
  label-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 13px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.2px
```

## Layout & Spacing

DevPortfolio uses a **12-column responsive grid** capped at `1200px` (`max-w-[1200px]`) on desktop viewports with `32px` horizontal page padding, collapsing cleanly to a single-column stack with `16px`–`24px` padding on mobile. Spacing follows a strict `4px`/`8px` rhythm so cards, sections, and form controls align predictably.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 16px
  gutter-lg: 24px
  gutter-xl: 32px
  section: 64px
  page-margin: 32px
```

## Elevation & Depth

Hierarchy is established primarily through **tonal surface contrast** (`background: #F6F5FF` → `surface: #FEFEFF` → `surface-2: #EEEBFF`) and crisp `1px` hairlines (`line: #DDDAEB`). Interactive cards use subtle tinted elevation on hover (`0 12px 28px -8px rgba(47, 32, 84, 0.10)`) without heavy drop shadows or glassmorphism blurs. Dark feature callouts use the deep `inverse` (`#2F2054`) surface for high-contrast focal moments.

## Shapes

Zest is defined by **big soft corners** and **pill-shaped interactive controls**. All buttons, filter chips, and status badges use full pill radii (`9999px`), while cards and containers use generous `24px` (`xl`) or `16px` (`lg`) radii.

```yaml
rounded:
  sm: 8px
  DEFAULT: 12px
  md: 16px
  lg: 20px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Motion feels snappy, bouncy, and responsive without being distracting. Interactive hover/press states settle in `150ms`, while card and panel transitions ease smoothly in `240ms`. Only `transform`, `opacity`, and color properties animate, respecting `prefers-reduced-motion`.

```yaml
motion:
  state-change:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0.8, 0.2, 1)
  surface-enter:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

- **Tone of voice:** Confident, approachable, and technically sharp — clear engineering facts paired with friendly, human phrasing.
- **Capitalisation:** Title Case for navigation, project titles, and button labels; sentence case for descriptions, form helpers, and prose.
- **Action labels:** Direct verb phrases (`View Projects`, `Get in Touch`, `Launch Live Demo`, `Transmit Message`).
- **Numbers:** Tabular numerals (`tabular-nums`) for ratings, metrics, latency, and counts.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
