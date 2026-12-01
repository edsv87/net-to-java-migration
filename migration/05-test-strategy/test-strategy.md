# Test and parity strategy

## 1. Principles
Equivalence means the Java system returns the same externally observable behaviour as the .NET source for the same input, data state, authentication state and configuration, unless a human later approves a documented deviation. Observable behaviour includes HTTP route/method availability, status codes, JSON fields and values, validation/error bodies, authorization outcomes, database constraints, ordering, generated-value shape, time-zone handling, health responses and test-host behaviour where it is used as parity evidence.

Equivalence methods, strongest first for this project:
1. **Ported test:** translate existing xUnit tests to JUnit/Spring tests when the current tests already assert the behaviour.
2. **Contract test:** assert HTTP contracts, JSON bodies, status codes, validation errors, auth boundaries and database query results where the behaviour is externally visible or framework-default differences are likely.
3. **Specification test:** derive expected results from Stage 02 feature rules when .NET tests are missing or incomplete.
4. **Golden master:** use only after Q-002 is resolved and the .NET app can be run safely against synthetic inputs. Until then, golden-master evidence is not available and must not be assumed.

Manual testing is not an equivalence method for any feature. Existing .NET tests are evidence, but not a complete contract; Stage 02 gaps Q-013, Q-021 and Q-022 must be closed by Java parity tests.

## 2. Test levels
| Level | Scope | Tooling | Runs in | Naming |
|---|---|---|---|---|
| Unit | Business logic in C-003 package application, small mappers/helpers, validation helpers where separated without changing design | JUnit 5, AssertJ, Mockito | Maven Surefire `test` phase | `*Test` |
| Slice / component integration | C-002 controllers with Spring MVC/Security test support; C-004 repositories with a PostgreSQL-compatible database; C-005 security rules | Spring Boot test slices, MockMvc, Spring Security Test, Testcontainers PostgreSQL where SQL behaviour matters | Maven Failsafe `verify` phase for database/HTTP integration; Surefire for fast slices if no external container | `*IT` for integration, `*Test` for fast slices |
| Parity / contract | Feature-level HTTP and persistence contracts from Stage 02 and the existing .NET tests | MockMvc/TestRestTemplate, JSON assertions, Testcontainers PostgreSQL, fixed `Clock`, controlled authentication | Maven Failsafe `verify` phase | `*ParityIT` |
| Smoke | Whole app starts with runtime configuration, exposes health/status, can authenticate one protected request and reach database | Spring Boot app in test profile or deployed container smoke after CI deploy | Pipeline smoke step after package/deploy | `*SmokeIT` or pipeline script |

Test pyramid rule: keep most assertions in unit and component tests, then use integration/parity tests for framework, HTTP, security and database boundaries. Do not replace unit coverage of package rules with only HTTP tests; CRAP depends on meaningful unit tests around business logic.

## 3. Test data
All data is synthetic.

Seed data:
- Sample entity parity data mirrors the .NET test factory: two records named `Test Entity 1` and `Test Entity 2`, with descriptions `Test Description 1` and `Test Description 2`.
- Package tests create packages inside each test or transaction using synthetic warehouse/destination names from the .NET tests.
- Authentication tests use synthetic principals and JWT/test authentication only. No real identity-provider data or secrets are stored.

Data isolation:
- Unit tests use Mockito substitutes for repositories.
- Repository and HTTP integration tests use isolated database state per test class or per test method. Prefer Testcontainers PostgreSQL for behaviours involving uniqueness, constraints, ordering and paging.
- Test data reset uses transactions, table cleanup or container lifecycle; tests must not depend on execution order.

Determinism:
- Use a fixed UTC `Clock` in tests for `DateTime.UtcNow` equivalents.
- Do not assert exact random tracking-number sequences; assert the source-visible contract: `PKG-#####`, uniqueness check calls, retry limit and the quirk that generated values follow the exclusive upper-bound behaviour equivalent to `Random.Next(10000, 99999)`.
- Store any future golden-master fixtures under a versioned test resource directory using synthetic request/response pairs only, after Q-002 is resolved.

Golden-master capture procedure if Q-002 is later resolved:
1. Copy or run the .NET app only in an approved local/disposable environment, never against production/shared systems.
2. Use synthetic seed data and synthetic auth tokens.
3. Capture request method/path/body/auth state, response status, headers needed for compatibility, and normalized JSON body.
4. Commit only non-sensitive fixture files.
5. Add Java parity tests that replay the same inputs and compare normalized outputs.

## 4. Feature test matrix
| Feature | Method | Levels | Key scenarios | Ported .NET tests |
|---|---|---|---|---|
| F-001 Start and configure the API host | Specification test + contract test | Integration, smoke | App context starts with test profile; binds database/auth properties; routes are registered; deployed profile must not silently use in-memory persistence; middleware/security order allows anonymous endpoints and protects secured endpoints; startup fails visibly for missing required production config. | `CustomWebApplicationFactory.ConfigureWebHost` behaviour as reference; no direct xUnit host-start test |
| F-002 Authenticate and authorize protected requests | Ported test + contract test | Integration, parity | Anonymous access allowed for `/api/status`, `/api/status/ping`, `/health`, `/api/sample`, `/api/packages/track/{trackingNumber}`; anonymous access rejected for `POST /api/packages`, `GET /api/packages/{id}`, `GET /api/packages`, `GET/POST/PUT/DELETE /api/sample/{id}`/`/api/sample`; authenticated test principal can call protected endpoints; package creator uses principal name or `System` fallback. | `SampleControllerTests.GetById_WithoutAuth_ReturnsUnauthorized`, `Create_WithoutAuth_ReturnsUnauthorized`, `Update_WithoutAuth_ReturnsUnauthorized`, `Delete_WithoutAuth_ReturnsUnauthorized`; `CustomWebApplicationFactory.TestAuthHandler` |
| F-003 Validate requests and map errors to responses | Ported test + contract test + specification test | Unit, integration, parity | Package tracking format rejects invalid custom value; required origin/final destination reject empty values; duplicate tracking maps to 409 custom error; missing package maps to 404 custom error; unexpected package errors map to 500 generic error; sample id mismatch returns 400; validation error bodies are asserted for both framework validation and custom `ErrorResponseDto` paths. | `PackageRegistrationTests.RegisterPackage_WithInvalidTrackingNumberFormat_ReturnsBadRequest`, `RegisterPackage_WithDuplicateTrackingNumber_ReturnsConflict`, `RegisterPackage_WithoutOriginWarehouse_ReturnsBadRequest`, `RegisterPackage_WithoutFinalDestination_ReturnsBadRequest`; service exception tests |
| F-004 Report API status and ping | Ported test + contract test | Integration, parity, smoke | `GET /api/status` returns 200, status `Running`, version `1.0.0`, timestamp field in UTC-compatible format; `GET /api/status/ping` returns 200 and `pong`; no auth required. | `StatusControllerTests.Get_ReturnsSuccessStatusCode`, `Get_ReturnsStatusObject`, `Ping_ReturnsSuccessStatusCode`, `Ping_ReturnsPongMessage` |
| F-005 Report service health | Ported test + contract test | Integration, smoke | `GET /health` returns 200 and body containing `Healthy` when database is healthy; endpoint is public; database unavailable produces a non-healthy result according to Spring/compatibility endpoint design. | `HealthCheckTests.HealthCheck_ReturnsHealthy` |
| F-006 List sample entities publicly | Ported test + contract test | Integration, parity | Anonymous `GET /api/sample` returns 200; seeded two-entity list contains `Test Entity 1` and `Test Entity 2`; response field casing/date serialization matches contract; no paging/filtering/auth is introduced. | `SampleControllerTests.GetAll_ReturnsSuccessStatusCode`, `GetAll_ReturnsListOfEntities` |
| F-007 Manage individual sample entities | Ported test + specification test + contract test | Integration, parity | Anonymous protected operations return unauthorized; authenticated get by id returns entity or 404; authenticated create returns 201 and location; authenticated update returns 204 when ids match; update id mismatch returns 400; update/delete missing id returns 404; successful authenticated CRUD coverage added for Q-021. | Existing unauthorized tests from `SampleControllerTests`; new specification tests needed for successful CRUD and id/error paths |
| F-008 Register a package | Ported test + contract test + specification test | Unit, integration, parity | Valid data creates package with 201; generated tracking matches `^PKG-\d{5}$`; custom `PKG-99999` is accepted; invalid custom tracking throws/rejects; duplicate tracking rejected by service and database unique constraint; generated uniqueness retry and 100-attempt failure; status is `Created`; created timestamp is UTC/fixed in tests; creator comes from authenticated user; response omits `CreatedBy`; shipment reference echoes. | `PackageRegistrationTests.RegisterPackage_WithValidData_ReturnsCreated`, `RegisterPackage_WithCustomTrackingNumber_UsesProvidedNumber`, invalid/duplicate/missing-field tests; `PackageServiceTests.RegisterPackageAsync_*` tests |
| F-009 Track a package publicly by tracking number | Ported test + contract test | Unit, integration, parity | Public lookup by existing tracking number returns 200 and DTO; missing tracking number returns 404 custom error containing `Package not found`; lookup does not require auth and does not validate tracking-number format unless repository/controller errors occur. | `PackageRegistrationTests.TrackPackage_WithExistingTrackingNumber_ReturnsPackage`, `TrackPackage_WithNonExistingTrackingNumber_ReturnsNotFound`; `PackageServiceTests.GetPackageByTrackingNumberAsync_*` |
| F-010 Retrieve package details and package list for authenticated users | Ported test + specification test + contract test | Unit, integration, parity | Authenticated get by id returns 200 or custom 404; add missing integration parity for `GET /api/packages/{id}` (Q-022); list defaults `skip=0,take=50`; `take` capped at 100; `skip`/`take` order applied after newest-first ordering; negative skip/take behaviour captured and preserved or escalated through Q-016; response omits `CreatedBy`. | `PackageRegistrationTests.GetAllPackages_ReturnsPackageList`, `GetAllPackages_WithPagination_ReturnsLimitedResults`; `PackageServiceTests.GetPackageByIdAsync_ExistingPackage_ReturnsPackage`, `GetAllPackagesAsync_ReturnsPackages`; new integration test needed for get-by-id and negative paging |
| F-011 Provide automated behavioural test coverage | Specification test + build/quality contract | Unit, integration, parity, quality gate | Maven Surefire/Failsafe split is configured; JUnit 5/AssertJ/Mockito/Spring tests run; test auth uses synthetic principal; database tests are isolated; JaCoCo line coverage >= 90%; crap4java score <= 8 per method; Spotless/google-java-format clean; missing coverage from Q-021/Q-022 is included in implementation tasks. | Existing .NET test project structure and `CustomWebApplicationFactory` are reference evidence |

## 5. Risky semantics to test explicitly
| Area | Risk | Test approach |
|---|---|---|
| HTTP routing and model binding | ASP.NET Core and Spring differ on route matching, trailing slashes, query conversion and validation failure bodies. | Contract tests for every external route, required fields, path id mismatch, missing resources and invalid body/query values. |
| Serialization and JSON casing | Jackson defaults can differ from ASP.NET Core JSON defaults; tests currently accept `Timestamp` or `timestamp` for status but package DTOs need exact field checks. | JSONPath/body assertions for representative success and error responses; explicit checks that `CreatedBy` is omitted from package responses. |
| Dates and time zones | `DateTime.UtcNow` can map incorrectly to local time or different JSON formats. | Fixed UTC `Clock` in tests; assert persisted/returned timestamps are UTC-compatible and stable where deterministic. |
| Random tracking generation | Java random APIs can generate different ranges; source never generates `PKG-99999` but accepts it when supplied. | Unit tests for generated format, uniqueness retries, 100-attempt failure, and generated numeric range excluding 99999 if implementation exposes controllable generator values. |
| Database uniqueness and ordering | EF Core/PostgreSQL and JPA/Hibernate differ on flush timing, constraint exceptions, null ordering and paging. | Testcontainers PostgreSQL integration tests for unique tracking number, newest-first order, skip/take cap and repository lookups. |
| String comparison and culture | Tracking-number regex and exact lookup must be ordinal/case-sensitive; culture defaults could affect matching if not explicit. | Unit and integration tests for valid/invalid tracking formats, exact tracking lookup and lowercase/malformed values. |
| Null and optional fields | C# nullable reference annotations and Java null handling differ; optional shipment reference should remain optional. | DTO validation tests for missing required fields, empty required strings, optional shipment reference omitted/null and response mapping. |
| Exception-to-HTTP mapping | Java checked/unchecked exceptions and Spring handlers can change response status/body. | Controller contract tests for invalid tracking, duplicate tracking, not found and generic unexpected package errors. |
| Authorization defaults | Spring Security default 401/403 and test auth setup can differ from ASP.NET Core. | Anonymous and authenticated MockMvc tests for each protected/public route; explicit test principal name for creator capture. |
| Health endpoint body | Spring Actuator default body does not match ASP.NET Core's `Healthy` text by default. | Health contract test asserts 200 and body containing `Healthy`; implementation may need a compatibility endpoint. |

## 6. Coverage policy
- Target: line coverage >= 90% using JaCoCo `LINE` counter from `config.json`.
- Measured by JaCoCo `check` during Maven `verify`.
- Scope: production Java code in `migration/config.json` `paths.javaTarget` once implementation begins.
- CRAP: measured from unit-test execution data with crap4java, threshold <= 8.0 per method from `config.json`. Business-rule methods must have unit tests; do not rely only on HTTP tests to satisfy CRAP.
- Formatting: Spotless/google-java-format must be clean before a task is done.
- No assertion-free tests count as meaningful coverage.
- Do not lower thresholds, disable tests, add `-DskipTests`, widen exclusions or mark tests disabled to pass gates.

Allowed exclusions:
| Class or package | Reason |
|---|---|
| none at Stage 05 | No production Java code exists yet, and no exclusion is justified before implementation. Any later exclusion requires evidence and explicit approval in the quality report. |

Minimum coverage expectations by area:
- C-003 package application: high unit coverage for all package business rules and error paths.
- C-002/C-005 HTTP/security: integration/parity coverage for every public/protected route and error/status path.
- C-004 persistence: integration coverage for constraints, ordering and query behaviour; unit tests are not a substitute for SQL behaviour.
- C-006 status/health: integration/smoke coverage.

## 7. Test environment
Local and CI test environment:
- Java 21 and Maven.
- Maven Surefire runs `*Test`; Maven Failsafe runs `*IT` and `*ParityIT`.
- Testcontainers PostgreSQL is used for persistence tests where PostgreSQL behaviour matters. Tests must not depend on a developer-installed database.
- Spring test profile supplies synthetic database/auth configuration and a fixed UTC clock.
- Spring Security test support supplies anonymous and authenticated requests without real secrets.
- No tests contact production/shared Azure services, real identity providers or real databases.

Ports/startup:
- Tests should use random ports or MockMvc to avoid port conflicts.
- Testcontainers ports remain dynamic.
- Smoke checks for deployed environments use configured base URL and synthetic credentials/tokens only.

Data reset and isolation:
- Database state is reset per test method/class using transactions, cleanup scripts or fresh containers.
- Seed data is created by test fixtures, not static mutable shared state.
- Package tests that rely on ordering must control timestamps via fixed/stepped clocks or explicit persisted timestamps.

Determinism:
- Locale and timezone are fixed to invariant/UTC in test JVM settings.
- Random-dependent tests assert contract properties or use controlled generator/test seam where needed.
- Parallel test execution is allowed only when database and static state isolation are proven; otherwise keep integration/parity tests sequential.

## 8. Gaps and risks
| Feature | Gap | Evidence used instead | Approved by |
|---|---|---|---|
| F-001 | Safe .NET app execution for golden-master startup/config capture is unknown (Q-002). | Specification from Stage 02 and architecture contracts; future golden-master fixtures only if Q-002 is resolved. | n/a - no manual exception; golden master deferred |
| F-002 | Deployed identity provider/signing mode is unknown (Q-014). | Contract tests with synthetic JWT/test authentication for configured issuer/audience/secret semantics. | n/a - real provider remains human-owned configuration |
| F-002, F-007, F-011 | .NET test auth handler always succeeds while sample tests expect 401 without auth (Q-013). | Treat production `[Authorize]` attributes as authoritative; Java tests must have explicit anonymous and authenticated modes. | n/a - no deviation from production source |
| F-003, F-008 | Invalid package request can produce framework validation or custom error body (Q-015). | Contract tests cover both source-observed paths where reachable; implementation must not collapse them without approval. | n/a |
| F-005 | External dependency on exact `/health` body is unknown (Q-017). | Port existing test requiring 200 and `Healthy`; architecture allows compatibility endpoint if Actuator default differs. | n/a |
| F-006, F-007 | Sample endpoints may be scaffolding/demo (Q-018). | Keep tests and architecture in scope because intake included whole source tree. | n/a |
| F-008 | Exact random sequence is not specified and should not be asserted. | Assert visible format/range/retry/uniqueness behaviours instead of sequence. | n/a |
| F-010 | Negative `skip`/`take` runtime behaviour is unspecified (Q-016). | Add characterization/parity tests during implementation; if Java framework differs and .NET cannot be run, escalate before adding new validation. | n/a |
| F-010, F-011 | Existing .NET tests lack integration coverage for package get-by-id (Q-022). | Add Java specification/contract parity test from inventory rules. | n/a |
| F-007, F-011 | Existing .NET tests lack successful authenticated sample CRUD coverage (Q-021). | Add Java specification/contract parity tests from inventory rules. | n/a |
