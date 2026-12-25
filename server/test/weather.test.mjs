// The weather route: what it asks, what it answers, and that it takes and keeps nothing else.
import { handle, skyWord, skyHours } from '../src/index.js';
let fails = 0;
const ok = (what, good) => { console.log((good ? 'PASS ' : 'FAIL ') + what); if (!good) fails++; };
const NOW = Date.parse('2026-12-24T09:50:00Z');
const hour = (t, symbol, deg, six) => ({ time: t, data: { instant: { details: { air_temperature: deg } }, [six ? 'next_6_hours' : 'next_1_hours']: { summary: { symbol_code: symbol } } } });
const doc = { properties: { timeseries: [hour('2026-12-24T08:00:00Z', 'fog', 9), hour('2026-12-24T09:00:00Z', 'lightrainshowers_day', 19.6), hour('2026-12-24T10:00:00Z', 'heavyrainandthunder', 18),
  hour('2026-12-24T11:00:00Z', 'lava', 18), hour('2026-12-24T12:00:00Z', 'cloudy', 17.2, true), hour('2026-12-27T12:00:00Z', 'cloudy', 17)] } };

ok('every kind of symbol has its word', skyWord('clearsky_night') === 'clear' && skyWord('partlycloudy_day') === 'fair' && skyWord('cloudy') === 'cloudy' && skyWord('fog') === 'fog'
  && skyWord('heavysnowshowers_day') === 'snow' && skyWord('lightsleet') === 'snow' && skyWord('heavyrain') === 'heavyrain' && skyWord('rainandthunder') === 'thunder');
ok('an unknown one has none', skyWord('lava') === null && skyWord(undefined) === null && skyWord('constructor') !== 'clear');
ok('the hours from now to a day ahead, and nothing else', skyHours(doc, NOW) === '1798102800,lightrain'.replace('lightrain', 'rain') + ',19.6;1798106400,thunder,18;1798113600,cloudy,17.2');
ok('a document of another shape gives nothing', skyHours({}, NOW) === '' && skyHours(null, NOW) === '');

const real = globalThis.fetch;
let asked = [];
const env = { NOW: () => NOW, DB: new Proxy({}, { get() { throw new Error('the database was touched'); } }) };
const post = (b) => handle(new Request('https://x.test/v1/weather', { method: 'POST', headers: { 'content-type': 'application/json', 'cf-connecting-ip': '203.0.113.9' }, body: typeof b === 'string' ? b : JSON.stringify(b) }), env);
globalThis.fetch = async (url, init) => { asked.push([String(url), init]); return new Response(JSON.stringify(doc), { status: 200 }); };
let r = await post({ lat: 28.6139, lon: 77.209 });
let j = await r.json();
ok('a place gets its hours', r.status === 200 && j.ok === true && j.hours.startsWith('1798102800,rain,19.6;'));
ok('the place is rounded again before it is passed on', asked[0][0] === 'https://api.met.no/weatherapi/locationforecast/2.0/compact?lat=28.6&lon=77.2');
ok('the request says who asks, and not who the person is', /DinacharyaLauncher.*@/.test(asked[0][1].headers['user-agent']) && !JSON.stringify(asked[0]).includes('203.0.113.9'));
ok('the answer is kept for a while', asked[0][1].cf.cacheEverything === true && asked[0][1].cf.cacheTtlByStatus['200-203'] === 1800);
asked = [];
for (const b of [{}, { lat: '28', lon: 77 }, { lat: 91, lon: 0 }, { lat: 0, lon: 181 }, { lat: null, lon: null }, 'nonsense']) {
  r = await post(b);
  ok('refused: ' + JSON.stringify(b), r.status === 400);
}
ok('and none of those were asked for', asked.length === 0);
globalThis.fetch = async () => new Response('no', { status: 429 });
ok('when they say no, so does the server', (await post({ lat: 1, lon: 1 })).status === 503);
globalThis.fetch = async () => { throw new Error('down'); };
ok('and when they are down', (await post({ lat: 1, lon: 1 })).status === 503);
globalThis.fetch = real;
console.log(fails ? fails + ' FAILS' : 'ALL PASS');
process.exit(fails ? 1 : 0);
