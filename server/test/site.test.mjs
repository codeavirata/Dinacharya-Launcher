// The website (public/): every file it names is there, it loads nothing from another host, it can run under the strict
// content-security policy in public/_headers, the privacy page is the policy, and the Worker leaves the site's pages alone.
import fs from 'node:fs';
import path from 'node:path';
import { handle } from '../src/index.js';

let fails = 0; const ok = (n, v) => { console.log((v ? 'PASS ' : 'FAIL ') + n); if (!v) fails++; };
const root = new URL('..', import.meta.url).pathname;
const pub = path.join(root, 'public');
const read = p => fs.readFileSync(path.join(pub, p), 'utf8');
const walk = d => fs.readdirSync(d, { withFileTypes: true }).flatMap(e => e.isDirectory() ? walk(path.join(d, e.name)) : [path.join(d, e.name)]);
const files = walk(pub).map(f => path.relative(pub, f).split(path.sep).join('/'));

// ---- the files
const pages = files.filter(f => f.endsWith('.html'));
ok('the site has its pages: home, privacy, 404', ['index.html', 'privacy/index.html', '404.html'].every(f => files.includes(f)));
ok('every file is under the 25 MiB a static asset may be, and there are far fewer than 20,000', files.length < 2000 && files.every(f => fs.statSync(path.join(pub, f)).size < 25 * 1024 * 1024));

// every local file a page, the style or the script names exists
const names = [];
for (const f of pages) {
  const t = read(f);
  const dir = path.posix.dirname(f);
  for (const m of t.matchAll(/(?:src|href)="([^"#?]+)"/g)) {
    const u = m[1];
    if (/^(https?:|mailto:|data:)/.test(u)) continue;
    names.push([f, u.startsWith('/') ? u.slice(1) : path.posix.normalize(path.posix.join(dir, u))]);
  }
}
for (const m of read('assets/site.css').matchAll(/url\("([^"]+)"\)/g)) if (!m[1].startsWith('data:')) names.push(['site.css', path.posix.normalize('assets/' + m[1])]);
for (const m of read('assets/site.js').matchAll(/assets\/(?:img|fonts)\/[A-Za-z0-9_\/-]+\.[a-z0-9]+/g)) names.push(['site.js', m[0]]);
const missing = names.filter(([, n]) => n !== '' && !n.endsWith('/') && !files.includes(n));
ok('every file the pages, the styles and the script name exists (' + names.length + ' names)' + (missing.length ? ': MISSING ' + missing.slice(0, 5).map(x => x.join(' -> ')).join('; ') : ''), missing.length === 0);

// ---- nothing from another host is loaded
// www.w3.org only as the name of the SVG namespace: it names a kind of element, nothing is fetched from it
const allowedLinks = ['www.w3.org', 'play.google.com', 'myaccount.google.com', 'policies.google.com', 'codeavirata.github.io', 'dinacharya-invites.codeavirata.workers.dev'];
const text = [...pages.map(read), read('assets/site.js'), read('assets/site.css')];
const hosts = new Set();
for (const t of text) for (const m of t.matchAll(/https?:\/\/([A-Za-z0-9.-]+)/g)) hosts.add(m[1]);
const odd = [...hosts].filter(h => !allowedLinks.includes(h));
ok('the site names no host but Google Play, Google\'s own policy pages, the developer\'s pages and itself' + (odd.length ? ': ' + odd.join(', ') : ''), odd.length === 0);
ok('no page loads a script, style, font or picture from another host',
  pages.every(f => !/<(?:script|link|img|iframe|source)[^>]+(?:src|href)="https?:\/\//.test(read(f).replace(/<a [^>]*>/g, ''))) && !/url\(["']?https?:/.test(read('assets/site.css')));

// ---- it can run under the strict policy
const headers = read('_headers');
const csp = (headers.match(/Content-Security-Policy:\s*(.+)/) || [, ''])[1];
const dir = n => (csp.split(';').map(s => s.trim()).find(s => s.startsWith(n + ' ')) || '');
ok('the policy allows scripts and styles from the site only', dir('script-src') === "script-src 'self'" && dir('style-src') === "style-src 'self'" && dir('default-src') === "default-src 'none'");
ok('the policy forbids framing, forms, a base address and plugins', /frame-ancestors 'none'/.test(csp) && /form-action 'none'/.test(csp) && /base-uri 'none'/.test(csp) && /object-src 'none'/.test(csp));
ok('the other headers are there', /X-Content-Type-Options: nosniff/.test(headers) && /X-Frame-Options: DENY/.test(headers) && /Referrer-Policy: no-referrer/.test(headers) && /Strict-Transport-Security:/.test(headers));
ok('_headers is within the limits (100 rules, 2,000 characters a line)', headers.split('\n').every(l => l.length <= 2000) && headers.split('\n').filter(l => l.startsWith('/')).length <= 100);
ok('no page has a script or style written inside it, or an event attribute (the policy would block them)',
  pages.every(f => { const t = read(f); return !/<script(?![^>]*\ssrc=)[^>]*>/i.test(t) && !/<style[\s>]/i.test(t) && !/\son[a-z]+="/i.test(t); }));
const js = read('assets/site.js');
ok('the script writes no HTML, runs no text as code and sets no style attribute', !/innerHTML|outerHTML|insertAdjacentHTML|document\.write|eval\(|new Function|setAttribute\('style'|cssText/.test(js));

// ---- the privacy page is the policy, and the two places of the site are the same site
{
  const body = fs.readFileSync(path.join(root, '..', 'tools', 'site', 'src', 'privacy-body.html'), 'utf8').trim();
  const strip = t => t.replace(/<h1>[\s\S]*?<\/h1>\s*/, '').replace(/<p class="muted">[\s\S]*?<\/p>\s*/, '');
  ok('the privacy page carries the policy of tools/site/src/privacy-body.html word for word', read('privacy/index.html').includes(strip(body)));
  const docs = fs.readFileSync(path.join(root, '..', 'docs', 'privacy.html'), 'utf8');
  ok('the GitHub Pages copy carries the same policy', docs.includes(strip(body)));
  ok('the policy still says what the app does: ads, usage numbers, Drive, invites, Do Not Disturb', ['AdMob', 'Firebase Analytics', 'drive.appdata', 'invite server', 'Do Not Disturb'].every(w => body.includes(w)));
  ok('the home page does not claim "no ads" or "no trackers" (the free app has ads and counts anonymous events)', !/zero ads|no ads|0 trackers|no trackers|ad-free/i.test(read('index.html')));
  ok('the home page names fifteen languages', (read('index.html').match(/<li lang="/g) || []).length === 15);
  const docsHome = fs.readFileSync(path.join(root, '..', 'docs', 'index.html'), 'utf8');
  ok('GitHub Pages pages use only relative paths (the site sits under a folder name there)', ![docsHome, docs].some(t => /(?:src|href)="\//.test(t)));
  ok('GitHub Pages has the files its pages use', ['site.css', 'site.js', 'img/logo.svg', 'img/google-play-badge.png', 'fonts/lora-regular.woff'].every(f => fs.existsSync(path.join(root, '..', 'docs', 'assets', f))));
}

// ---- the Worker settings
{
  const toml = fs.readFileSync(path.join(root, 'wrangler.toml'), 'utf8');
  const a = toml.indexOf('[assets]');
  const rl = toml.indexOf('# --- rate limits');
  ok('wrangler.toml serves public/ and sits before the part the deploy may cut off', a > 0 && rl > a && /directory = "\.\/public"/.test(toml));
  const first = (toml.match(/run_worker_first = \[([^\]]*)\]/) || [, ''])[1];
  ok('the Worker runs first for the invite calls, the invite links and the health check, and for nothing else', ['"/v1/*"', '"/i/*"', '"/health"'].every(x => first.includes(x)) && first.split(',').length === 3);
  ok('a missing page is the 404 page', /not_found_handling = "404-page"/.test(toml));
}

// ---- the Worker with the site beside it
{
  const asked = [];
  const env = { ASSETS: { fetch: async r => { asked.push(r.method + ' ' + new URL(r.url).pathname); return new Response('page', { status: 200 }); } }, NOW: () => 1_800_000_000_000 };
  const h = await handle(new Request('https://x.test/health'), env);
  ok('/health says the server is up', h.status === 200 && (await h.json()).service === 'dinacharya-invites');
  const p = await handle(new Request('https://x.test/privacy/'), env);
  ok('a page address is handed to the site', p.status === 200 && (await p.text()) === 'page' && asked.includes('GET /privacy/'));
  const hd = await handle(new Request('https://x.test/', { method: 'HEAD' }), env);
  ok('HEAD of the home page is handed to the site', hd.status === 200 && asked.includes('HEAD /'));
  const l = await handle(new Request('https://x.test/i/ABCD2345', { headers: { 'user-agent': 'Chrome' } }), { ...env, DB: { prepare: () => ({ bind: () => ({ run: async () => ({}) }) }) } });
  ok('an invite link still goes to Google Play with the code', l.status === 302 && l.headers.get('location').includes('referrer=invite_ABCD2345'));
  const po = await handle(new Request('https://x.test/v1/code', { method: 'POST', body: 'not json' }), env);
  ok('a POST is never handed to the site', po.status === 400 && !asked.includes('POST /v1/code'));
  const none = await handle(new Request('https://x.test/'), { NOW: env.NOW });
  ok('without the site beside it (a test, wrangler dev with no files) / still says the server is up', none.status === 200 && (await none.json()).ok === true);
}

console.log(fails ? fails + ' FAILED' : 'ALL PASS'); process.exit(fails ? 1 : 0);
