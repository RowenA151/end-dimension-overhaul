// Actors: a real creature model (creatures/<id>.js) placed in a scene and driven by a schedule of its own clips.
// The trailers (trailers*.js) are cast from these.
{
const W = window.WK, {TH, V3, kf} = W, rad = TH.MathUtils.degToRad;
// ---------- the GeckoLib sampler (as in world.js) ----------
function mobSample(k, t){
  if (k.length === 1 || t <= k[0][0]) return k[0][1];
  const z = k[k.length-1]; if (t >= z[0]) return z[1];
  let i = 0; while (k[i+1][0] < t) i++;
  const a = k[i], b = k[i+1], p0 = (k[i-1] || a)[1], p3 = (k[i+2] || b)[1], u = (t - a[0])/(b[0] - a[0]), u2 = u*u, u3 = u2*u;
  if (a[2] === 2) return a[1];
  if (a[2] === 1 || b[2] === 1) return a[1].map((x,j) => x + (b[1][j] - x)*u);
  return a[1].map((x,j) => .5*(2*x + (-p0[j] + b[1][j])*u + (2*p0[j] - 5*x + 4*b[1][j] - p3[j])*u2 + (-p0[j] + 3*x - 3*b[1][j] + p3[j])*u3));
}

// ---------- actors: one real model, placed in a scene and driven by a schedule of its animations ----------
// id 'the-first@mender' wears the role's pieces and texture; o.lith names a Lith variant (its var_<v> bone; 'bare' shows none).
// a variant wears a body and a skin of its own (creatures/variants.js) and plays its parent's clips
const VARIANT = ['gale-scutter','hushed-scutter','storm-shardmole','eggshell-knucklebone','hushed-peeled','overfull'], VB = {};
const bodyOf = (id, cb) => VARIANT.includes(id) ? VB[id] ? cb(VB[id]) : W.mobLoad('variants', V => { const v = V && V[id]; if (!v) return cb(null); W.mobLoad(v.parent, P => { if (!P) return cb(null); if (!VB[id]){ const tx = u => { const t = new TH.TextureLoader().load(u); t.magFilter = t.minFilter = TH.NearestFilter; t.generateMipmaps = false; return t; }; VB[id] = {...v.body, anims:v.body.anims || P.anims, wears:{of:v.parent, map:tx(v.skin), glow:tx(v.glow)}}; } cb(VB[id]); }); }) : W.mobLoad(id, cb);
function actor(parent, id, o={}){
  const A = {g:new TH.Group(), M:null, an:{}, yaw:0, ready:false, op:1, h:1};
  const holder = new TH.Group(); holder.rotation.y = Math.PI;
  const root = new TH.Group(); root.scale.setScalar((o.s || 1)/16); holder.add(root); A.g.add(holder); parent.add(A.g);
  A.inner = holder;
  bodyOf(id.split('@')[0], D => {
    if (!D) return;
    A.M = W.mobBuild(D, o.lith ? 'lith' : D.wears ? D.wears.of : id, root); if (D.wears) root.traverse(m => { if (m.isMesh){ m.material.map = D.wears.map; m.material.emissive = new TH.Color('#ffffff'); m.material.emissiveMap = D.wears.glow; } });
    D.anims.forEach(a => A.an[a.n] = a);
    if (o.lith) for (const n in A.M.bones) if (n.startsWith('var_')) A.M.bones[n].visible = n === 'var_' + o.lith;
    A.mats = []; root.traverse(m => { if (m.isMesh && !A.mats.includes(m.material)) A.mats.push(m.material); });
    A.mats.forEach(m => m.userData.t0 = m.transparent);
    // its size in blocks (rest pose)
    const keep = [A.g.position.clone(), A.g.rotation.y, A.g.scale.clone()]; A.g.position.set(0,0,0); A.g.rotation.y = 0; A.g.scale.set(1,1,1); A.g.updateMatrixWorld(true);
    const box = new TH.Box3(); root.traverseVisible(m => { if (m.isMesh){ m.geometry.computeBoundingBox(); box.union(m.geometry.boundingBox.clone().applyMatrix4(m.matrixWorld)); } });
    A.box = box; A.h = box.max.y; A.g.position.copy(keep[0]); A.g.rotation.y = keep[1]; A.g.scale.copy(keep[2]);
    A.ready = true; if (A.last) A.pose(...A.last);
  });
  const acc = {};
  const addAnim = (name, lt, w) => {
    const a = A.an[name]; if (!a || w <= 0) return;
    const tm = a.loop === 'loop' ? lt % a.len : Math.min(lt, a.len);
    for (const b of a.bones){
      const e = acc[b.n] || (acc[b.n] = [0,0,0,0,0,0,0,0,0]);
      if (b.ch.rotation){ const v = mobSample(b.ch.rotation, tm); e[0] += v[0]*w; e[1] += v[1]*w; e[2] += v[2]*w; }
      if (b.ch.position){ const v = mobSample(b.ch.position, tm); e[3] += v[0]*w; e[4] += v[1]*w; e[5] += v[2]*w; }
      if (b.ch.scale){ const v = mobSample(b.ch.scale, tm); e[6] += (v[0]-1)*w; e[7] += (v[1]-1)*w; e[8] += (v[2]-1)*w; }
    }
  };
  // pose(name, lt, prevName, prevLt, blend 0..1)
  A.pose = (name, lt, pn, plt, w=1) => {
    A.last = [name, lt, pn, plt, w]; if (!A.ready) return;
    for (const k in acc) delete acc[k];
    addAnim(name, lt, w); if (pn && w < 1) addAnim(pn, plt, 1 - w);
    for (const n in A.M.bones){
      const g = A.M.bones[n], r = A.M.rest[n], e = acc[n];
      const k = r.s ? r.s.x : 1;
      g.position.copy(r.p); g.rotation.copy(r.r); g.scale.setScalar(k);
      if (!e) continue;
      g.rotation.x += rad(e[0]); g.rotation.y += rad(e[1]); g.rotation.z += rad(e[2]);
      g.position.x += e[3]; g.position.y += e[4]; g.position.z += e[5];
      g.scale.set(k*Math.max(1+e[6],1e-4), k*Math.max(1+e[7],1e-4), k*Math.max(1+e[8],1e-4));
    }
  };
  // seq([[t0,'anim'], ...], t): the last entry at or before t plays, blended over .3 s from the one before it.
  A.seq = (sched, t, bl=.3) => {
    let i = 0; while (i+1 < sched.length && sched[i+1][0] <= t) i++;
    const c = sched[i], lt = Math.max(0, t - c[0]), p = sched[i-1];
    A.cur = c[1]; A.lt = lt;
    A.pose(c[1], lt, p && p[1], p ? c[0] - p[0] : 0, p ? Math.min(1, lt/bl) : 1);
  };
  A.face = y => { A.yaw = y; A.g.rotation.set(0, y, 0); };
  // stand on a surface: up is its normal, fwd where the head points
  A.orient = (up, fwd) => { const u = up.clone().normalize(), f = fwd.clone().sub(u.clone().multiplyScalar(fwd.dot(u))).normalize(), x = u.clone().cross(f); A.g.quaternion.setFromRotationMatrix(new TH.Matrix4().makeBasis(x, u, f)); };
  A.at = (p, y) => { A.g.position.copy(p); if (y !== undefined) A.face(y); };
  // follow a kf path; faces where it is going (or where it last went)
  A.path = (keys, t, off=0) => {
    const p = kf(keys, t); A.g.position.copy(p);
    for (let k=.08; k<4; k+=.08){ const a = kf(keys, t+k*.25), b = kf(keys, t-k); const d = a.clone().sub(b); d.y = 0; if (d.length() > .04){ A.face(Math.atan2(d.x, d.z) + off); break; } }
    return p;
  };
  A.fade = f => { if (!A.ready || A.op === f) return; A.op = f; A.mats.forEach(m => { m.transparent = f < 1 || m.userData.t0; m.opacity = f; m.depthWrite = f >= 1 && !m.userData.t0; m.needsUpdate = true; }); };
  A.bone = n => A.M && A.M.bones[n];
  A.wpos = (n, out=V3()) => { const b = A.bone(n); if (!b) return out.copy(A.g.position); A.g.updateMatrixWorld(true); return b.getWorldPosition(out); };
  A.top = () => A.g.position.clone().add(V3(0, A.h*A.g.scale.y + .5, 0));
  return A;
}

W.actor = actor;
}
