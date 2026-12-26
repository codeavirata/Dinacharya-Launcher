// Study halls on a real SQLite: time per group, places, attendance, missions, waking up, groups that can be found, idle people, the ranking by exam.
import fs from 'node:fs';
import { handle } from '../src/index.js';
import { plusDays } from '../src/circle.js';
import { span, rankTime, stretch, clean, better, hours, publicWords, rude } from '../src/hall.js';
let fails = 0;
const ok = (what, good, more) => { console.log((good ? 'PASS ' : 'FAIL ') + what + (good || more === undefined ? '' : ' -> ' + JSON.stringify(more).slice(0, 900))); if (!good) fails++; };

ok('a day, a week and a month', span('day', '2026-12-26').join() === '2026-12-26,2026-12-26' && span('week', '2026-12-26').join() === '2026-12-21,2026-12-27' && span('month', '2026-12-26').join() === '2026-12-01,2026-12-31' && span('month', '2027-02-10').join() === '2027-02-01,2027-02-28');
ok('places by time', rankTime([{ name: 'A', secs: 5 }, { name: 'B', secs: 9 }, { name: 'C', secs: 5 }, { name: 'D', secs: 0 }]).map(p => p.name + p.place).join() === 'B1,A2,C2,D4');
ok('a stretch ends when it was to end', stretch({ state: 'study', since: 0, until: 60000 }, 30000) === 30 && stretch({ state: 'study', since: 0, until: 60000 }, 90000) === 60 && stretch({ state: 'off', since: 0, until: 0 }, 9) === 0 && stretch({ state: 'break', since: 0, until: 60000 }, 30000) === 0 && stretch(null, 5) === 0);
ok('time without the phone', clean(1000, 20) === 98 && clean(1000, -1) === -1 && clean(0, 0) === -1 && clean(100, 500) === 0);
ok('one of a hundred', better([1, 2, 3, 4], 3) === 50 && better([], 3) === 0 && hours([0, 3600, 50000], 3600, 43200).bins.join() === '1,1,0,0,0,0,0,0,0,0,0,1');
ok('words for strangers', publicWords('call 98765 43210') && publicWords('what a bitch') && rude('चूतिया') && !publicWords('Prelims 2027, early birds') && !rude('Class 12 grape growers') && !rude('Sussex'));

const sqlite = await import('node:sqlite');
const real = new sqlite.DatabaseSync(':memory:');
const schema = fs.readFileSync(new URL('../schema.sql', import.meta.url), 'utf8');
real.exec(schema); real.exec(schema);
let asked = 0, worst = [0, ''];
const d1 = { prepare(sql) { const st = real.prepare(sql); let args = []; const q = { bind(...a) { args = a; return q; }, async first() { asked++; return st.get(...args) ?? null; },
  async run() { asked++; return { meta: { changes: Number(st.run(...args).changes) } }; }, async all() { asked++; return { results: st.all(...args) }; } }; return q; } };
let now = Date.parse('2026-12-26T06:00:00Z'), today = '2026-12-26', sday = today;
const env = { DB: d1, NOW: () => now, GOOGLE_PROJECT: '344157082467' };
globalThis.fetch = async (url, init) => new Response(JSON.stringify({ aud: '344157082467-a.apps.googleusercontent.com', sub: '1' + decodeURIComponent(String(init.body)).replace(/\D/g, '').padStart(9, '0'), expires_in: '900' }));
const post = async (path, body, who) => {
  asked = 0;
  const r = await handle(new Request('https://x.test/v1/circle/' + path, { method: 'POST', headers: who ? { authorization: 'Bearer ' + who.s } : {}, body: JSON.stringify({ day: today, sday, ...body }) }), env);
  if (asked > worst[0]) worst = [asked, path];
  return { status: r.status, ...(await r.json()) };
};
let serial = 0;
const enter = async (name) => { const r = await post('signin', { token: 'token-abcdefghijklmnop-' + (++serial), name }); return { s: r.session, id: r.id, name }; };
const H = 3600, M = 60e3;
const asg = await enter('Asg'), kabir = await enter('Kabir'), nisha = await enter('Nisha'), old = await enter('Oldapp');

let r = await post('create', { name: 'UPSC 2027 friends', exam: 'upsc', goal: 360, open: 0, idle: 5, lang: 'en', live: true, score: false, pro: true }, asg);
const c = r.circle, code = r.code;
r = await post('look', { code }, kabir);
ok('before joining: what the group is about', r.goal === 360 && r.exam === 'upsc' && r.idle === 5 && r.members === 1 && r.open === 0 && r.name === 'UPSC 2027 friends', r);
for (const p of [kabir, nisha]) await post('join', { code, live: true, score: false }, p);
await post('join', { code }, old);
real.prepare("UPDATE members SET joined = '2026-11-01'").run();

const S = (all, o = {}) => ({ days: [{ day: sday, all, first: 348, away: 0, ...o }], hush: [] });
await post('live', { state: 'study', left: 240, study: S(3 * H, { away: 108 }) }, asg);
now += 72 * M + 8000;
r = await post('open', { circle: c }, kabir);
let p = r.people.find(q => q.name === 'Asg');
ok('the time before and the stretch that runs', p.live === 'study' && p.secs === 4328 && p.day === 3 * H + 4328 && p.first === 348 && p.clean === 99 && p.place === 1, p);
await post('live', { state: 'off', study: S(3 * H + 4328) }, asg);
r = await post('open', { circle: c }, kabir);
p = r.people.find(q => q.name === 'Asg');
ok('nothing is counted twice when it ends', p.live === '' && p.day === 3 * H + 4328 && p.off >= 1 && p.today === 252, p);
now += 10 * M;
ok('how long the lamp is off', (await post('now', { circle: c }, kabir)).people.find(q => q.id === asg.id).off === 600);

await post('live', { state: 'study', left: 50, study: { days: [{ day: sday, all: 2 * H, first: 400, away: -1, in: { [c]: H } }], hush: [c] } }, kabir);
now += 5 * M;
p = (await post('open', { circle: c }, asg)).people.find(q => q.name === 'Kabir');
ok('a subject that does not count here lights no lamp', p.live === '' && p.day === H && p.clean === -1, p);
await post('live', { state: 'study', left: 50, study: { days: [{ day: sday, all: 2 * H, first: 400, away: -1, in: { [c]: H } }], hush: [] } }, kabir);
now += 100 * M;
p = (await post('open', { circle: c }, asg)).people.find(q => q.name === 'Kabir');
ok('a phone that is away: only until the end that was said', p.live === '' && p.day === H + 50 * 60 && p.off === 50 * 60, p);

await post('days', { days: [{ day: '2026-12-25', score: 70, plan: 70, focus: 70, study: 200 }, { day: today, score: 70, plan: 70, focus: 70, study: 100 }] }, old);
p = (await post('open', { circle: c }, asg)).people.find(q => q.name === 'Oldapp');
ok('an older app is counted by its study slots', p.day === 6000 && p.today === 100 && p.first === -1, p);

await post('study', { study: { days: [{ day: '2026-12-25', all: 7 * H, first: 300, away: 60 }, { day: '2026-12-24', all: 2 * H, first: 500, away: 60 }] } }, nisha);
r = await post('ranking', { circle: c, span: 'day' }, asg);
ok('the ranking of today', r.people.map(q => q.name + q.place).join() === 'Asg1,Kabir2,Oldapp3,Nisha4' && r.people[0].secs === 3 * H + 4328, r.people);
r = await post('ranking', { circle: c, span: 'day', at: '2026-12-25' }, asg);
ok('of yesterday', r.people.map(q => q.name + q.secs).join() === 'Nisha25200,Oldapp12000,Asg0,Kabir0' && r.people[0].clean === 100, r.people);
r = await post('ranking', { circle: c, span: 'week' }, asg);
ok('and of the week', r.from === '2026-12-21' && r.people[0].name === 'Nisha' && r.people[0].secs === 9 * H && r.people.find(q => q.name === 'Oldapp').secs === 18000, r.people);
r = await post('ranking', { circle: c, span: 'month', at: '2030-01-01' }, asg);
ok('a day to come is today', r.from === '2026-12-01' && r.to === '2026-12-31');
r = await post('attendance', { circle: c }, asg);
const n = r.people.find(q => q.name === 'Nisha');
ok('attendance', r.from === '2026-12-21' && r.goal === 360 && r.boss && r.people[0].me && n.d.join() === '0,0,0,7200,25200,0,-1' && n.f[4] === 300, r.people);

ok('missions are set by the owner', (await post('mission', { circle: c, kind: 'early', value: 360 }, kabir)).status === 403 && (await post('mission', { circle: c, kind: 'early', value: 360 }, asg)).ok && (await post('mission', { circle: c, kind: 'check', text: 'Write 2 answers' }, asg)).ok && (await post('mission', { circle: c, kind: 'check', text: 'www.x.com' }, asg)).status === 400);
r = await post('open', { circle: c }, asg);
ok('and done by what the phone counts', r.missions.map(m => m.kind).join() === 'early,hours,check' && r.missions[0].n === 1 && r.missions[0].mine === true && r.missions[1].part === 70 && r.missions[1].mine === false && r.missions[2].n === 0, r.missions);
const check = r.missions[2].id;
await post('missiondone', { circle: c, id: check }, asg); await post('missiondone', { circle: c, id: check }, asg); await post('missiondone', { circle: c, id: r.missions[0].id }, kabir);
r = await post('open', { circle: c }, asg);
ok('or by saying so, once', r.missions[2].n === 1 && r.missions[2].mine && r.missions[0].n === 1);
await post('mission', { circle: c, kind: 'check', text: 'Revise' }, asg);
ok('four at most', (await post('mission', { circle: c, kind: 'check', text: 'Fifth' }, asg)).status === 400);
ok('taken away again', (await post('missionoff', { circle: c, id: check }, asg)).ok && (await post('open', { circle: c }, asg)).missions.length === 3);

ok('waking up', (await post('wake', { circle: c, person: nisha.id }, asg)).ok && (await post('state', {}, nisha)).foryou.some(w => w.kind === 'wake' && w.name === 'Asg'));
ok('once in three hours, whoever asks', (await post('wake', { circle: c, person: nisha.id }, kabir)).status === 400 && (await post('person', { circle: c, person: nisha.id }, kabir)).wake.wait > 10000);
now += 3 * 3600e3 + 1000;
await post('live', { state: 'study', left: 50, study: S(1) }, nisha);
ok('never while someone studies', (await post('wake', { circle: c, person: nisha.id }, kabir)).status === 400);
await post('live', { state: 'off', study: S(1) }, nisha);
await post('quiet', { on: true }, nisha);
ok('nor someone who does not want it', (await post('wake', { circle: c, person: nisha.id }, kabir)).status === 400 && (await post('open', { circle: c }, nisha)).quiet === true);
await post('quiet', { on: false }, nisha);
ok('after that again', (await post('wake', { circle: c, person: nisha.id }, kabir)).ok);

// ---- groups that can be found
const boss = await enter('Boss'), guest = await enter('Guest');
ok('a public name is looked at', (await post('create', { name: 'fuck exams', exam: 'upsc', open: 2 }, boss)).status === 400 && (await post('create', { name: 'x', exam: 'none', open: 2 }, boss)).status === 400);
r = await post('create', { name: 'Prelims early birds', exam: 'upsc', goal: 360, open: 2, idle: 5, lang: 'hi', live: true, score: false }, boss);
const g = r.circle;
await post('hall', { circle: g, about: 'We start before 6.\nJaipur' }, boss);
r = await post('find', { exam: 'upsc' }, guest);
ok('only the open one is found', r.groups.length === 1 && r.groups[0].name === 'Prelims early birds' && r.groups[0].n === 1 && r.groups[0].size === 10 && !JSON.stringify(r).includes(code), r);
const found = async (o) => (await post('find', o, guest)).groups.length;
ok('by words, exam, goal and language', await found({ q: 'jaipur' }) === 1 && await found({ q: 'EARLY upsc' }) === 1 && await found({ q: 'zzz' }) === 0 && await found({ exam: 'ssc' }) === 0 && await found({ goal: 480 }) === 0 && await found({ goal: 360, lang: 'hi', free: true }) === 1 && await found({ lang: 'en' }) === 0 && await found({ q: "' OR 1=1 --" }) === 0);
r = await post('look', { circle: g }, guest);
ok('looked at before joining', r.about === 'We start before 6.\nJaipur' && r.owner === 'Boss' && r.id === g, r);
ok('a group that is not public is not reached by its id', (await post('look', { circle: c }, guest)).status === 400 && (await post('join', { circle: c }, guest)).status === 400);
ok('joined without a code', (await post('join', { circle: g, live: true, score: false }, guest)).ok && (await post('open', { circle: g }, guest)).people.length === 2 && real.prepare('SELECT COUNT(*) AS n FROM live_share WHERE circle = ? AND person = ?').get(g, guest.id).n === 1);
ok('only the owner changes who can join', (await post('hall', { circle: g, open: 0 }, guest)).status === 403);
await post('leave', { circle: g }, guest);
await post('hall', { circle: g, open: 1 }, boss);
r = await post('join', { circle: g, live: true, score: false }, guest);
ok('with asking first', r.asked === true && (await post('asks', { circle: g }, boss)).asks.length === 1);
await post('answer', { circle: g, person: guest.id, yes: true }, boss);
ok('and what was agreed to is kept', real.prepare('SELECT score FROM members WHERE circle = ? AND person = ?').get(g, guest.id).score === 0 && real.prepare('SELECT COUNT(*) AS n FROM live_share WHERE circle = ? AND person = ?').get(g, guest.id).n === 1);
await post('rules', { circle: g, ask: false }, boss);
ok('the switch and the choice agree', (await post('open', { circle: g }, boss)).open === 2);
for (const w of [asg, asg, kabir]) await post('flag', { circle: g, why: 'rude' }, w);
ok('one person reports once', (await post('find', {}, nisha)).groups.length === 1);
await post('flag', { circle: g, why: 'rude' }, nisha);
ok('three hide it', (await post('find', {}, old)).groups.length === 0 && (await post('look', { circle: g }, old)).status === 400 && (await post('open', { circle: g }, guest)).ok);

// ---- people who are away
real.exec('DELETE FROM idle_told');
now += 6 * 86400e3; today = sday = '2027-01-01';
await post('study', { study: S(H) }, asg);
await post('now', { circle: c }, asg);
r = await post('state', {}, kabir);
ok('warned first', r.circles.length === 1 && r.foryou.some(w => w.kind === 'idle' && w.text === 'UPSC 2027 friends'), r.foryou);
now += 7 * 3600e3;
await post('now', { circle: c }, asg);
ok('and nobody goes on the same day', (await post('open', { circle: c }, asg)).people.length === 4);
now += 86400e3; today = sday = '2027-01-02';
await post('study', { study: S(H) }, asg);
await post('study', { study: S(H) }, kabir);
for (let i = 0; i < 3; i++) await post(['now', 'ranking', 'attendance'][i], { circle: c }, asg);
r = await post('open', { circle: c }, asg);
ok('whoever studied stays, the others make room, and may come back', r.people.map(q => q.name).sort().join() === 'Asg,Kabir' && (await post('join', { code, live: true }, nisha)).ok, r.people.map(q => q.name));

// ---- the ranking by exam
ok('nobody is in it unasked', (await post('exam', { exam: 'upsc' }, asg)).n === 0 && (await post('exam', { exam: 'upsc', nick: 'me@x.com' }, asg)).status === 400);
const crowd = [];
for (let i = 0; i < 6; i++) { const q = await enter('Crowd' + i); crowd.push(q); await post('exam', { exam: 'upsc', nick: 'Nick' + i, study: S((i + 1) * H) }, q); }
r = await post('exam', { exam: 'upsc', nick: 'Asg_7', secs: 3 * H + 60, study: S(3 * H + 60) }, asg);
ok('longer than so many of a hundred', r.on && r.n === 7 && !r.few && r.better === 50 && r.at === 3 && r.top[0].nick === 'Nick5' && r.top[0].secs === 6 * H && r.top.some(t => t.me) && r.bins.reduce((a, v) => a + v, 0) === 7, r);
ok('no name and no id of a person is in it', !JSON.stringify(r).includes(crowd[5].id) && !JSON.stringify(r).includes('Crowd'));
for (const q of [asg, kabir, nisha]) await post('exam', { report: r.top[0].tag }, q);
now += 301e3;
ok('a name three people report is hidden', (await post('exam', { exam: 'upsc' }, asg)).top[0].nick === '');
await post('exam', { off: true }, asg);
ok('out again, with the numbers', !(await post('exam', { exam: 'upsc' }, asg)).on && real.prepare('SELECT COUNT(*) AS n FROM exam_days WHERE person = ?').get(asg.id).n === 0);

await post('share', { circle: c, score: false, hours: false }, kabir);
r = await post('open', { circle: c }, asg);
ok('hours that are not shared are deleted', r.people.find(q => q.name === 'Kabir').day === -1 && real.prepare('SELECT COUNT(*) AS n FROM study_days WHERE person = ?').get(kabir.id).n === 0);
for (const q of [asg, kabir, nisha, boss, guest, old, ...crowd]) await post('delete', {}, q);
await post('find', {}, await enter('Last'));
const left = ['halls', 'study_days', 'hushed', 'missions', 'mission_done', 'idle_told', 'quiet_people', 'exam_people', 'exam_days', 'exam_boards', 'live_share', 'members', 'circles'].filter(t => real.prepare('SELECT COUNT(*) AS n FROM ' + t).get().n > 0);
ok('at the end nothing is left ' + left, left.length === 0);

const again = await enter('Evil'), evils = ["' OR '1'='1", "'; DROP TABLE halls; --", -1, 1e999, null, [], {}, true, '\u0000', 'a'.repeat(3000), { '__proto__': 1 }];
r = await post('create', { name: 'Target', exam: 'upsc', open: 2 }, again);
for (let i = 0; i < 1; i++) { const q = await enter('All'); const z = await post('create', { name: 'Mine', exam: 'upsc', open: 2, live: true }, q); await post('exam', { exam: 'upsc', nick: 'All', study: S(5) }, q); await post('delete', {}, q); }
let five = 0;
for (const path of ['study', 'find', 'exam', 'quiet', 'flag', 'ranking', 'attendance', 'hall', 'mission', 'missionoff', 'missiondone', 'wake', 'live', 'create', 'join', 'look'])
  for (const v of evils) for (const b of [{ circle: v, exam: v, q: v, nick: v, goal: v, open: v, idle: v, about: v, lang: v, study: v, span: v, at: v, kind: v, value: v, text: v, id: v, person: v, secs: v, report: v }, { circle: r.circle, exam: v, study: { days: [v, { day: v, all: v }, { day: sday, all: 5, in: v, first: v, away: v }], hush: [v] }, state: 'study', kind: 'check', text: v, id: v, person: v, at: v, span: v, goal: v, about: v, name: 'N', nick: 'n', sday: v }]) if ((await post(path, b, again)).status >= 500) { five++; console.log(path, JSON.stringify(b).slice(0, 120)); }
ok('hostile values never make it fail', five === 0);
ok('a call asks the database at most 50 times', worst[0] <= 50, worst);
console.log(fails ? fails + ' FAILS' : 'ALL PASS', '(most questions: ' + worst.join(' ') + ')');
process.exit(fails ? 1 : 0);
