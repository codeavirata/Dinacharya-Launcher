// The second part of Circle on a real SQLite: goals, cheers, rooms, notices, tasks, teams, challenges, joining rules, and a circle of 100.
import fs from 'node:fs';
import { handle } from '../src/index.js';
import { plusDays, monday } from '../src/circle.js';
import { roomTime, dayState, mix, cleanSpans, cleanSlots, cleanText } from '../src/circlemore.js';
let fails = 0;
const ok = (what, good, more) => { console.log((good ? 'PASS ' : 'FAIL ') + what + (good || more === undefined ? '' : ' -> ' + JSON.stringify(more).slice(0, 900))); if (!good) fails++; };

const H = 3600e3, R = { start: 10 * H, every: 1, study: 50, rest: 10, rounds: 2 };
ok('a room is open while its rounds run', roomTime(R, 9 * H).start === 10 * H && !roomTime(R, 9 * H).open && roomTime(R, 10 * H).open && roomTime(R, 11.8 * H).open && !roomTime(R, 11.9 * H).open);
ok('a daily one opens again the next day, a weekly one the next week', roomTime(R, 13 * H).start === 34 * H && roomTime(R, 34.5 * H).open && roomTime({ ...R, every: 7 }, 13 * H).start === 178 * H && !roomTime({ ...R, every: 0 }, 34.5 * H).open);
const day = '2026-12-24', P = { s: 1, h: 1, joined: '2026-12-01', last: day };
ok('how a day stands', dayState(P, { score: 80, plan: 80, study: 60 }, day) === 'ok' && dayState(P, { score: 40, plan: 40, study: 60 }, day) === 'behind' && dayState(P, null, day) === 'none' && dayState({ ...P, last: '2026-12-21' }, null, day) === 'away' && dayState({ ...P, last: '' }, null, day) === 'away' && dayState({ ...P, last: '', joined: day }, null, day) === 'none' && dayState({ ...P, s: 0, h: 0 }, null, day) === 'hidden');
const hundred = Array.from({ length: 100 }, (_, i) => ({ id: 'p' + i, score: 100 - i })), m = mix(hundred, 10), sums = {};
for (const o of m.out) sums[o.team] = (sums[o.team] || 0) + hundred.find(p => p.id === o.person).score;
ok('100 people make ten teams of ten, equally strong', m.n === 10 && Object.keys(sums).length === 10 && m.out.filter(o => o.team === '0').length === 10 && new Set(Object.values(sums)).size === 1);
ok('hours and slots are only numbers', cleanSpans('420-570,660-600,660-780') === '420-570,660-780' && cleanSpans('420-570;x') === '' && cleanSpans(7) === '' && cleanSlots('420:1,570:0,1140:2') !== '' && cleanSlots('420:History') === '');
ok('a note is clean text', cleanText('One\u202E\n\n\n\nTwo  words ', 300) === 'One\n\nTwo words' && cleanText(7, 300) === '');

const sqlite = await import('node:sqlite');
const real = new sqlite.DatabaseSync(':memory:');
real.exec(fs.readFileSync(new URL('../schema.sql', import.meta.url), 'utf8'));
real.exec(fs.readFileSync(new URL('../schema.sql', import.meta.url), 'utf8'));   // every deploy runs it again
let asked = 0;
const d1 = { prepare(sql) { const st = real.prepare(sql); let args = []; const q = { bind(...a) { args = a; return q; }, async first() { asked++; return st.get(...args) ?? null; },
  async run() { asked++; return { meta: { changes: Number(st.run(...args).changes) } }; }, async all() { asked++; return { results: st.all(...args) }; } }; return q; } };
let now = Date.parse('2026-12-24T06:00:00Z'), today = '2026-12-24';
const env = { DB: d1, NOW: () => now, GOOGLE_PROJECT: '344157082467' };
globalThis.fetch = async (url, init) => new Response(JSON.stringify({ aud: '344157082467-a.apps.googleusercontent.com', sub: '1' + decodeURIComponent(String(init.body)).replace(/\D/g, '').padStart(9, '0'), expires_in: '900' }));
let worst = [0, ''];
const post = async (path, body, session) => {
  asked = 0;
  const r = await handle(new Request('https://x.test/v1/circle/' + path, { method: 'POST', headers: session ? { authorization: 'Bearer ' + session } : {}, body: JSON.stringify({ day: today, ...body }) }), env);
  if (asked > worst[0]) worst = [asked, path];
  return { status: r.status, ...(await r.json()) };
};
let serial = 0;
const enter = async (name) => { const r = await post('signin', { token: 'token-abcdefghijklmnop-' + (++serial), name }); return { s: r.session, id: r.id, name }; };
const nums = (scores, from, study = 120, x = {}) => scores.map((s, i) => ({ day: plusDays(from, i), score: s, plan: s, focus: s < 0 ? -1 : 70, study, ...x }));

const meera = await enter('Meera'), asg = await enter('Asg'), kabir = await enter('Kabir'), nisha = await enter('Nisha'), tara = await enter('Tara');
let r = await post('create', { name: 'Evening batch', pro: true, mentor: true }, meera.s);
const c = r.circle, code = r.code;
for (const p of [asg, kabir, nisha, tara]) await post('join', { code }, p.s);
real.prepare("UPDATE members SET joined = '2026-12-01'").run();
await post('days', { days: nums([86, 91, 88, 92], '2026-12-21'), run: 9 }, asg.s);
await post('days', { days: nums([95, 90, 93, 88], '2026-12-21', 200), run: 21 }, kabir.s);
await post('days', { days: nums([82, 79, 60, 55], '2026-12-21') }, nisha.s);
r = await post('open', { circle: c }, asg.s);
ok('a mentor is in no ranking', r.people.length === 5 && r.people[4].mentor && r.people[4].rank === 0 && r.people.map(p => p.name).slice(0, 2).join() === 'Kabir,Asg' && r.mentor === false && r.boss === false, r);
ok('the week day by day, and everybody together', r.people[1].w.join() === '86,91,88,92,-1,-1,-1' && r.hours.join() === '440,440,440,440,0,0,0' && r.people[0].run === 21, r.hours);
ok('a member sets no goal and gives no task', (await post('goal', { circle: c, hours: 120 }, asg.s)).status === 403 && (await post('task', { circle: c, text: 'x', due: today }, asg.s)).status === 403 && (await post('notice', { circle: c, title: 'x' }, asg.s)).status === 403 && (await post('mentor', { circle: c }, asg.s)).status === 403 && (await post('mentorset', { circle: c, person: asg.id }, asg.s)).status === 403 && (await post('rules', { circle: c, ask: true }, asg.s)).status === 403);
await post('goal', { circle: c, hours: 120 }, meera.s);
await post('date', { circle: c, name: 'Mock test 3', on: '2027-01-10' }, meera.s);
r = await post('open', { circle: c }, asg.s);
ok('the goal and the date are there for everyone', r.goal === 7200 && r.dateName === 'Mock test 3' && r.dateDay === '2027-01-10' && (await post('date', { circle: c, name: 'Old', on: '2026-01-10' }, meera.s)).status === 400);

ok('a cheer', (await post('word', { circle: c, person: asg.id, kind: 'well' }, kabir.s)).sent === 1);
await post('word', { circle: c, person: asg.id, kind: 'well' }, kabir.s);
r = await post('state', {}, asg.s);
ok('comes once a day', r.foryou.filter(w => w.type === 'word').length === 1 && r.foryou[0].name === 'Kabir' && r.foryou[0].kind === 'well', r.foryou);
await post('seen', { id: r.foryou[0].id }, kabir.s);
ok('only the one it is for can put it away', (await post('state', {}, asg.s)).foryou.length === 1 && (await post('seen', { id: r.foryou[0].id }, asg.s)).ok && (await post('state', {}, asg.s)).foryou.length === 0);
ok('nobody writes freely but a mentor', (await post('word', { circle: c, person: asg.id, kind: 'note', text: 'hello' }, kabir.s)).status === 403 && (await post('word', { circle: c, person: asg.id, kind: 'nudge' }, kabir.s)).status === 403 && (await post('word', { circle: c, person: nisha.id, kind: 'note', text: 'Begin with one slot.\nWe add more on Monday.' }, meera.s)).sent === 1 && (await post('word', { circle: c, person: nisha.id, kind: 'note', text: 'call 98765 43210' }, meera.s)).status === 400);
ok('and the note arrives with its lines', (await post('state', {}, nisha.s)).foryou[0].text === 'Begin with one slot.\nWe add more on Monday.');

r = await post('task', { circle: c, text: 'Write 2 answers on federalism', due: today }, meera.s);
const task = r.id;
ok('a task goes to everyone but the mentor', r.sent === 4 && (await post('state', {}, tara.s)).foryou.some(w => w.type === 'task' && w.id === task));
await post('taskdone', { circle: c, id: task }, asg.s);
r = await post('tasks', { circle: c }, meera.s);
ok('and the mentor sees how many have done it', r.tasks[0].done === 1 && r.tasks[0].of === 4 && !(await post('state', {}, asg.s)).foryou.some(w => w.type === 'task') && (await post('word', { circle: c, task, kind: 'nudge' }, meera.s)).sent === 3);
r = await post('mentor', { circle: c }, meera.s);
ok('the mentor sees how each day stands', r.people.find(p => p.id === asg.id).st === 'ok' && r.people.find(p => p.id === nisha.id).st === 'behind' && r.people.find(p => p.id === tara.id).st === 'away', r.people);
ok('and who needs help', r.need.map(n => n.name + n.why).join() === 'Taraaway,Nishafell' && r.need[1].a === 82 && r.need[1].b === 55 && r.nudged.length === 3, r.need);
ok('a task for those behind', (await post('task', { circle: c, text: 'One slot', due: today, group: 'behind' }, meera.s)).sent === 2 && (await post('task', { circle: c, text: 'One slot', due: '2026-12-01' }, meera.s)).status === 400);

r = await post('person', { circle: c, person: nisha.id }, meera.s);
ok('which slots were kept is not told unless it is shared', r.slots === '' && r.sharesSlots === false && r.person.w.length === 7);
await post('share', { circle: c, score: true, hours: true, slots: true, plan: true }, nisha.s);
await post('days', { days: nums([82, 79, 60, 55], '2026-12-21', 120, { first: 345, slots: '420:1,570:1,690:0,840:0,990:0,1140:2' }), plans: [{ day: today, spans: '480-600,1140-1260' }] }, nisha.s);
r = await post('person', { circle: c, person: nisha.id }, meera.s);
ok('and then only to a mentor', r.slots.startsWith('420:1') && r.first === 345 && (await post('person', { circle: c, person: nisha.id }, kabir.s)).slots === '');
ok('missed slots are a reason to help', (await post('mentor', { circle: c }, meera.s)).need.find(n => n.name === 'Nisha').why === 'fell');
ok('the hours of others for those who share theirs', (await post('common', { circle: c, on: today }, kabir.s)).share === false);
await post('share', { circle: c, plan: true }, kabir.s);
await post('days', { days: nums([95, 90, 93, 88], '2026-12-21', 200, { first: 340 }), plans: [{ day: today, spans: '360-540,1110-1260' }, { day: 'x', spans: 'y' }] }, kabir.s);
r = await post('common', { circle: c, on: today }, kabir.s);
ok('with nothing but the hours', r.people.length === 2 && r.of === 4 && r.people[0].spans === '360-540,1110-1260', r);
await post('share', { circle: c, plan: false }, kabir.s);
ok('what is no longer shared is deleted', real.prepare('SELECT COUNT(*) AS n FROM plans WHERE person = ?').get(kabir.id).n === 0 && real.prepare('SELECT MAX(first) AS n FROM days_more WHERE person = ?').get(kabir.id).n === -1);

for (const p of [asg, kabir, nisha]) await post('share', { circle: c, score: true, hours: true, live: true }, p.s);
await post('live', { state: 'study', left: 60, ago: 20 }, kabir.s);
r = (await post('now', { circle: c }, asg.s));
ok('who studies now', r.people.find(p => p.id === kabir.id).live === 'study' && r.people.find(p => p.id === kabir.id).secs === 1200 && r.hidden === 0);
await post('see', { circle: c, see: 'team' }, kabir.s);
r = await post('now', { circle: c }, asg.s);
ok('team and friends only: others see a number without a name', !(r.people.find(p => p.id === kabir.id) || {}).live && r.hidden === 1);
await post('star', { person: asg.id }, kabir.s);
ok('a friend sees it', (await post('now', { circle: c }, asg.s)).people.find(p => p.id === kabir.id).live === 'study');
await post('see', { circle: c, see: 'none' }, kabir.s);
ok('nobody sees it, but it counts', (await post('now', { circle: c }, asg.s)).hidden === 1);
await post('see', { circle: c, see: 'all' }, kabir.s);

r = await post('room', { circle: c, name: 'Evening room', every: 1, startIn: 30, study: 50, rest: 10, rounds: 2 }, asg.s);
const room = r.room;
ok('a room', !!room && (await post('room', { circle: c, name: 'see www.x.com', every: 1, startIn: 30, study: 50, rest: 10, rounds: 2 }, asg.s)).status === 400);
await post('roomgo', { circle: c, room }, nisha.s);
r = (await post('rooms', { circle: c }, nisha.s)).rooms[0];
ok('who is coming', r.going === 2 && r.me && !r.open && r.startIn === 1800 && !r.mine);
ok('one cannot sit in it before it opens', (await post('live', { state: 'together', room }, nisha.s)).status >= 400);
now += 35 * 60e3;
ok('then it is open', (await post('roomgo', { circle: c, room }, nisha.s)).open === true && (await post('live', { state: 'together', room }, nisha.s)).shown === true);
r = await post('open', { circle: c }, asg.s);
ok('and the page says who sits in it', r.people.find(p => p.id === nisha.id).room === room && r.people.find(p => p.id === nisha.id).live === 'study' && r.rooms[0].open && r.rooms[0].here === 1, r.rooms);
const out = await enter('Outsider');
ok('a stranger gets into no room', (await post('live', { state: 'together', room }, out.s)).ok !== true || real.prepare('SELECT COUNT(*) AS n FROM live WHERE person = ?').get(out.id).n === 0);
ok('only who opened it, or a mentor, closes it', (await post('roomoff', { circle: c, room }, kabir.s)).status === 403 && (await post('roomoff', { circle: c, room }, meera.s)).ok && (await post('rooms', { circle: c }, asg.s)).rooms.length === 0);

r = await post('notice', { circle: c, title: 'When should the evening room start?', options: ['7:00 PM', '8:00 PM'], pinned: true }, meera.s);
const vote = r.id;
await post('read', { circle: c, id: vote, pick: 0 }, asg.s); await post('read', { circle: c, id: vote, pick: 1 }, kabir.s); await post('read', { circle: c, id: vote, pick: 0 }, kabir.s); await post('read', { circle: c, id: vote }, nisha.s);
r = (await post('notices', { circle: c }, asg.s)).notices[0];
ok('a vote counts each person once', r.options.map(o => o.n).join() === '2,0' && r.pick === 0 && r.seen === 4 && r.read && (await post('read', { circle: c, id: vote, pick: 9 }, asg.s)).status === 400, r);
today = '2026-12-26'; now += 2 * 86400e3;
ok('until it closes', (await post('read', { circle: c, id: vote, pick: 1 }, asg.s)).error === 'This vote is closed.');
today = '2026-12-24'; now -= 2 * 86400e3;
await post('block', { person: meera.id }, tara.s);
ok('a blocked mentor sends nothing', (await post('notices', { circle: c }, tara.s)).notices.length === 0 && (await post('state', {}, tara.s)).foryou.length === 0);
await post('block', { person: meera.id, on: false }, tara.s);

r = await post('challenge', { circle: c, kind: 'early', goal: 360 }, asg.s);
const early = r.id;
await post('challengejoin', { circle: c, id: early }, nisha.s);
await post('days', { days: nums([92], today, 120, { first: 350 }) }, asg.s);
r = (await post('challenges', { circle: c }, kabir.s)).challenges.find(k => k.id === early);
ok('up before six: each day a tick', r.people.find(p => p.id === asg.id).days === '1222222' && r.people.find(p => p.id === nisha.id).days === '1222222' && !r.joined && r.to === '2026-12-30', r);
await post('challengejoin', { circle: c, id: early, on: false }, asg.s);
ok('who leaves it no longer sends when the day begins', real.prepare('SELECT COUNT(*) AS n FROM challenge_people WHERE person = ?').get(asg.id).n === 0);
r = await post('challenge', { circle: c, kind: 'duel', person: kabir.id }, asg.s);
ok('one against one waits for the other', (await post('state', {}, kabir.s)).foryou.some(w => w.type === 'challenge' && w.id === r.id));
await post('challengejoin', { circle: c, id: r.id, on: true }, kabir.s);
const duel = (await post('challenges', { circle: c }, asg.s)).challenges.find(k => k.kind === 'duel');
ok('and then counts the hours of the week', duel.people.every(p => p.ok) && duel.people.find(p => p.me).n === 480 && duel.people.find(p => !p.me).n === 800, duel);
const owl = await enter('Owl'), o2 = await post('create', { name: 'Night owls' }, owl.s);
r = await post('challenge', { circle: c, kind: 'circles', code: o2.code }, meera.s);
ok('circle against circle needs the other owner', (await post('challenges', { circle: c }, asg.s)).challenges.find(k => k.kind === 'circles').waiting === true && (await post('challenges', { circle: o2.circle }, owl.s)).challenges[0].asked === true && (await post('challenge', { circle: c, kind: 'circles', code: o2.code }, asg.s)).status === 403);
await post('challengejoin', { circle: o2.circle, id: r.id }, owl.s);
r = (await post('challenges', { circle: o2.circle }, owl.s)).challenges[0];
ok('and tells an average, no names', r.them === 'Evening batch' && r.b > 0 && !JSON.stringify(r).includes('Kabir'), r);

await post('rules', { circle: c, ask: true }, meera.s);
const dev = await enter('Dev');
ok('ask first: joining waits', (await post('look', { code }, dev.s)).ask === true && (await post('join', { code }, dev.s)).asked === true && (await post('open', { circle: c }, dev.s)).gone === true);
ok('the mentor is told, a member is not', (await post('state', {}, meera.s)).foryou.some(w => w.type === 'asks' && w.n === 1) && !(await post('state', {}, asg.s)).foryou.some(w => w.type === 'asks') && (await post('asks', { circle: c }, asg.s)).status === 403);
await post('answer', { circle: c, person: dev.id, yes: true }, meera.s);
ok('and lets the person in', (await post('open', { circle: c }, dev.s)).people.length === 6 && (await post('asks', { circle: c }, meera.s)).asks.length === 0);
await post('rules', { circle: c, ask: false, invite: false }, meera.s);
ok('a code that only mentors see', (await post('open', { circle: c }, asg.s)).code === '' && (await post('open', { circle: c }, meera.s)).code === code);
r = await post('newcode', { circle: c, days: 7 }, meera.s);
now += 9 * 86400e3; today = '2027-01-02';
ok('a code ends on its day', r.until === '2026-12-31' && (await post('look', { code: r.code }, out.s)).error.startsWith('This code has ended'));
now -= 9 * 86400e3; today = '2026-12-24';
ok('the size goes with Pro', (await post('rules', { circle: c, size: 100 }, meera.s)).pro === true && (await post('rules', { circle: c, size: 150, pro: true }, meera.s)).ok && (await post('rules', { circle: c, size: 151, pro: true }, meera.s)).status === 400 && (await post('rules', { circle: c, size: 2, pro: true }, meera.s)).status === 400);

// the week that is over
await post('goal', { circle: c, hours: 20 }, meera.s);
now += 5 * 86400e3; today = '2026-12-29';
r = await post('result', { circle: c }, asg.s);
ok('the result of last week', r.from === '2026-12-21' && r.to === '2026-12-27' && r.rank === 2 && r.goal === 1200 && r.total >= 1200 && r.run.name === 'Kabir' && r.first.name === 'Nisha', r);
now -= 5 * 86400e3; today = '2026-12-24';

// a hundred
await post('newcode', { circle: c }, meera.s);
const code2 = (await post('open', { circle: c }, meera.s)).code, crowd = [];
for (let i = 0; i < 95; i++) { const p = await enter('Student ' + i); crowd.push(p); await post('join', { code: code2 }, p.s); if (i % 5) await post('days', { days: nums([60 + i % 40], today) }, p.s); }
now += 61e3;
r = await post('open', { circle: c }, asg.s);
ok('a hundred people', r.people.length === 101 && r.people.filter(p => !p.mentor).length === 100 && JSON.stringify(r).length < 60000, JSON.stringify(r).length);
r = await post('open', { circle: c }, kabir.s);
ok('a big circle is not counted again for everyone', asked < 25, asked);
r = await post('teams', { circle: c }, meera.s);
ok('ten teams', r.n === 10 && (await post('teams', { circle: c }, asg.s)).status === 403);
r = await post('open', { circle: c }, asg.s);
ok('of ten', r.teams.length === 10 && r.teams[1].name === 'Ganga' && r.teams.every(t => r.people.filter(p => p.team === t.id).length === 10) && r.team !== '');
r = await post('mentor', { circle: c }, meera.s);
ok('the mentor of a hundred', r.people.length === 100 && r.need.length <= 30 && r.teams.length === 10);
ok('nudges all who are behind at once', (await post('word', { circle: c, group: 'none', kind: 'nudge' }, meera.s)).sent === r.people.filter(p => p.st === 'none').length);
await post('state', {}, asg.s);
ok('no call needs more than 50 questions to the database', worst[0] <= 50, worst);

for (let i = 0; i < 9; i++) await post('create', { name: 'Circle ' + i, pro: true }, asg.s);
now += 400e3;
r = await post('state', {}, asg.s);
ok('the list of ten circles stays under 50 questions, with nothing known before', r.circles.length === 10 && worst[0] <= 50, worst);
for (const p of [asg, kabir]) await post('delete', {}, p.s);
ok('deleting an account in ten circles too', worst[0] <= 50 && real.prepare("SELECT COUNT(*) AS n FROM circles WHERE name LIKE 'Circle %'").get().n === 0, worst);
ok('an account that is deleted leaves nothing', ['member_more', 'words', 'task_people', 'notice_seen', 'room_people', 'challenge_people', 'days_more', 'plans', 'people_more'].every(t => !JSON.stringify(real.prepare('SELECT * FROM ' + t).all()).includes(asg.id)) && !JSON.stringify(real.prepare('SELECT * FROM boards').all()).includes(asg.id));
real.prepare('DELETE FROM members WHERE circle = ? AND person <> ?').run(c, meera.id);
await post('leave', { circle: c }, meera.s);
ok('an empty circle leaves nothing', ['circles', 'circle_more', 'teams', 'tasks', 'notices', 'rooms', 'asks'].every(t => !JSON.stringify(real.prepare('SELECT * FROM ' + t).all()).includes(c)));
console.log(fails ? fails + ' FAILS' : 'ALL PASS', '(most questions: ' + worst.join(' ') + ')');
process.exit(fails ? 1 : 0);
