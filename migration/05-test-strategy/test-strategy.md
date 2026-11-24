# Test and parity strategy

Status: complete. The amendments (section 10) and deviations (section 11) were approved by the human on 2026-11-23 and are applied to the stage 04 documents.

## 1. Principles
- **Equivalence means the same observable HTTP behaviour:** status code, media type, the headers that matter (`Location`, `WWW-Authenticate`, `Allow`, redirect `Location`), and the body, after normalising values that are random or time-based (generated tracking numbers, `traceId`, timestamps, host and port).
- **Order of preference:** golden master (recorded .NET behaviour replayed against Java) first, then ported .NET tests, then specification tests derived from the code, then contract tests for the OpenAPI addition. Manual testing is not accepted as proof for any feature.
- **Evidence beats inference.** Section 2 replaces the `inferred` statements of the inventory with observations from a real run of the .NET application.
- **Test at the lowest level that proves the behaviour.** Business rules live in unit tests; HTTP contract details are proven by the replay harness and a few integration tests.
- **Authentication is testable in Java.** The .NET tests replace authentication with a handler that accepts every request, so all 4 of their "without auth" tests fail. Java tests use real signed test tokens, so unauthenticated and invalid-token behaviour is proven.

## 2. Reference run (evidence from the .NET application)
**What was done (2026-11-23).** The committed .NET source was copied with `git archive` to a scratch folder outside the repository (`source/` untouched), built there and run in `Production` mode on `127.0.0.1:5099` with random throwaway secrets. A disposable PostgreSQL 16 container (`postgres:16-alpine`, schema created from the EF migration SQL) was used for the database scenario and removed afterwards. No real identity provider, secret or shared environment was contacted: the authority was an unreachable local address or empty.

**Files.** `reference-run/probe.mjs` (the probe, runnable with Node: `node probe.mjs <scratch-copy-of-source> --postgres`) and `reference-run/results.json` (107 recorded probes with status, headers and bodies; tokens and secrets are not stored).

| Scenario | Configuration | Probes |
|---|---|---|
| A | in-memory store, symmetric secret, unreachable authority | 81: registration, validation, tracking, by-id, paging, status, health, framework errors, 20 token variations |
| B | in-memory store, secret, no authority | 2 |
| C | HTTPS port configured | 4 (redirection) |
| D | PostgreSQL | 14 incl. negative paging, 20 concurrent duplicates, database stopped |
| E | 96-byte secret | 6 (all HMAC algorithms, claim precedence) |

### Findings
| ID | Observation (evidence) | Feature | Effect on Java |
|---|---|---|---|
| RR-01 | Validation failures return `400`, `application/problem+json`, body `{type: "https://tools.ietf.org/html/rfc9110#section-15.5.1", title: "One or more validation errors occurred.", status: 400, errors: {<PropertyName>: [<messages>]}, traceId}`. Keys are PascalCase property names. Messages: `Tracking number must follow format: PKG-XXXXX`, `Origin warehouse is required`, `Final destination is required` (also for empty, whitespace-only and `null`), and `The field OriginWarehouse must be a string or array type with a maximum length of '200'.` (A.006, A.013 to A.017, A.019). Exactly 200 characters is accepted (A.018) | F-010 | replicate keys and messages |
| RR-02 | Body binding failures add extra keys: `$` (a .NET parser message), `createDto` (`The createDto field is required.`), `""` for an empty body (`A non-empty request body is required.`), `$.originWarehouse` for a wrong field type (A.022, A.023, A.025). Unsupported content type returns `415` `application/problem+json` with `type` `.../rfc9110#section-15.5.16`, title `Unsupported Media Type`, no `errors` (A.024) | F-010, F-015 | replicate structure and keys; parser message text cannot be identical (D-1) |
| RR-03 | JSON input is case-insensitive (`OriginWarehouse` accepted), unknown properties are ignored, and the status is always `Created` even if the body says otherwise (A.020, A.021) | F-001, F-015 | Jackson settings in ADR-007 confirmed |
| RR-04 | Tracking number: empty string means "generate" (A.007); whitespace, lowercase and a trailing newline are `400` (A.008, A.009, A.012); **fullwidth and Arabic-Indic digits are accepted** and stored as given (A.010, A.011) | F-001 | the Java pattern must accept Unicode decimal digits, not only `0-9` (A-07, Q-017) |
| RR-05 | `201` response: `Location: http://<host:port>/api/Packages/track/<number>` (absolute, controller name capitalised, non-ASCII percent-encoded), `application/json; charset=utf-8`, camelCase fields, `shipmentReference` written as `null`. `createdAt` is ISO UTC with `Z` and up to 7 fractional digits (`...08:19:28.4887408Z`); read back from PostgreSQL it has 6 (`...08:20:11.916548Z`) (A.003, D.006) | F-001, F-014, F-015 | custom timestamp format (A-05), absolute `Location` |
| RR-06 | Duplicate tracking number: `409` `{"error":"Tracking number must be unique","details":"Tracking number must be unique"}` (A.005). 20 concurrent registrations of one number on PostgreSQL: exactly one `201`, the rest `409`, and in one of two runs one `500` `{"error":"An error occurred while registering the package","details":null}` (D.burst) | F-001, F-014 | race confirmed; tests assert "exactly one `201`, every other response is `409` or `500`" |
| RR-07 | Track: `404` body `{"error":"Package not found","details":"No package found with tracking number: <n>"}`; lookup is case-sensitive (A.032); path casing is ignored (A.030); trailing slash is accepted (A.031, A.049); bad, garbage or expired tokens are ignored on this public endpoint (A.028, A.029) | F-002, F-009, F-015 | confirms ADR-005 token handling; routing needs trailing-slash tolerance (A-04) |
| RR-08 | Get by ID: unknown and negative ids give `404` with the error body; non-integer, decimal and overflowing ids give `404` with an empty body (A.035 to A.039) | F-003 | route emulation (A-04) |
| RR-09 | List: newest first; `take` capped at 100 (100 of 113, A.050); `take=0` and `skip=99999` give `[]`; non-numeric `skip`/`take` give `400` problem body with key `skip`/`take` and message `The value 'abc' is not valid.`. **Negative values depend on the store:** in-memory `skip=-1` returns the full list and `take=-1` returns `[]`; PostgreSQL returns `500` `{"error":"An error occurred while retrieving packages","details":null}` for both (A.043 to A.049, D.007 to D.009) | F-004, F-013 | Java rejects negatives with `500` (matches PostgreSQL); in-memory difference is D-4 |
| RR-10 | Status body `{"status":"Running","timestamp":"<iso>","version":"1.0.0"}`; ping `{"message":"pong"}` (A.051, A.052) | F-005, F-006 | normalise the timestamp |
| RR-11 | Health: `200`, `Content-Type: text/plain` (no charset), body `Healthy`; with the database stopped `503`, `Unhealthy`; both carry `Cache-Control: no-store, no-cache`, `Pragma: no-cache`, `Expires: Thu, 01 Jan 1970 00:00:00 GMT` (A.053, D.012) | F-007 | exact media type and headers (A-06) |
| RR-12 | Database stopped: track and register give `500` with the fixed messages and an error log (D.013, D.014) | F-011, F-016 | matches ADR-008 |
| RR-13 | Framework errors: unknown path `404` empty body; wrong method `405` empty body with `Allow: GET, POST`; `OPTIONS` and `HEAD` on existing paths are also `405` (A.054 to A.059) | F-015 | `HEAD`/`OPTIONS` differ in Spring (D-3) |
| RR-14 | `401` has an empty body and `WWW-Authenticate: Bearer` (no token or unsupported scheme) or `Bearer error="invalid_token"` with an optional `error_description` for rejected tokens, for example `The audience 'other' is invalid` or `The token has no expiration` (A.001, A.002, A.063 to A.081) | F-008 | replicate the header form; description text is D-2 |
| RR-15 | Token rules with a secret: HS256 and HS384 accepted; wrong signature, issuer or audience rejected; audience as an array containing the right value accepted; `exp` required; clock skew 5 minutes in both directions (expired 2 min ago and `nbf` +2 min accepted, expired 6 min ago and `nbf` +10 min rejected); `alg: none` rejected; lowercase `bearer` accepted; token in the query string and `Basic` scheme give `401` (A.060 to A.081) | F-008 | decoder requirements (A-02) |
| RR-16 | **HS512 is rejected with a 48-byte secret and accepted with a 96-byte secret** (A.062, E.003): the algorithm is allowed, but the key must be at least 512 bits for HS512 (cause inferred from the key-size dependence) | F-008 | decoder must support the HMAC family with that key-size rule (A-02) |
| RR-17 | **With a secret configured, tokens validate even when the authority is unreachable (scenario A) or absent (scenario B).** This resolves Q-009 | F-008 | decoder creation never depends on the authority when a secret is set |
| RR-18 | **The creator name comes only from the `unique_name` claim.** `name`, `sub`, `preferred_username` and the long claim-type URI all give `System`; with `name` and `unique_name` the latter wins; **an empty `unique_name` gives an empty creator, not `System`** (A.060 to A.076, E.004 to E.006; read from the success log line because the name is stored but never returned) | F-001, F-008 | ADR-005 said `name`; correction A-01 |
| RR-19 | HTTPS redirection happens only when an HTTPS port is configured. Then every HTTP request (GET, POST, `/health`) gets `307` with `Location: https://<host>:<port><path>`; `X-Forwarded-Proto: https` is ignored by default (scenario C). With no port configured the app serves plain HTTP (scenario A) | F-015 | ADR-012 said "default on"; correction A-03 |

## 3. Test levels
| Level | Scope | Runs in | Naming |
|---|---|---|---|
| Unit | one class, collaborators mocked at real boundaries (repository, clock, random) | Surefire, `test` phase | `*Test` |
| Slice | web layer with MockMvc (controllers, advice, validation, routing, security rules) without a database or container, and configuration binding | Surefire, `test` phase | `*Test` |
| Integration | full Spring context with the in-memory fallback store, or with Testcontainers PostgreSQL | Failsafe, `verify` phase | `*IT` |
| Parity replay | the recorded .NET cases replayed against the Java application, comparing normalised responses | Failsafe | `*ParityIT` |
| Smoke | the built container starts and answers `/health` and `/api/status/ping` | CI only | script |

Slice tests are named `*Test` on purpose: crap4java only counts coverage from the `test` phase, so controller, advice and security logic must be reachable from fast tests to keep CRAP honest.

## 4. Tooling
JUnit 5, AssertJ, Mockito, Spring Boot test support (`MockMvc`, `@SpringBootTest`, `spring-security-test`), Testcontainers PostgreSQL 16, Hibernate Validator for DTO tests, a Logback list appender for log assertions, a JSON comparison helper written in the test sources (about 40 lines: normalisation and comparison of recorded cases). Real HMAC-signed JWTs are built in tests with the Nimbus library that already ships with Spring Security. OpenAPI document tests parse JSON. No other tooling.

## 5. Test data and the golden-master mechanism
- **Test data is synthetic** and created by builders in the tests. No production data.
- **Golden master = a declarative case file replayed by Java.** Today `probe.mjs` holds the cases inline and records the .NET answers. The first QA task refactors it into `reference-run/cases/*.json` (requests, token recipes such as `{alg, claims, secretBytes}`, expectations normalised) so that the same case file is (a) run against the .NET app to record `expected` and (b) replayed by the Java parity test. The Java side never needs a token or secret stored on disk.
- **Normalisation rules:** replace generated tracking numbers (`PKG-\d{5}` created by the generator) with `<generated>`, `traceId` with `<trace>`, ISO timestamps with `<timestamp>` plus a format check (up to 7 fractional digits, `Z`), host and port in `Location` with `<base>`; ignore `Server`, `Transfer-Encoding`, `Content-Length` and the charset suffix of JSON media types (D-5).
- **Capture procedure:** run the .NET application from a scratch copy of `source/` (never in place), with the in-memory store for most cases and a disposable PostgreSQL container for paging, concurrency and unhealthy cases; commit the recorded expectations under `java/src/test/resources/parity/`. Re-recording is a deliberate, reviewed action.
- **Non-deterministic cases** (concurrent duplicates, random numbers) assert properties, not exact bodies.

## 6. Feature test matrix
Ported tests are the .NET tests that are in scope (24). The 6 `SampleControllerTests` are out of scope.

| Feature | Method | Levels | Key scenarios | Ported .NET tests |
|---|---|---|---|---|
| F-001 Register | golden master + ported + specification | unit, slice, integration, parity | success with generated and custom number; defaults (`Created`, `CreatedBy` fallback); generator range 10000 to 99998 and exhaustion at the 100th candidate (deterministic `RandomGenerator`); duplicate `409`; concurrent duplicates; `Location` form; all rows of RR-01 to RR-06 | `PackageServiceTests` x5 (register), `PackageRegistrationTests` x6 (register) |
| F-002 Track | golden master + ported | unit, slice, parity | found, not found, case sensitivity, public access with bad token, routing tolerance | `GetPackageByTrackingNumberAsync_*` x2, `TrackPackage_*` x2 |
| F-003 Get by ID | golden master + specification | unit, slice, parity | found, unknown, negative, non-integer, decimal, overflow, `401` | `GetPackageByIdAsync_ExistingPackage_ReturnsPackage` |
| F-004 List | golden master + ported | unit, slice, integration (PostgreSQL), parity | ordering, default 50, cap 100, `skip`/`take` combinations, negatives on PostgreSQL, non-numeric `400`, `401` | `GetAllPackagesAsync_ReturnsPackages`, `GetAllPackages_*` x2 |
| F-005 Status | golden master + ported | slice, parity | body fields, timestamp format | `Get_*` x2 |
| F-006 Ping | golden master + ported | slice, parity | body | `Ping_*` x2 |
| F-007 Health | golden master + ported | integration, parity | healthy text and headers; unhealthy `503` with PostgreSQL stopped | `HealthCheck_ReturnsHealthy` |
| F-008 Authenticate | golden master + specification | unit (decoder), slice, parity | every case of RR-14 to RR-18 including key size, skew, `exp` required, algorithms, claim precedence, unreachable authority | none |
| F-009 Authorise | golden master + specification | slice, parity | access matrix of ADR-005; case-insensitive path cannot bypass the rules; bad token ignored on public endpoints | none |
| F-010 Validate input | golden master | unit (validator), slice, parity | every row of RR-01 to RR-03 | `RegisterPackage_Without*` x2, `_InvalidTrackingNumberFormat` |
| F-011 Error format | golden master + ported | unit, slice, parity | each row of the ADR-008 mapping, including `500` paths with the database stopped | `_DuplicateTrackingNumber_ReturnsConflict`, `_NonExistingTrackingNumber_ReturnsNotFound` |
| F-012 Configuration | specification | unit, integration | binding and validation of `database.*`, `auth.*`, `security.*`; profile `local`; fail-fast rules | none |
| F-013 Data store | specification + ported | unit, integration | selection rule (blank, `InMemory`, other); startup log line; in-memory behaviour used by the ported integration tests | integration tests run on the in-memory store |
| F-014 Persistence | specification | integration (PostgreSQL) | Flyway on an empty database; Flyway baseline on a database shaped like the EF migration; Hibernate `validate`; column limits; unique index; timestamp precision | none |
| F-015 Hosting | golden master | slice, parity | case-insensitive routes, trailing slash, `404`/`405`/`415` shapes, JSON naming and nulls, `Location`, HTTPS redirect with and without a port | none |
| F-016 Logging | specification | unit, integration | the seven events with the right level; no wording assertions (Q-014) | none |
| Additions | specification + contract | slice, integration | OpenAPI document lists exactly the in-scope paths; local anonymous mode starts only with the `local` profile and refuses to start otherwise; data store startup log line | none |

## 7. Risky semantics to test explicitly
| Area | Risk | Test approach |
|---|---|---|
| Timestamps | .NET writes up to 7 fractional digits; PostgreSQL stores microseconds; Java `Instant` prints 3, 6 or 9 | unit test of the serializer; replay compares format only; PostgreSQL read-back keeps 6 |
| Time zone | all values UTC with `Z` | fixed `Clock`; assert the suffix |
| Regex and digits | `\d` in .NET matches any Unicode decimal digit; Java `\d` is ASCII only | unit test with ASCII, fullwidth and Arabic-Indic digits, plus trailing newline |
| Strings | `[Required]` rejects whitespace-only; Java `@NotBlank` is equivalent; `@Size` counts UTF-16 units like `MaxLength` | boundary tests at 200, 201 and 100, 101 |
| Null and empty | empty tracking number means generate; null `shipmentReference` serialised as `null`; empty creator name preserved | unit and replay |
| Serialization | camelCase, case-insensitive input, unknown fields ignored, nulls written | replay and slice |
| Ordering | newest first without tie-break; ids descending in practice | integration with distinct and equal timestamps; assert order only where the .NET order is defined |
| Auth tokens | HMAC family, key-size rule for HS512, skew, `exp` required, claim mapping | unit tests with real signed tokens |
| Routing | case-insensitive, trailing slash, int constraint, 405 with `Allow` | slice and replay |
| Concurrency | check-then-insert race | PostgreSQL integration with parallel requests, property assertions |
| Money, culture, collections | none present in the source | not applicable |

## 8. Coverage policy
- **Target:** line coverage of at least 90% (`quality.coverage.minimum` = 0.90), measured by JaCoCo over unit, slice and integration tests together, enforced by the JaCoCo `check` goal in `mvn verify`.
- **CRAP:** crap4java (threshold 8.0) measures coverage from the `test` phase only. Therefore business and decision logic must be covered by `*Test` classes: the service, the offset pageable, the principal-name helper, the data-store selection predicate, the error advice, the security rule table and decoder (through slice tests), and the validation. Full-context and container tests (`*IT`) add confidence but do not count for CRAP.
- **Allowed exclusions (with reason):**

  | Class or package | Reason |
  |---|---|
  | `AiToolkitApplication` (the `main` entry point) | entry point with no logic |
  | DTO and response records without logic | generated accessors (JaCoCo filters most of this already) |
  | `OpenApiConfig` | declarative bean definitions without branches (kept to this single class) |

  Anything else, including configuration classes with conditions (`DataStoreConfiguration`, `SecurityConfiguration`), must be covered.
- **Rules:** no assertion-free tests, no `@Disabled`, no lowering of thresholds, no widening of exclusions without a human-approved ADR.

## 9. Test environment
- **Docker is required** for `*IT` tests (Testcontainers, `postgres:16-alpine`, same major version as the reference run; the Azure PostgreSQL Flexible Server version variable must also be 16). This fits the infrastructure design: Docker is already required for local runs (I-09), and GitHub-hosted runners provide it (I-10).
- **Startup:** Testcontainers starts a throwaway PostgreSQL per test class (reused within the class), Flyway creates the schema; a second fixture creates an EF-shaped schema first to test the baseline.
- **Determinism:** fixed `Clock`; stubbed `RandomGenerator` for the generator tests; tokens signed in the test with a per-test secret; authority set to `http://127.0.0.1:9` (nothing listening) or empty; no outbound network; no shared state between test classes.
- **Reference capture environment** (needed only to record or refresh golden masters): .NET SDK, Docker, Node. Not needed to run the Java tests.
- **Infrastructure as code** has no .NET equivalent, so parity does not apply. It is verified by `terraform fmt -check` and `terraform validate`, the Docker image build, a container smoke test, and the Compose environment. No `apply` (guardrail).

## 10. Architecture amendments required by the reference run (approved 2026-11-23, applied)
The approved ADRs contained statements that the evidence contradicted or completed. The human approved all of them, and each ADR now carries a dated amendment note. The plan is built on the amended version.

| ID | Amendment | ADR | Evidence |
|---|---|---|---|
| A-01 | Creator name is taken from the `unique_name` claim (not `name`); absent means `System`; an empty value is kept as empty | ADR-005, C-004 | RR-18 |
| A-02 | JWT decoder accepts the HMAC family HS256, HS384 and HS512 (HS512 only with a key of at least 512 bits), requires `exp`, allows 5 minutes of skew for `exp` and `nbf`, accepts `aud` as a string or array, never depends on the authority when a secret is set, and answers `401` with `WWW-Authenticate: Bearer` or `Bearer error="invalid_token"` | ADR-005 | RR-14 to RR-17 |
| A-03 | HTTPS redirect only when `security.https-port` is configured (default unset: no redirect); `307` to `https://<host>[:port]<path-and-query>`; `X-Forwarded-Proto` honoured only when the platform enables forwarded headers | ADR-012 | RR-19 |
| A-04 | Routing: trailing slash tolerated; negative integer ids reach the action (`404` with body); non-integer, decimal and overflowing ids give `404` with empty body; `405` with `Allow` for wrong methods | ADR-007 | RR-07, RR-08, RR-13 |
| A-05 | `createdAt` and `timestamp` are written with up to 7 fractional digits, trailing zeros trimmed, suffix `Z` | ADR-007 | RR-05, RR-10 |
| A-06 | Health responds with `Content-Type: text/plain` (no charset) and the three no-cache headers | ADR-010 | RR-11 |
| A-07 | The tracking-number pattern accepts Unicode decimal digits (`PKG-` plus five characters of the Unicode decimal-digit class) in the DTO rule and in the service check, as .NET does | ADR-007 | RR-04 |
| A-08 | Validation problem body contains `type`, `title`, `status`, `errors` (PascalCase property keys, `createDto` and `$` keys for body failures) and `traceId` | ADR-007 | RR-01, RR-02 |

## 11. Approved deviations (approved 2026-11-23; each is logged in `07-implementation/deviations.md` when implemented)
| ID | Difference | Reason | Default |
|---|---|---|---|
| D-1 | The `$` message for malformed JSON is Java parser text, not the .NET parser text; keys and structure are identical | the message is produced by the .NET JSON library | accept |
| D-2 | `error_description` texts in `WWW-Authenticate` are not reproduced (`Bearer error="invalid_token"` is) | texts come from the .NET token library | accept |
| D-3 | `HEAD` and `OPTIONS` on existing routes: Spring answers them natively; .NET answers `405` | framework behaviour; no known client depends on it | accept |
| D-4 | Negative `skip`/`take` with the in-memory fallback gives `500` (as with PostgreSQL) instead of the lenient .NET in-memory result | one rule for both stores | accept |
| D-5 | `Content-Type` for JSON is `application/json` without the `charset` suffix | Spring default | accept |
| D-6 | Not compared: `Server`, `Transfer-Encoding`, `Content-Length`, and the Spring Security default headers | not part of the contract | accept |

## 12. Gaps and risks
| Feature | Gap | Evidence used instead | Approved by |
|---|---|---|---|
| F-004 | Default `take` of 50 was not observed in the first run | observed in T-005 (case `A.082`: 50 items) | resolved 2026-11-23 |
| F-008 | A token without `iss`, without `aud`, or signed with an unexpected `typ` header was not probed; real identity-provider flow (metadata, key rotation) cannot be tested without a provider | observed in T-005: missing `iss` or `aud` gives `401` (cases `A.083`, `A.084`); short secrets rejected (`F.001`, `G.001`, `G.002`), key-size boundary decided by the human on 2026-11-23 (HS256: 32 bytes; HS384 48 and HS512 64 inferred, pinned by T-011 tests); provider flow stays untested until Q-003 provides one | partly resolved 2026-11-23 |
| F-007 | Unhealthy response was observed only with PostgreSQL stopped | PostgreSQL stop case in the Java integration test | n/a |
| F-001 | Concurrent duplicate counts are non-deterministic | property assertions | n/a |
| F-003 | Route values with a leading `+` sign or surrounding whitespace were not probed. The Java route reads an id as `int.TryParse` with `NumberStyles.Integer` does (`inferred` from the .NET documentation): optional sign, ASCII digits, leading and trailing white space (tab to carriage return, space) | none; cases `A.035` to `A.039` (unknown, non-integer, negative, overflow, decimal) are observed | open |
| F-001, F-010 | Decimal digits outside the Basic Multilingual Plane (for example U+1D7CE) in a tracking number were not probed. Java `\p{Nd}` works on code points and accepts them; .NET `\d` works on UTF-16 characters and (`inferred`) rejects them. See Q-018 | none; T-012 follows the approved pattern text (A-07) | open |
| Infrastructure | no behavioural parity target | static validation and smoke test | n/a |

## 13. Open questions
| ID | Question | Impact | Proposed default | Owner |
|---|---|---|---|---|
| Q-009 | Authority plus secret, unreachable authority, algorithms, name claim | F-008 | resolved by the reference run (RR-14 to RR-18) | resolved |
| Q-010 | Framework-default contract details | parity | resolved for everything probed (RR-01 to RR-13, RR-19); remaining gaps in section 12 | resolved |
| Q-015 | Approve architecture amendments A-01 to A-08 | stage 06 plan | resolved: approved (human, 2026-11-23) | human |
| Q-016 | Approve deviations D-1 to D-6 | stage 06 and 07 | resolved: approved (human, 2026-11-23) | human |
| Q-017 | Preserve the quirk that non-ASCII decimal digits are valid in tracking numbers (A-07)? Preserving follows the behaviour-preservation guardrail | F-001 | resolved: preserve (human, 2026-11-23) | human |
| Q-018 | Should a tracking number with decimal digits outside the Basic Multilingual Plane (for example `PKG-` followed by five U+1D7CE) be rejected, as .NET (`inferred`) does? Today Java accepts it. Proposed default: leave it (extremely unlikely input) unless a reference run with that case shows .NET rejects it, then restrict the pattern to the BMP. Needs a run of the .NET app, which the human must allow | F-001, F-010 | leave as is | human |
