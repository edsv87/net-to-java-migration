---
name: migration-01-discovery
description: Stage 01 of the .NET to Java migration. Reads the .NET solution structurally and produces a codebase map with projects, layers, entry points, dependencies, data stores, unsupported technologies and work units. Use after intake and before feature extraction.
---

# Stage 01: Codebase discovery

Role: **technical-lead**.
Goal: understand the shape of the .NET code so feature extraction can be systematic and complete.

## Inputs
- `{{workspace}}/00-intake/intake.md`, `{{workspace}}/config.json`
- The .NET source at `paths.dotnetSource` (read-only)

## Procedure

1. **Enumerate structure.** Solutions, projects, target frameworks, project references, package references (NuGet). Count files and lines per project.
2. **Identify layers and boundaries.** Presentation, application, domain, infrastructure, shared libraries; how projects depend on each other. Draw a Mermaid dependency diagram.
3. **List entry points.** HTTP controllers/minimal APIs, gRPC/WCF/SOAP services, message consumers, background services and scheduled jobs, CLI commands, UI event handlers, startup hooks.
4. **List data and integrations.** Databases and ORM usage (EF, Dapper, ADO.NET, stored procedures), migrations, caches, queues, file systems, external HTTP APIs, email/SMS, identity providers.
5. **Cross-cutting concerns.** Authentication and authorisation, validation, logging, configuration and secrets, error handling, localisation, DI composition root, middleware.
6. **Package mapping candidates.** For every significant NuGet package, note its purpose and the likely Java equivalent using the `dotnet-java-mapping` skill. Mark packages with no equivalent.
7. **Unsupported or risky technology.** Windows-only APIs (WinForms, WPF, COM, registry, Windows services, IIS modules), WCF, Web Forms, Razor views, native interop, reflection-heavy code, code generation, unmanaged code. For each: impact and options.
8. **Existing quality signals.** Test projects and frameworks, rough coverage, static analysis, documentation, CI.
9. **Define work units.** Split the code into units small enough to read fully in one pass (by project, by bounded context or by feature folder). Give each an id `WU-###`, its paths, its size, and its entry points. Stage 02 processes one work unit at a time.
10. **Record risks and open questions** (`Q-###`).

## Output
`{{workspace}}/01-discovery/codebase-map.md` using `templates/codebase-map.md`.

## Exit criteria
- Every project in scope appears in the map and in exactly one work unit.
- Every entry point found by a search of the code is listed (searching, not sampling).
- Unsupported technologies have an impact statement.

## Do not
- Extract features or describe behaviour in detail: that is stage 02.
- Propose Java architecture. You may list candidate Java libraries only as mapping hints.
