# Intake

## Scope
- Source path: `source`
- In scope (solutions/projects): Whole source tree: `AiToolkitNetApi` and `AiToolkitNetApi.Tests`.
- Out of scope: Nothing explicitly out of scope.
- Reason for migration / success definition: Behaviour-preserving Java migration with parity tests, 90% line coverage, CRAP <= 8, format clean, and documented handover.

## Source snapshot
- .NET runtime(s) (Framework / Core / .NET N): .NET 10.0 (`net10.0`) in both discovered projects.
- Solutions and projects found:
  - No `.sln` files found.
  - `source\AiToolkitNetApi\AiToolkitNetApi.csproj`
  - `source\AiToolkitNetApi.Tests\AiToolkitNetApi.Tests.csproj`
- Approximate size (projects, files, lines): 2 projects, 673 total files, 62 source/config files, approximately 18,147 source/config lines.
- Existing tests / documentation: Tests found in `source\AiToolkitNetApi.Tests`; no Markdown documentation found under `source`.

## Target decisions
| Item | Decision | Source (human / default / assumption) |
|---|---|---|
| Java version | 21 | default confirmed by human |
| Framework | Spring Boot | default confirmed by human |
| Build tool | Maven | required by CRAP tool; confirmed by human |
| Packaging | jar | default confirmed by human |
| Architecture mode | custom | human |
| Requirements stage (03) | skipped | default confirmed by human |

## Architecture constraints
- Target infrastructure will be deployed in Azure cloud.
- Architecture stage must choose SQL or NoSQL database based on source behaviour and fit.
- No service split or other architecture change was requested during intake.

## Infrastructure
- Target platform: Azure cloud.
- IaC tool: Terraform.
- CI: Azure DevOps pipelines.
- Data stores / external services: SQL or NoSQL database to be selected during architecture based on source behaviour and fit; external services unknown until discovery.
- Environments: unknown; owner: human.

## Non-functional needs
No additional non-functional requirements beyond behaviour preservation, security parity, maintainability, 90% coverage, CRAP <= 8, and format/build gates.

## Behaviour reference
- Can the .NET app be run to capture reference behaviour? How? Unknown; owner: human.
- Test data available? Unknown; owner: human.

## Approval gates
Stages requiring approval: 00, 04, 06.

## Open questions
| ID | Question | Impact | Owner |
|---|---|---|---|
| Q-001 | Which Azure environments are required (for example dev/test/prod)? | Affects infrastructure design, pipeline stages and deployment topology. | human |
| Q-002 | Can the .NET app be run safely to capture golden-master outputs, and what command/environment should be used? | Affects parity testing and behaviour reference strategy. | human |
| Q-003 | Is test or sample data available for behaviour capture and integration tests? | Affects parity coverage and test data setup. | human |
| Q-004 | Which external services, if any, must be preserved or replaced? | Affects discovery, architecture and integration testing. | discovery / human |
