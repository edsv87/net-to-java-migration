# Migration workspace

Artifacts produced by the migration pipeline live here, one folder per stage.

- `pipeline.json`: stage definitions (managed by the scaffold, do not edit).
- `config.json`: decisions, paths, thresholds and approval gates. Edit during intake or with approval.
- `state.json`: stage status. Kept up to date by the assistant.

Start the migration by running the `migration-orchestrator` skill. Re-running the scaffold updates managed files and never overwrites `config.json`, `state.json` or stage artifacts.

Workspace path: `migration/`
