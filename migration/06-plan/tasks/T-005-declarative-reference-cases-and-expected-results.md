---
id: T-005
title: Declarative reference cases and expected results
owner: qa-engineer
status: todo
wave: 1
parallel: true
depends_on: [T-001]
traces: [F-001, F-004, F-008, F-015]
---

# T-005: Declarative reference cases and expected results

## Goal
The golden-master mechanism: the reference probe becomes declarative case files that are recorded against the .NET application and replayed against Java.

## Scope
- In scope:
  - Turn the cases in `migration/05-test-strategy/reference-run/probe.mjs` into JSON case files (requests, token recipes with algorithm, claims and secret length, scenario configuration) under `migration/05-test-strategy/reference-run/cases/`
  - A capture script (`capture.mjs`) that runs a case set against the .NET application from a scratch copy of `source/` (never in place) and writes normalised expected results to `.../expected/`
  - Normalisation rules exactly as in the test strategy section 5
  - Additional cases: default page size (60 packages, no `take`), token without `iss`, token without `aud`, HS256 with a 10-byte secret, HS384 with a 20-byte secret, a whole-second `createdAt` (note if it cannot be forced), redirect target with HTTPS port 443
  - Copy the case and expected files to `java/src/test/resources/parity/`
  - `reference-run/README.md` with the recapture procedure and the mapping from old probe ids to case ids
- Out of scope:
  - The Java replay harness (T-019)
  - Deleting the original `probe.mjs` or `results.json` (kept as evidence)

## Inputs
- `migration/05-test-strategy/test-strategy.md` sections 2, 5 and 12
- `migration/05-test-strategy/reference-run/probe.mjs` and `results.json`

## Approach notes
- Run the .NET application only from a scratch copy outside the repository; tell the human before the run (source-immutability guardrail).
- Docker and the .NET SDK are needed for the capture only. Tokens and secrets are generated per run and never stored.

## Definition of done
- [ ] Every probe of the original run has a case, and the mapping is documented
- [ ] The capture runs end to end against a scratch copy with `--postgres`, and the scratch copy and containers are removed
- [ ] Expected files contain no token, secret or host-specific value
- [ ] The new cases listed in the scope were captured, and any case that could not be captured is explained in the log
- [ ] The files under `java/src/test/resources/parity/` equal the committed case and expected files
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
