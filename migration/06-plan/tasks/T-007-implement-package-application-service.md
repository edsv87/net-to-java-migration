---
id: T-007
title: Implement package application service
owner: software-developer
status: todo
wave: 3
parallel: false
depends_on: [T-002, T-003, T-004]
traces: [C-003, C-004, F-008, F-009, F-010]
---

# T-007: Implement package application service

## Goal
Implement package business rules and DTO mapping with unit tests ported from `PackageServiceTests`.

## Scope
- In scope:
  - Package registration use case with custom/generate tracking number, validation, uniqueness check, status `Created`, UTC timestamp, creator fallback and DTO mapping.
  - Package lookup by tracking number and id.
  - Package list mapping with skip/take inputs delegated to persistence.
  - Unit tests for all existing `PackageServiceTests` behaviours plus 100-attempt generation failure and `PKG-99999` generation quirk where feasible.
- Out of scope:
  - HTTP controllers and controller-specific status/error mapping.

## Inputs
Stage 02 F-008/F-009/F-010 plus Q-019; `source\AiToolkitNetApi\Services\PackageService.cs`; `source\AiToolkitNetApi\Models\DTOs\PackageDtos.cs`; `source\AiToolkitNetApi.Tests\Unit\PackageServiceTests.cs`; ADR-001 random/time notes.

## Approach notes
Preserve tracking-number regex `^PKG-\d{5}$`, 100-attempt retry limit, status text `Created`, UTC timestamp behaviour and response omission of `CreatedBy`. Do not assert exact random sequence; test visible contract and retry behaviour.

## Definition of done
- [ ] Package application service and DTO/mapping code are implemented under `com.aitoolkitnetapi.package`.
- [ ] Unit tests cover valid registration, custom tracking, invalid tracking, duplicate tracking, generated uniqueness, 100-attempt failure, lookup by tracking, lookup by id and list mapping.
- [ ] Tests cover creator name and `System` fallback.
- [ ] Tests prove response DTO excludes `CreatedBy`.
- [ ] Behaviour matches the .NET source; deviations, if any, are logged and approved.
- [ ] Formatter check passes.
- [ ] Build and all tests pass.
- [ ] CRAP check on changed files passes.
- [ ] Coverage of touched code meets the project minimum.
- [ ] Task log below is filled in.

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
