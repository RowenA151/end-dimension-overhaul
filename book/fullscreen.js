// Double-click (or double-tap) any 3D view or trailer to fill the screen with it; the same again, Esc or the button
// leaves. Uses the browser's real full screen where the page is allowed it, and the whole window where it is not
// (inside the artifact frame, and on iPhone).
{
const ov = document.createElement('div');
ov.id = 'full'; ov.hidden = true; ov.setAttribute('role', 'dialog'); ov.setAttribute('aria-modal', 'true'); ov.setAttribute('aria-label', 'Full screen');
ov.innerHTML = '<button type="button" class="fx" aria-label="Leave full screen">Close</button>';
document.body.appendChild(ov);
let fig = null, slot = null;
const kick = () => window.WORLD && window.WORLD.mount();
function open(f){
  fig = f; slot = document.createElement('div'); slot.style.height = f.offsetHeight + 'px'; f.replaceWith(slot); ov.appendChild(f);
  ov.hidden = false; ov.querySelector('.fx').focus({preventScroll:true}); kick();
  const go = ov.requestFullscreen || ov.webkitRequestFullscreen; if (go) try { const p = go.call(ov); if (p && p.then) p.then(() => { if (!fig) document.exitFullscreen().catch(() => {}); }, () => {}); } catch (e) {}
}
function close(){
  if (!fig) return; const f = fig, s = slot; fig = slot = null;
  if (s.isConnected) s.replaceWith(f); else f.remove(); // the page was turned meanwhile
  ov.hidden = true; if (document.fullscreenElement) document.exitFullscreen().catch(() => {}); kick();
}
const toggle = f => fig ? close() : f && open(f);
document.addEventListener('dblclick', e => { const v = e.target.closest('.v3d'); if (!v || e.target.closest('button,input')) return; e.preventDefault(); if (!touch) toggle(v.closest('figure')); });
// touch screens don't always send dblclick where the page handles the touches itself
let last = null, touch = false, down = null;
document.addEventListener('pointerdown', e => { touch = e.pointerType === 'touch'; down = touch ? [e.clientX, e.clientY] : null; }, true);
document.addEventListener('pointerup', e => {
  const v = down && e.target.closest('.v3d'); if (!v || e.target.closest('button,input') || Math.hypot(e.clientX-down[0], e.clientY-down[1]) > 12){ last = null; return; }
  const n = e.timeStamp; if (last && last.v === v && n - last.t < 380){ last = null; toggle(v.closest('figure')); } else last = {v, t:n};
}, true);
document.addEventListener('click', e => { const b = e.target.closest('[data-act=full]'); if (b){ e.stopPropagation(); toggle(b.closest('figure')); } }, true);
ov.addEventListener('click', e => { if (e.target.closest('.fx')) return close(); const b = e.target.closest('[data-act]'); if (b && b.dataset.act !== 'full' && window.WORLD) window.WORLD.act(b.closest('figure'), b.dataset.act, b.dataset.k); });
ov.addEventListener('input', e => { if (e.target.dataset.act && window.WORLD) window.WORLD.act(e.target.closest('figure'), e.target.dataset.act, e.target.value); });
document.addEventListener('keydown', e => { if (!fig) return; e.stopPropagation(); if (e.key === 'Escape'){ e.preventDefault(); close(); } }, true);
for (const n of ['fullscreenchange', 'webkitfullscreenchange']) document.addEventListener(n, () => { if (!document.fullscreenElement && !document.webkitFullscreenElement && fig) close(); });
}
