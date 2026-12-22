# Consult-History

Mini consultation-history system with AI summaries.
This file covers the whole repo; each area adds its own `CLAUDE.md` with the same sections.

## Layout

| Path | What |
|------|------|
| `backend/` | Spring Boot API. Read `backend/CLAUDE.md` before working there |
| `frontend/` | React app. Read `frontend/CLAUDE.md` before working there |
| `docker/` | `compose.yaml`, `.env.example` (ports, DB credentials; `make start` copies it to `.env` if missing), `backend/` (`Dockerfile`), `frontend/` (`Dockerfile`, `nginx.conf`), `postgres/` (DB `Dockerfile` with `pg_bigm`, `init.sql`, `seed.sql` with 300 local sample rows) |
| `specs/<nnn>-<feature>/spec.md` | Feature specs. Source of truth for behavior |
| `specs/<nnn>-<feature>/perf-test/` | Performance results behind the spec. `scripts/run.sh` without arguments prints usage. Uses its own DB |
| `docs/` | Design docs. `001-data-model.md` explains the schema |

## Commands

Run from the repo root.

| Command | What | Needs |
|---------|------|-------|
| `make start` | Build and run db + backend + frontend from the current source. Run it again after a change. No tests | Docker |
| `make stop` | Stop everything, keep the data | Docker |
| `make test-backend` | All backend tests | Docker, JDK 25 |
| `make test-frontend` | Frontend install, lint, type check and tests | Node 24 |
| `make reset-db` | **Deletes all local data**, then runs `make start` with a fresh `init.sql` and `seed.sql`. Ask the user first | Docker |

## Rules

- Read the feature's spec before coding. To change behavior, change the spec first.
- Never commit secrets. `docker/.env` is ignored; a new variable also goes in `docker/.env.example`, without its secret value.

| When | Skill |
|------|-------|
| Writing or editing a comment in any file | `.claude/skills/comments` |

## Workflow

1. Create an issue: title `[<type>] <설명>`, label `<type>`, body from its template.
2. Branch off `main` as `<type>/<issue-number>-<slug>`. Never commit or push to `main`.
3. Implement with tests and run them. Report failures as they are.
4. The user types `/land` for review → PR → CI → squash merge.

Types, commit and PR format: `.github/CONTRIBUTING.md`.
