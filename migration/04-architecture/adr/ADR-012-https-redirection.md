# ADR-012: Preserve HTTP to HTTPS redirection

- **Status:** accepted (approved by the human, 2026-11-20)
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
