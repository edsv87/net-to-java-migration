---
name: source-immutability
description: The .NET source is read-only reference material.
applyTo: ["**"]
---

# Guardrail: source immutability

- Never edit, move, reformat, delete or commit changes to files under `paths.dotnetSource` in `config.json`.
- Do not run build or restore steps that write into the source tree. If the .NET system must be built or run to capture reference behaviour, copy it to a scratch directory outside the source tree or use its normal build output location, and tell the human first.
- Never run the .NET application against production or shared environments. Use local or disposable data only.
- Do not copy source files verbatim into Java comments or documentation beyond short identifying snippets.
