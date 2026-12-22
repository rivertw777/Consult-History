---
name: ui-style
description: Visual and accessibility rules for Consult-History's React app. Use when writing or changing JSX, Tailwind classes or design tokens under frontend/src.
---

# UI Style Conventions (Consult-History)

An internal tool that people use all day: dense, quiet, readable.
Token source of truth: `@theme` in `src/index.css`.

## Hard rules

1. Colors come from the tokens (`text-ink-muted`, `border-line`). No hex values or Tailwind palette colors in JSX.
2. Reuse `components/` (`Button`, `Field`, `ErrorMessage`, `Loading`) before adding a new one.
3. Every input has a visible label or an `aria-label`, and everything works with the keyboard.
4. Color never carries meaning alone; put text next to it.

## Look

- White sections with a 1px border on a gray page. No shadows, gradients, or emoji.
- One primary button per screen, everything else secondary.
- `accent` is for links, primary buttons and the in-progress status. `danger` is for errors.
- Radius `rounded`. Body text 14px, page title `text-xl`, section title `text-base`.
- Dates, phone numbers and counts use `tabular-nums`.

## Markup

- Native elements first (`<select>`, `<dl>`, `<table>`, `<search>`), ARIA only where they fall short.
- Links navigate, buttons act.
- Wide tables scroll inside their own box; the page never scrolls sideways.

## Wording

- User-facing text is Korean. Codes are shown by their label maps, never raw.
- Buttons say the action (`저장`, `다시 시도`). Errors say what happened and what to do.
