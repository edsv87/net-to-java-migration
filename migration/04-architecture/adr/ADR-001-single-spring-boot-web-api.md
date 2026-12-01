# ADR-001: Keep a single Spring Boot Web API that mirrors the source layers

- **Status:** accepted
- **Date:** 2026-12-01
- **Related:** F-001, F-003, F-004, F-006, F-007, F-008, F-009, F-010, C-001, C-002, C-003, C-006

## Context
The source is one ASP.NET Core Web API project with controllers, a package service, repositories, EF Core persistence and health/status endpoints. Intake selected Java 21, Spring Boot, Maven, jar packaging and custom architecture, but also stated that no service split or other architecture change was requested. Behaviour preservation is the primary guardrail.

## Options considered
1. **Plain / simplest option:** one Spring Boot Web MVC application with packages mirroring source responsibilities. Pros: preserves deployment and runtime shape, keeps HTTP contracts central, uses framework defaults, minimal operational overhead. Cons: does not create independent scaling boundaries.
2. **Split into multiple services:** separate package, sample and status services. Pros: independent deployability. Cons: not required by source behaviour, adds network/API failure modes and violates intake constraint.
3. **Event-driven or reactive redesign:** introduce messaging/reactive handlers. Pros: could support future scale. Cons: no source feature requires it and it would change error/order/transaction behaviour.

## Decision
Use a single Spring Boot Web MVC application with layered packages for runtime/configuration, HTTP API, package application rules, persistence, security, status/health and tests. The structure mirrors the source and uses Java/Spring conventions without adding service boundaries.

## Consequences
API contract preservation and parity testing are straightforward because request handling remains in one process. Operations deploy one containerized service. If future requirements need independent scaling or asynchronous processing, that must be a separate approved architecture change.
