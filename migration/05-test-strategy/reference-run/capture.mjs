// Records the behaviour of the .NET application for the declarative cases in ./cases and writes
// normalised expected results to ./expected (and copies both to java/src/test/resources/parity).
//
// Usage: node capture.mjs <scratch-copy-of-source> [--only A,B] [--no-postgres] [--no-java-copy]
//   The scratch copy must be OUTSIDE this repository's source/ folder (the script builds into it):
//     git archive HEAD source | tar -x -C "$(mktemp -d)"   then pass <that dir>/source
// Needs: .NET SDK, Node 20+, and Docker for the PostgreSQL scenario.
// Secrets and tokens are random per run and never written to the output (the script checks this).
import { spawn, execFileSync } from 'node:child_process';
import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const here = path.dirname(fileURLToPath(import.meta.url));
const repoRoot = path.resolve(here, '..', '..', '..');
const argv = process.argv.slice(2);
const flag = (n) => argv.includes(n);
const onlyValue = flag('--only') ? argv[argv.indexOf('--only') + 1] : null;
const srcArg = argv.find((a) => !a.startsWith('--') && a !== onlyValue);
const onlyList = onlyValue ? onlyValue.split(',') : null;
const withPostgres = !flag('--no-postgres');
const javaCopy = !flag('--no-java-copy');

if (!srcArg) fail('usage: node capture.mjs <scratch-copy-of-source> [--only A,B] [--no-postgres] [--no-java-copy]');
const srcDir = path.resolve(srcArg);
if (srcDir === path.join(repoRoot, 'source') || srcDir.startsWith(path.join(repoRoot, 'source') + path.sep)) fail('refusing to build inside the repository source/ folder: use a scratch copy');
const project = path.join(srcDir, 'AiToolkitNetApi');
if (!fs.existsSync(path.join(project, 'AiToolkitNetApi.csproj'))) fail('no AiToolkitNetApi.csproj under ' + srcDir);

function fail(msg) {
  console.error(msg);
  process.exit(1);
}

const PORT = 5099;
const BASE = `http://127.0.0.1:${PORT}`;
const PG_PORT = 55432;
const ORDER = ['A', 'B', 'C', 'C443', 'D', 'E', 'F', 'G'];
const secretValues = [];
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const b64u = (o) => Buffer.from(typeof o === 'string' ? o : JSON.stringify(o)).toString('base64url');

function randomSecret(bytes) {
  const s = crypto.randomBytes(bytes * 2).toString('base64url').slice(0, bytes);
  secretValues.push(s);
  return s;
}

// ------------------------------------------------------------------ expansion of case values
function expand(v) {
  if (Array.isArray(v)) return v.map(expand);
  if (v && typeof v === 'object') {
    if ('$now' in v) return Math.floor(Date.now() / 1000) + v.$now;
    if ('$repeat' in v) return v.$repeat[0].repeat(v.$repeat[1]);
    return Object.fromEntries(Object.entries(v).map(([k, x]) => [k, expand(x)]));
  }
  return v;
}

function signJwt(secret, alg, header, claims) {
  const data = `${b64u({ alg, typ: 'JWT', ...header })}.${b64u(claims)}`;
  const mac = { HS256: 'sha256', HS384: 'sha384', HS512: 'sha512' }[alg];
  const sig = alg === 'none' ? '' : crypto.createHmac(mac, secret).update(data).digest('base64url');
  return `${data}.${sig}`;
}

function buildToken(ref, sc) {
  const recipe = typeof ref === 'string' ? sc.def.tokens[ref] : ref;
  if (recipe.literal !== undefined) return recipe.literal;
  const auth = sc.def.config.auth;
  const claims = { iss: auth.issuer, aud: auth.audience, iat: Math.floor(Date.now() / 1000), exp: Math.floor(Date.now() / 1000) + 3600, ...expand(recipe.claims ?? {}) };
  for (const k of recipe.omit ?? []) delete claims[k];
  const secret = recipe.secret === 'primary' ? sc.primary : sc.extra[recipe.secret];
  return signJwt(secret, recipe.alg ?? 'HS256', recipe.header ?? {}, claims);
}

// ------------------------------------------------------------------ running the application
console.log('building the scratch copy (writes only inside it)...');
execFileSync('dotnet', ['build', project, '-v', 'q', '--nologo'], { stdio: 'inherit', timeout: 600000 });
const dotnetVersion = execFileSync('dotnet', ['--version'], { cwd: srcDir }).toString().trim();

function startApp(env, appArgs) {
  const logs = [];
  const child = spawn('dotnet', ['run', '--no-build', '--no-launch-profile', '--project', project, ...(appArgs.length ? ['--', ...appArgs] : [])], {
    env: { ...process.env, ASPNETCORE_ENVIRONMENT: 'Production', ASPNETCORE_URLS: `http://127.0.0.1:${PORT}`, DOTNET_NOLOGO: '1', ...env },
    windowsHide: true,
  });
  const onData = (d) => d.toString().split(/\r?\n/).filter(Boolean).forEach((l) => logs.push(l));
  child.stdout.on('data', onData);
  child.stderr.on('data', onData);
  const stop = async () => {
    if (process.platform === 'win32') spawn('taskkill', ['/pid', String(child.pid), '/T', '/F']);
    else child.kill('SIGTERM');
    await sleep(1500);
  };
  return { logs, stop };
}

async function waitUp() {
  for (let i = 0; i < 90; i++) {
    try {
      await fetch(`${BASE}/api/status/ping`, { redirect: 'manual' });
      return;
    } catch {
      await sleep(1000);
    }
  }
  throw new Error('the application did not start');
}

function appEnvironment(sc, pgConnection) {
  const c = sc.def.config;
  const env = {
    Database__ConnectionString: c.database === 'postgres' ? pgConnection : 'InMemory',
    Auth__Secret: sc.primary,
    Auth__Issuer: c.auth.issuer,
    Auth__Audience: c.auth.audience,
    Auth__RequireHttpsMetadata: String(c.auth.requireHttpsMetadata),
  };
  const appArgs = [];
  if (c.auth.authority) env.Auth__Authority = c.auth.authority;
  else appArgs.push('--Auth:Authority='); // an empty value cannot be set through the environment on Windows
  if (c.httpsPort) env.ASPNETCORE_HTTPS_PORT = String(c.httpsPort);
  return { env, appArgs };
}

// ------------------------------------------------------------------ one HTTP call
async function send(sc, step, pathOverride) {
  const headers = { ...(step.headers ?? {}) };
  if (step.token !== undefined) headers.authorization = `${step.scheme ?? 'Bearer'} ${buildToken(step.token, sc)}`;
  let payload;
  if (step.body !== undefined) payload = step.body;
  else if (step.json !== undefined) {
    payload = JSON.stringify(expand(step.json));
    if (!headers['content-type']) headers['content-type'] = 'application/json';
  }
  let p = pathOverride ?? step.path;
  p = p.replace(/\{token:(\w+)\}/g, (_, name) => buildToken(name, sc));
  const res = await fetch(`${BASE}${p}`, { method: step.method, headers, body: payload, redirect: 'manual' });
  const text = await res.text();
  return { status: res.status, headers: Object.fromEntries([...res.headers]), text };
}

// ------------------------------------------------------------------ normalisation (see README.md)
const ISO = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(\.\d{1,7})?Z$/;
const TRACE = /^00-[0-9a-f]{32}-[0-9a-f]{16}-00$/;
const stats = { timestampDigits: {}, trailingZeroSeen: false, violations: [] };

function normString(s, ctx) {
  return s.replace(/PKG-\d{5}/g, (m) => (ctx.supplied.has(m) ? m : '<generated>'));
}

function normErrors(errors, ctx) {
  const out = {};
  for (const k of Object.keys(errors).sort()) {
    const parser = k === '$' || k.startsWith('$.');
    out[k] = errors[k].map((m) => (parser ? '<parser-message>' : normString(m, ctx)));
  }
  return out;
}

function normNode(v, ctx, key) {
  if (Array.isArray(v)) return v.map((x) => normNode(x, ctx, key));
  if (v && typeof v === 'object') {
    const out = {};
    for (const k of Object.keys(v).sort()) {
      if (k === 'traceId') {
        if (!TRACE.test(v[k])) stats.violations.push(`traceId format: ${ctx.id}`);
        out[k] = '<trace>';
      } else if (k === 'errors') out[k] = normErrors(v[k], ctx);
      else out[k] = normNode(v[k], ctx, k);
    }
    return out;
  }
  if (typeof v === 'string') {
    if ((key === 'createdAt' || key === 'timestamp') && v.length > 10) {
      if (!ISO.test(v)) stats.violations.push(`timestamp format in ${ctx.id}: ${v}`);
      else {
        const frac = (v.split('.')[1] ?? '').replace('Z', '');
        stats.timestampDigits[frac.length] = (stats.timestampDigits[frac.length] ?? 0) + 1;
        if (frac.endsWith('0')) stats.trailingZeroSeen = true;
      }
      return '<timestamp>';
    }
    return normString(v, ctx);
  }
  return v;
}

function normHeaders(h, ctx) {
  const out = {};
  if (h['content-type']) out['content-type'] = h['content-type'].split(';')[0].trim().toLowerCase();
  for (const k of ['location', 'www-authenticate', 'allow', 'cache-control', 'pragma', 'expires']) if (h[k] !== undefined) out[k] = h[k];
  if (out['www-authenticate']) out['www-authenticate'] = out['www-authenticate'].replace(/,\s*error_description="[^"]*"/, '');
  if (out.location) out.location = normString(out.location.split(BASE).join('<base>').replace(/^https:\/\/127\.0\.0\.1/, 'https://<host>'), ctx);
  return out;
}

function normResponse(raw, step, ctx) {
  const entry = { id: step.id, status: raw.status, headers: normHeaders(raw.headers, ctx) };
  const ct = (raw.headers['content-type'] ?? '').toLowerCase();
  if (raw.text.length > 0) {
    if (ct.includes('json')) {
      const parsed = JSON.parse(raw.text);
      if (step.summary === 'array') {
        const ts = parsed.map((x) => Date.parse(x.createdAt));
        const ids = parsed.map((x) => x.id);
        entry.bodySummary = {
          count: parsed.length,
          first: normNode(parsed[0], ctx, null),
          createdAtDescending: ts.every((t, i) => i === 0 || ts[i - 1] >= t),
          idsDescending: ids.every((x, i) => i === 0 || ids[i - 1] > x),
          trackingNumbersUnique: new Set(parsed.map((x) => x.trackingNumber)).size === parsed.length,
        };
        for (const x of parsed) normNode(x, ctx, null); // collects timestamp statistics
      } else entry.body = normNode(parsed, ctx, null);
    } else entry.body = normString(raw.text.trim(), ctx);
  }
  return entry;
}

// ------------------------------------------------------------------ scenarios
const results = {};
const docker = (...a) => execFileSync('docker', a, { stdio: ['ignore', 'pipe', 'pipe'], timeout: 300000 }).toString();

async function runScenario(def, pg) {
  console.log(`\n=== scenario ${def.scenario} ===`);
  const sc = { def, primary: randomSecret(def.config.auth.secretBytes), extra: {} };
  for (const [name, spec] of Object.entries(def.secrets ?? {})) sc.extra[name] = randomSecret(spec.bytes);
  const supplied = new Set((JSON.stringify(def.steps).match(/PKG-\d{5}/g) ?? []));
  const { env, appArgs } = appEnvironment(sc, pg?.connection);
  const app = startApp(env, appArgs);
  const entries = [];
  try {
    await waitUp();
    for (const step of def.steps) {
      const ctx = { id: step.id, supplied };
      const mark = app.logs.length;
      const kind = step.kind ?? 'request';
      if (kind === 'request') {
        const raw = await send(sc, step);
        const entry = normResponse(raw, step, ctx);
        if (step.creator) {
          await sleep(150);
          const line = app.logs.slice(mark).map((l) => l.trim()).find((l) => /registered successfully by/.test(l));
          const m = line?.match(/registered successfully by(?: (.*))?$/);
          entry.creator = m ? (m[1] ?? '') : null;
        }
        if (raw.status === 401) console.log(`   (console only) rejection: ${raw.headers['www-authenticate'] ?? ''}`);
        entries.push(entry);
        console.log(`${step.id} ${step.method} ${step.path.slice(0, 50)} -> ${entry.status}${entry.creator !== undefined ? ` creator=${JSON.stringify(entry.creator)}` : ''}${entry.bodySummary ? ` count=${entry.bodySummary.count}` : ''}`);
      } else if (kind === 'bulk') {
        let created = 0;
        for (let i = 0; i < step.count; i++) {
          const json = JSON.parse(JSON.stringify(step.json).replace('{i}', String(i)));
          const r = await send(sc, { method: 'POST', path: '/api/packages', token: step.token, json });
          if (r.status === 201) created++;
        }
        entries.push({ id: step.id, kind, count: step.count, created });
        console.log(`${step.id} bulk ${step.count} -> created ${created}`);
      } else if (kind === 'burst') {
        const rawList = await Promise.all(Array.from({ length: step.count }, () => send(sc, step)));
        const counts = {};
        for (const r of rawList) counts[r.status] = (counts[r.status] ?? 0) + 1;
        const exactlyOk = Object.entries(step.assert.exactly).every(([s, n]) => counts[s] === n);
        const allowedOk = Object.keys(counts).every((s) => step.assert.allowed.includes(Number(s)));
        const sample = {};
        for (const r of rawList) if (r.status >= 300 && !sample[r.status]) sample[r.status] = normNode(JSON.parse(r.text), ctx, null);
        entries.push({ id: step.id, kind, count: step.count, assert: step.assert, observedCounts: counts, assertionHolds: exactlyOk && allowedOk, sampleBodies: sample });
        console.log(`${step.id} burst ${step.count} -> ${JSON.stringify(counts)} assertionHolds=${exactlyOk && allowedOk}`);
      } else if (kind === 'stopDatabase') {
        docker('stop', pg.container);
        await sleep(1500);
        entries.push({ id: step.id, kind });
        console.log(`${step.id} database stopped`);
      }
    }
  } catch (e) {
    console.log(`scenario ${def.scenario} failed: ${e.message}`);
    stats.violations.push(`scenario ${def.scenario} failed: ${e.message}`);
  }
  await app.stop();
  results[def.scenario] = entries;
}

const defs = ORDER.map((n) => JSON.parse(fs.readFileSync(path.join(here, 'cases', `${n}.json`), 'utf8'))).filter((d) => !onlyList || onlyList.includes(d.scenario));
for (const d of defs) if (d.config.database === 'postgres' && !withPostgres) console.log(`skipping scenario ${d.scenario} (--no-postgres)`);
const toRun = defs.filter((d) => withPostgres || d.config.database !== 'postgres');

let pg = null;
if (toRun.some((d) => d.config.database === 'postgres')) {
  const password = randomSecret(24);
  pg = { container: `aitoolkit-capture-pg-${crypto.randomBytes(3).toString('hex')}`, connection: `Host=127.0.0.1;Port=${PG_PORT};Database=aitoolkitdb;Username=postgres;Password=${password}` };
  console.log('starting a disposable PostgreSQL container...');
  docker('run', '-d', '--rm', '--name', pg.container, '-e', `POSTGRES_PASSWORD=${password}`, '-e', 'POSTGRES_DB=aitoolkitdb', '-p', `127.0.0.1:${PG_PORT}:5432`, 'postgres:16-alpine');
  for (let i = 0; i < 40; i++) {
    try {
      docker('exec', pg.container, 'pg_isready', '-U', 'postgres', '-d', 'aitoolkitdb');
      break;
    } catch {
      await sleep(1000);
    }
  }
  await sleep(2000);
  const ddl = `CREATE TABLE "Packages" ("Id" integer GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "TrackingNumber" varchar(50) NOT NULL, "ShipmentReference" varchar(100), "OriginWarehouse" varchar(200) NOT NULL, "FinalDestination" varchar(200) NOT NULL, "CurrentStatus" varchar(50) NOT NULL, "CreatedAt" timestamptz NOT NULL, "CreatedBy" varchar(200) NOT NULL); CREATE UNIQUE INDEX "IX_Packages_TrackingNumber" ON "Packages" ("TrackingNumber");`;
  docker('exec', pg.container, 'psql', '-U', 'postgres', '-d', 'aitoolkitdb', '-c', ddl);
}

try {
  for (const d of toRun) await runScenario(d, pg);
} finally {
  if (pg) {
    try {
      docker('rm', '-f', pg.container);
    } catch {
      /* already removed (started with --rm) */
    }
  }
}

// ------------------------------------------------------------------ output and checks
const expectedDir = path.join(here, 'expected');
fs.mkdirSync(expectedDir, { recursive: true });
const written = [];
for (const [name, entries] of Object.entries(results)) {
  const text = JSON.stringify({ scenario: name, results: entries }, null, 2) + '\n';
  const leaks = [];
  if (/eyJ[A-Za-z0-9_-]{10,}/.test(text)) leaks.push('a JWT-like string');
  for (const s of secretValues) if (s.length >= 8 && text.includes(s)) leaks.push('a secret value');
  if (text.includes('127.0.0.1:5099') || text.includes('localhost')) leaks.push('a host or port');
  if (leaks.length) fail(`refusing to write expected/${name}.json: it contains ${leaks.join(', ')}`);
  fs.writeFileSync(path.join(expectedDir, `${name}.json`), text);
  written.push(name);
}
const meta = { recordedOn: new Date().toISOString().slice(0, 10), dotnetSdk: dotnetVersion, scenarios: written, timestampFractionalDigits: stats.timestampDigits, trailingZeroInTimestampSeen: stats.trailingZeroSeen, violations: stats.violations };
if (!onlyList) fs.writeFileSync(path.join(expectedDir, '_meta.json'), JSON.stringify(meta, null, 2) + '\n');
console.log('\nwrote expected results for', written.join(', '));
console.log('timestamp fractional digits seen:', JSON.stringify(stats.timestampDigits), '| trailing zero seen:', stats.trailingZeroSeen);
if (stats.violations.length) console.log('VIOLATIONS:', stats.violations);

if (javaCopy) {
  const dest = path.join(repoRoot, 'java', 'src', 'test', 'resources', 'parity');
  for (const sub of ['cases', 'expected']) fs.mkdirSync(path.join(dest, sub), { recursive: true });
  for (const n of ORDER) fs.copyFileSync(path.join(here, 'cases', `${n}.json`), path.join(dest, 'cases', `${n}.json`));
  for (const n of written) fs.copyFileSync(path.join(expectedDir, `${n}.json`), path.join(dest, 'expected', `${n}.json`));
  console.log('copied cases and expected results to', path.relative(repoRoot, dest));
}
if (stats.violations.length) process.exit(2);
