# ADR-003: Spring Data JPA on the existing PostgreSQL schema, Flyway baseline

- **Status:** accepted (approved by the human, 2026-11-20)
- **Date:** 2026-11-20
- **Related:** F-014, F-001 to F-004, Q-013, intake assumption 3, C-003

## Context
The .NET service stores packages in table `Packages` (created by an EF Core migration) with PascalCase quoted identifiers, an identity key, a unique index on `TrackingNumber`, and `timestamp with time zone`. Migrations are not applied by the application at startup. The Java service must be able to use an already existing database of this shape. `SampleEntities` is out of scope (Q-013: do not migrate).

## Options considered
1. **Reuse the existing schema as is (plain option):** map entities to the existing quoted identifiers, manage the schema with a baseline script.
2. New schema with snake_case names and a data migration.
3. Hibernate auto-generating the schema (`update`) in all environments.

## Decision
Option 1.
- Spring Data JPA with Hibernate and the PostgreSQL JDBC driver.
- Entity `PackageEntity` for table `Packages`. The class cannot be called `Package` because that clashes with `java.lang.Package`.
- Hibernate uses the standard physical naming strategy with identifiers quoted, so the exact names `Packages`, `TrackingNumber`, `ShipmentReference`, `OriginWarehouse`, `FinalDestination`, `CurrentStatus`, `CreatedAt`, `CreatedBy` and `Id` are used. `Id` is identity-generated, `CreatedAt` is an `Instant` mapped to `timestamp with time zone`.
- Flyway manages the schema. `V1` creates `Packages` and the unique index `IX_Packages_TrackingNumber` exactly as the EF migration does, and does not create `SampleEntities`. For an existing database the baseline-on-migrate option marks version 1 as applied, so the existing tables are left alone. The Flyway tool runs only against PostgreSQL (see ADR-004).
- With PostgreSQL, Hibernate validates the mapping against the schema at startup (`validate`); it never changes the schema.
- Services run each operation in a transaction: read-only for the three lookups, read-write for registration. Exceptions are mapped by the controller outside the transaction (ADR-008).

## Consequences
- No data migration and the same database can serve .NET and Java during a transition.
- The check-then-insert race in F-001 behaves as in .NET: the unique index rejects the second insert and the caller receives `500` (parity, quirk Q4).
- The existing `SampleEntities` table and `__EFMigrationsHistory` stay in an existing database untouched by the Java service.
- Option 2 rejected: it changes the data model without a requirement. Option 3 rejected: unsafe and not reproducible.
