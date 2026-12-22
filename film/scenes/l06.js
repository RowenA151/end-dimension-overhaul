// What Happened Here, 6: Ten Steps. The players come, a dragon dies, the ground lets go, and far out a stone still has someone on it.
for (const s of ['creatures/index']) if (!window.STILLED) document.write(`<script src="../film/${s}.js"><\/script>`);
{
const {scene, SET, TH, V3, ss, seg, cl, lerp, kf, line, hn, rng, hero, yaw} = window.TR, W = window.WK, L = window.LORE, S = window;
const P0 = V3(5,0,-6);
scene('l06a', {dur:102, biome:'end_wastes', air:true, look:{...L.now, shadow:40, far:240, motes:150, moteR:18, moteH:10, moteSize:.04, moteCol:'#bfeaff', moteK:.7, ap:.2, bloom:.17, rimAt:[14,8,-16], shLen:34, keyAt:[-26,30,14]},
  set(X){
    const path = (x0, x1, z0) => { const c = []; for (let x=x0;x<=x1;x++) for (const z of [z0,z0+1]) c.push([x,.02,z, hn(x,z,6) > .7 ? 'cracked_end_stone_bricks' : 'end_stone_bricks']); return c; }, moss = (x,z,n) => { const v = SET.vein(x, z, 31, 2.6); return v > .66 ? 'breath_moss' : n > .92 ? 'worn_end_stone' : 'end_stone'; };
    X.A = L.isle(X, 24, [0,0,0], {seed:5, flat:11, hill:2.4, deep:17, well:[0,0], posts:false, lamp:.42, lampR:14, top:moss, chorus:[[-13,-9,1.3],[-16,3,1],[-6,15,1]], cells:() => path(4,26,0)}); X.C = L.isle(X, 10, [33,0,0], {seed:12, flat:7, hill:1, deep:9, well:[0,0], posts:false, lamp:.4, lampR:12, top:moss, cells:() => path(-8,-3,0)});
    X.F = L.field(X, [[-24,.5,-34,10,1],[-46,-2,10,12],[13,-2,-46,11],[26,-4,44,11,1],[-66,-8,-60,14,1],[84,-6,-60,15]], {top:moss}); X.F.push(L.isle(X, 12, [70,14,30], {seed:91, flat:4, hill:4, deep:18, core:'void_slate', top:moss, chorus:[[4,2,1.4]]})); X.cl = SET.clouds(X, {seed:6, heaps:56, per:14, op:.5, low:'#1c2b48', mid:'#40698a', top:'#bfe6dc', place:r => { const a = r()*6.283, d = 60+Math.sqrt(r())*150; return [10+Math.cos(a)*d, 60+r()*26, -30+Math.sin(a)*d, 22+r()*18, 20+r()*26]; }});
    X.S = L.stand(X, P0.x, P0.z); X.S.set(1); X.E = L.egg(X); X.E.visible = false;
    // coral, each with its white self waiting
    X.co = []; const r = rng(14); for (let i=0;i<150 && X.co.length<92;i++){ const near = i < 54, a = r()*6.283, d = near ? Math.sqrt(r())*5.5 : 5+Math.sqrt(r())*15, x = Math.round((near ? -10 : 0)+Math.cos(a)*d), z = Math.round((near ? 9 : 0)+Math.sin(a)*d), y = X.A.top(x,z); if (y < -2 || Math.hypot(x,z) < 3.6 || Math.hypot(x-P0.x,z-P0.z) < 5 || z > -2 && z < 3 && x > -2 || X.co.some(c => c.x === x && c.z === z)) continue; const f = r() > .6 ? 'domain_coral_fan' : 'domain_coral', mk = n => { const g = new TH.Group(); X.blk(n, 0, .5, 0, {g}); g.position.set(x,y,z); X.s.add(g); return g; }; X.co.push({x, z, a:mk(f), b:mk('bleached_'+f), t:42.4+Math.hypot(x+13,z-13)*.42}); }
    X.T = X.mob('the-first@mourner'); X.O = ['wellkeeper','gatherer'].map(q => X.mob('the-first@'+q)); X.M = Array.from({length:7}, () => X.mob('chorus-moth', {s:.9})); X.D = X.mob('cluster-dragon', {s:1.3}); X.K = [0,1].map(() => { const A = X.mob(S.STILLED); A.show = (l, c) => { if (!A.ready) return; A.bone('load').visible = l; for (const n of ['collar','shackle_left','shackle_right','hod']) A.bone(n).visible = c; }; return A; }); X.kb = [0,1].map(() => { const g = new TH.Group(); X.blk('purpur_block', 0, .5, 0, {g}); X.s.add(g); return g; });
    X.P = hero(X, {wind:() => V3(.5,0,.2)}); X.P.lantern('lantern', '#ffd9a0', .2, 8); X.sw = X.P.hold('sword', .045);
    // the one on the far stone, both arms up, and the well it has kept all this time
    X.Z = L.isle(X, 9, [0,0,0], {seed:33, flat:5, hill:1, deep:9, well:[0,0], posts:false, lamp:.7, lampR:14}); X.z = X.mob('the-first', {on:X.Z}); X.zl = X.lamp(V3(), '#cdbcff', 0, 10); X.fc = X.lamp(V3(), '#cdbcff', 0, 8); X.fl = X.lamp(V3(), '#eafcff', 0, 90);
  },
  upd(t, X){
    const k = Math.sin, T = X.T, P = X.P, D = X.D, far = t >= 74, go = (A, K, f, turn) => L.go(A, K, t, {face:f, turn}, X), loose = ss(seg(t,25,31)), hush = ss(seg(t,40,52));
    L.mix(X, {...L.now, key:1.05}, far ? {...L.old, key:1, fog:[30,170]} : {...L.now, key:.95, hor:'#3f5a72', glow:'#7f9cb0', top:'#0a1526'}, far ? .82 : hush*.7); X.key.position.set(-26,30,14).add(X.key.target.position); X.cl.visible = !far;
    X.F.forEach((g, i) => L.drift(g, t, (.1+1.5*loose), i+1)); L.drift(X.A, t, .12*loose, 1); X.C.position.set(33 + (t > 61 ? 1.1*ss(seg(t,61,72)) : 0), -.5*ss(seg(t,61,72)), 0); X.C.rotation.z = -.03*ss(seg(t,61,72));
    [X.A, X.C, ...X.F].forEach(g => g.visible = !far); X.S.C.forEach(c => { if (far) c.g.visible = false; });
    // the teller
    if (t < 9) { go(T, [[0,-2.6,0,2.4],[9,-2.6,0,2.4]], P.g.position, 3); T.seq2([[0,'idle_mourner_vigil']], t); }
    else if (t < 18){ T.at(V3(-3,0,2.6), .9); T.seq2([[0,'idle_mourner_vigil']], t*.5); }
    else if (t < 40){ go(T, [[18,9.4,0,3.4],[40,9.4,0,3.4]], t < 29 ? D.g.position : V3(9,0,8), 3); T.seq2([[0,'idle_glance'],[26,'consider']], t, .5); const j = ss(seg(t,25.4,27))*.4; L.bend(T, {forearm_right:[k(t*23)*j,0,k(t*31)*j], forearm_left:[k(t*27+2)*j,0,0], hand_right:[0,k(t*37)*j*2,0], hand_left:[k(t*29)*j,0,k(t*33)*j]}); }
    else if (t < 50){ go(T, [[40,-13.6,X.A.top(-14,5),4.6],[45,-11,X.A.top(-11,5),4.6],[50,-11,X.A.top(-11,5),4.6]], V3(-9,0,10)); T.seq2([[0,'stretch_walk',.7],[45,'consider']], t, .6); }
    else if (t < 60){ go(T, [[50,3.4,0,2.6],[60,3.4,0,2.6]], V3(9,0,0)); T.seq2([[0,'idle_mourner_vigil']], t); }
    else { const c = t < 64.6 ? 60 : 64.6, u = t-c; T.yw = Math.PI/2; if (c === 60) T.at(V3(5+u*1.5,0,.5), Math.PI/2); else T.at(V3(Math.min(20.9, 13.4+u*1.5),0,.5), Math.PI/2); T.seq2([[0,'stretch_walk',1.35],[69.6,'idle_mourner_vigil']], t, .5); }
    T.g.visible = !far; X.O.forEach((A, i) => { const at = [[-7,-5],[2,9.4]][i]; A.at(V3(at[0],Math.max(0,X.A.top(at[0],at[1])),at[1]), [1.2,2.6][i]); A.seq2([[0,'idle_sway']], t+i*2); A.g.visible = !far && !(t > 9 && t < 18) && !(t > 29.6 && t < 40); });
    // moths, on it as on a branch
    X.M.forEach((m, i) => { const v = t < 18.2 && T.ready; m.g.visible = v; if (!v) return; if (i < 5){ const b = ['shoulder_right','shoulder_left','head','forearm_right','hand_left'][i], p = T.wpos(b).add(V3([.05,-.05,.02,0,0][i], [.34,.36,.62,.16,.1][i], 0)); m.at(p, i*1.7); m.seq2([[0,['rest_fan','rest','rest_groom','rest_sniff','rest'][i]]], t+i*1.3); } else { const a = t*.8+i*3; m.at(T.wpos('head').add(V3(Math.cos(a)*1.3,.5+k(t*1.7+i)*.3,k(a)*1.3)), -a); m.seq2([[0,'fly']], t); } });
    // the traveller, passing; at the end of the fight; and at the egg
    X.sw.visible = t < 40; P.g.visible = !far && !(t > 9 && t < 18) && !(t > 29.6 && t < 50) && t < 60;
    if (t < 9) P.go([[0,11.4,0,2],[9,.4,0,4.4]], t, {}); else if (t < 40) P.go([[18,2,0,8.6],[40,2,0,8.6]], t, {yaw:Math.PI-.3}); else P.go([[50,17,0,1.4],[54,10.2,0,.2],[60,10.2,0,.2]], t, {yaw:t > 54 ? -Math.PI/2 : undefined}); if (t > 18 && t < 40) P.gaze(D.g.position, .8); else if (t < 9) P.gaze(t > 4 ? V3(-2.6,2.4,2.4) : V3(0,2,0), .7); else P.gaze(X.E.position.clone().add(V3(0,.4,0)), .9);
    // it dies above the stand, and what held the ground goes out of it
    D.g.visible = t > 17.8 && t < 28.6; D.at(V3(-4,13+1.6*k(t*.5)-2*seg(t,22,28),-22), .5); D.seq2([[0,'hover'],[18.6,'death']], t, .4); X.fl.position.copy(D.g.position).add(V3(0,3,4)); X.fl.intensity = t < 30 ? 9*.7*ss(seg(t,21,27.6))*(1-ss(seg(t,27.8,29.4))) : 0; if (t > 21 && t < 28.4) X.pour('dd', 70, n => X.emit('end_rod', D.g.position.clone().add(V3(0,2.5,0)), {n, r:3.4, v:[0,.6,0], sp:3.4, size:.34, life:1.6, col:'#f2fbff'}));
    if (t > 27.6 && t < 29) X.pour('df', 160, n => X.emit('poof', V3((Math.random()-.5)*30,.2,(Math.random()-.5)*26), {n:Math.ceil(n/8), r:.6, v:[0,.6,0], sp:1.4, size:.7, life:1.6, col:'#d8d2bc', add:false, op:.4}));
    // the ones that carry: down goes the block, off goes the collar
    X.K.forEach((A, i) => { const v = t > 29.6 && t < 40.2; A.g.visible = v; X.kb[i].visible = v && t > (i ? 31 : 30.6)+.7; const p = [V3(-9,0,-2),V3(-12.4,0,-5.6)][i], y = [1.1,.8][i], t0 = i ? 31 : 30.6; A.at(p, y); X.kb[i].position.copy(p).add(V3(k(y)*1.05,0,Math.cos(y)*1.05)); if (!v) return; A.seq2([[0,'idle_load'],[t0,'lay'],[t0+1.8,'freed'],[t0+7.8,'free_idle']], t, .25); A.show(t < t0+.7, t < t0+4.2); });
    // white, from one side to the other
    X.co.forEach(c => { const w = t > c.t; c.a.visible = !w && !far; c.b.visible = w && !far; }); if (t > 42 && t < 50) X.pour('cw', 24, n => X.co.forEach(c => { if (Math.abs(t-c.t) < .12) X.emit('white_ash', V3(c.x,X.A.top(c.x,c.z)+.6,c.z), {n:5, r:.35, v:[0,.25,0], sp:.3, size:.12, life:1.6, col:'#f4f4f0'}); }));
    // the egg it leaves
    X.E.visible = t > 49.8 && t < 60; const up = ss(seg(t,56.4,57.6)); P.crouchK = up; X.E.position.copy(V3(8.8,.1,.2)); if (up > 0){ X.E.position.lerp(P.g.position.clone().add(V3(k(P.g.rotation.y)*.62,.72,Math.cos(P.g.rotation.y)*.62)), up); X.E.scale.setScalar(1-.45*up); if (t > 56) for (const n of ['right_arm','left_arm']) P.parts[n].rotation.set(-.95*up, n === 'right_arm' ? -.35*up : .35*up, 0); } else X.E.scale.setScalar(1); X.E.glow(.36+.1*k(t*2.2));
    // out there
    X.Z.visible = far; X.z.g.visible = far; X.zl.intensity = 0; if (far){ const u = t-74; X.Z.position.set(-6+u*.05, -.6*k(u*.2), -52+u*.02); X.Z.rotation.set(.03*k(u*.3), 2.7+u*.012, .04*k(u*.23)); X.z.at(V3(2.6,0,-2.4), Math.atan2(4,10)-2.7); X.z.seq2([[0,'idle_sway']], t*.6); L.bend(X.z, L.armsUp, .96); X.zl.position.copy(X.Z.localToWorld(V3(1,3.6,-5))); X.zl.intensity = 9*.3; }
    X.hd = T.ready ? T.wpos('head') : V3(0,3,0); X.fc.position.copy(X.hd).add(V3(k(T.yw || 1)*1.6,.1,Math.cos(T.yw || 1)*1.6)); X.fc.intensity = far ? 0 : 9*.16; X.tp = T.g.position.clone(); X.pp = P.g.position.clone(); X.zh = far && X.z.ready ? X.z.wpos('head') : V3(-6,3,-50);
  },
  shots:[
    [0, {eye:[[-6.4,3,6.6],[-6.8,3.1,6]], at:[[4,1.9,1.4],[1.4,1.8,2.6]], fov:50, fi:1.4, ap:.14, foc:X => X.pp.clone().add(V3(0,1.4,0))}],
    [9, {eye:[X => X.hd.clone().add(V3(2.7,.1,1.1)), X => X.hd.clone().add(V3(2.2,.15,1.6))], at:[X => X.hd.clone().add(V3(0,-.3,0)), X => X.hd.clone().add(V3(0,-.15,0))], fov:46, ap:.45, foc:X => X.hd}],
    [18, {eye:[[4.6,1.4,15],[4,1.5,14]], at:[[-2,8.4,-16],[-2,8,-16]], fov:60, ap:.05, foc:X => X.pp.clone().add(V3(0,1.4,0))}],
    [25.2, {eye:[[12.8,2.3,6.2],[12.4,2.2,6]], at:[[9.2,2.1,3],[9.2,1.9,3]], fov:46, ap:.35, foc:X => X.T.ready ? X.T.wpos('hand_right') : X.hd}],
    [29.6, {eye:[[-10.6,2.1,4],[-9.4,2,3.2]], at:[[-8.9,1.4,-2],[-8.8,1.5,-1.8]], fov:48, ap:.25, foc:() => V3(-9,1.6,-2)}],
    [40, {eye:[X => V3(-15,X.A.top(-15,14)+1.7,14.4), X => V3(-14,X.A.top(-14,15)+1.9,15.2)], at:[[-9.4,1,6.4],[-9.6,1.1,6.4]], fov:54, ap:.12, foc:() => V3(-10,.6,10)}],
    [50, {eye:[[6.6,1.2,5.2],[7.2,1.5,4.6]], at:[[9.6,.9,.3],[9.7,1.1,.2]], fov:52, ap:.2, foc:X => X.E.position.clone().add(V3(0,.5,0))}],
    [60, {eye:[[10,.8,4.8],[12.4,.9,4.6]], at:[[7,1.4,.5],[13,1.4,.5]], fov:46, ap:.3, foc:X => X.tp.clone().add(V3(0,1.4,0))}],
    [64.6, {eye:[[24.4,2.6,-7.4],[25.2,3.4,-8.6]], at:[[19,1.2,.5],[23.4,.8,.6]], fov:52, ap:.12, foc:X => X.tp.clone().add(V3(0,1.6,0))}],
    [74, {eye:[[0,2.2,-31],[-3.4,2.7,-42]], at:[[-6,1.4,-52],[-5,2.2,-52]], fov:44, ap:.06, foc:X => X.zh, fo:2.4}]],
  cues:[...[0,1,2,3,4].map(i => [.8+i*1.5, X => X.snd('fx/step',.6)]),[18.4,X => X.snd('cluster_dragon/growl',1)],[20.6,X => { X.snd('cluster_dragon/roar',.8,.8); X.shake(.6); }],[27.6,X => { X.snd('fx/blast',.8,.6); X.shake(1.6); }],[28.2,X => X.snd('fx/crack',.9,.35)],[31.3,X => X.snd('fx/eye_set',.7,.5)],[31.7,X => X.snd('fx/eye_set',.5,.5)],[34.8,X => X.snd('fx/chain_snap',.6,.9)],[43,X => X.snd('fx/crack',.2,1.6)],[56.6,X => X.snd('fx/eye_set',.6,.7)],...[0,1,2,3,4,5].map(i => [60.8+i*1.4, X => X.snd('the_first/step',.6)]),[69.4,X => X.snd('fx/crack',.6,.4)]]});

scene('l06b', {dur:8, cave:true, flat:.06, get look(){ return Object.assign({}, S.SETS.keeper.look); },
  set(X){ const m = X.m = S.SETS.keeper.build(X); X.K = X.mob('threshold-keeper', {s:1.15}); X.w = m.wards.map((p, i) => { const w = X.mob('shellward'); w.at(V3(...p), m.wardFace[i]); return w; }); X.gl = X.lamp(V3(0,4,4), '#8ff0dc', .3, 14); },
  upd(t, X){ X.kp.wake = .35; X.K.at(V3(0,0,0), 0); X.K.seq2([[0,'idle_vigil']], t); X.w.forEach((w, i) => w.seq2([[0,'idle']], t+i)); if (S.SETS.keeper.tick) S.SETS.keeper.tick(t, X); X.gl.intensity = 9*.05; },
  shots:[[0, {eye:[[2.4,1.7,10.4],[1.8,1.8,8.8]], at:[[0,2.6,0],[0,2.8,0]], fov:54, ap:.1, foc:() => V3(0,2.6,0)}]],
  cues:[[1.4,X => X.snd('threshold_keeper/ambient',.6)]]});
}
