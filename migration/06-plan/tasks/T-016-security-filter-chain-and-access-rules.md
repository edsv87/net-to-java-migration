---
id: T-016
title: Security filter chain and access rules
owner: software-developer
status: todo
wave: 6
parallel: false
depends_on: [T-011, T-013, T-014]
traces: [C-004, F-008, F-009]
---

# T-016: Security filter chain and access rules

## Goal
The three protected endpoints require a valid token; everything else is open; behaviour on bad tokens and path tricks matches .NET.

## Scope
- In scope:
  - `SecurityConfiguration` replaces the temporary permit-all configuration: protected are `POST /api/packages`, `GET /api/packages/{id}` and `GET /api/packages`; everything else is open, including unknown paths
  - A bearer-token resolver that reads only the `Authorization` header (scheme case-insensitive) and only for protected requests, so a bad token on an open endpoint is ignored
  - An authentication entry point answering `401` with an empty body and `WWW-Authenticate: Bearer` (no or unsupported credentials) or `Bearer error="invalid_token"` (rejected token)
  - Stateless sessions, CSRF disabled, Spring Security default response headers kept (D-6)
  - Path matching in the rules is case-insensitive and tolerant of a trailing slash, aligned with MVC
- Out of scope:
  - HTTPS redirect and local anonymous mode (T-017)

## Inputs
- `migration/04-architecture/adr/ADR-005-*.md` (A-01, A-02)
- `migration/05-test-strategy/test-strategy.md` RR-07, RR-14, RR-15
- `migration/05-test-strategy/reference-run/results.json` probes A.001 to A.002, A.026 to A.034, A.040, A.063 to A.081

## Approach notes
- Slice tests with real signed tokens and the real controllers. The bypass tests are mandatory: `/API/PACKAGES` and `/api/packages/` without a token must give `401`.
- Remove the `PermitAllSecurityConfiguration` from T-011.

## Definition of done
- [ ] Access matrix test for every endpoint with no token, a valid token, a garbage token and an expired token
- [ ] Bypass tests: different path casing and trailing slash on protected paths give `401`; on open paths they give `200`
- [ ] A bad, garbage or expired token on an open endpoint gives `200`
- [ ] Challenge header tests: `Bearer` for no token and for `Basic`; `Bearer error="invalid_token"` for a rejected token; token in the query string gives `401`; lowercase `bearer` works
- [ ] The tests that the .NET suite could not pass (`Create`, `GetById`, `Update`, `Delete` without auth) are represented here by real `401` tests on the package endpoints
- [ ] The temporary permit-all configuration is deleted
- [ ] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [ ] `./mvnw verify` is green (unit, slice and integration tests)
- [ ] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [ ] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [ ] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
