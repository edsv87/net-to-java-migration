---
id: T-012
title: Create DTO rules and package service
owner: software-developer
status: todo
wave: 4
parallel: false
depends_on: [T-006, T-008]
traces: [C-002, C-001, F-001, F-002, F-003, F-004, F-010]
---

# T-012: Create DTO rules and package service

## Goal
All package business rules and the request and response data contracts, tested without HTTP.

## Scope
- In scope:
  - Records `CreatePackageDto`, `PackageResponseDto`, `ErrorResponseDto` with Bean Validation: tracking number `^(PKG-\p{Nd}{5})?$` (full match), shipment reference max 100, origin and destination not blank and max 200, with the exact .NET messages (`Tracking number must follow format: PKG-XXXXX`, `Origin warehouse is required`, `Final destination is required`, and `The field <Property> must be a string or array type with a maximum length of '<n>'.`)
  - `PackageService` (concrete class, `@Transactional`): register (format check, generation, uniqueness, defaults `Created`, UTC creation time from the clock, creator `System` when none), lookups by tracking number and by id, paged list
  - Generation: integers from 10000 up to but excluding 99999, `PKG-` prefix, retry while the number exists, error on the 100th candidate without checking it
  - Exceptions as in ADR-008: `IllegalArgumentException("Invalid tracking number format. Expected format: PKG-XXXXX")`, `IllegalStateException("Tracking number must be unique")`, `IllegalStateException("Unable to generate unique tracking number after maximum attempts")`
- Out of scope:
  - HTTP mapping of the exceptions (T-013)
  - Validation problem body (T-015)

## Inputs
- `migration/02-inventory/wu-001-aitoolkitnetapi.md` F-001 to F-004
- `migration/04-architecture/adr/ADR-007-*.md` (A-07), `ADR-008-*.md`, `ADR-009-*.md`, `ADR-014-*.md`
- `source/AiToolkitNetApi.Tests/Unit/PackageServiceTests.cs` (read only)

## Approach notes
- The service takes the repository, the clock and the random generator through its constructor.
- Keep the three quirks (99-candidate limit, `unique` text in the exhaustion message, non-ASCII digits valid) and do not fix them.

## Definition of done
- [ ] All 9 `PackageServiceTests` are ported with the same scenario names (`@DisplayName` or a comment keeps the .NET name)
- [ ] Additional unit tests: generator range with a stubbed random (lowest 10000, highest 99998), exhaustion at the 100th candidate, empty tracking number generates, `createdBy` fallback, mapping omits the creator
- [ ] Validator tests: each message and boundary (200 and 201 characters, 100 and 101), whitespace, `null`, lowercase prefix, trailing newline invalid, fullwidth and Arabic-Indic digits valid
- [ ] Service and validator behaviour match the strategy rows for F-001 to F-004 and F-010 (DTO part)
- [ ] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [ ] `./mvnw verify` is green (unit, slice and integration tests)
- [ ] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [ ] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [ ] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
