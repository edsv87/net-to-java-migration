# Architecture traceability

## Feature to component mapping
| Feature | Name | Components | Notes |
|---|---|---|---|
| F-001 | Start and configure the API host | C-001, C-004, C-005, C-006 | Runtime, configuration, persistence, security and health are wired at startup. |
| F-002 | Authenticate and authorize protected requests | C-005, C-002 | Security filter chain enforces protected/anonymous endpoint rules; controllers expose route-level contracts. |
| F-003 | Validate requests and map errors to responses | C-002, C-003 | Controllers and DTO validation preserve HTTP status/error shape; package service keeps explicit tracking-number validation. |
| F-004 | Report API status and ping | C-006, C-002 | Public status/ping endpoints remain HTTP API contracts. |
| F-005 | Report service health | C-006, C-004 | Health endpoint includes database-backed health. |
| F-006 | List sample entities publicly | C-002, C-004 | Public sample list route and sample entity persistence. |
| F-007 | Manage individual sample entities | C-002, C-004, C-005 | Protected sample CRUD routes, persistence and authorization. |
| F-008 | Register a package | C-002, C-003, C-004, C-005 | Protected package route, business rules, persistence and creator identity. |
| F-009 | Track a package publicly by tracking number | C-002, C-003, C-004 | Public tracking route, service mapping and exact tracking lookup. |
| F-010 | Retrieve package details and package list for authenticated users | C-002, C-003, C-004, C-005 | Protected package lookup/list, service mapping, ordering and paging. |
| F-011 | Provide automated behavioural test coverage | C-007 | Test component verifies C-001 through C-006. |

## Component to feature mapping
| Component | Features realised |
|---|---|
| C-001 Runtime and configuration | F-001 |
| C-002 HTTP API | F-002, F-003, F-004, F-006, F-007, F-008, F-009, F-010 |
| C-003 Package application | F-003, F-008, F-009, F-010 |
| C-004 Persistence | F-001, F-005, F-006, F-007, F-008, F-009, F-010 |
| C-005 Security | F-002, F-007, F-008, F-010 |
| C-006 Status and health | F-004, F-005 |
| C-007 Behavioural tests | F-011 and verification coverage for F-001 through F-010 |

## Requirements mapping
Stage 03 was skipped, so there are no `R-###` requirements to allocate. Intake constraints are mapped below.

## Constraint mapping
| Constraint | Architecture allocation |
|---|---|
| Azure cloud deployment | `infrastructure.md`; ADR-003; Azure App Service, Azure Database for PostgreSQL, Key Vault/app settings and Azure Monitor. |
| Choose SQL or NoSQL based on source behaviour and fit | ADR-002; C-004 uses PostgreSQL because source behaviour is relational and PostgreSQL-backed. |
| No requested service split or architecture change | ADR-001; single deployable Spring Boot Web API. |
| Java 21, Spring Boot, Maven, jar | C-001 and Technology section; ADR-001. |
| Docker, Terraform, Azure DevOps | `infrastructure.md`; ADR-003. |
| Behaviour preservation, security parity, quality gates | C-005, C-007, validation findings; ADR-004 and ADR-005. |

## Unmapped items
None. Every `F-###` from Stage 02 maps to at least one `C-###`.
