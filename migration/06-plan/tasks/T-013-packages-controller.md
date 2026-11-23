---
id: T-013
title: Packages controller
owner: software-developer
status: todo
wave: 5
parallel: false
depends_on: [T-010, T-011, T-012]
traces: [C-001, F-001, F-002, F-003, F-004, F-011, F-016]
---

# T-013: Packages controller

## Goal
The four package endpoints with the .NET status codes, error bodies, headers and log events.

## Scope
- In scope:
  - `PackagesController` (`/api/Packages`, routes `track/{trackingNumber}`, `{id}`, and the list): per-method try/catch with the ADR-008 mapping and exact messages; `take` capped at 100 with defaults 0 and 50
  - `201` with an absolute `Location` header `.../api/Packages/track/<number>` (non-ASCII percent-encoded) and the response body without the creator
  - Creator name from the `CreatorName` helper
  - Log events with the .NET levels (information on success, warnings for invalid and duplicate attempts, errors for failures); the wording is free (Q-014)
- Out of scope:
  - Framework error bodies and integer-id route emulation (T-015)
  - Authentication rules (T-016)

## Inputs
- `migration/04-architecture/architecture.md` section 6
- `migration/04-architecture/adr/ADR-008-*.md`
- `migration/05-test-strategy/test-strategy.md` rows F-001 to F-004
- `source/AiToolkitNetApi.Tests/Integration/PackageRegistrationTests.cs` (read only)

## Approach notes
- The `GET /{id}` method takes the id as a string and parses it in T-015; for now an integer path variable is acceptable and T-015 changes it.
- Fast slice tests (`*Test`, mocked service) carry the error mapping so CRAP counts them; the ported integration tests are `*IT` on H2.

## Definition of done
- [ ] Slice tests for every status and body of the architecture contract table: `201`, `400` (service format), `409` duplicate and generator exhaustion, `404` bodies, `500` bodies for each of the four endpoints, take cap, defaults
- [ ] All 10 `PackageRegistrationTests` are ported as integration tests on the in-memory store
- [ ] Log level assertions for the events (levels only, not wording)
- [ ] `Location` header test including a non-ASCII tracking number
- [ ] Creator name is passed through from the helper (mocked authentication) and defaults to `System`
- [ ] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [ ] `./mvnw verify` is green (unit, slice and integration tests)
- [ ] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [ ] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [ ] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
