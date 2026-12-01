---
id: T-001
title: Create Maven Spring Boot foundation
owner: software-developer
status: done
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
- [x] `java\pom.xml`, Maven wrapper and baseline `src/main` / `src/test` layout exist.
- [x] Maven compiles for Java 21 and a minimal Spring Boot context test passes.
- [x] Surefire runs `*Test`; Failsafe is configured for `*IT`/`*ParityIT`.
- [x] JaCoCo check enforces line coverage >= 90% with no exclusions.
- [x] Spotless/google-java-format is configured and clean.
- [x] CRAP quality command/reference is documented for later tasks.
- [x] Behavioural scope remains foundation-only; no feature behaviour is added.
- [x] Formatter check passes.
- [x] Build and all tests pass.
- [x] CRAP assessment for this foundation task is documented below.
- [x] Coverage of touched code meets the project minimum.
- [x] Task log below is filled in.

## Execution log
- Created a single-module Spring Boot 4.2.0 Maven project targeting Java 21, including the approved web, validation, security/JWT, Actuator, JPA, PostgreSQL, Flyway, test, and Testcontainers dependencies.
- Added the `com.aitoolkitnetapi` application entry point, Maven Wrapper 3.10.0, Surefire/Failsafe test selection, JaCoCo line coverage enforcement at 90% without exclusions, and Spotless with google-java-format. Added Maven build-output ignore and documented the CRAP4Java command/reference in `java/README.md`.
- Added context-load coverage; its test properties exclude database and Flyway auto-configuration because persistence wiring is outside T-001.
- Validation:
  - `mvn -f java\pom.xml spotless:apply` — passed.
  - `mvn -f java\pom.xml spotless:check` — passed.
  - `.\mvnw.cmd -version` — Maven Wrapper starts Maven 3.10.0.
  - `.\mvnw.cmd verify` (from `java`) — passed; 2 tests, no failures or skips; Failsafe configured and no integration tests exist yet.
  - JaCoCo line coverage — 3/3 lines (100%); check passed. The class file is Java 21 bytecode (major version 65). Tests ran on the installed JDK 25 because JDK 21 is not installed.
  - CRAP4Java's configured jar is not present. This task adds no production logic beyond the covered bootstrap method (cyclomatic complexity 1; formula score 1.0); the command and reference are documented for tasks that add production logic.
- No feature behavior or deviations were introduced.
