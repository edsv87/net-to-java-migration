# ADR-005: Spring Security OAuth2 resource server with URL-based rules

- **Status:** accepted (approved by the human, 2026-11-20); amended 2026-11-23 (A-01, A-02)
- **Date:** 2026-11-20
- **Related:** F-008, F-009, Q-003, Q-009, Q-010, C-004

## Context
.NET registers JWT bearer authentication. With a configured secret, tokens are validated for issuer, audience, lifetime and a symmetric signing key; otherwise the authority's metadata is used. Authorisation is `[Authorize]` attributes only (authenticated or open). A bad token on an open endpoint is harmless there. There is no real identity provider yet, so the configured authority is a placeholder that must not break startup. The .NET lifetime check allows 5 minutes of clock skew by default. Identity name comes from the token's name claim and falls back to `System`.

## Options considered
1. **Spring Security resource server with JWT, one `SecurityFilterChain`, URL rules (plain option).**
2. Method security (`@PreAuthorize`) on controller methods, mirroring the attributes.
3. A hand-written servlet filter validating JWTs.

## Decision
Option 1, in the security component.
- **Decoder:** if `auth.secret` is non-empty, a decoder with the UTF-8 bytes of the secret as an HMAC key, validating issuer (`auth.issuer`), audience (`auth.audience`) and lifetime. Otherwise a decoder from `auth.authority` metadata, validating issuer, audience and lifetime. Decoder creation is lazy, so an unreachable or placeholder authority never blocks startup (as in .NET, where metadata is fetched on first use).
- **Clock skew** is set to 5 minutes to match .NET.
- **`auth.require-https-metadata`** (default true) fails token validation setup when the authority URL is not HTTPS and the flag is true, as .NET does.
- **Authorisation rules** live in one place: `POST /api/packages`, `GET /api/packages/{id}` and `GET /api/packages` require authentication; everything else is open (including unknown paths, which answer `404`). New endpoints are open by default, as today.
- **Tokens are only evaluated for protected endpoints.** A bad or expired token sent to an open endpoint is ignored, like in .NET. Spring would otherwise answer `401` on open endpoints.
- **Path matching in the security rules is case-insensitive** and aligned with MVC routing (ADR-007), so `/API/Packages` cannot bypass the rules. This needs an explicit test.
- Stateless sessions, CSRF disabled (bearer-token API, no cookies), unauthenticated access to a protected endpoint answers `401` with a `WWW-Authenticate: Bearer` header.
- **Creator name:** taken from the `name` claim of a JWT principal; absent means `System`. The anonymous principal's name is never used. The exact claim-name rule must be confirmed by the reference run (Q-009).

## Consequences
- Same observable access rules as .NET with one readable rule list.
- Differences: Spring Security adds standard response headers (cache control, content type options, frame options) that .NET does not send. Accepted: they are not part of the API contract.
- Algorithm support: tokens signed with HMAC-SHA algorithms other than the one configured for the decoder would be rejected. Which algorithms .NET accepts here is confirmed in stage 05 (Q-009).
- Option 2 rejected: it spreads the rules over the controllers and cannot give the "ignore tokens on open endpoints" behaviour from a single list. Option 3 rejected: security code should not be hand-written.

## Amendment (A-01, A-02, stage 05 reference run, approved 2026-11-23)
Evidence: `05-test-strategy/test-strategy.md` (RR-14 to RR-18). Where this section differs from the text above, this section applies.

- **Creator name (A-01):** taken from the `unique_name` claim of a JWT principal, not from `name`. The claims `name`, `sub`, `preferred_username` and the long claim-type URI do not provide a name. When both `name` and `unique_name` are present, `unique_name` is used. A missing claim gives `System`. **A present but empty `unique_name` gives an empty creator name** (not `System`), exactly as .NET does. The anonymous principal never provides a name.
- **Decoder (A-02):** the algorithm is chosen by the token header from the HMAC family `HS256`, `HS384` and `HS512`; the key is the UTF-8 bytes of the secret; an `HS512` token is rejected when the key is shorter than 512 bits (this rule gives the observed .NET behaviour: rejected with a 48-byte secret, accepted with a 96-byte secret). `alg: none` and every other algorithm are rejected. A single-algorithm decoder from the framework is therefore not enough; the security component uses a small key selector that supports the three algorithms (problem: one decoder must accept three algorithms; plain alternative: the framework's single-algorithm secret-key decoder, rejected because it accepts only one).
- **Claim rules (A-02):** `exp` is required; clock skew is 5 minutes for both `exp` and `nbf`; `iss` must equal `auth.issuer`; `aud` may be a string or an array and must contain `auth.audience`. With a secret set, validation never contacts the authority (it works with an unreachable or empty authority). Without a secret, the lazily created authority decoder from the original decision applies.
- **Challenge (A-02):** an unauthenticated request to a protected endpoint gets `401` with an empty body and `WWW-Authenticate: Bearer` when no credentials or an unsupported scheme (such as `Basic`) were sent, and `WWW-Authenticate: Bearer error="invalid_token"` when a bearer token was rejected. The `error_description` text is not reproduced (deviation D-2). The `Bearer` scheme is matched case-insensitively and tokens are read only from the `Authorization` header (a token in the query string is ignored).
