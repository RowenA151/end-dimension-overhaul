// Trailers for the End Cities: the Stilled.
{
const {trailer, SET, TH, V3, ss, seg, cl, lerp, kf, yaw, arc, hn} = window.TR, {WASTE, item} = window.TRSETS, PI = Math.PI;

// ---------- the Stilled: an Enderman held so long it came to rest, chained in the dragons' cities to keep their walls ----------
const ST = {
  WALK:.882, RUN:2.349, // blocks a second its clips' feet are planted at (Stilled.java)
  IRONS:['collar','shackle_left','shackle_right','hod'],
  // ground covered along a path's keys, and the clip wound on by it, so no foot slides
  trod(K, t){ let s = 0; for (let i=1;i<K.length;i++) s += Math.hypot(K[i][1]-K[i-1][1], K[i][3]-K[i-1][3])*seg(t, K[i-1][0], K[i][0]); return s; },
  step(t0, clip, K, t, v=.882){ return [t0, clip, 1e-9, ST.trod(K, t)/v]; },
  turn(Y, t){ let y = Y[0][1]; for (let i=1;i<Y.length;i++){ const d = Y[i][1]-y; y += Math.atan2(Math.sin(d), Math.cos(d))*seg(t, Y[i][0]-(Y[i][2] || 1), Y[i][0]); } return y; },
  // a footfall each half cycle of its walk (.53 of a block), and the chain dragging after some of them, as cues
  falls(K, o={}){ const out = [], half = (o.v || .882)*(o.L || 1.2)/2; let n = Math.floor(ST.trod(K, Math.max(0, K[0][0]))/half) + 1; for (let t=Math.max(0, K[0][0]);t<K[K.length-1][0];t+=.02) if (ST.trod(K, t) >= n*half){ n++; const k = n; out.push([+t.toFixed(2), o.free ? X => X.snd('stilled/step', .5) : k % 3 ? X => X.snd('stilled/step', .6) : X => { X.snd('stilled/step', .6); X.snd('stilled/chain', .4); }]); } return out; },
  wear(A, free, load){ if (!A.ready) return; for (const n of ST.IRONS) A.bone(n).visible = !free; A.bone('load').visible = !!load; },
  // its gaze: slow and small, from the neck as much as the head
  gaze(A, p, k=1){ if (!A.ready || k <= 0) return; const e = A.wpos('head'), y = Math.atan2(p.x-e.x, p.z-e.z) - A.g.rotation.y, a = cl(Math.atan2(Math.sin(y), Math.cos(y)), -1, 1)*k, q = cl(Math.atan2(p.y-e.y, Math.hypot(p.x-e.x, p.z-e.z)), -.5, .5)*k; A.bone('neck').rotation.y += a*.35; A.bone('head').rotation.y += a*.6; A.bone('head').rotation.x += q*.7; },
  // sets its block higher than its chest: its arms and the block go up together, k 0..1
  reach(A, k){ if (!A.ready || k <= 0) return; for (const s of ['left','right']) A.bone('upper_arm_'+s).rotation.x += .62*k; A.bone('load').position.y += 11*k; A.bone('load').position.z -= 1.5*k; A.bone('head').rotation.x += .16*k; },
  dust(X, p, n=14){ X.bits('purpur_block', p, n, {sp:1.6, up:1.2}); X.emit('poof', p, {n:10, r:.35, sp:.5, v:[0,.1,0], size:.3, life:.9, col:'#c79ad0', add:false, op:.5}); },
  hitDust(X, p){ X.emit('crit', p, {n:12, sp:2.6, v:[0,1,0], size:.2, life:.5, g:5}); },
};
// a room of a living city: end stone brick, a band of purpur at the height of its hands, two slits for the light, a door
// to the ledge outside (+z) and one to the next room (+x). The cell at (-8, 3, 0) is left open: X.plug fills it.
const DAY = [-20, 7, 2]; // the light comes in low, over the wall it keeps
const room = X => {
  const slit = z => z === -3 || z === 5;
  for (let x=-8;x<=8;x++) for (let z=-9;z<=9;z++){
    X.put(x, 0, z, Math.abs(x) === 7 || Math.abs(z) === 8 ? 'end_stone_bricks' : (x === 0 || x === 1) && z > -5 ? 'end_stone_bricks' : 'purpur_block'); X.put(x, -1, z, 'end_stone_bricks'); X.put(x, 7, z, x % 4 === 0 ? 'purpur_pillar' : 'end_stone_bricks');
    if (Math.abs(x) < 8 && Math.abs(z) < 9) continue;
    for (let y=1;y<=6;y++){ const corner = Math.abs(x) === 8 && Math.abs(z) === 9;
      if (x === -8 && slit(z) && y > 2 && y < 6) continue; if (x === -8 && z === 0 && y === 3) continue; if (z === 9 && (x === 1 || x === 2) && y < 4) continue; if (x === 8 && (z === -2 || z === -1) && y < 4) continue;
      X.put(x, y, z, corner ? 'purpur_pillar' : y === 3 || y === 6 ? 'purpur_block' : 'end_stone_bricks'); } }
  for (const [x,z] of [[4,-6],[4,5],[-4,-7]]) for (let y=1;y<=6;y++) X.put(x, y, z, 'purpur_pillar');
  // the next room, and the ledge outside
  for (let x=9;x<=15;x++) for (let z=-6;z<=3;z++){ X.put(x, 0, z, 'purpur_block'); X.put(x, 7, z, 'end_stone_bricks'); if (x === 15 || z === -6 || z === 3) for (let y=1;y<=6;y++) if (!(z === -6 && x === 12 && y > 2 && y < 6)) X.put(x, y, z, y === 3 ? 'purpur_block' : 'end_stone_bricks'); }
  for (let x=-3;x<=6;x++) for (let z=10;z<=14;z++){ X.put(x, 0, z, 'end_stone_bricks'); if (z === 14 || x === -3 || x === 6) X.put(x, 1, z, 'purpur_slab'); }
  for (const [x,y,z] of [[7,4,6],[7,4,-7]]) X.put(x, y, z, 'end_rod');
  SET.far(X, [[-40,-4,4,10],[6,-6,60,12],[-24,2,46,8],[34,4,54,9]]);
};
// a block of its own in the light glares; this one is toned down
const dull = g => { g.traverse(m => { if (m.isMesh){ m.material = m.material.clone(); m.material.color.multiplyScalar(.6); m.castShadow = true; } }); return g; };
const POOF = (X, p, n=12, sp=2) => X.emit('poof', p, {n, r:.4, flat:true, v:[0,.3,0], sp, size:.38, life:.7, col:'#c9b4cf', add:false, op:.55});
// what every scene in the room shares: the light in its slits, and the one that comes in where a block is missing
const light = (X, open=0, k=1) => { X.key.intensity = 1.5*k; X.plug.visible = open < .5; X.s1.set(V3(-8.2,4.4,-3), V3(-1,1.2,-3.8), .55*k); X.s2.set(V3(-8.2,4.4,5), V3(-1,1.2,4.2), .55*k); X.s3.set(V3(-8.3,2.6,0), V3(-1,.1,-.8), .7*open*k); X.hl.intensity = .55*open*k; };

const K1 = [[-2.4,-1.2,0,-3.2],[3.2,-6.4,0,-3.2]], K2 = [[5.9,-6.4,0,-3.2],[9.6,-3.4,0,-1.7]], K3 = [[11.9,-3.4,0,-1.7],[14.6,-5.35,0,-.3]], K4 = [[19.6,-2.7,0,-.45],[23.3,-6.35,0,-.02]];

// ---------- the player, knocked about ----------
// a shove: off its feet for a moment, heels first, arms out, then upright again
const shoved = (P, a, b, t, t0, d=.6) => { const u = cl((t-t0)/d), w = 1 - seg(t, t0+d, t0+d+.6), q = P.parts; if (t < t0) return; P.g.position.copy(arc(a, b, 1-(1-u)*(1-u), .42)); P.g.rotation.y = yaw(b, a); P.g.rotation.x = -.42*w; const f = Math.sin(t*15)*w; q.left_arm.rotation.set(-1.3*w+.2*f, 0, -.8*w); q.right_arm.rotation.set(-1.2*w-.2*f, 0, .8*w); q.left_leg.rotation.x = -.7*w+.25*f; q.right_leg.rotation.x = .25*w-.25*f; };
// a slam: flat on the back, and up again from t1
const floored = (P, a, b, t, t0, t1) => { const e = cl((t-t0)/.62), r = seg(t,t1,t1+.7), q = P.parts, f = Math.sin(t*16)*(1-e); P.g.position.copy(arc(a, b, e, .95)); P.g.rotation.y = yaw(b, a); P.g.rotation.x = -1.45*seg(e,0,.7)*(1-r); P.g.position.y += .2*seg(e,.4,1)*(1-r); q.left_leg.rotation.x = (-.45+f*.5)*(1-r); q.right_leg.rotation.x = (-.2-f*.5)*(1-r) - .5*Math.sin(r*PI); q.left_arm.rotation.set((-1.2+f)*(1-r), 0, -.9*(1-r)); q.right_arm.rotation.set((-1.2-f)*(1-r)-.3, 0, .9*(1-r)); };
const reset = X => { const P = X.P; X.A.g.visible = true; P.g.visible = true; P.g.rotation.x = P.g.rotation.z = 0; P.g.position.y = 0; X.pk.visible = false; X.sw.visible = false; X.drop.visible = false; X.drop.scale.setScalar(1); X.key.color.set('#ffe9d2'); X.A.hurt(0); P.hurt(0); X.fill.intensity = .95; };
// the shirt is the brightest thing in these rooms otherwise
const dim = P => P.parts.body.material.color.multiplyScalar(.68);
const ready = (P, k=1) => { P.parts.right_arm.rotation.x -= .55*k; P.parts.left_leg.rotation.x += .2*k; P.parts.right_leg.rotation.x -= .2*k; };

// ---------- its rest: the hod heaved higher, and a hand it doesn't know ----------
const REST = {dur:8.3, uses:X => [X.A, X.P],
  upd(t, X){ const A = X.A, P = X.P, S = V3(-4.3,0,4.7); reset(X); light(X); X.pk.visible = true;
    A.at(S, -PI/2); A.seq2([[0,'idle_shift',1,.2],[3.1,'idle',1,3],[3.9,'idle_hands']], t, .4); ST.wear(A, false, false);
    P.path([[.3,-1.2,0,1.6],[2.3,-5.55,0,4.1],[2.7,-5.75,0,4.6],[4.5,-5.75,0,4.6],[5.4,-5.3,0,2.7],[9,-5.3,0,2.7]], t); const H = A.ready ? A.wpos('head') : V3(); if (t > 2.2 && t < 4.6) P.g.rotation.y = lerp(P.g.rotation.y, PI/2, seg(t,2.2,2.6)); if (t > 5.2) P.g.rotation.y = lerp(0, .55, seg(t,5.2,5.7)) + (t < 5.7 ? PI*(1-seg(t,5.2,5.7)) : 0); P.look(H.clone().add(V3(0,-.1,0)));
    const lean = seg(t,2.6,3)*(1-seg(t,4.2,4.5)), wv = seg(t,3.0,3.25)*(1-seg(t,4.0,4.3)); P.g.rotation.x = .16*lean; if (wv > 0) P.parts.left_arm.rotation.set(-2.25*wv, 0, (-.15+.35*Math.sin(t*13))*wv);
    dim(P); X.hd = H; X.hn = A.ready ? A.wpos('hand_right') : V3(); X.p = P.g.position.clone().add(V3(0,1.6,0)); },
  shots:[[0, {on:X => X.hd.clone().add(V3(.35,-.35,0)), a:[0,0,3], at:(X,t,u) => V3(-3.0-.3*u,1.05,7.1-.2*u), fov:44}],
    [2.45, {on:X => X.hd.clone().lerp(X.p,.5).add(V3(0,-.12,0)), a:[0,0,3], at:(X,t,u) => V3(-5.1-.1*u,1.45,2.0+.1*u), fov:44}],
    [4.75, {on:X => X.hd.clone().lerp(X.hn,.5), a:[0,0,3], at:(X,t,u) => V3(-6.55+.2*u,1.45,5.3-.2*u), fov:47, focus:(X,t) => X.hn.clone().lerp(X.hd, seg(t,6.9,7.4))}]],
  caps:[[.4,'Between blocks, it rests.'],[2.6,'Look it in the eye if you like.'],[5.0,'It has its own hands to look at.'],[8.1,'']],
  cues:[...[.6,.9,1.2,1.5,1.8,2.1,4.8,5.1].map(k => [k, X => X.snd('the_first/step',.4,1.3)]),[1.05,X => { X.snd('stilled/chain',.8); X.shake(.1); X.bits('purpur_block', V3(-3.7,1.7,4.7), 4, {sp:.8, up:.4}); }],[3.3,X => X.snd('stilled/ambient',.8)],[6.4,X => X.snd('stilled/ambient',.7,1.06)],[8.0,X => X.snd('stilled/chain',.4)]]};

// ---------- one is struck, and the others come ----------
const kB = [[2.75,11.6,0,-2.2],[5.2,7.4,0,-1.5],[8.4,2.3,0,2.0]], kA2 = [[1.75,1.2,0,-2.1],[2.85,.15,0,-.45]], kC = [[2.9,-5.4,0,6.6],[4.9,-4.1,0,4.4]];
const STRUCK = {dur:8.4, slow:[[3.5,3.8,.4]], uses:X => [X.A, X.P],
  set(X){ X.B = X.mob('stilled'); X.C = X.mob('stilled'); X.B.still = X.C.still = true; X.fl = new TH.Group(); X.blk('purpur_block', 0, 0, 0, {g:X.fl, s:.55}); X.s.add(dull(X.fl)); },
  upd(t, X){ const {A, B, C, P} = X, HIT = 1.42, LAND = 3.55, L2 = 6.0; reset(X); light(X); X.sw.visible = true; B.g.visible = C.g.visible = true;
    // the one that is struck
    const v0 = V3(-.95,0,1.0), v1 = V3(-2.75,0,3.55), dA = v0.clone().sub(V3(.15,0,-.45)).normalize(), step = .55*seg(t,3.38,3.56); const pa = kf(kA2, t).addScaledVector(dA, step); A.at(pa, ST.turn([[0,.15],[2.5,yaw(V3(1.2,0,-2.1),v0)-.0,.9],[5.2,yaw(pa,v1),1]], t));
    A.seq2([[0,'idle_load',1,1],[HIT,'hurt'],[1.8,'called',1.2],ST.step(2.3,'run',kA2,t,2.1),[2.88,'shove_windup'],[3.4,'shove'],[4.15,'idle',1,1],[6.8,'idle_shift',1,.6]], t, .1); ST.wear(A, false, t < HIT+.03); A.hurt(t > HIT && t < HIT+.3 ? 1 : 0);
    const D = t - HIT; X.fl.visible = D > 0 && D < .36; X.fl.position.set(1.32, Math.max(.28, 1.3-5.5*D*D), -1.55); X.fl.rotation.set(D*1.2, .15, D*.5);
    // the next room, and the corner
    B.at(kf(kB, t), ST.turn([[0,PI],[3.0,yaw(V3(11.6,0,-2.2),V3(7.4,0,-1.5)),.5],[5.6,yaw(V3(7.4,0,-1.5),V3(2.3,0,2.0)),.8]], t)); B.seq2([[0,'idle_load',1,2],[2.02,'called'],ST.step(2.8,'run',kB,t,2.349),[8.3,'idle']], t, .12); ST.wear(B, false, t < 2.04);
    const w0 = V3(-2.75,0,3.55), dC = w0.clone().sub(V3(-4.1,0,4.4)).normalize(), pc = kf(kC, t).addScaledVector(dC, 1.0*seg(t,5.84,6.02)); C.at(pc, ST.turn([[0,-2.6],[3.2,yaw(V3(-5.4,0,6.6),V3(-4.1,0,4.4)),.8],[5.3,yaw(V3(-4.1,0,4.4),w0),.6]], t)); C.seq2([[0,'idle'],[2.02,'called'],ST.step(2.9,'run',kC,t,2.1),[5.35,'shove_windup'],[5.85,'shove'],[L2,'shove_miss'],[7.1,'idle']], t, .1); ST.wear(C, false, false);
    // the one who struck
    const W2 = V3(-1.75,0,4.9); P.path([[0,-1.6,0,1.9],[1.25,.35,0,-.95],[1.6,.35,0,-.95],[2.5,v0.x,0,v0.z]], t); if (t > .9) P.face(pa); P.swing(t, 1.3, 1.4); ready(P); P.look(A.ready ? A.wpos('head') : pa);
    if (t > LAND) shoved(P, v0, v1, t, LAND); if (t > 4.7 && t < 5.72) P.g.rotation.y = lerp(yaw(v1, v0), yaw(v1, pc), seg(t,4.7,5.05)); if (t >= 5.72){ P.path([[5.72,v1.x,0,v1.z],[6.1,W2.x,0,W2.z],[7.2,W2.x,0,W2.z],[8.2,-.7,0,5.9]], t); P.face(t < 7.2 ? pc : V3(2,0,2)); ready(P); } if (t > 4.6) P.look(t < 6.9 ? (C.ready ? C.wpos('head') : pc) : B.g.position.clone().setY(1.8));
    P.hurt(t > LAND && t < LAND+.3 ? 1 : 0); dim(P);
    X.a = pa.clone().add(V3(0,1.4,0)); X.ah = A.ready ? A.wpos('head') : X.a; X.bh = B.ready ? B.wpos('head') : V3(); X.c = pc.clone().add(V3(0,1.3,0)); X.p = P.g.position.clone().add(V3(0,1.2,0)); },
  shots:[[0, {on:X => X.a.clone().lerp(X.p,.35), a:[0,0,3], at:(X,t,u) => V3(2.9-.2*u,1.3,1.3-.2*u), fov:46, focus:X => X.ah}],
    [1.95, {on:X => X.bh.clone().add(V3(0,-.2,0)), a:[0,0,3], at:(X,t,u) => V3(9.9-.1*u,1.5,-3.5), fov:46, follow:4}],
    [2.85, {on:X => X.a.clone().lerp(X.p,.5).add(V3(0,-.1,0)), a:[0,0,3], at:(X,t,u) => V3(-3.0,1.05,-1.3), fov:52, follow:8, hand:1.5}],
    [4.35, {on:X => X.bh.clone().add(V3(-.4,-.45,0)), a:[0,0,3], at:(X,t,u) => V3(4.7-.7*u,.7,.4), fov:46, follow:6}],
    [5.3, {on:X => X.c.clone().lerp(X.p,.5).add(V3(.1,-.1,0)), a:[0,0,3], at:(X,t,u) => V3(-4.7+.2*u,1.15,7.4), fov:58, follow:7, hand:1.5}],
    [7.05, {on:X => V3(-.9,1.0,3.2), a:[0,0,3], at:(X,t,u) => V3(-2.4+.3*u,2.6,8.2), fov:56}]],
  caps:[[.3,'Strike one'],[1.75,'and every one nearby hears.'],[2.9,'Hands drawn back to its ribs: a shove.'],[5.35,'Step aside,'],[6.05,'and it stumbles.'],[8,'']],
  cues:[[.3,X => X.snd('the_first/step',.4,1.3)],[.7,X => X.snd('the_first/step',.4,1.3)],[1.1,X => X.snd('the_first/step',.4,1.3)],[1.42,X => { X.snd('stilled/hurt'); X.shake(.5); ST.hitDust(X, V3(.9,1.5,-1.7)); }],[1.78,X => { X.snd('stilled/lay',1,.8); X.shake(.2); ST.dust(X, V3(1.32,.3,-1.55), 16); }],[2.02,X => { X.snd('stilled/called'); X.snd('stilled/chain',.7); ST.dust(X, V3(11.5,.6,-2.9), 8); }],[2.88,X => X.snd('stilled/windup')],[3.4,X => X.snd('stilled/shove')],
    [3.55,X => { X.shake(1.1); X.emit('crit', X.p, {n:14, sp:2.8, v:[-1,1,1.4], size:.2, life:.5, g:5}); }],[4.15,X => { X.shake(.3); POOF(X, V3(-2.75,.1,3.55)); }],...[3.1,3.5,3.9,4.3,4.7,5.1,5.5,6.3,6.7,7.1,7.5,7.9].map((k, i) => [k, i % 2 ? X => { X.snd('stilled/step',.7); X.snd('stilled/chain',.5,1.1); } : X => X.snd('stilled/step',.7)]),[5.35,X => X.snd('stilled/windup')],[5.85,X => X.snd('stilled/shove')],[6.15,X => { X.shake(.2); X.snd('stilled/chain',.8); POOF(X, X.c.clone().setY(.1), 8, 1.4); }],[7.3,X => X.snd('stilled/called',.7,.9)]]};

// ---------- both fists ----------
const kB3 = [[2.3,3.4,0,3.0],[3.2,2.3,0,4.75]], kA3 = [[5.4,.8,0,3.0],[8.0,1.5,0,7.5]];
const SLAM = {dur:9.7, slow:[[1.42,1.72,.4],[4.42,4.62,.5]], uses:X => [X.A, X.B, X.C, X.P],
  upd(t, X){ const {A, B, C, P} = X, L1 = 1.55, L2 = 4.5; reset(X); light(X); X.sw.visible = true; X.fl.visible = false;
    const p0 = V3(1.1,0,5.0), p1 = V3(1.5,0,7.6), a0 = V3(.8,0,2.75), fA = yaw(a0,p0), b1 = V3(2.3,0,4.75), aim = V3(1.35,0,6.7), fB = yaw(b1,aim);
    const pa = t < 5.4 ? a0.clone().add(V3(Math.sin(fA)*.25*seg(t,1.35,1.55), 0, Math.cos(fA)*.25*seg(t,1.35,1.55))) : kf(kA3, t); A.at(pa, ST.turn([[0,fA],[6,yaw(a0,V3(1.5,0,7.5)),.6],[9.7,fA+PI-.35,1.2]], t));
    A.seq2([[-.3,'idle'],[.25,'slam_windup'],[1.35,'slam'],[2.55,'idle'],ST.step(5.4,'run',kA3,t,1.9),[8.0,'idle',1,2.2]], t, .1); ST.wear(A, false, false);
    B.at(kf(kB3, t).add(V3(Math.sin(fB)*.3*seg(t,4.3,4.5), 0, Math.cos(fB)*.3*seg(t,4.3,4.5))), ST.turn([[0,yaw(V3(3.4,0,3),p0)],[2.6,yaw(V3(3.4,0,3),b1),.4],[3.4,fB,.4]], t)); B.seq2([[0,'idle',1,2],ST.step(2.3,'walk',kB3,t),[3.2,'slam_windup'],[4.3,'slam'],[L2+.12,'slam_miss'],[6.3,'idle']], t, .1); ST.wear(B, false, false); B.hurt([5.12,5.72].some(k => t > k && t < k+.25) ? 1 : 0); if (B.ready) for (const k of [5.12,5.72]) if (t > k){ const h = Math.exp(-(t-k)*7)*Math.sin((t-k)*16); B.bone('torso').rotation.x -= .25*h; B.bone('head').rotation.y += .3*h; }
    C.at(kf([[0,-4.6,0,2.6],[2.6,-3.0,0,4.0],[7,-3.0,0,4.0]], t), yaw(V3(-3.8,0,3.3), V3(1.3,0,6.4))); C.seq2([ST.step(-1,'walk',[[0,-4.6,0,2.6],[2.6,-3.0,0,4.0]],t),[2.6,'idle']], t); ST.wear(C, false, false);
    // caught by the first; aside of the second, and two blows for it; then out
    P.path(t < L1 ? [[-.4,.6,0,6.2],[.5,p0.x,0,p0.z]] : [[3.6,p1.x,0,p1.z],[3.75,p1.x,0,p1.z],[4.3,.2,0,6.35],[4.75,.75,0,6.0],[5.95,.75,0,6.0],[6.8,1.45,0,8.6],[7.9,1.5,0,12.4],[10,1.5,0,12.4]], t); const AH = A.ready ? A.wpos('head') : pa, BH = B.ready ? B.wpos('head') : b1;
    if (t < L1){ P.face(a0); ready(P, 1); P.look(AH); P.parts.left_arm.rotation.x -= 1.2*seg(t,1.0,1.4); P.g.rotation.x = -.14*seg(t,.7,1.3); } else if (t < 3.6){ floored(P, p0, p1, t, L1, 2.45); P.look(BH, seg(t,2.6,3)); } else if (t < 6){ P.face(t < 4.3 ? b1 : B.g.position); P.look(BH); ready(P); P.swing(t,5.0,1.4); P.swing(t,5.6,1.4); } else { if (t > 7.75) P.g.rotation.y = lerp(0, PI, seg(t,7.75,8.4)); P.look(AH, t > 7.9 ? 1 : 0); }
    P.hurt(t > L1 && t < L1+.35 ? 1 : 0); dim(P); X.fill.intensity = t > 7.75 ? .5 : .95;
    // the void's sparks run into the fists it holds up; its feet dig in
    for (const [M, a, b, f, k] of [[A,.25,1.35,fA,'ga'],[B,3.2,4.3,fB,'gb']]) if (M.ready && t > a && t < b+.2){ const h = M.wpos('hand_left', V3()).lerp(M.wpos('hand_right', V3()), .5), g = cl((t-a)/(b-a)); if (t < b) X.pour(k, 22+46*g, n => { for (let i=0;i<n;i++){ const o = V3(Math.random()-.5, Math.random()-.5, Math.random()-.5).normalize().multiplyScalar(1.5); X.emit('end_rod', h.clone().add(o), {n:1, r:0, v:o.multiplyScalar(-2.9).toArray(), sp:.05, drag:0, size:.17, life:.34, col:'#d9c2ff'}); } }); X.pour(k+'s', 14+34*g, n => X.emit('poof', M.g.position.clone().add(V3(-Math.sin(f)*.3,.08,-Math.cos(f)*.3)), {n, r:.35, flat:true, v:[-Math.sin(f)*1.6,.6,-Math.cos(f)*1.6], sp:.5, size:.26, life:.5, drag:1.4, col:'#c9b4cf', add:false, op:.6})); }
    X.a = pa.clone().add(V3(0,1.5,0)); X.ah = AH; X.b = B.g.position.clone().add(V3(0,1.3,0)); X.p = P.g.position.clone().add(V3(0,1.1,0)); X.f1 = a0.clone().add(V3(Math.sin(fA)*1.2,.1,Math.cos(fA)*1.2)); X.f2 = b1.clone().add(V3(Math.sin(fB)*1.25,.1,Math.cos(fB)*1.25)); },
  shots:[[0, {on:X => X.a.clone().add(V3(.1,.3,.2)), a:[0,0,3], at:(X,t,u) => V3(.0+.1*u,.45,5.1-.15*u), fov:58}],
    [1.3, {on:X => X.a.clone().lerp(X.p,.5).add(V3(0,-.2,0)), a:[0,0,3], at:(X,t,u) => V3(-2.3+.2*u,1.0,7.2+.3*u), fov:60, follow:7}],
    [2.75, {on:X => X.b.clone().lerp(X.p,.42).add(V3(0,.15,0)), a:[0,0,3], at:(X,t,u) => V3(4.3,.9,8.1), fov:56, follow:5}],
    [4.22, {on:X => X.f2.clone().add(V3(-.25,.8,-.4)), a:[0,0,3], at:(X,t,u) => V3(1.95-.1*u,.6,8.5-.1*u), fov:54, hand:1.6}],
    [6.15, {on:X => X.p.clone().lerp(X.a,.4).add(V3(0,.1,0)), a:[0,0,3], at:(X,t,u) => V3(-1.7,1.25,7.4), fov:56, follow:5}],
    [7.75, {on:X => V3(1.5,1.65,8.2), a:[0,0,3], at:(X,t,u) => V3(2.5-.2*u,1.7,14.0-.5*u), fov:36, focus:X => X.ah}]],
  caps:[[.3,'Fists over its head: get clear.'],[2.9,'Once they fall it cannot turn. Step aside.'],[4.7,'Miss, and it is slow to rise.'],[6.6,'It will not follow you far.'],[9.4,'']],
  cues:[[.25,X => X.snd('stilled/haul')],[1.35,X => X.snd('stilled/slam')],[1.55,X => { X.shake(1.7); X.bits('purpur_block', X.f1, 20, {sp:3.6, up:2.4}); POOF(X, X.f1, 18, 3); X.emit('crit', X.p, {n:12, sp:2.8, v:[0,1,1.6], size:.2, life:.5, g:5}); }],[2.17,X => { X.shake(.5); POOF(X, V3(1.5,.1,7.6), 10, 1.4); }],...[2.5,3.0].map(k => [k, X => X.snd('stilled/step',.6)]),[3.2,X => X.snd('stilled/haul',1,1.06)],[4.3,X => X.snd('stilled/slam')],[4.5,X => { X.shake(1.2); X.bits('purpur_block', X.f2, 24, {sp:3.8, up:2.6}); POOF(X, X.f2, 20, 3); }],
    ...[5.12,5.72].map(k => [k, X => { X.snd('stilled/hurt',1,1.05); X.shake(.4); ST.hitDust(X, X.b.clone().add(V3(-.3,-.1,.3))); }]),...[5.8,6.3,6.8,7.3,7.8].map((k, i) => [k, i % 2 ? X => { X.snd('stilled/step',.6); X.snd('stilled/chain',.5); } : X => X.snd('stilled/step',.6)]),[8.7,X => X.snd('stilled/ambient',.7)],[9.3,X => X.snd('stilled/chain',.4)]]};

// ---------- its end ----------
const DEATH = {dur:7.6, uses:X => [X.A, X.P],
  set(X){ X.dr = [0,1].map(() => { const g = new TH.Group(); X.blk('purpur_block', 0, 0, 0, {g, s:.27}); X.s.add(dull(g)); return g; }); X.ch = new TH.Group(); X.blk('chain', 0, 0, 0, {g:X.ch, s:.6}); X.s.add(X.ch); X.xo = [0,1,2].map(() => item(X, 'xp-orb', .016)); },
  upd(t, X){ const A = X.A, P = X.P, S = V3(-2.3,0,4.45), T0 = 1.2; reset(X); light(X); X.sw.visible = t < 5.2;
    A.at(S, 1.35); A.g.visible = t < T0+2.65; A.seq2([[0,'idle',1,2],[.35,'hurt'],[.8,'idle',1,2],[T0,'death']], t, .1); ST.wear(A, false, false); A.hurt(t > .35 && t < .65 || t > T0 && t < T0+.35 ? 1 : 0);
    P.path([[0,-.75,0,4.75],[1.6,-.75,0,4.75],[2.4,.0,0,5.0],[4.0,.0,0,5.0],[5.4,-1.4,0,4.65],[9,-1.4,0,4.65]], t); P.face(S); P.look(t < T0+.4 ? (A.ready ? A.wpos('head') : S) : V3(S.x,.3,S.z)); P.swing(t,.25,1.4); P.swing(t,1.1,1.4); if (t < 1.6) ready(P); else P.parts.right_arm.rotation.x -= .15;
    const st = seg(t,5.3,5.9)*(1-seg(t,6.5,7.0)), up = seg(t,6.4,7.1); P.g.rotation.x = .3*st; P.parts.left_leg.rotation.x += .3*st; P.parts.right_leg.rotation.x -= .5*st; P.parts.right_arm.rotation.x -= .9*st + 1.05*up; if (up > 0) P.look(V3(-1.85,1.15,4.6), up);
    const D = t - (T0+2.65), bob = Math.sin(t*2.4)*.05; X.dr.forEach((g, i) => { g.visible = D > 0; g.position.copy(arc(V3(S.x,.5,S.z), V3(S.x-.45+i*.4,.22,S.z-1.0-.2*i), cl(D/.5), .4)); g.position.y += bob*cl(D); g.rotation.y = t*1.5+i; });
    X.ch.visible = D > 0; X.ch.position.copy(arc(V3(S.x,.5,S.z), V3(S.x+.35,.3,S.z+.15), cl(D/.5), .45)); X.ch.position.y += bob*cl(D); X.ch.rotation.set(0, t*1.2, .35); if (t > 6.1){ P.g.updateMatrixWorld(true); const h = P.parts.right_arm.localToWorld(V3(0,-.62,0)).add(V3(0,-.24,0)); X.ch.position.lerp(h, seg(t,6.1,6.6)); X.ch.rotation.set(.12*Math.sin(t*3), 1.2, .1*Math.sin(t*2.3)); }
    X.xo.forEach((o, i) => { const u = D - .1 - i*.12; o.visible = u > 0 && u < .9; o.position.copy(arc(V3(S.x-.2+i*.2,.4,S.z), P.g.position.clone().add(V3(0,.7,0)), seg(u,.3,.9), .3)); o.lookAt(o.position.clone().add(V3(.3,.1,1))); });
    dim(P); X.a = S.clone().add(V3(0,1.2,0)); X.hd = A.ready ? A.wpos('head') : X.a; X.p = P.g.position.clone().add(V3(0,1.2,0)); },
  shots:[[0, {on:X => X.a.clone().lerp(X.p,.35).add(V3(0,.1,0)), a:[0,0,3], at:(X,t,u) => V3(-.6,1.35,7.3-.2*u), fov:46}],
    [1.3, {on:X => V3(-1.75,.9,4.45), a:[0,0,3], at:(X,t,u) => V3(-1.5-.1*u,.5,7.5-.3*u), fov:48}],
    [4.0, {on:X => V3(-1.9,.75,4.5), a:[0,0,3], at:(X,t,u) => V3(-3.9+.1*u,.9,2.6), fov:46, focus:X => X.ch.position}],
    [6.6, {on:X => V3(-1.45,1.3,4.6), a:[0,0,3], at:(X,t,u) => V3(-2.95,1.3,3.7), fov:46}]],
  caps:[[1.7,'It comes to rest.'],[4.3,'It may leave a little purpur,'],[6.2,'or its chain.'],[7.3,'']],
  cues:[...[.35,1.2].map(k => [k, X => { X.shake(.5); ST.hitDust(X, V3(-1.9,1.5,4.5)); }]),[.35,X => X.snd('stilled/hurt')],[1.2,X => X.snd('stilled/death')],[1.65,X => { X.shake(.3); X.snd('stilled/chain',.8); POOF(X, V3(-2.3,.1,4.45), 8, 1.2); }],[3.05,X => { X.shake(.5); X.snd('stilled/lay',.7,.8); POOF(X, V3(-2.5,.1,5.3), 12, 1.4); }],[3.85,X => X.emit('poof', V3(-2.4,.35,4.9), {n:16, r:.6, sp:.6, v:[0,.6,0], size:.35, life:.8, add:false, op:.7})],[6.2,X => X.snd('stilled/chain',.7,1.2)]]};

// ---------- its dragon dies ----------
const kF = [[8.7,1.5,0,6.3],[12.4,1.5,0,9.7]];
const FREED = {dur:11.6, uses:X => [X.A],
  set(X){ X.ir = ST.IRONS.map(() => { const g = new TH.Group(); g.visible = false; X.s.add(g); return g; }); X.sky = X.lamp(V3(-6.8,4,-3), '#cdb0ff', 0, 12); X.far = X.orb('#ffffff', 4.5); X.far.material.fog = false; X.far.material.color.setRGB(2.6,2.1,3.4); X.far.position.set(-56,33,-28); },
  upd(t, X){ const A = X.A, R = 2.6, S = V3(-4.7,0,-3.3), out = t > 8.7; reset(X); X.P.g.visible = false;
    // far off, over the Eyrie: a light that swells and goes
    const fl = Math.max(0, seg(t,.5,.75)*(1-seg(t,.8,1.5)) + .8*seg(t,1.2,1.4)*(1-seg(t,1.5,2.4))); X.far.visible = fl > .01; X.far.scale.setScalar(.3 + 1.6*fl); light(X, 0, 1 + 2.4*fl); X.key.color.set('#ffe9d2').lerp(new TH.Color('#cdaaff'), cl(fl)); X.sky.intensity = 4*fl;
    A.at(S, -PI/2);
    if (A.ready && !X.irp){ ST.wear(A, false, true); A.pose('idle_load', 0); A.g.updateMatrixWorld(true); X.irp = ST.IRONS.map((n, i) => { const b = A.bone(n), c = b.clone(true); c.position.set(0,0,0); c.rotation.set(0,0,0); c.scale.setScalar(1/16); c.visible = true; c.traverse(m => { if (m.isMesh) m.castShadow = m.receiveShadow = true; }); X.ir[i].add(c); return {p:b.getWorldPosition(V3()), q:b.getWorldQuaternion(new TH.Quaternion())}; }); }
    if (out) A.at(kf(kF, t), 0); A.seq2(out ? [ST.step(8.7,'free_walk',kF,t)] : [[0,'idle_load',1,1.5],[.9,'called',.8],[2.1,'idle_load'],[R,'freed']], t, .25); ST.wear(A, t > R, t < R-.02);
    // the irons, one after another, off it and onto the floor
    const E = [[-.35,.12,.05,1.45,.3,0],[.1,.07,.6,.3,.5,1.3],[-.1,.07,-.65,.2,-.7,1.4],[1.25,.42,.1,-1.15,.1,.1]], G = [0,.08,.14,.16]; if (X.irp) X.ir.forEach((g, i) => { const u = t - R - G[i], q = X.irp[i], e = E[i], T = Math.sqrt(2*(q.p.y - e[1])/12), k = cl(u/T), bn = u > T ? .1*Math.abs(Math.sin(cl((u-T)/.28)*PI)) : 0; g.visible = t > R; g.position.set(lerp(q.p.x, S.x+e[0], k), Math.max(q.p.y - 6*Math.max(0,u)**2, e[1]) + bn, lerp(q.p.z, S.z+e[2], k)); g.quaternion.copy(q.q).slerp(new TH.Quaternion().setFromEuler(new TH.Euler(e[3], -PI/2+PI+e[4], e[5], 'YXZ')), k); });
    const D = t - R; X.drop.visible = D > 0; X.drop.scale.setScalar(2); X.drop.position.set(S.x-.95, Math.max(.27, 1.35-6*Math.max(0,D)**2), S.z+.1); X.drop.rotation.set(0, .3, 0); if (D > .5) X.drop.visible = false; if (!X.drop.visible) X.drop.scale.setScalar(1);
    X.hd = A.ready ? A.wpos('head') : V3(); X.a = A.g.position.clone().add(V3(0,1.4,0)); },
  shots:[[0, {on:X => X.a.clone().add(V3(-.4,.15,0)), a:[0,0,3], at:(X,t,u) => V3(-2.9,1.1,-.6-.3*u), fov:48}],
    [2.3, {on:(X,t) => V3(-4.75,lerp(1.35,.75,seg(t,2.7,3.2)),-3.3), a:[0,0,3], at:(X,t,u) => V3(-6.5+.1*u,.75,-1.3), fov:52}],
    [3.8, {on:X => X.hd.clone().add(V3(-.3,-.4,0)), a:[0,0,3], at:(X,t,u) => V3(-6.7+.1*u,2.45,-4.7+.2*u), fov:44, follow:3}],
    [6.3, {on:X => X.hd.clone().add(V3(0,-.05,0)), a:[0,0,3], at:(X,t,u) => V3(-6.3,1.7-.2*u,-2.7-.1*u), fov:40, follow:3}],
    [8.7, {on:X => V3(-1.4,1.0,3.2), a:[0,0,3], at:(X,t,u) => V3(-5.9,.42,-5.1).lerp(V3(-5.7,.5,-4.8), u), fov:29, focus:(X,t) => V3(-4.3,.3,-3.3).lerp(X.a, seg(t,9.2,10.2)), dof:1.2}]],
  caps:[[.8,'The day its dragon dies,'],[2.7,'its irons fall.'],[4.6,''],[9.0,'It is free. It owes nobody anything.'],[11.3,'']],
  cues:[[.45,X => { X.snd('cluster_dragon/death',.55,.85); X.shake(.4); }],[.95,X => X.snd('stilled/called',.5)],[2.6,X => { X.snd('stilled/freed'); X.shake(.4); X.bits('chain', V3(-4.7,1.6,-3.3), 14, {sp:2.4, up:1}); }],[3.0,X => { X.snd('stilled/lay',.7,.8); ST.dust(X, V3(-5.65,.3,-3.2), 12); }],[3.3,X => { X.snd('stilled/chain',.9); X.shake(.35); POOF(X, V3(-4.6,.1,-3.3), 12, 1.6); }],[3.55,X => { X.snd('stilled/chain',.6,.9); X.shake(.3); POOF(X, V3(-3.5,.1,-3.3), 10, 1.4); }],[5.0,X => X.snd('stilled/ambient',.7,1.1)],[7.0,X => X.snd('stilled/free',.8)],...ST.falls(kF, {free:true})]};

// ---------- where you let it go ----------
const O = 200, kP = [[-1,O-5.2,0,6.2],[3.0,O-.6,0,2.5],[4.6,O-.6,0,2.5],[5.7,O-2.6,0,5.2],[12,O-2.6,0,5.2]], kS = [[-1.6,O-6.4,0,7.3],[3.6,O-1.5,0,3.5],[4.3,O-1.5,0,3.5],[6.9,O-.95,0,.95]];
const AFTER = {dur:11.4, uses:X => [X.A, X.P],
  set(X){ SET.isle(X, 13, {x:O, hill:2.2, flat:8, deep:8, seed:17, top:n => n < .16 ? 'worn_end_stone' : 'end_stone'}); SET.far(X, [[O-26,-3,-34,9],[O+30,5,-44,10],[O+4,-8,-60,12]]);
    // a stretch of an old wall with an opening in it; the crumbled blocks are kept apart, so that they can be made whole
    const H = [1,3,4,4,4,4,4,3,2]; X.cr = []; H.forEach((h, i) => { for (let y=1;y<=h;y++){ const x = O-4+i, gap = (i === 4 || i === 5) && (y === 2 || y === 3); if (gap) continue; const n = hn(i, y, 5), b = i === 1 || i === 7 ? 'purpur_pillar' : 'purpur_block'; if (b === 'purpur_block' && (n > .55 || (i === 3 && (y === 2 || y === 3)) || y === h)) X.cr.push([x, y, 0]); else X.put(x, y, 0, b); } });
    X.cr = X.cr.map(([x,y,z]) => { const a = X.blk('crumbled_purpur', x, y-.5, z), b = X.blk('purpur_block', x, y-.5, z); [a,b].forEach(m => m.traverse(q => { q.castShadow = q.receiveShadow = true; })); return {x, y, a, b}; });
    for (const [x,z,b] of [[-3,1,'crumbled_purpur_slab'],[2,-1,'crumbled_purpur'],[4,1,'crumbled_purpur_slab'],[5,-1,'crumbled_purpur_stairs']]) X.put(O+x, 1, z, b); SET.chorus(X, O-7, -4, 1); SET.chorus(X, O+7, -3, .9);
    X.rope = [...Array(12)].map(() => { const m = new TH.Mesh(new TH.BoxGeometry(.045,.045,1), new TH.MeshLambertMaterial({color:'#8a6a45'})); m.castShadow = true; X.s.add(m); return m; }); X.ol = X.lamp(V3(O,2.4,2.4), '#ffe2c8', .3, 9); },
  upd(t, X){ const A = X.A, P = X.P, late = t > 9.2; reset(X); light(X, 0, .52); X.key.color.set('#ffe9d2'); X.fill.intensity = .5;
    const S0 = V3(O-1.5,0,3.5), W = V3(O-1,1.5,0), LAY = 7.0;
    if (late) A.at(V3(O-.0,0,1.2), PI); else A.at(kf(kS, t), ST.turn([[0,yaw(V3(O-6.4,0,7.3),S0)],[4.0,yaw(S0,V3(O-.6,0,2.5)),.8],[6.0,PI,1.2]], t));
    A.seq2(late ? [[8,'free_idle',1,1]] : [ST.step(-3,'free_walk',kS,t),[3.6,'free_idle'],[4.35,'lift',1.15],ST.step(5.55,'walk_load',kS,t),[LAY,'lay'],[8.8,'free_idle']], t, .3); ST.wear(A, true, t > 4.82 && t < LAY+.7); if (!late) ST.reach(A, seg(t,LAY-.3,LAY+.5)*(1-seg(t,LAY+1.1,LAY+1.7)));
    P.path(late ? [[0,O+1.2,0,1.55],[20,O+1.2,0,1.55]] : kP, t); if (late) P.g.rotation.y = PI*.97; else if (t > 2.8 && t < 4.6) P.g.rotation.y = lerp(yaw(V3(O-5.2,0,6.2),V3(O-.6,0,2.5)), yaw(V3(O-.6,0,2.5),S0)-2*PI, seg(t,2.8,3.5)); else if (t > 5.5) P.face(A.g.position.clone().lerp(P.g.position.clone().add(V3(-2,0,1)), 1-seg(t,5.5,6.1)));
    const AH = A.ready ? A.wpos('head') : V3(); if (late) P.look(t < 10.4 ? V3(O,2.4,-12) : AH); else P.look(AH, seg(t,2.9,3.5)); if (t < 3.7) P.parts.right_arm.rotation.x = -.7 - .5*seg(t,3.0,3.5); if (t > 3.4 && t < 4.5) P.parts.left_arm.rotation.x -= .9*seg(t,3.4,3.7)*(1-seg(t,4,4.4));
    if (late) ST.gaze(A, V3(O+1.5,5.5,-12), .55); else if (t > 3.4 && t < 4.4) ST.gaze(A, P.g.position.clone().add(V3(0,1.6,0)), seg(t,3.4,3.9)*(1-seg(t,4.1,4.4)));
    // the lead, until it is let off
    const on = t < 3.75, a = P.g.position.clone().add(V3(Math.sin(P.g.rotation.y+PI/2)*-.32,1.05,Math.cos(P.g.rotation.y+PI/2)*-.32)), z = A.ready ? A.wpos('neck') : V3(), q = i => { const u = i/12, p = a.clone().lerp(z, u); p.y -= Math.sin(u*PI)*.28; return p; }; X.rope.forEach((m, i) => { m.visible = on; const p = q(i), r = q(i+1); m.position.copy(p).lerp(r, .5); m.scale.z = p.distanceTo(r)*1.04; m.lookAt(r); });
    X.cr.forEach(c => { const whole = late || (t > LAY+.7 && c.x === O-1 && c.y === 3); c.a.visible = !whole; c.b.visible = whole; });
    dim(P); X.a = A.g.position.clone().add(V3(0,1.5,0)); X.hd = AH; X.p = P.g.position.clone().add(V3(0,1.4,0)); },
  shots:[[0, {on:X => X.a.clone().lerp(X.p,.45).add(V3(.2,-.1,0)), a:[0,0,3], at:(X,t,u) => V3(O+.9-.3*u,.75,6.4-.4*u), fov:44, follow:5}],
    [3.05, {on:X => X.hd.clone().lerp(X.p,.45), a:[0,0,3], at:(X,t,u) => V3(O-2.2+.1*u,1.5,1.0), fov:46}],
    [4.55, {on:X => X.a.clone().add(V3(.2,-.15,0)), a:[0,0,3], at:(X,t,u) => V3(O+1.7-.4*u,.9,2.7-.3*u), fov:50, follow:5}],
    [6.9, {on:X => V3(O-1.1,2.05,.55), a:[0,0,3], at:(X,t,u) => V3(O-2.75+.1*u,2.75,2.3), fov:46}],
    [9.2, {on:X => V3(O+.5,1.95,.6), a:[0,0,3], at:(X,t,u) => V3(O+.1+.3*u,1.7-.1*u,-2.6-1.7*u), fov:42}]],
  caps:[[.4,'A free one can be led.'],[3.5,'Where you let it go, it stays,'],[7.0,'and makes crumbled purpur whole.'],[9.5,'Nobody tells it to.'],[11,'']],
  cues:[...ST.falls(kS, {free:true}).filter(c => c[0] < 3.7 || c[0] > 5.5),...[.4,.8,1.2,1.6,2.0,2.4,4.9,5.3].map(k => [k, X => X.snd('the_first/step',.4,1.3)]),[1.3,X => X.snd('stilled/free',.6)],[4.4,X => X.snd('stilled/lift')],[7.7,X => { X.snd('stilled/lay'); X.shake(.1); ST.dust(X, V3(O-1.1,2.3,.65), 12); }],[9.6,X => X.snd('stilled/free',.9)]]};
trailer('stilled', {...WASTE, title:'The Stilled', dur:28, still:15, cave:true, fixKey:false, haze:'#50618c', hazeK:.6, top:'#171a3c', fog:[16,80], amb:.54, ambCol:'#b9b6f4', bounce:'#3c3a5a', key:1.05, keyCol:'#ffe9d2', keyAt:DAY, shadow:15, rim:.55, bloom:.8, rimCol:'#9fa4ff', fill:.95, expo:1.24, moteN:90, moteCol:'#d9c8ff', slow:[],
  set(X){ room(X); X.A = X.mob('stilled'); X.A.still = true; X.P = X.player(); X.P.g.rotation.order = 'YXZ'; X.pk = X.P.hold('pickaxe', .05); X.sw = X.P.hold('sword', .05); X.sw.visible = false;
    X.plug = X.blk('purpur_block', -8, 2.5, 0); X.plug.traverse(m => { m.castShadow = m.receiveShadow = true; }); X.drop = new TH.Group(); X.blk('purpur_block', 0, 0, 0, {g:X.drop, s:.27}); dull(X.drop); X.s.add(X.drop);
    X.s1 = X.shaft(V3(-8,4,-3), V3(0,1,-4), 1.5, '#ffe2c8', .2); X.s2 = X.shaft(V3(-8,4,5), V3(0,1,4), 1.5, '#ffe2c8', .2); X.s3 = X.shaft(V3(-8,2.5,0), V3(0,1,-1), 1.0, '#ffe2c8', 0); X.hl = X.lamp(V3(-5.4,1.6,.9), '#ffe2c8', 0, 7); X.nl = X.lamp(V3(11.5,3,-2), '#a9a4ff', .5, 9); },
  upd(t, X){
    const A = X.A, P = X.P, late = t > 18.1, open = t > 10.95 && t < 23.98 ? 1 : 0; light(X, open); X.key.color.set('#ffe9d2'); X.fill.intensity = .95; X.sw.visible = false; X.drop.scale.setScalar(1); A.hurt(0);
    // its round: a block to the wall, and back for another
    let p, y; if (t < 5.2) { p = kf(K1, t); y = -PI/2; } else if (t < 11.6){ p = kf(K2, t); y = ST.turn([[0,-PI/2],[6.5,yaw(V3(-6.4,0,-3.2), V3(-3.4,0,-1.7))+.05,1.3]], t); } else if (!late){ p = kf(K3, t); y = ST.turn([[0,yaw(V3(-6.4,0,-3.2), V3(-3.4,0,-1.7))+.05],[12.7,yaw(V3(-3.4,0,-1.7), V3(-5.35,0,-.3)),1.4],[14.9,-PI/2+.05,.8]], t); }
    else { p = kf(K4, t); y = -PI/2; }
    A.at(p, y); A.seq2(late ? [[18.1,'lift',.95],ST.step(19.6,'walk_load',K4,t),[23.3,'lay'],[25.1,'idle',1,1.5]] : [ST.step(-3,'walk_load',K1,t),[3.2,'lay'],[5.0,'idle'],ST.step(5.8,'walk',K2,t),[9.6,'idle',1,3],ST.step(11.8,'walk',K3,t),[14.5,'idle_up',1.15,.3]], t, .35);
    ST.wear(A, false, late ? t > 18.63 && t < 23.98 : t < 3.9); if (late) ST.reach(A, seg(t,23.0,23.8)*(1-seg(t,24.5,25.2)));
    // someone who wants a block
    P.path(late ? [[18,-5.9,0,2.6],[25.4,-5.9,0,2.6],[26.8,-6.2,0,1.5],[29,-6.2,0,1.5]] : [[4.4,1.6,0,10.6],[7.1,-2.5,0,1.9],[8.1,-2.6,0,1.7],[9.3,-6.75,0,.25],[13.1,-6.75,0,.25],[14.0,-5.9,0,2.6],[19,-5.9,0,2.6]], t); P.g.visible = t > 4.3; P.g.rotation.x = 0;
    const H = A.ready ? A.wpos('head') : V3(), W0 = V3(-8,2.5,0); if (t > 7.0 && t < 8.3) P.g.rotation.y = lerp(yaw(V3(1.6,0,10.6), V3(-2.5,0,1.9)), -PI*.75, seg(t,7.3,8.2)); if (t > 9.2 && t < 12.5) P.g.rotation.y = -PI/2; if (t >= 12.5 && t < 13.15) P.g.rotation.y = lerp(-PI/2, -PI*1.5+.6, seg(t,12.55,12.95)); if (t > 13.8 && t < 25.3) P.g.rotation.y = lerp(yaw(V3(-6.75,0,.25), V3(-5.9,0,2.6)), PI*.95, seg(t,13.8,14.4)); if (t > 26.7) P.face(V3(-8,0,.2));
    P.look(t < 9 ? H : t < 12.4 ? (t > 11.3 ? V3(-7.6,.9,.1) : W0) : t < 24 ? H : t < 26.2 ? W0 : W0, seg(t,4.6,5.2)); for (const k of [9.55,9.95,10.35,10.75]) P.swing(t, k, 1.25); X.pk.visible = true; P.parts.right_arm.rotation.x -= .25;
    // what it dropped
    const D = t - 10.95; X.drop.visible = D > 0 && D < 1.25; if (D > 0) X.drop.position.copy(arc(V3(-7.6,2.3,.05), V3(-7.25,.3,.1), cl(D/.45), .15)).lerp(P.g.position.clone().add(V3(0,.9,0)), seg(D,1.0,1.25)); X.drop.rotation.y = t*2;
    if (open) X.pour('mote', 9, n => X.emit('white_ash', V3(-7.5+Math.random()*5, 2.3, 0), {n:1, r:.4, v:[.12,-.12,0], sp:.08, size:.06, life:2, add:true, col:'#ffe9d2'}));
    P.hurt(0); dim(P); X.a = p.clone().add(V3(0,1.45,0)); X.hd = H; X.p = P.g.position.clone().add(V3(0,1.45,0)); },
  shots:[
    [0, {on:X => X.a.clone().add(V3(-.6,.1,0)), a:[0,0,3], at:(X,t,u) => V3(-.9-.4*u,.55,.3-.2*u), fov:48}],
    [1.75, {on:X => X.hd.clone().add(V3(0,-.35,0)), a:[0,0,3], at:(X,t,u) => V3(-7.25,.75,-1.0), fov:42, follow:9}],
    [3.25, {on:X => V3(-7.0,1.5,-3.2), a:[0,0,3], at:(X,t,u) => V3(-6.3-.1*u,1.0,-.75-.15*u), fov:44}],
    [5.35, {on:X => X.hd.clone().add(V3(0,-.05,0)), a:[0,0,3], at:(X,t,u) => X.hd.clone().add(V3(1.75,-.15,.35)), fov:40, follow:9, focus:(X,t) => X.hd}],
    [7.35, {on:X => X.a.clone().lerp(X.p,.5).add(V3(0,.05,0)), a:[0,0,3], at:(X,t,u) => V3(-1.1-.4*u,1.2,-4.4), fov:50, follow:5}],
    [9.35, {on:X => V3(-7.3,1.9,.1), a:[0,0,3], at:(X,t,u) => V3(-5.2,1.35,1.75), fov:46}],
    [11.35, {on:X => X.a.clone().add(V3(-1.1,0,.2)), a:[0,0,3], at:(X,t,u) => V3(-7.2,1.7,-1.9+.3*u), fov:54, follow:5, focus:X => X.hd}],
    [14.4, {on:X => X.hd.clone().add(V3(.02,-.05,0)), a:[0,0,3], at:(X,t,u) => V3(-7.15+.25*u,1.45,.75-.2*u), fov:42, follow:4}],
    [18.1, {on:X => X.a.clone().add(V3(-.35,-.5,0)), a:[0,0,3], at:(X,t,u) => V3(-4.6,.6,-2.5+.2*u), fov:44, follow:3}],
    [19.9, {on:X => X.a.clone().add(V3(-.5,.15,0)), a:[0,0,3], at:(X,t,u) => V3(.9-.9*u,1.25,-1.5+.25*u), fov:42, follow:5, focus:X => X.hd}],
    [22.9, {on:X => V3(-7.0,1.95,0), a:[0,0,3], at:(X,t,u) => V3(-7.2,1.85,-2.5+.2*u), fov:44}],
    [25.3, {on:X => V3(-6.6,1.5,.7), a:[0,0,3], at:(X,t,u) => V3(-1.2+.7*u,1.15,3.4+.3*u), fov:42}]],
  caps:[[.6,'An Enderman, chained in the dragons\' cities'],[3.2,'to keep their walls.'],[5.5,'Held still so long that it cannot blink.'],[7.8,'It pays you no mind.'],[9.7,'Break a block of its wall,'],[13.6,'and it remembers.'],[18.3,'Half a minute later'],[21.6,'it puts it back.'],[25,'']],
  cues:[...ST.falls(K1),...ST.falls(K2),...ST.falls(K3),...ST.falls(K4),[.9,X => X.snd('stilled/ambient',.8)],[3.9,X => { X.snd('stilled/lay'); X.shake(.12); ST.dust(X, V3(-7.45,1.55,-3.2)); }],[5.6,X => X.snd('stilled/ambient',.7)],
    ...[4.9,5.3,5.7,6.1,6.5,8.4,8.75,9.1,13.3,13.65].map(k => [k, X => X.snd('the_first/step',.45,1.3)]),
    ...[9.66,10.06,10.46].map(k => [k, X => { X.snd('custodian/crack',.5,1.3); X.bits('purpur_block', V3(-7.45,2.4,0), 5, {sp:1.6}); X.shake(.08); }]),[10.95,X => { X.snd('custodian/crack',.8,1.1); X.bits('purpur_block', V3(-7.5,2.4,0), 16, {sp:2.4}); X.shake(.25); }],
    [15.6,X => X.snd('stilled/ambient',.8,1.05)],[18.15,X => X.snd('stilled/lift')],[20.4,X => X.snd('stilled/ambient',.7)],[23.98,X => { X.snd('stilled/lay'); X.shake(.2); ST.dust(X, V3(-7.4,2.35,0), 18); }],[26.2,X => X.snd('stilled/ambient',.8,.92)]],
  more:[REST, STRUCK, SLAM, DEATH, FREED, AFTER]});
}
