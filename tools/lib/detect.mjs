import { promises as fs } from 'node:fs';
import path from 'node:path';

const PROJECT_FILE = /\.(sln|slnx|csproj|fsproj|vbproj)$/i;
const SKIP = new Set(['core', 'tools', 'node_modules', 'java', 'infra', 'bin', 'obj']);

async function hasProjectFile(dir) {
  const entries = await fs.readdir(dir, { withFileTypes: true });
  return entries.some((e) => e.isFile() && PROJECT_FILE.test(e.name));
}

// Top-level folders of `root` that contain a .NET solution or project file, directly or one level down.
export async function detectDotnetSources(root, { workspace = 'migration' } = {}) {
  const found = [];
  for (const entry of await fs.readdir(root, { withFileTypes: true })) {
    if (!entry.isDirectory() || entry.name.startsWith('.') || entry.name === workspace || SKIP.has(entry.name)) continue;
    const dir = path.join(root, entry.name);
    let match = await hasProjectFile(dir);
    if (!match) {
      for (const sub of await fs.readdir(dir, { withFileTypes: true })) {
        if (sub.isDirectory() && !SKIP.has(sub.name) && (await hasProjectFile(path.join(dir, sub.name)))) {
          match = true;
          break;
        }
      }
    }
    if (match) found.push(entry.name);
  }
  return found.sort();
}
