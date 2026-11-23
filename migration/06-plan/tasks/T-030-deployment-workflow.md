---
id: T-030
title: Deployment workflow
owner: devops-engineer
status: todo
wave: 4
parallel: false
depends_on: [T-003, T-004, T-029]
traces: [I-11]
---

# T-030: Deployment workflow

## Goal
A manually triggered workflow that builds and pushes the image and plans or applies the infrastructure with approval.

## Scope
- In scope:
  - `.github/workflows/deploy.yml` with `workflow_dispatch`: build the image, push to the registry, `terraform plan`, and `terraform apply` only in a job that uses a protected environment requiring approval
  - Azure sign-in with OpenID Connect (no stored credentials); minimal permissions; pinned action versions
- Out of scope:
  - Creating the Azure federation itself (documented for the human)

## Inputs
- `migration/04-architecture/adr/ADR-013-*.md`
- `migration/04-architecture/infrastructure.md` I-11

## Approach notes
- Nothing in this task is executed against Azure.
- Build the image with `docker build -t <registry>/aitoolkit-api:<tag> java` (the Dockerfile is `java/Dockerfile`, the context is `java/`; see T-003).
- The federation set-up steps go in `infra/README.md` for the human.

## Definition of done
- [ ] Workflow lint passes
- [ ] Apply is only reachable after environment approval
- [ ] No secret or credential is referenced other than OIDC identifiers supplied as repository variables
- [ ] The README documents the federation prerequisites
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
