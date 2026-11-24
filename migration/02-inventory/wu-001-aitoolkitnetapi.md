# WU-001: AiToolkitNetApi (API)

Paths are relative to `source/AiToolkitNetApi/` unless stated. Out of scope (Q-006): `Controllers/SampleController.cs`, `Models/SampleEntity.cs` and the `SampleEntities` table.

Conventions: behaviour marked `inferred` comes from framework defaults or reading, not from a test or an explicit line, and should be confirmed by a reference run in stage 05. JSON names in this document are given as the framework serializes them by default (see F-015).

## Functional features

### F-001: Register a package
- **Type:** api
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** L
- **Actors / triggers:** an authenticated client sends `POST /api/packages` with a JSON body (`Controllers/PackagesController.cs:29-34`)
- **Source:** `Controllers/PackagesController.cs:29-75`, `Services/PackageService.cs:22-66,89-110`, `Repositories/PackageRepository.cs:30-41`, `Models/DTOs/PackageDtos.cs:8-35`, `Models/Package.cs:6-47`

**Behaviour**
1. The caller must be authenticated (F-009).
2. The body is validated against the create-package rules (F-010). A body that breaks them is rejected before any registration logic runs.
3. The creating user is the identity name of the caller, or the text `System` when the caller has no name (`PackagesController.cs:39`).
4. If the body carries a non-empty tracking number, it is used. Otherwise a tracking number is generated (rule 3 below).
5. If a package with that tracking number already exists, registration is refused.
6. A new package is stored with status `Created`, creation time set to the current UTC time, and the creating user recorded (`PackageService.cs:50-59`).
7. The response is `201 Created` with the stored package and a `Location` header that points to the track-by-number endpoint of the new package (`PackagesController.cs:46-49`).

**Inputs**
| Field | Type | Constraint | Source |
|---|---|---|---|
| `trackingNumber` | string, optional | must match `^PKG-\d{5}$` when non-empty (`PackageDtos.cs:13`); empty or absent means "generate" | body |
| `shipmentReference` | string, optional | max 100 characters (`PackageDtos.cs:19`) | body |
| `originWarehouse` | string, required | required, max 200 (`PackageDtos.cs:25-26`) | body |
| `finalDestination` | string, required | required, max 200 (`PackageDtos.cs:31-32`) | body |

**Outputs and side effects**
- `201`: package response with `id`, `trackingNumber`, `shipmentReference`, `originWarehouse`, `finalDestination`, `currentStatus` (always `Created` here), `createdAt` (`PackageDtos.cs:40-49`). The creating user is stored but not returned (`PackageService.cs:115-127`).
- One row inserted into `Packages` (F-014). Information log on success (F-016).

**Business rules**
1. Tracking number format is `PKG-` followed by exactly five digits (`PackageService.cs:15,30-33`; `PackageDtos.cs:13`).
2. Tracking numbers are unique across all packages: checked before insert for provided and generated numbers (`PackageService.cs:44-47`), and backed by a unique index (F-014).
3. Generation (`PackageService.cs:89-110`): pick a random integer from 10000 up to but excluding 99999 (so `PKG-10000` to `PKG-99998`), form `PKG-<n>`, and retry while it exists. After the 100th candidate is generated the process stops with an error without checking that candidate.
4. New packages always start in status `Created` (`PackageService.cs:56`).
5. Creation time is server UTC time, not client supplied (`PackageService.cs:57`).
6. Strings are stored as given: no trimming or case change.

**Validation and error behaviour**
| Condition | Result |
|---|---|
| Body breaks DataAnnotations rules (F-010) | `400`, framework validation body (not the error format below) |
| Format check fails inside the service (same pattern as the DTO) | `400` `{error: "Invalid tracking number format", details: "<message>"}` (`PackagesController.cs:51-59`, `PackageService.cs:30-33`). Not reachable through HTTP while the DTO rule rejects first (`inferred`) |
| Tracking number already exists | `409` `{error: "Tracking number must be unique", details: "Tracking number must be unique"}` (`PackagesController.cs:60-68`, `PackageService.cs:44-47`) |
| Generator gives up after the maximum attempts | message "Unable to generate unique tracking number after maximum attempts" contains `unique`, so it is also reported as `409` with `error: "Tracking number must be unique"` and the long message in `details` (`PackageService.cs:102-105`, `PackagesController.cs:60`) |
| Any other exception, including a database error | `500` `{error: "An error occurred while registering the package", details: null}` (`PackagesController.cs:69-74`) |

**Data touched**
`Packages` (insert; read for uniqueness check). See F-014.

**Security**
Authenticated callers only (F-008, F-009). The caller's name is recorded as creator.

**Depends on**
F-008, F-009, F-010, F-011, F-013, F-014, F-016.

**Existing tests**
`PackageRegistrationTests`: `RegisterPackage_WithValidData_ReturnsCreated`, `_WithCustomTrackingNumber_UsesProvidedNumber`, `_WithInvalidTrackingNumberFormat_ReturnsBadRequest`, `_WithDuplicateTrackingNumber_ReturnsConflict`, `_WithoutOriginWarehouse_ReturnsBadRequest`, `_WithoutFinalDestination_ReturnsBadRequest`. `PackageServiceTests`: `RegisterPackageAsync_WithValidData_CreatesPackage`, `_WithCustomTrackingNumber_UsesProvidedNumber`, `_WithInvalidTrackingNumberFormat_ThrowsArgumentException`, `_WithDuplicateTrackingNumber_ThrowsInvalidOperationException`, `_GeneratesUniqueTrackingNumber`.

**Quirks and open questions**
- Q1 (quirk): the generator's 100th attempt throws without checking the candidate, so at most 99 candidates are checked (`PackageService.cs:98-107`). The generator also never produces `PKG-99999` or numbers below `PKG-10000`.
- Q2 (quirk): running out of generation attempts is reported as a duplicate (`409`), because of the message text match (`PackagesController.cs:60`).
- Q3 (quirk, `inferred`): the .NET `\d` in the pattern matches any Unicode decimal digit, so non-ASCII digits could pass the format check. See Q-010.
- Q4 (quirk): uniqueness is a check-then-insert with a shared non-thread-safe random generator (`PackageService.cs:14`). Two concurrent requests can pass the check; the unique index (PostgreSQL) then fails the insert and the caller gets `500` rather than `409` (`inferred`). With the in-memory store there is no unique index (F-013).
- Q5: the `Location` header path casing comes from route generation (`inferred`: `/api/Packages/track/<number>`). See Q-010.
- Q6: `PackageRepository.UpdateAsync` exists but nothing calls it (dead code, see completeness check).
- Q7 (quirk): the service check `^PKG-\d{5}$` with `IsMatch` accepts a final newline, because `$` also matches before it (`PackageService.cs:15,30`), while the DTO rule requires a full match and rejects it. The difference cannot be seen through HTTP. Ported as is in T-012.

### F-002: Track a package by tracking number
- **Type:** api
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** S
- **Actors / triggers:** anyone (no authentication) calls `GET /api/packages/track/{trackingNumber}` (`PackagesController.cs:82-85`)
- **Source:** `Controllers/PackagesController.cs:82-108`, `Services/PackageService.cs:68-72`, `Repositories/PackageRepository.cs:19-23`

**Behaviour**
Looks up a package by its tracking number and returns it. The endpoint is public.

**Inputs**
`trackingNumber` (route segment, string). No format check: any text is looked up.

**Outputs and side effects**
- `200` package response (same fields as F-001).
- `404` `{error: "Package not found", details: "No package found with tracking number: <value>"}` when no package matches (`PackagesController.cs:91-98`).
- `500` `{error: "An error occurred while retrieving the package", details: null}` on any exception (`PackagesController.cs:102-107`).
- Error log on exception (F-016).

**Business rules**
1. Match is exact on the stored tracking number (`PackageRepository.cs:21-22`). Case sensitivity follows the database comparison (`inferred`: case-sensitive on PostgreSQL).
2. First match is returned; the unique index guarantees at most one (F-014).

**Validation and error behaviour**
As above. The tracking number is echoed back inside `details`.

**Data touched**
`Packages` (read).

**Security**
Public. Anyone who knows a tracking number can read the package, including origin and destination.

**Depends on**
F-011, F-013, F-014, F-016.

**Existing tests**
`PackageRegistrationTests.TrackPackage_WithExistingTrackingNumber_ReturnsPackage`, `TrackPackage_WithNonExistingTrackingNumber_ReturnsNotFound`; `PackageServiceTests.GetPackageByTrackingNumberAsync_ExistingPackage_ReturnsPackage`, `_NonExistingPackage_ReturnsNull`.

**Quirks and open questions**
- The test for the not-found case runs with the test authentication handler; the real endpoint is anonymous either way.

### F-003: Get a package by ID
- **Type:** api
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** S
- **Actors / triggers:** an authenticated client calls `GET /api/packages/{id}` where `id` is an integer (`PackagesController.cs:115-119`)
- **Source:** `Controllers/PackagesController.cs:115-142`, `Services/PackageService.cs:74-78`, `Repositories/PackageRepository.cs:25-28`

**Behaviour**
Returns the package with the given internal numeric ID.

**Inputs**
`id` (route segment). The route only matches integers (`{id:int}`); any other value does not reach the action (the framework answers `404`, `inferred`).

**Outputs and side effects**
- `200` package response.
- `404` `{error: "Package not found", details: "No package found with ID: <id>"}` (`PackagesController.cs:125-132`).
- `500` `{error: "An error occurred while retrieving the package", details: null}` on any exception (`PackagesController.cs:136-141`).
- `401` when not authenticated (F-009).

**Business rules**
1. Primary key lookup (`PackageRepository.cs:27`).
2. Route precedence: `track/{trackingNumber}` and `{id:int}` do not conflict because the literal segment `track` is required for the first.

**Data touched**
`Packages` (read).

**Security**
Authenticated callers only.

**Depends on**
F-008, F-009, F-011, F-013, F-014, F-016.

**Existing tests**
`PackageServiceTests.GetPackageByIdAsync_ExistingPackage_ReturnsPackage` (service level only). No integration test exercises this endpoint.

**Quirks and open questions**
- No HTTP-level test exists for this endpoint, including the `404` response.

### F-004: List packages with paging
- **Type:** api
- **Work unit:** WU-001
- **Status:** ambiguous (paging edge cases)
- **Complexity:** M
- **Actors / triggers:** an authenticated client calls `GET /api/packages?skip=<n>&take=<n>` (`PackagesController.cs:150-153`)
- **Source:** `Controllers/PackagesController.cs:150-169`, `Services/PackageService.cs:80-84`, `Repositories/PackageRepository.cs:50-57`

**Behaviour**
Returns a page of packages, newest first.

**Inputs**
| Field | Type | Default | Rule |
|---|---|---|---|
| `skip` | integer, query | 0 | none |
| `take` | integer, query | 50 | capped at 100 (`PackagesController.cs:158`) |

**Outputs and side effects**
- `200` JSON array of package responses (no total count, no paging metadata).
- `500` `{error: "An error occurred while retrieving packages", details: null}` on any exception (`PackagesController.cs:163-168`).
- `401` when not authenticated.

**Business rules**
1. Order is creation time descending (`PackageRepository.cs:54`). There is no tie-breaker, so packages with equal creation time have no defined relative order.
2. Only an upper bound is applied to `take`. There is no lower bound and no check on `skip`.
3. The cap applies silently: `take=500` returns at most 100.

**Validation and error behaviour**
A non-integer `skip` or `take` is rejected by the framework with `400` (`inferred`, F-010).

**Data touched**
`Packages` (read).

**Security**
Authenticated callers only. Lists every package of every user.

**Depends on**
F-008, F-009, F-010, F-011, F-013, F-014, F-016.

**Existing tests**
`PackageRegistrationTests.GetAllPackages_ReturnsPackageList`, `GetAllPackages_WithPagination_ReturnsLimitedResults`; `PackageServiceTests.GetAllPackagesAsync_ReturnsPackages`.

**Quirks and open questions**
- Negative `skip` or `take`: behaviour depends on the data provider (`inferred`: the in-memory provider treats negatives as zero or empty; PostgreSQL rejects a negative offset or limit, which becomes `500`). See Q-010.
- `take=0` returns an empty list (`inferred`).
- The existing tests do not assert order or the cap.

### F-005: Report API status
- **Type:** api
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** S
- **Actors / triggers:** anyone calls `GET /api/status` (`Controllers/StatusController.cs:22-23`)
- **Source:** `Controllers/StatusController.cs:19-31`

**Behaviour**
Returns a small JSON object that says the API is running, with the current UTC time and a fixed version.

**Outputs and side effects**
`200` `{status: "Running", timestamp: <current UTC time>, version: "1.0.0"}` (`StatusController.cs:25-30`). The version is a constant in code.

**Business rules**
1. No dependencies: does not touch the database.
2. `timestamp` is `DateTime.UtcNow` (ISO 8601 in UTC, `inferred`).

**Security**
Public.

**Depends on**
F-015.

**Existing tests**
`StatusControllerTests.Get_ReturnsSuccessStatusCode`, `Get_ReturnsStatusObject` (checks the text `Running` and a `timestamp` key, case-insensitively).

**Quirks and open questions**
- None.

### F-006: Ping
- **Type:** api
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** S
- **Actors / triggers:** anyone calls `GET /api/status/ping` (`StatusController.cs:36-37`)
- **Source:** `Controllers/StatusController.cs:33-40`

**Behaviour**
Returns `200` `{message: "pong"}`.

**Security**
Public.

**Depends on**
F-015.

**Existing tests**
`StatusControllerTests.Ping_ReturnsSuccessStatusCode`, `Ping_ReturnsPongMessage`.

**Quirks and open questions**
- None.

### F-007: Health check
- **Type:** api
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** S
- **Actors / triggers:** a monitor or a person calls `GET /health` (`Program.cs:100`)
- **Source:** `Program.cs:77-78,100`

**Behaviour**
Reports whether the application can reach its database.

**Outputs and side effects**
`200` with the text `Healthy` when the database check passes. When the check fails, the framework default is `503` with the text `Unhealthy` (`inferred`). The health body is plain text, not JSON.

**Business rules**
1. The only check is a connectivity check of the application database context (`Program.cs:77-78`).
2. The endpoint requires no authentication.

**Data touched**
Database connection only.

**Security**
Public.

**Depends on**
F-013.

**Existing tests**
`HealthCheckTests.HealthCheck_ReturnsHealthy` (status `200`, body contains `Healthy`; uses the in-memory store).

**Quirks and open questions**
- The unhealthy path has no test.

## Cross-cutting features

### F-008: Authenticate requests with JWT bearer tokens
- **Type:** cross-cutting
- **Work unit:** WU-001
- **Status:** ambiguous (token validation with both an authority and a secret)
- **Complexity:** M
- **Actors / triggers:** every request that reaches an endpoint requiring authentication
- **Source:** `Program.cs:35-63`, `Options/AuthOptions.cs:6-15`, `appsettings.json:10-16`, `appsettings.Development.json:11-17`

**Behaviour**
1. Authentication is set up only when the `Auth` configuration section exists (`Program.cs:35-39`). It then registers JWT bearer as the default scheme.
2. The authority, audience and "require HTTPS for metadata" flag come from configuration (`Program.cs:44-46`). Metadata over HTTPS is required unless configured otherwise (default `true`, `AuthOptions.cs:14`).
3. When a non-empty `Secret` is configured, tokens must additionally have: issuer equal to `Issuer`, audience equal to `Audience`, a valid lifetime, and a signature verifiable with the UTF-8 bytes of the secret as a symmetric key (`Program.cs:48-60`).
4. A request without a valid token to a protected endpoint gets `401` (framework challenge, `inferred`).

**Inputs**
`Auth:Authority`, `Auth:Audience`, `Auth:Issuer`, `Auth:Secret`, `Auth:RequireHttpsMetadata`.

**Security**
Placeholder values are committed in both settings files. No real identity provider exists yet (intake Q-003). The secret is a plain configuration value.

**Depends on**
F-012.

**Existing tests**
None for real token validation. The test host replaces this feature with a handler that accepts every request (`CustomWebApplicationFactory.cs:34-53,120-143`).

**Quirks and open questions**
- Q-009: with both an authority and a secret configured, it is not clear from the code whether token validation also needs the authority's metadata to be reachable. A reference run is needed.
- If the `Auth` section is absent, no authentication scheme is registered but `[Authorize]` endpoints still exist (`inferred`: they fail with a server error).
- `AuthOptions` is registered with the options system (`Program.cs:15-16`) but never injected anywhere; the section is read directly instead.
- The token's name claim determines the creator name in F-001 (`PackagesController.cs:39`); how the name claim is mapped is a framework default (`inferred`).

### F-009: Enforce authorisation per endpoint
- **Type:** cross-cutting
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** S
- **Actors / triggers:** every request
- **Source:** `Program.cs:65,96-97`, `Controllers/PackagesController.cs:30,116,151`

**Behaviour**
Access is decided only by attributes: `[Authorize]` means "any authenticated caller", and an endpoint without an attribute is open. There are no roles, scopes, claims or ownership checks, and no default policy that applies to unmarked endpoints.

| Endpoint | Access |
|---|---|
| `POST /api/packages` | authenticated |
| `GET /api/packages/track/{trackingNumber}` | public |
| `GET /api/packages/{id}` | authenticated |
| `GET /api/packages` | authenticated |
| `GET /api/status`, `GET /api/status/ping` | public |
| `GET /health` | public |

**Security**
Any authenticated user can read all packages and register packages. There is no per-user data separation.

**Depends on**
F-008.

**Existing tests**
None for the unauthenticated path of package endpoints (the test host authenticates every request).

**Quirks and open questions**
- A new endpoint is open by default. That is the current behaviour and is preserved unless a human decides otherwise.

### F-010: Validate request input
- **Type:** cross-cutting
- **Work unit:** WU-001
- **Status:** ambiguous (framework-default response format)
- **Complexity:** M
- **Actors / triggers:** every request with a body or typed parameters
- **Source:** `Controllers/PackagesController.cs:11-13`, `Models/DTOs/PackageDtos.cs:8-35`, `Program.cs:74`

**Behaviour**
Controllers are marked as API controllers, so request binding and DataAnnotations validation run before the action. Failures return `400` automatically and the action is not called. This covers: the create-package rules in F-001 (format, lengths, required fields), invalid JSON, and non-numeric `skip`/`take` (`inferred`). A request body that is missing or not JSON is also rejected by the framework (`400` or `415`, `inferred`).

**Outputs and side effects**
`400` with the framework's validation problem body (`inferred`: `application/problem+json` with `type`, `title`, `status` and an `errors` map keyed by field), not the project's error format (F-011).

**Business rules**
1. Required string fields reject empty values; whitespace-only handling is the framework default (`inferred`).
2. The tracking-number pattern allows an empty value (it means "generate"); a non-empty value must match the pattern completely.
3. Non-nullable string properties are implicitly required by the framework when absent or null (`inferred`, nullable reference types are enabled in the project).

**Data touched**
None.

**Existing tests**
`RegisterPackage_WithInvalidTrackingNumberFormat_ReturnsBadRequest`, `_WithoutOriginWarehouse_ReturnsBadRequest`, `_WithoutFinalDestination_ReturnsBadRequest` (status only; the body shape is not asserted: the test says the error "may come from model validation or service").

**Quirks and open questions**
- Q-011: the body of validation failures differs from the project's own error format. Preserve it or unify it?

### F-011: Report errors in a uniform JSON format
- **Type:** cross-cutting
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** M
- **Actors / triggers:** any failure inside the package endpoints
- **Source:** `Models/DTOs/PackageDtos.cs:51-58`, `Controllers/PackagesController.cs:51-74,93-107,127-141,163-168`

**Behaviour**
Package endpoints return failures as `{error: <short text>, details: <text or null>}`. Each action catches exceptions itself and maps them; there is no application-wide exception handler. The mapping by endpoint:

| Endpoint | Condition | Status | `error` | `details` |
|---|---|---|---|---|
| Register | `ArgumentException` | 400 | Invalid tracking number format | exception message |
| Register | `InvalidOperationException` whose message contains `unique` | 409 | Tracking number must be unique | exception message |
| Register | any other exception | 500 | An error occurred while registering the package | null |
| Track | not found | 404 | Package not found | No package found with tracking number: `<n>` |
| Track | any exception | 500 | An error occurred while retrieving the package | null |
| Get by ID | not found | 404 | Package not found | No package found with ID: `<id>` |
| Get by ID | any exception | 500 | An error occurred while retrieving the package | null |
| List | any exception | 500 | An error occurred while retrieving packages | null |

Exception details are never leaked for `500` responses. The status and ping endpoints and the health check have no error mapping.

**Existing tests**
`RegisterPackage_WithDuplicateTrackingNumber_ReturnsConflict` (checks `error` contains `unique`), `TrackPackage_WithNonExistingTrackingNumber_ReturnsNotFound` (checks `error` contains `Package not found`).

**Quirks and open questions**
- The `409` rule matches on message text, so an unrelated `InvalidOperationException` with `unique` in the message would also become `409` (see F-001 Q2).
- The `500` paths are not covered by any test.

### F-012: Load configuration by environment
- **Type:** cross-cutting
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** S
- **Actors / triggers:** application start
- **Source:** `Program.cs:10-16`, `appsettings.json`, `appsettings.Development.json`, `Options/AuthOptions.cs`, `Options/DatabaseOptions.cs`, `Properties/launchSettings.json`

**Behaviour**
Settings are read from, in increasing precedence: `appsettings.json`, `appsettings.<Environment>.json`, environment variables and command-line arguments (framework defaults, `inferred`). Defined sections:

| Section | Keys | Default (base file) | Development override |
|---|---|---|---|
| `Logging` | log levels | Default `Information`, `Microsoft.AspNetCore` `Warning` | Default `Debug`, `Microsoft.AspNetCore` `Information` |
| `AllowedHosts` | host filter | `*` | not set |
| `Database` | `ConnectionString` | PostgreSQL on localhost, database `aitoolkitdb` | database `aitoolkitdb_dev` |
| `Auth` | `Authority`, `Audience`, `Issuer`, `RequireHttpsMetadata`, `Secret` | placeholder values, `RequireHttpsMetadata` `true` | local authority `https://localhost:5001`, audience `ai-toolkit-api-dev`, `RequireHttpsMetadata` `false`, development secret |

Launch profiles run the app on `http://localhost:5000` and `https://localhost:5001` in the `Development` environment. The profiles open `/swagger`, which no longer exists (Swagger is disabled).

**Security**
Connection string and secret are placeholders in committed files (values not reproduced here).

**Depends on**
None.

**Existing tests**
None directly. The test host overrides `Database:ConnectionString`, `Auth:Secret`, `Auth:Issuer`, `Auth:Audience` (`CustomWebApplicationFactory.cs:22-32`) and sets the environment to `Testing`.

**Quirks and open questions**
- `DatabaseOptions` and `AuthOptions` are registered with the options system but never injected (`Program.cs:13-16`).

### F-013: Select the data store (PostgreSQL or in-memory fallback)
- **Type:** cross-cutting
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** S
- **Actors / triggers:** each request that needs the database
- **Source:** `Program.cs:19-32`, `Options/DatabaseOptions.cs`

**Behaviour**
1. The data store is chosen from `Database:ConnectionString` each time a database context is created (`Program.cs:21-31`).
2. If the connection string is empty or missing, or contains the text `InMemory` (case-sensitive), the application uses a non-durable in-memory store named `DefaultDb` (`Program.cs:24-27`).
3. Otherwise it uses PostgreSQL with that connection string (`Program.cs:30`).
4. The application never creates or migrates the schema at startup. With PostgreSQL the schema must already exist (F-014). The in-memory store creates its structures implicitly.

**Business rules**
Intake decision Q-008: the in-memory fallback is preserved in the Java version.

**Security**
A configuration mistake silently moves the application to a store that loses data on restart and, as a consequence, bypasses the unique index (see Quirks).

**Depends on**
F-012.

**Existing tests**
All integration tests run on the in-memory store (`Database:ConnectionString` = `InMemory`, `CustomWebApplicationFactory.cs:26,63-69`).

**Quirks and open questions**
- The in-memory store does not enforce unique indexes or maximum lengths (`inferred`, EF in-memory provider). Uniqueness of tracking numbers is then only protected by the service-level check.
- No startup message says which store is in use.

### F-014: Persist packages (schema and constraints)
- **Type:** cross-cutting
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** M
- **Actors / triggers:** any package read or write
- **Source:** `Data/ApplicationDbContext.cs:16-41`, `Models/Package.cs:6-47`, `Migrations/20260130162434_AddPackageEntity.cs:13-59`, `Repositories/PackageRepository.cs:19-57`

**Behaviour**
Packages are stored in table `Packages`:

| Column | Type | Null | Constraint |
|---|---|---|---|
| `Id` | integer | no | primary key, identity generated by the database |
| `TrackingNumber` | varchar(50) | no | unique index `IX_Packages_TrackingNumber` |
| `ShipmentReference` | varchar(100) | yes | |
| `OriginWarehouse` | varchar(200) | no | |
| `FinalDestination` | varchar(200) | no | |
| `CurrentStatus` | varchar(50) | no | defaults to `Created` in code, no database default |
| `CreatedAt` | timestamp with time zone | no | set by the application (UTC) |
| `CreatedBy` | varchar(200) | no | defaults to `System` in code |

Repository operations in use: find by tracking number (first match), find by key, exists by tracking number, insert, and a paged list ordered by `CreatedAt` descending (`PackageRepository.cs:19-57`). Every write is saved immediately with no explicit transaction (`PackageRepository.cs:40`).

**Business rules**
1. `CurrentStatus` is described as "derived from events" in a code comment (`Package.cs:34`), but no events exist. It is only ever set to `Created`.
2. `TrackingNumber` is described as immutable (`Package.cs:14`); no update path exists.
3. The same migration also creates the `SampleEntities` table and index, which belong to out-of-scope code (Q-006).

**Data touched**
`Packages` (read and insert). No update or delete of packages exists.

**Existing tests**
Indirect only, through the in-memory store.

**Quirks and open questions**
- `PackageRepository.UpdateAsync` and `IPackageRepository.UpdateAsync` are dead code (`PackageRepository.cs:43-48`, `IPackageRepository.cs:33`).
- Q-013: the schema migration also creates `SampleEntities`.

### F-015: Host the application (pipeline, routing, serialization)
- **Type:** cross-cutting
- **Work unit:** WU-001
- **Status:** ambiguous (framework defaults)
- **Complexity:** M
- **Actors / triggers:** every request
- **Source:** `Program.cs:74,94-105`, `Controllers/*.cs` route attributes, `Properties/launchSettings.json`

**Behaviour**
1. Requests pass through, in order: HTTPS redirection, authentication, authorisation, controller endpoints, health endpoint (`Program.cs:94-100`).
2. Controller routes are `api/<controller name without the Controller suffix>`: `api/Packages`, `api/Status` (route matching is case-insensitive, `inferred`).
3. JSON is read and written with the framework defaults: property names in camel case on output, case-insensitive on input, ISO 8601 date/time, null values written explicitly (`inferred`).
4. Swagger/OpenAPI registration is commented out (`Program.cs:80-92`). Intake decision Q-007 adds an OpenAPI document in the Java version; that is an addition, not part of this feature.
5. The application type is exposed to tests through a public `Program` class (`Program.cs:105`); no behaviour.

**Existing tests**
Implicit in every integration test.

**Quirks and open questions**
- Q-012: HTTP requests are redirected to HTTPS when the framework can resolve an HTTPS port (`inferred`). The tests use an in-process host where this does not take effect.
- Property naming and null handling must be confirmed against real responses (Q-010).

### F-016: Log operations and errors
- **Type:** cross-cutting
- **Work unit:** WU-001
- **Status:** confirmed
- **Complexity:** S
- **Actors / triggers:** package endpoints
- **Source:** `Controllers/PackagesController.cs:43-44,53,62,71,104,138,165`, `appsettings*.json:2-6`

**Behaviour**
Standard framework logging with levels from configuration (F-012). Events written by the application:

| Level | Where | Message template |
|---|---|---|
| Information | register, success | `Package {TrackingNumber} registered successfully by {User}` |
| Warning | register, invalid format | `Invalid package registration request` (with exception) |
| Warning | register, duplicate | `Duplicate tracking number attempt` (with exception) |
| Error | register, other failure | `Error registering package` |
| Error | track | `Error retrieving package {TrackingNumber}` |
| Error | get by ID | `Error retrieving package {PackageId}` |
| Error | list | `Error retrieving packages` |

The status, ping and health endpoints log nothing of their own. The user name and tracking number are written in clear text.

**Existing tests**
None.

**Quirks and open questions**
- Log wording is not a contract, but monitoring may depend on it. No decision recorded (see Q-014).

## Open questions raised in this work unit
| ID | Question | Features | Impact | Proposed default | Owner |
|---|---|---|---|---|---|
| Q-009 | Does JWT validation work when both `Authority` and `Secret` are set and the authority is unreachable? | F-008 | Authentication design and parity tests | resolved in stage 05 by the reference run: with a secret set, tokens validate even if the authority is unreachable or absent; HS256/HS384 accepted, HS512 needs a key of at least 512 bits; creator name comes from `unique_name` (see `05-test-strategy/test-strategy.md` RR-14 to RR-18) | human / stage 05 |
| Q-010 | Capture exact framework-default behaviour: `Location` header casing, JSON property names and null handling, negative `skip`/`take`, non-ASCII digits in the tracking-number pattern, whitespace-only required fields | F-001, F-004, F-010, F-015 | Parity tests | resolved in stage 05 by the reference run for everything probed (RR-01 to RR-13, RR-19); remaining gaps are listed in the strategy, section 12 | human / stage 05 |
| Q-011 | Preserve the framework validation body (`400` problem details) for create-package validation failures, or return the project error format? | F-010, F-011 | API contract | resolved: keep the framework validation body (400 problem details) for create-package validation failures; do not unify with the project error format (human, 2026-11-20) | human |
| Q-012 | Preserve HTTP to HTTPS redirection in the Java service? | F-015 | Hosting design on Azure | resolved: keep HTTP to HTTPS redirection in the Java service (human, 2026-11-20); stage 04 designs it for Azure, where TLS may end at the ingress | human |
| Q-013 | The existing schema migration also creates `SampleEntities` although that code is out of scope. Should the Java schema management create, ignore or leave that table? | F-014 | Schema migration baseline | resolved: do not migrate SampleEntities; the Java service neither creates, manages nor touches that table (human, 2026-11-20) | human |
| Q-014 | Must log message wording and levels be preserved? | F-016 | Operations and monitoring | resolved: preserve log levels and meaning, not exact wording (human, 2026-11-20) | human |
