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
  log: () => window.FILMLOG, dbg: () => S.X.dbg,
  // on real terrain (X.R): moments when the camera stands in rock, rock hides the hero from it, or the hero runs into rock
  clash(step=.25){ const X = S.X, out = [], P = X.P.g, r = .35; this.seek(0); for (let t=0;t<S.dur;t+=1/24){ S.step(t); const c = S.camera(t); if (Math.round(t*24) % Math.round(step*24)) continue; const b = X.pc || P.position.clone(), a = c.p, n = Math.ceil(a.distanceTo(b)*4), why = []; for (const [i,j,k] of [[0,0,0],[r,0,0],[-r,0,0],[0,r,0],[0,-r,0],[0,0,r],[0,0,-r]]) if (X.R.solid({x:a.x+i, y:a.y+j, z:a.z+k})){ why.push('camera in rock'); break; }
    for (let i=2;i<n;i++) if (X.R.solid(a.clone().lerp(b, i/n))){ why.push('hero hidden'); break; } if (X.R.solid(b)) why.push('hero in rock'); if (X.D && X.D.g.visible && X.R.solid(X.D.g.position)) why.push('mount in rock'); if (why.length) out.push([+t.toFixed(2), why.join(', '), [a.x,a.y,a.z].map(v => +v.toFixed(1)).join(' '), [b.x,b.y,b.z].map(v => +v.toFixed(1)).join(' ')]); } return out; }, X: () => S.X, stepOnly: t => S.step(t)
};
}
