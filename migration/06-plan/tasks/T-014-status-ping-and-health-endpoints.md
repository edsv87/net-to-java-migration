---
id: T-014
title: Status, ping and health endpoints
owner: software-developer
status: done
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
- [x] All 4 `StatusControllerTests` and the `HealthCheckTests` test are ported
- [x] Unit tests: unhealthy gives `503` with the exact headers and body; healthy gives `200` with the exact media type (no charset) and the three no-cache headers
- [x] The status timestamp comes from the injected clock and uses the format of T-010
- [x] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [x] `./mvnw verify` is green (unit, slice and integration tests)
- [x] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [x] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [x] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [x] Execution log below is filled in

## Execution log
**Done** (2026-11-24)
- `web.StatusController` (`/api/Status`): `GET` gives `{status: "Running", timestamp, version: "1.0.0"}` with the timestamp from the injected `Clock` (written by the T-010 serializer), `GET /ping` gives `{message: "pong"}`. The two small response records are nested in the controller.
- `web.HealthController` (`GET /health`): opens a connection from the `DataSource`, asks `isValid(5)` and closes it. Valid gives `200` `Healthy`; an invalid connection or any exception gives `503` `Unhealthy`. Both answers carry `Content-Type: text/plain`, `Cache-Control: no-store, no-cache`, `Pragma: no-cache` and `Expires: Thu, 01 Jan 1970 00:00:00 GMT`. A failed check is logged at warning level (the .NET health check service also logs an unhealthy result).
- Tests: `StatusControllerTest` (8) and `HealthControllerTest` (15) are slice tests with a fixed clock and a mocked `DataSource` and `Connection`; `StatusAndHealthIT` (8) starts the application on a random port with the in-memory store and uses a real HTTP client: the 5 ported .NET tests (names in `@DisplayName`) and three checks of the headers and the timestamp format as they go over the wire.

**Decisions**
- The validation timeout is 5 seconds ("short"; the .NET check has no configured timeout, the reference run only observed the result).
- The health endpoint is not wrapped in the per-action error mapping of ADR-008: the .NET health check has no error mapping either (F-011).
- The wire-level test also shows that the headers Spring Security adds by default (the temporary permit-all chain from T-011 is active) do not replace the three cache headers of the health answer, because the Security header writer leaves existing cache headers alone. T-016 keeps this test and must keep it green when it replaces the chain.

**Deviations:** none new. `StatusAndHealthIT.answersJsonWithoutACharsetOnTheWire` is additional evidence for DEV-12 on the wire.

**Checks run** (from `java/` unless noted)
- `./mvnw spotless:apply`, `./mvnw spotless:check`: clean.
- `./mvnw verify`: 291 unit and 81 integration tests, 0 failures; "All coverage checks have been met"; project line coverage 98.5% (256 of 260 lines, 25 classes); `HealthController` 20 of 20 and `StatusController` 5 of 5 lines; the 4 uncovered lines are still the authority-mode happy path (open until Q-003).
- `scripts/crap.sh --changed` (repository root): 4 methods, all 100% covered, highest CRAP 3.0 (limit 8.0), exit code 0, no N/A.
- Mutation checks (single-line changes, tests must fail): 19 of 19 killed (status and ping texts, version, timestamp source, both routes, timeout, swapped status codes, both body texts, media type, the three cache headers, failure and invalid connection counted as healthy, both log levels, connection not closed).

**For later tasks:** the OpenAPI exclusion of `/health` is T-018; the anonymous access of `/health`, `/api/status` and `/api/status/ping` is T-016; the stopped-PostgreSQL case (`D.012`) is covered by the parity tests in T-020.
