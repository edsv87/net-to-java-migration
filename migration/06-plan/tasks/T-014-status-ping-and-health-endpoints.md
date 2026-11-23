---
id: T-014
title: Status, ping and health endpoints
owner: software-developer
status: todo
wave: 3
parallel: false
depends_on: [T-007, T-010]
traces: [C-001, F-005, F-006, F-007]
---

# T-014: Status, ping and health endpoints

## Goal
The three simple endpoints, including the plain-text health contract.

## Scope
- In scope:
  - `StatusController`: `GET /api/status` returning `status` `Running`, `timestamp` from the clock, `version` `1.0.0`; `GET /api/status/ping` returning `message` `pong`
  - `HealthController`: `GET /health` checks that a connection from the `DataSource` is valid within a short timeout; `200` text `Healthy` or `503` text `Unhealthy`; `Content-Type: text/plain` without charset; `Cache-Control: no-store, no-cache`, `Pragma: no-cache`, `Expires: Thu, 01 Jan 1970 00:00:00 GMT`
- Out of scope:
  - Security rules (T-016)
  - OpenAPI exclusion (T-018)

## Inputs
- `migration/04-architecture/adr/ADR-010-*.md` (A-06)
- `source/AiToolkitNetApi.Tests/Integration/StatusControllerTests.cs` and `HealthCheckTests.cs` (read only)

## Approach notes
- The unhealthy path is unit-tested with a failing mocked `DataSource`; the PostgreSQL stop case is covered in T-020.

## Definition of done
- [ ] All 4 `StatusControllerTests` and the `HealthCheckTests` test are ported
- [ ] Unit tests: unhealthy gives `503` with the exact headers and body; healthy gives `200` with the exact media type (no charset) and the three no-cache headers
- [ ] The status timestamp comes from the injected clock and uses the format of T-010
- [ ] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [ ] `./mvnw verify` is green (unit, slice and integration tests)
- [ ] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [ ] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [ ] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
