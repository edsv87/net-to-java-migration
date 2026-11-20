# .NET to Java migration assistant

A vendor-neutral set of roles, skills, rules and guardrails that drives an AI assistant through migrating a .NET codebase to Java. A small scaffolder renders it into the folder layout each AI tool expects. Supported today: **Claude Code** and **GitHub Copilot**.

## Quick start

Put the .NET source in this repository (any top-level folder; it is detected), then run one command from the repository root:

```bash
npm run setup
```

That generates the setup for **both** Claude Code and GitHub Copilot, and creates the `migration/` workspace. Then open the folder in Claude Code (or Copilot agent mode) and run `/migration-orchestrator`, or run the stage skills one by one starting with `/migration-00-intake`.

The command is `node tools/scaffold.mjs` with these defaults, all overridable:

| Option | Default |
|---|---|
| `--out <dir>` | current directory |
| `--target claude\|copilot\|all` (comma-separated list allowed) | `all` |
| `--dotnet-src <path>` | auto-detected top-level folder with a `.sln`, `.slnx` or project file; `dotnet` if none; error if several |
| `--workspace <name>` | `migration` |
| `--java-out <path>` | `java` |
| `--dry-run` | off (preview without writing) |

Examples: `npm run setup -- --target claude`, `npm run setup -- --dry-run`, `node tools/scaffold.mjs --out ../other-project`.

Re-running is safe. Generated files are refreshed from `core/`. These are never overwritten: `migration/config.json`, `migration/state.json`, stage artifacts and `.claude/settings.json`. `CLAUDE.md` and `.github/copilot-instructions.md` are only edited inside a marked block.

Requirements: Node 20+. No dependencies. Run `npm test` to test the scaffolder and `npm run validate` to check `core/`.

## How it is organised

```
core/                    Vendor-neutral source of truth (edit here)
  pipeline.json          Stages, owners, inputs, outputs, exit criteria
  config/                Default decisions and thresholds (copied to the workspace)
  roles/                 6 roles: business analyst, solutions architect, technical lead,
                         software developer, QA engineer, DevOps engineer
  skills/                One skill per stage + orchestrator + dotnet-java-mapping reference.
                         Templates and references ship inside the skill that uses them.
  rules/                 Standards: engineering principles, Java, testing, IaC, workspace conventions
  guardrails/            Hard stops: no over-engineering, behaviour preservation, source immutability,
                         security, approval gates, quality gates, scope discipline
tools/
  scaffold.mjs           CLI
  adapters/              One file per vendor (claude.mjs, copilot.mjs)
  lib/                   Loader, validator, workspace builder, safe file writer
```

| Core concept | Claude Code | GitHub Copilot |
|---|---|---|
| Skill | `.claude/skills/<name>/SKILL.md` | `.github/skills/<name>/SKILL.md` and `.github/prompts/<name>.prompt.md` |
| Role | `.claude/agents/<role>.md` (subagent) | `.github/agents/<role>.agent.md` |
| Rule / guardrail | `.claude/rules/<name>.md` (`paths:` when scoped) | `.github/instructions/<name>.instructions.md` (`applyTo`) |
| Overview | `CLAUDE.md` | `.github/copilot-instructions.md` |
| Permissions | `.claude/settings.json` (protects the .NET source, blocks force push) | n/a |

Roles declare neutral capabilities (`read`, `search`, `edit`, `execute`, `web`); each adapter maps them to its own tool names.

The shared workspace (`migration/` by default) is identical for every vendor: `pipeline.json`, `config.json`, `state.json` and one folder per stage for artifacts.

### Adding another vendor
Create `tools/adapters/<name>.mjs` exporting `{ name, description, build(core, ctx) }` that returns `{ path, content, mode }` entries (`managed`, `seed` or `block`), then register it in `tools/scaffold.mjs`. Nothing in `core/` changes.

## The pipeline

| # | Stage | Role | Output |
|---|---|---|---|
| 00 | Intake and scoping | Technical lead | decisions in `config.json`, `intake.md` |
| 01 | Codebase discovery | Technical lead | `codebase-map.md`, work units |
| 02 | Feature inventory | Business analyst | `inventory.md` + per work unit detail |
| 03 | Requirements (optional) | Business analyst | `requirements.md` |
| 04 | Target architecture | Solutions architect | architecture, infrastructure, ADRs, traceability, validation |
| 05 | Test and parity strategy | QA engineer | `test-strategy.md` |
| 06 | Implementation plan | Technical lead | `plan.md` + `tasks/T-NNN-*.md` |
| 07 | Task execution (loop) | Developer / QA / DevOps per task | Java code, tests, IaC |
| 08 | Format | Software developer | formatter clean |
| 09 | Coverage and CRAP gate | QA engineer | `quality-report.md` |
| 10 | Parity report and handover | Technical lead | `parity-report.md`, `runbook.md` |

### Why eleven stages instead of eight
- **00 Intake** is new. Architecture mode (mirror or custom), the optional requirements stage, Java/framework choices and the reference-behaviour question must be answered before anything else, and they feed `config.json`.
- **01 Discovery** is split from **02 Inventory**. Mapping structure, entry points and unsupported technology first lets the inventory be done systematically, one work unit at a time, and checked for completeness.
- **03 Requirements** stays optional (skipped by default; enable at intake).
- **04 Architecture** includes infrastructure design and a validation step, so DevOps input and the "document it even when mirroring" requirement are part of one reviewable deliverable.
- **05 Test strategy** is new. With a 90% coverage target and a behaviour-preserving migration, how equivalence is proven (ported tests, golden master, contract tests) must be decided before planning, so tests become planned tasks rather than an afterthought.
- **06 Plan** produces one file per task with owner, dependencies, definition of done, status, wave and a parallel flag; `plan.md` is the index.
- **07 Execute** runs one task at a time (`pipeline.execution.mode: sequential`). Tasks are owned by the developer, QA engineer or DevOps engineer, which covers unit and integration tests and infrastructure as code. Each task also runs format and a scoped quality check, so problems surface early.
- **08 Format** and **09 Quality gate** run twice: per task on changed files, and once for the whole project. Failures at project level create remediation tasks and loop back to stage 07.
- **10 Handover** is new. A parity report (feature to tests to status), a deviations list and a runbook make the result verifiable and operable.

Stages 00, 04 and 06 require human approval by default (`pipeline.approvalRequired` in `config.json`).

## Quality bars (defaults in `core/config/migration.config.json`)
- Line coverage ≥ 90%, enforced by the JaCoCo `check` goal in the Maven build.
- CRAP ≤ 8.0 per method using [crap4java](https://github.com/unclebob/crap4java). It is Maven-only, runs the unit-test suite on every invocation, and only counts `test`-phase coverage, which is why business logic should be unit-testable.
- Formatting: Spotless with google-java-format.
- Build tool is Maven because of crap4java.

## Design decisions to review
- Build tool is fixed to Maven; Gradle support would need another CRAP approach.
- Java defaults to 21 and framework to Spring Boot; both are asked at intake.
- Infrastructure as code defaults to Terraform, Docker and GitHub Actions; asked at intake.
- Parallel execution is modelled in the plan (waves and flags) but not enabled.
