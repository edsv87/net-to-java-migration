# ADR-013: Azure hosting with Terraform and GitHub Actions

- **Status:** accepted (approved by the human, 2026-11-20; hosting changed from the proposed App Service to Container Apps)
- **Date:** 2026-11-20
- **Related:** intake infrastructure decisions, Q-001, Q-002, Q-003, `infrastructure.md`

## Context
Intake decided: platform Azure, Terraform, Docker, GitHub Actions. No non-functional requirements beyond current behaviour (Q-002). The system is one stateless web API with one PostgreSQL database, two secret values (database password and the JWT secret) and no other integrations. The .NET system gives no hosting information, so the infrastructure mirrors what it needs: a web host, PostgreSQL, secrets, logs.

## Options considered
1. Azure App Service for Containers on a Linux plan.
2. **Azure Container Apps.**
3. Azure Kubernetes Service.

Data store: Azure Database for PostgreSQL Flexible Server in all cases.

## Decision
Option 2 (chosen by the human) with:
- **Compute:** one Azure Container Apps environment (virtual network integrated, logs to Log Analytics) and one Container App running the image: external ingress on port 8080, insecure connections disallowed, TLS terminated at the ingress, health probes on `/health`, a single replica with no scaling rules. A user-assigned managed identity is created before the app so the first revision can pull the image and read secrets.
- **Registry:** Azure Container Registry; the Container App pulls with the managed identity.
- **Database:** PostgreSQL Flexible Server, one database, TLS required. Network access is private through a VNet with a delegated database subnet, a delegated subnet for the Container Apps environment and a private DNS zone. Private access was proposed and kept after review; a public endpoint restricted by a firewall remains the simpler alternative if the human asks for it.
- **Secrets:** Azure Key Vault holding the database password and the JWT secret; the Container App reads them through Key Vault secret references using the managed identity. No secret in Terraform variables files, images or workflow logs.
- **Logs:** Log Analytics workspace attached to the Container Apps environment, receiving console logs. No Application Insights (the source has no telemetry).
- **Terraform:** `azurerm` provider with pinned versions; remote state in an Azure Storage account created once outside the configuration (documented in the runbook); one root module with a few small resource files; environment values via variables.
- **CI/CD:** GitHub Actions. Pull requests and pushes run the Maven verification and quality gates. Deployment is a manually triggered workflow that signs in to Azure with OpenID Connect (no stored credentials) and requires an approval environment; infrastructure `apply` is never automatic.
- **Local:** Docker Compose provides PostgreSQL (and optionally the application) for local runs; Testcontainers is used by the integration tests.

## Consequences
- Few moving parts, standard for a single API. Scaling rules and extra environments can be added through variables later.
- The human chose Container Apps (2026-11-20). Option 1 was the earlier proposal and remains a valid alternative. Option 3 rejected: operational weight without any need.
- Cost and SKU choices are left to variables with the smallest sensible defaults; the human confirms them before any apply.
