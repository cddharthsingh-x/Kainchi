// Offline cache: app shell first, network updates it in the background.
const C = 'kainchi-v23';
// The cutout tool is big and rarely changes, so it is kept in its own cache and only fetched when first used.
const BIG = 'kainchi-cutout-1', isBig = u => /\/cutout\/.*\.(wasm|tflite)$/.test(new URL(u).pathname);
const SHELL = ['./', 'index.html', 'style.css', 'tour.css', 'app.js', 'tour.js', 'manifest.webmanifest', 'favicon.png', 'icon-192.png', 'icon-512.png', 'icon-maskable-512.png', 'apple-touch-icon.png',
  ...['bodonimoda_400', 'bodonimoda_400i', 'figtree_400', 'figtree_500', 'figtree_600', 'nothingyoucoulddo_400', 'marcellus_400', 'jost_400', 'jost_500', 'jost_600', 'hankengrotesk_300', 'hankengrotesk_400', 'hankengrotesk_500', 'hankengrotesk_600'].map(n => `fonts/${n}.woff2`),
  ...['beach', 'palace', 'salt', 'canal', 'volcano', 'sail', 'latte', 'dunes', 'coast', 'street'].map(n => `samples/trip/${n}.jpg`)];
self.addEventListener('install', e => { e.waitUntil(caches.open(C).then(c => c.addAll(SHELL))); self.skipWaiting(); });
self.addEventListener('activate', e => { e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k !== C && k !== BIG).map(k => caches.delete(k))))); self.clients.claim(); });
// Photos shared to the installed app go into the bucket, then the app opens on it.
const bucketDb = () => new Promise((res, rej) => { const r = indexedDB.open('kainchi-bucket', 1); r.onupgradeneeded = () => r.result.createObjectStore('b', {keyPath:'id', autoIncrement:true}); r.onsuccess = () => res(r.result); r.onerror = () => rej(r.error); });
async function takeShare(req){
  let how = 'shared';
  try {
    const files = (await req.formData()).getAll('photos').filter(f => f instanceof File && f.type.startsWith('image/'));
    if (!files.length) how = 'sharefail';
    const d = await bucketDb();
    await new Promise((res, rej) => { const t = d.transaction('b', 'readwrite'); files.forEach(f => t.objectStore('b').add({photo:new Blob([f], {type:f.type})})); t.oncomplete = res; t.onerror = t.onabort = () => rej(t.error); });
    d.close();
  } catch (e) { how = 'sharefail'; }
  return Response.redirect(new URL('./#' + how, self.registration.scope).href, 303);
}
self.addEventListener('fetch', e => {
  if (e.request.method === 'POST' && e.request.url === new URL('share', self.registration.scope).href) { e.respondWith(takeShare(e.request)); return; }
  if (e.request.method !== 'GET' || e.request.url.endsWith('.apk')) return;   // the Android app is always fetched fresh, never kept
  if (isBig(e.request.url)) {
    e.respondWith(caches.open(BIG).then(async c => { const hit = await c.match(e.request); if (hit) return hit; const r = await fetch(e.request); if (r.ok) c.put(e.request, r.clone()); return r; }));
    return;
  }
  e.respondWith(caches.open(C).then(async c => {
    const hit = await c.match(e.request);
    const net = fetch(e.request).then(r => { if (r.ok && (r.type === 'basic' || r.type === 'cors')) c.put(e.request, r.clone()); return r; }).catch(() => hit);
    return hit || net;
  }));
});
