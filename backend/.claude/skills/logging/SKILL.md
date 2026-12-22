---
name: logging
description: Logging rules for the Consult-History backend — when to log at all, which level (ERROR/WARN/INFO/DEBUG), what must never be logged (customer data, secrets), and message format. Use whenever adding or changing a log call (`@Slf4j`, `log.*`) under backend/src/main, or when writing a catch block.
---

# Logging Rules (Consult-History)

The console pattern is in `application.properties`. This skill covers only what to write in code.

## Log only where an exception stops

Most code logs nothing. `common/logging` and the exception handler already cover every `/api/` request:

| What | Who logs it |
|------|-------------|
| Request start, end, status, latency | `RequestLoggingFilter` |
| Service call result: ok or rejected (`BusinessException`) | `ServiceLoggingAspect` |
| SQL | `P6SpySqlFormatter` (`?` placeholders only) |
| Unhandled failure, with stack trace | `GlobalExceptionHandler` |

So:

- **Don't** log and rethrow. `ServiceLoggingAspect` is the only exception.
- **Don't** log a `BusinessException` itself. The aspect already records it.
- **Don't** log in `domain/`.
- **Do** log where you catch and *swallow*, or turn an exception into a `BusinessException`.
  It carries no cause, so nothing above you will see the original.

## Levels

| Level | Meaning |
|-------|---------|
| ERROR | A person must look. Unhandled failure, no automatic recovery |
| WARN | Something went wrong but was handled: recovered, will retry, or turned into a `BusinessException` |
| INFO | The per-request lines of `common/logging`, and rare state changes. Nothing else per request |
| DEBUG | Any other per-request detail |

## Never log

- **Customer data**: name, phone, consultation content, AI summary, query strings (search by name).
  Log the id (`consultationId`) instead.
- **Secrets**: API keys, passwords, auth headers.
- **Raw user input**: a line break in it can forge a log line.
- **Request/response bodies**, including LLM prompts and answers. They carry the above.
- **Exceptions that quote the data**, such as JSON parsing errors. Log `e.getClass().getSimpleName()` instead of `e`.

`requestId` is added to every line on the request thread (MDC via `RequestLoggingFilter`). Don't put it in the message.
MDC doesn't follow work to another thread; pass it on when you start one.

## Format

```java
log.warn("Summary request timed out for consultationId={}", consultationId, e);
```

- English, one sentence, no trailing period.
- Context as `{}` placeholders, never string concatenation. Write `key={}` when the sentence alone doesn't say what the value is.
- The exception goes **last, as its own argument** (not `e.getMessage()`), so the stack trace is kept.
  Only exceptions that quote the data are different (see above).
- `@Slf4j` (Lombok) on the class; no hand-written `LoggerFactory`.
- No `[Tag]` prefixes outside `common/logging`. The logger name already says where the line came from.
