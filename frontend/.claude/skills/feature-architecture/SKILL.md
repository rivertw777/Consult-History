---
name: feature-architecture
description: Folder structure, dependency direction, and state rules for Consult-History's React app. Use when creating or modifying production code under frontend/src.
---

# Feature Architecture Conventions (Consult-History)

Rules only; implementation details belong in code and tests.
Behavior and API contract source of truth: `specs/`.

## Hard rules

Breaking any of these is a bug, not a style issue.

1. `app` → `pages` → `features` → `components` / `lib`; never upward. A feature never
   imports another feature; a page combines them. Enforced by `.oxlintrc.json`.
2. Server data lives only in TanStack Query. Never copy it into `useState` or a global store.
3. List conditions (filter, search, cursor) live only in the URL.
4. All HTTP goes through `lib/apiClient.ts`. No `fetch` anywhere else (lint).
5. Filtering and paging happen in the API, never on a fetched list.
6. Never render server text as HTML (lint).

## Layer map

```
app/                                      router, providers, layout
pages/<Name>Page.tsx                      one per route
features/<domain>/                        consultations, summary
  types.ts                                API types + code labels
  <entity>Schema.ts                       Zod form schema
  api/<entity>Api.ts                      query options + mutation hooks
  components/<Name>.tsx
components/                               shared UI, no domain words
lib/                                      apiClient, queryClient, formatting
mocks/                                    MSW handlers for tests and dev:mock
```

Components are `PascalCase.tsx`, everything else `camelCase.ts`. Import across folders with `@/`.

## Server state

- Reads are `queryOptions` factories, writes are `use<Verb><Entity>` hooks. Query keys exist only there.
- After a write, put the response in the cache with `setQueryData`; don't refetch it.
- `useEffect` never fetches data or syncs state.

## Forms

- React Hook Form + Zod. The schema mirrors the backend rules and messages (both on purpose).
- Create and edit share one form component.
- A failed save keeps the input. `errors` go under their fields, anything else above the buttons.

## Error handling

- Every failure is an `ApiError`; show its `message` as is.
- Each area that loads data shows its own loading, error with retry, and empty state.
  A failed refetch keeps the data already on screen.

## Time

- Shown and entered in Korean time through `lib/dateTime.ts`, never in the browser's time zone.

## Checklist

1. types → schema → api → mocks → components → page → route.
2. Tests per `component-testing` skill (includes running them).
