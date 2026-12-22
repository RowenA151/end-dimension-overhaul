// The traveller: the player model walking on real footfalls, with a star-gold scarf that trails, breath, weight and a gaze.
{
const {TH, V3, line, cl, lerp, ss, seg, rad} = window.TR, W = window.WK;
const wrap = a => Math.atan2(Math.sin(a), Math.cos(a));
window.TR.hero = (X, o={}) => {
  const P = X.player('#3d7fd0'), g = P.g, H = Object.assign(P, {yaw:0, dist:0, ph:0, mv:0, pos:V3(), lean:0}), pt = P.parts, by = {}; for (const n in pt) by[n] = pt[n].position.y;
  { const mt = P.parts.body.material; const tx = new TH.Texture(), im = new Image(); im.onload = () => { tx.image = o.paint ? o.paint(im) : im; tx.needsUpdate = true; }; im.src = window.FRESH.tex[o.skin || 'slim/efe']; tx.magFilter = tx.minFilter = TH.NearestFilter; tx.generateMipmaps = false; mt.map = tx; mt.needsUpdate = true; }
  // Fresh Moves: the scenes set the vanilla pose on pt (walk, look, held things, blows); fresh() hands it to the pack at the end of the frame and puts its answer back on pt
  const F = FRESHRIG(/^wide/.test(o.skin || '') ? window.FRESH.wide : window.FRESH.slim, pt.body.material, {skip:['cloak']}), VAN = ['head','body','right_arm','left_arm','right_leg','left_leg'], TWIN = {headwear:'hat', jacket:'body', right_sleeve:'right_arm', left_sleeve:'left_arm', right_pants:'right_leg', left_pants:'left_leg'}, HOME = {};
  for (const n in pt){ HOME[n] = pt[n].position.clone(); pt[n].children.slice().forEach(c => pt[n].remove(c)); pt[n].geometry = new TH.BufferGeometry(); pt[n].visible = true; } for (const n in F.parts) if (pt[TWIN[n] || n]) pt[TWIN[n] || n].add(F.parts[n]); g.traverse(m => { if (m.isMesh) m.castShadow = true; });
  const Q0 = new TH.Quaternion(), E0 = new TH.Euler(); H.ls = 0; H.lspd = 0; H.crK = 0; H.env = {}; H.reset = () => { for (const n in pt){ pt[n].rotation.set(0,0,0,'XYZ'); pt[n].position.copy(HOME[n]); } H.crK = 0; };
  const fresh = () => { const raw = {}, sn = H.crK, hd = pt.head.rotation, pose = () => { const o = {}; for (const n of VAN.concat(Object.keys(TWIN))){ const p = pt[TWIN[n] || n]; E0.setFromQuaternion(Q0.setFromEuler(p.rotation), 'ZYX'); const h = HOME[TWIN[n] || n]; o[n] = {tx:h.x*16, ty:24-h.y*16, tz:-h.z*16, rx:E0.x, ry:-E0.y, rz:-E0.z}; } return o; };
    const base = pose(), env = k => Object.assign({limb_swing:H.ls, limb_speed:H.lspd, age:X.t*20 + 900, id:o.id || 4, head_yaw:base.head.ry/rad(1), head_pitch:base.head.rx/rad(1), hurt_time:H.hurtK*10 || 0, is_hurt:H.hurtK > 0, is_on_ground:!H.air, is_alive:true, is_sprinting:H.lspd > .95 && !H.air, is_sneaking:k > 0, move_forward:H.lspd > .05 ? 1 : 0, move_strafing:0, time:X.t*20}, H.env);
    let A = F.run(env(0), pose()); if (sn > 0){ const a = A, b = pose(); b.right_arm.rx += .4; b.left_arm.rx += .4; F.run(env(1), b); A = {}; for (const n in b){ A[n] = {}; for (const k in b[n]) A[n][k] = lerp(a[n][k], b[n][k], sn); } }
    if (H.raw) return; for (const n of VAN){ const p = pt[n], v = A[n]; p.position.set(v.tx/16, 1.5 - v.ty/16, -v.tz/16); p.rotation.set(v.rx, -v.ry, -v.rz, 'ZYX'); } pt.hat.position.copy(pt.head.position); pt.hat.rotation.copy(pt.head.rotation); };
  // the scarf: a wrap round the neck and two tails of small cloth pieces that hang, drag and flutter
  const cm = new TH.MeshLambertMaterial({color:'#e0b458', roughness:.95, side:TH.DoubleSide, emissive:new TH.Color('#3a2a08'), emissiveIntensity:.35}), cm2 = cm.clone(); cm2.color.set('#c2923a');
  const neck = new TH.Mesh(new TH.BoxGeometry(.56,.16,.36), cm); neck.position.set(0,-.05,0); pt.body.add(neck); const knot = new TH.Mesh(new TH.BoxGeometry(.2,.2,.12), cm2); knot.position.set(.14,-.07,-.2); pt.body.add(knot);
  const tails = [[.17,9,.115],[.07,7,.115]].map(([x, n, l], k) => ({x, l, p:Array.from({length:n+1}, () => V3()), q:Array.from({length:n+1}, () => V3()), m:Array.from({length:n}, (_, i) => { const m = new TH.Mesh(new TH.BoxGeometry(.15 - i*.004, .03, l*1.12), (i+k)%2 ? cm2 : cm); X.s.add(m); m.castShadow = true; m.frustumCulled = false; return m; }), init:false}));
  const wind = o.wind || (() => V3(.5, 0, -.3)); H.wind = wind;
  if (o.scarf === false){ neck.visible = knot.visible = false; tails.forEach(T => T.m.forEach(m => X.s.remove(m))); }
  const scarf = (t, dt) => { if (o.scarf === false) return; g.updateMatrixWorld(true); const back = V3(0,0,-1).transformDirection(g.matrixWorld);
    for (const T of tails){ const root = pt.body.localToWorld(V3(T.x, -.09, -.24)); if (!T.init || T.p[0].distanceTo(root) > 2.5){ T.init = true; T.p.forEach((v, i) => { v.copy(root).addScaledVector(back, i*T.l*.5); v.y -= i*T.l*.85; T.q[i].copy(v); }); }
      const n = Math.max(1, Math.round(dt/.0105)), h = dt/n || 0, w = (typeof H.wind === 'function' ? H.wind(t) : H.wind);
      for (let s=0;s<n && h>0;s++){ T.p[0].copy(root); for (let i=1;i<T.p.length;i++){ const v = T.p[i], old = v.clone(), f = 1 - Math.min(.5, 2.2*h); v.add(v.clone().sub(T.q[i]).multiplyScalar(f)); const gust = .6 + .7*Math.sin(t*3.1 + i*.8 + T.x*9) + .4*Math.sin(t*7.3 + i*1.7); v.x += w.x*gust*h*h*16; v.z += w.z*gust*h*h*16; v.y += (-9 + (w.y + w.length()*.5*Math.sin(t*5.3 + i*1.1 + T.x*20))*9)*h*h; T.q[i].copy(old); }
        for (let k=0;k<5;k++){ T.p[0].copy(root); for (let i=1;i<T.p.length;i++){ const a = T.p[i-1], b = T.p[i], d = b.clone().sub(a), L = d.length() || 1e-5, c = d.multiplyScalar((L - T.l)/L*(i === 1 ? 1 : .5)); b.sub(c); if (i > 1) a.add(c); }
          for (let i=1;i<T.p.length;i++){ const l = g.worldToLocal(T.p[i].clone()); if (Math.abs(l.x) < .3 && l.y > 0 && l.y < 1.5 && l.z > -.2 && l.z < .2){ l.z = -.2; T.p[i].copy(g.localToWorld(l)); } const fy = H.pos.y + .04; if (!o.air && T.p[i].y < fy) T.p[i].y = fy; } } }
      T.m.forEach((m, i) => { const a = T.p[i], b = T.p[i+1]; m.visible = g.visible; m.position.copy(a).lerp(b, .5); m.up.set(0,1,0); m.lookAt(b); if (Math.abs(b.y-a.y) > .9*T.l){ m.up.copy(back); m.lookAt(b); } }); } };
  // go(keys, t): walks the line; feet land where the ground is. keys [t, x, y, z]
  H.go = (K, t, q={}) => { H.reset(); const dt = X.dt, p = line(K, t), a = line(K, t-.09), b = line(K, t+.09), v = b.clone().sub(a).divideScalar(.18); v.y = 0; const sp = v.length(); if (Math.abs(t - (H.lt ?? -9)) > .5){ H.yaw = q.yaw ?? (sp > .05 ? Math.atan2(v.x, v.z) : H.yaw); H.mv = cl(sp/2); } H.lt = t;
    H.dist += sp*dt; H.mv += (cl(sp/2.2) - H.mv)*(1 - Math.exp(-dt*9)); const want = q.yaw ?? (q.face ? Math.atan2(q.face.x - p.x, q.face.z - p.z) : sp > .25 ? Math.atan2(v.x, v.z) : H.yaw); H.yaw += wrap(want - H.yaw)*(1 - Math.exp(-dt*(q.turn || 8)));
    const run = cl((sp-3)/3), back = Math.abs(wrap(Math.atan2(v.x, v.z) - H.yaw)) > 1.8 && sp > .3 ? -1 : 1, L = Math.min(1, sp/4.6); H.lspd = Math.abs(dt) > .3 || dt === 0 ? L : H.lspd + (L - H.lspd)*(1 - Math.exp(-dt*10)); H.ls += H.lspd*dt*20*back*(q.stride || 1); const f = H.ls*.6662;
    if (dt > 0 && Math.floor(f/Math.PI) !== H.fs && H.mv > .35){ if (H.fs !== undefined && !q.quiet) X.snd(q.step || o.step || 'fx/step', (.32 + run*.35)*(q.vol ?? 1), .94 + Math.random()*.14); if (q.dust !== false && run > .3) X.emit('poof', p.clone().add(V3(0,.08,0)), {n:2, flat:true, v:[0,.3,0], sp:.6, r:.15, size:.22, life:.5, col:'#d8dcb4', add:false, op:.4}); } H.fs = Math.floor(f/Math.PI);
    g.position.copy(p); g.rotation.set(0, H.yaw, 0, 'YXZ'); H.pos.copy(p); const w = Math.cos(f)*H.lspd, br = Math.cos(t*1.8)*.05 + .05, bz = Math.sin(t*1.34)*.05;
    pt.right_leg.rotation.x = w*1.4; pt.left_leg.rotation.x = -w*1.4; pt.right_arm.rotation.set(-w + bz, 0, -br); pt.left_arm.rotation.set(w - bz, 0, br); pt.head.rotation.set(.02*Math.sin(t*.8), .06*Math.sin(t*.53)*(1-H.mv), 0); pt.hat.rotation.copy(pt.head.rotation); H.sp = sp; return p; };
  // gaze(p, k): the head follows, softly
  H.gx = 0; H.gy = 0; H.gaze = (p, k=1) => { const d = p.clone().sub(g.position), y = cl(wrap(Math.atan2(d.x, d.z) - g.rotation.y), -1.15, 1.15)*k, e = cl(-Math.atan2(d.y - 1.6, Math.hypot(d.x, d.z)), -1.1, .9)*k, u = X.dt > .3 || X.dt === 0 ? 1 : 1 - Math.exp(-X.dt*6); H.gx += (e - H.gx)*u; H.gy += (y - H.gy)*u; pt.head.rotation.set(H.gx + .015*Math.sin(X.t*1.9), H.gy, 0, 'YXZ'); pt.hat.rotation.copy(pt.head.rotation); };
  H.crouch = k => { H.crK = Math.min(k, 1.2); };
  // swing(u): a sword cut, wind-up, blow and follow-through over u 0..1
  H.swing = (u, side=1) => { if (u <= 0 || u >= 1) return; const w = seg(u,0,.35), b = ss(seg(u,.35,.55)), r = seg(u,.7,1), x = lerp(lerp(-.4, -2.7, ss(w)), -.35, b); pt.right_arm.rotation.set(lerp(x, -.3, r), lerp(0, -.5*side, b)*(1-r), lerp(-.35*w*side, .3*side, b)*(1-r)); pt.body.rotation.y += lerp(.35*w, -.4, b)*(1-r)*side; g.rotation.x += .16*b*(1-r); };
  H.eyeP = () => g.position.clone().add(V3(0,1.55,0)); H.chest = () => g.position.clone().add(V3(0,1.1,0));
  // light carried in the left hand
  H.lantern = (b='lantern', col='#ffd9a0', i=.8, d=11) => { const L = new TH.Group(); W.blk(L, b, 0, -.28, 0, {s:.62}); L.position.set(0,-.66,.06); pt.left_arm.add(L); const l = X.lamp(V3(), col, i, d); (X.ticks = X.ticks || []).push(t => { L.rotation.x = -pt.left_arm.rotation.x + Math.sin(t*3)*.05; l.position.copy(L.getWorldPosition(V3())); l.visible = L.visible && g.visible; l.intensity = i*9*(1 + .07*Math.sin(t*11) + .05*Math.sin(t*17.3)); }); H.lan = L; return l; };
  (X.ticks = X.ticks || []).unshift((t, dt) => { fresh(); scarf(t, dt); }); { const hu = H.hurt; H.hurtK = 0; H.hurt = k => { H.hurtK = k; hu(k); }; } H.tails = tails; H.neck = [neck, knot]; return H; };
}
{
const {TH, hn} = window.TR;
// the dragon's egg: stacked slabs, dark with violet flecks. Its foot is at the group's origin
window.TR.egg = (X, s=1) => { const c = document.createElement('canvas'); c.width = c.height = 16; const x = c.getContext('2d'); for (let i=0;i<256;i++){ const n = hn(i%16, i>>4, 3); x.fillStyle = n > .93 ? '#b98cf0' : n > .78 ? '#4a2c70' : n > .4 ? '#1d1230' : '#130b20'; x.fillRect(i%16, i>>4, 1, 1); }
  const tx = new TH.CanvasTexture(c); tx.magFilter = tx.minFilter = TH.NearestFilter; const m = new TH.MeshLambertMaterial({map:tx, emissive:new TH.Color('#b48cff'), emissiveMap:tx, emissiveIntensity:.8}), g = new TH.Group(); let y = 0;
  for (const [w, h] of [[10,1],[12,2],[14,5],[12,3],[10,2],[6,2],[4,1]]){ const b = new TH.Mesh(new TH.BoxGeometry(w/16, h/16, w/16), m); b.position.y = y + h/32; y += h/16; b.castShadow = true; g.add(b); } g.scale.setScalar(s); g.mt = m; X.s.add(g); return g; };
}
