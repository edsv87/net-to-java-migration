---
id: T-002
title: crap4java setup
owner: devops-engineer
status: done
wave: 1
parallel: true
depends_on: [T-001]
traces: [I-12]
---

# T-002: crap4java setup

## Goal
A reproducible way to build and run the CRAP tool locally and in CI.

## Scope
- In scope:
  - `scripts/setup-crap4java.sh`: clones `https://github.com/unclebob/crap4java` at a pinned commit into `tools/crap4java` and builds it with `mvn -DskipTests package`; idempotent
  - `tools/crap4java/` added to `.gitignore`
  - Verify the tool: `--help` works, a full run and a `--changed` run on the skeleton finish with the expected exit code
  - Record the exit-code behaviour for a project with no methods and the pinned commit
- Out of scope:
  - Running CRAP in CI (T-004)
  - Changing the threshold (it is fixed at 8.0 in the tool)

## Inputs
- `.claude/skills/migration-09-quality-gate/references/crap4java.md`
- `migration/config.json` (`quality.crap`)

## Approach notes
- The tool runs the unit tests itself with its own JaCoCo version, so it must be run after `./mvnw verify`, not in parallel.
- `--changed` semantics are not documented; verify what it selects in a git working tree and write the finding in the log.

## Definition of done
- [x] The setup script builds the jar at the path in `quality.crap.jar` on a clean checkout
- [x] `java -jar <jar> --help` prints usage
- [x] A CRAP run in `java/` completes and its exit code on the skeleton is recorded
- [x] The pinned commit and the observed behaviour of `--changed` are recorded in the log
- [x] `tools/crap4java/` is ignored by git
- [x] Execution log below is filled in

## Execution log
Completed 2026-11-23. All definition-of-done items verified.

### Delivered
- `scripts/setup-crap4java.sh`: clones `https://github.com/unclebob/crap4java`, checks out the pinned commit `69b561209f130ece728f19b0001e90df5a117c3a` (the repository has no tags), builds with `mvn -q -B -DskipTests package`, fails if `tools/crap4java/target/crap4java-0.1.0-SNAPSHOT.jar` (the path in `quality.crap.jar`) is missing. A second run returns at once without cloning or building. Needs `git`, `java` and `mvn` on the PATH.
- `scripts/crap.sh` (new, not in the original scope; see findings 1 and 2): the way to run the tool. `scripts/crap.sh` analyses all of `java/src`; `scripts/crap.sh --changed` analyses uncommitted and untracked Java files under `java/src`; `scripts/crap.sh <file...>` analyses given files. It prints `No changed Java files under java/src.` when there is nothing to check, and a `WARNING` when any method has no coverage data. Exit code 2 still means a method is above 8.0.
- Root `.gitattributes` with `*.sh text eol=lf`; `tools/crap4java/` is ignored (`.gitignore:197`).

### Findings about crap4java at the pinned commit
1. **It cannot start Maven on Windows.** `ProcessCommandExecutor` runs the literal command `mvn` through `ProcessBuilder`. On Windows the launcher is `mvn.cmd`, so the run fails with `Cannot run program "mvn" ... CreateProcess error=2` and exit 1. `scripts/crap.sh` therefore runs the tool inside the container `maven:3.9.16-eclipse-temurin-21` on Windows (repository mounted at `/repo`, Maven cache in the named volume `aitoolkit-crap4java-m2`) and natively on Linux and macOS (needs `mvn` on the PATH). The container uses JDK 21, the project's target. The first run pulls the image and downloads the dependencies; later runs reuse them.
2. **Its `--changed` finds nothing when the project is in a subdirectory.** It runs `git status --porcelain` (paths relative to the git root, here `java/src/...`) and resolves them against the project directory. Verified: with an untracked new class under `java/src`, `--changed` printed `No Java files to analyze.` and exited 0. A gate built on it would pass without checking anything. `scripts/crap.sh --changed` builds the file list itself (paths relative to `java/`, deleted files skipped) and passes the files as arguments.
3. **Methods without coverage data are `N/A` and never fail the tool.** With no unit tests there is no JaCoCo report (`Warning: JaCoCo XML not found ... Coverage will be N/A`) and the run exits 0. Once unit tests exist, a class with data but no executed code shows a number. `N/A` is therefore not a pass; the wrapper warns, and the gate review must treat `N/A` rows in production code as a failure to investigate.
4. It also analyses test classes under `src/test`. Integration tests (`*IT`) are not run by `mvn test`, so their methods show `N/A`; that is expected and not a defect.
5. It runs the system Maven from the PATH (not the Maven wrapper) with its own fixed JaCoCo 0.8.12, deletes `target/site/jacoco` and `target/jacoco.exec` on every run and runs the unit tests. Run it after `./mvnw verify`, never in parallel with a build.
6. Exit codes seen: 0 (done, including `N/A` rows and nothing to analyse), 1 (tool failure such as the missing `mvn`); 2 is documented for a method above the threshold.

### Commands and results
| Check | Result |
|---|---|
| `./scripts/setup-crap4java.sh` on a clean state | exit 0, jar of 35,908 bytes at the configured path |
| same script again | returns at once, same pinned commit |
| `java -jar tools/crap4java/target/crap4java-0.1.0-SNAPSHOT.jar --help` | prints usage, exit 0 |
| native `java -jar ...` from `java/` on Windows | exit 1, `Cannot run program "mvn"` (finding 1) |
| native `--changed` with an untracked new class | `No Java files to analyze.`, exit 0 (finding 2) |
| `scripts/crap.sh --changed` with an untracked new class | file detected and analysed: `add`, CC 1, `N/A`, exit 0, warning printed |
| `scripts/crap.sh --changed` with a modified tracked file plus the untracked class | both files detected and analysed, exit 0 |
| `scripts/crap.sh --changed` with a clean tree | `No changed Java files under java/src.`, exit 0 |
| `scripts/crap.sh` (full run) on the skeleton | `main` and the context test method listed with `N/A`, warning printed, **exit 0** |
| `./mvnw -q -B verify` after all this | exit 0 (the Java project is unchanged) |

Scratch files used for the tests were removed and the tracked file was restored from a copy; `git status` showed no change under `java/`.

### Permissions during this task
The auto-mode classifier denied three commands without a reason (running the setup script, then the built jar). The human added allow rules for `./mvnw *`, `./scripts/setup-crap4java.sh` and `java -jar tools/crap4java/... *`, then left auto mode so commands prompt instead. `scripts/crap.sh` is a new command: add `Bash(./scripts/crap.sh *)` if prompts should be avoided.

### Notes for later tasks
- The definition-of-done command for every Java task is `scripts/crap.sh --changed` (the DoD lines were updated in all task files; this is a command rename, not a scope change). Run `./mvnw verify` first, then the wrapper.
- T-004 (CI) runs on Linux, where the wrapper uses the native path: it needs `scripts/setup-crap4java.sh` and Maven on the PATH (preinstalled on GitHub-hosted runners).
- Review `N/A` rows in production code before calling a task done (finding 3). This starts to matter with T-006, the first task with unit tests.
- When committing: `git update-index --chmod=+x scripts/setup-crap4java.sh scripts/crap.sh`.

### Defects found later in the wrapper (2026-11-23, while running T-006)
- The test JVM crashed with two JaCoCo agents once unit tests existed (the project's and crap4java's). Fixed in `scripts/crap.sh` (`MAVEN_ARGS=-Dcrap.run=true`) and in the pom (`crap.run`); details in the T-006 log.
- The wrapper now analyses production code only (`src/main/java`), because test classes always show `N/A`. This supersedes finding 4 above.
