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
trailer('cluster-dragon', {...AIR, title:'Eyrie Sovereign', dur:31, biome:'chorus_grove', haze:'#4a63a0', hazeK:.75, top:'#101a38', still:21.9, fog:[40,170], amb:.36, key:.6, rim:.95, rimCol:'#8fc8ff', fill:.2, slow:[[2.75,3.15,.45],[13.45,13.75,.35]],
  set(X){
    // the nest: a low broken rim round a burnt hollow, open to the south, burn fans thrown out from it
    X.land(31, (x,z,d,n) => { const v = SET.vein(x, z, 5, 5), a = Math.atan2(z, x), fan = SET.vein(a*6+40, d*.16, 8, 1.4), open = z > -2 && Math.abs(x) < z*1.2+4.2; let h = d < 4.6 ? 2 : d < 7 ? (open ? 1.6 : 2.4 + hn(x>>1,z>>1,7)*2.2) : d < 12 ? Math.max(0, 1.9-(d-7)*.5) : Math.max(0,(v-.5)*4)*cl((d-13)/5); if (z > 6 && x > -12 && x < 15 && d > 9) h = 0; if (d > 28) h -= 1;
      return {h, b:d < 3.4 ? (n > .6 ? 'crusted_end_stone' : 'scorched_end_stone') : d < 6.5 ? (n > .5 ? 'scorched_end_stone' : 'crusted_end_stone') : d < 17 && fan > .66 ? (d < 11 ? 'scorched_end_stone' : 'crusted_end_stone') : v > .9 && d > 15 ? 'worn_end_stone' : 'end_stone'}; }, {deep:9});
    X.put(0, 2, 0, 'bedrock'); SET.far(X, [[-46,-6,-50,9],[52,4,-58,11],[10,-14,-78,14],[-20,-10,70,11]]);
    X.cr = [[15,-11,15],[-14,-12,19],[-19,7,13],[1,-20,24],[24,12,17],[-11,24,21]].map(([x,z,h]) => SET.tower(X, x, z, h));
    SET.strew(X, [['breathbloom',9],['chorus_litter',10],['domain_coral',6]], 27, {clear:(x,z) => Math.hypot(x,z) < 16});
    X.D = X.mob('cluster-dragon', {s:1.1}); X.D.still = true; X.P = X.player(); X.sw = X.P.hold('sword', .05); X.heal = X.beam('#ff9af0', .16); X.heal2 = X.beam('#ffffff', .06);
    X.glow = X.lamp(V3(), '#3a96ff', 0, 20); X.chest = X.lamp(V3(), '#aef6ff', 0, 12); X.sh = X.shaft(V3(0,8,0), V3(0,0,8), 2.6, '#5fe8f0', 0);
  },
  upd(t, X){
    const D = X.D, P = X.P, C = V3(6,0,14), dir = V3(.524,0,.852), side = V3(.852,0,-.524), RO = C.clone().addScaledVector(side, 5), RO2 = RO.clone().addScaledVector(side, 2.6);
    X.F = [[0,30,30,62],[1.9,10.5,12,23],[2.9,2.6,4.6,13.4],[3.6,0,5.4,2],[4.4,-3,9,-8],[5.1,-7.4,11,-16.4],[5.9,-4.4,15,-29],[6.8,8,17,-31],[7.6,20,15,-19],[8.4,25,13,-6]];
    const H = [[7.6,-6,14.6,0],[10.4,-28,16.2,-1.5]], W = [[10.4,-10,6,-12],[12.3,-10.6,7.4,-13],[12.45,-10,6.8,-12],[13.02,-2.4,1.9,.3],[13.6,6,-.4,14],[14.2,14,2,27],[15,21,11,41],[15.8,24,19,58]], L = [[15.2,-8,15,-27],[15.8,-5,12.5,-19],[16.5,-1.5,7.5,-8.5],[17.1,0,2.5,-1.4],[17.35,0,2,-.6],[27.8,0,2,-.6],[28.5,0,3.4,.6],[29.3,1.2,3.8,9],[30.2,2.6,3.6,24],[31,4,7,42]];
    if (t < 7.6) DR.fly(D, X.F, t, {s:1.1, bank:2.2}); else if (t < 10.4) DR.fly(D, H, t, {s:1.1, roll:-.12}); else if (t < 15.3) DR.fly(D, W, t, {s:1.1, pitch:.55, face:[[10.4,.55],[12.6,.55],[13,null]], bank:.6}); else DR.fly(D, L, t, {s:1.1, pitch:t > 27 ? .3 : .5, bank:.8, face:[[15.2,null],[16.4,null],[17.2,.12],[28.4,.12],[29,null]]});
    D.seq2([[0,'soar'],[2.2,'glide'],[3.1,'fly',1.3],[4.5,'bank_left'],[5.4,'fly',1.3],[6.2,'bank_right'],[7.6,'crystal_heal'],[10.4,'hover'],[11,'charge_windup'],[12.4,'charge'],[14.3,'fly',1.3],[16.3,'land'],[18.9,'breath',.9],[22.9,'perch_look'],[23.7,'perch_roar'],[26.7,'perch_look'],[27.5,'takeoff'],[29.5,'fly',1.2]], t, t > 7.4 && t < 7.8 || t > 10.3 && t < 10.7 || t > 15.2 && t < 15.5 ? .01 : .35);
    // the player
    const step = [[0,4,0,21],[1.7,3.2,0,16.4],[2.1,3.1,0,15.8]], b = P.parts; P.hurt(0);
    if (t < 7.6) DR.go(P, X, step, t); else if (DR.roll(P, t, 13.3, C, RO, .62)); else if (DR.thrown(P, t, 13.92, RO, RO2, -.98, {h:1.1, air:.55, lie:.45, up:.8})); else if (t < 15.3) DR.go(P, X, [[7.6,4,0,17],[10.4,7,0,16],[11.4,6,0,14],[13.32,6,0,14],[13.33,RO2.x,0,RO2.z],[15.8,RO2.x,0,RO2.z]], t, {face:t < 13.7 ? D.c : V3(20,0,40)});
    else DR.go(P, X, [[15.8,4.6,0,14.4],[18.6,3.2,0,12.6],[20.35,3.2,0,12.6],[21.9,12,0,10.4],[23.4,15,0,8.5],[26.8,15,0,8.5],[26.81,2.4,0,13.4],[31,2.4,0,13.4]], t, {face:D.c});
    X.hd = D.ready ? D.wpos('head') : D.c; X.pc = P.on.clone().add(V3(0,1.25,0));
    if (!(t > 13.32 && t < 14.02)){ P.look(t < 1.5 ? V3(3,2.4,6) : t > 21 && t < 23 ? X.hd : D.c, 1); if (t > 1.7 && t < 4.4 || t > 11 && t < 13.3 || t > 17.2 && t < 20.3 || t > 28.4) DR.brace(P, (t > 28.4 ? seg(t,28.4,28.9) : .7)); if (t > 28.6) DR.sneak(P, seg(t,28.6,29.1)); }
    // where it looks: the player, then into the lens
    const cam = V3(-1.6,5.6,16); X.roarAt = V3(5.8,4.5,12.2); const wander = V3(Math.sin(t*1.1)*14, 6, 16);
    const st = seg(t,23.9,24.5)*(1-seg(t,26.1,26.8)); if (st > 0){ DR.up(D,'neck_1',-.38*st); DR.up(D,'neck_2',-.22*st); }
    DR.look(D, X, t < 10.4 ? X.pc : t < 15.3 ? X.pc : t < 18.4 ? wander : t < 18.9 ? X.pc : t < 22.6 ? X.aim || X.pc : t < 23.6 || t > 27 ? X.pc : cam, t < 1.5 ? 0 : t < 4 ? .5 : t < 7.6 ? .12 : t < 10.4 ? .25 : t < 12.4 ? .9 : t < 14 ? .3 : t < 17.4 ? 0 : t < 27.6 ? (t > 24.2 && t < 26.4 ? 1 : .92) : t < 28.6 ? .8 : .6, t > 22.9 && t < 24.4 ? 3.2 : 5);
    if (t > 24.4 && t < 26.2){ DR.up(D, 'head', Math.sin(t*38)*.02, Math.sin(t*31)*.03); DR.up(D, 'jaw', -.25); }
    X.hd = D.ready ? D.wpos('head') : D.c; const jw = D.ready ? D.bone('jaw').localToWorld(V3(0,-1,-12)) : D.c; X.ch = D.ready ? D.wpos('chest').add(V3(0,0,1.6*1.1).applyQuaternion(D.g.quaternion)) : D.c;
    // the crystal's beam
    const c = X.cr[1].heart, k = seg(t,7.7,8.1)*(1-seg(t,10,10.35)); X.heal.visible = X.heal2.visible = false; if (k > .02){ X.heal.set(c, X.ch, k*(.5+.15*Math.sin(t*22))); X.heal2.set(c, X.ch, k*.85); X.pour('heal', 40, n => X.emit('end_rod', c.clone().lerp(X.ch, Math.random()), {n, r:.35, v:[0,.4,0], sp:.5, life:.6, size:.34, col:'#ffb8f4'})); X.pour('mend', 18, n => X.emit('end_rod', X.ch, {n, r:1.8, v:[0,.6,0], sp:.6, life:.7, size:.3, col:'#ffd0fa'})); }
    // its heart brightens; motes are drawn in
    const hv = t > 11 && t < 14 ? seg(t,11.1,12.4)*(1-seg(t,13.6,14)) : 0; X.chest.position.copy(X.ch).addScaledVector(fwd(D), 1.2); X.chest.intensity = hv*1.4 + (t > 18.9 && t < 20.4 ? seg(t,19,20.2)*1.4 : 0) + k*.6; X.chest.color.set(k > .02 ? '#ff9af0' : '#aef6ff');
    if (D.ready && !X.core){ X.core = new TH.Mesh(new TH.BoxGeometry(19,13.6,.5), new TH.MeshBasicMaterial({color:new TH.Color(1.3,2.7,2.9), transparent:true, opacity:0, blending:TH.AdditiveBlending, depthWrite:false})); X.core.position.set(0,-2.75,-20.7); D.bone('chest').add(X.core); }
    const cg = Math.max(hv, t > 18.9 && t < 22.6 ? seg(t,19,20.2)*(1-seg(t,22.2,22.6))*.8 : 0); if (X.core){ X.core.visible = cg > .01; X.core.material.opacity = cg*(.85+.15*Math.sin(t*23)); }
    if (hv > .05 && t < 12.5) X.pour('draw', 46, n => { for (let i=0;i<n;i++){ const o = V3(Math.random()-.5, Math.random()-.5, Math.random()-.5).normalize().multiplyScalar(2.6); X.emit('end_rod', X.ch.clone().add(o), {n:1, r:0, v:o.clone().multiplyScalar(-2.4).toArray(), sp:0, drag:.4, life:.9, size:.22, col:'#aef6ff'}); } });
    if (t > 13 && t < 14.4) X.pour('wake', 46, n => X.emit('poof', V3(D.pt.x, .4, D.pt.z), {n, flat:true, r:2.4, v:[0,1.2,0], sp:5, size:1.1, life:1, col:'#cfcaa6', add:false, op:.5, grow:.8}));
    // breath: it draws in, the ground lights where it will fall, then it pours and follows him
    const br = t > 20.3 && t < 22.5, aim = X.aim = V3(DR.num([[18.9,2.6],[20.4,2.8],[22.4,8.5]], t), .3, DR.num([[18.9,10.4],[20.4,10.8],[22.4,10.2]], t)), pre = seg(t,19.1,20.3)*(1-seg(t,22.4,22.9)); X.glow.position.copy(aim).y = 3; X.glow.intensity = pre*(br ? 1.1 + Math.sin(t*31)*.2 : .5);
    X.sh.visible = pre > .02; if (pre > .02) X.sh.set(jw, aim.clone().add(V3(0,-.4,0)), br ? (t < 21.35 ? 1.1 : 1.7) : pre*.12);
    if (t > 19 && t < 20.2) X.pour('sip', 34, n => { for (let i=0;i<n;i++){ const o = V3(Math.random()-.5, Math.random()-.3, Math.random()-.5).normalize().multiplyScalar(2.4); X.emit('dragon_breath', jw.clone().add(o), {n:1, r:0, v:o.multiplyScalar(-2).toArray(), sp:0, drag:.3, life:.7, size:.3, col:'#7ff4ff', op:.7}); } });
    if (br){ const d = aim.clone().sub(jw); X.breath('b', jw, d.normalize(), {rate:70, speed:19, wide:1.7, size:.75, life:.8, drag:.25, col:'#45d2dc'}); X.pour('pool', 26, n => X.emit('dragon_breath', aim, {n, flat:true, r:2, v:[0,.5,0], sp:3, life:1.5, size:.8, col:'#3fb8c8', op:.4, grow:.8})); X.shake(.22); } else if (t >= 22.5 && t < 26) X.pour('pool', 10, n => X.emit('dragon_breath', V3(8,.3,12), {n, flat:true, r:4, v:[0,.4,0], sp:.6, life:1.6, size:.7, col:'#3fb8c8', op:.35}));
    if (t > 24.5 && t < 26) X.pour('roar', 26, n => X.emit('dragon_breath', jw, {n, r:.4, v:cam.clone().sub(jw).normalize().multiplyScalar(9).toArray(), sp:2.2, life:.9, size:.32, col:'#6fe0ea', op:.45}));
    if (t > 27.9 && t < 29.6) X.pour('lift', 40, n => X.emit('poof', V3(D.pt.x, 1.5, D.pt.z+2), {n, flat:true, r:2.5, v:[0,.8,0], sp:9, size:1.1, life:1, col:'#cfcaa6', add:false, op:.45, grow:.8}));
  },
  shots:DR.shots([
    [0, {on:X => X.pc, a:[168,1,6.4], b:[196,-3,3.6], fov:50, follow:20, hand:2}],
    [2.45, {at:X => V3(4.4,.75,18.6), on:X => X.D.c.clone().lerp(X.pc, seg(X.t,3.5,4.4)*.2), fov:74, fov2:62, follow:9, dy:-1, hand:3, focus:X => X.D.c}],
    [4.35, {at:(X,t) => DR.pth(X.F, t-.82).add(V3(0,8.6,0)), on:X => X.D.c, fov:66, roll:-10, roll2:12, follow:14, hand:3}],
    [7.6, {at:(X,t,u) => X.cr[1].heart.clone().add(V3(-2.2+u*.8,.1,-3.6)), on:X => X.D.c.clone().lerp(X.cr[1].heart, .2).add(V3(-1.5,0,0)), fov:58, focus:(X,t) => X.cr[1].heart.clone().lerp(X.D.c, seg(t,8.1,8.7)), dof:1.6}],
    [10.4, {on:X => X.ch.clone().lerp(X.hd,.45), a:[2,-20,11], b:[16,-13,6.4], fov:48, follow:12, hand:2}],
    [12.8, {at:(X,t) => V3(6,0,14).add(V3(.524,0,.852).multiplyScalar(4.4)).add(V3(-.852*1.5,1.15,.524*1.5)), on:X => X.D.c.clone().lerp(X.pc,.38), fov:42, fov2:78, follow:16, hand:3, focus:X => X.D.c, dof:.5}],
    [14.05, {at:(X,t,u) => V3(9.8,.7,5.4).add(V3(0,u*.5,0)), on:X => X.pc.clone().lerp(X.D.c,.16).add(V3(0,.8,0)), fov:56, follow:12, hand:2.4, dof:.35, focus:X => X.pc}],
    [15.3, {at:(X,t,u) => V3(3.8-u*1.2,3+u*.2,10), on:X => X.D.c.clone().add(V3(0,-1+seg(X.t,17.3,18.2)*1.6,1)), fov:70, fov2:58, follow:10, hand:2.4}],
    [18.6, {at:(X,t,u) => V3(8.6+u*.8,1.5,15.4), on:X => X.hd.clone().lerp(X.pc,.45), fov:56, follow:7, hand:2, dof:.4, focus:X => X.hd}],
    [21.35, {on:X => X.hd, a:[74,-13,6.6], b:[58,-16,6], fov:56, follow:9, hand:2, dy:-.5}],
    [22.9, {at:(X,t,u) => X.roarAt.clone().add(V3(0,0,-u*.9)), on:X => X.hd, fov:54, fov2:42, follow:7, hand:2, dy:-.2}],
    [26.8, {at:(X,t,u) => V3(.8,.9,16.6), on:X => X.D.c.clone().lerp(X.pc,.3), fov:62, fov2:70, follow:8, hand:2, dof:.3}]]),
  caps:[[4.5,'Every Eyrie has its dragon.'],[7.8,'While a crystal stands, it mends.'],[10.8,'Its heart brightens before a charge.'],[12.7,'Get off the line.'],[14.8,''],[18.9,'From its perch it breathes. Step out of the light.'],[23.2,''],[24.3,'Its death opens the sky.'],[28.4,'']],
  cues:[[.9,X => X.snd('cluster_dragon/growl',.55,.85)],[2.7,X => { X.snd('cluster_dragon/flap'); X.shake(1.3); DR.dust(X, V3(3,.2,15), 34, 9, .8); }],[3.7,X => X.snd('cluster_dragon/flap',.8)],[5,X => X.snd('cluster_dragon/flap',.8)],[6.4,X => X.snd('cluster_dragon/flap',.7)],[8.2,X => X.snd('cluster_dragon/growl',.6)],[10.5,X => X.snd('cluster_dragon/flap',.8)],[11.1,X => X.snd('cluster_dragon/growl')],
    [12.5,X => X.snd('cluster_dragon/flap')],[13.5,X => { X.snd('cluster_dragon/flap',1,.85); X.shake(2.2); DR.dust(X, V3(6,.2,14), 44, 9, 1.2); X.bits('end_stone', V3(5,.3,13), 16, {sp:8, up:5}); }],[14.6,X => X.snd('cluster_dragon/flap',.7)],
    [16.4,X => X.snd('cluster_dragon/flap')],[16.95,X => { X.snd('cluster_dragon/flap',1,.9); DR.dust(X, V3(0,2.2,1), 26, 10, 1); }],[17.35,X => { X.snd('cluster_dragon/growl',.9,.8); X.shake(2.6); DR.dust(X, V3(0,2.2,1), 60, 11, 1.4); X.bits('scorched_end_stone', V3(1.5,2.3,2.6), 18, {sp:7, up:6}); X.bits('end_stone', V3(-1.5,2.3,2.6), 14, {sp:7, up:6}); X.D.jolt(1); }],
    [20.3,X => { X.snd('cluster_dragon/shoot'); X.shake(1); }],[24.45,X => { X.snd('cluster_dragon/roar'); X.shake(1.5); }],...[24.8,25.1,25.4,25.7].map(a => [a, X => X.shake(1.2)]),[27.9,X => { X.snd('cluster_dragon/flap',1,.9); X.shake(1.2); }],[28.6,X => { X.snd('cluster_dragon/flap',1,.9); X.shake(1); }],[29.4,X => { X.snd('cluster_dragon/flap',1,.85); X.shake(1.4); }]]});

// ---------- Wild Dragon: smaller, on a nest of its own; lives there, smells you out, tells you, then spits ----------
const B0 = V3(2.4,.3,12.6);
trailer('wild-dragon', {...AIR, title:'Ragwing', dur:26, biome:'end_wastes', haze:'#3f8a94', hazeK:.8, top:'#0c3038', still:13.4, fog:[40,165], amb:.34, key:.5, rim:.9, rimCol:'#9fe8ff', fill:.24, slow:[[15,15.35,.4],[20.72,21.05,.35]],
  set(X){
    // a bowl trodden into a rise, walled with pith and litter, a kill's ribs still standing on one side
    X.land(24, (x,z,d,n) => { const v = SET.vein(x, z, 5, 5), open = z > -1 && Math.abs(x) < z*1.2+4; let h = d < 4.7 ? 1 : d < 6.6 ? (open ? 1 : 2 + (n > .55 ? 1 : 0)) : d < 9 ? 1 : Math.max(0,(v-.48)*5)*cl((d-10)/5); if (z > 7 && x > -7 && x < 15) h = 0; if (d > 21) h -= 1;
      return {h, b:d < 4.7 ? (n > .72 ? 'chorus_litter_block' : 'crusted_end_stone') : d < 6.6 && !open ? (n > .62 ? 'end_cobblestone' : 'chorus_pith') : v < .1 && z < 6 ? 'ashen_moss' : v > .86 ? 'worn_end_stone' : 'end_stone'}; }, {deep:9});
    for (const [a, h] of [[-2.62,5],[-2.12,6],[-1.02,6],[-.52,5]]) { let q; for (let y=1;y<=h;y++){ const r = 7.2 - Math.pow(y/h, 2.2)*3, x = Math.round(Math.cos(a)*r), z = Math.round(Math.sin(a)*r); if (q && q[0] !== x) X.put(x, y, q[1], 'bone_block'); if (q && q[1] !== z) X.put(x, y, z, 'bone_block'); X.put(x, y+1, z, 'bone_block'); q = [x, z]; } }
    X.put(3, 2, -2, 'scale_pile'); X.put(-7, 1, 9, 'bone_block'); X.put(-6, 1, 9, 'bone_block'); [[-6,1,13],[-5,1,13],[-6,1,14],[-6,2,13],[-7,1,13]].forEach(p => X.put(...p, 'end_stone'));
    SET.far(X, [[-40,-4,-44,8],[44,8,-46,8],[8,-10,-74,13],[-62,10,-70,10],[60,-14,8,12],[36,-6,60,10],[34,2,-66,9],[66,6,-52,10],[24,6,-46,5]]);
    SET.strew(X, [['chorus_litter',9],['spore_puff',6]], 20, {clear:(x,z) => Math.hypot(x,z) < 9 || z > 7 && x > -1 && x < 12}); SET.chorus(X, -13, 3, 1); SET.chorus(X, 12, -9, 1.1);
    X.D = X.mob('wild-dragon', {s:.85}); X.D.still = true; X.P = X.player(); X.sw = X.P.hold('sword', .05); X.ball = X.orb('#c9fdff', .5); X.glow = X.lamp(V3(), '#3a96ff', 0, 16);
  },
  upd(t, X){
    const D = X.D, P = X.P, B = B0, RO = V3(6,0,13), RO2 = V3(9.8,0,12.8);
    const A = [[0,56,20,-66],[1.7,37,21,-50],[3.4,18,20,-37],[4,12,19.5,-32]], L = [[3.4,-26,12,-5],[4.5,-9,6.4,-2],[5.2,-1.6,1.9,-.4],[5.5,0,1,0],[9.59,0,1,0],[9.6,0,1,1.7],[16.9,0,1,1.7],[17.8,-.6,3.6,-1.4],[18.7,-1.4,4.2,-2.4],[22,-1.4,4.2,-2.4],[23.1,-4,7,-7],[24.1,2,3.4,1.4],[24.9,9.4,2.4,13],[25.8,17,6,27],[26.8,24,11,42]], cut = t < 3.4 || t > 9.6;
    if (t < 3.4) DR.fly(D, A, t, {s:.85, bank:1.6, roll:.1*Math.sin(t*1.4)}); else DR.fly(D, L, t, {s:.85, pitch:t < 6 ? .5 : .7, face:[[3.4,null],[4.7,null],[5.5,1.45],[9.59,1.45],[9.6,.2],[22.2,.24],[23,null]]});
    D.seq2([[0,'fly',1.1],[2.2,'glide'],[4.4,'land'],[6.7,'perch_scratch',1.4,2],[8.7,'perch_shake',1.5,2],[9.6,'perch_sniff',1.2,1],[11.1,'perch_idle'],[14.1,'perch_roar'],[16.7,'takeoff'],[18.7,'hover'],[19.6,'spit'],[20.5,'hover'],[22,'fly',1.2],[23.9,'glide'],[25.4,'fly',1.2]], t, t > 9.5 && t < 9.7 || t > 3.3 && t < 3.6 ? .01 : .35);
    // the player: creeps up, is found, is roared back, runs, is blown over
    if (DR.thrown(P, t, 20.74, RO, RO2, -1.45, {h:1.9, air:.75, lie:.7, up:.9})); else DR.go(P, X, [[0,2.6,0,17],[9.6,2.6,0,13.6],[11.6,1.7,0,9.4],[14.85,1.7,0,9.4],[15.4,2.1,0,11.2],[16.3,2.3,0,12.4],[20.1,2.3,0,12.4],[20.74,RO.x,0,RO.z],[20.75,RO2.x,0,RO2.z],[26.6,RO2.x,0,RO2.z]], t, {face:D.c, back:t > 14.6 && t < 16.5});
    X.hd = D.ready ? D.wpos('head') : D.c; X.pc = P.on.clone().add(V3(0,1.25,0)); const out = t > 20.74 && t < 23.1;
    if (!out){ P.look(t > 20.1 && t < 20.74 ? B : X.hd, 1); const sn = t < 13.6 ? 1-seg(t,12.9,13.6) : t > 23.4 ? seg(t,23.5,23.9)*(1-seg(t,25,25.6)) : 0; DR.sneak(P, sn); if (t > 13.8 && t < 20.1 || t > 23.7) DR.brace(P, t > 14.6 && t < 16.4 ? 1.15 : .7); if (t > 14.7 && t < 16.3) P.parts.left_arm.rotation.x = -1.7; }
    // its head: about its nest, then the smell of someone, then nose to nose
    const near = X.pc.clone().add(V3(0,.3,0)); if (t > 11.6 && t < 16.6){ const st = seg(t,11.8,13.6)*(1-seg(t,16.1,16.6)); DR.up(D,'neck_1',-.95*st); DR.up(D,'neck_2',-.5*st); DR.up(D,'neck_4',.12*st); }
    DR.look(D, X, t < 9.6 ? D.c.clone().add(V3(10,1,6)) : t < 20 ? near : t < 21.2 ? B : X.pc, t < 9.6 ? 0 : t < 11.1 ? 0 : t < 16.6 ? 1 : t < 20 ? .9 : t < 24.6 ? .7 : 0, t < 12.6 ? 2.6 : 6);
    if (t > 12.6 && t < 14){ DR.up(D, 'jaw', -.06-.05*Math.sin(t*9)); DR.up(D, 'head', Math.sin(t*9)*.025); } if (t > 14.9 && t < 16.3){ DR.up(D, 'head', Math.sin(t*41)*.022, Math.sin(t*33)*.03); DR.up(D, 'jaw', -.15); }
    X.hd = D.ready ? D.wpos('head') : D.c; const jw = X.jw = D.ready ? D.bone('jaw').localToWorld(V3(0,-1,-12)) : D.c;
    if (t > 12.4 && t < 14.2) X.pour('sniff', 5, n => X.emit('poof', jw, {n, r:.2, v:fwd(D).multiplyScalar(1.6).toArray(), sp:.4, life:.8, size:.22, col:'#dfe8e0', add:false, op:.35}));
    if (t > 14.95 && t < 16.2){ const w = X.pc.clone().sub(jw).normalize(); X.pour('roar', 34, n => X.emit('poof', jw, {n, r:.4, v:w.clone().multiplyScalar(13).toArray(), sp:2.6, life:.6, size:.42, col:'#dfe8e0', add:false, op:.3, grow:1.5})); X.pour('sand', 40, n => X.emit('poof', V3(1.8,.2,8.6), {n, flat:true, r:1.6, v:[.6,1,6], sp:2, life:.8, size:.6, col:'#d8d2a6', add:false, op:.5})); }
    if (t > 17.1 && t < 19) X.pour('lift', 46, n => X.emit('poof', V3(0,1.3,0), {n, flat:true, r:2, v:[0,.8,0], sp:9, size:1, life:1, col:'#cfcaa6', add:false, op:.5, grow:.8}));
    // the ball of breath, and what it leaves
    const u = (t-20.06)/.68, ch = t > 19.2 && t < 20.06 ? seg(t,19.2,20) : 0; X.ball.visible = u > 0 && u < 1 || ch > .1; X.ball.scale.setScalar(ch > .1 ? ch*.6 : 1); if (ch) X.ball.position.copy(jw); if (u > 0 && u < 1){ X.from = X.from || jw.clone(); X.ball.position.copy(arc(X.from, B, u, .5)); X.pour('trail', 90, n => X.emit('dragon_breath', X.ball.position, {n, r:.4, v:[0,.2,0], sp:.8, life:.6, size:.6, col:'#5fe0ea', op:.6})); } else if (u < 0) X.from = null;
    if (ch) X.pour('sip', 40, n => { for (let i=0;i<n;i++){ const o = V3(Math.random()-.5, Math.random()-.5, Math.random()-.5).normalize().multiplyScalar(1.2); X.emit('dragon_breath', jw.clone().add(o), {n:1, r:0, v:o.multiplyScalar(-2.2).toArray(), sp:0, drag:.3, life:.4, size:.24, col:'#7ff4ff', op:.7}); } });
    X.glow.position.copy(ch || u > 0 && u < 1 ? X.ball.position : V3(B.x,2.4,B.z)); X.glow.intensity = ch ? ch*1.2 : u > 0 && u < 1 ? 1 : u > 1 ? .7*(1-seg(t,20.9,24)) : 0;
    if (u > 1 && t < 25.5) X.pour('pool', 26, n => X.emit('dragon_breath', B, {n, flat:true, r:2.6, v:[0,.4,0], sp:.7, life:1.6, size:.8, col:'#3fb8c8', op:.42}));
    if (t > 23.9 && t < 25.6) X.pour('wake', 40, n => X.emit('poof', V3(D.pt.x,.3,D.pt.z), {n, flat:true, r:2, v:[0,1,0], sp:5, size:.9, life:1, col:'#cfcaa6', add:false, op:.45, grow:.8}));
  },
  shots:DR.shots([
    [0, {at:(X,t,u) => { const f = fwd(X.D); f.y = 0; f.normalize(); return X.D.c.clone().addScaledVector(f, 7.4-u*1.6).add(V3(-f.z,0,f.x).multiplyScalar(-3.6-u*.8)).add(V3(0,-.6+u*4.2,0)); }, on:X => X.D.c.clone().lerp(X.hd,.55), fov:62, fov2:54, follow:30, hand:3}],
    [3.4, {at:(X,t,u) => V3(3.2-u*.8,1.5,9.4), on:X => X.D.c.clone().add(V3(1.4,-.6+seg(X.t,5.4,6)*1,0)), fov:62, fov2:52, follow:9, hand:2.2}],
    [6.7, {on:X => X.D.c.clone().lerp(X.hd,.6), a:[62,-12,8.4], b:[36,-6,7], fov:42, follow:5, dof:1.3}],
    [9.6, {at:(X,t,u) => V3(.6-u*.5,1.5,16.6-u*3.6), on:X => X.hd.clone().lerp(X.pc,.45), fov:46, follow:6, hand:2, focus:(X,t) => X.pc.clone().lerp(X.hd, seg(t,10.7,11.4))}],
    [12.2, {at:(X,t,u) => V3(3,1.9-u*.1,9.6-u*1), on:X => X.hd.clone().lerp(X.jw || X.hd,.5), fov:58, fov2:52, dof:.45, follow:8, hand:2.4}],
    [14.05, {at:(X,t,u) => V3(8.4-u*.4,1.1,9.8+u*1.2), on:X => X.hd.clone().lerp(X.pc,.5), fov:58, fov2:60, follow:8, hand:2, dof:.5}],
    [16.7, {at:(X,t,u) => V3(-.6,.7,15.4), on:X => X.D.c.clone().lerp(X.pc,.25), fov:58, fov2:62, follow:8, hand:2.6, dof:.5}],
    [18.85, {on:X => X.hd, a:[52,-10,5.6], b:[40,-14,4.2], fov:48, follow:14, hand:2}],
    [20.06, {at:(X,t,u) => V3(8+u*2.6,1.1,17.8-u*.4), on:X => X.pc.clone().lerp(B0,.35).add(V3(0,.9,0)), fov:62, fov2:54, follow:7, hand:2, dof:.5}],
    [22.2, {at:(X,t,u) => V3(9.2,.7,16.4), on:X => X.D.c.clone().lerp(X.pc, .42*(1-seg(X.t,23.3,24.1))), fov:60, fov2:74, follow:9, hand:2.6, dof:.4}]]),
  caps:[[3.4,'It hatched outside the Eyries and answers to none.'],[6.9,'It keeps a nest of its own.'],[10.4,''],[12.3,'Come too close and it tells you.'],[16.6,''],[19,'Then it spits.'],[22.4,'']],
  cues:[[.3,X => X.snd('cluster_dragon/flap',.7,1.15)],[1.5,X => X.snd('cluster_dragon/growl',.7,1.15)],[4.5,X => X.snd('cluster_dragon/flap',1,1.1)],[5.05,X => { X.snd('cluster_dragon/flap',1,1.1); DR.dust(X, V3(0,1.2,0), 26, 9, .9); }],[5.5,X => { X.snd('cluster_dragon/growl',.8,1.1); X.shake(2); DR.dust(X, V3(0,1.2,0), 54, 9, 1.2); X.bits('chorus_pith', V3(1.6,1.3,1.6), 12, {sp:7, up:5}); X.bits('end_stone', V3(-1,1.3,2), 14, {sp:7, up:5}); X.D.jolt(1); }],
    ...[7.2,7.7,8.2].map(a => [a, X => X.bits('crusted_end_stone', V3(.6,1.3,1.4), 5, {sp:3})]),[11.2,X => X.snd('cluster_dragon/growl',.5,1.3)],[13,X => X.snd('cluster_dragon/growl',.7,1.2)],
    [14.95,X => { X.snd('cluster_dragon/roar',1,1.12); X.shake(1.6); X.P.sore = 1; }],...[15.3,15.6,15.9].map(a => [a, X => X.shake(1.2)]),[17.2,X => { X.snd('cluster_dragon/flap',1,1.1); X.shake(1.4); DR.dust(X, V3(0,1.2,0), 40, 10, 1.1); }],[17.9,X => X.snd('cluster_dragon/flap',1,1.1)],[18.7,X => X.snd('cluster_dragon/flap',.8,1.1)],
    [20.06,X => { X.snd('cluster_dragon/shoot',1,1.1); X.shake(.7); }],[20.74,X => { X.shake(2.2); X.flash(V3(2.4,1.6,12.6),'#6fc8ff',1.6,.4); X.emit('dragon_breath', V3(2.4,.6,12.6), {n:46, r:.5, sp:7, v:[0,2.4,0], life:.9, size:.9, col:'#6fe0ea', op:.6}); DR.dust(X, V3(2.4,.2,12.6), 40, 8, 1); X.bits('end_stone', V3(2.4,.3,12.6), 18, {sp:8, up:6}); }],
    [22.2,X => X.snd('cluster_dragon/flap',.7,1.1)],[23.5,X => X.snd('cluster_dragon/growl',1,1.15)],[24.5,X => { X.snd('cluster_dragon/flap',1,1.05); X.shake(1.5); }],[25.9,X => X.snd('cluster_dragon/flap',.8,1.1)]]});

// ---------- Sky Dragon: a ride on its back, up over the rim, a long look at you, a scale; and what an arrow brings ----------
trailer('sky-dragon', {...AIR, title:'Veilwing', dur:26.6, biome:'high_roost', haze:'#4aa6b8', hazeK:.85, top:'#0e3a4a', still:12, fog:[45,175], amb:.33, key:.5, rim:.95, rimCol:'#aef0ff', fill:.16, slow:[[4.75,5.1,.45],[22.12,22.45,.35]],
  set(X){
    // the Elder Perch: a waist of obsidian under a wide flat crown, on its crag
    X.land(12, (x,z,d,n) => ({h: d < 5 ? 0 : (n-.5)*3, b: n > .8 ? 'cobbled_void_slate' : 'end_stone'}), {deep:16, core:'obsidian'});
    for (let k=1;k<=9;k++) for (let a=-10;a<=10;a++) for (let b=-10;b<=10;b++){ const d = Math.hypot(a,b) + (hn(a>>1,b>>1,4)-.5)*(k < 7 ? .7 : 1.3), R = k < 7 ? 5.2-k*.3 : [5.6,7.6,8.8][k-7]; if (d < R) X.put(a, k, b, k === 9 ? (Math.hypot(a+1,b+1) < 4.6 ? (hn(a,b,6) > .5 ? 'crusted_end_stone' : 'worn_end_stone') : 'end_stone') : k === 8 ? 'end_stone' : k === 7 ? 'void_slate' : (hn(a,k,b+3) > .75 ? 'crying_obsidian' : 'obsidian')); }
    for (const [x,z,h] of [[-7,-3,2],[-6,-4,1],[7,-4,2],[6,-5,1],[-7,4,1],[7,3,1]]) if (X.has(x,9,z)) for (let k=1;k<=h;k++) X.put(x, 9+k, z, 'stormglass'); X.put(-5,10,2,'scale_pile'); X.put(5,10,-3,'scale_pile'); for (const [x,z] of [[-6,1],[4,-6],[5,-6],[-7,0]]) if (X.has(x,9,z)) X.put(x, 10, z, 'end_stone');
    SET.far(X, [[-34,2,-40,9],[40,-8,-38,10],[-14,12,-66,8],[34,14,-68,9],[4,-22,-46,12],[-56,-10,6,9],[-46,8,46,9],[16,-6,64,12],[52,2,30,9],[-50,6,-8,6],[-64,14,30,8]]);
    X.D = X.mob('sky-dragon', {s:.95}); X.E = X.mob('sky-dragon', {s:.95}); X.D.still = X.E.still = true; X.P = X.player('#aa4424');
    const bx = window.WK.bx, bow = new TH.Group(), wd = '#6b4a2c'; bx(bow,0,0,0,.06,.34,.09,wd); for (const s of [1,-1]){ bx(bow,0,s*.24,-.05,.06,.2,.09,wd); bx(bow,0,s*.38,-.12,.06,.16,.09,wd); bx(bow,0,s*.48,-.2,.06,.12,.09,wd); } bx(bow,0,0,-.2,.02,.94,.02,'#d8d8d8'); bow.position.set(0,-.66,.06); bow.rotation.x = Math.PI/2; X.P.parts.left_arm.add(bow); X.bow = bow;
    X.arrow = new TH.Group(); bx(X.arrow,0,0,0,.07,.07,1,'#8a6a44'); bx(X.arrow,0,0,.54,.12,.12,.12,'#cfd6d8'); bx(X.arrow,0,0,-.42,.2,.03,.22,'#f2f2f2'); bx(X.arrow,0,0,-.42,.03,.2,.22,'#f2f2f2'); X.s.add(X.arrow);
    X.scale = window.WK.itemModel('dragon-scale', .075); X.s.add(X.scale); X.glow = X.lamp(V3(0,11,-6), '#7fe8ff', .5, 14);
  },
  upd(t, X){
    const D = X.D, E = X.E, P = X.P, S = .95, Y = 9;
    const A = [[0,-74,25,34],[1.2,-54,27.5,19],[2.4,-35,25,3],[3.4,-19,21,-10]], B = [[3.4,0,-30,-19],[4.3,0,-9,-13],[4.85,0,4,-11.6],[5.5,0,12.5,-12],[6.4,-3,24,-16]], C = [[6.4,-22,22,-30],[7.3,-7,14.5,-13],[8.1,-.6,9.9,-3.6],[8.4,0,Y,-3],[13.3,0,Y,-3],[14.3,-.4,11.5,-4.4],[15.2,-3,17,-12],[16.6,-16,24,-34]], G = [[17.6,-24,15.5,-24],[19.1,-6,15.5,-16],[20.1,5,18,-17],[21,13,24,-24]], H = [[20.4,8,38,-46],[21.6,6.4,17.5,-16],[22.2,3.6,8.7,0],[22.7,.6,9.4,11],[23.5,-6,14,23],[24.3,-1,16,33],[25.4,2.6,12.6,19],[26.6,1.4,10.4,1]];
    const TR = t < 3.4 ? A : t < 6.4 ? B : t < 17.6 ? C : t < 20.4 ? G : H;
    DR.fly(D, TR, t, {s:S, bank:t < 3.4 ? 1.8 : 1.4, pitch:t < 3.4 ? .5 : t < 6.4 ? .9 : t < 17.6 ? .5 : .95, roll:t < 3.4 ? .22*Math.sin(t*1.7) : 0, face:t >= 3.4 && t < 6.4 ? [[3.4,0]] : t >= 6.4 && t < 17.6 ? [[6.4,null],[7.4,null],[8.3,.15],[13.6,.15],[14.5,null]] : undefined});
    D.seq2([[0,'fly',1.1],[2,'soar'],[3.4,'fly',1.3],[4.8,'glide'],[5.4,'fly',1.3],[7.35,'land'],[9.8,'perch_sail',1.3,.8],[11.6,'perch_preen',1.5,1.6],[13.2,'takeoff'],[15.3,'fly',1.2],[17.6,'glide'],[19.24,'hurt'],[19.8,'glide'],[20.4,'charge'],[22.7,'fly',1.3],[24.8,'glide']], t, [3.4,6.4,17.6,20.4].some(q => Math.abs(t-q) < .1) ? .01 : .35); D.hurt(t > 19.24 && t < 19.7 ? 1 : 0);
    E.fly(t < 3.4 ? [[0,-40,23,22],[3.4,10,33,-34]] : t < 17.6 ? [[3.4,22,2,-34],[5,8,17,-34],[7,-18,26,-44],[11,-30,16,-34],[14,2,12,-46],[17.6,40,20,-50]] : [[17.6,-40,14,-50],[22,20,24,-52],[23,30,20,40],[26.6,-26,24,46]], t, {mid:4.4, bank:1.6}); E.seq2([[0,'fly'],[3.4,'fly'],[6,'soar'],[17.6,'glide'],[22,'fly'],[24,'soar']], t);
    // the player: blown back from the rim; kept still under its nose; takes the scale; looses an arrow; is thrown
    const HIT = V3(2.6,Y,2.6), DOWN = V3(-.2,Y,6.4), K = [[0,1.7,Y,-5.4],[4.8,1.7,Y,-5.4],[5.4,2,Y,-3.4],[6.2,2,Y,-3],[6.6,2.6,Y,4],[13.5,2.6,Y,4],[14.1,2.8,Y,5],[16.3,2.8,Y,5],[17.2,1.4,Y,3.2],[18,1.4,Y,3.2],[20.4,1.4,Y,3.2],[20.9,2.6,Y,2.6],[22.2,2.6,Y,2.6],[22.21,-.2,Y,6.4],[26.6,-.2,Y,6.4]];
    if (DR.thrown(P, t, 22.2, HIT, DOWN, Math.PI, {h:1.5, air:.7, lie:1, up:1})); else { DR.go(P, X, K, t, {face:t > 16.4 && t < 17.8 ? V3(1.4,0,2) : D.c, back:t < 6.3 || t > 13.4 && t < 14.4}); X.hd = D.ready ? D.wpos('head') : D.c; P.look(t > 15.6 && t < 17.9 ? X.scale.position : X.hd);
      if (t > 4.6 && t < 6.2 || t > 8 && t < 9.2 || t > 13.5 && t < 15) DR.brace(P, .9); DR.sneak(P, t > 17 && t < 17.8 ? Math.sin(seg(t,17,17.8)*Math.PI) : t > 24.6 ? seg(t,25.2,25.6) : 0); const dr = t > 18 && t < 19.5 ? seg(t,18.05,18.35)*(1-seg(t,19.2,19.5)) : 0, pu = t < 18.95 ? seg(t,18.4,18.85) : 0, el = P.parts.head.rotation.x; if (dr > 0){ P.parts.left_arm.rotation.set(lerp(0,-1.5+el,dr), .15*dr, 0); P.parts.right_arm.rotation.set(lerp(0,-1.45+el,dr), -(.4+pu*.35)*dr, 0); P.parts.body.rotation.y = .25*dr; } if (t > 16.9 && t < 17.8) P.parts.right_arm.rotation.x = -1.1; }
    X.hd = D.ready ? D.wpos('head') : D.c; X.pc = P.on.clone().add(V3(0,1.25,0)); const face = P.on.clone().add(V3(0,1.6,0)); X.bow.visible = t > 17.8;
    // its long look: the head comes down and goes round him, one side and then the other
    if (t > 9 && t < 13.4){ const st = seg(t,9,10)*(1-seg(t,12.9,13.4)), sw = Math.sin((t-9.8)*1.15); DR.up(D,'neck_1',-.62*st, .34*sw*st); DR.up(D,'neck_2',-.42*st, .3*sw*st); DR.up(D,'neck_3',.05*st, .1*sw*st); }
    DR.look(D, X, t < 6.4 ? face : t < 17 ? face : t < 19.7 ? D.c.clone().addScaledVector(fwd(D), 20) : face, t < 3.4 ? .1*(1+Math.sin(t*2)) : t < 6.4 ? .55 : t < 8.6 ? 0 : t < 13.2 ? .95 : t < 19.7 ? .15 : t < 22.1 ? .7 : t < 24.4 ? .1 : .7, 5);
    if (t > 9.8 && t < 13) { DR.up(D, 'jaw', -.04-.04*Math.sin(t*5)); DR.up(D, 'head', 0, 0); D.bone('head') && (D.bone('head').rotation.z += Math.sin((t-10)*1.4)*.22*seg(t,10,10.6)); }
    X.hd = D.ready ? D.wpos('head') : D.c; const jw = X.jw = D.ready ? D.bone('jaw').localToWorld(V3(0,0,-12)) : D.c;
    if (t > 9.6 && t < 13) X.pour('sniff', 7, n => X.emit('poof', jw, {n, r:.2, v:face.clone().sub(jw).multiplyScalar(.9).toArray(), sp:.4, life:.8, size:.22, col:'#e8f6f4', add:false, op:.35}));
    // wind of its wings
    if (t > 4.6 && t < 5.9) X.pour('gust', 70, n => X.emit('poof', V3(1.4,9.3,-6.5), {n, flat:true, r:2.4, v:[0,.9,8], sp:3, life:.8, size:.6, col:'#e2efe6', add:false, op:.42, grow:.8})); if (t > 13.6 && t < 15.2) X.pour('lift', 40, n => X.emit('poof', V3(0,9.3,-2), {n, flat:true, r:2.2, v:[0,.7,0], sp:8, size:.9, life:1, col:'#dfe9da', add:false, op:.45, grow:.8}));
    if (t < 3.4) X.pour('cl', 26, n => { for (let i=0;i<n;i++) X.emit('cloud', D.c.clone().addScaledVector(fwd(D), 16).add(V3((Math.random()-.5)*26,(Math.random()-.5)*14,(Math.random()-.5)*10)), {n:1, r:0, v:[0,0,0], sp:.2, life:1.6, size:.9, col:'#cdeff2', op:.3}); });
    if (t > 21.9 && t < 23) X.pour('rake', 60, n => X.emit('poof', V3(D.pt.x,9.3,Math.min(7,D.pt.z)), {n, flat:true, r:1.6, v:[0,1.2,3], sp:5, size:.9, life:.9, col:'#dfe9da', add:false, op:.5, grow:.7}));
    // the scale it leaves
    const u = cl((t-14.1)/2.1), z = V3(.9,Y+.55,1.7), w = 1-u; X.scale.visible = t > 14.1 && t < 17.5; X.scale.position.set(lerp(-.6,z.x,u)+Math.sin(u*15)*1.1*w, lerp(14.6,z.y,u), lerp(-3,z.z,u)+Math.cos(u*12)*.8*w); if (u >= 1) X.scale.position.y += Math.abs(Math.sin((t-16.2)*9))*.35*Math.exp(-(t-16.2)*4); if (t > 17.2) X.scale.position.lerp(X.pc, seg(t,17.2,17.5)); X.scale.rotation.set(Math.sin(u*15)*.9*w, t*(1.6+w*2), Math.cos(u*13)*.5*w);
    // the arrow
    const a = (t-18.88)/.36; X.arrow.visible = a > 0 && a < 1 || t > 18.35 && a <= 0; const from = P.on.clone().add(V3(-.1,1.5,-.6)); if (a > 0 && a < 1){ X.arrow.position.copy(from.clone().lerp(D.c, a)); X.arrow.lookAt(D.c); X.emit('crit', X.arrow.position, {n:1, r:0, v:[0,0,0], sp:.2, size:.16, life:.4}); } else if (X.arrow.visible){ X.arrow.position.copy(from); X.arrow.lookAt(D.c); }
  },
  shots:DR.shots([
    [0, {at:(X,t) => { const D = X.D, q = D.g.quaternion; return D.c.clone().add(V3(.9,2.5,-3.9).applyQuaternion(q)); }, on:X => X.hd.clone().addScaledVector(fwd(X.D), 7).add(V3(0,-1.2,0)), fov:74, fov2:80, follow:12, hand:4, dof:.4}],
    [3.4, {at:(X,t,u) => V3(-.4,9.8,-1.3+u*1.8), on:X => X.pc.clone().add(V3(-1.4,.1,-3)).lerp(X.D.c, .72*seg(X.t,4.55,5.1)), fov:58, fov2:74, follow:9, hand:2.6, dof:.4}],
    [6.4, {at:(X,t,u) => V3(-3.6+u*.6,9.75,6.8), on:X => X.D.c.clone().lerp(X.pc,.18).add(V3(0,-.6,0)), fov:66, fov2:60, follow:9, hand:2, dof:.5}],
    [9.5, {at:(X,t,u) => V3(6.9-u*.6,10.8,5.6-u*.4), on:X => X.hd.clone().lerp(X.pc,.3).add(V3(0,.5,0)), fov:62, fov2:58, follow:6, hand:1.6, focus:X => X.hd}],
    [11.5, {at:(X,t,u) => V3(5,11.2-u*.1,4.7-u*.5), on:X => X.hd.clone().lerp(X.jw || X.hd,.4), fov:50, fov2:42, follow:7, hand:1.8, dof:.6}],
    [13.15, {at:(X,t,u) => V3(.3-u*.3,9.7,8.1), on:X => X.D.c.clone().lerp(X.pc,.2), fov:64, fov2:58, follow:8, hand:2.4, dof:.5}],
    [15, {at:(X,t,u) => V3(-.6,9.5,.2).add(V3(-u*.3,.1,0)), on:X => X.scale.position.clone().add(V3(0,seg(X.t,16.7,17.3)*.6,0)), fov:48, fov2:54, follow:14, focus:(X,t) => X.scale.position}],
    [17.8, {at:(X,t,u) => V3(2.7-u*.3,10.9,6.2-u*.4), on:X => X.pc.clone().lerp(X.D.c,.34).add(V3(0,.3,0)), fov:52, fov2:44, follow:8, hand:1.8, dof:.4, focus:X => X.D.c}],
    [20.4, {at:(X,t) => X.D.c.clone().add(V3(1.6,-2.2,8.2)), on:X => X.hd, fov:52, fov2:62, roll:-8, roll2:6, follow:30, hand:4, dof:.4}],
    [21.45, {at:(X,t,u) => V3(4.9,9.9,7.2), on:X => X.pc.clone().lerp(X.D.c,.42), fov:62, fov2:70, follow:9, hand:3, dof:.4}],
    [23.1, {at:(X,t,u) => V3(1.5,9.55,2.7-u*.3), on:X => X.pc.clone().lerp(X.D.c,.4+.35*seg(X.t,24.6,25.6)), fov:60, fov2:64, follow:7, hand:2.4, dof:.35}]]),
  caps:[[1,'They rule the sky biomes.'],[6.2,''],[9.4,'Leave one alone and it only looks you over.'],[13.8,'Sometimes it leaves a Dragon Scale where it sat.'],[18,'Hurt it, and it hunts you.'],[23.2,'']],
  cues:[[.5,X => X.snd('sky_dragon/flap',.8)],[1.6,X => X.snd('sky_dragon/growl',.7)],[2.4,X => X.snd('sky_dragon/flap',.6)],[4.3,X => X.snd('sky_dragon/flap',.8)],[4.9,X => { X.snd('sky_dragon/flap'); X.shake(1.6); DR.dust(X, V3(1.4,9.2,-6.5), 30, 8, .9, '#e2efe6'); }],[5.5,X => X.snd('sky_dragon/growl',.8)],[7.5,X => X.snd('sky_dragon/flap')],[8,X => X.snd('sky_dragon/flap')],[8.4,X => { X.snd('sky_dragon/growl',.7,.85); X.shake(2.1); DR.dust(X, V3(0,9.2,-1.5), 50, 9, 1.2, '#dfe9da'); X.bits('end_stone', V3(1.4,9.3,-1), 12, {sp:6, up:5}); X.D.jolt(1); }],
    [11.7,X => X.snd('sky_dragon/growl',.6,1.15)],[13.7,X => { X.snd('sky_dragon/flap'); X.shake(1.2); }],[14.4,X => X.snd('sky_dragon/flap')],[16.2,X => X.emit('end_rod', X.scale.position, {n:10, sp:1, v:[0,.6,0], size:.18, life:.8})],[17.5,X => X.emit('end_rod', X.pc, {n:12, sp:1.2, v:[0,.6,0], size:.18, life:.7})],
    [19.24,X => { X.snd('sky_dragon/growl',1,1.2); X.emit('crit', X.D.c, {n:26, r:.8, sp:6, v:[0,2,0], size:.5, life:.7, g:5}); X.D.jolt(1); }],[20.5,X => X.snd('sky_dragon/growl')],[21.3,X => X.snd('sky_dragon/flap')],[22.2,X => { X.snd('sky_dragon/flap',1,.85); X.shake(2.6); X.flash(X.pc,'#aef6ff',1.4,.35); X.emit('crit', X.pc, {n:20, sp:4, v:[0,2,1], size:.3, life:.6, g:5}); DR.dust(X, V3(2.6,9.2,2.6), 44, 9, 1.1, '#dfe9da'); X.bits('end_stone', V3(2.6,9.3,2.6), 14, {sp:7, up:5}); }],[23.2,X => X.snd('sky_dragon/flap',.8)],[24.7,X => X.snd('sky_dragon/growl')],[25.7,X => X.snd('sky_dragon/flap')]], flat:9.06});

// ---------- Young Dragon: a clumsy landing, a shy meal, a gift; then a blow, and a shadow much too big for it ----------
trailer('young-dragon', {...AIR, title:'Eyas', dur:26.4, biome:'end_wastes', haze:'#4f8f92', hazeK:.8, top:'#12343c', still:10.1, fog:[34,150], amb:.38, key:.56, rim:.9, rimCol:'#ffd9ec', fill:.2, slow:[[17.35,17.7,.45]],
  set(X){
    X.land(17, (x,z,d,n) => { const v = SET.vein(x, z, 5, 5); let h = d < 7 || z > 5 && x > -6 && x < 11 ? 0 : Math.max(0,(v-.42)*4)*cl((d-7)/4); if (d > 14.6) h -= 1; return {h, b:v > .84 ? 'worn_end_stone' : v < .14 && Math.hypot(x-1,z-3) > 9 ? 'ashen_moss' : 'end_stone'}; }, {deep:8});
    SET.far(X, [[-30,-2,-36,9],[36,6,-42,9],[4,-8,-60,13],[-54,8,-14,8],[52,-4,20,10],[-10,-6,54,11]]);
    SET.strew(X, [['chorus_litter',8],['spore_puff',7]], 15, {clear:(x,z) => Math.hypot(x,z) < 3.4 || z > 5 && x > -1 && x < 8}); SET.chorus(X, -8, -5, .9); SET.chorus(X, 9, -8, 1.1); for (const [x,z,b] of [[-3,3,'spore_puff'],[-4,2,'spore_puff'],[-3,4,'chorus_litter'],[4,-3,'spore_puff']]) if (!X.has(x,1,z)) X.put(x, 1, z, b);
    X.D = X.mob('young-dragon', {s:.27}); X.D.still = true; X.M = X.mob('wild-dragon@old', {s:1}); X.M.still = true; X.P = X.player(); X.flank = X.P.hold('grazer-flank', .045); X.wing = window.WK.itemModel('wing', .05); X.s.add(X.wing); X.meal = window.WK.itemModel('grazer-flank', .045); X.s.add(X.meal);
  },
  upd(t, X){
    const D = X.D, M = X.M, P = X.P, S = .27;
    const F = [[0,-16,5.6,9],[1,-9,4.2,5.4],[1.9,-2.6,3.4,3.6],[2.6,2.6,3.6,.6],[3.3,3.6,3,-3.6],[4,.8,1.9,-4.4],[4.6,-1.6,.5,-2.6],[4.95,-1.1,.05,-1.5],[5.5,0,0,0],[8,0,0,0],[8.35,.12,.22,.25],[8.6,.25,0,.5],[13.6,.25,0,.5],[13.85,-.2,.7,-.3],[14.6,-1.6,1.9,-2],[15.8,-3.6,2.4,-5],[17,-2.6,1.4,-5],[17.8,.9,0,-2.3],[26.4,.9,0,-2.3]];
    DR.fly(D, F, t, {s:S, bank:1.9, pitch:.8, roll:t < 4 ? .25*Math.sin(t*3.1) : 0, face:[[0,null],[4.7,null],[5.5,.9],[13.6,.9],[13.9,null],[17,null],[17.8,.5]]});
    D.seq2([[0,'fly',1.3],[1.6,'glide'],[2.7,'fly',1.4],[4,'hover',1.2],[5,'perch_shake',1.9,1.6],[6.6,'perch_idle',1.4],[7,'perch_beg',1.7,.4],[9.3,'perch_nod',1.6,1.4],[10.9,'perch_shake',1.7,1.6],[12.2,'perch_practice',1.7,.8],[13.4,'hurt'],[13.8,'fly',1.7],[17.2,'hover',1.4],[17.8,'perch_idle',1.5]], t, .25); D.hurt(t > 13.4 && t < 13.85 ? 1 : 0);
    // the parent: from behind him and above, down between them, and into his face
    const G = [[14.6,25,38,45],[16.1,12.5,17,15.5],[17.3,4.2,8.4,9],[18.1,1.5,5,1.5],[18.9,-.6,3.2,-4],[19.4,-1.3,.6,-5.4],[19.65,-1.4,0,-5.5],[26.4,-1.4,0,-5.5]]; M.g.visible = t > 14.6; DR.fly(M, G, t, {s:1, bank:1, pitch:.7, face:[[14.6,null],[17.9,null],[18.4,.42]]});
    M.seq2([[14.6,'glide'],[16.4,'fly',1.3],[17,'glide'],[18.6,'land'],[21.1,'perch_roar'],[24,'perch_look']], t, .3);
    // the player: a crouch, an open hand, a gift; the blow; then what stands over him
    const K = [[0,5.4,0,7.4],[5.4,5.4,0,7.4],[7.4,2.3,0,3],[12.6,2.3,0,3],[13.2,1.7,0,2.1],[14.2,1.7,0,2.1],[15.2,1.9,0,2.6],[18.2,1.9,0,2.6],[19.4,2.6,0,3.8],[21.9,2.6,0,3.8],[22.9,3.2,0,6]];
    const thr = DR.thrown(P, t, 22, V3(2.6,0,3.8), V3(3.4,0,8), .42 + Math.PI, {h:.9, air:.6, lie:.5, up:.8}); X.md = D.ready ? D.wpos('head') : D.c; X.mh = M.ready && t > 14.6 ? M.wpos('head') : M.c;
    if (!thr){ DR.go(P, X, t < 22 ? K : [[22,3.4,0,8],[23.9,3.4,0,8],[24.6,4.4,0,10.6],[26.4,7.4,0,21]], t, {face:t < 14.4 ? X.md : t < 16.5 ? V3(-3,0,-9) : t < 17.7 ? V3(5,0,14) : X.mh}); const sn = seg(t,5.9,6.5)*(1-seg(t,12.7,13.1)); DR.sneak(P, sn); P.look(t < 15.7 ? X.md : X.mh, 1);
      const give = seg(t,7,7.6)*(1-seg(t,9.2,9.6)), take = seg(t,11.4,11.8)*(1-seg(t,12.3,12.7)); P.parts.right_arm.rotation.x -= 1.15*give + .9*take; P.swing(t, 13.28); if (t > 16 && t < 22) DR.brace(P, .75); if (t > 18 && t < 22) DR.sneak(P, .55*seg(t,18.6,19.2)); }
    X.md = D.ready ? D.wpos('head') : D.c; X.pc = P.on.clone().add(V3(0,1.15,0)); const hand = V3(0,-.7,.1).applyMatrix4((P.g.updateMatrixWorld(true), P.parts.right_arm.matrixWorld)), eye = P.on.clone().add(V3(0,1.45,0));
    // the young one: looks at him, at the meat, back at him; tips its head
    X.flank.visible = t < 8.55; X.meal.visible = t >= 8.55 && t < 9.5; 
    DR.look(D, X, t < 5 ? eye : t < 6.8 ? eye : t < 9.6 ? hand : t < 13.4 ? (t > 11.2 && t < 12.2 ? X.wing.position : eye) : t < 17.8 ? D.c.clone().add(fwd(D).multiplyScalar(6)) : t < 23.9 ? eye : X.mh, t < 5.4 ? 0 : t < 6.6 ? .8 : t < 7.6 ? .95 : t < 9.6 ? 1 : t < 10.9 ? .95 : t < 11.7 ? .3 : t < 13.4 ? .95 : t < 17.8 ? 0 : .8, 6);
    if (D.ready && t > 5.8 && t < 13.3){ D.bone('head').rotation.z += Math.sin(t*1.7)*.28*seg(t,5.8,6.4); if (t > 8.55 && t < 10.2){ const c = Math.max(0, Math.sin((t-8.55)*13)); DR.up(D, 'jaw', -.45*c); DR.up(D, 'head', -.1*c); } if (t > 7.9 && t < 8.55) DR.up(D, 'jaw', -.5*seg(t,7.9,8.4)); }
    if (D.ready && t > 18.4){ DR.up(D, 'neck_1', -.35); DR.up(D, 'neck_3', -.2); }
    if (X.meal.visible){ const j = D.bone('jaw'); X.meal.position.copy(D.ready ? j.localToWorld(V3(0,-1,-18+5*seg(t,8.9,9.4))) : D.c); X.meal.scale.setScalar(.7-seg(t,9,9.5)*.5); X.meal.rotation.set(.4, D.g.rotation.y+1.2, Math.sin(t*13)*.4); }
    // the parent's head: down over its young, level with him, and the roar
    if (t > 19.4){ const st = seg(t,19.6,20.8); DR.up(M, 'neck_1', -.75*st); DR.up(M, 'neck_2', -.45*st); }
    DR.look(M, X, t < 23.7 ? eye : V3(.6+2.6*seg(t,24.6,25.6),1.6,9), t < 17.9 ? .25 : t < 19.7 ? .35 : .97, t > 23.7 ? 2.4 : 5); if (t > 21.9 && t < 23.4){ DR.up(M, 'head', Math.sin(t*39)*.022, Math.sin(t*31)*.03); DR.up(M, 'jaw', -.15); }
    X.mh = M.ready ? M.wpos('head') : M.c; const mj = X.mj = M.ready ? M.bone('jaw').localToWorld(V3(0,-1,-12)) : M.c;
    if (t > 20.2 && t < 21.8) X.pour('huff', 6, n => X.emit('poof', mj, {n, r:.3, v:eye.clone().sub(mj).multiplyScalar(.7).toArray(), sp:.4, life:.9, size:.3, col:'#e8efe6', add:false, op:.35})); if (t > 21.95 && t < 23.2){ const w = eye.clone().sub(mj).normalize().multiplyScalar(13); X.pour('roar', 36, n => X.emit('poof', mj, {n, r:.5, v:w.toArray(), sp:2.8, life:.6, size:.45, col:'#e8efe6', add:false, op:.32, grow:1.5})); X.pour('sand', 36, n => X.emit('poof', V3(2.4,.2,3.4), {n, flat:true, r:1.8, v:[1,1.2,7], sp:2, life:.8, size:.6, col:'#d8d2a6', add:false, op:.5})); }
    if (t > 17 && t < 18.4 || t > 18.9 && t < 19.7) X.pour('wake', 50, n => X.emit('poof', V3(M.pt.x,.3,M.pt.z), {n, flat:true, r:2.4, v:[0,.9,-2], sp:7, size:.9, life:.9, col:'#d6d0a8', add:false, op:.45, grow:.8}));
    // the membrane it sheds
    const w0 = V3(.4,1.1,.4), w1 = V3(1.65,.42,2.05), wu = cl((t-11.05)/.75); X.wing.visible = t > 11.05 && t < 12.5; X.wing.position.copy(arc(w0, w1, wu, .6)); if (wu >= 1) X.wing.position.y += Math.sin(t*3)*.05; if (t > 12.15) X.wing.position.lerp(X.pc, seg(t,12.15,12.5)); X.wing.rotation.set(Math.sin(t*9)*.6*(1-wu), t*2.2, 0);
  },
  shots:DR.shots([
    [0, {on:X => X.D.c, a:[-20,-6,4.6], b:[34,8,3.6], fov:50, follow:16, hand:2, dof:.8}],
    [3, {at:(X,t,u) => V3(1.9-u*.1,.5,3.4), on:X => X.D.c.clone().lerp(X.md, .7*seg(X.t,4.9,5.4)), fov:56, fov2:50, follow:9, hand:1.6, dof:.8}],
    [5.8, {at:(X,t,u) => V3(1-u*.1,1.15,4.9-u*.5), on:X => X.md.clone().lerp(V3(2.3,1.1,3),.3), fov:46, fov2:42, follow:7, hand:1.5, focus:(X,t) => X.md}],
    [7.7, {at:(X,t,u) => V3(2.7-u*.3,.62,-.1+u*.3), on:X => X.md.clone().lerp(X.pc,.2).add(V3(0,-.05,0)), fov:56, fov2:48, follow:6, hand:1.3, focus:X => X.md}],
    [9.6, {at:(X,t,u) => X.D.c.clone().add(V3(2.9-u*.2,.2,.7)), on:X => X.md, fov:42, fov2:36, follow:6, hand:1.3}],
    [10.85, {at:(X,t,u) => V3(-1.5+u*.3,1.15,4.1), on:X => X.D.c.clone().lerp(X.pc,.42).add(V3(0,-.05,0)), fov:48, fov2:44, follow:6, hand:1.4, focus:(X,t) => t > 11 && t < 12.3 ? X.wing.position : X.D.c}],
    [13.15, {at:(X,t,u) => V3(3.7,1.2,.9-u*.3), on:X => X.D.c.clone().lerp(X.pc,.4).add(V3(0,.1,0)), fov:50, fov2:56, follow:9, hand:2}],
    [14.85, {at:(X,t,u) => V3(1.4-u*.1,.55,-1.3+u*.5), on:X => X.pc.clone().lerp(X.M.c, .3*seg(X.t,16.5,17.2)), fov:50, fov2:66, follow:9, hand:1.8, dof:.6, focus:(X,t) => t > 16.6 ? X.M.c : X.pc}],
    [17.55, {at:(X,t,u) => V3(.5,.6,6.6+u*.5), on:X => X.M.c.clone().lerp(X.pc,.25), fov:72, fov2:60, follow:11, hand:3, dof:.4}],
    [20, {at:(X,t,u) => V3(1.1-u*.1,1.4,5.5-u*.5), on:X => X.mh.clone().lerp(X.pc,.36), fov:58, fov2:54, follow:7, hand:2, dof:.5}],
    [21.75, {at:(X,t,u) => V3(10.4-u*.5,1.2,4.6+u*.5), on:X => X.mj.clone().lerp(V3(3.2,1,7),.5), fov:56, fov2:58, follow:8, hand:2.2, dof:.45}],
    [23.9, {at:(X,t,u) => V3(3-u*.5,.75,3.6-u*.7), on:X => X.md.clone().lerp(X.mh,.56), fov:54, fov2:48, follow:8, hand:2.4, dof:.4}]]),
  caps:[[1.4,'An old Ragwing raises one or two.'],[6.1,'Crouch, and feed it a Grazer Flank.'],[10.6,'Once a day it sheds a Wing Membrane for you.'],[13.1,'Hurt it, though,'],[16.6,'and its parent comes.'],[21.4,'']],
  cues:[[.4,X => X.snd('young_dragon/flap',.7)],[1.1,X => X.snd('young_dragon/ambient')],[2.8,X => X.snd('young_dragon/flap',.7)],[4,X => X.snd('young_dragon/flap',.8)],[4.95,X => { X.snd('young_dragon/ambient',.7,1.2); X.shake(.25); DR.dust(X, V3(-.8,.1,-1), 16, 2.6, .4); X.bits('end_stone', V3(-.6,.2,-.6), 6, {sp:2, up:2}); X.D.jolt(1); }],[5.3,X => DR.dust(X, V3(0,.1,0), 8, 1.4, .3)],[7.5,X => X.snd('young_dragon/ambient',.6,1.15)],[8.6,X => DR.dust(X, V3(.25,.1,.5), 6, 1.2, .25)],
    [8.75,X => X.snd('young_dragon/eat')],...[8.8,9.2].map(a => [a, X => X.emit('crit', X.md, {n:5, r:.1, sp:1, v:[0,.6,0], size:.12, life:.4, g:5, col:'#c06a78'})]),[9.75,X => X.emit('heart', X.md.clone().add(V3(0,.35,0)), {n:6, r:.4, v:[0,.7,0], sp:.3, life:1.1, size:.2, add:false})],[10.1,X => X.snd('young_dragon/ambient',.8,1.1)],[12.45,X => X.emit('end_rod', X.pc, {n:8, sp:.8, v:[0,.5,0], size:.14, life:.6})],
    [13.4,X => { X.snd('young_dragon/hurt'); X.shake(.5); X.emit('crit', X.D.c, {n:12, sp:2.6, v:[0,1,0], size:.2, life:.5, g:5}); X.D.jolt(1); }],[13.9,X => X.snd('young_dragon/flap')],[14.5,X => X.snd('young_dragon/flap',.7)],[16.2,X => X.snd('cluster_dragon/growl',.7,.95)],[17.2,X => { X.snd('cluster_dragon/flap',1,.95); X.shake(1.5); DR.dust(X, V3(2,.2,3), 34, 9, .9); }],[18.7,X => X.snd('cluster_dragon/flap')],[19.68,X => { X.snd('cluster_dragon/growl',1,.9); X.shake(2.8); DR.dust(X, V3(-1,.2,-4), 60, 11, 1.4); X.bits('end_stone', V3(0,.3,-2.4), 20, {sp:8, up:6}); X.M.jolt(1); }],
    [21.98,X => { X.snd('cluster_dragon/roar',1,1.05); X.shake(1.8); }],...[22.3,22.6,22.9,23.2].map(a => [a, X => X.shake(1.2)]),[24.6,X => X.snd('young_dragon/ambient',.7)]]});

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
trailer('wyrm', {...GROVE, title:'Wyrm', dur:29, still:4, haze:'#4f9aa0', hazeK:.72, top:'#0c3038', fog:[12,62], key:.25, expo:1.2, keyAt:[10,30,8], rim:1.05, rimCol:'#a9e6ff', fill:.72, moteN:60, moteSize:1.2, slow:[[17.35,17.6,.35]],
  set(X){
    const T = [[-3,-2],[4,-8],[-10,-7],[9,0],[-10,4],[1,-14],[13,-9],[-5,-13]];
    X.land(18, (x,z,d,n) => { const near = Math.min(...T.map(q => Math.hypot(x-q[0], z-q[1]))), v = SET.vein(x, z, 21, 4.5), h = d < 8 ? 0 : Math.max(0, (SET.vein(x, z, 5, 5) - .45)*2.6)*cl((d-8)/4) - (d > 15.5 ? 1 : 0); return {h, b: near < 2.2 + n && n > .25 ? 'chorus_loam' : v > .9 ? 'breath_moss' : 'end_stone'}; }, {deep:8});
    SET.parasol(X, -3, -2, 13, {seed:3, lean:0, limbs:3}); SET.parasol(X, 4, -8, 17, {seed:9, limbs:4, crown:4}); SET.parasol(X, -10, -7, 13, {seed:14}); SET.parasol(X, 9, 0, 12, {seed:22, lean:1.4}); SET.parasol(X, -10, 4, 14, {seed:31, lean:2}); SET.parasol(X, 1, -14, 13, {seed:41, lean:2}); SET.parasol(X, 13, -9, 15, {seed:51});
    SET.chorus(X, -5, -13, 1.1); SET.chorus(X, 7, -4, .8);
    // undergrowth in clumps at the trees' feet, open floor between
    let i = 0; for (const [x,z] of T) for (let k=0;k<5;k++){ i++; const a = hn(i,2,5)*6.283, r = 1.6 + hn(i,4,5)*1.9, p = Math.round(x + Math.cos(a)*r), q = Math.round(z + Math.sin(a)*r), y = X.floor(p,q); if (y > -3 && y < 3 && X.cell(p,y,q) && Math.hypot(p-1,q-2) > 2.6 && /stone|loam|moss/.test(X.cell(p,y,q))) X.put(p, y+1, q, ['grove_sprout','chorus_litter','domain_coral','breathbloom','grove_sprout'][k]); }
    X.put(2, 1, 6, 'grove_sprout'); X.put(3, 1, 6, 'breathbloom'); X.put(-2, 1, 7, 'chorus_litter');
    SET.far(X, [[-36,2,-40,9],[32,-6,-44,9],[2,8,-62,11]]);
    X.W = X.mob('wyrm', {s:1.3}); X.E = [X.mob('wyrm', {s:1.2}), X.mob('wyrm', {s:1.05})]; X.P = X.player(); X.sw = X.P.hold('sword', .05); X.scale = window.WK.itemModel('wyrm-scale', .036); X.s.add(X.scale); X.glow = X.lamp(V3(), '#6ff0ff', 0, 7);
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
    const D = X.W, P = X.P, hit = 14.75;
    D.seq2([[0,'swim'],[4.5,'swim'],[8.6,'drift'],[10.2,'look_around'],[11.7,'shed'],[13.9,'hover'],[hit,'hurt'],[15.1,'anger',.8],[16.2,'hunt'],[16.95,'swoop'],[17.2,'bite'],[17.75,'swim']], t, .3);
    const rear = seg(t,15,15.6)*(1 - seg(t,16.8,16.95)), kn = seg(t,hit,hit+.18)*(1 - seg(t,hit+.25,hit+.7)*.35)*(t < 16.95 ? 1 : 0);
    const slow = t > 9.8 && t < 16.95; swim(D, railAt(X.R, t), t, {amp: slow ? .1 : t > 4.5 && t < 8.6 ? .05 : .2, w: slow ? 2.4 : 6, k: 1 - .55*seg(t,11.4,12)*(t < 16.95 ? 1 : 0), off:V3(-.75*kn, .75*rear, -.65*kn), tilt:.2*rear}); D.hurt(t > hit && t < hit+.4 ? 1 : 0);
    X.E.forEach((e, i) => { e.g.visible = t > 19.4 || t < 4.5; if (t < 4.5){ const K = X.E0 = X.E0 || [0,1].map(j => [[0,-16+j*5,8+j,-26],[2,-9+j*4,7,-18],[4.6,-2+j*3,8.5+j,-20]]); e.seq2([[0,'swim']], t + i*.5); swim(e, K[i], t, {amp:.22}); } else { e.seq2([[4.5,'swim']], t + i*.6); swim(e, X.K2[i], t, {amp:.2, w:5.4 + i*.5}); } });
    // she comes out from the trees, stops for it, takes the scale, then spoils it
    P.path([[0,5.4,0,5.6],[10,5.4,0,5.6],[11.6,3.4,0,3.4],[13.1,3.4,0,3.4],[14.1,1.75,0,1.2],[14.9,1.75,0,1.2],[15.5,2.5,0,2.2],[17.34,2.5,0,2.2],[17.8,4.6,0,3.7],[29,4.6,0,3.7]], t);
    P.face(D.p0 || D.g.position); P.look(D.p0 || D.g.position); P.parts.right_arm.rotation.x -= .25; P.swing(t, hit - .13); P.swing(t, 14.1, .3);
    if (t > 12.6 && t < 13.5){ const u = Math.sin(seg(t,12.6,13.05)*(1 - seg(t,13.1,13.5))*Math.PI/2); P.parts.left_arm.rotation.x = -1.25*u; }
    if (t > 15.4 && t < 17.34){ P.parts.left_arm.rotation.x = -.9; P.parts.right_arm.rotation.x = -.8; }
    P.hurt(t > 17.34 && t < 17.75 ? 1 : 0); const fl = seg(t,17.34,17.85), up2 = seg(t,18.4,19); P.g.rotation.x = -1.15*Math.sin(cl(fl)*Math.PI*.5)*(1 - up2); P.g.position.y = Math.sin(cl((t-17.34)/.5)*Math.PI)*.7 + (fl > .9 ? .14*(1-up2) : 0); if (t < 17.34) P.g.rotation.x = 0;
    const m = D.ready ? D.wpos('body_2') : D.g.position, u = cl((t-12)/1); X.from = u <= 0 ? m.clone() : X.from || m.clone(); X.scale.visible = t > 12 && t < 13.35; const g2 = seg(t,13.0,13.35), hand = P.g.position.clone().add(V3(-.35,1.15,-.45)); X.scale.position.set(lerp(X.from.x, 2.2, u) + Math.sin(u*11)*.28*(1-u), lerp(X.from.y - .2, .75, u), lerp(X.from.z, 2.1, u)).lerp(hand, g2); X.scale.rotation.set(Math.sin(u*12)*.7*(1-u), t*2.2, 0);
    X.hd = D.ready ? D.wpos('head') : D.g.position.clone(); X.th = D.ready ? D.wpos('throat') : X.hd; X.d = D.p0.clone(); X.pc = P.g.position.clone().add(V3(0,1.2,0)); X.mid = D.along ? D.along(1.6).p : X.d;
    X.glow.position.copy(X.th).y -= .1; X.glow.intensity = t > 15.2 && t < 17.2 ? .55*seg(t,15.2,15.9) : 0;
    if (t > 15.25 && t < 16.9) X.pour('mist', 26, n => X.emit('dragon_breath', X.th, {n, r:.14, v:[.5,-.15,.6], sp:.45, size:.26, life:.6, col:'#5fd6e6', op:.7}));
    X.sh.visible = t < 19.4;
  },
  shots:[
    [0, {on:X => X.d, a:[0,0,4], at:(X,t,u) => V3(1.75 - u*.25, .82, 6.9), fov:50, fov2:58, follow:14, hand:1.6}],
    [4.5, {on:X => X.d.clone().lerp(V3(-3, X.d.y, -2), .6), a:[0,0,4], at:(X,t,u) => V3(1.1 - u*1.6, 1.1 + u*.6, 3.4 - u*1), fov:56, fov2:50, follow:7}],
    [6.7, {on:X => X.hd, a:[0,0,4], at:X => { const c = V3(-3, 0, -2), q = X.d.clone().sub(c); q.y = 0; q.applyAxisAngle(V3(0,1,0), -.75).setLength(2.5); return c.add(q).setY(X.d.y + 1.7); }, fov:58, follow:14}],
    [8.6, {on:X => X.hd.clone().lerp(X.d, .2), a:[70,2,3.6], b:[24,-4,2.2], fov:44, follow:8}],
    [11.35, {on:X => X.d.clone().lerp(X.pc, .12), a:[0,0,4], at:(X,t,u) => V3(3.6 - u*.25, 1.75, 5.5 - u*.3), fov:36, fov2:33, focus:(X,t) => X.scale.visible ? X.scale.position : X.d}],
    [12.35, {on:X => X.scale.position, a:[200,6,2.6], b:[212,8,2.3], fov:46, follow:10}],
    [13.7, {on:X => X.d.clone().lerp(X.pc, .5), a:[-58,3,4.8], b:[-50,0,4.4], fov:46}],
    [15.05, {on:X => X.hd, a:[30,-5,3.6], b:[46,-3,2.3], fov:48, follow:8, hand:2}],
    [16.5, {on:X => X.d.clone().lerp(X.pc, .55), a:[-48,2,6.2], b:[-40,1,5.4], fov:50, follow:5, hand:2.4}],
    [19.4, {on:X => X.mid, a:[0,0,4], at:X => { const e = X.W.along ? X.W.along(1) : null; return e ? e.p.clone().add(V3(-1.2,.2,-4)) : V3(0,4,-2); }, fov:54, follow:12}],
    [22.1, {on:X => X.d.clone().lerp(X.E[0].p0, .4), a:[0,0,4], at:(X,t,u) => V3(-1.6 + u*.5, 1, -7.4), fov:64, fov2:58, follow:7}],
    [25.2, {on:X => X.d.clone().lerp(X.E[0].p0,.35), a:[0,0,4], at:(X,t,u) => V3(5.6, 2 + u*1.4, -13.2), fov:58, fov2:44, follow:5}]],
  caps:[[4.5,'Dragon-kin without wings, and peaceful.'],[8.6,''],[11.4,'Well fed, it sheds a Wyrm Scale.'],[14.7,'Strike it and it rears up.'],[15.9,'You have a second.'],[17.3,'Then it bites.'],[19.4,''],[20.2,'In the sky they fly in skeins.'],[25.6,'']],
  cues:[[.5,X => X.snd('wyrm/ambient',.6)],[3.5,X => X.snd('wyrm/ambient',.9,1.06)],[4.05,X => X.shake(.35)],[8.9,X => X.snd('wyrm/ambient',.8)],[11.95,X => { X.snd('wyrm/shed'); X.W.jolt(.7); X.emit('end_rod', X.scale.position, {n:10, sp:1, v:[0,.4,0], size:.14, life:.8}); }],[13.3,X => X.emit('end_rod', X.scale.position, {n:7, sp:.7, v:[0,.6,0], size:.13, life:.6})],
    [14.75,X => { X.snd('wyrm/hurt'); X.shake(.7); X.emit('crit', X.d.clone().lerp(X.pc,.3), {n:14, sp:3, v:[0,1,0], size:.2, life:.5, g:5}); }],[15.3,X => X.snd('wyrm/spit',.9)],[17.02,X => X.snd('wyrm/ambient',1,1.25)],
    [17.36,X => { X.shake(1.5); X.emit('crit', X.pc, {n:18, sp:3.4, v:[1,1.4,.8], size:.22, life:.5, g:5}); }],[17.85,X => { X.shake(.4); X.bits('end_stone', V3(4.6,.1,3.7), 8, {sp:3}); X.emit('poof', V3(4.6,.15,3.7), {n:12, flat:true, v:[0,.3,0], sp:2.2, r:.4, size:.4, life:.6, col:'#d8dcb4', add:false, op:.5}); }],[20.2,X => X.snd('wyrm/ambient',.8,.95)],[22.6,X => X.snd('wyrm/ambient',.7,1.1)],[25.5,X => X.snd('wyrm/ambient',.4,.92)]]});

// ---------- Elder Wyrm: tamed, ridden up through the clouds, glides home and coils ----------
trailer('elder-wyrm', {...AIR, title:'Elder Wyrm', dur:31, biome:'wyrm_cradle', haze:'#5aa3ac', hazeK:.75, top:'#0d3038', fog:[30,130], still:22.2, key:.21, keyAt:[14,34,16], fill:.52, rim:1, rimCol:'#a4ecff', moteN:80, slow:[[12.55,12.8,.4]],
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
    const D = X.W, P = X.P, A = P.parts, down = t > 7 && t < 11.7 || t > 27.2;
    D.seq2([[0,'rise'],[3.4,'glide'],[5.4,'descend'],[6.9,'land'],[8.95,'shake'],[9.9,'eat'],[11,'tame',1.4],[11.75,'rise',1.3],[13.4,'ridden'],[14.4,'glide',1.2],[16,'ridden'],[17,'rise'],[18.8,'glide'],[20.4,'ridden'],[25.3,'descend'],[27,'land'],[28.5,'coil']], t, .35);
    const rest = seg(t,28.2,29.4); swim(D, railAt(X.R, t), t, {amp: down ? .02 : t > 11.6 && t < 13 ? .1 : .3, w:down ? 1.5 : t > 14 && t < 25 ? 5.6 : 4.2, k:1 - rest, nk: down ? .55*(1-rest) : t > 14 && t < 25 ? .7 : .85});
    const ride = t > 8.5 && t < 27.9; if (D.p0) X.c0 = D.p0.clone();
    if (!ride){ P.g.rotation.order = 'XYZ'; P.g.rotation.x = P.g.rotation.z = 0; for (const n in A) A[n].rotation.set(0,0,0); A.head.visible = A.hat.visible = true;
      if (t < 4.4) P.path([[0,.2,0,-6.4],[1.4,-.1,0,-8.6],[2.2,-.1,0,-8.6],[2.7,.3,0,-8]], t); else if (t < 8.6) P.path([[4.4,-2.2,0,1.4],[7.5,-2.2,0,1.4],[8.55,-.3,0,-2.7]], t); else P.path([[27.9,.6,0,-3.2],[28.9,1.5,0,-1.2],[31,1.5,0,-1.2]], t);
      const see = D.ready ? D.wpos('head') : D.g.position; if (t < 7.5 || t > 28.9) P.face(see); else if (t < 1.4) P.g.rotation.y = Math.PI; P.look(see); A.right_arm.rotation.x -= .2;
      const cr = seg(t,29.1,29.35)*(1 - seg(t,30.2,30.5)); A.body.rotation.x = .6*cr; A.right_leg.position.z = A.left_leg.position.z = -.32*cr; P.g.position.y = X.floor(P.g.position.x, P.g.position.z) - .14*cr; if (P.g.position.y < -1) P.g.position.y = 0; if (t > 29.1) A.right_arm.rotation.x = -1.3*cr; }
    else { const q = D.g.quaternion, up = V3(0,1,0).applyQuaternion(q), fw = V3(0,0,1).applyQuaternion(q), sd = D.ready ? D.wpos('saddle') : D.g.position, g = D.v0 ? 0 : 0; P.g.quaternion.copy(q); const bob = Math.sin(t*4.2)*.03; P.g.position.copy(sd).addScaledVector(up, -.56 + bob).addScaledVector(fw, .1);
      const fast = seg(t,13,14.6)*(1 - seg(t,19.6,21)), feed = seg(t,9.55,9.8)*(1 - seg(t,10.55,10.8)), sway = t < 9.9 ? Math.sin(t*17)*.12*(1 - seg(t,9.3,9.9)) : 0; A.body.rotation.set(.12 + fast*.34 + feed*.5, 0, sway); const h = A.body.rotation.x; A.right_leg.position.z = A.left_leg.position.z = 0;
      A.right_leg.rotation.set(-1.3,0,-.42); A.left_leg.rotation.set(-1.3,0,.42); for (const n of ['right_arm','left_arm']){ A[n].rotation.set(-1 - fast*.35 + Math.sin(t*4.2 + (n > 'm' ? 1 : 0))*.05, 0, sway*2); } if (feed > 0) A.right_arm.rotation.x = -1.35 - feed*.5;
      A.head.rotation.set(-.1 + fast*.1 + feed*.4, sway + (t > 20.4 && t < 25 ? Math.sin(t*1.7)*.7 : 0), 0, 'YXZ'); if (t > 11 && t < 11.7) A.head.rotation.x = .35; A.hat.rotation.copy(A.head.rotation); const pov = t >= 16.2 && t < 19.9; A.head.visible = A.hat.visible = !pov; X.eye = P.g.position.clone().addScaledVector(up, 1.78).addScaledVector(fw, .1 + fast*.2); }
    X.st.visible = t > 6 && t < 10.7; X.rod.visible = t > 11.6 && t < 27.9 && !(t >= 16.2 && t < 19.9);
    X.d = D.g.position.clone(); X.hd = D.ready ? D.wpos('head') : X.d; X.pc = P.g.position.clone().add(V3(0,1.1,0)); X.al = x => D.along ? D.along(x) : {p:X.d.clone(), f:V3(0,0,1), u:V3(0,1,0)};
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
    [13.35, {on:X => X.al(-4).p, a:[0,0,4], at:X => { const e = X.al(7); return e.p.addScaledVector(e.u, 2.2).add(V3(0,.6,0)); }, fov:56, fov2:68, follow:16, hand:2}],
    [16.2, {on:X => X.al(-9).p.lerp(X.hd, .15), a:[0,0,4], at:X => X.eye || X.pc, fov:72, fov2:78, follow:9, hand:1.5, dof:0}],
    [19.9, {on:X => X.pc.clone().lerp(X.hd, .5), a:[0,0,4], at:(X,t,u) => { const e = X.al(-6.4 + u*2); return e.p.addScaledVector(e.f.clone().cross(e.u), 2.6 - u*5).add(V3(0,-1.6 + u*2.4,0)); }, fov:52, follow:16, hand:2}],
    [22.5, {on:X => X.d.clone().add(V3(0,-1.8,0)), a:[0,0,4], at:(X,t,u) => V3(12, 21 + u*1.5, -51), fov:58, follow:8}],
    [25.3, {on:X => X.d.clone().lerp(V3(0,1.6,-2), .3), a:[0,0,4], at:(X,t,u) => V3(6.4 - u, .8 + u*.4, 6.4), fov:60, fov2:44, follow:10, dof:.6}],
    [28.1, {on:X => X.d.clone().add(V3(1.1,.5,.9)), a:[-30,14,7], b:[-14,10,5.8], fov:46}]],
  caps:[[4.4,'The only Wyrm that carries a rider.'],[7.4,''],[8.9,'Climb on, and win it with Coral Dust.'],[11.8,'Forward flies where you look.'],[17,'Jump climbs.'],[20.1,'It needs breath, or the open sky.'],[23.2,''],[28.6,'Crouch, and it rests where you leave it.']],
  cues:[[.7,X => X.snd('elder_wyrm/ambient',.7,.9)],[2.4,X => { X.shake(.5); }],[5,X => X.snd('elder_wyrm/ambient',.8)],[7.2,X => { X.shake(.7); X.W.jolt(.5); X.emit('poof', V3(-.6,.15,-4), {n:26, flat:true, v:[0,.3,0], sp:3.4, r:1.4, size:.55, life:.8, col:'#d8e8dc', add:false, op:.5}); }],
    [9,X => X.snd('elder_wyrm/ambient',.8,1.12)],[9.95,X => { X.snd('elder_wyrm/eat'); X.emit('end_rod', X.hd.clone().add(V3(.3,.2,0)), {n:8, r:.3, sp:.6, v:[0,.2,0], size:.12, life:.7, col:'#ff9ad0'}); }],[10.5,X => X.emit('end_rod', X.hd.clone().add(V3(.3,.2,0)), {n:8, r:.3, sp:.6, v:[0,.2,0], size:.12, life:.7, col:'#ff9ad0'})],
    [11.05,X => { X.snd('elder_wyrm/tame'); X.emit('heart', X.hd.clone().add(V3(0,.6,0)), {n:9, r:.8, v:[0,.8,0], sp:.4, life:1.1, size:.24, add:false}); }],[11.8,X => { X.snd('elder_wyrm/boost'); X.shake(.8); X.emit('poof', V3(.4,.2,-4), {n:34, flat:true, v:[0,.4,0], sp:5.4, r:1.2, size:.7, life:.9, col:'#d8f0e8', add:false, op:.5}); }],
    [12.7,X => X.shake(1)],[14.5,X => X.snd('elder_wyrm/boost',.8,1.06)],[17,X => X.snd('elder_wyrm/ambient',.7)],[18.9,X => { X.snd('elder_wyrm/boost',.7,1.15); X.shake(.7); }],[22.8,X => X.snd('elder_wyrm/ambient',.6,.92)],[27.4,X => { X.shake(.6); X.emit('poof', V3(-.6,.15,-4), {n:22, flat:true, v:[0,.3,0], sp:3, r:1.3, size:.5, life:.8, col:'#d8e8dc', add:false, op:.5}); }],[29.6,X => X.snd('elder_wyrm/ambient',.5,.85)]]});

// ---------- Wyrm Shadow: circles in the dark, stoops, bites; a cat sees it off ----------
trailer('wyrm-shadow', {...GROVE, title:'Wyrm Shadow', dur:27, still:9.6, haze:'#6fc0c0', hazeK:.62, top:'#0d2c36', fog:[9,58], amb:.4, key:.17, keyCol:'#c9c6ff', bounce:'#2a2a48', keyAt:[5,34,5], fill:.3, rim:1.1, rimCol:'#b8f4ff', tint:'#f0e8ff', lift:'#0a1626', moteN:50, moteSize:1.2, slow:[[9.35,9.75,.45],[12.62,12.85,.35],[18.55,18.8,.4]],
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
    X.S = [0,1,2].map(i => X.mob('wyrm-shadow', {s:1.2 + i*.08})); X.W = X.mob('wyrm', {s:1.3}); X.P = X.player(); X.cat = X.mob('cat', {s:.8});
    const ring = (t0, t1, a0, w, r, y) => { const k = []; for (let t=t0;t<=t1+.01;t+=.3){ const a = a0 + (t-t0)*w; k.push([t, Math.cos(a)*r, y + Math.sin(t*1.3 + a0)*.5, Math.sin(a)*r]); } return k; };
    // the Wyrm over the clearing, then across the glow; each shadow on the same line, late, a little to one side
    const over = [[-1,-12,10,10],[.8,-5.6,9.6,4.4],[2,0,9.4,.6],[3.2,5.6,9.6,-2.6],[4.6,13,10,-5]], glow = [[3,-11,4.6,-13],[4.6,-5,4.2,-8.4],[6,-.4,3.9,-6.4],[7.4,3.6,5.2,-9],[9,5,7.6,-16],[11,2,11,-27]];
    const late = (K, d, o) => K.map(k => [k[0]+d, k[1]+o[0], k[2]+o[1], k[3]+o[2]]);
    X.RW = [[0, over],[4.1, glow]];
    X.RS = [0,1,2].map(i => { const o = [[.5,-.4,.8],[-.9,.5,-.5],[.7,.9,-1.2]][i], f = i*2.094;
      return [[0, late(over, .85 + i*.55, o)],[4.1, late(glow, .8 + i*.5, o)],
        [7.9, i ? late([[6.8,-9,4,-12],[8,-3.4,4.2,-9.4],[9.2,3,4.6,-9],[10.6,9,6,-12]], i*.35, [0,i*.9,-i*1.6]) : [[6.9,2,5,-18],[7.9,.8,3.2,-11],[8.6,-1.2,2.1,-6.4],[9.3,-2.5,1.6,-1.8],[9.9,-2.2,1.6,2.2],[10.6,-2.8,2.2,7]]],
        [10, i ? ring(9, 13.2, f, 1, 6 + i, 5 + i*.8) : [[9.4,-6,4.4,-13],[10.3,-3,5.6,-11],[11,.8,6.5,-9.6],[11.6,1.5,5.9,-7.2],[12.2,.5,3.3,-3],[12.62,.05,1.6,.1],[13.1,.9,1.7,3.4],[13.9,4.6,4,7],[15,9,7,8]]],
        [14.1, ring(12.6, 18, f, 1.35, 3.1 + i*.45, 4 + i*.55)],
        [17.3, i ? ring(16, 19.4, f, .9, 6 + i, 6.4 + i) : [[16.4,4,6,-13],[17.3,1.6,5.4,-8.4],[18,.8,3.2,-3.8],[18.5,.45,1.95,-1],[18.9,1.1,2.6,-.5],[19.5,3.2,4.6,-2.4],[20.4,6,7,-7],[21.6,5,9,-16]]],
        [19.9, i ? [[18.4,-5+i*2,5+i,-1],[19.9,-2.6+i*2.4,5.4+i*.7,-4],[21,-1+i*2.4,6+i,-9],[22.6,1+i*3,8+i,-18],[25,4+i*3,12+i,-34]] : [[18.9,1.1,2.6,-.5],[19.9,3.2,4.4,-4],[21,3.6,6,-9.4],[22.6,3,9,-18],[25,0,13,-34]]],
        [23.2, i ? late([[22,-16,12,-24],[24,-4,12,-28],[27.5,12,14,-32]], i*.5, [0,i,-i*3]) : [[22.2,-9,8.4,9],[23.6,-4.6,8.2,6.4],[24.6,-1,8.1,4],[25.5,3.4,8.3,3.6],[26.3,7,9,6.4],[27.4,10,10,12]]]]; });
  },
  upd(t, X){
    const P = X.P, A = P.parts, S0 = X.S[0]; X.W.g.visible = t < 8.4; X.W.seq2([[0,'swim'],[5,'drift'],[6.4,'swim']], t); swim(X.W, railAt(X.RW, t), t, {amp:.2, w:5.4});
    X.S.forEach((S, i) => { S.seq2(i === 0 ? [[0,'glide'],[4.1,'glide_ripple'],[7.9,'glide'],[10,'circle_left'],[11.3,'swoop'],[12.5,'bite'],[12.95,'climb'],[14.1,'circle_left'],[17.3,'glide'],[17.7,'swoop'],[18.5,'recoil'],[19.6,'climb'],[23.2,'glide']] : [[0,'glide'],[4.1,'glide_ripple',1,i],[7.9,'glide'],[10,'circle_left'],[19.0,'recoil'],[19.9,'climb'],[23.2,'glide']], t + (i ? i*.13 : 0), .22);
      swim(S, railAt(X.RS[i], t), t + i*.7, {amp: i === 0 && (t > 11.5 && t < 12.7 || t > 17.8 && t < 18.5) ? .03 : .17, w:5, wave:.9}); });
    // he crosses the clearing, a shadow runs over him and he stops and looks up
    const fear = seg(t,12,12.4)*(1 - seg(t,12.6,12.7));
    P.path([[0,-3.4,0,3.2],[1.9,-.2,0,1.2],[2.6,0,0,1],[12.05,0,0,1],[12.62,-.25,0,1.4],[13.1,-.9,0,2.9],[14.4,-.9,0,2.9],[16,0,0,1.6],[27,0,0,1.6]], t);
    const see = t < 1.7 ? V3(4,1.6,-2) : t < 4.1 ? X.S[t < 3 ? 0 : 1].g.position : t < 7.9 ? X.W.g.position : t > 15 && t < 17.4 ? X.S[Math.floor(t/.9)%3].g.position : t > 20.6 && t < 24 ? X.cat.g.position.clone().add(V3(0,.9,0)) : S0.g.position;
    X.see = X.see && t - X.lt < .2 && t >= X.lt ? X.see.lerp(see, 1 - Math.exp(-(t - X.lt)*6)) : see.clone(); X.lt = t; if (t > 2.2 && !(t > 12.6 && t < 13.4)){ const y = Math.atan2(X.see.x - P.g.position.x, X.see.z - P.g.position.z), d = Math.atan2(Math.sin(y - (X.py ?? y)), Math.cos(y - (X.py ?? y))); X.py = (X.py ?? y) + (X.dt ? cl(d, -5*X.dt, 5*X.dt) : d); P.g.rotation.y = X.py; } P.look(X.see);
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
    [10, {on:X => X.d.clone().lerp(X.pc, .12), a:[0,0,4], at:(X,t,u) => V3(1.5 - u*.2, .9, 3.2), fov:46, fov2:58, follow:9, hand:1.6, dof:.4}],
    [12.3, {on:X => X.pc.clone().lerp(X.d, .3), a:[-78,4,5], b:[-62,8,5.6], fov:50, follow:9}],
    [14.1, {on:X => V3(-.2,0,1.4), a:[-20,72,12.4], b:[24,66,11.4], fov:46, dof:.2}],
    [15.5, {on:X => X.c, a:[-34,4,2.6], b:[-66,0,2.2], fov:46, follow:10}],
    [17.3, {on:X => X.d.clone().lerp(X.c, .5), a:[0,0,4], at:(X,t,u) => V3(3.1 - u*.4, .75, 3.3), fov:50, follow:9, hand:1.8, dof:.6}],
    [19.9, {on:X => X.d.clone().lerp(X.S[1].p0 || X.d, .4), a:[0,0,4], at:(X,t,u) => V3(2.6, 1 + u*.4, 5.2), fov:50, fov2:36, follow:6, dof:.3}],
    [21.7, {on:X => X.c.clone().add(V3(-.3,.45,0)), a:[36,6,3.6], b:[18,4,3.1], fov:44}],
    [23.2, {on:X => V3(-1.2,.2,1), a:[-14,50,9.6], b:[4,40,10.6], fov:50, dof:.3}]],
  caps:[[4.1,'They gather where Wyrms fly.'],[7.9,''],[10.4,'One folds, and stoops.'],[13.3,''],[14.2,'The rest wait their turn.'],[15.7,'A tamed cat'],[17.5,'keeps them off.'],[21.4,''],[23.4,'Without one, they come back.'],[26.4,'']],
  cues:[[.4,X => X.snd('wyrm/ambient',.7)],[1.9,X => X.snd('wyrm_shadow/ambient',.8)],[4.6,X => X.snd('wyrm/ambient',.6,1.05)],[6.4,X => X.snd('wyrm_shadow/flap',.6)],[8.2,X => X.snd('wyrm_shadow/ambient',.9,.94)],[9.5,X => X.snd('wyrm_shadow/flap',.9)],[11.4,X => X.snd('wyrm_shadow/swoop')],
    [12.62,X => { X.snd('wyrm_shadow/bite'); X.shake(1.2); X.emit('crit', X.pc, {n:16, sp:3, v:[0,1.2,.8], size:.22, life:.5, g:5}); X.emit('large_smoke', X.pc, {n:9, r:.4, sp:1.4, v:[0,.4,1], size:.5, life:.8, col:'#2a2340', add:false, op:.6}); }],[13.05,X => X.emit('poof', V3(-.8,.15,2.8), {n:9, flat:true, v:[0,.2,0], sp:1.8, r:.3, size:.35, life:.5, col:'#d8dcb4', add:false, op:.5})],[14.3,X => X.snd('wyrm_shadow/flap',.7)],[15.2,X => X.snd('wyrm_shadow/ambient',.6,1.08)],[17.7,X => X.snd('wyrm_shadow/swoop',1,1.06)],
    [18.52,X => { X.snd('wyrm_shadow/hurt'); X.S[0].jolt(1.2); X.shake(.7); X.emit('large_smoke', X.d, {n:12, r:.4, sp:2, v:[0,.6,-.6], size:.5, life:.9, col:'#2a2340', add:false, op:.6}); }],[19.2,X => X.snd('wyrm_shadow/flap')],[20.1,X => X.snd('wyrm_shadow/flap',.6,.95)],[24.2,X => X.snd('wyrm_shadow/ambient',.5,.88)],[25.4,X => X.snd('wyrm_shadow/flap',.4)]]});
}
