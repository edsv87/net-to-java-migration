---
id: T-005
title: Declarative reference cases and expected results
owner: qa-engineer
status: done
wave: 1
parallel: true
depends_on: [T-001]
traces: [F-001, F-004, F-008, F-015]
---

# T-005: Declarative reference cases and expected results

## Goal
The golden-master mechanism: the reference probe becomes declarative case files that are recorded against the .NET application and replayed against Java.

## Scope
- In scope:
  - Turn the cases in `migration/05-test-strategy/reference-run/probe.mjs` into JSON case files (requests, token recipes with algorithm, claims and secret length, scenario configuration) under `migration/05-test-strategy/reference-run/cases/`
  - A capture script (`capture.mjs`) that runs a case set against the .NET application from a scratch copy of `source/` (never in place) and writes normalised expected results to `.../expected/`
  - Normalisation rules exactly as in the test strategy section 5
  - Additional cases: default page size (60 packages, no `take`), token without `iss`, token without `aud`, HS256 with a 10-byte secret, HS384 with a 20-byte secret, a whole-second `createdAt` (note if it cannot be forced), redirect target with HTTPS port 443
  - Copy the case and expected files to `java/src/test/resources/parity/`
  - `reference-run/README.md` with the recapture procedure and the mapping from old probe ids to case ids
- Out of scope:
  - The Java replay harness (T-019)
  - Deleting the original `probe.mjs` or `results.json` (kept as evidence)

## Inputs
- `migration/05-test-strategy/test-strategy.md` sections 2, 5 and 12
- `migration/05-test-strategy/reference-run/probe.mjs` and `results.json`

## Approach notes
- Run the .NET application only from a scratch copy outside the repository; tell the human before the run (source-immutability guardrail).
- Docker and the .NET SDK are needed for the capture only. Tokens and secrets are generated per run and never stored.

## Definition of done
- [x] Every probe of the original run has a case, and the mapping is documented
- [x] The capture runs end to end against a scratch copy with `--postgres`, and the scratch copy and containers are removed
- [x] Expected files contain no token, secret or host-specific value
- [x] The new cases listed in the scope were captured, and any case that could not be captured is explained in the log
- [x] The files under `java/src/test/resources/parity/` equal the committed case and expected files
- [x] Execution log below is filled in

## Execution log
Completed 2026-11-23. All definition-of-done items verified. One optional extension (key-size boundary cases) was prepared but not run (see "Not done").

### Delivered (all under `migration/05-test-strategy/reference-run/`)
- `cases/A.json`, `B`, `C`, `C443`, `D`, `E`, `F`, `G`: 117 steps in 8 scenarios. The 107 probes of the exploratory run keep their ids (the concurrent burst `D.burst` is now `D.011`); new steps: `A.082`, `A.083`, `A.084`, `C443.001`, `C443.002`, `F.001`, `G.001`, `G.002`; setup steps `A.S01` (105 extra packages) and `D.S01` (stop the database).
- `capture.mjs`: runs a case set against the .NET application and writes `expected/`; refuses to build inside the repository `source/` folder; starts and removes a disposable PostgreSQL container; refuses to write a file containing a JWT, a secret value or a host; copies `cases/` and `expected/` to `java/src/test/resources/parity/`.
- `expected/*.json` (8 files) and `expected/_meta.json`.
- `README.md`: case format, the 11 normalisation rules, recapture procedure, id mapping, new-case results.
- `probe.mjs` and `results.json` are kept unchanged as raw evidence.
- `java/src/test/resources/parity/cases/*.json` and `.../expected/*.json`: byte-identical copies (checked with `diff -r` and `cmp`).

### The run (announced to the human first, as the source-immutability guardrail requires)
`git archive HEAD source` into a temporary folder outside the repository; `dotnet build` and `dotnet run` there on `127.0.0.1:5099` with random secrets (.NET SDK 11.0.100 building net10.0, `Production` environment); disposable `postgres:16-alpine` container for scenario `D`. All 8 scenarios finished, exit 0, no violations. The scratch copy and the container were removed (checked: no `aitoolkit-capture` container left). `source/` was not touched (`git status` shows no change under it).

### Results of the new cases
| Case | Result |
|---|---|
| `A.082` default page size | `200`, 50 items, newest first, ids strictly descending (confirms the default `take` of 50 read in the code) |
| `A.083` / `A.084` no `iss` / no `aud` | `401` `Bearer error="invalid_token"` for both |
| `C443.001`, `C443.002` | `307`, `Location: https://<host>/api/status` and `/api/packages`: **port 443 is omitted** (resolves the `inferred` item of ADR-012 / T-017) |
| `F.001` (`HS256`, 10-byte secret) | `401` |
| `G.001` / `G.002` (`HS256` / `HS384`, 20-byte secret) | `401` / `401` |
| whole-second `createdAt` | cannot be forced (probability about 1 in 10^7 per value); the rule in T-010 stays `inferred` |
Also from the full recording: all 219 timestamps seen have 6 or 7 fractional digits and none ends in `0`, which supports the "trailing zeros trimmed" rule. The concurrent burst gave one `201` and nineteen `409` this time (the earlier run had one `500`), which is why the case asserts properties and not counts.

### Verification of the definition of done
| Item | Evidence |
|---|---|
| every probe has a case, mapping documented | a script compared the 107 original ids (with `D.burst` mapped to `D.011`) with the case ids: none missing; mapping in `README.md` |
| capture runs end to end against a scratch copy with PostgreSQL | exit 0, 8 scenarios, scratch copy and container removed |
| expected files contain no token, secret or host | the script's own check plus an independent `grep` for `eyJ...`, `127.0.0.1:5099` and `localhost` over `cases/` and `expected/`: 0 files |
| new cases captured | all listed in the scope were captured except the whole-second timestamp (impossible, explained above) |
| Java copy equals the committed files | `diff -r` on `cases/` identical; `cmp` on the 8 expected files identical |

### Not done (optional extension, needs a decision)
I prepared five extra scenarios to record the exact key-size boundary of the JWT secret (31 and 32 bytes for `HS256`, 47 for `HS384`, 63 and 64 for `HS512`). The run was denied by the auto-mode classifier (the same procedure had been allowed minutes before), so it was not retried and the five case files were removed again to keep `cases/`, `expected/` and the Java copy consistent. Why it matters: the observations fit "the key must be at least as long as the hash (32, 48, 64 bytes)" but the boundary was not recorded; T-011 should either run these cases first or implement the rule and mark it `inferred`. Recreating the five cases takes a few lines in the format described in `README.md`.

### Notes for later tasks
- T-011: decoder rejects HS256/HS384 tokens signed with 10- and 20-byte secrets (observed); the exact boundary is open (see above). Missing `iss` or `aud` gives `401`.
- T-017: the redirect omits port 443 (observed); remove the `inferred` wording.
- T-019: replay uses `cases/` and `expected/`; the normalisation rules in the README are the contract. For `D.011` assert the `assert` property, not counts. `creator` is read from the stored package.
- A new scenario needs a case file, an entry in `ORDER` in `capture.mjs`, and a recording.
