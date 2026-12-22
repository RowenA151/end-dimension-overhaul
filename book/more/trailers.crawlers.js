// Trailers for the End's spiders.
{
const {trailer, SET, TH, V3, ss, seg, cl, lerp, kf, yaw, arc, bx, hn} = window.TR;
const UP = V3(0,1,0), low = (A, dy=.35) => A.g.position.clone().add(V3(0, dy, 0));
const HEX = '#a77dff';

// -- helpers --
const wrap = a => Math.atan2(Math.sin(a), Math.cos(a)), flat = (v, y=0) => V3(v.x, y, v.z);
// turn towards an angle instead of snapping to it
const turn = (o, X, want, rate=13) => o.hd = o.hd === undefined || !X.dt ? want : o.hd + wrap(want - o.hd)*(1 - Math.exp(-X.dt*rate));
// creep along kf keys: facing the way it runs, and `look` (a point) when it stands
const creep = (A, X, K, t, look, rate=15) => { const p = kf(K, t), v = kf(K, t+.05).sub(kf(K, t-.05)), run = Math.hypot(v.x, v.z)/.1; A.at(p, turn(A, X, run > .5 ? Math.atan2(v.x, v.z) : look ? yaw(p, look) : A.hd || 0, rate)); return run; };
// a player's eyes slide to what they look at; off his feet by k (0 standing, 1 flat on his back)
const gaze = (P, X, to, rate=9) => { P.lk = !P.lk || !X.dt ? to.clone() : P.lk.lerp(to, 1 - Math.exp(-X.dt*rate)); P.look(P.lk); };
const fall = (P, k) => { P.g.rotation.order = 'YXZ'; P.g.rotation.x = -1.5*k; if (k > 0) P.g.position.y += .13*k; };
// a room cut from solid stone, seen from inside: solid(x,y,z) says where stone is, stone(x,y,z) which
const carve = (X, [x0,x1,y0,y1,z0,z1], solid, stone) => { for (let x=x0;x<=x1;x++) for (let y=y0;y<=y1;y++) for (let z=z0;z<=z1;z++) if (solid(x,y,z) && [[1,0,0],[-1,0,0],[0,1,0],[0,-1,0],[0,0,1],[0,0,-1]].some(([a,b,c]) => !solid(x+a,y+b,z+c))) X.put(x, y, z, stone(x,y,z)); };
const PUFF = {flat:true, v:[0,.25,0], size:.42, life:.7, col:'#cfc9a0', add:false, op:.6};
const placed = ([t, q]) => [t, {a:[0,0,5], ...q}]; // a shot given by `at` alone
// a thing lying on the ground where something fell: it hops up, settles and turns, as a dropped item does
const drop = (X, icon, s=.03) => { const m = window.WK.itemModel(icon, s); m.visible = false; X.s.add(m); return (t, t0, p) => { const q = t - t0; m.visible = q > 0; m.position.copy(p).y += .32 + Math.max(0, Math.sin(Math.min(q/.45, 1)*Math.PI))*.45 + (q > .45 ? Math.sin(q*2.4)*.06 : 0); m.rotation.y = q*1.6; }; };
window.TR.dropped = drop;
// -- end helpers --

// ---------- Seam Crawler: stalks, freezes, pounces, misses, is hit, runs for the dark ----------
trailer('seam-crawler', {title:'Seam Crawler', dur:30, biome:'deep_shelf', cave:true, haze:'#1b1430', hazeK:.5, top:'#04020a', fog:[7,26], amb:.5, ambCol:'#a9a2f0', skyCol:'#7f8fd8', bounce:'#3a2c50', key:.2, keyCol:'#b7c4ff', keyAt:[2,15,3], rim:.7, rimCol:'#9a86ff', fill:.2, moteN:34, moteCol:'#8d7bb8', bloom:1.05, lift:'#0a0720', tint:'#fff0ee',
  slow:[[13.06,13.2,.35],[19.02,19.14,.35]],
  set(X){
    // a chamber with a chimney in its roof: one pale pool of light, and dark all round it
    const zb = (x,y) => { const e = Math.max(0, Math.abs(x+1) - 6); return -5 + e*.55 + (Math.abs(x+1) > 5 ? (SET.vein(x, y, 31, 3)-.5)*2.4 : 0) + (y < 2 && Math.abs(x+1) > 5 ? .9 : 0); }, zf = (x,y) => 9 - Math.max(0, Math.abs(x) - 7)*.5 + (SET.vein(x, y, 37, 3)-.5)*2.2;
    const roof = (x,z) => 8 + Math.round((SET.vein(x, z, 41, 3)-.5)*2 - Math.max(0, Math.abs(x+1)-6)*.35), hole = (x,z) => Math.hypot(x-1.4, z-2.6) < 2.2;
    const lump = (x,z) => Math.hypot(x,z-1) > 6.4 && SET.vein(x, z, 43, 2.4) > .74 ? 1 : 0;
    carve(X, [-15,15,-1,13,-8,12], (x,y,z) => y <= lump(x,z) || z <= zb(x,y) || (x < -5 && x > -9 && z < 0 && y <= 3) || z >= zf(x,y) || Math.abs(x) > 13 || (y >= roof(x,z) && !hole(x,z)), (x,y,z) => { if (x < -5 && z < 1 && y > 0 && y < 5) return 'end_stone'; const n = SET.vein(x+z*2, y*1.4+z, 8, 3); return n < .05 ? 'void_slate' : n < .1 ? 'cobbled_void_slate' : 'end_stone'; });
    [[-8,-1,3],[-5,2,2],[4,-3,3],[7,0,4],[-4,6,3],[5,6,2],[2,-2,1]].forEach(([x,z,n]) => SET.spike(X, x, roof(x,z)-1, z, n, 'end_stone'));
    [[-8,-2,3],[8,-1,2],[-7,4,1],[7,5,2],[-9,0,1]].forEach(([x,z,n]) => SET.spike(X, x, 1, z, n, 'end_stone', true));
    const drop = (x,z,b) => { let y = 9; while (X.has(x,y-1,z)) y--; X.put(x, y-1, z, b); };
    [[-5,-4],[4,-4],[6,-2],[-6,-3]].forEach(([x,z]) => drop(x,z,'crawler_sac'));
    [[-6,7,-4],[5,6,-4],[-7,1,-3]].forEach(([x,y,z]) => { if (!X.has(x,y,z)) X.put(x,y,z,'cobweb'); });
    X.C = X.mob('seam-crawler', {s:1.08}); X.D = [X.mob('seam-crawler'), X.mob('seam-crawler', {s:.8})]; X.P = X.player(); X.swd = X.P.hold('sword', .05);
    X.lampG = new TH.Group(); X.blk('lantern', 0, 0, 0, {g:X.lampG, s:.62}); X.s.add(X.lampG);
    X.lan = X.lamp(V3(), '#ffb25e', 1.2, 13); X.eye = X.lamp(V3(), '#a25cff', .3, 3.4);
    X.sh = X.shaft(V3(1.8,10,3.2), V3(.6,-.4,1.2), 2.3, '#9fb0ff', .11);
  },
  upd(t, X){
    const C = X.C, P = X.P, wz = -4.48, up = V3(0,0,1); X.swd.visible = true; if (X.shr) X.shr.visible = false;
    // ---- the player: in with a lantern, listens, is startled, sidesteps, strikes, loses it, is caught, gets up, sets the light down
    const PK = [[0,8.4,0,1.6],[3.5,1.4,0,1.2],[7.42,1.4,0,1.2],[7.8,2.1,0,1.4],[12.7,2.1,0,1.4],[13.02,1.5,0,-.3],[13.7,1.5,0,-.3],[14.15,2.3,0,.5],[15.4,2.3,0,.5],[16.6,1.8,0,.9],[30,1.8,0,.9]];
    P.path(PK, t);
    const run = t < 3.5, side = V3(6,1.4,5.4), wall = V3(-2.2,4.4,-4.4);
    // ---- the crawler
    C.onWall = t < 6.98 || t > 22.6; C.still = false; C.hurt(0); C.g.visible = true;
    const S1 = [[7.5,-1.6,0,-1.4],[9.25,-1.6,0,-1.4],[9.5,-2.3,0,-.3],[10.05,-2.3,0,-.3],[10.25,-1.5,0,.5],[12.95,-1.5,0,.5]], miss = V3(3.2,0,2.3), kn = V3(4.1,0,2.9);
    const S2 = [[15.0,4.1,0,2.9],[15.35,4.1,0,2.9],[15.95,1.4,0,4.3],[16.5,-2.6,0,3.9],[16.9,-4.6,0,1.7],[17.5,-4.6,0,1.7],[17.75,-2.7,0,1.4],[18.6,-2.7,0,1.4]];
    const top = V3(2.0,.28,.88), S3 = [[21.0,2.0,.28,.88],[21.25,.6,0,-.2],[21.95,-2.3,0,-3.1],[22.12,-2.5,0,-3.75]];
    if (t < 1.75){ // on a ledge over the way in: it hears him, and is off along the wall
      creep(C, X, [[0,-6.7,3,-1.5],[.75,-6.7,3,-1.5],[.95,-6.5,3,-1.0],[1.45,-6.5,3,-1.0],[1.75,-5.6,3,-2.2]], t, t < .7 ? V3(-9.4,0,-1.6) : V3(6,0,1.6), 18); C.seq2([[0,'idle_taste',1.6],[.72,'walk',1.3],[.97,'freeze'],[1.42,'walk',1.4]], t, .1); C.onWall = false; C.still = false;
    } else if (t < 6.98){ // on the wall over the way in: a dart, a freeze, a dart
      const y = 5.0 - seg(t,4.3,4.5)*.4, x = -2.3 + seg(t,4.3,4.5)*.1, w = Math.sin(t*1.3)*.05 + .3 - seg(t,4.3,4.5)*.2;
      C.g.position.set(x, y, wz); C.orient(up, V3(.25+w,-1,0)); C.seq2([[1.7,'freeze'],[3.3,'idle_taste'],[4.28,'climb',1.4],[4.52,'freeze'],[6.2,'drop_windup',.9]], t, .1);
    } else if (t < 7.5){ const u = cl((t-6.98)/.46), a = V3(-2.2,4.6,wz); C.g.position.copy(arc(a, V3(-1.6,0,-1.4), u, .25)); C.g.position.y = lerp(4.6, 0, u*u); const k = ss(u*1.3); C.orient(V3(0,k,1.001-k), V3(.6*k,-(1-k),.55*k)); C.hd = undefined; C.seq2([[6.98,'leap',1.3]], t); }
    else if (t < 12.95){ creep(C, X, S1, t, flat(P.g.position), 16); C.seq2([[6.98,'leap',1.3],[7.6,'freeze'],[9.23,'walk',1.3],[9.52,'freeze'],[10.03,'walk',1.3],[10.27,'idle_taste'],[11.5,'freeze'],[12.05,'pounce_windup',.9]], t, .1); C.still = t < 10.3 || t > 11.4; }
    else if (t < 13.45){ const u = cl((t-12.95)/.45), a = V3(-1.5,0,.5); C.at(arc(a, miss, u, 1.25), C.hd = yaw(a, miss)); C.g.rotation.order = 'YXZ'; C.g.rotation.x = -Math.cos(u*Math.PI)*.5; C.seq2([[12.95,'leap',1.7]], t); }
    else if (t < 15.0){ const k = seg(t,13.4,13.7)*.35, h = seg(t,14.28,14.55), p = miss.clone().add(V3(k*.9,0,k*.35)).lerp(kn, h); C.at(p, yaw(V3(-1.5,0,.5), miss) + seg(t,13.4,13.7)*.7 + h*.5); C.hd = C.g.rotation.y; C.hurt(t > 14.28 && t < 14.62 ? 1 : 0); C.seq2([[13.38,'sprawl'],[14.28,'hurt'],[14.72,'freeze']], t, .1); }
    else if (t < 18.6){ creep(C, X, S2, t, flat(P.g.position), 18); C.still = t > 17; C.seq2([[14.72,'freeze'],[15.33,'walk',1.6],[16.92,'freeze'],[17.48,'walk',1.2],[17.72,'freeze'],[17.85,'pounce_windup',.9]], t, .1); }
    else if (t < 19.06){ const u = cl((t-18.6)/.42), a = V3(-2.7,0,1.4); C.at(arc(a, V3(1.5,.75,.95), u, .8), C.hd = yaw(a, P.g.position)); C.g.rotation.x = -Math.cos(u*Math.PI)*.45; C.seq2([[18.6,'leap',1.8]], t); }
    else if (t < 21.0){ C.g.rotation.x = 0; C.at(V3(1.5,.75,.95).lerp(top, seg(t,19.04,19.4)), C.hd = yaw(V3(-2.7,0,1.4), V3(1.8,0,.9)) + Math.sin(t*2.6)*.05); C.seq2([[18.89,'bite'],[19.45,'bite_windup'],[20.09,'bite'],[20.7,'idle_twitch']], t, .1); }
    else if (t < 22.12){ creep(C, X, S3, t, null, 16); C.seq2([[20.98,'walk',1.7]], t, .1); }
    else { const y = lerp(.35, 5.2, seg(t,22.12,23.3)) + seg(t,28.5,28.8)*.9; C.g.position.set(-2.5 + seg(t,22.12,23.3)*.5, y, wz); const q = seg(t,23.4,24.0)*2.75*(1 - seg(t,28.3,28.55)); C.orient(up, V3(Math.sin(q+.12), Math.cos(q+.12), 0)); C.seq2([[22.1,'climb',1.5],[23.35,'turn_left'],[24.02,'freeze'],[25.1,'idle_taste'],[27.3,'freeze'],[28.3,'climb',1.6]], t, .12); C.still = t > 27.2; }
    // two more in the dark at the end, drawn by the fight and turned back by the light
    const [D, E] = X.D, on = t > 21.2; D.g.visible = E.g.visible = on;
    if (on){ creep(D, X, [[23.8,-7.6,0,2.6],[24.1,-5.9,0,2.3],[25.2,-5.9,0,2.3],[25.42,-4.7,0,1.9],[27.35,-4.7,0,1.9],[27.95,-8.4,0,2.8]], t, flat(P.g.position)); D.seq2([[21,'freeze'],[23.78,'walk',1.4],[24.12,'freeze'],[25.18,'walk',1.4],[25.44,'freeze'],[26.2,'pounce_windup',.6],[27.33,'walk',1.7],[28,'freeze']], t, .1); D.still = true;
      E.onWall = true; const y = 5.4 - seg(t,24.5,24.8)*1.1 - seg(t,25.8,26)*.6 + seg(t,27.5,28)*2.4; E.g.position.set(2.6, y, wz); E.orient(up, V3(-.3,-1,0).multiplyScalar(t > 27.45 ? -1 : 1)); E.seq2([[21,'freeze'],[24.48,'climb',1.4],[24.82,'idle_twitch'],[25.78,'climb',1.4],[26.02,'freeze'],[27.45,'climb',1.6]], t, .1); }
    // ---- his eyes, hands and feet
    const cl0 = low(C, .4); gaze(P, X, t < 1.4 ? V3(-4,1.4,2) : t < 2.6 ? V3(2,1.2,5) : t < 4.55 ? V3(-4,1.4,1) : t < 5.5 ? side : t < 6.5 ? V3(-6,1.2,4) : t < 9.1 ? cl0 : t < 9.62 ? side : t < 14.9 ? cl0 : t < 16.3 ? cl0 : t < 17.95 ? V3(5,1.2,3.6) : t < 24.4 ? cl0 : t < 25.2 ? V3(-5,1,2) : t < 26.7 ? V3(.6,.1,1.5) : t < 27.6 ? V3(-5,.8,2) : V3(-2,4.6,-4), t > 13 && t < 14 ? 16 : 9);
    if (!run){ const f = t < 4.6 ? V3(-4,0,1.4) : t < 5.7 ? V3(3,0,5) : t < 6.9 ? V3(-3,0,4) : t < 15.2 ? C.g.position : t < 16.2 ? C.g.position : t < 18.35 ? V3(5,0,3.6) : t < 24 ? V3(-3.4,0,1.4) : V3(-2,0,2); P.g.rotation.y = turn(P, X, yaw(P.g.position, f), t > 18.3 && t < 19 ? 12 : 8); } else P.hd = P.g.rotation.y;
    const stp = Math.abs(wrap(P.g.rotation.y - (P.ly || 0)))/Math.max(X.dt, .01); P.ly = P.g.rotation.y; if (!run && stp > .8 && t < 18.8){ const s = Math.sin(t*11)*Math.min(.4, stp*.1); P.parts.right_leg.rotation.x += s; P.parts.left_leg.rotation.x -= s; }
    if (t > 7.4 && t < 8.1){ P.parts.right_leg.rotation.x = -.5*Math.sin((t-7.4)/.7*Math.PI); P.parts.left_leg.rotation.x = .4*Math.sin((t-7.4)/.7*Math.PI); }
    if (t > 12.7 && t < 13.04) P.g.position.y += Math.sin((t-12.7)/.34*Math.PI)*.28;
    const dn = seg(t,18.98,19.3)*(1 - seg(t,23.7,24.7)); P.g.rotation.x = 0; fall(P, dn);
    if (dn > .05){ const w = Math.sin(t*15)*.25*(t > 19.2 && t < 21 ? 1 : 0); P.parts.right_leg.rotation.x = -.5*dn + w; P.parts.left_leg.rotation.x = -.2*dn - w; }
    P.parts.right_arm.rotation.x = -.35 - seg(t,12,12.5)*.5*(1-seg(t,14.6,15)) - dn*.9; P.swing(t, 14.14, 1.15); P.hurt(t > 19.0 && t < 19.4 || t > 20.24 && t < 20.55 ? 1 : 0);
    const put = seg(t,25.5,26.1), stand = seg(t,26.35,26.9), la = P.parts.left_arm, bend = put*(1-stand); // he goes down on one knee and sets the lantern on the ground
    la.rotation.set(-.95 - seg(t,4.7,5.3)*.5*(1-seg(t,6.4,7)) - Math.sin(t*2)*.03 + stand*.9 - dn*.4, 0, .12 + dn*.35);
    if (bend > 0){ P.g.position.y -= .42*bend; P.g.rotation.x = .28*bend; P.parts.right_leg.rotation.x = 1.15*bend; P.parts.left_leg.rotation.x = -1.0*bend; la.rotation.x = -.75; }
    la.updateWorldMatrix(true, false); const h = la.localToWorld(V3(0,-.68,0)), hand = V3(h.x, Math.max(h.y-.32, .19), h.z); if (t < 26.1) X.gd = flat(hand, .19); X.lampG.position.copy(t > 26.1 && X.gd ? X.gd : hand); X.lampG.rotation.z = Math.sin(t*5)*.06*(t < 25.5 ? 1 : 0);
    X.lan.position.copy(X.lampG.position).y += .25; X.lan.intensity = (2.1 + stand*1.1)*(1 + Math.sin(t*13)*.05 + Math.sin(t*7.7)*.05) - dn*.6; X.lan.distance = 13 + stand*3;
    const flare = seg(t,12.05,12.5)*(1-seg(t,12.95,13.1)) + seg(t,17.85,18.3)*(1-seg(t,18.6,18.8)); X.head = C.ready ? C.wpos('head') : low(C); X.eye.position.copy(X.head).add(t < 6.9 || t > 22.2 ? V3(0,0,.7) : V3(0,.4,0)); X.eye.intensity = .06 + flare*.3; C.g.updateMatrixWorld(true); X.eyes = C.g.localToWorld(V3(0,.34,.62));
    X.pc = P.g.position.clone().add(V3(0,1.2,0)); X.face = P.g.position.clone().add(V3(0,1.62,0)); X.c = low(C,.4);
  },
  shots:[
    [0, {on:X => X.pc.clone().lerp(V3(-6,3.1,-1.2), .55), at:(X,t,u) => V3(-9.0+u*.5, 4.35-u*.2, -2.6+u*.3), fov:46, focus:(X,t) => V3(-6.5,3.3,-1.2).lerp(X.pc, seg(t,1.4,2)), follow:3, dof:1}],
    [3.5, {on:X => V3(-.1,2.35,-1), at:(X,t,u) => V3(.1-u*.2,1.25,4.2-u*.5), fov:54, fov2:49, focus:(X,t) => X.face.clone().lerp(X.eyes, seg(t,4.7,5.3)), dof:1.5}],
    [5.9, {on:X => X.head, at:(X,t,u) => V3(-1.35,3.0-u*.1,-2.5), fov:46, fov2:40, roll:-6, roll2:4, dof:1.2}],
    [6.95, {on:X => V3(-.5,.95,-.5), at:() => V3(-4.3,.5,-2.3), fov:56, dof:.7}],
    [8.6, {on:X => X.c.clone().add(V3(.2,.1,0)), at:(X,t,u) => V3(3.3-u*.2,.7,.55), fov:46, follow:7, focus:X => X.eyes, dof:.7}],
    [10.7, {on:X => X.head, at:(X,t,u) => V3(.95-u*.45,.4,1.5-u*.15), fov:44, fov2:40, dof:.9, focus:X => X.eyes, roll:3, roll2:-2}],
    [12.82, {on:X => V3(.4,1.05,.7), at:() => V3(5.0,.5,2.9), fov:58, dof:.5}],
    [13.75, {on:X => V3(2.75,.8,1.1), at:(X,t,u) => V3(1.9+u*.3,1.0,5.3), fov:50, follow:5}],
    [15.28, {on:X => X.pc.clone().add(V3(-.4,-.4,.4)), at:() => V3(.2,.4,5.7), fov:56, focus:X => X.pc, dof:.8}],
    [17.0, {on:X => X.face.clone().add(V3(-1.6,-.3,.55)), at:(X,t,u) => V3(4.1-u*.3,1.45,2.55), fov:44, focus:(X,t) => X.face.clone().lerp(X.eyes, seg(t,17.6,17.95)), dof:1.2}],
    [18.55, {on:X => V3(1.1,1,.8), at:() => V3(-.2,.7,5.0), fov:52, dof:.6}],
    [19.55, {on:X => X.head.clone().add(V3(0,.1,0)), at:(X,t,u) => V3(4.5-u*.15,1.0-u*.1,.95-u*.35), fov:50, fov2:44, dof:.8, focus:X => X.eyes}],
    [20.95, {on:X => X.head, at:(X,t) => { const p = X.C.g.position, w = seg(t,21.95,22.6); return V3(p.x+1.9-w*.4, Math.max(.6, p.y*.55+.5), Math.min(p.z+2.4, 4)+w*.6); }, fov:52, follow:9}],
    [23.55, {on:X => X.pc.clone().add(V3(-.5,-.25,0)), at:(X,t,u) => V3(3.9-u*.2,.75,3.7-u*.3), fov:48, follow:4}],
    [25.35, {on:X => V3(-1.4,1.9,0), at:(X,t,u) => V3(3.6+u*.2,2.3+u*.2,5.9), fov:51, dof:.4}],
    [28.05, {on:X => X.head.clone().add(V3(0,.1,0)), at:(X,t,u) => V3(-1.2,3.7+u*.5,-1.1), fov:44, dof:1.1}]].map(placed),
  caps:[[.6,'Something in the wall has heard you.'],[4.4,'Dust means one is about to drop.'],[8.7,'It stalks in bursts, and freezes when you look.'],[10.4,'But it won’t hold still for long.'],[11.9,'The crouch is your warning.'],[13.1,'Sidestep the pounce and it sprawls. Hit it then.'],[15.4,''],[17.2,'Lose sight of it, and it tries again.'],[19.2,'If it lands, it pins you a moment'],[21,'and runs back to the dark.'],[24.2,'Set a light down.'],[27.2,'They won’t cross it.'],[29.6,'']],
  cues:[[.9,X => X.snd('seam_crawler/step',.6)],[2.2,X => { X.snd('seam_crawler/step',.6); X.bits('end_stone', V3(-2.3,5.4,-4.2), 2, {sp:.6, up:.1}); }],
    [4.3,X => { X.snd('seam_crawler/ambient',.8); X.emit('white_ash', V3(-2.2,4.3,-4), {n:16, r:.5, v:[0,-1.2,.2], sp:.3, life:1.6, size:.15, col:'#efe8b4', add:false}); }],
    ...[4.7,5,5.3,5.6,5.9,6.1,6.3,6.5,6.7,6.85].map((a, i) => [a, X => { X.emit('white_ash', V3(-2.2+(i%3-1)*.4,3.9,-4), {n:9, r:.4, v:[0,-1.7,.35], sp:.25, life:1.3, size:.15, col:'#efe8b4', add:false}); if (i > 4 || i%2) X.bits('end_stone', V3(-2.2,4.3,-4), i > 4 ? 3 : 1, {sp:.9, up:.1}); }]),
    [6.96,X => X.snd('seam_crawler/drop')],[7.44,X => { X.emit('poof', V3(-1.6,.15,-1.4), {...PUFF, n:18, sp:2.3, r:.3}); X.bits('end_stone', V3(-1.6,.1,-1.4), 8, {sp:3}); X.C.jolt(1.4); X.shake(.8); }],
    [9.25,X => X.snd('seam_crawler/step')],[10.05,X => X.snd('seam_crawler/step')],[12.05,X => X.snd('seam_crawler/windup')],[12.95,X => { X.snd('seam_crawler/pounce'); X.emit('poof', V3(-1.5,.12,.5), {...PUFF, n:8, sp:1.6, r:.2}); }],
    [13.4,X => { X.emit('poof', V3(3.3,.12,2.3), {...PUFF, n:20, sp:2.6, r:.3, size:.5}); X.bits('end_stone', V3(3.4,.1,2.3), 6, {sp:4}); X.C.jolt(1.6); X.shake(1); }],
    [14.27,X => { X.snd('seam_crawler/hurt'); X.emit('crit', low(X.C,.5), {n:9, sp:4.6, v:[.8,1.8,.4], size:.2, life:.5, g:5}); X.shake(.6); }],
    [15.35,X => X.snd('seam_crawler/step')],[15.85,X => { X.snd('seam_crawler/step'); X.emit('poof', V3(1.6,.1,4.2), {...PUFF, n:8, sp:1.4, r:.2}); }],[16.5,X => X.snd('seam_crawler/step',.7)],[17.5,X => X.snd('seam_crawler/step',.6)],
    [17.85,X => X.snd('seam_crawler/windup')],[18.6,X => X.snd('seam_crawler/pounce')],
    [19.02,X => { X.snd('seam_crawler/bite'); X.shake(1.4); X.C.jolt(1.2); X.flash(V3(1.4,1.4,1.8),'#8a5cff',.7,.3); X.emit('crit', X.pc, {n:12, sp:2.6, v:[.6,1.2,0], size:.22, life:.5, g:5}); }],[19.28,X => { X.emit('poof', V3(2.8,.15,.8), {...PUFF, n:16, sp:2.2, r:.6}); X.shake(.6); }],[19.45,X => X.snd('seam_crawler/rear')],[20.24,X => { X.snd('seam_crawler/bite'); X.shake(.5); }],
    ...[21.1,21.5,22,23.8,24.2,24.6].map(a => [a, X => X.emit('effect', X.P.g.position.clone().add(V3(a < 23.5 ? .9 : 0,a < 23.5 ? .4 : 1,0)), {n:5, r:.5, v:[0,.8,0], sp:.3, life:1, size:.22, col:'#8fb0d8'})]),
    [21.02,X => X.snd('seam_crawler/step')],[21.6,X => X.snd('seam_crawler/step')],[22.15,X => { X.snd('seam_crawler/step',.8); X.bits('end_stone', V3(-2.5,.6,-4), 5, {sp:1.4}); }],[22.7,X => X.bits('end_stone', V3(-2.4,2.6,-4), 4, {sp:1})],
    [24.1,X => X.snd('seam_crawler/ambient',.6)],[25.2,X => X.snd('seam_crawler/step',.7)],[26.12,X => { X.flash(X.lampG.position.clone().add(V3(0,.5,0)),'#ffc27a',.7,.5); X.emit('poof', X.lampG.position.clone(), {...PUFF, n:6, sp:.8, r:.1, size:.25}); }],[27.35,X => X.snd('seam_crawler/hurt',.5)],[27.5,X => X.snd('seam_crawler/step',.8)],[28.3,X => X.snd('seam_crawler/step',.7)]],
  still:11.9, more:[{ uses:X => [X.C, ...X.D, X.P],
  // ---- the second part: what it does when it isn't after you, what it hunts, and a fight up close
  dur:25,
  set(X){
    X.sac = new TH.Group(); X.sac.position.set(-1.6,2.55,-4.05); X.blk('crawler_sac', 0, 0, 0, {g:X.sac, s:1.2}); X.s.add(X.sac); X.sac.visible = false;
    X.S = X.mob('scutter', {s:1.05}); X.S.g.visible = false; X.str = drop(X, 'string'); X.dusk = X.lamp(V3(1,4.2,2.6), '#b9b4ff', 0, 13);
  },
  upd(t, X){
    const C = X.C, [D, E] = X.D, S = X.S, P = X.P, O = V3(-1.6,0,-2.9); X.swd.visible = true; if (X.shr) X.shr.visible = false; X.dusk.intensity = 2.1; X.dusk.position.set(t < 10.6 ? 0 : 1, 3, t < 10.6 ? 2.4 : 3.4); X.lan.intensity = 0; X.lampG.position.set(0,-40,0); X.eye.intensity = .1; X.sh.visible = true;
    // ---- a sac on the wall stirs, and a small one drops out
    X.sac.visible = true; const st = seg(t,.5,2.1), sw = Math.sin(t*17)*.09*st*(t < 2.2 ? 1 : 0); X.sac.scale.set(1+sw, 1-sw*.7, 1+sw); X.sac.rotation.z = sw*.8; if (t > 2.2) X.sac.scale.setScalar(.72);
    E.g.visible = t > 2.2 && t < 10.6; const u = cl((t-2.2)/.5);
    if (t < 2.72){ E.g.position.set(-1.6, lerp(2.2,0,u*u), lerp(-3.9,-2.9,u)); E.g.rotation.set(.5*(1-u), E.hd = .3, 0, 'YXZ'); }
    else { creep(E, X, [[3.5,-1.6,0,-2.9],[3.75,-.9,0,-2.2],[4.4,-.9,0,-2.2],[4.65,-.35,0,-1.5],[6.3,-.35,0,-1.5],[6.5,.35,0,-1.0],[10.6,.35,0,-1.0]], t, t < 5.6 ? C.g.position : t < 8.6 ? V3(3,0,1) : D.g.position, 12); E.g.rotation.x = 0; }
    E.seq2([[2.2,'leap',1.4],[2.72,'freeze'],[3.48,'walk',1.5],[3.77,'freeze'],[4.38,'walk',1.5],[4.67,'greet'],[5.9,'freeze'],[6.28,'walk',1.5],[6.52,'play'],[8.5,'idle_twitch']], t, .1);
    // ---- the grown one grooms and greets it, keeps watch while another sleeps, and then smells a meal
    D.g.visible = t < 10.6; D.at(V3(3.1,0,-1.7), -.7); D.seq2([[0,'idle_taste'],[4.0,'doze_in'],[5.9,'doze']], t, .3);
    const HK = [[0,1.0,0,-2.5],[10.6,1.0,0,-2.5],[10.65,-4.4,0,-.9],[11.2,-4.4,0,-.9],[12.4,-3.3,0,-.5],[13.0,-3.3,0,-.5],[13.9,-2.5,0,-.2],[14.7,-2.5,0,-.2]], prey = V3(1.3,0,1.2);
    const FK = [[17.4,2.6,0,-.6],[18.0,1.6,0,.3],[18.75,1.6,0,.3],[18.95,.95,0,.85],[19.9,.95,0,.85],[20.25,1.55,0,.2],[25,1.55,0,.2]];
    if (t < 14.7){ creep(C, X, HK, t, t < 5 ? E.g.position : t < 8.6 ? V3(2,0,3) : t < 10.6 ? V3(5,0,4) : S.g.position, 9); }
    else if (t < 15.12){ const w = cl((t-14.7)/.4), a = V3(-2.5,0,-.2); C.at(arc(a, prey, w, 1.05), C.hd = yaw(a, prey)); C.g.rotation.order = 'YXZ'; C.g.rotation.x = -Math.cos(w*Math.PI)*.45; }
    else if (t < 17.4){ C.at(prey, C.hd = yaw(V3(-2.5,0,-.2), prey) + seg(t,15.9,16.2)*.5); C.g.rotation.x = 0; }
    else { creep(C, X, FK, t, P.g.position, 12); C.g.rotation.x = 0; }
    C.seq2([[0,'idle_groom'],[4.4,'freeze'],[4.8,'greet'],[6.0,'idle_groom'],[8.9,'perk'],[9.5,'freeze'],[10.64,'freeze'],[11.18,'stalk'],[12.42,'freeze'],[12.98,'stalk'],[13.92,'pounce_windup',.9],[14.7,'leap',1.8],[15.12,'sprawl'],[16.3,'idle_twitch'],[17.4,'walk',1.3],[18.02,'bite_windup',2],[18.85,'bite_miss'],[19.68,'hurt'],[20.1,'freeze'],[20.62,'hurt'],[20.86,'death']], t, .1);
    C.still = t > 8.9 && t < 13.9; C.hurt(t > 19.66 && t < 19.95 || t > 20.6 && t < 21.0 ? 1 : 0); C.g.visible = t < 22.3; if (t > 21) C.g.position.y = 0;
    X.str(t, 22.3, V3(1.55,0,.2));
    // ---- the Scutter: digs, freezes, rolls up under the pounce, bowls off, opens and runs
    S.g.visible = t > 10.6 && t < 17.4; const SK = [[10.6,3.6,0,2.6],[11.3,2.2,0,1.7],[12.2,2.2,0,1.7],[12.7,1.3,0,1.2],[15.05,1.3,0,1.2],[15.6,3.0,0,2.5],[16.0,3.5,0,2.9],[16.6,3.5,0,2.9],[17.6,8.6,0,5.4]]; creep(S, X, SK, t, V3(-.6,0,1.6), 10);
    if (t > 14.75 && t < 16.1) S.g.position.y = Math.abs(Math.sin((t-15.05)*7))*.28*cl((16-t)*1.4)*(t > 15.05 ? 1 : 0); S.seq2([[10.6,'walk',1.1],[11.3,'forage'],[12.2,'walk',1.1],[12.7,'forage'],[14.25,'perk'],[14.72,'curl_in',2],[15.05,'curled_roll',1.3],[16.0,'curled'],[16.2,'uncurl',1.8],[16.62,'run']], t, .1); S.hurt(t > 15.08 && t < 15.3 ? .8 : 0);
    // ---- the player: only for the fight
    P.g.visible = t > 17.0; const PK = [[17,4.6,0,3.8],[17.7,.7,0,1.9],[18.6,.7,0,1.9],[18.95,-.1,0,2.5],[19.35,-.1,0,2.5],[19.65,.35,0,1.75],[23,.35,0,1.75],[25,.35,0,1.75]]; P.path(PK, t); P.g.rotation.x = 0;
    const pr = t > 17.75; if (pr){ P.g.rotation.y = turn(P, X, yaw(P.g.position, C.g.visible ? C.g.position : V3(1.55,0,.2)), 10); if (t > 18.55 && t < 19.05){ const k = Math.sin((t-18.55)/.5*Math.PI); P.g.position.y = k*.22; P.g.rotation.x = -.14*k; } } else P.hd = P.g.rotation.y;
    gaze(P, X, t < 22.4 ? low(C,.4) : V3(1.55,.35,.2), 9); P.parts.right_arm.rotation.x = -.35 - seg(t,18.9,19.3)*.4*(1-seg(t,21,21.6)); P.swing(t, 19.54, 1.15); P.swing(t, 20.46, 1.1);
    C.g.updateMatrixWorld(true); X.head = C.ready ? C.wpos('head') : low(C); X.eyes = C.g.localToWorld(V3(0,.34,.62)); X.eye.position.copy(X.head).add(V3(0,.4,0)); X.pc = P.g.position.clone().add(V3(0,1.2,0)); X.c = low(C,.35); X.e = low(E,.2); X.sp = low(S,.2);
  },
  shots:[
    [0, {on:X => V3(-1.55,1.9,-3.9), at:(X,t,u) => V3(.5-u*.2,1.25,-1.3), fov:46, fov2:40, dof:.8}],
    [2.15, {on:X => X.e.clone().lerp(X.c,.35).add(V3(0,.15,0)), at:(X,t,u) => V3(-2.3+u*.5,.5,-.3+u*.3), fov:48, dof:.7, focus:X => X.e, follow:7}],
    [6.1, {on:X => X.e.clone().lerp(X.c,.25).add(V3(0,.12,0)), at:(X,t,u) => V3(-.9+u*.2,.42,.7), fov:46, fov2:41, dof:.9, focus:X => X.e}],
    [7.9, {on:X => V3(2.2,.35,-2), at:(X,t,u) => V3(3.0-u*.15,.6,1.0-u*.2), fov:48, fov2:42, dof:.9, focus:(X,t) => V3(3.1,.3,-1.5).lerp(X.eyes, seg(t,8.8,9.2))}],
    [10.6, {on:X => X.sp.clone().lerp(X.c,.12).add(V3(-.3,.25,0)), at:(X,t,u) => V3(4.2-u*.3,.6,3.6), fov:46, focus:(X,t) => X.sp.clone().lerp(X.c, seg(t,11.5,12)*(1-seg(t,12.9,13.2))), dof:1.2, follow:3}],
    [12.75, {on:X => X.head.clone().add(V3(.25,.02,0)), at:(X,t,u) => V3(-1.3-u*.1,.42,1.5-u*.25), fov:44, focus:X => X.eyes, dof:.9, follow:6}],
    [14.55, {on:X => V3(-.1,.6,.7), at:() => V3(.9,.6,4.9), fov:52, dof:.5}],
    [15.5, {on:X => X.sp.clone().lerp(X.c,.3), at:(X,t,u) => V3(1.0,.8,5.0), fov:48, follow:5, dof:.6}],
    [17.3, {on:X => X.pc.clone().lerp(X.c,.55), at:(X,t,u) => V3(-1.9+u*.2,.75,-.7), fov:54, follow:6, dof:.5}],
    [19.45, {on:X => X.c.clone().add(V3(-.3,.35,.4)), at:(X,t,u) => V3(3.6-u*.2,.8,2.7), fov:48, follow:6, dof:.6}],
    [22.2, {on:X => V3(1.5,.4,.3), at:(X,t,u) => V3(2.8-u*.2,.7,2.3-u*.2), fov:44, fov2:38, dof:.9}]],
  caps:[[.6,'The small ones hatch from sacs in the dark.'],[4.6,''],[6.2,'Left alone, they groom and play.'],[8.2,'One sleeps, and another keeps watch.'],[10.7,''],[11.8,'They hunt Scutters.'],[15.3,'Rolled up tight, this one gets away.'],[17.6,'Up close it rears before it bites. Step back.'],[19.5,'Now.'],[20.6,''],[22.3,'It may leave you a little String.'],[24.4,'']],
  cues:[[.6,X => X.snd('seam_crawler/ambient',.5,1.3)],[2.2,X => { X.snd('seam_crawler/drop',.7,1.3); X.bits('crawler_sac', V3(-1.6,2.4,-3.8), 12, {sp:2.2, up:.6}); X.emit('poof', V3(-1.6,2.3,-3.8), {...PUFF, flat:false, n:8, sp:1, r:.3, size:.3}); }],[2.7,X => { X.emit('poof', V3(-1.6,.1,-2.9), {...PUFF, n:7, sp:1.2, r:.15, size:.26}); }],[3.5,X => X.snd('seam_crawler/step',.4,1.5)],[4.4,X => X.snd('seam_crawler/step',.4,1.5)],[4.9,X => X.snd('seam_crawler/ambient',.6)],[6.6,X => X.snd('seam_crawler/ambient',.45,1.45)],[6.3,X => X.snd('seam_crawler/step',.4,1.5)],
    [8.95,X => X.snd('scutter/dig',.35)],[11.5,X => { X.snd('scutter/dig',.6); X.bits('end_stone', V3(1.9,.1,1.7), 4, {sp:1.4}); }],[12.9,X => { X.snd('scutter/dig',.6); X.bits('end_stone', V3(1.0,.1,1.3), 4, {sp:1.4}); }],[13.92,X => X.snd('seam_crawler/windup')],[14.7,X => { X.snd('seam_crawler/pounce'); X.emit('poof', V3(-2.5,.1,-.2), {...PUFF, n:8, sp:1.6, r:.2}); }],[14.76,X => X.snd('scutter/curl')],
    [15.08,X => { X.snd('scutter/hurt',.7); X.shake(.8); X.C.jolt(1.2); X.emit('crit', X.sp, {n:8, sp:2.8, v:[.6,1.2,.6], size:.18, life:.45, g:5}); X.emit('poof', V3(1.3,.12,1.2), {...PUFF, n:16, sp:2.4, r:.3}); }],[16.65,X => X.snd('scutter/step',.8,1.2)],[17.0,X => X.snd('scutter/step',.6,1.2)],[17.45,X => X.snd('seam_crawler/step')],
    [18.04,X => X.snd('seam_crawler/rear')],[18.95,X => { X.snd('seam_crawler/bite',.8); X.shake(.4); X.emit('poof', V3(.7,.1,1.2), {...PUFF, n:9, sp:1.6, r:.2, size:.32}); }],
    ...[19.66,20.6].map((a, i) => [a, X => { X.snd(i ? 'seam_crawler/death' : 'seam_crawler/hurt'); X.shake(.6); X.emit('crit', X.c, {n:10, sp:3.6, v:[.8,1.6,-.4], size:.2, life:.5, g:5}); }]),
    [22.28,X => { X.emit('poof', V3(1.55,.3,.2), {n:14, r:.4, v:[0,.5,0], sp:.8, size:.4, life:.8, col:'#e6e2f0', add:false, op:.7}); }]]},
  // ---- the sac again: shears, what comes of it in the dark, and a campfire first
  {dur:9, uses:X => [X.P],
  set(X){
    X.sc = [[-1.6,2.0,-4.05],[4.0,2.2,-3.9]].map(([x,y,z]) => { const g = new TH.Group(); g.position.set(x,y,z); X.blk('crawler_sac', 0, 0, 0, {g, s:1.15}); X.s.add(g); g.visible = false; return g; }); X.H3 = [.62,.58,.55].map(s => X.mob('seam-crawler', {s}));
    X.cf = new TH.Group(); X.blk('campfire', 0, 0, 0, {g:X.cf}); X.s.add(X.cf); X.cf.visible = false; X.shr = new TH.Group(); for (const s of [1,-1]){ const h = new TH.Group(); bx(h,.02,0,.12,.03,.05,.34,s > 0 ? '#d6dadd' : '#b9bfc4'); bx(h,.05,0,-.12,.09,.05,.16,'#8c5a3a'); h.scale.x = s; X.shr.add(h); } X.shr.position.set(0,-.72,.12); X.P.parts.right_arm.add(X.shr); X.shr.visible = false; X.str2 = [0,1,2].map(() => drop(X, 'string', .026));
  },
  upd(t, X){
    const P = X.P, b = t >= 4.5, W = X.sc[b ? 1 : 0].position, SN = b ? 6.2 : 1.35, cut = t > SN, H = X.H3; X.sac.visible = false; X.str(0, 9, V3(0,-30,0)); X.lampG.position.set(0,-40,0); X.eye.intensity = .1; X.sh.visible = true; X.dusk.intensity = 1.9; X.dusk.position.set(W.x+1.2, 3.2, 2.2);
    X.sc.forEach((g, i) => { g.visible = i === (b ? 1 : 0); const q = t - SN, w = q > 0 && q < .3 ? Math.sin(q*40)*.08*(1-q/.3) : 0; g.scale.setScalar((q > 0 ? .74 : 1) + w); });
    X.shr.visible = true; X.swd.visible = false; P.g.visible = true; P.hurt(!b && t > 3.5 && t < 3.85 ? 1 : 0); P.g.rotation.x = 0; P.g.position.y = 0;
    P.path(b ? [[4.5,W.x-.2,0,-1.5],[5.3,W.x-.2,0,-2.35],[9,W.x-.2,0,-2.35]] : [[0,W.x+.5,0,-1.6],[.7,W.x+.35,0,-2.45],[1.7,W.x+.35,0,-2.45],[2.7,W.x+1.9,0,.4],[3.55,W.x+2.05,0,.6],[4.5,W.x+4.0,0,2.9]], t); if (!b && t > .6 && t < 1.75 || b && t > 5.2) P.face(V3(W.x,0,W.z)); else if (!b && t > 1.75 && t < 3.7) P.face(V3(W.x,0,-2.2)); P.look(!b && t > 1.7 ? t < 3.7 ? V3(W.x+lerp(-.55,1.5,seg(t,2.1,2.66)), .3, lerp(-2.9,-.35,seg(t,2.1,2.66))) : P.g.position.clone().add(V3(2,1.4,2.3)) : W);
    const up = seg(t,SN-.6,SN-.2)*(1-seg(t,SN+.35,SN+.8)), sn = Math.sin(cl((t-SN+.12)/.3)*Math.PI); P.parts.right_arm.rotation.set(-.2-1.55*up,0,-.1*up); X.shr.rotation.set(1.57*up,0,0); X.shr.children[0].rotation.y = .3*(1-sn); X.shr.children[1].rotation.y = -.3*(1-sn);
    X.str2.forEach((f, i) => f(t, SN+.08+i*.07, V3(W.x+(b ? -.55-.4*i : .35-.45*i), 0, -2.75+.3*(i%2)))); if (!cut) X.str2.forEach(f => f(0, 9, V3(0,-30,0)));
    // every egg in it hatches, and they all go for whoever cut it
    H.forEach((A, i) => { A.onWall = false; A.still = false; A.hurt(0); const T0 = 1.5+i*.17, u = cl((t-T0)/.4), x0 = W.x-.55+i*.5, to = V3(P.g.position.x, 0, P.g.position.z); A.g.visible = !b && t > T0; if (!A.g.visible) return;
      const L = T0+.62, k = V3([0,-1.3,.75][i], 0, [0,.1,-1.15][i]); if (t < T0+.4){ A.g.position.set(x0, lerp(1.7,0,u*u), lerp(-3.8,-2.9,u)); A.g.rotation.set(.5*(1-u), A.hd = .3, 0, 'YXZ'); } else { creep(A, X, [[L-.2,x0,0,-2.9],[L,x0,0,-2.9],...(i ? [[3.0+.1*i,W.x+1.95+k.x,0,.5+k.z],[3.7,W.x+1.95+k.x,0,.5+k.z],[4.5,W.x+3.6+k.x,0,2.2+k.z]] : [[2.66,W.x+1.5,0,-.35],[3.35,W.x+1.5,0,-.35],[3.48,W.x+1.68,0,-.05],[3.95,W.x+1.68,0,-.05],[4.5,W.x+2.5,0,.9]])], t, to, 14); A.g.rotation.x = 0; }
      A.seq2([[T0,'leap',1.4],[T0+.42,'freeze'],[L,'walk',2],...(i ? [[3.0+.1*i,'freeze'],[3.7,'walk',2]] : [[2.68,'bite_windup',2],[3.35,'bite'],[3.95,'walk',2]])], t, .1); });
    // the second time there is smoke under it
    X.cf.visible = b; X.cf.position.set(W.x+.1, .5, -3.55); X.lan.position.set(W.x+.1, .9, -3.0); X.lan.intensity = b ? 1.5+.15*Math.sin(t*13)+.1*Math.sin(t*29) : 0; if (b) X.pour('smk', 16, n => X.emit('poof', V3(W.x+.1,.8,-3.5), {n, r:.18, v:[0,1.25,.05], sp:.22, size:.42, life:1.7, grow:.8, g:0, drag:.1, col:'#b9b4bd', add:false, op:.5}));
    X.pw = P.g.position.clone().add(V3(0,1.2,0)); X.wc = W; X.hh = H[0].g.position.clone().add(V3(0,.3,0)); },
  shots:[
    [0, {on:X => X.wc.clone().lerp(X.pw,.45), at:(X,t,u) => V3(1.9-u*.2,1.5,-1.2+u*.1), fov:50, follow:7, dof:.6, focus:X => X.wc}],
    [1.62, {on:X => X.pw.clone().lerp(X.hh,.45).add(V3(0,-.2,0)), at:(X,t,u) => V3(3.4+u*.4,1.3,-1.4+u*1.2), fov:58, follow:8, dof:.3, hand:1.8}],
    [4.5, {on:X => X.wc.clone().add(V3(.1,-.75,.6)), at:(X,t,u) => V3(5.6-u*.2,1.6,-.5-u*.1), fov:54, follow:7, dof:.5}]].map(placed),
  caps:[[.3,'Shears on a full sac give you String,'],[1.75,'and in the dark, every egg hatches at you.'],[4.7,'Light it first, or put a campfire under it.'],[6.7,'Then nothing comes out.'],[8.7,'']],
  cues:[[1.35,X => { X.snd('seam_crawler/drop',.8,1.2); X.bits('crawler_sac', V3(-1.6,1.9,-3.4), 14, {sp:2, up:.8}); }],...[1.5,1.67,1.84].map((k, i) => [k, X => { X.snd('seam_crawler/drop',.5,1.35+.08*i); X.emit('poof', V3(-2.1+i*.5,1.5,-3.4), {n:5, r:.2, v:[0,0,.6], sp:.8, size:.28, life:.6, col:'#e6e2f0', add:false, op:.6}); }]),[2.0,X => X.snd('seam_crawler/ambient',.8,1.5)],...[2.2,2.4,2.6,3.8,4,4.2].map((k, i) => [k, X => X.snd('seam_crawler/step',.5,1.45+.05*(i%3))]),[2.7,X => X.snd('seam_crawler/rear',.7,1.4)],[3.35,X => X.snd('seam_crawler/bite',.8,1.3)],[3.5,X => { X.H3[0].jolt(.8); X.shake(.6); X.emit('crit', X.pw, {n:8, sp:2.4, v:[.4,1,.4], size:.18, life:.4, g:5}); }],
    [6.2,X => { X.snd('seam_crawler/drop',.8,1.2); X.bits('crawler_sac', V3(4,2.1,-3.3), 14, {sp:2, up:.8}); }]]},
  // ---- it misses and lies there, and he has shears in his hand: one Cobweb, and it is let go
  {dur:11.6, uses:X => [X.C, X.P], slow:[[1.72,1.9,.4]],
  set(X){ X.webI = drop(X, 'cobweb', .034); },
  upd(t, X){
    const C = X.C, P = X.P, a = V3(-1.5,0,.5), miss = V3(3.0,0,2.3), SN = 4.35, y0 = yaw(a, miss); X.sac.visible = false; X.str(0, 9, V3(0,-30,0)); X.str2.forEach(f => f(0, 9, V3(0,-30,0))); X.cf.visible = false; X.eye.intensity = .1; X.sh.visible = true; X.dusk.intensity = 1.9; X.dusk.position.set(1.4, 3.2, 3); X.lampG.position.set(4.4,.0,.4); X.lan.position.set(4.4,.6,.7); X.lan.intensity = .9 + .05*Math.sin(t*7);
    X.shr.visible = true; X.swd.visible = false; P.g.visible = true; P.hurt(0); P.g.rotation.x = 0; P.g.position.y = 0; C.g.visible = true; C.hurt(0); C.onWall = false;
    if (t < 1.65){ C.at(a, C.hd = y0 - .1*Math.sin(t*1.3)); C.g.rotation.x = 0; C.still = true; }
    else if (t < 2.12){ const u = cl((t-1.65)/.45); C.at(arc(a, miss, u, 1.25), C.hd = y0); C.g.rotation.order = 'YXZ'; C.g.rotation.x = -Math.cos(u*Math.PI)*.5; }
    else if (t < 6.3){ const k = seg(t,2.1,2.4)*.3, q = t > SN && t < SN+.35 ? Math.sin((t-SN)*42)*.03*(1-(t-SN)/.35) : 0; C.g.rotation.x = 0; C.at(miss.clone().add(V3(k*.9+q,0,k*.35)), y0 + k*1.2); C.hd = C.g.rotation.y; C.still = true; }
    else { creep(C, X, [[6.3,3.27,0,2.4],[6.7,3.27,0,2.4],[7.3,.4,0,4.4],[7.9,-2.6,0,3.9],[8.4,-4.6,0,1.9],[9.4,-4.6,0,1.9],[9.7,-3.9,0,2],[12,-3.9,0,2]], t, flat(P.g.position), 16); C.still = t > 8.4; }
    C.seq2([[0,'pounce_windup',.6],[1.65,'leap',1.7],[2.08,'sprawl',.3],[5.95,'perk'],[6.65,'walk',1.6],[8.4,'freeze'],[9.35,'walk'],[9.72,'idle_taste']], t, .12);
    P.path([[0,2.1,0,1.4],[1.5,2.1,0,1.4],[1.85,1.35,0,-.25],[2.9,1.35,0,-.25],[3.75,2.3,0,1.0],[6.3,2.3,0,1.0],[6.8,2.6,0,.4],[12,2.6,0,.4]], t); const f = t < 6.6 ? C.g.position : V3(-4,0,2); P.g.rotation.y = turn(P, X, yaw(P.g.position, f), 11); gaze(P, X, low(C, .3), 12);
    // he stoops to it, and snips
    const st = seg(t,3.6,3.95)*(1-seg(t,5.0,5.5)), up = seg(t,SN-.6,SN-.2)*(1-seg(t,SN+.35,SN+.8)), sn = Math.sin(cl((t-SN+.12)/.3)*Math.PI); P.g.rotation.order = 'YXZ'; P.g.rotation.x = .2*st; P.parts.left_leg.rotation.x -= .2*st; P.parts.right_leg.rotation.x -= .2*st; P.parts.right_arm.rotation.set(-.2-.75*up,0,-.1*up); X.shr.rotation.set(1.57*up,0,0); X.shr.children[0].rotation.y = .3*(1-sn); X.shr.children[1].rotation.y = -.3*(1-sn);
    X.webI(t < 6.25 ? t : 0, SN+.08, V3(3.05,.5,2.05)); X.a = C.g.position.clone().add(V3(0,.35,0)); X.pw = P.g.position.clone().add(V3(0,1.1,0)); },
  shots:[
    [0, {on:X => X.a.clone().lerp(X.pw,.55), a:[0,0,3], at:(X,t,u) => V3(-3.6+.2*u, .75, 3.1-.1*u), fov:54, follow:8, dof:.6, focus:X => X.a}],
    [1.6, {on:X => X.a.clone().lerp(X.pw,.45), a:[0,0,3], at:(X,t,u) => V3(2.2+.3*u, 1.1, 5.4-.2*u), fov:58, fov2:52, follow:10, dof:.4, hand:1.6}],
    [3.4, {on:X => X.a.clone().lerp(X.pw,.42).add(V3(0,.05,0)), a:[0,0,3], at:(X,t,u) => V3(4.9-.3*u, .95, 3.7-.2*u), fov:52, fov2:44, follow:8, dof:.7, focus:X => X.a}],
    [6.4, {on:X => X.a.clone().lerp(X.pw,.35), a:[0,0,3], at:(X,t,u) => V3(3.9+.2*u, 1.45, 3.9), fov:58, fov2:52, follow:7, dof:.4, focus:X => X.a}],
    [9.0, {on:X => X.a.clone().add(V3(0,.05,0)), a:[0,0,3], at:(X,t,u) => V3(-1.9-.2*u, .6, 3.4-.1*u), fov:46, fov2:42, follow:7, dof:.8}]],
  caps:[[.4,'Let it leap, and miss.'],[2.4,'Sprawled, it is open to a pair of Shears.'],[4.6,'One Cobweb, and no harm done.'],[8.9,'In five minutes it has spun more.'],[11.2,'']],
  cues:[[.2,X => X.snd('seam_crawler/rear',.8,1.1)],[1.65,X => X.snd('seam_crawler/ambient',.8,1.3)],[2.1,X => { X.snd('seam_crawler/drop',1,.9); X.shake(.5); X.emit('poof', V3(3,.1,2.3), {n:14, r:.5, flat:true, v:[0,.3,0], sp:1.8, size:.35, life:.6, col:'#b9b4bd', add:false, op:.5}); }],[4.35,X => { X.snd('seam_crawler/drop',.8,1.5); X.shake(.12); X.emit('poof', V3(3,.5,1.9), {n:9, r:.25, v:[0,.5,0], sp:.9, size:.22, life:.6, col:'#eceaf4', add:false, op:.7}); }],[6.25,X => X.emit('poof', V3(2.7,.7,1.3), {n:5, r:.2, v:[0,.3,0], sp:.5, size:.18, life:.4, col:'#eceaf4', add:false, op:.6})],...[6.8,7.0,7.2,7.4,7.6,7.8,8.0,8.2].map((k, i) => [k, X => X.snd('seam_crawler/step',.7,1+.05*(i%3))]),[9.8,X => X.snd('seam_crawler/ambient',.8,1.1)]]}]});

// ---------- Chime Crawler: the pack circles, one rings its crystals and bursts; a good hit breaks the note ----------
trailer('chime-crawler', {title:'Chime Crawler', dur:28, biome:'crystal_hollow', cave:true, haze:'#33205a', hazeK:.55, top:'#0c0518', fog:[9,32], amb:.5, ambCol:'#c2b0ff', skyCol:'#a78fe8', bounce:'#4a3a5c', key:.42, keyCol:'#e6d6ff', keyAt:[3,15,4], rim:.75, rimCol:'#d08cff', fill:.24, moteN:70, moteCol:'#e2b4ff', bloom:1.1, lift:'#0d0724', tint:'#fff0fa',
  slow:[[13.0,13.16,.35],[18.42,18.54,.3]],
  set(X){
    // a hollow lined with crystal, open at the top
    const zb = (x,y) => { const e = Math.max(0, Math.abs(x+2) - 5); return -5 + e*.5 + (e > 0 ? (SET.vein(x, y, 51, 3)-.5)*2.6 : 0) + (y < 2 && e > 0 ? 1 : 0); }, zf = (x,y) => 9.5 - Math.max(0, Math.abs(x)-7)*.5 + (SET.vein(x, y, 57, 3)-.5)*2;
    const roof = (x,z) => 9 + Math.round((SET.vein(x, z, 61, 3)-.5)*2.4), hole = (x,z) => Math.hypot(x-1.2, z-2.4) < 4, lump = (x,z) => Math.hypot(x, z-1) > 7 && SET.vein(x, z, 63, 2.4) > .72 ? 1 : 0;
    carve(X, [-15,15,-1,14,-9,12], (x,y,z) => y <= lump(x,z) || z <= zb(x,y) || z >= zf(x,y) || Math.abs(x) > 12 || (y >= roof(x,z) && !hole(x,z)), (x,y,z) => { const n = SET.vein(x+z*2, y*1.3+z, 9, 3); if (y <= 1 && z > zb(x,y)) return Math.hypot(x+4.4, z+2) < 1.9 ? 'amethyst_block' : n < .07 ? 'calcite' : 'end_stone'; return n < .2 ? 'amethyst_block' : n < .28 ? 'calcite' : n < .36 ? 'smooth_basalt' : 'end_stone'; });
    // fingers of amethyst, standing and hanging, thick at the foot
    const finger = (x, y, z, n, up) => { SET.spike(X, x, y, z, n, 'amethyst_block', up); SET.spike(X, x+1, y, z, n-1 >> 1, 'amethyst_block', up); SET.spike(X, x, y, z+1, n >> 2, 'calcite', up); X.put(x, y+(up ? n : -n), z, up ? 'amethyst_cluster' : null); };
    [[-8,1,2,4],[8,1,-1,5],[-7,1,-3,2],[7,1,6,3],[-6,1,7,3]].forEach(([x,y,z,n]) => finger(x,y,z,n,true)); [[-6,9,-3,4],[6,9,-3,3],[9,9,3,4],[-9,9,4,4]].forEach(([x,y,z,n]) => finger(x,y,z,n,false));
    [[-6,-1],[-3,-4],[4,-3],[5,-4],[-9,0],[9,2],[7,3],[-8,5],[3,8],[-4,8],[2,-4]].forEach(([x,z], i) => { let y = 1; while (X.has(x,y,z)) y++; if (y < 5) X.put(x, y, z, i%3 === 1 ? 'large_amethyst_bud' : 'amethyst_cluster'); });
    X.put(-2,6,-4,'chime_nest'); X.put(-1,6,-4,'amethyst_block'); X.put(-3,6,-4,'amethyst_block'); X.put(-2,5,-4,'amethyst_block'); // on a bracket in the back wall
    X.bud = ['small_amethyst_bud','medium_amethyst_bud','large_amethyst_bud','amethyst_cluster'].map(b => { const m = X.blk(b, -3.3, .5, -1.5, {ry:.4}); return m; });
    X.B = X.mob('chime-crawler', {s:1.1}); X.D = [1,.94,1.02].map(s => X.mob('chime-crawler', {s})); X.P = X.player(); X.P.hold('sword', .05);
    X.glow = X.lamp(V3(), '#c98aff', .4, 7);
    X.lamp(V3(-7,2.6,-1), '#b06cff', .7, 9); X.lamp(V3(7,3,1), '#8f7dff', .6, 9); X.lamp(V3(-2.4,4.2,-1.6), '#c09aff', .7, 7);
    X.shaft(V3(2.6,11,4.4), V3(.4,-.4,.6), 3.6, '#d9c4ff', .1);
    // the pack goes round in darts and stops, each on its own beat
    X.BEAT = .84; X.go = (i, a, b) => { const o = []; for (let n=Math.floor(a/X.BEAT)-1; n*X.BEAT+i*.27<b; n++){ const q = n*X.BEAT+i*.27; o.push([q,'walk',1.15],[q+.6,'freeze']); } return o.filter(k => k[0] >= a && k[0] < b); };
    X.ang = (i, t) => { const q = (t-i*.27)/X.BEAT, n = Math.floor(q); return (n + ss((q-n)/.72))*.62; };
  },
  upd(t, X){
    const B = X.B, P = X.P, C0 = V3(.3,0,1.1), R0 = V3(-.3,0,-.3);
    // ---- the player: comes in, is ringed, bitten, runs from the first burst, breaks the second
    const PK = [[0,10,0,3.6],[3.3,10,0,3.6],[6.6,.3,0,1.1],[9.3,.3,0,1.1],[9.45,.5,0,1.3],[10.15,.5,0,1.3],[10.35,.2,0,1.5],[12.2,.2,0,1.5],[13.0,5.0,0,3.4],[15.6,4.6,0,3.1],[17.7,4.2,0,2.7],[18.48,.75,0,.55],[19.4,.75,0,.55],[20.2,1.0,0,.9],[23.2,1.0,0,.9],[25.1,-2.3,0,-.7],[28,-2.3,0,-.7]];
    P.path(PK, t); const v = kf(PK,t+.05).sub(kf(PK,t-.05)), run = Math.hypot(v.x,v.z)/.1;
    // ---- the three that circle
    const home = [[-6.0,0,.6],[-2.6,0,-3.4],[2.6,0,-2.6]], away = [[-9.5,0,2.6],[-3.6,0,-4.0],[9.6,0,.2]], pp = kf(PK, t);
    X.D.forEach((D, i) => {
      const a = 1.95 + i*2.09 + X.ang(i, Math.min(t, 18.45+i*.1)) - X.ang(i, 5), r = 3.5 + seg(t,11.4,12.3)*1.0 + (i === 1 ? .4 : 0) - seg(t,15,16)*.2, c = flat(C0).lerp(V3(3.6,0,2.0), seg(t,14,15.6)), ring = V3(c.x + Math.cos(a)*r, 0, c.z + Math.sin(a)*r*.86);
      let p = V3(...home[i]).lerp(ring, seg(t, 4.9+i*.22, 6.3+i*.22));
      const bt = [8.75,9.75,99][i], bk = seg(t,bt,bt+.2) - seg(t,bt+.55,bt+1.0); if (bk > 0) p = p.clone().lerp(pp.clone().add(ring.clone().sub(pp).setLength(1.05)), bk);
      const ft = 19.9 + i*.42, fl = seg(t, ft, ft+1.5); if (fl > 0) p = p.clone().lerp(V3(...away[i]), fl);
      const o = D.pv || p, sp = X.dt ? o.distanceTo(p)/X.dt : 0, d = p.clone().sub(o); D.pv = p.clone();
      const see = t > 3.6 && t < 5 ? V3(9,0,3.4) : t < 3.6 ? V3(...[[-9,0,4],[0,0,2],[5,0,-6]][i]) : P.g.position; D.at(p, turn(D, X, sp > .9 && !(bk > 0) ? Math.atan2(d.x, d.z) : yaw(p, see), 12));
      const S = [[0,['idle_groom','idle_taste','idle_twitch'][i]],[3.7+i*.12,'freeze'],[4.9+i*.22,'walk',1.1],...X.go(i, 6.2+i*.22, 18.45)].filter(k => !(k[0] > bt-.5 && k[0] < bt+1.05)).concat(i < 2 ? [[bt-.45,'bite_windup'],[bt+.07,'bite'],[bt+.62,'walk',1.3]] : []).sort((x,y) => x[0]-y[0]); S.push([18.55,'freeze'],[ft,'walk',1.5],[ft+1.5,'freeze']);
      D.seq2(S, t, .09); D.still = t > 18.5 && t < ft || t > 3.7 && t < 4.9; D.hurt(i === 0 && t > 9.02 && t < 9.3 ? .4 : 0);
      if (i === 1 && t > 21.8){ const q = (t-21.8); D.onWall = true; const y = lerp(.4,3.6,seg(t,21.8,23.2)); D.g.position.set(-4.4, y, -4.47); D.orient(V3(0,0,1), t < 24.6 ? V3(-.15,1,0) : V3(.6,-1,0)); D.seq2([[21.8,'climb',1.4],[23.2,'freeze'],[25,'idle_taste']], t, .1); } else D.onWall = false;
    });
    // ---- the one that rings
    const K = [[0,-4.3,0,-2.1],[4.6,-4.3,0,-2.1],[5.6,-2.4,0,-1.7],[7.4,-2.4,0,-1.7],[7.7,-1.8,0,-1.9],[10.7,-1.8,0,-1.9],[11.15,-.3,0,-.3],[18.44,-.3,0,-.3],[18.75,-1.7,0,-1.3],[20.9,-1.7,0,-1.3],[21.6,-2,0,-3.75]];
    B.onWall = t > 21.7; B.hurt(t > 18.42 && t < 18.85 ? 1 : 0);
    const BS = [[0,'idle_taste'],[2.4,'idle_twitch'],[3.62,'freeze'],[4.55,'walk',1.1],[5.65,'freeze'],[7.36,'walk'],[7.72,'idle_groom'],[10.66,'walk',1.2],[11.2,'freeze'],[11.42,'hum'],[12.92,'burst'],[13.55,'idle_twitch'],[15.4,'freeze'],[16.95,'hum'],[18.42,'hurt'],[18.88,'idle_twitch',1.6],[20.85,'walk',1.4],[21.65,'climb',1.2],[23.35,'freeze'],[24.4,'idle_taste'],[26.4,'idle_twitch']];
    if (t < 21.7) { creep(B, X, K, t, t < 3.6 ? V3(-3.0,0,-.6) : t < 5 ? V3(9,0,3.4) : P.g.position, 14); if (t > 18.42 && t < 20.8) B.g.rotation.y = B.hd = yaw(R0, V3(.75,0,.55)) + Math.sin((t-18.42)*9)*.35*Math.exp(-(t-18.42)*1.6); }
    else { const y = lerp(.4, 3.5, seg(t,21.7,23.3)); B.g.position.set(-2, y, -4.47); B.orient(V3(0,0,1), t < 24.6 ? V3(Math.sin(t*1.1)*.12, 1, 0) : V3(.35+Math.sin(t*1.1)*.1, -1, 0)); }
    B.seq2(BS, t, .1); B.still = t > 3.6 && t < 4.6 || t > 11.4 && t < 13.5;
    // ---- his eyes, feet and sword
    if (run < 1.2){ const f = t < 8.7 ? V3(C0.x + Math.cos(t*.9)*3, 0, C0.z + Math.sin(t*.9)*3) : t < 9.75 ? X.D[0].g.position : t < 10.7 ? X.D[1].g.position : t < 23.3 ? B.g.position : V3(-3.3,0,-1.5); P.g.rotation.y = turn(P, X, yaw(P.g.position, f), 9); } else P.hd = P.g.rotation.y;
    const w = Math.abs(wrap(P.g.rotation.y - (P.ly ?? P.g.rotation.y)))/Math.max(X.dt,.01); P.ly = P.g.rotation.y; if (run < 1.2 && w > .5){ const s = Math.sin(t*11)*Math.min(.45, w*.14); P.parts.right_leg.rotation.x += s; P.parts.left_leg.rotation.x -= s; }
    gaze(P, X, t < 4.6 ? V3(0,1.6,0) : t < 7 ? low(X.D[2]) : t < 8.6 ? low(X.D[(t*1.4|0)%3]) : t < 9.75 ? low(X.D[0]) : t < 10.8 ? low(X.D[1]) : t < 11.8 ? low(B) : t < 12.2 ? flat(P.g.position,0).add(V3(-.6,0,-.9)) : t < 13 ? V3(9,1.2,4) : t < 23.4 ? low(B,.5) : t < 26.1 ? V3(-3.3,.7,-1.5) : V3(-2,4.4,-4.2), t > 23 ? 5 : 10);
    P.parts.right_arm.rotation.x = -.35 - seg(t,8.2,8.7)*.35*(1-seg(t,10.6,11)) - seg(t,17.9,18.3)*1.7*(1-seg(t,18.36,18.5)); P.swing(t, 8.92, 1.1); P.swing(t, 10.35, 1); P.swing(t, 18.34, 1.3);
    if (t > 18.12 && t < 18.5) P.g.position.y += Math.sin((t-18.12)/.38*Math.PI)*.7;
    P.g.rotation.order = 'YXZ'; const thr = seg(t,12.98,13.1)*(1-seg(t,13.5,14.1)); P.g.rotation.x = .55*thr + .16*seg(t,12.3,12.5)*(1-seg(t,12.9,13)) + .2*seg(t,18.1,18.4)*(1-seg(t,18.6,18.9)); if (thr > 0){ P.parts.right_leg.rotation.x = -.7*thr; P.parts.left_leg.rotation.x = .3*thr; P.parts.left_arm.rotation.x = -1.4*thr; }
    P.hurt(t > 8.97 && t < 9.3 || t > 9.97 && t < 10.3 ? 1 : 0);
    // ---- the bud that grows a stage at a time
    const st = t < 1.1 ? 0 : t < 2.0 ? 1 : t < 2.9 ? 2 : 3, gt = [0,1.1,2.0,2.9][st]; X.bud.forEach((m, i) => { m.visible = i === st; m.scale.setScalar(1 + .28*Math.exp(-(t-gt)*7)*Math.cos((t-gt)*18)*(st ? 1 : 0)); m.position.y = .5*m.scale.y; });
    // ---- the note made visible: sparks drawn into the crystals, motes shaken up off the floor, then the wave
    const h1 = cl((t-11.42)/1.5)*(t < 12.92 ? 1 : 0), h2 = cl((t-16.95)/1.5)*(t < 18.42 ? 1 : 0), k = Math.max(h1, h2), bp = B.g.position;
    B.g.updateMatrixWorld(true); X.eyes = B.g.localToWorld(V3(0,.38,.66)); X.cr = B.g.localToWorld(V3(0,1.0,-.5)); X.glow.position.copy(X.cr); if (t < 3.6) X.glow.position.set(-3.3,1.1,-1.1); X.glow.intensity = t < 3.6 ? .35 + .8*Math.exp(-(t-gt)*4)*(st ? 1 : 0) : .2 + k*1.1*(.8 + .2*Math.sin(t*(30+k*40)));
    if (k > .02) X.pour('gather', 34, n => X.emit('end_rod', X.cr, {n, r:1.3, shell:true, v:[0,0,0], sp:-1.9, size:.13, life:.6, col:'#e2b0ff'}));
    if (k > .02) X.pour('mo', 40, n => { for (let j=0;j<n;j++){ const a = Math.random()*6.283, r = .5+Math.random()*(.8+k*1.6); X.emit('end_rod', V3(bp.x+Math.cos(a)*r, .15, bp.z+Math.sin(a)*r), {n:1, r:0, v:[-Math.cos(a)*r*.9,1.3,-Math.sin(a)*r*.9], sp:.1, size:.12, life:.7, col:'#e2b0ff'}); } });
    const wv = (t-12.92)/.45;
    if (wv > 0 && wv < 1) X.pour('wave', 420, n => { for (let j=0;j<n;j++){ const a = Math.random()*6.283, r = .5+wv*3.4; X.emit('end_rod', V3(bp.x+Math.cos(a)*r, .15+Math.random()*.7, bp.z+Math.sin(a)*r), {n:1, r:.1, v:[Math.cos(a)*3,.9,Math.sin(a)*3], sp:.5, size:.17, life:.5, g:2, col:j%3 ? '#d9a0ff' : '#ffffff'}); } });
    X.pc = P.g.position.clone().add(V3(0,1.1,0)); X.b = low(B,.5);
  },
  shots:[
    [0, {on:X => V3(-3.8,.55,-1.75), at:(X,t,u) => V3(-4.3+u*.25,.4+u*.1,1.2-u*.5), fov:44, fov2:40, focus:(X,t) => t < 3 ? V3(-3.4,.5,-1.5) : X.eyes, dof:.8}],
    [3.55, {on:X => X.pc.clone().lerp(V3(-3.5,.8,-1.2), .42), at:(X,t,u) => V3(-7.0+u*.5,1.3-u*.2,-1.2), fov:50, focus:(X,t) => X.eyes.clone().lerp(X.pc, seg(t,4,4.6)), dof:.9}],
    [5.7, {on:X => X.pc.clone().add(V3(0,-.35,0)), at:(X,t,u) => V3(4.7-u*1.0,.5+u*.1,3.9+u*1.1), fov:50, follow:4, focus:X => X.pc, dof:.6}],
    [8.45, {on:X => X.D[0].g.position.clone().add(V3(0,.45,0)).lerp(X.pc,.55), at:(X,t) => { const q = X.D[0].g.position, p = X.pc, d = flat(q.clone().sub(p)).normalize(); return V3(p.x - d.x*1.2 + d.z*2.2, .75, p.z - d.z*1.2 - d.x*2.2); }, fov:54, dof:.6}],
    [9.62, {on:X => X.pc.clone().add(V3(0,-.4,0)), a:[24,16,4.4], b:[8,14,4], fov:50, dof:.6}],
    [11.1, {on:X => X.cr.clone().add(V3(0,-.28,.2)), at:(X,t,u) => V3(-1.75+u*.15,.4,1.55-u*.1), fov:50, fov2:45, focus:X => X.eyes, dof:.8, roll2:-4}],
    [12.12, {on:X => V3(1.3,.55,.7).lerp(X.pc,.45), at:(X,t,u) => V3(4.0+u*.5,1.75-u*.3,6.0), fov:56, dof:.3, follow:9}],
    [13.9, {on:X => X.pc.clone().add(V3(0,.1,0)), at:(X,t,u) => V3(2.3-u*.2,.8,4.2-u*.3), fov:46, focus:X => X.pc, dof:.9}],
    [15.55, {on:X => V3(2.4,.7,1.5), a:[14,30,7.6], b:[-6,22,6.6], fov:50, dof:.4}],
    [16.95, {on:X => X.eyes.clone().add(V3(-.1,.28,0)), at:(X,t,u) => V3(1.35-u*.2,.35,.95-u*.1), fov:52, fov2:46, focus:X => X.eyes, dof:.8, roll:4}],
    [17.72, {on:X => X.pc.clone().lerp(X.b,.5), at:() => V3(-1.1,.6,2.9), fov:62, dof:.4, follow:8}],
    [18.85, {on:X => X.b.clone().add(V3(.4,.1,.3)), a:[20,8,3.3], b:[38,12,3], fov:46, dof:.8}],
    [20.0, {on:X => V3(-.6,1.0,-.6), at:(X,t,u) => V3(4.3,1.5+u*.4,4.9), fov:56, dof:.4}],
    [21.9, {on:X => X.b, a:[36,-16,4.8], b:[20,-22,4], fov:48, follow:7, dof:.6}],
    [23.35, {on:X => X.pc.clone().add(V3(-.4,-.2,-.4)), at:(X,t,u) => V3(-5.1+u*.2,.6+u*.15,-.85), fov:48, focus:(X,t) => V3(-3.3,.6,-1.5).lerp(X.pc, seg(t,24.2,24.9)), dof:.8, follow:5}],
    [26.0, {on:X => V3(-2.1,3.15,-4), at:(X,t,u) => V3(-1.3-u*.2,1.3+u*.3,-.2-u*.3), fov:52, fov2:38, focus:X => V3(-2,3,-4.2), dof:.6}]].map(placed),
  caps:[[.9,'They tend the amethyst, and it grows.'],[3.9,''],[5.2,'But they hunt as a pack.'],[8.6,'Two bite. The rest circle.'],[11.2,'One starts to ring its crystals.'],[12.3,'Be well away when the note breaks.'],[15.4,''],[16.9,'Or hit it hard enough'],[18.45,'and the note dies.'],[20.6,''],[22.6,'They nest in the Crystal Hollows.'],[27.4,'']],
  cues:[[.5,X => X.snd('chime_crawler/ambient',.8)],...[1.1,2.0,2.9].map((a, i) => [a, X => { X.snd('chime_crawler/chime',.55,.9+i*.14); X.emit('end_rod', V3(-3.3,.7,-1.5), {n:10+i*4, r:.25, v:[0,.5,0], sp:.7, size:.12, life:.9, col:'#e8c4ff'}); }]),
    [3.65,X => { X.snd('chime_crawler/step',.7); X.C0 = 0; }],[4.55,X => X.snd('chime_crawler/ambient',.9)],[5.2,X => X.snd('chime_crawler/step',.8)],[6.2,X => X.snd('chime_crawler/chime',.6)],[6.9,X => X.snd('chime_crawler/step',.8)],[7.75,X => X.snd('chime_crawler/step',.8)],[8.7,X => X.snd('chime_crawler/step')],
    ...[8.32,9.32].map(a => [a, X => X.snd('chime_crawler/rear',.8)]),...[8.97,9.97].map((a, i) => [a, X => { X.snd('chime_crawler/bite'); X.shake(.6); X.D[i].jolt(.8); X.emit('crit', X.pc.clone().add(V3(0,-.5,0)), {n:7, sp:2.8, v:[0,1.2,0], size:.18, life:.4, g:5}); }]),[9.75,X => X.snd('chime_crawler/step')],
    [11.42,X => X.snd('chime_crawler/hum')],[16.95,X => X.snd('chime_crawler/hum')],
    ...[11.5,11.7,11.9,12.1,12.3,12.5,12.7,17,17.2,17.4,17.6,17.8,18,18.2].map(a => [a, X => X.emit('note', X.cr.clone().add(V3(0,.3,0)), {n:2, r:.4, v:[0,1.1,0], sp:.5, life:.8, size:.22, col:'#d59bff'})]),
    [12.92,X => { X.snd('chime_crawler/burst'); X.shake(1.8); X.C0 = 1; X.B.jolt(1.5); X.D.forEach(D => D.jolt(.8)); X.flash(X.cr.clone().add(V3(0,.5,0)),'#e6b8ff',1.6,.6); X.emit('end_rod', X.b.clone().add(V3(0,.8,0)), {n:64, r:.35, sp:8.5, v:[0,1.8,0], drag:1.6, life:.8, size:.3, col:'#f0d8ff'}); X.bits('amethyst_block', X.cr, 18, {sp:7, up:4}); X.emit('poof', X.b.clone().setY(.15), {...PUFF, n:22, sp:6, r:.5, size:.5, col:'#cdb8e8'}); }],
    [16.2,X => X.snd('chime_crawler/step',.8)],
    [18.42,X => { X.snd('chime_crawler/break'); X.shake(1.2); X.flash(X.cr.clone().add(V3(0,.6,.6)),'#e6c8ff',1.2,.3); X.emit('crit', X.cr, {n:12, sp:4.4, v:[0,1.6,0], size:.2, life:.55, g:5}); X.bits('amethyst_block', X.cr, 16, {sp:5, up:3.4}); }],
    [19.9,X => X.snd('chime_crawler/step',.9)],[20.3,X => X.snd('chime_crawler/step',.8)],[20.85,X => X.snd('chime_crawler/step')],[21.8,X => X.snd('chime_crawler/step',.7)],[24.4,X => X.snd('chime_crawler/ambient',.7)],[26,X => X.snd('chime_crawler/chime',.4,.8)]],
  still:11.95, more:[{ uses:X => [X.B, ...X.D, X.P],
  // ---- the second part: a fed nest, the hush, a fight one on one, and the pack at rest
  dur:26,
  set(X){
    X.nest = new TH.Group(); X.nest.position.set(-.6,1.55,-4.1); X.blk('chime_nest', 0, 0, 0, {g:X.nest}); X.s.add(X.nest); X.nest.visible = false; X.ngl = X.lamp(V3(-.6,1.6,-3.0), '#c98aff', 0, 6); X.day = X.lamp(V3(1,3.4,3), '#d8c8ff', 0, 13);
    X.ama = X.blk('amethyst_block', 1.2, .5, 1.9); X.ama.visible = false; X.sh = drop(X, 'amethyst'); X.st = drop(X, 'string');
    X.gift = window.WK.itemModel('amethyst', .03); X.gift.position.set(0,-.64,.16); X.gift.rotation.set(Math.PI/2,Math.PI/2,0); X.P.parts.left_arm.add(X.gift); X.gift.visible = false;
  },
  upd(t, X){
    const B = X.B, P = X.P, [D, E, F] = X.D, hit = 10.55, thaw = 13.6, still = t > hit && t < thaw; X.bud.forEach((m, i) => { m.visible = i === 3; m.scale.setScalar(1); m.position.y = .5; }); X.glow.intensity = .2; X.day.intensity = 1.0;
    X.nest.visible = X.ama.visible = true;
    // ---- two shards into the nest; it hums, and a grown one climbs out
    const fed = [2.0,2.7].filter(q => t > q).length, k = seg(t,2.0,2.4)*.5 + seg(t,2.7,3.1)*.5, big = seg(t,3.6,4.7)*(t < 4.75 ? 1 : 0), w = Math.sin(t*21)*.06*big; X.nest.scale.set(1+w,1-w*.7,1+w); X.ngl.intensity = .3 + k*.7 + big*.9 - seg(t,4.75,5.4)*1.1; X.gift.visible = t < 2.7;
    B.g.visible = t > 4.75 && t < 22.6;
    // ---- the player: feeds the nest, is found by the pack, rings the block, walks out between them, fights the one that follows
    const PK = [[0,2.8,0,1.4],[1.5,-.35,0,-2.75],[3.1,-.35,0,-2.75],[3.7,.35,0,-1.8],[6.2,.35,0,-1.8],[7.0,.9,0,.9],[11.2,.9,0,.9],[13.3,4.7,0,3.6],[15.0,4.7,0,3.6],[15.5,5.2,0,4.2],[15.95,5.2,0,4.2],[16.3,4.6,0,3.4],[17.7,4.6,0,3.4],[18.5,3.0,0,5.2],[22,3.0,0,5.2]];
    P.path(PK, t); const v = kf(PK,t+.05).sub(kf(PK,t-.05)), run = Math.hypot(v.x,v.z)/.1, pp = P.g.position.clone(); P.g.visible = t < 18.9;
    const FK = [[13.6,1.6,0,.4],[13.9,1.6,0,.4],[14.5,3.5,0,2.4],[15.2,3.5,0,2.4],[15.38,4.0,0,3.0],[26,4.0,0,3.0]];
    if (run < 1.2){ P.g.rotation.y = turn(P, X, yaw(pp, t < 3.4 ? V3(-.6,0,-4.1) : t < 6.4 ? low(B) : t < 9.9 ? [D,E,F][(t*1.1|0)%3].g.position : t < 11.4 ? V3(1.2,0,1.9) : E.g.position), 10); } else P.hd = P.g.rotation.y;
    if (t > 11.2 && t < 13.3) P.g.rotation.y += Math.sin(t*3)*.25; // he looks from one to the next as he backs out
    gaze(P, X, t < 3.6 ? V3(-.6,1.6,-4.1) : t < 6.4 ? low(B) : t < 9.9 ? low([D,E,F][(t*1.1|0)%3]) : t < 10.8 ? V3(1.2,.5,1.9) : t < 13.3 ? low([D,F][(t*1.2|0)%2]) : low(E), 9);
    P.parts.left_arm.rotation.x = -(t > 1.4 && t < 3 ? .5 + 1.0*Math.max(Math.sin(cl((t-1.7)/.55)*Math.PI), Math.sin(cl((t-2.4)/.55)*Math.PI)) : .1); P.parts.right_arm.rotation.x = -.35;
    const re = seg(t,10.0,10.45)*(1-seg(t,10.6,11.0)); if (re > 0){ P.g.position.y -= .3*re; P.g.rotation.x = .35*re; P.parts.right_leg.rotation.x = .9*re; P.parts.left_leg.rotation.x = -.7*re; } else P.g.rotation.x = 0; P.swing(t, 10.42, 1); P.swing(t, 16.2, 1.15); P.swing(t, 17.1, 1.1);
    // ---- the grown one from the nest
    if (t < 6.2){ const y = lerp(1.5,.35,seg(t,4.75,5.6)); B.onWall = true; B.g.position.set(-.6 + seg(t,5.0,5.6)*.1, y, -4.47); B.orient(V3(0,0,1), V3(.12,-1,0)); }
    else { B.onWall = false; B.g.rotation.order = 'YXZ'; creep(B, X, [[6.2,-.5,0,-3.2],[6.9,-1.4,0,-2.0],[9.4,-1.4,0,-2.0],[9.8,-.9,0,-1.4],[13.6,-.9,0,-1.4],[14.6,-2.6,0,-2.6],[23,-2.6,0,-2.6]], t, t < 13.6 ? pp : V3(0,0,3)); }
    B.seq2([[4.7,'climb',1.3],[5.65,'freeze'],[6.2,'walk',1.2],[6.95,'idle_twitch'],[9.4,'walk',1.1],[9.8,'freeze'],[13.6,'walk',1.2],[14.7,'idle_groom'],[19.0,'doze_in'],[20.9,'doze']], t, .12);
    // ---- the pack: closes in, one leaps, all freeze in the middle of it
    const KD = [[6.2,-5.6,0,2.4],[7.4,-2.0,0,2.7],[8.0,-2.0,0,2.7],[8.5,-1.3,0,2.0],[9.4,-1.3,0,2.0],[9.7,-.6,0,1.6],[13.6,-.6,0,1.6],[15,-5.2,0,3.4],[26,-5.2,0,3.4]], KF = [[6.2,1.6,0,6.6],[7.6,.8,0,4.1],[8.2,.8,0,4.1],[8.7,1.6,0,3.7],[9.6,1.6,0,3.7],[9.9,2.2,0,3.1],[13.6,2.2,0,3.1],[15.0,-1.4,0,5.0],[26,-1.4,0,5.0]];
    D.g.visible = F.g.visible = t > 6 && t < 18.4; creep(D, X, KD, t, pp, 11); D.seq2([[6,'walk',1.2],[7.42,'freeze'],[7.98,'walk',1.2],[8.52,'freeze'],[9.38,'walk',1.2],[9.72,'freeze'],[13.55,'idle_twitch',1.6],[13.9,'walk',1.4],[15,'freeze']], t, .1);
    creep(F, X, KF, t, pp, 11); F.seq2([[6,'walk',1.2],[7.62,'freeze'],[8.18,'walk',1.2],[8.72,'stalk'],[9.58,'walk',1.2],[9.92,'freeze'],[13.55,'idle_twitch',1.6],[13.95,'walk',1.4],[15,'freeze']], t, .1);
    E.g.visible = t > 6 && t < 19.2; E.g.rotation.order = 'YXZ'; E.g.rotation.x = 0; const lp = cl((t-9.95)/.45), a0 = V3(4.6,0,.2), a1 = V3(2.1,0,.6);
    if (t < 9.95) creep(E, X, [[6.2,7.6,0,-1.6],[7.8,5.2,0,.4],[8.6,5.2,0,.4],[9.1,4.6,0,.2]], t, pp, 11); else if (t < 13.6){ E.at(arc(a0, a1, lp, .8), E.hd = yaw(a0, a1) - .2); if (lp < 1) E.g.rotation.x = -Math.cos(lp*Math.PI)*.4; } else creep(E, X, FK, t, pp, 11);
    E.seq2([[6,'walk',1.2],[7.82,'freeze'],[8.58,'walk',1.2],[9.12,'freeze'],[9.95,'leap',1.6],[10.45,'freeze'],[13.55,'idle_twitch',1.6],[13.88,'walk',1.4],[14.52,'bite_windup',2],[15.22,'bite_miss'],[16.33,'hurt'],[16.75,'freeze'],[17.23,'hurt'],[17.45,'death']], t, .1);
    [B, D, E, F].forEach(A => A.still = still || A.cur === 'freeze'); E.hurt(t > 16.31 && t < 16.6 || t > 17.21 && t < 17.6 ? 1 : 0); X.sh(t, 18.95, V3(3.8,0,3.2)); X.st(t, 19.05, V3(4.35,0,2.7)); if (t > 20.4){ X.sh(0,1,B.g.position); X.st(0,1,B.g.position); }
    // ---- at rest: one asleep, one at the crystal, one spinning on the wall
    if (t > 20.4){ E.g.visible = true; E.hurt(0); E.at(V3(-4.1,0,-2.4), -.9); E.seq2([[20,'idle_taste'],[23,'idle_groom']], t, .2); D.g.visible = true; D.onWall = true; D.g.position.set(-3.3,2.5,-4.47); D.orient(V3(0,0,1), V3(.3,1,0)); D.seq2([[20,'spin']], t, .2); B.g.visible = true; B.g.position.set(-1.3,0,-2.6); B.g.rotation.y = .7; F.g.visible = false; }
    // ---- the note that hushes them: a wave over the floor, and the block goes dull
    const bw = (t-hit)/1.0;
    if (bw > 0 && bw < 1) X.pour('bell', 200*(1-bw)+60, n => { for (let j=0;j<n;j++){ const a = Math.random()*6.283, r = .5+(1-(1-bw)*(1-bw))*6; X.emit('end_rod', V3(1.2+Math.cos(a)*r, .2+Math.random()*.8, 1.9+Math.sin(a)*r), {n:1, r:.1, v:[Math.cos(a)*1.6,.4,Math.sin(a)*1.6], sp:.2, size:.14, life:.6, col:'#e6c8ff'}); } });
    X.pc = P.g.position.clone().add(V3(0,1.1,0)); X.b = low(B,.4); if (t > 20.4) X.ngl.intensity = .25; X.ee = low(E,.4); B.g.updateMatrixWorld(true); X.glow.position.copy(low(B,1));
  },
  shots:[
    [0, {on:X => X.pc.clone().lerp(V3(-.6,1.5,-4), .5), at:(X,t,u) => V3(2.6-u*.5,1.2,-1.2-u*.3), fov:48, fov2:42, follow:5, focus:X => V3(-.6,1.5,-3.8), dof:.7}],
    [3.3, {on:X => V3(-.55,1.15,-4.1), at:(X,t,u) => V3(-2.2+u*.2,.75,-1.5), fov:46, dof:.8}],
    [6.1, {on:X => X.pc.clone().add(V3(0,-.45,0)), at:(X,t,u) => V3(4.9-u*.6,1.3,5.6-u*.4), fov:52, follow:4, dof:.4}],
    [8.6, {on:X => X.pc.clone().add(V3(.7,-.5,0)), at:(X,t,u) => V3(-2.4+u*.2,.6,.4), fov:52, follow:5, dof:.6}],
    [10.2, {on:X => V3(1.2,.5,1.3), at:(X,t,u) => V3(3.2+u*.5,2.2+u*.7,5.2+u*.5), fov:50, dof:.3}],
    [11.7, {on:X => X.pc.clone().add(V3(-.6,-.35,-.3)), at:(X,t,u) => V3(3.9+u*.4,1.0,7.0), fov:50, follow:4, focus:X => X.pc, dof:.6}],
    [13.7, {on:X => X.pc.clone().lerp(X.ee,.55), at:(X,t,u) => V3(1.9+u*.2,.7,5.0), fov:52, follow:5, dof:.6}],
    [16.05, {on:X => X.ee.clone().add(V3(.2,.3,.1)), at:(X,t,u) => V3(5.6-u*.2,1.0,.4), fov:50, follow:6, dof:.6}],
    [18.8, {on:X => V3(4.05,.4,3), at:(X,t,u) => V3(5.6-u*.2,.7,4.6-u*.2), fov:42, dof:.9}],
    [20.4, {on:X => V3(-2.7,1.1,-3.1), at:(X,t,u) => V3(-.6-u*.5,1.1+u*.2,1.4-u*.3), fov:50, fov2:44, dof:.4}]],
  caps:[[.5,'Two Amethyst Shards, and a nest lays.'],[3.5,'In time a grown one climbs out.'],[6.4,''],[7.2,'When they close in, look for amethyst.'],[10.4,'Ring it, and they all freeze.'],[12.0,'You have three seconds.'],[14.2,'One on one, it rears before it bites.'],[15.9,'Step back, then strike.'],[17.6,''],[18.9,'String, and half the time a shard.'],[20.8,'Left in peace, they tend their crystals and sleep.'],[25.4,'']],
  cues:[...[2.0,2.7].map((a, i) => [a, X => { X.snd('chime_crawler/chime',.7,1.1+i*.15); X.emit('end_rod', V3(-.6,1.6,-3.5), {n:12, r:.35, v:[0,.4,.2], sp:.8, size:.12, life:.9, col:'#e8c4ff'}); }]),[3.7,X => X.snd('chime_crawler/chime',.5,.7)],[4.75,X => { X.snd('chime_crawler/ambient'); X.bits('amethyst_block', V3(-.6,1.3,-3.6), 12, {sp:2.4, up:1}); X.emit('end_rod', V3(-.6,1.4,-3.5), {n:16, r:.4, sp:1.6, v:[0,.2,.4], size:.14, life:.8, col:'#e8c4ff'}); X.flash(V3(-.6,1.6,-3),'#d8a8ff',1,.5); }],
    ...[6.4,7.3,8.1,8.7,9.5].map(a => [a, X => X.snd('chime_crawler/step',.7)]),[7.6,X => X.snd('chime_crawler/ambient',.9)],[9.95,X => X.snd('chime_crawler/rear',.9)],
    [10.55,X => { X.snd('chime_crawler/chime',1,.75); X.shake(.4); X.flash(V3(1.2,1.4,1.9),'#e6c8ff',1.4,.7); X.emit('note', V3(1.2,1.2,1.9), {n:5, r:.4, v:[0,1.1,0], sp:.5, life:.9, size:.24, col:'#e2b0ff'}); X.emit('end_rod', V3(1.2,.8,1.9), {n:40, flat:true, r:.5, shell:true, sp:7, v:[0,.4,0], drag:1.5, life:.8, size:.18, col:'#f0d8ff'}); }],[13.6,X => X.snd('chime_crawler/ambient',.8)],[14.0,X => X.snd('chime_crawler/step',.9)],
    [14.54,X => X.snd('chime_crawler/rear')],[15.3,X => { X.snd('chime_crawler/bite',.8); X.shake(.4); X.emit('poof', V3(4.3,.1,3.3), {...PUFF, n:9, sp:1.6, r:.2, size:.32}); }],...[16.31,17.21].map((a, i) => [a, X => { X.snd(i ? 'chime_crawler/death' : 'chime_crawler/hurt'); X.shake(.6); X.emit('crit', X.ee, {n:10, sp:3.6, v:[-.6,1.6,-.6], size:.2, life:.5, g:5}); X.bits('amethyst_block', X.ee, 5, {sp:3, up:2}); }]),
    [18.9,X => X.emit('poof', V3(4.0,.3,3.0), {n:14, r:.4, v:[0,.5,0], sp:.8, size:.4, life:.8, col:'#e6e2f0', add:false, op:.7})],[21.2,X => X.snd('chime_crawler/ambient',.5)],[23.4,X => X.snd('chime_crawler/chime',.4,.85)]]},
  // ---- the third part: hushed, one is given a shard and is his; at his camp it tends his amethyst and rings at what it sees, which then glows through stone; it comes to amethyst he rings (MobUsesConfig.tunedWatch) ----
  { uses:X => [X.B, X.P], dur:24,
  set(X){
    const O = X.TO = 200, at = (x,y,z,b) => X.put(O+x, y, z, b);
    // his camp: a shelf under a stone wall, paved in the middle, a slab of rock standing on its open side
    const zb = (x,y) => -6 + (Math.abs(x) > 6 ? (Math.abs(x)-6)*.6 : 0) + (SET.vein(x, y, 71, 3)-.5)*1.8 + (y > 4 ? -.8 : 0), rock = (x,y,z) => Math.hypot((x-3.4)/1.5, (z+.4)/2.1) < 1.05 - y*.1 && y <= 3 || Math.hypot(x-4.2, z+2) < 1.3 && y <= 1;
    const E = [O-14,O+14,-1,9,-9,12], solid = (x,y,z) => { const a = x-O; return y <= (Math.hypot(a, z-1) > 8.5 && SET.vein(a, z, 73, 2.4) > .72 ? 1 : 0) || z <= zb(a,y) && y < 8 || rock(a,y,z); };
    carve(X, E, solid, (x,y,z) => { const a = x-O; if (y === 0 && Math.abs(a+1.6) < 3.2 && Math.abs(z-1.6) < 2.6 && hn(a,z,5) > .12) return hn(a,z,9) > .8 ? 'cracked_end_stone_bricks' : 'end_stone_bricks'; const n = SET.vein(a+z*2, y*1.3+z, 9, 3); return n < .06 ? 'calcite' : 'end_stone'; });
    for (const [x,y,z,b] of [[-1,1,-4,'amethyst_block'],[0,1,-4,'amethyst_block'],[1,1,-4,'amethyst_block'],[0,2,-4,'amethyst_block'],[-1,2,-4,'amethyst_cluster'],[1,2,-4,'medium_amethyst_bud'],[0,3,-4,'large_amethyst_bud'],[-5,1,3,'amethyst_block'],[-4,1,-3,'barrel'],[-5,1,-3,'crafting_table'],[-4,1,-1,'end_stone_brick_wall'],[-4,2,-1,'lantern'],[5,1,5,'end_stone_brick_wall'],[5,2,5,'lantern'],[-6,1,0,'breathbloom'],[6,1,3,'breathbloom'],[7,1,-3,'domain_coral'],[-7,1,2,'domain_coral']]) at(x, y, z, b);
    X.lamp(V3(O-4,1.9,-1), '#ffc98a', .7, 9); X.lamp(V3(O+5,1.9,5), '#ffc98a', .5, 8); X.lamp(V3(O+7,3,-2), '#8f7dff', .5, 8);
    X.tb = ['small_amethyst_bud','medium_amethyst_bud','large_amethyst_bud','amethyst_cluster'].map(b => X.blk(b, O+1, 1.5, -4)); X.put(O+1, 2, -4, null);
    X.Z = X.mob('seam-crawler', {s:1.05}); X.tg = window.WK.itemModel('amethyst', .03); X.tg.position.set(0,-.64,.16); X.tg.rotation.set(Math.PI/2,Math.PI/2,0); X.P.parts.left_arm.add(X.tg); X.tg.visible = false; X.zs = drop(X, 'string');
  },
  upd(t, X){
    const B = X.B, P = X.P, Z = X.Z, O = X.TO, S = P.parts, ring = 1.35, give = 3.55, camp = t >= 7.8, see = 11.6, hits = [14.35,15.35], call = 19.15; B.onWall = false; B.g.visible = P.g.visible = true; B.hurt(0); P.hurt(0); P.g.rotation.order = 'YXZ'; P.g.rotation.x = 0;
    X.bud.forEach((m, i) => { m.visible = i === 3; m.scale.setScalar(1); m.position.y = .5; }); if (X.nest) X.nest.visible = true; if (X.ama) X.ama.visible = true; if (X.gift) X.gift.visible = false; X.ngl.intensity = .25; X.day.intensity = camp ? 0 : 1; X.glow.intensity = .2; Z.glowing = t > see && t < see+4; Z.g.visible = camp && t < 17.2; X.tg.visible = t > .2 && t < give; X.sh(0,1,V3()); X.st(0,1,V3()); X.zs(t, 16.95, V3(O+1.2,0,2.3)); if (t > 17.9) X.zs(0,1,V3());
    let run = 0; const wv = (at0, t0, c) => { const w = (t-t0)/1.0; if (w > 0 && w < 1) X.pour('bell3', 200*(1-w)+60, n => { for (let j=0;j<n;j++){ const a = Math.random()*6.283, r = .5+(1-(1-w)*(1-w))*c; X.emit('end_rod', V3(at0.x+Math.cos(a)*r, .2+Math.random()*.8, at0.z+Math.sin(a)*r), {n:1, r:.1, v:[Math.cos(a)*1.6,.4,Math.sin(a)*1.6], sp:.2, size:.14, life:.6, col:'#e6c8ff'}); } }); };
    if (!camp){
      // ---- it comes at him, he rings the block, it stops dead; he crouches to it with a shard, and it follows him off
      const PK = [[0,2.5,0,3.0],[.75,2.15,0,2.65],[1.85,2.15,0,2.65],[2.3,2.35,0,1.1],[2.75,1.3,0,.7],[4.9,1.3,0,.7],[6.2,4.0,0,-.5],[7.8,7.4,0,-1.2]]; P.path(PK, t); const v = kf(PK,t+.05).sub(kf(PK,t-.05)); run = Math.hypot(v.x,v.z)/.1; const pp = P.g.position.clone();
      creep(B, X, [[0,-3.4,0,-1.4],[1.0,-.95,0,.15],[ring,-.5,0,.4],[5.35,-.5,0,.4],[6.9,2.4,0,-.1],[7.8,4.6,0,-.7]], Math.min(t, 7.8), pp, 12); B.still = t > ring && t < give;
      B.seq2([[0,'walk',1.2],[ring,'freeze'],[give,'greet',1],[4.75,'idle_taste'],[5.4,'walk',1.15]], t, .12);
      if (run < 1.2) P.g.rotation.y = turn(P, X, yaw(pp, t < 1.75 && t > .6 ? V3(1.2,0,1.9) : B.g.position), 11); else P.hd = P.g.rotation.y;
      gaze(P, X, t < .6 ? low(B) : t < 1.6 ? V3(1.2,.8,1.9) : t < 5.4 ? low(B,.5) : V3(9,1.3,-1.5), 10); P.swing(t, ring-.12, 1.1);
      const k = seg(t,2.75,3.1)*(1-seg(t,4.4,4.8)), h = seg(t,2.9,3.3)*(1-seg(t,give+.1,give+.5)); S.left_arm.rotation.x = lerp(S.left_arm.rotation.x, -1.15, h); if (k > 0){ P.g.position.y -= .32*k; P.g.rotation.x = .28*k; S.right_leg.rotation.x = .95*k; S.left_leg.rotation.x = -.75*k; }
      wv(V3(1.2,0,1.9), ring, 6); X.pc = pp.add(V3(0,1.1,0)); X.b = low(B,.45);
    } else {
      // ---- the camp: it tends the crystal; it sees one coming behind the rock, turns, and rings; he sees it too
      const k3 = t >= 17.9, PK = k3 ? [[17.9,-1.6,0,1.9],[18.7,-3.7,0,2.7],[24,-3.7,0,2.7]] : [[7.8,-2.6,0,-1.3],[9.4,-2.6,0,-1.3],[10.4,-2.0,0,1.6],[13.6,-2.0,0,1.6],[14.1,-1.0,0,1.9],[14.75,-1.0,0,1.9],[14.95,-.7,0,2.0],[17.9,-.7,0,2.0]];
      const Q = PK.map(q => [q[0], q[1]+O, 0, q[3]]); P.path(Q, t); const v = kf(Q,t+.05).sub(kf(Q,t-.05)); run = Math.hypot(v.x,v.z)/.1; const pp = P.g.position.clone(), zp = Z.g.position;
      const BK = k3 ? [[17.9,.5,0,-2.6],[call+.35,.5,0,-2.6],[20.9,-2.0,0,1.3],[24,-2.0,0,1.3]] : [[7.8,.35,0,-2.75],[24,.35,0,-2.75]]; creep(B, X, BK.map(q => [q[0], q[1]+O, 0, q[3]]), t, t > see-.75 && !k3 ? zp : k3 && t > call+.1 ? pp : V3(O+.6,0,-4), 9);
      B.still = false; B.seq2(k3 ? [[17,'idle_groom'],[call+.1,'perk'],[call+.4,'walk',1.15],[20.95,'greet'],[22.2,'idle_taste']] : [[7,'idle_groom'],[see-.85,'perk'],[see-.25,'hum',1.5],[see+1.3,'freeze'],[16.5,'idle_taste']], t, .15);
      const st = t < 8.9 ? 2 : 3; X.tb.forEach((m, i) => { m.visible = i === st; const q = t-8.9; m.scale.setScalar(1 + (q > 0 ? .28*Math.exp(-q*7)*Math.cos(q*18) : 0)); m.position.y = 1+.5*m.scale.y; });
      const hum = cl((t-see+.25)/.4)*(t < see+.5 ? 1 : Math.exp(-(t-see-.5)*2)); B.g.updateMatrixWorld(true); X.cr = B.g.localToWorld(V3(0,1.0,-.5)); X.glow.position.copy(X.cr); X.glow.intensity = .2 + .3*hum*(k3 ? 0 : 1);
      // the one that comes: behind the rock, round it, and at him
      const ZK = [[7.8,9.6,0,-2.7],[10.2,7.6,0,-2.3],[11.3,6.4,0,-1.7],[12.2,6.2,0,-1.2],[13.3,6.1,0,1.9],[13.95,3.9,0,3.0],[24,3.9,0,3.0]].map(q => [q[0], q[1]+O, 0, q[3]]); Z.g.rotation.order = 'YXZ'; Z.g.rotation.x = 0; const l1 = cl((t-13.95)/.42), a0 = V3(O+3.9,0,3.0), a1 = V3(O+.55,0,2.25), a2 = V3(O+2.1,0,2.75), l2 = cl((t-14.95)/.42);
      if (t < 13.95) creep(Z, X, ZK, t, pp, 11); else { const y = yaw(a0, V3(O-1,0,1.95)); let p = arc(a0, a1, l1, .7); if (t > hits[0]) p = a1.clone().lerp(a2, 1-Math.pow(1-seg(t,hits[0],hits[0]+.4),2)); if (t > 14.95) p = arc(a2, V3(O+.75,0,2.35), l2, .55); if (t > hits[1]) p = V3(O+.75,0,2.35).lerp(V3(O+1.5,0,2.6), 1-Math.pow(1-seg(t,hits[1],hits[1]+.45),2)); Z.at(p, Z.hd = y); }
      Z.seq2([[0,'stalk',1.3],[11.3,'freeze'],[12.1,'walk',1.1],[13.5,'pounce_windup',1.4],[13.95,'leap',1.6],[hits[0],'hurt'],[14.75,'pounce_windup',3],[14.95,'leap',1.7],[hits[1],'hurt'],[hits[1]+.25,'death']], t, .1); Z.still = t > 11.3 && t < 12.1; Z.hurt(hits.some(h => t > h && t < h+.35) ? 1 : 0); if (t > hits[1]+.25) Z.g.position.y -= .24*seg(t,hits[1]+.35,hits[1]+.7); if (t > 16.8) Z.g.visible = false;
      if (run < 1.2) P.g.rotation.y = turn(P, X, yaw(pp, t < 9.6 ? V3(O-4,0,-3) : t < see+.1 ? V3(O-2.6,0,6) : k3 ? (t < call+.5 ? V3(O-5,0,3) : B.g.position) : t < 16.4 ? zp : B.g.position), 11); else P.hd = P.g.rotation.y;
      gaze(P, X, t < 9.6 ? V3(O-4,.9,-3) : t < see+.1 ? V3(O-4,2.2,8) : k3 ? (t < call+.4 ? V3(O-5,.8,3) : low(B,.5)) : t < see+.75 ? low(B,.8) : t < 16.4 ? low(Z,.6) : low(B,.5), 9);
      if (t < 9.3) S.right_arm.rotation.x = -.7 - .25*Math.max(0, Math.sin(t*5)); if (!k3 && t > see+.3) S.right_arm.rotation.x -= .35; hits.forEach(h => P.swing(t, h-.12, 1.25)); if (k3){ P.swing(t, call-.12, 1.1); const kn = seg(t,21.0,21.4); P.g.position.y -= .32*kn; P.g.rotation.x = .25*kn; S.right_leg.rotation.x = lerp(S.right_leg.rotation.x,.95,kn); S.left_leg.rotation.x = lerp(S.left_leg.rotation.x,-.75,kn); S.left_arm.rotation.x = lerp(S.left_arm.rotation.x, -1.0+Math.sin(t*5)*.12, seg(t,21.3,21.7)); wv(V3(O-5,0,3), call, 5); }
      X.pc = pp.add(V3(0,1.1,0)); X.b = low(B,.45); X.z = low(Z,.45);
    }
  },
  shots:[
    [0, {on:X => X.pc.clone().lerp(X.b,.55), at:(X,t,u) => V3(4.3-u*.3,.9,-.3+u*.2), fov:54, fov2:48, follow:7, focus:X => X.b, dof:.5}],
    [2.3, {on:X => X.pc.clone().lerp(X.b,.62).add(V3(0,-.25,0)), at:(X,t,u) => V3(.5+u*.2,.8,-2.7+u*.2), fov:50, fov2:44, follow:7, focus:X => X.b, dof:.7}],
    [4.95, {on:X => X.pc.clone().lerp(X.b,.5), at:(X,t,u) => V3(6.6-u*.2,2.1-u*.2,3.3), fov:50, fov2:46, follow:6, dof:.4}],
    [7.8, {on:X => X.b.clone().add(V3(.1,.35,-.5)), at:(X,t,u) => V3(X.TO+1.5-u*.3,.95,-.2-u*.2), fov:48, fov2:42, follow:6, dof:.7}],
    [10.1, {on:X => X.b.clone().add(V3(1.2,.35,.15)), at:(X,t,u) => V3(X.TO-2.2+u*.25,1.35,-1.5-u*.1), fov:54, fov2:46, follow:6, focus:X => X.b, dof:.3}],
    [12.0, {on:X => X.pc.clone().lerp(X.z,.6), at:(X,t,u) => V3(X.TO-3.9+u*.2,1.95,2.9+u*.3), fov:54, fov2:48, follow:6, dof:.1}],
    [13.75, {on:X => X.pc.clone().lerp(X.z,.5).add(V3(0,-.2,0)), at:(X,t,u) => V3(X.TO+.6+u*.3,.85,6.6-u*.3), fov:50, follow:7, dof:.4}],
    [16.35, {on:X => X.pc.clone().lerp(X.b,.6), at:(X,t,u) => V3(X.TO+.4,1.6,6.6-u*.5), fov:50, fov2:44, follow:4, dof:.4}],
    [17.9, {on:X => X.pc.clone().add(V3(-.3,-.25,.1)), at:(X,t,u) => V3(X.TO-6.3+u*.2,1.0,5.3), fov:52, fov2:48, follow:6, dof:.6}],
    [19.5, {on:X => X.pc.clone().lerp(X.b,.6).add(V3(0,-.2,0)), at:(X,t,u) => V3(X.TO-.2-u*.9,.8,4.4-u*.5), fov:52, fov2:44, follow:6, focus:X => X.b, dof:.6}]],
  caps:[[.3,'Ring amethyst, and it freezes.'],[2.4,'Give it an Amethyst Shard before it thaws,'],[4.0,'and it is tuned: yours for good.'],[8.0,'At your camp it tends amethyst, lamps and all.'],[11.4,'A monster in its sight, and it rings:'],[12.7,'now you see it too, through stone.'],[15.8,''],[18.5,'Ring amethyst yourself, and it comes.'],[23.2,'']],
  cues:[...[.2,.7].map(a => [a, X => X.snd('chime_crawler/step',.8)]),[.5,X => X.snd('chime_crawler/ambient',.9)],[1.35,X => { X.snd('chime_crawler/chime',1,.75); X.shake(.3); X.flash(V3(1.2,1.4,1.9),'#e6c8ff',1.4,.7); X.emit('note', V3(1.2,1.2,1.9), {n:4, r:.4, v:[0,1.1,0], sp:.5, life:.9, size:.24, col:'#e2b0ff'}); }],
    [3.55,X => { X.snd('chime_crawler/chime',1,1.4); X.emit('note', X.b.clone().add(V3(0,.7,0)), {n:5, r:.4, v:[0,1,0], sp:.4, life:1, size:.24, col:'#e2b0ff'}); }],[4.2,X => X.snd('chime_crawler/ambient',.7,1.2)],...[5.6,6.3,7.0].map(a => [a, X => X.snd('chime_crawler/step',.6)]),
    [8.9,X => { X.snd('chime_crawler/chime',.5,1.2); X.emit('end_rod', V3(X.TO+1,1.6,-3.7), {n:14, r:.25, v:[0,.5,.2], sp:.7, size:.12, life:.9, col:'#e8c4ff'}); }],[10.75,X => X.snd('chime_crawler/ambient',.7,1.3)],
    [11.6,X => { X.snd('chime_crawler/chime',1,1); X.flash(X.cr.clone().add(V3(.6,.7,.8)),'#e6c8ff',.5,.6); X.emit('end_rod', X.cr, {n:26, r:.3, sp:2.4, v:[0,1,0], size:.16, life:.8, col:'#f0d8ff'}); X.emit('note', X.cr.clone().add(V3(0,.3,0)), {n:3, r:.4, v:[0,1.1,0], sp:.5, life:.8, size:.22, col:'#d59bff'}); }],
    [12.2,X => X.snd('seam_crawler/ambient',.7)],[13.5,X => X.snd('seam_crawler/windup',.8)],[13.95,X => X.snd('seam_crawler/pounce')],...[14.35,15.35].map((a, i) => [a, X => { X.snd(i ? 'seam_crawler/death' : 'seam_crawler/hurt'); X.shake(.6); X.Z.jolt(1); X.emit('crit', X.z, {n:12, sp:3.6, v:[.8,1.6,.3], size:.2, life:.5, g:5}); }]),
    [16.8,X => X.emit('poof', V3(X.TO+1.5,.4,2.6), {n:14, r:.4, v:[0,.5,0], sp:.8, size:.4, life:.8, col:'#e6e2f0', add:false, op:.7})],[19.15,X => { X.snd('chime_crawler/chime',1,.75); X.flash(V3(X.TO-5,1.4,3),'#e6c8ff',1.3,.6); X.emit('note', V3(X.TO-5,1.3,3), {n:4, r:.4, v:[0,1.1,0], sp:.5, life:.9, size:.24, col:'#e2b0ff'}); }],[19.3,X => X.snd('chime_crawler/ambient',1,1.3)],...[19.7,20.2,20.7].map(a => [a, X => X.snd('chime_crawler/step',.7)]),[21.4,X => X.snd('chime_crawler/ambient',.6,1.1)]]}]});

}
