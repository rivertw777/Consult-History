---
name: test-writing
description: Testing conventions for the Consult-History backend. Use when writing or modifying tests under backend/src/test, or after changing production code that needs tests.
---

# Test Writing Conventions (Consult-History)

Every domain/service/controller/mapper/client change ships with its test in the
same change. Tests live in the same package as the class under test, so
package-private classes are reachable without widening access.

## Test type per layer

| Layer | Test type | Collaborators |
|---|---|---|
| `<domain>/domain/*` | Plain JUnit | None — call factories / behavior directly |
| `<domain>/service/*Service` | Mockito unit test (no Spring) | Mock every mapper, client, other-domain service |
| `<domain>/controller/*Controller` | `@WebMvcTest` | Service as `@MockitoBean` |
| `<domain>/mapper/*Mapper` (+ XML) | `@MybatisTest` on real Postgres | None |
| `<domain>/client/*Client` | Plain JUnit / Mockito | Canned provider responses; never the real API |
| `<domain>/dto/*`, `common/config/*` | none | — |

Service tests carry the business rules — write them first. Mapper tests exist
because SQL behavior runs inside PostgreSQL; mocking the mapper in a service test
cannot verify it.

## Given-When-Then structure

- Body split by `// given`, `// when`, `// then` comments.
- Mocks via **BDDMockito**: `given(...).willReturn(...)` and `then(mock).should()...`,
  not `Mockito.when` / `verify`.
- Assertions via **AssertJ** `assertThat`, not JUnit `assertEquals`. Exceptions via
  `catchThrowable(() -> ...)` in the When block.
- Grouping: `@Nested` per **method under test** (`ChangeStatus`, `Create`, `Search`),
  then `@Nested` per **Given** (`WhenConsultationIsMissing`). Test methods are
  `<expectedResult>()` in English. `@DisplayName` is Korean, in business terms.

```java
@Nested
@DisplayName("상담이 존재하지 않을 때")
class WhenConsultationIsMissing {

    @Test
    void throwsBusinessException() {
        // given
        given(consultationMapper.findById(1L)).willReturn(Optional.empty());

        // when
        Throwable thrown = catchThrowable(
                () -> consultationService.changeStatus(1L, ConsultationStatus.COMPLETED));

        // then
        assertThat(thrown).isInstanceOf(BusinessException.class);
        then(consultationMapper).should(never()).update(any());
    }
}
```

Controller tests use the same nesting; the request body is a JSON text block (the
test shows the exact API contract), and the Then block asserts status and body,
including the `ProblemDetail` for 400/404.

## Mapper tests: real Postgres via Testcontainers

`PostgresTestConfig` builds `docker/postgres/Dockerfile` (Postgres 18 + `pg_bigm`) and runs
`init.sql` in it. Add `@Import(PostgresTestConfig.class)` to every test class that needs the DB;
`@Nested` classes inherit it. The `test` profile is set by `build.gradle`, so run tests through
Gradle. Each `@MybatisTest` test rolls back.

No H2 — it cannot run `init.sql`.

## Gotchas

- **Spring Boot 4 slice packages moved.** `@WebMvcTest` is
  `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest`;
  `@MockitoBean` is `org.springframework.test.context.bean.override.mockito.MockitoBean`
  (`@MockBean` is deprecated).
- **`@MybatisTest` is not inherited by `@Nested` classes** — without it a nested class
  fails with `NullPointerException at MybatisTypeExcludeFilter`. Repeat `@MybatisTest`
  on every `@Nested` class (context is cached, no extra container).
- **Mocked `TransactionTemplate` never runs the callback**, so the write silently
  vanishes from the test. Build the service by hand with
  `new TransactionTemplate(mock(PlatformTransactionManager.class))`.

## Architecture test

A new domain package adds its line to `mappersAreUsedOnlyWithinTheirDomain` in
`architecture/LayeredArchitectureTest.java`.

## Before committing

Run `make test-backend` (Docker running).
