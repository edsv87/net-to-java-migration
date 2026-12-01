# WU-001 Web API application

## Feature details

### F-001: Start and configure the API host

- **Type:** cross-cutting
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** M
- **Actors / triggers:** System/operator starts the web API process through the ASP.NET Core host.
- **Source:** `source\AiToolkitNetApi\Program.cs:10-105`, `source\AiToolkitNetApi\Options\DatabaseOptions.cs:6-10`, `source\AiToolkitNetApi\Options\AuthOptions.cs:6-13`, `source\AiToolkitNetApi\appsettings.json:1-18`, `source\AiToolkitNetApi\appsettings.Development.json:1-17`, `source\AiToolkitNetApi\Properties\launchSettings.json:1-24`

**Behaviour**
The service creates an ASP.NET Core web application, binds `Database` and `Auth` configuration sections to option classes, configures persistence, authentication, authorization, repositories, services, MVC controllers and health checks, then builds and runs the HTTP pipeline. In development, Swagger setup is present only as commented code while launch settings still point the browser at `swagger`.

**Inputs**
- Process arguments and configuration providers. (`Program.cs:10-16`)
- `Database:ConnectionString`, used to choose an in-memory or PostgreSQL provider. (`Program.cs:19-31`, `DatabaseOptions.cs:6-10`)
- `Auth:Authority`, `Audience`, `Issuer`, `Secret`, `RequireHttpsMetadata`. (`Program.cs:34-63`, `AuthOptions.cs:6-13`)
- Launch profiles define HTTP/HTTPS URLs and `ASPNETCORE_ENVIRONMENT=Development`. (`launchSettings.json:1-24`)

**Outputs and side effects**
- Starts the HTTP server and registers all controller and health endpoints. (`Program.cs:99-102`)
- Adds scoped repository and service registrations. (`Program.cs:68-71`)
- Configures database access and health checks. (`Program.cs:19-31`, `Program.cs:77-78`)

**Business rules**
1. If the database connection string is null/empty or contains `InMemory`, the application uses an in-memory database named `DefaultDb`; otherwise it uses PostgreSQL with the configured connection string. (`Program.cs:19-31`)
2. JWT bearer authentication is configured only when the `Auth` section can be bound to options. (`Program.cs:34-63`)
3. When an auth secret is non-empty, issuer, audience, lifetime and signing key validation are enabled using configured values. (`Program.cs:47-60`)
4. HTTPS redirection runs before authentication and authorization. (`Program.cs:94-97`)
5. Controller endpoints and `/health` are mapped after authentication/authorization middleware. (`Program.cs:96-100`)

**Validation and error behaviour**
Configuration validation is not explicit. Missing or placeholder auth/database values can lead to disabled JWT configuration, in-memory persistence, or runtime provider/authentication failures.

**Data touched**
The host configures access to `ApplicationDbContext`, `SampleEntities`, `Packages`, and the `Database`/`Auth` configuration sections.

**Security**
This feature installs the authentication/authorization middleware used by protected API features. Configuration values include auth and database settings that must be treated as secrets/configuration, not feature data.

**Depends on**
None. Applies to F-002 through F-010.

**Existing tests**
Covered indirectly by integration tests using `CustomWebApplicationFactory`: `source\AiToolkitNetApi.Tests\CustomWebApplicationFactory.cs:17-88`.

**Quirks and open questions**
- Q-011: Swagger is disabled in code but launch settings still open `swagger`.
- Q-012: The in-memory fallback is selected by string contents rather than an explicit environment/profile.

### F-002: Authenticate and authorize protected requests

- **Type:** cross-cutting
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** M
- **Actors / triggers:** API clients call endpoints decorated with `[Authorize]` or `[AllowAnonymous]`.
- **Source:** `source\AiToolkitNetApi\Program.cs:34-65`, `source\AiToolkitNetApi\Controllers\PackagesController.cs:29-30`, `source\AiToolkitNetApi\Controllers\PackagesController.cs:115-116`, `source\AiToolkitNetApi\Controllers\PackagesController.cs:150-151`, `source\AiToolkitNetApi\Controllers\SampleController.cs:28-29`, `source\AiToolkitNetApi\Controllers\SampleController.cs:38-99`

**Behaviour**
The API enables JWT bearer authentication and default authorization. Endpoints with `[Authorize]` require an authenticated principal. Endpoints with `[AllowAnonymous]` or no `[Authorize]` are public. Package registration uses the authenticated user name when present; otherwise it records `System`.

**Inputs**
- Authorization headers/tokens supplied by clients.
- Auth configuration values from `AuthOptions`.
- Controller authorization attributes.

**Outputs and side effects**
- Allows protected handlers to run when authorization succeeds.
- Prevents protected handlers from running when authorization fails.
- Supplies `User.Identity.Name` for package creation auditing when available. (`PackagesController.cs:38-43`)

**Business rules**
1. `POST /api/packages`, `GET /api/packages/{id:int}`, and `GET /api/packages` require authorization. (`PackagesController.cs:29-30`, `PackagesController.cs:115-116`, `PackagesController.cs:150-151`)
2. `GET /api/packages/track/{trackingNumber}` is public because it has no `[Authorize]`. (`PackagesController.cs:82-84`)
3. `GET /api/sample` is explicitly anonymous. (`SampleController.cs:28-29`)
4. `GET /api/sample/{id}`, `POST /api/sample`, `PUT /api/sample/{id}`, and `DELETE /api/sample/{id}` require authorization. (`SampleController.cs:38-99`)
5. Package creation records the authenticated user name; if no name is available it records `System`. (`PackagesController.cs:38-43`, `PackageService.cs:45-54`)

**Validation and error behaviour**
Failed authorization is handled by the framework before controller logic. The source does not define custom unauthorized/forbidden response bodies.

**Data touched**
Package creation writes `Packages.CreatedBy`. (`PackageService.cs:45-54`, `Package.cs:42-46`)

**Security**
Access control is attribute-based and action-level. No roles, scopes, ownership checks or policy names were found.

**Depends on**
F-001.

**Existing tests**
Sample authorization expectations: `source\AiToolkitNetApi.Tests\Integration\SampleControllerTests.cs:42-98`. Test auth override: `source\AiToolkitNetApi.Tests\CustomWebApplicationFactory.cs:45-52`, `source\AiToolkitNetApi.Tests\CustomWebApplicationFactory.cs:120-143`.

**Quirks and open questions**
- Q-013: Integration tests install a test authentication handler that always succeeds, while some sample tests expect unauthorized responses without credentials.
- Q-014: The deployed identity provider and signing mode are unknown.

### F-003: Validate requests and map errors to responses

- **Type:** cross-cutting
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** M
- **Actors / triggers:** API clients submit request bodies/path/query values; controller/service code throws validation or persistence exceptions.
- **Source:** `source\AiToolkitNetApi\Models\DTOs\PackageDtos.cs:9-33`, `source\AiToolkitNetApi\Controllers\PackagesController.cs:34-73`, `source\AiToolkitNetApi\Controllers\PackagesController.cs:87-109`, `source\AiToolkitNetApi\Controllers\PackagesController.cs:121-143`, `source\AiToolkitNetApi\Controllers\PackagesController.cs:156-169`, `source\AiToolkitNetApi\Controllers\SampleController.cs:40-109`

**Behaviour**
The API relies on MVC model validation for DataAnnotations, explicit service validation for package tracking numbers, controller-level exception handling for package endpoints, and default framework behaviour for sample endpoints. Package endpoints return custom `ErrorResponseDto` for controller-caught errors.

**Inputs**
- `CreatePackageDto` request body.
- Path values: tracking number, package id, sample id.
- Query values: `skip`, `take`.
- Exceptions from service/repository/database operations.

**Outputs and side effects**
- Rejects invalid package requests before or during controller execution.
- Returns package-specific custom error bodies for selected exceptions.
- Logs package registration/retrieval failures.

**Business rules**
1. A supplied tracking number must match `^PKG-\d{5}$`; DataAnnotations use message `Tracking number must follow format: PKG-XXXXX`, while service validation throws `Invalid tracking number format. Expected format: PKG-XXXXX`. (`PackageDtos.cs:9-13`, `PackageService.cs:24-30`)
2. Package origin warehouse is required and max length 200. (`PackageDtos.cs:23-27`)
3. Package final destination is required and max length 200. (`PackageDtos.cs:29-33`)
4. Package shipment reference is optional and max length 100. (`PackageDtos.cs:16-20`)
5. Package controller maps duplicate tracking-number errors containing `unique` to HTTP 409. (`PackagesController.cs:59-67`)
6. Package controller maps unexpected exceptions to HTTP 500 with generic error text. (`PackagesController.cs:68-73`, `PackagesController.cs:102-109`, `PackagesController.cs:136-143`, `PackagesController.cs:163-169`)
7. Sample update returns HTTP 400 when path id does not equal body id. (`SampleController.cs:68-75`)
8. Sample update catches concurrency exceptions and returns 404 only when the row no longer exists; otherwise it rethrows. (`SampleController.cs:79-89`)

**Validation and error behaviour**
Package endpoints can return framework-generated validation responses, custom `ErrorResponseDto`, `NotFound`, `Conflict`, or generic `500` responses depending on where validation/error occurs. Sample endpoints return default framework responses or bare status codes.

**Data touched**
Validation protects `Packages.TrackingNumber`, `Packages.ShipmentReference`, `Packages.OriginWarehouse`, `Packages.FinalDestination`, and sample update ids.

**Security**
Error bodies do not intentionally include secrets. Package duplicate/invalid errors include exception details; unexpected errors use generic text.

**Depends on**
F-001, F-002.

**Existing tests**
Package validation/error tests: `PackageRegistrationTests.cs:69-149`, `PackageRegistrationTests.cs:176-189`. Sample update/delete auth tests: `SampleControllerTests.cs:42-98`.

**Quirks and open questions**
- Q-015: Package tracking-number validation has two possible error shapes/messages depending on MVC validation versus service validation.
- Q-016: Negative `skip` or `take` values are not explicitly rejected before repository paging.

### F-004: Report API status and ping

- **Type:** api
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** S
- **Actors / triggers:** Any API client sends unauthenticated GET requests to status endpoints.
- **Source:** `source\AiToolkitNetApi\Controllers\StatusController.cs:8-39`

**Behaviour**
The API exposes two public connectivity endpoints. `GET /api/status` returns an object containing status `Running`, the current UTC timestamp, and version `1.0.0`. `GET /api/status/ping` returns `{ Message = "pong" }`.

**Inputs**
No request body. The status timestamp comes from the server clock.

**Outputs and side effects**
- `GET /api/status` returns HTTP 200 with status, timestamp, and version. (`StatusController.cs:22-31`)
- `GET /api/status/ping` returns HTTP 200 with `pong`. (`StatusController.cs:36-39`)
- No database writes or external calls.

**Business rules**
1. Status text is always `Running`. (`StatusController.cs:26`)
2. Timestamp is generated with `DateTime.UtcNow` at request time. (`StatusController.cs:27`)
3. Version is always `1.0.0`. (`StatusController.cs:28`)

**Validation and error behaviour**
No explicit validation or error handling.

**Data touched**
None.

**Security**
No `[Authorize]` attribute; endpoints are public.

**Depends on**
F-001.

**Existing tests**
`StatusControllerTests.Get_ReturnsSuccessStatusCode`, `Get_ReturnsStatusObject`, `Ping_ReturnsSuccessStatusCode`, `Ping_ReturnsPongMessage` in `source\AiToolkitNetApi.Tests\Integration\StatusControllerTests.cs:19-60`.

**Quirks and open questions**
- Timestamp format/casing is framework serialization dependent; tests accept either `Timestamp` or `timestamp`.

### F-005: Report service health

- **Type:** api
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** S
- **Actors / triggers:** Monitoring systems or clients send GET requests to `/health`.
- **Source:** `source\AiToolkitNetApi\Program.cs:77-78`, `source\AiToolkitNetApi\Program.cs:100`

**Behaviour**
The API exposes a health endpoint backed by ASP.NET Core health checks and an `ApplicationDbContext` check.

**Inputs**
No request body. The health outcome depends on application/database health.

**Outputs and side effects**
- `GET /health` is mapped as a health endpoint. (`Program.cs:100`)
- Health checks include the application database context. (`Program.cs:77-78`)

**Business rules**
1. Health status includes database context availability.
2. The health endpoint is public because no authorization is attached to the mapped health check.

**Validation and error behaviour**
Health-check response formatting is framework default.

**Data touched**
Reads/opens database context for health verification; no business data mutation.

**Security**
Public endpoint. No custom health details filtering is defined.

**Depends on**
F-001.

**Existing tests**
`HealthCheckTests.HealthCheck_ReturnsHealthy` in `source\AiToolkitNetApi.Tests\Integration\HealthCheckTests.cs:19-27`.

**Quirks and open questions**
- Q-017: It is unclear whether external clients rely on the default health response body.

### F-006: List sample entities publicly

- **Type:** api
- **Work unit:** WU-001
- **Status:** ambiguous
- **Complexity:** S
- **Actors / triggers:** Any API client sends `GET /api/sample`.
- **Source:** `source\AiToolkitNetApi\Controllers\SampleController.cs:12-31`, `source\AiToolkitNetApi\Data\ApplicationDbContext.cs:20-29`, `source\AiToolkitNetApi\Models\SampleEntity.cs:3-11`

**Behaviour**
The API returns all sample entities from persistence without authentication.

**Inputs**
No request body or query filters.

**Outputs and side effects**
- Returns HTTP 200 with all `SampleEntity` records. (`SampleController.cs:28-31`)
- No writes or external calls.

**Business rules**
1. The endpoint is explicitly anonymous. (`SampleController.cs:28-29`)
2. All sample records are returned with no paging, filtering or ordering defined in controller code. (`SampleController.cs:28-31`)
3. Sample entity name is required and limited to 200 characters by model configuration. (`ApplicationDbContext.cs:22-29`)
4. Sample description is optional and limited to 1000 characters by model configuration. (`ApplicationDbContext.cs:25`)
5. Sample names are indexed. (`ApplicationDbContext.cs:28`)

**Validation and error behaviour**
No explicit validation or error handling. Framework/database exceptions propagate to default handling.

**Data touched**
Reads `SampleEntities`: `Id`, `Name`, `Description`, `CreatedAt`.

**Security**
Public via `[AllowAnonymous]`.

**Depends on**
F-001, F-003.

**Existing tests**
`SampleControllerTests.GetAll_ReturnsSuccessStatusCode`, `GetAll_ReturnsListOfEntities` in `source\AiToolkitNetApi.Tests\Integration\SampleControllerTests.cs:21-39`.

**Quirks and open questions**
- Q-018: The source labels this as sample/demo behaviour; it is unclear whether it is production scope.

### F-007: Manage individual sample entities

- **Type:** api
- **Work unit:** WU-001
- **Status:** ambiguous
- **Complexity:** M
- **Actors / triggers:** Authenticated API clients send protected sample entity requests.
- **Source:** `source\AiToolkitNetApi\Controllers\SampleController.cs:38-109`, `source\AiToolkitNetApi\Data\ApplicationDbContext.cs:20-29`, `source\AiToolkitNetApi\Models\SampleEntity.cs:3-11`

**Behaviour**
Authenticated clients can retrieve a sample entity by id, create a sample entity, update a sample entity when the path id matches the body id, and delete a sample entity.

**Inputs**
- Path `id` for get/update/delete.
- Request body `SampleEntity` for create/update.

**Outputs and side effects**
- `GET /api/sample/{id}` returns the entity or 404. (`SampleController.cs:38-51`)
- `POST /api/sample` persists a new entity and returns 201 with `Location` through `CreatedAtAction`. (`SampleController.cs:55-64`)
- `PUT /api/sample/{id}` marks the entity modified, saves it, and returns 204. (`SampleController.cs:68-92`)
- `DELETE /api/sample/{id}` removes the entity and returns 204. (`SampleController.cs:98-109`)

**Business rules**
1. All individual sample operations require authorization. (`SampleController.cs:38-99`)
2. Get/delete return 404 when no entity exists for the id. (`SampleController.cs:42-47`, `SampleController.cs:100-105`)
3. Create saves whatever entity body the framework binds. (`SampleController.cs:55-60`)
4. Update rejects mismatched path/body ids with 400. (`SampleController.cs:68-75`)
5. Update checks existence after concurrency exceptions; if missing it returns 404, otherwise it rethrows. (`SampleController.cs:79-89`)

**Validation and error behaviour**
No DataAnnotations are present on `SampleEntity`; database model constraints can reject invalid data. Framework/model/database exceptions use default handling except for explicit id mismatch/not found/concurrency branches.

**Data touched**
Reads/writes/deletes `SampleEntities`: `Id`, `Name`, `Description`, `CreatedAt`.

**Security**
All endpoints require authenticated requests; no role/ownership checks.

**Depends on**
F-001, F-002, F-003.

**Existing tests**
Authorization expectations in `source\AiToolkitNetApi.Tests\Integration\SampleControllerTests.cs:42-98`.

**Quirks and open questions**
- Q-018: It is unclear whether sample CRUD is production scope or scaffolding/demo code.
- Q-013: Test authentication setup may conflict with tests expecting unauthorized sample requests.

### F-008: Register a package

- **Type:** api
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** L
- **Actors / triggers:** Authenticated API client sends `POST /api/packages`.
- **Source:** `source\AiToolkitNetApi\Controllers\PackagesController.cs:29-73`, `source\AiToolkitNetApi\Services\PackageService.cs:17-60`, `source\AiToolkitNetApi\Services\PackageService.cs:83-119`, `source\AiToolkitNetApi\Repositories\PackageRepository.cs:26-38`, `source\AiToolkitNetApi\Models\Package.cs:3-46`, `source\AiToolkitNetApi\Models\DTOs\PackageDtos.cs:7-33`, `source\AiToolkitNetApi\Data\ApplicationDbContext.cs:31-39`

**Behaviour**
An authenticated client registers a package with origin and destination, optional shipment reference, and optional custom tracking number. If no tracking number is provided, the service generates a `PKG-#####` value and retries until it finds one that does not already exist, up to 100 attempts. The package is persisted with status `Created`, UTC creation timestamp, and creator name, then returned with HTTP 201.

**Inputs**
- Request body `CreatePackageDto`: optional `TrackingNumber`, optional `ShipmentReference`, required `OriginWarehouse`, required `FinalDestination`.
- Authenticated user name, if present.
- Current UTC time and random number generator.
- Existing package records for uniqueness checks.

**Outputs and side effects**
- Writes a `Packages` row. (`PackageRepository.cs:32-38`)
- Returns HTTP 201 with `PackageResponseDto` and route values for tracking lookup. (`PackagesController.cs:45-49`)
- Logs successful registration and warning/error paths. (`PackagesController.cs:42-71`)

**Business rules**
1. Registering a package requires authorization. (`PackagesController.cs:29-30`)
2. A provided tracking number must match `^PKG-\d{5}$`; otherwise registration is rejected. (`PackageService.cs:22-31`, `PackageDtos.cs:9-13`)
3. If tracking number is omitted, the service generates `PKG-` plus a five-digit random number. (`PackageService.cs:83-105`)
4. Generated tracking-number attempts stop with an exception after 100 attempts. (`PackageService.cs:93-101`)
5. Tracking number must be unique before insert. (`PackageService.cs:34-38`, `PackageRepository.cs:26-30`, `ApplicationDbContext.cs:33-35`)
6. New packages always start with `CurrentStatus = "Created"`. (`PackageService.cs:50`, `Package.cs:34-36`)
7. New packages use `DateTime.UtcNow` as `CreatedAt`. (`PackageService.cs:51`)
8. New packages use the supplied authenticated user name, or `System` when none is supplied. (`PackagesController.cs:38-43`, `PackageService.cs:52`)
9. Response DTO omits `CreatedBy`. (`PackageService.cs:108-119`, `PackageDtos.cs:38-47`)

**Validation and error behaviour**
- Invalid tracking format from the service maps to HTTP 400 with `Error = "Invalid tracking number format"`. (`PackagesController.cs:51-57`)
- Duplicate tracking number maps to HTTP 409 with `Error = "Tracking number must be unique"`. (`PackagesController.cs:59-67`)
- Unexpected errors map to HTTP 500 with generic message. (`PackagesController.cs:68-73`)
- MVC model validation can reject invalid DTOs before the controller body runs.

**Data touched**
Writes/reads `Packages`: `Id`, `TrackingNumber`, `ShipmentReference`, `OriginWarehouse`, `FinalDestination`, `CurrentStatus`, `CreatedAt`, `CreatedBy`. Database constraints: required tracking/origin/destination/status/creator, max lengths, unique tracking number.

**Security**
Requires authenticated request. No roles/ownership checks. Creator is captured from `User.Identity.Name` when available.

**Depends on**
F-001, F-002, F-003.

**Existing tests**
Unit tests in `source\AiToolkitNetApi.Tests\Unit\PackageServiceTests.cs:24-171`. Integration tests in `source\AiToolkitNetApi.Tests\Integration\PackageRegistrationTests.cs:20-149`.

**Quirks and open questions**
- Q-019: `Random.Next(10000, 99999)` never generates `99999` even though the validation pattern allows `PKG-99999`.
- Q-015: Error shape can differ between MVC validation and service/controller validation.

### F-009: Track a package publicly by tracking number

- **Type:** api
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** S
- **Actors / triggers:** Any API client sends `GET /api/packages/track/{trackingNumber}`.
- **Source:** `source\AiToolkitNetApi\Controllers\PackagesController.cs:82-109`, `source\AiToolkitNetApi\Services\PackageService.cs:62-66`, `source\AiToolkitNetApi\Repositories\PackageRepository.cs:14-19`

**Behaviour**
The API lets public clients look up a package by tracking number. If found, it returns package details; if not, it returns a custom 404 error body.

**Inputs**
- Path `trackingNumber`.

**Outputs and side effects**
- Returns HTTP 200 with `PackageResponseDto` when found. (`PackagesController.cs:87-99`)
- Returns HTTP 404 with `Error = "Package not found"` and details when missing. (`PackagesController.cs:91-97`)
- Logs unexpected retrieval errors and returns HTTP 500. (`PackagesController.cs:102-109`)
- No writes.

**Business rules**
1. Tracking lookup is public; no `[Authorize]` is present. (`PackagesController.cs:82-84`)
2. Lookup matches exact tracking number in `Packages`. (`PackageRepository.cs:14-19`)
3. Missing tracking numbers produce HTTP 404 with the requested tracking number in details. (`PackagesController.cs:91-97`)

**Validation and error behaviour**
No explicit tracking-number format validation is applied on lookup. Unexpected errors return HTTP 500 with generic error text.

**Data touched**
Reads `Packages` by `TrackingNumber`; returns `Id`, `TrackingNumber`, `ShipmentReference`, `OriginWarehouse`, `FinalDestination`, `CurrentStatus`, `CreatedAt`.

**Security**
Public endpoint. No ownership checks.

**Depends on**
F-001, F-003.

**Existing tests**
`TrackPackage_WithExistingTrackingNumber_ReturnsPackage`, `TrackPackage_WithNonExistingTrackingNumber_ReturnsNotFound` in `source\AiToolkitNetApi.Tests\Integration\PackageRegistrationTests.cs:151-189`; unit lookup tests in `PackageServiceTests.cs:174-214`.

**Quirks and open questions**
- Q-020: Public tracking endpoint exposes package origin/destination/status without authentication; confirm this is intended.

### F-010: Retrieve package details and package list for authenticated users

- **Type:** api
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** M
- **Actors / triggers:** Authenticated API clients send `GET /api/packages/{id:int}` or `GET /api/packages?skip=&take=`.
- **Source:** `source\AiToolkitNetApi\Controllers\PackagesController.cs:115-169`, `source\AiToolkitNetApi\Services\PackageService.cs:68-81`, `source\AiToolkitNetApi\Repositories\PackageRepository.cs:21-24`, `source\AiToolkitNetApi\Repositories\PackageRepository.cs:46-53`

**Behaviour**
Authenticated clients can retrieve a package by internal id or list packages with pagination. Lists are ordered newest first by `CreatedAt`, skip a requested number of rows, and return up to the requested amount capped at 100.

**Inputs**
- Path `id` for single package lookup.
- Query `skip`, default 0.
- Query `take`, default 50.

**Outputs and side effects**
- Package-by-id returns HTTP 200 with details or 404 with custom error body. (`PackagesController.cs:121-133`)
- Package list returns HTTP 200 with package DTOs. (`PackagesController.cs:156-160`)
- No writes.

**Business rules**
1. Both endpoints require authorization. (`PackagesController.cs:115-116`, `PackagesController.cs:150-151`)
2. Missing package id returns HTTP 404 with `Error = "Package not found"` and id details. (`PackagesController.cs:125-132`)
3. List requests cap `take` at 100. (`PackagesController.cs:156-158`)
4. List order is descending by `CreatedAt`. (`PackageRepository.cs:46-53`)
5. List applies `Skip(skip).Take(take)` after ordering. (`PackageRepository.cs:46-53`)

**Validation and error behaviour**
No explicit lower-bound validation for `skip` or `take`. Unexpected errors return HTTP 500 with generic error text. (`PackagesController.cs:136-143`, `PackagesController.cs:163-169`)

**Data touched**
Reads `Packages` by `Id` or list order; returns DTO fields except `CreatedBy`.

**Security**
Requires authenticated request. No role/ownership filters.

**Depends on**
F-001, F-002, F-003.

**Existing tests**
`GetAllPackages_ReturnsPackageList`, `GetAllPackages_WithPagination_ReturnsLimitedResults` in `source\AiToolkitNetApi.Tests\Integration\PackageRegistrationTests.cs:190-240`; unit tests in `PackageServiceTests.cs:216-263`.

**Quirks and open questions**
- Q-016: Negative pagination values are not explicitly handled.

## WU-001 source-file coverage
| Source file | Feature mapping |
|---|---|
| `source\AiToolkitNetApi\AiToolkitNetApi.csproj` | F-001 configuration/build metadata |
| `source\AiToolkitNetApi\AiToolkitNetApi.csproj.user` | Configuration artifact; active debug profile only |
| `source\AiToolkitNetApi\appsettings.json` | F-001, F-002 configuration |
| `source\AiToolkitNetApi\appsettings.Development.json` | F-001, F-002 configuration |
| `source\AiToolkitNetApi\Controllers\PackagesController.cs` | F-002, F-003, F-008, F-009, F-010 |
| `source\AiToolkitNetApi\Controllers\SampleController.cs` | F-002, F-003, F-006, F-007 |
| `source\AiToolkitNetApi\Controllers\StatusController.cs` | F-004 |
| `source\AiToolkitNetApi\Data\ApplicationDbContext.cs` | F-001, F-006, F-007, F-008, F-010 |
| `source\AiToolkitNetApi\Migrations\20260130162434_AddPackageEntity.cs` | F-006, F-008 persistence schema |
| `source\AiToolkitNetApi\Migrations\20260130162434_AddPackageEntity.Designer.cs` | Generated schema snapshot for F-006, F-008 |
| `source\AiToolkitNetApi\Migrations\ApplicationDbContextModelSnapshot.cs` | Generated model snapshot for F-006, F-008 |
| `source\AiToolkitNetApi\Models\DTOs\PackageDtos.cs` | F-003, F-008, F-009, F-010 |
| `source\AiToolkitNetApi\Models\Package.cs` | F-008, F-009, F-010 |
| `source\AiToolkitNetApi\Models\SampleEntity.cs` | F-006, F-007 |
| `source\AiToolkitNetApi\Options\AuthOptions.cs` | F-001, F-002 |
| `source\AiToolkitNetApi\Options\DatabaseOptions.cs` | F-001 |
| `source\AiToolkitNetApi\Program.cs` | F-001, F-002, F-005 |
| `source\AiToolkitNetApi\Properties\launchSettings.json` | F-001 configuration |
| `source\AiToolkitNetApi\Repositories\IPackageRepository.cs` | F-008, F-009, F-010 |
| `source\AiToolkitNetApi\Repositories\PackageRepository.cs` | F-008, F-009, F-010 |
| `source\AiToolkitNetApi\Services\IPackageService.cs` | F-008, F-009, F-010 |
| `source\AiToolkitNetApi\Services\PackageService.cs` | F-008, F-009, F-010 |
