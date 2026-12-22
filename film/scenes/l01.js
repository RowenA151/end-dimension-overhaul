// What Happened Here, 1: Loose Ground. The End before the dragons. A path that will not stay, a stone that leaves, a thing that falls.
{
const {scene, SET, TH, V3, ss, seg, cl, lerp, kf, line, hn} = window.TR, W = window.WK, L = window.LORE;
scene('l01a', {dur:72.4, biome:'end_wastes', air:true, look:{...L.old},
  set(X){
    X.A = L.isle(X, 24, [0,0,0], {seed:5, flat:9, hill:2.4, deep:17, well:[0,0], posts:false, lamp:.42, lampR:14, chorus:[[-13,-9,1.3],[-16,3,1],[8,-15,1.1],[-6,15,1]], cells:() => { const c = []; for (let x=4;x<=22;x++) for (const z of [0,1]) if (hn(x,z,3) > .1) c.push([x, .02, z, hn(x,z,6) > .7 ? 'cracked_end_stone_bricks' : 'end_stone_bricks']); return c; }});
    X.B = L.isle(X, 9, [38,0,1], {seed:9, flat:5, hill:1, deep:9, well:[3,0], posts:false, lamp:.4, lampR:12, cells:() => { const c = []; for (let x=-8;x<=-1;x++) for (const z of [-1,0]) c.push([x,.02,z,'end_stone_bricks']); return c; }});
    X.F = L.field(X, [[-46,-8,-50,12,1],[14,-14,-62,15,1],[66,6,-44,11],[-78,10,-84,18,1],[96,-20,-96,20],[-30,22,-110,14],[44,18,-120,16],[0,-30,-40,7],[-60,-22,10,10],[60,-24,30,9],[20,-20,52,10],[120,14,-20,14]]);
    // the bricks that crossed the gap
    X.br = []; for (let i=0;i<5;i++) for (const z of [0,1]){ const g = new TH.Group(); X.blk('end_stone_bricks', 0, 0, 0, {g}); X.s.add(g); X.br.push({g, x:22.6+i, z, t:i || !z ? 26.1+Math.abs(i-2)*.42+hn(i,z,2)*.9 : 31.6, w:V3(hn(i,z,4)-.5, 0, hn(i,z,5)-.5)}); }
    X.T = X.mob('the-first@mourner'); X.R = X.mob('the-first', {on:X.B}); X.U = X.mob('the-first@wellkeeper'); X.J = L.jar(X, X.T); X.M = [0,1,2,3].map(() => X.mob('void-mote', {s:.8}));
    // what the landing throws up. It hangs, until the ground takes hold
    X.ch = []; for (let i=0;i<15;i++){ const g = new TH.Group(), a = i*2.4, d = .9+hn(i,1,3)*2.3; X.blk('end_stone', 0, 0, 0, {g, s:.16+hn(i,2,5)*.3}); X.s.add(g); X.ch.push({g, x:5+Math.cos(a)*d, z:-6+Math.sin(a)*d, h:.5+hn(i,4,7)*2.3, r:(.16+hn(i,2,5)*.3)/2, w:V3(hn(i,3,1)-.5, hn(i,5,1)-.5, hn(i,6,1)-.5), dt:hn(i,7,2)*.22}); }
    X.E = L.egg(X); X.tl = X.lamp(V3(), '#d9b4ff', 0, 40); X.fc = X.lamp(V3(), '#cdbcff', 0, 8);
  },
  upd(t, X){
    const T = X.T, R = X.R; L.drift(X.A, t, .25, 0); X.A.position.y = 0; X.A.rotation.set(0,0,0); X.A.position.set(0,0,0); X.F.forEach((g, i) => L.drift(g, t, 1.6, i+1));
    // the next stone lies close, swings loose as the two of them come to meet, then goes
    const off = kf([[0,-3,0,0],[26.2,-3,0,0],[28.4,-1.9,-.7,0],[36,4.6,.5,-.6],[45.6,8,2,-4],[57.4,35,6,-32],[72.4,60,9,-60]], t); L.drift(X.B, t, .22, 3); X.B.position.add(off); X.B.rotation.y += .5*seg(t,40,60); X.B.rotation.z += .05*ss(seg(t,26.2,27.4))*(1-ss(seg(t,28,33))); X.B.updateMatrixWorld(true);
    X.br.forEach(b => { const u = Math.max(0, t-b.t); b.g.position.set(b.x, -.5+.02 - 6*u*u, b.z); b.g.rotation.set(b.w.x*u*4, u*b.w.z*3, b.w.z*u*4); b.g.visible = u < 4; });
    // the teller: at the well, then along the path with the jar, then looking out
    { const h = X.hemi = X.hemi || X.s.children.find(q => q.isHemisphereLight), far = t < 8.6; h.intensity = far ? .75 : L.old.hemi; h.groundColor.set(far ? '#8a74c8' : L.old.hemiGnd); } // from far off the undersides need light, or they read as holes
    const back = t > 27.7 && t < 30; if (back){ T.yw = Math.PI/2; T.at(line([[27.7,21.4,0,.5],[29.3,19.6,0,.5]], t), T.yw); }
    else L.go(T, t < 21.8 ? [[0,-2.8,0,1.6],[21.8,-2.8,0,1.6]] : [[21.8,13.4,0,.5],[26.8,21.4,0,.5],[27.7,21.4,0,.5],[29.3,19.6,0,.5],[62.4,19.6,0,.5],[70.6,11.6,0,-2.9],[73,11.6,0,-2.9]], t, {face:t < 21.8 ? V3(0,1,0) : t < 60.4 ? X.B.position : V3(5,0,-6), turn:t > 60 ? 3 : 2}, X);
    T.seq2([[0,'idle_mourner_vigil'],[21.8,'stretch_walk',1.25],[26.8,'consider'],[27.7,'stretch_walk',-1,26],[29.3,'consider'],[44,'idle_mourner_vigil'],[51.6,'idle_mourner_vigil',.1,7.4],[57.4,'idle_mourner_vigil'],[60.6,'idle_glance'],[62.4,'stretch_walk',.9],[70.6,'consider']], t, .5);
    const give = t > 45.6 && t < 57.4 ? ss(seg(t,53.2,55)) : 0; L.bend(T, {upper_arm_right:[.55+.5*give,0,-.22], upper_arm_left:[.55+.5*give,0,.22], forearm_right:[1.0-.4*give,0,0], forearm_left:[1.0-.4*give,0,0]}, ss(seg(t,29.4,31))); if (t > 21.8) X.J.hold(); else X.J.visible = false;
    // the one that rises from the well, and the one that leaves
    const rise = seg(t,16.4,20.5); X.U.g.visible = t > 16.2 && t < 40; X.U.at(V3(0, lerp(-3.4, 1, ss(rise)), 0), .6); X.U.fade(cl(rise*1.4)); X.U.seq2([[0,'idle_halo'],[17,'phase_in',.3],[19.4,'idle_reach']], t, .6);
    if (t > 25) X.U.at(line([[25,0,1,0],[28,-3,0,-3],[40,-3,0,-3]], t), -1.2);
    const rx = line([[0,1,0,.5],[21.8,1,0,-1],[26.6,-5.6,0,-.5],[27.9,-5.6,0,-.5],[29.6,-3.4,0,.5],[80,-3.4,0,.5]], t), see = X.B.worldToLocal(T.g.position.clone()).sub(rx); R.at(rx, t < 40 ? -Math.PI/2 : Math.atan2(see.x, see.z)); R.seq2([[0,'idle_sway'],[21.8,'stretch_walk',1.15],[26.6,'consider'],[27.9,'stretch_walk',-1,26],[29.6,'idle_reach'],[38.6,'idle']], t, .5); L.bend(R, L.armsUp, ss(seg(t,40.2,42.2)));
    X.M.forEach((m, i) => { const a = t*.3+i*1.6, r = 3+i*.5; m.at(V3(Math.cos(a)*r, 2.3+i*.5+Math.sin(t+i)*.3, Math.sin(a)*r), -a); m.seq2([[0,'drift']], t+i); });
    X.pour('w', 6+20*seg(t,15,17)*(1-seg(t,20,23)), n => X.emit('portal', V3(0,1.5,0), {n, r:.7, flat:true, v:[0,.7,0], sp:.25, size:.13, life:1.5, col:'#c9a4ff'})); X.A.lamp.intensity = 9*(.42+.5*seg(t,15.4,18)*(1-seg(t,20,24)))*(1+.07*Math.sin(t*1.9));
    // what falls
    const f = seg(t,59,60.4), E0 = V3(26,64,-40), E1 = V3(5,.02,-6); X.E.visible = t > 59; X.E.position.copy(E0).lerp(E1, f*f*.4+f*.6); if (t < 60.4) X.E.rotation.set(t*7,0,t*5); else X.E.rotation.set(0,.4,.16); X.E.glow(t > 59 ? (t > 62.9 ? .34 : .5)+.8*Math.exp(-Math.max(0,t-60.4)*1.5)+.12*Math.sin(t*2.4) : 0);
    X.ch.forEach(c => { const u = t-60.4, hit = 66.6+c.dt, up = c.h*(1-Math.exp(-Math.max(0,u)*1.5))+.12*Math.sin(t*.8+c.x*3)*seg(u,.5,2), v = Math.max(0, t-hit), k = Math.min(t, hit)-60.4; c.g.visible = u > 0; const y = Math.max(c.r, c.r+up-14*v*v), down = y <= c.r+.001 && v > 0; c.g.position.set(c.x, y, c.z); c.g.rotation.set(c.w.x*k*1.6, c.w.y*k*1.6, c.w.z*k*1.6); if (down) c.g.rotation.set(0, c.w.y*9, 0); });
    X.tl.position.copy(X.E.position); X.tl.intensity = t > 59 && t < 60.4 ? 9*.6 : 9*.7*Math.exp(-Math.max(0,t-60.4)*2.4)*(t > 59 ? 1 : 0); if (t > 59 && t < 60.4) X.pour('tr', 110, n => X.emit('dragon_breath', X.E.position, {n, r:.3, v:[0,0,0], sp:.6, size:.8, life:1.1, col:'#d8a4ff', op:.7}));
    X.tp = T.g.position.clone(); X.hd = T.ready ? T.wpos('head') : V3(0,3.4,0); X.fc.position.copy(X.hd).add(V3(Math.sin(T.yw)*1.6, .1, Math.cos(T.yw)*1.6)); X.dbg = [X.J.position.toArray(), T.g.position.toArray(), T.yw, T.ready && T.wpos('hand_right').toArray(), T.ready && T.wpos('hand_left').toArray()]; X.fc.intensity = 9*(t < 25 ? .2 : t > 51.6 && t < 57.4 ? .24 : t > 62.9 ? .12 : .3); X.hr = X.B.localToWorld(V3(-3.4,2.6,.5)); X.sn = X.J.position.clone(); X.over = (b, r, y) => { const d = X.hr.clone().sub(X.tp).setY(0).normalize(); return X.tp.clone().addScaledVector(d, -b).add(V3(-d.z*r, y, d.x*r)); };
  },
  shots:[
    [0, {eye:[[-58,17,64],[-47,13,55]], at:[[4,0,-12],[6,0,-10]], fov:46, fi:2.6, ap:.02}],
    [8.6, {eye:[[-8,1.1,10.4],[-6.4,1.5,8.8]], at:[[-1,2.3,0],[-1.2,2.3,0]], fov:42, ap:.35, foc:X => X.tp.clone().add(V3(0,2,0))}],
    [15.2, {eye:[[.9,2.2,7.4],[.7,2.9,6.4]], at:[[-.9,1.9,0],[-.6,3,0]], fov:44, ap:.4, foc:() => V3(0,2,0)}],
    [21.8, {eye:[X => X.tp.clone().add(V3(-3.6,2.5,3.4)), X => X.tp.clone().add(V3(-3.2,2.7,3.2))], at:[X => X.tp.clone().add(V3(5,1.7,-.4)), X => X.tp.clone().add(V3(5,1.5,-.4))], fov:46, ap:.12, foc:X => X.tp.clone().add(V3(3,2,0))}],
    [25.7, {eye:[[24.4,5.6,8.4],[24.8,6.6,7.6]], at:[[24.9,.9,.4],[25.1,.2,.4]], fov:50, ap:.06}],
    [28.6, {eye:[[24.6,2.7,12.4],[27,4.4,18]], at:[[25,1.5,.4],[27.8,1.2,.2]], fov:44, ap:.05}],
    [35.6, {eye:[[15.6,3.5,3],[16.4,3.6,2.7]], at:[X => X.hr.clone().add(V3(0,-.4,0)), X => X.hr.clone().add(V3(0,-.4,0))], fov:40, ap:.3, foc:X => X.hr}],
    [40, {eye:[X => X.hr.clone().add(V3(-7.6,.2,3.4)), X => X.hr.clone().add(V3(-9.4,.6,4.2))], at:[X => X.hr.clone().add(V3(0,.5,0)), X => X.hr.clone().add(V3(0,.5,0))], fov:40, ap:.35, foc:X => X.hr}],
    [45.6, {eye:[X => X.over(6.4,2.5,4.1), X => X.over(5.6,2.1,3.9)], at:[X => X.over(-14,0,3), X => X.over(-14,.2,3.6)], fov:40, ap:.08, foc:X => X.hr}],
    [51.6, {eye:[X => X.tp.clone().add(V3(-.5,2.9,4.9)), X => X.tp.clone().add(V3(-.9,3,4.6))], at:[X => X.tp.clone().add(V3(3,2.4,-1)), X => X.tp.clone().add(V3(3,2.5,-1))], fov:42, ap:.12, foc:X => X.sn}],
    [57.4, {eye:[[22.6,2.2,8],[22.2,2.4,7.4]], at:[[15,4.4,-3],[12,2.6,-3]], fov:54, ap:.08, foc:X => X.tp.clone().add(V3(0,2,0))}],
    [63, {eye:[[1.7,.8,-9.9],[2.3,.95,-9.3]], at:[[6.2,1.5,-5],[6.8,1.7,-4.7]], fov:46, ap:.2, foc:() => V3(5,.6,-6), fo:1.6}]],
  cues:[[16.6,X => X.snd('the_first/arrive',.6,.85)],[22.6,X => X.snd('the_first/step',.5)],[24.4,X => X.snd('the_first/step',.5)],[26.1,X => X.snd('fx/crack',.8,.8)],[26.9,X => X.snd('fx/crack',.55,1.1)],[31.6,X => X.snd('fx/crack',.4,1.25)],[46.2,X => X.snd('fx/crack',.35,.5)],[64.2,X => X.snd('the_first/step',.35)],[66.95,X => { X.snd('fx/land',.6,1.3); X.shake(.35); }],[68.4,X => X.snd('the_first/step',.45)],[59,X => X.snd('fx/fall',.8,.8)],[60.4,X => { X.snd('fx/land',1.1,.7); X.shake(1.3); X.bits('end_stone', V3(5,.2,-6), 26, {sp:6, up:5}); X.emit('poof', V3(5,.2,-6), {n:34, flat:true, v:[0,.5,0], sp:4, r:.5, size:.7, life:1.4, col:'#d8cfe8', add:false, op:.5}); }]]});
}
