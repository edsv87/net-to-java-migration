---
id: T-011
title: JWT decoder, claim rules and creator name
owner: software-developer
status: todo
wave: 2
parallel: false
depends_on: [T-006]
traces: [C-004, F-008]
---

# T-011: JWT decoder, claim rules and creator name

## Goal
Tokens are accepted or rejected exactly as the .NET JWT bearer handler does with a symmetric secret, and the creator name is derived as in .NET.

## Scope
- In scope:
  - Dependencies added with justification: the Spring Security resource server and JOSE modules and `spring-security-test`; a temporary `PermitAllSecurityConfiguration` that allows every request so later tasks are not blocked by the framework default (replaced in T-016)
  - A decoder that selects the algorithm from the token header among `HS256`, `HS384` and `HS512` (small key selector), uses the UTF-8 bytes of `auth.secret`, rejects `HS512` with a key under 512 bits, rejects `alg: none` and any other algorithm
  - Validators: issuer equals `auth.issuer`, audience (string or array) contains `auth.audience`, `exp` required, 5 minutes of skew for `exp` and `nbf`
  - Authority mode when no secret is set: a lazily created decoder from `auth.authority`, so a placeholder or unreachable authority never blocks startup; `auth.require-https-metadata` check
  - `CreatorName` helper: the `unique_name` claim of a JWT principal (an empty value stays empty), `System` for a missing claim, no authentication or an anonymous principal
- Out of scope:
  - Filter chain and access rules (T-016)

## Inputs
- `migration/04-architecture/adr/ADR-005-*.md` (amendments A-01, A-02)
- `migration/05-test-strategy/test-strategy.md` RR-14 to RR-18
- `migration/05-test-strategy/reference-run/results.json`

## Approach notes
- Tests sign real tokens with the Nimbus library already on the classpath, and never contact the network (authority `http://127.0.0.1:9`).
- Unit-level tests so CRAP sees the coverage: no Spring context needed for the decoder or the helper.
- The default `auth.secret` is the public .NET placeholder (human decision, T-006): with no configuration the decoder is in secret mode with a known key, as in .NET. Real values are injected at deployment from Key Vault. A test that needs the "no secret" authority mode must set `auth.secret` to empty explicitly.

## Definition of done
- [ ] Unit tests, one per observation: HS256 and HS384 accepted with a 48-byte secret; HS512 rejected with 48 bytes and accepted with 96; wrong signature, issuer and audience rejected; audience array accepted; no `exp` rejected; expired 2 minutes ago accepted and 6 minutes ago rejected; `nbf` +2 minutes accepted and +10 rejected; `alg: none` rejected
- [ ] Unit tests for a secret with an unreachable authority and with no authority (both validate)
- [ ] Unit tests for `CreatorName`: only `unique_name` counts (`name`, `sub`, `preferred_username` and the long URI claim give `System`), `unique_name` wins over `name`, empty `unique_name` gives an empty string, anonymous gives `System`
- [ ] Short-secret behaviour from T-005 is implemented as observed: `HS256` with 10 and 20 bytes and `HS384` with 20 bytes are rejected, and tokens without `iss` or without `aud` give `401`. The exact key-size boundary was not recorded (hypothesis: the key must be at least as long as the hash: 32, 48, 64 bytes): either run the boundary cases described in the T-005 log first, or implement the hypothesis, mark it `inferred` and log the choice
- [ ] The temporary permit-all configuration exists, is marked for removal in T-016, and no later test depends on authentication yet
- [ ] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [ ] `./mvnw verify` is green (unit, slice and integration tests)
- [ ] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [ ] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [ ] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
