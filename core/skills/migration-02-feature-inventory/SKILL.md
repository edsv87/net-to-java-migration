---
name: migration-02-feature-inventory
description: Stage 02 of the .NET to Java migration. Reads the .NET code work unit by work unit and extracts an inventory of features with behaviour, rules, data, integrations and source references. Use after discovery to build the feature inventory.
---

# Stage 02: Feature inventory

Role: **business-analyst** (technical-lead supports on code questions).
Goal: a complete, evidence-backed list of what the system does, in business terms.

## Inputs
- `{{workspace}}/01-discovery/codebase-map.md` (work units, entry points)
- The .NET source (read-only)

## Procedure

For each work unit `WU-###` in order:

1. **Read the code fully**, starting from its entry points and following calls into domain, data access and integrations. Do not skim or sample.
2. **Identify features.** A feature is a distinct, user- or system-visible capability: an API operation, a screen workflow, a batch job, a message handler, a report, or a cross-cutting behaviour. Group closely related entry points when they implement one capability; split when rules or actors differ.
3. **Record each feature** using `templates/feature.md`. Include business rules (every conditional that changes an outcome), validations, calculations, state changes, side effects (emails, files, events), error behaviour, and security rules. Cite `path:line` for each claim.
4. **Note data touched.** Entities, tables, fields and their key constraints, at the level needed to understand behaviour.
5. **Note quirks and suspected defects** as such. Do not correct them.
6. **Capture cross-cutting features** (authentication, authorisation, auditing, validation framework, error handling, scheduling, configuration, localisation) once, and reference them from the features they affect.
7. **Write the work-unit file** `{{workspace}}/02-inventory/<work-unit>.md` and add rows to the index.
8. **Record open questions** (`Q-###`) where intent is unclear, with the impact and a proposed default.

After all work units:

9. **Build the index** `{{workspace}}/02-inventory/inventory.md` from `templates/inventory.md`: one row per feature (ID, name, type, work unit, complexity, status).
10. **Check completeness.**
    - Every entry point from the codebase map maps to at least one feature.
    - Every source file maps to a feature, a cross-cutting feature, or is listed as an orphan with a reason (dead code, generated, configuration).
    - IDs are unique and not renumbered.
11. **Summarise** counts by type, the largest and riskiest features, and open questions.

## Output
- `{{workspace}}/02-inventory/inventory.md` (index and completeness check)
- `{{workspace}}/02-inventory/<work-unit>.md` (feature details)

## Exit criteria
The completeness check passes, and every feature has source references and a status (`confirmed` or `ambiguous`).

## Do not
- Mention Java, libraries or target architecture.
- Describe code structure instead of behaviour. "OrderService.Process calls Repo.Save" is not a feature; "An order is accepted only when stock is available, and stock is reserved" is.
- Skip trivial CRUD. Record it briefly so the inventory is complete.
