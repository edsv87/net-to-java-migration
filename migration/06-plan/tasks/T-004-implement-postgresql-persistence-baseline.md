---
id: T-004
title: Implement PostgreSQL persistence baseline
owner: software-developer
status: todo
wave: 2
parallel: false
depends_on: [T-001, T-002]
traces: [C-004, F-001, F-006, F-007, F-008, F-009, F-010]
---

# T-004: Implement PostgreSQL persistence baseline

## Goal
Create relational entities, repositories and Flyway migrations that preserve the source EF Core/PostgreSQL schema and repository behaviours.

## Scope
- In scope:
  - JPA entities for package and sample data.
  - Spring Data repositories/queries for sample CRUD and package create/get/list/track operations.
  - Flyway initial migration for `packages` and `sample_entities` tables, required/max-length constraints, unique tracking-number index and sample-name index.
  - Transaction boundaries required for persistence operations.
  - Testcontainers PostgreSQL integration tests for schema, constraints, unique tracking number, exact lookup, newest-first ordering and skip/take.
- Out of scope:
  - HTTP controllers and package business service rules.

## Inputs
ADR-002; `migration/04-architecture/architecture.md` data design; Stage 02 F-006 through F-010; `source\AiToolkitNetApi\Data\ApplicationDbContext.cs`; `source\AiToolkitNetApi\Migrations\*.cs`; `source\AiToolkitNetApi\Models\Package.cs`; `source\AiToolkitNetApi\Models\SampleEntity.cs`; `source\AiToolkitNetApi\Repositories\*.cs`.

## Approach notes
Use PostgreSQL/Testcontainers for parity-relevant persistence tests. Do not rely on Hibernate schema auto-generation as the migration mechanism. Preserve source table/field semantics and ordering; do not add soft delete, ownership filters or extra validation.

## Definition of done
- [ ] Entities, repositories and Flyway migrations are implemented under `com.aitoolkitnetapi.persistence`.
- [ ] Database schema includes all fields, lengths, required constraints and indexes from the source.
- [ ] Repository tests verify unique tracking number, tracking lookup, id lookup, newest-first order and skip/take behaviour.
- [ ] Sample repository operations support the API behaviours required by F-006/F-007.
- [ ] Integration tests use Testcontainers PostgreSQL and synthetic data.
- [ ] Behaviour matches the .NET source; deviations, if any, are logged and approved.
- [ ] Formatter check passes.
- [ ] Build and all tests pass.
- [ ] CRAP check on changed files passes.
- [ ] Coverage of touched code meets the project minimum.
- [ ] Task log below is filled in.

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
