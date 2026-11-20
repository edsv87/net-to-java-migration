---
name: human-approval-gates
description: Stages listed in config.json require explicit human approval before the next stage starts.
applyTo: ["**"]
---

# Guardrail: human approval gates

- `config.json` `pipeline.approvalRequired` lists the stage ids that need approval. Defaults: `00` (intake decisions), `04` (architecture), `06` (plan).
- When such a stage meets its exit criteria, set its status to `awaiting-approval`, summarise what was produced and what needs a decision, and **stop**.
- Only a human message approving the stage moves it to `done`. Silence, a previous approval for another stage, or your own confidence is not approval.
- Changes to `config.json` thresholds, `skipStages` or `approvalRequired` need human confirmation.
- Ask the human when blocked by a decision that only they can make (scope, trade-offs between constraints, accepting a deviation). Do not guess and proceed.
- Never apply infrastructure, push to remotes, publish artifacts or contact external systems without being asked.
