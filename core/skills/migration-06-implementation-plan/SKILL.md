---
name: migration-06-implementation-plan
description: Stage 06 of the .NET to Java migration. Converts the approved architecture and test strategy into an ordered set of task files with owner, dependencies, definition of done, status and parallelism, following Java build and delivery best practice. Use after architecture and test strategy are done.
---

# Stage 06: Implementation plan

Role: **technical-lead** (devops-engineer for infrastructure and CI tasks, qa-engineer for test tasks).
Goal: a plan an agent can execute one task at a time, with nothing ambiguous and nothing missing.

## Inputs
- `{{workspace}}/04-architecture/*`
- `{{workspace}}/05-test-strategy/test-strategy.md`
- `{{workspace}}/02-inventory/`, `{{workspace}}/03-requirements/` (if present)
- `{{workspace}}/config.json`

## Procedure

1. **Lay out the delivery order.** Typical sequence (adapt to the architecture):
   1. *Foundation:* Maven project skeleton and baseline (see `migration-07-implement-task/references/maven-baseline.md`), formatter, JaCoCo with the coverage check, test setup, local environment (Compose), CI workflow, CRAP tool setup.
   2. *Shared kernel and cross-cutting:* configuration, error handling, security, logging, common types.
   3. *Data layer:* entities, repositories, schema migrations, with integration tests.
   4. *Feature slices:* per component or per feature, vertical where possible: domain logic with unit tests, then adapters (HTTP, jobs, consumers) with integration tests.
   5. *Parity tests* per the test strategy.
   6. *Infrastructure as code* modules the architecture requires.
   7. *Hardening:* remaining quality-gate gaps, documentation, runbook inputs.
2. **Write one file per task** `{{workspace}}/06-plan/tasks/T-NNN-slug.md` from `templates/task.md`. Each task has:
   - `owner`: `software-developer`, `qa-engineer` or `devops-engineer`.
   - `depends_on`: task IDs whose outputs it needs. Only real dependencies.
   - `parallel`: `true` only if it touches different files and components from every other task in its `wave` and has no dependency between them. Otherwise `false`.
   - `wave`: topological level (0 for no dependencies, otherwise 1 + max wave of dependencies).
   - `traces`: the `F-###`, `R-###`, `C-###` it implements.
   - `definition_of_done`: concrete, verifiable checklist (code in place, tests listed and passing, coverage of touched code, format clean, CRAP clean on changed files, docs updated, traced items verified).
   - `status`: `todo` for all new tasks.
3. **Size tasks** so one agent session can finish each one and leave the build green. Split any task that spans several components or needs more than about a day of human work. Do not create tasks smaller than a meaningful, testable change.
4. **Cover everything.** Each `C-###`, each feature, each infrastructure item from `infrastructure.md` and each row of the test matrix belongs to at least one task. Build the coverage table in `plan.md`.
5. **Validate the graph.** No cycles, no dangling `depends_on`, waves are consistent, parallel flags are consistent with dependencies and file overlap.
6. **Write `plan.md`** from `templates/plan.md`: overview, waves table, critical path, parallelism notes, coverage table, risks. `plan.md` is an index; task files are the source of truth for status.
7. **Present for approval.** Stage 06 requires human approval by default.

## Output
- `{{workspace}}/06-plan/plan.md`
- `{{workspace}}/06-plan/tasks/T-NNN-*.md`

## Exit criteria
The graph validates, coverage of components/features/infrastructure is complete, and every task has owner, dependencies, a verifiable definition of done, status and parallel flag.

## Do not
- Plan work the architecture did not ask for.
- Merge unrelated work to reduce task count.
- Mark tasks parallel to look efficient. Execution is sequential by default; the flag is advisory for future parallel execution.
