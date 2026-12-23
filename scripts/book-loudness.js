// Writes down every sound that films of the book play, and the air under them, without drawing a frame:
//   node scripts/book-loudness.js OUT.json [film id ...]      (no ids: all of them)
// scripts/book-loudness.py reads it and sets each film's level.
const {chromium} = require('playwright'), http = require('http'), fs = require('fs'), path = require('path');
const BOOK = path.join(__dirname, '..', 'book'), MIME = {'.js':'text/javascript', '.html':'text/html', '.png':'image/png'};
const [,, file, ...only] = process.argv;
const server = http.createServer((q, r) => { const u = decodeURIComponent(q.url.split('?')[0]), f = path.join(BOOK, u.endsWith('/') ? u + 'index.html' : u);
  fs.readFile(f, (e, d) => { r.writeHead(e ? 404 : 200, {'content-type':MIME[path.extname(f)] || 'application/octet-stream'}); r.end(e ? '' : d); }); });
server.listen(0, '127.0.0.1', async () => {
  const b = await chromium.launch({args:['--use-gl=swiftshader', '--enable-unsafe-swiftshader']}), url = `http://127.0.0.1:${server.address().port}/`, out = {};
  const open = async () => { const p = await b.newPage(); await p.route(/fonts\.g/, r => r.abort()); await p.addInitScript(() => { window.requestAnimationFrame = () => 1; }); await p.goto(url); await p.waitForFunction(() => window.WORLD); return p; };
  let ids = only; if (!ids.length){ const p = await open(); ids = await p.evaluate(() => Object.keys(window.WK.SC).filter(k => k.startsWith('trailer_')).map(k => k.slice(8))); await p.close(); }
  for (const id of ids){ const p = await open();
    try { out[id] = await p.evaluate(async id => {
      await window.FRESHRIG?.load(); document.body.innerHTML = `<figure class="f3 trailer"><div class="v3d" data-scene="trailer_${id}" style="width:320px;height:220px"><canvas></canvas><div class="lb"></div></div></figure>`; window.WORLD.mount();
      const el = document.querySelector('.v3d'), wait = async f => { for (let i=0;i<150 && !f();i++) await new Promise(r => setTimeout(r, 200)); }; await wait(() => el._v);
      const S = el._v.S, X = S.X, D = S.film.dur, log = [], air = [], num = v => typeof v === 'number' ? v : 1; await wait(() => X.mobs.every(m => m.ready));
      S.playing = false; X.play = (n, v=1, r=1) => log.push([X.t, n, num(v), num(r)]); S.go(0);
      for (let t=0;t<D;t+=.05){ S.go(t); if (!air.length || air[air.length-1][1] !== S.air) air.push([t, S.air]); }
      return {D, log, air}; }, id); } catch (e){ console.error(id, e.message.split('\n')[0]); process.exitCode = 1; }
    await p.close(); }
  fs.writeFileSync(file, JSON.stringify(out)); await b.close(); server.close(); });
