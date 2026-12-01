# ADR-002: Use PostgreSQL with Spring Data JPA and Flyway

- **Status:** accepted
- **Date:** 2026-12-01
- **Related:** F-001, F-006, F-007, F-008, F-009, F-010, C-004

## Context
The source uses EF Core, a PostgreSQL provider when a real connection string is supplied, an EF migration creating relational tables, required/max-length constraints, an index on sample names, a unique tracking-number index, and ordered/paged queries. Intake required the architecture stage to choose SQL or NoSQL based on source behaviour and fit.

## Options considered
1. **Plain / simplest option:** keep SQL/PostgreSQL and map EF Core to Spring Data JPA/Hibernate with Flyway migrations. Pros: preserves relational constraints, query semantics and existing PostgreSQL intent; minimal behavioural deviation. Cons: EF and JPA have different tracking/flush semantics that require tests.
2. **NoSQL document database:** store packages and sample entities as documents. Pros: managed Azure NoSQL options exist. Cons: uniqueness, relational-style paging/order and migration semantics would need new design decisions and compatibility work with no source requirement.
3. **In-memory/default-only persistence:** mimic the source fallback with in-memory storage. Pros: simple for local tests. Cons: not durable, not production-suitable and would drop PostgreSQL behaviour.

## Decision
Use PostgreSQL as the target data store, Spring Data JPA/Hibernate for ORM access, PostgreSQL JDBC for connectivity and Flyway for schema migrations. Deployed environments use Azure Database for PostgreSQL Flexible Server. Runtime schema generation is not the migration mechanism.

## Consequences
The schema can preserve source constraints and indexes. Flyway migrations must be derived from the EF migration and validated against PostgreSQL. JPA transaction and query semantics must be parity-tested, especially uniqueness races, paging, ordering, nullable values and UTC timestamps.
