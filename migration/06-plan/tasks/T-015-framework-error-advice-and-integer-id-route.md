---
id: T-015
title: Framework error advice and integer-id route
owner: software-developer
status: done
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
- [x] Slice tests, one per observation: missing, empty, whitespace and null origin; invalid and lowercase tracking number; 201-character origin; 101-character shipment reference; malformed JSON; empty body; wrong field type; `415`; `skip=abc`; unknown path; `405` with `Allow: GET, POST` on `/api/packages`; ids `abc`, `1.5`, `99999999999` (empty `404`) and `-1` (error body `404`)
- [x] The three ported statuses for bad input from `PackageRegistrationTests` still pass, and `PackagesControllerIT.refusesAnInvalidTrackingNumberFormat` asserts a non-empty body again (the .NET test does; T-013 left it out because the body is built here)
- [x] Each difference from .NET text is listed in `deviations.md` (D-1, D-3)
- [x] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [x] `./mvnw verify` is green (unit, slice and integration tests)
- [x] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [x] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [x] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [x] Execution log below is filled in

## Execution log
**Done** (2026-11-24)
- `web.ApiErrorAdvice` (`@RestControllerAdvice`, framework failures only):
  - Bean Validation failures give `400` `application/problem+json` with `type`, `title`, `status`, `errors` and `traceId`; the `errors` keys are the PascalCase property names, messages are the .NET texts; within a field the required rule comes before the length rule, and keys are sorted by name so the output is stable.
  - An unreadable body adds the key `createDto` (`The createDto field is required.`): a parser failure is reported under `$` (syntax) or `$.<property>` (wrong type), an empty body under the empty key `""`.
  - A non-numeric `skip` or `take` gives `{<name>: ["The value '<v>' is not valid."]}`.
  - An unsupported media type gives `415` with a problem body without `errors`; an unknown path `404` with an empty body; a wrong method `405` with an empty body and `Allow: GET, POST` style values (sorted, `, `-separated).
  - `traceId` is `00-<32 hex>-<16 hex>-00`, filled from the injected `RandomGenerator` for every response.
- `PackagesController.getById` takes the id as text: a value that reads as a 32-bit integer the way `int.TryParse` reads it (optional sign, ASCII digits, surrounding white space) reaches the action, anything else (`abc`, `1.5`, overflow, other digits, `track`) gives `404` with an empty body; a negative id gives the `404` error body.
- `JsonConfiguration.textIsNotCoercedFromOtherScalars`: a JSON number or boolean is refused for a text field (Jackson would turn `5` into `"5"`; .NET refuses it, probe A.025). The Jackson 3 mapper feature `allow-coercion-of-scalars` has no effect on text targets, so the rule is a per-type coercion setting.
- Tests: `ApiErrorAdviceTest` (43, one per observation of the reference run), `PackagesControllerTest` (+13 for the id route), `FrameworkErrorsIT` (11, real server, on the wire). `PackagesControllerIT.refusesAnInvalidTrackingNumberFormat` asserts a non-empty body again. The four earlier web slice tests got a mocked `RandomGenerator`, because the advice is part of every web slice.

**Decisions**
- The `Allow` header is built from the methods Spring reports, sorted, so `/api/packages` answers `GET, POST` and `/api/status` `GET` as in .NET; Spring does not list `HEAD` here. A direct test covers an exception without a method list.
- Key order of `errors` is by property name (not observable in the contract); the sort keeps responses stable between runs.
- The id parsing is `inferred` from `int.TryParse` with `NumberStyles.Integer` for the sign and white space (only `abc`, `1.5`, overflow and negative ids were observed); recorded as a gap in the test strategy, section 12.

**Deviations:** DEV-08 (D-1, parser text in the `$` and `$.<property>` entries; wording extended to the property path entries) and DEV-10 (D-3, `HEAD` and `OPTIONS` stay Spring's) are now `implemented`; no new deviation.

**Checks run** (from `java/` unless noted)
- `./mvnw spotless:apply`, `./mvnw spotless:check`: clean.
- `./mvnw verify`: 353 unit and 92 integration tests, 0 failures; "All coverage checks have been met"; project line coverage 98.8% (341 of 345 lines, 28 classes); `ApiErrorAdvice` 62 of 62, `PackagesController` 61 of 61, `JsonConfiguration` 11 of 11; the 4 uncovered lines are still the authority-mode happy path (open until Q-003).
- `scripts/crap.sh --changed` (repository root): 22 methods, all 100% covered, highest CRAP 5.0 (`register`), limit 8.0, exit code 0, no N/A.
- Mutation checks (single-line changes, tests must fail): 29 of 30 killed after one test was tightened (the random span of the trace id). The survivor removes the sort by property name, which only changes the key order of `errors`; that order is not part of the contract.

**For later tasks:** T-016 must keep `StatusAndHealthIT` green when it replaces the temporary chain, and must answer `401` for protected routes with the `WWW-Authenticate` header of DEV-09 (the advice does not handle authentication errors). T-019 replays the cases `A.006` to `A.025`, `A.035` to `A.039`, `A.046`, `A.047` and `A.054` to `A.059` against the recorded responses.
