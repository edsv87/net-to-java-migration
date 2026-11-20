# Codebase map

## Summary
`AiToolkitNetApi` is a small ASP.NET Core Web API (.NET 10, controller-based) that registers and tracks logistics packages and exposes a demonstration CRUD resource and status endpoints. It uses EF Core with PostgreSQL (Npgsql), JWT bearer authentication and EF Core health checks. It is hosted as a single web process; no background jobs, messaging or outbound integrations were found. About 2,000 lines of C# across 23 files in 2 projects, with 30 automated tests.

All paths below are relative to `source/`.

## Solutions and projects
| Project | Type | Target framework | Files | Lines | Depends on |
|---|---|---|---|---|---|
| `AiToolkitNetApi` | ASP.NET Core Web API (Sdk.Web) | net10.0 | 21 (17 C#, 1 csproj, 3 json) | 1,232 (1,148 C#) | NuGet only |
| `AiToolkitNetApi.Tests` | xUnit test project | net10.0 | 7 (6 C#, 1 csproj) | 878 (846 C#) | `AiToolkitNetApi` |

Solution file: `AiToolkitNetApi.slnx` (2 projects). Nullable reference types and implicit usings are enabled in both projects.

## Dependency diagram
```mermaid
graph TD
  Tests[AiToolkitNetApi.Tests] --> ApiProject
  subgraph ApiProject[AiToolkitNetApi]
    Program[Program.cs composition root] --> Controllers
    Controllers[Controllers] --> Services
    Services --> Repositories
    Repositories --> Data[ApplicationDbContext]
    Controllers -. SampleController bypasses layers .-> Data
    Program --> Options[Options: Auth, Database]
  end
  Data --> PG[(PostgreSQL)]
  Controllers -. JWT validation .-> IdP[Identity provider / symmetric key]
```

## Layers and boundaries
| Layer | Contents | Rule |
|---|---|---|
| Presentation | `Controllers/PackagesController`, `SampleController`, `StatusController` | Attribute-routed (`api/[controller]`). Error mapping is done inside each action with try/catch |
| Application | `Services/IPackageService`, `PackageService` | Used only by `PackagesController` |
| Data access | `Repositories/IPackageRepository`, `PackageRepository`, `Data/ApplicationDbContext` | Repository wraps the `DbContext` for packages |
| Domain / models | `Models/Package`, `SampleEntity`, `Models/DTOs/PackageDtos` | Anonymous data classes; DTOs carry the validation attributes |
| Infrastructure / host | `Program.cs`, `Options/*`, `Migrations/*`, `appsettings*.json` | Composition root, configuration, schema |

The layering is followed for packages (controller to service to repository to context). `SampleController` injects `ApplicationDbContext` directly and has no service or repository.

## Entry points
12 HTTP endpoints found by reading `Program.cs`, all three controllers, and a code search for hosted services, middleware, consumers and outbound clients (none exist).

| Kind | Name | Location | Notes |
|---|---|---|---|
| HTTP POST | `api/packages` | `Controllers/PackagesController.cs:29` | `[Authorize]`; body `CreatePackageDto`; 201, 400, 409, 500 |
| HTTP GET | `api/packages/track/{trackingNumber}` | `Controllers/PackagesController.cs:82` | Anonymous (no attribute) |
| HTTP GET | `api/packages/{id:int}` | `Controllers/PackagesController.cs:115` | `[Authorize]` |
| HTTP GET | `api/packages?skip&take` | `Controllers/PackagesController.cs:150` | `[Authorize]`; take capped at 100 |
| HTTP GET | `api/sample` | `Controllers/SampleController.cs:28` | `[AllowAnonymous]` |
| HTTP GET | `api/sample/{id}` | `Controllers/SampleController.cs:38` | `[Authorize]` |
| HTTP POST | `api/sample` | `Controllers/SampleController.cs:55` | `[Authorize]` |
| HTTP PUT | `api/sample/{id}` | `Controllers/SampleController.cs:68` | `[Authorize]` |
| HTTP DELETE | `api/sample/{id}` | `Controllers/SampleController.cs:98` | `[Authorize]` |
| HTTP GET | `api/status` | `Controllers/StatusController.cs:22` | Anonymous |
| HTTP GET | `api/status/ping` | `Controllers/StatusController.cs:36` | Anonymous |
| HTTP GET | `/health` | `Program.cs:100` | `MapHealthChecks`, EF Core `DbContext` check, anonymous |
| Startup | Top-level program | `Program.cs:10-102` | Registers services, auth, pipeline; no migration or seeding at startup |

No gRPC, WCF/SOAP, message consumers, hosted or scheduled services, or CLI commands exist.

**Scope decision (Q-006, human, 2026-11-20): not migrated.** The five `api/sample` endpoints, `SampleController`, `SampleEntity`, the `SampleEntities` table and `SampleControllerTests` are out of scope. In-scope entry points: 7 HTTP endpoints (4 packages, 2 status, `/health`) plus startup. Stage 02 does not inventory the out-of-scope items except to note the exclusion.

## Data and integrations
| Kind | Technology | Location | Notes |
|---|---|---|---|
| Database | PostgreSQL via `Npgsql.EntityFrameworkCore.PostgreSQL` | `Program.cs:19-32`, `Data/ApplicationDbContext.cs` | Scoped `DbContext`. Falls back to the EF in-memory provider when the connection string is empty or contains `InMemory` |
| Schema | EF Core migration `20260130162434_AddPackageEntity` | `Migrations/` | Tables `Packages` and `SampleEntities`; identity integer keys; `timestamp with time zone`; unique index `IX_Packages_TrackingNumber`; index `IX_SampleEntities_Name`. Migrations are not applied at startup |
| Identity provider | JWT bearer (`Authority`, `Audience`, `Issuer`, optional symmetric `Secret`) | `Program.cs:35-63`, `Options/AuthOptions.cs` | No real provider configured yet (intake Q-003) |
| Health | EF Core `DbContext` health check | `Program.cs:77-78` | |
| External APIs, queues, caches, files, email | none found | | |

## Cross-cutting concerns
- **Authentication:** JwtBearer scheme registered when the `Auth` section binds. When `Secret` is set, tokens are also validated with issuer, audience, lifetime and a symmetric signing key. Otherwise `Authority` metadata is used.
- **Authorisation:** `[Authorize]` / `[AllowAnonymous]` attributes only. No roles, claims policies or fallback policy. Created-by comes from the `Identity.Name` claim, defaulting to `System`.
- **Validation:** DataAnnotations on `CreatePackageDto` (regex, required, max length) via `[ApiController]`; a second regex check and a uniqueness check in `PackageService`.
- **Error handling:** per-action try/catch returning `ErrorResponseDto`; an exception filter on a message substring (`Contains("unique")`); no global exception handler. `SampleController` has no error handling beyond one concurrency catch.
- **Logging:** `ILogger<T>`; levels set in `appsettings*.json`; no custom sinks.
- **Configuration and secrets:** `appsettings.json` and `appsettings.Development.json`, options pattern, standard environment-variable override. `Database` and `Auth` values in both files are placeholders, not real secrets.
- **Middleware order:** HTTPS redirection, authentication, authorisation, controllers, health checks.
- **DI composition root:** `Program.cs`; repository and service are scoped.
- **Not present:** CORS, rate limiting, caching, localisation, API versioning, global exception handling. Swagger registration is commented out ("compatibility issues with .NET 10") while `launchSettings.json` still opens `/swagger`.

## NuGet packages and Java candidates
| Package | Purpose | Java candidate (mapping hint only) | Notes |
|---|---|---|---|
| Microsoft.AspNetCore.Authentication.JwtBearer 10.0.0 | JWT validation | Spring Security OAuth2 Resource Server (Nimbus JOSE) | Symmetric-secret validation also needs a secret-key decoder |
| Microsoft.EntityFrameworkCore 10.0.2 | ORM | Spring Data JPA with Hibernate | |
| Microsoft.EntityFrameworkCore.Design 10.0.2 | Migration tooling | Flyway or Liquibase | Design-time only |
| Microsoft.EntityFrameworkCore.InMemory 10.0.0 | In-memory DB (fallback and tests) | H2, or Testcontainers PostgreSQL | |
| Npgsql.EntityFrameworkCore.PostgreSQL 10.0.0 | PostgreSQL provider | PostgreSQL JDBC driver, Hibernate dialect | |
| Microsoft.Extensions.Diagnostics.HealthChecks.EntityFrameworkCore 10.0.0 | DB health check | Spring Boot Actuator health (database indicator) | |
| (implicit) System.Text.Json | Serialization | Jackson | Property naming and null handling must be matched |
| (implicit) DataAnnotations | Validation | Bean Validation | |
| xunit 2.9.3 | Test framework | JUnit 5 | |
| FluentAssertions 7.0.0 | Assertions | AssertJ | |
| NSubstitute 5.3.0 | Mocking | Mockito | |
| Microsoft.AspNetCore.Mvc.Testing 10.0.0 | Integration host | `@SpringBootTest` with MockMvc or TestRestTemplate | |
| coverlet.collector 6.0.3 | Coverage | JaCoCo | |

No package without a Java equivalent.

## Unsupported or risky technology
| Technology | Where | Impact | Options |
|---|---|---|---|
| None unsupported | | No Windows-only APIs, WCF, Web Forms, Razor views, native interop, unmanaged code or reflection-heavy code | |
| Exception filter on message text | `PackagesController.cs:60` | Behaviour depends on the exact exception message | Port faithfully; stage 02 records the exact mapping |
| Static non-thread-safe `Random` and check-then-insert uniqueness | `PackageService.cs:14,89-110` | Possible race between the exists check and insert; the unique index is the real guard | Record as a quirk in stage 02; do not change silently |
| In-memory DB fallback | `Program.cs:24-27` | Misconfiguration silently switches to a non-durable store | Preserve in Java (Q-008, human decision); stage 04 chooses the mechanism |

## Existing quality signals
- **Tests:** 30 test methods in `AiToolkitNetApi.Tests`: 9 unit (`PackageServiceTests`) and 21 integration (`PackageRegistrationTests` 10, `SampleControllerTests` 6, `StatusControllerTests` 4, `HealthCheckTests` 1). xUnit, FluentAssertions, NSubstitute and `WebApplicationFactory` with an in-memory database.
- **Test baseline (run 2026-11-20 from a scratch copy, `dotnet test`, .NET SDK 11.0.100 building net10.0):** 30 tests, 25 passed, 5 failed. All 5 failures are in `SampleControllerTests` (`Create`, `GetById`, `Update`, `Delete` `*_WithoutAuth_ReturnsUnauthorized`, and `GetAll_ReturnsListOfEntities`). Cause: `CustomWebApplicationFactory` replaces JWT with a handler that always authenticates, so the "without auth" requests succeed, and the extra entity created by the `Create` test breaks the count assertion in `GetAll`. All 24 tests outside `SampleControllerTests` pass. `SampleController` is out of scope (Q-006), so the failures do not affect the migration.
- **Coverage:** `coverlet.collector` is referenced; no coverage report found. Actual coverage is unknown.
- **Static analysis, `.editorconfig`, CI, Dockerfile, README or other documentation:** none found among tracked files in `source/`.

## Work units
Work units partition the files, so every file belongs to exactly one unit and every project is in exactly one unit. Both are small enough to read in one pass.

| ID | Name | Paths | Size (files / lines) | Entry points |
|---|---|---|---|---|
| WU-001 | AiToolkitNetApi (API) | `AiToolkitNetApi/**` (excluding `bin/`, `obj/`) | 21 / 1,232 | all 12 HTTP endpoints plus startup |
| WU-002 | AiToolkitNetApi.Tests (existing tests, behaviour evidence) | `AiToolkitNetApi.Tests/**` (excluding `bin/`, `obj/`) | 7 / 878 | none (tests) |

Suggested reading order inside WU-001 for stage 02, not binding:
1. Package management: `PackagesController`, `IPackageService`, `PackageService`, `IPackageRepository`, `PackageRepository`, `Package`, `PackageDtos` (about 530 lines).
2. Sample and status: `SampleController`, `StatusController`, `SampleEntity` (about 170 lines).
3. Platform and cross-cutting: `Program.cs`, `Options/*`, `ApplicationDbContext`, `Migrations/*`, `appsettings*.json`, `launchSettings.json`, csproj (about 540 lines).

Solution file `AiToolkitNetApi.slnx` is structural and belongs to neither unit.

## Risks and open questions
| ID | Item | Impact | Owner |
|---|---|---|---|
| Q-005 | Do the existing tests pass? | Reliability of the existing tests as parity evidence (stage 05) | resolved: run from a scratch copy, 25 of 30 pass; the 5 failures are all in `SampleControllerTests` (out of scope). The 24 in-scope tests pass and are usable as parity evidence |
| Q-006 | Should `SampleController` and `SampleEntity` be migrated? | Scope of inventory, architecture and plan | resolved: no, out of scope |
| Q-007 | Should the Java service publish an OpenAPI document (Swagger is disabled in .NET)? | Stage 04 contract design | resolved: yes. This is an approved addition, not a behaviour change; stage 04 records it in an ADR and stage 05 covers it with a test |
| Q-008 | Preserve the in-memory database fallback (empty or `InMemory` connection string) in Java? | Stage 04 and test strategy; links to Q-003 anonymous local auth | resolved: yes, preserve. Stage 04 chooses the mechanism |
