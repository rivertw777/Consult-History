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

- Sidebar on `canvas`, content on `surface`. Lists sit directly on the page; detail and form sections get a 1px border.
- The `bg-brand` gradient is only for primary buttons, the logo and the current page number; only primary buttons get a shadow. No emoji. Icons come from `lucide-react`, next to text.
- One primary button per screen, everything else secondary, or `soft` for search and AI summary.
- `accent` is the one brand color: logo, active menu, links and primary buttons. `info` and `warning` are for labels, `danger` for errors and the complaint label.
- Status labels are pills with a dot; type labels are `rounded-md` without one.
- Radius: `rounded-full` for buttons, filters, menu and status; `rounded-lg` for form inputs; `rounded-2xl` for sections.
- `font-brand` is only for the app name. Body text 14px, page title `text-2xl` in a 40px high row so it doesn't move between pages, section title `text-base`.
- Dates, phone numbers and counts use `tabular-nums`.

## Markup

- Native elements first (`<select>`, `<dl>`, `<table>`, `<search>`), ARIA only where they fall short.
- Links navigate, buttons act.
- Wide tables scroll inside their own box; the page never scrolls sideways.

## Wording

- User-facing text is Korean. Codes are shown by their label maps, never raw.
- Buttons say the action (`저장`, `다시 시도`). Errors say what happened and what to do.
