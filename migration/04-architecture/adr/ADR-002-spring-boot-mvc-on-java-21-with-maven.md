# ADR-002: Spring Boot with Spring MVC on Java 21, built with Maven

- **Status:** accepted (approved by the human, 2026-11-20)
- **Date:** 2026-11-20
- **Related:** F-015, intake target decisions, C-005

## Context
Intake fixed Java 21, Spring Boot and Maven (Maven is also required by the CRAP tool). The source is a controller-based ASP.NET Core API using synchronous-looking `async` code over a relational database.

## Options considered
1. **Spring MVC (servlet stack) with blocking calls (plain option).**
2. Spring WebFlux (reactive).
3. A non-Spring framework.

## Decision
Spring Boot with Spring MVC on the default embedded servlet container, Java 21, one Maven module (`com.example.aitoolkit:aitoolkit-api`, base package `com.example.aitoolkit`, jar packaging).

- The .NET `async`/`await` code is a request/response flow with one database call at a time. It maps to plain blocking code. Virtual threads are not enabled; they are an optimisation with no measured need (no-over-engineering guardrail).
- The exact Spring Boot version is the newest stable release that supports Java 21 at implementation time. Task T-001 verifies it on Maven Central and pins it through the Spring Boot parent/BOM. No version is chosen here to avoid guessing.
- Other dependencies come from the framework BOM wherever possible.

## Consequences
- Matches the layered, blocking design of the source. Simple to test with MockMvc and Testcontainers.
- Option 2 rejected: reactive adds complexity and changes the programming model with no requirement for it.
- Upgrading Java later is a normal Maven change.
