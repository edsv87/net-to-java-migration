# ADR-001: Mirror the .NET architecture in Java

- **Status:** accepted (approved by the human, 2026-11-20)
- **Date:** 2026-11-20
- **Related:** all features, intake `architecture.mode = mirror`, C-001 to C-005

## Context
Intake chose `mirror` with no hard constraints. The .NET system is a single deployable with a layered structure: controllers, one application service, one repository over a data context, options classes, and a composition root (`Program.cs`). Behaviour must be preserved (guardrail).

## Options considered
1. **Mirror (plain option):** one deployable, same layers and boundaries, same data model and API contract, expressed with Java and Spring conventions.
2. Restructure into package-by-feature or hexagonal ports and adapters.
3. Split into several services.

## Decision
Option 1. One Maven module, one Spring Boot application, layers matching the source: web (controllers and DTOs), service, persistence, plus a security component and a platform/configuration component that replace the .NET composition root and options.

Two deviations from a literal mirror are recorded as separate ADRs because the guardrails demand a justification for any abstraction: the .NET `IPackageService` interface is not carried over (ADR-009), and `Package` becomes `PackageEntity` (ADR-003).

## Consequences
- Low migration risk and easy comparison with the source during parity testing.
- No new pattern, layer or service is introduced. Option 2 and 3 were rejected: no requirement, constraint or measured problem calls for them.
- If the system grows, restructuring is a separate decision with its own ADR.
