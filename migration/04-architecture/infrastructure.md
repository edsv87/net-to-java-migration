# Infrastructure view

## Summary
The deployment is one containerized Spring Boot Web API running in Azure. Infrastructure is provisioned by Terraform under `infra`, CI/CD runs through Azure DevOps pipelines, and secrets/configuration are stored outside the repository. No service split, queue, cache, scheduler or additional runtime is introduced.

## Runtime and hosting
| Item | Decision | Why |
|---|---|---|
| Compute | Azure App Service for Linux using a custom Docker container | Simplest managed Azure runtime for one HTTP API; avoids AKS/Container Apps complexity not required by source behaviour. |
| Package | Spring Boot executable jar inside Docker image | Matches intake (`jar`, Docker) and keeps the deployable a single service. |
| HTTP | HTTPS-only public endpoint with platform TLS | Mirrors HTTPS redirection intent and uses Azure-managed TLS termination. |
| Scaling | Manual or platform autoscale rules configured per environment | Source has no async/background workload; no custom scaling logic is needed. |
| Health probe | `/health` | Preserves the source health endpoint and supports platform health checks. |

## Data stores
| Store | Azure service | Owner | Notes |
|---|---|---|---|
| Application relational database | Azure Database for PostgreSQL Flexible Server | Application | Holds `packages` and `sample_entities`; selected because source uses PostgreSQL/EF relational schema. |
| Schema migrations | Flyway migrations packaged with the app | Application | Initial migration mirrors EF migration for both tables and indexes. |
| Test/disposable databases | Stage 05 decides H2 vs Testcontainers PostgreSQL per test level | QA/test suite | Relational parity should use PostgreSQL-compatible behaviour where constraints/order matter. |

No NoSQL database, cache, blob storage, queue, event bus or search service is required by the discovered features.

## Secrets and configuration
| Configuration | Source equivalent | Azure location |
|---|---|---|
| Database URL/user/password or managed identity settings | `Database:ConnectionString` | Key Vault references and App Service application settings |
| JWT authority/audience/issuer/secret/HTTPS metadata | `Auth:*` | Key Vault references and App Service application settings |
| Spring profile/environment | `ASPNETCORE_ENVIRONMENT`/appsettings layering | App Service application settings |
| JVM timezone/locale | implicit source runtime settings | App Service application settings, fixed to UTC where observable |

Rules:
- No real secrets in source, migration artifacts, Terraform variables, pipeline YAML or logs.
- Terraform may define secret names/references, but values are provided by operators or secure pipeline variables.
- Startup must fail visibly when required production configuration is missing; do not silently fall back to in-memory persistence in deployed environments.

## Networking and trust boundaries
- Public ingress is only the App Service HTTPS endpoint.
- The database should not be publicly reachable when the selected Azure tier/networking allows private access.
- App Service outbound access to PostgreSQL, Key Vault and Azure Monitor is required.
- JWT validation may require outbound HTTPS to an issuer/JWK endpoint unless symmetric secret validation is configured.

## Environments
The exact environment list is still open from intake Q-001. The design supports at least:
| Environment | Purpose | Data |
|---|---|---|
| dev | Developer/integration validation | Disposable or shared non-production PostgreSQL |
| test | Parity/integration tests and release validation | Non-production PostgreSQL with synthetic data |
| prod | Production runtime | Production PostgreSQL and production identity provider |

If the human selects fewer or more environments, Terraform modules and pipelines should parameterise names, SKUs and secrets per environment without changing application architecture.

## CI/CD
Azure DevOps pipeline responsibilities:
1. Build with Maven on Java 21.
2. Run unit/integration/parity tests for the changed scope and later the full suite.
3. Enforce Spotless/google-java-format, JaCoCo line coverage >= 90%, and crap4java method score <= 8.
4. Build a Docker image after tests pass.
5. Publish the image to Azure Container Registry or another approved registry.
6. Run Terraform plan/apply only when explicitly approved for the target environment.
7. Deploy the App Service container and run smoke checks against `/health`, `/api/status` and selected parity endpoints.

## Observability
- Application logs use SLF4J/Logback and are collected by App Service diagnostics/Azure Monitor.
- Metrics and health use Spring Boot Actuator, with only required health exposure public.
- Alerts should cover service availability, failed health checks, database connectivity and authentication/configuration failures.
- Business events are limited to source-equivalent package registration/retrieval logs; no new audit store is introduced.

## Infrastructure risks and open questions
| ID | Risk / question | Impact | Proposed handling |
|---|---|---|---|
| Q-001 | Required Azure environments are unknown. | Terraform and pipeline stage topology cannot be final. | Default to dev/test/prod parameterisation until human confirms. |
| Q-014 | Identity provider and signing mode are unknown. | Security configuration cannot be fully provisioned. | Keep auth settings externalised and support both issuer/JWK and symmetric secret validation. |
| Q-017 | `/health` body contract may be externally consumed. | Actuator default output may not match source. | Preserve `/health` status/body through a compatibility endpoint if tests require it. |
| Azure service SKU/cost constraints unknown | App Service/PostgreSQL sizing may be too small or too large. | Use conservative non-production defaults and require human approval before production apply. |
