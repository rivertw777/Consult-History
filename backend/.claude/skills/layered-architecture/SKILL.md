---
name: layered-architecture
description: Layer rules, naming, and dependency direction for Consult-History's controller / service / mapper backend. Use when creating or modifying production code under backend/src/main.
---

# Layered Architecture Conventions (Consult-History)

Rules only; implementation details belong in code and tests.
Schema source of truth: `docker/postgres/init.sql` (explained in `docs/001-data-model.md`).

## Hard rules

Breaking any of these is a bug, not a style issue.

1. `controller` → `service` → `mapper` / `client`; never upward. Between domains,
   `summary` → `consultation` only, through its **service** (never its mapper).
   Enforced by `LayeredArchitectureTest`.
2. Business decisions live only in the service. Controllers bind and delegate;
   mappers execute SQL.
3. Never call an external API inside a transaction.
4. SQL only in mapper XML. `#{}` only — `${}` is forbidden. No `SELECT *`.
5. Failures throw `BusinessException(<Domain>ExceptionCase.X)`. Never return `null` or
   `Optional` to the controller, never build an error response by hand.
6. API keys come from environment variables, never from source.
7. Schema change → `init.sql` + `docs/001-data-model.md` first.
8. Run as few queries as possible: no query inside a loop, no query for data another query
   can already return. Don't merge queries when that makes the result wrong or reads more rows.

## Layer map

```
<domain>/                                 consultation, summary
  domain/<Entity>.java                     public  — domain model + code enums
  dto/<Entity><Purpose>Request|Response    public  — records
  service/<Entity>Service.java             public  — one per entity
  service/<Entity>Worker.java              package-private — scheduled entry point, delegates to its service
  controller/<Entity>Controller.java       package-private
  mapper/<Entity>Mapper.java               public  — @Mapper interface
  client/<Capability>Client.java           public  — interface (external systems only)
  client/<Impl><Capability>Client.java     package-private implementation
  exception/<Domain>ExceptionCase.java     public  — enum implements ExceptionCase
common/                                   cross-domain only; no controller/service/mapper
  config/<Concern>Config.java              package-private @Configuration
  exception/ExceptionCase, BusinessException, GlobalExceptionHandler (package-private)
  dto/PageResponse.java
  logging/                                 request / service / SQL logs
resources/mapper/<domain>/<Entity>Mapper.xml
```

`public` only for what another package must call.

## Domain

- Private no-args constructor, getters only, no setters (Lombok).
- New instances via static `create(...)`; state changes via intention-revealing
  methods (`changeStatus(...)`).
- No Spring / MyBatis / Jackson / validation annotations.
- Enum constant names equal DB values. Time is `OffsetDateTime`.

## DTO

- Request validation mirrors the DB `CHECK` constraints (both on purpose).
- Domain → response via static `from(...)` on the response record.
- Query-string input binds into one record via `@Valid @ModelAttribute`.
- Paging is keyset: `cursor` in, `nextCursor` out, `size` capped by `@Max`; return
  `PageResponse<T>`. Never `OFFSET`, a total count or Spring's `Page`.

## Service

- `@Service`, one per entity, no interface + `Impl`.
- Writes `@Transactional`, reads `@Transactional(readOnly = true)`.
- An orchestrating method that calls an external API has no `@Transactional`;
  wrap only the write in `TransactionTemplate` (a `@Transactional` helper on the
  same class is bypassed by self-invocation).
- After a write, build the response from the row the write returns (`RETURNING`),
  never from a second `SELECT`.
- Methods for other domains return the domain model; callers only read it.
- No web types (`HttpServletRequest`, `ResponseEntity`).

## Controller

- `@RestController`, one per entity, injects only its own service.
- `@Valid` input, one service call, returns the DTO. No response wrapper;
  `ResponseEntity` only when a header is needed.
- Paths `/api/<plural-resource>`, sub-resources nest. Create 201, read/update 200,
  work that finishes later 202.

## Mapper

- Hand-written native PostgreSQL.
- `INSERT`/`UPDATE ... RETURNING` is mapped as `<select affectData="true" flushCache="true">`.
- `@Param` when a method has more than one parameter; single-row lookups return `Optional<T>`.
- Dynamic filters use `<where>` + `<if>`; queries that share a condition
  use `<sql id>` + `<include>`.
- List ordering has a unique tie-breaker (`id`) so pages stay stable.

## Client

- The only place for interface + swappable implementations (real / mock),
  selected by property via `@ConditionalOnProperty`.
- A failed call or malformed response becomes `SummaryFailedException` with a reason, never a half-filled object.

## Error handling

- `GlobalExceptionHandler` returns `ProblemDetail` (RFC 9457, `application/problem+json`)
  for every error; validation failures add an `errors` list of `field` + `message`.
- 500 never exposes internal details (logs only).
- User-facing messages Korean; code, logs, identifiers English.

## Checklist

1. domain → exception case → dto → mapper + XML → client → service → controller.
2. Tests per `test-writing` skill (includes running them).
