# ADR-014: Inject a clock and a random source

- **Status:** accepted (approved by the human, 2026-11-20)
- **Date:** 2026-11-20
- **Related:** F-001, F-005, C-002, C-005

## Context
.NET reads `DateTime.UtcNow` directly and uses a static, non-thread-safe `Random` for tracking numbers. Tests for the generator's exhaustion rule (100 attempts) and for timestamps need deterministic time and numbers. Unit coverage of 90% and the CRAP gate depend on testable logic.

## Options considered
1. **Constructor-injected `java.time.Clock` and `java.util.random.RandomGenerator` (plain option).**
2. Static `Instant.now()` and `ThreadLocalRandom` calls inside the code.

## Decision
Option 1. The platform component provides a system UTC `Clock` and a `RandomGenerator` (the JDK default, thread-safe). Services and the status endpoint receive them through their constructors. Tracking numbers use the same range as .NET: integers from 10000 up to but excluding 99999.

## Consequences
- Deterministic tests for generator exhaustion, duplicates and timestamps.
- The thread-safety weakness of the shared `Random` in .NET disappears without changing visible behaviour.
- These are JDK types, not new abstractions.
- Option 2 rejected: it makes the exhaustion rule and timestamps hard to test.
