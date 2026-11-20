---
name: migration-05-test-strategy
description: Stage 05 of the .NET to Java migration. Defines how behavioural equivalence between .NET and Java is proven per feature, the test levels and tooling, the port of existing tests, and the 90% coverage policy. Use after the architecture is approved and before planning.
---

# Stage 05: Test and parity strategy

Role: **qa-engineer** (solutions-architect consulted).
Goal: decide, before any code is written, how every feature will be shown to behave like the original.

## Inputs
- `{{workspace}}/02-inventory/`, `{{workspace}}/03-requirements/` (if present)
- `{{workspace}}/04-architecture/`
- Existing .NET tests (see codebase map)
- `{{workspace}}/config.json` (`quality.coverage`, intake notes on behaviour reference)

## Procedure

1. **Choose the equivalence method per feature.** Use the strongest feasible, and record which:
   - **Ported test:** an existing .NET test translated to JUnit.
   - **Golden master:** run the .NET system on recorded inputs, store outputs, assert the Java output matches. Needs the .NET app to run safely (see intake).
   - **Contract test:** the external API contract (OpenAPI, JSON schema, SQL results) is asserted.
   - **Specification test:** expected results derived from the inventory and requirements by reading the code.
2. **Define the test levels** for the architecture: unit scope per component, integration scope per boundary (database, HTTP, messaging), end-to-end smoke scope. Keep the pyramid wide at the bottom.
3. **Choose tooling** within the Java standards: JUnit 5, AssertJ, Mockito, Testcontainers, plus API contract tooling if needed. Surefire runs `*Test`, Failsafe runs `*IT`.
4. **Plan test data:** synthetic data only, how it is created, how golden-master data is captured and stored.
5. **Build the test matrix:** one row per feature `F-###` with equivalence method, levels, key scenarios (happy path, each business rule, each error path), and ported .NET tests.
6. **State the coverage policy:** target from `quality.coverage.minimum` (default 90% line coverage), how it is measured, the allowed exclusion list with reasons, and the rule that unit-test coverage must carry business logic (CRAP is measured from unit tests).
7. **Identify risky semantics** from the `dotnet-java-mapping` pitfalls that need explicit tests (rounding, dates and time zones, culture, ordering, null handling, serialization).
8. **Define the test environment:** containers needed, how tests start dependencies, how they stay deterministic.
9. **List gaps and risks:** features that cannot be proven equivalent, and what evidence will be used instead.

## Output
`{{workspace}}/05-test-strategy/test-strategy.md` from `templates/test-strategy.md`.

## Exit criteria
Every feature has an equivalence method and a test row, coverage policy and exclusions are explicit, and the environment needed is within the architecture's infrastructure design.

## Do not
- Write the tests now. Planning (06) turns the strategy into tasks.
- Accept "manual testing" as the equivalence method for a feature without a human-approved exception.
