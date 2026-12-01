---
id: T-009
title: Complete parity and contract tests
owner: qa-engineer
status: todo
wave: 5
parallel: false
depends_on: [T-002, T-005, T-006, T-008]
traces: [C-002, C-003, C-004, C-005, C-006, C-007, F-001, F-002, F-003, F-004, F-005, F-006, F-007, F-008, F-009, F-010, F-011]
---

# T-009: Complete parity and contract tests

## Goal
Close the Stage 05 test matrix by ensuring every feature has executable parity/contract evidence and all identified coverage gaps have tests or documented escalation.

## Scope
- In scope:
  - Review and complete parity coverage for F-001 through F-011.
  - Explicit tests for risky semantics: HTTP routing/model binding, JSON casing, UTC timestamps, random tracking range/retry, PostgreSQL uniqueness/ordering/paging, exact tracking lookup, null/optional fields, exception-to-HTTP mapping, auth defaults and health body.
  - Add missing Q-021 successful authenticated sample CRUD tests.
  - Add missing Q-022 package get-by-id integration tests.
  - Characterize or escalate Q-016 negative paging behaviour.
  - Record any unproven equivalence gap in task log and `migration/07-implementation/deviations.md` only if approved.
- Out of scope:
  - Implementing production feature code beyond minor testability fixes tightly coupled to tests.

## Inputs
`migration/05-test-strategy/test-strategy.md`; all Stage 02 features/open questions; completed outputs of T-005/T-006/T-008.

## Approach notes
Manual testing is not acceptable evidence. Golden-master fixtures remain out of scope until Q-002 is resolved. Keep data synthetic and deterministic.

## Definition of done
- [ ] Every F-001 through F-011 row in the Stage 05 matrix has executable tests or a documented approved exception.
- [ ] Q-013, Q-021 and Q-022 are addressed by explicit tests.
- [ ] Q-016 is characterized, preserved or escalated before changing behaviour.
- [ ] Risky semantic tests listed in Stage 05 are implemented where applicable.
- [ ] Parity tests run under Failsafe as `*ParityIT` where appropriate.
- [ ] Behaviour matches the .NET source; deviations, if any, are logged and approved.
- [ ] Formatter check passes.
- [ ] Build and all tests pass.
- [ ] CRAP check on changed files passes.
- [ ] Coverage of touched code meets the project minimum.
- [ ] Task log below is filled in.

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
