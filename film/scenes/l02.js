// What Happened Here, 2: The Egg. The ground holds still round it, the lost come back, and nobody can say what laid it.
{
const {scene, SET, TH, V3, ss, seg, cl, lerp, kf, line, hn} = window.TR, W = window.WK, L = window.LORE;
const P0 = V3(5,0,-6);
scene('l02a', {dur:76, biome:'end_wastes', air:true, look:{...L.old, key:1.2},
  set(X){
    const path = (x0, x1, z0) => { const c = []; for (let x=x0;x<=x1;x++) for (const z of [z0,z0+1]) c.push([x,.02,z, hn(x,z,6) > .7 ? 'cracked_end_stone_bricks' : 'end_stone_bricks']); return c; };
    X.A = L.isle(X, 24, [0,0,0], {seed:5, flat:11, hill:2.4, deep:17, well:[0,0], posts:false, lamp:.42, lampR:14, chorus:[[-13,-9,1.3],[-16,3,1],[8,-17,1.1],[-6,15,1]], cells:() => path(4,26,0)});
    X.C = L.isle(X, 10, [33,0,0], {seed:12, flat:7, hill:1, deep:9, well:[0,0], posts:false, lamp:.4, lampR:12, cells:() => path(-8,-3,0)});
    X.F = L.field(X, [[-56,-8,-60,12,1],[24,-14,-72,15,1],[86,6,-54,11],[-88,10,-84,18,1],[106,-20,-96,20],[-30,22,-120,14],[0,-34,-40,7],[-80,-22,20,10],[70,-26,50,9]]);
    // the ones that come back: from far out to a berth round the first stone
    X.D = [[[-90,14,-70],[-24,.5,-27],10,31,1.1],[[-110,-20,50],[-37,-.5,8],12,33,2.2],[[60,18,-110],[13,.5,-36],11,30,0],[[90,-16,70],[20,-.5,33],11,34,2.8]].map(([a,b,R,sd,y], i) => { const g = L.isle(X, R, a, {seed:sd, flat:5, hill:1.4, deep:R, well:[0,0], posts:false, lamp:.45, lampR:12, chorus:[[R*.5|0,-3,.9]]}); g.a = V3(...a); g.b = V3(...b); g.yy = y; g.p = X.mob('the-first', {on:g}); return g; });
    X.S = L.stand(X, P0.x, P0.z); X.E = L.egg(X); X.Rf = L.rift(X, 120, {x:10, z:-150, size:360}); X.bm = L.beam(X, 26, -40, 128); X.bm.position.x = 10; X.bm.position.z = -150;
    X.T = X.mob('the-first@mourner'); X.O = ['wellkeeper','mender','gatherer','wayfinder','elder'].map(r => X.mob('the-first@'+r)); X.fc = X.lamp(V3(), '#cdbcff', 0, 8); X.up = new TH.DirectionalLight('#bff4ff', 0); X.up.position.set(10,60,-50); X.s.add(X.up);
    X.blocks = [0,1,2].map(() => { const g = new TH.Group(); X.blk('end_stone_bricks', 0, 0, 0, {g, s:.8}); X.s.add(g); return g; });
  },
  upd(t, X){
    const T = X.T, O = X.O, k = Math.sin; X.F.forEach((g, i) => L.drift(g, t, 1.6, i+1)); const still = 1-seg(t,8,12); L.drift(X.C, t, .3*still, 2);
    const night = t > 23.4 && t < 26.8 ? .62 : 1; X.key.intensity = 1.2*night; X.key.position.set(...(t > 23.4 && t < 26.8 ? [22,24,18] : t >= 26.8 && t < 31 ? [6,30,-22] : [-26,20,14])).add(X.key.target.position);
    // the egg, where it fell, by the well, and up on its stand
    const b = t < 42.4 ? 0 : seg(t,42.8,52.6); X.S.set(t < 42.4 ? 0 : Math.max(b, .02)); const ey = t < 42.4 ? 0 : X.S.top(b); X.E.position.set(P0.x, ey+.02, P0.z); X.E.rotation.set(0, .4, t < 10 ? .16 : 0); X.E.glow(.34 + .1*k(t*2.2) + (t > 58 ? .2 : 0));
    // who stands where. K is a walk for each; f what it faces
    const go = (A, K, f, turn) => L.go(A, K, t, {face:f, turn}, X), eg = V3(P0.x,1,P0.z), up = V3(10,0,-150);
    if (t < 18){ go(T, [[0,10.4,0,-1.6],[3.2,7.3,0,-4.2],[18,7.3,0,-4.2]], eg); T.seq2([[0,'stretch_walk',.9],[3.1,'idle_reach'],[10.6,'offering']], t, .6); }
    else if (t < 31){ const c = t < 23.4 ? 18 : t < 26.8 ? 23.4 : 26.8, u = (t-c); T.g.position.set(0,0,0); const x0 = c === 18 ? 5 : c === 23.4 ? 13 : 20; T.yw = Math.PI/2; T.at(V3(x0+u*1.5, 0, .5), Math.PI/2); T.seq2([[0,'stretch_walk',1.35]], t); }
    else if (t < 42.4){ go(T, [[31,2.6,0,3.4],[42.4,2.6,0,3.4]], V3(-24,0,-20)); T.seq2([[31,'idle_mourner_vigil']], t); }
    else { go(T, [[42.4,14.6,0,-1],[47,9.4,0,-3.8],[72,9.4,0,-3.8]], t < 60 ? eg : up); T.seq2([[42.4,'stretch_walk',.9],[47,'offering'],[50.4,'idle_mourner_vigil'],[60.4,'idle_glance']], t, .6); }
    const ring = [[2.2,-4.4],[4.2,-9.6],[8.6,-8],[1.4,-8],[-3.4,-2.6]]; O.forEach((A, i) => { const [x,z] = ring[i]; A.g.visible = !(t >= 18 && t < 31) || i > 3;
      if (t < 18) go(A, [[0,x-6+i,0,z-5],[3.4+i*.5,x,0,z],[18,x,0,z]], eg); else if (t < 42.4) go(A, [[31,x,0,z],[42.4,x,0,z]], V3(-20,0,-24)); else { const s = i*1.3, out = [[-9,2],[-6,-13],[15,-14],[-3,-15],[-3.4,-2.6]][i]; if (i > 3) go(A, [[42.4,x,0,z],[72,x,0,z]], t < 53 ? V3(0,0,0) : t < 60 ? eg : up); else go(A, [[42.4,out[0],0,out[1]],[45.4+s*.5,x,0,z],[72,x,0,z]], t < 60+i*.25 ? eg : up); }
      A.seq2(t < 18 ? [[0,'stretch_walk',.9],[3.4+i*.5,['idle_reach','listen','consider','idle_sway','idle_elder_rest'][i]]] : t < 42.4 ? [[0,'idle_glance']] : i > 3 ? [[0,'idle_elder_rest'],[53.4,'consider'],[60.6,'idle_elder_tendrils']] : [[42,'stretch_walk',1],[45.3+i*.65,'offering'],[50+i*.5,'listen'],[60.4+i*.25,'idle_glance']], t, .6);
      if (t > 60) L.bend(A, {neck:[-.5,0,0]}, ss(seg(t,60.4+i*.25,62))); }); if (t > 60) L.bend(T, {neck:[-.5,0,0]}, ss(seg(t,60.6,62)));
    // hands that come before their owners, until they don't: at first the limbs shake loose, near the egg they are quiet
    [T, ...O].forEach((A, i) => { const j = (t < 6 ? 1-seg(t,3.4+i*.3,5.6) : 0)*.35; if (j > 0) L.bend(A, {forearm_right:[k(t*23+i)*j,0,k(t*31)*j], forearm_left:[k(t*27+i*2)*j,0,0], hand_right:[0,k(t*37)*j*2,0]}); });
    X.blocks.forEach((g, i) => { const A = O[i], c = t > 42.4 && t < 45.5+i*.65+1.2 && A.ready; g.visible = !!c; if (c){ const p = A.wpos('hand_right').lerp(A.wpos('hand_left'), .5), u = seg(t,45.5+i*.65,46.6+i*.65); g.position.copy(p).add(V3(k(A.yw)*.6, .2, Math.cos(A.yw)*.6)).lerp(V3(P0.x, X.S.top(b)+.4, P0.z), ss(u)); g.scale.setScalar(1-.9*seg(u,.8,1)); } });
    X.D.forEach((g, i) => { const u = ss(seg(t,30+i*.5,41+i*.3)), m = 1-u; g.position.copy(g.a).lerp(g.b, u); g.position.y += k(t*.7+i)*m*.8; g.rotation.set(k(t*.5+i)*.05*m, g.yy*m, k(t*.4+i)*.05*m); g.updateMatrixWorld(true); const p = g.worldToLocal(V3(0,0,0)); g.g0 = (x,y,z) => { const a = Math.atan2(p.x-2.6, p.z-1.6), c = Math.cos(a), s = Math.sin(a); return g.localToWorld(V3(2.6 + (x-2.6)*c*1 + (z+1)*s, y, 1.6 - (x-2.6)*s + (z+1)*c)); }; g.p.at(V3(2.6,0,1.6), Math.atan2(p.x-2.6, p.z-1.6)); g.p.seq2([[0,'idle_sway'],[37,'idle_reach'],[43,'listen']], t+i*.4); if (i < 3) L.bend(g.p, L.armsUp, t < 39 ? ss(seg(t,33+i,35+i))*(1-ss(seg(t,37.5,39))) : 0); });
    // light, where none has been
    const c = seg(t,59,72); X.Rf.open(c > 0 ? .02+c*.5 : 0, 0, .7+.5*c, t); X.bm.set(.5*ss(seg(t,60,68)), t); X.up.intensity = 1.5*ss(seg(t,59.6,66)); X.look.glow = new TH.Color('#2a2148').lerp(new TH.Color('#4f9fb0'), ss(c)*.8); X.look.hor = new TH.Color('#17122a').lerp(new TH.Color('#1c3a4c'), ss(c)*.7);
    X.tp = T.g.position.clone(); X.hd = T.ready ? T.wpos('head') : V3(0,3,0); X.fc.position.copy(X.hd).add(V3(k(T.yw)*1.6,.1,Math.cos(T.yw)*1.6)); X.fc.intensity = 9*.2; X.ep = X.E.position.clone().add(V3(0,.5,0));
  },
  shots:[
    [0, {eye:[[3.2,.7,-1.4],[2.4,.9,-1.6]], at:[[6,1.3,-5.6],[6,1.4,-5.4]], fov:52, fi:1.8, ap:.35, foc:X => X.ep}],
    [5.6, {eye:[[2.4,2.5,-.6],[2.8,2.2,-1.2]], at:[[6.2,1.5,-5],[6.1,1.3,-5.1]], fov:48, ap:.4, foc:X => X.T.ready ? X.T.wpos('hand_left') : X.ep}],
    [11.4, {eye:[[-9,3.4,8],[-7,3,6.6]], at:[[6,1.2,-3],[8,1.1,-2]], fov:44, ap:.12, foc:X => X.ep}],
    [18, {eye:[[10,.8,4.8],[12.4,.9,4.6]], at:[[7,1.4,.5],[13,1.4,.5]], fov:46, ap:.3, foc:X => X.tp.clone().add(V3(0,1.4,0))}],
    [23.4, {eye:[[24,2.4,-4.6],[24.4,2.2,-4]], at:[[14.6,1.6,.5],[17.4,1.6,.5]], fov:42, ap:.3, foc:X => X.tp.clone().add(V3(0,1.6,0))}],
    [26.8, {eye:[[38.4,3.6,6.4],[37.4,3,5.4]], at:[[28,1.2,0],[30,1.2,0]], fov:44, ap:.2, foc:X => X.tp.clone().add(V3(0,1.6,0))}],
    [31, {eye:[[2,8.5,17],[1,10.5,20]], at:[[-34,6,-36],[-17,-1,-24]], fov:58, ap:.03}],
    [37.4, {eye:[X => X.D[0].g0(-1.6,3.2,-2.6), X => X.D[0].g0(-1,3.3,-2.2)], at:[X => X.D[0].g0(3.6,2.5,3), X => X.D[0].g0(3.6,2.4,3)], fov:52, ap:.2}],
    [42.4, {eye:[[13.4,1.3,3.6],[11.4,1.8,4.2]], at:[[5,2,-6],[5,3.4,-6]], fov:50, ap:.16, foc:X => X.ep}],
    [52.8, {eye:[[.6,2.7,.6],[.2,2.8,.2]], at:[[-3.4,2.7,-2.6],[-3.4,2.9,-2.6]], fov:44, ap:.45, foc:X => X.O[4].g.position.clone().add(V3(0,2.8,0))}],
    [58.6, {eye:[[9.4,1.3,5],[9.8,1.1,5.8]], at:[[4,6,-10],[6,12,-16]], fov:66, ap:.06, foc:X => X.ep}],
    [66, {eye:[X => X.hd.clone().add(V3(-1.7,-.1,-2.7)), X => X.hd.clone().add(V3(-1.5,0,-2.4))], at:[X => X.hd.clone().add(V3(0,.05,0)), X => X.hd.clone().add(V3(0,.1,0))], fov:40, ap:.7, fo:1.6, foc:X => X.hd}]],
  cues:[[.6,X => X.snd('the_first/step',.5)],[2,X => X.snd('the_first/step',.5)],[19,X => X.snd('the_first/step',.6)],[21,X => X.snd('the_first/step',.6)],[24.4,X => X.snd('the_first/step',.6)],[26,X => X.snd('the_first/step',.6)],[28,X => X.snd('the_first/step',.6)],[29.6,X => X.snd('the_first/step',.6)],[40.6,X => X.snd('fx/land',.5,.5)],[41.4,X => X.snd('fx/land',.4,.6)],...[0,1,2,3,4,5].map(i => [42.8+i*1.63+1.2, X => { X.snd('fx/eye_set',.6,.8+i*.05); X.emit('poof', V3(P0.x,i+.4,P0.z), {n:8, flat:true, v:[0,.2,0], sp:1.4, r:1.2, size:.24, life:.7, col:'#cfc9b0', add:false, op:.4}); }]),[59,X => X.snd('fx/crack',1.1,.5)],[61.5,X => X.snd('fx/crack',.7,.42)]]});
}
