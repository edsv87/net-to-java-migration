# Target architecture

Status: approved by the human on 2026-11-20. Hosting was changed from the proposed App Service to Azure Container Apps. Amended on 2026-11-23 after the stage 05 reference run (A-01 to A-08, D-1 to D-6, section 12).

## 1. Summary and mode
- **Mode:** mirror (ADR-001). No hard constraints in `config.json`.
- **Summary:** one Spring Boot web application (Java 21, Maven, single module) that exposes the same 7 in-scope HTTP endpoints as the .NET API, with the same layers: web, service, persistence, plus a security component and a platform component that replace the .NET composition root and options. It uses the existing PostgreSQL schema, preserves the in-memory fallback, and is hosted on Azure Container Apps with PostgreSQL Flexible Server, Key Vault, Container Registry and Terraform.
- **Scope:** features F-001 to F-016. Out of scope: `SampleController`, `SampleEntity`, the `SampleEntities` table (Q-006, Q-013).
- **Approved additions:** OpenAPI document (Q-007, ADR-011). **Approved additions:** local anonymous access switch (ADR-006) and a startup log line naming the data store in use (ADR-004).
- **Constraints and what each forces:**
  | Constraint | Source | Effect |
  |---|---|---|
  | Java 21, Spring Boot, Maven, jar | intake | ADR-002 |
  | Mirror architecture | intake | ADR-001: same layers and contracts |
  | Azure, Terraform, Docker, GitHub Actions | intake (Q-001) | ADR-013, `infrastructure.md` |
  | No new NFRs | Q-002 | no sizing, availability or compliance targets are added |
  | Reuse existing PostgreSQL schema | intake assumption 3 | ADR-003 |
  | Preserve in-memory fallback | Q-008 | ADR-004 |
  | Preserve validation error body, HTTPS redirect, log level meaning; do not migrate `SampleEntities` | Q-011, Q-012, Q-014, Q-013 | ADR-007, ADR-012, ADR-003 |
  | Package `com.example.aitoolkit` | Q-004 | base package and Maven groupId |

## 2. System context
```mermaid
graph LR
  Client["API clients<br/>(authenticated and anonymous)"] -->|HTTPS| App["AiToolkit API<br/>(Spring Boot)"]
  App -->|JDBC, TLS| PG[("PostgreSQL<br/>database aitoolkitdb")]
  App -.->|JWT validation: metadata or shared secret| IdP["Identity provider<br/>(not available yet)"]
  Ops["Platform health probe"] -->|GET /health| App
  Dev["Developer / CI"] -->|image| ACR["Azure Container Registry"]
  ACR --> App
  KV["Azure Key Vault"] -->|secrets as settings| App
```
Trust boundaries: client to application (HTTPS, bearer tokens on protected endpoints), application to database (private network, TLS, credentials from Key Vault), application to identity provider (outbound HTTPS, lazy).

## 3. Components
```mermaid
graph TD
  C004[C-004 Security] --> C001
  C001[C-001 Web API] --> C002[C-002 Package service]
  C002 --> C003[C-003 Package persistence]
  C005[C-005 Platform and configuration] -.configures.-> C001
  C005 -.configures.-> C003
  C005 -.configures.-> C004
  C003 --> DB[(PostgreSQL / in-memory H2)]
```
All components live in one deployable. Base package: `com.example.aitoolkit`.

### C-001: Web API
- **Responsibility:** HTTP endpoints, request and response shapes, error mapping, framework error rendering, OpenAPI annotations.
- **Contract:** the endpoints in section 6. DTO records `CreatePackageDto`, `PackageResponseDto`, `ErrorResponseDto`, and the status response.
- **Realises:** F-001, F-002, F-003, F-004, F-005, F-006, F-007, F-010, F-011, F-016 (controller log events).
- **Owns data:** none.
- **Depends on:** C-002 (packages), C-005 (`DataSource`, `Clock`), C-004 (principal).
- **Package:** `com.example.aitoolkit.web`
- **.NET origin:** `Controllers/PackagesController`, `Controllers/StatusController`, `Models/DTOs`, `MapHealthChecks`, model validation.
- **Notes:** controllers keep the per-action try/catch mapping (ADR-008). One `@RestControllerAdvice` handles framework errors only (ADR-007). The health endpoint is hand-written (ADR-010).

### C-002: Package service
- **Responsibility:** registration rules (tracking-number format, generation, uniqueness, defaults), lookups and paging, mapping from entity to response.
- **Contract:** `PackageService` methods: register(dto, createdBy), findByTrackingNumber, findById, list(skip, take). Concrete class, no interface (ADR-009).
- **Realises:** F-001, F-002, F-003, F-004 (business logic), F-016 (no direct logging in .NET service; none added).
- **Owns data:** none (uses C-003).
- **Depends on:** C-003, `Clock`, `RandomGenerator` (ADR-014).
- **Package:** `com.example.aitoolkit.service`
- **.NET origin:** `Services/PackageService`, `IPackageService`.

### C-003: Package persistence
- **Responsibility:** entity mapping, repository, schema scripts, offset paging.
- **Contract:** `PackageRepository` (find by tracking number, exists by tracking number, list ordered by creation time descending with offset and limit, save, find by id).
- **Realises:** F-014; data access for F-001 to F-004.
- **Owns data:** table `Packages` (ADR-003).
- **Depends on:** C-005 (`DataSource`).
- **Package:** `com.example.aitoolkit.persistence`; Flyway scripts in `src/main/resources/db/migration`.
- **.NET origin:** `Models/Package`, `Data/ApplicationDbContext`, `Repositories/*`, `Migrations/*` (not the generated snapshot files).

### C-004: Security
- **Responsibility:** JWT authentication, access rules, token evaluation only on protected endpoints, HTTPS redirect rule, optional local anonymous mode, principal name extraction.
- **Contract:** one `SecurityFilterChain`, a JWT decoder, a helper that returns the creator name.
- **Realises:** F-008, F-009, F-015 (HTTPS redirect, case-insensitive security matching).
- **Owns data:** none.
- **Depends on:** C-005 (`auth.*` and `security.*` properties).
- **Package:** `com.example.aitoolkit.security`
- **.NET origin:** `Program.cs` authentication and authorisation sections, `[Authorize]`, `Options/AuthOptions`.
- **Notes:** ADR-005, ADR-006, ADR-012.

### C-005: Platform and configuration
- **Responsibility:** application entry point, typed configuration properties, data-store selection (with a startup log line naming the store in use), clock and random beans, JSON and routing configuration, OpenAPI configuration, logging configuration.
- **Contract:** `database.*`, `auth.*`, `security.*`, `openapi.*` properties; beans listed above.
- **Realises:** F-012, F-013, F-015, F-016 (configuration), OpenAPI addition.
- **Owns data:** none.
- **Depends on:** none.
- **Package:** `com.example.aitoolkit` (application class) and `com.example.aitoolkit.config`
- **.NET origin:** `Program.cs`, `Options/*`, `appsettings*.json`, `launchSettings.json`.

## 4. Technology
| Concern | .NET | Java choice | ADR |
|---|---|---|---|
| Runtime and build | .NET 10, SDK project | Java 21, Maven, single module, jar | ADR-002 |
| Web framework | ASP.NET Core controllers | Spring Boot, Spring MVC (embedded servlet container) | ADR-002 |
| Dependency injection | built-in DI, scoped | Spring DI, constructor injection | ADR-002 |
| Data access | EF Core | Spring Data JPA, Hibernate | ADR-003 |
| Database driver | Npgsql | PostgreSQL JDBC driver, HikariCP pool | ADR-003 |
| Schema management | EF migrations (not auto-applied) | Flyway, baseline on existing databases | ADR-003 |
| In-memory fallback | EF in-memory provider | H2 in-memory, PostgreSQL mode | ADR-004 |
| Authentication | JwtBearer | Spring Security OAuth2 resource server (Nimbus) | ADR-005 |
| Authorisation | `[Authorize]` | URL rules in one filter chain | ADR-005 |
| Validation | DataAnnotations | Jakarta Bean Validation | ADR-007 |
| Serialization | System.Text.Json | Jackson with settings matching .NET output | ADR-007 |
| Error handling | per-action try/catch | per-method try/catch plus one advice for framework errors | ADR-008 |
| Health | `AddDbContextCheck` | hand-written `/health` controller | ADR-010 |
| API description | none (Swagger disabled) | springdoc-openapi (document only) | ADR-011 |
| Configuration | appsettings, options pattern | `application.yml`, `@ConfigurationProperties`, profiles | ADR-004 |
| Logging | `ILogger` | SLF4J with Logback | |
| Time and randomness | `DateTime.UtcNow`, `Random` | injected `Clock`, `RandomGenerator` | ADR-014 |
| Unit tests | xUnit, NSubstitute | JUnit 5, Mockito, AssertJ | |
| Integration tests | `WebApplicationFactory`, EF in-memory | `@SpringBootTest`, MockMvc, Testcontainers PostgreSQL, H2 fallback tests | |
| Coverage, formatting, CRAP | coverlet | JaCoCo, Spotless (google-java-format), crap4java | |

## 5. Data design
- **Schema ownership:** the Java service owns `Packages` in database `aitoolkitdb`. It does not own `SampleEntities` or `__EFMigrationsHistory`, which may exist in a shared database and are left untouched (Q-013).
- **Mapping of `PackageEntity`:**

  | Field | Column | Type | Rule |
  |---|---|---|---|
  | `id` | `Id` | integer identity | generated by the database |
  | `trackingNumber` | `TrackingNumber` | varchar(50), not null | unique index `IX_Packages_TrackingNumber` |
  | `shipmentReference` | `ShipmentReference` | varchar(100), null | |
  | `originWarehouse` | `OriginWarehouse` | varchar(200), not null | |
  | `finalDestination` | `FinalDestination` | varchar(200), not null | |
  | `currentStatus` | `CurrentStatus` | varchar(50), not null | set to `Created` by the service |
  | `createdAt` | `CreatedAt` | timestamp with time zone, not null | UTC `Instant` set by the service |
  | `createdBy` | `CreatedBy` | varchar(200), not null | set by the service, never returned |
- **Transactions and consistency:** each service operation is one transaction. The uniqueness rule is check-then-insert plus the unique index, as in .NET; concurrent duplicates yield a `500` (ADR-003).
- **Schema scripts:** Flyway `V1` creates `Packages` and its index exactly as the EF migration; existing databases are baselined (ADR-003). Future changes are new versioned scripts.
- **Fallback store:** in-memory H2, schema generated by Hibernate, no Flyway (ADR-004).
- **Connection settings:** `database.url`, `database.username`, `database.password`.

## 6. API and integration contracts
All paths are case-insensitive and tolerate the same inputs as .NET (ADR-007). Error bodies use `{error, details}` unless stated.

| Endpoint | Access | Success | Errors |
|---|---|---|---|
| `POST /api/packages` | authenticated | `201`, body package, `Location` header to the track URL | `400` validation problem body (framework shape); `400` `{error: "Invalid tracking number format", details}`; `409` `{error: "Tracking number must be unique", details}`; `500` `{error: "An error occurred while registering the package", details: null}`; `401` |
| `GET /api/packages/track/{trackingNumber}` | public | `200` package | `404` `{error: "Package not found", details: "No package found with tracking number: <n>"}`; `500` `{error: "An error occurred while retrieving the package"}` |
| `GET /api/packages/{id}` | authenticated | `200` package | `404` `{error: "Package not found", details: "No package found with ID: <id>"}`; non-integer id: `404` empty; `500` as above; `401` |
| `GET /api/packages?skip&take` | authenticated | `200` array, newest first, `take` capped at 100, defaults 0 and 50 | `500` `{error: "An error occurred while retrieving packages"}`; `401` |
| `GET /api/status` | public | `200` `{status: "Running", timestamp, version: "1.0.0"}` | |
| `GET /api/status/ping` | public | `200` `{message: "pong"}` | |
| `GET /health` | public | `200` text `Healthy` | `503` text `Unhealthy` |
| `GET /v3/api-docs` (addition) | public, switchable | `200` OpenAPI JSON | |

Package response fields: `id`, `trackingNumber`, `shipmentReference`, `originWarehouse`, `finalDestination`, `currentStatus`, `createdAt`.

**External integrations:** one outbound dependency, the identity provider (metadata fetch, HTTPS, lazy; failure to reach it means protected requests are rejected, `inferred`, Q-009). No other integrations exist.

## 7. Cross-cutting design
- **Authentication and authorisation:** ADR-005 and ADR-006. Authenticated means "has a valid token"; no roles or ownership.
- **Validation:** Bean Validation on `CreatePackageDto`: tracking number `^(PKG-\d{5})?$`, shipment reference max 100, origin and destination not blank and max 200, with the .NET message texts. The service repeats the format check as in .NET.
- **Error handling:** ADR-008 and ADR-007.
- **Logging:** SLF4J. Same events and levels as .NET (info on registration, warnings for invalid and duplicate attempts, errors for the failures); wording follows the source where practical but is not a contract (Q-014). Log levels come from `logging.level.*`, mapped from the .NET sections. User names and tracking numbers appear as they do today.
- **Configuration and secrets:** `application.yml` with `local` profile overrides; typed, validated `@ConfigurationProperties`. Secrets (`database.password`, `auth.secret`) come from environment settings backed by Key Vault in Azure; committed files contain no real secret values. `AllowedHosts` has no equivalent and needs none.
- **Time and locale:** all times are UTC `Instant` from the injected clock. No localisation exists in the source. Number and date formatting follow the JSON configuration in ADR-007.
- **Observability:** console logs only, collected by the platform. No metrics or tracing (none in the source).

## 8. Deployment view
See `infrastructure.md`: Azure Container Apps, PostgreSQL Flexible Server, Key Vault, Container Registry, Log Analytics, Terraform, GitHub Actions, local Docker Compose.

## 9. Known differences from the .NET behaviour
All were approved by the human on 2026-11-20. Each becomes an entry in `07-implementation/deviations.md` when implemented, recording that approval.

| # | Difference | Reason | ADR |
|---|---|---|---|
| 1 | Database settings are a JDBC URL plus username and password, not an Npgsql connection string | format of the driver | ADR-004 |
| 2 | In-memory fallback enforces the unique index; the .NET in-memory provider does not | database engine difference | ADR-004 |
| 3 | Optional local anonymous mode (off by default, local profile only) | no identity provider yet (Q-003) | ADR-006 |
| 4 | OpenAPI document published | approved addition (Q-007) | ADR-011 |
| 5 | Spring Security adds standard response headers | framework default | ADR-005 |
| 6 | `IPackageService` interface not carried over; `Package` class named `PackageEntity`; unused `UpdateAsync` not ported | simplicity guardrail, name clash with `java.lang.Package` | ADR-009, ADR-003 |
| 7 | Startup log line naming the data store in use (addition) | makes a silent fallback visible | ADR-004 |
| 8 | Formatting details (fractional-second digits, non-ASCII digits in the tracking pattern, whitespace-only fields) | resolved by the reference run: matched exactly (amendments A-05, A-07) | ADR-007 |
| 9 | The text of the JSON parse error under `errors["$"]` is Java parser text (structure and keys are identical) | D-1; the text is produced by the .NET JSON library | ADR-007 |
| 10 | `WWW-Authenticate` has `error="invalid_token"` but not the .NET `error_description` text | D-2; produced by the .NET token library | ADR-005 |
| 11 | `HEAD` and `OPTIONS` on existing routes are answered by Spring defaults; .NET answers `405` | D-3; no known client depends on it | ADR-007 |
| 12 | Negative `skip`/`take` with the in-memory fallback gives `500` (PostgreSQL behaviour); .NET's in-memory provider is lenient | D-4; one rule for both stores | ADR-009 |
| 13 | JSON `Content-Type` has no `charset` suffix | D-5; Spring default | ADR-007 |
| 14 | `Server`, `Transfer-Encoding`, `Content-Length` and Spring Security default headers differ | D-6; not part of the contract | ADR-005 |

## 10. Risks and unsupported technology
| Item | Impact | Decision |
|---|---|---|
| No unsupported .NET technology | none | n/a |
| JWT behaviour with both authority and secret, algorithm support, name claim (Q-009) | authentication parity | resolved by the stage 05 reference run; amendments A-01 and A-02 (ADR-005) |
| Framework-default contract details (Q-010) | parity of bodies, headers, route tolerance | resolved for everything probed; amendments A-03 to A-08; remaining gaps in the test strategy section 12 |
| Spring Security rejects bad tokens on open endpoints by default | would differ from .NET | tokens are evaluated only on protected endpoints (ADR-005) and covered by a test |
| Case-sensitive security matching would allow a bypass | security | matchers must be case-insensitive, tested explicitly (ADR-005, ADR-007) |
| Identity provider missing | cannot run real end-to-end authentication | secret-based validation and test tokens until a provider exists (Q-003) |
| Azure SKU sizing and region | cost | variables with the smallest sensible defaults; the human confirms before any plan or apply |
| In-memory fallback can hide a misconfiguration in a deployed environment | data loss | preserved on request (Q-008); recommended startup log line listed for approval |

## 11. Decisions taken at the stage 04 gate (human, 2026-11-20)
1. ADR-006 local anonymous mode: approved as designed (local profile only, off by default).
2. Hosting: **Azure Container Apps** instead of the proposed App Service (ADR-013). Private database networking kept as proposed.
3. Differences from .NET in section 9: approved.
4. Startup log line naming the data store in use: approved.
5. The Spring Boot version is chosen at implementation time as the newest stable release supporting Java 21 (ADR-002).
6. Still to confirm before any plan or apply: Azure SKUs and region, subscription and federation details.
7. Stage 05 amendments A-01 to A-08, deviations D-1 to D-6 and the preserved non-ASCII digit quirk (Q-015, Q-016, Q-017): approved on 2026-11-23.

## 12. Amendments from the stage 05 reference run (approved 2026-11-23)
The reference run of the .NET application (`05-test-strategy/reference-run`) replaced several `inferred` statements with observations. The detail of each amendment is in a dated section at the end of the ADR named below.

| ID | Amendment | ADR |
|---|---|---|
| A-01 | Creator name from the `unique_name` claim (not `name`); empty value kept; missing gives `System` | ADR-005 |
| A-02 | JWT decoder: HS256/384/512 by header with the 512-bit key rule for HS512, `exp` required, 5 minutes of skew for `exp` and `nbf`, `aud` string or array, no authority contact when a secret is set, challenge header forms | ADR-005 |
| A-03 | HTTPS redirect only when `security.https-port` is set (default unset); `307` to the HTTPS URL; forwarded headers off by default; no application redirect on Container Apps | ADR-012 |
| A-04 | Routing: case-insensitive, trailing slash accepted, integer id route emulation, `405` with `Allow` | ADR-007 |
| A-05 | Timestamps with up to 7 fractional digits and `Z` | ADR-007 |
| A-06 | Health: `text/plain` without charset and no-cache headers | ADR-010 |
| A-07 | Tracking number pattern accepts Unicode decimal digits | ADR-007 |
| A-08 | Validation problem body with PascalCase keys, `createDto` and `$` keys, `traceId`, `415` shape | ADR-007 |

Components affected: C-004 (A-01, A-02, A-03), C-001 (A-04, A-06, A-07, A-08), C-005 (A-04, A-05). No component, dependency or technology was added or removed.
