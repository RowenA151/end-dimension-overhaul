// The vanilla folk of the End and what they do there now (endfolk/, docs/12 "Endermen and Shulkers"): the Endermen and the Shulkers, a trailer each. Both are shown as films with Fresh Animations (FILMS in trailers.js).
{
const {trailer, SET, TH, V3, ss, seg, cl, lerp, kf, yaw, arc, hn} = window.TR, {WASTE} = window.TRSETS, blk = window.WK.blk;
const wrap = a => Math.atan2(Math.sin(a), Math.cos(a)), item = (X, n, s=.035) => { const i = window.WK.itemModel(n, s); X.s.add(i); i.visible = false; return i; };
const FOLK = window.TRSETS.FOLK = {};
// ---------- an Enderman's gestures: endfolk/EndermanPose.java, number for number (seconds in, ticks inside) ----------
const DOWN = .3, OUT = .42, UP = .75, OVER = -2.85, BACK = -.2, WIND = 1.8, NONE = {lean:0, nod:0, arm:0, hold:0, spread:0};
const GES = FOLK.GES = {
  tear(s){ const t = s*20, p = t/36, d = ss(cl(p/DOWN)), u = ss(cl((p-OUT)/(UP-OUT))), heave = p > DOWN && p < OUT ? Math.abs(Math.sin((p-DOWN)/(OUT-DOWN)*Math.PI*2))*.12 : 0, strain = p > UP ? Math.sin(t*2.6)*.035 : 0; return {lean:lerp(1.15*d, BACK, u) - heave, nod:.35*d*(1-u), arm:lerp(-.25, OVER, u) + strain, hold:d, spread:.06*d}; },
  hurl(s){ const t = s*20, o = ss(cl(t/3.5)), b = ss(cl((t-5)/8)); return {lean:lerp(BACK, .6, o)*(1-b), nod:.1*o*(1-b), arm:lerp(OVER, -.7, o), hold:1-b, spread:.06}; },
  bow(s){ const t = s*20, d = ss(cl(t/10))*(1-ss(cl((t-34)/10))); return {lean:.8*d, nod:.45*d, arm:-.1, hold:d, spread:-.08*d}; },
  cower(s, len){ const t = s*20, d = ss(cl(t/8))*(1-ss(cl((t-(len*20-8))/8))), q = Math.sin(t*2.3)*.02*d; return {lean:1.12*d+q, nod:.5*d, arm:-.3+q, hold:d, spread:-.1*d}; },
  give(s){ const t = s*20, d = ss(cl(t/6))*(1-ss(cl((t-19)/7))); return {lean:.35*d, nod:.15*d, arm:-1.15, hold:d, spread:-.06}; },
  reach:k => ({lean:.12*k, nod:0, arm:-2.5, hold:k, spread:.12*k}), carry:{lean:0, nod:0, arm:-.5, hold:1, spread:-.05}};
// laid over whatever pose it is in: it leans from the waist, its head and shoulders go with it, its arms leave the pose as far as hold says. look: a point it looks at; mad: its jaw is down
FOLK.pose = (E, g, o={}) => { if (!E.ready) return; const b = n => E.bone(n), W = 26, c = Math.cos(g.lean), s = Math.sin(g.lean), go = (n, y) => { const q = b(n); q.position.y += W + (y-W)*c - y; q.position.z -= (y-W)*s; };
  go('body', 38); b('body').rotation.x -= g.lean; go('head', 37); b('head').rotation.x -= g.nod; for (const [n, k] of [['right_arm',1],['left_arm',-1]]){ go(n, 36); const a = b(n).rotation; a.x = lerp(a.x, -g.arm, g.hold); a.z += k*g.spread; }
  if (o.look){ const p = E.g.position, d = o.look.clone().sub(p), k = o.k ?? 1; b('head').rotation.y += k*cl(wrap(Math.atan2(d.x, d.z) - E.g.rotation.y), -1.3, 1.3); b('head').rotation.x += k*cl(Math.atan2(d.y - 2.55, Math.hypot(d.x, d.z)), -1.1, 1.1); }
  if (o.mad){ b('head').position.y += 5*o.mad; b('hat').position.y -= 5*o.mad; } };
// between two gestures
FOLK.mix = (a, b, k) => Object.fromEntries(Object.keys(NONE).map(n => [n, lerp(a[n], b[n], k)]));
// where its hands are: what it holds sits between them
FOLK.hands = E => { if (!E.ready) return E.g.position.clone().add(V3(0,1.4,0)); E.g.updateMatrixWorld(true); const q = n => E.bone(n), a = q('right_arm').localToWorld(V3(0,-28,0)).add(q('left_arm').localToWorld(V3(0,-28,0))).multiplyScalar(.5), h = q('right_arm').localToWorld(V3(0,0,0)).add(q('left_arm').localToWorld(V3(0,0,0))).multiplyScalar(.5); return a.clone().add(a.clone().sub(h).normalize().multiplyScalar(.2)); };
FOLK.block = (X, b, n=1) => { const L = Array.from({length:n}, () => { const m = blk(X.s, b, 0, 0, 0, {}); m.castShadow = m.receiveShadow = true; m.visible = false; return m; }); return n === 1 ? L[0] : L; };
FOLK.blink = (X, p, k=1) => { X.snd('peeled/teleport', .5*k, 1.35); X.emit('portal', p.clone().add(V3(0,1.4,0)), {n:34*k|0, r:.6, sp:1.5, v:[0,.2,0], size:.19, life:.85}); };
// the game's own shield (entity/shield_base_nopattern, 64x64) in the left hand; .up(0..1) brings it before him as Fresh Moves' block does
const SHIELD = 'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAEAAAABACAMAAACdt4HsAAAAbFBMVEXn5+fm5ubl5eXk5OTj4+Pi4uLh4eHg4ODf39/e3t7d3d3Z2dnY2NjX19fU1NSgoaeUlJoAAACjpKqRk5t4eYF6c2t6cmt3cGl3b2lucHeFaT5lZm11WjBXV15mTSdaRSNEREtVPx1PORkAAAB+i2EKAAAAEnRSTlMAAAAAAAAAAAAAAAAAAAAAAACVcz0/AAABjklEQVR42u3SPW/UQBCA4Wdmz5BcoEgJ//+3UVBQAILcmd0BnXIfgB0h0fpxMc3q9Wo18ZiuXrn6FHUnvMVHOewtag/KWfQpytz7aHJ/iCZMVfWjRWvSkp26I8fp+xZ2Oe56Gzny+JTnC30v3DdLErtMKbMxikEqY+esrMvgOEkckpPWnYSrCMsS92FE2oeYQzkZsw6ZmaV+sWiH0Ztivv1b8L4P2brW353m19WA0ZIAJRCl9Fc4Dp7nspycpauRDBiXuSJxeA11TJOAJPyjJO+D4CEgpJuZznPFThjzlMTc4uZo045DNue54s9tSUMjdR96q4qhqYrou/1yYEYaTbgxGsIbF5/LomQcJopjunnyotxqL21ioR7CS89V64FxJJi7mYpECr8Ly7LWT6QbPddvUCJBlHQxwo2yvgeH/YDjA9NlhXIqvjx3K6utv4F9IC+bSAiEZyWs2pGjAtWR4VnkkBVOKsR64GniZMZhmEtMUuhOlYIaFsWj/5O2wBbYAltgC2yBLbAFtsAW+NtPEV2YO7nn0DEAAAAASUVORK5CYII=';
FOLK.shield = (X, P) => { const tx = new TH.TextureLoader().load(SHIELD); tx.magFilter = tx.minFilter = TH.NearestFilter; const m = new TH.MeshLambertMaterial({map:tx, side:TH.DoubleSide}), box = (sz, u, v) => { const g = new TH.BoxGeometry(...sz.map(q => q/16)), a = g.attributes.uv, [w,h,d] = sz, F = [[0,d,d,h],[d+w,d,d,h],[d,0,w,d],[d+w,0,w,d],[d+w+d,d,w,h],[d,d,w,h]]; F.forEach(([x,y,p,q], n) => { const L = (u+x)/64, T = 1-(v+y)/64, R = (u+x+p)/64, B = 1-(v+y+q)/64; [[L,T],[R,T],[L,B],[R,B]].forEach(([s,t], i) => a.setXY(n*4+i, s, t)); }); const q = new TH.Mesh(g, m); q.castShadow = true; return q; };
  const g = new TH.Group(), pl = box([12,22,1],0,0), hd = box([2,6,6],26,0); pl.position.z = 3.5/16; g.add(pl, hd); g.position.set(-.06,-.62,.1); g.rotation.y = -Math.PI/2; P.parts.left_arm.add(g); (X.held = X.held || []).push(g); g.up = k => { const a = P.parts.left_arm.rotation; a.set(lerp(a.x, -1.25, k), lerp(a.y, -.45, k), lerp(a.z, 0, k)); g.rotation.set(1.25*k, lerp(-Math.PI/2, .35, k), 0); }; return g; };

// open Wastes with a few low outcrops, wherever a scene needs its own
FOLK.wastes = (X, x, seed=17, R=17) => { SET.isle(X, R, {x, hill:2.4, flat:10, deep:8, seed, top:n => n < .22 ? 'worn_end_stone' : 'end_stone'}); SET.chorus(X, x-9, -8, 1.1); SET.chorus(X, x+11, -6, 1); SET.chorus(X, x-12, 3, .9); for (const [a,z,h] of [[-7,-5,2],[-8,-5,1],[-7,-6,1],[8,-9,3],[9,-9,1],[8,-8,2],[-10,6,1]]) for (let k=1;k<=h;k++) X.put(x+a, k, z, 'end_stone'); SET.far(X, [[x-34,3,-44,10],[x+34,-7,-40,10],[x+4,10,-74,12]]); };
const LOOK = FOLK.LOOK = {...WASTE, haze:'#2e6a80', hazeK:.55, top:'#081420', key:.4, keyCol:'#fff0e4', amb:.4, rim:.85, fill:.5, rimCol:'#b9a8ff', shadow:15, moteN:40};

// ---------- Enderman ----------
const HOLES = [[0,6],[2,6],[-1,6]], STEPS = [V3(0,.5,2), V3(0,.5,1), V3(0,1.5,1)], THROW = [2.9, 6.1, 9.3], FLY = .34, TOP = V3(0,3,0);
trailer('enderman', {...LOOK, title:'Enderman', dur:18.2, still:4.5, slow:[[4.72,5.02,.45]],
  set(X){ FOLK.wastes(X, 0); for (let y=1;y<=3;y++) X.put(0, y, 0, 'end_cobblestone'); HOLES.forEach(([x, z]) => X.put(x, 0, z, null)); X.E = X.mob('enderman'); X.P = X.player(); X.sw = X.P.hold('sword', .05); X.sh = FOLK.shield(X, X.P); X.B = FOLK.block(X, 'end_stone', 3); X.glow = X.lamp(V3(), '#d8b8ff', .3, 8); },
  upd(t, X){ const {E, P, B} = X, R = THROW.map(q => q + WIND), stand = HOLES.map(([x, z]) => V3(x, 0, z+1.55)); // where it stands behind each block it tears
    // round the foot of the pillar, off in a blink, three throws, then up the steps they make
    const K0 = [[0,1.5,0,-.4],[.7,1.1,0,1.3],[1.5,-.5,0,1.5],[2.2,-1.4,0,.5]], K = [[2.3,...stand[0].toArray()],[5.35,...stand[0].toArray()],[5.95,...stand[1].toArray()],[8.5,...stand[1].toArray()],[9.15,...stand[2].toArray()],[11.7,...stand[2].toArray()],[12.5,0,0,5],[13.5,0,0,3.1],[13.9,0,1,2.05],[14.4,0,1,2],[14.85,0,2,1.05],[20,0,2,1]];
    const near = t < 2.2, ep = kf(near ? K0 : K, t), hop = [[13.5,13.9],[14.4,14.85]].reduce((h, [a, b]) => h + (t > a && t < b ? .35*Math.sin((t-a)/(b-a)*Math.PI) : 0), 0), d = kf(near ? K0 : K, t+.08).sub(kf(near ? K0 : K, t-.08)), mv = Math.hypot(d.x, d.z)/.16, foe = Math.atan2(-ep.x, -ep.z), hitE = 15.75;
    ep.y += hop; if (t > 13.9 && t < 14.4 || t > 14.85) ep.y = t < 14.5 ? 1 : 2; E.at(ep.clone().add(t < hitE ? V3(Math.sin(t*61)*.012, 0, Math.cos(t*53)*.012) : V3()), foe); E.g.visible = t < hitE + .14 && !(t > 2.2 && t < 2.32); E.seq2([[0,mv > .4 ? 'walk' : 'idle']], t); E.hurt(t > hitE ? 1 : 0); E.still = true;
    const i = R.findIndex((r, n) => t >= THROW[n] && t < r + .65), g = near ? GES.reach(.75 + .25*Math.sin(t*9)) : i >= 0 ? t < R[i] ? GES.tear(t - THROW[i]) : GES.hurl(t - R[i]) : t > 15 ? GES.reach(.6*seg(t,15,15.4)) : NONE; X.head = TOP.clone().add(V3(0,1.55,0)); FOLK.pose(E, g, {look:X.head, k:i >= 0 && t < R[i] ? seg(t, THROW[i]+1, THROW[i]+1.3) : 1, mad:1});
    // the ground it throws: out of its hole, over its head, off, and where it comes down it stays
    const hd = FOLK.hands(E); B.forEach((m, n) => { const a = THROW[n], out = a + WIND*OUT, r = R[n], land = STEPS[n], [hx, hz] = HOLES[n], home = V3(hx, -.5, hz), hit = V3(0, n ? 4.05 : 4.2, .55); m.visible = true; m.rotation.set(0,0,0); m.scale.setScalar(1);
      if (t < out){ m.position.copy(home); if (t > a + WIND*DOWN) m.position.add(V3(Math.sin(t*70)*.02, .06*Math.abs(Math.sin((t-a-WIND*DOWN)*26)), 0)); }
      else if (t < r){ const u = seg(t, out, out+.28); m.position.copy(home).lerp(hd, u); m.scale.setScalar(lerp(.98, .62, u)); m.rotation.y = foe*u; X.up[n] = hd.clone(); }
      else if (t < r + FLY){ const u = (t-r)/FLY; m.position.copy(arc(X.up[n] || V3(hx,3.4,hz+1.5), hit, u, .25)); m.scale.setScalar(lerp(.62, .8, u)); m.rotation.set(-u*2.2, 0, 0); }
      else { const h = Math.sqrt(2*(hit.y - land.y)/20), u = cl((t-r-FLY)/h), v = u < 1 ? 0 : Math.exp(-(t-r-FLY-h)*9)*Math.abs(Math.sin((t-r-FLY-h)*16))*.08; m.position.set(land.x, lerp(hit.y, land.y, u*u) + v, lerp(hit.z, land.z, Math.sqrt(u))); m.scale.setScalar(lerp(.8, 1, u)); m.rotation.x = -2.2*(1-ss(u)); } });
    // him, on his three blocks: hit by the first; the shield is up for the others; then they are steps, and the sword has to do
    P.at(TOP.x, TOP.y, TOP.z); P.walk(t, 0); const at = near ? E.g.position.clone().add(V3(0,2.6,0)) : t > 11.7 && t < 13 ? V3(0,1.4,1.6) : E.g.position.clone().add(V3(0,2.5,0)); P.face(E.g.position.clone().setY(3)); P.look(at, 1); P.hurt(t > R[0]+FLY && t < R[0]+FLY+.4 ? 1 : 0);
    const k1 = seg(t,R[0]+FLY,R[0]+FLY+.1)*(1-seg(t,R[0]+FLY+.35,R[0]+FLY+.9)); P.g.rotation.order = 'YXZ'; P.g.rotation.x = -.3*k1; P.g.position.z = -.16*k1; P.parts.right_arm.rotation.z += .7*k1; const up = seg(t,7.0,7.25)*(1-seg(t,8.7,8.95)) + seg(t,10.4,10.65)*(1-seg(t,11.75,12)), jar = [1,2].reduce((q, n) => { const s = t - R[n] - FLY; return s > 0 ? q + Math.exp(-s*8) : q; }, 0); X.sh.visible = true; X.sh.up(up); P.sneak = 0; if (up > .5){ P.g.rotation.x -= .12*jar; P.g.position.z -= .06*jar; }
    P.swing(t, hitE-.12, 1.2);
    X.ep = E.g.position.clone().add(V3(0,1.7,0)); X.pc = TOP.clone().add(V3(0,.9,0)); X.glow.position.copy(E.g.position).add(V3(-.8,2.6,1)); X.b = B[Math.max(0, R.findIndex(r => t < r+1.2))].position.clone(); },
  shots:[
    [0, {on:X => X.pc.clone().lerp(X.ep,.45), a:[0,0,4], at:(X,t,u) => V3(3.9-.5*u, 1.5, 4.6), fov:56, follow:5}],
    [2.25, {on:X => X.ep.clone().add(V3(0,-.35,0)), a:[0,0,4], at:(X,t,u) => V3(3.7-.3*u, 1.0, 5.0+.3*u), fov:52, follow:6, dof:.4}],
    [4.55, {on:X => X.pc.clone().lerp(X.b,.55), a:[0,0,4], at:(X,t,u) => V3(6.4, 2.6, 5.4-.4*u), fov:56, follow:10, hand:2}],
    [6.05, {on:X => X.ep.clone().lerp(X.pc,.16), a:[0,0,4], at:(X,t,u) => V3(1.5-.2*u, 4.9, -2.6), fov:50, follow:6, dof:.3}],
    [7.55, {on:X => X.pc.clone().lerp(X.b,.3).add(V3(0,.05,0)), a:[0,0,4], at:(X,t,u) => V3(-3.2, 3.5, 3.4-.3*u), fov:54, follow:9, hand:2}],
    [9.2, {on:X => X.ep.clone().lerp(X.pc,.45), a:[0,0,4], at:(X,t,u) => V3(-7.6+.4*u, 2.1, 4.0), fov:52, follow:7}],
    [12.1, {on:X => V3(0,1.9,1.8).lerp(X.ep,.3), a:[0,0,4], at:(X,t,u) => V3(5.4-.5*u, 1.7, 4.4-.6*u), fov:54, follow:5}],
    [15.1, {on:X => V3(0,3.8,.6), a:[0,0,4], at:(X,t,u) => V3(3.6, 3.9, 2.4-.3*u), fov:54, follow:6, hand:2}]],
  caps:[[.4,'Up on a pillar you are out of its reach.'],[2.9,'So it tears a block out of the ground'],[4.75,'and throws it.'],[6.9,'A shield stops it.'],[9.4,'But each block stays where it comes down,'],[12.3,'and three of them are steps.'],[16.1,'']],
  cues:[[.5,X => X.snd('peeled/ambient',.6,1.3)],[2.2,X => FOLK.blink(X, V3(-1.4,0,.5))],[2.33,X => FOLK.blink(X, V3(0,0,7.5))],
    ...THROW.flatMap((a, n) => { const [hx, hz] = HOLES[n], h = V3(hx, .05, hz), r = a + WIND; return [[a+.02, X => { X.up = X.up || []; }],[a+WIND*DOWN, X => { X.snd('custodian/crack', .5, 1.2); X.bits('end_stone', h, 5, {sp:1.2}); }],[a+WIND*OUT, X => { X.snd('custodian/crack', .9, .8); X.shake(.4); X.bits('end_stone', h, 16, {sp:2.4, up:2.6}); X.emit('poof', h, {n:10, flat:true, r:.4, v:[0,.4,0], sp:1.2, size:.4, life:.7, col:'#d8d6ae', add:false, op:.5}); }],[r, X => X.snd('stilled/hurl', 1, 1.05)],
      [r+FLY, X => { X.shake(n ? .7 : 1.1); X.snd(n ? 'shellward/bash' : 'custodian/crack', .9, n ? 1.2 : 1); X.bits('end_stone', V3(0,4,.7), 14, {sp:3}); if (!n) X.emit('crit', V3(0,4.1,.5), {n:14, sp:2.6, v:[0,.8,-.6], size:.2, life:.5, g:5}); }],[r+FLY+.52-(n === 2 ? .09 : 0), X => { X.shake(.45); X.snd('threshold_keeper/step', .5, 1.35); X.emit('poof', STEPS[n].clone().add(V3(0,-.4,0)), {n:10, flat:true, r:.5, v:[0,.3,0], sp:1.4, size:.4, life:.6, col:'#d8d6ae', add:false, op:.5}); }]]; }),
    ...[12.1,12.5,12.9,13.3].map(a => [a, X => X.snd('peeled/step',.5,1.1)]),[14.9,X => X.snd('peeled/ambient',.8,1.4)],[15.75,X => { X.shake(.8); X.emit('crit', V3(0,4,.9), {n:16, sp:2.8, v:[0,.7,.6], size:.2, life:.5, g:5}); }],[15.9,X => FOLK.blink(X, V3(0,2,1))]],
  more:[
    // stare until it looks back, lower your eyes: it bows, and for a minute it minds no eyes of yours
    {dur:11.4, set(X){ const O = 200; FOLK.wastes(X, O, 23); X.E2 = X.mob('enderman'); X.P2 = X.player('noor'); },
      upd(t, X){ const E = X.E2, P = X.P2, O = 200, e0 = V3(O-.3,0,0), p0 = V3(O+.5,0,4.9), back = 1.9, low = 3.7, bow = 4.6; X.glow.position.set(O+1.6,2.7,1.8);
        const K = [[0,O+2.2,0,8.4],[1.3,p0.x,0,p0.z],[20,p0.x,0,p0.z]]; P.path(K, t); P.face(e0); const dn = seg(t,low,low+.35)*(1-seg(t,7.6,8.1)); P.look(E.g.position.clone().add(V3(0,2.6,0)).lerp(p0.clone().add(V3(-.1,-.2,-1.0)), dn), 1); P.g.rotation.x = 0;
        const to = yaw(e0, p0), Y0 = -2.0, yw = lerp(Y0, to, seg(t,back+.35,back+1.0)) + 1.25*seg(t,8.9,9.6), K2 = [[9.2,e0.x,0,e0.z],[11.6,O+2.6,0,-.9]], ep = t < 9.2 ? e0 : kf(K2, t); E.at(ep, t > 9.6 ? yaw(e0, V3(O+2.6,0,-.9)) - .1 : lerp(yw, yw, 1)); E.seq2([[0,'idle'],[9.3,'walk']], t); E.g.visible = true; E.still = t > 1.6 && t < 8;
        FOLK.pose(E, t > bow && t < bow+2.2 ? GES.bow(t-bow) : NONE, {look:p0.clone().add(V3(0,1.6,0)), k:seg(t,back,back+.25)*(1-seg(t,8.6,9.1))}); X.e = ep.clone().add(V3(0,2.1,0)); X.pp = P.g.position.clone().add(V3(0,1.45,0)); },
      shots:[[0, {on:X => X.pp.clone().lerp(X.e,.55), a:[0,0,4], at:(X,t,u) => V3(203.9-.5*u, 1.8, 5.9-.4*u), fov:50, follow:5}],
        [1.75, {on:X => X.e.clone().add(V3(0,.25,0)), a:[0,0,4], at:(X,t,u) => V3(200.9, 1.75, 3.7-.7*u), fov:44, dof:.7}],
        [3.5, {on:X => X.pp.clone().add(V3(0,0,0)), a:[0,0,4], at:(X,t,u) => V3(199.4, 1.35, 2.5+.1*u), fov:44, dof:.6}],
        [4.5, {on:X => X.e.clone().lerp(X.pp,.42).add(V3(0,-.3,0)), a:[0,0,4], at:(X,t,u) => V3(205.0-.3*u, 1.6, 2.9), fov:54, dof:.3}],
        [7.5, {on:X => X.e.clone().lerp(X.pp,.2).add(V3(0,-.2,0)), a:[0,0,4], at:(X,t,u) => V3(201.9+.2*u, 2.0, 7.0-.2*u), fov:48, follow:4}]],
      caps:[[.4,'Stare at one, and first it looks back.'],[3.6,'Lower your eyes,'],[4.8,'and it bows.'],[7.7,'For a minute it won’t mind your eyes.'],[11,'']],
      cues:[[1.95,X => X.snd('peeled/ambient',.7,1.25)],[4.65,X => X.snd('peeled/ambient',.6,.85)],[9.5,X => X.snd('peeled/step',.4,1.1)],[10,X => X.snd('peeled/step',.4,1.05)],[10.5,X => X.snd('peeled/step',.4,1.1)]]},
    // a block out of your hand for the one it carries; with nothing in its hands, once a day, something it found
    {dur:12.4, uses:X => [X.E2, X.P2], set(X){ X.E3 = X.mob('enderman'); X.old = FOLK.block(X, 'breath_moss'); X.mine = FOLK.block(X, 'end_cobblestone', 2); X.pe = item(X, 'pearl', .03); },
      upd(t, X){ const E = X.E2, F = X.E3, P = X.P2, O = 200, e0 = V3(O-.4,0,-.6), f0 = V3(O+4.6,0,.2), p1 = V3(O+.2,0,1.95), p2 = V3(O+4.1,0,2.8), T1 = 2.4, T2 = 8.3; X.glow.position.set(O+(t < 5 ? 1.4 : 5.6),2.7,2.4);
        P.path([[0,O+1.4,0,5.8],[1.5,p1.x,0,p1.z],[5.1,p1.x,0,p1.z],[7,p2.x,0,p2.z],[20,p2.x,0,p2.z]], t); if (t > 1.2 && t < 5.1) P.face(e0); if (t > 6.7) P.face(f0); const who = t < 5.1 ? E : F, off = Math.max(seg(t,1.5,1.8)*(1-seg(t,T1+.1,T1+.45)), seg(t,7.2,7.5)*(1-seg(t,T2+.1,T2+.45))); P.look(who.g.position.clone().add(V3(0,2.1,0)), t < 5 || t > 6.4 ? 1 : 0); P.parts.right_arm.rotation.x = lerp(P.parts.right_arm.rotation.x, -1.35, off);
        E.at(e0, yaw(e0, p1)); F.at(f0, yaw(f0, p2)); F.g.visible = E.g.visible = true; E.seq2([[0,'idle']], t); F.seq2([[0,'idle',1,1.7]], t);
        const two = (M, T, p, had) => FOLK.pose(M, t > T && t < T+1.3 ? FOLK.mix(had ? GES.carry : NONE, FOLK.mix(GES.give(t-T), GES.carry, seg(t,T+.9,T+1.3)), seg(t,T,T+.2)) : t >= T+1.3 || had ? GES.carry : NONE, {look:p.clone().add(V3(0,1.5,0)), k:seg(t,T-1.2,T-.8)}); two(E, T1, p1, true); two(F, T2, p2, false);
        P.g.updateMatrixWorld(true); const hand = P.parts.right_arm.localToWorld(V3(0,-.78,.14)), fly = (m, T, M, vis, s0) => { const u = seg(t, T, T+.32); m.visible = vis; m.position.copy(hand).lerp(FOLK.hands(M), u); m.scale.setScalar(lerp(s0, .5, u)); m.rotation.set(0, lerp(P.g.rotation.y, M.g.rotation.y, u), 0); }; fly(X.mine[0], T1, E, true, .3); fly(X.mine[1], T2, F, t > 5.4, .3);
        const drop = (m, T, from, p, sc) => { const u = cl((t-T)/.5), g = p.clone().lerp(from.clone().setY(0), .3).setY(.32); if (t < T) return false; m.position.copy(arc(from, g, u, .35)); m.position.y += u >= 1 ? .05*Math.sin(t*3) : 0; const q = seg(t, T+1.25, T+1.5); m.position.lerp(p.clone().setY(.8), q); m.rotation.set(0, t*2.2, 0); m.visible = q < 1; if (sc) m.scale.setScalar(sc); return true; };
        const eh = FOLK.hands(E); X.old.visible = true; if (!drop(X.old, T1+.12, e0.clone().add(V3(.2,1.4,.5)), p1, .27)){ X.old.position.copy(eh); X.old.scale.setScalar(.5); X.old.rotation.set(0, E.g.rotation.y, 0); } X.pe.visible = false; drop(X.pe, T2+.3, f0.clone().add(V3(0,1.4,.5)), p2);
        X.e = e0.clone().add(V3(0,1.7,0)); X.f = f0.clone().add(V3(0,1.7,0)); X.pp = P.g.position.clone().add(V3(0,1.2,0)); },
      shots:[[0, {on:X => X.e.clone().lerp(X.pp,.4), a:[0,0,4], at:(X,t,u) => V3(203.2-.4*u, 1.5, 1.9), fov:52, follow:5}],
        [2.0, {on:X => X.e.clone().lerp(X.pp,.5).add(V3(0,-.1,0)), a:[0,0,4], at:(X,t,u) => V3(202.7-.2*u, 1.35, 1.1), fov:50, dof:.4}],
        [4.9, {on:X => X.f.clone().lerp(X.pp,.45), a:[0,0,4], at:(X,t,u) => V3(207.0, 1.7, 5.0-.5*u), fov:52, follow:5}],
        [7.9, {on:X => X.f.clone().lerp(X.pp,.5).add(V3(0,-.1,0)), a:[0,0,4], at:(X,t,u) => V3(207.2-.3*u, 1.35, 2.3), fov:50, dof:.4}]],
      caps:[[.4,'Hold out a block to a calm one,'],[2.5,'and it swaps you the one it carried.'],[5.6,'One with nothing in its hands'],[8.4,'has something it found. Once a day.'],[12,'']],
      cues:[[2.42,X => { X.snd('custodian/crack',.35,1.6); }],[2.9,X => X.snd('peeled/ambient',.5,1.3)],[3.95,X => X.snd('tear_cube/squish',.3,1.8)],[8.32,X => X.snd('custodian/crack',.35,1.6)],[8.9,X => X.snd('peeled/ambient',.5,1.2)],[10.15,X => X.snd('tear_cube/squish',.3,1.9)]]},
    // a dragon passes over
    {dur:9.6, set(X){ const O = 400; FOLK.wastes(X, O, 31); X.M = [0,1,2].map(() => X.mob('enderman')); X.D4 = X.mob('wild-dragon', {s:.8}); X.dl = X.lamp(V3(), '#c9dcff', 0, 22); X.cb = FOLK.block(X, 'end_stone'); },
      upd(t, X){ const O = 400, D = X.D4, SV = window.TR.SV, at = [V3(O-1.5,0,1.2), V3(O+1.3,0,-.6), V3(O+3.6,0,2.2)], yw = [.6,-.4,-1.1], on = [2.7,2.95,3.15], len = [3.9,3.7,4.1]; X.glow.position.set(O,2.8,3.4);
        X.M.forEach((E, i) => { const walk = i === 2 && t < 1.6, p = i === 2 ? kf([[0,O+5.6,0,3.4],[1.6,at[2].x,0,at[2].z],[20,at[2].x,0,at[2].z]], t) : at[i]; E.g.visible = true; E.at(p, i === 2 && t < 1.9 ? yaw(V3(O+5.6,0,3.4), at[2]) : yw[i]); E.seq2([[0,walk ? 'walk' : 'idle',1,i*1.3]], t); E.still = t > 2;
          const s = t - on[i], g = s > 0 && s < len[i] ? GES.cower(s, len[i]) : NONE, b = i === 0 ? GES.carry : NONE; FOLK.pose(E, i === 0 ? {...FOLK.mix(b, g, g.hold*.85)} : g, {look:D.g.position, k:(1-seg(t,on[i],on[i]+.2))*seg(t,1.9+i*.12,2.2+i*.12) + .8*seg(t,on[i]+len[i]+.3,on[i]+len[i]+.7)}); });
        X.cb.visible = true; X.cb.position.copy(FOLK.hands(X.M[0])); X.cb.scale.setScalar(.5); X.cb.rotation.set(0, yw[0], 0);
        D.way = SV.RAG; D.still = true; D.g.visible = t > .4 && t < 8.4; SV.fly(D, t, {id:'fo', s:.8, K:[[0,O-30,17,-42],[2.6,O-10,11,-15],[4.3,O+1,8.2,1],[6,O+11,11,17],[8.6,O+30,19,44]], st:[[0,'FLY']]}); SV.look(D, null); X.dl.intensity = 1.6; X.dl.position.copy(D.g.position).add(V3(1,-4,4)); X.key.intensity = X.k0 = X.k0 || X.key.intensity; X.key.intensity = X.k0*(1 - .55*ss(cl(1-Math.abs(t-4.3)/.9)));
        X.m = V3(O+.9,1.3,.8); X.d = D.g.position.clone(); },
      shots:[[0, {on:X => X.m.clone().add(V3(0,.6,0)), a:[0,0,4], at:(X,t,u) => V3(400.4+.3*u, 1.2, 8.6-.4*u), fov:52}],
        [1.95, {on:X => X.m.clone().lerp(X.d, .2).add(V3(0,.3,0)), a:[0,0,4], at:(X,t,u) => V3(402.2, .7, 8.4), fov:62, follow:4}],
        [4.75, {on:X => X.m.clone().add(V3(-1.2,-.1,0)), a:[0,0,4], at:(X,t,u) => V3(397.4+.4*u, .8, 5.0-.3*u), fov:50, dof:.4}],
        [6.6, {on:X => X.m.clone().add(V3(0,.7,0)), a:[0,0,4], at:(X,t,u) => V3(404.6-.2*u, 1.5, 6.6), fov:52}]],
      caps:[[1.2,'When a dragon goes over,'],[3.1,'they bend low.'],[5.6,'They were its own, once.'],[9.1,'']],
      cues:[[2.2,X => X.snd('wild_dragon/flap',.5,.85)],[3.3,X => X.snd('wild_dragon/flap',.8,.85)],[2.8,X => X.snd('peeled/ambient',.6,1.4)],[4.3,X => { X.snd('wild_dragon/flap',1,.85); X.shake(.5); X.emit('poof', V3(400.8,.2,1), {n:18, flat:true, r:2, shell:true, v:[0,.4,0], sp:2.4, size:.5, life:.9, col:'#d8d6ae', add:false, op:.4}); }],[5.4,X => X.snd('wild_dragon/flap',.6,.85)]]}]});
}
