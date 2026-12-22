// Drives a scene one frame at a time for shoot.js: FILM.load(id), FILM.seek(t), FILM.shot(t) -> JPEG.
{
const TH = window.THREE; let S = null, R = null, post = null, cam = null, W = 1280, H = 576, last = 0; let sd = 1;
Math.random = () => { sd = (sd + 0x6D2B79F5) | 0; let t = Math.imul(sd ^ sd >>> 15, 1 | sd); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0)/4294967296; };
window.FILM = {
  async load(id, w=1280, h=576){ W = w; H = h; const cv = document.createElement('canvas'); document.body.appendChild(cv); R = new TH.WebGLRenderer({canvas:cv, antialias:false, preserveDrawingBuffer:true, powerPreference:'high-performance'}); R.setPixelRatio(1); R.setSize(W, H); R.shadowMap.enabled = true; R.shadowMap.type = TH.PCFSoftShadowMap; post = new Post(R, W, H); cam = new TH.PerspectiveCamera(40, W/H, .1, 2000);
    S = window.TR.SCENES[id](); for (let i=0;i<600 && !S.ready();i++) await new Promise(r => setTimeout(r, 50)); await new Promise(r => setTimeout(r, 400)); if (!S.ready()) throw new Error('models did not load'); return {dur:S.dur, shots:S.shots.map(s => s[0])}; },
  seek(t){ const n = Math.max(0, t - 4); if (n > 0) S.step(n); last = n; while (last < t - 1e-6){ last = Math.min(t, last + 1/24); S.step(last); S.camera(last); } },
  draw(t){ S.step(t); last = t; const c = S.camera(t); cam.position.copy(c.p); cam.up.set(0,1,0); cam.lookAt(c.look); if (c.roll) cam.rotateZ(c.roll); cam.fov = c.fov; cam.updateProjectionMatrix(); cam.updateMatrixWorld();
    const L = S.X.look, C = v => v.isColor ? v : new TH.Color(v), k = S.X.key; post.render(S.scene, cam, k, Object.assign({}, L, {top:C(L.top), hor:C(L.hor), low:C(L.low), glow:C(L.glow), shaft:C(L.shaft), sun:k.position.clone().sub(k.target.position).normalize(), t, focus:c.focus, ap:c.ap ?? L.ap ?? .5, ex:(L.ex ?? 1)*(c.ex ?? 1), dark:Math.max(c.dark, S.X.dark || 0), white:S.X.white || 0})); },
  shot(t, q=.95){ this.draw(t); return R.domElement.toDataURL('image/jpeg', q); },
  log: () => window.FILMLOG, dbg: () => S.X.dbg, X: () => S.X, stepOnly: t => S.step(t)
};
}
