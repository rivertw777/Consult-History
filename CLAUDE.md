# Consult-History

Mini consultation-history system with AI summaries.
This file covers the whole repo; each area adds its own `CLAUDE.md` with the same sections.

## Layout

| Path | What |
|------|------|
| `backend/` | Spring Boot API. Read `backend/CLAUDE.md` before working there |
| `frontend/` | React app, not started yet |
| `docker/` | `compose.yaml`, backend `Dockerfile`, `.env` (ports, DB credentials), `postgres/` (DB `Dockerfile` with `pg_bigm`, `init.sql`) |
| `specs/<nnn>-<feature>/spec.md` | Feature specs. Source of truth for behavior |
| `specs/<nnn>-<feature>/perf-test/` | Performance results behind the spec. `scripts/run.sh` without arguments prints usage. Uses its own DB |
| `docs/` | Design docs. `001-data-model.md` explains the schema |

## Commands

Run from the repo root with Docker running.

| Command | What |
|---------|------|
| `make start` | Backend tests, then build and run db + backend |
| `make stop` | Stop everything, keep the data |
| `make test-backend` | All backend tests |
| `make build-backend` | Backend tests, then rebuild and restart the backend |
| `make reset-db` | **Deletes all local data**, then re-runs `init.sql`. Ask the user first |

## Rules

- Read the feature's spec before coding. To change behavior, change the spec first.
- Never put customer name, phone or consultation content in logs.
- Never commit secrets. `docker/.env` is committed.

| When | Skill |
|------|-------|
| Writing or editing a comment in any file | `.claude/skills/comments` |

## Workflow

1. Create an issue: title `[<type>] <설명>`, label `<type>`, body from its template.
2. Branch off `main` as `<type>/<issue-number>-<slug>`. Never commit or push to `main`.
3. Implement with tests and run them. Report failures as they are.
4. The user types `/land` for review → PR → CI → squash merge.

Types, commit and PR format: `.github/CONTRIBUTING.md`.
