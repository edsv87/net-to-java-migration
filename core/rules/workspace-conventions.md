---
name: workspace-conventions
description: Where migration artifacts live, how they are identified and traced, and how state is kept.
applyTo: ["**"]
---

# Workspace conventions

All migration artifacts live in `{{workspace}}/`. Code goes to the paths in `{{workspace}}/config.json` (`paths.javaTarget`, `paths.infra`). The .NET source is at `paths.dotnetSource` and is read-only.

## Files that drive the process
- `{{workspace}}/pipeline.json`: stage definitions (read-only; do not edit).
- `{{workspace}}/config.json`: decisions, paths, thresholds, gates (edit only in intake or with human approval).
- `{{workspace}}/state.json`: stage status. Update it whenever a stage starts, completes, blocks or awaits approval.

## Stage statuses
`pending`, `in-progress`, `awaiting-approval`, `done`, `blocked`, `skipped`.

## Task statuses
`todo`, `in-progress`, `blocked`, `done`.

## Identifiers
- `F-###` feature, `R-###` requirement, `C-###` component, `ADR-###` decision, `T-###` task, `Q-###` open question.
- IDs are unique, zero-padded, never reused and never renumbered.
- Every artifact references the upstream IDs it derives from. A task cites `F`/`R`/`C` IDs, a component cites `F`/`R` IDs, a requirement cites `F` IDs.

## Writing artifacts
- Markdown with a YAML header where a template defines one. Templates ship inside each stage skill.
- Write for a reader who has not seen the conversation. Short, factual, no marketing language.
- Mark assumptions as `assumption:` and inferred facts as `inferred`. Record unknowns as open questions (`Q-###`) with an owner.
- Diagrams are Mermaid.
- Update artifacts in place. Do not leave stale copies.

## Hand-off between stages
- A stage reads the artifacts of earlier stages and treats them as the source of truth.
- If a later stage finds an earlier artifact wrong or incomplete, it records the issue and routes back to the owning stage. It does not silently work around it.
