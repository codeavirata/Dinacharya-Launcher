// Study halls: a group as a room in which everyone sees who studies now, ranked by the time really studied. circle.js has signed the person in; the
// rules there hold here too. The phone adds up its time by subject and sends one number for each group and day, so the server never learns what
// anybody studies. Every SQL text is a fixed string.
import { plusDays, monday, liveNow, studied, cleanName, contact } from './circle.js';
import { seen, ties, role, extra, goAway, cleanText } from './circlemore.js';

const HOUR = 3600e3, DAY = /^\d{4}-\d{2}-\d{2}$/;
export const KEEP_STUDY = 62, MOST_MISSIONS = 4, WAKE_GAP = 3 * HOUR, MOST_REPORTS = 3;
export const EXAMS = { upsc: 'UPSC civil services IAS', psc: 'State PSC RAS UPPSC BPSC MPSC', ssc: 'SSC CGL CHSL', bank: 'Banking IBPS SBI RBI', rail: 'Railway RRB', teach: 'Teaching TET CTET NET', neet: 'NEET medical', jee: 'JEE engineering', gate: 'GATE', ca: 'CA CS', law: 'Law CLAT judiciary', school: 'School boards', other: 'Other' };

// ---- rules that need no database

const RUDE = /\b(f+u+c+k\w*|shit\w*|bitch\w*|cunt\w*|porn\w*|nudes?|xxx+|rape\w*|sexy|sexting|madar ?chod\w*|bhen ?chod\w*|behen ?chod\w*|chutiy\w*|bhosd\w*|gaand\w*|randi|lund|lauda|loda)\b|चूत|मादरचोद|बहनचोद|भोसड|गांड|रंडी|लौड/iu;
export const rude = (s) => RUDE.test(s);
/** What is wrong with words that strangers can read, or null. */
export const publicWords = (s) => contact(s) ? 'It cannot hold a link, an email or a phone number.' : rude(s) ? 'Please choose other words. Everyone can read this.' : null;

const num = (v, a, z) => Number.isInteger(v) && v >= a && v <= z;

/** The first and the last day of a span around a day. */
export function span(kind, day) {
  if (kind === 'week') { const m = monday(day); return [m, plusDays(m, 6)]; }
  if (kind === 'month') { const a = day.slice(0, 8) + '01'; return [a, plusDays(plusDays(a, 31).slice(0, 8) + '01', -1)]; }
  return [day, day];
}

/** Places by time, the most first; the same time is the same place. */
export function rankTime(list) {
  list.sort((a, b) => b.secs - a.secs || (b.me ? 1 : 0) - (a.me ? 1 : 0) || a.name.localeCompare(b.name));
  let place = 0;
  list.forEach((p, i) => { p.place = i > 0 && list[i - 1].secs === p.secs ? place : (place = i + 1); });
  return list;
}

/** Seconds of the stretch a person studies now, or studied last without the phone having counted it yet. */
export function stretch(l, now) {
  if (!l) return 0;
  const end = Math.min(now, l.until);
  if (l.state === 'together' && l.start) return studied(l, l.since, end) * 60;
  return l.state === 'study' || l.state === 'together' ? Math.max(0, Math.floor((end - l.since) / 1000)) : 0;
}

export const clean = (secs, away) => away < 0 || secs <= 0 ? -1 : Math.max(0, Math.min(100, Math.round(100 - away * 100 / secs)));

/** One of 100: how many of the others have less. */
export function better(all, mine) {
  const less = all.filter(v => v < mine).length;
  return all.length ? Math.round(less * 100 / all.length) : 0;
}

/** People in each hour (0 to 12 and more), and the hour that is mine. */
export function hours(all, mine, most) {
  const bins = Array(12).fill(0), at = (v) => Math.min(11, Math.floor(v * 12 / most));
  for (const v of all) bins[at(v)]++;
  return { bins, at: at(mine) };
}

// ---- the time

export const MOST_DAY = 18 * 3600;              // nobody studies longer than this in a day
const GRACE = 15 * 60;                          // clocks are not exactly alike, and a message can be late

/**
 * What can be true of the time a phone tells. All days together cannot grow by more than the time that has passed; what passed without being told as
 * study is kept (at most a day of it), because a stretch is told only when it ends. Today cannot hold more than has passed since its study day began
 * at four in the morning. days: [{ day, all }], was: { at, bank, days } or null, start: when today's study day can have begun at the earliest. Gives
 * { fact: { day: seconds }, bank }. Time is never taken away here: a new phone that knows nothing yet does not empty the days another phone told.
 */
export function believe(days, was, sday, start, now) {
  const out = {}, before = was ? was.days : {};
  const today = Math.max(0, Math.floor((now - start) / 1000)) + GRACE;
  let left = was ? was.bank + Math.max(0, Math.floor((now - was.at) / 1000)) : Infinity;
  for (const d of [...days].sort((a, b) => a.day < b.day ? -1 : 1)) {
    const had = before[d.day] || 0;
    let v = Math.min(d.all, MOST_DAY);
    if (d.day === sday) v = Math.min(v, today);
    const more = Math.min(Math.max(0, v - had), left);
    left -= more;
    out[d.day] = had + more;
  }
  return { fact: out, bank: Math.min(86400, was ? left : Math.max(GRACE, today - (out[sday] || 0))) };
}
/** The earliest moment at which four in the morning of a study day can have been: by the phone's distance from UTC, or for the first place on earth. */
export const dayStart = (sday, tz) => Date.parse(sday + 'T04:00:00Z') - (tz === null || tz === undefined ? 840 : tz) * 60e3;

/** The circles of this person and what is shared there, asked once in a call. */
export async function myGroups(x) {
  return x.groups = x.groups || await x.all(x.db.prepare('SELECT m.circle, m.joined, m.score, m.hours, m.paused, (SELECT 1 FROM live_share s WHERE s.circle = m.circle AND s.person = m.person) AS live FROM members m WHERE m.person = ?').bind(x.me.id));
}
/** The numbers of the small circles are worked out again after a change; a big circle is counted once a minute. Once in a call. */
export async function smallStale(x) {
  if (x.staled) return;
  x.staled = true;
  await x.db.prepare('DELETE FROM boards WHERE n <= 20 AND circle IN (SELECT circle FROM members WHERE person = ?)').bind(x.me.id).run();
}

/**
 * Keeps what a phone counted. study: { days: [{ day, all, first, away, in: { circle: secs } }], hush: [circle] }. A group that is not in "in" counts
 * all of it. Only the days since the person came into the group, only while study hours are shared there, and not a paused day.
 */
export async function saveStudy(x, study) {
  const { db, all, one, me, sday, now } = x;
  if (!study || typeof study !== 'object') return;
  const mine = await myGroups(x);
  const good = (Array.isArray(study.days) ? study.days.slice(0, 12) : []).filter(d => d && typeof d.day === 'string' && DAY.test(d.day) && Number.isFinite(Date.parse(d.day)) && d.day <= sday && d.day >= plusDays(sday, -12) && num(d.all, 0, 86400));
  const told = good.length ? await one(db.prepare('SELECT at, bank, days FROM study_seen WHERE person = ?').bind(me.id)) : null;
  const was = told ? { at: told.at, bank: told.bank, days: JSON.parse(told.days) } : null, { fact, bank } = believe(good, was, sday, dayStart(sday, x.tz), now);
  for (const d of good) { d.short = d.all < fact[d.day] && fact[d.day] <= (was ? was.days[d.day] || 0 : 0); d.all = fact[d.day]; }   // short: another phone of this person knows more
  if (good.length) {
    const keep = { ...(was ? was.days : {}), ...fact };
    for (const d of Object.keys(keep)) if (d < plusDays(sday, -13)) delete keep[d];
    await db.prepare('INSERT INTO study_seen (person, at, bank, days) VALUES (?, ?, ?, ?) ON CONFLICT(person) DO UPDATE SET at = excluded.at, bank = excluded.bank, days = excluded.days').bind(me.id, now, bank, JSON.stringify(keep)).run();
  }
  const rows = [];
  for (const m of mine) {
    if (!m.hours) continue;
    for (const d of good) {
      if (d.day < m.joined || String(m.paused).split(',').includes(d.day)) continue;
      if (d.short) continue;   // what is there stays
      const v = d.in && typeof d.in === 'object' && num(d.in[m.circle], 0, 86400) ? Math.min(d.in[m.circle], d.all) : d.all;
      rows.push({ c: m.circle, d: d.day, s: v, f: m.live && num(d.first, 0, 1679) ? d.first : -1, a: num(d.away, 0, 86400) ? Math.min(d.away, v) : -1 });
    }
  }
  if (rows.length) await db.prepare('INSERT INTO study_days (circle, person, day, secs, first, away) SELECT json_extract(j.value, ?3), ?1, json_extract(j.value, ?4), json_extract(j.value, ?5), json_extract(j.value, ?6), json_extract(j.value, ?7) FROM json_each(?2) j WHERE 1 ON CONFLICT(circle, person, day) DO UPDATE SET secs = excluded.secs, first = excluded.first, away = excluded.away')
    .bind(me.id, JSON.stringify(rows), '$.c', '$.d', '$.s', '$.f', '$.a').run();
  if (rows.length) await smallStale(x);
  if (Array.isArray(study.hush)) {
    await db.prepare('DELETE FROM hushed WHERE person = ?').bind(me.id).run();
    const off = mine.map(m => m.circle).filter(c => study.hush.includes(c));
    if (off.length) await db.prepare('INSERT OR IGNORE INTO hushed (circle, person) SELECT j.value, ?2 FROM json_each(?1) j').bind(JSON.stringify(off), me.id).run();
  }
  if (good.length && await one(db.prepare('SELECT 1 AS x FROM exam_people WHERE person = ?').bind(me.id)))
    await db.prepare('INSERT INTO exam_days (person, day, secs) SELECT ?1, json_extract(j.value, ?3), json_extract(j.value, ?4) FROM json_each(?2) j WHERE 1 ON CONFLICT(person, day) DO UPDATE SET secs = excluded.secs')
      .bind(me.id, JSON.stringify(good.map(d => ({ d: d.day, s: Math.min(d.all, MOST_DAY) }))), '$.d', '$.s').run();
  if (!x.sweeps) return;
  const old = plusDays(new Date(x.now).toISOString().slice(0, 10), -KEEP_STUDY);
  await db.prepare('DELETE FROM study_days WHERE day < ?').bind(old).run();
  await db.prepare('DELETE FROM exam_days WHERE day < ?').bind(old).run();
  await db.prepare('DELETE FROM mission_done WHERE day < ?').bind(plusDays(x.today, -8)).run();
}

/** Today's time of everyone in the circles of this person, asked once for the list of all circles. */
export async function aheadStudy(x) {
  const { db, all, me, sday } = x;
  x.study = {}; x.hush = {};
  for (const r of await all(db.prepare('SELECT s.circle, s.person, s.secs, s.first, s.away FROM members m JOIN study_days s ON s.circle = m.circle WHERE m.person = ? AND s.day = ?').bind(me.id, sday))) (x.study[r.circle] = x.study[r.circle] || {})[r.person] = r;
  for (const r of await all(db.prepare('SELECT h.circle, h.person FROM members m JOIN hushed h ON h.circle = m.circle WHERE m.person = ?').bind(me.id))) (x.hush[r.circle] = x.hush[r.circle] || {})[r.person] = 1;
}
export async function todayStudy(x, id) {
  if (x.study) return { rows: x.study[id] || {}, hush: x.hush[id] || {} };
  const { db, all, sday } = x, rows = {}, hush = {};
  for (const r of await all(db.prepare('SELECT person, secs, first, away FROM study_days WHERE circle = ? AND day = ?').bind(id, sday))) rows[r.person] = r;
  for (const r of await all(db.prepare('SELECT person FROM hushed WHERE circle = ?').bind(id))) hush[r.person] = 1;
  return { rows, hush };
}

/** The days of a circle between two days (today is not among them: it is in seen()). A day a phone of an older version sent counts as it was. */
async function past(x, id, from, to) {
  const { db, all } = x, out = {}, put = (p, d, o) => { (out[p] = out[p] || {})[d] = o; };
  for (const r of await all(db.prepare('SELECT person, day, secs, first, away FROM study_days WHERE circle = ? AND day >= ? AND day <= ? AND day < ?').bind(id, from, to, x.sday))) put(r.person, r.day, r);
  for (const r of await all(db.prepare('SELECT d.person, d.day, d.study, m.paused FROM members m JOIN days d ON d.person = m.person WHERE m.circle = ? AND m.hours = 1 AND d.day >= m.joined AND d.day >= ? AND d.day <= ? AND d.day < ? AND d.study > 0').bind(id, from, to, x.sday)))
    if (!(out[r.person] || {})[r.day] && !String(r.paused).split(',').includes(r.day)) put(r.person, r.day, { secs: r.study * 60, first: -1, away: -1 });
  return out;
}

/** The seconds of the days of this week of one person, -1 for days to come. */
export async function weekOf(x, id, p) {
  const from = monday(x.sday), got = (await past(x, id, from, plusDays(from, 6)))[p.id] || {}, out = [];
  for (let i = 0; i < 7; i++) { const d = plusDays(from, i); out.push(d > x.sday ? -1 : d === x.sday ? Math.max(0, p.day) : got[d] ? got[d].secs : 0); }
  return out;
}

// ---- what a group is about

const NONE = { exam: '', goal: 0, open: 0, about: '', lang: '', idle: 0, swept: 0 };
export async function hallOf(x, id) { return (await x.one(x.db.prepare('SELECT exam, goal, open, about, lang, idle, swept FROM halls WHERE circle = ?').bind(id))) || { ...NONE }; }
async function setHall(x, id, o) {
  const h = { ...(await hallOf(x, id)), ...o };
  await x.db.prepare('INSERT INTO halls (circle, exam, goal, open, about, lang, idle, swept) VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(circle) DO UPDATE SET exam = excluded.exam, goal = excluded.goal, open = excluded.open, about = excluded.about, lang = excluded.lang, idle = excluded.idle, swept = excluded.swept').bind(id, h.exam, h.goal, h.open, h.about, h.lang, h.idle, h.swept).run();
}

/** Reads the settings of a hall out of a call: { o } or { wrong }. {@code name} is the name of the group, which strangers read once it can be found. */
export function readHall(b, name, was = NONE) {
  const o = {};
  if (b.exam !== undefined) { if (b.exam !== '' && !Object.hasOwn(EXAMS, String(b.exam))) return { wrong: 'bad request' }; o.exam = b.exam; }
  if (b.goal !== undefined) { if (!num(b.goal, 0, 960)) return { wrong: 'bad request' }; o.goal = b.goal; }
  if (b.open !== undefined) { if (!num(b.open, 0, 2)) return { wrong: 'bad request' }; o.open = b.open; }
  if (b.idle !== undefined) { if (b.idle !== 0 && !num(b.idle, 3, 30)) return { wrong: 'bad request' }; o.idle = b.idle; }
  if (typeof b.lang === 'string' && /^[a-z]{2,3}$/.test(b.lang)) o.lang = b.lang;
  if (b.about !== undefined) { o.about = cleanText(b.about, 300); const w = o.about && publicWords(o.about); if (w) return { wrong: w }; }
  if ((o.open ?? was.open) > 0 && rude(name)) return { wrong: 'Please choose another name. Everyone can read it.' };
  return { o };
}

export async function begin(x, id, b, name) {
  const r = readHall(b, name);
  if (r.wrong) return r.wrong;
  if (Object.keys(r.o).some(k => k !== 'lang')) await setHall(x, id, r.o);
  return null;
}

async function missionList(x, c, h, people) {
  const { db, all, me, sday } = x, of = people.filter(p => !p.mentor), own = people.find(p => p.me) || {};
  const done = {};
  for (const d of await all(db.prepare('SELECT d.mission, d.person FROM missions m JOIN mission_done d ON d.mission = m.id AND d.day = ? WHERE m.circle = ?').bind(sday, c.id))) (done[d.mission] = done[d.mission] || new Set()).add(d.person);
  const list = (await all(db.prepare('SELECT id, kind, value, text FROM missions WHERE circle = ? ORDER BY created, rowid').bind(c.id))).map(m => ({ ...m }));
  if (h.goal > 0) list.push({ id: '', kind: 'hours', value: h.goal, text: '' });
  const order = { early: 0, hours: 1, check: 2 };
  list.sort((a, b) => order[a.kind] - order[b.kind]);
  return list.map(m => {
    const did = (p) => m.kind === 'early' ? p.first >= 0 && p.first < m.value : m.kind === 'hours' ? p.day >= m.value * 60 : !!done[m.id] && done[m.id].has(p.id);
    return { id: m.id, kind: m.kind, value: m.value, text: m.text, n: of.filter(did).length, of: of.length, mine: did(own), part: m.kind === 'hours' ? Math.min(100, Math.floor(Math.max(0, own.day || 0) * 100 / (m.value * 60))) : 0 };
  });
}

/** What the page of a group needs beside its people. */
export async function hallFront(x, c, s) {
  const h = await hallOf(x, c.id);
  return { exam: h.exam, dayGoal: h.goal, open: h.open, about: h.about, idle: h.idle, missions: await missionList(x, c, h, s.people), quiet: !!(await x.one(x.db.prepare('SELECT 1 AS x FROM quiet_people WHERE person = ?').bind(x.me.id))) };
}

/**
 * Someone who has not studied for as many days as the group allows leaves it, one day after being told. At most one person at each look, because
 * taking a person out needs many questions, and only from the lighter calls, for the same reason. The owner, mentors, whoever studies now and whoever does not share the hours stay.
 */
export async function sweep(x, c, s) {
  const { db, all, now, sday } = x, h = await hallOf(x, c.id);
  if (!h.idle || (now - h.swept < 6 * HOUR && now >= h.swept)) return;
  let more = false;
  const last = {}, since = plusDays(sday, -40);
  for (const r of await all(db.prepare('SELECT person, MAX(day) AS day FROM study_days WHERE circle = ? AND secs > 0 AND day >= ? GROUP BY person').bind(c.id, since))) last[r.person] = r.day;
  for (const r of await all(db.prepare('SELECT d.person, MAX(d.day) AS day FROM members m JOIN days d ON d.person = m.person WHERE m.circle = ? AND d.study > 0 AND d.day >= ? GROUP BY d.person').bind(c.id, since))) if (!last[r.person] || r.day > last[r.person]) last[r.person] = r.day;
  const told = Object.fromEntries((await all(db.prepare('SELECT person, day FROM idle_told WHERE circle = ?').bind(c.id))).map(t => [t.person, t.day])), warn = [], fine = [];
  for (const p of s.raw) {
    const day = last[p.id] && last[p.id] > p.joined ? last[p.id] : p.joined, live = s.people.find(q => q.id === p.id && (q.live || q.day > 0));
    if (p.id === c.owner || p.mentor || !p.h || live || day > plusDays(sday, 1 - h.idle)) { if (told[p.id]) fine.push(p.id); continue; }
    if (!told[p.id] || told[p.id] <= day) warn.push(p.id);   // told before the last study: that was another time
    else if (told[p.id] < sday && day <= plusDays(sday, -h.idle)) {
      if (more) break;
      await goAway(x, p.id, c.id);
      s.people = s.people.filter(q => q.id !== p.id);
      more = true;
    }
  }
  if (fine.length) await db.prepare('DELETE FROM idle_told WHERE circle = ? AND person IN (SELECT value FROM json_each(?))').bind(c.id, JSON.stringify(fine)).run();
  if (warn.length) {
    await db.prepare('INSERT OR REPLACE INTO idle_told (circle, person, day) SELECT ?1, j.value, ?2 FROM json_each(?3) j').bind(c.id, sday, JSON.stringify(warn)).run();
    await db.prepare('INSERT INTO words (id, circle, person, by, kind, text, day, created, seen) SELECT lower(hex(randomblob(8))), ?1, j.value, ?2, ?3, ?4, ?5, ?6, 0 FROM json_each(?7) j').bind(c.id, c.owner, 'idle', c.name, x.today, now, JSON.stringify(warn)).run();
  }
  await setHall(x, c.id, { swept: more ? 0 : now });
}

/** Everything about a person or a group here goes with them. id '' stands for all circles. */
export async function hallAway(x, person, id) {
  const { db } = x, run = (q) => q.bind(person, id).run();
  await run(db.prepare('DELETE FROM study_days WHERE person = ?1 AND (?2 = \'\' OR circle = ?2)'));
  await run(db.prepare('DELETE FROM hushed WHERE person = ?1 AND (?2 = \'\' OR circle = ?2)'));
  await run(db.prepare('DELETE FROM idle_told WHERE person = ?1 AND (?2 = \'\' OR circle = ?2)'));
  await run(db.prepare('DELETE FROM mission_done WHERE person = ?1 AND (?2 = \'\' OR mission IN (SELECT id FROM missions WHERE circle = ?2))'));
}
/** What groups with nobody left had here. Not done while the last person goes: that call asks the database enough already. */
async function hallOrphans(x) {
  const { db } = x;
  await db.prepare('DELETE FROM halls WHERE circle NOT IN (SELECT id FROM circles)').run();
  await db.prepare('DELETE FROM missions WHERE circle NOT IN (SELECT id FROM circles)').run();
}
export async function hallDisband(x, id) {
  const { db } = x;
  await db.prepare('DELETE FROM mission_done WHERE mission IN (SELECT id FROM missions WHERE circle = ?)').bind(id).run();
  await db.prepare('DELETE FROM missions WHERE circle = ?').bind(id).run();
  await db.prepare('DELETE FROM study_days WHERE circle = ?').bind(id).run();
  await db.prepare('DELETE FROM hushed WHERE circle = ?').bind(id).run();
  await db.prepare('DELETE FROM idle_told WHERE circle = ?').bind(id).run();
  await db.prepare('DELETE FROM halls WHERE circle = ?').bind(id).run();
}
export async function hallForget(x, person) {
  const { db } = x;
  await db.prepare('DELETE FROM quiet_people WHERE person = ?').bind(person).run();
  const r = await db.prepare('DELETE FROM exam_people WHERE person = ?').bind(person).run();
  if (!r.meta || !r.meta.changes) return;
  await db.prepare('DELETE FROM exam_days WHERE person = ?').bind(person).run();
  await db.prepare('DELETE FROM exam_boards WHERE made > 0').run();   // the names in them are read again
}

// ---- groups that can be found

/** A group that can be found by this person, or null: not one that was reported by several people, nor one they were taken out of or whose owner blocked them. */
export async function findable(x, id) {
  return typeof id === 'string' ? x.one(x.db.prepare('SELECT c.id, c.name, c.size, p.name AS owner, c.owner AS boss, (SELECT COUNT(*) FROM members m WHERE m.circle = c.id) AS n FROM halls h JOIN circles c ON c.id = h.circle JOIN people p ON p.id = c.owner WHERE h.circle = ?1 AND h.open > 0 AND (SELECT COUNT(DISTINCT r.by) FROM reports r WHERE r.circle = c.id AND r.person = \'\') < ?2').bind(id, MOST_REPORTS)) : null;
}

/** How many study now in some circles, and how long their people study on a day with study, of the last 7 days: { id: { live, avg } }. */
async function pulse(x, ids) {
  const { db, all, now, sday } = x, out = Object.fromEntries(ids.map(i => [i, { live: 0, avg: 0 }])), list = JSON.stringify(ids);
  for (const r of await all(db.prepare('SELECT s.circle, COUNT(*) AS n FROM live_share s JOIN live l ON l.person = s.person WHERE s.circle IN (SELECT value FROM json_each(?1)) AND l.state IN (\'study\', \'together\') AND l.until > ?2 AND NOT EXISTS (SELECT 1 FROM hushed h WHERE h.circle = s.circle AND h.person = s.person) GROUP BY s.circle').bind(list, now))) out[r.circle].live = r.n;
  for (const r of await all(db.prepare('SELECT circle, AVG(secs) AS s FROM study_days WHERE circle IN (SELECT value FROM json_each(?1)) AND day >= ?2 AND day < ?3 AND secs > 0 GROUP BY circle').bind(list, plusDays(sday, -7), sday))) out[r.circle].avg = Math.round(r.s / 60);
  return out;
}

/** What is told about a group before anyone joins it. */
export async function card(x, c) {
  const h = await hallOf(x, c.id), p = (await pulse(x, [c.id]))[c.id];
  const m = await x.all(x.db.prepare('SELECT kind, value, text FROM missions WHERE circle = ? ORDER BY created, rowid').bind(c.id));
  return { exam: h.exam, goal: h.goal, open: h.open, about: h.about, idle: h.idle, size: c.size, live: p.live, avg: p.avg, missions: m };
}

async function find(x, b) {
  const { db, all, me, json, sday } = x, q = cleanName(b.q, 40).toLowerCase(), exam = Object.hasOwn(EXAMS, String(b.exam)) ? b.exam : '';
  const rows = await all(db.prepare('SELECT c.id, c.name, c.size, h.exam, h.goal, h.open, h.about, h.lang, (SELECT COUNT(*) FROM members m WHERE m.circle = c.id) AS n, (SELECT 1 FROM members m WHERE m.circle = c.id AND m.person = ?1) AS mine FROM halls h JOIN circles c ON c.id = h.circle WHERE h.open > 0 AND (?2 = \'\' OR h.exam = ?2) AND h.goal >= ?3 AND (?4 = \'\' OR h.lang = ?4) AND NOT EXISTS (SELECT 1 FROM removed r WHERE r.circle = c.id AND r.person = ?1) AND NOT EXISTS (SELECT 1 FROM blocks k WHERE (k.person = c.owner AND k.other = ?1) OR (k.person = ?1 AND k.other = c.owner)) AND (SELECT COUNT(DISTINCT r.by) FROM reports r WHERE r.circle = c.id AND r.person = \'\') < ?5 ORDER BY c.created DESC LIMIT 300')
    .bind(me.id, exam, num(b.goal, 0, 960) ? b.goal : 0, typeof b.lang === 'string' && /^[a-z]{2,3}$/.test(b.lang) ? b.lang : '', MOST_REPORTS));
  const words = q ? q.split(' ') : [], fit = rows.filter(r => { const t = (r.name + ' ' + r.about + ' ' + (EXAMS[r.exam] || '')).toLowerCase(); return words.every(w => t.includes(w)) && (b.free !== true || r.n < r.size); });
  const p = await pulse(x, fit.map(r => r.id));
  await hallOrphans(x);
  const out = fit.map(r => ({ id: r.id, name: r.name, exam: r.exam, goal: r.goal, ask: r.open === 1, n: r.n, size: r.size, live: p[r.id].live, avg: p[r.id].avg, mine: !!r.mine }));
  out.sort((a, c) => (a.n >= a.size) - (c.n >= c.size) || c.live - a.live || c.n - a.n);
  return json({ ok: true, groups: out.slice(0, 40), more: out.length > 40 });
}

// ---- the ranking of everyone who prepares for the same exam

async function examBoard(x, exam, from, to) {
  const { db, one, all, now } = x, key = exam + '|' + from + '|' + to;
  const b = await one(db.prepare('SELECT made, data FROM exam_boards WHERE key = ?').bind(key));
  if (b && now - b.made < 300e3 && now >= b.made) return JSON.parse(b.data);
  const rows = await all(db.prepare('SELECT e.nick, e.tag, COALESCE((SELECT SUM(d.secs) FROM exam_days d WHERE d.person = e.person AND d.day >= ?2 AND d.day <= ?3), 0) AS secs, (SELECT COUNT(DISTINCT r.by) FROM reports r WHERE r.person = e.tag) AS bad FROM exam_people e WHERE e.exam = ?1 AND EXISTS (SELECT 1 FROM exam_days d WHERE d.person = e.person AND d.day >= ?4 AND d.secs > 0) ORDER BY secs DESC LIMIT 5000').bind(exam, from, to, plusDays(from, -7)));
  const got = { all: rows.map(r => r.secs), top: rows.filter(r => r.secs > 0).slice(0, 20).map(r => ({ nick: r.bad >= MOST_REPORTS ? '' : r.nick, tag: r.tag, secs: r.secs })) };
  await db.prepare('INSERT INTO exam_boards (key, made, data) VALUES (?, ?, ?) ON CONFLICT(key) DO UPDATE SET made = excluded.made, data = excluded.data').bind(key, now, JSON.stringify(got)).run();
  await db.prepare('DELETE FROM exam_boards WHERE made < ?').bind(now - 24 * HOUR).run();
  return got;
}

async function exam(x, b) {
  const { db, one, me, json, bad, sday, random, now } = x;
  if (b.off === true) {
    await db.prepare('DELETE FROM exam_people WHERE person = ?').bind(me.id).run();
    await db.prepare('DELETE FROM exam_days WHERE person = ?').bind(me.id).run();
    await db.prepare('DELETE FROM exam_boards WHERE made > 0').run();
    return json({ ok: true, on: false });
  }
  if (b.nick !== undefined) {
    const nick = cleanName(b.nick, 20);
    if (!nick) return bad('Type a nickname first.');
    const wrong = publicWords(nick);
    if (wrong) return bad(wrong);
    if (!Object.hasOwn(EXAMS, String(b.exam))) return bad('Choose your exam.');
    await db.prepare('INSERT INTO exam_people (person, exam, nick, tag) VALUES (?, ?, ?, ?) ON CONFLICT(person) DO UPDATE SET exam = excluded.exam, nick = excluded.nick').bind(me.id, b.exam, nick, random(8)).run();
    await saveStudy(x, b.study);
    await db.prepare('DELETE FROM exam_boards WHERE key LIKE ?').bind(b.exam + '|%').run();
  }
  if (typeof b.report === 'string') {
    const p = await one(db.prepare('SELECT nick FROM exam_people WHERE tag = ?').bind(b.report));
    if (p && !(await one(db.prepare('SELECT 1 AS x FROM reports WHERE person = ? AND by = ?').bind(b.report, me.id)))) await db.prepare('INSERT INTO reports (id, circle, circle_name, person, person_name, why, by, created) VALUES (?, ?, ?, ?, ?, ?, ?, ?)').bind(random(8), '', 'exam', b.report, p.nick, 'name', me.id, now).run();
    return json({ ok: true });
  }
  const own = await one(db.prepare('SELECT exam, nick, tag FROM exam_people WHERE person = ?').bind(me.id));
  const which = Object.hasOwn(EXAMS, String(b.exam)) ? b.exam : own ? own.exam : 'upsc', kind = ['day', 'week', 'month'].includes(b.span) ? b.span : 'day', [from, to] = span(kind, sday);
  const got = await examBoard(x, which, from, to), days = Math.max(1, Math.round((Date.parse(sday) - Date.parse(from)) / 86400e3) + 1), mine = num(b.secs, 0, 31 * 86400) ? b.secs : 0;
  const others = got.all.slice(), at = own && own.exam === which ? got.top.find(t => t.tag === own.tag) : null;
  if (own && own.exam === which) { const v = (await one(db.prepare('SELECT COALESCE(SUM(secs), 0) AS s FROM exam_days WHERE person = ? AND day >= ? AND day <= ?').bind(me.id, from, to))).s, i = others.indexOf(v); if (i >= 0) others.splice(i, 1); }
  return json({ ok: true, on: !!own, exam: which, mine: own ? own.exam : '', nick: own ? own.nick : '', n: got.all.length, few: got.all.length < 5, better: better(others, mine), ...hours(got.all, mine, 12 * 3600 * days), most: 12 * days,
    top: got.top.slice(0, 10).map(t => ({ nick: t.nick, secs: t.secs, tag: t.tag, me: !!at && t.tag === at.tag })) });
}

// ---- the calls

/** null when the path is not one of these. */
export async function hall(path, b, x) {
  const { db, one, all, me, now, today, sday, mine, json, bad, random, GONE } = x;
  if (path === 'study') { await saveStudy(x, b.study); return json({ ok: true }); }
  if (path === 'find') return find(x, b);
  if (path === 'exam') return exam(x, b);
  if (path === 'quiet') {
    if (b.on === true) await db.prepare('INSERT OR IGNORE INTO quiet_people (person) VALUES (?)').bind(me.id).run();
    else await db.prepare('DELETE FROM quiet_people WHERE person = ?').bind(me.id).run();
    return json({ ok: true });
  }
  if (path === 'flag') {   // a group that can be found is reported by someone who is not in it
    const c = await findable(x, b.circle);
    if (c && !(await one(db.prepare('SELECT 1 AS x FROM reports WHERE circle = ? AND person = ? AND by = ?').bind(c.id, '', me.id)))) await db.prepare('INSERT INTO reports (id, circle, circle_name, person, person_name, why, by, created) VALUES (?, ?, ?, ?, ?, ?, ?, ?)').bind(random(8), c.id, c.name, '', '', ['name', 'rude', 'fake', 'other'].includes(b.why) ? b.why : 'other', me.id, now).run();
    return json({ ok: true });
  }
  if (!['ranking', 'attendance', 'hall', 'mission', 'missionoff', 'missiondone', 'wake'].includes(path)) return null;

  const c = await mine();
  if (!c) return bad(GONE, 404, { gone: true });
  const t = await ties(x), r = await role(x, c.id, me.id), owner = c.owner === me.id, boss = owner || !!r.mentor;
  const NO = 'Only a mentor or the owner can do that.', real = (d) => typeof d === 'string' && DAY.test(d) && Number.isFinite(Date.parse(d)) && d <= sday && d >= plusDays(sday, -KEEP_STUDY) ? d : sday;

  if (path === 'ranking') {
    const kind = ['day', 'week', 'month'].includes(b.span) ? b.span : 'day', [from, to] = span(kind, real(b.at)), s = await seen(x, c, t), got = from < sday ? await past(x, c.id, from, to) : {};
    await sweep(x, c, s);
    const list = s.people.filter(p => !p.mentor).map(p => {
      let secs = 0, known = 0, away = 0, any = false;
      for (const d of Object.values(got[p.id] || {})) { secs += d.secs; if (d.away >= 0) { known += d.secs; away += d.away; any = true; } }
      if (to >= sday && p.day > 0) { secs += p.day; if (p.clean >= 0) { known += p.day; away += p.day * (100 - p.clean) / 100; any = true; } }
      return { id: p.id, name: p.name, me: p.me, live: p.live, hours: p.day >= 0, secs, clean: any ? clean(known, away) : -1 };
    });
    rankTime(list);
    return json({ ok: true, span: kind, from, to, people: list });
  }
  if (path === 'attendance') {
    const from = monday(real(b.at)), to = plusDays(from, 6), s = await seen(x, c, t), got = await past(x, c.id, from, to), h = await hallOf(x, c.id);
    await sweep(x, c, s);
    const list = s.people.filter(p => !p.mentor).map(p => {
      const d = [], f = [], raw = s.raw.find(q => q.id === p.id);
      for (let i = 0; i < 7; i++) {
        const day = plusDays(from, i), v = (got[p.id] || {})[day];
        if (day > sday || day < raw.joined) { d.push(-1); f.push(-1); } else if (day === sday) { d.push(Math.max(0, p.day)); f.push(p.first); } else { d.push(v ? v.secs : 0); f.push(v ? v.first : -1); }
      }
      return { id: p.id, name: p.name, me: p.me, hours: p.day >= 0, d, f };
    });
    list.sort((a, q) => q.me - a.me || q.d.reduce((n, v) => n + Math.max(0, v), 0) - a.d.reduce((n, v) => n + Math.max(0, v), 0) || a.name.localeCompare(q.name));
    return json({ ok: true, from, to, goal: h.goal, boss, people: list });
  }
  if (path === 'hall') {
    if (!boss) return bad(NO, 403);
    if (!owner && ['open', 'idle', 'exam', 'about'].some(k => b[k] !== undefined)) return bad('Only the owner of the circle can do that.', 403);
    const was = await hallOf(x, c.id), q = readHall(b, c.name, was);
    if (q.wrong) return bad(q.wrong);
    await setHall(x, c.id, q.o);
    if (q.o.open > 0) await setAsk(x, c.id, q.o.open === 1);
    if (q.o.idle !== undefined && q.o.idle !== was.idle) await db.prepare('DELETE FROM idle_told WHERE circle = ?').bind(c.id).run();
    return json({ ok: true });
  }
  if (path === 'mission') {
    if (!boss) return bad(NO, 403);
    const kind = ['early', 'hours', 'check'].includes(b.kind) ? b.kind : null, text = kind === 'check' ? cleanName(b.text, 60) : '';
    if (!kind || (kind === 'early' && !num(b.value, 180, 720)) || (kind === 'hours' && !num(b.value, 30, 960))) return bad('bad request');
    if (kind === 'check' && !text) return bad('Write the mission first.');
    if (text && publicWords(text)) return bad(publicWords(text));
    if (kind === 'hours') { await setHall(x, c.id, { goal: b.value }); return json({ ok: true }); }
    const have = (await one(db.prepare('SELECT COUNT(*) AS n FROM missions WHERE circle = ?').bind(c.id))).n + ((await hallOf(x, c.id)).goal > 0 ? 1 : 0);
    if (have >= MOST_MISSIONS) return bad('A group has ' + MOST_MISSIONS + ' missions at most. Take one away first.');
    if (kind === 'early') await db.prepare('DELETE FROM missions WHERE circle = ? AND kind = ?').bind(c.id, 'early').run();
    await db.prepare('INSERT INTO missions (id, circle, kind, value, text, created) VALUES (?, ?, ?, ?, ?, ?)').bind(random(8), c.id, kind, kind === 'early' ? b.value : 0, text, now).run();
    return json({ ok: true });
  }
  if (path === 'missionoff') {
    if (!boss) return bad(NO, 403);
    if (!b.id) { await setHall(x, c.id, { goal: 0 }); return json({ ok: true }); }
    await db.prepare('DELETE FROM missions WHERE id = ? AND circle = ?').bind(String(b.id), c.id).run();
    await db.prepare('DELETE FROM mission_done WHERE mission = ? AND mission NOT IN (SELECT id FROM missions)').bind(String(b.id)).run();
    return json({ ok: true });
  }
  if (path === 'missiondone') {
    if (b.on === false) await db.prepare('DELETE FROM mission_done WHERE mission = ? AND person = ? AND day = ?').bind(String(b.id || ''), me.id, sday).run();
    else await db.prepare('INSERT OR IGNORE INTO mission_done (mission, person, day) SELECT id, ?2, ?3 FROM missions WHERE id = ?1 AND circle = ?4 AND kind = \'check\'').bind(String(b.id || ''), me.id, sday, c.id).run();
    return json({ ok: true });
  }
  // wake
  const s = await seen(x, c, t), p = s.people.find(q => q.id === b.person);
  if (!p || p.me) return bad('This person is not in the circle any more.');
  if (p.live === 'study') return bad('This person is studying now.');
  const w = await wakeable(x, p.id);
  if (w.quiet) return bad('This person does not want to be woken up.');
  if (w.wait > 0) return bad('Someone woke this person already. Try again later.');
  if ((await one(db.prepare('SELECT COUNT(*) AS n FROM words WHERE by = ? AND created > ? AND kind = ?').bind(me.id, now - 24 * HOUR, 'wake'))).n >= 20) return bad('That is enough for today.');
  await db.prepare('INSERT INTO words (id, circle, person, by, kind, text, day, created, seen) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0)').bind(random(8), c.id, p.id, me.id, 'wake', '', today, now).run();
  return json({ ok: true, wait: WAKE_GAP / 1000 });
}

/** Whether a person may be woken up: { quiet, wait } with the seconds until the next time. */
export async function wakeable(x, person) {
  const { db, one, now } = x;
  const last = await one(db.prepare('SELECT MAX(created) AS t FROM words WHERE person = ? AND kind = ?').bind(person, 'wake'));
  return { quiet: !!(await one(db.prepare('SELECT 1 AS x FROM quiet_people WHERE person = ?').bind(person))), wait: last && last.t ? Math.max(0, Math.round((last.t + WAKE_GAP - now) / 1000)) : 0 };
}

async function setAsk(x, id, on) {
  const r = await extra(x, id);
  await x.db.prepare('INSERT INTO circle_more (circle, goal, date_name, date_day, ask, invite, until) VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT(circle) DO UPDATE SET ask = excluded.ask').bind(id, r.goal, r.date_name, r.date_day, on ? 1 : 0, r.invite, r.until).run();
}
/** The switch "a mentor accepts each new person" of a group that can be found says the same. */
export async function askChanged(x, id, on) {
  const h = await hallOf(x, id);
  if (h.open > 0) await setHall(x, id, { open: on ? 1 : 2 });
}
export { setAsk };
