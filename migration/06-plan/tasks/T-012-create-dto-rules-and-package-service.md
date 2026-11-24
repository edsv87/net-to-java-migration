---
id: T-012
title: Create DTO rules and package service
owner: software-developer
status: done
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
- [x] All 9 `PackageServiceTests` are ported with the same scenario names (`@DisplayName` or a comment keeps the .NET name)
- [x] Additional unit tests: generator range with a stubbed random (lowest 10000, highest 99998), exhaustion at the 100th candidate, empty tracking number generates, `createdBy` fallback, mapping omits the creator
- [x] Validator tests: each message and boundary (200 and 201 characters, 100 and 101), whitespace, `null`, lowercase prefix, trailing newline invalid, fullwidth and Arabic-Indic digits valid
- [x] Service and validator behaviour match the strategy rows for F-001 to F-004 and F-010 (DTO part)
- [x] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [x] `./mvnw verify` is green (unit, slice and integration tests)
- [x] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [x] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [x] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [x] Execution log below is filled in

## Execution log
**Done** (2026-11-24)
- Added `spring-boot-starter-validation` (Spring Boot managed: Hibernate Validator 9.1.6) to `java/pom.xml`.
- `web`: records `CreatePackageDto` (Bean Validation with the .NET messages; the format constant `TRACKING_NUMBER_FORMAT` = `PKG-\p{Nd}{5}` is used by the DTO as an optional full match and by the service), `PackageResponseDto` (no creator), `ErrorResponseDto` (used by T-013).
- `service.PackageService`: concrete class, `@Transactional` (lookups read-only), constructor takes the repository, `Clock` and `RandomGenerator`. `register`, `findByTrackingNumber`, `findById`, `list`. The structure follows .NET: format check, generate when empty, uniqueness check for provided and generated numbers, save with `Created`, clock time and `System` as creator when `null`. Generator: `nextInt(10000, 99999)`, the 100th candidate throws without a check.
- Tests: `PackageServiceTest` (45) and `CreatePackageDtoTest` (47).

**Decisions**
- Service format check mirrors .NET `IsMatch`: pattern `^PKG-\p{Nd}{5}$` with `UNIX_LINES` and `find()`, so a final `\n` is accepted there (as in .NET) while the DTO rule (full match) rejects it. Unreachable over HTTP. Recorded as inventory Q7 and in the quirks table of `deviations.md`.
- A creator that is an empty or blank string is kept (only `null` falls back to `System`), consistent with RR-18.
- Service lookups return `Optional` and `list` returns a `List`; the repository is mocked at the boundary as ADR-009 says.
- Unit tests that need ids set the private `id` field with `ReflectionTestUtils` (the entity has no setter by design).

**Deviations:** none new. DEV-06 (no service interface, `PackageEntity`, no `UpdateAsync`) is now `implemented`.

**Notes for later tasks**
- T-015 (validation body): the constraint property paths are camelCase (`originWarehouse`); the .NET body uses PascalCase keys (`OriginWarehouse`, RR-01). When both `Required` and `MaxLength` fail for one field (whitespace-only text over the limit), .NET reports both messages in declaration order; Hibernate Validator does not guarantee an order, so T-015 must sort them (required first).
- Open question Q-018 (decimal digits outside the Basic Multilingual Plane), added to the test strategy, section 12 and 13. Proposed default: leave as is.

**Checks run** (from `java/`, except where noted)
- `./mvnw spotless:apply`, then `./mvnw spotless:check`: clean.
- `./mvnw verify`: 214 unit and 63 integration tests, 0 failures; "All coverage checks have been met". Project line coverage 97.3% (181 of 186, 20 classes). New code: `PackageService` 44 of 44 lines, `CreatePackageDto` and `PackageResponseDto` fully covered; `ErrorResponseDto` is a record with no logic, covered from T-013 on.
- `scripts/crap.sh --changed`: every `PackageService` method has 100% coverage and CRAP at most 4.0 (limit 8.0), no N/A.
- Mutation checks (single-line changes, tests must fail): 16 of 17 killed (generator range both ends, 100th candidate, limit 99, `UNIX_LINES`, full match in the service, status, creator fallback, creation time, empty means generate, uniqueness check, ASCII-only digits, three length limits, a blank destination allowed, format message). The survivor, `readOnly = true` changed to `false`, is a transaction attribute that unit tests cannot observe.

**Environment notes**
- The PostgreSQL integration tests and `scripts/crap.sh` need the Docker engine (Rancher Desktop); the task paused until it was started.
- The CRAP container had no outbound network (DNS), so its Maven cache volume `aitoolkit-crap4java-m2` was seeded with the validation artifacts copied from the host `~/.m2` (a local cache only; the script is unchanged). A fresh machine with network access does not need this.
- While the language server of the editor had not reloaded the pom, it compiled the new classes without the validation library into `target/classes` and broke Maven runs; reloading the project (touching `pom.xml` with `updateBuildConfiguration: automatic`) fixed it.
