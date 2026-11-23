# Infrastructure view

Status: approved by the human on 2026-11-20 (hosting: Azure Container Apps, ADR-013). Scope: what must exist and why. No infrastructure code is written in this stage, and nothing is applied to any environment.

## 1. Principles
- Mirror what the .NET system needs: a web host, one PostgreSQL database, two secrets, logs. Nothing else (no cache, queue, tracing, CDN, gateway).
- Everything as code under `paths.infra` (`infra/`), Terraform with the `azurerm` provider, versions pinned.
- No secret in code, images, variable files or logs. Secrets live in Key Vault and reach the app as settings.
- No `apply` without a human decision. Workflows plan automatically and apply only on manual approval.

## 2. Environments
| Environment | Purpose | How it runs |
|---|---|---|
| `local` | developer runs and integration tests | Docker Compose (PostgreSQL, optionally the app), `local` profile, optional anonymous mode (ADR-006); tests use Testcontainers |
| `azure` | the deployed environment | Terraform root module, values from variables; more environments (for example `test`, `prod`) are further variable sets of the same module. Only one is defined now (intake: no further environments) |

## 3. Infrastructure items
Item IDs are used by the plan for coverage.

| ID | Item | Why | Notes |
|---|---|---|---|
| I-01 | Terraform foundation: providers, remote state backend, resource group, naming and tags, variables | everything else depends on it | state storage account is created once outside this configuration and documented in the runbook |
| I-02 | Network: virtual network, delegated subnet for the Container Apps environment, delegated subnet for PostgreSQL, private DNS zone | private database access | alternative to I-02 if the human chooses a public database endpoint with a firewall: remove I-02 and add a firewall rule |
| I-03 | PostgreSQL Flexible Server and database `aitoolkitdb` | the data store (F-014) | TLS required, smallest sensible SKU as a variable default, admin credentials generated or supplied through Key Vault, never in code |
| I-04 | Key Vault with secrets `database-password` and `auth-secret`, access for the Container App identity (Key Vault secrets user role) | secrets (F-008, F-013) | the JWT secret value is a placeholder until an identity provider exists (Q-003); real values set outside Terraform state where possible |
| I-05 | Container Registry | holds the application image | the Container App pulls with its user-assigned managed identity (AcrPull) |
| I-06 | Container Apps environment, user-assigned managed identity and the Container App running the image | hosts the application (F-001 to F-007) | the identity is created first and holds AcrPull and Key Vault secrets user roles, so the first revision can pull the image and read secrets; external ingress on port 8080 with insecure connections disallowed (platform redirects HTTP to HTTPS and terminates TLS); liveness, readiness and startup probes on `/health`; one replica (no scaling rules); environment variables for `DATABASE_URL`, `DATABASE_USERNAME`, `AUTH_*`, the forwarded-headers setting; Key Vault secret references for `DATABASE_PASSWORD` and `AUTH_SECRET`; `SPRING_PROFILES_ACTIVE` unset (never `local`) |
| I-07 | Log Analytics workspace attached to the Container Apps environment | where console logs are read (F-016) | no Application Insights |
| I-08 | Dockerfile for the application | build artifact | multi-stage; JDK for the build, JRE for runtime; non-root user; port 8080; `HEALTHCHECK` on `/health`; configuration only through environment variables; no secret in the image |
| I-09 | Docker Compose for local development | local PostgreSQL and optional app | pinned PostgreSQL image version; sets the `local` profile and anonymous mode only here |
| I-10 | CI workflow (GitHub Actions) | verify every change | runs the Maven build with tests, coverage check and formatter check; runs the CRAP check; caches Maven and the CRAP tool build |
| I-11 | Deployment workflow (GitHub Actions, manual trigger) | build and push the image; Terraform plan and, after approval, apply | signs in to Azure with OpenID Connect federation (no stored credentials); protected environment for approval; versions of actions pinned |
| I-12 | Maven baseline and quality tooling | build, test, quality gates | Maven wrapper, Surefire and Failsafe, JaCoCo with the 90% line coverage check, Spotless with google-java-format, CRAP tool setup instructions; owned by the devops-engineer as foundation task |

## 4. Runtime configuration contract
The application reads these settings (environment variables in Azure and Compose; `application.yml` in development).

| Setting | Meaning | Source in Azure |
|---|---|---|
| `DATABASE_URL` | JDBC URL, or blank/`InMemory` for the fallback store | environment variable (not secret) |
| `DATABASE_USERNAME` | database user | environment variable |
| `DATABASE_PASSWORD` | database password | Key Vault secret reference |
| `AUTH_AUTHORITY`, `AUTH_AUDIENCE`, `AUTH_ISSUER`, `AUTH_REQUIRE_HTTPS_METADATA` | JWT validation | environment variables (placeholders until an identity provider exists) |
| `AUTH_SECRET` | symmetric key for token validation | Key Vault secret reference |
| `SECURITY_HTTPS_PORT` | HTTPS port for the application-level redirect (ADR-012, A-03); unset means no redirect | not set in Azure: the Container Apps ingress redirects |
| `AUTH_LOCAL_ANONYMOUS_ACCESS` | local anonymous mode (ADR-006) | never set in Azure |
| `OPENAPI_ENABLED` | publish the OpenAPI document (ADR-011) | environment variable |
| `LOGGING_LEVEL_*` | log levels | environment variables if needed |

## 5. Secrets inventory
| Secret | Used by | Stored in | Rotation |
|---|---|---|---|
| Database password | application, Terraform bootstrap | Key Vault | manual, documented in the runbook |
| JWT symmetric secret | application | Key Vault | manual; becomes unnecessary when a real identity provider is used |
| Azure federation credentials | deployment workflow | none (OIDC, no secret) | n/a |

## 6. Observability and operations
- Console logs go to Log Analytics. Container Apps probes use `/health` (`200` healthy, `503` unhealthy).
- No metrics, tracing or alert rules are defined (not in the source). Adding them is a separate decision.

## 7. Not included
Kubernetes, API gateway, cache, message broker, CDN, WAF, extra environments, Application Insights, scale-out beyond one replica, autoscaling rules, backup policy beyond platform defaults. None is required by the source or by the stated requirements.

## 8. Open items for the human
- Private database networking is kept as proposed (VNet integration, private DNS). Say so if you prefer a public endpoint restricted by a firewall.
- Confirm SKU and region defaults before the first plan is shown (cost).
- Provide the Azure subscription and tenant details and the GitHub-to-Azure federation set-up when deployment is attempted (not needed to implement and test the code).
