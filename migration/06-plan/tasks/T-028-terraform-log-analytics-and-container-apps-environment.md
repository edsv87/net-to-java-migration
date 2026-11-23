---
id: T-028
title: Terraform Log Analytics and Container Apps environment
owner: devops-engineer
status: todo
wave: 2
parallel: false
depends_on: [T-024]
traces: [I-06, I-07]
---

# T-028: Terraform Log Analytics and Container Apps environment

## Goal
The workspace that receives logs and the Container Apps environment in the virtual network.

## Scope
- In scope:
  - Log Analytics workspace, Container Apps environment attached to the delegated subnet and to the workspace (console logs)
- Out of scope:
  - The Container App (T-029)
  - Application Insights, alerts

## Inputs
- `migration/04-architecture/infrastructure.md` I-06, I-07

## Approach notes
- Retention is a variable with a small default.

## Definition of done
- [ ] The environment references the delegated subnet from T-024 and the workspace
- [ ] No workspace key is written to outputs or code
- [ ] `terraform fmt -check -recursive` passes in `infra/`
- [ ] `terraform validate` passes (providers initialised without a backend)
- [ ] Provider and module versions are pinned; no secret value in code, variables files or outputs
- [ ] Every new variable and output is described, and new settings appear in `infra/README.md` (or the task notes if the README does not exist yet)
- [ ] Nothing was applied to any environment
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
