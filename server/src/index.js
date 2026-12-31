// Dinacharya invite server: a tiny Cloudflare Worker with a D1 database.
// A phone gets a personal invite code. A friend who types it in (or installs through the link) redeems it once.
// Both get free Pro days: the friend at once, the inviter when they next ask. The server holds only random ids, one-way hashes and codes.
// No names, emails or phone numbers are stored. A person is recognised by three keys (see who() below), so that deleting and installing
// the app again gives the same code, and a new install cannot be used to redeem a second code.

import { circle } from './circle.js';

export const FRIEND_DAYS = 7;
export const INVITER_DAYS = 7;          // days for each of the first TIER_ONE_COUNT friends
export const TIER_ONE_COUNT = 4;
export const INVITER_DAYS_LATER = 3;    // days for each rewarded friend after that

// Days the inviter earns for their k-th rewarded friend (1-based). The app shows this schedule.
export function rewardDays(k) { return k <= TIER_ONE_COUNT ? INVITER_DAYS : INVITER_DAYS_LATER; }
function sumDays(from, count) { let d = 0; for (let k = from; k < from + count; k++) d += rewardDays(k); return d; }
export const MAX_REWARDED_INVITES = 10;   // per inviter
export const MIN_ACTIVE_MS = 18 * 3600 * 1000;   // a friend's use of the app counts for the inviter only this long after the friend joined (about "two different days")
const CODE_CHARS = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';

const json = (o, status = 200) => new Response(JSON.stringify(o), { status, headers: { 'content-type': 'application/json; charset=utf-8', 'cache-control': 'no-store', 'x-content-type-options': 'nosniff' } });
const bad = (msg, status = 400) => json({ ok: false, error: msg }, status);

export function validDevice(id) { return typeof id === 'string' && /^[A-Za-z0-9-]{16,64}$/.test(id); }
export function normaliseCode(c) { return typeof c === 'string' ? c.trim().toUpperCase().replace(/[^A-Z0-9]/g, '') : ''; }

const HEX64 = /^[0-9a-f]{64}$/;

// One key for one way of recognising a person: "hw" (the phone's own id) and "ac" (the Google account's id), both already hashed by the app
// (64 hex letters; anything else is ignored, never an error), and "dv" (the random id of this install). With ID_PEPPER set (a secret of the Worker)
// the key is a keyed hash of that, so even the database alone says nothing about a phone or an account. Set the secret once and leave it:
// changing it makes every key new.
async function idKey(env, kind, value) {
  if (kind === 'dv' ? !validDevice(value) : !(typeof value === 'string' && HEX64.test(value))) return null;
  const raw = kind + ':' + value;
  if (!env.ID_PEPPER) return raw;
  const enc = new TextEncoder();
  const k = await crypto.subtle.importKey('raw', enc.encode(String(env.ID_PEPPER)), { name: 'HMAC', hash: 'SHA-256' }, false, ['sign']);
  const sig = new Uint8Array(await crypto.subtle.sign('HMAC', k, enc.encode(raw)));
  return kind + ':' + [...sig].map(x => x.toString(16).padStart(2, '0')).join('');
}

// Who is asking. Returns { id, all }: id is the one the person's code and rewards are kept under; all is every id that may be this person
// (to refuse a second invite code, or a person's own code, however they come back). The order of trust: this install's own random id (an
// install the server already knows stays who it was), then the phone's id (a reinstall), then the Google account (another phone).
// A phone that is only known by its random id (from before the keys existed) keeps its code.
// A key not seen before is added, pointing at the person's id, so the next reinstall or the next phone is recognised.
export async function who(db, env, b) {
  const known = [], fresh = [];
  let newInstall = false;
  for (const [kind, value] of [['dv', b.device], ['hw', b.hw], ['ac', b.acct]]) {
    const key = await idKey(env, kind, value);
    if (!key) continue;
    const row = await db.prepare('SELECT device FROM idents WHERE key = ?').bind(key).first();
    if (row) { if (!known.includes(row.device)) known.push(row.device); } else { fresh.push(key); if (kind === 'dv') newInstall = true; }
  }
  let id = known.length ? known[0] : b.device;
  const all = known.slice();
  if (!all.includes(b.device)) all.push(b.device);   // this install's own id is always one of them (it may have rows from before the keys)
  // a phone from before the keys, whose code was made under its random id, stays with that code
  const old = known.length && newInstall ? await db.prepare('SELECT code FROM codes WHERE device = ?').bind(b.device).first() : null;
  if (old) id = b.device;
  for (const key of fresh) {
    try { await db.prepare('INSERT OR IGNORE INTO idents (key, device) VALUES (?, ?)').bind(key, id).run(); } catch (e) { /* the next call tries again */ }
  }
  return { id, all };
}

function newCode() {
  const b = crypto.getRandomValues(new Uint8Array(8));
  let s = '';
  for (const x of b) s += CODE_CHARS[x % CODE_CHARS.length];
  return s;
}

async function body(req, most = 2000) {
  try {
    const t = await req.text();
    if (t.length > most) return null;
    const j = JSON.parse(t);
    return j && typeof j === 'object' ? j : null;
  } catch (e) { return null; }
}

async function codeFor(db, device, now) {
  const row = await db.prepare('SELECT code FROM codes WHERE device = ?').bind(device).first();
  if (row) return row.code;
  for (let i = 0; i < 5; i++) {
    const code = newCode();
    try {
      await db.prepare('INSERT INTO codes (device, code, created) VALUES (?, ?, ?)').bind(device, code, now).run();
      return code;
    } catch (e) {
      const again = await db.prepare('SELECT code FROM codes WHERE device = ?').bind(device).first();
      if (again) return again.code;   // another request made it first; otherwise the code clashed: try a new one
    }
  }
  throw new Error('no code');
}

// Rate limits: Cloudflare's rate-limit bindings (see wrangler.toml), counted per address and route. Nothing is stored by this code.
// A missing or failing limiter never blocks anyone.
async function limited(req, env, binding, route) {
  const l = env[binding];
  if (!l || typeof l.limit !== 'function') return false;
  try {
    const ip = req.headers.get('cf-connecting-ip') || 'unknown';
    const r = await l.limit({ key: route + ':' + ip });
    return !!r && r.success === false;
  } catch (e) { return false; }
}

const PLAY = 'https://play.google.com/store/apps/details?id=app.dinacharya.launcher';

// Where a shared invite link goes: straight to the app's page on Google Play, with the code attached as the install referrer, which Play
// keeps through the install so the app can read it on its first start. Nothing is shown and nothing needs a tap.
export function playUrl(code) {
  return code && code.length === 8 ? PLAY + '&referrer=' + encodeURIComponent('invite_' + code) : PLAY;
}

// The programs that fetch a link to make its preview (WhatsApp, Telegram and the like) are not friends opening it.
export function isBot(ua) {
  return typeof ua === 'string' && /whatsapp|telegrambot|facebookexternalhit|twitterbot|slackbot|discordbot|linkedinbot|skypeuripreview|bot\b|crawler|spider|preview/i.test(ua);
}

// The friend opened the link: count it for that code (only a code that exists; nothing about the friend is kept), then send them on.
// A database that is down must never stop the redirect.
async function openLink(req, env, code, now) {
  if (code.length === 8 && !isBot(req.headers.get('user-agent')) && !(await limited(req, env, 'LIMITER', 'link'))) {
    try {
      await env.DB.prepare('INSERT INTO clicks (code, n, last) SELECT ?, 1, ? WHERE EXISTS (SELECT 1 FROM codes WHERE code = ?) ON CONFLICT(code) DO UPDATE SET n = n + 1, last = ?')
        .bind(code, now, code, now).run();
    } catch (e) { /* the click is not counted; the friend still goes to Play */ }
  }
  return new Response(null, { status: 302, headers: { location: playUrl(code), 'cache-control': 'no-store' } });
}

// ---- the weather for the wallpapers
// The app sends its approximate place, already rounded to a tenth of a degree. It is asked from the Norwegian Meteorological Institute
// (api.met.no, CC BY 4.0) by this server, so the phone's address never reaches them, and it is not written down anywhere here. Their terms ask
// for a name and a contact in the User-Agent, and for answers to be kept for a while: Cloudflare keeps each place for half an hour.
const MET = 'https://api.met.no/weatherapi/locationforecast/2.0/compact';
const MET_AGENT = 'DinacharyaLauncher/1.0 https://dinacharya.codeavirata.in codeavirata.support@gmail.com';

// The word the app knows for a symbol of theirs ("lightrainshowers_day" and the like), or null.
export function skyWord(symbol) {
  const s = typeof symbol === 'string' ? symbol.split('_')[0] : '';
  if (!s) return null;
  if (s.includes('thunder')) return 'thunder';
  if (s.includes('snow') || s.includes('sleet')) return 'snow';
  if (s.includes('rain')) return s.startsWith('heavy') ? 'heavyrain' : 'rain';
  return { clearsky: 'clear', fair: 'fair', partlycloudy: 'fair', cloudy: 'cloudy', fog: 'fog' }[s] || null;
}

// "seconds,word,degrees;..." for the hours from the one going on to a day from now.
export function skyHours(doc, now) {
  const out = [];
  const list = doc && doc.properties && Array.isArray(doc.properties.timeseries) ? doc.properties.timeseries : [];
  for (const h of list) {
    const at = Date.parse(h && h.time);
    if (!(at > now - 3600e3) || at > now + 26 * 3600e3) continue;
    const d = h.data || {};
    const span = d.next_1_hours || d.next_6_hours;
    const word = skyWord(span && span.summary && span.summary.symbol_code);
    const deg = d.instant && d.instant.details ? d.instant.details.air_temperature : NaN;
    if (word && Number.isFinite(deg)) out.push(Math.round(at / 1000) + ',' + word + ',' + deg);
  }
  return out.join(';');
}

async function weather(b, now) {
  const lat = b && b.lat, lon = b && b.lon;
  if (typeof lat !== 'number' || typeof lon !== 'number' || !(Math.abs(lat) <= 90) || !(Math.abs(lon) <= 180)) return bad('bad request');
  try {
    const r = await fetch(MET + '?lat=' + lat.toFixed(1) + '&lon=' + lon.toFixed(1), {
      headers: { 'user-agent': MET_AGENT, accept: 'application/json' },
      cf: { cacheTtlByStatus: { '200-203': 1800, '204-599': 0 }, cacheEverything: true },
      signal: AbortSignal.timeout(8000),
    });
    const hours = r.ok ? skyHours(await r.json(), now) : '';
    if (hours) return json({ ok: true, hours });
  } catch (e) { /* they are down or slow: the app keeps the forecast it has */ }
  return bad('The weather is not available right now.', 503);
}

// ---- the link of a circle
// Opens the app on the circle's code; a phone without the app gets the way to it. Nothing is looked up, so the page says the same for any code.
function circlePage(code) {
  const html = `<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><meta name="robots" content="noindex">
<title>Join a circle in Dinacharya</title><style>:root{color-scheme:light dark}body{margin:0;min-height:100vh;display:grid;place-items:center;font:17px/1.5 system-ui,Roboto,sans-serif;background:#f8f9fe;color:#191c20}
main{max-width:400px;padding:32px 24px;text-align:center}h1{font-weight:500;font-size:28px;line-height:1.25;margin:0 0 8px}p{margin:0 0 20px;color:#44474e}b{display:block;font-size:34px;letter-spacing:.12em;margin:20px 0;font-weight:500}
a{display:block;border-radius:28px;padding:15px;margin-top:12px;text-decoration:none;background:#d6e3ff;color:#00315f;font-weight:500}a.m{background:#0b57d0;color:#fff}@media(prefers-color-scheme:dark){body{background:#111318;color:#e2e2e9}p{color:#c4c6d0}}</style></head>
<body><main><h1>You are invited to a circle</h1><p>Study with people you know, and see who used the week best.</p><b>${code}</b><a class="m" href="dinacharya://circle/${code}">Open in Dinacharya</a><a href="${PLAY}">Get the app</a>
<p style="margin-top:20px">Already have it? Open the Circle tab and type the code.</p></main></body></html>`;
  return new Response(html, { headers: { 'content-type': 'text/html; charset=utf-8', 'cache-control': 'no-store', 'x-content-type-options': 'nosniff', 'referrer-policy': 'no-referrer',
    'content-security-policy': "default-src 'none'; style-src 'unsafe-inline'; base-uri 'none'; form-action 'none'; frame-ancestors 'none'" } });
}

export async function handle(req, env) {
  const url = new URL(req.url);
  const now = typeof env.NOW === 'function' ? env.NOW() : Date.now();
  // The address itself is the website (served from public/ before the Worker runs); /health is for a person or a monitor to see the server is up.
  if (req.method === 'GET' && (url.pathname === '/health' || (url.pathname === '/' && !env.ASSETS))) return json({ ok: true, service: 'dinacharya-invites' });
  const land = req.method === 'GET' ? url.pathname.match(/^\/i\/([A-Za-z0-9-]{1,16})$/) : null;
  if (land) return openLink(req, env, normaliseCode(land[1]), now);
  const join = req.method === 'GET' ? url.pathname.match(/^\/c\/([A-Z0-9]{8})$/) : null;
  if (join) return circlePage(join[1]);
  // Anything else that is only looked at is a page of the site (the Worker runs first only for the routes in wrangler.toml, so this is a safety net).
  if ((req.method === 'GET' || req.method === 'HEAD') && env.ASSETS && typeof env.ASSETS.fetch === 'function') return env.ASSETS.fetch(req);
  if (req.method !== 'POST') return bad('not found', 404);
  const strict = url.pathname === '/v1/redeem' || url.pathname === '/v1/check'   // those that tell whether a code exists
    || url.pathname === '/v1/circle/look' || url.pathname === '/v1/circle/join' || url.pathname === '/v1/circle/signin' || url.pathname === '/v1/circle/invite';
  if (await limited(req, env, strict ? 'STRICT' : 'LIMITER', url.pathname)) return bad('Too many tries. Please wait a minute and try again.', 429);
  if (url.pathname === '/v1/weather') return weather(await body(req), now);   // knows nothing about the person: no device, and nothing is stored
  if (url.pathname.startsWith('/v1/circle/')) {
    const cb = await body(req, 16000);   // a Google token alone can be 2000 letters; the days of someone in ten groups are about 8000
    return cb ? circle(url.pathname.slice(11), cb, req, env, now) : bad('bad request');
  }
  const db = env.DB;
  const b = await body(req);
  if (!b || !validDevice(b.device)) return bad('bad request');
  const me = await who(db, env, b);   // me.id: whose code and rewards these are; me.all: every id that may be this same person

  if (url.pathname === '/v1/code') {
    return json({ ok: true, code: await codeFor(db, me.id, now) });
  }

  // Whether this phone may use this code: the answer is an error sentence, or the code's owner.
  const usable = async () => {
    const code = normaliseCode(b.code);
    if (code.length !== 8) return { error: 'That code is not valid.' };
    const owner = await db.prepare('SELECT device FROM codes WHERE code = ?').bind(code).first();
    if (!owner) return { error: 'That code is not valid.' };
    if (me.all.includes(owner.device)) return { error: 'You cannot use your own code.' };
    for (const id of me.all) {
      const used = await db.prepare('SELECT 1 FROM redemptions WHERE friend = ?').bind(id).first();
      if (used) return { error: 'This phone has already used an invite code.' };
    }
    return { owner };
  };

  if (url.pathname === '/v1/check') {   // the app asks before it offers a code from an install link: nothing is used here
    const u = await usable();
    return u.error ? bad(u.error) : json({ ok: true });
  }

  if (url.pathname === '/v1/redeem') {
    const u = await usable();
    if (u.error) return bad(u.error);
    const owner = u.owner;
    const count = await db.prepare('SELECT COUNT(*) AS n FROM redemptions WHERE inviter = ?').bind(owner.device).first();
    const rewarded = (count ? count.n : 0) < MAX_REWARDED_INVITES;
    try {
      await db.prepare('INSERT INTO redemptions (friend, inviter, rewarded, claimed, created) VALUES (?, ?, ?, -1, ?)')
        .bind(me.id, owner.device, rewarded ? 1 : 0, now).run();
    } catch (e) { return bad('This phone has already used an invite code.'); }
    return json({ ok: true, days: FRIEND_DAYS });
  }

  // claimed: -1 = the friend joined but has not used the app yet, 0 = waiting for the inviter to collect, 1 = paid out.
  // Every statement is a fixed text; the only things that vary are bound values. Nothing a caller sends is ever part of the SQL text.
  const COUNT_SQL = {
    waiting: 'SELECT COUNT(*) AS n FROM redemptions WHERE inviter = ? AND rewarded = 1 AND claimed = 0',
    paid: 'SELECT COUNT(*) AS n FROM redemptions WHERE inviter = ? AND rewarded = 1 AND claimed = 1',
    pending: 'SELECT COUNT(*) AS n FROM redemptions WHERE inviter = ? AND rewarded = 1 AND claimed = -1',
    invited: 'SELECT COUNT(*) AS n FROM redemptions WHERE inviter = ?',
  };
  const count = async (inviter, which) => {
    const r = await db.prepare(COUNT_SQL[which]).bind(inviter).first();
    return r ? r.n : 0;
  };

  if (url.pathname === '/v1/active') {   // the friend's app says the app has really been used on two different days
    let friend = me.id, row = null;
    for (const id of me.all) {   // the friend is found under whichever id they joined with
      row = await db.prepare('SELECT created, claimed FROM redemptions WHERE friend = ?').bind(id).first();
      if (row) { friend = id; break; }
    }
    if (!row || row.claimed !== -1) return json({ ok: true, activated: 0 });   // never joined, or already counted
    // The app counts the days itself, but a phone that is not the app could say it at once: the server only believes it after a gap.
    if (now - row.created < MIN_ACTIVE_MS) return json({ ok: true, activated: 0, early: true });
    const r = await db.prepare('UPDATE redemptions SET claimed = 0 WHERE friend = ? AND claimed = -1').bind(friend).run();
    return json({ ok: true, activated: r && r.meta ? r.meta.changes : 0 });
  }

  if (url.pathname === '/v1/status') {
    const waiting = await count(me.id, 'waiting');
    const paid = await count(me.id, 'paid');
    const pending = await count(me.id, 'pending');
    const invited = await count(me.id, 'invited');
    return json({ ok: true, waiting, pending, days: sumDays(paid + 1, waiting), invited, max: MAX_REWARDED_INVITES,
      tiers: { first: TIER_ONE_COUNT, firstDays: INVITER_DAYS, laterDays: INVITER_DAYS_LATER } });
  }

  if (url.pathname === '/v1/claim') {
    const paid = await count(me.id, 'paid');
    const r = await db.prepare('UPDATE redemptions SET claimed = 1 WHERE inviter = ? AND rewarded = 1 AND claimed = 0').bind(me.id).run();
    const n = r && r.meta ? r.meta.changes : 0;
    return json({ ok: true, claimed: n, days: sumDays(paid + 1, n) });
  }

  return bad('not found', 404);
}

export default {
  async fetch(req, env) {
    try { return await handle(req, env); } catch (e) { return bad('server error', 500); }
  },
};
