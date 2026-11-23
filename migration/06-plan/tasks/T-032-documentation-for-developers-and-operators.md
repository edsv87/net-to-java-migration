---
id: T-032
title: Documentation for developers and operators
owner: devops-engineer
status: todo
wave: 8
parallel: true
depends_on: [T-017, T-030, T-031]
traces: [I-12]
---

# T-032: Documentation for developers and operators

## Goal
Everything a person needs to build, run, test and deploy the application, and the input for the stage 10 runbook.

## Scope
- In scope:
  - `java/README.md`: prerequisites, build, test, format, coverage and CRAP commands, profiles, the full setting contract (from `infrastructure.md` section 4), how to run with the local profile and anonymous mode, how to run against Docker Compose
  - `infra/README.md` completed: variables, outputs, state backend bootstrap, plan and apply procedure, federation prerequisites, secret handling
  - A short section listing known differences from .NET (from `deviations.md`)
- Out of scope:
  - The stage 10 runbook itself

## Inputs
- `migration/04-architecture/infrastructure.md`
- `migration/07-implementation/deviations.md`

## Approach notes
- Commands in the documents must be copied from runs that actually worked.

## Definition of done
- [ ] Every command in the documents was executed once and the result noted in the log
- [ ] Every setting in the contract appears with its meaning and default
- [ ] The differences list matches `deviations.md`
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
