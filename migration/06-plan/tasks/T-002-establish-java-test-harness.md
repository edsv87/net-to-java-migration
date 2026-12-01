---
id: T-002
title: Establish Java test harness
owner: qa-engineer
status: todo
wave: 1
parallel: false
depends_on: [T-001]
traces: [C-007, F-001, F-011]
---

# T-002: Establish Java test harness

## Goal
Create reusable Java test infrastructure matching Stage 05: synthetic auth, fixed UTC clock, Testcontainers PostgreSQL support, seeded sample data helpers and naming conventions.

## Scope
- In scope:
  - Test profile/configuration for synthetic database/auth values.
  - Fixed UTC `Clock` test configuration.
  - Testcontainers PostgreSQL base/support class for integration/parity tests.
  - MockMvc/Spring Security test helpers for anonymous and authenticated requests.
  - Seed helpers matching `CustomWebApplicationFactory` sample data.
  - Documentation in test resources or task notes explaining when to use `*Test`, `*IT`, and `*ParityIT`.
- Out of scope:
  - Feature-specific assertions and endpoint implementation.

## Inputs
`migration/05-test-strategy/test-strategy.md`, `source\AiToolkitNetApi.Tests\CustomWebApplicationFactory.cs`, ADR-005.

## Approach notes
All data is synthetic. Do not store real tokens or secrets. The harness must support explicit anonymous and authenticated modes to avoid repeating the .NET test-auth ambiguity from Q-013.

## Definition of done
- [ ] Test profile and helper classes exist under `java\src\test`.
- [ ] Synthetic auth can create anonymous and authenticated requests with principal name `TestUser`.
- [ ] Fixed UTC clock can be injected into tests.
- [ ] Testcontainers PostgreSQL support starts isolated databases without developer-installed PostgreSQL.
- [ ] Seed helper creates two sample entities named `Test Entity 1` and `Test Entity 2`.
- [ ] Minimal harness tests prove the helpers work.
- [ ] Formatter check passes.
- [ ] Build and all tests pass.
- [ ] CRAP check on changed files passes or is not applicable for test-only helpers.
- [ ] Coverage of touched production code meets the project minimum.
- [ ] Task log below is filled in.

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
