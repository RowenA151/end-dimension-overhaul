// Zoom viewer: tap any picture (or the magnifier in the bar for the open pages) to see it full screen,
// then pinch, double-tap, drag, scroll-wheel or use the + / − buttons. Works on phones inside the artifact frame,
// where the browser's own pinch-zoom doesn't reach the page.
{
const $ = s => document.querySelector(s);
const ov = document.createElement('div');
ov.id = 'zoom'; ov.hidden = true; ov.setAttribute('role', 'dialog'); ov.setAttribute('aria-modal', 'true'); ov.setAttribute('aria-label', 'Zoomed view');
ov.innerHTML = `<div class="zv"><div class="zc"></div></div>
<div class="zt"><button type="button" data-z="out" aria-label="Zoom out">−</button><button type="button" data-z="fit" aria-label="Fit">Fit</button><button type="button" data-z="in" aria-label="Zoom in">+</button><button type="button" data-z="close" aria-label="Close">✕</button></div>
<p class="zh">Pinch or double-tap to zoom · drag to move</p>`;
document.body.appendChild(ov);
const view = ov.querySelector('.zv'), con = ov.querySelector('.zc');
let s = 1, x = 0, y = 0, fit = 1, last = null, opener = null;

const apply = () => { con.style.transform = `translate(${x}px,${y}px) scale(${s})`; };
const clamp = () => {
  const vw = view.clientWidth, vh = view.clientHeight, cw = con.offsetWidth * s, ch = con.offsetHeight * s;
  x = cw <= vw ? (vw - cw) / 2 : Math.min(0, Math.max(vw - cw, x));
  y = ch <= vh ? (vh - ch) / 2 : Math.min(0, Math.max(vh - ch, y));
};
const zoomAt = (ns, cx, cy) => {
  ns = Math.max(fit * .5, Math.min(fit * 8, ns));
  const r = view.getBoundingClientRect(), px = cx - r.left, py = cy - r.top;
  x = px - (px - x) * ns / s; y = py - (py - y) * ns / s; s = ns; clamp(); apply();
};
const toFit = () => {
  const vw = view.clientWidth, vh = view.clientHeight, cw = con.offsetWidth, ch = con.offsetHeight;
  // A picture fits whole; a tall page starts at full width, at its top, rather than shrunk to an unreadable strip.
  fit = con.dataset.kind === 'img' ? Math.min(vw / cw, vh / ch) : Math.min(vw / cw, 1.4);
  s = fit; x = 0; y = 0; clamp(); apply();
};

function open(node, kind){
  opener = document.activeElement; $('#bar').inert = true; $('#stage').inert = true;
  con.replaceChildren(node); con.dataset.kind = kind; ov.hidden = false; document.body.classList.add('zooming');
  const go = () => requestAnimationFrame(toFit);
  if (node.tagName === 'IMG' && !node.complete){ node.addEventListener('load', go, {once:true}); node.addEventListener('error', go, {once:true}); } else go();
  ov.querySelector('[data-z="close"]').focus({preventScroll:true});
}
function close(){ ov.hidden = true; con.replaceChildren(); document.body.classList.remove('zooming'); $('#bar').inert = false; $('#stage').inert = false; if (opener && opener.focus) opener.focus({preventScroll:true}); opener = null; }

// Pictures: the design sheets, in-game shots and any other <img> in the book.
$('#book').addEventListener('click', e => {
  const img = e.target.closest('.pg img'); if (!img) return;
  e.preventDefault(); e.stopPropagation(); img.tabIndex = -1; img.focus({preventScroll:true});
  const big = new Image(); big.src = img.currentSrc || img.src; big.alt = img.alt; big.draggable = false;
  open(big, 'img');
}, true);

// Pages: the magnifier copies the open page (or both open pages) into the viewer. 3D views stay in the book.
const zb = document.createElement('button');
zb.type = 'button'; zb.id = 'zoompg'; zb.setAttribute('aria-label', 'Zoom the open pages'); zb.title = 'Zoom the open pages'; zb.textContent = '🔍';
$('#cnt').before(zb);
zb.addEventListener('click', () => {
  const pcs = [...document.querySelectorAll('#book .pg:not(.empty) .pc')]; if (!pcs.length) return;
  const wrap = document.createElement('div'); wrap.className = 'zpages';
  for (const pc of pcs){
    const pg = pc.closest('.pg'), d = document.createElement('article'); d.className = 'pg zpage ' + (pg.className.replace(/\b(l|r|pg)\b/g, '').trim());
    const h = pg.querySelector('header'); if (h) d.appendChild(h.cloneNode(true));
    const c = pc.cloneNode(true); c.classList.remove('more');
    c.querySelectorAll('figure.f3').forEach(f => { const n = document.createElement('p'); n.className = 'small z3'; n.textContent = '3D view: close this to turn it in the book. ' + (f.querySelector('figcaption')?.textContent || ''); f.replaceWith(n); });
    const src = [...pc.querySelectorAll('canvas[data-thumb]')];
    c.querySelectorAll('canvas[data-thumb]').forEach((cv, i) => { try { cv.getContext('2d').drawImage(src[i], 0, 0); } catch (_) {} });
    c.querySelectorAll('[id]').forEach(n => n.removeAttribute('id'));
    d.appendChild(c); wrap.appendChild(d);
  }
  open(wrap, 'page');
});

// Contents links in a copied page still work: close the viewer and go there in the book.
con.addEventListener('click', e => { const g = e.target.closest('[data-go]'); if (!g) return; const key = g.dataset.go; close(); const sel = $('#chap'); sel.value = key; sel.dispatchEvent(new Event('change')); });

// Gestures.
const pts = new Map(); let pinch = null, tap = 0, tapAt = null;
view.addEventListener('pointerdown', e => {
  pts.set(e.pointerId, {x:e.clientX, y:e.clientY});
  if (pts.size === 2){ const [a, b] = [...pts.values()]; pinch = {d:Math.hypot(a.x - b.x, a.y - b.y), s}; tap = 0; }
  else { last = {x:e.clientX, y:e.clientY};
    const now = Date.now(); if (now - tap < 300 && tapAt && Math.hypot(e.clientX - tapAt.x, e.clientY - tapAt.y) < 30){ zoomAt(s > fit * 1.2 ? fit : fit * 2.5, e.clientX, e.clientY); tap = 0; } else { tap = now; tapAt = {x:e.clientX, y:e.clientY}; } }
});
view.addEventListener('pointermove', e => {
  if (!pts.has(e.pointerId)) return; pts.set(e.pointerId, {x:e.clientX, y:e.clientY});
  // Capture only once the finger moves, so a plain tap still clicks what it lands on.
  if (!view.hasPointerCapture(e.pointerId)) try { view.setPointerCapture(e.pointerId); } catch (_) {}
  if (pts.size >= 2 && pinch){ const [a, b] = [...pts.values()]; zoomAt(pinch.s * Math.hypot(a.x - b.x, a.y - b.y) / pinch.d, (a.x + b.x) / 2, (a.y + b.y) / 2); }
  else if (last){ if (tapAt && Math.hypot(e.clientX - tapAt.x, e.clientY - tapAt.y) > 30) tap = 0; x += e.clientX - last.x; y += e.clientY - last.y; last = {x:e.clientX, y:e.clientY}; clamp(); apply(); }
});
const up = e => { pts.delete(e.pointerId); if (pts.size < 2) pinch = null; if (pts.size === 1){ const [a] = pts.values(); last = {...a}; } if (!pts.size) last = null; };
view.addEventListener('pointerup', up); view.addEventListener('pointercancel', up);
// Wheel pans; ctrl+wheel (a trackpad pinch) zooms.
view.addEventListener('wheel', e => { e.preventDefault(); if (e.ctrlKey) zoomAt(s * Math.exp(-e.deltaY * .01), e.clientX, e.clientY); else { x -= e.deltaX; y -= e.deltaY; clamp(); apply(); } }, {passive:false});
// iOS Safari sends its own gesture events for pinch; stop them zooming the whole frame.
['gesturestart', 'gesturechange'].forEach(t => ov.addEventListener(t, e => e.preventDefault()));
ov.querySelector('.zt').addEventListener('click', e => {
  const b = e.target.closest('[data-z]'); if (!b) return; const r = view.getBoundingClientRect(), cx = r.left + r.width / 2, cy = r.top + r.height / 2;
  ({in:() => zoomAt(s * 1.5, cx, cy), out:() => zoomAt(s / 1.5, cx, cy), fit:toFit, close})[b.dataset.z]();
});
document.addEventListener('keydown', e => {
  if (ov.hidden) return; e.stopImmediatePropagation();
  const pan = {ArrowLeft:[60,0], ArrowRight:[-60,0], ArrowUp:[0,60], ArrowDown:[0,-60]}[e.key];
  if (pan){ e.preventDefault(); x += pan[0]; y += pan[1]; clamp(); apply(); }
  else if (e.key === 'Tab'){ const bs = [...ov.querySelectorAll('.zt button')], i = bs.indexOf(document.activeElement); e.preventDefault(); bs[(i + (e.shiftKey ? bs.length - 1 : 1)) % bs.length].focus(); }
  else if (e.key === 'Escape') close(); else if (e.key === '+' || e.key === '=') zoomAt(s * 1.5, innerWidth / 2, innerHeight / 2); else if (e.key === '-') zoomAt(s / 1.5, innerWidth / 2, innerHeight / 2);
}, true);
addEventListener('resize', () => { if (!ov.hidden){ clamp(); apply(); } });
}
