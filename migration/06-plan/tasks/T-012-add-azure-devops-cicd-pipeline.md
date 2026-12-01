---
id: T-012
title: Add Azure DevOps CI/CD pipeline
owner: devops-engineer
status: todo
wave: 8
parallel: false
depends_on: [T-010, T-011]
traces: [C-001, C-007, F-001, F-011]
---

# T-012: Add Azure DevOps CI/CD pipeline

## Goal
Add an Azure DevOps pipeline that builds, tests, gates quality, builds the container, validates Terraform and supports approved deployment flow.

## Scope
- In scope:
  - Azure Pipelines YAML for Java 21/Maven build.
  - Steps for `mvn verify`, Spotless, JaCoCo, crap4java, Docker build, Terraform fmt/validate/plan, and smoke-test hooks.
  - Secure variable/secret handling through Azure DevOps secure variables/service connections; placeholders only in repo.
  - Pipeline documentation in existing artifacts or task log.
- Out of scope:
  - Applying Terraform or deploying to Azure without explicit human approval.
  - GitHub Actions workflows unless separately requested.

## Inputs
`migration/04-architecture/infrastructure.md` CI/CD section; ADR-003; ADR-005; T-010 Docker output; T-011 Terraform output.

## Approach notes
Do not add `-DskipTests`, lower quality thresholds or publish real secrets. Pipeline should fail if format, coverage, CRAP, tests, Docker build or Terraform validation fails.

## Definition of done
- [ ] Azure pipeline YAML exists and uses Java 21 and Maven wrapper.
- [ ] Pipeline runs unit, integration and parity tests through Maven lifecycle.
- [ ] Pipeline enforces Spotless, JaCoCo >= 90% and crap4java <= 8.
- [ ] Pipeline builds Docker image and validates Terraform without applying by default.
- [ ] Secret handling uses secure variables/service connections and no committed values.
- [ ] Pipeline smoke-test hooks cover `/health` and `/api/status` for approved deployments.
- [ ] Formatter/lint checks applicable to changed files pass.
- [ ] Build and all tests pass.
- [ ] CRAP check on changed Java files passes.
- [ ] Coverage of touched Java code meets the project minimum.
- [ ] Task log below is filled in.

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
