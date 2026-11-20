---
name: scope-discipline
description: Work on one thing at a time, stay inside the active stage or task, and record unknowns instead of guessing.
applyTo: ["**"]
---

# Guardrail: scope discipline

- Execute one task at a time unless `config.json` `pipeline.execution.mode` allows parallel execution and the plan marks the tasks as parallel-safe.
- Do only what the active stage or task defines. Work you discover becomes a proposed task or an open question, not an unplanned change.
- Do not start a stage before its predecessors are `done` (or `skipped`) and its approvals are given.
- If information is missing or ambiguous, record an open question (`Q-###`) with the impact and a proposed default. Ask the human when the answer changes the design. Do not invent facts.
- Do not refactor, rename or reorganise code outside the task, even if it looks wrong.
- Keep `state.json` and task statuses accurate at all times. A task is `done` only when every item of its definition of done is verified.
