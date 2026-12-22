// The stories' player: a scene's button plays it, and the next finished scene follows by itself.
(() => {
  // Safari only streams from a host that serves byte ranges. Where a plain address fails, fetch the whole file and play that.
  // Used for the music too (tunes.js).
  const held = {};
  window.PLAYMEDIA = async (el, url, note = () => {}) => {
    const mine = el._want = url; note('');
    try { el.src = held[url] || url; await el.play(); return true; } catch (e) { if (el._want !== mine || e.name === 'AbortError') return false; if (e.name === 'NotAllowedError' || held[url]) return e.name === 'NotAllowedError'; }
    try {
      const r = await fetch(url); if (!r.ok) throw 0;
      const all = +r.headers.get('content-length') || 0, rd = r.body.getReader(), bits = []; let got = 0;
      for (;;){ const {done, value} = await rd.read(); if (done) break; bits.push(value); got += value.length; if (el._want === mine) note(`Loading, ${all ? Math.min(99, Math.round(got/all*100)) + '%' : (got/1e6).toFixed(1) + ' MB'}`); }
      held[url] = URL.createObjectURL(new Blob(bits, {type:/mp3$/.test(url) ? 'audio/mpeg' : 'video/mp4'}));
      if (el._want !== mine) return false; note(''); el.src = held[url]; await el.play().catch(() => note('Ready. Press play.')); return true;
    } catch (e) { if (el._want === mine) note('This did not load. Try again.'); return false; }
  };
  function play(b){ const root = b.closest('ol').parentElement, v = root.querySelector('video'), f = b.dataset.film;
    root.querySelectorAll('[data-film]').forEach(x => x.setAttribute('aria-pressed', x === b)); v._on = f; v.controls = true; const big = root.querySelector('.big'); if (big) big.remove(); v.poster = `films/${f}.jpg`;
    window.PLAYMEDIA(v, `films/${f}.mp4`, t => { root.querySelector('.wait').textContent = t; }); }
  document.addEventListener('click', e => { const t = e.target; if (!t.closest) return; const b = t.closest('[data-film]') || (t.closest('.story .big') && t.closest('.story').parentElement.querySelector('[data-film]')); if (b) play(b); });
  document.addEventListener('ended', e => { const v = e.target; if (!v._on || !v.closest('.story')) return;
    const L = [...v.closest('.story').parentElement.querySelectorAll('[data-film]')], n = L[L.findIndex(b => b.dataset.film === v._on) + 1]; if (n) play(n); }, true);
  // turned away from: stop
  setInterval(() => document.querySelectorAll('.story video').forEach(v => { if (v.paused || document.fullscreenElement === v || v.webkitDisplayingFullscreen) return; const r = v.getBoundingClientRect(); if (!r.width || r.right < 0 || r.left > innerWidth) v.pause(); }), 400);
})();
