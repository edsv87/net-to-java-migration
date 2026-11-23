---
id: T-018
title: OpenAPI document
owner: software-developer
status: todo
wave: 7
parallel: false
depends_on: [T-013, T-014, T-016]
traces: [C-001, C-005]
---

# T-018: OpenAPI document

## Goal
An OpenAPI document that describes the existing contract (approved addition, Q-007).

## Scope
- In scope:
  - Dependency: the springdoc API module (no UI), with justification
  - `/v3/api-docs` published by default, switchable with `openapi.enabled`, open to anonymous callers
  - Annotations describing the success and error responses (`201`, `400`, `401`, `404`, `409`, `500`) and body shapes; `/health` and error handlers hidden
- Out of scope:
  - A Swagger UI
  - Any behaviour change

## Inputs
- `migration/04-architecture/adr/ADR-011-*.md`
- `migration/04-architecture/architecture.md` section 6

## Approach notes
- Annotations must not change behaviour. If an annotation needs a code change, stop and ask.

## Definition of done
- [ ] A test parses the document and asserts exactly these paths and methods: `POST` and `GET` on `/api/packages`, `GET /api/packages/track/{trackingNumber}`, `GET /api/packages/{id}`, `GET /api/status`, `GET /api/status/ping`, and no `/health` and no sample endpoints
- [ ] A test shows that the document disappears when `openapi.enabled=false`
- [ ] The document is reachable without a token
- [ ] All existing tests still pass unchanged
- [ ] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [ ] `./mvnw verify` is green (unit, slice and integration tests)
- [ ] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [ ] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [ ] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
