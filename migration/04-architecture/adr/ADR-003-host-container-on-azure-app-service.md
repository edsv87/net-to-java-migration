# ADR-003: Host the containerized API on Azure App Service with managed PostgreSQL

- **Status:** accepted
- **Date:** 2026-12-01
- **Related:** F-001, F-005, C-001, C-004, C-006

## Context
Intake requires Azure cloud, Docker, Terraform and Azure DevOps pipelines. The application is a single HTTP API with no queues, background jobs, cache or multi-service topology. Infrastructure should be sufficient for the discovered behaviour without over-engineering.

## Options considered
1. **Plain / simplest option:** Azure App Service for Linux running a custom Docker container, Azure Database for PostgreSQL Flexible Server, Key Vault/app settings and Azure Monitor. Pros: managed, simple, fits one web API, supports Docker and health checks. Cons: less flexible than Kubernetes for complex service meshes or advanced scheduling.
2. **Azure Kubernetes Service:** run the container in AKS. Pros: high flexibility. Cons: operationally heavy and unjustified for one service.
3. **Azure Container Apps:** run the container in a serverless container environment. Pros: good for event-driven/autoscaled container workloads. Cons: source has no event workload; App Service is simpler for a conventional web API.

## Decision
Use Azure App Service for Linux with a custom Docker image for the API, Azure Database for PostgreSQL Flexible Server for data, Azure Key Vault/app settings for secrets/configuration, Azure Monitor/Log Analytics for observability, Terraform for provisioning and Azure DevOps for CI/CD.

## Consequences
The infrastructure remains simple and source-aligned. Terraform and pipelines must parameterise environments, SKUs, secrets and deployment approvals. If later requirements demand Kubernetes-specific features or event-driven scaling, a new ADR is required.
