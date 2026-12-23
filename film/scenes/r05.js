// Scene 5, The Fall, on real terrain: a rim, floating lakes and lanes of water from the world with seed 20261214, round
// x 4400, z 3723 (film/worlds/fall, baked by film/world.py). Heights are the world's own. The hole through the island is cut by
// film/edits/fall.json. The scene's clock starts 6 s in: `t` in upd is the film's time + 6.
{
const {scene, SET, TH, V3, ss, seg, cl, lerp, kf, line, hn, rng, hero} = window.TR, W = window.WK;
scene('r05a', {dur:56, biome:'deep_shelf', air:true,
  look:{top:'#04101e', hor:'#0a2536', low:'#01030a', glow:'#123a4c', stars:0, neb:0, hemi:.36, hemiSky:'#7fa8d0', hemiGnd:'#4a3a68', key:1.3, keyCol:'#a8dcff', keyAt:[3,30,8], rim:.7, rimCol:'#6a8cff', rimAt:[-8,4,-9], shadow:24, far:90, fog:[30,210], shaft:'#2c6a86', shLen:30, ex:1.2, bloom:.13, con:.35, sat:1.16, gr:.004, motes:260, moteR:16, moteH:16, moteSize:.06, moteCol:'#a8f0ff', moteK:.8, ap:.4},
  set(X){
    const R = X.R = SET.real(X, 'fall', {at:[4399.5, 0, 3709.5]}); X.L = [{inside:p => R.wet(p)}];
    X.D = X.mob('void-drifter', {s:2.6}); X.o = [X.mob('void-drifter', {s:.9}), X.mob('void-drifter', {s:.75})]; X.P = hero(X, {air:true}); X.lan = X.P.lantern('lantern', '#ffc98c', .35, 12); X.face = X.lamp(V3(), '#ffd9b8', .14, 4); X.glow = X.lamp(V3(), '#d890ff', 0, 22); X.dg = X.lamp(V3(), '#ff9ae8', 0, 16);
    X.look0 = Object.assign({}, X.look); X.fs = [0,1,2,3,4,5,6,7,8].map(i => X.mob('moonfish', {s:.5+.2*hn(i,1,1)}));
  },
  upd(now, X){
    const t = now + 6, P = X.P, D = X.D, H = X.H = [[5,2,72,14],[6,2,64,14],[7.6,2.1,50,14],[9.8,2,29,14.1],[14,2.2,-6,14],[17,2,-29.6,14],[17.6,2,-33,14],[19.6,2.4,-37.2,14.3],[21.6,2.8,-40.6,14.6],[22.4,3,-44.5,14.6],[25,3.6,-51.5,14.2],[29,4.6,-59.5,14],[31,5.2,-62.6,13.8],[31.8,5.5,-63.7,13.8],[33.4,6,-64.2,13.4]];
    // the Drifter: up out of the dark to meet the fall, then away among the lakes
    const K = [[24,-34,-104,38],[27,-20,-90,26],[30,-2,-72.5,16],[31.4,5,-66.2,13.6],[33.4,7.5,-65.6,14.8],[37,10,-63,22],[42,8,-57,38],[46,13,-47,60],[49,22,-36,81],[51.6,17,-25,98],[54,8,-15,113],[57,4,-5,132],[62,14,14,162]];
    D.fly(K, Math.max(24,t), {mid:.6, bank:.8, min:3, pitch:.8}); D.g.visible = t > 24; D.seq2([[24,'swim'],[31.2,'splash',.8],[32.4,'ridden'],[45,'boost'],[47.6,'ridden'],[56,'boost'],[58,'ridden']], t, .4);
    X.o.forEach((o, i) => { const c = u => { const p = line(K, Math.max(24,u)-.5*i), a = u*.55+i*2.6; return [p.x+Math.cos(a)*(5+i), p.y-1+Math.sin(u*.8+i)*1.4, p.z+Math.sin(a)*(5+i)]; }; o.fly([-1,-.5,0,.5,1].map(d => [t+d, ...c(t+d)]), t, {mid:.1, min:.6}); o.seq2([[0,'swim']], t+i); o.g.visible = t > 25; });
    const f = V3(0,0,1).applyQuaternion(D.g.quaternion), up = V3(0,1,0).applyQuaternion(D.g.quaternion), sd = D.g.position.clone(), pt = P.parts; P.reset(); P.raw = false; const k = Math.sin, E = new TH.Euler(), q = new TH.Quaternion();
    const c = line(H, Math.min(t,33.4)), ride = ss(seg(t,31.1,31.7)), sit = ss(seg(t,41,43)), water = X.L.some(L => L.inside(c)) && t < 30;
    // the falling body turns about its middle: on its back, over, and spread wide; slow and loose in the water; still when it is caught
    const tw = t < 17 ? 1 : t < 22.4 ? .25 : .55; E.set(kf([[0,.2,0,0],[2,-1.1,0,0],[6,-1.6,0,0],[12.4,-1.9,0,0],[14,-4.2,0,0],[16.6,-4.9,0,0],[19.5,-5.6,0,0],[22,-6.6,0,0],[26,-7.5,0,0],[31,-7.85,0,0]], t).x, k(t*.7)*.5 + t*.12, k(t*.9)*.35*tw, 'YXZ'); q.setFromEuler(E);
    const air = q.clone(), pos = c.clone().sub(V3(0,1,0).applyQuaternion(air));
    // lying along the Drifter's back, then sitting up
    const lie = D.g.quaternion.clone().multiply(new TH.Quaternion().setFromEuler(new TH.Euler(lerp(-1.42,0,sit), 0, 0))), on = sd.clone().addScaledVector(up, lerp(.75,.12,sit)).addScaledVector(f, lerp(.9,-.1,sit)); P.g.quaternion.copy(air).slerp(lie, ride); P.g.position.copy(pos).lerp(on, ride);
    const fl = (1-ride)*tw, F = 9.5; pt.right_arm.rotation.set(-2.2*fl + k(t*F)*.5*fl - .3*(1-tw), 0, -1.15*fl - k(t*F*.8)*.3*fl - .1); pt.left_arm.rotation.set(-2*fl + k(t*F+2)*.5*fl - .3*(1-tw), 0, 1.15*fl + k(t*F*.9+1)*.3*fl + .1); pt.right_leg.rotation.set(k(t*F*.7)*.55*fl - .35*fl, .1, .14*fl); pt.left_leg.rotation.set(k(t*F*.7+2.4)*.55*fl + .2*fl, -.1, -.14*fl);
    if (ride > 0){ const st = ss(seg(t,37.6,38.6))*(1-ss(seg(t,40.6,41.2))), s2 = seg(t,51,52)*(1-seg(t,55,56)); pt.right_arm.rotation.set(lerp(-.1,-.9,sit)*ride - .9*s2, 0, (-.35-.9*st)*ride + k(t*2.4)*.16*st - .9*s2); pt.left_arm.rotation.set(lerp(-.1,-.9,sit)*ride - .9*s2, 0, .3*ride + .9*s2); pt.right_leg.rotation.set(-1.35*sit, .3*sit, 0); pt.left_leg.rotation.set(-1.35*sit, -.3*sit, 0); }
    P.pos.copy(P.g.position).y -= 50; P.H = 0; P.wind = water ? V3(0,.7,0) : ride ? V3().addScaledVector(f,-.5*sit).add(V3(0,.05,0)) : V3(0, 2.4, 0); P.lspd = 0; P.env = {is_on_ground:false}; P.hang = V3(.25, lerp(1, -1, water ? 1 : t < 17 ? 0 : t < 24.2 ? 1 : lerp(1, 0, seg(t,24.2,24.6)) + ride), .1);
    if (ride < .5) P.gaze(t < 9 ? V3(0,140,0) : P.g.position.clone().add(V3(0,-8,3)), .5); else if (t < 40.6){ pt.head.rotation.set(.3 + .08*k(t*.9), .5*k(t*.55)*ss(seg(t,33,35)), 0, 'YXZ'); pt.hat.rotation.copy(pt.head.rotation); P.gx = .3; P.gy = 0; } else P.gaze(t < 41 ? sd.clone().addScaledVector(f,5) : t < 50 ? V3(-20,-26,90) : V3(30,50,190), .8); X.lan.color.set('#ffc98c');
    // rushing air, bubbles, and light under the water
    X.pc = P.g.position.clone().add(V3(0,1.1,0).applyQuaternion(P.g.quaternion)); X.eyeP = P.g.position.clone().add(V3(0,1.62,0).applyQuaternion(P.g.quaternion)); X.wet = water; X.fwd = V3(0,0,1).applyQuaternion(P.g.quaternion); X.toes = V3(0,-1,0).applyQuaternion(P.g.quaternion); X.lan.intensity *= 1 - .45*seg(t,22,26);
    if (t < 17 && t > 1) X.pour('air', 26, n => X.emit('cloud', X.pc.clone().add(V3((Math.random()-.5)*14,-5,(Math.random()-.5)*14)), {n:1, r:0, v:[0,7,0], sp:.3, life:1, size:.28, col:'#a8dff0', op:.35, drag:0}));
    if (t > 22.4 && t < 29) X.pour('drops', 50, n => X.emit('falling_water', X.pc, {n, r:1.2, v:[0,-3,0], sp:1, size:.16, life:1, g:3, col:'#8ff0ff'}));
    if (water) X.pour('bub', 34, n => X.emit('bubble', X.pc, {n, r:.8, v:[0,2.2,0], sp:.7, size:.18, life:1.3, col:'#d8fbff'}));
    X.glow.position.copy(sd).y -= 2; X.glow.intensity = 9*1.1*ss(seg(t,25.5,29))*(1-.6*seg(t,34,38)); X.dg.position.copy(sd).addScaledVector(up,2.6).addScaledVector(f,1.5); X.dg.intensity = 9*.13*ss(seg(t,28,31))*(t > 34.6 && t < 38.6 ? .45 : 1); X.face.position.copy(X.eyeP).add(V3(0,0,1).applyQuaternion(P.g.quaternion).multiplyScalar(1.1)); if (t >= 22.2 && t < 24.2) X.face.position.copy(X.pc).add(V3(-1.3,-1.6,1.9)); if (t >= 24.2 && t < 30.6) X.face.position.copy(X.pc).add(t < 27.6 ? V3(-1.1,-.6,1.5) : V3(-.9,-1.3,1.1)); X.face.intensity = 9*.05*(t > 22 && t < 24.2 ? 5 : t >= 24.2 && t < 27.6 ? 2.6 : t < 30.6 && t > 27 ? 5 : t > 34.6 && t < 38.6 ? .4 : 1);
    X.fs.forEach((m, i) => { const w = u => { const a = u*(.3+.1*hn(i,2,2))+i*.7, r = 5+7*hn(i,3,3); return [2+Math.cos(a)*r*.6, -34-5*hn(i,4,4)+Math.sin(u+i)*.4, 14+Math.sin(a)*r*.6]; }; m.fly([-1,-.5,0,.5,1].map(d => [t+d, ...w(t+d)]), t, {mid:.1, min:.5}); m.seq2([[0,'swim']], t+i*.3); m.g.visible = t > 9 && t < 24; });
    // the deeper, the darker; blue and close under water
    const cw = X.camWet ? 1 : 0, dk = seg(t,4,28)*(1-.55*seg(t,40,50)), L = X.look, A = X.look0, mix = (a, b, u) => new TH.Color(a).lerp(new TH.Color(b), u); L.fog = cw ? [6,46] : [30, lerp(230,170,dk)]; L.hor = cw ? mix('#0d5a72','#0d5a72',0) : mix('#0a2838','#030a16',dk); L.low = cw ? mix('#063348','#063348',0) : mix('#04101c','#010208',dk); L.top = cw ? mix('#2a98ac','#2a98ac',0) : mix('#0a2a3e','#020712',dk); L.glow = cw ? mix('#2a98ac','#2a98ac',0) : mix('#1f5468','#051220',dk); X.key.intensity = lerp(1.3,.75,dk); L.shaft = mix('#2c6a86', '#071826', cw ? 0 : ss(seg(t,8,25))*(1-.5*seg(t,42,52)));
  },
  shots:[
    [0, {eye:[[.6,18.5,16.4],[1.2,20,15.6]], at:[[2.2,40,13.8],[2.1,36,14]], fov:64, fi:.7, ap:.02, under:1}],
    [3.7, {eye:[[-9,13,26],[-9,9,25]], at:[X => X.pc.clone().add(V3(3,3,0)), X => X.pc.clone().add(V3(2,2,0))], fov:58, ap:.02, under:1, foc:X => X.pc}],
    [6.4, {eye:[X => X.eyeP.clone().addScaledVector(X.fwd,2.3).addScaledVector(X.toes,1.9).add(V3(.5,0,0)), X => X.eyeP.clone().addScaledVector(X.fwd,1.9).addScaledVector(X.toes,1.5).add(V3(-.4,0,0))], at:[X => X.eyeP, X => X.eyeP], fov:46, ap:.12, under:1, foc:X => X.eyeP}],
    [8.4, {eye:[X => X.pc.clone().add(V3(2.6,7.5,3)), X => X.pc.clone().add(V3(1.6,6,2.4))], at:[X => X.pc.clone().add(V3(0,-9,-2)), X => X.pc.clone().add(V3(0,-7,-1))], fov:62, ap:.02, under:1, foc:X => X.pc}],
    [10.2, {eye:[[-7,-26.6,24],[-6,-27.8,23]], at:[[2,-25,14],[2,-29,14]], fov:50, ap:.02, under:1}],
    [11.5, {eye:[X => X.pc.clone().add(V3(2.6,-.9,-3.2)), X => X.pc.clone().add(V3(3,.3,-2.6))], at:[X => X.pc, X => X.pc], fov:52, ap:.06, under:1, foc:X => X.pc}],
    [15.8, {eye:[[-3,-50,21.5],[-3.6,-52,22]], at:[X => X.pc, X => X.pc], fov:56, ap:.02, under:1}],
    [18.2, {eye:[X => X.pc.clone().add(V3(-6,-5,8)), X => X.pc.clone().add(V3(-4.6,-3.6,6))], at:[X => X.pc.clone().add(V3(0,1,0)), X => X.pc.clone().add(V3(0,.8,0))], fov:58, ap:.02, under:1, foc:X => X.pc}],
    [21.6, {eye:[[-6,-76,27],[-1,-72,23]], at:[X => X.D.g.position.clone().lerp(X.pc,.5), X => X.D.g.position.clone().lerp(X.pc,.55)], fov:52, ap:.02, under:1, foc:X => X.D.g.position}],
    [24.6, {eye:[[14.5,-63.6,21],[15.5,-63.2,21.5]], at:[X => X.pc.clone().add(V3(0,1.6,0)), X => X.pc.clone().add(V3(0,1.9,0))], fov:58, ap:.02, under:1, foc:X => X.pc}],
    [28.6, {eye:[X => X.eyeP.clone().addScaledVector(X.fwd,.95).addScaledVector(X.toes,1.9).add(V3(.9,0,.5)), X => X.eyeP.clone().addScaledVector(X.fwd,.75).addScaledVector(X.toes,1.7).add(V3(1.2,0,.3))], at:[X => X.eyeP.clone().addScaledVector(X.fwd,.5), X => X.eyeP.clone().addScaledVector(X.fwd,.55)], fov:52, ap:.12, under:1, foc:X => X.eyeP}],
    [32.6, {eye:[X => X.D.g.position.clone().add(V3(5.4,3,3)), X => X.D.g.position.clone().add(V3(5.2,2.6,.4))], at:[X => X.D.g.position.clone().add(V3(1,1.5,-1)), X => X.D.g.position.clone().add(V3(1,1.8,-1))], fov:48, ap:.06, under:1, foc:X => X.D.g.position}],
    [37.4, {eye:[X => X.D.g.position.clone().add(V3(-7,3.6,7.5)), X => X.D.g.position.clone().add(V3(-8,3,6.4))], at:[X => X.D.g.position.clone().add(V3(2.6,.8,-2.6)), X => X.D.g.position.clone().add(V3(2.6,1.2,-2.6))], fov:58, ap:.02, under:1, foc:X => X.D.g.position}],
    [44, {eye:[[2,-17,109],[-3,-13,113]], at:[X => X.D.g.position, X => X.D.g.position], fov:44, ap:.02, under:1, follow:9}],
    [49, {eye:[X => X.D.g.position.clone().add(V3(-6,2.4,7.4)), X => X.D.g.position.clone().add(V3(-10,2,12.5))], at:[X => X.D.g.position.clone().add(V3(5,2,-5)), X => X.D.g.position.clone().add(V3(5,6,-5))], fov:54, ap:.02, under:1, fo:2.4}]],
  cues:[[11.02,X => { X.snd('fx/plunge'); X.emit('bubble_pop', V3(2,-29.8,14), {n:90, r:1.2, sp:5, v:[0,6,0], g:9, size:.45, life:1.1, col:'#c8fbff'}); X.shake(1.4); }],[16.2,X => { X.snd('void_drifter/splash',.6,1.2); X.emit('falling_water', V3(3,-44.5,14.6), {n:70, r:1.4, sp:3, v:[0,-3,0], g:7, size:.3, life:1.2, col:'#a8f4ff'}); }],[19.6,X => X.snd('void_drifter/ambient',.45,.8)],[23.2,X => X.snd('void_drifter/ambient',.9,.9)],[25.3,X => { X.snd('fx/land',.35,.8); X.shake(.5); X.emit('glow', X.pc, {n:20, r:1, sp:2, v:[0,.6,0], size:.16, life:1.2, col:'#ffb0f4'}); }],[29.4,X => X.snd('void_drifter/ambient',.7,1.1)],[35.4,X => X.snd('void_drifter/ambient',.6,1.35)],[39,X => X.snd('void_drifter/leap',.6)],[44.4,X => X.snd('void_drifter/ambient',.8)],[50,X => X.snd('void_drifter/leap',.6,.9)],[52.4,X => X.snd('void_drifter/ambient',.7,1.2)]]});
// The sword: the traveller on the same rim, walking, two cuts and a guard, close enough to see how it is held.
scene('r05b', {dur:14, biome:'deep_shelf',
  look:{top:'#0c3444', hor:'#2a6a80', low:'#0a2430', glow:'#3f8fa4', stars:0, neb:0, hemi:.42, hemiSky:'#9fd0ea', hemiGnd:'#6a6a5c', key:1.25, keyCol:'#fff0d0', keyAt:[-14,17,-9], rim:.6, rimCol:'#7ab8ff', rimAt:[12,8,10], shadow:16, far:120, fog:[30,150], shLen:30, ex:1.1, bloom:.18, motes:120, moteR:12, moteH:8, moteSize:.05, moteCol:'#c8f0ff', moteK:.6, ap:.3},
  set(X){ X.R = SET.real(X, 'fall', {at:[4381.5, 0, 3713.5]}); X.P = hero(X, {step:'fx/step', wind:() => V3(-1.2, .1, .5)}); X.sword = X.P.hold('sword'); X.fill = X.lamp(V3(), '#ffe2c0', .1, 6); },
  upd(t, X){
    const P = X.P, K = [[0,57,66,15.5],[1,54.6,66,15.4],[5,46.5,66,14.4],[14,46.5,66,14.4]], pt = P.parts; P.go(K, t, {yaw:t > 5 ? -1.75 : undefined}); P.g.position.y = P.pos.y = X.R.ground(P.pos.clone().setY(70));
    // the game's own arm for a held thing: half the swing of a walk, and a little forward
    const a = pt.right_arm.rotation; a.x = a.x*.5 - Math.PI/10; P.env = {};
    const up = ss(seg(t,5.6,6.3))*(1-ss(seg(t,11.6,12.6))); P.swing(seg(t,7,7.75)); P.swing(seg(t,8.5,9.3), -1); if (!(t > 7 && t < 7.75) && !(t > 8.5 && t < 9.3)) a.set(lerp(a.x,-.85,up), lerp(a.y,-.25,up), lerp(a.z,0,up));
    pt.left_arm.rotation.x -= .35*up; pt.left_arm.rotation.z += .12*up; P.crouch(0); P.gaze(t < 5 ? P.pos.clone().add(V3(-8,1.4,-.6)) : V3(20,60,8), .8); X.fill.position.copy(P.pos).add(V3(-1.6,1.7,2.2));
  },
  shots:[
    [0, {eye:[X => X.P.pos.clone().add(V3(-4.2,1.1,3)), X => X.P.pos.clone().add(V3(-3.4,1,3))], at:[X => X.P.pos.clone().add(V3(0,1,0)), X => X.P.pos.clone().add(V3(0,1,0))], fov:44, ap:.2, foc:X => X.P.chest()}],
    [3.2, {eye:[X => X.P.pos.clone().add(V3(.4,1.15,-3)), X => X.P.pos.clone().add(V3(-.6,1.1,-2.8))], at:[X => X.P.pos.clone().add(V3(-.2,.95,0)), X => X.P.pos.clone().add(V3(-.2,.95,0))], fov:40, ap:.25, foc:X => X.P.chest()}],
    [5.8, {eye:[X => X.P.pos.clone().add(V3(-3.2,1.5,-2.4)), X => X.P.pos.clone().add(V3(-3.6,1.2,-1.8))], at:[X => X.P.chest(), X => X.P.chest()], fov:46, ap:.2, foc:X => X.P.chest()}],
    [10, {eye:[X => X.P.pos.clone().add(V3(3.4,2.1,-1.8)), X => X.P.pos.clone().add(V3(4.2,2.3,-2))], at:[X => X.P.pos.clone().add(V3(-2,1.1,.4)), X => X.P.pos.clone().add(V3(-2,1.2,.4))], fov:52, ap:.15, foc:X => X.P.chest()}]],
  cues:[[7.28, X => X.snd('fx/whoosh',.7)],[8.8, X => X.snd('fx/whoosh',.7,1.1)]]});
}
