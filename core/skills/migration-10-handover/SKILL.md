---
name: migration-10-handover
description: Stage 10 of the .NET to Java migration. Produces the parity report (every feature, its tests and status), the deviations summary and the runbook for building, running and deploying the Java application. Use after the project-scope quality gate passes.
---

# Stage 10: Parity report and handover

Role: **technical-lead** (qa-engineer for parity evidence, solutions-architect for the final architecture check, devops-engineer for the runbook).
Goal: show that the migration is complete and let someone else operate the result.

## Preconditions
Stages 07, 08 and 09 are `done` at project scope. All tasks are `done`.

## Procedure

1. **Parity report.** For each feature `F-###` in the inventory record: implementing component and task, the tests that prove it (names), the equivalence method used, status (`proven`, `proven-with-deviation`, `unproven`), and notes. Source: inventory, test matrix, task logs, test results.
2. **Deviations.** Summarise `07-implementation/deviations.md`: each deviation, reason, approver. Unapproved deviations are findings.
3. **Open items.** Unresolved questions, accepted risks, approved quality exceptions, known gaps, follow-up recommendations (clearly separated from the migration scope).
4. **Architecture reconciliation.** Compare the built system to `04-architecture/`. Record differences and update the architecture documents so they describe what exists.
5. **Runbook** (`runbook.md`): prerequisites, how to build, test, run locally, configuration and environment variables, how to run the quality gate, infrastructure layout and how to plan and apply it, CI pipeline, operational notes (health, logging, metrics), troubleshooting.
6. **Final checks.** Run the full pipeline commands once more from a clean checkout where possible: `mvn verify` and the CRAP check. Record the results and the commit.
7. **Present** the report and ask for acceptance. The human closes the migration.

## Output
- `{{workspace}}/10-handover/parity-report.md` (`templates/parity-report.md`)
- `{{workspace}}/10-handover/runbook.md`

## Exit criteria
Every feature has a parity status backed by named tests, no unapproved deviation remains, and the runbook is sufficient to build, run and deploy.

## Do not
- Declare parity for a feature without a test that demonstrates it.
- Add new work. Record it as a follow-up.
