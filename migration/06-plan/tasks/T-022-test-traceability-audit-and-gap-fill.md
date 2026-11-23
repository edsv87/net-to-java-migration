---
id: T-022
title: Test traceability audit and gap fill
owner: qa-engineer
status: todo
wave: 9
parallel: false
depends_on: [T-017, T-018, T-020, T-021]
traces: [F-001, F-002, F-003, F-004, F-005, F-006, F-007, F-008, F-009, F-010, F-011, F-012, F-013, F-014, F-015, F-016]
---

# T-022: Test traceability audit and gap fill

## Goal
Prove that every row of the strategy's feature test matrix has tests, and close what is missing.

## Scope
- In scope:
  - `migration/07-implementation/test-traceability.md`: for each feature and each of the 24 ported .NET tests, the Java test that covers it
  - Fill gaps found: for example log level assertions for all seven events, configuration binding for every key, data store selection, OpenAPI
  - Confirm coverage numbers by class and list any class below the minimum with its tests
- Out of scope:
  - Lowering any threshold or adding an exclusion (needs an ADR approved by the human)

## Inputs
- `migration/05-test-strategy/test-strategy.md` sections 6 and 8

## Approach notes
- Do not pad coverage with assertion-free tests.

## Definition of done
- [ ] Every feature row has at least one named test per level listed in the strategy
- [ ] All 24 in-scope .NET tests map to a Java test with the same scenario name in a display name or comment
- [ ] The coverage report shows no class under the minimum other than the documented exclusions
- [ ] Any gap that could not be closed is listed with the reason and an owner
- [ ] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [ ] `./mvnw verify` is green (unit, slice and integration tests)
- [ ] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [ ] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [ ] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
