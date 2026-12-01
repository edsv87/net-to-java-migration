---
id: T-010
title: Add container and local runtime support
owner: devops-engineer
status: todo
wave: 6
parallel: false
depends_on: [T-009]
traces: [C-001, C-006, F-001, F-005]
---

# T-010: Add container and local runtime support

## Goal
Add Docker packaging and local runtime support for the single Spring Boot service with PostgreSQL, matching the approved infrastructure view.

## Scope
- In scope:
  - Dockerfile for the Maven-built Spring Boot jar.
  - `.dockerignore` if needed.
  - Local `docker-compose` configuration for the app and PostgreSQL using synthetic/local-only settings.
  - Container smoke checks for `/health` and `/api/status`.
  - Documentation in existing project artifacts or task log for local run commands.
- Out of scope:
  - Azure Terraform and Azure DevOps pipeline definitions.

## Inputs
`migration/04-architecture/infrastructure.md`; ADR-003; T-001 project output; T-009 parity confidence.

## Approach notes
Do not include real secrets. Keep Docker runtime single-service plus PostgreSQL for local use; do not add cache, queue or unrelated services.

## Definition of done
- [ ] Dockerfile builds a runnable image for the Spring Boot jar.
- [ ] Local Compose starts PostgreSQL and the app with synthetic config only.
- [ ] `/health` and `/api/status` smoke checks pass in local container runtime.
- [ ] Docker files follow repository IaC/container standards.
- [ ] Behaviour matches the approved architecture; deviations, if any, are logged and approved.
- [ ] Formatter/lint checks applicable to changed files pass.
- [ ] Build and all tests pass before image build.
- [ ] CRAP check on changed Java files passes.
- [ ] Coverage of touched Java code meets the project minimum.
- [ ] Task log below is filled in.

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
