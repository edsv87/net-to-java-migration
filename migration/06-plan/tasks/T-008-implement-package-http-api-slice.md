---
id: T-008
title: Implement package HTTP API slice
owner: software-developer
status: todo
wave: 4
parallel: false
depends_on: [T-003, T-004, T-007]
traces: [C-002, C-003, C-004, C-005, F-002, F-003, F-008, F-009, F-010]
---

# T-008: Implement package HTTP API slice

## Goal
Expose package registration, public tracking, protected id lookup and protected listing over HTTP with contract tests matching .NET controller behaviour.

## Scope
- In scope:
  - `POST /api/packages` protected registration.
  - `GET /api/packages/track/{trackingNumber}` public tracking.
  - `GET /api/packages/{id}` protected id lookup.
  - `GET /api/packages?skip=&take=` protected list.
  - DTO validation, controller status codes and `ErrorResponseDto` bodies for invalid, duplicate, missing and unexpected package paths.
  - Ported package registration/tracking/list tests and new integration coverage for get-by-id and negative paging characterization.
- Out of scope:
  - Sample endpoints and infrastructure.

## Inputs
Stage 02 F-002/F-003/F-008/F-009/F-010 plus Q-015/Q-016/Q-020/Q-022; `source\AiToolkitNetApi\Controllers\PackagesController.cs`; `source\AiToolkitNetApi\Models\DTOs\PackageDtos.cs`; `source\AiToolkitNetApi.Tests\Integration\PackageRegistrationTests.cs`.

## Approach notes
Public tracking remains unauthenticated. Do not add new validation for negative paging unless parity capture or human approval requires it. Preserve both framework validation and custom error paths where source behaviour exposes both.

## Definition of done
- [ ] Package controllers/routes are implemented in `com.aitoolkitnetapi.api`.
- [ ] Protected package routes reject anonymous requests and accept authenticated synthetic requests.
- [ ] Ported tests cover valid create, custom tracking `PKG-99999`, invalid tracking, duplicate tracking, missing required fields, public tracking success/missing, list and pagination.
- [ ] New tests cover protected get-by-id success/missing and negative `skip`/`take` behaviour or escalation if framework behaviour diverges.
- [ ] Error bodies/status codes match the .NET source.
- [ ] Behaviour matches the .NET source; deviations, if any, are logged and approved.
- [ ] Formatter check passes.
- [ ] Build and all tests pass.
- [ ] CRAP check on changed files passes.
- [ ] Coverage of touched code meets the project minimum.
- [ ] Task log below is filled in.

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
