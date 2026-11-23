---
id: T-024
title: Terraform network
owner: devops-engineer
status: todo
wave: 1
parallel: false
depends_on: [T-023]
traces: [I-02]
---

# T-024: Terraform network

## Goal
The private network for the database and the Container Apps environment.

## Scope
- In scope:
  - Virtual network, a subnet delegated to the Container Apps environment, a subnet delegated to PostgreSQL Flexible Server, private DNS zone and its link, in `infra/network.tf`
- Out of scope:
  - Peering, gateways, firewalls or any other network feature

## Inputs
- `migration/04-architecture/infrastructure.md` I-02
- `migration/04-architecture/adr/ADR-013-*.md`

## Approach notes
- Subnet sizes follow the Azure requirements for the environment type; document them.
- If the human later chooses a public database endpoint, this task is replaced by a firewall rule.

## Definition of done
- [ ] Address space and subnet ranges are variables with documented defaults
- [ ] Delegations are set for both subnets
- [ ] The private DNS zone is linked to the virtual network
- [ ] `terraform fmt -check -recursive` passes in `infra/`
- [ ] `terraform validate` passes (providers initialised without a backend)
- [ ] Provider and module versions are pinned; no secret value in code, variables files or outputs
- [ ] Every new variable and output is described, and new settings appear in `infra/README.md` (or the task notes if the README does not exist yet)
- [ ] Nothing was applied to any environment
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
