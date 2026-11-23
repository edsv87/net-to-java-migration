---
id: T-017
title: HTTPS redirect and local anonymous mode
owner: software-developer
status: todo
wave: 7
parallel: false
depends_on: [T-016]
traces: [C-004, F-015, F-008]
---

# T-017: HTTPS redirect and local anonymous mode

## Goal
The optional HTTP to HTTPS redirect and the local-only anonymous access switch, both off by default.

## Scope
- In scope:
  - Redirect: only when `security.https-port` is set; every plain-HTTP request (all methods and paths including `/health`) gets `307` to `https://<host>[:<port>]<path><query>` (port omitted when 443); `X-Forwarded-Proto` ignored unless the platform enables forwarded headers
  - Local anonymous mode: `auth.local-anonymous-access=true` is honoured only when the `local` profile is active; any other profile (or none) with the flag set makes startup fail with a clear message; when active every request is allowed and the creator is `System`; a warning is logged that the mode is active
  - The `local` profile settings from T-006 stay free of secrets
- Out of scope:
  - Terraform and Compose settings (they must never set these values in Azure)

## Inputs
- `migration/04-architecture/adr/ADR-006-*.md`
- `migration/04-architecture/adr/ADR-012-*.md` (A-03)
- `migration/05-test-strategy/test-strategy.md` RR-19

## Approach notes
- The omission of port 443 in the redirect target is confirmed by capture case `C443.001` (T-005): `Location: https://<host>/api/status` with no port.
- Anonymous mode must be impossible to enable by accident: test the guard with every profile combination listed in the DoD.

## Definition of done
- [ ] Redirect tests: no port set gives no redirect; port set gives `307` with the right `Location` for GET, POST and `/health`; `X-Forwarded-Proto` ignored by default
- [ ] Anonymous mode tests: `local` profile plus flag works and the creator is `System`; another profile plus flag fails to start; flag false changes nothing; the warning log is emitted
- [ ] Deviation entry for the anonymous mode (ADR-006) written with the approval reference
- [ ] Authentication tests of T-016 still pass without changes
- [ ] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [ ] `./mvnw verify` is green (unit, slice and integration tests)
- [ ] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [ ] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [ ] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
