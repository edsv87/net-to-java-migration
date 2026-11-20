---
name: quality-gates
description: Coverage, CRAP and format gates are fixed bars that may not be bypassed.
applyTo: ["**"]
---

# Guardrail: quality gates

The bars come from `config.json` `quality.*`. Defaults: line coverage ≥ 90%, CRAP score ≤ 8.0 per method, formatter check clean, build and all tests green.

- Do not lower a threshold, widen exclusions, skip a check, disable a test (`@Disabled`), delete a failing test, add `--no-verify`, or `-DskipTests` to get past a gate.
- Do not game the metrics: no assertion-free tests, no splitting methods only to dodge complexity while leaving the logic untested.
- A failing gate is fixed at its cause: add meaningful tests, simplify the code, or correct the implementation.
- If a gate is genuinely wrong for a case (for example an unreachable defensive branch), raise it to the human with the evidence and record the approved exception in the quality report.
- The gate runs per task (changed files) and again for the whole project before handover. Both must pass.
