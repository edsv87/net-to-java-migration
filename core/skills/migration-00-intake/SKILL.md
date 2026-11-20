---
name: migration-00-intake
description: Stage 00 of the .NET to Java migration. Captures source location, target constraints, architecture mode and optional-stage choices with the human, and records them in config.json. Use at the start of a migration or when scope changes.
---

# Stage 00: Intake and scoping

Role: **technical-lead** (with business-analyst and solutions-architect input).
Goal: agree the decisions that every later stage depends on, and write them down.

## Inputs
- The .NET source tree at `paths.dotnetSource` (`{{workspace}}/config.json`).
- Anything the human tells you about constraints, deadlines and priorities.

## Procedure

1. **Locate and sanity-check the source.** Confirm `paths.dotnetSource` exists and contains solutions or projects. Read-only: list solution and project files, target frameworks, and rough size. Do not build.
2. **Gather decisions.** Ask the human for what you cannot determine. Propose a default for each so they can just confirm. Cover:
   - **Scope:** whole solution or specific projects; anything explicitly out of scope.
   - **Target runtime:** Java version (default in config), framework (default Spring Boot), packaging.
   - **Build tool:** Maven is required by the CRAP tool. Raise it if the human wants something else.
   - **Architecture mode:** `mirror` (default: same architecture in Java) or `custom` (list the constraints or required changes, e.g. split into services, new database, cloud target).
   - **Requirements stage (03):** enable if the human wants fully elaborated requirements, or if the source has no documentation.
   - **Infrastructure:** target platform or cloud, IaC tool, CI system, environments, data stores.
   - **Non-functional needs:** performance, availability, security, compliance, data volume.
   - **Behaviour reference:** whether the .NET app can be run safely to capture golden-master outputs, and whether a test database or sample data exists.
   - **Existing tests and documentation:** where they are.
   - **Approval gates:** confirm the default stages that need approval.
3. **Record.** Update `{{workspace}}/config.json` with the confirmed values (`target`, `architecture`, `pipeline.skipStages`, `pipeline.approvalRequired`, `infra`, paths). Write `{{workspace}}/00-intake/intake.md` from `templates/intake.md`.
4. **Reconcile state.** Set stage 03 `skipped` or `pending` in `state.json` to match the decision.
5. **Close.** Intake needs approval by default: set the stage `awaiting-approval`, present the summary and the list of assumptions, and stop.

## Output
- `{{workspace}}/00-intake/intake.md`
- Updated `{{workspace}}/config.json`

## Exit criteria
Every field in the intake template is filled or explicitly marked `unknown` with an owner, and a human has approved the summary.

## Do not
- Start reading the code in depth: that is stage 01.
- Decide the architecture. Record constraints; the architect designs.
