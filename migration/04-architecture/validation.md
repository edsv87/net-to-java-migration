# Architecture validation

Date: 2026-11-20. Reviewer: solutions-architect (self-review against the checklist; a human review is the stage gate).

Mechanical checks run on the documents: 16 of 16 inventory features appear in the feature-to-component table, each with exactly one primary component; 14 ADR files exist and every ADR reference in the documents resolves; no ADR is orphaned.

## Completeness
- [x] **pass** Every feature (F-001 to F-016) is allocated to at least one component. Evidence: `traceability.md`, 16 rows, no unmapped item.
- [x] **n/a** Requirements (R-###): stage 03 was skipped (intake decision).
- [x] **pass** Every in-scope entry point from the codebase map has a place in the design: 4 package endpoints (C-001 and C-002), 2 status endpoints, health, startup (C-005, C-004). Section 6 of `architecture.md` lists all 7 plus the OpenAPI addition. The 5 sample endpoints are excluded by decision Q-006.
- [x] **pass** Every data store and external integration is covered: PostgreSQL and the in-memory fallback (ADR-003, ADR-004), the identity provider (ADR-005), no other integrations exist.
- [x] **pass** Every unsupported or risky .NET technology has a decision: none unsupported; the risky behaviours (message-text exception mapping, check-then-insert race, in-memory fallback) are ported and recorded (ADR-008, ADR-003, ADR-004).

## Constraints and requirements
- [x] **pass** Each constraint in `config.json` is honoured and its effect documented. `architecture.constraints` is empty; the intake constraints and later decisions are listed in `architecture.md` section 1.
- [x] **pass** Non-functional requirements: Q-002 states none beyond current behaviour. Security behaviour is preserved (ADR-005), logging levels are preserved (Q-014), no sizing targets were added.
- [x] **pass** External API contracts are preserved or deviations are listed for approval: paths, payloads, status codes, error shapes and access rules are unchanged (`architecture.md` section 6, ADR-007). The remaining differences are in section 9 and are not yet approved.

## Consistency
- [x] **pass** Component dependencies are acyclic and follow the layering: C-004/C-001 to C-002 to C-003; C-005 configures the others and depends on nothing.
- [x] **pass** Technology choices agree with `target.*` and `infra.*` in `config.json` (Java 21, Spring Boot, Maven, jar, Azure, Terraform, Docker, GitHub Actions).
- [x] **pass** Every non-trivial decision has an ADR (ADR-001 to ADR-014). Smaller defaults (SLF4J, JUnit, Mockito) follow the Java standards rules and need no ADR.

## Simplicity
- [x] **pass** Each pattern, abstraction layer and interface is justified:

  | Element | Problem it solves here | Simpler alternative and why it fails |
  |---|---|---|
  | `PackageService` (concrete class) | holds the registration rules | none simpler; no interface (ADR-009) |
  | `PackageRepository` (Spring Data interface) | data access | the framework requires an interface; hand-written JDBC is more code |
  | Offset `Pageable` (about 30 lines) | `skip`/`take` is not a page number | `PageRequest` cannot express arbitrary offsets |
  | One `@RestControllerAdvice` | renders framework errors (validation body, empty 404/405/415) | per-controller handling would duplicate it; per-action try/catch stays in controllers (ADR-008) |
  | One `SecurityFilterChain` with URL rules | single rule list that also decides when tokens are evaluated | method security spreads the rules (ADR-005) |
  | `DataSource` selection class | chooses PostgreSQL or the in-memory fallback from a value | profiles cannot follow the value (ADR-004) |
  | `Clock`, `RandomGenerator` injection | deterministic tests of generator exhaustion and timestamps | static calls (ADR-014) |
  | springdoc, H2 | approved addition (Q-007) and approved fallback (Q-008) | none; both were requested |
- [x] **pass** No component, service split, messaging, caching, reactive code or virtual threads was added without a source or a constraint. Considered and rejected: package-by-feature or hexagonal structure, Actuator, WebFlux, Kubernetes, Application Insights.
- [x] **pass** No optimisation or caching was added without a measured need.

## Infrastructure
- [x] **pass** `infrastructure.md` covers runtime, data, secrets, environments, CI/CD and logs for the chosen design (items I-01 to I-12).

## Findings
| ID | Finding | Severity | Resolution |
|---|---|---|---|
| V-1 | Spring Security answers `401` for a bad token even on open endpoints; .NET ignores it there | medium | designed out: tokens are evaluated only on protected endpoints (ADR-005); needs a test in stage 05/06 |
| V-2 | Spring Security matchers are case-sensitive by default and could be bypassed with a different path casing | high if unaddressed | designed out: case-insensitive matching for MVC and security (ADR-005, ADR-007); needs an explicit test |
| V-3 | Several contract details are only `inferred` from framework defaults (validation body, `Location` casing, serialization precision, non-ASCII digits, redirect status) | medium | not a design failure; stage 05 captures real .NET responses before implementation (Q-010); residual differences become approved deviations |
| V-4 | Application-level HTTPS redirect duplicates the Container Apps ingress redirect | low | accepted as defence in depth and as the preserved .NET rule (ADR-012) |
| V-5 | JWT behaviour details unknown: authority plus secret, accepted algorithms, name claim | medium | design isolates them in the decoder and the principal-name rule; confirmed in stage 05 (Q-009) |
| V-6 | Local anonymous mode is a security-relevant addition | medium | guarded so it cannot start outside the `local` profile; approved by the human (ADR-006) |
| V-7 | Hosting choice and network isolation were my proposal, not stated by the human | medium | resolved: the human chose Azure Container Apps; private networking kept (ADR-013) |

No open failures. V-1, V-2, V-3 and V-5 carry a requirement into the test strategy.

## Human approval
Approved on 2026-11-20 with one change: hosting is Azure Container Apps. The documents were updated accordingly (ADR-013, ADR-012, `infrastructure.md`, `architecture.md`).
