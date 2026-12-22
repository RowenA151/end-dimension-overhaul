// The music page's play buttons: 40 seconds of each piece from music/, one at a time, stopped when the page is turned.
(() => { const audio = new Audio(); let on = null;
  const stop = () => { audio._want = null; audio.pause(); if (on) on.setAttribute('aria-pressed', 'false'); on = null; };
  audio.addEventListener('ended', stop); audio.addEventListener('pause', () => { if (audio.paused && !audio._want) stop(); }); // a film started: the music gives way
  document.addEventListener('click', e => { const b = e.target.closest && e.target.closest('[data-tune]'); if (!b) return;
    const same = b === on; stop(); if (same) return;
    on = b; b.setAttribute('aria-pressed', 'true'); window.PLAYMEDIA(audio, `music/${b.dataset.tune}.mp3`).then(ok => !ok && on === b && stop()); });
  setInterval(() => { if (!on) return; const r = on.getBoundingClientRect(); if (!on.isConnected || !r.width || r.right < 0 || r.left > innerWidth) stop(); }, 400);
})();
