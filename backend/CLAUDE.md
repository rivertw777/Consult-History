# Backend

Java 25, Spring Boot 4, MyBatis, PostgreSQL 18. Package root: `com.consulthistory`.
This file adds to the root `CLAUDE.md`.

## Layout

| Path | What |
|------|------|
| `src/main/java/.../<domain>/` | One package per domain, layers inside |
| `src/main/java/.../common/` | Cross-domain code: exception handling, logging |
| `src/main/resources/mapper/<domain>/*.xml` | SQL |
| `src/main/resources/application.properties` | Settings. The DB connection is set in `docker/compose.yaml` |
| `../docker/postgres/init.sql` | Schema source of truth, also used by the tests |

## Commands

Run from the repo root with Docker running. `make` targets are in the root `CLAUDE.md`.

| Command | What |
|---------|------|
| `backend/gradlew -p backend test --tests '*ConsultationServiceTest'` | One test class |

- Run tests only through Gradle. It sets the `test` profile, the time zone and the `init.sql` path.
- With the backend running, the API docs are at http://localhost:8081/swagger-ui/index.html.

## Rules

- Schema change: edit `init.sql` and `docs/001-data-model.md` together. There is no migration tool,
  so an existing DB needs `make reset-db`.
- Time is `timestamptz` in the DB and `OffsetDateTime` in Java. Containers and tests run in `Asia/Seoul`.
- Spring Boot 4 and Spring 7 differ from older versions. Check the docs before relying on memory.

| When | Skill |
|------|-------|
| Writing production code | `.claude/skills/layered-architecture` |
| Writing or editing tests | `.claude/skills/test-writing` |
| Adding a log call or a catch block | `.claude/skills/logging` |

## Workflow

1. Follow the checklist in `layered-architecture`, and add tests in the same change.
2. While working, run the affected test class. Before finishing, run `make test-backend`.
3. When an endpoint changes, run `make build-backend` and call it once for real.
   Delete the rows you created.
