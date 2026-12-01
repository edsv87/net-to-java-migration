<!-- BEGIN net-to-java-migration (generated; edits inside this block are overwritten) -->
# .NET to Java migration

This repository migrates a .NET codebase to Java using a staged pipeline. Work is organised by roles, stage skills, rules and guardrails. Progress and decisions live in `migration/`.

## Getting started
Run the `migration-orchestrator` prompt (`/migration-orchestrator`) in agent mode. It reads `migration/state.json`, reports progress and runs the next stage. Each stage also has its own prompt file in `.github/prompts/`, and each role is a custom agent in `.github/agents/`.

## Pipeline
| Stage | Title | Role | Skill |
|---|---|---|---|
| 00 | Intake and scoping | technical-lead | `migration-00-intake` |
| 01 | Codebase discovery | technical-lead | `migration-01-discovery` |
| 02 | Feature inventory | business-analyst | `migration-02-feature-inventory` |
| 03 | Requirements elaboration (optional) | business-analyst | `migration-03-requirements` |
| 04 | Target architecture design | solutions-architect | `migration-04-architecture` |
| 05 | Test and parity strategy | qa-engineer | `migration-05-test-strategy` |
| 06 | Implementation plan | technical-lead | `migration-06-implementation-plan` |
| 07 | Task execution | software-developer | `migration-07-implement-task` |
| 08 | Code formatting | software-developer | `migration-08-format` |
| 09 | Coverage and CRAP quality gate | qa-engineer | `migration-09-quality-gate` |
| 10 | Parity report and handover | technical-lead | `migration-10-handover` |

Stage definitions: `migration/pipeline.json`. Decisions and thresholds: `migration/config.json`. Progress: `migration/state.json`.

## Roles
- **Business analyst** (`business-analyst`): Extracts what the .NET system does into a feature inventory and, optionally, testable requirements.
- **DevOps engineer** (`devops-engineer`): Defines and implements the build, CI pipeline, container image and infrastructure as code needed to run the Java application.
- **QA engineer** (`qa-engineer`): Defines how behavioural equivalence between .NET and Java is proven, writes integration and parity tests, and runs the coverage and CRAP quality gate.
- **Software developer** (`software-developer`): Implements Java code and unit tests for planned tasks following SOLID, DRY, YAGNI and KISS, and keeps the code formatted.
- **Solutions architect** (`solutions-architect`): Designs and documents the target Java architecture, records decisions as ADRs and validates the design against features, requirements and constraints.
- **Technical lead** (`technical-lead`): Runs the migration end to end.

## Guardrails (always apply)
- The Java system must behave like the .NET system unless a human approves a documented difference.
- Stages listed in config.json require explicit human approval before the next stage starts.
- Hard stop against speculative design, premature optimisation and unjustified patterns.
- Coverage, CRAP and format gates are fixed bars that may not be bypassed.
- Work on one thing at a time, stay inside the active stage or task, and record unknowns instead of guessing.
- No secrets in artifacts, and security behaviour is migrated deliberately.
- The .NET source is read-only reference material.

## Ground rules
- The .NET source (`paths.dotnetSource` in `migration/config.json`) is read-only.
- Follow the stage order and stop at approval gates.
- Execute one task at a time. Keep `migration/state.json` and task statuses accurate.
- Standards (Java, testing, infrastructure, workspace conventions) are in the rules files. Do not duplicate them here.
<!-- END net-to-java-migration -->
