---
name: java-standards
description: Java coding standards, conventions and defaults for the target application.
applyTo: ["**/*.java", "**/pom.xml"]
---

# Java standards

The Java version, framework and build tool come from `config.json` (`target.*`). Defaults below assume Spring Boot on Maven.

## Language
- Use the configured Java version's features where they simplify code: records, sealed types, `switch` expressions, pattern matching, text blocks, `var` for obvious local types.
- Immutability by default: `final` fields, records for value types and DTOs, unmodifiable collections at API boundaries.
- Never return `null` for collections; return an empty collection. Use `Optional` only as a return type, never for fields or parameters.
- Use `java.time` for all dates and times, `BigDecimal` for money and exact decimals. Be explicit about time zones and rounding.
- Compare strings, cultures and encodings explicitly (`Locale.ROOT`, `StandardCharsets.UTF_8`).
- Close resources with try-with-resources.

## Structure
- Packages follow the architecture document. Package by feature or by layer exactly as the architecture states.
- One top-level type per file. Keep classes small and cohesive; keep methods short and shallow (aim for cyclomatic complexity ≤ 8, the CRAP gate punishes more).
- Constructor injection only. No field injection, no service locators, no static mutable state.
- No Lombok unless an ADR approves it. Records and IDE-generated code are enough.

## Errors and logging
- Throw specific, unchecked domain exceptions for business failures; checked exceptions only at true recoverable boundaries.
- Never swallow exceptions. Either handle them meaningfully or let them propagate with context.
- Log with SLF4J, parameterised messages, no string concatenation, no secrets or personal data. Log once at the boundary that handles the error.

## Frameworks (when Spring Boot is the target)
- Externalise configuration with `@ConfigurationProperties`, validated at startup.
- Controllers are thin: map the request, call a service, map the response. Business rules live in services or domain types.
- Transactions are declared on service methods with an explicit read-only or read-write choice. Do not rely on lazy loading outside a transaction.
- Use Bean Validation for input validation that mirrors the .NET validation rules.

## Dependencies
- Add a dependency only when the architecture or the task calls for it. Prefer a library already used by the project.
- Use the framework BOM for versions. Record non-obvious dependency choices in the task log.

## Style
- Formatting is owned by the formatter (see `config.json` `quality.format`). Do not hand-format, and do not argue style in reviews.
- Public types and methods that express non-obvious contracts get Javadoc. Do not write Javadoc that restates the name.
