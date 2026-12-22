// Scene 6, The Grove: what a dragon's breath grows. A Wyrm that comes to look, moths that settle, and a night's rest.
{
const {scene, SET, TH, V3, ss, seg, cl, lerp, kf, line, yaw, hn, hero} = window.TR, S = window;
scene('s06a', {dur:62, biome:'chorus_grove', flat:.06,
  get look(){ return Object.assign({}, S.SETS.grove.look, {far:130, fog:[24,150]}); },
  set(X){
    const m = X.m = S.SETS.grove.build(X); X.gr.life = 1; X.gr.heart.visible = false; X.gr.hl.visible = false;
    // the Eyrie, far off over the trees, with its dragon asleep on top
    X.land(15, (x, z, d, n) => ({h:Math.round(5*(1-d)*(1+n)), b:'end_stone'}), {x:-6, y:12, z:-92, deep:18, seed:5}); for (let y=16;y<=36;y++) for (let a=-3;a<=3;a++) for (let b=-3;b<=3;b++) if (Math.hypot(a,b) < 3.3 - (y-16)*.035) X.put(-6+a, y, -92+b, y % 6 === 0 ? 'purpur_block' : hn(a,y,b) > .8 ? 'cracked_end_stone_bricks' : 'end_stone_bricks'); for (let a=-6;a<=6;a++) for (let b=-6;b<=6;b++) if (Math.hypot(a,b) < 6.4) X.put(-6+a, 37, -92+b, 'end_stone_bricks');
    X.D = X.mob('cluster-dragon', {s:1.6}); X.dl = X.lamp(V3(-6,44,-84), '#8fe8ff', .7, 40);
    X.W = X.mob('wyrm', {s:1.15}); X.E = [X.mob('wyrm'), X.mob('wyrm', {s:.85})]; X.G = [X.mob('breath-grazer', {s:1}), X.mob('breath-grazer', {s:.8})]; X.M = [0,1,2,3,4,5,6].map(i => X.mob('chorus-moth', {s:.62+.14*hn(i,3,2)}));
    X.P = hero(X, {step:'fx/step'}); X.lan = X.P.lantern('lantern', '#ffd9a0', .28, 9); X.face = X.lamp(V3(), '#ffe2c4', .1, 4); X.wl = X.lamp(V3(), '#6ff0ff', 0, 8); X.set = new TH.Group(); window.WK.blk(X.set, 'lantern', 0, 0, 0, {s:.62}); X.set.position.set(-2.35, .31, 2.5); X.set.visible = false; X.s.add(X.set); X.sl = X.lamp(V3(-2.55,.4,2.3), '#ffd09a', 0, 8);
  },
  upd(t, X){
    const P = X.P, W = X.W, m = X.m, Y = (x, z) => Math.max(0, X.floor(Math.round(x), Math.round(z))), k = Math.sin, sit = ss(seg(t,29.6,30.8));
    // in through the trees, a stop to look, on to the old stones, then down to rest
    P.go([[0,4.6,Y(5,21),21.4],[4.6,3,Y(3,14),14],[6.4,2,Y(2,11),11],[8.4,2,Y(2,11),11],[11.6,.6,0,6.4],[25.4,.6,0,6.4],[28.4,-3.2,0,2.6],[62,-3.2,0,2.6]], t, {yaw:t > 11.4 && t < 25.6 ? Math.PI + .1 : t > 28 ? .55 : t > 5.8 && t < 8.6 ? -2.85 : undefined, turn:5, quiet:t > 28.5});
    const pt = P.parts; P.raw = sit > .5; P.wind = V3(.25,0,-.12);
    // the hand held out, and the head that follows whatever is nearest
    W.g.visible = t < 40; const wp = t > 11.2 ? [[11,8,4.4,-6],[13.6,2.4,2.8,-.4],[15.2,.75,1.75,3.1],[20.2,.75,1.75,3.1],[21.2,2.6,1.9,5],[22.2,1.4,2.2,8.6],[23.2,-1.4,2.5,6.6],[24.2,.2,3.1,3.6],[25.6,4.2,4.6,-1],[28,10,7.5,-9],[31,18,11,-20],[40,40,20,-60]] : [[0,-20,9,-8],[3,-9,7,2],[6,2,6.4,-3],[9,9,5.4,-9],[11.2,8,4.4,-6]];
    W.fly(wp, t, {mid:.5, bank:1.5, min:.8, yaw:t > 14.4 && t < 20.4 ? lerp(W.fy || 0, 0, ss(seg(t,14.4,15.2))*(1-ss(seg(t,20,20.4)))) : undefined}); W.seq2([[0,'swim'],[7,'drift'],[10.5,'swim'],[14.2,'hover'],[15.6,'look_around'],[18.2,'hover'],[20.4,'burst'],[21.6,'swim'],[25,'drift'],[28,'swim']], t, .35);
    X.E.forEach((e, i) => { const f = u => { const a = u*(.24+.05*i)+i*2.4; return [Math.cos(a)*(12+i*4)-2, 9.5+i*2.4+k(u*.6+i)*.9, Math.sin(a)*(10+i*4)-6]; }; e.fly([-1,-.5,0,.5,1].map(d => [t+d, ...f(t+d)]), t, {mid:.5, min:.8, bank:1.5}); e.seq2([[0,'swim'],[8+i*5,'drift'],[20+i*4,'swim'],[34,'drift'],[44,'swim']], t+i*.7); });
    const hold = ss(seg(t,13.8,14.8))*(1-ss(seg(t,20.6,21.6))); pt.right_arm.rotation.x += -1.35*hold; pt.right_arm.rotation.z += .12*hold;
    // Grazers over the blooms: one works along the ground, one drifts up to see who is sitting there
    const g0 = kf([[0,7.4,.9,8],[8,5.6,.8,7],[16,6,.9,3.6],[30,6.6,.9,1],[62,6,.9,-2]], t), g1 = kf([[0,-8,1.6,4],[14,-7,1.4,2],[30,-7.4,1.4,5],[36,-4.9,1.1,4.6],[47,-4.9,1,4.6],[62,-5.6,1.2,4.8]], t); X.G[0].at(g0, 2.4+.6*k(t*.2)); X.G[0].g.position.y += .12*k(t*1.3); X.G[0].seq2([[0,'feed'],[7,'idle_stretch'],[14,'graze'],[24,'exhale'],[26.6,'feed']], t, .4); X.G[1].at(g1, t > 33 ? yaw(g1, P.g.position) : 1.6+.4*k(t*.3)); X.G[1].g.position.y += .1*k(t*1.1+2); X.G[1].seq2([[0,'hover_bob'],[14,'feed'],[29,'cruise'],[35.4,'idle_peek'],[38.4,'hover_bob'],[42,'idle_loll']], t, .5);
    // sitting: back against the stones, sword arm loose, the lantern put down
    if (sit > 0){ const br = k(t*1.5)*.02, dz = ss(seg(t,44.5,48)); P.g.position.y -= .58*sit; pt.right_leg.rotation.set(-1.42*sit, .2*sit, 0); pt.left_leg.rotation.set(-1.3*sit, -.24*sit, 0); pt.right_arm.rotation.set(-.62*sit+br, 0, -.12); pt.left_arm.rotation.set(-.5*sit-br, 0, .14); const up = ss(seg(t,36.4,37.4)); pt.right_arm.rotation.x -= .95*ss(seg(t,38.6,39.8))*(1-ss(seg(t,43.6,44.6))); P.pos.y = P.g.position.y; X.dz = dz; }
    P.H = 0; const lit = seg(t,29.4,29.9); P.lan.visible = lit < .5; X.set.visible = lit >= .5; X.sl.intensity = 9*(lit >= .5 ? .24 : 0)*(1+.06*k(t*11));
    // the moths come to the light; one makes up its mind
    const hd = P.eyeP().add(V3(0, sit > 0 ? -.0 : 0, 0)), top = P.g.position.clone().add(V3(0,2.02,0)), hand = (pt.right_arm.updateWorldMatrix(true, false), pt.right_arm.localToWorld(V3(0,-.72,.2)));
    X.M.forEach((M, i) => { const near = ss(seg(t, 27+i*.6, 32+i*.6)), f = u => { const a = u*(.42+.12*hn(i,1,4))*(i%2?1:-1)+i*1.7, R = lerp(5.5+3*hn(i,5,1), 1.5+1.5*hn(i,6,1), near), cx = lerp(2, -2.5, near), cz = lerp(3, 2.6, near); return [cx+Math.cos(a)*R, lerp(2.4+1.6*hn(i,7,1), 1.5+1.3*hn(i,8,1), near)+k(u*1.5+i*2)*.3, cz+Math.sin(a)*R]; };
      if (i === 0 && t > 32.6){ const a = f(32.6), K = [[32.6,...a],[33.6,-2.4,2.4,4],[34.6,top.x,top.y+.5,top.z+.2],[35.2,top.x,top.y,top.z],[62,top.x,top.y,top.z]]; M.fly(K, t, {mid:0, min:.8, yaw:t > 34.7 ? .8 : undefined}); if (t > 35.2) M.g.position.copy(top); M.seq2([[30,'fly'],[34.2,'hover'],[34.9,'land'],[35.8,'rest_fan'],[41.8,'rest_groom'],[47.8,'rest_sniff'],[53,'rest']], t, .2); }
      else if (i === 1 && t > 37.4){ const a = f(37.4), K = [[37.4,...a],[38.8,-2,2.2,4.4],[40,hand.x,hand.y+.3,hand.z],[40.5,hand.x,hand.y,hand.z],[43.4,hand.x,hand.y,hand.z],[44.4,-1.6,2.4,4.6],[47,-1,3.4,2],[62,3,8,-8]]; M.fly(K, t, {mid:0, min:.8, yaw:t > 39.9 && t < 43.4 ? -2.4 : undefined}); M.seq2([[36,'fly'],[39.6,'hover'],[40.2,'land'],[41,'rest_shiver'],[43.3,'take_off'],[43.9,'fly']], t, .2); }
      else { M.fly([-1,-.5,0,.5,1].map(d => [t+d, ...f(t+d)]), t, {mid:.1, min:.6}); M.seq2([[0,i%2?'drift':'fly'],[12+i,'fly'],[20+i*1.3,'drift'],[33+i,'fly'],[40+i,'drift']], t+i*1.1); } });
    X.hw = W.ready ? W.wpos('head') : W.g.position.clone(); X.wl.position.copy(X.hw).add(V3(0,.2,.6)); X.wl.intensity = 9*.13*ss(seg(t,12.5,14.5))*(1-seg(t,22,25));
    if (t < 30) P.gaze(t < 6.2 ? V3(-3,9,-6) : t < 8.6 ? X.G[0].g.position : X.hw, t < 25.6 ? 1 : .6); else { const lk = t < 34 ? X.M[0].g.position : t < 36.6 ? V3(-2.6,3.4,4.4) : t < 39 ? X.M[1].g.position : t < 44.6 ? X.M[1].g.position : V3(-1,1.2,8); P.gaze(lk.clone(), .9); pt.head.rotation.x += .42*(X.dz || 0) + .2; pt.hat.rotation.copy(pt.head.rotation); }
    X.D.at(V3(-6,37.5,-92), .5); X.D.seq2([[0,'rest_curled']], t); X.face.position.copy(P.g.position).add(V3(Math.sin(P.g.rotation.y+.3)*1.3, 1.75, Math.cos(P.g.rotation.y+.3)*1.3)); X.face.intensity = 9*(t < 9 ? .2 : t < 27 ? .1 : .13); X.pc = P.chest(); X.eyeP = P.eyeP(); X.mm = X.eyeP.clone().lerp(X.hw,.5);
    X.pour('spore', 5, n => X.emit('end_rod', V3((Math.random()-.5)*18, .4, (Math.random()-.5)*18+2), {n:1, r:.3, v:[0,.45,0], sp:.12, size:.09, life:4, col:hn(t*9|0,1,1) > .5 ? '#a8fff0' : '#e8b8ff'}));
    S.SETS.grove.tick(t, X); X.look.fog = [24, lerp(150,260,seg(t,51,53))]; X.dl.intensity = 9*1.3*ss(seg(t,51,54));
  },
  shots:[
    [0, {eye:[X => V3(8.4,7.4,28), X => V3(5.6,4.7,18.6)], at:[[0.6,4.4,8],[.8,3,6]], fov:56, ap:.12, fo:1, fi:1.4, foc:X => X.pc}],
    [6, {eye:[X => X.eyeP.clone().add(V3(-.9,0,-2.3)), X => X.eyeP.clone().add(V3(-.6,-.05,-2.2))], at:[X => X.eyeP.clone().add(V3(.2,-.1,0)), X => X.eyeP.clone().add(V3(.2,-.1,0))], fov:42, ap:.6, foc:X => X.eyeP}],
    [8.6, {eye:[X => V3(-4.4,1.6,12), X => V3(-3.4,1.4,10.4)], at:[X => V3(3,2.6,3), X => V3(1.6,2,2.6)], fov:52, ap:.25, foc:X => X.pc}],
    [14, {eye:[X => V3(-3.3,1.7,4.9), X => V3(-2.9,1.6,4.5)], at:[X => X.mm, X => X.mm], fov:46, ap:.4, foc:X => X.mm}],
    [17.2, {eye:[X => V3(2.2,2.2,7.3), X => V3(2,2.1,7)], at:[X => X.hw, X => X.hw], fov:42, ap:.6, foc:X => X.hw}],
    [20.1, {eye:[X => V3(-6,2.6,11), X => V3(-6.4,3.2,10)], at:[X => V3(.8,1.9,5.4), X => V3(1.2,2.6,4.6)], fov:54, ap:.2, foc:X => X.pc}],
    [25.4, {eye:[X => V3(1.2,1.2,8.4), X => V3(-.4,1,7.2)], at:[X => X.pc.clone().add(V3(-.6,0,0)), X => V3(-3.2,.9,2.6)], fov:48, ap:.35, foc:X => X.pc}],
    [32.4, {eye:[X => V3(-1.6,1.25,5), X => V3(-1.8,1.25,4.7)], at:[X => V3(-3.15,1.35,2.6), X => V3(-3.15,1.4,2.6)], fov:42, ap:.6, foc:X => X.eyeP}],
    [38.4, {eye:[X => V3(-.9,1.35,4.7), X => V3(-1.05,1.25,4.5)], at:[X => V3(-3,1.05,3), X => V3(-3,1.1,3)], fov:44, ap:.6, foc:X => t0(X) }],
    [44.6, {eye:[X => V3(.6,1.5,7.6), X => V3(1.6,2.4,10)], at:[X => V3(-3.4,1.1,2.8), X => V3(-3.4,1.6,1.4)], fov:46, ap:.25, foc:X => X.pc}],
    [51.4, {eye:[[-6,15,24],[-6,33,10]], at:[[-6,14,-40],[-6,38,-92]], fov:50, fov2:13, ap:.05, fo:3, foc:X => V3(-6,37,-92)}]],
  cues:[[1.6,X => X.snd('wyrm/ambient',.45)],[4.2,X => X.snd('breath_grazer/ambient',.5)],[6.8,X => X.snd('breath_grazer/ambient',.6,1.1)],[9.8,X => X.snd('chorus_moth/ambient',.5)],[12.6,X => X.snd('wyrm/ambient',.8)],[16,X => X.snd('wyrm/ambient',.6,1.15)],[20.4,X => X.snd('wyrm/ambient',.7,1.3)],[24,X => X.snd('breath_grazer/exhale',.5)],[29.5,X => X.snd('fx/step',.4,.8)],[33,X => X.snd('chorus_moth/ambient',.7)],[35.5,X => X.snd('breath_grazer/ambient',.6,1.2)],[40.4,X => X.snd('chorus_moth/ambient',.5,1.2)],[42,X => X.emit('end_rod', X.M[1].g.position, {n:14, r:.25, sp:.5, v:[0,.3,0], size:.1, life:1.2, col:'#ffd8f2'})],[43.6,X => X.snd('chorus_moth/ambient',.5,1.3)],[47.5,X => X.snd('wyrm/ambient',.3,.8)],[56,X => X.snd('cluster_dragon/growl',.35,.6)]]});
const t0 = X => X.M[1].g.position;
}
