---
name: comments
description: Comment rules for Consult-History. Use whenever adding, changing or reviewing a comment in any file of the repo (Java, SQL, XML, Gradle, properties, YAML, React).
---

# Comment Rules (Consult-History)

The default is no comment. Write one only when a reader who knows the stack would
otherwise break something or undo a design decision.

## Write only

- **A design decision the code can't show**: why this way, when the obvious way is wrong.
- **A constraint from outside the code**: PostgreSQL, Spring, a library, another file that must change together.
- **A contract the signature can't show**: what an empty result means.

Before writing, try a better name or a test. If deleting the comment loses nothing, delete it.

## Never

- What the code does, or a name in other words.
- Section labels and banners (`// 검증`, `// ===== 조회 =====`). `// given` / `// when` / `// then` in tests are the exception.
- Change history, spec or issue numbers, commented-out code.
- Tool or agent markers (`ponytail:`, `AI:`).
- Javadoc on every class or method, `@param` / `@return` that repeat the signature.

## Style

- Korean. Identifiers and technical terms stay as they are (`UNIQUE`, `MDC`).
- One line, two at most. Longer reasoning belongs in `specs/` or `docs/`.
- Plain statement ending in `~한다` / `~이다`, no period on a single sentence.
- State the reason directly. No `주의:` / `참고:` labels, em dashes, arrows, emoji, or emphasis words (`반드시`, `매우`).

## Example

```java
// Bad: 코드를 그대로 읽는다
// 고객명의 앞뒤 공백을 제거한다
customerName = customerName.strip();

// Good: 코드에 없는 이유를 말한다
// 검색 조건에 고객명이 들어 있어 쿼리 문자열은 남기지 않는다
String target = request.getMethod() + " " + request.getRequestURI();
```
