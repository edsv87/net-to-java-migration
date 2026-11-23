---
id: T-006
title: Configuration properties and platform beans
owner: software-developer
status: done
wave: 1
parallel: true
depends_on: [T-001]
traces: [C-005, F-012, F-016]
---

# T-006: Configuration properties and platform beans

## Goal
Typed, validated configuration and the injected clock and random source, so every later task reads settings the same way.

## Scope
- In scope:
  - `DatabaseProperties` (`database.url`, `database.username`, `database.password`), `AuthProperties` (`auth.authority`, `auth.audience`, `auth.issuer`, `auth.secret`, `auth.require-https-metadata` default true), `SecurityProperties` (`security.https-port` unset by default, `auth.local-anonymous-access` default false), `OpenApiProperties` (`openapi.enabled` default true)
  - A UTC `Clock` bean and a thread-safe `RandomGenerator` bean (ADR-014)
  - `application.yml` with the defaults and log levels mapped from the .NET sections (root `INFO`, web framework `WARN`) and `application-local.yml` for local runs; no secret values in any committed file
  - The `spring-boot-starter-validation` dependency if the properties use validation annotations
- Out of scope:
  - Using the properties (later tasks)
  - Data source and security wiring

## Inputs
- `migration/04-architecture/architecture.md` sections 4, 7 and C-005
- `migration/04-architecture/infrastructure.md` section 4 (setting names)
- ADR-004, ADR-005, ADR-012, ADR-014

## Approach notes
- Environment variable names follow Spring relaxed binding (`DATABASE_URL`, `AUTH_REQUIRE_HTTPS_METADATA`, `SECURITY_HTTPS_PORT`, ...) and must match `infrastructure.md` section 4.
- Keep the property classes as plain `@ConfigurationProperties` records or classes. No custom binding framework.

## Definition of done
- [x] Binding tests (`ApplicationContextRunner`) cover defaults, YAML values, and environment variable names for every key in `infrastructure.md` section 4
- [x] The clock is UTC and the random bean produces values in a requested range (unit tests)
- [x] `application.yml` and `application-local.yml` contain no secret, token or credential
- [x] Property names and defaults are listed in the log
- [x] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [x] `./mvnw verify` is green (unit, slice and integration tests)
- [x] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [x] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [x] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [x] Execution log below is filled in

## Execution log
Completed 2026-11-23. All definition-of-done items verified. Updated the same day after the human decided to keep the .NET placeholders as defaults (see "Decision on the placeholder defaults").

### Delivered (`java/`)
- `config/DatabaseProperties`, `AuthProperties`, `SecurityProperties`, `OpenApiProperties`: records bound with `@ConfigurationProperties` (constructor binding, `@DefaultValue`).
- `config/PlatformConfiguration`: `@EnableConfigurationProperties` for the four records, a UTC `Clock` bean and a `RandomGenerator` bean.
- `config/ThreadSafeRandom`: a `RandomGenerator` whose `nextLong()` uses `ThreadLocalRandom.current()` of the calling thread, so one instance can be shared (the shared .NET `Random` is not thread-safe). All other methods (`nextInt(origin, bound)`) are the interface defaults.
- `src/main/resources/application.yml` (application name, log levels) and `application-local.yml` (`auth.require-https-metadata: false`, application log level `DEBUG`).
- Tests: `PropertiesBindingTest` (5), `ConfigurationFilesTest` (4, parameterised over both files), `PlatformConfigurationTest` (3).
- No new dependency (no validation starter, no configuration processor: nothing needs them yet).

### Setting names and defaults
| Key (environment variable) | Default | Notes |
|---|---|---|
| `database.url` (`DATABASE_URL`) | `jdbc:postgresql://localhost:5432/aitoolkitdb` | the .NET default host and database; blank or containing `InMemory` selects the fallback (T-007) |
| `database.username` (`DATABASE_USERNAME`) | `postgres` | the .NET default user |
| `database.password` (`DATABASE_PASSWORD`) | `postgres` | the .NET placeholder password |
| `auth.authority` (`AUTH_AUTHORITY`) | `https://your-identity-provider.com` | the .NET placeholder |
| `auth.audience` (`AUTH_AUDIENCE`) | `ai-toolkit-api` | the .NET default |
| `auth.issuer` (`AUTH_ISSUER`) | `https://your-identity-provider.com` | the .NET placeholder |
| `auth.secret` (`AUTH_SECRET`) | the .NET placeholder secret (a 47-character text starting `your-secret-key-here`) | public placeholder, replaced at deployment from Key Vault |
| `auth.require-https-metadata` (`AUTH_REQUIRE_HTTPS_METADATA`) | `true`; `false` with profile `local` | |
| `auth.local-anonymous-access` (`AUTH_LOCAL_ANONYMOUS_ACCESS`) | `false` | the guard that restricts it to the `local` profile is T-017 |
| `security.https-port` (`SECURITY_HTTPS_PORT`) | unset (null) | unset means no redirect (A-03) |
| `openapi.enabled` (`OPENAPI_ENABLED`) | `true` | |
| `logging.level.*` (`LOGGING_LEVEL_*`) | root `INFO`, `org.springframework.web` `WARN`; with `local`: `com.example.aitoolkit` `DEBUG`, `org.springframework.web` `INFO` | Spring Boot's own mechanism; not re-tested here. Mapping of the .NET levels: Default to root, `Microsoft.AspNetCore` to the web framework. The .NET Development value `Default: Debug` is applied to the application's packages only, because root `DEBUG` would flood the log with framework output |

### Decisions
- `auth.local-anonymous-access` is a field of `AuthProperties` (the key has the `auth` prefix), not of `SecurityProperties` as the task text said; the key name is exactly as in ADR-006.
- Defaults live in the records (`@DefaultValue`) and not in the YAML, so there is one place for them. The YAML holds only logging and the application name.
- The .NET placeholders for authority, issuer, secret and the database password are kept as the defaults (human decision, see below).
- Properties are not validated (the .NET application does not either); nothing needs the validation starter.

### Decision on the placeholder defaults
First version: authority, issuer, secret and database password had no default, because a committed signing secret is a known key and the `security-and-secrets` guardrail forbids committing credentials; that was logged as DEV-14 for confirmation. The human then decided (2026-11-23) to **keep the .NET placeholders as the default settings and inject the real values at deployment, pulling them from Key Vault**. The records now carry the .NET values (`DatabaseProperties`: `jdbc:postgresql://localhost:5432/aitoolkitdb`, `postgres`, `postgres`; `AuthProperties`: the placeholder authority and issuer, `ai-toolkit-api`, the placeholder secret). DEV-14 is withdrawn: behaviour now matches .NET. `usesTheDotNetDefaultsWhenNothingIsConfigured` asserts the defaults.

Risk to keep in view (not a change): a deployment that does not inject `AUTH_SECRET` accepts tokens signed with the public placeholder secret, exactly as the .NET application would. Terraform (T-029) injects `AUTH_SECRET` and `DATABASE_PASSWORD` from Key Vault and never relies on the defaults. A startup check that refuses to run outside the `local` profile with the placeholder secret would remove the risk; it is not part of the plan (proposed follow-up, needs a decision).

### Problems found and fixed on the way
1. **Test order bug (mine).** The `local`-profile test set the profile through the replaced environment, but the config-file loader had already run. The environment replacement is now the first initializer in `PropertiesBindingTest`, which also isolates every test from the real machine environment.
2. **Testing standards (mine).** My first tests had a loop with an `if` and explicit executors. Rewritten with AssertJ's declarative `filteredOn`/`allSatisfy`/`noneMatch` and a parallel stream, in line with "no logic, loops or conditionals in tests".
3. **crap4java crashed the test JVM (defect of T-001 plus T-002, found now).** The forked JVM got two JaCoCo agents, the project's 0.8.16 from the pom and crap4java's 0.8.12, and died with `LinkageError: duplicate class definition for java.lang.$JaCoCo`. The skeleton had no unit tests, so it never showed. Fix: the pom's `prepare-agent` execution has `<skip>${crap.run}</skip>` (property `crap.run`, default `false`), and `scripts/crap.sh` sets `-Dcrap.run=true` through `MAVEN_ARGS` (Maven 3.9+) for the tool's run, in the container and natively. crap4java's own call is a different execution (`default-cli`), so it is unaffected. A normal `./mvnw verify` still has its agent (coverage 100%).
4. **`scripts/crap.sh` now analyses production code only** (`src/main/java`): JaCoCo does not measure test classes, so their methods always showed `N/A` and the warning always fired. The full run and `--changed` pass explicit production files. T-002 finding 4 is superseded by this.

### Verification
| Check | Result |
|---|---|
| `./mvnw -B spotless:apply` then `spotless:check` | clean (11 files) |
| `./mvnw -B verify` | BUILD SUCCESS: 12 unit tests (Surefire), 1 integration test (Failsafe), JaCoCo check met |
| line coverage | 9 of 9 lines = 100%, 6 classes |
| the coverage rule really fails (T-001 follow-up) | with a scratch class of 5 untested lines `verify` failed: `Rule violated for bundle aitoolkit-api: lines covered ratio is 0.64, but expected minimum is 0.90`, BUILD FAILURE at `jacoco:check`; the scratch class was deleted |
| `scripts/crap.sh --changed` | exit 0; `clock` 1.0, `randomGenerator` 1.0, `nextLong` 1.0 (CC 1, 100% each); no `N/A` |
| `scripts/crap.sh` (full) | exit 0; the three above plus `main` (CC 1, 0% covered, CRAP 2.0; the entry point is excluded from the coverage rule) |
| YAML files | no key containing `password`, `secret`, `token`, `credential` or `key` has a value; no value contains `eyJ` (tests). The placeholder defaults are in the Java records, not in the YAML |
| env variable names | all 11 variable names of `infrastructure.md` section 4 (apart from `LOGGING_LEVEL_*`) bind (test) |

### Notes for later tasks
- T-007: the default `database.url` is now local PostgreSQL, so `AiToolkitApplicationIT` must set `database.url=InMemory` (or run on a container) once a `DataSource` exists.
- Spring Boot 4 test classes used and working: `org.springframework.boot.test.context.runner.ApplicationContextRunner`, `org.springframework.boot.test.context.ConfigDataApplicationContextInitializer`.
- CRAP: the tool shows `main` with 0% coverage; that row is expected (CRAP 2.0).
- If `MAVEN_ARGS` is already set in the environment the wrapper appends to it.
