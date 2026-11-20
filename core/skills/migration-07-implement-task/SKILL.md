---
name: migration-07-implement-task
description: Stage 07 of the .NET to Java migration. Executes exactly one planned task end to end (code, unit and integration tests, or infrastructure as code), runs format and scoped quality checks, verifies the definition of done and updates status. Use to implement the next ready task from the plan.
---

# Stage 07: Implement one task

Role: the task's `owner` (**software-developer**, **qa-engineer** or **devops-engineer**).
Goal: finish one task completely and leave the project green. Run this skill once per task.

## Inputs
- A task file in `{{workspace}}/06-plan/tasks/`
- The architecture, test strategy and traced feature/requirement entries it cites
- The .NET source for the traced features (read-only)
- `{{workspace}}/config.json`

## 1. Select the task
- Choose the lowest-numbered task with `status: todo` whose `depends_on` tasks are all `done`. In sequential mode never start a second task while one is `in-progress`.
- If none is ready but tasks remain, report the blocker and stop.
- Set the task `in-progress` (task file and `plan.md` index), and set stage 07 `in-progress` in `state.json`.

## 2. Understand before changing
- Read the task, then every artifact it traces to: feature entries (`F-###`), requirements, the component (`C-###`), relevant ADRs, test-matrix rows.
- Read the .NET code for those features completely. Note every business rule and error path.
- Check the existing Java code for what already exists. Reuse it; do not duplicate.

## 3. Implement
**software-developer**
- Apply Java standards, engineering principles and the no-over-engineering guardrail.
- Work in small steps: test, code, run. Prefer writing the unit test first for business rules.
- Port logic faithfully (see `dotnet-java-mapping` pitfalls). Do not improve behaviour.
- Add integration tests for boundaries the task touches (`*IT`).

**qa-engineer**
- Implement the parity, integration or ported tests the task names, per the test strategy. Tests assert behaviour from the .NET source or recorded reference data.
- If a test fails because of an implementation defect, do not weaken the test. Record the defect and create a fix task (or a note for the owner), and continue only if the task allows.

**devops-engineer**
- Implement IaC, Dockerfile, Compose, CI or Maven baseline as scoped. Follow `iac-standards`. Validate with the tool's check commands. Do not apply to real environments.
- For the Maven baseline use `references/maven-baseline.md`.

## 4. Verify
Run from the Java project directory (`paths.javaTarget`):
1. **Format** (stage 08, task scope): `mvn spotless:apply` (and `terraform fmt` for IaC), then `mvn spotless:check`.
2. **Build and tests:** `mvn verify`. All tests pass.
3. **Quality gate, task scope** (stage 09): CRAP on changed files, and the JaCoCo check results for touched code. See the `migration-09-quality-gate` skill.
4. Fix failures at their cause. Do not bypass (quality-gates guardrail).

## 5. Close the task
- Walk the definition of done item by item. Tick an item only when you verified it. If an item cannot be met, leave the task `blocked`, explain why, and stop for a decision.
- Fill in the task's *Execution log*: what was done, decisions, deviations (also add them to `{{workspace}}/07-implementation/deviations.md`), commands run, results.
- Set `status: done` in the task file and the plan index. Create new task proposals for any discovered work and list them for the technical-lead.
- Commit the change if the human asked for commits. One commit per task, message `T-NNN: title`.
- If all tasks are `done`, set stage 07 `done` in `state.json`.

## Do not
- Touch anything outside the task scope.
- Change the architecture. If it does not fit reality, stop, record why and escalate to the solutions-architect and human.
- Mark done on a red build, a skipped check or an unchecked box.
