---
id: T-003
title: Implement runtime configuration and security baseline
owner: software-developer
status: todo
wave: 1
parallel: false
depends_on: [T-001]
traces: [C-001, C-002, C-005, F-001, F-002, F-003]
---

# T-003: Implement runtime configuration and security baseline

## Goal
Implement startup/configuration, JSON/error conventions, logging baseline and Spring Security route protection needed by all API slices.

## Scope
- In scope:
  - Spring Boot application class and configuration properties mirroring `Database` and `Auth` semantics.
  - Runtime profile rules that fail visibly for missing production configuration and do not silently use in-memory persistence in deployed profiles.
  - Spring Security filter chain preserving anonymous/protected route rules from Stage 02.
  - JWT configuration support for issuer/JWK metadata and symmetric secret mode.
  - Common error DTO shape for package API errors and shared exception mapping where appropriate.
  - Jackson/date/time configuration needed for contract tests.
  - Unit/integration tests for config binding and security route rules where routes exist or via placeholder test endpoints that do not leak into production API.
- Out of scope:
  - Business endpoint implementation beyond security/configuration scaffolding.
  - Real identity-provider credentials.

## Inputs
`migration/04-architecture/architecture.md` sections 3, 4, 7; ADR-001; ADR-004; Stage 02 F-001 through F-003; `source\AiToolkitNetApi\Program.cs`; `source\AiToolkitNetApi\Options\AuthOptions.cs`; `source\AiToolkitNetApi\Options\DatabaseOptions.cs`.

## Approach notes
Do not add roles, scopes or ownership checks not present in the source. Anonymous/protected behaviour must match `[Authorize]` and `[AllowAnonymous]`. Preserve framework/default error paths where the source uses defaults.

## Definition of done
- [ ] Runtime configuration properties and profiles are implemented in packages named by the architecture.
- [ ] Security configuration permits and protects the exact routes listed in the architecture/test strategy.
- [ ] JWT configuration supports configured issuer/audience/authority/secret semantics with externalised secrets.
- [ ] Common error DTO and JSON/date configuration support later contract tests.
- [ ] Tests cover configuration binding, missing required production config, and representative anonymous/protected security behaviour.
- [ ] Behaviour matches the .NET source; deviations, if any, are logged and approved.
- [ ] Formatter check passes.
- [ ] Build and all tests pass.
- [ ] CRAP check on changed files passes.
- [ ] Coverage of touched code meets the project minimum.
- [ ] Task log below is filled in.

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
