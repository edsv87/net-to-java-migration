# ADR-010: Hand-written plain-text health endpoint

- **Status:** accepted (approved by the human, 2026-11-20); amended 2026-11-23 (A-06)
- **Date:** 2026-11-20
- **Related:** F-007, C-001

## Context
`GET /health` returns the plain text `Healthy` with `200` when the database is reachable, and (framework default) `Unhealthy` with `503` otherwise. Platform health probes use it. Spring Boot Actuator exposes health as JSON (`{"status":"UP"}`) under `/actuator/health` by default.

## Options considered
1. **A small controller that checks the `DataSource` and returns the text and status (plain option).**
2. Actuator with the path remapped to `/health`; the body would be JSON.
3. Actuator plus a custom response writer.

## Decision
Option 1: a controller method that opens a connection from the `DataSource`, checks it is valid within a short timeout and answers `200 Healthy` or `503 Unhealthy`. It is excluded from the OpenAPI document and open to anonymous callers. With the in-memory store it reports healthy while that store works.

## Consequences
- The body and status codes match the .NET contract and the existing test (`HealthCheck_ReturnsHealthy` expects the text `Healthy`).
- No Actuator dependency and no extra management endpoints exposed.
- Option 2 changes the body format; option 3 needs more code than option 1.

## Amendment (A-06, stage 05 reference run, approved 2026-11-23)
Evidence: `05-test-strategy/test-strategy.md` (RR-11). Where this section differs from the text above, this section applies.

- Both the `200` and the `503` responses use `Content-Type: text/plain` without a charset and carry `Cache-Control: no-store, no-cache`, `Pragma: no-cache` and `Expires: Thu, 01 Jan 1970 00:00:00 GMT`.
