// Trailer of the Rasp, the lizard of the Moult.
{
const {trailer, SET, TH, V3, ss, seg, cl, lerp, kf, line, yaw, hn} = window.TR, {AIR, air, banks} = window.TRSETS, PI = Math.PI, W = window.WK;
const film = L => L.map(([t, q]) => [t, {a:[0,0,4], ...q}]); // shots placed outright by `at`
const ang = a => Math.atan2(Math.sin(a), Math.cos(a)), UP = V3(0,1,0);

// ---------- the Moult (skylayer/SkyMoult): leaning needles of End Stone over Void Slate, a dark groove worn round each, sloughed skins slung between ----------
const MO = {
  thick(n, y){ if (y < n.lo || y > n.hi) return 0; const t = (y-n.lo)/((n.stump ? 1.75 : 1)*(n.hi-n.lo)); return n.R*(t < .42 ? Math.pow(t/.42, .62) : Math.pow(Math.max(0, 1-t)/.58, .8)); },
  ax:(n, y) => [n.x + (n.lx||0)*(y-n.collar), n.z + (n.lz||0)*(y-n.collar)],
  needle(X, n){ const s = n.seed, pitch = 13 + hn(s,1,1)*4, turn = hn(s,2,1) > .5 ? 1 : -1, first = hn(s,3,1)*6.28;
    for (let y=n.lo;y<=n.hi;y++){ const th = Math.max(.7, MO.thick(n, y)), [cx, cz] = MO.ax(n, y); for (let x=Math.floor(cx-th-2);x<=cx+th+2;x++) for (let z=Math.floor(cz-th-2);z<=cz+th+2;z++){ const dx = x-cx, dz = z-cz, d = Math.hypot(dx, dz), a = Math.atan2(dz, dx); if (d > th*1.25+.6) continue;
      let rim = th*(1 + .1*Math.sin(2*a+first+y*.05) + .16*(SET.vein(Math.round(a*3.2)+20, Math.round(y/3), s%9+3, 2.2)-.5)); const band = (((y + turn*a/6.283*pitch)/pitch)%1+1)%1, groove = band < .2; if (groove) rim -= Math.min(1.3, th*.24); if (d > rim) continue;
      X.put(x, y, z, groove || y < n.lo+5+6*hn(x>>1, z>>1, s%7) || d < rim-2.5 ? 'void_slate' : 'end_stone'); } } },
  skin(X, x, y, z){ x = Math.round(x); y = Math.round(y); z = Math.round(z); if (!X.has(x, y, z)) X.put(x, y, z, hn(x, y+z, 5) > .7 ? 'dragon_slough_1' : 'dragon_slough'); },
  hang(X, x, y, z, n){ x = Math.round(x); y = Math.round(y); z = Math.round(z); for (let k=1;k<=n;k++){ if (X.has(x, y-k, z)) return; X.put(x, y-k, z, k === n ? 'slough_tatters_tip' : 'slough_tatters'); } },
  // the skin round a needle at its collar: a ledge to walk round it on
  collar(X, n, wide=2){ const y = n.collar, [cx, cz] = MO.ax(n, y), th = MO.thick(n, y); for (let x=Math.floor(cx-th-5);x<=cx+th+5;x++) for (let z=Math.floor(cz-th-5);z<=cz+th+5;z++){ const d = Math.hypot(x-cx, z-cz), a = Math.atan2(z-cz, x-cx), e = th + wide + .9*Math.sin(a*3+n.seed) + .5*Math.sin(a*5+n.seed*2); if (d > e) continue; MO.skin(X, x, y, z); if (d > e-1.1 && hn(x, z, 7) > .62) MO.hang(X, x, y, z, 1+(hn(x, z, 8)*3|0)); } },
  // a skin slung between two collars: gathered at its ends, broad and sagging in the middle, its edges curling up
  swag(X, a, b, sd=1, wd=2.2){ const [ax, az] = MO.ax(a, a.collar), [bx, bz] = MO.ax(b, b.collar), L = Math.hypot(bx-ax, bz-az), ux = (bx-ax)/L, uz = (bz-az)/L, s0 = MO.thick(a, a.collar)+1, run = L - s0 - MO.thick(b, b.collar) - 1, sag = Math.min(run*.12, Math.max(0, .8*run-Math.abs(b.collar-a.collar))/4);
    for (let g=0;g<=run;g+=.5) for (let o=-5;o<=5;o+=.5){ const t = g/run, half = 1.35 + wd*Math.sin(PI*t) + .8*(hn(g|0, o > 0 ? 1 : 2, sd)-.5); if (Math.abs(o) > half) continue; const q = Math.abs(o)/half, y = a.collar + (b.collar-a.collar)*t - sag*4*t*(1-t) + (Math.abs(o) > 1.5 ? 1.2*q*q : 0), x = ax+ux*(s0+g)-uz*o, z = az+uz*(s0+g)+ux*o; MO.skin(X, x, y, z); if (q > .8 && hn(Math.round(x), Math.round(z), 9) > .72) MO.hang(X, x, y, z, 1+(hn(x|0, z|0, 4)*4|0)); } },
  // torn sheets caught on a needle's upper half, streaming down the wind
  rag(X, n, top, len, drop, wx=.92, wz=.38){ const [ax, az] = MO.ax(n, top), th = MO.thick(n, top), ph = n.seed; for (let g=th*.6;g<th+len;g+=.45){ const t = Math.max(0, (g-th)/len), wv = t*2.2*Math.sin(g*.42+ph), fall = 3.5*t*t, deep = drop*(1-.65*t)*(.72+.56*hn(g/1.7|0, ph, 5)), x = ax+wx*g-wz*wv, z = az+wz*g+wx*wv; for (let k=0;k<=deep;k++) MO.skin(X, x, top-fall-k, z); if (hn(g|0, ph, 6) > .6) MO.hang(X, x, top-fall-Math.floor(deep), z, 1+(hn(g|0, ph, 7)*3|0)); } },
  // one dragon's whole hide wound up the great needle
  hide(X, n, turns, r0=3.1){ const N = turns*90; for (let i=0;i<=N;i++){ const u = i/N, a = u*turns*6.283+.9, y0 = n.collar + 2 + u*turns*10.6, r = r0*(u < .15 ? .6+u*2.6 : 1-.25*Math.max(0, u-.7)), th = MO.thick(n, y0), [cx, cz] = MO.ax(n, y0), out = th + r*.75; for (let v=0;v<6.28;v+=.28){ const d = out + Math.cos(v)*r, y = y0 + Math.sin(v)*r; if (d < MO.thick(n, y)-1) continue; MO.skin(X, cx+Math.cos(a)*d, y, cz+Math.sin(a)*d); if (Math.abs(v-4.7) < .2 && hn(i, 3, 3) > .75) MO.hang(X, cx+Math.cos(a)*d, y, cz+Math.sin(a)*d, 1+(hn(i,4,4)*4|0)); } } },
};
const N = {S:{x:0,z:0,lo:-30,hi:0,R:11.6,collar:0,stump:true,seed:7}, A:{x:-17,z:-7,lo:-27,hi:42,R:5.4,lx:.07,lz:-.02,collar:1,seed:12}, B:{x:17,z:-13,lo:-26,hi:47,R:5.8,lx:.08,lz:-.02,collar:-1,seed:23}, G:{x:1,z:-38,lo:-34,hi:66,R:8.4,lx:.04,lz:-.01,collar:3,seed:31},
  C:{x:-38,z:-26,lo:-24,hi:38,R:5,lx:.09,lz:-.03,collar:4,seed:44}, D:{x:39,z:-24,lo:-22,hi:44,R:5.2,lx:.1,lz:-.02,collar:1,seed:52}, E:{x:-22,z:21,lo:-28,hi:34,R:5,lx:.08,lz:0,collar:-2,seed:63}, F:{x:24,z:17,lo:-26,hi:39,R:5.2,lx:.08,lz:.02,collar:-3,seed:71}, H:{x:-8,z:46,lo:-24,hi:40,R:5,lx:.09,lz:0,collar:-1,seed:83}};
const moult = X => {
  for (const s of ['dragon_slough','dragon_slough_1']) W.bgeo(s).mat.depthWrite = true; // seen through a little, but never through one another
  air(X, {top:'#171b2c', haze:'#56637c', y:-44, pale:'#a9b4cc', deep:'#2a2350', glow:'#5a3f98', sun:[.6,.5], shine:.25, near:60, far:230});
  for (const k in N) MO.needle(X, N[k]);
  for (const k of ['A','B','G','C','D','E','F','H']) MO.collar(X, N[k], k === 'G' ? 2.6 : 1.8);
  for (const [a, b, s, w] of [['S','A',1,1.9],['S','B',2],['A','G',3],['B','G',4],['A','C',5],['B','D',6],['S','F',7],['A','E',8],['E','H',9]]) MO.swag(X, N[a], N[b], s, w);
  // what a dragon leaves where it sits: crumpled skin along the rim, the middle kept clear
  for (let x=-10;x<=10;x++) for (let z=-10;z<=10;z++){ const d = Math.hypot(x, z), a = Math.atan2(z, x); if (!X.has(x, 0, z) || X.cell(x, 0, z).startsWith('dragon')) continue; X.put(x, 0, z, d < 6 && SET.vein(x, z, 3, 3) > .62 ? 'void_slate' : 'end_stone'); if (d > 6.9 && Math.sin(a*2.5+1) > -.1 && !(z > 3 && Math.abs(x) < 6)) MO.skin(X, x, 1, z); }
  X.put(5, 1, -4, 'scale_pile'); X.put(-4, 1, -5, 'scale_pile');
  MO.hide(X, N.G, 3);
  MO.rag(X, N.A, 36, 13, 7); MO.rag(X, N.A, 27, 9, 5, .8, .6); MO.rag(X, N.B, 40, 14, 8); MO.rag(X, N.B, 29, 10, 5, .95, -.2); MO.rag(X, N.G, 58, 14, 7); MO.rag(X, N.C, 32, 12, 6); MO.rag(X, N.D, 37, 13, 7); MO.rag(X, N.E, 28, 11, 6); MO.rag(X, N.F, 33, 12, 6); MO.rag(X, N.H, 34, 12, 7);
  X.solid = (x, y, z) => { const c = X.cell(x, y, z); return c ? !/tatters|pile/.test(c) : x === -9 && y === 1 && z === -7; };
};

// ---------- how a Rasp gets about (rasp/Rasp.java): cell by cell over the face it lies on, over its edges and up whatever stands in the way ----------
const RS = {
  RUN:4.4, cell:p => [Math.round(p.x), Math.ceil(p.y-1e-6), Math.round(p.z)],
  // the first face met from a along way: {p, n}
  hit(X, a, way){ const v = way.clone().normalize(), p = a.clone(); let c = RS.cell(p); for (let i=0;i<4000;i++){ p.addScaledVector(v, .01); const q = RS.cell(p); if (q.join() === c.join()) continue; if (X.solid(...q)){ const n = V3(c[0]-q[0], c[1]-q[1], c[2]-q[2]); if (Math.abs(n.x)+Math.abs(n.y)+Math.abs(n.z) !== 1){ n.set(0,0,0); n.setComponent([0,1,2].reduce((m, k) => Math.abs(v.getComponent(k)) > Math.abs(v.getComponent(m)) ? k : m, 0), 1).multiply(v).normalize().multiplyScalar(-1); } const e = V3(q[0], q[1]-.5, q[2]).addScaledVector(n, .5); for (let k=0;k<3;k++) if (n.getComponent(k)) p.setComponent(k, e.getComponent(k)); return {p, n}; } c = q; } console.error('rasp: no face from', a.toArray().join()); return {p:a.clone(), n:UP.clone()}; },
  // a run from a face: ways [[way, blocks], ...], a way being a vector, or 'u' up, 'l'/'r' as seen from outside. Gives the line its belly follows, corners and all
  run(X, f, ways){ let p = f.p.clone(), n = f.n.clone(), d; const V = [{p:p.clone(), n:n.clone()}]; const put = () => V.push({p:p.clone(), n:n.clone()});
    for (const [w, len] of ways){ d = w.isVector3 ? w.clone() : w === 'u' ? UP.clone() : w === 'd' ? V3(0,-1,0) : UP.clone().cross(n).multiplyScalar(w === 'l' ? -1 : 1); if (Math.abs(d.dot(n)) > .5) d = n.y > .5 ? V3(0,0,-1) : UP.clone(); let left = len;
      while (left > 1e-4){ const k = [0,1,2].find(i => Math.abs(d.getComponent(i)) > .5), sg = d.getComponent(k), u = RS.cell(p.clone().addScaledVector(n, -.25)), o = RS.cell(p.clone().addScaledVector(n, .25)), edge = k === 1 ? (sg > 0 ? o[1] : o[1]-1) : o[k]+.5*sg, go = Math.max(0, (edge-p.getComponent(k))*sg), D = [0,0,0]; D[k] = sg;
        if (go >= left){ p.addScaledVector(d, left); left = 0; put(); break; } p.setComponent(k, edge); left -= go;
        if (X.solid(o[0]+D[0], o[1]+D[1], o[2]+D[2])){ put(); const m = d.clone().negate(); if (m.y < -.5) break; d = n; n = m; put(); p.addScaledVector(d, .001); }
        else if (!X.solid(u[0]+D[0], u[1]+D[1], u[2]+D[2])){ put(); if (d.y < -.5) break; const m = d; d = n.clone().negate(); n = m.clone(); put(); p.addScaledVector(d, .001); }
        else p.addScaledVector(d, .001); left -= .001; } }
    const L = [0]; for (let i=1;i<V.length;i++) L.push(L[i-1] + V[i].p.distanceTo(V[i-1].p)); return {V, L, len:L[L.length-1]}; },
  at(R, s){ const {V, L} = R, m = V.length-1; let i = 0; if (s <= 0){ while (i < m-1 && L[i+1] === 0) i++; const a = V[i], d = V[i+1].p.clone().sub(a.p).normalize(); return {p:a.p.clone().addScaledVector(d, s), n:a.n.clone()}; } if (s >= R.len){ i = m; while (i > 1 && L[i-1] === L[m]) i--; const a = V[i-1], d = V[m].p.clone().sub(a.p).normalize(); return {p:V[m].p.clone().addScaledVector(d, s-R.len), n:V[m].n.clone()}; }
    while (L[i+1] < s) i++; const a = V[i], b = V[i+1], u = (s-L[i])/Math.max(1e-6, L[i+1]-L[i]); return {p:a.p.clone().lerp(b.p, u), n:a.n.clone()}; },
  // how its body lies on that line at s: on its feet, fore and hind, lifted over a corner between them
  lie(R, s){ const F = RS.at(R, s+.27), B = RS.at(R, s-.23), M = RS.at(R, s), f = F.p.clone().sub(B.p); if (f.length() < .05) f.copy(RS.at(R, s+.6).p.sub(RS.at(R, s-.05).p)); f.normalize(); const n = V3(); for (let k=-3;k<=3;k++) n.addScaledVector(RS.at(R, s+k*.1).n, 1); n.addScaledVector(f, -n.dot(f)).normalize(); const p = F.p.clone().lerp(B.p, .46), up = M.p.clone().sub(p).dot(n); if (up > .02) p.addScaledVector(n, up); return {p, n, f}; },
  // a glide (Holds.curve): out from where it lay and down at first, up into its place at the end. a, b: {p, n, f}
  glide(a, b, o={}){ const A = a.p.clone().addScaledVector(a.n, .24), E = b.p.clone(), d = A.distanceTo(E), k = Math.min(5, d*.35), flat = Math.abs(b.n.y) < .5, P1 = A.clone().addScaledVector(a.n, k).add(V3(0, -k*.3, 0)), P2 = E.clone().addScaledVector(b.n, k).add(V3(0, flat ? -k*.5 : 0, 0)), L = d*1.12, dt = .02, U = [0]; if (o.via) P1.add(o.via); let g = 0; while (g < L){ g += 11*(o.sp || 1)*(.6 + .8*Math.min(1, g/L*2))*dt; U.push(Math.min(1, g/L)); } const G = {a, b, T:(U.length-1)*dt, live:o.live};
    G.at = t => { const i = cl(t/dt, 0, U.length-1), j = Math.min(U.length-2, i|0), u = lerp(U[j], U[j+1], i-j), v = 1-u, e = G.live ? G.live().p : E, c = G.live ? P2.clone().add(e).sub(E) : P2; return A.clone().multiplyScalar(v*v*v).addScaledVector(P1, 3*v*v*u).addScaledVector(c, 3*v*u*u).addScaledVector(e, u*u*u); }; return G; },
  // a landing place: on face h, its head up a wall or the way it came
  // a flight along keys [t, x, y, z] to a place; and a scramble straight onto somebody
  along(a, K, b){ const T = K[K.length-1][0]; return {a, b, T, at:t => line(K, cl(t, 0, T))}; },
  hop(a, live, T, h=.6, side=V3()){ return {a, live, get b(){ return live(); }, T, at:t => { const u = cl(t/T), k = Math.sin(PI*u); return a.p.clone().lerp(live().p, ss(u)).add(side.clone().multiplyScalar(k)).add(V3(0, k*h, 0)); }}; },
  spot(h, way){ const f = (way || (Math.abs(h.n.y) < .5 ? UP : V3(0,0,1))).clone(); f.addScaledVector(h.n, -f.dot(h.n)).normalize(); return {p:h.p.clone(), n:h.n.clone(), f}; },
  q(up, f){ const u = up.clone().normalize(), z = f.clone().addScaledVector(u, -f.dot(u)).normalize(), x = u.clone().cross(z); return new TH.Quaternion().setFromRotationMatrix(new TH.Matrix4().makeBasis(x, u, z)); },
  // play(A, X, t, T): T = [[t0, 'lie', place, clips], [t0, 'run', R, s0], [t0, 'glide', G], ...]; clips [[after, clip, speed], ...]
  play(A, X, t, T, o={}){ let i = 0; while (i+1 < T.length && T[i+1][0] <= t) i++; const [t0, w, q, z] = T[i], u = t-t0; let p, Q, R, s; A.onWall = A.still = true; A.g.scale.setScalar(o.s || 1);
    if (w === 'glide'){ p = q.at(u); const v = q.at(u+.04).sub(q.at(u-.04)), h = V3(v.x, 0, v.z), v2 = q.at(u+.3).sub(q.at(u+.22)), bank = cl(ang(Math.atan2(v2.x, v2.z)-Math.atan2(v.x, v.z))*-.9, -.6, .6); if (h.length() < .01) h.copy(q.a.n).setY(0); h.normalize().multiplyScalar(1).setY(cl(v.y/Math.max(.05, Math.hypot(v.x, v.z)), -.7, .7)*.45); const side = V3(h.z,0,-h.x).normalize();
      Q = RS.q(V3(0,1,0).addScaledVector(side, -Math.sin(bank)), h); const b = q.live ? q.live() : q.b, e0 = 1-ss(cl(u/.2)), e1 = ss(cl((u-q.T+.13)/.24)); if (e0 > 0) Q.slerp(RS.q(q.a.n, q.a.f), e0); if (e1 > 0) Q.slerp(RS.q(b.n, b.f), e1); p.add(V3(0,-.1,0).multiplyScalar((1-e0)*(1-e1))); if (e0 > 0) p.addScaledVector(q.a.n, -.24*e0); p.lerp(b.p, u > q.T ? 1 : 0); }
    else if (w === 'run'){ R = q; s = Math.min(q.len, (z || 0) + RS.RUN*(o.k || 1)*Math.max(0, u-.03)); const l = RS.lie(q, s); p = l.p; Q = RS.q(l.n, l.f); }
    else { const l = q.R ? (R = q.R, s = q.s, RS.lie(q.R, q.s)) : typeof q === 'function' ? q() : q; p = l.p; Q = RS.q(l.n, l.f); const g = T[i-1]; if (g && g[1] === 'glide' && u < .12) Q.slerp(RS.q(V3(0,1,0), g[2].at(g[2].T).sub(g[2].at(g[2].T-.1)).setY(0)), 0); }
    A.g.position.copy(p); A.g.quaternion.copy(Q); A.mode = w; A.up = UP.clone().applyQuaternion(Q); A.fw = V3(0,0,1).applyQuaternion(Q); A.mid = p.clone().addScaledVector(A.up, .16);
    const C = []; T.forEach(([a, k, q2, z2], j) => { const end = j+1 < T.length ? T[j+1][0] : 1e9; if (k === 'run') C.push([a, 'scuttle', o.k || 1]); else if (k === 'glide'){ C.push([a, 'leap']); if (q2.T > .45) C.push([a+.42, 'glide']); } else { const prev = T[j-1]; let c = z2 || [[0,'cling']]; if (prev && prev[1] === 'glide'){ C.push([a, 'land']); c = c.map((e, m) => m ? e : [Math.max(.55, e[0]), ...e.slice(1)]); } for (const [d, n, sp, off] of c) if (a+d < end) C.push([a+d, n, sp || 1, off || 0]); } }); A.seq2(C, t, o.bl || .14);
    // the tail follows the line its body took, over edges and round corners, a little loose
    if (A.ready){ A.g.updateMatrixWorld(true); const land = T[i-1] && T[i-1][1] === 'glide' && w === 'lie' ? .5*Math.exp(-6*u)*Math.sin(u*20) : w === 'glide' ? .3*Math.sin(u*9)*Math.exp(-u*3) : 0;
      for (let k=1;k<=4;k++){ const b = A.bone('tail_'+k); if (!b) break; if (R){ const g = RS.at(R, s - .3 - .21*k), to = b.parent.worldToLocal(g.p.addScaledVector(g.n, .1+.0*k)).sub(b.position), ry = cl(Math.atan2(to.x, to.z), -.8, .8), rx = cl(-Math.atan2(to.y, Math.hypot(to.x, to.z)), -.9, 1.0); b.rotation.y = b.rotation.y*.6 + ry; b.rotation.x = b.rotation.x*.4 + rx; } b.rotation.x += land*(k*.25); if (q && w === 'lie' && q.droop) b.rotation.x += q.droop; b.rotation.y += .05*Math.sin(t*2.1 - k*.8 + (A.sd || 0)); b.updateMatrixWorld(true); } }
    return p; },
  // its gaze, neck and head together; k how much
  look(A, at, k=1){ if (!A.ready || k <= 0 || !at) return; A.g.updateMatrixWorld(true); const h = A.bone('head'), n = A.bone('neck'), d = A.bone('body').worldToLocal(at.clone()).sub(V3(0,1,-5)), y = cl(Math.atan2(-d.x, -d.z), -1.5, 1.5)*k, p = cl(Math.atan2(d.y, Math.hypot(d.x, d.z)), -.6, .9)*k; n.rotation.y += y*.4; h.rotation.y += y*.45; n.rotation.x += p*.4; h.rotation.x += p*.45; },
  // a run as cues: its feet
  feet:(t0, len, v=.45, k=1) => { const out = []; for (let t=t0+.1, i=0; t<t0+len/RS.RUN/k; t+=.2/k, i++) out.push([+t.toFixed(2), X => X.snd('rasp/step', v, .92+.16*hn(i, t0*10|0, 3))]); return out; },
  puff:(X, p, n, k=8) => { X.emit('poof', p.clone().addScaledVector(n, .1), {n:k, r:.25, v:n.clone().multiplyScalar(.7).toArray(), sp:.9, size:.2, life:.6, col:'#d9d3a8', add:false, op:.55, grow:.6}); },
  flakes:(X, p, k=6, o={}) => X.emit('slough_flake', p, {n:k, r:o.r ?? .3, v:o.v || [.5,.5,.2], sp:o.sp ?? .7, g:o.g ?? .5, drag:.8, life:o.life || 2.2, size:o.size || .16, add:false, op:.95}),
};

// ---------- the Veilwing that comes to rub: along keys, sat to a heading where it lands ----------
const SV = window.TR.SV, VW = {S:.8,
  // where a Rasp lies on it (Rasp.lieOn): across its spine, one behind the other and facing opposite ways; i 0 or 1
  back(D, i, creep=0){ if (!D.ready) return {p:D.g.position.clone(), n:UP.clone(), f:V3(1,0,0), droop:.3}; const b = D.bone(i ? 'body' : 'chest'), q = new TH.Quaternion(), s = i ? -1 : 1; b.getWorldQuaternion(q); return {p:b.localToWorld(i ? V3(0,8.0,-1+creep*8) : V3(0,10.1,0+creep*8)), n:UP.clone().applyQuaternion(q), f:V3(s*.94,0,-.34*s).applyQuaternion(q), droop:.26}; },
};
const rub = (X, D, t, rate=9) => X.pour('rub', rate, n => { if (!D.ready) return; for (let i=0;i<n;i++){ const b = D.bone(['chest','body','hips','wing_arm_left','wing_arm_right'][Math.random()*5|0]), p = b.getWorldPosition(V3()); RS.flakes(X, p.add(V3((Math.random()-.5)*2.4, (Math.random()-.2)*1.4, (Math.random()-.5)*2.4)), 1, {r:.2, life:3}); } });
// the wind that streams the rags carries dry flakes through every shot
const wind = X => X.pour('air', 5, n => { const c = X.eye || V3(0,4,8); for (let i=0;i<n;i++) X.emit('slough_flake', c.clone().add(V3(-7+(Math.random()-.5)*8, (Math.random()-.3)*6, (Math.random()-.5)*9)), {n:1, r:0, v:[2.4,-.15,.9], sp:.5, drag:0, life:4, size:.11, add:false, op:.9}); });
const quiet = X => { for (const m of X.loose || []) m.visible = false; for (const A of X.mobs){ A.hurt(0); A.fade(1); } };
const loose = (X, m) => { (X.loose = X.loose || []).push(m); m.visible = false; X.s.add(m); return m; };
// the gap in the rim fills again, block by block, from t0 on; and every block of skin is back in its place
const skins = (X, t, t0) => { X.cut.visible = true; X.gap.forEach((m, i) => { const u = t-t0-i*.09; m.visible = u > 0; m.scale.setScalar(u < .25 ? Math.max(.01, 1.12*Math.sin(cl(u/.25)*1.9)) : 1); }); };
// every place and run is found on the stand itself, once
const plan = (X, k, f) => (X.pl = X.pl || {})[k] || (X.pl[k] = f());

const LOOK = {...AIR, biome:'moult', cave:true, hazeK:1, haze:'#56637c', top:'#171b2c', fog:[34,190], amb:.36, ambCol:'#c4cbf0', skyCol:'#9fb0e8', bounce:'#7a7068', key:.56, keyCol:'#ffe7c8', keyAt:[16,24,18], shadow:17, far:80, rim:.62, rimCol:'#a9b8ff', fill:.24, fillCol:'#d8d4ff', bloom:.85, expo:1.12, moteN:60, motes:24, moteSize:2, lift:'#0c0e22', tint:'#fff2ee', flat:.06};

// ---------- the player: on foot, crouched, wings folded or spread, and a Rasp on his back ----------
const PL = {
  kit(X){ const P = X.P, r = TH.MathUtils.degToRad; if (P.kit) return; P.kit = true; P.g.rotation.order = 'YXZ';
    const w = W.mobG('elytra', {clip:'glide'}); w.userData.after = M => { const k = X.fold ?? 1; for (const [n, s] of [['left_wing',-1],['right_wing',1]]){ const b = M.bones[n].rotation; b.set(lerp(b.x, -r(15), k), lerp(b.y, 0, k), lerp(b.z, s*r(15), k)); } }; P.g.add(w); X.wings = w;
    X.sw = P.hold('sword', .05); X.sl = X.blk('dragon_slough', 0, -.7, .14, {g:P.parts.right_arm, s:.3}); X.item = loose(X, X.blk('dragon_slough', 0, 0, 0, {s:.3})); X.item.castShadow = X.sl.castShadow = true;
    // the Rasp is laid on his back once he has been drawn, so it goes with every sway of him
    X.fresh.push({back(){}, draw(){ if (X.P.g.visible && X.wings.visible) X.wings.userData.anim(X.t); const A = X.rider; if (!A || !A.g.visible) return; const l = PL.back(X); A.g.position.copy(l.p); A.g.quaternion.copy(RS.q(l.n, l.f)); A.g.updateMatrixWorld(true); A.mid = l.p.clone().addScaledVector(l.n, .16); }}); },
  // where it lies on him (Holds.onBack): belly to his spine, or to the wings folded over it, head up
  back(X){ const b = X.P.parts.body, q = new TH.Quaternion(); X.P.g.updateMatrixWorld(true); b.getWorldQuaternion(q); const w = (X.wings.visible ? .24 : 0)*(X.fold ?? 1); return {p:b.localToWorld(V3(0,lerp(-.4,-.5,X.fold ?? 1),-.3-.42*w)), n:V3(0,Math.sin(w),-Math.cos(w)).applyQuaternion(q), f:V3(0,Math.cos(w),Math.sin(w)).applyQuaternion(q)}; },
  reset(X, o={}){ const P = X.P; PL.kit(X); P.g.visible = true; P.g.rotation.x = P.g.rotation.z = 0; P.glide = false; P.sneak = 0; X.fold = 1; X.wings.visible = !!o.wings; X.sw.visible = !!o.sword; X.sl.visible = !!o.slough; X.sl.scale.setScalar(.3); X.rider = null; P.parts.body.material.color.setRGB(.8,.8,.82); },
  // walks along keys [t, x, y, z]; stands on whatever is there
  go(X, K, t, face){ const P = X.P, p = P.path(K, t), a = P.g.rotation.y; let y = -9; for (let k=9;k>-9;k--) if (X.solid(Math.round(p.x), k, Math.round(p.z))){ y = k; break; } P.gy = X.dt === 0 || P.gy === undefined || Math.abs(P.gy-y) > 2 ? y : lerp(P.gy, y, 1-Math.exp(-X.dt*14)); P.g.position.y = P.gy; const v = kf(K, t+.1).sub(kf(K, t-.1)).setY(0).length()/.2; let w = a; if (v < .3){ w = face ? yaw(p, face) : P.yw || 0; } P.yw = X.dt === 0 || P.yw === undefined ? w : P.yw + ang(w-P.yw)*(1-Math.exp(-X.dt*9)); P.g.rotation.y = P.yw; X.pc = P.g.position.clone().add(V3(0,1.3,0)); X.ph = P.g.position.clone().add(V3(0,1.62,0)); return p; },
  steps:(t0, t1, n='slough', v=.5) => { const out = []; for (let t=t0, i=0;t<t1;t+=.36, i++) out.push([+t.toFixed(2), n === 'slough' ? X => X.snd('dragon_slough/step', v, .95+.1*hn(i,1,1)) : X => X.snd('the_first/step', v*.8, 1.25+.1*hn(i,1,1))]); return out; },
  reach(P, k, up=0){ const a = P.parts.right_arm; a.rotation.set(lerp(a.rotation.x, -1.35-up, k), lerp(a.rotation.y, -.12, k), lerp(a.rotation.z, 0, k)); },
};
const start = (X, who) => { quiet(X); wind(X); skins(X, 99, 0); X.tl.intensity = 0; X.fill.intensity = .3; for (const A of X.mobs) A.g.visible = who.includes(A); X.P.g.visible = false; X.rider = null; };

// ---------- two of them, on rock and on skin ----------
const LIVE = {dur:10, uses:X => [X.A, X.B],
  upd(t, X){ const {A, B} = X; start(X, [A, B]); const a0 = {p:V3(-10.6,1,-3.75), n:UP, f:V3(.12,0,-1).normalize()}, E = V3(1,0,0),
      down = plan(X, 'Lb', () => RS.run(X, {p:V3(-10.5,5.2,-7.05), n:E}, [['d',3.6],[V3(0,0,1),3.1]])), T1 = 3.0+down.len/4.4,
      ra = plan(X, 'La', () => RS.run(X, {p:V3(-10.6,1,-3.75), n:UP}, [[E,8.4]])), rb = plan(X, 'Lc', () => RS.run(X, RS.at(down, down.len), [[E,7.4],[V3(0,0,1),1.2]]));
    RS.play(A, X, t, [[0,'lie',a0,[[0,'cling',1,1],[1.4,'cling_fan',1.3],[4.5,'cling_lick',1.2]]],[6.2,'run',ra],[6.2+ra.len/4.4,'lie',{R:ra, s:ra.len},[[0,'cling'],[.3,'cling_look',1.3]]]]);
    RS.play(B, X, t, [[0,'lie',{R:down, s:0},[[0,'cling_bob',1.3,.3],[2.4,'cling']]],[3.0,'run',down],[T1,'lie',{R:down, s:down.len},[[0,'cling'],[.5,'cling_bob',1.4]]],[6.5,'run',rb],[6.5+rb.len/4.4,'lie',{R:rb, s:rb.len},[[0,'cling'],[.4,'cling_fan',1.5]]]]);
    RS.look(A, B.mid, t < 6.1 ? .75 : .6*seg(t,8.7,9.1)); RS.look(B, A.mid, t < 3 ? .6 : t > T1 && t < 6.4 ? .6 : t > 8.7 ? .6*seg(t,8.7,9) : 0); },
  shots:film([
    [0, {at:(X,t,u) => V3(-7.7-u*.15,1.75,-2.7-u*.1), on:X => X.A.mid.clone().lerp(X.B.mid,.38).add(V3(.25,0,0)), fov:70, fov2:66, focus:(X,t) => X.B.mid.clone().lerp(X.A.mid, seg(t,1.2,1.6))}],
    [2.85, {at:(X,t,u) => V3(-7.7+u*.2,3.1-u*.7,-4.4), on:X => X.B.mid.clone(), fov:46, follow:14, hand:1.4, dof:.5}],
    [4.45, {at:(X,t,u) => V3(-8.9,1.42,-4.0-u*.15), on:X => V3(-10.6,1.2,-4.75), fov:46, hand:.7, dof:.9}],
    [6.1, {at:(X,t,u) => V3(-5.6+u*.7,3.3-u*.5,-1.2), on:X => X.A.mid.clone().lerp(X.B.mid,.4), fov:52, follow:8, hand:1.6, dof:.4}],
    [8.2, {at:(X,t,u) => X.A.mid.clone().add(V3(1.6-u*.1,.35,.9)), on:X => X.A.mid.clone().lerp(X.B.mid,.45), fov:50, follow:8, hand:.9, dof:.5}]]),
  caps:[[.4,'On rock or on skin, it lies still a while,'],[2.9,'and then it is off again.'],[4.7,'They come in twos and threes.'],[7.4,'']],
  cues:[[.5,X => X.snd('rasp/ambient',.7,1.1)],[1.6,X => X.snd('rasp/fidget',.7)],...RS.feet(3.0, 7, .7),[4.75,X => X.snd('rasp/murmur',.8)],[5.4,X => X.snd('rasp/ambient',.8,.95)],...RS.feet(6.2, 10, .7),...RS.feet(6.5, 9, .5),[9.1,X => X.snd('rasp/ambient',.6,1.08)]]};

// ---------- in company: they show off, play tag, doze, watch a dragon over, and one goes along with a Skyray (rasp/RaspCompany) ----------
const RAY = [[21.4,-19,5.2,3],[23.0,-6,6.6,1],[24.4,6,7.2,-2.4],[25.6,14.2,7.3,-4.6],[26.9,23.5,7.4,-.5],[27.9,30,7.6,8],[29.2,31,8,22.5],[30.5,29.6,9,36],[33,24,12,60]], SHOW2 = 13.4, SKY = 18.0, UPON = 21.6;
const COMPANY = {dur:31.9, uses:X => [X.A, X.B, X.D],
  set(X){ X.rays = [1.35,1.1,1].map(s => X.mob('skyray', {s})); },
  upd(t, X){ const {A, B, D} = X, E = V3(1,0,0), O = V3(0,0,-1); start(X, [A, B]); X.R0 = X.rays[0];
    // turned on the spot
    const spin = (p, f0, f1, a, d=.22) => () => { const k = seg(t, a, a+d), y0 = Math.atan2(f0.x, f0.z), y = y0 + ang(Math.atan2(f1.x, f1.z)-y0)*k; return {p, n:UP, f:V3(Math.sin(y),0,Math.cos(y))}; };
    if (t < SHOW2){ const a0 = V3(-1.0,0,2.6), b0 = V3(.7,0,2.6), W = V3(-1,0,0), rb = plan(X, 'Pb', () => RS.run(X, {p:b0, n:UP}, [[O,2.6],[E,3.55]])), ra = plan(X, 'Pa', () => RS.run(X, {p:a0, n:UP}, [[E,1.7],[O,2.6],[E,2.3]])), a1 = RS.at(ra, ra.len).p, b1 = RS.at(rb, rb.len).p, ra2 = plan(X, 'Pc', () => RS.run(X, {p:a1.clone(), n:UP}, [[V3(0,0,1),2.8],[W,4.4]])), rb2 = plan(X, 'Pd', () => RS.run(X, {p:b1.clone(), n:UP}, [[W,.9],[V3(0,0,1),2.8],[W,2.7]]));
      const BOLT = 7.15, TAG = 7.5+ra.len/4.4, B2 = TAG+.75, C2 = TAG+1.05, e2 = B2+ra2.len/4.4, f2 = C2+rb2.len/4.4;
      RS.play(A, X, t, [[0,'lie',{p:a0,n:UP,f:E},[[0,'cling'],[.5,'display'],[2.9,'cling'],[4.9,'display'],[7.3,'cling']]],[7.5,'run',ra],[TAG,'lie',spin(a1, E, V3(0,0,1), B2-.25),[[0,'cling']]],[B2,'run',ra2],[e2,'lie',spin(RS.at(ra2,ra2.len).p, W, E, e2+.1),[[0,'cling'],[.6,'cling_bob',1.2]]]]);
      RS.play(B, X, t, [[0,'lie',spin(b0, W, O, BOLT-.25),[[0,'cling'],[2.8,'display'],[5.2,'cling'],[5.5,'display',1.1]]],[BOLT,'run',rb],[BOLT+rb.len/4.4,'lie',spin(b1, E, W, TAG+.35),[[0,'cling'],[TAG-BOLT-rb.len/4.4,'startle',1.1]]],[C2,'run',rb2],[f2,'lie',{R:rb2,s:rb2.len},[[0,'cling'],[.3,'cling_fan',1.4]]]]);
      RS.look(A, B.mid, t < .5 || t > 2.95 && t < 4.8 ? .5 : 0); RS.look(B, A.mid, t < 2.7 ? .5 : 0); X.tag = TAG;
    } else if (t < UPON){ const a = {p:V3(-2.4,0,3.0), n:UP, f:V3(.96,0,.28)}, b0 = V3(-4.6,0,2.2), rb = plan(X, 'Pe', () => RS.run(X, {p:b0, n:UP}, [[E,2.15]])), T1 = SHOW2+.35+rb.len/4.4, bb = {p:RS.at(rb,rb.len).p, n:UP, f:V3(.99,0,.1)}; // dozing, side by side; then one of them awake
      RS.play(A, X, t, [[SHOW2-1,'lie',a,[[0,'doze',1,.6]]]], {bl:.4}); RS.play(B, X, t, [[SHOW2-1,'lie',{R:rb,s:0},[[0,'cling']]],[SHOW2+.35,'run',rb],[T1,'lie',bb,[[0,'cling'],[.7,'doze'],[SKY-T1+.35,'look_up'],[SKY-T1+2.5,'cling']]]], {bl:t > T1+.5 && t < SKY ? .6 : .16});
      if (t < SKY && t > T1+.9) X.pour('zz', .8, n => X.emit('poof', A.mid.clone().addScaledVector(A.fw,.5), {n, r:.05, v:[.05,.35,0], sp:.05, size:.12, life:1.4, col:'#e8ecff', add:false, op:.35, grow:1}));
      if (t > SKY-.9){ D.g.visible = true; SV.fly(D, t, {id:'co', s:VW.S, K:[[SKY-.9,2,13,-44],[SKY+.4,3.5,9,-19],[SKY+1.3,1.5,8.2,-5],[SKY+2.2,-4,10,9],[SKY+4.4,-20,20,40]], st:[[SKY-.9,'FLY']]}); }
    } else { B.g.visible = false; // a Skyray comes by under it; it is on its back and away
      const at = u => line(RAY, u), dirAt = u => at(u+.12).sub(at(u-.12)).normalize(), ride = u => { const d = dirAt(u), d2 = dirAt(u+.35), roll = cl(ang(Math.atan2(d2.x,d2.z)-Math.atan2(d.x,d.z))*-1.6, -.5, .5), side = V3(d.z,0,-d.x).normalize(), n = side.clone().cross(d).multiplyScalar(-1); if (n.y < 0) n.negate(); n.multiplyScalar(Math.cos(roll)).addScaledVector(side, -Math.sin(roll)).normalize(); return {d, n, p:at(u).add(V3(0,.07*Math.sin(u*3.1),0))}; };
      X.rays.forEach((r, i) => { const u = t - [0,.38,.62][i], q = ride(u); r.g.visible = true; r.still = true; r.g.rotation.order = 'XYZ'; r.g.position.copy(q.p).addScaledVector(V3(q.d.z,0,-q.d.x).normalize(), [0,1.7,-1.5][i]).add(V3(0,[0,.3,-.5][i],0)); r.g.quaternion.copy(RS.q(q.n, q.d)); r.seq2([[UPON-1,'swim',1.1,i*.4],[24.4+i*.2,'glide'],[25.4+i*.3,'swim',1.1,i*.3]], t); });
      const back = () => { const q = ride(t); return {p:q.p.clone().addScaledVector(q.n, X.rh ?? .3).addScaledVector(q.d, .05), n:q.n, f:q.d}; }, w0 = plan(X, 'Pw', () => RS.spot(RS.hit(X, V3(15,8.5,20), V3(0,0,-1)), V3(.4,1,0))), ON = 24.75;
      const g = plan(X, 'Pg', () => { const e = ride(ON+1.0); return RS.glide(w0, {p:e.p, n:e.n, f:e.d}, {live:back}); }), OFF = 29.0, h = plan(X, 'Ph', () => RS.spot(RS.hit(X, V3(23,5.2,34), V3(0,0,-1)))), k = plan(X, 'Pk', () => { const e = ride(OFF); return RS.glide({p:e.p.clone().addScaledVector(e.n,.3), n:e.n, f:e.d}, h, {via:V3(0,.8,1.6)}); });
      RS.play(A, X, t, [[UPON-1,'lie',w0,[[0,'cling_look',1.2,.4]]],[ON,'glide',g],[ON+g.T,'lie',back,[[0,'ride_glide']]],[OFF,'glide',k],[OFF+k.T,'lie',h,[[0,'cling'],[.7,'cling_look',1.2]]]], {bl:.2}); RS.look(A, X.R0.g.position, t < ON ? .8*seg(t,UPON+.4,UPON+1.0) : 0); X.on = ON+g.T; X.off = OFF+k.T; X.rp = X.R0.g.position.clone(); X.rf = dirAt(t); X.rs = V3(X.rf.z,0,-X.rf.x).normalize(); } },
  shots:film([
    [0, {at:(X,t,u) => V3(-.2+u*.1,.55,5.0-u*.25), on:X => V3(-.15,.24,2.6), fov:48, fov2:45, hand:.7, dof:.5}],
    [2.75, {at:(X,t,u) => V3(-1.55-u*.1,.5,3.75), on:X => X.B.mid.clone().lerp(X.A.mid,.3).add(V3(0,.06,0)), fov:48, hand:.7, dof:.6, focus:X => X.B.mid}],
    [4.85, {at:(X,t,u) => V3(-.1,.6,4.75), on:X => X.A.mid.clone().lerp(X.B.mid,.5).add(V3(0,.04,0)), fov:50, follow:4, hand:.8, dof:.4}],
    [7.05, {at:(X,t,u) => V3(-1.4+u*.8,1.7,5.6-u*.6), on:X => X.A.mid.clone().lerp(X.B.mid,.5), fov:56, fov2:50, follow:9, hand:1.8, dof:.35}],
    [9.0, {at:(X,t,u) => V3(1.6,.75,-1.9+u*.2), on:X => X.A.mid.clone().lerp(X.B.mid,.5).add(V3(0,.05,0)), fov:54, follow:9, hand:1.6, dof:.4}],
    [10.6, {at:(X,t,u) => V3(-.6,1.3,5.4), on:X => X.A.mid.clone().lerp(X.B.mid,.45), fov:54, fov2:46, follow:9, hand:1.4, dof:.4}],
    [SHOW2, {at:(X,t,u) => V3(-1.1+u*.2,.95-u*.15,4.6-u*.2), on:X => V3(-2.4,.12,2.62), fov:46, fov2:40, hand:.6, dof:.6}],
    [SKY-.45, {at:(X,t,u) => V3(-3.6,.42,3.75), on:(X,t) => V3(-2.55,.7+.35*seg(t,SKY+.4,SKY+1.2),2.2), fov:72, fov2:80, hand:1.2, dof:.12}],
    [SKY+1.55, {at:(X,t,u) => V3(-1.15,.42,3.3), on:X => X.B.mid.clone().lerp(X.A.mid,.3).add(V3(.05,.06,0)), fov:44, hand:.6, dof:.7, focus:X => X.B.mid}],
    [UPON, {at:(X,t,u) => V3(16.75-u*.2,9.0,-7.1), on:X => V3(15,8.5,-8.4).add(X.rp.clone().sub(V3(15,8.5,-8.4)).normalize().multiplyScalar(1.1)), fov:64, fov2:58, follow:9, hand:1.6, dof:.35, focus:(X,t) => X.rp.clone().lerp(X.A.mid,seg(t,22.4,23))}],
    [24.6, {at:(X,t,u) => V3(14.2+u*3,9.3,.6), on:X => X.A.mid.clone().lerp(X.rp,.45), fov:66, fov2:58, follow:14, hand:2, dof:.35}],
    [26.0, {at:X => X.rp.clone().addScaledVector(X.rf,1.9).addScaledVector(X.rs,1.7).add(V3(0,1.0,0)), on:X => X.A.mid.clone(), fov:52, fov2:48, follow:40, hand:2, dof:.45}],
    [28.5, {at:(X,t,u) => V3(26.2-u*2,6.9,28.4-u*1.4), on:X => X.A.mid, fov:58, fov2:40, follow:12, hand:1.6, dof:.4}]]),
  caps:[[.4,'Two of them show off, push-up for push-up.'],[5.4,''],[7.1,'One has had enough, and bolts.'],[9.0,'Caught: now it is the other way round.'],[12.6,''],[14.0,'Two may doze side by side.'],[17.8,'A dragon goes over, and one keeps an eye on it.'],[21.2,''],[22.4,'Now and then one leaps on a Skyray'],[25.6,'and lets itself be carried'],[28.8,'until there is a hold to glide to.'],[31.5,'']],
  cues:[...[[.5,1.15],[2.8,1.08],[4.9,1.15],[5.5,1.1]].map(([k,p]) => [k, X => X.snd('rasp/ambient',.8,p)]),[7.15,X => X.snd('rasp/startle',.5,1.1)],...RS.feet(7.15, 5.8, .7),...RS.feet(7.5, 6.6, .6),[9.02,X => { X.snd('rasp/startle',.5,1.2); RS.puff(X, X.B.g.position, UP, 5); }],...RS.feet(9.8, 7.2, .7),...RS.feet(10.1, 6.4, .5),[12.3,X => X.snd('rasp/ambient',.6)],...RS.feet(13.75, 2.1, .4),[15.2,X => X.snd('rasp/murmur',.5,.85)],[16.6,X => X.snd('rasp/murmur',.4,.9)],
    [18.2,X => X.snd('sky_dragon/flap',.5)],[18.4,X => X.snd('rasp/shift',.5)],[19.3,X => X.snd('sky_dragon/flap',.7)],[20.2,X => X.snd('sky_dragon/murmur',.4)],[22.2,X => X.snd('skyray/ambient',.6)],[23.6,X => X.snd('skyray/ambient',.9,1.1)],[24.75,X => { X.snd('rasp/leap'); RS.puff(X, X.A.mid, V3(0,0,1)); }],[25.6,X => X.snd('rasp/land',.7)],[26.8,X => X.snd('skyray/ambient',.7,.95)],[29.0,X => X.snd('rasp/leap',.8)],[29.95,X => X.snd('rasp/land',.7)]]};

// ---------- walk up to them, or sneak; and what it does when its hold is cut away ----------
const WARY = {dur:13.8, uses:X => [X.A, X.B, X.C, X.P], slow:[[2.72,3.0,.45]],
  upd(t, X){ const {A, B, C, P} = X, two = t > 5.4; start(X, two ? [A] : [A, B, C]); PL.reset(X); const S0 = 2.1;
    if (!two){ const wall = (y, z, f) => RS.spot(RS.hit(X, V3(-7.5,y,z), V3(-1,0,0)), f), pa = plan(X, 'Wa', () => wall(3.3,-6.7)), pb = plan(X, 'Wb', () => wall(5.3,-8.1, V3(0,.3,1))), pc = plan(X, 'Wc', () => wall(6.4,-5.9, V3(0,-1,.2)));
      const ga = plan(X, 'WA', () => RS.glide(pa, RS.spot(RS.hit(X, V3(15,8.5,20), V3(0,0,-1))), {via:V3(0,1.6,1)})), gb = plan(X, 'WB', () => RS.glide(pb, RS.spot(RS.hit(X, V3(24,8,-2), V3(0,0,1))), {via:V3(1,1.5,0)})), gc = plan(X, 'WC', () => RS.glide(pc, RS.spot(RS.hit(X, V3(18,11.5,20), V3(0,0,-1))), {via:V3(0,2,2)}));
      for (const [M, p, g, k, c] of [[A,pa,ga,.5,'cling'],[B,pb,gb,.86,'cling_lick'],[C,pc,gc,1.25,'cling_bob']]){ RS.play(M, X, t, [[0,'lie',p,[[0,c],[S0,'startle']]],[S0+k,'glide',g],[S0+k+g.T,'lie',g.b]]); RS.look(M, X.ph, t < S0+k ? .7*seg(t,1.2,1.6) : 0); }
      PL.go(X, [[0,-.6,0,-3.6],[2.1,-6.7,0,-4.4],[2.4,-7.0,0,-4.5],[9,-7.0,0,-4.5]], t, V3(-11.5,3,-6.7)); P.look(t < 2.7 ? A.mid : A.mid, 1); const k = seg(t,2.55,2.75)*(1-seg(t,3.3,3.9)); P.parts.left_arm.rotation.x -= 1.5*k; P.g.rotation.x = -.12*k; X.cut.visible = true; }
    else { const H = {p:V3(-9,1,-7), n:UP, f:V3(.5,0,1).normalize()}, CUT = 10.35, wallB = plan(X, 'Wd', () => RS.spot(RS.hit(X, V3(-8.5,-2.4,-9), V3(-1,0,0)))), K = [[0,-9,1.1,-7],[.2,-8.9,.65,-7.6],[.6,-8.1,.1,-9.3],[1.0,-7.6,-.6,-11.1],[1.4,-8.8,-1.2,-12.6],[1.8,-10.6,-1.8,-12.0],[2.15,-11.1,-2.2,-10.4],[2.4,wallB.p.x,wallB.p.y,wallB.p.z]], g = plan(X, 'WD', () => RS.along(H, K, wallB));
      RS.play(A, X, t, [[5.4,'lie',H,[[0,'cling'],[1.0,'cling_look',1.1],[3.4,'cling_bob',1.2]]],[CUT,'glide',g],[CUT+g.T,'lie',wallB,[[0,'cling'],[.6,'cling_look',1.4]]]]); X.cut.visible = t < CUT; const sn = 1;
      PL.go(X, [[5.4,-4.6,0,-3.2],[7.9,-7.8,0,-5.0],[14.4,-7.8,0,-5.0]], t, t < CUT+.2 ? A.mid : A.mid); P.sneak = t < 11 ? 1 : 1-seg(t,11,11.4); X.ph.y -= .35*P.sneak; P.look(t < CUT ? V3(-9,1,-7) : A.mid); RS.look(A, X.ph, t < CUT ? .8*seg(t,6.2,6.8) : .5*seg(t,CUT+2.7,CUT+3.1)); PL.reach(P, seg(t,9.0,9.3)*(1-seg(t,10.5,10.9)), -.5); P.swing(t, 9.45, 1); P.swing(t, 9.8, 1); P.swing(t, 10.15, 1); } X.tl.intensity = 3*seg(t,12.6,12.9); },
  shots:film([
    [0, {at:(X,t,u) => V3(-9.9,3.9-u*.1,-8.3), on:X => X.ph.clone().lerp(X.A.mid,.5), fov:62, fov2:56, follow:5, hand:1.2, dof:.5, focus:(X,t) => X.A.mid.clone().lerp(X.ph, .6*seg(t,.5,1))}],
    [1.95, {at:(X,t,u) => V3(-10.35,3.45,-5.35), on:X => X.A.mid.clone().add(V3(0,.12,0)), fov:48, follow:20, hand:1.2, dof:.7}],
    [2.55, {at:(X,t,u) => V3(-4.9,1.0,-2.7), on:(X,t) => X.ph.clone().add(X.A.mid.clone().sub(X.ph).multiplyScalar(.45).clampLength(0,3.4)).add(V3(0,.5,0)), fov:66, fov2:72, follow:10, hand:2.2, dof:.3}],
    [5.4, {at:(X,t,u) => V3(-9.35+u*.1,1.5,-8.55), on:X => X.A.mid.clone().lerp(X.ph,.45), fov:58, fov2:48, follow:6, hand:.9, dof:.6, focus:(X,t) => X.ph.clone().lerp(X.A.mid, seg(t,6.6,7.2))}],
    [8.3, {at:(X,t,u) => V3(-9.9,2.5,-4.9-u*.2), on:X => V3(-8.6,1.3,-6.5), fov:52, hand:1, dof:.6}],
    [10.3, {at:(X,t,u) => V3(-7.2,3.2-u*.5,-7.2), on:X => X.A.mid, fov:62, fov2:46, follow:9, hand:2, dof:.35}],
    [12.0, {at:(X,t,u) => V3(-10.2+u*.1,-1.9,-7.4), on:X => X.A.mid, fov:60, fov2:50, follow:10, hand:1.6, dof:.4}]]),
  caps:[[.3,'Walk within 5 blocks'],[2.2,'and it is gone, and the others with it.'],[5.6,'Sneak, and it stays.'],[8.5,'Cut its hold from under it'],[10.6,'and it circles to another.'],[13.5,'']],
  cues:[...PL.steps(.1, 2.3),[2.1,X => X.snd('rasp/startle')],[2.2,X => X.snd('rasp/startle',.6,1.12)],[2.62,X => { X.snd('rasp/leap'); RS.puff(X, X.A.mid, V3(1,0,0)); }],[2.98,X => { X.snd('rasp/leap',.8,1.08); RS.puff(X, X.B.mid, V3(1,0,0)); }],[3.37,X => { X.snd('rasp/leap',.7,.95); RS.puff(X, X.C.mid, V3(1,0,0)); }],[5.9,X => X.snd('dragon_slough/step',.3)],[6.7,X => X.snd('dragon_slough/step',.3,1.1)],[7.4,X => X.snd('dragon_slough/step',.25)],[8.2,X => X.snd('rasp/ambient',.7)],
    ...[9.6,9.95].map((k, i) => [k, i ? X => { X.snd('dragon_slough/step',.8,1.05); RS.flakes(X, V3(-8.8,1.1,-6.5), 4); } : X => { X.snd('dragon_slough/step',.8); RS.flakes(X, V3(-8.8,1.1,-6.5), 4); }]),[10.35,X => { X.snd('dragon_slough/break'); X.snd('rasp/startle',.8,1.1); X.bits('dragon_slough', V3(-9,.6,-7), 16, {sp:2.4, up:1.5}); RS.flakes(X, V3(-9,.7,-7), 10); }],[12.75,X => { X.snd('rasp/land'); RS.puff(X, X.A.g.position.clone(), V3(1,0,0)); }]]};

// ---------- struck ----------
const HURT = {dur:8.6, uses:X => [X.A, X.B, X.P], slow:[[4.72,4.95,.4]],
  upd(t, X){ const {A, B, P} = X, H1 = 1.25, H2 = 4.75; start(X, [A, B]); PL.reset(X, {sword:1}); const s0 = {p:V3(4.0,0,-1.2), n:UP, f:V3(.55,0,.85).normalize()}, s1 = {p:V3(-2.2,0,3.4), n:UP, f:V3(-.86,0,.5).normalize()}, g = plan(X, 'Hg', () => RS.along(s0, [[0,4.0,.25,-1.2],[.25,4.1,1.4,.2],[.6,3.2,2.3,2.4],[1.1,.8,1.6,3.6],[1.5,-2.2,.02,3.4]], s1));
    const T1 = H1+.12; RS.play(A, X, t, [[0,'lie',s0,[[0,'cling_lick',1,.6],[H1,'hurt']]],[T1,'glide',g],[T1+g.T,'lie',s1,[[0,'cling'],[1.2,'cling_look',1.3],[H2-T1-g.T,'death']]]], {bl:.08}); if (t > H1 && t < H1+.4) { const a = A.an && A.ready; if (a) A.inner.scale.set(1,1,1); }
    A.hurt(t > H1 && t < H1+.4 || t > H2 && t < H2+1.3 ? 1 : 0); A.g.visible = t < H2+1.32; if (t > H2){ const u = cl((t-H2)/.25); A.g.position.add(V3(-.45*u*(2-u),.18*Math.sin(PI*u),.25*u)); }
    B.g.visible = true; RS.play(B, X, t, [[0,'lie',X.HB = X.HB || {p:V3(-6.6,1,-4.0), n:UP, f:V3(.8,0,.6).normalize()},[[0,'cling',1,1],[2.6,'cling_look',1.2]]]]); RS.look(B, A.mid, .7); RS.look(A, X.ph, t < H1 ? .2 : t > T1+g.T+.3 && t < H2 ? .7 : 0);
    PL.go(X, [[0,6.4,0,.9],[.95,5.0,0,.2],[2.6,5.0,0,.2],[3.1,3.6,0,1.6],[4.35,-.75,0,3.05],[9.2,-.75,0,3.05]], t, t < 2.8 ? s0.p : s1.p); P.look(A.mid); P.swing(t, H1-.13, 1.3); P.swing(t, H2-.13, 1.3); if (t > 6.6) P.look(X.item.position); X.ph.y += 0;
    const it = V3(-1.5,.3,4.25), u = t-H2-.05; X.item.visible = u > 0; X.item.position.set(it.x, it.y + (u < .4 ? .5*Math.sin(cl(u/.4)*PI) : .05*Math.sin(t*2.6)), it.z); X.item.rotation.y = t*1.1; X.it = it; },
  shots:film([
    [0, {at:(X,t,u) => V3(3.2,.42,.35-u*.1), on:X => X.A.mid.clone().lerp(X.ph,.3).add(V3(0,-.05,0)), fov:58, hand:1.1, dof:.6, focus:(X,t) => X.A.mid}],
    [1.35, {at:(X,t,u) => V3(.4,1.0,5.9), on:X => X.A.mid, fov:52, follow:14, hand:2, dof:.35}],
    [3.0, {at:(X,t,u) => V3(-3.75+u*.1,.45,4.55), on:X => X.A.mid.clone().lerp(X.ph,.35), fov:56, follow:7, hand:1.4, dof:.6, focus:X => X.A.mid}],
    [4.7, {at:(X,t,u) => V3(-2.0,.8+u*.1,5.9-u*.3), on:X => V3(-2.2,.3,3.6), fov:50, fov2:44, hand:1.2, dof:.7}],
    [6.9, {at:(X,t,u) => V3(-3.0+u*.1,.5,5.7-u*.2), on:X => X.it.clone().lerp(V3(-2.4,1.3,2.6),.4), fov:52, hand:.9, dof:.6, focus:X => X.it}]]),
  caps:[[.3,'It has 8 health,'],[1.5,'and no way to fight back.'],[3.4,''],[5.3,'Half the time it leaves one Dragon Slough.'],[8.3,'']],
  cues:[...PL.steps(.1, .9, 'rock'),[1.25,X => { X.snd('rasp/hurt'); X.shake(.4); X.emit('crit', X.A.mid, {n:10, sp:2.4, v:[0,1,0], size:.18, life:.45, g:5}); }],[1.38,X => { X.snd('rasp/leap'); RS.puff(X, V3(4,.05,-1.2), UP); }],[2.88,X => { X.snd('rasp/land'); RS.puff(X, V3(-2.2,.05,3.4), UP); }],...PL.steps(2.7, 4.3, 'rock'),[4.1,X => X.snd('rasp/startle',.7,1.05)],
    [4.75,X => { X.snd('rasp/death'); X.shake(.5); X.emit('crit', X.A.mid, {n:12, sp:2.6, v:[0,1,0], size:.18, life:.45, g:5}); }],[6.07,X => X.emit('poof', V3(-2.65,.15,3.65), {n:14, r:.4, sp:.5, v:[0,.4,0], size:.3, life:.9, add:false, op:.6})],[7.4,X => X.snd('rasp/murmur',.4,.9)]]};

// ---------- by hand ----------
const HAND = {dur:9.8, uses:X => [X.A, X.P],
  upd(t, X){ const {A, P} = X, EAT = 3.4, HOP = 5.0; start(X, [A]); PL.reset(X, {wings:1, slough:t < EAT+.75}); const w = plan(X, 'Fa', () => RS.spot(RS.hit(X, V3(-9,2.5,-6.95), V3(-1,0,0)), V3(0,.12,1)));
    PL.go(X, [[0,-6.4,0,-3.9],[2.3,-9.75,0,-5.25],[5.9,-9.75,0,-5.25],[7.0,-9.0,0,-4.2],[8.2,-6.5,0,-3.8],[10.4,-1.8,0,-3.0]], t, t < 5.9 ? V3(-11.5,2.4,-6.9) : V3(0,1,-3)); P.look(t < HOP+.1 ? A.mid : t < 6.4 ? P.g.position.clone().add(V3(1.2,1.6,-1.6)) : V3(2,1.8,-2.5)); PL.reach(P, t < 1.5 ? .55 : lerp(.55,1,seg(t,2.2,2.8))*(1-seg(t,4.3,4.8)), .22+.05*Math.sin(t*2)); X.sl.scale.setScalar(.3*(1-.75*seg(t,EAT+.2,EAT+.75)));
    const g = X.Hop = X.Hop || RS.hop(w, () => PL.back(X), .5, .35, V3(1.0,0,-.7)); const on = t > HOP+g.T; RS.play(A, X, t, [[0,'lie',w,[[0,'cling',1,1],[1.2,'cling_look',1.2,.4],[EAT,'eat'],[EAT+1.15,'cling']]],[HOP,'glide',g],[HOP+g.T,'lie',() => PL.back(X),[[0,'ride']]]]); if (on) X.rider = A; else RS.look(A, X.sl.getWorldPosition(V3()), t < EAT+.7 ? .85*seg(t,.6,1.1) : .3); if (t > HOP && t < 5.8) P.g.rotation.x = .12*Math.sin(cl((t-HOP-.35)/.45)*PI);
    X.hn = X.sl.getWorldPosition(V3()); X.bk2 = PL.back(X).p; },
  shots:film([
    [0, {at:(X,t,u) => V3(-9.75,3.3-u*.2,-8.25+u*.1), on:X => X.A.mid.clone().lerp(X.ph,.5), fov:62, fov2:54, follow:5, hand:1, dof:.6, focus:(X,t) => X.A.mid.clone().lerp(X.ph, .5*seg(t,.8,1.3))}],
    [2.5, {at:(X,t,u) => V3(-8.5-u*.15,2.75,-7.5+u*.1), on:X => X.A.mid.clone().lerp(X.hn,.4).add(V3(0,.12,.1)), fov:44, follow:5, hand:.8, dof:.8}],
    [4.75, {at:(X,t,u) => V3(-7.3,2.7,-8.2), on:X => X.A.mid.clone().lerp(X.ph,.5), fov:52, follow:8, hand:1.3, dof:.5}],
    [6.95, {at:(X,t,u) => X.bk2.clone().add(V3(-1.35,.4,1.2-u*.2)), on:X => X.bk2.clone().add(V3(.05,.12,0)), fov:48, follow:10, hand:1.2, dof:.8}],
    [8.5, {at:(X,t,u) => V3(-8.3+u*.3,2.3,-5.6), on:X => X.ph.clone().add(V3(0,-.4,0)), fov:44, follow:7, hand:1.4, dof:.5}]]),
  caps:[[.3,'Hold out Dragon Slough and it waits.'],[3.2,'Feed it one,'],[4.9,'and it rides on your back.'],[6.7,'There it mends your Elytra, 120 points a slough,'],[8.7,'and nothing can hurt it.'],[9.5,'']],
  cues:[...PL.steps(.2, 2.2),[1.6,X => X.snd('rasp/ambient',.8)],[3.4,X => X.snd('rasp/eat')],...[3.6,3.85,4.1].map((k, i) => [k, X => { X.bits('dragon_slough', X.hn, 3, {sp:.7, up:.4}); RS.flakes(X, X.hn, 3, {r:.1, sp:.4}); }]),[5.0,X => X.snd('rasp/leap',.8)],[5.5,X => { X.snd('rasp/land'); X.snd('rasp/fidget',.6); }],...PL.steps(6.1, 10.2),[7.1,X => { X.snd('rasp/rasp',.7); RS.flakes(X, X.bk2, 4, {r:.15}); }],[8.4,X => X.snd('rasp/murmur',.7)]]};

// ---------- off again, and back up ----------
const DOWN = {dur:7.6, uses:X => [X.A, X.P],
  upd(t, X){ const {A, P} = X, OFF = 2.0, UPT = 5.6; start(X, [A]); PL.reset(X, {wings:1}); const O = V3(2.6,0,1.2), g0 = {p:V3(2.2,0,.1), n:UP, f:V3(-.6,0,-.8).normalize()}; PL.go(X, [[0,O.x,0,O.z],[9,O.x,0,O.z]], t, t < 3.4 ? V3(5,1,7) : t < 7 ? g0.p : V3(5,1,7)); const sn = seg(t,.55,.8)*(1-seg(t,2.2,2.5)) + .8*seg(t,4.2,4.5)*(1-seg(t,5.5,5.8)); P.sneak = sn; X.ph.y -= .3*sn;
    const up = seg(t,.7,1.0)*(1-seg(t,2.2,2.6)); P.look(t < 2.8 ? X.ph.clone().lerp(X.ph.clone().add(V3(.1,5,.25)), up).add(V3(.8,0,2)).lerp(X.ph.clone().add(V3(.15,6,.4)), up) : t < UPT+.45 ? A.mid : V3(5,1.6,7), 1); if (t < 2.6) P.parts.head.rotation.x = lerp(P.parts.head.rotation.x, -1.45, up);
    PL.reach(P, seg(t,4.3,4.8)*(1-seg(t,5.6,6.0)), -.55); const off = X.Off = X.Off || {a:{p:V3(2.2,1,.8), n:V3(0,0,-1), f:UP}, b:g0, T:.42, at(u){ const k = cl(u/.42), b = X.bk0 || V3(2.4,1,.8); return b.clone().lerp(g0.p, k).add(V3(0, Math.sin(PI*k)*.25, 0)); }}, on = X.On = X.On || RS.hop(g0, () => PL.back(X), .5, .5, V3(-.8,0,.2));
    if (t < OFF || !X.bk0) X.bk0 = PL.back(X).p; RS.play(A, X, t, [[0,'lie',() => PL.back(X),[[0,'ride']]],[OFF,'glide',off],[OFF+.42,'lie',g0,[[0,'cling'],[.6,'cling_fan',1.5]]],[UPT,'glide',on],[UPT+.5,'lie',() => PL.back(X),[[0,'ride']]]]); X.rider = t < OFF || t > UPT+.5 ? A : null; RS.look(A, X.ph, t > OFF+.6 && t < UPT ? .85*seg(t,OFF+.7,OFF+1.1) : 0); },
  shots:film([
    [0, {at:(X,t,u) => V3(4.3-u*.1,.9,-1.2), on:(X,t) => X.ph.clone().add(V3(-.05,-.35,0)).lerp(X.A.mid, .5*seg(t,2.05,2.45)), fov:56, hand:1, follow:7, dof:.6}],
    [2.55, {at:(X,t,u) => V3(1.0+u*.1,.45,-1.5), on:X => X.A.mid.clone().lerp(X.ph,.4), fov:58, hand:1, follow:7, dof:.6, focus:X => X.A.mid}],
    [5.25, {at:(X,t,u) => V3(5.0,1.5,-.9), on:X => X.A.mid.clone().lerp(X.ph,.5), fov:52, follow:9, hand:1.3, dof:.5}]]),
  caps:[[.4,'Crouch and look straight up to let it off.'],[4.2,'An empty hand takes it back up.'],[7.3,'']],
  cues:[[2.0,X => X.snd('rasp/leap',.6)],[2.42,X => { X.snd('rasp/land',.8); RS.puff(X, V3(2.2,.05,.1), UP, 5); }],[3.2,X => X.snd('rasp/ambient',.8)],[5.6,X => X.snd('rasp/leap',.7,1.05)],[6.1,X => X.snd('rasp/land',.8)],[6.8,X => X.snd('rasp/murmur',.6)]]};

// ---------- on the wing with it ----------
const KF = [[-.4,3,0,-1.4],[0,2.9,0,.4],[.9,2.4,0,4.9],[1.35,2.2,0,7.4],[1.75,2,.9,9.3],[2.3,1.6,.6,12.4],[3.1,-.5,-2.6,17.5],[4.2,-6.5,-3.6,25],[5.4,-16,1.0,31],[6.6,-28,6.0,27],[7.8,-34,9.4,14],[9.2,-31,10.4,-2],[10.6,-22,9.4,-16],[12,-10,8,-26]];
const FLY = {dur:9.2, uses:X => [X.A, X.P], slow:[[1.75,2.05,.5]],
  upd(t, X){ const {A, P} = X, J = 1.35, AIRT = 1.85, FEED = 6.3; start(X, [A]); PL.reset(X, {wings:1, slough:t > 5.7 && t < FEED+.35}); const b = P.parts, fl = seg(t, AIRT, AIRT+.3), v = line(KF, t+.12).sub(line(KF, t-.12)).divideScalar(.24), y = Math.atan2(v.x, v.z), v2 = line(KF, t+.6).sub(line(KF, t+.4)), bank = cl(-ang(Math.atan2(v2.x, v2.z)-y)*1.5, -.75, .75);
    if (t < J){ PL.go(X, KF, t, V3(2,1,20)); P.look(V3(2,1.6,20)); } else { P.walk(t); const p = line(KF, t); X.fold = 1-fl; P.glide = t > AIRT+.05; const q = new TH.Quaternion().setFromEuler(new TH.Euler(-Math.atan2(v.y, Math.hypot(v.x, v.z))*fl, y, bank*fl, 'YXZ')), lay = new TH.Quaternion().setFromEuler(new TH.Euler(lerp(.15, 1.42, fl), 0, 0)); P.g.quaternion.copy(q).multiply(lay); P.g.position.copy(p).add(V3(0,-.2*fl,-.9*fl).applyQuaternion(q)); P.yw = y;
      const f = Math.sin(t*3)*.04; b.head.rotation.set(-1.05*fl, .25*Math.sin(t*1.1)*fl, 0); b.hat.rotation.copy(b.head.rotation); if (t < AIRT+.1){ b.right_arm.rotation.set(-1.0,0,.5); b.left_arm.rotation.set(-.7,0,-.6); b.right_leg.rotation.x = -.5; b.left_leg.rotation.x = .5; } else { b.right_arm.rotation.set(.25+f,0,.2); b.left_arm.rotation.set(.25-f,0,-.2); }
      const k = seg(t,5.75,6.15)*(1-seg(t,6.9,7.3)); b.right_arm.rotation.x = lerp(b.right_arm.rotation.x, 1.0, k); b.right_arm.rotation.z = lerp(b.right_arm.rotation.z, .75, k); X.ph = P.g.position.clone().add(V3(0,.2,0)).addScaledVector(v.clone().normalize(), 1.4); X.pc = P.g.position.clone().add(V3(0,1.2,0).lerp(v.clone().normalize().multiplyScalar(.9), fl)); }
    X.vf = v.clone().normalize(); X.vr = V3(-Math.cos(y),0,Math.sin(y)); RS.play(A, X, t, [[0,'lie',() => PL.back(X),[[0,'ride'],[AIRT+.12,'ride_glide'],[FEED,'eat',1.1],[FEED+1.05,'ride_glide']]]], {bl:.25}); X.rider = A; if (t > 3 && t < 6) RS.look(A, null);
    if (t > AIRT+.2) X.pour('slip', 16, n => X.emit('slough_flake', X.pc.clone().addScaledVector(X.vf, 6), {n, r:3, v:[1,0,.4], sp:.4, life:1.2, size:.1, add:false, op:.85})); X.bk2 = PL.back(X).p; },
  shots:film([
    [0, {at:(X,t,u) => V3(3.9,.55,9.6), on:X => X.pc.clone().add(V3(0,-.1,0)), fov:56, fov2:62, follow:14, hand:2, dof:.4}],
    [1.7, {at:(X,t,u) => V3(4.6,1.9,8.6), on:X => X.pc, fov:58, fov2:46, follow:14, hand:2, dof:.35}],
    [2.9, {at:(X,t,u) => X.bk2.clone().addScaledVector(X.vf, -2.3+u*.5).add(V3(0,1.15,0)).addScaledVector(X.vr,.7-u*.5), on:X => X.bk2.clone().addScaledVector(X.vf,1.0), fov:62, follow:60, hand:2.4, dof:.35}],
    [5.55, {at:(X,t,u) => X.bk2.clone().addScaledVector(X.vf, .5).add(V3(0,.75,0)).addScaledVector(X.vr,1.75), on:X => X.bk2.clone().addScaledVector(X.vf,.1), fov:54, follow:60, hand:1.8, dof:.5}],
    [7.5, {at:(X,t,u) => V3(-31.8,8.4,3.5), on:X => X.pc, fov:42, fov2:60, follow:12, hand:2.4, dof:.3}]]),
  caps:[[.4,'Take off, and it comes with you.'],[3.2,'Its fans open behind you.'],[5.6,'Use slough in the air to feed it there.'],[8.8,'']],
  cues:[...PL.steps(.1, 1.3, 'rock'),[1.9,X => { X.snd('dragon_slough/break',.5,.7); X.shake(.5); }],[2.05,X => X.snd('rasp/shift',.8)],[4.2,X => X.snd('rasp/rasp',.7)],[6.3,X => { X.snd('rasp/eat'); X.bits('dragon_slough', X.bk2, 5, {sp:1, up:.6}); RS.flakes(X, X.bk2, 6, {r:.15}); }],[8.2,X => X.snd('rasp/ambient',.7)]]};

const DY = 0, BK = [{p:V3(.47,3.17,-.14), n:UP, f:V3(.9,0,-.4)}, {p:V3(.13,2.96,-.72), n:UP, f:V3(-.9,0,.4)}];
// ---------- let off by copper gone green it scrapes it clean, a stage at a time, and an Armadillo too, for its scute (rasp/Rasp.java) ----------
const CX = 1200, CU = ['oxidized_copper','weathered_copper','exposed_copper','copper_block'], PILE = [[2,2],[3,2],[2,1],[3,1],[2,3],[3,3],[3,4],[2,4]];
const COPPER = {dur:25.6, dips:[12.4], uses:X => [X.A, X.P],
  set(X){ window.TR.meadow(X, CX, {seed:9, sky:'#4f86c8', haze:'#d9c39c', keyCol:'#fff0d4', key:1.35, fill:.55, bare:(x, z) => Math.abs(x) < 6 && z > -2 && z < 7, trees:[[-10,-9,5],[-5,-16,5],[8,-12,6],[15,-6,4],[-15,2,5],[17,8,5],[3,-22,6]]});
    // an old copper gate on a path to nowhere, green all over; four blocks of its right post are drawn apart, a stage at a time
    const cu = new Set(), put = (x, y, b) => { if (b === 'cu'){ cu.add(x+','+y); } else X.put(CX+x, y, 0, b); }; for (let y=1;y<=4;y++) for (const x of [-3,-2,2,3]) put(x, y, x > 0 ? 'cu' : 'oxidized_copper'); for (let x=-4;x<=4;x++) put(x, 5, 'oxidized_copper'); for (const x of [-3,-2,2,3]) put(x, 6, 'oxidized_copper'); for (const x of [-4,4]) X.put(CX+x, 4, 0, 'chain'); for (const x of [-4,4]) X.put(CX+x, 3, 0, 'lantern');
    for (let z=-9;z<=9;z++) for (let x=-1;x<=1;x++) if (hn(x, z, 14) > .28 && X.cell(CX+x, 0, z) === 'grass_block' && !X.has(CX+x, 1, z)) X.put(CX+x, 0, z, hn(x, z, 15) > .5 ? 'coarse_dirt' : 'gravel');
    X.cu = PILE.map(([x, y]) => CU.map(b => { const m = X.blk(b, CX+x, y-.5, 0); m.traverse(q => { q.castShadow = q.receiveShadow = true; }); return m; })); const old = X.solid; X.solid = (x, y, z) => z === 0 && cu.has((x-CX)+','+y) || old(x, y, z);
    X.ar = X.mob('armadillo'); X.ar.still = true; X.scu = loose(X, W.itemModel('armadillo-scute', .035)); X.sch = X.P.hold('armadillo-scute', .045); X.fresh.push({back(){ X.sch.visible = false; }, draw(){}}); },
  upd(t, X){ const {A, P, ar} = X, OFF = 1.9, ST1 = [6.0,8.9,11.7], late = t >= 12.4, HOP = 16.3, SC = 20.0, AWAY = 20.7, S = V3(CX+.4,0,4.2); start(X, [A, ar]); X.day(); ar.g.visible = late; X.fill.intensity = .6; PL.reset(X, {}); X.sch.visible = t > 23.2;
    // the copper: the first block a stage at a time; later the whole post is done
    X.cu.forEach((L, i) => { const st = late ? (i === 7 && t < 14.2 ? 2 : 3) : i ? 0 : ST1.filter(q => t >= q).length; L.forEach((m, k) => { m.visible = k === st; }); });
    // whose it is: crouches, looks up, and it is off
    PL.go(X, late ? [[12.4,CX-.6,0,3.7],[21.6,CX-.6,0,3.7],[23.0,CX+.45,0,2.85],[40,CX+.45,0,2.85]] : [[-.2,CX+.1,0,6.0],[.9,S.x,0,S.z],[4.4,S.x,0,S.z],[5.4,CX-.6,0,3.7],[30,CX-.6,0,3.7]], t, late ? (t < 13.6 ? V3(CX+2.5,3,0) : t < 22 ? ar.g.position : V3(CX+1.2,0,2.0)) : t < 2.6 ? V3(S.x,1,-4) : V3(CX+2,1.5,0)); const up = seg(t,1.05,1.35)*(1-seg(t,2.2,2.6)), sn = seg(t,1.0,1.25)*(1-seg(t,2.3,2.6)); P.sneak = sn; X.ph.y -= .3*sn; P.look(t < 2.8 ? X.ph.clone().add(V3(0,0,-4)).lerp(X.ph.clone().add(V3(0,6,-.4)), up) : t > 21.6 ? V3(CX+1.2,.2,2.0) : A.mid); if (t < 2.6) P.parts.head.rotation.x = lerp(P.parts.head.rotation.x, -1.35, up); PL.reach(P, seg(t,22.6,23.0)*(1-.45*seg(t,23.2,23.7)));
    // the Armadillo: trundles in, is climbed, stands for it, shakes itself and goes its way
    const arK = [[12.4,CX+5.6,0,3.4],[15.9,CX+2.5,0,1.9],[21.6,CX+2.5,0,1.9],[27,CX+6.6,0,3.2]]; ar.path(arK, t); if (t > 15.9 && t < 22.0) ar.face(lerp(Math.atan2(-3.1,-1.5), Math.atan2(4.1,1.3)-2*PI, seg(t,21.2,22.0))); ar.seq2([[12.4,'walk'],[15.9,'idle'],[21.6,'walk']], t, .2); if (t > 20.8 && t < 21.4) ar.g.rotation.z = .14*Math.sin((t-20.8)*42)*(1-seg(t,21.1,21.4));
    const top = () => { const y = ar.g.rotation.y; return {p:ar.g.position.clone().add(V3(0,.63,0)), n:UP, f:V3(Math.sin(y),0,Math.cos(y))}; };
    // the Rasp
    const w = plan(X, 'cw', () => RS.spot(RS.hit(X, V3(CX+2,1.42,5), V3(0,0,-1)))), w2 = plan(X, 'cw2', () => RS.spot(RS.hit(X, V3(CX+2.05,3.4,5), V3(0,0,-1)))), g1 = plan(X, 'cg1', () => RS.glide({p:V3(S.x,1.15,S.z+.34), n:V3(0,0,1), f:UP}, w, {via:V3(2.4,.9,-1.2)})), g2 = plan(X, 'cg2', () => RS.glide(w2, {p:V3(CX+2.5,.63,1.9), n:UP, f:V3(-.9,0,-.44)}, {live:() => X.lieA(), sp:.8})), off = plan(X, 'cof', () => RS.hop({p:V3(CX+2.5,.63,1.9), n:UP, f:V3(-.9,0,-.44)}, () => ({p:V3(CX+3.9,0,1.5), n:UP, f:V3(.8,0,.6)}), .45, .5)); X.lieA = top;
    if (!late) RS.play(A, X, t, [[0,'lie',() => PL.back(X),[[0,'ride']]],[OFF,'glide',g1],[OFF+g1.T,'lie',w,[[0,'cling'],[.7,'groom'],[ST1[0]-OFF-g1.T+.05,'cling'],[ST1[0]-OFF-g1.T+.6,'groom'],[ST1[1]-OFF-g1.T+.05,'cling'],[ST1[1]-OFF-g1.T+.6,'groom'],[ST1[2]-OFF-g1.T+.05,'cling_look',1.3]]]]);
    else RS.play(A, X, t, [[12.4,'lie',w2,[[0,'groom'],[1.9,'cling_look',1.2]]],[HOP,'glide',g2],[HOP+g2.T,'lie',top,[[0,'groom'],[SC-HOP-g2.T+.05,'cling_look',1.4]]],[AWAY,'glide',off],[AWAY+off.T,'lie',off.live(),[[0,'cling'],[.8,'cling_fan',1.2]]]]);
    X.rider = !late && t < OFF ? A : null; if (late && t > 14.2 && t < HOP) RS.look(A, ar.g.position.clone().add(V3(0,.4,0)), .8*seg(t,14.2,14.6));
    // what it scrapes off
    const at = A.g.position.clone().addScaledVector(A.fw || UP, .42).addScaledVector(A.up || UP, .06), work = !late ? t > OFF+g1.T+.7 && t < ST1[2] && !ST1.some(q => t > q && t < q+.55) : t < 14.2 ? 1 : t > HOP+g2.T+.2 && t < SC ? 2 : 0, c = CU[late ? 2 : ST1.filter(q => t >= q).length]; if (work === 2) X.pour('sct', 7, n => X.emit('crit', at, {n, r:.1, v:[0,.8,0], sp:.9, g:5, size:.09, life:.5, add:false, col:'#d9a48c'})); else if (work) X.pour('cus', 6, n => { X.bits(c, at, 1, {sp:.9, up:.5}); });
    const u = t-SC, a0 = V3(CX+2.25,.5,2.35), land = V3(CX+1.2,.22,2.0); X.scu.visible = u > 0 && t < 23.2; if (u > 0){ X.scu.position.copy(a0.clone().lerp(land, cl(u/.5))).add(V3(0,.45*Math.sin(cl(u/.5)*PI) + (u > .5 ? .04*Math.sin(t*2.4) : 0),0)).lerp(P.g.position.clone().add(V3(0,1,0)), seg(t,22.95,23.2)); X.scu.rotation.y = t*1.8; }
    X.am = ar.g.position.clone().add(V3(0,.55,0)); X.cp = V3(CX+2,1.55,.6); },
  shots:film([
    [0, {at:(X,t,u) => V3(CX-3.0+.3*u,1.9,8.6-.5*u), on:X => V3(CX+.7,1.75,1.6), fov:54, follow:5, hand:1, dof:.3}],
    [1.55, {at:(X,t,u) => V3(CX+3.6,1.7,6.4-.3*u), on:X => X.A.mid.clone().lerp(X.ph,.35), fov:54, follow:9, hand:1.2, dof:.4}],
    [3.3, {at:(X,t,u) => V3(CX+3.25-.2*u,1.35,1.75-.1*u), on:X => X.cp.clone().add(V3(0,.05,-.2)), fov:48, hand:.8, dof:.8}],
    [6.7, {at:(X,t,u) => V3(CX+.7+.1*u,1.95,1.9-.2*u), on:X => X.cp.clone().add(V3(.1,0,-.2)), fov:48, hand:.8, dof:.8}],
    [9.5, {at:(X,t,u) => V3(CX+4.6-.3*u,1.75,4.9-.2*u), on:X => X.cp.clone().lerp(X.ph,.35), fov:46, hand:.9, dof:.5, focus:X => X.cp}],
    [12.4, {at:(X,t,u) => V3(CX+.9+.2*u,1.6,8.2-.4*u), on:X => V3(CX+1.3,2.3,.6), fov:56, hand:1, dof:.25}],
    [15.0, {at:(X,t,u) => V3(CX+5.2-.2*u,1.35,4.9), on:X => X.am.clone().lerp(X.A.mid,.45), fov:54, follow:8, hand:1.2, dof:.5}],
    [17.3, {at:(X,t,u) => V3(CX+1.15-.1*u,.75,3.7-.2*u), on:X => X.am.clone().add(V3(0,.08,0)), fov:44, hand:.8, dof:.9}],
    [20.6, {at:(X,t,u) => V3(CX+1.0,.95,4.9), on:X => X.am.clone().lerp(X.A.mid,.4), fov:52, follow:6, hand:1, dof:.6}],
    [22.2, {at:(X,t,u) => V3(CX+3.7-.2*u,1.5,5.2-.3*u), on:X => X.ph.clone().add(V3(.5,-.5,-.3)), fov:52, follow:5, hand:1, dof:.4}]]),
  caps:[[.3,'Let it off by copper that has turned green.'],[3.4,'It scrapes it,'],[6.2,'a stage at a time,'],[9.6,'until it is copper again.'],[12.7,'What you have waxed, it leaves alone.'],[15.8,'An Armadillo does not mind either.'],[20.1,'A scute,'],[22.3,'and nobody had to brush.'],[25.2,'']],
  cues:[...PL.steps(.1, .9, 'grass', .4),[1.9,X => X.snd('rasp/leap')],[2.5,X => { X.snd('rasp/land'); X.bits('oxidized_copper', X.cp.clone().setZ(.6), 4, {sp:1}); }],...[3.4,5.2,6.8,8.2,9.6,11.0,12.7,17.4,18.9].map((k, i) => [k, X => X.snd('rasp/rasp', i > 5 ? .8 : 1)]),
    ...[6.0,8.9,11.7].map((k, i) => [k, X => { X.snd('gravity_crystal/break',.35,1.5); for (let j=0;j<14;j++) X.emit('glow', V3(CX+1.5+hn(j,1,i),1+hn(j,2,i),.54), {n:1, r:.02, v:[0,0,.5], sp:.35, size:.16, life:.7, col:i < 2 ? '#7fd8c4' : '#ffd0a0'}); }]),
    [14.2,X => { X.snd('gravity_crystal/break',.3,1.5); for (let j=0;j<14;j++) X.emit('glow', V3(CX+1.5+hn(j,1,7),3+hn(j,2,7),.54), {n:1, r:.02, v:[0,0,.5], sp:.35, size:.16, life:.7, col:'#ffd0a0'}); }],[4.6,X => X.snd('rasp/ambient',.5)],[14.3,X => X.snd('rasp/ambient',.7,1.05)],[16.3,X => X.snd('rasp/leap')],[17.0,X => X.snd('rasp/land',.8)],[20.0,X => { X.snd('scale_pile/break',.7,1.3); X.emit('poof', V3(CX+2.25,.55,2.35), {n:6, r:.15, v:[0,.4,0], sp:.6, size:.16, life:.5, col:'#e0b8a4', add:false, op:.5}); }],[20.7,X => X.snd('rasp/leap',.8,1.05)],[21.15,X => X.snd('rasp/land',.7)],[21.0,X => X.snd('rasp/shift',.6,.8)],...PL.steps(21.7, 22.9, 'grass', .4),[23.2,X => X.snd('scale_pile/step',.6,1.4)],[24.3,X => X.snd('rasp/murmur',.7)]]};
trailer('rasp', {...LOOK, title:'Rasp', dur:31, still:8.6, slow:[[9.42,9.75,.45],[25.3,25.55,.5]],
  set(X){ moult(X); X.A = X.mob('rasp'); X.B = X.mob('rasp'); X.B.sd = 2; X.D = X.mob('sky-dragon', {s:VW.S}); X.D.still = true; X.D.way = SV.VEIL; X.C = X.mob('rasp'); X.tl = X.lamp(V3(-10.4,-1.4,-7.6), '#cdd4ff', 0, 7); X.A.mid = V3(); X.B.mid = V3(); X.C.mid = V3(); X.hn = V3(); X.bk2 = V3(); X.pc = V3(); X.ph = V3(); X.D.c = V3(); X.C.sd = 4; X.P = X.player('#8a5a3a'); X.P.glide = false; X.P.g.visible = false; X.C.g.visible = false; X.scale = loose(X, W.itemModel('dragon-scale', .045));
    // the skin that grows back where the Moult's own was cut: a gap in the crumpled rim behind the seat
    X.gap = []; for (let x=-3;x<=4;x++) for (const z of [-9,-8,-7]) for (const y of [2,1]) if (/slough/.test(X.cell(x, y, z) || '')){ X.put(x, y, z, null); X.gap.push(X.blk(hn(x, z, 5) > .7 ? 'dragon_slough_1' : 'dragon_slough', x, y-.5, z)); } X.gap.sort((a, b) => a.position.x - b.position.x);
    // one block of the collar's skin that can be cut out
    X.put(-9, 1, -7, null); X.cut = X.blk('dragon_slough', -9, .5, -7); },
  upd(t, X){ const {A, B, D} = X; quiet(X); wind(X);
    A.g.visible = B.g.visible = true; X.C.g.visible = X.P.g.visible = false; D.g.visible = t > 11; skins(X, t, 25.95);
    const r1 = plan(X, 'r1', () => RS.run(X, RS.hit(X, V3(-14,4.4,20), V3(0,0,-1)), [['u',4.2],['r',4.6],['u',1.2]])), pA = {R:r1, s:r1.len};
    const b1 = plan(X, 'b1', () => RS.spot(RS.hit(X, V3(15,8.5,20), V3(0,0,-1)))), b2 = plan(X, 'b2', () => RS.spot(RS.hit(X, V3(17,6.6,20), V3(0,0,-1)), V3(1,.25,0)));
    // the dragon: in over it first, then down; up again when it has had enough
    if (t > 11) SV.fly(D, t, {id:'r0', s:VW.S, K:[[11,30,24,50],[12.4,13,18.5,26],[13.5,3.4,8.5,8.5],[14.5,0,DY,-1],[25.6,0,DY,-1],[26.3,.5,3.0,.2],[27.3,4,9,6.5],[28.6,14,16,20],[30.4,34,23,42]], face:[[11,null],[13.0,null],[14.3,.5],[25.8,.5],[26.9,null]], st:[[11,'FLY'],[12.7,'HANG'],[13.6,'LAND'],[25,'TAKEOFF']], calls:[[16.9,'nod',.7],[22.6,'ruffle',.5]]}); else D.sv && (D.sv.id = null);
    if (t > 11){ const l = D.g.rotation.y, side = D.g.position.clone().add(V3(Math.sin(l+1.75),.1,Math.cos(l+1.75)).multiplyScalar(6)); SV.look(D, t > 21.0 && t < 23.6 ? side : null); }
    const b0 = () => VW.back(D, 0, .3*Math.sin(t*.6)), bb = () => VW.back(D, 1, .3*Math.sin(t*.6));
    const g1 = plan(X, 'g1', () => RS.glide(RS.lie(r1, r1.len), b1)), g2 = plan(X, 'g2', () => RS.glide(b1, BK[0], {live:() => X.lie0()})), g3 = plan(X, 'g3', () => RS.glide(b2, BK[1], {live:() => X.lie1()})); X.lie0 = b0; X.lie1 = bb;
    const c1 = plan(X, 'c1', () => RS.spot(RS.hit(X, V3(4.4,6,5.6), V3(0,-1,0)), V3(-.8,0,-.5))), c2 = plan(X, 'c2', () => RS.spot(RS.hit(X, V3(-14,9.6,20), V3(0,0,-1)))), L = 25.35;
    const up0 = {p:V3(.33,2.4,-.4), n:UP, f:V3(-.66,0,.75)}, up1 = {p:V3(-.01,2.22,-1.02), n:UP, f:V3(.66,0,-.75)}, g4 = plan(X, 'g4', () => RS.glide(up0, c1, {via:V3(3,1.5,3)})), g5 = plan(X, 'g5', () => RS.glide(up1, c2));
    X.gg = [g1,g2,g3,g4,g5].map(g => +g.T.toFixed(2));
    RS.play(A, X, t, [[0,'lie',{R:r1,s:0},[[0,'cling',1,.4],[3.1,'cling_lick',1.1]]],[6.0,'run',r1],[6.0+r1.len/4.4+.1,'lie',pA,[[0,'cling'],[.35,'cling_look',1.3]]],[9.25,'glide',g1],[9.25+g1.T,'lie',b1,[[0,'cling'],[1.6,'cling_look']]],[16.1,'glide',g2],[16.1+g2.T,'lie',b0,[[0,'groom']]],[L,'glide',g4],[L+g4.T,'lie',c1,[[0,'cling'],[1.0,'cling_bob',1.2]]]]);
    RS.play(B, X, t, [[0,'lie',b2,[[0,'cling',1,2],[9.6,'cling_fan',1.2]]],[16.7,'glide',g3],[16.7+g3.T,'lie',bb,[[0,'groom',1,1.2]]],[L+.12,'glide',g5],[L+.12+g5.T,'lie',c2]]);
    RS.look(A, t < 5.9 ? V3(-6,9,8) : t < 9.2 ? V3(12,8,-4) : D.c, t < 3.2 ? .3 : t < 5.9 ? .35*seg(t,5.2,5.5) : t > 8 && t < 9.2 ? .5*seg(t,8,8.4) : t > 12 && t < 16 ? .8*seg(t,12.2,12.7) : t > 28 ? .5 : 0); RS.look(B, t < 9.5 ? V3(4,7,8) : t < 12 ? A.mid : D.c, t < 16.6 && t > 9.7 ? .7*seg(t,9.7,10.1) : 0);
    if (t > 14.2 && t < 27) rub(X, D, t, t > 25 ? 60 : 5);
    X.dh = D.ready ? D.wpos('head') : D.c; X.bk = b0().p; X.tl.intensity = 0; X.fill.intensity = t > 17.4 && t < 24.6 ? .8 : .24; const u = cl((t-25.7)/1.0), e = V3(2.2,.36,3.9); X.scale.visible = t > 25.7; X.scale.position.set(lerp(.8,e.x,u)+Math.sin(u*7)*.4*(1-u), lerp(3.2,e.y,u*u)+.04*Math.sin(t*2), lerp(0,e.z,u)); X.scale.rotation.set(Math.sin(u*9)*.8*(1-u), t*1.4+u*3, Math.cos(u*8)*.6*(1-u)); },
  shots:film([
    [0, {at:(X,t,u) => V3(23-u*6,25-u*7,58-u*14), on:X => V3(-1,5,-10), fov:56, dof:.2}],
    [2.8, {at:(X,t,u) => X.A.g.position.clone().add(V3(-1.35+u*.25,-.25+u*.2,1.0)), on:X => X.A.g.position.clone().add(V3(.12,.36,.12)), fov:46, hand:.8, dof:.9}],
    [5.8, {at:(X,t,u) => V3(-10.2,8.5+u*.3,-2.3-u*.5), on:X => X.A.mid, fov:50, fov2:44, follow:9, hand:1.6, dof:.5}],
    [8.35, {at:(X,t,u) => X.A.g.position.clone().add(V3(1.05,-.5,1.15-u*.2)), on:X => X.A.g.position.clone().add(V3(.15,.34,-.05)), fov:48, follow:30, dof:.8}],
    [9.25, {at:(X,t,u) => V3(-8.6,7.7,-3.6), on:X => X.A.mid, fov:56, fov2:48, follow:22, hand:1.8, dof:.4}],
    [9.95, {at:(X,t,u) => X.A.mid.clone().add(V3(1.5-u*1.1,-.75+u*.5,1.9)), on:X => X.A.mid.clone().add(V3(.15,0,0)), fov:52, follow:60, hand:2.4, dof:.35}],
    [11.2, {at:(X,t,u) => V3(18.5,6.2,-5.5+u*.2), on:X => X.A.mid.clone().lerp(X.B.mid,.4), fov:52, fov2:48, follow:9, hand:1.4, dof:.5}],
    [12.5, {at:(X,t,u) => X.A.g.position.clone().add(V3(-1.3,.9,1.5)), on:X => X.A.g.position.clone().add(V3(.3,.25,.1)), fov:44, follow:9, hand:1, dof:.8}],
    [13.45, {at:(X,t,u) => V3(9.0-u*.8,1.9,4.2+u*.6), on:X => X.D.c.clone().add(V3(0,.3,0)), fov:70, fov2:56, follow:7, hand:2.4, dof:.35}],
    [16.3, {at:(X,t,u) => X.A.mid.clone().add(V3(2.1,1.05,-1.0)), on:X => X.A.mid.clone().lerp(X.D.c,.35), fov:60, fov2:56, follow:30, hand:2, dof:.35}],
    [17.45, {at:(X,t,u) => X.bk.clone().add(V3(-2.1+u*.2,2.0-u*.2,-2.7+u*.4)), on:X => X.A.mid.clone().lerp(X.bk,.6), fov:52, fov2:46, follow:12, hand:1.4, dof:.5}],
    [19.0, {at:(X,t,u) => X.bk.clone().add(V3(-.75+u*.12,1.25-u*.1,-1.75+u*.15)), on:X => X.bk.clone().add(V3(-.12,.05,-.2)), fov:44, follow:5, hand:1, dof:.8}],
    [21.3, {at:(X,t,u) => X.bk.clone().add(V3(-2.2+.2*u,2.7,-2.2-.2*u)), on:X => X.bk.clone().lerp(X.dh,.45), fov:58, fov2:52, follow:4, hand:1.2, dof:.5, focus:(X,t) => X.dh.clone().lerp(X.bk, seg(t,22.6,23.2))}],
    [24.6, {at:(X,t,u) => V3(-8.6,1.3,5.2), on:X => X.D.c.clone().lerp(X.A.mid,.2), fov:62, fov2:70, follow:8, hand:2.8, dof:.35}],
    [27.0, {at:(X,t,u) => V3(1.7-u*.3,.95,8.0-u*.4), on:(X,t) => X.scale.position.clone().lerp(X.A.mid, seg(t,27.3,28.1)*.5).add(V3(0,.1,0)), fov:48, fov2:42, follow:6, hand:.9, dof:.7, focus:(X,t) => X.scale.position.clone().lerp(X.A.mid, seg(t,28.6,29.2))}]]),
  caps:[[.6,'The Moult, where dragons rub off their old skins.'],[3.2,''],[6.1,'A Rasp clings to rock and runs round its corners.'],[9.3,'Between needles it glides.'],[12.2,''],[13.4,'A Veilwing comes to rest.'],[16.2,'Up to two Rasps come down on its back'],[18.8,'and scrape the loose skin off.'],[22.2,''],[25.9,'When it goes, its old skin stays.'],[28,'Scraped enough, it always leaves a Dragon Scale too.'],[30.7,'']],
  cues:[[3.3,X => X.snd('rasp/ambient',.8)],[4.1,X => X.snd('rasp/fidget',.5)],...RS.feet(6.0, 10, .8),[8.6,X => X.snd('rasp/shift',.5)],[9.3,X => { X.snd('rasp/leap'); RS.puff(X, X.A.mid, V3(1,0,0)); }],[11.63,X => { X.snd('rasp/land'); RS.puff(X, X.A.g.position.clone(), V3(0,0,1)); }],[11.68,X => X.snd('rasp/startle',.5,1.15)],
    [12.3,X => X.snd('sky_dragon/flap',.5)],[13.2,X => X.snd('sky_dragon/flap',.8)],[14.0,X => X.snd('sky_dragon/flap')],[14.5,X => { X.snd('sky_dragon/growl',.6,.8); X.shake(1.4); X.emit('poof', V3(0,.2,0), {n:34, flat:true, r:2, v:[0,.7,0], sp:7, size:.9, life:1, col:'#dcd6b0', add:false, op:.45, grow:.8, drag:2}); RS.flakes(X, X.D.c, 30, {r:2.5, sp:3}); }],[15.2,X => X.snd('sky_dragon/moult',.8)],
    [16.15,X => { X.snd('rasp/leap',.9); RS.puff(X, X.A.mid, V3(0,0,1)); }],[16.75,X => X.snd('rasp/leap',.6,1.1)],[17.7,X => { X.snd('rasp/land',.9); RS.flakes(X, X.A.mid, 8); }],[18.38,X => { X.snd('rasp/land',.7,1.1); RS.flakes(X, X.B.mid, 8); }],...[19.0,20.0,21.0,22.0,23.0,24.0].map((k, i) => [k, i % 3 ? X => { X.snd('rasp/rasp',.55,1.06); RS.flakes(X, X.A.g.position.clone().addScaledVector(X.A.fw,.5), 5); RS.flakes(X, X.B.g.position.clone().addScaledVector(X.B.fw,.5), 4); } : X => { X.snd('rasp/rasp'); RS.flakes(X, X.A.g.position.clone().addScaledVector(X.A.fw,.5), 8); }]),[21.6,X => X.snd('sky_dragon/murmur',.8)],
    [25.1,X => X.snd('sky_dragon/shift',.7)],[25.36,X => X.snd('rasp/leap')],[25.6,X => { X.snd('sky_dragon/flap'); X.shake(1.4); RS.flakes(X, X.D.c, 60, {r:3, sp:4, life:3, size:.2}); X.emit('poof', V3(0,.2,0), {n:34, flat:true, r:2, v:[0,.7,0], sp:8, size:.9, life:1, col:'#dcd6b0', add:false, op:.45, grow:.8, drag:2}); }],[25.99,X => X.snd('rasp/land',.7)],[26.05,X => X.snd('dragon_slough/break',.8)],[26.5,X => X.snd('sky_dragon/flap',.9)],[26.5,X => X.snd('dragon_slough/break',.6,1.1)],[26.8,X => X.emit('end_rod', V3(2.2,.4,3.9), {n:10, sp:1, v:[0,.6,0], size:.16, life:.8})],[27.2,X => X.snd('sky_dragon/flap',.5)],[29.3,X => X.snd('rasp/ambient',.8,1.05)]],
  more:[LIVE, COMPANY, WARY, HURT, HAND, DOWN, FLY, COPPER]
});
}
