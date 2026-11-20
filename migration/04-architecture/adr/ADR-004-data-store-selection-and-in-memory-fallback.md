# ADR-004: Data store selection with an in-memory fallback

- **Status:** accepted (approved by the human, 2026-11-20)
- **Date:** 2026-11-20
- **Related:** F-013, F-012, Q-008, C-005

## Context
.NET chooses the store each time a context is created: PostgreSQL via an Npgsql connection string, or an in-memory store when the connection string is empty or contains `InMemory`. The human decided to preserve the fallback (Q-008). Tests and local runs rely on it.

## Options considered
1. **One `DataSource` bean chosen from configuration at startup (plain option).**
2. Spring profiles to switch stores (static, not driven by the value).
3. Drop the fallback and use Testcontainers everywhere.

## Decision
Option 1, in the platform component.
- Configuration keys: `database.url`, `database.username`, `database.password` (environment variables `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`).
- If `database.url` is blank, or contains the text `InMemory` (case-sensitive, as in .NET), the application uses an in-memory H2 database named `DefaultDb` in PostgreSQL compatibility mode. Hibernate creates the schema in that store (`create-drop`) and Flyway does not run.
- Otherwise it uses a pooled PostgreSQL connection and runs Flyway then validates the mapping (ADR-003).
- H2 is a runtime dependency (it must be in the shipped artifact for the fallback to exist).

## Consequences
- **Difference from .NET (approved):** the .NET key `Database:ConnectionString` holds an Npgsql keyword string (`Host=...;Database=...`). Java cannot use that format, so the key becomes a JDBC URL plus separate username and password. The password is kept out of the URL so it can come from the secret store. The `Database__ConnectionString` environment variable has no Java equivalent.
- **Difference:** Hibernate creates the unique index in the H2 store, but the EF in-memory provider does not enforce unique indexes. A duplicate that slips past the service check fails in Java and silently succeeds in .NET. The visible behaviour of the single-threaded cases is identical.
- A misconfigured environment still silently switches to a non-durable store, as in .NET. A startup log line names the store in use (approved addition): information level, "Using PostgreSQL data store" or "Using in-memory data store", with no URL or credentials. This makes a silent fallback visible.
- Option 2 rejected: it does not preserve the value-driven rule. Option 3 rejected: the human chose to keep the fallback.
