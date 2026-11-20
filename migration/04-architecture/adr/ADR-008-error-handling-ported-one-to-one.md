# ADR-008: Port error handling and exception semantics one to one

- **Status:** accepted (approved by the human, 2026-11-20)
- **Date:** 2026-11-20
- **Related:** F-001 to F-004, F-011, C-001, C-002

## Context
Each .NET action catches exceptions and maps them to `{error, details}` responses; there is no global handler. The mapping depends on the exception type and, for one case, on the message text containing `unique`. Per-action `500` messages differ ("registering the package", "retrieving the package", "retrieving packages"). The service uses `ArgumentException` for bad format and `InvalidOperationException` for duplicates and generator exhaustion.

## Options considered
1. **Port the structure: service throws `IllegalArgumentException` / `IllegalStateException` with the same messages, each controller method has its own try/catch with the same mapping (plain option).**
2. A global `@ControllerAdvice` with typed domain exceptions.

## Decision
Option 1.
- `IllegalArgumentException` with message "Invalid tracking number format. Expected format: PKG-XXXXX" maps to `400` `{error: "Invalid tracking number format", details: <message>}`.
- `IllegalStateException` whose message contains `unique` maps to `409` `{error: "Tracking number must be unique", details: <message>}`. This includes the generator-exhaustion message, exactly as in .NET (inventory F-001 Q2).
- Any other exception maps to `500` with the per-endpoint fixed message and `details: null`.
- Messages that tests assert on are kept verbatim.
- Only framework-originated errors go through the advice from ADR-007.

## Consequences
- Parity is easy to review against the source. The text match is a known quirk that is ported, not fixed (behaviour-preservation guardrail). A human can approve a cleaner design later.
- Option 2 rejected: the per-endpoint messages and the text-based mapping would need extra exception types and context passing, which is more design than the behaviour needs.
