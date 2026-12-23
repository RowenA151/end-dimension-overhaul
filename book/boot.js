// Loads the book in three steps: the pages come first (index.html), then the 3D stage with the cover's film, then everything
// else, so that a phone shows the book at once. A page turned to before its film is here shows it as soon as it is.
{
const STAGE = ['https://cdnjs.cloudflare.com/ajax/libs/three.js/r128/three.min.js', 'blocks.js', 'creatures/index.js', 'creatures/glow.js', 'creatures/vanilla.js', 'items3d.js', 'world.js',
  'more/actors.js', 'packs/fresh-moves/player.js', 'more/fresh.js', 'more/trailers.js', 'more/trailers.dragons.js', 'more/trailers.sky.js', 'more/trailers.keeper.js', 'more/places.js', 'more/intro.scenes.js'];
const REST = [...['crawlers', 'wastes', 'grove', 'city', 'water', 'moult', 'bones', 'folk'].map(n => `more/trailers.${n}.js`),
  ...['entry', 'dragon', 'network', 'cities', 'living', 'lore', 'wastes'].map(n => `more/${n}.scenes.js`)];
const mount = () => window.WORLD && window.WORLD.mount();
// the trailers' players wear Fresh Moves; its skins are read first
const dress = () => window.FRESHRIG ? window.FRESHRIG.load().catch(e => console.error(e)) : null;
const get = (src, n=2) => new Promise((ok, no) => { const s = document.createElement('script'); s.src = src; s.async = false; s.onload = ok; s.onerror = () => { s.remove(); n ? setTimeout(() => get(src, n - 1).then(ok, no), 800) : no(Error(src)); }; document.body.append(s); });
// one after the other, since each builds on those before it, also when one has to be fetched again; the browser fetches them all at once ahead of that
const all = async L => { for (const u of L){ const l = document.createElement('link'); l.rel = 'preload'; l.as = 'script'; l.href = u; document.head.append(l); } for (const u of L) await get(u); };
if (/^(localhost|127\.0\.0\.1)$/.test(location.hostname) && !/staged/.test(location.search)){ // the scripts that film and check the book want all of it from the start
  window.BOOKALL = true; window.BOOTED = () => { const d = dress(); d ? d.then(mount) : mount(); };
  document.write([...STAGE, ...REST].map(u => `<script src="${u}"><\/script>`).join('') + '<script>BOOTED()<\/script>');
} else all(STAGE).then(dress).then(mount).then(() => all(REST)).catch(e => console.error(e)).then(() => { window.BOOKALL = true; mount(); });
}
