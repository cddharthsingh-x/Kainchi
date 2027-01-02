'use strict';
/* Learning Kainchi by making a post.
   Seven moves on the real app, with a light on the one thing to tap. Every finished move cuts a slide off a strip, until all seven are loose.
   The steps watch the app instead of being told by it: each one says what to light, what may be touched and when it is done.
   Same steps and words as Tour.kt on Android. */
window.kainchiTour = k => {
  const $ = s => document.querySelector(s), KEY = 'kainchi-tour', MOVES = 7, still = k.still, mouse = matchMedia('(hover:hover)').matches;
  const Tap = mouse ? 'Click' : 'Tap', tap = Tap.toLowerCase();
  const kept = (() => { try { return JSON.parse(localStorage.getItem(KEY)) || {}; } catch (e) { return {}; } })();
  const keep = o => { Object.assign(kept, o); try { localStorage.setItem(KEY, JSON.stringify(kept)); } catch (e) {} };
  const strip = (cut = 0, cls = '') => `<div class="tcuts ${cls}" style="--n:${MOVES}" aria-hidden="true">${Array.from({length:MOVES}, (_, i) => `<i style="background-position-x:${i / (MOVES - 1) * 100}%"${i < cut ? ' class="cut"' : ''}>${i < MOVES - 1 ? '<b></b>' : ''}</i>`).join('')}</div>`;
  const took = ms => { const s = Math.max(1, Math.round(ms / 1000)); return s < 60 ? `${s} s` : `${Math.floor(s / 60)} min${s % 60 ? ` ${s % 60} s` : ''}`; };

  /* ---- what the steps look at ---- */
  const P = () => k.P, photos = () => P().els.filter(e => e.t === 'img' && e.src && P().assets[e.src]);
  const box = s => { const e = typeof s === 'string' ? $(s) : s; if (!e || !e.getClientRects().length) return null; const r = e.getBoundingClientRect(), p = e.closest('#panel > *') && $('#panel').getBoundingClientRect(), y = p ? Math.max(r.top, p.top) : r.top; return {x:r.left, y, w:r.width, h:Math.max(0, (p ? Math.min(r.bottom, p.bottom) : r.bottom) - y)}; };
  // the middle card of the first page, whichever it is
  const card = () => { const mid = innerWidth / 2; return [...document.querySelectorAll('#flow .fcardx')].map(c => c.firstElementChild).sort((a, b) => { const d = e => { const r = e.getBoundingClientRect(); return Math.abs(r.left + r.width / 2 - mid); }; return d(a) - d(b); })[0]; };
  // an element of the design, where it is on the screen
  const onStage = e => { const s = k.stage(), v = k.view, x = s.x + v.ox + e.x * v.z, y = s.y + v.oy + e.y * v.z, r = {x:Math.max(s.x, x), y:Math.max(s.y, y)}; r.w = Math.min(s.x + s.w, x + e.w * v.z) - r.x; r.h = Math.min(s.y + s.h, y + e.h * v.z) - r.y; return r; };
  // the frame to fill: a big one on the first slide that does not cross its edge yet
  const empty = () => P().els.filter(e => e.t === 'img' && !e.src && !e.lock && !e.cut).sort((a, b) => score(b) - score(a))[0];
  const score = e => { const W = k.W, c = e.x + e.w / 2; return (c > 0 && c < W ? 4 : 0) + (e.x > -W * .05 && e.x + e.w < W * 1.05 ? 2 : 0) + Math.min(1, e.w * e.h / (W * W)); };
  const mine = () => P().els.find(e => e.id === at.photo) || photos()[0];
  // what to drag over the line: the photo, or the biggest words when the photo is a small one
  const loose = () => P().els.filter(e => !e.lock && e.t !== 'trans'), hero = () => { const e = mine(); return e.w > k.W * .25 ? e : loose().filter(o => o.t === 'text' && o.x + o.w < k.W).sort((a, b) => b.w * b.h - a.w * a.h)[0] || e; };
  const seam = e => { const W = k.W, i = Math.round((e.x + e.w / 2) / W + .5); return Math.min(P().n - 1, Math.max(1, i)) * W; };   // the next cut to the right, or the last one
  const crosses = e => { const W = k.W; for (let i = 1; i < P().n; i++) if (e.x < i * W - W * .06 && e.x + e.w > i * W + W * .06) return true; return false; };
  const looks = () => JSON.stringify(P().els.filter(e => e.t === 'img').map(e => [e.id, e.frame, e.mask, e.edge, e.rad, e.bw]));
  const words = () => P().els.filter(e => e.t === 'text').length;
  const phone = () => innerWidth < 900;

  /* ---- the steps. `move` is the cut they belong to; `wait` lets the result be seen first ---- */
  const at = {};   // what was true when the step began
  const STEPS = [
    {move:0, title:'Pick a design', text:`${mouse ? 'Use the arrows' : 'Swipe'} to see a few, then ${tap} the one you like. You can look before you use it.`,
      light:card, round:26, may:'#flow, .flowt .ib', done:() => $('.tpv')},
    {move:0, title:'Pick a design', text:`${mouse ? 'Look' : 'Swipe'} through its slides. ${Tap} Use template when you are ready.`, slim:true, side:'top',
      light:'.tpv [data-x="use"]', also:'.tpv .stagep', by:'.tpv .win', round:27, may:'.tpv', back:() => !$('.tpv') && !P(), done:() => P() && P().els.length, wait:900},
    {move:1, title:'Put your photo in', text:`${Tap} the plus and choose a photo, or a few at once. Each one takes the shape of its frame.`, start:() => k.rest(),
      light:() => { const e = empty(); at.want = e.id; return onStage(e); }, dot:() => k.mid(empty()), round:10, may:'#cv', inside:true, button:'Use sample photos', press:() => k.samples(),
      done:() => photos().length, after:() => { at.photo = (photos().find(e => e.id === at.want) || photos()[0]).id; }, wait:900},
    {move:1, title:'Fill the rest', text:`Your other photos are waiting. One ${tap} puts them in the empty frames.`, when:() => k.spare(), side:'top', slim:true,
      light:'#fillBtn', also:() => k.stage(), round:27, may:'#fillBtn', done:() => !k.spare() || !box('#fillBtn'), wait:1100},
    {move:1, title:'Fill the rest', text:'There is room for more. Put sample photos in the other frames for now, or leave them empty.', when:() => k.gaps() && !k.spare(), start:() => { at.left = false; k.rest(); },
      light:() => k.stage(), open:true, quiet:true, over:'#panel', side:'bottom', may:'#tour', button:'Use sample photos', main:true, press:() => k.samples(), other:'Leave them', pass:() => { at.left = true; }, done:() => at.left || !k.gaps(), wait:700},
    {move:2, title:'Cross the line', text:() => at.tried ? `A little further, until ${at.hero.t === 'text' ? 'they lie' : 'it lies'} on both sides of the dashed line.` : `The dashed line is where Instagram swipes. Drag ${at.hero.t === 'text' ? 'the words over it, and they run' : 'your photo over it, and it runs'} on to the next slide.`,
      start:() => { const e = at.hero = hero(); at.was = new Map(loose().map(o => [o.id, [o.x, o.y]])); at.tried = false; k.hold(e.id, seam(e)); }, light:() => k.stage(), open:true, over:'#panel', side:'bottom', may:'#cv',
      path:() => { const e = at.hero, r = onStage(e), v = k.view, s = k.stage(); return [r.x + r.w / 2, r.y + r.h / 2, Math.min(s.x + s.w - 30, s.x + v.ox + seam(e) * v.z + 6), r.y + r.h / 2 - 8]; },
      done:() => { k.uncrop(); if (k.drag) return false; const l = loose().filter(e => { const o = at.was.get(e.id); return o && Math.hypot(e.x - o[0], e.y - o[1]) > 4; }), e = l.find(crosses); at.tried = l.length > 0; if (e && e.src) at.photo = e.id; return !!e; }, wait:800},
    {move:3, title:'Change its frame', text:`${Tap} Frames. There are 25 to try, from a thin gold line to film.`, start:() => { const e = mine(); k.rest(e.id); },
      light:'[data-tool="frame"]', round:26, may:'[data-tool="frame"]', done:() => k.tab === 'frame'},
    {move:3, title:'Change its frame', text:`${mouse ? 'Scroll' : 'Swipe'} the row and ${tap} any frame. It goes straight on your photo.`, slim:true, side:'top', start:() => { at.looks = looks(); },
      light:'#panel .fstrip', also:() => k.stage(), dot:'#panel .frb[aria-pressed="true"] + .frb', round:18, pad:-2, may:'#panel .fstrip, #panel .chips', back:() => k.tab !== 'frame', done:() => looks() !== at.looks, wait:1300},
    {move:4, title:'Add a few words', text:`${Tap} Text. Each style is ready to use.`, start:() => { k.rest(); at.words = words(); },
      light:'[data-tool="text"]', round:26, may:'[data-tool="text"]', done:() => k.tab === 'text'},
    {move:4, title:'Add a few words', text:`${Tap} a style you like. It lands on the slide you are looking at.`, slim:true, side:'top',
      light:'#panel', also:() => k.stage(), dot:'#panel .card.txt', round:30, pad:0, may:'#panel .card.txt', scroll:'#panel', back:() => k.tab !== 'text' && words() <= at.words, done:() => words() > at.words, wait:900},
    {move:4, title:'Add a few words', text:`Write your own here, or keep these. Drag the words on the slide to move them.`, slim:true, side:'top', button:'Next', main:true, press:() => { at.said = true; }, start:() => { at.said = false; document.activeElement.blur(); },
      light:'#tText', also:() => k.stage(), round:18, quiet:true, may:'#tText, #cv', done:() => at.said || !$('#tText')},
    {move:5, title:'See it swipe', text:`${Tap} the eye to see your post the way Instagram shows it.`, start:() => k.rest(),
      light:'#bPreview', round:22, may:'#bPreview', done:() => $('#igSc img')},
    {move:5, title:'See it swipe', text:mouse ? 'Scroll to the next slide. Your photo carries on across the cut.' : 'Swipe to the next slide. Your photo carries on across the cut.', slim:true, side:'bottom',
      light:'#igSc', by:'#igSc', round:4, swipe:true, may:'#igSc', back:() => !$('#igSc'), done:() => { const s = $('#igSc'); return s && s.scrollLeft > s.clientWidth * .6; }, after:() => { at.seen = true; }, wait:1100},
    {move:6, title:'Make the cut', text:`${Tap} Export. Kainchi cuts the strip into slides, in the order you post them.`, start:() => k.shut(),
      light:'#bExport', round:22, may:'#bExport', done:() => $('.cutv')},
  ];

  /* ---- running it ---- */
  let on = false, greeting = false, i = 0, cuts = 0, t0 = 0, busy = false, since = 0, root, shade, hole, cur2 = null, tip, dot, path, cur = null, tipAt = null, last = 0, raf = 0, said = '';
  const step = () => STEPS[i], val = v => typeof v === 'function' ? v() : v;

  function start(){
    if (on) return; on = true; i = 0; cuts = 0; busy = false; cur = cur2 = tipAt = null; said = ''; t0 = performance.now(); delete at.photo; keep({seen:1});
    document.body.classList.add('touring');
    root = document.createElement('div'); root.id = 'tour';
    root.innerHTML = `<svg class="tshade" aria-hidden="true"><path fill-rule="evenodd"/></svg><div class="thole"></div><div class="tpath" hidden></div><div class="tdot"></div><section class="tcard" aria-label="Learning Kainchi"></section>`;
    document.body.append(root); hole = root.querySelector('.thole'); shade = root.querySelector('path'); tip = root.querySelector('.tcard'); dot = root.querySelector('.tdot'); path = root.querySelector('.tpath');
    tip.innerHTML = `${strip()}<div class="thd"><h3></h3><p></p><button class="tskip">Skip</button></div><p role="status"></p><div class="row" hidden><button class="btn s"></button><button class="btn s"></button></div>`;
    tip.querySelector('.tskip').onclick = () => stop(true);
    tip.querySelector('.row').onclick = ev => { const s = step(), b = ev.target.closest('.btn'); if (busy || !s || !b) return; b === b.parentNode.firstElementChild ? s.press() : s.pass(); };
    k.fade(root); enter(0); last = performance.now(); raf = requestAnimationFrame(tick);
  }
  function stop(skipped){
    if (!on) return; on = false; cancelAnimationFrame(raf); const r = root; if (still) r.remove(); else r.animate([{opacity:1}, {opacity:0}], {duration:200, fill:'forwards'}).onfinish = () => r.remove();
    document.body.classList.remove('touring'); if (skipped) { if (!P()) k.shut(); k.toast('You can pick this up again from the menu'); } k.changed();
  }
  function enter(n){
    i = n; busy = false; const s = step(); if (s.start) s.start(); say(true);
    const b = tip.querySelector('.row'), [b1, b2] = b.children; b.hidden = !s.button; b1.textContent = s.button || ''; b1.classList.toggle('p', !!s.main); b2.textContent = s.other || ''; b2.hidden = !s.other; since = performance.now();
    tip.classList.toggle('slim', !!s.slim && phone()); tip.classList.toggle('main', !!s.main); hole.classList.toggle('open', !!s.open);
    tip.querySelectorAll('.tcuts i').forEach((e, j) => e.classList.toggle('next', j === cuts));
  }
  function say(fresh){
    const s = step(), t = val(s.text); if (!fresh && t === said) return; said = t; const h = tip.querySelector('h3'), was = h.textContent; h.textContent = s.title;
    tip.querySelectorAll('p').forEach(p => { p.textContent = t; k.fade(p, 260); }); if (was !== s.title) k.fade(h, 260);
  }
  // the blade falls, the piece takes its color and comes loose
  function cut(){
    const e = tip.querySelectorAll('.tcuts i')[cuts++]; if (!e) return; drop(e, 0); if (navigator.vibrate) navigator.vibrate(12);
  }
  function drop(e, delay){
    const b = e.querySelector('b'), free = () => { e.classList.remove('next'); e.classList.add('cut'); }; if (still) return free();
    if (b) { b.animate([{transform:'scaleY(0)'}, {transform:'scaleY(1)'}], {duration:220, delay, easing:'cubic-bezier(.6,0,.2,1)', fill:'both'}); b.animate([{opacity:1}, {opacity:0}], {duration:200, delay:delay + 300, fill:'forwards'}); }
    setTimeout(free, delay + 200);
  }
  async function next(){
    busy = true; const s = step(), then = STEPS.slice(i + 1).find(q => !q.when || q.when()), ends = !then || then.move !== s.move; if (s.after) s.after();
    if (ends) cut(); root.classList.toggle('busy', !!s.wait);   // the light goes up, to see what happened
    if (!STEPS[i + 1]) return finish();
    await new Promise(r => setTimeout(r, still ? 0 : s.wait || (ends ? 600 : 120))); if (!on) return; root.classList.remove('busy');
    let n = i + 1; while (STEPS[n].when && !STEPS[n].when()) n++; enter(n);
  }

  function tick(now){
    if (!on) return; raf = requestAnimationFrame(tick); const dt = Math.min(.05, (now - last) / 1000); last = now; const s = step(); if (!s) return;
    if (!busy) {
      if (s.back && s.back()) return enter(i - 1);
      if (s.done()) { next(); } else say();
    }
    if (now - since < 900) reveal();
    const r = look(s.light) || cur; if (!r) return;
    const small = Math.min(r.w, r.h) < 70 && !s.path; hole.classList.toggle('beat', small && !busy && !s.quiet); dot.style.opacity = small || busy || s.quiet || r.w < 4 ? 0 : '';
    const pad = s.open ? 0 : s.pad ?? 5, want = {x:r.x - pad, y:r.y - pad, w:r.w + pad * 2, h:r.h + pad * 2}, b = s.also && look(s.also); cur = glide(cur, want, dt); cur2 = b ? glide(cur2 || {x:b.x + b.w / 2, y:b.y + b.h / 2, w:0, h:0}, b, dt) : null;
    hole.style.cssText = `width:${cur.w}px;height:${cur.h}px;transform:translate(${cur.x}px,${cur.y}px);border-radius:${s.round || 0}px`;
    shade.setAttribute('d', `M0 0H${innerWidth}V${innerHeight}H0Z${ring(cur, s.round || 0)}${cur2 ? ring(cur2, 0) + both(cur, cur2, s.round || 0) : ''}`);
    tipAt = glide(tipAt, place(want, s), dt); tip.style.transform = `translate(${tipAt.x}px,${tipAt.y}px)`;
    finger(s, r, now);
  }
  // where two holes overlap, even-odd would fill them in again, so the shared part is cut once more
  const both = (a, b, r) => { const x = Math.max(a.x, b.x), y = Math.max(a.y, b.y), w = Math.min(a.x + a.w, b.x + b.w) - x, h = Math.min(a.y + a.h, b.y + b.h) - y; return w > 0 && h > 0 ? ring({x, y, w, h}, r) : ''; };
  // on a short screen the lit thing can be further down its panel
  function reveal(){
    const p = $('#panel'), e = typeof step().light === 'string' && $(step().light); if (!e || e === p || !p.contains(e)) return;
    const a = p.getBoundingClientRect(), b = e.getBoundingClientRect(), y = b.bottom > a.bottom ? Math.min(b.bottom - a.bottom, b.top - a.top) : Math.min(0, b.top - a.top); if (Math.abs(y) > 1) p.scrollTop += y;
  }
  const look = l => { try { const q = typeof l === 'function' ? l() : l; return !q ? null : typeof q === 'string' || q.nodeType ? box(q) : q; } catch (e) { return null; } };
  const ring = (q, r) => { r = Math.max(0, Math.min(r, q.w / 2, q.h / 2)); const a = (x, y) => `a${r} ${r} 0 0 1 ${x} ${y}`; return `M${q.x + r} ${q.y}h${q.w - 2 * r}${a(r, r)}v${q.h - 2 * r}${a(-r, r)}h${2 * r - q.w}${a(-r, -r)}v${2 * r - q.h}${a(r, -r)}Z`; };
  const glide = (a, b, dt) => { if (!a || still) return {...b}; const f = 1 - Math.exp(-dt * 13), o = {}; for (const q in b) o[q] = Math.abs(b[q] - a[q]) < .3 ? b[q] : a[q] + (b[q] - a[q]) * f; return o; };
  // below what is lit, or above it, or beside it: wherever there is room. On a wide screen some steps name a better place, over or by something else
  function place(r, s){
    const w = tip.offsetWidth, h = tip.offsetHeight, g = 14, m = 12, VW = innerWidth, VH = innerHeight, full = Math.min(366, VW - 24), X = x => Math.max(m, Math.min(VW - w - m, x)), Y = y => Math.max(m, Math.min(VH - h - m, y)), mid = X(r.x + r.w / 2 - w / 2);
    const css = getComputedStyle(tip), safe = parseFloat(css.getPropertyValue('--st')) || 0, foot = parseFloat(css.getPropertyValue('--sb')) || 0, low = {x:X(VW / 2 - w / 2), y:VH - h - m - 10};
    const at = (x, y, fits, w = full) => { if (fits) tip.style.width = w + 'px'; return fits && {x, y}; };
    if (s.side === 'top' && phone()) return at(mid, m + safe, true); if (s.side === 'bottom' && phone()) return at(low.x, VH - h - m - foot, true);
    // beside something there may be room only for a narrower card; what happens on the canvas stays in view above it
    const beside = b => Y(s.also && b === r ? VH : b.y + b.h / 2 - h / 2), right = b => { const q = Math.min(full, VW - m - b.x - b.w - g); return at(b.x + b.w + g, beside(b), q >= 230, q); }, left = b => { const q = Math.min(full, b.x - m - g); return at(b.x - g - q, beside(b), q >= 230, q); };
    const over = !phone() && s.over && look(s.over), by = !phone() && s.by && look(s.by);
    if (over) return at(X(over.x + over.w / 2 - w / 2), Y(over.y + over.h - h - m), true, Math.min(full, over.w - m * 2));
    if (by) return left(by) || right(by) || at(low.x, low.y, true);
    const under = () => at(mid, r.y + r.h + g, r.y + r.h + g + h + m <= VH), above = () => at(mid, r.y - h - g, r.y - h - g >= m);
    return (r.h > VH * .5 ? right(r) || left(r) || under() || above() : under() || above() || right(r) || left(r)) || at(low.x, low.y, true);
  }
  function finger(s, r, now){
    const line = s.path && s.path(), sw = s.swipe; dot.classList.toggle('drag', !!(line || sw)); path.hidden = !line || busy || k.drag;
    if (line || sw) {
      const [x0, y0, x1, y1] = line || [r.x + r.w * .78, r.y + r.h * .55, r.x + r.w * .24, r.y + r.h * .55], T = 2200, q = still ? .5 : (now % T) / T, e = Math.min(1, Math.max(0, (q - .16) / .5)), m = e < .5 ? 4 * e ** 3 : 1 - (2 - 2 * e) ** 3 / 2;
      if (k.drag || busy) dot.style.opacity = 0; else if (!still) dot.style.opacity = q < .1 ? q * 10 : q > .82 ? Math.max(0, 1 - (q - .82) / .1) : 1;
      dot.style.transform = `translate(${x0 + (x1 - x0) * m}px,${y0 + (y1 - y0) * m}px)`;
      if (line) { const len = Math.hypot(x1 - x0, y1 - y0); path.style.width = len * m + 'px'; path.style.transform = `translate(${x0}px,${y0}px) rotate(${Math.atan2(y1 - y0, x1 - x0)}rad)`; path.style.opacity = dot.style.opacity; }
      return;
    }
    const d = s.dot && look(s.dot), c = d || r; dot.style.transform = `translate(${c.x + c.w / 2}px,${c.y + c.h / 2}px)`;
  }

  /* ---- only the lit thing can be touched. Anything else makes the light blink ---- */
  function guard(ev){
    if (!on || !ev.isTrusted && ev.type !== 'click') return; const t = ev.target; if (!(t instanceof Element) || t.closest('#tour') || t.id === 'file') return;
    const s = step(); let ok = s && !busy && t.closest(s.may);
    if (ok && s.inside && cur && ev.clientX != null) ok = ev.clientX >= cur.x && ev.clientX <= cur.x + cur.w && ev.clientY >= cur.y && ev.clientY <= cur.y + cur.h;
    if (!ok && ev.type === 'wheel') ok = s && !busy && (s.scroll && t.closest(s.scroll));
    if (ok) return; ev.stopPropagation(); if (ev.cancelable && ev.type !== 'pointerdown') ev.preventDefault();
    if (ev.type === 'pointerdown' && !busy) { hole.classList.remove('nudge'); void hole.offsetWidth; hole.classList.add('nudge'); }
  }
  for (const t of ['pointerdown', 'click', 'dblclick', 'wheel']) window.addEventListener(t, guard, {capture:true, passive:false});
  window.addEventListener('keydown', ev => { if (ev.key !== 'Escape' || !on && !greeting) return; ev.stopPropagation(); ev.preventDefault(); on ? stop($('#tour .tcard')) : greeted(); }, true);

  /* ---- the end: the whole strip, loose ---- */
  function finish(){
    const ms = performance.now() - t0, again = kept.done, best = Math.min(ms, kept.best || Infinity); root.classList.add('away');
    const wait = () => { if (!on) return; if (!$('.cutv')) return stop(); if (!$('[data-ex]')) return setTimeout(wait, 150); setTimeout(show, still ? 0 : 1100); };
    const show = () => {
      if (!on) return; cancelAnimationFrame(raf); keep({done:(kept.done || 0) + 1, best}); k.changed();
      root.innerHTML = `<div class="tend"><div class="sheet tsheet" role="dialog" aria-label="All seven moves done">${strip()}<h3 class="xl">${again ? `Done in ${took(ms)}` : 'That was your first post'}</h3>
        <p class="note">${again ? `Your best is ${took(best)}.` : `Seven moves in ${took(ms)}.`} It is saved in Your projects, so you can change it any time.</p><p class="note">The other tools work the same way: open one, then ${tap} what you like.</p>
        <div class="row two"><button class="btn" data-t="home">Go home</button><button class="btn p" data-t="see">See my slides</button></div></div></div>`;
      const end = root.firstElementChild, sh = end.firstElementChild; root.classList.remove('away'); k.fade(end, 240); k.rise(sh); sh.querySelectorAll('.tcuts i').forEach((e, j) => drop(e, 320 + j * 110));
      const b = sh.querySelector('[data-t="see"]'); b.focus({preventScroll:true});
      end.onclick = ev => { const x = ev.target.closest('[data-t]'); if (!x && ev.target !== end) return; stop(); if (x && x.dataset.t === 'home') k.home(); };
    };
    wait();
  }

  /* ---- the ways in ---- */
  // once, for someone with nothing here yet
  function greet(){
    if (on || kept.seen || !k.blank()) return; keep({seen:1}); greeting = true; document.body.classList.add('touring');
    const m = k.modal(`<div class="sheet tsheet">${strip(0, 'live')}<h3 class="xl">Make your first post</h3><p class="note">Seven small moves, about two minutes. Each one you finish cuts a slide off this strip.</p><div class="row two"><button class="btn" data-x="no">Not now</button><button class="btn p" data-x="go">Show me</button></div></div>`);
    setTimeout(() => { const e = m.querySelector('.tcuts i'); if (e) drop(e, 0); }, still ? 0 : 1000);
    m.onclick = ev => { const x = ev.target.closest('[data-x]'); if (ev.target === m || x) greeted(x && x.dataset.x === 'go'); };
  }
  function greeted(yes){ greeting = false; k.shut(); document.body.classList.remove('touring'); if (yes) begin(); }
  function begin(){ k.front(); setTimeout(start, still ? 0 : 260); }
  const pill = () => kept.done || !k.few() ? '' : `<button class="bpill tpill" data-learn><span class="tcuts" style="--n:3">${[0, 1, 2].map(j => `<i style="background-position-x:${j * 50}%"></i>`).join('')}</span>New here? Learn it in seven moves</button>`;
  return {greet, begin, pill, note:() => kept.done ? `Best ${took(kept.best)}` : 'Seven moves', get on(){ return on; }, get step(){ return on ? i : -1; }, get photo(){ return at.photo; }, get hero(){ return at.hero && at.hero.id; }};
};
