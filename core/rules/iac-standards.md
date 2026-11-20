---
name: iac-standards
description: Standards for infrastructure as code, containers and CI definitions.
applyTo: ["**/*.tf", "**/infra/**", "**/Dockerfile", "**/docker-compose*.yml", "**/.github/workflows/**"]
---

# Infrastructure as code standards

The tooling comes from `config.json` (`infra.*`). Defaults: Terraform, Docker, GitHub Actions.

- All infrastructure the application needs is described in code under the configured `paths.infra` directory. No manual console steps.
- Derive scope from `04-architecture/infrastructure.md`. Do not add platforms the architecture did not call for.
- Pin tool, provider, base image and action versions. Never use `latest`.
- Parameterise by environment through variables. No environment-specific values or secrets in code.
- Secrets are referenced from the platform secret store. Nothing sensitive in code, state examples, images, or CI logs.
- Containers: multi-stage build, non-root user, minimal runtime image, health check, configuration through environment variables.
- Provide a local environment (for example Docker Compose) that starts the application's dependencies, so integration tests and developers use the same setup.
- Keep modules small and named for what they provide. Do not build a generic module library.
- Validate in the task: format check, validate, image build, workflow lint where available. Do not apply to real environments.
- Document each environment variable and output in the runbook.
