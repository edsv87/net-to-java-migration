# Architecture validation

Mark each item `pass`, `fail` (with the fix) or `n/a` (with the reason).

## Completeness
- [x] pass - Every feature (F-###) is allocated to at least one component in `traceability.md`.
- [x] n/a - Every requirement (R-###) is allocated to at least one component; Stage 03 was skipped, so no `R-###` requirements exist.
- [x] pass - Every external entry point from the codebase map has a place in C-002 or C-006.
- [x] pass - Every data store and external integration is covered: PostgreSQL, JWT issuer/secret configuration, Key Vault/app settings and Azure Monitor.
- [x] pass - Every unsupported or risky .NET technology has a decision in `architecture.md` risks and ADRs.

## Constraints and requirements
- [x] pass - Each constraint in `config.json` is honoured and documented in `architecture.md`, `infrastructure.md`, ADR-001, ADR-002 and ADR-003.
- [x] pass - Non-functional requirements are addressed: security parity in C-005/ADR-004, maintainability through mirrored layers and no extra services, quality gates through C-007/ADR-005, availability through managed Azure runtime and health checks.
- [x] pass - External API contracts are preserved unless an open question is explicitly unresolved; no unapproved deviation is introduced.

## Consistency
- [x] pass - Component dependencies are acyclic and follow the layering rule: runtime/config wires components, HTTP delegates to application/persistence/security, application delegates to persistence.
- [x] pass - Technology choices agree with `target.*` in `config.json`: Java 21, Spring Boot, Maven and jar.
- [x] pass - Every non-trivial decision has an ADR: service shape/framework (ADR-001), SQL/PostgreSQL/Flyway (ADR-002), Azure hosting/runtime (ADR-003), JWT security mapping (ADR-004), test tooling/quality gate mapping (ADR-005).

## Simplicity
- [x] pass - Each pattern, abstraction layer and interface is justified: layered structure mirrors source and framework defaults; repository boundary exists at data access; no single-implementation interface is required inside modules unless needed for persistence/test boundaries.
- [x] pass - No component, service split or messaging was added without a source or a constraint.
- [x] pass - No optimisation or caching was added without a measured need.

## Infrastructure
- [x] pass - `infrastructure.md` covers runtime, data, secrets, environments and CI for the chosen design.

## Findings
| ID | Finding | Severity | Resolution |
|---|---|---|---|
| V-001 | Stage 03 requirements are skipped, so validation relies on Stage 02 features and intake constraints only. | low | Marked requirements checklist item as n/a; traceability covers all features. |
| V-002 | Environment list and production identity provider are still human-owned open questions. | medium | Architecture supports parameterised environments and externalised auth configuration; Stage 04 approval should confirm or defer these before infrastructure implementation. |
| V-003 | Spring/Jackson/Actuator defaults may not exactly match ASP.NET Core error, date or health bodies. | medium | Architecture requires compatibility configuration and parity tests before implementation is accepted. |
| V-004 | Sample endpoints are ambiguous production scope. | low | Kept in architecture because intake included the whole source tree; removal requires approved deviation. |
