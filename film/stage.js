// The short film's stage, forked from book/more/trailers.js: the same sets, casts, particles and cues, with film lighting
// (post.js), a camera that can dolly as well as orbit, a hero who moves like a person, and sound cues logged for the mix.
// scene(id, {dur, look, set(X), upd(t, X, dt), shots, cues})   look: see LOOK
//   shots: [t0, {on, a:[az, el, dist], b, fov, dy}] orbits its subject; [t0, {eye:[p, q], at:[p, q] or on, fov, fov2}] dollies.
//   Any shot: ap (blur outside the focus), foc(X, t) (what is sharp), fi / fo (seconds of fade in / out), hand (shake).
{
const W = window.WK, {TH, C, V3, SC, RM, hn, rng, ss, seg, kf, M, bx, blk, isBlk, VB, atmos, skyBg, person, itemModel, btex} = W;
const rad = TH.MathUtils.degToRad, cl = (x, a=0, b=1) => Math.max(a, Math.min(b, x)), lerp = (a, b, u) => a + (b - a)*u;
const OPEN = /plant|flower|_fan|coral$|breathbloom|carpet|cluster|_bud|rod$|chain|lantern|fronds|vine|sprout|limb|slab|stairs|wall|tendril$|sac$|nest$|cocoon|litter$|puff$|crystal$|torch|ladder|egg|joint|well$|stormglass|star$|glass|heart$|kelp|web|vein|dripstone/;

// ---------- sound: every cue is written down as it fires, for the mix (mix.py) ----------
const LOG = window.FILMLOG = []; const play = (X, n, v=1, r=1) => LOG.push([+X.t.toFixed(3), n, +v.toFixed(3), +r.toFixed(3)]);

// an item of our 3D item pack (film/items.py), drawn from its model's boxes; middle of the 16-pixel cube at the origin, one block wide
const ITEM = {sword:'netherite_sword'}, SIDE = {north:[[1,1,0],[0,1,0],[0,0,0],[1,0,0]], south:[[0,1,1],[1,1,1],[1,0,1],[0,0,1]], west:[[0,1,0],[0,1,1],[0,0,1],[0,0,0]], east:[[1,1,1],[1,1,0],[1,0,0],[1,0,1]], up:[[0,1,0],[1,1,0],[1,1,1],[0,1,1]], down:[[0,0,1],[1,0,1],[1,0,0],[0,0,0]]};
const pack3d = n => (window.ITEMS || {})[ITEM[n] || n.replace(/-/g,'_')];
function item3d(n){ const m = pack3d(n), g = new TH.Group(), by = {};
  for (const e of m.elements){ const r = e.rotation, R = r && new TH.Matrix4().makeRotationAxis(V3(+(r.axis === 'x'), +(r.axis === 'y'), +(r.axis === 'z')), rad(r.angle)), o = r && V3(...r.origin), k = r && r.rescale ? 1/Math.cos(rad(Math.abs(r.angle))) : 1;
    for (const f in e.faces){ const F = e.faces[f], b = by[F.texture.slice(1)] = by[F.texture.slice(1)] || {p:[], u:[], i:[]}, at = b.p.length/3, [u0,v0,u1,v1] = F.uv, U = [[u0,v0],[u1,v0],[u1,v1],[u0,v1]], s = (F.rotation || 0)/90;
      SIDE[f].forEach((c, i) => { const v = V3(...c.map((q, j) => q ? e.to[j] : e.from[j])); if (r){ v.sub(o); if (k !== 1) for (const a of 'xyz') if (a !== r.axis) v[a] *= k; v.applyMatrix4(R).add(o); } b.p.push(v.x/16-.5, v.y/16-.5, v.z/16-.5); const q = U[(i+4-s)%4]; b.u.push(q[0]/16, 1-q[1]/16); }); b.i.push(at, at+2, at+1, at, at+3, at+2); } }
  for (const k in by){ const b = by[k], G = new TH.BufferGeometry(), im = new Image(), tx = new TH.Texture(im); im.onload = () => { tx.needsUpdate = true; }; im.src = m.textures[k]; tx.magFilter = tx.minFilter = TH.NearestFilter; tx.generateMipmaps = false; tx.encoding = TH.sRGBEncoding;
    G.setAttribute('position', new TH.Float32BufferAttribute(b.p, 3)); G.setAttribute('uv', new TH.Float32BufferAttribute(b.u, 2)); G.setIndex(b.i); const N = G.toNonIndexed(); N.computeVertexNormals(); g.add(new TH.Mesh(N, new TH.MeshLambertMaterial({map:tx, alphaTest:.1, side:TH.DoubleSide}))); }
  return g; }
const HAND = {tool:{r:[0,-90,55], t:[0,4,.5], s:.85}, flat:{r:[0,0,0], t:[0,3,1], s:.55}}; // item/handheld and item/generated

// ---------- the stage ----------
function stage(id, o){
  const s = new TH.Scene(), bi = window.BLK.biomes[o.biome] || {}, X = {s, mobs:[], t:0, dt:0};
  const L = X.look = Object.assign({}, LOOK, o.look), c = v => new TH.Color(v);
  s.add(new TH.HemisphereLight(c(L.hemiSky), c(L.hemiGnd), L.hemi));
  const key = new TH.DirectionalLight(c(L.keyCol), L.key), S0 = L.shadow; key.position.set(...L.keyAt); key.castShadow = true;
  Object.assign(key.shadow.camera, {left:-S0, right:S0, top:S0, bottom:-S0, near:1, far:L.far}); key.shadow.mapSize.set(2048,2048); key.shadow.bias = -.0006; key.shadow.normalBias = .035; key.shadow.radius = 2.2; s.add(key, key.target);
  const rim = new TH.DirectionalLight(c(L.rimCol), L.rim); rim.position.set(...L.rimAt); s.add(rim); X.key = key; X.rim = rim;
  if (L.motes) motes(X, L);
  // blocks: put(x,y,z,id) by cell; y 0 is the layer whose top is the floor. Buried ones are never drawn.
  const cells = new Map(), K = (x,y,z) => x + ',' + y + ',' + z;
  X.put = (x, y, z, b) => { x = Math.round(x); y = Math.round(y); z = Math.round(z); if (b) cells.set(K(x,y,z), [x,y,z,b]); else cells.delete(K(x,y,z)); };
  X.cell = (x, y, z) => (cells.get(K(x,y,z)) || [])[3];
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
  X.mob = (mid, q={}) => { const A = W.actor(q.on || s, mid, q); X.mobs.push(A); A.seq2 = seqOf(A); A.fly = flyOf(A); A.laid = laidOf(A); A.serpent = serpentOf(A);
    A.hurt = k => { if (A.mats) A.mats.forEach(m => { m.color.setRGB(1, 1-.62*k, 1-.62*k); }); }; return A; };
  X.player = shirt => { const g = person(shirt), P = {g, parts:g.userData.parts}; s.add(g); g.traverse(m => { if (m.isMesh){ m.castShadow = true; } });
    const mat = P.parts.body.material; P.hurt = k => mat.color.setRGB(1, 1-.62*k, 1-.62*k);
    P.at = (x, y, z, yaw) => { g.position.set(x, y, z); if (yaw !== undefined) g.rotation.y = yaw; };
    P.walk = (t, k=1) => { g.userData.walk(t, true); for (const n of ['right_leg','left_leg','right_arm','left_arm']) P.parts[n].rotation.x *= k; };
    P.path = (keys, t) => { const p = kf(keys, t), q = kf(keys, t+.12), b = kf(keys, t-.12), d = q.clone().sub(b); d.y = 0; g.position.copy(p); const sp = d.length()/.24; if (sp > .15) g.rotation.y = Math.atan2(d.x, d.z); P.walk(t, cl(sp/3)); return p; };
    P.look = (p, k=1) => { const d = p.clone().sub(g.position), y = Math.atan2(d.x, d.z) - g.rotation.y; const h = P.parts.head, a = cl(Math.atan2(Math.sin(y), Math.cos(y)), -1.1, 1.1)*k, e = cl(-Math.atan2(d.y - 1.6, Math.hypot(d.x, d.z)), -1, 1)*k; h.rotation.set(e, a, 0, 'YXZ'); if (P.parts.hat) P.parts.hat.rotation.set(e, a, 0, 'YXZ'); };
    P.face = p => { g.rotation.y = Math.atan2(p.x - g.position.x, p.z - g.position.z); };
    P.arm = (x, z=0) => { P.parts.right_arm.rotation.set(-x, 0, -z); };
    // an item in the right hand, just where the game puts it: the 3D item pack's model with its own thirdperson_righthand display
    // when it has one (else the flat icon and q.model, tools by default), then ItemInHandLayer's turn into the hand
    P.hold = (n, q) => { const T = pack3d(n), h = T && T.display.thirdperson_righthand, d = h ? {r:h.rotation, t:h.translation, s:h.scale[0]} : (q && q.model) || HAND.tool, i = T ? new TH.Group().add(item3d(n)) : itemModel(n, d.s/16), e = new TH.Euler(...d.r.map(rad), 'XYZ'), M = new TH.Matrix4().makeRotationX(Math.PI).multiply(new TH.Matrix4().makeRotationX(-Math.PI/2)).multiply(new TH.Matrix4().makeRotationY(Math.PI)).multiply(new TH.Matrix4().makeTranslation(1/16 + d.t[0]/16, .125 + d.t[1]/16, -.625 + d.t[2]/16)).multiply(new TH.Matrix4().makeRotationFromEuler(e));
      M.decompose(i.position, i.quaternion, V3()); if (T) i.scale.setScalar(d.s); P.parts.right_arm.add(i); i.traverse(m => { if (m.isMesh) m.castShadow = true; }); return i; };
    return P; };
  // particles: real sprites from the game, pooled; they age through the particle's own frames
  const POOL = [];
  const sprite = () => { let p = POOL.find(q => !q.on); if (!p){ if (POOL.length > 420) return null; const m = new TH.Sprite(new TH.SpriteMaterial({transparent:true, depthWrite:false})); s.add(m); p = {m}; POOL.push(p); } p.on = true; p.m.visible = true; return p; };
  X.emit = (kind, at, q={}) => { const ks = window.BLK.particles[kind] || window.BLK.particles.portal, n = q.n ?? 12, r = q.r ?? .3, v = q.v || [0,.6,0], sp = q.sp ?? .8;
    for (let i=0;i<n;i++){ const p = sprite(); if (!p) return; const a = Math.random()*6.283, u = Math.random()*2-1, c = Math.sqrt(1-u*u), d = V3(c*Math.cos(a), u, c*Math.sin(a));
      if (q.flat) d.set(Math.cos(a), 0, Math.sin(a));
      p.k = ks; p.a = 0; p.life = (q.life ?? .9)*(.7 + Math.random()*.6); p.s = (q.size ?? .3)*(.7 + Math.random()*.6); p.g = q.g ?? 0; p.drag = q.drag ?? 1; p.fade = q.fade ?? true; p.grow = q.grow || 0;
      p.v = V3(...v).addScaledVector(d, sp*(.5 + Math.random()*.5)); p.m.position.copy(at).addScaledVector(d, q.shell ? r : r*Math.random());
      p.m.material.color.set(q.col || '#ffffff'); p.m.material.blending = q.add === false ? TH.NormalBlending : TH.AdditiveBlending; p.m.material.map = btex(ks[0]); p.m.material.opacity = q.op ?? 1; p.op = q.op ?? 1; p.m.material.color.multiplyScalar(q.hot ?? (q.add === false ? 1 : 1.7)); p.m.material.needsUpdate = true; } };
  // block bits flying off something
  X.bits = (b, at, n=14, q={}) => { for (let i=0;i<n;i++) chips.push(Object.assign(chip(b), {a:0, life:.7 + Math.random()*.5, v:V3((Math.random()-.5)*(q.sp||3), 1 + Math.random()*(q.up||2.4), (Math.random()-.5)*(q.sp||3)), at:at.clone().add(V3((Math.random()-.5)*.6, Math.random()*.3, (Math.random()-.5)*.6))})); };
  const chips = [], free = {}; const chip = b => { const m = (free[b] = free[b] || []).pop() || blk(s, b, 0, 0, 0, {s:.12}); m.visible = true; return {m, b}; };
  const lamps = []; X.lamp = (p, col, i, dist=9) => { const l = new TH.PointLight(col, i*LAMP, dist, 1.6); l.position.copy(p); s.add(l); return l; };
  const flashes = [0,1].map(() => X.lamp(V3(), '#ffffff', 0, 14)); let fi = 0;
  X.flash = (p, col, i=2.4, d=.5) => { const l = flashes[fi++ % 2]; l.position.copy(p); l.color.set(col); l.userData = {i:i*LAMP, d, a:0}; };
  // a ring of light on the ground
  X.ring = (col, op=.8) => { const m = new TH.Mesh(new TH.RingGeometry(.94, 1, 64), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:op, side:TH.DoubleSide, blending:TH.AdditiveBlending, depthWrite:false})); m.rotation.x = -Math.PI/2; m.visible = false; s.add(m); return m; };
  X.beam = (col, w=.08) => { const m = W.beamMesh(s, col, w); m.visible = false; m.set = (a, b, op=.85) => { m.visible = op > .01; m.material.opacity = op; W.beamBetween(m, a, b); }; return m; };
  X.orb = (col, r=.25) => { const m = new TH.Mesh(new TH.SphereGeometry(r, 14, 10), new TH.MeshBasicMaterial({color:col})); m.visible = false; s.add(m); return m; };
  // steady streams, by the second rather than the frame: pour(key, rate, n => X.emit(...)) from upd
  const acc = {}; X.pour = (k, rate, f) => { acc[k] = (acc[k] || 0) + rate*X.dt; const n = acc[k]|0; if (n > 0){ acc[k] -= n; f(Math.min(n, 12)); } };
  // breath: a cone of the game's dragon breath from a mouth along dir
  X.breath = (k, at, dir, q={}) => X.pour(k, q.rate || 70, n => X.emit('dragon_breath', at, {n, r:.15, v:dir.clone().multiplyScalar(q.speed || 12).toArray(), sp:q.wide || 2, drag:q.drag ?? .6, g:q.g ?? 0, life:q.life || 1.1, size:q.size || .8, grow:1.4, col:q.col || '#4fc6d6', op:.42}));
  let shk = 0; X.shake = a => { shk = Math.max(shk, a); };
  X.snd = (n, v, r) => play(X, n, v, r);
  o.set(X);
  if (X.noBuild !== true) X.build();
  s.traverse(m => { if (m.isInstancedMesh) m.frustumCulled = false; });
  o.upd(0, X, 0); // places everything, so the camera has something to look at from the first frame
  // ---------- camera ----------
  const FO = V3(); let shot = -1, lastT = -1; const nz = (t, k) => Math.sin(t*1.1*k + k*7)*.6 + Math.sin(t*2.3*k + k)*.4, vec = (v, t) => typeof v === 'function' ? v(X, t).clone() : V3(...v);
  const camera = t => {
    let i = 0; while (i+1 < o.shots.length && o.shots[i+1][0] <= t) i++;
    const [t0, q] = o.shots[i], t1 = i+1 < o.shots.length ? o.shots[i+1][0] : o.dur, r = cl((t-t0)/(t1-t0)), u = q.lin ? r : q.ease ? ss(r) : lerp(r, ss(r), .55), cut = i !== shot || t === lastT || Math.abs(t - lastT) > .4; let p, look; shot = i;
    if (q.eye){ p = vec(q.eye[0], t).lerp(vec(q.eye[1] || q.eye[0], t), u); look = q.at ? vec(q.at[0], t).lerp(vec(q.at[1] || q.at[0], t), u) : vec(q.on, t); look.y += q.at ? 0 : q.dy || 0; if (cut || q.at && !q.follow) FO.copy(look); else FO.lerp(look, 1 - Math.exp(-(t - lastT)*(q.follow || 6))); if (!q.at || q.follow) look = FO.clone(); }
    else { const f = vec(q.on, t); f.y += q.dy || 0; if (cut) FO.copy(f); else FO.lerp(f, 1 - Math.exp(-(t - lastT)*(q.follow || 6)));
      const b = q.b || q.a, az = rad(lerp(q.a[0], b[0], u)), el = rad(lerp(q.a[1], b[1], u)), d = lerp(q.a[2], b[2], u), c = Math.cos(el); look = FO.clone(); p = V3(FO.x + d*c*Math.sin(az), FO.y + d*Math.sin(el), FO.z + d*c*Math.cos(az)); }
    X.camWet = !!(X.L && X.L.some && X.L.some(l => l.inside && l.inside(p))); lastT = t; const D = p.distanceTo(look), w = Math.min(D, 14)*.0045*(q.hand ?? 1) + shk*.07; p.x += nz(t,1)*w; p.y += nz(t,1.31)*w; p.z += nz(t,.83)*w*.6; if (shk > .01){ const k = shk*.16; p.x += nz(t*9,1.7)*k; p.y += nz(t*9,2.1)*k; }
    if (!q.under && o.cave !== true){ const fy = X.floor(p.x, p.z); if (p.y > fy - 6 && p.y < fy + .3) p.y = fy + .3; }
    const f = q.foc ? vec(q.foc, t) : look; let dark = 0; if (q.fi) dark = Math.max(dark, 1 - (t-t0)/q.fi); if (q.fo) dark = Math.max(dark, 1 - (t1-t)/q.fo);
    return {p, look, focus:Math.max(.3, q.fd || p.distanceTo(f)), fov:lerp(q.fov || 40, q.fov2 || q.fov || 40, u), roll:rad(lerp(q.roll || 0, q.roll2 ?? q.roll ?? 0, u)), dark:cl(ss(dark)), ap:q.ap, ex:q.ex, q};
  };
  const cues = (o.cues || []).slice().sort((a, b) => a[0] - b[0]);
  return {scene:s, X, o, camera, shots:o.shots, dur:o.dur, ready:() => X.mobs.every(m => m.ready),
    step(t){
      if (!X.lit){ X.lit = true; dress(s, X); }
      const back = t < X.t, step = back ? 0 : t - X.t, t0 = X.t === 0 && !X.ran ? -1 : X.t; X.ran = true; X.t = t; X.dt = step; o.upd(t, X, step); (X.ticks || []).forEach(f => f(t, step));
      (X.crystals || []).forEach(c => c.tick(t)); for (const [a, f] of cues) if (a > t0 && a <= t) f(X);
      for (const p of POOL){ if (!p.on) continue; p.a += step; if (p.a >= p.life){ p.on = false; p.m.visible = false; continue; }
        const u = p.a/p.life, mt = p.m.material, k = btex(p.k[Math.min(p.k.length-1, u*p.k.length|0)]); if (mt.map !== k) mt.map = k;
        p.v.y -= p.g*step; p.v.multiplyScalar(Math.exp(-p.drag*step)); p.m.position.addScaledVector(p.v, step); mt.opacity = p.op*(p.fade ? Math.min(1, (1-u)*1.8) : 1)*Math.min(1, p.a*12+.2); p.m.scale.setScalar(p.s*(1 + p.grow*u)); }
      for (let i=chips.length-1;i>=0;i--){ const c = chips[i]; c.a += step; c.v.y -= 12*step; c.at.addScaledVector(c.v, step); const fy = o.flat === undefined ? .06 : o.flat; if (c.at.y < fy && !o.air){ c.at.y = fy; c.v.set(0,0,0); } c.m.position.copy(c.at); if (c.v.lengthSq()) c.m.rotation.set(c.a*4, c.a*3, 0); if (c.a > c.life){ c.m.visible = false; free[c.b].push(c.m); chips.splice(i,1); } }
      flashes.forEach(l => { const q = l.userData; if (!q.i) return; q.a += step; l.intensity = q.a >= q.d ? 0 : q.i*Math.pow(1 - q.a/q.d, 1.6); if (q.a >= q.d) q.i = 0; });
      shk *= Math.exp(-step*4.2);
    }};
}
// materials once everything has loaded: glowing things really glow, blocks blend far off, everything solid casts and takes shadow
function dress(s, X){ const seen = new Set(); s.traverse(m => { if (m.isInstancedMesh) m.frustumCulled = false; if (!m.isMesh) return; const mt = m.material; if (!mt.transparent && !m.isSprite){ m.castShadow = m.castShadow !== null; m.receiveShadow = m.receiveShadow !== null; } if (seen.has(mt)) return; seen.add(mt); if (mt.map && mt.map.image && mt.map.image.width === mt.map.image.height && mt.map.image.width <= 64 && m.isInstancedMesh){ mt.map.minFilter = TH.LinearMipmapLinearFilter; mt.map.generateMipmaps = true; mt.map.anisotropy = 4; mt.map.needsUpdate = true; }
    if (mt.emissiveMap && mt.emissiveIntensity > 0 && mt.emissiveIntensity < 1) mt.emissiveIntensity *= X.look.glowK; if (mt.isMeshBasicMaterial && !mt.map && mt.blending === TH.AdditiveBlending) mt.color.multiplyScalar(2.2); }); }
// dust in the light: small soft sprites that drift
function motes(X, L){ const n = L.motes, R = L.moteR, g = new TH.BufferGeometry(), p = new Float32Array(n*3), r = rng(5), sd = []; for (let i=0;i<n;i++){ p[i*3] = (r()-.5)*2*R; p[i*3+1] = r()*L.moteH - 1; p[i*3+2] = (r()-.5)*2*R; sd.push(r()); } g.setAttribute('position', new TH.BufferAttribute(p, 3)); const cv = document.createElement('canvas'); cv.width = cv.height = 32; const x = cv.getContext('2d'), gr = x.createRadialGradient(16,16,0,16,16,16); gr.addColorStop(0,'#fff'); gr.addColorStop(.35,'rgba(255,255,255,.7)'); gr.addColorStop(1,'rgba(255,255,255,0)'); x.fillStyle = gr; x.fillRect(0,0,32,32);
  const m = new TH.Points(g, new TH.PointsMaterial({map:new TH.CanvasTexture(cv), color:new TH.Color(L.moteCol).multiplyScalar(L.moteK), size:L.moteSize, sizeAttenuation:true, transparent:true, opacity:.8, depthWrite:false, blending:TH.AdditiveBlending})); m.frustumCulled = false; X.s.add(m);
  (X.ticks = X.ticks || []).push((t, dt) => { for (let i=0;i<n;i++){ p[i*3] += Math.sin(t*.5+i)*dt*.12 + dt*L.moteV; p[i*3+1] += (.05+sd[i]*.16)*dt; p[i*3+2] += Math.cos(t*.4+i*2)*dt*.12; if (p[i*3+1] > L.moteH-1) p[i*3+1] = -1; if (p[i*3] > R) p[i*3] = -R; } g.attributes.position.needsUpdate = true; }); }
for (const k of ['threshold_frame','end_portal_frame','end_stone_bricks']) if (window.BLK.blocks[k]) window.BLK.blocks[k].glow = 0; // lit by the scene, not by themselves
const LAMP = 9; // the trailers' lamp levels, in the film's linear light
const LOOK = {top:'#071320', hor:'#2f7d92', low:'#04080d', glow:'#6fd8e6', hemi:.55, hemiSky:'#9fd4ea', hemiGnd:'#5a4a7a', key:3.1, keyCol:'#fff0d2', keyAt:[16,26,-14], rim:1.1, rimCol:'#8a78ff', rimAt:[-10,6,-14], shadow:22, far:90,
  fog:[14,90], shaft:'#9fe4ee', shLen:40, stars:1, neb:1, bloom:.14, ex:1, glowK:9, motes:160, moteR:16, moteH:12, moteCol:'#cfeef2', moteK:1.4, moteSize:.05, moteV:.1};
// seq2([[t0, clip, speed], ...], t): the last entry at or before t plays (at its speed), blended from the one before
const seqOf = A => (sched, t, bl=.22) => { let i = 0; while (i+1 < sched.length && sched[i+1][0] <= t) i++;
  const c = sched[i], p = sched[i-1], lt = Math.max(0, t - c[0]), sp = c[2] || 1; A.cur = c[1]; A.since = lt;
  A.pose(c[1], lt*sp + (c[3] || 0), p && p[1], p ? (c[0]-p[0])*(p[2]||1) + (p[3] || 0) : 0, p ? Math.min(1, lt/bl) : 1); };

// ---------- pieces of set, shared ----------
const SET = {
  // the great chain: long square links from a to b; mesh.pose(i => [pos, quaternion]) moves them once it breaks
  chain(X, a, b, s=1, sag=0, col='#3a4152'){ const L = 3.1*s, n = Math.max(2, Math.round(a.distanceTo(b)/L)), t = .42*s, parts = [[-.75*s,0,0,t,3.9*s,t],[.75*s,0,0,t,3.9*s,t],[0,1.75*s,0,1.5*s,t,t],[0,-1.75*s,0,1.5*s,t,t]], m = new TH.InstancedMesh(new TH.BoxGeometry(1,1,1), new TH.MeshLambertMaterial({color:col, roughness:.55}), n*4); m.castShadow = m.receiveShadow = true; m.frustumCulled = false; X.s.add(m);
    const P = u => a.clone().lerp(b, u).add(V3(0, -sag*4*u*(1-u), 0)), M = new TH.Matrix4(), N = new TH.Matrix4(), S = V3(); m.n = n; m.at = i => P((i+.5)/n);
    m.rest = Array.from({length:n}, (_, i) => { const u = (i+.5)/n, d = P(Math.min(1,u+.01)).sub(P(Math.max(0,u-.01))).normalize(); return [P(u), new TH.Quaternion().setFromUnitVectors(V3(0,1,0), d).multiply(new TH.Quaternion().setFromAxisAngle(V3(0,1,0), i%2*Math.PI/2))]; });
    m.pose = f => { for (let i=0;i<n;i++){ const [p, q] = f(i, m.rest[i]); M.compose(p, q, V3(1,1,1)); parts.forEach((c, k) => { N.makeScale(c[3], c[4], c[5]).setPosition(c[0], c[1], c[2]); m.setMatrixAt(i*4+k, N.premultiply(M)); }); } m.instanceMatrix.needsUpdate = true; }; m.pose((i, r) => r); return m; },
  // the Eyrie seen from far away: its island, five towers with their lit crystals, and the chain that holds it
  eyrieFar(X, x, y, z, R=24, chain=true){ X.land(R, (a, b, d, n) => { const v = SET.vein(a+99, b, 37, 6); return {h:(1-d/R)*R*.16 + v*R*.16, b:'end_stone'}; }, {x, y, z, seed:37, deep:R*.95}); const top = (p, q) => { for (let k=y+40;k>y-24;k--) if (X.has(p,k,q)) return k; return y; };
    for (const [a, b, h] of [[-8,2,34],[10,-4,40],[4,12,28],[-12,-10,30],[16,8,24]]){ const py = top(x+a, z+b); for (let k=0;k<h;k++) for (let i=-2;i<=2;i++) for (let j=-2;j<=2;j++) if (Math.hypot(i,j) < 2.5) X.put(x+a+i, py+k, z+b+j, 'obsidian'); const l = new TH.Mesh(new TH.SphereGeometry(1.1,10,8), new TH.MeshBasicMaterial({color:new TH.Color('#ff9af0').multiplyScalar(5)})); l.position.set(x+a, py+h+1.4, z+b); X.s.add(l); }
    if (chain) return [[-70,-46,26],[64,-52,38]].map(([a, b, c]) => SET.chain(X, V3(x, y-R*.7, z), V3(x+a, y+b, z+c), 1.3, 5)); },
  // open ground: a flat-topped island in the biome's own blocks. o.top(n) picks the ground, o.hill the height of its swells
  isle(X, R, o={}){ X.land(R, (x, z, d, n) => { const v = SET.vein(x+(o.sx||0), z, o.seed || 5, 5); return {h: d < (o.flat ?? 6) ? 0 : Math.max(0, (v-.45)*(o.hill ?? 3)) * cl((d-(o.flat ?? 6))/4) - (d > R*.86 ? 1 : 0), b: (o.top || (() => 'end_stone'))(SET.vein(x, z, 21, 2), n)}; }, o); },
  // islands far off in the haze
  far(X, list){ list.forEach(([x,y,z,R], i) => X.land(R, (a, b, d, n) => ({h: (1-d/R)*R*.35 + n, b: 'end_stone'}), {x, y, z, seed:30+i, deep:R*.9})); },
  // scatter small plants on open ground: [[id, n], ...] within R, clear of o.clear
  strew(X, list, R, o={}){ let i = o.seed || 1; for (const [b, n] of list) for (let k=0, tries=0; k<n && tries<n*8; tries++){ i++; const a = hn(i,3,1)*6.283, d = Math.sqrt(hn(i,5,2))*R, x = Math.round(Math.cos(a)*d), z = Math.round(Math.sin(a)*d); if (o.clear && o.clear(x, z)) continue; const y = X.floor(x, z); if (y < -3 || y > 4 || OPEN.test(cellAt(X, x, y, z))) continue; X.put(x, y+1, z, b); k++; } },
  // a Parasol tree as ParasolTree.java grows it: a Pith trunk, thin limbs stepping up and out, flat tiers of Chorus Fronds, Driftvine at the rims
  parasol(X, x, z, h, o={}){ const r = rng(o.seed || (x*31+z*17+h)), y0 = X.floor(x, z), great = h > 14, crown = (cx, cy, cz, R) => { for (let a=-R-1;a<=R+1;a++) for (let b=-R-1;b<=R+1;b++){ const d = Math.hypot(a,b), g = Math.atan2(b,a), e = R + .45*Math.sin(g*3+cx) + .35*Math.sin(g*5+cz); if (d > e) continue; if (!X.has(cx+a,cy,cz+b)) X.put(cx+a, cy, cz+b, 'chorus_fronds'); if (d <= e-1.9) X.put(cx+a, cy+1, cz+b, 'chorus_fronds'); if (d > e-1.15 && r() < .55){ X.put(cx+a, cy-1, cz+b, 'chorus_fronds'); if (r() < .3){ const n = 1+(r()*3|0); for (let k=0;k<n;k++) X.put(cx+a, cy-2-k, cz+b, k === n-1 ? 'driftvine' : 'driftvine_plant'); } } } };
    const a0 = r()*6.283; let cx = x, cz = z; for (let i=1;i<=h;i++){ if (!great){ const t = Math.sin(Math.min(i*2.6/h, 1.57))*(o.lean ?? 3); const nx = x+Math.round(Math.cos(a0)*t), nz = z+Math.round(Math.sin(a0)*t); if (nx !== cx || nz !== cz) X.put(nx, y0+i-1, nz, 'chorus_pith'); cx = nx; cz = nz; } X.put(cx, y0+i, cz, 'chorus_pith'); if (great && i <= 4) for (const [p,q] of [[1,0],[-1,0],[0,1],[0,-1]]) X.put(x+p, y0+i, z+q, i === 2 && p === 1 ? 'budding_amethyst' : 'chorus_pith'); }
    for (const [p,q] of [[1,0],[0,-1],[-1,0]]) X.put(x+p*(great?2:1), y0+1, z+q*(great?2:1), 'chorus_pith');
    const n = o.limbs || 3; for (let i=0;i<n;i++){ const a = a0+3.6+i*6.283/n, L = (o.reach || 4)+(r()*2|0), y = y0+h-(i%2 ? 3 : 1); let q = [cx,y,cz]; for (let k=1;k<=L;k++){ const w = [cx+Math.round(Math.cos(a)*k), y+Math.round(.8*k), cz+Math.round(Math.sin(a)*k)]; while (q.join() !== w.join()){ const j = q[0] !== w[0] ? 0 : q[2] !== w[2] ? 2 : 1; q = q.slice(); q[j] += Math.sign(w[j]-q[j]); X.put(q[0], q[1], q[2], 'pith_limb'); } } crown(q[0], q[1]+1, q[2], (o.crown || 3)+(r()*2|0)); }
    if (great) crown(cx, y0+h, cz, (o.crown || 3)+1); return V3(cx, y0+h, cz); },
  // chorus as it grows wild
  chorus(X, x, z, s=1, o={}){ return W.chorusPlant(X.s, x, (o.y ?? X.floor(x, z)), z, s, o.type); },
  // a pool of void tears set in the ground; returns its middle
  pool(X, x, z, R, col='#5a3f8a'){ const y = X.floor(x, z); for (let a=-R-1;a<=R+1;a++) for (let b=-R-1;b<=R+1;b++) if (Math.hypot(a,b) <= R + hn(a+x,b+z,3)*.6 - .2){ X.put(x+a, y, z+b, null); X.put(x+a, y-1, z+b, 'void_slate'); X.put(x+a, y-2, z+b, 'end_stone');
      const t = btex('v:water_still', true), m = new TH.Mesh(new TH.PlaneGeometry(1,1), new TH.MeshLambertMaterial({map:t, color:col, emissive:new TH.Color(col), emissiveMap:t, emissiveIntensity:.7, transparent:true, opacity:.9})); m.rotation.x = -Math.PI/2; m.position.set(x+a, y-.12, z+b); m.receiveShadow = true; X.s.add(m); } return V3(x, y-.12, z); },
  // an obsidian tower of the dragon's ring, with its End Crystal (the vanilla model); returns the crystal
  tower(X, x, z, h, w=2){ const y = X.floor(x, z); for (let k=0;k<=h;k++) for (let a=-w;a<=w;a++) for (let b=-w;b<=w;b++){ if (Math.hypot(a,b) > w+.3 + (k < 3 ? .6 : 0)) continue; const v = SET.vein(a*3+x+b*2, k, 9); X.put(x+a, y+k, z+b, k < 3 && Math.hypot(a,b) > w-.5 ? 'blackstone' : v > .93 ? 'crying_obsidian' : 'obsidian'); } X.put(x, y+h, z, 'bedrock'); return SET.crystal(X, V3(x, y+h, z)); },
  crystal(X, at, sc=1){ const tx = new TH.TextureLoader().load('creatures/end-crystal.png'); tx.magFilter = tx.minFilter = TH.NearestFilter; const box = (sz, u, v, op) => { const g = new TH.BoxGeometry(...sz.map(q => q/16)), a = g.attributes.uv, [w,h,d] = sz, F = [[0,d,d,h],[d+w,d,d,h],[d,0,w,d],[d+w,0,w,d],[d,d,w,h],[d+w+d,d,w,h]]; F.forEach(([x,y,p,q], n) => { const L = (u+x)/64, T = 1-(v+y)/32, Rr = (u+x+p)/64, B = 1-(v+y+q)/32; a.setXY(n*4,L,T); a.setXY(n*4+1,Rr,T); a.setXY(n*4+2,L,B); a.setXY(n*4+3,Rr,B); }); return new TH.Mesh(g, op ? new TH.MeshBasicMaterial({map:tx, transparent:true, alphaTest:.05, side:TH.DoubleSide}) : new TH.MeshBasicMaterial({map:tx})); };
    const g = new TH.Group(), base = box([12,4,12],0,16), a = box([8,8,8],0,0,1), b = box([8,8,8],0,0,1), c = box([8,8,8],32,0); g.scale.setScalar(2*sc); g.position.copy(at); base.position.y = .125; c.scale.setScalar(.77); b.scale.setScalar(.875); a.add(b); b.add(c); g.add(base, a); X.s.add(g); X.crystals = (X.crystals || []).concat(g);
    g.heart = at.clone().add(V3(0, 1.7*sc, 0)); g.tick = t => { const y = Math.sin(t*4)/2+.5; a.position.y = .62+(y*y+y)*.1; const q = new TH.Quaternion().setFromAxisAngle(V3(.7071,0,.7071), 1.0472), e = new TH.Quaternion().setFromAxisAngle(V3(0,1,0), t*3); a.quaternion.copy(e).multiply(q); b.quaternion.copy(q).multiply(e); c.quaternion.copy(q).multiply(e); }; g.tick(0); return g; },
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
// ---------- flight: a smooth line through [t, x, y, z] keys at a steady pace ----------
const line = (K, t) => { const n = K.length; if (t <= K[0][0]) return V3(K[0][1],K[0][2],K[0][3]); if (t >= K[n-1][0]) return V3(K[n-1][1],K[n-1][2],K[n-1][3]);
  let i = 0; while (K[i+1][0] < t) i++; const a = K[i], b = K[i+1], h = b[0]-a[0], u = (t-a[0])/h, p = K[i-1] || a, q = K[i+2] || b, out = [0,0,0];
  for (let j=1;j<4;j++){ const m0 = b[0] === p[0] ? 0 : (b[j]-p[j])/(b[0]-p[0])*h, m1 = q[0] === a[0] ? 0 : (q[j]-a[j])/(q[0]-a[0])*h, u2 = u*u, u3 = u2*u; out[j-1] = (2*u3-3*u2+1)*a[j] + (u3-2*u2+u)*m0 + (3*u2-2*u3)*b[j] + (u3-u2)*m1; }
  return V3(...out); };
// fly(keys, t, {bank, pitch, mid, yaw}): faces along the line, leans into its turns, noses up and down; mid = the height it turns about
const flyOf = A => (K, t, q={}) => { const p = line(K, t), v = line(K, t+.12).sub(line(K, t-.12)), v2 = line(K, t+.5).sub(line(K, t+.3)), hz = Math.hypot(v.x, v.z), sp = v.length()/.24, k = cl(sp/(q.min || 2));
  if (hz > .02) A.fy = Math.atan2(v.x, v.z); const y2 = Math.hypot(v2.x, v2.z) > .02 ? Math.atan2(v2.x, v2.z) : A.fy || 0, dy = Math.atan2(Math.sin(y2 - A.fy), Math.cos(y2 - A.fy));
  const mid = q.mid || 0; A.inner.position.y = -mid; A.g.position.copy(p).y += mid; A.g.rotation.set(-Math.atan2(v.y, Math.max(hz, .001))*(q.pitch ?? .8)*k, q.yaw ?? (A.fy || 0), -cl(dy*(q.bank ?? 1.2), -.75, .75)*k, 'YXZ'); A.v = v.divideScalar(.24); return p; };

// laid(name, under, over, from): makes a clip of one laid over another, as the game does (climb, spit and shake move only part
// of a body); the top one starts `from` seconds in
const laidOf = A => (name, under, over, from=0) => { const a = A.an[under], b = A.an[over]; if (!a || !b || A.an[name]) return;
  const late = ch => Object.fromEntries(Object.entries(ch).map(([c, k]) => [c, k.map(q => [q[0]+from, ...q.slice(1)])])); A.an[name] = {...a, n:name, bones:a.bones.concat(b.bones.map(q => ({...q, ch:late(q.ch)})))}; };
// serpent(K, t, {s, sway, ...fly's own}): a Wyrm's spine, bent along the way its head came, with a swimmer's wave over it, as
// anim/motion/SerpentMotion does it. Call it after fly and seq2, with fly's line and options; s = the size it was made at
const serpentOf = A => (K, t, q={}) => { if (!A.ready) return; const B = A.M.bones, link = .3125*(q.s || 1), wave = 4.5*(q.s || 1), wr = a => Math.atan2(Math.sin(a), Math.cos(a)), soft = a => { const m = rad(21); return m*Math.tanh(a/m); };
  const way = e => { const v = line(K, e+.12).sub(line(K, e-.12)), v2 = line(K, e+.5).sub(line(K, e+.3)), hz = Math.hypot(v.x, v.z), y = hz > .02 ? Math.atan2(v.x, v.z) : null, k = cl(v.length()/.24/(q.min || 2)); return {y, p:Math.atan2(v.y, Math.max(hz, .001))*(q.pitch ?? .8)*k, r:y === null || Math.hypot(v2.x, v2.z) < .02 ? 0 : cl(wr(Math.atan2(v2.x, v2.z) - y)*(q.bank ?? 1.2), -.75, .75)*k}; };
  let e = t, gone = 0, step = 1, at = line(K, t), cur = way(t); if (cur.y === null) cur.y = A.fy || 0; let last = cur, s0 = 0, v0 = 0; const D = 1/30, sway = rad(28)*(q.sway ?? .8);
  for (let i=0;i<15;i++){ const back = (i+.5)*link, u = i/14;
    for (let n=0; gone < back && n < 60; n++){ e -= D; const p = line(K, e); gone += step = Math.max(p.distanceTo(at), .012); at = p; }
    const w = way(e + D*cl((gone - back)/step)); if (w.y === null) w.y = last.y; const grow = .25 + .95*Math.sqrt(u), s = sway*grow*Math.sin(2*Math.PI*(t*(q.beat || 1.1) - back/wave)), v = rad(9)*grow*Math.sin(2*Math.PI*(t*.6 - back/(wave*1.25))), b = B[i < 14 ? 'body_'+(i+1) : 'tail_tip'];
    if (b){ b.rotation.y += soft(wr(w.y - last.y) - (s - s0)); b.rotation.x += soft(w.p - last.p + v - v0); b.rotation.z += cl(w.r - last.r, -.7, .7); } last = w; s0 = s; v0 = v;
    for (const [n, d] of [['fin_left_', 1], ['fin_right_', -1]]) if (B[n+(i+1)]) B[n+(i+1)].rotation.z += d*rad(18)*(.6+.4*Math.sin(Math.PI*u))*Math.sin(2*Math.PI*(t*1.3 - i*.16)); } };

const SCENES = {}, scene = (id, o) => { SCENES[id] = () => stage(id, o); };
// the Void Well as it stands in the Wastes (from the trailers)
const well = (X, x=0, z=0) => { for (let a=-3;a<=3;a++) for (let b=-3;b<=3;b++){ const d = Math.hypot(a,b); if (d < 3.5) X.put(x+a, 0, z+b, hn(a,b,4) > .7 ? 'cracked_end_stone_bricks' : hn(a,b,5) > .8 ? 'worn_end_stone' : 'end_stone_bricks'); if (d > 1.1 && d < 1.9) X.put(x+a, 1, z+b, hn(a,b,8) > .6 ? 'mossy_end_stone_bricks' : 'end_stone_bricks'); }
  X.put(x, 1, z, 'well_heart'); for (const [a,b,h] of [[-3,-3,4],[3,-3,3],[-3,3,2],[3,3,1]]) for (let k=1;k<=h;k++) X.put(x+a, k, z+b, k === h && h > 2 ? 'chiseled_end_stone_bricks' : 'purpur_pillar'); X.wl = X.lamp(V3(x,3,z), '#c79aff', .25, 9); };
const face = (A, p) => { A.g.rotation.y = Math.atan2(p.x-A.g.position.x, p.z-A.g.position.z); };
const cellAt = (X, x, y, z) => X.cell(x, y, z) || '';
window.TR = Object.assign({scene, SCENES, SET, LOOK, well, face, line, cl, lerp, rad, yaw:(a, b) => Math.atan2(b.x-a.x, b.z-a.z), arc:(a, b, u, h) => a.clone().lerp(b, u).add(V3(0, Math.sin(Math.PI*cl(u))*h, 0))}, W);
}
