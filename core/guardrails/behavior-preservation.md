---
name: behavior-preservation
description: The Java system must behave like the .NET system unless a human approves a documented difference.
applyTo: ["**"]
---

# Guardrail: behaviour preservation

The migration is behaviour-preserving. The .NET code is the specification until a human says otherwise.

- Do not "improve" business rules, validation, calculations, error messages, ordering, rounding, time-zone handling or defaults while migrating.
- When you suspect a bug in the .NET code, **reproduce it** in Java and record it as a quirk (`Q-###`) in the inventory or `07-implementation/deviations.md`. A human decides whether to fix it.
- Every intentional difference (platform-forced or approved) is logged in `07-implementation/deviations.md` with: ID, feature, .NET behaviour, Java behaviour, reason, approver.
- Watch for silent semantic differences between C# and Java: numeric types and overflow, decimal rounding, string comparison and culture, date/time and time zones, collection ordering, null handling, serialization defaults, LINQ deferred execution, async scheduling. See the `dotnet-java-mapping` skill.
- A migrated feature is only "done" when a test demonstrates the behaviour defined in the test strategy.
