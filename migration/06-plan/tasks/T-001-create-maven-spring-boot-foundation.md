---
id: T-001
title: Create Maven Spring Boot foundation
owner: software-developer
status: todo
wave: 0
parallel: false
depends_on: []
traces: [C-001, C-007, F-001, F-011]
---

# T-001: Create Maven Spring Boot foundation

## Goal
Create the Java project skeleton under `java` with Spring Boot, Maven, wrapper scripts and baseline quality tooling so later tasks can add production code and tests without revisiting project setup.

## Scope
- In scope:
  - Single-module Maven Spring Boot project under `java`.
  - Java 21 compiler configuration and Maven wrapper.
  - Baseline package `com.aitoolkitnetapi`.
  - Dependencies needed by approved architecture: Spring Web MVC, validation, security, OAuth2 resource server/JWT, actuator, Spring Data JPA, PostgreSQL driver, Flyway, test dependencies, Testcontainers support.
  - Surefire/Failsafe split, JaCoCo `LINE` coverage check at 0.90, Spotless/google-java-format, and CRAP tool wiring reference/script if needed by repository convention.
  - A minimal context-load test that proves the skeleton builds.
- Out of scope:
  - Feature endpoints, persistence schema, Docker, Terraform and Azure pipelines.

## Inputs
`migration/config.json`, `migration/04-architecture/architecture.md`, ADR-001, ADR-005, `migration/05-test-strategy/test-strategy.md`, `migration-07-implement-task/references/maven-baseline.md`.

## Approach notes
Use the Spring Boot BOM/parent for dependency management and current stable plugin versions at implementation time. Do not copy source `.NET` files. Keep one module unless a later approved architecture change says otherwise. The JaCoCo exclusion list is empty because Stage 05 approved no exclusions.

## Definition of done
- [ ] `java\pom.xml`, Maven wrapper and baseline `src/main` / `src/test` layout exist.
- [ ] Maven builds with Java 21 and a minimal Spring Boot context test.
- [ ] Surefire runs `*Test`; Failsafe is configured for `*IT`/`*ParityIT`.
- [ ] JaCoCo check enforces line coverage >= 90% with no exclusions.
- [ ] Spotless/google-java-format is configured and clean.
- [ ] CRAP quality command/reference is documented for later tasks.
- [ ] Behavioural scope remains foundation-only; no feature behaviour is added.
- [ ] Formatter check passes.
- [ ] Build and all tests pass.
- [ ] CRAP check on changed files passes or is documented as not applicable until production methods exist.
- [ ] Coverage of touched code meets the project minimum.
- [ ] Task log below is filled in.

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
