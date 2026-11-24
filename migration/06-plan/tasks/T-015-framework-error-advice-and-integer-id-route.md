---
id: T-015
title: Framework error advice and integer-id route
owner: software-developer
status: todo
wave: 6
parallel: false
depends_on: [T-013, T-014]
traces: [C-001, F-010, F-011, F-015]
---

# T-015: Framework error advice and integer-id route

## Goal
Failures raised by the framework look like ASP.NET's: problem-details body for validation and binding errors, empty bodies for routing errors.

## Scope
- In scope:
  - `ApiErrorAdvice` (`@RestControllerAdvice`): `400` `application/problem+json` for bean validation failures (PascalCase property keys), malformed JSON (`$`, `createDto`), empty body (`""`), wrong field type (`$.<path>`) and non-numeric `skip` or `take` (`The value '<v>' is not valid.`); `415` problem body; `404` empty for unknown paths; `405` empty with an `Allow` header
  - `traceId` of the form `00-<32 hex>-<16 hex>-00`, generated per response
  - `GET /api/packages/{id}` takes the id as a string: a 32-bit integer (including negative) reaches the action, anything else gives `404` with an empty body
  - HEAD and OPTIONS keep the Spring behaviour (D-3)
- Out of scope:
  - Authentication errors (T-016)

## Inputs
- `migration/04-architecture/adr/ADR-007-*.md` (A-04, A-08)
- `migration/05-test-strategy/test-strategy.md` RR-01, RR-02, RR-08, RR-13
- `migration/05-test-strategy/reference-run/results.json` probes A.006 to A.025, A.035 to A.039, A.046, A.047, A.054 to A.058

## Approach notes
- The parser message text for malformed JSON is Java text (D-1). Keys, structure and media type must match.
- Property names in `errors` map from the record component names to the .NET PascalCase names.

## Definition of done
- [ ] Slice tests, one per observation: missing, empty, whitespace and null origin; invalid and lowercase tracking number; 201-character origin; 101-character shipment reference; malformed JSON; empty body; wrong field type; `415`; `skip=abc`; unknown path; `405` with `Allow: GET, POST` on `/api/packages`; ids `abc`, `1.5`, `99999999999` (empty `404`) and `-1` (error body `404`)
- [ ] The three ported statuses for bad input from `PackageRegistrationTests` still pass, and `PackagesControllerIT.refusesAnInvalidTrackingNumberFormat` asserts a non-empty body again (the .NET test does; T-013 left it out because the body is built here)
- [ ] Each difference from .NET text is listed in `deviations.md` (D-1, D-3)
- [ ] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [ ] `./mvnw verify` is green (unit, slice and integration tests)
- [ ] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [ ] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [ ] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
