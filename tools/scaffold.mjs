#!/usr/bin/env node
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { parseArgs } from 'node:util';
import { loadCore, validateCore } from './lib/core.mjs';
import { buildWorkspace } from './lib/workspace.mjs';
import { applyFiles } from './lib/writer.mjs';
import { detectDotnetSources } from './lib/detect.mjs';
import { claude } from './adapters/claude.mjs';
import { copilot } from './adapters/copilot.mjs';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const ADAPTERS = { claude, copilot };

const HELP = `Usage: node tools/scaffold.mjs [options]        (or: npm run setup)

Generates the migration setup for the chosen AI tools from the vendor-neutral definitions in core/.
With no options it sets up every target in the current directory and detects the .NET source folder.

Options:
  --out <dir>          Project directory to generate into (default: current directory)
  --target <list>      Comma-separated targets: ${Object.keys(ADAPTERS).join(', ')}, or "all" (default: all)
  --workspace <name>   Workspace folder for migration artifacts (default: migration)
  --dotnet-src <path>  .NET source path, relative to --out (default: auto-detected, else "dotnet")
  --java-out <path>    Java project path, relative to --out (default: java)
  --dry-run            Show what would change without writing
  --validate           Validate core/ and exit
  --list               List available targets
  --help               Show this help

Re-running is safe: generated files are refreshed, while config.json, state.json,
stage artifacts and .claude/settings.json are never overwritten, and CLAUDE.md /
copilot-instructions.md are only changed inside a marked block.
`;

function fail(msg) {
  console.error(`error: ${msg}`);
  process.exit(1);
}

async function resolveDotnetSource(outDir, workspace) {
  const found = await detectDotnetSources(outDir, { workspace });
  if (found.length === 1) {
    console.log(`Detected .NET source: ${found[0]}/`);
    return found[0];
  }
  if (found.length > 1) fail(`several .NET folders found (${found.join(', ')}); choose one with --dotnet-src <path>`);
  console.log('No .NET project detected; using "dotnet" as the source path. Change it with --dotnet-src, or edit migration/config.json.');
  return 'dotnet';
}

async function main() {
  const { values } = parseArgs({
    options: {
      out: { type: 'string' },
      target: { type: 'string' },
      workspace: { type: 'string', default: 'migration' },
      'dotnet-src': { type: 'string' },
      'java-out': { type: 'string', default: 'java' },
      'dry-run': { type: 'boolean', default: false },
      validate: { type: 'boolean', default: false },
      list: { type: 'boolean', default: false },
      help: { type: 'boolean', default: false },
    },
  });

  if (values.help) return console.log(HELP);
  if (values.list) {
    for (const a of Object.values(ADAPTERS)) console.log(`${a.name.padEnd(8)} ${a.description}`);
    return;
  }

  const core = await loadCore(path.join(ROOT, 'core'));
  const errors = validateCore(core);
  if (errors.length) fail(`core/ is invalid:\n  - ${errors.join('\n  - ')}`);
  if (values.validate) {
    return console.log(`core/ is valid: ${core.skills.length} skills, ${core.roles.length} roles, ${core.rules.length} rules, ${core.guardrails.length} guardrails, ${core.pipeline.stages.length} stages.`);
  }

  const target = values.target ?? 'all';
  const targets = target === 'all' ? Object.keys(ADAPTERS) : target.split(',').map((t) => t.trim()).filter(Boolean);
  for (const t of targets) if (!ADAPTERS[t]) fail(`unknown target "${t}". Available: ${Object.keys(ADAPTERS).join(', ')}`);
  if (!/^[A-Za-z0-9._-]+$/.test(values.workspace)) fail('--workspace must be a simple folder name');

  const outDir = path.resolve(values.out ?? '.');
  const dotnetSource = values['dotnet-src'] ?? (await resolveDotnetSource(outDir, values.workspace));

  const ctx = { workspace: values.workspace, dotnetSource, javaTarget: values['java-out'] };
  const files = [...buildWorkspace(core, ctx), ...targets.flatMap((t) => ADAPTERS[t].build(core, ctx))];
  const report = await applyFiles(files, outDir, { dryRun: values['dry-run'] });

  const verb = values['dry-run'] ? 'would be ' : '';
  console.log(`Targets: ${targets.join(', ')}  ->  ${outDir}`);
  for (const key of ['created', 'updated', 'unchanged', 'skipped']) {
    console.log(`  ${report[key].length} ${verb}${key}`);
  }
  if (report.skipped.length) console.log('  (skipped = user-owned files that already exist and were left untouched)');
}

main().catch((e) => fail(e.stack ?? e.message));
