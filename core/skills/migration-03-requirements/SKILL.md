---
name: migration-03-requirements
description: Optional stage 03 of the .NET to Java migration. Turns the feature inventory into fully elaborated requirements with acceptance criteria, non-functional requirements and constraints, ready for architecture design. Use only when requirements are enabled in config.json.
---

# Stage 03: Requirements elaboration (optional)

Role: **business-analyst**.
Goal: express the inventoried behaviour as testable requirements that architecture and tests can trace to.

Run this stage only when it is not listed in `pipeline.skipStages` in `{{workspace}}/config.json`.

## Inputs
- `{{workspace}}/02-inventory/inventory.md` and the work-unit files
- `{{workspace}}/00-intake/intake.md` (non-functional needs, constraints)

## Procedure

1. **Derive functional requirements.** For each feature, write one or more requirements `R-###`:
   - Statement in the form "The system shall … when …".
   - Acceptance criteria as Given/When/Then, one per business rule and per error path.
   - Reference the source feature(s) `F-###`.
   - Mark `origin: observed` (directly from code) or `origin: inferred` (reasonable reading of unclear code). Never invent behaviour the code does not show.
2. **Extract non-functional requirements** that the code or intake evidences: security, performance expectations (timeouts, paging limits, batch sizes), availability, auditing, data retention, localisation, accessibility, compatibility with external consumers (API contracts must stay stable).
3. **Capture constraints and assumptions:** external contracts, data formats, regulatory needs, deployment constraints from intake.
4. **Capture data requirements:** entities, key attributes, relationships, integrity rules, migration needs.
5. **Resolve ambiguity.** For each `ambiguous` feature and open question, propose an interpretation, mark the requirement `inferred`, and ask the human to confirm the ones with architectural or behavioural impact.
6. **Build the traceability table** `F-### → R-###` and check that every feature has at least one requirement, and every requirement traces to a feature or to the intake.
7. **Prioritise** with MoSCoW only if the human asks. The default for a migration is "all must preserve behaviour".

## Output
`{{workspace}}/03-requirements/requirements.md` from `templates/requirements.md`.

## Exit criteria
Complete F→R traceability, every requirement is testable (has acceptance criteria), inferred requirements are flagged, and open questions are resolved or accepted by the human.

## Do not
- Choose technologies or components.
- Improve or "modernise" requirements. Preserve behaviour.
