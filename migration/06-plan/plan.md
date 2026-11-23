# Implementation plan

Status: approved by the human on 2026-11-23.

## Overview
- **Scope:** 32 tasks that build the Java application on the approved architecture (mirror mode, Spring Boot on Java 21, with the stage 05 amendments), the test and parity suite from the test strategy, the Azure infrastructure as Terraform, containers and CI.
- **Delivery order:** foundation (Maven baseline, CRAP tool, Docker, CI, reference cases), then configuration and data, then web foundations (JSON and routing, JWT), then the package feature slices, then the security chain and optional features, then parity tests, then the infrastructure code and deployment workflow, then documentation.
- **Execution mode:** sequential, one task at a time (`pipeline.execution.mode`). The task IDs are in a valid delivery order: every task's dependencies have lower IDs. The `wave` and `parallel` fields are advisory for a future parallel mode.
- **Owners:** software-developer for application code, qa-engineer for parity and test tasks, devops-engineer for build, container, CI and infrastructure.
- **Quality gates inside tasks:** every Java task runs the formatter check, `./mvnw verify` and the CRAP check on changed files before it is done. The whole-project format and quality-gate stages (08 and 09) run after all tasks and may add remediation tasks.
- **Infrastructure is never applied.** Terraform tasks end at `fmt` and `validate`; the human decides when to apply.

## Task index
| ID | Title | Owner | Wave | Depends on | Parallel | Status |
|---|---|---|---|---|---|---|
| T-001 | Maven baseline and application skeleton | devops-engineer | 0 | - | true | done |
| T-002 | crap4java setup | devops-engineer | 1 | T-001 | true | done |
| T-003 | Dockerfile and local Docker Compose | devops-engineer | 1 | T-001 | true | done |
| T-004 | CI workflow | devops-engineer | 2 | T-001, T-002 | true | done |
| T-005 | Declarative reference cases and expected results | qa-engineer | 1 | T-001 | true | done |
| T-006 | Configuration properties and platform beans | software-developer | 1 | T-001 | true | done |
| T-007 | Data store selection and Flyway toggle | software-developer | 2 | T-006 | false | done |
| T-008 | Package entity, repository and schema script | software-developer | 3 | T-007 | false | done |
| T-009 | Persistence integration tests: existing schema and constraints | qa-engineer | 4 | T-008 | false | done |
| T-010 | JSON serialization and routing configuration | software-developer | 2 | T-006 | false | done |
| T-011 | JWT decoder, claim rules and creator name | software-developer | 2 | T-006 | false | done |
| T-012 | Create DTO rules and package service | software-developer | 4 | T-006, T-008 | false | todo |
| T-013 | Packages controller | software-developer | 5 | T-010, T-011, T-012 | false | todo |
| T-014 | Status, ping and health endpoints | software-developer | 3 | T-007, T-010 | false | todo |
| T-015 | Framework error advice and integer-id route | software-developer | 6 | T-013, T-014 | false | todo |
| T-016 | Security filter chain and access rules | software-developer | 6 | T-011, T-013, T-014 | false | todo |
| T-017 | HTTPS redirect and local anonymous mode | software-developer | 7 | T-016 | false | todo |
| T-018 | OpenAPI document | software-developer | 7 | T-013, T-014, T-016 | false | todo |
| T-019 | Parity replay harness and in-memory scenarios | qa-engineer | 7 | T-005, T-013, T-014, T-015, T-016 | false | todo |
| T-020 | PostgreSQL parity scenarios | qa-engineer | 8 | T-009, T-019 | false | todo |
| T-021 | HTTPS redirect parity | qa-engineer | 8 | T-017, T-019 | false | todo |
| T-022 | Test traceability audit and gap fill | qa-engineer | 9 | T-017, T-018, T-020, T-021 | false | todo |
| T-023 | Terraform foundation | devops-engineer | 0 | - | true | todo |
| T-024 | Terraform network | devops-engineer | 1 | T-023 | false | todo |
| T-025 | Terraform PostgreSQL | devops-engineer | 2 | T-024 | false | todo |
| T-026 | Terraform identity and Key Vault | devops-engineer | 1 | T-023 | false | todo |
| T-027 | Terraform container registry | devops-engineer | 2 | T-026 | false | todo |
| T-028 | Terraform Log Analytics and Container Apps environment | devops-engineer | 2 | T-024 | false | todo |
| T-029 | Terraform Container App | devops-engineer | 3 | T-003, T-025, T-026, T-027, T-028 | true | todo |
| T-030 | Deployment workflow | devops-engineer | 4 | T-003, T-004, T-029 | false | todo |
| T-031 | Container smoke test in CI | devops-engineer | 4 | T-003, T-004, T-014 | false | todo |
| T-032 | Documentation for developers and operators | devops-engineer | 8 | T-017, T-030, T-031 | true | todo |

Task files hold the authoritative status. Update this table when a status changes.

## Waves
| Wave | Tasks | Owners |
|---|---|---|
| 0 | T-001, T-023 | devops-engineer |
| 1 | T-002, T-003, T-005, T-006, T-024, T-026 | devops-engineer, qa-engineer, software-developer |
| 2 | T-004, T-007, T-010, T-011, T-025, T-027, T-028 | devops-engineer, software-developer |
| 3 | T-008, T-014, T-029 | devops-engineer, software-developer |
| 4 | T-009, T-012, T-030, T-031 | devops-engineer, qa-engineer, software-developer |
| 5 | T-013 | software-developer |
| 6 | T-015, T-016 | software-developer |
| 7 | T-017, T-018, T-019 | qa-engineer, software-developer |
| 8 | T-020, T-021, T-032 | devops-engineer, qa-engineer |
| 9 | T-022 | qa-engineer |

## Critical path
T-001 -> T-006 -> T-007 -> T-008 -> T-012 -> T-013 -> T-015 -> T-019 -> T-020 -> T-022

Length: 10 tasks. The Java application path dominates; the Terraform tasks (T-023 to T-029) are independent of the Java tasks until the Container App needs the image contract (T-003).

## Parallelism notes
- Wave 0: T-001, T-023. Parallel-safe: T-001, T-023.
- Wave 1: T-002, T-003, T-005, T-006, T-024, T-026. Parallel-safe: T-002, T-003, T-005, T-006.
- Wave 2: T-004, T-007, T-010, T-011, T-025, T-027, T-028. Parallel-safe: T-004.
- Wave 3: T-008, T-014, T-029. Parallel-safe: T-029.
- Wave 4: T-009, T-012, T-030, T-031. Parallel-safe: none (they share files or areas).
- Wave 6: T-015, T-016. Parallel-safe: none (they share files or areas).
- Wave 7: T-017, T-018, T-019. Parallel-safe: none (they share files or areas).
- Wave 8: T-020, T-021, T-032. Parallel-safe: T-032.

A task is flagged parallel only when no other task in its wave touches the same area: the Java project (every Java task can change `pom.xml`), the Docker files, the workflow directory, the parity fixtures, or the `infra/` module. Execution stays sequential by default.

## Coverage check
| Item | Covered by tasks |
|---|---|
| C-001 | T-012, T-013, T-014, T-015, T-018 |
| C-002 | T-012 |
| C-003 | T-008 |
| C-004 | T-011, T-016, T-017 |
| C-005 | T-001, T-006, T-007, T-010, T-018 |
| F-001 | T-005, T-012, T-013, T-019, T-020, T-022 |
| F-002 | T-012, T-013, T-019, T-022 |
| F-003 | T-012, T-013, T-019, T-022 |
| F-004 | T-005, T-012, T-013, T-019, T-020, T-022 |
| F-005 | T-014, T-019, T-022 |
| F-006 | T-014, T-019, T-022 |
| F-007 | T-014, T-020, T-022 |
| F-008 | T-005, T-011, T-016, T-017, T-019, T-022 |
| F-009 | T-016, T-019, T-022 |
| F-010 | T-012, T-015, T-019, T-022 |
| F-011 | T-013, T-015, T-019, T-020, T-022 |
| F-012 | T-006, T-022 |
| F-013 | T-007, T-022 |
| F-014 | T-008, T-009, T-022 |
| F-015 | T-005, T-010, T-015, T-017, T-019, T-021, T-022 |
| F-016 | T-006, T-013, T-022 |
| Infra I-01 | T-023 |
| Infra I-02 | T-024 |
| Infra I-03 | T-025 |
| Infra I-04 | T-026 |
| Infra I-05 | T-027 |
| Infra I-06 | T-028, T-029 |
| Infra I-07 | T-028 |
| Infra I-08 | T-003, T-031 |
| Infra I-09 | T-003 |
| Infra I-10 | T-004, T-031 |
| Infra I-11 | T-030 |
| Infra I-12 | T-001, T-002, T-032 |
| Addition: OpenAPI document (ADR-011) | T-018 |
| Addition: local anonymous mode (ADR-006) | T-017 |
| Addition: startup log line naming the data store (ADR-004) | T-007 |
| Injected clock and random source (ADR-014) | T-006, T-012 |
| Amendments A-01, A-02 (creator name, JWT rules) | T-011, T-016 |
| Amendment A-03 (HTTPS redirect port) | T-017, T-021 |
| Amendments A-04, A-05 (routing, timestamps) | T-010, T-015 |
| Amendment A-06 (health headers) | T-014 |
| Amendment A-07 (Unicode digits) | T-012 |
| Amendment A-08 (validation problem body) | T-015 |
| Deviations D-1, D-3 (parser text, HEAD and OPTIONS) | T-015, T-019 |
| Deviation D-2 (error_description text) | T-016, T-019 |
| Deviation D-4 (in-memory negative paging) | T-008, T-020 |
| Deviations D-5, D-6 (charset, extra headers) | T-010, T-016, T-019 |
| Test matrix: golden master capture and replay | T-005, T-019, T-020, T-021 |
| Test matrix: ported .NET tests (24) | T-012, T-013, T-014, T-022 |
| Test matrix: persistence and schema (F-014) | T-008, T-009 |
| Test matrix: configuration and data store (F-012, F-013) | T-006, T-007 |
| Test matrix: logging (F-016) | T-013, T-022 |
| Quality tooling: coverage, format, CRAP, CI | T-001, T-002, T-004 |
| Documentation and runbook inputs | T-032 |

## Risks
| Risk | Mitigation |
|---|---|
| The newest stable Spring Boot release may change an API used in the amendments (path matching, security matchers, trailing-slash handling) | T-001 records the version; T-010 and T-016 verify each mechanism with tests on that version and record it |
| Local JDK is newer than 21 | `maven.compiler.release` 21 and CI on JDK 21 (T-001, T-004) |
| Behaviour not captured by the reference run (token without `iss` or `aud`, short secrets, default page size, port 443) | extra capture cases in T-005; any remaining difference is logged for approval |
| Docker is required for integration and parity tests | already required by the architecture; documented in T-003 and T-032 |
| JWT decoder complexity (multi-algorithm, key-size rule) | isolated in T-011 with one test per observation |
| Replay finds defects late (T-019 onwards) | defects are fixed by reopening the owning task with a note in both logs; no silent patching |
| Terraform cannot be validated against a real subscription | `fmt`, `validate` only; first plan and apply are human decisions with SKUs, region and federation confirmed |
| crap4java semantics: cannot start Maven on Windows, `--changed` finds nothing in a subdirectory project, `N/A` never fails | resolved by `scripts/crap.sh` (T-002 findings); `N/A` rows in production code must be reviewed |
| A task grows beyond one session | split it, add the new task with a higher ID and update dependencies (do not renumber) |
