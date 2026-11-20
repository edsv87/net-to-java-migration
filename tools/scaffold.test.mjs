import test from 'node:test';
import assert from 'node:assert/strict';
import { promises as fs } from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { execFileSync } from 'node:child_process';
import { loadCore, validateCore } from './lib/core.mjs';
import { parseFrontmatter, stringifyFrontmatter } from './lib/frontmatter.mjs';
import { upsertBlock, BLOCK_BEGIN } from './lib/writer.mjs';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const CLI = path.join(ROOT, 'tools', 'scaffold.mjs');
const run = (...args) => execFileSync(process.execPath, [CLI, ...args], { encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe'] });
const runIn = (cwd, ...args) => execFileSync(process.execPath, [CLI, ...args], { cwd, encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe'] });
const exists = (p) => fs.access(p).then(() => true, () => false);
const tmp = () => fs.mkdtemp(path.join(os.tmpdir(), 'n2j-'));

test('core definitions are valid', async () => {
  const core = await loadCore(path.join(ROOT, 'core'));
  assert.deepEqual(validateCore(core), []);
});

test('frontmatter round trip and lists', () => {
  const { data, body } = parseFrontmatter('---\nname: a\nitems: [x, y]\nflag: true\nlist:\n  - p\n  - q\n---\nbody\n');
  assert.deepEqual(data, { name: 'a', items: ['x', 'y'], flag: true, list: ['p', 'q'] });
  assert.equal(body, 'body\n');
  assert.deepEqual(parseFrontmatter(stringifyFrontmatter({ d: 'a: b', t: ['x'] })).data, { d: 'a: b', t: ['x'] });
});

test('upsertBlock keeps user content and replaces only the block', () => {
  const first = upsertBlock('# Mine\n', 'one');
  assert.ok(first.startsWith('# Mine'));
  const second = upsertBlock(first, 'two');
  assert.equal(second.split(BLOCK_BEGIN).length, 2);
  assert.ok(second.includes('two') && !second.includes('one'));
  assert.ok(second.startsWith('# Mine'));
});

test('claude target generates expected structure', async () => {
  const out = await tmp();
  run('--out', out, '--target', 'claude');
  const core = await loadCore(path.join(ROOT, 'core'));
  for (const s of core.skills) assert.ok(await exists(path.join(out, '.claude/skills', s.name, 'SKILL.md')), s.name);
  for (const r of core.roles) assert.ok(await exists(path.join(out, '.claude/agents', `${r.name}.md`)), r.name);
  for (const r of [...core.rules, ...core.guardrails]) assert.ok(await exists(path.join(out, '.claude/rules', `${r.name}.md`)), r.name);
  assert.ok(await exists(path.join(out, 'CLAUDE.md')));
  assert.ok(await exists(path.join(out, 'migration/state.json')));
  assert.ok(await exists(path.join(out, 'migration/06-plan/tasks/.gitkeep')));
  assert.ok(!(await exists(path.join(out, '.github'))));

  const agent = await fs.readFile(path.join(out, '.claude/agents/software-developer.md'), 'utf8');
  assert.match(agent, /tools: "Read, Grep, Glob, Edit, Write, Bash"/);
  const rule = await fs.readFile(path.join(out, '.claude/rules/java-standards.md'), 'utf8');
  assert.match(rule, /^---\npaths:/);
  const always = await fs.readFile(path.join(out, '.claude/rules/engineering-principles.md'), 'utf8');
  assert.ok(!always.startsWith('---'));
  const skill = await fs.readFile(path.join(out, '.claude/skills/migration-orchestrator/SKILL.md'), 'utf8');
  assert.ok(!skill.includes('{{') && !skill.includes('entrypoint'));
});

test('copilot target generates expected structure', async () => {
  const out = await tmp();
  run('--out', out, '--target', 'copilot', '--workspace', 'mig');
  const core = await loadCore(path.join(ROOT, 'core'));
  for (const s of core.skills) assert.ok(await exists(path.join(out, '.github/skills', s.name, 'SKILL.md')), s.name);
  for (const r of core.roles) assert.ok(await exists(path.join(out, '.github/agents', `${r.name}.agent.md`)), r.name);
  for (const r of [...core.rules, ...core.guardrails]) assert.ok(await exists(path.join(out, '.github/instructions', `${r.name}.instructions.md`)), r.name);
  assert.ok(await exists(path.join(out, '.github/prompts/migration-orchestrator.prompt.md')));
  assert.ok(await exists(path.join(out, '.github/prompts/migration-09-quality-gate.prompt.md')));
  assert.ok(!(await exists(path.join(out, '.github/prompts/dotnet-java-mapping.prompt.md'))));
  assert.ok(await exists(path.join(out, '.github/copilot-instructions.md')));
  assert.ok(await exists(path.join(out, 'mig/config.json')));
  assert.ok(!(await exists(path.join(out, '.claude'))));

  const rule = await fs.readFile(path.join(out, '.github/instructions/java-standards.instructions.md'), 'utf8');
  assert.match(rule, /applyTo: "\*\*\/\*\.java,\*\*\/pom\.xml"/);
  const skill = await fs.readFile(path.join(out, '.github/skills/migration-orchestrator/SKILL.md'), 'utf8');
  assert.match(skill, /mig\/pipeline\.json/);
});

test('rerun is idempotent and preserves user-owned files', async () => {
  const out = await tmp();
  run('--out', out, '--target', 'all');
  const statePath = path.join(out, 'migration/state.json');
  const state = JSON.parse(await fs.readFile(statePath, 'utf8'));
  state.stages.find((x) => x.id === '00').status = 'done';
  await fs.writeFile(statePath, JSON.stringify(state));
  await fs.writeFile(path.join(out, 'CLAUDE.md'), `# Mine\n\n${await fs.readFile(path.join(out, 'CLAUDE.md'), 'utf8')}`);

  const output = run('--out', out, '--target', 'all');
  assert.match(output, /0 created/);
  assert.match(output, /0 updated/);
  assert.equal(JSON.parse(await fs.readFile(statePath, 'utf8')).stages.find((x) => x.id === '00').status, 'done');
  assert.ok((await fs.readFile(path.join(out, 'CLAUDE.md'), 'utf8')).startsWith('# Mine'));
});

test('initial state skips optional stage 03 and honours path flags', async () => {
  const out = await tmp();
  run('--out', out, '--target', 'claude', '--dotnet-src', 'legacy/app', '--java-out', 'service');
  const state = JSON.parse(await fs.readFile(path.join(out, 'migration/state.json'), 'utf8'));
  assert.equal(state.stages.find((x) => x.id === '03').status, 'skipped');
  assert.equal(state.currentStage, '00');
  const config = JSON.parse(await fs.readFile(path.join(out, 'migration/config.json'), 'utf8'));
  assert.equal(config.paths.dotnetSource, 'legacy/app');
  assert.equal(config.paths.javaTarget, 'service');
  const settings = JSON.parse(await fs.readFile(path.join(out, '.claude/settings.json'), 'utf8'));
  assert.ok(settings.permissions.deny.includes('Edit(./legacy/app/**)'));
});

test('dry run writes nothing; bad input is rejected', async () => {
  const out = await tmp();
  run('--out', out, '--target', 'claude', '--dry-run');
  assert.deepEqual(await fs.readdir(out), []);
  assert.throws(() => run('--out', out, '--target', 'nope'), /unknown target/);
});

test('no arguments: sets up all targets in the current directory and detects the .NET source', async () => {
  const cwd = await tmp();
  await fs.mkdir(path.join(cwd, 'source/MyApp'), { recursive: true });
  await fs.writeFile(path.join(cwd, 'source/MyApp.slnx'), '<Solution/>');
  const output = runIn(cwd);
  assert.match(output, /Detected \.NET source: source\//);
  assert.ok(await exists(path.join(cwd, 'CLAUDE.md')));
  assert.ok(await exists(path.join(cwd, '.github/copilot-instructions.md')));
  const config = JSON.parse(await fs.readFile(path.join(cwd, 'migration/config.json'), 'utf8'));
  assert.equal(config.paths.dotnetSource, 'source');
  const settings = JSON.parse(await fs.readFile(path.join(cwd, '.claude/settings.json'), 'utf8'));
  assert.ok(settings.permissions.deny.includes('Edit(./source/**)'));
});

test('source detection: nested project, none found, and ambiguity', async () => {
  const none = await tmp();
  assert.match(runIn(none), /No \.NET project detected/);

  const nested = await tmp();
  await fs.mkdir(path.join(nested, 'src/Api'), { recursive: true });
  await fs.writeFile(path.join(nested, 'src/Api/Api.csproj'), '<Project/>');
  assert.match(runIn(nested, '--target', 'claude'), /Detected \.NET source: src\//);

  const many = await tmp();
  for (const d of ['a', 'b']) {
    await fs.mkdir(path.join(many, d), { recursive: true });
    await fs.writeFile(path.join(many, d, `${d}.sln`), '');
  }
  assert.throws(() => runIn(many), /several \.NET folders found \(a, b\)/);
  assert.match(runIn(many, '--dotnet-src', 'a', '--target', 'claude'), /Targets: claude/);
});
