---
id: T-020
title: PostgreSQL parity scenarios
owner: qa-engineer
status: todo
wave: 8
parallel: false
depends_on: [T-009, T-019]
traces: [F-004, F-007, F-011, F-001]
---

# T-020: PostgreSQL parity scenarios

## Goal
Parity for behaviour that only shows on a real database: negative paging, concurrent duplicates and an unavailable database.

## Scope
- In scope:
  - Replay the PostgreSQL case set with Testcontainers: negative `skip` and `take` give `500`, `take=0` and a large `skip` give `[]`, timestamps read back with at most 6 fractional digits
  - Concurrency: 20 parallel registrations of the same tracking number give exactly one `201` and every other response `409` or `500` with the .NET bodies
  - Database stopped: `/health` gives `503` `Unhealthy`, track and register give `500` with the fixed messages and an error log
- Out of scope:
  - Changes to production code (raise defects instead)

## Inputs
- `migration/05-test-strategy/test-strategy.md` RR-06, RR-09, RR-12
- `migration/05-test-strategy/reference-run/results.json` scenario D

## Approach notes
- The concurrency assertions are properties, not counts (the .NET counts differ between runs).
- Stopping the container inside a test must not break later tests: use a dedicated container for that test.

## Definition of done
- [ ] The PostgreSQL scenarios pass and are listed in the log
- [ ] The concurrency test asserts exactly one `201` and no other `2xx`
- [ ] The test that stops the database uses its own container and cleans up
- [ ] D-4 (in-memory negative paging gives `500`) has a test and a `deviations.md` entry
- [ ] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [ ] `./mvnw verify` is green (unit, slice and integration tests)
- [ ] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [ ] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [ ] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
