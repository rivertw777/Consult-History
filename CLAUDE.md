# CLAUDE.md

Mini consultation-history system with AI summaries. Area-specific rules live in each area's
`CLAUDE.md` and `.claude/skills/` (e.g. `backend/CLAUDE.md`).

## Layout

- `backend/` — Spring Boot API (see `backend/CLAUDE.md`)
- `frontend/` — not started yet
- `docker/` — `compose.yaml`, backend `Dockerfile`, `postgres/init.sql` (schema source of truth)
- `docs/` — design docs (`001-data-model.md`)

## Commands

Run from the repo root; Docker must be running.

```bash
make start          # backend tests, then build + run db and backend via docker compose
make stop
make test-backend   # all backend tests (Testcontainers)
make build-backend  # backend tests, then rebuild/restart backend only
make reset-db       # drop DB volume and start again (re-runs init.sql)
```

## Git

- Conventions: `.github/CONTRIBUTING.md`. CI runs `make test-backend` on every PR.
- Starting a task: create its issue first (title `[<type>] <설명>`, label `<type>`, body from its template),
  then branch off `main` as `<type>/<issue-number>-<slug>`.
- Finished work goes in through `/merge` (review → PR → CI → squash merge).
- Never commit or push to `main` directly.
