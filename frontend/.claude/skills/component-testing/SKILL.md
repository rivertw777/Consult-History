---
name: component-testing
description: Testing conventions for the Consult-History React app. Use when writing or modifying tests under frontend/src, or after changing production code that needs tests.
---

# Component Testing Conventions (Consult-History)

Every behavior change ships with its test in the same change. Tests live next to the
file under test.

## Test type per layer

| Layer | Test type | Collaborators |
|---|---|---|
| `pages/*` | `renderApp(path)` with the real router | API mocked by MSW |
| `features/*/components/*` | none; covered by the page | — |
| `features/*/<entity>Schema.ts`, `lib/*` | Plain Vitest | None |

Page tests carry the acceptance criteria and screen edge cases of the spec.

## Rules

- Mock only the network. Never mock a hook, a component or the router.
- `src/mocks/handlers.ts` holds the normal behavior; a test overrides one case with `server.use(...)`.
- Find elements by role or label, not by class or test id.
- Use `userEvent`, not `fireEvent`.
- Assert what the user sees, the URL, or the stored data. Never query keys or component state.
- Test names are Korean, in business terms.

## Before committing

Run `make test-frontend`.
