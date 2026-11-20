# WU-002: AiToolkitNetApi.Tests (existing tests, behaviour evidence)

Paths are relative to `source/AiToolkitNetApi.Tests/`. This work unit contains no features of its own. It records which existing tests give evidence for which features, so stage 05 can port them and spot gaps.

Baseline (run 2026-11-20 from a scratch copy): 30 tests, 25 pass, 5 fail. All 5 failures are in `SampleControllerTests`, which is out of scope (Q-006). The 24 in-scope tests pass.

## Test infrastructure
| File | Purpose | Notes |
|---|---|---|
| `CustomWebApplicationFactory.cs:17-87` | Starts the API in-process for integration tests | Sets `Database:ConnectionString` to `InMemory`, the `Auth` values to test values, environment `Testing`, and a unique in-memory database per factory instance |
| `CustomWebApplicationFactory.cs:34-53,120-143` | Replaces JWT authentication with a handler that authenticates every request as `TestUser` | Because of this, integration tests cannot prove that anonymous callers get `401`, and the `Create`/`Update`/`Delete`/`GetById` "without auth" sample tests fail |
| `CustomWebApplicationFactory.cs:89-114` | Seeds two sample entities | Relates only to out-of-scope code |
| `AiToolkitNetApi.Tests.csproj` | Test project dependencies | Build configuration |

## Test to feature mapping (in scope)
| Test class | Tests | Features evidenced | Level |
|---|---|---|---|
| `Unit/PackageServiceTests` | 9: `RegisterPackageAsync_WithValidData_CreatesPackage`, `_WithCustomTrackingNumber_UsesProvidedNumber`, `_WithInvalidTrackingNumberFormat_ThrowsArgumentException`, `_WithDuplicateTrackingNumber_ThrowsInvalidOperationException`, `_GeneratesUniqueTrackingNumber`, `GetPackageByTrackingNumberAsync_ExistingPackage_ReturnsPackage`, `_NonExistingPackage_ReturnsNull`, `GetPackageByIdAsync_ExistingPackage_ReturnsPackage`, `GetAllPackagesAsync_ReturnsPackages` | F-001, F-002, F-003, F-004 | unit (repository mocked) |
| `Integration/PackageRegistrationTests` | 10: `RegisterPackage_WithValidData_ReturnsCreated`, `_WithCustomTrackingNumber_UsesProvidedNumber`, `_WithInvalidTrackingNumberFormat_ReturnsBadRequest`, `_WithDuplicateTrackingNumber_ReturnsConflict`, `_WithoutOriginWarehouse_ReturnsBadRequest`, `_WithoutFinalDestination_ReturnsBadRequest`, `TrackPackage_WithExistingTrackingNumber_ReturnsPackage`, `TrackPackage_WithNonExistingTrackingNumber_ReturnsNotFound`, `GetAllPackages_ReturnsPackageList`, `GetAllPackages_WithPagination_ReturnsLimitedResults` | F-001, F-002, F-004, F-010, F-011 | integration (in-memory store, always-authenticated) |
| `Integration/StatusControllerTests` | 4: `Get_ReturnsSuccessStatusCode`, `Get_ReturnsStatusObject`, `Ping_ReturnsSuccessStatusCode`, `Ping_ReturnsPongMessage` | F-005, F-006 | integration |
| `Integration/HealthCheckTests` | 1: `HealthCheck_ReturnsHealthy` | F-007 | integration |

## Out of scope (Q-006)
`Integration/SampleControllerTests.cs`: 6 tests for `SampleController` (1 passes, 5 fail). Not migrated.

## Coverage gaps in the existing tests (evidence limits for stage 05)
| Feature | Gap |
|---|---|
| F-003 Get package by ID | No HTTP-level test (service level only), no `404` test |
| F-004 List packages | No test for ordering, the cap of 100, or negative/odd paging values |
| F-001 Register | No test for field length limits, empty-string tracking number (generate), the stored `createdBy`, the `Location` header, generator exhaustion, or `500` paths |
| F-008 Authentication, F-009 Authorisation | Not testable with the current host: every request is authenticated. No test for `401` on package endpoints |
| F-007 Health check | No unhealthy-path test |
| F-011 Error format | `500` mappings untested |
| F-012 to F-016 | Not directly tested |
