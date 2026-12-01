---
name: migration-10-handover-prompt
description: "Stage 10 of the .NET to Java migration. Produces the parity report (every feature, its tests and status), the deviations summary and the runbook for building, running and deploying the Java application. Use after the project-scope quality gate passes."
disable-model-invocation: true
---
Run the `migration-10-handover` skill for the migration workspace `migration/`.

Follow `.github/skills/migration-10-handover/SKILL.md` exactly, work as the role it names, and keep `migration/state.json` up to date.
