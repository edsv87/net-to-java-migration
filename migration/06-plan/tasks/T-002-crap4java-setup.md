---
id: T-002
title: crap4java setup
owner: devops-engineer
status: todo
wave: 1
parallel: true
depends_on: [T-001]
traces: [I-12]
---

# T-002: crap4java setup

## Goal
A reproducible way to build and run the CRAP tool locally and in CI.

## Scope
- In scope:
  - `scripts/setup-crap4java.sh`: clones `https://github.com/unclebob/crap4java` at a pinned commit into `tools/crap4java` and builds it with `mvn -DskipTests package`; idempotent
  - `tools/crap4java/` added to `.gitignore`
  - Verify the tool: `--help` works, a full run and a `--changed` run on the skeleton finish with the expected exit code
  - Record the exit-code behaviour for a project with no methods and the pinned commit
- Out of scope:
  - Running CRAP in CI (T-004)
  - Changing the threshold (it is fixed at 8.0 in the tool)

## Inputs
- `.claude/skills/migration-09-quality-gate/references/crap4java.md`
- `migration/config.json` (`quality.crap`)

## Approach notes
- The tool runs the unit tests itself with its own JaCoCo version, so it must be run after `./mvnw verify`, not in parallel.
- `--changed` semantics are not documented; verify what it selects in a git working tree and write the finding in the log.

## Definition of done
- [ ] The setup script builds the jar at the path in `quality.crap.jar` on a clean checkout
- [ ] `java -jar <jar> --help` prints usage
- [ ] A CRAP run in `java/` completes and its exit code on the skeleton is recorded
- [ ] The pinned commit and the observed behaviour of `--changed` are recorded in the log
- [ ] `tools/crap4java/` is ignored by git
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
