// What Happened Here, 1: Loose Ground. The End before the dragons. A path that will not stay, a stone that leaves, a thing that falls.
{
const {scene, SET, TH, V3, ss, seg, cl, lerp, kf, line, hn} = window.TR, W = window.WK, L = window.LORE;
scene('l01a', {dur:76, biome:'end_wastes', air:true, look:{...L.old},
  set(X){
    X.A = L.isle(X, 24, [0,0,0], {seed:5, flat:9, hill:2.4, deep:17, well:[0,0], posts:false, lamp:.42, lampR:14, chorus:[[-13,-9,1.3],[-16,3,1],[8,-15,1.1],[-6,15,1]], cells:() => { const c = []; for (let x=4;x<=22;x++) for (const z of [0,1]) if (hn(x,z,3) > .1) c.push([x, .02, z, hn(x,z,6) > .7 ? 'cracked_end_stone_bricks' : 'end_stone_bricks']); return c; }});
    X.B = L.isle(X, 9, [38,0,1], {seed:9, flat:5, hill:1, deep:9, well:[3,0], posts:false, lamp:.4, lampR:12, cells:() => { const c = []; for (let x=-8;x<=-1;x++) for (const z of [-1,0]) c.push([x,.02,z,'end_stone_bricks']); return c; }});
    X.F = L.field(X, [[-46,-8,-50,12,1],[14,-14,-62,15,1],[66,6,-44,11],[-78,10,-84,18,1],[96,-20,-96,20],[-30,22,-110,14],[44,18,-120,16],[0,-30,-40,7],[-60,-22,10,10],[60,-24,30,9],[20,-20,52,10],[120,14,-20,14]]);
    // the bricks that crossed the gap
    X.br = []; for (let i=0;i<10;i++) for (const z of [0,1]){ const g = new TH.Group(); X.blk('end_stone_bricks', 0, 0, 0, {g}); X.s.add(g); X.br.push({g, x:22.6+i, z, t:26.4+Math.abs(i-5)*.35+hn(i,z,2)*1.6+(i<5?.5:0), w:V3(hn(i,z,4)-.5, 0, hn(i,z,5)-.5)}); }
    X.T = X.mob('the-first@mourner'); X.R = X.mob('the-first', {on:X.B}); X.U = X.mob('the-first@wellkeeper'); X.J = L.jar(X, X.T); X.M = [0,1,2,3].map(() => X.mob('void-mote', {s:.8}));
    X.E = L.egg(X); X.tl = X.lamp(V3(), '#d9b4ff', 0, 40); X.fc = X.lamp(V3(), '#cdbcff', 0, 8);
  },
  upd(t, X){
    const T = X.T, R = X.R; L.drift(X.A, t, .25, 0); X.A.position.y = 0; X.A.rotation.set(0,0,0); X.A.position.set(0,0,0); X.F.forEach((g, i) => L.drift(g, t, 1.6, i+1));
    // the next stone swings, then goes
    const go = seg(t,34,60), away = go*go; L.drift(X.B, t, .22+.4*seg(t,24,32), 3); X.B.position.x += 26*away + 1.6*ss(seg(t,25,31)); X.B.position.z -= 34*away; X.B.position.y += 5*away; X.B.rotation.y += .5*away;
    X.br.forEach(b => { const u = Math.max(0, t-b.t); b.g.position.set(b.x, -.5+.02 - 6*u*u, b.z); b.g.rotation.set(b.w.x*u*4, u*b.w.z*3, b.w.z*u*4); b.g.visible = u < 4; });
    // the teller: at the well, then along the path with the jar, then looking out
    { const h = X.hemi = X.hemi || X.s.children.find(q => q.isHemisphereLight), far = t < 8.6; h.intensity = far ? .75 : L.old.hemi; h.groundColor.set(far ? '#8a74c8' : L.old.hemiGnd); } // from far off the undersides need light, or they read as holes
    L.go(T, [[0,-2.8,0,1.6],[25,-2.8,0,1.6],[27,2.6,0,3],[33,12,0,.8],[37.5,19.6,0,.5],[72,19.6,0,.5]], t, {face:t < 25 ? V3(0,1,0) : t < 60.4 ? X.B.position : V3(5,0,-6), turn:t > 60 ? 3 : 2}, X);
    T.seq2([[0,'idle_mourner_vigil'],[25,'stretch_walk',1.15],[37.5,'consider'],[44,'idle_mourner_vigil'],[60.6,'idle_glance']], t, .7);
    L.bend(T, {upper_arm_right:[.55,0,-.22], upper_arm_left:[.55,0,.22], forearm_right:[1.0,0,0], forearm_left:[1.0,0,0]}, ss(seg(t,36.8,38.6))); if (t > 25) X.J.hold(); else X.J.visible = false;
    // the one that rises from the well, and the one that leaves
    const rise = seg(t,16.4,20.5); X.U.g.visible = t > 16.2 && t < 40; X.U.at(V3(0, lerp(-3.4, 1, ss(rise)), 0), .6); X.U.fade(cl(rise*1.4)); X.U.seq2([[0,'idle_halo'],[17,'phase_in',.3],[19.4,'idle_reach']], t, .6);
    if (t > 25) X.U.at(line([[25,0,1,0],[28,-3,0,-3],[40,-3,0,-3]], t), -1.2);
    R.at(V3(-3.4,0,.5), -Math.PI/2); R.seq2([[0,'idle_sway'],[38.6,'idle']], t, .6); L.bend(R, L.armsUp, ss(seg(t,40.2,42.2)));
    X.M.forEach((m, i) => { const a = t*.3+i*1.6, r = 3+i*.5; m.at(V3(Math.cos(a)*r, 2.3+i*.5+Math.sin(t+i)*.3, Math.sin(a)*r), -a); m.seq2([[0,'drift']], t+i); });
    X.pour('w', 6+20*seg(t,15,17)*(1-seg(t,20,23)), n => X.emit('portal', V3(0,1.5,0), {n, r:.7, flat:true, v:[0,.7,0], sp:.25, size:.13, life:1.5, col:'#c9a4ff'})); X.A.lamp.intensity = 9*(.42+.5*seg(t,15.4,18)*(1-seg(t,20,24)))*(1+.07*Math.sin(t*1.9));
    // what falls
    const f = seg(t,59,60.4), E0 = V3(26,64,-40), E1 = V3(5,.02,-6); X.E.visible = t > 59; X.E.position.copy(E0).lerp(E1, f*f*.4+f*.6); if (t < 60.4) X.E.rotation.set(t*7,0,t*5); else X.E.rotation.set(0,.4,.16); X.E.glow(t > 59 ? .5+.8*Math.exp(-Math.max(0,t-60.4)*1.5)+.12*Math.sin(t*2.4) : 0);
    X.tl.position.copy(X.E.position); X.tl.intensity = t > 59 && t < 60.4 ? 9*.6 : 9*.7*Math.exp(-Math.max(0,t-60.4)*2.4)*(t > 59 ? 1 : 0); if (t > 59 && t < 60.4) X.pour('tr', 110, n => X.emit('dragon_breath', X.E.position, {n, r:.3, v:[0,0,0], sp:.6, size:.8, life:1.1, col:'#d8a4ff', op:.7}));
    X.tp = T.g.position.clone(); X.hd = T.ready ? T.wpos('head') : V3(0,3.4,0); X.fc.position.copy(X.hd).add(V3(Math.sin(T.yw)*1.6, .1, Math.cos(T.yw)*1.6)); X.dbg = [X.J.position.toArray(), T.g.position.toArray(), T.yw, T.ready && T.wpos('hand_right').toArray(), T.ready && T.wpos('hand_left').toArray()]; X.fc.intensity = 9*(t < 25 ? .2 : .3); X.hr = X.B.localToWorld(V3(-3.4,2.6,.5)); X.sn = X.J.position.clone();
  },
  shots:[
    [0, {eye:[[-58,17,64],[-47,13,55]], at:[[4,0,-12],[6,0,-10]], fov:46, fi:2.6, ap:.02}],
    [8.6, {eye:[[-8,1.1,10.4],[-6.4,1.5,8.8]], at:[[-1,2.3,0],[-1.2,2.3,0]], fov:42, ap:.35, foc:X => X.tp.clone().add(V3(0,2,0))}],
    [15.2, {eye:[[.9,2.2,7.4],[.7,2.9,6.4]], at:[[-.9,1.9,0],[-.6,3,0]], fov:44, ap:.4, foc:() => V3(0,2,0)}],
    [21.8, {eye:[[7,2.6,5.4],[12,3.6,6.6]], at:[[19,-.2,.5],[29,-.5,.5]], fov:46, ap:.15}],
    [28.6, {eye:[[27.6,.9,-13],[25.4,1.6,-11.4]], at:[[24.6,-.8,.4],[21.6,1.4,.4]], fov:44, ap:.12, foc:X => X.tp.clone().add(V3(0,1.6,0))}],
    [35.6, {eye:[[15.6,3.5,3],[16.4,3.6,2.7]], at:[X => X.hr.clone().add(V3(0,-.4,0)), X => X.hr.clone().add(V3(0,-.4,0))], fov:40, ap:.3, foc:X => X.hr}],
    [40, {eye:[X => X.hr.clone().add(V3(-7.6,.2,3.4)), X => X.hr.clone().add(V3(-9.4,.6,4.2))], at:[X => X.hr.clone().add(V3(0,.5,0)), X => X.hr.clone().add(V3(0,.5,0))], fov:40, ap:.35, foc:X => X.hr}],
    [45.6, {eye:[[14.4,5,7],[13,5.4,8]], at:[[30,1.6,-6],[34,2.4,-10]], fov:44, ap:.1, foc:X => X.tp.clone().add(V3(0,2.4,0))}],
    [51.6, {eye:[X => X.tp.clone().add(V3(3.9,2.5,-1.9)), X => X.tp.clone().add(V3(3.4,2.7,-1.6))], at:[X => X.tp.clone().add(V3(0,2.1,0)), X => X.tp.clone().add(V3(0,2.5,0))], fov:42, ap:.6, foc:X => X.sn}],
    [57.4, {eye:[[22.6,2.2,8],[22.2,2.4,7.4]], at:[[15,4.4,-3],[12,2.6,-3]], fov:54, ap:.08, foc:X => X.tp.clone().add(V3(0,2,0))}],
    [63, {eye:[[1.6,.85,-8.6],[2.4,.8,-8]], at:[[6,1.1,-5],[6.6,1.3,-4.6]], fov:42, ap:.5, foc:() => V3(5,.6,-6), fo:1.8}]],
  cues:[[16.6,X => X.snd('the_first/arrive',.6,.85)],[26.8,X => X.snd('fx/crack',.5,.9)],[28.2,X => X.snd('fx/crack',.35,1.2)],[34.4,X => X.snd('fx/crack',.5,.6)],[59,X => X.snd('fx/fall',.8,.8)],[60.4,X => { X.snd('fx/land',1.1,.7); X.shake(1.3); X.bits('end_stone', V3(5,.2,-6), 26, {sp:6, up:5}); X.emit('poof', V3(5,.2,-6), {n:34, flat:true, v:[0,.5,0], sp:4, r:.5, size:.7, life:1.4, col:'#d8cfe8', add:false, op:.5}); }]]});
}
