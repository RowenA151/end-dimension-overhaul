// Page-turning book engine.
{
const {pages, chapters} = window.BOOK;
const $ = s => document.querySelector(s);
const stage = $('#stage'), book = $('#book'), Ls = $('#Ls'), Rs = $('#Rs'), Ss = $('#Ss');
const sel = $('#chap'), cnt = $('#cnt'), prev = $('#prev'), next = $('#next');
const RM = matchMedia('(prefers-reduced-motion: reduce)').matches;
const firstOf = {}; pages.forEach((p,i) => { if (!(p.ch in firstOf)) firstOf[p.ch] = i; });
sel.innerHTML = chapters.map(([k,t]) => `<option value="${k}">${t}</option>`).join('');
sel.insertAdjacentHTML('afterbegin', '<option value="cover">Cover</option>');

// every page has an address: its chapter and its title. The reader's place and text size are kept on their device.
const slug = t => t.toLowerCase().replace(/[’']/g, '').replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, ''), seen = {};
const KEY = pages.map((q, i) => { if (firstOf[q.ch] === i) return q.ch; const k = `${q.ch}/${slug(q.title || 'more')}`, n = seen[k] = (seen[k] || 0) + 1; return n > 1 ? `${k}-${n}` : k; });
const titleAt = i => { for (let k=i;k>=0;k--) if (pages[k].title) return pages[k].title; return ''; };
const KEPT = 'end-overhaul-book', kept = (() => { try { return JSON.parse(localStorage.getItem(KEPT)) || {}; } catch (e) { return {}; } })();
const keep = o => { Object.assign(kept, o); try { localStorage.setItem(KEPT, JSON.stringify(kept)); } catch (e) {} };

let two = true, p = 0, busy = false;
const startOf = q => two ? (q <= 0 ? 0 : (q % 2 ? q : q - 1)) : q;

function make(i, side){
  if (i < 0 || i >= pages.length) return blank(side);
  const pg = pages[i], el = document.createElement('article');
  el.className = `pg ${side} ${pg.cls||''}`;
  const tabs = (two ? (side === 'l' ? [-1] : [1]) : [-1, 1]).filter(d => i + d >= 0 && i + d < pages.length).map(d => `<button type="button" class="turn ${d<0?'tl':'tr'}" data-turn="${d}" aria-label="${d<0?'Previous':'Next'} page"><span>${d<0?'‹':'›'}</span></button>`).join('');
  el.innerHTML = (pg.title && !/opener/.test(pg.cls) ? `<header>${(chapters.find(c => c[0] === pg.ch) || [])[1] || ''}</header>` : '') + `<div class="pc">${pg.html}</div>` + (i ? `<footer>${i}</footer>` : '') + tabs;
  const back = !i && KEY.indexOf(kept.at); // the cover offers the page the reader was on
  if (back > 1) el.querySelector('.cvt').insertAdjacentHTML('afterend', `<button type="button" class="goon" data-at="${back}">Go on at “${titleAt(back)}”</button>`);
  const toc = el.querySelector('#toc');
  if (toc) toc.innerHTML = chapters.slice(1).map(([k,t,pic]) => `<button type="button" data-go="${k}" style="background-image:linear-gradient(transparent 30%,rgba(13,7,24,.7)),url(shots/${pic}.jpg)"><span>${t}</span><b>${firstOf[k]}</b></button>`).join('');
  return el;
}
function blank(side){ const d = document.createElement('div'); d.className = `pg ${side} empty`; return d; }
const longer = pc => pc.classList.toggle('more', pc.scrollHeight > pc.clientHeight + 4);
book.addEventListener('load', e => { const pc = e.target.closest('.pg:not(.empty) .pc'); if (pc) longer(pc); }, true); // a picture that comes late makes its page longer
function mount(){ window.WORLD && window.WORLD.mount(book); book.querySelectorAll('.pg:not(.empty) .pc').forEach(longer); book.querySelectorAll('.tw').forEach(w => w.classList.toggle('wide', w.scrollWidth > w.clientWidth + 2)); }

function layout(){
  const W = stage.clientWidth - 24, H = stage.clientHeight - 16, A = .72;
  let ph = Math.min(H, (W/2)/A), pw = ph*A;
  const t = W >= 760 && pw >= 330, low = !t && H < 480 && W > H; // a phone on its side: one wide page that scrolls
  document.documentElement.classList.toggle('low', low);
  if (low){ pw = Math.min(W, 860); ph = H; }
  else if (!t){ ph = Math.min(H, W/A); pw = Math.min(W, ph*A); if (W < 520){ pw = W; ph = Math.min(H, Math.max(pw/A, H)); } }
  book.style.setProperty('--pw', Math.floor(pw) + 'px'); book.style.setProperty('--ph', Math.floor(ph) + 'px');
  if (t !== two){ two = t; draw(); }
  book.classList.toggle('two', two); book.classList.toggle('one', !two);
}
function draw(){
  book.querySelectorAll('.leaf').forEach(l => l.remove()); busy = false;
  if (two){ const s = startOf(p); Ls.replaceChildren(make(s ? s : -1, 'l')); Rs.replaceChildren(make(s ? s+1 : 0, 'r')); Ss.replaceChildren(); }
  else { Ss.replaceChildren(make(p, 'r')); Ls.replaceChildren(); Rs.replaceChildren(); }
  status(); mount();
}
function status(){
  const s = two ? startOf(p) : p, a = two ? (s ? `${s}–${Math.min(s+1, pages.length-1)}` : 'Cover') : (s ? `${s}` : 'Cover');
  cnt.textContent = s ? `Pages ${a} of ${pages.length-1}` : 'Cover';
  let ch = pages[s].ch; if (two && s && pages[s+1] && firstOf[pages[s+1].ch] === s+1) ch = pages[s+1].ch; sel.value = ch;
  book.classList.toggle('atcover', two && s === 0);
  prev.disabled = s <= 0; next.disabled = two ? (s ? s + 2 : 1) > pages.length - 1 : s >= pages.length - 1;
  try { history.replaceState(null, '', '#' + KEY[s]); } catch(e){}
  if (s) keep({at:KEY[s]});
}
function leaf(dir, front, back){
  const l = document.createElement('div');
  l.className = `leaf ${dir}`;
  const f = document.createElement('div'), b = document.createElement('div');
  f.className = 'face f'; b.className = 'face b'; f.append(front); b.append(back); l.append(f, b);
  book.append(l); return l;
}
function run(l, done){
  mount();
  if (RM){ done(); l.remove(); mount(); busy = false; return; }
  l.getBoundingClientRect();
  requestAnimationFrame(() => { l.classList.add('go'); });
  let fin = false; const end = () => { if (fin) return; fin = true; done(); l.remove(); busy = false; mount(); };
  l.addEventListener('transitionend', end, {once:true}); setTimeout(end, 1100);
}
function go(d){
  if (busy) return;
  if (two){
    const s = startOf(p), ns = d > 0 ? (s ? s + 2 : 1) : (s <= 1 ? 0 : s - 2);
    if (ns === s || ns > pages.length - 1 || ns < 0) return;
    busy = true; p = ns; status();
    if (d > 0){
      const oldR = Rs.firstElementChild, nL = make(ns, 'l'), nR = make(ns+1, 'r');
      Rs.replaceChildren(nR);
      run(leaf('fw', oldR, nL), () => Ls.replaceChildren(nL));
    } else {
      const oldL = Ls.firstElementChild, nL = make(ns ? ns : -1, 'l'), nR = make(ns ? ns+1 : 0, 'r');
      Ls.replaceChildren(nL);
      run(leaf('bw', oldL, nR), () => Rs.replaceChildren(nR));
    }
  } else {
    const np = p + d; if (np < 0 || np >= pages.length) return;
    busy = true; p = np; status();
    const old = Ss.firstElementChild, nP = make(np, 'r');
    if (d > 0){ Ss.replaceChildren(nP); run(leaf('sf', old, blank('l')), () => {}); }
    else { run(leaf('sb', nP, blank('l')), () => Ss.replaceChildren(nP)); }
  }
}
function jump(i){ if (busy) return; p = Math.max(0, Math.min(pages.length-1, i)); draw(); }
window.BOOKGO = jump;
prev.onclick = () => go(-1); next.onclick = () => go(1);
sel.onchange = () => jump(sel.value === 'cover' ? 0 : firstOf[sel.value]);
document.addEventListener('keydown', e => {
  if (e.target.closest('input,select,textarea,video')) return;
  if (e.key === 'ArrowRight' || e.key === 'PageDown') { e.preventDefault(); go(1); }
  if (e.key === 'ArrowLeft' || e.key === 'PageUp') { e.preventDefault(); go(-1); }
});
book.addEventListener('click', e => {
  const tn = e.target.closest('[data-turn]'); if (tn) return go(+tn.dataset.turn);
  const at = e.target.closest('[data-at]'); if (at) return jump(+at.dataset.at);
  const g = e.target.closest('[data-go]'); if (g) return jump(firstOf[g.dataset.go]);
  const pg = e.target.closest('[data-page]'); if (pg){ const at = c => pages.findIndex(q => q.title === pg.dataset.page && !/opener/.test(q.cls) && (!c || q.ch === c)), i = pg.dataset.ch ? at(pg.dataset.ch) : -1; return jump(i < 0 ? at() : i); } // two chapters may share a title
  const b = e.target.closest('[data-act],[data-dye]'); if (!b || b.tagName === 'INPUT') return;
  const fig = b.closest('figure'); if (!fig || !window.WORLD) return;
  if (b.dataset.dye) return window.WORLD.act(fig, 'dye', b.dataset.dye);
  window.WORLD.act(fig, b.dataset.act, b.dataset.k);
});
book.addEventListener('input', e => { if (!window.WORLD) return; if (e.target.id === 'crack') window.WORLD.act(e.target.closest('figure'), 'crack', e.target.value); if (e.target.dataset.act) window.WORLD.act(e.target.closest('figure'), e.target.dataset.act, e.target.value); if (e.target.classList.contains('seek')) window.WORLD.act(e.target.closest('figure'), 'seek', e.target.value); });
let sx = null, sy = 0;
book.addEventListener('pointerdown', e => { const w = e.target.closest('.tw'); if (e.target.closest('.v3d,video,input,select,.ctl') || (w && w.classList.contains('wide'))) { sx = null; return; } sx = e.clientX; sy = e.clientY; });
book.addEventListener('pointerup', e => { if (sx === null) return; const dx = e.clientX - sx, dy = e.clientY - sy; sx = null; if (Math.abs(dx) > 50 && Math.abs(dx) > Math.abs(dy)*1.4) go(dx < 0 ? 1 : -1); });
book.addEventListener('pointercancel', () => { sx = null; });
const fromHash = () => { const h = location.hash.slice(1), i = KEY.indexOf(h) < 0 ? KEY.indexOf(h.split('/')[0]) : KEY.indexOf(h); if (h && i >= 0){ p = i; return true; } return false; };
addEventListener('hashchange', () => { const i = KEY.indexOf(location.hash.slice(1)); if (i >= 0 && startOf(i) !== startOf(p)) jump(i); });
// text size: three steps
const SIZES = [1, 1.18, 1.4], grow = () => document.documentElement.style.setProperty('--grow', SIZES[kept.size] || 1);
$('#size').onclick = () => { keep({size:((kept.size || 0) + 1) % SIZES.length}); grow(); mount(); }; grow();
// find a page: by its title first, then by its words
const fb = document.createElement('div'); fb.id = 'finder'; fb.hidden = true; fb.setAttribute('role', 'dialog'); fb.setAttribute('aria-modal', 'true'); fb.setAttribute('aria-label', 'Find a page');
fb.innerHTML = '<div class="fr"><input type="search" placeholder="A creature, an item, a word…" aria-label="Find a page" autocomplete="off" autocapitalize="off" spellcheck="false" enterkeyhint="search"><button type="button">Close</button></div><ol></ol>'; document.body.append(fb);
const fi = fb.querySelector('input'), fo = fb.querySelector('ol'); let words = null;
const plain = h => { const d = new DOMParser().parseFromString(h, 'text/html').body; d.querySelectorAll('button,svg,h2,.ol').forEach(n => n.remove()); d.querySelectorAll('td,th,p,li,h3,figcaption,span').forEach(n => n.append(' ')); return d.textContent.replace(/\s+/g, ' ').trim(); };
const seek = () => { const q = fi.value.trim().toLowerCase(); fo.replaceChildren(); if (q.length < 2) return; words = words || pages.map(g => plain(g.html));
  const hits = []; pages.forEach((g, i) => { if (i < 2) return; const t = titleAt(i).toLowerCase(), w = words[i].toLowerCase().indexOf(q), own = g.title && t.includes(q); if (own || w >= 0) hits.push([own ? (t === q ? 0 : t.startsWith(q) ? 1 : 2) + (/opener/.test(g.cls) ? .5 : 0) : 3, i, own ? 0 : w]); });
  hits.sort((a, b) => a[0] - b[0] || a[1] - b[1]).slice(0, 40).forEach(([, i, w]) => { const b = document.createElement('button'), n = document.createElement('b'), c = document.createElement('i'), s = document.createElement('span'), li = document.createElement('li'); b.type = 'button'; b.dataset.at = i;
    n.textContent = titleAt(i); c.textContent = (chapters.find(h => h[0] === pages[i].ch) || [])[1] || ''; const from = Math.max(0, words[i].lastIndexOf(' ', Math.max(0, w - 30))); s.textContent = (from ? '…' : '') + words[i].slice(w < 0 ? 0 : from, (w < 0 ? 0 : from) + 110).trim() + '…'; b.append(n, c, s); li.append(b); fo.append(li); });
  if (!hits.length){ const li = document.createElement('li'); li.textContent = 'Nothing in the book by that name.'; fo.append(li); } };
const shut = () => { fb.hidden = true; $('#bar').inert = stage.inert = false; $('#find').focus({preventScroll:true}); };
$('#find').onclick = () => { fb.hidden = false; $('#bar').inert = stage.inert = true; fi.focus(); fi.select(); };
fi.oninput = seek; fb.querySelector('.fr button').onclick = shut;
fo.onclick = e => { const b = e.target.closest('[data-at]'); if (b){ shut(); jump(+b.dataset.at); } };
fb.addEventListener('keydown', e => { e.stopPropagation(); if (e.key === 'Escape') shut(); if (e.key === 'Enter' && e.target === fi){ const b = fo.querySelector('button'); if (b){ e.preventDefault(); b.click(); } } });
const init = d => { if (!fromHash() && d && KEY.includes(d.at)) p = KEY.indexOf(d.at); two = !(stage.clientWidth - 24 >= 760); layout(); if (!book.children.length || !(Ls.children.length + Rs.children.length + Ss.children.length)) draw(); };
new ResizeObserver(layout).observe(stage);
window.claude?.hot?.snapshot?.(() => ({at:KEY[p]}));
window.claude?.hot?.ready ? window.claude.hot.ready(init) : init(window.claude?.hot?.data ?? {});
}
