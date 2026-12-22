// The book's cover, its contents page and the small HTML helpers every page file shares (window.CK). The chapters are laid
// out in more/guide.pages.js. See README.md.
{
const tb = (h, rows, c='') => `<div class="tw"><table class="${c}"><thead><tr>${h.map(x=>`<th>${x}</th>`).join('')}</tr></thead><tbody>${rows.map(r=>`<tr>${r.map(x=>`<td>${x}</td>`).join('')}</tr>`).join('')}</tbody></table></div>`;
const fig = (scene, cap, ctl='', tall='') => `<figure class="f3 ${tall}"><div class="v3d${tall==='hero'?' nolab':''}" data-scene="${scene}"><canvas></canvas><div class="lb"></div><span class="hint">Drag to turn · scroll to zoom</span></div>${ctl?`<div class="ctl">${ctl}</div>`:''}<figcaption>${cap}</figcaption></figure>`;
const pfilm = (scene, cap) => `<figure class="f3 tall"><div class="v3d" data-scene="${scene}"><canvas></canvas><div class="lb"></div></div><div class="ctl vc"><button type="button" data-act="play">Pause</button><input type="range" class="seek" min="0" max="1000" value="0" aria-label="Seek"><span class="tc">0:00</span></div><div class="ctl"><span class="pick"></span></div><figcaption>${cap}</figcaption></figure>`;
const pfig = (scene, cap) => `<figure class="f3 tall"><div class="v3d" data-scene="${scene}"><canvas></canvas><div class="lb"></div><span class="hint">Drag to turn · scroll to zoom</span></div><div class="ctl"><span class="pick"></span></div><figcaption>${cap}</figcaption></figure>`;
const film = (scene, cap) => `<figure class="f3 tall"><div class="v3d" data-scene="${scene}"><canvas></canvas><div class="lb"></div></div><div class="ctl vc"><button type="button" data-act="play">Pause</button><input type="range" class="seek" min="0" max="1000" value="0" aria-label="Seek"><span class="tc">0:00</span></div><figcaption>${cap}</figcaption></figure>`;
const web = rows => `<div class="web">${rows.map(([a,v,b,n]) => `<span>${a}</span><i>${v} →</i><span class="${n?'new':''}">${b}</span>`).join('')}</div>`;

const pages = [
{ch:'cover', cls:'cover', html:`
<div class="cv">
 <p class="cvk">A mod for Minecraft Java Edition 1.21.1 · NeoForge</p>
 <h1>End Dimension Overhaul</h1>
 ${fig('domain','The Eyrie under its storm, ringed by satellite islands inside the dragon’s domain.','', 'hero')}
 <p class="cvb">Rowen</p>
</div>`},

{ch:'contents', title:'Contents', html:`
<h2>Contents</h2>
<p class="lede">The End as it plays today. Turn pages with the corners, the arrow keys or a swipe. Double-click a film to fill the screen with it.</p>
<ol class="toc" id="toc"></ol>`},
];
const chapters = [['contents', 'Contents']];
window.CK = {tb, fig, pfilm, pfig, film, web};
window.BOOK = {pages, chapters,
  add(ch, ps){ let i = -1; pages.forEach((p,k) => { if (p.ch === ch) i = k; }); if (i < 0) i = pages.length - 1; pages.splice(i + 1, 0, ...ps.map(p => Object.assign({ch}, p))); }};
}
