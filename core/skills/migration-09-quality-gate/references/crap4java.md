# crap4java

Source: https://github.com/unclebob/crap4java

CRAP combines cyclomatic complexity and test coverage per method:

```
CRAP = CC^2 * (1 - coverage)^3 + CC
```

A fully covered method scores its own complexity. An uncovered method of complexity 4 scores 20.

## Prerequisites
- Maven project (the tool shells out to `mvn`; Gradle is not documented).
- Java runtime to run the jar.
- Tests that run in the `test` phase.
- The tool invokes `org.jacoco:jacoco-maven-plugin:0.8.12` itself; the project's own JaCoCo configuration is not required for CRAP but is used by the build gate.

## Build once
From a directory outside the migrated project, for example `tools/crap4java` (path in `config.json` `quality.crap.jar`):

```
git clone https://github.com/unclebob/crap4java tools/crap4java
cd tools/crap4java
mvn -DskipTests package
```

This produces `target/crap4java-0.1.0-SNAPSHOT.jar`.

## Run
From the root of the Java project:

```
java -jar <path-to>/crap4java-0.1.0-SNAPSHOT.jar                 # all files under src/
java -jar <path-to>/crap4java-0.1.0-SNAPSHOT.jar --changed       # changed files only
java -jar <path-to>/crap4java-0.1.0-SNAPSHOT.jar path/to/File.java
java -jar <path-to>/crap4java-0.1.0-SNAPSHOT.jar module-a module-b
```

Each run deletes `target/site/jacoco/` and `target/jacoco.exec`, runs

```
mvn -q org.jacoco:jacoco-maven-plugin:0.8.12:prepare-agent test org.jacoco:jacoco-maven-plugin:0.8.12:report
```

and reads `target/site/jacoco/jacoco.xml`. Your test suite therefore runs on every invocation.

## Exit codes
| Code | Meaning |
|---|---|
| 0 | success, threshold respected |
| 1 | invalid CLI usage |
| 2 | a method exceeded the CRAP threshold (8.0) |

Output is sorted by CRAP descending. Methods without coverage data show `N/A` at the bottom.

## Caveats
- Only `test`-phase tests count. Integration tests run by Failsafe in `verify` do not.
- If the pom sets `argLine` for Surefire, it must include `@{argLine}`, otherwise the agent is dropped and coverage reads as `N/A`.
- The page does not document `--changed` semantics beyond "changed Java files under src/" (assume uncommitted or modified files in git). Use explicit file arguments if in doubt.
- The threshold (8.0) is not documented as configurable.
