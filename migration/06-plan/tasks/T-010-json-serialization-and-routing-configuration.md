---
id: T-010
title: JSON serialization and routing configuration
owner: software-developer
status: todo
wave: 2
parallel: false
depends_on: [T-006]
traces: [C-005, F-015]
---

# T-010: JSON serialization and routing configuration

## Goal
Spring MVC reads and writes JSON and matches routes the way the .NET application does.

## Scope
- In scope:
  - Jackson: camelCase output, case-insensitive property matching on input, null values written, unknown properties ignored; `JsonSerializer` for `Instant`: ISO 8601 UTC with `Z`, up to 7 fractional digits (truncated to 100 ns), trailing zeros removed, no fractional part when zero
  - MVC routing: case-insensitive path matching and trailing-slash tolerance, using the simplest mechanism supported by the chosen Spring Boot version (record the choice)
  - JSON `Content-Type` stays `application/json` without a charset suffix (D-5)
- Out of scope:
  - Controllers (later tasks)
  - Error bodies (T-015)

## Inputs
- `migration/04-architecture/adr/ADR-007-*.md` (amendments A-04, A-05)
- `migration/05-test-strategy/test-strategy.md` RR-03, RR-05, RR-07

## Approach notes
- Tests use a small test-only controller under `src/test`, not production code.
- A whole-second timestamp cannot be forced in .NET, so the no-fractional-part rule is `inferred` from the serializer behaviour; say so in the test name or comment.

## Definition of done
- [ ] Unit tests for the timestamp format: 7 digits, 6 digits, trailing zeros trimmed, whole second, always `Z`
- [ ] Slice tests with a test controller: `/API/PACKAGES` casing, trailing slash, PascalCase input accepted, unknown input property ignored, null written, camelCase output
- [ ] The mechanism chosen for trailing slashes is recorded with the Spring Boot version it was verified on
- [ ] Replay-ready: the behaviours match RR-03, RR-05 and RR-07 of the strategy
- [ ] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [ ] `./mvnw verify` is green (unit, slice and integration tests)
- [ ] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [ ] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [ ] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
