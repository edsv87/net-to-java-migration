---
id: T-004
title: CI workflow
owner: devops-engineer
status: todo
wave: 2
parallel: true
depends_on: [T-001, T-002]
traces: [I-10]
---

# T-004: CI workflow

## Goal
Every change to the Java project is built, formatted, tested, covered and CRAP-checked in GitHub Actions.

## Scope
- In scope:
  - `.github/workflows/ci.yml` triggered on pull requests and pushes that touch `java/**`, `scripts/**` or the workflow
  - Steps: checkout, JDK 21 with Maven cache, `./mvnw -B verify` in `java/`, build crap4java through `scripts/setup-crap4java.sh` with a cache, run CRAP over the whole project, upload surefire, failsafe and JaCoCo reports as artifacts
  - Pinned action versions; minimal permissions (`contents: read`); no secrets
- Out of scope:
  - Deployment (T-030) and the container smoke test (T-031)

## Inputs
- `migration/04-architecture/infrastructure.md` I-10
- `migration/04-architecture/adr/ADR-013-*.md`

## Approach notes
- Integration tests use Testcontainers, which needs Docker; GitHub-hosted Ubuntu runners provide it.
- The CRAP step must run after `verify` in the same job.
- Run CRAP with `scripts/crap.sh` (not the jar directly): crap4java's own `--changed` finds nothing when the project is in `java/` (see T-002 findings). On the Linux runner the wrapper runs the tool natively.

## Definition of done
- [ ] The workflow passes a YAML and workflow lint (`actionlint` if available, otherwise a YAML parse plus a manual check of every `uses:` reference)
- [ ] The commands in the workflow are the same commands a developer runs locally, and they are listed in the log
- [ ] Permissions are minimal and no secret is referenced
- [ ] A dry run of the same commands on the skeleton passes locally
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
