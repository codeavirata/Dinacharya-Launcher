/* Dinacharya Minimalist Launcher: the website's script.
   Everything here only adds to a page that already reads well without it: the day bar's now-line, the phone that stays beside the words,
   a home screen you can run on your own clock, and ten small working copies of the app's own rules. The numbers and words come from the
   app (assets/data.js is made from its sources). Plain script, no libraries. */
(function () {
  'use strict';

  var DATA = window.DINA || { days: [], langs: [] };
  var doc = document;
  var root = doc.documentElement;
  var reduce = false;
  try { reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches; } catch (e) { /* older browser */ }
  var wideMq = null;
  try { wideMq = window.matchMedia('(min-width: 1000px)'); } catch (e) { /* older browser */ }
  function isWide() { return !!(wideMq && wideMq.matches); }

  // ---------------------------------------------------------------- small helpers
  function $(s, r) { return (r || doc).querySelector(s); }
  function $$(s, r) { return Array.prototype.slice.call((r || doc).querySelectorAll(s)); }
  function h(tag, a, kids) {
    var e = doc.createElement(tag);
    if (a) {
      Object.keys(a).forEach(function (k) {
        var v = a[k];
        if (v === null || v === undefined || v === false) return;
        if (k === 'class') e.className = v;
        else if (k === 'text') e.textContent = v;
        else if (k === 'style') {
          Object.keys(v).forEach(function (p) {
            if (p.charAt(0) === '-') e.style.setProperty(p, v[p]); else e.style[p] = v[p];
          });
        } else if (k.slice(0, 2) === 'on' && typeof v === 'function') e.addEventListener(k.slice(2), v);
        else e.setAttribute(k, v === true ? '' : v);
      });
    }
    (kids || []).forEach(function (c) {
      if (c === null || c === undefined || c === false) return;
      e.appendChild(typeof c === 'string' ? doc.createTextNode(c) : c);
    });
    return e;
  }
  function clear(e) { while (e.firstChild) e.removeChild(e.firstChild); }
  function clamp(v, lo, hi) { return Math.max(lo, Math.min(hi, v)); }
  function wrap(m) { return ((m % 1440) + 1440) % 1440; }
  function pad(n) { return n < 10 ? '0' + n : '' + n; }
  /** 10:42 am, or 10:42 when {@code bare}. */
  function t12(min, bare) {
    var m = wrap(Math.round(min)), hh = Math.floor(m / 60), mm = m % 60;
    return ((hh % 12) || 12) + ':' + pad(mm) + (bare ? '' : (hh >= 12 ? ' pm' : ' am'));
  }
  function ampm(min) { return wrap(min) >= 720 ? 'pm' : 'am'; }
  /** 1h 43m, 2h, 15 min. */
  function dur(m) {
    var hh = Math.floor(m / 60), r = m % 60;
    if (hh && r) return hh + 'h ' + pad(r) + 'm';
    if (hh) return hh + 'h';
    return r + ' min';
  }
  function nowMin() { var d = new Date(); return d.getHours() * 60 + d.getMinutes(); }
  var KIND = {
    task: { name: 'Task', c: 'var(--k-task)' },
    rest: { name: 'Rest', c: 'var(--k-rest)' },
    meal: { name: 'Meal', c: 'var(--k-meal)' },
    personal: { name: 'Personal', c: 'var(--k-personal)' },
    sleep: { name: 'Sleep', c: 'var(--k-sleep)' }
  };
  function layout(day, slots) {
    var t = day.wake, out = [];
    (slots || day.slots).forEach(function (s, i) {
      out.push({ i: i, k: s.k, t: s.t, m: s.m, s: s.s, start: t, end: t + s.m });
      t += s.m;
    });
    return out;
  }
  function slotAt(L, wake, min) {
    var off = wrap(min - wake);
    for (var i = 0; i < L.length; i++) {
      if (off >= L[i].start - wake && off < L[i].end - wake) return i;
    }
    return 0;
  }
  function stepper(opts) {
    // opts: value, min, max, step, show(v), onchange(v), label
    var out = h('output', { 'aria-live': 'off' });
    var val = opts.value;
    function paint() { out.textContent = opts.show(val); }
    function change(d) {
      var nv = clamp(val + d * opts.step, opts.min, opts.max);
      if (nv === val) return;
      val = nv; paint(); opts.onchange(val);
    }
    paint();
    var box = h('span', { class: 'stepper', role: 'group', 'aria-label': opts.label }, [
      h('button', { type: 'button', 'aria-label': 'Less: ' + opts.label, text: '−', onclick: function () { change(-1); } }),
      out,
      h('button', { type: 'button', 'aria-label': 'More: ' + opts.label, text: '+', onclick: function () { change(1); } })
    ]);
    box.get = function () { return val; };
    box.set = function (v) { val = clamp(v, opts.min, opts.max); paint(); };
    return box;
  }
  function chipRow(items, current, onpick, label) {
    var row = h('div', { class: 'chips', role: 'group', 'aria-label': label || '' });
    var btns = items.map(function (it) {
      var b = h('button', { type: 'button', class: 'chip', 'aria-pressed': it.id === current ? 'true' : 'false', text: it.label, onclick: function () {
        btns.forEach(function (x) { x.setAttribute('aria-pressed', x === b ? 'true' : 'false'); });
        onpick(it.id);
      } });
      return b;
    });
    btns.forEach(function (b) { row.appendChild(b); });
    row.setPressed = function (id) {
      btns.forEach(function (b, i) { b.setAttribute('aria-pressed', items[i].id === id ? 'true' : 'false'); });
    };
    return row;
  }
  function seg(k, text, m, extra) {
    var cls = 'seg' + (extra ? ' ' + extra : '');
    return h('span', { class: cls, style: { flexGrow: m, flexBasis: 0, '--c': KIND[k].c }, text: text || '' });
  }

  // ---------------------------------------------------------------- the home screen you can run (hero)
  var live = { day: 0, now: nowMin(), following: true, timer: 0, playing: 0 };
  var poster = $('#poster');

  function renderPoster() {
    if (!poster || !DATA.days.length) return;
    var day = DATA.days[live.day];
    var L = layout(day);
    var idx = slotAt(L, day.wake, live.now);
    var off = wrap(live.now - day.wake);
    var cur = L[idx];
    var curStart = cur.start - day.wake;
    var firstTask = null, bed = null;
    L.forEach(function (s) {
      if (!firstTask && s.k === 'task') firstTask = s.start;
      if (s.k === 'sleep') bed = s.start;
    });
    var lo = clamp(idx - 4, 0, Math.max(0, L.length - 11));
    var hi = Math.min(L.length, lo + 11);
    var d = new Date();
    var weekday = d.toLocaleDateString('en-GB', { weekday: 'long' });
    var month = d.toLocaleDateString('en-GB', { month: 'long' }) + ' ' + d.getFullYear();

    var rows = [];
    for (var i = lo; i < hi; i++) {
      var s = L[i];
      var cls = 'p-row' + (i < idx ? ' past' : '') + (i === idx ? ' is-now' : '');
      var card;
      if (i === idx) {
        var left = cur.m - (off - curStart);
        var pct = clamp(((off - curStart) / cur.m) * 100, 0, 100);
        card = h('div', { class: 'p-card' }, [
          h('div', { class: 'p-name', text: s.t }),
          h('div', { class: 'p-now' }, [h('span', { text: t12(s.start, true) + ' – ' + t12(s.end) }), h('span', { text: dur(left) + ' left' })]),
          h('div', { class: 'p-bar' }, [h('b', { style: { width: pct + '%' } })])
        ]);
      } else {
        card = h('div', { class: 'p-card' }, [h('span', { class: 'p-name', text: s.t }), h('span', { class: 'p-len', text: dur(s.m) })]);
      }
      rows.push(h('li', { class: cls, style: { '--c': KIND[s.k].c } }, [
        h('span', { class: 'p-t' }, [t12(s.start, true), h('small', { text: ampm(s.start) })]),
        h('span', { class: 'p-dot' }),
        card
      ]));
    }
    clear(poster);
    poster.appendChild(h('div', { class: 'p-top' }, [
      h('div', { class: 'p-time' }, [t12(live.now, true), h('small', { text: ampm(live.now) })]),
      h('div', { class: 'p-date' }, [h('b', { text: weekday }), h('span', { text: '' + d.getDate() }), h('em', { text: month })])
    ]));
    poster.appendChild(h('div', { class: 'p-facts' }, [
      h('span', {}, ['Wake ', h('b', { text: t12(day.wake) })]),
      h('span', {}, ['First task ', h('b', { text: firstTask === null ? '-' : t12(firstTask) })]),
      h('span', {}, ['Bed ', h('b', { text: bed === null ? '-' : t12(bed) })])
    ]));
    poster.appendChild(h('ul', { class: 'p-list' }, rows));
    poster.appendChild(h('div', { class: 'p-hint', text: 'Swipe up: all apps · Tap: dashboard · Hold: settings' }));

    var clockEl = $('#live-clock'); if (clockEl) clockEl.textContent = t12(live.now, true);
    var out = $('#live-out'); if (out) out.textContent = t12(live.now);
    var range = $('#live-range'); if (range && +range.value !== live.now) range.value = live.now;

    var note = $('#live-note');
    if (note) {
      var next = L[(idx + 1) % L.length];
      var txt;
      if (cur.k === 'sleep') txt = 'It is ' + t12(live.now) + '. The slot is Sleep, until ' + t12(cur.end) + '. Nothing else is on the screen.';
      else txt = 'It is ' + t12(live.now) + '. You are in ' + cur.t + ', with ' + dur(cur.m - (off - curStart)) + ' left. Next is ' + next.t + ' at ' + t12(next.start) + '.';
      if (live.following) txt += ' This is your own clock.';
      note.textContent = txt;
    }
    var reset = $('#live-reset'); if (reset) reset.hidden = live.following;
  }

  function initHero() {
    if (!poster || !DATA.days.length) return;
    var chips = $('#live-chips');
    var items = DATA.days.map(function (d, i) { return { id: i, label: d.chip }; });
    if (chips) {
      var row = chipRow(items, 0, function (id) { live.day = id; renderPoster(); }, 'Choose a day to start from');
      while (row.firstChild) chips.appendChild(row.firstChild);
      // keep the pressed state in step with the picks (the row's own handler does that for its own buttons)
    }
    var range = $('#live-range');
    if (range) {
      range.addEventListener('input', function () {
        stopPlay();
        live.following = false;
        live.now = +range.value;
        renderPoster();
      });
    }
    var reset = $('#live-reset');
    if (reset) reset.addEventListener('click', function () { stopPlay(); live.following = true; live.now = nowMin(); renderPoster(); });
    var ctl = $('.live-controls');
    if (ctl && !reduce) {
      var play = h('button', { type: 'button', class: 'link-btn', id: 'live-play', text: 'Play the day' });
      play.addEventListener('click', function () { if (live.playing) stopPlay(); else startPlay(play); });
      ctl.appendChild(play);
    }
    live.timer = setInterval(function () {
      if (live.following && !live.playing) { var n = nowMin(); if (n !== live.now) { live.now = n; renderPoster(); } }
    }, 15000);
    renderPoster();
  }
  function startPlay(btn) {
    var day = DATA.days[live.day];
    live.following = false;
    var start = day.wake, t0 = performance.now();
    btn.textContent = 'Stop';
    live.playing = requestAnimationFrame(function tick(t) {
      var el = (t - t0) / 1000;
      var m = Math.floor(start + el * 100);
      if (m - start >= 1440) { stopPlay(); return; }
      var w = wrap(m);
      if (w !== live.now) { live.now = w; renderPoster(); }
      live.playing = requestAnimationFrame(tick);
    });
  }
  function stopPlay() {
    if (live.playing) cancelAnimationFrame(live.playing);
    live.playing = 0;
    var b = $('#live-play'); if (b) b.textContent = 'Play the day';
  }

  // ---------------------------------------------------------------- the day bar: where you are in the day
  var chapters = $$('[data-start]');
  var segs = $$('.bar-slots li');
  var links = $$('.bar-slots a');
  var nowEl = $('#now'), nowTime = $('#now-time');
  var barEl = $('#bar');
  var ticking = false;

  function barUpdate() {
    ticking = false;
    if (!nowEl || !chapters.length || segs.length !== chapters.length) return;
    var bar = $('.daybar');
    var barH = bar ? bar.offsetHeight : 64;
    var y = barH + (window.innerHeight - barH) * 0.34;
    var cur = -1, p = 0;
    for (var i = 0; i < chapters.length; i++) {
      var r = chapters[i].getBoundingClientRect();
      if (r.top <= y && r.bottom > y) { cur = i; p = clamp((y - r.top) / r.height, 0, 1); break; }
    }
    var first = chapters[0].getBoundingClientRect();
    var last = chapters[chapters.length - 1].getBoundingClientRect();
    if (cur < 0 && last.bottom <= y) { cur = chapters.length - 1; p = 1; }
    if (cur < 0) {
      nowEl.classList.remove('on');
      links.forEach(function (a) { a.removeAttribute('aria-current'); });
      return;
    }
    var s = segs[cur];
    var x = s.offsetLeft + p * s.offsetWidth;
    nowEl.style.transform = 'translateX(' + x.toFixed(1) + 'px)';
    nowEl.classList.add('on');
    var start = +chapters[cur].getAttribute('data-start'), end = +chapters[cur].getAttribute('data-end');
    if (nowTime) nowTime.textContent = t12(start + p * (end - start));
    links.forEach(function (a, k) { if (k === cur) a.setAttribute('aria-current', 'true'); else a.removeAttribute('aria-current'); });
    void first;
  }
  function onScroll() { if (!ticking) { ticking = true; requestAnimationFrame(frame); } }

  // ---------------------------------------------------------------- the phone beside the words
  var stages = [];

  function wrapShots() {
    $$('figure.shots').forEach(function (fig) {
      var imgs = $$('img', fig);
      imgs.forEach(function (img, n) {
        var box = h('div', { class: 'shot' });
        fig.insertBefore(box, img);
        box.appendChild(img);
        var cap = img.getAttribute('data-caption');
        if (cap) box.appendChild(h('p', { class: 'cap', text: cap }));
        img.setAttribute('tabindex', '0');
        img.setAttribute('role', 'button');
        img.addEventListener('click', function () { openLightbox(imgs, n); });
        img.addEventListener('keydown', function (ev) { if (ev.key === 'Enter' || ev.key === ' ') { ev.preventDefault(); openLightbox(imgs, n); } });
      });
    });
  }

  function buildStages() {
    $$('section.chapter').forEach(function (sec) {
      var stageEl = $('.stage', sec);
      if (!stageEl) return;
      var steps = $$('.step', sec);
      var items = [];
      steps.forEach(function (st, si) {
        $$('.shots img', st).forEach(function (img) {
          items.push({ src: img.getAttribute('src'), alt: img.getAttribute('alt') || '', cap: img.getAttribute('data-caption') || '', tone: img.getAttribute('data-tone') || 'dark', step: si, el: null });
        });
      });
      if (!items.length) return;
      var screen = h('div', { class: 'screen', 'data-tone': 'dark' }, [
        h('div', { class: 'statusbar', 'aria-hidden': 'true' }, [h('span', { text: '10:42' }), h('span', { class: 'sb-icons' }, [h('i'), h('i'), h('i')])])
      ]);
      items.forEach(function (it, n) {
        it.el = h('img', { alt: it.alt, width: 600, height: 1333, decoding: 'async', 'aria-hidden': 'true' });
        it.el.setAttribute('data-n', n);
        screen.insertBefore(it.el, screen.firstChild);
      });
      var tap = h('span', { class: 'tap-hint', 'aria-hidden': 'true' });
      var device = h('div', { class: 'device', title: 'Tap to see the next screen' }, [screen, tap]);
      var cap = h('p', { class: 'stage-cap', 'aria-live': 'polite' });
      var dots = h('div', { class: 'stage-dots', role: 'group', 'aria-label': 'Screens of this step' });
      clear(stageEl);
      stageEl.appendChild(device);
      stageEl.appendChild(cap);
      stageEl.appendChild(dots);
      var st = { sec: sec, steps: steps, items: items, screen: screen, cap: cap, dots: dots, tap: tap, cur: -1, step: -1, paused: 0 };
      stages.push(st);
      device.addEventListener('click', function () { nextInStep(st, true); });
    });
  }
  function ensure(it) { if (it && it.el && !it.el.getAttribute('src')) it.el.setAttribute('src', it.src); }
  function showItem(st, n) {
    var it = st.items[n];
    if (!it) return;
    ensure(it);
    ensure(st.items[n + 1]);
    st.items.forEach(function (x, k) {
      var on = k === n;
      x.el.classList.toggle('on', on);
      x.el.setAttribute('aria-hidden', on ? 'false' : 'true');
    });
    st.screen.setAttribute('data-tone', it.tone);
    st.cap.textContent = it.cap;
    st.cur = n;
    $$('button', st.dots).forEach(function (b) { b.setAttribute('aria-current', +b.getAttribute('data-n') === n ? 'true' : 'false'); });
  }
  function itemsOfStep(st, s) {
    var out = [];
    st.items.forEach(function (it, n) { if (it.step === s) out.push(n); });
    return out;
  }
  function nextInStep(st, byHand) {
    var list = itemsOfStep(st, st.step);
    if (list.length < 2) return;
    var at = list.indexOf(st.cur);
    showItem(st, list[(at + 1) % list.length]);
    if (byHand) st.paused = Date.now() + 9000;
  }
  function setStep(st, s) {
    if (s === st.step) return;
    st.step = s;
    st.steps.forEach(function (el, k) { el.classList.toggle('is-active', k === s); });
    var list = itemsOfStep(st, s);
    clear(st.dots);
    if (!list.length) {
      // a step with no picture of its own: the phone keeps the picture of the step before it (or the first one of the chapter)
      var near = -1;
      for (var k = 0; k < st.items.length; k++) { if (st.items[k].step < s) near = k; }
      if (near < 0 && st.items.length) near = 0;
      if (near >= 0 && st.cur !== near) showItem(st, near);
      st.tap.classList.remove('show');
      return;
    }
    if (list.length) {
      showItem(st, list[0]);
      if (list.length > 1) {
        list.forEach(function (n, k) {
          st.dots.appendChild(h('button', { type: 'button', 'data-n': n, 'aria-label': 'Screen ' + (k + 1) + ' of ' + list.length, 'aria-current': n === list[0] ? 'true' : 'false', onclick: function () { showItem(st, n); st.paused = Date.now() + 9000; } }));
        });
      }
    }
    st.tap.classList.toggle('show', list.length > 1);
  }
  function stagesUpdate() {
    if (!isWide()) return;
    var line = window.innerHeight * 0.46;
    stages.forEach(function (st) {
      var r = st.sec.getBoundingClientRect();
      if (r.bottom < -200 || r.top > window.innerHeight + 200) return;
      var pick = -1;
      for (var i = 0; i < st.steps.length; i++) {
        var b = st.steps[i].getBoundingClientRect();
        if (b.top <= line) pick = i;
        if (b.top <= line && b.bottom > line) { pick = i; break; }
      }
      if (pick < 0) pick = 0;
      setStep(st, pick);
    });
  }
  function autoAdvance() {
    if (!isWide() || reduce || document.hidden) return;
    stages.forEach(function (st) {
      var r = st.sec.getBoundingClientRect();
      if (r.bottom < 0 || r.top > window.innerHeight) return;
      if (st.paused > Date.now()) return;
      nextInStep(st, false);
    });
  }

  // ---------------------------------------------------------------- a bigger look at a picture
  var lb = null;
  function openLightbox(imgs, n) {
    if (isWide() && stages.length) { /* on a wide page the phone beside the words is the viewer */ }
    if (!lb) {
      lb = { n: 0, list: [], last: null };
      lb.root = h('div', { class: 'lb', role: 'dialog', 'aria-modal': 'true', 'aria-label': 'Screenshot', hidden: true });
      lb.img = h('img', { alt: '' });
      lb.cap = h('p', { class: 'lb-cap' });
      lb.x = h('button', { type: 'button', class: 'lb-x', text: 'Close' });
      lb.prev = h('button', { type: 'button', class: 'lb-nav lb-prev', 'aria-label': 'Previous screen', text: '‹' });
      lb.next = h('button', { type: 'button', class: 'lb-nav lb-next', 'aria-label': 'Next screen', text: '›' });
      lb.root.appendChild(lb.x); lb.root.appendChild(lb.prev);
      lb.root.appendChild(h('figure', { class: 'lb-fig' }, [lb.img, lb.cap]));
      lb.root.appendChild(lb.next);
      doc.body.appendChild(lb.root);
      lb.x.addEventListener('click', closeLightbox);
      lb.prev.addEventListener('click', function () { stepLightbox(-1); });
      lb.next.addEventListener('click', function () { stepLightbox(1); });
      lb.root.addEventListener('click', function (ev) { if (ev.target === lb.root) closeLightbox(); });
      doc.addEventListener('keydown', function (ev) {
        if (lb.root.hidden) return;
        if (ev.key === 'Escape') closeLightbox();
        else if (ev.key === 'ArrowLeft') stepLightbox(-1);
        else if (ev.key === 'ArrowRight') stepLightbox(1);
        else if (ev.key === 'Tab') {
          var f = [lb.x, lb.prev, lb.next].filter(function (b) { return !b.hidden; });
          var i = f.indexOf(doc.activeElement);
          ev.preventDefault();
          f[(i + (ev.shiftKey ? f.length - 1 : 1)) % f.length].focus();
        }
      });
    }
    lb.list = imgs.map(function (i) { return { src: i.currentSrc || i.getAttribute('src'), alt: i.getAttribute('alt') || '', cap: i.getAttribute('data-caption') || '' }; });
    lb.n = n;
    lb.last = doc.activeElement;
    lb.root.hidden = false;
    root.classList.add('lb-open');
    paintLightbox();
    lb.x.focus();
  }
  function paintLightbox() {
    var it = lb.list[lb.n];
    lb.img.setAttribute('src', it.src);
    lb.img.setAttribute('alt', it.alt);
    lb.cap.textContent = it.cap;
    lb.prev.hidden = lb.next.hidden = lb.list.length < 2;
  }
  function stepLightbox(d) { lb.n = (lb.n + d + lb.list.length) % lb.list.length; paintLightbox(); }
  function closeLightbox() {
    lb.root.hidden = true;
    root.classList.remove('lb-open');
    if (lb.last && lb.last.focus) lb.last.focus();
  }

  // ---------------------------------------------------------------- the demos
  var demos = {};

  function demoShell(box, title, sub) {
    clear(box);
    box.appendChild(h('p', { class: 'demo-title', text: title }));
    if (sub) box.appendChild(h('p', { class: 'demo-sub', text: sub }));
  }

  // 1. The question a slot asks ----------------------------------------------------------------
  demos.ask = function (box) {
    // The real alarm screen of a slot: Start, Continue (the slot before), and three quiet choices: Rest first, Change plan, Skip.
    var base = [
      { t: 'Breakfast', k: 'meal', m: 30, s: 7 * 60 + 10 },
      { t: 'GS study', k: 'task', m: 150, s: 7 * 60 + 40 },
      { t: 'Short break', k: 'rest', m: 15, s: 10 * 60 + 10 }
    ];
    var st = { mode: 'now', after: 10, until: 10, name: 'Answer writing', panel: '' };
    demoShell(box, 'A slot starts: GS study, 7:40 am', 'Breakfast is running. Choose what you would do at the alarm.');
    var bar = h('div', { class: 'mini', role: 'img' });
    var axis = h('div', { class: 'mini-axis' });
    var out = h('p', { class: 'out', 'aria-live': 'polite' });
    var panel = h('div', { class: 'ask-panel' });
    function open(name) { return function () { st.panel = st.panel === name ? '' : name; paint(); }; }
    var main = h('button', { type: 'button', class: 'btn btn-amber', text: 'Start', onclick: function () { st.mode = 'now'; st.panel = ''; paint(); } });
    var contBtn = h('button', { type: 'button', class: 'chip', text: 'Continue Breakfast', 'aria-expanded': 'false', onclick: open('continue') });
    var restBtn = h('button', { type: 'button', class: 'chip', text: 'Rest first', 'aria-expanded': 'false', onclick: open('rest') });
    var changeBtn = h('button', { type: 'button', class: 'chip', text: 'Change plan', 'aria-expanded': 'false', onclick: open('change') });
    var skipBtn = h('button', { type: 'button', class: 'chip', text: 'Skip', 'aria-expanded': 'false', onclick: open('skip') });
    var restStep = stepper({ value: 10, min: 5, max: 60, step: 5, label: 'minutes to rest', show: function (v) { return v + ' min'; }, onchange: function (v) { st.after = v; } });
    var contStep = stepper({ value: 10, min: 5, max: 60, step: 5, label: 'minutes to carry on', show: function (v) { return t12(7 * 60 + 40 + v); }, onchange: function (v) { st.until = v; } });
    var nameIn = h('input', { type: 'text', id: 'ask-name', value: st.name, maxlength: '30', class: 'text-in' });
    var buttons = { continue: contBtn, rest: restBtn, change: changeBtn, skip: skipBtn };

    function view() {
      var segs = base.map(function (b) { return { t: b.t, k: b.k, m: b.m, cls: '', a: b.s, e: b.s + b.m }; });
      var text = '';
      if (st.mode === 'now') {
        text = 'GS study counts from 7:40, as planned. Nothing else on the day moves.';
      } else if (st.mode === 'later') {
        segs[1].cls = 'late'; segs[1].late = (st.after / 150) * 100;
        text = 'You rest for ' + st.after + ' minutes. GS study starts at ' + t12(7 * 60 + 40 + st.after) + ' instead of 7:40 am and the app asks again then. Its first ' + st.after + ' minutes are not counted as worked, and Home then shows Started late.';
      } else if (st.mode === 'carry') {
        segs[0].m += st.until; segs[0].e += st.until; segs[1].m -= st.until; segs[1].a += st.until;
        text = 'Breakfast goes on until ' + t12(7 * 60 + 40 + st.until) + ' instead of 7:40 am, and the app asks again then. GS study starts then and keeps its end at 10:10 am.';
      } else if (st.mode === 'skip') {
        segs[1].cls = 'gone'; segs[2].m += 150; segs[2].a = 7 * 60 + 40;
        text = 'GS study is left out for today and Short break starts now. It keeps its planned end, so it gets the time of GS study. Your saved routine does not change.';
      } else if (st.mode === 'plan') {
        segs[1].t = st.name || 'Other plan';
        text = 'The slot is called “' + segs[1].t + '” for today only, and it begins now. It keeps its type, so alarms and locks still work. Your saved routine does not change.';
      } else if (st.mode === 'off') {
        segs[1].cls = 'gone';
        text = 'GS study is taken off for today. It keeps its time and is shown struck through, so the other slots stay where they are.';
      }
      return { segs: segs, text: text };
    }
    function paint() {
      var v = view();
      clear(bar); clear(axis);
      v.segs.forEach(function (s) {
        var e = seg(s.k, s.t, s.m, s.cls);
        if (s.late !== undefined) e.style.setProperty('--late', s.late + '%');
        bar.appendChild(e);
      });
      bar.setAttribute('aria-label', 'The three slots: ' + v.segs.map(function (s) { return s.t + ' ' + t12(s.a) + ' to ' + t12(s.e); }).join(', '));
      axis.appendChild(h('span', { text: t12(v.segs[0].a) }));
      axis.appendChild(h('span', { text: t12(v.segs[2].e) }));
      out.textContent = v.text;
      Object.keys(buttons).forEach(function (k) {
        buttons[k].setAttribute('aria-expanded', st.panel === k ? 'true' : 'false');
        buttons[k].classList.toggle('on', st.panel === k);
      });
      clear(panel);
      if (st.panel === 'continue') {
        panel.appendChild(h('div', { class: 'row' }, [h('span', { text: 'Keep Breakfast going until' }), contStep, h('button', { type: 'button', class: 'chip', text: 'Continue', onclick: function () { st.mode = 'carry'; paint(); } })]));
      } else if (st.panel === 'rest') {
        panel.appendChild(h('div', { class: 'row' }, [h('span', { text: 'Rest first for' }), restStep, h('button', { type: 'button', class: 'chip', text: 'Start rest', onclick: function () { st.mode = 'later'; paint(); } })]));
      } else if (st.panel === 'change') {
        panel.appendChild(h('div', { class: 'row' }, [h('label', { for: 'ask-name', text: 'Do this instead, for today:' }), nameIn, h('button', { type: 'button', class: 'chip', text: 'Replace', onclick: function () { st.name = nameIn.value.trim(); st.mode = 'plan'; paint(); } })]));
        panel.appendChild(h('div', { class: 'row' }, [h('button', { type: 'button', class: 'chip', text: 'Take it off for today', onclick: function () { st.mode = 'off'; paint(); } })]));
      } else if (st.panel === 'skip') {
        panel.appendChild(h('div', { class: 'row' }, [h('span', { text: 'Skip GS study? It is left out for today and Short break starts now.' }), h('button', { type: 'button', class: 'chip', text: 'Skip', onclick: function () { st.mode = 'skip'; paint(); } }), h('button', { type: 'button', class: 'chip', text: 'Not now', onclick: function () { st.panel = ''; paint(); } })]));
      }
    }
    box.appendChild(bar); box.appendChild(axis);
    box.appendChild(h('div', { class: 'row' }, [main, contBtn]));
    box.appendChild(h('div', { class: 'row' }, [restBtn, changeBtn, skipBtn]));
    box.appendChild(panel); box.appendChild(out);
    paint();
  };

  // 2. The six ready-made days -------------------------------------------------------------------
  demos.shapes = function (box) {
    if (!DATA.days.length) return;
    demoShell(box, 'The six ready-made days', 'Pick a day. The bar is the whole 24 hours, from its wake-up time.');
    var list = h('div', { class: 'shapes' });
    var legend = h('ul', { class: 'legend' });
    var out = h('p', { class: 'out', 'aria-live': 'polite' });
    var rows = [];
    function runs(day) {
      var r = [];
      day.slots.forEach(function (s) {
        var last = r[r.length - 1];
        if (last && last.k === s.k) last.m += s.m; else r.push({ k: s.k, m: s.m });
      });
      return r;
    }
    function pick(i) {
      var day = DATA.days[i];
      rows.forEach(function (b, k) { b.setAttribute('aria-pressed', k === i ? 'true' : 'false'); });
      var tot = {};
      day.slots.forEach(function (s) { tot[s.k] = (tot[s.k] || 0) + s.m; });
      clear(legend);
      ['task', 'rest', 'meal', 'personal', 'sleep'].forEach(function (k) {
        if (!tot[k]) return;
        legend.appendChild(h('li', { style: { '--c': KIND[k].c } }, [h('i'), KIND[k].name + ' ' + dur(tot[k]) + ' (' + Math.round(tot[k] / 14.4) + '%)']));
      });
      var firstTask = null;
      layout(day).forEach(function (s) { if (!firstTask && s.k === 'task') firstTask = s.start; });
      out.textContent = day.name + ': wake at ' + t12(day.wake) + (firstTask !== null ? ', first task at ' + t12(firstTask) : '') + ', ' + day.slots.length + ' slots. ' + day.about;
    }
    DATA.days.forEach(function (day, i) {
      var bar = h('span', { class: 'shape-bar' }, runs(day).map(function (r) { return h('i', { style: { '--m': r.m, '--c': KIND[r.k].c } }); }));
      var b = h('button', { type: 'button', class: 'shape-row', 'aria-pressed': 'false', onclick: function () { pick(i); } }, [
        h('span', { class: 'nm' }, [day.chip, h('small', { text: 'wakes ' + t12(day.wake) })]), bar
      ]);
      rows.push(b);
      list.appendChild(b);
    });
    box.appendChild(list); box.appendChild(legend); box.appendChild(out);
    pick(0);
  };

  // 3. Add, resize and delete slots: the day stays 24 hours ---------------------------------------
  demos.take = function (box) {
    if (!DATA.days.length) return;
    var src = DATA.days[0];
    function copy(s) { return { k: s.k, t: s.t, m: s.m, s: s.s }; }
    var slots = src.slots.map(copy), sel = 4, hist = [], msg = '';
    demoShell(box, 'Edit the UPSC day', 'Pick a slot, then delete it, change its length or add one below it. Watch Sleep.');
    var bar = h('div', { class: 'mini', role: 'group', 'aria-label': 'Slots of the day' });
    var info = h('p', { class: 'out', 'aria-live': 'polite' });
    var sum = h('div', { class: 'total' });
    var btns = {};
    function last() { return slots.length - 1; }
    function permanent(i) { return i === 0 || i === last(); }
    function snap() { hist.push({ slots: slots.map(copy), sel: sel }); if (hist.length > 30) hist.shift(); }
    function name(s) { return '“' + s.t + '”'; }
    function resize(d) {
      var i = sel, s = slots[i], sl = slots[last()], above = slots[last() - 1];
      if (i === last()) {
        if (sl.m + d < 240 || sl.m + d > 720) { msg = 'Sleep stays between 4 and 12 hours.'; return; }
        if (above.m - d < 5) { msg = 'The slot above cannot be shorter than 5 minutes.'; return; }
        snap(); sl.m += d; above.m -= d; msg = 'Sleep is ' + dur(sl.m) + '. The slot above gave or took the minutes.';
      } else {
        if (s.m + d < 5) { msg = 'A slot cannot be shorter than 5 minutes.'; return; }
        if (sl.m - d < 240 || sl.m - d > 720) { msg = 'Sleep stays between 4 and 12 hours, so the minutes cannot move there.'; return; }
        snap(); s.m += d; sl.m -= d; msg = name(s) + ' is ' + dur(s.m) + '. The minutes came from Sleep, which is ' + dur(sl.m) + ' now.';
      }
    }
    function del() {
      if (permanent(sel)) { msg = 'Wake-up and Sleep are permanent slots. You can change their length and name.'; return; }
      var s = slots[sel], sl = slots[last()];
      if (s.m > 720 - sl.m) { msg = 'Sleep can be at most 12 hours. Shorten this slot first, or delete a shorter one.'; return; }
      snap(); sl.m += s.m; slots.splice(sel, 1); msg = 'Deleted ' + name(s) + '. Its ' + s.m + ' min went to Sleep, so the day stays 24 hours.';
      sel = clamp(sel, 0, last());
    }
    function add() {
      var sl = slots[last()];
      if (sl.m - 30 < 240) { msg = 'Sleep would be shorter than 4 hours. Choose a shorter slot or take minutes from another.'; return; }
      snap(); slots.splice(sel + 1, 0, { k: 'task', t: 'New slot', m: 30, s: 'Study' }); sl.m -= 30; sel += 1;
      msg = 'Added “New slot”, 30 min. The minutes were taken from Sleep, so the day stays 24 hours.';
    }
    function undo() { var p = hist.pop(); if (!p) return; slots = p.slots; sel = p.sel; msg = 'Undone.'; }
    function paint() {
      var L = layout(src, slots);
      clear(bar);
      L.forEach(function (s, i) {
        var b = h('button', { type: 'button', class: 'seg' + (i === sel ? ' sel' : ''), 'aria-label': s.t + ', ' + t12(s.start) + ' to ' + t12(s.end) + ', ' + dur(s.m), 'aria-pressed': i === sel ? 'true' : 'false', title: s.t + ' (' + dur(s.m) + ')', style: { flexGrow: s.m, flexBasis: 0, '--c': KIND[s.k].c }, onclick: function () { sel = i; msg = ''; paint(); } });
        bar.appendChild(b);
      });
      var s = L[sel];
      clear(info);
      info.appendChild(h('b', { text: s.t }));
      info.appendChild(doc.createTextNode(' · ' + t12(s.start) + ' to ' + t12(s.end) + ' · ' + dur(s.m) + (msg ? '. ' + msg : '')));
      var total = 0; slots.forEach(function (x) { total += x.m; });
      var sl = slots[last()];
      clear(sum);
      sum.appendChild(h('span', { text: 'Wake-up ' + t12(src.wake) + ' · Bedtime ' + t12(L[last()].start) + ' · Sleep ' + dur(sl.m) }));
      sum.appendChild(h('b', { text: 'Day: ' + Math.floor(total / 60) + 'h ' + pad(total % 60) + 'm' }));
      btns.del.disabled = permanent(sel);
      btns.undo.disabled = !hist.length;
      btns.prev.disabled = sel === 0;
      btns.next.disabled = sel === last();
    }
    function btn(id, text, fn, label) {
      btns[id] = h('button', { type: 'button', class: 'chip', text: text, 'aria-label': label || text, onclick: function () { fn(); paint(); } });
      return btns[id];
    }
    box.appendChild(bar);
    box.appendChild(info);
    box.appendChild(h('div', { class: 'row' }, [
      btn('prev', '‹ Slot', function () { sel = Math.max(0, sel - 1); msg = ''; }, 'Previous slot'),
      btn('next', 'Slot ›', function () { sel = Math.min(last(), sel + 1); msg = ''; }, 'Next slot'),
      btn('minus', '− 5 min', function () { resize(-5); }),
      btn('plus', '+ 5 min', function () { resize(5); }),
      btn('add', 'Add 30 min below', add),
      btn('del', 'Delete', del),
      btn('undo', 'Undo', undo)
    ]));
    box.appendChild(sum);
    paint();
  };

  // 4. The home screen's gestures -----------------------------------------------------------------
  demos.gestures = function (box) {
    demoShell(box, 'Try each gesture', 'The home screen has no icons. These are all the ways in.');
    var items = [
      { id: 'up', label: 'Swipe up', sw: 'sw-up', top: 'All apps', txt: 'A plain list of every app, with search and an A to Z strip. The keyboard is ready, so typing finds an app.' },
      { id: 'down', label: 'Swipe down', sw: 'sw-down', top: 'Notifications', txt: 'Your phone’s own notifications.' },
      { id: 'left', label: 'Swipe left', sw: 'sw-left', top: 'Camera', txt: 'Opens the Camera, or another app you choose in Settings.' },
      { id: 'right', label: 'Swipe right', sw: 'sw-right', top: 'Phone', txt: 'Opens the Phone, or another app you choose in Settings.' },
      { id: 'tap', label: 'Tap', sw: 'sw-tap', top: 'The dashboard', txt: 'Opens Home, Routine, Insights, Backup and Settings.' },
      { id: 'hold', label: 'Press and hold', sw: 'sw-hold', top: 'Home screen settings', txt: 'Opens the settings of the home screen, from anywhere on it.' },
      { id: 'app', label: 'Hold an app', sw: 'sw-hold', top: 'Pause, hide or info', txt: 'In the list of all apps: add a pause to an app, hide it, or open its info.' }
    ];
    var arrow = h('span', { class: 'g-arrow' });
    var phone = h('div', { class: 'g-phone', 'aria-hidden': 'true' }, [arrow]);
    [10, 20, 30, 40, 50, 60, 70, 80].forEach(function (t) { phone.insertBefore(h('i', { class: 'g-line', style: { top: t + '%' } }), arrow); });
    var title = h('h4', { 'aria-live': 'polite' });
    var text = h('p');
    var grid = h('div', { class: 'gesture-grid', role: 'group', 'aria-label': 'Gestures' });
    var btns = items.map(function (it) {
      var b = h('button', { type: 'button', class: 'chip', 'aria-pressed': 'false', text: it.label, onclick: function () { pick(it); } });
      grid.appendChild(b);
      return b;
    });
    function pick(it) {
      btns.forEach(function (b, i) { b.setAttribute('aria-pressed', items[i] === it ? 'true' : 'false'); });
      title.textContent = it.label + ': ' + it.top;
      text.textContent = it.txt;
      arrow.classList.remove('go');
      void arrow.offsetWidth;
      arrow.style.setProperty('--swipe', it.sw);
      if (!reduce) arrow.classList.add('go');
      arrow.style.opacity = reduce ? '1' : '';
    }
    box.appendChild(grid);
    box.appendChild(h('div', { class: 'gesture-view' }, [phone, h('div', { class: 'g-text' }, [title, text])]));
    pick(items[0]);
  };

  // 5. The pause, on a made-up app ---------------------------------------------------------------------
  demos.pause = function (box) {
    demoShell(box, 'Open Reels, a made-up app with a pause', 'Pick the kind of pause, then tap Reels. Notes and Camera have no pause, so they open at once.');
    var kinds = [
      { id: 'short', label: 'Short pause' }, { id: 'strict', label: 'Strict pause' }, { id: 'sum', label: 'Quick sum' },
      { id: 'type', label: 'Type a sentence' }, { id: 'breathe', label: 'Breathe' }, { id: 'why', label: 'Say why' }
    ];
    var kind = 'short', went = 0, opened = 0, timers = [];
    var screen = h('div', { class: 'screen', 'data-tone': 'dark' }, [
      h('div', { class: 'statusbar', 'aria-hidden': 'true' }, [h('span', { text: '10:42' }), h('span', { class: 'sb-icons' }, [h('i'), h('i'), h('i')])])
    ]);
    var view = h('div', { class: 'pz-host' });
    screen.appendChild(view);
    var meta = h('p', { class: 'pause-meta', 'aria-live': 'polite' });
    var picks = chipRow(kinds, kind, function (id) { kind = id; stop(); home(); }, 'Kind of pause');

    function stop() { timers.forEach(function (t) { clearInterval(t); clearTimeout(t); }); timers = []; }
    function count() { meta.textContent = 'Today’s report: went back ' + went + (went === 1 ? ' time' : ' times') + ', opened anyway ' + opened + (opened === 1 ? ' time' : ' times') + '.'; }
    function show(node, cls) { clear(view); node.className = 'pz ' + (cls || ''); view.appendChild(node); }
    function home(note) {
      stop();
      var apps = h('div', { class: 'app' }, [
        h('button', { type: 'button', class: 'tracked', onclick: function () { pause(); } }, ['Reels', h('span', { text: 'pause' })]),
        h('button', { type: 'button', onclick: function () { flash('Notes opens at once.'); } }, ['Notes']),
        h('button', { type: 'button', onclick: function () { flash('Camera opens at once.'); } }, ['Camera'])
      ]);
      var n = h('div', { class: 'pz pz-home' }, [h('p', { text: note || 'Optional subject is on now.' }), apps]);
      clear(view); view.appendChild(n);
      count();
    }
    function flash(t) { var p = $('.pz-home p', view); if (p) p.textContent = t; }
    function done(how) {
      stop();
      if (how === 'anyway') opened++;
      var n = h('div', { class: 'pz' }, [h('h4', { text: 'Reels opens.' }), h('p', { text: how === 'need' ? 'A real need opens it at once.' : 'The pause is over.' }),
        h('div', { class: 'pp' }, [h('button', { type: 'button', class: 'primary', text: 'Back to the home screen', onclick: function () { home(); } })])]);
      clear(view); view.appendChild(n);
      count();
    }
    function back() { went++; home('You went back to Optional subject.'); }
    function header(strict) {
      return [h('p', { text: 'Right now: Optional subject.' }), h('p', { text: strict ? 'This is a focus time.' : 'Is this the best use of the next few minutes?' })];
    }
    function pause() {
      stop();
      var n, escape, left;
      if (kind === 'short' || kind === 'strict') {
        var secs = kind === 'strict' ? 30 : 10;
        left = secs;
        var num = h('b', { class: 'big', text: '' + left });
        escape = h('button', { type: 'button', text: 'Open anyway in ' + left, disabled: true, onclick: function () { done('anyway'); } });
        n = h('div', { class: 'pz' }, header(kind === 'strict').concat([num, h('div', { class: 'pp' }, [h('button', { type: 'button', class: 'primary', text: 'Go back', onclick: back }), escape])]));
        timers.push(setInterval(function () {
          left--; num.textContent = '' + Math.max(left, 0);
          if (left > 0) escape.textContent = 'Open anyway in ' + left;
          else { escape.textContent = 'Open anyway'; escape.disabled = false; clearInterval(timers[0]); }
        }, 1000));
        show(n);
      } else if (kind === 'sum') {
        var a = 6 + Math.floor(Math.random() * 34), b = 6 + Math.floor(Math.random() * 34);
        var inp = h('input', { type: 'text', inputmode: 'numeric', placeholder: 'Your answer', 'aria-label': 'Your answer' });
        var note = h('p', { text: 'Solve it to open' });
        var go = function () {
          if (inp.value.trim() === '' + (a + b)) { note.textContent = 'Right!'; setTimeout(function () { done('sum'); }, 450); } else note.textContent = 'Not quite. Try again.';
        };
        inp.addEventListener('keydown', function (ev) { if (ev.key === 'Enter') go(); });
        left = 30;
        escape = h('button', { type: 'button', text: 'Skip the challenge in ' + left, disabled: true, onclick: function () { done('anyway'); } });
        n = h('div', { class: 'pz' }, [note, h('h4', { text: a + ' + ' + b + ' = ?' }), inp, h('div', { class: 'pp' }, [h('button', { type: 'button', class: 'primary', text: 'Open it', onclick: go }), h('button', { type: 'button', text: 'Go back', onclick: back }), escape])]);
        timers.push(setInterval(function () {
          left--;
          if (left > 0) escape.textContent = 'Skip the challenge in ' + left;
          else { escape.textContent = 'Skip the challenge'; escape.disabled = false; clearInterval(timers[0]); }
        }, 1000));
        show(n);
      } else if (kind === 'type') {
        var phrases = ['I choose to open this app', 'I am in control of my time', 'This can wait a few minutes', 'I am opening this on purpose', 'I will come back to my day'];
        var ph = phrases[Math.floor(Math.random() * phrases.length)];
        var inp2 = h('input', { type: 'text', placeholder: 'Type it here', 'aria-label': 'Type the sentence', autocomplete: 'off', spellcheck: 'false' });
        var note2 = h('p', { text: 'Type this to open it' });
        var go2 = function () {
          if (inp2.value.trim() === ph) done('type'); else note2.textContent = 'Not the same yet. Check each word.';
        };
        inp2.addEventListener('keydown', function (ev) { if (ev.key === 'Enter') go2(); });
        n = h('div', { class: 'pz' }, [note2, h('h4', { text: '“' + ph + '”' }), inp2, h('div', { class: 'pp' }, [h('button', { type: 'button', class: 'primary', text: 'Open it', onclick: go2 }), h('button', { type: 'button', text: 'Go back', onclick: back })])]);
        show(n);
      } else if (kind === 'breathe') {
        var phase = h('p', { text: 'Breathe in' }), cnt = h('p', { text: 'Breath 1 of 2' });
        var circle = h('div', { class: 'breath' });
        n = h('div', { class: 'pz' }, [phase, circle, cnt, h('div', { class: 'pp' }, [h('button', { type: 'button', text: 'Go back', onclick: back })])]);
        show(n);
        var step = 0, total = 4;
        var tick = function () {
          if (step >= total) { done('breathe'); return; }
          var inhale = step % 2 === 0;
          phase.textContent = inhale ? 'Breathe in' : 'Breathe out';
          cnt.textContent = 'Breath ' + (Math.floor(step / 2) + 1) + ' of 2';
          circle.classList.toggle('in', inhale);
          step++;
        };
        tick();
        timers.push(setInterval(tick, 4000));
      } else if (kind === 'why') {
        var reasons = [
          { t: 'I need it for something specific', need: true },
          { t: 'I am bored', tip: 'Boredom passes. Stand up and stretch for a minute, then decide.' },
          { t: 'It is just a habit', tip: 'Habits fade once you notice them. Take one slow breath first.' },
          { t: 'I am avoiding something', tip: 'Do the smallest next step of your task for two minutes. Then decide.' }
        ];
        var ask = function () {
          var items = reasons.map(function (r, i) {
            return h('button', { type: 'button', class: i === 0 ? 'primary' : '', text: r.t, onclick: function () { if (r.need) done('need'); else reflect(r); } });
          });
          show(h('div', { class: 'pz' }, [h('h4', { text: 'Why are you opening it?' }), h('div', { class: 'pp' }, items)]));
        };
        var reflect = function (r) {
          var w = 6;
          var go3 = h('button', { type: 'button', text: 'Open in ' + w, disabled: true, onclick: function () { done('anyway'); } });
          show(h('div', { class: 'pz' }, [h('p', { text: r.tip }), h('div', { class: 'pp' }, [go3, h('button', { type: 'button', class: 'primary', text: 'Go back', onclick: back })])]));
          timers.push(setInterval(function () {
            w--;
            if (w > 0) go3.textContent = 'Open in ' + w;
            else { go3.textContent = 'Open it'; go3.disabled = false; clearInterval(timers[0]); }
          }, 1000));
        };
        ask();
      }
    }
    box.appendChild(picks);
    box.appendChild(h('div', { class: 'pause-stage' }, [h('div', { class: 'device pause-phone' }, [screen]), meta]));
    home();
  };

  // 6. A lock across the UPSC day -----------------------------------------------------------------------
  demos.lock = function (box) {
    if (!DATA.days.length) return;
    var day = DATA.days[0];
    var L = layout(day);
    var types = ['Study', 'Current affairs', 'Exercise', 'Meal'];
    var st = { how: 'clock', from: 9 * 60, to: 13 * 60, type: 'Study', hours: 120, strict: false };
    demoShell(box, 'Lock the group “Time wasters”', 'The band shows when the lock would hold across the UPSC day.');
    var out = h('p', { class: 'out', 'aria-live': 'polite' });
    var band = h('div', { class: 'lockband' });
    var ctl = h('div', { class: 'lock-ctl' });
    var hows = chipRow([{ id: 'clock', label: 'By the clock' }, { id: 'type', label: 'While a kind of slot is on' }, { id: 'both', label: 'Both' }, { id: 'hours', label: 'For the next few hours' }], st.how, function (id) { st.how = id; paint(); }, 'How it locks');
    var fromS = stepper({ value: st.from, min: 0, max: 1410, step: 30, label: 'lock from', show: t12, onchange: function (v) { st.from = v; paint(); } });
    var toS = stepper({ value: st.to, min: 0, max: 1410, step: 30, label: 'lock until', show: t12, onchange: function (v) { st.to = v; paint(); } });
    var hoursS = stepper({ value: st.hours, min: 30, max: 480, step: 30, label: 'hours', show: function (v) { return dur(v); }, onchange: function (v) { st.hours = v; paint(); } });
    var typeRow = chipRow(types.map(function (t) { return { id: t, label: t }; }), st.type, function (id) { st.type = id; paint(); }, 'Kind of slot');
    var strict = h('input', { type: 'checkbox', id: 'lock-strict-in' });
    strict.addEventListener('change', function () { st.strict = strict.checked; paint(); });
    var strictLbl = h('label', { class: 'check', for: 'lock-strict-in' }, [strict, h('span', { text: 'Strict: no way past until it ends (Pro)' })]);

    function minuteSets() {
      var win = [], typ = [], hrs = [], i;
      for (i = 0; i < 1440; i++) { win[i] = false; typ[i] = false; hrs[i] = false; }
      var to = st.to > st.from ? st.to : st.to + 1440;
      for (i = st.from; i < to; i++) win[wrap(i)] = true;
      L.forEach(function (s) { if (s.s === st.type) for (var m = s.start; m < s.end; m++) typ[wrap(m)] = true; });
      var n = nowMin();
      for (i = n; i < n + st.hours; i++) hrs[wrap(i)] = true;
      return { win: win, typ: typ, hrs: hrs };
    }
    function locked() {
      var m = minuteSets(), out2 = [];
      for (var i = 0; i < 1440; i++) {
        out2[i] = st.how === 'clock' ? m.win[i] : st.how === 'type' ? m.typ[i] : st.how === 'both' ? (m.win[i] && m.typ[i]) : m.hrs[i];
      }
      return out2;
    }
    function runs(arr) {
      var r = [], start = -1;
      for (var i = 0; i <= 1440; i++) {
        var on = i < 1440 && arr[i];
        if (on && start < 0) start = i;
        if (!on && start >= 0) { r.push([start, i]); start = -1; }
      }
      return r;
    }
    function problem(arr) {
      if (!st.strict || st.how === 'hours') return '';
      var first = -1, i;
      for (i = 0; i < 1440; i++) if (!arr[i]) { first = i; break; }
      var longest = first < 0 ? 1440 : 0, run = 0;
      for (var k = 1; first >= 0 && k <= 1440; k++) {
        if (arr[(first + k) % 1440]) { run++; longest = Math.max(longest, run); } else run = 0;
      }
      if (longest > 720) return 'A strict lock can hold for 12 hours in a row at most, because there is no way past it. Shorten the hours, or choose fewer activity types.';
      var n = 0; for (i = 0; i < 1440; i++) if (arr[i]) n++;
      if (1440 - n < 120) return 'A strict lock has to leave at least 2 free hours every day. Shorten the hours, or pick fewer days.';
      return '';
    }
    function trackRow(label, children) {
      return h('div', { class: 'bandrow' }, [h('span', { text: label }), h('div', { class: 'track' }, children)]);
    }
    function paint() {
      var arr = locked();
      var prob = problem(arr);
      var n = 0; for (var i = 0; i < 1440; i++) if (arr[i]) n++;
      clear(band);
      var plan = [];
      L.forEach(function (s) {
        var a = wrap(s.start), b = a + s.m;
        function add(x, y) { plan.push(h('i', { style: { '--l': (x / 14.4) + '%', '--w': ((y - x) / 14.4) + '%', '--c': KIND[s.k].c, opacity: '0.85' } })); }
        if (b <= 1440) add(a, b); else { add(a, 1440); add(0, b - 1440); }
      });
      band.appendChild(trackRow('The day', plan));
      band.appendChild(trackRow('Locked', runs(arr).map(function (r) { return h('i', { class: 'lock', style: { '--l': (r[0] / 14.4) + '%', '--w': ((r[1] - r[0]) / 14.4) + '%' } }); })));
      band.appendChild(h('div', { class: 'mini-axis', 'aria-hidden': 'true' }, ['12 am', '6 am', '12 pm', '6 pm', '12 am'].map(function (t) { return h('span', { text: t }); })));
      band.setAttribute('role', 'img');
      band.setAttribute('aria-label', 'A day from midnight to midnight with the hours the group is locked marked.');
      clear(ctl);
      if (st.how === 'clock' || st.how === 'both') {
        ctl.appendChild(h('div', { class: 'row' }, [h('span', { text: 'From' }), fromS, h('span', { text: 'until' }), toS]));
      }
      if (st.how === 'type' || st.how === 'both') {
        ctl.appendChild(h('div', { class: 'row' }, [h('span', { text: 'While this is on:' }), typeRow]));
      }
      if (st.how === 'hours') ctl.appendChild(h('div', { class: 'row' }, [h('span', { text: 'Lock for the next' }), hoursS]));
      if (prob) out.textContent = 'Not saved. ' + prob;
      else if (!n) out.textContent = 'No hour of the day is locked with these choices.';
      else out.textContent = 'Locked ' + dur(n) + ' of the day' + (st.how === 'hours' ? ', from now' : '') + '. ' + (st.strict ? 'It is strict: there is no way past it, and it cannot be changed while it holds.' : 'You can break it: tap Break the lock, wait 30 seconds and type a sentence.');
      band.classList.toggle('bad', !!prob);
    }
    box.appendChild(hows); box.appendChild(ctl); box.appendChild(band); box.appendChild(strictLbl); box.appendChild(out);
    paint();
  };

  // 7. Quiet mode rules -------------------------------------------------------------------------------------
  demos.quiet = function (box) {
    if (!DATA.days.length) return;
    var day = DATA.days[0], L = layout(day);
    var SOUND = [
      { id: 0, label: 'Ring', c: '#8FD9CC' }, { id: 1, label: 'Vibrate', c: '#FBBF24' },
      { id: 2, label: 'Silent', c: '#F2866B' }, { id: 3, label: 'Do Not Disturb', c: '#6C74D9' }
    ];
    var rules = [
      { name: 'While a Study slot is on', on: true, sound: 2, test: function (m) { return L.some(function (s) { return s.s === 'Study' && wrap(m - s.start) < s.m; }); } },
      { name: 'From 1:00 pm to 2:00 pm', on: true, sound: 1, test: function (m) { return m >= 13 * 60 && m < 14 * 60; } },
      { name: 'From 9:00 pm to 5:00 am', on: true, sound: 3, test: function (m) { return m >= 21 * 60 || m < 5 * 60; } }
    ];
    var at = nowMin();
    demoShell(box, 'Three quiet rules on the UPSC day', 'Switch rules on and off and change what each one does. When rules overlap, the quietest wins.');
    var list = h('div', { class: 'rules' });
    var band = h('div', { class: 'ringer', role: 'img' });
    var axis = h('div', { class: 'mini-axis', 'aria-hidden': 'true' }, ['12 am', '6 am', '12 pm', '6 pm', '12 am'].map(function (t) { return h('span', { text: t }); }));
    var out = h('p', { class: 'out', 'aria-live': 'polite' });
    var scrub = h('input', { type: 'range', min: '0', max: '1439', step: '5', value: '' + at, 'aria-label': 'Time of day' });
    var scrubOut = h('output', { class: 'scrub-out' });
    scrub.addEventListener('input', function () { at = +scrub.value; paint(); });
    function ringerAt(m) {
      var best = -1;
      rules.forEach(function (r) { if (r.on && r.test(m) && r.sound > best) best = r.sound; });
      return best;
    }
    function paint() {
      clear(band);
      var start = 0, cur = ringerAt(0);
      for (var m = 1; m <= 1440; m++) {
        var v = m < 1440 ? ringerAt(m) : -2;
        if (v !== cur) {
          band.appendChild(h('i', { style: { '--m': m - start, '--c': cur < 0 ? 'rgba(127,127,127,0.25)' : SOUND[cur].c } }));
          start = m; cur = v;
        }
      }
      var now = ringerAt(at);
      scrubOut.textContent = t12(at);
      var who = rules.filter(function (r) { return r.on && r.test(at); }).map(function (r) { return r.name.charAt(0).toLowerCase() + r.name.slice(1); });
      out.textContent = now < 0 ? 'At ' + t12(at) + ' no rule holds, so the phone is how it was before: you set it yourself.' : 'At ' + t12(at) + ' the phone is on ' + SOUND[now].label + '. ' + (who.length > 1 ? who.length + ' rules hold (' + who.join(', ') + '), and the quietest wins.' : 'It holds: ' + who[0] + '.');
      band.setAttribute('aria-label', 'The sound of the phone through the day, with the rules that are on.');
    }
    rules.forEach(function (r, i) {
      var cb = h('input', { type: 'checkbox', id: 'qr' + i, checked: true });
      cb.addEventListener('change', function () { r.on = cb.checked; paint(); });
      var sounds = chipRow(SOUND.map(function (s) { return { id: s.id, label: s.label }; }), r.sound, function (id) { r.sound = id; paint(); }, 'What the phone does: ' + r.name);
      list.appendChild(h('div', { class: 'qrule' }, [h('label', { class: 'check', for: 'qr' + i }, [cb, h('span', { text: r.name })]), sounds]));
    });
    box.appendChild(list);
    box.appendChild(band); box.appendChild(axis);
    box.appendChild(h('label', { class: 'scrub' }, [h('span', { class: 'scrub-label', text: 'Time' }), scrub, scrubOut]));
    box.appendChild(out);
    paint();
  };

  // 8. The score ------------------------------------------------------------------------------------------------
  demos.score = function (box) {
    demoShell(box, 'Make a day and see its score', 'Plan kept is 40 of the 100, Focus is 35 and Sleep is 25.');
    var vals = { plan: 82, focus: 74, sleep: 90 }, skip = { plan: false, focus: false, sleep: false };
    var W = { plan: 40, focus: 35, sleep: 25 };
    var NAME = { plan: 'Plan kept', focus: 'Focus', sleep: 'Sleep' };
    var circ = 2 * Math.PI * 64;
    var ring = h('div', { class: 'score-ring' });
    var svg = doc.createElementNS('http://www.w3.org/2000/svg', 'svg');
    svg.setAttribute('viewBox', '0 0 150 150'); svg.setAttribute('aria-hidden', 'true');
    var tr = doc.createElementNS('http://www.w3.org/2000/svg', 'circle');
    tr.setAttribute('class', 'tr'); tr.setAttribute('cx', 75); tr.setAttribute('cy', 75); tr.setAttribute('r', 64);
    var fgs = doc.createElementNS('http://www.w3.org/2000/svg', 'circle');
    ['class', 'cx', 'cy', 'r'].forEach(function (a, i) { fgs.setAttribute(a, ['fg', 75, 75, 64][i]); });
    fgs.setAttribute('stroke-dasharray', circ.toFixed(1)); fgs.setAttribute('stroke-dashoffset', circ.toFixed(1));
    svg.appendChild(tr); svg.appendChild(fgs);
    var num = h('b', { text: '0' });
    ring.appendChild(svg); ring.appendChild(num);
    var grade = h('p', { class: 'grade' });
    var explain = h('p', { class: 'out', 'aria-live': 'polite' });
    var sliders = h('div', { class: 'sliders' });
    var outs = {}, ins = {}, cbs = {};
    ['plan', 'focus', 'sleep'].forEach(function (k) {
      var r = h('input', { type: 'range', min: '0', max: '100', step: '1', value: '' + vals[k], id: 'sc-' + k });
      var o = h('output', { for: 'sc-' + k });
      r.addEventListener('input', function () { vals[k] = +r.value; paint(); });
      ins[k] = r; outs[k] = o;
      var row = h('div', { class: 'slider' }, [h('label', { for: 'sc-' + k }, [NAME[k], h('small', { text: ' counts for ' + W[k] })]), o, r]);
      sliders.appendChild(row);
    });
    ['focus', 'sleep'].forEach(function (k) {
      var id = 'sc-skip-' + k;
      var c = h('input', { type: 'checkbox', id: id });
      c.addEventListener('change', function () { skip[k] = c.checked; paint(); });
      cbs[k] = c;
      sliders.appendChild(h('label', { class: 'check', for: id }, [c, h('span', { text: k === 'focus' ? 'Focus cannot be measured (no usage access)' : 'Sleep cannot be measured (no bedtime answer)' })]));
    });
    function paint() {
      var sum = 0, ws = 0, used = [];
      ['plan', 'focus', 'sleep'].forEach(function (k) {
        outs[k].textContent = skip[k] ? 'left out' : vals[k] + '%';
        ins[k].disabled = !!skip[k];
        if (!skip[k]) { sum += W[k] * vals[k]; ws += W[k]; used.push(k); }
      });
      var score = ws ? Math.round(sum / ws) : -1;
      num.textContent = score < 0 ? '–' : '' + score;
      fgs.setAttribute('stroke-dashoffset', (circ * (1 - Math.max(score, 0) / 100)).toFixed(1));
      grade.textContent = score < 0 ? 'Not enough data' : score >= 85 ? 'Excellent' : score >= 70 ? 'Good' : score >= 50 ? 'Fair' : 'Needs work';
      if (score < 0) explain.textContent = 'With no part to measure there is no score. It is not counted as zero.';
      else if (used.length === 3) explain.textContent = '40% of the score is Plan kept, 35% Focus and 25% Sleep.';
      else explain.textContent = 'A part that cannot be measured is left out, not counted as zero. So ' + used.map(function (k) { return NAME[k] + ' counts for ' + Math.round(W[k] / ws * 100) + '%'; }).join(' and ') + '.';
    }
    box.appendChild(h('div', { class: 'score-wrap' }, [h('div', {}, [ring, grade]), sliders]));
    box.appendChild(explain);
    paint();
  };

  // 9. Fifteen languages -------------------------------------------------------------------------------------------
  demos.lang = function (box) {
    if (!DATA.langs.length) return;
    demoShell(box, 'The same screen in each language', 'These are the app’s own words for the Home tab. Times stay in 0 to 9.');
    var card = h('div', { class: 'lang-card' });
    var out = h('p', { class: 'fine', 'aria-live': 'polite' });
    function paint(i) {
      var l = DATA.langs[i], w = l.w;
      card.setAttribute('lang', l.code);
      card.setAttribute('dir', l.code === 'ar' ? 'rtl' : 'ltr');
      clear(card);
      card.appendChild(h('h4', { text: w['Good morning'] }));
      card.appendChild(h('div', { class: 'btns' }, [h('span', { text: w['Finish'] }), h('span', { text: w['Break'] })]));
      card.appendChild(h('div', { class: 'btns' }, [h('span', { text: w['Adjust time'] }), h('span', { text: w['Change plan'] }), h('span', { text: w['To-do'] }), h('span', { text: w['Day off'] })]));
      card.appendChild(h('div', { class: 'btns' }, [h('span', { text: w['Plan kept'] + ' 100' }), h('span', { text: w['Focus'] + ' 92' })]));
      card.appendChild(h('div', { class: 'tabs' }, ['Home', 'Routine', 'Insights', 'Backup', 'Settings'].map(function (k) { return h('span', { text: w[k] }); })));
      out.textContent = l.english + ' (' + l.native + ')';
    }
    box.appendChild(chipRow(DATA.langs.map(function (l, i) { return { id: i, label: l.native }; }), 0, paint, 'Language'));
    box.appendChild(card); box.appendChild(out);
    paint(0);
  };

  // 10. Dark or light -----------------------------------------------------------------------------------------------
  demos.look = function (box) {
    demoShell(box, 'Graphite and Amber, or White and Black', 'The same Home tab in both app looks. The wallpaper has its own look too.');
    var pair = h('div', { class: 'look-pair' });
    function phone(src, alt, tone) {
      return h('div', { class: 'device' }, [h('div', { class: 'screen', 'data-tone': tone }, [
        h('img', { src: src, alt: alt, width: 600, height: 1333, loading: 'lazy', class: 'on' }),
        h('div', { class: 'statusbar', 'aria-hidden': 'true' }, [h('span', { text: '10:42' }), h('span', { class: 'sb-icons' }, [h('i'), h('i'), h('i')])])
      ])]);
    }
    var dark = phone('assets/img/shots/look-dark.webp', 'The Home tab in Graphite and Amber, the dark look.', 'dark');
    var light = phone('assets/img/shots/look-light.webp', 'The Home tab in White and Black, the light look.', 'light');
    pair.appendChild(dark); pair.appendChild(light);
    var out = h('p', { class: 'fine', 'aria-live': 'polite' });
    var picks = chipRow([{ id: 'both', label: 'Both' }, { id: 'dark', label: 'Graphite and Amber' }, { id: 'light', label: 'White and Black' }], 'both', function (id) {
      dark.classList.toggle('dim', id === 'light'); light.classList.toggle('dim', id === 'dark');
      out.textContent = id === 'dark' ? 'Graphite and Amber: the dark look.' : id === 'light' ? 'White and Black: the light look.' : 'System default follows your phone, day and night.';
    }, 'App colours');
    out.textContent = 'System default follows your phone, day and night.';
    box.appendChild(picks); box.appendChild(pair); box.appendChild(out);
  };

  function initDemos() {
    $$('[data-demo]').forEach(function (box) {
      var fn = demos[box.getAttribute('data-demo')];
      if (!fn) return;
      try { fn(box); } catch (err) { if (window.console) console.error('demo', box.id, err); }
    });
  }

  // ---------------------------------------------------------------- start
  function frame() { barUpdate(); stagesUpdate(); }
  function start() {
    root.classList.add('js');
    try { wrapShots(); } catch (e) { if (window.console) console.error(e); }
    try { buildStages(); } catch (e2) { if (window.console) console.error(e2); }
    try { initHero(); } catch (e3) { if (window.console) console.error(e3); }
    initDemos();
    window.addEventListener('scroll', onScroll, { passive: true });
    window.addEventListener('resize', onScroll);
    if (wideMq && wideMq.addEventListener) wideMq.addEventListener('change', function () { stages.forEach(function (s) { s.step = -1; }); onScroll(); });
    setInterval(autoAdvance, 3400);
    frame();
    // chapter images in the stage load as the phone comes near
    setTimeout(frame, 400);
  }
  if (doc.readyState === 'loading') doc.addEventListener('DOMContentLoaded', start); else start();
})();
