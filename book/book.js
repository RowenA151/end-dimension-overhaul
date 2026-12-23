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

let two = true, p = 0, busy = false;
const startOf = q => two ? (q <= 0 ? 0 : (q % 2 ? q : q - 1)) : q;

function make(i, side){
  if (i < 0 || i >= pages.length) return blank(side);
  const pg = pages[i], el = document.createElement('article');
  el.className = `pg ${side} ${pg.cls||''}`;
  const tabs = (two ? (side === 'l' ? [-1] : [1]) : [-1, 1]).filter(d => i + d >= 0 && i + d < pages.length).map(d => `<button type="button" class="turn ${d<0?'tl':'tr'}" data-turn="${d}" aria-label="${d<0?'Previous':'Next'} page"><span>${d<0?'‹':'›'}</span></button>`).join('');
  el.innerHTML = (pg.title && !/opener/.test(pg.cls) ? `<header>${(chapters.find(c => c[0] === pg.ch) || [])[1] || ''}</header>` : '') + `<div class="pc">${pg.html}</div>` + (i ? `<footer>${i}</footer>` : '') + tabs;
  const toc = el.querySelector('#toc');
  if (toc) toc.innerHTML = chapters.slice(1).map(([k,t,pic]) => `<button type="button" data-go="${k}" style="background-image:linear-gradient(transparent 30%,rgba(13,7,24,.7)),url(shots/${pic}.jpg)"><span>${t}</span><b>${firstOf[k]}</b></button>`).join('');
  return el;
}
function blank(side){ const d = document.createElement('div'); d.className = `pg ${side} empty`; return d; }
function mount(){ window.WORLD && window.WORLD.mount(book); book.querySelectorAll('.pg:not(.empty) .pc').forEach(pc => pc.classList.toggle('more', pc.scrollHeight > pc.clientHeight + 4)); }

function layout(){
  const W = stage.clientWidth - 24, H = stage.clientHeight - 16, A = .72;
  let ph = Math.min(H, (W/2)/A), pw = ph*A;
  const t = W >= 760 && pw >= 330;
  if (!t){ ph = Math.min(H, W/A); pw = Math.min(W, ph*A); if (W < 520){ pw = W; ph = Math.min(H, Math.max(pw/A, H)); } }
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
  try { history.replaceState(null, '', '#' + (ch === 'cover' ? 'cover' : ch)); } catch(e){}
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
  const g = e.target.closest('[data-go]'); if (g) return jump(firstOf[g.dataset.go]);
  const pg = e.target.closest('[data-page]'); if (pg){ const at = c => pages.findIndex(q => q.title === pg.dataset.page && !/opener/.test(q.cls) && (!c || q.ch === c)), i = pg.dataset.ch ? at(pg.dataset.ch) : -1; return jump(i < 0 ? at() : i); } // two chapters may share a title
  const b = e.target.closest('[data-act],[data-dye]'); if (!b || b.tagName === 'INPUT') return;
  const fig = b.closest('figure'); if (!fig || !window.WORLD) return;
  if (b.dataset.dye) return window.WORLD.act(fig, 'dye', b.dataset.dye);
  window.WORLD.act(fig, b.dataset.act, b.dataset.k);
});
book.addEventListener('input', e => { if (!window.WORLD) return; if (e.target.id === 'crack') window.WORLD.act(e.target.closest('figure'), 'crack', e.target.value); if (e.target.dataset.act) window.WORLD.act(e.target.closest('figure'), e.target.dataset.act, e.target.value); if (e.target.classList.contains('seek')) window.WORLD.act(e.target.closest('figure'), 'seek', e.target.value); });
let sx = null, sy = 0;
book.addEventListener('pointerdown', e => { if (e.target.closest('.v3d,video,button,input,select,.tw,.ctl')) { sx = null; return; } sx = e.clientX; sy = e.clientY; });
book.addEventListener('pointerup', e => { if (sx === null) return; const dx = e.clientX - sx, dy = e.clientY - sy; sx = null; if (Math.abs(dx) > 50 && Math.abs(dx) > Math.abs(dy)*1.4) go(dx < 0 ? 1 : -1); });
const fromHash = () => { const h = location.hash.slice(1); if (h && h in firstOf) { p = firstOf[h]; return true; } return false; };
addEventListener('hashchange', () => { const h = location.hash.slice(1); if (h in firstOf && startOf(firstOf[h]) !== startOf(p)) jump(firstOf[h]); });
const init = d => { if (!fromHash() && d && typeof d.p === 'number') p = d.p; two = !(stage.clientWidth - 24 >= 760); layout(); if (!book.children.length || !(Ls.children.length + Rs.children.length + Ss.children.length)) draw(); };
new ResizeObserver(layout).observe(stage);
window.claude?.hot?.snapshot?.(() => ({p}));
window.claude?.hot?.ready ? window.claude.hot.ready(init) : init(window.claude?.hot?.data ?? {});
}
