---
id: T-027
title: Terraform container registry
owner: devops-engineer
status: todo
wave: 2
parallel: false
depends_on: [T-026]
traces: [I-05]
---

# T-027: Terraform container registry

## Goal
Azure Container Registry with pull access for the managed identity.

## Scope
- In scope:
  - Container Registry (Basic SKU as a variable), role assignment `AcrPull` for the managed identity from T-026, admin user disabled
- Out of scope:
  - Image build or push (T-030)

## Inputs
- `migration/04-architecture/infrastructure.md` I-05

## Approach notes
- Registry names are globally unique; derive from the prefix variable.

## Definition of done
- [ ] Admin user is disabled
- [ ] The role assignment uses the identity from T-026
- [ ] The registry login server is an output
- [ ] `terraform fmt -check -recursive` passes in `infra/`
- [ ] `terraform validate` passes (providers initialised without a backend)
- [ ] Provider and module versions are pinned; no secret value in code, variables files or outputs
- [ ] Every new variable and output is described, and new settings appear in `infra/README.md` (or the task notes if the README does not exist yet)
- [ ] Nothing was applied to any environment
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
