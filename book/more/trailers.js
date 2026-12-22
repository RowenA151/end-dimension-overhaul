// The bestiary's trailers: each creature on its own small set, shot like a film. A trailer plays by itself and loops;
// dragging swings the camera round. This file is the stage (sets, camera, particles, lights, sound cues); the trailers
// themselves are in trailers.<area>.js, one trailer(id, {...}) each. Scene ids are 'trailer_<creature id>'.
//
// trailer(id, {title, dur, biome, amb, key, fog:[near,far], set(X), upd(t, X, dt), shots, cues, caps, still})
//   shots: [t0, {on, a:[az, el, dist], b:[az, el, dist], fov, dy}]  az 0 looks at the set from +z; a moves to b until the next shot
//   cues:  [t0, X => ...]  one-shot events: X.emit (particles), X.flash (light), X.shake, X.snd (sound)
//   caps:  [t0, 'text']    '' clears it
{
const W = window.WK, {TH, C, V3, SC, RM, hn, rng, ss, seg, kf, M, bx, blk, isBlk, VB, atmos, skyBg, person, itemModel, btex} = W;
const rad = TH.MathUtils.degToRad, cl = (x, a=0, b=1) => Math.max(a, Math.min(b, x)), lerp = (a, b, u) => a + (b - a)*u;
const OPEN = /plant|flower|_fan|coral$|breathbloom|carpet|cluster|_bud|rod$|chain|lantern|fronds|vine|sprout|limb|slab|stairs|wall|tendril$|sac$|nest$|cocoon|litter$|puff$|crystal$|torch|ladder|egg|joint|well$|stormglass|star$|glass|heart$|kelp|web|vein|dripstone/;

// ---------- sound: off until the reader turns it on; one trailer plays at a time ----------
let AC = null, live = null, on = false; const BUF = {};
const buf = n => BUF[n] || (BUF[n] = fetch(`sounds/${n.replace('/', '-')}.mp3`).then(r => r.ok ? r.arrayBuffer() : Promise.reject(r.status)).then(a => new Promise((ok, no) => AC.decodeAudioData(a, ok, no))).catch(() => null));
const marks = () => document.querySelectorAll('[data-act=sound]').forEach(b => { const v = b.closest('figure').querySelector('.v3d')?._v, me = on && v && v.S === live; b.setAttribute('aria-pressed', me); b.textContent = me ? 'Sound on' : 'Sound'; });
window.TRAILER = {
  sound(S){
    if (on && live === S){ on = false; marks(); return; }
    AC = AC || new (window.AudioContext || window.webkitAudioContext)(); if (AC.state === 'suspended') AC.resume();
    on = true; live = S; (S.sounds || []).forEach(buf); marks();
  }};
function play(S, n, vol=1, rate=1){
  if (!on) return;
  if (live !== S){ if (window.WORLD.views().some(v => v.S === live)) return; live = S; marks(); } // the page was turned: the next trailer takes over
  buf(n).then(b => { if (!b || !on) return; const s = AC.createBufferSource(), g = AC.createGain(); s.buffer = b; s.playbackRate.value = rate; g.gain.value = vol*.8; s.connect(g); g.connect(AC.destination); s.start(); });
}

// ---------- the stage ----------
function stage(id, o){
  const s = new TH.Scene(), bi = window.BLK.biomes[o.biome] || {}, X = {s, mobs:[], t:0};
  const fc = new TH.Color(o.haze || bi.fog_color || '#24606e').multiplyScalar(o.hazeK ?? .55), f = o.fog || [14, 46];
  atmos(s, {biome:o.biome, R:o.motes || 16, n:o.moteN ?? 70, y0:-1, h:12, size:o.moteSize || 2, particle:o.mote, col:o.moteCol});
  s.background = skyBg(o.top || bi.sky_color || '#09181c', '#' + fc.getHexString()); s.fog = new TH.Fog(fc, f[0], f[1]);
  s.add(new TH.AmbientLight(o.ambCol || '#cfd6ff', o.amb ?? .5));
  const key = new TH.DirectionalLight(o.keyCol || '#fff3e0', o.key ?? .85), S0 = o.shadow || 13; key.position.set(...(o.keyAt || [7,15,9])); key.castShadow = true;
  Object.assign(key.shadow.camera, {left:-S0, right:S0, top:S0, bottom:-S0, near:1, far:50}); key.shadow.mapSize.set(1024,1024); key.shadow.bias = -.0015; key.shadow.normalBias = .03; s.add(key);
  const rim = new TH.DirectionalLight(o.rimCol || '#9d86ff', o.rim ?? .5); rim.position.set(-7,5,-9); s.add(rim); X.key = key;
  // blocks: put(x,y,z,id) by cell; y 0 is the layer whose top is the floor. Buried ones are never drawn.
  const cells = new Map(), K = (x,y,z) => x + ',' + y + ',' + z;
  X.put = (x, y, z, b) => { x = Math.round(x); y = Math.round(y); z = Math.round(z); if (b) cells.set(K(x,y,z), [x,y,z,b]); else cells.delete(K(x,y,z)); };
  X.has = (x, y, z) => cells.has(K(x,y,z));
  X.floor = (x, z) => { for (let y=14; y>-12; y--) if (cells.has(K(Math.round(x),y,Math.round(z)))) return y; return -99; };
  // land(R, top): an island; top(x, z, d) gives {h, b} (its height over the floor and top block) or null for no ground
  X.land = (R, top, o2={}) => { const cx = o2.x || 0, cz = o2.z || 0; for (let x=-R;x<=R;x++) for (let z=-R;z<=R;z++){ const d = Math.hypot(x,z), n = hn(x+cx, z+cz, o2.seed || 3); if (d > R - n*1.6) continue; const r = top(x, z, d, n); if (!r) continue;
    const h = Math.round(r.h || 0), low = Math.round(Math.max(1, (1 - d/R)*(o2.deep || 4) + n*1.5)); for (let y=h; y>=Math.min(0,h)-low; y--) X.put(cx+x, (o2.y||0)+y, cz+z, y === h ? r.b || 'end_stone' : y > h-3 ? 'end_stone' : (o2.core || 'void_slate')); } };
  X.blk = (n, x, y, z, q={}) => { const m = blk(q.g || s, n, x, y, z, q); if (q.rx) m.rotation.x = q.rx; if (q.rz) m.rotation.z = q.rz; return m; };
  X.build = () => { const vb = new VB(), full = (x,y,z) => { const c = cells.get(K(x,y,z)); return c && !OPEN.test(c[3]); };
    for (const [x,y,z,b] of cells.values()){ if (full(x+1,y,z) && full(x-1,y,z) && full(x,y+1,z) && full(x,y-1,z) && full(x,y,z+1) && full(x,y,z-1)) continue; vb.add(x, y-.5+.0, z, b); }
    vb.build(s).forEach(m => { m.castShadow = m.receiveShadow = true; }); };
  // a creature, and a player; both cast shadows
  X.mob = (mid, q={}) => { const A = W.actor(q.on || s, mid, q); X.mobs.push(A); A.seq2 = seqOf(A);
    A.hurt = k => { if (A.mats) A.mats.forEach(m => { m.color.setRGB(1, 1-.62*k, 1-.62*k); }); }; return A; };
  X.player = shirt => { const g = person(shirt), P = {g, parts:g.userData.parts}; s.add(g); g.traverse(m => { if (m.isMesh){ m.castShadow = true; } });
    const mat = P.parts.body.material; P.hurt = k => mat.color.setRGB(1, 1-.62*k, 1-.62*k);
    P.at = (x, y, z, yaw) => { g.position.set(x, y, z); if (yaw !== undefined) g.rotation.y = yaw; };
    P.walk = (t, k=1) => { g.userData.walk(t, true); for (const n of ['right_leg','left_leg','right_arm','left_arm']) P.parts[n].rotation.x *= k; };
    P.path = (keys, t) => { const p = kf(keys, t), q = kf(keys, t+.12), b = kf(keys, t-.12), d = q.clone().sub(b); d.y = 0; g.position.copy(p); const sp = d.length()/.24; if (sp > .15) g.rotation.y = Math.atan2(d.x, d.z); P.walk(t, cl(sp/3)); return p; };
    P.look = (p, k=1) => { const d = p.clone().sub(g.position), y = Math.atan2(d.x, d.z) - g.rotation.y; const h = P.parts.head, a = cl(Math.atan2(Math.sin(y), Math.cos(y)), -1.1, 1.1)*k, e = cl(-Math.atan2(d.y - 1.6, Math.hypot(d.x, d.z)), -1, 1)*k; h.rotation.set(e, a, 0, 'YXZ'); if (P.parts.hat) P.parts.hat.rotation.set(e, a, 0, 'YXZ'); };
    P.face = p => { g.rotation.y = Math.atan2(p.x - g.position.x, p.z - g.position.z); };
    P.arm = (x, z=0) => { P.parts.right_arm.rotation.set(-x, 0, -z); };
    P.hold = (n, sc=.045) => { const i = itemModel(n, sc); i.position.set(0, -.62, .22); i.rotation.set(Math.PI/2, Math.PI/2, 0); P.parts.right_arm.add(i); i.traverse(m => { if (m.isMesh) m.castShadow = true; }); return i; };
    return P; };
  // particles: real sprites from the game, pooled; they age through the particle's own frames
  const POOL = [];
  const sprite = () => { let p = POOL.find(q => !q.on); if (!p){ if (POOL.length > 260) return null; const m = new TH.Sprite(new TH.SpriteMaterial({transparent:true, depthWrite:false})); s.add(m); p = {m}; POOL.push(p); } p.on = true; p.m.visible = true; return p; };
  X.emit = (kind, at, q={}) => { const ks = window.BLK.particles[kind] || window.BLK.particles.portal, n = q.n ?? 12, r = q.r ?? .3, v = q.v || [0,.6,0], sp = q.sp ?? .8;
    for (let i=0;i<n;i++){ const p = sprite(); if (!p) return; const a = Math.random()*6.283, u = Math.random()*2-1, c = Math.sqrt(1-u*u), d = V3(c*Math.cos(a), u, c*Math.sin(a));
      if (q.flat) d.set(Math.cos(a), 0, Math.sin(a));
      p.k = ks; p.a = 0; p.life = (q.life ?? .9)*(.7 + Math.random()*.6); p.s = (q.size ?? .3)*(.7 + Math.random()*.6); p.g = q.g ?? 0; p.drag = q.drag ?? 1; p.fade = q.fade ?? true; p.grow = q.grow || 0;
      p.v = V3(...v).addScaledVector(d, sp*(.5 + Math.random()*.5)); p.m.position.copy(at).addScaledVector(d, q.shell ? r : r*Math.random());
      p.m.material.color.set(q.col || '#ffffff'); p.m.material.blending = q.add === false ? TH.NormalBlending : TH.AdditiveBlending; p.m.material.map = btex(ks[0]); p.m.material.opacity = q.op ?? 1; p.op = q.op ?? 1; p.m.material.needsUpdate = true; } };
  // block bits flying off something
  X.bits = (b, at, n=14, q={}) => { for (let i=0;i<n;i++) chips.push(Object.assign(chip(b), {a:0, life:.7 + Math.random()*.5, v:V3((Math.random()-.5)*(q.sp||3), 1 + Math.random()*(q.up||2.4), (Math.random()-.5)*(q.sp||3)), at:at.clone().add(V3((Math.random()-.5)*.6, Math.random()*.3, (Math.random()-.5)*.6))})); };
  const chips = [], free = {}; const chip = b => { const m = (free[b] = free[b] || []).pop() || blk(s, b, 0, 0, 0, {s:.12}); m.visible = true; return {m, b}; };
  const lamps = []; X.lamp = (p, col, i, dist=9) => { const l = new TH.PointLight(col, i, dist, 1.6); l.position.copy(p); s.add(l); return l; };
  const flashes = [0,1].map(() => X.lamp(V3(), '#ffffff', 0, 14)); let fi = 0;
  X.flash = (p, col, i=2.4, d=.5) => { const l = flashes[fi++ % 2]; l.position.copy(p); l.color.set(col); l.userData = {i, d, a:0}; };
  // a ring of light on the ground
  X.ring = (col, op=.8) => { const m = new TH.Mesh(new TH.RingGeometry(.94, 1, 64), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:op, side:TH.DoubleSide, blending:TH.AdditiveBlending, depthWrite:false})); m.rotation.x = -Math.PI/2; m.visible = false; s.add(m); return m; };
  let shk = 0; X.shake = a => { shk = Math.max(shk, a); };
  X.snd = (n, v, r) => play(S, n, v, r);
  o.set(X);
  if (X.noBuild !== true) X.build();
  s.traverse(m => { if (m.isInstancedMesh) m.frustumCulled = false; });
  o.upd(0, X, 0); // places everything, so the camera has something to look at from the first frame
  // ---------- camera ----------
  const FO = V3(); let shot = -1, lastT = -1;
  const cam = t => {
    let i = 0; while (i+1 < o.shots.length && o.shots[i+1][0] <= t) i++;
    const [t0, q] = o.shots[i], t1 = i+1 < o.shots.length ? o.shots[i+1][0] : o.dur, u = q.lin ? cl((t-t0)/(t1-t0)) : ss((t-t0)/(t1-t0)), f = (q.on ? q.on(X, t) : X.focus || V3()).clone(); f.y += q.dy || 0;
    if (i !== shot || t === lastT || Math.abs(t - lastT) > .4) FO.copy(f); else FO.lerp(f, 1 - Math.exp(-Math.max(0, t - lastT)*(q.follow || 6))); shot = i; lastT = t;
    const b = q.b || q.a, az = rad(lerp(q.a[0], b[0], u)), el = rad(lerp(q.a[1], b[1], u)), d = lerp(q.a[2], b[2], u)*(o.zoom || 1), c = Math.cos(el), n = k => Math.sin(t*1.1*k + k*7)*.6 + Math.sin(t*2.3*k + k)*.4;
    const p = V3(FO.x + d*c*Math.sin(az), FO.y + d*Math.sin(el), FO.z + d*c*Math.cos(az)), w = d*.004 + shk*.12;
    p.x += n(1)*w; p.y += n(1.31)*w; if (shk > .01){ p.x += (Math.random()-.5)*shk*.3; p.y += (Math.random()-.5)*shk*.3; }
    return {p, t:FO.clone(), fov:lerp(q.fov || 40, q.fov2 || q.fov || 40, u), roll:rad(q.roll || 0)};
  };
  const caps = o.caps || [], cues = o.cues || [];
  const S = {scene:s, labels:[], cam:{fov:40}, title:o.title, bloom:o.bloom ?? 1, sounds:[...new Set(cues.flatMap(c => [...String(c[1]).matchAll(/snd\('([^']+)'/g)].map(m => m[1])))], X,
    ft:RM ? (o.still || 4) : 0, playing:!RM,
    dark:t => Math.max(1 - t/.6, (t - o.dur + .5)/.5, 0) * (RM ? 0 : 1),
    film:{dur:o.dur, steps:[[0,'']].concat(caps), cam},
    update(T, dt, L, v){
      if (!X.mobs.every(m => m.ready)){ if (!RM) this.ft = 0; return; }
      if (!X.lit){ X.lit = true; if (v) v.dirty = true; X.mobs.forEach(A => A.g.traverse(m => { if (m.isMesh && !m.material.transparent) m.castShadow = m.receiveShadow = true; })); }
      let t = this.ft; if (t > o.dur){ t = this.ft = 0; }
      const back = t < X.t, step = back ? 0 : Math.min(.1, t - X.t);
      if (back){ POOL.forEach(p => { p.on = false; p.m.visible = false; }); chips.splice(0).forEach(c => { c.m.visible = false; free[c.b].push(c.m); }); }
      const t0 = back ? -1 : X.t; X.t = t; o.upd(t, X, step);
      for (const [a, f] of cues) if (a > t0 && a <= t) f(X);
      for (const p of POOL){ if (!p.on) continue; p.a += step; if (p.a >= p.life){ p.on = false; p.m.visible = false; continue; }
        const u = p.a/p.life, mt = p.m.material, k = btex(p.k[Math.min(p.k.length-1, u*p.k.length|0)]); if (mt.map !== k) mt.map = k;
        p.v.y -= p.g*step; p.v.multiplyScalar(Math.exp(-p.drag*step)); p.m.position.addScaledVector(p.v, step); mt.opacity = p.op*(p.fade ? Math.min(1, (1-u)*1.8) : 1); p.m.scale.setScalar(p.s*(1 + p.grow*u)); }
      for (let i=chips.length-1;i>=0;i--){ const c = chips[i]; c.a += step; c.v.y -= 12*step; c.at.addScaledVector(c.v, step); const fy = o.flat === undefined ? .06 : o.flat; if (c.at.y < fy){ c.at.y = fy; c.v.set(0,0,0); } c.m.position.copy(c.at); c.m.rotation.set(c.a*4, c.a*3, 0); if (c.a > c.life){ c.m.visible = false; free[c.b].push(c.m); chips.splice(i,1); } }
      flashes.forEach(l => { const q = l.userData; if (!q.i) return; q.a += step; l.intensity = q.a >= q.d ? 0 : q.i*(1 - q.a/q.d); if (q.a >= q.d) q.i = 0; });
      shk *= Math.exp(-step*5);
    }};
  return S;
}
// seq2([[t0, clip, speed], ...], t): the last entry at or before t plays (at its speed), blended from the one before
const seqOf = A => (sched, t, bl=.22) => { let i = 0; while (i+1 < sched.length && sched[i+1][0] <= t) i++;
  const c = sched[i], p = sched[i-1], lt = Math.max(0, t - c[0]), sp = c[2] || 1; A.cur = c[1]; A.since = lt;
  A.pose(c[1], lt*sp + (c[3] || 0), p && p[1], p ? (c[0]-p[0])*(p[2]||1) + (p[3] || 0) : 0, p ? Math.min(1, lt/bl) : 1); };

// ---------- pieces of set, shared ----------
const SET = {
  // patches, not speckle: a smooth random 0..1 over the wall, so blocks sit in veins as they do in the world
  vein(x, y, sd=8, k=2.6){ const a = x/k, b = y/k, i = Math.floor(a), j = Math.floor(b), u = ss(a-i), v = ss(b-j), h = (p, q) => hn(i+p, j+q, sd); return cl((lerp(lerp(h(0,0),h(1,0),u), lerp(h(0,1),h(1,1),u), v) - .5)*1.75 + .5 + (hn(x*3+y, y*5-x, sd)-.5)*.14); },
  // a cave cut open toward the camera: floor, curved back wall, a lip of roof. o: wall(n, x, y), floor(n) pick blocks
  cave(X, o={}){
    const R = o.R || 12, H = o.H || 9, back = o.back || -6, wall = o.wall || (n => n < .1 ? 'void_slate' : n < .16 ? 'cobbled_void_slate' : 'end_stone'), fl = o.floor || (n => n < .08 ? 'cracked_end_stone_bricks' : 'end_stone');
    const bw = x => Math.round(back + Math.pow(Math.abs(x)/R, 2.4)*9 + (hn(x>>1, 5, 2)-.5)*1.4);
    X.back = bw;
    for (let x=-R;x<=R;x++) for (let z=back-3;z<=8;z++){
      const w = bw(x), n = hn(x, z, 4), up = o.bumpy === false ? 0 : (hn(x>>1, z>>1, 9) > .84 && Math.abs(x) > 3 ? 1 : 0);
      if (z > w){ for (let y=-1;y<=up;y++) X.put(x, y, z, fl(SET.vein(x,z+y*7,4,1.8))); X.put(x,-2,z,'void_slate');
        const roof = H - Math.round(Math.max(0, 3 - (z-w))*1.1) + (hn(x>>1,z>>1,6) > .6 ? 0 : 1); if (z < w + (o.roof ?? 5)) for (let y=roof;y<=H+2;y++) X.put(x, y, z, wall(SET.vein(x+y*3,z,8), x, y)); }
      else for (let y=-1;y<=H+2;y++) if (z > w-3) X.put(x, y, z, wall(SET.vein(x+z*2, y+z, 8), x, y));
    }
  },
  // hanging or standing spikes of stone
  spike(X, x, y, z, n, b='end_stone', up=false){ for (let i=0;i<n;i++) X.put(x, y + (up ? i : -i), z, b); },
};
const trailer = (id, o) => { SC['trailer_' + id] = () => stage(id, o); };
window.TR = Object.assign({trailer, SET, cl, lerp, rad, yaw:(a, b) => Math.atan2(b.x-a.x, b.z-a.z), arc:(a, b, u, h) => a.clone().lerp(b, u).add(V3(0, Math.sin(Math.PI*cl(u))*h, 0))}, W);
}
