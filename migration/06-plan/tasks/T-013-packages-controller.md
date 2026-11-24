---
id: T-013
title: Packages controller
owner: software-developer
status: done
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
- [x] Slice tests for every status and body of the architecture contract table: `201`, `400` (service format), `409` duplicate and generator exhaustion, `404` bodies, `500` bodies for each of the four endpoints, take cap, defaults
- [x] All 10 `PackageRegistrationTests` are ported as integration tests on the in-memory store (one assertion of one test, the non-empty `400` body, waits for T-015, see the log)
- [x] Log level assertions for the events (levels only, not wording)
- [x] `Location` header test including a non-ASCII tracking number
- [x] Creator name is passed through from the helper (mocked authentication) and defaults to `System`
- [x] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [x] `./mvnw verify` is green (unit, slice and integration tests)
- [x] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [x] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [x] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [x] Execution log below is filled in

## Execution log
**Done** (2026-11-24)
- `web.PackagesController` (package-private, `/api/Packages`): `POST` (`@Valid` body), `GET /track/{trackingNumber}`, `GET /{id}` (integer path variable for now), `GET` with `skip` default 0 and `take` default 50, capped at 100. Each action has its own try/catch as in .NET (ADR-008). Register maps `IllegalArgumentException` to `400` `{error: "Invalid tracking number format", details: <message>}`, an `IllegalStateException` whose message contains `unique` to `409` `{error: "Tracking number must be unique", details: <message>}` (also the generator exhaustion), anything else to `500` with the fixed message and `details: null`. Lookups give `404` bodies with the tracking number or id in the details, and `500` with their fixed texts.
- `201` carries an absolute `Location` built from the request (`UriComponentsBuilder` argument): `<base>/api/Packages/track/<number>`, non-ASCII percent-encoded; the expected values for fullwidth and Arabic-Indic digits are those of the reference run (cases A.010, A.011).
- Creator: `CreatorName.of(authentication)` (the `Authentication` argument is `null` without a caller, which gives `System`).
- Logging (SLF4J, Logback): information on success (tracking number and creator), warnings for the invalid-request and duplicate cases, errors for failures; the lookups log only errors.
- Tests: `PackagesControllerTest` (54, mocked service, with a Logback list appender for the levels), `PackagesControllerIT` (10, the .NET `PackageRegistrationTests` with their names in `@DisplayName`, whole application on the in-memory store). `JsonAndRoutingTest` (14) now runs against the real controller with a mocked service; the test-only stand-in `JsonRoutingTestController` is deleted.

**Decisions**
- The user name is logged on success as in .NET (F-016); it is the `unique_name` claim, not a secret.
- `isDuplicate` guards against a `null` message, which .NET cannot have; without it a bare `IllegalStateException` would escape the mapping.
- The `Location` URI keeps an explicit `.encode()`; the mutation check shows the output is the same without it (`toUri()` and the header's ASCII form already encode), so it only states the intent.

**Deviations:** none new.

**Hand-off to T-015** (technical lead: the T-015 definition of done was extended by one clause)
- The .NET test `RegisterPackage_WithInvalidTrackingNumberFormat_ReturnsBadRequest` also asserts a non-empty body. The validation problem body is T-015, so the Java integration test asserts the status only for now, with a comment. T-015 must add `bodyText().isNotEmpty()` back (the clause is in its definition of done). No test was disabled.
- Without the advice, a validation failure, malformed JSON, a non-numeric `skip` or `take`, and a non-integer id give the Spring defaults (`400` with an empty body); T-015 replaces them.
- `GET /api/packages/track` (no number) currently matches `/{id}` and fails to convert; T-015's id handling covers it.

**Checks run** (from `java/` unless noted)
- `./mvnw spotless:apply`, `./mvnw spotless:check`: clean.
- `./mvnw verify`: 268 unit and 73 integration tests, 0 failures; "All coverage checks have been met"; project line coverage 98.3% (229 of 233 lines, 21 classes); the 4 uncovered lines are the authority-mode happy path (open until Q-003). `PackagesController` 47 of 47 lines.
- `scripts/crap.sh --changed` (repository root): 9 methods, all 100% covered, highest CRAP 5.0 (`register`), limit 8.0, exit code 0, no N/A.
- Mutation checks (single-line changes in the controller, tests must fail): 19 of 20 killed (no cap, cap 101, defaults, track route, duplicate text match, null-message guard, 409 status, four log levels, creator from helper, `Location` casing, id and tracking details texts, `@Valid`, list error text, other `IllegalStateException` is 500). The survivor removes `.encode()` and is an equivalent change (see decisions).

**Environment note:** `scripts/crap.sh` overwrites `java/target/site/jacoco` with its own unit-test-only report; run `./mvnw verify` again to get the project coverage figures.
