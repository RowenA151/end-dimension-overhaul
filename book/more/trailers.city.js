// Trailers for the End Cities: the Stilled and the Wick.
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
  // the game's own block-breaking cracks, as far along as stage st (0..9), and the three blocks before its feet they lie in after a slam
  crackle(st){ const c = document.createElement('canvas'); c.width = c.height = 16; const x = c.getContext('2d'); for (let i=0;i<st+2;i++){ let px = 7+hn(i,1,4)*2, py = 7+hn(i,2,4)*2, a = i*2.4+hn(i,3,4); for (let k=0;k<4+st*1.1;k++){ x.fillStyle = k%4 === 3 ? 'rgba(60,45,75,.5)' : 'rgba(24,14,34,.66)'; x.fillRect(px|0, py|0, 1, 1); a += (hn(i,k,7)-.5)*1.5; px += Math.cos(a); py += Math.sin(a); } } const t = new TH.CanvasTexture(c); t.magFilter = t.minFilter = TH.NearestFilter; t.generateMipmaps = false; return t; },
  cracks(X, w, p, f, u){ X.crk[w].forEach((m, i) => { const r = .25+.9+.9*i; m.visible = u >= 0 && u < 3; m.position.set(Math.round(p.x+Math.sin(f)*r), .006+.002*i, Math.round(p.z+Math.cos(f)*r)); }); },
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
  set(X){ X.crk = [0,1].map(() => [6,4,2].map(st => { const m = new TH.Mesh(new TH.PlaneGeometry(1,1), new TH.MeshLambertMaterial({map:ST.crackle(st), transparent:true, depthWrite:false, polygonOffset:true, polygonOffsetFactor:-2, polygonOffsetUnits:-2})); m.rotation.x = -PI/2; m.receiveShadow = true; m.visible = false; X.s.add(m); return m; })); },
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
    // purpur grit sifts off the fists it holds up, more as they are about to fall; its feet dig in. Where they land the floor is cracked for three seconds
    for (const [M, a, b, f, k] of [[A,.25,1.35,fA,'ga'],[B,3.2,4.3,fB,'gb']]) if (M.ready && t > a && t < b+.2){ const h = M.wpos('hand_left', V3()).lerp(M.wpos('hand_right', V3()), .5), g = cl((t-a)/(b-a)); if (t > a+.3 && t < b) X.pour(k, t > b-.5 ? 50 : 20, n => X.bits('purpur_block', h, n, {sp:.5, up:-1})); X.pour(k+'s', 14+34*g, n => X.emit('poof', M.g.position.clone().add(V3(-Math.sin(f)*.3,.08,-Math.cos(f)*.3)), {n, r:.35, flat:true, v:[-Math.sin(f)*1.6,.6,-Math.cos(f)*1.6], sp:.5, size:.26, life:.5, drag:1.4, col:'#c9b4cf', add:false, op:.6})); }
    X.a = pa.clone().add(V3(0,1.5,0)); X.ah = AH; ST.cracks(X, 0, a0, fA, t-L1); ST.cracks(X, 1, b1, fB, t-L2); X.b = B.g.position.clone().add(V3(0,1.3,0)); X.p = P.g.position.clone().add(V3(0,1.1,0)); X.f1 = a0.clone().add(V3(Math.sin(fA)*1.2,.1,Math.cos(fA)*1.2)); X.f2 = b1.clone().add(V3(Math.sin(fB)*1.25,.1,Math.cos(fB)*1.25)); },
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

// ---------- the Wick: a small one the dragons hollowed out to hold a light, caged in their cities as a lamp ----------
const WI = {
  WALK:.987, RUN:2.663, // blocks a second its clips' feet are planted at (Wick.java)
  // a way over the ground through [t, x, z] keys at an even pace, with how far along it has come (so no foot slides) and which way it goes
  way(K){ const k3 = K.map(([t, x, z]) => [t, x, 0, z]), T0 = K[0][0], n = Math.ceil((K[K.length-1][0]-T0)/.04)+1, d = [0], y = []; let last = null, first = 0;
    for (let i=1;i<=n;i++) d.push(d[i-1] + WI.line(k3, T0+i*.04).distanceTo(WI.line(k3, T0+(i-1)*.04)));
    for (let i=0;i<=n;i++){ const a = WI.line(k3, T0+i*.04-.1), b = WI.line(k3, T0+i*.04+.1), r = Math.hypot(b.x-a.x, b.z-a.z); if (r > .09){ const q = Math.atan2(b.x-a.x, b.z-a.z); last = last === null ? q : last + Math.atan2(Math.sin(q-last), Math.cos(q-last)); if (!y.length || first){ for (let j=0;j<i;j++) y[j] = last; first = 0; } } else if (last === null) first = 1; y[i] = last || 0; }
    const at = (A, t) => { const u = cl((t-T0)/.04, 0, n), i = Math.min(n-1, u|0); return lerp(A[i], A[i+1], u-i); };
    return {p:t => WI.line(k3, t), d:t => at(d, t), y:t => (at(y, t-.12)+at(y, t)+at(y, t+.12))/3}; },
  step(t0, clip, w, t, v=.987){ return [t0, clip, 1e-9, w.d(t)/v]; },
  // turned from where it was going to look somewhere for a while: [from, until, which way, how fast]
  aim(y, t, L){ for (const [a, b, q, d=.4] of L){ const k = seg(t,a,a+d)*(1-seg(t,b,b+d)); y += Math.atan2(Math.sin(q-y), Math.cos(q-y))*k; } return y; },
  go(P, w, t){ const p = w.p(t), sp = (w.d(t+.1)-w.d(t-.1))/.2; P.g.position.copy(p); P.g.rotation.y = w.y(t); P.walk(t, cl(sp/3)); return p; },
  // footfalls as cues, one every half cycle of the clip, from when it sets out to when it stands
  falls(w, a, b, half=.47, n='wick/step', v=.5){ const out = []; let k = Math.floor(w.d(a)/half)+1; for (let t=a;t<b;t+=.02) if (w.d(t) >= k*half){ k++; out.push([+t.toFixed(2), n === 'wick/step' ? X => X.snd('wick/step', v) : X => X.snd('the_first/step', v, 1.3)]); } return out; },
  // its two lights: the flame in its ribs, which throws the shadows of its own bars, and the lamp on its pole. They burn as its clips move the flame.
  shine(X, free=1, k=1){ const A = X.A, on = A.ready && A.g.visible; if (X.lit && A.ready && !A.shd){ A.shd = true; for (const n in A.M.bones) for (const pv of A.M.bones[n].children) for (const m of pv.children) if (m.isMesh){ const q = m.geometry.parameters, bar = q.width < 1 && q.height > 6; m.castShadow = /arm|hand|thigh|shin|foot|rag|door|shackle|chain/.test(n) || n === 'head' || (n === 'chest' && bar); } }
    const f = on ? A.bone('flame') : null, h = f ? f.scale.y : 0, fl = 1+.05*Math.sin(X.t*13)+.04*Math.sin(X.t*7.3+1); X.fl.intensity = on ? k*fl*h*lerp(1.0,1.2,free) : 0; X.fl.distance = lerp(8.5,17,free); X.pl.intensity = on ? k*fl*Math.min(1.1,h)*lerp(.5,.62,free) : 0; X.pl.distance = lerp(6,11,free);
    if (on){ A.g.updateMatrixWorld(true); X.fl.position.copy(f.localToWorld(V3(0,2.6,0))); X.pl.position.copy(A.bone('lamp_2').localToWorld(V3(0,-2.1,0))); } },
  irons(A, on){ if (A.ready) A.bone('door').visible = A.bone('shackle').visible = !!on; },
  // small things a body does while it listens: k 0..1
  gaze(A, p, k=1){ if (!A.ready || k <= 0) return; const e = A.wpos('head'), y = Math.atan2(p.x-e.x, p.z-e.z) - A.g.rotation.y, a = cl(Math.atan2(Math.sin(y), Math.cos(y)), -1.25, 1.25)*k, q = cl(Math.atan2(p.y-e.y, Math.hypot(p.x-e.x, p.z-e.z)), -.6, .6)*k; A.bone('neck').rotation.y += a*.3; A.bone('head').rotation.y += a*.7; A.bone('head').rotation.x += q*.8; },
  puff(X, p, n=12){ X.emit('end_rod', p.clone().add(V3(0,1,0)), {n, r:.55, sp:.45, v:[0,.25,0], size:.2, life:1.1}); },
};
WI.line = window.TR.line;
// the room it is kept in, the gallery outside its door, and the bridge past that; all of it dark. The floor's top is y 0
const lampRoom = X => {
  for (let x=-7;x<=7;x++) for (let z=-6;z<=6;z++){ const wall = Math.abs(x) === 7 || Math.abs(z) === 6, cor = Math.abs(x) === 7 && Math.abs(z) === 6;
    X.put(x, 0, z, Math.abs(x) === 6 || Math.abs(z) === 5 || (x+z)%4 === 0 && hn(x,z,3) > .5 ? 'end_stone_bricks' : 'purpur_block'); X.put(x, -1, z, 'end_stone_bricks'); X.put(x, 6, z, x % 3 === 0 ? 'purpur_pillar' : 'end_stone_bricks');
    if (wall) for (let y=1;y<=5;y++){ if (x === 7 && (z === 0 || z === 1) && y < 4) continue; X.put(x, y, z, cor || (Math.abs(z) === 6 && x % 4 === 0) ? 'purpur_pillar' : y === 3 || y === 5 ? 'purpur_block' : 'end_stone_bricks'); } }
  for (const [x,z] of [[-4,3],[-4,-3],[3,-4],[3,3]]) for (let y=1;y<=5;y++) X.put(x, y, z, y === 1 || y === 5 ? 'end_stone_bricks' : 'purpur_pillar');
  // the gallery: arches on both sides, open to the night
  for (let x=8;x<=21;x++) for (let z=-3;z<=4;z++){ const side = z === -3 || z === 4, post = side && x % 3 === 0; X.put(x, 0, z, side ? 'end_stone_bricks' : (z === 0 || z === 1) ? 'purpur_block' : 'end_stone_bricks'); X.put(x, -1, z, 'end_stone_bricks'); X.put(x, 5, z, 'end_stone_bricks'); X.put(x, 6, z, side ? 'purpur_block' : 'end_stone_bricks');
    if (post) for (let y=1;y<=4;y++) X.put(x, y, z, 'purpur_pillar'); else if (side) X.put(x, 1, z, 'end_stone_brick_wall'); }
  // the bridge: it stops over nothing
  for (let x=22;x<=44;x++) for (let z=-1;z<=2;z++){ if (x === 44 && z === 2) continue; X.put(x, 0, z, z === -1 || z === 2 ? 'end_stone_bricks' : 'purpur_block'); if (x < 43) X.put(x, -1, z, 'end_stone_bricks'); if ((z === -1 || z === 2) && x < 43 && x % 5 === 2) X.put(x, 1, z, 'end_stone_brick_wall'); }
  for (const x of [22,32]) for (let y=-2;y>=-4;y--) for (let z=-1+(-2-y);z<=2-(-2-y);z++) X.put(x, y, z, 'purpur_pillar');
  // the tower it all hangs from, seen from outside
  for (let x=-7;x<=7;x++) for (let z=-6;z<=6;z++) if (Math.abs(x) === 7 || Math.abs(z) === 6){ for (let y=-16;y<=16;y++) if (y < -1 || y > 6) X.put(x, y, z, Math.abs(x) === 7 && Math.abs(z) === 6 ? 'purpur_pillar' : y % 5 === 0 ? 'purpur_block' : 'end_stone_bricks'); }
  SET.far(X, [[58,-22,-24,9],[30,-30,30,7],[70,4,30,8],[20,-10,-50,13],[-30,-14,-40,9]]);
};
const HOME = V3(-2.5,0,-1), DOOR = V3(7,0,.5);
// what every scene starts from: nobody hurt, no light but its own and a little night. night 0 indoors, 1 under the sky
const dusk = (X, night=0) => { const {A, P} = X; A.g.visible = true; A.hurt(0); A.fade(1); P.g.visible = true; P.g.rotation.x = P.g.rotation.z = 0; P.sneak = 0; P.hurt(0); X.wsw.visible = false; X.key.intensity = .34*night; X.rim.intensity = .3+.42*night; X.fill.intensity = .22; };

// ---------- the edge ----------
const eA = WI.way([[-1,33.4,.5],[0,35.4,.5],[1.3,38.4,.5],[2.75,42.6,.55],[3.2,43.75,.55],[3.6,43.8,.55]]), eA2 = WI.way([[7.0,43.8,.55],[7.2,43.8,.55],[8.1,43.0,-.15],[8.5,42.95,-.15]]), eP = WI.way([[-1,29.4,.5],[0,31.6,.5],[3.4,40.4,.5],[4.2,42.0,.62],[4.5,42.1,.62]]), eP2 = WI.way([[6.9,42.1,.62],[7.5,42.1,.62],[8.7,43.75,1.0],[9.1,43.85,1.0]]);
const EDGE = {dur:10.2, uses:X => [X.A, X.P],
  set(X){ X.peb = [0,1,2].map(i => { const g = new TH.Group(); X.blk('end_stone_bricks', 0, 0, 0, {g, s:.1+.03*i}); X.s.add(g); return g; }); },
  upd(t, X){ const {A, P} = X, OUT = PI/2, IN = 2.95; dusk(X, 1); WI.irons(A, false);
    const w = t < 7 ? eA : eA2; A.at(w.p(t), WI.aim(t < 2.6 ? eA.y(t) : OUT, t, [[6.95,20,-PI/2-.45,.8]]));
    A.seq2([WI.step(-2,'run',eA,t,2.663),[IN,'warn',1,0],[6.75,'free_idle',1,.5]], t, .28);
    const w2 = t < 6.9 ? eP : eP2; WI.go(P, w2, t); P.sneak = seg(t,6.35,6.6); P.g.rotation.y = WI.aim(P.g.rotation.y, t, [[4.3,20,PI/2,.3]]);
    const H = A.ready ? A.wpos('head') : V3(), low = V3(46.5,-9,.8); P.look(t < 4.4 ? H : t < 5.4 ? low : t < 7 ? H : low, 1); if (t > 3.5 && t < 6.7) P.parts.left_arm.rotation.x -= .5*seg(t,4.0,4.3)*(1-seg(t,5.6,6.2));
    WI.gaze(A, P.g.position.clone().add(V3(0,1.6,0)), t < 7 ? .85*seg(t,3.4,3.9) : .4); WI.shine(X, 1);
    X.peb.forEach((g, i) => { const u = t-4.28-i*.13; g.visible = u > 0 && u < 2.4; g.position.set(44.3+.55*Math.min(u,.5)+.5*u, Math.min(.07, .1+.6*u-6*u*u), .3+.35*i); g.rotation.set(u*5, u*3, i); });
    dim(P); X.hd = H; X.lp = X.pl.position; X.a = A.g.position.clone().add(V3(0,1.2,0)); X.p = P.g.position.clone().add(V3(0,1.3,0)); },
  shots:[[0, {on:X => X.a.clone().lerp(X.p,.25).add(V3(.3,.1,0)), a:[0,0,3], at:(X,t,u) => X.p.clone().add(V3(-1.5,.75,.85)), fov:50, follow:9, focus:X => X.a, hand:1.8}],
    [2.45, {on:X => V3(43.6,1.15,.5), a:[0,0,3], at:(X,t,u) => V3(46.7-.3*u,-1.35+.3*u,1.9), fov:54, focus:X => X.a}],
    [4.35, {on:X => X.a.clone().lerp(X.p,.5).add(V3(.15,-.1,0)), a:[0,0,3], at:(X,t,u) => V3(44.9-.3*u,1.25,5.0-.4*u), fov:46}],
    [6.3, {on:X => X.hd.clone().lerp(X.p,.55).add(V3(0,-.05,0)), a:[0,0,3], at:(X,t,u) => V3(45.8-.1*u,1.7,2.7-.1*u), fov:48}],
    [8.3, {on:X => V3(45.3,-.6,.5), a:[0,0,3], at:(X,t,u) => V3(41.7+.2*u,4.0+.9*u,.9), fov:60, focus:X => X.p}]],
  caps:[[.5,'Walk toward a long drop,'],[2.2,'and it is there before you.'],[3.9,'Its arm goes across your way.'],[6.6,'Crouch, and it lets you by.'],[9.8,'']],
  cues:[...WI.falls(eA, .05, 3.2, .75, 'wick/step', .55),...WI.falls(eP, .1, 4.3, 1.1, 'p', .4),...[7.7,8.15,8.6].map(k => [k, X => X.snd('the_first/step',.2,1.3)]),[2.95,X => { X.snd('wick/warn'); X.bits('end_stone_bricks', V3(44.2,.1,.5), 6, {sp:1.6, up:.6}); X.emit('poof', V3(43.7,.1,.5), {n:8, r:.4, flat:true, sp:.8, v:[.8,.2,0], size:.28, life:.7, col:'#c9b4cf', add:false, op:.5}); }],[7.2,X => X.snd('wick/free',.7)]]};

// ---------- set down as a lamp, and left too far behind ----------
const L = 200, wP = WI.way([[-.5,L-1.1,1.2],[1.2,L-1.1,1.2],[3.6,L+3.2,-5.2],[4.2,L+3.5,-5.6]]), wP2 = WI.way([[6.6,L+2.4,-3.6],[8.0,L-1.2,1.05],[8.3,L-1.25,1.1]]), wA3 = WI.way([[8.7,L+.6,1.3],[8.8,L+.7,1.3],[9.6,L+3.0,1.05],[9.8,L+3.1,1.05]]), wP3 = WI.way([[8.6,L+2.4,1.0],[9.0,L+4.0,1.0],[10.25,L+9.7,.6],[10.8,L+13.2,.4],[12.0,L+20.6,-.4],[12.4,L+21.6,-.5]]);
const WAIT = {dur:13.5, uses:X => [X.A, X.P],
  set(X){ SET.isle(X, 11, {x:L, hill:2, flat:10, deep:7, seed:23, top:n => n < .14 ? 'worn_end_stone' : 'end_stone'}); SET.isle(X, 7, {x:L+20, hill:1.6, flat:7, deep:6, seed:31, top:n => n < .14 ? 'worn_end_stone' : 'end_stone'}); for (let x=8;x<=11;x++) for (let z=-3;z<=4;z++){ for (let y=-8;y<=2;y++) X.put(L+x, y, z, x < 10 && y < 1 && y > -4+x-8 ? 'end_stone' : null); } for (let x=12;x<=14;x++) for (let z=-3;z<=3;z++) for (let y=-8;y<=2;y++) X.put(L+x, y, z, x > 12 && y < 1 && y > -4 ? 'end_stone' : null);
    SET.chorus(X, L+3.4, -6.9, 1.1); SET.chorus(X, L-6, -5, .8); SET.chorus(X, L+23, -3, 1); SET.far(X, [[L-30,-6,-40,11],[L+36,4,-46,10],[L+4,-14,-34,8]]); },
  upd(t, X){ const {A, P} = X, S = V3(L,0,.6), BL = 12.35, far = t > 8.75; dusk(X, 1); WI.irons(A, false); X.axe.visible = t < 8.75; X.wsw.visible = false;
    const toP = yaw(S, V3(L-1.1,0,1.2)), hop = t > 10.18 && t < 10.86 ? Math.sin((t-10.18)/.68*PI)*.95 : 0;
    if (!far){ A.at(S, toP); A.seq2([[0,'free_idle',1,1],[.95,'rest',1,0],[7.75,'free_idle',1,0],[7.95,'free_idle',1,.2]], t, .55);
      const bw = t-8.0; if (A.ready && bw > 0){ const k = seg(bw,0,.25)*(1-seg(bw,.42,.75)); A.bone('spine').rotation.x += -.16*k; A.bone('chest').rotation.x += -.21*k; A.bone('head').rotation.x += -.28*k; } }
    else { const gone = t > BL, q = V3(L+20.1,0,.95); if (!gone){ A.at(wA3.p(t), WI.aim(wA3.y(t), t, [])); A.seq2([WI.step(8,'run',wA3,t,2.663),[9.75,'warn'],[11.6,'free_idle',1,1]], t, .25); } else { A.at(q, yaw(q, V3(L+21.6,0,-.5))); A.seq2([[12,'free_idle',1,1.2],[12.9,'free_look',1.2]], t, .2); } }
    WI.go(P, t < 5 ? wP : t < 8.75 ? wP2 : wP3, t); P.g.position.y = hop; const H = A.ready ? A.wpos('head') : V3(), ply = V3(L+3.4,1.7,-6.9);
    if (t < 1.4) P.g.rotation.y = WI.aim(P.g.rotation.y, t, [[-2,1.25,yaw(V3(L-1.1,0,1.2),S),.35]]); if (t > 4.0 && t < 6.6){ P.g.position.set(L+3.5,0,-5.6); P.g.rotation.y = WI.aim(yaw(V3(L+3.5,0,-5.6),ply), t, [[5.95,9,yaw(V3(L+3.5,0,-5.6),S)-.2,.4]]); } if (t > 11.9 && t < 14.3) P.g.rotation.y = WI.aim(wP3.y(t), t, [[12.05,12.35,yaw(V3(L+21.6,0,-.5),V3(L+3,0,1)),.3],[12.5,20,yaw(V3(L+21.6,0,-.5),V3(L+20.1,0,.95)),.3]]);
    P.look(t < 1.6 ? H : t < 4.2 ? ply : t < 6 ? ply : t < 8.75 ? H : t < 12 ? V3(L+27,1.4,-.6) : t < 12.5 ? V3(L+3,1.4,1) : H); for (const k of [4.45,4.85,5.25]) P.swing(t, k, 1.2); const use = k => seg(t,k-.22,k)*(1-seg(t,k+.12,k+.45)); P.parts.right_arm.rotation.x -= 1.15*Math.max(use(.8), use(7.7));
    if (!far) WI.gaze(A, P.g.position.clone().add(V3(0,1.5,0)), t < 1 ? .8 : t < 7.5 ? .7*seg(t,1.5,2.2) : .6*(1-seg(t,8.0,8.15))+.6*seg(t,8.5,8.7)); else if (t < BL) WI.gaze(A, P.g.position.clone().add(V3(0,1.4,0)), seg(t,11,11.3)); else WI.gaze(A, P.g.position.clone().add(V3(0,1.6,0)), .8*(1-seg(t,13,13.3)));
    WI.shine(X, 1); dim(P); X.hd = H; X.a = A.g.position.clone().add(V3(0,1.1,0)); X.p = P.g.position.clone().add(V3(0,1.3,0)); X.w0 = S; },
  shots:[[0, {on:X => X.a.clone().lerp(X.p,.45).add(V3(0,.05*0,0)), a:[0,0,3], at:(X,t,u) => V3(L+.9-.2*u,1.0-.25*u,3.7-.3*u), fov:46, focus:X => X.hd}],
    [2.0, {on:X => X.hd.clone().add(V3(.3,-.1,-.2)), a:[0,0,3], at:(X,t,u) => V3(L-1.35+.25*u,.6,2.15+.05*u), fov:50, dof:.7, focus:X => X.hd}],
    [4.15, {on:X => X.p.clone().lerp(V3(L,.8,.6),.4), a:[0,0,3], at:(X,t,u) => V3(L+6.9-.2*u,1.5,-8.9+.2*u), fov:40, focus:(X,t) => X.p.clone().lerp(X.a, seg(t,5.5,6.0)), dof:1.2}],
    [6.7, {on:X => X.hd.clone().lerp(X.p,.35).add(V3(0,-.12,0)), a:[0,0,3], at:(X,t,u) => V3(L+1.5-.1*u,1.15,2.9), fov:46, follow:7}],
    [7.45, {on:X => X.a.clone().lerp(X.p,.42).add(V3(0,.1,0)), a:[0,0,3], at:(X,t,u) => V3(L+.45-.1*u,1.15,3.3-.1*u), fov:44, focus:X => X.hd}],
    [8.75, {on:X => X.p.clone().lerp(X.a,.35), a:[0,0,3], at:(X,t,u) => V3(L+10.6+1.2*u,-.1,7.0-.6*u), fov:52, follow:8, hand:1.6}],
    [10.95, {on:X => X.hd.clone().add(V3(.1,-.3,0)), a:[0,0,3], at:(X,t,u) => V3(L+3.3-.2*u,1.35,3.7), fov:44}],
    [11.85, {on:X => V3(L+20.9,1.2,.15), a:[0,0,3], at:(X,t,u) => V3(L+23.2-.4*u,1.3,3.1-.1*u), fov:46}]],
  caps:[[.5,'Use it again, and it sits down.'],[2.3,'It waits there, a lamp,'],[4.5,'and shows you the way back.'],[7.0,'Use it once more, and it comes along.'],[9.0,'Leave it far behind,'],[12.2,'and it blinks to your side.'],[13.2,'']],
  cues:[[.82,X => X.snd('wick/bow')],...WI.falls(wP, 1.3, 4.0, 1.1, 'p', .4),[2.6,X => X.snd('wick/free',.7)],...[4.55,4.95,5.35].map(k => [k, X => { X.snd('custodian/crack',.3,1.6); X.emit('portal', V3(L+3.4,1.7,-6.5), {n:5, r:.2, sp:1, v:[0,.3,0], size:.12, life:.5, col:'#c79aff'}); }]),...WI.falls(wP2, 6.7, 8.1, 1.1, 'p', .4),[7.72,X => X.snd('wick/bow',1,1.05)],...WI.falls(wP3, 8.8, 12.2, 1.5, 'p', .45).filter(c => c[0] < 10.1 || c[0] > 10.9),...WI.falls(wA3, 8.8, 9.7, .75, 'wick/step', .55),[9.85,X => X.snd('wick/warn')],[10.86,X => { X.shake(.15); X.emit('poof', V3(L+13.4,.1,.4), {n:8, r:.3, flat:true, sp:1, v:[.6,.2,0], size:.28, life:.6, col:'#d8d2b8', add:false, op:.5}); }],[11.2,X => X.snd('wick/ambient',.7,1.1)],[12.28,X => WI.puff(X, V3(L+3.1,0,1.05))],[12.35,X => { X.snd('wick/blink'); WI.puff(X, V3(L+20.1,0,.95), 16); X.flash(V3(L+20.1,1.2,.95), '#f0e0ff', 1.6, .4); }],[13.2,X => X.snd('wick/free',.8)]]};

// ---------- it never fights ----------
const TZ = -200, fA = WI.way([[-1,.1,TZ+8.6],[0,.1,TZ+6.9],[1.5,.05,TZ+4.35],[1.9,.05,TZ+4.15]]), fP = WI.way([[-1,-1.5,TZ+10.6],[0,-1.4,TZ+9.0],[1.7,-.9,TZ+5.8],[2.1,-.8,TZ+5.5]]), fC = WI.way([[3.6,.1,TZ-2.1],[3.9,.1,TZ-2.1],[6.1,.1,TZ-1.0],[6.4,.1,TZ-.95]]);
const FEAR = {dips:[8.2], /* the fight goes on in the dark: a Custodian takes many more blows than these two */ dur:12.1, slow:[[7.0,7.2,.45]], uses:X => [X.A, X.P],
  set(X){ // the top floor of the tallest tower
    for (let x=-7;x<=7;x++) for (let z=-9;z<=10;z++){ const w = Math.abs(x) === 7 || z === -9 || z === 10; X.put(x, 0, TZ+z, Math.abs(x) === 2 || Math.abs(x) === 6 ? 'purpur_block' : 'end_stone_bricks'); X.put(x, 7, TZ+z, x % 3 === 0 ? 'purpur_pillar' : 'end_stone_bricks'); if (w) for (let y=1;y<=6;y++){ if (z === 10 && Math.abs(x+.5) < 1 && y < 4) continue; X.put(x, y, TZ+z, (z+40)%4 === 0 && Math.abs(x) === 7 || Math.abs(x) % 4 === 3 && Math.abs(x) < 7 ? 'purpur_pillar' : y === 5 ? 'purpur_block' : 'end_stone_bricks'); } }
    for (const x of [-4,4]) for (const z of [-6,-2,2,6]) for (let y=1;y<=6;y++) X.put(x, y, TZ+z, y === 1 || y === 6 ? 'end_stone_bricks' : 'purpur_pillar');
    for (let x=-1;x<=1;x++) X.put(x, 1, TZ-8, 'purpur_block'); X.put(0, 2, TZ-8, 'top_vault'); X.C = X.mob('custodian'); X.C.still = true; X.gw = X.lamp(V3(), '#b07aff', 0, 9); },
  upd(t, X){ const {A, P, C} = X, F0 = V3(.05,0,TZ+4.15), PS = V3(-.8,0,TZ+5.5), BL = 6.35, AR = 6.65, C2 = V3(-1.05,0,TZ+3.15), KILL = 8.55; dusk(X); WI.irons(A, false); X.axe.visible = false; X.wsw.visible = true;
    A.at(fA.p(t), WI.aim(fA.y(t), t, [[2.35,10.4,.35,.35],[10.9,20,yaw(F0,PS),.5]])); A.seq2([WI.step(-2,'run',fA,t,2.4),[1.75,'free_idle',1,1],[2.4,'cower'],[10.2,'free_idle',1,.3]], t, t > 9 ? .9 : .28);
    // the Custodian: slow while it is watched
    const near = t > AR; C.g.visible = t < BL || t > AR && t < 11.35; C.at(near ? C2 : fC.p(t), near ? yaw(C2, PS) : 0); C.seq2(near ? [[AR,'arrive'],[7.35,'open'],[7.72,'hurt'],[7.95,'open'],[KILL-.05,'death']] : [[-1,'idle_watched'],[3.7,'walk',1.05],[6.02,'windup'],[BL-.12,'blink_out']], t, .1); C.hurt([7.72,KILL].some(k => t > k && t < k+.25) ? 1 : 0); C.fade(1);
    const lk = near ? seg(t,AR+.1,AR+.4)*(1-seg(t,9.0,10.4)) : seg(t,5.95,6.2); X.gw.position.copy(C.g.position).add(V3(Math.sin(C.g.rotation.y)*1.0,2.0,Math.cos(C.g.rotation.y)*1.0)); X.gw.intensity = 1.5*lk*(1+.1*Math.sin(t*31)); if (lk > .3 && t < 9.0) X.pour('fv', 22, n => X.emit('reverse_portal', C.g.position.clone().add(V3(0,1.9,0)), {n, r:.7, shell:true, v:[0,.25,0], sp:.5, size:.14, life:.8, col:'#c89aff'}));
    // the player: eyes on it, until the whimper turns him round
    WI.go(P, fP, t); P.g.rotation.y = WI.aim(t < 1.9 ? fP.y(t) : PI, t, [[6.75,30,yaw(PS,C2),.18]]); if (t > 8.75) P.g.position.lerp(V3(-1.05,0,TZ+5.6), seg(t,8.75,9.4)); const H = A.ready ? A.wpos('head') : V3(), CH = C.ready ? C.g.position.clone().setY(2.6) : V3();
    const wk = seg(t,4.95,5.25)*(1-seg(t,6.55,6.75)); P.look(CH.clone().lerp(H, t > 10.2 ? seg(t,10.2,10.6) : wk)); if (t > 1.8 && t < 9.4){ P.parts.right_arm.rotation.x -= .5; P.parts.left_leg.rotation.x += .18; P.parts.right_leg.rotation.x -= .18; } P.swing(t, 7.58, 1.5); P.swing(t, KILL-.14, 1.5);
    if (t > 10.7) P.g.rotation.y = WI.aim(yaw(PS,C2), t, [[10.7,30,yaw(V3(-1.05,0,TZ+5.6),F0),.5]]);
    X.fill.intensity = .22+.45*seg(t,2.3,2.31)*(1-seg(t,3.74,3.75))+.35*seg(t,9.29,9.3)*(1-seg(t,10.98,10.99));
    WI.gaze(A, t < 2.4 ? CH : P.g.position.clone().add(V3(0,1.6,0)), t < 2.4 ? seg(t,1.5,1.9) : .8*seg(t,11.0,11.5)); if (A.ready && t > 9.9 && t < 11.2) A.bone('head').rotation.y += .55*Math.sin((t-9.9)*4.4)*(1-seg(t,10.9,11.2));
    WI.shine(X, 1, 1-.25*seg(t,2.4,2.8)*(1-seg(t,10.2,11))); dim(P); X.hd = H; X.a = A.g.position.clone().add(V3(0,1.0,0)); X.p = P.g.position.clone().add(V3(0,1.35,0)); X.c = C.g.position.clone().add(V3(0,1.9,0)); },
  shots:[[0, {on:X => X.a.clone().lerp(X.p,.35).add(V3(0,.1,0)), a:[0,0,3], at:(X,t,u) => V3(1.3-.3*u,.5,TZ-.2+.5*u), fov:50, follow:6}],
    [1.5, {on:X => X.c.clone().add(V3(0,-.1,0)), a:[0,0,3], at:(X,t,u) => V3(1.0,1.35,TZ+4.95-.25*u), fov:50, focus:(X,t) => X.a.clone().lerp(X.c, seg(t,1.7,2.0))}],
    [2.3, {on:X => V3(.12,.98,TZ+4.25), a:[0,0,3], at:(X,t,u) => V3(1.75-.2*u,.62,TZ+6.25-.25*u), fov:47, dof:.6}],
    [3.75, {on:X => X.c.clone().lerp(X.a,.3).add(V3(-.05,.05,0)), a:[0,0,3], at:(X,t,u) => V3(1.1-.1*u,.75,TZ+6.6-.15*u), fov:44, focus:X => X.c}],
    [5.0, {on:X => X.p.clone().lerp(X.a,.22).add(V3(.02,.1,0)), a:[0,0,3], at:(X,t,u) => V3(-1.3+.1*u,1.25,TZ+3.2-.1*u), fov:52, focus:X => X.p}],
    [6.6, {on:X => X.c.clone().lerp(X.p,.5).lerp(X.a,.2), a:[0,0,3], at:(X,t,u) => V3(2.5-.2*u,1.25,TZ+6.4+.2*u), fov:56, follow:9, hand:1.6}],
    [9.3, {on:(X,t) => V3(.12,lerp(.95,1.35,seg(t,10.2,10.9)),TZ+4.25), a:[0,0,3], at:(X,t,u) => V3(1.8-.25*u,.6+.5*u,TZ+5.75), fov:46, dof:.6}],
    [11.0, {on:X => X.hd.clone().lerp(X.p,.45).add(V3(0,-.1,0)), a:[0,0,3], at:(X,t,u) => V3(1.75,1.25,TZ+6.75), fov:46}]],
  caps:[[.5,'It never fights.'],[2.6,'Near anything on the hunt, it folds up over its light.'],[5.1,''],[7.5,'Your own swings do not hurt it.'],[9.8,'When it is over, it looks up.'],[11.7,'']],
  cues:[...WI.falls(fA, 0, 1.8, .75, 'wick/step', .55),...WI.falls(fP, 0, 1.9, 1.1, 'p', .4),[1.55,X => { X.snd('custodian/crack',1,.8); X.shake(.35); }],[2.4,X => X.snd('wick/cower')],[4.8,X => { X.snd('custodian/step'); X.shake(.25); }],[5.0,X => X.snd('wick/cower',1,1.08)],[5.75,X => { X.snd('custodian/step'); X.shake(.3); }],[6.0,X => X.snd('custodian/loosen')],[6.3,X => { X.snd('custodian/blink'); X.emit('portal', V3(.1,1.9,TZ-1), {col:'#b083ff', n:30, r:.8, sp:1.5, v:[0,.2,0], size:.22, life:.7}); }],[6.65,X => { X.snd('custodian/open'); X.shake(1); X.emit('reverse_portal', V3(-1.05,1.7,TZ+3.15), {n:28, r:.7, sp:1.8, v:[0,.2,0], size:.2, life:.6, col:'#c89aff'}); }],
    [7.74,X => { X.snd('custodian/hurt'); X.shake(.5); X.emit('crit', V3(-1.0,1.8,TZ+3.8), {n:14, sp:2.8, v:[0,1,.6], size:.2, life:.5, g:5}); }],[8.55,X => { X.snd('custodian/death'); X.shake(.9); X.emit('crit', V3(-1.0,1.8,TZ+3.8), {n:20, sp:3.2, v:[0,1,.6], size:.22, life:.5, g:5}); }],[8.9,X => X.snd('wick/cower',.6,1.1)],[11.1,X => X.snd('wick/free',.8)],[11.33,X => { X.emit('poof', V3(-1.2,.4,TZ+4.0), {n:16, r:.8, sp:.6, v:[0,.4,0], size:.34, life:.8, add:false, op:.6}); X.emit('portal', V3(-1.2,.5,TZ+4.0), {n:20, r:.8, sp:.8, v:[0,.6,0], size:.16, life:.8, col:'#b083ff'}); }]]};

// ---------- its end ----------
const dA = WI.way([[1.7,14.6,.2],[1.85,14.6,.2],[3.3,17.4,.75],[3.7,17.7,.8]]), dQ = WI.way([[-2,8.4,1.6],[0,11.2,1.4],[1.0,13.2,.7],[1.25,13.4,.65]]), dQ2 = WI.way([[2.1,13.4,.65],[2.3,13.4,.65],[3.55,16.4,.75],[3.9,16.6,.8],[5.9,16.6,.8],[6.2,16.6,.8],[7.4,17.05,1.6],[7.6,17.05,1.6]]);
const OUT_ = {dur:9.6, slow:[[3.98,4.25,.45]], uses:X => [X.A],
  set(X){ X.Q = X.player('#4a8f4a'); X.Q.g.rotation.order = 'YXZ'; X.Q.hold('sword', .05); X.rod = new TH.Group(); X.blk('end_rod', 0, 0, 0, {g:X.rod, s:.4}); X.s.add(X.rod); X.set1 = new TH.Group(); X.blk('end_rod', 0, .5, 0, {g:X.set1}); X.s.add(X.set1); X.rl = X.lamp(V3(17.9,.9,.6), '#f0e4ff', 0, 7); X.xq = [0,1].map(() => null); },
  upd(t, X){ const {A, Q} = X, H1 = 1.55, H2 = 3.98, end = H2+2.4, D = t-end; dusk(X); X.P.g.visible = false; X.rim.intensity = .5; WI.irons(A, false);
    A.g.visible = t < end; const last = V3(17.7,0,.8); A.at(t < 1.7 ? V3(14.6,0,.2) : dA.p(t), WI.aim(t < 1.8 ? 1.2 : dA.y(t), t, [[H1+.02,1.8,-1.2,.12],[3.5,20,yaw(last,V3(16.6,0,.8))+.5,.35]]));
    A.seq2([[-1,'free_idle',1,1],[H1,'hurt'],WI.step(1.85,'run',dA,t,2.2),[3.45,'free_idle',1,1],[H2,'death']], t, .1); A.hurt(t > H1 && t < H1+.3 || t > H2 && t < H2+.3 ? 1 : 0);
    WI.go(Q, t < 1.9 ? dQ : dQ2, t); if (t > 3.8 && t < 6) Q.face(last); const H = A.ready ? A.wpos('head') : V3(); Q.look(t < 6.3 ? (t > H2+.8 ? V3(17.7,.5,.8) : H) : V3(17.75,.1,.7)); Q.swing(t, H1-.13, 1.5); Q.swing(t, H2-.13, 1.5); if (t < 4.2) Q.parts.right_arm.rotation.x -= .5;
    const kn = seg(t,7.5,7.95)*(1-seg(t,8.7,9.3)); Q.sneak = kn; if (t > 7.3) Q.face(V3(17.85,0,.7)); Q.parts.right_arm.rotation.x -= .8*kn;
    WI.shine(X, 1); X.rod.visible = D > 0 && t < 7.9; X.rod.position.copy(arc(V3(17.7,.5,.8), V3(17.85,.12,.7), cl(D/.45), .3)); X.rod.rotation.set(.9, t*1.4, .5); if (t > 7.6) X.rod.scale.setScalar(1-seg(t,7.6,7.9)); else X.rod.scale.setScalar(1);
    X.set1.visible = t > 8.3; X.set1.position.set(18,-.5,.6); X.rl.intensity = 1.15*seg(t,8.3,8.42)*(1+.02*Math.sin(t*9)); Q.hurt(0); dim(Q); X.hd = H; X.a = A.g.position.clone().add(V3(0,1.0,0)); X.p = Q.g.position.clone().add(V3(0,1.35,0)); },
  shots:[[0, {on:X => X.a.clone().add(V3(-.55,.2,.12)), a:[0,0,3], at:(X,t,u) => V3(16.8-.2*u,1.05,1.75-.1*u), fov:46, focus:X => X.hd}],
    [1.8, {on:X => X.a.clone().add(V3(-.6,-.05,0)), a:[0,0,3], at:(X,t,u) => V3(19.6,.5,2.2-.2*u), fov:50, follow:7, hand:2}],
    [3.8, {on:X => X.a.clone().lerp(X.p,.3).add(V3(0,-.35*0,0)), a:[0,0,3], at:(X,t,u) => V3(17.5,1.0,3.35-.15*u), fov:48}],
    [4.75, {on:(X,t) => X.hd.clone().add(V3(-.1,-.15,0)), a:[0,0,3], at:(X,t,u) => V3(16.35+.1*u,.42,1.9-.1*u), fov:46, follow:4}],
    [6.7, {on:X => V3(17.6,.75,.9), a:[0,0,3], at:(X,t,u) => V3(19.7-.15*u,.65,-.9+.1*u), fov:48}]],
  caps:[[.3,'A stranger’s blade can.'],[2.1,'It only runs.'],[4.4,''],[5.0,'Its light goes out,'],[6.8,'and an End Rod is all it leaves.'],[9.2,'']],
  cues:[...WI.falls(dQ, 0, 1.2, 1.1, 'p', .4),[.5,X => X.snd('wick/free',.7)],[1.55,X => { X.snd('wick/hurt'); X.shake(.4); X.emit('crit', X.hd.clone().add(V3(0,-.4,0)), {n:12, sp:2.6, v:[.6,.8,0], size:.18, life:.45, g:5}); }],...WI.falls(dA, 1.85, 3.5, .75, 'wick/step', .6),...WI.falls(dQ2, 2.3, 3.8, 1.1, 'p', .45),[2.5,X => X.snd('wick/ambient',.8,1.2)],[3.98,X => { X.snd('wick/death'); X.shake(.4); X.emit('crit', X.hd.clone().add(V3(0,-.4,0)), {n:12, sp:2.6, v:[.6,.8,0], size:.18, life:.45, g:5}); }],[6.38,X => X.emit('poof', V3(17.75,.5,.8), {n:14, r:.5, sp:.5, v:[0,.4,0], size:.32, life:.9, add:false, op:.6, col:'#d8cfe0'})],[8.3,X => { X.snd('stilled/lay',.5,1.5); }]]};

// ---------- its dragon dies ----------
const gP = WI.way([[3.7,11.5,.5],[6.7,4.2,.5],[7.7,2.6,.45],[8.1,2.45,.45]]), gW = WI.way([[4.7,-2.5,-1],[4.85,-2.5,-1],[7.5,.95,.25],[7.9,1.1,.3]]);
const LOOSE = {dur:10.9, uses:X => [X.A, X.P],
  set(X){ X.gl = X.orb('#ffffff', 4); X.gl.material.fog = false; X.gl.material.color.setRGB(2.6,2.1,3.4); X.gl.position.set(66,16,8); X.dl = X.lamp(V3(9.6,2.6,.5), '#cdb0ff', 0, 15); },
  upd(t, X){ const {A, P} = X, OP = 1.9; dusk(X); X.axe.visible = X.wsw.visible = false; const fl = Math.max(0, seg(t,.35,.55)*(1-seg(t,.6,1.3)) + .7*seg(t,1.0,1.2)*(1-seg(t,1.3,2.1))); X.dl.intensity = 2.6*fl; X.gl.visible = fl > .01; X.gl.scale.setScalar(.3+1.5*fl);
    WI.irons(A, t < OP+1.5); A.at(gW.p(t), WI.aim(t < 4.8 ? .95 : gW.y(t), t, [[7.45,20,PI/2-.05,.5]])); A.seq2([[0,'idle',1,3],[OP,'opened',1.25],WI.step(4.85,'free_walk',gW,t,.987),[7.7,'free_idle',1,1]], t, .3);
    const bw = t-8.85; if (A.ready && bw > 0){ const k = seg(bw,0,.28)*(1-seg(bw,.75,1.2)); A.bone('spine').rotation.x += -.2*k; A.bone('chest').rotation.x += -.25*k; A.bone('head').rotation.x += -.32*k; A.bone('pole').rotation.x += .1*k; }
    P.g.visible = t > 4.1; WI.go(P, gP, t); const H = A.ready ? A.wpos('head') : V3(); P.look(H); const use = seg(t,8.4,8.65)*(1-seg(t,8.85,9.2)); P.parts.right_arm.rotation.x -= 1.15*use;
    WI.gaze(A, t < 1.9 ? V3(8,2.4,.5) : P.g.position.clone().add(V3(0,1.6,0)), t < 1.9 ? .8*seg(t,.5,.8) : t > 6.1 ? .8*seg(t,6.1,6.7)*(1-seg(t,8.8,8.95))+.8*seg(t,9.9,10.2) : 0);
    WI.shine(X, seg(t,OP+1.0,OP+2.1)); dim(P); X.hd = H; X.a = A.g.position.clone().add(V3(0,1.15,0)); X.p = P.g.position.clone().add(V3(0,1.35,0)); },
  shots:[[0, {on:X => X.a.clone().lerp(DOOR.clone().setY(1.6),.3), a:[0,0,3], at:(X,t,u) => V3(-5.1+.15*u,1.55,-1.5+.05*u), fov:48, focus:X => X.hd}],
    [1.8, {on:X => X.a.clone().add(V3(.1,.24,0)), a:[0,0,3], at:(X,t,u) => V3(-.75+.05*u,1.1,-.8), fov:50}],
    [3.6, {on:X => X.a.clone().add(V3(.3,.45,0)), a:[0,0,3], at:(X,t,u) => V3(2.0+.3*u,.5,3.2), fov:58}],
    [5.0, {on:X => X.a.clone().lerp(X.p,.4), a:[0,0,3], at:(X,t,u) => V3(-3.6+.6*u,1.5,-2.6+.5*u), fov:46, follow:5}],
    [7.7, {on:X => X.hd.clone().lerp(X.p,.35).add(V3(0,-.15,0)), a:[0,0,3], at:(X,t,u) => V3(2.35-.1*u,1.1,-1.75+.1*u), fov:46}]],
  caps:[[.6,'The day its dragon dies,'],[2.0,'the latch lifts by itself.'],[4.6,''],[5.0,'Then it waits.'],[7.6,'The first to use it is the one it follows.'],[10.5,'']],
  cues:[[.35,X => { X.snd('cluster_dragon/death',.5,.85); X.shake(.5); X.emit('poof', V3(-1,5.3,-1), {n:10, r:1.6, flat:true, sp:.2, v:[0,-.6,0], g:1, size:.24, life:1.6, col:'#c9b4cf', add:false, op:.45}); }],[1.9,X => X.snd('wick/opened')],[3.1,X => { X.shake(.2); X.emit('poof', V3(-2.0,.1,-.5), {n:8, r:.3, flat:true, sp:.9, v:[0,.2,0], size:.26, life:.6, col:'#c9b4cf', add:false, op:.5}); }],...WI.falls(gW, 4.85, 7.8),...WI.falls(gP, 4.1, 7.9, 1.1, 'p', .4),[7.3,X => X.snd('wick/free',.9)],[8.85,X => X.snd('wick/bow')]]};

// ---------- the main part ----------
const mA = WI.way([[2.9,HOME.x,HOME.z],[3.1,HOME.x,HOME.z],[6.1,-.3,.7],[6.5,-.2,.75]]), mP = WI.way([[9.9,13,.5],[12.5,6.8,.5],[14.0,1.15,.9],[14.4,.92,.9]]), mA2 = WI.way([[21.2,7.4,.5],[21.6,8.2,.5],[24.0,12.6,.5],[24.4,12.8,.5]]), mP2 = WI.way([[21.2,3.6,.5],[21.8,4.6,.5],[24.7,9.7,.45],[25.2,9.9,.4]]), mA3 = WI.way([[26.2,22.4,.5],[27,24.2,.5],[32,34.2,.5]]), mP3 = WI.way([[26.2,18.8,.5],[27,20.6,.5],[32,30.8,.5]]);
trailer('wick', {...WASTE, title:'The Wick', dur:30.6, still:17.9, cave:true, haze:'#2a5470', hazeK:.42, top:'#0c0e24', fog:[12,95], amb:.2, ambCol:'#8f9ae8', skyCol:'#7f8fe0', bounce:'#3a3560', key:.3, keyCol:'#a9b8ff', keyAt:[6,14,16], rim:.3, rimCol:'#8f9dff', fill:.12, fillCol:'#b0b8ff', bloom:1.15, expo:1.3, lift:'#0c0c22', tint:'#fff0ea', moteN:60, moteCol:'#e6dcff', slow:[[16.15,16.35,.45]],
  set(X){ lampRoom(X); window.WK.dome(X.s, new TH.Color('#10122e'), new TH.Color('#2a5470').multiplyScalar(.42)); X.key.castShadow = false;
    X.A = X.mob('wick'); X.P = X.player(); X.P.g.rotation.order = 'YXZ'; X.wsw = X.P.hold('sword', .05); X.wsw.visible = false; X.axe = X.P.hold('pickaxe', .05); X.axe.visible = false;
    X.fl = X.lamp(V3(), '#f1e4ff', 1, 12); X.fl.decay = 1.25; X.fl.castShadow = true; X.fl.shadow.mapSize.set(512,512); X.fl.shadow.camera.near = .04; X.fl.shadow.camera.far = 16; X.fl.shadow.bias = -.004; X.fl.shadow.radius = 2.5; X.pl = X.lamp(V3(), '#f1e4ff', .8, 9); X.pl.decay = 1.3; },
  upd(t, X){ const {A, P} = X, OP = 14.95, free = t > OP+1.5; dusk(X, seg(t,25.9,26)); WI.irons(A, !free); X.axe.visible = false;
    const S = V3(-.2,0,.75), Q = V3(.92,0,.9), out = t > 21.2, br = t > 26.2, w = br ? mA3 : out ? mA2 : mA;
    A.at(w.p(t), out ? WI.aim(w.y(t), t, []) : WI.aim(t < 2.9 ? .55 : mA.y(t), t, [[6.2,30,1.2,.7],[12.0,30,yaw(S,Q),.6]]));
    A.seq2(br ? [WI.step(26,'run',mA3,t,2.3)] : out ? [WI.step(21,'free_walk',mA2,t,1.25),[24.15,'free_look',1.15,.1],[27,'free_idle']] : [[0,'idle',1,1.2],WI.step(3.0,'walk',mA,t),[6.35,'idle_flame',1.2,.15],[10.7,'idle_tend',1.2,.2],[14.0,'idle',1,2.4],[OP,'opened'],[19.95,'free_idle',1,0]], t, .3);
    if (!br && !out && t > 9.8){ WI.go(P, mP, t); P.g.visible = true; } else if (out){ WI.go(P, br ? mP3 : mP2, t); } else P.g.visible = false;
    const H = A.ready ? A.wpos('head') : V3(); P.look(H, 1); if (!out && t > 14.2){ P.g.rotation.y = yaw(Q, S); const k = seg(t,14.45,14.85)*(1-seg(t,15.1,15.5)); P.parts.right_arm.rotation.x -= 1.35*k; const b = seg(t,16.1,16.8); P.g.position.x += .45*b; P.parts.left_arm.rotation.x -= 1.7*seg(t,16.6,17.0)*(1-seg(t,18.0,18.6)); if (t > 15.2 && t < 17) P.look(V3(-.1,1.15,.8)); }
    if (!out && t > 11.4 && t < 14.9) WI.gaze(A, P.g.position.clone().add(V3(0,1.6,0)), .7*seg(t,11.4,12)); if (t > 19.6 && t < 21.2) WI.gaze(A, P.g.position.clone().add(V3(0,1.65,0)), .75*seg(t,19.6,20.1));
    WI.shine(X, out ? 1 : seg(t,OP+1.3,OP+2.6)); dim(P); X.hd = H; X.fp = X.fl.position; X.la = A.ready ? A.wpos('latch') : V3(); X.a = A.g.position.clone().add(V3(0,1.15,0)); X.p = P.g.position.clone().add(V3(0,1.35,0)); },
  shots:[
    [0, {on:(X,t) => X.fp.clone().lerp(X.hd.clone().add(V3(0,.1,0)), seg(t,1.3,2.8)), a:[34,-4,1.15], b:[24,-9,1.5], fov:40, hand:.7}],
    [3.2, {on:X => X.a.clone().add(V3(0,.35,0)), a:[0,0,3], at:(X,t,u) => V3(5.3-.5*u,2.5-.8*u,-1.2+.5*u), fov:58, follow:3}],
    [6.45, {on:(X,t) => X.fp.clone().lerp(X.hd, .45).add(V3(0,.03,0)), a:[0,0,3], at:(X,t,u) => V3(1.55-.12*u,.95,.15+.1*u), fov:40, dof:.7, focus:(X,t) => X.la.clone().lerp(X.hd, seg(t,9.3,9.7))}],
    [10.6, {on:X => X.a.clone().lerp(X.p,.35).add(V3(0,.2,0)), a:[0,0,3], at:(X,t,u) => X.p.clone().add(V3(1.6+.1*u,.35,-.75)), fov:44, follow:8, focus:X => X.a}],
    [13.75, {on:X => X.la.clone().lerp(X.p,.3).add(V3(0,.12,0)), a:[0,0,3], at:(X,t,u) => V3(1.3-.1*u,1.35-.4*u,-.8), fov:50, follow:3, focus:(X,t) => t < 15.6 ? X.la : X.a}],
    [16.75, {on:X => X.a.clone().add(V3(.35,.75-.2*0,0)), a:[0,0,3], at:(X,t,u) => V3(4.9+.5*u,.55+.3*u,-3.6), fov:62, focus:X => X.a}],
    [19.4, {on:X => X.hd.clone().add(V3(0,-.12,0)), a:[0,0,3], at:(X,t,u) => V3(1.6-.1*u,1.6,-.4+.05*u), fov:42}],
    [21.2, {on:X => X.a.clone().lerp(X.p,.25).add(V3(0,.15,0)), a:[0,0,3], at:(X,t,u) => V3(16.6-.9*u,.6+.2*u,1.9-.3*u), fov:46, follow:5}],
    [24.3, {on:X => X.hd.clone().lerp(X.p,.22).add(V3(0,-.08,0)), a:[0,0,3], at:(X,t,u) => V3(14.35-.1*u,1.5,-1.05), fov:46, focus:X => X.hd}],
    [26.2, {on:X => X.a.clone().add(V3(1.2,-.9,0)), a:[0,0,3], at:(X,t,u) => V3(41.5+1.5*u,4.6-.8*u,12.5-1.2*u), fov:35, dof:.2, follow:3, hand:.5}]],
  caps:[[.6,'In a dark room of an End City'],[3.3,'something is kept burning.'],[6.7,'The dragons made it into a lamp.'],[8.6,'Its latch is on the outside.'],[11.2,''],[14.2,'Open it.'],[17.0,'It is yours now. So is its light.'],[19.7,''],[21.6,'It walks a few steps ahead,'],[24.4,'and looks back to see that you follow.'],[26.5,'Where it goes, the dark moves back.'],[30.2,'']],
  cues:[[.9,X => X.snd('wick/ambient',.8)],...WI.falls(mA, 3.1, 6.4),[7.3,X => X.snd('wick/ambient',.6,1.06)],[11.0,X => X.snd('wick/ambient',.8,1.15)],...WI.falls(mP, 10.0, 14.2, 1.1, 'p', .4),[14.95,X => X.snd('wick/opened')],[16.42,X => { X.shake(.3); X.emit('poof', V3(.35,.1,.8), {n:10, r:.3, flat:true, sp:1, v:[0,.2,0], size:.28, life:.7, col:'#c9b4cf', add:false, op:.5}); }],[17.0,X => X.emit('end_rod', X.fp, {n:16, r:.3, sp:.6, v:[0,.5,0], size:.12, life:1.6})],[20.0,X => X.snd('wick/free',.9)],
    ...WI.falls(mA2, 21.3, 24.3, .6),...WI.falls(mP2, 21.3, 25, 1.1, 'p', .4),[24.7,X => X.snd('wick/free',.8,1.05)],...WI.falls(mA3, 26.4, 30.4, .75, 'wick/step', .3)],
  more:[EDGE, WAIT, FEAR, OUT_, LOOSE]});
}
