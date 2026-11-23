---
id: T-026
title: Terraform identity and Key Vault
owner: devops-engineer
status: todo
wave: 1
parallel: false
depends_on: [T-023]
traces: [I-04]
---

# T-026: Terraform identity and Key Vault

## Goal
A user-assigned managed identity and a Key Vault holding the two application secrets.

## Scope
- In scope:
  - User-assigned managed identity, Key Vault with RBAC authorisation, role assignment for the identity (secrets user), placeholders for the secrets `database-password` and `auth-secret` created without values in code (lifecycle ignores later changes)
- Out of scope:
  - Secret values
  - Identity provider integration

## Inputs
- `migration/04-architecture/infrastructure.md` I-04, section 5
- `migration/04-architecture/adr/ADR-013-*.md`

## Approach notes
- The JWT secret is a placeholder until an identity provider exists (Q-003).
- Terraform must not read the secret values into outputs.

## Definition of done
- [ ] The identity is created before any resource that uses it
- [ ] Secret names match the Container App settings in T-029
- [ ] No secret value is present anywhere in the code
- [ ] `terraform fmt -check -recursive` passes in `infra/`
- [ ] `terraform validate` passes (providers initialised without a backend)
- [ ] Provider and module versions are pinned; no secret value in code, variables files or outputs
- [ ] Every new variable and output is described, and new settings appear in `infra/README.md` (or the task notes if the README does not exist yet)
- [ ] Nothing was applied to any environment
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
