---
id: T-029
title: Terraform Container App
owner: devops-engineer
status: todo
wave: 3
parallel: true
depends_on: [T-003, T-025, T-026, T-027, T-028]
traces: [I-06]
---

# T-029: Terraform Container App

## Goal
The Container App that runs the application image, with identity, secrets, probes and settings.

## Scope
- In scope:
  - Container App: external ingress on port 8080 with insecure connections disallowed, the user-assigned identity, registry configuration, one replica, liveness, readiness and startup probes on `/health`
  - Environment variables: `DATABASE_URL`, `DATABASE_USERNAME`, `AUTH_AUTHORITY`, `AUTH_AUDIENCE`, `AUTH_ISSUER`, `AUTH_REQUIRE_HTTPS_METADATA`, `OPENAPI_ENABLED`; Key Vault secret references for `DATABASE_PASSWORD` and `AUTH_SECRET`; `SPRING_PROFILES_ACTIVE` unset; `AUTH_LOCAL_ANONYMOUS_ACCESS` and `SECURITY_HTTPS_PORT` never set
  - Image reference from a variable (tag, never `latest`)
- Out of scope:
  - Deployment automation (T-030)

## Inputs
- `migration/04-architecture/infrastructure.md` I-06 and section 4
- `migration/04-architecture/adr/ADR-006-*.md`, `ADR-012-*.md`

## Approach notes
- A test of the variable names against the contract in `infrastructure.md` section 4 is part of the DoD.
- The application defaults for `AUTH_SECRET`, `AUTH_AUTHORITY`, `AUTH_ISSUER` and `DATABASE_PASSWORD` are public .NET placeholders (T-006 decision). They must always be overridden here from Key Vault (secret references) or the variables, never left to the defaults.
- `DATABASE_URL` uses the private DNS name of the server with TLS required.

## Definition of done
- [ ] Environment variable names exactly match `infrastructure.md` section 4
- [ ] The forbidden settings (`AUTH_LOCAL_ANONYMOUS_ACCESS`, `SECURITY_HTTPS_PORT`, `SPRING_PROFILES_ACTIVE=local`) do not appear anywhere in `infra/`
- [ ] Secrets are references to Key Vault, not values
- [ ] The image tag is a required variable
- [ ] `terraform fmt -check -recursive` passes in `infra/`
- [ ] `terraform validate` passes (providers initialised without a backend)
- [ ] Provider and module versions are pinned; no secret value in code, variables files or outputs
- [ ] Every new variable and output is described, and new settings appear in `infra/README.md` (or the task notes if the README does not exist yet)
- [ ] Nothing was applied to any environment
- [ ] Execution log below is filled in

## Execution log
(Filled in by the executor: what was done, decisions, deviations, commands run, results.)
