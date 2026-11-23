---
id: T-009
title: Persistence integration tests: existing schema and constraints
owner: qa-engineer
status: todo
wave: 4
parallel: false
depends_on: [T-008]
traces: [F-014]
---

# T-009: Persistence integration tests: existing schema and constraints

## Goal
Prove that the Java service works on a database that was created by the .NET migration, and that a new database ends up with the same schema.

## Scope
- In scope:
  - A PostgreSQL Testcontainers fixture that first runs the SQL of the EF migration (`Packages`, `SampleEntities`, indexes, and a row in `__EFMigrationsHistory`), then starts the application: Flyway baselines at version 1, no error, Hibernate validates, the existing tables are untouched
  - A second fixture on an empty database: Flyway applies V1
  - A schema comparison (information schema: columns, types, nullability, lengths, unique indexes) between the two databases for table `Packages`
  - Constraint tests: string length boundaries (200 accepted, 201 rejected at database level), non-null columns, unique tracking number, `Id` identity, `CreatedAt` timestamp with time zone
- Out of scope:
  - Application-level validation (T-012, T-015)
  - Creating or managing `SampleEntities` (Q-013)

## Inputs
- `migration/04-architecture/adr/ADR-003-*.md`
- `migration/05-test-strategy/test-strategy.md` rows F-014
- `source/AiToolkitNetApi/Migrations/20260130162434_AddPackageEntity.cs`

## Approach notes
- Copy the EF migration SQL as a test resource. Do not read from `source/` at test time.
- Use the same major PostgreSQL version as the reference run (16).

## Definition of done
- [ ] The baseline test passes and asserts that `SampleEntities` is still present and unchanged
- [ ] The schema comparison is an automated assertion, not a manual check
- [ ] The constraint tests list each boundary they check
- [ ] No test depends on execution order or leaves containers running
- [ ] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [ ] `./mvnw verify` is green (unit, slice and integration tests)
- [ ] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [ ] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [ ] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
