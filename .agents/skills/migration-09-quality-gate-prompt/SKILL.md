---
name: migration-09-quality-gate-prompt
description: "Stage 09 of the .NET to Java migration. Runs the full build, enforces the JaCoCo coverage minimum and runs the crap4java CRAP check, analyses failures and raises remediation tasks. Use per task on changed files and once for the whole project before handover."
disable-model-invocation: true
---
Run the `migration-09-quality-gate` skill for the migration workspace `migration/`.

Follow `.github/skills/migration-09-quality-gate/SKILL.md` exactly, work as the role it names, and keep `migration/state.json` up to date.
