'use strict';
{
/* ================= Basics ================= */
const $ = s => document.querySelector(s);
const esc = s => String(s).replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const uid = () => Math.random().toString(36).slice(2, 10);
const clamp = (v, a, b) => Math.max(a, Math.min(b, v));
const deg = Math.PI / 180;
const clone = o => JSON.parse(JSON.stringify(o));
function rng(seed){ let a = seed >>> 0; return () => { a = a + 0x6D2B79F5 | 0; let t = Math.imul(a ^ a >>> 15, 1 | a); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; }; }

const FORMATS = {
  square:   {w:1080, h:1080, label:'Square', sub:'1:1 carousel', n:3},
  portrait: {w:1080, h:1350, label:'Portrait', sub:'4:5 carousel', n:3},
  story:    {w:1080, h:1920, label:'Story', sub:'9:16 stories', n:3},
  post:     {w:1080, h:1350, label:'Single post', sub:'one 4:5 image', n:1},
  wide:     {w:1080, h:566,  label:'Landscape', sub:'1.91:1 carousel', n:3},
};
const FONTS = [['Bodoni Moda','Couture'],['Figtree','Plain'],['Nothing You Could Do','Note'],['Inter','Clean'],['Anton','Bold'],['Bebas Neue','Poster'],['Playfair Display','Elegant'],['DM Serif Display','Serif'],['Caveat','Hand'],['Permanent Marker','Marker'],['Pacifico','Script'],['Space Grotesk','Tech'],['Archivo Black','Heavy'],['Shrikhand','Retro'],['Courier Prime','Type'],['Sora','Round'],['Unbounded','Wide']];
const SWATCH = ['#ffffff','#111111','#ff5a4e','#ffd23f','#4cd6a1','#3a86ff','#8e6cff','#ff8fc7','#f4e9d8','#2b2d42','#0b6e4f','#ff9f1c'];
const PALETTES = [
  ['#ffd6e0','#ffefcf','#c1f0e8','#d4c1ff'],['#ff5a4e','#ffd23f','#ffffff','#1a0f0e'],['#0f1b2d','#1f4e79','#7fb3d5','#f6f1ea'],
  ['#f6f1ea','#e8d5b7','#b08968','#3d2c1e'],['#141414','#2a2a2a','#ff3d7f','#ffe66d'],['#e3f2e1','#a8d5ba','#4a9b7f','#1d3b2f'],
  ['#fde2e4','#fad2e1','#bee1e6','#cddafd'],['#ff6b35','#f7c59f','#efefd0','#004e89'],['#2d00f7','#8900f2','#e500a4','#ffb3ef'],
  ['#fefae0','#dda15e','#bc6c25','#283618'],['#001219','#0a9396','#94d2bd','#ee9b00'],['#ffcad4','#f4acb7','#9d8189','#ffe5d9'],
];
const EMOJI = {
  Faces:'😀 😂 🥹 😍 🤩 😎 🥳 😭 🤯 🫠 😴 🤭 🙈 💀 👻 🤡',
  Love:'❤️ 🧡 💛 💚 💙 💜 🖤 🤍 💖 💘 💕 💌 💋 🌹 🫶 💐',
  Fun:'✨ ⭐ 🌟 💫 🔥 🎉 🎊 🎈 🎁 🏆 🎵 🎧 📸 🎬 💥 💯',
  Travel:'✈️ 🌍 🗺️ 🏝️ 🏔️ 🌅 🌊 🚗 🏕️ 🗼 🚂 🧳 🌴 ⛱️ 🌙 ☀️',
  Food:'☕ 🍕 🍔 🍜 🍣 🍩 🍦 🧁 🍰 🍓 🍉 🥑 🍹 🍷 🥂 🍿',
  Nature:'🌸 🌼 🌻 🌷 🍀 🌿 🍂 🦋 🐝 🐶 🐱 🐻 🦄 🌈 ☁️ ❄️',
  Hands:'👍 ✌️ 🤞 👌 🤙 👏 🙌 💪 👀 🫡 ✍️ 👑 💎 🕶️ 💅 🎀',
};
const DOODLES = [['sparkle','Sparkle'],['star','Star'],['heart','Heart'],['tape','Tape'],['arrow','Arrow'],['blob','Blob'],['circle','Circle'],['rect','Box'],['line','Line'],['hex','Hex']];
const MASKS = [['rect','Square'],['circle','Circle'],['arch','Arch'],['heart','Heart'],['star','Star'],['blob','Blob'],['hex','Hex']];
const FILTERS = {
  none:{}, warm:{wa:30,sa:10,br:4}, cool:{wa:-28,co:6}, vivid:{sa:40,co:18}, fade:{fa:45,co:-12,sa:-12},
  film:{fa:22,wa:16,co:8,gr:30,vi:30}, mono:{sa:-100,co:12}, noir:{sa:-100,co:45,br:-6,vi:45},
  vintage:{wa:28,fa:30,sa:-25,gr:35,vi:35}, dream:{br:12,fa:28,sa:14,wa:-6}, golden:{wa:42,sa:22,br:6,vi:20}, punch:{co:35,sa:28,vi:25},
};
const ADJ = [['br','Brightness'],['co','Contrast'],['sa','Saturation'],['wa','Warmth'],['fa','Fade'],['vi','Vignette'],['gr','Grain']];

/* ================= Storage (IndexedDB) ================= */
let dbp = null;
function db(){
  if (!dbp) dbp = new Promise((res, rej) => {
    try { const r = indexedDB.open('kainchi', 1);
      r.onupgradeneeded = () => r.result.createObjectStore('p', {keyPath:'id'});
      r.onsuccess = () => res(r.result); r.onerror = () => rej(r.error);
    } catch (e) { rej(e); }
  });
  return dbp;
}
async function idb(mode, fn){ try { const d = await db(); return await new Promise((res, rej) => { const t = d.transaction('p', mode); const r = fn(t.objectStore('p')); t.oncomplete = () => res(r && r.result); t.onerror = () => rej(t.error); }); } catch (e) { console.warn(e); return null; } }
const dbPut = o => idb('readwrite', s => s.put(o));
const dbGet = id => idb('readonly', s => s.get(id));
const dbAll = () => idb('readonly', s => s.getAll());
const dbDel = id => idb('readwrite', s => s.delete(id));

/* ================= State ================= */
let P = null;                 // project
const imgs = {};              // asset id -> Image
let startClosed = false; // the start card was closed to begin from a blank canvas
let sel = null, cropMode = false, tab = null, hist = [], fut = [];
const view = {z:.3, ox:0, oy:0};
const fmt = () => FORMATS[P.format];
const W = () => fmt().w, H = () => fmt().h, TW = () => W() * P.n;
const selEl = () => P && P.els.find(e => e.id === sel);

function newProject(format){
  const f = FORMATS[format];
  return {id:uid(), name:'Untitled', format, n:f.n, created:Date.now(), updated:Date.now(),
    bg:{type:'solid', c:['#f6f1ea','#ffd6e0','#c1f0e8','#d4c1ff'], angle:30, seed:7, pat:'none', pc:'#000000', po:.12, img:null},
    els:[], assets:{}, tray:[]};
}

/* ================= Assets ================= */
function loadImg(id){
  if (imgs[id]) return imgs[id].ready;
  const im = new Image();
  im.ready = new Promise(r => { im.onload = () => { r(im); dirty(); }; im.onerror = () => r(null); });
  im.src = P.assets[id];
  imgs[id] = im;
  return im.ready;
}
const importing = new Set();   // photos still being brought in, which autosave must not throw away
async function importFile(file){
  const url = URL.createObjectURL(file);
  const im = await new Promise((res, rej) => { const i = new Image(); i.onload = () => res(i); i.onerror = rej; i.src = url; });
  const s = Math.min(1, 2048 / Math.max(im.naturalWidth, im.naturalHeight));
  const c = document.createElement('canvas'); c.width = Math.round(im.naturalWidth * s); c.height = Math.round(im.naturalHeight * s);
  c.getContext('2d').drawImage(im, 0, 0, c.width, c.height);
  URL.revokeObjectURL(url);
  const png = /png|webp|gif/.test(file.type);
  const id = uid(); importing.add(id);
  P.assets[id] = c.toDataURL(png ? 'image/png' : 'image/jpeg', .9);
  await loadImg(id);
  return {id, w:c.width, h:c.height};
}
const inner = e => e.part ? inner(e.part.el) : e;   // what a cut part shows a piece of
const srcs = e => [(e = inner(e)).src, e.cut && e.cut.src].filter(Boolean);
function pruneAssets(){
  const used = new Set(P.els.flatMap(srcs));
  if (P.bg.img) used.add(P.bg.img);
  for (const id of P.tray || []) used.add(id);
  for (const id of importing) used.add(id);
  for (const h of hist.concat(fut)) { const s = JSON.parse(h); s.els.flatMap(srcs).forEach(id => used.add(id)); s.bg.img && used.add(s.bg.img); }
  for (const k of Object.keys(P.assets)) if (!used.has(k)) { delete P.assets[k]; delete imgs[k]; }
}

/* ---- Photo filters, computed per pixel so they work in every browser ---- */
const fcache = new Map();
function filterOf(e){ return Object.assign({}, FILTERS[e.fp || 'none'], e.fx || {}); }
function needsPixels(f){ return ['br','co','sa','wa','fa'].some(k => f[k]); }
function getSrc(e, hi){
  const im = imgs[e.src];
  if (!im || !im.complete || !im.naturalWidth) return null;
  const f = filterOf(e);
  if (!needsPixels(f)) return im;
  const key = e.src + JSON.stringify(f) + (hi ? 'H' : 'L');
  if (fcache.has(key)) return fcache.get(key);
  const s = hi ? 1 : Math.min(1, 900 / Math.max(im.naturalWidth, im.naturalHeight));
  const c = document.createElement('canvas'); c.width = Math.max(1, Math.round(im.naturalWidth * s)); c.height = Math.max(1, Math.round(im.naturalHeight * s));
  const x = c.getContext('2d', {willReadFrequently:true}); x.drawImage(im, 0, 0, c.width, c.height);
  const d = x.getImageData(0, 0, c.width, c.height), p = d.data;
  const br = (f.br || 0) * 1.6, ct = (f.co || 0) * 1.28, cf = (259 * (ct + 255)) / (255 * (259 - ct));
  const sa = 1 + (f.sa || 0) / 100, wa = (f.wa || 0) * .35, fa = (f.fa || 0) / 100;
  for (let i = 0; i < p.length; i += 4) {
    let r = p[i], g = p[i+1], b = p[i+2];
    r += br; g += br; b += br;
    r = cf * (r - 128) + 128; g = cf * (g - 128) + 128; b = cf * (b - 128) + 128;
    const l = .299 * r + .587 * g + .114 * b;
    r = l + (r - l) * sa; g = l + (g - l) * sa; b = l + (b - l) * sa;
    r += wa; g += wa * .25; b -= wa;
    if (fa) { r = r * (1 - fa * .35) + 70 * fa * .5; g = g * (1 - fa * .35) + 66 * fa * .5; b = b * (1 - fa * .35) + 74 * fa * .5; }
    p[i] = r; p[i+1] = g; p[i+2] = b;
  }
  x.putImageData(d, 0, 0);
  fcache.set(key, c);
  if (fcache.size > 40) fcache.delete(fcache.keys().next().value);
  return c;
}
let grainPat = null;
function grain(ctx){
  if (!grainPat) { const c = document.createElement('canvas'); c.width = c.height = 200; const x = c.getContext('2d'); const d = x.createImageData(200, 200); const r = rng(3);
    for (let i = 0; i < d.data.length; i += 4) { const v = r() * 255; d.data[i] = d.data[i+1] = d.data[i+2] = v; d.data[i+3] = 255; }
    x.putImageData(d, 0, 0); grainPat = c; }
  return ctx.createPattern(grainPat, 'repeat');
}

/* ================= Drawing ================= */
function rr(ctx, x, y, w, h, r){ r = Math.max(0, Math.min(r, w / 2, h / 2)); ctx.moveTo(x + r, y); ctx.arcTo(x + w, y, x + w, y + h, r); ctx.arcTo(x + w, y + h, x, y + h, r); ctx.arcTo(x, y + h, x, y, r); ctx.arcTo(x, y, x + w, y, r); ctx.closePath(); }
function path(ctx, k, w, h, r = 0, seed = 1){
  const x = -w / 2, y = -h / 2;
  ctx.beginPath();
  switch (k) {
    case 'circle': ctx.ellipse(0, 0, w / 2, h / 2, 0, 0, Math.PI * 2); break;
    case 'arch': { const ry = Math.min(w / 2, h); ctx.moveTo(x, y + h); ctx.lineTo(x, y + ry); ctx.ellipse(0, y + ry, w / 2, ry, 0, Math.PI, Math.PI * 2); ctx.lineTo(x + w, y + h); ctx.closePath(); break; }
    case 'heart': ctx.moveTo(0, y + h * .28);
      ctx.bezierCurveTo(0, y, x, y, x, y + h * .32); ctx.bezierCurveTo(x, y + h * .62, -w * .1, y + h * .78, 0, y + h);
      ctx.bezierCurveTo(w * .1, y + h * .78, w / 2, y + h * .62, w / 2, y + h * .32); ctx.bezierCurveTo(w / 2, y, 0, y, 0, y + h * .28); ctx.closePath(); break;
    case 'star': for (let i = 0; i < 10; i++) { const a = -Math.PI / 2 + i * Math.PI / 5, m = i % 2 ? .42 : 1; ctx.lineTo(Math.cos(a) * w / 2 * m, Math.sin(a) * h / 2 * m); } ctx.closePath(); break;
    case 'sparkle': ctx.moveTo(0, y); ctx.quadraticCurveTo(0, 0, w / 2, 0); ctx.quadraticCurveTo(0, 0, 0, h / 2); ctx.quadraticCurveTo(0, 0, x, 0); ctx.quadraticCurveTo(0, 0, 0, y); ctx.closePath(); break;
    case 'hex': for (let i = 0; i < 6; i++) { const a = i * Math.PI / 3; ctx.lineTo(Math.cos(a) * w / 2, Math.sin(a) * h / 2); } ctx.closePath(); break;
    case 'blob': { const R = rng(seed), n = 8, pts = []; for (let i = 0; i < n; i++) { const a = i / n * Math.PI * 2, m = .78 + R() * .22; pts.push([Math.cos(a) * w / 2 * m, Math.sin(a) * h / 2 * m]); }
      for (let i = 0; i <= n; i++) { const p0 = pts[i % n], p1 = pts[(i + 1) % n], mx = (p0[0] + p1[0]) / 2, my = (p0[1] + p1[1]) / 2; i ? ctx.quadraticCurveTo(p0[0], p0[1], mx, my) : ctx.moveTo(mx, my); } ctx.closePath(); break; }
    case 'tape': { const z = Math.min(h / 4, 14), s = h / 6; ctx.moveTo(x, y); ctx.lineTo(x + w, y); for (let i = 1; i <= 6; i++) ctx.lineTo(x + w - (i % 2 ? z : 0), y + s * i); ctx.lineTo(x, y + h); for (let i = 5; i >= 0; i--) ctx.lineTo(x + (i % 2 ? z : 0), y + s * i); ctx.closePath(); break; }
    case 'arrow': { const t = h * .32, hw = Math.min(w * .35, h); ctx.moveTo(x, -t / 2); ctx.lineTo(w / 2 - hw, -t / 2); ctx.lineTo(w / 2 - hw, y); ctx.lineTo(w / 2, 0); ctx.lineTo(w / 2 - hw, h / 2); ctx.lineTo(w / 2 - hw, t / 2); ctx.lineTo(x, t / 2); ctx.closePath(); break; }
    case 'line': rr(ctx, x, y, w, h, h / 2); break;
    default: rr(ctx, x, y, w, h, r);
  }
}
function fillStyle(ctx, c1, c2, w, h){
  if (!c2) return c1;
  const g = ctx.createLinearGradient(-w / 2, -h / 2, w / 2, h / 2); g.addColorStop(0, c1); g.addColorStop(1, c2); return g;
}

/* ---- Torn edges and slide transitions ----
   edgePts gives points along an edge of length len, each with an inward offset in [0, A].
   The same seed always gives the same tear, so exports match the editor. */
const TRANS = [['torn','Torn paper'],['ripped','Ripped'],['deckle','Deckle'],['zigzag','Pinking'],['wave','Wave'],['scallop','Scallop'],['brush','Brush']];
const TSTYLE = {
  torn:{w:120, amp:34, fill:'#ffffff', shadow:true}, ripped:{w:150, amp:36, fill:'#ffffff', fill2:'#d9c3a5', shadow:true},
  deckle:{w:90, amp:16, fill:'#f4ecdf', shadow:true}, zigzag:{w:80, amp:22, fill:'#ffffff', shadow:true},
  wave:{w:90, amp:26, fill:'#ffffff', shadow:true}, scallop:{w:90, amp:24, fill:'#ffffff', shadow:true}, brush:{w:90, amp:26, fill:'#111111', shadow:false},
};
const EDGES = [['none','Straight'],['torn','Torn'],['deckle','Deckle'],['zigzag','Pinking'],['wave','Wave'],['scallop','Scallop']];
function edgePts(kind, len, A, seed){
  const R = rng(seed), p = [];
  if (kind === 'zigzag') { const s = Math.max(4, A * .7); for (let t = 0, i = 0; t < len; t += s, i++) p.push([t, i % 2 ? A : 0]); }
  else if (kind === 'wave') { const per = Math.max(16, A * 4); for (let t = 0; t < len; t += 4) p.push([t, A / 2 * (1 + Math.sin(2 * Math.PI * t / per))]); }
  else if (kind === 'scallop') { const per = Math.max(12, A * 2.2); for (let t = 0; t < len; t += per / 10) { const u = t % per / per; p.push([t, A * (1 - Math.sin(Math.PI * u))]); } }
  else if (kind === 'perf') { const per = len / Math.max(1, Math.round(len / Math.max(8, A * 3.2))); for (let t = 0; t < len; t += per / 20) { const v = (t % per / per - .5) / .31; p.push([t, Math.abs(v) < 1 ? A * Math.sqrt(1 - v * v) : 0]); } }
  else if (kind === 'deckle') { let off = A / 2; for (let t = 0; t < len; t += 3 + R() * 5) { off = clamp(off + (R() - .5) * A * .5, A * .2, A * .8); p.push([t, off]); } }
  else if (kind === 'brush') { let off = A * .25; for (let t = 0; t < len; t += 3 + R() * 6) { off = clamp(off + (R() - .5) * A * .4, 0, A * .5); p.push([t, R() < .06 ? A : off]); } }
  else { let off = A / 2; for (let t = 0; t < len; t += 6 + R() * 14) { off = clamp(off + (R() - .5) * A * .9, 0, A); if (R() < .12) off = clamp(off + (R() < .5 ? -1 : 1) * A * .8, 0, A); p.push([t, off]); } }
  p.push([len, p.length ? p[p.length - 1][1] : 0]);
  return p;
}
// a vertical strip w × h, both long sides cut with the given edge
function stripPath(ctx, kind, w, h, A, seed){
  ctx.beginPath();
  for (const [t, o] of edgePts(kind, h, A, seed)) ctx.lineTo(w / 2 - o, -h / 2 + t);
  const l = edgePts(kind, h, A, seed + 1);
  for (let i = l.length - 1; i >= 0; i--) ctx.lineTo(-w / 2 + l[i][1], -h / 2 + l[i][0]);
  ctx.closePath();
}
// a w × h rectangle whose sides listed in `sides` (t, r, b, l) are cut with the given edge
function edgeRect(ctx, kind, w, h, A, seed, sides){
  const x = -w / 2, y = -h / 2, on = s => sides.includes(s);
  ctx.beginPath(); ctx.moveTo(x, y);
  if (on('t')) for (const [t, o] of edgePts(kind, w, A, seed)) ctx.lineTo(x + t, y + o); else ctx.lineTo(x + w, y);
  if (on('r')) for (const [t, o] of edgePts(kind, h, A, seed + 1)) ctx.lineTo(x + w - o, y + t); else ctx.lineTo(x + w, y + h);
  if (on('b')) for (const [t, o] of edgePts(kind, w, A, seed + 2)) ctx.lineTo(x + w - t, y + h - o); else ctx.lineTo(x, y + h);
  if (on('l')) for (const [t, o] of edgePts(kind, h, A, seed + 3)) ctx.lineTo(x + o, y + h - t); else ctx.lineTo(x, y);
  ctx.closePath();
}
function paperShadow(ctx){ ctx.shadowColor = 'rgba(0,0,0,.3)'; ctx.shadowBlur = 22; ctx.shadowOffsetY = 6; }
function drawTrans(ctx, e){
  const k = e.shape || 'torn', A = e.amp == null ? 30 : e.amp, s = e.seed || 1, w = e.w, h = e.h;
  ctx.save();
  if (e.flip) ctx.scale(-1, 1);
  if (e.shadow) paperShadow(ctx);
  if (k === 'ripped') {
    ctx.fillStyle = e.fill2 || '#d9c3a5'; stripPath(ctx, 'torn', w, h, A, s); ctx.fill();
    ctx.shadowColor = 'transparent'; ctx.fillStyle = e.fill || '#ffffff'; stripPath(ctx, 'torn', w * .6, h, A * .55, s + 7); ctx.fill();
  } else {
    ctx.fillStyle = e.fill || '#ffffff'; stripPath(ctx, k, w, h, A, s); ctx.fill();
  }
  ctx.restore();
}

function drawBg(ctx, T, Hh, hi){
  const b = P.bg; ctx.save();
  ctx.fillStyle = b.c[0]; ctx.fillRect(0, 0, T, Hh);
  if (b.type === 'linear') {
    const a = b.angle * deg, cx = T / 2, cy = Hh / 2, r = Math.abs(T / 2 * Math.cos(a)) + Math.abs(Hh / 2 * Math.sin(a));
    const g = ctx.createLinearGradient(cx - Math.cos(a) * r, cy - Math.sin(a) * r, cx + Math.cos(a) * r, cy + Math.sin(a) * r);
    const cs = b.c.slice(0, b.stops || 3); cs.forEach((c, i) => g.addColorStop(i / Math.max(1, cs.length - 1), c));
    ctx.fillStyle = g; ctx.fillRect(0, 0, T, Hh);
  } else if (b.type === 'aurora') {
    const R = rng(b.seed), n = Math.max(3, Math.round(T / Hh * 2.2));
    for (let i = 0; i < n; i++) {
      const x = (i + .5) / n * T + (R() - .5) * T / n, y = R() * Hh, rad = Hh * (.45 + R() * .5);
      const g = ctx.createRadialGradient(x, y, 0, x, y, rad); const c = b.c[1 + i % 3];
      g.addColorStop(0, c); g.addColorStop(1, c + '00'); ctx.fillStyle = g; ctx.fillRect(0, 0, T, Hh);
    }
  }
  if (b.img && imgs[b.img] && imgs[b.img].naturalWidth) {
    const im = imgs[b.img], s = Math.max(T / im.naturalWidth, Hh / im.naturalHeight);
    ctx.drawImage(im, (T - im.naturalWidth * s) / 2, (Hh - im.naturalHeight * s) / 2, im.naturalWidth * s, im.naturalHeight * s);
  }
  if (b.pat && b.pat !== 'none') {
    ctx.globalAlpha = b.po; ctx.fillStyle = b.pc; ctx.strokeStyle = b.pc;
    const g = 54;
    if (b.pat === 'grain') { ctx.fillStyle = grain(ctx); ctx.globalCompositeOperation = 'overlay'; ctx.globalAlpha = Math.min(1, b.po * 2); ctx.fillRect(0, 0, T, Hh); }
    else { ctx.beginPath();
      if (b.pat === 'dots') for (let x = g / 2; x < T; x += g) for (let y = g / 2; y < Hh; y += g) { ctx.moveTo(x + 5, y); ctx.arc(x, y, 5, 0, 7); }
      if (b.pat === 'grid') { ctx.lineWidth = 2; for (let x = 0; x < T; x += g) { ctx.moveTo(x, 0); ctx.lineTo(x, Hh); } for (let y = 0; y < Hh; y += g) { ctx.moveTo(0, y); ctx.lineTo(T, y); } }
      if (b.pat === 'lines') { ctx.lineWidth = 2; for (let y = g; y < Hh; y += g) { ctx.moveTo(0, y); ctx.lineTo(T, y); } }
      if (b.pat === 'stripes') { ctx.lineWidth = 18; for (let x = -Hh; x < T; x += g * 1.4) { ctx.moveTo(x, Hh); ctx.lineTo(x + Hh, 0); } }
      b.pat === 'dots' ? ctx.fill() : ctx.stroke(); }
  }
  ctx.restore();
}

function textFont(e){ return `${e.it ? 'italic ' : ''}${e.bold ? 700 : 400} ${e.fs}px "${e.font}", sans-serif`; }
function layoutText(ctx, e){
  ctx.font = textFont(e);
  if ('letterSpacing' in ctx) ctx.letterSpacing = (e.ls || 0) + 'px';
  const pad = e.bg && e.bgm !== 'none' ? e.fs * .35 : 0, max = Math.max(10, e.w - pad * 2);
  const raw = (e.up ? e.text.toUpperCase() : e.text) || ' ', lines = [];
  for (const para of raw.split('\n')) {
    let cur = '';
    for (const word of para.split(' ')) { const t = cur ? cur + ' ' + word : word; if (ctx.measureText(t).width > max && cur) { lines.push(cur); cur = word; } else cur = t; }
    lines.push(cur);
  }
  const lh = e.fs * (e.lh || 1.15);
  return {lines, lh, pad, h:lines.length * lh + pad * 2};
}
function drawText(ctx, e){
  const L = layoutText(ctx, e), w = e.w, h = L.h;
  ctx.textBaseline = 'middle'; ctx.textAlign = e.al || 'center';
  const tx = e.al === 'left' ? -w / 2 + L.pad : e.al === 'right' ? w / 2 - L.pad : 0;
  if (e.bg && e.bgm === 'block') { ctx.fillStyle = e.bg; path(ctx, 'rect', w, h, e.fs * .3); ctx.fill(); }
  L.lines.forEach((ln, i) => {
    const y = -h / 2 + L.pad + L.lh * (i + .5);
    if (e.bg && e.bgm === 'line' && ln.trim()) {
      const lw = ctx.measureText(ln).width + e.fs * .5, bx = e.al === 'left' ? tx - e.fs * .25 : e.al === 'right' ? tx - lw + e.fs * .25 : -lw / 2;
      ctx.fillStyle = e.bg; ctx.beginPath(); rr(ctx, bx, y - L.lh / 2, lw, L.lh + 1, e.fs * .22); ctx.fill();
    }
    ctx.save();
    if (e.sh === 'soft') { ctx.shadowColor = 'rgba(0,0,0,.35)'; ctx.shadowBlur = e.fs * .25; ctx.shadowOffsetY = e.fs * .06; }
    if (e.sh === 'hard') { ctx.shadowColor = e.sc || '#000'; ctx.shadowOffsetX = ctx.shadowOffsetY = Math.max(2, e.fs * .07); }
    if (e.sh === 'glow') { ctx.shadowColor = e.color; ctx.shadowBlur = e.fs * .45; }
    if (e.sw) { ctx.lineJoin = 'round'; ctx.lineWidth = e.sw * 2; ctx.strokeStyle = e.sc || '#000'; ctx.strokeText(ln, tx, y); if (e.sh !== 'glow') ctx.shadowColor = 'transparent'; }
    if (!e.hollow) { ctx.fillStyle = e.color; ctx.fillText(ln, tx, y); }
    if (e.sh === 'glow') { ctx.shadowBlur = e.fs * .15; ctx.fillStyle = e.color; if (!e.hollow) ctx.fillText(ln, tx, y); }
    ctx.restore();
  });
}
/* ---- Photo frames ----
   Each frame is a set of photo properties. The ones with a `frame` kind also draw something around or over the photo.
   Keep in sync with Frames.kt in the Android app. */
const FRAMES = [
  ['plain','Plain',{},'Fine'], ['hair','Hairline',{frame:'hair'},'Fine'], ['mat','Mat',{frame:'mat', shadow:true},'Fine'], ['gilt','Gilt',{frame:'gilt', shadow:true},'Fine'], ['arch','Arch',{mask:'arch'},'Fine'],
  ['line','Border',{bw:10},'Fine'], ['double','Double line',{frame:'double'},'Fine'], ['round','Rounded',{rad:70},'Fine'],
  ['polaroid','Instant',{frame:'polaroid', shadow:true},'Paper'], ['print','Deckle',{frame:'print', shadow:true},'Paper'], ['taped','Taped',{frame:'taped', shadow:true},'Paper'], ['stamp','Stamp',{frame:'stamp', shadow:true},'Paper'],
  ['ripmat','Torn paper',{frame:'ripmat', shadow:true},'Paper'], ['torn','Torn',{edge:'torn', ea:30, shadow:true},'Paper'], ['tornlr','Torn sides',{edge:'torn', ea:34, es:'lr'},'Paper'], ['deckle','Old print',{edge:'deckle', ea:20, shadow:true},'Paper'],
  ['corners','Album',{frame:'corners', shadow:true},'Paper'], ['notebook','Notebook',{frame:'notebook', shadow:true},'Paper'],
  ['film','Film strip',{frame:'film', shadow:true},'Film'], ['contact','Negative',{frame:'contact', shadow:true},'Film'], ['mount','Slide mount',{frame:'mount', shadow:true},'Film'], ['finder','Viewfinder',{frame:'finder'},'Film'],
  ['ink','Ink',{frame:'ink'},'Drawn'], ['sketch','Pen line',{frame:'sketch'},'Drawn'], ['check','Checkers',{frame:'check', shadow:true},'Drawn'],
];
const FGROUPS = ['Fine', 'Paper', 'Film', 'Drawn'];
const FRAME_C = {hair:'#fffcf5', gilt:'#d3b277', print:'#fdfaf3', contact:'#120f0f', mount:'#f1ece2', polaroid:'#fdfcf8', ripmat:'#fdfaf3', taped:'#ffffff', stamp:'#fdfaf3', mat:'#fbf8f3', film:'#120f0f', corners:'#efe4d2', ink:'#111111', sketch:'#111111', double:'#ffffff', finder:'#ffffff', notebook:'#fffdf6', check:'#ff5a4e'};
const framed = e => !!e.frame && e.frame !== 'none';
const frameM = e => Math.min(e.w, e.h) * .06 * (e.ft || 1);
// where the photo sits inside its frame: size and offset from the middle
function frameBox(e){
  const w = e.w, h = e.h, m = frameM(e), side = (l, t, r, b) => ({w:Math.max(8, w - l - r), h:Math.max(8, h - t - b), x:(l - r) / 2, y:(t - b) / 2});
  switch (e.frame) {
    case 'polaroid': return side(w * .055, w * .055, w * .055, w * .25);
    case 'gilt': return side(m * .77, m * .77, m * .77, m * .77);
    case 'print': return side(m * .92, m * .92, m * .92, m * .92);
    case 'contact': return side(m * .67, m * .67, m * .67, m * 2.5);
    case 'mount': return side(m * 2.2, m * 2.8, m * 2.2, m * 2.8);
    case 'ripmat': case 'check': return side(m * 1.5, m * 1.5, m * 1.5, m * 1.5);
    case 'mat': return side(m * 1.7, m * 1.7, m * 1.7, m * 1.7);
    case 'stamp': return side(m * 1.3, m * 1.3, m * 1.3, m * 1.3);
    case 'corners': return side(m * 1.2, m * 1.2, m * 1.2, m * 1.2);
    case 'taped': case 'ink': case 'sketch': return side(m * .8, m * .8, m * .8, m * .8);
    case 'film': return w >= h ? side(m * .5, m * 2.1, m * .5, m * 2.1) : side(m * 2.1, m * .5, m * 2.1, m * .5);
    case 'notebook': return side(m * 2.7, m * .9, m * .9, m * .9);
    default: return {w, h, x:0, y:0};
  }
}
function drawFrameBack(ctx, e){
  const w = e.w, h = e.h, m = frameM(e), s = e.seed > 1 ? e.seed : 5, c = e.fc || FRAME_C[e.frame], k = e.frame;
  if (k === 'finder' || k === 'double' || k === 'sketch' || k === 'hair') return;
  ctx.save();
  if (e.shadow) { ctx.shadowColor = 'rgba(0,0,0,.3)'; ctx.shadowBlur = w * .04; ctx.shadowOffsetY = w * .015; }
  ctx.fillStyle = k === 'check' ? '#ffffff' : c;
  if (k === 'ripmat') edgeRect(ctx, 'torn', w, h, m * .8, s, 'tblr');
  else if (k === 'print') edgeRect(ctx, 'deckle', w, h, m * .32, s, 'tblr');
  else if (k === 'stamp') edgeRect(ctx, 'perf', w, h, m * .42, s, 'tblr');
  else if (k === 'ink') edgeRect(ctx, 'brush', w, h, m * .7, s, 'tblr');
  else path(ctx, 'rect', w, h, k === 'film' ? m * .3 : k === 'mount' ? m * .85 : k === 'notebook' ? m * .4 : w * .01);
  ctx.fill(); ctx.shadowColor = 'transparent';
  if (k === 'mat') { const b = frameBox(e), o = m * .4; ctx.strokeStyle = 'rgba(0,0,0,.28)'; ctx.lineWidth = Math.max(1, m * .07); ctx.strokeRect(-b.w / 2 - o, -b.h / 2 - o, b.w + o * 2, b.h + o * 2); }
  // a gilded moulding: a light rim, then a darker channel next to the photo
  if (k === 'gilt') for (const [o, l, a] of [[.085, .17, 'rgba(255,240,205,.72)'], [.37, .4, 'rgba(110,74,20,.42)']]) { ctx.strokeStyle = a; ctx.lineWidth = Math.max(1, m * l); ctx.strokeRect(-w / 2 + m * o, -h / 2 + m * o, w - m * o * 2, h - m * o * 2); }
  if (k === 'mount') { const b = frameBox(e), o = m * .07; ctx.strokeStyle = 'rgba(70,50,20,.28)'; ctx.lineWidth = Math.max(1, m * .14); rr2(ctx, -b.w / 2 - o, -b.h / 2 - o, b.w + o * 2, b.h + o * 2, m * .34); ctx.stroke(); }
  if (k === 'contact') { const fs = m * 1.1; ctx.fillStyle = '#f0a24e'; ctx.font = `500 ${fs}px Figtree, sans-serif`; if ('letterSpacing' in ctx) ctx.letterSpacing = '0px'; ctx.textAlign = 'left'; ctx.textBaseline = 'middle'; ctx.fillText('24A', -w / 2 + m, h / 2 - m * 1.2); if (w > m * 11) ctx.fillText('KAINCHI 400', -w / 2 + m * 4.2, h / 2 - m * 1.2); }
  if (k === 'film') {
    const wide = w >= h, len = wide ? w : h, n = Math.max(2, Math.floor(len / (m * 1.7))), st = len / n;
    ctx.fillStyle = '#f6f1ea'; ctx.beginPath();
    for (let i = 0; i < n; i++) for (const sd of [-1, 1]) { const a = -len / 2 + st * (i + .5), b = sd * ((wide ? h : w) / 2 - m * 1.05); wide ? rr(ctx, a - m * .4, b - m * .5, m * .8, m, m * .2) : rr(ctx, b - m * .5, a - m * .4, m, m * .8, m * .2); }
    ctx.fill();
  }
  if (k === 'notebook') {
    ctx.beginPath(); for (let y = -h / 2 + m * 1.1; y < h / 2 - m * .3; y += m * 1.1) { ctx.moveTo(-w / 2, y); ctx.lineTo(w / 2, y); }
    ctx.strokeStyle = 'rgba(110,150,205,.55)'; ctx.lineWidth = Math.max(1, m * .07); ctx.stroke();
    ctx.beginPath(); ctx.moveTo(-w / 2 + m * 2.1, -h / 2); ctx.lineTo(-w / 2 + m * 2.1, h / 2); ctx.strokeStyle = 'rgba(230,80,80,.6)'; ctx.stroke();
    const n = Math.max(2, Math.round(h / (m * 4))); ctx.fillStyle = 'rgba(40,36,48,.75)'; ctx.beginPath();
    for (let i = 0; i < n; i++) { const y = -h / 2 + h / n * (i + .5); ctx.moveTo(-w / 2 + m * 1.3, y); ctx.arc(-w / 2 + m * .95, y, m * .35, 0, Math.PI * 2); } ctx.fill();
  }
  if (k === 'check') {
    const nx = Math.max(4, Math.round(w / (m * .75))), ny = Math.max(4, Math.round(h / (m * .75))), cw = w / nx, ch = h / ny; ctx.fillStyle = c; ctx.beginPath();
    for (let i = 0; i < nx; i++) for (let j = 0; j < ny; j++) if ((i + j) % 2 === 0 && (i < 3 || j < 3 || i >= nx - 3 || j >= ny - 3)) ctx.rect(-w / 2 + i * cw, -h / 2 + j * ch, cw, ch);
    ctx.fill();
  }
  ctx.restore();
}
function rr2(ctx, x, y, w, h, r){ ctx.beginPath(); rr(ctx, x, y, w, h, r); }
function drawFrameFront(ctx, e){
  const w = e.w, h = e.h, m = frameM(e), k = e.frame, c = e.fc || FRAME_C[k], b = frameBox(e);
  ctx.save(); ctx.strokeStyle = c; ctx.lineJoin = 'round'; ctx.lineCap = 'round';
  if (k === 'hair') { ctx.lineJoin = 'miter'; ctx.globalAlpha *= .9; ctx.lineWidth = Math.max(1, m * .09); ctx.strokeRect(-w / 2 + m * .75, -h / 2 + m * .75, w - m * 1.5, h - m * 1.5); }
  if (k === 'double') { ctx.lineJoin = 'miter'; for (const [o, l] of [[.8, .24], [1.3, .09]]) { ctx.lineWidth = Math.max(1, m * l); ctx.strokeRect(-w / 2 + m * o, -h / 2 + m * o, w - m * o * 2, h - m * o * 2); } }
  if (k === 'finder') {
    const x = w / 2 - m, y = h / 2 - m, l = m * 2.4; ctx.lineCap = 'butt'; ctx.lineJoin = 'miter'; ctx.lineWidth = Math.max(1, m * .2); ctx.beginPath();
    for (const a of [-1, 1]) for (const d of [-1, 1]) { ctx.moveTo(a * x, d * (y - l)); ctx.lineTo(a * x, d * y); ctx.lineTo(a * (x - l), d * y); }
    ctx.moveTo(-m * .8, 0); ctx.lineTo(m * .8, 0); ctx.moveTo(0, -m * .8); ctx.lineTo(0, m * .8); ctx.stroke();
    ctx.fillStyle = '#ff3b30'; ctx.beginPath(); ctx.arc(-x + m * 1.1, -y + m * 1.1, m * .4, 0, Math.PI * 2); ctx.fill();
  }
  if (k === 'corners') {
    const x = b.w / 2 + m * .2, y = b.h / 2 + m * .2, l = m * 2.4; ctx.fillStyle = '#2b2724'; ctx.beginPath();
    for (const a of [-1, 1]) for (const d of [-1, 1]) { ctx.moveTo(a * x, d * y); ctx.lineTo(a * (x - l), d * y); ctx.lineTo(a * x, d * (y - l)); ctx.closePath(); } ctx.fill();
  }
  if (k === 'taped') for (const a of [-1, 1]) {
    ctx.save(); ctx.translate(a * (w / 2 - m * .9), -h / 2 + m * .9); ctx.rotate(a * 42 * deg); ctx.fillStyle = 'rgba(240,224,176,.88)'; ctx.shadowColor = 'rgba(0,0,0,.18)'; ctx.shadowBlur = m * .3; path(ctx, 'tape', m * 4.6, m * 1.5); ctx.fill(); ctx.restore(); }
  if (k === 'sketch') {
    const R = rng(e.seed > 1 ? e.seed : 5), st = m * 1.6; ctx.lineWidth = Math.max(1, m * .16);
    for (let t = 0; t < 2; t++) {
      const x = w / 2 - m * (.35 + t * .3), y = h / 2 - m * (.35 + t * .3), J = () => (R() - .5) * m * .3; ctx.beginPath(); ctx.moveTo(-x + J(), -y + J());
      for (const [x0, y0, x1, y1] of [[-x, -y, x, -y], [x, -y, x, y], [x, y, -x, y], [-x, y, -x, -y]]) { const n = Math.max(2, Math.round(Math.hypot(x1 - x0, y1 - y0) / st)); for (let i = 1; i <= n; i++) ctx.lineTo(x0 + (x1 - x0) * i / n + J(), y0 + (y1 - y0) * i / n + J()); }
      ctx.stroke();
    }
  }
  ctx.restore();
}

/* ---- People cut out of a photo ---- */
const ocache = new Map();
// the cutout's shape in one color, grown by `bw` on every side: a sticker outline
function outline(e){
  const im = imgs[e.src]; if (!im || !im.naturalWidth) return null;
  const s = Math.min(1, 700 / Math.max(im.naturalWidth, im.naturalHeight)), w = im.naturalWidth * s, h = im.naturalHeight * s, r = e.bw * w / e.w, key = [e.src, r.toFixed(1), e.bc].join();
  if (ocache.has(key)) return ocache.get(key);
  const c = document.createElement('canvas'); c.width = Math.ceil(w + r * 2); c.height = Math.ceil(h + r * 2); const x = c.getContext('2d');
  for (let i = 0; i < 32; i++) x.drawImage(im, r + Math.cos(i * Math.PI / 16) * r, r + Math.sin(i * Math.PI / 16) * r, w, h);
  x.drawImage(im, r, r, w, h); x.globalCompositeOperation = 'source-in'; x.fillStyle = e.bc || '#ffffff'; x.fillRect(0, 0, c.width, c.height);
  ocache.set(key, c); if (ocache.size > 24) ocache.delete(ocache.keys().next().value);
  return c;
}
function drawCut(ctx, e, hi){
  const src = getSrc(e, hi); if (!src) return; const w = e.w, h = e.h, o = e.bw > 0 && outline(e);
  ctx.save(); if (e.flip) ctx.scale(-1, 1);
  if (e.shadow) { const m = Math.max(w, h); ctx.shadowColor = 'rgba(0,0,0,.4)'; ctx.shadowBlur = m * .04; ctx.shadowOffsetY = m * .015; }
  if (o) { ctx.drawImage(o, -w / 2 - e.bw, -h / 2 - e.bw, w + e.bw * 2, h + e.bw * 2); ctx.shadowColor = 'transparent'; }
  ctx.drawImage(src, -w / 2, -h / 2, w, h); ctx.restore();
}
function drawImg(ctx, e, ph, hi){
  if (e.cut) return drawCut(ctx, e, hi);
  let w = e.w, h = e.h; const fr = framed(e);
  const ed = e.edge && e.edge !== 'none' && !fr && (e.mask || 'rect') === 'rect', ea = e.ea || 24, es = e.seed || 5, sides = e.es || 'tblr';
  const fb = frameBox(e);
  if (fr) {
    drawFrameBack(ctx, e); w = fb.w; h = fb.h;
  } else if (ed && e.edge === 'torn') {
    // white paper fibres show past the torn photo
    ctx.save(); if (e.shadow) { ctx.shadowColor = 'rgba(0,0,0,.35)'; ctx.shadowBlur = Math.max(w, h) * .04; ctx.shadowOffsetY = Math.max(w, h) * .02; }
    edgeRect(ctx, 'torn', w, h, ea * .5, es + 11, sides); ctx.fillStyle = '#f7f4ee'; ctx.fill(); ctx.restore();
  } else if (e.shadow) {
    ctx.save(); ctx.shadowColor = 'rgba(0,0,0,.35)'; ctx.shadowBlur = Math.max(w, h) * .04; ctx.shadowOffsetY = Math.max(w, h) * .02;
    ed ? edgeRect(ctx, e.edge, w, h, ea, es, sides) : path(ctx, e.mask, w, h, e.rad, 5); ctx.fillStyle = e.src ? '#000' : '#d4d5d1'; ctx.fill(); ctx.restore();
  }
  ctx.save(); ctx.translate(fb.x, fb.y);
  const cutPath = () => ed ? edgeRect(ctx, e.edge, w, h, ea, es, sides) : e.frame === 'ink' ? edgeRect(ctx, 'deckle', w, h, frameM(e) * .3, es + 3, 'tblr') : path(ctx, fr ? 'rect' : e.mask, w, h, fr ? (e.frame === 'mount' ? frameM(e) * .34 : 0) : e.rad, 5);
  cutPath();
  ctx.save(); ctx.clip();
  const src = e.src && getSrc(e, hi);
  if (src) {
    const sw = src.naturalWidth || src.width, sh = src.naturalHeight || src.height;
    const s = Math.max(w / sw, h / sh) * (e.cz || 1), dw = sw * s, dh = sh * s;
    const dx = -dw / 2 - (e.cx || 0) * (dw - w) / 2, dy = -dh / 2 - (e.cy || 0) * (dh - h) / 2;
    ctx.save(); if (e.flip) ctx.scale(-1, 1); ctx.drawImage(src, dx, dy, dw, dh); ctx.restore();
    const f = filterOf(e);
    if (f.gr) { ctx.globalCompositeOperation = 'overlay'; ctx.globalAlpha = f.gr / 100 * .7; ctx.fillStyle = grain(ctx); ctx.fillRect(-w / 2, -h / 2, w, h); ctx.globalAlpha = 1; ctx.globalCompositeOperation = 'source-over'; }
    if (f.vi) { const g = ctx.createRadialGradient(0, 0, Math.min(w, h) * .3, 0, 0, Math.hypot(w, h) / 2); g.addColorStop(0, 'rgba(0,0,0,0)'); g.addColorStop(1, `rgba(0,0,0,${f.vi / 100 * .8})`); ctx.fillStyle = g; ctx.fillRect(-w / 2, -h / 2, w, h); }
  } else if (ph === 'sample') {
    if (!drawSample(ctx, e, w, h)) { ctx.fillStyle = '#b9bbb6'; ctx.fillRect(-w / 2, -h / 2, w, h); }
  } else if (ph) {
    ctx.fillStyle = ph === 'soft' ? '#ecd6d5' : ui.bg3; ctx.fillRect(-w / 2, -h / 2, w, h);
    const a = ctx.globalAlpha; ctx.globalAlpha = a * .5; const had = e.demo && drawSample(ctx, e, w, h); ctx.globalAlpha = a;
    const s = Math.min(w, h) * .12; if (had && ph !== 'soft') { ctx.fillStyle = ui.stage + 'eb'; ctx.beginPath(); ctx.arc(0, 0, s, 0, Math.PI * 2); ctx.fill(); }
    if (ph !== 'soft') { ctx.strokeStyle = ui.cut; ctx.lineWidth = Math.max(3, s * .07); ctx.lineCap = 'round';
    ctx.beginPath(); ctx.moveTo(-s / 2, 0); ctx.lineTo(s / 2, 0); ctx.moveTo(0, -s / 2); ctx.lineTo(0, s / 2); ctx.stroke(); }
  } else if (fr) { ctx.fillStyle = '#ece3e0'; ctx.fillRect(-w / 2, -h / 2, w, h); }
  ctx.restore();
  if (e.bw > 0 && !fr) { cutPath(); ctx.lineWidth = e.bw; ctx.strokeStyle = e.bc || '#fff'; ctx.stroke(); }
  ctx.restore();
  if (fr) drawFrameFront(ctx, e);
}
// where the interesting part of each sample is, so crops keep it
const FOCUS = {beach:[.6, .5], palace:[.5, .4], sail:[.62, .5], latte:[.5, .45], volcano:[.5, .45], salt:[.65, .6]};
function drawSample(ctx, e, w, h){
  const n = !e.own && !e.demoIm && e.w > e.h * 2.2 ? 'beach' : e.demo || SAMPLES[0], im = e.demoIm || simgs[n], iw = im && (im.naturalWidth || im.width), ih = im && (im.naturalHeight || im.height); if (!iw || im.complete === false) return false;
  const s = Math.max(w / iw, h / ih), dw = iw * s, dh = ih * s, f = e.demoIm ? [.5, .5] : FOCUS[n] || [.5, .5]; ctx.save(); if (e.flip) ctx.scale(-1, 1); ctx.drawImage(im, -w / 2 - (dw - w) * f[0], -h / 2 - (dh - h) * f[1], dw, dh); ctx.restore(); return true;
}
function drawEl(ctx, e, ph, hi){
  ctx.save();
  if (e.t === 'text') e.h = layoutText(ctx, e).h;
  ctx.globalAlpha = e.op == null ? 1 : e.op;
  ctx.translate(e.x + e.w / 2, e.y + e.h / 2); ctx.rotate((e.r || 0) * deg);
  if (e.t === 'img') drawImg(ctx, e, ph, hi);
  else if (e.t === 'text') drawText(ctx, e);
  else if (e.t === 'trans') drawTrans(ctx, e);
  else if (e.t === 'part') {   // what a slide kept of something that was cut: the whole thing, hidden past the sides where it was cut
    const q = e.part; if (e.flip) ctx.scale(-1, 1);
    const x0 = q.l ? -e.w / 2 : -1e5, x1 = q.r ? e.w / 2 : 1e5; ctx.beginPath(); ctx.rect(x0, -1e5, x1 - x0, 2e5); ctx.clip(); ctx.scale(e.w / q.w, e.h / q.h); ctx.translate(-q.w / 2, -q.h / 2);
    drawEl(ctx, Object.assign({}, q.el, {op:e.op}), ph, hi);
  } else if (e.t === 'sticker') {
    if (e.flip) ctx.scale(-1, 1);
    ctx.font = `${e.h * .86}px "Apple Color Emoji","Segoe UI Emoji","Noto Color Emoji",sans-serif`; ctx.textAlign = 'center'; ctx.textBaseline = 'middle';
    if (e.shadow) { ctx.shadowColor = 'rgba(0,0,0,.3)'; ctx.shadowBlur = e.h * .08; ctx.shadowOffsetY = e.h * .03; }
    ctx.fillText(e.emoji, 0, e.h * .04);
  } else if (e.t === 'shape') {
    if (e.flip) ctx.scale(-1, 1);
    if (e.shadow) { ctx.shadowColor = 'rgba(0,0,0,.3)'; ctx.shadowBlur = Math.max(e.w, e.h) * .05; ctx.shadowOffsetY = Math.max(e.w, e.h) * .02; }
    path(ctx, e.shape, e.w, e.h, e.rad || 0, e.seed || 1);
    if (e.fill) { ctx.fillStyle = fillStyle(ctx, e.fill, e.fill2, e.w, e.h); ctx.fill(); }
    ctx.shadowColor = 'transparent';
    if (e.sw) { ctx.lineWidth = e.sw; ctx.strokeStyle = e.sc || '#000'; ctx.lineJoin = 'round'; ctx.stroke(); }
  }
  ctx.restore();
}
function drawScene(ctx, {ph = true, hi = false, live = false} = {}){
  drawBg(ctx, TW(), H(), hi);
  for (const e of P.els) { const k = live ? popScale(e.id) : 1; if (k === 1) { drawEl(ctx, e, ph, hi); continue; } if (k <= 0) continue;
    const cx = e.x + e.w / 2, cy = e.y + e.h / 2; ctx.save(); ctx.translate(cx, cy); ctx.scale(k, k); ctx.translate(-cx, -cy); drawEl(ctx, e, ph, hi); ctx.restore(); }
}

/* ================= Motion =================
   Springs, written as CSS linear() curves so the page and the canvas move alike. Same numbers as Motion.kt. */
const still = matchMedia('(prefers-reduced-motion:reduce)').matches;
function spring(k, c){ let X = 0, v = 0, t = 0; const dt = 1 / 240, all = [0], pts = [0]; while (t < 1.6) { v += (-k * (X - 1) - c * v) * dt; X += v * dt; t += dt; all.push(X); if (all.length % 6 === 1) pts.push(+X.toFixed(4)); if (Math.abs(X - 1) < .0015 && Math.abs(v) < .02) break; } pts.push(1); return {ease:`linear(${pts.join()})`, ms:Math.round(t * 1000), at:ms => ms <= 0 ? 0 : all[Math.min(all.length - 1, Math.round(ms * .24))] ?? 1}; }
const PRESS = spring(550, 30);
let SP = spring(280, 24);   // how things travel: people can change it, see LOOKS
const mv = (el, kf, o = {}) => el.animate(kf, {duration:still ? 1 : SP.ms, easing:SP.ease, fill:'backwards', ...o});
const fadeIn = (el, ms = 220, delay = 0) => el.animate([{opacity:0}, {opacity:1}], {duration:still ? 1 : ms, delay:still ? 0 : delay, fill:'backwards', easing:'ease-out'});
// things marked data-in arrive one after the other
const enter = (root, far = 26) => { if (!still) [...root.querySelectorAll('[data-in]')].slice(0, 9).forEach((e, i) => { mv(e, [{transform:`translateY(${far}px)`}, {transform:'none'}], {delay:i * 45}); fadeIn(e, 260, i * 45); }); };
// elements on the canvas that are springing into place: id -> [start, from]
const pops = new Map();
function pop(ids, from = .6, gap = 0){ if (still) return; const t = performance.now(); ids.forEach((id, i) => pops.set(id, [t + Math.min(i * gap, 360), from])); dirty(); }
function popScale(id){ const q = pops.get(id); if (!q) return 1; const ms = performance.now() - q[0]; if (ms > SP.ms) { pops.delete(id); return 1; } return q[1] + (1 - q[1]) * SP.at(ms); }

/* Trip photos that stand in for the person's own in previews. Credits are in samples/CREDITS.md. Same order as Samples.kt. */
const SAMPLES = ['palace', 'salt', 'canal', 'volcano', 'sail', 'latte', 'dunes', 'coast', 'street'], simgs = {};
const samplesReady = Promise.all(['beach', ...SAMPLES].map(n => { const im = simgs[n] = new Image(); im.onload = () => dirty(); im.src = `samples/trip/${n}.jpg`; return im.decode().catch(() => {}); }));
// The welcome strip: one long picture made of photos that run across the cuts. Same numbers as Samples.strip() in Samples.kt.
const HERO = [['beach',0,0,2390,1350],['palace',2420,0,1160,870],['volcano',3610,0,710,870],['latte',2420,900,700,450],['salt',3150,900,1170,450]];

/* ================= Editor canvas ================= */
const cv = $('#cv'), stage = $('#stage');
let ctx = cv.getContext('2d'), dpr = 1, need = false, guides = [];
function dirty(){ if (!need) { need = true; requestAnimationFrame(render); } }
function resize(){
  dpr = Math.min(window.devicePixelRatio || 1, 2.5);
  cv.width = Math.round(stage.clientWidth * dpr); cv.height = Math.round(stage.clientHeight * dpr);
  if (P && !$('#editor').hidden) { glideId++; if (autoFit) fitView(fitArg, true); else clampView(); }
  render();   // at once: a resized canvas is blank until it is drawn
}
new ResizeObserver(resize).observe(stage);
let autoFit = true, fitArg;
function fitView(slide, keep){
  if (!keep) { autoFit = true; fitArg = slide; }
  if (typeof slide === 'function') { slide(); clampView(); dirty(); return; }   // a view of its own, kept while the stage changes size
  const sw = stage.clientWidth, sh = stage.clientHeight, padT = 22, padB = 22;
  const zH = Math.max(.02, (sh - padT - padB) / H()), zW = Math.max(.02, (sw - 32) / W());
  view.z = Math.min(zH, zW);
  view.oy = padT + (sh - padT - padB - H() * view.z) / 2;
  if (slide == null || slide === 'all') {
    const ext = TW() + (P.n < 20 ? W() * .75 : 0), all = (sw - 32) / ext;
    if (P.n > 1 && (slide === 'all' || all * H() >= (sh - padT - padB) * .55)) view.z = Math.min(view.z, all);
    else if (P.n > 1) view.z = Math.min(zH, sw * .8 / W());
    view.z = Math.max(.02, view.z); view.oy = padT + (sh - padT - padB - H() * view.z) / 2;
    view.ox = ext * view.z > sw ? 16 : (sw - ext * view.z) / 2;
  } else view.ox = sw / 2 - (slide + .5) * W() * view.z;
  clampView(); dirty();
}
// the same move, but gliding there
let glideId = 0;
function glideTo(slide){ glide(() => fitView(slide)); }
function glide(move){
  const a = {...view}, id = ++glideId; move(); if (still) return; const b = {...view}, t0 = performance.now();
  const f = t => { if (id !== glideId || !P) return; const k = SP.at(t - t0), end = t - t0 > SP.ms; for (const q of ['z', 'ox', 'oy']) view[q] = end ? b[q] : a[q] + (b[q] - a[q]) * k; dirty(); if (!end) requestAnimationFrame(f); };
  Object.assign(view, a); requestAnimationFrame(f);
}
function clampView(){
  const sw = stage.clientWidth, sh = stage.clientHeight, tw = (TW() + (P.n < 20 ? W() * .5 + 60 / view.z : 0)) * view.z, th = H() * view.z, m = 80;
  view.ox = tw < sw - 2 * m ? clamp(view.ox, m - tw * 0 , sw - m - tw) : clamp(view.ox, sw - m - tw, m);
  view.oy = clamp(view.oy, Math.min(40, sh - th - 20) - (th > sh ? th - sh + 60 : 0), Math.max(40, sh - th - 20) + 40);
}
const curSlide = () => clamp(Math.floor((stage.clientWidth / 2 - view.ox) / view.z / W()), 0, P.n - 1);
function render(){
  need = false; if (!P || $('#editor').hidden) return;
  const z = view.z;
  ctx.setTransform(1, 0, 0, 1, 0, 0); ctx.fillStyle = ui.stage; ctx.fillRect(0, 0, cv.width, cv.height);
  ctx.setTransform(dpr * z, 0, 0, dpr * z, dpr * view.ox, dpr * view.oy);
  ctx.save(); ctx.shadowColor = ui.lift; ctx.shadowBlur = 20 * dpr; ctx.shadowOffsetY = 5 * dpr; ctx.fillStyle = '#fff'; ctx.fillRect(0, 0, TW(), H()); ctx.restore();
  ctx.save(); ctx.beginPath(); ctx.rect(0, 0, TW(), H()); ctx.clip(); drawScene(ctx, {live:true}); ctx.restore(); if (pops.size) dirty();
  // elements spilling out of canvas: faint
  ctx.save(); ctx.globalAlpha = .25; ctx.beginPath(); ctx.rect(-1e5, -1e5, 2e5, 2e5); ctx.rect(0, 0, TW(), H()); ctx.clip('evenodd');
  for (const e of P.els) drawEl(ctx, e, true); ctx.restore();
  const px = 1 / z;
  if (P.n < 20) { const r = addTile(); ctx.save(); ctx.fillStyle = ui.bg2; rr2(ctx, r.x, r.y, r.w, r.h, Math.min(r.w * .16, 24 * px)); ctx.fill();
    const cx = r.x + r.w / 2, cy = r.y + r.h / 2 - 8 * px, k = Math.min(12 * px, r.w * .12);
    ctx.strokeStyle = ui.ink; ctx.lineWidth = 1.75 * px; ctx.lineCap = 'round'; ctx.beginPath(); ctx.moveTo(cx - k, cy); ctx.lineTo(cx + k, cy); ctx.moveTo(cx, cy - k); ctx.lineTo(cx, cy + k); ctx.stroke();
    ctx.fillStyle = ui.mute; ctx.font = `600 ${Math.min(13 * px, r.w * .19)}px ${ui.font}`; if ('letterSpacing' in ctx) ctx.letterSpacing = '0px'; ctx.textBaseline = 'middle'; ctx.textAlign = 'center'; ctx.fillText('Add slide', cx, cy + k + 20 * px); ctx.restore(); }
  // the cuts: a dashed line that reads on any photo
  ctx.save(); ctx.setLineDash([5 * px, 5 * px]);
  for (let i = 1; i < P.n; i++) { const x = i * W(); for (const [o, c] of [[px * .8, 'rgba(20,4,9,.28)'], [0, '#fffaf8']]) { ctx.strokeStyle = c; ctx.lineWidth = 1.25 * px; ctx.beginPath(); ctx.moveTo(x + o, 0); ctx.lineTo(x + o, H()); ctx.stroke(); } }
  ctx.restore();
  // the frame a dragged photo will land in
  const dh = dropHover && P.els.find(o => o.id === dropHover);
  if (dh) { ctx.save(); ctx.translate(dh.x + dh.w / 2, dh.y + dh.h / 2); ctx.rotate((dh.r || 0) * deg); ctx.fillStyle = 'rgba(255,243,241,.4)'; ctx.fillRect(-dh.w / 2, -dh.h / 2, dh.w, dh.h);
    ctx.strokeStyle = '#3b0a18'; ctx.lineWidth = 3 / view.z; ctx.strokeRect(-dh.w / 2, -dh.h / 2, dh.w, dh.h); ctx.restore(); }
  // guides
  ctx.save(); ctx.strokeStyle = ui.cut; ctx.lineWidth = 1.5 * px;
  for (const g of guides) { ctx.beginPath(); g.x != null ? (ctx.moveTo(g.x, -2e4), ctx.lineTo(g.x, 2e4)) : (ctx.moveTo(-2e4, g.y), ctx.lineTo(2e4, g.y)); ctx.stroke(); }
  ctx.restore();
  // selection
  const e = selEl();
  if (e) {
    ctx.save(); ctx.translate(e.x + e.w / 2, e.y + e.h / 2); ctx.rotate((e.r || 0) * deg);
    // one light and one dark line, so it shows on any photo
    const edge = draw => { ctx.strokeStyle = ui.on; ctx.lineWidth = 4 * px; draw(); ctx.strokeStyle = ui.cut; ctx.lineWidth = 2 * px; draw(); };
    const seg2 = (x0, y0, x1, y1) => () => { ctx.beginPath(); ctx.moveTo(x0, y0); ctx.lineTo(x1, y1); ctx.stroke(); };
    edge(() => ctx.strokeRect(-e.w / 2, -e.h / 2, e.w, e.h));
    // thirds, while a photo is moved inside its frame
    if (cropMode) for (const t of [-1 / 6, 1 / 6]) for (const d of [seg2(e.w * t, -e.h / 2, e.w * t, e.h / 2), seg2(-e.w / 2, e.h * t, e.w / 2, e.h * t)]) { ctx.strokeStyle = 'rgba(24,25,24,.3)'; ctx.lineWidth = 2 * px; d(); ctx.strokeStyle = 'rgba(254,254,253,.8)'; ctx.lineWidth = px; d(); }
    if (!e.lock && !cropMode) for (const [k, hx, hy] of handles(e)) {
      if (k === 'rot') edge(seg2(0, -e.h / 2, 0, hy));
      ctx.beginPath(); ctx.arc(hx, hy, (k === 'br' || k === 'rot' ? 9 : 6.5) * px, 0, 7); ctx.fillStyle = ui.on; ctx.fill(); ctx.strokeStyle = ui.cut; ctx.lineWidth = 2 * px; ctx.stroke();
      if (k === 'rot') { ctx.beginPath(); ctx.arc(hx, hy, 3 * px, 0, 7); ctx.fillStyle = ui.ink; ctx.fill(); }
    }
    ctx.restore();
  }
  drawRail();
  const ph = adjustable(e), zr = $('#adjZ');
  $('#adjBtn').hidden = !ph || cropMode || !!drag || tab === 'frame'; $('#adjBar').hidden = !ph || !cropMode;
  if (ph) { hideHint(); if (document.activeElement !== zr || drag) zr.value = e.cz || 1; $('#adjReset').disabled = (e.cz || 1) === 1 && !e.cx && !e.cy;
    const pz = $('#panel input[data-k="cz"]'); if (pz && document.activeElement !== pz) { pz.value = e.cz || 1; pz.nextElementSibling.textContent = Math.round((e.cz || 1) * 100); } }
  showFill(e);
  const sc = $('#startcard'), show = !startClosed && !P.els.length && !P.bg.img && !drag && !(mobile() && (tab || sel));
  if (sc.hidden === show) sc.hidden = !show;
}
// Colors the canvas shares with the style sheet.
const ui = {};
/* ---- Appearance: the app's own colors, lettering and motion. Designs never change with it. ----
   Kept on this device. Colors and fonts are in style.css; Look.kt has the same choices. The first of each is the default, except for motion. */
const LOOKS = {
  color:[['anar','Anar','Pearl and pomegranate'],['neel','Neel','Moonlight and indigo'],['kaajal','Kaajal','Kohl black and champagne'],['jamun','Jamun','Deep plum and rose gold'],['panna','Panna','Emerald and pale gold'],['mor','Mor','Peacock teal and coral']],
  letters:[['couture','Couture','Like a fashion cover'],['carved','Carved','Calm and stately'],['fine','Fine line','Thin, modern and quiet']],
  motion:[['calm','Calm','Slow glides, no bounce',150,25],['lively','Lively','Quick, with a soft landing',280,24],['expressive','Expressive','Springy, with more flourish',210,15]]};
const look = {color:'anar', letters:'couture', motion:'lively'};
try { const l = JSON.parse(localStorage.getItem('kainchi-look')) || {}; for (const k in look) if (LOOKS[k].some(o => o[0] === l[k])) look[k] = l[k]; } catch (e) {}
const lookOf = k => LOOKS[k].find(o => o[0] === look[k]);
function applyLook(){
  const root = document.documentElement, [, , , k, c] = lookOf('motion'); SP = spring(k, c); root.dataset.color = look.color; root.dataset.letters = look.letters;
  for (const [k, v] of [['--ss', SP.ease], ['--sd', (still ? 1 : SP.ms) + 'ms'], ['--ps', PRESS.ease], ['--pd', PRESS.ms + 'ms']]) root.style.setProperty(k, v);
  const css = getComputedStyle(root); for (const [k, v] of [['stage', '--bg'], ['bg2', '--bg2'], ['bg3', '--bg3'], ['ink', '--ink'], ['mute', '--mute'], ['cut', '--acc'], ['on', '--on'], ['lift', '--lift'], ['font', '--ui']]) ui[k] = css.getPropertyValue(v).trim();
  $('meta[name=theme-color]').content = ui.stage;
}
applyLook();
// The slides, under the canvas: tap a dot to go there.
let railKey = '';
function drawRail(){
  const cur = curSlide(), key = cur + '/' + P.n; if (key === railKey) return; railKey = key;
  const el = $('#nSlides'); while (el.children.length > P.n) el.lastChild.remove();
  while (el.children.length < P.n) { const b = document.createElement('button'), i = el.children.length; b.dataset.slide = i; b.setAttribute('aria-label', 'Slide ' + (i + 1)); b.append(document.createElement('i')); el.append(b); }
  [...el.children].forEach((b, i) => i === cur ? b.setAttribute('aria-current', 'true') : b.removeAttribute('aria-current'));
  const b = el.children[cur], box = el.parentElement; if (b) box.scrollTo({left:b.offsetLeft - box.clientWidth / 2 + b.offsetWidth / 2, behavior:still ? 'auto' : 'smooth'});
  $('#nArr').hidden = P.n < 2; $('#nDel').disabled = P.n <= 1; $('#nAdd').disabled = P.n >= 20;
}
$('#nSlides').addEventListener('click', ev => { const b = ev.target.closest('[data-slide]'); if (b) glideTo(+b.dataset.slide); });
function addTile(){ const w = Math.min(W() * .5, 220 / view.z); return {x:TW() + 30 / view.z, y:0, w, h:H()}; }
function handles(e){
  const px = 1 / view.z, hs = [['br', e.w / 2, e.h / 2], ['rot', 0, -e.h / 2 - 34 * px]];
  if (e.cut || e.t === 'part') return hs;
  if (e.t !== 'sticker') hs.push(['mr', e.w / 2, 0]);
  if (e.t === 'img' || e.t === 'shape' || e.t === 'trans') hs.push(['mb', 0, e.h / 2]);
  return hs;
}
function toLocal(e, s){ const cx = e.x + e.w / 2, cy = e.y + e.h / 2, a = -(e.r || 0) * deg, dx = s.x - cx, dy = s.y - cy; return {x:dx * Math.cos(a) - dy * Math.sin(a), y:dx * Math.sin(a) + dy * Math.cos(a)}; }
function hitEl(e, s, pad = 0){ const l = toLocal(e, s); return Math.abs(l.x) <= e.w / 2 + pad && Math.abs(l.y) <= e.h / 2 + pad; }
function hitHandle(e, s){ if (e.lock) return null; const l = toLocal(e, s), r = 22 / view.z; for (const [k, hx, hy] of handles(e)) if (Math.hypot(l.x - hx, l.y - hy) < r) return k; return null; }
function hitTest(s){ for (let i = P.els.length - 1; i >= 0; i--) if (hitEl(P.els[i], s, 4 / view.z)) return P.els[i]; return null; }

/* ---- pointer interaction ---- */
const ptrs = new Map(); let drag = null, lastTap = {t:0, id:null};
const pt = ev => { const r = cv.getBoundingClientRect(); return {x:ev.clientX - r.left, y:ev.clientY - r.top}; };
const toScene = p => ({x:(p.x - view.ox) / view.z, y:(p.y - view.oy) / view.z});
cv.addEventListener('pointerdown', ev => {
  cv.setPointerCapture(ev.pointerId); glideId++; ptrs.set(ev.pointerId, pt(ev)); hideHint();
  if (ptrs.size === 2) {
    const [a, b] = [...ptrs.values()], e = selEl();
    // Two fingers on a photo zoom the photo and leave its frame alone. Anything else scales as a whole.
    let target = 'view';
    if (e && drag && drag.kind === 'crop') target = 'crop';
    else if (e && drag && drag.kind === 'move' && !e.lock) {
      if (adjustable(e)) { e.x = drag.el0.x; e.y = drag.el0.y; guides = []; setCrop(true, true); target = 'crop'; } else target = 'el';
    }
    drag = {kind:'pinch', target, d0:Math.hypot(a.x - b.x, a.y - b.y), a0:Math.atan2(b.y - a.y, b.x - a.x),
      m0:{x:(a.x + b.x) / 2, y:(a.y + b.y) / 2}, z0:view.z, ox0:view.ox, oy0:view.oy, el0:e ? clone(e) : null, changed:false};
    return;
  }
  if (ptrs.size > 2) return;
  const p = pt(ev), s = toScene(p), e = selEl();
  if (e && !cropMode) { const h = hitHandle(e, s); if (h) { drag = {kind:'handle', h, s0:s, el0:clone(e)}; return; } }
  // While adjusting, every drag belongs to the photo. A tap outside it finishes.
  if (cropMode && adjustable(e)) { drag = {kind:'crop', p0:p, s0:s, el0:clone(e), moved:false, outside:!hitEl(e, s)}; return; }
  if (cropMode) setCrop(false);
  const hit = hitTest(s);
  if (hit) {
    const was = sel === hit.id; if (!was) select(hit.id);
    drag = {kind:'move', s0:s, p0:p, el0:clone(hit), was, moved:false};
  } else {
    drag = {kind:'pan', p0:p, ox0:view.ox, oy0:view.oy, moved:false, tapEmpty:true};
  }
});
cv.addEventListener('pointermove', ev => {
  if (!ptrs.has(ev.pointerId) || !drag) return;
  ptrs.set(ev.pointerId, pt(ev));
  const p = pt(ev), s = toScene(p), e = selEl();
  if (drag.kind === 'pinch') {
    if (ptrs.size < 2) return;
    const [a, b] = [...ptrs.values()], k = Math.hypot(a.x - b.x, a.y - b.y) / drag.d0, ang = Math.atan2(b.y - a.y, b.x - a.x) - drag.a0;
    if (drag.target === 'view') {
      const m = {x:(a.x + b.x) / 2, y:(a.y + b.y) / 2}, z = clamp(drag.z0 * k, .05, 3);
      autoFit = false; if (sheet !== 'min' && $('#panel').innerHTML) setSheet('min'); view.ox = m.x - (drag.m0.x - drag.ox0) * z / drag.z0; view.oy = m.y - (drag.m0.y - drag.oy0) * z / drag.z0; view.z = z; clampView();
    } else if (drag.target === 'crop' && e) {
      movePhoto(e, drag.el0, toScene(drag.m0), toScene({x:(a.x + b.x) / 2, y:(a.y + b.y) / 2}), k);
    } else if (e) {
      scaleAbout(e, drag.el0, k); e.r = snapAngle((drag.el0.r || 0) + ang / deg);
    }
    drag.changed = true; dirty(); return;
  }
  if (drag.kind === 'pan') {
    const dx = p.x - drag.p0.x, dy = p.y - drag.p0.y;
    if (Math.abs(dx) + Math.abs(dy) > 6) drag.moved = true;
    view.ox = drag.ox0 + dx; view.oy = drag.oy0 + dy; if (drag.moved) { autoFit = false; if (sheet !== 'min' && $('#panel').innerHTML) setSheet('min'); } clampView(); dirty(); return;
  }
  if (!e) return;
  const dx = s.x - drag.s0.x, dy = s.y - drag.s0.y;
  if (drag.kind === 'move') {
    if (!drag.moved && Math.hypot(p.x - drag.p0.x, p.y - drag.p0.y) < 6) return;
    drag.moved = true; if (e.lock) return;
    const r = snapMove(e, drag.el0.x + dx, drag.el0.y + dy); e.x = r.x; e.y = r.y;
  } else if (drag.kind === 'crop') {
    if (!drag.moved && Math.hypot(p.x - drag.p0.x, p.y - drag.p0.y) < 6) return;
    drag.moved = true; movePhoto(e, drag.el0, drag.s0, s, 1);
  } else if (drag.kind === 'handle') {
    const o = drag.el0, cx = o.x + o.w / 2, cy = o.y + o.h / 2;
    if (drag.h === 'br') { const k = Math.hypot(s.x - cx, s.y - cy) / Math.max(1, Math.hypot(drag.s0.x - cx, drag.s0.y - cy)); scaleAbout(e, o, k); }
    else if (drag.h === 'rot') { e.r = snapAngle(Math.atan2(s.y - cy, s.x - cx) / deg + 90); }
    else { const l = toLocal(o, s);
      if (drag.h === 'mr') { e.w = Math.max(30, 2 * Math.abs(l.x)); e.x = cx - e.w / 2; }
      if (drag.h === 'mb') { e.h = Math.max(30, 2 * Math.abs(l.y)); e.y = cy - e.h / 2; } }
  }
  drag.changed = true; dirty(); syncPanelLive();
});
function endPtr(ev){
  if (!ptrs.has(ev.pointerId)) return;
  ptrs.delete(ev.pointerId);
  if (ptrs.size > 0) {
    if (drag && drag.kind === 'pinch') { const e = selEl(), changed = drag.changed;
      // one finger left on the photo: keep moving it from here
      if (drag.target === 'crop' && e && ptrs.size === 1) { const p = [...ptrs.values()][0]; drag = {kind:'crop', p0:p, s0:toScene(p), el0:clone(e), moved:false, changed}; }
      else drag = {kind:'none', changed}; }
    return;
  }
  const d = drag; drag = null; guides = [];
  if (!d) return;
  if (d.kind === 'pan' && !d.moved && d.tapEmpty) { const s = toScene(d.p0), r = addTile(); if (P.n < 20 && s.x >= r.x && s.x <= r.x + r.w && s.y >= r.y && s.y <= r.y + r.h) addSlideEnd(); else select(null); }
  if (d.kind === 'crop' && !d.moved && d.outside) { setCrop(false); const h = hitTest(d.s0); if (h) select(h.id); }
  if (d.kind === 'move' && !d.moved) {
    const e = selEl(), now = Date.now();
    if (e && e.t === 'img' && !e.src && !framing()) pickPhotos(e.id);
    else if (e && now - lastTap.t < 350 && lastTap.id === e.id) { if (e.t === 'text') { const t = $('#tText'); t && (t.focus(), t.select()); } if (e.t === 'img' && e.src && !e.cut) setCrop(true); }
    lastTap = {t:now, id:e && e.id};
  }
  if ((d.kind === 'move' && d.moved) || d.changed) commit();
  dirty();
}
cv.addEventListener('pointerup', endPtr); cv.addEventListener('pointercancel', endPtr);
cv.addEventListener('wheel', ev => {
  ev.preventDefault();
  if (ev.ctrlKey || ev.metaKey) { const p = pt(ev), z = clamp(view.z * Math.exp(-ev.deltaY * .01), .05, 3); view.ox = p.x - (p.x - view.ox) * z / view.z; view.oy = p.y - (p.y - view.oy) * z / view.z; view.z = z; }
  else if (cropMode && selEl()) { const e = selEl(); zoomPhoto(e, (e.cz || 1) * Math.exp(-ev.deltaY * .002)); clearTimeout(wheelT); wheelT = setTimeout(commit, 400); dirty(); return; }
  else { view.ox -= ev.deltaX || (ev.shiftKey || H() * view.z < stage.clientHeight ? ev.deltaY : 0); if (!ev.shiftKey && H() * view.z >= stage.clientHeight) view.oy -= ev.deltaY; }
  autoFit = false; clampView(); dirty();
}, {passive:false});
let wheelT = 0;
const adjustable = e => !!(e && e.t === 'img' && e.src && !e.cut);
// Zooms the photo in e by k from its state in o, moving the point under `from` to `to`. The frame never changes.
function movePhoto(e, o, from, to, k){
  const src = getSrc(e); if (!src) return;
  const b = frameBox(e), sw = src.naturalWidth || src.width, sh = src.naturalHeight || src.height, sc = Math.max(b.w / sw, b.h / sh), z0 = Math.max(1, o.cz || 1), m = e.flip ? -1 : 1;
  e.cz = clamp(z0 * k, 1, 6); const q = e.cz / z0, p0 = toLocal(o, from), p1 = toLocal(o, to), bx = b.x || 0, by = b.y || 0;
  const axis = (size, box, c0, a, z) => { const off = z - (a + c0 * (size * z0 - box) / 2) * q, ex = size * e.cz - box; return ex > 1 ? clamp(-2 * off / ex, -1, 1) : 0; };
  e.cx = axis(sw * sc, b.w, o.cx || 0, (p0.x - bx) * m, (p1.x - bx) * m); e.cy = axis(sh * sc, b.h, o.cy || 0, p0.y - by, p1.y - by);
}
// Zooms the photo around the middle of its frame.
function zoomPhoto(e, z){ const b = frameBox(e), r = rot(b.x || 0, b.y || 0, e.r || 0), c = {x:e.x + e.w / 2 + r.x, y:e.y + e.h / 2 + r.y}; movePhoto(e, clone(e), c, c, z / Math.max(1, e.cz || 1)); }
const rot = (x, y, a) => { a *= deg; return {x:x * Math.cos(a) - y * Math.sin(a), y:x * Math.sin(a) + y * Math.cos(a)}; };
function snapAngle(a){ a = ((a % 360) + 540) % 360 - 180; for (const t of [-180, -90, -45, 0, 45, 90, 180]) if (Math.abs(a - t) < 4) return t; return Math.round(a * 10) / 10; }
function scaleAbout(e, o, k){
  const cx = o.x + o.w / 2, cy = o.y + o.h / 2; k = Math.max(k, 24 / Math.min(o.w, o.h || o.w));
  e.w = o.w * k; e.h = o.h * k; if (e.t === 'text') { e.fs = Math.max(6, o.fs * k); if (e.sw) e.sw = o.sw * k; }
  if (e.t === 'img' && e.bw) e.bw = o.bw * k;
  e.x = cx - e.w / 2; e.y = cy - e.h / 2;
}
function snapMove(e, x, y){
  guides = []; const t = 9 / view.z, Wd = W(), xs = [], ys = [0, H() / 2, H()];
  for (let i = 0; i <= P.n; i++) { xs.push(i * Wd); if (i < P.n) xs.push((i + .5) * Wd); }
  for (const o of P.els) if (o.id !== e.id) { xs.push(o.x, o.x + o.w / 2, o.x + o.w); ys.push(o.y, o.y + o.h / 2, o.y + o.h); }
  let bx = null, by = null;
  const ox = e.t === 'trans' ? [e.w / 2] : [0, e.w / 2, e.w], oy = e.t === 'trans' ? [e.h / 2] : [0, e.h / 2, e.h];   // strips line up by their middle
  for (const off of ox) for (const g of xs) if (Math.abs(x + off - g) < t && (bx == null || Math.abs(x + off - g) < Math.abs(bx.d))) bx = {d:x + off - g, g};
  for (const off of oy) for (const g of ys) if (Math.abs(y + off - g) < t && (by == null || Math.abs(y + off - g) < Math.abs(by.d))) by = {d:y + off - g, g};
  if (bx) { x -= bx.d; guides.push({x:bx.g}); }
  if (by) { y -= by.d; guides.push({y:by.g}); }
  return {x, y};
}
let hintT = setTimeout(hideHint, 6000);
function hideHint(){ $('#hint').style.opacity = 0; }

/* ================= Undo / save ================= */
const snap = () => JSON.stringify({format:P.format, n:P.n, bg:P.bg, els:P.els, tpl:P.tpl || null});
let lastSnap = '';
function commit(){
  const s = snap(); if (s === lastSnap) return;
  hist.push(lastSnap); if (hist.length > 60) hist.shift(); fut = []; lastSnap = s; save(); undoBtns();
}
function restore(s){ const o = JSON.parse(s); Object.assign(P, o); lastSnap = s; if (sel && !selEl()) sel = null; P.els.flatMap(srcs).forEach(loadImg); P.bg.img && loadImg(P.bg.img); fitIfNeeded(); dirty(); showPanel(); save(); undoBtns(); }
function undo(){ if (!hist.length) return; fut.push(lastSnap); restore(hist.pop()); }
function redo(){ if (!fut.length) return; hist.push(lastSnap); restore(fut.pop()); }
function undoBtns(){ $('#bUndo').disabled = !hist.length; $('#bRedo').disabled = !fut.length; }
let saveT = null;
function save(){ clearTimeout(saveT); saveT = setTimeout(saveNow, 700); }
async function saveNow(){
  if (!P) return; clearTimeout(saveT); P.updated = Date.now();
  try { pruneAssets(); P.thumb = await thumb(); P.wide = true; } catch (e) {}
  return await dbPut(clone(P)) != null;
}
// the whole strip, small: projects are shown at full length
async function thumb(){
  const s = Math.min(480 / H(), 8000 / TW()), c = document.createElement('canvas'); c.width = Math.round(TW() * s); c.height = Math.round(H() * s);
  const x = c.getContext('2d'); x.scale(s, s); drawScene(x, {ph:P.own ? 'sample' : 'soft'}); return c.toDataURL('image/jpeg', .78);
}
let lastFit = '';
function fitIfNeeded(){ const k = P.format + P.n; if (k !== lastFit) { lastFit = k; fitView(); } }

/* ================= Element ops ================= */
function add(e, noSel){
  e.id = uid(); P.els.push(e); pop([e.id], .5); if (!noSel) select(e.id); commit(); return e;
}
function centerOfView(){ const s = curSlide(); return {x:(s + .5) * W(), y:H() / 2}; }
function select(id){ if (id !== sel) cropMode = false; sel = id; showPanel(); dirty(); }
// Adjust mode: the frame stays as it is while the photo inside it is zoomed and moved.
function setCrop(on, touching){ cropMode = on; showPanel(); if (on) { hideHint(); if (!touching && mobile() && sheet !== 'min') setSheet('min'); } dirty(); }
$('#adjBtn').onclick = () => setCrop(true); $('#fillBtn').onclick = () => fillEmpty();
$('#adjDone').onclick = () => setCrop(false);
$('#adjReset').onclick = () => { const e = selEl(); if (e) { e.cz = 1; e.cx = e.cy = 0; commit(); dirty(); } };
$('#adjZ').oninput = ev => { const e = selEl(); if (e) { zoomPhoto(e, +ev.target.value); dirty(); } };
$('#adjZ').onchange = () => commit();
// A photo in a frame comes out first and leaves the frame, ready to fill again. Photos put loose on the canvas, and people lifted to the front, have no frame to leave.
const inFrame = e => !!(e && e.t === 'img' && e.src && !e.loose && !(e.cut && e.cut.pop));
function takeOut(e){
  const id = photoOf(e); if (e.cut) uncut(e); Object.assign(e, {src:null, was:id, cz:1, cx:0, cy:0}); delete e.keep;
  P.tray = P.tray || []; if (!P.tray.includes(id)) P.tray.push(id);
  cropMode = false; pop([e.id], .92); commit(); showPanel(); dirty(); toast('Photo taken out. Delete again to remove the frame too.');
}
function del(){ const e = selEl(); if (!e) return; if (inFrame(e)) return takeOut(e); P.els = P.els.filter(o => o !== e); sel = null; cropMode = false; commit(); showPanel(); dirty(); }
function dup(){ const e = selEl(); if (!e) return; const c = clone(e); c.x += 40; c.y += 40; add(c); }
function layer(dir){ const e = selEl(); if (!e) return; const i = P.els.indexOf(e); const j = dir === 'top' ? P.els.length - 1 : dir === 'bottom' ? 0 : clamp(i + dir, 0, P.els.length - 1); P.els.splice(i, 1); P.els.splice(j, 0, e); commit(); dirty(); }

function addText(preset){
  const c = centerOfView(), base = {t:'text', text:'Your text', font:'Inter', fs:90, color:'#111111', al:'center', bold:true, it:false, lh:1.15, ls:0, up:false, bg:null, bgm:'none', sw:0, sc:'#000000', sh:'none', op:1, r:0, w:W() * .8, h:100};
  const e = Object.assign(base, TEXT_PRESETS[preset].p);
  if (isDark()) { if (e.color === '#111111') e.color = '#ffffff'; }
  e.x = c.x - e.w / 2; e.y = c.y - 50; add(e);
}
function isDark(){ const c = P.bg.c[0].replace('#', ''); const n = parseInt(c.length === 3 ? c.replace(/./g, '$&$&') : c, 16); return ((n >> 16) * .299 + (n >> 8 & 255) * .587 + (n & 255) * .114) < 120 || !!P.bg.img; }
const TEXT_PRESETS = {
  title:{label:'Title', p:{text:'Sunday', font:'Bodoni Moda', fs:300, bold:false, lh:1, ls:-5}},
  slant:{label:'by the sea', p:{text:'by the sea', font:'Bodoni Moda', fs:200, bold:false, it:true, lh:1, ls:-3}},
  cap:{label:'Caption', p:{text:'Day one', font:'Figtree', fs:54, bold:false, al:'left', w:600}},
  note:{label:'we stayed', p:{text:'we stayed', font:'Nothing You Could Do', fs:96, bold:false, r:-4}},
  head:{label:'Big heading', p:{text:'Big heading', font:'Anton', fs:150, bold:false, up:true, lh:1}},
  sub:{label:'Subheading', p:{text:'A little subheading', font:'Space Grotesk', fs:64, bold:true}},
  body:{label:'Body text', p:{text:'Tell the story here. Tap to edit.', font:'Inter', fs:44, bold:false, lh:1.35, w:760}},
  hand:{label:'Handwritten', p:{text:'what a day', font:'Caveat', fs:120, bold:true, color:'#ff5a4e'}},
  serif:{label:'Elegant serif', p:{text:'Moments', font:'Playfair Display', fs:130, bold:false, it:true}},
  pill:{label:'Highlight', p:{text:'swipe for more', font:'Inter', fs:52, bold:true, bg:'#ffd23f', bgm:'line', color:'#111111', w:700}},
  outline:{label:'Outline', p:{text:'LOUD', font:'Archivo Black', fs:180, bold:false, hollow:true, sw:4, sc:'#111111', ls:6}},
  glow:{label:'Neon glow', p:{text:'tonight', font:'Pacifico', fs:120, bold:false, color:'#ff8fc7', sh:'glow'}},
  retro:{label:'Retro', p:{text:'Summer', font:'Shrikhand', fs:140, bold:false, color:'#ff5a4e', sh:'hard', sc:'#ffd23f'}},
  type:{label:'Typewriter', p:{text:'dear diary,', font:'Courier Prime', fs:56, bold:false, al:'left'}},
};
function addSticker(emoji){ const c = centerOfView(), s = 260; add({t:'sticker', emoji, x:c.x - s / 2, y:c.y - s / 2, w:s, h:s, r:0, op:1}); }
function addShape(k){
  const c = centerOfView(); let w = 300, h = 300;
  const e = {t:'shape', shape:k, fill:'#ffd23f', fill2:null, sw:0, sc:'#111111', r:0, op:1, rad:0, seed:Math.floor(Math.random() * 1000)};
  if (k === 'tape') { w = 360; h = 90; e.fill = '#f4e9d8'; e.op = .85; e.r = -8; }
  if (k === 'line') { w = 500; h = 14; e.fill = '#111111'; }
  if (k === 'arrow') { w = 360; h = 140; e.fill = '#111111'; }
  if (k === 'sparkle') e.fill = '#ffffff';
  if (k === 'heart') e.fill = '#ff5a4e';
  if (k === 'rect') e.rad = 30;
  Object.assign(e, {x:c.x - w / 2, y:c.y - h / 2, w, h}); add(e);
}
function frame(x, y, w, h, extra){ return Object.assign({t:'img', src:null, x, y, w, h, r:0, op:1, mask:'rect', rad:0, bw:0, bc:'#ffffff', cz:1, cx:0, cy:0, fp:'none', fx:{}, frame:'none', shadow:false}, extra || {}); }

/* ---- Photos ---- */
let pickTarget = null;
function pickPhotos(target){ pickTarget = target || null; const f = $('#file'); f.value = ''; f.click(); }
$('#file').addEventListener('change', async ev => {
  const files = [...ev.target.files]; if (!files.length) return;
  toast(files.length > 1 ? `Adding ${files.length} photos` : 'Adding photo');
  let target = pickTarget; pickTarget = null;
  if (target === 'fresh') { target = null; if (!P.els.length && P.format !== 'post') setN(files.length); }
  await bringIn(files, target);
});
// Adds photo files to the open project. Gives back the ones that could be read.
async function bringIn(files, target){
  const p = P, done = [], ok = [];
  for (const f of files) { if (P !== p) break; try { done.push(await importFile(f)); ok.push(f); } catch (e) { toast('One photo could not be read'); } }
  importing.clear();
  if (P !== p) return [];   // the project was closed meanwhile
  placeImported(done, target);
  return ok;
}
function placeImported(done, target){
  if (!done.length) return;
  if (target === 'bg') { P.bg.img = done[0].id; commit(); dirty(); showPanel(); return; }
  if (target === 'pano') { addPanorama(done[0]); return; }
  // everything picked goes into the tray; a tapped frame gets the first photo
  P.tray = P.tray || []; for (const a of done) if (!P.tray.includes(a.id)) P.tray.push(a.id);
  const tid = target && (target.startsWith('replace:') ? target.slice(8) : target), te = tid && P.els.find(o => o.id === tid);
  if (te) setPhoto(te, done[0].id);
  sel = null; tab = 'photo'; if (sheet === 'min') sheet = 'half';
  const n = te ? done.length - 1 : done.length;
  if (lesson.on) { const t = $('.toast'); if (t) t.hidden = true; }   // the lesson says what comes next, in the same place
  else if (n) toast(te ? `The other ${n === 1 ? 'photo is' : n + ' photos are'} waiting in your tray.` : `${n === 1 ? 'Photo' : n + ' photos'} added. ${toFill().n ? `Fill the frames in one tap, or drag ${n === 1 ? 'it' : 'them'} in.` : `Drag ${n === 1 ? 'it' : 'them'} onto the canvas.`}`);
  commit(); showPanel(); dirty();
}

/* ---- Bucket: photos shared to Kainchi from other apps, waiting for a post ---- */
let bucket = [], bmarked = new Set(), bdb = null, bbusy = false;
function bucketStore(mode, fn){
  bdb = bdb || new Promise((res, rej) => { const r = indexedDB.open('kainchi-bucket', 1); r.onupgradeneeded = () => r.result.createObjectStore('b', {keyPath:'id', autoIncrement:true}); r.onsuccess = () => res(r.result); r.onerror = () => rej(r.error); });
  return bdb.then(d => new Promise((res, rej) => { const t = d.transaction('b', mode), r = fn(t.objectStore('b')); t.oncomplete = () => res(r && r.result); t.onerror = t.onabort = () => rej(t.error); }));
}
// Reads the bucket. New photos are shrunk to 2048 px here, and repeats are dropped.
let bload = Promise.resolve();
const bnew = {added:0, already:0, failed:0};   // what came in since the last message about it
const loadBucket = () => bload = bload.then(readBucket);   // one at a time, so nothing is counted twice
async function readBucket(){
  let all; try { all = await bucketStore('readonly', s => s.getAll()); } catch (e) { bdb = null; return; }
  const r = bnew, seen = new Set(all.map(b => b.hash).filter(Boolean)), keep = [];
  for (const b of all) {
    if (!b.hash) {
      try {
        const hash = [...new Uint8Array(await crypto.subtle.digest('SHA-256', await b.photo.arrayBuffer()))].slice(0, 8).map(x => x.toString(16).padStart(2, '0')).join('');
        if (seen.has(hash)) { r.already++; await bucketStore('readwrite', s => s.delete(b.id)); continue; }
        const im = await createImageBitmap(b.photo), k = Math.min(1, 2048 / Math.max(im.width, im.height)), png = /png|webp|gif/.test(b.photo.type);
        if (k < 1) { const c = document.createElement('canvas'); c.width = Math.round(im.width * k); c.height = Math.round(im.height * k); c.getContext('2d').drawImage(im, 0, 0, c.width, c.height); b.photo = await new Promise(res => c.toBlob(res, png ? 'image/png' : 'image/jpeg', .9)); }
        im.close(); b.hash = hash; seen.add(hash); await bucketStore('readwrite', s => s.put(b)); r.added++;
      } catch (e) { r.failed++; await bucketStore('readwrite', s => s.delete(b.id)); continue; }
    }
    keep.push(b);
  }
  const old = new Map(bucket.map(b => [b.id, b.url]));
  for (const b of keep) { b.url = old.get(b.id) || URL.createObjectURL(b.photo); old.delete(b.id); }
  for (const u of old.values()) URL.revokeObjectURL(u);
  bucket = keep; bmarked = new Set([...bmarked].filter(id => keep.some(b => b.id === id)));
}
const photosN = n => n === 1 ? '1 photo' : n + ' photos';
async function dropFromBucket(list){ await bucketStore('readwrite', s => { list.forEach(b => s.delete(b.id)); }); await loadBucket(); }
function showBucket(){
  const n = bmarked.size, bar = $('#bucketBar'), el = $('#bucket'); bar.hidden = !bucket.length;
  bar.innerHTML = bucket.length ? `<button class="bpill" data-bopen><span class="fan">${bucket.slice(0, 3).map(b => `<img alt="" src="${b.url}">`).join('')}</span>${photosN(bucket.length)} waiting in your bucket</button>` : '';
  if (el) el.innerHTML = bucket.length ? `<div class="ph"><h3>Photo bucket</h3><small>${n ? `${n} of ${bucket.length} picked` : photosN(bucket.length)}</small></div>
    <div class="bgrid">${bucket.map((b, i) => `<button class="bthumb${bmarked.has(b.id) ? ' on' : ''}" data-bmark="${b.id}" aria-pressed="${bmarked.has(b.id)}" aria-label="Bucket photo ${i + 1}"><img alt="" src="${b.url}"><span class="used">${ic('check', 14)}</span></button>`).join('')}</div>
    <div class="row two"><button class="btn" data-brem>${n ? 'Remove' : 'Empty bucket'}</button><button class="btn p" data-bgo>${n ? `Create post with ${n}` : 'Create post'}</button></div>`
    : `<h3>Photo bucket</h3><p class="note">Collect photos as you browse. In Google Photos, tap Share and pick Kainchi. The photos wait here until you make a post.</p><div class="row two"><span></span><button class="btn p" data-x="close">Got it</button></div>`;
}
const showPill = () => { $('#learn').innerHTML = lesson.pill(); };
function openBucket(){ const m = modal('<div class="sheet" id="bucket"></div>'); showBucket(); m.onclick = ev => { if (ev.target === m || ev.target.closest('[data-x="close"]')) closeModal(); }; }
// taps on bucket photos and buttons, wherever they are shown
document.addEventListener('click', ev => {
  const b = ev.target.closest('button'); if (!b) return; const d = b.dataset;
  if (d.bmark) { const id = +d.bmark, x = $('#bucket').scrollTop; bmarked.has(id) ? bmarked.delete(id) : bmarked.add(id); showBucket(); $('#bucket').scrollTop = x; }
  if ('bopen' in d) openBucket(); if ('bgo' in d) { closeModal(); postFromBucket(); } if ('brem' in d) askEmpty();
});
const pickedBucket = () => bmarked.size ? bucket.filter(b => bmarked.has(b.id)) : bucket.slice();
// Moves bucket photos into the open project. They leave the bucket once the project is saved.
async function useBucket(list){
  if (bbusy || !P || !list.length) return; bbusy = true;
  try {
    const by = new Map(list.map(b => [b.photo, b])), ok = await bringIn(list.map(b => b.photo));
    if (ok.length && await saveNow()) await dropFromBucket(ok.map(f => by.get(f)));
    if (P) showPanel();
  } finally { bbusy = false; }
}
function postFromBucket(){
  const list = pickedBucket(); if (bbusy || !list.length) return;
  bmarked.clear(); const p = newProject('portrait'); p.n = clamp(list.length, 1, 20); openProject(p, true); useBucket(list);
}
function askEmpty(){
  const list = pickedBucket(), m = modal(`<div class="sheet"><h3>Remove ${photosN(list.length)} from the bucket?</h3><p class="note">The originals stay in your gallery.</p><div class="row two"><button class="btn" data-x="no">Keep ${list.length === 1 ? 'it' : 'them'}</button><button class="btn p" data-x="yes">Remove</button></div></div>`);
  m.onclick = async ev => { const x = ev.target.closest('[data-x]'); if (ev.target === m || x) { closeModal(); if (x && x.dataset.x === 'yes') { await dropFromBucket(list); showBucket(); } else if (bucket.length) openBucket(); } };
}
// The service worker opens the app here after a share.
async function onShare(){
  const how = location.hash; if (how !== '#shared' && how !== '#sharefail') return;
  history.replaceState(null, '', location.pathname + location.search);
  await loadBucket(); const r = {...bnew}; Object.assign(bnew, {added:0, already:0, failed:0});
  if (P) { tab = 'photo'; sel = null; showPanel(); } else { showBucket(); if (bucket.length) openBucket(); }
  toast(how === '#sharefail' ? 'Those photos could not be added' : r.added ? `Added ${photosN(r.added)} to your bucket` : r.failed ? 'Those photos could not be read' : 'Already in your bucket');
}
window.addEventListener('hashchange', onShare);

/* ---- Photo tray and drag and drop ---- */
const trayPhotos = () => [...new Set((P.tray || []).concat(P.els.map(photoOf).filter(Boolean)))].filter(id => P.assets[id]);
const photoOf = e => (e = inner(e)).cut ? e.cut.src : e.src;   // the photo behind an element, also for cutouts and cut parts
const uses = id => P.els.filter(e => photoOf(e) === id).length;
function setPhoto(e, id){ if (e.cut) uncut(e); pop([e.id], .92); e.src = id; e.cx = e.cy = 0; e.cz = 1; }
function addPhotoAt(id, c){
  const im = imgs[id], aw = im && im.naturalWidth || 4, ah = im && im.naturalHeight || 3, m = Math.min(W(), H()) * .6, k = Math.min(m / aw, m / ah);
  const n = frame(c.x - aw * k / 2, c.y - ah * k / 2, aw * k, ah * k, {src:id, loose:true}); n.id = uid(); P.els.push(n); pop([n.id], .5);
}
function placeFromTray(id){
  const se = selEl(); if (se && se.t === 'img') { setPhoto(se, id); commit(); showPanel(); dirty(); return; }
  const s = curSlide(), e = P.els.filter(o => o.t === 'img' && !o.src).sort((a, b) => (a.x >= s * W() - 1 ? 0 : 1) - (b.x >= s * W() - 1 ? 0 : 1) || a.x - b.x || a.y - b.y)[0];
  e ? setPhoto(e, id) : addPhotoAt(id, centerOfView()); commit(); showPanel(); dirty();
}
// How many empty frames the unused photos can fill, and whether that is every one of them.
function toFill(){ const empty = P.els.filter(e => e.t === 'img' && !e.src).length, unused = empty && trayPhotos().filter(id => !uses(id)).length; return {n:Math.min(empty, unused), all:unused >= empty}; }
// The fill button floats over the canvas while there is something to fill, so nobody has to look for it in the panel.
function showFill(e){
  const b = $('#fillBtn'), {n, all} = toFill(), show = !!n && !cropMode && !(tdrag && tdrag.on) && (e ? e.t === 'img' && !e.src && !drag && tab !== 'frame' : !tab || ['photo', 'tpl', 'layout'].includes(tab));
  if (show) { hideHint(); const t = !all ? `Fill ${n} ${n === 1 ? 'frame' : 'frames'}` : n === 1 ? 'Fill the empty frame' : n === 2 ? 'Fill both frames' : `Fill all ${n} frames`; if (b.lastChild.textContent !== t) b.lastChild.textContent = t; }
  if (b.hidden === show) { b.hidden = !show; if (show) { mv(b, [{transform:'translateY(60%) scale(.9)'}, {transform:'none'}]); fadeIn(b, 180); } }
}
function fillEmpty(){
  const free = trayPhotos().filter(id => !uses(id)), empty = P.els.filter(o => o.t === 'img' && !o.src).sort((a, b) => a.x - b.x || a.y - b.y); let n = 0;
  const put = (e, i) => { if (i < 0 || !free.length) return; e.src = free.splice(i, 1)[0]; pop([e.id], .92); n++; };
  for (const e of empty) if (e.was) put(e, free.indexOf(e.was));   // a photo that was taken out goes back where it was
  for (const e of empty) if (!e.src) put(e, 0);
  commit(); showPanel(); dirty(); toast(n ? `Filled ${n} ${n === 1 ? 'frame' : 'frames'}` : 'No unused photos in the tray');
}
/* ---- Cutouts ---- */
let cutting = false, cutLib = null;
// what a cutout remembers, so the background can come back
const CUT_KEEP = ['w', 'h', 'cz', 'cx', 'cy', 'mask', 'rad', 'frame', 'edge', 'bw', 'bc', 'shadow', 'flip'];
async function cutOut(pop){
  const e = selEl(); if (cutting || !e || !e.src || e.cut) return;
  const proj = P, src = e.src; cutting = true; cropMode = false; showPanel();
  if (!cutLib) toast('Getting cutouts ready. The first time takes a moment to download.');
  try {
    if (!cutLib) cutLib = await import('./cutout/cutout.js');
    const im = await loadImg(src), r = await cutLib.cutPeople(im);
    if (P !== proj || !P.els.includes(e) && !P.els.some(o => o.id === e.id)) return;
    const o = P.els.find(q => q.id === e.id); if (o.src !== src || o.cut) return;
    if (!r) { toast('No person found in this photo'); return; }
    const id = uid(); P.assets[id] = r.canvas.toDataURL('image/webp', .92); await loadImg(id);
    // the person lands exactly where they are in the photo
    const b = frameBox(o), iw = im.naturalWidth, ih = im.naturalHeight, s = Math.max(b.w / iw, b.h / ih) * (o.cz || 1), dw = iw * s, dh = ih * s;
    let lx = -dw / 2 - (o.cx || 0) * (dw - b.w) / 2 + (r.x + r.w / 2) * s; const ly = -dh / 2 - (o.cy || 0) * (dh - b.h) / 2 + (r.y + r.h / 2) * s + b.y;
    if (o.flip) lx = -lx; lx += b.x;
    const d = rot(lx, ly, o.r || 0), cx = o.x + o.w / 2 + d.x, cy = o.y + o.h / 2 + d.y, w = r.w * s, h = r.h * s;
    const cut = {src, lx, ly, cw:w}; for (const k of CUT_KEEP) cut[k] = o[k];
    const n = {src:id, cut, x:cx - w / 2, y:cy - h / 2, w, h, cz:1, cx:0, cy:0, mask:'rect', rad:0, frame:'none', edge:'none', bw:0, bc:'#ffffff', shadow:false};
    if (pop) { const c = Object.assign(clone(o), clone(n), {id:uid(), lock:false}); c.cut.pop = true; P.els.push(c); if (sel === o.id) sel = c.id; toast('The person is now their own layer on top. Drag them anywhere.'); }
    else Object.assign(o, n);
    commit();
  } catch (err) { console.error(err); toast(navigator.onLine ? 'The cutout did not work on this photo' : 'Cutouts need a connection the first time'); }
  finally { cutting = false; showPanel(); dirty(); }
}
// back to the whole photo, keeping the size and place the person has now
function uncut(e){
  const c = e.cut, k = e.w / c.cw, cx = e.x + e.w / 2, cy = e.y + e.h / 2, d = rot((!!e.flip === !!c.flip ? c.lx : -c.lx) * k, c.ly * k, e.r || 0), flip = e.flip;
  for (const q of CUT_KEEP) c[q] === undefined ? delete e[q] : e[q] = c[q];
  e.flip = flip; e.src = c.src; e.w *= k; e.h *= k; if (e.bw) e.bw *= k; e.x = cx - d.x - e.w / 2; e.y = cy - d.y - e.h / 2; delete e.cut;
}

/* ---- Frames ---- */
const FRAME_RESET = {frame:'none', mask:'rect', edge:'none', es:'tblr', rad:0, bw:0, bc:'#ffffff', fc:null, ft:1, shadow:false};
const frameOf = e => { const f = FRAMES.find(([, , o]) => { const q = Object.assign({}, FRAME_RESET, o); return q.frame === (e.frame || 'none') && (framed(e) || (q.mask === (e.mask || 'rect') && q.edge === (e.edge || 'none') && (q.edge === 'none' || q.es === (e.es || 'tblr')) && !!q.bw === !!e.bw && !!q.rad === !!e.rad)); }); return f && f[0]; };
function dressFrame(e, k){
  Object.assign(e, FRAME_RESET, FRAMES.find(f => f[0] === k)[2]); if (!(e.seed > 1)) e.seed = 2 + Math.floor(Math.random() * 1e4);
  if (e.frame === 'polaroid' && e.h < e.w * 1.1) { const cy = e.y + e.h / 2; e.h = e.w * 1.18; e.y = cy - e.h / 2; }
}
const isPhoto = e => !!(e && e.t === 'img' && !e.cut);
function applyFrame(k){
  const e = selEl();
  if (isPhoto(e)) { dressFrame(e, k); pop([e.id], .93); commit(); showPanel(); dirty(); return; }
  const c = centerOfView(), w = Math.min(W() * .62, H() * .62), h = k === 'film' ? w * .8 : w * 1.2, n = frame(c.x - w / 2, c.y - h / 2, w, h); dressFrame(n, k); add(n);
}
// The frame shown on the person's own photo, or on a sample when there is none.
let frameCache = {}, tryKey = '';
function tryPhoto(){
  const own = isPhoto(selEl()) && selEl().src ? selEl() : P.els.find(e => isPhoto(e) && e.src), src = own && getSrc(own), key = src ? own.src + JSON.stringify(filterOf(own)) : isPhoto(selEl()) && selEl().demo || 'palace';
  if (key !== tryKey) { tryKey = key; frameCache = {}; }
  if (!src) return simgs[key]; if (frameCache.im) return frameCache.im;
  const w = src.naturalWidth || src.width, h = src.naturalHeight || src.height, s = 340 / Math.min(w, h), c = document.createElement('canvas'); c.width = w * s; c.height = h * s; c.getContext('2d').drawImage(src, 0, 0, c.width, c.height); return frameCache.im = c;
}
function frameThumb(k, im){
  if (frameCache[k]) return frameCache[k];
  const c = document.createElement('canvas'); c.width = 210; c.height = 252; const x = c.getContext('2d'); x.scale(.5, .5);
  const e = frame(30, 30, 360, 440, {seed:9, demoIm:im}); dressFrame(e, k); e.seed = 9; e.y = (504 - e.h) / 2; if (k === 'line') { e.bw = 14; e.x += 7; e.w -= 14; } drawEl(x, e, 'sample');
  return frameCache[k] = c.toDataURL('image/png');
}
const frameCard = (k, l, on, im) => `<button class="frb" data-frame="${k}" aria-pressed="${on}" data-in><img alt="" src="${frameThumb(k, im)}"><span>${l}</span></button>`;
let tdrag = null, dropHover = null;
const frameAt = s => { for (let i = P.els.length - 1; i >= 0; i--) { const e = P.els[i]; if (e.t === 'img' && !e.cut && !e.lock && hitEl(e, s)) return e; } return null; };
function overStage(cx, cy){ const r = cv.getBoundingClientRect(); return cx >= r.left && cx <= r.right && cy >= r.top && cy <= r.bottom ? toScene({x:cx - r.left, y:cy - r.top}) : null; }
function trayMove(ev){
  const d = tdrag; if (!d || ev.pointerId !== d.pid) return;
  const dx = ev.clientX - d.x0, dy = ev.clientY - d.y0;
  if (!d.on) {
    if (Math.hypot(dx, dy) < 7) return;
    if (ev.pointerType !== 'mouse' && -dy < Math.abs(dx)) { tdrag = null; return; }   // sideways swipes scroll the tray
    d.on = true; d.el.classList.add('lifted'); dirty();
    const g = document.createElement('div'); g.id = 'ghost'; g.innerHTML = `<img alt="" src="${P.assets[d.id]}">`; document.body.appendChild(g); d.g = g;
    try { d.el.setPointerCapture(d.pid); } catch (e) {}
  }
  ev.preventDefault();
  d.g.style.transform = `translate(${ev.clientX - 48}px, ${ev.clientY - 110}px)`;
  const s = overStage(ev.clientX, ev.clientY), f = s && frameAt(s);
  d.g.classList.toggle('over', !!f); d.g.classList.toggle('canvas', !!s && !f);
  if ((f && f.id) !== dropHover) { dropHover = f && f.id; dirty(); }
}
function trayUp(ev){
  const d = tdrag; if (!d || ev.pointerId !== d.pid) return; tdrag = null;
  if (!d.on) { if (ev.type === 'pointerup') placeFromTray(d.id); return; }
  d.el.classList.remove('lifted'); d.g.remove(); const hov = dropHover; dropHover = null;
  const s = ev.type === 'pointerup' && overStage(ev.clientX, ev.clientY);
  if (!s) { dirty(); return; }
  const f = hov && P.els.find(o => o.id === hov);
  f ? setPhoto(f, d.id) : addPhotoAt(d.id, s); commit(); showPanel(); dirty();
}
$('#panel').addEventListener('pointerdown', ev => { const t = ev.target.closest('[data-tray]'); if (!t) return; tdrag = {id:t.dataset.tray, pid:ev.pointerId, x0:ev.clientX, y0:ev.clientY, el:t, on:false}; });
window.addEventListener('pointermove', trayMove, {passive:false});
window.addEventListener('pointerup', trayUp); window.addEventListener('pointercancel', trayUp);

function addPanorama(a){
  const e = frame(0, 0, TW(), H(), {src:a.id, loose:true}); add(e); layer('bottom'); toast('Photo spread across all slides');
}

/* ---- Layouts ---- */
const L1 = {
  full:[[0,0,1,1]], halves:[[0,0,.5,1],[.5,0,.5,1]], stack:[[0,0,1,.5],[0,.5,1,.5]],
  hero3:[[0,0,.62,1],[.62,0,.38,.5],[.62,.5,.38,.5]], top3:[[0,0,1,.58],[0,.58,1/3,.42],[1/3,.58,1/3,.42],[2/3,.58,1/3,.42]],
  grid4:[[0,0,.5,.5],[.5,0,.5,.5],[0,.5,.5,.5],[.5,.5,.5,.5]], mosaic5:[[0,0,.5,.55],[.5,0,.5,.55],[0,.55,1/3,.45],[1/3,.55,1/3,.45],[2/3,.55,1/3,.45]],
  grid6:[[0,0,1/3,.5],[1/3,0,1/3,.5],[2/3,0,1/3,.5],[0,.5,1/3,.5],[1/3,.5,1/3,.5],[2/3,.5,1/3,.5]],
  grid9:[0,1,2].flatMap(r => [0,1,2].map(c => [c/3, r/3, 1/3, 1/3])), center:[[.1,.1,.8,.8]],
  strip3:[[.08,0,.84,1/3],[.08,1/3,.84,1/3],[.08,2/3,.84,1/3]], tilt2:[[.06,.08,.56,.5],[.38,.42,.56,.5]],
};
const LS = {
  pano:n => [[0,0,n,1]],
  bridge:n => { const r = []; for (let k = 0; k < n; k++) r.push([k + .07, .07, .86, .56]); for (let i = 1; i < n; i++) r.push([i - .28, .6, .56, .33]); return r; },
  stagger:n => { const m = Math.max(2, Math.round(n * 1.4)), w = .62, r = []; for (let j = 0; j < m; j++) r.push([.06 + j * (n - .12 - w) / (m - 1), j % 2 ? .46 : .08, w, .46]); return r; },
  herogrid:n => { const r = [[0,0,1.45,1]]; r.push([1.45,0,.55,.5],[1.45,.5,.55,.5]); for (let k = 2; k < n; k++) r.push([k,0,.5,.5],[k+.5,0,.5,.5],[k,.5,.5,.5],[k+.5,.5,.5,.5]); return r; },
  ribbon:n => { const r = [[0,.3,n,.4]]; for (let k = 0; k < n; k++) r.push([k + .1, .04, .38, .23],[k + .52, .73, .38, .23]); return r; },
  steps:n => { const m = n * 2, r = []; for (let j = 0; j < m; j++) r.push([.05 + j * (n - .1 - .55) / (m - 1), .05 + (j % 4 < 2 ? j % 4 : 4 - j % 4) * .2, .55, .5]); return r; },
};
const L1N = {full:'Full', halves:'Split', stack:'Stack', hero3:'Hero', top3:'Top + 3', grid4:'Grid 4', mosaic5:'Mosaic', grid6:'Grid 6', grid9:'Grid 9', center:'Framed', strip3:'Film', tilt2:'Overlap'};
const LSN = {pano:'Panorama', bridge:'Bridge', stagger:'Stagger', herogrid:'Hero spill', ribbon:'Ribbon', steps:'Steps'};
let lay = {gap:16, rad:0, margin:0, clear:true};
function applyLayout(kind, key){
  const Wd = W(), Hh = H(), g = lay.gap, m = lay.margin;
  if (lay.clear) {
    if (kind === 'one') { const s = curSlide(); P.els = P.els.filter(e => !(e.t === 'img' && !e.cut && e.x >= s * Wd - 2 && e.x + e.w <= (s + 1) * Wd + 2)); }
    else P.els = P.els.filter(e => e.t !== 'img' || e.cut);
  }
  const one = kind === 'one', sl = curSlide(), n = one ? 1 : P.n;
  const ax = one ? sl * Wd + m : m, aw = (one ? Wd : TW()) - 2 * m, ay = m, ah = Hh - 2 * m, ux = aw / n;
  const rects = one ? L1[key] : LS[key](P.n);
  const tilt = key === 'tilt2', E = 1e-6;
  rects.forEach((r, i) => {
    const l = r[0] < E ? g : g / 2, t = r[1] < E ? g : g / 2, rt = r[0] + r[2] > n - E ? g : g / 2, b = r[1] + r[3] > 1 - E ? g : g / 2;
    const fx = ax + r[0] * ux + l, fy = ay + r[1] * ah + t, fw = r[2] * ux - l - rt, fh = r[3] * ah - t - b;
    const e = frame(fx, fy, Math.max(40, fw), Math.max(40, fh), {rad:lay.rad});
    if (tilt) { e.r = i ? 4 : -4; e.shadow = true; e.bw = 14; }
    e.id = uid(); P.els.splice(P.els.filter(o => o.t === 'img' && !o.cut).length ? P.els.indexOf(P.els.filter(o => o.t === 'img' && !o.cut).pop()) + 1 : 0, 0, e);
  });
  if (!one) P.tpl = null; sel = null; pop(P.els.filter(o => o.t === 'img' && !o.src).map(o => o.id), .8, 35); commit(); showPanel(); dirty();
  toast('Tap a frame to add a photo, or add several at once');
}
function layoutSvg(rects, n){
  const vw = 60 * n, s = 60;
  return `<svg viewBox="0 0 ${vw} 60"><rect width="${vw}" height="60" fill="var(--bg)" rx="5"/>` +
    rects.map(r => `<rect x="${r[0] * s + 1}" y="${r[1] * s + 1}" width="${r[2] * s - 2}" height="${r[3] * s - 2}" rx="1.500" fill="var(--mute)" opacity=".62"/>`).join('') +
    Array.from({length:n - 1}, (_, i) => `<path d="M${(i + 1) * s} 0v60" stroke="var(--acc)" stroke-width="1.2" stroke-dasharray="4 3"/>`).join('') + '</svg>';
}

/* ---- Templates ----
   Each template builds one slide at a time (slide), plus optional pieces that cross a seam (seam),
   so adding a slide later continues the design. Elements with sp:1 stretch across the whole strip. */
const F = (x, y, w, h, o) => Object.assign(frame(x, y, w, h, o), {id:uid()});
const FEATURED = ['postbag','headline','captiontop','weekend','storytime','places','contact','hottake','coverstory','timeline','nocturne','recipe'];   // shown first: a few of each kind. Keep in sync with Catalog.kt
const TCATS = [['all','All'],['news','News'],['memes','Memes'],['stories','Stories'],['guides','Guides'],['editorial','Editorial'],['gallery','Gallery'],['keepsake','Keepsake'],['classic','Classic']];
/* The new designs, written in slide units (one slide is 1 wide and 1 tall) over four slides. They start again every fourth slide.
   Keep in sync with Templates.kt. ph: sample, x, y, w, h, frame, tilt. tx: words, x, y, size, color, font (d display, i italic, u plain, h handwriting), tilt. */
const ph = (n, x, y, w, h, f, r = 0) => ({n, x, y, w, h, f, r}), tx = (s, x, y, z, c, ff = 'd', r = 0) => ({s, x, y, z, c, ff, r});
const TFONT = {d:['Bodoni Moda', false, -.02], i:['Bodoni Moda', true, -.02], u:['Figtree', false, 0], b:['Figtree', false, 0, true], a:['Anton', false, 0], h:['Nothing You Could Do', false, 0]};
// pr: a photo with rounded corners (rad, in slide widths), a mask or a filter; a height of 0 means square. tb: words in a column w wide. bx: a plain shape.
const pr = (n, x, y, w, h, o = {}) => ({n, x, y, w, h, r:0, o}), tb = (s, x, y, bw, z, c, ff = 'u', o = {}) => ({s, x, y, bw, z, c, ff, r:0, o}), bx = (x, y, w, h, fill, o = {}) => ({box:fill, x, y, w, h, r:0, o});
const film = (y, d, o) => o.map((n, i) => ph(n, d + i * .69, y, .69, .3, 'film'));
function unit(q, z, off){
  const w = W(), h = H(), x = (q.x + off) * w, y = q.y * h;
  if (q.o) {
    const o = q.o, hh = q.h ? q.h * h : q.w * w, rad = Math.round((o.rad || 0) * w); let e;
    if (q.n) e = F(x, y, q.w * w, hh, {demo:q.n, rad, mask:o.mask || 'rect', fp:o.fp || 'none'});
    else if (q.box) e = Object.assign(sh(o.shape || 'rect', x, y, q.w * w, hh, q.box), {rad});
    else { const [font, it, ls, bold] = TFONT[q.ff], fs = Math.round(q.z * Math.min(h, w * 1.25)); e = T(q.s, {font, it, bold:!!bold, fs, lh:o.lh || 1.15, ls:Math.round(ls * fs), color:q.c, al:o.al || 'left', up:!!o.up, bg:o.bg || o.bgk || null, bgm:o.bg ? 'line' : o.bgk ? 'block' : 'none', sw:Math.round((o.sw || 0) * h), sc:o.sc || '#000', x, y, w:q.bw * w}); }
    e.z = z; return e;
  }
  if (q.n) { const e = F(x, y, q.w * w, q.h * h, {demo:q.n, r:q.r, seed:11 + z * 7}); if (q.f) { const size = [e.w, e.h, e.y]; dressFrame(e, q.f); [e.w, e.h, e.y] = size; if (q.f === 'ripmat') e.ft = .35; } e.z = z; return e; }
  const [font, it, ls] = TFONT[q.ff], fs = q.z * h, e = T(q.s, {font, it, bold:false, fs, lh:1, ls:Math.round(ls * fs), color:q.c, al:'left', x, y, r:q.r, w:q.s.length * fs});
  ctx.save(); ctx.font = textFont(e); if ('letterSpacing' in ctx) ctx.letterSpacing = e.ls + 'px'; e.w = Math.ceil(ctx.measureText(q.s).width * 1.03 + fs * .12); ctx.restore(); e.h = fs; e.z = z; return e;
}
// loop: the slides that repeat after the fourth, so a cover is never shown twice.
const D = (k, cat, name, sub, bg, items, loop) => ({k, cat, name, sub, n:4, bg:{type:'solid', c:[bg], pat:'none'},
  slide(i){ const at = i < 4 || !loop ? i % 4 : loop[(i - 4) % loop.length], off = i - at; return items.flatMap((q, z) => Math.max(0, Math.floor(q.x)) === at ? [unit(q, z, off)] : []); }});
const TEMPLATES = [
  D('postbag', 'keepsake', 'Postbag', 'Instants, tape and a note', '#2a3f73', [ph('coast',-.1,.3,.62,.5,'print',-4), ph('palace',.3,.07,.66,.58,'polaroid',-3), ph('canal',.78,.36,.64,.56,'polaroid',5), ph('sail',1.5,.09,.84,.44,'taped',2), ph('latte',2.02,.44,.6,.5,'polaroid',-5), ph('beach',2.6,.1,.96,.46,'print',3), ph('volcano',3.24,.42,.64,.54,'stamp',-3), tx('we stayed',1.52,.64,.062,'#ffeebc','h',-4), tx('an extra day',1.5,.74,.062,'#ffeebc','h',-4), tx('next year?',2.76,.72,.06,'#ffeebc','h',3)]),
  D('weekend', 'editorial', 'Long weekend', 'A big title and one wide view', '#0f3f49', [ph('beach',.7,0,1.95,1), tx('Long',.09,.1,.3,'#fff6ea'), tx('weekend',.09,.37,.3,'#fff6ea','i'), ph('sail',2.8,.09,1.05,.5), ph('salt',2.8,.64,.46,.27), tx('Out early, back late',3.33,.66,.042,'#fff6ea','u'), tx('Four days by the sea',.1,.88,.042,'#fff6ea','u')]),
  D('nocturne', 'gallery', 'Nocturne', 'Thin frames on black', '#110d10', [ph('dunes',.2,.2,1.62,.56,'hair'), ph('volcano',2.08,.13,.72,.5,'mat'), ph('latte',3.02,.34,.78,.42,'hair'), tx('Nocturne',2.06,.72,.15,'#ead5b1','i'), tx('One night in the desert',.2,.82,.04,'#ead5b1','u')]),
  D('coverstory', 'editorial', 'Cover story', 'One word across the cuts', '#6a1f1c', [ph('palace',0,0,1.04,1), tx('Jaipur',1.0,.34,.46,'#ffe9cf'), ph('latte',1.5,.09,1.02,.26), ph('coast',2.72,0,1.28,1), tx('Pink city, first light',2.02,.86,.05,'#ffe9cf','i')]),
  D('contact', 'keepsake', 'Contact sheet', 'Three strips of film', '#e9643f', [...film(.04,-.2,['beach','sail','salt','coast','beach','canal']), ...film(.35,-.46,['palace','canal','palace','latte','palace','coast','volcano']), ...film(.66,-.08,['dunes','volcano','dunes','salt','volcano','dunes'])]),
  D('columns', 'editorial', 'Columns', 'Seven tall photos in step', '#f6dfd9', [...['dunes','canal','sail','palace','salt','volcano','coast'].map((n, i) => ph(n, .1 + i * .55, i % 2 ? .17 : .06, .47, .65)), tx('North to south, in seven stops',.1,.87,.066,'#4a1220','i')]),
  D('horizon', 'gallery', 'Horizon', 'Four places on one line', '#cfe0e6', [ph('beach',0,.32,1.56,.42), ph('salt',1.56,.32,.9,.42), ph('sail',2.46,.32,.74,.42), ph('dunes',3.2,.32,.8,.42), tx('Same line,',.12,.09,.125,'#14323c'), tx('four mornings',1.12,.09,.125,'#14323c','i'), tx('Bay',.12,.79,.04,'#14323c','u'), tx('Flats',1.62,.79,.04,'#14323c','u'), tx('Strait',2.52,.79,.04,'#14323c','u'), tx('Dunes',3.26,.79,.04,'#14323c','u')]),
  D('tornpages', 'keepsake', 'Torn pages', 'Four photos, ripped and joined', '#e7b18f', [ph('coast',-.06,-.03,1.2,1.06,'ripmat'), ph('dunes',2.0,-.03,1.3,1.06,'ripmat'), ph('beach',1.02,-.03,1.14,1.06,'ripmat'), ph('palace',3.14,-.03,.95,1.06,'ripmat'), tx('Southbound',.5,.42,.27,'#fffaf0','i')]),
  D('salon', 'gallery', 'Salon', 'Space, and small captions', '#f8f6f3', [ph('salt',.2,.18,1.5,.6), ph('palace',2.0,.1,.62,.5), ph('canal',2.0,.66,.36,.22), ph('sail',2.86,.18,.94,.6), tx('Salt flats, before anyone woke',.2,.83,.038,'#4d4644','u'), tx('The crossing',2.86,.83,.038,'#4d4644','u')]),
  // <posts>
  D('headline', 'news', 'Headline', 'Photo, headline, facts, sources', '#f5f0e8', [ph('street',0,0,1,0.58), tb('City news',0.08,0.553,0.5,0.034,'#ffffff','b',{bg:'#c02a1c'}), tb('Buses go free on Sundays from March',0.08,0.64,0.84,0.092,'#17130f','d',{lh:1}), tb('What changes, and when',0.08,0.93,0.84,0.032,'#17130f','u'), tb('What is changing',1.08,0.08,0.84,0.092,'#17130f','d',{lh:1}), bx(1.08,0.31,0.84,0.0022,'#17130f'), tb('Every route, all day',1.08,0.332,0.84,0.044,'#17130f','b'), tb('Buses and trams are free from 5 am to midnight.',1.08,0.393,0.8,0.036,'#17130f','u',{lh:1.35}), bx(1.08,0.52,0.84,0.0022,'#17130f'), tb('No ticket needed',1.08,0.542,0.84,0.044,'#17130f','b'), tb('Get on through any door. Nothing to tap or show.',1.08,0.603,0.8,0.036,'#17130f','u',{lh:1.35}), bx(1.08,0.73,0.84,0.0022,'#17130f'), tb('Night buses stay paid',1.08,0.752,0.84,0.044,'#17130f','b'), tb('The usual fare starts again after midnight.',1.08,0.813,0.8,0.036,'#17130f','u',{lh:1.35}), ph('canal',2,0,1,0.46), tb('“People will come back to the center.”',2.08,0.51,0.84,0.082,'#17130f','i',{lh:1.05}), tb('Name, and why they matter here',2.08,0.9,0.84,0.034,'#17130f','u'), tb('What happens next',3.08,0.08,0.84,0.092,'#17130f','d',{lh:1}), tb('1 March',3.08,0.33,0.36,0.04,'#c02a1c','b'), tb('First free Sunday',3.42,0.33,0.5,0.04,'#17130f','u',{lh:1.3}), tb('30 June',3.08,0.48,0.36,0.04,'#c02a1c','b'), tb('The city counts the riders',3.42,0.48,0.5,0.04,'#17130f','u',{lh:1.3}), tb('September',3.08,0.63,0.36,0.04,'#c02a1c','b'), tb('A vote on keeping it',3.42,0.63,0.5,0.04,'#17130f','u',{lh:1.3}), bx(3.08,0.84,0.84,0.0022,'#17130f'), tb('Sources: add names or links here',3.08,0.865,0.84,0.034,'#17130f','u')], [1,2]),
  D('frontpage', 'news', 'Front page', 'A newspaper across the slides', '#ebe4d4', [tb('The Daily Post',0.08,0.05,1.86,0.23,'#1d1a17','d',{lh:1}), bx(0.08,0.3,1,0.0035,'#1d1a17'), bx(1,0.3,0.92,0.0035,'#1d1a17'), pr('palace',0.08,0.335,0.84,0.37), tb('Old market reopens after nine years',0.08,0.735,0.84,0.074,'#1d1a17','d',{lh:1}), tb('Page one, Saturday',0.08,0.915,0.84,0.03,'#1d1a17','u'), tb('The gates opened at six and the queue already reached the river. Traders who had sold from carts since the fire carried their old signs back inside.',1.08,0.335,0.4,0.0335,'#1d1a17','u',{lh:1.4}), tb('The roof is new, the tiles are not. Most were cleaned by hand and put back in the order they came down.',1.52,0.335,0.4,0.0335,'#1d1a17','u',{lh:1.4}), bx(1.5,0.34,0.0025,0.4,'#1d1a17'), pr('street',1.08,0.775,0.84,0.17), pr('coast',2.08,0.06,0.84,0.44), tb('The town, seen from the ridge',2.08,0.515,0.84,0.028,'#1d1a17','u'), tb('“We kept every sign.”',2.08,0.585,0.84,0.1,'#1d1a17','i',{lh:1}), tb('Add a quote here, and who said it.',2.08,0.83,0.7,0.036,'#1d1a17','u',{lh:1.35}), tb('Also today',3.08,0.06,0.84,0.1,'#1d1a17','d'), bx(3.08,0.22,0.84,0.0025,'#1d1a17'), tb('Ferry adds a late crossing',3.08,0.245,0.8,0.055,'#1d1a17','d',{lh:1.05}), bx(3.08,0.385,0.84,0.0025,'#1d1a17'), tb('School garden wins again',3.08,0.41,0.8,0.055,'#1d1a17','d',{lh:1.05}), bx(3.08,0.55,0.84,0.0025,'#1d1a17'), tb('Rain expected by Monday',3.08,0.575,0.8,0.055,'#1d1a17','d',{lh:1.05}), bx(3.08,0.715,0.84,0.0025,'#1d1a17'), tb('Library opens on Sundays',3.08,0.74,0.8,0.055,'#1d1a17','d',{lh:1.05}), bx(3.08,0.88,0.84,0.0025,'#1d1a17'), tb('Read more: add your link',3.08,0.905,0.84,0.032,'#1d1a17','u')], [2,3]),
  D('numbers', 'news', 'By the numbers', 'Big figures over a rising chart', '#17382d', [bx(0.06,0.91,0.2,0.05,'#2f5c4c'), bx(0.31,0.8795,0.2,0.0805,'#2f5c4c'), bx(0.56,0.885,0.2,0.075,'#2f5c4c'), bx(0.81,0.8725,0.2,0.0875,'#2f5c4c'), bx(1.06,0.842,0.2,0.118,'#2f5c4c'), bx(1.31,0.8475,0.2,0.1125,'#2f5c4c'), bx(1.56,0.835,0.2,0.125,'#2f5c4c'), bx(1.81,0.8045,0.2,0.1555,'#2f5c4c'), bx(2.06,0.81,0.2,0.15,'#2f5c4c'), bx(2.31,0.7975,0.2,0.1625,'#2f5c4c'), bx(2.56,0.767,0.2,0.193,'#2f5c4c'), bx(2.81,0.7725,0.2,0.1875,'#2f5c4c'), bx(3.06,0.76,0.2,0.2,'#2f5c4c'), bx(3.31,0.7295,0.2,0.2305,'#2f5c4c'), bx(3.56,0.735,0.2,0.225,'#2f5c4c'), bx(3.81,0.7225,0.2,0.2375,'#f6d873'), tb('How the city moved this year',0.08,0.1,0.84,0.13,'#fdf6e0','d',{lh:0.98}), tb('Three numbers worth knowing',0.08,0.62,0.84,0.038,'#f6d873','u'), tb('62%',1.08,0.12,0.9,0.27,'#f6d873','d',{lh:1}), tb('of trips were made on foot, by bike or by bus',1.08,0.45,0.74,0.054,'#fdf6e0','u',{lh:1.25}), tb('4.1k',2.08,0.12,0.9,0.27,'#f6d873','d',{lh:1}), tb('new trees along the roads into town',2.08,0.45,0.74,0.054,'#fdf6e0','u',{lh:1.25}), tb('9 in 10',3.08,0.12,0.9,0.19,'#f6d873','d',{lh:1}), tb('riders said they would do it again',3.08,0.45,0.74,0.054,'#fdf6e0','u',{lh:1.25})], [1,2,3]),
  D('brief', 'news', 'Morning brief', 'A few stories, one per slide', '#bcd9ee', [tb('Three things to know today',0.08,0.08,0.84,0.12,'#112b45','d',{lh:0.98}), tb('Wednesday',0.08,0.55,0.8,0.04,'#112b45','b'), pr('beach',0.08,0.62,1.5,0.3,{rad:0.04}), tb('1',1.08,0.07,0.22,0.17,'#112b45','i',{lh:1}), tb('The coast road is open again',1.08,0.28,0.84,0.084,'#112b45','d',{lh:1}), tb('Repairs finished a week early. Expect slow traffic at the bridge.',1.08,0.47,0.8,0.037,'#112b45','u',{lh:1.35}), tb('2',2.08,0.07,0.22,0.17,'#112b45','i',{lh:1}), tb('Rail strike called off',2.08,0.62,0.84,0.084,'#112b45','d',{lh:1}), tb('Trains run as normal from tomorrow morning.',2.08,0.81,0.8,0.037,'#112b45','u',{lh:1.35}), tb('3',3.08,0.07,0.22,0.17,'#112b45','i',{lh:1}), tb('A record summer for sailing',3.08,0.62,0.84,0.084,'#112b45','d',{lh:1}), tb('The harbor counted more boats than in any year before.',3.08,0.81,0.8,0.037,'#112b45','u',{lh:1.35}), pr('volcano',2.36,0.08,0.56,0.48,{rad:0.04}), pr('sail',3.36,0.08,0.56,0.48,{rad:0.04})], [2,3]),
  D('captiontop', 'memes', 'Caption on top', 'Plain words over a photo', '#ffffff', [tb('“Just one coffee.”\nThree hours later:',0.06,0.055,0.88,0.062,'#111111','b',{lh:1.2}), ph('latte',0,0.27,1,0.73), tb('My bank account after the trip:',1.06,0.055,0.88,0.062,'#111111','b',{lh:1.2}), ph('salt',1,0.27,1,0.73), tb('Nobody:\nMe on holiday at 5 am:',2.06,0.055,0.88,0.062,'#111111','b',{lh:1.2}), ph('dunes',2,0.27,1,0.73), tb('The group chat choosing where to eat:',3.06,0.055,0.88,0.062,'#111111','b',{lh:1.2}), ph('volcano',3,0.27,1,0.73)]),
  D('loud', 'memes', 'Loud caption', 'White capitals, top and bottom', '#111111', [ph('street',0,0,1,1), tb('We leave at 8',0.04,0.035,0.92,0.112,'#ffffff','a',{al:'center', up:1, lh:1.05, sw:0.006, sc:'#000000'}), tb('It is 11',0.04,0.845,0.92,0.112,'#ffffff','a',{al:'center', up:1, lh:1.05, sw:0.006, sc:'#000000'}), ph('canal',1,0,1,1), tb('Short cut',1.04,0.035,0.92,0.112,'#ffffff','a',{al:'center', up:1, lh:1.05, sw:0.006, sc:'#000000'}), tb('They said',1.04,0.845,0.92,0.112,'#ffffff','a',{al:'center', up:1, lh:1.05, sw:0.006, sc:'#000000'}), ph('sail',2,0,1,1), tb('I get seasick',2.04,0.035,0.92,0.112,'#ffffff','a',{al:'center', up:1, lh:1.05, sw:0.006, sc:'#000000'}), tb('Said too late',2.04,0.845,0.92,0.112,'#ffffff','a',{al:'center', up:1, lh:1.05, sw:0.006, sc:'#000000'}), ph('palace',3,0,1,1), tb('Just one photo',3.04,0.035,0.92,0.112,'#ffffff','a',{al:'center', up:1, lh:1.05, sw:0.006, sc:'#000000'}), tb('Photo 214',3.04,0.845,0.92,0.112,'#ffffff','a',{al:'center', up:1, lh:1.05, sw:0.006, sc:'#000000'})]),
  D('expect', 'memes', 'Plan, reality', 'Two photos that disagree', '#f2542d', [ph('beach',0.06,0.05,0.88,0.44), ph('street',0.06,0.51,0.88,0.44), tb('The plan',0.1,0.415,0.8,0.046,'#17130f','b',{bg:'#fff4e6'}), tb('The day',0.1,0.875,0.8,0.046,'#17130f','b',{bg:'#fff4e6'}), ph('latte',1.06,0.05,0.88,0.44), ph('salt',1.06,0.51,0.88,0.44), tb('Breakfast in the photo',1.1,0.415,0.8,0.046,'#17130f','b',{bg:'#fff4e6'}), tb('Breakfast',1.1,0.875,0.8,0.046,'#17130f','b',{bg:'#fff4e6'}), ph('sail',2.06,0.05,0.88,0.44), ph('volcano',2.06,0.51,0.88,0.44), tb('Me, before the meeting',2.1,0.415,0.8,0.046,'#17130f','b',{bg:'#fff4e6'}), tb('Me, after',2.1,0.875,0.8,0.046,'#17130f','b',{bg:'#fff4e6'}), ph('coast',3.06,0.05,0.88,0.44), ph('canal',3.06,0.51,0.88,0.44), tb('The view we paid for',3.1,0.415,0.8,0.046,'#17130f','b',{bg:'#fff4e6'}), tb('Our window',3.1,0.875,0.8,0.046,'#17130f','b',{bg:'#fff4e6'})]),
  D('hottake', 'memes', 'Hot take', 'A post card for one opinion', '#c9b6f2', [bx(0.07,0.2,0.86,0.6,'#ffffff',{rad:0.06}), pr('sail',0.13,0.25,0.13,0,{mask:'circle'}), tb('Your name',0.29,0.258,0.55,0.036,'#17121f','b'), tb('@yourhandle',0.29,0.303,0.55,0.032,'#6a6275','u'), tb('Window seats are for people who actually look out of the window.',0.13,0.39,0.74,0.062,'#17121f','u',{lh:1.25}), bx(1.07,0.2,0.86,0.6,'#ffffff',{rad:0.06}), pr('latte',1.13,0.25,0.13,0,{mask:'circle'}), tb('Your name',1.29,0.258,0.55,0.036,'#17121f','b'), tb('@yourhandle',1.29,0.303,0.55,0.032,'#6a6275','u'), tb('Airport coffee tastes better because you have nowhere else to be.',1.13,0.39,0.74,0.062,'#17121f','u',{lh:1.25}), bx(2.07,0.2,0.86,0.6,'#ffffff',{rad:0.06}), pr('street',2.13,0.25,0.13,0,{mask:'circle'}), tb('Your name',2.29,0.258,0.55,0.036,'#17121f','b'), tb('@yourhandle',2.29,0.303,0.55,0.032,'#6a6275','u'), tb('The best meal of any trip is the one you did not plan.',2.13,0.39,0.74,0.062,'#17121f','u',{lh:1.25}), bx(3.07,0.2,0.86,0.6,'#ffffff',{rad:0.06}), pr('dunes',3.13,0.25,0.13,0,{mask:'circle'}), tb('Your name',3.29,0.258,0.55,0.036,'#17121f','b'), tb('@yourhandle',3.29,0.303,0.55,0.032,'#6a6275','u'), tb('Nobody has ever regretted packing fewer shoes.',3.13,0.39,0.74,0.062,'#17121f','u',{lh:1.25})]),
  D('storytime', 'stories', 'Storytime', 'One story, told in four slides', '#2a1220', [ph('canal',0,0,1,0.55), tb('We missed the last boat home',0.08,0.595,0.84,0.115,'#f8ead6','d',{lh:0.98}), tb('It was ten past nine. The ticket window was shut and the only light came from a bakery across the water.',1.08,0.09,0.82,0.056,'#f8ead6','u',{lh:1.4}), tb('We had two coins and half a map.',1.08,0.66,0.82,0.09,'#f2a65a','i',{lh:1.02}), ph('dunes',2,0,1,0.62), tb('So we walked. Someone started singing, badly, and nobody asked them to stop.',2.08,0.67,0.84,0.05,'#f8ead6','u',{lh:1.35}), tb('We got in at sunrise. The bakery was open again.',3.08,0.09,0.84,0.115,'#f8ead6','d',{lh:1}), pr('latte',3.08,0.6,0.4,0.32), tb('Your turn. What did you miss?',3.54,0.6,0.38,0.044,'#f2a65a','u',{lh:1.3})], [1,2]),
  D('chat', 'stories', 'Group chat', 'A story in messages', '#dfe9df', [tb('The night the car broke down',0.08,0.08,0.84,0.115,'#1a241f','d',{lh:0.98}), tb('Where are you all?',0.06,0.5,0.4665,0.04,'#1a241f','u',{bgk:'#ffffff', lh:1.28}), tb('Do not panic',0.5975,0.61,0.3425,0.04,'#ffffff','u',{bgk:'#17604a', lh:1.28}), tb('I was not panicking until you said that',0.06,0.72,0.74,0.04,'#1a241f','u',{bgk:'#ffffff', lh:1.28}), tb('The car is making a noise',1.3283,0.08,0.6117,0.04,'#ffffff','u',{bgk:'#17604a', lh:1.28}), tb('What kind of noise?',1.06,0.19,0.4991,0.04,'#1a241f','u',{bgk:'#ffffff', lh:1.28}), tb('A goodbye noise',1.5071,0.3,0.4329,0.04,'#ffffff','u',{bgk:'#17604a', lh:1.28}), pr('dunes',1.32,0.42,0.62,0.3,{rad:0.04}), tb('We are here. Wherever that is.',1.2156,0.75,0.7244,0.04,'#ffffff','u',{bgk:'#17604a', lh:1.28}), tb('Is that a volcano',2.06,0.08,0.4225,0.04,'#1a241f','u',{bgk:'#ffffff', lh:1.28}), tb('It is a hill',2.6916,0.19,0.2484,0.04,'#ffffff','u',{bgk:'#17604a', lh:1.28}), pr('volcano',2.32,0.31,0.62,0.34,{rad:0.04}), tb('THAT IS A VOLCANO',2.06,0.69,0.5448,0.04,'#1a241f','u',{bgk:'#ffffff', lh:1.28}), tb('It is a tall hill',2.613,0.8,0.327,0.04,'#ffffff','u',{bgk:'#17604a', lh:1.28}), tb('Update?',3.06,0.08,0.2479,0.04,'#1a241f','u',{bgk:'#ffffff', lh:1.28}), tb('A farmer fixed it with a spoon',3.2251,0.19,0.7149,0.04,'#ffffff','u',{bgk:'#17604a', lh:1.28}), pr('street',3.32,0.31,0.62,0.34,{rad:0.04}), tb('Home by ten. Keep dinner warm.',3.2,0.69,0.74,0.04,'#ffffff','u',{bgk:'#17604a', lh:1.28}), tb('Dinner is gone',3.06,0.83,0.3761,0.04,'#1a241f','u',{bgk:'#ffffff', lh:1.28})], [1,2]),
  D('timeline', 'stories', 'Timeline', 'One line through every slide', '#f1ddbd', [bx(0,0.5,1,0.004,'#3b2314'), bx(1,0.5,1,0.004,'#3b2314'), bx(2,0.5,1,0.004,'#3b2314'), bx(3,0.5,1,0.004,'#3b2314'), tb('How we got here',0.08,0.08,0.84,0.15,'#3b2314','d',{lh:0.96}), tb('Four years, one kitchen table',0.08,0.56,0.7,0.042,'#3b2314','u',{lh:1.3}), bx(1.08,0.4865,0.034,0,'#b4481e',{shape:'circle'}), pr('latte',1.08,0.08,0.84,0.36), tb('2023',1.08,0.55,0.84,0.14,'#b4481e','d',{lh:1}), tb('We sold cakes from the back window.',1.08,0.72,0.8,0.046,'#3b2314','u',{lh:1.3}), bx(2.08,0.4865,0.034,0,'#b4481e',{shape:'circle'}), tb('2025',2.08,0.08,0.84,0.14,'#b4481e','d',{lh:1}), tb('The first real shop, with one table.',2.08,0.25,0.8,0.046,'#3b2314','u',{lh:1.3}), pr('street',2.08,0.56,0.84,0.36), bx(3.08,0.4865,0.034,0,'#b4481e',{shape:'circle'}), pr('coast',3.08,0.08,0.84,0.36), tb('2027',3.08,0.55,0.84,0.14,'#b4481e','d',{lh:1}), tb('A second one, by the sea.',3.08,0.72,0.8,0.046,'#3b2314','u',{lh:1.3})], [1,2]),
  D('howto', 'guides', 'How to', 'Steps, one per slide', '#d5e4bd', [tb('How to pack a week into one bag',0.08,0.08,0.84,0.105,'#1f2d16','d',{lh:0.98}), pr('coast',0.08,0.54,0.84,0.38,{rad:0.04}), tb('1',1.08,0.03,0.4,0.3,'#1f2d16','i',{lh:1}), pr('salt',1.46,0.08,0.46,0.36,{rad:0.04}), tb('Lay it all out',1.08,0.53,0.84,0.1,'#1f2d16','d',{lh:1}), tb('Then put a third of it back.',1.08,0.76,0.76,0.046,'#1f2d16','u',{lh:1.3}), tb('2',2.08,0.03,0.4,0.3,'#1f2d16','i',{lh:1}), pr('dunes',2.46,0.08,0.46,0.36,{rad:0.04}), tb('Roll, do not fold',2.08,0.53,0.84,0.1,'#1f2d16','d',{lh:1}), tb('Shoes go in first, along the bottom.',2.08,0.76,0.76,0.046,'#1f2d16','u',{lh:1.3}), tb('3',3.08,0.03,0.4,0.3,'#1f2d16','i',{lh:1}), pr('street',3.46,0.08,0.46,0.36,{rad:0.04}), tb('Leave a gap',3.08,0.53,0.84,0.1,'#1f2d16','d',{lh:1}), tb('You will bring something home.',3.08,0.76,0.76,0.046,'#1f2d16','u',{lh:1.3})], [1,2,3]),
  D('places', 'guides', 'Save this list', 'Places, picks and favorites', '#fbeae2', [ph('palace',0,0,1,0.56), tb('Nine places to eat in one weekend',0.08,0.61,0.84,0.1,'#5a1a2b','d',{lh:1}), pr('street',1.08,0.08,0.3,0.255,{rad:0.03}), tb('Corner stall',1.43,0.095,0.5,0.06,'#5a1a2b','d',{lh:1}), tb('Go early. Order whatever is on the board.',1.43,0.17,0.49,0.034,'#5a1a2b','u',{lh:1.35}), pr('latte',1.08,0.375,0.3,0.255,{rad:0.03}), tb('Cafe Aurora',1.43,0.39,0.5,0.06,'#5a1a2b','d',{lh:1}), tb('For the window seats and the second coffee.',1.43,0.465,0.49,0.034,'#5a1a2b','u',{lh:1.35}), pr('canal',1.08,0.67,0.3,0.255,{rad:0.03}), tb('Upstairs',1.43,0.685,0.5,0.06,'#5a1a2b','d',{lh:1}), tb('Ring the bell. Yes, that door.',1.43,0.76,0.49,0.034,'#5a1a2b','u',{lh:1.35}), pr('sail',2.08,0.08,0.3,0.255,{rad:0.03}), tb('The boat house',2.43,0.095,0.5,0.06,'#5a1a2b','d',{lh:1}), tb('Grilled fish, paper plates, no menu.',2.43,0.17,0.49,0.034,'#5a1a2b','u',{lh:1.35}), pr('salt',2.08,0.375,0.3,0.255,{rad:0.03}), tb('Sal',2.43,0.39,0.5,0.06,'#5a1a2b','d',{lh:1}), tb('Breakfast until four.',2.43,0.465,0.49,0.034,'#5a1a2b','u',{lh:1.35}), pr('coast',2.08,0.67,0.3,0.255,{rad:0.03}), tb('Hill Street',2.43,0.685,0.5,0.06,'#5a1a2b','d',{lh:1}), tb('A long walk up, a longer lunch.',2.43,0.76,0.49,0.034,'#5a1a2b','u',{lh:1.35}), pr('dunes',3.08,0.08,0.3,0.255,{rad:0.03}), tb('Last Light',3.43,0.095,0.5,0.06,'#5a1a2b','d',{lh:1}), tb('Dinner outside, if you book it.',3.43,0.17,0.49,0.034,'#5a1a2b','u',{lh:1.35}), pr('volcano',3.08,0.375,0.3,0.255,{rad:0.03}), tb('The Red Door',3.43,0.39,0.5,0.06,'#5a1a2b','d',{lh:1}), tb('One dish a day, and it runs out.',3.43,0.465,0.49,0.034,'#5a1a2b','u',{lh:1.35}), pr('beach',3.08,0.67,0.3,0.255,{rad:0.03}), tb('Number nine',3.43,0.685,0.5,0.06,'#5a1a2b','d',{lh:1}), tb('Your pick. Tell us in the comments.',3.43,0.76,0.49,0.034,'#5a1a2b','u',{lh:1.35})], [1,2,3]),
  D('recipe', 'guides', 'Recipe', 'Ingredients, steps and the result', '#f6cf9b', [pr('latte',0.46,0.3,0.98,0,{mask:'circle'}), tb('Cardamom latte',0.08,0.07,0.86,0.14,'#7b2712','d',{lh:0.96}), tb('Ten minutes,\ntwo cups',0.08,0.88,0.5,0.04,'#7b2712','b',{lh:1.25}), tb('You need',1.08,0.05,0.8,0.085,'#7b2712','i',{lh:1}), tb('2 shots of coffee, 300 ml milk, 4 cardamom pods, honey',1.08,0.155,0.84,0.038,'#7b2712','u',{lh:1.35}), tb('Then',2.08,0.07,0.84,0.13,'#7b2712','d',{lh:1}), tb('1',2.08,0.275,0.16,0.12,'#7b2712','i',{lh:1}), tb('Crush the pods and warm them in the milk.',2.27,0.295,0.64,0.048,'#7b2712','u',{lh:1.3}), tb('2',2.08,0.485,0.16,0.12,'#7b2712','i',{lh:1}), tb('Strain. Whisk until it doubles.',2.27,0.505,0.64,0.048,'#7b2712','u',{lh:1.3}), tb('3',2.08,0.695,0.16,0.12,'#7b2712','i',{lh:1}), tb('Pour over the coffee. Honey last.',2.27,0.715,0.64,0.048,'#7b2712','u',{lh:1.3}), ph('street',3,0,1,0.7), tb('Best on a cold step.',3.08,0.75,0.84,0.1,'#7b2712','d',{lh:1})], [2]),
  D('bigquote', 'guides', 'Big words', 'A quote that runs across the cuts', '#1b3aa6', [tb('Take the slow road',0.09,0.1,3.86,0.36,'#fff1d8','d',{lh:1}), tb('and look out of the window',0.09,0.5,3.86,0.27,'#fff1d8','i',{lh:1}), tb('Add who said it',0.1,0.9,0.8,0.036,'#fff1d8','u'), pr('beach',2.2,0.83,1.7,0.12)], [3]),
  // </posts>
  // ---------- Simple ----------
  {k:'clean', cat:'classic', name:'Clean white', sub:'One photo per slide, white border',
    bg:{type:'solid', c:['#ffffff'], pat:'none'},
    slide(k){ const w = W(), h = H(), x = k * w; return [F(x + 60, 60, w - 120, h - 190, {rad:6}), T(k ? '' : 'add a caption', {font:'Inter', fs:40, bold:false, color:'#555555', x:x + 60, y:h - 110, w:w - 120, al:'left'})].filter(e => e.t !== 'text' || e.text); }},
  {k:'bleed', cat:'classic', name:'Full bleed', sub:'Edge-to-edge photos, nothing else',
    bg:{type:'solid', c:['#111111'], pat:'none'},
    slide(k){ return [F(k * W(), 0, W(), H())]; }},
  {k:'black', cat:'classic', name:'Gallery black', sub:'Framed photos on black',
    bg:{type:'solid', c:['#0e0e0e'], pat:'none'},
    slide(k){ const w = W(), h = H(), x = k * w; return [F(x + 100, h * .12, w - 200, h * .64), T(k ? String(k + 1).padStart(2, '0') : 'Untitled series', {font:'Playfair Display', it:true, bold:false, fs:k ? 44 : 64, color:'#e8e2d8', x:x + 100, y:h * .8, w:w - 200, al:'left'})]; }},
  {k:'split', cat:'classic', name:'Side by side', sub:'Two photos on every slide',
    bg:{type:'solid', c:['#ffffff'], pat:'none'},
    slide(k){ const w = W(), h = H(), x = k * w, g = 14; return [F(x + g, g, w / 2 - g * 1.5, h - g * 2), F(x + w / 2 + g / 2, g, w / 2 - g * 1.5, h - g * 2)]; }},
  {k:'grid4', cat:'classic', name:'Four up', sub:'A tidy 2×2 grid per slide',
    bg:{type:'solid', c:['#f6f1ea'], pat:'none'},
    slide(k){ const w = W(), h = H(), x = k * w, g = 16, cw = (w - g * 3) / 2, chh = (h - g * 3) / 2; return [0, 1, 2, 3].map(i => F(x + g + (i % 2) * (cw + g), g + Math.floor(i / 2) * (chh + g), cw, chh, {rad:10})); }},
  {k:'border', cat:'classic', name:'Color border', sub:'Thick matte frame in one color',
    bg:{type:'solid', c:['#e9d8c4'], pat:'grain', po:.08},
    slide(k){ const w = W(), h = H(); return [F(k * w + 90, 90, w - 180, h - 180)]; }},
  {k:'quote', cat:'classic', name:'Quote card', sub:'A calm serif quote',
    bg:{type:'solid', c:['#2b2d42'], pat:'grain', po:.12},
    slide(k){ const w = W(), h = H(), x = k * w; return [T('“', {font:'DM Serif Display', fs:300, bold:false, color:'#ffd23f', x:x + 60, y:h * .08, w:300, al:'left'}),
      T(k ? 'Keep going. The next slide is the best part.' : 'Collect moments, not things.', {font:'DM Serif Display', fs:96, bold:false, color:'#f6f1ea', x:x + 90, y:h * .35, w:w - 180, al:'left', lh:1.1})]; }},

  // ---------- Seamless ----------
  {k:'dump', cat:'classic', name:'Photo dump', sub:'Tilted photos spilling across slides',
    bg:{type:'aurora', c:['#fff4ea','#ffd6e0','#c1f0e8','#d4c1ff'], seed:11, pat:'grain', po:.08},
    slide(k){ const w = W(), h = H(), x = k * w, o = [F(x + w * .08, h * .07, w * .5, h * .4, {rad:26, shadow:true, r:-3}), F(x + w * .44, h * .52, w * .48, h * .4, {rad:26, shadow:true, r:3})];
      if (!k) o.push(T('weekend dump', {font:'Caveat', fs:130, color:'#2b2d42', x:x + 40, y:h * .5, w:w * .5, r:-5, lh:.95}), S('✨', x + w * .66, h * .1, 150)); return o; },
    seam(i){ const w = W(), h = H(); return [F(i * w - w * .17, h * .3, w * .34, h * .28, {rad:22, shadow:true, r:i % 2 ? 5 : -5})]; }},
  {k:'travel', cat:'classic', name:'Travel diary', sub:'One panorama, polaroids on top',
    bg:{type:'solid', c:['#f4e9d8'], pat:'none'},
    once(){ return [Object.assign(F(0, H() * .12, TW(), H() * .5), {sp:1, spm:0})]; },
    slide(k){ const w = W(), h = H(), x = k * w, o = [F(x + w * .18, h * .5, w * .48, w * .58, {frame:'polaroid', r:k % 2 ? 5 : -6}), Object.assign(sh('tape', x + w * .32, h * .48, 220, 60, '#ffd23f'), {op:.8, r:-10})];
      if (!k) o.push(T('Somewhere new', {font:'Playfair Display', it:true, fs:110, bold:false, color:'#3d2c1e', x:x + 60, y:h * .015, w:w * 1.2, al:'left'})); return o; }},
  {k:'wave', cat:'classic', name:'Ribbon', sub:'A photo band runs through every slide',
    bg:{type:'solid', c:['#111111'], pat:'dots', pc:'#ffffff', po:.08},
    once(){ return [Object.assign(F(0, H() * .3, TW(), H() * .4), {sp:1, spm:0})]; },
    slide(k){ const w = W(), h = H(), x = k * w; return [F(x + w * .1, h * .04, w * .38, h * .22, {rad:14}), F(x + w * .52, h * .74, w * .38, h * .22, {rad:14})]; }},
  {k:'circles', cat:'classic', name:'Bubbles', sub:'Round photos floating over the seams',
    bg:{type:'aurora', c:['#fdf6ff','#ffd6e0','#bde0fe','#c1f0e8'], seed:5, pat:'none'},
    slide(k){ const w = W(), h = H(), x = k * w, d = Math.min(w, h) * .56; return [F(x + w * .5 - d / 2, h * .1, d, d, {mask:'circle', shadow:true}), F(x + w * .14, h - Math.min(w, h) * .38, Math.min(w, h) * .26, Math.min(w, h) * .26, {mask:'circle', bw:10, bc:'#ffffff'})]; },
    seam(i){ const w = W(), h = H(), d = Math.min(w, h) * .32; return [F(i * w - d / 2, h * .56, d, d, {mask:'circle', bw:10, bc:'#ffffff', shadow:true})]; }},
  {k:'scrap', cat:'classic', name:'Scrapbook', sub:'Tape, notes and doodles',
    bg:{type:'solid', c:['#efe6d8'], pat:'grid', pc:'#8a6f55', po:.12},
    slide(k){ const w = W(), h = H(), x = k * w, notes = ['best day ever', 'core memory', 'again soon', 'no notes', 'iconic', 'the crew'];
      return [F(x + w * .1, h * .08, w * .52, h * .44, {r:-4, shadow:true, bw:18}), Object.assign(sh('tape', x + w * .26, h * .055, 230, 64, '#f7c59f'), {op:.85, r:-8}),
        F(x + w * .4, h * .5, w * .5, h * .38, {r:5, shadow:true, bw:18}), Object.assign(sh('tape', x + w * .62, h * .48, 220, 62, '#bde0fe'), {op:.85, r:10}),
        T(notes[k % notes.length], {font:'Caveat', fs:90, color:'#3d2c1e', x:x + w * .05, y:h * .78, w:w * .4, r:-6})]; },
    seam(i){ const w = W(), h = H(); return [Object.assign(sh('heart', i * w - 70, h * .44, 140, 130, '#ff5a4e'), {r:-12})]; }},
  {k:'news', cat:'classic', name:'Big news', sub:'Bold words cut across the swipe',
    bg:{type:'linear', c:['#ff5a4e','#ffd23f','#ff8fc7','#d4c1ff'], angle:0, stops:3, pat:'dots', pc:'#ffffff', po:.18},
    slide(k){ const w = W(), h = H(), x = k * w;
      if (!k) return [T('swipe to see →', {font:'Inter', fs:48, color:'#1a0f0e', bg:'#ffffff', bgm:'line', x:x + w * .1, y:h * .8, w:w * .8})];
      return k === 1 ? [] : [F(x + 80, 80, w - 160, h - 160, {rad:40})]; },
    seam(i){ const w = W(), h = H(); return i === 1 ? [T('BIG NEWS', {font:'Anton', fs:Math.min(520, h * .42), bold:false, color:'#1a0f0e', x:w * .25, y:h * .2, w:w * 1.5, lh:.95})] : []; }},

  {k:'torn', cat:'classic', name:'Torn pages', sub:'Full photos joined by torn paper', trans:'torn',
    bg:{type:'solid', c:['#f6f1ea'], pat:'none'},
    slide(k){ const w = W(), h = H(), x = k * w, o = [F(x, 0, w, h)]; if (!k) o.push(T('the good days', {font:'Caveat', fs:130, bold:true, color:'#ffffff', sh:'soft', x:x + 70, y:h * .8, w:w - 140, al:'left', r:-3})); return o; }},

  // ---------- Fun ----------
  {k:'zine', cat:'classic', name:'Zine cutout', sub:'Torn photos, tape and brush strokes', trans:'brush',
    bg:{type:'solid', c:['#e8dcc8'], pat:'grain', po:.1},
    slide(k){ const w = W(), h = H(), x = k * w, words = ['cut', 'paste', 'repeat', 'keep', 'this'];
      return [F(x + w * .1, h * .1, w * .8, h * .56, {edge:'torn', r:k % 2 ? 3 : -3, shadow:true, seed:k * 7 + 3}), Object.assign(sh('tape', x + w * .38, h * .065, 240, 64, '#f7c59f'), {op:.85, r:-6}),
        T(words[k % words.length], {font:'Courier Prime', fs:64, bold:true, color:'#ffffff', bg:'#111111', bgm:'line', x:x + w * .1, y:h * .76, w:w * .6, al:'left', up:true, ls:4})]; }},
  {k:'film', cat:'classic', name:'Film roll', sub:'Sprocket holes and frames',
    bg:{type:'solid', c:['#161616'], pat:'grain', po:.1},
    slide(k){ const w = W(), h = H(), x = k * w, o = [], n = 6, hw = w / n;
      for (let i = 0; i < n; i++) { o.push(Object.assign(sh('rect', x + i * hw + hw * .25, h * .035, hw * .5, h * .05, '#f6f1ea'), {rad:8}), Object.assign(sh('rect', x + i * hw + hw * .25, h * .915, hw * .5, h * .05, '#f6f1ea'), {rad:8})); }
      o.push(F(x + 30, h * .13, w - 60, h * .74, {fp:'film'}), T(`${k + 1}A`, {font:'Courier Prime', fs:34, bold:true, color:'#ff9f1c', x:x + 40, y:h * .09 - 26, w:120, al:'left'})); return o; }},
  {k:'bday', cat:'classic', name:'Birthday', sub:'Confetti, hearts and a big name',
    bg:{type:'aurora', c:['#ffe5ec','#ffb3c6','#ffd23f','#bde0fe'], seed:42, pat:'none'},
    slide(k){ const w = W(), h = H(), x = k * w, em = ['🎉','🎈','🎂','🥳','💖','🎁'];
      const o = k ? [F(x + 70, 70, w - 140, h - 140, {rad:60, bw:16})] : [F(x + w * .14, h * .22, w * .72, w * .72, {mask:'heart', shadow:true}), T('Happy birthday', {font:'Pacifico', fs:110, bold:false, color:'#ff5a4e', x:x + w * .05, y:h * .04, w:w * .9})];
      o.push(S(em[k % em.length], x + w * (k % 2 ? .72 : .08), h * .8, 150)); return o; }},
  {k:'tot', cat:'classic', name:'This or that', sub:'Poll-style pairs',
    bg:{type:'linear', c:['#3a86ff','#8e6cff','#ff8fc7','#d4c1ff'], angle:90, stops:2, pat:'none'},
    slide(k){ const w = W(), h = H(), x = k * w; return [T('this or that?', {font:'Archivo Black', fs:Math.min(90, h * .07), bold:false, color:'#ffffff', x:x + 60, y:h * .05, w:w - 120, up:true}),
      F(x + 60, h * .18, w - 120, h * .35, {rad:36}), T('OR', {font:'Anton', fs:Math.min(100, h * .07), bold:false, color:'#ffd23f', x:x + w / 2 - 100, y:h * .535, w:200}), F(x + 60, h * .62, w - 120, h * .35, {rad:36})]; }},
  {k:'arches', cat:'classic', name:'Soft arches', sub:'Arch-shaped photos in pastel',
    bg:{type:'aurora', c:['#fff8f0','#ffd6c2','#f4e1ff','#d8f3ec'], seed:21, pat:'grain', po:.06},
    slide(k){ const w = W(), h = H(), x = k * w, lab = ['morning','noon','golden hour','night','after'];
      return [F(x + w * .16, h * .1, w * .68, h * .66, {mask:'arch'}), T(lab[k % lab.length], {font:'Playfair Display', it:true, bold:false, fs:80, color:'#6b4f3a', x:x + w * .1, y:h * .8, w:w * .8})]; }},

  // ---------- Text-led ----------
  {k:'tips', cat:'classic', name:'Tips carousel', sub:'Big numbers, short tips',
    bg:{type:'solid', c:['#ffd23f'], pat:'none'},
    slide(k){ const w = W(), h = H(), x = k * w;
      if (!k) return [T('5 tips you need to know', {font:'Archivo Black', bold:false, fs:120, color:'#111111', x:x + 70, y:h * .25, w:w - 140, al:'left', lh:1}), T('swipe →', {font:'Inter', fs:44, color:'#111111', x:x + 70, y:h * .82, w:300, al:'left'})];
      return [T(String(k), {font:'Anton', bold:false, fs:300, color:'#111111', x:x + 60, y:h * .06, w:300, al:'left', lh:1}), T('Write a short headline', {font:'Archivo Black', bold:false, fs:76, color:'#111111', x:x + 70, y:h * .45, w:w - 140, al:'left', lh:1.05}),
        T('One or two lines that explain the tip in plain words.', {font:'Inter', bold:false, fs:42, color:'#3b3b3b', x:x + 70, y:h * .66, w:w - 140, al:'left', lh:1.35})]; }},
  {k:'menu', cat:'classic', name:'Favorites list', sub:'Numbered picks with photos',
    bg:{type:'solid', c:['#fefae0'], pat:'lines', pc:'#bc6c25', po:.15},
    slide(k){ const w = W(), h = H(), x = k * w;
      if (!k) return [T('things I loved this month', {font:'Shrikhand', fs:100, bold:false, color:'#bc6c25', x:x + 60, y:h * .08, w:w - 120, al:'left', lh:1.05}), F(x + w * .1, h * .46, w * .8, h * .46, {mask:'arch'})];
      return [T(String(k), {font:'Anton', fs:240, bold:false, color:'#dda15e', x:x + 50, y:30, w:260, al:'left', lh:1}), F(x + 80, h * .3, w - 160, h * .44, {rad:30}), T('Write a line about it', {font:'Courier Prime', fs:48, bold:true, color:'#283618', x:x + 80, y:h * .8, w:w - 160, al:'left'})]; }},
  {k:'mag', cat:'classic', name:'Magazine', sub:'Editorial cover and spreads',
    bg:{type:'solid', c:['#ffffff'], pat:'none'},
    slide(k){ const w = W(), h = H(), x = k * w;
      if (!k) return [F(x, 0, w, h * .7), T('The Weekend Issue', {font:'DM Serif Display', bold:false, fs:120, color:'#111111', x:x + 50, y:h * .73, w:w - 100, al:'left', lh:1}), T('Vol. 01', {font:'Inter', fs:32, color:'#111111', x:x + 50, y:h * .93, w:300, al:'left', up:true, ls:6})];
      return [F(x + 50, 50, w * .58, h - 100), T(`Chapter ${k}`, {font:'Inter', fs:30, color:'#ff5a4e', x:x + w * .64, y:h * .12, w:w * .32, al:'left', up:true, ls:4}),
        T('A short story about this photo goes here.', {font:'DM Serif Display', bold:false, fs:56, color:'#111111', x:x + w * .64, y:h * .2, w:w * .32, al:'left', lh:1.1})]; }},
  {k:'day', cat:'classic', name:'Day in my life', sub:'Times and moments, great for stories',
    bg:{type:'solid', c:['#f6f1ea'], pat:'none'},
    slide(k){ const w = W(), h = H(), x = k * w, t = ['7:00 am','9:30 am','1:00 pm','4:45 pm','7:30 pm','11:00 pm'];
      return [T(t[k % t.length], {font:'Space Grotesk', fs:52, color:'#ffffff', bg:'#111111', bgm:'line', x:x + 60, y:h * .06, w:360, al:'left'}), F(x + 60, h * .15, w - 120, h * .66, {rad:28}),
        T('what happened here', {font:'Caveat', fs:84, color:'#111111', x:x + 60, y:h * .84, w:w - 120, al:'left'})]; }},
  {k:'ba', cat:'classic', name:'Before / after', sub:'Labeled steps, side by side',
    bg:{type:'solid', c:['#111111'], pat:'none'},
    slide(k){ const w = W(), h = H(), x = k * w, l = k === 0 ? 'Before' : k === 1 ? 'After' : `Step ${k + 1}`;
      return [F(x + 30, 30, w - 60, h - 60, {rad:24}), T(l, {font:'Space Grotesk', fs:60, color:'#111111', bg:'#ffffff', bgm:'line', x:x + 60, y:60, w:360, al:'left'})]; }},
];
function T(text, o){ const e = Object.assign({id:uid(), t:'text', text, font:'Inter', fs:80, color:'#111', al:'center', bold:true, it:false, lh:1.15, ls:0, up:false, bg:null, bgm:'none', sw:0, sc:'#000', sh:'none', op:1, r:0, w:800, h:100, x:0, y:0}, o); if (e.bg && e.bgm === 'none') e.bgm = 'line'; return e; }
function S(emoji, x, y, s){ return {id:uid(), t:'sticker', emoji, x, y, w:s, h:s, r:0, op:1}; }
function sh(shape, x, y, w, h, fill){ return {id:uid(), t:'shape', shape, x, y, w, h, fill, fill2:null, sw:0, sc:'#111', r:0, op:1, rad:0, seed:3}; }
function buildTemplate(t){
  P.bg = Object.assign(P.bg, {type:'solid', c:['#ffffff','#ffd6e0','#c1f0e8','#d4c1ff'], pat:'none', pc:'#000000', po:.12, img:null}, clone(t.bg));
  while (P.bg.c.length < 4) P.bg.c.push(['#ffd6e0','#c1f0e8','#d4c1ff'][P.bg.c.length - 1]);
  P.els = t.once ? t.once() : [];
  for (let k = 0; k < P.n; k++) P.els.push(...t.slide(k));
  if (t.seam) for (let i = 1; i < P.n; i++) P.els.push(...t.seam(i));
  if (t.trans) for (let i = 1; i < P.n; i++) P.els.push(transEl(t.trans, i, 100 + i * 31));
  // pieces that cross into the next slide keep their place in the pile
  if (P.els.some(e => e.z != null)) { P.els.sort((a, b) => a.z - b.z); P.els.forEach(e => { delete e.z; }); }
  P.els.filter(e => e.t === 'img' && !e.demo).forEach((e, i) => { e.demo = SAMPLES[(i + Math.max(0, TEMPLATES.indexOf(t)) * 3) % SAMPLES.length]; });   // neighbours never match, and each design opens with its own photo
  P.tpl = t.k;
}
/* ---- transitions on slide edges ---- */
function transEl(k, i, seed){ const st = TSTYLE[k]; return {id:uid(), t:'trans', shape:k, x:i * W() - st.w / 2, y:-20, w:st.w, h:H() + 40, r:0, op:1, amp:st.amp, fill:st.fill, fill2:st.fill2 || null, shadow:st.shadow, seed:seed == null ? Math.floor(Math.random() * 1e4) : seed}; }
const nearSeam = e => { if (e.free) return -1; const c = (e.x + e.w / 2) / W(), i = Math.round(c); return Math.abs(c - i) < .25 ? i : -1; };
const onSeam = e => e.t === 'trans' && !e.free;
// where two photos on slide s meet, closest to the middle; or the middle itself
function photoJoin(s, across){
  const a0 = s * W(), mid = across ? H() / 2 : a0 + W() / 2, ims = P.els.filter(e => e.t === 'img' && !e.cut && Math.abs(e.r || 0) < 1 && e.x < a0 + W() - 1 && e.x + e.w > a0 + 1); let best = mid, bd = Infinity;
  for (const a of ims) for (const b of ims) if (a !== b) {
    const gap = across ? b.y - a.y - a.h : b.x - a.x - a.w, overlap = across ? Math.min(a.x + a.w, b.x + b.w) - Math.max(a.x, b.x) : Math.min(a.y + a.h, b.y + b.h) - Math.max(a.y, b.y);
    const at = across ? b.y - gap / 2 : b.x - gap / 2, d = Math.abs(at - mid);
    if (Math.abs(gap) < 90 && overlap > 40 && d < bd && (across || (at > a0 + W() * .05 && at < a0 + W() * .95))) { best = at; bd = d; }
  }
  return best;
}
// one loose strip on the slide in view: across, down or corner to corner
function addTear(dir){
  const last = P.els.filter(e => e.t === 'trans').pop(), e = transEl(last ? last.shape : 'torn', 0), s = curSlide(), x0 = s * W(); e.free = true;
  if (last) Object.assign(e, {fill:last.fill, fill2:last.fill2, amp:last.amp, shadow:last.shadow});
  let cx = x0 + W() / 2, cy = H() / 2;
  if (dir === 'h') { e.h = W() + 40; e.r = 90; cy = photoJoin(s, true); }
  else if (dir === 'd') { e.h = Math.hypot(W(), H()) + 80; e.r = Math.round(Math.atan2(W(), H()) / deg * 10) / 10; }
  else cx = photoJoin(s, false);
  e.x = cx - e.w / 2; e.y = cy - e.h / 2; add(e);
}
function applyTrans(k){
  if (P.n < 2) { P.n = 2; extendTemplate(1); toast('Added a second slide so there is an edge to join'); }
  P.els = P.els.filter(e => !onSeam(e));
  for (let i = 1; i < P.n; i++) P.els.push(transEl(k, i));
  sel = null; commit(); fitIfNeeded(); showPanel(); dirty();
}
// keep one strip on every slide edge after slides are added or removed
function fillSeams(){
  const tr = P.els.filter(e => e.t === 'trans' && nearSeam(e) >= 0), t = P.tpl && TEMPLATES.find(x => x.k === P.tpl);
  const seen = new Set();
  P.els = P.els.filter(e => { if (e.t !== 'trans') return true; const i = nearSeam(e); if (i < 0) return true; if (i < 1 || i > P.n - 1 || seen.has(i)) return false; seen.add(i); return true; });
  const base = tr[tr.length - 1];
  if (!base && !(t && t.trans)) return;
  for (let i = 1; i < P.n; i++) if (!seen.has(i)) P.els.push(base ? Object.assign(clone(base), {id:uid(), x:i * W() - base.w / 2, y:base.y, h:base.h, seed:Math.floor(Math.random() * 1e4)}) : transEl(t.trans, i));
}
// continue the template onto a newly added slide at index `at`
function extendTemplate(at){
  for (const e of P.els) if (e.sp) e.w = TW() - e.x - (e.spm || 0);
  const t = P.tpl && TEMPLATES.find(x => x.k === P.tpl);
  if (t) {
    const fresh = t.slide(at); fresh.forEach((e, i) => { delete e.z; if (e.t === 'img' && !e.demo) e.demo = SAMPLES[(at + i * 4) % SAMPLES.length]; }); P.els.push(...fresh); pop(fresh.map(e => e.id), .8, 40);
    if (t.seam && at > 0) P.els.push(...t.seam(at));
    if (t.seam && at < P.n - 1) P.els.push(...t.seam(at + 1));
  }
  fillSeams();
  return !!t;
}
function applyTemplate(k){
  const t = findT(k); if (!t) return;
  // your own template brings its shape and slide count
  if (t.own) return previewTemplate(t, t.own.format, t.own.n, () => { const q = fromOwn(t.own); Object.assign(P.assets, q.assets); delete q.assets; Object.assign(P, q); Object.keys(P.assets).forEach(loadImg); sel = null; pop(P.els.map(e => e.id), .8, 30); commit(); fitIfNeeded(); showPanel(); dirty(); }, P.els.length > 0);
  previewTemplate(t, P.format, tplSlides(t), () => applyTemplate2(t), P.els.length > 0);
}
const tplSlides = t => t.k === 'ba' && P.n < 2 ? 2 : t.n && P.n < t.n && P.format !== 'post' ? t.n : P.n;
function applyTemplate2(t, quiet){ P.n = tplSlides(t); buildTemplate(t); sel = null; if (!quiet) pop(P.els.map(e => e.id), .8, 30); commit(); fitIfNeeded(); showPanel(); dirty(); if (!lesson.on) toast('Tap a photo to put yours in its place'); }

/* ================= Panels ================= */
const ICONS = {
  tplplus:'<path d="M4 5h7v14H4zM13 5h7v6h-7zM16.5 14v6M13.5 17h6"/>', pencil:'<path d="M4 20l1-4L16.5 4.5a1.8 1.8 0 012.6 0l.4.4a1.8 1.8 0 010 2.6L8 19z"/>',
  back:'<path d="M20 12H4M11 5l-7 7 7 7"/>',
  spark:'<path d="M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8z"/><path d="M19 16l.7 2 2 .7-2 .7-.7 2-.7-2-2-.7 2-.7z"/>',
  photo:'<rect x="3" y="5" width="18" height="14" rx="2"/><circle cx="9" cy="10" r="2"/><path d="M21 16l-5-5-8 8"/>',
  text:'<path d="M5 6V4h14v2M12 4v16M9 20h6"/>', sticker:'<path d="M20 12a8 8 0 11-8-8h8z"/><path d="M9 14s1 2 3 2 3-2 3-2M9 10h.01M15 10h.01"/>',
  shape:'<circle cx="8" cy="8" r="4"/><path d="M13 21l4-8 4 8z"/><rect x="3" y="14" width="7" height="7" rx="1"/>',
  layout:'<rect x="3" y="3" width="8" height="18" rx="1.5"/><rect x="13" y="3" width="8" height="8" rx="1.5"/><rect x="13" y="13" width="8" height="8" rx="1.5"/>',
  bg:'<path d="M12 3a9 9 0 100 18c1 0 2-.8 2-2 0-.5-.2-1-.5-1.3-.3-.4-.5-.8-.5-1.3 0-1 .9-2 2-2h2.3A4.7 4.7 0 0021 9.7C21 6 17 3 12 3z"/><circle cx="7.5" cy="11" r="1"/><circle cx="10" cy="7" r="1"/><circle cx="15" cy="7" r="1"/>',
  tpl:'<path d="M4 4h16v6H4zM4 14h7v6H4zM15 14h5v6h-5z"/>', canvas:'<rect x="2" y="6" width="6" height="12" rx="1"/><rect x="9" y="6" width="6" height="12" rx="1"/><rect x="16" y="6" width="6" height="12" rx="1"/>',
  trash:'<path d="M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3"/>', copy:'<rect x="8" y="8" width="12" height="12" rx="2"/><path d="M16 8V5a1 1 0 00-1-1H5a1 1 0 00-1 1v10a1 1 0 001 1h3"/>',
  up:'<path d="M12 19V5M5 12l7-7 7 7"/>', down:'<path d="M12 5v14M5 12l7 7 7-7"/>', lock:'<rect x="5" y="11" width="14" height="10" rx="2"/><path d="M8 11V7a4 4 0 018 0v4"/>',
  flip:'<path d="M12 3v18M8 7L3 12l5 5M16 7l5 5-5 5"/>', crop:'<path d="M6 2v14a2 2 0 002 2h14M18 22V8a2 2 0 00-2-2H2"/>', x:'<path d="M6 6l12 12M18 6L6 18"/>',
  frame:'<rect x="3" y="3" width="18" height="18" rx="2"/><rect x="7" y="7" width="10" height="8" rx="1"/>', person:'<circle cx="12" cy="8" r="4"/><path d="M4 21c0-4.5 3.5-7 8-7s8 2.5 8 7"/>',
  tearh:'<path d="M3 12l3-2 3 3 3-2 3 2 3-3 3 2"/>', tearv:'<path d="M12 3l-2 3 3 3-2 3 2 3-3 3 2 3"/>', teard:'<path d="M19 4l-3 1-1 4-4 1-1 4-4 1-1 4"/>',
  check:'<path d="M5 12.5l4.5 4.5L19 7.5"/>',
  share:'<path d="M12 15V3M8 6.500L12 3l4 3.500M8.500 10H6v11h12V10h-2.500"/>', dots:'<path d="M5 12h.01M12 12h.01M19 12h.01" stroke-width="3"/>', addsq:'<rect x="4" y="4" width="16" height="16" rx="4"/><path d="M12 8v8M8 12h8"/>',
  center:'<path d="M12 3v18M7 8h10M5 16h14"/>',
  arrange:'<rect x="3.5" y="11" width="7" height="9" rx="1"/><rect x="13.5" y="11" width="7" height="9" rx="1"/><path d="M7 7.500c1.500-4 8.500-4 10 0M17.500 3.800L17 7.600l-3.700-.9"/>',
  trans:'<path d="M3 4h6l-1.5 3 2 2.5-2 3 2 3-1.5 4.5H3z"/><path d="M21 4h-6l1.5 3-2 2.5 2 3-2 3 1.5 4.5H21z"/>',
};
// the seven tools, and the app's own pages
Object.assign(ICONS, Object.fromEntries(Object.entries({photo:'M4 5h16v14H4zM4 16l5-5 4 4 2-2 5 4M15.5 9.5h.01', frame:'M3 3h18v18H3zM7.5 7.5h9v9h-9z', layout:'M4 4h9v16H4zM13 4h7v7h-7zM13 11h7v9h-7z', text:'M5 7V5h14v2M12 5v14M9 19h6', sticker:'M12 3l2.6 5.900 6.400.6-4.800 4.300 1.400 6.300L12 16.800l-5.600 3.300 1.400-6.300L3 9.500l6.400-.6z', trans:'M4 4h6l-1.500 3 2 3-2 3 2 3-1.500 4H4zM20 4h-5.500l1.500 3-2 3 2 3-2 3 1.500 4H20z', bg:'M12 3a9 9 0 100 18c1.500 0 1.800-1 1.300-2-.7-1.500.2-3 1.700-3h2.500A3.500 3.500 0 0021 12.500C21 7 17 3 12 3zM7.500 12h.01M9.500 7.800h.01M14.500 7.800h.01', home:'M4 11l8-7 8 7v8a1 1 0 01-1 1h-4v-6h-6v6H5a1 1 0 01-1-1z', tpl:'M4 5h7v14H4zM13 5h7v6h-7zM13 13h7v6h-7z', proj:'M3 7h18v10H3zM9 7v10M15 7v10', plus:'M12 5v14M5 12h14', menu:'M4 9h16M9 15h11', go:'M5 12h14M13 6l6 6-6 6'}).map(([k, d]) => [k, `<path d="${d}"/>`])));
const ic = (k, s = 22) => `<svg class="i" viewBox="0 0 24 24" style="width:${s}px;height:${s}px">${ICONS[k]}</svg>`;
// A tool with several tabs keeps related things one tap apart. Same groups as TOOLS in EditorScreen.kt.
const TOOLS = [['Photos','photo',[['photo','Photos']]], ['Frames','frame',[['frame','Frames']]], ['Layout','layout',[['tpl','Templates'],['layout','Grids'],['canvas','Size']]], ['Text','text',[['text','Text']]], ['Stickers','sticker',[['sticker','Stickers']]], ['Edges','trans',[['trans','Edges']]], ['Backdrop','bg',[['bg','Backdrop']]]];
const toolOf = t => TOOLS.find(x => x[2].some(y => y[0] === t));
const framing = () => tab === 'frame' && (!sel || isPhoto(selEl()));   // the frames stay open while a photo is selected
function drawTools(){
  const el = $('#tools'); if (!el.children.length) el.innerHTML = '<i class="glide"></i>' + TOOLS.map(([l, i, tabs]) => `<button class="tool" data-tool="${tabs[0][0]}" aria-label="${l}" title="${l}">${ic(i)}</button>`).join('');
  const now = tab && (!sel || framing()) ? toolOf(tab)[2][0][0] : null; let on = null;
  el.querySelectorAll('.tool').forEach(b => { const y = b.dataset.tool === now; b.classList.toggle('on', y); b.setAttribute('aria-pressed', y); if (y) on = b; });
  const g = el.firstElementChild; if (!on) { g.classList.remove('up'); return; }
  const first = !g.classList.contains('up'); if (first) g.style.transition = 'none'; g.style.width = on.offsetWidth + 'px'; g.style.height = on.offsetHeight + 'px'; g.style.transform = `translate(${on.offsetLeft}px,${on.offsetTop}px)`; if (first) { void g.offsetWidth; g.style.transition = ''; if (!still) g.animate([{scale:.4, opacity:0}, {scale:1, opacity:1}], {duration:SP.ms, easing:SP.ease}); } g.classList.add('up');
}
const head = (extra = '') => { const t = toolOf(tab); return `<div class="ph">${t[2].length < 2 ? `<h3>${t[0]}</h3>` : `<div class="ptabs" role="tablist">${t[2].map(([k, l]) => `<button role="tab" aria-selected="${k === tab}" data-ptab="${k}">${l}</button>`).join('')}</div>`}${extra}</div>`; };
$('#tools').addEventListener('click', ev => {
  const b = ev.target.closest('[data-tool]'); if (!b) return; const k = b.dataset.tool, shown = tab && (!sel || framing()) && toolOf(tab) === toolOf(k);
  cropMode = false; if (k !== 'frame' || shown) sel = null;
  if (shown && mobile()) { if (sheet === 'min') sheet = 'half'; else tab = null; } else { tab = k; sheet = 'half'; }
  // frames are tried on a photo: the one in view, unless another is selected
  if (tab === 'frame' && !isPhoto(selEl())) { const s = toScene({x:stage.clientWidth / 2, y:stage.clientHeight / 2}), far = e => Math.hypot(e.x + e.w / 2 - s.x, e.y + e.h / 2 - s.y) + (e.src ? 0 : 1e6), l = P.els.filter(e => isPhoto(e) && !e.lock).sort((a, b) => far(a) - far(b)); sel = l.length ? l[0].id : null; }
  showPanel(); dirty();
});

const slider = (k, label, v, min, max, step = 1, scope = '') => `<label class="sl"><span>${label}</span><input type="range" data-k="${k}" data-scope="${scope}" min="${min}" max="${max}" step="${step}" value="${v}"><output>${Math.round(v * (step < 1 ? 100 : 1))}</output></label>`;
const swatches = (k, cur, scope = '', allowNone = false) => `<div class="sw">${allowNone ? `<button data-set="${k}" data-v="" data-scope="${scope}" aria-label="None" style="background:repeating-linear-gradient(45deg,#fff 0 4px,#e44 4px 6px)" class="${!cur ? 'on' : ''}"></button>` : ''}${SWATCH.map(c => `<button data-set="${k}" data-v="${c}" data-scope="${scope}" aria-label="${c}" style="background:${c}" class="${cur === c ? 'on' : ''}"></button>`).join('')}<input type="color" data-k="${k}" data-scope="${scope}" value="${/^#[0-9a-f]{6}$/i.test(cur || '') ? cur : '#ffffff'}" aria-label="Custom color"></div>`;
const seg = (k, cur, opts, scope = '') => `<div class="seg">${opts.map(([v, l]) => `<button data-set="${k}" data-v="${v}" data-scope="${scope}" class="${String(cur) === String(v) ? 'on' : ''}">${l}</button>`).join('')}</div>`;

let panelKey = '', shutT = 0;
function showPanel(){
  const el = $('#panel'), e = selEl(), fr = framing(), html = e && !fr ? editPanel(e) : tab ? PANELS[tab]() : ''; clearTimeout(shutT); drawTools();
  if (!html) { panelKey = ''; el.inert = true; applySheet(); const wipe = () => { if (el.inert) el.innerHTML = ''; }; still || !mobile() ? wipe() : shutT = setTimeout(wipe, SP.ms); return; }
  // rows keep their place when the panel is drawn again
  const at = {}; el.querySelectorAll('[data-keep]').forEach(x => { at[x.dataset.keep] = x.scrollLeft; });
  el.inert = false; el.innerHTML = `<div class="pin"><button class="grab" aria-label="${sheet === 'min' ? 'Expand panel' : 'Minimize panel'}"></button>${html}</div>`;
  el.querySelectorAll('[data-keep]').forEach(x => { if (at[x.dataset.keep]) x.scrollLeft = at[x.dataset.keep]; });
  if (e && !fr && e.t === 'text') { const t = $('#tText'); if (t) t.value = e.text; }
  applySheet(); const key = e && !fr ? 'el' + e.id : tab; if (key !== panelKey) { panelKey = key; el.scrollTop = 0; enter(el, 20); if (fr) { const on = el.querySelector('.frb[aria-pressed=true]'), box = on && on.parentElement; if (box) box.scrollLeft = on.offsetLeft - box.clientWidth / 2 + on.offsetWidth / 2; } }
}
function syncPanelLive(){ const e = selEl(); if (!e) return; const r = $('#panel input[data-k="r"]'); if (r) { r.value = Math.round(e.r || 0); r.nextElementSibling.textContent = Math.round(e.r || 0); } }

const transCache = {};
function transThumb(k){
  if (transCache[k]) return transCache[k];
  const c = document.createElement('canvas'); c.width = 160; c.height = 100; const x = c.getContext('2d');
  ['volcano', 'salt'].forEach((n, i) => { const im = simgs[n]; if (!im.naturalWidth) return; const w = im.naturalHeight * .8; x.drawImage(im, (im.naturalWidth - w) / 2, 0, w, im.naturalHeight, i * 80, 0, 80, 100); });
  const s = .14, st = TSTYLE[k]; x.scale(s, s); x.translate(80 / s, 50 / s);
  drawTrans(x, {shape:k, w:st.w * 1.4, h:100 / s + 40, amp:st.amp * 1.3, fill:st.fill, fill2:st.fill2, shadow:st.shadow, seed:7});
  return transCache[k] = c.toDataURL('image/png');
}
const frameOpts = e => framed(e) ? (e.frame === 'polaroid' ? '' : slider('ft', 'Frame width', e.ft || 1, .4, 2.2, .01)) + `<div class="lbl">Frame color</div>${swatches('fc', e.fc || FRAME_C[e.frame])}` : '';
const PANELS = {
  trans:() => { const tr = P.els.filter(onSeam), cur = tr.length ? tr[0].shape : null; return `${head()}
    <p class="note">Tap a style to join your slides with it. Tap a strip on the canvas to change it.</p>
    <div class="grid" style="grid-template-columns:repeat(auto-fill,minmax(96px,1fr))">${TRANS.map(([k, l]) => `<button class="card${cur === k ? ' on' : ''}" data-trans="${k}" data-in><img alt="" src="${transThumb(k)}" class="tthm">${l}</button>`).join('')}</div>
    ${tr.length ? `<div class="row"><button class="btn s" data-act="retear">Tear again</button><button class="btn s" data-act="transoff">Remove transitions</button></div>` : ''}
    <div class="lbl">One tear, anywhere</div><p class="note">Adds one strip to slide ${curSlide() + 1}. Drag, turn or stretch it.</p>
    <div class="row">${[['h','Across'],['v','Down'],['d','Diagonal']].map(([k, l]) => `<button class="btn s" data-tear="${k}">${ic('tear' + k, 18)} ${l}</button>`).join('')}</div>
    <div class="lbl">Photo edges</div><p class="note">Cuts the edges of every photo. To do just one, select it first.</p>
    <div class="chips">${EDGES.map(([k, l]) => `<button class="chip" data-alledge="${k}">${l}</button>`).join('')}</div>`; },
  photo:() => { const ph = trayPhotos(), unused = ph.filter(id => !uses(id)).length, fill = toFill().n;
    return `${head()}
    <div class="row"><button class="btn${toFill().n ? '' : ' p'}" data-act="pick">Add photos</button><button class="btn" data-act="pano">Panorama</button></div>
    ${bucket.length ? `<div class="lbl brow">${photosN(bucket.length)} in your bucket<button class="btn s" data-act="bucketall">Add all</button></div><div class="tray" data-keep="bucket">${bucket.map((b, i) => `<button class="bthumb sm" data-buse="${b.id}" aria-label="Add bucket photo ${i + 1} to this project"><img alt="" src="${b.url}"></button>`).join('')}</div>` : ''}
    ${!ph.length ? `<p class="note">Add all the photos you want to post. They wait here until you place them.</p>` :
    `<div class="lbl">${photosN(ph.length)} in this project</div><div class="tray" data-keep="tray">${ph.map(id => { const u = uses(id); return `<button class="tthumb" data-in data-tray="${id}" aria-label="Photo, ${u ? 'used' : 'not used yet'}. Drag onto the canvas"><img alt="" draggable="false" src="${P.assets[id]}">${u ? `<span class="used">${u > 1 ? u : '✓'}</span>` : ''}</button>`; }).join('')}</div>
    <p class="note">Tap a photo to place it, or drag it exactly where you want it.</p>
    ${unused ? `<div class="row">${fill ? `<button class="btn s" data-act="fillempty">Fill ${fill} empty ${fill === 1 ? 'frame' : 'frames'}</button>` : ''}<button class="btn s" data-act="clearunused">Clear unused</button></div>` : ''}`}`; },
  frame:() => { const e = isPhoto(selEl()) ? selEl() : null, cf = e && frameOf(e), im = tryPhoto(); return `${head('<button class="btn s" data-act="newframe">Empty frame</button>')}
    <div class="chips">${FGROUPS.map(g => `<button class="chip" data-fgroup="${g}">${g}</button>`).join('')}</div>
    <div class="fstrip" data-keep="frames">${FRAMES.map(([k, l]) => frameCard(k, l, k === cf, im)).join('')}</div>${e ? '' : '<p class="note">Tap a photo on the canvas first, then try frames on it.</p>'}${e ? frameOpts(e) : ''}`; },
  text:() => `${head()}<div class="grid" style="grid-template-columns:repeat(auto-fill,minmax(140px,1fr))">${Object.entries(TEXT_PRESETS).map(([k, t]) =>
    `<button class="card txt" data-text="${k}" data-in style="font-family:'${t.p.font}';font-size:${clamp(t.p.fs / 4.5, 16, 27)}px;${t.p.it ? 'font-style:italic;' : ''}${t.p.bold === false ? '' : 'font-weight:700;'}${t.p.hollow ? '-webkit-text-stroke:1px var(--ink);color:transparent;' : ''}">${esc(t.label)}</button>`).join('')}</div>`,
  sticker:() => `${head()}<div class="lbl">Doodles</div><div class="grid sm">${DOODLES.map(([k, l]) => `<button class="card" data-shape="${k}" aria-label="${l}" title="${l}"><svg viewBox="-30 -30 60 60" style="height:34px">${shapeSvg(k)}</svg></button>`).join('')}</div>` +
    Object.entries(EMOJI).map(([k, v]) => `<div class="lbl">${k}</div><div class="grid sm">${v.split(' ').map(x => `<button class="emo" data-emoji="${x}">${x}</button>`).join('')}</div>`).join(''),
  layout:() => `${head()}
    ${P.n > 1 ? `<div class="lbl">Across all ${P.n} slides</div><div class="grid" style="grid-template-columns:repeat(auto-fill,minmax(130px,1fr))">${Object.keys(LS).map(k => `<button class="card" data-lay="all:${k}" data-in>${layoutSvg(LS[k](P.n), P.n)}${LSN[k]}</button>`).join('')}</div>` : ''}
    <div class="lbl">On slide ${curSlide() + 1} only</div><div class="grid">${Object.keys(L1).map(k => `<button class="card" data-lay="one:${k}" data-in>${layoutSvg(L1[k], 1)}${L1N[k]}</button>`).join('')}</div>
    <div class="lbl">Spacing</div>${slider('gap', 'Gap', lay.gap, 0, 80, 2, 'lay')}${slider('margin', 'Margin', lay.margin, 0, 140, 2, 'lay')}${slider('rad', 'Corners', lay.rad, 0, 120, 2, 'lay')}
    <label class="row note"><input type="checkbox" data-k="clear" data-scope="lay" ${lay.clear ? 'checked' : ''}> Replace existing photo frames</label>`,
  bg:() => { const b = P.bg; return `${head('<button class="btn s" data-act="shuffle">Shuffle colors</button>')}
    <div class="chips">${[['solid','Solid'],['linear','Gradient'],['aurora','Aurora']].map(([k, l]) => `<button class="chip${b.type === k ? ' on' : ''}" data-set="type" data-v="${k}" data-scope="bg">${l}</button>`).join('')}<button class="chip${b.img ? ' on' : ''}" data-act="bgimg">${b.img ? 'Change photo' : 'Photo'}</button>${b.img ? `<button class="chip" data-act="bgimgx">Remove photo</button>` : ''}</div>
    <div class="lbl">${b.type === 'solid' ? 'Color' : 'Base color'}</div>${swatches('c0', b.c[0], 'bg')}
    ${b.type !== 'solid' ? `<div class="lbl">Blend colors</div><div class="row">${[1, 2, 3].map(i => `<input type="color" data-k="c${i}" data-scope="bg" value="${b.c[i]}" aria-label="Color ${i + 1}" style="width:44px;height:44px;border:0;background:none">`).join('')}</div>` : ''}
    ${b.type === 'linear' ? slider('angle', 'Angle', b.angle, 0, 360, 5, 'bg') + `<div class="row">${seg('stops', b.stops || 3, [[2,'2 colors'],[3,'3 colors'],[4,'4 colors']], 'bg')}</div>` : ''}
    ${b.type === 'aurora' ? `<button class="btn s" data-act="reseed">New blend</button>` : ''}
    <div class="lbl">Palettes</div><div class="grid sm">${PALETTES.map((p, i) => `<button class="card" data-pal="${i}" aria-label="Palette ${i + 1}" style="height:44px;background:linear-gradient(90deg,${p.join(',')})"></button>`).join('')}</div>
    <div class="lbl">Texture</div><div class="chips">${[['none','None'],['grain','Film grain'],['dots','Dots'],['grid','Grid'],['lines','Lines'],['stripes','Stripes']].map(([k, l]) => `<button class="chip${b.pat === k ? ' on' : ''}" data-set="pat" data-v="${k}" data-scope="bg">${l}</button>`).join('')}</div>
    ${b.pat !== 'none' ? slider('po', 'Strength', b.po, .02, .6, .01, 'bg') + (b.pat !== 'grain' ? swatches('pc', b.pc, 'bg') : '') : ''}`; },
  tpl:() => `${head()}<div class="chips one" style="margin-bottom:10px">${CATS.map(([k, l]) => `<button class="chip${tcat === k ? ' on' : ''}" data-tcat="${k}">${l}</button>`).join('')}</div>${P.own ? '' : `<button class="btn s savet" data-act="savetpl">${ic('tplplus', 20)}Save this design as a template</button>`}${tcat === 'yours' && !mine.length ? `<div class="note">${NOMINE}</div>` : ''}<div class="tgrid">${[...mine, ...TEMPLATES].filter(t => tcat === 'all' || t.cat === tcat).map(t => `<button class="tpl" data-tpl="${t.k}" data-in><img alt="" src="${tplThumb(t)}"><b>${esc(t.name)}</b><small>${esc(t.sub)}</small></button>`).join('')}</div><p class="note">Templates use your current size and slide count. Add a slide later and the design continues onto it.</p>`,
  canvas:() => `${head()}
    <div class="lbl">Shape</div><div class="chips">${Object.entries(FORMATS).filter(([k]) => k !== 'post').map(([k, f]) => `<button class="chip${P.format === k ? ' on' : ''}" data-fmt="${k}">${shapeName(k)} ${f.sub.split(' ')[0]}</button>`).join('')}</div>
    <div class="lbl">Slides</div><div class="row"><div class="step"><button data-act="nminus" aria-label="Fewer slides">−</button><b>${P.n}</b><button data-act="nplus" aria-label="More slides">+</button></div>
    <button class="btn s" data-act="ins">Insert after slide ${curSlide() + 1}</button>${P.n > 1 ? `<button class="btn s" data-act="rem">Delete slide ${curSlide() + 1}</button><button class="btn s" data-act="arrange">${ic('arrange', 18)} Rearrange</button>` : ''}</div>
    <p class="note">Instagram allows up to 20 slides in one carousel. Each slide exports at ${W()} × ${H()} px.</p>`,
};
function shapeSvg(k){ const c = document.createElement('canvas'); return ({sparkle:'<path d="M0-26Q0 0 26 0Q0 0 0 26Q0 0-26 0Q0 0 0-26z" fill="currentColor"/>', star:'<path d="M0-26L7-8 26-8 11 4 16 24 0 12-16 24-11 4-26-8-7-8z" fill="#ffd23f"/>', heart:'<path d="M0-12C0-26-26-26-26-6-26 8 0 22 0 26 0 22 26 8 26-6 26-26 0-26 0-12z" fill="#ff5a4e"/>', tape:'<path d="M-28-9H28L24-3 28 3 24 9H-28L-24 3-28-3z" fill="#f4e9d8" opacity=".9"/>', arrow:'<path d="M-26-5H8V-16L26 0 8 16V5H-26z" fill="currentColor"/>', blob:'<path d="M-20-12Q-10-28 10-22T24 4 4 24-22 14-20-12z" fill="#8e6cff"/>', circle:'<circle r="24" fill="#4cd6a1"/>', rect:'<rect x="-22" y="-22" width="44" height="44" rx="8" fill="#3a86ff"/>', line:'<rect x="-26" y="-3" width="52" height="6" rx="3" fill="currentColor"/>', hex:'<path d="M24 0L12 21H-12L-24 0-12-21H12z" fill="#ff8fc7"/>'})[k]; }
/* ---- the person's own templates: projects marked own. Photos marked keep, such as a logo, come along; the others become empty frames ---- */
let mine = [];
const CATS = [TCATS[0], ['yours', 'Yours'], ...TCATS.slice(1)];
const ownT = p => ({k:'my:' + p.id, cat:'yours', name:p.name, sub:'Your template', bg:p.bg, n:p.n, own:p}), findT = k => k.startsWith('my:') ? mine.find(t => t.k === k) : TEMPLATES.find(t => t.k === k);
async function loadMine(all){ mine = (all || await dbAll() || []).filter(p => p.own).sort((a, b) => b.updated - a.updated).map(ownT); return mine; }
const usedAssets = q => new Set([...q.els.flatMap(srcs), q.bg.img].filter(Boolean));
const onlyUsed = q => { const u = usedAssets(q); return Object.fromEntries(Object.entries(q.assets).filter(([k]) => u.has(k))); };
const picOf = e => (e = inner(e)).t === 'img' && e.src ? e : null;   // the picture in an element, also when only a part of it shows
function fromOwn(p){
  const q = clone({format:p.format, n:p.n, bg:p.bg, els:p.els, tpl:p.tpl || null, assets:p.assets}); let i = 0;
  q.els = q.els.map(e => e.part && picOf(e) && !e.keep ? Object.assign(frame(e.x, e.y, e.w, e.h, {r:e.r, src:photoOf(e)}), {id:e.id}) : e);   // a part of a photo leaves an ordinary frame
  for (const e of q.els) { if (e.t === 'img' && e.src && !e.keep) { if (e.cut) uncut(e); e.src = null; Object.assign(e, {cz:1, cx:0, cy:0}); e.demo = e.demo || SAMPLES[i++ % SAMPLES.length]; delete e.loose; delete e.was; } delete e.keep; }
  q.assets = onlyUsed(q); return q;
}
// Draws a saved project on its own, whichever project is open.
async function drawOwn(p, h){
  const has = fn => { const o = P; P = p; try { return fn(); } finally { P = o; } };
  await samplesReady; await Promise.all(has(() => [...usedAssets(p)].map(loadImg)));
  await Promise.race([Promise.all(p.els.map(inner).filter(e => e.t === 'text').map(e => document.fonts.load(textFont(e), 'a').catch(() => {}))), new Promise(r => setTimeout(r, 2500))]);
  return has(() => { const s = Math.min(h / H(), 6000 / TW()), c = document.createElement('canvas'); c.width = Math.round(TW() * s); c.height = Math.round(H() * s); const x = c.getContext('2d'); x.scale(s, s); drawScene(x, {ph:'sample'}); return c; });
}
/* The sheet that turns a project into a template, or finishes one being made. */
function saveTpl(p, done){
  const photos = [...new Map(p.els.filter(e => picOf(e) && p.assets[picOf(e).src]).map(e => [photoOf(e), Object.assign({}, picOf(e), {keep:e.keep})])).values()];
  const on = new Set(photos.filter(e => e.keep != null ? e.keep : !e.cut && p.assets[e.src].startsWith('data:image/png')).map(photoOf));   // see-through pictures are usually logos
  const m = modal(`<form class="sheet"><h3>${p.own ? 'Save template' : 'Save as template'}</h3><p class="note">It keeps your colors, fonts, text and layout. Find it under Templates, in Yours.</p><label class="lbl" for="tname">Name</label><input class="field" id="tname" maxlength="40" autocomplete="off" enterkeyhint="done" value="${esc(p.name)}">
    ${photos.length ? `<div class="lbl">Pictures that stay</div><p class="note">Tap the ones every post should have, like your logo. The others become empty frames to fill.</p><div class="tray keep">${photos.map(e => { const id = photoOf(e); return `<button type="button" class="tthumb${on.has(id) ? ' on' : ''}" data-keepp="${id}" aria-pressed="${on.has(id)}" aria-label="Picture"><img alt="" src="${p.assets[e.src]}"><i>${ic('check', 16)}</i></button>`; }).join('')}</div>` : ''}
    <div class="row two"><button type="button" class="btn" data-x="no">Cancel</button><button class="btn p">Save template</button></div></form>`), f = m.firstElementChild;
  m.onclick = ev => { const b = ev.target.closest('[data-keepp]'); if (ev.target === m || ev.target.closest('[data-x]')) return closeModal(); if (!b) return; const id = b.dataset.keepp, v = !on.has(id); v ? on.add(id) : on.delete(id); b.classList.toggle('on', v); b.setAttribute('aria-pressed', v); };
  f.onsubmit = async ev => { ev.preventDefault(); const go = f.querySelector('.btn.p'); go.disabled = true;
    const q = clone(p); q.name = $('#tname').value.trim() || p.name; q.own = true; q.tray = []; q.updated = Date.now(); if (!p.own) { q.id = uid(); q.created = q.updated; }
    for (const e of q.els) if (e.t === 'img' || e.part) { if (picOf(e)) e.keep = on.has(photoOf(e)); else delete e.keep; }
    q.assets = onlyUsed(q); try { q.thumb = (await drawOwn(q, 480)).toDataURL('image/jpeg', .8); q.wide = true; } catch (e) {}
    if (await dbPut(q) == null) { go.disabled = false; return toast('There is no room to save this template'); }
    await loadMine(); closeModal(); done(q); };
}
function newTemplate(){
  const m = modal(`<div class="sheet"><h3 class="xl">New template</h3><p class="note">Set your colors, fonts and logo once, then start every post from it.</p><div class="starts" id="starts" role="radiogroup" aria-label="Slide shape"></div><div class="row two"><button class="btn" data-x="no">Cancel</button><button class="btn p" data-x="go">Start designing</button></div><p class="note mid">Already have a design? Open your projects and save one as a template.</p></div>`); drawShapes();
  m.onclick = ev => { const b = ev.target.closest('button'), d = b && b.dataset; if (ev.target === m) return closeModal(); if (!b) return;
    if (d.shape) { shape = d.shape; drawShapes(); $(`#starts [data-shape="${shape}"]`).focus({preventScroll:true}); }
    if (d.x) closeModal(); if (d.x === 'go') { const p = newProject(shape); p.own = p.fresh = true; p.name = 'My template'; openProject(p, true); } };
}
const finish = () => { if (!P.own) return openExport(); select(null); saveTpl(P, q => { P.fresh = false; P = null; wallCat = 'yours'; page = 'templates'; showPage(); showHome(); toast(`${q.name} is ready to use`); }); };
function showPage(){ PAGES.forEach(([k]) => { pageEl(k).hidden = k !== page; }); $('#wall').innerHTML = ''; drawCats(); drawWall(); }
const drawCats = () => { $('#cats').innerHTML = CATS.map(([k, l]) => `<button class="chip${k === wallCat ? ' on' : ''}" data-hcat="${k}">${l}</button>`).join(''); };
const NOMINE = '<p>Nothing here yet. Save your own colors, fonts and logo as a template, then start every post from it.</p>';
const tplCache = {}; let tcat = 'all';
function tplThumb(t){
  if (t.own) return cover(t.own);
  const key = t.k + P.format + P.n; if (tplCache[key]) return tplCache[key];
  const save = {bg:clone(P.bg), els:P.els, n:P.n, lay:clone(lay), tpl:P.tpl}; P.els = []; if (P.n < 2) P.n = 2; if (t.n) P.n = Math.max(P.n, t.n);
  buildTemplate(t); 
  const s = 240 / H(), c = document.createElement('canvas'); c.width = Math.round(Math.min(TW(), W() * 2) * s); c.height = 240;
  const x = c.getContext('2d'); x.scale(s, s); drawScene(x, {ph:'sample'});
  P.bg = save.bg; P.els = save.els; P.n = save.n; lay = save.lay; P.tpl = save.tpl;
  return tplCache[key] = c.toDataURL('image/jpeg', .7);
}

function editPanel(e){
  const top = `<div class="ph"><h3>${{img:e.cut ? 'Cutout' : e.src ? 'Photo' : 'Frame', text:'Text', sticker:'Sticker', shape:'Shape', trans:e.free ? 'Tear' : 'Edge', part:'Cut part'}[e.t]}</h3><div class="row" style="margin:0;gap:2px">
    <button class="ib" data-act="layer:1" aria-label="Bring forward" title="Bring forward">${ic('up', 20)}</button><button class="ib" data-act="layer:-1" aria-label="Send backward" title="Send backward">${ic('down', 20)}</button>
    <button class="ib" data-act="dup" aria-label="Duplicate" title="Duplicate">${ic('copy', 20)}</button><button class="ib" data-act="lock" aria-label="${e.lock ? 'Unlock' : 'Lock'}" title="${e.lock ? 'Unlock' : 'Lock'}" aria-pressed="${!!e.lock}">${ic('lock', 20)}</button>
    <button class="ib" data-act="del" aria-label="${inFrame(e) ? 'Take photo out' : 'Delete'}" title="${inFrame(e) ? 'Take photo out' : 'Delete'}">${ic('trash', 20)}</button><button class="ib" data-act="desel" aria-label="Done" title="Done">${ic('check', 20)}</button></div></div>`;
  const common = slider('op', 'Opacity', e.op == null ? 1 : e.op, .05, 1, .01) + slider('r', 'Rotate', Math.round(e.r || 0), -180, 180, 1);
  if (e.t === 'part') return top + `<p class="note">This was cut where two slides were moved apart. Make it whole to change what is in it.</p>
    <div class="row"><button class="btn s p" data-act="whole">Make it whole</button><button class="btn s" data-act="flip">${ic('flip', 18)} Flip</button></div>${common}`;
  if (e.t === 'img' && e.cut) return top + `<div class="row">${e.cut.pop ? '' : `<button class="btn s p" data-act="uncut">Bring background back</button>`}<button class="btn s" data-act="flip">${ic('flip', 18)} Flip</button></div>
    ${slider('bw', 'Outline', Math.round(e.bw || 0), 0, 60, 1)}${e.bw ? swatches('bc', e.bc) : ''}
    <label class="row note"><input type="checkbox" data-k="shadow" ${e.shadow ? 'checked' : ''}> Drop shadow</label>
    <div class="lbl">Filters</div><div class="chips">${Object.keys(FILTERS).map(k => `<button class="chip${(e.fp || 'none') === k ? ' on' : ''}" data-set="fp" data-v="${k}">${k[0].toUpperCase() + k.slice(1)}</button>`).join('')}</div>${common}`;
  if (e.t === 'img') {
    const cf = frameOf(e);
    return top + `<div class="row"><button class="btn s p" data-act="replace">${e.src ? 'Replace photo' : 'Choose photo'}</button>${e.src ? `<button class="btn s${cropMode ? ' on' : ''}" data-act="crop">${ic('crop', 18)} ${cropMode ? 'Done' : 'Zoom and move'}</button><button class="btn s" data-act="flip">${ic('flip', 18)} Flip</button>` : ''}<button class="btn s" data-act="fill">Fill slide</button><button class="btn s" data-act="toframes">${ic('frame', 18)} Frames</button></div>
    ${e.src ? slider('cz', 'Photo zoom', e.cz || 1, 1, 6, .01) : ''}
    ${e.src ? `<div class="lbl">Cut out the person</div><div class="row"><button class="btn s" data-act="cutout" ${cutting ? 'disabled' : ''}>${ic('person', 18)} ${cutting ? 'Cutting out…' : 'Remove background'}</button><button class="btn s" data-act="popout" ${cutting ? 'disabled' : ''}>Lift to the front</button></div>
    <p class="note">Lift to the front keeps the photo and puts the person on top, over tears and cuts.</p>` : ''}
    ${trayPhotos().length ? `<div class="lbl">Your photos</div><div class="tray" data-keep="tray">${trayPhotos().map(id => `<button class="tthumb" data-tray="${id}" aria-label="Photo. Tap to put it in this frame"><img alt="" draggable="false" src="${P.assets[id]}">${uses(id) ? `<span class="used">${uses(id) > 1 ? uses(id) : '✓'}</span>` : ''}</button>`).join('')}</div><p class="note">Tap one to put it in this frame, or drag it onto any frame.</p>` : ''}
    ${e.src ? `<div class="lbl">Filters</div><div class="chips">${Object.keys(FILTERS).map(k => `<button class="chip${(e.fp || 'none') === k ? ' on' : ''}" data-set="fp" data-v="${k}">${k[0].toUpperCase() + k.slice(1)}</button>`).join('')}</div>
    <details><summary class="lbl" style="cursor:pointer">Fine-tune</summary>${ADJ.map(([k, l]) => slider('fx.' + k, l, (e.fx || {})[k] || 0, k === 'vi' || k === 'gr' || k === 'fa' ? 0 : -100, 100, 1)).join('')}<button class="btn s" data-act="fxreset">Reset</button></details>` : ''}
    ${frameOpts(e)}
    <div class="lbl">Shape</div><div class="chips">${MASKS.map(([k, l]) => `<button class="chip${e.mask === k && !framed(e) ? ' on' : ''}" data-set="mask" data-v="${k}">${l}</button>`).join('')}</div>
    ${e.mask === 'rect' && !framed(e) ? `<div class="lbl">Edges</div><div class="chips">${EDGES.map(([k, l]) => `<button class="chip${(e.edge || 'none') === k ? ' on' : ''}" data-set="edge" data-v="${k}">${l}</button>`).join('')}</div>
      ${e.edge && e.edge !== 'none' ? `<div class="row">${seg('es', e.es || 'tblr', [['tblr','All sides'],['lr','Left, right'],['tb','Top, bottom']])}<button class="btn s" data-act="reblob">Cut again</button></div>${slider('ea', 'Depth', e.ea || 24, 4, 80, 1)}` : slider('rad', 'Corners', e.rad || 0, 0, Math.round(Math.min(e.w, e.h) / 2), 1)}` : ''}
    ${framed(e) ? '' : slider('bw', 'Border', e.bw || 0, 0, 60, 1) + (e.bw ? swatches('bc', e.bc) : '')}
    <label class="row note"><input type="checkbox" data-k="shadow" ${e.shadow ? 'checked' : ''}> Drop shadow</label>${common}`;
  }
  if (e.t === 'text') return top + `<textarea class="tx" id="tText" data-k="text" aria-label="Text"></textarea>
    <div class="lbl">Font</div><div class="chips">${FONTS.map(([f]) => `<button class="font${e.font === f ? ' on' : ''}" data-set="font" data-v="${f}" style="font-family:'${f}'">${f.split(' ')[0]}</button>`).join('')}</div>
    <div class="row">${seg('al', e.al, [['left','Left'],['center','Center'],['right','Right']])}${seg('bold', e.bold ? 1 : 0, [[1,'<b>B</b>']])}${seg('it', e.it ? 1 : 0, [[1,'<i>I</i>']])}${seg('up', e.up ? 1 : 0, [[1,'AA']])}</div>
    ${slider('fs', 'Size', Math.round(e.fs), 12, 600, 1)}<div class="lbl">Color</div>${swatches('color', e.color)}
    <div class="lbl">Highlight</div><div class="row">${seg('bgm', e.bgm || 'none', [['none','None'],['line','Per line'],['block','Box']])}</div>${e.bgm && e.bgm !== 'none' ? swatches('bg', e.bg || '#ffd23f') : ''}
    <div class="lbl">Effect</div><div class="row">${seg('sh', e.sh || 'none', [['none','None'],['soft','Shadow'],['hard','Offset'],['glow','Glow']])}</div>
    ${slider('sw', 'Outline', e.sw || 0, 0, 20, .5)}${e.sw || e.sh === 'hard' ? `<div class="lbl">Outline / offset color</div>` + swatches('sc', e.sc || '#000000') : ''}
    ${e.sw ? `<label class="row note"><input type="checkbox" data-k="hollow" ${e.hollow ? 'checked' : ''}> Outline only</label>` : ''}
    ${slider('ls', 'Spacing', e.ls || 0, -10, 60, 1)}${slider('lh', 'Line height', e.lh || 1.15, .7, 2.2, .01)}${common}`;
  if (e.t === 'trans') return top + `<div class="lbl">Style</div><div class="chips">${TRANS.map(([k, l]) => `<button class="chip${e.shape === k ? ' on' : ''}" data-set="shape" data-v="${k}">${l}</button>`).join('')}</div>
    <div class="lbl">${e.shape === 'brush' ? 'Paint' : 'Paper'} color</div>${swatches('fill', e.fill)}
    ${e.shape === 'ripped' ? `<div class="lbl">Under layer</div>${swatches('fill2', e.fill2 || '#d9c3a5')}` : ''}
    ${slider('amp', 'Roughness', e.amp == null ? 30 : e.amp, 4, 90, 1)}
    <div class="row"><label class="note"><input type="checkbox" data-k="shadow" ${e.shadow ? 'checked' : ''}> Shadow</label><button class="btn s" data-act="reblob">Tear again</button>${e.free ? '' : '<button class="btn s" data-act="transall">Use on every edge</button>'}</div>${common}`;
  if (e.t === 'sticker') return top + `<div class="row"><button class="btn s" data-act="flip">${ic('flip', 18)} Flip</button></div><label class="row note"><input type="checkbox" data-k="shadow" ${e.shadow ? 'checked' : ''}> Drop shadow</label>${common}<div class="lbl">Swap emoji</div><div class="grid sm">${EMOJI.Fun.split(' ').concat(EMOJI.Love.split(' ').slice(0, 8)).map(x => `<button class="emo" data-swap="${x}">${x}</button>`).join('')}</div>`;
  return top + `<div class="lbl">Shape</div><div class="chips">${DOODLES.map(([k, l]) => `<button class="chip${e.shape === k ? ' on' : ''}" data-set="shape" data-v="${k}">${l}</button>`).join('')}</div>
    <div class="lbl">Fill</div>${swatches('fill', e.fill, '', true)}<div class="lbl">Gradient to</div>${swatches('fill2', e.fill2, '', true)}
    ${e.shape === 'rect' ? slider('rad', 'Corners', e.rad || 0, 0, Math.round(Math.min(e.w, e.h) / 2), 1) : ''}
    ${slider('sw', 'Outline', e.sw || 0, 0, 40, 1)}${e.sw ? swatches('sc', e.sc) : ''}
    <div class="row"><label class="note"><input type="checkbox" data-k="shadow" ${e.shadow ? 'checked' : ''}> Drop shadow</label><button class="btn s" data-act="flip">${ic('flip', 18)} Flip</button>${e.shape === 'blob' ? '<button class="btn s" data-act="reblob">New shape</button>' : ''}</div>${common}`;
}

/* ---- draggable bottom sheet (phones) ---- */
let sheet = 'half';
const SHEET = {min:66, half:.42, full:.78};
const mobile = () => window.innerWidth < 900;
function sheetPx(k){ const ih = window.innerHeight; return k === 'min' ? SHEET.min : Math.round(Math.min(ih * SHEET[k], ih - 270)); }
// The panel is as tall as what is in it, up to the size of the sheet, and springs between heights.
function applySheet(){ const el = $('#panel'), pin = el.firstElementChild; el.classList.toggle('min', mobile() && sheet === 'min'); el.style.height = !mobile() ? '' : el.inert || !pin ? '0px' : Math.min(sheetPx(sheet), pin.offsetHeight) + 'px'; if (sheet === 'min') el.scrollTop = 0; }
function setSheet(k){ if (!mobile() || sheet === k) return; sheet = k; const el = $('#panel'); applySheet(); const g = el.querySelector('.grab'); g && g.setAttribute('aria-label', k === 'min' ? 'Expand panel' : 'Minimize panel'); }
let sd = null;
panelEl().addEventListener('pointerdown', ev => {
  if (!mobile() || !ev.target.closest('.grab, .ph') || (ev.target.closest('button') && !ev.target.closest('.grab'))) return;
  const el = panelEl(); sd = {y:ev.clientY, h:el.getBoundingClientRect().height, moved:false, id:ev.pointerId, grab:!!ev.target.closest('.grab')}; el.classList.add('drag'); el.setPointerCapture(ev.pointerId);
});
panelEl().addEventListener('pointermove', ev => {
  if (!sd || ev.pointerId !== sd.id) return; const dy = ev.clientY - sd.y; if (Math.abs(dy) > 6) sd.moved = true; if (!sd.moved) return;
  const el = panelEl(), h = clamp(sd.h - dy, SHEET.min, sheetPx('full')); el.style.height = h + 'px'; el.classList.toggle('min', h < 100);
});
const sheetUp = ev => {
  if (!sd || ev.pointerId !== sd.id) return; const d = sd; sd = null; panelEl().classList.remove('drag');
  if (!d.moved) { if (d.grab || sheet === 'min') setSheet(sheet === 'min' ? 'half' : 'min'); return; }
  const h = panelEl().getBoundingClientRect().height, v = ev.clientY - d.y;
  sheet = 'x'; setSheet(h < sheetPx('half') * .6 || (v > 60 && h < sheetPx('half')) ? 'min' : h > (sheetPx('half') + sheetPx('full')) / 2 ? 'full' : 'half');
};
panelEl().addEventListener('pointerup', sheetUp); panelEl().addEventListener('pointercancel', sheetUp);
function panelEl(){ return document.getElementById('panel'); }
window.addEventListener('resize', () => applySheet());

/* ---- panel events ---- */
function target(scope){ return scope === 'bg' ? P.bg : scope === 'lay' ? lay : selEl(); }
function setVal(o, k, v, scope){
  if (scope === 'bg' && /^c\d$/.test(k)) { P.bg.c[+k[1]] = v; return; }
  if (k.startsWith('fx.')) { o.fx = Object.assign({}, o.fx); o.fx[k.slice(3)] = v; return; }
  if (k === 'fs' && o.t === 'text') { const cy = o.y + o.h / 2; o.fs = v; o.h = layoutText(ctx, o).h; o.y = cy - o.h / 2; return; }
  if (k === 'cz') { zoomPhoto(o, v); return; }
  o[k] = v;
}
const panel = $('#panel');
panel.addEventListener('input', ev => {
  const i = ev.target, k = i.dataset.k; if (!k) return; const scope = i.dataset.scope, o = target(scope); if (!o) return;
  let v = i.type === 'checkbox' ? i.checked : i.type === 'range' ? +i.value : i.value;
  setVal(o, k, v, scope);
  if (i.type === 'range' && i.nextElementSibling) i.nextElementSibling.textContent = Math.round(v * (+i.step < 1 ? 100 : 1));
  if (i.type === 'color') i.closest('.sw') && i.closest('.sw').querySelectorAll('button').forEach(b => b.classList.remove('on'));
  dirty();
  if (i.type === 'checkbox' && scope !== 'lay') { commit(); showPanel(); }
});
panel.addEventListener('change', ev => { const i = ev.target; if (!i.dataset.k || i.dataset.scope === 'lay') return; commit(); if (i.type === 'color' || (i.type === 'range' && ['bw', 'sw', 'po'].includes(i.dataset.k))) showPanel(); });
panel.addEventListener('click', ev => {
  const b = ev.target.closest('button'); if (!b) return; const d = b.dataset, e = selEl();
  if (d.set) { const o = target(d.scope); if (!o) return; let v = d.v;
    if (['bold', 'it', 'up'].includes(d.set)) v = !o[d.set]; else if (d.set === 'stops') v = +v; else if (v === '' ) v = null;
    if (d.set === 'mask') o.frame = 'none';
    if (d.set === 'edge') { o.mask = 'rect'; o.frame = 'none'; }
    if (d.set === 'shape' && o.t === 'trans') { const st = TSTYLE[v]; Object.assign(o, {fill:st.fill, fill2:st.fill2 || null, amp:st.amp, shadow:st.shadow}); }
    if (d.set === 'bgm' && v !== 'none' && !o.bg) o.bg = '#ffd23f';
    if (d.set === 'c0') P.bg.c[0] = v; else setVal(o, d.set, v, d.scope);
    if (d.set === 'fp') o.fx = {};
    commit(); showPanel(); dirty(); return; }
  if (d.ptab) { tab = d.ptab; if (sheet === 'min') sheet = 'half'; showPanel(); $('#panel').scrollTop = 0; return; }
  if (d.text) return addText(d.text);
  if (d.buse) return useBucket(bucket.filter(b => b.id === +d.buse));
  if (d.emoji) return addSticker(d.emoji);
  if (d.swap && e) { e.emoji = d.swap; commit(); dirty(); return; }
  if (d.shape) return addShape(d.shape);
  if (d.lay) { const [kind, key] = d.lay.split(':'); return applyLayout(kind, key); }
  if (d.act === 'savetpl') return saveTpl(P, q => { showPanel(); toast('Saved in Templates, under Yours'); });
  if (d.tpl) return applyTemplate(d.tpl);
  if (d.trans) return applyTrans(d.trans);
  if (d.tear) return addTear(d.tear);
  if (d.frame) return applyFrame(d.frame);
  if (d.fgroup) { const box = panel.querySelector('.fstrip'), at = box.querySelector(`[data-frame="${FRAMES.find(f => f[3] === d.fgroup)[0]}"]`); box.scrollTo({left:at.offsetLeft - 18, behavior:still ? 'auto' : 'smooth'}); return; }
  if (d.alledge) { const ims = P.els.filter(o => o.t === 'img' && !framed(o) && !o.cut); if (!ims.length) return toast('Add some photos first');
    ims.forEach((o, i) => { o.edge = d.alledge; o.mask = 'rect'; if (!o.seed) o.seed = 5 + i * 13; }); commit(); dirty(); toast(d.alledge === 'none' ? 'Photo edges are straight again' : 'Edges added to every photo'); return; }
  if (d.tcat) { tcat = d.tcat; showPanel(); return; }
  if (d.pal) { const p = PALETTES[+d.pal]; P.bg.c = p.slice(); if (P.bg.type === 'solid') P.bg.type = 'aurora'; commit(); showPanel(); dirty(); return; }
  if (d.fmt) { changeFormat(d.fmt); return; }
  const a = d.act; if (!a) return;
  const acts = {
    pick:() => pickPhotos(), pano:() => pickPhotos('pano'), bgimg:() => pickPhotos('bg'), bgimgx:() => { P.bg.img = null; commit(); showPanel(); dirty(); },
    shuffle:() => { const p = PALETTES[Math.floor(Math.random() * PALETTES.length)].slice().sort(() => Math.random() - .5); P.bg.c = p; P.bg.seed = Math.floor(Math.random() * 1e4); if (P.bg.type === 'solid') P.bg.type = Math.random() < .5 ? 'aurora' : 'linear'; P.bg.angle = Math.floor(Math.random() * 12) * 30; commit(); showPanel(); dirty(); },
    reseed:() => { P.bg.seed = Math.floor(Math.random() * 1e4); commit(); dirty(); },
    nplus:() => setN(P.n + 1), nminus:() => setN(P.n - 1), ins:() => insertSlide(curSlide() + 1), rem:() => removeSlide(curSlide()), arrange:openArrange, whole:() => { const o = whole(e); P.els[P.els.indexOf(e)] = o; pop([o.id], .92); commit(); showPanel(); dirty(); },
    del, dup, desel:() => select(null), lock:() => { e.lock = !e.lock; commit(); showPanel(); dirty(); },
    replace:() => pickPhotos(e.src ? 'replace:' + e.id : e.id), crop:() => setCrop(!cropMode),
    flip:() => { e.flip = !e.flip; commit(); dirty(); },
    fill:() => { const s = clamp(Math.floor((e.x + e.w / 2) / W()), 0, P.n - 1); Object.assign(e, {x:s * W(), y:0, w:W(), h:H(), r:0}); commit(); dirty(); },
    fxreset:() => { e.fx = {}; commit(); showPanel(); dirty(); },
    cutout:() => cutOut(false), popout:() => cutOut(true), uncut:() => { uncut(e); commit(); showPanel(); dirty(); },
    toframes:() => { tab = 'frame'; sheet = 'half'; showPanel(); dirty(); }, newframe:() => { sel = null; applyFrame('polaroid'); },
    reblob:() => { e.seed = Math.floor(Math.random() * 1e4); commit(); dirty(); },
    bucketall:() => useBucket(bucket.slice()), fillempty:fillEmpty, clearunused:() => { P.tray = (P.tray || []).filter(uses); showPanel(); dirty(); save(); },
    retear:() => { P.els.forEach(o => { if (o.t === 'trans') o.seed = Math.floor(Math.random() * 1e4); }); commit(); dirty(); },
    transoff:() => { P.els = P.els.filter(o => !onSeam(o)); sel = null; commit(); showPanel(); dirty(); },
    transall:() => { const b = e; P.els = P.els.filter(o => !onSeam(o) || o === b); for (let i = 1; i < P.n; i++) if (Math.abs(b.x + b.w / 2 - i * W()) > W() * .25) P.els.push(Object.assign(clone(b), {id:uid(), x:i * W() - b.w / 2, seed:Math.floor(Math.random() * 1e4)})); commit(); dirty(); toast('Every slide edge now uses this style'); },
  };
  if (a.startsWith('layer:')) return layer(+a.slice(6));
  acts[a] && acts[a]();
});
function addSlideEnd(){ if (P.n >= 20) return toast('20 slides is the most Instagram allows'); P.n++; extendTemplate(P.n - 1); commit(); lastFit = P.format + P.n; showPanel(); glideTo(P.n - 1); toast(`Slide ${P.n} added`); }
function setN(n){ n = clamp(n, 1, 20); if (n === P.n) return; if (n < P.n) return removeSlide(P.n - 1); P.n = n; extendTemplate(n - 1); commit(); fitIfNeeded(); showPanel(); }
function insertSlide(at){ if (P.n >= 20) return toast('20 slides is the most Instagram allows'); for (const e of P.els) if (e.x >= at * W() - 1 && !e.sp) e.x += W(); P.n++; extendTemplate(at); commit(); lastFit = P.format + P.n; glideTo(at); showPanel(); }
function removeSlide(s){
  // the slide goes, its content stays: it slides onto the next slide (or the one before, for the last slide).
  // Only empty photo frames, which are just placeholders, are dropped.
  if (P.n <= 1) return; const a = s * W(), b = a + W(), last = s === P.n - 1;
  const inside = e => !e.sp && e.x >= a - 1 && e.x + e.w <= b + 1;
  P.els = P.els.filter(e => !(inside(e) && e.t === 'img' && !e.src));
  for (const e of P.els) if (e.sp) continue; else if (inside(e) ? last : e.x >= b - 1) e.x -= W();
  P.n--; for (const e of P.els) if (e.sp) e.w = TW() - e.x - (e.spm || 0); fillSeams(); sel = null; commit(); fitIfNeeded(); showPanel();
}
/* ---- Rearranging slides ----
   The strip is cut where slides part, and put together again in the new order. What lies on one slide goes with it. What runs across
   slides that stay side by side goes with them. What runs across slides that part is cut at the edge, so every slide keeps its look.
   Strips stay on slide edges, and the backdrop stays where it is. Keep in sync with Arrange.kt in the Android app. */
// where an element shows on the canvas. Text counts from its letters, not from its box
function inkBox(e){
  let l = -e.w / 2, r = e.w / 2, h = e.h / 2;
  if (e.t === 'text') { const L = layoutText(ctx, e), m = Math.max(...L.lines.map(s => ctx.measureText(s).width)), o = e.bg && e.bgm === 'line' ? e.fs * .25 : 0, a = e.al === 'left' ? l + L.pad : e.al === 'right' ? r - L.pad - m : -m / 2;
    h = L.h / 2; if (!e.bg || e.bgm !== 'block') { l = a - o; r = a + m + o; } }
  const q = [[l, -h], [r, -h], [l, h], [r, h]].map(([x, y]) => rot(x, y, e.r || 0)), xs = q.map(v => v.x), ys = q.map(v => v.y), cx = e.x + e.w / 2, cy = e.y + h;
  return {x0:cx + Math.min(...xs), x1:cx + Math.max(...xs), y0:cy + Math.min(...ys), y1:cy + Math.max(...ys)};
}
// a straight photo or box can be cut into two ordinary ones. Everything else becomes a part of the whole
const plain = e => Math.abs(e.r || 0) < .01 && !e.shadow && !e.rad && (e.t === 'shape' ? e.shape === 'rect' && !e.sw && !e.fill2
  : isPhoto(e) && !!e.src && !framed(e) && (e.mask || 'rect') === 'rect' && (e.edge || 'none') === 'none' && !e.bw && !filterOf(e).vi && !!(imgs[e.src] && imgs[e.src].naturalWidth));
const level = e => e.t === 'part' && !e.r && !e.flip && Math.abs(e.w - e.part.w) < .5 && Math.abs(e.h - e.part.h) < .5;   // a part as it was cut
// the whole photo behind a straight frame: its left edge, width and scale on the canvas
function photoAt(e){ const im = imgs[e.src], k = Math.max(e.w / im.naturalWidth, e.h / im.naturalHeight) * (e.cz || 1), w = im.naturalWidth * k, off = -w / 2 - (e.cx || 0) * (w - e.w) / 2; return {k, w, x:e.x + e.w / 2 + (e.flip ? -off - w : off)}; }
// gives the frame a new left edge and width, while the photo at `p` stays exactly where it is
function reframe(e, x, w, p){
  const im = imgs[e.src], c = x + w / 2, off = e.flip ? c - p.x - p.w : p.x - c, ex = p.w - w;
  e.x = x; e.w = w; e.cz = Math.max(1, p.k / Math.max(w / im.naturalWidth, e.h / im.naturalHeight)); e.cx = ex > .5 ? clamp((-p.w / 2 - off) * 2 / ex, -1, 1) : 0;
}
// what is left of e between a and b; null where it is not cut
function cutPart(e, a, b, ink, g){
  const c = clone(e), l = a == null ? e.x : Math.max(a, e.x), r = b == null ? e.x + e.w : Math.min(b, e.x + e.w); delete c.sp; delete c.spm;
  if (plain(e)) { if (e.t === 'img') reframe(c, l, r - l, photoAt(e)); else { c.x = l; c.w = r - l; } return c; }
  if (level(e)) { const q = c.part; q.el.x -= l - e.x; c.x = l; c.w = q.w = r - l; q.l = q.l || a != null; q.r = q.r || b != null; return c; }
  const x = a == null ? ink.x0 : a, y = ink.y0, w = (b == null ? ink.x1 : b) - x, h = ink.y1 - y;
  if (e.t === 'text') c.h = layoutText(ctx, e).h; c.x -= x; c.y -= y; c.op = 1; c.lock = false;
  return {id:e.id, t:'part', x, y, w, h, r:0, op:e.op == null ? 1 : e.op, lock:!!e.lock, keep:e.keep, part:{g, w, h, l:a != null, r:b != null, el:c}};   // l and r: the sides where it was cut
}
// the whole thing again, at the size and place its part has now
function whole(e){
  const q = e.part, k = e.w / q.w, m = e.flip ? -1 : 1, o = q.el, d = rot((o.x + o.w / 2 - q.w / 2) * k * m, (o.y + o.h / 2 - q.h / 2) * k, e.r || 0), c = clone(o);
  c.w *= k; c.h *= k; if (c.t === 'text') { c.fs *= k; c.sw = (c.sw || 0) * k; } if (c.bw) c.bw *= k;
  c.x = e.x + e.w / 2 + d.x - c.w / 2; c.y = e.y + e.h / 2 + d.y - c.h / 2; c.r = (o.r || 0) * m + (e.r || 0); if (e.flip) c.flip = !o.flip;
  return Object.assign(c, {id:e.id, op:e.op, lock:!!e.lock});
}
// Puts the slides in a new order: order[k] is the slide that comes to place k. Gives back what had to be cut.
function arrange(order){
  const n = P.n, w = W(), pos = [], cuts = [], out = []; order.forEach((s, k) => { pos[s] = k; });
  const at = s => s < 0 || s >= n ? s : pos[s];   // whatever hangs off the strip stays outside
  // strips follow the two slides they join; the rest go to an edge of one of them, or to any that is free
  const seam = e => onSeam(e) ? nearSeam(e) : -1, old = [...new Set(P.els.map(seam))].filter(i => i > 0 && i < n).sort((a, b) => a - b), to = {}, used = new Set();
  const put = (i, k) => { if (k > 0 && k < n && !used.has(k) && !to[i]) { to[i] = k; used.add(k); } };
  old.forEach(i => { if (at(i) === at(i - 1) + 1) put(i, at(i)); });
  old.forEach(i => [at(i - 1) + 1, at(i), at(i - 1), at(i) + 1, ...order.keys()].forEach(k => put(i, k)));
  for (const e of P.els) {
    const sm = seam(e); if (to[sm]) { e.x += (to[sm] - sm) * w; out.push(e); continue; }
    const b = inkBox(e), tol = w * .02; let i = Math.floor((b.x0 + tol) / w), j = Math.ceil((b.x1 - tol) / w) - 1; if (j < i) i = j = Math.floor((b.x0 + b.x1) / 2 / w);
    i = clamp(i, -1, n); j = clamp(j, -1, n);
    const runs = []; for (let s = i; s <= j; s++) { const q = runs[runs.length - 1]; q && at(s) === at(s - 1) + 1 ? q[1] = s : runs.push([s, s]); }
    if (runs.length === 1) { e.x += (at(i) - i) * w; out.push(e); continue; }
    if (e.t === 'trans' || (isPhoto(e) && !e.src)) {   // empty frames and loose tears stay whole and go with the slide they are mostly on
      if (i > 0 || j < n - 1) { const on = s => Math.min(b.x1, (s + 1) * w) - Math.max(b.x0, s * w), s = [...order.keys()].reduce((p, q) => on(q) > on(p) + 1 ? q : p); e.x += (at(s) - s) * w; }
      out.push(e); continue;
    }
    const g = uid(), kept = runs.filter(([p, q]) => q >= 0 && p < n); if (kept.length > 1) cuts.push(e);
    kept.forEach(([p, q], k) => { const c = cutPart(e, p === i ? null : p * w, q === j ? null : (q + 1) * w, b, g); if (k) c.id = uid(); c.x += (at(p) - p) * w; out.push(c); });
  }
  P.els = out; rejoin(); return cuts;
}
// Parts that lie side by side again, just as they were cut, become one.
function rejoin(){
  const w = W(), near = (a, b, d = 1) => Math.abs((a || 0) - (b || 0)) < d;
  const fits = (a, b) => { if (a.t !== b.t || !near(a.y, b.y) || !near(a.h, b.h) || !near(a.op ?? 1, b.op ?? 1, .01) || !a.lock !== !b.lock) return false;
    if (a.t === 'part') return a.part.g === b.part.g && level(a) && level(b) && near(a.x + a.part.el.x, b.x + b.part.el.x);
    if (a.t !== 'img' || a.src !== b.src || !plain(a) || !plain(b) || !a.flip !== !b.flip || (a.fp || 'none') !== (b.fp || 'none') || JSON.stringify(a.fx || {}) !== JSON.stringify(b.fx || {}) || !near(a.cy, b.cy, .01)) return false;
    const p = photoAt(a), q = photoAt(b); return near(p.x, q.x, 1.5) && near(p.w, q.w, 1.5); };
  for (let s = 1; s < P.n; s++) for (const a of P.els.slice()) {
    if (!near(a.x + a.w, s * w) || !P.els.includes(a)) continue; const b = P.els.find(o => o !== a && near(o.x, s * w) && fits(a, o)); if (!b) continue;
    const i = P.els.indexOf(a), j = P.els.indexOf(b), box = [a.x, b.x + b.w]; if (P.els.slice(Math.min(i, j) + 1, Math.max(i, j)).some(o => { const k = inkBox(o); return k.x1 > box[0] && k.x0 < box[1] && k.y1 > a.y && k.y0 < a.y + a.h; })) continue;
    if (a.t === 'img') reframe(a, a.x, a.w + b.w, photoAt(a));
    else { const q = a.part; a.w += b.w; q.w += b.part.w; q.r = b.part.r; if ((!q.l || a.x < 1) && (!q.r || a.x + a.w > TW() - 1)) P.els[i] = whole(a); }
    P.els.splice(j, 1);
  }
}
/* The sheet where slides are dragged into order. Every move shows on the canvas at once, and all of them together are one step to undo. */
function openArrange(){
  if (P.n < 2) return; clearTimeout(keyT); commit(); select(null);
  const n = P.n, base = lastSnap, redo0 = fut, gap = 10, how = 'Drag a slide to its new place, or tap it and use the arrows.'; let order = [...Array(n).keys()], pick = curSlide(), pushed = false, d = null, g = {};
  const m = modal(`<div class="sheet arr"><div class="ph"><h3>Arrange slides</h3><button class="btn s" data-x="reset" hidden>Put back</button></div><p class="note" role="status">${how}</p>
    <div class="tiles">${order.map(i => `<button class="til" data-i="${i}"><canvas></canvas><b></b></button>`).join('')}</div>
    <div class="arf"><button class="ib" data-by="-1" aria-label="Move slide earlier" title="Move earlier">${ic('back')}</button><button class="ib" data-by="1" aria-label="Move slide later" title="Move later">${ic('go')}</button><button class="btn p" data-x="done">Done</button></div></div>`);
  const sh = m.firstElementChild, box = sh.querySelector('.tiles'), tiles = [...box.children], note = sh.querySelector('.note'), back = sh.querySelector('[data-x=reset]');
  const slot = k => ({x:g.x + k % g.c * (g.w + gap), y:Math.floor(k / g.c) * (g.h + gap)});
  // as few rows as can be, as long as the slides stay big enough to tell apart
  const size = () => {
    box.style.height = 0; const aw = box.clientWidth, ah = Math.max(90, innerHeight * .92 - sh.offsetHeight), ar = W() / H(); g = {w:0};
    for (let rows = 1; rows <= n && g.w < 76; rows++) { const c = Math.ceil(n / rows), w = Math.min(132 * Math.max(1, ar), (aw - gap * (c - 1)) / c, (ah - gap * (rows - 1)) / rows * ar); if (w > g.w) g = {w, c, h:w / ar, x:(aw - w * c - gap * (c - 1)) / 2}; }
    box.style.height = slot(n - 1).y + g.h + 'px'; tiles.forEach(t => { t.style.width = g.w + 'px'; t.style.height = g.h + 'px'; }); seat(); paint();
  };
  const seat = () => order.forEach((i, k) => { const t = tiles[i], p = slot(k), on = i === pick; if (!d || d.i !== i || !d.moved) t.style.transform = `translate(${p.x}px,${p.y}px)`;
    t.lastChild.textContent = k + 1; t.setAttribute('aria-label', `Slide ${k + 1} of ${n}`); t.setAttribute('aria-pressed', on); if (on) sh.querySelectorAll('[data-by]').forEach(b => { b.disabled = +b.dataset.by < 0 ? !k : k === n - 1; }); });
  const paint = () => {
    const q = Math.min(3, devicePixelRatio || 1), s = Math.min(g.h * q / H(), 12000 / TW()), c = document.createElement('canvas'), cw = Math.round(W() * s), ch = Math.round(H() * s); c.width = cw * n; c.height = ch;
    const x = c.getContext('2d'); x.scale(cw / W(), ch / H()); drawScene(x, {ph:'soft'}); order.forEach((i, k) => { const t = tiles[i].firstChild; t.width = cw; t.height = ch; t.getContext('2d').drawImage(c, -k * cw, 0); });
  };
  const apply = () => {
    const same = order.every((s, k) => s === k); if (pushed) hist.pop(); lastSnap = base; P.els = JSON.parse(base).els; const cuts = same ? [] : arrange(order); commit(); pushed = lastSnap !== base; if (same) { fut = redo0; undoBtns(); } save();
    const c = cuts.length, what = cuts.every(e => picOf(e)) ? 'photo' : 'thing';
    note.textContent = c ? `${c > 1 ? `${c} ${what}s` : `One ${what}`} ran across slides you moved apart. Each slide keeps its part.` : !same && (P.bg.img || P.bg.type !== 'solid') ? 'The backdrop runs across every slide, so it stays where it is.' : how;
    back.hidden = same; seat(); paint(); glideTo(order.indexOf(pick));
  };
  const move = (i, k) => { const from = order.indexOf(i); k = clamp(k, 0, n - 1); if (k === from) return false; order.splice(from, 1); order.splice(k, 0, i); return true; };
  box.onpointerdown = ev => { const t = ev.target.closest('.til'); if (!t || d || ev.button) return; const i = +t.dataset.i; pick = i; t.setPointerCapture(ev.pointerId); d = {i, t, id:ev.pointerId, x:ev.clientX, y:ev.clientY, from:slot(order.indexOf(i)), order:order.slice(), moved:false}; seat(); };
  box.onpointermove = ev => {
    if (!d || ev.pointerId !== d.id) return; const dx = ev.clientX - d.x, dy = ev.clientY - d.y; if (!d.moved && Math.hypot(dx, dy) < 6) return;
    d.moved = true; d.t.classList.add('held'); const x = d.from.x + dx, y = d.from.y + dy; d.t.style.transform = `translate(${x}px,${y}px) scale(1.07)`;
    const row = clamp(Math.round(y / (g.h + gap)), 0, Math.ceil(n / g.c) - 1), col = clamp(Math.round((x - g.x) / (g.w + gap)), 0, g.c - 1); if (move(d.i, row * g.c + col)) { seat(); navigator.vibrate && navigator.vibrate(6); }
  };
  const drop = ev => { if (!d || ev.pointerId !== d.id) return; const o = d; d = null; o.t.classList.remove('held'); if (ev.type === 'pointercancel') order = o.order; seat(); if (order.some((s, k) => s !== o.order[k])) apply(); };
  box.onpointerup = drop; box.onpointercancel = drop;
  box.onkeydown = ev => { const t = ev.target.closest('.til'), by = {ArrowLeft:-1, ArrowRight:1, ArrowUp:-g.c, ArrowDown:g.c}[ev.key]; if (!t || !by) return; ev.preventDefault(); pick = +t.dataset.i; if (move(pick, order.indexOf(pick) + by)) apply(); else seat(); };
  m.onclick = ev => { const b = ev.target.closest('button'), q = b ? b.dataset : {}; if (ev.target === m || q.x === 'done') return closeModal(); if (q.i) { pick = +q.i; seat(); }
    if (q.x === 'reset') { order = [...Array(n).keys()]; apply(); tiles[pick].focus({preventScroll:true}); } if (q.by && move(pick, order.indexOf(pick) + +q.by)) apply(); };
  const room = () => innerWidth + 'x' + innerHeight; let seen = room(); size(); tiles[pick].focus({preventScroll:true});
  new ResizeObserver((_, o) => { if (!box.isConnected) o.disconnect(); else if (seen !== room()) { seen = room(); size(); } }).observe(m);
  ensureReady().then(() => box.isConnected && paint());
}
function changeFormat(k){
  const oh = H(), ow = W(); P.format = k; const s = H() / oh;
  if (s !== 1) for (const e of P.els) { const sl = Math.floor((e.x + e.w / 2) / ow), cx = e.x + e.w / 2 - sl * ow; const k2 = Math.min(1, s);
    e.y = e.y * s; if (e.t === 'img' && e.w >= ow - 2 && Math.abs(e.h - oh) < 2) { e.h = H(); e.y = 0; } else if (k2 < 1) { const cy = e.y + e.h / 2; e.w *= k2; e.h *= k2; if (e.fs) e.fs *= k2; e.x = sl * ow + cx - e.w / 2; e.y = cy - e.h / 2; } }
  commit(); fitIfNeeded(); showPanel();
}

/* ================= Export / preview ================= */
async function ensureReady(){
  const fams = new Set(P.els.map(inner).filter(e => e.t === 'text').map(textFont));
  await Promise.all([...fams].map(f => document.fonts.load(f).catch(() => {})));
  await Promise.all(Object.keys(P.assets).map(loadImg));
}
async function renderSlides(type = 'image/jpeg', q = .93){
  await ensureReady(); const out = [];
  for (let i = 0; i < P.n; i++) {
    const c = document.createElement('canvas'); c.width = W(); c.height = H(); const x = c.getContext('2d');
    x.translate(-i * W(), 0); drawScene(x, {ph:false, hi:true});
    out.push(await new Promise(r => c.toBlob(r, type, q)));
  }
  return out;
}
async function renderStrip(type = 'image/jpeg'){
  await ensureReady(); const s = Math.min(1, 16000 / TW(), Math.sqrt(16e6 / (TW() * H())));
  const c = document.createElement('canvas'); c.width = Math.round(TW() * s); c.height = Math.round(H() * s);
  const x = c.getContext('2d'); x.scale(s, s); drawScene(x, {ph:false, hi:true});
  return new Promise(r => c.toBlob(r, type, .92));
}
const slug = () => (P.name || 'kainchi').toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '') || 'kainchi';
let dl = null; (async () => { try { if (window.claude && claude.use) dl = await claude.use('downloads'); } catch (e) {} })();
async function saveBlob(blob, name){
  if (dl) { try { await dl.save({filename:name, data:blob}); return true; } catch (e) { if (e && /declin|cancel|abort/i.test(String(e.message || e))) return false; } }
  const a = document.createElement('a'); a.href = URL.createObjectURL(blob); a.download = name; document.body.appendChild(a); a.click(); a.remove(); setTimeout(() => URL.revokeObjectURL(a.href), 4000); return true;
}
function zip(files){
  const crcT = zip.t || (zip.t = Array.from({length:256}, (_, n) => { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xEDB88320 ^ (c >>> 1) : c >>> 1; return c >>> 0; }));
  const crc = u => { let c = 0xFFFFFFFF; for (let i = 0; i < u.length; i++) c = crcT[(c ^ u[i]) & 255] ^ (c >>> 8); return (c ^ 0xFFFFFFFF) >>> 0; };
  const parts = [], cen = []; let off = 0; const enc = new TextEncoder();
  for (const f of files) {
    const nm = enc.encode(f.name), d = f.data, c = crc(d), h = new DataView(new ArrayBuffer(30));
    h.setUint32(0, 0x04034b50, true); h.setUint16(4, 20, true); h.setUint32(14, c, true); h.setUint32(18, d.length, true); h.setUint32(22, d.length, true); h.setUint16(26, nm.length, true);
    parts.push(h.buffer, nm, d);
    const z = new DataView(new ArrayBuffer(46)); z.setUint32(0, 0x02014b50, true); z.setUint16(4, 20, true); z.setUint16(6, 20, true); z.setUint32(16, c, true); z.setUint32(20, d.length, true); z.setUint32(24, d.length, true); z.setUint16(28, nm.length, true); z.setUint32(42, off, true);
    cen.push(z.buffer, nm); off += 30 + nm.length + d.length;
  }
  const cs = cen.reduce((s, b) => s + b.byteLength, 0), e = new DataView(new ArrayBuffer(22));
  e.setUint32(0, 0x06054b50, true); e.setUint16(8, files.length, true); e.setUint16(10, files.length, true); e.setUint32(12, cs, true); e.setUint32(16, off, true);
  return new Blob([...parts, ...cen, e.buffer], {type:'application/zip'});
}
function modal(html){ const m = $('#modal'); if (!m.hidden) closeModal(true); m.classList.remove('dark'); m.innerHTML = html; m.hidden = false; const p = m.firstElementChild; if (!still) { m.animate([{backgroundColor:'transparent'}, {}], 260); mv(p, [{transform:mobile() ? 'translateY(102%)' : 'translateY(40px) scale(.96)'}, {transform:'none'}]); if (!mobile()) fadeIn(p); } return m; }
function closeModal(quick){
  const m = $('#modal'); if (m.hidden) return;
  if (!still && quick !== true) { const g = m.cloneNode(true), a = [...m.querySelectorAll('canvas')]; g.removeAttribute('id'); g.querySelectorAll('[id]').forEach(e => e.removeAttribute('id')); g.querySelectorAll('canvas').forEach((c, i) => { if (a[i].width) c.getContext('2d').drawImage(a[i], 0, 0); }); g.inert = true; g.style.pointerEvents = 'none'; m.after(g); const o = {duration:240, easing:'cubic-bezier(.4,0,1,1)', fill:'forwards'}; g.animate([{}, {backgroundColor:'transparent'}], o); g.firstElementChild.animate(mobile() ? [{transform:'none'}, {transform:'translateY(102%)'}] : [{opacity:1}, {opacity:0, transform:'scale(.97)'}], o).onfinish = () => g.remove(); }
  m.hidden = true; m.innerHTML = ''; m.onclick = null; const u = m._urls; if (u) setTimeout(() => u.forEach(x => URL.revokeObjectURL(x)), 600); m._urls = null;
}
/* The strip is drawn whole, a blade drops at every seam, and the slides part. */
async function cutUp(box){
  await ensureReady(); if (!P || !box.isConnected) return 0;
  const n = P.n, h = Math.max(130, Math.min(box.clientHeight - 24, (box.clientWidth - 44) / (n * W() / H()))), w = h * W() / H(), d = Math.min(3, devicePixelRatio || 1), s = h * d / H(), gap = 8, mid = (n - 1) / 2, step = Math.min(150, 700 / n);
  box.innerHTML = `<div class="slices" style="height:${h}px">${Array.from({length:n}, () => `<div class="slice" style="width:${w}px"><canvas width="${Math.ceil(w * d)}" height="${Math.ceil(h * d)}"></canvas></div>`).join('')}</div>`;
  const sl = [...box.querySelectorAll('.slice')]; sl.forEach((e, i) => { const x = e.firstChild.getContext('2d'); x.scale(s, s); x.translate(-i * W(), 0); drawScene(x, {ph:false}); });
  if (still) return 0; const wide = n * (w + gap) > box.clientWidth;
  sl.forEach((e, i) => { const from = `translateX(${((wide ? 0 : mid) - i) * gap}px)`; mv(e, [{transform:from}, {transform:'none'}], {delay:420 + n * step}); if (!i) return;
    const b = document.createElement('i'); b.className = 'blade'; e.append(b); b.animate([{transform:'scaleY(0)'}, {transform:'scaleY(1)'}], {duration:240, delay:260 + i * step, easing:'cubic-bezier(.6,0,.2,1)', fill:'both'}); b.animate([{opacity:1}, {opacity:0}], {duration:200, delay:460 + n * step, fill:'forwards'}).onfinish = () => b.remove(); });
  fadeIn(box); setTimeout(() => navigator.vibrate && navigator.vibrate(12), 420 + n * step); return 520 + n * step;
}
async function openExport(){
  select(null); const n = P.n, name = n > 1 ? `${n} slides, ready to post` : 'Ready to post';
  const m = modal(`<div class="sheet full"><div class="bar"><span></span><button class="ib" data-x="close" aria-label="Close">${ic('x')}</button></div><div class="cutv" aria-hidden="true"></div><div class="exbody"><h2 role="status">Cutting your slides</h2></div></div>`);
  m.onclick = ev => { if (ev.target.closest('[data-x="close"]')) closeModal(); };
  const blank = P.els.filter(e => e.t === 'img' && !e.src).length, left = blank ? `<p class="note">${blank === 1 ? 'One frame is' : blank + ' frames are'} still empty and will be saved that way.</p>` : '';
  const box = m.querySelector('.exbody'), t0 = performance.now(), wait = cutUp(m.querySelector('.cutv')); let type = 'image/jpeg', first = true, told = false; const saved = () => { if (!told) count('web: post saved'); told = true; };
  const draw = async () => {
    const blobs = await renderSlides(type), ext = type === 'image/png' ? 'png' : 'jpg'; if (!box.isConnected) return;
    const files = blobs.map((b, i) => new File([b], `${slug()}-${String(i + 1).padStart(2, '0')}.${ext}`, {type}));
    const canShare = navigator.canShare && (() => { try { return navigator.canShare({files}); } catch (e) { return false; } })();
    if (first) { const rest = await wait - (performance.now() - t0); if (rest > 0) await new Promise(r => setTimeout(r, rest)); if (!box.isConnected) return; }
    box.innerHTML = `<h2>${name}</h2>${left}<div class="exopts">
        ${canShare ? `<button class="btn p" data-ex="share" data-in>Share to Instagram</button>` : ''}
        <button class="btn ${canShare ? '' : 'p'}" data-ex="each" data-in>${n > 1 ? `Save ${n} slides` : 'Save image'}</button>
        ${n > 1 ? `<div class="pair" data-in><button class="btn" data-ex="zip">One .zip file</button><button class="btn" data-ex="strip">Full panorama</button></div>` : ''}
        <div class="fmtrow" data-in>${seg('t', type, [['image/jpeg','JPG'],['image/png','PNG']])}<small>${W()} × ${H()} px each, in posting order</small></div></div>
      ${canShare ? '' : '<p class="note" data-in>Open Kainchi on your phone to share slides straight to Instagram.</p>'}`;
    if (first) enter(box); first = false;
    box.onclick = async ev => {
      const t = ev.target.closest('[data-set]'); if (t) { if (t.dataset.v === type) return; type = t.dataset.v; t.parentElement.querySelectorAll('button').forEach(b => b.classList.toggle('on', b === t)); box.inert = true; await draw(); box.inert = false; return; }
      const b = ev.target.closest('[data-ex]'); if (!b) return; const k = b.dataset.ex;
      try {
        if (k === 'share') { await navigator.share({files, title:P.name}); saved(); }
        if (k === 'each') { for (const f of files) { await saveBlob(f, f.name); await new Promise(r => setTimeout(r, 350)); } toast('Saved'); saved(); }
        if (k === 'zip') { const z = zip(await Promise.all(files.map(async f => ({name:f.name, data:new Uint8Array(await f.arrayBuffer())})))); await saveBlob(z, slug() + '.zip'); toast('Saved'); saved(); }
        if (k === 'strip') { await saveBlob(await renderStrip(type), `${slug()}-panorama.${ext}`); toast('Saved'); saved(); }
      } catch (e) { if (e && e.name !== 'AbortError') toast('That did not work here. Try Save instead.'); }
    };
  };
  draw();
}
async function openPreview(){
  select(null);
  const m = modal(`<div class="sheet bare"><p class="note" style="text-align:center">Rendering…</p></div>`);
  m.classList.add('dark');
  const blobs = await renderSlides('image/jpeg', .85), urls = blobs.map(b => URL.createObjectURL(b)); m._urls = urls;
  const story = P.format === 'story';
  const sheet = m.querySelector('.sheet'); if (!sheet) return;
  sheet.innerHTML = story ? `<div class="story"><div class="pb">${urls.map((_, i) => `<i class="${i ? '' : 'on'}"></i>`).join('')}</div><img id="stImg" src="${urls[0]}" alt="Story 1"><div class="tap"><button data-st="-1" aria-label="Previous"></button><button data-st="1" aria-label="Next"></button></div></div>`
    : `<div class="ig"><div class="bar"><span class="av"></span>you<span style="margin-left:auto;font-weight:400;color:#666" id="igN">1/${P.n}</span></div><div class="sc" id="igSc" tabindex="0">${urls.map((u, i) => `<img src="${u}" alt="Slide ${i + 1}">`).join('')}</div><div class="dots">${urls.map((_, i) => `<i class="${i ? '' : 'on'}"></i>`).join('')}</div><div class="cap"><b>you</b> ${esc(P.name)}</div></div>`;
  sheet.insertAdjacentHTML('beforeend', `<div class="row" style="justify-content:center;margin-top:14px"><button class="btn" data-x="close">Back to editing</button><button class="btn p" data-x="export">${P.own ? 'Save template' : 'Export'}</button></div>`);
  let si = 0;
  m.onclick = ev => {
    const x = ev.target.closest('[data-x]'); if (ev.target === m || (x && x.dataset.x === 'close')) return closeModal();
    if (x && x.dataset.x === 'export') { closeModal(true); return finish(); }
    const st = ev.target.closest('[data-st]'); if (st) { si = clamp(si + +st.dataset.st, 0, urls.length - 1); $('#stImg').src = urls[si]; m.querySelectorAll('.pb i').forEach((d, i) => d.classList.toggle('on', i <= si)); }
  };
  const sc = $('#igSc');
  if (sc) {
    sc.addEventListener('scroll', () => { const i = Math.round(sc.scrollLeft / sc.clientWidth); m.querySelectorAll('.dots i').forEach((d, j) => d.classList.toggle('on', i === j)); $('#igN').textContent = `${i + 1}/${P.n}`; });
    sc.addEventListener('keydown', ev => { if (ev.key === 'ArrowRight' || ev.key === 'ArrowLeft') { ev.preventDefault(); sc.scrollBy({left:(ev.key === 'ArrowRight' ? 1 : -1) * sc.clientWidth, behavior:'smooth'}); } });
  }
}

/* ================= Home ================= */
const shapeName = k => ({post:'Single', wide:'Wide'})[k] || FORMATS[k].label;
let shape = 'portrait';
// The outline of one slide, with the next one peeking out on carousels.
function shapeIcon(f){
  const r = f.w / f.h, m = f.n > 1, h = Math.min(26, (m ? 32 : 40) / r), w = h * r, x = (40 - w - (m ? 5 : 0)) / 2, y = (28 - h) / 2;
  return `<svg viewBox="0 0 40 28" width="40" height="28" aria-hidden="true"><path d="M${x} ${y}h${w}v${h}h${-w}z${m ? `M${x + w} ${y}h5M${x + w} ${y + h}h5` : ''}"/></svg>`;
}
const drawShapes = () => { $('#starts').innerHTML = Object.entries(FORMATS).map(([k, f]) => `<button role="radio" aria-checked="${k === shape}" data-shape="${k}">${shapeIcon(f)}<span>${shapeName(k)}</span></button>`).join(''); };
const frames = () => new Promise(r => requestAnimationFrame(() => requestAnimationFrame(r)));
/* ---- the designs as pictures ---- */
const strips = {};
// Draws a design at full length on a project of its own: four slides of 4:5, or the shape and count given.
async function stripOf(t, format = 'portrait', n = 4){
  if (t.own) { const key = t.k + t.own.updated; return strips[key] = strips[key] || await drawOwn(t.own, 760).then(c => new Promise(r => c.toBlob(b => r(URL.createObjectURL(b)), 'image/jpeg', .88))); }
  const key = t.k + (format === 'portrait' && n === 4 ? '' : format + n); if (strips[key]) return strips[key]; await samplesReady;
  const make = () => { const keep = P, kl = lay; P = newProject(format); P.n = n; lay = clone(lay); try { buildTemplate(t); return P; } finally { P = keep; lay = kl; } };
  const fams = [...new Set(make().els.map(inner).filter(e => e.t === 'text').map(textFont))]; await Promise.race([Promise.all(fams.map(f => document.fonts.load(f, 'a').catch(() => {}))), new Promise(r => setTimeout(r, 2500))]);
  const q = make(), keep = P, c = document.createElement('canvas'); P = q; const s = Math.min(760 / H(), 4096 / TW()); c.width = Math.round(TW() * s); c.height = Math.round(H() * s);
  try { const x = c.getContext('2d'); x.scale(s, s); drawScene(x, {ph:'sample'}); } finally { P = keep; }
  const u = await new Promise(r => c.toBlob(b => r(URL.createObjectURL(b)), 'image/jpeg', .88)); return strips[key] = strips[key] || u;
}
const stripImg = (t, cls = '') => `<img class="st ${cls}" alt="" data-strip="${t.k}" width="608" height="190" draggable="false">`;
// Fills the pictures one at a time, so the page never stops moving.
async function fillStrips(root, by){ const l = [...root.querySelectorAll('img[data-strip]:not([src])')]; if (by) l.sort((a, b) => by(a) - by(b)); for (const im of l) { if (!im.isConnected) return; const t = findT(im.dataset.strip); if (!t) continue; im.src = await stripOf(t); await im.decode().catch(() => {}); if (!still) fadeIn(im, 300); pan(im.closest('[data-pan]')); await frames(); } }
// Long strips drift slowly inside their window, while they can be seen.
const eye = new IntersectionObserver(es => es.forEach(e => { const a = e.target._pan; if (a) e.isIntersecting ? a.play() : a.pause(); }));
function pan(box){ if (!box || still || box._pan) return; const im = box.querySelector('img'), d = im.offsetWidth - box.offsetWidth; if (d < 20) return; box._pan = im.animate([{transform:'none'}, {transform:`translateX(${-d}px)`}], {duration:d * +box.dataset.pan, direction:'alternate', iterations:Infinity, easing:'ease-in-out'}); eye.observe(box); }
/* ---- the pages: Home, Templates and Projects ---- */
const NEW = FEATURED.map(k => TEMPLATES.find(t => t.k === k)), WALL = [...NEW, ...TEMPLATES.filter(t => !NEW.includes(t))], PAGES = [['home','Home','home'],['templates','Templates','tpl'],['projects','Projects','proj']];
let page = 'home', wallCat = 'all';
const pageEl = p => $('#p-' + p);
document.querySelectorAll('#home .bar').forEach(b => { b.innerHTML = `<span class="logo">Kainchi</span><button class="ib" data-menu aria-label="Menu">${ic('menu', 24)}</button>`; });
function buildHome(){
  // Three rounds of the same cards, so there is always a neighbour on both sides. Only the middle round is announced.
  $('#flow').innerHTML = [0, 1, 2].map(r => NEW.map(t => `<button class="fcardx" data-htpl="${t.k}" ${r === 1 ? `aria-label="Preview ${esc(t.name)}"` : 'tabindex="-1" aria-hidden="true"'}><span style="background:${t.bg.c[0]}">${stripImg(t)}</span></button>`).join('')).join('');
  $('#flowP').textContent = matchMedia('(hover:hover)').matches ? 'Click a design to preview it' : 'Swipe for more, tap to preview';
  drawCats();
  flow(); fillStrips($('#flow'), flow.near);
}
const WIDE = matchMedia('(min-width:700px)'); let wallWide;
function drawWall(){
  const l = [...mine, ...WALL].filter(t => wallCat === 'all' || t.cat === wallCat), w = $('#wall'); wallWide = WIDE.matches;
  if (!l.length) { w.innerHTML = `<div class="none">${NOMINE}<button class="btn p" data-newtpl>${ic('plus')}Create a template</button></div>`; return; }
  if (wallWide) {   // room for a tidy grid: each tile is exactly one slide, and pointing at it swipes through the rest
    w.innerHTML = l.map(t => { const n = t.own ? t.own.n : 4, f = FORMATS[t.own ? t.own.format : 'portrait']; return `<button class="wtile" data-htpl="${t.k}" data-in><span class="clip" style="background:${t.own ? 'var(--bg2)' : t.bg.c[0]}"><span class="one" data-n="${n}" style="--ar:${f.w / f.h}">${stripImg(t)}</span></span><b>${esc(t.name)}</b></button>`; }).join('');
    w.querySelectorAll('.wtile').forEach(b => { b.onmouseenter = () => tour(b); b.onmouseleave = () => tour(b, true); }); fillStrips(w); return;
  }
  const cols = [[], []], tall = [0, 0];
  l.forEach((t, i) => { const h = [1.32, .98, 1.15][i % 3], c = tall.indexOf(Math.min(...tall)); tall[c] += h + .3; cols[c].push(`<button class="wtile" data-htpl="${t.k}" data-in><span class="clip" data-pan="90" style="aspect-ratio:${1 / h};background:${t.bg.c[0]}">${stripImg(t)}</span><b>${esc(t.name)}</b></button>`); });
  w.innerHTML = cols.map(c => `<div>${c.join('')}</div>`).join(''); fillStrips(w);
}
// Swipes a tile through its slides, one at a time, for as long as the pointer stays on it.
function tour(b, stop){
  const im = b.querySelector('img'), n = +b.querySelector('.one').dataset.n; clearInterval(b._t); clearTimeout(b._d); if (still || n < 2) return;
  let i = 0; const to = k => { im.style.transform = `translateX(${-100 * k / n}%)`; }; if (stop) return to(0);
  const next = () => { if (!b.isConnected) return clearInterval(b._t); if (im.src) to(i = (i + 1) % n); }; b._t = setInterval(next, 1100); b._d = setTimeout(() => { if (b.matches(':hover') && !i) next(); }, 200);
}
// The cards on the first page shrink away from the middle, evenly spaced, and each shows a whole slide on either side of it.
function flow(){
  const f = $('#flow'), cards = [...f.children], N = NEW.length, h = $('#flowN'), step = () => cards[1].offsetLeft - cards[0].offsetLeft; let last = 0, idle; h.textContent = NEW[0].name;
  const at = () => Math.round((f.scrollLeft + f.clientWidth / 2 - cards[0].offsetLeft - cards[0].offsetWidth / 2) / step());
  const home = () => { const i = at(), k = i < N ? 1 : i >= 2 * N ? -1 : 0; if (k) f.scrollLeft += k * (cards[N].offsetLeft - cards[0].offsetLeft); };   // back to the middle round, where it looks the same
  const run = () => { if (!f.clientWidth) return; if (f.scrollLeft < 2) home(); const mid = f.scrollLeft + f.clientWidth / 2, G = .03, S = .87, near = .5 + S / 2 + G;
    cards.forEach((c, i) => { const d = (c.offsetLeft + c.offsetWidth / 2 - mid) / c.offsetWidth, a = Math.abs(d), k = Math.min(1, a), x = k * near + (a - k) * (S + G) - a, s = c.firstElementChild, im = s.firstElementChild; s.style.transform = `translateX(${Math.sign(d) * x * 100}%) scale(${1 - k * (1 - S)})`; im.style.transform = `translateX(${-im.offsetWidth / 4 * clamp(-d, 0, 1)}px)`; });
    const best = ((at() % N) + N) % N; if (best !== last) { last = best; h.textContent = NEW[best].name; if (!still) { mv(h, [{transform:'translateY(16px)', filter:'blur(4px)'}, {transform:'none', filter:'blur(0)'}]); fadeIn(h, 200); } } };
  flow.near = im => Math.abs(cards.indexOf(im.closest('.fcardx')) - at());
  let to = null; const rest = () => { to = null; home(); };
  flow.by = k => { to = clamp((to == null ? at() : to) + k, 0, cards.length - 1); const c = cards[to]; f.scrollTo({left:c.offsetLeft + c.offsetWidth / 2 - f.clientWidth / 2, behavior:still ? 'auto' : 'smooth'}); };   // quick clicks add up
  if ('onscrollend' in window) f.onscrollend = rest;
  f.onscroll = () => { run(); if (!('onscrollend' in window)) { clearTimeout(idle); idle = setTimeout(rest, 140); } }; flow.run = run; home(); run();
}
function go(to){
  const from = page, i = q => PAGES.findIndex(p => p[0] === q), dir = i(to) - i(from), a = pageEl(from), b = pageEl(to); page = to; drawNav();
  if (to === from) { b.scrollTo({top:0, behavior:still ? 'auto' : 'smooth'}); return; }
  b.hidden = false; b.scrollTop = 0; a.style.zIndex = 0; b.style.zIndex = 1; if (to === 'templates' && !$('#wall').children.length) drawWall(); if (to === 'home') flow.run();
  if (still) { a.hidden = true; return; }
  a.inert = true; a.animate([{opacity:1, transform:'none'}, {opacity:0, transform:`translateX(${dir > 0 ? -18 : 18}%)`}], {duration:260, easing:'cubic-bezier(.3,0,.2,1)', fill:'forwards'}).onfinish = e => { e.target.cancel(); a.inert = false; if (page !== from) a.hidden = true; };
  b.inert = false; fadeIn(b); mv(b, [{transform:`translateX(${dir > 0 ? 22 : -22}%)`}, {transform:'none'}]); enter(b);
}
/* ---- floating navigation: the open page grows a label, and the pill glides to it ---- */
function drawNav(){
  const n = $('#nav'); if (!n.children.length) { n.innerHTML = `<div class="pill"><i class="glide"></i>${PAGES.map(q => `<button data-go="${q[0]}" aria-label="${q[1]}">${ic(q[2])}<span>${q[1]}</span></button>`).join('')}<button class="new" data-newpost aria-label="New post">${ic('plus')}</button></div>`; if (!still) mv(n.firstElementChild, [{transform:'translateY(110px)'}, {transform:'none'}]); }
  let on; n.querySelectorAll('[data-go]').forEach(b => { if (b.dataset.go === page) { on = b; b.setAttribute('aria-current', 'page'); } else b.removeAttribute('aria-current'); });
  const g = n.querySelector('.glide'), from = g._x, t0 = performance.now(), set = () => { g.style.width = on.offsetWidth + 'px'; g.style.transform = `translateX(${on.offsetLeft}px)`; }; set();
  const f = t => { set(); if (t - t0 < SP.ms + 60 && on.getAttribute('aria-current')) requestAnimationFrame(f); else if (on.getAttribute('aria-current')) g._x = on.offsetLeft; }; requestAnimationFrame(f);
  if (!still && from != null && from !== on.offsetLeft) g.animate([{translate:`${from - on.offsetLeft}px`}, {translate:'0px'}], {duration:SP.ms, easing:SP.ease}); g._x = on.offsetLeft;
}
/* ---- the menu: the app leans aside ---- */
function openMenu(){
  const m = $('#menu'); m.innerHTML = `<button class="shade" data-mx aria-label="Close menu"></button><div class="mlist">${PAGES.map(q => `<button class="mi big" data-go="${q[0]}" data-in>${q[0] === 'projects' ? 'Your projects' : q[1]}</button>`).join('')}<i></i><button class="mi" data-learn data-in>Learn Kainchi<small>${lesson.note()}</small></button><button class="mi" data-bopen data-in>Photo bucket<small>${bucket.length ? bucket.length + ' waiting' : 'Empty'}</small></button><button class="mi" data-looks data-in>Appearance<small>${lookOf('color')[1]}</small></button><button class="mi" data-credits data-in>Photo credits</button>${COUNT.on() ? '<button class="mi" data-privacy data-in>Privacy</button>' : ''}${GET ? `<button class="mi" data-getapp data-in>${GET.ios ? 'Add to Home Screen' : 'Android app'}<small>${GET.ios || 'Free'}</small></button>` : ''}</div>`;
  m.hidden = false; $('#world').inert = true; document.body.classList.add('leaning'); enter(m); m.querySelector('.mi').focus({preventScroll:true});
}
function closeMenu(){ if (!document.body.classList.contains('leaning')) return; document.body.classList.remove('leaning'); $('#world').inert = false; const m = $('#menu'); setTimeout(() => { if (!document.body.classList.contains('leaning')) m.hidden = true; }, still ? 0 : 400); }
/* ---- appearance: every choice shows at once, on the whole app ---- */
function openLooks(){
  const pick = (k, face) => LOOKS[k].map(([v, name]) => `<button class="look" role="radio" data-look="${k}" data-to="${v}"><span data-${k}="${v}">${face}</span><small${k === 'letters' ? ` data-letters="${v}"` : ''}>${name}</small></button>`).join('');
  const group = (k, name, cls, html) => `<div class="lbl">${name}<small data-note="${k}"></small></div><div class="${cls}" role="radiogroup" aria-label="${name}">${html}</div>`;
  const m = modal(`<div class="sheet"><h3 class="xl">Appearance</h3><p class="note">Changes the app on this device. Your designs stay as they are.</p>
    ${group('color', 'Colors', 'looks', pick('color', '<svg viewBox="4 6 16 12" aria-hidden="true"><path d="M4.5 6.500H13L10 15.500H4.500z"/><path d="M14.600 8.500h4.900v9h-7.900z"/></svg>'))}
    ${group('letters', 'Lettering', 'looks', pick('letters', 'Aa'))}
    ${group('motion', 'Animation', 'feel', LOOKS.motion.map(([v, name]) => `<button role="radio" data-look="motion" data-to="${v}">${name}</button>`).join(''))}
    <button class="btn p done" data-x="close">Done</button></div>`);
  const mark = () => { for (const k in look) { m.querySelector(`[data-note="${k}"]`).textContent = k === 'motion' && still ? 'Off in your device settings' : lookOf(k)[2]; m.querySelectorAll(`[data-look="${k}"]`).forEach(b => b.setAttribute('aria-checked', b.dataset.to === look[k])); } m.querySelector('.feel').style.setProperty('--i', LOOKS.motion.indexOf(lookOf('motion'))); };
  mark();
  m.onclick = ev => { if (ev.target === m || ev.target.closest('[data-x]')) return closeModal(); const b = ev.target.closest('[data-look]'); if (!b || look[b.dataset.look] === b.dataset.to) return;
    look[b.dataset.look] = b.dataset.to; try { localStorage.setItem('kainchi-look', JSON.stringify(look)); } catch (e) {}
    const change = () => { applyLook(); mark(); drawNav(); };
    if (still || b.dataset.look === 'motion' || !document.startViewTransition) change(); else document.startViewTransition(change); };
}
const CREDITS = `<div class="sheet"><h3>Photo credits</h3><p class="note">Sample photos by Ed Webster, kevincure, Luxorcism, Kathryn Decker, krheesy, Tom Thai, Elliott Brown, Brian Teutsch, Emily Bergquist and Toomore Chiang, cropped, CC BY 2.0. <a href="https://github.com/cddharthsingh/Kainchi/blob/main/samples/CREDITS.md">See each photo</a></p><div class="row two"><span></span><button class="btn p" data-x="close">Close</button></div></div>`;
/* ---- counting: how many people use Kainchi ----
   COUNT.name is the GoatCounter account (https://NAME.goatcounter.com). While it is empty, nothing is counted or sent.
   Only the name of what happened is sent, never photos, designs or an ID: whether someone is new, or already counted today, is kept on their own device.
   Only the live site counts, so copies and local work stay out of the numbers. */
const COUNT = {name:'kainchi', host:'cddharthsingh.github.io', on(){ return !!this.name && location.host === this.host && !navigator.webdriver; }};
// e: an event, not a page. ns: count every one, as people on the same mobile network can look alike
function count(what, more = {}){
  if (!COUNT.on()) return Promise.resolve(false);
  return new Promise(r => { const i = new Image(); i.onload = () => r(true); i.onerror = () => r(false); i.src = `https://${COUNT.name}.goatcounter.com/count?` + new URLSearchParams({p:what, e:'true', ns:'true', ...more, rnd:uid()}); });
}
// at most once for each value kept under a key. Offline it is not marked, so it is tried again the next time
async function countOnce(what, key, v){ try { if (localStorage.getItem(key) === v) return; if (await count(what)) localStorage.setItem(key, v); } catch (e) {} }
const countDay = () => { const d = new Date(); return countOnce('web: used today', 'kainchi-counted-day', [d.getFullYear(), d.getMonth() + 1, d.getDate()].join('-')); };
function countOpen(){
  if (!COUNT.on()) return;
  count('/', {e:'false', ns:'false', t:'Kainchi on the web', r:document.referrer, q:location.search});
  countOnce('web: new person', 'kainchi-counted', '1'); countDay();
}
const PRIVACY = `<div class="sheet"><h3>Privacy</h3><p class="note">Your photos and projects stay on this device.</p><p class="note">Kainchi counts how many people open it, save a post or download the Android app. It sends no name, no photo and no ID. <a href="https://www.goatcounter.com/help/privacy" target="_blank" rel="noopener">GoatCounter</a> keeps the count, along with the country, language, browser, system and the site people came from.</p><div class="row two"><span></span><button class="btn p" data-x="close">Close</button></div></div>`;
document.addEventListener('click', ev => { if (ev.target.closest('a[download="Kainchi.apk"]')) count('web: Android app downloaded'); }, true);
document.addEventListener('visibilitychange', () => { if (!document.hidden) countDay(); });
countOpen();
/* ---- getting the app: phones and tablets that open the page in a browser are offered the real thing ----
   Android gets the app itself, from download/Kainchi.apk. On a new version, replace that file and the size here.
   iPhone and iPad get the steps for the Home Screen. Kept out of the way while body has the class "touring". */
const APK = {url:'download/Kainchi.apk', mb:39};
const GET = (() => {
  const ua = navigator.userAgent, mac = /Macintosh/.test(ua) && navigator.maxTouchPoints > 1;   // iPads, and iPhones asking for the desktop site, say they are a Mac
  const ios = /iPad/.test(ua) || mac && Math.min(screen.width, screen.height) >= 600 ? 'iPad' : /iPhone|iPod/.test(ua) || mac ? 'iPhone' : '', droid = /Android (\d+)/.exec(ua);
  const added = navigator.standalone === true || matchMedia('(display-mode:standalone)').matches;
  if (ios ? added : !droid || +droid[1] < 10) return null;
  // Instagram and others open links in a browser of their own, which can neither download nor add to the Home Screen
  const inside = ios ? !/Safari\//.test(ua) || /GSA\//.test(ua) : /; wv\)|Instagram|FBA[NV]|FB_IAB/.test(ua);
  const browser = /CriOS/.test(ua) ? 'chrome' : /FxiOS|EdgiOS|OPiOS|OPT\/|DuckDuckGo|Brave/.test(ua) ? 'other' : 'safari';
  return {ios, added, inside, browser, v:+(/Version\/(\d+)/.exec(ua) || [])[1] || 0};
})();
const later = days => { try { localStorage.setItem('kainchi-install', Date.now() + days * 864e5); } catch (e) {} };
function hideInstall(){
  const b = $('#getapp'), h = $('#home'); if (!b) return; const far = h.offsetTop; b.remove(); if (P) return;
  flow.run && flow.run(); if (!still && far) mv(h, [{transform:`translateY(${far}px)`}, {transform:'none'}]);
}
function showInstall(){
  let till = 0; try { till = +localStorage.getItem('kainchi-install') || 0; } catch (e) {}
  if (!GET || GET.added || Date.now() < till) return;
  const b = document.createElement('aside'), {ios, inside} = GET; b.id = 'getapp'; b.setAttribute('aria-label', 'Get the app');
  b.innerHTML = `<img src="icon-192.png" alt="" width="44" height="44"><p><b>${ios ? 'Kainchi on ' + ios : 'Kainchi for Android'}</b><small>${ios ? 'Add to Home Screen' : `The full app, ${APK.mb} MB`}</small></p>
    ${ios || inside ? `<button class="btn s p" data-getapp>${ios ? 'See how' : 'Download'}</button>` : `<a class="btn s p" href="${APK.url}" download="Kainchi.apk">Download</a>`}<button class="ib" data-x aria-label="Not now">${ic('x', 20)}</button>`;
  b.onclick = ev => { if (ev.target.closest('[data-x]')) { later(14); hideInstall(); } else if (ev.target.closest('a')) { later(60); openInstall(true); } };
  $('#home').before(b); if (!still) { mv(b, [{transform:'translateY(-90px)'}, {transform:'none'}]); fadeIn(b); }
}
async function openInstall(started){
  const {ios, inside, browser, v} = GET, kept = ((await dbAll()) || []).filter(p => !p.own).length, tap = (html, cls = '') => `<span class="tap ${cls}">${html}</span>`, site = `<span class="addr">${esc(location.host)}</span>`;
  const icon = '<img src="icon-192.png" alt="" width="40" height="40">', where = ios ? 'Safari' : 'your browser';
  const step = (pic, name, note) => `<li data-in><div class="pic" aria-hidden="true">${pic}</div><b>${name}</b><small>${note}</small></li>`;
  let title, note, steps, foot = '<button class="btn p" data-x="close">Got it</button>', last = '';
  if (inside) {
    title = `First, open this page in ${where}`; note = `This is another app’s own browser, and it can’t ${ios ? 'add Kainchi to your Home Screen' : 'install Kainchi'}.`;
    steps = step(`<span class="addr">Kainchi</span>${tap(ic('dots'))}`, 'Tap the three dots', 'They are usually at the top right.')
      + step(tap(`Open in ${ios ? 'Safari' : 'browser'}${ic('share', 19)}`, 'wide'), `Choose to open it in ${where}`, 'The words differ from app to app. Kainchi then shows you the next step.');
    foot = '<button class="btn" data-x="close">Close</button><button class="btn p" data-copy>Copy the link</button>';
  } else if (ios) {
    title = `Add Kainchi to your ${ios}`; note = 'It opens full screen, like your other apps.';
    const share = tap(ic('share')), q = s => `<span class="dim">${ic(s, 20)}</span>`;
    steps = (browser === 'chrome' ? step(`<span class="addr in">${esc(location.host)}${share}</span>`, 'Tap Share', 'It is at the end of the address bar.')
      : browser === 'other' ? step(`${site}${tap(ic('dots'))}${share}`, 'Tap Share', 'Look in the address bar, or in the browser menu.')
      : ios === 'iPad' ? step(`${site}${share}${q('plus')}${q('copy')}`, 'Tap Share', 'It is at the top right. If you don’t see it, tap the three dots first.')
      : v >= 26 || !v ? step(`${site}${tap(ic('dots'))}<span class="then">then</span>${share}`, 'Tap the three dots, then Share', 'If Share is already on the bar, tap it right away.')
      : step(`${q('back')}<span class="dim flip">${ic('back', 20)}</span>${share}${q('tpl')}${q('copy')}`, 'Tap Share', 'It is in the middle of the bar at the bottom.'))
      + step(tap(`Add to Home Screen${ic('addsq', 21)}`, 'wide'), 'Choose Add to Home Screen', 'Scroll down the list. It may be under View More.')
      + step(`${icon}<span class="nm">Kainchi</span>${tap('Add', 'word')}`, 'Tap Add', 'If you see Open as Web App, leave it on.');
    last = kept ? 'Projects you already made here stay in this browser, so finish those here.' : 'Start your posts from there. Projects made in the browser don’t move over.';
  } else {
    title = started ? 'Kainchi is downloading' : 'Kainchi for Android'; note = started ? 'When it finishes, three taps put it on your phone.' : `The full app, free, ${APK.mb} MB. It needs Android 10 or newer.`;
    steps = step(`${icon}<span class="nm">Kainchi.apk</span>${tap('Open', 'word')}`, 'Open the download', 'It is in your notifications, or in Downloads.')
      + step(`<span class="nm">Allow from this source</span>${tap('<i></i>', 'sw1')}`, 'Allow your browser to install it', 'Android asks once, because Kainchi is not on the Play Store.')
      + step(`${icon}<span class="nm">Kainchi</span>${tap('Install', 'word')}`, 'Tap Install', 'If Play Protect offers to scan the app, let it.');
    last = kept ? 'Projects you already made here stay in this browser, so finish those here.' : '';
    foot = started ? foot : `<button class="btn" data-x="close">Not now</button><a class="btn p" href="${APK.url}" download="Kainchi.apk">Download</a>`;
  }
  const m = modal(`<div class="sheet getsheet"><h3>${title}</h3><p class="note">${note}</p><ol class="how">${steps}</ol>${last ? `<p class="note">${last}</p>` : ''}<div class="row ${/<\/button><|<\/button>\s*<a/.test(foot) ? 'two' : ''}">${foot}</div></div>`); enter(m);
  m.onclick = async ev => {
    if (ev.target.closest('a')) { later(60); hideInstall(); setTimeout(() => openInstall(true), 300); return; }
    if (ev.target.closest('[data-copy]')) { try { await navigator.clipboard.writeText(location.href.split('#')[0]); toast(`Link copied. Paste it in ${where}.`); } catch (e) { toast('Copying is blocked here. Use the three dots instead.'); } return; }
    if (ev.target === m || ev.target.closest('[data-x]')) { closeModal(); if (!inside) { later(started ? 60 : 14); hideInstall(); } }
  };
}
if (GET && !GET.ios) window.addEventListener('beforeinstallprompt', ev => ev.preventDefault());   // one offer at a time: ours is the Android app
showInstall();
/* ---- new post ---- */
function newPost(){
  const m = modal(`<div class="sheet"><h3 class="xl">New post</h3><div class="starts" id="starts" role="radiogroup" aria-label="Slide shape"></div><div class="row two"><button class="btn" data-new>Start blank</button><button class="btn p" data-newphotos>Choose photos</button></div><p class="note mid">Your photos never leave this device.</p></div>`); drawShapes();
  m.onclick = ev => { const b = ev.target.closest('button'), d = b && b.dataset; if (ev.target === m) return closeModal(); if (!b) return;
    if (d.shape) { shape = d.shape; drawShapes(); $(`#starts [data-shape="${shape}"]`).focus({preventScroll:true}); }
    if ('new' in d) { closeModal(); openProject(newProject(shape), true); }
    // photos first: the new project gets a slide for each one, as with the bucket
    if ('newphotos' in d) { closeModal(); openProject(newProject(shape), true); pickPhotos('fresh'); } };
}
const cover = p => p.thumb && p.thumb.startsWith('data:image/') ? p.thumb : '';
const meta = p => `${p.n} ${p.n > 1 ? 'slides' : 'slide'}, ${ago(p.updated)}`;
/* ---- a template before it is used: the whole strip on top, and one slide at a time below, swiped like a post ---- */
function previewTemplate(t, format, n, use, replaces, edit){
  const f = FORMATS[format], ar = f.w / f.h, one = n < 2;
  const m = modal(`<div class="sheet full tpv" style="--ar:${ar};--n:${n}"><div class="bar"><button class="ib" data-x="back" aria-label="Go back">${ic('back')}</button><div><h3>${esc(t.name)}</h3><small>${esc(t.sub)}</small></div>${edit ? `<button class="ib" data-x="edit" aria-label="Edit template" title="Edit" style="margin-left:auto">${ic('pencil')}</button><button class="ib" data-x="del" aria-label="Delete template" title="Delete">${ic('trash')}</button>` : ''}</div>
    <div class="whole"${one ? ' hidden' : ''}><button class="clip" aria-label="The whole template, ${n} slides"><img alt="" draggable="false">${Array.from({length:n - 1}, (_, i) => `<i style="left:${(i + 1) / n * 100}%"></i>`).join('')}<b></b></button></div>
    <div class="stagep"><button class="ib" data-step="-1" aria-label="Previous slide">${ic('back')}</button><div class="win"><div class="pages" tabindex="0" aria-label="Slides">${Array.from({length:n}, (_, i) => `<div role="img" aria-label="Slide ${i + 1}" style="background-position:${n > 1 ? i / (n - 1) * 100 : 0}% 0"></div>`).join('')}</div>${one ? '' : `<span class="cnt">1/${n}</span>`}</div><button class="ib" data-step="1" aria-label="Next slide">${ic('back')}</button></div>
    <div class="pdots" aria-hidden="true">${one ? '' : Array.from({length:n}, (_, i) => `<i${i ? '' : ' class="on"'}></i>`).join('')}</div>
    <div class="foot">${replaces ? '<p class="note mid">This replaces your current design. You can undo it.</p>' : ''}<div class="row two"><button class="btn" data-x="back">Go back</button><button class="btn p" data-x="use">Use template</button></div></div></div>`);
  const pages = m.querySelector('.pages'), whole = m.querySelector('.whole'), clip = whole.querySelector('.clip'), mark = clip.querySelector('b'), dots = m.querySelectorAll('.pdots i'), cnt = m.querySelector('.cnt'); let at = 0;
  stripOf(t, format, n).then(u => { if (!pages.isConnected) return; const im = clip.querySelector('img'); im.src = u; pages.style.setProperty('--strip', `url("${u}")`); if (!still) { fadeIn(im, 240); fadeIn(pages, 240); } });
  const to = i => pages.scrollTo({left:clamp(i, 0, n - 1) * pages.clientWidth, behavior:still ? 'auto' : 'smooth'});
  pages.onscroll = () => { const v = pages.scrollLeft / pages.clientWidth, i = clamp(Math.round(v), 0, n - 1); mark.style.transform = `translateX(${v * 100}%)`;
    const w = clip.offsetWidth / n, x = v * w; if (clip.offsetWidth > whole.clientWidth) whole.scrollLeft = x - (whole.clientWidth - w) / 2;
    if (i !== at) { dots[at].classList.remove('on'); dots[i].classList.add('on'); at = i; cnt.textContent = `${i + 1}/${n}`; } };
  pages.onkeydown = ev => { if (ev.key === 'ArrowRight' || ev.key === 'ArrowLeft') { ev.preventDefault(); to(at + (ev.key === 'ArrowRight' ? 1 : -1)); } };
  m.onclick = ev => { const x = ev.target.closest('[data-x]'), s = ev.target.closest('[data-step]');
    if (s) return to(at + +s.dataset.step);
    if (ev.target.closest('.clip')) { const r = clip.getBoundingClientRect(); return to(Math.floor((ev.clientX - r.left) / r.width * n)); }
    if (!x) return; if (x.dataset.x === 'back') return closeModal(); if (x.dataset.x === 'del') return askDelete(t.own.id, 'template'); (x.dataset.x === 'edit' ? edit : use)(whole); closeModal(true); };
  pages.focus({preventScroll:true});
}
async function showHome(){
  const back = !!P; if (P && P.fresh && !P.els.length && !hist.length) await dbDel(P.id); else if (P) await saveNow();   // a template that was never started is not kept
  P = null; sel = null; tab = null; cropMode = false; $('#editor').hidden = true; $('#home').hidden = false; $('#nav').classList.remove('off');
  showBucket(); loadBucket().then(() => { if (!P) showBucket(); });
  if (!$('#flow').children.length) buildHome(); else if (page === 'home') flow.run(); drawNav();
  if (back && !still) { const h = $('#home'); fadeIn(h, 260); mv(h, [{transform:'scale(.965)'}, {transform:'none'}]); }
  const every = (await dbAll()) || [], was = mine.map(t => t.k + t.own.updated).join(); if (P) return; await loadMine(every); if ($('#wall').children.length && was !== mine.map(t => t.k + t.own.updated).join()) drawWall();
  const all = every.filter(p => !p.own).sort((a, b) => b.updated - a.updated), had = $('#projects').children.length; if (P) return;
  made = every.length; showPill(); $('#recent').hidden = !all.length; $('#welcome').hidden = !!all.length; $('#noproj').hidden = !!all.length;
  $('#shelf').innerHTML = all.slice(0, 5).map(p => `<button class="tile" data-open="${esc(p.id)}"><span class="clip" data-pan="70"><img alt="" src="${cover(p)}"></span><b>${esc(p.name)}</b><small>${meta(p)}</small></button>`).join('');
  $('#projects').innerHTML = all.map(p => `<article class="pstrip" data-in><div class="prow"><h2>${esc(p.name)}</h2><small>${meta(p)}</small><button class="ib" data-astpl="${esc(p.id)}" aria-label="Save ${esc(p.name)} as a template" title="Save as template">${ic('tplplus', 20)}</button><button class="ib" data-delp="${esc(p.id)}" aria-label="Delete ${esc(p.name)}">${ic('trash', 20)}</button></div><div class="px"><button data-open="${esc(p.id)}" aria-label="Open ${esc(p.name)}"><img alt="" src="${cover(p)}"></button></div></article>`).join('');
  if (page === 'projects' && !had) enter($('#projects'));
  document.querySelectorAll('#shelf img').forEach(im => im.decode().then(() => pan(im.closest('[data-pan]')), () => {}));
  if (!all.length && !$('#heroStrip canvas')) { await samplesReady; const c = document.createElement('canvas'), k = .6; c.width = 4320 * k; c.height = 1350 * k; const x = c.getContext('2d'); x.scale(k, k); for (const [n, l, t, w, h] of HERO) { x.save(); x.translate(l + w / 2, t + h / 2); drawImg(x, frame(0, 0, w, h, {demo:n, own:true}), 'sample'); x.restore(); } $('#heroStrip').prepend(c); }
}
function ago(t){ const m = Math.round((Date.now() - t) / 6e4); return m < 1 ? 'just now' : m < 60 ? `${m} min ago` : m < 1440 ? `${Math.round(m / 60)} h ago` : new Date(t).toLocaleDateString(undefined, {day:'numeric', month:'long'}); }
// Carries the tapped picture into the editor, where it becomes the canvas.
async function fly(from, start){
  const im = from.querySelector('img'), src = im && im.src, a = im && im.getBoundingClientRect(), box = (from.querySelector('.clip') || from).getBoundingClientRect(), c = a && {t:Math.max(0, box.top - a.top), r:Math.max(0, a.right - box.right), b:Math.max(0, a.bottom - box.bottom), l:Math.max(0, box.left - a.left)}, rad = getComputedStyle(from.querySelector('.clip') || from).borderRadius;
  start(); if (still || !src || !a.width) return; stage.style.opacity = 0; await frames(); await frames(); if (!P) { stage.style.opacity = ''; return; }
  const s = stage.getBoundingClientRect(), to = {x:s.left + view.ox, y:s.top + view.oy, w:TW() * view.z, h:H() * view.z}, g = document.createElement('img'); g.className = 'fly'; g.src = src; g.style.cssText = `left:${to.x}px;top:${to.y}px;width:${to.w}px;height:${to.h}px`; document.body.append(g);
  const k = a.height / to.h; g.animate([{transform:`translate(${a.left - to.x}px,${a.top - to.y}px) scale(${a.width / to.w},${k})`}, {transform:'none'}], {duration:SP.ms, easing:SP.ease, fill:'both'});
  g.animate([{clipPath:`inset(${c.t / k}px ${c.r / k}px ${c.b / k}px ${c.l / k}px round ${rad})`}, {clipPath:'inset(0px 0px 0px 0px round 0px)'}], {duration:300, easing:'cubic-bezier(.2,0,0,1)', fill:'both'});
  setTimeout(() => { stage.style.opacity = ''; fadeIn(stage, 200); g.animate([{opacity:1}, {opacity:0}], {duration:240, fill:'forwards'}).onfinish = () => g.remove(); }, SP.ms * .7);
}
document.addEventListener('click', async ev => {
  const b = ev.target.closest('button'); if (!b || b.closest('#editor')) return; const d = b.dataset;
  if ('menu' in d) return openMenu();
  if (b.closest('#menu')) closeMenu();
  if (d.go) return go(d.go);
  if (d.flow) return flow.by(+d.flow);
  if ('newpost' in d) return newPost();
  if ('learn' in d) return lesson.begin();
  if ('credits' in d || 'privacy' in d) { const m = modal('privacy' in d ? PRIVACY : CREDITS); m.onclick = e => { if (e.target === m || e.target.closest('[data-x]')) closeModal(); }; return; }
  if ('looks' in d) return openLooks();
  if ('getapp' in d) return openInstall();
  if ('newtpl' in d) return newTemplate();
  if (d.astpl) { const p = await dbGet(d.astpl); if (p) saveTpl(p, q => { wallCat = 'yours'; drawCats(); drawWall(); go('templates'); toast(`${q.name} is ready to use`); }); return; }
  if (d.htpl) { const t = findT(d.htpl); if (t.own) return previewTemplate(t, t.own.format, t.own.n, el => fly(el, () => { const p = Object.assign(newProject(t.own.format), fromOwn(t.own), {name:t.name}); openProject(p, true); if (p.els.some(e => e.t === 'img' && !e.src)) toast('Tap a photo to put yours in its place'); }), false, el => fly(el, () => openProject(clone(t.own)))); return previewTemplate(t, 'portrait', t.n || 4, el => fly(el, () => { const p = newProject('portrait'); p.name = t.name; p.n = t.n || 4; openProject(p, true); applyTemplate2(t, true); })); }
  if (d.hcat) { wallCat = d.hcat; document.querySelectorAll('#cats .chip').forEach(x => x.classList.toggle('on', x === b)); drawWall(); enter($('#wall')); return; }
  if (d.open) { const p = await dbGet(d.open); if (p) fly(b, () => openProject(p)); return; }
  if (d.delp) askDelete(d.delp);
});
let wallN = innerWidth; window.addEventListener('resize', () => { if (P) return; drawNav(); flow.run && flow.run(); if (wallN !== innerWidth && $('#wall').children.length) { wallN = innerWidth; if (!wallWide || !WIDE.matches) drawWall(); } });
document.addEventListener('keydown', ev => { if (ev.key === 'Escape' && !P) { closeMenu(); closeModal(); } });
function askDelete(id, what = 'project'){
  const m = modal(`<div class="sheet"><h3>Delete this ${what}?</h3><p class="note">It will be removed from this device. This can't be undone.</p><div class="row two"><button class="btn" data-x="no">Keep it</button><button class="btn p" data-x="yes">Delete</button></div></div>`);
  m.onclick = async ev => { const x = ev.target.closest('[data-x]'); if (ev.target === m || x) { closeModal(); if (x && x.dataset.x === 'yes') { await dbDel(id); showHome(); } } };
}
function openProject(p, isNew){ startClosed = false; railKey = ''; closeMenu();
  P = p; P.els = P.els || []; P.assets = P.assets || {}; sel = null; cropMode = false; hist = []; fut = []; lastSnap = snap(); lastFit = '';
  for (const k of Object.keys(imgs)) delete imgs[k]; fcache.clear();
  Object.keys(P.assets).forEach(loadImg);
  $('#home').hidden = true; $('#nav').classList.add('off'); $('#editor').hidden = false; nameShown();
  tab = null; sheet = 'half'; $('#panel').innerHTML = ''; tryKey = '';
  undoBtns(); showPanel(); resize(); requestAnimationFrame(() => { if (P) { fitIfNeeded(); showPanel(); } });
  if (!still) [['.top', -30], ['.rail', 30], ['#dock', 60]].forEach(([q, y]) => { mv($(q), [{transform:`translateY(${y}px)`}, {transform:'none'}], {delay:90}); fadeIn($(q), 240, 90); });
  if (isNew) saveNow();
}

/* ================= Wiring ================= */
let toastT; function toast(msg){ hideHint(); let t = $('.toast'); const up = t && !t.hidden; if (!t) { t = document.createElement('div'); t.className = 'toast'; t.setAttribute('role', 'status'); document.body.appendChild(t); } t.textContent = msg; t.hidden = false; if (!up) { mv(t, [{transform:'translate(-50%,-30px) scale(.8)'}, {transform:'translate(-50%,0)'}]); fadeIn(t, 180); } clearTimeout(toastT); toastT = setTimeout(() => t.hidden = true, 2600); }
$('#startcard').innerHTML = `<div class="ph"><h3>Start with</h3><button class="ib" data-sc="close" aria-label="Close and start from scratch" title="Start from scratch">${ic('x', 20)}</button></div>` +
  [['photo','photo','Your photos','Choose them, then place them'],['tpl','tpl','A template','A finished design to fill'],['layout','layout','A photo grid','On one slide or across them all']].map(([k, i, t, d]) => `<button class="o" data-sc="${k}">${ic(i)}<span><b>${t}</b><small>${d}</small></span></button>`).join('');
$('#startcard').addEventListener('click', ev => { const b = ev.target.closest('[data-sc]'); if (!b) return; const k = b.dataset.sc; if (k === 'close') { startClosed = true; dirty(); return; } if (k === 'photo') return pickPhotos(); tab = k; sel = null; showPanel(); });
$('#bHome').onclick = showHome; $('#bUndo').onclick = undo; $('#bRedo').onclick = redo; $('#bExport').onclick = finish; $('#bPreview').onclick = openPreview;
/* Renaming: the name becomes a field with Save beside it. Tapping elsewhere keeps the new name too; Cancel and Escape bring the old one back. */
function nameShown(){ $('#pshow span').textContent = P.name; $('#bExport').textContent = P.own ? 'Save' : 'Export'; $('#pshow').setAttribute('aria-label', P.own ? 'Rename template' : 'Rename project'); $('#pform').hidden = true; $('.top').classList.remove('naming'); }
function rename(){ const i = $('#pname'), f = $('#pform'); i.value = P.name; f.hidden = false; $('.top').classList.add('naming'); if (!still) mv(f, [{transform:'scale(.96)'}, {transform:'none'}]); fadeIn(f, 160); i.focus(); i.select(); }
function nameDone(keep){
  if ($('#pform').hidden || !P) return; const n = $('#pname').value.trim(), changed = keep && n && n !== P.name; if (changed) { P.name = n; saveNow(); }
  nameShown(); $('#pname').blur(); if (changed) toast(`Saved as ${n}`);
}
$('#pshow').onclick = rename; $('#pform').onsubmit = ev => { ev.preventDefault(); nameDone(true); $('#pshow').focus({preventScroll:true}); };
$('#pcancel').onpointerdown = ev => ev.preventDefault(); $('#pcancel').onclick = () => nameDone(false);
$('#pname').addEventListener('keydown', ev => { if (ev.key === 'Escape') { ev.stopPropagation(); nameDone(false); } });
$('#pname').addEventListener('blur', ev => { if (!$('#pform').contains(ev.relatedTarget)) nameDone(true); });
$('#nFit').onclick = () => glideTo('all'); $('#nAdd').onclick = addSlideEnd; $('#nArr').onclick = openArrange; $('#nDel').onclick = () => { const s = curSlide(); removeSlide(s); toast(`Slide ${s + 1} deleted. Its content stayed on the canvas.`); };
document.addEventListener('keydown', ev => {
  if (!P || $('#editor').hidden) return;
  if (ev.key === 'Escape') { if (!$('#modal').hidden) return closeModal(); if (cropMode) return setCrop(false); return select(null); }
  if (/input|textarea|select/i.test(document.activeElement.tagName) || !$('#modal').hidden) return;
  const e = selEl(), mod = ev.ctrlKey || ev.metaKey;
  if (mod && ev.key.toLowerCase() === 'z') { ev.preventDefault(); ev.shiftKey ? redo() : undo(); }
  else if (mod && ev.key.toLowerCase() === 'y') { ev.preventDefault(); redo(); }
  else if (mod && ev.key.toLowerCase() === 'd' && e) { ev.preventDefault(); dup(); }
  else if ((ev.key === 'Delete' || ev.key === 'Backspace') && e) { ev.preventDefault(); del(); }
  else if (e && ev.key.startsWith('Arrow')) { ev.preventDefault(); const s = ev.shiftKey ? 20 : 2; e.x += ev.key === 'ArrowLeft' ? -s : ev.key === 'ArrowRight' ? s : 0; e.y += ev.key === 'ArrowUp' ? -s : ev.key === 'ArrowDown' ? s : 0; dirty(); save(); clearTimeout(keyT); keyT = setTimeout(commit, 400); }
  else if (!e && ev.key === 'ArrowRight') glideTo(Math.min(P.n - 1, curSlide() + 1));
  else if (!e && ev.key === 'ArrowLeft') glideTo(Math.max(0, curSlide() - 1));
});
let keyT;
document.fonts && document.fonts.addEventListener && document.fonts.addEventListener('loadingdone', () => { dirty(); for (const k in tplCache) delete tplCache[k]; if (!P) drawNav(); if (tab === 'tpl' && !sel && P) showPanel(); });
window.addEventListener('pagehide', () => { if (P) saveNow(); });
document.addEventListener('visibilitychange', () => { if (document.hidden && P) saveNow(); });
// drop photos onto the canvas
stage.addEventListener('dragover', ev => ev.preventDefault());
stage.addEventListener('drop', async ev => { ev.preventDefault(); const fs = [...ev.dataTransfer.files].filter(f => f.type.startsWith('image/')); if (!fs.length) return; const dt = new DataTransfer(); fs.forEach(f => dt.items.add(f)); $('#file').files = dt.files; $('#file').dispatchEvent(new Event('change')); });
if ('serviceWorker' in navigator && location.protocol === 'https:' && !/claude|claudeusercontent/.test(location.host)) { navigator.serviceWorker.register('sw.js').catch(() => {}); }

/* ---- learning by making: tour.js runs the real app, and this is what it may look at and do ---- */
let made = 9;   // how much has been made on this device
const lesson = kainchiTour({get P(){ return P; }, get W(){ return W(); }, get tab(){ return tab; }, get drag(){ return !!drag; }, view, still, modal, toast, blank:() => !made && !bucket.length, few:() => made < 2,
  stage:() => { const r = stage.getBoundingClientRect(); return {x:r.left, y:r.top, w:r.width, h:r.height}; },
  rest(id){ tab = null; cropMode = false; if (id) { sheet = 'min'; select(id); } else { sheet = 'half'; select(null); } if (!autoFit || typeof fitArg === 'function') glideTo(); },
  // takes hold of an element, with the panel out of the way and the cut beside it in the middle of the screen
  hold(id, seam){ tab = null; sheet = 'min'; select(id); glide(() => fitView(() => { const sw = stage.clientWidth, sh = stage.clientHeight; view.z = Math.max(.02, Math.min((sh - 44) / H(), (sw - 32) / (W() * 1.5))); view.ox = sw * .6 - seam * view.z; view.oy = (sh - H() * view.z) * .42; })); },
  // the middle of the photo inside its frame, where the plus is
  mid(e){ const b = frameBox(e), r = rot(b.x || 0, b.y || 0, e.r || 0), c = stage.getBoundingClientRect(); return {x:c.left + view.ox + (e.x + e.w / 2 + r.x) * view.z, y:c.top + view.oy + (e.y + e.h / 2 + r.y) * view.z, w:0, h:0}; },
  uncrop(){ if (cropMode) setCrop(false); },
  // every empty frame gets the picture it already shows
  async samples(){ const p = P, got = {}, es = P.els.filter(e => e.t === 'img' && !e.src); try { for (const e of es) { const n = e.w > e.h * 2.2 ? 'beach' : e.demo || SAMPLES[0]; got[n] = got[n] || (await importFile(new File([await (await fetch(`samples/trip/${n}.jpg`)).blob()], n + '.jpg', {type:'image/jpeg'}))).id; e.to = got[n]; if (P !== p) return; } } catch (x) { toast('Those photos could not be read'); }
    for (const e of es) { if (e.to) e.src = e.to; delete e.to; } importing.clear(); pop(es.map(e => e.id), .92, 60); commit(); showPanel(); dirty(); },
  gaps:() => P.els.filter(e => e.t === 'img' && !e.src).length,
  spare:() => P.els.some(e => e.t === 'img' && !e.src) && trayPhotos().some(id => !uses(id)),
  shut:() => closeModal(), home:() => { closeModal(true); showHome(); }, front(){ closeMenu(); closeModal(); if (page !== 'home') go('home'); pageEl('home').scrollTo({top:0, behavior:still ? 'auto' : 'smooth'}); }, changed:() => { if (!P) showPill(); },
  fade:fadeIn, rise:el => mv(el, [{transform:mobile() ? 'translateY(102%)' : 'translateY(40px) scale(.96)'}, {transform:'none'}])});

window.__k = {lesson, view, get P(){ return P; }, openProject, newProject, applyTemplate2, TEMPLATES, renderSlides, applyLayout, addText, select, stripOf, get mine(){ return mine; }};
showHome().then(() => setTimeout(() => { if (!P && page === 'home' && $('#modal').hidden && !document.body.classList.contains('leaning')) lesson.greet(); }, 900)); onShare();
}
