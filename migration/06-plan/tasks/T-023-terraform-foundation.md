---
id: T-023
title: Terraform foundation
owner: devops-engineer
status: todo
wave: 0
parallel: true
depends_on: []
traces: [I-01]
---

# T-023: Terraform foundation

## Goal
The Terraform root module skeleton for Azure.

## Scope
- In scope:
  - `infra/` with `versions.tf` (Terraform and `azurerm` provider pinned), `providers.tf`, `backend.tf` (partial remote-state configuration), `variables.tf` (environment name, location, tags, prefix), `main.tf` creating the resource group, `outputs.tf`
  - `infra/README.md` start: prerequisites, how to initialise with the backend, state storage account created outside this configuration
- Out of scope:
  - Any other Azure resource

## Inputs
- `migration/04-architecture/infrastructure.md` section 3 I-01
- `migration/04-architecture/adr/ADR-013-*.md`

## Approach notes
- Smallest sensible default SKUs and region are variables; the human confirms values before any plan (open item).
- Never run `apply` (guardrail).

## Definition of done
- [ ] The module initialises with `terraform init -backend=false` and validates
- [ ] Naming and tag conventions are documented in the README
- [ ] No subscription id, tenant id or credential is stored in code
- [ ] `terraform fmt -check -recursive` passes in `infra/`
- [ ] `terraform validate` passes (providers initialised without a backend)
- [ ] Provider and module versions are pinned; no secret value in code, variables files or outputs
- [ ] Every new variable and output is described, and new settings appear in `infra/README.md` (or the task notes if the README does not exist yet)
- [ ] Nothing was applied to any environment
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
