---
name: migration-00-intake-prompt
description: "Stage 00 of the .NET to Java migration. Captures source location, target constraints, architecture mode and optional-stage choices with the human, and records them in config.json. Use at the start of a migration or when scope changes."
disable-model-invocation: true
---
Run the `migration-00-intake` skill for the migration workspace `migration/`.

Follow `.github/skills/migration-00-intake/SKILL.md` exactly, work as the role it names, and keep `migration/state.json` up to date.
