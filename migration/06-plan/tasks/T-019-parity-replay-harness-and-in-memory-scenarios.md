---
id: T-019
title: Parity replay harness and in-memory scenarios
owner: qa-engineer
status: todo
wave: 7
parallel: false
depends_on: [T-005, T-013, T-014, T-015, T-016]
traces: [F-001, F-002, F-003, F-004, F-005, F-006, F-008, F-009, F-010, F-011, F-015]
---

# T-019: Parity replay harness and in-memory scenarios

## Goal
A generic replay test that runs the recorded .NET cases against the Java application and fails on any normalised difference.

## Scope
- In scope:
  - Test utilities: case loader, token builder from recipes (HMAC with Nimbus), normaliser (strategy section 5), comparer with readable diffs
  - `ReferenceReplayIT` replaying the in-memory scenarios of the case files: the main scenario (validation, tracking, by-id, paging, status, health, framework errors, token variations) and the secret-only and long-secret scenarios
  - Documented exclusions for the approved deviations (D-1 parser text, D-2 `error_description` text, D-3 HEAD and OPTIONS, D-5 charset), each in one place with the deviation id
- Out of scope:
  - PostgreSQL scenario (T-020) and redirect scenario (T-021)

## Inputs
- `migration/05-test-strategy/test-strategy.md` sections 5 and 6
- `java/src/test/resources/parity/` (from T-005)

## Approach notes
- Replay every case in order against a fresh application with the in-memory store, so ids and the 105-package list case behave like the recording.
- A difference is either a defect to fix in the owning task (raise it, do not patch here) or an unapproved deviation to escalate.

## Definition of done
- [ ] All in-memory scenarios replay with zero unexplained differences
- [ ] Every excluded comparison is listed with its approved deviation id
- [ ] Any defect found is recorded as a new proposed task or fixed by reopening the owning task, with a note in both logs
- [ ] The harness prints which case failed and the normalised expected and actual values
- [ ] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [ ] `./mvnw verify` is green (unit, slice and integration tests)
- [ ] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [ ] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [ ] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
