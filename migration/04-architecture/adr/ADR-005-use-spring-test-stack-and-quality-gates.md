# ADR-005: Use Spring test tooling with the required quality gates

- **Status:** accepted
- **Date:** 2026-12-01
- **Related:** F-011, C-007

## Context
The source has xUnit unit/integration tests with FluentAssertions, NSubstitute, WebApplicationFactory, EF InMemory and coverlet. Migration config requires Maven, JaCoCo line coverage >= 90%, Spotless/google-java-format and crap4java <= 8. Stage 02 found missing parity coverage for successful authenticated sample CRUD and package lookup by id.

## Options considered
1. **Plain / simplest option:** JUnit 5, AssertJ, Mockito, Spring Boot tests/MockMvc, Maven Surefire/Failsafe, JaCoCo and crap4java. Use Testcontainers PostgreSQL where relational database behaviour matters. Pros: direct mapping from source tooling and supports required gates. Cons: integration tests may run slower when using containers.
2. **Only unit tests with mocked repositories:** fast and simple. Pros: low runtime cost. Cons: misses API contract, security and relational parity.
3. **Only end-to-end deployed tests:** realistic runtime. Pros: catches infrastructure issues. Cons: too slow and late for development feedback; does not replace unit-level business rule coverage.

## Decision
Use the Spring/JUnit test stack for unit, integration and parity tests. Keep fast unit tests for package service rules, HTTP tests for controller/security/error contracts, and relational tests with PostgreSQL-compatible behaviour where constraints/query semantics are observable. Enforce configured quality gates through Maven.

## Consequences
The migrated test suite can prove feature parity and satisfy repository gates. Stage 05 must define exact test levels, data setup, how to resolve the current test-auth inconsistency, and which tests use Testcontainers versus lighter test doubles.
