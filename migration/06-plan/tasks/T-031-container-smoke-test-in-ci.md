---
id: T-031
title: Container smoke test in CI
owner: devops-engineer
status: todo
wave: 4
parallel: false
depends_on: [T-003, T-004, T-014]
traces: [I-10, I-08]
---

# T-031: Container smoke test in CI

## Goal
Prove that the built container starts and answers.

## Scope
- In scope:
  - A CI job that builds the image, runs it with the in-memory store, waits for `/health`, and checks `/health` returns `Healthy` and `/api/status/ping` returns `pong`; the container is removed afterwards
  - The same script usable locally (`scripts/smoke-test.sh`)
- Out of scope:
  - Deploying anywhere

## Inputs
- `migration/05-test-strategy/test-strategy.md` section 3 (smoke)
- `migration/04-architecture/infrastructure.md` I-08

## Approach notes
- Run with `DATABASE_URL` set to `InMemory` and without authentication settings.
- Build with `docker build -t aitoolkit-api:smoke java` (Dockerfile `java/Dockerfile`, context `java/`; see T-003). Also run the compose `app` profile once, which T-003 could only validate.

## Definition of done
- [ ] The script passes locally against the built image
- [ ] The CI job runs it and fails when the container does not become healthy within a timeout
- [ ] No port or container remains after the script ends
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
