# ADR-004: Map JWT bearer authentication to Spring Security

- **Status:** accepted
- **Date:** 2026-12-01
- **Related:** F-002, F-007, F-008, F-010, C-005

## Context
The source configures JWT bearer authentication with authority, audience, issuer, secret and HTTPS metadata settings. When a secret is present, issuer, audience, lifetime and signing-key validation are enabled. Protected endpoints are marked with `[Authorize]`; anonymous endpoints remain public. The deployed identity provider and signing mode are unknown.

## Options considered
1. **Plain / simplest option:** Spring Security Resource Server/JWT configuration with properties for issuer/JWK validation and symmetric secret validation where needed. Pros: framework-supported, preserves endpoint protection, supports both likely source modes. Cons: exact unauthorized/forbidden response bodies must be tested because framework defaults differ.
2. **Custom servlet filter for JWT parsing:** implement token parsing and validation manually. Pros: full control over responses. Cons: unnecessary security risk and duplicates framework functionality.
3. **Disable authentication until identity provider is known:** leave endpoints effectively public. Pros: easier early development. Cons: violates security parity and protected endpoint behaviour.

## Decision
Use Spring Security with a security filter chain that explicitly permits the source-anonymous endpoints and requires authentication for protected endpoints. Configure JWT validation through externalised properties supporting issuer/JWK metadata and symmetric secret validation. Do not add roles, scopes or ownership rules that the source does not have.

## Consequences
Security parity is handled by a maintained framework and remains configurable for the unknown deployed identity provider. Parity tests must assert protected/anonymous endpoint behaviour and package creator-name fallback. Real token/secrets are supplied by environment/Key Vault, not source files.
