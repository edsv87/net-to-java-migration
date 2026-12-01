---
name: migration-08-format-prompt
description: "Stage 08 of the .NET to Java migration. Checks and applies code formatting for Java and infrastructure as code, at task scope after each task and at project scope before the final quality gate. Use after implementing a task or before final acceptance."
disable-model-invocation: true
---
Run the `migration-08-format` skill for the migration workspace `migration/`.

Follow `.github/skills/migration-08-format/SKILL.md` exactly, work as the role it names, and keep `migration/state.json` up to date.
