// The traveller: the player model walking on real footfalls, with a star-gold scarf that trails, breath, weight and a gaze.
{
const {TH, V3, line, cl, lerp, ss, seg, rad} = window.TR, W = window.WK;
const wrap = a => Math.atan2(Math.sin(a), Math.cos(a));
window.TR.hero = (X, o={}) => {
  const P = X.player('#3d7fd0'), g = P.g, H = Object.assign(P, {yaw:0, dist:0, ph:0, mv:0, pos:V3(), lean:0}), pt = P.parts, by = {}; for (const n in pt) by[n] = pt[n].position.y;
  { const mt = P.parts.body.material; mt.map = skinTex(o.skin || 'player-efe'); mt.needsUpdate = true; }
  // the scarf: a wrap round the neck and two tails of small cloth pieces that hang, drag and flutter
  const cm = new TH.MeshLambertMaterial({color:'#e0b458', roughness:.95, side:TH.DoubleSide, emissive:new TH.Color('#3a2a08'), emissiveIntensity:.35}), cm2 = cm.clone(); cm2.color.set('#c2923a');
  const neck = new TH.Mesh(new TH.BoxGeometry(.56,.16,.36), cm); neck.position.y = 1.46; g.add(neck); const knot = new TH.Mesh(new TH.BoxGeometry(.2,.2,.12), cm2); knot.position.set(.14,1.44,-.2); g.add(knot);
  const tails = [[.17,9,.115],[.07,7,.115]].map(([x, n, l], k) => ({x, l, p:Array.from({length:n+1}, () => V3()), q:Array.from({length:n+1}, () => V3()), m:Array.from({length:n}, (_, i) => { const m = new TH.Mesh(new TH.BoxGeometry(.15 - i*.004, .03, l*1.12), (i+k)%2 ? cm2 : cm); X.s.add(m); m.castShadow = true; m.frustumCulled = false; return m; }), init:false}));
  const wind = o.wind || (() => V3(.5, 0, -.3)); H.wind = wind;
  const scarf = (t, dt) => { g.updateMatrixWorld(true); const back = V3(0,0,-1).transformDirection(g.matrixWorld);
    for (const T of tails){ const root = g.localToWorld(V3(T.x, 1.42, -.24)); if (!T.init || T.p[0].distanceTo(root) > 2.5){ T.init = true; T.p.forEach((v, i) => { v.copy(root).addScaledVector(back, i*T.l*.5); v.y -= i*T.l*.85; T.q[i].copy(v); }); }
      const n = Math.max(1, Math.round(dt/.0105)), h = dt/n || 0, w = (typeof H.wind === 'function' ? H.wind(t) : H.wind);
      for (let s=0;s<n && h>0;s++){ T.p[0].copy(root); for (let i=1;i<T.p.length;i++){ const v = T.p[i], old = v.clone(), f = 1 - Math.min(.5, 2.2*h); v.add(v.clone().sub(T.q[i]).multiplyScalar(f)); const gust = .6 + .7*Math.sin(t*3.1 + i*.8 + T.x*9) + .4*Math.sin(t*7.3 + i*1.7); v.x += w.x*gust*h*h*16; v.z += w.z*gust*h*h*16; v.y += (-9 + (w.y + w.length()*.5*Math.sin(t*5.3 + i*1.1 + T.x*20))*9)*h*h; T.q[i].copy(old); }
        for (let k=0;k<5;k++){ T.p[0].copy(root); for (let i=1;i<T.p.length;i++){ const a = T.p[i-1], b = T.p[i], d = b.clone().sub(a), L = d.length() || 1e-5, c = d.multiplyScalar((L - T.l)/L*(i === 1 ? 1 : .5)); b.sub(c); if (i > 1) a.add(c); }
          for (let i=1;i<T.p.length;i++){ const l = g.worldToLocal(T.p[i].clone()); if (Math.abs(l.x) < .3 && l.y > 0 && l.y < 1.5 && l.z > -.2 && l.z < .2){ l.z = -.2; T.p[i].copy(g.localToWorld(l)); } const fy = H.pos.y + .04; if (!o.air && T.p[i].y < fy) T.p[i].y = fy; } } }
      T.m.forEach((m, i) => { const a = T.p[i], b = T.p[i+1]; m.visible = g.visible; m.position.copy(a).lerp(b, .5); m.up.set(0,1,0); m.lookAt(b); if (Math.abs(b.y-a.y) > .9*T.l){ m.up.copy(back); m.lookAt(b); } }); } };
  // go(keys, t): walks the line; feet land where the ground is. keys [t, x, y, z]
  H.go = (K, t, q={}) => { const dt = X.dt, p = line(K, t), a = line(K, t-.09), b = line(K, t+.09), v = b.clone().sub(a).divideScalar(.18); v.y = 0; const sp = v.length(); if (Math.abs(t - (H.lt ?? -9)) > .5){ H.yaw = q.yaw ?? (sp > .05 ? Math.atan2(v.x, v.z) : H.yaw); H.mv = cl(sp/2); } H.lt = t;
    H.dist += sp*dt; H.mv += (cl(sp/2.2) - H.mv)*(1 - Math.exp(-dt*9)); const want = q.yaw ?? (q.face ? Math.atan2(q.face.x - p.x, q.face.z - p.z) : sp > .25 ? Math.atan2(v.x, v.z) : H.yaw); H.yaw += wrap(want - H.yaw)*(1 - Math.exp(-dt*(q.turn || 8)));
    const run = cl((sp-3)/3), f = H.dist*(3.2 - run*.75), A = (.62 + run*.45)*H.mv, s = Math.sin(f), back = Math.abs(wrap(Math.atan2(v.x, v.z) - H.yaw)) > 1.8 && sp > .3 ? -1 : 1, br = Math.sin(t*1.9);
    if (dt > 0 && Math.floor(f/Math.PI + .5) !== H.fs && H.mv > .35){ if (H.fs !== undefined && !q.quiet) X.snd(q.step || o.step || 'fx/step', (.32 + run*.35)*(q.vol ?? 1), .94 + Math.random()*.14); if (q.dust !== false && run > .3) X.emit('poof', p.clone().add(V3(0,.08,0)), {n:2, flat:true, v:[0,.3,0], sp:.6, r:.15, size:.22, life:.5, col:'#d8dcb4', add:false, op:.4}); } H.fs = Math.floor(f/Math.PI + .5);
    g.position.copy(p); g.position.y += Math.abs(Math.cos(f))*(.05 + run*.06)*H.mv; g.rotation.set((.05 + run*.16)*H.mv*back, H.yaw + s*.05*H.mv, 0, 'YXZ'); H.pos.copy(p);
    pt.right_leg.rotation.set(s*A*back, 0, 0); pt.left_leg.rotation.set(-s*A*back, 0, 0); pt.right_arm.rotation.set(-s*A*.75, 0, -.05 - .02*br - run*.1); pt.left_arm.rotation.set(s*A*.75, 0, .05 + .02*br + run*.1); pt.body.rotation.set(0, s*.07*H.mv, 0);
    for (const n of ['head','hat','right_arm','left_arm']) pt[n].position.y = by[n] + .008*br*(1 - H.mv); pt.head.rotation.set(-.03 - run*.12 + .02*Math.sin(t*.8), .06*Math.sin(t*.53)*(1-H.mv) - s*.04*H.mv, 0); pt.hat.rotation.copy(pt.head.rotation); H.sp = sp; return p; };
  // gaze(p, k): the head follows, softly
  H.gx = 0; H.gy = 0; H.gaze = (p, k=1) => { const d = p.clone().sub(g.position), y = cl(wrap(Math.atan2(d.x, d.z) - g.rotation.y), -1.15, 1.15)*k, e = cl(-Math.atan2(d.y - 1.6, Math.hypot(d.x, d.z)), -1.1, .9)*k, u = X.dt > .3 || X.dt === 0 ? 1 : 1 - Math.exp(-X.dt*6); H.gx += (e - H.gx)*u; H.gy += (y - H.gy)*u; pt.head.rotation.set(H.gx + .015*Math.sin(X.t*1.9), H.gy, 0, 'YXZ'); pt.hat.rotation.copy(pt.head.rotation); };
  H.crouch = k => { g.position.y -= .16*k; pt.body.rotation.x += .42*k; for (const n of ['right_leg','left_leg']) pt[n].position.z = -.22*k; for (const n of ['head','hat','right_arm','left_arm']) pt[n].position.y = by[n] - .1*k; neck.position.y = 1.46 - .1*k; };
  // swing(u): a sword cut, wind-up, blow and follow-through over u 0..1
  H.swing = (u, side=1) => { if (u <= 0 || u >= 1) return; const w = seg(u,0,.35), b = ss(seg(u,.35,.55)), r = seg(u,.7,1), x = lerp(lerp(-.4, -2.7, ss(w)), -.35, b); pt.right_arm.rotation.set(lerp(x, -.3, r), lerp(0, -.5*side, b)*(1-r), lerp(-.35*w*side, .3*side, b)*(1-r)); pt.body.rotation.y += lerp(.35*w, -.4, b)*(1-r)*side; g.rotation.x += .16*b*(1-r); };
  H.eyeP = () => g.position.clone().add(V3(0,1.55,0)); H.chest = () => g.position.clone().add(V3(0,1.1,0));
  // light carried in the left hand
  H.lantern = (b='lantern', col='#ffd9a0', i=.8, d=11) => { const L = new TH.Group(); W.blk(L, b, 0, -.28, 0, {s:.62}); L.position.set(0,-.66,.06); pt.left_arm.add(L); const l = X.lamp(V3(), col, i, d); (X.ticks = X.ticks || []).push(t => { L.rotation.x = -pt.left_arm.rotation.x + Math.sin(t*3)*.05; l.position.copy(L.getWorldPosition(V3())); l.visible = L.visible && g.visible; l.intensity = i*9*(1 + .07*Math.sin(t*11) + .05*Math.sin(t*17.3)); }); H.lan = L; return l; };
  (X.ticks = X.ticks || []).push(scarf); H.tails = tails; H.neck = [neck, knot]; return H; };
}
