# Codebase map

## Summary
`AiToolkitNetApi` is a small ASP.NET Core Web API hosted by `Program.cs` with MVC controllers, JWT bearer authentication, EF Core persistence, PostgreSQL support through Npgsql, an in-memory fallback/test database, and EF migrations. The in-scope source has no `.sln`; it contains one application project and one xUnit test project. Excluding `bin` and `obj`, the application project has 22 files / 17 C# files / 1,148 C# lines, and the test project has 7 files / 6 C# files / 846 C# lines.

## Solutions and projects
| Project | Type | Target framework | Files | Lines | Depends on |
|---|---|---|---|---|---|
| `AiToolkitNetApi` | ASP.NET Core Web API (`Microsoft.NET.Sdk.Web`) | `net10.0` | 22 files, 17 C# | 1,148 C# lines | none |
| `AiToolkitNetApi.Tests` | xUnit test project (`Microsoft.NET.Sdk`, `IsTestProject=true`) | `net10.0` | 7 files, 6 C# | 846 C# lines | `AiToolkitNetApi` |

No `.sln` files were found under `source`.

## Dependency diagram
```mermaid
graph TD
  Tests["AiToolkitNetApi.Tests"] --> Web["AiToolkitNetApi Web API"]
  Web --> Controllers["Controllers"]
  Controllers --> Services["Services"]
  Controllers --> DbContext["ApplicationDbContext"]
  Services --> Repositories["Repositories"]
  Repositories --> DbContext
  DbContext --> Models["Models / DTOs"]
  Web --> Options["Options / configuration"]
  Web --> Auth["JWT bearer auth"]
  Web --> Health["Health checks"]
```

## Layers and boundaries
- Presentation/API: `Controllers\*.cs`, routed through `app.MapControllers()` in `Program.cs`. Controllers own HTTP routing, status-code mapping, authorization attributes, and API DTO usage.
- Application/service: `Services\IPackageService.cs` and `Services\PackageService.cs`. Package business orchestration lives here and depends on the package repository abstraction.
- Domain/data model: `Models\Package.cs`, `Models\SampleEntity.cs`, and `Models\DTOs\PackageDtos.cs`. Entities and DTOs are simple mutable classes with DataAnnotations on request DTOs.
- Infrastructure/data access: `Data\ApplicationDbContext.cs`, `Repositories\*.cs`, and `Migrations\*.cs`. EF Core maps entities, indexes, and PostgreSQL-compatible migrations.
- Composition root/cross-cutting: `Program.cs` configures options, EF provider selection, JWT bearer auth, authorization, DI lifetimes, MVC controllers, health checks, HTTPS redirection, and middleware order.
- Tests: `AiToolkitNetApi.Tests` depends on the application and uses `CustomWebApplicationFactory` to replace auth and EF configuration with test doubles/in-memory persistence.

Dependencies flow from controllers to services/repositories/data. The test project depends on the app project; the app project has no project references.

## Entry points
| Kind | Name | Location | Notes |
|---|---|---|---|
| Host startup | ASP.NET Core application builder | `source\AiToolkitNetApi\Program.cs:10` | `WebApplication.CreateBuilder(args)` composition root. |
| Startup hook | MVC controller endpoint registration | `source\AiToolkitNetApi\Program.cs:99` | `app.MapControllers()` registers attribute-routed controllers. |
| Health HTTP | `GET /health` | `source\AiToolkitNetApi\Program.cs:100` | EF-backed health check. |
| HTTP | `POST /api/packages` | `source\AiToolkitNetApi\Controllers\PackagesController.cs:29` | Requires `[Authorize]`; creates a package. |
| HTTP | `GET /api/packages/track/{trackingNumber}` | `source\AiToolkitNetApi\Controllers\PackagesController.cs:82` | Public package tracking lookup. |
| HTTP | `GET /api/packages/{id:int}` | `source\AiToolkitNetApi\Controllers\PackagesController.cs:115` | Requires `[Authorize]`; package lookup by ID. |
| HTTP | `GET /api/packages?skip=&take=` | `source\AiToolkitNetApi\Controllers\PackagesController.cs:150` | Requires `[Authorize]`; paged package list with max `take` cap. |
| HTTP | `GET /api/sample` | `source\AiToolkitNetApi\Controllers\SampleController.cs:28` | `[AllowAnonymous]`; lists sample entities. |
| HTTP | `GET /api/sample/{id}` | `source\AiToolkitNetApi\Controllers\SampleController.cs:38` | Requires `[Authorize]`; sample lookup. |
| HTTP | `POST /api/sample` | `source\AiToolkitNetApi\Controllers\SampleController.cs:55` | Requires `[Authorize]`; creates sample entity. |
| HTTP | `PUT /api/sample/{id}` | `source\AiToolkitNetApi\Controllers\SampleController.cs:68` | Requires `[Authorize]`; updates sample entity. |
| HTTP | `DELETE /api/sample/{id}` | `source\AiToolkitNetApi\Controllers\SampleController.cs:98` | Requires `[Authorize]`; deletes sample entity. |
| HTTP | `GET /api/status` | `source\AiToolkitNetApi\Controllers\StatusController.cs:22` | Public status object with UTC timestamp/version. |
| HTTP | `GET /api/status/ping` | `source\AiToolkitNetApi\Controllers\StatusController.cs:36` | Public ping response. |

Searches found no minimal API route handlers (`app.MapGet`/`MapPost` etc.), gRPC services, WCF/SOAP services, message consumers, background services, scheduled jobs, CLI commands, or UI event handlers.

## Data and integrations
| Kind | Technology | Location | Notes |
|---|---|---|---|
| Database ORM | EF Core `DbContext` | `source\AiToolkitNetApi\Data\ApplicationDbContext.cs:9` | Maps `SampleEntities` and `Packages`. |
| Database provider | PostgreSQL via Npgsql EF Core provider | `source\AiToolkitNetApi\Program.cs:30` | Used when configured connection string is non-empty and does not contain `InMemory`. |
| In-memory database | EF Core InMemory | `source\AiToolkitNetApi\Program.cs:26`, `source\AiToolkitNetApi.Tests\CustomWebApplicationFactory.cs:68` | Fallback/default and test provider. |
| Migrations | EF Core migrations for PostgreSQL | `source\AiToolkitNetApi\Migrations\20260130162434_AddPackageEntity.cs:10` | Creates `Packages` and `SampleEntities`, unique index on `Packages.TrackingNumber`, index on `SampleEntities.Name`. |
| Configuration | `appsettings*.json`, options pattern | `source\AiToolkitNetApi\Options\DatabaseOptions.cs:6`, `source\AiToolkitNetApi\Options\AuthOptions.cs:6` | Database and auth config bound by section name. Values include connection/auth placeholders and must move to secret/config stores in Java. |
| Identity provider | JWT bearer authority/audience/issuer/secret config | `source\AiToolkitNetApi\Program.cs:41` | External identity provider details are configuration-driven and unknown from source. |
| Health integration | EF Core health check | `source\AiToolkitNetApi\Program.cs:77` | Checks `ApplicationDbContext`. |
| External HTTP APIs | none found | search-backed | Only test clients use `HttpClient`. |
| Queues/caches/email/files | none found | search-backed | No Redis/cache, queue, email, or file-system integration patterns found in application source. |

## Cross-cutting concerns
- Authentication: JWT bearer configured in `Program.cs:41` using `AuthOptions`; token validation parameters are configured when a shared secret is present.
- Authorisation: `builder.Services.AddAuthorization()` in `Program.cs:65`; controller actions use `[Authorize]` and `[AllowAnonymous]`.
- Validation: MVC model validation plus DataAnnotations on `CreatePackageDto`, including tracking-number regex, required fields, and max lengths.
- Logging: built-in `ILogger<T>` injected into controllers; package controller logs success, warnings, and errors.
- Configuration and secrets: `Database` and `Auth` sections in `appsettings.json` and `appsettings.Development.json`; values should be treated as environment/secret-store configuration during migration.
- Error handling: controller-local `try`/`catch` maps exceptions to `400`, `404`, `409`, and `500`; no global exception handler was found.
- DI composition root: `Program.cs` registers `ApplicationDbContext`, `IPackageRepository -> PackageRepository`, `IPackageService -> PackageService`, controllers, auth, authorization, and health checks.
- Middleware: `UseHttpsRedirection`, `UseAuthentication`, `UseAuthorization`, `MapControllers`, `MapHealthChecks`; order must be preserved.
- Localisation: no localisation/globalisation APIs or resource files found.
- Swagger/OpenAPI: commented-out Swagger/API explorer code in `Program.cs`; launch settings still point to `swagger`.

## NuGet packages and Java candidates
| Package | Purpose | Java candidate | Notes |
|---|---|---|---|
| `Microsoft.AspNetCore.Authentication.JwtBearer` | JWT bearer authentication | Spring Security OAuth2 Resource Server / JWT support | Preserve issuer, audience, HTTPS metadata, secret/key validation, and authorization defaults. |
| `Microsoft.EntityFrameworkCore` | ORM, `DbContext`, LINQ queries, migrations model | Spring Data JPA with Hibernate | Watch EF tracking, query translation, transactions, null handling, ordering, and DateTime mapping. |
| `Microsoft.EntityFrameworkCore.Design` | EF design-time tooling/migrations | Flyway or Liquibase for Java migrations | Migration strategy must be chosen during architecture; do not rely on runtime schema generation. |
| `Microsoft.EntityFrameworkCore.InMemory` | Test/default in-memory database provider | H2 for integration tests, or Spring test configuration with repository fakes where behaviour matches | EF InMemory differs from relational databases; parity tests should prefer relational semantics when database behaviour matters. |
| `Npgsql.EntityFrameworkCore.PostgreSQL` | PostgreSQL EF provider | PostgreSQL JDBC driver + Hibernate dialect / Spring Data JPA | Existing schema/migration types should inform SQL/NoSQL decision. |
| `Microsoft.Extensions.Diagnostics.HealthChecks.EntityFrameworkCore` | DB-backed health endpoint | Spring Boot Actuator health indicators | Preserve `/health` contract if externally visible. |
| `coverlet.collector` | .NET coverage collection | JaCoCo | Required by migration quality gate. |
| `FluentAssertions` | Fluent test assertions | AssertJ | Preserve assertion intent in migrated tests. |
| `Microsoft.AspNetCore.Mvc.Testing` | In-process web integration testing | `@SpringBootTest` with MockMvc/TestRestTemplate/WebTestClient | Test auth and database overrides need equivalent Spring test setup. |
| `Microsoft.NET.Test.Sdk` | .NET test runner infrastructure | Maven Surefire/Failsafe | Maven is required by the CRAP tool. |
| `NSubstitute` | Mocking/substitution in unit tests | Mockito | Used by `PackageServiceTests`. |
| `xunit` | Unit/integration test framework | JUnit 5 | Map `[Fact]` tests to JUnit tests. |
| `xunit.runner.visualstudio` | IDE/test runner integration | Maven Surefire/JUnit Platform IDE integration | No direct runtime equivalent needed. |

## Unsupported or risky technology
| Technology | Where | Impact | Options |
|---|---|---|---|
| Hard-coded/placeholder auth and database config in appsettings | `source\AiToolkitNetApi\appsettings.json`, `source\AiToolkitNetApi\appsettings.Development.json` | Risk of leaking or incorrectly porting secrets/config values; Java migration must not commit real secrets. | Use Spring configuration properties with environment variables/Azure secret store; preserve keys semantically, not literal sensitive values. |
| EF Core provider switch to InMemory based on connection-string contents | `source\AiToolkitNetApi\Program.cs:24` | InMemory behaviour can differ from PostgreSQL; silent query/constraint differences can affect parity. | Use explicit Spring profiles/test configuration; prefer relational test database where constraints/query behaviour matter. |
| EF Core migrations and PostgreSQL-specific identity annotations | `source\AiToolkitNetApi\Migrations\20260130162434_AddPackageEntity.cs`, designer/snapshot files | Migration tooling is not directly reusable in Java; PostgreSQL-specific schema choices affect database selection. | Convert to Flyway/Liquibase if SQL database remains; document any approved NoSQL deviation in architecture. |
| `DateTime.UtcNow` in API responses/entities | `source\AiToolkitNetApi\Controllers\StatusController.cs:27`, `source\AiToolkitNetApi\Models\*.cs`, `source\AiToolkitNetApi\Services\PackageService.cs:53` | Java date/time type and JSON format defaults can change observable responses. | Use `Clock` plus `Instant`/`OffsetDateTime` mapping; configure Jackson date serialization to match .NET contract. |
| Static shared `Random` for tracking-number generation | `source\AiToolkitNetApi\Services\PackageService.cs:12` | Java random generation can differ; uniqueness loop and failure behaviour must be preserved or explicitly deviated. | Reproduce format/attempt semantics and test output shape/failure path; do not require identical random sequence unless parity tests define it. |
| Commented Swagger configuration with launch URL `swagger` | `source\AiToolkitNetApi\Program.cs:81`, `source\AiToolkitNetApi\Properties\launchSettings.json` | Tooling/launch behaviour is inconsistent; documentation endpoint may be expected but disabled. | Record as an open question; architecture/design should decide whether to provide OpenAPI using springdoc-openapi. |

Strict searches found no WinForms, WPF, Web Forms, COM, registry, native interop, unsafe code, WCF/SOAP, Razor views, SignalR, gRPC, background services, scheduled jobs, queues, Redis/cache, email, or reflection-heavy dynamic loading.

## Existing quality signals
- Tests: source test project has 6 C# source files and 30 `[Fact]` tests excluding `bin`/`obj`.
- Test levels: unit tests for `PackageService`; integration tests for package registration/tracking/listing, sample CRUD authorization behaviour, status endpoints, and health check.
- Test infrastructure: `CustomWebApplicationFactory` replaces configuration, authentication, authorization policy, and database provider for integration tests.
- Frameworks/tools: xUnit, FluentAssertions, NSubstitute, `Microsoft.AspNetCore.Mvc.Testing`, EF Core InMemory, coverlet collector.
- Coverage: coverlet package present; no coverage report found during discovery.
- Static analysis: no dedicated analyzer configuration found during discovery beyond nullable reference types enabled.
- Documentation: no Markdown documentation found under `source`; XML comments exist in controllers/classes.
- CI: no `.github\workflows` or `azure-pipelines*.yml` files found in the repository at discovery time.
- Containers: project sets `DockerDefaultTargetOS` to `Linux`; no Dockerfile found under `source`.

## Work units
| ID | Name | Paths | Size (files/lines) | Entry points |
|---|---|---|---|---|
| WU-001 | Web API application | `source\AiToolkitNetApi` | 22 files, 17 C# files, 1,148 C# lines | Host startup, `/health`, all `StatusController`, `SampleController`, and `PackagesController` HTTP endpoints |
| WU-002 | Test suite and parity reference | `source\AiToolkitNetApi.Tests` | 7 files, 6 C# files, 846 C# lines | xUnit tests via `PackageServiceTests`, `PackageRegistrationTests`, `SampleControllerTests`, `StatusControllerTests`, `HealthCheckTests`; `CustomWebApplicationFactory` test host |

Every in-scope project appears in exactly one work unit.

## Risks and open questions
| ID | Item | Impact | Owner |
|---|---|---|---|
| Q-005 | Should Java preserve the current PostgreSQL schema and EF migration semantics, or may architecture choose NoSQL as intake allowed? | Affects persistence model, migration tooling, query semantics, and parity tests. | solutions-architect / human |
| Q-006 | Are the package-tracking and sample endpoints both production scope, or are sample endpoints scaffolding/demo code? | Affects feature inventory and implementation scope. | business-analyst / human |
| Q-007 | Is `/health` response body/status contract externally consumed? | Affects Actuator/custom health endpoint compatibility. | business-analyst / human |
| Q-008 | Is Swagger/OpenAPI intentionally disabled despite launch settings pointing at `swagger`? | Affects documentation/API tooling expectations. | human |
| Q-009 | What identity provider and token signing mode are used in deployed environments? | Affects Spring Security mapping and parity/security tests. | human |
| Q-010 | Should tests preserve EF InMemory behaviour or move parity tests to relational PostgreSQL-compatible behaviour? | Affects test strategy and database parity reliability. | qa-engineer / human |
