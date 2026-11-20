---
name: migration-08-format
description: Stage 08 of the .NET to Java migration. Checks and applies code formatting for Java and infrastructure as code, at task scope after each task and at project scope before the final quality gate. Use after implementing a task or before final acceptance.
---

# Stage 08: Format

Role: **software-developer** (devops-engineer for IaC and CI files).
Goal: a consistent, formatter-clean codebase, with no behaviour changes.

Scope is `task` when called from stage 07 (changed files only) and `project` when run as the final pass.

## Procedure

1. **Read the tooling** from `{{workspace}}/config.json` (`quality.format`). Default: Spotless with google-java-format via Maven.
2. **Check first.** From `paths.javaTarget`: `mvn spotless:check`. If it passes, you are done (record "clean").
3. **Apply.** `mvn spotless:apply`. Review `git diff --stat` to confirm only formatting changed. For IaC: `terraform fmt -recursive` in `paths.infra`.
4. **Re-verify.** `mvn spotless:check` passes. Run `mvn verify` to prove the reformat changed nothing semantically. If anything fails, the formatter exposed a real problem: fix at the cause.
5. **Do not hand-format.** If the formatter output looks wrong, fix the configuration once (and note it), not the individual files.
6. **Report.** At project scope write `{{workspace}}/08-format/format-report.md`: tool and version, files changed, result of checks. At task scope add one line to the task's execution log.
7. **State.** At project scope set stage 08 `done` in `state.json` once the check and the build pass.

## Exit criteria
Formatter check passes for the whole project, and `mvn verify` still passes.

## Do not
- Mix formatting with behaviour changes in one commit.
- Disable the formatter for files to make the check pass.
