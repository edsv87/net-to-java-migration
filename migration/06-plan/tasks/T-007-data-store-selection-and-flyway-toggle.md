---
id: T-007
title: Data store selection and Flyway toggle
owner: software-developer
status: done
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
- [x] Unit tests for the selection rule: null, blank, `InMemory`, `inmemory`, a PostgreSQL URL, a PostgreSQL URL that contains `InMemory`
- [x] A context test with a blank URL starts on H2 and logs the in-memory line (log assertion)
- [x] A Testcontainers test with a PostgreSQL URL starts the context, runs Flyway (no scripts yet) and logs the PostgreSQL line
- [x] No credential or URL appears in any log line produced by the task (asserted)
- [x] Dependencies added are listed with the reason for each
- [x] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [x] `./mvnw verify` is green (unit, slice and integration tests)
- [x] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [x] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [x] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [x] Execution log below is filled in

## Execution log
Completed 2026-11-23. All definition-of-done items verified.

### Delivered (`java/`)
- `config/DataStoreConfiguration` (24 lines, 100% covered):
  - `usesInMemoryStore(url)`: `url == null || url.isEmpty() || url.contains("InMemory")`, case-sensitive. This is the .NET rule `IsNullOrEmpty || Contains("InMemory")`. The task text said "blank"; behaviour preservation wins: a value of only spaces is **not** empty in .NET and selects PostgreSQL, so it does here (tested).
  - `dataSource`: a pooled Hikari data source built with Spring Boot's `DataSourceBuilder`: H2 `jdbc:h2:mem:DefaultDb;DB_CLOSE_DELAY=-1;MODE=PostgreSQL` (user `sa`) for the fallback, otherwise the configured URL, user and password. Logs `Using in-memory data store` or `Using PostgreSQL data store` at INFO, with no URL or credentials.
  - `hibernateProperties` (`HibernatePropertiesCustomizer`): `hibernate.hbm2ddl.auto` is `create-drop` for the fallback and `validate` for PostgreSQL; always `hibernate.globally_quoted_identifiers=true` and `PhysicalNamingStrategyStandardImpl`, so the existing PascalCase quoted names are used exactly (ADR-003).
  - `flywayMigrationStrategy` (`FlywayMigrationStrategy`): migrates only when the store is not the fallback.
- `application.yml`: `spring.flyway.baseline-on-migrate: true`, `baseline-version: 1` (ADR-003), and `spring.jpa.open-in-view: false` (no lazy loading in the web layer; it also removes Spring's startup warning). Not in the task list; added because JPA is now on the classpath.
- `AiToolkitApplicationIT` now sets `database.url=InMemory` (T-006 note: the default URL is local PostgreSQL).
- Tests: `DataStoreConfigurationTest` (16 unit tests), `DataStoreInMemoryIT` (3), `DataStorePostgresIT` (3, real PostgreSQL 16.16 in a Testcontainers container).

### Dependencies added, with the reason (all versions come from the Spring Boot BOM)
| Dependency | Scope | Reason |
|---|---|---|
| `spring-boot-starter-data-jpa` | compile | Spring Data JPA and Hibernate (ADR-003) |
| `spring-boot-starter-flyway` | compile | Flyway auto-configuration. In Spring Boot 4 the auto-configuration moved out of `flyway-core` into this starter |
| `org.flywaydb:flyway-database-postgresql` | runtime | PostgreSQL support module that Flyway 10 and later needs |
| `org.postgresql:postgresql` | runtime | JDBC driver |
| `com.h2database:h2` | runtime | the in-memory fallback store; it must be in the shipped artifact (ADR-004) |
| `org.testcontainers:testcontainers-postgresql`, `testcontainers-junit-jupiter` | test | integration tests on a real PostgreSQL. Testcontainers 2 renamed the modules; the 1.x names `postgresql` and `junit-jupiter` do not exist at 2.0.5 |

### Spring Boot 4 facts verified (for later tasks)
- `org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy`, `org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer`, `org.springframework.boot.jdbc.DataSourceBuilder`.
- Testcontainers 2: `org.testcontainers.postgresql.PostgreSQLContainer` (non-generic class), `org.testcontainers.junit.jupiter.Container` and `Testcontainers`.
- A missing `db/migration` location does not fail Flyway: with no scripts `flyway.info().all()` is empty.
- Testcontainers works with the Docker (Rancher Desktop) on this machine; the first run pulled nothing new because `postgres:16.16-alpine` was cached from T-003.

### Problem found and fixed on the way
`DataStoreInMemoryIT` first used `database.url=InMemory`, the same properties as `AiToolkitApplicationIT`, so Spring's test framework reused the cached context and the startup log line was written before this class started capturing output (failure of `logsTheStoreInUseWithoutItsAddress`). The class now uses a blank URL (`database.url=`), as the task text asked, which also gives it its own context and tests the blank path in a real context. Lesson for later ITs: log assertions in `@SpringBootTest` classes need a context that is not shared.

### Verification
| Check | Result |
|---|---|
| `./mvnw -B spotless:apply`, then `verify` | BUILD SUCCESS, Spotless clean (15 files) |
| tests | 28 unit tests (Surefire) and 7 integration tests (Failsafe), 0 failures |
| line coverage | 33 of 33 = 100% (7 classes); the JaCoCo check is met |
| `scripts/crap.sh --changed` | exit 0, no `N/A`: `usesInMemoryStore` CC 3, 100%, CRAP 3.0; `dataSource`, `hibernateProperties`, `flywayMigrationStrategy` CC 2, 100%, CRAP 2.0 each |
| selection rule | null, empty, `InMemory`, `Host=localhost;Database=InMemory`, a PostgreSQL URL containing `InMemory` select the fallback; spaces only, `inmemory` and a normal PostgreSQL URL select PostgreSQL |
| log lines | exactly one INFO line per store, asserted to contain no `jdbc:`, host, user, password or `DefaultDb`, in the unit tests (with a log appender) and in both integration tests (captured console output filtered to this class) |
| PostgreSQL IT | product `PostgreSQL`, major version 16, Flyway bean present with no migrations, log line present |
| in-memory IT | product `H2` with `DefaultDb` in the URL, no `flyway_schema_history` table (Flyway skipped), log line present |

### Not covered here
- Hibernate `validate` against the real schema: there is no entity and no schema script yet. T-008 adds both and T-009 checks the existing-schema case.
- The H2 unique index behaviour (DEV-02) arrives with the entity in T-008.

### Deviations register
DEV-01 (JDBC settings instead of an Npgsql string) and DEV-07 (startup log line) are now `implemented`. The log line is an approved addition (ADR-004).
