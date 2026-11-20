---
name: migration-09-quality-gate
description: Stage 09 of the .NET to Java migration. Runs the full build, enforces the JaCoCo coverage minimum and runs the crap4java CRAP check, analyses failures and raises remediation tasks. Use per task on changed files and once for the whole project before handover.
---

# Stage 09: Quality gate (coverage and CRAP)

Role: **qa-engineer** (software-developer fixes findings).
Goal: prove the build is green, coverage meets the floor, and no method is both complex and under-tested.

Scope is `task` when called from stage 07 (changed files) and `project` for the final gate.

## Thresholds
From `{{workspace}}/config.json`: `quality.coverage.minimum` (default 0.90 line coverage) and `quality.crap.threshold` (default 8.0, fixed in crap4java: exit code 2 means a method exceeded it).

## Procedure

1. **Ensure the CRAP tool exists.** If the jar at `quality.crap.jar` is missing, build it once (see `references/crap4java.md`). Treat failure to build it as `blocked` and report it; do not skip the check.
2. **Run the build with coverage.** From `paths.javaTarget`: `mvn verify`. This runs unit and integration tests, JaCoCo report and the JaCoCo `check` rule. A failing `check` means coverage is below the minimum.
3. **Run CRAP.**
   - Task scope: `java -jar <jar> --changed`.
   - Project scope: `java -jar <jar>` (analyses everything under `src/`).
   - It runs its own Maven/JaCoCo execution, deletes `target/site/jacoco` and `target/jacoco.exec`, and runs the unit tests. Run it after `mvn verify`, not in parallel, and do not rely on the earlier JaCoCo report afterwards.
4. **Read the results.** Exit code 0: pass. Exit code 2: methods above the threshold are listed, highest CRAP first. Methods with `N/A` had no coverage data: investigate whether they are untested or excluded.
5. **Analyse failures.** For each finding determine cause:
   - **Low coverage on complex code:** add meaningful unit tests for uncovered branches. This is the first remedy.
   - **High complexity:** simplify the method (extract cohesive methods, guard clauses, replace nested conditions) only after tests protect the behaviour.
   - **Coverage only from integration tests:** CRAP sees unit-test coverage only. Add unit tests for the logic, or move the logic into a unit-testable class.
   - **Coverage below floor overall:** list the lowest-covered classes and the behaviours they hold; add tests there first.
6. **Remediate or raise tasks.**
   - Task scope: fix now, within the task, then re-run.
   - Project scope: create remediation tasks `T-NNN` in `{{workspace}}/06-plan/tasks/` (owner, definition of done, trace to the failing class), add them to `plan.md`, set stage 07 back to `in-progress`, and stop. Re-run 08 and 09 after they are done.
7. **Report.** At project scope write `{{workspace}}/09-quality-gate/quality-report.md` from `templates/quality-report.md`: results, numbers, findings, remediation, approved exceptions. At task scope add one line to the task's execution log.
8. **State.** Set stage 09 `done` only when the project-scope build, coverage check and CRAP check pass.

## Exit criteria
`mvn verify` green, coverage ≥ minimum, `crap4java` exit code 0.

## Do not
- Lower thresholds, widen exclusions, disable tests or skip the tool. See the `quality-gates` guardrail. Exceptions need a human decision and an entry in the report.
