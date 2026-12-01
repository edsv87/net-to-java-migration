# Feature inventory

## Summary
Inventory contains 11 features: 7 API features and 4 cross-cutting features. All features are source-backed; 9 are confirmed and 2 are ambiguous because the source labels sample CRUD as demonstration/sample functionality and does not clarify whether it is production scope. Largest/riskiest features are F-008 package registration because it combines validation, tracking-number generation, uniqueness, persistence, auditing and error mapping; F-002 authentication/authorization because deployed identity-provider details are unknown; and F-011 automated behavioural test coverage because test authentication expectations appear internally inconsistent.

## Features
| ID | Name | Type | Work unit | Complexity | Status | Detail |
|---|---|---|---|---|---|---|
| F-001 | Start and configure the API host | cross-cutting | WU-001 | M | confirmed | `02-inventory/wu-001-web-api.md#f-001-start-and-configure-the-api-host` |
| F-002 | Authenticate and authorize protected requests | cross-cutting | WU-001 | M | confirmed | `02-inventory/wu-001-web-api.md#f-002-authenticate-and-authorize-protected-requests` |
| F-003 | Validate requests and map errors to responses | cross-cutting | WU-001 | M | confirmed | `02-inventory/wu-001-web-api.md#f-003-validate-requests-and-map-errors-to-responses` |
| F-004 | Report API status and ping | api | WU-001 | S | confirmed | `02-inventory/wu-001-web-api.md#f-004-report-api-status-and-ping` |
| F-005 | Report service health | api | WU-001 | S | confirmed | `02-inventory/wu-001-web-api.md#f-005-report-service-health` |
| F-006 | List sample entities publicly | api | WU-001 | S | ambiguous | `02-inventory/wu-001-web-api.md#f-006-list-sample-entities-publicly` |
| F-007 | Manage individual sample entities | api | WU-001 | M | ambiguous | `02-inventory/wu-001-web-api.md#f-007-manage-individual-sample-entities` |
| F-008 | Register a package | api | WU-001 | L | confirmed | `02-inventory/wu-001-web-api.md#f-008-register-a-package` |
| F-009 | Track a package publicly by tracking number | api | WU-001 | S | confirmed | `02-inventory/wu-001-web-api.md#f-009-track-a-package-publicly-by-tracking-number` |
| F-010 | Retrieve package details and package list for authenticated users | api | WU-001 | M | confirmed | `02-inventory/wu-001-web-api.md#f-010-retrieve-package-details-and-package-list-for-authenticated-users` |
| F-011 | Provide automated behavioural test coverage | cross-cutting | WU-002 | M | confirmed | `02-inventory/wu-002-test-suite.md#f-011-provide-automated-behavioural-test-coverage` |

## Cross-cutting features
| ID | Name | Applies to |
|---|---|---|
| F-001 | Start and configure the API host | F-002, F-003, F-004, F-005, F-006, F-007, F-008, F-009, F-010 |
| F-002 | Authenticate and authorize protected requests | F-007, F-008, F-010 |
| F-003 | Validate requests and map errors to responses | F-006, F-007, F-008, F-009, F-010 |
| F-011 | Provide automated behavioural test coverage | F-001, F-002, F-003, F-004, F-005, F-006, F-007, F-008, F-009, F-010 |

## Completeness check
### Entry points
| Entry point (from codebase map) | Feature |
|---|---|
| Host startup: `WebApplication.CreateBuilder(args)` | F-001 |
| Startup hook: `app.MapControllers()` | F-001 |
| `GET /health` | F-005 |
| `POST /api/packages` | F-008; F-002, F-003 apply |
| `GET /api/packages/track/{trackingNumber}` | F-009; F-003 applies |
| `GET /api/packages/{id:int}` | F-010; F-002, F-003 apply |
| `GET /api/packages?skip=&take=` | F-010; F-002, F-003 apply |
| `GET /api/sample` | F-006; F-003 applies |
| `GET /api/sample/{id}` | F-007; F-002, F-003 apply |
| `POST /api/sample` | F-007; F-002, F-003 apply |
| `PUT /api/sample/{id}` | F-007; F-002, F-003 apply |
| `DELETE /api/sample/{id}` | F-007; F-002, F-003 apply |
| `GET /api/status` | F-004 |
| `GET /api/status/ping` | F-004 |

### Source files without a feature (orphans)
| File | Reason (dead code / generated / configuration / other) |
|---|---|
| `source\AiToolkitNetApi.slnx` | configuration: solution file referencing both in-scope projects; not a runtime feature |

All other non-`bin`/`obj` source files map to at least one feature in `wu-001-web-api.md` or `wu-002-test-suite.md`. Generated EF migration designer/snapshot files map to persistence schema evidence for F-006 and F-008.

## Open questions
| ID | Question | Features | Impact | Proposed default | Owner |
|---|---|---|---|---|---|
| Q-011 | Is Swagger/OpenAPI intentionally disabled even though launch settings open `swagger`? | F-001 | Affects whether API documentation is an expected capability. | Treat Swagger as disabled tooling, not a runtime feature, until confirmed. | human |
| Q-012 | Should provider selection continue to use connection-string contents to choose in-memory persistence? | F-001 | Affects runtime configuration and parity of database behaviour. | Preserve current behaviour unless a human approves explicit environment-based selection. | technical-lead / qa-engineer |
| Q-013 | Should protected sample endpoints be unauthorized without credentials, given the test host installs an always-successful test auth handler? | F-002, F-007, F-011 | Affects parity tests and interpretation of current test reliability. | Treat production `[Authorize]` attributes as authoritative and flag test inconsistency for QA. | qa-engineer |
| Q-014 | What identity provider and token signing mode are used in deployed environments? | F-002 | Affects security parity and test data for authenticated requests. | Preserve configurable issuer/audience/authority/secret fields; use synthetic test tokens only in tests. | human |
| Q-015 | Which invalid package request error shape is contractually expected: framework validation response or custom `ErrorResponseDto`? | F-003, F-008 | Affects API contract tests and client compatibility. | Preserve both observed paths and test exact responses during parity capture. | business-analyst / qa-engineer |
| Q-016 | How should negative `skip` or `take` values behave for package listing? | F-003, F-010 | Affects validation and error/status behaviour. | Preserve current framework/runtime outcome until a human approves explicit validation. | business-analyst |
| Q-017 | Is the `/health` response body/status contract externally consumed? | F-005 | Affects whether default health output must be reproduced exactly. | Preserve status code and `Healthy` body observed in tests. | human |
| Q-018 | Are sample entity endpoints production scope or scaffolding/demo code? | F-006, F-007 | Affects whether sample CRUD is migrated as a real feature or documented as demo/dead code. | Keep and migrate as in scope because intake included the whole source tree. | human |
| Q-019 | Is it acceptable that generated tracking numbers never include `PKG-99999`? | F-008 | Affects package registration parity and possible suspected defect handling. | Preserve current random range and record as a quirk. | business-analyst |
| Q-020 | Is public unauthenticated tracking by number intended to expose package route/status details? | F-009 | Affects security requirements and API compatibility. | Preserve public access because the endpoint has no `[Authorize]`. | human |
| Q-021 | Should successful authenticated sample create/update/delete/get-by-id be covered by parity tests? | F-007, F-011 | Affects test completeness. | Add parity tests if sample endpoints remain in scope. | qa-engineer |
| Q-022 | Should package lookup by id have integration-level parity coverage? | F-010, F-011 | Affects test completeness. | Add integration parity test for authenticated `GET /api/packages/{id:int}`. | qa-engineer |

## Source-file completeness
| File | Feature / reason |
|---|---|
| `source\AiToolkitNetApi.slnx` | Orphan configuration solution file; references both in-scope projects |
| `source\AiToolkitNetApi.Tests\AiToolkitNetApi.Tests.csproj` | F-011 |
| `source\AiToolkitNetApi.Tests\CustomWebApplicationFactory.cs` | F-011; supports F-001, F-002, F-006 |
| `source\AiToolkitNetApi.Tests\Integration\HealthCheckTests.cs` | F-005, F-011 |
| `source\AiToolkitNetApi.Tests\Integration\PackageRegistrationTests.cs` | F-003, F-008, F-009, F-010, F-011 |
| `source\AiToolkitNetApi.Tests\Integration\SampleControllerTests.cs` | F-002, F-006, F-007, F-011 |
| `source\AiToolkitNetApi.Tests\Integration\StatusControllerTests.cs` | F-004, F-011 |
| `source\AiToolkitNetApi.Tests\Unit\PackageServiceTests.cs` | F-008, F-009, F-010, F-011 |
| `source\AiToolkitNetApi\AiToolkitNetApi.csproj` | F-001 |
| `source\AiToolkitNetApi\AiToolkitNetApi.csproj.user` | F-001 configuration artifact |
| `source\AiToolkitNetApi\appsettings.Development.json` | F-001, F-002 |
| `source\AiToolkitNetApi\appsettings.json` | F-001, F-002 |
| `source\AiToolkitNetApi\Controllers\PackagesController.cs` | F-002, F-003, F-008, F-009, F-010 |
| `source\AiToolkitNetApi\Controllers\SampleController.cs` | F-002, F-003, F-006, F-007 |
| `source\AiToolkitNetApi\Controllers\StatusController.cs` | F-004 |
| `source\AiToolkitNetApi\Data\ApplicationDbContext.cs` | F-001, F-006, F-007, F-008, F-010 |
| `source\AiToolkitNetApi\Migrations\20260130162434_AddPackageEntity.cs` | F-006, F-008 |
| `source\AiToolkitNetApi\Migrations\20260130162434_AddPackageEntity.Designer.cs` | F-006, F-008 generated schema evidence |
| `source\AiToolkitNetApi\Migrations\ApplicationDbContextModelSnapshot.cs` | F-006, F-008 generated schema evidence |
| `source\AiToolkitNetApi\Models\DTOs\PackageDtos.cs` | F-003, F-008, F-009, F-010 |
| `source\AiToolkitNetApi\Models\Package.cs` | F-008, F-009, F-010 |
| `source\AiToolkitNetApi\Models\SampleEntity.cs` | F-006, F-007 |
| `source\AiToolkitNetApi\Options\AuthOptions.cs` | F-001, F-002 |
| `source\AiToolkitNetApi\Options\DatabaseOptions.cs` | F-001 |
| `source\AiToolkitNetApi\Program.cs` | F-001, F-002, F-005 |
| `source\AiToolkitNetApi\Properties\launchSettings.json` | F-001 |
| `source\AiToolkitNetApi\Repositories\IPackageRepository.cs` | F-008, F-009, F-010 |
| `source\AiToolkitNetApi\Repositories\PackageRepository.cs` | F-008, F-009, F-010 |
| `source\AiToolkitNetApi\Services\IPackageService.cs` | F-008, F-009, F-010 |
| `source\AiToolkitNetApi\Services\PackageService.cs` | F-008, F-009, F-010 |
