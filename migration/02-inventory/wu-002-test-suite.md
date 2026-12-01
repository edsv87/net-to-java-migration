# WU-002 Test suite and parity reference

## Purpose
WU-002 contains the existing automated tests and test host customisation. It does not add production capabilities, but it is the evidence source for expected behaviour and must be used by later stages when defining parity tests.

## Behavioural coverage by feature
| Feature | Existing tests | Source |
|---|---|---|
| F-001 Start and configure the API host | Test host overrides configuration and environment, builds the app in `Testing`, swaps database to a unique in-memory database, and seeds sample data. | `source\AiToolkitNetApi.Tests\CustomWebApplicationFactory.cs:17-88` |
| F-002 Authenticate and authorize protected requests | Test host installs `TestScheme` and a handler that always returns a principal named `TestUser`; sample tests also assert protected sample endpoints return `401` without auth. | `CustomWebApplicationFactory.cs:45-52`, `CustomWebApplicationFactory.cs:120-143`, `SampleControllerTests.cs:42-98` |
| F-003 Validate requests and map errors to responses | Package registration tests cover invalid tracking number, duplicate tracking number, missing origin and missing final destination. | `PackageRegistrationTests.cs:69-149` |
| F-004 Report API status and ping | Status tests assert HTTP 200, `Running`, timestamp field, and `pong`. | `StatusControllerTests.cs:19-60` |
| F-005 Report service health | Health test asserts `/health` returns 200 and contains `Healthy`. | `HealthCheckTests.cs:19-27` |
| F-006 List sample entities publicly | Sample tests assert public list returns 200 and two seeded entities named `Test Entity 1` and `Test Entity 2`. | `CustomWebApplicationFactory.cs:90-117`, `SampleControllerTests.cs:21-39` |
| F-007 Manage individual sample entities | Sample tests currently cover unauthenticated denial for get/create/update/delete only; successful protected CRUD is not covered. | `SampleControllerTests.cs:42-98` |
| F-008 Register a package | Unit and integration tests cover valid generated tracking number, custom tracking number, duplicate tracking number, invalid tracking number, missing required fields, generated uniqueness shape, status `Created`, and shipment reference echo. | `PackageServiceTests.cs:24-171`, `PackageRegistrationTests.cs:20-149` |
| F-009 Track a package publicly by tracking number | Integration and unit tests cover successful lookup and missing tracking number returning not found/null. | `PackageRegistrationTests.cs:151-189`, `PackageServiceTests.cs:174-214` |
| F-010 Retrieve package details and package list for authenticated users | Tests cover package list and pagination limit; service tests cover get by id and list mapping. No integration test found for `GET /api/packages/{id:int}`. | `PackageRegistrationTests.cs:190-240`, `PackageServiceTests.cs:216-263` |

## Test harness behaviour
### F-011: Provide automated behavioural test coverage

- **Type:** cross-cutting
- **Work unit:** WU-002
- **Status:** confirmed
- **Complexity:** M
- **Actors / triggers:** Test runner executes xUnit `[Fact]` tests.
- **Source:** `source\AiToolkitNetApi.Tests\AiToolkitNetApi.Tests.csproj:1-32`, `source\AiToolkitNetApi.Tests\CustomWebApplicationFactory.cs:17-143`, `source\AiToolkitNetApi.Tests\Integration\*.cs`, `source\AiToolkitNetApi.Tests\Unit\PackageServiceTests.cs:1-266`

**Behaviour**
The test project references the web API project, runs xUnit tests, uses FluentAssertions and NSubstitute, collects coverage with coverlet, and hosts the API in memory for integration tests. The test host replaces configuration with in-memory database and test auth settings, removes selected auth and database registrations, creates a unique in-memory database per factory, seeds two sample entities, and provides a test authentication handler that always succeeds.

**Inputs**
- xUnit test cases.
- Test configuration dictionary for database/auth values.
- In-memory database seeded with two sample entities.
- HTTP requests issued by integration tests.

**Outputs and side effects**
- Executes 30 source `[Fact]` tests.
- Creates isolated in-memory databases for integration tests.
- Seeds sample records with ids 1 and 2.
- Verifies response status codes, response bodies, service calls and thrown exceptions.

**Business rules**
1. Test host sets `Database:ConnectionString` to `InMemory` and auth settings to test values. (`CustomWebApplicationFactory.cs:21-30`)
2. Test host installs a default authorization policy requiring an authenticated `TestScheme` user. (`CustomWebApplicationFactory.cs:45-52`)
3. Test authentication returns claims for `TestUser` and `test-user-id`. (`CustomWebApplicationFactory.cs:129-141`)
4. Test data seeding clears sample entities and inserts two deterministic sample records. (`CustomWebApplicationFactory.cs:90-117`)
5. Package service unit tests use a substitute repository rather than a real database. (`PackageServiceTests.cs:12-21`)

**Validation and error behaviour**
Tests assert selected validation/error behaviours but do not provide full coverage for all API branches. See open questions.

**Data touched**
In-memory `SampleEntities` and `Packages`; substitute `IPackageRepository` for unit tests.

**Security**
Test auth is deliberately synthetic and must not be treated as production security behaviour.

**Depends on**
F-001 through F-010.

**Existing tests**
This feature is the existing test suite itself.

**Quirks and open questions**
- Q-013: Test auth appears to always authenticate protected requests, while sample tests expect unauthorized responses.
- Q-021: No integration test was found for successful authenticated sample create/update/delete/get-by-id.
- Q-022: No integration test was found for package lookup by id.

## WU-002 source-file coverage
| Source file | Feature mapping |
|---|---|
| `source\AiToolkitNetApi.Tests\AiToolkitNetApi.Tests.csproj` | F-011 test tooling and project reference |
| `source\AiToolkitNetApi.Tests\CustomWebApplicationFactory.cs` | F-011; supports F-001, F-002, F-006 |
| `source\AiToolkitNetApi.Tests\Integration\HealthCheckTests.cs` | F-005 |
| `source\AiToolkitNetApi.Tests\Integration\PackageRegistrationTests.cs` | F-003, F-008, F-009, F-010 |
| `source\AiToolkitNetApi.Tests\Integration\SampleControllerTests.cs` | F-002, F-006, F-007 |
| `source\AiToolkitNetApi.Tests\Integration\StatusControllerTests.cs` | F-004 |
| `source\AiToolkitNetApi.Tests\Unit\PackageServiceTests.cs` | F-008, F-009, F-010 |
