// Circle, second part: goals, cheers, tasks, teams, study rooms, notices, challenges and what a mentor sees. circle.js has signed the person in and
// calls more() for every path it does not know itself. The same rules hold here: only a member reads a circle, nothing that is not shared is told,
// people who blocked each other do not meet, and every SQL text is a fixed string.
import { plusDays, monday, sessionEnd, liveNow, standing, rank, cleanName, contact } from './circle.js';
import { invitations, oldInvites, profileOf, sameNames } from './profile.js';
import { todayStudy, stretch, clean, rankTime, hallFront, hallAway, hallDisband, wakeable, askChanged, sweep, weekOf } from './hall.js';

const MIN = 60e3, DAY_MS = 86400e3;
const DAY = /^\d{4}-\d{2}-\d{2}$/;
export const CHEERS = ['well', 'keep', 'good', 'rest', 'thanks'];     // ready-made words: nobody writes to another person freely
const MENTOR_WORDS = ['nudge', 'note', 'lighter'];
const TEAM_NAMES = ['Himalaya', 'Ganga', 'Nilgiri', 'Thar', 'Kaveri', 'Aravalli', 'Narmada', 'Sahyadri', 'Chilika', 'Vindhya', 'Godavari', 'Satpura', 'Yamuna', 'Shivalik', 'Krishna'];
export const TEAM_SIZE = 10, MOST_ROOMS = 12, MOST_NOTICES = 60, MOST_TASKS = 60;
const SLOTS = /^\d{1,4}:[012](,\d{1,4}:[012]){0,39}$/, SPANS = /^\d{1,4}-\d{1,4}(,\d{1,4}-\d{1,4}){0,19}$/;

// ---- rules that need no database

// When a room is open next, or the one that is open now: { start, open }.
export function roomTime(r, now) {
  const long = sessionEnd({ ...r, start: 0 });
  if (!r.every || now < r.start) return { start: r.start, open: now >= r.start && now < r.start + long };
  const per = r.every * DAY_MS, s = r.start + Math.floor((now - r.start) / per) * per;
  return now < s + long ? { start: s, open: true } : { start: s + per, open: false };
}

// How a student's day stands, for the mentor: 'away' (nothing for three days), 'none' (not begun), 'behind', 'ok', or 'hidden' when it is not shared.
export function dayState(p, got, today) {
  if (!p.s && !p.h) return 'hidden';
  if (p.last && p.last <= plusDays(today, -3)) return 'away';
  if (!p.last && p.joined <= plusDays(today, -3)) return 'away';
  if (!got || (got.score < 0 && got.study <= 0 && got.plan < 0)) return 'none';
  if (got.plan >= 0) return got.plan < 60 ? 'behind' : 'ok';
  return got.study > 0 ? 'ok' : 'none';
}

// Teams of about ten that are equally strong: the best is given to the first team, the next to the second, and back again.
export function mix(people, size) {
  const n = Math.max(1, Math.round(people.length / size)), out = [];
  [...people].sort((a, b) => b.score - a.score || (a.id < b.id ? -1 : 1)).forEach((p, i) => {
    const lap = Math.floor(i / n), at = i % n;
    out.push({ person: p.id, team: String(lap % 2 ? n - 1 - at : at) });
  });
  return { n, out };
}

// The hours the phone says it studies, with everything that is not a time left out.
export const cleanSpans = (s) => typeof s === 'string' && SPANS.test(s) ? s.split(',').map(x => x.split('-').map(Number)).filter(([a, b]) => a < b && b <= 2160).map(x => x.join('-')).join(',') : '';
export const cleanSlots = (s) => typeof s === 'string' && SLOTS.test(s) ? s : '';

// A text of more than one line, without marks that hide or turn text around.
export function cleanText(s, max) {
  if (typeof s !== 'string') return '';
  return s.split(/\r?\n/).map(l => cleanName(l, max) || '').join('\n').replace(/\n{3,}/g, '\n\n').trim().slice(0, max);
}

// What a person's row says, without what only the clock changes. Under a symbol, so that it is in no answer.
const KEY = Symbol('key');
async function sigOf(s) {
  const text = s.people.filter(p => p.live || p.today > 0 || p.off).map(p => p[KEY] + ',' + p.place).join(';') + '|' + s.hidden.study + ',' + s.hidden.rest;
  return [...new Uint8Array(await crypto.subtle.digest('SHA-256', new TextEncoder().encode(text)))].slice(0, 8).map(v => v.toString(16).padStart(2, '0')).join('');
}

// ---- the numbers of a circle, the same for everyone who looks; what one person may see of them is decided in seen()

async function make(x, c) {
  const { all, db, today } = x, week = monday(today), before = plusDays(week, -7);
  const people = await all(db.prepare('SELECT p.id, p.name, m.score AS s, m.hours AS h, m.paused, m.joined, COALESCE(o.mentor, 0) AS mentor, COALESCE(o.team, ?2) AS team, COALESCE(o.see, ?3) AS see, COALESCE(o.plan, 0) AS pl, COALESCE(o.slots, 0) AS sl, COALESCE(r.run, 0) AS run, COALESCE(f.tag, ?2) AS tag, COALESCE(f.face, ?2) AS face, COALESCE(f.tint, -1) AS tint FROM members m JOIN people p ON p.id = m.person LEFT JOIN member_more o ON o.circle = m.circle AND o.person = m.person LEFT JOIN people_more r ON r.person = m.person LEFT JOIN profiles f ON f.person = m.person WHERE m.circle = ?1').bind(c.id, '', 'all'));
  const twin = sameNames(people);
  const rows = await all(db.prepare('SELECT d.person, d.day, d.score, d.plan, d.focus, d.study FROM members m JOIN days d ON d.person = m.person WHERE m.circle = ? AND d.day >= ? AND d.day <= ?').bind(c.id, before, today));
  const by = {}, hours = [0, 0, 0, 0, 0, 0, 0], timed = {};
  for (const r of rows) (by[r.person] = by[r.person] || {})[r.day] = r;
  // the time of the study timer stands for the study slots of a day, on every day a phone sent it
  if (x.boards && !x.timed) x.timed = await all(db.prepare('SELECT s.circle, s.person, s.day, s.secs FROM members m JOIN study_days s ON s.circle = m.circle WHERE m.person = ? AND s.day >= ?').bind(x.me.id, before));   // for the list of all circles, once
  for (const r of x.timed || await all(db.prepare('SELECT circle, person, day, secs FROM study_days WHERE circle = ? AND day >= ?').bind(c.id, before))) if (r.circle === c.id) (timed[r.person] = timed[r.person] || {})[r.day] = Math.round(r.secs / 60);
  const out = people.map(p => {
    const got = by[p.id] || {}, off = days(p.paused), mine = timed[p.id] || {};
    const min = (d) => off.includes(d) || d < p.joined ? 0 : mine[d] !== undefined ? mine[d] : got[d] ? got[d].study : 0;
    const w = standing(got, p.joined > week ? p.joined : week, today, off);
    const o = { id: p.id, name: p.name, ...(p.face ? { face: p.face } : {}), ...(p.tint >= 0 ? { tint: p.tint } : {}), ...(p.tag && twin(p) ? { tag: p.tag } : {}), mentor: p.mentor, team: p.team, see: p.see, s: p.s, h: p.h, pl: p.pl, sl: p.sl, joined: p.joined, off: p.paused, last: [...Object.keys(got), ...Object.keys(mine).filter(d => mine[d] > 0)].sort().pop() || '',
      score: -1, plan: -1, focus: -1, study: -1, up: 0, today: 0, run: p.s ? p.run : 0, w: [] };
    if (p.s) {
      Object.assign(o, { score: w.score, plan: w.plan, focus: w.focus });
      if (p.joined <= before) { const l = standing(got, before, plusDays(week, -1), off); if (l.score >= 0 && w.score >= 0) o.up = w.score - l.score; }
      for (let i = 0; i < 7; i++) { const r = got[plusDays(week, i)]; o.w.push(r && !off.includes(r.day) ? r.score : -1); }
    }
    if (p.h) {
      o.study = 0;
      for (let i = 0; i < 7; i++) { const v = min(plusDays(week, i)); o.study += v; if (!p.mentor) hours[i] += v; }
      if (!off.includes(today)) o.today = min(today);
    }
    o.st = dayState(p.last ? p : { ...p, last: o.last }, off.includes(today) ? null : got[today] ? { ...got[today], study: Math.max(got[today].study, mine[today] || 0) } : mine[today] > 0 ? { score: -1, plan: -1, study: mine[today] } : null, today);
    return o;
  });
  return { people: out, hours };
}
const days = (s) => (s ? String(s).split(',').filter(d => DAY.test(d)) : []);

// The numbers of a circle: worked out again after a minute in a big one, and after every change in a small one.
export async function board(x, c, most = 60e3) {
  const { one, db, now, today } = x;
  const b = x.boards ? x.boards[c.id] : await one(db.prepare('SELECT day, made, data FROM boards WHERE circle = ?').bind(c.id));
  if (b && b.day === today && now - b.made < most && now >= b.made) return JSON.parse(b.data);
  const got = await make(x, c);
  await db.prepare('INSERT INTO boards (circle, day, made, n, data) VALUES (?, ?, ?, ?, ?) ON CONFLICT(circle) DO UPDATE SET day = excluded.day, made = excluded.made, n = excluded.n, data = excluded.data').bind(c.id, today, now, got.people.length, JSON.stringify(got)).run();
  return got;
}
export const stale = (db, id) => db.prepare('DELETE FROM boards WHERE circle = ?').bind(id).run();

// For the list of all circles: what is known already and who studies now, asked once for all of them. D1 takes 50 questions for one call.
export async function ahead(x) {
  const { all, db, me } = x;
  x.boards = {}; x.lives = {}; x.shows = new Set();
  for (const b of await all(db.prepare('SELECT b.circle, b.day, b.made, b.data FROM boards b JOIN members m ON m.circle = b.circle WHERE m.person = ?').bind(me.id))) x.boards[b.circle] = b;
  for (const l of await all(db.prepare('SELECT s.circle AS here, s.person AS who, l.state, l.circle AS room, l.since, l.until, l.day, l.done, t.start, t.study, t.rest, t.rounds FROM members m JOIN live_share s ON s.circle = m.circle JOIN live l ON l.person = s.person LEFT JOIN together t ON t.circle = l.circle WHERE m.person = ?').bind(me.id))) (x.lives[l.here] = x.lives[l.here] || {})[l.who] = l;
  for (const s of await all(db.prepare('SELECT circle FROM live_share WHERE person = ?').bind(me.id))) x.shows.add(s.circle);
}

// Who a person does not meet, and who counts them as a friend.
export async function ties(x) {
  const { all, db, me } = x, gone = new Set(), fans = new Set(), stars = new Set();
  for (const r of await all(db.prepare('SELECT person, other FROM blocks WHERE person = ?1 OR other = ?1').bind(me.id))) gone.add(r.person === me.id ? r.other : r.person);
  for (const r of await all(db.prepare('SELECT person, other FROM stars WHERE person = ?1 OR other = ?1').bind(me.id))) r.other === me.id ? fans.add(r.person) : stars.add(r.other);
  return { gone, fans, stars };
}

/** Everyone in a circle that this person may see, with places in the week. { people, hours, hidden: { study, rest } } */
export async function seen(x, c, t, most) {
  const { all, db, me, now, today } = x, b = await board(x, c, most), lives = {}, hidden = { study: 0, rest: 0 };
  if (x.lives) Object.assign(lives, x.lives[c.id]);
  else for (const l of await all(db.prepare('SELECT s.person AS who, l.state, l.circle AS room, l.since, l.until, l.day, l.done, t.start, t.study, t.rest, t.rounds FROM live_share s JOIN live l ON l.person = s.person LEFT JOIN together t ON t.circle = l.circle WHERE s.circle = ?').bind(c.id))) lives[l.who] = l;
  const own = b.people.find(p => p.id === me.id) || { team: '' }, st = await todayStudy(x, c.id);
  const people = b.people.filter(p => !t.gone.has(p.id)).map(p => {
    const off = days(p.off).includes(today), l = lives[p.id];
    const o = { id: p.id, name: p.name, ...(p.face ? { face: p.face } : {}), ...(p.tint >= 0 ? { tint: p.tint } : {}), ...(p.tag ? { tag: p.tag } : {}), me: p.id === me.id, owner: p.id === c.owner, mentor: !!p.mentor, team: p.team, star: t.stars.has(p.id), score: p.score, plan: p.plan, focus: p.focus, study: p.study, up: p.up, run: p.run, w: p.w,
      shares: !!p.s, paused: off, live: '', secs: 0, today: p.today, room: '', first: -1, clean: -1, off: 0 };
    const row = off ? null : st.rows[p.id];   // what the phone counted for this group; a phone with an older app sends none
    let runs = 0;
    if (l && !off && !st.hush[p.id]) {
      const n = liveNow(l, l.start ? l : null, now);
      if (o.me || p.see === 'all' || (p.see === 'team' && ((p.team && p.team === own.team) || t.fans.has(p.id)))) {
        o.live = n.on;
        o.secs = n.on ? Math.max(0, Math.round((now - n.since) / 1000)) : 0;
        o.today = Math.max(o.today, (l.day === today ? l.done : 0) + (n.on || l.day === today ? n.minutes : 0));
        if (n.on && l.state === 'together' && l.start) o.room = l.room;
        if (l.day === x.sday) { runs = stretch(l, now); if (!n.on) o.off = Math.max(1, Math.round((now - (l.state === 'off' ? l.since : l.until)) / 1000)); }
      } else if (n.on) hidden[n.on === 'study' ? 'study' : 'rest']++;
    }
    if (row) { o.day = row.secs + runs; o.first = row.first; o.clean = clean(row.secs, row.away); o.today = Math.round(o.day / 60); } else o.day = o.today * 60;
    if (!p.h) { o.day = -1; o.first = -1; o.clean = -1; }
    o[KEY] = [p.id, o.live, l && !off ? l.state + l.since : '', row ? row.secs + '/' + row.away : p.today, o.first, o.room, off].join();
    return o;
  });
  const places = Object.fromEntries(rankTime(people.filter(p => !p.mentor).map(p => ({ id: p.id, name: p.name, me: p.me, secs: Math.max(0, p.day) }))).map(p => [p.id, p.place]));
  for (const p of people) p.place = p.day < 0 ? 0 : places[p.id] || 0;
  return { people: [...rank(people.filter(p => !p.mentor)), ...people.filter(p => p.mentor).map(p => ({ ...p, rank: 0 }))], hours: b.hours, hidden, raw: b.people };
}

export async function extra(x, id) {
  return (await x.one(x.db.prepare('SELECT goal, date_name, date_day, ask, invite, until FROM circle_more WHERE circle = ?').bind(id))) || { goal: 0, date_name: '', date_day: '', ask: 0, invite: 1, until: '' };
}
export async function role(x, id, person) {
  return (await x.one(x.db.prepare('SELECT mentor, team, see, plan, slots FROM member_more WHERE circle = ? AND person = ?').bind(id, person))) || { mentor: 0, team: '', see: 'all', plan: 0, slots: 0 };
}
const ROLE = { mentor: 0, team: '', see: 'all', plan: 0, slots: 0 };
export async function setRole(x, id, person, o) {
  const r = { ...ROLE, ...(await role(x, id, person)), ...o };
  await x.db.prepare('INSERT INTO member_more (circle, person, mentor, team, see, plan, slots) VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT(circle, person) DO UPDATE SET mentor = excluded.mentor, team = excluded.team, see = excluded.see, plan = excluded.plan, slots = excluded.slots').bind(id, person, r.mentor, r.team, r.see, r.plan, r.slots).run();
  await stale(x.db, id);
}
async function setMore(x, id, o) {
  const r = { ...(await extra(x, id)), ...o };
  await x.db.prepare('INSERT INTO circle_more (circle, goal, date_name, date_day, ask, invite, until) VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT(circle) DO UPDATE SET goal = excluded.goal, date_name = excluded.date_name, date_day = excluded.date_day, ask = excluded.ask, invite = excluded.invite, until = excluded.until').bind(id, r.goal, r.date_name, r.date_day, r.ask, r.invite, r.until).run();
}

/**
 * Takes a person out of one circle, or out of all of them ({@code id} is ''), with everything that belongs to them there. The oldest member (one of the
 * mentors first) takes a circle over from an owner who goes. A circle with nobody left is deleted with all it holds.
 */
export async function goAway(x, person, id) {
  const { all, db } = x, run = (q) => q.bind(person, id).run();
  await hallAway(x, person, id);
  await run(db.prepare('DELETE FROM boards WHERE circle IN (SELECT circle FROM members WHERE person = ?1 AND (?2 = \'\' OR circle = ?2))'));
  await run(db.prepare('DELETE FROM members WHERE person = ?1 AND (?2 = \'\' OR circle = ?2)'));
  await run(db.prepare('DELETE FROM live_share WHERE person = ?1 AND (?2 = \'\' OR circle = ?2)'));
  await run(db.prepare('DELETE FROM together WHERE person = ?1 AND (?2 = \'\' OR circle = ?2)'));
  if (id) await run(db.prepare('DELETE FROM invites WHERE by = ?1 AND circle = ?2'));   // with the account, profileForget does it
  await run(db.prepare('DELETE FROM member_more WHERE person = ?1 AND (?2 = \'\' OR circle = ?2)'));
  await run(db.prepare('DELETE FROM words WHERE (person = ?1 OR by = ?1) AND (?2 = \'\' OR circle = ?2)'));
  await run(db.prepare('DELETE FROM task_people WHERE (person = ?1 AND (?2 = \'\' OR task IN (SELECT id FROM tasks WHERE circle = ?2))) OR task IN (SELECT id FROM tasks WHERE by = ?1 AND (?2 = \'\' OR circle = ?2))'));
  await run(db.prepare('DELETE FROM notice_seen WHERE (person = ?1 AND (?2 = \'\' OR notice IN (SELECT id FROM notices WHERE circle = ?2))) OR notice IN (SELECT id FROM notices WHERE by = ?1 AND (?2 = \'\' OR circle = ?2))'));
  await run(db.prepare('DELETE FROM room_people WHERE (person = ?1 AND (?2 = \'\' OR room IN (SELECT id FROM rooms WHERE circle = ?2))) OR room IN (SELECT id FROM rooms WHERE by = ?1 AND (?2 = \'\' OR circle = ?2))'));
  await run(db.prepare('DELETE FROM challenge_people WHERE person = ?1 AND (?2 = \'\' OR challenge IN (SELECT id FROM challenges WHERE circle = ?2))'));
  await run(db.prepare('UPDATE teams SET mentor = \'\' WHERE mentor = ?1 AND (?2 = \'\' OR circle = ?2)'));
  // what this person wrote for others goes with them
  await run(db.prepare('DELETE FROM tasks WHERE by = ?1 AND (?2 = \'\' OR circle = ?2)'));
  await run(db.prepare('DELETE FROM notices WHERE by = ?1 AND (?2 = \'\' OR circle = ?2)'));
  await run(db.prepare('DELETE FROM rooms WHERE by = ?1 AND (?2 = \'\' OR circle = ?2)'));
  await run(db.prepare('UPDATE circles SET owner = (SELECT m.person FROM members m LEFT JOIN member_more o ON o.circle = m.circle AND o.person = m.person WHERE m.circle = circles.id ORDER BY COALESCE(o.mentor, 0) DESC, m.joined, m.rowid LIMIT 1) WHERE owner = ?1 AND (?2 = \'\' OR id = ?2) AND EXISTS (SELECT 1 FROM members m WHERE m.circle = circles.id)'));
  if (!(await all(db.prepare('SELECT id FROM circles WHERE owner = ?1 AND (?2 = \'\' OR id = ?2) AND NOT EXISTS (SELECT 1 FROM members m WHERE m.circle = circles.id) LIMIT 1').bind(person, id))).length) return;
  await db.prepare('DELETE FROM circles WHERE NOT EXISTS (SELECT 1 FROM members m WHERE m.circle = circles.id)').run();
  await db.prepare('DELETE FROM challenges WHERE circle NOT IN (SELECT id FROM circles) OR (other <> \'\' AND other NOT IN (SELECT id FROM circles))').run();
  await db.prepare('DELETE FROM challenge_people WHERE challenge NOT IN (SELECT id FROM challenges)').run();
  await db.prepare('DELETE FROM removed WHERE circle NOT IN (SELECT id FROM circles)').run();
  await db.prepare('DELETE FROM together WHERE circle NOT IN (SELECT id FROM circles) AND circle NOT IN (SELECT id FROM rooms)').run();
  await db.prepare('DELETE FROM teams WHERE circle NOT IN (SELECT id FROM circles)').run();
  await db.prepare('DELETE FROM asks WHERE circle NOT IN (SELECT id FROM circles)').run();
  await db.prepare('DELETE FROM circle_more WHERE circle NOT IN (SELECT id FROM circles)').run();
}
/** Deletes a circle with everything in it, for everyone. One statement for each table, however many people are in it. */
export async function disband(x, id) {
  const { db } = x;
  await hallDisband(x, id);
  await db.prepare('DELETE FROM task_people WHERE task IN (SELECT id FROM tasks WHERE circle = ?1)').bind(id).run();
  await db.prepare('DELETE FROM notice_seen WHERE notice IN (SELECT id FROM notices WHERE circle = ?1)').bind(id).run();
  await db.prepare('DELETE FROM room_people WHERE room IN (SELECT id FROM rooms WHERE circle = ?1)').bind(id).run();
  await db.prepare('DELETE FROM challenge_people WHERE challenge IN (SELECT id FROM challenges WHERE circle = ?1 OR other = ?1)').bind(id).run();
  await db.prepare('DELETE FROM together WHERE circle = ?1 OR circle IN (SELECT id FROM rooms WHERE circle = ?1)').bind(id).run();
  await db.prepare('DELETE FROM challenges WHERE circle = ?1 OR other = ?1').bind(id).run();
  await db.prepare('DELETE FROM tasks WHERE circle = ?1').bind(id).run();
  await db.prepare('DELETE FROM notices WHERE circle = ?1').bind(id).run();
  await db.prepare('DELETE FROM rooms WHERE circle = ?1').bind(id).run();
  await db.prepare('DELETE FROM words WHERE circle = ?1').bind(id).run();
  await db.prepare('DELETE FROM teams WHERE circle = ?1').bind(id).run();
  await db.prepare('DELETE FROM asks WHERE circle = ?1').bind(id).run();
  await db.prepare('DELETE FROM invites WHERE circle = ?1').bind(id).run();
  await db.prepare('DELETE FROM boards WHERE circle = ?1').bind(id).run();
  await db.prepare('DELETE FROM live_share WHERE circle = ?1').bind(id).run();
  await db.prepare('DELETE FROM member_more WHERE circle = ?1').bind(id).run();
  await db.prepare('DELETE FROM removed WHERE circle = ?1').bind(id).run();
  await db.prepare('DELETE FROM circle_more WHERE circle = ?1').bind(id).run();
  await db.prepare('DELETE FROM members WHERE circle = ?1').bind(id).run();
  await db.prepare('DELETE FROM circles WHERE id = ?1').bind(id).run();
}
/** The rest of a person, when the account is deleted. */
export async function forgetAll(x, person) {
  const { db } = x;
  await db.prepare('DELETE FROM days_more WHERE person = ?').bind(person).run();
  await db.prepare('DELETE FROM plans WHERE person = ?').bind(person).run();
  await db.prepare('DELETE FROM people_more WHERE person = ?').bind(person).run();
  await db.prepare('DELETE FROM stars WHERE person = ?1 OR other = ?1').bind(person).run();
  await db.prepare('DELETE FROM asks WHERE person = ?').bind(person).run();
}
/** What is not shared in any circle any more is deleted, not only hidden. */
export async function tidyMore(x) {
  const { db, me } = x, may = await sharedMore(x);
  if (!may.plan) await db.prepare('DELETE FROM plans WHERE person = ?').bind(me.id).run();
  if (!may.first) await db.prepare('UPDATE days_more SET first = -1 WHERE person = ?').bind(me.id).run();
  if (!may.slots) await db.prepare('UPDATE days_more SET slots = ? WHERE person = ?').bind('', me.id).run();
}
/** What of the finer numbers of a day somebody may see: the hours of the coming days, the kept slots, when the day began. */
async function sharedMore(x) {
  const { one, db, me, today } = x;
  const on = await one(db.prepare('SELECT MAX(plan) AS p, MAX(slots) AS s FROM member_more WHERE person = ?').bind(me.id));
  const early = await one(db.prepare('SELECT 1 AS x FROM challenge_people q JOIN challenges c ON c.id = q.challenge WHERE q.person = ? AND q.ok = 1 AND c.kind = ? AND c.to_day >= ? LIMIT 1').bind(me.id, 'early', plusDays(today, -7)));
  return { plan: !!(on && on.p), slots: !!(on && on.s), first: !!(on && on.p) || !!early };
}

/** The part of the day's numbers that only some people share: when the day began, which slots were kept, the hours of the coming days, days in a row. */
export async function daysMore(x, b, list) {
  const { db, me, today, now } = x, may = await sharedMore(x);
  if (may.first || may.slots) {
    const rows = list.map(d => ({ d: d.day, f: may.first && Number.isInteger(d.first) && d.first >= 0 && d.first < 1440 ? d.first : -1, s: may.slots ? cleanSlots(d.slots) : '' }));
    await db.prepare('INSERT INTO days_more (person, day, first, slots) SELECT ?1, json_extract(j.value, ?3), json_extract(j.value, ?4), json_extract(j.value, ?5) FROM json_each(?2) j WHERE 1 ON CONFLICT(person, day) DO UPDATE SET first = excluded.first, slots = excluded.slots').bind(me.id, JSON.stringify(rows), '$.d', '$.f', '$.s').run();
  }
  if (may.plan && Array.isArray(b.plans)) {
    const rows = b.plans.slice(0, 8).filter(d => d && typeof d.day === 'string' && DAY.test(d.day) && d.day >= today && d.day <= plusDays(today, 8)).map(d => ({ d: d.day, s: cleanSpans(d.spans) }));
    await db.prepare('INSERT INTO plans (person, day, spans) SELECT ?1, json_extract(j.value, ?3), json_extract(j.value, ?4) FROM json_each(?2) j WHERE 1 ON CONFLICT(person, day) DO UPDATE SET spans = excluded.spans').bind(me.id, JSON.stringify(rows), '$.d', '$.s').run();
  }
  if (Number.isInteger(b.run)) await db.prepare('INSERT INTO people_more (person, run) VALUES (?, ?) ON CONFLICT(person) DO UPDATE SET run = excluded.run').bind(me.id, Math.min(Math.max(b.run, 0), 9999)).run();
  if (!x.sweeps) return;
  const old = plusDays(new Date(now).toISOString().slice(0, 10), -21);
  await db.prepare('DELETE FROM days_more WHERE day < ?').bind(old).run();
  await db.prepare('DELETE FROM plans WHERE day < ?').bind(plusDays(today, -1)).run();
}

// ---- lists

async function roomList(x, c, t) {
  const { all, db, me, now } = x, out = [];
  const people = await all(db.prepare('SELECT q.room, q.start, q.person, q.came, p.name FROM room_people q JOIN rooms r ON r.id = q.room JOIN people p ON p.id = q.person WHERE r.circle = ? AND q.start > ? ORDER BY q.rowid').bind(c.id, now - 2 * DAY_MS));
  for (const r of await all(db.prepare('SELECT r.id, r.by, r.name, r.start, r.every, r.study, r.rest, r.rounds, p.name AS who FROM rooms r JOIN people p ON p.id = r.by WHERE r.circle = ?').bind(c.id))) {
    if (t.gone.has(r.by)) continue;
    const at = roomTime(r, now);
    if (!r.every && now >= r.start + sessionEnd({ ...r, start: 0 })) continue;
    const next = people.filter(p => p.room === r.id && p.start === at.start && !t.gone.has(p.person));
    const last = r.every && !at.open ? people.filter(p => p.room === r.id && p.start === at.start - r.every * DAY_MS && p.came && !t.gone.has(p.person)) : [];
    out.push({ id: r.id, name: r.name, by: r.who, every: r.every, open: at.open, startIn: Math.round((at.start - now) / 1000), study: r.study, rest: r.rest, rounds: r.rounds,
      going: next.length, me: next.some(p => p.person === me.id), here: next.filter(p => p.came).length, came: last.length, names: (next.length ? next : last).slice(0, 5).map(p => ({ id: p.person, name: p.name })), mine: r.by === me.id });
  }
  return out.sort((a, b) => b.open - a.open || a.startIn - b.startIn);
}

async function noticeList(x, c, t, most) {
  const { all, db, me, today } = x, out = [];
  const list = await all(db.prepare('SELECT n.id, n.by, n.title, n.body, n.options, n.closes, n.pinned, n.created, p.name AS who, (SELECT COUNT(*) FROM notice_seen s WHERE s.notice = n.id) AS seen, (SELECT pick FROM notice_seen s WHERE s.notice = n.id AND s.person = ?2) AS mine FROM notices n JOIN people p ON p.id = n.by WHERE n.circle = ?1 ORDER BY n.pinned DESC, n.created DESC LIMIT ?3').bind(c.id, me.id, most));
  const votes = list.some(n => n.options) ? await all(db.prepare('SELECT s.notice, s.pick, COUNT(*) AS n FROM notice_seen s JOIN notices n ON n.id = s.notice WHERE n.circle = ? AND s.pick >= 0 GROUP BY s.notice, s.pick').bind(c.id)) : [];
  for (const n of list) {
    if (t.gone.has(n.by)) continue;
    const o = { id: n.id, by: n.by, who: n.who, title: n.title, body: n.body, pinned: !!n.pinned, ago: Math.round((x.now - n.created) / 1000), seen: n.seen, read: n.mine !== null, mine: n.by === me.id };
    if (n.options) Object.assign(o, { options: JSON.parse(n.options).map((s, i) => ({ text: s, n: (votes.find(v => v.notice === n.id && v.pick === i) || { n: 0 }).n })), pick: n.mine === null ? -1 : n.mine, closes: n.closes, closed: n.closes < today });
    out.push(o);
  }
  return out;
}

const taskRow = (r, me) => ({ id: r.id, text: r.text, due: r.due, who: r.who, by: r.by, done: r.done, of: r.n, mine: r.mine === null || r.mine === undefined ? -1 : r.mine, own: r.by === me });
async function taskList(x, c, t) {
  const { all, db, me, today } = x;
  return (await all(db.prepare('SELECT k.id, k.text, k.due, k.by, p.name AS who, (SELECT COUNT(*) FROM task_people q WHERE q.task = k.id) AS n, (SELECT COUNT(*) FROM task_people q WHERE q.task = k.id AND q.done = 1) AS done, (SELECT done FROM task_people q WHERE q.task = k.id AND q.person = ?2) AS mine FROM tasks k JOIN people p ON p.id = k.by WHERE k.circle = ?1 AND k.due >= ?3 ORDER BY k.due, k.created').bind(c.id, me.id, plusDays(today, -7))))
    .filter(r => !t.gone.has(r.by)).map(r => taskRow(r, me.id));
}

async function challengeList(x, c, s, t) {
  const { all, one, db, me, today } = x, out = [];
  const list = await all(db.prepare('SELECT id, circle, by, kind, goal, other, agreed, from_day, to_day FROM challenges WHERE (circle = ?1 OR other = ?1) AND to_day >= ?2 ORDER BY to_day DESC, created').bind(c.id, plusDays(today, -14)));
  if (!list.length) return out;
  const joined = await all(db.prepare('SELECT q.challenge, q.person, q.ok, p.name FROM challenge_people q JOIN challenges k ON k.id = q.challenge JOIN people p ON p.id = q.person WHERE k.circle = ? AND k.to_day >= ? ORDER BY q.rowid').bind(c.id, plusDays(today, -14)));
  const rows = await all(db.prepare('SELECT d.person, d.day, d.focus, d.study, COALESCE(e.first, -1) AS first FROM members m JOIN days d ON d.person = m.person LEFT JOIN days_more e ON e.person = d.person AND e.day = d.day WHERE m.circle = ? AND d.day >= ? AND d.day <= ?').bind(c.id, plusDays(today, -21), today));
  const at = {};
  for (const r of rows) (at[r.person] = at[r.person] || {})[r.day] = r;
  for (const r of await all(db.prepare('SELECT person, day, secs, first FROM study_days WHERE circle = ? AND day >= ?').bind(c.id, plusDays(today, -21)))) {
    const o = (at[r.person] = at[r.person] || {})[r.day] || { person: r.person, day: r.day, focus: -1, first: -1 };
    at[r.person][r.day] = { ...o, study: Math.round(r.secs / 60), first: r.first >= 0 && (o.first < 0 || r.first < o.first) ? r.first : o.first };
  }
  const may = Object.fromEntries(s.raw.map(p => [p.id, p]));
  for (const k of list) {
    const o = { id: k.id, kind: k.kind, goal: k.goal, from: k.from_day, to: k.to_day, over: k.to_day < today, own: k.by === me.id && k.circle === c.id, joined: false, asked: false };
    if (k.kind === 'circles') {
      const theirs = k.circle === c.id ? k.other : k.circle;
      const d = await one(db.prepare('SELECT id, name, owner FROM circles WHERE id = ?').bind(theirs));
      if (!d) continue;
      if (!k.agreed) { o.waiting = k.circle === c.id; o.asked = k.other === c.id; Object.assign(o, { them: d.name, a: -1, b: -1 }); out.push(o); continue; }
      const avg = (list) => { const v = list.filter(p => !p.mentor && p.score >= 0); return v.length ? Math.round(v.reduce((n, p) => n + p.score, 0) / v.length) : -1; };
      Object.assign(o, { them: d.name, a: avg(s.raw), b: avg((await board(x, d, 600e3)).people), joined: true });
      out.push(o);
      continue;
    }
    const who = joined.filter(q => q.challenge === k.id && !t.gone.has(q.person)), own = who.find(q => q.person === me.id);
    o.joined = !!own && own.ok === 1;
    o.asked = !!own && own.ok === 0;
    o.people = who.filter(q => q.ok || q.person === me.id || k.kind === 'duel').map(q => {
      const p = { id: q.person, name: q.name, me: q.person === me.id, ok: q.ok === 1, days: '', n: 0 }, got = at[q.person] || {}, m = may[q.person];
      if (k.kind === 'duel') { for (let d = k.from_day; d <= k.to_day; d = plusDays(d, 1)) if (got[d] && m && m.h) p.n += got[d].study; return p; }
      for (let d = k.from_day; d <= k.to_day; d = plusDays(d, 1)) {
        const r = got[d], good = r && (k.kind === 'early' ? r.first >= 0 && r.first < k.goal : m && m.s && r.focus >= 90);
        p.days += d > today ? '2' : good ? '1' : d === today ? '2' : '0';
        if (good) p.n++;
      }
      return p;
    });
    out.push(o);
  }
  return out;
}

/** What waits for this person in all their circles: cheers, notes, tasks, challenges, people who ask to join. */
export async function forYou(x, t) {
  const { all, db, me, today, now } = x, out = [];
  if (x.sweeps) { await db.prepare('DELETE FROM words WHERE created < ?').bind(now - 7 * DAY_MS).run(); await oldInvites(x); }
  out.push(...await invitations(x, t));
  for (const w of await all(db.prepare('SELECT w.id, w.circle, w.by, w.kind, w.text, w.day, w.created, p.name FROM words w JOIN people p ON p.id = w.by JOIN members m ON m.circle = w.circle AND m.person = w.person WHERE w.person = ? AND w.seen = 0 ORDER BY w.created DESC LIMIT 12').bind(me.id)))
    if (!t.gone.has(w.by) && now - w.created < 7 * DAY_MS) out.push({ type: 'word', id: w.id, circle: w.circle, by: w.by, name: w.name, kind: w.kind, text: w.text, day: w.day, ago: Math.round((now - w.created) / 1000) });
  for (const k of await all(db.prepare('SELECT k.id, k.circle, k.by, k.text, k.due, p.name FROM task_people q JOIN tasks k ON k.id = q.task JOIN people p ON p.id = k.by JOIN members m ON m.circle = k.circle AND m.person = q.person WHERE q.person = ? AND q.done = 0 AND k.due >= ? ORDER BY k.due LIMIT 12').bind(me.id, today)))
    if (!t.gone.has(k.by)) out.push({ type: 'task', id: k.id, circle: k.circle, by: k.by, name: k.name, text: k.text, due: k.due });
  for (const k of await all(db.prepare('SELECT k.id, k.circle, k.by, k.kind, p.name FROM challenge_people q JOIN challenges k ON k.id = q.challenge JOIN people p ON p.id = k.by JOIN members m ON m.circle = k.circle AND m.person = q.person WHERE q.person = ? AND q.ok = 0 AND k.to_day >= ? LIMIT 6').bind(me.id, today)))
    if (!t.gone.has(k.by)) out.push({ type: 'challenge', id: k.id, circle: k.circle, by: k.by, name: k.name, kind: k.kind });
  for (const n of await all(db.prepare('SELECT n.id, n.circle, n.by, n.title, p.name FROM notices n JOIN members m ON m.circle = n.circle JOIN people p ON p.id = n.by WHERE m.person = ?1 AND n.by <> ?1 AND n.created > ?2 AND NOT EXISTS (SELECT 1 FROM notice_seen s WHERE s.notice = n.id AND s.person = ?1) ORDER BY n.created DESC LIMIT 6').bind(me.id, now - 7 * DAY_MS)))
    if (!t.gone.has(n.by)) out.push({ type: 'notice', id: n.id, circle: n.circle, by: n.by, name: n.name, text: n.title });
  for (const a of await all(db.prepare('SELECT a.circle, c.name, COUNT(*) AS n FROM asks a JOIN circles c ON c.id = a.circle LEFT JOIN member_more o ON o.circle = a.circle AND o.person = ?1 WHERE c.owner = ?1 OR o.mentor = 1 GROUP BY a.circle, c.name').bind(me.id)))
    out.push({ type: 'asks', id: a.circle, circle: a.circle, by: '', name: a.name, n: a.n });
  return out;
}

/** What the front page of a circle has beside its people. */
export async function front(x, c, s, t) {
  const { all, one, db, me, today } = x, m = await extra(x, c.id), r = await role(x, c.id, me.id), owner = c.owner === me.id, boss = owner || !!r.mentor;
  const asks = boss ? (await one(db.prepare('SELECT COUNT(*) AS n FROM asks WHERE circle = ?').bind(c.id))).n : 0;
  return { ...(await hallFront(x, c, s)), mentor: !!r.mentor, boss, team: r.team, see: r.see, sharePlan: !!r.plan, shareSlots: !!r.slots, goal: m.goal, hours: s.hours, dateName: m.date_day >= today ? m.date_name : '', dateDay: m.date_day >= today ? m.date_day : '',
    ask: !!m.ask, invite: !!m.invite, until: m.until, code: boss || m.invite ? c.code : '', asks, hidden: s.hidden.study, hiddenRest: s.hidden.rest,
    teams: await all(db.prepare('SELECT id, name, mentor FROM teams WHERE circle = ? ORDER BY rowid').bind(c.id)),
    tasks: (await taskList(x, c, t)).filter(k => k.due >= today || (boss && k.done < k.of)), rooms: (await roomList(x, c, t)).slice(0, 2), notices: await noticeList(x, c, t, 3),
    cheered: (await all(db.prepare('SELECT DISTINCT person FROM words WHERE by = ? AND circle = ? AND day = ?').bind(me.id, c.id, today))).map(w => w.person) };
}

// ---- the calls

export async function more(path, b, x) {
  const { db, one, all, me, now, today, mine, json, bad, random, GONE, nameProblem } = x;

  if (path === 'seen') {   // a cheer or a note has been read
    await db.prepare('UPDATE words SET seen = 1 WHERE id = ? AND person = ?').bind(String(b.id || ''), me.id).run();
    return json({ ok: true });
  }
  if (path === 'star') {
    if (typeof b.person !== 'string' || b.person === me.id) return bad('bad request');
    if (b.on === false) await db.prepare('DELETE FROM stars WHERE person = ? AND other = ?').bind(me.id, b.person).run();
    else await db.prepare('INSERT OR IGNORE INTO stars (person, other) SELECT ?1, y.person FROM members x JOIN members y ON y.circle = x.circle WHERE x.person = ?1 AND y.person = ?2 LIMIT 1').bind(me.id, b.person).run();
    return json({ ok: true });
  }

  const c = await mine();
  if (!c) return bad(GONE, 404, { gone: true });
  const r = await role(x, c.id, me.id), owner = c.owner === me.id, boss = owner || !!r.mentor, t = await ties(x);
  const NO = 'Only a mentor or the owner can do that.';
  const member = async (id) => typeof id === 'string' && !t.gone.has(id) ? one(db.prepare('SELECT p.id, p.name, m.score AS s, m.hours AS h, m.joined, m.paused FROM members m JOIN people p ON p.id = m.person WHERE m.circle = ? AND m.person = ?').bind(c.id, id)) : null;
  const wrongText = (s) => contact(s) ? 'It cannot hold a link, an email or a phone number.' : null;

  switch (path) {
    case 'now': {   // only who is studying: asked every minute while the page is open
      const s = await seen(x, c, t, 600e3);
      await sweep(x, c, s);
      const sig = await sigOf(s);   // nothing has changed but the clock, which the phone counts itself
      if (b.sig === sig) return json({ ok: true, same: true, sig });
      return json({ ok: true, sig, hidden: s.hidden.study, hiddenRest: s.hidden.rest, people: s.people.filter(p => p.live || p.today > 0 || p.off).map(p => ({ id: p.id, live: p.live, secs: p.secs, today: p.today, room: p.room, day: p.day, off: p.off, first: p.first, clean: p.clean, place: p.place })) });
    }
    case 'person': {
      const p = await member(b.person);
      if (!p) return bad('This person is not in the circle any more.', 404);
      const s = await seen(x, c, t), o = s.people.find(q => q.id === p.id), q = await role(x, c.id, p.id), week = monday(today);
      const rows = await all(db.prepare('SELECT day, first, slots FROM days_more WHERE person = ? AND day >= ? AND day <= ?').bind(p.id, week, today));
      const f = q.plan ? rows.map(d => d.first).filter(v => v >= 0) : [];
      const todayRow = rows.find(d => d.day === today);
      const sent = await all(db.prepare('SELECT kind FROM words WHERE person = ? AND by = ? AND circle = ? AND day = ?').bind(p.id, me.id, c.id, today));
      return json({ ok: true, person: { ...o, tag: (await profileOf(x, p.id)).tag }, first: f.length ? Math.round(f.reduce((a, v) => a + v, 0) / f.length) : -1, sent: sent.map(w => w.kind), mentorMe: !!r.mentor, slots: r.mentor && q.slots && todayRow ? todayRow.slots : '', sharesSlots: !!q.slots, wake: await wakeable(x, p.id), d: await weekOf(x, c.id, o) });
    }
    case 'word': {   // a cheer from anyone; a nudge, a note or a lighter day only from a mentor
      const kind = CHEERS.includes(b.kind) || b.kind === 'together' ? b.kind : (r.mentor || (owner && b.kind === 'note')) && MENTOR_WORDS.includes(b.kind) ? b.kind : null;
      if (!kind) return bad(MENTOR_WORDS.includes(b.kind) ? NO : 'bad request', MENTOR_WORDS.includes(b.kind) ? 403 : 400);
      const text = kind === 'note' ? cleanText(b.text, 300) : kind === 'together' || kind === 'lighter' ? cleanName(b.text, 60) : '';
      if (kind === 'note' && !text) return bad('Write the note first.');
      if (text && wrongText(text)) return bad(wrongText(text));
      let to = [];
      if (r.mentor && ['behind', 'away', 'none'].includes(b.group)) to = (await board(x, c)).people.filter(p => !p.mentor && p.st === b.group).map(p => p.id);
      else if (r.mentor && typeof b.task === 'string') to = (await all(db.prepare('SELECT q.person FROM task_people q JOIN tasks k ON k.id = q.task WHERE k.id = ? AND k.circle = ? AND q.done = 0').bind(b.task, c.id))).map(p => p.person);
      else { const p = await member(b.person); if (p) to = [p.id]; }
      to = to.filter(id => id !== me.id && !t.gone.has(id));
      if (!to.length) return bad('There is nobody to send it to.');
      const n = (await one(db.prepare('SELECT COUNT(*) AS n FROM words WHERE by = ? AND created > ? AND kind NOT IN (?, ?)').bind(me.id, now - DAY_MS, 'nudge', 'note'))).n;
      if (n >= 40) return bad('That is enough for today.');
      // the same words from the same person come once a day
      await db.prepare('INSERT INTO words (id, circle, person, by, kind, text, day, created, seen) SELECT lower(hex(randomblob(8))), ?1, j.value, ?2, ?3, ?4, ?5, ?6, 0 FROM json_each(?7) j WHERE ?3 = ?8 OR NOT EXISTS (SELECT 1 FROM words w WHERE w.person = j.value AND w.by = ?2 AND w.kind = ?3 AND w.day = ?5)')
        .bind(c.id, me.id, kind, text, today, now, JSON.stringify(to), 'note').run();
      return json({ ok: true, sent: to.length });
    }
    case 'goal': {
      if (!boss) return bad(NO, 403);
      if (!Number.isInteger(b.hours) || b.hours < 0 || b.hours > 9999) return bad('bad request');
      await setMore(x, c.id, { goal: b.hours * 60 });
      return json({ ok: true });
    }
    case 'date': {
      if (!boss) return bad(NO, 403);
      const name = cleanName(b.name, 40);
      if (!name) { await setMore(x, c.id, { date_name: '', date_day: '' }); return json({ ok: true }); }
      if (wrongText(name)) return bad(wrongText(name));
      if (typeof b.on !== 'string' || !DAY.test(b.on) || !Number.isFinite(Date.parse(b.on)) || b.on < today || b.on > plusDays(today, 1100)) return bad('Choose a day from today on.');
      await setMore(x, c.id, { date_name: name, date_day: b.on });
      return json({ ok: true });
    }
    case 'see': {
      if (!['all', 'team', 'none'].includes(b.see)) return bad('bad request');
      await setRole(x, c.id, me.id, { see: b.see });
      return json({ ok: true });
    }
    case 'common': {   // the study hours of one day, of those who share them
      const day = typeof b.on === 'string' && DAY.test(b.on) && b.on >= today && b.on <= plusDays(today, 7) ? b.on : today;
      if (!r.plan) return json({ ok: true, share: false, people: [] });   // whoever wants to see the hours of others shows their own
      const list = await all(db.prepare('SELECT p.id, p.name, q.spans FROM member_more o JOIN members m ON m.circle = o.circle AND m.person = o.person JOIN people p ON p.id = o.person LEFT JOIN plans q ON q.person = o.person AND q.day = ?2 WHERE o.circle = ?1 AND o.plan = 1 AND o.mentor = 0 ORDER BY p.name').bind(c.id, day));
      const of = (await one(db.prepare('SELECT COUNT(*) AS n FROM members m LEFT JOIN member_more o ON o.circle = m.circle AND o.person = m.person WHERE m.circle = ? AND COALESCE(o.mentor, 0) = 0').bind(c.id))).n;
      return json({ ok: true, share: true, on: day, of, people: list.filter(p => !t.gone.has(p.id)).map(p => ({ id: p.id, name: p.name, me: p.id === me.id, spans: p.spans || '' })) });
    }

    // ---- rooms
    case 'rooms': return json({ ok: true, rooms: await roomList(x, c, t) });
    case 'room': {
      const name = cleanName(b.name, 40), wrong = nameProblem(b.name, name, 'the room');
      if (wrong) return bad(wrong);
      const within = (v, a, z) => Number.isInteger(v) && v >= a && v <= z;
      if (!within(b.study, 5, 180) || !within(b.rest, 0, 60) || !within(b.rounds, 1, 8) || !within(b.startIn, 0, 8 * 1440) || ![0, 1, 7].includes(b.every)) return bad('bad request');
      await db.prepare('DELETE FROM rooms WHERE circle = ? AND every = 0 AND start < ?').bind(c.id, now - 2 * DAY_MS).run();
      if ((await one(db.prepare('SELECT COUNT(*) AS n FROM rooms WHERE circle = ?').bind(c.id))).n >= MOST_ROOMS) return bad('This circle has ' + MOST_ROOMS + ' rooms. Close one first.');
      const id = random(10), start = now + b.startIn * MIN;
      await db.prepare('INSERT INTO rooms (id, circle, by, name, start, every, study, rest, rounds, created) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)').bind(id, c.id, me.id, name, start, b.every, b.study, b.rest, b.rounds, now).run();
      await db.prepare('INSERT INTO room_people (room, start, person, came) VALUES (?, ?, ?, 0)').bind(id, start, me.id).run();
      return json({ ok: true, room: id });
    }
    case 'roomoff': {
      const q = await one(db.prepare('SELECT id, by FROM rooms WHERE id = ? AND circle = ?').bind(String(b.room || ''), c.id));
      if (!q) return json({ ok: true });
      if (q.by !== me.id && !boss) return bad('Only the person who opened it, a mentor or the owner can close it.', 403);
      await db.prepare('DELETE FROM rooms WHERE id = ?').bind(q.id).run();
      await db.prepare('DELETE FROM room_people WHERE room = ?').bind(q.id).run();
      await db.prepare('DELETE FROM together WHERE circle = ?').bind(q.id).run();
      return json({ ok: true });
    }
    case 'roomgo': {   // "I am coming", or coming in when it is open
      const q = await one(db.prepare('SELECT id, start, every, study, rest, rounds FROM rooms WHERE id = ? AND circle = ?').bind(String(b.room || ''), c.id));
      const at = q && roomTime(q, now);
      if (!q || (!q.every && now >= sessionEnd(q))) return bad('This room is closed.');
      if (b.on === false) { await db.prepare('DELETE FROM room_people WHERE room = ? AND start = ? AND person = ? AND came = 0').bind(q.id, at.start, me.id).run(); return json({ ok: true }); }
      await db.prepare('INSERT INTO room_people (room, start, person, came) VALUES (?1, ?2, ?3, ?4) ON CONFLICT(room, start, person) DO UPDATE SET came = MAX(came, excluded.came)').bind(q.id, at.start, me.id, at.open ? 1 : 0).run();
      if (at.open) await db.prepare('INSERT INTO together (circle, person, start, study, rest, rounds) VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT(circle) DO UPDATE SET start = excluded.start, study = excluded.study, rest = excluded.rest, rounds = excluded.rounds').bind(q.id, me.id, at.start, q.study, q.rest, q.rounds).run();
      await db.prepare('DELETE FROM room_people WHERE start < ?').bind(now - 9 * DAY_MS).run();
      return json({ ok: true, open: at.open, startIn: Math.round((at.start - now) / 1000) });
    }

    // ---- notices and votes
    case 'notices': return json({ ok: true, boss, of: (await one(db.prepare('SELECT COUNT(*) AS n FROM members WHERE circle = ?').bind(c.id))).n, notices: await noticeList(x, c, t, MOST_NOTICES) });
    case 'notice': {
      if (!boss) return bad(NO, 403);
      const title = cleanName(b.title, 90), body = cleanText(b.body, 600);
      if (!title) return bad('Write the notice first.');
      if (wrongText(title) || (body && wrongText(body))) return bad(wrongText(title) || wrongText(body));
      const options = Array.isArray(b.options) ? b.options.map(o => cleanName(o, 40)).filter(Boolean).slice(0, 6) : [];
      if (options.length === 1) return bad('A vote needs two answers or more.');
      if (options.some(wrongText)) return bad(wrongText(options.find(wrongText)));
      await db.prepare('DELETE FROM notice_seen WHERE notice IN (SELECT id FROM notices WHERE circle = ?1 AND id NOT IN (SELECT id FROM notices WHERE circle = ?1 ORDER BY created DESC LIMIT ?2))').bind(c.id, MOST_NOTICES - 1).run();
      await db.prepare('DELETE FROM notices WHERE circle = ?1 AND id NOT IN (SELECT id FROM notices WHERE circle = ?1 ORDER BY created DESC LIMIT ?2)').bind(c.id, MOST_NOTICES - 1).run();
      const id = random(8);
      await db.prepare('INSERT INTO notices (id, circle, by, title, body, options, closes, pinned, created) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)').bind(id, c.id, me.id, title, body, options.length ? JSON.stringify(options) : '', options.length ? plusDays(today, Number.isInteger(b.days) ? Math.min(Math.max(b.days, 0), 30) : 1) : '', b.pinned === true ? 1 : 0, now).run();
      await db.prepare('INSERT INTO notice_seen (notice, person, pick) VALUES (?, ?, -1)').bind(id, me.id).run();
      return json({ ok: true, id });
    }
    case 'read': {   // read, and voted when a pick comes with it
      const n = await one(db.prepare('SELECT id, options, closes FROM notices WHERE id = ? AND circle = ?').bind(String(b.id || ''), c.id));
      if (!n) return json({ ok: true });
      let pick = -1;
      if (Number.isInteger(b.pick) && n.options) {
        if (n.closes < today) return bad('This vote is closed.');
        if (b.pick < 0 || b.pick >= JSON.parse(n.options).length) return bad('bad request');
        pick = b.pick;
      }
      await db.prepare('INSERT INTO notice_seen (notice, person, pick) VALUES (?, ?, ?) ON CONFLICT(notice, person) DO UPDATE SET pick = CASE WHEN excluded.pick >= 0 THEN excluded.pick ELSE pick END').bind(n.id, me.id, pick).run();
      return json({ ok: true });
    }
    case 'noticeoff': {
      const n = await one(db.prepare('SELECT id, by FROM notices WHERE id = ? AND circle = ?').bind(String(b.id || ''), c.id));
      if (!n) return json({ ok: true });
      if (n.by !== me.id && !owner) return bad(NO, 403);
      if (typeof b.pinned === 'boolean') { await db.prepare('UPDATE notices SET pinned = ? WHERE id = ?').bind(b.pinned ? 1 : 0, n.id).run(); return json({ ok: true }); }
      await db.prepare('DELETE FROM notices WHERE id = ?').bind(n.id).run();
      await db.prepare('DELETE FROM notice_seen WHERE notice = ?').bind(n.id).run();
      return json({ ok: true });
    }

    // ---- tasks
    case 'tasks': return json({ ok: true, boss, tasks: await taskList(x, c, t) });
    case 'task': {
      if (!r.mentor) return bad(NO, 403);
      const text = cleanName(b.text, 120);
      if (!text) return bad('Write the task first.');
      if (wrongText(text)) return bad(wrongText(text));
      const due = typeof b.due === 'string' && DAY.test(b.due) && Number.isFinite(Date.parse(b.due)) && b.due >= today && b.due <= plusDays(today, 366) ? b.due : null;
      if (!due) return bad('Choose a day from today on.');
      if ((await one(db.prepare('SELECT COUNT(*) AS n FROM tasks WHERE circle = ? AND due >= ?').bind(c.id, today))).n >= MOST_TASKS) return bad('There are too many open tasks. Take one back first.');
      const who = (await board(x, c)).people.filter(p => !p.mentor && !t.gone.has(p.id));
      const to = b.group === 'behind' ? who.filter(p => ['behind', 'away', 'none'].includes(p.st)) : b.group === 'people' ? who.filter(p => Array.isArray(b.people) && b.people.includes(p.id)) : who;
      if (!to.length) return bad('There is nobody to send it to.');
      const id = random(8);
      await db.prepare('INSERT INTO tasks (id, circle, by, text, due, created) VALUES (?, ?, ?, ?, ?, ?)').bind(id, c.id, me.id, text, due, now).run();
      await db.prepare('INSERT INTO task_people (task, person, done) SELECT ?1, j.value, 0 FROM json_each(?2) j').bind(id, JSON.stringify(to.map(p => p.id))).run();
      await db.prepare('DELETE FROM task_people WHERE task IN (SELECT id FROM tasks WHERE due < ?)').bind(plusDays(today, -30)).run();
      await db.prepare('DELETE FROM tasks WHERE due < ?').bind(plusDays(today, -30)).run();
      return json({ ok: true, id, sent: to.length });
    }
    case 'taskdone': {
      await db.prepare('UPDATE task_people SET done = ? WHERE task = ? AND person = ? AND task IN (SELECT id FROM tasks WHERE circle = ?)').bind(b.on === false ? 0 : 1, String(b.id || ''), me.id, c.id).run();
      return json({ ok: true });
    }
    case 'taskoff': {
      const k = await one(db.prepare('SELECT id, by FROM tasks WHERE id = ? AND circle = ?').bind(String(b.id || ''), c.id));
      if (!k) return json({ ok: true });
      if (k.by !== me.id && !owner) return bad(NO, 403);
      await db.prepare('DELETE FROM tasks WHERE id = ?').bind(k.id).run();
      await db.prepare('DELETE FROM task_people WHERE task = ?').bind(k.id).run();
      return json({ ok: true });
    }

    // ---- challenges
    case 'challenges': return json({ ok: true, boss, challenges: await challengeList(x, c, await seen(x, c, t), t) });
    case 'challenge': {
      const kind = ['early', 'focus', 'duel', 'circles'].includes(b.kind) ? b.kind : null, id = random(8), sunday = plusDays(monday(today), 6);
      if (!kind) return bad('bad request');
      if ((await one(db.prepare('SELECT COUNT(*) AS n FROM challenges WHERE circle = ? AND to_day >= ?').bind(c.id, today))).n >= 12) return bad('This circle has many challenges already. Finish one first.');
      let goal = 0, other = '', agreed = 1, to = plusDays(today, 6), person = null;
      if (kind === 'early') { if (!Number.isInteger(b.goal) || b.goal < 180 || b.goal > 660) return bad('bad request'); goal = b.goal; }
      if (kind === 'duel') {
        to = sunday;
        person = await member(b.person);
        if (!person || person.id === me.id) return bad('This person is not in the circle any more.');
        if (!c.h || !person.h) return bad('Both of you have to share study hours for this.');
      }
      if (kind === 'circles') {
        if (!boss) return bad(NO, 403);
        to = sunday; agreed = 0;
        const code = typeof b.code === 'string' ? b.code.toUpperCase().replace(/[^A-Z0-9]/g, '') : '';
        const d = code.length === 8 ? await one(db.prepare('SELECT id, owner FROM circles WHERE code = ?').bind(code)) : null;
        if (!d || d.id === c.id || t.gone.has(d.owner)) return bad('No circle has this code. Check it and try again.');
        other = d.id;
      }
      await db.prepare('INSERT INTO challenges (id, circle, by, kind, goal, other, agreed, from_day, to_day, created) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)').bind(id, c.id, me.id, kind, goal, other, agreed, kind === 'duel' ? monday(today) : today, to, now).run();
      if (kind !== 'circles' && !r.mentor) await db.prepare('INSERT INTO challenge_people (challenge, person, ok) VALUES (?, ?, 1)').bind(id, me.id).run();
      if (person) await db.prepare('INSERT INTO challenge_people (challenge, person, ok) VALUES (?, ?, 0)').bind(id, person.id).run();
      return json({ ok: true, id });
    }
    case 'challengejoin': {   // on: true joins or agrees, false leaves, says no, or ends one's own
      const k = await one(db.prepare('SELECT id, circle, by, kind, other FROM challenges WHERE id = ?1 AND (circle = ?2 OR other = ?2)').bind(String(b.id || ''), c.id));
      if (!k) return bad('This challenge is over.');
      if (k.kind === 'circles') {
        if (!boss) return bad(NO, 403);
        if (b.on === false) await db.prepare('DELETE FROM challenges WHERE id = ?').bind(k.id).run();
        else if (k.other === c.id) await db.prepare('UPDATE challenges SET agreed = 1 WHERE id = ?').bind(k.id).run();
        return json({ ok: true });
      }
      if (b.on === false) {
        await db.prepare('DELETE FROM challenge_people WHERE challenge = ? AND person = ?').bind(k.id, me.id).run();
        const left = (await one(db.prepare('SELECT COUNT(*) AS n FROM challenge_people WHERE challenge = ?').bind(k.id))).n;
        if (k.kind === 'duel' || !left) { await db.prepare('DELETE FROM challenge_people WHERE challenge = ?').bind(k.id).run(); await db.prepare('DELETE FROM challenges WHERE id = ?').bind(k.id).run(); }
      } else if (k.kind === 'duel') await db.prepare('UPDATE challenge_people SET ok = 1 WHERE challenge = ? AND person = ?').bind(k.id, me.id).run();
      else if (r.mentor) return bad('A mentor is in no ranking.');
      else await db.prepare('INSERT INTO challenge_people (challenge, person, ok) VALUES (?, ?, 1) ON CONFLICT(challenge, person) DO UPDATE SET ok = 1').bind(k.id, me.id).run();
      return json({ ok: true });
    }

    // ---- the week that is over
    case 'result': {
      const from = plusDays(monday(today), -7), to = plusDays(from, 6), before = plusDays(from, -7), m = await extra(x, c.id);
      const people = await all(db.prepare('SELECT p.id, p.name, m.score AS s, m.hours AS h, m.paused, m.joined, COALESCE(o.mentor, 0) AS mentor, COALESCE(o.plan, 0) AS pl, COALESCE(r.run, 0) AS run FROM members m JOIN people p ON p.id = m.person LEFT JOIN member_more o ON o.circle = m.circle AND o.person = m.person LEFT JOIN people_more r ON r.person = m.person WHERE m.circle = ?').bind(c.id));
      const rows = await all(db.prepare('SELECT d.person, d.day, d.score, d.plan, d.focus, d.study, COALESCE(e.first, -1) AS first FROM members m JOIN days d ON d.person = m.person LEFT JOIN days_more e ON e.person = d.person AND e.day = d.day WHERE m.circle = ? AND d.day >= ? AND d.day <= ?').bind(c.id, before, to));
      const by = {};
      for (const d of rows) (by[d.person] = by[d.person] || {})[d.day] = d;
      let study = 0;
      const out = people.filter(p => !p.mentor && !t.gone.has(p.id) && p.joined <= to).map(p => {
        const got = by[p.id] || {}, off = days(p.paused), w = standing(got, p.joined > from ? p.joined : from, to, off);
        const l = p.joined <= before ? standing(got, before, plusDays(from, -1), off) : { score: -1 };
        const starts = p.pl ? Object.values(got).filter(d => d.day >= from && d.first >= 0).map(d => d.first) : [];
        if (p.h) study += w.study;
        return { id: p.id, name: p.name, me: p.id === me.id, score: p.s ? w.score : -1, study: p.h ? w.study : -1, up: p.s && l.score >= 0 && w.score >= 0 ? w.score - l.score : 0, run: p.s ? p.run : 0, first: starts.length >= 4 ? Math.round(starts.reduce((a, v) => a + v, 0) / starts.length) : -1 };
      });
      rank(out);
      const best = (f, least) => out.filter(p => f(p) >= least).sort((a, q) => f(q) - f(a))[0] || null;
      const who = (p, v) => p ? { id: p.id, name: p.name, me: p.me, v } : null;
      const up = best(p => p.up, 3), run = best(p => p.run, 3), first = out.filter(p => p.first >= 0).sort((a, q) => a.first - q.first)[0] || null, own = out.find(p => p.me);
      return json({ ok: true, from, to, of: out.length, rank: own ? own.rank : 0, score: own ? own.score : -1, study: own ? own.study : -1, total: study, goal: m.goal, boss, up: who(up, up && up.up), run: who(run, run && run.run), first: who(first, first && first.first), any: out.some(p => p.score >= 0) || study > 0 });
    }

    // ---- what a mentor sees and sets
    case 'mentor': {
      if (!r.mentor) return bad(NO, 403);
      const s = await seen(x, c, t), list = s.raw.filter(p => !p.mentor && !t.gone.has(p.id)), need = [];
      const kept = Object.fromEntries((await all(db.prepare('SELECT e.person, e.slots FROM member_more o JOIN days_more e ON e.person = o.person AND e.day = ? WHERE o.circle = ? AND o.slots = 1').bind(today, c.id))).map(d => [d.person, d.slots]));
      for (const p of list) {
        const w = p.w.filter(v => v >= 0), missed = (kept[p.id] || '').split(',').filter(v => v.endsWith(':0')).length;
        if (p.st === 'away') need.push({ id: p.id, name: p.name, why: 'away', a: p.last ? Math.round((Date.parse(today) - Date.parse(p.last)) / DAY_MS) : 14, b: 0, by: 100 });
        else if (w.length >= 3 && w[0] - w[w.length - 1] >= 15) need.push({ id: p.id, name: p.name, why: 'fell', a: w[0], b: w[w.length - 1], by: w[0] - w[w.length - 1] });
        else if (missed >= 3) need.push({ id: p.id, name: p.name, why: 'missed', a: missed, b: 0, by: missed * 5 });
      }
      need.sort((a, q) => q.by - a.by);
      const nudged = await all(db.prepare('SELECT person FROM words WHERE by = ? AND circle = ? AND day = ? AND kind = ?').bind(me.id, c.id, today, 'nudge'));
      return json({ ok: true, people: list.map(p => ({ id: p.id, name: p.name, team: p.team, st: p.st, score: p.score, study: p.study, up: p.up, w: p.w })), need: need.slice(0, 30), nudged: nudged.map(w => w.person), tasks: await taskList(x, c, t),
        mentors: s.people.filter(p => p.mentor).map(p => ({ id: p.id, name: p.name, me: p.me })), teams: await all(db.prepare('SELECT id, name, mentor FROM teams WHERE circle = ? ORDER BY rowid').bind(c.id)) });
    }
    case 'teams': {   // mix everyone into equal teams, or give a team up; name one; move a person
      if (!boss) return bad(NO, 403);
      if (typeof b.team === 'string' && typeof b.person === 'string') {
        if (b.team && !(await one(db.prepare('SELECT 1 AS x FROM teams WHERE circle = ? AND id = ?').bind(c.id, b.team)))) return bad('bad request');
        if (!(await member(b.person))) return bad('This person is not in the circle any more.');
        await setRole(x, c.id, b.person, { team: b.team });
        return json({ ok: true });
      }
      if (typeof b.team === 'string' && b.name !== undefined) {
        const name = cleanName(b.name, 24), wrong = nameProblem(b.name, name, 'the team');
        if (wrong) return bad(wrong);
        await db.prepare('UPDATE teams SET name = ? WHERE circle = ? AND id = ?').bind(name, c.id, b.team).run();
        return json({ ok: true });
      }
      if (typeof b.team === 'string' && typeof b.mentor === 'string') {
        if (b.mentor && !(await role(x, c.id, b.mentor)).mentor) return bad('bad request');
        await db.prepare('UPDATE teams SET mentor = ? WHERE circle = ? AND id = ?').bind(b.mentor, c.id, b.team).run();
        return json({ ok: true });
      }
      const people = (await board(x, c)).people.filter(p => !p.mentor);
      await db.prepare('UPDATE member_more SET team = ? WHERE circle = ?').bind('', c.id).run();
      const size = b.off === true ? 0 : Number.isInteger(b.size) ? Math.min(Math.max(b.size, 2), 25) : TEAM_SIZE;
      const got = size ? mix(people, size) : { n: 0, out: [] };
      if (size && (got.n < 2 || got.n > TEAM_NAMES.length)) return bad(got.n < 2 ? 'There are too few people for teams.' : 'Choose bigger teams.');
      await db.prepare('DELETE FROM teams WHERE circle = ? AND CAST(id AS INTEGER) >= ?').bind(c.id, got.n).run();
      await db.prepare('INSERT OR IGNORE INTO teams (circle, id, name, mentor) SELECT ?1, CAST(j.key AS TEXT), j.value, ?3 FROM json_each(?2) j').bind(c.id, JSON.stringify(TEAM_NAMES.slice(0, got.n)), '').run();
      await db.prepare('INSERT INTO member_more (circle, person, mentor, team, see, plan, slots) SELECT ?1, json_extract(j.value, ?3), 0, json_extract(j.value, ?4), ?5, 0, 0 FROM json_each(?2) j WHERE 1 ON CONFLICT(circle, person) DO UPDATE SET team = excluded.team').bind(c.id, JSON.stringify(got.out), '$.person', '$.team', 'all').run();
      await stale(db, c.id);
      return json({ ok: true, n: got.n });
    }
    case 'mentorset': {
      if (!owner) return bad('Only the owner of the circle can do that.', 403);
      const p = await member(b.person);
      if (!p) return bad('This person is not in the circle any more.');
      await setRole(x, c.id, p.id, { mentor: b.on === false ? 0 : 1, team: '' });
      if (b.on === false) await db.prepare('UPDATE teams SET mentor = ? WHERE circle = ? AND mentor = ?').bind('', c.id, p.id).run();
      return json({ ok: true });
    }

    // ---- who can join
    case 'asks': {
      if (!boss) return bad(NO, 403);
      return json({ ok: true, asks: (await all(db.prepare('SELECT p.id, p.name, a.created, f.tag, f.face, f.tint FROM asks a JOIN people p ON p.id = a.person LEFT JOIN profiles f ON f.person = a.person WHERE a.circle = ? ORDER BY a.created').bind(c.id))).map(a => ({ id: a.id, name: a.name, tag: a.tag || '', face: a.face || '', tint: a.tint === null ? -1 : a.tint, ago: Math.round((now - a.created) / 1000) })) });
    }
    case 'answer': {
      if (!boss) return bad(NO, 403);
      const a = await one(db.prepare('SELECT person, score, hours FROM asks WHERE circle = ? AND person = ?').bind(c.id, String(b.person || '')));
      if (!a) return json({ ok: true });
      if (b.yes === true) {
        const q = await db.prepare('INSERT OR IGNORE INTO members (circle, person, joined, score, hours, paused) SELECT ?1, ?2, ?3, ?4, ?5, ?6 WHERE (SELECT COUNT(*) FROM members WHERE circle = ?1) < ?7').bind(c.id, a.person, today, a.score & 1, a.hours, '', c.size).run();
        if (!q.meta || !q.meta.changes) return bad('This circle is full.');
        if (a.score & 2) await db.prepare('INSERT OR IGNORE INTO live_share (circle, person) VALUES (?, ?)').bind(c.id, a.person).run();
        await stale(db, c.id);
      }
      await db.prepare('DELETE FROM asks WHERE circle = ? AND person = ?').bind(c.id, a.person).run();
      return json({ ok: true });
    }
    case 'rules': {
      if (!owner) return bad('Only the owner of the circle can do that.', 403);
      const o = {};
      if (typeof b.ask === 'boolean') o.ask = b.ask ? 1 : 0;
      if (typeof b.invite === 'boolean') o.invite = b.invite ? 1 : 0;
      if (Object.keys(o).length) await setMore(x, c.id, o);
      if (o.ask !== undefined) await askChanged(x, c.id, !!o.ask);
      if (Number.isInteger(b.size)) {
        const n = (await one(db.prepare('SELECT COUNT(*) AS n FROM members WHERE circle = ?').bind(c.id))).n, most = b.pro === true ? x.most.pro : x.most.free;
        if (b.size > most) return bad('A circle you make holds ' + most + ' people.', 400, b.pro === true ? {} : { pro: true });
        if (b.size < n || b.size < 2) return bad('More people than that are in the circle.');
        await db.prepare('UPDATE circles SET size = ? WHERE id = ?').bind(b.size, c.id).run();
      }
      return json({ ok: true });
    }
  }
  return bad('not found', 404);
}
