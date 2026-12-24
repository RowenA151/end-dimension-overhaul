// The stories' player: a scene's button plays it, and the next finished scene follows by itself.
(() => {
  // Safari only streams from a host that serves byte ranges. Where a plain address fails, fetch the whole file and play that.
  // Used for the music too (tunes.js).
  const held = new Map(), players = new Set(), KEEP = 2; // whole files kept in memory: a film is up to 30 MB
  const gone = el => el instanceof HTMLVideoElement && !el.isConnected; // its page was turned (the music's Audio is never in the page)
  const drop = el => { el._want = null; if (el._load) el._load.abort(); el._load = null; };
  // one player sounds at a time: a new one pauses the rest and stops what they were still loading
  const solo = el => players.forEach(o => { if (gone(o)) players.delete(o); if (o !== el){ drop(o); o.pause(); } });
  const keep = (url, blob) => { held.set(url, URL.createObjectURL(blob));
    for (const [u, b] of [...held]){ if (held.size <= KEEP) break; if (u === url || [...players].some(p => !gone(p) && p.src === b)) continue; URL.revokeObjectURL(b); held.delete(u); } };
  window.PLAYMEDIA = async (el, url, note = () => {}) => {
    if (!players.has(el)){ players.add(el); el.addEventListener('play', () => solo(el)); }
    drop(el); solo(el); el._want = url; note(''); const ctl = el._load = new AbortController(), off = () => ctl.signal.aborted || gone(el);
    try { el.src = held.get(url) || url; await el.play(); return true; } catch (e) { if (off() || e.name === 'AbortError') return false; if (e.name === 'NotAllowedError' || held.has(url)) return e.name === 'NotAllowedError'; }
    try {
      const r = await fetch(url, {signal:ctl.signal}); if (!r.ok) throw 0;
      const all = +r.headers.get('content-length') || 0, rd = r.body.getReader(), bits = []; let got = 0;
      for (;;){ const {done, value} = await rd.read(); if (off()){ ctl.abort(); note(''); return false; } if (done) break; bits.push(value); got += value.length; note(`Loading, ${all ? Math.min(99, Math.round(got/all*100)) + '%' : (got/1e6).toFixed(1) + ' MB'}`); }
      keep(url, new Blob(bits, {type:/mp3$/.test(url) ? 'audio/mpeg' : 'video/mp4'}));
      note(''); el.src = held.get(url); await el.play().catch(() => { if (!off()) note('Ready. Press play.'); }); return true;
    } catch (e) { if (off()){ if (el._want === null) note(''); return false; } note('This did not load. Try again.'); return false; }
  };
  function play(b){ const root = b.closest('ol').parentElement, v = root.querySelector('video'), f = b.dataset.film;
    root.querySelectorAll('[data-film]').forEach(x => x.setAttribute('aria-pressed', x === b)); v._on = f; v.controls = true; const big = root.querySelector('.big'); if (big) big.remove(); v.poster = `films/${f}.jpg`;
    window.PLAYMEDIA(v, b.dataset.src || `films/${f}.mp4`, t => { root.querySelector('.wait').textContent = t; }); }
  document.addEventListener('click', e => { const t = e.target; if (!t.closest) return; const b = t.closest('[data-film]') || (t.closest('.story .big') && t.closest('.story').parentElement.querySelector('[data-film]')); if (b) play(b); });
  document.addEventListener('ended', e => { const v = e.target; if (!v._on || !v.closest('.story')) return;
    const L = [...v.closest('.story').parentElement.querySelectorAll('[data-film]')], n = L[L.findIndex(b => b.dataset.film === v._on) + 1]; if (n) play(n); }, true);
  document.addEventListener('loadedmetadata', e => { const v = e.target; if (v.videoWidth && v.closest('.story')) v.style.aspectRatio = `${v.videoWidth}/${v.videoHeight}`; }, true); // some of the list's films are wider than others
  // a page's own film (guide.pages.js, `reel`): plays without sound while its page is open; a tap starts it over with sound
  const calm = matchMedia('(prefers-reduced-motion: reduce)').matches || (navigator.connection && navigator.connection.saveData);
  const seenNow = v => { const r = v.getBoundingClientRect(); return !document.hidden && r.width > 0 && r.right > 0 && r.left < innerWidth && r.bottom > 0 && r.top < innerHeight; };
  const quiet = v => { v._loud = false; v.muted = v.loop = true; v.controls = false; v._no = true; v.closest('.reel')?.classList.remove('on'); }; // it did not play: the next tap tries again
  document.addEventListener('click', e => { const f = e.target.closest && e.target.closest('.reel'); if (!f) return; const v = f.querySelector('video'); if (v._loud || !e.target.closest('.big, video')) return;
    v._loud = true; v.muted = false; v.loop = false; v.controls = true; f.classList.add('on'); v.pause(); if (v.src) v.currentTime = 0; window.PLAYMEDIA(v, f.dataset.reel, t => { f.querySelector('.wait').textContent = t; }).then(ok => { if (!ok) quiet(v); }); });
  setInterval(() => document.querySelectorAll('.reel video').forEach(v => { const on = seenNow(v);
    if (v._loud){ if (!on && document.fullscreenElement !== v && !v.webkitDisplayingFullscreen && !document.hidden){ drop(v); v.pause(); } return; }
    if (!on){ if (!v.paused) v.pause(); return; } if (calm || !v.paused || v._no) return;
    const url = v.closest('.reel').dataset.reel; v.muted = true; if (!v.src) v.src = held.get(url) || url; v.play().catch(e => { if (e.name !== 'AbortError') v._no = true; }); }), 400);
  // turned away from: stop
  setInterval(() => document.querySelectorAll('.story video').forEach(v => { if ((v.paused && !v._want) || document.fullscreenElement === v || v.webkitDisplayingFullscreen) return; const r = v.getBoundingClientRect(); if (!r.width || r.right < 0 || r.left > innerWidth){ if (v.paused) drop(v); else v.pause(); } }), 400);
})();
