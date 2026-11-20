# ADR-006: Optional anonymous access for local runs and tests

- **Status:** accepted (approved by the human, 2026-11-20)
- **Date:** 2026-11-20
- **Related:** F-008, F-009, Q-003, C-004

## Context
No identity provider exists yet (Q-003). The human asked to consider anonymous authentication for local runs and testing. The .NET tests achieve something similar by replacing authentication with a handler that accepts every request. In .NET itself there is no such switch.

## Options considered
1. **Do nothing (plain option):** local users generate a token signed with the configured development secret.
2. **A local-only switch that turns off the authentication requirement.**
3. Always-on anonymous access in non-production environments, controlled by environment name.

## Decision
Option 2, kept small:
- Property `auth.local-anonymous-access` (default `false`).
- It is honoured only when the Spring profile `local` is active. If it is `true` while any other profile is active (including none), the application refuses to start with a clear message. This makes it impossible to enable in the Azure deployment.
- When active, every request is allowed without a token. Creator name resolves to `System` (the anonymous principal's name is never used).
- The local Docker Compose file and the `local` profile enable it. Terraform, the Dockerfile and the Azure app settings never set it.
- Automated tests do not use this switch: they use signed test tokens or mock JWTs, so authentication behaviour stays testable (this also fixes the gap in the .NET tests, where "without auth" cases cannot pass).
- The deviation is logged in `07-implementation/deviations.md` when implemented, with the approval recorded.

## Consequences
- Easier local runs without an identity provider, with a guard against accidental use in deployed environments.
- Anonymous mode makes `POST /api/packages` writable by anyone locally. Acceptable for a developer machine only.
- If the human prefers to avoid any switch, option 1 works (a token signed with the development secret) and this ADR is withdrawn without affecting the rest of the design.
- Option 3 rejected: environment names are not a safe guard.
