// The book's cover, its contents page and the small HTML helpers every page file shares (window.CK). The chapters are laid
// out in more/guide.pages.js. See README.md.
{
const tb = (h, rows, c='') => `<div class="tw"><table class="${c}"><thead><tr>${h.map(x=>`<th>${x}</th>`).join('')}</tr></thead><tbody>${rows.map(r=>`<tr>${r.map(x=>`<td>${x}</td>`).join('')}</tr>`).join('')}</tbody></table></div>`;
const fig = (scene, cap, ctl='', tall='') => `<figure class="f3 ${tall}"><div class="v3d${tall==='hero'?' nolab':''}" data-scene="${scene}"><canvas></canvas><div class="lb"></div><span class="hint">Drag to turn · scroll to zoom</span></div>${ctl?`<div class="ctl">${ctl}</div>`:''}<figcaption>${cap}</figcaption></figure>`;
const pfilm = (scene, cap) => `<figure class="f3 tall"><div class="v3d" data-scene="${scene}"><canvas></canvas><div class="lb"></div></div><div class="ctl vc"><button type="button" data-act="play">Pause</button><input type="range" class="seek" min="0" max="1000" value="0" aria-label="Seek"><span class="tc">0:00</span></div><div class="ctl"><span class="pick"></span></div><figcaption>${cap}</figcaption></figure>`;
const pfig = (scene, cap) => `<figure class="f3 tall"><div class="v3d" data-scene="${scene}"><canvas></canvas><div class="lb"></div><span class="hint">Drag to turn · scroll to zoom</span></div><div class="ctl"><span class="pick"></span></div><figcaption>${cap}</figcaption></figure>`;
const film = (scene, cap) => `<figure class="f3 tall"><div class="v3d" data-scene="${scene}"><canvas></canvas><div class="lb"></div></div><div class="ctl vc"><button type="button" data-act="play">Pause</button><input type="range" class="seek" min="0" max="1000" value="0" aria-label="Seek"><span class="tc">0:00</span></div><figcaption>${cap}</figcaption></figure>`;
// a film on the trailers' stage (more/*.scenes.js, more/trailers*.js): it carries its own sound, pause and full-screen buttons
const show = (id, cap='') => `<figure class="f3 trailer"><div class="v3d nolab" data-scene="trailer_${id}"><canvas></canvas><div class="lb"></div><div class="tbtn"><button type="button" data-act="sound" aria-pressed="false">Sound</button><button type="button" data-act="play">Pause</button><button type="button" data-act="full" aria-label="Full screen" title="Full screen (or double-click)">⛶</button></div></div>${cap ? `<figcaption>${cap}</figcaption>` : ''}</figure>`;
const web = rows => `<div class="web">${rows.map(([a,v,b,n]) => `<span>${a}</span><i>${v} →</i><span class="${n?'new':''}">${b}</span>`).join('')}</div>`;

const pages = [
{ch:'cover', cls:'cover', html:`
<div class="cv">
 <figure class="f3 bleed"><div class="v3d nolab" data-scene="trailer_cover"><canvas></canvas><div class="lb"></div></div></figure>
 <div class="cvt"><h1>End Dimension Overhaul</h1><p>A mod for Minecraft Java Edition 1.21.1 on NeoForge, by Rowen</p></div>
</div>`},

{ch:'contents', title:'Contents', html:`
<h2>Contents</h2>
<div class="toc" id="toc"></div>
<p class="small">Turn pages with the corners, the arrow keys or a swipe. Double-click a film to fill the screen with it.</p>`},
];
const chapters = [['contents', 'Contents']];
window.CK = {tb, fig, pfilm, pfig, film, web, show};
window.BOOK = {pages, chapters,
  add(ch, ps){ let i = -1; pages.forEach((p,k) => { if (p.ch === ch) i = k; }); if (i < 0) i = pages.length - 1; pages.splice(i + 1, 0, ...ps.map(p => Object.assign({ch}, p))); }};

// ---------- maps ----------
// <end-map view="cluster"> one cluster on two maps, the Overworld's and the End's; <end-map view="far"> many of them.
// Drawn the way the game draws a map: a pixel a square, each shaded by the ground to its north, in the game's own map colours.
const PAPER = 'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAEAAAABAAgMAAADXB5lNAAAACVBMVEUAAADWvpaZh2yy3L5/AAAAAXRSTlMAQObYZgAAANVJREFUeNrF0bGKwzAMBuCfjn2PDNX7yCQaDwJ3eYqs113H0SmLwNFT1mmXRikYTxX24A9sSRYWAHR2msl9Bgg3z2S/bF828OT+B+WkPLIKD1yWwJiVWbjEBj1og20/I6HjXSRoK0iEHraHHLP0ESRCQh3OGuDS/sblWFiEai8We6l/obVXSu1X6r20j6E+/Qj/6H52ML2Z3HjI8gGo95IjfB+vWIROA5CGtOuhsPRyHAqsiZU5PU4sBUxMk0qBsbgm0EKaaVFeC4hPAE4+A+7Xq3s+LXcpqGEc4MCqMQAAAABJRU5ErkJggg==';
const MARK = {main:'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAgAAAAICAMAAADz0U65AAAAD1BMVEUAAAD/EQnEHReZEw4AAAC3YK89AAAABXRSTlP/////APu2DlMAAAAnSURBVHjaBcABDQAwDMMwrw9/zBcUuLEj995JuSm5vRNv7GHKoIoPDX8AZ8SQzTQAAAAASUVORK5CYII=', satellite:'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAgAAAAIBAMAAAA2IaO4AAAAD1BMVEUAAAD/IRngHRa8GBIAAAD7sPBhAAAAAXRSTlMAQObYZgAAACpJREFUeNpjYHFxcWFgMVIyYWBREjRhYHAScmBgcBJ2YGBgMWGAEgwODABWVgOhMQkepQAAAABJRU5ErkJggg=='};
const hash = (x, z, s) => { let h = Math.imul(x, 374761393) ^ Math.imul(z, 668265263) ^ Math.imul(s, 1274126177); h = Math.imul(h ^ h >>> 13, 1274126177); return ((h ^ h >>> 16) >>> 0)/4294967296; };
const noise = (x, z, s) => { const i = Math.floor(x), k = Math.floor(z), f = x - i, g = z - k, u = f*f*(3 - 2*f), v = g*g*(3 - 2*g), h = (a, b) => hash(i + a, k + b, s); return (h(0,0)*(1-u) + h(1,0)*u)*(1-v) + (h(0,1)*(1-u) + h(1,1)*u)*v; };
const hills = (x, z, s) => noise(x, z, s)*.55 + noise(x*2.1, z*2.1, s+1)*.28 + noise(x*4.3, z*4.3, s+2)*.17;
// a cluster every 4,000 blocks of Overworld, moved about in its square; three to eleven strongholds round it, most often five to seven, 250 to 750 blocks out
const cluster = (i, k, s) => { const x = (i + .5 + (hash(i, k, s) - .5)*.5)*4000, z = (k + .5 + (hash(i, k, s+1) - .5)*.5)*4000, r = hash(i, k, s+2), n = r < .12 ? 3 + (r*33|0)%2 : r > .88 ? 8 + (r*97|0)%4 : 5 + (r*41|0)%3, a0 = hash(i, k, s+3)*6.283;
  const ring = Array.from({length:n}, (_, q) => { const a = a0 + (q + (hash(i*13+q, k, s) - .5)*.5)/n*6.283, d = 250 + hash(i, k*7+q, s+4)*500; return [x + Math.cos(a)*d, z + Math.sin(a)*d]; }); return {x, z, ring, R:Math.max(...ring.map(p => Math.hypot(p[0]-x, p[1]-z))) + 250}; };
const paint = (cv, cx, cz, half, seed, end, list) => { const N = 128, c = cv.getContext('2d'), im = c.createImageData(N, N), step = half*2/N, H = new Float32Array(N*(N+1)); cv.width = cv.height = N;
  for (let j=0;j<=N;j++) for (let i=0;i<N;i++){ const x = cx - half + i*step, z = cz - half + (j-1)*step; H[j*N+i] = end ? hills(x/95, z/95, seed+50) - .06*(1 - noise(x/600, z/600, seed+70)) : hills(x/900, z/900, seed+9) + (half > 3000 ? 0 : (hills(x/70, z/70, seed+20) - .5)*.08); }
  for (let j=1;j<=N;j++) for (let i=0;i<N;i++){ const h = H[j*N+i], up = H[(j-1)*N+i], x = cx - half + i*step, z = cz - half + (j-1)*step, d = h - up, eps = end ? .03 : .004; let sh = d > eps ? 1 : d < -eps ? .71 : .86, col = null;
    if (end){ const near = list.reduce((m, q) => Math.min(m, Math.hypot(x-q.x, z-q.z)/q.R), 9), home = list.some(q => Math.hypot(x-q.x, z-q.z) < 45 || q.ring.some(p => Math.hypot(x-p[0], z-p[1]) < 22)); if (home || h > (near < 1 ? .56 : .6)) col = near < 1 && noise(x/60, z/60, seed+90) > .62 ? [127,63,178] : [247,233,163]; else { col = near < 1 ? [38,24,58] : [22,14,34]; sh = 1; } }
    else if (h < .4){ col = [64,64,255]; sh = h < .3 ? .71 : (i + j) & 1 && h < .36 ? .71 : .86; } else if (h < .415) col = [247,233,163]; else col = noise(x/260, z/260, seed+30) > .56 ? [0,124,0] : h > .7 ? [112,112,112] : [127,178,56];
    const o = ((j-1)*N+i)*4; im.data[o] = col[0]*sh; im.data[o+1] = col[1]*sh; im.data[o+2] = col[2]*sh; im.data[o+3] = 255; }
  c.putImageData(im, 0, 0); };
if (!customElements.get('end-map')) customElements.define('end-map', class extends HTMLElement {
  connectedCallback(){ if (this.firstChild) return; const far = this.getAttribute('view') === 'far'; let seed = 20261214, end = false;
    const one = (e, k) => `<figure><div class="mapp" style="background-image:url(${PAPER})"><canvas></canvas><div class="mk"></div></div><figcaption>${k}</figcaption></figure>`;
    this.innerHTML = `<div class="maps${far ? ' far' : ''}">${far ? one(0, '') : one(0, 'The Overworld, 2,000 blocks across') + one(1, 'The End, 16,000 blocks across')}</div><div class="ctl"><button type="button" class="mw">Another world</button>${far ? '<button type="button" class="md">Show the End</button>' : ''}</div>`;
    const draw = () => { const f = this.querySelectorAll('.maps figure'), half = far ? 10000 : 1000, C = []; for (let i=far ? -3 : 0;i<=(far ? 2 : 0);i++) for (let k=far ? -3 : 0;k<=(far ? 2 : 0);k++) C.push(cluster(i, k, seed));
      const o = far ? {x:0, z:0} : C[0]; f.forEach((g, i) => { const e = far ? end : i === 1; paint(g.querySelector('canvas'), o.x, o.z, half, seed % 9973, e, C); const at = (x, z, k, t) => { const a = 50 + (x-o.x)/half*50, b = 50 + (z-o.z)/half*50; return a < 1 || b < 1 || a > 99 || b > 99 ? '' : `<img src="${MARK[k]}" alt="${t}" title="${t}" style="left:${a}%;top:${b}%"${k === 'main' ? '' : ' class="sm"'}>`; };
        g.querySelector('.mk').innerHTML = C.map(c => (far && !e ? '' : e ? `<i style="left:${50 + (c.x-o.x)/half*50}%;top:${50 + (c.z-o.z)/half*50}%;width:${c.R/half*100}%"></i>` : '') + c.ring.map(p => at(p[0], p[1], 'satellite', e ? 'Arrival room' : 'Threshold Stronghold')).join('') + at(c.x, c.z, 'main', e ? 'Eyrie' : 'Main stronghold')).join('');
        if (far) g.querySelector('figcaption').textContent = e ? 'The End, 160,000 blocks across. The pale discs are the dragons’ domains.' : 'The Overworld, 20,000 blocks across.'; }); };
    this.querySelector(".mw").onclick = () => { seed = (seed*7 + 1013) % 100000007; draw(); }; const d = this.querySelector('.md'); if (d) d.onclick = () => { end = !end; d.textContent = end ? 'Show the Overworld' : 'Show the End'; draw(); }; draw(); }
});
}
