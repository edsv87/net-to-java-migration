# ADR-011: Publish an OpenAPI document (approved addition)

- **Status:** accepted (approved by the human, 2026-11-20)
- **Date:** 2026-11-20
- **Related:** F-015, Q-007, C-005

## Context
.NET has Swagger registration commented out, so no API description is published. The human approved publishing an OpenAPI document in the Java version, provided it describes the existing contract without changing behaviour.

## Options considered
1. **springdoc-openapi, document endpoint only (plain option).**
2. springdoc with the Swagger UI.
3. A hand-maintained OpenAPI file.

## Decision
Option 1: the springdoc API module generates the document at `/v3/api-docs`. No Swagger UI. The endpoint is open and can be switched off with a property (default on).
- It lists the three package endpoints and the two status endpoints with their status codes and body shapes. `/health` and the out-of-scope sample endpoints are not listed.
- Annotations are limited to what is needed to describe the existing responses (for example the `409` and `404` bodies). They do not change behaviour.
- A test verifies that the document contains the in-scope paths and no others.

## Consequences
- Clients and the test strategy get a machine-readable contract.
- One extra dependency, justified by the approved requirement.
- Option 2 rejected: the human asked for a document. Option 3 rejected: it would drift from the code.
