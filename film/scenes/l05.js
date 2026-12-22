// What Happened Here, 5: The Last Work. The ground is firm and the First set with it; what is left of them carries stone. A few go down and stand a door.
for (const s of ['sets/blocks','sets/structures','sets/overworld','sets/satellite','sets/city','sets/ancient','creatures/index']) document.write(`<script src="../film/${s}.js"><\/script>`);
{
const {scene, SET, TH, V3, ss, seg, cl, lerp, kf, line, hn} = window.TR, L = window.LORE, S = window;
// a First's hands, `down` and `out` blocks from its shoulders: the elbow bends to fit. w: how far the hands come in
const hold = (A, down, out, w=0, tw=0) => { if (!A.ready) return; const a = .84, b = 1.42, d = cl(Math.hypot(down, out), .7, 2.2), up = Math.atan2(out, down) - Math.acos(cl((a*a+d*d-b*b)/(2*a*d),-1,1)), el = Math.PI - Math.acos(cl((a*a+b*b-d*d)/(2*a*b),-1,1)); for (const [s, q] of [['right',1],['left',-1]]){ const R = A.M.rest, set = (n, x, y, z) => { const g = A.bone(n+s), r = R[n+s].r; g.position.copy(R[n+s].p); g.rotation.set(r.x+x, r.y+y, r.z+z); }; set('shoulder_',0,0,0); set('upper_arm_',up,0,0); set('forearm_',el,0,w*q); set('hand_',tw,0,0); } };
scene('l05a', {dur:71, air:true, get look(){ return Object.assign({}, S.SETS.city.look); },
  set(X){
    X.m = S.SETS.city.build(X); X.T = X.mob('the-first@mourner'); X.B = ['','@wellkeeper','@gatherer','@mender'].map(r => X.mob('the-first'+r)); X.St = [0,1,2,3,4].map(() => { const A = X.mob(S.STILLED); A.load = v => { const b = A.ready && A.bone('load'); if (b) b.visible = v; }; return A; }); X.D = X.mob('cluster-dragon', {s:1.15}); X.w = X.mob('wild-dragon', {s:1});
    X.G = X.mob('the-first@gatherer'); X.K = X.mob('the-first@gatherer'); // the one who changes, and its basket once it has none to carry it
    X.N = [L.ender(X), L.ender(X), L.ender(X)]; X.fc = X.lamp(V3(), '#cdbcff', 0, 8); X.gem = X.lamp(V3(), '#e6b8ff', 0, 12); X.dk = new TH.Mesh(new TH.BoxGeometry(.64,.6,.04), new TH.MeshBasicMaterial({color:'#0a0510'})); X.hb = new TH.Group(); X.blk('purpur_block', 0, 0, 0, {g:X.hb, s:.5}); X.s.add(X.hb); X.gb = new TH.Group(); X.blk('purpur_block', 0, .5, 0, {g:X.gb}); X.s.add(X.gb); X.lb = new TH.Group(); X.blk('purpur_block', 0, .5, 0, {g:X.lb}); X.s.add(X.lb);
  },
  upd(t, X){
    const k = Math.sin, m = X.m, T = X.T, go = (A, K, f, turn) => L.go(A, K, t, {face:f, turn}, X); X.ct.build = t < 16.6 ? 0 : t < 27.4 ? .62*seg(t,17,27.4) : .62+.38*seg(t,28,37); S.SETS.city.tick(t, X); X.dark = t > 61 ? ss(seg(t,68.5,69.35)) : 0; if (X.ct.set >= 0) X.snd('fx/eye_set', .5, .7);
    // the teller, and those who still build with their own hands
    go(T, t < 16.6 ? [[0,19,0,-1],[4.4,19,0,3.2],[16.6,19,0,3.2]] : [[16.6,17.4,0,20],[71,17.4,0,20]], t < 16.6 ? V3(10,1,12) : V3(4,14,31)); T.seq2([[0,'stretch_walk',.9],[4.4,'consider'],[16.6,'idle_glance'],[22,'listen']], t, .5); T.g.visible = t < 27.6; if (t > 16.6) L.bend(T, {neck:[-.45,0,0]}, 1);
    X.B.forEach((A, i) => { const at = [[14.4,8.4],[15.6,14],[14.2,22],[13.6,28.6]][i]; A.at(V3(at[0],0,at[1]), [-Math.PI/2-.3,-1.9,-1.2,-Math.PI/2][i]); A.seq2(i === 0 && t < 16.6 ? [[4,'offering',.1]] : [[0,['offering','idle_reach','idle_sway','consider'][i]],[5+i,'offering'],[9,['offering','idle_hands','idle_reach','offering'][i],[.55,1,1,1][i]],[18,'idle_reach']], t+i*.7, .6); A.g.visible = t < 27.6; });
    { const A = X.B[0], c = t < 16.6; X.hb.visible = c; if (c){ // it lays the block on the stack and the hands come up with the block still in them. it pulls, and they keep the shape of it
      A.at(V3(13.9,0,7), -Math.PI/2); A.pose('idle_sway', t*.6); const h = kf([[8,.5],[8.9,.02],[9.3,.02],[9.75,.4],[10.05,.36],[10.45,0],[10.8,0],[11,.5],[11.6,.62],[13,.66]].map(([a, b]) => [a, b, 0, 0]), t).x, pull = seg(t,10.45,10.78)*(1-seg(t,10.8,10.9)), sh = t > 9.3 ? .012*(t < 10.8 ? .6+pull*2 : 1.2) : 0, own = ss(seg(t,11.1,12.2));
      L.bend(A, {chest:[.12*pull,0,0], neck:[-.3+.1*own,0,.05*own*k(t*3)], head:[-.42+.12*own,0,.16*own]}, 1); hold(A, .36-h+sh*k(t*47), 1.33-.1*pull-.22*own+sh*k(t*39), .2);
      if (A.ready){ const tip = n => { A.g.updateMatrixWorld(true); return A.bone(n).localToWorld(V3(0,-6,0)); }, a = tip('hand_right'), b = tip('hand_left'), p = a.clone().lerp(b, .5); X.dbg = [a.toArray(), b.toArray()].map(v => v.map(q => +q.toFixed(2))); X.hb.scale.setScalar(1.3); X.hb.position.copy(t < 10.8 ? p : V3(12.55,2.325,7)); X.hb.rotation.y = 0; } } X.hp = V3(12.5,2.3,7); }
    // what the dragons keep: a file of them, one load each
    X.St.forEach((A, i) => { if (t < 28 || t > 61){ if (t > 61 && i === 0){ const u = t-61; if (u < 4.4){ A.at(V3(16.6,0,12.4+.882*u), 0); A.seq2([[61,'walk_load']], t, .1); A.load(true); } else { A.at(V3(16.6,0,12.4+.882*4.4), 0); A.seq2([[65.4,'lay'],[67.2,'idle']], t, .25); A.load(t < 66.1); } A.g.visible = true; } else if (t > 61 && i < 3){ A.at(V3(13.6-i*1.2,0,20+i*4), i === 1 ? 2.4 : 1.2); A.seq2([[0,i === 1 ? 'idle_load' : 'idle_up']], t+i); A.load(i === 1); A.g.visible = true; } else A.g.visible = false; return; }
      A.g.visible = t < 38.4; const z = 6 + (t-28)*.882 + i*3.4; A.at(V3(15.4,0,z), 0); A.seq2([[0,'walk_load']], t+i*.35); A.load(true); });
    X.lb.visible = t >= 66.1; X.lb.position.set(16.6,0,12.4+.882*4.4+1.05); if (Math.abs(t-66.1) < .02) X.emit('poof', X.lb.position.clone(), {n:8, flat:true, v:[0,.2,0], sp:1.2, r:.5, size:.24, life:.7, col:'#c9a8c9', add:false, op:.4});
    const top = m.ledge[1]-.5; X.D.g.position.set(4.6,top,4.6); X.D.g.rotation.set(0,1.0,0); X.D.seq2([[0,'perch_wing_stretch'],[34.5,'perch_wing_stretch']], t, .5); { const j = ss(seg(t,31.8,32))*(1-ss(seg(t,33,33.4))), n = -.34*ss(seg(t,30.4,31.7)), q = [n,.0,0]; L.bend(X.D, {neck_1:q, neck_2:q, neck_3:q, neck_4:q, head:[n*.9+.1*j,.05*j*k(t*31),0], jaw:[-.42*j,0,0]}, 1); } X.D.g.visible = t > 27.6 && t < 38.4; X.w.fly([-1,-.5,0,.5,1].map(d => { const a = (t+d)*.32; return [t+d, 6+Math.cos(a)*38, 34+k(a*2)*2, 14+k(a)*34]; }), t, {mid:2, bank:1.2}); X.w.seq2([[0,'soar']], t); X.w.g.visible = t > 27.6;
    // one that was one of us. no one tells it to
    const [A, B, C] = X.N, wk = (E, K, q={}) => { const p = line(K, t), v = line(K, t+.1).sub(line(K, t-.1)); v.y = 0; const sp = v.length()/.2; E.at(p, sp > .1 ? Math.atan2(v.x, v.z) : q.yaw ?? E.g.rotation.y); E.st.walk = cl(sp*.42,0,.8); return p; };
    X.N.forEach((E, i) => E.g.visible = t >= 38.4 && t < 61); X.gb.visible = false; X.G.g.visible = X.K.g.visible = false;
    if (t >= 38.4 && t < 48.6 && X.G.ready && X.K.ready){ const G = X.G, KB = X.K, T0 = 41.5, f = t-T0, was = f < 0 || (f < .62 && [0,1,0,0,1,0,0,0,1,0,0,0,0,1][f*24|0] === 1); // the same walk, the same stone. for a few frames it is both
      const p = L.go(G, [[38.4,20.6,0,8.2],[45.4,20.6,0,18.4]], t, {}, X); G.pose('stretch_walk', t*1.38); L.bend(G, {neck:[-.2,0,0], head:[-.1,0,0]}, 1); hold(G, 1.62+.03*k(t*5), .78, .16); G.g.visible = was; X.was = was; X.hb.visible = was; X.hb.scale.setScalar(1); X.hb.position.copy(p).add(V3(Math.sin(G.yw)*.72, .98, Math.cos(G.yw)*.72)); X.hb.rotation.y = G.yw;
      if (!KB.only){ KB.only = true; const keep = KB.bone('role_gatherer_0'); KB.g.traverse(m => { if (m.isMesh){ let q = m, y = false; while (q){ if (q === keep) y = true; q = q.parent; } m.visible = y; if (y) KB.strap = m; } }); KB.strap.visible = false; }
      KB.pose('idle', 0); const at = line([[38.4,20.6,0,8.2],[45.4,20.6,0,18.4]], T0), d = Math.max(0,f), y = -Math.min(1.98, 7*d*d) + (f > .53 ? .12*Math.max(0, Math.sin((f-.53)*14))*Math.exp(-(f-.53)*9) : 0); KB.at(V3(at.x, y, at.z), 0); KB.g.visible = f >= 0; if (Math.abs(f-.54) < .022) X.emit('poof', V3(at.x,.1,at.z-.35), {n:6, flat:true, v:[0,.2,0], sp:.9, r:.3, size:.2, life:.6, col:'#d8d0c0', add:false, op:.4}); if (f >= 0 && f < .7) X.pour('chg', 60, n => X.emit('portal', p.clone().add(V3(0,1.5,0)), {n, r:1.1, v:[0,.2,0], sp:.5, size:.13, life:.7, col:'#c08cff'})); }
    if (t >= 38.4 && t < 48.6){ wk(A, [[38.4,20.6,0,8.2],[45.4,20.6,0,18.4],[48.6,20.6,0,18.4]], {yaw:0}); A.st.carry = t < 46 ? 'purpur_block' : null; A.st.look = [t > 45.4 ? 34 : 4, 0]; A.st.stare = 0; if (X.G.ready) A.g.visible = !X.was; X.gb.visible = t >= 46; X.gb.position.set(20.6, 0, 19.5); B.at(V3(11.6,0,24), 1); B.st.look = [6,20*k(t*.5)]; C.at(V3(24,0,28), -2.4); C.st.look = [0,-20*k(t*.4)]; }
    else if (t < 61){ // it stands over the stone it put down. it feels us look. it is not there, and then it is here
      X.gb.visible = true; X.gb.position.set(20.6,0,19.5); const near = t >= 54.2, gone = t >= 53.3 && !near, E0 = V3(23.5,2.2,21.4), P0 = V3(20.6,0,18.4), yw0 = Math.atan2(E0.x-P0.x, E0.z-P0.z), sh = t > 51.9 ? 1 : 0, tn = ss(seg(t,50.5,50.8)), bd = ss(seg(t,51,51.7)); A.st.carry = null; A.st.walk = 0;
      A.g.visible = !gone; A.at(near ? E0.clone().add(V3(-Math.sin(yw0)*1.35,-2.72,-Math.cos(yw0)*1.35)) : P0, near ? yw0 : lerp(-.15, yw0, bd)); A.st.look = near ? [0,0] : [lerp(30, -2, tn), lerp(-6, -(yw0+.15)*57.3, tn)*(1-bd)]; A.st.stare = sh; if (sh){ A.g.position.x += k(t*61)*.022; A.g.position.z += k(t*53)*.022; } X.gz = near; X.dk.visible = near; if (!X.dk.parent){ A.g.add(X.dk); X.dk.position.set(0,2.5,-.1); }
      for (const T1 of [53.3, 54.2]) if (Math.abs(t-T1) < .022) X.emit('portal', T1 < 54 ? P0.clone().add(V3(0,1.4,0)) : A.g.position.clone().add(V3(0,2,0)), {n:T1 < 54 ? 46 : 26, r:.9, v:[0,.2,0], sp:1.4, size:.15, life:.8, col:'#c08cff'}); B.at(V3(11.6,0,24), 1); C.at(V3(9,0,16.5), 2.6); }
    X.hd = T.ready ? T.wpos('head') : V3(0,3,0); X.fc.position.copy(X.hd).add(V3(k(T.yw)*1.6,.1,Math.cos(T.yw)*1.6)); X.fc.intensity = t < 27 ? 9*.16 : 0; X.ea = A.g.position.clone(); X.gem.position.copy(t < 16.6 ? X.hp.clone().add(V3(1.2,1.2,-.6)) : t > 61 ? V3(19,3,17.6) : X.ea.clone().add(V3(1.6,3,2.6))); X.gem.intensity = 9*(t < 16.6 ? .1 : t > 38.4 ? .12 : 0);
  },
  shots:[
    [0, {eye:[[26,2.6,-3],[25.2,2.6,-1.6]], at:[[13,5,12],[12.4,5.6,13]], fov:58, fi:1.6, ap:.06, foc:X => X.hd}],
    [8, {eye:[[10.7,3.35,10],[11,3.2,9.6]], at:[[13.1,2.72,7],[13.05,2.75,7]], fov:44, ap:.4, foc:X => X.hp}],
    [16.6, {eye:[[24,1.9,17],[23.4,2.3,18.4]], at:[[6,13,30],[6,17,30]], fov:62, ap:.04}],
    [22.4, {eye:[[15,17,40],[14,20,40.6]], at:[[4,17,31],[4,21,31]], fov:56, ap:.05}],
    [27.6, {eye:[[24.6,1.8,25.6],[24.2,2.2,24]], at:[[7,19,7],[7,20,7]], fov:76, ap:.03}],
    [30.6, {eye:[X => V3(1.6,X.m.ledge[1]+9.4,11.4), X => V3(2.6,X.m.ledge[1]+9,11.8)], at:[X => V3(9.6,X.m.ledge[1]-1.2,8.4), X => V3(10.4,X.m.ledge[1]-2.8,9)], fov:62, ap:.05}],
    [33.8, {eye:[[19.4,1.9,20],[19.2,2,21.4]], at:[[15.4,2.2,15],[15.4,2.2,16.6]], fov:50, ap:.2, foc:X => X.St[1].g.position.clone().add(V3(0,1.6,0))}],
    [38.4, {eye:[[24.2,2.9,4.4],[26,2.1,16]], at:[[20.2,1.9,9.4],[20,1.7,17.2]], fov:50, ap:.14, foc:X => X.ea.clone().add(V3(0,1.8,0))}],
    [48.6, {eye:[[23.7,2.25,21.6],[23.5,2.2,21.4]], at:[[20.8,2.2,18.4],[20.8,2.2,18.4]], fov:46, ap:.3, foc:X => X.gz ? X.ea.clone().add(V3(.25,2.5,.3)) : X.ea.clone().add(V3(0,2.4,0))}],
    [61, {eye:[[20.4,1.7,19.8],[19.6,1.6,20]], at:[[16.2,1.7,14.4],[16.6,1.35,16.8]], fov:46, ap:.2, foc:X => X.St[0].g.position.clone().add(V3(0,1.4,0))}]],
  cues:[[1,X => X.snd('the_first/step',.5)],[2.6,X => X.snd('the_first/step',.5)],[8.9,X => X.snd('fx/eye_set',.5,.6)],[10.45,X => X.snd('fx/eye_set',.6,.55)],[10.8,X => X.snd('fx/snap',.3,.5)],[31.9,X => X.snd('cluster_dragon/roar',.8)],...[0,1,2,3,4,5,6,7,8,9].map(i => [28.4+i*1.0, X => X.snd('fx/land',.35,.6)]),[39,X => X.snd('the_first/step',.5)],[40.2,X => X.snd('the_first/step',.5)],[41.5,X => X.snd('fx/pearl',.6,.55)],[42.04,X => X.snd('fx/land',.3,1)],[46,X => X.snd('fx/eye_set',.7,.55)],[51.9,X => X.snd('fx/crack',.35,.6)],[53.3,X => X.snd('fx/pearl',.8,.7)],[54.2,X => X.snd('fx/pearl',1,.5)],[54.2,X => X.snd('fx/crack',.7,.5)],[62,X => X.snd('fx/land',.35,.6)],[63.2,X => X.snd('fx/land',.35,.6)],[64.4,X => X.snd('fx/land',.35,.6)],[66.1,X => X.snd('fx/eye_set',.8,.5)]]});

scene('l05b', {dur:30, cave:true, flat:.06, get look(){ return Object.assign({}, S.SETS.ancient.look); },
  set(X){ X.m = S.SETS.ancient.build(X); X.F = ['@mourner','@wayfinder','@elder'].map(r => X.mob('the-first'+r)); X.l = X.lamp(V3(), '#cdbcff', 0, 9); },
  upd(t, X){ const m = X.m, k = Math.sin; X.st.lit = ss(seg(t,11.2,12.6)); X.an.wake = .7*ss(seg(t,20,23))*(1-ss(seg(t,24,27))); X.F.forEach((A, i) => { const a = m.threes[i], b = m.stop[i], T1 = 13+i*.5, door = i === 1 && t >= 9 && t < 15; if (door){ L.go(A, [[9,-6.3,0,2],[11,-3.9,0,5],[15,-3.9,0,5]], t, {face:V3(-.5,0,8.5), turn:5}, X); A.seq2([[0,'stretch_walk',1.3],[11,'offering',1,.5]], t, .4); return; } L.go(A, [[0,a[0]+3,a[1],a[2]],[T1,b[0],b[1],b[2]],[30,b[0],b[1],b[2]]], t, {face:V3(13,1,0)}, X); A.seq2([[0,'stretch_walk',.9],[T1,['listen','idle_wayfinder_lantern','idle_elder_rest'][i]]], t+(t < T1 ? i*.6 : 0), .5); L.bend(A, {neck:[-.4,0,0]}, ss(seg(t,14.6,17))); }); S.SETS.ancient.tick(t, X); const A = X.F[0]; X.hd = A.ready ? A.wpos('head') : V3(0,3,0); X.l.position.copy(X.hd).add(V3(1.6,.2,.4)); X.l.intensity = 9*.16; X.fp = A.g.position.clone(); },
  shots:[
    [0, {eye:[[-26,2.8,.4],[-22,3,.5]], at:[[13,7,0],[13,8.6,0]], fov:58, fi:1.4, ap:.05, foc:X => X.fp.clone().add(V3(0,2,0))}],
    [9, {eye:[[-6,2.4,12.4],[-7.2,2.6,11.4]], at:[[-1,2.2,1],[-2.6,2.4,0]], fov:56, ap:.14, foc:() => V3(-3.4,2,5.4)}],
    [15, {eye:[[14.4,12.4,.4],[15.2,12.9,.4]], at:[[-8,1.5,0],[-8,2,0]], fov:54, ap:.06, foc:X => X.fp}],
    [21, {eye:[[-11,2.2,-1.6],[-16,3.2,-1.2]], at:[[13,9,0],[13,9.6,0]], fov:62, ap:.04, fo:2}]],
  cues:[...[0,1,2,3,4,5,6].map(i => [1+i*1.8, X => X.snd('the_first/step',.6,.85)]),[11.5,X => X.snd('fx/eye_set',.8,.5)],[11.8,X => X.snd('fx/portal',.5,.6)],[20.4,X => X.snd('fx/answer',.7,.4)]]});

// what else the dragons made of them: a thing to carry, and a thing to see by
scene('l05c', {dur:12, air:true, get look(){ return Object.assign({}, S.SETS.city.look); },
  set(X){ X.m = S.SETS.city.build(X); X.Y = X.mob(S.YOKED); X.T = X.mob('the-first@mourner'); X.G = X.mob('the-first@gatherer'); X.St = [0,1].map(() => X.mob(S.STILLED)); X.D = X.mob('cluster-dragon', {s:1.15}); X.fc = X.lamp(V3(), '#cdbcff', 0, 8); X.gem = X.lamp(V3(), '#e6b8ff', 0, 12); },
  upd(t, X){ const k = Math.sin, sp = .98, Y = X.Y, T = X.T, up = ss(seg(t,8.4,9.6)); X.ct.build = .9; S.SETS.city.tick(t, X);
    const z = t < 7.6 ? 4 + t*sp : 4 + 7.6*sp; Y.at(V3(17.4,0,z), 0); Y.seq2([[0,'walk'],[7.6,'idle'],[8.3,'idle_hitch']], t, .45);
    // the teller waits by the lane. the big head goes past, comes round to it, and the chain says no
    T.at(V3(20.6,0,13.6), -Math.PI/2 - .35 + .2*ss(seg(t,5,7))); T.seq2([[0,'listen'],[6.6,'offering',.5]], t, .8); T.g.visible = t >= 5.58; L.bend(T, {neck:[.18,0,0], head:[.2,0,0]}, ss(seg(t,4,6)));
    if (Y.ready) L.bend(Y, {neck:[-.05*up,.42*ss(seg(t,6.4,8)),0], head:[-.1*up,.34*ss(seg(t,6.6,8.2)),.06*k(t*1.3)]}, 1);
    X.G.at(V3(13.4,0,20), 2.2); X.G.seq2([[0,'idle_hands']], t); X.St.forEach((A, i) => { A.at(V3(12.2,0,-4+t*.882+i*3.6), 0); A.seq2([[0,'walk_load']], t+i*.4); });
    X.D.g.position.set(4.6, X.m.ledge[1]-.5, 4.6); X.D.g.rotation.set(0,1.0,0); X.D.seq2([[0,'perch_idle']], t);
    for (const T0 of [0,1,2,3,4,5,6,7,8].map(i => .42+i*.85)) if (T0 < 7.5 && Math.abs(t-T0) < .022) X.emit('poof', V3(17.4+(Math.round(T0/.85)%2 ? .7 : -.7), .1, z+1.2), {n:7, flat:true, v:[0,.2,0], sp:1, r:.4, size:.26, life:.8, col:'#d8d0c0', add:false, op:.35});
    X.hd = Y.ready ? Y.wpos('head') : V3(17,2,z+2); X.fc.position.copy(X.hd).add(V3(1.6,.6,1.8)); X.fc.intensity = 9*.12; X.gem.position.set(21,3.4,9); X.gem.intensity = 9*.1; },
  shots:[
    [0, {eye:[[18.9,.7,13.4],[19.3,.8,14]], at:[[17.2,1.8,7],[17.4,1.9,10]], fov:48, ap:.18, foc:X => X.hd}],
    [5.6, {eye:[[18.3,1.9,18.2],[18.5,1.8,17.6]], at:[[18.7,1.85,12.6],[18.8,1.85,12.8]], fov:46, ap:.25, foc:X => X.hd}]],
  cues:[...[0,1,2,3,4,5,6,7,8].map(i => [.42+i*.85, X => X.snd('yoked/step',.8)]).filter(c => c[0] < 7.5), [3.2,X => X.snd('yoked/ambient',.8)], [7.7,X => X.snd('stilled/chain',.8)], [9.4,X => X.snd('yoked/ambient',.7,.9)]]});

scene('l05d', {dur:12, cave:true, flat:.05, look:{top:'#07040c', hor:'#120a1e', low:'#040208', glow:'#2a1a44', hemi:.035, hemiSky:'#8a7ac0', hemiGnd:'#241a36', key:.03, keyCol:'#b8a8ff', keyAt:[10,14,6], rim:.12, rimCol:'#b48aff', rimAt:[-8,6,-8], shadow:14, far:60, fog:[10,46], stars:0, neb:0, shaft:'#000000', ex:1.1, bloom:.3, motes:60, moteR:5, moteH:4, moteCol:'#e8dcff', moteSize:.03, ap:.3},
  set(X){ // a room high in a tower: purpur, a barred window, nothing in it to light
    for (let x=-5;x<=5;x++) for (let z=-5;z<=5;z++){ X.put(x,0,z,(x+z)%5 === 0 ? 'end_stone_bricks' : 'purpur_block'); X.put(x,6,z,'purpur_block'); }
    for (let a=-5;a<=5;a++) for (let y=1;y<=5;y++) for (const [x, z] of [[a,-5],[-5,a],[5,a]]) X.put(x,y,z, Math.abs(a) === 5 || Math.abs(a) === 2 ? 'purpur_pillar' : y === 1 ? 'end_stone_bricks' : 'purpur_block');
    for (const [x, y] of [[0,3],[0,4]]) X.put(x,y,-5,'magenta_stained_glass'); for (const [x, y, z, b] of [[-4,1,-4,'purpur_block'],[-4,2,-4,'purpur_block'],[-3,1,-4,'purpur_slab'],[4,1,-3,'purpur_block']]) X.put(x,y,z,b);
    X.K = X.mob(S.WICK); X.T = X.mob('the-first@mourner'); X.f = X.lamp(V3(0,1.2,0), '#fff0e2', .3, 6); X.p = X.lamp(V3(), '#fff0e2', .14, 4.5); X.w = X.lamp(V3(0,3.6,-3.6), '#c890ff', .05, 6); },
  upd(t, X){ const k = Math.sin, K = X.K, T = X.T, fl = 1 + .07*k(t*11) + .05*k(t*17.3) + .04*k(t*29);
    // it taps the latch from the inside. something comes in, and it holds up its light for it
    K.at(V3(0,0,-1.4), .25*ss(seg(t,6.4,7.2))); K.seq2([[0,'idle_tend'],[5.6,'idle'],[6.6,'idle_flame']], t, .5); T.g.visible = t > 5; const s = ss(seg(t,5.4,8.6)); T.at(V3(2.6,0,3.6-1.9*s), Math.PI+.62); T.seq2([[0,'stretch_walk',.8],[8.6,'offering',.6]], t, .7); L.bend(T, {neck:[.24,0,0], head:[.24,0,0]}, ss(seg(t,7,8.8)));
    X.hd = K.ready ? K.wpos('head') : V3(0,1.6,-1.4); X.fw = K.ready ? K.wpos('flame') : V3(0,1.1,-1.4); X.f.position.copy(X.fw).add(V3(.1,.05,.5)); X.f.intensity = 9*.13*fl; if (K.ready) X.p.position.copy(K.wpos('lamp_2')).add(V3(0,-.1,.35)); X.p.intensity = 9*.08*fl; },
  shots:[
    [0, {eye:[[1.5,1.25,2.2],[1.1,1.2,1.5]], at:[[0,1.12,-1.4],[0,1.15,-1.4]], fov:46, ap:.3, foc:X => X.fw}],
    [5.6, {eye:[[-2.7,1.4,2.7],[-2.4,1.5,2.4]], at:[[.9,1.5,-.4],[1,1.6,-.2]], fov:54, ap:.12, foc:X => X.hd}]],
  cues:[[2.2,X => X.snd('fx/snap',.3,1.3)],[2.8,X => X.snd('fx/snap',.3,1.2)],[3.4,X => X.snd('fx/snap',.35,1.1)],[6,X => X.snd('the_first/step',.6,.9)],[7.4,X => X.snd('the_first/step',.6,.9)],[.6,X => X.snd('wick/ambient',.6)],[7,X => X.snd('stilled/chain',.4,1.2)],[8.8,X => X.snd('wick/ambient',.6,.95)]]});
}
