# ADR-009: No interface for the package service; Spring Data repository with offset paging

- **Status:** accepted (approved by the human, 2026-11-20); amended 2026-11-23 (D-4)
- **Date:** 2026-11-20
- **Related:** F-001 to F-004, C-002, C-003

## Context
.NET has `IPackageService` (one implementation, used by one controller) and `IPackageRepository` (one implementation, used by the service and mocked in unit tests). The `no-over-engineering` guardrail forbids an interface with a single implementation unless it sits on an external boundary. Spring Data repositories are interfaces by design. The list endpoint uses an arbitrary row offset (`skip`) and a size (`take`), which `PageRequest` (page number and size) cannot express in general.

## Options considered
1. **Concrete `PackageService`; Spring Data `PackageRepository` interface; a small offset-based `Pageable` (plain option).**
2. Mirror both interfaces.
3. Custom repository fragment with an `EntityManager` query.

## Decision
Option 1.
- `PackageService` is a concrete class injected into the controller. Unit tests mock the repository (a real boundary) and construct the service directly.
- `PackageRepository` is a Spring Data interface with derived queries: find by tracking number, exists by tracking number, and a list query ordered by `CreatedAt` descending. Find by id uses the inherited method.
- Paging uses a tiny `Pageable` implementation carrying offset and limit (about 30 lines). It is used only by the list query. Negative values are rejected with an exception, which the controller maps to `500`, matching the likely .NET behaviour on PostgreSQL (confirmed in stage 05, Q-010).
- `UpdateAsync` (never called) is not ported.
- Records carry the DTOs (`CreatePackageDto`, `PackageResponseDto`, `ErrorResponseDto`); the DTO names are kept so tests and documentation trace to the source.

## Consequences
- Two fewer interfaces than the source with no loss of testability.
- Option 2 rejected: it creates an abstraction with one implementation. Option 3 rejected: more code than a small `Pageable`.

## Amendment (D-4, stage 05 reference run, approved 2026-11-23)
Evidence: `05-test-strategy/test-strategy.md` (RR-09). Where this section differs from the text above, this section applies.

- Confirmed: with PostgreSQL a negative `skip` or `take` gives `500` with `{"error":"An error occurred while retrieving packages","details":null}`; `take=0` gives `[]`; `skip` beyond the data gives `[]`. The `Pageable` rejects negative values for every store, so the in-memory fallback also answers `500`, whereas .NET's in-memory provider is lenient (negative `skip` returns everything, negative `take` returns `[]`). This difference is deviation D-4.
