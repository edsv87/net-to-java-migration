---
name: testing-standards
description: Standards for unit, integration and parity tests, and the 90% coverage target.
applyTo: ["**/src/test/**", "**/*Test.java", "**/*IT.java"]
---

# Testing standards

## Levels
- **Unit tests** (`*Test`): fast, no network, no database, no framework context unless testing wiring. Run by Surefire in the `test` phase.
- **Integration tests** (`*IT`): real database, HTTP or messaging through Testcontainers or the framework's test slice. Run by Failsafe in the `verify` phase.
- **Parity tests**: assert that Java gives the same result as the .NET system for recorded inputs. They follow `05-test-strategy/test-strategy.md`.
- Test at the lowest level that can prove the behaviour. The pyramid should be wide at the bottom.

## Tooling defaults
- JUnit 5, AssertJ for assertions, Mockito for collaborators at boundaries, Testcontainers for infrastructure.
- Do not mock the thing under test or types you own and could use directly. Mock external boundaries only.

## Writing tests
- Name tests after behaviour: `rejectsOrderWhenStockIsInsufficient`, not `test1`.
- Arrange, act, assert. One behaviour per test. No logic, loops or conditionals in tests; use parameterised tests for tables of cases.
- Tests are deterministic: inject clocks and random sources, no sleeps, no order dependence, no shared mutable state.
- Test data lives next to the tests (builders or small fixtures). Golden-master files are checked in with a note on how they were produced.
- Port existing .NET tests first. Keep their scenario names in a comment or display name so they can be traced.

## Coverage
- The project-wide floor is the value in `config.json` `quality.coverage.minimum` (default 90% line coverage), enforced by the JaCoCo `check` goal in the build.
- Coverage counts unit and integration tests together.
- Allowed exclusions are limited to: generated code, the application entry-point class, pure configuration classes without logic, and trivial records. Each exclusion is listed with a reason in the test strategy.
- Never raise coverage with assertion-free tests. A test that cannot fail is a defect.

## CRAP
- CRAP is measured from unit-test coverage (the `test` phase). Put business logic where unit tests can reach it, so it does not depend on integration tests to be covered.
