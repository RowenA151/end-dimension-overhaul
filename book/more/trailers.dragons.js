// Trailers for the End's dragons and Wyrms.
{
const {trailer, SET, TH, V3, ss, seg, cl, lerp, kf, line, yaw, arc, hn, rng} = window.TR;
const AIR = {haze:'#2f7480', top:'#0a2a30', fog:[34,150], moteN:120, motes:30, amb:.44, ambCol:'#e2dcff', key:.4, keyCol:'#fff0e4', rim:.4, rimCol:'#7fd8ff', shadow:30, far:110, keyAt:[18,42,20]};
const jaw = D => D.ready ? D.wpos('jaw') : D.g.position.clone();
const fwd = D => V3(0,0,1).applyQuaternion(D.g.quaternion);
const RUBBLE = (x, z) => Math.hypot(x, z) < 5;

// ---------- the grown dragons' own acting: necks that look, players that run, roll and are thrown ----------
const DR = {
  shots:l => l.map(([t, q]) => [t, {a:[0,0,10], ...q}]),
  // a smooth line that comes to rest where two keys hold the same place
  pth(K, t){ const n = K.length; if (t <= K[0][0]) return V3(...K[0].slice(1,4)); if (t >= K[n-1][0]) return V3(...K[n-1].slice(1,4));
    let i = 0; while (K[i+1][0] < t) i++; const a = K[i], b = K[i+1], p = K[i-1], q = K[i+2], h = b[0]-a[0], u = (t-a[0])/h, u2 = u*u, u3 = u2*u, same = (c, d) => c[1] === d[1] && c[2] === d[2] && c[3] === d[3], s0 = !p || same(a,b) || same(p,a), s1 = !q || same(a,b) || same(b,q);
    return V3(...[1,2,3].map(j => { const m0 = s0 ? (p ? 0 : b[j]-a[j]) : (b[j]-p[j])/(b[0]-p[0])*h, m1 = s1 ? (q ? 0 : b[j]-a[j]) : (q[j]-a[j])/(q[0]-a[0])*h; return (2*u3-3*u2+1)*a[j] + (u3-2*u2+u)*m0 + (3*u2-2*u3)*b[j] + (u3-u2)*m1; })); },
  // keyed numbers, eased: [[t, v], ...]
  num(K, t){ if (t <= K[0][0]) return K[0][1]; for (let i=1;i<K.length;i++) if (t <= K[i][0]) return lerp(K[i-1][1], K[i][1], ss((t-K[i-1][0])/(K[i][0]-K[i-1][0]))); return K[K.length-1][1]; },
  ang:a => Math.atan2(Math.sin(a), Math.cos(a)),
  // fly along keys, turning about the body's middle; q.face [[t, yaw or null], ...] takes the heading over (null: the line's), q.roll adds to the lean
  fly(D, K, t, q={}){ const s = q.s || 1, mid = 4.6*s, p = DR.pth(K, t), v = DR.pth(K, t+.1).sub(DR.pth(K, t-.1)), w = DR.pth(K, t+.5).sub(DR.pth(K, t+.3)), hz = Math.hypot(v.x, v.z), sp = v.length()/.2;
    if (hz > .12) D.fy = Math.atan2(v.x, v.z); const y0 = D.fy || 0, y2 = Math.hypot(w.x, w.z) > .12 ? Math.atan2(w.x, w.z) : y0, k = cl(sp/6); let y = y0, f = 1;
    if (q.face){ let i = 0; const F = q.face; while (i+1 < F.length && F[i+1][0] <= t) i++; const a = F[i], b = F[Math.min(i+1, F.length-1)], u = b[0] > a[0] ? ss((t-a[0])/(b[0]-a[0])) : 1, ya = a[1] ?? y0, yb = b[1] ?? y0; y = ya + DR.ang(yb - ya)*u; f = (a[1] === null ? 1-u : 0) + (b[1] === null ? u : 0); }
    D.inner.position.y = -mid; D.g.position.copy(p).y += mid; D.g.rotation.set(-Math.atan2(v.y, Math.max(hz, .001))*(q.pitch ?? .8)*k*f + (q.nose || 0), y, cl(-DR.ang(y2-y0)*(q.bank ?? 1.3), -1.1, 1.1)*k*f + (q.roll || 0), 'YXZ'); D.pt = p; D.c = D.g.position.clone(); return p; },
  // turn neck and head so the face points at a place; k how much, rate how quickly it follows. Call after the clip is set
  look(D, X, at, k=1, rate=5){ if (!D.gz || X.dt === 0) D.gz = at.clone(); else D.gz.lerp(at, 1 - Math.exp(-X.dt*rate)); D.gk = D.gk === undefined || X.dt === 0 ? k : lerp(D.gk, k, 1 - Math.exp(-X.dt*6)); if (!D.ready || D.gk < .01) return;
    const B = [['neck_1',.18],['neck_2',.2],['neck_3',.2],['neck_4',.18],['head',.24]], ch = D.bone('chest'), h = D.bone('head'), Q = new TH.Quaternion(), H = new TH.Quaternion(), pos = V3(); let goal;
    for (let i=0;i<3;i++){ D.g.updateMatrixWorld(true); ch.getWorldQuaternion(Q).invert(); h.getWorldQuaternion(H); if (!goal) D.bone('neck_3').getWorldPosition(pos); const c = V3(0,0,-1).applyQuaternion(H).applyQuaternion(Q), w = D.gz.clone().sub(pos).normalize().applyQuaternion(Q), yp = a => [Math.atan2(-a.x,-a.z), Math.asin(cl(a.y,-1,1))], cu = yp(c), wa = yp(w); if (Math.abs(cu[0]) > 1.9){ cu[0] = DR.ang(cu[0] - Math.PI); cu[1] = Math.PI*Math.sign(cu[1]) - cu[1]; } if (Math.abs(cu[1]) > 1.1) cu[0] *= .4;
      if (!goal) goal = [cu[0] + cl(DR.ang(wa[0]-cu[0]),-2.1,2.1)*D.gk, cu[1] + cl(wa[1]-cu[1],-2.2,1.5)*D.gk]; const dy = DR.ang(goal[0]-cu[0]), dp = goal[1]-cu[1]; for (const [n, q] of B){ const b = D.bone(n); b.rotation.y += dy*q; b.rotation.x += dp*q; } }
    D.g.updateMatrixWorld(true); },
  up:(D, n, a, yw=0) => { const b = D.bone(n); if (b){ b.rotation.x += a; b.rotation.y += yw; } },
  dust:(X, at, n=30, sp=7, size=1.1, col='#cfcaa6') => X.emit('poof', at, {n, flat:true, v:[0,.9,0], sp, r:1.6, size, life:1.1, col, add:false, op:.6, grow:.8, drag:2}),
  // the player: legs keep step with the ground they cover, and lean into a run
  body(P, at, yw, rx=0, ch=.95, rz=0){ const g = P.g, q = new TH.Quaternion().setFromEuler(new TH.Euler(rx, yw, rz, 'YXZ')); g.rotation.order = 'YXZ'; g.quaternion.copy(q); g.position.copy(at).y += ch; g.position.sub(V3(0,.95,0).applyQuaternion(q)); P.on = at.clone(); },
  sneak(P, k){ const b = P.parts; b.body.rotation.x = .5*k; b.body.position.y = 1.5 - .2*k; b.head.position.y = b.hat.position.y = 1.5 - .26*k; for (const n of ['right_arm','left_arm']) b[n].position.y = 1.375 - .2*k; for (const n of ['right_leg','left_leg']) b[n].position.z = -.25*k; },
  go(P, X, K, t, q={}){ const p = DR.pth(K, t), v = DR.pth(K, t+.06).sub(DR.pth(K, t-.06)); v.y = 0; const sp = v.length()/.12, b = P.parts, fy = X.floor(p.x, p.z); if (q.ground !== false && fy > -9) p.y = fy; P.gy = X.dt === 0 || P.gy === undefined ? p.y : lerp(P.gy, p.y, 1 - Math.exp(-X.dt*16)); p.y = P.gy;
    if (sp > .4) P.yw = Math.atan2(v.x, v.z); P.ty = X.dt === 0 || P.ty === undefined ? (P.yw || 0) : P.ty + DR.ang((sp > .4 && !q.back ? P.yw : q.face ? Math.atan2(q.face.x-p.x, q.face.z-p.z) : P.yw || 0) - P.ty)*(1 - Math.exp(-X.dt*12));
    P.ph = (P.ph || 0) + sp*X.dt*2.6; const a = cl(sp/5.5)*(sp > 5 ? 1.05 : .85)*Math.sin(P.ph), br = Math.sin(t*1.9)*.03; DR.sneak(P, 0); b.right_leg.rotation.set(a,0,0); b.left_leg.rotation.set(-a,0,0); b.right_arm.rotation.set(-a*.95,0,.05+br); b.left_arm.rotation.set(a*.95,0,-.05-br); if (P.rig) P.walk(t); b.body.rotation.set(0,0,0); P.sp = sp;
    DR.body(P, p, P.ty, cl((sp-3)/4)*.16); return p; },
  // a dive that rolls over the shoulder and comes up on its feet
  roll(P, t, t0, a, b, dur=.75){ const u = (t-t0)/dur; if (u <= 0 || u >= 1) return false; const p = a.clone().lerp(b, 1-(1-u)*(1-u)), m = Math.sin(Math.PI*u), q = P.parts; DR.body(P, p, Math.atan2(b.x-a.x, b.z-a.z), 6.283*ss(u), .95 - m*.42 + (u < .35 ? Math.sin(u/.35*Math.PI)*.35 : 0)); q.right_leg.rotation.x = q.left_leg.rotation.x = -1.5*m; q.right_arm.rotation.x = q.left_arm.rotation.x = -1.7*m; q.head.rotation.set(.5*m,0,0); q.hat.rotation.copy(q.head.rotation); P.ty = Math.atan2(b.x-a.x, b.z-a.z); P.gy = b.y; return true; },
  // knocked off its feet: through the air on its back, a slide, a moment down, then up on an elbow and standing. yw: where it faced
  thrown(P, t, t0, a, b, yw, o={}){ const air = o.air || .8, lie = o.lie ?? .7, up = o.up || .9, h = o.h ?? 2.2, u = t - t0; if (u <= 0 || u >= air+lie+up) return false; const q = P.parts, set = (rl, ll, ra, la, z=.2) => { q.right_leg.rotation.set(rl,0,z*.4); q.left_leg.rotation.set(ll,0,-z*.4); q.right_arm.rotation.set(ra,0,z); q.left_arm.rotation.set(la,0,-z); }; DR.sneak(P, 0); q.body.rotation.set(0,0,0);
    if (u < air){ const v = u/air, p = a.clone().lerp(b, v*.86); p.y = lerp(a.y, b.y, v); DR.body(P, p, yw, -1.5*ss(v*1.15) - .25*Math.sin(v*Math.PI), lerp(.95,.2,v*v) + Math.sin(Math.PI*v)*h); const f = Math.sin(t*19)*.35; set(-.9+f, -.5-f, -2.2-f, -1.9+f, .7); q.head.rotation.set(-.35,0,0); }
    else if (u < air+lie){ const v = (u-air)/lie, p = a.clone().lerp(b, .86+.14*(1-Math.pow(1-v,3))); p.y = b.y; DR.body(P, p, yw, -1.5, .16+Math.max(0, Math.sin(v*12)*.16*(1-v*3))); set(-.35,-.1,-.6-v*.2,-.4,.8); q.head.rotation.set(.1+v*.35, Math.sin(u*3)*.3, 0); }
    else { const v = (u-air-lie)/up, e = ss(v); DR.body(P, b, yw, -1.5*(1-e) + Math.sin(e*Math.PI)*.45, lerp(.16,.95,e)); const m = Math.sin(e*Math.PI); set(-1.5*m,-.7*m,.6*m,.5*m,.3*(1-e)); q.head.rotation.set(.45*(1-e),0,0); }
    q.hat.rotation.copy(q.head.rotation); P.ty = yw; P.gy = b.y; return true; },
  brace(P, k){ const b = P.parts; b.right_arm.rotation.x = lerp(b.right_arm.rotation.x, -1.0, k); b.right_arm.rotation.z = lerp(b.right_arm.rotation.z, -.25, k); b.left_arm.rotation.x = lerp(b.left_arm.rotation.x, -.7, k); b.right_leg.rotation.x += .3*k; b.left_leg.rotation.x -= .3*k; },
  // the bearing of a from b as a unit step along the ground
  flat:(a, b) => { const d = a.clone().sub(b); d.y = 0; return d.normalize(); },
};

// ---------- Eyrie Dragon: its shadow first, then all of it; a run through the towers, the crystal, the charge, the perch and its breath ----------
// ---------- the dragon fight's own pieces: what gives its blows away, lightning, chains, breath pools, and clips laid over a pose ----------
const DF = {
  // what a dragon does to the ground and the air before a blow. No drawn marks: each is loose grit, dust, sparks or breath, anywhere within r
  spot(X, at, r, min=0){ const a = Math.random()*6.283, q = r*Math.sqrt(min + (1-min)*Math.random()), x = at.x + Math.cos(a)*q, z = at.z + Math.sin(a)*q, f = X.floor(x, z); return V3(x, (f < -4 ? at.y : f) + .15, z); },
  // the ground shakes and its grit jumps; u 0..1 is how near the blow is
  heave(X, k, at, r, u, b='end_stone', sh=1){ if (u <= 0) return; X.pour(k, 14+50*u, n => { for (let i=0;i<n;i++) X.emit('poof', DF.spot(X, at, r), {n:1, r:0, v:[0,1+3.4*u,0], sp:.7, life:.8, size:.6+.6*u, col:i%2 ? '#a3987a' : '#f2ecd4', add:false, op:.62, grow:.7}); }); X.pour(k+'b', 5+26*u, n => { for (let i=0;i<n;i++) X.bits(b, DF.spot(X, at, r), 1, {sp:.8, up:.6+3.4*u}); }); X.shake((.12+.4*u)*sh); },
  // air and dust dragged over the ground toward it
  drag:(X, k, at, to, R=9, rate=40, sp=9) => X.pour(k, rate, n => { for (let i=0;i<n;i++){ const p = DF.spot(X, at, R, .1), v = to.clone().sub(p); v.y *= .35; X.emit('poof', p.add(V3(0,.2+Math.random()*.9,0)), {n:1, r:0, v:v.normalize().multiplyScalar(sp).toArray(), sp:.5, drag:.7, life:.9, size:.8, col:'#f2ecd4', add:false, op:.6, grow:.4}); } }),
  // and driven away from it, by its wings or its voice
  rush:(X, k, c, R=9, rate=90, sp=12) => X.pour(k, rate, n => { for (let i=0;i<n;i++){ const p = DF.spot(X, c, R, .06), d = DR.flat(p, c); X.emit('poof', p.add(V3(0,Math.random()*1.3,0)), {n:1, r:0, v:[d.x*sp,.8,d.z*sp], sp:1, drag:1, life:.75, size:.8, col:'#f2ecd4', add:false, op:.6, grow:.7}); } }),
  // breath gathering in its jaws, k 0..1: a bright core wrapped in the stuff
  hold(X, m, at, k){ if (k <= .02) return; m.visible = true; m.position.copy(at); m.scale.setScalar(k*(.4+.05*Math.sin(X.t*31))); const v = X.holdAt && X.dt > 0 ? at.clone().sub(X.holdAt).divideScalar(X.dt) : V3(); if (v.length() > 45) v.set(0,0,0); X.holdAt = at.clone(); X.pour('hold', 64*k, n => X.emit('dragon_breath', at, {n, r:.6*k, v:v.toArray(), drag:0, sp:.5, life:.26, size:.35+.5*k, col:'#3fd0e2', op:.62})); },
  // breath it can't hold yet spills from its jaws
  drip:(X, k, at, rate=16) => X.pour(k, rate, n => X.emit('dragon_breath', at, {n, r:.35, v:[0,-.6,0], sp:.7, g:7, drag:.2, life:.9, size:.42, col:'#5fe6f0', op:.75})),
  // the ground lifts and falls again as a slam runs out through it, torn and uneven
  surge(X, k, c, r0, r1, w){ if (w <= 0 || w >= 1) return; const r = lerp(r0, r1, w); X.pour(k, 190, n => { for (let i=0;i<n;i++){ const a = Math.random()*6.283, q = r - Math.random()*2.2, x = c.x+Math.cos(a)*q, z = c.z+Math.sin(a)*q, f = X.floor(x, z); if (f < -4) continue; X.emit('poof', V3(x, f+.2, z), {n:1, r:0, v:[Math.cos(a)*6,1.6+Math.random()*1.6,Math.sin(a)*6], sp:.6, drag:1.6, life:.7, size:.95, col:i%3 ? '#f2ecd4' : '#a3987a', add:false, op:.62, grow:.6}); if (Math.random() < .5) X.bits('end_stone', V3(x, f+.2, z), 1, {sp:2, up:4}); } }); X.shake(.6); },
  // lightning looking for a way up: sparks leap from the ground, thicker as the bolt nears
  crackle:(X, k, at, u) => { if (u <= 0) return; X.pour(k, 16+60*u, n => { for (let i=0;i<n;i++) X.emit('crit', DF.spot(X, at, 1.9), {n:1, r:0, v:[0,2.5+5*u,0], sp:1.6, life:.35, size:.3+.3*u, col:i%3 ? '#38c8f0' : '#e8ffff', add:i%3 === 0}); }); X.pour(k+'b', 12*u, n => { for (let i=0;i<n;i++) X.bits('end_stone', DF.spot(X, at, 1.7), 1, {sp:.5, up:1+3*u}); }); },
  // a bolt out of the sky: jagged, gone in a blink; set(at, age)
  bolt(X){ const g = new TH.Group(), w = new TH.MeshBasicMaterial({color:new TH.Color(1.9,2.6,2.8), fog:false}), o = new TH.MeshBasicMaterial({color:'#7fe8ff', transparent:true, opacity:.28, blending:TH.AdditiveBlending, depthWrite:false, fog:false}), up = V3(0,1,0); X.s.add(g); g.visible = false; let p = V3(); for (let i=0;i<11;i++){ const q = V3(i < 10 ? (hn(i,3,8)-.5)*3.4 : 0, (i+1)*3.2, i < 10 ? (hn(i,7,4)-.5)*3.4 : 0), d = q.clone().sub(p), l = d.length(); for (const [m, r] of [[w,.16],[o,.6]]){ const b = new TH.Mesh(new TH.BoxGeometry(r, l+.1, r), m); b.position.copy(p).lerp(q, .5); b.quaternion.setFromUnitVectors(up, d.clone().normalize()); g.add(b); } p = q; }
    g.set = (at, u) => { g.visible = u >= 0 && u < .3 && !(u > .1 && u < .15); if (g.visible){ g.position.copy(at); g.rotation.y = at.x*3; } }; return g; },
  // a drawn chain in pale gold from a to b; along(f, l) lays it on any line f(0..1) of length l, in links of 1.05
  chain(X, n=34){ const g = new TH.Group(); X.s.add(g); g.visible = false; const L = []; for (let i=0;i<n;i++){ const m = X.blk('chain', 0, 0, 0, {g, s:1.5}); m.material = m.material.clone(); m.material = new TH.MeshBasicMaterial({map:m.material.map, color:new TH.Color(2.3,1.95,1.15), alphaTest:.4, side:TH.DoubleSide, fog:false}); L.push(m); }
    g.set = (a, b, sag=0) => { const d = b.clone().sub(a), l = d.length(), k = Math.min(n, Math.max(1, Math.ceil(l/1.45))), at = u => a.clone().addScaledVector(d, u).add(V3(0, -Math.sin(Math.PI*u)*sag, 0)); g.visible = l > .1; L.forEach((m, i) => { m.visible = i < k; if (i >= k) return; const p = at(i/k), q = at((i+1)/k); m.position.copy(p).lerp(q, .5); m.scale.set(1.5, q.distanceTo(p)*1.03, 1.5); m.quaternion.setFromUnitVectors(V3(0,1,0), q.sub(p).normalize()); }); }; g.along = (f, l) => { const k = Math.min(n, Math.max(1, Math.ceil(l/1.05))); g.visible = true; L.forEach((m, i) => { m.visible = i < k; if (i >= k) return; const p = f(i/k), q = f((i+1)/k); m.position.copy(p).lerp(q, .5); m.scale.set(1.15, q.distanceTo(p)*1.08, 1.15); m.quaternion.setFromUnitVectors(V3(0,1,0), q.sub(p).normalize()); }); }; return g; },
  // the game's action clips (hurt, spit, a shed scale, a roar) lie over whatever else it is doing
  samp(k, t){ if (t <= k[0][0]) return k[0][1]; for (let i=1;i<k.length;i++) if (t <= k[i][0]){ const a = k[i-1], b = k[i], u = (t-a[0])/(b[0]-a[0]); return a[1].map((x, j) => x + (b[1][j]-x)*u); } return k[k.length-1][1]; },
  over(D, n, t, t0, sp=1){ const a = D.ready && D.an[n], u = (t-t0)*sp; if (!a || u < 0 || u >= a.len) return; const w = cl(u/.1)*cl((a.len-u)/.16), R = TH.MathUtils.degToRad; for (const b of a.bones){ const g = D.bone(b.n), r = D.M.rest[b.n]; if (!g) continue; const c = b.ch; if (c.rotation){ const v = DF.samp(c.rotation, u); ['x','y','z'].forEach((k, i) => g.rotation[k] = lerp(g.rotation[k], r.r[k] + R(v[i]), w)); } if (c.position){ const v = DF.samp(c.position, u); ['x','y','z'].forEach((k, i) => g.position[k] = lerp(g.position[k], r.p[k] + v[i], w)); } if (c.scale){ const v = DF.samp(c.scale, u); ['x','y','z'].forEach((k, i) => g.scale[k] = Math.max(1e-4, lerp(g.scale[k], (r.s ? r.s.x : 1)*v[i], w))); } } },
  hurtAt(D, t, T){ let k = 0; for (const a of T){ DF.over(D, 'hurt', t, a); if (t >= a && t < a+.4) k = 1 - (t-a)/.4; } D.hurt(k > .15 ? k : 0); },
  sore(P, t, T){ let k = 0; for (const a of T) if (t >= a && t < a+.45) k = Math.max(k, 1-(t-a)/.45); P.hurt(k); },
  // stand or lie on a spot
  sit(D, p, yw, t, s=1){ DR.fly(D, [[0, p.x, p.y, p.z]], t, {s, face:[[0, yw]]}); },
  // a cut inside a chapter: whatever eased along starts afresh
  cut(X, k){ if (X.dfk === k) return; X.dfk = k; X.D.gz = undefined; X.D.fy = undefined; for (const P of X.people){ P.ty = P.gy = undefined; } },
  // where a camera at p looks to hold both a and b: k of the way round from a to b
  two(p, a, b, k){ const u = a.clone().sub(p), v = b.clone().sub(p), l = u.length(); return p.clone().addScaledVector(u.divideScalar(l).lerp(v.normalize(), k).normalize(), l); },
  // the pieces both dragons share, made once
  kit(X){ X.bolts = [0,1,2].map(() => DF.bolt(X)); X.ch1 = DF.chain(X); X.balls = [0,1,2,3,4,5].map(() => X.orb('#c9fdff', .5)); X.lit1 = X.lamp(V3(), '#3fe6d2', 0, 18); },
  quiet(X){ if (X.bow) X.bow.visible = false; X.P.g.visible = X.D.g.visible = true; X.D.g.scale.setScalar(1); for (const m of [X.ch1, X.ball, X.heal, X.heal2, X.sh, X.core, ...X.bolts, ...X.balls]) if (m) m.visible = false; for (const l of [X.glow, X.chest, X.lit1]) if (l) l.intensity = 0; X.lit1.color.set('#3fe6d2'); },
  heads(X, D){ X.hd = D.ready ? D.wpos('head') : D.c.clone(); X.jw = D.ready ? D.bone('jaw').localToWorld(V3(0,-1,-12)) : D.c.clone(); X.ct = D.ready ? D.wpos('chest') : D.c.clone(); X.pc = X.P.on.clone().add(V3(0,1.25,0)); },
  sip:(X, at, rate=40, R=2, col='#7ff4ff') => X.pour('sip', rate, n => { for (let i=0;i<n;i++){ const o = V3(Math.random()-.5, Math.random()-.4, Math.random()-.5).normalize().multiplyScalar(R); X.emit('dragon_breath', at.clone().add(o), {n:1, r:0, v:o.multiplyScalar(-2).toArray(), sp:0, drag:.3, life:.55, size:.3, col, op:.75}); } }),
  pool:(X, k, at, r=2.2, rate=14) => X.pour(k, rate, n => X.emit('dragon_breath', at, {n, flat:true, r, v:[0,.4,0], sp:.6, life:1.5, size:.8, col:'#38b4cc', add:false, op:.5})),
  puff:(X, at, r=2.4) => { X.emit('dragon_breath', at.clone().add(V3(0,.4,0)), {n:34, flat:true, r:r*.5, v:[0,1.1,0], sp:5, life:1.1, size:.9, col:'#5fe0ea', op:.6, grow:.7}); X.emit('end_rod', at.clone().add(V3(0,.5,0)), {n:14, r:.4, v:[0,3,0], sp:5, life:.7, size:.3, col:'#c9fdff'}); X.flash(at.clone().add(V3(0,1.6,0)), '#7ff4ff', .8, .5); },
  // dust thrown outward by a beat of its wings
  gust:(X, at, r=3, n=36, sp=11) => X.emit('poof', at, {n, flat:true, r, v:[0,.7,0], sp, size:1.1, life:.9, col:'#d8d2a6', add:false, op:.5, grow:.7, drag:1.6}),
  // what a kill leaves: items thrown up from a spot that settle round it, and its XP; set(t since they fell)
  drops(X, list, at){ const its = list.map(n => { const m = window.WK.itemModel(n, n === 'xp-orb' ? .022 : .05); m.visible = false; X.s.add(m); return m; }), N = list.length; return u => its.forEach((m, i) => { const xp = list[i] === 'xp-orb', v = u - i*.045, a = i*2.4, r = xp ? 1.6 + (i%5)*.45 : .7 + (i%3)*.55; m.visible = v > 0; if (v <= 0) return; const k = cl(v/.75), x = at.x + Math.cos(a)*r*k, z = at.z + Math.sin(a)*r*k; m.position.set(x, lerp(at.y+2.2, Math.max(at.y, X.floor(x,z)) + (xp ? .25 : .5), k*k) + Math.sin(Math.PI*k)*.9 + (k >= 1 ? Math.sin(v*2.2+i)*.08 : 0), z); m.rotation.y = v*1.4 + i; }); },
};
// ---------- the Eyrie Sovereign moves here as it does in the game: its clips are picked, mixed and joined by the game's own rules ----------
// (anim/motion/DragonMotion, Mover, Wingbeat; the turn and lean of the whole body is ClusterDragonRenderer's). A part is
// {id, K:flight keys, face, s, st:[[t, what it is doing], ...], calls:[[t, one-shot clip, strength, until], ...], gather:t => 0..1, heal:t => bool,
// spent, beat:[t, phase] (where its wings are at a moment), age:t => seconds since it died or woke, look:[at, k]}. All of it a function of t.
const SV = {
  // what tells one dragon from another (ClusterDragon.SOVEREIGN and RAGWING, each one's life layer): seconds a beat takes on its way and hanging, its cruising speed,
  // seconds its trunk takes over a change, what else hangs loose on it, how far and how fast its neck follows its eyes, what twitches by itself. A dragon's own is D.way
  WAY:{beat:2, hang:1.45, cruise:16, trunk:.13, feel:[], gaze:.4, far:[1.222,.698], quick:1.5},
  RAG:{beat:1.4, hang:1.05, cruise:15, trunk:.10, feel:[['mane',.14,5,.36],['quills',.14,5,.36],['fin_',.2,4,.45],['chin',.12,5,.4]], gaze:.45, far:[1.396,.785], quick:2.2, gently:true, twitch:[['jaw',0,4],['frill_left',1,6],['frill_right',1,6],['fin_left',1,8],['fin_right',1,8]]},
  // the Veilwing (skylife/SkyDragon.NATURE, SkyDragonLife, SkyDragonRenderer): slow beats on long wings, a head that turns late and far; tip is how its whole body
  // tips with its climb and rolls into its turns, mouth where its jaws meet the air, eye where its face is
  VEIL:{beat:2.7, hang:1.8, cruise:12, trunk:.13, feel:[['ruff',.13,5.5,.4],['crest',.16,4.5,.42],['barbel',.18,3,.34],['primary',.26,3.8,.5],['vane_tip',.24,4,.5],['vane',.2,5,.6],['streamer',.38,2.1,.42],['fin_',.2,4,.45],['chin',.12,5,.4]],
    neck:[.2,.25,.25], nod:[.15,.2,.25], gaze:.35, nodHead:.4, far:[1.745,.873], quick:1.2, gently:true, twitch:[['frill_left',0,5],['frill_right',0,5]], tip:(m, a) => [cl(Math.atan2(m.climb, Math.max(m.speed, 4))*57.3*.45, -30, 22)*a, cl(-m.turn*.3, -18, 18)], mouth:[[0,1,-25],[0,-5,-42]], eye:[0,1,-18]},
  // the Eyas (young/YoungDragon.NATURE, YoungDragonLife, YoungDragonRenderer): quick small beats, loose parts that answer 1.7 times faster (loose), a head that does the
  // turning, a body that never tips but through its clips; drop is how far its model hangs under its place in flight, rise its takeoff, mid the height it turns about
  YOUNG:{beat:.66, hang:.5, cruise:8, trunk:.07, loose:1.7, feel:[['ruff',.13,5.5,.4],['crest',.16,4.5,.42],['fin_',.2,4,.45],['chin',.12,5,.4]], neck:[0,.15,.25], gaze:.6, far:[1.484,.873], quick:4, gently:true, rise:1.158, blink:[2.8,.16], drop:2, mid:2.2,
    twitch:[['frill_left',1,12],['frill_right',1,12],['fin_left',1,9],['fin_right',1,9]], tip:() => [0,0], mouth:[[0,-.5,-9.8],[0,-3.5,-22]], eye:[0,1.5,-14]},
  FEEL:[['neck_1',.13,0,1],['neck_2',.14,9,.75],['neck_3',.155,8.5,.7],['neck_4',.17,8,.7],['head',.18,8,.65],['jaw',.09,0,1],['brow',.08,0,1],['lip',.08,0,1],['eye',.05,0,1],['tongue',.12,3.2,.35],['throat',.16,4,.4],['frill',.1,4.2,.38],
    ['wing_arm',.17,0,1],['wing_fore',.19,6.5,.7],['wing_tip',.21,5,.6],['finger',.23,4.6,.55],['thumb',.2,5,.4],['web',.21,6,.42],['tail_1',.17,5.5,.7],['tail_2',.19,5,.65],['tail_3',.21,4.4,.6],['tail_4',.23,3.9,.58],['tail_5',.26,3.4,.55],['tail_6',.29,3,.52],['tail_7',.32,2.7,.5],['tail',.35,2.4,.48],['mace',.35,2.4,.45],['spine',.14,5,.36],['toe',.08,7,.55]],
  ground:{LAND:1, PERCH:1, WALK:1, ALERT:1, WARN:1, REST:1, REST_WATCH:1, WAKE:1, BREATH:1, ROAR:1, REBORN:1},
  to:(v, to, dt, rate) => v + (to - v)*(1 - Math.exp(-dt*rate)),
  ramp:(a, b, v) => { const u = cl((v-a)/(b-a)); return u*u*(3-2*u); },
  roll(seed, n){ let h = (Math.imul(seed, 0x9E3779B9) + Math.imul(n, 0x85EBCA6B)) | 0; h ^= h >>> 15; h = Math.imul(h, 0x2C1B3C6D); h ^= h >>> 13; return (h & 0xFFFF)/65535; },
  rig(D){ const W = D.way || SV.WAY, names = Object.keys(D.M.bones), n = names.length*9, F = () => new Float64Array(n), at = {}; names.forEach((b, i) => at[b] = i); const feel = names.map(b => { const f = SV.FEEL.concat(W.feel).find(q => b.startsWith(q[0])); const q = W.loose || 1; return f ? [f[1]/q, f[2]*q, f[3]] : [W.trunk,0,1]; });
    D.sv = {way:W, names, at, feel, clips:{}, pose:F(), base:F(), baseV:F(), off:F(), offV:F(), spr:F(), sprV:F(), out:F(), t:-1, hang:0, dive:0, bank:0, lift:0, effort:0, lev:1, ga:0, he:0, phase:0, glide:0, gliding:false, left:3, turn:0}; },
  clip(D, name){ const S = D.sv; if (S.clips[name]) return S.clips[name]; const a = D.an[name]; if (!a){ console.error('no clip ' + name); return S.clips[name] = {len:0, tr:[]}; } const R = TH.MathUtils.degToRad(1), tr = [];
    for (const b of a.bones){ const i = S.at[b.n]; if (i === undefined) continue; for (const [ch, part, k, off] of [['rotation',0,R,0],['position',3,1,0],['scale',6,1,1]]) if (b.ch[ch]) tr.push({i:i*9+part, sc:part === 6, t:b.ch[ch].map(q => q[0]), v:b.ch[ch].map(q => q[1].map(x => x*k - off))}); } return S.clips[name] = {len:a.len, tr}; },
  lay(D, name, t, w, over, loop){ if (Math.abs(w) < 1e-4) return; const c = SV.clip(D, name), P = D.sv.pose; if (!c.len) return; t = loop ? ((t%c.len)+c.len)%c.len : Math.min(t, c.len);
    for (const q of c.tr){ const T = q.t, n = T.length; let lo = 0, hi = n-1; if (t <= T[0]) hi = 0; else if (t >= T[hi]) lo = hi; else while (hi-lo > 1){ const m = (lo+hi) >> 1; if (T[m] <= t) lo = m; else hi = m; } const k = lo === hi ? 0 : (t-T[lo])/(T[hi]-T[lo]), a = q.v[lo], b = q.v[hi];
      for (let j=0;j<3;j++){ const v = w*(a[j]+(b[j]-a[j])*k), i = q.i+j; P[i] = over && q.sc ? (1+P[i])*(1+v)-1 : P[i]+v; } } },
  // the heading its line gives it at t (its last or next one while it hangs still), and with q.face taking over
  yaw0(p, t){ for (const d of [0,-.1,-.2,-.35,-.55,-.8,-1.2,-1.8,.1,.2,.4,.8,1.4,2.2]){ const v = DR.pth(p.K, t+d+.1).sub(DR.pth(p.K, t+d-.1)); if (Math.hypot(v.x, v.z) > .1) return Math.atan2(v.x, v.z); } return 0; },
  yaw(p, t){ const F = p.face; if (!F) return SV.yaw0(p, t); let i = 0; while (i+1 < F.length && F[i+1][0] <= t) i++; const a = F[i], b = F[Math.min(i+1, F.length-1)], u = b[0] > a[0] ? ss((t-a[0])/(b[0]-a[0])) : 1, ya = a[1] ?? SV.yaw0(p, t), yb = b[1] ?? SV.yaw0(p, t); return ya + DR.ang(yb-ya)*u; },
  mv(p, t){ const v = DR.pth(p.K, t+.1).sub(DR.pth(p.K, t-.1)).divideScalar(.2); return {speed:Math.hypot(v.x, v.z), climb:v.y, turn:-DR.ang(SV.yaw(p, t+.12) - SV.yaw(p, t-.12))/.24*57.3}; },
  now(p, t){ let i = 0; while (i+1 < p.st.length && p.st[i+1][0] <= t) i++; const [t0, s, off] = p.st[i]; return {i, s, t0, in:t - t0 + (off ?? (i ? 0 : 60))}; },
  // its speed, climb and turn as a body that heavy takes them up, and its wingbeat: beats and glides as the air asks
  follow(S, p, t, dt, fresh){ const n = SV.now(p, t).s, m = SV.mv(p, t), hangs = n === 'HANG', dives = n === 'CHARGE', slow = 1 - SV.ramp(2.5, 9, m.speed), g = p.gather ? p.gather(t) : 0, d = fresh ? 1 : dt, e = fresh ? 1000 : 1;
    const wh = dives ? 0 : hangs ? Math.max(.75, slow) : slow*.9, we = cl(.34 + m.climb*.06 + Math.abs(m.turn)*.004 + .5*wh + .35*SV.ramp(S.way.cruise, S.way.cruise*1.8, m.speed) + .4*g);
    S.hang = SV.to(S.hang, wh, d, 2.4*e); S.dive = SV.to(S.dive, dives ? 1 : hangs ? 0 : SV.ramp(9, 17, -m.climb), d, 3.4*e); S.bank = SV.to(S.bank, cl(m.turn/42, -1, 1)*(1-.6*wh), d, 2.6*e); S.lift = SV.to(S.lift, cl(m.climb/9, -1, 1), d, 2.2*e); S.effort = SV.to(S.effort, we, d, 3*e); S.lev = SV.to(S.lev, hangs ? .25 : 1, d, 2.55*e);
    if (S.way.drop){ const up = !SV.ground[n] && !(n === 'TAKEOFF' && SV.now(p, t).in < .3); S.drop = SV.to(S.drop || 0, up ? S.way.drop : 0, d, (up ? 4.46 : 7.13)*e); }
    S.ga = SV.to(S.ga, g > .02 && !SV.ground[n] ? 1 : 0, d, 5*e); S.he = SV.to(S.he, p.heal && p.heal(t) ? 1 : 0, d, 3*e);
    S.phase += dt/(S.way.beat + (S.way.hang-S.way.beat)*S.hang)*(.86 + .45*S.effort + .42*S.hang)*(S.gliding ? .55 : 1); const top = S.phase >= 1; S.phase %= 1; const c = SV.roll(p.seed || 7, S.turn);
    if (S.gliding){ S.left -= dt; if (S.left <= 0 || S.effort > .72 || S.hang > .4){ S.gliding = false; S.turn++; S.left = 2 + Math.round(3*c); } } else if (top && --S.left <= 0 && S.effort < .6 && S.hang < .3){ S.gliding = true; S.turn++; S.left = (2.2+4.5*c)*(1.15-S.effort); }
    S.glide += ((S.gliding ? 1 : 0) - S.glide)*(1 - Math.exp(-dt*(S.gliding ? 3.2 : 5))); },
  restart(S, p, t){ const run = (to, ph) => { S.phase = ph; S.glide = 0; S.gliding = false; S.left = 3; S.turn = 0; SV.follow(S, p, p.st[0][0], 0, true); for (let q=p.st[0][0]; q<to-1e-6;){ const d = Math.min(.05, to-q); q += d; SV.follow(S, p, q, d); } }; let ph = p.phase || 0; if (p.beat){ run(p.beat[0], 0); ph = (((p.beat[1]-S.phase)%1)+1)%1; } run(t, ph); },
  fly(D, t, p){ const s = p.s || 1, mid = (D.way && D.way.mid || 4.6)*s, at = DR.pth(p.K, t), y = SV.yaw(p, t), m = SV.mv(p, t), n = SV.now(p, t).s, fl = !SV.ground[n]; if (!D.sv && D.ready) SV.rig(D); const S = D.sv || {t:-1, lev:1}, cut = S.id !== p.id || t < S.t-1e-4 || t-S.t > .35;
    if (D.ready){ S.cut = cut; S.dt = cut ? 0 : t-S.t; if (cut) SV.restart(S, p, t); else SV.follow(S, p, t, S.dt); S.id = p.id; S.t = t; }
    const k = fl ? cl((t - SV.now(p, t).t0)/.4 + (SV.now(p, t).i ? 0 : 1)) : 0;
    D.inner.position.y = -mid; D.g.position.copy(at).y += mid - (S.drop || 0)*s; const tip = D.way && D.way.tip && D.way.tip(m, .2+.8*cl((S.lev-.25)/.75)), hold = SV.now(p, t).s === 'TAKEOFF' ? .2 : 1;
    D.g.rotation.set(n === 'DEATH' ? 0 : -(tip ? tip[0]*hold : cl(m.climb*1.75, -32, 24)*S.lev)/57.3*k*(p.pitch ?? 1), y, (tip ? tip[1] : cl(-m.turn*.375, -25, 25)*.5)/57.3*k*(n === 'DEATH' ? 0 : 1) + (p.roll ? p.roll(t) : 0), 'YXZ'); D.pt = at; D.c = D.g.position.clone(); if (D.ready) SV.act(D, t, p); D.g.updateMatrixWorld(true); return at; },
  act(D, t, p){ const S = D.sv, P = S.pose, n = SV.now(p, t), dt = S.dt; P.fill(0); D.cur = n.s; let show;
    const once = (c, then) => n.in < SV.clip(D, c).len ? (SV.lay(D, c, n.in, 1), c) : (SV.lay(D, then, t, 1, false, true), then), loop = c => (SV.lay(D, c, t, 1, false, true), c), held = c => (SV.lay(D, c, p.age ? p.age(t) : t-n.t0, 1), c);
    const flight = () => { const g = S.glide*(1-S.hang)*(1-S.dive), b = Math.max(0, 1-g-S.dive), h = b*S.hang, go = b-h, ti = go*(p.spent || 0), wing = (c, w) => SV.lay(D, c, S.phase*SV.clip(D, c).len, w); wing('fly', go-ti); wing('fly_tired', ti); wing('hover', h); SV.lay(D, 'glide', t, g, false, true); SV.lay(D, 'dive', t, S.dive, false, true); return 'flight'; };
    switch (n.s){ case 'DEATH': show = held('death'); break; case 'REBORN': show = held('resummon'); break; case 'LAND': show = once('land','perch_idle'); break; case 'TAKEOFF': show = n.in < (S.way.rise || 2.2) ? once('takeoff','fly') : flight(); break; case 'REST': show = n.i && p.st[n.i-1][1] === 'REST_WATCH' ? loop('rest_curled') : once('lie_down','rest_curled'); break; case 'WAKE': show = once('wake_up','perch_idle'); break;
      case 'REST_WATCH': show = loop('rest_watch'); break; case 'ALERT': show = loop('alert'); break; case 'WARN': show = loop('warn'); break; case 'PERCH': case 'BREATH': case 'ROAR': show = loop('perch_idle'); break; default: show = flight(); }
    // another move than last frame's: the difference, and the speed it had, is carried over and dies away, first in the trunk and last at the tail's end
    const N = P.length, T = 2*Math.PI, turned = !S.cut && show !== S.shown; S.shown = show;
    for (let i=0;i<N;i++){ const rot = i%9 < 3; if (S.cut) S.off[i] = S.offV[i] = 0; else if (turned){ let d = S.base[i]-P[i]; if (rot){ const w = T*Math.round(d/T); d -= w; S.base[i] -= w; S.spr[i] -= w; } S.off[i] = d; S.offV[i] = S.baseV[i]; }
      if (dt > 0 && (S.off[i] || S.offV[i])){ const w = 1.678/S.feel[i/9|0][0], e = Math.exp(-w*dt), j = S.offV[i]+w*S.off[i]; S.off[i] = (S.off[i]+j*dt)*e; S.offV[i] = (S.offV[i]-w*j*dt)*e; } const v = P[i]+S.off[i]; S.baseV[i] = S.cut ? 0 : dt > 0 ? (v-S.base[i])/dt : S.baseV[i]; S.base[i] = P[i] = v; }
    // laid over it: leans, gathering, the mending light, one-shots, and breath for as long as it breathes
    if (!SV.ground[n.s] && n.s !== 'DEATH'){ SV.lay(D, S.bank < 0 ? 'bank_left' : 'bank_right', 0, Math.abs(S.bank), true); SV.lay(D, S.lift > 0 ? 'climb' : 'sink', 0, Math.abs(S.lift)*(1-S.dive), true); }
    if (n.s !== 'DEATH'){ SV.lay(D, 'gather', t, S.ga*Math.min(1, (p.gather ? p.gather(t) : 0)*1.15), true, true); SV.lay(D, 'crystal_heal', t, S.he, true, true); }
    const O = (p.calls || []).slice(); p.st.forEach(([a, s], i) => { const was = i && p.st[i-1][1], b = p.st[i+1] ? p.st[i+1][0] : 1e9; if (s === 'HANG' && (was === 'FLY' || was === 'CHARGE')) O.push([a,'brake']); if (s === 'ROAR') O.push([a,'roar']); if (s === 'ALERT' && i) O.push([a,'notice']);
      if (s === 'BREATH'){ const h = a+1.2; O.push([a,'breath',1,Math.min(h, b)]); if (t > h) SV.lay(D, 'breath_hold', t-h, (1-Math.exp(-7*(Math.min(t, b)-h)))*Math.exp(-7*Math.max(0, t-b)), true, true); } });
    for (const [a, c, k=1, end=1e9] of O){ const u = t-a, l = SV.clip(D, c).len; if (u < 0 || u >= l) continue; SV.lay(D, c, u, k*Math.min(1, u/.05)*Math.min(1, (l-u)/.12)*(S.way.gently ? 1-SV.ramp(0, .45, t-end) : Math.exp(-7*Math.max(0, t-end))), true); }
    if (S.way.twitch && n.s !== 'DEATH') S.way.twitch.forEach(([b, x, deg], j) => { const q = 1.6 + j*.37, u = t/q + j*.61, h = Math.floor(u), v = (u-h)*q; if (S.at[b] !== undefined && v < .3 && hn(h, j, 9) > .45) P[S.at[b]*9+x] += Math.sin(v/.3*Math.PI)*deg/57.3*(hn(h, j, 4) > .5 ? 1 : -1); });
    // what is loose hangs on springs, a little late and a little past
    const steps = Math.max(1, Math.ceil(dt/.008)), h = dt/steps, B = S.out; B.set(P); for (let b=0;b<S.feel.length;b++){ const [, f, z] = S.feel[b]; if (!f) continue; const w = T*f, d = 2*z*w; for (let i=b*9;i<b*9+3;i++){ if (S.cut){ S.spr[i] = P[i]; S.sprV[i] = 0; continue; } let x = S.spr[i], v = S.sprV[i]; for (let q=0;q<steps;q++){ v += (w*w*(P[i]-x)-d*v)*h; x += v*h; } S.spr[i] = B[i] = x; S.sprV[i] = v; } }
    const [ev, bd] = S.way.blink || [4.7,.15], bl = (t+1.3)%ev, shut = n.s === 'REST' || n.s === 'DEATH' || SV.ground[n.s] && n.s === 'ALERT' ? 0 : cl(1-Math.abs(bl-bd)/bd);
    S.names.forEach((b, j) => { const g = D.M.bones[b], r = D.M.rest[b], i = j*9, k = r.s ? r.s.x : 1, m = v => k*Math.max(1e-4, 1+v); g.rotation.set(r.r.x+B[i], r.r.y+B[i+1], r.r.z+B[i+2], r.r.order); g.position.set(r.p.x+B[i+3], r.p.y+B[i+4], r.p.z+B[i+5]); g.scale.set(m(B[i+6]), m(B[i+7])*(b.startsWith('eye_') ? 1-.9*shut : 1), m(B[i+8])); });
    // the light in its lines swells as it gathers itself
    const gl = 1 + 1.1*S.ga*(p.gather ? p.gather(t) : 0); for (const m of D.mats) if (m.emissiveMap){ if (m.userData.e0 === undefined) m.userData.e0 = m.emissiveIntensity; m.emissiveIntensity = m.userData.e0*gl; } },
  // its long neck carries its gaze: shares down the neck, no farther round than it can turn, late and a little past. at null: straight ahead
  look(D, at, k=1){ const S = D.sv; if (!D.ready) return; let y = 0, q = 0; if (at){ const h = D.wpos('head'), d = at.clone().sub(h); y = DR.ang(Math.atan2(d.x, d.z) - D.g.rotation.y); if (Math.abs(y) > 2.6) y = 0; else q = Math.atan2(d.y, Math.hypot(d.x, d.z)); } const W = S.way; y = cl(y, -W.far[0], W.far[0])*k; q = cl(q, -W.far[1], W.far[1])*k;
    if (S.cut || S.gy === undefined){ S.gy = y; S.gp = q; S.gyv = S.gpv = 0; } else { const w = 6.283*W.quick, st = Math.max(1, Math.ceil(S.dt/.01)), h = S.dt/st; for (let i=0;i<st;i++){ S.gyv += (w*w*(y-S.gy)-1.5*w*S.gyv)*h; S.gy += S.gyv*h; S.gpv += (w*w*(q-S.gp)-1.5*w*S.gpv)*h; S.gp += S.gpv*h; } }
    const sh = W.neck || [.15,.2,.25], sp = W.nod || sh; for (const [n, f, q] of [['neck_2',sh[0],sp[0]],['neck_3',sh[1],sp[1]],['neck_4',sh[2],sp[2]],['head',W.gaze,W.nodHead ?? W.gaze]]){ const b = D.bone(n); b.rotation.y += S.gy*f; b.rotation.x += S.gp*q; } D.g.updateMatrixWorld(true); },
  // red for a moment at each blow it takes; hurt and a flinch to one side are the clips the game lays on with it
  sore(D, t, T){ let k = 0; for (const a of T) if (t >= a && t < a+.45) k = Math.max(k, 1-(t-a)/.45); if (D.mats) D.mats.forEach(m => m.color.setRGB(1, 1-.62*k, 1-.62*k)); },
  hit:T => T.flatMap((a, i) => [[a,'hurt', i && a-T[i-1] < .4 ? .55 : 1],[a, i%2 ? 'flinch_right' : 'flinch_left', i && a-T[i-1] < .4 ? .55 : 1]]),
  // where its breath leaves it, its head, its heart and the player, for the light, the dust and the camera
  heads(X, D){ const W = D.way || SV.WAY; if (D.ready && W.mouth){ X.hd = D.bone('head').localToWorld(V3(...W.eye)); X.jw = D.bone('jaw').localToWorld(V3(...W.mouth[0])).lerp(D.bone('head').localToWorld(V3(...W.mouth[1])), .5); X.ct = D.wpos('chest').addScaledVector(fwd(D), .2); }
    else if (D.ready){ X.hd = D.bone('head').localToWorld(V3(0,-1,-14)); X.jw = D.bone('jaw').localToWorld(V3(0,1,-15)).lerp(D.bone('head').localToWorld(V3(0,-3,-29)), .5); X.ct = D.wpos(D.bone('heart') ? 'heart' : 'chest').addScaledVector(fwd(D), .2); } else X.hd = X.jw = X.ct = D.c.clone(); X.pc = X.P.on.clone().add(V3(0,1.25,0)); },
};
window.TR.SV = SV; // the Veilwing flies in other creatures' trailers too
trailer('cluster-dragon', {...AIR, title:'Eyrie Sovereign', dur:29.4, biome:'chorus_grove', haze:'#587ab4', hazeK:.8, top:'#16244c', still:20.7, fog:[40,170], amb:.44, bounce:'#a89a86', key:.58, rim:1.15, rimCol:'#9fd0ff', fill:.36, slow:[[2.75,3.15,.45],[13.45,13.75,.35]],
  set(X){
    // the nest: a low broken rim round a burnt hollow, open to the south, burn fans thrown out from it
    X.land(31, (x,z,d,n) => { const v = SET.vein(x, z, 5, 5), a = Math.atan2(z, x), fan = SET.vein(a*6+40, d*.16, 8, 1.4), open = z > -2 && Math.abs(x) < z*1.2+4.2; let h = d < 4.6 ? 2 : d < 7 ? (open ? 1.6 : 2.4 + hn(x>>1,z>>1,7)*2.2) : d < 12 ? Math.max(0, 1.9-(d-7)*.5) : Math.max(0,(v-.5)*4)*cl((d-13)/5); if (z > 6 && x > -12 && x < 15 && d > 9) h = 0; if (d > 28) h -= 1;
      return {h, b:d < 3.4 ? (n > .6 ? 'crusted_end_stone' : 'scorched_end_stone') : d < 6.5 ? (n > .5 ? 'scorched_end_stone' : 'crusted_end_stone') : d < 17 && fan > .66 ? (d < 11 ? 'scorched_end_stone' : 'crusted_end_stone') : v > .9 && d > 15 ? 'worn_end_stone' : 'end_stone'}; }, {deep:9});
    X.put(0, 2, 0, 'bedrock'); SET.far(X, [[-46,-6,-50,9],[52,4,-58,11],[10,-14,-78,14],[-20,-10,70,11]]);
    X.cr = [[15,-11,15],[-14,-12,19],[-19,7,13],[1,-20,24],[24,12,17],[-11,24,21]].map(([x,z,h]) => SET.tower(X, x, z, h));
    SET.strew(X, [['breathbloom',9],['chorus_litter',10],['domain_coral',6]], 27, {clear:(x,z) => Math.hypot(x,z) < 16});
    X.D = X.mob('cluster-dragon'); X.D.still = true; X.P = X.player(); X.sw = X.P.hold('sword', .05); X.heal = X.beam('#ff9af0', .16); X.heal2 = X.beam('#ffffff', .06);
    X.glow = X.lamp(V3(), '#3a96ff', 0, 20); X.chest = X.lamp(V3(), '#aef6ff', 0, 12); X.sh = X.shaft(V3(0,8,0), V3(0,0,8), 2.6, '#5fe8f0', 0); DF.kit(X);
  },
  upd(t, X){
    DF.quiet(X); X.cr.forEach(c => c.visible = true); if (X.sw) X.sw.visible = true;
    const D = X.D, P = X.P, C = V3(6,0,14), dir = V3(.524,0,.852), side = V3(.852,0,-.524), RO = C.clone().addScaledVector(side, 5), RO2 = RO.clone().addScaledVector(side, 2.6);
    X.F = [[0,30,30,62],[1.9,10.5,12,23],[2.9,2.6,4.2,13.4],[3.6,0,5,2],[4.4,-3,9,-8],[5.1,-7.4,11,-16.4],[5.9,-4.4,15,-29],[6.8,8,17,-31],[7.6,20,15,-19],[8.4,25,13,-6]];
    const H = [[7.6,-6,14.6,0],[10.4,-28,16.2,-1.5]], W = [[10.4,-5.6,5,-12],[12.3,-6,7.6,-13],[12.45,-5.6,7,-12],[13.02,-2.4,1.2,.3],[13.6,6,-1.4,14],[14.2,14,1.4,27],[15,21,11,41],[15.8,24,19,58]], L = [[15.3,-6.4,12.4,-18],[15.9,-3,10.6,-8.6],[16.5,-.3,8.6,-1.8],[16.85,0,7.1,-.7],[17.6,0,2,-.6],[25.9,0,2,-.6],[26.7,0,4.6,0],[27.6,1.2,5.2,7],[28.6,2.8,4.6,23],[30,5,8,46]];
    SV.fly(D, t, t < 7.6 ? {id:'1a', K:X.F, st:[[0,'FLY']], calls:[[4.5,'look_back']], beat:[2.9,.2]} : t < 10.4 ? {id:'1b', K:H, st:[[7.6,'FLY']], heal:() => true} : t < 15.3 ? {id:'1c', K:W, face:[[10.4,.55],[12.6,.55],[13,null]], st:[[10.4,'HANG'],[12.42,'CHARGE'],[14.1,'FLY']], gather:t => t < 12.42 ? seg(t,10.9,12.35) : 0}
      : {id:'1d', K:L, face:[[15.3,null],[16.1,null],[17,.12],[26.7,.12],[27.3,null]], st:[[15.3,'FLY'],[15.6,'HANG'],[16.7,'LAND'],[19.1,'ALERT'],[19.7,'ROAR'],[21.7,'BREATH'],[25.3,'TAKEOFF']]}); D.hurt(0);
    // the player
    const step = [[0,4,0,21],[1.7,3.2,0,16.4],[2.1,3.1,0,15.8]], b = P.parts; P.hurt(0);
    if (t < 7.6) DR.go(P, X, step, t); else if (DR.roll(P, t, 13.3, C, RO, .62)); else if (DR.thrown(P, t, 13.92, RO, RO2, -.98, {h:1.1, air:.55, lie:.45, up:.8})); else if (t < 15.3) DR.go(P, X, [[7.6,4,0,17],[10.4,7,0,16],[11.4,6,0,14],[13.32,6,0,14],[13.33,RO2.x,0,RO2.z],[15.8,RO2.x,0,RO2.z]], t, {face:t < 13.7 ? D.c : V3(20,0,40)});
    else DR.go(P, X, [[15.8,4.6,0,14.4],[18.6,3.2,0,12.6],[22.6,3.2,0,12.6],[24.1,12,0,10.4],[25.05,14.6,0,8.6],[25.1,15,0,8.5],[25.11,-1.6,0,11],[30,-1.6,0,11]], t, {face:D.c});
    X.pc = P.on.clone().add(V3(0,1.25,0));
    // where it looks: the player, then into the lens
    X.roarAt = V3(2.6,9,9.6); const cam = X.roarAt.clone().add(V3(-.4,.8,0)), aim = X.aim = V3(DR.num([[21.7,2.6],[22.6,2.8],[24.8,8.5]], t), .3, DR.num([[21.7,10.4],[22.6,10.8],[24.8,10.2]], t));
    SV.heads(X, D); SV.look(D, t < 3.7 ? X.pc : t < 7.6 ? null : t < 13 ? X.pc : t < 17.6 ? null : t < 19.5 ? X.pc : t < 21.6 ? cam : t < 25.2 ? aim : t < 27 ? X.pc : null); SV.heads(X, D); X.ch = X.ct; const jw = X.jw;
    if (!(t > 13.32 && t < 14.02)){ P.look(t < 1.5 ? V3(3,2.4,6) : t > 22 && t < 25 ? X.hd : D.c, 1); if (t > 1.7 && t < 4.4 || t > 11 && t < 13.3 || t > 17.2 && t < 22.5 || t > 25.9) DR.brace(P, t > 25.9 ? seg(t,25.9,26.3) : .7); if (t > 25.9) DR.sneak(P, seg(t,26,26.4)*(1-seg(t,28.6,29.2))); }
    // the crystal's beam
    const c = X.cr[1].heart, k = seg(t,7.7,8.1)*(1-seg(t,10,10.35)); X.heal.visible = X.heal2.visible = false; if (k > .02){ X.heal.set(c, X.ch, k*(.5+.15*Math.sin(t*22))); X.heal2.set(c, X.ch, k*.85); X.pour('heal', 40, n => X.emit('end_rod', c.clone().lerp(X.ch, Math.random()), {n, r:.35, v:[0,.4,0], sp:.5, life:.6, size:.34, col:'#ffb8f4'})); X.pour('mend', 18, n => X.emit('end_rod', X.ch, {n, r:1.8, v:[0,.6,0], sp:.6, life:.7, size:.3, col:'#ffd0fa'})); }
    // its heart brightens; motes are drawn in
    const hv = t > 11 && t < 14 ? seg(t,11.1,12.4)*(1-seg(t,13.6,14)) : 0; X.chest.position.copy(X.ch).addScaledVector(fwd(D), 1.6); X.chest.intensity = hv*1.6 + (t > 21.7 && t < 25.3 ? seg(t,21.8,22.6)*(1-seg(t,25,25.3))*1.4 : 0) + k*.6; X.chest.color.set(k > .02 ? '#ff9af0' : '#aef6ff');
    if (hv > .05 && t < 12.5) X.pour('draw', 46, n => { for (let i=0;i<n;i++){ const o = V3(Math.random()-.5, Math.random()-.5, Math.random()-.5).normalize().multiplyScalar(2.6); X.emit('end_rod', X.ch.clone().add(o), {n:1, r:0, v:o.clone().multiplyScalar(-2.4).toArray(), sp:0, drag:.4, life:.9, size:.22, col:'#aef6ff'}); } });
    if (t > 13 && t < 14.4) X.pour('wake', 46, n => X.emit('poof', V3(D.pt.x, .4, D.pt.z), {n, flat:true, r:2.4, v:[0,1.2,0], sp:5, size:1.1, life:1, col:'#cfcaa6', add:false, op:.5, grow:.8}));
    // breath: it draws in, its jaws fill and spill over, then it pours and follows him
    const br = t > 22.75 && t < 25.05, pre = seg(t,21.8,22.7)*(1-seg(t,24.9,25.3)); if (br) X.glow.position.copy(aim).y = 3; else X.glow.position.copy(jw); X.glow.intensity = pre*(br ? 1.1 + Math.sin(t*31)*.2 : 1.5);
    X.sh.visible = br; if (br) X.sh.set(jw, aim.clone().add(V3(0,-.4,0)), t < 23.5 ? .9 : 1); if (t > 21.9 && t < 22.75){ DF.drip(X, 'drip', jw, 30); DF.hold(X, X.balls[0], jw, seg(t,21.9,22.65)*1.1); }
    if (t > 21.75 && t < 22.6) X.pour('sip', 34, n => { for (let i=0;i<n;i++){ const o = V3(Math.random()-.5, Math.random()-.3, Math.random()-.5).normalize().multiplyScalar(2.4); X.emit('dragon_breath', jw.clone().add(o), {n:1, r:0, v:o.multiplyScalar(-2).toArray(), sp:0, drag:.3, life:.7, size:.3, col:'#7ff4ff', op:.7}); } });
    if (br){ const d = aim.clone().sub(jw); X.breath('b', jw, d.normalize(), {rate:70, speed:19, wide:1.7, size:.75, life:.8, drag:.25, col:'#45d2dc'}); X.pour('pool', 26, n => X.emit('dragon_breath', aim, {n, flat:true, r:2, v:[0,.5,0], sp:3, life:1.5, size:.8, col:'#3fb8c8', op:.4, grow:.8})); X.shake(.22); } else if (t >= 25.05 && t < 28) X.pour('pool', 10, n => X.emit('dragon_breath', V3(8,.3,12), {n, flat:true, r:4, v:[0,.4,0], sp:.6, life:1.6, size:.7, col:'#3fb8c8', op:.35}));
    if (t > 20.35 && t < 21.2) X.pour('roar', 26, n => X.emit('dragon_breath', jw, {n, r:.4, v:cam.clone().sub(jw).normalize().multiplyScalar(9).toArray(), sp:2.2, life:.9, size:.32, col:'#6fe0ea', op:.45}));
    if (t > 25.9 && t < 27.2) X.pour('lift', 40, n => X.emit('poof', V3(D.pt.x, 2.2, D.pt.z+1), {n, flat:true, r:2.5, v:[0,.8,0], sp:9, size:1.1, life:1, col:'#cfcaa6', add:false, op:.45, grow:.8}));
  },
  shots:DR.shots([
    [0, {on:X => X.pc, a:[168,1,6.4], b:[196,-3,3.6], fov:50, follow:20, hand:2}],
    [2.45, {at:X => V3(4.4,.75,18.6), on:X => X.D.c.clone().lerp(X.pc, seg(X.t,3.5,4.4)*.2), fov:74, fov2:62, follow:9, dy:-1, hand:3, focus:X => X.D.c}],
    [4.35, {at:(X,t) => DR.pth(X.F, t-.82).add(V3(0,8.6,0)), on:X => X.D.c, fov:66, roll:-10, roll2:12, follow:14, hand:3}],
    [7.6, {at:(X,t,u) => X.cr[1].heart.clone().add(V3(-2.2+u*.8,.1,-3.6)), on:X => X.D.c.clone().lerp(X.cr[1].heart, .2).add(V3(-1.5,0,0)), fov:58, focus:(X,t) => X.cr[1].heart.clone().lerp(X.D.c, seg(t,8.1,8.7)), dof:1.6}],
    [10.4, {on:X => X.ch.clone().lerp(X.hd,.45), a:[2,-20,11], b:[16,-13,6.4], fov:48, follow:12, hand:2}],
    [12.8, {at:(X,t) => V3(6,0,14).add(V3(.524,0,.852).multiplyScalar(4.4)).add(V3(-.852*1.5,1.15,.524*1.5)), on:X => X.D.c.clone().lerp(X.pc,.38), fov:42, fov2:78, follow:16, hand:3, focus:X => X.D.c, dof:.5}],
    [14.05, {at:(X,t,u) => V3(9.8,.7,5.4).add(V3(0,u*.5,0)), on:X => X.pc.clone().lerp(X.D.c,.16).add(V3(0,.8,0)), fov:56, follow:12, hand:2.4, dof:.35, focus:X => X.pc}],
    [15.3, {at:(X,t,u) => V3(5.6-u*1.2,3+u*.2,13.4), on:X => X.D.c.clone().add(V3(0,-.4,1)), fov:70, fov2:60, follow:10, hand:2.4}],
    [18.95, {at:(X,t,u) => X.roarAt.clone().add(V3(0,0,-u*1.1)), on:X => X.jw.clone().add(V3(0,.3,0)), fov:48, fov2:43, follow:7, hand:2}],
    [21.7, {at:(X,t,u) => V3(9.4+u*.8,1.5,16.6), on:X => X.hd.clone().lerp(X.pc,.45), fov:58, follow:7, hand:2, dof:.4, focus:X => X.hd}],
    [23.7, {on:X => X.hd, a:[74,-13,7.4], b:[58,-16,6.6], fov:56, follow:9, hand:2, dy:-.5}],
    [25.1, {at:(X,t,u) => V3(3.6,3,15.4), on:X => X.D.c.clone().lerp(X.pc,.2*(1-seg(X.t,26.2,27))), fov:66, fov2:78, follow:10, hand:2.6, dof:.3}]]),
  caps:[[4.5,'Every Eyrie has its dragon.'],[7.8,'While a crystal stands, it mends.'],[10.8,'Its heart brightens before a charge.'],[12.7,'Get out of its way.'],[14.8,''],[19.9,'Its death opens the sky.'],[21.8,'It draws breath on its perch. Keep moving.'],[25.4,'']],
  cues:[[.9,X => X.snd('cluster_dragon/growl',.55,.85)],[2.7,X => { X.snd('cluster_dragon/flap'); X.shake(1.3); DR.dust(X, V3(3,.2,15), 34, 9, .8); }],[3.7,X => X.snd('cluster_dragon/flap',.8)],[5,X => X.snd('cluster_dragon/flap',.8)],[6.4,X => X.snd('cluster_dragon/flap',.7)],[8.2,X => X.snd('cluster_dragon/growl',.6)],[10.5,X => X.snd('cluster_dragon/flap',.8)],[11.1,X => X.snd('cluster_dragon/growl')],
    [12.5,X => X.snd('cluster_dragon/flap')],[13.5,X => { X.snd('cluster_dragon/flap',1,.85); X.shake(2.2); DR.dust(X, V3(6,.2,14), 44, 9, 1.2); X.bits('end_stone', V3(5,.3,13), 16, {sp:8, up:5}); }],[14.6,X => X.snd('cluster_dragon/flap',.7)],
    [15.9,X => X.snd('cluster_dragon/flap')],[16.7,X => { X.snd('cluster_dragon/flap',1,.9); DR.dust(X, V3(0,2.2,0), 26, 10, 1); }],[17.6,X => { X.snd('cluster_dragon/growl',.9,.8); X.shake(2.2); DR.dust(X, V3(0,2.2,-1.6), 50, 10, 1.3); X.bits('scorched_end_stone', V3(1,2.3,.6), 14, {sp:7, up:6}); }],[17.9,X => { X.shake(2.6); DR.dust(X, V3(0,2.2,1.4), 50, 11, 1.4); X.bits('scorched_end_stone', V3(1.2,2.3,1.6), 16, {sp:7, up:6}); X.bits('end_stone', V3(-1.2,2.3,1.6), 14, {sp:7, up:6}); }],
    [19.75,X => X.snd('cluster_dragon/roar')],[20.35,X => X.shake(1.5)],...[20.6,20.85,21.1].map(a => [a, X => X.shake(1.2)]),[22.7,X => { X.snd('cluster_dragon/shoot'); X.shake(1); }],[25.9,X => { X.snd('cluster_dragon/flap',1,.9); X.shake(1.4); DR.dust(X, V3(0,2.2,0), 40, 11, 1.2); }],[27.3,X => { X.snd('cluster_dragon/flap',1,.9); X.shake(1); }],[28.4,X => { X.snd('cluster_dragon/flap',1,.85); X.shake(1.4); }]],
  more:[
  // ---- left alone: it sleeps, gets up to watch whoever comes in sight, warns off whoever comes near; at peace it preens and sheds a scale; the scale is on its nest
  {dur:21.5, slow:[[19.35,19.6,.5]], uses:X => [X.D, X.P],
  set(X){ X.scale = window.WK.itemModel('dragon-scale', .06); X.scale.visible = false; X.s.add(X.scale); },
  upd(t, X){ const D = X.D, P = X.P, N = [0,2,-.6], b = P.parts, k = t < 11.3 ? 0 : t < 16.7 ? 1 : 2; DF.quiet(X); DF.cut(X, 'a'+k); X.cr.forEach(c => c.visible = true); D.hurt(0); P.hurt(0);
    SV.fly(D, t, k === 0 ? {id:'a0', K:[[0,...N]], face:[[0,.12]], st:[[0,'REST'],[2.6,'WAKE'],[6,'PERCH'],[7.9,'WARN']], calls:[[-.5,'dream'],[7.95,'perch_roar']]} : {id:'a1', K:[[0,...N]], face:[[0,.12]], st:[[11,'PERCH'],[17,'WARN'],[19.85,'ROAR']], calls:[[10.5,'preen'],[14.1,'shed_scale'],[17.75,'stamp'],[19,'snap']]}); SV.heads(X, D);
    const land = 15.75, fall = cl((t-15.05)/(land-15.05)), S1 = V3(2.5,2.3,4.6); if (D.ready && t < 15.1){ X.scp0 = D.wpos('shed_scale').add(V3(.5,0,.2)); } const S0 = X.scp0 || V3(1.4,5.4,-.4); X.scale.visible = t > 15.05 && t < 19.65; X.scp = S0.clone().lerp(S1, fall); X.scp.y = lerp(S0.y, S1.y, fall*fall) + (t > land ? Math.sin(t*2.2)*.06 : Math.sin(fall*9)*.2); X.scp.x += Math.sin(fall*7)*.5*(1-fall); X.scale.position.copy(X.scp); X.scale.rotation.y = t*2.6;
    if (k === 0) DR.go(P, X, [[0,13,0,24.6],[1.6,13,0,24.6],[4.6,8.4,0,20],[6.2,8,0,19.4],[7.7,6,0,14.4],[8.5,6,0,14.4],[10.4,8,0,18.8],[11.3,8.4,0,19.6]], t, {face:D.c, back:t > 8.4});
    else DR.go(P, X, [[11.3,9.4,0,17.4],[15.6,9.4,0,17.4],[17.2,7.4,0,13.2],[17.7,7.2,0,12.8],[18.65,7.2,0,12.8],[19.5,3.7,0,6.6],[20.4,3.6,0,6.4],[21.2,5.2,0,11],[21.6,6,0,13.4]], t, {face:X.scp}); SV.heads(X, D);
    if (k && t < 20.45){ DR.sneak(P, 1); P.look(t > 19.2 && t < 19.6 ? X.scp : t > 15 && t < 16.4 ? X.scp : X.hd); if (t > 19.4 && t < 19.95) b.right_arm.rotation.x = -1.2*Math.sin((t-19.4)/.55*Math.PI); } else P.look(X.hd, k ? .6 : 1); if (t > 8.1 && t < 11) DR.brace(P, seg(t,8.1,8.4));
    // it never takes its eyes off him
    SV.look(D, k === 0 ? (t < 3.2 ? null : X.pc) : t < 14.6 ? null : t < 16.7 ? X.scp : X.pc); SV.heads(X, D);
    if (t < 2.7 && (t+.6)%1.5 < .5) X.pour('zz', 14, n => X.emit('poof', X.jw, {n, r:.2, v:[.5,.5,1.3], sp:.3, life:1.2, size:.4, col:'#a9c8e8', add:false, op:.4, grow:1.2}));
    if (t > 8.85 && t < 10.2) X.pour('grl', 16, n => X.emit('dragon_breath', X.jw, {n, r:.35, v:X.pc.clone().sub(X.jw).normalize().multiplyScalar(4).toArray(), sp:1, life:.8, size:.3, col:'#6fe0ea', op:.4}));
    if (t > 20.48 && t < 21.3) X.pour('roar', 34, n => X.emit('dragon_breath', X.jw, {n, r:.4, v:X.pc.clone().sub(X.jw).normalize().multiplyScalar(10).toArray(), sp:2.4, life:.8, size:.34, col:'#6fe0ea', op:.4})); },
  shots:DR.shots([
    [0, {on:X => X.hd.clone().add(V3(0,.3,0)), a:[24,14,7.6], b:[50,10,6], fov:46, follow:4, dof:1.2}],
    [3.75, {at:(X,t,u) => V3(11.6-u*.6,2,24.6-u*.8), on:X => X.pc.clone().lerp(X.D.c,.62), fov:40, fov2:36, follow:5, hand:1.6, dof:.6, focus:X => X.D.c}],
    [5.1, {on:X => X.hd, a:[34,-10,7.8], b:[52,-14,6.8], fov:50, follow:6, hand:1.6}],
    [7.15, {at:(X,t,u) => V3(10.6-u*.6,1.3,17-u*.4), on:X => DF.two(V3(10.4,1.3,16.8), X.pc, X.hd, .6), fov:66, fov2:60, follow:7, hand:2, dof:.4}],
    [9.3, {at:(X,t,u) => X.hd.clone().add(V3(-3.1-u*.3,1.9,-2)), on:X => X.pc.clone().lerp(X.hd,.45), fov:66, follow:7, hand:2, dof:.4, focus:X => X.pc}],
    [11.3, {at:(X,t,u) => V3(8-u*.8,6.2,-1.6+u*1.6), on:X => X.hd.clone().lerp(X.D.c,.25), fov:54, fov2:48, follow:5}],
    [14, {at:(X,t,u) => V3(6.4,3.3+u*.2,8.4), on:X => X.scp.clone().lerp(X.D.c,.45), fov:68, fov2:60, follow:9, focus:X => X.scp, dof:.8}],
    [16.7, {at:(X,t,u) => V3(10.6-u*1.4,1.5,16.8-u*1.2), on:X => X.pc.clone().lerp(X.hd,.48), fov:62, follow:6, hand:1.6, dof:.4}],
    [18.85, {at:(X,t,u) => V3(6.6+u*1.4,2.9-u*.5,9.2+u*2.6), on:X => X.hd.clone().lerp(X.pc,.36), fov:62, fov2:58, follow:10, hand:3, dof:.4}]]),
  caps:[[.3,'Left in peace, it sleeps on its nest.'],[2.9,'Seen within 48 blocks, it gets up to watch you.'],[7.9,'Within 16, it growls. Back off and it lets you be.'],[11.8,''],[14.2,'Now and then it sheds a scale.'],[16.8,''],[20.2,'Step on its nest and it attacks.']],
  cues:[[.3,X => X.snd('cluster_dragon/breath',.7)],[2.7,X => X.snd('cluster_dragon/murmur',.8)],[4.9,X => X.snd('cluster_dragon/shift',.8)],[8,X => { X.snd('cluster_dragon/growl'); X.shake(.4); }],[8.9,X => X.shake(.8)],[9.3,X => X.shake(.6)],[10.3,X => { X.snd('cluster_dragon/shift',.8,.8); X.shake(1); DR.dust(X, V3(0,2.2,1.4), 24, 8, 1); }],[11.7,X => X.snd('cluster_dragon/breath',.7)],[14.2,X => X.snd('cluster_dragon/fidget',.8)],[17.1,X => X.snd('cluster_dragon/growl',.8,.95)],[18.47,X => { X.shake(2); X.snd('cluster_dragon/shift',1,.7); DR.dust(X, V3(0,2.2,1.6), 44, 10, 1.2); X.bits('scorched_end_stone', V3(1,2.3,1.6), 14, {sp:6, up:5}); }],[19.48,X => { X.snd('cluster_dragon/growl',.8,1.2); X.shake(.8); }],[19.9,X => { X.snd('cluster_dragon/roar'); }],[20.5,X => X.shake(1.6)],[20.9,X => X.shake(1.4)]]},

  // ---- while its towers stand: fire from the air, lightning, the climb, the crystal, and what the crystals do to fliers
  {dur:16.2, slow:[[2.5,2.8,.5],[15.05,15.3,.45]], uses:X => [X.D, X.P],
  set(X){ X.G = X.player('#d0b03d'); X.wings = window.WK.mobG('elytra', {clip:'glide'}); X.G.g.add(X.wings); X.lad = [...Array(14)].map((_, i) => X.blk('ladder', -16, i+.5, 7, {ry:Math.PI/2})); X.anc = X.blk('chain_anchor', -18, 14.5, 8, {}); X.arrow = window.WK.itemModel('nw-arrow', .06); X.s.add(X.arrow);
    const bow = X.bow = new TH.Group(); [[0,.0,.12,.5],[.0,.33,.02,.26],[0,-.33,.02,.26]].forEach(([x,y,z,h], i) => { const m = new TH.Mesh(new TH.BoxGeometry(.07,h,.07), new TH.MeshLambertMaterial({color:'#6b4a2a'})); m.position.set(x,y,z); m.rotation.x = i ? (i === 1 ? -.7 : .7) : 0; bow.add(m); }); bow.position.set(0,-.62,.12); bow.rotation.x = Math.PI/2; X.P.parts.left_arm.add(bow); bow.visible = false; X.wc = DF.chain(X, 44); },
  upd(t, X){ const D = X.D, P = X.P, G = X.G, b = P.parts; X.wc.visible = false; const seg1 = t < 4.1 ? 0 : t < 7.7 ? 1 : t < 13 ? 2 : 3; DF.quiet(X); DF.cut(X, 'b'+seg1+(t > 10.6)); X.cr.forEach((c, i) => c.visible = !(i === 2 && seg1 >= 2 || i === 1 && t > 12.05)); X.lad.concat(X.anc).forEach(m => m.visible = seg1 >= 1); X.anc.visible = seg1 >= 2; D.hurt(0); P.hurt(0); X.sw.visible = seg1 !== 2; X.bow.visible = t > 10.6 && seg1 === 2; X.arrow.visible = false; G.g.visible = seg1 === 3; P.g.visible = seg1 < 3; const ball = X.balls[0];
    if (seg1 === 0){ // the strafe: it lines up, breath gathers, it spits, and is over them
      const F = X.F1 = [[0,32,19,-36],[1.2,16,15.6,-15],[2.1,7.6,11.4,-2.6],[3,-1,12,13],[3.8,-9,17,30],[4.4,-14,20,44]], B = V3(1.2,.3,15.6); SV.fly(D, t, {id:'b0', K:F, st:[[0,'FLY']], calls:[[1.7,'spit']], beat:[2.1,.2]});
      DR.go(P, X, [[0,4.2,0,19.4],[1.2,2.8,0,17],[2.2,1.4,0,15.6],[2.85,-3.4,0,13.2],[3.6,-6.6,0,11.6],[4.2,-7,0,11.4]], t, {face:D.c}); SV.heads(X, D); P.look(D.c, t > 2.1 && t < 2.9 ? .3 : 1); SV.look(D, t < 2.7 ? X.pc : null); SV.heads(X, D);
      if (t > 1 && t < 2.1) DF.sip(X, X.jw, 50, 2.2); X.glow.position.copy(X.jw); X.glow.intensity = seg(t,1,2)*(t < 2.15 ? 1.3 : 0); const u = (t-2.12)/.62; if (u < 0) X.b0 = null; ball.visible = t > 1.3 && u < 1; ball.scale.setScalar(.8); if (u < 0) DF.hold(X, ball, X.jw, seg(t,1.3,2.1)*1.4); else if (u < 1){ X.b0 = X.b0 || X.jw.clone(); ball.position.copy(X.b0).lerp(B, u); X.pour('tr', 90, n => X.emit('dragon_breath', ball.position, {n, r:.4, v:[0,.2,0], sp:.8, life:.6, size:.7, col:'#5fe0ea', op:.6})); X.glow.position.copy(ball.position); X.glow.intensity = 1.2; } else { DF.pool(X, 'pl', B, 3, 30); X.lit1.position.copy(B).y = 2; X.lit1.intensity = 1; }
    } else if (seg1 === 1){ // the storm: the ground spits sparks where a bolt is coming, and they come down in turn
      const T = t-4.1, S = X.S1 = [V3(3,0,15),V3(-1.6,0,18.6),V3(6.4,0,19.6)], L = [1.95,2.3,2.65]; SV.fly(D, t, {id:'b1', K:[[0,1,8.4,-3],[3.6,1,8,-3],[6.2,1,9.4,-3]], face:[[0,.1]], st:[[4.1,'HANG']], calls:[[4.2,'roar_air']], gather:q => q < 6.1 ? seg(q,4.1,6) : 0});
      DR.go(P, X, [[4.1,3,0,15],[4.7,3,0,15],[5.7,-.6,0,12.6],[6.3,-3.4,0,12],[6.8,-7,0,13.4],[7.7,-8.4,0,14]], t, {face:D.c}); SV.heads(X, D); SV.look(D, X.pc); SV.heads(X, D); P.look(T < .6 ? V3(3,-1,15.5) : T < 1.2 ? D.c : S[1], .9);
      S.forEach((s, i) => { X.bolts[i].set(s, T-L[i]); if (T > .15 && T < L[i]) DF.crackle(X, 'm'+i, s, .15+.85*seg(T, .2, L[i])); }); if (T < 2.7){ X.pour('wsp', 34, n => X.emit('crit', D.c, {n, r:4.6, flat:true, v:[0,.4,0], sp:2, life:.3, size:.5, col:'#c8fff6'})); X.lit1.position.copy(D.c).add(V3(0,-2,3)); X.lit1.intensity = (Math.sin(t*37)*Math.sin(t*23) > .1 ? 1.5 : .4)*seg(T,.1,.6); }
    } else if (seg1 === 2){ // the tower: it hangs off it and draws back, and pulls the air off the climber's wall; its wings and voice strike it, and the shot that takes the crystal
      const T = t-7.7, up = T < 2.9;
      if (t < 10.6) SV.fly(D, t, {id:'b2', K:[[7.7,-6.4,2.6,15.4],[9.3,-5.8,3.4,16],[9.75,-8,4,13.6],[10.6,-7.4,3.8,14.2]], face:[[7.7,-2.15]], st:[[7.7,'HANG']], gather:q => q < 9.7 ? seg(q,7.75,9.5) : 0, calls:[[9.1,'roar_air']], beat:[9.7,.22]});
      else SV.fly(D, t, {id:'b3', K:[[10.6,4,17,-3],[13.2,-3,16.4,1]], face:[[10.6,-1.0]], st:[[10.6,'FLY']], heal:q => q < 12.05, calls:SV.hit([12.4])}), SV.sore(D, t, [12.4]);
      const h = T < 2.9 ? DR.num([[7.7,4.2],[8.3,5.3],[9.2,8.2],[9.8,10.1],[10.6,11.6]], t) : 14; if (up){ const c = Math.sin(t*9); DR.body(P, V3(-15.72,h,7), -Math.PI/2); b.right_arm.rotation.set(-2.3+c*.5,0,0); b.left_arm.rotation.set(-2.3-c*.5,0,0); b.right_leg.rotation.set(-.4-c*.4,0,0); b.left_leg.rotation.set(-.4+c*.4,0,0); DR.sneak(P,0); P.ty = -Math.PI/2; P.gy = h; SV.heads(X, D); P.look(D.c, 1); }
      else { const a = V3(-18.6,14,6.2), c1 = X.cr[1].heart, y = Math.atan2(c1.x-a.x, c1.z-a.z); DR.body(P, a, y); DR.sneak(P,0); b.right_leg.rotation.set(-.2,0,0); b.left_leg.rotation.set(.25,0,0); P.look(c1, 1); const k = seg(t,10.8,11.3); b.left_arm.rotation.set(-1.75*k,.1,0); b.right_arm.rotation.set(-1.6*k,-.5*k,0); if (t > 11.75) b.right_arm.rotation.x += .5*seg(t,11.75,11.9); SV.heads(X, D); const from = a.clone().add(V3(0,1.45,0)), u = (t-11.75)/.3; if (u >= 0 && u < 1){ X.arrow.visible = true; X.arrow.position.copy(from).lerp(c1, u); X.arrow.quaternion.setFromUnitVectors(V3(.7071,.7071,0), c1.clone().sub(from).normalize()); X.emit('crit', X.arrow.position, {n:1, r:.05, sp:.1, v:[0,0,0], life:.4, size:.2}); } }
      if (T > .2 && T < 1.7){ const u = seg(T,.2,1.5); X.pour('wall', 20+40*u, n => { for (let i=0;i<n;i++){ const p = V3(-15.6, 5.6+Math.random()*4, 7+(Math.random()-.5)*4), v = D.c.clone().sub(p).normalize().multiplyScalar(7+5*u); X.emit('poof', p, {n:1, r:0, v:v.toArray(), sp:.6, drag:.5, life:.9, size:.75, col:'#dfe8e0', add:false, op:.6, grow:.6}); } }); X.pour('chip', 26*u, n => { for (let i=0;i<n;i++) X.bits('obsidian', V3(-15.7, 5.6+Math.random()*4, 7+(Math.random()-.5)*4), 1, {sp:2, up:1}); }); DF.sip(X, X.jw, 34, 2.2); X.glow.position.copy(X.jw); X.glow.intensity = u; X.shake(.1+.25*u); }
      if (T > 2 && T < 2.55) X.pour('sw', 130, n => { for (let i=0;i<n;i++){ const p = D.c.clone().add(V3(Math.random()-.5,Math.random()*.7,Math.random()-.5).multiplyScalar(6)), v = V3(-16.6, 5.4+Math.random()*3.6, 7+(Math.random()-.5)*5).sub(p).normalize().multiplyScalar(26); X.emit(i%3 ? 'poof' : 'crit', p, {n:1, r:0, v:v.toArray(), sp:1.5, drag:.8, life:.55, size:i%3 ? .9 : .35, col:i%3 ? '#dfe8e0' : '#c8fff6', add:false, op:.55, grow:.8}); X.bits('obsidian', V3(-15.7, 5.4+Math.random()*3.6, 7+(Math.random()-.5)*4), 1, {sp:5, up:3}); } });
      const c = X.cr[1].heart, k = t > 10.7 && t < 12.05 ? 1 : 0; if (k){ X.heal.set(c, X.ct, .5+.15*Math.sin(t*22)); X.heal2.set(c, X.ct, .85); X.pour('heal', 30, n => X.emit('end_rod', c.clone().lerp(X.ct, Math.random()), {n, r:.35, v:[0,.4,0], sp:.5, life:.6, size:.34, col:'#ffb8f4'})); } SV.look(D, t < 10.6 || t > 12.1 ? X.pc : null); SV.heads(X, D);
    } else { // the ward: gold chain winds round the crystal, its loose end rears at whoever flies near, then it is thrown
      const T = t-13, K = X.K1 = [[0,34,26,-8],[.9,30,23.4,4.5],[1.45,27,21.8,12.5]], c = X.cr[4].heart, hook = 1.62, down = 2.35, L0 = V3(25.8,21.2,14.6), L1 = V3(15.6,0,18.4), Q = G.parts; SV.fly(D, t, {id:'b4', K:[[13,-16,18,-34],[16.8,30,20,-34]], st:[[13,'FLY']]});
      X.wings.visible = T < hook+.12; if (T < hook){ const p = DR.pth(K.concat([[hook+.1, L0.x, L0.y, L0.z]]), T), v = DR.pth(K, T+.1).sub(DR.pth(K, T-.1)); if (v.length() > .02) X.gy = Math.atan2(v.x, v.z); DR.body(G, p, X.gy || 0, 1.42, .2, .18*Math.sin(t*2)); Q.head.rotation.x = Q.hat.rotation.x = -1.1; Q.right_arm.rotation.set(.25,0,.2); Q.left_arm.rotation.set(.25,0,-.2); Q.right_leg.rotation.set(.06,0,.04); Q.left_leg.rotation.set(-.06,0,-.04); G.gc = p; }
      else if (T < down){ const u = (T-hook)/(down-hook), p = L0.clone().lerp(L1, Math.sin(u*1.57)); p.y = lerp(L0.y, 0, u*u); DR.body(G, p, -1.9, -1.2 - u*.35, .5); const f = Math.sin(t*22)*.4; Q.right_arm.rotation.set(-2.5+f,0,.7); Q.left_arm.rotation.set(-2.3-f,0,-.7); Q.right_leg.rotation.set(-.7-f,0,.1); Q.left_leg.rotation.set(-.4+f,0,-.1); Q.head.rotation.set(-.3,0,0); Q.hat.rotation.set(-.3,0,0); G.gc = p; } else { if (!DR.thrown(G, T, down-.02, L1, V3(13.4,0,18.9), -1.9, {h:.45, air:.3, lie:.75, up:.8})) DR.go(G, X, [[13,13.4,0,18.9]], t, {face:c}); G.gc = G.on.clone(); }
      X.gcc = (G.gc || L0).clone().add(V3(0,.5,0)); DF.sore(G, T, [hook, down]); const w = seg(T,.2,.4)*(T < 1.35 ? 1 : 0); X.wd = c; if (w){ const u = seg(T,.2,1.35), R = 1.7, turn = 6.283*(.5+2*u), to = X.gcc.clone().sub(c).normalize(), e0 = Math.atan2(to.z, to.x) - 1.1, c0 = c.clone(), ring = v => { const a = e0 - turn*(1-v); return c0.clone().add(V3(Math.cos(a)*R, lerp(-.7,.4,v), Math.sin(a)*R)); }, p0 = ring(1), rl = Math.min(7, X.gcc.distanceTo(p0)*.8)*u*u, sw = (1-u)*.9*Math.sin(t*9), lc = R*turn, L = lc + rl, side = V3(-to.z,0,to.x);
        X.wc.along(v => { const s = v*L; if (s <= lc) return ring(s/lc); const q = (s-lc)/Math.max(.01,rl); return p0.clone().addScaledVector(to, rl*q*(.35+.65*q)).add(V3(0, 1.5*u*Math.sin(q*Math.PI*.75), 0)).addScaledVector(side, sw*q*q).add(V3(0, Math.sin(t*31+s)*.05*u, 0)); }, L); X.lit1.color.set('#f2c860'); X.lit1.position.copy(c).add(V3(0,.4,1.4)); X.lit1.intensity = (.5+2*u)*(.85+.15*Math.sin(t*31)); }
      if (T > 1.35 && T < 2.6){ const u = cl((T-1.35)/(hook-1.35)); X.ch1.set(c, c.clone().lerp(X.gcc, u), T > hook ? .3 : 0); } P.on = V3(14,0,18); SV.heads(X, D); } },
  shots:DR.shots([
    [0, {at:(X,t,u) => V3(5.2,1.9,23.6), on:X => DF.two(V3(5.2,1.9,23.6), X.pc, X.D.c, .55), fov:64, fov2:58, follow:9, hand:2.4, focus:X => X.D.c, dof:.6}],
    [1.3, {on:X => X.hd, a:[66,-14,8.4], b:[40,-20,6.6], fov:52, follow:18, hand:3}],
    [2.2, {at:(X,t,u) => V3(-9.4,1.1,16.4), on:(X,t) => X.pc.clone().lerp(X.D.c, .32-.27*seg(t,2.8,3.4)), fov:70, follow:10, hand:3, dof:.4}],
    [4.1, {at:(X,t,u) => V3(4.6,1.0-u*.2,18.6), on:X => X.hd.clone().lerp(X.pc,.62), fov:72, follow:6, hand:2, dof:.4}],
    [5.55, {at:(X,t,u) => V3(9+u*1.2,1.8,24.5), on:X => V3(-.2,4.8,10), fov:62, follow:6, hand:2, dof:.3}],
    [7.7, {at:(X,t,u) => V3(-10.2,9.4+u*1.4,16.6), on:X => X.pc.clone().lerp(X.D.c,.3), fov:66, follow:6, hand:2, dof:.4, focus:X => X.pc}],
    [9.2, {at:(X,t,u) => V3(-9.4,6.2,-3.4), on:X => X.pc.clone().lerp(X.D.c,.55), fov:62, follow:14, hand:4, dof:.4}],
    [10.6, {at:(X,t,u) => V3(-20.6+u*.3,16.2,8.8), on:X => X.cr[1].heart.clone().lerp(X.D.c,.46).add(V3(0,-1.4,0)), fov:62, follow:7, focus:X => X.cr[1].heart, dof:.5, hand:2}],
    [12.44, {on:X => X.hd.clone().lerp(X.D.c,.3), a:[-74,-6,12.4], b:[-62,-10,10.6], fov:50, follow:12, hand:3}],
    [13, {at:(X,t,u) => V3(19.6+u*.8,18.6,17.4), on:X => V3(24,18.9,12).lerp(X.gcc || V3(26,25,8), .3+.2*seg(X.t,58,59)), fov:60, fov2:66, follow:14, focus:X => X.wd, dof:.7, hand:2}],
    [14.42, {at:(X,t,u) => V3(16.4,8-u*4.5,26.4), on:X => (X.gcc || V3(26,24,8)).clone().lerp(X.wd || V3(24,19,12), .12), fov:44, follow:16, hand:3, dof:.4}]]),
  caps:[[.4,'While its towers stand, it fights from the air.'],[4.2,'It calls lightning. Leave ground that sparks.'],[7.8,'It sweeps at climbers. Climb above its wings.'],[10.7,'Break the crystal that mends it.'],[13.1,'A crystal chains down anyone who flies near.']],
  cues:[[.3,X => X.snd('cluster_dragon/flap',.7)],[1,X => X.snd('cluster_dragon/growl',.9,1.15)],[2.12,X => { X.snd('cluster_dragon/shoot'); X.shake(1); }],[2.74,X => { DF.puff(X, V3(1.2,0,15.6), 3); X.shake(2); X.bits('end_stone', V3(1.2,.3,15.6), 14, {sp:6, up:5}); }],[3,X => { X.snd('cluster_dragon/flap'); X.shake(1); }],
    [4.15,X => X.snd('cluster_dragon/storm')],[4.6,X => X.shake(1)],...[1.95,2.3,2.65].map((q, i) => [4.1+q, X => { const s = X.S1[i]; X.flash(s.clone().add(V3(0,3,0)), '#d8fbff', 2.4, .35); X.emit('end_rod', s.clone().add(V3(0,.6,0)), {n:26, r:.6, v:[0,3,0], sp:7, life:.6, size:.36, col:'#c8fff6'}); X.bits('end_stone', s.clone().add(V3(0,.3,0)), 10, {sp:6, up:6}); X.shake(1.8); }]),
    [7.75,X => X.snd('cluster_dragon/tower_sweep')],[9.7,X => { X.snd('cluster_dragon/flap',1,.8); X.shake(2.6); }],[9.85,X => { X.emit('poof', V3(-15.6,7.4,7), {n:40, r:2, v:[3,0,1], sp:5, size:.9, life:.8, col:'#dfe8e0', add:false, op:.45}); X.bits('obsidian', V3(-15.5,7,7), 18, {sp:7, up:4}); }],
    [12.05,X => { const c = X.cr[1].heart; X.flash(c, '#ffd0fa', 6, .7); X.emit('explosion', c, {n:9, r:1.6, v:[0,.3,0], sp:2, size:2.6, life:.7, add:false, op:.95}); X.emit('end_rod', c, {n:40, r:.5, v:[0,1,0], sp:11, life:.8, size:.4, col:'#ffb8f4'}); X.shake(1.6); }],[12.42,X => X.snd('cluster_dragon/hurt')],
    [13.25,X => X.snd('chainbound_crawler/clank',.7,.8)],[13.7,X => X.snd('chainbound_crawler/clank',.8,1)],[14.05,X => X.snd('chainbound_crawler/clank',.9,1.2)],[14.35,X => X.snd('chainbound_crawler/lash')],[15.34,X => { X.shake(2.4); DR.dust(X, V3(15.6,.2,18.4), 34, 8, .9); X.bits('end_stone', V3(15.6,.3,18.4), 12, {sp:5, up:5}); }]]},

  // ---- its towers down: the rake, the turning breath, the beat of its wings
  {dur:13.6, slow:[[2.42,2.75,.4]], uses:X => [X.D, X.P],
  upd(t, X){ const D = X.D, P = X.P, b = P.parts, k = t < 4.1 ? 0 : t < 8.4 ? 1 : 2; DF.quiet(X); DF.cut(X, 'c'+k); X.cr.forEach(c => c.visible = false); D.hurt(0); P.hurt(0); X.sw.visible = true;
    if (k === 0){ // the rake: its wings throw grit down both sides, its claws tear two furrows, and the ground under its belly is clear
      const K = [[0,10,9,38],[.8,5,3.4,35],[1.6,5,2.6,34],[2,5,.4,26.5],[2.85,5,.1,3.5],[3.35,5.4,4,-8.5],[4.2,10.5,15,-27]]; SV.fly(D, t, {id:'c0', K, face:[[0,null],[.4,Math.PI],[1.6,Math.PI],[1.9,null]], st:[[0,'HANG'],[1.6,'CHARGE'],[3.1,'FLY']], gather:q => q < 1.6 ? seg(q,.1,1.5) : 0});
      DR.go(P, X, [[0,9.4,0,13.4],[.55,9.4,0,13.4],[1.45,5,0,14.6],[4.2,5,0,14.6]], t, {face:D.c}); SV.heads(X, D); P.look(D.c, 1); if (t > 1.3) DR.brace(P, .6); DR.sneak(P, seg(t,1.9,2.15)*(1-seg(t,3,3.4))); SV.look(D, t < 1.7 ? X.pc : null); SV.heads(X, D);
      if (t > .3 && t < 1.75){ const u = seg(t,.3,1.6); X.pour('blow', 50+40*u, n => { for (let i=0;i<n;i++){ const s = Math.random() < .5 ? -1 : 1; X.emit('poof', V3(5+s*(2.4+Math.random()*2), .3, 27-Math.random()*5), {n:1, r:.3, v:[s*.6,.9+Math.random(),-9-9*u*Math.random()], sp:1, drag:.7, life:1.1, size:.7, col:'#d8d2a6', add:false, op:.5, grow:.7}); } }); DF.sip(X, X.jw, 36, 2.2); X.glow.position.copy(X.jw); X.glow.intensity = u*1.3; X.shake(.12+.3*u); }
      if (t > 1.9 && t < 3.3) X.pour('wake', 50, n => { for (const s of [-1,1]) X.emit('poof', V3(5+s*3.4,.3,D.c.z), {n:n/2+1|0, flat:true, r:.8, v:[s*2,1.6,2], sp:3, size:.9, life:.9, col:'#cfcaa6', add:false, op:.5, grow:.7}); }); if (t > 1.8 && t < 2.95) X.pour('claw', 60, n => { for (let i=0;i<n;i++) X.bits('end_stone', V3(5+(Math.random() < .5 ? -1 : 1)*(2.6+Math.random()*1.4), .3, D.c.z-1), 1, {sp:3, up:5}); });
    } else if (k === 1){ // the stream turns across the field; under its chest it does not reach
      const T = t-4.1, c = X.c2 = V3(2,0,6.5), a0 = -1.05, a1 = 1.05, ang = lerp(a0, a1, cl((T-1.5)/2)), dir = V3(Math.sin(ang),0,Math.cos(ang)), on = T > 1.5 && T < 3.5; SV.fly(D, t, {id:'c1', K:[[4.1,2,6.2,3.6],[8.4,2,6.6,3.6]], face:[[0,.1]], st:[[4.1,'HANG']], calls:[[4.5,'breath_air']], gather:q => q < 5.6 ? seg(q,4.15,5.4) : 0});
      DR.go(P, X, [[4.1,4.6,0,17],[4.9,4.6,0,17],[6.55,2.4,0,7.4],[8.4,2.2,0,7]], t, {face:c.clone().add(dir.clone().multiplyScalar(9))}); SV.heads(X, D); const aim = X.aim2 = c.clone().addScaledVector(dir, 12).setY(.2); P.look(T < .8 ? X.hd : aim, .9); SV.look(D, T < .2 || T > 3.7 ? X.pc : aim); SV.heads(X, D);
      if (T > .15 && T < 1.5){ DF.drag(X, 'in', V3(2,0,12), X.jw, 9, 34, 8); if (T > .6) DF.drip(X, 'dr', X.jw, 30); DF.hold(X, X.balls[0], X.jw, seg(T,.2,1.45)*1.4); DF.sip(X, X.jw, 55, 2.4); }
      X.glow.position.copy(on ? aim : X.jw).y += on ? 2 : 0; X.glow.intensity = on ? .7 : T < 1.5 ? seg(T,.4,1.5) : 0; if (on){ X.sh.visible = true; X.sh.set(X.jw, aim, .5); X.breath('b', X.jw, aim.clone().sub(X.jw).normalize(), {rate:60, speed:20, wide:1.5, size:.8, life:.75, drag:.25, col:'#45d2dc'}); X.pour('gr', 60, n => X.emit('dragon_breath', c.clone().addScaledVector(dir, 4+Math.random()*18), {n, flat:true, r:1.2, v:[0,1.2,0], sp:1.5, life:1, size:.8, col:'#4fdcea', op:.5, grow:.8})); X.shake(.25); }
      [2,2.8,3.4].forEach((q, i) => { if (T > q && T < 4.3){ const w = lerp(a0, a1, cl((q-1.5)/2)); DF.pool(X, 'q'+i, V3(c.x+Math.sin(w)*13, .2, c.z+Math.cos(w)*13), 2.4, 14); } });
    } else { // three beats, each throwing you outward; low on the ground they pass over
      const T = t-8.4, c = X.c3 = V3(2,0,16), B = [1.2,2,2.8], hit = 4.35; SV.fly(D, t, {id:'c2', K:[[8.4,2,8.2,15],[11.35,2,7.8,15],[12.1,2,.2,13.6],[14,2,.5,13.6]], face:[[0,.15]], st:[[8.4,'HANG']], gather:q => q < 9.6 ? seg(q,8.45,9.5) : 0, calls:[[8.45,'roar_air'],...SV.hit([8.4+hit, 13.33])], beat:[9.6,.2]}); SV.sore(D, t, [8.4+hit, 13.33]);
      const G0 = V3(3.6,0,20.4), G1 = V3(4.9,0,23.6); if (T < 1.2) DR.go(P, X, [[8.4,3.4,0,18.2],[9.6,3.6,0,20.4]], t, {face:D.c}); else if (!DR.thrown(P, T, 1.2, G0, G1, 3.55, {h:1.3, air:.4, lie:.02, up:.36})) DR.go(P, X, [[8.4,4.9,0,23.6],[10.4,4.9,0,23.6],[10.5,5.05,0,23.9],[11.2,5.05,0,23.9],[11.3,5.2,0,24.2],[11.6,5.2,0,24.2],[12.6,3.7,0,18.8],[14,3.7,0,18.8]], t, {face:D.c, back:t < 11.5}); DF.sore(P, T, [1.2]);
      SV.heads(X, D); if (T < 1.2 || T > 1.95) P.look(T > 3.2 ? X.ct : D.c, 1); if (T > 1.85) DR.sneak(P, seg(T,1.85,1.98)*(1-seg(T,3.05,3.3))); if (T < 1.2) DR.brace(P, .8); P.swing(t, 8.4+hit-.16); P.swing(t, 8.4+hit+.42); SV.look(D, X.pc); SV.heads(X, D);
      for (const q of B) if (T > (q === 1.2 ? .15 : q-.5) && T < q-.08) DF.drag(X, 'in', c, V3(c.x,2.4,c.z), 10, q === 1.2 ? 70 : 90, q === 1.2 ? 8 : 11); for (const q of B) if (T > q && T < q+.3) DF.rush(X, 'out', c, 9, 150, 15); if (T > .3 && T < 1.15) X.shake(.15+.3*seg(T,.3,1.15)); } },
  shots:DR.shots([
    [0, {at:(X,t,u) => V3(7.4-u*1.2,1.9,9), on:X => DF.two(V3(6.8,1.9,9), X.pc, X.D.c, .5), fov:64, fov2:60, follow:8, hand:2, dof:.4}],
    [1.75, {at:(X,t,u) => V3(6.9,.55,10.7), on:(X,t) => DF.two(V3(6.9,.55,10.7), X.pc, X.D.c, .42+.12*seg(t,2.2,2.6)), fov:70, fov2:84, follow:16, hand:3, dof:.35}],
    [2.8, {at:(X,t,u) => V3(8.2,1.2,20+u), on:X => DF.two(V3(8.2,1.2,20.5), X.pc, X.D.c, .5), fov:60, follow:8, hand:3, dof:.4}],
    [4.1, {at:(X,t,u) => V3(14.5-u*1.5,5.4,25), on:X => V3(2.6,6.6,8.6), fov:64, follow:6, hand:2, dof:.3}],
    [6.2, {at:(X,t,u) => V3(-7.4+u*.6,1.1,17.4), on:X => DF.two(V3(-7.2,1.1,17.4), X.pc, X.hd, .5), fov:68, follow:7, hand:3, dof:.4, focus:X => X.pc}],
    [7.4, {on:X => X.hd.clone().lerp(X.ct,.3), a:[24,-26,10], b:[44,-20,9], fov:56, follow:8, hand:2}],
    [8.4, {at:(X,t,u) => V3(8.6,.8,29.4), on:X => DF.two(V3(8.6,.8,29.4), X.pc, X.hd, .52), fov:66, fov2:62, follow:8, hand:2.6, dof:.4}],
    [10.3, {at:(X,t,u) => V3(6.6-u*.6,.8,29-u*.6), on:X => DF.two(V3(6.3,.8,28.7), X.pc, X.hd, .5), fov:62, follow:8, hand:3, dof:.6, focus:X => X.pc}],
    [11.7, {at:(X,t,u) => V3(8.6,1.1,22-u*.6), on:X => DF.two(V3(8.6,1.1,21.7), X.pc, X.ct, .45), fov:66, follow:8, hand:2.6, dof:.4}]]),
  caps:[[.3,'With its towers down, it hunts.'],[1.6,'Its claws tear two furrows. Stand between.'],[4.2,'Its breath turns across the field.'],[5.9,'Run in under its chest.'],[8.5,'Its wings throw you out. Crouch.'],[11.7,'Then it hangs low. Hit it.']],
  cues:[[.15,X => X.snd('cluster_dragon/rake',1,.95)],[1.75,X => X.snd('cluster_dragon/flap',1,.9)],[2.5,X => { X.snd('cluster_dragon/flap',1,.8); X.shake(3); for (const s of [-1,1]){ X.bits('end_stone', V3(5+s*3.25,.3,14.6), 14, {sp:5, up:6}); } }],
    [4.2,X => X.snd('cluster_dragon/sweep')],[5.6,X => X.snd('cluster_dragon/shoot')],[6.4,X => X.snd('cluster_dragon/shoot',.8,.85)],[7.1,X => X.snd('cluster_dragon/shoot',.7,.8)],
    [8.45,X => X.snd('cluster_dragon/downdraft',1,1.25)],...[1.2,2,2.8].map((q, i) => [8.4+q, X => { X.snd('cluster_dragon/flap',1,.75); X.shake(i ? 1.8 : 2.6); DF.gust(X, V3(2,.3,16), 2.5, 40, 14); }]),[12.77,X => { X.snd('cluster_dragon/hurt'); X.emit('crit', X.pc.clone().lerp(X.ct,.3), {n:16, r:.3, sp:5, life:.5, size:.3, add:false}); }],[13.2,X => { X.snd('cluster_dragon/hurt',.7,1.1); X.emit('crit', X.pc.clone().lerp(X.ct,.3), {n:12, r:.3, sp:5, life:.5, size:.3, add:false}); }]]},

  // ---- between its blows: it hangs there picking whom to go for, is knocked off its line, and roars over whom it kills
  {dur:15.4, slow:[[4.95,5.2,.45],[7.5,7.85,.45]], uses:X => [X.D, X.P],
  set(X){ X.P3 = X.player('#d0b03d'); X.P3.hold('sword', .05); X.shots3 = [0,1,2].map(() => { const m = window.WK.itemModel('nw-arrow', .06); m.visible = false; X.s.add(m); return m; }); X.left3 = DF.drops(X, ['sword','pearl',...Array(6).fill('xp-orb')], V3(-2.6,0,14.6)); },
  upd(t, X){ const D = X.D, P = X.P, G = X.P3, b = P.parts, k = t < 6.3 ? 0 : t < 9.6 ? 1 : 2; DF.quiet(X); DF.cut(X, 'f'+k); X.cr.forEach(c => c.visible = false); D.hurt(0); P.hurt(0); G.hurt(0); X.sw.visible = k !== 1; if (X.bow) X.bow.visible = k === 1; X.shots3.forEach(m => m.visible = false); X.left3(t < 9.6 ? -1 : t-11.75); G.g.visible = t < 11.7; const say = X.Q3 = G.on || V3();
    if (k === 0){ // it sidles round them in the air, eyes on one, then the other; then its heart brightens at the one it chose
      const a = V3(4.6,0,16.4), c = V3(-3.4,0,14.6); SV.fly(D, t, {id:'f0', K:[[0,-5.6,5.6,2.4],[3.2,3.4,4.6,1.4],[3.6,3.6,4.8,1],[4.55,3.2,6.4,-1],[4.75,2.4,4.8,.6],[5.25,-2.4,-1,11.6],[5.75,-2.6,1.8,23],[6.3,-1,8,37]], face:[[0,.35],[1.4,.2],[2.6,-.35],[4.6,-.42],[4.9,null]], st:[[0,'HANG'],[4.65,'CHARGE'],[5.8,'FLY']], gather:q => q > 3.25 && q < 4.65 ? seg(q,3.25,4.55) : 0, calls:[[.35,'hesitate']]});
      DR.go(P, X, [[0,a.x,0,a.z],[2.2,a.x,0,a.z],[3.2,5.6,0,17],[6.3,5.6,0,17]], t, {face:D.c, back:true}); if (!DR.roll(G, t, 4.85, c, V3(-7.6,0,12.4), .7)) DR.go(G, X, t < 5.2 ? [[0,c.x,0,c.z]] : [[5.5,-7.6,0,12.4],[6.3,-7.8,0,12.4]], t, {face:D.c}); SV.heads(X, D); P.look(D.c, 1); if (t < 4.85 || t > 5.6) G.look(D.c, 1); DR.brace(P, .6); if (t < 4.8) DR.brace(G, t > 2.4 ? 1 : .6);
      const Gc = G.on.clone().add(V3(0,1.4,0)); X.eye3 = t < 1.35 ? X.pc : Gc; SV.look(D, t < 4.9 ? X.eye3 : null); SV.heads(X, D);
      if (t > .3 && t < 3.3 && t%1.1 < .4) X.pour('teeth', 46, n => X.emit('dragon_breath', X.jw, {n, r:.4, v:fwd(D).multiplyScalar(2.5).add(V3(0,-.8,0)).toArray(), sp:.9, life:.8, size:.45, col:'#5fe6f0', op:.7}));
      const hv = seg(t,3.3,4.5)*(1-seg(t,5.3,5.6)); X.chest.position.copy(X.ct).addScaledVector(fwd(D), 2); X.chest.color.set('#aef6ff'); X.chest.intensity = hv*(t < 4.7 ? 1.6 : .5); if (t > 3.3 && t < 4.6) X.pour('draw', 46, n => { for (let i=0;i<n;i++){ const o = V3(Math.random()-.5, Math.random()-.5, Math.random()-.5).normalize().multiplyScalar(2.6); X.emit('end_rod', X.ct.clone().add(o), {n:1, r:0, v:o.multiplyScalar(-2.4).toArray(), sp:0, drag:.4, life:.8, size:.22, col:'#aef6ff'}); } });
      if (t > 5 && t < 5.7) X.pour('wake', 60, n => X.emit('poof', V3(D.pt.x,.3,D.pt.z), {n, flat:true, r:2.2, v:[0,1.2,0], sp:5, size:1.1, life:1, col:'#cfcaa6', add:false, op:.5, grow:.8}));
    } else if (k === 1){ // three arrows in quick order, and it is thrown back and down off its line, then catches itself on its wings
      const H = [7.2,7.36,7.52], h = H[2], S = [V3(5,1.45,16.2),V3(-3.8,1.45,15.4),V3(5,1.45,16.2)], spin = t > h ? Math.sin(cl((t-h)/1.05)*Math.PI) : 0; SV.fly(D, t, {id:'f1', K:[[6.3,-1.6,6.8,3],[h,-.4,7,4],[h+.5,.6,3.2,-4.4],[h+.8,.7,2.8,-5],[9.6,.7,4.6,-5]], face:[[0,.1]], roll:() => .22*spin, st:[[6.3,'HANG']], calls:[...SV.hit(H),[h+.05,'recoil']]}); SV.sore(D, t, H);
      DR.go(P, X, [[6.3,5,0,16.2],[9.6,5,0,16.2]], t, {face:D.c}); DR.go(G, X, [[6.3,-3.8,0,15.4],[9.6,-3.8,0,15.4]], t, {face:D.c}); SV.heads(X, D); for (const q of [P, G]){ q.look(D.c, 1); const up = seg(t,6.4,6.8); q.parts.left_arm.rotation.set(-1.95*up,.1,0); q.parts.right_arm.rotation.set(-1.8*up,-.5*up,0); }
      H.forEach((q, i) => { const u = (t-q+.34)/.34, m = X.shots3[i]; if (u < 0 || u >= 1) return; m.visible = true; m.position.copy(S[i]).lerp(X.ct, u); m.quaternion.setFromUnitVectors(V3(.7071,.7071,0), X.ct.clone().sub(S[i]).normalize()); X.emit('crit', m.position, {n:1, r:.05, sp:.1, v:[0,0,0], life:.4, size:.2}); });
      SV.look(D, t < h || t > 8.4 ? X.pc : null); SV.heads(X, D); if (t > h && t < h+.6) X.pour('tum', 60, n => X.emit('poof', D.c, {n, r:2.4, v:[0,0,0], sp:4, size:.9, life:.7, col:'#dff6f4', add:false, op:.4, grow:.6})); if (t > 8.05 && t < 8.8) DF.rush(X, 'catch', V3(.7,0,-4.6), 7, 130, 13);
    } else { // it takes the one in gold, then hangs over what is left and roars; the other gets away
      const B = V3(-.6,0,13.2), E = V3(-2.6,0,14.8), hit = 10.42; SV.fly(D, t, {id:'f2', K:[[9.6,14,9,-14],[10,8,2.6,-1],[10.45,-.6,-1.3,11.4],[10.9,-7,2.6,22],[11.7,-9,10,20],[12.5,-3.4,9,8.6],[14.3,-2.8,9,9],[15.4,-2,13,0]], face:[[9.6,null],[11.3,null],[12.3,.4],[14.3,.4],[15.2,2.6]], st:[[9.6,'CHARGE'],[10.75,'FLY'],[12.1,'HANG'],[14.35,'FLY']], gather:q => q > 12.4 && q < 14.3 ? .6 : 0, calls:[[12.35,'roar_air'],[14.45,'look_back']]});
      if (!DR.thrown(G, t, hit, B, E, 2.6, {h:1.7, air:.6, lie:3, up:.5})) DR.go(G, X, [[9.6,-.2,0,15],[10.42,B.x,0,B.z]], t, {face:D.c}); if (t > hit) G.hurt(t > 11 ? .8 : 1);
      DR.go(P, X, [[9.6,5.4,0,17],[11.4,5.6,0,17.4],[12.6,6.4,0,18.8],[13.2,6.6,0,19],[15.4,12.4,0,25]], t, {face:D.c, back:t < 13}); SV.heads(X, D); P.look(t < 11.6 ? E : D.c, t < 13.4 ? 1 : 0); DR.brace(P, t < 13.4 ? .8 : 0); SV.look(D, t > 11.4 && t < 14.3 ? E : null); SV.heads(X, D);
      if (t > 10.2 && t < 10.9) X.pour('wake', 60, n => X.emit('poof', V3(D.pt.x,.3,D.pt.z), {n, flat:true, r:2.2, v:[0,1.2,0], sp:5, size:1.1, life:1, col:'#cfcaa6', add:false, op:.5, grow:.8})); if (t > 12.95 && t < 13.9){ DF.rush(X, 'gl', V3(-2.6,0,13), 9, 80, 10); X.pour('roar', 40, n => X.emit('dragon_breath', X.jw, {n, r:.5, v:[1,-6,7], sp:3, life:.9, size:.5, col:'#6fe0ea', op:.45})); } } },
  shots:DR.shots([
    [0, {at:(X,t,u) => V3(8.6-u*.8,1.3,21), on:X => DF.two(V3(8.4,1.3,21), X.pc, X.D.c, .6), fov:66, fov2:62, follow:7, hand:2, dof:.4}],
    [1.45, {on:X => X.hd, a:[24,-16,8], b:[4,-18,6.8], fov:50, follow:9, hand:2}],
    [3.2, {at:(X,t,u) => V3(-5.6,1,18.2-u*.3), on:X => DF.two(V3(-5.6,1,18), X.Q3.clone().add(V3(0,1.2,0)), X.hd, .5), fov:68, fov2:76, follow:12, hand:3, dof:.3}],
    [5.42, {at:(X,t,u) => V3(-4.2,1.5,6.6), on:X => X.Q3.clone().add(V3(0,1.2,0)).lerp(X.D.c,.5), fov:66, fov2:56, follow:12, hand:3, dof:.3}],
    [6.3, {at:(X,t,u) => V3(7,1.7,19.4), on:X => DF.two(V3(7,1.7,19.4), X.pc, X.hd, .56), fov:66, follow:8, hand:2, dof:.4}],
    [7.12, {at:(X,t,u) => V3(9.6,4.6,6.4-u*2.4), on:X => X.D.c, fov:72, follow:9, hand:4}],
    [8.55, {on:X => X.hd.clone().lerp(X.D.c,.3), a:[22,-14,11], b:[8,-10,9.4], fov:52, follow:8, hand:2.4}],
    [9.6, {at:(X,t,u) => V3(5.8,1.1,20.4), on:X => X.Q3.clone().add(V3(0,1.4,-1)), fov:66, follow:10, hand:3, dof:.3}],
    [11.3, {at:(X,t,u) => V3(-6.4+u*.8,.6,26.5), on:X => DF.two(V3(-6,.6,26.5), V3(-2.7,.6,14.6), X.hd, .12+.44*seg(X.lt,11.8,12.5)), fov:66, follow:7, hand:2.4, dof:.3}],
    [13.35, {at:(X,t,u) => V3(12.4,1.7,27.4), on:X => DF.two(V3(12.4,1.7,27.4), X.pc, X.D.c, .5), fov:60, follow:6, hand:2, dof:.3}]]),
  caps:[[.3,'Before a string of blows it may hang there first.'],[1.8,'It looks at whom it goes for next.'],[5.4,''],[6.5,'Hurt it hard between blows and it is thrown back.'],[9.6,''],[11.9,'It roars over whom it kills.'],[14.2,'With no one left to fight, it goes home.']],
  cues:[[.4,X => X.snd('cluster_dragon/growl',.9,.9)],[1.6,X => X.snd('cluster_dragon/flap',.6)],[2.4,X => X.snd('cluster_dragon/growl',.7,1.05)],[3.3,X => X.snd('cluster_dragon/growl')],[4.7,X => X.snd('cluster_dragon/flap')],[5.22,X => { X.snd('cluster_dragon/flap',1,.85); X.shake(2.2); DR.dust(X, V3(-2.4,.2,12), 44, 9, 1.2); X.bits('end_stone', V3(-2.6,.3,12), 16, {sp:8, up:5}); }],
    ...[7.2,7.36].map(a => [a, X => { X.snd('cluster_dragon/hurt',.8); X.emit('crit', X.ct, {n:10, r:.4, sp:5, life:.5, size:.3, add:false}); }]),[7.52,X => { X.snd('cluster_dragon/growl',1,1.1); X.shake(2); X.emit('crit', X.ct, {n:20, r:.5, sp:7, life:.6, size:.34, add:false}); }],[8.12,X => { X.snd('cluster_dragon/flap',1,.8); X.shake(1.8); DF.gust(X, V3(.7,.3,-4.6), 3, 40, 13); }],[8.8,X => X.snd('cluster_dragon/flap',.8)],
    [9.65,X => X.snd('cluster_dragon/flap')],[10.42,X => { X.snd('cluster_dragon/flap',1,.8); X.shake(3); DR.dust(X, V3(-.6,.2,13), 44, 9, 1.2); X.emit('crit', V3(-.6,1.2,13.2), {n:18, r:.3, sp:6, life:.5, size:.32, add:false}); }],[11.7,X => X.emit('poof', V3(-2.6,.4,14.8), {n:26, r:.7, v:[0,1,0], sp:1.2, size:.7, life:.9, col:'#ffffff', add:false, op:.7})],[12.45,X => { X.snd('cluster_dragon/roar'); X.shake(1.4); }],...[12.9,13.3,13.7].map(a => [a, X => X.shake(1.3)]),[14.6,X => X.snd('cluster_dragon/flap',.7)]]},

  // ---- badly hurt: the roar, the dive, the barrage, the turning arms, the anchor's chain, the last breath
  {dur:26.8, slow:[[5.2,5.5,.4]], uses:X => [X.D, X.P],
  set(X){ X.anc2 = X.blk('chain_anchor', -18, 14.5, 6, {}); X.P2 = X.player('#d0b03d'); X.P2.hold('sword', .05); },
  upd(t, X){ const D = X.D, P = X.P, Q = X.P2, b = P.parts, E = [2.3,7.8,11.8,15.9,21.2], k = E.filter(e => t >= e).length; DF.quiet(X); DF.cut(X, 'd'+k); X.cr.forEach(c => c.visible = false); D.hurt(0); P.hurt(0); X.sw.visible = true; X.anc2.visible = k >= 4; Q.g.visible = false; const T = t - (k ? E[k-1] : 0);
    if (k === 0){ // it stops to roar, and the dust runs from it; it hurts no one
      SV.fly(D, t, {id:'d0', K:[[0,0,6.8,1],[2.3,0,8.4,1]], face:[[0,.1]], st:[[0,'HANG']], gather:() => .6, calls:[[.1,'roar_air']]}); DR.go(P, X, [[0,3.4,0,17]], t, {face:D.c}); SV.heads(X, D); P.look(D.c, 1); DR.brace(P, .9); SV.look(D, X.pc); SV.heads(X, D);
      if (t > .7 && t < 2.2) DF.rush(X, 'run', V3(1,0,4), 15, 100, 11); if (t > .8 && t < 2.2) X.pour('roar', 40, n => X.emit('dragon_breath', X.jw, {n, r:.5, v:[0,1,12], sp:3, life:.9, size:.5, col:'#6fe0ea', op:.45}));
    } else if (k === 1){ // the dive: it climbs over him with its eyes alight, folds, and the ground under it starts to shake; then the shock runs out through the ground
      const B = V3(1,0,15.5), lock = 1, hit = 2.95; X.bb = B; SV.fly(D, t, {id:'d1', K:[[2.3,2,19,-6],[3.3,1,27,3],[4.45,1,29,6],[5.25,1,X.low || -.9,15.5],[7.3,1,X.low || -.9,15.5],[8,-3,5,9]], face:[[2.3,.4],[4.4,.4],[4.5,null],[5.2,.2]], st:[[2.3,'HANG'],[4.4,'CHARGE'],[5.25,'HANG'],[7.35,'FLY']], gather:q => q < 4.4 ? seg(q,2.35,4.3) : q < 5.25 ? 1 : 0, calls:SV.hit([6.95,7.45])}); SV.sore(D, t, [6.95,7.45]);
      const J = 3.6; DR.go(P, X, [[2.3,-1.8,0,18.2],[3.3,1,0,15.5],[3.45,1,0,15.5],[5.0,9.2,0,17.2],[5.7,9.8,0,17.4],[6.1,9.8,0,17.4],[6.85,5.7,0,16.3],[8,5.7,0,16.3]], t, {face:D.c}); if (T > J && T < J+.55){ P.g.position.y += Math.sin((T-J)/.55*Math.PI)*1.15; b.right_leg.rotation.x = -.7; b.left_leg.rotation.x = -.3; } SV.look(D, t > 5.3 && t < 7.4 ? X.pc : null); SV.heads(X, D); P.look(T < 1.1 ? D.c : T < 2.9 ? D.c : X.ct, T > 1.3 && T < 2.4 ? .4 : 1); P.swing(t, 6.8); P.swing(t, 7.3);
      if (T > lock && T < hit) DF.heave(X, 'hv', B, 3.6, .3+.7*seg(T,lock+.2,hit)); DF.surge(X, 'sg', B, 2.5, 10, (T-hit-.02)/.88); if (T > lock && T < hit+.1){ X.lit1.color.set('#aef6ff'); X.lit1.position.copy(B).y = 4; X.lit1.intensity = .7*seg(T,lock,hit); }
      if (T > .2 && T < 2.2) X.pour('eye', 24, n => X.emit('end_rod', X.hd, {n, r:.7, v:[0,0,0], sp:.8, life:.5, size:.6, col:'#e8fffb'})); if (T > 2.15 && T < hit) X.pour('fall', 60, n => X.emit('end_rod', D.c, {n, r:1.6, v:[0,14,0], sp:2, life:.5, size:.4, col:'#aef6ff'})); if (T > hit+.4 && T < 4.9) X.pour('st', 10, n => X.emit('poof', B, {n, flat:true, r:3, v:[0,1.4,0], sp:1, size:1, life:1.2, col:'#cfcaa6', add:false, op:.35}));
    } else if (k === 2){ // six gobs of breath spat high one by one; each climbs, turns over and falls on its spot, the ground there shaking more and more, and they land in that order
      const S = X.s2 = [V3(0,0,17),V3(4.4,0,13.4),V3(-4.6,0,14.2),V3(3.6,0,20.6),V3(-3.2,0,21),V3(8,0,17.4)], a = .6 + T*1.05; SV.fly(D, t, {id:'d2', K:[...Array(9)].map((_, i) => { const w = .6 + (i-2)*.55*1.05; return [7.8+(i-2)*.55, 2+Math.cos(w)*9, 14.5, 12+Math.sin(w)*9]; }), st:[[7.8,'HANG']], gather:() => .6, calls:S.map((s, i) => [7.8+i*.25-.3,'spit',i ? .7 : 1])});
      DR.go(P, X, [[7.8,-.6,0,17.6],[8.3,-.2,0,17],[9.1,-.3,0,12.2],[9.7,.1,0,9.4],[10.5,1.6,0,8.3],[11.8,1.8,0,8.1]], t, {face:V3(1,0,16)}); SV.heads(X, D); SV.look(D, V3(1,2,16)); SV.heads(X, D); P.look(T < .8 ? D.c : V3(1,2,16), .8); S.forEach((s, i) => { const show = .1 + i*.25, land = show + 1.5, m = X.balls[i], u = (T-show)/1.5, o = V3([5.7,3.7,1.9,.1,-2,-3.7][i], [20.4,20.9,21.2,20.6,20.3,21][i], [18.8,19.7,19.8,19.3,18.6,17.1][i]) /* its jaws, as each leaves them */, lob = e => V3(lerp(o.x,s.x,e), o.y + (s.y-o.y)*e*e + 6*Math.sin(Math.PI*e), lerp(o.z,s.z,e)); if (u > 0 && u < 1){ m.visible = true; m.position.copy(lob(u)); m.scale.setScalar(.95*(1+.08*Math.sin(t*27+i))); const v = lob(u+.02).sub(lob(u-.02)).divideScalar(.06); X.pour('b'+i, 60, n => X.emit('dragon_breath', m.position, {n, r:.55, v:v.multiplyScalar(.8).toArray(), sp:.6, drag:.4, life:.38, size:1.15, col:'#3fd0e2', op:.75})); DF.heave(X, 'h'+i, s, 1.7, .1+.8*u*u, 'end_stone', .22); } if (T > land) DF.pool(X, 'p'+i, s, 2.4, 12); });
    } else if (k === 3){ // two arms of breath turn round it, thin at first; close under it is the one safe place
      const N = V3(0,2,0), a0 = .5, on = T > 1.6, ang = a0 + Math.max(0, T-1.6)*1.571; SV.fly(D, t, {id:'d3', K:[[11.8,0,9,0],[15.9,0,9.4,0]], face:[[11.8,a0],[13.4,a0],[15.9,a0+3.8]], st:[[11.8,'HANG']], gather:q => q < 13.4 ? seg(q,11.9,13.3) : 0, calls:[[12.35,'breath_air']]});
      DR.go(P, X, [[11.8,4.4,0,13.8],[12.3,4.4,0,13.8],[13.75,.8,0,1.9],[15.9,.7,0,1.7]], t, {face:V3(Math.sin(ang)*9,0,Math.cos(ang)*9)}); SV.heads(X, D); P.look(T < .6 ? D.c : on ? V3(Math.sin(ang)*9,3,Math.cos(ang)*9) : V3(0,2,0), .8); DR.sneak(P, T > 2.1 ? .5 : 0); SV.look(D, V3(Math.sin(ang)*10,2,Math.cos(ang)*10)); SV.heads(X, D);
      if (T > .15 && !on){ const u = seg(T,.2,1.6); DF.sip(X, X.jw, 50, 2.6); DF.hold(X, X.balls[0], X.jw, 1.3*u); DF.drip(X, 'dr', X.jw, 24); X.glow.position.copy(X.jw); X.glow.intensity = 1.6*u; for (const o of [0, Math.PI]) X.pour('l'+o, 8+30*u, n => { for (let i=0;i<n;i++){ const r = 3.4+Math.random()*(2+10*u*u), q = ang+o+(Math.random()-.5)*.35, x = Math.sin(q)*r, z = Math.cos(q)*r; X.emit('dragon_breath', V3(x, Math.max(0, X.floor(x,z))+.3, z), {n:1, r:.3, v:[Math.sin(q)*(2+5*u),.5,Math.cos(q)*(2+5*u)], sp:.4, life:.7, size:.55+.4*u, col:'#38c4dc', add:false, op:.65, grow:.5}); } }); }
      if (on){ for (const o of [0, Math.PI]) X.pour('a'+o, 170, n => { for (let i=0;i<n;i++){ const r = 3.5+Math.random()*20, x = Math.sin(ang+o)*r, z = Math.cos(ang+o)*r; X.emit('dragon_breath', V3(x, Math.max(0, X.floor(x,z))+.4, z), {n:1, r:.8, v:[Math.sin(ang+o)*4,1.6,Math.cos(ang+o)*4], sp:.8, life:.75, size:1.15, col:'#38c4dc', add:false, op:.7, grow:.7}); } }); X.lit1.position.set(Math.sin(ang)*8,3.4,Math.cos(ang)*8); X.lit1.intensity = .3; X.shake(.18); }
    } else if (k === 4){ // the anchor on a tower's top throws its chain; held, it thrashes; its head is what to hit
      const A = V3(-18,15,6), H = [[15.9,-3,18,-7],[16.7,-6.4,19.4,3.4],[17,-9.4,13,6],[17.25,-9.1,11.2,6.6],[20.6,-9.1,11.4,6.6],[21.2,-2,20,2]], th = 19.35; SV.fly(D, t, {id:'d4', K:H, face:[[15.9,-1.57],[21.2,-1.57]], roll:q => q > 16.6 ? Math.sin(q*7)*.07 + (q > th ? Math.sin((q-th)*24)*.3*Math.exp(-(q-th)*2.6) : 0) : 0, st:[[15.9,'HANG']], gather:q => q > th-.75 && q < th ? seg(q,th-.75,th-.05) : 0, calls:[...SV.hit([16.72, 18.28]),[th,'stagger_air',.5],[20.75,'shake_off']]}); SV.sore(D, t, [16.72, 18.28]);
      const a = V3(-19.2,14,7.5), y0 = 1.57+.3; DR.sneak(P,0); for (const n of ['right_leg','left_leg','right_arm','left_arm']) b[n].rotation.set(0,0,0); const back = seg(t,18.75,19.1), pa = a.clone().add(V3(-1.5*back,0,.2*back)); DR.body(P, pa, y0); P.gy = 14; P.ty = y0; b.right_arm.rotation.z = .06; b.left_arm.rotation.z = -.06; b.right_leg.rotation.x = -.25; b.left_leg.rotation.x = .2; SV.heads(X, D); P.look(X.hd, 1); SV.look(D, T < .7 ? A : X.pc); SV.heads(X, D); P.swing(t, 18.12, 1.2); DR.brace(P, back*.8);
      if (T > .4){ const u = cl((T-.4)/.4), to = D.ready ? D.wpos('neck_2') : D.c; X.ch1.set(A, A.clone().lerp(to, u), .2); if (T > 5) X.ch1.visible = false; X.pour('ga', 26, n => X.emit('end_rod', A.clone().setY(15), {n, r:.5, v:[0,.6,0], sp:1.6, life:.5, size:.26, col:'#ffe9a8'})); }
      if (t > th-.75 && t < th){ const u = seg(t,th-.75,th); X.pour('pull', 70, n => { for (let i=0;i<n;i++){ const o = V3(Math.random()-.5, (Math.random()-.5)*.6, Math.random()-.5).normalize().multiplyScalar(5+Math.random()*3.5); X.emit('poof', D.c.clone().add(o), {n:1, r:0, v:o.multiplyScalar(-1.9).toArray(), sp:.3, drag:.4, life:.5, size:.55, col:'#dff6f4', add:false, op:.5}); } }); X.pour('gst', 30*u, n => X.emit('crit', X.ch1.position.clone().add(A).lerp(D.c, Math.random()), {n, r:.3, sp:2, life:.4, size:.3, col:'#ffe9a8'})); X.shake(.15+.4*u); } if (T > .8) X.pour('eye', 16, n => X.emit('end_rod', X.hd, {n, r:.8, v:[0,.4,0], sp:.6, life:.6, size:.4, col:'#7ff4ff'})); X.glow.position.copy(X.hd); X.glow.intensity = T > .8 ? .9+.2*Math.sin(t*20) : 0;
    } else { // the last breath: five rising notes to get stone between you and it
      const go = 4.05, C = V3(-22.4,0,9), on = T > go && T < go+.9; SV.fly(D, t, {id:'d5', K:[[21.2,0,13,-1],[21.9,0,19,-1],[27.4,0,18.6,-1]], face:[[0,-1.15]], st:[[21.2,'HANG']], gather:q => q > 21.8 && q < 25.25 ? seg(q,21.8,25.1) : 0, calls:[[21.25,'roar_air'],[24.2,'breath_air']]});
      DR.go(P, X, [[21.2,-7,0,17.2],[22.3,-7,0,17.2],[24.2,-19.4,0,12.4],[24.75,C.x,0,C.z],[27.4,C.x,0,C.z]], t, {face:V3(-18,0,24)}); Q.g.visible = T > 1.4; const q0 = V3(-24.3,0,10.2); DR.go(Q, X, [[21.2,-15,0,20],[22.4,-15,0,20],[24.3,q0.x,0,q0.z],[27.4,q0.x,0,q0.z]], t, {face:V3(-20,0,22)}); SV.heads(X, D); P.look(T < 1.2 ? D.c : T < 3.4 ? C : V3(-14,2,20), .8); if (T > 3.5){ DR.sneak(P,1); DR.sneak(Q,1); b.left_arm.rotation.x = -1.6; Q.parts.left_arm.rotation.x = -1.7; }
      SV.look(D, C.clone().setY(1)); SV.heads(X, D); X.glow.position.copy(X.jw); X.glow.intensity = seg(T,.6,go)*(T < go+1 ? 2 : 0); if (T > .5 && T < go){ const gu = seg(T,.6,go); DF.drag(X, 'dg', V3(-9,0,14), V3(-2,9,2), 13, 20+40*gu, 7+7*gu); X.shake(.08+.45*gu); if (T > 2.4) DF.heave(X, 'hv', V3(-19,0,13), 5, .5*gu); DF.sip(X, X.jw, 60, 3, '#e8fffb'); DF.hold(X, X.balls[0], X.jw, .2+seg(T,.6,go)*1.5); }
      if (on){ const g = V3(-17,-1,8); X.sh.visible = true; X.sh.set(X.jw, g, .75); X.pour('lb', 130, n => { for (let i=0;i<n;i++){ const s = Math.random() < .5 ? -1 : 1, e = V3(-19,0,7).add(V3(.36,0,.93).multiplyScalar(s*(2.8+Math.random()*4))); X.emit('dragon_breath', V3(e.x+4, 1+Math.random()*7, e.z-1.6), {n:1, r:.6, v:[-17,-3,6.5], sp:1.6, drag:.2, life:.75, size:1.2, col:'#5fe6f0', op:.6, grow:.6}); } }); X.lit1.position.set(-15.5,4,8); X.lit1.intensity = 1.1; X.shake(.8); } } },
  shots:DR.shots([
    [0, {at:(X,t,u) => V3(4.4-u*.8,12+u*1.6,15.6-u*2.4), on:X => X.hd.clone().lerp(X.D.c,.4), fov:66, fov2:58, follow:8, hand:3, dof:.5}],
    [2.3, {at:(X,t,u) => V3(-2.6,1.1,29.5), on:X => DF.two(V3(-2.6,1.1,29.5), X.pc, X.D.c, .56), fov:70, fov2:74, follow:8, hand:2, dof:.2}],
    [4.45, {at:(X,t) => X.D.c.clone().add(V3(3.6,7.5,-3.4)), on:X => X.D.c.clone().lerp(X.bb || V3(), .3), fov:70, follow:24, hand:4, dof:.3}],
    [5, {at:(X,t,u) => V3(13.6-u*.6,1.2,20.6), on:(X,t) => X.pc.clone().lerp(X.D.c, .4).add(V3(0,.6,0)), fov:62, follow:9, hand:3, dof:.3}],
    [6.35, {at:(X,t,u) => V3(8.8-u*.6,1.4,20.6-u*.5), on:X => X.pc.clone().lerp(X.ct,.42), fov:68, fov2:62, follow:8, hand:2.6, dof:.4}],
    [7.8, {at:(X,t,u) => V3(13-u*1.5,1.6,31-u*1.5), on:(X,t) => V3(1,10,16).lerp(X.hd, .45).setY(11.4-3*seg(t,8.9,9.8)), fov:72, follow:7, hand:2, dof:.2}],
    [9.85, {at:(X,t,u) => V3(-4.6+u*.6,5.6,6.4), on:X => X.pc.clone().add(V3(1.6,.6,3)), fov:70, follow:8, hand:3, dof:.3, focus:X => X.pc}],
    [11.8, {at:(X,t,u) => V3(8.5-u*2,17-u*2,23.5), on:X => V3(0,8,1.6), fov:68, follow:6, hand:2, dof:.2}],
    [13.95, {at:(X,t,u) => V3(1.6-u*1.4,2.7,9.4), on:X => DF.two(V3(1,2.7,9.4), X.pc, X.hd, .5), fov:82, follow:9, hand:2.6, dof:.25}],
    [15.9, {at:(X,t,u) => V3(-21.6+u*.4,16.1,10.8), on:X => X.pc.clone().lerp(X.D.c,.55).add(V3(0,.4,0)), fov:66, follow:9, hand:2.4, dof:.4}],
    [17.75, {at:(X,t,u) => V3(-16.8,15.7+u*.3,12.6), on:X => DF.two(V3(-16.8,15.8,12.6), X.pc, X.hd, .5), fov:64, follow:9, hand:3, dof:.4}],
    [18.75, {at:(X,t,u) => V3(-6.6,16,19), on:X => X.D.c.clone().lerp(X.pc,.42), fov:60, follow:9, hand:3, dof:.3}],
    [21.2, {at:(X,t,u) => V3(-6,1.1,22.8), on:X => DF.two(V3(-6,1.1,22.8), X.pc, X.D.c, .5), fov:66, follow:6, hand:2, dof:.3}],
    [22.8, {on:X => X.hd, a:[-52,-12,8], b:[-42,-8,6.4], fov:52, follow:7, hand:2.4}],
    [24, {at:(X,t,u) => V3(-27.4+u*.5,2.2,14.2-u*.6), on:X => X.pc.clone().add(V3(1.6,1.9,-.8)), fov:64, fov2:60, follow:7, hand:3, dof:.3, focus:X => X.pc}],
    [25.08, {on:X => X.hd, a:[-30,-16,10], b:[-36,-18,11], fov:60, follow:9, hand:4}],
    [25.66, {at:(X,t,u) => V3(-27+u*.3,2.2,13.8), on:X => X.pc.clone().add(V3(1.6,1.9,-.8)), fov:62, follow:7, hand:4, dof:.3, focus:X => X.pc}]]),
  caps:[[.2,'Badly hurt, it comes unbound.'],[2.6,'It climbs over you, and drops where you stood. Run.'],[5.3,'Jump the shock.'],[6.6,''],[7.9,'They land in the order it spits them.'],[11.9,'Two arms of breath. Under it is safe.'],[16,'An anchor on a broken tower chains it down.'],[17.9,'Strike its glowing head.'],[19.8,''],[21.4,'The last breath reaches all it can see.'],[24,'Get stone between you.'],[26.6,'']],
  cues:[[.2,X => { X.snd('cluster_dragon/phase'); X.shake(1); }],...[.9,1.3,1.7].map(a => [a, X => X.shake(1.4)]),[2.5,X => X.snd('cluster_dragon/dive',1,.72)],[4.45,X => X.snd('cluster_dragon/roar',.8,1.2)],
    [5.25,X => { X.shake(4); const c = V3(1,.2,15.5); DF.gust(X, c, 3, 46, 15); X.bits('end_stone', c, 34, {sp:13, up:9}); X.emit('explosion', c.clone().add(V3(0,.6,0)), {n:7, r:2.4, v:[0,.3,0], sp:3, size:2.4, life:.6, add:false, op:.8}); X.flash(c.clone().add(V3(0,2.4,0)), '#aef6ff', 3.6, .6); X.snd('threshold_keeper/slam'); }],[6.95,X => { X.snd('cluster_dragon/hurt'); X.emit('crit', X.pc.clone().lerp(X.ct,.35), {n:16, r:.3, sp:5, life:.5, size:.3, add:false}); }],
    [7.9,X => X.snd('cluster_dragon/barrage')],...[0,1,2,3,4,5].map(i => [9.4+i*.25, X => { DF.puff(X, X.s2[i], 2.6); X.shake(1.3); if (!(i%2)) X.snd('cluster_dragon/shoot',.7,.9+i*.05); }]),
    [11.9,X => X.snd('cluster_dragon/spiral',1,1.2)],[13.4,X => X.snd('cluster_dragon/shoot',.9,.75)],[14.4,X => X.snd('cluster_dragon/shoot',.8,.75)],
    [16.3,X => X.snd('chainbound_crawler/lash')],[16.7,X => { X.snd('cluster_dragon/roar',1,.8); X.snd('chainbound_crawler/clank'); X.shake(1.6); }],[17.5,X => X.snd('chainbound_crawler/clank',.6,.8)],[18.28,X => { X.snd('cluster_dragon/hurt'); X.emit('crit', X.hd, {n:22, r:.6, sp:6, life:.6, size:.36, add:false}); X.flash(X.hd, '#7ff4ff', 2.6, .4); X.shake(1); }],[19.35,X => { X.snd('cluster_dragon/flap',1,.75); X.snd('chainbound_crawler/clank',1,.7); X.shake(2.6); X.emit('poof', X.D.c, {n:40, flat:true, r:3, v:[0,0,0], sp:13, size:1, life:.8, col:'#dff6f4', add:false, op:.45, grow:.6}); }],[20.9,X => { X.snd('chainbound_crawler/lash',.8,.7); X.emit('crit', V3(-14,17,6), {n:20, r:2, sp:4, life:.6, size:.4, col:'#f2d98a'}); }],
    [21.3,X => X.snd('cluster_dragon/last_breath',1,1.27)],[25.25,X => { X.shake(4); X.flash(V3(-13,7,9), '#7ff4ff', 2, .9); }]]},

  // ---- its death, what it leaves, and its Heart set back
  {dur:16.4, slow:[], uses:X => [X.D, X.P],
  set(X){ X.loot = DF.drops(X, ['dragon-heart','dragon-head','wing','wing','dragon-scale','dragon-scale','dragon-scale','dragon-scale','dragon-scale',...Array(9).fill('xp-orb')], V3(0,2,3.6)); X.hb = X.blk('dragon_heart', 0, 2.5, 0, {}); X.hb.visible = false; X.fl = X.lamp(V3(0,4,0), '#c58cff', 0, 26); },
  upd(t, X){ const D = X.D, P = X.P, b = P.parts, k = t < 8.9 ? 0 : t < 12 ? 1 : 2; DF.quiet(X); DF.cut(X, 'e'+k); D.hurt(0); P.hurt(0); X.sw.visible = t < 9; X.cr.forEach((c, i) => c.visible = i < 4 && t > 11.5 + i*.22); X.loot(t < 10.95 ? t-8.6 : -1); X.fl.intensity = 0; X.hb.visible = t > 11.35 && t < 12.4;
    if (k === 0){ const up = seg(t,2.4,8.6); SV.fly(D, t, {id:t < 5.1 ? 'e0' : 'e1', K:[[0,-15,14,-22],[1,-7,8.6,-12],[2,0,4,-1],[3,0,3.6,0],[8.6,0,7.4,0]], face:[[0,null],[1.1,null],[2.1,.35],[8.6,.9]], spent:1, st:[[0,'FLY'],[2,'DEATH']], age:q => q-2+(q < 5.1 ? 0 : 3.3), calls:SV.hit([.12])}); SV.sore(D, t, [.12]);
      DR.go(P, X, [[0,3.6,0,14.6],[2.4,3.4,0,13],[8.9,3.2,0,12.6]], t, {face:D.c}); D.g.visible = t < 8.62; SV.heads(X, D); P.look(D.c, 1); if (t > 7.6 && t < 8.9){ b.left_arm.rotation.x = -1.9; } if (t > 1.8 && t < 8.6) X.pour('die', lerp(6, 60, up), n => X.emit('end_rod', X.ct, {n, r:2.6, v:[0,1.4,0], sp:1.6, life:1.3, size:.34, col:'#c9a8ff'})); X.fl.position.copy(X.ct); X.fl.intensity = up*1.4*(.8+.2*Math.sin(t*19));
    } else { D.g.visible = t > 12.35; const N = V3(0,2,-.4); if (t > 12.35) SV.fly(D, t, {id:'e2', K:[[12.35,0,2,-.4],[15.2,0,2,-.4],[16.4,0,4.4,-.2]], face:[[0,.12]], st:[[12.35,'REBORN']], age:q => q-12.35});
      DR.go(P, X, [[8.9,3.4,0,12.6],[9.3,3.4,0,12.2],[10.5,.9,0,4.6],[10.9,.8,0,2.6],[11.6,.8,0,2.4],[12.2,2.2,0,6.4],[13.2,4.4,0,13],[16.4,4.6,0,13.6]], t, {face:t < 11.8 ? V3(0,2,0) : D.g.position}); SV.heads(X, D); P.look(t < 11.9 ? V3(0,2.2,0) : V3(0,6,0), .9); if (t > 10.5 && t < 11.7){ DR.sneak(P, .8); b.right_arm.rotation.x = -1.35*Math.sin(cl((t-10.6)/.95)*Math.PI); }
      if (t > 12.35){ SV.look(D, t > 14.4 ? X.pc : null); SV.heads(X, D); if (t > 13.8) DR.brace(P, .8); } for (let i=0;i<4;i++) if (t > 11.8+i*.22 && t < 13.4 && i === ((t*9|0)%4)){ X.heal.set(X.cr[i].heart, V3(0,3,0), .6); X.heal2.set(X.cr[i].heart, V3(0,3,0), .8); } X.fl.position.set(0,4.4,0); X.fl.intensity = t < 11.4 ? .7*(1-seg(t,9,11)) : seg(t,11.4,12.4)*1.1*(1-seg(t,14,15)); if (t > 12 && t < 14) X.pour('wake', 40, n => X.emit('end_rod', V3(0,2.6,0), {n, flat:true, r:2.6, v:[0,5,0], sp:.8, life:1, size:.34, col:'#c9a8ff'})); if (t > 14.95 && t < 15.6) X.pour('rr', 34, n => X.emit('dragon_breath', X.jw, {n, r:.4, v:[2,-1,10], sp:2.4, life:.8, size:.4, col:'#6fe0ea', op:.4})); }
    if (t > 8.7 && t < 12.6) X.pour('storm', 16, n => { for (let i=0;i<n;i++){ const a = Math.random()*6.283, r = 4+Math.random()*9; X.emit('dragon_breath', V3(Math.cos(a)*r, 4+Math.random()*3, Math.sin(a)*r), {n:1, r:0, v:[0,-1,0], sp:.8, life:2, size:1.5, col:'#9a6bff', op:.3, grow:.5}); } }); },
  shots:DR.shots([
    [0, {at:(X,t,u) => V3(7,1.6,18.6), on:X => DF.two(V3(7,1.6,18.6), X.pc, X.D.c, .55), fov:64, fov2:56, follow:8, hand:2.4, dof:.3}],
    [2.5, {on:X => X.hd.clone().lerp(X.ct,.5), a:[52,-16,12], b:[18,-20,10], fov:52, follow:5, hand:2}],
    [5.1, {on:X => X.hd.clone().lerp(X.ct,.3), a:[-40,-6,8.6], b:[-22,-2,7.4], fov:52, follow:6, hand:2}],
    [7.2, {at:(X,t,u) => V3(6.4,1.4,20.2-u*.8), on:X => DF.two(V3(6.4,1.4,20), X.pc, X.hd, .52), fov:66, follow:7, hand:2, dof:.3}],
    [9, {at:(X,t,u) => V3(4.8-u*1.4,3.3+u*.3,8.4-u*.8), on:X => V3(.2,2.7,3.2), fov:56, follow:6, hand:1.6, dof:.8}],
    [10.6, {at:(X,t,u) => V3(-3.4,3.0,3.6), on:X => V3(0,3.1,.6), fov:56, fov2:62, follow:6, hand:1.6, focus:X => V3(0,2.6,0)}],
    [12, {at:(X,t,u) => V3(-4.6+u*.8,1.5,17.6-u*1.4), on:X => V3(.4,6.4,1), fov:66, follow:5, hand:2.4, dof:.2}],
    [14.5, {at:(X,t,u) => V3(3.4,8.6+u*.4,12.6-u*1), on:X => X.hd, fov:58, fov2:50, follow:9, hand:3}]]),
  caps:[[.3,'Killed, it flies home to die.'],[4.6,''],[9,'Its Heart, its head, wing membranes, scales.'],[11,'Four crystals and its Heart wake it again.'],[15.3,'']],
  cues:[[.1,X => X.snd('cluster_dragon/hurt')],[1.8,X => X.snd('cluster_dragon/death')],...[7.3,7.7,8,8.3].map((a, i) => [a, X => { X.emit('explosion', X.ct.clone().add(V3((i%2-.5)*4,(i%3-1)*1.6,1)), {n:4, r:1.6, v:[0,.3,0], sp:2, size:2.6, life:.5, add:false, op:.95}); X.shake(1.2); }]),[8.6,X => { X.flash(X.ct, '#e6d2ff', 7, 1.1); X.emit('explosion', X.ct, {n:12, r:2.4, v:[0,.3,0], sp:4, size:3.4, life:.7, add:false, op:.95}); X.emit('end_rod', X.ct, {n:60, r:1, v:[0,1,0], sp:15, life:1.1, size:.45, col:'#d9b8ff'}); X.shake(3); }],
    [11.35,X => { X.flash(V3(0,3.6,0), '#c58cff', 1.6, .6); X.shake(.8); }],[12.35,X => { X.snd('cluster_dragon/growl',1,.75); X.shake(2); X.flash(V3(0,4,0), '#e6d2ff', 5, .7); X.emit('end_rod', V3(0,3.4,0), {n:50, r:1.5, v:[0,1,0], sp:9, life:.9, size:.45, col:'#d9b8ff'}); DF.gust(X, V3(0,2.3,0), 2, 40, 9); }],[14.35,X => { X.snd('cluster_dragon/roar'); X.shake(.6); }],[14.8,X => { X.snd('cluster_dragon/flap',1,.9); X.shake(1.8); DR.dust(X, V3(0,2.2,0), 34, 10, 1.1); }],[15.2,X => X.shake(1.4)]]}
  ]});

// ---------- Wild Dragon: smaller, on a nest of its own; lives there, smells you out, tells you, then spits ----------
// It is drawn at .6 of the Sovereign and moves by SV with its own numbers (SV.RAG)
const RG = (D, t, p) => SV.fly(D, t, {s:.6, ...p});
trailer('wild-dragon', {...AIR, title:'Ragwing', dur:26, biome:'end_wastes', haze:'#3f8a94', hazeK:.8, top:'#0c3038', still:14.7, fog:[40,165], amb:.34, key:.5, rim:.9, rimCol:'#9fe8ff', fill:.24, slow:[[14.1,14.4,.45]],
  set(X){
    // a bowl trodden into a rise, walled with pith and litter, a kill's ribs still standing on one side
    X.land(24, (x,z,d,n) => { const v = SET.vein(x, z, 5, 5), open = z > -1 && Math.abs(x) < z*1.2+4; let h = d < 4.7 ? 1 : d < 6.6 ? (open ? 1 : 2 + (n > .55 ? 1 : 0)) : d < 9 ? 1 : Math.max(0,(v-.48)*5)*cl((d-10)/5); if (z > 7 && x > -7 && x < 15) h = 0; if (d > 21) h -= 1;
      return {h, b:d < 4.7 ? (n > .72 ? 'chorus_litter_block' : 'crusted_end_stone') : d < 6.6 && !open ? (n > .62 ? 'end_cobblestone' : 'chorus_pith') : v < .1 && z < 6 ? 'ashen_moss' : v > .86 ? 'worn_end_stone' : 'end_stone'}; }, {deep:9});
    for (const [a, h] of [[-2.62,5],[-2.12,6],[-1.02,6],[-.52,5]]) { let q; for (let y=1;y<=h;y++){ const r = 7.2 - Math.pow(y/h, 2.2)*3, x = Math.round(Math.cos(a)*r), z = Math.round(Math.sin(a)*r); if (q && q[0] !== x) X.put(x, y, q[1], 'bone_block'); if (q && q[1] !== z) X.put(x, y, z, 'bone_block'); X.put(x, y+1, z, 'bone_block'); q = [x, z]; } }
    X.put(3, 2, -3, 'scale_pile'); X.put(-7, 1, 9, 'bone_block'); X.put(-6, 1, 9, 'bone_block'); [[-6,1,13],[-5,1,13],[-6,1,14],[-6,2,13],[-7,1,13]].forEach(p => X.put(...p, 'end_stone'));
    SET.far(X, [[-40,-4,-44,8],[44,8,-46,8],[8,-10,-74,13],[-62,10,-70,10],[60,-14,8,12],[36,-6,60,10],[34,2,-66,9],[66,6,-52,10],[24,6,-46,5]]);
    SET.strew(X, [['chorus_litter',9],['spore_puff',6]], 20, {clear:(x,z) => Math.hypot(x,z) < 9 || z > 7 && x > -1 && x < 12}); SET.chorus(X, -13, 3, 1); SET.chorus(X, 12, -9, 1.1);
    X.D = X.mob('wild-dragon', {s:.6}); X.D.way = SV.RAG; X.D.still = true; X.P = X.player(); X.sw = X.P.hold('sword', .05); X.glow = X.lamp(V3(), '#3a96ff', 0, 16); X.sh = X.shaft(V3(0,8,0), V3(0,0,8), 1.5, '#5fe8f0', 0); DF.kit(X);
  },
  upd(t, X){
    DF.quiet(X); X.D.hurt(0); X.P.hurt(0); X.sw.visible = false;
    const D = X.D, P = X.P, k = t < 3.4 ? 0 : t < 6.9 ? 1 : t < 9.4 ? 2 : t < 23.3 ? 3 : 4; DF.cut(X, 'p'+k);
    // it comes home, glancing behind it; worries at a claw; hears someone; and will not have him nearer
    RG(D, t, [{id:'p0', K:[[0,41,17,-52],[1.7,25,15,-34],[3.4,10,13.4,-19],[4,5,13,-14]], st:[[0,'FLY']], calls:[[.75,'look_back']], beat:[1.2,.15]},
      {id:'p1', K:[[3.4,-15,8.6,-4],[4.3,-6.4,6,-1.8],[5.1,-.8,4.5,-.6],[5.3,-.3,4.1,-.5],[6.1,0,1,-.4],[6.9,0,1,-.4]], face:[[3.4,null],[4.4,null],[5.5,1.2]], st:[[3.4,'FLY'],[4.1,'HANG'],[5.2,'LAND']]},
      {id:'p2', K:[[0,0,1,-.4]], face:[[0,1.2]], st:[[0,'PERCH']], calls:[[5.75,'gnaw']]},
      {id:'p3', K:[[0,0,1,-.4],[21.85,0,1,-.4],[22.4,0,2.8,-.7],[23.3,.2,6,-1.4]], face:[[0,.22]], st:[[0,'PERCH'],[12.5,'WARN'],[15.9,'ROAR'],[17.9,'BREATH'],[21.2,'TAKEOFF']], calls:[[9.55,'listen',1,11.9],[11.75,'notice'],[12.95,'perch_roar']]},
      {id:'p4', K:[[23.3,-6,7.6,-13],[24.2,-.4,4.6,-1.6],[25,5,2.3,9],[25.8,10.6,2.9,20],[26.8,18,5.5,34]], st:[[23.3,'FLY']], beat:[24.95,.2]}][k]);
    // the player: creeps up, is found, is warned, sets a foot on its nest, and runs from what comes of it
    DR.go(P, X, [[0,2.6,0,17],[9.4,2.6,0,14.2],[11.8,1.9,0,9.9],[14.3,1.9,0,9.9],[15.3,1.7,0,6.3],[16,1.7,0,6.2],[17.4,2.6,0,11.4],[18.6,4.8,0,13],[20.4,8.4,0,11.6],[21.2,9.2,0,10.6],[23.3,9.2,0,10.6],[26.6,9.2,0,10.6]], t, {face:D.c, back:t > 15.9 && t < 16.6}); SV.heads(X, D);
    P.look(t > 18.2 && t < 20.6 ? X.hd : t > 24.9 ? D.c : X.hd, t > 17 && t < 18.2 ? 0 : 1); DR.sneak(P, t < 12 ? 1-seg(t,11.9,12.1) : seg(t,24.2,24.5)*(1-seg(t,25.4,25.9))); if (t > 12 && t < 14.4 || t > 21 && t < 24.4) DR.brace(P, t > 13.6 && t < 14.4 ? 1.1 : .7); if (t > 13.75 && t < 14.6) P.parts.left_arm.rotation.x = -1.7;
    const aim = X.aim = V3(DR.num([[18.8,2.2],[19.4,3],[21,6.6]], t), .2, DR.num([[18.8,9.6],[19.6,11.2],[21,11.4]], t));
    SV.look(D, k === 3 ? (t < 11.7 ? null : t > 18.2 && t < 21.1 ? aim : X.pc) : null); SV.heads(X, D); const jw = X.jw;
    if (t > 13.75 && t < 15.6 || t > 16.55 && t < 17.7){ const w = X.pc.clone().sub(jw).normalize(); X.pour('roar', 30, n => X.emit('poof', jw, {n, r:.3, v:w.clone().multiplyScalar(12).toArray(), sp:2.2, life:.55, size:.36, col:'#dfe8e0', add:false, op:.3, grow:1.5})); X.pour('sand', 34, n => X.emit('poof', V3(1.8,.2,8.8), {n, flat:true, r:1.6, v:[.6,1,6], sp:2, life:.8, size:.6, col:'#d8d2a6', add:false, op:.5})); }
    // breath from its perch: drawn in, then poured after him
    const br = t > 18.95 && t < 21.05, pre = seg(t,18.05,18.9); if (t > 17.95 && t < 18.95){ DF.sip(X, jw, 40, 1.4); DF.hold(X, X.balls[0], jw, pre*.8); if (t > 18.3) DF.drip(X, 'dr', jw, 18); }
    if (br){ X.sh.visible = true; X.sh.set(jw, aim, .32); X.breath('b', jw, aim.clone().sub(jw).normalize(), {rate:64, speed:15, wide:1.2, size:.6, life:.65, drag:.25, col:'#45d2dc'}); X.pour('pool', 26, n => X.emit('dragon_breath', aim, {n, flat:true, r:1.4, v:[0,.5,0], sp:2.2, life:1.5, size:.7, col:'#3fb8c8', op:.42, grow:.8})); X.shake(.15); } else if (t >= 21.05 && t < 24.5) X.pour('pool', 10, n => X.emit('dragon_breath', V3(5.6,.3,11), {n, flat:true, r:3, v:[0,.4,0], sp:.6, life:1.5, size:.65, col:'#3fb8c8', op:.35}));
    X.glow.position.copy(br ? aim.clone().setY(2) : jw); X.glow.intensity = t > 18 && t < 21.05 ? (br ? .4 + Math.sin(t*31)*.08 : pre*1.2) : 0;
    if (t > 21.75 && t < 23.2) X.pour('lift', 40, n => X.emit('poof', V3(0,1.3,.4), {n, flat:true, r:1.6, v:[0,.7,0], sp:7, size:.85, life:.9, col:'#cfcaa6', add:false, op:.5, grow:.8}));
    if (t > 24.4 && t < 25.8) X.pour('wake', 40, n => X.emit('poof', V3(D.pt.x,.3,D.pt.z), {n, flat:true, r:1.6, v:[0,1,0], sp:4.5, size:.8, life:.9, col:'#cfcaa6', add:false, op:.45, grow:.8}));
  },
  shots:DR.shots([
    [0, {at:(X,t,u) => { const f = fwd(X.D); f.y = 0; f.normalize(); return X.D.c.clone().addScaledVector(f, -3.6+u*8.4).add(V3(f.z,0,-f.x).multiplyScalar(5.2-u*1.6)).add(V3(0,1.2-u*1.6,0)); }, on:X => X.D.c.clone().lerp(X.hd,.6), fov:60, fov2:54, follow:30, hand:3}],
    [3.4, {at:(X,t,u) => V3(3-u*.9,1.75,8.6), on:X => X.D.c.clone().add(V3(.7,-.3,0)), fov:62, fov2:48, follow:9, hand:2.2}],
    [6.9, {on:X => X.hd.clone().lerp(X.D.c,.3), a:[28,-2,4.6], b:[8,-4,3.7], fov:46, follow:5, dof:1.1}],
    [9.4, {at:(X,t,u) => V3(1.5-u*.4,1.95,17.6-u*3.6), on:X => X.hd.clone().lerp(X.pc,.5), fov:35, follow:6, hand:2, focus:(X,t) => X.pc.clone().lerp(X.hd, seg(t,9.9,10.4))}],
    [11.7, {at:(X,t,u) => V3(2.9,2.5,7-u*.4), on:X => X.hd.clone().lerp(X.D.c,.3), fov:52, dof:.6, follow:7, hand:2}],
    [13.35, {at:(X,t,u) => V3(8-u*.9,2.1,11.2-u*.9), on:X => DF.two(V3(7.6,2.1,10.8), X.pc, X.hd.clone().lerp(X.D.c,.35), .55).add(V3(0,.5,0)), fov:54, follow:8, hand:2, dof:.5}],
    [15.85, {at:(X,t,u) => V3(3.6-u*.3,2.2,6.3+u*.3), on:X => X.hd, fov:56, fov2:50, follow:8, hand:2.6, dof:.5}],
    [17.55, {at:(X,t,u) => V3(5.4-u*.5,2.2,6.6), on:X => X.hd.clone().add(V3(.3,0,0)), fov:54, fov2:46, follow:7, hand:2.2, dof:.6}],
    [19.25, {at:(X,t,u) => V3(10.4+u*.8,1.3,15), on:X => DF.two(V3(10.8,1.3,15), X.pc, X.hd, .5), fov:52, follow:7, hand:2.4, dof:.35, focus:X => X.pc}],
    [21.1, {at:(X,t,u) => V3(3.4,1.5,8), on:X => X.D.c.clone().add(V3(0,.3,0)), fov:56, fov2:68, follow:9, hand:2.6, dof:.4}],
    [23.3, {at:(X,t,u) => V3(8.4,.8,14.6), on:X => X.D.c.clone().lerp(X.pc, .42*(1-seg(X.t,23.7,24.5))), fov:52, fov2:74, follow:10, hand:2.6, dof:.4}]]),
  caps:[[3.4,'It hatched outside the Eyries and answers to none.'],[6.9,'It keeps a nest of its own.'],[10,''],[12.5,'Within 16 blocks, it growls.'],[15.5,'Step on its nest and it attacks.'],[18.8,'']],
  cues:[[.3,X => X.snd('wild_dragon/flap',.7)],[1.7,X => X.snd('wild_dragon/growl',.6)],[4.2,X => X.snd('wild_dragon/flap',1)],[5,X => { X.snd('wild_dragon/flap',1); DR.dust(X, V3(0,1.2,0), 22, 7, .8); }],[6.1,X => { X.snd('wild_dragon/shift',.9); X.shake(1.2); DR.dust(X, V3(-.8,1.2,-.6), 34, 7, 1); X.bits('end_stone', V3(-1,1.3,.4), 10, {sp:5, up:4}); }],[6.4,X => { X.shake(1.2); DR.dust(X, V3(1.2,1.2,0), 30, 7, 1); X.bits('crusted_end_stone', V3(1.4,1.3,.4), 10, {sp:5, up:4}); }],
    ...[7.1,7.6,8.1].map(a => [a, X => X.snd('wild_dragon/fidget',.6,1+a%1*.1)]),[9.7,X => X.snd('wild_dragon/shift',.4)],[10.8,X => X.snd('wild_dragon/murmur',.6,1.1)],[11.85,X => X.snd('wild_dragon/shift',.8,1.1)],[12.6,X => X.snd('wild_dragon/growl',.8,.95)],
    [13.7,X => { X.snd('wild_dragon/roar',1,1.12); X.shake(1.4); }],...[14.1,14.5,14.9].map(a => [a, X => X.shake(1)]),[15.25,X => { X.shake(1); DR.dust(X, V3(0,1.2,1.4), 20, 6, .8); }],[15.95,X => X.snd('wild_dragon/growl',.9,1.2)],[16.55,X => { X.snd('wild_dragon/roar',1); X.shake(1.4); }],[17,X => X.shake(1)],
    [18.95,X => { X.snd('wild_dragon/shoot',1,.9); X.shake(.7); }],[21.5,X => X.snd('wild_dragon/shift',.7)],[21.85,X => { X.snd('wild_dragon/flap',1); X.shake(1.4); DR.dust(X, V3(0,1.2,0), 40, 9, 1); X.bits('crusted_end_stone', V3(0,1.3,.6), 10, {sp:5, up:4}); }],[22.7,X => X.snd('wild_dragon/flap',.9)],[23.7,X => X.snd('wild_dragon/growl',.9)],[24.7,X => { X.snd('wild_dragon/flap',1,1.05); X.shake(1.4); }],[25.8,X => X.snd('wild_dragon/flap',.7)]],
  more:[
  // ---- its day: it scans the ground as it flies, sets back a lost Chain Post, sleeps curled, gets up and stretches
  {dur:16.2, uses:X => [X.D, X.P],
  set(X){ X.post = X.blk('chain_post', 8, .75, 12, {s:1.5}); X.scl = window.WK.itemModel('dragon-scale', .045); X.scl.visible = false; X.s.add(X.scl); },
  upd(t, X){ const D = X.D, P = X.P, k = t < 3.7 ? 0 : t < 7.3 ? 1 : t < 11.5 ? 2 : 3; DF.quiet(X); X.sw.visible = false; DF.cut(X, 'a'+k); X.scl.visible = false; X.post.visible = k > 0; D.hurt(0); P.hurt(0);
    if (k === 0){ RG(D, t, {id:'a0', K:[[0,-21,9,-28],[1.3,-9,6,-12],[2.5,1.6,4.4,1.6],[3.7,13,6.4,14],[4.4,20,8.6,20]], st:[[0,'FLY']], calls:[[2.6,'shake_off']]}); DR.go(P, X, [[0,-3,0,12.6],[4,1,0,13.8]], t, {}); SV.heads(X, D); P.look(D.c, 1); SV.look(D, t < 2.6 ? D.c.clone().addScaledVector(fwd(D), 9).add(V3(Math.cos(1)*DR.num([[0,-9],[.5,-9],[.8,7],[1.5,7],[1.8,-6],[2.4,-6]], t),0,0)).setY(0) : null); SV.heads(X, D);
    } else if (k === 1){ const A = V3(8,.4,12), u = seg(t,5.35,5.75), stream = t > 4.95 && t < 6.05; RG(D, t, {id:'a1', K:[[3.7,17,7,-7],[4.6,11.2,4.4,4.2],[5.9,9.8,3.8,6.8],[6.6,3,5.6,13],[7.3,-7,9.4,23]], face:[[0,null],[4,null],[4.7,-.35],[5.95,-.35],[6.5,null]], st:[[0,'FLY'],[4.05,'HANG'],[6.1,'FLY']], calls:[[4.35,'replant']], beat:[6.3,.1]});
      X.post.visible = t > 5.35; X.post.scale.set(1.5, 1.5*Math.max(.02,u), 1.5); X.post.position.y = .75*Math.max(.02,u); DR.go(P, X, [[3.7,3.4,0,14.4],[7.3,4.6,0,13.4]], t, {face:A}); SV.heads(X, D); P.look(t < 5 ? D.c : A, 1); SV.look(D, t > 4.2 && t < 6.2 ? A : null); SV.heads(X, D);
      if (stream){ const d = A.clone().sub(X.jw); X.pour('st', 90, n => { for (let i=0;i<n;i++) X.emit('dragon_breath', X.jw.clone().lerp(A, Math.random()), {n:1, r:.2, v:d.clone().normalize().multiplyScalar(5).toArray(), sp:.4, life:.5, size:.55, col:'#5fe6f0', op:.7}); }); X.sh.visible = true; X.sh.set(X.jw, A, .5); } X.glow.position.copy(A).y = 1.6; X.glow.intensity = stream ? .7 : 0;
    } else { X.post.visible = true; X.post.scale.setScalar(1.5); X.post.position.y = .75; P.g.visible = false; P.on = V3(0,0,20);
      RG(D, t, k === 2 ? {id:'a2', K:[[0,0,1,0]], face:[[0,.3]], st:[[0,'REST'],[8.6,'WAKE']], calls:[[6.6,'dream',1,8.5]]} : {id:'a3', K:[[0,0,1,0]], face:[[0,.3]], st:[[0,'PERCH']], calls:[[10.55,'wing_stretch'],[13.95,'shed_scale']]}); SV.heads(X, D);
      { const a = 14.6, u = cl((t-a)/.6); if (t < a || !X.scA) X.scA = D.ready ? D.wpos('shed_scale') : V3(1,3,0); const B = V3(2.4,1.3,3.6), s0 = X.scA; X.scl.visible = t > a; X.scp = s0.clone().lerp(B, u); X.scp.y = lerp(s0.y,1.3,u*u) + (u >= 1 ? .06*Math.sin(t*2.2) : .2*Math.sin(u*9)); X.scp.x += Math.sin(u*7)*.4*(1-u); X.scl.position.copy(X.scp); X.scl.rotation.y = t*2.4; }
      SV.look(D, t > 15 ? X.scp : null); SV.heads(X, D); if (t < 8.4 && (t-7.3)%1.2 < .45) X.pour('zz', 14, n => X.emit('poof', X.jw, {n, r:.15, v:[.5,.5,1], sp:.3, life:1.1, size:.28, col:'#a9c8d8', add:false, op:.4, grow:1.2})); } },
  shots:DR.shots([
    [0, {on:X => X.hd.clone().lerp(X.D.c,.35), a:[-52,5,6.4], b:[-24,14,5.4], fov:56, follow:22, hand:2.6}],
    [1.75, {at:(X,t,u) => V3(6.4,.8,14.6), on:X => X.D.c.clone().setY(X.D.c.y-1), fov:74, fov2:62, follow:11, hand:3, dof:.4}],
    [3.7, {at:(X,t,u) => V3(9.4-u*.6,1.2,15.6), on:X => X.D.c.clone().lerp(V3(8,1,11), .34), fov:62, fov2:58, follow:7, hand:2, dof:.4}],
    [5.15, {at:(X,t,u) => V3(6.4-u*.8,1.1,17), on:(X,t) => V3(7.6,1.2,12).lerp(X.hd, .4*(1-seg(t,5.9,6.3))), fov:58, fov2:48, follow:7, hand:2, focus:X => V3(8,1,12), dof:.7}],
    [7.3, {on:X => X.hd.clone().add(V3(0,.2,0)), a:[70,18,4], b:[56,12,3.7], fov:48, follow:4, dof:1}],
    [8.7, {on:X => X.hd.clone().lerp(X.ct,.4), a:[-24,0,6.4], b:[-12,-6,6], fov:54, follow:4, hand:1.8}],
    [11.5, {at:(X,t,u) => V3(-4.6+u*.8,4.6,6.4), on:X => X.D.c.clone().add(V3(1,.5,0)), fov:54, fov2:50, follow:5, hand:2}],
    [14, {at:(X,t,u) => V3(4.8-u*.5,2.3,7.4-u*.6), on:X => X.scp.clone().lerp(X.ct,.5), fov:58, fov2:52, follow:6, hand:1.6, focus:X => X.scl.visible ? X.scp : X.ct, dof:.5}]]),
  caps:[[.4,'It keeps its own stretch of islands.'],[3.8,'Where a Chain Post is lost, it sets a new one.'],[7.4,'It sleeps curled up on its nest.'],[11.5,'Weathered wings, still good.'],[13.9,'It sheds a scale there now and then.'],[15.9,'']],
  cues:[[.4,X => X.snd('wild_dragon/flap',.6)],[2.2,X => { X.snd('wild_dragon/flap'); X.shake(.8); }],[3.2,X => X.snd('wild_dragon/flap',.7)],[4.2,X => X.snd('wild_dragon/flap',.8)],[4.95,X => X.snd('wild_dragon/shoot',.7,.8)],[5.7,X => { X.snd('chainbound_crawler/clank',1,.7); X.shake(1.2); X.emit('dragon_breath', V3(8,.5,12), {n:26, flat:true, r:.8, v:[0,1.4,0], sp:3, life:1, size:.7, col:'#5fe6f0', op:.6}); X.bits('end_stone', V3(8,.2,12), 12, {sp:4, up:4}); }],[6.3,X => X.snd('wild_dragon/flap')],[7.5,X => X.snd('wild_dragon/breath',.6)],[8.7,X => X.snd('wild_dragon/murmur',.7,.9)],[9.9,X => X.snd('wild_dragon/shift',.7)],[12,X => X.snd('wild_dragon/fidget',.7)],[14,X => X.snd('wild_dragon/shift',.7,1.1)],[15.2,X => X.emit('end_rod', X.scp, {n:7, sp:.8, v:[0,.4,0], size:.15, life:.8})]]},

  // ---- left alone it watches what moves about its nest, a Scutter or a player, and lies down again when they have gone
  {dur:12.8, uses:X => [X.D, X.P],
  set(X){ X.SC = X.mob('scutter', {s:1.15}); },
  upd(t, X){ const D = X.D, P = X.P, S = X.SC, k = t < 4.3 ? 0 : t < 8.3 ? 1 : 2; DF.quiet(X); DF.cut(X, 'w'+k); D.hurt(0); P.hurt(0); X.sw.visible = false; S.g.visible = k === 0; P.g.visible = k > 0;
    const K = [[0,6.4,0,11.4],[1.3,2.6,0,10.8],[2.3,2.3,0,10.8],[3.3,-3,0,11.2],[4.3,-9,0,12]], sp = DR.pth(K, t); sp.y = Math.max(0, X.floor(sp.x, sp.z)); S.g.position.copy(sp); S.g.rotation.y = -1.6 + .1*Math.sin(t*3); S.seq2([[0,'run'],[1.25,'idle_sniff',1.4,1],[2.25,'run']], t, .15); X.sc = sp.clone().add(V3(0,.5,0));
    RG(D, t, [{id:'w0', K:[[0,0,1,.4]], face:[[0,.2]], st:[[0,'PERCH']], calls:[[.35,'sniff'],[2.5,'bristle']]},
      {id:'w1', K:[[0,0,1,.4]], face:[[0,.2]], st:[[0,'PERCH']], calls:[[4.75,'notice'],[6.5,'shift_feet']]},
      {id:'w2', K:[[0,0,1,.4]], face:[[0,.2]], st:[[0,'REST_WATCH'],[10.7,'REST']]}][k]);
    DR.go(P, X, k < 2 ? [[4.3,-3.4,0,14.8],[6.4,1,0,15],[8.3,5,0,15]] : [[8.3,1.6,0,13.4],[9,2.6,0,15],[11.4,6.6,0,22],[12.8,8.6,0,26]], t, {ground:k < 2}); SV.heads(X, D); if (k === 1) P.look(X.hd, .9);
    SV.look(D, k ? (t < 10.6 ? X.pc : null) : X.sc); SV.heads(X, D); if (k === 2 && t > 11.6 && t < 12.2) X.pour('zz', 16, n => X.emit('poof', X.jw, {n, r:.15, v:[.5,.4,1], sp:.3, life:1.1, size:.28, col:'#a9c8d8', add:false, op:.4, grow:1.2})); },
  shots:DR.shots([
    [0, {at:(X,t,u) => V3(5.6-u*.7,1.5,12.9), on:X => DF.two(V3(5.2,1.5,12.9), X.sc, X.hd, .36), fov:56, follow:7, hand:1.6, dof:.6, focus:(X,t) => X.sc.clone().lerp(X.hd, seg(t,1.2,1.8))}],
    [2.4, {on:X => X.hd.clone().lerp(X.ct,.5), a:[56,10,5], b:[42,12,4.4], fov:50, follow:6, hand:1.6}],
    [4.3, {at:(X,t,u) => V3(-2+u*1.6,1.4,18.6), on:X => DF.two(V3(-1.2,1.4,18.6), X.pc, X.hd, .5), fov:48, follow:6, hand:2, dof:.5, focus:X => X.hd}],
    [6.4, {at:(X,t,u) => X.hd.clone().add(V3(-1.5-u*.3,.7,-1.7)), on:X => X.pc.clone().lerp(X.hd,.3), fov:54, follow:7, hand:2, dof:.4, focus:X => X.pc}],
    [8.3, {at:(X,t,u) => V3(-1.6+u*.6,2.4,8.6-u*1.6), on:X => X.hd.clone().lerp(X.D.c,.35), fov:56, fov2:48, follow:5, hand:1.6, dof:.5, focus:X => X.hd}]]),
  caps:[[.4,'On its nest, it watches what moves about.'],[4.6,'It watches you too, within 48 blocks.'],[8.8,'Leave it be, and it lies down again.'],[12.2,'']],
  cues:[[.3,X => X.snd('scutter/step',.5)],[.6,X => X.snd('wild_dragon/shift',.7)],[1.6,X => X.snd('wild_dragon/fidget',.7)],[2.65,X => X.snd('wild_dragon/murmur',.9)],[4.8,X => X.snd('wild_dragon/shift',.8,1.1)],[7,X => X.snd('wild_dragon/growl',.35,.85)],[8.9,X => X.snd('wild_dragon/murmur',.7,.9)],[10.8,X => X.snd('wild_dragon/shift',.8)],[11.6,X => X.snd('wild_dragon/breath',.8)]]},

  // ---- hunting: the strafe, a long look and the charge, the rake that lands, and gold for whoever flies
  {dur:17.1, slow:[[10.32,10.62,.35]], uses:X => [X.D, X.P],
  set(X){ X.G = X.player('#d0b03d'); X.wings = window.WK.mobG('elytra', {clip:'glide'}); X.G.g.add(X.wings); },
  upd(t, X){ const D = X.D, P = X.P, G = X.G, Q = G.parts, k = t < 2.9 ? 0 : t < 8.1 ? 1 : t < 12.4 ? 2 : 3; DF.quiet(X); X.sw.visible = true; DF.cut(X, 'b'+k); D.hurt(0); P.hurt(0); G.g.visible = k === 3; const T = t - [0,2.9,8.1,12.4][k];
    if (k === 0){ const B = V3(3.6,.2,14.4); RG(D, t, {id:'b0', K:[[0,3.4,9.2,-15],[1,2.6,6.2,-3.4],[1.8,1,5,5.4],[2.9,-8.4,8.4,17],[3.5,-14,11,24]], st:[[0,'FLY']], calls:[[1.06,'spit']], beat:[1.4,.3]}); DR.go(P, X, [[0,6.8,0,13.2],[1,4,0,14.4],[1.9,.4,0,14.9],[2.9,-2.6,0,13.4]], t, {face:D.c}); SV.heads(X, D); P.look(D.c, .8); SV.look(D, t < 1.95 ? X.pc : null); SV.heads(X, D);
      if (t > .4 && t < 1.45) DF.sip(X, X.jw, 45, 1.4); const u = (t-1.48)/.5, m = X.balls[0]; if (u < 0) X.b0 = null; m.visible = t > .6 && u < 1; if (u < 0){ m.position.copy(X.jw); m.scale.setScalar(.01); DF.hold(X, m, X.jw, seg(t,.6,1.4)*.9); } else if (u < 1){ X.b0 = X.b0 || X.jw.clone(); m.scale.setScalar(.6); m.position.copy(X.b0).lerp(B, u); X.pour('tr', 90, n => X.emit('dragon_breath', m.position, {n, r:.35, v:[0,.2,0], sp:.8, life:.6, size:.55, col:'#5fe0ea', op:.6})); } else DF.pool(X, 'pl', B, 2.4, 26); X.glow.position.copy(u > 1 ? B.clone().setY(2) : m.position); X.glow.intensity = u > 1 ? .5 : seg(t,.5,1.4);
    } else if (k === 1){ // it hangs back and looks him over, sidling, a foot half put out; then it rises, growling, dragging the air in; and comes
      const tg = V3(4,0,14), a = V3(.6,0,-1.4), d = DR.flat(tg, a), y = Math.atan2(d.x, d.z); RG(D, t, {id:'b1', K:[[2.9,-3.4,3.2,2],[4.7,.4,2.8,1],[5.9,.6,4.8,-1.4],[6.04,.6,4.7,-1.3],[6.62,4,.1,14],[7,7.2,1.2,24],[7.6,4.6,4.6,32],[8.1,-3,7.4,33],[8.4,-8,8,30]], face:[[2.9,.55],[4.7,y],[6.04,y],[6.2,null]], st:[[2.9,'HANG'],[6.02,'CHARGE'],[7,'FLY']], gather:q => q > 4.6 && q < 6.02 ? seg(q,4.6,5.95) : 0, calls:[[3.05,'hesitate']], beat:[7.3,.2]});
      const C0 = V3(4,0,14), R0 = V3(8.6,0,12.4); if (!DR.roll(P, t, 6.2, C0, R0, .62)) DR.go(P, X, t < 6.5 ? [[2.9,5.6,0,15],[4.6,4,0,14],[6.2,4,0,14]] : [[6.82,R0.x,0,R0.z],[8.4,R0.x+.2,0,R0.z]], t, {face:t < 6.5 ? D.c : V3(12,0,30)}); SV.heads(X, D); if (t < 6.2 || t > 6.83) P.look(D.c, 1); if (t < 6.2) DR.brace(P, .8); SV.look(D, t < 6 ? X.pc : null); SV.heads(X, D);
      if (T > .3 && T < 1.8 && T%.6 < .25) X.pour('teeth', 40, n => X.emit('dragon_breath', X.jw, {n, r:.25, v:fwd(D).multiplyScalar(2.2).add(V3(0,-.7,0)).toArray(), sp:.7, life:.7, size:.36, col:'#5fe6f0', op:.7}));
      if (T > 1.75 && T < 3.1){ const u = seg(T,1.75,3); DF.drag(X, 'in', V3(1.4,0,6), X.ct, 6, 30+30*u, 7+4*u); DF.heave(X, 'hv', V3(.4,1,.6), 3, .6*u, 'crusted_end_stone'); DF.sip(X, X.jw, 40, 1.5); X.glow.position.copy(X.jw); X.glow.intensity = 1.2*u; if (T > 2) DF.drip(X, 'dr', X.jw, 20); } if (T > 3.4 && T < 4.5) X.pour('wake', 46, n => X.emit('poof', V3(D.pt.x,.3,D.pt.z), {n, flat:true, r:1.6, v:[0,1,0], sp:5, size:.85, life:1, col:'#cfcaa6', add:false, op:.45, grow:.8}));
    } else if (k === 2){ // the rake, across the field; he picks the wrong ground
      const z = 13, hit = 2.33, S0 = V3(2.6,0,14.7), S1 = V3(8.4,0,16.2); RG(D, t, {id:'b2', K:[[8.1,-19,4.4,7],[8.9,-17.6,2.6,13],[9.68,-17.4,2.2,13],[9.9,-13.4,1,13],[10.98,13,.9,13],[11.5,24,2,12],[12.4,36,8,6]], face:[[0,null],[8.1,1.2],[8.6,1.57],[9.8,1.57],[10,null]], st:[[8.1,'HANG'],[9.68,'CHARGE'],[11.1,'FLY']], gather:q => q > 8.2 && q < 9.7 ? seg(q,8.2,9.6) : 0});
      if (!DR.thrown(P, T, hit, S0, S1, -1.45, {h:1.7, air:.7, lie:.55, up:.7})) DR.go(P, X, T < hit+.1 ? [[8.1,.2,0,11],[9,.2,0,11],[9.9,2.4,0,14.5],[10.4,2.6,0,14.7]] : [[8.1,S1.x,0,S1.z]], t, {face:D.c}); DF.sore(P, T, [hit]); SV.heads(X, D); if (T < hit){ P.look(D.c, 1); DR.brace(P, seg(T,1.3,1.8)); } SV.look(D, T < 1.6 ? X.pc : null); SV.heads(X, D);
      if (T > .2 && T < 1.65){ const u = seg(T,.2,1.5); X.pour('blow', 40+44*u, n => { for (let i=0;i<n;i++){ const s = Math.random() < .5 ? -1 : 1, x = -14+Math.random()*7; X.emit('poof', V3(x, Math.max(0, X.floor(x, z+s*2))+.3, z+s*(1.3+Math.random()*1.2)), {n:1, r:.3, v:[9+10*u*Math.random(),.9+Math.random(),s*.5], sp:1, drag:.7, life:1.1, size:.65, col:'#d8d2a6', add:false, op:.5, grow:.7}); } }); DF.sip(X, X.jw, 34, 1.5); X.glow.position.copy(X.jw); X.glow.intensity = 1.1*u; X.shake(.1+.3*u); } if (T > 1.75 && T < 2.95) X.pour('claw', 60, n => { for (let i=0;i<n;i++){ const x = D.c.x+.6; if (Math.abs(x) < 20) X.bits('end_stone', V3(x, .3, z+(Math.random() < .5 ? -1 : 1)*(1.3+Math.random()*.8)), 1, {sp:3, up:4.5}); } });
      if (T > 1.7 && T < 2.95) X.pour('wake', 44, n => X.emit('poof', V3(D.pt.x,.3,D.pt.z), {n, flat:true, r:1.4, v:[2,1.3,0], sp:4, size:.8, life:.9, col:'#cfcaa6', add:false, op:.5, grow:.7}));
    } else { // the chain from its own jaws
      const fire = 1.3, hook = 1.68, down = 2.4, L0 = V3(9,12.4,8), L1 = V3(4.4,0,15.6); RG(D, t, {id:'b3', K:[[12.4,-1.4,4,-1],[17.1,-1.4,4.6,-1]], face:[[0,.75]], st:[[12.4,'HANG']], gather:q => q > 12.45 && q < 13.65 ? seg(q,12.45,13.45) : 0, calls:[[12.4+fire-.42,'spit']]}); const K = [[0,22,17,-16],[.9,14.6,14,-1.4],[1.5,10.2,12.8,6.4],[hook+.05,L0.x,L0.y,L0.z]]; X.wings.visible = T < hook+.1;
      if (T < hook){ const p = DR.pth(K, T), v = DR.pth(K, T+.1).sub(DR.pth(K, T-.1)); if (v.length() > .02) X.gy = Math.atan2(v.x, v.z); DR.body(G, p, X.gy || 0, 1.42, .2, .18*Math.sin(t*2)); Q.head.rotation.x = Q.hat.rotation.x = -1.1; Q.right_arm.rotation.set(.25,0,.2); Q.left_arm.rotation.set(.25,0,-.2); Q.right_leg.rotation.set(.06,0,.04); Q.left_leg.rotation.set(-.06,0,-.04); G.gc = p; }
      else if (T < down){ const u = (T-hook)/(down-hook), p = L0.clone().lerp(L1, Math.sin(u*1.57)); p.y = lerp(L0.y, 0, u*u); DR.body(G, p, -2.4, -1.2-u*.35, .5); const f = Math.sin(t*22)*.4; Q.right_arm.rotation.set(-2.5+f,0,.7); Q.left_arm.rotation.set(-2.3-f,0,-.7); Q.right_leg.rotation.set(-.7-f,0,.1); Q.left_leg.rotation.set(-.4+f,0,-.1); Q.head.rotation.set(-.3,0,0); Q.hat.rotation.copy(Q.head.rotation); G.gc = p; }
      else { if (!DR.thrown(G, T, down-.02, L1, V3(3,0,17.4), -2.4, {h:.45, air:.3, lie:.65, up:.8})) DR.go(G, X, [[0,3,0,17.4]], t, {face:D.c}); else G.on = V3(3.6,0,16.6); G.gc = G.on.clone(); } X.gcc = (G.gc || L0).clone().add(V3(0,.5,0)); DF.sore(G, T, [hook]);
      DR.go(P, X, [[12.4,-5,0,15.4],[14.6,-5,0,15.4],[15.8,.6,0,17.6],[17.1,.9,0,17.6]], t, {face:X.gcc}); SV.heads(X, D); P.look(X.gcc, 1); SV.look(D, X.gcc); SV.heads(X, D); if (T > .1 && T < fire){ X.pour('go', 50, n => X.emit('end_rod', X.jw, {n, r:.4, v:[0,-.3,0], sp:.8, life:.4, size:.38, col:'#f2d98a'})); DF.sip(X, X.jw, 40, 1.5, '#f2d98a'); X.glow.position.copy(X.jw); X.glow.color.set('#f2d98a'); X.glow.intensity = seg(T,.1,fire)*1.4; } else X.glow.color.set('#3a96ff'); if (T > fire && T < 3) X.ch1.set(X.jw, X.jw.clone().lerp(X.gcc, cl((T-fire)/(hook-fire))), T > hook ? .5 : 0); } if (k !== 3) X.glow.color.set('#3a96ff'); },
  shots:DR.shots([
    [0, {on:X => X.hd.clone().lerp(X.D.c,.2), a:[24,-14,5.4], b:[14,-18,4.4], fov:54, follow:20, hand:3}],
    [1.35, {at:(X,t,u) => V3(-2.8,1,17.8), on:(X,t) => DF.two(V3(-2.8,1,17.8), X.pc, X.D.c, .45-.3*seg(t,1.9,2.4)), fov:68, follow:10, hand:3, dof:.4}],
    [2.9, {on:X => X.hd.clone().lerp(X.ct,.4), a:[-16,-14,6.4], b:[8,-10,5.2], fov:52, follow:8, hand:2}],
    [4.75, {at:(X,t,u) => V3(6.4-u*.2,1.3,17.6), on:X => DF.two(V3(6.3,1.3,17.6), X.pc, X.D.c, .5), fov:46, fov2:62, follow:14, hand:3, dof:.4}],
    [6.7, {at:(X,t,u) => V3(5.6,.9,8), on:X => DF.two(V3(5.6,.9,8), X.pc, X.D.c, .45), fov:58, follow:9, hand:3, dof:.4}],
    [8.1, {at:(X,t,u) => V3(5.6-u*.6,1.6,17.6), on:X => DF.two(V3(5.3,1.6,17.6), X.pc, X.D.c, .5), fov:58, fov2:50, follow:9, hand:2, dof:.35}],
    [9.95, {at:(X,t,u) => V3(6.4+u*3.2,.8,18.8), on:X => DF.two(V3(7.6,.8,18.8), X.pc, X.D.c, .34), fov:64, fov2:58, follow:13, hand:4, dof:.35}],
    [12.4, {on:X => X.hd.clone().lerp(X.ct,.2), a:[-14,-14,4.8], b:[6,-18,4.2], fov:54, follow:9, hand:2.4}],
    [13.5, {at:X => X.gcc.clone().add(X.gcc.clone().sub(X.D.c).setY(0).normalize().multiplyScalar(4)).add(V3(1.6,-2.3,.8)), on:X => DF.two(X.gcc.clone().add(X.gcc.clone().sub(X.D.c).setY(0).normalize().multiplyScalar(4)).add(V3(1.6,-2.3,.8)), X.gcc, X.D.c, .45), fov:62, follow:18, hand:3, dof:.3}],
    [14.35, {at:(X,t,u) => V3(-2.4+u,1.3,20.6), on:X => DF.two(V3(-3,1.3,21.6), X.gcc || V3(9,12,8), X.D.c, .4), fov:62, fov2:50, follow:12, hand:3, dof:.3}]]),
  caps:[[.2,'It strafes, and spits as it passes.'],[3,''],[4.5,'It rears up, growling. Then it comes straight at you.'],[8.1,'Stay out from under its claws.'],[12.5,'Gold at its jaws means a chain for a flier.'],[14.5,'It outruns wings. Turn, or take cover.'],[16.8,'']],
  cues:[[.3,X => X.snd('wild_dragon/growl',.9,1.15)],[1.48,X => { X.snd('wild_dragon/shoot'); X.shake(1); }],[1.98,X => { DF.puff(X, V3(3.6,0,14.4), 2.6); X.shake(1.6); }],[2.1,X => X.snd('wild_dragon/flap')],
    [3.1,X => X.snd('wild_dragon/growl',.8,.8)],[3.9,X => X.snd('wild_dragon/flap',.7)],[4.65,X => { X.snd('wild_dragon/growl',1,1.05); DR.dust(X, V3(.4,1.3,0), 26, 8, .8); }],[5.2,X => X.snd('wild_dragon/flap')],[6,X => X.snd('wild_dragon/roar',.8,1.1)],[6.62,X => { X.snd('wild_dragon/flap',1,.85); X.shake(2.2); DR.dust(X, V3(4,.2,14), 36, 8, 1); X.bits('end_stone', V3(4,.3,14), 14, {sp:7, up:5}); }],
    [8.2,X => X.snd('wild_dragon/rake',1,.95)],[9.7,X => X.snd('wild_dragon/flap')],[10.43,X => { X.snd('wild_dragon/flap',1,.8); X.shake(3); X.emit('crit', V3(2.6,1.2,14.7), {n:24, r:.4, sp:6, life:.6, size:.34, add:false}); X.bits('end_stone', V3(2.6,.3,14.7), 20, {sp:7, up:6}); }],[11.15,X => DR.dust(X, V3(7.6,.2,16), 14, 4, .7)],
    [12.5,X => X.snd('chainbound_crawler/clank',.7,.8)],[12.9,X => X.snd('chainbound_crawler/clank',.8,1)],[13.3,X => X.snd('chainbound_crawler/clank',.9,1.25)],[13.7,X => { X.snd('chainbound_crawler/lash'); X.shake(1); }],[14.8,X => { X.shake(2.2); DR.dust(X, V3(4.4,.2,15.6), 30, 7, .8); }]]},

  // ---- cornered it adds two more; then it dies on its own nest
  {dur:20.6, slow:[[5.25,5.55,.4]], uses:X => [X.D, X.P],
  set(X){ X.loot = DF.drops(X, ['wing','dragon-scale','dragon-scale',...Array(8).fill('xp-orb')], V3(1.2,1,3.6)); X.fl = X.lamp(V3(), '#9fe8ff', 0, 22); },
  upd(t, X){ const D = X.D, P = X.P, k = t < 1.9 ? 0 : t < 7.2 ? 1 : t < 11 ? 2 : 3; DF.quiet(X); X.sw.visible = true; DF.cut(X, 'c'+k); D.hurt(0); P.hurt(0); X.loot(t-19.0+.35); X.fl.intensity = 0; const T = t - [0,1.9,7.2,11][k];
    if (k === 0){ RG(D, t, {id:'c0', K:[[0,1,3,0],[1.9,1,4,0]], face:[[0,.2]], st:[[0,'HANG']], gather:() => .6, calls:[[.02,'roar_air']]}); DR.go(P, X, [[0,2.8,0,11]], t, {face:D.c}); SV.heads(X, D); P.look(D.c, 1); DR.brace(P, seg(t,.4,.6)); SV.look(D, X.pc); SV.heads(X, D); if (t > .5) DF.rush(X, 'run', V3(1,0,2), 11, 100, 11); if (t > .55) X.pour('roar', 36, n => X.emit('dragon_breath', X.jw, {n, r:.3, v:X.pc.clone().sub(X.jw).normalize().multiplyScalar(5).toArray(), sp:1.6, life:.4, size:.3, col:'#6fe0ea', op:.4, grow:1.2}));
    } else if (k === 1){ const B = V3(2.4,0,13.4), hit = 3.45, wv = 3.8; X.bb = B; RG(D, t, {id:'c1', K:[[1.9,1,10,-6],[3,2,9.4,0],[4.6,2.4,11,2],[5.35,2.4,X.low ?? -.1,13.4],[6.5,2.4,X.low ?? -.1,13.4],[7.2,.6,3,8]], face:[[1.9,.3],[4.6,.3],[4.7,null],[5.3,-.5],[5.4,-.5]], st:[[1.9,'HANG'],[4.62,'CHARGE'],[5.35,'HANG'],[6.6,'FLY']], gather:q => q < 4.62 ? seg(q,1.95,4.5) : q < 5.35 ? 1 : 0}); 
      const S0 = V3(7.6,0,16.6), S1 = V3(9.9,0,18.6); if (!DR.thrown(P, T, wv, S0, S1, -2.4, {h:1, air:.5, lie:.4, up:.6})) DR.go(P, X, T < wv+.1 ? [[1.9,-.4,0,15],[2.9,2.4,0,13.4],[3.2,2.4,0,13.4],[5.1,7.6,0,16.6]] : [[1.9,S1.x,0,S1.z]], t, {face:D.c}); DF.sore(P, T, [wv]); SV.heads(X, D); if (T < wv) P.look(D.c, T > 1.3 && T < 3 ? .4 : 1); SV.look(D, T < 2.6 || T > hit+.3 ? X.pc : null); SV.heads(X, D); if (T > 1.1 && T < hit){ DF.heave(X, 'hv', B, 2.8, .1+.9*seg(T,1.3,hit)); X.lit1.color.set('#aef6ff'); X.lit1.position.copy(B).y = 4; X.lit1.intensity = .6*seg(T,1.1,hit); } DF.surge(X, 'sg', B, 1.8, 7.4, (T-hit-.02)/.62);
      if (T > .2 && T < 2.6){ X.pour('eye', 22, n => X.emit('end_rod', X.hd, {n, r:.5, sp:.7, v:[0,0,0], life:.5, size:.4, col:'#e8fffb'})); DF.sip(X, X.ct, 30, 2, '#aef6ff'); } if (T > 2.7 && T < hit) X.pour('fall', 50, n => X.emit('end_rod', D.c, {n, r:1.2, v:[0,12,0], sp:2, life:.5, size:.32, col:'#aef6ff'}));
    } else if (k === 2){ const c = V3(0,0,4), a0 = 1.15, a1 = -.95, ang = lerp(a0, a1, cl((T-1.35)/1.9)), dir = V3(Math.sin(ang),0,Math.cos(ang)), on = T > 1.35 && T < 3.25, aim = c.clone().addScaledVector(dir, 9.5).setY(.2); RG(D, t, {id:'c2', K:[[7.2,0,4.2,1.8],[11,0,4.6,1.8]], face:[[7.2,.5],[8.5,.45],[10.4,-.35]], st:[[7.2,'HANG']], gather:q => q < 8.55 ? seg(q,7.25,8.4) : 0, calls:[[7.42,'breath_air']]}); DR.go(P, X, [[7.2,-1.6,0,15.4],[8.5,-1.6,0,15.4],[9.5,-5,0,16.4],[10.2,-6.4,0,17.2],[11,-6.8,0,17.6]], t, {face:D.c}); SV.heads(X, D); P.look(T > 1.2 && T < 3.3 ? aim : D.c, .8); SV.look(D, T > .15 && T < 3.4 ? aim : X.pc); SV.heads(X, D);
      if (T > .15 && T < 1.35){ DF.drag(X, 'in', V3(1,0,9), X.jw, 7, 34, 7); if (T > .5) DF.drip(X, 'dr', X.jw, 30); DF.hold(X, X.balls[0], X.jw, seg(T,.2,1.3)*.9); X.glow.position.copy(X.jw); X.glow.intensity = 1.5*seg(T,.2,1.3); DF.sip(X, X.jw, 50, 1.6); }
      if (on){ X.sh.visible = true; X.sh.set(X.jw, aim, .5); X.breath('b', X.jw, aim.clone().sub(X.jw).normalize(), {rate:60, speed:18, wide:1.2, size:.6, life:.7, drag:.25, col:'#45d2dc'}); X.pour('gr', 56, n => X.emit('dragon_breath', c.clone().addScaledVector(dir, 3+Math.random()*12), {n, flat:true, r:1, v:[0,1.1,0], sp:1.3, life:1, size:.75, col:'#4fdcea', op:.5, grow:.8})); X.glow.position.copy(aim).y += 2; X.glow.intensity = .7; X.shake(.2); } [1.8,2.4,3].forEach((q, i) => { if (T > q){ const w = lerp(a0, a1, cl((q-1.35)/1.9)); DF.pool(X, 'q'+i, V3(Math.sin(w)*9.2, .2, 4+Math.cos(w)*9.2), 1.8, 12); } });
    } else { // low over the field; two blows, and the second is the last. It flies home, and dies over its nest
      const H = [12.05,12.6], up = seg(t,14.8,18.8), late = t > 15.9; RG(D, t, {id:late ? 'c4' : 'c3', K:[[11,2.4,.5,10.2],[12.75,2.4,.7,10.2],[13.5,1.2,3.2,4.4],[14.3,.1,3.4,-.2],[15,0,3.2,0],[18.95,0,4.6,0]], face:[[0,.35],[12.75,.35],[13.2,3.4],[13.7,3.4],[14.6,4.6],[15.89,5.9],[15.9,.25],[18.8,-.5]], spent:1, st:[[11,'HANG'],[12.8,'FLY'],[14.3,'DEATH']], age:q => q-14.3+(q > 15.9 ? 5.3 : 0), calls:SV.hit(H)}); SV.sore(D, t, H); D.g.visible = t < 18.98;
      DR.go(P, X, [[11,7,0,18],[11.9,4,0,13.9],[12.8,4,0,13.9],[13.8,4.4,0,12.6],[19,4.2,0,11.6],[19.9,2.7,0,7.4],[20.6,2.5,0,7.3]], t, {face:D.c}); SV.heads(X, D); P.look(t > 18.9 ? V3(1.2,1.2,3.6) : t < 12.8 ? X.ct : D.c, 1); H.forEach(h => P.swing(t, h-.16)); SV.look(D, t < 12.7 ? X.pc : null); SV.heads(X, D); if (t > 14.6 && t < 18.9){ X.pour('die', lerp(6, 50, up), n => X.emit('end_rod', X.ct, {n, r:1.7, v:[0,1.3,0], sp:1.5, life:1.2, size:.28, col:'#9fe8ff'})); X.fl.position.copy(X.ct); X.fl.intensity = up*1.2*(.8+.2*Math.sin(t*19)); } } },
  shots:DR.shots([
    [0, {on:X => X.hd.clone().lerp(X.D.c,.3), a:[24,-14,7.4], b:[14,-10,5.8], fov:54, follow:9, hand:3}],
    [1.9, {at:(X,t,u) => V3(-1.4+u*.6,.9,18.6), on:X => DF.two(V3(-1,.9,18.6), X.pc, X.D.c, .52), fov:64, follow:8, hand:2.4, dof:.25}],
    [4.72, {at:X => X.D.c.clone().add(V3(-2.6,4.2,-2.4)), on:X => X.D.c.clone().lerp(X.bb || V3(), .3), fov:70, follow:24, hand:4, dof:.3}],
    [5.18, {at:(X,t,u) => V3(3.8-u*.3,1.5,24), on:X => DF.two(V3(3.6,1.5,24), X.pc, X.D.c, .52), fov:54, follow:9, hand:3, dof:.3}],
    [7.2, {at:(X,t,u) => V3(-4.8+u*.6,1.5,18), on:X => DF.two(V3(-4.4,1.5,18), X.pc, X.D.c, .5), fov:60, follow:7, hand:2, dof:.3}],
    [8.15, {on:X => X.jw.clone().lerp(X.hd,.4), a:[62,2,5.2], b:[48,0,5.6], fov:54, follow:9, hand:3}],
    [9.2, {at:(X,t,u) => V3(-7.4-u*1.2,1.5,20.6+u*1.6), on:X => DF.two(V3(-8,1.5,21.4), X.pc, X.hd, .5), fov:58, follow:8, hand:3, dof:.35}],
    [11, {at:(X,t,u) => V3(8.6-u*.5,1.2,16.4), on:X => DF.two(V3(8.4,1.2,16.4), X.pc, X.ct.clone().lerp(X.hd,.5), .55), fov:62, follow:9, hand:3, dof:.4}],
    [12.95, {at:(X,t,u) => V3(7.8-u*.5,1.5,14.6), on:X => DF.two(V3(7.6,1.5,14.6), X.pc, X.D.c, .6), fov:52, follow:8, hand:2, dof:.3}],
    [15.9, {on:X => X.hd.clone().lerp(X.ct,.5), a:[-46,-12,6.4], b:[-18,-10,5.6], fov:52, follow:6, hand:2}],
    [17.9, {at:(X,t,u) => V3(8.6,1.8,11.4-u), on:(X,t) => X.D.c.clone().setY(5.2), fov:58, follow:7, hand:2, dof:.3}],
    [19.15, {at:(X,t,u) => V3(-1.6+u*.4,2.2,8.6), on:X => V3(2.1,1.5,4.9), fov:58, fov2:54, follow:7, hand:1.6, dof:.6}]]),
  caps:[[.1,'Cornered, it fights harder.'],[2.2,'It drops where you stood. Move, then jump the shock.'],[7.3,'Run the way its breath is not going.'],[11,''],[13,'It dies over its own nest.'],[17,''],[19,'No Heart. In time, another takes the nest.']],
  cues:[[.1,X => { X.snd('wild_dragon/phase'); X.shake(1); }],[.8,X => X.shake(1.4)],[1.2,X => X.shake(1.2)],[2.1,X => X.snd('wild_dragon/dive',1,.62)],[4.6,X => X.snd('wild_dragon/roar',.8,1.2)],[5.35,X => { X.shake(3.4); const c = V3(2.4,.2,13.4); DF.gust(X, c, 2.4, 42, 13); X.bits('end_stone', c, 28, {sp:11, up:8}); X.emit('explosion', c.clone().add(V3(0,.6,0)), {n:6, r:2, v:[0,.3,0], sp:3, size:1.8, life:.6, add:false, op:.8}); X.snd('threshold_keeper/slam',.9,1.1); }],[6.6,X => X.snd('wild_dragon/flap')],
    [7.25,X => X.snd('wild_dragon/sweep',1,1.1)],[8.55,X => X.snd('wild_dragon/shoot')],[9.2,X => X.snd('wild_dragon/shoot',.8,.85)],[9.9,X => X.snd('wild_dragon/shoot',.7,.8)],...[12.05,12.6].map(a => [a, X => { X.snd('wild_dragon/hurt',1,a > 12.3 ? .9 : 1); X.shake(1); X.emit('crit', X.pc.clone().lerp(X.ct,.4), {n:16, r:.3, sp:5, life:.5, size:.3, add:false}); }]),
    [13.1,X => X.snd('wild_dragon/flap',.8,.85)],[14.3,X => X.snd('wild_dragon/death')],...[17.7,18.1,18.5].map((a, i) => [a, X => { X.emit('explosion', X.ct.clone().add(V3((i-1)*2,(i%2)*1.2,.7)), {n:4, r:1.1, v:[0,.3,0], sp:2, size:1.8, life:.5, add:false, op:.95}); X.shake(1); }]),[18.95,X => { X.flash(X.ct, '#dff8ff', 4, 1); X.emit('explosion', X.ct, {n:10, r:1.6, v:[0,.3,0], sp:4, size:2.6, life:.7, add:false, op:.95}); X.emit('end_rod', X.ct, {n:50, r:1, v:[0,1,0], sp:12, life:1, size:.38, col:'#bff4ff'}); X.shake(2.6); }]]}
  ]});

// ---------- Sky Dragon: a ride on its back, up over the rim, a long look at you, and off again; and what an arrow brings ----------
const VG = (D, t, p) => SV.fly(D, t, {s:.8, ...p});
trailer('sky-dragon', {...AIR, title:'Veilwing', dur:20.7, biome:'high_roost', haze:'#4aa6b8', hazeK:.85, top:'#0e3a4a', still:15.1, fog:[45,175], amb:.33, key:.5, rim:.95, rimCol:'#aef0ff', fill:.16, slow:[[14.95,15.3,.45]],
  set(X){
    // the Elder Perch: a waist of obsidian under a wide flat crown, on its crag
    X.land(12, (x,z,d,n) => ({h: d < 5 ? 0 : (n-.5)*3, b: n > .8 ? 'cobbled_void_slate' : 'end_stone'}), {deep:16, core:'obsidian'});
    for (let k=1;k<=9;k++) for (let a=-10;a<=10;a++) for (let b=-10;b<=10;b++){ const d = Math.hypot(a,b) + (hn(a>>1,b>>1,4)-.5)*(k < 7 ? .7 : 1.3), R = k < 7 ? 5.2-k*.3 : [5.6,7.6,8.8][k-7]; if (d < R) X.put(a, k, b, k === 9 ? (Math.hypot(a+1,b+1) < 4.6 ? (hn(a,b,6) > .5 ? 'crusted_end_stone' : 'worn_end_stone') : 'end_stone') : k === 8 ? 'end_stone' : k === 7 ? 'void_slate' : (hn(a,k,b+3) > .75 ? 'crying_obsidian' : 'obsidian')); }
    for (const [x,z,h] of [[-7,-3,2],[-6,-4,1],[7,-4,2],[6,-5,1],[-7,4,1],[7,3,1]]) if (X.has(x,9,z)) for (let k=1;k<=h;k++) X.put(x, 9+k, z, 'stormglass'); X.put(-5,10,2,'scale_pile'); X.put(5,10,-3,'scale_pile'); for (const [x,z] of [[-6,1],[4,-6],[5,-6],[-7,0]]) if (X.has(x,9,z)) X.put(x, 10, z, 'end_stone');
    SET.far(X, [[-34,2,-40,9],[40,-8,-38,10],[-14,12,-66,8],[34,14,-68,9],[4,-22,-46,12],[-56,-10,6,9],[-46,8,46,9],[16,-6,64,12],[52,2,30,9],[-50,6,-8,6],[-64,14,30,8]]);
    X.D = X.mob('sky-dragon', {s:.8}); X.E = X.mob('sky-dragon', {s:.8}); for (const D of [X.D, X.E]){ D.still = true; D.way = SV.VEIL; } X.P = X.player('#aa4424');
    const bx = window.WK.bx, bow = new TH.Group(), wd = '#6b4a2c'; bx(bow,0,0,0,.06,.34,.09,wd); for (const s of [1,-1]){ bx(bow,0,s*.24,-.05,.06,.2,.09,wd); bx(bow,0,s*.38,-.12,.06,.16,.09,wd); bx(bow,0,s*.48,-.2,.06,.12,.09,wd); } bx(bow,0,0,-.2,.02,.94,.02,'#d8d8d8'); bow.position.set(0,-.66,.06); bow.rotation.x = Math.PI/2; X.P.parts.left_arm.add(bow); X.bow = bow;
    X.arrow = new TH.Group(); bx(X.arrow,0,0,0,.07,.07,1,'#8a6a44'); bx(X.arrow,0,0,.54,.12,.12,.12,'#cfd6d8'); bx(X.arrow,0,0,-.42,.2,.03,.22,'#f2f2f2'); bx(X.arrow,0,0,-.42,.03,.2,.22,'#f2f2f2'); X.s.add(X.arrow);
    X.scale = window.WK.itemModel('dragon-scale', .045); X.s.add(X.scale); X.glow = X.lamp(V3(0,11,-6), '#7fe8ff', .5, 14);
    X.gust = (k, at, rate=44, r=2.4, sp=8) => X.pour(k, rate, n => X.emit('poof', at, {n, flat:true, r, v:[0,.7,0], sp, size:.9, life:1, col:'#dfe9da', add:false, op:.45, grow:.8}));
    X.clouds = (rate, off) => X.pour('cl', rate, n => { for (let i=0;i<n;i++) X.emit('cloud', X.D.c.clone().addScaledVector(fwd(X.D), off).add(V3((Math.random()-.5)*24,(Math.random()-.5)*14,(Math.random()-.5)*14)), {n:1, r:0, v:[0,0,0], sp:.2, life:1.5, size:.8, col:'#cdeff2', op:.28}); });
    X.puffs = (to, k=.9) => { const w = to.clone().sub(X.jw).multiplyScalar(k).toArray(); X.pour('puff', 7, n => X.emit('poof', X.jw, {n, r:.18, v:w, sp:.4, life:.8, size:.22, col:'#e8f6f4', add:false, op:.35})); };
  },
  upd(t, X){
    const D = X.D, E = X.E, P = X.P, Y = 9, k = t < 3.4 ? 0 : t < 6.4 ? 1 : t < 17 ? 2 : 3; D.g.visible = E.g.visible = true; X.dfk === 'm'+k || (X.dfk = 'm'+k, P.ty = P.gy = undefined);
    VG(D, t, [{id:'m0', K:[[-1,-60,20,33],[0,-49.5,23,27],[1.2,-36.5,26,19],[2.4,-26.5,25.4,8.5],[3.4,-18.6,22.4,-.6],[4.4,-10,18,-9]], st:[[0,'FLY']], beat:[1.1,.02]},
      {id:'m1', K:[[3.4,-3.4,-9.5,-29],[4.3,-2.2,-1.5,-21.6],[5,-.4,7.2,-15.4],[5.7,1.2,13.6,-9],[6.4,2.4,17.4,-1],[7,3,19,7]], st:[[3.4,'FLY']], calls:[[4.95,'roar_air']], beat:[4.9,.02]},
      {id:'m2', K:[[6.4,-19,21,-31],[7.2,-9.4,16.4,-18],[7.9,-2,12.2,-8],[8.8,0,Y,-4.5],[14.35,0,Y,-4.5],[14.95,.1,11.3,-3.4],[15.7,.9,14.4,2.6],[16.4,2.4,17.4,10],[17.4,6,21,22]], face:[[6.4,null],[7.6,null],[8.5,.14],[14.6,.14],[15.4,null]], st:[[6.4,'FLY'],[7.1,'HANG'],[7.9,'LAND'],[13.75,'TAKEOFF']], calls:[[10.65,'sniff',1,13.75]]},
      {id:'m3', K:[[17,-21,16.4,-25],[18.2,-8.5,16.2,-20],[19.24,2.4,16.6,-17],[20,9.4,17.6,-13],[20.7,12.8,18.4,-7.4],[21.4,13,19,-1]], st:[[17,'FLY']], calls:[...SV.hit([19.24]),[19.3,'roar_air']], beat:[18.9,.05]}][k]);
    VG(E, t, k === 0 ? {id:'e0', seed:11, K:[[0,-26,25,-4],[3.4,4,31,-24]], st:[[0,'FLY']]} : k < 3 ? {id:'e1', seed:11, K:[[3.4,40,6,-44],[7,4,15,-54],[11,-38,19,-50],[17,-66,22,2]], st:[[3.4,'FLY']]} : {id:'e2', seed:12, K:[[17,-46,13,-50],[21,-4,18,-56]], st:[[17,'FLY']]}); SV.sore(D, t, [19.24]);
    // the player: blown back from the rim; kept still under its nose; watches it go over him; looses an arrow
    DR.go(P, X, k < 2 ? [[0,1.7,Y,-5.4],[5,1.7,Y,-5.4],[5.6,2,Y,-3.6],[6.4,2,Y,-3.3]] : k === 2 ? [[6.4,1.9,Y,4.7],[9.7,1.9,Y,4.7],[10.8,.9,Y,2.5],[13.35,.9,Y,2.5],[14.3,2.7,Y,5.9],[15.6,2.6,Y,5.9],[17,2.6,Y,5.9]] : [[17,1.4,Y,3.2],[21,1.4,Y,3.2]], t, {face:D.c, back:t < 6.4}); SV.heads(X, D); const face = P.on.clone().add(V3(0,1.5,0));
    SV.look(D, k === 0 ? D.c.clone().addScaledVector(fwd(D), 20).add(V3(DR.num([[.6,0],[1.3,-14],[2.1,-14],[2.7,12]], t),-5,0)) : k === 1 || k === 2 && t > 8.2 && t < 13.9 ? face : k === 3 && t > 19.5 ? face : null); SV.heads(X, D); P.look(X.hd);
    if (t > 4.8 && t < 6.2 || t > 7.9 && t < 9.4) DR.brace(P, .9); if (k === 2) DR.sneak(P, seg(t,14.45,14.8)*(1-seg(t,16,16.5)));
    const dr = t > 18 && t < 19.6 ? seg(t,18.05,18.35)*(1-seg(t,19.2,19.5)) : 0, pu = t < 18.95 ? seg(t,18.4,18.85) : 0, el = P.parts.head.rotation.x; if (dr > 0){ P.parts.left_arm.rotation.set(lerp(0,-1.5+el,dr), .15*dr, 0); P.parts.right_arm.rotation.set(lerp(0,-1.45+el,dr), -(.4+pu*.35)*dr, 0); P.parts.body.rotation.y = .25*dr; }
    if (t > 17 && t < 17.6) P.parts.left_arm.rotation.x -= 2.2*Math.sin(seg(t,17,17.6)*Math.PI);
    X.bow.visible = t > 17.25; X.scale.visible = false;
    if (t > 11.5 && t < 13.7) X.puffs(face, .8);
    // wind of its wings
    if (t > 4.7 && t < 6.2) X.pour('gust', 70, n => X.emit('poof', V3(1.4,9.3,-6.5), {n, flat:true, r:2.4, v:[0,.9,8], sp:3, life:.8, size:.6, col:'#e2efe6', add:false, op:.42, grow:.8})); if (t > 7.6 && t < 8.7) X.gust('down', V3(0,9.3,-4.5), 40); if (t > 14.2 && t < 15.5) X.gust('lift', V3(0,9.3,-4), 44); if (t > 14.9 && t < 16.2) X.pour('wash', 34, n => X.emit('poof', V3(2.4,9.3,5), {n, flat:true, r:2.6, v:[.6,.7,4.5], sp:2.4, drag:.8, size:.5, life:1, col:'#dfe9da', add:false, op:.4, grow:.8}));
    X.glow.position.set(0,11,-6); X.glow.intensity = .5; if (k === 0) X.clouds(26, 16);
    // the arrow
    const a = (t-18.88)/.36; X.arrow.visible = a > 0 && a < 1 || t > 18.35 && a <= 0; const from = P.on.clone().add(V3(-.1,1.5,-.6)); if (a > 0 && a < 1){ X.arrow.position.copy(from.clone().lerp(D.c, a)); X.arrow.lookAt(D.c); X.emit('crit', X.arrow.position, {n:1, r:0, v:[0,0,0], sp:.2, size:.16, life:.4}); } else if (X.arrow.visible){ X.arrow.position.copy(from); X.arrow.lookAt(D.c); }
  },
  shots:DR.shots([
    [0, {at:X => X.D.c.clone().add(V3(.9,2.5,-4.4).applyQuaternion(X.D.g.quaternion)), on:X => X.hd.clone().addScaledVector(fwd(X.D), 7).add(V3(0,-1.2,0)), fov:74, fov2:80, follow:12, hand:4, dof:.4}],
    [3.4, {at:(X,t,u) => V3(-.4,9.8,-1.3+u*1.8), on:X => X.pc.clone().add(V3(-1.4,.1,-3)).lerp(X.D.c, .72*seg(X.t,4.5,5)), fov:58, fov2:76, follow:9, hand:2.6, dof:.4}],
    [6.4, {at:(X,t,u) => V3(-.9+u*.3,9.85,8.7-u*.4), on:X => DF.two(V3(-.8,9.85,8.5), X.D.c, X.pc, .34), fov:62, fov2:64, follow:9, hand:2, dof:.35, focus:X => X.D.c}],
    [9.7, {at:(X,t,u) => V3(7-u*.7,10.9,3.4-u*.2), on:X => X.hd.clone().lerp(X.pc,.4), fov:60, fov2:54, follow:6, hand:1.6, dof:.6, focus:X => X.hd}],
    [11.75, {at:(X,t,u) => V3(-2.6+u*.3,10.2-u*.2,3.6-u*.2), on:X => X.jw.clone().lerp(X.hd,.45).lerp(X.pc,.3), fov:54, fov2:48, follow:7, hand:1.6, dof:.6, focus:X => X.hd}],
    [13.2, {at:(X,t,u) => V3(-1.2-u*.2,9.6,8.9), on:X => DF.two(V3(-1.3,9.6,8.9), X.D.c, X.pc, .3), fov:64, fov2:80, follow:8, hand:2.4, dof:.4}],
    [15.45, {at:(X,t,u) => V3(-1.2+u*.4,9.8,-5.6+u*.5), on:X => DF.two(V3(-1,9.8,-5.4), X.D.c, X.pc, .36), fov:78, fov2:58, follow:9, hand:2, dof:.3, focus:X => X.D.c}],
    [17, {at:(X,t,u) => V3(-.5+u*.1,10.3,.3), on:X => X.pc.clone().add(V3(0,.25,0)), fov:46, fov2:43, follow:7, hand:1.4, dof:.7, focus:X => X.pc}],
    [17.95, {at:(X,t,u) => V3(2.7-u*.3,10.9,6.2-u*.4), on:X => X.pc.clone().lerp(X.D.c,.36).add(V3(0,.3,0)), fov:50, fov2:42, follow:8, hand:1.8, dof:.35, focus:X => X.D.c}]]),
  caps:[[1,'They rule the sky biomes.'],[6.2,''],[7,'Stand still, and one may land beside you.'],[10.4,'It only wants a sniff.'],[13.3,'Run, and it is gone.'],[15.6,''],[18,'Hurt it, and it hunts you.']],
  cues:[[.6,X => X.snd('sky_dragon/flap',.8)],[1.6,X => X.snd('sky_dragon/growl',.7)],[2.8,X => X.snd('sky_dragon/flap',.6)],[4.2,X => X.snd('sky_dragon/flap',.7)],[5,X => { X.snd('sky_dragon/flap'); X.snd('sky_dragon/growl',1,1.1); X.shake(1.6); DR.dust(X, V3(1.4,9.2,-6.5), 30, 8, .9, '#e2efe6'); }],[7.2,X => X.snd('sky_dragon/flap',.8)],[8,X => X.snd('sky_dragon/flap')],
    [8.8,X => { X.snd('sky_dragon/shift',1,.9); X.shake(1.6); DR.dust(X, V3(0,9.2,-3), 40, 9, 1.1, '#dfe9da'); X.bits('end_stone', V3(1,9.3,-3), 10, {sp:6, up:5}); }],[9.12,X => { X.shake(1.9); DR.dust(X, V3(0,9.2,-6), 30, 8, 1, '#dfe9da'); X.bits('end_stone', V3(0,9.3,-6), 8, {sp:6, up:4}); }],
    [11.4,X => X.snd('sky_dragon/growl',.6,1.5)],[12.8,X => X.snd('sky_dragon/breath',.8,1.2)],[13.8,X => X.snd('sky_dragon/growl',.6,1.5)],[14.35,X => { X.snd('sky_dragon/flap'); X.shake(1.6); DR.dust(X, V3(0,9.2,-4), 40, 9, 1, '#dfe9da'); }],[15.2,X => { X.snd('sky_dragon/flap'); X.shake(1); }],[16.4,X => X.snd('sky_dragon/flap',.6)],[17.1,X => X.snd('sky_dragon/flap',.35)],
    [18.88,X => X.snd('sky_dragon/flap',.5)],[19.24,X => { X.snd('sky_dragon/hurt',.9); X.emit('crit', X.D.c, {n:26, r:.8, sp:6, v:[0,2,0], size:.5, life:.7, g:5}); }],[19.6,X => X.snd('sky_dragon/growl',1,.9)]], flat:9.06,
  more:[
  // ---- it treads a place flat and curls up; wakes, stretches, goes; and what it may leave where it lay
    {dur:16.4, uses:X => [X.D, X.P], set(X){ X.R = Array.from({length:6}, (_, i) => X.mob('skyray', {s:1.1+.4*hn(i,1,1)})); },
    upd(t, X){ const D = X.D, P = X.P, Y = 9, k = t < 3.9 ? 0 : 1; D.g.visible = true; for (const f of X.R){ f.g.visible = true; f.g.scale.setScalar(1); f.stiff = false; } X.arrow.visible = X.bow.visible = false; SV.sore(D, t, []);
      VG(D, t, k === 0 ? {id:'s0', K:[[0,0,Y,0]], face:[[0,.5]], st:[[0,'REST',.35]]} : {id:'s1', K:[[0,0,Y,0],[10.95,0,Y,0],[11.6,.4,11.2,1.1],[12.5,2.2,15.8,6],[13.6,7,21,14],[15,14,25,26],[16.4,19,27,42]], face:[[0,.35],[11.2,.35],[12.2,null]], st:[[3.9,'REST',60],[6.1,'WAKE'],[9.5,'PERCH'],[10.35,'TAKEOFF']], calls:[[4.1,'dream',1,6.05]]});
      SV.heads(X, D); SV.look(D, k && t > 9.1 && t < 10.7 ? X.R[0].g.position.clone() : null); SV.heads(X, D); const SL = X.SL = V3(1.1,Y+.42,.9), u = cl((t-11.05)/1), w = 1-u; P.g.visible = t > 12.8;
      if (k && t < 6.2) X.pour('doze', t % 2.4 < 1.1 ? 9 : 0, n => X.emit('poof', X.jw, {n, r:.15, v:fwd(D).multiplyScalar(.5).toArray(), sp:.25, life:1.3, size:.22, col:'#e8f6f4', add:false, op:.3}));
      const KR = [[0,-62,21,34],[6,-32,18,25],[8.6,-19,17,20],[11,-5,18,16],[16,26,22,10]]; X.R.forEach((f, i) => { f.fly(KR.map(k => [k[0]-Math.ceil(i/2)*.35, k[1], k[2]+Math.sin(i*2)*.6, k[3]+(i%2 ? 1 : -1)*Math.ceil(i/2)*2.2]), t, {mid:.3, bank:1.2}); f.seq2([[0,'swim',1,i*.4],[5+i*.4,'glide'],[8+i*.3,'swim']], t); });
      if (t > 10.8 && t < 12.2) X.gust('lift', V3(0,9.3,0), 44);
      // the scale: shaken loose as it rises, it turns over once in the wind of the wings and lies where the dragon sat; somebody comes for it
      if (t < 11.05 || !X.scA) X.scA = D.ready ? D.wpos('shed_scale') : V3(.2,11,.2); X.scale.visible = t > 11.05 && t < 15.5; X.scale.position.set(lerp(X.scA.x,SL.x,u)+Math.sin(u*7)*.4*w, lerp(X.scA.y,SL.y,u*u)+(u < 1 ? .5*Math.sin(u*Math.PI) : Math.abs(Math.sin((t-12.05)*9))*.3*Math.exp(-(t-12.05)*4) + .04*Math.sin(t*2)), lerp(X.scA.z,SL.z,u)); X.scale.rotation.set(Math.sin(u*9)*.8*w, t*1.5+u*3, Math.cos(u*8)*.6*w);
      DR.go(P, X, [[12.8,3.2,Y,7.4],[14.4,1.75,Y,2.5],[16.4,1.75,Y,2.5]], t, {face:SL}); X.pc = P.on.clone().add(V3(0,1.25,0)); if (t > 12.8) P.look(SL.clone().lerp(V3(-3,12.4,-6), seg(t,15.55,16)), 1); const kn = seg(t,14.5,14.9)*(1-seg(t,15.6,16)); DR.sneak(P, kn); P.parts.right_arm.rotation.x -= .75*kn; if (t > 15.2) X.scale.position.lerp(P.on.clone().add(V3(-.3,.8,-.4)), seg(t,15.2,15.5)); },
    shots:DR.shots([
      [0, {at:(X,t,u) => V3(6.4-u*.7,11.4-u*.5,7.4-u*.5), on:X => X.D.c.clone().lerp(X.hd,.45).add(V3(0,-.9,0)), fov:62, fov2:56, follow:4, hand:1.2, dof:.5}],
      [3.9, {at:(X,t,u) => X.hd.clone().add(V3(1.7-u*.2,-.25,2.7-u*.2)), on:X => X.hd.clone().lerp(X.jw,.4), fov:50, fov2:45, follow:4, hand:.6, dof:.8}],
      [6.2, {at:(X,t,u) => V3(-6.6+u*.8,10,6.8-u*.3), on:X => X.hd.clone().lerp(X.D.c,.55), fov:58, fov2:62, follow:4, hand:1, dof:.4}],
      [9, {at:(X,t,u) => V3(-5+u*.3,11.2,-5+u*.3), on:X => DF.two(V3(-4.8,11.2,-4.8), X.hd, X.R[0].g.position, .3), fov:62, fov2:58, follow:5, hand:1.2, dof:.4}],
      [10.3, {at:(X,t,u) => V3(5.6,9.6,8), on:X => X.D.c.clone(), fov:62, fov2:78, follow:9, hand:2.6, dof:.35}],
      [11.95, {at:(X,t,u) => V3(-.9+u*.2,9.8-u*.05,-1.5+u*.5), on:X => X.SL.clone().add(V3(.1,.3+.45*seg(X.lt,12.9,13.7),0)), fov:46, fov2:42, follow:9, hand:1, dof:.6, focus:X => X.SL}],
      [14.4, {at:(X,t,u) => V3(-1.2,10,.9-u*.2), on:X => X.SL.clone().lerp(X.pc,.55), fov:52, fov2:48, follow:6, hand:1.2, dof:.5, focus:X => X.pc}]]),
    caps:[[.6,'Some sleep where they perch.'],[4.4,''],[8.9,'A school of Skyrays.'],[10.8,''],[12,'Sometimes it leaves a Dragon Scale.'],[15.8,'']],
    cues:[[.5,X => X.snd('sky_dragon/shift',.7,.95)],[1.5,X => X.snd('sky_dragon/fidget',.6)],[2.6,X => { X.snd('sky_dragon/shift',.8,.85); X.emit('poof', V3(.6,9.2,1), {n:14, flat:true, r:1.6, sp:2.4, v:[0,.4,0], size:.7, life:1, col:'#dfe9da', add:false, op:.4, grow:.7}); }],[4.1,X => X.snd('sky_dragon/breath',.8,.85)],[6,X => X.snd('skyray/ambient',.5)],[6.5,X => X.snd('sky_dragon/murmur',.8,.9)],[8.5,X => X.snd('sky_dragon/shift',.7)],[9.1,X => X.snd('skyray/ambient',.6,1.1)],
      [10.9,X => { X.snd('sky_dragon/flap'); X.shake(1.4); DR.dust(X, V3(0,9.2,0), 36, 9, 1, '#dfe9da'); }],[11.85,X => X.snd('sky_dragon/flap')],[12.05,X => X.emit('end_rod', X.SL, {n:10, sp:1, v:[0,.6,0], size:.18, life:.8})],[13,X => X.snd('sky_dragon/flap',.5)],[14.2,X => X.snd('sky_dragon/flap',.3)],[15.5,X => X.emit('end_rod', X.pc, {n:10, sp:1, v:[0,.6,0], size:.16, life:.6})]]},
  // ---- awake on its perch: someone turns up on the next crag; its head comes up, one growl, and it watches them until they go; walked right up to, it throws its wings up
    {dur:17.6, uses:X => [X.D, X.P], set(X){ for (let k=-7;k<=0;k++) for (let a=-6;a<=6;a++) for (let b=-6;b<=6;b++) if (Math.hypot(a,b) + (hn(a>>1,b>>1,k+20)-.5)*1.5 < 4.9+k*.52) X.put(9+a, 9+k, 24+b, k > -1 ? (hn(a,b,3) > .8 ? 'worn_end_stone' : 'end_stone') : k > -4 ? 'end_stone' : (hn(a,k,b) > .6 ? 'cobbled_void_slate' : 'void_slate')); X.put(6, 10, 26, 'stormglass'); X.put(6, 11, 26, 'stormglass'); X.put(12, 10, 22, 'end_stone'); },
    upd(t, X){ const D = X.D, P = X.P, Y = 9, k = t < 9.5 ? 0 : 1; D.g.visible = true; X.arrow.visible = X.scale.visible = X.bow.visible = false; SV.sore(D, t, []); if (X.dfk !== 'w'+k){ X.dfk = 'w'+k; P.ty = P.gy = undefined; }
      VG(D, t, k === 0 ? {id:'w0', K:[[0,0,Y,-1]], face:[[0,.32]], st:[[0,'PERCH'],[2.95,'ALERT'],[8.6,'PERCH']], calls:[[-1.5,'set_sail',1,2.95]]} : {id:'w1', K:[[0,0,Y,-4]], face:[[0,.1]], st:[[0,'PERCH'],[10.4,'WARN'],[12.9,'ALERT'],[15.1,'PERCH']], calls:[[15.2,'ruffle']]});
      DR.go(P, X, k === 0 ? [[0,10.6,9.5,27],[.6,10.6,9.5,27],[2.2,8.6,9.5,23.2],[3.3,8.2,9.5,22.4],[6.3,8.2,9.5,22.4],[7.6,10.8,9.5,24.4],[8,10.8,9.5,24.4],[9.6,10.2,9.5,26]] : [[9.5,1.6,Y,8.4],[10.9,1.2,Y,4.3],[11.6,1.2,Y,4.3],[13,1.8,Y,7],[13.8,2,Y,8],[17.6,2,Y,8]], t, {face:D.c, back:k === 1}); SV.heads(X, D);
      P.look(X.hd, k === 0 && t > 8 ? 0 : 1); DR.brace(P, k ? seg(t,10.6,10.9)*(1-seg(t,14,14.8)) : seg(t,3.4,3.7)*(1-seg(t,5.6,6.4))*.9); DR.sneak(P, k ? seg(t,11.5,11.75)*(1-seg(t,16,16.6)) : seg(t,7.9,8.2));
      SV.look(D, k === 0 ? (t > 3 && t < 8.6 ? X.pc : null) : t < 15.4 ? X.pc : null); SV.heads(X, D);
      if (k === 0 && t > 3.3 && t < 4.4) X.pour('gr', 24, n => X.emit('poof', X.jw, {n, r:.25, v:X.pc.clone().sub(X.jw).normalize().multiplyScalar(7).toArray(), sp:1.2, life:.8, size:.3, col:'#dff6f4', add:false, op:.4, grow:1}));
      if (t > 10.4 && t < 11.1) X.gust('fan', V3(0,9.3,-3), 44, 2.6, 10); },
    shots:DR.shots([
      [0, {at:(X,t,u) => V3(12.4-u*.8,11.4,29.6-u*1.4), on:X => DF.two(V3(12,11.4,29), X.pc, X.D.c, .6), fov:50, fov2:42, follow:6, hand:1.4, dof:.5, focus:(X,t) => X.pc.clone().lerp(X.D.c, seg(t,1,1.7))}],
      [2.75, {at:(X,t,u) => V3(6-u*.4,12.8,8.2-u*.8), on:X => X.hd.clone().lerp(X.D.c,.35), fov:56, fov2:50, follow:9, hand:1.8, dof:.5}],
      [4.9, {at:(X,t,u) => X.hd.clone().add(V3(-1.8-u*.3,.7,-2.1)), on:X => X.pc.clone().lerp(X.hd,.25), fov:56, fov2:50, follow:7, hand:1.4, dof:.4, focus:X => X.pc}],
      [7.3, {at:(X,t,u) => V3(12.6+u*.4,11.5,29.8), on:X => DF.two(V3(12.8,11.5,29.8), X.pc, X.D.c, .5), fov:46, follow:5, hand:1.4, dof:.4}],
      [9.5, {at:(X,t,u) => V3(3.9-u*.3,9.75,8.6-u*1), on:X => DF.two(V3(3.7,9.75,8.1), X.D.c, X.pc, .28).add(V3(0,1.2*seg(X.lt,10.3,10.8),0)), fov:58, fov2:62, follow:8, hand:2, dof:.35, focus:X => X.D.c}],
      [11.5, {at:(X,t,u) => V3(-4.6+u*.3,9.7,3.6-u*.2), on:X => DF.two(V3(-4.5,9.7,3.5), X.hd, X.pc, .3), fov:74, fov2:70, follow:7, hand:2, dof:.45}],
      [12.4, {at:(X,t,u) => V3(-1.4+u*.4,10,10.6-u*.3), on:X => DF.two(V3(-1.2,10,10.4), X.hd, X.pc, .36), fov:60, fov2:56, follow:6, hand:1.4, dof:.4, focus:X => X.hd}],
      [15.1, {on:X => X.hd.clone().lerp(X.D.c,.3), a:[34,2,7.4], b:[22,0,6.4], fov:52, fov2:48, follow:5, hand:1.2, dof:.5}]]),
    caps:[[.5,'Awake on its perch, it sees you 28 blocks off.'],[3.2,'Up goes its head, with one growl.'],[5.1,'It watches you until you are gone.'],[7.4,'Sneak, and it sees half as far.'],[9.7,'Walk right up, and up go its wings.'],[12.9,'Back off, and it lets you be.'],[16.4,'']],
    cues:[[.3,X => X.snd('sky_dragon/shift',.6)],[1.4,X => X.snd('sky_dragon/fidget',.6)],[3,X => X.snd('sky_dragon/shift',.8)],[3.1,X => { X.snd('sky_dragon/growl',1,.75); X.shake(.8); }],[6.4,X => X.snd('sky_dragon/breath',.7)],[8.7,X => X.snd('sky_dragon/murmur',.7)],[10.4,X => { X.snd('sky_dragon/growl',1); X.snd('sky_dragon/flap',.8,1.1); X.shake(1.4); DR.dust(X, V3(0,9.2,-2.4), 26, 9, .8, '#dfe9da'); }],[11.6,X => X.snd('sky_dragon/fidget',.9,1.2)],[12.3,X => X.snd('sky_dragon/fidget',.8,1.1)],[13,X => X.snd('sky_dragon/shift',.8)],[15.3,X => X.snd('sky_dragon/shift',.8,1.1)],[16.2,X => X.snd('sky_dragon/murmur',.8)]]},
  // ---- skyfish on the wing, and company; half way through, the one behind rolls away over the other and takes the lead
    {dur:15.4, uses:X => [X.D, X.E, ...X.R], slow:[[3.35,3.7,.4]], set(X){ X.KE = [[6,-31,32.4,-33],[7,-22,33,-37],[9,-2,34,-39],[11,17,35,-32],[13,28,36,-15],[15,28,37,5],[17,17,38,22]]; const N = []; for (let t=6.6;t<=16.5;t+=.4){ const e = line(X.KE, t), h = line(X.KE, t+.2).sub(line(X.KE, t-.2)).normalize(), ac = Math.cos((t-8.3)*Math.PI/6.4), ahead = -7.7 + 17*seg(t,10.9,14.6); N.push([t, ...e.clone().add(V3(-h.z,0,h.x).multiplyScalar(ac*20)).addScaledVector(h, ahead).add(V3(0,1.2+Math.min(1, (1-Math.abs(ac))*2.5)*8.5,0)).toArray()]); } X.KN = N; },
    upd(t, X){ const D = X.D, E = X.E, C = 3.55, k = t < 7.2 ? 0 : 1; D.g.visible = true; X.arrow.visible = X.scale.visible = X.bow.visible = false; SV.sore(D, t, []);
      const F = fwd(D); VG(D, t, k === 0 ? {id:'f0', K:[[-1,-69,53.5,-39],[0,-57,52.4,-37],[1.1,-43.5,47,-32.5],[2.4,-22.5,35.5,-26.5],[C,-4,26.8,-22],[4.4,8,25.6,-21],[5.6,21,29.4,-22.4],[7.2,36,33,-28],[8,43,34,-32]], st:[[0,'FLY'],[.75,'CHARGE'],[C,'FLY']], calls:[[C-.12,'spit']], beat:[4.1,.05]} : {id:'f1', K:X.KN, st:[[7.2,'FLY']], calls:[[10.75,'wingover']], beat:[7.6,.1]});
      E.g.visible = k === 1; VG(E, t, {id:'f2', seed:23, K:X.KE, st:[[6,'FLY']], calls:[[9,'roar_air']], beat:[8.4,.05]}); SV.heads(X, E); X.ejw = X.jw; X.ehd = X.hd; SV.heads(X, D); const ehd = X.ehd.clone();
      SV.look(D, k === 0 ? (t < C-.4 ? X.R[0].g.position : null) : t < 10.4 ? ehd : null); SV.look(E, k && t < 13 ? X.hd.clone() : null); SV.heads(X, D); const mth = X.jw, KR = [[-1,-22,31,-22],[C,-1,30,-22],[8,24,32,-22]];
      if (t > 9.6 && t < 10.7) X.pour('call', 14, n => X.emit('poof', X.ejw, {n, r:.2, v:fwd(E).multiplyScalar(16).toArray(), sp:1.4, life:.6, size:.3, col:'#dff6f4', add:false, op:.35, grow:1.2}));
      X.R.forEach((f, i) => { const row = Math.ceil(i/2), sd = i%2 ? 1 : -1, at = e => { const p = line(KR, e - row*.3).add(V3(0, Math.sin(i*2)*.6 + Math.sin(e*1.3+i)*.2, sd*row*2.3)), k = e - 2.75 - row*.08; if (i && k > 0) p.addScaledVector(V3(.5+.4*Math.sin(i*3), (i%3-1)*.7+.2, sd*1.1), 11*(1-Math.exp(-k*1.5))); return p; };
        const p = at(t), v = at(t+.1).sub(at(t-.1)).divideScalar(.2); f.inner.position.y = 0; f.g.position.copy(p); f.g.rotation.set(-Math.atan2(v.y, Math.hypot(v.x, v.z))*.8, Math.atan2(v.x, v.z), Math.sin(t+i)*.15, 'YXZ'); f.g.visible = t < 7;
        if (!i){ const k = seg(t, C-.3, C); p.lerp(mth, k); f.g.position.copy(p); if (t >= C-.05){ f.g.rotation.set(-.95, D.g.rotation.y + Math.PI/2, D.g.rotation.x + Math.sin(t*9)*.12*(1-seg(t,4.4,5.8)), 'YXZ'); } f.g.visible = t < 6.5; f.g.scale.setScalar(1-.6*seg(t,6.1,6.5)); f.seq2([[0,'swim'],[2.7,'dart',1.2],[C,'hurt'],[C+.4,'glide',.4]], t); f.stiff = t > C-.3; f.still = true; }
        else f.seq2([[0,'glide',1,i*.5],[2.75+row*.08,'dart',1.3]], t); });
      if (k === 0) X.clouds(22, 14); },
    shots:DR.shots([
      [0, {at:(X,t,u) => X.R[0].g.position.clone().add(V3(6.5-u*.5,-1.5,3.2)), on:X => X.R[0].g.position.clone().lerp(X.D.c, .1+.2*seg(X.lt,1,2)), focus:(X,t) => t < 1.3 ? X.R[0].g.position : X.D.c, fov:54, fov2:62, follow:20, hand:1.6, dof:.35}],
      [2.35, {at:(X,t,u) => V3(4.6,27.8,-13.8+u*1), on:X => X.R[0].g.position.clone().lerp(X.hd,.6), fov:60, fov2:66, follow:16, hand:3, dof:.35}],
      [4.2, {at:X => X.hd.clone().add(V3(2.4,.4,4.6)), on:X => X.hd.clone().lerp(X.D.c,.2), fov:46, fov2:40, follow:30, hand:2, dof:.5}],
      [7.2, {at:X => X.E.c.clone().addScaledVector(fwd(X.E), 19).add(V3(0,-3.5,0)), on:X => X.E.c.clone().lerp(X.D.c,.45), fov:66, fov2:58, follow:14, hand:2, dof:.3}],
      [10.4, {at:X => X.E.c.clone().addScaledVector(fwd(X.E), -15.5).add(V3(0,4,0)), on:X => X.E.c.clone().lerp(X.D.c,.6), fov:72, fov2:66, follow:14, hand:2.4, dof:.3, roll:5, roll2:-4}],
      [13.2, {at:(X,t,u) => V3(18,31-u*.5,20), on:X => X.E.c.clone().lerp(X.D.c,.55), fov:60, fov2:66, follow:9, hand:1.6, dof:.3}]]),
    caps:[[1,'It takes skyfish in one long stoop,'],[4.2,'and eats on the wing.'],[7.4,'Two will fly together a while,'],[10.6,'and change places half way.'],[14.6,'']],
    cues:[[.4,X => X.snd('skyray/ambient',.8)],[1.2,X => X.snd('sky_dragon/flap',.8,.8)],[2.8,X => X.snd('skyray/ambient',.9,1.4)],[3.5,X => { X.snd('young_dragon/eat',1,.6); X.snd('skyray/hurt',.8); X.shake(1); X.emit('crit', X.jw, {n:10, sp:3, v:[4,0,0], size:.3, life:.5}); }],[4.25,X => X.snd('sky_dragon/flap',.9)],[6.1,X => X.snd('young_dragon/eat',1,.7)],[6.5,X => X.emit('cloud', X.jw, {n:10, r:.4, sp:.8, v:[10,2,0], drag:.5, size:.4, life:.8, add:false, op:.5})],[7.7,X => X.snd('sky_dragon/growl',.9,1.2)],[8.4,X => X.snd('sky_dragon/flap',.6)],[9.5,X => X.snd('sky_dragon/growl',.8,.95)],[10.8,X => X.snd('sky_dragon/growl',.9,1.15)],[11.9,X => X.snd('sky_dragon/flap',.7)],[13.8,X => X.snd('sky_dragon/flap',.6)]]},
  // ---- hunted: two breaths, then it hangs in the air, and falls on you
    {dur:11.8, uses:X => [X.D, X.P], slow:[[8.32,8.6,.35]], set(X){ X.ball = X.orb('#c9fdff', .5); X.bl = X.lamp(V3(), '#5fe8f0', 0, 14); X.draw = (P, k, el) => { P.parts.left_arm.rotation.set(-1.5*k+el, .15*k, 0); P.parts.right_arm.rotation.set(-1.45*k+el, -.7*k, 0); }; },
    upd(t, X){ const D = X.D, P = X.P, Y = 9, L1 = V3(2,Y,3), L2 = V3(-1.8,Y,5), Z = V3(2.6,Y,4.6), OUT = V3(1.2,Y,7.4), H = 8.42, R1 = 2.3, R2 = 4.6; D.g.visible = true; X.arrow.visible = X.scale.visible = false; X.bow.visible = true; SV.sore(D, t, []);
      const ga = t < 3 ? seg(t,R1-.7,R1)*(t < R1 ? 1 : 0) : seg(t,R2-.7,R2)*(t < R2 ? 1 : 0), hg = t > 6.2 && t < H ? seg(t,6.2,7.5) : 0;
      const calls = [[-.35,'roar_air'],[R1-.4,'spit'],[R2-.4,'spit'],[6.2,'roar_air']], gather = () => Math.max(ga, hg);
      VG(D, t, t < 4.9 ? {id:'h0', K:[[-.5,-30,19,2],[0,-25,20,-4.5],[1.3,-11.6,19,-15.5],[R1,2,17.6,-17.6],[3.3,15.5,18,-15],[4,22.4,18.6,-7],[R2,19.4,19,2],[5.3,9,19.4,6]], st:[[0,'FLY']], calls, gather, beat:[1.2,.02]} : {id:'h1', K:[[4.9,16,20,-22],[5.6,9.4,20.6,-17],[6,6,20.4,-14.6],[6.5,3.6,19.6,-13.6],[7.5,2.6,19.6,-13.8],[H,2.6,8.3,3.6],[8.95,1.8,10.6,12],[9.9,-7,19,22],[10.9,-20,23,20],[11.8,-29,24,10]], face:[[4.9,null],[5.5,null],[6.3,-.04],[8.6,-.04],[9.2,null]], st:[[4.9,'FLY'],[6.1,'HANG'],[7.5,'CHARGE'],[H,'FLY']], calls, gather, beat:[6.6,.3]});
      const hit = DR.thrown(P, t, H, Z, OUT, Math.PI, {h:1.4, air:.65, lie:.9, up:1}), rl = DR.roll(P, t, 2.5, L1, L2, .7);
      if (!hit && !rl){ DR.go(P, X, [[0,2,Y,3],[2.5,2,Y,3],[2.51,-1.8,Y,5],[4.75,-1.8,Y,5],[5.6,2.6,Y,4.6],[H,2.6,Y,4.6],[H+.01,1.2,Y,7.4],[12,1.2,Y,7.4]], t, {face:D.c}); const el = P.parts.head.rotation.x, k = t < 1.9 ? seg(t,.3,.7)*(1-seg(t,1.7,1.9)) : 0; if (k > 0) X.draw(P, k, -.5*k); if (t > 6.2 && t < 7.4 || t > 10.9) DR.brace(P, .8); }
      SV.heads(X, D); SV.look(D, t < H ? X.pc : null); SV.heads(X, D); if (!hit && !rl) P.look(X.hd);
      // breath gathers in its jaws, and flies; then the ground under him shakes as it drops
      if (hg){ if (t > 7.1) DF.heave(X, 'hv', Z, 3.8, .15+.85*seg(t,7.1,H)); if (t > 7.5) X.pour('wing', 46, n => X.emit('cloud', D.c, {n, r:3, flat:true, v:[0,3,0], sp:.6, life:.7, size:.7, col:'#e6f6f6', op:.55})); X.glow.position.copy(D.c); X.glow.intensity = 1.6*hg*(1-seg(t,7.6,8.1)); X.pour('eye', 26, n => X.emit('end_rod', X.hd, {n, r:.6, v:[0,0,0], sp:.8, life:.5, size:.5, col:'#e8fffb'})); } else X.glow.intensity = 0;
      const u = t > 4 ? (t-R2)/.6 : (t-R1)/.6, B = t > 4 ? L2 : L1; if (u < 0 || t < R1 || X.dt === 0) X.from = null; if (u >= 0 && !X.from) X.from = X.jw.clone(); X.ball.visible = u >= 0 && u < 1; X.ball.scale.setScalar(.7); if (ga > .02){ DF.hold(X, X.ball, X.jw, ga*1.2); if (ga > .4) DF.drip(X, 'dr', X.jw, 24); } else if (X.ball.visible){ X.ball.position.copy(X.from.clone().lerp(B, u)); X.pour('trail', 90, n => X.emit('dragon_breath', X.ball.position, {n, r:.4, v:[0,.2,0], sp:.8, life:.6, size:.6, col:'#5fe0ea', op:.6})); } X.bl.position.copy(X.ball.visible ? X.ball.position : t > 5.2 ? V3(-1.8,10,5) : V3(2,10,3)); X.bl.intensity = X.ball.visible ? 1 : t > 2.9 && t < 7.5 ? .6 : 0;
      for (const [a, q] of [[2.9, L1],[5.2, L2]]) if (t > a && t < a+3.2) X.pour('pool'+a, 22, n => X.emit('dragon_breath', q.clone().add(V3(0,.2,0)), {n, flat:true, r:2, v:[0,.35,0], sp:.6, life:1.5, size:.75, col:'#3fb8c8', op:.4}));
      if (t > R1-.7 && t < R1 || t > R2-.7 && t < R2) X.pour('sip', 50, n => { for (let i=0;i<n;i++){ const o = V3(Math.random()-.5, Math.random()-.5, Math.random()-.5).normalize().multiplyScalar(1.4); X.emit('dragon_breath', X.jw.clone().add(o), {n:1, r:0, v:o.multiplyScalar(-2.2).toArray(), sp:0, drag:.3, life:.4, size:.26, col:'#7ff4ff', op:.7}); } });
      if (t > 8.2 && t < 8.8) X.pour('rake', 40, n => X.emit('poof', V3(D.pt.x,9.3,Math.min(7,D.pt.z)), {n, flat:true, r:1.6, v:[0,1.2,3], sp:5, size:.9, life:.9, col:'#dfe9da', add:false, op:.5, grow:.7})); },
    shots:DR.shots([
      [0, {at:(X,t,u) => V3(4.3-u*.2,10.9,6.2), on:X => X.pc.clone().lerp(X.D.c,.32).add(V3(0,.3,0)), fov:58, fov2:50, follow:8, hand:2, dof:.35}],
      [1.5, {at:X => X.hd.clone().add(X.pc.clone().sub(X.hd).setY(0).normalize().multiplyScalar(5.6)).add(V3(3,-1.4,0)), on:X => X.hd.clone().lerp(X.D.c,.2), fov:54, fov2:48, follow:30, hand:2.4, dof:.5}],
      [2.3, {at:(X,t,u) => V3(-4.6,9.9,8-u*.3), on:X => X.pc.clone().lerp(V3(1,10.4,2),.4).add(V3(0,.5,0)), fov:62, fov2:58, follow:7, hand:2.4, dof:.35}],
      [3.75, {at:X => X.hd.clone().add(X.hd.clone().sub(X.pc).normalize().multiplyScalar(4.6)).add(V3(0,1.9,0)), on:X => X.pc.clone().lerp(X.hd,.15), focus:X => X.pc, fov:54, fov2:46, follow:20, hand:2.4, dof:.35}],
      [4.85, {at:(X,t,u) => V3(5.6,9.8,8.2-u*.3), on:X => X.pc.clone().lerp(V3(-1.8,10,5),.35), fov:60, fov2:56, follow:8, hand:2.4, dof:.35}],
      [6.05, {at:(X,t,u) => V3(4,9.8,8.4), on:X => X.pc.clone().lerp(X.D.c,.62), fov:58, fov2:43, follow:9, hand:2, dof:.35}],
      [7.25, {at:(X,t,u) => V3(-5.4,12.6-u*.6,9.6), on:X => V3(2.6,9.8,4.6).lerp(X.D.c, .4*(1-seg(X.lt,8,8.5))), fov:64, fov2:60, follow:12, hand:2.4, dof:.3}],
      [8.85, {at:(X,t,u) => V3(4.4-u*.3,9.6,8.4), on:X => X.pc.clone().lerp(X.D.c,.02+.16*seg(X.lt,9.8,11)), fov:62, fov2:54, follow:7, hand:2, dof:.35}]]),
    caps:[[.5,'Now it means it.'],[1.7,'Breath gathers in its jaws. Move.'],[3.6,'Twice.'],[5.8,''],[6.3,'Then it hangs in the air, roaring,'],[7.4,'and falls on you.'],[9.4,'']],
    cues:[[.2,X => X.snd('sky_dragon/growl',1,.9)],[1.1,X => X.snd('sky_dragon/flap',.7)],[1.6,X => X.snd('sky_dragon/growl',.8,1.6)],[2.3,X => X.snd('sky_dragon/shoot',1,1.1)],...[[2.9,2,3],[5.2,-1.8,5]].map(([a,x,z]) => [a, X => { X.snd('sky_dragon/shoot',.5,.7); X.shake(1.6); X.flash(V3(x,10,z),'#6fc8ff',1.4,.4); X.emit('dragon_breath', V3(x,9.5,z), {n:40, r:.5, sp:6, v:[0,2,0], life:.9, size:.8, col:'#6fe0ea', op:.6}); X.bits('end_stone', V3(x,9.3,z), 12, {sp:7, up:5}); }]),
      [3.3,X => X.snd('sky_dragon/flap',.7)],[3.9,X => X.snd('sky_dragon/growl',.8,1.6)],[4.6,X => X.snd('sky_dragon/shoot',1,1.1)],[6.75,X => { X.snd('sky_dragon/growl',1,1.3); X.shake(1); }],[7.5,X => X.snd('sky_dragon/flap',1,.7)],
      [8.42,X => { X.snd('sky_dragon/flap',1,.85); X.snd('sky_dragon/growl',.8,1.1); X.shake(2.8); X.flash(V3(2.6,10.4,4.6),'#aef6ff',1.4,.35); X.emit('crit', X.pc, {n:20, sp:4, v:[0,2,1], size:.3, life:.6, g:5}); DR.dust(X, V3(2.6,9.2,4), 26, 7, .9, '#dfe9da'); X.bits('end_stone', V3(2.6,9.3,4.4), 14, {sp:7, up:5}); }],[9.3,X => X.snd('sky_dragon/flap',.8)],[10.9,X => X.snd('sky_dragon/growl',.7)]]},
  // ---- badly hurt: twice in a row, a miss, and the fall
    {dur:14.6, uses:X => [X.D, X.P], slow:[[5.05,5.3,.4],[7.7,8,.35]], set(X){ X.dr = ['dragon-scale','dragon-scale','wing'].map((n, i) => { const g = window.WK.itemModel(n, .045); X.s.add(g); return g; }); },
    upd(t, X){ const D = X.D, P = X.P, Y = 9, Z1 = V3(-1,Y,2), Z2 = V3(1,Y,3.2), H1 = 1.5, H2 = 5.15, A1 = 6.55, A2 = 7.7; X.scale.visible = false; X.bow.visible = true;
      const G = [[-.4,.7,H1],[2.9,4.3,H2]], ga = Math.max(...G.map(([a, , h]) => t > a && t < h+.1 ? seg(t,a,a+1.2) : 0));
      VG(D, t, {id:'d0', K:[[-.6,-14,19.6,-12],[.7,-13,19.6,-11],[H1,-1.6,8.1,1.2],[2.1,7,11.8,7.6],[2.8,12.4,17.6,6.6],[3.1,12.6,18.6,4.2],[4.3,12.4,18.8,3],[H2,1.2,8,3],[5.7,-2.6,8.8,1.4],[6.6,-6,10.6,-1.4],[A2,-10,13,-5],[8.2,-12.8,13,-6.4],[8.8,-15.2,10.8,-7.8],[9.6,-17.6,5.6,-9.2],[10.6,-19.4,-1.8,-10.2],[12.2,-20.6,-13.8,-11]], face:[[-.6,.78],[1.7,.78],[2.2,null],[2.6,null],[3.1,-1.5],[5.2,-1.5],[5.9,null]],
        st:[[-.6,'HANG'],[.7,'CHARGE'],[H1,'FLY'],[2.9,'HANG'],[4.3,'CHARGE'],[H2,'FLY'],[A2,'DEATH']], calls:[[-.6,'roar_air'],[2.9,'roar_air'],...SV.hit([A1])], gather:() => ga, spent:t > H2 ? seg(t,H2,H2+.9) : 0, beat:[6.2,.1], age:t => t-A2}); SV.sore(D, t, [A1, A2]); D.g.visible = t < 10.6;
      const rl = DR.roll(P, t, 4.55, V3(1,Y,3.2), V3(5.6,Y,4.4), .65); if (!rl) DR.go(P, X, [[0,-1,Y,2],[.35,-1,Y,2],[1.3,3.9,Y,5],[2.7,3.9,Y,5],[3.7,1,Y,3.2],[4.55,1,Y,3.2],[4.56,5.6,Y,4.4],[9,5.6,Y,4.4],[11.2,5.6,Y,4.4],[12.4,4.4,Y,3.1],[16,4.4,Y,3.1]], t, {face:t < 10.8 ? D.c : V3(3.4,Y,2.2), back:t > 1 && t < 4});
      SV.heads(X, D); SV.look(D, t < H1 || t > 2.6 && t < 7.4 ? X.pc : null, t > H2 ? .5 : 1); SV.heads(X, D);
      if (!rl){ P.look(t < 10.9 ? D.c : t < 12.1 ? X.dr[0].position : V3(-8,12,-14), t < 10.9 ? 1 : .7); const d = t > 5.5 && t < 8.2 ? Math.max(seg(t,5.6,5.95)*(1-seg(t,A1-.25,A1-.1)), seg(t,6.8,7.1)*(1-seg(t,A2-.2,A2-.05))) : 0; if (t > 5.4 && t < 8.2) X.draw(P, .75+.25*d, P.parts.head.rotation.x*.8); if (t > 12 && t < 13) DR.sneak(P, Math.sin(seg(t,12,13)*Math.PI)); }
      X.ball.visible = false; X.bl.intensity = 0; X.glow.intensity = 0; for (const [a, , h] of G) if (t > a && t < h){ const q = seg(t,a+.3,h-.1), z = h === H1 ? Z1 : Z2; DF.heave(X, 'hv', z, 3.8, t > h-1.25 ? .15+.85*seg(t,h-1.25,h) : 0); if (t > h-.85) X.pour('wing', 46, n => X.emit('cloud', D.c, {n, r:3, flat:true, v:[0,3,0], sp:.6, life:.7, size:.7, col:'#e6f6f6', op:.55})); X.glow.position.copy(D.c); X.glow.intensity = 1.6*q*(1-seg(t,h-.75,h-.3)); X.pour('eye', 26, n => X.emit('end_rod', X.hd, {n, r:.6, v:[0,0,0], sp:.8, life:.5, size:.5, col:'#e8fffb'})); }
      const T = t < A1+.2 ? A1 : A2, a = (t-T+.22)/.22, from = X.pc.clone().add(V3(-.3,.3,-.5)); X.arrow.visible = a > 0 && a < 1; if (X.arrow.visible){ X.arrow.position.copy(from.lerp(D.c, a)); X.arrow.lookAt(D.c); X.emit('crit', X.arrow.position, {n:1, r:0, v:[0,0,0], sp:.2, size:.16, life:.4}); }
      X.dr.forEach((g, i) => { const u = t-A2-.05, e = V3([3.5,4.3,3][i], Y+.42, [2,1.6,3][i]); g.visible = u > 0 && t < 12.55+i*.12; g.position.copy(e); g.position.y = Math.max(e.y + Math.sin(t*2+i)*.05, Y+1.4+2.2*u-8*u*u); if (t > 12.25+i*.12) g.position.lerp(X.pc, seg(t,12.25+i*.12,12.55+i*.12)); g.rotation.y = t*1.3+i*2; });
      for (const h of [H1, H2]) if (t > h-.2 && t < h+.6) X.pour('rake'+h, 60, n => X.emit('poof', V3(D.pt.x,9.3,cl(D.pt.z,-7,7)), {n, flat:true, r:1.6, v:[0,1.2,0], sp:6, size:.9, life:.9, col:'#dfe9da', add:false, op:.5, grow:.7})); if (t > 5.6 && t < 7.6) X.pour('beat', 26, n => X.emit('poof', V3(D.pt.x*.8,9.3,D.pt.z*.8), {n, flat:true, r:2, v:[0,.6,0], sp:6, size:.8, life:.8, col:'#dfe9da', add:false, op:.4, grow:.7}));
      if (t > A2+.4 && t < 10.7) X.pour('trail', 20, n => X.emit('poof', D.c, {n, r:2, v:[0,1,0], sp:.6, life:1.4, size:.8, col:'#bfeef2', add:false, op:.3})); },
    shots:DR.shots([
      [0, {at:(X,t,u) => V3(4.8,9.8,8.6), on:X => X.pc.clone().lerp(X.D.c,.42), fov:58, fov2:66, follow:10, hand:2.6, dof:.3}],
      [2.05, {at:(X,t,u) => V3(-4.6,10.2,6.6-u*.3), on:X => X.pc.clone().lerp(X.D.c,.42), fov:66, fov2:56, follow:9, hand:2.4, dof:.3}],
      [4.2, {at:(X,t,u) => V3(-5.6+u*.5,9.9,8.2-u*.3), on:X => V3(2.6,9.9,3.4).lerp(X.D.c, .42*(1-seg(X.lt,4.9,5.3))), fov:66, fov2:62, follow:12, hand:2.6, dof:.3}],
      [5.45, {at:(X,t,u) => V3(7.6-u*.4,10.7,7), on:X => X.pc.clone().lerp(X.D.c,.42), fov:52, fov2:46, follow:8, hand:2, dof:.3}],
      [7.72, {at:(X,t,u) => V3(-31.5+u*1.5,11.6-u*3.4,-15+u*1), on:X => X.D.c.clone().lerp(V3(4,10,3),.12), fov:56, fov2:62, follow:7, hand:2.4, dof:.35}],
      [10.6, {at:(X,t,u) => V3(1.6,9.55,.4-u*.2), on:X => V3(3.6,9.6,2.2).lerp(X.pc, .3+.45*seg(X.lt,12.4,13)), focus:X => X.lt < 12.3 ? X.dr[0].position : X.pc, fov:56, fov2:50, follow:6, hand:1.2, dof:.45}],
      [13.1, {at:(X,t,u) => V3(9+u*1.4,12+u*1,11+u*1.8), on:X => V3(2,10,0), fov:58, fov2:60, follow:6, hand:1.2, dof:.3}]]),
    caps:[[.3,'Badly hurt, it falls twice in a row.'],[3,'Get out from under it,'],[5.5,'and a miss leaves it slow and close.'],[8.2,''],[10.9,'Its scales land at your feet.'],[13.4,'']],
    cues:[[.05,X => X.snd('sky_dragon/growl',1,1.3)],[.7,X => X.snd('sky_dragon/flap',1,.7)],...[1.5,5.15].map((a, i) => [a, X => { const z = i ? V3(1.4,9.2,2.8) : V3(-1,9.2,1.6); X.snd('sky_dragon/flap',1,.8); X.shake(2.6); DR.dust(X, z, 44, 9, 1.1, '#dfe9da'); X.bits('end_stone', z, 16, {sp:7, up:5}); }]),[2.3,X => X.snd('sky_dragon/flap',.8)],[3.4,X => { X.snd('sky_dragon/growl',1,1.3); X.shake(.8); }],[4.3,X => X.snd('sky_dragon/flap',1,.7)],[6.2,X => X.snd('sky_dragon/flap',.9,.75)],
      ...[6.55,7.7].map((a, i) => [a, X => { if (i) X.snd('sky_dragon/death',1,1); else X.snd('sky_dragon/hurt',1); X.emit('crit', X.D.c, {n:26, r:.8, sp:6, v:[0,2,0], size:.5, life:.7, g:5}); X.shake(i ? 1.4 : .6); }]),[12.5,X => X.emit('end_rod', X.pc, {n:10, sp:1, v:[0,.6,0], size:.16, life:.7})]]}
  ]});

// ---------- Young Dragon: a clumsy landing, a shy meal, a gift; then a blow, and a shadow much too big for it ----------
// The Eyas is drawn at .25 of the Sovereign (youngDragons.renderScale) and moves by SV with its own numbers (SV.YOUNG); its parent is an old Ragwing, .6 x 1.08
const YG = (D, t, p) => SV.fly(D, t, {s:.25, ...p}), PG = (M, t, p) => SV.fly(M, t, {s:.65, ...p});
// where the Eyas's head and jaws are, for the camera, the light and the dust; where the player's eyes and right hand are
const YH = (X, D, P) => { if (D.ready){ const W = SV.YOUNG; X.md = D.bone('head').localToWorld(V3(...W.eye)); X.yj = D.bone('jaw').localToWorld(V3(...W.mouth[0])).lerp(D.bone('head').localToWorld(V3(...W.mouth[1])), .5); X.yc = D.wpos('chest'); } else X.md = X.yj = X.yc = D.c.clone(); if (P){ X.pc = (P.on || P.g.position).clone().add(V3(0,1.3,0)); P.g.updateMatrixWorld(true); X.hn = V3(0,-.7,.1).applyMatrix4(P.parts.right_arm.matrixWorld); } };
const MH = (X, M) => { X.mh = M.ready ? M.bone('head').localToWorld(V3(0,-1,-14)) : M.c.clone(); X.mj = M.ready ? M.bone('jaw').localToWorld(V3(0,1,-15)) : M.c.clone(); };
trailer('young-dragon', {...AIR, title:'Eyas', dur:25.4, biome:'end_wastes', haze:'#4f8f92', hazeK:.8, top:'#12343c', still:9.3, bloom:.75, fog:[34,150], amb:.34, key:.44, rim:.7, rimCol:'#ffd9ec', fill:.18, slow:[[19.62,19.95,.4]],
  set(X){
    X.land(17, (x,z,d,n) => { const v = SET.vein(x, z, 5, 5); let h = d < 7 || z > 5 && x > -6 && x < 11 ? 0 : Math.max(0,(v-.42)*4)*cl((d-7)/4); if (d > 14.6) h -= 1; return {h, b:v > .84 ? 'worn_end_stone' : v < .14 && Math.hypot(x-1,z-3) > 9 ? 'ashen_moss' : 'end_stone'}; }, {deep:8});
    SET.far(X, [[-30,-2,-36,9],[36,6,-42,9],[4,-8,-60,13],[-54,8,-14,8],[52,-4,20,10],[-10,-6,54,11]]);
    SET.strew(X, [['chorus_litter',8],['spore_puff',7]], 15, {clear:(x,z) => Math.hypot(x,z) < 3.4 || z > 5 && x > -1 && x < 8}); SET.chorus(X, -8, -5, .9); SET.chorus(X, 9, -8, 1.1); for (const [x,z,b] of [[-3,3,'spore_puff'],[-4,2,'spore_puff'],[-3,4,'chorus_litter'],[4,-3,'spore_puff']]) if (!X.has(x,1,z)) X.put(x, 1, z, b);
    X.D = X.mob('young-dragon', {s:.25}); X.D.way = SV.YOUNG; X.D.still = true; X.M = X.mob('wild-dragon@old', {s:.65}); X.M.way = SV.RAG; X.M.still = true; X.P = X.player(); X.flank = X.P.hold('grazer-flank', .045); X.wing = window.WK.itemModel('wing', .034); X.s.add(X.wing); X.meal = window.WK.itemModel('grazer-flank', .045); X.s.add(X.meal); X.glow = X.lamp(V3(), '#3a96ff', 0, 16);
  },
  upd(t, X){
    const D = X.D, M = X.M, P = X.P, HIT = 13.5, C = [19.28,19.74]; D.g.visible = true;
    // it comes in too fast, loses the air once, and takes the ground on its front feet; begs, eats, is struck, and is gone; later it wheels far off behind its parent
    YG(D, t, t < 15.4 ? {id:'y0', K:[[-1,-23,7.6,11],[0,-17,6.4,8.8],[1,-10.6,5,6.4],[2,-4,4.2,5],[2.8,1.6,4.2,2.2],[3.4,3.6,3.7,-1.2],[4,2.6,2.7,-3.4],[4.5,.7,1.5,-2.6],[4.85,.05,.75,-.6],[5.15,0,0,0],[HIT+.3,0,0,0],[HIT+.55,-.35,1.1,-.45],[HIT+.85,-1.4,2.3,-2.7],[HIT+1.3,-3.4,4.3,-8.4],[HIT+1.9,-5.6,6.8,-17]], face:[[0,null],[4.6,null],[5.15,.88],[HIT+.3,.88],[HIT+.65,null]], st:[[0,'FLY'],[4.3,'HANG'],[5.15,'LAND'],[HIT,'TAKEOFF']], calls:[[1.05,'shake_off'],[6.75,'beg'],[10.55,'eat',1,HIT],...SV.hit([HIT])], beat:[2.9,.05]}
      : {id:'y1', K:[...Array(12)].map((_, i) => { const a = 2.3+i*.95; return [15.4+i, -4+Math.sin(a)*8, 7.4+Math.sin(i*2.1)*.7, -8+Math.cos(a)*8]; }), st:[[15.4,'FLY']], calls:[[23.3,'call']]}); SV.sore(D, t, [HIT]);
    // the parent: out of the sky over its young, hangs over him and gathers itself, growling, then comes straight at him and wheels round for more
    const B = V3(2.4,0,3.5), S0 = V3(-1.7,0,-5.6), yw = Math.atan2(B.x-S0.x, B.z-S0.z); M.g.visible = t > 15.7;
    PG(M, t, {id:'p0', K:[[15.7,-26,23,-35],[16.5,-13,12.4,-20],[17.25,-3.4,5.4,-8.4],[17.8,S0.x,3.4,S0.z],[19.2,-1.9,4.5,-6.4],[19.3,-1.8,4.4,-6.2],[C[1],2.3,-.15,2.7],[20.15,6.4,1,12],[20.8,9,5,22],[21.6,6.4,8,29],[22.5,-1.6,8.6,30],[23.5,-4,6.8,22],[24.4,-.6,4.6,11],[25.4,4,4.2,-3]], face:[[0,null],[17.1,null],[17.8,yw],[C[1],yw],[C[1]+.2,null]], st:[[15.7,'FLY'],[17.2,'HANG'],[C[0],'CHARGE'],[20.2,'FLY']], gather:q => q > 17.75 && q < 19.3 ? seg(q,17.75,19.1) : 0, beat:[16.4,.1]});
    // the player: a crouch, an open hand, a gift; the blow; then what hangs over him
    const thr = DR.thrown(P, t, C[1]-.02, B, V3(4.6,0,8.4), yw + Math.PI, {h:1.5, air:.65, lie:.45, up:.75}), aft = t > C[1]+1.8; YH(X, D, P); MH(X, M);
    if (!thr){ DR.go(P, X, aft ? [[21.5,4.6,0,8.4],[21.8,4.6,0,8.4],[22.6,4.0,0,7],[24.2,.6,0,0],[25.4,-.8,0,-6]] : [[0,3.7,0,4.0],[5.6,3.7,0,4.0],[8.2,1.95,0,1.62],[12.2,1.95,0,1.62],[HIT-.35,1.6,0,1.35],[14.3,1.6,0,1.35],[15.6,1.9,0,2.2],[17.2,1.9,0,2.2],[18.6,B.x,0,B.z]], t, {face:t < 14.7 ? X.md : t < 15.6 ? V3(-2,0,-10) : X.mh, back:!aft && t > 14}); const sn = seg(t,4.2,4.7)*(1-seg(t,12.5,12.9)); DR.sneak(P, sn); P.look(t < 14.7 ? X.md : X.mh, 1);
      const give = seg(t,8.6,9.3)*(1-seg(t,10.9,11.3)), take = seg(t,11.7,12)*(1-seg(t,12.4,12.7)); P.parts.right_arm.rotation.x -= .95*give + .8*take; P.swing(t, HIT-.12); if (t > 16.4 && t < C[1]) DR.brace(P, .85); if (t > 18 && t < C[1]) DR.sneak(P, .6*seg(t,18,18.7)); }
    YH(X, D, P); const eye = P.on.clone().add(V3(0,1.4,0)), front = D.c.clone().add(V3(Math.sin(.88)*5,.6,Math.cos(.88)*5));
    SV.look(D, t < 5.8 || t > HIT ? null : t < 8.9 ? eye : t < 10.6 ? X.hn : t < 11.5 ? null : t < 12.2 ? X.wing.position : eye); if (t > 15.7){ SV.look(M, t < 21.4 || t > 23 ? eye : null); MH(X, M); } YH(X, D, P);
    X.flank.visible = t < 10.62; X.meal.visible = t >= 10.62 && t < 11.35; if (X.meal.visible){ X.meal.position.copy(X.yj); X.meal.scale.setScalar(.62-seg(t,10.8,11.35)*.45); X.meal.rotation.set(.4, D.g.rotation.y+1.2, Math.sin(t*13)*.4); }
    // breath gathers in the parent's jaws and the ground's dust is drawn in under it; then the wind of it
    X.glow.position.copy(X.mj); X.glow.intensity = t > 17.8 && t < 20.2 ? .9*seg(t,17.8,19.1)*(1-seg(t,19.8,20.2)) : 0;
    if (t > 17.9 && t < C[0]) DF.drag(X, 'dg', S0, X.mj, 7, 16+40*seg(t,17.9,19.1), 7); if (t > 17 && t < 18.2) X.pour('down', 44, n => X.emit('poof', V3(S0.x,.4,S0.z), {n, flat:true, r:2.6, v:[.6,.7,2], sp:8, size:.8, life:.9, col:'#d6d0a8', add:false, op:.42, grow:.8})); if (t > 19.55 && t < 20.3) X.pour('wake', 60, n => X.emit('poof', V3(M.pt.x,.3,M.pt.z), {n, flat:true, r:1.8, v:[1,1.4,3], sp:6, size:.8, life:.9, col:'#d6d0a8', add:false, op:.5, grow:.8}));
    // the membrane it sheds: off its flank, and he picks it up
    const w0 = V3(-.1,.75,.1), w1 = V3(1.3,.3,.3), u = cl((t-10.75)/.7); X.wing.visible = t > 10.75 && t < 12.45; X.wing.position.copy(arc(w0, w1, u, .7)); if (u >= 1) X.wing.position.y += Math.sin(t*3)*.05; if (t > 12.1) X.wing.position.lerp(X.pc, seg(t,12.1,12.45)); X.wing.rotation.set(Math.sin(t*9)*.6*(1-u), t*2.2, 0);
  },
  shots:DR.shots([
    [0, {on:X => X.D.c, a:[-30,-4,3.3], b:[38,10,2.7], fov:52, follow:18, hand:2, dof:.7}],
    [3.2, {at:(X,t,u) => V3(2.7-u*.5,.45,2.5-u*.3), on:X => X.D.c.clone().lerp(X.md,.4*seg(X.t,5,5.4)), fov:36, fov2:46, follow:12, hand:1.6, dof:.7}],
    [5.2, {at:(X,t,u) => V3(1.75-u*.1,.42,-1.65+u*.15), on:X => X.D.c.clone().lerp(X.md,.4).add(V3(.1,-.02,.05)), fov:48, fov2:44, follow:8, hand:1.1, dof:.8}],
    [6.7, {at:(X,t,u) => V3(-1.7+u*.2,.8,.7-u*.1), on:X => X.md.clone().lerp(X.pc,.3+.1*seg(X.t,7,8)), fov:52, fov2:48, follow:7, hand:1.4, dof:.6, focus:X => X.md}],
    [8.45, {at:(X,t,u) => V3(1.95-u*.15,.75,-.05+u*.08), on:X => X.md.clone().lerp(X.D.c,.2), fov:46, fov2:40, follow:8, hand:1.1, dof:.7, focus:X => X.md}],
    [10.3, {at:(X,t,u) => V3(-.75+u*.1,.8,2.55), on:X => X.md.clone().lerp(X.pc,.42), fov:54, fov2:50, follow:5, hand:1.2, dof:.6, focus:X => X.md}],
    [12.1, {at:(X,t,u) => V3(2.6,1.05,-1.2-u*.1), on:X => X.D.c.clone().lerp(X.pc,.42), fov:52, fov2:60, follow:8, hand:1.9, dof:.5}],
    [14.75, {at:(X,t,u) => V3(3.1-u*.2,1.2,-1.2+u*.2), on:X => X.pc.clone().add(V3(0,.15,-.1)), fov:44, fov2:40, follow:9, hand:1.8, dof:.7}],
    [15.65, {at:(X,t,u) => V3(1.1-u*.1,.6,5.8-u*.3), on:X => DF.two(V3(1,.6,5.6), X.M.c, X.pc, .4), fov:60, fov2:58, follow:9, hand:2.4, dof:.35, focus:X => X.M.c}],
    [18.35, {at:(X,t,u) => V3(2.2+u*.2,2.9,.3+u*.2), on:X => X.mh.clone().lerp(X.M.c,.12), fov:46, fov2:38, follow:9, hand:1.6, dof:.5}],
    [19.2, {at:(X,t,u) => V3(9.6,1.1,1.2+u*.6), on:X => X.M.c.clone().lerp(X.pc,.45), fov:62, fov2:60, follow:10, hand:2.4, dof:.35}],
    [21, {at:(X,t,u) => V3(3.7-u*.2,.7,1.6-u*.4), on:X => DF.two(V3(3.7,.7,1.6), X.M.c, X.pc, .5*(1-seg(X.t,22.9,23.5))), fov:52, fov2:66, follow:7, hand:2.4, dof:.35}]]),
  caps:[[1.4,'An old Ragwing raises one or two.'],[5.9,'Crouch, and feed it a Grazer Flank.'],[10.9,'Once a day it sheds a Wing Membrane for you.'],[13.2,'Hurt it, though,'],[15.9,'and its parent comes.'],[21,'']],
  cues:[[.3,X => X.snd('young_dragon/flap',.7)],[1.1,X => X.snd('young_dragon/ambient',.8,1.2)],[1.7,X => X.snd('young_dragon/flap',.8)],[2.6,X => X.snd('young_dragon/flap',.7)],[3.6,X => X.snd('young_dragon/flap',.7)],[4.4,X => X.snd('young_dragon/flap',.9)],[4.8,X => X.snd('young_dragon/flap',.9)],[5.2,X => { X.snd('young_dragon/murmur',.8,1.1); X.shake(.3); DR.dust(X, V3(.3,.1,.25), 16, 2.6, .4); X.bits('end_stone', V3(.4,.15,.3), 6, {sp:2, up:2}); }],[5.7,X => DR.dust(X, V3(.5,.1,.4), 8, 1.4, .3)],
    [6.8,X => X.snd('young_dragon/ambient',.9,1.35)],[8.8,X => X.snd('young_dragon/ambient',.8,1.35)],[10.6,X => { X.snd('young_dragon/eat'); X.snd('young_dragon/flap',.5); X.emit('heart', V3(0,1.35,0), {n:3, r:.4, v:[0,.5,0], sp:.3, life:1.2, size:.2, add:false}); X.emit('dragon_breath', V3(0,.7,0), {n:12, r:.4, v:[0,.3,0], sp:.4, life:1, size:.2, col:'#7ff4ff', op:.7}); }],...[11,11.35].map(a => [a, X => X.emit('crit', X.yj, {n:5, r:.08, sp:1, v:[0,.6,0], size:.1, life:.4, g:5, col:'#c06a78'})]),[12.3,X => X.emit('end_rod', X.pc, {n:8, sp:.8, v:[0,.5,0], size:.14, life:.6})],
    [13.5,X => { X.snd('young_dragon/hurt'); X.shake(.5); X.emit('crit', X.yc, {n:12, sp:2.6, v:[0,1,0], size:.2, life:.5, g:5}); }],[13.82,X => { X.snd('young_dragon/flap'); DR.dust(X, V3(0,.1,0), 14, 3, .35); }],[14.2,X => X.snd('young_dragon/flap',.9)],[14.7,X => X.snd('young_dragon/flap',.6)],[15,X => { X.snd('wild_dragon/roar',.7,.95); X.shake(.7); }],[16.5,X => X.snd('wild_dragon/flap',.9)],[17.3,X => { X.snd('wild_dragon/flap',1,.95); X.shake(1.3); }],[17.85,X => { X.snd('wild_dragon/growl',1,.9); X.shake(.6); }],[18.5,X => X.snd('wild_dragon/flap',.8)],
    [19.28,X => X.snd('wild_dragon/dive')],[19.72,X => { X.snd('wild_dragon/rake'); X.shake(2.6); DR.dust(X, V3(2.4,.2,3.4), 40, 9, .9); X.bits('end_stone', V3(2.4,.3,3.4), 16, {sp:7, up:6}); X.emit('crit', V3(2.4,1,3.5), {n:14, sp:4, v:[1,2,2], size:.3, life:.5, g:5}); }],[20.5,X => X.snd('wild_dragon/flap',.8)],[22.2,X => X.snd('wild_dragon/flap',.5)],[23.3,X => X.snd('young_dragon/ambient',.5,1.1)],[23.9,X => X.snd('wild_dragon/growl',.8)],[24.4,X => X.snd('wild_dragon/flap',.8)]],
  more:[// ---- its own island, nobody by: it is never done; then it sleeps; then somebody comes
    {dur:23.2, uses:X => [X.D], set(X){ X.Q = X.player('#8a6a3a'); X.Qf = X.Q.hold('grazer-flank', .045); const p = window.WK.postModel(); p.position.set(-9, X.floor(-9,-3)+.02, -3); X.s.add(p); X.post = p; },
    upd(t, X){ const D = X.D, P = X.Q, Z = [0,15.7,20.3,21]; SV.sore(D, t, []); D.g.visible = true; X.Qf.visible = X.wing.visible = X.meal.visible = false; X.glow.intensity = 0;
      YG(D, t, t < 10.9 ? {id:'a0', K:[[0,0,0,0]], face:[[0,.62]], st:[[0,'PERCH']], calls:[[-.35,'practise'],[5.35,'chase_tail'],[9.1,'sneeze']]} : {id:'a1', K:[[0,0,0,0],[Z[3]+.3,0,0,0],[Z[3]+.5,-.25,.95,-.3],[Z[3]+.8,-1.6,2.1,-1.9],[Z[3]+1.3,-4.2,3.9,-6.6],[Z[3]+2,-7.6,7,-15],[Z[3]+2.8,-12,10.6,-26]], face:[[0,.75],[Z[3]+.3,.75],[Z[3]+.7,null]], st:[[0,'PERCH'],[Z[1],'REST'],[Z[2],'ALERT'],[Z[3],'TAKEOFF']], calls:[[10.5,'nod_off',1,Z[1]]]});
      DR.go(P, X, [[0,12.8,0,13.6],[18.2,11.4,0,12.2],[20.1,8.9,0,9.7],[Z[3],8.7,0,9.5],[24,8.7,0,9.5]], t, {face:D.c}); P.g.visible = t > 18; P.look(D.c); if (t > Z[3] && t < Z[3]+1.4) P.parts.left_arm.rotation.x -= 1.5*seg(t,Z[3]+.1,Z[3]+.4)*(1-seg(t,Z[3]+.9,Z[3]+1.4)); YH(X, D, P); SV.look(D, t > Z[2] && t < Z[3] ? X.pc : null); YH(X, D, P);
      if (t > 1 && t < 3.5) X.pour('fan', 16, n => X.emit('poof', V3(-.1,.15,-.1), {n, flat:true, r:.7, v:[0,.4,0], sp:2.4, size:.3, life:.7, col:'#d8d2a6', add:false, op:.4, grow:.7})); },
    shots:DR.shots([
      [0, {at:(X,t,u) => V3(2.25-u*.3,.42,1.5-u*.1), on:X => X.D.c.clone().lerp(X.md,.35).add(V3(0,.02,0)), fov:54, fov2:46, follow:5, hand:1.1, dof:.7}],
      [5.2, {at:(X,t,u) => V3(-1.1+u*.3,1.05,2.2), on:X => X.D.c.clone().lerp(X.md,.3), fov:44, fov2:40, follow:5, hand:1.2, dof:.6}],
      [8.95, {at:(X,t,u) => V3(1.6-u*.1,.62,.55), on:X => X.md.clone().lerp(X.D.c,.12), fov:46, fov2:42, follow:7, hand:1, dof:.8}],
      [10.9, {at:(X,t,u) => V3(1.75-u*.15,.55,.75), on:X => X.md.clone().lerp(X.D.c,.25), fov:46, fov2:42, follow:5, hand:.8, dof:.8}],
      [15.3, {at:(X,t,u) => V3(2-u*.55,.85+u*.1,-1.3+u*.9), on:X => X.D.c.clone().lerp(X.md,.35).add(V3(0,-.12*seg(X.lt,16,18),0)), fov:46, fov2:42, follow:4, hand:.8, dof:.7}],
      [19.2, {at:(X,t,u) => V3(-2.3,.85,-1.6+u*.1), on:X => X.D.c.clone().lerp(X.pc,.3), focus:(X,t) => X.pc.clone().lerp(X.D.c, seg(t,19.6,19.95)), fov:38, fov2:34, follow:7, dof:.5}],
      [20.25, {at:(X,t,u) => V3(1.65-u*.1,.6,.9), on:X => X.md.clone().lerp(X.D.c,.2), fov:46, fov2:42, follow:12, hand:1, dof:.7}],
      [21.03, {at:(X,t,u) => V3(-3.1,.5,-.4), on:X => X.D.c.clone().lerp(X.pc,.08*(1-seg(X.t,46.9,47.3))), fov:60, fov2:30, follow:14, hand:2, dof:.4}]]),
    caps:[[.5,'Its island is a small domain of its own.'],[3.6,''],[5.6,'It is never still for long.'],[9,''],[15.9,'Left alone, it naps.'],[19.1,''],[19.9,'Come near, and it freezes and stares.'],[21.5,'It never fights.'],[22.8,'']],
    cues:[...[.7,1.05,1.4,1.75,2.1,2.45,2.8,3.1].map(a => [a, X => X.snd('young_dragon/flap',.45,1.25)]),[3.65,X => { X.snd('young_dragon/ambient',.7,1.25); DR.dust(X, V3(.3,.1,.4), 8, 1.4, .3); }],[6.65,X => X.snd('young_dragon/murmur',.8,1.2)],[7.5,X => X.snd('young_dragon/murmur',.8,1.25)],[9.82,X => { X.snd('young_dragon/breath',1,1.4); X.shake(.25); X.emit('poof', X.yj, {n:14, r:.05, v:[1.6,.1,2], sp:.9, size:.2, life:.6, col:'#f2eee6', add:false, op:.6, grow:1}); }],[10.1,X => DR.dust(X, V3(0,.1,0), 10, 1.8, .3)],
      [11.6,X => X.snd('young_dragon/breath',.5,1)],[13.55,X => X.snd('young_dragon/ambient',.6,1.35)],[16.2,X => X.snd('young_dragon/murmur',.6,.9)],[17.6,X => X.snd('young_dragon/breath',.5,.95)],[20.32,X => X.snd('young_dragon/ambient',.9,1.4)],[21.32,X => { X.snd('young_dragon/flap',1); DR.dust(X, V3(0,.1,0), 18, 3, .4); }],[21.8,X => X.snd('young_dragon/flap',.9)],[22.2,X => X.snd('young_dragon/flap',.7)],[22.7,X => X.snd('young_dragon/flap',.5)]]},
    // ---- in play: it wiggles and pounces at a Scutter, which runs off unhurt; and, fed, it comes down near whoever fed it, and naps beside them
    {dur:17.4, uses:X => [X.D, X.Q], slow:[[4.42,4.9,.45]], set(X){ X.SC = X.mob('scutter', {s:.8}); },
    upd(t, X){ const D = X.D, Q = X.SC, P = X.Q, k = t < 7.4 ? 0 : t < 12.4 ? 1 : 2, H = 4.86; SV.sore(D, t, []); D.g.visible = true; X.Qf.visible = X.wing.visible = X.meal.visible = false; if (X.pk !== k){ X.pk = k; P.ty = P.gy = undefined; } Q.g.visible = !k; P.g.visible = !!k;
      if (!k){ const K = [[0,6.2,0,2.4],[1.2,4.2,0,3.6],[2,4,0,3.7],[3,2.6,0,3.5],[H-.1,2.45,0,3.55],[5.4,.4,0,6.8],[7.4,-4,0,13]], sp = DR.pth(K, t), v = DR.pth(K, t+.06).sub(DR.pth(K, t-.06)); sp.y = X.floor(sp.x, sp.z) + (t > H-.1 && t < H+.32 ? .5*Math.sin((t-H+.1)/.42*Math.PI) : 0); Q.g.position.copy(sp); if (Math.hypot(v.x, v.z) > .02) X.sy = Math.atan2(v.x, v.z); Q.g.rotation.y = X.sy ?? -1; Q.seq2([[0,'walk',.8],[1.25,'forage'],[2,'walk',.7],[3,'forage'],[H-.1,'run',1.2]], t, .12); X.prey = sp.clone().add(V3(0,.25,0));
        const y0 = Math.atan2(2.45,3.55); YG(D, t, {id:'b0', K:[[0,0,0,0],[4.3,0,0,0],[4.45,.2,.5,.3],[4.62,.85,1.15,1.2],[4.76,1.4,.85,2],[H,1.72,.12,2.5],[H+.06,1.75,0,2.55],[7.4,1.75,0,2.55]], face:[[0,y0+.12],[3.5,y0]], st:[[0,'PERCH'],[4.3,'FLY'],[H,'LAND']], calls:[[.75,'wonder',1,3.5],[3.5,'wiggle'],[4.3,'pounce']]}); YH(X, D); X.pc = X.prey; SV.look(D, t < 4.3 || t > H+1.4 ? X.prey : null); YH(X, D);
      } else { YG(D, t, k === 1 ? {id:'b1', K:[[7.4,-10,5.4,-4],[8.4,-4.4,4.4,-.8],[9.3,-.2,3.1,.8],[9.9,1.1,2.2,2.2],[10.4,.6,1.3,3.6],[10.75,.3,.6,3.9],[11,.3,0,3.9],[17.4,.3,0,3.9]], face:[[0,null],[10.2,null],[10.9,.72]], st:[[7.4,'FLY'],[10,'HANG'],[11,'LAND']], calls:[[8.3,'look_back']], beat:[8,.1]}
          : {id:'b2', K:[[0,.3,0,3.9]], face:[[0,.72]], st:[[0,'PERCH'],[13.3,'REST']], calls:[[10.9,'yawn',1,13.6]]});
        DR.go(P, X, k === 1 ? [[7.4,3.9,0,4.6],[8.6,3.8,0,6.6],[17.4,3.8,0,6.6]] : [[12.4,1.35,0,4.95],[17.4,1.35,0,4.95]], t, {face:D.c}); YH(X, D, P); P.look(X.md, 1); if (k === 2){ DR.sneak(P, 1); P.parts.right_arm.rotation.x -= .6*seg(t,15.7,16.3); } SV.look(D, t > 9.6 && t < 13.3 ? X.pc : null); YH(X, D, P); } },
    shots:DR.shots([
      [0, {at:(X,t,u) => V3(4.7-u*.3,.4,6.1), on:X => X.prey.clone().lerp(X.md,.5), focus:(X,t) => X.prey.clone().lerp(X.md, seg(t,.7,1.1)), fov:46, fov2:42, follow:6, dof:.7}],
      [1.9, {at:(X,t,u) => V3(1.6-u*.1,.55,1.35), on:X => X.md.clone().lerp(X.D.c,.2), fov:46, fov2:42, follow:7, hand:1, dof:.8}],
      [3.35, {at:(X,t,u) => V3(2.9,.42,-.5+u*.1), on:X => X.D.c.clone().lerp(X.prey,.06+.3*seg(X.t,52.85,53.1)), fov:50, fov2:58, follow:9, hand:1.4, dof:.4}],
      [4.95, {at:(X,t,u) => V3(3.5-u*.1,.5,1.7), on:X => X.D.c.clone().lerp(X.md,.4), fov:48, fov2:44, follow:9, hand:1.4, dof:.6}],
      [6.1, {at:(X,t,u) => V3(1.2,.85,.7), on:X => X.md.clone().lerp(X.prey,.12), fov:46, fov2:42, follow:6, hand:1.2, dof:.4, focus:X => X.md}],
      [7.4, {at:(X,t,u) => V3(1.9-u*.1,.8,10-u*.4), on:X => DF.two(V3(1.8,.8,9.8), X.pc, X.D.c, .52), fov:58, fov2:52, follow:8, hand:1.8, dof:.4}],
      [10.1, {at:(X,t,u) => V3(2.5-u*.2,.45,3.1), on:X => X.D.c.clone().lerp(X.md,.4), fov:52, fov2:46, follow:9, hand:1.3, dof:.6}],
      [12.4, {at:(X,t,u) => V3(3-u*.4,.8,2.6+u*.1), on:X => X.D.c.clone().lerp(X.md,.3).lerp(X.pc,.32), fov:50, fov2:44, follow:5, hand:1, dof:.6, focus:X => X.md}]]),
    caps:[[.5,'It plays at hunting.'],[5,'What it pounces on runs off unhurt.'],[7.8,'Fed, it stays calm a while and keeps near you.'],[13.2,'It will even nap beside you.'],[16.6,'']],
    cues:[[.6,X => X.snd('scutter/dig',.4)],[1.6,X => X.snd('young_dragon/murmur',.8,1.2)],[3.6,X => X.snd('young_dragon/murmur',.7,1.3)],[4.3,X => X.snd('young_dragon/flap',.9,1.3)],[4.88,X => { X.snd('scutter/ambient',.8,1.3); X.snd('young_dragon/ambient',.9,1.3); X.shake(.35); DR.dust(X, V3(2.2,.1,3.1), 20, 3, .4); X.bits('end_stone', V3(2.2,.2,3.1), 8, {sp:2.4, up:2}); }],[7.8,X => X.snd('young_dragon/flap',.6)],[8.7,X => X.snd('young_dragon/flap',.7)],[9.6,X => X.snd('young_dragon/ambient',.7,1.15)],[10.2,X => X.snd('young_dragon/flap',.8)],[10.7,X => X.snd('young_dragon/flap',.8)],[11.05,X => { DR.dust(X, V3(.5,.1,4.1), 14, 2.4, .35); X.snd('young_dragon/murmur',.7,1.1); }],[12.6,X => X.snd('young_dragon/breath',.6,1.1)],[14.6,X => X.snd('young_dragon/murmur',.6,.9)],[16.2,X => X.snd('young_dragon/breath',.5,.9)]]},
    // ---- killed: what it leaves, and who comes for that
    {dur:10.2, uses:X => [X.D, X.M], slow:[[2.5,2.8,.35]], set(X){ X.K = X.player('#5a3a6a'); X.K.hold('sword', .05); X.sc = window.WK.itemModel('dragon-scale', .035); X.s.add(X.sc); },
    upd(t, X){ const D = X.D, M = X.M, P = X.K, H1 = 1.5, H2 = 2.52; X.wing.visible = X.meal.visible = false;
      YG(D, t, {id:'k0', K:[[0,0,0,0],[H1+.3,0,0,0],[H1+.55,.25,.75,.35],[H2-.05,.8,1.35,1.05],[H2+.2,1.05,1.3,1.35],[H2+.75,1.35,0,1.7],[12,1.35,0,1.7]], face:[[0,.7]], st:[[0,'PERCH'],[H1,'TAKEOFF'],[H2,'DEATH']], age:q => q-H2, calls:[[-1.2,'scratch'],...SV.hit([H1])]});
      const dead = seg(t,H2,H2+.05); if (dead){ if (D.mats) D.mats.forEach(m => m.color.setRGB(1,.38,.38)); } else SV.sore(D, t, [H1]); D.g.visible = t < H2+2.6;
      DR.go(P, X, [[0,-5.6,0,-6.4],[1.35,-1.2,0,-1.4],[1.9,-1.2,0,-1.4],[2.4,-.3,0,-.3],[5.2,-.3,0,-.3],[5.9,.45,0,1.1],[7.1,.45,0,1.1],[8.7,-3,0,-2.2],[10.1,-8.6,0,-5.2],[11.5,-13,0,-7]], t, {face:t < 5.6 ? D.c : X.mh || D.c, back:t > 7 && t < 8.2}); P.swing(t, H1-.12); P.swing(t, H2-.12); YH(X, D, P);
      M.g.visible = t > 5.7; PG(M, t, {id:'k1', K:[[5.7,46,30,46],[7.1,19,15,20],[8.1,4,5.6,4.4],[9,-10,5.8,-7],[9.9,-24,13,-17],[11.1,-40,24,-30]], st:[[5.7,'FLY']], beat:[8,.02], calls:[[6.6,'roar_air']]}); MH(X, M); SV.look(M, t < 8.2 ? X.pc : null); MH(X, M);
      P.look(t < 5.2 ? D.c : t < 6.2 ? X.pc.clone().add(V3(2,-.8,2.4)) : X.mh, t < 5.2 || t > 6.2 ? 1 : .6); if (t > 6.7 && t < 8.7) DR.brace(P, .9); if (t > 5.4 && t < 6.2) DR.sneak(P, Math.sin(seg(t,5.4,6.2)*Math.PI));
      const u = t - H2, G = V3(.55,.32,2.1); X.sc.visible = u > 0 && t < 6; X.sc.position.copy(V3(1,1.4,1.2)).lerp(G, cl(u*1.6)); X.sc.position.y = Math.max(G.y+Math.sin(t*2.4)*.04, 1.4+1.8*u-7*u*u); if (t > 5.7) X.sc.position.lerp(X.pc.clone().add(V3(0,-.4,0)), seg(t,5.7,6)); X.sc.rotation.y = t*1.5;
      if (t > 7.5 && t < 8.7) X.pour('wash', 50, n => X.emit('poof', V3(M.pt.x,.3,M.pt.z), {n, flat:true, r:2.6, v:[-3,1,-3], sp:7, size:.8, life:.9, col:'#d6d0a8', add:false, op:.45, grow:.8})); },
    shots:DR.shots([
      [0, {at:(X,t,u) => V3(-1.9+u*.2,.65,2.2), on:X => X.D.c.clone().lerp(X.pc,.24), fov:56, fov2:50, follow:8, hand:1.6, dof:.5}],
      [2.15, {at:(X,t,u) => V3(3.4-u*.2,.75,-.5), on:X => X.D.c.clone().lerp(X.pc,.25).add(V3(0,.05,0)), fov:50, fov2:46, follow:8, hand:1.8, dof:.5}],
      [3.7, {at:(X,t,u) => V3(-.5+u*.2,.75,4.6-u*.2), on:X => X.D.c.clone().lerp(X.sc.position,.35+.65*seg(X.lt,5,5.3)).lerp(X.pc,.6*seg(X.lt,5.7,6.2)), fov:44, fov2:48, follow:8, dof:.6}],
      [6.4, {at:(X,t,u) => V3(-2.4,.8,-2.6), on:X => X.pc.clone().lerp(X.mh, .55), fov:66, fov2:74, follow:10, hand:2.6, dof:.35}],
      [7.65, {at:(X,t,u) => V3(-8.7,.7,-3.1), on:X => X.pc.clone().lerp(X.M.c,.38*(1-seg(X.lt,8.7,9.1))), fov:64, fov2:58, follow:8, hand:2.6, dof:.3}]]),
    caps:[[3.5,'It leaves a Dragon Scale, now and then a Wing Membrane.'],[6.5,'And its parent has seen you.'],[9.8,'']],
    cues:[[.4,X => X.snd('young_dragon/murmur',.7)],[1.5,X => { X.snd('young_dragon/hurt'); X.shake(.5); X.emit('crit', X.yc, {n:12, sp:2.6, v:[0,1,0], size:.2, life:.5, g:5}); }],[1.85,X => { X.snd('young_dragon/flap'); DR.dust(X, V3(0,.1,0), 12, 2.6, .35); }],[2.52,X => { X.snd('young_dragon/death'); X.shake(.7); X.emit('crit', X.yc, {n:16, sp:3, v:[0,1,0], size:.22, life:.5, g:5}); }],[3.25,X => DR.dust(X, V3(1.35,.1,1.7), 14, 2.2, .35)],[5.12,X => X.emit('poof', V3(1.35,.4,1.7), {n:22, r:.7, sp:.7, v:[0,.5,0], size:.4, life:1, col:'#f2eee6', add:false, op:.8})],
      [6.6,X => { X.snd('wild_dragon/roar',.8,.95); X.shake(.8); }],[7.1,X => X.snd('wild_dragon/flap',.8)],[8,X => { X.snd('wild_dragon/flap',1,.9); X.shake(2); }],[9.1,X => X.snd('wild_dragon/growl',.9)],[9.6,X => X.snd('wild_dragon/flap',.7)]]},
    // ---- its parent slain, far off: it hangs in the air calling to it, then goes, and doesn't come back
    {dur:15.6, uses:X => [X.D, X.M], set(X){ X.br = Array.from({length:9}, () => X.beam('#e8dcff', .22)); X.ml = X.lamp(V3(), '#d8c8ff', 0, 60); X.calls = [5.55,7.8,10.05]; },
    upd(t, X){ const D = X.D, M = X.M, E = 4.6, T0 = 4.8; SV.sore(D, t, []); D.g.visible = true; X.sc.visible = false;
      PG(M, t, {id:'e0', K:[[0,-8,11.4,-39],[E,-9,14.4,-38],[15,-9,14.4,-38]], face:[[0,.35]], st:[[0,'DEATH']], age:q => q+5}); SV.sore(M, t, []); M.g.visible = t < E; const mc = M.c.clone();
      X.br.forEach((b, i) => { const k = seg(t, .5+i*.32, 1+i*.32), a = i*2.4+t*.25, e = Math.sin(i*1.7+t*.3); const d = V3(Math.cos(a), e, Math.sin(a)*.6).normalize(); b.set(mc, mc.clone().addScaledVector(d, 4+15*k), t < E ? .5*k : 0); }); X.ml.position.copy(mc); X.ml.intensity = t < E ? 1.6*seg(t,.6,4) : 0;
      YG(D, t, {id:'e1', K:[[0,.6,0,.4],[T0+.3,.6,0,.4],[T0+.6,.6,1.1,.38],[T0+1.1,.6,1.95,.34],[T0+2,.6,2.2,.3],[10.4,.6,2.3,.3],[10.9,.7,2.45,.7],[11.5,1.6,3.1,3.2],[12.5,4,4.6,11],[14.4,8,8.6,25],[17,13,14,45]], face:[[0,-2.85],[10.35,-2.85],[11.25,.3],[11.7,null]], st:[[0,'PERCH'],[T0,'TAKEOFF'],[T0+1.16,'HANG'],[10.4,'FLY']], calls:[[2.2,'wonder',.8,4.6],...X.calls.map(a => [a,'call'])]});
      SV.look(D, t < T0 ? mc : null); YH(X, D); },
    shots:DR.shots([
      [0, {at:(X,t,u) => V3(2.1-u*.3,.7,3.3-u*.4), on:X => X.D.c.clone().lerp(X.M.c,.16), focus:(X,t) => t < 2.2 ? X.M.c : X.D.c, fov:54, fov2:48, follow:5, dof:.3}],
      [4.7, {at:(X,t,u) => V3(1.9-u*.2,.8,3.1), on:X => X.D.c.clone().add(V3(-.3,.25,-1)), focus:X => X.D.c, fov:56, fov2:50, follow:6, dof:.4}],
      [5.6, {at:(X,t,u) => V3(2.5-u*.2,1.6+u*.3,-1.5), on:X => X.D.c.clone().lerp(X.md,.4), fov:46, fov2:40, follow:7, hand:1.2, dof:.6}],
      [7.7, {at:(X,t,u) => V3(-1+u*.25,2.3,-1.35), on:X => X.md.clone().lerp(X.D.c,.3), focus:X => X.md, fov:46, fov2:42, follow:5, dof:.7}],
      [10.3, {at:(X,t,u) => V3(2.4,1,4.4), on:X => X.D.c.clone(), fov:52, fov2:60, follow:12, hand:2, dof:.5}],
      [11.9, {at:(X,t,u) => V3(-.4,1+u*.3,-3.4-u*.6), on:X => X.D.c.clone().lerp(V3(1.6,.4,3),.14), focus:X => X.D.c, fov:46, fov2:14, follow:6, hand:1.4, dof:.3}]]),
    caps:[[.6,'When its parent is slain,'],[5.2,'it hangs there and calls to it.'],[9.8,''],[10.8,'Then it leaves, and does not come back.'],[13.4,'Its small domain fades.']],
    cues:[[.1,X => { X.snd('wild_dragon/death',.6); }],...[.8,1.5,2.2,2.9,3.6].map(a => [a, X => X.emit('explosion', X.M.c, {n:3, r:4, sp:.4, v:[0,0,0], size:3.4, life:.6, col:'#efe6ff'})]),[4.6,X => { X.flash(V3(-6,8,-20),'#efe6ff',2.4,.9); X.emit('end_rod', X.M.c, {n:60, r:3, sp:9, v:[0,1,0], size:.9, life:2.2, col:'#efe6ff'}); X.emit('poof', X.M.c, {n:26, r:3, sp:4, v:[0,.6,0], size:3, life:1.6, col:'#d9ccff', op:.5}); X.shake(.8); }],
      [5.1,X => { X.snd('young_dragon/flap'); DR.dust(X, V3(.6,.1,.4), 16, 3, .4); }],[5.6,X => X.snd('young_dragon/ambient',1,1.15)],[6.9,X => X.snd('young_dragon/flap',.35)],[7.85,X => X.snd('young_dragon/ambient',1,.9)],[9.2,X => X.snd('young_dragon/flap',.35)],[10.1,X => X.snd('young_dragon/ambient',1,.9)],[10.6,X => X.snd('young_dragon/flap')],[11.2,X => X.snd('young_dragon/flap',.9)],[11.9,X => X.snd('young_dragon/flap',.8)],[13,X => X.snd('young_dragon/flap',.5)],[14,X => X.snd('young_dragon/ambient',.35)]]}]});

// ---------- Wyrm: a skein in a grove, a shed scale, and what a blow brings ----------
const GROVE = {biome:'chorus_grove', haze:'#2c5a66', hazeK:.7, top:'#0a262c', fog:[20,80], moteN:110, motes:18, moteCol:'#fff2c0', mote:'end_rod', moteSize:1.6, amb:.44, ambCol:'#d8e2ff', key:.33, keyCol:'#fff6e8', rim:.45, rimCol:'#c58cff', shadow:20, far:80, keyAt:[12,30,16]};
const grove = (X, R=16) => { SET.isle(X, R, {hill:2.4, flat:6, deep:7, top:n => n > .92 ? 'chorus_loam' : n < .05 ? 'breath_moss' : 'end_stone'}); SET.parasol(X, -8, -7, 13, {seed:3}); SET.parasol(X, 8, -9, 17, {seed:9, limbs:4, crown:4}); SET.parasol(X, -13, 3, 12, {seed:14}); SET.chorus(X, 5, -4, 1); SET.chorus(X, -4, -10, 1.1);
  SET.strew(X, [['grove_sprout',9],['chorus_litter',12],['domain_coral',6],['breathbloom',4]], R-2, {clear:(x,z) => Math.hypot(x,z) < 5}); SET.far(X, [[-34,2,-40,8],[30,-6,-46,9],[2,10,-64,10]]); };
window.TRSETS = {AIR, GROVE, grove};
// ---------- Serpents: a long body laid along the line it flew, joint by joint, so it winds round trunks and threads gaps ----------
// rail(keys): that line, sampled once: s(t) how far along at t, at(s) => {p, f, u}: place, heading and up (leaning into its turns)
const rail = K => { if (K.R) return K.R; const dt = .03, t0 = K[0][0], n = Math.ceil((K[K.length-1][0] - t0)/dt), P = [], L = [0], F = [], U = [], up = V3(0,1,0), G = V3(); for (let i=0;i<=n;i++){ P.push(line(K, t0 + i*dt)); if (i) L.push(L[i-1] + P[i].distanceTo(P[i-1])); }
  const p = i => P[cl(i, 0, n)], f = V3(0,0,1); for (let i=0;i<=n;i++) if (p(i+2).distanceTo(p(i-2)) > .004){ f.copy(p(i+2)).sub(p(i-2)).normalize(); break; }
  for (let i=0;i<=n;i++){ G.copy(p(i+2)).sub(p(i-2)); if (G.length() > .004) f.copy(G).normalize(); F.push(f.clone()); const e = Math.max(6 - i, 0), a = i < 6 || i > n-6 ? V3() : p(i+6).clone().add(p(i-6)).addScaledVector(p(i), -2).divideScalar(.0324).multiplyScalar(.75).clampLength(0, 13);
    a.y = 9.8 + a.y*.3; a.addScaledVector(f, -a.dot(f)); const w = cl(a.length()/6); up.addScaledVector(f, -up.dot(f)).normalize().lerp(a.normalize(), .14*w).normalize(); U.push(up.clone()); }
  const find = s => { let a = 0, b = n; while (b - a > 1){ const m = a+b >> 1; if (L[m] <= s) a = m; else b = m; } return a; };
  return K.R = {len:L[n], s:t => { const x = cl((t - t0)/dt, 0, n), i = Math.min(n-1, x|0); return lerp(L[i], L[i+1], x-i); },
    at(s){ if (s <= 0) return {p:P[0].clone().addScaledVector(F[0], s), f:F[0].clone(), u:U[0].clone()}; if (s >= L[n]) return {p:P[n].clone().addScaledVector(F[n], s - L[n]), f:F[n].clone(), u:U[n].clone()};
      const i = find(s), u = L[i+1] > L[i] ? (s - L[i])/(L[i+1] - L[i]) : 0; return {p:P[i].clone().lerp(P[i+1], u), f:F[i].clone().lerp(F[i+1], u).normalize(), u:U[i].clone().lerp(U[i+1], u).normalize()}; }}; };
const frameQ = (f, u) => { const z = f.clone().negate(), x = u.clone().cross(z).normalize(), y = z.clone().cross(x); return new TH.Quaternion().setFromRotationMatrix(new TH.Matrix4().makeBasis(x, y, z)); }, HALF = new TH.Quaternion().setFromAxisAngle(V3(0,1,0), Math.PI);
// swim(A, keys, t, {k, nk, amp, wave, w, off, tilt}): call after seq2. k: how far the body follows its line (0: only its clip), nk the neck;
// amp: the width of its own stroke in blocks, wave: stroke's length in bodies, w: strokes; off: V3 it is shoved by; tilt: it rears by so much
const swim = (A, K, t, q={}) => { const R = rail(K), s0 = R.s(t); if (!A.ready){ const e = R.at(s0); A.g.position.copy(e.p); A.p0 = e.p; return; }
  A.onWall = true; const b = A.M.bones, rest = A.M.rest, sc = A.inner.children[0].scale.x, B = A.sB = A.sB || Object.keys(b).filter(n => /^(body_\d+|tail_(\d+|tip))$/.test(n)), N = A.sN = A.sN || Object.keys(b).filter(n => /^(neck(_\d+)?|head)$/.test(n));
  const len = A.len = A.len || B.slice(1).reduce((a, n) => a + rest[n].p.length()*sc, 0), amp = q.amp ?? .16, v = 6.283/(len*(q.wave || 1)), w = q.w ?? 4.5, off = q.off || V3(), k = q.k ?? 1;
  const at = x => { const e = R.at(s0 - x), g = amp*(x < 0 ? .3 : .35 + x/len*.9), c = e.u.clone().cross(e.f), ph = x*v - t*w; e.p.addScaledVector(c, Math.sin(ph)*g).addScaledVector(e.u, Math.sin(ph*1.15 + 1)*g*.5).add(off); return e; }; A.along = at;
  const j = [0]; for (let i=1;i<B.length;i++) j.push(j[i-1] + rest[B[i]].p.length()*sc); j.push(j[j.length-1] + (j[1] - j[0]));
  const T = j.map(at), Q = B.map((n, i) => frameQ(T[i].p.clone().sub(T[i+1].p).normalize(), T[i].u)); const Q1 = Q[0].clone(); if (q.tilt) Q1.multiply(new TH.Quaternion().setFromAxisAngle(V3(1,0,0), q.tilt));
  const I = new TH.Quaternion(); for (let i=1;i<B.length;i++) b[B[i]].quaternion.premultiply(I.clone().slerp(Q[i-1].clone().invert().multiply(Q[i]), k));
  let pq = Q[0], pp = T[0].p, x = 0; const nk = q.nk ?? .85*k; N.forEach((n, i) => { const d = (N[i+1] ? rest[N[i+1]].p.length() : 8)*sc; x -= d; const e = at(x), Qn = frameQ(e.p.clone().sub(pp).normalize(), e.u); b[n].quaternion.premultiply(I.clone().slerp(pq.clone().invert().multiply(Qn), nk)); pq = Qn; pp = e.p; });
  A.g.rotation.order = 'YXZ'; A.g.quaternion.copy(Q1).multiply(HALF); A.inner.position.y = 0; const c = rest[B[0]].p.clone().multiplyScalar(sc).applyQuaternion(Q1); A.g.position.copy(T[0].p).sub(c); A.fy = A.g.rotation.y; A.p0 = T[0].p; A.f0 = T[0].f; };
// the rail in force at t, of [[t0, keys], ...]
const railAt = (list, t) => { let i = 0; while (i+1 < list.length && list[i+1][0] <= t) i++; return list[i][1]; };
// ---------- the Wyrm's further chapters ----------
// SP: what the serpents' chapters share
const SP = {
  // laid down or falling: no line to follow, only its clip, at a place
  still(A, p, yw=0, pitch=0, roll=0){ A.onWall = true; A.inner.position.y = 0; A.g.rotation.set(pitch, yw, roll, 'YXZ'); A.g.position.copy(p); A.p0 = p.clone(); A.fy = yw; A.along = null; },
  // turn neck and head toward a place; call after swim or still
  look(A, at, k=1, lim=1.25){ if (!A.ready || k < .01) return; const h = A.bone('head'), nk = A.bone('neck_1') ? ['neck_1','neck_2','head'] : A.bone('neck') ? ['neck','head'] : ['head'], Q = new TH.Quaternion(), H = new TH.Quaternion(); A.g.updateMatrixWorld(true); A.bone('body_1').getWorldQuaternion(Q).invert(); h.getWorldQuaternion(H);
    const c = V3(0,0,-1).applyQuaternion(H).applyQuaternion(Q), w = at.clone().sub(h.getWorldPosition(V3())).normalize().applyQuaternion(Q), dy = cl(DR.ang(Math.atan2(-w.x,-w.z) - Math.atan2(-c.x,-c.z)), -lim, lim)*k, dp = cl(Math.asin(cl(w.y,-1,1)) - Math.asin(cl(c.y,-1,1)), -.9, .9)*k; for (const n of nk){ const b = A.bone(n); b.rotation.y += dy/nk.length; b.rotation.x += dp/nk.length; } },
  // its death clip rolls it on its side and still bends it sideways, which stands its tail up in the air: lay the bend along the ground
  lay(A, k){ if (!A.ready || k <= 0) return; for (const n in A.M.bones) if (/^(body_[2-9]|tail_tip)$/.test(n)){ const b = A.M.bones[n], y = b.rotation.y; b.rotation.y = y*(1-k*.86); b.rotation.x += y*k*.7; b.rotation.z *= 1-k; } },
  // it draws breath before a dive: the air of the grove streams past whoever it means to hit and into its jaws, which light up. k 0..1 how far drawn, to: who it wants
  draw(X, jw, to, k){ X.glow.position.copy(jw); X.glow.intensity = 2.6*k; if (k > .08 && k < 1) X.pour('draw', 30 + 60*k, n => { for (let i=0;i<n;i++){ const s = jw.clone().lerp(to, .3 + Math.random()*.45).add(V3((Math.random()-.5)*2.4, (Math.random()-.5)*1.8, (Math.random()-.5)*2.4)), T = .3 + Math.random()*.15; X.emit('dragon_breath', s, {n:1, r:0, v:jw.clone().sub(s).divideScalar(T).toArray(), sp:.2, drag:0, life:T, size:.3 + .2*k, col:'#7ff0ff', op:.75}); } }); if (k > .45) X.pour('lip', 34*k, n => X.emit('dragon_breath', jw, {n, r:.22, v:[0,.25,0], sp:.7, life:.35, size:.42, col:'#8ff6ff', op:.8})); },
  // a dropped item: thrown from a to b at t0, turning where it lies; taken [t, X => place]
  drop(X, m, t, t0, a, b, take){ const u = cl((t-t0)/.55), k = take ? seg(t, take[0], take[0]+.3) : 0; m.visible = t > t0 && k < 1; m.position.copy(arc(a, b, u, .7)); if (u >= 1) m.position.y += .05 + Math.sin(t*2.4 + t0*5)*.05; if (k > 0) m.position.lerp(take[1], k); m.rotation.set(0, t*1.6 + t0*9, 0); },
  bone(X, s=.036){ const g = new TH.Group(), a = new TH.MeshLambertMaterial({color:'#e9e6d2'}), b = new TH.MeshLambertMaterial({color:'#b9b59a'}); for (let i=-4;i<=4;i++) for (const o of Math.abs(i) > 2 ? [-1,0,1] : [0,1]){ if (Math.abs(i) === 4 && o === 0) continue; const m = new TH.Mesh(new TH.BoxGeometry(s,s,s), o === 1 ? a : b); m.position.set((i-o)*s*.75, (i+o)*s*.75, 0); g.add(m); } g.rotation.order = 'YXZ'; X.s.add(g); return g; },
  item(X, n, s=.036){ const g = window.WK.itemModel(n, s); X.s.add(g); return g; },
  start(P, t, X){ if (X.gel) X.gel.visible = false; if (t < .06){ P.ty = P.gy = P.yw = undefined; P.ph = 0; } P.g.visible = true; P.hurt(0); },
};
const NEST = V3(4.5,0,9.5), CROWN = V3(4,17,-8);
const WYRM_MORE = [
// ---- asleep in a hollow; it lifts its head at whoever walks near, gets up if they come on, and puffs away whoever stands too close ----
{dur:13, uses:X => [X.W, ...X.E, X.P],
  set(X){
    for (let x=-1;x<=10;x++) for (let z=4;z<=15;z++) if (Math.hypot(x-4.5, z-9.5) < 5.3 + hn(x,z,6)){ for (let y=1;y<=4;y++) X.put(x, y, z, null); if (!X.has(x,0,z)) X.put(x, 0, z, 'end_stone'); }
    for (let x=2;x<=7;x++) for (let z=7;z<=12;z++) if (Math.hypot(x-4.5, z-9.5) < 2.7) X.put(x, 0, z, Math.hypot(x-4.5, z-9.5) < 1.9 || x > 4 && z > 9 ? 'breath_moss' : 'end_stone');
    for (const x of [4,5]) for (const z of [9,10]){ X.put(x, 0, z, null); X.put(x, -1, z, 'breath_moss'); X.put(x, -2, z, 'end_stone'); }
    [[2,8,'domain_coral'],[3,12,'breathbloom'],[7,11,'grove_sprout'],[7,12,'chorus_litter'],[2,11,'grove_sprout'],[8,8,'breathbloom']].forEach(([x,z,b]) => X.put(x, X.floor(x,z)+1, z, b));
    X.H1 = [[0,-4,7,15.5],[.8,.4,5.2,16],[1.5,4.6,3,14.4],[2.05,5.7,1,11.8],[2.5,4.75,-.3,9.85],[14,4.5,-.35,9.45]];
    X.H2 = [[5,4.7,-.35,9.8],[8.8,4.5,-.35,9.45],[9.4,4,.7,8.7],[9.9,3.3,1.45,7.6],[10.4,2.8,1.65,6.9],[10.9,2.6,1.75,6.6],[11.7,1.2,2.9,4.2],[12.6,-.6,4,.8],[13.4,-3.4,5,2.8]];
    X.HE = [[[0,-1.6,3.1,10.6],[13,-.4,3.4,9.8]],[[0,9.4,3.8,14.2],[13,8.6,3.5,13]]];
  },
  upd(t, X){
    const W = X.W, P = X.P, a = t < 6.2; SP.start(P, t, X); X.scale.visible = false; X.sh.visible = false; X.glow.intensity = 0; X.sw.visible = false; W.hurt(0); W.g.visible = true;
    W.seq2(a ? [[0,'swim'],[2.35,'coil'],[4.3,'curl']] : [[0,'curl'],[8.75,'wake',1.15],[10.35,'burst'],[11.4,'swim',1.2]], t, a ? .3 : .25); if (!a && t < 8.75) DF.over(W, 'peer', t, 6.45, 1.1);
    const k = a ? 1 - seg(t,2.4,3.2) : seg(t,8.95,9.6); swim(W, a ? X.H1 : X.H2, t, {k, nk:a ? k*.8 : k*(t < 11.2 ? .3 : .85), amp:a ? .17*(1 - seg(t,1.7,2.4)) : t < 11.2 ? .05 : .2, w:t > 11.2 ? 6 : 3});
    X.E.forEach((e, i) => { e.g.visible = true; e.seq2(i ? [[0,'hover'],[1,'shake'],[2.6,'tail_flick'],[3.5,'hover'],[8.6,'tail_flick'],[9.5,'look_around']] : [[0,'hover'],[.6,'scratch'],[3,'hover'],[8,'preen'],[11,'hover']], t, .3); swim(e, X.HE[i], t, {k:.6, nk:.2, amp:.07, w:2.2}); });
    // he comes up behind it to look; it turns its head, and out comes the breath
    const at = V3(5,0,6.1), to = V3(8,0,4.9), fly = t > 10.5 && t < 11.05; if (fly){ const u = (t-10.5)/.55; DR.go(P, X, [[0,5,0,6.1]], t, {face:W.p0}); P.g.position.copy(at).lerp(to, 1-(1-u)*(1-u)).y = Math.sin(u*Math.PI)*.5; const b = P.parts; b.right_arm.rotation.x = b.left_arm.rotation.x = -1.4; b.right_leg.rotation.x = -.7; b.left_leg.rotation.x = -.3; P.g.rotation.x = -.18; }
    else DR.go(P, X, t < 10.5 ? [[0,10.6,0,6],[6.2,10.6,0,6],[7,8.8,0,5.2],[7.7,8.8,0,5.2],[8.75,6,0,6.4],[9.6,5,0,6.1],[10.6,5,0,6.1]] : [[10,8,0,4.9],[11.1,8,0,4.9],[13,7.6,0,4.9]], t, {face:W.p0 || at, ground:false}); if (t >= 11.05 && t < 11.9) DR.brace(P, 1 - seg(t,11.4,11.9));
    X.pc = P.g.position.clone().add(V3(0,1.25,0)); P.look(X.hd || X.pc); SP.look(W, X.pc, a ? 0 : (seg(t,6.9,7.3)*(1 - seg(t,8.7,8.9)) + seg(t,9.5,10.1))*(1 - seg(t,11.1,11.5)));
    X.hd = W.ready ? W.wpos('head') : V3(); X.d = W.p0; const jw = W.ready ? W.wpos('chin') : X.hd;
    if (t > 10.42 && t < 11.05) X.pour('puff', 46, n => X.emit('dragon_breath', jw, {n, r:.12, v:X.pc.clone().sub(jw).normalize().multiplyScalar(6.5).toArray(), sp:1.5, drag:1.6, size:.42, life:.7, grow:1.2, col:'#4fc0d2', op:.36}));
    if (t > 3.6 && t < 6.2) X.pour('sleep', 1.6, n => X.emit('dragon_breath', jw, {n, r:.05, v:[0,.35,0], sp:.12, size:.16, life:1.3, col:'#5fd6e6', op:.5}));
  },
  shots:[
    [0, {on:X => X.d.clone().lerp(V3(4.5,.2,9.5), .25), at:(X,t,u) => V3(1.1 + u*.5, .62, 6.9), fov:64, fov2:54, follow:9, hand:1.5}],
    [2.55, {on:X => V3(4.5,-.55,9.5), a:[205,50,4.4], b:[238,40,3], fov:40}],
    [6.2, {on:X => X.hd.clone().lerp(X.pc,.34), at:(X,t,u) => V3(3.4 + u*.3, 1.35 - u*.3, 13.4 - u*.5), fov:46, follow:7, dof:.4, focus:X => X.hd}],
    [8.25, {on:X => X.hd.clone().lerp(X.d,.45), a:[112,6,4], b:[88,2,3.4], fov:46, follow:6}],
    [9.7, {on:X => X.hd.clone().lerp(X.pc,.5 + .25*seg(X.lt,10.5,10.9)).add(V3(0,-.2,0)), at:(X,t,u) => V3(6 + u*.4, 1.15, 1.6 - u*.5), fov:52, fov2:62, follow:9, hand:1.8, dof:.6}]],
  caps:[[.6,'It sleeps in a hollow in the ground,'],[3.6,'and through every Dragon Storm.'],[6.5,'Walk near and it lifts its head to look.'],[8.8,'Come on, and it gets up to go.'],[10.4,'Crowd it and it puffs. That does no harm.'],[12.6,'']],
  cues:[[.4,X => X.snd('wyrm/ambient',.6)],[2.35,X => { X.emit('poof', V3(4.5,-.6,9.6), {n:14, flat:true, v:[0,.5,0], sp:1.6, r:.6, size:.4, life:.7, col:'#c9d8c0', add:false, op:.4}); X.shake(.15); }],[4.6,X => X.snd('wyrm/breath',.7)],[6.6,X => X.snd('wyrm/shift',.8)],[7.3,X => X.snd('wyrm/murmur',.8)],[8.9,X => X.snd('wyrm/ambient',.8,1.1)],[10.45,X => { X.snd('wyrm/spit'); X.shake(.6); }],[11.05,X => { X.shake(.3); X.emit('poof', V3(8,.15,4.9), {n:9, flat:true, v:[0,.2,0], sp:1.8, r:.3, size:.35, life:.5, col:'#d8dcb4', add:false, op:.5}); }],[11.9,X => X.snd('wyrm/ambient',.5,.95)]]},
// ---- company: two that meet climb a spiral round each other and part; a tended one comes down to circle whoever comes home ----
{dur:17, uses:X => [X.W, ...X.E, X.P],
  set(X){
    // the turn of the spiral, in its own time s: 16 s from end to end, closing from 3.2 to 1.5 blocks, six blocks up
    X.sp = (s, i) => { const u = cl(s/16), r = lerp(3.2, 1.5, u), a = 1.5*s + i*Math.PI + .4; return V3(1.2 + Math.cos(a)*r, 1.5 + 6*u, 4.6 + Math.sin(a)*r); };
    const run = (i, s0, s1, t0) => { const k = []; for (let s=s0;s<=s1+.01;s+=.2){ const p = X.sp(s, i); k.push([t0 + s-s0, p.x, p.y, p.z]); } return k; };
    X.S1 = [0,1].map(i => run(i, -.6, 6.4, -1.4)); X.S2 = [0,1].map(i => { const k = run(i, 10, 15, 3.1), p = X.sp(15, i), d = p.clone().sub(V3(1.2,p.y,4.6)).normalize(); return [...k, [8.9, p.x+d.x*2.2-d.z*1, p.y+.3, p.z+d.z*2.2+d.x*1], [10.4, p.x+d.x*5, p.y+1, p.z+d.z*5+d.x*1.5]]; });
    X.HM = [[9.4,-9,7,-3],[10.6,-4.6,4.6,.8],...(() => { const k = []; for (let t=11.5;t<=16.01;t+=.25){ const a = -2.5 - (t-11.5)*1.45, r = lerp(3.1,2.5,seg(t,11.5,13)); k.push([t, 1.2+Math.cos(a)*r, lerp(2.6,1.4,seg(t,11.5,13)), 5+Math.sin(a)*r]); } return k; })(),[17.4,2.2,1.5,1.6],[19,5,2,0]];
  },
  upd(t, X){
    const [E, T] = X.E, W = X.W, P = X.P, k = t < 4.4 ? 0 : t < 9.6 ? 1 : 2, two = [W, E]; SP.start(P, t, X); X.scale.visible = X.sh.visible = false; X.glow.intensity = 0; X.sw.visible = false; P.g.visible = k === 2; T.g.visible = k === 2; if (X.ck !== k){ X.ck = k; P.ty = P.gy = undefined; }
    two.forEach((w, i) => { w.g.visible = k < 2; w.hurt(0); if (k > 1) return; const K = k ? X.S2[i] : X.S1[i]; w.seq2(k ? [[0,'swim'],i ? [8.2,'stretch'] : [8.2,'shake'],[9.8,'swim']] : [[0,'swim']], t + i*.4, .3); swim(w, K, t, {amp:.13, w:4.6, nk:.9}); const c = V3(1.2, w.p0.y, 4.6); if (t < 8) SP.look(w, k ? X.sp(10 + t - 3.1, 1-i) : X.sp(t+.8, 1-i), .45);
      if (t < 8.1) X.pour('sp'+i, 20, n => { for (let j=0;j<n;j++){ const f = w.along ? w.along(.6 + Math.random()*1.8).p : w.p0; X.emit('dragon_breath', f, {n:1, r:.12, v:[0,.05,0], sp:.08, life:2.2, size:.3, col:'#5fe0ee', op:.7}); } }); });
    X.d = k < 2 ? W.p0.clone().lerp(E.p0, .5) : T.p0 || V3(); X.hd = (k < 2 ? W : T).ready ? (k < 2 ? W : T).wpos('head') : X.d;
    if (k === 2){ T.hurt(0); T.seq2([[0,'swim'],[16,'tail_flick']], t, .3); swim(T, X.HM, t, {amp:.13, w:5, nk:.8}); DR.go(P, X, [[9.6,8,0,10.4],[11.6,1.6,0,5.6],[12.1,1.2,0,5],[17,1.2,0,5]], t, {face:t < 12 ? V3(0,0,3) : X.hd}); P.look(X.hd, 1); SP.look(T, P.on.clone().add(V3(0,1.5,0)), seg(t,10.8,11.6)*.8); const a = P.parts; if (t > 12.7 && t < 15.6) a.left_arm.rotation.x -= .9*seg(t,12.7,13.1)*(1-seg(t,15.1,15.6)); X.hd = T.ready ? T.wpos('head') : X.d; }
    X.pc = P.on ? P.on.clone().add(V3(0,1.25,0)) : V3(1.2,1.25,5);
  },
  shots:[
    [0, {on:X => X.d.clone().add(V3(0,.1,0)), at:(X,t,u) => V3(6.6 - u*.6, 1, 10.4 - u*.8), fov:56, fov2:50, follow:5, hand:1.4, dof:.3}],
    [2.4, {on:X => X.hd, at:X => { const o = DR.flat(X.hd, V3(1.2,0,4.6)), s = V3(o.z,0,-o.x); return X.hd.clone().addScaledVector(o, 2.7).addScaledVector(s, -1.4).add(V3(0,.5,0)); }, fov:54, follow:16, hand:1.8, dof:.6}],
    [4.4, {on:X => X.d.clone().add(V3(0,.3,0)), at:(X,t,u) => V3(2.6, .7, 8.6 - u*.6), fov:62, fov2:58, follow:4, hand:1.2, roll:-4, roll2:5}],
    [6.7, {on:X => X.d.clone().add(V3(0,-.2,0)), at:(X,t,u) => V3(-4.6 + u*.4, 9.8 - u*.4, 8.8), fov:58, fov2:64, follow:6, hand:1.8}],
    [9.6, {on:X => X.pc.clone().lerp(X.d, .45), at:(X,t,u) => V3(5.2 - u*.6, 1.1, 12.2 - u*1), fov:60, fov2:54, follow:6, hand:1.6, dof:.3}],
    [12.1, {on:X => X.pc.clone().lerp(X.hd, .3), at:(X,t,u) => V3(-2.8 + u*.5, 1.1, 9.4 - u*.4), fov:58, fov2:52, follow:6, hand:1.6, dof:.4}],
    [14.6, {on:X => X.pc.clone().lerp(X.hd, .35), at:(X,t,u) => V3(-1.7 + u*.6, 2.5 - u*.2, .1), fov:50, fov2:46, follow:7, hand:1.4, dof:.5}]],
  caps:[[.5,'Two that meet may climb round each other,'],[4.6,'calling in turn, and then part.'],[9.8,'Leave a tended one two minutes or more,'],[12.4,'and it comes to circle you home.'],[16.4,'']],
  cues:[[.4,X => X.snd('wyrm/ambient',.8)],[1.9,X => X.snd('wyrm/ambient',.8,1.15)],[3.4,X => X.snd('wyrm/ambient',.7,.95)],[5,X => X.snd('wyrm/ambient',.8,1.15)],[6.6,X => X.snd('wyrm/ambient',.7,.95)],[8.2,X => { X.snd('wyrm/fidget',.8); X.emit('dragon_breath', X.d, {n:16, r:1.2, v:[0,.2,0], sp:1, life:1, size:.35, col:'#5fe0ee', op:.6}); }],[10.6,X => X.snd('wyrm/ambient',.9,1.1)],[12.9,X => X.snd('wyrm/murmur',.9)],[14.6,X => X.snd('wyrm/murmur',.9,1.1)],[16,X => X.snd('wyrm/fidget',.7)]]},
// ---- struck: its warning, the circle, the dive that lands, the dive that doesn't, and its end ----
{dur:16, uses:X => [X.W, ...X.E, X.P], slow:[[5.18,5.42,.35],[9.2,9.5,.4]],
  set(X){
    X.sc2 = [SP.item(X,'wyrm-scale'), SP.item(X,'wyrm-scale')]; X.bn = [SP.bone(X), SP.bone(X)]; const C = [1.6,3.4], ci = (t0, t1, a0, w, r0, r1, y0, y1) => { const k = []; for (let t=t0;t<=t1+.01;t+=.3){ const a = a0 + (t-t0)*w, u = (t-t0)/(t1-t0), r = lerp(r0, r1, ss(u*2)); k.push([t, C[0]+Math.cos(a)*r, lerp(y0, y1, ss(u*1.6)), C[1]+Math.sin(a)*r]); } return k; };
    X.G = [
      [0, [[-3,-1.6,2,-2.2],[-1.5,-.2,1.75,-.7],[0,.1,1.75,-.45],[1.95,.14,1.75,-.44],...ci(2.5,4,-1.5,1.35,4.2,5.2,2.6,3.6),[4.4,6.3,3.7,5.7],[4.65,6.1,4,6],[4.95,5.8,4.1,5.95],[5.25,1.9,1.1,3.6],[5.42,-.6,1.2,2.5],[5.9,-4,2.9,2],...ci(6.4,8.1,3.3,-1.2,5.6,5.4,3.3,3.7).map(k => k),[8.4,3.3,3.9,8.6],[8.7,3,4.15,8.3],[9.02,2.8,4.2,7.95],[9.36,-.5,1.05,2.6],[9.6,-1.75,1.25,.7],[10.2,-2,1.45,.2],[13,-2.05,1.5,.1]]]];
    X.GE = [[[10,-14,9,-6],[13,-6,8,2],[15,2,7.6,4],[17,12,8,1]],[[10.6,-15,9.8,-8],[13.6,-7,8.8,.4],[15.6,1,8.4,2.4],[17.6,11,8.8,-1]]];
  },
  upd(t, X){
    const W = X.W, P = X.P, H = [.9,10.4,10.95,11.5], sore = H.some(h => t > h && t < h+.35), dead = t > 11.5; SP.start(P, t, X); X.scale.visible = X.sh.visible = false; X.glow.intensity = 0; X.sw.visible = true;
    W.seq2([[0,'hover'],[.9,'hurt'],[1.12,'anger'],[2.1,'hunt'],[4.1,'rear'],[4.93,'lunge',1.2],[5.7,'swim',1.5],[6.4,'hunt'],[8.2,'rear'],[9.0,'lunge'],[9.6,'reel'],[10.95,'hurt'],[11.5,'death']], t, .16);
    const slow = t < 2.1 || t > 9.6, rr = seg(t,4.1,4.4)*(1-seg(t,4.88,5)) + seg(t,8.2,8.5)*(1-seg(t,8.95,9.08)), kn = seg(t,.9,1.08)*(1 - seg(t,1.2,2)), up = seg(t,1.1,1.5)*(1-seg(t,2,2.4)), K = dead ? 1 - seg(t,11.5,12.3)*.75 : 1;
    swim(W, X.G[0][1], t, {amp:slow ? .07 : .17, w:slow ? 2.4 : 6.4, k:K*(1-.35*rr), nk:(slow ? .3 : .8)*(1-rr)*K, tilt:.2*up, off:V3(-.7*kn, .6*up - (dead ? .1*seg(t,11.9,13.2) : 0), -.6*kn)}); W.g.visible = t < 13.85; if (dead) SP.lay(W, seg(t,11.8,12.6)); W.hurt(sore ? 1 : 0);
    X.E.forEach((e, i) => { e.g.visible = t > 11.6; e.seq2([[0,'swim']], t + i*.6); swim(e, X.GE[i], t, {amp:.2, w:5}); });
    // the player strikes, backs off, is knocked flat, rolls clear, and cuts it down while it reels
    const A = V3(1.6,0,3.4), B = V3(-1.5,0,2), S = V3(-.6,0,2.4), R = V3(1.7,0,1.2);
    if (DR.thrown(P, t, 5.27, A, B, Math.atan2(3.8,1.75), {h:1.2, air:.6, lie:.5, up:.8})); else if (DR.roll(P, t, 8.86, S, R, .6));
    else DR.go(P, X, t < 5.27 ? [[-.2,2.9,0,3],[.75,1.75,0,1.25],[1.05,1.75,0,1.25],[1.8,1.6,0,3.4],[5.3,1.6,0,3.4]] : t < 9 ? [[5,-1.5,0,2],[7.3,-1.5,0,2],[7.9,-.6,0,2.4],[9,-.6,0,2.4]] : [[9,1.7,0,1.2],[9.62,1.7,0,1.2],[10.25,-.15,0,.7],[11.7,-.15,0,.7],[12.4,.3,0,1.1],[13.9,.3,0,1.1],[14.7,-.7,0,1.5],[16,-.7,0,1.5]], t, {face:t > 13.6 ? V3(-1.3,0,1.6) : W.p0 || A, back:t < 2 && t > 1});
    X.hd = W.ready ? W.wpos('head') : V3(); X.d = W.p0 || V3(); X.pc = P.on.clone().add(V3(0,1.2,0)); X.mid = W.along ? W.along(1.4).p : X.d;
    const busy = t > 5.27 && t < 7.2 || t > 8.86 && t < 9.46; if (!busy){ P.look(t > 13.4 ? V3(-1.4,0,1.7) : X.hd); if (t > 1.2 && t < 5.27 || t > 7.4 && t < 8.8) DR.brace(P, .75); for (const h of H) P.swing(t, h - .12); } P.hurt(t > 5.27 && t < 5.65 ? 1 : 0); if (t > 12.4 && !busy) DR.sneak(P, seg(t,14.6,14.9)*(1-seg(t,15.4,15.7)));
    if (t > .9 && t < 8.8 && !(t > 5 && t < 6.4)) SP.look(W, X.pc, t < 2.1 ? .8 : t > 4 && t < 5 || t > 8.2 ? .9 : .45);
    // it draws breath, and what it can't hold streams off it all the way down; the wind of it gets there first
    const jw = W.ready ? W.wpos('chin') : X.hd, da = t < 6 ? [4.1,4.95,5.27,A] : [8.2,9.02,9.4,S]; if (t > da[0] && t < da[1]) SP.draw(X, jw, da[3].clone().add(V3(0,1.2,0)), seg(t,da[0]+.05,da[1]-.1)*(1 + .12*Math.sin(t*46)));
    if (t >= da[1] && t < da[2] + .15){ X.glow.position.copy(jw); X.glow.intensity = lerp(2.6, .7, seg(t,da[1],da[1]+.18))*(1-seg(t,da[2]-.1,da[2]+.15)); X.pour('wake', 90, n => X.emit('dragon_breath', jw, {n, r:.35, v:[0,.2,0], sp:.6, life:.7, size:.55, col:'#5fe0ee', op:.6})); const d = DR.flat(da[3], X.d); if (t < da[2]) X.pour('gust', 60, n => { for (let i=0;i<n;i++) X.emit('poof', da[3].clone().add(V3((Math.random()-.5)*2.6, .1 + Math.random()*.3, (Math.random()-.5)*2.6)), {n:1, r:0, v:[d.x*5, .8 + Math.random(), d.z*5], sp:.8, size:.32, life:.6, col:'#d8dcb4', add:false, op:.55}); }); }
    if (t > 1.15 && t < 2.05) X.pour('mist', 26, n => X.emit('dragon_breath', X.hd, {n, r:.2, v:[.3,.2,.3], sp:.5, size:.26, life:.6, col:'#5fd6e6', op:.7}));
    const c = V3(-1.9,.7,.4); SP.drop(X, X.sc2[0], t, 11.6, c, V3(-1.1,.32,1.9), [15,X.pc]); SP.drop(X, X.sc2[1], t, 11.65, c, V3(-1.9,.32,2.1), [15.15,X.pc]); SP.drop(X, X.bn[0], t, 11.7, c, V3(-1.5,.3,2.6), [15.3,X.pc]); SP.drop(X, X.bn[1], t, 11.75, c, V3(-.9,.3,2.5), [15.1,X.pc]);
  },
  shots:[
    [0, {on:X => X.d.clone().lerp(X.pc, .5), a:[-58,3,4.8], b:[-52,0,4.4], fov:46}],
    [1.12, {on:X => X.hd, a:[42,-6,3.4], b:[52,-3,2.3], fov:46, follow:8, hand:2}],
    [2.1, {on:X => X.mid.clone().lerp(X.pc, .3), at:X => { const f = DR.flat(X.pc, X.mid); return X.pc.clone().addScaledVector(f, 2.5).add(V3(f.z*.9, .35, -f.x*.9)); }, fov:62, follow:8, hand:1.8, dof:.4}],
    [4.1, {on:X => X.hd.clone().lerp(X.pc, .45).add(V3(0,-.3,0)), at:(X,t,u) => V3(1 + u*.3, 1.75, 8.9 - u*.4), fov:56, follow:9, hand:1.8, dof:.3}],
    [5.12, {on:X => X.pc.clone().add(V3(.1,.2,0)), at:(X,t,u) => V3(-2.4 - u*.4, .8, 5.6), fov:58, fov2:48, follow:9, hand:2.4, dof:.6}],
    [6.45, {on:X => X.pc.clone().add(V3(0,.3,0)), at:X => { const e = X.W.along ? X.W.along(1.7) : {p:X.d, u:V3(0,1,0)}; return e.p.clone().add(V3(0,1.15,0)).add(DR.flat(e.p, X.pc).multiplyScalar(.7)); }, fov:64, follow:12, hand:1.2, dof:.5, focus:X => X.pc}],
    [8.15, {on:X => X.hd.clone().lerp(V3(.4,0,4),.36), at:(X,t,u) => V3(-2.3 + u*.2, 2, .9 + u*.2), fov:50, fov2:44, follow:8, hand:2, dof:.35}],
    [9.16, {on:X => X.d.clone().lerp(X.pc,.45), at:(X,t,u) => V3(3.7, .8, 5.4 - u*.6), fov:60, follow:9, hand:2, dof:.4}],
    [9.85, {on:X => X.hd.clone().lerp(X.pc,.4), at:(X,t,u) => V3(.6 - u*.4, 1.2, -2.7), fov:52, fov2:46, follow:7, hand:1.8, dof:.6}],
    [11.45, {on:X => X.mid.clone().lerp(X.hd,.5), at:(X,t,u) => V3(-5 + u*.3, .9, 2.4), fov:50, fov2:42, follow:6}],
    [13.7, {on:X => V3(-.9,.75,1.6), at:(X,t,u) => V3(-2.6 - u*.2, .55, 4.9), fov:54, follow:5, dof:.7}]],
  caps:[[.9,'Strike it and it rears up. You have a second.'],[2.6,'It circles, draws breath,'],[4.7,'and dives where you stand.'],[5.9,''],[7.9,'Its jaws light: step aside,'],[9.6,'and it reels. Strike then.'],[11.6,''],[13.4,'It leaves 1 or 2 Wyrm Scales, and up to 2 Bones.'],[15.7,'']],
  cues:[...[.9,10.4,10.95].map(a => [a, X => { X.snd('wyrm/hurt'); X.shake(.6); X.emit('crit', X.mid.clone().lerp(X.pc,.3), {n:14, sp:3, v:[0,1,0], size:.2, life:.5, g:5}); }]),[1.15,X => X.snd('wyrm/spit',.8,.9)],[2.6,X => X.snd('wyrm/ambient',.8,1.2)],[4.1,X => X.snd('wyrm/rear')],[4.55,X => X.shake(.35)],[4.93,X => X.snd('wyrm/dive')],
    [5.27,X => { X.snd('wyrm/bite'); X.shake(1.7); X.emit('crit', X.pc, {n:20, sp:3.6, v:[-1,1.4,-.4], size:.22, life:.5, g:5}); }],[5.9,X => { X.shake(.5); X.bits('end_stone', V3(-1.3,.1,2.1), 8, {sp:3}); X.emit('poof', V3(-1.4,.15,2), {n:14, flat:true, v:[0,.3,0], sp:2.2, r:.4, size:.4, life:.6, col:'#d8dcb4', add:false, op:.5}); }],[8.2,X => X.snd('wyrm/rear',1,1.05)],[9,X => X.snd('wyrm/dive',1,1.05)],
    [9.38,X => { X.shake(.8); X.emit('poof', V3(-.6,.2,2.4), {n:18, flat:true, v:[-.8,.5,-1.6], sp:2, r:.6, size:.5, life:.7, col:'#d8dcb4', add:false, op:.5}); }],[11.5,X => { X.snd('wyrm/death'); X.shake(1); X.emit('crit', X.mid, {n:22, sp:3.4, v:[0,1.2,0], size:.22, life:.6, g:5}); }],[12.75,X => { X.shake(.3); X.emit('poof', V3(-1.8,.15,.6), {n:14, flat:true, v:[0,.2,0], sp:1.4, r:.9, size:.45, life:.8, col:'#d8dcb4', add:false, op:.45}); }],[13.85,X => { for (let i=0;i<5;i++) X.emit('poof', V3(-2.1+i*.3,.4,.1+i*.45), {n:4, r:.3, sp:.5, v:[0,.5,0], size:.42, life:.9, col:'#e8e4f0', add:false, op:.8}); }],[14.2,X => X.snd('wyrm/ambient',.4,.9)]]},
// ---- the dragon is dead, and the breath that held it up is gone ----
{dur:5.2, uses:X => [X.W], slow:[[1.75,1.95,.4]],
  set(X){ X.fs = [SP.item(X,'wyrm-scale'), SP.item(X,'wyrm-scale')]; X.K0 = X.K0 || [X.key.intensity, X.rim.intensity]; },
  upd(t, X){
    const W = X.W, L = 1.85, u = cl(t/L), g = V3(.6,0,6), y = lerp(15.4, 0, Math.pow(u, 1.75)); X.scale.visible = X.sh.visible = false; X.glow.intensity = 0; W.g.visible = t < 4.6; W.hurt(0);
    W.seq2([[0,'fall'],[L,'death',1.15,.45]], t, .12); const z = seg(t,L,L+.25), hop = t > L ? Math.max(0, Math.sin(cl((t-L)/.4)*Math.PI))*.35 : 0; SP.still(W, V3(lerp(-1.2,.6,u), y + hop + .24*seg(t,L+.1,L+.8), lerp(7.4,6,u)), 1.9 + (1-u)*1.6, lerp(.75, 0, z), lerp(Math.sin(t*5)*.5, 0, z)); if (t > L) SP.lay(W, seg(t,L,L+.6));
    X.hd = W.ready ? W.wpos('head') : g; X.d = W.ready ? W.wpos('body_3') : g; const c = g.clone().add(V3(0,.5,0)); SP.drop(X, X.fs[0], t, L+.05, c, V3(-.7,.32,6)); SP.drop(X, X.fs[1], t, L+.12, c, V3(1.5,.32,4.5));
    if (t < L) X.pour('thin', 16, n => X.emit('dragon_breath', X.d, {n, r:.5, v:[0,1.5,0], sp:.6, size:.3, life:.8, col:'#5fd6e6', op:.35*(1-u)}));
  },
  shots:[
    [0, {on:X => X.d.clone().add(V3(0,-.4,0)), at:(X,t,u) => V3(-1.5, .55, 1.6), fov:56, fov2:50, follow:16, hand:2, dof:.4}],
    [2.3, {on:X => X.hd.clone().lerp(X.d,.4), at:(X,t,u) => V3(-1.7 + u*.3, .85, 3.3 + u*.2), fov:46, fov2:42, follow:6}]],
  caps:[[.2,'When its dragon dies, the breath fails it.'],[4.7,'']],
  cues:[[.15,X => X.snd('wyrm/ambient',.9,.8)],[1.85,X => { X.snd('wyrm/death'); X.shake(2); X.bits('end_stone', V3(.6,.1,6), 14, {sp:4, up:3}); X.emit('poof', V3(.6,.15,6), {n:34, flat:true, v:[0,.6,0], sp:4.6, r:.8, size:.7, life:1, col:'#d8dcb4', add:false, op:.55, grow:.7}); }],[1.92,X => X.snd('wyrm/shed',.8)],[4.6,X => { for (let i=0;i<4;i++) X.emit('poof', X.d.clone().add(V3((i-1.5)*.5,.1,0)), {n:4, r:.3, sp:.5, v:[0,.5,0], size:.42, life:.7, col:'#e8e4f0', add:false, op:.8}); }]]},
// ---- an egg in the crown of a great tree; and one set down by hand ----
{dur:14.6, uses:X => [X.W, ...X.E, X.P],
  set(X){
    const [cx, cz] = [4,-8], top = (() => { for (let y=26;y>8;y--) if (X.cell(cx,y,cz) === 'chorus_pith') return y; return 17; })(); X.top = top; CROWN.y = top;
    for (let a=-11;a<=11;a++) for (let b=-11;b<=11;b++){ const d = Math.hypot(a,b), n = hn(a+9,b+9,4); if (d < 11) for (let y=1;y<=7;y++) X.put(cx+a, top+y, cz+b, null); if (d > 4.6 + n*1.2) continue; if (d > .5 && !X.has(cx+a,top,cz+b)) X.put(cx+a, top, cz+b, 'chorus_fronds'); if (d > 1.6 && d < 3.2 + n || d > 1.2 && n > .8) X.put(cx+a, top+1, cz+b, 'chorus_fronds'); }
    X.egg = X.blk('wyrm_egg', cx, top+.5, cz); X.egg2 = X.blk('wyrm_egg', 1, .5, 4); X.eg = X.lamp(V3(cx, top+1.4, cz), '#b48cff', 0, 6); X.B = [0,1].map(() => X.mob('wyrm', {s:.52})); X.gel = X.P.hold('breath-gel', .034); X.sc3 = SP.item(X,'wyrm-scale');
    const ci = (t0, t1, a0, w, r0, r1, y0, y1, c=[cx,cz]) => { const k = []; for (let t=t0;t<=t1+.01;t+=.25){ const a = a0 + (t-t0)*w, u = (t-t0)/(t1-t0); k.push([t, c[0]+Math.cos(a)*lerp(r0,r1,u), lerp(y0,y1,ss(u)), c[1]+Math.sin(a)*lerp(r0,r1,u)]); } return k; };
    X.BR = [[...ci(-1.4,1.6,-1.6,1.25,6.4,4.6,top+3.4,top+2.2),[2.2,3.6,top+1.95,-6],[2.8,3.9,top+1.75,-7.4],[3.6,4.05,top+1.9,-8],[4.5,4.6,top+2.7,-9.3],[5.5,6.4,top+2.5,-10.2],[6.4,7.4,top+1.8,-9.3],[9,7.1,top+1.6,-8.9]], ci(-1.4,6.4,1.5,1.25,6.6,6.2,top+2.2,top+3)];
    X.BB = [0,1].map(i => [[6.4,cx,top+.15,cz],[6.9,cx+(i ? .5 : -.4),top+.7,cz+.5],...ci(7.4,12,i*3.1+1.2,1.6,.9,2.1,top+.95,top+1.5+i*.35)]);
    X.T1 = [[8,-4,5,1],[9.3,-1.6,2.9,1.4],...ci(9.6,11.2,-2.6,1.75,2.7,2.3,2.4,1.7,[1.4,4.2]),[11.7,3,1.55,5.9],[12.6,2.7,1.5,6],[13.4,1.4,1.9,6.8],[14.6,-1.6,2.6,5.6],[16,-3,3.4,2]];
  },
  upd(t, X){
    const W = X.W, [E, T] = X.E, P = X.P, a = t < 8.4, tp = X.top; SP.start(P, t, X); X.scale.visible = X.sh.visible = false; X.glow.intensity = 0; X.sw.visible = false; P.g.visible = !a; W.g.visible = a; E.g.visible = a; T.g.visible = t > 9.6; W.hurt(0);
    if (a){ W.seq2([[0,'swim'],[2.2,'drift'],[2.7,'hover'],[4,'drift'],[6.4,'look_around']], t, .35); swim(W, X.BR[0], t, {amp:t > 2.1 && t < 4 || t > 6 ? .06 : .16, w:t > 2.1 && t < 4 ? 2.4 : 5, nk:t > 6 ? .3 : .8}); SP.look(W, V3(4,tp+.6,-8), seg(t,2.2,2.8)*(1-seg(t,3.9,4.4))*.8 + seg(t,6,6.6)*.9); E.seq2([[0,'swim']], t+.7); swim(E, X.BR[1], t, {amp:.18, w:5}); }
    X.egg.visible = t > 2.95 && t < 6.6; const j = [5.1,5.85,6.35].reduce((s, h) => s + (t > h && t < h+.4 ? Math.sin((t-h)*40)*.09*(1-(t-h)/.4) : 0), 0); X.egg.rotation.z = j; X.egg.rotation.x = j*.6; X.eg.intensity = a ? .25*seg(t,3,3.6) + .5*seg(t,5,6.6)*(1-seg(t,7,8)) : 0;
    X.B.forEach((b, i) => { b.g.visible = a && t > 6.6 + i*.12; b.seq2(i ? [[0,'shake'],[7.7,'swim']] : [[0,'stretch',1.4],[7.8,'swim']], t, .2); swim(b, X.BB[i], t, {amp:.06, w:6, k:seg(t,6.9,7.5)}); });
    // the one he raised: he sets the egg down in the moss; grown, it comes to his hand
    const c = V3(1,0,4), H = V3(2.5,0,3.4); X.egg2.visible = t > 9 && t < 9.6; DR.go(P, X, t < 9.6 ? [[8.2,2.7,0,2.6],[8.7,2.1,0,3.2],[9.6,2.1,0,3.2]] : [[9.6,1.4,0,4],[14.6,1.4,0,4]], t, {face:t < 9.6 ? c : T.p0 || c}); P.look(t < 9.6 ? c : X.hd || c);
    if (t < 9.6){ const k = seg(t,8.5,8.85)*(1-seg(t,9.25,9.6)); DR.sneak(P, k); P.parts.right_arm.rotation.x = P.parts.left_arm.rotation.x = -.9*k; } X.gel.visible = t > 9.6 && t < 11.9; if (t > 10.7 && t < 12) P.parts.right_arm.rotation.x = -1.45*seg(t,10.7,11.1)*(1-seg(t,11.8,12)); if (t > 12.3 && t < 13.4) P.parts.left_arm.rotation.x = -1.2*seg(t,12.3,12.6)*(1-seg(t,13,13.4));
    if (!a){ T.seq2([[0,'swim'],[11.1,'hover'],[11.9,'shed'],[13.4,'swim']], t, .3); swim(T, X.T1, t, {amp:t > 11 && t < 13.2 ? .05 : .14, w:t > 11 && t < 13.2 ? 2.4 : 5, nk:t > 11 && t < 13.2 ? .3 : .85}); X.hd = T.ready ? T.wpos('head') : c; X.pc = P.on.clone().add(V3(0,1.25,0)); SP.look(T, X.pc, seg(t,10,10.6)*(1-seg(t,13.2,13.7))*.95); X.hd = T.ready ? T.wpos('head') : c; X.d = T.p0 || c; } else X.hd = W.ready ? W.wpos('head') : c;
    const m = T.ready && !a ? T.wpos('body_2').add(V3(0,-.3,0)) : c, hand = P.g.position.clone().add(V3(.75,1.15,.75)); if (t < 12.05) X.m0 = m; const u = cl((t-12.05)/.75); X.sc3.visible = t > 12.05 && t < 13.1; X.sc3.position.copy(X.m0 || m).lerp(hand, ss(u)); X.sc3.position.x += Math.sin(u*9)*.2*(1-u); X.sc3.rotation.set(Math.sin(u*12)*.6*(1-u), t*2.4, 0);
  },
  shots:[
    [0, {on:X => V3(4,X.top+1.6,-8), at:(X,t,u) => V3(-3 + u*.8, X.top + 2.3, -15), fov:58, fov2:52, dof:.3}],
    [2.25, {on:X => X.hd.clone().lerp(V3(4,X.top+.6,-8),.5), at:(X,t,u) => V3(1.4 + u*.3, X.top + 1.55, -11.2), fov:50, fov2:44, follow:6}],
    [4.7, {on:X => V3(4,X.top+.55 + .5*seg(X.lt,6.6,7.4),-8), at:(X,t,u) => V3(2.4 - u*1.1, X.top + 1.3 + u*.7, -10.1 - u*1.1), fov:36, fov2:44}],
    [8.4, {on:X => V3(1.6,.85,3.6), at:(X,t,u) => V3(3.7 - u*.2, .95, 6.6 - u*.3), fov:44}],
    [9.6, {on:X => X.hd.clone().lerp(X.pc,.5), at:(X,t,u) => V3(-.4 - u*.2, 1.3, 7.9), fov:58, fov2:48, follow:5}],
    [11.1, {on:X => X.hd.clone().lerp(X.pc,.5).add(V3(0,-.1,0)), at:(X,t,u) => V3(-.7 + u*.2, 1.5, 7.3 - u*.2), fov:46, fov2:42, follow:6}],
    [12.9, {on:X => X.pc.clone().lerp(X.d,.4), at:(X,t,u) => V3(5.4 + u*.5, 1, 2.8 - u*.5), fov:48, fov2:54, follow:6}]],
  caps:[[.3,'Two that share a great tree leave an egg in its crown.'],[4.8,'Its young coil round the tree until they are grown.'],[8.4,'Set an egg down yourself'],[9.7,'and its Wyrms stay with you.'],[11.6,'For Breath Gel, they shed at once.'],[14.1,'']],
  cues:[[.4,X => X.snd('wyrm/ambient',.6,1.05)],[1.5,X => X.snd('wyrm/ambient',.5,.92)],[2.95,X => { X.snd('wyrm/lay'); X.emit('end_rod', V3(4,X.top+.5,-8), {n:8, r:.5, sp:.5, v:[0,.4,0], size:.13, life:.9}); }],...[5.1,5.85,6.35].map(a => [a, X => { X.snd('wyrm/egg_crack',.8,1 + (X.lt-5)*.08); X.bits('wyrm_egg', V3(4,X.top+.7,-8), 4, {sp:1.4, up:1.6}); }]),[6.6,X => { X.snd('wyrm/egg_hatch'); X.shake(.25); X.bits('wyrm_egg', V3(4,X.top+.4,-8), 18, {sp:3, up:3}); X.emit('poof', V3(4,X.top+.4,-8), {n:10, r:.3, sp:1.4, v:[0,.6,0], size:.35, life:.6, col:'#cbb6ea', add:false, op:.5}); }],[7.4,X => X.snd('wyrm/ambient',.6,1.6)],
    [9,X => { X.shake(.12); X.emit('poof', V3(1,.1,4), {n:8, flat:true, v:[0,.2,0], sp:1, r:.4, size:.25, life:.5, col:'#cfe0c0', add:false, op:.4}); }],[10,X => X.snd('wyrm/ambient',.8,1.05)],[11.75,X => { X.snd('wyrm/ambient',.6,1.3); X.emit('heart', X.hd.clone().add(V3(0,.5,0)), {n:2, r:.35, v:[0,.7,0], sp:.2, life:1.1, size:.24, add:false}); }],[12.05,X => { X.snd('wyrm/shed'); X.emit('end_rod', X.sc3.position, {n:9, sp:1, v:[0,.4,0], size:.14, life:.8}); }],[13.1,X => X.emit('end_rod', X.sc3.position, {n:6, sp:.7, v:[0,.6,0], size:.13, life:.6})]]},
];
// ---------- end of the Wyrm's chapters ----------
trailer('wyrm', {...GROVE, title:'Wyrm', dur:23.3, still:4, more:WYRM_MORE, haze:'#4f9aa0', hazeK:.72, top:'#0c3038', fog:[12,62], key:.25, expo:1.2, keyAt:[10,30,8], rim:1.05, rimCol:'#a9e6ff', fill:.72, moteN:60, moteSize:1.2,
  set(X){
    const T = [[-3,-2],[4,-8],[-10,-7],[9,0],[-10,4],[1,-14],[13,-9],[-5,-13]];
    X.land(18, (x,z,d,n) => { const near = Math.min(...T.map(q => Math.hypot(x-q[0], z-q[1]))), v = SET.vein(x, z, 21, 4.5), h = d < 8 ? 0 : Math.max(0, (SET.vein(x, z, 5, 5) - .45)*2.6)*cl((d-8)/4) - (d > 15.5 ? 1 : 0); return {h, b: near < 2.2 + n && n > .25 ? 'chorus_loam' : v > .9 ? 'breath_moss' : 'end_stone'}; }, {deep:8});
    SET.parasol(X, -3, -2, 13, {seed:3, lean:0, limbs:3}); SET.parasol(X, 4, -8, 17, {seed:9, limbs:4, crown:4}); SET.parasol(X, -10, -7, 13, {seed:14}); SET.parasol(X, 9, 0, 12, {seed:22, lean:1.4}); SET.parasol(X, -10, 4, 14, {seed:31, lean:2}); SET.parasol(X, 1, -14, 13, {seed:41, lean:2}); SET.parasol(X, 13, -9, 15, {seed:51});
    SET.chorus(X, -5, -13, 1.1); SET.chorus(X, 7, -4, .8);
    // undergrowth in clumps at the trees' feet, open floor between
    let i = 0; for (const [x,z] of T) for (let k=0;k<5;k++){ i++; const a = hn(i,2,5)*6.283, r = 1.6 + hn(i,4,5)*1.9, p = Math.round(x + Math.cos(a)*r), q = Math.round(z + Math.sin(a)*r), y = X.floor(p,q); if (y > -3 && y < 3 && X.cell(p,y,q) && Math.hypot(p-1,q-2) > 2.6 && /stone|loam|moss/.test(X.cell(p,y,q))) X.put(p, y+1, q, ['grove_sprout','chorus_litter','domain_coral','breathbloom','grove_sprout'][k]); }
    X.put(2, 1, 6, 'grove_sprout'); X.put(3, 1, 6, 'breathbloom'); X.put(-2, 1, 7, 'chorus_litter');
    SET.far(X, [[-36,2,-40,9],[32,-6,-44,9],[2,8,-62,11]]);
    X.W = X.mob('wyrm', {s:1.3}); X.E = [X.mob('wyrm', {s:1.2}), X.mob('wyrm', {s:1.05})]; X.F = [0,1,2,3,4,5].map(i => X.mob('skyray', {s:1.3 + i*.08})); X.P = X.player(); X.sw = X.P.hold('sword', .05); X.scale = window.WK.itemModel('wyrm-scale', .036); X.s.add(X.scale); X.glow = X.lamp(V3(), '#6ff0ff', 0, 7);
    X.sh = X.shaft(V3(3.5,15,-6), V3(-.5,0,-1), 2.6, '#c9f2ff', .16);
    const hx = []; for (let k=0;k<=26;k++){ const t = 5.1 + k*.16, a = 1.0 - (t-5.1)*3.5; hx.push([t, -3 + Math.cos(a)*1.22, 1.5 + (t-5.1)*1.75, -2 + Math.sin(a)*1.22]); }
    X.R = [
      [0, [[0,14,6,-22],[1.1,8.2,4,-13],[2,2,2.7,-9.5],[2.8,-.4,1.8,-5],[3.5,1.2,1.35,.5],[4.15,.3,1.3,5.6],[4.8,-2.6,1.9,10.5]]],
      [4.5, [[4.1,4,.9,3.6],[4.6,.4,1,1.2],...hx,[9.8,-1,9.6,1.5]]],
      [8.6, [[7.4,-8,2.9,-5.5],[8.8,-4.6,2.3,-4.2],[10,-1.6,2,-2.2],[11,-.2,1.75,-.7],[12,.1,1.75,-.45],[16,.12,1.75,-.44]]],
      [16.95, [[16.2,-2.4,3.4,-3.6],[16.95,-.3,3.1,-1.2],[17.4,1.75,1.45,1.6],[17.9,3.7,1.9,4.2],[18.7,3.4,3.4,8],[19.6,-1,4.6,9]]],
      [19.4, [[17.6,16,3,8],[19.4,7.4,3.4,4.6],[20.9,.4,3.4,3.2],[22,-5.4,4,-.6],[23,-6.6,4.6,-6.2],[24.1,-2.2,5,-10.6],[25.1,3,5.2,-11.2],[26.2,7,5.6,-16.5],[27.6,5,8,-25],[30.4,-6,13,-42]]]];
    X.K2 = [[2.7,.75,1.9],[-2.5,.35,3.1]].map(([d,h,l], i) => X.R[4][1].map((k, n, a) => { const p = a[Math.max(0,n-1)], q = a[Math.min(a.length-1,n+1)], x = q[1]-p[1], z = q[3]-p[3], l2 = Math.hypot(x,z) || 1; return [k[0] + .55 + i*.45, k[1] - z/l2*d*.45, k[2] + h, k[3] + x/l2*d*.45]; }));
  },
  upd(t, X){
    const D = X.W, P = X.P; X.gel.visible = false; X.sw.visible = true; if (t > 13.7) t += 5.7; else if (t < 4.5) t = .9 + t*.8; // the skein's keys are timed from its own start
    D.seq2([[0,'swim'],[4.5,'swim'],[8.6,'drift'],[10.2,'look_around'],[11.7,'shed'],[13.9,'swim']], t, .3);
    const slow = t > 9.8 && t < 16.95; swim(D, railAt(X.R, t), t, {amp: slow ? .1 : t > 4.5 && t < 8.6 ? .05 : .2, w: slow ? 2.4 : 6, k: 1 - .55*seg(t,11.4,12)*(t < 16.95 ? 1 : 0)}); D.hurt(0);
    X.E.forEach((e, i) => { e.g.visible = t > 19.4 || t < 4.5; if (t < 4.5){ const K = X.E0 = X.E0 || [0,1].map(j => [[0,-16+j*5,8+j,-26],[2,-9+j*4,7,-18],[4.6,-2+j*3,8.5+j,-20]]); e.seq2([[0,'swim']], t + i*.5); swim(e, K[i], t, {amp:.22}); } else { e.seq2([[4.5,'swim']], t + i*.6); swim(e, X.K2[i], t, {amp:.2, w:5.4 + i*.5}); } });
    // a school of Skyrays ahead of them, that bursts apart as they come
    X.F.forEach((f, i) => { f.g.visible = t > 19.4; if (t < 19.4) return; const K = X.R[4][1], o = V3((hn(i,1,4)-.5)*4, .6 + (hn(i,2,4)-.5)*3, 1.4 + (hn(i,3,4)-.5)*3), a = i*1.05 + .4, b = seg(t,26.7,28.6), q = s => line(K, s+.85).add(o).add(V3(Math.cos(a)*10, 1.5 + (i%3)*2.4 - 2, Math.sin(a)*7 - 2).multiplyScalar(seg(s,26.7,28.6)*.9)), p = q(t), v = q(t+.12).sub(q(t-.12)); f.onWall = true; f.seq2([[0,'glide'],[26.6,'dart',1],[28.2,'swim']], t + i*.2, .2); f.g.position.copy(p); f.g.rotation.set(-Math.atan2(v.y, Math.hypot(v.x, v.z))*.8, Math.atan2(v.x, v.z), Math.sin(t*2 + i*2)*.25 + b*(1-b)*3*(i%2 ? 1 : -1), 'YXZ'); });
    // she comes out from the trees, stops for it, takes the scale, then spoils it
    P.path([[0,5.4,0,5.6],[10,5.4,0,5.6],[11.6,3.4,0,3.4],[13.7,3.4,0,3.4],[19.4,3,0,3],[29,3.8,0,2.4]], t);
    P.face(D.p0 || D.g.position); P.look(D.p0 || D.g.position); P.parts.right_arm.rotation.x -= .25;
    if (t > 12.6 && t < 13.5){ const u = Math.sin(seg(t,12.6,13.05)*(1 - seg(t,13.1,13.5))*Math.PI/2); P.parts.left_arm.rotation.x = -1.25*u; }
    P.hurt(0); P.g.rotation.x = P.g.rotation.z = 0;
    const m = D.ready ? D.wpos('body_2') : D.g.position, u = cl((t-12)/1); X.from = u <= 0 ? m.clone() : X.from || m.clone(); X.scale.visible = t > 12 && t < 13.35; const g2 = seg(t,13.0,13.35), hand = P.g.position.clone().add(V3(-.35,1.15,-.45)); X.scale.position.set(lerp(X.from.x, 2.2, u) + Math.sin(u*11)*.28*(1-u), lerp(X.from.y - .2, .75, u), lerp(X.from.z, 2.1, u)).lerp(hand, g2); X.scale.rotation.set(Math.sin(u*12)*.7*(1-u), t*2.2, 0);
    X.hd = D.ready ? D.wpos('head') : D.g.position.clone(); X.th = D.ready ? D.wpos('throat') : X.hd; X.d = D.p0.clone(); X.pc = P.g.position.clone().add(V3(0,1.2,0)); X.mid = D.along ? D.along(1.6).p : X.d;
    X.glow.intensity = 0;
    X.sh.visible = t < 19.4;
  },
  shots:[
    [0, {on:X => X.d, a:[0,0,4], at:(X,t,u) => V3(1.75 - u*.25, .82, 6.9), fov:50, fov2:58, follow:14, hand:1.6}],
    [4.5, {on:X => X.d.clone().lerp(V3(-3, X.d.y, -2), .6), a:[0,0,4], at:(X,t,u) => V3(1.1 - u*1.6, 1.1 + u*.6, 3.4 - u*1), fov:56, fov2:50, follow:7}],
    [6.7, {on:X => X.hd, a:[0,0,4], at:X => { const c = V3(-3, 0, -2), q = X.d.clone().sub(c); q.y = 0; q.applyAxisAngle(V3(0,1,0), -.75).setLength(2.5); return c.add(q).setY(X.d.y + 1.7); }, fov:58, follow:14}],
    [8.6, {on:X => X.hd.clone().lerp(X.d, .2), a:[70,2,3.6], b:[24,-4,2.2], fov:44, follow:8}],
    [11.35, {on:X => X.d.clone().lerp(X.pc, .12), a:[0,0,4], at:(X,t,u) => V3(3.6 - u*.25, 1.75, 5.5 - u*.3), fov:36, fov2:33, focus:(X,t) => X.scale.visible ? X.scale.position : X.d}],
    [12.35, {on:X => X.scale.position, a:[200,6,2.6], b:[212,8,2.3], fov:46, follow:10}],
    [13.7, {on:X => X.mid, a:[0,0,4], at:X => { const e = X.W.along ? X.W.along(1) : null; return e ? e.p.clone().add(V3(-1.2,.2,-4)) : V3(0,4,-2); }, fov:54, follow:12}],
    [16.4, {on:X => X.d.clone().lerp(X.E[0].p0, .4), a:[0,0,4], at:(X,t,u) => V3(-1.6 + u*.5, 1, -7.4), fov:64, fov2:58, follow:7}],
    [19.5, {on:X => X.d.clone().lerp(X.E[0].p0,.35).lerp(X.F[0].g.position, .3), a:[0,0,4], at:(X,t,u) => V3(5.6, 2 + u*1.4, -13.2), fov:58, fov2:44, follow:5}]],
  caps:[[4.5,'Dragon-kin without wings, and peaceful.'],[8.6,''],[11.4,'Well fed, it sheds a Wyrm Scale.'],[13.7,''],[14.3,'In the sky they fly in skeins,'],[19.6,'and chase Skyrays they never catch.'],[22.8,'']],
  cues:[[.5,X => X.snd('wyrm/ambient',.6)],[3.5,X => X.snd('wyrm/ambient',.9,1.06)],[4.05,X => X.shake(.35)],[8.9,X => X.snd('wyrm/ambient',.8)],[11.95,X => { X.snd('wyrm/shed'); X.W.jolt(.7); X.emit('end_rod', X.scale.position, {n:10, sp:1, v:[0,.4,0], size:.14, life:.8}); }],[13.3,X => X.emit('end_rod', X.scale.position, {n:7, sp:.7, v:[0,.6,0], size:.13, life:.6})],
    [14.5,X => X.snd('wyrm/ambient',.8,.95)],[16.9,X => X.snd('wyrm/ambient',.7,1.1)],[20.6,X => X.snd('wyrm/ambient',.6,1.2)],[21.1,X => X.snd('skyray/ambient',.8)],[21.7,X => X.snd('skyray/ambient',.6,1.15)]]});

// ---------- Elder Wyrm: tamed, ridden up through the clouds, glides home and coils ----------
// ---------- the Elder Wyrm's further chapters ----------
// its rider, in the saddle: legs round it, leaning into speed; q: fast, feed, head [x, y], arms
const ELDER_RIDE = (X, D, P, t, q={}) => { const A = P.parts, g = D.g.quaternion, up = V3(0,1,0).applyQuaternion(g), fw = V3(0,0,1).applyQuaternion(g), sd = D.ready ? D.wpos('saddle') : D.g.position, fast = q.fast || 0, feed = q.feed || 0, sw = q.sway || 0; DR.sneak(P, 0); P.g.rotation.order = 'YXZ'; P.g.quaternion.copy(g); P.g.position.copy(sd).addScaledVector(up, -.56 + Math.sin(t*4.2)*.03).addScaledVector(fw, .1);
  A.body.rotation.set(.12 + fast*.34 + feed*.5, 0, sw); A.right_leg.rotation.set(-1.3,0,-.42); A.left_leg.rotation.set(-1.3,0,.42); for (const n of ['right_arm','left_arm']) A[n].rotation.set(-1 - fast*.35 + Math.sin(t*4.2 + (n > 'm' ? 1 : 0))*.05, 0, sw*2); if (feed) A.right_arm.rotation.x -= feed*.6; A.head.rotation.set(-.1 + (q.head ? q.head[0] : 0), sw + (q.head ? q.head[1] : 0), 0, 'YXZ'); A.hat.rotation.copy(A.head.rotation); A.head.visible = A.hat.visible = true; P.on = P.g.position.clone(); };
const EG = .7; // how high its first joint lies over the ground it rests on
const ELDER_MORE = [
// ---- where the breath ends it turns for home; a rider who steps off drifts down ----
{dur:13, uses:X => [X.W, X.P],
  set(X){ X.V = [[-1.2,1,5.4,-1],[0,3,6,5],[1.6,6.4,6.6,14],[2.8,9.4,7,20.5],[3.7,13,6.8,23.6],[4.6,17,6.6,21.6],[5.6,17.6,6.8,15.4],[6.8,12.6,7.2,9.4],[7.8,7.4,7.4,6.6],[8.6,4.6,7.3,5.2],[9.6,3,7,4.4],[10.8,2,6.8,3.8],[14,1,6.7,3.2]]; },
  upd(t, X){
    const D = X.W, P = X.P, A = P.parts, off = 7.75; SP.start(P, t, X); D.g.visible = true; D.hurt(0); X.st.visible = false; X.rod.visible = t < off;
    D.seq2([[0,'glide',1.2],[3.2,'ridden'],[5,'glide',1.1],[7.6,'hover'],[10.2,'look_around']], t, .4); swim(D, X.V, t, {amp:t > 8.4 ? .1 : .26, w:t > 8.4 ? 2.2 : 5, nk:t > 8.4 ? .4 : .75});
    const e = D.along ? D.along(0) : {p:V3(), f:V3(0,0,1), u:V3(0,1,0)}; X.al = x => D.along ? D.along(x) : e;
    if (t < off) ELDER_RIDE(X, D, P, t, {fast:1-seg(t,2,3)*.8, head:[t > 2.6 && t < 5 ? .25 : 0, seg(t,2.5,3)*(1-seg(t,4.6,5.2))*-.8 + seg(t,6.4,7)*.4], sway:t > 2.8 && t < 4.6 ? .1 : 0});
    else { const s = D.ready ? D.wpos('saddle') : e.p; if (!X.sp0 || t < off+.06) X.sp0 = V3(7.6,7.5,6.7); const T = 2.5, u = cl((t-off)/T), a = X.sp0, x = lerp(a.x, 3.6, 1-(1-u)*(1-u)), z = lerp(a.z, 7.6, 1-(1-u)*(1-u)), fl = Math.max(0, X.floor(3.6,7.6)), y = lerp(a.y, fl, u*u*(1.35 - .35*u)); P.g.rotation.order = 'YXZ'; const yw = lerp(-1.9, -.4, ss(u));
      if (u < 1){ DR.sneak(P, 0); DR.body(P, V3(x,y,z), yw, .1*Math.sin(t*3)); const k = .75 + .25*Math.sin(t*2.6); A.body.rotation.set(0,0,0); A.right_arm.rotation.set(-.3,0,1.35*k); A.left_arm.rotation.set(-.3,0,-1.35*k); A.right_leg.rotation.set(-.35 + Math.sin(t*3.4)*.25,0,.08); A.left_leg.rotation.set(.1 - Math.sin(t*3.4)*.25,0,-.08); P.ty = yw; P.gy = fl; P.yw = yw; P.look(V3(3.6,0,7.6), .8); }
      else { DR.go(P, X, [[9,3.6,0,7.6],[14,3.6,0,7.6]], t, {face:e.p}); DR.sneak(P, 1-seg(t,off+T+.1,off+T+.45)); P.look(e.p); if (t > 11.2) A.right_arm.rotation.x = -2.5*seg(t,11.2,11.6)*(1-seg(t,12.4,12.8)); } }
    if (t > 8.4) SP.look(D, P.g.position.clone().add(V3(0,1.4,0)), seg(t,8.4,9.4)*.9);
    X.hd = D.ready ? D.wpos('head') : e.p; X.d = e.p; X.pc = P.g.position.clone().add(V3(0,1.1,0));
    // breath streams by, and thins to nothing at the edge
    const th = t < 5 ? 1 - seg(t,1.2,2.8) : seg(t,5,6.2)*.7; if (th > .03 && t < 8.5) X.pour('bank', 44*th, n => { const c = X.al(-3 - Math.random()*7).p; for (let i=0;i<n;i++) X.emit('dragon_breath', c.clone().add(V3((Math.random()-.5)*11, -2.6 + Math.random()*2.2, (Math.random()-.5)*8)), {n:1, r:0, v:[0,.1,0], sp:.3, life:2, size:.9, col:'#4ab8c4', op:.3, grow:.5}); });
    if (t > off && t < off+2.5) X.pour('fall', 14, n => X.emit('cloud', P.g.position.clone().add(V3(0,.2,0)), {n, r:.5, v:[0,.6,0], sp:.3, life:.8, size:.2, col:'#d5f4f6', op:.5}));
  },
  shots:[
    [0, {on:X => X.al(-4).p, at:X => { const e = X.al(6.6); return e.p.add(V3(0,2.5,0)); }, fov:56, fov2:62, follow:16, hand:2, dof:.3}],
    [2.2, {on:X => X.d.clone().lerp(X.pc,.4), at:(X,t,u) => V3(18.4 - u*1.4, 6.2 + u*1.4, 28.6), fov:46, fov2:54, follow:9, hand:2, dof:.35}],
    [5, {on:X => X.pc.clone().lerp(X.hd,.5), at:(X,t,u) => { const e = X.al(-5.6 + u*2.6); return e.p.addScaledVector(e.f.clone().cross(V3(0,1,0)).normalize(), 2.8 - u*4.6).add(V3(0,-1.1 + u*2,0)); }, fov:52, follow:16, hand:2}],
    [7.35, {on:(X,t,u) => X.pc.clone().lerp(X.d,.14*(1-ss((X.lt-7.7)/2))).add(V3(0,-.35*ss((X.lt-7.7)/2),0)), at:(X,t,u) => V3(.2 + u*.4, 1.1 + u*.2, 9.9), fov:50, fov2:50, follow:9, hand:1.6, dof:.4}],
    [10.4, {on:X => X.pc.clone().lerp(X.hd,.26), at:(X,t,u) => V3(1.7 - u*.3, 1.6, 9.8 + u*.2), fov:72, fov2:68, follow:6, dof:.3}]],
  caps:[[.9,'Where the breath thins it turns back by itself.'],[5.2,''],[7.6,'Step off up there and you drift down.'],[11.4,'']],
  cues:[[.3,X => X.snd('elder_wyrm/ambient',.6,1.05)],[2.7,X => X.snd('elder_wyrm/refuse',.7,.9)],[5.4,X => X.snd('elder_wyrm/boost',.5,.95)],[7.75,X => X.shake(.3)],[10.25,X => { X.shake(.2); X.emit('poof', V3(3.6,X.floor(3.6,7.6)+.12,7.6), {n:10, flat:true, v:[0,.2,0], sp:1.4, r:.3, size:.3, life:.6, col:'#d8e8dc', add:false, op:.5}); }],[11.3,X => X.snd('elder_wyrm/ambient',.7,.95)]]},
// ---- a wild one, and someone who only wants its scales ----
{dur:11.5, uses:X => [X.W], slow:[[6.0,6.2,.4]],
  set(X){ X.H = X.player('#5a3f6a'); X.hs = X.H.hold('sword', .05); X.D4 = [0,1,2,3].map(() => SP.item(X,'wyrm-scale')); X.D2 = [0,1].map(() => SP.bone(X)); X.VH = [[-2,-5.6,2.1,1],[0,-4,1.75,1.4],[3.1,-2.2,1.6,1.7],[3.6,-1.7,1.7,1.7],[4.6,0,2,1],[5.6,2.2,1.8,-.4],[6.2,3.2,1.6,-1.2],[12,3.7,1.55,-1.7]]; },
  upd(t, X){
    const D = X.W, H = X.H, hit = [3.1,5,6.05], dead = t > 6.05; SP.start(H, t, X); X.st.visible = X.rod.visible = false; D.g.visible = t < 9.1; D.hurt(hit.some(h => t > h && t < h+.4) ? 1 : 0);
    D.seq2([[0,'look_around',1.3],[2.4,'hover'],[3.1,'hurt'],[3.7,'glide',1.3],[5,'hurt'],[5.6,'hover'],[6.05,'death']], t, .2); const K = dead ? 1 - seg(t,6.4,7.8)*.8 : 1, kn = Math.sin(seg(t,3.1,3.6)*3.14) + Math.sin(seg(t,5,5.5)*3.14); swim(D, X.VH, t, {amp:dead ? .04 : .13, w:t > 3.4 && t < 5 ? 5 : 2.2, k:K, nk:K*.6, off:V3(-.1*kn, dead ? -(1.22-EG)*Math.pow(seg(t,6.3,7.9),1.6) : .12*kn, -.4*kn)});
    X.hd = D.ready ? D.wpos('head') : V3(); X.d = D.p0; X.mid = D.along ? D.along(2).p : X.d; SP.look(D, H.g.position.clone().add(V3(0,1.4,0)), t < 2.9 ? seg(t,1.4,2)*.9 : t > 3.3 && t < 6 ? .5 : 0);
    DR.go(H, X, [[0,.2,0,7.4],[1.2,.2,0,7.2],[2.6,-1.4,0,3.6],[3.5,-1.4,0,3.6],[4.8,.5,0,2.4],[5.3,.7,0,2.3],[5.9,2,0,1.4],[6.6,2,0,1.4],[7.2,2,0,1.9],[9.2,2,0,1.9],[9.9,2.2,0,1],[12,2.2,0,1]], t, {face:t > 9 ? V3(2.4,0,-1) : X.mid}); H.look(t > 7.4 ? V3(2.6,.3,-.6) : X.hd); for (const h of hit) H.swing(t, h - .12); DR.sneak(H, seg(t,10,10.4)); X.pc = H.on.clone().add(V3(0,1.2,0));
    const c = V3(2.8,1,-.6); X.D4.forEach((m, i) => SP.drop(X, m, t, 6.15 + i*.05, c, V3([1.4,2.6,.5,3.6][i], .32, [.1,.5,-.7,.2][i])));if (dead) DR.up(D, 'neck_1', .45*seg(t,6.4,7.6)); X.D2.forEach((m, i) => SP.drop(X, m, t, 6.4 + i*.05, c, V3([2.1,3.2][i], .3, [-.6,1.1][i])));
  },
  shots:[
    [0, {on:X => X.hd.clone().lerp(X.d,.2), at:(X,t,u) => V3(1.2 - u*.3, 1.35, 4.2 - u*.4), fov:44, fov2:40, follow:6}],
    [2.35, {on:X => X.mid.clone().lerp(X.pc,.45), at:(X,t,u) => V3(-4.1, 1.3, 7 - u*.4), fov:50, follow:6, hand:1.8, dof:.5}],
    [3.75, {on:X => X.hd.clone().lerp(X.pc,.4), at:(X,t,u) => V3(3.4 + u*.8, 1.1, 5 - u*.6), fov:54, fov2:48, follow:8, hand:2.2, dof:.5}],
    [5.85, {on:X => X.mid.clone().lerp(X.hd,.45), at:(X,t,u) => V3(4.6 - u*.4, .85, 3.9 - u*.3), fov:52, fov2:44, follow:6, hand:1.4, dof:.7}],
    [8.6, {on:X => V3(2.1,.7,.5), at:(X,t,u) => V3(-.6 - u*.4, .7, -2.6 - u*.2), fov:52, fov2:56, follow:4, dof:.6}]],
  caps:[[3.3,'Struck, it never strikes back.'],[6.2,''],[7.2,'It leaves 3 to 5 Wyrm Scales and 1 to 3 Bones.'],[10.4,'']],
  cues:[[.6,X => X.snd('elder_wyrm/ambient',.8)],...[3.1,5].map(a => [a, X => { X.snd('elder_wyrm/hurt'); X.shake(.6); X.emit('crit', X.mid.clone().lerp(X.pc,.35), {n:14, sp:3, v:[0,1,0], size:.2, life:.5, g:5}); }]),[6.05,X => { X.snd('elder_wyrm/death'); X.shake(1.2); X.emit('crit', X.mid.clone().lerp(X.pc,.3), {n:20, sp:3.4, v:[0,1.2,0], size:.22, life:.6, g:5}); }],[7.85,X => { X.shake(.5); X.emit('poof', V3(2.6,.15,-.8), {n:24, flat:true, v:[0,.3,0], sp:2.6, r:1.2, size:.5, life:.9, col:'#d8e8dc', add:false, op:.5}); }],[9.1,X => { for (let i=0;i<7;i++) X.emit('poof', V3(3.4 - i*.6,.45,-1.4 + i*.4), {n:4, r:.35, sp:.5, v:[0,.5,0], size:.45, life:.9, col:'#efeaf6', add:false, op:.8}); }]]},
// ---- out in the wastes, with no breath to hold it: it slithers, a stray blow finds it, and Coral Dust mends it ----
{dur:15, uses:X => [X.W, X.P],
  set(X){
    X.land(17, (x,z,d,n) => { const v = SET.vein(x, z, 33, 5); return {h:d < 9 ? 0 : Math.max(0, (SET.vein(x,z,9,5)-.45)*4)*cl((d-9)/4), b:v > .9 ? 'worn_end_stone' : v < .08 ? 'cobbled_void_slate' : 'end_stone'}; }, {x:200, deep:9}); for (const [x,z,h] of [[194,-8,4],[195,-9,6],[208,-10,3],[209,-9,5],[210,-10,2]]) SET.spike(X, x, X.floor(x,z)+1, z, h, 'end_stone', true);
    SET.far(X, [[170,4,-40,9],[232,-6,-44,10],[206,12,-66,11],[240,2,20,8]]);
    X.R4 = [[-1,190,EG,2.4],[1,193.6,EG,2.9],[2.6,196.6,EG,1.7],[4.2,199,EG,2.6],[5.6,201,EG,3],[7.2,202.2,EG,2.5],[16,202.6,EG,2.2]]; X.Y = X.mob('wild-dragon', {s:.85}); X.Y.still = true; X.ball = X.orb('#c9fdff', .5); X.gl2 = X.lamp(V3(), '#5fd6e6', 0, 14);
    X.YF = [[3.6,176,22,-46],[5,189,15,-26],[6,197,11,-13],[6.8,203.5,10,-3],[7.6,211,12.5,9],[8.6,221,18,24],[10,236,26,44]];
  },
  upd(t, X){
    const D = X.W, P = X.P, A = P.parts, Y = X.Y, hit = 7.05; SP.start(P, t, X); D.g.visible = true; D.hurt(t > hit && t < hit+.4 ? 1 : 0); X.rod.visible = false; X.st.visible = t > 9.4 && t < 12;
    D.seq2([[0,'slither'],[6.4,'slither',.35],[hit,'hurt'],[hit+.6,'look_around',1.15],[10.95,'eat'],[12.55,'shake'],[14.3,'coil']], t, .4); const rest = seg(t,6.4,7.4); swim(D, X.R4, t, {amp:.14*(1-rest), w:4, k:1-rest, nk:.6*(1-rest)});
    X.al = x => D.along ? D.along(x) : {p:X.d || V3(200,1,2), f:V3(1,0,0), u:V3(0,1,0)}; X.d = D.p0 || V3(200,1,2);
    const tug = t > 1.9 && t < 3.6 ? Math.max(0, Math.sin((t-1.9)*7.4)) : 0; DR.fly(Y, X.YF, t, {s:.85, bank:.9}); Y.g.visible = t > 3.8 && t < 10; Y.seq2([[0,'glide'],[5.3,'fly'],[5.95,'spit'],[6.85,'fly',1.3]], t); const jw = Y.ready ? Y.bone('jaw').localToWorld(V3(0,-1,-12)) : Y.g.position;
    // he pulls it up: it lifts its head and stays where it is. Then the shadow, the ball of breath, the ground
    const down = 8.7, S0 = V3(202.6,0,3.9); if (t < down){ ELDER_RIDE(X, D, P, t, {head:[tug*-.4 - (t > 4.6 && t < 6.6 ? .5 : 0), t > 4.6 && t < 6.6 ? .9 : 0], sway:t > hit && t < hit+.7 ? Math.sin((t-hit)*18)*.25*(1-(t-hit)/.7) : 0}); P.g.position.y += tug*.22; A.right_arm.rotation.x -= tug*.7; A.left_arm.rotation.x -= tug*.7; }
    else { P.g.rotation.order = 'YXZ'; DR.go(P, X, [[8.7,202.6,0,3.9],[9.6,204.3,0,4.3],[10.2,204.7,0,3.4],[16,204.7,0,3.4]], t, {face:X.hd || X.d}); P.look(X.hd || X.d); DR.sneak(P, seg(t,10.1,10.5)*(1-seg(t,13.4,13.8))); if (t > 10.2 && t < 12.2) A.right_arm.rotation.x = -1.5*seg(t,10.2,10.6)*(1-seg(t,11.9,12.2)); if (t > 12.5 && t < 14.4) A.left_arm.rotation.x = -1.35*seg(t,12.5,12.8)*(1-seg(t,14,14.4)) + Math.sin(t*7)*.08; }
    if (tug) DR.up(D, 'neck_1', .3*tug); X.hd = D.ready ? D.wpos('head') : X.d; X.pc = P.g.position.clone().add(V3(0,1.1,0)); SP.look(D, t < 8.6 ? jw : X.pc, t > 4.8 && t < 6.9 ? seg(t,4.8,5.4)*.7 : t > 9.2 ? seg(t,9.2,10)*(1-seg(t,10.8,11))*.8 + seg(t,12.5,13)*.7 : 0);
    const to = V3(201,1.2,1.6), u = (t-6.3)/(hit-6.3), ch = t > 5.6 && t < 6.3 ? seg(t,5.6,6.2) : 0; X.ball.visible = u > 0 && u < 1 || ch > .1; X.ball.scale.setScalar(ch ? ch*.6 : 1); if (ch) X.ball.position.copy(jw); if (t < 6.31) X.b0 = jw.clone(); if (u > 0 && u < 1){ X.ball.position.copy(X.b0 || jw).lerp(to, u); X.pour('trail', 90, n => X.emit('dragon_breath', X.ball.position, {n, r:.4, v:[0,.2,0], sp:.8, life:.6, size:.6, col:'#5fe0ea', op:.6})); }
    X.gl2.position.copy(u < 1 ? X.ball.position : V3(201,2.2,1)); X.gl2.intensity = ch || u > 0 && u < 1 ? .9 : u >= 1 ? .8*(1-seg(t,hit,8.8)) : 0; if (u >= 1 && t < 9.2) X.pour('pool', 24, n => X.emit('dragon_breath', V3(200.4,.3,.2), {n, flat:true, r:2, v:[0,.4,0], sp:.6, life:1.3, size:.75, col:'#3fb8c8', op:.4}));
    if (t < 5.6) X.pour('drag', 7, n => X.emit('poof', X.al(1 + Math.random()*4).p.setY(.12), {n, flat:true, r:.3, v:[0,.15,0], sp:.5, life:.8, size:.3, col:'#d8d2a6', add:false, op:.4}));
  },
  shots:[
    [0, {on:X => X.hd.clone().lerp(X.pc,.45), at:(X,t,u) => V3(199.4 + u*.3, .55, 5.6 - u*.4), fov:52, fov2:48, follow:7, hand:1.6, dof:.6}],
    [2.9, {on:X => X.pc.clone().lerp(X.d,.4), at:(X,t,u) => X.al(-3.4).p.setY(2.1 - u*.5).add(V3(0,0,3.6)), fov:46, follow:8, hand:1.6}],
    [4.7, {on:X => X.Y.g.position.clone().lerp(X.pc,.45), at:(X,t,u) => V3(204.6, .8, 9.4), fov:70, fov2:60, follow:9, hand:2, dof:.2}],
    [6.8, {on:X => X.pc.clone().lerp(X.hd,.3).add(V3(0,-.1,0)), at:(X,t,u) => V3(205.6 - u*.4, 1, 6.6 - u*.3), fov:54, fov2:48, follow:8, hand:2.2, dof:.6}],
    [8.75, {on:X => X.hd.clone().lerp(X.pc,.45), at:(X,t,u) => V3(206.6 - u*.4, 1.25, .1 + u*.2), fov:48, fov2:42, follow:6}],
    [12.6, {on:X => X.hd.clone().lerp(X.pc,.5).add(V3(0,.15,0)), at:(X,t,u) => V3(208.6 + u*.8, .8 + u*.4, -.9 - u*.9), fov:46, fov2:52, follow:5}]],
  caps:[[.5,'With no breath under it, it cannot fly.'],[3.4,'It slithers.'],[5,''],[10,'Hurt, it mends on Coral Dust.'],[14.2,'']],
  cues:[...[.4,1.3,2.2,3.1,4,4.9,5.8].map((a, i) => [a, X => X.snd('elder_wyrm/step',.7,.95 + (i%3)*.05)]),[2.1,X => X.snd('elder_wyrm/refuse',.6)],[4.6,X => X.snd('cluster_dragon/growl',.7,1.1)],[5.7,X => X.snd('cluster_dragon/flap',.9,1.1)],[6.3,X => { X.snd('cluster_dragon/shoot',.9,1.1); X.shake(.5); }],[6.75,X => { X.snd('cluster_dragon/flap',1,1.05); X.shake(.8); }],
    [7.05,X => { X.snd('elder_wyrm/hurt'); X.shake(1.8); X.flash(V3(201,1.6,1.2), '#9ff4ff', 2, .5); X.emit('dragon_breath', V3(201,1,1.4), {n:34, r:.4, sp:5, v:[0,1.2,0], size:.7, life:.9, col:'#5fd6e6', op:.55, grow:.8}); X.bits('end_stone', V3(200.6,.2,.6), 14, {sp:5, up:4}); }],[8.6,X => X.snd('elder_wyrm/ambient',.6,.85)],[11.1,X => { X.snd('elder_wyrm/eat'); X.emit('end_rod', X.hd.clone().add(V3(0,.2,0)), {n:9, r:.3, sp:.7, v:[0,.2,0], size:.13, life:.7, col:'#ff9ad0'}); }],[13,X => X.snd('elder_wyrm/ambient',.8,1.08)]]},
];
// ---------- end of the Elder Wyrm's chapters ----------
trailer('elder-wyrm', {...AIR, title:'Elder Wyrm', dur:33, more:ELDER_MORE, biome:'wyrm_cradle', haze:'#5aa3ac', hazeK:.75, top:'#0d3038', fog:[30,130], still:24.2, key:.21, keyAt:[14,34,16], fill:.52, rim:1, rimCol:'#a4ecff', moteN:80, slow:[[12.55,12.8,.4]],
  set(X){
    // a brood rock of the Cradle: a moss-lined bowl, ribs standing round it, eggs in one corner
    X.land(13, (x,z,d,n) => { const v = SET.vein(x, z, 21, 4); return {h: d > 11.4 ? -1 : d > 8.6 && SET.vein(x, z, 6, 4) > .55 ? 1 : 0, b: Math.hypot(x+6, z-3) < 2.6 + n || v > .86 && d < 9 ? 'breath_moss' : v < .1 ? 'worn_end_stone' : 'end_stone'}; }, {deep:12});
    for (const [x,z,h,lx] of [[-10,-1,6,1],[-9,-5,7,1],[9,5,5,-1],[-8,7,4,1]]){ const f = X.floor(x,z); for (let k=1;k<=h;k++) X.put(x + (k > h-2 ? lx*(k-h+2) : 0), f + k, z, 'bone_block'); }
    [[-6,3],[-7,4],[-5,4]].forEach(([x,z]) => X.put(x, X.floor(x,z)+1, z, 'wyrm_egg')); [[-7,2],[-8,3],[-6,5],[-4,3]].forEach(([x,z]) => X.put(x, X.floor(x,z)+1, z, 'chorus_litter'));
    [[7,-3,'stormglass'],[8,-2,'stormglass'],[6,7,'domain_coral'],[7,6,'domain_coral_fan'],[5,8,'breathbloom'],[-3,9,'breathbloom'],[-4,9,'domain_coral_fan'],[-3,-9,'domain_coral'],[-4,-9,'breathbloom'],[-5,-8,'domain_coral_fan'],[3,-10,'chorus_litter'],[9,-1,'breathbloom']].forEach(([x,z,b]) => X.put(x, X.floor(x,z)+1, z, b));
    // the gap to thread: a rock worn through, high over the rest
    X.land(11, (x,z,d,n) => ({h:0, b:'end_stone'}), {x:28, z:-50, y:12, deep:11, seed:12});
    for (let a=0;a<=90;a++) for (let w=0;w<3;w++) for (let z=-1;z<=1;z++){ const g = a/90*Math.PI, r = 8 + w + (hn(a>>2, z, 8) > .6 ? .5 : 0); X.put(28 + Math.cos(g)*r, 13 + Math.sin(g)*r*1.15, -50 + z + Math.round(Math.sin(g*3)*.6), w === 0 && hn(a>>1,z,3) > .75 ? 'worn_end_stone' : 'end_stone'); }
    [[25,-47],[31,-47],[30,-53],[24,-52]].forEach(([x,z], i) => X.put(x, 13, z, ['domain_coral','breathbloom','domain_coral','chorus_litter'][i]));
    SET.far(X, [[-34,4,-30,9],[46,14,-24,9],[-12,30,-96,12],[52,2,-74,11],[-46,-12,14,8],[8,-22,-34,9],[-26,18,-74,8],[43,-17,-34,8],[20,-18,-22,6],[31,4,-86,9]]);
    X.W = X.mob('elder-wyrm', {s:1.3}); X.P = X.player(); X.st = X.P.hold('coral-dust', .032); X.rod = new TH.Group(); const a = window.WK.itemModel('chorus-stick', .045), b = window.WK.itemModel('breathbloom', .022); b.position.set(.3,.34,0); X.rod.add(a, b); X.rod.position.set(0,-.62,.22); X.rod.rotation.set(Math.PI/2, Math.PI/2, 0); X.P.parts.right_arm.add(X.rod);
    const spin = (t0, t1, a0, a1, y0, y1, r0, r1) => { const k = []; for (let i=0;i<=20;i++){ const u = i/20, e = 1 - (1-u)*(1-u)*.55 - (1-u)*.45, a = lerp(a0, a1, e); k.push([lerp(t0, t1, u), Math.cos(a)*lerp(r0,r1,u), lerp(y0, y1, ss(u)), Math.sin(a)*lerp(r0,r1,u)]); } return k; }, G = .7;
    X.R = [
      [0, [[-.6,-9,-24,-24],[.9,-4,-9,-19],[2,-.6,-.5,-14.8],[2.9,.8,5.4,-13.6],[3.9,3.4,10,-13],[5,7,11.5,-9]]],
      [4.4, [...spin(3.2, 7.4, -1.5708 - 9.2, -1.5708, 8.4, G, 7.5, 4), [30,.02,G,-4]]],
      [11.6, [[11,-3,G,-4],[11.7,0,G,-4],[12.3,1.4,1.5,-3.6],[13,5.4,3.6,-2.6],[13.7,11.4,4.4,-3.4],[14.4,18.4,1,-7],[15.2,26,-6,-13],[16,32,-8.4,-21],[16.8,34.8,-.5,-28],[17.6,34,10.4,-33.6],[18.4,31,16.8,-41],[19,28.4,17,-49],[19.7,25,18,-57.5],[20.6,18,21.4,-64],[21.6,8,24.6,-61],[22.6,2,28.4,-52],[23.4,5.6,31,-43],[24.2,13,29,-39],[25.4,20,22,-46],[26.4,22,16,-56]]],
      [25.3, [...spin(23.2, 27.4, -1.5708 - 8.4, -1.5708, 12, G, 11, 4), [40,.02,G,-4]]]];
  },
  upd(t, X){
    const q0 = t; t = t < 13.4 ? t : t < 18.2 ? 13.4 + (t-13.4)*.5833 : t - 2; // q0 the clock, t where on its way: slow while it is won
    const D = X.W, P = X.P, A = P.parts, down = t > 7 && t < 11.7 || t > 27.2;
    D.seq2([[0,'rise'],[3.4,'glide'],[5.4,'descend'],[6.9,'land'],[8.95,'shake'],[9.9,'refuse'],[11.1,'look_around'],[11.75,'rise',1.3],[13.1,'ridden'],[13.75,'eat',1.6],[14.75,'eat',1.6],[15.75,'eat',1.6],[16.7,'tame',1.8],[18,'ridden'],[19,'rise'],[20.8,'glide'],[22.4,'ridden'],[27.3,'descend'],[29,'land'],[30.5,'coil']], q0, .3); D.hurt(0); X.sw && (X.sw.visible = false);
    const rest = seg(t,28.2,29.4); swim(D, railAt(X.R, t), t, {amp: down ? .02 : t > 11.6 && t < 13 ? .1 : .3, w:down ? 1.5 : t > 14 && t < 25 ? 5.6 : 4.2, k:1 - rest, nk: down ? .55*(1-rest) : t > 14 && t < 25 ? .7 : .85});
    const ride = t > 8.5 && t < 27.9; if (D.p0) X.c0 = D.p0.clone();
    if (!ride){ P.g.rotation.order = 'XYZ'; P.g.rotation.x = P.g.rotation.z = 0; for (const n in A) A[n].rotation.set(0,0,0); A.head.visible = A.hat.visible = true;
      if (t < 4.4) P.path([[0,.2,0,-6.4],[1.4,-.1,0,-8.6],[2.2,-.1,0,-8.6],[2.7,.3,0,-8]], t); else if (t < 8.6) P.path([[4.4,-2.2,0,1.4],[7.5,-2.2,0,1.4],[8.55,-.3,0,-2.7]], t); else P.path([[27.9,.6,0,-3.2],[28.9,1.5,0,-1.2],[31,1.5,0,-1.2]], t);
      const see = D.ready ? D.wpos('head') : D.g.position; if (t < 7.5 || t > 28.9) P.face(see); else if (t < 1.4) P.g.rotation.y = Math.PI; P.look(see); A.right_arm.rotation.x -= .2;
      const cr = seg(t,29.1,29.35)*(1 - seg(t,30.2,30.5)); A.body.rotation.x = .6*cr; A.right_leg.position.z = A.left_leg.position.z = -.32*cr; P.g.position.y = X.floor(P.g.position.x, P.g.position.z) - .14*cr; if (P.g.position.y < -1) P.g.position.y = 0; if (t > 29.1) A.right_arm.rotation.x = -1.3*cr; }
    else { const q = D.g.quaternion, up = V3(0,1,0).applyQuaternion(q), fw = V3(0,0,1).applyQuaternion(q), sd = D.ready ? D.wpos('saddle') : D.g.position, g = D.v0 ? 0 : 0; P.g.quaternion.copy(q); const bob = Math.sin(t*4.2)*.03; P.g.position.copy(sd).addScaledVector(up, -.56 + bob).addScaledVector(fw, .1);
      const fast = seg(t,13,14.6)*(1 - seg(t,19.6,21)), feed = seg(t,9.55,9.8)*(1 - seg(t,10.55,10.8)) + [13.55,14.55,15.55].reduce((s, a) => s + seg(q0,a,a+.25)*(1 - seg(q0,a+.55,a+.85)), 0), sway = t < 9.9 ? Math.sin(t*17)*.12*(1 - seg(t,9.3,9.9)) : 0; A.body.rotation.set(.12 + fast*.34 + feed*.5, 0, sway); const h = A.body.rotation.x; A.right_leg.position.z = A.left_leg.position.z = 0;
      A.right_leg.rotation.set(-1.3,0,-.42); A.left_leg.rotation.set(-1.3,0,.42); for (const n of ['right_arm','left_arm']){ A[n].rotation.set(-1 - fast*.35 + Math.sin(t*4.2 + (n > 'm' ? 1 : 0))*.05, 0, sway*2); } if (feed > 0) A.right_arm.rotation.x = -1.35 - feed*.5;
      A.head.rotation.set(-.1 + fast*.1 + feed*.4, sway + (t > 20.4 && t < 25 ? Math.sin(t*1.7)*.7 : 0), 0, 'YXZ'); if (t > 11 && t < 11.7) A.head.rotation.x = .35; A.hat.rotation.copy(A.head.rotation); const pov = t >= 16.2 && t < 19.9; A.head.visible = A.hat.visible = !pov; X.eye = P.g.position.clone().addScaledVector(up, 1.78).addScaledVector(fw, .1 + fast*.2); }
    X.st.visible = t > 6 && t < 10.7 || q0 > 13.4 && q0 < 16.3; X.rod.visible = t > 19.9 && t < 27.9;
    X.d = D.g.position.clone(); X.hd = D.ready ? D.wpos('head') : X.d; X.pc = P.g.position.clone().add(V3(0,1.1,0)); X.al = x => D.along ? D.along(x) : {p:X.d.clone(), f:V3(0,0,1), u:V3(0,1,0)};
    // the breath layer: slow banks of it that they rise through
    if (q0 > 12.9 && q0 < 18.6) X.pour('bank', 44, n => { const c = X.al(-2 - Math.random()*9).p; for (let i=0;i<n;i++) X.emit('dragon_breath', c.clone().add(V3((Math.random()-.5)*11, -2.6 + Math.random()*2, (Math.random()-.5)*9)), {n:1, r:0, v:[0,.12,0], sp:.3, life:2.6, size:.9, col:'#4ab8c4', op:.3, grow:.5}); });
    // the rider's-eye view leans with it
    const e = X.al(0), hz = V3(0,1,0).cross(e.f).normalize(); X.lean = -Math.asin(cl(e.u.dot(hz), -1, 1))*57.3*.55;
    if (t > 13.4 && t < 25) X.pour('w', 16, n => X.emit('cloud', X.al(-14).p.add(V3((Math.random()-.5)*9,(Math.random()-.5)*7,(Math.random()-.5)*9)), {n:1, r:0, v:[0,0,0], sp:.2, life:1.8, size:.32, col:'#d5f4f6', op:.4}));
  },
  shots:[
    [0, {on:X => V3(X.d.x*.6, Math.max(X.d.y*.8, 2.1), X.d.z), a:[0,0,4], at:(X,t,u) => V3(1.7 - u*.4, 2.1 - u*.7, -5 - u*.6), fov:52, fov2:62, follow:5, dof:.5}],
    [4.4, {on:X => X.pc.clone().lerp(X.d, .6), a:[0,0,4], at:(X,t,u) => V3(-2 + u*2.8, 1.3, 8.2 - u*1.2), fov:58, fov2:48, follow:9, dof:.5}],
    [7.3, {on:X => X.hd, a:[34,8,3.8], b:[14,2,2.9], fov:42}],
    [8.5, {on:X => X.hd.clone().lerp(X.pc, .55), a:[30,10,5], b:[14,6,4.2], fov:46, dof:.6}],
    [11.55, {on:X => X.hd.clone().lerp(X.pc,.3), a:[0,0,4], at:(X,t,u) => V3(6.4, .7, -1.5), fov:50, fov2:64, follow:12, hand:2.5}],
    [13.35, {on:X => X.hd.clone().lerp(X.pc, .45), a:[0,0,4], at:(X,t,u) => { const e = X.al(-3.1 + u*.5); return e.p.addScaledVector(e.f.clone().cross(V3(0,1,0)).normalize(), -3.3 + u*.5).add(V3(0,.9,0)); }, fov:52, fov2:46, follow:16, hand:1.6, dof:.6}],
    [16.6, {on:X => X.hd.clone().lerp(X.pc, .4), a:[0,0,4], at:X => { const e = X.al(-6.6); return e.p.add(V3(0,1.5,0)).addScaledVector(e.f.clone().cross(V3(0,1,0)).normalize(), .9); }, fov:44, follow:16, hand:1.6, dof:.6}],
    [18.2, {on:X => X.al(-9).p.lerp(X.hd, .5), a:[0,0,4], at:X => X.eye || X.pc, fov:72, fov2:78, follow:20, hand:1.5, dof:0}],
    [21.9, {on:X => X.pc.clone().lerp(X.hd, .5), a:[0,0,4], at:(X,t,u) => { const e = X.al(-6.4 + u*2); return e.p.addScaledVector(e.f.clone().cross(e.u), 2.6 - u*5).add(V3(0,-1.6 + u*2.4,0)); }, fov:52, follow:16, hand:2}],
    [24.5, {on:X => X.d.clone().add(V3(0,-1.8,0)), a:[0,0,4], at:(X,t,u) => V3(12, 21 + u*1.5, -51), fov:58, follow:8}],
    [27.3, {on:X => X.d.clone().lerp(V3(0,1.6,-2), .3), a:[0,0,4], at:(X,t,u) => V3(6.4 - u, .8 + u*.4, 6.4), fov:60, fov2:44, follow:10, dof:.6}],
    [30.1, {on:X => X.d.clone().add(V3(1.1,.5,.9)), a:[-30,14,7], b:[-14,10,5.8], fov:46}]],
  caps:[[4.4,'The only Wyrm that carries a rider.'],[7.4,''],[8.9,'Even a wild one lets you climb on.'],[10.3,'But it only eats in the breath,'],[12.2,'so let it carry you up there.'],[13.9,'A few handfuls of Coral Dust win it.'],[17.9,'Now forward flies where you look,'],[19.1,'and jump climbs.'],[20.8,'A Breathbloom on a Stick spurs it on.'],[23,''],[30.6,'Crouch, and it rests where you leave it.']],
  cues:[[.7,X => X.snd('elder_wyrm/ambient',.7,.9)],[2.4,X => { X.shake(.5); }],[5,X => X.snd('elder_wyrm/ambient',.8)],[7.2,X => { X.shake(.7); X.W.jolt(.5); X.emit('poof', V3(-.6,.15,-4), {n:26, flat:true, v:[0,.3,0], sp:3.4, r:1.4, size:.55, life:.8, col:'#d8e8dc', add:false, op:.5}); }],
    [9,X => X.snd('elder_wyrm/ambient',.8,1.12)],[9.95,X => { X.snd('elder_wyrm/refuse'); X.emit('smoke', X.hd.clone().add(V3(0,.4,0)), {n:8, r:.5, sp:.5, v:[0,.5,0], size:.26, life:.9, col:'#6a6478', add:false, op:.7}); }],
    ...[13.85,14.85,15.85].map(a => [a, X => { X.snd('elder_wyrm/eat'); X.emit('end_rod', X.hd.clone().add(V3(0,.2,0)), {n:9, r:.3, sp:.7, v:[0,.2,0], size:.13, life:.7, col:'#ff9ad0'}); }]),[16.8,X => { X.snd('elder_wyrm/tame'); X.emit('heart', X.hd.clone().add(V3(0,.6,0)), {n:9, r:.8, v:[0,.8,0], sp:.4, life:1.1, size:.24, add:false}); }],[11.8,X => { X.snd('elder_wyrm/ambient',.9,1.05); X.shake(.8); X.emit('poof', V3(.4,.2,-4), {n:34, flat:true, v:[0,.4,0], sp:5.4, r:1.2, size:.7, life:.9, col:'#d8f0e8', add:false, op:.5}); }],
    [12.7,X => X.shake(1)],[19,X => X.snd('elder_wyrm/ambient',.7)],[20.9,X => { X.snd('elder_wyrm/boost',.7,1.15); X.shake(.7); }],[24.8,X => X.snd('elder_wyrm/ambient',.6,.92)],[29.4,X => { X.shake(.6); X.emit('poof', V3(-.6,.15,-4), {n:22, flat:true, v:[0,.3,0], sp:3, r:1.3, size:.5, life:.8, col:'#d8e8dc', add:false, op:.5}); }],[31.6,X => X.snd('elder_wyrm/ambient',.5,.85)]]});

// ---------- the Wyrm Shadow's further chapters ----------
const SHADOW_MORE = [
// ---- a Wyrm swims through the grove, and what it casts unfolds behind it and goes its own way ----
{dur:11, uses:X => [X.W, ...X.S], slow:[[8.35,8.6,.45]],
  set(X){ X.RQ = [[-1,-1.5,4,-19],[0,-.6,3.6,-14.4],[1.5,.6,3.1,-9],[3,2,2.8,-3],[4.2,4.4,3.6,2],[5.2,7.6,5,7],[6.4,14,9,15],[7.6,24,14,24]];
    X.RU = [[[2,.1,3.3,-8.6],[3.4,.6,3.2,-7.2],[4.3,1.6,2.8,-3.4],[5.2,3.5,3,1.6],[6.2,2,3.2,5.6],[7.4,-3,3,5.8],[8.6,-5.4,3.6,1],[10,-3.4,5.2,-6],[11.6,2,8,-14]], [[3.1,-1.7,4.1,-9.8],[4.6,-1.3,3.9,-8.4],[5.6,1.4,3.6,-5],[6.8,4.2,3.2,-1.6],[7.8,3.4,2.7,2],[8.6,1.3,2.3,3.8],[9.4,-1.8,3,4.6],[10.4,-4,4.6,-.4],[11.8,-1,7,-9]]]; },
  upd(t, X){
    if (X.sw2) X.sw2.visible = false; X.W.g.visible = t < 7.4; X.W.hurt(0); X.W.seq2([[0,'swim']], t); swim(X.W, X.RQ, t, {amp:.2, w:5.4});
    X.S.forEach((S, i) => { const a = [2.05,3.2][i]; S.g.visible = t > a; S.hurt(0); S.seq2(i ? [[0,'spawn',1,-a],[a,'spawn'],[a+1.4,'glide_ripple'],[7.2,'glide_snap',1,2.05],[9.3,'glide_soar']] : [[0,'spawn'],[a,'spawn'],[a+1.4,'glide'],[4.7,'glide_roll',1,2.3],[7.8,'climb'],[9,'glide_soar']], t, .25); swim(S, X.RU[i], t, {amp:.17*seg(t,a+.6,a+1.6), w:5, wave:.9}); });
    const A = X.S[0], B = X.S[1]; X.w = X.W.p0 || V3(0,3,-10); X.d = t < 2.1 ? V3(.1,3.3,-8.4) : A.p0 || V3(); X.d2 = B.p0 || V3(0,3,-8); X.haze.material.opacity = .95;
    X.S.forEach((S, i) => { const a = [2.05,3.2][i]; if (t > a && t < a+1.2) X.pour('un'+i, 26, n => X.emit('large_smoke', X.RU[i] && (S.p0 || X.d).clone(), {n, r:.7, sp:.5, v:[0,.25,0], size:.42, life:.9, col:'#2a2340', add:false, op:.5})); });
  },
  shots:[
    [0, {on:X => X.w.clone().add(V3(0,-.2,0)), at:(X,t,u) => V3(3.4 - u*.2, 1.2, -1.6 + u*.2), fov:46, fov2:52, follow:9, hand:1.6, dof:.4}],
    [1.95, {on:X => X.d.clone().add(V3(0,-.1,0)), at:(X,t,u) => V3(-1.7 + u*.3, 1.7, -4.2 + u*.3), fov:48, fov2:42, follow:7, dof:.5}],
    [3.75, {on:X => X.d.clone().lerp(X.w,.4), at:(X,t,u) => V3(-3 - u*.3, .9, 3.4), fov:58, fov2:52, follow:8, dof:.3}],
    [5.2, {on:X => X.d, at:(X,t,u) => V3(.1 - u*.6, 1.3, 2.2 - u*.2), fov:52, fov2:46, follow:14, hand:1.8, dof:.5}],
    [7.4, {on:X => X.d2.clone().add(V3(0,.05,0)), at:(X,t,u) => V3(-2.5 + u*.2, 1.7, 6.8), fov:48, fov2:44, follow:12, hand:1.8, dof:.7}],
    [9.05, {on:X => X.d.clone().lerp(X.d2,.5), at:(X,t,u) => V3(2.4, 1, 5.4), fov:58, fov2:48, follow:6, dof:.3}]],
  caps:[[2.2,'A Wyrm casts it, and it goes its own way.'],[5,'']],
  cues:[[.2,X => X.snd('wyrm/ambient',.7,.96)],[2.1,X => X.snd('wyrm_shadow/ambient',.7,.8)],[3.3,X => X.snd('wyrm_shadow/ambient',.5,.92)],[4.2,X => X.snd('wyrm_shadow/flap',.6)],[6,X => X.snd('wyrm_shadow/flap',.7,1.05)],[8.42,X => X.snd('wyrm_shadow/bite',.5,1.1)],[9.4,X => X.snd('wyrm_shadow/ambient',.6,1.05)]]},
// ---- it hangs and flares, then dives; struck in the dive it reels off, and the other waits for its turn ----
{dur:15, uses:X => [X.P, ...X.S], slow:[[1.3,1.7,.6],[2.5,2.7,.35],[7.7,7.9,.35]],
  set(X){ X.sw2 = X.P.hold('sword', .05); X.mem = SP.item(X, 'phantom-membrane');
    X.RF = [[[-.5,-7,7,-15],[.4,-2.2,5,-9.8],[1,-.5,4.2,-7.6],[1.9,.1,3.8,-6.3],[2.25,.25,2.8,-3.6],[2.6,.35,1.75,-.75],[3.1,1.6,2.9,-1.8],[3.9,3.6,4.8,-4.6],[4.9,3.4,5.8,-9],[5.7,1.4,5.2,-10.8],[6.3,.7,4.4,-9.2],[7.1,.6,3.9,-7.4],[7.45,.6,2.8,-3.8],[7.8,.6,1.75,-.55],[8.15,-.5,1.3,.5],[8.6,-1.5,.6,1.2],[9,-1.9,.42,1.5],[16,-2.1,.4,1.7]],
      [[-.5,8,7,-16],[1,4.6,5.8,-12],[2.1,3.1,5,-8.8],[4,2.5,4.6,-7.3],[4.45,1.5,2.6,-3],[4.8,.3,1.75,.4],[5.15,-.9,1.9,3.4],[5.9,-2.6,4.2,7],[7,-3.6,6.6,6],[8.4,-4.6,7,-1],[10,-1,7.2,-6.6],[11.6,3.6,6.4,-8],[13,.4,5.6,-9.4],[14.2,-3,5,-8],[16,-7,5.6,-3]]]; },
  upd(t, X){
    const P = X.P, A = P.parts, [S, B] = X.S, h1 = 2.6, h2 = 7.8; SP.start(P, t, X); X.sw2.visible = true; S.g.visible = t < 9.7; B.g.visible = true; B.hurt(0); S.hurt([h1,h2].some(h => t > h && t < h+.4) ? 1 : 0); X.haze.material.opacity = .85;
    S.seq2([[0,'glide'],[.95,'flare'],[1.9,'swoop'],[h1,'recoil'],[3.8,'climb'],[5,'circle_left'],[6.3,'flare'],[7.1,'swoop'],[h2,'death']], t, .16); B.seq2([[0,'circle_right'],[2,'flare'],[4,'swoop'],[4.72,'bite'],[5.2,'climb'],[6.4,'glide'],[8.6,'circle_right']], t, .18);
    const dv = q => q.some(([a, b]) => t > a && t < b); swim(S, X.RF[0], t, {amp:dv([[.95,2.6],[6.3,7.8]]) ? .04 : .15*(1-seg(t,h2,h2+.5)), w:5, wave:.9, k:1-seg(t,8.1,8.9), nk:1-seg(t,8.1,8.9)*.9}); swim(B, X.RF[1], t, {amp:dv([[2,4.8]]) ? .04 : .16, w:5, wave:.9});
    X.d = S.p0 || V3(0,4,-7); X.d2 = B.p0 || V3(3,5,-8); const L = V3(-2.1,.32,1.9);
    DR.go(P, X, [[0,-.1,0,1.1],[4.35,-.1,0,1.1],[4.75,1.5,0,1.7],[5.6,1.5,0,1.7],[6.6,.5,0,1.1],[10,.5,0,1.1],[10.9,-1.2,0,1.5],[16,-1.2,0,1.5]], t, {face:t < 2.9 ? X.d : t < 5.7 ? X.d2 : t < 9.6 ? X.d : t < 12.3 ? L : V3(X.d2.x,0,X.d2.z)}); P.look(t < 2.9 ? X.d : t < 5.7 ? X.d2 : t < 9.6 ? X.d : t < 12.3 ? L : X.d2);
    for (const h of [h1,h2]){ const r = seg(t,h-1.1,h-.6)*(1-seg(t,h-.12,h-.05)); A.right_arm.rotation.x -= .8*r; P.swing(t, h-.1, 1.2); } DR.sneak(P, seg(t,11,11.3)*(1-seg(t,12,12.3))); if (t > 4.3 && t < 5) A.body.rotation.z = -.2*Math.sin(seg(t,4.3,5)*3.14); else A.body.rotation.z = 0;
    SP.drop(X, X.mem, t, 7.95, V3(-.6,1.2,.4), L, [11.75, V3(-1.4,.9,1.6)]); X.hd = S.ready ? S.wpos('head') : X.d; X.pc = P.g.position.clone().add(V3(0,1.2,0));
    if (t > h2 && t < 9.6) X.pour('un', 14, n => X.emit('large_smoke', X.d.clone(), {n, r:.8, sp:.4, v:[0,.5,0], size:.4, life:.9, col:'#2a2340', add:false, op:.5}));
  },
  shots:[
    [0, {on:X => X.d.clone().add(V3(0,.1,0)), at:(X,t,u) => V3(-1.9 + u*.3, 2.6, -2.9 + u*.1), fov:52, fov2:40, follow:9, hand:1.6, dof:.5}],
    [1.85, {on:X => X.pc.clone().lerp(X.d,.42), at:(X,t,u) => V3(4.2 - u*.3, 1.3, 2.3), fov:56, fov2:48, follow:10, hand:2, dof:.5}],
    [3.2, {on:X => X.d2.clone().add(V3(-.2,-.2,0)), at:(X,t,u) => V3(-1.5, 1.5, 3.2 - u*.1), fov:50, fov2:44, follow:9, hand:1.6, dof:.4}],
    [4.2, {on:X => X.pc.clone().lerp(X.d2,.35), at:(X,t,u) => V3(-3.4, 1, 3.6 + u*.8), fov:56, follow:9, hand:2.2, dof:.5}],
    [5.8, {on:X => X.d.clone().lerp(X.pc,.3), at:(X,t,u) => V3(2.3, 1.5, 4.2 - u*.2), fov:56, fov2:50, follow:8, hand:1.6, dof:.4}],
    [7.3, {on:X => X.pc.clone().lerp(X.d,.5), at:(X,t,u) => V3(-3.6 - u*.4, 1.2, 4.6 + u*.2), fov:54, fov2:46, follow:10, hand:2, dof:.6}],
    [9.6, {on:X => X.pc.clone().lerp(V3(-2.1,.5,1.9),.55), at:(X,t,u) => V3(-4.7, .9 , 3.6 - u*.3), fov:46, fov2:44, follow:5, dof:.6}],
    [12.4, {on:X => X.pc.clone().lerp(X.d2,.38), at:(X,t,u) => V3(1 + u*.3, .7, 5.6 + u*.4), fov:56, fov2:60, follow:5, dof:.3}]],
  caps:[[.8,'It hangs a moment, wings spread, then dives.'],[2.9,'Struck in the dive, it reels off.'],[5,''],[8.4,'It is thin stuff, and dies easily.'],[10.6,'Sometimes it leaves a Phantom Membrane.'],[13.4,'']],
  cues:[...[[.95,1],[2,.85],[6.3,1.05]].map(([a, p]) => [a, X => X.snd('wyrm_shadow/flare',.9,p)]),...[[1.9,1],[4,1.06],[7.1,.96]].map(([a, p]) => [a, X => X.snd('wyrm_shadow/swoop',1,p)]),
    [2.6,X => { X.snd('wyrm_shadow/hurt'); X.shake(1); X.S[0].jolt(1.2); X.emit('crit', X.hd, {n:16, sp:3, v:[0,1.2,-.6], size:.2, life:.5, g:5}); X.emit('large_smoke', X.d, {n:10, r:.4, sp:1.8, v:[0,.5,-.6], size:.45, life:.9, col:'#2a2340', add:false, op:.6}); }],[3.9,X => X.snd('wyrm_shadow/flap',.8)],[4.78,X => X.snd('wyrm_shadow/bite',.6,1.1)],[5.3,X => X.snd('wyrm_shadow/flap',.8,1.05)],
    [7.8,X => { X.snd('wyrm_shadow/death'); X.shake(1.2); X.emit('crit', X.hd, {n:20, sp:3.2, v:[0,1.2,-.4], size:.22, life:.6, g:5}); }],[8.95,X => X.emit('poof', V3(-1.9,.15,1.5), {n:10, flat:true, v:[0,.2,0], sp:1.6, r:.5, size:.35, life:.6, col:'#d8dcb4', add:false, op:.5})],[9.6,X => X.emit('poof', X.d.clone().add(V3(.3,.2,-.6)), {n:18, r:.8, sp:.5, v:[0,.5,0], size:.45, life:.9, col:'#efeaf6', add:false, op:.8})],[12.8,X => X.snd('wyrm_shadow/ambient',.7,.95)]]},
];
// ---------- end of the Wyrm Shadow's chapters ----------
// ---------- Wyrm Shadow: circles in the dark, stoops, bites; a cat sees it off ----------
trailer('wyrm-shadow', {...GROVE, title:'Wyrm Shadow', dur:27, more:SHADOW_MORE, still:9.6, haze:'#6fc0c0', hazeK:.62, top:'#0d2c36', fog:[9,58], amb:.4, key:.17, keyCol:'#c9c6ff', bounce:'#2a2a48', keyAt:[5,34,5], fill:.3, rim:1.1, rimCol:'#b8f4ff', tint:'#f0e8ff', lift:'#0a1626', moteN:50, moteSize:1.2, slow:[[9.35,9.75,.45],[12.62,12.85,.35],[18.55,18.8,.4]],
  set(X){
    const T = [[-7,-5],[6,-7],[-10,3],[10,1],[-13,-8],[13,-9],[-5,-15]];
    X.land(18, (x,z,d,n) => { const near = Math.min(...T.map(q => Math.hypot(x-q[0], z-q[1]))), v = SET.vein(x, z, 27, 4.5); return {h: d < 8.5 ? 0 : Math.max(0, (SET.vein(x, z, 7, 5) - .5)*2.4)*cl((d-8.5)/4) - (d > 15.5 ? 1 : 0), b: near < 2.2 + n && n > .25 ? 'chorus_loam' : v > .93 ? 'breath_moss' : 'end_stone'}; }, {deep:8});
    SET.parasol(X, -7, -5, 14, {seed:3, lean:1}); SET.parasol(X, 6, -7, 17, {seed:9, limbs:4, crown:4}); SET.parasol(X, -10, 3, 13, {seed:14, lean:1}); SET.parasol(X, 10, 1, 13, {seed:22, lean:1.4}); SET.parasol(X, -13, -8, 15, {seed:41}); SET.parasol(X, 13, -9, 14, {seed:51});
    SET.chorus(X, -5, -15, .9); SET.chorus(X, 8, -4, .8);
    let i = 0; for (const [x,z] of T) for (let k=0;k<5;k++){ i++; const a = hn(i,2,5)*6.283, r = 1.7 + hn(i,4,5)*1.8, p = Math.round(x + Math.cos(a)*r), q = Math.round(z + Math.sin(a)*r), y = X.floor(p,q); if (y > -3 && y < 3 && Math.hypot(p,q) > 4 && /stone|loam|moss/.test(X.cell(p,y,q) || '')) X.put(p, y+1, q, ['grove_sprout','chorus_litter','domain_coral','breathbloom','grove_sprout'][k]); }
    X.put(2, 1, 1, 'soul_lantern'); X.lan = X.lamp(V3(2,1,1), '#8fe0ff', .34, 7); X.put(-3, 1, 5, 'breathbloom'); X.put(-4, 1, 4, 'grove_sprout'); X.put(3, 1, 6, 'chorus_litter');
    SET.far(X, [[-30,-3,-42,9],[30,-8,-46,9]]);
    // the bright haze low in the sky that the dark shapes are seen against
    const c = document.createElement('canvas'); c.width = c.height = 128; const g = c.getContext('2d'), q = g.createRadialGradient(64,64,2,64,64,64); q.addColorStop(0,'rgba(214,255,250,1)'); q.addColorStop(.3,'rgba(150,232,232,.55)'); q.addColorStop(1,'rgba(90,190,200,0)'); g.fillStyle = q; g.fillRect(0,0,128,128);
    X.haze = new TH.Sprite(new TH.SpriteMaterial({map:new TH.CanvasTexture(c), transparent:true, depthWrite:false, fog:false, opacity:.62})); X.haze.position.set(1, 15, -88); X.haze.scale.set(100, 72, 1); X.haze.renderOrder = -5; X.s.add(X.haze);
    X.S = [0,1].map(i => X.mob('wyrm-shadow', {s:1.2 + i*.08})); X.W = X.mob('wyrm', {s:1.3}); X.P = X.player(); X.cat = X.mob('cat', {s:.8});
    const ring = (t0, t1, a0, w, r, y) => { const k = []; for (let t=t0;t<=t1+.01;t+=.3){ const a = a0 + (t-t0)*w; k.push([t, Math.cos(a)*r, y + Math.sin(t*1.3 + a0)*.5, Math.sin(a)*r]); } return k; };
    // the Wyrm over the clearing, then across the glow; each shadow on the same line, late, a little to one side
    const over = [[-1,-12,10,10],[.8,-5.6,9.6,4.4],[2,0,9.4,.6],[3.2,5.6,9.6,-2.6],[4.6,13,10,-5]], glow = [[3,-11,4.6,-13],[4.6,-5,4.2,-8.4],[6,-.4,3.9,-6.4],[7.4,3.6,5.2,-9],[9,5,7.6,-16],[11,2,11,-27]];
    const late = (K, d, o) => K.map(k => [k[0]+d, k[1]+o[0], k[2]+o[1], k[3]+o[2]]);
    X.RW = [[0, over],[4.1, glow]];
    X.RS = [0,1].map(i => { const o = [[.5,-.4,.8],[-.9,.5,-.5],[.7,.9,-1.2]][i], f = i*3.14;
      return [[0, late(over, .85 + i*.55, o)],[4.1, late(glow, .8 + i*.5, o)],
        [7.9, i ? late([[6.8,-9,4,-12],[8,-3.4,4.2,-9.4],[9.2,3,4.6,-9],[10.6,9,6,-12]], i*.35, [0,i*.9,-i*1.6]) : [[6.9,2,5,-18],[7.9,.8,3.2,-11],[8.6,-1.2,2.1,-6.4],[9.3,-2.5,1.6,-1.8],[9.9,-2.2,1.6,2.2],[10.6,-2.8,2.2,7]]],
        [10, i ? ring(9, 13.2, f, 1, 6 + i, 5 + i*.8) : [[9.4,-6,4.4,-13],[10,-1.6,6.6,-12],[10.5,.5,6.4,-10.6],[11.3,.9,6,-9.2],[11.8,1,5,-6.4],[12.2,.6,3.3,-3],[12.62,.05,1.6,.1],[13.1,.9,1.7,3.4],[13.9,4.6,4,7],[15,9,7,8]]],
        [14.1, ring(12.6, 18, f, 1.35, 3.1 + i*.45, 4 + i*.55)],
        [16.9, i ? ring(16, 19.4, f, .9, 6 + i, 6.4 + i) : [[16.2,4,6.6,-13],[16.9,2,5.5,-9.4],[17.75,1.5,5,-7.8],[18.15,.9,3.4,-3.9],[18.5,.45,1.95,-1],[18.9,1.1,2.6,-.5],[19.5,3.2,4.6,-2.4],[20.4,6,7,-7],[21.6,5,9,-16]]],
        [19.9, i ? [[18.4,-5+i*2,5+i,-1],[19.9,-2.6+i*2.4,5.4+i*.7,-4],[21,-1+i*2.4,6+i,-9],[22.6,1+i*3,8+i,-18],[25,4+i*3,12+i,-34]] : [[18.9,1.1,2.6,-.5],[19.9,3.2,4.4,-4],[21,3.6,6,-9.4],[22.6,3,9,-18],[25,0,13,-34]]],
        [23.2, i ? late([[22,-16,12,-24],[24,-4,12,-28],[27.5,12,14,-32]], i*.5, [0,i,-i*3]) : [[22.2,-9,8.4,9],[23.6,-4.6,8.2,6.4],[24.6,-1,8.1,4],[25.5,3.4,8.3,3.6],[26.3,7,9,6.4],[27.4,10,10,12]]]]; });
  },
  upd(t, X){
    if (X.sw2) X.sw2.visible = false; X.S.forEach(S => { S.g.visible = true; S.hurt(0); });
    const P = X.P, A = P.parts, S0 = X.S[0]; X.W.g.visible = t < 8.4; X.W.seq2([[0,'swim'],[5,'drift'],[6.4,'swim']], t); swim(X.W, railAt(X.RW, t), t, {amp:.2, w:5.4});
    X.S.forEach((S, i) => { S.seq2(i === 0 ? [[0,'glide'],[4.1,'glide_ripple'],[7.9,'glide'],[10,'circle_left'],[10.5,'flare'],[11.3,'swoop'],[12.5,'bite'],[12.95,'climb'],[14.1,'circle_left'],[16.9,'flare'],[17.8,'swoop'],[18.5,'recoil'],[19.6,'climb'],[23.2,'glide']] : [[0,'glide'],[4.1,'glide_ripple',1,i],[7.9,'glide'],[10,'circle_left'],[19.0,'recoil'],[19.9,'climb'],[23.2,'glide']], t + (i ? i*.13 : 0), .22);
      swim(S, railAt(X.RS[i], t), t + i*.7, {amp: i === 0 && (t > 11.5 && t < 12.7 || t > 17.8 && t < 18.5) ? .03 : .17, w:5, wave:.9}); });
    // he crosses the clearing, a shadow runs over him and he stops and looks up
    const fear = seg(t,12,12.4)*(1 - seg(t,12.6,12.7));
    P.path([[0,-3.4,0,3.2],[1.9,-.2,0,1.2],[2.6,0,0,1],[12.05,0,0,1],[12.62,-.25,0,1.4],[13.1,-.9,0,2.9],[14.4,-.9,0,2.9],[16,0,0,1.6],[27,0,0,1.6]], t);
    const see = t < 1.7 ? V3(4,1.6,-2) : t < 4.1 ? X.S[t < 3 ? 0 : 1].g.position : t < 7.9 ? X.W.g.position : t > 15 && t < 17.4 ? X.S[Math.floor(t/.9)%2].g.position : t > 20.6 && t < 24 ? X.cat.g.position.clone().add(V3(0,.9,0)) : S0.g.position;
    X.see = X.see && t - X.lk < .2 && t >= X.lk ? X.see.lerp(see, 1 - Math.exp(-(t - X.lk)*6)) : see.clone(); X.lk = t; if (t > 2.2 && !(t > 12.6 && t < 13.4)){ const y = Math.atan2(X.see.x - P.g.position.x, X.see.z - P.g.position.z), d = Math.atan2(Math.sin(y - (X.py ?? y)), Math.cos(y - (X.py ?? y))); X.py = (X.py ?? y) + (X.dt ? cl(d, -5*X.dt, 5*X.dt) : d); P.g.rotation.y = X.py; } P.look(X.see);
    if (fear > 0){ A.right_arm.rotation.x = A.left_arm.rotation.x = -1.7*fear; A.body.rotation.x = -.12*fear; } P.hurt(t > 12.62 && t < 13.05 ? 1 : 0); P.g.rotation.x = 0; if (t > 12.62 && t < 13.9){ const k = seg(t,12.62,12.95)*(1 - seg(t,13.3,13.9)); P.g.rotation.x = -.5*k; P.g.position.y = Math.sin(cl((t-12.62)/.5)*Math.PI)*.45; A.right_arm.rotation.x = A.left_arm.rotation.x = -1.1*k; }
    X.cat.path([[13.2,6.4,0,6.8],[14.6,4.4,0,5],[17.2,1.1,0,1.9],[17.9,.8,0,.9],[20.6,.8,0,.9],[21.5,.75,0,1.15],[27,.75,0,1.15]], t); if (t > 17.8) X.cat.face(lerp(Math.PI, 2.5, seg(t,20.8,21.6))); X.cat.seq2([[0,'walk'],[17.85,'idle']], t); X.cat.g.visible = t > 13.6;
    if (t > 18.3 && t < 19.3){ const k = Math.sin(seg(t,18.3,18.6)*(1 - seg(t,18.9,19.3))*1.57); X.cat.g.position.y = .22*k; X.cat.inner.rotation.x = -.35*k; } else { X.cat.inner.rotation.x = 0; }
    X.haze.material.opacity = t > 4.1 && t < 10 || t > 19.9 ? .95 : .75;
    X.d = S0.p0 || S0.g.position; X.hd = S0.ready ? S0.wpos('head') : X.d; X.w = X.W.p0 || X.W.g.position; X.pc = P.g.position.clone().add(V3(0,1.2,0)); X.c = X.cat.g.position.clone().add(V3(0,.5,0));
  },
  shots:[
    [0, {on:X => X.pc.clone().add(V3(.6,-1.2,-.4)), a:[24,62,9], b:[10,56,7.4], fov:52, follow:4, dof:.3}],
    [4.1, {on:X => X.w.clone().lerp(X.S[1].p0 || X.w, .4), a:[0,0,4], at:(X,t,u) => V3(-1 + u*.5, 1.35, 3.6 - u*.4), fov:50, fov2:40, follow:7, dof:.3}],
    [7.9, {on:X => X.hd, a:[0,0,4], at:(X,t,u) => V3(-2.5, 1.2, 2.7), fov:40, fov2:58, follow:12, hand:1.6}],
    [10, {on:X => X.d.clone().lerp(X.pc, .12), a:[0,0,4], at:(X,t,u) => V3(1.5 - u*.2, 1.6, 1.4 - u*.3), fov:40, fov2:50, follow:9, hand:1.6, dof:.4}],
    [12.3, {on:X => X.pc.clone().lerp(X.d, .3), a:[-78,4,5], b:[-62,8,5.6], fov:50, follow:9}],
    [14.1, {on:X => V3(-.2,0,1.4), a:[-20,72,12.4], b:[24,66,11.4], fov:46, dof:.2}],
    [15.5, {on:X => X.c, a:[-34,4,2.6], b:[-66,0,2.2], fov:46, follow:10}],
    [16.9, {on:X => X.d.clone().lerp(X.c, .5), a:[0,0,4], at:(X,t,u) => V3(3.1 - u*.4, .75, 3.3), fov:50, follow:9, hand:1.8, dof:.6}],
    [19.9, {on:X => X.d.clone().lerp(X.S[1].p0 || X.d, .4), a:[0,0,4], at:(X,t,u) => V3(2.6, 1 + u*.4, 5.2), fov:50, fov2:36, follow:6, dof:.3}],
    [21.7, {on:X => X.c.clone().add(V3(-.3,.45,0)), a:[36,6,3.6], b:[18,4,3.1], fov:44}],
    [23.2, {on:X => V3(-1.2,.2,1), a:[-14,50,9.6], b:[4,40,10.6], fov:50, dof:.3}]],
  caps:[[4.1,'They gather where Wyrms fly.'],[7.9,''],[10.4,'One folds, and stoops.'],[13.3,''],[14.2,'The other waits its turn.'],[15.7,'A tamed cat'],[17.5,'keeps them off.'],[21.4,''],[23.4,'Without one, they come back.'],[26.4,'']],
  cues:[[.4,X => X.snd('wyrm/ambient',.7)],[1.9,X => X.snd('wyrm_shadow/ambient',.8)],[4.6,X => X.snd('wyrm/ambient',.6,1.05)],[6.4,X => X.snd('wyrm_shadow/flap',.6)],[8.2,X => X.snd('wyrm_shadow/ambient',.9,.94)],[9.5,X => X.snd('wyrm_shadow/flap',.9)],[10.5,X => X.snd('wyrm_shadow/flare')],[11.3,X => X.snd('wyrm_shadow/swoop')],
    [12.62,X => { X.snd('wyrm_shadow/bite'); X.shake(1.2); X.emit('crit', X.pc, {n:16, sp:3, v:[0,1.2,.8], size:.22, life:.5, g:5}); X.emit('large_smoke', X.pc, {n:9, r:.4, sp:1.4, v:[0,.4,1], size:.5, life:.8, col:'#2a2340', add:false, op:.6}); }],[13.05,X => X.emit('poof', V3(-.8,.15,2.8), {n:9, flat:true, v:[0,.2,0], sp:1.8, r:.3, size:.35, life:.5, col:'#d8dcb4', add:false, op:.5})],[14.3,X => X.snd('wyrm_shadow/flap',.7)],[15.2,X => X.snd('wyrm_shadow/ambient',.6,1.08)],[16.95,X => X.snd('wyrm_shadow/flare',.9,1.06)],[17.75,X => X.snd('wyrm_shadow/swoop',1,1.06)],
    [18.52,X => { X.snd('wyrm_shadow/hurt'); X.S[0].jolt(1.2); X.shake(.7); X.emit('large_smoke', X.d, {n:12, r:.4, sp:2, v:[0,.6,-.6], size:.5, life:.9, col:'#2a2340', add:false, op:.6}); }],[19.2,X => X.snd('wyrm_shadow/flap')],[20.1,X => X.snd('wyrm_shadow/flap',.6,.95)],[24.2,X => X.snd('wyrm_shadow/ambient',.5,.88)],[25.4,X => X.snd('wyrm_shadow/flap',.4)]]});
}
