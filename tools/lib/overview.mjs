// Shared, vendor-neutral overview text used for CLAUDE.md and copilot-instructions.md.

export function overview(core, ctx, { start }) {
  const ws = ctx.workspace;
  const stageRows = core.pipeline.stages
    .map((s) => `| ${s.id} | ${s.title}${s.optional ? ' (optional)' : ''} | ${s.role} | \`${s.skill}\` |`)
    .join('\n');
  const roleRows = core.roles.map((r) => `- **${r.title}** (\`${r.name}\`): ${r.description.split('. ')[0].replace(/\.$/, '')}.`).join('\n');
  const guardrails = core.guardrails.map((g) => `- ${g.description}`).join('\n');

  return `# .NET to Java migration

This repository migrates a .NET codebase to Java using a staged pipeline. Work is organised by roles, stage skills, rules and guardrails. Progress and decisions live in \`${ws}/\`.

## Getting started
${start}

## Pipeline
| Stage | Title | Role | Skill |
|---|---|---|---|
${stageRows}

Stage definitions: \`${ws}/pipeline.json\`. Decisions and thresholds: \`${ws}/config.json\`. Progress: \`${ws}/state.json\`.

## Roles
${roleRows}

## Guardrails (always apply)
${guardrails}

## Ground rules
- The .NET source (\`paths.dotnetSource\` in \`${ws}/config.json\`) is read-only.
- Follow the stage order and stop at approval gates.
- Execute one task at a time. Keep \`${ws}/state.json\` and task statuses accurate.
- Standards (Java, testing, infrastructure, workspace conventions) are in the rules files. Do not duplicate them here.
`;
}
