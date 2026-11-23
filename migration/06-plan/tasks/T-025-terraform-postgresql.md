---
id: T-025
title: Terraform PostgreSQL
owner: devops-engineer
status: todo
wave: 2
parallel: false
depends_on: [T-024]
traces: [I-03]
---

# T-025: Terraform PostgreSQL

## Goal
PostgreSQL Flexible Server version 16 with the application database.

## Scope
- In scope:
  - Flexible Server in the delegated subnet with TLS required, database `aitoolkitdb`, SKU and storage as variables with the smallest sensible defaults, administrator login from a variable and password supplied outside the code
- Out of scope:
  - Schema creation (the application runs Flyway)
  - Backups beyond platform defaults

## Inputs
- `migration/04-architecture/infrastructure.md` I-03
- `migration/05-test-strategy/test-strategy.md` section 9 (version 16)

## Approach notes
- The PostgreSQL major version must stay 16 to match the tests.
- The password is a sensitive variable or generated and written only to Key Vault in T-026.

## Definition of done
- [ ] Version, SKU, storage and zone are variables with documented defaults
- [ ] No password or connection string appears in code, outputs or state examples
- [ ] The server uses private access only
- [ ] `terraform fmt -check -recursive` passes in `infra/`
- [ ] `terraform validate` passes (providers initialised without a backend)
- [ ] Provider and module versions are pinned; no secret value in code, variables files or outputs
- [ ] Every new variable and output is described, and new settings appear in `infra/README.md` (or the task notes if the README does not exist yet)
- [ ] Nothing was applied to any environment
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
