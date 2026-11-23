---
id: T-003
title: Dockerfile and local Docker Compose
owner: devops-engineer
status: todo
wave: 1
parallel: true
depends_on: [T-001]
traces: [I-08, I-09]
---

# T-003: Dockerfile and local Docker Compose

## Goal
A container image of the application and a local environment with PostgreSQL.

## Scope
- In scope:
  - `Dockerfile` (multi-stage: JDK 21 build with the Maven wrapper, JRE 21 runtime, pinned base image tags, non-root user, port 8080, `HEALTHCHECK` on `/health`, configuration only through environment variables) and `.dockerignore`
  - `docker-compose.yml`: `postgres:16-alpine` (pinned) with a health check, named volume, database `aitoolkitdb`; an optional `app` service under a compose profile that builds the image and sets `DATABASE_URL`, `DATABASE_USERNAME`, `SPRING_PROFILES_ACTIVE=local` and `AUTH_LOCAL_ANONYMOUS_ACCESS=true`
  - `.env.example` with placeholder values only
- Out of scope:
  - Running the full application in the container (verified in T-031)
  - Anything that applies to Azure

## Inputs
- `migration/04-architecture/infrastructure.md` sections 3 (I-08, I-09) and 4
- `migration/04-architecture/adr/ADR-004-*.md`, `ADR-006-*.md`

## Approach notes
- The application features do not exist yet, so the container health check cannot pass until T-014; this task only proves that the image builds and the database starts.
- The anonymous-access and `local` profile settings are only ever set here and never in Azure (ADR-006).

## Definition of done
- [ ] `docker build` succeeds from the repository root
- [ ] The image runs as a non-root user (checked with `docker image inspect` or `docker run --rm ... id`)
- [ ] `docker compose config` validates, and `docker compose up -d postgres` reaches a healthy state and can be removed again
- [ ] `.env.example` contains no real secret; the password in Compose comes from the environment with a documented local default placeholder
- [ ] Base images are pinned to explicit versions (no `latest`)
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
