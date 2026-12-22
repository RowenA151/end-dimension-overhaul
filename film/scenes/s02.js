// Scene 2, Far Shore: the Wastes look empty; they aren't. The small ones follow, make friends, and give the first warning.
{
const {scene, SET, TH, V3, ss, seg, cl, lerp, kf, line, yaw, arc, hn, hero} = window.TR, W = window.WK;
const item = (X, n, s=.03) => { const i = W.itemModel(n, s); X.s.add(i); i.visible = false; return i; };
scene('s02a', {dur:73, biome:'end_wastes',
  look:{top:'#061226', hor:'#2f8096', low:'#03070c', glow:'#86e0e6', hemi:.34, hemiSky:'#8fd0e8', hemiGnd:'#6a5090', key:2.7, keyCol:'#ffe2b4', keyAt:[15,19,-17], rim:.9, rimCol:'#9a86ff', rimAt:[-12,8,12], shadow:24, far:90, fog:[26,190], shaft:'#7fc4d4', shLen:50, ex:.9, bloom:.15, motes:220, moteR:16, moteH:9, moteSize:.045, ap:.4},
  set(X){
    SET.isle(X, 40, {hill:3.4, flat:12, deep:18, seed:9, top:n => n < .13 ? 'worn_end_stone' : n > .97 ? 'ashen_moss' : 'end_stone'});
    // the shelter: a leaning slab of old rock, open to the camera's side
    for (let x=8;x<=13;x++) for (let z=-7;z<=-4;z++){ const h = x < 9 ? 0 : z < -5 ? 4 : 0; for (let y=1;y<=h;y++) if (hn(x,y,z) > .04) X.put(x, y, z, hn(x,y,z) > .75 ? 'worn_end_stone' : 'end_stone'); } for (let x=8;x<=13;x++) for (let z=-7;z<=-2;z++) if (Math.hypot((x-10.5)*.8, z+5) < 3.2){ X.put(x, 5, z, hn(x,2,z) > .7 ? 'worn_end_stone' : 'end_stone'); if (z < -3) X.put(x, 6, z, 'end_stone'); } for (let y=1;y<5;y++) X.put(13, y, -4, 'end_stone');
    for (const [x, z, h] of [[-9,-8,5],[-8,-9,3],[-10,-7,2],[3,-10,3],[4,-11,6],[5,-10,4],[-3,12,2],[14,8,4],[15,9,2],[-16,-3,3]]) SET.spike(X, x, X.floor(x,z)+1, z, h, hn(x,z,2) > .5 ? 'worn_end_stone' : 'end_stone', true);
    for (const [x, z] of [[0,0],[1,0],[0,1],[-1,1],[0,-1],[1,1]]) X.put(x, 0, z, 'breath_moss'); X.put(-6,1,-1,'end_stone'); X.put(-7,1,-1,'worn_end_stone'); X.put(-7,1,-2,'end_stone'); X.put(-7,2,-2,'end_stone_brick_slab');
    SET.strew(X, [['chorus_litter',12],['spore_puff',6],['end_cobblestone',7],['short_chorus_grass',1]].filter(q => window.BLK.blocks[q[0]]), 30, {clear:(x,z) => Math.abs(z-3) < 3 && x > -22 && x < 14 || Math.hypot(x,z) < 5 || Math.hypot(x-9,z+1) < 7});
    SET.chorus(X, -14, -12, 1.3); SET.chorus(X, -18, 11, 1); SET.chorus(X, 17, -13, 1.2); SET.chorus(X, 22, 3, 1); SET.chorus(X, -27, -4, 1.1);
    SET.far(X, [[-62,-6,-60,16],[20,4,-86,19],[70,-10,-58,17],[-24,14,-120,20],[95,16,-110,22],[-90,8,20,18]]);
    X.S = [1.15,.95,.8,1].map(s => X.mob('scutter', {s})); X.F = Array.from({length:9}, (_, i) => X.mob('skyray', {s:.9+.3*hn(i,1,1)})); X.D = X.mob('cluster-dragon', {s:1.5}); X.W = [X.mob('puffwisp', {s:1.1}), X.mob('puffwisp', {s:.8})]; X.P = hero(X, {wind:t => V3(-.55-.25*Math.sin(t*.6), .1, .35)}); X.P.lantern('lantern', '#ffb870', .1, 7); X.f = item(X, 'chorus', .026); X.pl = item(X, 'pearl', .026);
    X.G = (x, z) => V3(x, X.floor(x, z), z); X.fl = x => { let b = -9; for (let k=0;k<=8;k++) b = Math.max(b, 0); return b; };
  },
  upd(t, X){
    const P = X.P, S = X.S, G = (T, x, z) => { const y = Math.abs(x) < 14 && Math.abs(z) < 12 ? 0 : X.floor(x, z); return [T, x, y, z]; };
    // the traveller: along the shore, a stop, a crouch, then the run for cover
    P.go([G(0,-23,5.6),G(4,-17,4.6),G(8,-10.6,3.6),G(12,-5,3.2),G(16.5,.6,2.9),G(18.4,1.9,2.6),G(19,2,2.6),G(51,2,2.6),G(51.5,2.3,2.2),G(54.4,10.3,-2.6),G(54.9,10.6,-3.4),G(73,10.6,-3.4)], t, {yaw:t > 19.6 && t < 38 ? -1.75 : t > 38 && t < 48 ? .4 : t >= 48 && t < 50.6 ? 2.4 : t > 55 ? .25 : undefined, turn:t < 23 ? 3 : 6});
    const kn = ss(seg(t,24.4,25.6))*(1-ss(seg(t,37.4,38.4))), hide = ss(seg(t,54.9,55.6)); P.crouch(kn*1.5 + hide*1.1*(1-ss(seg(t,63.5,65)))); if (kn > 0) P.g.position.y -= .2*kn;
    const give = seg(t,26,27)-seg(t,31.4,32.2), take = seg(t,35.8,36.4)-seg(t,37.4,38); P.parts.right_arm.rotation.x += -1.05*ss(give) - .9*ss(take);
    // the Scutters: one behind every step, balls the moment they're seen, then braver
    const run = i => [[51,...[[-.2,1.9],[-1.6,.2],[-2.6,1.6],[-.6,-1.2]][i]],[52.4+i*.12,3+i*.5,.6-i*.4],[54.2+i*.2,8.6+i*.7,-2.2-i*.3],[55+i*.2,9.4+i*.9,-3.9-i*.35],[73,9.4+i*.9,-3.9-i*.35]];
    const K = [[[0,-24,5.4],[8.6,-13.4,3.8],[12,-8.4,3.2],[18.6,-1.6,3],[19.5,-1.4,3],[26.5,-1.4,3],[29.2,.35,2.35],[32.6,.35,2.35],[33.4,.1,1.3],[36.6,.1,1.3],[38,-.2,1.9],[50.6,-.2,1.9]],
      [[0,-26,6.4],[9,-15,4.6],[12.6,-10,2.2],[18.7,-3.4,2.3],[27.4,-3.4,2.3],[30.6,-1.2,1.5],[34,-1.6,.2],[50.6,-1.6,.2]],
      [[0,-4.4,-1.8],[13.2,-4.4,-1.8],[14.2,-4.6,.2],[18.8,-4,3.9],[28.4,-4,3.9],[31.6,-2.6,1.6],[50.6,-2.6,1.6]],
      [[0,-6.4,-3],[14,-6.4,-3],[15.4,-5.6,-1],[18.8,-5,.4],[29,-5,.4],[33,-.6,-1.2],[50.6,-.6,-1.2]]];
    S.forEach((o, i) => { const k = K[i].filter(q => q[0] <= 50.6).concat(run(i)).map(([T, x, z]) => G(T, x, z)), p = kf(k, t), v = kf(k, t+.12).sub(kf(k, t-.12)), roll = t > 53.3+i*.15 && t < 54.9+i*.2; v.y = 0; if (v.length() > .02) o.at(p, Math.atan2(v.x, v.z)); else { o.at(p); if (t > 19 && t < 51) o.g.rotation.y += Math.atan2(Math.sin(yaw(p, i && t > 30 && t < 38 ? S[0].g.position : P.g.position)-o.g.rotation.y), Math.cos(yaw(p, i && t > 30 && t < 38 ? S[0].g.position : P.g.position)-o.g.rotation.y))*Math.min(1, X.dt*4); }
      const j = i*.09, q0 = [26.2,27.2,28.2,28.8][i], arr = [29.2,30.6,31.6,33][i];
      o.seq2([[0,i > 1 ? 'idle_groom' : 'run'],[8,i > 1 ? 'idle_sniff' : 'walk'],[13.2+i*.3,'run'],[18.8,'idle'],[19.9+j,'curl_in'],[20.4+j,'curled'],[q0-.7,'uncurl'],[q0,'walk'],[arr,i ? 'idle_sniff' : 'eat'],...(i ? [] : [[32.6,'run'],[33.4,'forage'],[36.8,'walk']]),[38,i%2 ? 'idle_groom' : 'idle_sniff'],[43,i%2 ? 'forage' : 'idle_groom'],[46.2+j,'idle'],[51,'run'],[53.3+i*.15,'curled_roll'],[55+i*.2,'curled'],[65+i*.7,'uncurl'],[65.8+i*.7,'idle_sniff']], t, .15);
      // all heads up at once: the warning
      const up = ss(seg(t,46.2+j*2,46.6+j*2))*(1-ss(seg(t,51,51.2))), h = o.bone('head'); if (up > 0){ o.g.rotation.order = 'YXZ'; o.g.rotation.x = -.5*up; o.g.position.y += .12*up; if (h) h.rotation.x += -.5*up; } else o.g.rotation.x = 0; });
    // what hangs over them, and what passes through
    X.W.forEach((w, i) => { const c = [[-7,3.4,-4],[5,4.6,-7]][i], r = t > 47 ? (t-47)*.5 : 0; w.at(V3(c[0]+Math.sin(t*.13+i)*1.6-r*.4, c[1]+Math.sin(t*.9+i*2)*.3+r*.9, c[2]+Math.cos(t*.11+i)*1.3-r), t*.1+i); w.seq2([[0,i ? 'idle_twirl' : 'idle'],[20,'idle_curl'],[30,'idle_pulse'],[47,'drift']], t); });
    const sch = [[36,-46,13,-30],[38.6,-20,7.6,-9],[40.4,-6,4.6,-1.5],[42,4.6,4.2,1],[43.6,9,6.4,8.4],[45.2,1,8,13],[46.6,-9,8.4,9],[48.4,-19,9.6,-4],[50,-36,14,-22],[53,-74,24,-52]]; X.F.forEach((f, i) => { const a = i*2.4, r = 2.6*(.4+.6*hn(i,2,7)), w = .5+.25*hn(i,3,5), u = t > 48 ? 1+(t-48)*.9 : 1; f.g.visible = t > 35.6 && t < 54; f.fly(sch.map(k => { const q = k[0]*w+a; return [k[0]+i*.07, k[1]+Math.cos(q)*r*u, k[2]+Math.sin(q*1.3+i)*r*.45*u, k[3]+Math.sin(q)*r*u]; }), t, {mid:.3, bank:1.1, min:1}); f.seq2([[0,'swim',1,i*.3],[40+i*.15,'glide'],[43.4,'swim',1,i*.2],[47.6+i*.05,'dart']], t); });
    const O = X.f, E = X.pl; O.visible = t > 26 && t < 31.2; P.g.updateMatrixWorld(true); const hand = P.parts.right_arm.localToWorld(V3(0,-.74,.1)); O.position.copy(hand); O.rotation.y = 1; O.scale.setScalar(.026/.026*(1-.6*seg(t,29.6,31.2)));
    const e0 = V3(.5,.2,.9), pu = t-34.9; E.visible = pu > 0 && t < 38.2; E.position.copy(e0).add(V3(.35*cl(pu*2), .15+Math.max(0, 1.6*pu-3.4*pu*pu)+Math.sin(t*2.4)*.04, .3*cl(pu*2))); if (t > 36) E.position.lerp(hand, ss(seg(t,36,36.6))); E.rotation.y = t*1.6;
    // the thing they heard first
    const D = X.D, dr = D.g.position; D.g.visible = t > 47; D.fly([[47,46,34,-70],[51,30,25,-40],[53.9,21,18,-23],[56.4,8,13,-4.5],[58.2,-4,12,8],[60.3,-19,15,21],[62.4,-44,19,40],[65,-74,27,20],[69,-62,36,-66],[73,-30,40,-110]], t, {mid:2.4, bank:1.1}); D.seq2([[0,'glide'],[53,'fly'],[54.6,'glide'],[58.6,'fly',1.15],[63,'soar']], t, .5);
    if (t < 7) P.gaze(V3(30,6,-60), .6); else if (t > 13.6 && t < 17) P.gaze(P.g.position.clone().add(V3(4,1.2,-1.5))); else if (t > 20 && t < 38.6) P.gaze(t > 35 ? E.position : S[0].g.position.clone().add(V3(0,.1,0))); else if (t > 38.6 && t < 45) P.gaze(X.F[0].g.position); else if (t > 45 && t < 48.2) P.gaze(S[0].g.position); else if (t > 48.2 && t < 51) P.gaze(V3(40,24,-44)); else if (t > 55.2) P.gaze(t > 68 ? S[0].g.position : dr);
    if (t > 55.8 && t < 59.6) X.pour('dust', 60, n => X.emit('poof', V3(8,.2,-1), {n, r:7, flat:true, v:[-4.5,1.1,3.4], sp:1.4, size:.5, life:1.2, col:'#d8dcb4', add:false, op:.3}));
    X.d = dr.clone(); X.s0 = S[0].g.position.clone().add(V3(0,.25,0)); X.school = X.F[0].g.position.clone().lerp(X.F[4].g.position, .5);
  },
  shots:[
    [0, {eye:[[-33,6.2,15],[-27.5,4.6,13.4]], at:[[-19,3.4,-2],[-12,2.6,-3]], fov:42, fi:1.4, ap:.06, foc:X => X.P.chest()}],
    [7.6, {eye:[[-7.4,1.25,5.8],[-.6,1.2,5.6]], at:[[-11.8,1.15,3.4],[-5.6,1.1,2.9]], fov:40, foc:X => X.P.chest(), ap:.8, lin:1}],
    [12.9, {eye:[[-1.9,.5,-4.4],[-1.5,.55,-3.9]], at:[[-4.4,.75,1.5],[-2.2,.8,2]], fov:44, foc:(X, t) => X.S[2].g.position.clone().lerp(X.P.chest(), .15), ap:.7}],
    [18.4, {eye:[[5.6,1.55,4.6],[4.9,1.45,4.3]], at:[[-.4,.75,2.6],[-.8,.6,2.6]], fov:42, foc:(X, t) => t < 20.6 ? X.P.chest() : X.S[0].g.position, ap:.55}],
    [23.8, {eye:[[-1.9,.5,5.6],[-1.2,.5,5]], at:[[.6,.62,2.4],[.9,.66,2.3]], fov:40, foc:X => X.s0, ap:.8}],
    [31.6, {eye:[[-2.6,.55,3.7],[-2.1,.5,3.2]], at:[[.6,.4,1.4],[.75,.5,1.6]], fov:42, foc:X => X.s0, ap:.8}],
    [38.2, {eye:[[4.6,.9,7.6],[5.4,.7,6.4]], at:[[-1,4,0],[1.6,3.4,1]], fov:62, foc:X => X.P.chest(), ap:.12}],
    [42.4, {on:X => X.school, a:[62,-14,10.5], b:[104,-6,9], fov:50, follow:5, under:1, ap:.2}],
    [45.7, {eye:[[-.5,.36,4.4],[-.6,.4,3.9]], at:[[-.9,.42,.8],[-.9,.5,.8]], fov:44, foc:X => X.s0, ap:.6}],
    [48.6, {eye:[[3.7,1.35,.9],[3.5,1.35,1.1]], at:[[2,1.62,2.6],[2,1.66,2.6]], fov:38, ex:.72, ap:.8}],
    [51, {eye:[[13.4,1.5,3.4],[14.4,1.7,.8]], at:[[2.6,1.1,2.2],[10,1.1,-2.8]], fov:52, foc:X => X.P.chest(), ap:.25}],
    [54.8, {eye:[[4.6,.9,1.2],[4.2,.8,1.8]], at:[[10.5,6.2,-5],[8.6,7.6,-3.4]], fov:74, foc:X => X.P.chest(), ap:.1}],
    [58.5, {eye:[[12,1.75,-5],[11.8,1.7,-4.7]], at:[X => X.d.clone().add(V3(0,-3,0)), X => X.d.clone().add(V3(0,-3,0))], fov:52, foc:(X,t) => t < 60 ? X.P.eyeP() : X.d, ap:.2, under:1}],
    [63.4, {eye:[[8.2,1.05,.9],[8.7,.8,.1]], at:[[10.1,.95,-3.4],[10,.7,-3.5]], fov:42, fo:1.4, foc:X => X.P.chest(), ap:.6}]],
  cues:[[6,X => X.snd('puffwisp/ambient',.4)],[9.6,X => X.snd('scutter/step',.4)],[13.4,X => X.snd('scutter/ambient',.6)],[14.6,X => X.snd('scutter/step',.6)],[16.2,X => X.snd('scutter/step',.6,1.1)],[20,X => X.snd('scutter/curl',1)],[20.2,X => X.snd('scutter/curl',.7,1.12)],[26,X => X.snd('scutter/ambient',.7,1.1)],[29.4,X => X.snd('scutter/ambient',.8)],[33.5,X => { X.snd('scutter/dig',.9); X.bits('breath_moss', X.s0, 8, {sp:2}); }],[34.3,X => { X.snd('scutter/dig',.9,1.1); X.bits('breath_moss', X.s0, 8, {sp:2}); }],[34.95,X => { X.snd('fx/pearl',.8); X.emit('portal', V3(.6,.4,1), {n:12, r:.15, sp:.6, v:[0,.5,0], size:.1, life:.7}); }],[38.4,X => X.snd('skyray/ambient',.6)],[40.6,X => { X.snd('skyray/ambient',.9,1.1); X.snd('fx/whoosh',.35,1.2); }],[42.6,X => X.snd('skyray/ambient',.7,.95)],[46.3,X => X.snd('scutter/ambient',.7,1.25)],[47.7,X => X.snd('skyray/hurt',.35)],[49.4,X => X.snd('cluster_dragon/growl',.5,.8)],[51,X => X.snd('scutter/step',.8,1.2)],[51.5,X => X.snd('scutter/step',.8,1.3)],[53.2,X => X.snd('scutter/curl',.8)],[54.7,X => X.snd('cluster_dragon/flap',.8,.8)],[56.1,X => { X.snd('fx/whoosh',1.1,.75); X.shake(.7); }],[56.8,X => { X.snd('cluster_dragon/roar',1.1,.85); X.shake(.9); }],[58.8,X => X.snd('cluster_dragon/flap',.7,.8)],[60.4,X => X.snd('cluster_dragon/flap',.4,.78)],[66,X => X.snd('scutter/ambient',.6)],[68.4,X => X.snd('scutter/ambient',.6,1.15)]]});
}
