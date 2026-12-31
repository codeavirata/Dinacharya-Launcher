// The profile of a person in the groups: the name, a symbol, a colour, the exam, and the member ID. circle.js has signed the person in. No picture can
// be sent: a symbol is one of a fixed list. Every SQL text is a fixed string.
import { cleanName } from './circle.js';
import { EXAMS } from './hall.js';
import { extra, role, stale, ties } from './circlemore.js';

export const FACES = ['', 'm', 'f', 'o', 'book', 'star', 'sun', 'moon', 'fire', 'cup', 'goal', 'lamp'];
export const TINTS = 6, TAG = /^[A-HJ-NP-Z2-9]{6}$/;
const TAG_CHARS = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789', DAY_MS = 86400e3, KEEP_INVITES = 14 * DAY_MS;
export const INVITES_A_DAY = 30, MOST_WAITING = 20;

/** What was typed as a member ID, or ''. */
export const tagOf = (s) => { const t = typeof s === 'string' ? s.toUpperCase().replace(/[^A-Z0-9]/g, '') : ''; return TAG.test(t) ? t : ''; };

/** The profile of a person. Everyone has a member ID from the first time it is asked for. */
export async function profileOf(x, person) {
  const { db, one } = x, read = () => one(db.prepare('SELECT tag, face, tint, exam, made FROM profiles WHERE person = ?').bind(person));
  let p = await read();
  for (let i = 0; !p && i < 6; i++) {
    const tag = [...crypto.getRandomValues(new Uint8Array(6))].map(v => TAG_CHARS[v % TAG_CHARS.length]).join('');
    await db.prepare('INSERT OR IGNORE INTO profiles (person, tag, face, tint, exam, made) VALUES (?, ?, ?, -1, ?, 0)').bind(person, tag, '', '').run();
    p = await read();
  }
  if (!p) throw new Error('no tag');
  return { tag: p.tag, face: p.face, tint: p.tint, exam: p.exam, made: !!p.made };
}

/** Two people with the same name are told apart by their IDs; the others need none. */
export function sameNames(people) {
  const n = {}, key = (p) => p.name.normalize('NFKC').toLowerCase();
  for (const p of people) n[key(p)] = (n[key(p)] || 0) + 1;
  return (p) => n[key(p)] > 1;
}

/** null when the path is not one of these. {@code room} says whether this person may be in one more group. */
export async function profile(path, b, x, room) {
  const { db, one, me, now, today, mine, json, bad, GONE, nameProblem } = x;

  if (path === 'profile') {   // reads it; with fields it is changed first
    const was = await profileOf(x, me.id), o = { ...was };
    let name = me.name;
    if (b.name !== undefined) {
      name = cleanName(b.name, 24);
      const wrong = nameProblem(b.name, name, 'yourself');
      if (wrong) return bad(wrong);
    }
    if (b.face !== undefined) { if (!FACES.includes(b.face)) return bad('bad request'); o.face = b.face; }
    if (b.tint !== undefined) { if (!Number.isInteger(b.tint) || b.tint < -1 || b.tint >= TINTS) return bad('bad request'); o.tint = b.tint; }
    if (b.exam !== undefined) { if (b.exam !== '' && !Object.hasOwn(EXAMS, String(b.exam))) return bad('bad request'); o.exam = b.exam; }
    const set = b.name !== undefined || b.face !== undefined || b.tint !== undefined || b.exam !== undefined;
    if (set) {
      if (name !== me.name) await db.prepare('UPDATE people SET name = ? WHERE id = ?').bind(name, me.id).run();
      await db.prepare('UPDATE profiles SET face = ?, tint = ?, exam = ?, made = 1 WHERE person = ?').bind(o.face, o.tint, o.exam, me.id).run();
      await db.prepare('DELETE FROM boards WHERE circle IN (SELECT circle FROM members WHERE person = ?)').bind(me.id).run();
    }
    return json({ ok: true, name, ...o, made: was.made || set });
  }

  if (path === 'invite') {   // by member ID. Whoever sees the code may ask people in, as with the code
    const c = await mine();
    if (!c) return bad(GONE, 404, { gone: true });
    const boss = c.owner === me.id || !!(await role(x, c.id, me.id)).mentor;
    if (!boss && !(await extra(x, c.id)).invite) return bad('Only a mentor or the owner can do that.', 403);
    const tag = tagOf(b.tag);
    const p = tag ? await one(db.prepare('SELECT q.id FROM profiles f JOIN people q ON q.id = f.person WHERE f.tag = ?').bind(tag)) : null;
    if (!p) return bad('Nobody has this member ID. Check it and try again.');
    if (p.id === me.id) return bad('This is your own member ID.');
    if (await one(db.prepare('SELECT 1 AS x FROM members WHERE circle = ? AND person = ?').bind(c.id, p.id))) return bad('This person is in the group already.');
    if ((await one(db.prepare('SELECT COUNT(*) AS n FROM invites WHERE by = ? AND created > ?').bind(me.id, now - DAY_MS))).n >= INVITES_A_DAY) return bad('That is enough for today.');
    // someone who was taken out, who blocked this person, or who has many invitations waiting hears nothing of it, and the answer does not tell
    const t = await ties(x), out = !!(await one(db.prepare('SELECT 1 AS x FROM removed WHERE circle = ? AND person = ?').bind(c.id, p.id)));
    if (out && boss) return bad('This person was removed. Let them back in first, under Removed people.');
    const many = (await one(db.prepare('SELECT COUNT(*) AS n FROM invites WHERE person = ? AND created > ?').bind(p.id, now - KEEP_INVITES))).n >= MOST_WAITING;
    if (!out && !many && !t.gone.has(p.id)) await db.prepare('INSERT INTO invites (circle, person, by, created) VALUES (?, ?, ?, ?) ON CONFLICT(circle, person) DO UPDATE SET by = excluded.by, created = excluded.created').bind(c.id, p.id, me.id, now).run();
    return json({ ok: true });
  }

  if (path === 'invited') {   // the answer to an invitation
    const id = String(b.circle || ''), c = await one(db.prepare('SELECT c.id, c.name, c.size, c.owner AS boss FROM invites i JOIN circles c ON c.id = i.circle WHERE i.circle = ? AND i.person = ? AND i.created > ?').bind(id, me.id, now - KEEP_INVITES));
    const gone = async () => db.prepare('DELETE FROM invites WHERE circle = ? AND person = ?').bind(id, me.id).run();
    if (b.yes !== true) { await gone(); return json({ ok: true }); }
    if (!c || await one(db.prepare('SELECT 1 AS x FROM removed WHERE circle = ? AND person = ?').bind(id, me.id))) return bad('This invitation has ended.');
    if (!(await one(db.prepare('SELECT 1 AS x FROM members WHERE circle = ? AND person = ?').bind(id, me.id)))) {
      const full = await room();
      if (full) return full;
      const r = await db.prepare('INSERT OR IGNORE INTO members (circle, person, joined, score, hours, paused) SELECT ?1, ?2, ?3, ?4, ?5, ?6 WHERE (SELECT COUNT(*) FROM members WHERE circle = ?1) < ?7')
        .bind(id, me.id, today, b.score === false ? 0 : 1, b.hours === false ? 0 : 1, '', c.size).run();
      if (!r.meta || !r.meta.changes) return bad('This circle is full.');
      if (b.live === true) await db.prepare('INSERT OR IGNORE INTO live_share (circle, person) VALUES (?, ?)').bind(id, me.id).run();
      await stale(db, id);
    }
    await gone();
    await db.prepare('DELETE FROM asks WHERE circle = ? AND person = ?').bind(id, me.id).run();
    return json({ ok: true, circle: id, name: c.name });
  }
  return null;
}

/** The invitations that wait for this person. */
export async function invitations(x, t) {
  const { db, all, me, now } = x;
  return (await all(db.prepare('SELECT i.circle, i.by, c.name AS what, p.name, (SELECT COUNT(*) FROM members m WHERE m.circle = i.circle) AS n FROM invites i JOIN circles c ON c.id = i.circle JOIN people p ON p.id = i.by WHERE i.person = ?1 AND i.created > ?2 AND NOT EXISTS (SELECT 1 FROM members m WHERE m.circle = i.circle AND m.person = ?1) ORDER BY i.created DESC LIMIT 6').bind(me.id, now - KEEP_INVITES)))
    .filter(i => !t.gone.has(i.by)).map(i => ({ type: 'invite', id: i.circle, circle: i.circle, by: i.by, name: i.name, text: i.what, n: i.n }));
}

export async function profileForget(x, person) {
  const { db } = x;
  await db.prepare('DELETE FROM profiles WHERE person = ?').bind(person).run();
  await db.prepare('DELETE FROM invites WHERE person = ?1 OR by = ?1').bind(person).run();
  await db.prepare('DELETE FROM study_seen WHERE person = ?').bind(person).run();
}
export const oldInvites = (x) => x.db.prepare('DELETE FROM invites WHERE created < ? OR circle NOT IN (SELECT id FROM circles)').bind(x.now - KEEP_INVITES).run();
