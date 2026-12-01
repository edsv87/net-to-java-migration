---
id: T-006
title: Implement sample entity API slice
owner: software-developer
status: todo
wave: 3
parallel: false
depends_on: [T-002, T-003, T-004]
traces: [C-002, C-004, C-005, F-002, F-003, F-006, F-007]
---

# T-006: Implement sample entity API slice

## Goal
Implement the sample entity HTTP API and tests, keeping it in scope as approved architecture until a human explicitly removes it.

## Scope
- In scope:
  - `GET /api/sample` public list endpoint.
  - Protected `GET /api/sample/{id}`, `POST /api/sample`, `PUT /api/sample/{id}`, `DELETE /api/sample/{id}`.
  - Response/status behaviours: 200 list/get, 201 create with location, 204 update/delete, 400 id mismatch, 404 missing entity.
  - Ported unauthorized/list tests and new specification tests for successful authenticated CRUD and error paths.
- Out of scope:
  - Package endpoints and business rules.

## Inputs
Stage 02 F-006/F-007 plus Q-013/Q-018/Q-021; `source\AiToolkitNetApi\Controllers\SampleController.cs`; `source\AiToolkitNetApi\Models\SampleEntity.cs`; `source\AiToolkitNetApi.Tests\Integration\SampleControllerTests.cs`; test strategy F-006/F-007 rows.

## Approach notes
Do not add paging, filters, roles, ownership checks or extra validation. Use explicit anonymous and authenticated tests to avoid the source test-auth ambiguity.

## Definition of done
- [ ] Sample endpoints are implemented in `com.aitoolkitnetapi.api` using persistence from T-004.
- [ ] Anonymous list returns the seeded two-entity parity data in tests.
- [ ] Protected operations reject anonymous requests and accept authenticated synthetic requests.
- [ ] Tests cover successful get/create/update/delete plus id mismatch and not-found paths.
- [ ] Behaviour matches the .NET source; deviations, if any, are logged and approved.
- [ ] Formatter check passes.
- [ ] Build and all tests pass.
- [ ] CRAP check on changed files passes.
- [ ] Coverage of touched code meets the project minimum.
- [ ] Task log below is filled in.

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
