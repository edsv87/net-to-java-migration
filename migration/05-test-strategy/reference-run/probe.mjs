// Reference run of the .NET API: records observed HTTP behaviour as evidence for the test strategy.
// Usage: node probe.mjs <scratch-copy-of-source-dir> [--postgres]
// The scratch copy must live outside the repository source tree (the script builds into it).
// Secrets and tokens are random per run and are never written to the results file.
import { spawn, execFileSync } from 'node:child_process';
import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const here = path.dirname(fileURLToPath(import.meta.url));
const srcDir = path.resolve(process.argv[2] ?? '');
const withPostgres = process.argv.includes('--postgres');
const project = path.join(srcDir, 'AiToolkitNetApi');
if (!process.argv[2] || !fs.existsSync(path.join(project, 'AiToolkitNetApi.csproj'))) {
  console.error('usage: node probe.mjs <scratch-copy-of-source-dir> [--postgres]');
  process.exit(1);
}
const PORT = 5099;
const BASE = `http://127.0.0.1:${PORT}`;
const PG_PORT = 55432;
const secrets = [];
const rnd = () => { const s = crypto.randomBytes(36).toString('base64url'); secrets.push(s); return s; };
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

const b64u = (o) => Buffer.from(typeof o === 'string' ? o : JSON.stringify(o)).toString('base64url');
function jwt({ secret, alg = 'HS256', claims, header = {} }) {
  const data = `${b64u({ alg, typ: 'JWT', ...header })}.${b64u(claims)}`;
  const mac = { HS256: 'sha256', HS384: 'sha384', HS512: 'sha512' }[alg];
  const sig = alg === 'none' ? '' : crypto.createHmac(mac, secret).update(data).digest('base64url');
  return `${data}.${sig}`;
}

console.log('building scratch copy (writes only inside the scratch folder)...');
execFileSync('dotnet', ['build', project, '-v', 'q', '--nologo'], { stdio: 'inherit', timeout: 600000 });
const dotnetVersion = execFileSync('dotnet', ['--version'], { cwd: srcDir }).toString().trim();

function startApp(env, args = []) {
  const logs = [];
  const child = spawn('dotnet', ['run', '--no-build', '--no-launch-profile', '--project', project, ...(args.length ? ['--', ...args] : [])], {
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
  return { child, logs, stop };
}
async function waitUp() {
  for (let i = 0; i < 90; i++) {
    try { await fetch(`${BASE}/api/status/ping`, { redirect: 'manual' }); return; } catch { await sleep(1000); }
  }
  throw new Error('app did not start');
}

const results = { meta: { date: new Date().toISOString(), dotnetSdk: dotnetVersion, environment: 'Production', note: 'tokens and secrets are random per run and not recorded' }, scenarios: [] };
const redact = (text) => secrets.reduce((t, s) => t.split(s).join('<redacted>'), text).replace(/eyJ[A-Za-z0-9_-]{10,}\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]*/g, '<token>');

async function call(sc, label, method, p, { token, headers = {}, body, raw, expectLogs } = {}) {
  const h = { ...headers };
  if (token) h.authorization = `Bearer ${token}`;
  let payload = raw;
  if (payload === undefined && body !== undefined) payload = JSON.stringify(body);
  if (payload !== undefined && !h['content-type'] && body !== undefined) h['content-type'] = 'application/json';
  const logMark = sc.app.logs.length;
  let rec;
  try {
    const res = await fetch(`${BASE}${p}`, { method, headers: h, body: payload, redirect: 'manual' });
    const text = await res.text();
    const rh = Object.fromEntries([...res.headers].filter(([k]) => k !== 'date'));
    rec = { id: `${sc.name}.${String(sc.probes.length + 1).padStart(3, '0')}`, label, request: { method, path: p, auth: token ? 'bearer' : 'none', headers: { ...h, authorization: h.authorization ? '<token>' : undefined }, body: raw !== undefined ? raw : body }, status: res.status, headers: rh, body: text.slice(0, 1500) };
  } catch (e) {
    rec = { id: `${sc.name}.${String(sc.probes.length + 1).padStart(3, '0')}`, label, request: { method, path: p }, error: String(e.cause?.code ?? e.message) };
  }
  if (expectLogs) { await sleep(150); rec.logs = sc.app.logs.slice(logMark).filter((l) => /registered successfully by|fail|rror|xception/i.test(l)).map((l) => l.trim()).slice(0, 6); }
  sc.probes.push(rec);
  const ct = rec.headers?.['content-type'] ?? '';
  console.log(`${rec.id} ${method} ${p} [${label}] -> ${rec.status ?? rec.error} ${ct ? `ct=${ct} ` : ''}${rec.headers?.location ? `loc=${rec.headers.location} ` : ''}${(rec.body ?? '').replace(/\s+/g, ' ').slice(0, 130)}${rec.logs?.length ? ` LOG: ${rec.logs.join(' | ').slice(0, 160)}` : ''}`);
  return rec;
}

async function scenario(name, env, fn, args = []) {
  console.log(`\n=== scenario ${name} ===`);
  const app = startApp(env, args);
  const sc = { name, env: Object.fromEntries(Object.entries(env).map(([k, v]) => [k, /SECRET|PASSWORD|Password/i.test(k + v) ? '<redacted>' : v])), probes: [], app };
  try { await waitUp(); await fn(sc); } catch (e) { console.log(`scenario ${name} failed: ${e.message}`); sc.error = e.message; }
  await app.stop();
  sc.startupAndLogs = app.logs.map((l) => l.trim()).slice(0, 250);
  delete sc.app;
  results.scenarios.push(sc);
}

const goodBody = (extra = {}) => ({ originWarehouse: 'Hamburg Hub', finalDestination: 'Berlin Hub', ...extra });
const now = () => Math.floor(Date.now() / 1000);

// ---------- scenario A: in-memory store, symmetric secret, unreachable authority ----------
{
  const secret = rnd();
  const ISS = 'probe-issuer', AUD = 'probe-audience';
  const claims = (o = {}) => ({ iss: ISS, aud: AUD, iat: now(), exp: now() + 3600, ...o });
  const tok = (o = {}, alg = 'HS256', sec = secret, header) => jwt({ secret: sec, alg, claims: claims(o), header });
  await scenario('A', { Database__ConnectionString: 'InMemory', Auth__Secret: secret, Auth__Issuer: ISS, Auth__Audience: AUD, Auth__Authority: 'http://127.0.0.1:9', Auth__RequireHttpsMetadata: 'false' }, async (sc) => {
    const T = tok({ name: 'alice' });
    // registration and validation
    await call(sc, 'register without token', 'POST', '/api/packages', { body: goodBody() });
    await call(sc, 'register with garbage token', 'POST', '/api/packages', { token: 'not.a.token', body: goodBody() });
    await call(sc, 'register valid, generated number', 'POST', '/api/packages', { token: T, body: goodBody({ shipmentReference: 'SHIP-1' }), expectLogs: true });
    await call(sc, 'register custom number', 'POST', '/api/packages', { token: T, body: goodBody({ trackingNumber: 'PKG-12345' }), expectLogs: true });
    await call(sc, 'register duplicate number', 'POST', '/api/packages', { token: T, body: goodBody({ trackingNumber: 'PKG-12345' }) });
    await call(sc, 'invalid tracking INVALID123', 'POST', '/api/packages', { token: T, body: goodBody({ trackingNumber: 'INVALID123' }) });
    await call(sc, 'empty tracking number', 'POST', '/api/packages', { token: T, body: goodBody({ trackingNumber: '' }) });
    await call(sc, 'whitespace tracking number', 'POST', '/api/packages', { token: T, body: goodBody({ trackingNumber: '  ' }) });
    await call(sc, 'lowercase tracking number', 'POST', '/api/packages', { token: T, body: goodBody({ trackingNumber: 'pkg-12347' }) });
    await call(sc, 'fullwidth digits tracking number', 'POST', '/api/packages', { token: T, body: goodBody({ trackingNumber: 'PKG-１２３４５' }) });
    await call(sc, 'arabic-indic digits tracking number', 'POST', '/api/packages', { token: T, body: goodBody({ trackingNumber: 'PKG-٠١٢٣٤' }) });
    await call(sc, 'trailing newline tracking number', 'POST', '/api/packages', { token: T, body: goodBody({ trackingNumber: 'PKG-12348\n' }) });
    await call(sc, 'missing originWarehouse', 'POST', '/api/packages', { token: T, body: { finalDestination: 'Berlin Hub' } });
    await call(sc, 'empty originWarehouse', 'POST', '/api/packages', { token: T, body: goodBody({ originWarehouse: '' }) });
    await call(sc, 'whitespace originWarehouse', 'POST', '/api/packages', { token: T, body: goodBody({ originWarehouse: '   ' }) });
    await call(sc, 'null originWarehouse', 'POST', '/api/packages', { token: T, body: goodBody({ originWarehouse: null }) });
    await call(sc, 'originWarehouse 201 chars', 'POST', '/api/packages', { token: T, body: goodBody({ originWarehouse: 'x'.repeat(201) }) });
    await call(sc, 'originWarehouse exactly 200 chars', 'POST', '/api/packages', { token: T, body: goodBody({ originWarehouse: 'x'.repeat(200) }) });
    await call(sc, 'shipmentReference 101 chars', 'POST', '/api/packages', { token: T, body: goodBody({ shipmentReference: 'x'.repeat(101) }) });
    await call(sc, 'PascalCase property names', 'POST', '/api/packages', { token: T, body: { OriginWarehouse: 'Pascal Hub', FinalDestination: 'Berlin Hub' } });
    await call(sc, 'unknown extra property', 'POST', '/api/packages', { token: T, body: goodBody({ unexpected: 1, createdBy: 'mallory', currentStatus: 'Delivered' }) });
    await call(sc, 'malformed JSON', 'POST', '/api/packages', { token: T, raw: '{', headers: { 'content-type': 'application/json' } });
    await call(sc, 'empty body with JSON content type', 'POST', '/api/packages', { token: T, raw: '', headers: { 'content-type': 'application/json' } });
    await call(sc, 'text/plain content type', 'POST', '/api/packages', { token: T, raw: '{"originWarehouse":"a","finalDestination":"b"}', headers: { 'content-type': 'text/plain' } });
    await call(sc, 'wrong type for field', 'POST', '/api/packages', { token: T, raw: '{"originWarehouse":5,"finalDestination":"b"}', headers: { 'content-type': 'application/json' } });
    // track
    await call(sc, 'track existing, no token', 'GET', '/api/packages/track/PKG-12345');
    await call(sc, 'track unknown', 'GET', '/api/packages/track/PKG-00000');
    await call(sc, 'track existing with garbage token', 'GET', '/api/packages/track/PKG-12345', { token: 'not.a.token' });
    await call(sc, 'track existing with expired token', 'GET', '/api/packages/track/PKG-12345', { token: tok({ exp: now() - 3600 }) });
    await call(sc, 'track path in other casing', 'GET', '/API/PACKAGES/TRACK/PKG-12345');
    await call(sc, 'track trailing slash', 'GET', '/api/packages/track/PKG-12345/');
    await call(sc, 'track lowercase number', 'GET', '/api/packages/track/pkg-12345');
    // by id
    await call(sc, 'get by id without token', 'GET', '/api/packages/1');
    await call(sc, 'get by id 1', 'GET', '/api/packages/1', { token: T });
    await call(sc, 'get by id unknown', 'GET', '/api/packages/99999', { token: T });
    await call(sc, 'get by id non-integer', 'GET', '/api/packages/abc', { token: T });
    await call(sc, 'get by id negative', 'GET', '/api/packages/-1', { token: T });
    await call(sc, 'get by id overflow', 'GET', '/api/packages/99999999999', { token: T });
    await call(sc, 'get by id decimal', 'GET', '/api/packages/1.5', { token: T });
    // list
    await call(sc, 'list without token', 'GET', '/api/packages');
    const list = await call(sc, 'list default', 'GET', '/api/packages', { token: T });
    try {
      const arr = JSON.parse(list.body);
      const times = arr.map((x) => Date.parse(x.createdAt));
      list.derived = { count: arr.length, createdAtDescending: times.every((t, i) => i === 0 || times[i - 1] >= t), ids: arr.map((x) => x.id) };
      console.log('   derived', JSON.stringify(list.derived));
    } catch { /* body not JSON */ }
    await call(sc, 'list skip=1 take=2', 'GET', '/api/packages?skip=1&take=2', { token: T });
    await call(sc, 'list take=0', 'GET', '/api/packages?take=0', { token: T });
    await call(sc, 'list skip=-1', 'GET', '/api/packages?skip=-1', { token: T });
    await call(sc, 'list take=-1', 'GET', '/api/packages?take=-1', { token: T });
    await call(sc, 'list skip=abc', 'GET', '/api/packages?skip=abc', { token: T });
    await call(sc, 'list take=abc', 'GET', '/api/packages?take=abc', { token: T });
    await call(sc, 'list skip=99999', 'GET', '/api/packages?skip=99999', { token: T });
    await call(sc, 'list trailing slash', 'GET', '/api/packages/', { token: T });
    for (let i = 0; i < 105; i++) await fetch(`${BASE}/api/packages`, { method: 'POST', headers: { 'content-type': 'application/json', authorization: `Bearer ${T}` }, body: JSON.stringify(goodBody({ originWarehouse: `Bulk ${i}` })) }).then((r) => r.text());
    const big = await call(sc, 'list take=500 after 105 more packages', 'GET', '/api/packages?take=500', { token: T });
    try { big.derived = { count: JSON.parse(big.body.length < 1500 ? big.body : '[]').length, note: 'body truncated in record; count taken from a full fetch below' }; } catch { /* ignore */ }
    const full = await fetch(`${BASE}/api/packages?take=500`, { headers: { authorization: `Bearer ${T}` } }).then((r) => r.json());
    big.derived = { count: full.length };
    console.log('   derived', JSON.stringify(big.derived));
    // status, health, framework
    await call(sc, 'status', 'GET', '/api/status');
    await call(sc, 'ping', 'GET', '/api/status/ping');
    await call(sc, 'health', 'GET', '/health');
    await call(sc, 'unknown path', 'GET', '/nope');
    await call(sc, 'unknown path under api', 'GET', '/api/nothing');
    await call(sc, 'DELETE on packages (method not allowed)', 'DELETE', '/api/packages', { token: T });
    await call(sc, 'POST on status (method not allowed)', 'POST', '/api/status');
    await call(sc, 'OPTIONS on packages', 'OPTIONS', '/api/packages');
    await call(sc, 'HEAD on status', 'HEAD', '/api/status');
    // authentication variations: result and the user name written to the log
    const body = () => goodBody();
    const auth = async (label, token, headers) => call(sc, `auth: ${label}`, 'POST', '/api/packages', { token, headers, body: body(), expectLogs: true });
    await auth('HS256 valid, name=alice', tok({ name: 'alice' }));
    await auth('HS384 valid', tok({ name: 'alice' }, 'HS384'));
    await auth('HS512 valid', tok({ name: 'alice' }, 'HS512'));
    await auth('wrong signature', tok({ name: 'alice' }, 'HS256', rnd()));
    await auth('wrong issuer', tok({ iss: 'other', name: 'alice' }));
    await auth('wrong audience', tok({ aud: 'other', name: 'alice' }));
    await auth('audience as array containing the right one', tok({ aud: ['x', AUD], name: 'alice' }));
    await auth('expired 2 minutes ago', tok({ exp: now() - 120, name: 'alice' }));
    await auth('expired 6 minutes ago', tok({ exp: now() - 360, name: 'alice' }));
    await auth('not valid before +2 minutes', tok({ nbf: now() + 120, name: 'alice' }));
    await auth('not valid before +10 minutes', tok({ nbf: now() + 600, name: 'alice' }));
    await auth('no exp claim', jwt({ secret, claims: { iss: ISS, aud: AUD, name: 'alice' } }));
    await auth('only sub claim', tok({ sub: 'sub-1' }));
    await auth('only unique_name claim', tok({ unique_name: 'uniq-1' }));
    await auth('only preferred_username claim', tok({ preferred_username: 'pref-1' }));
    await auth('name and sub both', tok({ name: 'alice', sub: 'sub-1' }));
    await auth('claim type URI name', tok({ 'http://schemas.xmlsoap.org/ws/2005/12/identity/claims/name': 'uri-name' }));
    await auth('alg none', jwt({ secret, alg: 'none', claims: claims({ name: 'alice' }) }));
    await auth('lowercase bearer scheme', undefined, { authorization: `bearer ${T}` });
    await auth('token in query string only', undefined);
    await call(sc, 'auth: access_token in query string', 'POST', `/api/packages?access_token=${T}`, { body: body() });
    await call(sc, 'auth: Basic scheme', 'POST', '/api/packages', { headers: { authorization: 'Basic dXNlcjpwYXNz' }, body: body() });
  });
}

// ---------- scenario B: authority not configured, secret only ----------
{
  const secret = rnd();
  const claims = (o = {}) => ({ iss: 'probe-issuer', aud: 'probe-audience', iat: now(), exp: now() + 3600, ...o });
  await scenario('B', { Database__ConnectionString: 'InMemory', Auth__Secret: secret, Auth__Issuer: 'probe-issuer', Auth__Audience: 'probe-audience', Auth__RequireHttpsMetadata: 'false' }, async (sc) => {
    await call(sc, 'valid HS256 token, no authority', 'POST', '/api/packages', { token: jwt({ secret, claims: claims({ name: 'alice' }) }), body: goodBody(), expectLogs: true });
    await call(sc, 'wrong signature, no authority', 'POST', '/api/packages', { token: jwt({ secret: rnd(), claims: claims({ name: 'alice' }) }), body: goodBody() });
  }, ['--Auth:Authority=']);
}

// ---------- scenario E: long secret (96 bytes), all HMAC algorithms, claim precedence ----------
{
  const secret = crypto.randomBytes(72).toString('base64url');
  secrets.push(secret);
  const claims = (o = {}) => ({ iss: 'probe-issuer', aud: 'probe-audience', iat: now(), exp: now() + 3600, ...o });
  await scenario('E', { Database__ConnectionString: 'InMemory', Auth__Secret: secret, Auth__Issuer: 'probe-issuer', Auth__Audience: 'probe-audience', Auth__RequireHttpsMetadata: 'false' }, async (sc) => {
    for (const alg of ['HS256', 'HS384', 'HS512']) {
      await call(sc, `${alg} with a 96-byte secret`, 'POST', '/api/packages', { token: jwt({ secret, alg, claims: claims({ unique_name: 'uniq-1' }) }), body: goodBody(), expectLogs: true });
    }
    await call(sc, 'name and unique_name both present', 'POST', '/api/packages', { token: jwt({ secret, claims: claims({ name: 'n-1', unique_name: 'uniq-2' }) }), body: goodBody(), expectLogs: true });
    await call(sc, 'unique_name and sub both present', 'POST', '/api/packages', { token: jwt({ secret, claims: claims({ sub: 's-1', unique_name: 'uniq-3' }) }), body: goodBody(), expectLogs: true });
    await call(sc, 'empty unique_name', 'POST', '/api/packages', { token: jwt({ secret, claims: claims({ unique_name: '' }) }), body: goodBody(), expectLogs: true });
  }, ['--Auth:Authority=']);
}

// ---------- scenario C: HTTPS redirection ----------
await scenario('C', { Database__ConnectionString: 'InMemory', Auth__Secret: rnd(), Auth__Authority: 'http://127.0.0.1:9', Auth__RequireHttpsMetadata: 'false', ASPNETCORE_HTTPS_PORT: '5098' }, async (sc) => {
  await call(sc, 'GET status over http with https port known', 'GET', '/api/status');
  await call(sc, 'POST packages over http with https port known', 'POST', '/api/packages', { body: goodBody() });
  await call(sc, 'GET health over http with https port known', 'GET', '/health');
  await call(sc, 'GET with X-Forwarded-Proto https', 'GET', '/api/status', { headers: { 'x-forwarded-proto': 'https' } });
});

// ---------- scenario D: PostgreSQL ----------
if (withPostgres) {
  const pgPass = rnd();
  const container = `aitoolkit-probe-pg-${crypto.randomBytes(3).toString('hex')}`;
  const docker = (...a) => execFileSync('docker', a, { stdio: ['ignore', 'pipe', 'pipe'], timeout: 300000 }).toString();
  try {
    console.log('\nstarting disposable PostgreSQL container...');
    docker('run', '-d', '--rm', '--name', container, '-e', `POSTGRES_PASSWORD=${pgPass}`, '-e', 'POSTGRES_DB=aitoolkitdb', '-p', `127.0.0.1:${PG_PORT}:5432`, 'postgres:16-alpine');
    for (let i = 0; i < 40; i++) { try { docker('exec', container, 'pg_isready', '-U', 'postgres', '-d', 'aitoolkitdb'); break; } catch { await sleep(1000); } }
    await sleep(2000);
    const ddl = `CREATE TABLE "Packages" ("Id" integer GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "TrackingNumber" varchar(50) NOT NULL, "ShipmentReference" varchar(100), "OriginWarehouse" varchar(200) NOT NULL, "FinalDestination" varchar(200) NOT NULL, "CurrentStatus" varchar(50) NOT NULL, "CreatedAt" timestamptz NOT NULL, "CreatedBy" varchar(200) NOT NULL); CREATE UNIQUE INDEX "IX_Packages_TrackingNumber" ON "Packages" ("TrackingNumber");`;
    docker('exec', container, 'psql', '-U', 'postgres', '-d', 'aitoolkitdb', '-c', ddl);
    const secret = rnd();
    const T = jwt({ secret, claims: { iss: 'probe-issuer', aud: 'probe-audience', iat: now(), exp: now() + 3600, name: 'alice' } });
    await scenario('D', { Database__ConnectionString: `Host=127.0.0.1;Port=${PG_PORT};Database=aitoolkitdb;Username=postgres;Password=${pgPass}`, Auth__Secret: secret, Auth__Issuer: 'probe-issuer', Auth__Audience: 'probe-audience', Auth__RequireHttpsMetadata: 'false' }, async (sc) => {
      await call(sc, 'health with database up', 'GET', '/health');
      for (let i = 0; i < 4; i++) await call(sc, `register ${i}`, 'POST', '/api/packages', { token: T, body: goodBody({ originWarehouse: `PG ${i}` }) });
      await call(sc, 'list default', 'GET', '/api/packages', { token: T });
      await call(sc, 'list skip=-1', 'GET', '/api/packages?skip=-1', { token: T });
      await call(sc, 'list take=-1', 'GET', '/api/packages?take=-1', { token: T });
      await call(sc, 'list take=0', 'GET', '/api/packages?take=0', { token: T });
      await call(sc, 'track unknown number', 'GET', '/api/packages/track/PKG-00000');
      const burstBody = JSON.stringify(goodBody({ trackingNumber: 'PKG-55555' }));
      const burst = await Promise.all(Array.from({ length: 20 }, () => fetch(`${BASE}/api/packages`, { method: 'POST', headers: { 'content-type': 'application/json', authorization: `Bearer ${T}` }, body: burstBody }).then(async (r) => ({ status: r.status, body: (await r.text()).slice(0, 160) }))));
      const counts = burst.reduce((m, r) => ({ ...m, [r.status]: (m[r.status] ?? 0) + 1 }), {});
      sc.probes.push({ id: `D.burst`, label: '20 concurrent registrations of the same tracking number', counts, sampleNon2xx: burst.filter((r) => r.status >= 300).slice(0, 2) });
      console.log('D.burst 20 concurrent same-number registrations ->', JSON.stringify(counts), JSON.stringify(burst.find((r) => r.status >= 500) ?? ''));
      docker('stop', container);
      await sleep(1500);
      await call(sc, 'health with database stopped', 'GET', '/health');
      await call(sc, 'track with database stopped', 'GET', '/api/packages/track/PKG-55555');
      await call(sc, 'register with database stopped', 'POST', '/api/packages', { token: T, body: goodBody(), expectLogs: true });
    }, ['--Auth:Authority=']);
  } catch (e) {
    console.log('postgres scenario failed:', e.message);
    results.scenarios.push({ name: 'D', error: String(e.message).slice(0, 300), probes: [] });
  } finally {
    try { docker('rm', '-f', container); } catch { /* already gone (started with --rm) */ }
  }
}

const out = redact(JSON.stringify(results, null, 2));
fs.writeFileSync(path.join(here, 'results.json'), out);
console.log(`\nwrote ${path.join(here, 'results.json')} (${out.length} bytes)`);
