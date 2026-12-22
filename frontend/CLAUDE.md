# Frontend

React 19, TypeScript, Vite, TanStack Query, React Router, React Hook Form + Zod, Tailwind CSS 4.
This file adds to the root `CLAUDE.md`.

## Layout

| Path | What |
|------|------|
| `src/app/` | Router, providers, page layout |
| `src/pages/` | One component per route. Combines features |
| `src/features/<domain>/` | API calls, types, validation and components of one domain |
| `src/components/`, `src/lib/` | Shared UI and helpers that know no domain |
| `src/mocks/` | In-memory API (MSW), used by tests and `dev:mock` |
| `src/index.css` | Design tokens |

## Commands

Run in `frontend/`. `make` targets are in the root `CLAUDE.md`.

| Command | What |
|---------|------|
| `npm run dev` | Dev server on http://localhost:3000. Sends `/api` to the backend on 8081 |
| `npm run dev:mock` | Dev server without a backend |
| `npx vitest run <file>` | One test file |
| `npm run build` | Type check and production build |

## Rules

- API contracts come from `specs/`. When one changes, update `types.ts` and `src/mocks/handlers.ts` together.
- Several libraries here are new major versions. Check the docs before relying on memory.

| When | Skill |
|------|-------|
| Writing production code | `.claude/skills/feature-architecture` |
| Writing JSX or styles | `.claude/skills/ui-style` |
| Writing or editing tests | `.claude/skills/component-testing` |

## Workflow

1. Follow the checklist in `feature-architecture`, and add tests in the same change.
2. While working, run the affected test file. Before finishing, run `make test-frontend` and `npm run build`.
3. Check the changed screen in a browser with `npm run dev:mock`: the changed flow, its error or empty state,
   and a narrow window. Consultations 1 to 45 exist and a reload resets the data. No browser tool → tell the user it wasn't checked.
