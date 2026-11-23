---
id: T-021
title: HTTPS redirect parity
owner: qa-engineer
status: todo
wave: 8
parallel: false
depends_on: [T-017, T-019]
traces: [F-015]
---

# T-021: HTTPS redirect parity

## Goal
Parity for the redirect scenario recorded against .NET.

## Scope
- In scope:
  - Replay the redirect case set with `security.https-port` set: `307` and `Location` for GET, POST and `/health`, and with `X-Forwarded-Proto: https`
  - The same requests with no port set do not redirect
  - Include the port 443 capture case from T-005
- Out of scope:
  - Production changes

## Inputs
- `migration/05-test-strategy/reference-run/results.json` scenario C
- `migration/04-architecture/adr/ADR-012-*.md` (A-03)

## Approach notes
- If the port 443 observation differs from the implementation, report it as a defect against T-017.

## Definition of done
- [ ] All redirect cases pass
- [ ] The behaviour without a port is asserted
- [ ] The 443 case result is recorded in the log
- [ ] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [ ] `./mvnw verify` is green (unit, slice and integration tests)
- [ ] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [ ] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [ ] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
