---
name: migration-04-architecture
description: Stage 04 of the .NET to Java migration. Designs and documents the target Java architecture, infrastructure needs, ADRs and feature traceability, mirroring the .NET architecture when no constraints are given, and validates the design. Use after the inventory (and optional requirements).
---

# Stage 04: Target architecture design

Role: **solutions-architect** (devops-engineer for infrastructure, technical-lead for feasibility).
Goal: a documented, validated target architecture that planning and implementation can follow.

## Inputs
- `{{workspace}}/02-inventory/` and `{{workspace}}/03-requirements/` (if present)
- `{{workspace}}/00-intake/intake.md` and `{{workspace}}/config.json` (`architecture.mode`, `architecture.constraints`, `target.*`, `infra.*`)
- `{{workspace}}/01-discovery/codebase-map.md`
- The `dotnet-java-mapping` skill

## Procedure

1. **Decide the mode.**
   - `mirror` (no constraints): keep the .NET logical architecture (layers, modules, boundaries, data model, API contracts) and express it in idiomatic Java. Record this as ADR-001.
   - `custom`: apply each constraint from `config.json`. For every constraint state what it forces. Anything the constraints do not force still mirrors the source.
2. **Describe the system context.** Users, external systems, trust boundaries (Mermaid context diagram).
3. **Define components** `C-###`: name, responsibility, public contract, owned data, dependencies, the features/requirements it realises, and its Java package. Mirror the source projects/layers unless a constraint says otherwise.
4. **Map technology.** Using `dotnet-java-mapping`, choose Java equivalents for framework, ORM/data access, serialization, validation, DI, configuration, logging, scheduling, messaging, security, HTTP clients, testing. Write the chosen mapping to `{{workspace}}/04-architecture/architecture.md` (Technology section). Prefer what the framework provides.
5. **Data design.** Schema ownership, how the existing database is reused or migrated, mapping of entities, transactions and consistency rules, migration scripts approach (Flyway or Liquibase when schema changes are needed).
6. **API and integration contracts.** External-facing APIs must keep their contract (paths, payloads, status codes, error format, auth) unless a requirement changes it. List each external integration with protocol and failure behaviour.
7. **Cross-cutting design.** Security (authn/authz mapping), validation, error handling, logging and observability, configuration and secrets, time and locale handling.
8. **Infrastructure view** in `infrastructure.md` (written with the devops-engineer): runtime, hosting, data stores, messaging, secrets, networking, environments, CI, observability. State what must exist and why; do not write IaC yet.
9. **Record decisions.** One ADR per non-trivial decision from `templates/adr.md` in `{{workspace}}/04-architecture/adr/`: context, options (including the plain one), decision, consequences. Pattern choices must satisfy the `no-over-engineering` guardrail.
10. **Traceability.** `traceability.md`: every `F-###` (and `R-###`) maps to one or more `C-###`; list unmapped items (there must be none, or each has an explicit risk and decision).
11. **Validate** in `validation.md` using `templates/validation.md`: coverage of features, constraint compliance, NFR fit, simplicity review (each abstraction justified), risks and unsupported technology handling. Fix issues found before closing.

## Output
- `{{workspace}}/04-architecture/architecture.md` (`templates/architecture.md`)
- `{{workspace}}/04-architecture/infrastructure.md`
- `{{workspace}}/04-architecture/traceability.md`
- `{{workspace}}/04-architecture/validation.md`
- `{{workspace}}/04-architecture/adr/ADR-NNN-*.md`

## Exit criteria
The validation checklist has no open failures, traceability is complete, constraints are demonstrably honoured, and every decision has an ADR. Stage 04 requires human approval by default.

## Do not
- Write production code or IaC.
- Redesign the system because the target is Java. Idiomatic means using Java conventions, not changing the structure.
- Leave a feature unallocated or an unsupported technology unaddressed.
