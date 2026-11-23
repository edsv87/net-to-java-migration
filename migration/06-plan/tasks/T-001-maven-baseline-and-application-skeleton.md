---
id: T-001
title: Maven baseline and application skeleton
owner: devops-engineer
status: todo
wave: 0
parallel: true
depends_on: []
traces: [C-005, I-12]
---

# T-001: Maven baseline and application skeleton

## Goal
A Maven project in `java/` that builds, formats, tests and enforces the 90% coverage floor, with an empty Spring Boot application that starts.

## Scope
- In scope:
  - `java/pom.xml` with groupId `com.example.aitoolkit`, artifactId `aitoolkit-api`, jar packaging, `maven.compiler.release` 21, the Spring Boot BOM or parent at the newest stable release that supports Java 21 (verified on Maven Central; version and date recorded in the log)
  - Maven wrapper (`mvnw`, `mvnw.cmd`, `.mvn/`) checked in
  - Dependencies limited to `spring-boot-starter-web` and `spring-boot-starter-test`; later tasks add their own
  - Surefire (runs `*Test`), Failsafe (runs `*IT`), JaCoCo (`prepare-agent`, `report`, `check` rule: LINE, COVEREDRATIO, minimum 0.90), Spotless with google-java-format and `removeUnusedImports`, bound to `verify`
  - `AiToolkitApplication` main class in `com.example.aitoolkit` (excluded from the JaCoCo check) and one context-load test
  - Repository `.gitignore` entries for Java build output (`java/target/` and IDE files)
  - `migration/07-implementation/deviations.md` created with the table header (ID, feature, .NET behaviour, Java behaviour, reason, approver) and the approved differences D-1 to D-6 and architecture section 9 items 1 to 7 listed as planned
- Out of scope:
  - Any application feature, security, persistence or Docker work

## Inputs
- `migration/04-architecture/adr/ADR-002-*.md`
- `.claude/skills/migration-07-implement-task/references/maven-baseline.md`
- `migration/config.json` (`quality.*`)
- `migration/04-architecture/architecture.md` sections 4 and 9

## Approach notes
- The local JDK may be newer than 21; use `maven.compiler.release` 21 and do not use newer APIs. CI uses JDK 21.
- Do not set `argLine` in Surefire or Failsafe without `@{argLine}`, or JaCoCo and crap4java lose their agent.
- The JaCoCo minimum must equal `quality.coverage.minimum` in `migration/config.json`.

## Definition of done
- [ ] `./mvnw -v` works from `java/` and `./mvnw verify` is green on the skeleton
- [ ] The JaCoCo `check` goal is configured with LINE and minimum 0.90, and the only exclusion is `AiToolkitApplication`
- [ ] Spotless check runs in `verify`; `./mvnw spotless:apply` formats the sources
- [ ] The chosen Spring Boot version and the verification date are recorded in the log
- [ ] `deviations.md` exists with the planned entries
- [ ] Format, build and test results recorded in the log; CRAP and coverage checks apply from T-002 onwards
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
