---
id: T-011
title: JWT decoder, claim rules and creator name
owner: software-developer
status: done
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
- [x] Unit tests, one per observation: HS256 and HS384 accepted with a 48-byte secret; HS512 rejected with 48 bytes and accepted with 96; wrong signature, issuer and audience rejected; audience array accepted; no `exp` rejected; expired 2 minutes ago accepted and 6 minutes ago rejected; `nbf` +2 minutes accepted and +10 rejected; `alg: none` rejected
- [x] Unit tests for a secret with an unreachable authority and with no authority (both validate)
- [x] Unit tests for `CreatorName`: only `unique_name` counts (`name`, `sub`, `preferred_username` and the long URI claim give `System`), `unique_name` wins over `name`, empty `unique_name` gives an empty string, anonymous gives `System`
- [x] Short-secret behaviour from T-005 is implemented as observed: `HS256` with 10 and 20 bytes and `HS384` with 20 bytes are rejected, and tokens without `iss` or without `aud` give `401`. The exact key-size boundary was not recorded (hypothesis: the key must be at least as long as the hash: 32, 48, 64 bytes): either run the boundary cases described in the T-005 log first, or implement the hypothesis, mark it `inferred` and log the choice
- [x] The temporary permit-all configuration exists, is marked for removal in T-016, and no later test depends on authentication yet
- [x] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [x] `./mvnw verify` is green (unit, slice and integration tests)
- [x] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [x] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [x] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [x] Execution log below is filled in

## Execution log
Completed 2026-11-23. All definition-of-done items verified. Verified on Spring Boot 4.2.0 (Spring Security 7.2.0, Nimbus JOSE 10.9.1).

### Delivered (`java/src/main`, package `com.example.aitoolkit.security`)
- `HmacKeySelector`: the Nimbus key selector. Accepts the algorithms `HS256`, `HS384` and `HS512` and returns the UTF-8 bytes of the secret as the key; every other algorithm gets no key and is rejected (`alg: none` never reaches it: the Spring decoder refuses unsigned tokens).
- `JwtDecoderConfiguration`: the `JwtDecoder` bean. With a secret (any non-empty value, as `string.IsNullOrEmpty` in .NET) a `NimbusJwtDecoder` over a `DefaultJWTProcessor` with that selector; the authority is never read. Without a secret a `SupplierJwtDecoder` creates the decoder from `auth.authority` (OIDC metadata) on first use; a failed creation is not cached (the next token tries again, like the .NET metadata refresh) and is turned into a `BadJwtException`, i.e. `401`, because .NET turns any failure while validating a token into `401`. `auth.require-https-metadata` with an `http://` authority fails at that first use. Validators: `JwtTimestampValidator` with 5 minutes of skew for `exp` and `nbf` and a mandatory `exp`, `JwtIssuerValidator`, and an audience check that accepts a string or an array (Spring always converts `aud` to a list). The library's own 60-second claims check is switched off so only the 5-minute rule applies. The clock is the `Clock` bean (UTC), so tests fix the time.
- `CreatorName.of(Authentication)`: `unique_name` of a JWT principal (a present empty value stays empty), `System` for a missing claim, a null or anonymous authentication and any other authentication type.
- `PermitAllSecurityConfiguration`: **temporary**, marked in its Javadoc for removal in T-016. A filter chain that permits every request and disables CSRF, because adding Spring Security would otherwise require a login for every request. It does not process tokens yet.
- `pom.xml`: `spring-boot-starter-security-oauth2-resource-server` (Spring Security resource server and JOSE with Nimbus; maintained by the Spring team, managed by the Boot BOM). `spring-security-test` is not added: nothing in this task uses it; T-016 adds it when the filter chain is tested.

### Decisions
- **Key-size boundary (the open item from T-005):** the human decided on 2026-11-23: **32 bytes for HS256**. HS384 needs 48 and HS512 needs 64 bytes (key at least as long as the hash). This is what the Nimbus MACVerifier enforces on its own, so the code does not repeat the rule; the tests pin every boundary instead (31 and 32, 47 and 48, 63 and 64), so a library upgrade cannot move it unnoticed. Only the 32 is confirmed; 31, 47, 63 and the HS384 and HS512 boundaries are `inferred` (they agree with every observation: HS256 fails at 10 and 20 bytes, HS384 at 20, HS512 at 48, HS256 and HS384 work at 48, HS512 at 96). A later reference run with the five boundary cases can confirm them.
- **`iat` is ignored.** The reference-run tokens for "expired 2 minutes ago" keep `iat` at the current time, i.e. `exp` is earlier than `iat`, and .NET accepted them. Spring's `Jwt` type refuses such a token, so the decoder drops the `iat` claim while converting the claims (`MappedJwtClaimSetConverter` with a converter that returns null). This matches .NET (which never reads `iat`); it is not a deviation. Found because the first run of the new skew tests failed.
- **Issuer** is compared as plain text, also when it is not a URL (test with `my-issuer`).
- **Explicit algorithm allow-list** in the selector, although the library would also reject a mismatching key type: authentication is a security control and the rule says not to rely on a default without verifying; the tests assert `RS256`, `ES256`, `PS256`, an unknown name and `none` are rejected.

### Delivered (`java/src/test`, package `com.example.aitoolkit.security`)
- `TokenFixture`: builds real compact tokens with `javax.crypto.Mac` (no JOSE library), so secrets of 10 to 96 bytes can be used; a secret is the letter `s` repeated, nothing real is stored; fixed clock `2026-11-23T10:00:00Z`.
- `JwtDecoderConfigurationTest` (47 tests, no Spring context, no network; the unreachable authority is `http://127.0.0.1:9`): the HMAC family accepted at 32/48/49/64/96 bytes as applicable; rejected at 10, 20, 31, 47, 48, 63 bytes as applicable; wrong secret, tampered signature, `alg: none`, `RS256`/`ES256`/`PS256`/`HS1`, a text that is not a token; wrong and missing issuer, plain-text issuer; wrong and missing audience, array with and without the audience; missing `exp`; `exp` 120 and 299 seconds ago and one hour ahead accepted, 301, 360 and 3600 seconds ago rejected; `nbf` +120, +299 and -60 accepted, +301 and +600 rejected; a secret with an unreachable, a placeholder and an empty authority validates; without a secret the decoder is created without contacting the authority, a token is rejected when the authority cannot be reached, with no authority, and with `http` while HTTPS metadata is required.
- `CreatorNameTest` (10 tests): `unique_name` counts, wins over `name`, empty stays empty; `name`, `sub`, `preferred_username` and the long claim-type URI give `System`; anonymous, null and a non-token authentication give `System`.
- `JsonAndRoutingTest` (T-010) still passes with Spring Security on the classpath, which also shows that the temporary permit-all chain lets `GET` and `POST` through without a token or CSRF header.

### Verification
| Check | Result |
|---|---|
| `./mvnw -B spotless:apply`, then `verify` | BUILD SUCCESS, Spotless clean |
| tests | 122 unit and 63 integration, 0 failures |
| line coverage | 137 of 141 = 97.2% (16 classes); `HmacKeySelector`, `CreatorName`, `PermitAllSecurityConfiguration` 100%; `JwtDecoderConfiguration` 31 of 35 |
| `scripts/crap.sh --changed` | exit 0; highest `fromMetadata` 3.6 (60% covered), then `of` 3.0; threshold 8.0, no `N/A` |
| the new tests can fail | temporary breaks, each restored from a backup: skew 5 to 1 minute failed 4 tests; `exp` not required failed `rejectsATokenWithoutExpiration`; no audience check failed `rejectsAWrongAudience` and `rejectsAnAudienceArrayWithoutTheAudience`. Setting the HS256 minimum to 31 or the HS512 minimum to 48 in my own copy of the key rule changed nothing, which showed that the library enforces the rule; the copy was removed and the boundary tests pass without it. Dropping the `iat` converter makes the within-skew tests error with "expiresAt must be after issuedAt" |

### Findings
- Nimbus 10 refuses an HMAC key shorter than the hash (256, 384, 512 bits) in `MACVerifier`; this is the .NET key-size behaviour seen in the reference run.
- Spring Security 7.2: `JwtTimestampValidator.setAllowEmptyExpiryClaim(false)` makes `exp` mandatory; `SupplierJwtDecoder` retries after a failed initialisation but throws a `RuntimeException` (`JwtDecoderInitializationException`) that is not a `JwtException`, hence the wrapper.
- The default `auth.secret` placeholder has 47 bytes, so with no configuration `HS256` tokens validate and `HS384` and `HS512` tokens do not. The same holds in .NET for the same placeholder (inferred from the observed key-size rule).

### Not covered here
- The happy path of the authority mode (4 lines in `fromMetadata`: metadata discovery, signing-key download, validation of an `RS256` token) needs a real identity provider or a stub of one. It stays untested until Q-003 provides a provider, as already recorded in the test strategy. Known limits, not tested: the library accepts `RS256` keys only by default, and it demands that the metadata `issuer` equals the authority address.
- Bearer-token extraction from the header, `WWW-Authenticate`, `401` bodies and open versus protected endpoints (T-016).

### Notes for later tasks
- T-016: delete `PermitAllSecurityConfiguration`; it only exists so the tasks in between work. Wire `JwtDecoder` into `oauth2ResourceServer`, add `spring-security-test`, and keep the trailing-slash filter (T-010) ahead of the chain.
- T-013: call `CreatorName.of(authentication)` for the creator; the controller receives the `Authentication` argument (null or anonymous when there is no token).
- T-019: replay the key-size cases `F.001`, `G.001`, `G.002`, `A.062`, `E.003`, the claim cases of RR-15 and the creator cases of RR-18.
