import { stringifyFrontmatter } from '../lib/frontmatter.mjs';
import { render } from '../lib/core.mjs';
import { overview } from '../lib/overview.mjs';

const TOOLS = {
  read: ['Read'],
  search: ['Grep', 'Glob'],
  edit: ['Edit', 'Write'],
  execute: ['Bash'],
  web: ['WebFetch', 'WebSearch'],
};

const isGlobal = (applyTo) => applyTo.length === 1 && applyTo[0] === '**';

export const claude = {
  name: 'claude',
  description: 'Claude Code: CLAUDE.md, .claude/skills, .claude/agents, .claude/rules, .claude/settings.json',

  build(core, ctx) {
    const vars = { workspace: ctx.workspace };
    const files = [];

    for (const s of core.skills) {
      const fm = stringifyFrontmatter({ name: s.name, description: s.description });
      files.push({ path: `.claude/skills/${s.name}/SKILL.md`, content: fm + render(s.body, vars), mode: 'managed' });
      for (const f of s.files) {
        files.push({ path: `.claude/skills/${s.name}/${f.rel}`, content: render(f.content, vars), mode: 'managed' });
      }
    }

    for (const r of core.roles) {
      const tools = [...new Set(r.capabilities.flatMap((c) => TOOLS[c]))].join(', ');
      const fm = stringifyFrontmatter({ name: r.name, description: r.description, tools });
      files.push({ path: `.claude/agents/${r.name}.md`, content: fm + render(r.body, vars), mode: 'managed' });
    }

    for (const r of [...core.rules, ...core.guardrails]) {
      const fm = isGlobal(r.applyTo) ? '' : stringifyFrontmatter({ paths: r.applyTo });
      files.push({ path: `.claude/rules/${r.name}.md`, content: fm + render(r.body, vars), mode: 'managed' });
    }

    const start =
      `Run the \`migration-orchestrator\` skill (\`/migration-orchestrator\`). It reads \`${ctx.workspace}/state.json\`, reports progress and runs the next stage. ` +
      'Stage skills are named in the pipeline table; each runs as its role, available as a subagent in `.claude/agents/`.';
    files.push({ path: 'CLAUDE.md', content: overview(core, ctx, { start }), mode: 'block' });

    const settings = {
      permissions: {
        deny: [`Edit(./${ctx.dotnetSource}/**)`, `Write(./${ctx.dotnetSource}/**)`, 'Bash(git push --force*)', 'Bash(git push -f*)'],
      },
    };
    files.push({ path: '.claude/settings.json', content: `${JSON.stringify(settings, null, 2)}\n`, mode: 'seed' });

    return files;
  },
};
