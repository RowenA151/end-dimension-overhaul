// Scene 10, The Sky: up through the clouds at first light, then back down to the Heart with the egg.
{
const {scene, SET, TH, V3, ss, seg, cl, lerp, kf, line, yaw, hn, hero} = window.TR, S = window, k = Math.sin;
const carry = (P, u) => { const pt = P.parts; pt.right_arm.rotation.set(-1.02*u,-.42*u,0,'YXZ'); pt.left_arm.rotation.set(-1.02*u,.42*u,0,'YXZ'); };

scene('s10a', {dur:43, flat:.06, air:true, get look(){ return S.SETS.sky.look; },
  set(X){
    const m = X.m = S.SETS.sky.build(X); X.D = X.mob('void-drifter', {s:2.6}); X.P = hero(X, {air:true}); X.egg = window.TR.egg(X, .62); X.B = X.mob('wild-dragon@sky', {s:1.5}); X.N = X.mob('wild-dragon@sky', {s:1.15}); X.C = [0,1].map(i => X.mob('wild-dragon@sky', {s:1.2+.2*i}));
    X.fs = Array.from({length:16}, (_, i) => X.mob('moonfish', {s:.55+.35*hn(i,1,1)})); X.ry = [0,1,2].map(i => X.mob('skyray', {s:1.1+.3*i})); X.face = X.lamp(V3(), '#ffe2bc', .03, 5); X.eg = X.lamp(V3(), '#c9a8ff', .08, 5);
  },
  upd(t, X){
    const P = X.P, D = X.D, m = X.m, pt = P.parts, H = [[-2,9,-52,122],[1,8.4,-30,112],[4,7.6,-6,100],[8,5.6,6,82],[13,2.6,11,56],[18,2,13,30],[23,4,14.4,4],[28,4,16,-22],[33,1,19.6,-46],[38,-1,24,-68],[43,1,27,-88],[46,2,28,-100]], pos = u => line(H, u);
    D.fly(H, t, {mid:.6, bank:.9, min:2, pitch:.8}); D.seq2([[0,'boost'],[6,'ridden'],[16,'boost'],[18.4,'ridden'],[33,'boost'],[35.4,'ridden']], t, .5);
    const f = V3(0,0,1).applyQuaternion(D.g.quaternion), up = V3(0,1,0).applyQuaternion(D.g.quaternion), sd = D.g.position.clone(); P.reset(); P.raw = true; P.g.quaternion.copy(D.g.quaternion); P.g.position.copy(sd).addScaledVector(up,.12).addScaledVector(f,-.1); carry(P, 1);
    const wave = ss(seg(t,13.6,14.6))*(1-ss(seg(t,17,18))); pt.right_arm.rotation.x = lerp(-1.02,-.9,wave); pt.right_arm.rotation.z = -1.1*wave; pt.right_arm.rotation.y *= 1-wave; pt.right_leg.rotation.set(-1.35,.3,0); pt.left_leg.rotation.set(-1.35,-.3,0); P.pos.copy(P.g.position).y -= 50; P.H = 0; P.wind = V3().addScaledVector(f,-1.5).add(V3(0,.12,0)); P.lspd = 0; P.env = {is_on_ground:false};
    // the great one: up out of the cloud, level with the rider for a while, then on toward its own
    const O = [[19,34,-46,34],[22.4,25,-20,20],[25,17,-3,7],[27.4,13.4,1.6,1],[31.6,12.6,2.4,-4],[34.4,14,6,-13],[37.6,2,12,-30],[42,-22,14,-54],[46,-40,16,-70]], B = [-1.2,-.8,-.4,0,.4,.8,1.2].map(d => { const p = pos(t+d).add(line(O, Math.max(19,t+d))); return [t+d, p.x, p.y, p.z]; });
    X.B.fly(B, t, {mid:3, bank:1.3, pitch:.7, min:3}); X.B.g.visible = t > 19; X.B.seq2([[19,'fly'],[26,'glide'],[31.6,'bank_left'],[34,'fly'],[38.4,'glide']], t, .5);
    X.N.at(V3(m.perch[0], m.perch[1], m.perch[2]), .9); X.N.seq2([[0,'perch_idle'],[24,'perch_wing_stretch'],[30,'perch_look']], t, .5);
    X.C.forEach((c, i) => { const g = u => { const a = u*(.13+.02*i)*(i?-1:1)+i*2.6; return [2+Math.cos(a)*(34+i*16), 30+i*14+k(u*.3)*3, -124+k(a)*(30+i*14)]; }; c.fly([-1,-.5,0,.5,1].map(d => [t+d, ...g(t+d)]), t, {mid:2, bank:1.2}); c.seq2([[0,'soar'],[14+i*9,'fly_lazy'],[24+i*9,'glide']], t+i*3, .6); });
    // skyfish that take the rider for one of theirs
    const near = ss(seg(t,7.6,11.6))*(1-ss(seg(t,19,22.4)));
    X.fs.forEach((q, i) => { const a = hn(i,2,2)*6.283, r = 2.6+hn(i,3,3)*3.4, F = u => { const p = pos(u - .3 - hn(i,4,4)*.8), v = lerp(26,1,near); return [p.x+Math.cos(a+u*.35)*r-v, p.y+.6+k(a+u*.5)*r*.6+k(u*2+i)*.25, p.z+(hn(i,5,5)-.5)*9 - v*.6]; }; q.fly([-1,-.5,0,.5,1].map(d => [t+d, ...F(t+d)]), t, {mid:.1, min:.6, bank:1}); q.seq2([[0,'swim'],[12+i%5,'dart'],[13.4+i%5,'glide'],[15.4+i%5,'swim']], t+i*.31); q.g.visible = t > 6.4 && t < 24; });
    X.ry.forEach((q, i) => { const F = u => [-13-i*7+u*.5, 9+i*3.4+k(u*.7+i)*1.3, 64-u*(3.6+.5*i)+i*8]; q.fly([-1,-.5,0,.5,1].map(d => [t+d, ...F(t+d)]), t, {mid:.2, min:.8}); q.seq2([[0,'swim'],[9+i*3,'glide'],[16+i*2,'swim'],[27,'glide']], t+i); });
    P.gaze(t < 8 ? sd.clone().addScaledVector(f,20).add(V3(0,10,0)) : t < 19.6 ? X.fs[3].g.position : t < 36 ? (X.B.ready ? X.B.wpos('head') : X.B.g.position) : V3(...m.star), .9);
    X.egg.position.copy(P.g.localToWorld(V3(0,.84,.46))); X.egg.quaternion.copy(P.g.quaternion); X.egg.mt.emissiveIntensity = .7+.5*k(t*2.2); X.eg.position.copy(X.egg.position).addScaledVector(f,.7); X.eg.intensity = 9*.1*(1+.4*k(t*2.2));
    X.pc = P.g.position.clone().addScaledVector(up,1.1); X.eyeP = P.g.position.clone().addScaledVector(up,1.62); X.f = V3(f.x,0,f.z).normalize(); X.s1 = V3(X.f.z,0,-X.f.x); X.face.position.copy(X.eyeP).addScaledVector(X.f,1.1); X.b = X.B.g.position.clone(); X.bh = X.B.ready ? X.B.wpos('head') : X.b;
    const y = P.g.position.y; if (t < 8) X.pour('cl', 22*(1-seg(t,4.6,7)), n => X.emit('cloud', X.pc.clone().add(V3((Math.random()-.5)*10, 5, (Math.random()-.5)*10)), {n:1, r:0, v:[0,-6,0], sp:.3, life:1, size:.7, col:'#e8dcd4', add:false, op:.25, drag:0}));
    if (t > 21.4 && t < 25) X.pour('up', 40, n => X.emit('cloud', X.b.clone().add(V3((Math.random()-.5)*8,-2,(Math.random()-.5)*8)), {n, r:1.4, v:[0,-1.6,0], sp:1.4, life:1.5, size:1.6, col:'#fff0dc', add:false, op:.3})); S.SETS.sky.tick(t, X);
  },
  shots:[
    [0, {eye:[[13,2,117],[14,6,113]], at:[X => X.pc.clone().lerp(V3(2,14,30),.12), X => X.pc.clone().lerp(V3(2,14,20),.16)], fov:60, ap:.03, foc:X => X.pc, fi:2, follow:6}],
    [6.2, {eye:[X => X.pc.clone().addScaledVector(X.f,3).addScaledVector(X.s1,3).add(V3(0,.5,0)), X => X.pc.clone().addScaledVector(X.f,2.8).addScaledVector(X.s1,2.5).add(V3(0,.5,0))], at:[X => X.pc.clone().add(V3(0,.2,0)), X => X.pc.clone().add(V3(0,.2,0))], fov:46, ap:.2, foc:X => X.pc}],
    [10.6, {eye:[X => X.pc.clone().addScaledVector(X.s1,8).addScaledVector(X.f,3).add(V3(0,1.4,0)), X => X.pc.clone().addScaledVector(X.s1,7).addScaledVector(X.f,1).add(V3(0,1,0))], at:[X => X.pc.clone().addScaledVector(X.s1,-1), X => X.pc.clone().addScaledVector(X.s1,-1)], fov:56, ap:.05, foc:X => X.pc}],
    [15.4, {eye:[[30,30,58],[33,31,48]], at:[X => X.pc.clone().add(V3(-5,-4,-10)), X => X.pc.clone().add(V3(-5,-4,-12))], fov:58, ap:.02, foc:X => X.pc}],
    [21.2, {eye:[X => X.pc.clone().addScaledVector(X.f,-7).addScaledVector(X.s1,3.4).add(V3(0,3,0)), X => X.pc.clone().addScaledVector(X.f,-8).addScaledVector(X.s1,4).add(V3(0,3.2,0))], at:[X => X.pc.clone().lerp(X.b,.26), X => X.pc.clone().lerp(X.b,.42)], fov:62, ap:.04, foc:X => X.pc, follow:4}],
    [26.4, {eye:[X => X.pc.clone().addScaledVector(X.s1,3.8).addScaledVector(X.f,2.6).add(V3(0,.8,0)), X => X.pc.clone().addScaledVector(X.s1,3.4).addScaledVector(X.f,3).add(V3(0,.7,0))], at:[X => X.pc.clone().lerp(X.bh,.3), X => X.pc.clone().lerp(X.bh,.3)], fov:58, ap:.08, foc:X => X.pc}],
    [29.6, {eye:[X => X.bh.clone().addScaledVector(X.f,5).addScaledVector(X.s1,3).add(V3(0,.6,0)), X => X.bh.clone().addScaledVector(X.f,4.4).addScaledVector(X.s1,2.6).add(V3(0,.6,0))], at:[X => X.bh, X => X.bh], fov:44, ap:.2, foc:X => X.bh}],
    [32.2, {eye:[X => X.pc.clone().addScaledVector(X.f,-12).addScaledVector(X.s1,-4).add(V3(0,3,0)), X => X.pc.clone().addScaledVector(X.f,-13).addScaledVector(X.s1,-2).add(V3(0,3.6,0))], at:[X => X.pc.clone().lerp(X.b,.6).add(V3(0,1,0)), X => X.pc.clone().lerp(X.b,.35)], fov:58, ap:.03, foc:X => X.pc}],
    [38, {eye:[[16,20,-60],[17,21,-64]], at:[X => X.pc.clone().lerp(V3(...X.m.star),.5), X => X.pc.clone().lerp(V3(...X.m.star),.5)], fov:60, ap:.02, foc:X => X.pc, fo:1.6}]],
  cues:[[.6,X => X.snd('void_drifter/ambient',.6)],[1.6,X => X.snd('fx/whoosh',.4,.7)],[8.8,X => X.snd('moonfish/ambient',.5,1.1)],[11.4,X => X.snd('moonfish/ambient',.6)],[13.8,X => X.snd('moonfish/ambient',.5,1.2)],[16.6,X => X.snd('void_drifter/ambient',.6)],[22.6,X => { X.snd('fx/whoosh',.8,.6); X.snd('cluster_dragon/flap',.9,.85); X.shake(.5); }],[24.4,X => X.snd('cluster_dragon/flap',.8,.85)],[27.8,X => X.snd('cluster_dragon/growl',.6,1.1)],[31,X => X.snd('cluster_dragon/growl',.4,1.25)],[34.4,X => X.snd('cluster_dragon/flap',.8,.85)],[36,X => X.snd('cluster_dragon/flap',.6,.85)],[39.6,X => X.snd('cluster_dragon/roar',.4,1.05)]]});

scene('s10b', {dur:58, flat:.06, get look(){ return Object.assign({}, S.SETS.grove.look); },
  set(X){
    const m = X.m = S.SETS.grove.build(X); X.P = hero(X, {wind:() => V3(.22,0,-.1)}); X.egg = window.TR.egg(X, .62); X.face = X.lamp(V3(), '#ffe2c4', .12, 4); X.eg = X.lamp(V3(), '#c9a8ff', .1, 6); X.M = Array.from({length:9}, (_, i) => X.mob('chorus-moth', {s:.62+.2*hn(i,3,2)})); X.W = X.mob('wyrm', {s:1.1}); X.G = X.mob('breath-grazer', {s:.9}); X.rg = X.ring('#cfe9ff', .7);
  },
  upd(t, X){
    const P = X.P, m = X.m, pt = P.parts, sit = ss(seg(t,37.6,38.9)), Y = z => Math.max(0, X.floor(0, z));
    const K = [[0,4.4,m.path[0][1],22],[4.4,2.4,m.path[1][1],12.6],[8.2,0,0,4],[9.4,0,0,2.4],[10,0,.5,1.25],[10.01,0,.5,1.25],[24.6,0,.5,1.25],[24.61,0,.5,1.25],[25.4,0,0,2.5],[26.2,0,0,3.2],[26.21,0,0,3.2],[33.8,0,0,3.2],[33.81,0,0,3.2],[36.8,-3.4,0,1.6],[36.81,-3.4,0,1.6],[58,-3.4,0,1.6]];
    P.raw = sit > .5; P.env = {}; P.go(K, t, {yaw:t > 9 && t < 26.3 ? Math.PI : t > 26.3 && t < 33.8 ? Math.PI + .9*k((t-26.3)*.8) : t > 36.6 ? 1.9 : undefined, turn:5, quiet:t > 36.8}); if (t > 8.2 && t < 26 || t > 34){} else P.g.position.y = P.pos.y = Math.max(P.g.position.y, 0);
    // the egg goes down on the Heart
    const put = ss(seg(t,11.6,13.4)), arm = (1-ss(seg(t,13.6,14.8))); if (arm > 0 && t < 14.8){ carry(P, arm); pt.right_arm.rotation.x -= .5*k(Math.PI*put)*arm; pt.left_arm.rotation.x -= .5*k(Math.PI*put)*arm; }
    const h = P.g.localToWorld(V3(0,.82,.46)), rest = V3(0,1.52,0); X.egg.position.copy(h).lerp(rest, put); X.egg.position.y += .34*k(Math.PI*put); X.egg.rotation.y = lerp(P.g.rotation.y, 0, put);
    // a hand on it for a moment, and one step back when it answers
    const touch = ss(seg(t,15,16))*(1-ss(seg(t,18.4,19.4))); pt.right_arm.rotation.x += -1.35*touch; pt.right_arm.rotation.y += -.2*touch;
    X.gr.life = t < 17 ? 0 : .06*ss(seg(t,17,18)) + .94*Math.pow(seg(t,18,32),1.15); S.SETS.grove.tick(t, X); const wake = ss(seg(t,16.4,18)); X.gr.hm.emissiveIntensity *= lerp(.12, 1, wake); X.gr.hl.intensity *= lerp(.15, 1, wake); const bt = Math.pow(Math.max(0, k(t*2.2)), 6); X.egg.mt.emissiveIntensity = lerp(.7+.4*k(t*2.2), 1.2+1.6*bt, wake); X.eg.position.copy(X.egg.position).add(V3(0,.7,.5)); X.eg.intensity = 9*(.1+.1*wake*bt);
    const rr = seg(t,17.2,21.4); X.rg.visible = rr > 0 && rr < 1; if (X.rg.visible){ X.rg.position.set(0,.1,0); X.rg.scale.setScalar(1+rr*26); X.rg.material.opacity = .55*(1-rr); }
    if (t > 17.4 && t < 32) X.pour('grow', 22, n => { const R = X.gr.life*34, a = Math.random()*6.283; X.emit('end_rod', V3(Math.cos(a)*R, .3, k(a)*R), {n:1, r:.2, v:[0,1.1,0], sp:.3, life:1.4, size:.2, col:'#a8fff0'}); });
    // and then who comes back
    X.M.forEach((q, i) => { const near = ss(seg(t,24+i*.5,32+i*.5)), F = u => { const a = u*(.4+.12*hn(i,1,4))*(i%2?1:-1)+i*1.7, R = lerp(17+5*hn(i,5,1), 2.2+3.4*hn(i,6,1), near); return [Math.cos(a)*R, lerp(9, 1.6+2.2*hn(i,8,1), near)+k(u*1.5+i*2)*.3, k(a)*R]; }; q.g.visible = t > 23; if (i === 0 && t > 44){ const e = V3(0,1.52+16*.0625*.62,0), a0 = F(44); q.fly([[44,...a0],[45.4,.8,3.6,1.2],[46.6,0,e.y+.4,0],[47.2,e.x,e.y,e.z],[60,e.x,e.y,e.z]], t, {mid:0, min:.8, yaw:t > 46.4 ? -.9 : undefined}); if (t > 47.2) q.g.position.copy(e); q.seq2([[40,'fly'],[46.2,'hover'],[46.9,'land'],[47.8,'rest_fan'],[53.8,'rest']], t, .2); } else { q.fly([-1,-.5,0,.5,1].map(d => [t+d, ...F(t+d)]), t, {mid:.1, min:.6}); q.seq2([[0,'fly'],[33+i,'drift'],[40+i,'fly'],[47+i,'drift']], t+i*1.1); } });
    X.W.g.visible = t > 26; X.W.fly([[25,24,12,-20],[28,12,7,-9],[31,1,5,-6],[34,-8,4.6,-3],[37,-9,4.6,6],[40,0,5.4,9],[44,9,5.6,2],[48,3,6.4,-8],[53,-9,8,-10],[60,-20,12,-4]], t, {mid:.5, bank:1.5, min:.8}); X.W.seq2([[25,'swim'],[33,'drift'],[36,'swim'],[45,'drift'],[49,'swim']], t, .4);
    const g = kf([[0,13,1.1,-9],[29,13,1.1,-9],[40,6.4,1,-3.4],[58,5,1,-2.6]], t); X.G.g.visible = t > 28; X.G.at(g, -1.1); X.G.g.position.y += .12*k(t*1.3); X.G.seq2([[0,'cruise'],[40,'idle_peek'],[43,'feed'],[50,'exhale']], t, .5);
    if (sit > 0){ const br = k(t*1.5)*.02; P.g.position.y -= .58*sit; pt.right_leg.rotation.set(-1.42*sit,.2*sit,0); pt.left_leg.rotation.set(-1.3*sit,-.24*sit,0); pt.right_arm.rotation.set(-.62*sit+br,0,-.12); pt.left_arm.rotation.set(-.5*sit-br,0,.14); P.pos.y = P.g.position.y; }
    P.gaze(t < 8 ? V3(0,1.4,0) : t < 18.4 ? X.egg.position : t < 25 ? V3(6*k(t*.9),.4,-6) : t < 33.8 ? V3(8*k((t-26)*.7),5+2*k(t*.5),-8) : t < 40.6 ? X.W.g.position : t < 46 ? V3(0,2.2,0) : V3(0,2.6,0), .9);
    X.pc = P.chest(); if (sit > 0) X.pc.y = P.g.position.y+1.1; X.eyeP = P.eyeP(); const ry = P.g.rotation.y; X.fw = V3(k(ry),0,Math.cos(ry)); X.sdv = V3(X.fw.z,0,-X.fw.x); X.face.position.copy(X.eyeP).addScaledVector(X.fw,1.2).add(V3(0,.1,0));
  },
  shots:[
    [0, {eye:[[1.4,1.2,13.4],[.6,1.3,12.4]], at:[X => X.pc.clone().add(V3(0,.4,0)), X => X.pc.clone().add(V3(0,.2,0))], fov:46, ap:.1, foc:X => X.pc, fi:1.6}],
    [5.2, {eye:[[6,4.4,14],[5,3.8,12.4]], at:[[0,1.6,2],[0,1.5,1.4]], fov:54, ap:.06, foc:X => X.pc}],
    [10.6, {eye:[[-2.7,2,-1.2],[-2.4,2.1,-1.3]], at:[[0,1.7,.6],[0,1.7,.55]], fov:48, ap:.25, foc:X => X.egg.position}],
    [16.4, {eye:[[1.9,1.9,-2],[1.6,2,-1.9]], at:[X => X.eyeP.clone().lerp(X.egg.position,.5), X => X.eyeP.clone().lerp(X.egg.position,.45)], fov:50, ap:.3, foc:X => X.eyeP}],
    [19.4, {eye:[X => V3(-13,12,19), X => V3(-11,13,19)], at:[[0,1,-1],[0,1,-1]], fov:56, ap:.02, foc:[0,1,0]}],
    [26, {eye:[[2.6,.8,8],[1.6,.9,8.6]], at:[[-.4,3,-1],[-.4,4,-2]], fov:60, ap:.05, foc:X => X.pc}],
    [30.6, {eye:[X => X.eyeP.clone().addScaledVector(V3(.4,0,-1),2.6), X => X.eyeP.clone().addScaledVector(V3(.5,0,-1),2.3)], at:[X => X.eyeP.clone().add(V3(0,.05,0)), X => X.eyeP.clone().add(V3(0,.05,0))], fov:46, ap:.4, foc:X => X.eyeP}],
    [34, {eye:[[4.6,1.6,6.2],[4,1.5,5.8]], at:[[-1.8,1.5,1],[-2,1.2,.9]], fov:54, ap:.08, foc:X => X.pc}],
    [40.8, {eye:[[-1,1,3.6],[-1.2,1,3.4]], at:[X => X.pc.clone().add(V3(.5,.1,-.3)), X => X.pc.clone().add(V3(.5,.1,-.3))], fov:48, ap:.25, foc:X => X.pc}],
    [46, {eye:[X => V3(-5.4,1.6,4), X => V3(-9,7.6,14)], at:[[0,1.7,0],[0,2.6,-1]], fov:54, ap:.05, foc:[0,2,0], fo:3}]],
  cues:[[13.3,X => { X.snd('fx/eye_set',.6,.8); X.emit('poof', V3(0,2,0), {n:8, flat:true, v:[0,.2,0], sp:1, r:.2, size:.25, life:.7, col:'#d8dcc4', add:false, op:.4}); }],...[16.9,19.8,22.6,25.5,28.4].map((a, i) => [a, X => X.snd('fx/slam',.42-.05*i,.4)]),[17.2,X => { X.snd('fx/answer',.8,.8); X.flash(V3(0,2.4,.6), '#dff0ff', .35, 1.2); X.shake(.4); X.emit('end_rod', V3(0,2.2,0), {n:26, r:.4, sp:3, v:[0,1,0], size:.13, life:1.6, col:'#e8dcff'}); }],[24.6,X => X.snd('chorus_moth/ambient',.5)],[27.6,X => X.snd('wyrm/ambient',.6,1.1)],[32.4,X => X.snd('breath_grazer/ambient',.5)],[36.4,X => X.snd('wyrm/ambient',.5)],[42,X => X.snd('chorus_moth/ambient',.5,1.2)],[50.2,X => X.snd('breath_grazer/exhale',.5)]]});
}
