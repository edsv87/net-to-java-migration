import { promises as fs } from 'node:fs';
import path from 'node:path';
import { parseFrontmatter } from './frontmatter.mjs';

export const CAPABILITIES = ['read', 'search', 'edit', 'execute', 'web'];
export const TEMPLATE_VARS = ['workspace'];

async function walk(dir, base = dir) {
  const out = [];
  for (const entry of await fs.readdir(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) out.push(...(await walk(full, base)));
    else out.push(path.relative(base, full).split(path.sep).join('/'));
  }
  return out.sort();
}

async function readMarkdownDir(dir) {
  const items = [];
  for (const file of (await fs.readdir(dir)).filter((f) => f.endsWith('.md')).sort()) {
    const { data, body } = parseFrontmatter(await fs.readFile(path.join(dir, file), 'utf8'));
    items.push({ file, ...data, body });
  }
  return items;
}

export async function loadCore(root) {
  const readJson = async (p) => JSON.parse(await fs.readFile(path.join(root, p), 'utf8'));
  const pipeline = await readJson('pipeline.json');
  const config = await readJson('config/migration.config.json');

  const skills = [];
  const skillsDir = path.join(root, 'skills');
  for (const entry of await fs.readdir(skillsDir, { withFileTypes: true })) {
    if (!entry.isDirectory()) continue;
    const dir = path.join(skillsDir, entry.name);
    const { data, body } = parseFrontmatter(await fs.readFile(path.join(dir, 'SKILL.md'), 'utf8'));
    const files = [];
    for (const rel of await walk(dir)) {
      if (rel === 'SKILL.md') continue;
      files.push({ rel, content: await fs.readFile(path.join(dir, rel), 'utf8') });
    }
    skills.push({ dir: entry.name, ...data, body, files });
  }
  skills.sort((a, b) => a.dir.localeCompare(b.dir));

  return {
    pipeline,
    config,
    skills,
    roles: await readMarkdownDir(path.join(root, 'roles')),
    rules: await readMarkdownDir(path.join(root, 'rules')),
    guardrails: await readMarkdownDir(path.join(root, 'guardrails')),
  };
}

export function validateCore(core) {
  const errors = [];
  const err = (m) => errors.push(m);
  const skillNames = new Set(core.skills.map((s) => s.name));
  const roleNames = new Set(core.roles.map((r) => r.name));
  const stageIds = new Set(core.pipeline.stages.map((s) => s.id));

  if (stageIds.size !== core.pipeline.stages.length) err('pipeline: duplicate stage ids');

  for (const s of core.skills) {
    if (!s.name) err(`skill ${s.dir}: missing name`);
    else if (s.name !== s.dir) err(`skill ${s.dir}: name "${s.name}" must equal directory name`);
    if (!/^[a-z0-9-]+$/.test(s.name ?? '')) err(`skill ${s.dir}: name must be lowercase letters, digits, hyphens`);
    if (!s.description) err(`skill ${s.dir}: missing description`);
  }

  for (const r of core.roles) {
    if (!r.name || `${r.name}.md` !== r.file) err(`role ${r.file}: name must match the file name`);
    if (!r.description) err(`role ${r.file}: missing description`);
    if (!Array.isArray(r.capabilities) || r.capabilities.length === 0) err(`role ${r.file}: missing capabilities`);
    for (const c of r.capabilities ?? []) if (!CAPABILITIES.includes(c)) err(`role ${r.file}: unknown capability "${c}"`);
  }

  for (const kind of ['rules', 'guardrails']) {
    for (const r of core[kind]) {
      if (!r.name || `${r.name}.md` !== r.file) err(`${kind} ${r.file}: name must match the file name`);
      if (!r.description) err(`${kind} ${r.file}: missing description`);
      if (!Array.isArray(r.applyTo) || r.applyTo.length === 0) err(`${kind} ${r.file}: missing applyTo`);
    }
  }

  for (const st of core.pipeline.stages) {
    if (!skillNames.has(st.skill)) err(`stage ${st.id}: skill "${st.skill}" not found`);
    if (!roleNames.has(st.role)) err(`stage ${st.id}: role "${st.role}" not found`);
    for (const r of st.supportingRoles ?? []) if (!roleNames.has(r)) err(`stage ${st.id}: supporting role "${r}" not found`);
    if (!st.dir?.startsWith(`${st.id}-`)) err(`stage ${st.id}: dir must start with "${st.id}-"`);
  }

  for (const id of core.config.pipeline.skipStages) if (!stageIds.has(id)) err(`config: skipStages has unknown stage "${id}"`);
  for (const id of core.config.pipeline.approvalRequired) if (!stageIds.has(id)) err(`config: approvalRequired has unknown stage "${id}"`);
  for (const st of core.pipeline.stages) {
    if (!st.optional && core.config.pipeline.skipStages.includes(st.id)) err(`config: stage ${st.id} is not optional but is skipped`);
  }
  if (!core.skills.some((s) => s.entrypoint === true)) err('no skill is marked entrypoint: true');

  const texts = [
    ...core.skills.flatMap((s) => [{ where: s.dir, text: s.body }, ...s.files.map((f) => ({ where: `${s.dir}/${f.rel}`, text: f.content }))]),
    ...core.roles.map((r) => ({ where: r.file, text: r.body })),
    ...core.rules.map((r) => ({ where: r.file, text: r.body })),
    ...core.guardrails.map((r) => ({ where: r.file, text: r.body })),
  ];
  for (const { where, text } of texts) {
    for (const m of text.matchAll(/\{\{\s*([a-zA-Z_]+)\s*\}\}/g)) {
      if (!TEMPLATE_VARS.includes(m[1])) err(`${where}: unknown template variable {{${m[1]}}}`);
    }
  }
  return errors;
}

export function render(text, vars) {
  return text.replace(/\{\{\s*([a-zA-Z_]+)\s*\}\}/g, (_, name) => {
    if (!(name in vars)) throw new Error(`Unknown template variable {{${name}}}`);
    return vars[name];
  });
}
