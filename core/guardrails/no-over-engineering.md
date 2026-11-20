---
name: no-over-engineering
description: Hard stop against speculative design, premature optimisation and unjustified patterns.
applyTo: ["**"]
---

# Guardrail: no over-engineering

**Stop and justify before you do any of the following.** If the justification is not in the inventory, requirements, constraints, or a measurement, do not do it.

- Introducing a design pattern, abstraction layer, base class, generic framework or plug-in mechanism.
- Splitting into multiple deployables or services, or adding messaging, event sourcing, CQRS, caching, reactive programming or custom thread management.
- Adding an interface with a single implementation that does not sit on an external boundary.
- Adding a dependency that the framework or JDK already covers.
- Making something configurable, extensible or "future-proof".
- Optimising for performance without a measured shortfall against a stated requirement.

## Required behaviour
- Make an **initial assessment first**: build the straightforward version that mirrors the source behaviour, then review for problems that evidence shows.
- When a pattern is chosen, write one sentence: *problem it solves here*, *simpler alternative*, *why the alternative fails*. Architectural choices go to an ADR.
- Prefer deleting code to generalising it.
- A reviewer who finds an unjustified pattern removes it or raises a finding. It is not "good enough to leave".
