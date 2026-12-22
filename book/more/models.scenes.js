// Scenes for the models area: habitat films built from the mod's own GeckoLib models (creatures/<id>.js).
// Every creature here is the real model, posed with its own keyframes; the dioramas around them are blocks.
{
const W = window.WK;
const {TH, C, rng, hn, M, bx, VB, island, lights, V3, SC, ss, seg, kf, person, burst, showBurst, atmos, skyBg, beamBetween, beamMesh, itemModel, cloudBoxes, catModel, chorusPlant, wellHeartModel, shulkerModel} = W;
const rad = TH.MathUtils.degToRad;

// ---------- the GeckoLib sampler (copied from world.js) ----------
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
function actor(parent, id, o={}){
  const A = {g:new TH.Group(), M:null, an:{}, yaw:0, ready:false, op:1, h:1};
  const holder = new TH.Group(); holder.rotation.y = Math.PI;
  const root = new TH.Group(); root.scale.setScalar((o.s || 1)/16); holder.add(root); A.g.add(holder); parent.add(A.g);
  A.inner = holder;
  W.mobLoad(id.split('@')[0], D => {
    if (!D) return;
    A.M = W.mobBuild(D, o.lith ? 'lith' : id, root);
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

W.actor = actor; // the trailers (trailers.js) drive the same actors

// the breath storm as the mod draws it (BreathSky): each cloud box a see-through box whose every face is the soft
// square of its storm_puff sprite, so edges are soft and overlaps build up density (position, scale and opacity animate as before)
let CHIP = null;
function storm(list){
  if (!CHIP){ CHIP = new TH.BoxGeometry(1,1,1); const uv = CHIP.attributes.uv; for (let i=0;i<uv.count;i++) uv.setX(i, .5 + uv.getX(i)*.5); }
  list.forEach(m => { const o = m.material; m.geometry = CHIP; m.material = new TH.MeshBasicMaterial({map:W.btex('m:env/storm_puff'), color:o.color.clone(), transparent:true, opacity:Math.min(1, o.opacity*1.5), depthWrite:false}); m.material.userData.base = o.color.clone(); });
  return list;
}
// ---------- the film shell ----------
function filmScene(o){
  const s = new TH.Scene(); lights(s, o.amb ?? .75, o.dir ?? .85); if (o.atmos !== false) atmos(s, o.atmos || {});
  const L = Array.from({length:o.labels || 6}, () => ({t:'', p:V3(), hide:true}));
  const X = {s, L};
  o.build(X);
  return {scene:s, labels:L, cam:{fov:o.fov || 45},
    film:{dur:o.dur, steps:o.steps, cam:t => o.cam(t, X)},
    update(T, dt){
      L.forEach(l => l.hide = true); o.upd(this.ft, T, X, dt);
      const f = X.focus || V3(), jump = !X.f || Math.abs(this.ft - (X.lt ?? -9)) > .5;
      if (jump) X.f = f.clone(); else X.f.lerp(f, Math.min(1, dt*2.2)); X.lt = this.ft;
    }};
}
// a camera orbiting the focus: k = (azimuth, elevation, distance)
const oc = (f, k) => { f = f || V3(); const c = Math.cos(k.y); return {p:V3(f.x + k.z*c*Math.sin(k.x), f.y + k.z*Math.sin(k.y), f.z + k.z*c*Math.cos(k.x)), t:f.clone()}; };
const lab = (L, i, t, p, dy=0) => { L[i].hide = false; L[i].t = t; L[i].p.copy(p); L[i].p.y += dy; };
const arc = (a, b, u, h) => a.clone().lerp(b, u).add(V3(0, Math.sin(Math.PI*Math.min(1,Math.max(0,u)))*h, 0));
const cl = (x, a=0, b=1) => Math.max(a, Math.min(b, x));
const yawTo = (a, b) => Math.atan2(b.x - a.x, b.z - a.z);
// a pool of void tears set into the ground (top at y), with drifting glints
function tearPool(g, x, y, z, r, seed=1, col='#5a3f8a'){
  // Void Tears as the game draws them: the still-water texture (one per block) tinted with the biome's water colour
  // (the Chorus Grove's violet by default), faintly lit from within
  const t = W.btex('v:water_still', true), cg = new TH.CircleGeometry(r, 24), uv = cg.attributes.uv; for (let i=0;i<uv.count;i++) uv.setXY(i, uv.getX(i)*r*2, uv.getY(i)*r*2);
  const m = new TH.Mesh(cg, new TH.MeshLambertMaterial({map:t, color:col, emissive:new TH.Color(col), emissiveMap:t, emissiveIntensity:.55, transparent:true, opacity:.92})); m.rotation.x = -Math.PI/2; m.position.set(x, y + .025, z); g.add(m);
  const r2 = rng(seed), gl = [];
  for (let i=0;i<10;i++){ const a = r2()*6.28, d = Math.sqrt(r2())*r*.9; gl.push(bx(g, x+Math.cos(a)*d, y+.04, z+Math.sin(a)*d, .12, .02, .12, '#d6b8ff', {glow:1})); }
  return {m, gl, c:V3(x, y, z), r};
}
function tearSea(s, R, y, col='#3a1670'){
  const m = new TH.Mesh(new TH.PlaneGeometry(R*2, R*2), M(col, {glow:1, op:.9, flat:1})); m.rotation.x = -Math.PI/2; m.position.y = y; s.add(m);
  const r2 = rng(5); for (let i=0;i<90;i++) bx(s, (r2()-.5)*R*1.8, y+.03, (r2()-.5)*R*1.8, .2, .02, .2, '#cdb0ff', {glow:1});
  return m;
}
function orb(g, col, r=.18){ const m = new TH.Mesh(new TH.SphereGeometry(r, 10, 8), new TH.MeshBasicMaterial({color:col})); g.add(m); return m; }
function line(g, col){ const l = new TH.Line(new TH.BufferGeometry().setFromPoints([V3(),V3()]), new TH.LineBasicMaterial({color:col})); g.add(l); l.set = (a,b) => { l.geometry.attributes.position.array.set([a.x,a.y,a.z,b.x,b.y,b.z]); l.geometry.attributes.position.needsUpdate = true; }; return l; }
function puffs(g, n, col, size=.35){ return Array.from({length:n}, () => bx(g,0,0,0,size,size,size,col,{glow:1,op:.7})); }
function wellAt(s, x, y, z, sc=1){ const w = wellHeartModel(); w.position.set(x,y,z); w.scale.setScalar(sc); s.add(w); return w; }
const dome = (vb, cx, cy, cz, r, col) => { for (let x=-r;x<=r;x++) for (let z=-r;z<=r;z++){ const d = Math.hypot(x,z); if (d > r) continue; const h = Math.round((1 - d/r)*r*.5); for (let k=0;k<=h;k++) vb.add(cx+x, cy+k, cz+z, k===h ? col : C.es); } };
function torch(g){ const t = new TH.Group(); W.blk(t,'torch',0,.5,0); const l = new TH.PointLight(0xffc070, 0, 14, 1.4); l.position.y = .8; t.add(l); t.userData.light = l; g.add(t); return t; }

// =====================================================================================================================
// 1. Breath Grazers: nest, breath layer, orbs, flight
SC.models_grazer = () => filmScene({dur:36, labels:6, atmos:{R:30, y0:-2, h:24, col:'#ff9ae6', seed:21, biome:'chorus_grove'},
  steps:[[0,'A Breath Grazer herd rests packed together at its nest, low over the island (the nest rest lasts 3,600 ticks).'],
    [3,'Now and then a still Grazer lifts its lid for a look round: idle peek.'],
    [6,'Then the herd rises to graze the breath layer overhead (6,000 ticks in a living domain). Drift plays while they move.'],
    [11,'In the layer they feed, mouths open, filtering the dragon’s breath. After 1,200 ticks of feeding each breathes out a new cloud.'],
    [18,'They drift back down toward the nest. Each trails three orbs of breath on tethers.'],
    [21,'Hit an orb and it pops into Breath Gel: pop left plays, and a calm Grazer is startled.'],
    [24.5,'Pop a second orb and it flees for 200 ticks, rising and drifting away. The last orb is never taken.'],
    [30,'Popped orbs grow back one at a time, about five minutes each, and only while the Grazer is fed.']],
  cam:(t, X) => oc(X.f, kf([[0,.6,.35,11],[6,.2,.2,14],[11,-.3,.5,13],[18,.4,.25,13],[21,.9,.2,10],[26,.5,.3,16],[36,.6,.35,11]], t)),
  build(X){
    const {s} = X, vb = new VB(); island(vb,0,0,0,10,(x,z,n)=> n>.93?'domain_coral_block':C.es,23); for (let a=0;a<20;a++){ const x = Math.round(Math.cos(a/20*6.28)*4), z = Math.round(Math.sin(a/20*6.28)*4); vb.add(x,1,z, a%3 ? 'amethyst_block' : C.es2); } vb.build(s);
    X.cl = storm(cloudBoxes(s, 30, 12, 13.5, '#e48fd8', .16, 9)); X.cl.forEach(c => c.userData.o = c.scale.clone());
    X.gz = [0,1,2].map(i => actor(s, 'breath-grazer'));
    X.home = [V3(-1.4,1.3,.8), V3(1.5,1.4,.5), V3(0,1.5,-1.6)];
    X.sky = [V3(-6,13,2), V3(3,13.5,-4), V3(6,12.5,4)];
    X.pf = puffs(s, 18, '#ff9ae6', .5);
    X.pl = person(); s.add(X.pl);
    X.bulb = bx(s,0,0,0,.3,.3,.3,'#ff7ad8',{glow:1}); X.bulb2 = bx(s,0,0,0,.3,.3,.3,'#ff7ad8',{glow:1});
    X.b1 = burst(s,'#ff9ae6'); X.b2 = burst(s,'#ff9ae6');
  },
  upd(t, T, X){
    const {L} = X;
    X.gz.forEach((A,i) => {
      const h = X.home[i], k = X.sky[i];
      const wob = V3(Math.sin(T*.7+i)*.4, Math.sin(T*1.1+i*2)*.25, Math.cos(T*.6+i)*.4);
      let p;
      if (i === 2){
        p = kf([[0,h.x,h.y,h.z],[6,h.x,h.y,h.z],[10.5,k.x,k.y,k.z],[17.5,k.x,k.y,k.z],[21,3.5,4.5,-1],[24.5,3.5,4.5,-1],[25,3.6,5,-1.2],[29,14,13,-10],[33,8,6,-4],[36,h.x,h.y+.5,h.z]],t);
      } else p = kf([[0,h.x,h.y,h.z],[6+i*.4,h.x,h.y,h.z],[10.5+i*.4,k.x,k.y,k.z],[17.5,k.x,k.y,k.z],[22,h.x,h.y+.6,h.z],[36,h.x,h.y,h.z]],t);
      const moving = (t > 6 && t < 10.9) || (t > 17.5 && t < 22) || (i === 2 && t > 25 && t < 36);
      A.g.position.copy(p).add(t > 10.5 && t < 17.5 ? wob : wob.multiplyScalar(.3));
      A.face(i === 2 && t > 25 && t < 29 ? -2.4 : moving ? (t < 12 ? .6 + i : -.6 + i) : .9 + i*2.1);
      if (i === 2) A.seq([[0,'idle'],[6,'drift'],[10.5,'feed'],[17.5,'drift'],[21,'idle'],[21.2,'pop_left'],[22.6,'idle'],[24.5,'pop_right'],[25.3,'flee'],[29,'drift'],[33,'idle']], t);
      else A.seq([[0,'idle'],...(i===0?[[3,'idle_peek'],[6,'idle']]:[]),[6+i*.4,'drift'],[10.5+i*.4,'feed'],[17.5,'drift'],[21.4,'startled'],[22.2,'drift'],[22.6,'idle']], t);
      if (A.ready && i === 2){ A.bone('sac_left').visible = t < 21.8; A.bone('sac_right').visible = t < 25.1; }
    });
    // the clouds thin where they feed
    X.cl.forEach(c => { let m = 1; if (t > 10.5 && t < 18) X.gz.forEach(A => { const q = A.g.position.distanceTo(c.position); if (q < 5) m = Math.min(m, .35 + q/8); }); c.scale.set(c.userData.o.x*m, c.userData.o.y, c.userData.o.z*m); });
    X.pf.forEach((p,i) => { const A = X.gz[i%3], age = ((t*.5 + i*.29) % 1); p.visible = t > 14 && t < 18.5; p.position.copy(A.g.position).add(V3(Math.sin(i)*age*3, age*1.5 - .5, -age*3)); p.scale.setScalar(.4 + age*1.6); });
    const pp = kf([[0,9,.5,7],[18,9,.5,7],[21,4.6,.5,1.2],[36,4.6,.5,1.2]],t); X.pl.position.copy(pp); X.pl.userData.walk(T, t > 18 && t < 21); X.pl.rotation.y = yawTo(pp, X.gz[2].g.position);
    X.pl.children[5] && (X.pl.children[5].rotation.x = (t > 21 && t < 21.4) || (t > 24.4 && t < 24.8) ? -1.4 : 0);
    const g2 = X.gz[2].g.position;
    showBurst(X.b1, g2.clone().add(V3(-1,.8,-1)), (t-21.4)/.7); showBurst(X.b2, g2.clone().add(V3(1,.8,-1)), (t-24.8)/.7);
    X.bulb.visible = t > 21.5; X.bulb.position.copy(kf([[21.5,2.5,4.5,-2],[22.5,2.8,.9,-1.6],[36,2.8,.9,-1.6]],t)); X.bulb.rotation.y = T*2;
    X.bulb2.visible = t > 24.9; X.bulb2.position.copy(kf([[24.9,4.6,4.5,-2],[25.9,4.2,.9,-1.8],[36,4.2,.9,-1.8]],t)); X.bulb2.rotation.y = T*2;
    if (t < 6) lab(L,0,'Nest', V3(0,1.6,3.8));
    else if (t < 18) lab(L,0,'Breath layer', V3(-6,16,-6));
    lab(L,1, t < 25 ? 'Breath Grazer · three orbs' : 'Fleeing: two orbs gone', X.gz[2].top(), .4);
    if (t > 21.5 && t < 30) lab(L,2,'Breath Gel', X.bulb.position, .6);
    if (t > 14 && t < 18.5) lab(L,3,'A puff of breath, thinning in the air', X.pf[3].position, .8);
    if (t > 3 && t < 6) lab(L,4,'idle peek', X.gz[0].top());
    X.focus = t < 19 || t > 30 ? X.gz.reduce((a,A) => a.add(A.g.position), V3()).multiplyScalar(1/3) : X.gz[2].g.position.clone().lerp(X.pl.position, .35);
  }});

// 2. Wyrm: hover, swim, shed a scale, the burst
SC.models_wyrm = () => filmScene({dur:32, labels:5, atmos:{R:30, y0:0, h:24, col:'#ff9ae6', seed:22, biome:'chorus_grove'},
  steps:[[0,'A Wyrm hovers at mid-height in a living domain, 10 to 24 blocks above the ground, throat pouch swelling.'],
    [5,'It drifts toward breath clouds within 32 blocks, and swims when it travels faster.'],
    [12,'Well fed, it sheds a back scale every 6,000 to 12,000 ticks: the shed animation lifts the scale free.'],
    [14,'The scale floats down, rocking like a leaf. On the ground it is a Wyrm Scale: one crafts into Phantom Membrane, four into leather.'],
    [21,'Come within 2.5 blocks of its side (here, from a spire) and it puffs a harmless burst of breath that pushes you away.'],
    [25,'It swims off and settles again; the burst needs 100 ticks before it can come again.']],
  cam:(t, X) => oc(X.f, kf([[0,.8,.25,9],[5,.4,.2,12],[12,.9,.15,8],[16,1.2,.3,9],[20.4,1.4,.35,8],[21,-.6,.2,10],[25,0,.3,14],[32,.8,.25,10]], t)),
  build(X){
    const {s} = X, vb = new VB(); island(vb,0,0,0,12,(x,z,n)=> n>.9?'domain_coral_block':C.es,7);
    for (let y=1;y<=9;y++) for (const [dx,dz] of [[0,0],[1,0],[0,1]]) vb.add(-5+dx,y,-4+dz, y>7?'amethyst_block':C.es2);
    vb.build(s);
    X.cl = storm(cloudBoxes(s, 26, 13, 12.5, '#e48fd8', .18, 4));
    X.w = actor(s, 'wyrm', {s:1.3});
    X.sc = bx(s,0,0,0,.45,.08,.55,'#8f78c0'); X.mem = itemModel('wyrm-scale',.06); s.add(X.mem);
    X.pl = person(); s.add(X.pl); X.puff = burst(s,'#ff9ae6');
  },
  upd(t, T, X){
    const {L, w} = X;
    const keys = [[0,0,11,0],[5,0,11.3,0],[8,4,11.5,-4],[11,1,11,-1],[15,1,11.2,-1],[19,-3,10.5,-6],[21.2,-3.6,9.6,-1.8],[22.2,-3.6,9.6,-1.8],[24,2,11,4],[28,6,12,-2],[32,0,11,0]];
    const p = w.path(keys, t); w.g.position.y += Math.sin(T*.9)*.15;
    if (t < 5 || (t > 11 && t < 15.5) || (t > 21.2 && t < 22.4)) w.face(t > 21 ? Math.PI/2 + .3 : .4);
    w.seq([[0,'hover'],[5,'drift'],[8,'swim'],[11,'hover'],[12,'shed'],[14.3,'hover'],[15.5,'drift'],[19,'swim'],[21.2,'hover'],[21.5,'burst'],[23,'swim'],[28,'drift']], t);
    if (w.ready) w.bone('back_scale_4').visible = !(t > 13.9 && t < 29);
    // the shed scale
    const u = cl((t-13.9)/6.5), start = w.ready ? w.wpos('back_scale_4') : p;
    if (t < 13.9) X.s0 = start.clone();
    const s0 = X.s0 || p, land = V3(2.5,.56,1.5);
    X.sc.visible = t > 13.9 && t < 20.4; X.sc.position.copy(s0.clone().lerp(land, u)).add(V3(Math.sin(u*14)*1.1*(1-u), 0, Math.cos(u*11)*.6*(1-u))); X.sc.rotation.set(Math.sin(u*14)*.6, u*5, Math.cos(u*14)*.4);
    X.mem.visible = t >= 20.4 && t < 26.5; X.mem.position.copy(land).add(V3(0,.45+Math.sin(T*2)*.1,0)); X.mem.rotation.y = T;
    const pp = kf([[0,-4.5,9.5,-3.5],[21.4,-4.5,9.5,-3.5],[22.2,-5.4,9.6,-4.6],[22.8,-5.2,9.5,-4.4],[24,-5.2,9.5,-4.4],[26.5,2.4,.5,1.8],[32,2.4,.5,1.8]],t);
    if (t > 24 && t < 24.6) pp.y = 9.5; X.pl.position.copy(t > 24.2 && t < 26.5 ? kf([[24.2,-4.6,9.5,-3.6],[25,-2,.5,-1],[26.5,2.4,.5,1.8]],t) : pp);
    X.pl.userData.walk(T, t > 25 && t < 26.5); X.pl.rotation.y = t < 24 ? yawTo(X.pl.position, w.g.position) : yawTo(X.pl.position, land);
    showBurst(X.puff, w.ready ? w.wpos('jaw') : p, (t-21.6)/.9); X.puff.scale.multiplyScalar(.35);
    lab(L,0, t > 21.4 && t < 23 ? 'burst: a harmless puff' : 'Wyrm · '+(w.cur||'hover').replace('_',' '), w.top(), .6);
    if (X.sc.visible) lab(L,1,'Shed scale, drifting down', X.sc.position, .5);
    if (X.mem.visible) lab(L,2,'Wyrm Scale', X.mem.position, .9);
    X.focus = t > 13.9 && t < 20.4 ? X.sc.position.clone() : t >= 20.4 && t < 21 ? X.mem.position.clone() : w.g.position.clone();
  }});

// 3. Tear Frogs: rims, leaps, a swim, the tongue, a Tear Cube merge
SC.models_frog = () => filmScene({dur:32, labels:6, atmos:{R:22, y0:-2, h:14, col:'#b48ee8', seed:23, biome:'chorus_grove'},
  steps:[[0,'Tear Frogs live in twos and threes at the rims of void-tear pools. Idle: the throat pulses.'],
    [2,'A croak swells the throat sac.'],
    [4,'Leap: it springs from rim to rim (the leap pose holds while it is in the air).'],
    [6.5,'Another drops into the tears and swims: in tears or water the frog swims.'],
    [10,'A Tear Cube hops on the next pool, rare and alone.'],
    [13,'Tongue: a frog takes a small Tear Cube and leaves a Void Froglight in its colour, violet here in the Chorus Grove.'],
    [18,'Two cubes of the same size that touch merge into the next size up: 1, 2, then 4.'],
    [24,'Frogs also eat Endermites (3 XP each) and small Void Drifters, and Chorus Fruit or Tendril Pods breed them.']],
  cam:(t, X) => oc(X.f, kf([[0,.5,.35,5],[4,.3,.4,6],[9,.8,.35,6],[12,1.1,.3,4],[15,.4,.4,6],[21,.2,.35,4.5],[23,.6,.5,12],[32,.5,.35,5]], t)),
  build(X){
    const {s} = X, vb = new VB(); island(vb,0,0,0,14,(x,z,n,d) => n>.9?C.chorus:C.es, 31); vb.build(s);
    X.pools = [tearPool(s,-6,.5,0,2.2,3), tearPool(s,0,.5,1,2.6,4), tearPool(s,6.5,.5,-.5,2.2,5)];
    chorusPlant(s,-9,.5,-5,.6); chorusPlant(s,4,.5,-6,.7); chorusPlant(s,9,.5,4,.5);
    X.fr = [0,1,2].map(i => actor(s,'tear-frog'));
    X.cube = actor(s,'tear-cube'); X.c1 = actor(s,'tear-cube'); X.c2 = actor(s,'tear-cube');
    X.fl = W.blk(s,'violet_void_froglight',4.3,1,1.3); X.tg = beamMesh(s,'#e080b0',.05);
  },
  upd(t, T, X){
    const {L, fr, cube} = X, P = X.pools;
    // frog 0: rim of pool 1, leaps to pool 2's rim, then to pool 3's rim, tongues the cube
    const a0 = V3(-4,.5,1.4), a1 = V3(-1.6,.5,-1.6), a2 = V3(4.2,.5,1.4);
    let p0 = a0; if (t > 4 && t < 4.8) p0 = arc(a0, a1, (t-4)/.8, 1.6); else if (t >= 4.8) p0 = a1;
    if (t > 8 && t < 8.8) p0 = arc(a1, a2, (t-8)/.8, 2.2); else if (t >= 8.8) p0 = a2;
    fr[0].at(p0, t < 4 ? 1.6 : t < 8.8 ? yawTo(a1, a2) : t < 24 ? yawTo(a2, P[2].c) : 0);
    fr[0].seq([[0,'idle'],[2,'croak'],[3.6,'idle'],[4,'leap'],[4.8,'idle'],[8,'leap'],[8.8,'idle'],[12.6,'tongue'],[13.1,'idle'],[20,'croak'],[21.6,'idle']], t);
    // frog 1: into the tears of pool 2 and round
    const b0 = V3(-2,.5,3), sw = a => V3(Math.cos(a)*1.4, .42, 1 + Math.sin(a)*1.4);
    let p1 = b0; if (t > 6 && t < 6.7) p1 = arc(b0, sw(0), (t-6)/.7, 1.2); else if (t >= 6.7 && t < 16) p1 = sw((t-6.7)*.7); else if (t >= 16 && t < 16.8) p1 = arc(sw(9.3*.7), V3(2.5,.5,3), (t-16)/.8, 1.4); else if (t >= 16.8) p1 = V3(2.5,.5,3);
    fr[1].at(p1, t >= 6.7 && t < 16 ? (t-6.7)*.7 + Math.PI : t >= 16.8 ? 2.6 : 2.2);
    fr[1].seq([[0,'idle'],[6,'leap'],[6.7,'swim'],[16,'leap'],[16.8,'idle'],[25,'croak'],[26.6,'idle']], t);
    // frog 2: walks the rim of pool 1
    const c = V3(-6,.5,0), wk = a => c.clone().add(V3(Math.cos(a)*3.2, 0, Math.sin(a)*3.2));
    const ang = t < 15 ? -2.2 : t < 22 ? -2.2 + (t-15)*.35 : -2.2 + 7*.35;
    fr[2].at(wk(ang), t > 15 && t < 22 ? -ang + Math.PI : 0.4);
    fr[2].seq([[0,'idle'],[1,'croak'],[2.6,'idle'],[15,'walk'],[22,'idle']], t);
    // the cube hops on pool 3 until the tongue takes it
    const cc = V3(6.5,.5,-.5).add(V3(Math.sin(t*.8)*.8, 0, Math.cos(t*.6)*.6)), hop = Math.abs(Math.sin(t*2.6));
    cube.at(cc.clone().add(V3(0, hop*.7, 0)), t*.3); cube.g.scale.set(1 + (1-hop)*.15, .85 + hop*.3, 1 + (1-hop)*.15);
    cube.seq([[0,'idle']], t); cube.g.visible = t > 9.5 && t < 13; if (t > 12.7){ const u = cl((t-12.7)/.3); cube.g.position.lerp(fr[0].wpos('head'), u); cube.g.scale.multiplyScalar(1-u*.9); }
    X.tg.visible = t > 12.6 && t < 13.1; if (X.tg.visible) beamBetween(X.tg, fr[0].wpos('jaw'), t < 12.8 ? cc : cube.g.position);
    X.fl.visible = t > 13.4; X.fl.scale.setScalar(t < 13.8 ? Math.max(.01,(t-13.4)/.4) : 1);
    // two small cubes on pool 1 merge into a bigger one
    const m0 = V3(-6.8,.5,-.8), m1 = V3(-5.2,.5,.8), mid = V3(-6,.5,0), u = cl((t-17)/3);
    X.c1.at(m0.clone().lerp(mid,u).add(V3(0, Math.abs(Math.sin(t*3))*.5, 0)), t); X.c2.at(m1.clone().lerp(mid,u).add(V3(0, Math.abs(Math.sin(t*3+1))*.5, 0)), -t);
    X.c1.seq([[0,'idle']], t); X.c2.seq([[0,'idle']], t+2);
    X.c2.g.visible = t < 20.2; X.c1.g.scale.setScalar(t < 20.2 ? 1 : 1 + cl((t-20.2)/.5));
    X.c1.g.visible = t > 15;
    lab(L,0,'Tear Frog · '+(fr[0].cur||''), fr[0].top());
    if (t > 6 && t < 16.5) lab(L,1,'swimming in the tears', fr[1].top());
    if (cube.g.visible) lab(L,2,'Tear Cube', cube.top());
    if (X.fl.visible) lab(L,3,'Void Froglight (violet)', V3(4.3,1.6,1.3));
    if (t > 15 && t < 31) lab(L,4, t < 20.2 ? 'Two small cubes touch…' : '…and merge into the next size', X.c1.top(), t < 20.2 ? 0 : .6);
    X.focus = t < 9 ? fr[0].g.position.clone().lerp(fr[1].g.position, .5) : t < 15 ? fr[0].g.position.clone().lerp(V3(6.5,.5,-.5), .5) : t < 23 ? V3(-6,.5,0) : V3(0,.5,0);
  }});

// 4. Seam Crawler: a cave wall, bursts and freezes, a drop, the torch
SC.models_seam = () => {
  const S = filmScene({dur:30, labels:5, amb:.32, dir:.25, atmos:{R:10, y0:0, h:9, n:60, col:'#8a6ad0', seed:24, top:'#08060e', bot:'#030207'},
  steps:[[0,'Inside a big island: a chamber in the End caves. A Seam Crawler waits on the wall, idle while it clings.'],
    [2.5,'Spin: still on a wall with no target, it now and then spins a sac.'],
    [5,'It moves in bursts of 16 ticks and stops for 10: on a wall it waits; on the floor that stop is the freeze pose.'],
    [10,'A player passes beneath. Within reach to the side and at least two blocks below, it lets go and drops: leap.'],
    [11.2,'Attack: 3 damage. It takes no fall damage under 8 blocks.'],
    [13.5,'A torch goes down. Seam Crawlers never enter light of level 10 or more, and one caught in it runs for the dark.'],
    [20,'In the dark corner it freezes. Torches and Void Froglights make a cave safe.'],
    [25,'Crawler Sacs on the walls hatch more while it is dark and a player is near; frogs eat the hatchlings.']],
  cam:(t, X) => oc(X.f, kf([[0,0,.2,11],[5,.2,.15,10.5],[9,.1,.25,11],[11,.3,.3,8],[14,.1,.3,9],[18,-.2,.25,8.5],[24,-.3,.2,8],[30,0,.2,11]], t)),
  build(X){
    const {s} = X, vb = new VB();
    for (let x=-9;x<=9;x++) for (let z=-4;z<=4;z++){ vb.add(x,-.5,z, hn(x,z,2)>.8?'worn_end_stone':C.es); vb.add(x,10,z,C.es); }
    for (let x=-9;x<=9;x++) for (let y=0;y<10;y++) vb.add(x,y,-4.5, hn(x,y,3)>.85?'pinstone':hn(x,y,4)>.5?'worn_end_stone':C.es);
    for (const sx of [-9.5,9.5]) for (let z=-4;z<=4;z++) for (let y=0;y<10;y++) vb.add(sx,y,z,C.es);
    vb.build(s);
    X.sac = new TH.Group(); W.blk(X.sac,'crawler_sac',0,0,.1,{s:.9}); X.sac.position.set(-6,6.5,-3.85); s.add(X.sac);
    X.c = actor(s,'seam-crawler');
    X.pl = person(); s.add(X.pl); X.tc = torch(s);
    const amb = s.children.find(o => o.isAmbientLight); X.amb = amb;
  },
  upd(t, T, X){
    const {L, c} = X;
    // on the wall: bursts along it, then the drop
    const wall = [[0,4,6.5,-3.9],[5,4,6.5,-3.9],[5.8,2.6,5.8,-3.9],[6.3,2.6,5.8,-3.9],[7.1,1.2,5.2,-3.9],[7.6,1.2,5.2,-3.9],[8.4,-.2,4.6,-3.9],[10,-.2,4.6,-3.9]];
    if (t < 10){
      const p = kf(wall, t); c.g.position.copy(p); c.orient(V3(0,0,1), t < 5 ? V3(0,1,0) : V3(-.92,-.4,0));
      const burst = (t > 5 && t < 5.8) || (t > 6.3 && t < 7.1) || (t > 7.6 && t < 8.4);
      c.seq([[0,'idle'],[2.5,'spin'],[4.5,'idle'],[5,'walk'],[5.8,'idle'],[6.3,'walk'],[7.1,'idle'],[7.6,'walk'],[8.4,'idle']], t);
    } else {
      const u = cl((t-10)/.7), land = V3(-.6,.0,-1.2);
      let p = t < 10.7 ? V3(-.2,4.6,-3.9).lerp(land,u).add(V3(0, Math.sin(u*Math.PI)*.8, 0)) : land.clone();
      // flees in bursts to the dark corner
      if (t > 14) p = kf([[14,-.6,0,-1.2],[14.8,-3,0,-1.6],[15.3,-3,0,-1.6],[16.1,-5.4,0,-2.2],[16.6,-5.4,0,-2.2],[17.4,-7.6,0,-3],[30,-7.6,0,-3]],t);
      c.g.position.copy(p);
      const v = cl((t-10)/.5);
      if (t < 10.5) c.orient(V3(0, v, 1-v+.001), V3(-.92*(1-v), -.4*(1-v), v)); else c.face(t > 14 ? -1.9 : .2);
      c.seq([[0,'idle'],[10,'leap'],[10.7,'freeze'],[11.2,'attack'],[11.7,'freeze'],[14,'walk'],[14.8,'freeze'],[15.3,'walk'],[16.1,'freeze'],[16.6,'walk'],[17.4,'freeze']], t);
    }
    const pp = kf([[0,8,0,1],[3.5,8,0,1],[10.4,0,0,-.6],[12.8,0,0,-.6],[13.4,.8,0,0],[30,.8,0,0]],t);
    X.pl.position.copy(pp); X.pl.userData.walk(T, t > 3.5 && t < 10.4); X.pl.rotation.y = t < 10.4 ? -Math.PI/2 : t < 13 ? yawTo(pp, c.g.position) : -2.2;
    X.pl.rotation.z = t > 11.2 && t < 11.5 ? .15 : 0;
    X.tc.visible = t > 13.4; X.tc.position.set(.2,0,1.2); X.tc.scale.setScalar(t < 13.8 ? Math.max(.01,(t-13.4)/.4) : 1);
    X.tc.userData.light.intensity = t > 13.4 ? 2.2 + Math.sin(T*9)*.15 : 0;
    lab(L,0,'Seam Crawler · '+(c.cur||''), c.g.position, c.g.position.y > 1 ? 1.2 : 1);
    lab(L,1,'Crawler Sac', X.sac.position, .7);
    if (X.tc.visible) lab(L,2,'Torch: light 14', V3(.2,1.2,1.2));
    X.focus = V3(c.g.position.x, Math.max(1, c.g.position.y), Math.max(-3, c.g.position.z));
  }});
  return S;
};

// 5. Chorus Crawlers: hive, stalks, tending, hops, home
SC.models_chorus = () => filmScene({dur:30, labels:6, atmos:{R:22, y0:-2, h:16, col:'#d8b8e8', seed:25, biome:'chorus_grove'},
  steps:[[0,'A Chorus Nest on a Grove stalk holds two or three Crawlers. Out of it, one idles, abdomen flat and empty.'],
    [2,'It walks to a stalk and climbs it: climb plays while it is on the chorus and off the ground.'],
    [6.5,'Tend: it works the flower the way a bee works a blossom, and its abdomen swells and glows.'],
    [11,'It walks and climbs along chorus, and phases only over a gap it can’t walk: hop, up to 8 blocks (16 in a Drift field, 4 for a nymph).'],
    [16,'Full after four feeds, it goes home: enter hive. Five deposits fill a nest or hive.'],
    [21,'Two Crawlers fed a Chorus Flower each make a nymph. It hatches half size and pale, and stays by the hive for a day.'],
    [26,'Crawlers can’t be tamed and ignore players. Shears take 2 to 4 fruit from a full nest; a crafted hive’s Crawlers also weave Stabilised Chorus.']],
  cam:(t, X) => oc(X.f, kf([[0,.4,.35,5],[3,.8,.3,6],[6,.3,.15,5],[11,.9,.2,6],[16,.5,.3,5],[21,.4,.35,4],[26,.7,.45,9],[30,.4,.35,5]], t)),
  build(X){
    const {s} = X, vb = new VB(); island(vb,0,0,0,11,(x,z,n)=> n>.85?C.es:'chorus_litter_block',33); vb.build(s);
    X.st = [V3(-2,.5,-2), V3(4,.5,-3), V3(-5,.5,3)].map((p,i) => { chorusPlant(s,p.x,p.y,p.z,.6); return p; });
    const hv = new TH.Group(); W.blk(hv,'chorus_hive',0,.6,0,{s:1.2});
    X.fill = bx(hv,0,.3,.62,.9,.18,.02,'#d8b8e8',{glow:1}); hv.position.set(1.5,.5,1.5); s.add(hv); X.hv = hv;
    X.a = actor(s,'chorus-crawler'); X.b = actor(s,'chorus-crawler'); X.n = actor(s,'chorus-crawler',{s:.5});
    X.fx = burst(s,'#c58cff'); X.fx2 = burst(s,'#c58cff');
  },
  upd(t, T, X){
    const {L, a, b, n} = X, st = X.st;
    const s0 = st[0], s1 = st[1];
    // a: hive door -> stalk 0, climb, tend, hop to stalk 1 top, tend, hop home, go in
    const door = V3(1.5,.5,2.5), foot = V3(s0.x,.5,s0.z+.75), top0 = V3(s0.x,4.25,s0.z), top1 = V3(s1.x,4.25,s1.z);
    if (t < 2){ a.at(door, 0); }
    else if (t < 3.5){ a.at(door.clone().lerp(foot, (t-2)/1.5), yawTo(door, foot)); }
    else if (t < 6.5){ a.g.position.set(s0.x, .7 + (t-3.5)/3*3.1, s0.z + .42); a.orient(V3(0,0,1), V3(0,1,0)); }
    else if (t < 11.4){ a.at(top0, -1.5 + Math.sin(t*.8)*.6); }
    else if (t < 16.4){ a.at(top1, .4 + Math.sin(t*.8)*.6); }
    else { a.at(door.clone().lerp(V3(1.5,.5,2.1), cl((t-18)/.8)), Math.PI); }
    showBurst(X.fx, top0, (t-11.1)/.5); showBurst(X.fx2, top1, (t-16.1)/.5); X.fx.scale.multiplyScalar(.4); X.fx2.scale.multiplyScalar(.4);
    a.seq([[0,'idle'],[2,'walk'],[3.5,'climb'],[6.5,'chew'],[11,'hop'],[11.4,'chew'],[16,'hop'],[16.4,'idle'],[18,'enter_hive']], t);
    a.g.visible = t < 18.8 && !(t > 11.1 && t < 11.4) && !(t > 16.1 && t < 16.4);
    if (a.ready) a.bone('abdomen_swell') && (a.bone('abdomen_swell').visible = t > 8);
    X.fill.scale.x = t > 18.6 ? 1 : .6; X.fill.position.x = t > 18.6 ? 0 : -.18;
    // b: patrols near stalk 2
    const bp = kf([[0,-4,.5,5],[5,-6,.5,1.5],[9,-3,.5,1],[14,-4,.5,5],[20,-6,.5,1.5],[24,-3,.5,1],[30,-4,.5,5]],t);
    b.path([[0,-4,.5,5],[5,-6,.5,1.5],[9,-3,.5,1],[14,-4,.5,5],[20,-6,.5,1.5],[24,-3,.5,1],[30,-4,.5,5]], t);
    b.seq([[0,'walk']], t);
    // the nymph
    n.g.visible = t > 21; n.at(V3(2.6,.5,2.8), 2.4); n.seq([[0,'idle'],[21,'hatch'],[22.4,'idle'],[25,'walk'],[28,'idle']], t);
    if (t > 25 && t < 28) n.g.position.add(V3((t-25)*.3, 0, (t-25)*.15));
    lab(L,0,'Chorus Crawler · '+(a.cur||'').replace('_',' '), a.g.position, 1);
    lab(L,1,'Chorus Nest', V3(1.5,2.3,1.5));
    if (n.g.visible) lab(L,2,'Nymph: half size, pale', n.g.position, .8);
    if (t > 8 && t < 18) lab(L,3,'Swollen and glowing: full', a.g.position, 2);
    X.focus = t < 18.8 ? a.g.position.clone() : V3(2,1,2.5);
  }});

// 6. End Brewer: fed, brewing, ready, three clumps; a feral one calmed
SC.models_brewer = () => filmScene({dur:30, labels:6, atmos:{R:18, y0:-2, h:14, col:'#c58cff', seed:26, biome:'end_wastes'},
  steps:[[0,'A Domain City ship keeps its End Brewer caged. Idle: liquid sloshing, bubbles rising.'],
    [3,'Feed it a single ingredient (here Phantom Membrane) and it brews with no base: feed.'],
    [5,'Brewing loops while it works: 400 ticks, twice as fast inside a living domain.'],
    [14,'Ready: three potion clumps sit on its bulb.'],
    [16,'Take clump: one each time, three to a brew. Eat a clump as the potion, or bottle it to keep it 1.5 times longer.'],
    [22,'Out in a Decaying City, feral Brewers walk away from anyone within reach.'],
    [25,'A lead or a Chorus Fruit calms one, and it shows off its bulb: demonstrate.']],
  cam:(t, X) => oc(X.f, kf([[0,.5,.25,5],[5,.2,.2,4.5],[10,-.4,.25,4.5],[16,-.5,.2,4.5],[21,.3,.35,7],[25,.4,.25,4.5],[30,.5,.25,5]], t)),
  build(X){
    const {s} = X, vb = new VB();
    for (let x=-4;x<=2;x++) for (let z=-3;z<=3;z++) vb.add(x,-.5,z,(x+z)%2?C.pur:C.pur2);
    for (let x=-12;x<=-4;x++) for (let z=-6;z<=3;z++) if (hn(x,z,5) > .2) vb.add(x,-.5,z,hn(x,z,6)>.6?'crumbled_purpur':C.pur2);
    vb.build(s);
    for (const [x,z] of [[-1.2,-1.2],[1.2,-1.2],[-1.2,1.2],[1.2,1.2],[0,-1.2],[0,1.2],[-1.2,0],[1.2,0]]) bx(s,x,1.25,z,.08,2.5,.08,'iron_bars');
    bx(s,0,2.5,0,2.5,.1,2.5,'brewer_cage');
    X.br = actor(s,'end-brewer'); X.fe = actor(s,'end-brewer');
    X.pl = person(); s.add(X.pl);
    X.ing = itemModel('phantom-membrane',.04); s.add(X.ing); X.fruit = itemModel('chorus',.04); s.add(X.fruit);
    X.cl = [0,1,2].map(() => bx(s,0,0,0,.14,.14,.14,'#a8e0ff',{glow:1}));
    X.bub = puffs(s, 8, '#c58cff', .08);
  },
  upd(t, T, X){
    const {L, br, fe} = X;
    br.at(V3(0,0,0), 0);
    br.seq([[0,'idle'],[3.2,'feed'],[4.6,'brewing'],[14,'ready'],[16,'take_clump'],[17,'ready'],[18,'take_clump'],[19,'ready'],[20,'take_clump'],[21,'idle']], t);
    const pp = kf([[0,2.6,0,3],[3,2.2,0,2],[21,2.2,0,2],[23,-3,0,1.5],[30,-3,0,1.5]],t); X.pl.position.copy(pp); X.pl.userData.walk(T, t > 21 && t < 23);
    X.pl.rotation.y = t < 21 ? yawTo(pp, V3(0,0,0)) : yawTo(pp, fe.g.position);
    X.ing.visible = t > 2.4 && t < 3.6; X.ing.position.copy(arc(pp.clone().add(V3(0,1.4,0)), V3(0,1.3,.4), cl((t-2.4)/1.2), .6)); X.ing.rotation.y = T*3;
    X.cl.forEach((c,i) => { const t0 = 16.5 + i*2; c.visible = t > t0 && t < t0 + .8; c.position.copy(V3(0,1.3,.3).lerp(pp.clone().add(V3(.3,1.3,.2)), cl((t-t0)/.6))); });
    X.bub.forEach((b,i) => { const k = ((T*.6 + i*.13) % 1); b.visible = t > 4.6 && t < 14; b.position.set(Math.sin(i*2.3)*.2, .9 + k*1.2, Math.cos(i*1.7)*.2); });
    // the feral one
    const fp = kf([[0,-8,0,-1],[6,-9,0,-3],[12,-7,0,-4],[18,-8,0,-1],[22,-7,0,-2],[23.5,-8.5,0,-3.2],[30,-8.5,0,-3.2]],t);
    fe.g.position.copy(fp); fe.face(t > 23.5 ? yawTo(fp, pp) : yawTo(kf([[0,-8,0,-1],[6,-9,0,-3],[12,-7,0,-4],[18,-8,0,-1],[22,-7,0,-2],[23.5,-8.5,0,-3.2]],t-.3), fp));
    fe.seq([[0,'walk'],[23.5,'idle'],[25,'demonstrate']], t);
    X.fruit.visible = t > 24 && t < 25; X.fruit.position.copy(arc(pp.clone().add(V3(0,1.4,0)), fp.clone().add(V3(.3,1,.3)), cl(t-24), .7)); X.fruit.rotation.y = T*3;
    lab(L,0,'End Brewer · '+(br.cur||'').replace('_',' '), V3(0,2.7,0));
    if (t > 20) lab(L,1, t < 25 ? 'Feral Brewer (Decaying City)' : 'Calmed: demonstrate', fe.top());
    if (X.ing.visible) lab(L,2,'Phantom Membrane', X.ing.position, .4);
    if (t > 14 && t < 22) lab(L,3,'Potion clumps', V3(0,1.8,.1));
    X.focus = t < 21 ? V3(0,1,0) : t < 24.5 ? fe.g.position.clone().lerp(X.pl.position, .5).add(V3(0,1,0)) : fe.g.position.clone().add(V3(0,1,0));
  }});

// 7. Ingestor: seeded, cultivating, giving, poured out
SC.models_ingestor = () => filmScene({dur:30, labels:6, atmos:{R:22, y0:-2, h:18, col:'#ff9ae6', seed:27, biome:'chorus_grove'},
  steps:[[0,'Near an old domain’s Roost, an Ingestor plods on four thick legs: walk.'],
    [4,'Without a seed it only idles; potion ingredients do nothing now, it no longer brews.'],
    [6,'Give it a seed (here Chorus Fruit): the four lips open to feed.'],
    [8,'Seeded, it cultivates: the culture turns in the tinted liquid and one more grows each day, up to 8.'],
    [16,'Take them with an empty hand: give.'],
    [20,'Sneak with an empty hand to pour out the stock and the seed: pour.'],
    [24,'Any other item it turns down, naming what it takes: membrane, coral dust, chorus, stabilised chorus, void tears or a Shelf Crystal.']],
  cam:(t, X) => oc(X.f, kf([[0,-.3,.3,14],[5,.2,.25,12],[9,.4,.35,11],[16,-.2,.25,11],[20,-.5,.25,12],[30,-.3,.3,14]], t)),
  build(X){
    const {s} = X, vb = new VB(); island(vb,0,0,0,12,(x,z,n)=> n>.9?'domain_coral_block':C.es,35);
    for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++) for (let y=1;y<=4-Math.max(Math.abs(x),Math.abs(z));y++) vb.add(x-7,y,z-6,C.obs);
    vb.build(s); storm(cloudBoxes(s, 14, 10, 9, '#e48fd8', .16, 8));
    X.ig = actor(s,'ingestor'); X.pl = person(); s.add(X.pl);
    X.seed = itemModel('chorus',.05); s.add(X.seed);
    X.st = [0,1,2,3].map(() => { const m = itemModel('chorus',.035); s.add(m); return m; });
    X.pour = puffs(s, 16, '#7ad0ff', .22);
  },
  upd(t, T, X){
    const {L, ig} = X;
    const ip = kf([[0,-6,.5,1],[4,0,.5,0],[30,0,.5,0]],t); ig.g.position.copy(ip); ig.face(t < 4 ? Math.PI/2 : .5);
    ig.seq([[0,'walk'],[4,'idle'],[6.4,'feed'],[8.2,'cultivate'],[16,'give'],[17.2,'cultivate'],[20,'pour'],[21.6,'idle']], t);
    const pp = V3(3.2,.5,4.2); X.pl.position.copy(pp); X.pl.rotation.y = yawTo(pp, ip); X.pl.scale.y = t > 19.6 && t < 21.6 ? .82 : 1;
    X.seed.visible = t > 5.4 && t < 6.6; X.seed.position.copy(arc(pp.clone().add(V3(0,1.4,0)), V3(.6,2.4,1), cl((t-5.4)/1.2), .6)); X.seed.rotation.y = T*3;
    const n = t < 8.2 ? 0 : t < 16 ? Math.min(4, Math.floor((t-8.2)/1.8) + 1) : t < 20 ? 1 : 0;
    X.st.forEach((m,i) => { m.visible = i < n || (t > 16 && t < 17.2 && i < 4); m.position.set(-.6 + i*.4, 2.2 + Math.sin(T*1.5 + i)*.15, .2); m.rotation.y = T + i;
      if (t > 16 && t < 17.2) m.position.lerp(pp.clone().add(V3(0,1.3,0)), cl((t-16.2)/.8)); });
    X.pour.forEach((p,i) => { const k = (t - 20.2 - i*.04); p.visible = k > 0 && k < 1.6; p.position.set(1.2 + k*1.2, 1.6 - k*k*1.2, .8 + Math.sin(i)*.3); });
    lab(L,0,'Ingestor · '+(ig.cur||''), ig.top(), .3);
    if (t > 8.2 && t < 20) lab(L,1,'Stock '+(t < 16 ? n : 0)+' of 8 · one a day', V3(0,3.2,.2));
    if (X.seed.visible) lab(L,2,'Chorus Fruit (the seed)', X.seed.position, .4);
    X.focus = ig.g.position.clone().add(V3(0,1.6,0)).lerp(X.pl.position, t > 5 && t < 7 || t > 16 && t < 17.4 ? .4 : 0);
  }});

// 8. Lith: a lane between two shores, docking, a rider, drifters under its shadow, brought down
SC.models_lith = () => filmScene({dur:36, labels:6, atmos:{R:40, y0:-14, h:30, col:'#b48ee8', seed:28, biome:'end_wastes'},
  steps:[[0,'A Lith waits docked at the end of its lane, pressed against the shore: dock holds while it waits 400 ticks.'],
    [3,'A player steps onto its back. Docked or drifting, a Lith is something to stand on.'],
    [5,'It pushes off and drifts its lane at 2 blocks a second. Breathe plays under everything: the seams glow and fade.'],
    [9,'Void Drifters in the tear sea below steer to stay under its shadow.'],
    [18,'At the far shore it docks again, and the rider steps off.'],
    [24,'Only a pickaxe does it full damage; anything else does a fifth. Hurt shakes it.'],
    [29,'Crumble: it breaks apart and drops end stone and its crown (Chorus Fruit for a Grove Lith). The lane grows a new one in 5 days.']],
  cam:(t, X) => oc(X.f, kf([[0,-.6,.3,20],[5,-.3,.35,22],[12,.3,.15,26],[18,.5,.3,20],[24,.9,.2,16],[30,.6,.35,22],[36,-.6,.3,20]], t)),
  build(X){
    const {s} = X, vb = new VB(); island(vb,-24,0,0,8,(x,z,n)=> n>.85?C.es:'chorus_litter_block',41); island(vb,24,0,0,8,(x,z,n)=> n>.9?'domain_coral_block':C.es,42); vb.build(s);
    chorusPlant(s,-27,.5,-3,.7); chorusPlant(s,-25,.5,4,.6);
    tearSea(s, 60, -14.2);
    X.lith = actor(s,'lith',{lith:'grove'}); X.pl = person(); s.add(X.pl);
    X.dr = [0,1,2].map(i => actor(s,'void-drifter',{s:i ? .7 : 1}));
    X.fx = burst(s,'#c8c0a0'); X.drops = [0,1,2,3,4].map(i => { const m = itemModel(i < 2 ? 'chorus' : 'worn-end-stone', .04); s.add(m); return m; });
  },
  upd(t, T, X){
    const {L, lith} = X;
    const x = t < 5 ? -14.3 : t < 18 ? -14.3 + (t-5)/13*28.6 : 14.3;
    const p = V3(x, -2, 0); lith.at(p, Math.PI/2);
    lith.seq([[0,'dock'],[5,'drift'],[18,'dock'],[24.2,'hurt'],[24.8,'dock'],[26,'hurt'],[26.6,'dock'],[29,'crumble']], t);
    if (lith.ready) lith.g.visible = t < 33;
    const pp = t < 3 ? kf([[0,-19,.5,1],[3,-15,.5,1]],t) : t < 3.6 ? arc(V3(-15,.5,1), V3(-13.6,.5,.5), (t-3)/.6, .8) : t < 18.5 ? V3(x + .7, .5, .5) : t < 19.2 ? arc(V3(14.3+.7,.5,.5), V3(17,.5,1), (t-18.5)/.7, .8) : V3(17,.5,1);
    X.pl.position.copy(pp); X.pl.userData.walk(T, t < 3 || (t > 19.2 && t < 20)); X.pl.rotation.y = t < 23 ? Math.PI/2 : -Math.PI/2;
    X.pl.children[5] && (X.pl.children[5].rotation.x = (t > 24 && t < 24.4) || (t > 25.8 && t < 26.2) ? -1.4 : 0);
    X.dr.forEach((d,i) => { const ang = i*2.1 + T*.4; d.at(V3(x + Math.cos(ang)*(3+i) - 3, -13.9, Math.sin(ang)*(3+i)), -ang + (t > 5 && t < 18 ? .4 : 0)); d.seq([[0,'drift']], t + i); });
    showBurst(X.fx, V3(14.3,0,0), (t-29.3)/1.2); X.fx.scale.multiplyScalar(.6);
    X.drops.forEach((m,i) => { m.visible = t > 31; m.position.set(13 + i*.8, 1 + Math.sin(T*2+i)*.1, -1 + (i%2)*1.6); m.rotation.y = T + i; });
    lab(L,0,'Lith (Grove) · '+(lith.cur||''), p, 4.6);
    if (t > 3 && t < 19) lab(L,1,'Rider', pp, 2.4);
    if (t > 8 && t < 20) lab(L,2,'Void Drifters, under its shadow', X.dr[0].g.position, 1.4);
    if (t > 31) lab(L,3,'Chorus Fruit and end stone', V3(14.6,1.8,0));
    X.focus = t > 8 && t < 17 ? lith.g.position.clone().lerp(X.dr[0].g.position, .5) : lith.g.position.clone().add(V3(0,2,0));
  }});

// 9. All eight Lith backs on one slab
SC.models_liths = () => {
  const s = new TH.Scene(); lights(s, .78, .85); atmos(s, {R:30, y0:-10, h:24, col:'#b48ee8', seed:29});
  tearSea(s, 60, -10);
  const V = [['bare','Bare','end stone only'],['grove','Grove','Chorus Fruit'],['shelf','Shelf','amethyst shards'],['pooled','Pooled','crying obsidian'],['kelp','Kelp','Void Tendrils'],['carved','Carved','end stone bricks'],['ruin','Ruin','purpur blocks'],['pocked','Pocked','obsidian']];
  const A = V.map(([v],i) => { const a = actor(s,'lith',{lith:v}); const ang = i/V.length*Math.PI*2; a.at(V3(Math.cos(ang)*13, 0, Math.sin(ang)*13), -ang); return a; });
  const L = V.map(([v,n,d]) => ({t:`${n} · drops ${d}`, p:V3(), hide:false}));
  return {scene:s, labels:L, cam:{target:V3(0,1,0), dist:34, el:.42, az:.3, min:8, max:80},
    update(T){ A.forEach((a,i) => { a.seq([[0,'drift']], T + i*1.3); a.g.position.y = Math.sin(T*.5 + i)*.4; L[i].p.copy(a.g.position).add(V3(0,4.6,0)); }); }};
};

// 10. The Eyrie Dragon's perch cycle
SC.models_dragon = () => filmScene({dur:56, labels:5, atmos:{R:60, y0:0, h:50, col:'#c58cff', seed:30, biome:'end_wastes'},
  steps:[[0,'Over its Eyrie the dragon soars a slow circle: the holding pattern, a soar that rolls by itself.'],
    [8,'Turning harder it banks, one wing low.'],
    [12,'Its perch cycle brings it down: it hovers over the perch on the landing approach…'],
    [15,'…and lands, then settles into perch idle, scanning.'],
    [21,'At the Roost it sheds a Dragon Scale now and then: shed scale.'],
    [25,'With no player near for a while it lies down, and rests curled, head under a wing.'],
    [36,'A player comes close: it wakes up (3.4 seconds, still sitting)…'],
    [39.4,'…roars…'],
    [41.4,'…takes off, and flies.']],
  cam:(t, X) => oc(X.f, kf([[0,-.6,.35,40],[8,-1.2,.2,38],[12,-.7,.3,36],[15,-.6,.25,32],[21,-.5,.2,26],[25,-.8,.25,28],[30,-.4,.15,22],[36,-.7,.2,28],[41,-.6,.25,32],[48,-.8,.3,42],[56,-.9,.35,48]], t)),
  build(X){
    const {s} = X, vb = new VB(); island(vb,0,0,0,26,(x,z,n,d)=> d<6 ? C.obs : n>.92?'domain_coral_block':C.es,51);
    for (let x=-5;x<=5;x++) for (let z=-5;z<=5;z++){ const d = Math.hypot(x,z); if (d > 5.5) continue; for (let y=1;y<=Math.round(4 - d*.5);y++) vb.add(x,y,z, y===Math.round(4-d*.5) ? 'crying_obsidian' : C.obs); }
    vb.build(s);
    X.d = actor(s,'cluster-dragon'); X.pl = person(); s.add(X.pl);
    X.sc = itemModel('dragon-scale',.07); s.add(X.sc); X.fx = burst(s,'#c58cff');
  },
  upd(t, T, X){
    const {L, d} = X, top = V3(0,3.5,0);
    let p, yaw;
    if (t < 12){ const a = t*.35, r = 34 - Math.max(0,t-8)*2.5; p = V3(Math.cos(a)*r, 26 - Math.max(0,t-8)*1.5, Math.sin(a)*r); yaw = -a; }
    else if (t < 15){ const a0 = 12*.35, r0 = 24, st = V3(Math.cos(a0)*r0, 20, Math.sin(a0)*r0); p = st.lerp(V3(0,10,0), ss((t-12)/3)); yaw = -a0 - Math.PI/2*ss((t-12)/3) + Math.PI*0; }
    else if (t < 41.4){ p = V3(0, 10 - 6.5*ss((t-15)/1.6), 0); if (t > 16.6) p.copy(top); yaw = -12*.35 - Math.PI/2; }
    else { const u = t - 41.4; p = V3(0, 3.5 + u*u*.5 + u*1.4, -u*u*.8); yaw = Math.PI; if (u > 2.2){ const a = (u-2.2)*.35; p = V3(Math.sin(a)*30, 3.5 + 2.2*2.2*.5 + 2.2*1.4 + (u-2.2)*1.6, -3.9 - Math.cos(a)*0 - (1-Math.cos(a))*30); yaw = Math.PI - a; } }
    d.at(p, yaw);
    d.seq([[0,'soar'],[8,'bank_left'],[12,'hover'],[15,'land'],[17.6,'perch_idle'],[21,'shed_scale'],[22.8,'perch_idle'],[25,'lie_down'],[29.2,'rest_curled'],[36,'wake_up'],[39.4,'roar'],[41.4,'takeoff'],[43.6,'fly']], t, .5);
    X.sc.visible = t > 22.2 && t < 50; X.sc.position.set(4,2.9 + Math.sin(T*2)*.1,3); X.sc.rotation.y = T;
    const pp = kf([[0,22,.5,14],[32,22,.5,14],[36,9,.5,8],[56,9,.5,8]],t); X.pl.position.copy(pp); X.pl.userData.walk(T, t > 32 && t < 36); X.pl.rotation.y = yawTo(pp, V3(0,0,0));
    showBurst(X.fx, V3(0,9,6), (t-39.6)/1.2);
    lab(L,0,'Eyrie Dragon · '+(d.cur||'').replace('_',' '), p, t > 15 && t < 41 ? 9 : 5);
    if (X.sc.visible) lab(L,1,'Dragon Scale', X.sc.position, .9);
    if (t > 31) lab(L,2,'Player', pp, 2.4);
    X.focus = d.g.position.clone().add(V3(0,3,0));
  }});

// 11. Threshold Keeper: dormant, emerge, chains, sweep, vulnerable, death
SC.models_keeper = () => filmScene({dur:34, labels:5, atmos:{R:20, y0:0, h:10, n:80, col:'#b9c8ff', seed:31, top:'#0f1630', bot:'#05070e'},
  steps:[[0,'The Keeper’s hall, deep in its dungeon in an End island far out in the Wastes. The Keeper stands dormant at its post.'],
    [3,'A player comes within 8 blocks: it rises over 40 ticks, invulnerable while it does.'],
    [7,'It walks out, staying within 10 blocks of its hall.'],
    [9,'Chain pull: a target 6 to 16 blocks off is yanked toward it (every 100 ticks).'],
    [12,'Sweep: it stands and rattles for 24 ticks, then swings its chains round, 10 damage within 4.5 blocks.'],
    [14.6,'Then it is vulnerable for 60 ticks and takes double damage: strike now.'],
    [19,'Below 60% health it sheds its chains: a double sweep and the Chain Slam. Below 25% its Eye is bared: faster, the Glare, longer openings.'],
    [26,'Beaten, it sinks into the floor and leaves a Threshold Key for each fighter. It has 120 health and 8 armour, half again for each extra player.']],
  cam:(t, X) => oc(X.f, kf([[0,.4,.3,12],[3,.5,.25,10],[7,.8,.3,11],[9,.6,.35,14],[12,.4,.25,11],[15,-.3,.25,9],[19,.6,.3,12],[26,.5,.25,9],[34,.4,.3,12]], t)),
  build(X){
    const {s} = X, vb = new VB();
    for (let x=-9;x<=9;x++) for (let z=-9;z<=9;z++){ vb.add(x,-.5,z, hn(x,z,7)>.85?'purpur_block':hn(x,z,8)>.5?'end_stone_bricks':'cracked_end_stone_bricks'); if (Math.max(Math.abs(x),Math.abs(z)) > 8 || Math.hypot(x,z) > 11) continue; }
    for (const [x,z,h] of [[-7,-7,5],[7,-7,3],[-7,7,2],[7,7,6],[0,-8,4],[-8,0,3]]) for (let y=0;y<h;y++) vb.add(x,y+.5,z, hn(x,y,z)>.7?'purpur_pillar':'end_stone_bricks');
    for (let x=-9;x<=9;x++) for (let y=0;y<3;y++) if (hn(x,y,9) > .35) vb.add(x,y+.5,-9,'cracked_end_stone_bricks');
    for (let x=-1;x<=1;x++) for (let z=-1;z<=1;z++) vb.add(x,-.48,z,'chiseled_end_stone_bricks');
    vb.build(s);
    X.k = actor(s,'threshold-keeper'); X.pl = person(); s.add(X.pl);
    X.ch = beamMesh(s,'#a8a8b8',.07); X.ring = burst(s,'#c0c0d0'); X.dust = burst(s,'#8a8a90'); X.eye = itemModel('eye',.05); s.add(X.eye);
  },
  upd(t, T, X){
    const {L, k} = X;
    const kp = kf([[0,0,0,0],[7,0,0,0],[9,1.5,0,1.5],[30,1.5,0,1.5]],t); const pp0 = V3(5.5,0,8.5);
    let pp = kf([[0,3,0,12],[3,5.5,0,8.5],[9.8,5.5,0,8.5],[10.6,3.2,0,4.2],[13.2,3.2,0,4.2],[13.6,5.6,0,7.4],[14.8,3.4,0,4],[30,3.4,0,4]],t);
    k.at(kp, yawTo(kp, pp)); X.pl.position.copy(pp); X.pl.rotation.y = yawTo(pp, kp); X.pl.userData.walk(T, t < 3 || (t > 14.6 && t < 14.9));
    X.pl.children[5] && (X.pl.children[5].rotation.x = [15.2,16,16.8,22.6,23.4].some(a => t > a && t < a + .3) ? -1.4 : 0);
    k.seq([[0,'dormant'],[3,'emerge'],[6,'idle'],[7,'walk'],[9,'idle'],[9.6,'chain_pull'],[11.4,'idle'],[12,'sweep'],[14.4,'vulnerable'],[15.3,'hurt'],[15.8,'vulnerable'],[16.1,'hurt'],[16.6,'idle'],[17.5,'walk'],[18.5,'sweep'],[20.9,'sweep'],[23.3,'vulnerable'],[26.3,'death']], t, .25);
    X.ch.visible = t > 9.9 && t < 10.8; if (X.ch.visible) beamBetween(X.ch, k.wpos('hand_right'), pp.clone().add(V3(0,1.1,0)));
    showBurst(X.ring, kp.clone().add(V3(0,.6,0)), (t-13.2)/.6); X.ring.scale.y = .15;
    if (t > 19.7 && t < 20.3) showBurst(X.ring, kp.clone().add(V3(0,.6,0)), (t-19.7)/.6), X.ring.scale.y = .15;
    if (t > 22.1 && t < 22.7) showBurst(X.ring, kp.clone().add(V3(0,.6,0)), (t-22.1)/.6), X.ring.scale.y = .15;
    showBurst(X.dust, kp.clone().add(V3(0,.3,0)), t < 10 ? (t-3)/2.5 : (t-28)/2.5); X.dust.scale.y *= .3;
    X.eye.visible = t > 30; X.eye.position.copy(kp).add(V3(0,.9 + Math.sin(T*2)*.1,0)); X.eye.rotation.y = T;
    lab(L,0,'Threshold Keeper · '+(k.cur||'').replace('_',' '), kp, t < 3 ? 1 : 3.4);
    if (t > 14.4 && t < 17.4 || t > 23.3 && t < 26.3) lab(L,1,'Vulnerable: double damage', kp, 2.2);
    if (t > 12 && t < 13.4) lab(L,2,'Winding up: 24 ticks', kp, 2.2);
    X.focus = kp.clone().lerp(pp, .35).add(V3(0,1.5,0));
  }});

// 12. The First: the six roles round a well
const ROLES = [['wellkeeper','Wellkeeper'],['mender','Mender'],['gatherer','Gatherer'],['wayfinder','Wayfinder'],['mourner','Mourner'],['elder','Elder']];
SC.models_first = () => filmScene({dur:40, labels:8, atmos:{R:24, y0:-2, h:16, col:'#7cf0d8', seed:32, biome:'first_margin'},
  steps:[[0,'A First village keeps its Void Well. The six roles share one model, each with its own pieces and colours.'],
    [3,'Standing, a First idles or considers, slowly turning something over (every few seconds it changes).'],
    [6,'The Gatherer carries stray XP orbs to the well in its stretch walk: limbs reach first, the body follows.'],
    [9,'Flicker: now and then one blinks half out of place and back.'],
    [14,'A player throws an offering into the well. Every First near the well answers it: offering.'],
    [19,'Sometimes First Liquid comes back up.'],
    [22,'Stand within 5 blocks and the nearest turn to listen.'],
    [26,'An Echo Shard in the well: they stand mourning for 200 ticks. The Mourner leads when one of their own turns Aberrant.'],
    [34,'Then back to the well and the waiting.']],
  cam:(t, X) => oc(X.f, kf([[0,.8,.35,16],[6,-.9,.3,12],[12,-.4,.3,12],[16,.7,.3,14],[22,1,.25,9],[26,0,.4,17],[34,-1,.3,14],[40,.8,.35,16]], t)),
  build(X){
    const {s} = X, vb = new VB(); island(vb,0,0,0,13,(x,z,n,d) => d < 2.6 ? null : n > .9 ? C.sculk : C.es, 9); vb.build(s);
    X.w = wellAt(s, 0, .3, 0, 1.2);
    X.pos = [V3(-1.8,.5,-3.2), V3(-3.8,.5,2.6), V3(-8,.5,-4), V3(4.2,.5,-4.2), V3(-7,.5,5.5), V3(.8,.5,-5.6)];
    X.F = ROLES.map(([r],i) => actor(s, 'the-first@'+r));
    X.xp = [0,1,2,3].map(() => orb(s,'#9cff6a',.12));
    X.pl = person(); s.add(X.pl);
    X.it = itemModel('debris',.05); s.add(X.it); X.liq = itemModel('first-liquid',.06); s.add(X.liq); X.sh = itemModel('echo-shard',.05); s.add(X.sh);
    X.r1 = burst(s,'#58e2c8'); X.r2 = burst(s,'#58e2c8'); X.r3 = burst(s,'#58e2c8'); X.fl = burst(s,'#58e2c8');
  },
  upd(t, T, X){
    const {L, F} = X, well = V3(0,.5,0);
    const pp = kf([[0,10,.5,9],[12,10,.5,9],[14,6,.5,6],[21,6,.5,6],[22.5,3.4,.5,4.6],[40,3.4,.5,4.6]],t);
    X.pl.position.copy(pp); X.pl.userData.walk(T, (t > 12 && t < 14) || (t > 21 && t < 22.5)); X.pl.rotation.y = yawTo(pp, well);
    F.forEach((A,i) => {
      let p = X.pos[i].clone(), sched;
      const toWell = yawTo(p, well), away = toWell + Math.PI;
      if (i === 2){ p = kf([[0,-8,.5,-4],[6,-8,.5,-4],[12,-2.6,.5,-1.8],[40,-2.6,.5,-1.8]],t); sched = [[0,'idle'],[6,'stretch_walk'],[12,'offering'],[15.4,'idle'],[15.6,'offering'],[19,'idle'],[26,'mourn'],[36,'idle']]; A.at(p, t < 12 ? yawTo(V3(-8,0,-4), well) : yawTo(p, well)); }
      else {
        const base = i === 5 ? 'consider' : i === 4 ? 'mourn' : i === 3 ? 'idle' : 'idle';
        sched = [[0, base],[3 + i*.4, i === 4 ? 'mourn' : i % 2 ? 'consider' : 'idle']];
        if (i === 3) sched.push([9,'flicker'],[9.7,'idle']);
        sched.push([14.4 + i*.05,'offering'],[17.8 + i*.05, i === 4 ? 'mourn' : 'idle']);
        if (i === 0 || i === 1) sched.push([22.5,'listen']);
        sched.push([26,'mourn'],[36, i === 4 ? 'mourn' : i === 5 ? 'consider' : 'idle']);
        A.at(p, i === 3 && t < 14 ? away : i === 4 && t < 14 ? away + .4 : (i === 0 || i === 1) && t > 22.5 && t < 26 ? yawTo(p, pp) : toWell);
      }
      A.seq(sched, t);
    });
    X.xp.forEach((o,i) => { const h = F[2].ready ? F[2].wpos('hand_right') : V3(-8,2,-4); o.visible = t > 5 && t < 13; o.position.copy(t < 12 ? h.clone().add(V3(Math.sin(T*3+i)*.3, Math.cos(T*2+i)*.2 + .1, Math.cos(T*3+i)*.3)) : h.clone().lerp(V3(0,.6,0), cl((t-12)/.8))); });
    X.it.visible = t > 13 && t < 14.4; X.it.position.copy(arc(pp.clone().add(V3(0,1.4,0)), V3(0,.6,0), cl((t-13)/1.4), 2)); X.it.rotation.set(T*3,T*2,0);
    showBurst(X.r1, V3(0,.4,0), (t-14.4)/.9); showBurst(X.r2, V3(0,.5,0), (t-19)/1); showBurst(X.r3, V3(0,.4,0), (t-25.6)/1);
    X.liq.visible = t > 19 && t < 24; X.liq.position.set(0, .6 + Math.min(1,(t-19)/1.5)*1.8, 0); X.liq.rotation.y = T;
    X.sh.visible = t > 24.6 && t < 25.8; X.sh.position.copy(arc(pp.clone().add(V3(0,1.4,0)), V3(0,.6,0), cl((t-24.6)/1.2), 1.4)); X.sh.rotation.y = T*3;
    showBurst(X.fl, X.pos[3].clone().add(V3(0,2,0)), (t-9.1)/.6);
    F.forEach((A,i) => lab(L,i, ROLES[i][1]+(t > 5 ? ' · '+(A.cur||'').replace('_',' ') : ''), A.top()));
    if (X.liq.visible) lab(L,6,'First Liquid', X.liq.position, .9);
    if (X.it.visible) lab(L,7,'Ancient Debris, thrown in', X.it.position, .6);
    else if (X.sh.visible) lab(L,7,'Echo Shard', X.sh.position, .6);
    X.focus = t > 5 && t < 13 ? F[2].g.position.clone().lerp(V3(0,0,0), .3).add(V3(0,2,0)) : t > 21.5 && t < 26 ? pp.clone().lerp(V3(0,0,0), .5).add(V3(0,2,0)) : V3(0,2,0);
  }});

// 13. Void Mote: drifting, bottled, a lone one fading, released at a well
SC.models_mote = () => filmScene({dur:30, labels:6, atmos:{R:22, y0:-2, h:16, col:'#7cf0d8', seed:33, biome:'first_margin'},
  steps:[[0,'Void Motes gather near Void Wells: up to 8 within 32 blocks of one. Drift loops: the lattice turns, three sparks circle the core.'],
    [5,'Catch one with a glass bottle: bottled.'],
    [9,'Left alone, a mote fades after 6,000 ticks: fade, and it is gone.'],
    [12,'Shake the bottle (once a second at most) to feel for the nearest well within 256 blocks.'],
    [17,'Let it go within 16 blocks of a well: released.'],
    [19,'The First turn receptive for 2,400 ticks, and their offerings run more generous.'],
    [25,'A Bottled Void Mote also charges an End Respawn Anchor, and pays a Wayfinder to walk you to the next First well.']],
  cam:(t, X) => oc(X.f, kf([[0,.6,.2,5],[5,.8,.2,5],[9,-.6,.2,5],[12,.6,.3,7],[17,.9,.25,6],[23,.3,.35,12],[30,.6,.2,5]], t)),
  build(X){
    const {s} = X, vb = new VB(); island(vb,0,0,0,13,(x,z,n,d) => d < 2.6 ? null : n > .92 ? C.sculk : C.es, 13); vb.build(s);
    wellAt(s, 0, .3, 0, 1.2);
    X.F = [actor(s,'the-first@wellkeeper'), actor(s,'the-first')];
    X.m = [0,1,2].map(() => actor(s,'void-mote',{s:2}));
    X.pl = person(); s.add(X.pl); X.bot = itemModel('mote',.04); s.add(X.bot);
    X.fx = burst(s,'#7cf0d8'); X.fx2 = burst(s,'#7cf0d8'); X.ln = beamMesh(s,'#7cf0d8',.03);
  },
  upd(t, T, X){
    const {L, m, F} = X;
    const homes = [V3(-6,1.6,1), V3(5,1.8,2.5), V3(-7,1.8,-4)];
    const pp = kf([[0,9,.5,6],[3,5.5,.5,3.6],[8,5.5,.5,3.6],[12,6,.5,6],[15,6,.5,6],[17,3,.5,3.5],[30,3,.5,3.5]],t);
    X.pl.position.copy(pp); X.pl.userData.walk(T, (t > 0 && t < 3) || (t > 8 && t < 12) || (t > 15 && t < 17)); X.pl.rotation.y = t < 8 ? yawTo(pp, homes[1]) : t < 15 ? 2.6 : yawTo(pp, V3(0,0,0));
    const hand = pp.clone().add(V3(.3,1.3,.3));
    m.forEach((A,i) => {
      let p = homes[i].clone();
      if (i === 1){ if (t > 5 && t < 6) p.lerp(hand, t-5); else if (t >= 6 && t < 17.4) p = hand.clone(); else if (t >= 17.4) p = hand.clone().lerp(V3(.8,1.8,.8), cl((t-17.4)/3)); }
      A.at(p, T*.2);
      if (i === 1) A.seq([[0,'drift'],[5,'bottled'],[6,'drift'],[17.4,'released'],[18.6,'drift']], t);
      else if (i === 2) A.seq([[0,'drift'],[9,'fade']], t);
      else A.seq([[0,'drift']], t);
      A.g.visible = !(i === 1 && t > 6 && t < 17.4) && !(i === 2 && t > 11.2);
    });
    X.bot.visible = t > 4.6 && t < 17.6; X.bot.position.copy(hand).add(V3(0, t > 12 && t < 15 ? Math.abs(Math.sin(T*14))*.2 : 0, 0)); X.bot.rotation.y = .5;
    X.ln.visible = t > 12.6 && t < 15; if (X.ln.visible) beamBetween(X.ln, hand, V3(0,1,0));
    F[0].at(V3(-2.6,.5,-1.8), yawTo(V3(-2.6,0,-1.8), t > 18 ? pp : V3(0,0,0))); F[1].at(V3(2.8,.5,-2.6), yawTo(V3(2.8,0,-2.6), t > 18 ? pp : V3(-5,0,-5)));
    F[0].seq([[0,'idle'],[18.4,'listen'],[23,'offering'],[26.4,'idle']], t); F[1].seq([[0,'consider'],[18.6,'listen'],[23.1,'offering'],[26.5,'idle']], t);
    showBurst(X.fx, hand, (t-5.2)/.6); showBurst(X.fx2, hand, (t-17.4)/.8);
    lab(L,0,'Void Mote · drift', m[0].g.position, .7);
    if (t < 9 || t < 11.2) lab(L,1, t < 9 ? 'Void Mote' : 'fade: left alone', m[2].g.position, .7);
    if (X.bot.visible) lab(L,2, t > 12.6 && t < 15 ? 'Shaken: the well is that way' : 'Bottled Void Mote', hand, .5);
    if (t > 17.4 && t < 23) lab(L,3,'released', m[1].g.position, .7);
    if (t > 19) lab(L,4,'The First: receptive', F[0].top());
    X.focus = t < 4.5 ? m[0].g.position.clone() : t < 9 ? hand.clone() : t < 12 ? m[2].g.position.clone() : t < 17.4 ? hand.clone() : t < 23 ? m[1].g.position.clone() : V3(0,2,0);
  }});

// 14. The Hollow: fading, steadied by a mote, led home and restored; another fades away
SC.models_hollow = () => filmScene({dur:36, labels:6, atmos:{R:26, y0:-2, h:16, col:'#9fb6d8', seed:34, biome:'first_margin'},
  steps:[[0,'Far from any well (at least 64 blocks; distances are shortened here), a Hollow drifts: a First that lost its well, flakes peeling away.'],
    [4,'Past half faded it comes apart faster: drift loose. Whole to gone takes 12,000 ticks.'],
    [8,'Release a Bottled Void Mote within 16 blocks: the Hollow steadies for 1,200 ticks and follows whoever freed the mote.'],
    [19,'Within 4 blocks of a Void Well it becomes a First again (the model’s restore).'],
    [25,'One that no one steadies fades away. A player within 32 blocks is left an Echo Shard.']],
  cam:(t, X) => oc(X.f, kf([[0,-.5,.25,9],[6,-.3,.3,10],[10,.2,.25,11],[16,.6,.25,10],[20,.9,.2,8],[24,-.4,.25,9],[29,-.2,.2,7],[36,-.5,.25,10]], t)),
  build(X){
    const {s} = X, vb = new VB(); island(vb,-4,0,0,12,(x,z,n)=> n>.9?'void_slate':C.es,17); island(vb,10,0,0,6,(x,z,n,d)=> d<2.6?null:n>.9?C.sculk:C.es,18); vb.build(s);
    wellAt(s, 10, .3, 0, 1.2);
    X.h = actor(s,'hollow'); X.h2 = actor(s,'hollow'); X.fst = actor(s,'the-first');
    X.pl = person(); s.add(X.pl); X.mote = actor(s,'void-mote',{s:2}); X.sh = itemModel('echo-shard',.05); s.add(X.sh);
    X.fx = burst(s,'#7cf0d8'); X.fx2 = burst(s,'#9fb6d8');
  },
  upd(t, T, X){
    const {L, h, h2} = X, f = X.fst;
    const pp = kf([[0,-2,.5,7],[6,-4,.5,4],[8,-4,.5,4],[17,6,.5,3],[36,6,.5,3]],t); X.pl.position.copy(pp); X.pl.userData.walk(T, (t < 6) || (t > 9 && t < 17)); X.pl.rotation.y = t < 9 ? yawTo(pp, h.g.position) : yawTo(pp, V3(10,0,0));
    const hp = t < 9 ? V3(-7 + Math.sin(T*.3)*1, .8, -1 + Math.cos(T*.25)) : kf([[9,-7,.8,-1],[18,7.4,.8,-1.4],[36,7.4,.8,-1.4]],t);
    if (t < 9) X.h0 = hp.clone(); h.at(t < 9 ? hp : kf([[9,X.h0 ? X.h0.x : -7,.8,X.h0 ? X.h0.z : -1],[18,7.4,.8,-1.4],[36,7.4,.8,-1.4]],t), t < 9 ? T*.15 : yawTo(h.g.position, V3(10,0,0)));
    h.seq([[0,'drift'],[4,'drift_loose'],[8.4,'steady'],[18.6,'restore'],[21.2,'steady']], t);
    h.fade(t < 4 ? .85 : t < 8.4 ? .7 : .8); h.g.visible = t < 21.2;
    f.g.visible = t > 21; f.at(V3(7.4,.5,-1.4), yawTo(V3(7.4,0,-1.4), V3(10,0,0))); f.seq([[0,'phase_in'],[.6,'idle'],[2,'consider']], t > 21 ? t - 21 : 0);
    // the mote set free
    X.mote.g.visible = t > 7.8 && t < 17; X.mote.at(pp.clone().add(V3(.3,1.6 + cl((t-7.8)/1.2)*.8,.3)), T*.3); X.mote.seq([[0,'released'],[1.2,'drift']], Math.max(0,t-7.8));
    showBurst(X.fx, pp.clone().add(V3(.3,1.4,.3)), (t-7.8)/.7);
    // the other one, unsteadied
    const p2 = V3(-12 + Math.sin(T*.2)*.6, .8, -7); h2.at(p2, .8); h2.seq([[0,'drift_loose'],[25,'fade_away']], t); h2.fade(.6); h2.g.visible = t < 28.2;
    showBurst(X.fx2, p2.clone().add(V3(0,2,0)), (t-27)/1.5);
    X.sh.visible = t > 28; X.sh.position.copy(p2).add(V3(0,.4 + Math.sin(T*2)*.1,0)); X.sh.rotation.y = T;
    lab(L,0, t < 21.2 ? 'Hollow · '+(h.cur||'').replace('_',' ') : 'A First again', t < 21.2 ? h.top() : f.top());
    if (t < 28.2) lab(L,1,'Hollow · '+(h2.cur||'').replace('_',' '), h2.top()); else lab(L,1,'Echo Shard', X.sh.position, .7);
    if (X.mote.g.visible) lab(L,2,'Released mote', X.mote.g.position, .5);
    lab(L,3,'Void Well', V3(10,1.6,0));
    X.focus = t < 21 ? h.g.position.clone().add(V3(0,2,0)) : t < 24.5 ? f.g.position.clone().add(V3(0,2,0)) : V3(-12,1.5,-7);
  }});

// 15. The Peeled: glimpses, led, stepping into a well
SC.models_peeled = () => filmScene({dur:32, labels:5, atmos:{R:28, y0:-2, h:18, col:'#b48ee8', seed:35, biome:'first_margin'},
  steps:[[0,'Deep in the Wastes, at least 128 blocks from any well and alone, a Peeled stands: an Enderman unwinding toward the First.'],
    [2.5,'Where an Enderman would blink away it only half remembers how: stretch glimpse, at most once a second.'],
    [5,'Hold its eyes for 3 seconds and it stares back, frozen, for a moment more, then comes for you. Hurt, it fights back.'],
    [8,'Put it on a lead and it follows, unsteady: led.'],
    [17,'Bring it within 3 blocks of a village’s Void Well and it steps in (the model’s step in), and is gone.'],
    [21,'Two seconds later a full First steps out of the well (if the village has fewer than 8), and the well is supercharged for 6,000 ticks: six bottles of First Liquid without emptying.']],
  cam:(t, X) => oc(X.f, kf([[0,-.4,.2,7],[5,-.8,.2,6],[8,-.2,.25,9],[14,.3,.25,11],[17,.7,.2,8],[21,.5,.3,11],[32,-.4,.3,11]], t)),
  build(X){
    const {s} = X, vb = new VB(); island(vb,-6,0,0,11,(x,z,n)=> n>.9?'void_slate':C.es,19); island(vb,8,0,0,6,(x,z,n,d)=> d<2.6?null:n>.92?C.sculk:C.es,20); vb.build(s);
    X.w = wellAt(s, 8, .3, 0, 1.2);
    X.p = actor(s,'peeled'); X.F = [actor(s,'the-first@wellkeeper'), actor(s,'the-first@gatherer')]; X.nf = actor(s,'the-first');
    X.pl = person(); s.add(X.pl); X.lead = line(s,'#8a5a34');
    X.fx = burst(s,'#7cf0d8'); X.fx2 = burst(s,'#b48ee8');
    X.glow = bx(s,8,3,0,.9,6,.9,'#58e2c8',{glow:1,op:.35,add:1});
  },
  upd(t, T, X){
    const {L, p} = X;
    const pp = kf([[0,-4,.5,4],[6,-9,.5,2],[8,-9,.5,2],[16,4.6,.5,2.6],[32,4.6,.5,2.6]],t);
    X.pl.position.copy(pp); X.pl.userData.walk(T, (t < 6) || (t > 8 && t < 16)); X.pl.rotation.y = t < 8 ? yawTo(pp, p.g.position) : t < 16 ? Math.PI/2 : yawTo(pp, V3(8,0,0));
    const keys = [[0,-12,.5,0],[8.4,-12,.5,0],[16.4,6.2,.5,-.3],[17,7.8,.5,0],[32,7.8,.5,0]];
    const ppos = p.path(keys, t); if (t < 8.4) p.face(yawTo(ppos, pp)); if (t > 17) p.face(Math.PI/2);
    p.seq([[0,'idle'],[2.5,'stretch_glimpse'],[3.9,'idle'],[5,'provoked'],[6.2,'idle'],[8.4,'led'],[17,'step_in']], t);
    p.g.visible = t < 20;
    X.lead.visible = t > 7.6 && t < 17.4; if (X.lead.visible) X.lead.set(pp.clone().add(V3(.3,1.2,0)), p.ready ? p.wpos('neck') : ppos);
    showBurst(X.fx, V3(8,1,0), (t-19.6)/1.4); showBurst(X.fx2, ppos.clone().add(V3(0,2,0)), (t-2.6)/.6); X.fx2.scale.multiplyScalar(.3);
    X.glow.visible = t > 20; X.glow.scale.set(.9 + Math.sin(T*3)*.1, t > 20 ? Math.min(6,(t-20)*6) : .01, .9); X.glow.position.y = .5 + X.glow.scale.y/2;
    X.F[0].at(V3(10.6,.5,2.2), yawTo(V3(10.6,0,2.2), V3(8,0,0))); X.F[1].at(V3(10.4,.5,-2.6), yawTo(V3(10.4,0,-2.6), V3(8,0,0)));
    X.F[0].seq([[0,'idle'],[14,'listen'],[20.2,'offering'],[23.6,'consider']], t); X.F[1].seq([[0,'consider'],[20.3,'offering'],[23.7,'idle']], t);
    if (t < 20) lab(L,0,'The Peeled · '+(p.cur||'').replace('_',' '), p.top());
    X.nf.g.visible = t > 19.2; X.nf.at(kf([[19.2,8,-.6,0],[20.6,8,.5,0],[23,6.2,.5,1.6],[32,6.2,.5,1.6]],t), t < 21 ? -Math.PI/2 : yawTo(V3(6.2,0,1.6), pp)); X.nf.seq([[0,'phase_in'],[1.4,'stretch_walk'],[3.8,'listen'],[6,'idle']], Math.max(0,t-19.2));
    if (t > 20) lab(L,1,'Supercharged: 6 bottles without emptying', V3(8,6.6,0));
    if (t > 20.6) lab(L,2,'A First steps out', X.nf.top());
    X.focus = t < 20 ? p.g.position.clone().add(V3(0,2,0)) : V3(7.4,2,.6);
  }});

// 16. Shellless Shulker: the shell cracks, out it comes, it bites, and lodges in a passing Lith
SC.models_shellless = () => filmScene({dur:34, labels:6, atmos:{R:30, y0:-10, h:24, col:'#c8b0d8', seed:36, biome:'end_wastes'},
  steps:[[0,'A Decaying City: its domain is dead. The shulker’s shell has cracked where space stopped holding.'],
    [3,'The shell falls apart and a Shellless Shulker emerges, leaving a Cracked Shulker Shell (two make one whole shell).'],
    [6,'Out of its shell it walks on four stubby feet, the old lid now a mouth.'],
    [10,'It leaps at a target and bites; this low, it bites up and down too.'],
    [16,'A Lith drifts by. A Shellless within 16 blocks of one with a free pit makes for it.'],
    [21,'It lodges in a pit on the Lith’s back (two pits to a Lith). The pit is its shell now: it takes a fraction of the damage, and bites a block further.'],
    [27,'Knocked out by 4 damage, or set ashore, it waits a while before it seeks a Lith again.']],
  cam:(t, X) => oc(X.f, kf([[0,.6,.25,4],[3,.7,.2,3.5],[6,.4,.3,6],[10,.3,.3,5],[14,.2,.4,10],[18,-.3,.35,9],[22,-.5,.35,10],[27,-.6,.35,13],[34,-.8,.4,18]], t)),
  build(X){
    const {s} = X, vb = new VB();
    for (let x=-4;x<=6;x++) for (let z=-4;z<=5;z++) if (hn(x,z,11) > .12) vb.add(x,-.5,z, hn(x,z,12)>.6 ? 'crumbled_purpur' : (x+z)%2 ? C.pur : C.pur2);
    for (const [x,z,h] of [[-4,-4,4],[6,-4,2],[-4,3,3]]) for (let y=0;y<h;y++) vb.add(x,y+.5,z,C.pur2);
    vb.build(s); tearSea(s, 70, -10);
    X.sh = shulkerModel({cracked:1}); X.sh.position.set(0,0,0); s.add(X.sh);
    X.halves = [0,1].map(i => { const g = new TH.Group(); bx(g,0,0,0,1,1,.5,i ? '#9a6a9a' : '#7a4f7a'); s.add(g); return g; });
    X.ss = actor(s,'shellless-shulker'); X.pl = person(); s.add(X.pl);
    X.lith = actor(s,'lith',{lith:'pocked'}); X.fx = burst(s,'#c8b0d8');
  },
  upd(t, T, X){
    const {L, ss, lith} = X;
    X.sh.visible = t < 3; X.sh.userData.anim(T); X.sh.rotation.z = t > 2 && t < 3 ? Math.sin(T*40)*.05 : 0;
    X.halves.forEach((h,i) => { const u = cl((t-3)/.8); h.visible = t > 3; h.position.set((i ? .6 : -.6)*u*1.5, .5 - u*.25, 0); h.rotation.z = (i ? -1 : 1)*u*1.2; });
    showBurst(X.fx, V3(0,.6,0), (t-3)/.6);
    // the Lith, drifting past the city's edge
    const lx = V3(t < 10 ? -40 : t < 18 ? -40 + (t-10)/8*30.5 : -9.5 - (t-22 > 0 ? (t-22)*1.8 : 0), -2, -1); lith.at(lx, Math.PI/2); lith.seq([[0,'drift']], t);
    const pit = lx.clone().add(V3(.4,2,.6)), tgt = V3(3.6,0,-2.6);
    let p, yaw = 0;
    if (t < 6) { p = V3(0,0,0); yaw = .5; }
    else if (t < 10) { p = V3(0,0,0).lerp(V3(2.2,0,-1.4), (t-6)/4); yaw = yawTo(V3(0,0,0), tgt); }
    else if (t < 11) { p = arc(V3(2.2,0,-1.4), V3(2.9,0,-2), t-10, 1); yaw = yawTo(V3(0,0,0), tgt); }
    else if (t < 14) { p = V3(2.9,0,-2); yaw = yawTo(p, tgt); }
    else if (t < 18) { p = V3(2.9,0,-2).lerp(V3(-3.5,0,-.6), (t-14)/4); yaw = yawTo(V3(2.9,0,-2), V3(-3.5,0,-.6)); }
    else if (t < 19) { p = arc(V3(-3.5,0,-.6), pit, t-18, 2); yaw = -Math.PI/2; }
    else { p = pit.clone().add(V3(0,-.35,0)); yaw = Math.PI/2 + Math.sin(T*.6)*.6; }
    ss.at(p, yaw);
    ss.seq([[0,'idle'],[3.2,'emerge'],[4.8,'idle'],[6,'walk'],[10,'leap'],[11,'bite'],[11.6,'idle'],[12.6,'bite'],[13.2,'idle'],[14,'walk'],[18,'leap'],[19,'idle'],[24,'bite'],[24.6,'idle'],[28,'bite'],[28.6,'idle']], t);
    ss.g.visible = t > 3.1;
    const pp = V3(3.6,0,-2.6); X.pl.position.copy(pp); X.pl.rotation.y = yawTo(pp, ss.g.position);
    lab(L,0, t < 3.1 ? 'Cracked shulker' : 'Shellless Shulker · '+(ss.cur||''), t < 3.1 ? V3(0,1.6,0) : ss.top());
    if (t > 4 && t < 16) lab(L,1,'Cracked Shulker Shell', X.halves[0].position, .7);
    if (t > 12) lab(L,2,'Lith (Pocked) · a free pit', lx, 4.4);
    X.focus = t < 14 ? ss.g.position.clone().add(V3(0,.5,0)) : t < 19 ? ss.g.position.clone().lerp(lx, .4).add(V3(0,1,0)) : lx.clone().add(V3(0,2,0));
  }});

// 17. Wyrm-shadow: unfolds from a Wyrm's shadow, glides, swoops, bites, recoils from a cat
SC.models_shadow = () => filmScene({dur:30, labels:6, amb:.55, atmos:{R:28, y0:0, h:22, col:'#ff9ae6', seed:37, biome:'chorus_grove'},
  steps:[[0,'A Wyrm hovers over a domain island. Its shadow lies on the ground under it.'],
    [3,'Spawn: the shadow unfolds and lifts off as a Wyrm-shadow (never from insomnia: only near Wyrms, up to 2 near a player).'],
    [5,'It glides, and circles while it turns.'],
    [9,'Swoop: diving fast at a player, then bite.'],
    [13,'It climbs and circles again.'],
    [16,'A tamed cat sits by the player. The shadow dives again…'],
    [19,'…and recoils, hit on the way down, and keeps clear: cats keep them out of a base-sized radius.']],
  cam:(t, X) => oc(X.f, kf([[0,.6,.1,19],[3,.5,.2,7],[6,-.6,.3,9],[9,.6,.25,7],[13,-.4,.35,9],[17,.5,.2,7],[20,.7,.3,9],[30,-.5,.35,13]], t)),
  build(X){
    const {s} = X, vb = new VB(); island(vb,0,0,0,12,(x,z,n)=> n>.9?'domain_coral_block':C.es,43); vb.build(s);
    X.w = actor(s,'wyrm',{s:1.3}); X.sh = actor(s,'wyrm-shadow');
    X.blot = new TH.Mesh(new TH.CircleGeometry(2,16), new TH.MeshBasicMaterial({color:'#000', transparent:true, opacity:.45, depthWrite:false})); X.blot.rotation.x = -Math.PI/2; X.blot.position.y = .53; s.add(X.blot);
    X.pl = person(); s.add(X.pl); X.cat = catModel(); s.add(X.cat); X.fx = burst(s,'#ff6b8a');
  },
  upd(t, T, X){
    const {L, w, sh} = X;
    const wp = V3(-2 + Math.sin(T*.2)*1.5, 12 + Math.sin(T*.7)*.4, -2); w.at(wp, .6 + Math.sin(T*.2)*.3); w.seq([[0,'hover']], T);
    X.blot.position.x = wp.x; X.blot.position.z = wp.z; X.blot.scale.setScalar(t < 3.4 ? 1 : .6);
    const pp = V3(4,.5,4); X.pl.position.copy(pp); X.pl.rotation.y = yawTo(pp, sh.g.position);
    X.cat.visible = t > 15; X.cat.position.set(3,.5,4.8); X.cat.rotation.y = yawTo(V3(3,0,4.8), sh.g.position) + Math.PI; X.cat.userData.anim(T);
    const ring = (u, r, y, c) => V3(c.x + Math.cos(u)*r, y, c.z + Math.sin(u)*r);
    let p;
    if (t < 3) p = V3(wp.x, .6, wp.z);
    else if (t < 5) p = V3(wp.x, .6 + (t-3)*2.2, wp.z);
    else if (t < 9) p = ring((t-5)*.9, 6, 5 + Math.sin(t)*.4, V3(0,0,0));
    else if (t < 10.4) p = ring(4*.9, 6, 5, V3(0,0,0)).lerp(pp.clone().add(V3(0,1.6,0)), ss((t-9)/1.4));
    else if (t < 13) p = pp.clone().add(V3(0,1.6,0)).lerp(V3(-3,7,2), ss((t-10.4)/2.6));
    else if (t < 17) p = ring((t-13)*.9 + 2, 6, 6.5, V3(0,0,0));
    else if (t < 18.6) p = ring(4*.9 + 2, 6, 6.5, V3(0,0,0)).lerp(pp.clone().add(V3(-.6,2,0)), ss((t-17)/1.6));
    else p = pp.clone().add(V3(-.6,2,0)).lerp(V3(-14,14,-12), ss((t-18.6)/8));
    const p2 = sh.g.position.clone(); sh.g.position.copy(p); const d = p.clone().sub(X.lastP || p2); if (d.length() > .001) sh.face(Math.atan2(d.x, d.z)); X.lastP = p.clone();
    sh.seq([[2.6,'spawn'],[4,'glide'],[5,'circle'],[9,'swoop'],[10.2,'bite'],[10.7,'glide'],[13,'circle'],[17,'swoop'],[18.4,'recoil'],[19.6,'glide']], t, .2);
    sh.g.visible = t > 2.6;
    showBurst(X.fx, pp.clone().add(V3(0,1.6,0)), (t-10.3)/.5);
    lab(L,0,'Wyrm', wp, 1.6);
    if (sh.g.visible) lab(L,1,'Wyrm-shadow · '+(sh.cur||''), p, .8); else lab(L,1,'Its shadow', V3(wp.x,.6,wp.z), .4);
    if (X.cat.visible) lab(L,2,'Tamed cat', X.cat.position, 1);
    X.focus = t < 2.6 ? V3(wp.x, 6.5, wp.z) : p.clone().lerp(pp, .3);
  }});

// 18. Void Drifter: pods, a rider, the boost, a leap ashore, stranded, back to the tears
SC.models_drifter = () => filmScene({dur:34, labels:6, atmos:{R:34, y0:-1, h:16, col:'#b48ee8', seed:38, biome:'void_kelp_forest'},
  steps:[[0,'A void-tear sea in the Void Kelp Forest. Void Drifters drift, and play turn left or right as they turn.'],
    [4,'Hold Tendril Pods within 10 blocks and a Drifter turns to follow you.'],
    [9,'A large Drifter carries a rider over the tears, no saddle needed: ridden.'],
    [14,'Use a Chorus on a Stick to boost it: boost plays while it speeds. Sprint is 1.6 times faster.'],
    [19,'Hold jump to charge a leap: a full charge breaches about 112 blocks up, from the tear sea onto the islands, and carries about 60 along.'],
    [22,'Coming down over land it flings the rider ashore. Out of the tears the Drifter is stranded, flopping.'],
    [27,'Two fed Tendril Pods fall in love and breed. It never dives: a rider taken under is carried home like anyone else.']],
  cam:(t, X) => oc(X.f, kf([[0,0,.35,12],[4,.6,.3,9],[9,.4,.3,8],[14,-.3,.25,9],[19,-.2,.35,14],[22,-.9,.25,10],[27,.3,.35,9],[31,.3,.35,9],[34,0,.35,12]], t)),
  build(X){
    const {s} = X, vb = new VB(); island(vb,10,0,8,5,(x,z,n)=> n>.9?C.chorus:C.es,44); island(vb,-22,0,-4,6,(x,z,n)=> n>.9?'void_slate':C.es,45); vb.build(s);
    tearSea(s, 60, -.2);
    const r = rng(46); for (let i=0;i<16;i++){ const x = (r()-.5)*44, z = (r()-.5)*30; if (Math.hypot(x-10,z-8) < 7 || Math.hypot(x+22,z+4) < 8) continue; const h = 4 + r()*6; for (let k=0;k<h;k++) bx(s, x + Math.sin(k*.6)*.3, -.2 + k*.9, z, .25, .9, .25, k > h-2 ? '#c58cff' : 'void_tendril', k > h-2 ? {glow:1} : undefined); }
    X.big = actor(s,'void-drifter'); X.sm = actor(s,'void-drifter',{s:.6}); X.l1 = actor(s,'void-drifter',{s:.8}); X.l2 = actor(s,'void-drifter',{s:.8});
    X.pl = person(); s.add(X.pl); X.pod = itemModel('tendril-pod',.04); s.add(X.pod); X.stick = bx(s,0,0,0,.08,.9,.08,'#7b4f8c');
    X.hearts = puffs(s, 6, '#ff6bb0', .18); X.fx = burst(s,'#c58cff');
  },
  upd(t, T, X){
    const {L, big, sm} = X;
    const shore = V3(7,.5,5.5);
    const keys = [[0,-4,-.6,2],[4,0,-.6,-2],[8.6,5.2,-.6,3.6],[9.6,5.2,-.6,3.6],[14,-4,-.6,4],[19,-12,-.6,-2],[19.1,-12,-.6,-2]];
    let bp;
    if (t < 19.1) bp = big.path(keys, t);
    else if (t < 21.6) { bp = arc(V3(-12,-.6,-2), V3(-17.2,.4,-3.6), (t-19.1)/2.5, 6); big.g.position.copy(bp); big.face(yawTo(V3(-12,0,-2), V3(-17.2,0,-3.6))); }
    else if (t < 27) { bp = V3(-17.2,.45,-3.6); big.at(bp); big.g.rotation.z = Math.sin(T*9)*.3; }
    else { bp = V3(-17.2,.45,-3.6).lerp(V3(-11,-.6,-1), cl((t-27)/2)); big.at(bp, yawTo(V3(-17.2,0,-3.6), V3(-11,0,-1))); big.g.rotation.z = 0; }
    if (t < 21.6 || t > 27) big.g.rotation.z = t < 4 ? Math.sin(T)*.05 : 0;
    big.seq([[0,'drift'],[2,'turn_left'],[4,'turn_right'],[6,'drift'],[9.6,'ridden'],[14,'boost'],[19,'ridden'],[21.6,'stranded'],[27,'drift']], t);
    // the rider
    let pp;
    if (t < 9) pp = shore.clone();
    else if (t < 9.6) pp = arc(shore, bp.clone().add(V3(0,.35,0)), (t-9)/.6, 1);
    else if (t < 21.2) pp = big.g.position.clone().add(V3(0,.35,0));
    else if (t < 22.2) pp = arc(V3(-16.4,1.3,-3.4), V3(-21,.5,-5), (t-21.2), 1.5);
    else pp = V3(-21,.5,-5);
    X.pl.position.copy(pp); X.pl.rotation.y = t < 9 ? yawTo(pp, big.g.position) : t < 22.2 ? big.yaw : yawTo(pp, big.g.position);
    X.pl.userData.walk(T, false); X.pl.scale.y = t > 9.6 && t < 21.2 ? .8 : 1;
    X.pod.visible = t > 3 && t < 9.4; X.pod.position.copy(shore).add(V3(.3,1.3,-.3)); X.pod.rotation.y = T;
    X.stick.visible = t > 13.6 && t < 19; X.stick.position.copy(pp).add(V3(.3,1.5,.4)); X.stick.rotation.x = .8;
    // a small one wandering, and a pair in love
    const sa = T*.3; sm.at(V3(4 + Math.cos(sa)*6, -.4, -6 + Math.sin(sa)*4), -sa); sm.seq([[0, Math.sin(T*.3) > .5 ? 'turn_left' : 'drift']], T);
    X.l1.at(V3(6 + Math.sin(T*.5)*.4, -.5, -10), Math.PI/2 + Math.sin(T)*.2); X.l2.at(V3(8.6 - Math.sin(T*.5)*.4, -.5, -10.4), -Math.PI/2 + Math.sin(T)*.2);
    X.l1.seq([[0,'drift'],[24,'love']], t); X.l2.seq([[0,'drift'],[24.2,'love']], t);
    X.hearts.forEach((h,i) => { const k = ((T*.5 + i/6) % 1); h.visible = t > 24; h.position.set(7.3 + Math.sin(i*2)*.6, .6 + k*2, -10.2 + Math.cos(i)*.4); h.scale.setScalar(1-k*.6); });
    showBurst(X.fx, V3(-17.2,.6,-3.6), (t-21.4)/.8);
    lab(L,0,'Void Drifter · '+(big.cur||'').replace('_',' '), big.g.position, 1.6 + (t > 9.6 && t < 21.2 ? 1.4 : 0));
    if (X.pod.visible) lab(L,1,'Tendril Pods', X.pod.position, .5);
    if (X.stick.visible) lab(L,2,'Chorus on a Stick', X.stick.position, .6);
    if (t > 24) lab(L,3,'In love', X.l1.g.position.clone().lerp(X.l2.g.position,.5), 2.2);
    X.focus = t < 22.2 ? big.g.position.clone() : t < 26.5 ? big.g.position.clone().lerp(pp, .5) : t < 31 ? V3(7.3,0,-10.2) : big.g.position.clone();
  }});

// =====================================================================================================================
// Newer creatures (Dec 18 to 20): the Onlooker, the Custodian, the Elder Wyrm and the three prey.

// 20. The Onlooker: an eye over the Wastes that keeps your XP
SC.models_onlooker = () => filmScene({dur:36, labels:6, atmos:{R:34, y0:-4, h:26, col:'#b48ee8', seed:51, biome:'end_wastes'},
  steps:[[0,'An Onlooker drifts 14 to 30 blocks over the End Wastes, never within 96 blocks of a First well. Idle: it scans, dilates, rolls and sinks.'],
    [5,'It watches the nearest player within 48 blocks, keeping 12 to 24 blocks off: watch.'],
    [9,'Sneak and hold its gaze for 3 seconds and it takes your levels in, about two a second: pay. Your ledger holds up to 50 levels.'],
    [15,'Stand and hold its gaze and it gives them back: draw. A glance does nothing.'],
    [20,'A hostile within 16 blocks of you draws its eye first: warn. An Enderman comes over the rise.'],
    [25,'Stray XP orbs within 24 blocks drift up into the eye, unless a player is within 8 of them.'],
    [29,'Hit it and it spills a quarter of the stray XP it holds and blinks 16 blocks away: hurt, then blink.'],
    [33,'Die within 48 blocks of one, in its sight, and your whole XP bar goes into your ledger instead of onto the ground.']],
  cam:(t, X) => oc(X.f, kf([[0,.6,.3,20],[5,.9,.25,20],[9,1.4,.2,17],[15,1.1,.2,17],[20,.3,.25,22],[25,-.4,.35,20],[29,.5,.3,22],[36,.6,.3,22]], t)),
  build(X){
    const {s} = X, vb = new VB(); island(vb,0,0,0,12,(x,z,n)=> n>.93?C.es2:C.es,52); island(vb,15,-3,-8,5,C.es,53); vb.build(s);
    X.o = actor(s,'onlooker'); X.pl = person(); s.add(X.pl);
    X.en = person('#120d18'); X.en.scale.set(.8,1.55,.8); s.add(X.en);
    X.orbs = Array.from({length:7}, () => itemModel('xp-orb',.03)); X.orbs.forEach(m => s.add(m));
    X.flow = Array.from({length:6}, () => bx(s,0,0,0,.18,.18,.18,'#9cff6a',{glow:1}));
    X.gaze = beamMesh(s,'#d9b8ff',.025); X.fx = burst(s,'#9cff6a'); X.fx2 = burst(s,'#b48ee8');
  },
  upd(t, T, X){
    const {L, o} = X;
    const pp = kf([[0,-6,.5,6],[5,-2,.5,3],[28,-2,.5,3],[29.6,-1.6,.5,3.4],[36,-1.6,.5,3.4]],t);
    X.pl.position.copy(pp); X.pl.userData.walk(T, t < 5); X.pl.scale.y = t > 9 && t < 15 ? .86 : 1;
    let op = kf([[0,6,9,-6],[5,2,8,-8],[9,1,7.5,-9],[20,1,7.5,-9],[29.3,1,7.5,-9],[29.8,11,10,-14],[36,11,10,-14]],t);
    op.y += Math.sin(T*.8)*.3; o.at(op, yawTo(op, t > 20 && t < 25 ? X.en.position : pp));
    o.seq([[0,'idle'],[2,'idle_scan'],[5,'watch'],[9,'pay'],[13,'watch'],[15,'draw'],[19,'watch'],[20,'warn'],[24,'watch'],[29,'hurt'],[29.4,'blink'],[30,'drift'],[33,'watch']], t, .3);
    const head = pp.clone().add(V3(0,1.75*X.pl.scale.y,0));
    X.pl.rotation.y = yawTo(pp, op);
    X.gaze.visible = (t > 9 && t < 19); if (X.gaze.visible) beamBetween(X.gaze, head, op);
    X.flow.forEach((m,i) => { const u = (T*.7 + i/6) % 1; m.visible = (t > 10 && t < 14.6) || (t > 16 && t < 18.8); const a = t < 15 ? head : op, b = t < 15 ? op : head; m.position.copy(a).lerp(b, u); });
    const ep = kf([[0,14,.5,-10],[20,14,.5,-10],[23,9,.5,-7],[36,9,.5,-7]],t); X.en.position.copy(ep); X.en.visible = t > 19.5 && t < 28; X.en.userData.walk(T, t > 20 && t < 23); X.en.rotation.y = yawTo(ep, pp);
    X.orbs.forEach((m,i) => { const g = V3(-7 + i*1.6, .7, 7 - (i%3)); const u = cl((t - 25 - i*.25)/2.2); m.visible = t > 24.5 && u < 1; m.position.copy(g).lerp(op, ss(u)); m.rotation.y = T*3; });
    showBurst(X.fx, V3(1,7.5,-9), (t-29)/.6); showBurst(X.fx2, V3(11,10,-14), (t-29.8)/.6);
    lab(L,0,'Onlooker · '+(o.cur||'').replace('_',' '), op, 2);
    if (t > 9 && t < 15) lab(L,1,'Sneaking: paying in', head, .5); else if (t > 15 && t < 19) lab(L,1,'Standing: drawing out', head, .5);
    if (X.en.visible) lab(L,2,'A hostile within 16', X.en.position, 3.2);
    if (t > 25 && t < 28) lab(L,3,'Stray orbs drift up', V3(-3,1.4,6));
    if (t > 29 && t < 31) lab(L,4,'Spills a quarter, blinks 16 away', V3(1,9,-9));
    if (t > 33) lab(L,5,'Death in its sight: the whole bar is banked', pp, 2.4);
    X.focus = t < 20 ? op.clone().lerp(pp, .45) : t < 25 ? op.clone().lerp(X.en.position, .4) : t < 29 ? V3(-2,5,0) : op.clone().lerp(pp, .5);
  }});

// 21. The Custodian: shut while its target watches, open when it blinks
SC.models_custodian = () => filmScene({dur:34, labels:6, amb:.7, atmos:{R:24, y0:-2, h:18, col:'#d0a0e8', seed:54, top:'#1e1030', bot:'#07040c'},
  steps:[[0,'The top floor of a Domain City’s tallest tower. The Custodian keeps the top vault and walks its round: the vault, a window, fallen purpur put back. Idles: tend and window.'],
    [5,'A player opens something in its tower and it turns on them. While its target watches it, its plates stay shut, it walks at a third of its pace and takes 30% damage.'],
    [11,'Look away and light leaks from its plates for 8 ticks: windup. Look back in time and the blink is stopped.'],
    [14,'Too late: it blinks out and arrives limbs first, behind its target, at least 3.5 blocks from where it stood.'],
    [16,'Its plates stand open for 30 ticks, the violet showing: open. Now it takes every point of damage.'],
    [18,'Then it swings its slab arm: 11 damage and a hard throw back. Its reach is 3 blocks.'],
    [22,'Back to watching it: the plates shut again. Fight it off its floors and it heals 4 a second.'],
    [27,'Beaten (80 health, half again for each extra fighter), it drops 40 XP and nothing else, and the top vault opens once for each player.']],
  cam:(t, X) => oc(X.f, kf([[0,.4,.35,9],[5,.9,.3,8.5],[11,1.6,.3,7.5],[14,2.3,.3,7.5],[16,2.6,.28,7],[18,2.8,.28,7.5],[22,1.2,.3,8.5],[27,.6,.35,9],[34,.4,.35,9.5]], t)),
  build(X){
    const {s} = X, vb = new VB();
    for (let x=-8;x<=8;x++) for (let z=-8;z<=8;z++){ vb.add(x,-.5,z, (x+z)&1 ? C.pur : C.pur2); const e = Math.max(Math.abs(x),Math.abs(z)); if (e === 8){ const post = Math.abs(x) === 8 && Math.abs(z) === 8; for (let y=0;y<(post ? 5 : 1);y++) vb.add(x,y+.5,z, y === 4 ? C.pur2 : C.pur); } }
    for (let x=-1;x<=1;x++) for (let y=0;y<2;y++) vb.add(x,y+.5,-7, y ? 'top_vault' : 'polished_void_slate');
    vb.build(s);
    X.c = actor(s,'custodian'); X.pl = person(); s.add(X.pl);
    X.v = bx(s,0,1.1,-6.6,1.6,1.4,.3,'#6a4f8e',{glow:1}); X.fx = burst(s,'#c58cff'); X.fx2 = burst(s,'#c58cff'); X.xp = burst(s,'#9cff6a');
    X.look = beamMesh(s,'#ffffff',.02);
  },
  upd(t, T, X){
    const {L, c} = X;
    const pp = kf([[0,5,.5,6],[5,3,.5,3],[11,3,.5,3],[14,3,.5,3],[18.6,3.4,.5,3.6],[19.2,4.6,.5,5.2],[34,4.6,.5,5.2]],t);
    X.pl.position.copy(pp); X.pl.userData.walk(T, t < 5);
    let cp = kf([[0,-4,.5,-4],[2.5,-5.4,.5,-2],[5,-3,.5,-3],[11,-1,.5,-1],[14.2,-1,.5,-1],[14.5,2.2,.5,1.4],[34,2.2,.5,1.4]],t);
    if (t > 14.2 && t < 14.5) c.g.visible = false; else c.g.visible = t < 30.5;
    c.at(cp, t < 2.5 ? yawTo(cp, V3(0,0,-7)) : t < 5 ? yawTo(cp, V3(-8,1,-2)) : yawTo(cp, pp));
    c.seq([[0,'idle_tend'],[2.5,'idle_window'],[5,'idle_watched'],[6.5,'walk'],[11,'windup'],[14,'blink_out'],[14.5,'arrive'],[15.3,'open'],[18,'attack'],[19.2,'idle_watched'],[22,'walk'],[24,'idle_watched'],[27,'death']], t, .2);
    const watching = (t > 5 && t < 11) || t > 19.2;
    X.pl.rotation.y = watching ? yawTo(pp, cp) : yawTo(pp, cp) + 2.6;
    X.look.visible = watching && t < 27; if (X.look.visible) beamBetween(X.look, pp.clone().add(V3(0,1.75,0)), cp.clone().add(V3(0,2.4,0)));
    showBurst(X.fx, V3(-1,1.5,-1), (t-14)/.4); showBurst(X.fx2, V3(2.2,1.5,1.4), (t-14.4)/.5); showBurst(X.xp, V3(2.2,1,1.4), (t-30)/1.2);
    X.v.material.color.set(t > 30 ? '#f0d0ff' : '#6a4f8e');
    X.pl.children[5] && (X.pl.children[5].rotation.x = [16.2,16.8,17.4,23,24.5,26].some(a => t > a && t < a + .3) ? -1.4 : 0);
    lab(L,0,'Custodian · '+(c.cur||'').replace('_',' '), cp, 3.4);
    if (watching && t < 27) lab(L,1,'Watched: shut, slow, 30% damage', cp, 4.1);
    if (t > 11 && t < 14) lab(L,2,'Looked away: windup, 8 ticks', cp, 4.1);
    if (t > 15.3 && t < 18) lab(L,3,'Open: full damage', cp, 4.1);
    if (t > 18 && t < 19.2) lab(L,4,'Slab arm: 11', pp, 2.4);
    lab(L,5, t > 30 ? 'Top vault: opens once for each player' : 'Top vault', V3(0,2.2,-6.6));
    X.focus = cp.clone().lerp(pp, .45).add(V3(0,1.4,0));
  }});

// 22. The Elder Wyrm: found in an old domain, tamed with Coral Dust in the breath, ridden
SC.models_elder = () => filmScene({dur:40, labels:6, atmos:{R:44, y0:-4, h:40, col:'#ff9ae6', seed:55, biome:'chorus_grove'},
  steps:[[0,'An old living domain: at least 10 days alive, life 0.7 or more. One Elder Wyrm at most near you, 14 to 40 blocks up. It hovers, looks around and shakes out its frills.'],
    [6,'Climb onto it. Ride it up into the breath, the cloud layer or a breath cloud, and feed it Coral Dust from its back: eat.'],
    [11,'Out of the breath it turns the dust down: refuse.'],
    [14,'Three Coral Dust eaten in the breath and it takes you as its rider: tame. Each dust after that heals 6.'],
    [18,'Ridden, it holds its shoulders still and flies at 4 blocks a second, easing in and out; hold jump to climb.'],
    [23,'A Breathbloom on a Stick, used while steering, gives a burst 1.6 times as fast for 3 seconds.'],
    [27,'At the breath’s edge over the void it turns back by itself: “The breath thins here”. It is never lost to the void.'],
    [32,'Out of a living domain or a Heart’s zone it can’t fly: it settles gently, lands, and slithers or coils on the ground.'],
    [37,'Get off in the air and you have 10 seconds of Slow Falling. It sheds a Wyrm Scale every 9,000 to 18,000 ticks while nourished.']],
  cam:(t, X) => oc(X.f, kf([[0,.6,.2,22],[6,1.2,.15,16],[11,1.8,.15,16],[14,2.4,.2,18],[18,3.2,.25,26],[23,3.6,.2,28],[27,4.2,.3,30],[32,4.8,.25,24],[37,5.4,.2,22],[40,5.8,.2,24]], t)),
  build(X){
    const {s} = X, vb = new VB(); island(vb,0,0,0,18,(x,z,n)=> n>.9?'breath_moss':n>.82?C.chorus:C.es,56); island(vb,-34,-2,10,9,C.es,57); vb.build(s);
    X.cl = []; const r = rng(58); for (let i=0;i<16;i++){ const c = bx(s,-24 + r()*48, 26 + r()*3, -24 + r()*48, 6 + r()*6, 1.2, 6 + r()*6, '#f5a8e0',{op:.32}); X.cl.push(c); } storm(X.cl);
    X.w = actor(s,'elder-wyrm'); X.pl = person(); s.add(X.pl);
    X.dust = itemModel('coral-dust',.04); s.add(X.dust); X.stick = itemModel('breathbloom',.04); s.add(X.stick);
    X.fx = burst(s,'#ff9ae6'); X.fx2 = burst(s,'#ff9ae6'); X.edge = bx(s,30,24,0,.2,14,30,'#ffd0f0',{glow:1,op:.18,add:1});
  },
  upd(t, T, X){
    const {L, w} = X;
    const path = [[0,0,20,0],[6,0,20,0],[9,4,27,-2],[14,4,27.5,-2],[18,10,28,2],[23,22,28,6],[26,30,27,6],[27.5,32,27,4],[30,22,27,-2],[32,-8,18,4],[35,-30,4.5,10],[40,-34,4.5,8]];
    const wp = w.path(path, t); if (t < 6) w.face(T*.05);
    w.seq([[0,'hover'],[2,'look_around'],[4.6,'shake'],[6,'hover'],[7,'rise'],[9,'hover'],[9.6,'eat'],[11.2,'refuse'],[12.4,'hover'],[14,'tame'],[17,'ridden'],[32,'descend'],[34.6,'land'],[36.8,'slither'],[38.6,'coil']], t, .3);
    // the rider: on the ground, climbing on, then on its back
    if (t < 6){ X.pl.position.copy(kf([[0,6,.5,6],[5,2,.5,2],[6,0,19,0]],t)); X.pl.userData.walk(T, t < 5); }
    else if (t < 37){ X.pl.position.copy(w.ready ? w.wpos('saddle') : wp).add(V3(0,-.75,0)); X.pl.rotation.y = w.yaw; X.pl.userData.walk(T, false); }
    else { X.pl.position.copy(kf([[37,-30,10,9],[40,-32,5.5,6]],t)); }
    if (t < 6) X.pl.rotation.y = yawTo(X.pl.position, wp);
    X.cl.forEach((c,i) => c.visible = true);
    X.dust.visible = (t > 9.3 && t < 9.9) || (t > 10.9 && t < 11.6) || (t > 13.7 && t < 14.2); X.dust.position.copy(X.pl.position).add(V3(.4,1.3,.3)); X.dust.rotation.y = T*2;
    X.stick.visible = t > 22.6 && t < 26; X.stick.position.copy(X.pl.position).add(V3(.5,1.4,.2));
    showBurst(X.fx, wp.clone().add(V3(0,1,0)), (t-14.2)/1); showBurst(X.fx2, wp, (t-23)/.8);
    X.edge.visible = t > 25 && t < 31;
    lab(L,0,'Elder Wyrm · '+(w.cur||'').replace('_',' '), wp, 3.2);
    if (t > 9 && t < 11) lab(L,1,'In the breath: eats', X.dust.position, .5);
    if (t > 11 && t < 12.6) lab(L,1,'Out of the breath: refuses', wp, 4);
    if (t > 14 && t < 17) lab(L,2,'Tamed: three Coral Dust', wp, 4.2);
    if (t > 23 && t < 26) lab(L,3,'Breathbloom on a Stick: 1.6x for 3 s', wp, 4.2);
    if (t > 26.5 && t < 30) lab(L,4,'The breath thins here', V3(30,30,2));
    if (t > 32 && t < 37) lab(L,5,'No breath here: it settles', wp, 3);
    X.focus = wp.clone().add(V3(0,1.5,0));
  }});

// 23. The three prey: the Scutter curls, the Chorus Moth pollinates, the Shardmole digs in
SC.models_prey = () => filmScene({dur:36, labels:6, atmos:{R:30, y0:-2, h:16, col:'#c8b0d8', seed:59, top:'#1c1028', bot:'#06040a'},
  steps:[[0,'Three islands, three prey. On the End Wastes Scutters wander in groups of up to four and stop to forage in the dust.'],
    [4,'A player who isn’t sneaking within 6 blocks, or a First, sends them running. Hurt, one rolls into a ball for four seconds and takes 40% damage.'],
    [10,'Fed a Chorus Fruit it trusts you for five minutes and digs up two finds: popped chorus, a small Shelf bud, now and then a pearl or a Fragment.'],
    [14,'In the Chorus Grove a Chorus Moth lands on a chorus flower to rest for 5 to 15 seconds. Each rest has a one-in-four chance to grow the flower a step.'],
    [20,'Come within 2.5 blocks and it startles, flashing its eye spots, then takes off.'],
    [24,'On the Crystal Shelf a Shardmole sniffs and scratches. A player who isn’t sneaking within 7 blocks and it digs in until only its crystals show.'],
    [29,'Dug in, it takes a quarter of the damage. Six quiet seconds later it climbs back out.'],
    [33,'The First hunt all three, the moth only at rest. Sneak and none of them minds you.']],
  cam:(t, X) => oc(X.f, kf([[0,-.4,.35,10],[4,-.2,.3,9],[10,.2,.3,8],[13,.3,.35,10],[15,.4,.5,4.5],[20,.6,.45,4],[22,.8,.4,7],[24,1.6,.3,10],[29,1.8,.28,9],[33,2.2,.45,24],[36,2.4,.45,26]], t)),
  build(X){
    const {s} = X, vb = new VB();
    island(vb,-14,0,0,7,(x,z,n)=> n>.9?C.es2:C.es,60);
    island(vb,0,0,-14,7,(x,z,n)=> n>.86?'breath_moss':C.es,61);
    island(vb,14,0,0,7,(x,z,n)=> n>.8?'shelf_crystal':C.es,62);
    vb.build(s);
    chorusPlant(s, 1, 0, -14); chorusPlant(s, -4, 0, -17); X.flower = W.blk(s,C.chfl,1,7,-14,{s:.9});
    for (const [x,z,h] of [[16,2,2.2],[12,-2,1.6],[15,-3,1.2]]) bx(s,x,.5+h/2,z,.5,h,.5,'shelf_crystal');
    X.sc = [0,1,2].map(() => actor(s,'scutter')); X.moth = actor(s,'chorus-moth'); X.mole = actor(s,'shardmole');
    X.pl = person(); s.add(X.pl); X.fruit = itemModel('chorus',.035); s.add(X.fruit);
    X.finds = [itemModel('chorus-litter',.03), itemModel('shelf-bud',.03)]; X.finds.forEach(m => s.add(m));
    X.fx = burst(s,'#e8d8ff'); X.fx2 = burst(s,'#9cc6d0');
  },
  upd(t, T, X){
    const {L, sc, moth, mole} = X;
    // the player walks from island to island
    const pp = kf([[0,-8,.5,6],[4,-11,.5,3],[9,-11,.5,3],[10,-12.6,.5,1.6],[13,-12.6,.5,1.6],[16,-2,.5,-8],[19.5,-.2,.5,-12.4],[21,-.2,.5,-12.4],[24,8,.5,4],[27,11.6,.5,2],[33,11.6,.5,2],[36,0,.5,0]],t);
    X.pl.position.copy(pp); X.pl.userData.walk(T, (t < 4) || (t > 13 && t < 19.5) || (t > 21 && t < 27) || t > 33);
    // Scutters
    sc.forEach((A,i) => {
      const home = V3(-14 + [-1.5,1.2,.2][i], .5, [1,-.6,2.6][i]);
      let p = home.clone();
      if (t > 4 && t < 9 && i !== 0) p = home.clone().add(V3(-3 - i, 0, -2 + i*2).multiplyScalar(cl((t-4)/1.5)));
      if (t >= 9) p = home.clone().add(V3(-3 - i, 0, -2 + i*2)).lerp(home, cl((t-9)/4));
      A.at(p, t > 4 && t < 5.5 && i ? yawTo(pp, p) : yawTo(p, pp) + (t < 4 ? 1 + i : 0));
      if (i === 0) A.seq([[0,'forage'],[2,'idle'],[4,'hurt'],[4.3,'curl_in'],[4.8,'curled'],[8.6,'uncurl'],[9.4,'idle'],[10.4,'eat'],[11.8,'forage'],[13.8,'idle_sniff']], t, .2);
      else A.seq([[0,'idle_groom'],[4,'run'],[5.6,'idle'],[9,'walk'],[13,'idle']], t, .2);
    });
    X.fruit.visible = t > 9.8 && t < 10.6; X.fruit.position.copy(pp).add(V3(-.4,1.2,-.3));
    X.finds.forEach((m,i) => { m.visible = t > 12 + i && t < 14.5; m.position.copy(sc[0].g.position).add(V3(.6 - i*1.2, .4 + Math.sin(T*3)*.06, .5)); m.rotation.y = T; });
    // the moth
    const fpos = V3(1,6.55,-14);
    const mp = kf([[0,6,6,-10],[14,4,5.8,-12],[15.6,1,6.55,-14],[20.2,1,6.55,-14],[21.4,4,8,-18],[36,6,9,-20]],t);
    moth.at(t > 15.6 && t < 20.2 ? fpos : mp, t > 15.6 && t < 20.2 ? .8 : yawTo(mp, kf([[0,6,6,-10],[14,4,5.8,-12],[15.6,1,6.55,-14],[20.2,1,6.55,-14],[21.4,4,8,-18],[36,6,9,-20]], t + .3)));
    moth.seq([[0,'drift'],[13,'hover'],[14.8,'land'],[15.65,'rest'],[16.6,'dust_puff'],[17.6,'rest_fan'],[20,'startle'],[21.2,'take_off'],[21.8,'fly'],[23,'drift']], t, .15);
    showBurst(X.fx, fpos, (t-16.6)/.8);
    X.flower.visible = t > 21.6;
    // the Shardmole
    const mo = V3(14,.5,0); mole.at(mo, yawTo(mo, pp));
    mole.seq([[0,'idle'],[24,'idle_sniff'],[26,'idle_scratch'],[27,'dig_in'],[28.4,'burrowed'],[33,'dig_out'],[34.2,'idle']], t, .2);
    showBurst(X.fx2, mo.clone().add(V3(0,.4,0)), (t-27)/1);
    X.pl.rotation.y = t < 13 ? yawTo(pp, sc[0].g.position) : t < 21 ? yawTo(pp, fpos) : yawTo(pp, mo);
    X.pl.children[5] && (X.pl.children[5].rotation.x = (t > 3.8 && t < 4.1) || (t > 29.5 && t < 29.8) ? -1.4 : 0);
    lab(L,0,'Scutter · '+(sc[0].cur||'').replace('_',' '), sc[0].g.position, 1.2);
    lab(L,1,'Chorus Moth · '+(moth.cur||'').replace('_',' '), moth.g.position, .9);
    lab(L,2,'Shardmole · '+(mole.cur||'').replace('_',' '), mo, 1.4);
    if (t > 12 && t < 14.5) lab(L,3,'Two finds dug up', sc[0].g.position, 2);
    if (t > 21.6 && t < 24) lab(L,4,'1 in 4: the flower grew a step', fpos, 1.6);
    if (t > 28.4 && t < 33) lab(L,5,'Dug in: a quarter of the damage', mo, 2.2);
    X.focus = t < 13 ? V3(-14,1,1) : t < 22 ? V3(1,6.6,-14) : t < 33 ? V3(14,1,0) : V3(0,2,-4);
  }});

// =====================================================================================================================
// The lineup: every model side by side, to scale, on a block grid. Picks set what they are all doing.
const LINE = [
  // id, name, [x, z], yaw, {idle, move, act, hurt, death}
  ['void-mote','Void Mote',[-8,7],.3,{idle:'drift',move:'drift',act:'released',hurt:'bottled',death:'fade'},{s:1}],
  ['tear-cube','Tear Cube',[-6.4,7],.3,{idle:'idle',move:'idle',act:'idle',hurt:'hurt',death:'death'}],
  ['shellless-shulker','Shellless Shulker',[-4.6,7],.3,{idle:'idle',move:'walk',act:'bite',hurt:'hurt',death:'death'}],
  ['tear-frog','Tear Frog',[-2.8,7],.3,{idle:'idle',move:'walk',act:'tongue',hurt:'hurt',death:'death'}],
  ['chorus-crawler','Chorus Crawler',[-.8,7],.3,{idle:'idle',move:'walk',act:'chew',hurt:'hurt',death:'death'}],
  ['end-brewer','End Brewer',[1.2,7],.3,{idle:'idle',move:'walk',act:'brewing',hurt:'hurt',death:'death'}],
  ['seam-crawler','Seam Crawler',[4.4,7],.3,{idle:'idle',move:'walk',act:'spin',hurt:'hurt',death:'death'}],
  ['wyrm-shadow','Wyrm Shadow',[8.6,7],.3,{idle:'glide',move:'swoop',act:'bite',hurt:'hurt',death:'death'}],
  ['peeled','The Peeled',[-9,0],.3,{idle:'idle',move:'walk',act:'stretch_glimpse',hurt:'hurt',death:'death'}],
  ['the-first','The First',[-6.6,0],.3,{idle:'idle',move:'stretch_walk',act:'offering',hurt:'hurt',death:'death'}],
  ['hollow','The Hollow',[-4,0],.3,{idle:'drift',move:'drift_loose',act:'restore',hurt:'hurt',death:'death'}],
  ['void-drifter','Void Drifter',[-.8,0],.3,{idle:'drift',move:'ridden',act:'boost',hurt:'hurt',death:'death'}],
  ['threshold-keeper','Threshold Keeper',[3,0],.3,{idle:'idle',move:'walk',act:'sweep',hurt:'hurt',death:'death'}],
  ['breath-grazer','Breath Grazer',[7.4,0],.3,{idle:'idle',move:'drift',act:'feed',hurt:'startled',death:'death'}],
  ['ingestor','Ingestor',[-8,-7],.3,{idle:'idle',move:'walk',act:'cultivate',hurt:'hurt',death:'death'}],
  ['wyrm','Wyrm',[-2.6,-7],.3,{idle:'hover',move:'swim',act:'shed',hurt:'hurt',death:'death'}],
  ['lith','Lith',[4.6,-8],.3,{idle:'breathe',move:'drift',act:'dock',hurt:'hurt',death:'crumble'},{lith:'grove'}],
  ['cluster-dragon','Eyrie Dragon',[-9,-30],.0,{idle:'perch_idle',move:'fly',act:'roar',hurt:'hurt',death:'death'}],
  // the newer ones (Dec 16 to 19)
  ['scutter','Scutter',[-10,14],.3,{idle:'idle',move:'walk',act:'forage',hurt:'curl_in',death:'death'}],
  ['shardmole','Shardmole',[-7.6,14],.3,{idle:'idle',move:'walk',act:'dig_in',hurt:'hurt',death:'death'}],
  ['chorus-moth','Chorus Moth',[-5.4,14],.3,{idle:'rest',move:'fly',act:'dust_puff',hurt:'hurt',death:'death'},{y:.6}],
  ['puffwisp','Puffwisp',[-3,14],.3,{idle:'idle',move:'drift',act:'pulse',hurt:'hurt',death:'pop'},{y:.8}],
  ['vaulter','Vaulter',[0,14],.3,{idle:'idle',move:'walk',act:'leap',hurt:'hurt',death:'death'}],
  ['chainbound-crawler','Chainbound Crawler',[3.6,14],.3,{idle:'idle',move:'walk',act:'lash',hurt:'hurt',death:'death'}],
  ['shellward','Shellward',[7,14],.3,{idle:'idle',move:'walk',act:'fire',hurt:'hurt_shut',death:'death'}],
  ['custodian','Custodian',[10.4,14],.3,{idle:'idle',move:'walk',act:'attack',hurt:'hurt',death:'death'}],
  ['onlooker','Onlooker',[10.4,0],.3,{idle:'idle',move:'drift',act:'pay',hurt:'hurt',death:'death'},{y:2}],
  ['elder-wyrm','Elder Wyrm',[0,-16],1.2,{idle:'hover',move:'glide',act:'eat',hurt:'hurt',death:'death'},{y:1}],
  ['wild-dragon@young','Young Dragon',[1,-24],.4,{idle:'perch_idle',move:'glide',act:'perch_sniff',hurt:'hurt',death:'death'},{s:.25}],
  ['wild-dragon','Wild Dragon',[10,-31],-.2,{idle:'perch_idle',move:'fly',act:'roar',hurt:'hurt',death:'death'},{s:.6}]];
SC.models_lineup = () => {
  const s = new TH.Scene(); lights(s, .8, .85); atmos(s, {R:30, y0:-2, h:20, seed:47});
  const vb = new VB(); for (let x=-15;x<=15;x++) for (let z=-40;z<=18;z++) vb.add(x,-.5,z, (x+z)&1 ? C.es : C.es2); vb.build(s);
  const A = LINE.map(([id,,[x,z],yaw,,o]) => { const a = actor(s, id, o || {}); a.at(V3(x, id === 'lith' ? 2 : (o && o.y) || 0, z), yaw); return a; });
  const L = LINE.map(([,n]) => ({t:n, p:V3(), hide:false}));
  let mode = 'idle', t0 = 0, T0 = 0;
  const S = {scene:s, labels:L, picks:[['idle','Resting'],['move','Moving'],['act','Doing'],['hurt','Hurt'],['death','Death']], first:'idle',
    cam:{target:V3(0,1,-9), dist:60, el:.6, az:.12, min:6, max:140},
    pick(k){ mode = k; S.key = k; t0 = T0; document.querySelectorAll(`[data-pickfor="${S.id}"] button`).forEach(b => b.setAttribute('aria-pressed', b.dataset.k === k)); },
    act(a,k){ if (a === 'pick') S.pick(k); },
    update(T){ T0 = T; A.forEach((a,i) => { const an = LINE[i][4][mode]; const info = a.an[an]; let lt = T - t0; if (info && info.loop !== 'loop') lt = lt % (info.len + 1.5); a.seq([[0, an]], lt); const h = a.box ? a.box.max.y - Math.min(0, a.box.min.y) : 0; L[i].t = LINE[i][1] + (a.box ? ` · ${(a.box.max.y - a.box.min.y).toFixed(1)} tall` : ''); L[i].p.copy(a.g.position).add(V3(0, (a.box ? a.box.max.y : 1) + .4, 0)); }); }};
  return S;
};
}
