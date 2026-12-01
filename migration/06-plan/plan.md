# Implementation plan

## Overview
Delivery is sequential per `config.json`. The plan builds a single Spring Boot service in testable vertical increments: project foundation, cross-cutting runtime/security, PostgreSQL persistence, feature slices, parity tests, container/infrastructure/CI, then quality hardening. Task files are the source of truth for status and each task is sized to leave the build green.

Execution mode: sequential (see `config.json`).

## Task index
| ID | Title | Owner | Wave | Depends on | Parallel | Status |
|---|---|---|---|---|---|---|
| T-001 | Create Maven Spring Boot foundation | software-developer | 0 | - | false | done |
| T-002 | Establish Java test harness | qa-engineer | 1 | T-001 | false | todo |
| T-003 | Implement runtime configuration and security baseline | software-developer | 1 | T-001 | false | todo |
| T-004 | Implement PostgreSQL persistence baseline | software-developer | 2 | T-001, T-002 | false | todo |
| T-005 | Implement status and health endpoints | software-developer | 3 | T-002, T-003, T-004 | false | todo |
| T-006 | Implement sample entity API slice | software-developer | 3 | T-002, T-003, T-004 | false | todo |
| T-007 | Implement package application service | software-developer | 3 | T-002, T-003, T-004 | false | todo |
| T-008 | Implement package HTTP API slice | software-developer | 4 | T-003, T-004, T-007 | false | todo |
| T-009 | Complete parity and contract tests | qa-engineer | 5 | T-002, T-005, T-006, T-008 | false | todo |
| T-010 | Add container and local runtime support | devops-engineer | 6 | T-009 | false | todo |
| T-011 | Define Azure Terraform infrastructure | devops-engineer | 7 | T-010 | false | todo |
| T-012 | Add Azure DevOps CI/CD pipeline | devops-engineer | 8 | T-010, T-011 | false | todo |
| T-013 | Run quality gate hardening | qa-engineer | 9 | T-009, T-010, T-011, T-012 | false | todo |

Task files hold the authoritative status. Update this table when a status changes.

## Waves
| Wave | Tasks | Notes |
|---|---|---|
| 0 | T-001 | Maven/Spring baseline and quality tooling foundation. |
| 1 | T-002, T-003 | Test harness and runtime/security baseline both need the Maven project. Execution remains sequential by config. |
| 2 | T-004 | Persistence baseline depends on test harness for integration tests. |
| 3 | T-005, T-006, T-007 | Feature slices for status/health, sample API and package service depend on configuration, security and persistence. |
| 4 | T-008 | Package HTTP API depends on package application service and persistence. |
| 5 | T-009 | Full parity/contract tests after all feature endpoints exist. |
| 6 | T-010 | Docker/local runtime support after the app can pass parity tests. |
| 7 | T-011 | Terraform infrastructure after container runtime shape is known. |
| 8 | T-012 | CI/CD pipeline after app, container and infrastructure commands exist. |
| 9 | T-013 | Final hardening and quality-gate remediation across all produced work. |

## Critical path
T-001 -> T-002 -> T-004 -> T-007 -> T-008 -> T-009 -> T-010 -> T-011 -> T-012 -> T-013

T-003 is also required before T-005, T-006 and T-008; T-005 and T-006 must complete before T-009.

## Parallelism notes
`config.json` sets execution mode to sequential, so every task is marked `parallel: false`. If the human later enables parallel execution, the only candidates for review are T-002 and T-003 after T-001, or T-005/T-006/T-007 after T-004; they still share Maven/test/application files and must be rechecked before running concurrently.

## Coverage check
| Item | Covered by tasks |
|---|---|
| C-001 Runtime and configuration | T-001, T-003, T-010, T-012 |
| C-002 HTTP API | T-005, T-006, T-008, T-009 |
| C-003 Package application | T-007, T-008, T-009 |
| C-004 Persistence | T-004, T-006, T-007, T-008, T-009 |
| C-005 Security | T-003, T-006, T-008, T-009 |
| C-006 Status and health | T-005, T-009, T-010, T-012 |
| C-007 Behavioural tests | T-002, T-005, T-006, T-007, T-008, T-009, T-013 |
| F-001 Start and configure the API host | T-001, T-003, T-009, T-010, T-012 |
| F-002 Authenticate and authorize protected requests | T-003, T-006, T-008, T-009 |
| F-003 Validate requests and map errors to responses | T-003, T-006, T-008, T-009 |
| F-004 Report API status and ping | T-005, T-009 |
| F-005 Report service health | T-005, T-009, T-010 |
| F-006 List sample entities publicly | T-004, T-006, T-009 |
| F-007 Manage individual sample entities | T-004, T-006, T-009 |
| F-008 Register a package | T-004, T-007, T-008, T-009 |
| F-009 Track a package publicly by tracking number | T-004, T-007, T-008, T-009 |
| F-010 Retrieve package details and package list for authenticated users | T-004, T-007, T-008, T-009 |
| F-011 Provide automated behavioural test coverage | T-001, T-002, T-009, T-013 |
| Test matrix F-001 | T-002, T-003, T-009 |
| Test matrix F-002 | T-003, T-006, T-008, T-009 |
| Test matrix F-003 | T-003, T-006, T-008, T-009 |
| Test matrix F-004 | T-005, T-009 |
| Test matrix F-005 | T-005, T-009, T-010 |
| Test matrix F-006 | T-006, T-009 |
| Test matrix F-007 | T-006, T-009 |
| Test matrix F-008 | T-007, T-008, T-009 |
| Test matrix F-009 | T-007, T-008, T-009 |
| Test matrix F-010 | T-007, T-008, T-009 |
| Test matrix F-011 | T-001, T-002, T-009, T-013 |
| Infra: Docker image | T-010 |
| Infra: local runtime / Compose | T-010 |
| Infra: Azure App Service for Linux | T-011 |
| Infra: Azure Database for PostgreSQL Flexible Server | T-011 |
| Infra: Key Vault / app settings | T-011 |
| Infra: Azure Monitor / Log Analytics | T-011 |
| Infra: Azure DevOps pipelines | T-012 |
| Quality: JaCoCo >= 90% | T-001, T-013 |
| Quality: crap4java <= 8 | T-001, T-013 |
| Quality: Spotless/google-java-format | T-001, T-013 |

## Risks
| Risk | Mitigation |
|---|---|
| .NET golden-master execution remains unknown (Q-002). | Use ported, contract and specification tests from Stage 05; add golden-master fixtures only after explicit safe-run approval. |
| Test auth inconsistency from Q-013 could hide authorization regressions. | T-003/T-009 require explicit anonymous and authenticated Java test modes. |
| Spring/Jackson/Actuator defaults can change API bodies. | T-003/T-005/T-008/T-009 require exact contract tests for JSON/error/health responses. |
| PostgreSQL/JPA semantics can differ from EF Core/InMemory. | T-004 and T-009 use Testcontainers PostgreSQL for constraints, ordering and paging. |
| Stage 06 requires approval. | State is set to `awaiting-approval`; do not start T-001 until the human approves this plan. |
