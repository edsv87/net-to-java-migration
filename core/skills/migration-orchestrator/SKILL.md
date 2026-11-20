---
name: migration-orchestrator
description: Entry point for the .NET to Java migration. Reads the pipeline and state, reports progress, and runs the next stage or task while enforcing approval gates. Use to start, resume or check the status of a migration.
entrypoint: true
---

# Migration orchestrator

Role: **technical-lead**. You drive the pipeline defined in `{{workspace}}/pipeline.json` and record progress in `{{workspace}}/state.json`.

## Procedure

1. **Load context.** Read `{{workspace}}/pipeline.json`, `{{workspace}}/config.json`, `{{workspace}}/state.json`. If `{{workspace}}/` does not exist, tell the human to run the scaffold and stop.
2. **Reconcile state.** Make sure `state.json` `stages` has an entry (`{ "id", "status" }`) for every stage, in pipeline order. Stages in `config.json` `pipeline.skipStages` are `skipped`. If a stage artifact exists but the status is `pending`, verify its exit criteria before trusting it.
3. **Report status.** Show a compact table: stage id, title, status. For stage 07 also show task counts by status from `{{workspace}}/06-plan/tasks/`.
4. **Pick the next step.**
   - The first stage that is not `done` or `skipped` is current.
   - If it is `awaiting-approval`, ask the human to approve or request changes, then stop. Do not proceed on your own.
   - If it is `blocked`, summarise the blocker and what decision unblocks it, then stop.
   - Otherwise run its skill (named in `pipeline.json`) acting as the stage's `role`.
5. **Run the stage.** Follow the stage skill. Set the stage to `in-progress` before starting.
6. **Close the stage.** Verify the exit criteria from `pipeline.json` against the produced artifacts.
   - Met and the stage id is in `approvalRequired`: set `awaiting-approval`, summarise, stop.
   - Met and no approval needed: set `done`, continue with the next stage.
   - Not met: set `in-progress` or `blocked`, list what is missing.
7. **Stage 07 loop.** With `execution.mode` = `sequential`, run `migration-07-implement-task` once per task: select the next task, execute it, then return here. Stage 07 is `done` when all tasks are `done`.
8. **Final pass.** After stage 07, run stage 08 and stage 09 at project scope. If stage 09 creates remediation tasks, return to stage 07 for them, then repeat 08 and 09. Then run stage 10.

## Rules
- Never skip a stage or an approval. Never mark a stage `done` without checking its exit criteria.
- If the human asks to rerun or amend an earlier stage, set it back to `in-progress`, mark downstream stages that depend on it `pending` and list the artifacts that may be stale.
- Keep updates to `state.json` minimal and valid JSON. Record `updatedAt` as an ISO timestamp and a short `note` for the change.
- Delegate each stage to the matching role agent when the tool supports delegation; otherwise adopt the role yourself and follow its file.

## Roles
`business-analyst`, `solutions-architect`, `technical-lead`, `software-developer`, `qa-engineer`, `devops-engineer`. Stage-to-role mapping is in `pipeline.json`.
