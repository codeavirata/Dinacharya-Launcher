// The real Circle server on a real SQLite, for the photos: same code, with people already in it. Only on the scratch branch.
import fs from 'node:fs'; import http from 'node:http'; import { DatabaseSync } from 'node:sqlite'; import { handle } from '../server/src/index.js';
const real = new DatabaseSync(':memory:'); real.exec(fs.readFileSync(new URL('../server/schema.sql', import.meta.url), 'utf8'));
const d1 = { prepare(sql) { const st = real.prepare(sql); let args = []; const q = { bind(...a) { args = a; return q; }, async first() { return st.get(...args) ?? null; }, async run() { return { meta: { changes: Number(st.run(...args).changes) } }; }, async all() { return { results: st.all(...args) }; } }; return q; } };
let clock = Date.parse('2026-11-27T06:30:00Z'); const T = '2026-11-27';
const env = { DB: d1, NOW: () => clock, GOOGLE_PROJECT: '577670501709' };
globalThis.fetch = async (u, i) => new Response(JSON.stringify({ aud: '577670501709-a', sub: '1' + String(i.body).replace(/\D/g, '').padStart(8, '0'), expires_in: '900' }));
const post = async (p, b, s) => { const r = await (await handle(new Request('https://x/v1/circle/' + p, { method: 'POST', headers: s ? { authorization: 'Bearer ' + s } : {}, body: JSON.stringify({ day: T, ...b }) }), env)).json(); if (!r.ok) console.log('SEED', p, JSON.stringify(b).slice(0, 120), r.error); return r; };
let n = 0; const P = {};
const enter = async (name) => { const r = await post('signin', { token: 'token-abcdefghijklmnopqrst-' + (++n), name }); return P[name] = { s: r.session, id: r.id, name }; };
const D = (from, scores, x = {}) => scores.map((v, d) => ({ day: '2026-11-' + (from + d), score: v, plan: v < 0 ? -1 : Math.min(100, v + 2), focus: v < 0 ? -1 : Math.max(0, v - 1), study: x.study ?? 180, first: x.first, slots: d + from === 27 ? x.slots : undefined }));
const early = D(18, [86, 86, 86, 86, 86]);
for (const x of ['Asg', 'Meera', 'Kabir', 'Nisha', 'Rohan', 'Tara', 'Vikram', 'Arjun']) await enter(x);
const [me, meera, kabir, nisha, rohan, tara, vikram, arjun] = Object.values(P);
// 1. six friends with a mentor
const a = await post('create', { name: 'Guided by Meera', pro: true, mentor: true }, meera.s);
for (const p of [me, kabir, nisha, rohan, tara, vikram]) await post('join', { code: a.code, pro: true }, p.s);
// 2. an evening batch, whose mentor I am
const b = await post('create', { name: 'Evening batch', pro: true, mentor: true }, me.s);
const eve = []; for (const x of ['Sahil', 'Pooja', 'Dev', 'Anita', 'Bala', 'Chitra', 'Deepak', 'Esha', 'Gopal', 'Heena', 'Irfan', 'Jaya', 'Kiran', 'Leela', 'Mohan', 'Neha', 'Omkar', 'Pari']) { eve.push(await enter(x)); await post('join', { code: b.code, pro: true }, eve.at(-1).s); }
// 3. a hundred
const c = await post('create', { name: 'Prelims 2027 batch', pro: true, mentor: true }, meera.s);
for (const p of [me, kabir, nisha, rohan, tara, vikram, arjun]) await post('join', { code: c.code, pro: true }, p.s);
const crowd = []; const N = 'Farhan Isha Lata Om Bharat Zoya Sahil Uma Jatin Priya Wasim Hema Qadir Bina Yusuf Meghna Gauri Hari Ila Jeevan Komal Lalit Manoj Naina Ojas Pankaj Rekha Suman Tanvi Usha Varun Yamini Aarti Bhavna Chetan Divya Ekta Firoz Girish Harsh Indu Juhi Kamal Lokesh Madhu Nitin Ovi Prem Ritu Sagar Tarun Udit Vidya Yash Amit Bhim Charu Dinesh Eshan Fatima Gita Hitesh Imran Jyoti Karan Lavanya Mukesh Neeraj Omana Payal Rahul Shreya Tejas Urvi Vivek Zara Ajay Beena Chirag Deepa Elina Faisal Geeta Hemant Ishan Jignesh Kavya Leena Mayank Namrata Pallavi Ravi Sonal Trisha'.split(' ');
for (const x of N) { const p = await enter(x + (P[x] ? ' B' : '')); crowd.push(p); await post('join', { code: c.code, pro: true }, p.s); }
real.prepare("UPDATE members SET joined = '2026-11-02'").run();
const wk = { Asg: [86, 91, 88, 92, 88], Kabir: [95, 90, 93, 88, 94], Nisha: [90, 84, 82, 88, 86], Rohan: [80, 74, 82, 76, 78], Tara: [60, 66, 74, 77, 78], Vikram: [70, 70, 70, 70, 70] }, up = { Asg: 85, Kabir: 91, Nisha: 88, Rohan: 78, Tara: 57, Vikram: 70 }, st = { Asg: 216, Kabir: 252, Nisha: 204, Rohan: 156, Tara: 120, Vikram: 60 }, run = { Asg: 9, Kabir: 12, Nisha: 21, Rohan: 3, Tara: 5, Vikram: 0 }, first = { Asg: 355, Kabir: 340, Nisha: 350, Rohan: 390, Tara: 420, Vikram: 480 };
const spans = { Asg: '420-570,660-780,840-930,1140-1230', Kabir: '360-540,600-780,1110-1260', Nisha: '480-600,900-1020,1140-1260', Rohan: '600-750,960-1080,1140-1230', Tara: '390-480,1020-1110,1140-1290', Vikram: '540-660,1260-1350' };
for (const k of Object.keys(wk)) { await post('share', { circle: a.circle, score: k !== 'Vikram', hours: true, live: true, plan: true }, P[k].s); await post('share', { circle: c.circle, score: true, hours: true, live: true }, P[k].s);
  await post('days', { days: [...D(18, Array(5).fill(up[k]), { study: st[k] - 20 }), ...D(23, wk[k], { study: st[k], first: first[k] })], run: run[k], plans: [0, 1, 2].map(i => ({ day: '2026-11-' + (27 + i), spans: spans[k] })) }, P[k].s); }
await post('goal', { circle: a.circle, hours: 120 }, meera.s); await post('date', { circle: a.circle, name: 'Mock test 3', on: '2026-12-13' }, meera.s);
const task = await post('task', { circle: a.circle, text: 'Write 2 answers on federalism', due: T }, meera.s); for (const p of [kabir, nisha, rohan, tara]) await post('taskdone', { circle: a.circle, id: task.id }, p.s);
await post('room', { circle: a.circle, name: 'Evening room', every: 0, startIn: 450, study: 50, rest: 10, rounds: 2 }, nisha.s);
await post('word', { circle: a.circle, person: me.id, kind: 'well' }, kabir.s); await post('word', { circle: a.circle, person: me.id, kind: 'together' }, nisha.s); await post('word', { circle: a.circle, person: me.id, kind: 'lighter' }, meera.s);
const ch = await post('challenge', { circle: a.circle, kind: 'early', goal: 360 }, me.s); for (const p of [kabir, nisha, rohan]) await post('challengejoin', { circle: a.circle, id: ch.id }, p.s);
real.prepare("UPDATE challenges SET from_day = '2026-11-23', to_day = '2026-11-29' WHERE id = ?").run(ch.id); real.prepare("UPDATE days_more SET first = 350 WHERE person = ? AND day <> '2026-11-25'").run(rohan.id);
const du = await post('challenge', { circle: a.circle, kind: 'duel', person: kabir.id }, me.s); await post('challengejoin', { circle: a.circle, id: du.id }, kabir.s);
const owl = await enter('Olive'), o = await post('create', { name: 'Night owls' }, owl.s); await post('days', { days: D(23, [80, 81, 82, 80, 82]) }, owl.s); real.prepare("UPDATE members SET joined = '2026-11-02' WHERE circle = ?").run(o.circle);
const vs = await post('challenge', { circle: a.circle, kind: 'circles', code: o.code }, meera.s); await post('challengejoin', { circle: o.circle, id: vs.id }, owl.s);
// the evening batch
const slots = '420:1,570:1,690:0,840:0,990:0,1140:2';
for (let i = 0; i < eve.length; i++) { const p = eve[i], away = p.name === 'Sahil', none = i === 16 || i === 17, w = p.name === 'Pooja' ? [82, 79, 70, 58, 55] : p.name === 'Dev' ? [64, 60, 58, 57, 50] : [70 + i, 74 + i % 7, 72 + i, 75, i % 6 === 4 ? 48 : 78]; await post('share', { circle: b.circle, slots: p.name === 'Pooja' || p.name === 'Dev' }, p.s);
  const days = [...early, ...D(23, w, { study: 150 + i * 6, slots })]; await post('days', { days: away ? days.filter(d => d.day < '2026-11-25') : none ? days.filter(d => d.day < T) : days, run: i % 9 }, p.s); }
const t2 = await post('task', { circle: b.circle, text: 'Write 2 answers', due: T }, me.s); for (const p of eve.slice(4, 16)) await post('taskdone', { circle: b.circle, id: t2.id }, p.s);
// the hundred
let k = 0; for (const p of crowd) { k++; const base = 97 - Math.round(Math.pow(k / 93, 0.8) * 44 + (k * 7) % 5), w = [0, 3, -2, 1, 2].map(x => Math.max(35, Math.min(100, base + x))); if (k % 9 === 5) w[4] = 45; await post('share', { circle: c.circle, live: k % 8 !== 0 }, p.s);
  let days = [...D(18, Array(5).fill(Math.max(40, base - (k % 7) + 3))), ...D(23, w, { study: 60 + base * 2 })]; if (k % 16 === 7) days = days.filter(d => d.day < '2026-11-25'); else if (k % 5 === 1) days = days.filter(d => d.day < T); await post('days', { days, run: k % 25 }, p.s); }
await post('mentorset', { circle: c.circle, person: arjun.id }, meera.s);
await post('teams', { circle: c.circle, size: 10 }, meera.s);
for (const x of ['0', '1', '2', '3']) await post('teams', { circle: c.circle, team: x, mentor: arjun.id }, meera.s);
const g = real.prepare('SELECT team FROM member_more WHERE circle = ? AND person = ?').get(c.circle, me.id).team; for (const p of [kabir, nisha, tara]) await post('teams', { circle: c.circle, person: p.id, team: g }, meera.s);
const hall = await post('room', { circle: c.circle, name: 'Silent hall', every: 0, startIn: 0, study: 50, rest: 10, rounds: 4 }, meera.s); real.prepare('UPDATE rooms SET start = ? WHERE id = ?').run(clock - 90 * 60e3, hall.room); real.prepare('DELETE FROM room_people').run();
await post('room', { circle: c.circle, name: 'Early room', every: 1, startIn: 1020, study: 50, rest: 10, rounds: 2 }, meera.s); const er = await post('room', { circle: c.circle, name: 'Evening room', every: 1, startIn: 420, study: 50, rest: 10, rounds: 2 }, meera.s);
for (const p of crowd.slice(20, 42)) await post('roomgo', { circle: c.circle, room: er.room }, p.s);
for (const p of crowd.filter((_, i) => i % 7 === 1)) { await post('roomgo', { circle: c.circle, room: hall.room }, p.s); await post('live', { state: 'together', room: hall.room }, p.s); }
for (let i = 0; i < crowd.length; i++) if (i % 7 === 0 || i % 7 === 3) await post('live', { state: 'study', left: 200, ago: 20 + (i * 13) % 190 }, crowd[i].s); else if (i % 11 === 5) await post('live', { state: 'break', left: 25, ago: 3 + i % 9 }, crowd[i].s);
await post('live', { state: 'study', left: 60, ago: 78 }, kabir.s); await post('live', { state: 'study', left: 90, ago: 25 }, nisha.s); await post('live', { state: 'study', left: 90, ago: 12 }, tara.s); await post('live', { state: 'break', left: 20, ago: 4 }, rohan.s);
await post('notice', { circle: c.circle, title: 'Mock test 3 moves to Sunday, 13 December', body: 'Same syllabus, 9:30 AM. Please finish Polity by Friday.', pinned: true }, meera.s); const v = await post('notice', { circle: c.circle, title: 'When should the evening room start?', options: ['7:00 PM', '8:00 PM', '9:00 PM'], days: 2 }, meera.s);
const nid = real.prepare('SELECT id FROM notices WHERE pinned = 1').get().id; crowd.slice(0, 71).forEach(p => real.prepare('INSERT INTO notice_seen VALUES (?, ?, -1)').run(nid, p.id)); for (let i = 0; i < 86; i++) await post('read', { circle: c.circle, id: v.id, pick: i < 50 ? 0 : i < 77 ? 1 : 2 }, crowd[i].s);
await post('rules', { circle: c.circle, ask: true }, meera.s); for (const x of ['Harshad', 'Simran', 'Gurpreet', 'Nafisa']) { const p = await enter(x); await post('join', { code: c.code }, p.s); }
const dd = await post('create', { name: 'RAS Mains circle', pro: true }, me.s); for (const p of [kabir, nisha, tara, vikram]) await post('join', { code: dd.code, pro: true }, p.s); for (const p of [me, kabir, nisha, tara, vikram]) await post('share', { circle: dd.circle, score: true, hours: true, live: true }, p.s); await post('days', { days: D(23, wk.Asg, { study: 216 }) }, me.s);

// the study hall of the design: eight friends, I am the owner
const hs = (all, first, away) => ({ days: all.map((v, i) => v < 0 ? null : ({ day: plus(-(all.length - 1 - i)), all: Math.round(v * 3600), first: first[i], away: Math.round(v * 3600 * (away ?? 3) / 100) })).filter(Boolean), hush: [] });
const plus = (n) => new Date(Date.parse(T + 'T00:00:00Z') + n * 86400e3).toISOString().slice(0, 10);
const e = await post('create', { name: 'UPSC 2027 friends', pro: true, exam: 'upsc', goal: 360, open: 0, idle: 5, live: true, score: false, lang: 'en' }, me.s);
for (const p of [kabir, nisha, tara, rohan, vikram, meera, arjun]) await post('join', { code: e.code, pro: true, live: true, score: false }, p.s);
real.prepare("UPDATE members SET joined = '2026-11-02' WHERE circle = ?").run(e.circle);
const H5 = { Kabir: [[8.1, 7.4, 8, 7.7, 5.2], [310, 322, 305, 312, 308], 2], Nisha: [[6, 6.6, 3.2, 6.3, 4.1], [362, 358, 550, 365, 349], 5], Tara: [[2.1, 4.4, 5, 6.2, 2.9], [630, 485, 465, 410, 418], 9], Rohan: [[4.1, 0, 5.3, 4.8, 2.6], [495, -1, 450, 475, 580], 6], Vikram: [[3, 1.2, 0, 0, 1], [540, 850, -1, -1, 725], 28], Meera: [[5.4, 6.1, 6, 5, 4], [420, 400, 415, 432, 440], 1], Arjun: [[6, 6.2, 5.1, 0, 0], [380, 375, 408, -1, -1], 4] };
for (const [k, [a, f, w]] of Object.entries(H5)) await post('study', { sday: T, study: hs(a, f, w) }, P[k].s);
await post('live', { sday: T, state: 'study', left: 90, ago: 168, study: hs(H5.Kabir[0].map((v, i) => i === 4 ? 2.4 : v), H5.Kabir[1], 2) }, kabir.s); await post('live', { sday: T, state: 'study', left: 90, ago: 25, study: hs(...H5.Nisha) }, nisha.s); await post('live', { sday: T, state: 'study', left: 90, ago: 9, study: hs(...H5.Tara) }, tara.s); await post('live', { sday: T, state: 'break', left: 20, ago: 4, study: hs(...H5.Rohan) }, rohan.s);
await post('mission', { circle: e.circle, kind: 'early', value: 360 }, me.s); await post('mission', { circle: e.circle, kind: 'check', text: 'Write 2 answers' }, me.s);
const em = (await post('open', { circle: e.circle, sday: T }, me.s)).missions.find(m => m.kind === 'check').id; for (const p of [kabir, nisha, meera]) await post('missiondone', { circle: e.circle, id: em, sday: T }, p.s);
await post('hall', { circle: e.circle, about: 'Prelims first. We light the lamp before 6.' }, me.s);
// groups that can be found
const pub = {}; let fx = 0;
for (const [name, exam, goal, open_, about, lang, many, live] of [['Prelims 2027, early birds', 'upsc', 360, 2, 'We start before 6 in the morning and study 6 hours a day until Prelims. Serious people only.', 'en', 41, 17], ['Answer writing circle', 'upsc', 240, 1, 'Two answers every evening.', 'en', 12, 5], ['Night owls, Hindi medium', 'upsc', 300, 2, 'Jaipur', 'hi', 28, 11], ['RAS Mains, 8 hours a day', 'psc', 480, 2, '', 'hi', 23, 9]]) {
  const boss = await enter('Host' + (++fx)), q = await post('create', { name, exam, goal, open: open_, about: '', lang, idle: 5, live: true, score: false, pro: true }, boss.s); await post('hall', { circle: q.circle, about }, boss.s); await post('rules', { circle: q.circle, size: 50, pro: true }, boss.s); pub[name] = q.circle;
  if (name.startsWith('Prelims')) await post('mission', { circle: q.circle, kind: 'early', value: 360 }, boss.s);
  for (let i = 1; i < many; i++) { const p = await enter('Guest ' + fx + '.' + i); await post('join', { circle: q.circle, live: true, score: false }, p.s); if (open_ === 1) await post('answer', { circle: q.circle, person: p.id, yes: true }, boss.s); await post('study', { sday: T, study: hs([goal / 60 + 0.8 + (i % 5) / 10 - 0.2, goal / 60 + 0.6], [340, 350], 3) }, p.s); if (i <= live) await post('live', { sday: T, state: 'study', left: 100, ago: i * 3 }, p.s);
    if (fx === 1) await post('exam', { sday: T, exam: 'upsc', nick: ['Ananya_S', 'topper_in_making', 'Rituraj', 'Neel27'][i - 1] || 'reader' + i, study: hs([[11.7, 11.33, 10.96, 10.7][i - 1] || Math.abs((i * 37) % 90) / 11], [340], 3) }, p.s); }
}
// profiles, the same name twice, an invitation by ID and somebody who asks to join
const face = (p, face, tint, exam = '') => post('profile', { face, tint, exam }, p.s);
await face(kabir, 'm', 1); await face(nisha, 'f', 2); await face(rohan, 'book', 4); await face(tara, 'f', 5); await face(vikram, 'star', 0); await face(meera, 'f', 3); await face(P.Pooja, 'moon', 2); await face(P.Sahil, 'm', 5);
const twin = async (name, look, tint) => { const r = await post('signin', { token: 'token-abcdefghijklmnopqrst-' + (++n), name }), p = { s: r.session, id: r.id, name }; await face(p, look, tint); return p; };
const k2 = await twin('Kabir', '', -1), p2 = await twin('Pooja', 'f', 0);
await post('join', { code: e.code, live: true, score: false, pro: true }, k2.s); await post('study', { sday: T, study: hs([2.4, 3], [380], 2) }, k2.s);
await post('join', { code: b.code, live: true, pro: true }, p2.s);
await post('rules', { circle: b.circle, ask: true }, me.s); const asker = await twin('Ananya', 'f', 4); await post('join', { code: b.code, pro: true }, asker.s);
const club = await post('create', { name: 'Essay club', exam: 'upsc', goal: 180, pro: true, live: true, score: false }, P.Pooja.s);
await post('invite', { circle: club.circle, tag: (await post('profile', {}, me.s)).tag }, P.Pooja.s);
const free = await twin('Ishita', 'f', 1), freeTag = (await post('profile', {}, free.s)).tag;
real.exec('DELETE FROM boards'); real.prepare("UPDATE sessions SET seen = ?").run(clock);
fs.writeFileSync('/tmp/circle.env', `ME=${me.s}\nMEID=${me.id}\nMEERA=${meera.s}\nCA=${a.circle}\nCB=${b.circle}\nCC=${c.circle}\nCD=${dd.circle}\nCE=${e.circle}\nCODE=${e.code}\nPUB=${pub['Prelims 2027, early birds']}\nASK=${pub['Answer writing circle']}\nKABIR=${kabir.id}\nPOOJA=${P.Pooja.id}\nFREE=${freeTag}\nKTWO=${k2.id}\n`);
http.createServer(async (q, r) => { let t = ''; for await (const x of q) t += x; await new Promise(z => setTimeout(z, +process.env.DELAY || 0)); const x = await handle(new Request('http://h' + q.url, { method: q.method, headers: q.headers, body: q.method === 'POST' ? t : undefined }), env);
  if (q.url.endsWith('/week')) clock = Date.parse('2026-11-30T06:30:00Z');
  const y = await x.text(); console.log(q.url, x.status, y.slice(0, 120)); r.writeHead(x.status, Object.fromEntries(x.headers)); r.end(y); }).listen(8787, () => console.log('up'));
