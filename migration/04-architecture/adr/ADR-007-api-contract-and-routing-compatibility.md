# ADR-007: Preserve the HTTP contract, including routing and serialization defaults

- **Status:** accepted (approved by the human, 2026-11-20)
- **Date:** 2026-11-20
- **Related:** F-001 to F-007, F-010, F-015, Q-010, Q-011, C-001, C-005

## Context
Clients depend on paths, payload shapes, status codes and header values. ASP.NET Core and Spring MVC differ in defaults that change the observable contract:
- Routing is case-insensitive in ASP.NET; Spring MVC is case-sensitive. The `Location` header of a `201` response is built with the controller name in its original casing (`/api/Packages/track/...`, `inferred`). A client following it must work.
- The `{id:int}` constraint makes a non-integer id answer `404`; Spring would answer `400` for a type mismatch.
- ASP.NET answers framework errors (unknown path, wrong method, unsupported content type) with empty bodies, and validation failures with a problem-details body (decision Q-011: keep it).
- JSON: camelCase output, case-insensitive input, nulls written, unknown input fields ignored, ISO 8601 dates.

## Options considered
1. **Configure Spring to match the observed .NET contract (plain option).**
2. Accept Spring defaults and update the clients.

## Decision
Option 1, configured in the web and platform components:
- Path matching is case-insensitive for MVC and for the security rules (ADR-005).
- A non-integer `id` on `GET /api/packages/{id}` answers `404` with an empty body.
- One `@RestControllerAdvice` renders framework-originated failures in the ASP.NET shape:
  - Bean Validation failures and malformed JSON: `400` `application/problem+json` with `type`, `title`, `status`, `errors` as ASP.NET produces; the exact field names, key casing and messages are captured from a real response in stage 05 (Q-010) before implementation.
  - Unknown path, wrong method, unsupported media type: the same status codes as .NET with empty bodies.
- Jackson is configured with: camelCase names, case-insensitive property matching, nulls included, unknown properties ignored, UTC instants as ISO 8601.
- DTO validation messages keep the .NET texts (for example "Origin warehouse is required"). The tracking-number pattern is `^(PKG-\d{5})?$` because the .NET attribute accepts an empty value.
- `Location` for `201` is an absolute URL built with the .NET path casing.
- Status codes, error body shapes of the project (`{error, details}`), and field names stay identical.

## Consequences
- A reference run (stage 05) captures real responses so these settings can be written as tests before they are implemented.
- Some behaviours can only be matched approximately until captured (numeric/date formatting precision, whitespace-only handling, non-ASCII digits: Java `\d` is ASCII only, .NET `\d` is Unicode-aware, `inferred`). Any residual difference is logged as a deviation and needs approval.
- Option 2 rejected: it breaks existing clients without a requirement to do so.
