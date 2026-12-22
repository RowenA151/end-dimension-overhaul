// What Happened Here, 5: The Last Work. The ground is firm and the First set with it; what is left of them carries stone. A few go down and stand a door.
for (const s of ['sets/blocks','sets/structures','sets/overworld','sets/satellite','sets/city','sets/ancient','creatures/index']) document.write(`<script src="../film/${s}.js"><\/script>`);
{
const {scene, SET, TH, V3, ss, seg, cl, lerp, kf, line, hn} = window.TR, L = window.LORE, S = window;
scene('l05a', {dur:71, air:true, get look(){ return Object.assign({}, S.SETS.city.look); },
  set(X){
    X.m = S.SETS.city.build(X); X.T = X.mob('the-first@mourner'); X.B = ['','@wellkeeper','@gatherer','@mender'].map(r => X.mob('the-first'+r)); X.St = [0,1,2,3,4].map(() => { const A = X.mob(S.STILLED); A.load = v => { const b = A.ready && A.bone('load'); if (b) b.visible = v; }; return A; }); X.D = X.mob('cluster-dragon', {s:1.15}); X.w = X.mob('wild-dragon', {s:1});
    X.N = [L.ender(X), L.ender(X), L.ender(X)]; X.fc = X.lamp(V3(), '#cdbcff', 0, 8); X.gem = X.lamp(V3(), '#e6b8ff', 0, 12); X.hb = new TH.Group(); X.blk('purpur_block', 0, 0, 0, {g:X.hb, s:.5}); X.s.add(X.hb); X.gb = new TH.Group(); X.blk('purpur_block', 0, .5, 0, {g:X.gb}); X.s.add(X.gb); X.lb = new TH.Group(); X.blk('purpur_block', 0, .5, 0, {g:X.lb}); X.s.add(X.lb);
  },
  upd(t, X){
    const k = Math.sin, m = X.m, T = X.T, go = (A, K, f, turn) => L.go(A, K, t, {face:f, turn}, X); X.ct.build = t < 16.6 ? 0 : t < 27.4 ? .62*seg(t,17,27.4) : .62+.38*seg(t,28,37); S.SETS.city.tick(t, X); if (X.ct.set >= 0) X.snd('fx/eye_set', .5, .7);
    // the teller, and those who still build with their own hands
    go(T, t < 16.6 ? [[0,19,0,-1],[4.4,19,0,3.2],[16.6,19,0,3.2]] : [[16.6,17.4,0,20],[71,17.4,0,20]], t < 16.6 ? V3(10,1,12) : V3(4,14,31)); T.seq2([[0,'stretch_walk',.9],[4.4,'consider'],[16.6,'idle_glance'],[22,'listen']], t, .5); T.g.visible = t < 27.6; if (t > 16.6) L.bend(T, {neck:[-.45,0,0]}, 1);
    X.B.forEach((A, i) => { const at = [[14.4,8.4],[15.6,14],[14.2,22],[13.6,28.6]][i]; A.at(V3(at[0],0,at[1]), [-Math.PI/2-.3,-1.9,-1.2,-Math.PI/2][i]); A.seq2(i === 0 && t < 16.6 ? [[4,'offering',.1]] : [[0,['offering','idle_reach','idle_sway','consider'][i]],[5+i,'offering'],[9,['offering','idle_hands','idle_reach','offering'][i],[.55,1,1,1][i]],[18,'idle_reach']], t+i*.7, .6); A.g.visible = t < 27.6; });
    { const A = X.B[0], c = t < 16.6; X.hb.visible = c; if (c){ const h = 1-ss(seg(t,8.4,11)); L.bend(A, {neck:[.35,0,0], hand_right:[.12*k(t*21)*h,0,0], hand_left:[.12*k(t*19+1)*h,0,0]}, 1); if (A.ready){ X.hb.position.copy(A.wpos('hand_right').lerp(A.wpos('hand_left'), .5)).add(V3(k(A.g.rotation.y)*.42,.2,Math.cos(A.g.rotation.y)*.42)); X.hb.rotation.y = A.g.rotation.y; X.hp = X.hb.position.clone(); } } X.hp = X.hp || V3(14,2,8.4); }
    // what the dragons keep: a file of them, one load each
    X.St.forEach((A, i) => { if (t < 28 || t > 61){ if (t > 61 && i === 0){ const u = t-61; if (u < 4.4){ A.at(V3(16.6-.882*Math.max(0,4.4-u)*0,1,12.4+.882*u), 0); A.seq2([[61,'walk_load']], t, .1); A.load(true); } else { A.at(V3(16.6,0,12.4+.882*4.4), 0); A.seq2([[65.4,'lay'],[67.2,'idle']], t, .25); A.load(t < 66.1); } A.g.visible = true; } else if (t > 61 && i < 3){ A.at(V3(13.6-i*1.2,0,20+i*4), i === 1 ? 2.4 : 1.2); A.seq2([[0,i === 1 ? 'idle_load' : 'idle_up']], t+i); A.load(i === 1); A.g.visible = true; } else A.g.visible = false; return; }
      A.g.visible = t < 38.4; const z = 6 + (t-28)*.882 + i*3.4; A.at(V3(15.4,0,z), 0); A.seq2([[0,'walk_load']], t+i*.35); A.load(true); });
    X.lb.visible = t >= 66.1; X.lb.position.set(16.6,0,12.4+.882*4.4+1.05); if (Math.abs(t-66.1) < .02) X.emit('poof', X.lb.position.clone(), {n:8, flat:true, v:[0,.2,0], sp:1.2, r:.5, size:.24, life:.7, col:'#c9a8c9', add:false, op:.4});
    const top = m.ledge[1]-.5; X.D.g.position.set(4,top,4.4); X.D.g.rotation.set(0,1.0,0); X.D.seq2([[0,'perch_wing_stretch'],[31,'perch_roar'],[34.5,'perch_wing_stretch']], t, .5); X.D.g.visible = t > 27.6 && t < 38.4; X.w.fly([-1,-.5,0,.5,1].map(d => { const a = (t+d)*.32; return [t+d, 6+Math.cos(a)*38, 34+k(a*2)*2, 14+k(a)*34]; }), t, {mid:2, bank:1.2}); X.w.seq2([[0,'soar']], t); X.w.g.visible = t > 27.6;
    // one that was one of us. no one tells it to
    const [A, B, C] = X.N, wk = (E, K, q={}) => { const p = line(K, t), v = line(K, t+.1).sub(line(K, t-.1)); v.y = 0; const sp = v.length()/.2; E.at(p, sp > .1 ? Math.atan2(v.x, v.z) : q.yaw ?? E.g.rotation.y); E.st.walk = cl(sp*.42,0,.8); return p; };
    X.N.forEach((E, i) => E.g.visible = t >= 38.4 && t < 61); X.gb.visible = false;
    if (t >= 38.4 && t < 48.6){ wk(A, [[38.4,20.6,0,9],[40.2,20.6,0,9],[45.4,20.6,0,17.4],[48.6,20.6,0,17.4]], {yaw:0}); A.st.carry = t > 39.6 && t < 46.4 ? 'purpur_block' : null; A.st.look = [t < 39.6 || t > 45.8 ? 34 : 4, 0]; A.st.stare = 0; X.gb.visible = t <= 39.6 || t >= 46.4; X.gb.position.set(20.6, 1, t < 42 ? 10 : 18.4); B.at(V3(11.6,0,24), 1); B.st.look = [6,20*k(t*.5)]; C.at(V3(24,0,28), -2.4); C.st.look = [0,-20*k(t*.4)]; }
    else if (t < 61){ A.at(V3(20.6,0,17.4), lerp(.2, 1.02, ss(seg(t,53,55.4)))); A.st.carry = null; A.st.walk = 0; const sh = t > 58.4 ? 1 : 0; A.st.look = [lerp(24, -2, ss(seg(t,51,54))) , lerp(-20, 0, ss(seg(t,53,55)))]; A.st.stare = sh; if (sh){ A.g.position.x += k(t*61)*.02; A.g.position.z += k(t*53)*.02; } B.at(V3(11.6,0,24), 1); C.at(V3(12.4,0,12), 2.6); }
    X.hd = T.ready ? T.wpos('head') : V3(0,3,0); X.fc.position.copy(X.hd).add(V3(k(T.yw)*1.6,.1,Math.cos(T.yw)*1.6)); X.fc.intensity = t < 27 ? 9*.16 : 0; X.ea = A.g.position.clone(); X.gem.position.copy(t < 16.6 ? X.hp.clone().add(V3(1.2,1.2,-.6)) : t > 61 ? V3(19,3,17.6) : X.ea.clone().add(V3(2,2.6,1.6))); X.gem.intensity = 9*(t < 16.6 ? .1 : t > 38.4 ? .12 : 0);
  },
  shots:[
    [0, {eye:[[26,2.6,-3],[25.2,2.6,-1.6]], at:[[13,5,12],[12.4,5.6,13]], fov:58, fi:1.6, ap:.06, foc:X => X.hd}],
    [8, {eye:[X => X.hp.clone().add(V3(-2.2,1,2.1)), X => X.hp.clone().add(V3(-1.8,.8,1.9))], at:[X => X.hp.clone().add(V3(.4,.75,0)), X => X.hp.clone().add(V3(.3,.6,0))], fov:46, ap:.4, foc:X => X.hp}],
    [16.6, {eye:[[24,1.9,17],[23.4,2.3,18.4]], at:[[6,13,30],[6,17,30]], fov:62, ap:.04}],
    [22.4, {eye:[[15,17,40],[14,20,40.6]], at:[[4,17,31],[4,21,31]], fov:56, ap:.05}],
    [27.6, {eye:[[24.6,1.8,25.6],[24.2,2.2,24]], at:[[7,19,7],[7,20,7]], fov:76, ap:.03}],
    [30.6, {eye:[X => V3(17,X.m.ledge[1]+.6,17), X => V3(15.6,X.m.ledge[1]+1,18)], at:[X => V3(4,X.m.ledge[1]+3,4), X => V3(4,X.m.ledge[1]+3.4,4)], fov:56, ap:.05}],
    [33.8, {eye:[[19.4,1.9,20],[19.2,2,21.4]], at:[[15.4,2.2,15],[15.4,2.2,16.6]], fov:50, ap:.2, foc:X => X.St[1].g.position.clone().add(V3(0,1.6,0))}],
    [38.4, {eye:[[26.6,2.5,11],[26.4,2.4,15.6]], at:[[19.6,2,12],[19.6,2,16.6]], fov:50, ap:.14, foc:X => X.ea.clone().add(V3(0,1.8,0))}],
    [48.6, {eye:[[24.4,3.1,20.4],[22.9,3.7,18.9]], at:[[20.6,2.9,17.4],[20.6,3.5,17.4]], fov:44, ap:.3, foc:X => X.ea.clone().add(V3(0,2.7,0))}],
    [61, {eye:[[20.4,2.3,20.4],[19.8,1.9,20.6]], at:[[16,2.1,15],[16.2,1.8,16.4]], fov:50, ap:.2, fo:1, foc:X => X.St[0].g.position.clone().add(V3(0,1.4,0))}]],
  cues:[[1,X => X.snd('the_first/step',.5)],[2.6,X => X.snd('the_first/step',.5)],[10.8,X => X.snd('fx/chain_snap',.3,.5)],[31.2,X => X.snd('cluster_dragon/roar',.8)],...[0,1,2,3,4,5,6,7,8,9].map(i => [28.4+i*1.0, X => X.snd('fx/land',.35,.6)]),[39.6,X => X.snd('fx/eye_set',.6,.6)],[46.4,X => X.snd('fx/eye_set',.7,.55)],[62,X => X.snd('fx/land',.35,.6)],[63.2,X => X.snd('fx/land',.35,.6)],[64.4,X => X.snd('fx/land',.35,.6)],[66.1,X => X.snd('fx/eye_set',.8,.5)]]});

scene('l05b', {dur:30, cave:true, flat:.06, get look(){ return Object.assign({}, S.SETS.ancient.look); },
  set(X){ X.m = S.SETS.ancient.build(X); X.F = ['@mourner','@wayfinder','@elder'].map(r => X.mob('the-first'+r)); X.l = X.lamp(V3(), '#cdbcff', 0, 9); },
  upd(t, X){ const m = X.m, k = Math.sin; X.st.lit = 1; X.an.wake = .7*ss(seg(t,20,23))*(1-ss(seg(t,24,27))); X.F.forEach((A, i) => { const a = m.threes[i], b = m.stop[i], T1 = 13+i*.5; L.go(A, [[0,a[0]+3,a[1],a[2]],[T1,b[0],b[1],b[2]],[30,b[0],b[1],b[2]]], t, {face:V3(13,1,0)}, X); A.seq2([[0,'stretch_walk',.9],[T1,['listen','idle_wayfinder_lantern','idle_elder_rest'][i]]], t+(t < T1 ? i*.6 : 0), .5); L.bend(A, {neck:[-.4,0,0]}, ss(seg(t,14.6,17))); }); S.SETS.ancient.tick(t, X); const A = X.F[0]; X.hd = A.ready ? A.wpos('head') : V3(0,3,0); X.l.position.copy(X.hd).add(V3(1.6,.2,.4)); X.l.intensity = 9*.16; X.fp = A.g.position.clone(); },
  shots:[
    [0, {eye:[[-26,2.8,.4],[-22,3,.5]], at:[[13,7,0],[13,8.6,0]], fov:58, fi:1.4, ap:.05, foc:X => X.fp.clone().add(V3(0,2,0))}],
    [9, {eye:[[-6,2.4,12.4],[-7.2,2.6,11.4]], at:[[-1,2.2,1],[-2.6,2.4,0]], fov:56, ap:.14, foc:X => X.fp.clone().add(V3(0,2,0))}],
    [15, {eye:[[14.4,12.4,.4],[15.2,12.9,.4]], at:[[-8,1.5,0],[-8,2,0]], fov:54, ap:.06, foc:X => X.fp}],
    [21, {eye:[[-11,2.2,-1.6],[-16,3.2,-1.2]], at:[[13,9,0],[13,9.6,0]], fov:62, ap:.04, fo:2}]],
  cues:[...[0,1,2,3,4,5,6].map(i => [1+i*1.8, X => X.snd('the_first/step',.6,.85)]),[20.4,X => X.snd('fx/answer',.7,.4)]]});
}
