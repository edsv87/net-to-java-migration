# Traceability

Stage 03 (requirements) was skipped, so features (`F-###`) are the upstream items. Primary component is the one that implements the behaviour; others support it.

## Feature to component
| Feature | Name | Primary | Supporting | ADRs |
|---|---|---|---|---|
| F-001 | Register a package | C-002 | C-001, C-003, C-004, C-005 | ADR-003, ADR-007, ADR-008, ADR-009, ADR-014 |
| F-002 | Track a package by tracking number | C-001 | C-002, C-003 | ADR-007, ADR-008, ADR-009 |
| F-003 | Get a package by ID | C-001 | C-002, C-003, C-004 | ADR-007, ADR-008 |
| F-004 | List packages with paging | C-002 | C-001, C-003, C-004 | ADR-009 |
| F-005 | Report API status | C-001 | C-005 | ADR-014 |
| F-006 | Ping | C-001 | | |
| F-007 | Health check | C-001 | C-005 | ADR-010 |
| F-008 | Authenticate requests with JWT bearer tokens | C-004 | C-005 | ADR-005, ADR-006 |
| F-009 | Enforce authorisation per endpoint | C-004 | C-001 | ADR-005, ADR-007 |
| F-010 | Validate request input | C-001 | C-002 | ADR-007 |
| F-011 | Report errors in a uniform JSON format | C-001 | C-002 | ADR-007, ADR-008 |
| F-012 | Load configuration by environment | C-005 | C-004 | ADR-004 |
| F-013 | Select the data store (PostgreSQL or in-memory fallback) | C-005 | C-003 | ADR-004 |
| F-014 | Persist packages (schema and constraints) | C-003 | C-005 | ADR-003 |
| F-015 | Host the application (pipeline, routing, serialization) | C-005 | C-004, C-001 | ADR-007, ADR-012 |
| F-016 | Log operations and errors | C-001 | C-005 | |

Every feature has exactly one primary component. No feature is unallocated.

## Component to feature
| Component | Features |
|---|---|
| C-001 Web API | F-001 to F-007 (endpoints), F-010, F-011, F-016 |
| C-002 Package service | F-001, F-002, F-003, F-004 |
| C-003 Package persistence | F-014 (and data access for F-001 to F-004) |
| C-004 Security | F-008, F-009, F-015 (redirect, security matching) |
| C-005 Platform and configuration | F-012, F-013, F-015, F-016 (configuration), OpenAPI addition |

## Additions and decisions without a source feature
| Item | Origin | Component | ADR |
|---|---|---|---|
| OpenAPI document | Q-007 (approved) | C-001, C-005 | ADR-011 |
| Local anonymous access switch | Q-003 (tentative, needs approval) | C-004 | ADR-006 |
| Injected clock and random source | testability | C-002, C-005 | ADR-014 |

## Excluded from the source
| Item | Decision |
|---|---|
| `SampleController`, `SampleEntity`, `SampleEntities` table, `api/sample` endpoints, `SampleControllerTests` | out of scope (Q-006, Q-013) |
| `PackageRepository.UpdateAsync` | dead code, not ported |
| Generated EF files (`Designer`, `ModelSnapshot`) | replaced by Flyway scripts |

## Unmapped features
None.

## Infrastructure item to decision
| Item | Covered by |
|---|---|
| I-01 to I-12 (see `infrastructure.md`) | ADR-013 and ADR-002 (I-12), ADR-012 and ADR-004 (settings) |
