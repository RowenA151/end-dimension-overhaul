// Films one of the book's trailers, with sound, as it plays on the page:
//   node scripts/book-film-trailer.js <trailer id> [out.mp4] [from] [to]        from, to: seconds of the trailer
// Writes out.mp4 (960x660, 24 a second, H.264 and AAC) and the poster frame next to it as out.jpg.
// Players and vanilla mobs move by the Fresh Moves and Fresh Animations resource packs when they are unpacked in
// $FRESH_DIR/fm and $FRESH_DIR/fa (default /tmp/packs); without them, or with PLAIN=1, it films the book's own look.
// The packs are only read here and handed to a page on this machine. Never commit or publish them; a film made with them carries their credit.
// Several can run at once: each keeps JOBS (default 2) cores busy. Needs ffmpeg and Playwright.
const http = require('http'), fs = require('fs'), path = require('path'), os = require('os'), {spawn, spawnSync, execFileSync} = require('child_process'); let pw; try { pw = require('playwright'); } catch { pw = require('/opt/node-tools/node_modules/playwright'); }
const REPO = path.join(__dirname, '..'), BOOK = path.join(REPO, 'book'), PACKS = process.env.FRESH_DIR || '/tmp/packs', FPS = 24, RATE = 48000;
const TYPE = {'.js':'text/javascript', '.html':'text/html', '.png':'image/png', '.jpg':'image/jpeg', '.json':'application/json', '.css':'text/css'};

function packs(){
  if (process.env.PLAIN) return null;
  const fm = PACKS + '/fm/assets/minecraft/', fa = PACKS + '/fa/assets/minecraft/', J = f => JSON.parse(fs.readFileSync(f)), P = f => 'data:image/png;base64,' + fs.readFileSync(f).toString('base64'), cem = 'optifine/cem/', o = {tex:{}, mobs:{}, jpm:{}};
  if (!fs.existsSync(fm + cem + 'player.jem')){ console.error('no Fresh Moves in ' + PACKS + '/fm: filming the plain look'); return null; }
  o.player = J(fm + cem + 'player.jem'); for (const f of fs.readdirSync(fm + 'textures/entity/player/wide')) o.tex['wide/' + f.replace('.png', '')] = P(fm + 'textures/entity/player/wide/' + f);
  if (fs.existsSync(fa + cem)){ for (const m of ['enderman', 'cat', 'shulker']){ o.mobs[m] = J(fa + cem + m + '.jem'); o.jpm[m + '_animations.jpm'] = J(fa + cem + m + '_animations.jpm'); }
    Object.assign(o.tex, {enderman:P(fa + 'textures/entity/enderman/enderman.png'), enderman_eyes:P(fa + 'textures/entity/enderman/enderman_eyes.png'), cat:P(fa + 'textures/entity/cat/all_black.png'), shulker:P(fa + 'textures/entity/shulker/shulker.png')}); }
  return o;
}
// the book's title face; kept in the packs folder after the first time
function font(){
  const f = PACKS + '/pixelify.woff2'; if (!fs.existsSync(f)) try { fs.mkdirSync(PACKS, {recursive:true}); const css = execFileSync('curl', ['-sSf', '-A', 'Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36', 'https://fonts.googleapis.com/css2?family=Pixelify+Sans:wght@500;700&display=swap']).toString(), u = css.split('/* latin */')[1].match(/url\((.*?)\)/)[1], tmp = f + process.pid; execFileSync('curl', ['-sSfo', tmp, u]); fs.renameSync(tmp, f); } catch (e){ console.error('no Pixelify Sans: ' + e.message.split('\n')[0]); return null; }
  return fs.readFileSync(f).toString('base64');
}
// opens the book on this machine with its draw loop stopped and one trailer mounted, w by h
async function open(id, w, h, o={}){
  const srv = http.createServer((q, r) => { const f = path.join(BOOK, decodeURIComponent(q.url.split('?')[0])); if (!(f + path.sep).startsWith(BOOK + path.sep)){ r.writeHead(403); return r.end(); } fs.readFile(f.endsWith('/') ? f + 'index.html' : f, (e, d) => { r.writeHead(e ? 404 : 200, {'content-type':TYPE[path.extname(f) || '.html'] || 'application/octet-stream'}); r.end(d); }); }); await new Promise(r => srv.listen(0, '127.0.0.1', r));
  const br = await pw.chromium.launch({args:['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist']}), pg = await br.newPage({viewport:{width:w + 20, height:h + 20}}), close = async () => { await br.close(); srv.close(); };
  pg.on('pageerror', e => console.error('PAGE ' + e.message)); pg.on('console', m => { if (m.type() === 'error' && !/ERR_FAILED/.test(m.text())) console.error('PAGE ' + m.text().slice(0, 400)); });
  await pg.route(/fonts\.g/, r => r.abort()); const P = o.packs === undefined ? packs() : o.packs;
  await pg.addInitScript(({p, reel}) => { window.FILMING = 1; window.FRESH = p || {mobs:{}, jpm:{}, tex:{}}; if (reel) window.REEL = 1; window.requestAnimationFrame = () => 1;
    // the same chance every time, so that pages sharing one film agree on every spark
    let s = 7; Math.random = () => (s = s*16807 % 2147483647)/2147483647; window.reseed = () => { s = 7; };
    // a trailer smooths its edges in its own buffer; the last pass is one flat quad, and drawing that smoothed too only costs time
    const gc = HTMLCanvasElement.prototype.getContext; HTMLCanvasElement.prototype.getContext = function(k, o){ return gc.call(this, k, /webgl/.test(k) ? {...o, antialias:false} : o); }; }, {p:P, reel:!!o.reel});
  await pg.goto(`http://127.0.0.1:${srv.address().port}/`); await pg.waitForFunction(() => window.WORLD && window.TR);
  const ff = font(); const info = await pg.evaluate(async ({id, w, h, ff}) => {
    if (window.FRESHRIG) await FRESHRIG.load(); if (ff){ const f = new FontFace('Pixelify Sans', `url(data:font/woff2;base64,${ff})`, {weight:'400 700'}); document.fonts.add(await f.load()); }
    if (!WK.SC['trailer_' + id]) return null; document.body.innerHTML = `<figure class="f3 trailer" style="width:${w}px;margin:0"><div class="v3d" data-scene="trailer_${id}" style="width:${w}px;height:${h}px;aspect-ratio:auto"><canvas></canvas><div class="lb"></div></div></figure>`; WORLD.mount();
    const v = document.querySelector('.v3d')._v, S = v.S; for (let i=0;i<100 && !S.X.mobs.every(m => m.ready);i++) await new Promise(r => setTimeout(r, 200)); S.ft = 0; S.update(0, 0, [], v); v.render(); return {dur:S.film.dur, still:S.still, title:S.title, players:S.X.people.filter(p => p.rig).length, mobs:S.X.mobs.filter(m => m.rig).length}; }, {id, w, h, ff});
  if (!info){ await close(); throw new Error('no trailer called ' + id); } await pg.waitForLoadState('networkidle'); await pg.waitForTimeout(300); return {pg, info, close};
}
// in the page: one step of the clock at a time, the frame with its words drawn on as the page shows them, and what was heard
function filmer({fps, from, to, credit, job, jobs, run}){ reseed();
  const v = document.querySelector('.v3d')._v, S = v.S, W = v.cv.width, H = v.cv.height, c = document.createElement('canvas'), x = c.getContext('2d', {alpha:false}); c.width = W; c.height = H; const u = W/640, tick = S.scene.userData.tick || [];
  let n = 0, T = 0, vt = 0, shown = 0, was = -1, ttl = {o:0, s:1.12, t0:0, on:false}, still = null; let air = null; const log = []; S.playing = true; S.ft = 0; S.X.play = (name, vol=1, rate=1) => log.push([vt, name, vol, rate]);
  const ease = k => 1 - Math.pow(1 - k, 2.2), shade = (col, blur, dy, f) => { x.shadowColor = col; x.shadowBlur = blur*u; x.shadowOffsetY = dy*u; f(); x.shadowColor = 'transparent'; x.shadowBlur = x.shadowOffsetY = 0; };
  const words = t => {
    const on = t > .5 && t < 3.4; if (on !== ttl.on){ ttl.on = on; ttl.t0 = vt; ttl.o0 = ttl.o; ttl.s0 = ttl.s; } { const k = Math.min(1, (vt - ttl.t0)/.8), q = Math.min(1, (vt - ttl.t0)/3); if (ttl.o0 !== undefined){ ttl.o = ttl.o0 + ((on ? 1 : 0) - ttl.o0)*ease(k); ttl.s = ttl.s0 + ((on ? 1 : 1.12) - ttl.s0)*ease(q); } }
    x.textAlign = 'center';
    if (S.title && ttl.o > .004){ let px = 56*u; x.font = `700 ${px}px "Pixelify Sans", sans-serif`; const wd = x.measureText(S.title).width; if (wd > W*.9) px *= W*.9/wd; x.save(); x.globalAlpha = ttl.o; x.translate(W/2, H*.88 - px/2); x.scale(ttl.s, ttl.s); x.font = `700 ${px}px "Pixelify Sans", sans-serif`; x.textBaseline = 'middle'; x.fillStyle = '#f7f1ff'; for (const [a, b, d] of [['#000',6,2],['#8a5cff',22,0]]) shade(a, b, d, () => x.fillText(S.title, 0, 0)); x.fillText(S.title, 0, 0); x.restore(); }
    let cap = ''; for (const [a, tx] of S.film.steps) if (t >= a) cap = tx;
    if (cap){ const px = 19*u, lh = px*1.3; x.font = `${S.tongue && S.tongue.has(cap) ? 'italic ' : ''}500 ${px}px "Pixelify Sans", sans-serif`; x.textBaseline = 'middle'; const L = ['']; for (const w of cap.replace(/f(?=[fil])/g, 'f\u200c').split(' ')){ const q = (L[L.length-1] + ' ' + w).trim(); if (x.measureText(q).width > W - 40*u && L[L.length-1]) L.push(w); else L[L.length-1] = q; } x.fillStyle = '#f4efff'; L.forEach((l, i) => { const y = H - 19*u - lh*(L.length - i - .5); for (const [a, b, d] of [['#000',12,0],['#000',3,1]]) shade(a, b, d, () => x.fillText(l, W/2, y)); x.fillText(l, W/2, y); }); }
    if (credit && t > S.film.dur - 1.15){ x.globalAlpha = Math.min(1, (t - S.film.dur + 1.15)/.2)*.85; x.font = `${11*u}px sans-serif`; x.textAlign = 'right'; x.textBaseline = 'alphabetic'; x.fillStyle = '#e9e2f7'; shade('#000', 3, 1, () => x.fillText(credit, W - 10*u, 16*u)); x.globalAlpha = 1; } };
  const jpg = async q => { const b = new Uint8Array(await (await new Promise(r => c.toBlob(r, 'image/jpeg', q))).arrayBuffer()); let s = ''; for (let i=0;i<b.length;i+=32768) s += String.fromCharCode.apply(null, b.subarray(i, i + 32768)); return btoa(s); };
  // next(k): up to k frames; a frame past the end closes the film. With several pages on one film each lives through all of it
  // and draws only its own runs of frames; the others come back as null
  window.FILMER = {log, async next(k){ const out = []; let end = false;
    while (out.length < k){ if (S.ft + 1/fps > Math.min(to, S.film.dur)){ end = true; break; } S.ft += n++ ? 1/fps : 0; T += 1/fps; tick.forEach(f => f(T, 1/fps)); S.update(T, 1/fps, S.labels, v); if (S.air !== air) log.push([vt, 'air/' + (air = S.air)]); if (S.ft < from){ S.film.cam(S.ft); continue; }
      const past = was >= S.still - .5/fps; was = S.ft; const mine = Math.floor(shown++/run) % jobs === job; if (!mine){ S.film.cam(S.ft); words(S.ft); out.push(null); vt += 1/fps; continue; }
      v.render(); x.drawImage(v.cv, 0, 0); if (!still && !past && S.ft >= S.still - .5/fps) still = await jpg(.92); words(S.ft); out.push(await jpg(.94)); vt += 1/fps; }
    return {out, end, still}; }};
}
// every cue at its moment, all in the page's own proportions; the whole is then brought up to a film's loudness (at most 12 dB)
function mix(log, secs, wav){
  const bank = Object.assign({}, ...['sounds.json', 'voices.json'].map(f => path.join(BOOK, f)).filter(f => fs.existsSync(f)).map(f => JSON.parse(fs.readFileSync(f)))), n = Math.ceil(secs*RATE), L = new Float32Array(n), R = new Float32Array(n), got = {}; const pcm = name => got[name] || (got[name] = bank[name] ? (b => new Float32Array(b.buffer.slice(b.byteOffset, b.byteOffset + (b.length & ~7))))(spawnSync('ffmpeg', ['-v','error','-i','-','-f','f32le','-ac','2','-ar',''+RATE,'-'], {input:Buffer.from(bank[name], 'base64'), maxBuffer:1 << 28}).stdout) : (console.error('no sound ' + name), new Float32Array(0)));
  // the air of the place first: its loop from where it begins to where the next begins, a second's fade at both ends (page: breathe() in trailers.js)
  const beds = JSON.parse(fs.readFileSync(path.join(BOOK, 'beds.json'))), airs = log.filter(q => q[1].startsWith('air/')); airs.forEach(([t, name], j) => { const q = beds[name.slice(4)]; bank[name] = q.d; const p = pcm(name), m = p.length/2, len = Math.round(q.s*RATE), pad = (m - len) >> 1, a = Math.round(t*RATE), b = j + 1 < airs.length ? Math.round(airs[j+1][0]*RATE) : n;
    for (let k=a;k<b;k++){ const i = pad + (k - a) % len, g = .8*Math.min(1, (k - a)/RATE, (b - k)/RATE); L[k] += p[i*2]*g; R[k] += p[i*2+1]*g; } });
  for (const [t, name, vol, rate] of log.filter(q => !q[1].startsWith('air/'))){ const p = pcm(name), m = p.length/2, s0 = Math.round(t*RATE), g = vol*.8; for (let i=0;;i++){ const q = i*rate, a = q | 0, k = s0 + i; if (a + 1 >= m || k >= n) break; const f = q - a; L[k] += (p[a*2]*(1-f) + p[a*2+2]*f)*g; R[k] += (p[a*2+1]*(1-f) + p[a*2+3]*f)*g; } }
  const fade = RATE*.35, B = Buffer.alloc(n*8); let peak = 0; for (let i=0;i<n;i++){ const e = Math.min(1, (n - i)/fade); L[i] *= e; R[i] *= e; peak = Math.max(peak, Math.abs(L[i]), Math.abs(R[i])); B.writeFloatLE(L[i], i*8); B.writeFloatLE(R[i], i*8 + 4); } fs.writeFileSync(wav, B); return peak;
}
const lift = peak => peak > 0 ? Math.min(4, .7/peak) : 1;
async function film(id, out, from=0, to=1e9){
  const [w, h] = (process.env.SIZE || '960x660').split('x').map(Number), jobs = Math.max(1, +(process.env.JOBS || 2)), run = 24, pages = []; for (let j=0;j<jobs;j++) pages.push(await open(id, w, h)); const {info} = pages[0], credit = info.players + info.mobs ? 'Fresh Moves by IthanMendoza, Fresh Animations by FreshLX' : ''; await Promise.all(pages.map((p, job) => p.pg.evaluate(filmer, {fps:FPS, from, to, credit, job, jobs, run})));
  fs.mkdirSync(path.dirname(path.resolve(out)), {recursive:true}); const base = out.replace(/\.mp4$/, ''), tmp = path.join(fs.mkdtempSync(path.join(os.tmpdir(), 'film-')), 'v.mp4'), raw = tmp.replace('v.mp4', 'a.f32');
  const ff = spawn('ffmpeg', ['-v','error','-y','-f','image2pipe','-framerate',''+FPS,'-c:v','mjpeg','-i','-','-c:v','libx264','-preset','slower','-crf',process.env.CRF || '32','-vf','hqdn3d=1.5:1.5:4:4,scale=out_color_matrix=bt709:out_range=tv,format=yuv420p','-colorspace','bt709','-color_primaries','bt709','-color_trc','bt709',tmp], {stdio:['pipe','inherit','inherit']}), done = new Promise(r => ff.on('close', r)); const t0 = Date.now(); let still = null;
  // a page may run ahead of the encoder by a few runs, no further
  const got = new Map(); let total = Infinity, wake = [], n = 0; const stir = () => wake.splice(0).forEach(f => f()), wait = () => new Promise(r => wake.push(r));
  const work = Promise.all(pages.map(async p => { for (let at=0;;){ const r = await p.pg.evaluate(() => FILMER.next(6)); r.out.forEach((f, i) => { if (f) got.set(at + i, f); }); at += r.out.length; still = r.still || still; if (r.end) total = at; stir(); if (r.end) return; while (at > n + run*(jobs + 2)) await wait(); } })).catch(e => { total = -1; stir(); throw e; }); work.catch(() => {});
  while (n < total){ const f = got.get(n); if (!f){ await wait(); continue; } got.delete(n); if (!ff.stdin.write(Buffer.from(f, 'base64'))) await new Promise(q => ff.stdin.once('drain', q)); if (++n % 120 === 0) console.log(id, n + ' frames', ((Date.now() - t0)/n).toFixed(0) + ' ms each'); stir(); } await work;
  ff.stdin.end(); if (await done) throw new Error('ffmpeg failed'); const log = await pages[0].pg.evaluate(() => FILMER.log); for (const p of pages) await p.close(); const secs = n/FPS, peak = mix(log, secs, raw);
  execFileSync('ffmpeg', ['-v','error','-y','-i',tmp,'-f','f32le','-ar',''+RATE,'-ac','2','-i',raw,'-map','0:v','-map','1:a','-c:v','copy','-af',`volume=${Math.max(1, lift(peak)).toFixed(3)},alimiter=limit=0.93:level=false:attack=3:release=80`,'-c:a','aac','-b:a','160k','-movflags','+faststart',base + '.mp4']); if (still) fs.writeFileSync(base + '.jpg', Buffer.from(still, 'base64')); fs.rmSync(path.dirname(tmp), {recursive:true});
  console.log(`${base}.mp4  ${secs.toFixed(1)} s, ${log.length} sounds (peak ${peak.toFixed(2)}), ${info.players} players and ${info.mobs} mobs on the packs, ${((Date.now() - t0)/n).toFixed(0)} ms a frame`); return log;
}
module.exports = {open, packs, film};
if (require.main === module){ const [id, out, a, b] = process.argv.slice(2); if (!id){ console.log('node scripts/book-film-trailer.js <trailer id> [out.mp4] [from] [to]'); process.exit(1); } film(id, out || id + '.mp4', +a || 0, b ? +b : 1e9).catch(e => { console.error(e); process.exit(1); }); }
