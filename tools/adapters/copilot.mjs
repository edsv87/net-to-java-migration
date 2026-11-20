import { stringifyFrontmatter } from '../lib/frontmatter.mjs';
import { render } from '../lib/core.mjs';
import { overview } from '../lib/overview.mjs';

const TOOLS = {
  read: ['read'],
  search: ['search'],
  edit: ['edit'],
  execute: ['execute'],
  web: ['web'],
};

export const copilot = {
  name: 'copilot',
  description: 'GitHub Copilot: .github/copilot-instructions.md, instructions, skills, agents, prompts',

  build(core, ctx) {
    const vars = { workspace: ctx.workspace };
    const files = [];

    for (const s of core.skills) {
      const fm = stringifyFrontmatter({ name: s.name, description: s.description });
      files.push({ path: `.github/skills/${s.name}/SKILL.md`, content: fm + render(s.body, vars), mode: 'managed' });
      for (const f of s.files) {
        files.push({ path: `.github/skills/${s.name}/${f.rel}`, content: render(f.content, vars), mode: 'managed' });
      }
    }

    for (const r of core.roles) {
      const tools = [...new Set(r.capabilities.flatMap((c) => TOOLS[c]))];
      const fm = stringifyFrontmatter({ name: r.name, description: r.description, tools });
      files.push({ path: `.github/agents/${r.name}.agent.md`, content: fm + render(r.body, vars), mode: 'managed' });
    }

    for (const r of [...core.rules, ...core.guardrails]) {
      const fm = stringifyFrontmatter({ description: r.description, applyTo: r.applyTo.join(',') });
      files.push({ path: `.github/instructions/${r.name}.instructions.md`, content: fm + render(r.body, vars), mode: 'managed' });
    }

    const stageSkills = new Set(core.pipeline.stages.map((s) => s.skill));
    for (const s of core.skills.filter((x) => x.entrypoint === true || stageSkills.has(x.name))) {
      const fm = stringifyFrontmatter({ description: s.description, agent: 'agent' });
      const body =
        `Run the \`${s.name}\` skill for the migration workspace \`${ctx.workspace}/\`.\n\n` +
        `Follow \`.github/skills/${s.name}/SKILL.md\` exactly, work as the role it names, and keep \`${ctx.workspace}/state.json\` up to date.\n`;
      files.push({ path: `.github/prompts/${s.name}.prompt.md`, content: fm + body, mode: 'managed' });
    }

    const start =
      `Run the \`migration-orchestrator\` prompt (\`/migration-orchestrator\`) in agent mode. It reads \`${ctx.workspace}/state.json\`, reports progress and runs the next stage. ` +
      'Each stage also has its own prompt file in `.github/prompts/`, and each role is a custom agent in `.github/agents/`.';
    files.push({ path: '.github/copilot-instructions.md', content: overview(core, ctx, { start }), mode: 'block' });

    return files;
  },
};
