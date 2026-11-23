# ADR-007: Preserve the HTTP contract, including routing and serialization defaults

- **Status:** accepted (approved by the human, 2026-11-20); amended 2026-11-23 (A-04, A-05, A-07, A-08)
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

## Amendment (A-04, A-05, A-07, A-08, stage 05 reference run, approved 2026-11-23)
Evidence: `05-test-strategy/test-strategy.md` (RR-01 to RR-11, RR-13). Where this section differs from the text above, this section applies.

- **Routing (A-04):** matching is case-insensitive and a trailing slash is accepted for all routes. `GET /api/packages/{id}`: any value that parses as a 32-bit integer, including negative values, reaches the action (unknown id gives `404` with the error body); non-integer, decimal and out-of-range values give `404` with an empty body. A wrong method on an existing route gives `405` with an empty body and an `Allow` header listing the permitted methods; an unknown path gives `404` with an empty body. `HEAD` and `OPTIONS` on existing routes follow the Spring defaults (deviation D-3).
- **Timestamps (A-05):** `createdAt` (and the status `timestamp`) are written as ISO 8601 UTC with the `Z` suffix and up to 7 fractional digits, with trailing zeros removed. Values read back from PostgreSQL naturally carry at most 6 digits.
- **Tracking number pattern (A-07):** the create DTO rule is `^(PKG-\p{Nd}{5})?$` evaluated as a full match, and the service check is the same pattern without the optional group. `\p{Nd}` matches the Unicode decimal digits that .NET `\d` accepts, so fullwidth and Arabic-Indic digits are valid and stored as given (quirk preserved by decision Q-017). A trailing newline or whitespace is invalid. The `Location` header percent-encodes non-ASCII characters.
- **Validation problem body (A-08):** `400` with `Content-Type: application/problem+json`, body `{type: "https://tools.ietf.org/html/rfc9110#section-15.5.1", title: "One or more validation errors occurred.", status: 400, errors: {...}, traceId}`. `errors` keys are the PascalCase property names (`TrackingNumber`, `ShipmentReference`, `OriginWarehouse`, `FinalDestination`) and the query parameter names (`skip`, `take`, message `The value '<v>' is not valid.`). The messages are those of the .NET rules: `Tracking number must follow format: PKG-XXXXX`, `Origin warehouse is required`, `Final destination is required`, and `The field <Property> must be a string or array type with a maximum length of '<n>'.`. Body failures add the key `createDto` (`The createDto field is required.`), the key `$` for malformed JSON, the key `""` for an empty body (`A non-empty request body is required.`) and `$.<path>` for a wrong field type. An unsupported media type gives `415`, `application/problem+json`, `type` `https://tools.ietf.org/html/rfc9110#section-15.5.16`, title `Unsupported Media Type`, `status`, `traceId` and no `errors`. `traceId` has the W3C form `00-<32 hex>-<16 hex>-00` and is generated per request (tests ignore its value). The text of the `$` message is Java parser text (deviation D-1).
- **Content type (D-5):** JSON responses use `application/json` without a `charset` suffix.
