# ADR-012: Preserve HTTP to HTTPS redirection

- **Status:** accepted (approved by the human, 2026-11-20); amended 2026-11-23 (A-03)
- **Date:** 2026-11-20
- **Related:** F-015, Q-012, C-004

## Context
.NET redirects HTTP requests to HTTPS (`UseHttpsRedirection`, default status `307`) when it can determine an HTTPS port. The human decided to keep the redirect in Java (Q-012). On Azure Container Apps, TLS is terminated by the ingress and the application sees HTTP with an `X-Forwarded-Proto` header.

## Options considered
1. **Redirect in the security filter chain, honouring forwarded headers, switchable by property (plain option).**
2. Rely only on the ingress setting that disallows insecure connections.
3. A second embedded connector for HTTPS.

## Decision
Option 1.
- Property `security.require-https` (default `true`). When true, a request that arrives over HTTP (taking `X-Forwarded-Proto` into account) receives a `307` redirect to the HTTPS URL.
- The `local` profile sets it to `false`, because local runs use plain HTTP.
- Forwarded headers are processed by the framework only when running behind the platform proxy (enabled in the Azure configuration).
- The Container Apps ingress also disallows insecure connections (HTTP is redirected to HTTPS at the ingress), so the platform redirects first. The application-level redirect is the same rule as .NET and stays as defence in depth.

## Consequences
- Same observable rule as .NET: HTTP gets redirected, HTTPS works.
- The exact redirect status and target form are confirmed in stage 05 against a real .NET response (Q-010).
- Option 2 loses the behaviour when the app runs elsewhere. Option 3 needs certificates and a second port for no benefit on Azure.

## Amendment (A-03, stage 05 reference run, approved 2026-11-23)
Evidence: `05-test-strategy/test-strategy.md` (RR-19). Where this section differs from the text above, this section applies.

- The property `security.require-https` (default `true`) is replaced by **`security.https-port`**. When it is **unset (the default) the application does not redirect**: .NET serves plain HTTP when no HTTPS port is configured. When it is set, every plain-HTTP request (all methods, all paths including `/health`) receives `307` with `Location: https://<request host>[:<port>]<path><query>`; the port is omitted when it is 443 (confirmed by capture case `C443.001`, 2026-11-23).
- `X-Forwarded-Proto` is ignored by default, as in .NET. Forwarded-header processing is enabled only by platform configuration.
- On Azure Container Apps the ingress disallows insecure connections and performs the redirect, so `security.https-port` stays unset there and the application does not redirect (the same arrangement .NET uses when hosted behind TLS termination).
- The `local` profile needs no special setting, because the default is already "no redirect".
