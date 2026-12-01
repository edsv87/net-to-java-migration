---
name: migration-orchestrator-prompt
description: "Entry point for the .NET to Java migration. Reads the pipeline and state, reports progress, and runs the next stage or task while enforcing approval gates."
disable-model-invocation: true
---
Run the `migration-orchestrator` skill for the migration workspace `migration/`.

Follow `.github/skills/migration-orchestrator/SKILL.md` exactly, work as the role it names, and keep `migration/state.json` up to date.
