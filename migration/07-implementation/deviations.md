# Deviations from the .NET behaviour

Every intentional difference between the Java system and the .NET system is recorded here. A difference is only allowed when a human approved it. Status values: `planned` (approved, not implemented yet), `implemented` (done, with the task and the test that proves it), `withdrawn`.

Source of the planned entries: `04-architecture/architecture.md` section 9 (approved 2026-11-20) and the stage 05 deviations D-1 to D-6 (`05-test-strategy/test-strategy.md` section 11, approved 2026-11-23).

| ID | Feature | .NET behaviour | Java behaviour | Reason | Approver | Status | Task and test |
|---|---|---|---|---|---|---|---|
| DEV-01 | F-012, F-013 | Database setting is an Npgsql keyword connection string (`Database:ConnectionString`) | JDBC URL plus separate username and password (`database.url`, `database.username`, `database.password`) | the Java driver cannot read the Npgsql format; the password stays out of the URL so it can come from the secret store | human, 2026-11-20 | implemented | T-006 `PropertiesBindingTest`; T-007 `DataStoreConfigurationTest`, `DataStoreInMemoryIT`, `DataStorePostgresIT` |
| DEV-02 | F-013 | The in-memory store does not enforce the unique index on the tracking number | The in-memory fallback (H2) enforces it; a duplicate that passes the service check fails with `500` | database engine difference | human, 2026-11-20 | implemented | T-008 `PackageRepositoryH2IT` (`rejectsADuplicateTrackingNumber`) |
| DEV-03 | F-008 | No switch to turn authentication off | Optional local anonymous mode: only with the `local` profile and the flag, off by default; startup fails otherwise; the creator is `System`; a warning is logged | no identity provider yet (Q-003), ADR-006 | human, 2026-11-20 | planned | T-017 |
| DEV-04 | F-015 | No API description is published (Swagger disabled) | An OpenAPI document is published at `/v3/api-docs` | approved addition Q-007, ADR-011 | human, 2026-11-20 | planned | T-018 |
| DEV-05 | F-015 | The framework adds no security headers | Spring Security adds its standard response headers | framework default, not part of the contract | human, 2026-11-20 | planned | T-016 |
| DEV-06 | F-001 to F-004, F-014 | `IPackageService` interface, class `Package`, repository `UpdateAsync` | No service interface, class `PackageEntity`, `UpdateAsync` not ported (it is never called) | simplicity guardrail; `Package` clashes with `java.lang.Package` | human, 2026-11-20 | implemented | T-008 `PackageRepositoryH2IT`; T-012 `PackageServiceTest` (concrete `PackageService`, no `updateAsync`) |
| DEV-07 | F-013 | No startup message says which data store is used | A startup log line names the store (no URL or credentials) | makes a silent fallback visible | human, 2026-11-20 | implemented | T-007 `DataStoreConfigurationTest`, `DataStoreInMemoryIT`, `DataStorePostgresIT` |
| DEV-08 | F-010 (D-1) | The `$` and `$.<property>` entries of the validation error for malformed JSON or a value of the wrong type carry the .NET parser text | Same key and structure; the text is Java parser text | the text comes from the .NET JSON library | human, 2026-11-23 | implemented | T-015 `ApiErrorAdviceTest` (`reportsMalformedJsonUnderDollarAndAsAMissingBody`, `reportsAWrongTypeUnderThePathOfTheProperty`), `FrameworkErrorsIT`; replay in T-019 |
| DEV-09 | F-008 (D-2) | `WWW-Authenticate: Bearer error="invalid_token", error_description="<.NET text>"` | `error="invalid_token"` without the `error_description` text | the text comes from the .NET token library | human, 2026-11-23 | planned | T-016, T-019 |
| DEV-10 | F-015 (D-3) | `HEAD` and `OPTIONS` on existing routes answer `405` | Spring answers them natively | framework behaviour; no known client depends on it | human, 2026-11-23 | implemented | T-015 `ApiErrorAdviceTest` (`keepsTheSpringAnswerForHeadOnAnExistingRoute`, `keepsTheSpringAnswerForOptionsOnAnExistingRoute`); replay in T-019 |
| DEV-11 | F-004 (D-4) | With the in-memory provider, negative `skip` returns everything and negative `take` returns `[]` | Negative `skip` or `take` gives `500` with every store (as PostgreSQL does) | one rule for both stores | human, 2026-11-23 | planned | T-008, T-020 |
| DEV-12 | F-015 (D-5) | JSON `Content-Type` is `application/json; charset=utf-8` | `application/json` without the charset suffix | Spring default | human, 2026-11-23 | implemented | T-010 `JsonAndRoutingTest` (`answersWithJsonWithoutACharsetSuffix`); T-014 `StatusAndHealthIT` (`answersJsonWithoutACharsetOnTheWire`); replay in T-019 |
| DEV-13 | F-015 (D-6) | `Server`, `Transfer-Encoding` and `Content-Length` behaviour of Kestrel | Not compared; the servlet container behaves differently | not part of the contract | human, 2026-11-23 | planned | T-019 |
| DEV-14 | F-008, F-012, F-013 | `appsettings.json` ships placeholders as live defaults: an authority and issuer on a placeholder host, a placeholder symmetric signing secret and a database connection string with a password | The same placeholders are kept as the Java defaults | human decision 2026-11-23: keep the placeholders as defaults; the real values are injected at deployment from Key Vault | human, 2026-11-23 | withdrawn (no difference) | T-006 |

## Quirks preserved on purpose
These are .NET behaviours that look like defects. They are reproduced, not fixed (behaviour-preservation guardrail). They are not deviations.

| Quirk | Where |
|---|---|
| The tracking-number generator checks at most 99 candidates, never produces `PKG-99999` or numbers below `PKG-10000` | F-001 |
| Running out of generation attempts is reported as `409` because the message contains the word `unique` | F-001, F-011 |
| Non-ASCII decimal digits are valid in tracking numbers | F-001 (Q-017) |
| An empty `unique_name` claim gives an empty creator name, not `System` | F-001, F-008 |
| A check-then-insert race between concurrent duplicates can end in `500` instead of `409` | F-001, F-014 |
| The service-level format check accepts a final newline (`$` matches before it), while the DTO rule rejects it; not reachable through HTTP. Pinned by `PackageServiceTest.acceptsFiveDecimalDigitsOfAnyScript` | F-001 (inventory Q7) |
