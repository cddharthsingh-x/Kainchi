// Cuts people out of a photo, on the device. Keep the maths in sync with Cutout.kt in the Android app.
import {loadLiteRt, loadAndCompile, Tensor} from './litert.js';

const N = 256;
const here = f => new URL(f, import.meta.url).href;
let runtime = null, model = null;
// The runtime can only be loaded once, so a failed model download must not load it again.
function load(){
  if (!runtime) { runtime = loadLiteRt(here('litert_wasm_compat_internal.js')); runtime.catch(() => { runtime = null; }); }
  if (!model) { model = runtime.then(() => loadAndCompile(here('model/person.tflite'), {accelerator:'wasm'})); model.catch(() => { model = null; }); }
  return model;
}

function canvas(w, h){ const c = document.createElement('canvas'); c.width = w; c.height = h; return c; }

// How likely each of 256 × 256 cells of the given part of the photo is to be a person.
async function personMask(m, img, x, y, w, h){
  const g = canvas(N, N).getContext('2d', {willReadFrequently:true});
  g.imageSmoothingQuality = 'high'; g.drawImage(img, x, y, w, h, 0, 0, N, N);
  const px = g.getImageData(0, 0, N, N).data, inp = new Float32Array(N * N * 3);
  for (let i = 0, j = 0; i < px.length; i += 4) { inp[j++] = px[i] / 255; inp[j++] = px[i + 1] / 255; inp[j++] = px[i + 2] / 255; }
  const t = new Tensor(inp, [1, N, N, 3]), [o] = await m.run(t);
  const v = o.toTypedArray(), k = v.length / (N * N), out = new Float32Array(N * N);
  for (let i = 0; i < out.length; i++) { // raw scores per class, where class 0 is the background
    let s = 0; for (let c = 1; c < k; c++) s += Math.exp(v[i * k + c] - v[i * k]);
    out[i] = s / (1 + s);
  }
  t.delete(); o.delete();
  return keepPeople(out);
}

// Drops specks far smaller than the biggest shape, which are nearly always mistakes.
function keepPeople(m){
  const lab = new Int32Array(m.length), size = [0], st = [];
  for (let s = 0; s < m.length; s++) {
    if (lab[s] || m[s] <= .3) continue;
    const id = size.length; size.push(0); st.push(s); lab[s] = id;
    while (st.length) {
      const p = st.pop(), x = p % N; size[id]++;
      for (const q of [x > 0 ? p - 1 : -1, x < N - 1 ? p + 1 : -1, p - N, p + N])
        if (q >= 0 && q < m.length && !lab[q] && m[q] > .3) { lab[q] = id; st.push(q); }
    }
  }
  const min = Math.max(...size) * .05, near = new Uint8Array(m.length);
  for (let p = 0; p < m.length; p++) if (lab[p] && size[lab[p]] >= min) {
    const x = p % N, y = p / N | 0;
    for (let b = Math.max(0, y - 2); b <= Math.min(N - 1, y + 2); b++) for (let a = Math.max(0, x - 2); a <= Math.min(N - 1, x + 2); a++) near[b * N + a] = 1;
  }
  return m.map((v, i) => near[i] ? v : 0);
}

function box(m){
  let x0 = N, y0 = N, x1 = 0, y1 = 0, n = 0;
  for (let i = 0; i < m.length; i++) if (m[i] > .5) { const x = i % N, y = i / N | 0; n++; if (x < x0) x0 = x; if (x >= x1) x1 = x + 1; if (y < y0) y0 = y; if (y >= y1) y1 = y + 1; }
  return n < N * N * .003 ? null : {x0, y0, x1, y1};
}

// Bilinear resize of a grid of numbers.
function resize(a, w, h, W, H){
  const o = new Float32Array(W * H);
  for (let y = 0; y < H; y++) {
    const fy = Math.max(0, Math.min(h - 1, (y + .5) * h / H - .5)), y0 = fy | 0, y1 = Math.min(h - 1, y0 + 1), ty = fy - y0;
    for (let x = 0; x < W; x++) {
      const fx = Math.max(0, Math.min(w - 1, (x + .5) * w / W - .5)), x0 = fx | 0, x1 = Math.min(w - 1, x0 + 1), tx = fx - x0;
      o[y * W + x] = (a[y0 * w + x0] * (1 - tx) + a[y0 * w + x1] * tx) * (1 - ty) + (a[y1 * w + x0] * (1 - tx) + a[y1 * w + x1] * tx) * ty;
    }
  }
  return o;
}

// Mean over a (2r + 1) square, edges repeated.
function blur(a, w, h, r){
  const t = new Float32Array(a.length), o = new Float32Array(a.length), k = 2 * r + 1, c = (v, m) => v < 0 ? 0 : v > m ? m : v;
  for (let y = 0; y < h; y++) { let s = 0; for (let i = -r; i <= r; i++) s += a[y * w + c(i, w - 1)];
    for (let x = 0; x < w; x++) { t[y * w + x] = s / k; s += a[y * w + c(x + r + 1, w - 1)] - a[y * w + c(x - r, w - 1)]; } }
  for (let x = 0; x < w; x++) { let s = 0; for (let i = -r; i <= r; i++) s += t[c(i, h - 1) * w + x];
    for (let y = 0; y < h; y++) { o[y * w + x] = s / k; s += t[c(y + r + 1, h - 1) * w + x] - t[c(y - r, h - 1) * w + x]; } }
  return o;
}

// Guided filter: pulls the soft 256 px mask onto the real edges in the photo.
function refine(m, g, w, h){
  const k = Math.min(1, 512 / Math.max(w, h)), lw = Math.max(1, Math.round(w * k)), lh = Math.max(1, Math.round(h * k)), r = 4;
  const I = resize(g, w, h, lw, lh), p = resize(m, N, N, lw, lh), mul = (a, b) => a.map((v, i) => v * b[i]);
  const mi = blur(I, lw, lh, r), mp = blur(p, lw, lh, r), ip = blur(mul(I, p), lw, lh, r), ii = blur(mul(I, I), lw, lh, r);
  const a = new Float32Array(I.length), b = new Float32Array(I.length);
  for (let i = 0; i < a.length; i++) { a[i] = (ip[i] - mi[i] * mp[i]) / (ii[i] - mi[i] * mi[i] + 1e-3); b[i] = mp[i] - a[i] * mi[i]; }
  const A = resize(blur(a, lw, lh, r), lw, lh, w, h), B = resize(blur(b, lw, lh, r), lw, lh, w, h);
  return A.map((v, i) => { const q = Math.max(0, Math.min(1, (v * g[i] + B[i] - .3) / .5)); return q * q * (3 - 2 * q); });
}

/** Returns {canvas, x, y, w, h}: the people in the photo, trimmed, and where they were in it in pixels. Null when nobody is found. */
export async function cutPeople(img){
  const m = await load(), W = img.naturalWidth || img.width, H = img.naturalHeight || img.height;
  const b = box(await personMask(m, img, 0, 0, W, H)); if (!b) return null;
  // look again, closer
  const px = (b.x1 - b.x0) * .12 + 4, py = (b.y1 - b.y0) * .12 + 4;
  const X = Math.floor(Math.max(0, b.x0 - px) / N * W), Y = Math.floor(Math.max(0, b.y0 - py) / N * H);
  const w = Math.floor(Math.min(N, b.x1 + px) / N * W) - X, h = Math.floor(Math.min(N, b.y1 + py) / N * H) - Y;
  const mask = await personMask(m, img, X, Y, w, h);
  const c = canvas(w, h), g = c.getContext('2d', {willReadFrequently:true}); g.drawImage(img, X, Y, w, h, 0, 0, w, h);
  const d = g.getImageData(0, 0, w, h), p = d.data, lum = new Float32Array(w * h);
  for (let i = 0; i < lum.length; i++) lum[i] = (.299 * p[i * 4] + .587 * p[i * 4 + 1] + .114 * p[i * 4 + 2]) / 255;
  const al = refine(mask, lum, w, h);
  let x0 = w, y0 = h, x1 = 0, y1 = 0;
  for (let i = 0; i < al.length; i++) {
    p[i * 4 + 3] = Math.round(p[i * 4 + 3] * al[i]);
    if (p[i * 4 + 3] > 8) { const x = i % w, y = i / w | 0; if (x < x0) x0 = x; if (x >= x1) x1 = x + 1; if (y < y0) y0 = y; if (y >= y1) y1 = y + 1; }
  }
  if (x1 - x0 < 8 || y1 - y0 < 8) return null;
  g.putImageData(d, 0, 0);
  const o = canvas(x1 - x0, y1 - y0); o.getContext('2d').drawImage(c, -x0, -y0);
  return {canvas:o, x:X + x0, y:Y + y0, w:x1 - x0, h:y1 - y0};
}
