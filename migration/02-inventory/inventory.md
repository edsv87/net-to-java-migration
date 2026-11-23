# Feature inventory

Source: `source/` (solution `AiToolkitNetApi.slnx`). Scope per intake and decisions Q-005 to Q-008: `SampleController`, `SampleEntity`, the `SampleEntities` table and `SampleControllerTests` are out of scope.

## Summary
- **16 features**: 7 functional (API endpoints) and 9 cross-cutting.
- **Status:** 12 confirmed, 4 ambiguous (F-004, F-008, F-010, F-015).
- **Complexity:** 1 large (F-001), 6 medium, 9 small.
- **Largest and riskiest:**
  - F-001 Register a package: most business rules, a tracking-number generator with several quirks, error mapping by exception message text.
  - F-008 Authenticate requests: cannot be verified without an identity provider; behaviour with both an authority and a secret is unclear (Q-009).
  - F-010 and F-011: the response format differs between framework validation errors and the project's own error format (Q-011).
  - F-004 and F-015: edge cases (negative paging, JSON naming, HTTPS redirect) depend on framework defaults (Q-010, Q-012).
- **Existing test evidence:** 24 in-scope tests, all passing. Gaps are listed in `wu-002-aitoolkitnetapi-tests.md`: no HTTP test for get-by-ID, no authentication tests, no `500` paths, no ordering or paging-cap tests.
- **Dead code found:** `PackageRepository.UpdateAsync` (and its interface member) is never called.
- **Not source features, recorded for later stages:**
  - Publish an OpenAPI document (approved addition, Q-007).
  - Anonymous authentication for local runs and tests (tentative, Q-003; needs a decision and a deviation approval in stage 04).

## Features
| ID | Name | Type | Work unit | Complexity | Status | Detail |
|---|---|---|---|---|---|---|
| F-001 | Register a package | api | WU-001 | L | confirmed | [wu-001](wu-001-aitoolkitnetapi.md#f-001-register-a-package) |
| F-002 | Track a package by tracking number | api | WU-001 | S | confirmed | [wu-001](wu-001-aitoolkitnetapi.md#f-002-track-a-package-by-tracking-number) |
| F-003 | Get a package by ID | api | WU-001 | S | confirmed | [wu-001](wu-001-aitoolkitnetapi.md#f-003-get-a-package-by-id) |
| F-004 | List packages with paging | api | WU-001 | M | ambiguous | [wu-001](wu-001-aitoolkitnetapi.md#f-004-list-packages-with-paging) |
| F-005 | Report API status | api | WU-001 | S | confirmed | [wu-001](wu-001-aitoolkitnetapi.md#f-005-report-api-status) |
| F-006 | Ping | api | WU-001 | S | confirmed | [wu-001](wu-001-aitoolkitnetapi.md#f-006-ping) |
| F-007 | Health check | api | WU-001 | S | confirmed | [wu-001](wu-001-aitoolkitnetapi.md#f-007-health-check) |

## Cross-cutting features
| ID | Name | Applies to |
|---|---|---|
| F-008 | Authenticate requests with JWT bearer tokens | F-001, F-003, F-004 |
| F-009 | Enforce authorisation per endpoint | F-001 to F-007 |
| F-010 | Validate request input | F-001, F-004 |
| F-011 | Report errors in a uniform JSON format | F-001 to F-004 |
| F-012 | Load configuration by environment | F-008, F-013, F-016 and startup |
| F-013 | Select the data store (PostgreSQL or in-memory fallback) | F-001 to F-004, F-007 |
| F-014 | Persist packages (schema and constraints) | F-001 to F-004 |
| F-015 | Host the application (pipeline, routing, serialization) | all endpoints |
| F-016 | Log operations and errors | F-001 to F-004 |

Detail for F-008 to F-016: [wu-001](wu-001-aitoolkitnetapi.md#cross-cutting-features) (cross-cutting features section).

## Completeness check

### Entry points
All 12 entry points from `01-discovery/codebase-map.md` are accounted for.

| Entry point (from codebase map) | Feature |
|---|---|
| `POST api/packages` | F-001 |
| `GET api/packages/track/{trackingNumber}` | F-002 |
| `GET api/packages/{id:int}` | F-003 |
| `GET api/packages?skip&take` | F-004 |
| `GET api/status` | F-005 |
| `GET api/status/ping` | F-006 |
| `GET /health` | F-007 |
| Startup (`Program.cs`) | F-008, F-009, F-012, F-013, F-015 |
| `GET api/sample` | out of scope (Q-006) |
| `GET api/sample/{id}` | out of scope (Q-006) |
| `POST api/sample` | out of scope (Q-006) |
| `PUT api/sample/{id}` | out of scope (Q-006) |
| `DELETE api/sample/{id}` | out of scope (Q-006) |

### Source files
All 29 tracked files under `source/` (excluding ignored build output).

| File | Mapped to |
|---|---|
| `AiToolkitNetApi/Controllers/PackagesController.cs` | F-001, F-002, F-003, F-004, F-009, F-010, F-011, F-016 |
| `AiToolkitNetApi/Controllers/StatusController.cs` | F-005, F-006 |
| `AiToolkitNetApi/Controllers/SampleController.cs` | out of scope (Q-006) |
| `AiToolkitNetApi/Services/IPackageService.cs` | F-001 to F-004 (contract) |
| `AiToolkitNetApi/Services/PackageService.cs` | F-001, F-002, F-003, F-004 |
| `AiToolkitNetApi/Repositories/IPackageRepository.cs` | F-001 to F-004 (contract), F-014 |
| `AiToolkitNetApi/Repositories/PackageRepository.cs` | F-014 (and F-001 to F-004) |
| `AiToolkitNetApi/Data/ApplicationDbContext.cs` | F-014, F-013 |
| `AiToolkitNetApi/Migrations/20260130162434_AddPackageEntity.cs` | F-014 |
| `AiToolkitNetApi/Models/Package.cs` | F-001, F-014 |
| `AiToolkitNetApi/Models/DTOs/PackageDtos.cs` | F-001 to F-004, F-010, F-011 |
| `AiToolkitNetApi/Models/SampleEntity.cs` | out of scope (Q-006) |
| `AiToolkitNetApi/Options/AuthOptions.cs` | F-008, F-012 |
| `AiToolkitNetApi/Options/DatabaseOptions.cs` | F-012, F-013 |
| `AiToolkitNetApi/Program.cs` | F-007, F-008, F-009, F-012, F-013, F-015 |
| `AiToolkitNetApi/appsettings.json` | F-012, F-008, F-013, F-016 |
| `AiToolkitNetApi/appsettings.Development.json` | F-012, F-008, F-013, F-016 |
| `AiToolkitNetApi/Properties/launchSettings.json` | F-012, F-015 |
| `AiToolkitNetApi.Tests/CustomWebApplicationFactory.cs` | test infrastructure (WU-002) |
| `AiToolkitNetApi.Tests/Unit/PackageServiceTests.cs` | test evidence for F-001 to F-004 (WU-002) |
| `AiToolkitNetApi.Tests/Integration/PackageRegistrationTests.cs` | test evidence for F-001, F-002, F-004, F-010, F-011 (WU-002) |
| `AiToolkitNetApi.Tests/Integration/StatusControllerTests.cs` | test evidence for F-005, F-006 (WU-002) |
| `AiToolkitNetApi.Tests/Integration/HealthCheckTests.cs` | test evidence for F-007 (WU-002) |
| `AiToolkitNetApi.Tests/Integration/SampleControllerTests.cs` | out of scope (Q-006) |

### Source files without a feature (orphans)
| File | Reason |
|---|---|
| `AiToolkitNetApi/Migrations/20260130162434_AddPackageEntity.Designer.cs` | generated by EF tooling (model snapshot for the migration), no behaviour of its own |
| `AiToolkitNetApi/Migrations/ApplicationDbContextModelSnapshot.cs` | generated by EF tooling, no behaviour of its own |
| `AiToolkitNetApi/AiToolkitNetApi.csproj` | build configuration (packages and target framework are recorded in `01-discovery/codebase-map.md`) |
| `AiToolkitNetApi.Tests/AiToolkitNetApi.Tests.csproj` | build configuration |
| `AiToolkitNetApi.slnx` | solution structure |

Code without behaviour: `PackageRepository.UpdateAsync` (never called, dead code), `Program.cs` last line (public `Program` class for test access).

### Identifiers
Features `F-001` to `F-016` are unique and sequential. Questions `Q-009` to `Q-014` continue the numbering from intake and discovery (`Q-001` to `Q-008`).

## Open questions
| ID | Question | Features | Impact | Proposed default | Owner |
|---|---|---|---|---|---|
| Q-009 | Does JWT validation work when both `Authority` and `Secret` are set and the authority is unreachable? | F-008 | Authentication design and parity tests | resolved in stage 05 by the reference run: with a secret set, tokens validate even if the authority is unreachable or absent; HS256/HS384 accepted, HS512 needs a key of at least 512 bits; creator name comes from `unique_name` (see `05-test-strategy/test-strategy.md` RR-14 to RR-18) | human / stage 05 |
| Q-010 | Capture exact framework-default behaviour: `Location` header casing, JSON property names and null handling, negative `skip`/`take`, non-ASCII digits in the tracking-number pattern, whitespace-only required fields | F-001, F-004, F-010, F-015 | Parity tests | resolved in stage 05 by the reference run for everything probed (RR-01 to RR-13, RR-19); remaining gaps are listed in the strategy, section 12 | human / stage 05 |
| Q-011 | Preserve the framework validation body (`400` problem details) for create-package validation failures, or return the project error format? | F-010, F-011 | API contract | resolved: keep the framework validation body (400 problem details) for create-package validation failures; do not unify with the project error format (human, 2026-11-20) | human |
| Q-012 | Preserve HTTP to HTTPS redirection in the Java service? | F-015 | Hosting design on Azure | resolved: keep HTTP to HTTPS redirection in the Java service (human, 2026-11-20); stage 04 designs it for Azure, where TLS may end at the ingress | human |
| Q-013 | The existing schema migration also creates `SampleEntities` although that code is out of scope. Create, ignore or leave that table in the Java schema management? | F-014 | Schema migration baseline | resolved: do not migrate SampleEntities; the Java service neither creates, manages nor touches that table (human, 2026-11-20) | human |
| Q-014 | Must log message wording and levels be preserved? | F-016 | Operations and monitoring | resolved: preserve log levels and meaning, not exact wording (human, 2026-11-20) | human |

Still open from earlier stages: Q-003 (identity provider and anonymous local authentication, decided in stage 04).
