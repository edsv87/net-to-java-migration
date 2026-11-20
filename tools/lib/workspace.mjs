// Vendor-independent migration workspace: config, pipeline, state and artifact folders.

function buildConfig(core, ctx) {
  const config = structuredClone(core.config);
  config.paths.dotnetSource = ctx.dotnetSource;
  config.paths.javaTarget = ctx.javaTarget;
  return config;
}

function buildState(core, config) {
  const stages = core.pipeline.stages.map((s) => ({
    id: s.id,
    status: config.pipeline.skipStages.includes(s.id) ? 'skipped' : 'pending',
  }));
  const first = stages.find((s) => s.status === 'pending');
  return { version: 1, currentStage: first?.id ?? null, updatedAt: null, note: 'Scaffolded', stages };
}

const readme = (ws) => `# Migration workspace

Artifacts produced by the migration pipeline live here, one folder per stage.

- \`pipeline.json\`: stage definitions (managed by the scaffold, do not edit).
- \`config.json\`: decisions, paths, thresholds and approval gates. Edit during intake or with approval.
- \`state.json\`: stage status. Kept up to date by the assistant.

Start the migration by running the \`migration-orchestrator\` skill. Re-running the scaffold updates managed files and never overwrites \`config.json\`, \`state.json\` or stage artifacts.

Workspace path: \`${ws}/\`
`;

export function buildWorkspace(core, ctx) {
  const ws = ctx.workspace;
  const config = buildConfig(core, ctx);
  const json = (o) => `${JSON.stringify(o, null, 2)}\n`;

  const files = [
    { path: `${ws}/README.md`, content: readme(ws), mode: 'managed' },
    { path: `${ws}/pipeline.json`, content: json(core.pipeline), mode: 'managed' },
    { path: `${ws}/config.json`, content: json(config), mode: 'seed' },
    { path: `${ws}/state.json`, content: json(buildState(core, config)), mode: 'seed' },
  ];

  const dirs = core.pipeline.stages.map((s) => s.dir);
  dirs.push('04-architecture/adr', '06-plan/tasks');
  for (const d of dirs) files.push({ path: `${ws}/${d}/.gitkeep`, content: '', mode: 'seed' });
  return files;
}
