---
id: T-006
title: Configuration properties and platform beans
owner: software-developer
status: todo
wave: 1
parallel: true
depends_on: [T-001]
traces: [C-005, F-012, F-016]
---

# T-006: Configuration properties and platform beans

## Goal
Typed, validated configuration and the injected clock and random source, so every later task reads settings the same way.

## Scope
- In scope:
  - `DatabaseProperties` (`database.url`, `database.username`, `database.password`), `AuthProperties` (`auth.authority`, `auth.audience`, `auth.issuer`, `auth.secret`, `auth.require-https-metadata` default true), `SecurityProperties` (`security.https-port` unset by default, `auth.local-anonymous-access` default false), `OpenApiProperties` (`openapi.enabled` default true)
  - A UTC `Clock` bean and a thread-safe `RandomGenerator` bean (ADR-014)
  - `application.yml` with the defaults and log levels mapped from the .NET sections (root `INFO`, web framework `WARN`) and `application-local.yml` for local runs; no secret values in any committed file
  - The `spring-boot-starter-validation` dependency if the properties use validation annotations
- Out of scope:
  - Using the properties (later tasks)
  - Data source and security wiring

## Inputs
- `migration/04-architecture/architecture.md` sections 4, 7 and C-005
- `migration/04-architecture/infrastructure.md` section 4 (setting names)
- ADR-004, ADR-005, ADR-012, ADR-014

## Approach notes
- Environment variable names follow Spring relaxed binding (`DATABASE_URL`, `AUTH_REQUIRE_HTTPS_METADATA`, `SECURITY_HTTPS_PORT`, ...) and must match `infrastructure.md` section 4.
- Keep the property classes as plain `@ConfigurationProperties` records or classes. No custom binding framework.

## Definition of done
- [ ] Binding tests (`ApplicationContextRunner`) cover defaults, YAML values, and environment variable names for every key in `infrastructure.md` section 4
- [ ] The clock is UTC and the random bean produces values in a requested range (unit tests)
- [ ] `application.yml` and `application-local.yml` contain no secret, token or credential
- [ ] Property names and defaults are listed in the log
- [ ] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [ ] `./mvnw verify` is green (unit, slice and integration tests)
- [ ] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [ ] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [ ] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
