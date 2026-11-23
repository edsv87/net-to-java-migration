---
id: T-008
title: Package entity, repository and schema script
owner: software-developer
status: todo
wave: 3
parallel: false
depends_on: [T-007]
traces: [C-003, F-014]
---

# T-008: Package entity, repository and schema script

## Goal
Packages can be stored and queried on both stores with the exact existing PostgreSQL schema.

## Scope
- In scope:
  - `PackageEntity` mapped to table `Packages` with the existing quoted column names and types (ADR-003 and architecture section 5), `Instant` for `CreatedAt`, identity generation for `Id`
  - `PackageRepository` (Spring Data): find by tracking number, exists by tracking number, list ordered by creation time descending with offset paging
  - `OffsetPageable` (about 30 lines): offset and limit, rejects negative values with an exception (ADR-009, D-4)
  - `src/main/resources/db/migration/V1__create_packages.sql` creating `Packages` and the unique index `IX_Packages_TrackingNumber` exactly as the EF migration does, and not `SampleEntities`
- Out of scope:
  - The service and controller (T-012, T-013)
  - Baseline and constraint integration tests (T-009)

## Inputs
- `migration/04-architecture/adr/ADR-003-*.md`, `ADR-009-*.md`
- `source/AiToolkitNetApi/Migrations/20260130162434_AddPackageEntity.cs` (read only)
- `migration/04-architecture/architecture.md` section 5

## Approach notes
- The class is `PackageEntity` because `Package` clashes with `java.lang.Package`.
- Sorting has no tie-breaker, as in .NET.

## Definition of done
- [ ] Unit tests for `OffsetPageable` (offset, limit, negatives rejected, `take=0`)
- [ ] Repository tests on H2 (Hibernate-created schema) and on PostgreSQL with Flyway: save and read back, find by tracking number, exists, ordering newest first, offset and limit, `skip` beyond the data returns an empty list
- [ ] The PostgreSQL test confirms Hibernate `validate` passes against the Flyway-created schema
- [ ] `createdAt` round-trips on PostgreSQL with at most microsecond precision
- [ ] The unique index rejects a duplicate tracking number on PostgreSQL
- [ ] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [ ] `./mvnw verify` is green (unit, slice and integration tests)
- [ ] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [ ] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [ ] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
