---
id: T-011
title: Define Azure Terraform infrastructure
owner: devops-engineer
status: todo
wave: 7
parallel: false
depends_on: [T-010]
traces: [C-001, C-004, C-006, F-001, F-005]
---

# T-011: Define Azure Terraform infrastructure

## Goal
Create Terraform infrastructure definitions for the approved Azure runtime without applying them.

## Scope
- In scope:
  - Terraform modules/configuration under `infra` for Azure App Service for Linux custom container, Azure Database for PostgreSQL Flexible Server, Key Vault/app settings references, Azure Monitor/Log Analytics and required networking/configuration variables.
  - Environment parameterisation for at least dev/test/prod without hard-coded secrets.
  - Outputs needed by CI/CD and operators.
  - Terraform validation/format checks.
- Out of scope:
  - Running `terraform apply`, publishing artifacts or contacting Azure unless explicitly requested.
  - Adding unapproved Azure services.

## Inputs
`migration/04-architecture/infrastructure.md`; ADR-002; ADR-003; `migration/config.json` infra decisions.

## Approach notes
No real secrets in Terraform files, state examples, variable defaults, pipeline YAML or logs. Use placeholders/variables and secret references only. Azure environments are still open from Q-001, so keep topology parameterised.

## Definition of done
- [ ] Terraform files define App Service, PostgreSQL Flexible Server, Key Vault/app settings references, monitoring and required variables/outputs.
- [ ] No secret values are committed.
- [ ] Terraform formatting and validation pass locally where provider initialization is available; otherwise limitation is recorded.
- [ ] Infrastructure matches the approved architecture and does not add queues/caches/service splits.
- [ ] Documentation or task log explains required variables and safe plan/apply process.
- [ ] Formatter/lint checks applicable to changed files pass.
- [ ] Build and all tests pass if Java files are touched.
- [ ] CRAP check on changed Java files passes if Java files are touched.
- [ ] Coverage of touched Java code meets the project minimum if Java files are touched.
- [ ] Task log below is filled in.

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
