---
id: T-004
title: CI workflow
owner: devops-engineer
status: done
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
- [x] The workflow passes a YAML and workflow lint (`actionlint` if available, otherwise a YAML parse plus a manual check of every `uses:` reference)
- [x] The commands in the workflow are the same commands a developer runs locally, and they are listed in the log
- [x] Permissions are minimal and no secret is referenced
- [x] A dry run of the same commands on the skeleton passes locally
- [x] Execution log below is filled in

## Execution log
Completed 2026-11-23. All definition-of-done items verified locally. The workflow itself has not run on GitHub yet (see "First real run").

### Delivered
`.github/workflows/ci.yml`, one job `verify` on `ubuntu-24.04` (30 minute timeout):
1. checkout
2. JDK 21 (Temurin) with the Maven cache (`cache-dependency-path: java/pom.xml`)
3. `./mvnw -B verify` in `java/`: formatter check, unit and integration tests, JaCoCo coverage check
4. upload `surefire-reports`, `failsafe-reports` and `target/site/jacoco` as the artifact `reports` (always, kept 14 days). This step is before the CRAP step on purpose: crap4java deletes `target/site/jacoco` on every run
5. restore `tools/crap4java` from the cache (key: runner OS plus the hash of `scripts/setup-crap4java.sh`)
6. `./scripts/setup-crap4java.sh`
7. `./scripts/crap.sh` (whole project; exit code 2 fails the job)

Triggers: `pull_request` and `push`, both limited to `java/**`, `scripts/**` and the workflow file (a push that only touches `migration/**` does not run CI). Top-level `permissions: contents: read`, no secrets, one concurrency group per ref with cancel-in-progress.

### Actions (looked up 2026-11-23 and pinned to commit SHAs; the comment in the file gives the release)
| Action | Release | SHA |
|---|---|---|
| actions/checkout | v7.0.1 | `3d3c42e5aac5ba805825da76410c181273ba90b1` |
| actions/setup-java | v6.3.0 | `d1374f8ac74474200d16ef8ecee22c7ae7a51880` |
| actions/cache | v6.1.0 | `55cc8345863c7cc4c66a329aec7e433d2d1c52a9` |
| actions/upload-artifact | v7.0.2 | `cf430e030ddbb5b0abf93d22962f4752f3646cd9` |

SHAs were resolved with `git ls-remote https://github.com/<action> refs/tags/<tag>^{}`.

### Commands the workflow runs (the same as locally)
- `cd java && ./mvnw -B verify`
- `./scripts/setup-crap4java.sh`
- `./scripts/crap.sh`

### Verification
| Check | Result |
|---|---|
| Lint with `actionlint` (pinned Docker image `rhysd/actionlint:1.7.12`) | **denied by the auto-mode classifier** (it pulls and runs a third-party image against the repo); not retried. The definition of done allows the fallback below |
| Fallback: YAML parse (PyYAML) | parses; keys `name`, `on`, `permissions`, `concurrency`, `jobs`; 7 steps; no tabs |
| Fallback: every `uses:` reference checked | 4 references, all pinned to a 40-character SHA, none floating (`@main`, `@latest`, `@vN`) |
| Permissions and secrets | `contents: read` only; 0 references to `secrets.` |
| Dry run: `./scripts/setup-crap4java.sh` | exit 0, same pinned commit |
| Dry run: `./mvnw -B verify` | BUILD SUCCESS; `AiToolkitApplicationIT` 1 test passed; JaCoCo check met (0 classes analysed, see T-001); Spotless clean |
| Dry run: `./scripts/crap.sh` on Windows (container path) | exit 0; `main` and the context test method `N/A`; warning printed |
| Dry run: `./scripts/crap.sh` on Linux inside `maven:3.9.16-eclipse-temurin-21` (the runner's native code path: `uname` Linux, `mvn` on the PATH) | exit 0, same output |

### First real run (not verified)
GitHub Actions cannot run here, so the first real run happens when a push touches the filtered paths. Things that only that run can confirm: the preinstalled Maven on `ubuntu-24.04` is found on the PATH by `crap.sh`; Docker is available (needed from T-007 for Testcontainers); the cache restores `tools/crap4java`; the artifact upload paths exist. If the first run fails, fix the workflow under this task (reopen it) and note it here.

### Notes for later tasks
- T-031 adds the container smoke test to this workflow (a second job or step); keep the `paths` filter in sync with the Dockerfile location (`java/Dockerfile` is already under `java/**`).
- From T-006 on, the CRAP step reports numbers for production code; review `N/A` rows (T-002 finding 3). The CI log shows the warning from the wrapper.
- A failed CRAP step does not block the artifact upload, which runs before it.
