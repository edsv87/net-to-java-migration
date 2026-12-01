---
id: T-013
title: Run quality gate hardening
owner: qa-engineer
status: todo
wave: 9
parallel: false
depends_on: [T-009, T-010, T-011, T-012]
traces: [C-001, C-002, C-003, C-004, C-005, C-006, C-007, F-001, F-002, F-003, F-004, F-005, F-006, F-007, F-008, F-009, F-010, F-011]
---

# T-013: Run quality gate hardening

## Goal
Run the full project quality gate and remediate coverage, CRAP, formatting, build, test, container and infrastructure validation failures before handover stages.

## Scope
- In scope:
  - Full Maven build/test/verify.
  - Spotless/google-java-format check.
  - JaCoCo line coverage >= 90%.
  - crap4java <= 8 per method using unit-test coverage.
  - Docker build and local smoke checks.
  - Terraform fmt/validate and pipeline syntax validation where available.
  - Remediation tasks or direct fixes for failures caused by implemented migration work.
- Out of scope:
  - Lowering thresholds, disabling tests, deleting assertions, widening exclusions or applying infrastructure.

## Inputs
All previous task outputs; `migration/config.json` quality settings; `migration/05-test-strategy/test-strategy.md`; `migration/09-quality-gate` references when executing.

## Approach notes
Fix failing gates at the cause: add meaningful tests, simplify code, correct behaviour or fix configuration. If a gate is genuinely inappropriate, stop for human approval and document evidence; do not bypass it.

## Definition of done
- [ ] Full build and all unit/integration/parity tests pass.
- [ ] Spotless/google-java-format check passes.
- [ ] JaCoCo line coverage is >= 90% with only approved exclusions.
- [ ] crap4java reports every method <= 8.
- [ ] Docker build and local smoke checks pass.
- [ ] Terraform/pipeline validation checks pass or tool/environment limitations are explicitly documented.
- [ ] Any deviations are logged in `migration/07-implementation/deviations.md` with approval.
- [ ] Task statuses and plan index are updated accurately.
- [ ] Task log below is filled in with commands and results.

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
