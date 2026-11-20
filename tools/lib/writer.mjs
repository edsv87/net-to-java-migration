import { promises as fs } from 'node:fs';
import path from 'node:path';

export const BLOCK_BEGIN = '<!-- BEGIN net-to-java-migration (generated; edits inside this block are overwritten) -->';
export const BLOCK_END = '<!-- END net-to-java-migration -->';

export function upsertBlock(existing, content) {
  const block = `${BLOCK_BEGIN}\n${content.trimEnd()}\n${BLOCK_END}\n`;
  if (existing == null || existing.trim() === '') return block;
  const start = existing.indexOf(BLOCK_BEGIN);
  const end = existing.indexOf(BLOCK_END);
  if (start !== -1 && end > start) {
    return existing.slice(0, start) + block + existing.slice(end + BLOCK_END.length).replace(/^\r?\n/, '');
  }
  return `${existing.trimEnd()}\n\n${block}`;
}

async function readIfExists(p) {
  try {
    return await fs.readFile(p, 'utf8');
  } catch (e) {
    if (e.code === 'ENOENT') return null;
    throw e;
  }
}

// mode: managed = always (re)written; seed = only created when missing; block = marker-delimited section in a user-owned file.
export async function applyFiles(files, outDir, { dryRun = false } = {}) {
  const report = { created: [], updated: [], unchanged: [], skipped: [] };
  for (const f of files) {
    const target = path.join(outDir, f.path);
    const existing = await readIfExists(target);
    let next = f.content;
    if (f.mode === 'seed' && existing !== null) {
      report.skipped.push(f.path);
      continue;
    }
    if (f.mode === 'block') next = upsertBlock(existing, f.content);
    if (existing === next) {
      report.unchanged.push(f.path);
      continue;
    }
    (existing === null ? report.created : report.updated).push(f.path);
    if (!dryRun) {
      await fs.mkdir(path.dirname(target), { recursive: true });
      await fs.writeFile(target, next, 'utf8');
    }
  }
  return report;
}
