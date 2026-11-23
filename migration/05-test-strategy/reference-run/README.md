# Reference run: declarative cases and expected results

The golden master for the migration. The same case files are (1) run against the .NET application to record what it does and (2) replayed against the Java application by the parity tests (T-019, T-020, T-021). The Java copy lives in `java/src/test/resources/parity/`.

| Path | Content |
|---|---|
| `cases/*.json` | the requests, token recipes and scenario configuration (source of truth) |
| `expected/*.json` | what the .NET application answered, normalised (see below) |
| `expected/_meta.json` | date, .NET SDK, timestamp statistics of the last full recording |
| `capture.mjs` | records `expected/` from a case set; copies both folders to the Java test resources |
| `probe.mjs`, `results.json` | the first exploratory run (stage 05). Kept as raw evidence: it contains host values and the raw error texts that `expected/` normalises away |

## Case file format
One file per scenario (`A`, `B`, `C`, `C443`, `D`, `E`, `F`, `G`).

```
{ "scenario": "A", "description": "...",
  "config":  { "database": "inmemory" | "postgres",
               "auth": { "issuer", "audience", "authority" ("" = none), "requireHttpsMetadata", "secretBytes" },
               "httpsPort": null | 5098 | 443 },
  "secrets": { "other": { "bytes": 48 } },          // extra secrets, used by token recipes
  "tokens":  { "T": <token recipe> },               // named recipes
  "steps":   [ <step>, ... ] }
```
The application secret is generated per run with `secretBytes` ASCII characters. Nothing secret is stored.

**Step kinds**
- `request` (default): `id`, `label`, `method`, `path`, optional `token` (a name from `tokens`, an inline recipe, or `{"literal": "..."}`), `scheme` (default `Bearer`), `headers`, `json` (body, sent as `application/json`) or `body` (raw string, sent as given), `creator: true` (also record who the package is stored as created by), `summary: "array"` (record count and ordering of a large list instead of the whole body), `note`.
- `bulk`: register `count` packages (`{i}` in the template is the index). Setup, no expectation recorded.
- `burst`: send `count` identical requests in parallel; `assert` gives the property that must hold (`exactly` counts per status, `allowed` statuses). The exact counts differ between runs.
- `stopDatabase`: stops the PostgreSQL container. Setup.

**Token recipe:** `{ "secret": "primary" | <name in secrets>, "alg": "HS256|HS384|HS512|none", "claims": {...}, "omit": ["exp", ...] }`. Default claims are `iss`, `aud` (from the scenario), `iat` (now) and `exp` (now + 3600). Values may be `{"$now": <seconds offset>}`. Other value forms: `{"$repeat": ["x", 201]}` for a long string, `{token:NAME}` inside a path for the token text.

## Normalisation rules (applied to .NET answers when recording and to Java answers when replaying)
1. **Status code** is compared exactly.
2. **Headers kept:** `content-type` (media type only, lower case, no `charset`), `location`, `www-authenticate`, `allow`, `cache-control`, `pragma`, `expires`. All others (`server`, `transfer-encoding`, `content-length`, `date`, ...) are dropped.
3. **`www-authenticate`:** the `error_description="..."` part is removed (deviation DEV-09).
4. **`location`:** the application's own base URL `http://<host>:<port>` becomes `<base>`; in redirects the host of `https://127.0.0.1` is replaced by the placeholder `https://<host>` and the port is kept (`:5098`, or none for 443).
5. **Tracking numbers:** `PKG-` followed by five ASCII digits that were not sent by the case (not found in any request of the scenario) are replaced by `<generated>`, in bodies and in `location`.
6. **Timestamps:** the fields `createdAt` and `timestamp` become `<timestamp>`, after checking the format `YYYY-MM-DDThh:mm:ss[.f{1,7}]Z`. The recording found 6 fractional digits (PostgreSQL read-back, and in-memory values whose last digit was a zero that gets trimmed) and 7 digits (values produced by the application), and never a trailing zero.
7. **`traceId`** becomes `<trace>` after checking the format `00-<32 hex>-<16 hex>-00`.
8. **Validation `errors`:** keys `$` and `$.<path>` have their message replaced by `<parser-message>` (deviation DEV-08); other messages are kept exactly. Keys are compared as a set.
9. **JSON bodies** are parsed, so key order does not matter. Text bodies (`Healthy`, `Unhealthy`) are trimmed and compared exactly. Empty bodies are not recorded.
10. **`creator`:** the name the application logged as the creator of the new package (the response does not contain it). The Java replay reads the stored creator instead.
11. **Setup steps** (`bulk`, `stopDatabase`) have no expected response; `burst` records the observed counts for information and the case's `assert` is what the Java side must satisfy.

Ids are deterministic because each scenario starts a fresh application: the first package has id 1.

## Recording again
Run the .NET application only from a scratch copy outside `source/`, and tell the human first (source-immutability guardrail). Needs the .NET SDK, Node 20+ and, for scenario `D`, Docker.

```
T=$(mktemp -d)
git archive HEAD source | tar -x -C "$T"
node migration/05-test-strategy/reference-run/capture.mjs "$T/source"        # all scenarios, including PostgreSQL
rm -rf "$T"
```
Options: `--only A,B`, `--no-postgres`, `--no-java-copy`. The script refuses a path inside the repository `source/` folder, removes its PostgreSQL container, refuses to write a file that contains a token, a secret value or a host, and copies the case and expected files to `java/src/test/resources/parity/`. Review the diff of `expected/` before committing: a changed expected result means the .NET behaviour (or the case) changed.

## Mapping from the exploratory run
Every probe of `probe.mjs` / `results.json` (107 probes in scenarios A, B, C, D, E) has a case with the **same id**, except the concurrent burst, which was `D.burst` and is now `D.011`. The old ids `D.012` to `D.014` are unchanged. Setup steps that had no id in the old run: `A.S01` (the 105 extra packages before `A.050`) and `D.S01` (stopping the database).

## New cases and what they showed (2026-11-23)
| Case | Question | Result |
|---|---|---|
| `A.082` | default page size with no `take` (118 packages exist) | `200` with 50 items, newest first |
| `A.083` | token without `iss` | `401`, `Bearer error="invalid_token"` |
| `A.084` | token without `aud` | `401`, `Bearer error="invalid_token"` |
| `C443.001`, `C443.002` | does the redirect target omit port 443? | yes: `Location: https://<host>/api/status`, `https://<host>/api/packages`, status `307` |
| `F.001` | `HS256` with a 10-byte secret | `401` |
| `G.001`, `G.002` | `HS256` and `HS384` with a 20-byte secret | both `401` |
| whole-second `createdAt` | does a zero fraction print without a fractional part? | **cannot be forced**: the value is `UtcNow` at ticks resolution, a whole second has a probability of about 1 in 10^7. The rule in T-010 stays `inferred` from the serializer behaviour |

Short secrets are rejected at 10 and 20 bytes for HS256 and at 20 bytes for HS384, whereas 48 bytes work for HS256 and HS384 and fail for HS512, and 96 bytes work for HS512. That fits a rule "the key must be at least as long as the hash" (32, 48 and 64 bytes), but the **exact boundary was not recorded**. Recommended before T-011: add cases with 31 and 32 bytes (HS256), 47 bytes (HS384), 63 and 64 bytes (HS512). I wrote them and a run was prepared, but the run was not allowed in this session, so they were removed again to keep the committed files consistent.
