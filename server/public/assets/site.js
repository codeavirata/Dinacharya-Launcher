/* Dinacharya website: the menu, the example day (the ring in the hero and the phone you can drag through a day), the contents list of the privacy page, and a gentle reveal on scroll. No network calls, no HTML written from strings. */
(function () {
  'use strict';
  var doc = document;
  var $ = function (id) { return doc.getElementById(id); };
  var reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var SVGNS = 'http://www.w3.org/2000/svg';

  // ------------------------------------------------------------------ the example day
  // Times are minutes after midnight. "Quiet sleep" runs past midnight: 23:00 to 06:00.
  var RINGS = { ring: 'Ring', vibrate: 'Vibrate', silent: 'Silent', dnd: 'Do Not Disturb' };
  var APPS = ['Social', 'Video', 'Games', 'Messages', 'Notes', 'Phone'];
  var SLOTS = [
    { id: 'sleep', name: 'Quiet sleep', short: 'Sleep', start: 23 * 60, end: 6 * 60, color: '#5B6B9A', ring: 'dnd',
      apps: ['shut', 'shut', 'shut', 'shut', 'shut', 'open'],
      what: 'Quiet mode puts the phone on Do Not Disturb, and a lock closes the distracting apps until the wake-up alarm. Calls and emergency calls are never blocked.',
      foot: 'The wake-up alarm keeps ringing until you start the day.' },
    { id: 'morning', name: 'Morning routine', short: 'Morning', start: 6 * 60, end: 9 * 60, color: '#E8B268', ring: 'ring',
      apps: ['wait', 'wait', 'wait', 'open', 'open', 'open'],
      what: 'The wake-up alarm ends when you tap Start. Social, video and game apps wait a few seconds before they open, so you choose them instead of reaching for them.',
      foot: 'Every pause is counted in your report: went back, or opened anyway.' },
    { id: 'work', name: 'Deep work', short: 'Deep work', start: 9 * 60, end: 13 * 60, color: '#2D6A4F', ring: 'vibrate',
      apps: ['shut', 'shut', 'shut', 'open', 'open', 'open'],
      what: 'A lock closes the Social, Video and Games groups while a Deep work slot is on, and Quiet mode sets the ringer to vibrate. Messages, Notes and the phone stay open.',
      foot: 'An ordinary lock can be broken with a wait and a typed sentence. A strict lock cannot.' },
    { id: 'lunch', name: 'Lunch and recharge', short: 'Lunch', start: 13 * 60, end: 15 * 60, color: '#C9A24B', ring: 'ring',
      apps: ['open', 'open', 'open', 'open', 'open', 'open'],
      what: 'A meal slot has no locks and the phone rings as usual. The slot still has an alarm that asks what you will do next.',
      foot: 'Finish early asks what comes next: the next slot, a break, or something new.' },
    { id: 'library', name: 'Library study', short: 'Library', start: 15 * 60, end: 18 * 60, color: '#8B6FD6', ring: 'silent',
      apps: ['shut', 'shut', 'shut', 'wait', 'open', 'open'],
      what: 'Library mode is on: every alarm of the app only vibrates, with no sound. The distracting groups are locked, and Messages waits a few seconds before it opens.',
      foot: 'Library mode can switch itself on at fixed hours on the days you choose.' },
    { id: 'walk', name: 'Evening walk', short: 'Walk', start: 18 * 60, end: 21 * 60, color: '#3A9D95', ring: 'ring',
      apps: ['wait', 'open', 'open', 'open', 'open', 'open'],
      what: 'A lighter slot: nothing is locked and social apps wait a few seconds. In Pro, the report shows when you picked up the phone during the slot.',
      foot: 'Slots can be moved, resized and given a note. Sleep takes up the slack.' },
    { id: 'wind', name: 'Wind down', short: 'Wind down', start: 21 * 60, end: 23 * 60, color: '#B5686F', ring: 'vibrate',
      apps: ['shut', 'wait', 'shut', 'open', 'open', 'open'],
      what: 'The evening lock closes social apps and games, and video waits a few seconds, so the day ends before the screen does.',
      foot: 'At bedtime the app asks when you are really going to sleep.' }
  ];
  var PRESETS = ['morning', 'work', 'lunch', 'library', 'walk', 'wind', 'sleep'];

  function slotAt(t) {
    for (var i = 0; i < SLOTS.length; i++) {
      var s = SLOTS[i];
      if (s.start < s.end ? (t >= s.start && t < s.end) : (t >= s.start || t < s.end)) return s;
    }
    return SLOTS[0];
  }
  function length(s) { return s.end > s.start ? s.end - s.start : s.end + 1440 - s.start; }
  function into(s, t) { return t >= s.start ? t - s.start : t + 1440 - s.start; }
  function pad(n) { return (n < 10 ? '0' : '') + n; }
  function clock(t) { return pad(Math.floor(t / 60) % 24) + ':' + pad(t % 60); }
  function left(s, t) {
    var m = length(s) - into(s, t);
    var h = Math.floor(m / 60), r = m % 60;
    var parts = [];
    if (h) parts.push(h + ' h');
    if (r || !h) parts.push(r + ' min');
    return 'ends in ' + parts.join(' ');
  }
  function nowMinutes() { var d = new Date(); return d.getHours() * 60 + d.getMinutes(); }
  function el(tag, cls, text) { var e = doc.createElement(tag); if (cls) e.className = cls; if (text != null) e.textContent = text; return e; }
  function svg(tag, attrs) { var e = doc.createElementNS(SVGNS, tag); for (var k in attrs) e.setAttribute(k, attrs[k]); return e; }

  // ------------------------------------------------------------------ the ring in the hero
  var ring = $('hero-ring');
  function point(t, r) {
    var a = (t / 1440) * Math.PI * 2 - Math.PI / 2;
    return [110 + r * Math.cos(a), 110 + r * Math.sin(a)];
  }
  function arc(from, to, r) {
    var a = point(from, r), b = point(to, r);
    var large = (to - from) > 720 ? 1 : 0;
    return 'M' + a[0].toFixed(2) + ' ' + a[1].toFixed(2) + ' A' + r + ' ' + r + ' 0 ' + large + ' 1 ' + b[0].toFixed(2) + ' ' + b[1].toFixed(2);
  }
  var hand = null, hub = null;
  function drawRing() {
    if (!ring) return;
    SLOTS.forEach(function (s) {
      var parts = s.start < s.end ? [[s.start, s.end]] : [[s.start, 1440], [0, s.end]];
      parts.forEach(function (p) {
        var path = svg('path', { 'class': 'arc', stroke: s.color, d: arc(p[0] + 4, p[1] - 4, 92) });
        ring.appendChild(path);
      });
    });
    [0, 360, 720, 1080].forEach(function (t) {
      var a = point(t, 80), b = point(t, 104);
      ring.appendChild(svg('line', { 'class': 'tick', x1: a[0], y1: a[1], x2: b[0], y2: b[1] }));
    });
    hand = svg('line', { 'class': 'hand', x1: 110, y1: 110, x2: 110, y2: 110 });
    hub = svg('circle', { 'class': 'hub', cx: 110, cy: 18, r: 8 });
    ring.appendChild(hand);
    ring.appendChild(hub);
  }
  function drawLegend() {
    var ul = $('hero-legend');
    if (!ul) return;
    SLOTS.slice(1).concat(SLOTS.slice(0, 1)).forEach(function (s) {
      var li = el('li');
      var sw = el('i'); sw.style.background = s.color;
      li.appendChild(sw);
      li.appendChild(el('span', '', s.short));
      li.appendChild(el('span', 'mono', clock(s.start)));
      ul.appendChild(li);
    });
  }
  function updateHero() {
    if (!ring) return;
    var t = nowMinutes(), s = slotAt(t);
    var a = point(t, 70), b = point(t, 92), c = point(t, 110);
    if (hand) { hand.setAttribute('x1', a[0].toFixed(2)); hand.setAttribute('y1', a[1].toFixed(2)); hand.setAttribute('x2', c[0].toFixed(2)); hand.setAttribute('y2', c[1].toFixed(2)); }
    if (hub) { hub.setAttribute('cx', b[0].toFixed(2)); hub.setAttribute('cy', b[1].toFixed(2)); }
    $('hero-time').textContent = clock(t);
    $('hero-slot').textContent = s.name;
    $('hero-left').textContent = left(s, t);
  }

  // ------------------------------------------------------------------ the phone you can drag through a day
  var slider = $('time-slider');
  var tabs = $('slot-tabs');
  var tabButtons = {};
  function setupSim() {
    if (!slider || !tabs) return;
    PRESETS.forEach(function (id) {
      var s = SLOTS.filter(function (x) { return x.id === id; })[0];
      var b = el('button');
      b.type = 'button';
      b.setAttribute('data-testid', 'slot-tab-' + id);
      b.setAttribute('aria-pressed', 'false');
      b.appendChild(el('span', 'mono', clock(s.start)));
      b.appendChild(doc.createTextNode(s.short));
      b.addEventListener('click', function () { slider.value = String(s.start); showTime(parseInt(slider.value, 10)); });
      tabs.appendChild(b);
      tabButtons[id] = b;
    });
    slider.addEventListener('input', function () { showTime(parseInt(slider.value, 10)); });
    var now = $('sim-now');
    if (now) now.addEventListener('click', function () { var t = Math.min(1435, Math.round(nowMinutes() / 5) * 5); slider.value = String(t); showTime(t); });
    var t0 = Math.min(1435, Math.round(nowMinutes() / 5) * 5);
    slider.value = String(t0);
    showTime(t0);
  }
  function showTime(t) {
    var s = slotAt(t);
    var phone = $('phone');
    phone.setAttribute('data-slot', s.id);
    $('slider-out').textContent = clock(t);
    $('ph-time').textContent = clock(t);
    var rg = $('ph-ring'); rg.textContent = RINGS[s.ring];
    $('ph-badge').textContent = s.name;
    $('ph-count').textContent = left(s, t);
    var pct = Math.round(into(s, t) / length(s) * 100);
    $('ph-bar').style.width = pct + '%';
    $('ph-pct').textContent = pct + '%';
    $('ph-gauge').style.strokeDashoffset = String(100 - pct);
    $('sim-what').textContent = s.what;
    $('ph-foot').textContent = s.foot;
    slider.setAttribute('aria-valuetext', clock(t) + ', ' + s.name);
    var ul = $('ph-apps');
    while (ul.firstChild) ul.removeChild(ul.firstChild);
    APPS.forEach(function (name, i) {
      var st = s.apps[i];
      var li = el('li', st === 'open' ? '' : st);
      li.appendChild(el('span', 'dot'));
      var box = el('span');
      box.appendChild(doc.createTextNode(name));
      if (st === 'shut') box.appendChild(el('small', '', 'locked'));
      if (st === 'wait') box.appendChild(el('small', '', 'short pause first'));
      li.appendChild(box);
      ul.appendChild(li);
    });
    PRESETS.forEach(function (id) { tabButtons[id].setAttribute('aria-pressed', id === s.id ? 'true' : 'false'); });
  }

  // ------------------------------------------------------------------ menu
  var burger = doc.querySelector('.burger');
  var drawer = $('drawer');
  function menu(open) {
    if (!burger || !drawer) return;
    burger.setAttribute('aria-expanded', open ? 'true' : 'false');
    burger.setAttribute('aria-label', open ? 'Close the menu' : 'Open the menu');
    drawer.hidden = !open;
  }
  if (burger && drawer) {
    burger.addEventListener('click', function () { menu(drawer.hidden); });
    drawer.addEventListener('click', function (e) { if (e.target.tagName === 'A') menu(false); });
    doc.addEventListener('keydown', function (e) { if (e.key === 'Escape') menu(false); });
  }

  // ------------------------------------------------------------------ which section is on screen (the menu on the home page, the contents list on the privacy page)
  function watch(links) {
    var pairs = [];
    links.forEach(function (a) {
      var h = a.getAttribute('href');
      var i = h ? h.indexOf('#') : -1;
      if (i < 0) return;
      if (h.charAt(0) !== '#' && h.slice(0, i) !== '' && h.slice(0, i) !== location.pathname.split('/').pop()) return;
      var target = $(h.slice(i + 1));
      if (target) pairs.push([a, target]);
    });
    if (!pairs.length) return;
    function update() {
      var y = window.scrollY + 140, cur = null;
      pairs.forEach(function (p) { if (p[1].getBoundingClientRect().top + window.scrollY <= y) cur = p[0]; });
      pairs.forEach(function (p) { if (p[0] === cur) p[0].setAttribute('aria-current', 'true'); else p[0].removeAttribute('aria-current'); });
    }
    window.addEventListener('scroll', update, { passive: true });
    update();
  }
  watch([].slice.call(doc.querySelectorAll('.links a')));
  watch([].slice.call(doc.querySelectorAll('.toc a')));

  // ------------------------------------------------------------------ start
  drawRing();
  drawLegend();
  updateHero();
  setupSim();
  if (ring) window.setInterval(updateHero, 30000);

  if (!reduce && 'IntersectionObserver' in window) {
    doc.documentElement.className += ' js';
    var io = new IntersectionObserver(function (entries) {
      entries.forEach(function (en) { if (en.isIntersecting) { en.target.classList.add('in'); io.unobserve(en.target); } });
    }, { rootMargin: '0px 0px -8% 0px' });
    [].slice.call(doc.querySelectorAll('.fc, .card, .steps li, .langs li, .faq-list details')).forEach(function (n, i) {
      if (n.getBoundingClientRect().top < window.innerHeight) return;   // already in view: leave it alone
      n.classList.add('rv');
      n.style.transitionDelay = ((i % 4) * 60) + 'ms';
      io.observe(n);
    });
  }
})();
