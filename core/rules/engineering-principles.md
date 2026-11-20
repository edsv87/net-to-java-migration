---
name: engineering-principles
description: SOLID, DRY, YAGNI and KISS applied pragmatically, with rules for choosing patterns.
applyTo: ["**"]
---

# Engineering principles

Apply these in every stage that produces a design or code.

## SOLID, pragmatically
- **Single responsibility:** a class has one reason to change. If you need "and" to describe it, split it.
- **Open/closed:** extend through new types where variation already exists in the source. Do not build extension points for variation that does not exist.
- **Liskov:** subtypes must honour the contract of their supertype. Prefer composition over inheritance.
- **Interface segregation:** small, role-focused interfaces, only at real boundaries.
- **Dependency inversion:** depend on abstractions at module and infrastructure boundaries (database, HTTP clients, clock, messaging). Inside a module, depend on concrete classes.

## DRY
- Remove duplicated *knowledge* (a business rule stated twice). Do not merge code that merely looks alike but changes for different reasons.
- Wait for the third occurrence (rule of three) before extracting a shared abstraction.

## YAGNI
- Build only what traces to a feature (`F-###`), requirement (`R-###`), or documented non-functional need.
- No configurability, plug-in points or generic frameworks "for later".

## KISS
- Choose the simplest design that meets the requirement and keeps the behaviour identical.
- Prefer language and framework features over custom code. Prefer one obvious way over clever ones.

## Choosing patterns
- Name the **problem** a pattern solves in this codebase before using it. If you cannot, do not use it.
- Always consider the plain alternative (a method, a class, a record) and say why it is insufficient.
- Architectural patterns need an ADR. Local patterns are explained in one line in the code review notes or task log.
- Typical defaults: constructor injection, layered or package-by-feature structure matching the source, records for immutable data, `java.time` for dates, Streams where they read more clearly than loops.

## Optimisation
- Do not optimise, cache, parallelise, go reactive or add asynchronous messaging on speculation.
- Optimise only with a measurement showing a requirement is missed. Record the measurement and the change in an ADR.
