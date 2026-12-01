---
id: T-005
title: Implement status and health endpoints
owner: software-developer
status: todo
wave: 3
parallel: false
depends_on: [T-002, T-003, T-004]
traces: [C-002, C-006, F-004, F-005]
---

# T-005: Implement status and health endpoints

## Goal
Implement public status, ping and database-backed health endpoints with parity tests matching the .NET responses.

## Scope
- In scope:
  - `GET /api/status` returning status `Running`, current UTC timestamp and version `1.0.0`.
  - `GET /api/status/ping` returning `pong`.
  - Public `/health` endpoint backed by database health and body containing `Healthy` when healthy.
  - Ported tests from `StatusControllerTests` and `HealthCheckTests`.
  - Smoke-test hooks for health/status.
- Out of scope:
  - Package and sample endpoints.

## Inputs
Stage 02 F-004/F-005; `migration/05-test-strategy/test-strategy.md`; `source\AiToolkitNetApi\Controllers\StatusController.cs`; `source\AiToolkitNetApi\Program.cs` health registration; `source\AiToolkitNetApi.Tests\Integration\StatusControllerTests.cs`; `source\AiToolkitNetApi.Tests\Integration\HealthCheckTests.cs`.

## Approach notes
Spring Actuator default output may not contain `Healthy`; use a compatibility endpoint or configuration if required. Use fixed UTC clock in tests, but request-time UTC in production.

## Definition of done
- [ ] Status, ping and health endpoints are implemented under architecture packages.
- [ ] Endpoints are public and require no authentication.
- [ ] Ported integration/parity tests assert status codes, `Running`, `1.0.0`, timestamp field, `pong`, and `/health` body containing `Healthy`.
- [ ] Health uses database-backed health.
- [ ] Behaviour matches the .NET source; deviations, if any, are logged and approved.
- [ ] Formatter check passes.
- [ ] Build and all tests pass.
- [ ] CRAP check on changed files passes.
- [ ] Coverage of touched code meets the project minimum.
- [ ] Task log below is filled in.

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
