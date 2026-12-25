// The real Circle server on a real SQLite, for the photos: same code, with people already in it. Only on the scratch branch.
import fs from 'node:fs'; import http from 'node:http'; import { DatabaseSync } from 'node:sqlite'; import { handle } from '../server/src/index.js';
const real = new DatabaseSync(':memory:'); real.exec(fs.readFileSync(new URL('../server/schema.sql', import.meta.url), 'utf8'));
const d1 = { prepare(sql) { const st = real.prepare(sql); let args = []; const q = { bind(...a) { args = a; return q; }, async first() { return st.get(...args) ?? null; }, async run() { return { meta: { changes: Number(st.run(...args).changes) } }; }, async all() { return { results: st.all(...args) }; } }; return q; } };
const env = { DB: d1, NOW: () => Date.parse('2026-11-27T06:30:00Z'), GOOGLE_PROJECT: '577670501709' };
const F = globalThis.fetch; globalThis.fetch = async (u, i) => new Response(JSON.stringify({ aud: '577670501709-a', sub: '1' + String(i.body).replace(/\D/g, '').padStart(8, '0'), expires_in: '900' }));
const post = async (p, b, s) => (await handle(new Request('https://x/v1/circle/' + p, { method: 'POST', headers: s ? { authorization: 'Bearer ' + s } : {}, body: JSON.stringify({ day: '2026-11-27', ...b }) }), env)).json();
const names = ['Asg', 'Kabir', 'Nisha', 'Rohan', 'Tara', 'Vikram'], s = [];
for (let i = 0; i < 6; i++) s.push((await post('signin', { token: 'token-abcdefghijklmnopqrst-' + (i + 1), name: names[i] })).session);
const a = await post('create', { name: 'UPSC 2027 friends', pro: true }, s[0]);
const b = await post('create', { name: 'Evening batch', pro: true }, s[3]);
for (const i of [1, 2, 3, 4, 5]) await post('join', { code: a.code, pro: true, score: i !== 5 }, s[i]);
for (const i of [0, 1]) await post('join', { code: b.code, pro: true }, s[i]);
const c = await post('create', { name: 'Library group', pro: true }, s[2]);
real.prepare("UPDATE members SET joined = '2026-11-02'").run();
const wk = [[88, 90, 91, 87], [94, 90, 92, 93], [85, 84, 88, 87], [80, 74, 79, 78], [70, 69, 72, 73], [60, 60, 60, 60]], last = [85, 91, 84, 79, 57, 60];
for (let i = 0; i < 6; i++) { const days = []; for (let d = 18; d <= 22; d++) days.push({ day: '2026-11-' + d, score: last[i], plan: last[i], focus: 70, study: 200 });
  wk[i].forEach((v, d) => days.push({ day: '2026-11-' + (23 + d), score: v, plan: Math.min(100, v + 2), focus: v - 3, study: 300 + 7 * v - 100 * i })); await post('days', { days }, s[i]); }
real.exec("INSERT INTO days SELECT person, '2026-11-16', score, plan, focus, study FROM days WHERE day = '2026-11-18'; INSERT INTO days SELECT person, '2026-11-17', score, plan, focus, study FROM days WHERE day = '2026-11-18'");
for (const i of [1, 2, 3, 4]) await post('share', { circle: a.circle, live: true }, s[i]);
await post('live', { state: 'study', left: 200, ago: 78 }, s[1]); await post('live', { state: 'study', left: 90, ago: 25 }, s[2]); await post('live', { state: 'break', left: 60, ago: 4 }, s[3]);
await post('session', { circle: b.circle, study: 50, rest: 10, rounds: 2, startIn: 0 }, s[3]);
fs.writeFileSync('/tmp/circle.env', `ME=${s[0]}\nCODE=${c.code}\n`);
http.createServer(async (q, r) => { let t = ''; for await (const x of q) t += x; const x = await handle(new Request('http://h' + q.url, { method: q.method, headers: q.headers, body: q.method === 'POST' ? t : undefined }), env); if (q.url.endsWith('/soon')) real.prepare('UPDATE together SET start = ?').run(env.NOW() - 48.7 * 60000);
  console.log(q.url, q.url.endsWith('/live') ? t.replace(/"/g, '') : '', x.status); r.writeHead(x.status, Object.fromEntries(x.headers)); r.end(await x.text()); }).listen(8787, () => console.log('up'));
