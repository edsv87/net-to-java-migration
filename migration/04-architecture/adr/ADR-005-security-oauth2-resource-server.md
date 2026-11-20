# ADR-005: Spring Security OAuth2 resource server with URL-based rules

- **Status:** accepted (approved by the human, 2026-11-20)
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
