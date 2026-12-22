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
    [18, {eye:[[9,1.5,6.2],[12,1.5,6]], at:[[6.4,1.9,.5],[13,1.9,.5]], fov:46, ap:.3, foc:X => X.tp.clone().add(V3(0,1.4,0))}],
    [23.4, {eye:[[24,2.4,-4.6],[24.4,2.2,-4]], at:[[14.6,1.6,.5],[17.4,1.6,.5]], fov:42, ap:.3, foc:X => X.tp.clone().add(V3(0,1.6,0))}],
    [26.8, {eye:[[38.4,3.6,6.4],[37.4,3,5.4]], at:[[28,1.2,0],[30,1.2,0]], fov:44, ap:.2, foc:X => X.tp.clone().add(V3(0,1.6,0))}],
    [31, {eye:[[2,8.5,17],[1,10.5,20]], at:[[-34,6,-36],[-17,-1,-24]], fov:58, ap:.03}],
    [37.4, {eye:[X => X.D[0].g0(-1.6,3.2,-2.6), X => X.D[0].g0(-1,3.3,-2.2)], at:[X => X.D[0].g0(3.6,2.5,3), X => X.D[0].g0(3.6,2.4,3)], fov:52, ap:.2}],
    [42.4, {eye:[[13.4,1.3,3.6],[11.4,1.8,4.2]], at:[[5,2,-6],[5,3.4,-6]], fov:50, ap:.16, foc:X => X.ep}],
    [52.8, {eye:[[.6,2.7,.6],[.2,2.8,.2]], at:[[-3.4,2.7,-2.6],[-3.4,2.9,-2.6]], fov:44, ap:.45, foc:X => X.O[4].g.position.clone().add(V3(0,2.8,0))}],
    [58.6, {eye:[[9.4,1.3,5],[9.8,1.1,5.8]], at:[[4,6,-10],[6,12,-16]], fov:66, ap:.06, foc:X => X.ep}],
    [66, {eye:[X => X.hd.clone().add(V3(-1.7,-.1,-2.7)), X => X.hd.clone().add(V3(-1.5,0,-2.4))], at:[X => X.hd.clone().add(V3(0,.05,0)), X => X.hd.clone().add(V3(0,.1,0))], fov:40, ap:.7, fo:1.6, foc:X => X.hd}]],
  cues:[[.6,X => X.snd('the_first/step',.5)],[2,X => X.snd('the_first/step',.5)],[19,X => X.snd('the_first/step',.6)],[21,X => X.snd('the_first/step',.6)],[24.4,X => X.snd('the_first/step',.6)],[26,X => X.snd('the_first/step',.6)],[28,X => X.snd('the_first/step',.6)],[29.6,X => X.snd('the_first/step',.6)],[40.6,X => X.snd('fx/land',.5,.5)],[41.4,X => X.snd('fx/land',.4,.6)],...[0,1,2,3,4,5].map(i => [42.8+i*1.63+1.2, X => { X.snd('fx/eye_set',.6,.8+i*.05); X.emit('poof', V3(P0.x,i+.4,P0.z), {n:8, flat:true, v:[0,.2,0], sp:1.4, r:1.2, size:.24, life:.7, col:'#cfc9b0', add:false, op:.4}); }]),[59,X => X.snd('fx/crack',1.1,.5)],[61.5,X => X.snd('fx/crack',.7,.42)]]});
// The parts seen close: hands by the egg, nine steps counted out loud, the stand laid by hand, the egg lifted on to it, and what crosses the light.
// how the stretched walk really goes: a leg reaches, lands, and the rest of it arrives. Where the front foot is before the body, by clip time
const REACH = [[0,0],[1,0],[1.05,.06],[1.1,.21],[1.15,.62],[1.2,.98],[1.3,1]], reach = u => { let i = 0; while (i < REACH.length-2 && REACH[i+1][0] < u) i++; const [a,x] = REACH[i], [b,y] = REACH[i+1]; return lerp(x, y, cl((u-a)/(b-a))); };
const V = 1.25, STEP = 1.3/V, gait = u => { const n = Math.floor(u/STEP); return n + reach((u-n*STEP)*V); }; // steps taken after u seconds
const stride = (A, K) => { if (!A.ready) return; for (const s of ['left','right']){ const h = A.bone('thigh_'+s), n = A.bone('shin_'+s), f = A.bone('foot_'+s), a = h.rotation.x, k = a+n.rotation.x, z = 12*Math.sin(a)+11*Math.sin(k), y = 12*Math.cos(a)+11*Math.cos(k), g = Math.atan2(z,y), d = Math.atan2(z*K,y)-g, m = Math.hypot(z*K,y)/Math.hypot(z,y); h.rotation.x += d; f.rotation.x -= d; h.scale.y *= m; f.scale.y /= m; } };
const S0 = 2.2, X0 = 4.4, T0 = 5.5; // the count: length of a step, where it starts, when
scene('l02b', {dur:38, biome:'end_wastes', air:true, look:{...L.old, key:1.2},
  set(X){
    const path = (x0, x1, z0) => { const c = []; for (let x=x0;x<=x1;x++) for (const z of [z0,z0+1]) c.push([x,.02,z, hn(x,z,6) > .7 ? 'cracked_end_stone_bricks' : 'end_stone_bricks']); return c; };
    X.A = L.isle(X, 24, [0,0,0], {seed:5, flat:11, hill:2.4, deep:17, well:[0,0], posts:false, lamp:.36, lampR:14, chorus:[[-13,-9,1.3],[-16,3,1],[8,-17,1.1],[-6,15,1]], cells:() => path(4,23,0)});
    X.C = L.isle(X, 10, [31,0,0], {seed:12, flat:7, hill:1, deep:9, well:[-3,0], posts:false, lamp:.4, lampR:12, cells:() => path(-9,-7,0)});
    X.F = L.field(X, [[-24,.5,-27,10,1],[-37,-.5,8,12],[13,.5,-36,11],[20,-.5,33,11,1],[-56,-8,-60,12,1],[24,-14,-72,15,1],[86,6,-54,11],[-88,10,-84,18,1],[106,-20,-96,20],[-30,22,-120,14],[70,-26,50,9]]);
    X.E = L.egg(X); X.Rf = L.rift(X, 120, {x:10, z:-150, size:360}); X.bm = L.beam(X, 26, -40, 128); X.bm.position.x = 10; X.bm.position.z = -150;
    X.D = X.mob('cluster-dragon', {s:1.7}); X.T = X.mob('the-first@mourner'); X.O = ['wellkeeper','mender','gatherer','wayfinder','elder'].map(r => X.mob('the-first@'+r)); X.up = new TH.DirectionalLight('#bff4ff', 0); X.up.position.set(10,60,-50); X.s.add(X.up); X.fc = X.lamp(V3(), '#cdbcff', 0, 8);
    // a foot leaves a little sculk where it stood
    X.pr = Array.from({length:9}, (_, i) => { const g = new TH.Group(); X.blk('sculk', 0, 0, 0, {g}); g.position.set(X0+S0*(i+1)+.1, .06, .5+(i%2 ? -.16 : .16)); X.s.add(g); return g; });
    // the stand, block by block, bottom course first and each course from its rim inward
    const br = (a,b) => hn(a+P0.x,b+P0.z,4) > .75 ? 'cracked_end_stone_bricks' : 'end_stone_bricks'; X.B = []; [[1,3.3,br],[2,2.3,br],[3,1.5,(a,b) => a && b ? 'end_stone_bricks' : 'chiseled_end_stone_bricks'],[4,.5,() => 'purpur_pillar'],[5,.5,() => 'purpur_pillar'],[6,1.1,() => 'end_stone_bricks']].forEach(([h,R,f]) => { const c = []; for (let a=-3;a<=3;a++) for (let b=-3;b<=3;b++) if (Math.hypot(a,b) < R) c.push([a,b]); c.sort((p,q) => hn(p[0],p[1],h)-hn(q[0],q[1],h)); for (const [a,b] of c){ const g = new TH.Group(); X.blk(f(a,b), 0, 0, 0, {g}); X.s.add(g); X.B.push({g, p:V3(P0.x+a, h-.5, P0.z+b), h}); } });
    X.B.forEach((b, i) => { b.t = b.h < 4 ? 15.6+i*.092 : 0; });
  },
  upd(t, X){
    const T = X.T, O = X.O, k = Math.sin, eg = V3(P0.x,1,P0.z), up = V3(10,0,-150), go = (A, K, f, turn) => L.go(A, K, t, {face:f, turn}, X); X.F.forEach((g, i) => L.drift(g, t, i < 4 ? .1 : 1.5, i+1)); X.C.position.copy(X.C.home);
    const s = t < 5.6 ? 0 : t < 15.4 ? 1 : t < 20.6 ? 2 : t < 26.6 ? 3 : 4, c = ss(seg(t,27.4,33)); X.key.intensity = s === 4 ? 1.2-.8*ss(seg(t,27.2,29)) : 1.2; X.key.position.set(...(s === 1 ? t > 8.9 && t < 12 ? [24,24,-10] : [4,26,24] : [-26,20,14])).add(X.key.target.position);
    X.B.forEach(b => { const u = s < 2 ? 0 : s > 2 ? 1 : b.h > 3 ? 0 : seg(t,b.t,b.t+.42); b.g.visible = u > 0; b.u = u; b.g.position.copy(b.p); b.g.scale.setScalar(1); });
    X.pr.forEach((g, i) => { const u = seg(t, T0+i*STEP+.72, T0+i*STEP+1.5); g.visible = s === 1 && u > 0; g.scale.set((.3+.24*u), .05, (.24+.16*u)); });
    X.E.rotation.set(0,.4,s ? 0 : .16); X.E.position.set(P0.x, s > 2 ? 6.02 : .02, P0.z); X.D.g.visible = false;
    if (s === 0){ // the hand jumps ahead of itself until it is close, and then it is only a hand
      const R = [[T,7.05,-5.7,[[0,.1],[1.5,1],[2.5,1],[3.2,.12],[3.7,.12],[4.6,1]]],[O[0],3.1,-7.1,[[0,0],[1.7,.05],[3,1]]],[O[2],5.3,-8.1,[[0,0],[2.3,.05],[3.8,1]]],[O[1],8.9,-9.2,[[0,.1],[9,.1]]],[O[3],.6,-9.6,[[0,.1],[9,.1]]],[O[4],-3.4,-2.6,[[0,0],[9,0]]]];
      R.forEach(([A,x,z,K], i) => { A.at(V3(x,0,z), Math.atan2(P0.x-x, P0.z-z)); A.seq2([[0,'idle']], t+i*1.3); const w = (o=0) => ss(cl(kf(K.map(q => [q[0],q[1],0,0]), t+o).x)), a = w(), n = Math.floor(t*11), j = (hn(n,i,3)-.5)*(1-cl((a-.35)/.5)), e = hn(n,i,9) > .72 && a < .8 ? w(.55)-a : 0;
        L.bend(A, {torso:[-.26*a,0,0], neck:[-.12*a,0,0], shoulder_right:[.98*(a+e),0,.1], forearm_right:[.12+j*1.1,0,j*.6], hand_right:[j*1.4,j,0]}); if (i === 2) L.bend(A, {shoulder_left:[.9*a,0,-.1]}); }); X.E.glow(.12+.16*ss(seg(t,1.2,2))+.04*k(t*2.4)); }
    else if (s === 1){ const u = cl(t-T0, 0, 9*STEP-.001), n = gait(u); T.at(V3(X0+S0*n, 0, .5), Math.PI/2); T.seq2(t < T0+9*STEP ? [[0,'idle'],[T0,'stretch_walk',V]] : [[T0,'stretch_walk',V],[T0+9*STEP,'idle_glance']], t, t > T0+2 ? .5 : .01); if (t > T0 && t < T0+9*STEP) stride(T, S0/1.2); L.bend(T, {neck:[-.3,0,0]}, .8);
      O.forEach((A, i) => { const [x,z] = [[2.4,-4.6],[4.4,-9.6],[8.6,-7.4],[1.2,-8],[-3.4,-2.6]][i]; A.at(V3(x,0,z), Math.atan2(P0.x-x, P0.z-z)); A.seq2([[0,['idle_reach','consider','listen','idle_sway','idle_elder_rest'][i]]], t+i); }); X.E.glow(.34); }
    else { const ring = s === 4 ? [[2.4,-2.2],[4.6,-.2],[7.3,-.9],[.4,-4.4],[-3.4,-2.6]] : [[1.5,-3.7],[3.4,-10.2],[10.2,-10],[.7,-7.6],[-3.4,-2.6]]; O.forEach((A, i) => { const [x,z] = ring[i]; A.at(V3(x,0,z), Math.atan2(P0.x-x, P0.z-z)); A.seq2([[0,['idle','consider','listen','idle','idle_elder_rest'][i]]], t+i*1.7);
        if (s === 2 && i < 4){ const w = .5+.5*k((t-15.6)*8.54+i*1.57); L.bend(A, {torso:[-.3*w,0,0], shoulder_right:[.5+.75*(1-w),0,.12], shoulder_left:[.5+.75*(1-w),0,-.12]}); }
        if (s === 3 && i < 4) L.bend(A, {neck:[.3,0,0], ...L.armsUp}, ss(seg(t,21.6+i*.3,23+i*.3))*(1-ss(seg(t,24.9+i*.12,25.9+i*.12)))*.86);
        if (s === 4) { A.yw = A.g.rotation.y; } });
      if (s === 2){ X.B.forEach((b, i) => { if (b.u > 0 && b.u < 1){ const A = O[i%4], q = A.ready ? A.wpos('hand_right').lerp(A.wpos('hand_left'), .5) : b.p, e = ss(b.u); b.g.position.copy(q).lerp(b.p, e); b.g.position.y += k(e*Math.PI)*.7; b.g.scale.setScalar(.45+.55*e); } }); }
      // the Mourner has the egg in its arms, goes up the courses with it, and puts it over its head
      const K = [[20.6,8.8,1,-6],[22.2,8.8,1,-6],[22.8,7.2,2,-6]]; if (s === 2) T.at(V3(9.6,0,-3.6), Math.atan2(P0.x-9.6, P0.z+3.6)); else if (s === 3){ const p = line(K,t); p.y = 1+ss(seg(t,22.2,22.5)); T.at(p, -Math.PI/2); } else T.at(V3(9.4,0,-3.4), Math.atan2(P0.x-9.4, P0.z+3.4));
      T.seq2(s === 3 ? [[0,'idle'],[21.6,'stretch_walk',1.35],[22.8,'idle']] : [[0,'idle']], t, .3); const a = s === 2 ? 1.05 : s === 3 ? lerp(1.05, 2.6, ss(seg(t,20.9,22.1))) : 0, off = s === 3 ? ss(seg(t,24.6,25.6)) : 0; if (a) L.bend(T, {shoulder_right:[a,0,.16], shoulder_left:[a,0,-.16], torso:[-.12*seg(t,23,24)*(1-off),0,0], neck:[.35*seg(t,21,22.2),0,0]}, 1-off*.8);
      if (s < 4 && T.ready){ const h = T.wpos('hand_right').lerp(T.wpos('hand_left'), .5), q = h.add(V3(k(T.g.rotation.y)*.35, s === 2 ? -.1 : lerp(-.1,.25,ss(seg(t,21,22.1))), Math.cos(T.g.rotation.y)*.35)); const e = s === 3 ? ss(seg(t,23,24.55)) : 0; X.E.position.copy(q).lerp(V3(P0.x,6.02,P0.z), e); }
      X.E.glow(s === 3 ? .3+.8*ss(seg(t,24.5,24.75))*(1-.6*seg(t,24.75,26.4)) : s === 4 ? .75+.12*k(t*2.2) : .4);
      if (s === 4){ [T,...O].forEach((A, i) => { const w = ss(seg(t,28+i*.16,29.1+i*.16)), y0 = A.g.rotation.y, y1 = Math.atan2(up.x-A.g.position.x, up.z-A.g.position.z); A.g.rotation.y = y0+Math.atan2(Math.sin(y1-y0), Math.cos(y1-y0))*w; L.bend(A, {neck:[.55,0,0]}, w); }); }
    }
    // light, where none has been, and something goes across it
    const sh = Math.exp(-Math.pow((t-33.1)/.75, 2)); X.Rf.open(c > 0 ? .02+c*.48 : 0, 0, .7+.6*c, t); X.bm.set(.62*ss(seg(t,28,31)), t); X.up.intensity = .5*ss(seg(t,27.6,30))*(1-.85*sh); X.look.glow = new TH.Color('#2a2148').lerp(new TH.Color('#4f9fb0'), c*.8); X.look.hor = new TH.Color('#17122a').lerp(new TH.Color('#1c3a4c'), c*.7);
    if (t > 30 && t < 36.4){ const at = u => [7+(u-33.1)*13, 41+k(u*.9), -86-(u-33.1)*3]; X.D.g.visible = true; X.D.fly([-1,-.5,0,.5,1].map(d => [t+d, ...at(t+d)]), t, {mid:3, bank:.3}); X.D.seq2([[0,'fly']], t); }
    X.hd = T.ready ? T.wpos('head') : V3(0,3,0); X.ep = X.E.position.clone().add(V3(0,.5,0)); X.fc.position.copy(X.hd).add(V3(k(T.g.rotation.y)*1.6,.1,Math.cos(T.g.rotation.y)*1.6)); X.fc.intensity = 9*.2; X.tp = T.g.position.clone();
  },
  shots:[
    [0, {eye:[[4,1.35,-1.7],[4.4,1.3,-2.3]], at:[[5.3,1.5,-6],[5.3,1.35,-6]], fov:50, ap:.2, foc:X => X.ep}],
    [5.6, {eye:[[7.6,.62,4.6],[10.6,.62,4.2]], at:[[6,.9,.5],[10.4,.8,.5]], fov:50, ap:.2, foc:X => X.tp}],
    [8.9, {eye:[[20.6,1.5,-2.2],[22,1.4,-2]], at:[[12,1.5,.5],[15.4,1.5,.5]], fov:50, ap:.2, foc:X => X.tp}],
    [12, {eye:[[29,3.7,3.6],[29.4,3.9,3.3]], at:[[19,.9,.4],[20.5,1.1,.4]], fov:46, ap:.12, foc:X => X.tp}],
    [15.4, {eye:[[2.6,3.3,4],[3.2,3.7,3.6]], at:[[5.6,1.7,-6],[5.6,2,-6]], fov:50, ap:.1, foc:X => X.ep}],
    [20.6, {eye:[[3.4,11.6,3.4],[3.8,12.2,1.6]], at:[[6.7,3.9,-6],[5.9,4.7,-6]], fov:42, ap:.12, foc:X => X.ep}],
    [26.6, {eye:[[7.4,9.4,-11.4],[6.9,8.7,-10.4]], at:[[5,3.4,-4.4],[5,4,-4.4]], fov:52, ap:.05, foc:X => X.ep}],
    [30.8, {eye:[[4.6,7.1,-.4],[4.5,7,.5]], at:[[5.3,9,-6],[5.3,9.2,-6]], fov:58, ap:.04, foc:X => X.ep, fo:1.2}]],
  cues:[...[0,1,2,3,4,5,6,7,8].flatMap(i => [[T0+i*STEP+.76, X => { X.snd('the_first/step', 1, .9); X.snd('fx/eye_set', .3+.03*i, .7+i*.05); X.emit('poof', V3(X0+S0*(i+1)+.1,.1,.5), {n:5, flat:true, v:[0,.15,0], sp:.7, r:.3, size:.16, life:.6, col:'#cfc9b0', add:false, op:.4}); }]]),
    ...Array.from({length:13}, (_, i) => [15.9+i*.36, X => { X.snd('fx/eye_set', .45, .75+hn(i,2,2)*.3); }]),[22.45,X => X.snd('the_first/step',.8)],[24.6,X => { X.snd('fx/land',.9,.6); X.emit('poof', V3(P0.x,6.1,P0.z), {n:16, flat:true, v:[0,.2,0], sp:2.4, r:.8, size:.26, life:.9, col:'#cfc9b0', add:false, op:.5}); }],[27.4,X => { X.snd('fx/crack',1.2,.5); X.shake(.35); }],[29.4,X => X.snd('fx/crack',.7,.42)],[32,X => X.snd('fx/whoosh',1,.5)],[32.9,X => X.snd('cluster_dragon/growl',.55,.6)]]});
}
