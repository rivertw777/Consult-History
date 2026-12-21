# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Spring Boot 4 + MyBatis + PostgreSQL 18 backend (Java 25) for a mini consultation-history system
with AI summaries. Package root: `com.consulthistory`.

## Commands

Run from the repo root (Docker must be running — tests use Testcontainers):

```bash
make test-backend        # all backend tests (backend/gradlew -p backend test)
make start               # tests, then build + run db and backend via docker compose
make build-backend       # tests, then rebuild/restart backend only
make reset-db            # drop DB volume and start again (re-runs init.sql)

backend/gradlew -p backend test --tests 'com.consulthistory.architecture.LayeredArchitectureTest'
```

Always run tests through Gradle: `build.gradle` sets the `test` profile and `user.timezone=Asia/Seoul`,
and the Testcontainers init script path (`../docker/postgres/init.sql`) is relative to `backend/`.

Ports and DB credentials live in `docker/.env`; `application.properties` reads them as
`POSTGRES_*` environment variables.

## Where things are defined

- Schema: `docker/postgres/init.sql` is the source of truth (also mounted into the compose DB
  and the test container); `docs/001-data-model.md` explains it. No migrations tool —
  a schema change on an existing DB needs `make reset-db`.
- SQL: `src/main/resources/mapper/<domain>/*.xml` (`mybatis.mapper-locations`); snake_case
  columns map to camelCase automatically.
- Timezone: containers and tests run in `Asia/Seoul`; timestamps are `timestamptz` / `OffsetDateTime`.

## Conventions

Project rules are in skills — follow them:

- `.claude/skills/layered-architecture` — layers, naming, dependency direction (production code)
- `.claude/skills/test-writing` — test type per layer, Given-When-Then style, gotchas

Dependency rules are enforced by `src/test/java/com/consulthistory/architecture/LayeredArchitectureTest.java`.
