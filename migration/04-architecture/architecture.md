# Target architecture

## 1. Summary and mode
- Mode: custom
- Summary: The target is a single Java 21 Spring Boot Web API packaged as a Maven-built executable jar and container image. The logical shape mirrors the .NET source: HTTP controllers, a package application service, persistence repositories/entities, configuration/security composition, health/status endpoints, and automated behavioural tests. The only customisations are those forced by intake constraints: Azure deployment, Docker packaging, Terraform-managed infrastructure, Azure DevOps CI, and an explicit SQL/NoSQL data-store decision.
- Key constraints and what each forces:
  - Target infrastructure will be deployed in Azure cloud: use managed Azure services for runtime, secrets and database; no local-only infrastructure assumptions.
  - Architecture stage must choose SQL or NoSQL database based on source behaviour and fit: choose SQL/PostgreSQL because the source already uses EF Core with PostgreSQL, relational constraints, uniqueness and ordered paging; NoSQL would require behavioural deviations without a requirement.
  - No service split or other architecture change was requested during intake: keep one deployable service and do not add messaging, background workers, caching or extra services.
  - Target Java 21, Spring Boot, Maven and jar packaging: use Spring Boot Web MVC, Spring Data JPA, Spring Security, Spring Boot Actuator, Maven Surefire/Failsafe and JaCoCo.
  - Docker, Terraform and Azure DevOps pipelines: publish a container image, provision infrastructure declaratively in `infra`, and build/test/deploy through Azure Pipelines.

## 2. System context
```mermaid
graph LR
  Client[API clients / monitoring] -->|HTTPS JSON + health checks| App[AI Toolkit API]
  App -->|JDBC/TLS| Db[(Azure Database for PostgreSQL)]
  App -->|JWT validation metadata or configured secret| IdP[JWT issuer / identity provider]
  App -->|read secrets/config| KeyVault[Azure Key Vault / app settings]
  AzureMonitor[Azure Monitor / Log Analytics] <-->|logs, metrics, health| App

  subgraph TrustBoundary[Azure application trust boundary]
    App
    Db
    KeyVault
    AzureMonitor
  end
```

Trust boundaries:
- Public boundary: API clients can call anonymous endpoints (`/api/status`, `/api/status/ping`, `/health`, `/api/sample`, `/api/packages/track/{trackingNumber}`) and must authenticate for protected endpoints.
- Application boundary: the Spring Boot service owns request validation, authorization enforcement, package business rules and DTO/error shaping.
- Data boundary: database access is internal to the service and restricted through configured credentials/managed identity where supported.
- Secrets boundary: real database credentials and JWT secrets are externalised to Azure Key Vault or platform app settings and never committed.

## 3. Components
```mermaid
graph TD
  C001[C-001 Runtime and configuration] --> C002[C-002 HTTP API]
  C001 --> C005[C-005 Security]
  C001 --> C004[C-004 Persistence]
  C002 --> C003[C-003 Package application]
  C002 --> C004
  C002 --> C006[C-006 Status and health]
  C003 --> C004
  C006 --> C004
  C007[C-007 Behavioural tests] --> C002
  C007 --> C003
  C007 --> C004
```

### C-001: Runtime and configuration
- **Responsibility:** Application startup, dependency wiring, externalised configuration binding, environment/profile handling, JSON configuration defaults and process lifecycle.
- **Contract:** Executable Spring Boot jar/container exposing the configured HTTP port and registering controllers, security, persistence and health checks.
- **Realises:** F-001
- **Owns data:** No business data. Owns typed configuration objects for database and auth settings.
- **Depends on:** C-002, C-004, C-005, C-006
- **Package:** `com.aitoolkitnetapi`
- **.NET origin:** `Program.cs`, `Options\AuthOptions.cs`, `Options\DatabaseOptions.cs`, `appsettings*.json`, `Properties\launchSettings.json`

### C-002: HTTP API
- **Responsibility:** Preserve public HTTP routes, methods, request/response payloads, status codes, controller-level validation/error mapping and authorization annotations.
- **Contract:** REST endpoints:
  - `GET /api/status`
  - `GET /api/status/ping`
  - `GET /health`
  - `GET /api/sample`
  - `GET /api/sample/{id}`
  - `POST /api/sample`
  - `PUT /api/sample/{id}`
  - `DELETE /api/sample/{id}`
  - `POST /api/packages`
  - `GET /api/packages/track/{trackingNumber}`
  - `GET /api/packages/{id}`
  - `GET /api/packages?skip=&take=`
- **Realises:** F-003, F-004, F-006, F-007, F-008, F-009, F-010
- **Owns data:** DTOs and request/response/error shapes only.
- **Depends on:** C-003, C-004, C-005, C-006
- **Package:** `com.aitoolkitnetapi.api`
- **.NET origin:** `Controllers\PackagesController.cs`, `Controllers\SampleController.cs`, `Controllers\StatusController.cs`, `Models\DTOs\PackageDtos.cs`

### C-003: Package application
- **Responsibility:** Package registration, tracking-number validation/generation, uniqueness checks, current status assignment, creator capture, UTC timestamping and package DTO mapping.
- **Contract:** Package use-case methods for register, track by tracking number, get by id and list with pagination.
- **Realises:** F-008, F-009, F-010
- **Owns data:** Package business rules; does not own storage.
- **Depends on:** C-004
- **Package:** `com.aitoolkitnetapi.package`
- **.NET origin:** `Services\PackageService.cs`, `Services\IPackageService.cs`

### C-004: Persistence
- **Responsibility:** Relational data model, repository queries, transaction boundaries, schema migrations and database health integration.
- **Contract:** Spring Data JPA repositories and Flyway migrations for `packages` and `sample_entities`.
- **Realises:** F-001, F-006, F-007, F-008, F-009, F-010
- **Owns data:** `Package` and `SampleEntity` entities and relational schema.
- **Depends on:** Azure Database for PostgreSQL at runtime; H2/Testcontainers PostgreSQL in tests as defined by the test strategy.
- **Package:** `com.aitoolkitnetapi.persistence`
- **.NET origin:** `Data\ApplicationDbContext.cs`, `Repositories\*.cs`, `Models\Package.cs`, `Models\SampleEntity.cs`, `Migrations\*.cs`

### C-005: Security
- **Responsibility:** JWT bearer authentication, authorization requirements, anonymous/protected endpoint rules and propagation of authenticated user name for package creation.
- **Contract:** Spring Security filter chain and configuration properties preserving issuer/audience/authority/secret semantics and protected route behaviour.
- **Realises:** F-002, supports F-007, F-008, F-010
- **Owns data:** No business data. Handles authenticated principal and claims.
- **Depends on:** Configured JWT issuer/JWK metadata or symmetric secret.
- **Package:** `com.aitoolkitnetapi.security`
- **.NET origin:** `Program.cs` JWT bearer setup and `[Authorize]`/`[AllowAnonymous]` controller attributes

### C-006: Status and health
- **Responsibility:** Public status/ping responses and public database-backed health endpoint.
- **Contract:** `GET /api/status`, `GET /api/status/ping`, `GET /health`.
- **Realises:** F-004, F-005
- **Owns data:** No persisted data; reads system clock and database health.
- **Depends on:** C-004 for database health.
- **Package:** `com.aitoolkitnetapi.observability`
- **.NET origin:** `StatusController.cs`, `Program.cs` health-check registration

### C-007: Behavioural tests
- **Responsibility:** Preserve the existing automated behaviour evidence using Java test tooling and add missing parity coverage identified in Stage 02.
- **Contract:** Maven test suite with unit, integration and parity tests, coverage and CRAP gate inputs.
- **Realises:** F-011 and verifies F-001 through F-010
- **Owns data:** Synthetic test fixtures only.
- **Depends on:** C-001 through C-006.
- **Package:** `com.aitoolkitnetapi` test packages under `src/test/java`
- **.NET origin:** `AiToolkitNetApi.Tests`, `CustomWebApplicationFactory.cs`, `Integration\*.cs`, `Unit\PackageServiceTests.cs`

## 4. Technology
| Concern | .NET | Java choice | ADR |
|---|---|---|---|
| Runtime/framework | ASP.NET Core Web API | Java 21 + Spring Boot Web MVC | ADR-001 |
| Build/package | SDK projects, jar target selected in intake | Maven executable Spring Boot jar and Docker image | ADR-001, ADR-003 |
| HTTP routing/controllers | MVC attribute controllers | Spring MVC `@RestController` and explicit route mappings preserving paths/status codes | ADR-001 |
| Dependency injection | `IServiceCollection` | Spring DI with constructor injection; concrete classes inside modules, abstractions only at boundaries | ADR-001 |
| Configuration | `IOptions<T>`, `appsettings*.json` | `@ConfigurationProperties`, Spring profiles and environment/app settings; secrets outside source | ADR-001, ADR-003 |
| Data access | EF Core `DbContext`, repository, Npgsql | Spring Data JPA/Hibernate with PostgreSQL JDBC | ADR-002 |
| Schema migration | EF Core migrations | Flyway SQL migrations derived from the current EF model | ADR-002 |
| Database | PostgreSQL or EF InMemory fallback | Azure Database for PostgreSQL Flexible Server for deployed environments; test profile defined by Stage 05 | ADR-002, ADR-003 |
| Validation | DataAnnotations and MVC model validation | Jakarta Bean Validation plus controller/service validation where source has explicit logic | ADR-001 |
| Serialization | ASP.NET Core JSON defaults | Jackson configured for camel-case compatibility and exact date/error contract tests | ADR-001 |
| Authentication/authorization | JWT bearer + `[Authorize]` | Spring Security OAuth2 Resource Server/JWT or symmetric decoder based on configuration | ADR-004 |
| Health checks | ASP.NET Core health checks with EF DbContext | Spring Boot Actuator health plus custom `/health` response compatibility if needed | ADR-001 |
| Logging | `ILogger<T>` | SLF4J + Logback, surfaced to Azure Monitor | ADR-003 |
| Time | `DateTime.UtcNow` | Injected `Clock` with UTC `Instant`/`OffsetDateTime`; preserve observable JSON format through tests | ADR-001 |
| Random tracking generation | static `Random.Next(10000, 99999)` | Java random generation preserving format, exclusive upper bound and 100-attempt retry semantics | ADR-001 |
| Testing | xUnit, FluentAssertions, NSubstitute, WebApplicationFactory, coverlet | JUnit 5, AssertJ, Mockito, Spring Boot tests/MockMvc, Testcontainers as needed, JaCoCo | ADR-005 |
| Coverage/quality | coverlet present | JaCoCo line coverage >= 90%, crap4java <= 8, Spotless/google-java-format | ADR-005 |
| Unsupported technologies | none found | none required | n/a |

## 5. Data design
The data design stays relational because source behaviour is relational: EF Core entities, PostgreSQL provider, relational max-length/required constraints, a unique tracking-number index, and ordered/paged queries. No feature requires document, graph, key-value or event-store semantics.

Schema ownership:
- The application owns the `packages` and `sample_entities` schema objects.
- Flyway migrations in the Java application own schema evolution. Runtime schema auto-generation must not be relied on outside local/test profiles.
- Existing EF migration semantics are converted into an initial Flyway baseline/create migration.

Entity mapping:
| Source entity/table | Target entity/table | Important fields and constraints |
|---|---|---|
| `Package` / `Packages` | `PackageEntity` / `packages` | `id` generated key; `tracking_number` required, max 50, unique; `shipment_reference` max 100; `origin_warehouse` required max 200; `final_destination` required max 200; `current_status` required max 50 default behaviour from service; `created_at` UTC; `created_by` required max 100 |
| `SampleEntity` / `SampleEntities` | `SampleEntity` / `sample_entities` | `id` generated key; `name` required max 200 with index; `description` max 1000; `created_at` UTC/default behaviour matching source |

Transaction and consistency rules:
- Package registration is one transactional use case covering uniqueness check and insert. The database unique constraint remains the final guard for concurrent duplicate tracking numbers.
- Package list ordering remains descending by creation timestamp before `skip`/`take`.
- Sample create/update/delete follow the source controller behaviour; no extra validation, ownership checks or soft deletes are introduced.
- Date/time persistence uses UTC instants. JSON formatting must be locked by parity tests to avoid Spring/Jackson default differences.

## 6. API and integration contracts
| Contract | Consumer | Compatibility rule |
|---|---|---|
| `GET /api/status` | Public clients/monitoring/tests | Preserve HTTP 200, `Running`, version `1.0.0`, request-time UTC timestamp and accepted property casing from parity tests. |
| `GET /api/status/ping` | Public clients/tests | Preserve HTTP 200 and `pong` message. |
| `GET /health` | Monitoring/tests | Preserve public availability, database-backed health and `Healthy` body/status unless Q-017 is resolved differently. |
| `GET /api/sample` | Public clients/tests | Preserve anonymous access, full unpaged list and source ordering semantics unless Q-018 removes sample endpoints from scope. |
| `GET/POST/PUT/DELETE /api/sample/{id}` and `/api/sample` | Authenticated clients/tests | Preserve protected access, 404/400/201/204 behaviours and default validation/error semantics. |
| `POST /api/packages` | Authenticated package clients | Preserve request fields, validation messages/error shapes, generated tracking format, 100-attempt retry, status `Created`, creator fallback and 201 response. |
| `GET /api/packages/track/{trackingNumber}` | Public package tracking clients | Preserve anonymous exact lookup, 200 response body, 404 custom error body and no format validation on lookup. |
| `GET /api/packages/{id}` | Authenticated package clients | Preserve protected lookup, 200 response or custom 404 body. |
| `GET /api/packages?skip=&take=` | Authenticated package clients | Preserve defaults, max `take` cap of 100, newest-first ordering and current negative-value behaviour until Q-016 is resolved. |
| JWT validation | Authenticated API clients / identity provider | Preserve configured issuer, audience, authority, HTTPS metadata and secret/key validation semantics. |

External integrations:
- PostgreSQL database over JDBC/TLS. Failure behaviour surfaces through repository/controller paths or health checks as in source.
- JWT issuer/JWK metadata or configured secret. Authentication failures are handled before controller logic with framework default unauthorized/forbidden responses.
- Azure Key Vault/app settings for secrets/configuration. Startup/configuration failures must be explicit, not silently successful.
- Azure Monitor/Log Analytics receives platform logs and metrics; it is observability only, not part of business flow.

## 7. Cross-cutting design
Security:
- Spring Security protects the same endpoints as `[Authorize]`; anonymous endpoints stay public.
- No roles/scopes/ownership checks are added because the source has none.
- Package creation reads the principal name and falls back to `System` when no name is available, matching source behaviour.
- Real secrets are externalised; placeholder values are not treated as production credentials.

Validation and error handling:
- Jakarta Bean Validation mirrors DTO DataAnnotations for package request fields.
- Service-level tracking-number validation remains because the source validates both at DTO and service layers with different possible messages.
- Package controller error mapping preserves `400`, `404`, `409` and `500` paths and custom `ErrorResponseDto` bodies.
- Sample endpoints keep default framework error handling except explicit id mismatch/not-found/concurrency branches.

Serialization:
- JSON DTO fields must match observed API contracts, with parity tests covering property casing and date/time formatting.
- Unknown field handling and validation error bodies must be configured/tested because ASP.NET Core and Jackson/Spring defaults differ.

Time, locale and randomness:
- Use an injectable UTC `Clock` for code that corresponds to `DateTime.UtcNow`.
- Use invariant formatting and explicit UTC handling; do not rely on host locale/time zone defaults.
- Preserve tracking-number shape `PKG-#####`, exclusive random upper bound equivalent to source, uniqueness retry loop and failure after 100 attempts.

Logging and observability:
- Keep controller-level success/warning/error logs for package operations.
- Route logs and metrics to Azure Monitor through platform configuration.
- Health remains public and database-backed; Actuator endpoints other than required health must not be publicly exposed by default.

Configuration:
- Spring configuration properties mirror the semantic shape of `Database` and `Auth` sections.
- Deployed environments use explicit configuration and secrets, not connection-string substring selection for production behaviour.
- A local/test profile may provide an in-memory or disposable database only when parity strategy accepts the behavioural difference.

## 8. Deployment view
See `infrastructure.md`.

## 9. Risks and unsupported technology
| Item | Impact | Decision |
|---|---|---|
| Source has `source\AiToolkitNetApi.slnx` though Stage 01 recorded no `.sln` | Discovery artifact has a minor omission, but no architecture impact. | Treat `.slnx` as solution configuration only; no runtime component. |
| Sample endpoints may be demo/scaffolding (Q-018) | Could migrate endpoints that are not production features. | Keep in scope because intake included the whole tree; human may later approve removal as a deviation. |
| Public package tracking exposure (Q-020) | Security/API compatibility risk. | Preserve anonymous access because the source endpoint is public; document for approval review. |
| JWT provider/signing mode unknown (Q-014) | Security configuration cannot be fully parameterised with real values yet. | Design supports both issuer/JWK and symmetric secret modes; real values supplied through secrets/config at deployment. |
| Validation/error shape ambiguity (Q-015) | Contract tests may reveal framework-default differences. | Preserve both source paths and require parity tests before implementation is done. |
| Negative package paging inputs (Q-016) | Java/Spring/JPA may reject or handle negatives differently. | Do not add validation unless approved; capture current behaviour during parity testing. |
| EF InMemory fallback differs from relational database | Tests can pass while relational constraints fail. | Deployed environments use PostgreSQL; test strategy decides when to use H2/Testcontainers versus fakes. |
| Generated tracking numbers never include `PKG-99999` (Q-019) | Behaviour looks accidental but may be observable statistically. | Preserve exclusive upper-bound generation as a documented quirk. |
| Swagger disabled but launch points to `swagger` (Q-011) | API documentation endpoint may be expected by developers. | Do not expose OpenAPI by default; add only if human confirms it is expected tooling. |
