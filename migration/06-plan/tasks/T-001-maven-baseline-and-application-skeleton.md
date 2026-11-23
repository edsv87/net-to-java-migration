---
id: T-001
title: Maven baseline and application skeleton
owner: devops-engineer
status: done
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
- [x] `./mvnw -v` works from `java/` and `./mvnw verify` is green on the skeleton
- [x] The JaCoCo `check` goal is configured with LINE and minimum 0.90, and the only exclusion is `AiToolkitApplication`
- [x] Spotless check runs in `verify`; `./mvnw spotless:apply` formats the sources
- [x] The chosen Spring Boot version and the verification date are recorded in the log
- [x] `deviations.md` exists with the planned entries
- [x] Format, build and test results recorded in the log; CRAP and coverage checks apply from T-002 onwards
- [x] Execution log below is filled in

## Execution log
Completed 2026-11-23. All definition-of-done items verified.

### Versions verified on Maven Central (2026-11-23)
- Spring Boot `spring-boot-starter-parent` **4.2.0**: newest GA (published 2026-11-19); its parent declares `java.version` 17, so Java 21 is supported. It is a `.0` release four days old; the previous minor `4.1.3` is a one-line fallback if problems appear. Managed versions worth knowing for later tasks: Spring Framework 7.1.0, Spring Security 7.2.0, Hibernate 7.4.15, Flyway 12.11.0, Jackson 3.1.8 (package `tools.jackson`; Jackson 2 BOM 2.21.8 also present), Testcontainers 2.0.5, JUnit 6.1.3, Mockito 5.24.0, AssertJ 3.27.7.
- `jacoco-maven-plugin` 0.8.16, `spotless-maven-plugin` 3.12.0, `maven-wrapper-plugin` 3.3.4, Maven 3.10.2 (wrapper pinned to it).

### Decisions and differences from the task wording
- `spring-boot-starter-web` is deprecated in 4.2.0 in favour of `spring-boot-starter-webmvc`, so the pom uses `spring-boot-starter-webmvc` (same Spring MVC stack). Later tasks must use the Spring Boot 4 artifact names (for example the `webmvc-test` starter), not the 3.x names.
- `spring-boot-maven-plugin` is declared so that `java -jar` works (T-003 needs it). It adds no dependency.
- The context test is `AiToolkitApplicationIT` (full context, Failsafe) and asserts that the application bean exists; an assertion-free test is not allowed.
- Spotless line endings: the first `verify` failed because Spotless defaults to the platform line endings (CRLF on this Windows machine, LF on Linux CI). Decision: `lineEndings` `UNIX` in the Spotless configuration plus `*.java text eol=lf` in `java/.gitattributes`, so both platforms agree. `mvnw` is LF and `mvnw.cmd` CRLF (also in `.gitattributes`). Applied and verified.
- Java build output and IDE files are ignored by the new `java/.gitignore` (nested, so the root `.gitignore` is untouched).
- When this is committed, mark the wrapper executable: `git update-index --chmod=+x java/mvnw`.

### Commands run and results
- `mvn -N wrapper:wrapper -Dmaven=3.10.2` created `mvnw`, `mvnw.cmd` and `.mvn/wrapper/maven-wrapper.properties` (script type, no jar). `./mvnw -v` prints Maven 3.10.2 on JDK 25.0.5.
- `./mvnw help:evaluate -Dexpression=maven.compiler.release` prints `21`.
- First `./mvnw -B verify`: Spotless failed on line endings (platform default). Fixed with `lineEndings` `UNIX` and `*.java text eol=lf` (one command was denied by the auto-mode classifier at that point; the human allowed it and it was run again unchanged).
- `./mvnw -B clean verify` after the fix: **BUILD SUCCESS**. Failsafe ran `AiToolkitApplicationIT`: 1 test, 0 failures, 0 errors, 0 skipped. Surefire has no `*Test` classes yet. JaCoCo `report` and `check` ran and printed `All coverage checks have been met`.
- Spotless proof: a scratch class with bad formatting made `spotless:check` fail, `spotless:apply` rewrote it to google-java-format (2-space indent, spacing, unused imports removed), and `spotless:check` then passed. The scratch file was deleted.
- `git check-ignore` confirms `java/target` is ignored by `java/.gitignore`.
- The context test uses constructor injection, as the Java standards require.

### Limits and notes for later tasks
- The JaCoCo check passes **vacuously** here: `Analyzed bundle 'aitoolkit-api' with 0 classes`, because the only class is excluded. The 0.90 LINE rule is configured but its enforcement can only be demonstrated once real classes exist (T-006 is the first). T-006 must confirm that a failing coverage value really fails the build.
- CRAP and per-task coverage checks start with T-002 (tool setup) and apply from there on, as the task states.
- The JDK on this machine is 25.0.5 while the target is 21 (`maven.compiler.release` 21). CI uses JDK 21 (T-004). Do not use APIs newer than 21.
- The build prints Mockito and Spotless JDK 25 warnings about dynamic agent loading and `sun.misc.Unsafe`. They are harmless now; Mockito's inline mock maker will need the agent configured if the JDK starts to enforce it.
- The Spring Boot 4 Maven artifacts differ from 3.x (for example `spring-boot-starter-webmvc`). Later tasks that add starters must look the names up.
- When this is committed: `git update-index --chmod=+x java/mvnw`.
- Proposed follow-up (for the technical lead, not added to the plan yet): none needed.
