---
name: migration-01-discovery-prompt
description: "Stage 01 of the .NET to Java migration. Reads the .NET solution structurally and produces a codebase map with projects, layers, entry points, dependencies, data stores, unsupported technologies and work units. Use after intake and before feature extraction."
disable-model-invocation: true
---
Run the `migration-01-discovery` skill for the migration workspace `migration/`.

Follow `.github/skills/migration-01-discovery/SKILL.md` exactly, work as the role it names, and keep `migration/state.json` up to date.
