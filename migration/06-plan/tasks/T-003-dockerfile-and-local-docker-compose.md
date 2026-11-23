---
id: T-003
title: Dockerfile and local Docker Compose
owner: devops-engineer
status: done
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
- [x] `docker build` succeeds from the repository root
- [x] The image runs as a non-root user (checked with `docker image inspect` or `docker run --rm ... id`)
- [x] `docker compose config` validates, and `docker compose up -d postgres` reaches a healthy state and can be removed again
- [x] `.env.example` contains no real secret; the password in Compose comes from the environment with a documented local default placeholder
- [x] Base images are pinned to explicit versions (no `latest`)
- [x] Execution log below is filled in

## Execution log
Completed 2026-11-23. All definition-of-done items verified.

### Delivered
- `java/Dockerfile` (build context `java/`): stage 1 `eclipse-temurin:21.0.13.1_2-jdk` copies `.mvn`, `mvnw` and `pom.xml`, runs `./mvnw dependency:go-offline` (cached layer), copies `src`, runs `./mvnw -DskipTests package`. Stage 2 `eclipse-temurin:21.0.13.1_2-jre-alpine`: user `app` (uid 100), `/app/app.jar`, port 8080, `HEALTHCHECK` with `wget` on `http://127.0.0.1:8080/health` (30 s interval, 40 s start period), entrypoint `java -jar /app/app.jar`. No secret, no baked-in configuration.
- `java/.dockerignore`: excludes `target/`, git and IDE files; `.mvn/` is kept because the build needs the wrapper.
- `docker-compose.yml` (repository root, project name `aitoolkit`): `postgres` (`postgres:16.16-alpine`, database `aitoolkitdb`, named volume `pgdata`, `pg_isready` health check, published on `127.0.0.1` only) and `app` under the compose profile `app` (builds `./java`, waits for a healthy database, sets `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `SPRING_PROFILES_ACTIVE=local`, `AUTH_LOCAL_ANONYMOUS_ACCESS=true`).
- `.env.example` with placeholders (`POSTGRES_PASSWORD=change-me-local-only`); `.env` is now ignored by the root `.gitignore` (`.gitignore:200`), `.env.example` is not.

### Decisions
- The Dockerfile lives in `java/` with `java/` as the build context, so the context is small. The image is built from the repository root with `docker build -t aitoolkit-api:local java` (T-030 and T-031 must use that path).
- The database password has no default in Compose: `${POSTGRES_PASSWORD:?...}` stops with a clear message when it is missing. The task text said "documented local default placeholder"; the placeholder lives in `.env.example` (copy it to `.env`), which is stricter than a default password in a committed file.
- `-DskipTests` appears once, in the image build step, with a comment: it only packages. The gates (formatter, tests, coverage, CRAP) are enforced by `./mvnw verify` locally and in CI (T-004), not by the image build. This is not a way past a gate, because nothing is shipped from this build without CI having run them.
- Everything is pinned: `eclipse-temurin:21.0.13.1_2-jdk`, `eclipse-temurin:21.0.13.1_2-jre-alpine`, `postgres:16.16-alpine` (tags looked up on Docker Hub on 2026-11-23). The PostgreSQL major version 16 matches the reference run and the planned Testcontainers version (test strategy section 9).
- No JVM memory flags were added (no measured need).

### Commands and results
| Check | Result |
|---|---|
| `docker build -t aitoolkit-api:local java` | success, image 334 MB |
| `docker run --rm --entrypoint id aitoolkit-api:local` | `uid=100(app) gid=101(app)`; image config `User=app`, port `8080/tcp` |
| run the image, wait for startup | `Started AiToolkitApplication in 1.128 seconds`, Tomcat on 8080, process owner `app`, `GET /` gives `404` (no endpoints yet) |
| the `HEALTHCHECK` command inside the container | `wget: server returned error: HTTP/1.1 404`, exit 1. Expected until T-014 adds `/health` |
| `docker compose config -q` without a password | fails with `required variable POSTGRES_PASSWORD is missing a value` |
| `docker compose --env-file .env.example config -q` | valid; `--profile app` lists the services `postgres` and `app` |
| `up -d --wait postgres` (host port 55433) | container `healthy`; `psql` connects as `aitoolkit` to `aitoolkitdb`; PostgreSQL 16.16 |
| `down -v` | containers, network and the `pgdata` volume removed |
| `git check-ignore -v .env .env.example` | only `.env` is ignored |

### Not covered here (planned later)
- Running the whole application in the image against PostgreSQL, and a healthy container: T-031 (needs `/health` from T-014 and the data store from T-007).
- The `app` compose profile has been validated but not run to completion for the same reason.
- Docker Compose is also what the Testcontainers-free local runs use; the integration tests start their own containers.

### Notes for later tasks
- T-029 (Container App): the image listens on 8080, runs as non-root, and reads `DATABASE_*`, `AUTH_*` and the other settings from the environment only.
- `AUTH_LOCAL_ANONYMOUS_ACCESS` and `SPRING_PROFILES_ACTIVE=local` appear only in `docker-compose.yml` and must never appear in `infra/`.
- When committing: nothing needs an executable bit in this task.
