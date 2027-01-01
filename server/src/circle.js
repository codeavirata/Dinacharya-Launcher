// Circle: small groups of people who know each other, ranked by the week's average of the app's own daily score.
// A person signs in with Google once. The server asks Google whose token it is, keeps a one-way hash of the account's id, and hands out a session of
// its own; the Google token is not kept, and neither is the email. What is stored: the name the person typed, which circles they are in, what they
// chose to share, and at most three weeks of daily numbers. A circle is only reached with its code, unless its owner chose that it can be found (hall.js).
//
// Every SQL text here is a fixed string with ? for each value (test/injection.test.mjs checks this file too).

import { more, seen, ties, front, forYou, extra, role, setRole, goAway, disband, ahead, forgetAll, tidyMore, daysMore, stale } from './circlemore.js';
import { profile, profileOf, profileForget } from './profile.js';
import { MOST_DAY, hall, hallOf, readHall, saveStudy, myGroups, smallStale, aheadStudy, begin, card, findable, hallForget, setAsk } from './hall.js';

export const FREE_MEMBERS = 10, PRO_MEMBERS = 150, FREE_CIRCLES = 1, PRO_CIRCLES = 10;
export const SYNC_CIRCLES = 3;
export const KEEP_DAYS = 21;                    // daily numbers older than this are deleted
const SESSION_MS = 180 * 86400e3;               // a session not used for this long ends
const REPORT_MS = 180 * 86400e3;
const CODE_CHARS = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
const DAY = /^\d{4}-\d{2}-\d{2}$/;

const json = (o, status = 200) => new Response(JSON.stringify(o), { status, headers: { 'content-type': 'application/json; charset=utf-8', 'cache-control': 'no-store', 'x-content-type-options': 'nosniff' } });
const bad = (msg, status = 400, more = {}) => json({ ok: false, error: msg, ...more }, status);
const hex = (buf) => [...new Uint8Array(buf)].map(x => x.toString(16).padStart(2, '0')).join('');
const random = (n) => hex(crypto.getRandomValues(new Uint8Array(n)));
const sha = async (s) => hex(await crypto.subtle.digest('SHA-256', new TextEncoder().encode(s)));

// ---- days, as text "2026-12-24"; the phone says which day it is there

const at = (day) => Date.parse(day + 'T00:00:00Z');
const text = (ms) => new Date(ms).toISOString().slice(0, 10);
export const plusDays = (day, n) => text(at(day) + n * 86400e3);
export const monday = (day) => plusDays(day, -((new Date(at(day)).getUTCDay() + 6) % 7));
// a day that exists and is today somewhere on earth
export function realToday(day, now) {
  return typeof day === 'string' && DAY.test(day) && Number.isFinite(at(day)) && text(at(day)) === day && Math.abs(at(day) + 43200e3 - now) < 48 * 3600e3;
}

// ---- names

// One line of plain text, or '' when nothing usable is left. Marks that hide or turn text around are taken out.
export function cleanName(s, max) {
  if (typeof s !== 'string') return '';
  const t = s.normalize('NFC').replace(/[\p{Cc}\p{Cf}\p{Co}\p{Cn}\p{Zl}\p{Zp}]/gu, (c) => (c === '\u200c' || c === '\u200d' ? c : ' ')).replace(/\s+/g, ' ').trim();
  if (!/[\p{L}\p{N}]/u.test(t)) return '';
  return [...t].slice(0, max).join('').trim();
}
// Names are the only thing one person can write to another, so they hold no address and no phone number.
export const contact = (s) => /https?:|www\.|@|\.(com|in|me|net|org|io|co|link|gg|ly)\b/i.test(s) || /(\p{Nd}[\s().+-]*){7,}/u.test(s);

const nameProblem = (raw, name, what) => !name ? 'Type a name for ' + what + '.' : contact(name) ? 'A name cannot hold a link, an email or a phone number.' : null;

// ---- the week

// The standing of one person: the average of the daily scores from their first counted day to today. A finished day the phone sent nothing for counts
// as 0, so staying silent on a bad day does not help; a day off (sent with score -1) and a day they paused sharing are left out; today counts only
// once it has a score. rows: day -> { score, plan, focus, study }.
export function standing(rows, from, today, paused) {
  let sum = 0, n = 0, plan = 0, planN = 0, focus = 0, focusN = 0, study = 0;
  for (let d = from; d <= today; d = plusDays(d, 1)) {
    if (paused.includes(d)) continue;
    const r = rows[d];
    if (!r) { if (d < today) n++; continue; }
    study += r.study;
    if (r.score < 0) continue;
    sum += r.score; n++;
    if (r.plan >= 0) { plan += r.plan; planN++; }
    if (r.focus >= 0) { focus += r.focus; focusN++; }
  }
  const avg = (a, b) => b ? Math.round(a / b) : -1;
  return { score: avg(sum, n), exact: n ? sum / n : -1, plan: avg(plan, planN), focus: avg(focus, focusN), study };
}

// Places from the best score down; the same score is the same place. Those without a score have place 0 and come last.
export function rank(list) {
  list.sort((a, b) => b.score - a.score || (b.study || 0) - (a.study || 0) || a.name.localeCompare(b.name));
  let place = 0;
  list.forEach((m, i) => { m.rank = m.score < 0 ? 0 : (i > 0 && list[i - 1].score === m.score ? place : (place = i + 1)); });
  return list;
}

// ---- live study

const MIN = 60e3;
export const LIVE_MOST = 240;                   // minutes one start is shown at most, so a forgotten one ends by itself

// Where a session is at a time: { on: 'before' | 'study' | 'break' | 'over', since }. There is no break after the last round.
export function phase(t, now) {
  if (now < t.start) return { on: 'before', since: t.start };
  let at = t.start;
  for (let i = 1; i <= t.rounds; i++) {
    if (now < at + t.study * MIN) return { on: 'study', since: at };
    at += t.study * MIN;
    if (i === t.rounds) break;
    if (now < at + t.rest * MIN) return { on: 'break', since: at };
    at += t.rest * MIN;
  }
  return { on: 'over', since: at };
}
export const sessionEnd = (t) => t.start + (t.rounds * t.study + (t.rounds - 1) * t.rest) * MIN;

// Minutes of study in a session between two times.
export function studied(t, from, to) {
  let sum = 0;
  for (let i = 0; i < t.rounds; i++) {
    const a = t.start + i * (t.study + t.rest) * MIN;
    sum += Math.max(0, Math.min(to, a + t.study * MIN) - Math.max(from, a));
  }
  return Math.floor(sum / MIN);
}

// What a row of live study says now: { on: 'study' | 'break' | '', since, minutes } where minutes are those of the present stretch.
export function liveNow(l, t, now) {
  const end = Math.min(now, l.until);
  if (l.state === 'together' && t) {
    const p = now < l.until ? phase(t, now) : { on: 'over' };
    const on = p.on === 'study' || p.on === 'break' ? p.on : '';
    return { on, since: Math.max(p.since || 0, l.since), minutes: studied(t, l.since, end) };
  }
  const study = l.state === 'study' || l.state === 'together';   // a session that was called off: the person goes on by themselves
  return { on: now >= l.until ? '' : study ? 'study' : l.state === 'break' ? 'break' : '', since: l.since, minutes: study ? Math.max(0, Math.floor((end - l.since) / MIN)) : 0 };
}

// ---- Google

// Whose token this is: { sub }, or { why } when it is refused. The token must have been made for this app (its audience starts with our Google Cloud
// project's number): a token that a person gave to some other app is refused, so that app could not sign in here as them. A refusal for that reason
// gives the number of the project the token does belong to. It is part of a client id, so no secret, and it is what has to go into GOOGLE_PROJECT when
// the app itself is refused.
export async function googleSub(token, projects) {
  if (typeof token !== 'string' || token.length < 20 || token.length > 4000 || /\s/.test(token)) return { why: 'token' };
  const allowed = String(projects || '').split(',').map(s => s.trim()).filter(s => /^\d{6,}$/.test(s));
  // in the body first, so the token is in no address; the documented form has it in the address, for the case that Google stops taking the other
  let r = await fetch('https://oauth2.googleapis.com/tokeninfo', {
    method: 'POST', headers: { 'content-type': 'application/x-www-form-urlencoded' }, body: 'access_token=' + encodeURIComponent(token), signal: AbortSignal.timeout(8000),
  });
  if (r.status === 404 || r.status === 405 || r.status === 411) r = await fetch('https://oauth2.googleapis.com/tokeninfo?access_token=' + encodeURIComponent(token), { signal: AbortSignal.timeout(8000) });
  if (r.status >= 500) throw new Error('google is down');
  if (!r.ok) return { why: 'google' };
  const t = await r.json();
  const project = (String(t.aud || t.azp || '').match(/^(\d{6,20})(?:-[a-z0-9]+)?(?:\.apps\.googleusercontent\.com)?$/) || [])[1];
  if (!project) return { why: 'audience' };
  if (!allowed.includes(project)) return { why: 'project', project };
  if (!(Number(t.expires_in) > 0)) return { why: 'expired' };
  let sub = t.sub;
  if (!sub) {   // Google leaves the id out of this answer for some kinds of token
    const u = await fetch('https://openidconnect.googleapis.com/v1/userinfo', { headers: { authorization: 'Bearer ' + token }, signal: AbortSignal.timeout(8000) });
    if (!u.ok) return { why: 'person' };
    sub = (await u.json()).sub;
  }
  return /^\d{5,40}$/.test(String(sub)) ? { sub: String(sub) } : { why: 'person' };
}

async function accountKey(env, sub) {
  const enc = new TextEncoder();
  if (!env.ID_PEPPER) return sha('circle:' + sub);
  const k = await crypto.subtle.importKey('raw', enc.encode(String(env.ID_PEPPER)), { name: 'HMAC', hash: 'SHA-256' }, false, ['sign']);
  return hex(await crypto.subtle.sign('HMAC', k, enc.encode('circle:' + sub)));
}

// ---- the calls

const normal = (c) => typeof c === 'string' ? c.trim().toUpperCase().replace(/[^A-Z0-9]/g, '') : '';
const list = (s) => (s ? String(s).split(',').filter(d => DAY.test(d)) : []);
const whole = (v, max) => Number.isInteger(v) && v >= -1 && v <= max ? v : null;

// Old rows are looked for once in an hour, not at every call: that is the same for everyone, and each look is a question more.
let swept = 0;
export const sweepDue = (now) => { if (Math.abs(now - swept) < 3600e3) return false; swept = now; return true; };

export async function circle(path, b, req, env, now) {
  const db = env.DB;
  const one = (q) => q.first();
  const all = async (q) => (await q.all()).results || [];

  if (path === 'signin') {
    if (!env.GOOGLE_PROJECT) return bad('Circle is not open yet.', 503);
    const name = cleanName(b.name, 24);
    let g;
    try { g = await googleSub(b.token, env.GOOGLE_PROJECT); } catch (e) { return bad('Google could not be reached. Please try again.', 503); }
    if (g.why === 'project') return bad('Circle does not know this app yet. Tell the developer this number: ' + g.project, 401, { why: g.why });
    if (!g.sub) return bad('Google did not accept this sign-in. Please try again. (' + g.why + ')', 401, { why: g.why });
    const acct = await accountKey(env, g.sub);
    let p = await one(db.prepare('SELECT id, name FROM people WHERE acct = ?').bind(acct));
    if (!p) {
      const wrong = nameProblem(b.name, name, 'yourself');
      if (wrong) return bad(wrong, 400, { need: 'name' });
      await db.prepare('INSERT OR IGNORE INTO people (id, acct, name, created) VALUES (?, ?, ?, ?)').bind(random(12), acct, name, now).run();
      p = await one(db.prepare('SELECT id, name FROM people WHERE acct = ?').bind(acct));
    }
    const session = random(32);
    await db.prepare('INSERT INTO sessions (token, person, seen) VALUES (?, ?, ?)').bind(await sha(session), p.id, now).run();
    await db.prepare('DELETE FROM sessions WHERE seen < ?').bind(now - SESSION_MS).run();
    await db.prepare('DELETE FROM reports WHERE created < ?').bind(now - REPORT_MS).run();
    return json({ ok: true, session, id: p.id, name: p.name, profile: await profileOf({ db, one }, p.id) });
  }

  const m = (req.headers.get('authorization') || '').match(/^Bearer ([0-9a-f]{64})$/);
  const key = m ? await sha(m[1]) : '';
  const me = key ? await one(db.prepare('SELECT p.id, p.name, s.seen FROM sessions s JOIN people p ON p.id = s.person WHERE s.token = ? AND s.seen > ?').bind(key, now - SESSION_MS)) : null;
  if (!me) return bad('Please sign in to Circle again.', 401, { signedOut: true });
  if (now - me.seen > 86400e3) await db.prepare('UPDATE sessions SET seen = ? WHERE token = ?').bind(now, key).run();

  const today = realToday(b.day, now) ? b.day : text(now);
  const sday = realToday(b.sday, now) ? b.sday : today;   // the study day, which ends at 4 in the morning
  // a circle this person is in, or null: every call about a circle goes through here first
  const mine = async () => typeof b.circle === 'string' ? one(db.prepare('SELECT c.id, c.name, c.code, c.owner, c.size, m.score AS s, m.hours AS h, m.paused, m.joined FROM members m JOIN circles c ON c.id = m.circle WHERE m.circle = ? AND m.person = ?').bind(b.circle, me.id)) : null;
  const GONE = 'You are not in this circle any more.';

  // what the second part (circlemore.js) needs to know
  const x = { db, one, all, me, now, today, sday, mine, json, bad, random, GONE, nameProblem, tz: Number.isInteger(b.tz) && b.tz >= -720 && b.tz <= 840 ? b.tz : null, sweeps: sweepDue(now), most: { free: FREE_MEMBERS, pro: PRO_MEMBERS } };
  let tied = null;
  const knots = async () => (tied = tied || await ties(x));

  const sharesLive = async (id) => !!(await one(db.prepare('SELECT 1 AS x FROM live_share WHERE circle = ? AND person = ?').bind(id, me.id)));

  const state = async () => {   // the list of circles, and what this person shares in each
    await ahead(x);
    await aheadStudy(x);
    const out = [], wd = (new Date(today + 'T00:00:00Z').getUTCDay() + 6) % 7;
    for (const c of await all(db.prepare('SELECT c.id, c.name, c.code, c.owner, c.size, m.score AS s, m.hours AS h, m.paused, m.joined FROM members m JOIN circles c ON c.id = m.circle WHERE m.person = ? ORDER BY m.joined, c.created').bind(me.id))) {
      const s = await seen(x, c, await knots(), 300e3), t = s.people.filter(p => !p.mentor), own = s.people.find(p => p.me), all7 = s.raw.filter(p => !p.mentor);
      const ahead = own && own.rank > 1 ? t.filter(p => p.rank > 0 && p.score > own.score).pop() : null;
      const st = (k) => all7.filter(p => p.st === k).length;
      out.push({ mentor: !!(own && own.mentor), ok: st('ok'), late: st('behind'), none: st('none') + st('away') + st('hidden'), need: st('away') + st('behind'), hidden: s.hidden.study,
        place: own ? own.place || 0 : 0, day: own ? own.day : -1, live: t.filter(p => p.live === 'study').length + s.hidden.study, n: t.length, names: t.filter(p => !p.me && p.live === 'study').sort((a, q) => q.secs - a.secs).slice(0, 3).map(p => p.name),
        ring: t.slice(0, 12).map(p => ({ on: p.live, part: p.plan >= 0 ? Math.max(8, p.w && p.w[wd] >= 0 ? p.plan : 0) : 0 })),
        id: c.id, name: c.name, members: s.people.length, owner: c.owner === me.id, rank: own ? own.rank : 0, score: own ? own.score : -1,
        ahead: ahead ? ahead.name : '', behind: ahead ? ahead.score - own.score : 0, shareScore: !!c.s, shareHours: !!c.h, shareLive: x.shows.has(c.id), studying: t.filter(p => !p.me && p.live === 'study').length, paused: list(c.paused).includes(today) });
    }
    const blocked = await all(db.prepare('SELECT p.id, p.name FROM blocks x JOIN people p ON p.id = x.other WHERE x.person = ? ORDER BY p.name').bind(me.id));
    return json({ ok: true, id: me.id, name: me.name, profile: await profileOf(x, me.id), circles: out, blocked, foryou: await forYou(x, await knots()) });
  };
  if (path === 'state') return state();

  if (path === 'open') {
    const c = await mine();
    if (!c) return bad(GONE, 404, { gone: true });
    const t = await one(db.prepare('SELECT t.person, t.start, t.study, t.rest, t.rounds, p.name FROM together t JOIN people p ON p.id = t.person WHERE t.circle = ?').bind(c.id));
    const session = t && now < sessionEnd(t) ? { by: t.name, startIn: Math.round((t.start - now) / 1000), study: t.study, rest: t.rest, rounds: t.rounds, mine: t.person === me.id || c.owner === me.id } : null;
    const s = await seen(x, c, await knots());
    return json({ ok: true, shareLive: await sharesLive(c.id), session, id: c.id, name: c.name, code: c.code, size: c.size, owner: c.owner === me.id, ends: plusDays(monday(today), 6),
      shareScore: !!c.s, shareHours: !!c.h, paused: list(c.paused).includes(today), people: s.people, ...(await front(x, c, s, await knots())) });
  }

  const takeDays = async () => {   // the phone sends its last days again each time, so a day that could not be sent is made up later
    const days = Array.isArray(b.days) ? b.days.slice(0, 10) : [];
    const in_ = await myGroups(x), on = { s: in_.some(m => m.score), h: in_.some(m => m.hours) };
    if (!on.s && !on.h) return 0;   // shares nothing: nothing is kept, whatever was sent
    const good = days.filter(d => d && DAY.test(d.day) && Number.isFinite(at(d.day)) && d.day <= today && d.day >= plusDays(today, -9)
      && ![whole(d.score, 100), whole(d.plan, 100), whole(d.focus, 100), whole(d.study, 1440)].includes(null));
    if (good.length) {
      const rows = good.map(d => ({ d: d.day, s: on.s ? d.score : -1, p: on.s ? d.plan : -1, f: on.s ? d.focus : -1, h: on.h ? Math.min(MOST_DAY / 60, Math.max(0, d.study)) : 0 }));
      await db.prepare('INSERT INTO days (person, day, score, plan, focus, study) SELECT ?1, json_extract(j.value, ?3), json_extract(j.value, ?4), json_extract(j.value, ?5), json_extract(j.value, ?6), json_extract(j.value, ?7) FROM json_each(?2) j WHERE 1 ON CONFLICT(person, day) DO UPDATE SET score = excluded.score, plan = excluded.plan, focus = excluded.focus, study = excluded.study')
        .bind(me.id, JSON.stringify(rows), '$.d', '$.s', '$.p', '$.f', '$.h').run();
      await daysMore(x, b, good);
      await smallStale(x);
    }
    if (x.sweeps) await db.prepare('DELETE FROM days WHERE day < ?').bind(plusDays(text(now), -KEEP_DAYS)).run();
    return good.length;
  };
  if (path === 'days') return json({ ok: true, kept: await takeDays() });

  if (path === 'sync') {   // everything a phone has to tell, and the list of circles, in one call: "study", "days" and "state" one after the other
    if (b.study) await saveStudy(x, b.study);
    if (Array.isArray(b.days)) await takeDays();
    // D1 answers 50 questions in one call: with many circles the list is asked for in a call of its own
    return (await myGroups(x)).length > SYNC_CIRCLES ? json({ ok: true, more: true }) : state();
  }

  if (path === 'live') {   // the phone says: studying for so many minutes more, on a break, following the session of a circle, or finished
    const state = ['study', 'break', 'together', 'off'].includes(b.state) ? b.state : null;
    if (!state) return bad('bad request');
    if (b.study) await saveStudy(x, b.study);   // what was counted up to this moment; the stretch that begins now is added while it runs
    const any = await one(db.prepare('SELECT 1 AS x FROM live_share WHERE person = ? LIMIT 1').bind(me.id));
    if (!any && state !== 'off') return json({ ok: true, shown: false });   // nobody may see it: nothing is kept
    const old = await one(db.prepare('SELECT l.state, l.since, l.until, l.day, l.done, t.start, t.study, t.rest, t.rounds FROM live l LEFT JOIN together t ON t.circle = l.circle WHERE l.person = ?').bind(me.id));
    let done = 0;
    if (old) done = (old.day === today ? old.done : 0) + (old.day === today || now - old.since < 86400e3 ? liveNow(old, old.start ? old : null, now).minutes : 0);
    let until = now, circleId = '', since = now;
    if (state === 'together') {
      const room = typeof b.room === 'string' ? await one(db.prepare('SELECT r.id FROM rooms r JOIN members m ON m.circle = r.circle AND m.person = ? WHERE r.id = ?').bind(me.id, b.room)) : null;
      const c = room || (typeof b.room === 'string' ? null : await mine());
      if (!c) return bad(typeof b.room === 'string' ? 'This room is closed.' : GONE, 404, typeof b.room === 'string' ? {} : { gone: true });
      const t = await one(db.prepare('SELECT start, study, rest, rounds FROM together WHERE circle = ?').bind(c.id));
      if (!t || now >= sessionEnd(t)) return bad('This session is over.');
      if (now < t.start) return bad('This session has not begun yet.');
      circleId = c.id; until = sessionEnd(t);
    } else if (state !== 'off') {
      const left = Number.isInteger(b.left) ? Math.min(Math.max(b.left, 1), state === 'break' ? 60 : LIVE_MOST) : 30;
      const ago = Number.isInteger(b.ago) ? Math.min(Math.max(b.ago, 0), LIVE_MOST) : 0;   // a message that could not be sent at once
      until = now + left * MIN; since = Math.max(now - ago * MIN, old ? Math.min(now, old.until > now ? now : Math.max(old.until, old.since)) : 0);
    }
    await db.prepare('INSERT INTO live (person, state, circle, since, until, day, done) VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT(person) DO UPDATE SET state = excluded.state, circle = excluded.circle, since = excluded.since, until = excluded.until, day = excluded.day, done = excluded.done')
      .bind(me.id, state, circleId, since, until, b.study ? sday : today, Math.min(1440, done)).run();
    if (x.sweeps) await db.prepare('DELETE FROM live WHERE until < ?').bind(now - 2 * 86400e3).run();
    if (x.sweeps) await db.prepare('DELETE FROM together WHERE start < ?').bind(now - 2 * 86400e3).run();
    return json({ ok: true, shown: state !== 'off' });
  }

  const count = async () => (await one(db.prepare('SELECT COUNT(*) AS n FROM members WHERE person = ?').bind(me.id))).n;
  const room = async () => {
    const most = b.pro === true ? PRO_CIRCLES : FREE_CIRCLES;
    if (await count() < most) return null;
    return b.pro === true ? bad('You are in ' + PRO_CIRCLES + ' circles, which is the most.') : bad('You can be in one circle without Pro.', 400, { pro: true });
  };

  const own = await profile(path, b, x, room);
  if (own) return own;

  if (path === 'create') {
    const name = cleanName(b.name, 40), wrong = nameProblem(b.name, name, 'the circle');
    if (wrong) return bad(wrong);
    const words = readHall(b, name).wrong;
    if (words) return bad(words);
    const full = await room();
    if (full) return full;
    const id = random(12);
    for (let i = 0; i < 5; i++) {
      const code = [...crypto.getRandomValues(new Uint8Array(8))].map(x => CODE_CHARS[x % CODE_CHARS.length]).join('');
      if (await one(db.prepare('SELECT id FROM circles WHERE code = ?').bind(code))) continue;
      await db.prepare('INSERT INTO circles (id, name, code, owner, size, created) VALUES (?, ?, ?, ?, ?, ?)').bind(id, name, code, me.id, b.pro === true ? PRO_MEMBERS : FREE_MEMBERS, now).run();
      await db.prepare('INSERT INTO members (circle, person, joined, score, hours, paused) VALUES (?, ?, ?, ?, 1, ?)').bind(id, me.id, today, b.score === false ? 0 : 1, '').run();
      await begin(x, id, b, name);
      if (b.open > 0) await setAsk(x, id, b.open === 1);
      if (b.live === true) await db.prepare('INSERT OR IGNORE INTO live_share (circle, person) VALUES (?, ?)').bind(id, me.id).run();
      if (b.mentor === true) await setRole(x, id, me.id, { mentor: 1 });
      return json({ ok: true, circle: id, code });
    }
    throw new Error('no code');
  }

  if (path === 'look' || path === 'join') {
    const code = normal(b.code);
    const open = !code && await findable(x, b.circle);   // a group that can be found needs no code
    const c = open || (code.length !== 8 ? null : await one(db.prepare('SELECT c.id, c.name, c.size, p.name AS owner, c.owner AS boss, (SELECT COUNT(*) FROM members m WHERE m.circle = c.id) AS n FROM circles c JOIN people p ON p.id = c.owner WHERE c.code = ?').bind(code)));
    // someone who was removed, or blocked by the owner, is told the same as for a code that does not exist
    const no = c && (await one(db.prepare('SELECT 1 AS x FROM removed WHERE circle = ? AND person = ?').bind(c.id, me.id)) || await one(db.prepare('SELECT 1 AS x FROM blocks WHERE person = ? AND other = ?').bind(c.boss, me.id)));
    if (!c || no) return bad('No circle has this code. Check it and try again.');
    const rule = await extra(x, c.id);
    if (await one(db.prepare('SELECT 1 AS x FROM members WHERE circle = ? AND person = ?').bind(c.id, me.id))) return json({ ok: true, circle: c.id, name: c.name, already: true });
    if (!open && rule.until && rule.until < today) return bad('This code has ended. Ask for the new one.');
    const waits = !!(await one(db.prepare('SELECT 1 AS x FROM asks WHERE circle = ? AND person = ?').bind(c.id, me.id)));
    if (path === 'look') return json({ ok: true, id: open ? c.id : '', name: c.name, owner: open ? '' : c.owner, members: c.n, ask: !!rule.ask, waits, ...(await card(x, c)) });
    if (c.n >= c.size) return bad('This circle is full.');
    const full = await room();
    if (full) return full;
    if (rule.ask) {
      if ((await one(db.prepare('SELECT COUNT(*) AS n FROM asks WHERE circle = ?').bind(c.id))).n >= 200) return bad('Many people are waiting already. Try again later.');
      await db.prepare('INSERT OR IGNORE INTO asks (circle, person, score, hours, created) VALUES (?, ?, ?, ?, ?)').bind(c.id, me.id, (b.score === false ? 0 : 1) + (b.live === true ? 2 : 0), b.hours === false ? 0 : 1, now).run();   // 2: shows when they study
      return json({ ok: true, asked: true, name: c.name });
    }
    // the count is asked again inside the same statement, so two people joining at once cannot go over the size
    const r = await db.prepare('INSERT OR IGNORE INTO members (circle, person, joined, score, hours, paused) SELECT ?1, ?2, ?3, ?4, ?5, ?6 WHERE (SELECT COUNT(*) FROM members WHERE circle = ?1) < ?7')
      .bind(c.id, me.id, today, b.score === false ? 0 : 1, b.hours === false ? 0 : 1, '', c.size).run();
    if (!r.meta || !r.meta.changes) return bad('This circle is full.');
    if (b.live === true) await db.prepare('INSERT OR IGNORE INTO live_share (circle, person) VALUES (?, ?)').bind(c.id, me.id).run();
    await stale(db, c.id);
    return json({ ok: true, circle: c.id, name: c.name });
  }

  if (path === 'name') {
    const name = cleanName(b.name, 24), wrong = nameProblem(b.name, name, 'yourself');
    if (wrong) return bad(wrong);
    await db.prepare('UPDATE people SET name = ? WHERE id = ?').bind(name, me.id).run();
    await db.prepare('DELETE FROM boards WHERE circle IN (SELECT circle FROM members WHERE person = ?)').bind(me.id).run();
    return json({ ok: true, name });
  }

  // What is no longer shared anywhere is deleted, not only hidden.
  const tidy = async () => {
    const on = await one(db.prepare('SELECT MAX(score) AS s, MAX(hours) AS h FROM members WHERE person = ?').bind(me.id));
    if (!on || (!on.s && !on.h)) await db.prepare('DELETE FROM days WHERE person = ?').bind(me.id).run();
    else if (!on.s) await db.prepare('UPDATE days SET score = -1, plan = -1, focus = -1 WHERE person = ?').bind(me.id).run();
    else if (!on.h) await db.prepare('UPDATE days SET study = 0 WHERE person = ?').bind(me.id).run();
    if (!(await one(db.prepare('SELECT 1 AS x FROM live_share WHERE person = ? LIMIT 1').bind(me.id)))) await db.prepare('DELETE FROM live WHERE person = ?').bind(me.id).run();
    await tidyMore(x);
  };
  if (path === 'share' || path === 'leave' || path === 'remove' || path === 'newcode' || path === 'rename' || path === 'report' || path === 'session' || path === 'disband' || path === 'handover' || path === 'gone' || path === 'letback') {
    const c = await mine();
    if (!c) return bad(GONE, 404, { gone: true });
    const owner = c.owner === me.id;

    if (path === 'share') {
      const off = list(c.paused).filter(d => d !== today && d >= plusDays(today, -14));
      if (b.paused === true) off.push(today);
      await db.prepare('UPDATE members SET score = ?, hours = ?, paused = ? WHERE circle = ? AND person = ?').bind(b.score === false ? 0 : 1, b.hours === false ? 0 : 1, off.join(','), c.id, me.id).run();
      if (b.live === true) await db.prepare('INSERT OR IGNORE INTO live_share (circle, person) VALUES (?, ?)').bind(c.id, me.id).run();
      if (b.live === false) await db.prepare('DELETE FROM live_share WHERE circle = ? AND person = ?').bind(c.id, me.id).run();
      if (b.hours === false) await db.prepare('DELETE FROM study_days WHERE circle = ? AND person = ?').bind(c.id, me.id).run();
      if (b.paused === true) await db.prepare('DELETE FROM study_days WHERE circle = ? AND person = ? AND day >= ?').bind(c.id, me.id, sday < today ? sday : today).run();
      if (b.live === false) await db.prepare('UPDATE study_days SET first = -1 WHERE circle = ? AND person = ?').bind(c.id, me.id).run();
      if (typeof b.plan === 'boolean' || typeof b.slots === 'boolean') await setRole(x, c.id, me.id, { ...(typeof b.plan === 'boolean' ? { plan: b.plan ? 1 : 0 } : {}), ...(typeof b.slots === 'boolean' ? { slots: b.slots ? 1 : 0 } : {}) });
      await tidy();
      await stale(db, c.id);
      return json({ ok: true });
    }
    if (path === 'session') {   // studying together: rounds of study with breaks, now or within a day. One at a time in a circle.
      const t = await one(db.prepare('SELECT person, start, study, rest, rounds FROM together WHERE circle = ?').bind(c.id));
      const running = t && now < sessionEnd(t), may = t && (t.person === me.id || owner);
      if (b.off === true) {
        if (t && !may) return bad('Only the person who planned it, or the owner, can call it off.', 403);
        await db.prepare('DELETE FROM together WHERE circle = ?').bind(c.id).run();
        return json({ ok: true });
      }
      const within = (v, a, z) => Number.isInteger(v) && v >= a && v <= z;
      if (!within(b.study, 5, 180) || !within(b.rest, 0, 60) || !within(b.rounds, 1, 8) || !within(b.startIn, 0, 1440)) return bad('bad request');
      if (running) return bad('A session is already planned in this circle.');
      await db.prepare('INSERT INTO together (circle, person, start, study, rest, rounds) VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT(circle) DO UPDATE SET person = excluded.person, start = excluded.start, study = excluded.study, rest = excluded.rest, rounds = excluded.rounds')
        .bind(c.id, me.id, now + b.startIn * MIN, b.study, b.rest, b.rounds).run();
      return json({ ok: true });
    }
    if (path === 'leave') {
      await goAway(x, me.id, c.id);
      await tidy();
      return json({ ok: true });
    }
    if (path === 'report') {
      const other = typeof b.person === 'string' ? await one(db.prepare('SELECT p.id, p.name FROM members m JOIN people p ON p.id = m.person WHERE m.circle = ? AND m.person = ?').bind(c.id, b.person)) : null;
      const why = ['name', 'rude', 'fake', 'other'].includes(b.why) ? b.why : 'other';
      await db.prepare('INSERT INTO reports (id, circle, circle_name, person, person_name, why, by, created) VALUES (?, ?, ?, ?, ?, ?, ?, ?)')
        .bind(random(8), c.id, c.name, other ? other.id : '', other ? other.name : '', why, me.id, now).run();
      return json({ ok: true });
    }
    if (!owner) return bad('Only the owner of the circle can do that.', 403);
    if (path === 'remove') {
      if (typeof b.person !== 'string' || b.person === me.id) return bad('bad request');
      await db.prepare('INSERT OR IGNORE INTO removed (circle, person) SELECT circle, person FROM members WHERE circle = ? AND person = ?').bind(c.id, b.person).run();
      await goAway(x, b.person, c.id);
      return json({ ok: true });
    }
    if (path === 'disband') {   // the name is typed again in the app; here it has to be the right one, so a slip cannot delete a circle
      if (cleanName(b.name, 40) !== c.name) return bad('The name is not the same.');
      await disband(x, c.id);
      await tidy();
      return json({ ok: true });
    }
    if (path === 'handover') {
      if (typeof b.person !== 'string' || b.person === me.id) return bad('bad request');
      if (!(await one(db.prepare('SELECT 1 AS x FROM members WHERE circle = ? AND person = ?').bind(c.id, b.person)))) return bad('This person is not in the circle any more.');
      await db.prepare('UPDATE circles SET owner = ? WHERE id = ? AND owner = ?').bind(b.person, c.id, me.id).run();
      await stale(db, c.id);
      return json({ ok: true });
    }
    if (path === 'gone') return json({ ok: true, people: await all(db.prepare('SELECT p.id, p.name FROM removed r JOIN people p ON p.id = r.person WHERE r.circle = ? ORDER BY p.name LIMIT 200').bind(c.id)) });
    if (path === 'letback') {   // they can come in again with the code; nobody is put back without wanting to
      if (typeof b.person !== 'string') return bad('bad request');
      await db.prepare('DELETE FROM removed WHERE circle = ? AND person = ?').bind(c.id, b.person).run();
      return json({ ok: true });
    }
    if (path === 'rename') {
      const name = cleanName(b.name, 40), wrong = nameProblem(b.name, name, 'the circle');
      const public_ = wrong ? null : readHall({}, name, await hallOf(x, c.id)).wrong;
      if (wrong || public_) return bad(wrong || public_);
      await db.prepare('UPDATE circles SET name = ? WHERE id = ?').bind(name, c.id).run();
      return json({ ok: true, name });
    }
    for (let i = 0; i < 5; i++) {   // a new code: the old one stops working at once
      const code = [...crypto.getRandomValues(new Uint8Array(8))].map(x => CODE_CHARS[x % CODE_CHARS.length]).join('');
      if (await one(db.prepare('SELECT id FROM circles WHERE code = ?').bind(code))) continue;
      await db.prepare('UPDATE circles SET code = ? WHERE id = ?').bind(code, c.id).run();
      const m = await extra(x, c.id), until = Number.isInteger(b.days) && b.days > 0 ? plusDays(today, Math.min(b.days, 90)) : '';   // without days it works until the next new one
      await db.prepare('INSERT INTO circle_more (circle, goal, date_name, date_day, ask, invite, until) VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT(circle) DO UPDATE SET until = excluded.until').bind(c.id, m.goal, m.date_name, m.date_day, m.ask, m.invite, until).run();
      return json({ ok: true, code, until });
    }
    throw new Error('no code');
  }

  if (path === 'block') {
    if (typeof b.person !== 'string' || b.person === me.id) return bad('bad request');
    if (b.on === false) await db.prepare('DELETE FROM blocks WHERE person = ? AND other = ?').bind(me.id, b.person).run();
    // only someone in a circle with this person can be blocked, so ids cannot be tried out
    else await db.prepare('INSERT OR IGNORE INTO blocks (person, other) SELECT ?1, y.person FROM members x JOIN members y ON y.circle = x.circle WHERE x.person = ?1 AND y.person = ?2 LIMIT 1').bind(me.id, b.person).run();
    return json({ ok: true });
  }

  if (path === 'signout') {
    await db.prepare('DELETE FROM sessions WHERE token = ?').bind(key).run();
    return json({ ok: true });
  }

  if (path === 'delete') {   // everything about this person goes; a report they made stays without their id until it is old
    await goAway(x, me.id, '');
    await forgetAll(x, me.id);
    await hallForget(x, me.id);
    await profileForget(x, me.id);
    await db.prepare('DELETE FROM days WHERE person = ?').bind(me.id).run();
    await db.prepare('DELETE FROM live WHERE person = ?').bind(me.id).run();
    await db.prepare('DELETE FROM blocks WHERE person = ?1 OR other = ?1').bind(me.id).run();
    await db.prepare('DELETE FROM removed WHERE person = ?').bind(me.id).run();
    await db.prepare('UPDATE reports SET by = ? WHERE by = ?').bind('', me.id).run();
    await db.prepare('DELETE FROM sessions WHERE person = ?').bind(me.id).run();
    await db.prepare('DELETE FROM people WHERE id = ?').bind(me.id).run();
    return json({ ok: true });
  }

  return (await hall(path, b, x)) || more(path, b, x);
}
