# Intake

Status: approved by human on 2026-11-20

## Scope
- Source path: `source/`
- In scope (solutions/projects): `AiToolkitNetApi.slnx` with `AiToolkitNetApi` (ASP.NET Core Web API) and `AiToolkitNetApi.Tests` (xUnit). *(assumption: whole solution, as the project is small)*
- Out of scope: none stated. Build output and IDE folders under `source/` (`bin/`, `obj/`, `.vs/`) are ignored.
- Reason for migration / success definition: not stated. *(assumption: a Java implementation that behaves like the .NET API, proven by tests, with coverage at least 90% and CRAP at most 8.0)*

## Source snapshot
- .NET runtime(s): .NET 10 (`net10.0`), nullable reference types and implicit usings enabled.
- Solutions and projects found: `source/AiToolkitNetApi.slnx`; `AiToolkitNetApi` (Sdk.Web) and `AiToolkitNetApi.Tests` (xUnit, references the API project).
- Approximate size: 2 projects, 23 C# files, about 2,000 lines of C# (about 1,150 in the API including 278 generated migration lines, about 850 in tests).
- Structure: Controllers (`Packages`, `Sample`, `Status`), Services, Repositories, `Data/ApplicationDbContext`, `Models` and DTOs, `Options` (`AuthOptions`, `DatabaseOptions`), one EF Core migration (`AddPackageEntity`), `Program.cs` composition root.
- Notable packages: JwtBearer, EF Core 10 with Npgsql (PostgreSQL), EF Core InMemory, EF Core health checks.
- Test stack: xUnit, FluentAssertions, NSubstitute, `WebApplicationFactory` (`CustomWebApplicationFactory`), coverlet. Unit tests: `PackageServiceTests`. Integration tests: `HealthCheckTests`, `PackageRegistrationTests`, `SampleControllerTests`, `StatusControllerTests`.
- Documentation: no README or docs found inside `source/`.
- Secret-like values: `source/AiToolkitNetApi/appsettings.json` contains `Database:ConnectionString` and `Auth:Secret` entries. They look like placeholders. They are not copied into any artifact; see Q-003.

## Target decisions
| Item | Decision | Source (human / default / assumption) |
|---|---|---|
| Java version | 21 | human |
| Framework | Spring Boot | default (assumption) |
| Build tool | Maven | required by CRAP tool |
| Packaging | jar | default (assumption) |
| Architecture mode | mirror | human |
| Requirements stage (03) | skipped | human |

## Architecture constraints
None hard. Mirror mode applies: keep the .NET layering (controllers, services, repositories, data context, options) and express it in idiomatic Java. Stage 04 documents it in full and records the mirror decision as ADR-001.

Consideration for stage 04 (from Q-003, human, tentative): offer anonymous authentication for local runs and testing. If adopted it must be limited to an explicit local/test profile, off by default and impossible to enable in deployed environments, and it is a deliberate difference from the .NET behaviour, so it needs an ADR and an entry in `07-implementation/deviations.md` with human approval.

## Infrastructure
- Target platform: Azure *(human, Q-001)*. Stage 04 chooses the specific services (container hosting, PostgreSQL hosting, secrets, identity) and records them as ADRs.
- IaC tool: Terraform *(default, assumption)*, using the Azure provider
- CI: GitHub Actions *(default, assumption)*
- Containers: Docker, with a local Docker Compose environment *(default, assumption)*
- Data stores / external services: PostgreSQL (existing schema from the EF migration); an external OIDC identity provider for JWT validation, not yet available (Q-003).
- Environments: local plus an Azure environment. Further environments are not defined yet.

## Non-functional needs
None beyond current behaviour *(human, Q-002)*: no new performance, availability or compliance targets.

## Behaviour reference
- Can the .NET app be run to capture reference behaviour? Yes, against a disposable local PostgreSQL database *(human)*.
- Test data available? Existing xUnit tests use the EF InMemory provider with synthetic data. No other data identified.
- The source tree is read-only; any run must not write into `source/` (see the source-immutability guardrail).

## Approval gates
Stages requiring approval: 00, 04, 06 *(config default, unchanged)*.

## Assumptions
1. Whole solution is in scope.
2. Spring Boot, jar packaging, Terraform (Azure provider), Docker and GitHub Actions as defaults.
3. The existing PostgreSQL schema (EF migration `AddPackageEntity`) is reused and managed from Java with a schema migration tool (decided in stage 04).
4. External API contracts (routes, payloads, status codes, auth rules) stay the same.

## Open questions
| ID | Question | Impact | Owner |
|---|---|---|---|
| Q-001 | Which cloud or hosting platform should the infrastructure target? | Stage 04 infrastructure design, stage 06 IaC tasks | resolved: Azure |
| Q-002 | Are there performance, availability, security or compliance requirements beyond current behaviour? | Stage 04 non-functional design | resolved: none |
| Q-003 | Is there a real identity provider and secret store for the Java service? | Security design and parity tests for authentication | partly resolved: no identity provider yet, so JWT settings stay configurable placeholders; consider anonymous authentication for local runs and testing (see Architecture constraints). Stage 04 decides and needs approval for the deviation. |
| Q-004 | Java groupId and base package name. Proposed default: `com.example.aitoolkit`. | Package layout in stage 04 and all code | resolved: use `com.example.aitoolkit` (human, 2026-11-20) |

## Decisions after approval
Recorded during stage 01 discovery (human answers, 2026-11-20). They refine the approved intake and apply to every later stage.

| ID | Decision |
|---|---|
| Q-005 | Existing .NET tests were run from a scratch copy outside the repository (`source/` untouched). Baseline: 30 tests, 25 pass, 5 fail, all 5 in `SampleControllerTests`. The 24 in-scope tests pass. |
| Q-006 | Scope narrowed: `SampleController`, `SampleEntity`, the `SampleEntities` table, the five `api/sample` endpoints and `SampleControllerTests` are **out of scope** and are not migrated. |
| Q-007 | **Addition approved:** the Java service publishes an OpenAPI document. It must describe the existing API contract and must not change behaviour. |
| Q-008 | **Preserve** the in-memory database fallback (empty or `InMemory` connection string selects a non-durable in-memory store). Stage 04 chooses the Java mechanism. Related to the local anonymous-auth consideration (Q-003). |
| Q-004 | Java groupId and base package: `com.example.aitoolkit`, confirmed by the human. |
