---
id: T-009
title: Persistence integration tests: existing schema and constraints
owner: qa-engineer
status: done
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
- [x] The baseline test passes and asserts that `SampleEntities` is still present and unchanged
- [x] The schema comparison is an automated assertion, not a manual check
- [x] The constraint tests list each boundary they check
- [x] No test depends on execution order or leaves containers running
- [x] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [x] `./mvnw verify` is green (unit, slice and integration tests)
- [x] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [x] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [x] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [x] Execution log below is filled in

## Execution log
Completed 2026-11-23. All definition-of-done items verified. No production code changed in this task.

### Delivered (`java/src/test`, package `com.example.aitoolkit.persistence`)
- `resources/db/ef-created/ef-created-schema.sql`: the fixture for "a database the .NET service has used": the `Up()` DDL of migration `20260130162434_AddPackageEntity` (both `Packages` and `SampleEntities`, both indexes), the `__EFMigrationsHistory` table with its row (`ProductVersion` `10.0.2`, read from the model snapshot), two `Packages` rows and one `SampleEntities` row inserted without ids (as EF Core does, so the identity sequences advance). It was written by hand from the C# migration in the form Npgsql generates, because `dotnet ef` is not installed here; no file under `source/` is read at test time.
- `PostgresSchema` (helper): columns, primary key and unique constraints, indexes and table names from PostgreSQL's catalog. Not-null check constraints are left out of the comparison because their generated names contain object ids.
- `SchemaEquivalenceIT` (5 tests, no Spring context): two PostgreSQL 16.16 containers, one created from the EF fixture and one created by Flyway V1. Checks that the EF table has exactly the 8 expected columns (so the comparison is not between two empties), that the Flyway table has the same columns (name, position, type, length, nullability, identity, precision), the same primary key `PK_Packages`, the same indexes (`IX_Packages_TrackingNumber` and `PK_Packages`, including their full definitions), and that the tracking number index is unique.
- `ExistingEfSchemaIT` (6 tests, Spring on the EF-created database): Flyway baselines at version `1` as type `BASELINE` and has nothing pending; the only tables are `Packages`, `SampleEntities`, `__EFMigrationsHistory` and `flyway_schema_history`; `SampleEntities` keeps its 4 columns and its row; the EF history row is unchanged; the Java entity reads the two rows the .NET service wrote (all fields, the microsecond timestamp `...17:00:00.123456Z`, the null shipment reference); a new package gets an id above the existing ones. The context only starts because Hibernate `validate` accepts the EF-created schema.
- `FlywaySchemaConstraintsIT` (23 tests, Spring on a Flyway-created database, rows inserted with plain SQL so application validation cannot hide a missing limit): the maximum accepted and one character more rejected for `TrackingNumber` 50, `ShipmentReference` 100, `OriginWarehouse` 200, `FinalDestination` 200, `CurrentStatus` 50 and `CreatedBy` 200 (12 cases); a `null` rejected in `TrackingNumber`, `OriginWarehouse`, `FinalDestination`, `CurrentStatus`, `CreatedAt` and `CreatedBy` (6 cases); a `null` accepted in `ShipmentReference`; a duplicate tracking number rejected (`DuplicateKeyException`); the id is generated and an explicit id is also accepted (identity "by default", like EF Core); `CreatedAt` is `timestamp with time zone`; Flyway recorded version 1 as successful.

### Verification
| Check | Result |
|---|---|
| `./mvnw -B spotless:apply`, then `verify` | BUILD SUCCESS, Spotless clean (26 files) |
| tests | 39 unit and 63 integration, 0 failures; the 34 new tests ran in about 8 seconds, with three containers |
| line coverage | 68 of 68 = 100% (unchanged: only tests were added) |
| `scripts/crap.sh --changed` | exit 0: `No changed production Java files under java/src/main/java.` (nothing to measure) |
| the new tests can fail | with `TrackingNumber` widened to `varchar(60)` in V1 on purpose, `FlywaySchemaConstraintsIT.rejectsAValueOneCharacterLongerThanTheMaximum` and `SchemaEquivalenceIT.flywayCreatesTheSameColumnsAsEfCore` failed; the script was restored from a copy (`git diff` empty) and the full build is green again |
| no container left behind | `docker ps -a` shows no PostgreSQL container after the build |
| order independence | each class has its own container; the constraint tests empty the table first; the EF-schema tests only read, apart from one insert whose assertion (`id` above the existing ids) does not depend on what other tests do |

### Findings
- The existing-database path works as designed in ADR-003: Flyway's `baseline-on-migrate` records version 1 and skips V1, Hibernate `validate` accepts the schema, and nothing else in the database is touched.
- Flyway 12 moved the migration type: `MigrationInfo.getType()` returns `org.flywaydb.core.extensibility.MigrationType`; the constant is `org.flywaydb.core.api.CoreMigrationType.BASELINE`.
- Testcontainers `withInitScript("classpath resource")` runs the fixture on startup, before the Spring context connects.
- The IDE shows a "resource leak" hint on `new PostgreSQLContainer(...).withInitScript(...)`; it is a false positive, because the `@Container` extension closes the container.

### Not covered here
- Behaviour of the HTTP layer on these databases (T-013, T-020).
- Reading rows through the future service; this task proves the entity and repository only.

### Notes for later tasks
- Three more PostgreSQL containers per build (about 9 seconds). If the integration test time becomes a problem, a shared container for the read-only classes is possible; not needed now.
