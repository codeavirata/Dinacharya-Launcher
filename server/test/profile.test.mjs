// Profiles and member IDs, invitations by ID, study time that can be true, and the calls that save data.
import fs from 'node:fs';
import { handle } from '../src/index.js';
import { believe, dayStart, MOST_DAY } from '../src/hall.js';
import { tagOf, FACES } from '../src/profile.js';
import { SYNC_CIRCLES } from '../src/circle.js';
let fails = 0;
const ok = (what, good, more) => { console.log((good ? 'PASS ' : 'FAIL ') + what + (good || more === undefined ? '' : ' -> ' + JSON.stringify(more).slice(0, 600))); if (!good) fails++; };

// ---- time that can be true
const T0 = Date.parse('2027-01-01T02:30:00Z'), D = '2027-01-01', Y = '2026-12-31', HR = 3600;   // eight in the morning in India
const start = dayStart(D, 330);
ok('the study day begins at four in the morning there', start === Date.parse('2026-12-31T22:30:00Z') && dayStart(D, null) === Date.parse('2026-12-31T14:00:00Z'));
let g = believe([{ day: D, all: 86400 }], null, D, start, T0);
ok('the first time today holds what has passed since four', g.fact[D] === 4 * HR + 900);
g = believe([{ day: Y, all: 6 * HR }, { day: D, all: 3 * HR }], null, D, start, T0);
ok('honest days are taken as they are', g.fact[Y] === 6 * HR && g.fact[D] === 3 * HR && g.bank === HR + 900, g);
ok('no day is longer than a day can be', believe([{ day: Y, all: 86400 }], null, D, start, T0).fact[Y] === MOST_DAY);
let was = { at: T0, bank: g.bank, days: g.fact };
g = believe([{ day: D, all: 9 * HR }], was, D, start, T0 + 60e3);
ok('a jump is cut to what the clock allows', g.fact[D] === 4 * HR + 900 + 60 && g.bank === 0, g);
// two hours in one stretch: told every five minutes while it runs, and counted only at its end
was = { at: T0, bank: 0, days: { [D]: 0 } };
for (let k = 1; k <= 24; k++) { const q = believe([{ day: D, all: 0 }], was, D, start, T0 + k * 300e3); was = { at: T0 + k * 300e3, bank: q.bank, days: q.fact }; }
g = believe([{ day: D, all: 2 * HR }], was, D, start, T0 + 24 * 300e3 + 1000);
ok('a long stretch told at its end counts in full', g.fact[D] === 2 * HR, g);
g = believe([{ day: '2026-12-30', all: 5 * HR }, { day: Y, all: 6 * HR }, { day: D, all: 2 * HR }], { at: T0 - 60 * HR * 1000, bank: 0, days: {} }, D, start, T0);
ok('days without a network are made up later', g.fact['2026-12-30'] === 5 * HR && g.fact[Y] === 6 * HR && g.fact[D] === 2 * HR);
ok('a new phone does not empty the days of the old one', believe([{ day: Y, all: 0 }], { at: T0, bank: 0, days: { [Y]: 5 * HR } }, D, start, T0).fact[Y] === 5 * HR);
ok('a member ID is read however it is typed', tagOf(' 7k4 p2m ') === '7K4P2M' && tagOf('7k4-p2m') === '7K4P2M' && tagOf('7K4P2') === '' && tagOf('7K4P2O') === '' && tagOf(null) === '');

const sqlite = await import('node:sqlite');
const real = new sqlite.DatabaseSync(':memory:');
const schema = fs.readFileSync(new URL('../schema.sql', import.meta.url), 'utf8');
real.exec(schema); real.exec(schema);
let asked = 0, worst = [0, ''];
const d1 = { prepare(sql) { const st = real.prepare(sql); let args = []; const q = { bind(...a) { args = a; return q; }, async first() { asked++; return st.get(...args) ?? null; },
  async run() { asked++; return { meta: { changes: Number(st.run(...args).changes) } }; }, async all() { asked++; return { results: st.all(...args) }; } }; return q; } };
let now = Date.parse('2027-01-01T06:00:00Z'), today = '2027-01-01', sday = today;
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

const TZ = { tz: 330 };
const amit = await enter('Amit'), amit2 = await enter('amit'), nisha = await enter('Nisha'), kabir = await enter('Kabir');
let r = await post('signin', { token: 'token-abcdefghijklmnop-1', name: 'Other' });
ok('the same account is the same person with the same ID', r.id === amit.id && /^[A-Z2-9]{6}$/.test(r.profile.tag) && r.profile.made === false && r.name === 'Amit', r);
const tag = async (p) => (await post('profile', {}, p)).tag;
const tA = await tag(amit), tB = await tag(amit2), tN = await tag(nisha), tK = await tag(kabir);
ok('everyone has an ID of their own', new Set([tA, tB, tN, tK]).size === 4 && r.profile.tag === tA);
ok('nothing of the account is in it', !JSON.stringify(real.prepare('SELECT * FROM profiles').all()).includes('100000000'));
r = await post('profile', { name: 'Amit K', face: 'm', tint: 2, exam: 'upsc' }, amit);
ok('the profile is saved', r.name === 'Amit K' && r.face === 'm' && r.tint === 2 && r.exam === 'upsc' && r.made && r.tag === tA, r);
ok('and is there on another phone', (await post('signin', { token: 'token-abcdefghijklmnop-1' })).profile.face === 'm');
await post('profile', { name: 'Amit' }, amit);
r = await post('profile', {}, amit);
ok('a change of one thing leaves the others', r.name === 'Amit' && r.face === 'm' && r.exam === 'upsc', r);
ok('only known symbols, colours and exams', (await post('profile', { face: '<b>' }, amit)).status === 400 && (await post('profile', { tint: 6 }, amit)).status === 400 && (await post('profile', { exam: 'x' }, amit)).status === 400 && (await post('profile', { name: 'call 9876543210' }, amit)).status === 400 && FACES.length === 12);

const c = (await post('create', { name: 'Polity', pro: true, live: true, score: false }, amit)).circle, code = (await post('open', { circle: c }, amit)).code;
for (const p of [amit2, nisha]) await post('join', { code, live: true, score: false }, p);
r = await post('open', { circle: c }, nisha);
const P = (r, p) => r.people.find(q => q.id === p.id);
ok('the same names carry their IDs, the others none', P(r, amit).tag === tA && P(r, amit2).tag === tB && P(r, nisha).tag === undefined, r.people);
ok('and the symbols are there', P(r, amit).face === 'm' && P(r, amit).tint === 2 && P(r, nisha).face === undefined);
ok('the page of a person always shows the ID', (await post('person', { circle: c, person: amit2.id }, nisha)).person.tag === tB && (await post('person', { circle: c, person: nisha.id }, amit)).person.tag === tN);

// ---- by ID into a group
r = await post('invite', { circle: c, tag: 'ZZZZZZ' }, amit);
ok('an ID nobody has', r.status === 400 && r.error.includes('member ID'));
ok('my own, and someone who is in it', (await post('invite', { circle: c, tag: tA }, amit)).status === 400 && (await post('invite', { circle: c, tag: tN }, amit)).status === 400);
r = await post('invite', { circle: c, tag: tK.slice(0, 3) + ' ' + tK.slice(3).toLowerCase() }, nisha);
ok('a member who sees the code can invite; the name is not told', r.ok && !JSON.stringify(r).includes('Kabir'), r);
r = await post('state', {}, kabir);
ok('the invitation is there and nobody is in the group yet', r.circles.length === 0 && r.foryou.some(f => f.type === 'invite' && f.circle === c && f.text === 'Polity' && f.name === 'Nisha' && f.n === 3), r.foryou);
ok('nobody comes in with an invitation of someone else', (await post('invited', { circle: c, yes: true }, await enter('Eve'))).status === 400);
r = await post('invited', { circle: c, yes: true, live: true, score: false }, kabir);
ok('yes brings them in', r.circle === c && (await post('open', { circle: c }, kabir)).people.length === 4 && !(await post('state', {}, kabir)).foryou.some(f => f.type === 'invite'));
ok('a used invitation is gone', (await post('invited', { circle: c, yes: true }, kabir)).status === 400);
await post('leave', { circle: c }, kabir);
await post('invite', { circle: c, tag: tK }, amit);
await post('invited', { circle: c, yes: false }, kabir);
ok('no takes it away', !(await post('state', {}, kabir)).foryou.length);
await post('rules', { circle: c, invite: false }, amit);
ok('without the right to invite, no', (await post('invite', { circle: c, tag: tK }, nisha)).status === 403 && (await post('invite', { circle: c, tag: tK }, amit)).ok);
now += 15 * 86400e3; today = sday = '2027-01-16';
ok('an old invitation ends', !(await post('state', {}, kabir)).foryou.length && (await post('invited', { circle: c, yes: true }, kabir)).status === 400);
real.prepare('INSERT INTO blocks (person, other) VALUES (?, ?)').run(kabir.id, amit.id);
r = await post('invite', { circle: c, tag: tK }, amit);
ok('someone who blocked me hears nothing, and I am not told', r.ok && real.prepare('SELECT COUNT(*) AS n FROM invites WHERE person = ? AND created = ?').get(kabir.id, now).n === 0, r);
await post('remove', { circle: c, person: nisha.id }, amit);
ok('who was removed is let back in first', (await post('invite', { circle: c, tag: tN }, amit)).error.includes('Let them back'));
await post('letback', { circle: c, person: nisha.id }, amit);
await post('join', { code: (await post('open', { circle: c }, amit)).code }, nisha);
ok('a free group stays at its size', await (async () => { real.prepare('UPDATE circles SET size = 3 WHERE id = ?').run(c); const v = await enter('Vik'); await post('invite', { circle: c, tag: await tag(v) }, amit); return (await post('invited', { circle: c, yes: true }, v)).error.includes('full'); })());
real.prepare('UPDATE circles SET size = 150 WHERE id = ?').run(c);

// ---- time, through the server
const S = (all, o = {}) => ({ days: [{ day: sday, all, first: 300, away: 0, ...o }], hush: [] });
now = Date.parse('2027-01-16T06:30:00Z');   // noon in India: eight hours since four
await post('study', { study: S(86400), ...TZ }, nisha);
ok('24 hours at noon are not believed', P(await post('open', { circle: c }, amit), nisha).day === 8 * H + 900);
await post('study', { study: S(2 * H), ...TZ }, amit);
now += 5 * M;
await post('study', { study: S(9 * H), ...TZ }, amit);
ok('nor seven hours in five minutes', P(await post('open', { circle: c }, amit), amit).day <= 8 * H + 900 + 300);
await post('study', { study: S(0), ...TZ }, amit2);
now += 60 * M;
await post('study', { study: S(1 * H), ...TZ }, amit2);
await post('study', { study: S(0), ...TZ }, amit2);
ok('a phone that knows nothing yet does not take the hour away', P(await post('open', { circle: c }, amit), amit2).day === 1 * H);

// ---- fewer calls and less data
r = await post('sync', { study: S(1 * H), days: [{ day: today, score: 70, plan: 80, focus: 70, study: 60 }], run: 2, plans: [], ...TZ }, amit2);
ok('one call tells all and brings the list', r.ok && r.circles.length === 1 && r.profile.tag === tB && asked <= 40, asked);
r = await post('now', { circle: c }, amit);
const sig = r.sig;
ok('the short answer has a mark', /^[0-9a-f]{16}$/.test(sig) && r.people.length >= 2 && !JSON.stringify(r).includes('undefined'));
now += 1 * M;
r = await post('now', { circle: c, sig }, amit);
ok('when only the clock went on, that is all that is said', r.same === true && r.people === undefined && JSON.stringify(r).length < 80, r);
await post('live', { state: 'study', left: 60, study: S(1 * H), ...TZ }, amit2);
r = await post('now', { circle: c, sig }, amit);
ok('a lamp that is lit is told', !r.same && P(r, amit2).live === 'study', r);
const lit = r.sig;
now += 1 * M;
ok('while it burns nothing new is told', (await post('now', { circle: c, sig: lit }, amit)).same === true);
await post('live', { state: 'off', study: S(1 * H + 60), ...TZ }, amit2);
ok('and when it goes out it is', !(await post('now', { circle: c, sig: lit }, amit)).same);
const busy = await enter('Busy');
for (let i = 0; i < 10; i++) await post('create', { name: 'G' + i, pro: true, live: true }, busy);
real.prepare('DELETE FROM boards').run();
r = await post('sync', { study: S(600), days: [{ day: today, score: 70, plan: 80, focus: 70, study: 60 }], ...TZ }, busy);
ok('someone in many groups asks for the list on its own', r.more === true && asked <= 50 && SYNC_CIRCLES === 3, asked);
const four = await enter('Three');
for (let i = 0; i < 3; i++) await post('create', { name: 'F' + i, pro: true, live: true }, four);
real.prepare('DELETE FROM boards').run();
now += 3600e3 + 1;
r = await post('sync', { study: S(600), days: [{ day: today, score: 70, plan: 80, focus: 70, study: 60 }], run: 1, plans: [{ day: today, spans: '420-480' }], ...TZ }, four);
ok('and with three it still fits into one call, in the hour of cleaning too', r.circles.length === 3 && asked <= 46, asked);

await post('delete', {}, amit);
ok('a deleted account leaves nothing of the profile', ['profiles', 'study_seen', 'invites'].every(t => real.prepare('SELECT COUNT(*) AS n FROM ' + t + ' WHERE person = ?').get(amit.id).n === 0) && real.prepare('SELECT COUNT(*) AS n FROM invites WHERE by = ?').get(amit.id).n === 0);
ok('a call asks the database at most 50 times', worst[0] <= 50, worst);
console.log(fails ? fails + ' FAILS' : 'ALL PASS', '(most questions: ' + worst.join(' ') + ')');
process.exit(fails ? 1 : 0);
