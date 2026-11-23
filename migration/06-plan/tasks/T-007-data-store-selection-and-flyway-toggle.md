---
id: T-007
title: Data store selection and Flyway toggle
owner: software-developer
status: todo
wave: 2
parallel: false
depends_on: [T-006]
traces: [C-005, F-013]
---

# T-007: Data store selection and Flyway toggle

## Goal
The application chooses PostgreSQL or the in-memory fallback from `database.url`, exactly like .NET, and says which one it uses.

## Scope
- In scope:
  - `DataStoreConfiguration`: a pure selection rule (blank or null, or contains `InMemory`, case-sensitive, selects the fallback) and a `DataSource` bean: H2 in-memory `DefaultDb` in PostgreSQL mode, or a pooled PostgreSQL connection from the properties
  - Hibernate settings by store (`create-drop` for the fallback, `validate` for PostgreSQL) with the standard physical naming strategy and globally quoted identifiers; Flyway enabled only for PostgreSQL with `baseline-on-migrate` true and `baseline-version` 1
  - Startup log line at information level: `Using in-memory data store` or `Using PostgreSQL data store`, without URL or credentials
  - Dependencies added with justification: `spring-boot-starter-data-jpa`, H2 (runtime), PostgreSQL driver, Flyway core and the PostgreSQL Flyway module, and the Testcontainers modules for tests
- Out of scope:
  - Entities, repositories and migration scripts (T-008)

## Inputs
- `migration/04-architecture/adr/ADR-003-*.md`, `ADR-004-*.md`
- `migration/02-inventory/wu-001-aitoolkitnetapi.md` F-013

## Approach notes
- The selection rule is a small static function so it is covered by fast unit tests (CRAP counts only unit-phase coverage).
- Do not log the URL or the credentials.

## Definition of done
- [ ] Unit tests for the selection rule: null, blank, `InMemory`, `inmemory`, a PostgreSQL URL, a PostgreSQL URL that contains `InMemory`
- [ ] A context test with a blank URL starts on H2 and logs the in-memory line (log assertion)
- [ ] A Testcontainers test with a PostgreSQL URL starts the context, runs Flyway (no scripts yet) and logs the PostgreSQL line
- [ ] No credential or URL appears in any log line produced by the task (asserted)
- [ ] Dependencies added are listed with the reason for each
- [ ] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [ ] `./mvnw verify` is green (unit, slice and integration tests)
- [ ] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [ ] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [ ] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
