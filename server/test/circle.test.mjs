// Circle on a real SQLite: signing in, joining, what others see, the week's ranking, leaving and deleting.
import fs from 'node:fs';
import { handle } from '../src/index.js';
import { monday, plusDays, realToday, cleanName, contact, standing, rank } from '../src/circle.js';
let fails = 0;
const ok = (what, good) => { console.log((good ? 'PASS ' : 'FAIL ') + what); if (!good) fails++; };

ok('weeks start on Monday', monday('2026-12-24') === '2026-12-21' && monday('2026-12-21') === '2026-12-21' && monday('2026-12-27') === '2026-12-21' && plusDays('2026-12-31', 1) === '2027-01-01');
const noon = Date.parse('2026-12-24T12:00:00Z');
ok('today is a day that is today somewhere', realToday('2026-12-24', noon) && realToday('2026-12-25', noon) && !realToday('2026-12-28', noon) && !realToday('2026-02-31', noon) && !realToday("2026-12-24'", noon) && !realToday(5, noon));
ok('names are one clean line', cleanName('  Asg \n Kumar ', 24) === 'Asg Kumar' && cleanName('a\u202Egnp', 24) === 'a gnp' && cleanName('...', 24) === '' && cleanName(7, 24) === '' && [...cleanName('क'.repeat(40), 24)].length === 24 && cleanName('मीरा', 24) === 'मीरा');
ok('and hold no contact', contact('call 98765 43210') && contact('www.x.y') && contact('me@x') && contact('९८७६५४३२१०') && contact('study.com') && !contact('UPSC 2027 friends') && !contact('Batch 12, 2026-27') && !contact('A. Common'));
const R = (score, study = 60, plan = 80, focus = 70) => ({ score, plan, focus, study });
let w = standing({ '2026-12-21': R(90), '2026-12-22': R(70), '2026-12-24': R(80) }, '2026-12-21', '2026-12-24', []);
ok('a finished day without numbers counts as 0', w.score === 60 && w.study === 180 && w.plan === 80);
w = standing({ '2026-12-21': R(90), '2026-12-22': R(-1, 0, -1, -1) }, '2026-12-21', '2026-12-24', ['2026-12-23']);
ok('a day off, a paused day and an unfinished today do not count', w.score === 90 && w.plan === 80);
ok('nothing yet is no score', standing({}, '2026-12-24', '2026-12-24', []).score === -1);
const places = rank([{ name: 'B', score: 80, study: 1 }, { name: 'A', score: 80, study: 5 }, { name: 'C', score: 91 }, { name: 'D', score: -1 }, { name: 'E', score: 10 }]);
ok('the same score is the same place', places.map(p => p.name + p.rank).join() === 'C1,A2,B2,E4,D0');

const sqlite = await import('node:sqlite');
const real = new sqlite.DatabaseSync(':memory:');
real.exec(fs.readFileSync(new URL('../schema.sql', import.meta.url), 'utf8'));
const d1 = { prepare(sql) { const st = real.prepare(sql); let args = []; const q = { bind(...a) { args = a; return q; }, async first() { return st.get(...args) ?? null; },
  async run() { return { meta: { changes: Number(st.run(...args).changes) } }; }, async all() { return { results: st.all(...args) }; } }; return q; } };
let now = Date.parse('2026-12-24T06:00:00Z'), today = '2026-12-24';
const env = { DB: d1, NOW: () => now, GOOGLE_PROJECT: '344157082467', ID_PEPPER: 'pepper' };
const google = { asked: [] };
const realFetch = globalThis.fetch;
globalThis.fetch = async (url, init) => {
  google.asked.push([String(url), init]);
  if (google.down) return new Response('no', { status: 503 });
  if (google.noPost && init.method === 'POST') return new Response('no', { status: 404 });
  const t = decodeURIComponent(String(init.body || (String(url).split('?access_token=')[1] || '')).replace('access_token=', '')) || String((init.headers || {}).authorization).slice(7);
  const id = { asg: '1001', kabir: '1002', nisha: '1003', tara: '1004', evil: '1005' }[t.split('-')[0]];
  if (!id) return new Response('{"error":"invalid_token"}', { status: 400 });
  if (String(url).includes('userinfo')) return new Response(JSON.stringify({ sub: '10000' + id }));
  return new Response(JSON.stringify({ aud: (t.includes('other') ? '999999999999' : t.includes('prefix') ? '3441570824671' : '344157082467') + (t.includes('legacy') ? '' : '-abc') + '.apps.googleusercontent.com', sub: t.includes('nosub') ? undefined : '10000' + id, expires_in: t.includes('old') ? '0' : '3000' }));
};
const post = async (path, body, session, raw) => {
  const r = await handle(new Request('https://x.test/v1/circle/' + path, { method: 'POST', headers: session ? { authorization: 'Bearer ' + session } : {}, body: raw ?? JSON.stringify({ day: today, ...body }) }), env);
  return { status: r.status, ...(await r.json()) };
};
const tok = (n) => n + '-token-abcdefghijklmnop';
const enter = async (n, name) => (await post('signin', { token: tok(n), name })).session;

ok('a token of another app is refused', (await post('signin', { token: tok('evil-other'), name: 'E' })).status === 401 && (await post('signin', { token: tok('evil-prefix'), name: 'E' })).status === 401);
ok('so is one that has ended, and one Google does not know', (await post('signin', { token: tok('evil-old'), name: 'E' })).status === 401 && (await post('signin', { token: tok('nobody'), name: 'E' })).status === 401);
ok('and none at all', (await post('signin', { name: 'E' })).status === 401 && (await post('signin', { token: { a: 1 }, name: 'E' })).status === 401);
ok('without a project number nobody can sign in', (await handle(new Request('https://x.test/v1/circle/signin', { method: 'POST', body: JSON.stringify({ token: tok('asg'), name: 'A' }) }), { ...env, GOOGLE_PROJECT: undefined })).status === 503);
google.down = true;
ok('Google being down is said as such', (await post('signin', { token: tok('asg'), name: 'A' })).status === 503);
google.down = false;
let e1 = await post('signin', { token: tok('evil-other'), name: 'E' });
ok('a refusal for the project names the project, and nothing of the account', e1.why === 'project' && e1.error.includes('999999999999') && !JSON.stringify(e1).includes('1000010'));
ok('other refusals say which', (await post('signin', { token: tok('evil-old'), name: 'E' })).why === 'expired' && (await post('signin', { token: tok('nobody'), name: 'E' })).why === 'google' && (await post('signin', { name: 'E' })).why === 'token');
ok('an id in the older form is known too', (await post('signin', { token: tok('evil-legacy') })).need === 'name');
google.noPost = true;
ok('and the documented way is tried when the other is not taken', (await post('signin', { token: tok('evil') })).need === 'name');
google.noPost = false; google.asked.length = 0;
let r = await post('signin', { token: tok('asg') });
ok('a new person is asked for a name', r.status === 400 && r.need === 'name');
r = await post('signin', { token: tok('asg'), name: 'Asg' });
const asg = r.session, asgId = r.id;
ok('and then gets a session', /^[0-9a-f]{64}$/.test(asg) && r.name === 'Asg');
r = await post('signin', { token: tok('asg-nosub') });
ok('the same account is the same person, without a name', r.id === asgId && r.name === 'Asg');
ok('the token is in no address', google.asked.every(([u]) => !u.includes('token-')));
const dump = () => JSON.stringify(['people', 'sessions'].map(t => real.prepare('SELECT * FROM ' + t).all()));
ok('neither the account, the token nor the session is written down', !dump().includes('100001001') && !dump().includes('token-') && !dump().includes(asg));
ok('no session, no circle', (await post('state', {})).status === 401 && (await post('state', {}, 'f'.repeat(64))).signedOut === true && (await post('state', {}, "' OR 1=1 --")).status === 401);

r = await post('create', { name: '  UPSC 2027   friends ' }, asg);
const c1 = r.circle, code = r.code;
ok('a circle has a code', /^[A-Z2-9]{8}$/.test(code));
ok('one circle without Pro', (await post('create', { name: 'Two' }, asg)).pro === true);
r = await post('create', { name: 'Two', pro: true }, asg);
const c2 = r.circle, code2 = r.code;
ok('more with Pro', r.ok === true);
ok('a name with a link is refused', (await post('create', { name: 'see www.x.com', pro: true }, asg)).status === 400);
const kabir = await enter('kabir', 'Kabir'), nisha = await enter('nisha', 'Nisha'), tara = await enter('tara', 'Tara');
r = await post('look', { code: ' ' + code.toLowerCase().slice(0, 4) + '-' + code.slice(4) }, kabir);
ok('a code shows whose circle it is before joining', r.name === 'UPSC 2027 friends' && r.owner === 'Asg' && r.members === 1 && !r.circle);
ok('a wrong code shows nothing', (await post('look', { code: 'ZZZZZZZZ' }, kabir)).status === 400);
ok('a person outside sees nothing of a circle', (await post('open', { circle: c1 }, kabir)).gone === true && (await post('newcode', { circle: c1 }, kabir)).gone === true && (await post('report', { circle: c1 }, kabir)).gone === true);
r = await post('join', { code }, kabir);
ok('joining', r.circle === c1 && (await post('join', { code }, kabir)).already === true);
await post('join', { code, hours: false }, nisha);
await post('join', { code }, tara);
real.prepare("UPDATE members SET joined = '2026-12-01'").run();

const days = (scores, from = '2026-12-21') => scores.map((s, i) => ({ day: plusDays(from, i), score: s, plan: s, focus: s < 0 ? -1 : 70, study: 120 }));
await post('days', { days: days([90, 90, 90, 86]) }, asg);
await post('days', { days: [...days([60, 60, 60, 60, 60, 60, 60], '2026-12-15').slice(0, 6), ...days([95, 95, 95, 95])] }, kabir);
await post('days', { days: days([80, -1, 80, 80]) }, nisha);
await post('days', { days: days([100]) }, tara);
r = await post('open', { circle: c1 }, asg);
ok('the ranking of the week', r.people.map(p => p.rank + p.name + p.score).join() === '1Kabir95,2Asg89,3Nisha80,4Tara33');
ok('it says who is me and who owns it, and until when it runs', r.people[1].me && r.people[1].owner && !r.people[0].me && r.ends === '2026-12-27' && r.code === code);
ok('and how last week was', r.people[0].up === 95 - Math.round(60 * 6 / 7));
ok('hours that are not shared are not told', r.people[2].study === -1 && r.people[1].study === 480 && !JSON.stringify(r).includes('acct'));
r = await post('state', {}, asg);
ok('the list says the place, and who is ahead', r.circles[0].rank === 2 && r.circles[0].ahead === 'Kabir' && r.circles[0].behind === 6 && r.circles[0].members === 4 && r.circles.length === 2);

r = await post('days', { days: [{ day: '2027-01-05', score: 50, plan: 1, focus: 1, study: 1 }, { day: '2026-11-01', score: 50, plan: 1, focus: 1, study: 1 }, { day: today, score: 101, plan: 1, focus: 1, study: 1 }, { day: today, score: 50.5, plan: 1, focus: 1, study: 1 }, null, 'x', { day: "2026-12-24' --" }] }, asg);
ok('days ahead, too old or out of range are not taken', r.kept === 0);
await post('share', { circle: c1, score: false, hours: true }, tara);
r = await post('open', { circle: c1 }, kabir);
ok('a score that is not shared has no place, and its numbers are deleted', r.people[3].name === 'Tara' && r.people[3].rank === 0 && r.people[3].shares === false && r.people[0].shares === true && r.people[3].study === 120 && real.prepare("SELECT COUNT(*) AS n FROM days WHERE person = ? AND score >= 0").get(r.people[3].id).n === 0);
await post('share', { circle: c1, score: false, hours: false }, tara);
ok('sharing nothing keeps nothing', real.prepare('SELECT COUNT(*) AS n FROM days WHERE person = ?').get(r.people[3].id).n === 0 && (await post('days', { days: days([50]) }, tara)).kept === 0);
await post('share', { circle: c1, score: true, hours: true, paused: true }, asg);
r = await post('open', { circle: c1 }, asg);
ok('a pause leaves today out, in that circle only', r.paused === true && r.people.find(p => p.me).score === 90 && (await post('open', { circle: c2 }, asg)).paused === false);
await post('share', { circle: c1, score: true, hours: true, paused: false }, asg);

ok('only the owner can remove, rename or change the code', (await post('remove', { circle: c1, person: asgId }, kabir)).status === 403 && (await post('rename', { circle: c1, name: 'X1' }, kabir)).status === 403 && (await post('newcode', { circle: c1 }, kabir)).status === 403);
const taraId = r.people.find(p => p.name === 'Tara').id, kabirId = r.people.find(p => p.name === 'Kabir').id;
await post('remove', { circle: c1, person: taraId }, asg);
ok('someone removed is out, and cannot come back with the code', (await post('open', { circle: c1 }, tara)).gone === true && (await post('join', { code }, tara)).status === 400);
r = await post('newcode', { circle: c1 }, asg);
ok('an old code stops working', r.code !== code && (await post('look', { code }, tara)).status === 400);
await post('block', { person: kabirId }, nisha);
ok('blocking hides both from each other', !(await post('open', { circle: c1 }, nisha)).people.some(p => p.name === 'Kabir') && !(await post('open', { circle: c1 }, kabir)).people.some(p => p.name === 'Nisha') && (await post('state', {}, nisha)).blocked[0].name === 'Kabir');
await post('block', { person: asgId }, tara);
ok('a stranger cannot be blocked, so ids cannot be tried', (await post('state', {}, tara)).blocked.length === 0);
await post('block', { person: kabirId, on: false }, nisha);
ok('and it can be undone', (await post('open', { circle: c1 }, nisha)).people.length === 3);
await post('report', { circle: c1, person: kabirId, why: 'rude' }, nisha);
ok('a report is kept with the name as it was', real.prepare('SELECT person_name, why, circle_name FROM reports').get().person_name === 'Kabir');

real.prepare('UPDATE circles SET size = 3 WHERE id = ?').run(c1);
const evil = await enter('evil', 'Extra');
ok('a full circle takes nobody', /full/.test((await post('join', { code: r.code }, evil)).error));
await post('leave', { circle: c1 }, asg);
ok('when the owner leaves, the longest member owns it', real.prepare('SELECT owner FROM circles WHERE id = ?').get(c1).owner === kabirId);
await post('delete', {}, asg);
ok('deleting removes the person everywhere', !JSON.stringify(['people', 'sessions', 'members', 'days', 'blocks', 'removed', 'circles'].map(t => real.prepare('SELECT * FROM ' + t).all())).includes(asgId) && (await post('state', {}, asg)).status === 401);
ok('and an empty circle goes too', (await post('look', { code: code2 }, evil)).status === 400);
ok('the others are untouched', (await post('open', { circle: c1 }, kabir)).people.length === 2);
await post('signout', {}, kabir);
ok('signing out ends the session', (await post('state', {}, kabir)).status === 401);
now += 181 * 86400e3; today = '2027-06-23';
ok('a session nobody uses ends by itself', (await post('state', {}, nisha)).status === 401);
now -= 150 * 86400e3; today = '2027-01-24';
await post('days', { days: days([50], '2027-01-24') }, nisha);
ok('numbers older than three weeks are deleted', real.prepare('SELECT COUNT(*) AS n FROM days WHERE day < ?').get('2027-01-03').n === 0);

let five = 0, n = 0;
const again = await enter('kabir', 'Kabir');
const evils = ["' OR '1'='1", "'; DROP TABLE people; --", null, 5, [], {}, [['x']], '\u0000', 'a'.repeat(7000), '\ud800', true, -1, 1e999];
for (const path of ['signin', 'state', 'open', 'days', 'create', 'look', 'join', 'name', 'share', 'leave', 'remove', 'newcode', 'rename', 'report', 'block', 'nothing', '../state', "state'--"])
  for (const v of evils) for (const b of [{ circle: v, person: v, code: v, name: v, days: v, day: v, why: v, token: v }, { circle: c1, person: v, days: [v, { day: v, score: v }], name: v, day: v }]) { n++; if ((await post(path, b, again)).status >= 500) five++; }
for (const raw of ['', '{', '[]', 'null', '"x"']) { n++; if ((await post('state', null, again, raw)).status >= 500) five++; }
ok('hostile values never make it fail (' + n + ')', five === 0);
ok('and every table is still there', real.prepare("SELECT COUNT(*) AS n FROM sqlite_master WHERE type = 'table'").get().n === 12);

let page = await handle(new Request('https://x.test/c/ABCD2345'), env);
let html = await page.text();
ok('the link of a circle opens the app on its code', html.includes('dinacharya://circle/ABCD2345') && page.headers.get('content-security-policy').includes("default-src 'none'"));
page = await handle(new Request('https://x.test/c/%3Cscript%3E'), env);
ok('and takes nothing but a code', page.status === 404);
globalThis.fetch = realFetch;
console.log(fails ? fails + ' FAILS' : 'ALL PASS');
process.exit(fails ? 1 : 0);
