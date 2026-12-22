// Trailers for the End's spiders.
{
const {trailer, SET, TH, V3, ss, seg, cl, lerp, kf, yaw, arc, bx, hn} = window.TR;
const UP = V3(0,1,0), low = (A, dy=.35) => A.g.position.clone().add(V3(0, dy, 0));
const HEX = '#a77dff';

// ---------- Seam Crawler: stalks, freezes, pounces, misses, is hit, runs for the dark ----------
trailer('seam-crawler', {title:'Seam Crawler', dur:24, biome:'deep_shelf', haze:'#241a3a', hazeK:.5, top:'#07040f', fog:[9,30], amb:.42, ambCol:'#b4aff0', key:.16, keyCol:'#b9b4ff', rim:.35, moteN:26, moteCol:'#8d7bb8', bloom:1.1,
  sounds:['seam_ambient','seam_step','seam_windup','seam_pounce','seam_hurt','seam_drop'],
  set(X){
    SET.cave(X, {R:12, H:8, back:-5});
    [[-7,-4,3],[-3,-5,2],[5,-4,2],[8,-2,4],[2,-5,1]].forEach(([x,z,n]) => SET.spike(X, x, 8, z, n, hn(x,z) > .5 ? 'end_stone' : 'void_slate'));
    [[-8,1,3],[9,1,2],[-6,-2,1],[7,-3,2]].forEach(([x,z,n]) => SET.spike(X, x, 1, z, n, 'end_stone', true));
    const drop = (x,z,b) => { let y = 8; while (X.has(x,y-1,z)) y--; X.put(x, y-1, z, b); return V3(x, y-1.5, z); };
    X.sacs = [[-4,-3],[-1,-4],[4,-3],[6,-3]].map(([x,z]) => drop(x,z,'crawler_sac'));
    X.put(-9,1,-1,'cobweb'); X.put(6,1,-3,'cobweb');
    X.C = X.mob('seam-crawler'); X.P = X.player();
    X.lampG = new TH.Group(); X.blk('lantern', 0, 0, 0, {g:X.lampG, s:.62}); X.s.add(X.lampG);
    X.lan = X.lamp(V3(), '#ffb765', .8, 12); X.eye = X.lamp(V3(), '#a25cff', .5, 4);
    X.wz = x => X.back(x) + .5;
  },
  upd(t, X){
    const C = X.C, P = X.P, wall = x => X.wz(Math.round(x)) + .02;
    // the player: comes in with a lantern, stops, turns, sidesteps, hits back, is caught, staggers
    const PK = [[0,8.6,0,3.2],[3.4,8.6,0,3.2],[7.2,2.2,0,.6],[11.75,2.2,0,.6],[12.15,3.1,0,-.8],[13.1,3.1,0,-.8],[13.7,2.4,0,-.7],[17,2.4,0,-.7],[17.35,3.5,0,-1],[24,3.5,0,-1]];
    P.path(PK, t);
    // the crawler
    const land = V3(-2.2,0,-1.6), miss = V3(2.3,0,1.0), back = V3(-1.9,0,-.4), hit2 = V3(1.5,0,-.2), foot = V3(-6.2,0,-2.2);
    C.fade(1); C.hurt(0);
    if (t < 6.2){ // on the wall, head down, then the drop
      const y = 4.6 - seg(t, 1.6, 3)*.5, x = -2.2; C.g.position.set(x, y, wall(x)); C.orient(V3(0,0,1), V3(.25,-1,0));
      C.seq2([[0,'freeze'],[1.6,'climb',.8],[3,'freeze'],[5.6,'drop_windup']], t);
    } else if (t < 6.75){ const u = (t-6.2)/.55, a = V3(-2.2, 4.1, wall(-2.2)); C.g.position.copy(arc(a, land, u*u*.6+u*.4, .7)); const k = ss(u*1.5); C.orient(V3(0,k,1-k*.98), V3(.6*k,-(1-k),.5*k)); C.seq2([[6.2,'leap',1.3]], t); }
    else if (t < 10.4){ const p = kf([[6.75,-2.2,0,-1.6],[7.5,-2.2,0,-1.6],[9.7,-.6,0,-.2],[10.4,-.6,0,-.2]], t); C.at(p, yaw(p, P.g.position)); C.seq2([[6.7,'leap',1],[6.95,'freeze'],[7.5,'stalk'],[9.7,'freeze']], t); }
    else if (t < 11.3){ const p = V3(-.6,0,-.2); C.at(p, yaw(p, V3(2.2,0,.6))); C.seq2([[9.7,'freeze'],[10.5,'pounce_windup',.9]], t); }
    else if (t < 13.05){ const a = V3(-.6,0,-.2), u = cl((t-11.3)/.45); C.at(arc(a, miss, u, 1.15), yaw(a, miss)); C.seq2([[11.3,'leap',1.6],[11.75,'sprawl']], t, .12); }
    else if (t < 15.6){ const p = kf([[13.05,2.3,0,1.0],[13.25,1.5,0,.7],[13.7,1.3,0,.6],[14.9,-1.9,0,-.4],[15.6,-1.9,0,-.4]], t); C.at(p, yaw(p, t < 14.8 && t > 13.9 ? back.clone().add(V3(-1,0,-.3)) : P.g.position)); C.hurt(t < 13.45 ? 1 : 0); C.seq2([[11.75,'sprawl'],[13.05,'hurt'],[13.8,'walk'],[14.9,'freeze']], t); }
    else if (t < 16.5){ C.at(back, yaw(back, P.g.position)); C.seq2([[14.9,'freeze'],[15.7,'pounce_windup',.9]], t); }
    else if (t < 17.5){ const u = cl((t-16.5)/.42); C.at(arc(back, hit2, u, 1.1), yaw(back, P.g.position)); C.seq2([[16.5,'leap',1.7],[16.95,'attack']], t, .12); }
    else if (t < 19.3){ const p = kf([[17.5,1.5,0,-.2],[18.3,-2.4,0,.2],[19.3,-6.2,0,-2.2]], t), q = kf([[17.5,1.5,0,-.2],[18.3,-2.4,0,.2],[19.3,-6.2,0,-2.2]], t+.1); C.at(p, yaw(p, t > 19.2 ? foot.clone().add(V3(0,0,-1)) : q)); C.seq2([[17.4,'attack'],[17.5,'walk',1.3]], t); }
    else { const y = lerp(.4, 4.6, seg(t, 19.3, 21.4)), x = -6.2; C.g.position.set(x, y, wall(x)); const q = seg(t, 21.3, 22.1)*2.7; C.orient(V3(0,0,1), V3(Math.sin(q+.1), Math.cos(q+.1), 0)); C.seq2([[19.3,'climb',1.2],[21.3,'turn_left'],[22.1,'freeze']], t); }
    // the player's eyes and arms
    if (t > 6.6 && t < 13) P.look(low(C)); else if (t > 13 && t < 17) { P.look(low(C)); }
    if (t > 7.2) { const w = P.g.rotation.y, k = seg(t, 6.7, 7.4), d = C.g.position; P.g.rotation.y = lerp(w, yaw(P.g.position, d), t < 7.5 ? k : 1); }
    const sw = seg(t, 12.85, 13.02) - seg(t, 13.05, 13.4); if (sw > 0) P.arm(1.9*sw, .3*sw);
    P.hurt(t > 16.92 && t < 17.4 ? 1 : 0);
    // the lantern in the left hand
    const la = P.parts.left_arm; la.rotation.set(-.9, 0, .12); la.updateWorldMatrix(true, false); const h = la.localToWorld(V3(0, -.68, 0)); X.lampG.position.set(h.x, h.y - .32, h.z); X.lan.position.copy(X.lampG.position).y += .1;
    X.lan.intensity = .82 + Math.sin(t*13)*.07 + Math.sin(t*7.7)*.06;
    X.eye.position.copy(C.g.position).add(V3(0,.5,0)); X.eye.intensity = .45 + (t > 10.5 && t < 11.3 || t > 15.7 && t < 16.5 ? 1.1 : 0);
    X.head = C.g.position.clone().add(t > 19.3 ? V3(0,0,.4) : V3(0,.45,0)); X.pc = P.g.position.clone().add(V3(0,1.1,0)); X.mid = X.head.clone().lerp(X.pc, .5);
  },
  shots:[
    [0, {on:X => V3(-1.6,3.9,-3.6), a:[34,-14,7.6], b:[12,-20,4.4], fov:42}],
    [3.4, {on:X => X.pc, a:[-28,8,6.6], b:[-20,12,5.4], fov:44}],
    [5.3, {on:X => V3(-2.0,3.7,-3.9), a:[28,-24,3.6], b:[24,-20,3.3], fov:46}],
    [6.15, {on:X => X.mid, a:[14,10,7.4], b:[4,13,7], fov:44}],
    [8.2, {on:X => X.head, a:[62,5,2.7], b:[48,7,2.5], fov:42, follow:9}],
    [10.4, {on:X => X.head, a:[78,4,2.6], b:[74,3,1.7], fov:42, follow:9}],
    [11.25, {on:X => V3(1.2,.9,.9), a:[4,13,6.4], b:[10,18,5.6], fov:44}],
    [13.9, {on:X => X.mid, a:[-18,12,6.6], b:[-10,10,6], fov:44}],
    [15.7, {on:X => X.head, a:[96,6,2.4], b:[88,5,1.8], fov:42, follow:9}],
    [16.45, {on:X => V3(1.2,.9,-.4), a:[-14,12,5.6], b:[-24,14,5], fov:44}],
    [17.9, {on:X => X.head, a:[36,16,6], b:[22,-6,5.2], fov:44, follow:5}],
    [21.5, {on:X => X.head, a:[30,-34,4.4], b:[22,-40,2.6], fov:40}]],
  caps:[[4,'Dust from a wall means one is about to drop.'],[7.6,'It stalks you, and freezes when you look.'],[10.4,'The crouch is your warning.'],[11.7,'Sidestep the pounce and it sprawls. Hit it then.'],[16.9,'If it lands, you are slowed'],[18.2,'and it is gone, back into the dark.'],[21.6,'']],
  cues:[[.6,X => X.snd('seam_ambient',.7)],
    ...[4.9,5.1,5.3,5.5,5.7,5.9].map(a => [a, X => { X.emit('white_ash', V3(-2.2,4.0,-3.7), {n:9, r:.35, v:[0,-1.6,.2], sp:.25, life:1.1, size:.16, col:'#e6e2a8', add:false}); X.bits('end_stone', V3(-2.2,3.8,-3.6), 1, {sp:.6, up:.1}); }]),
    [6.2,X => X.snd('seam_drop')],[6.75,X => { X.emit('poof', V3(-2.2,.15,-1.6), {n:14, flat:true, v:[0,.25,0], sp:1.8, r:.3, size:.42, life:.6, col:'#cfc9a0', add:false, op:.7}); X.shake(.5); }],
    [7.6,X => X.snd('seam_step',.6)],[8.6,X => X.snd('seam_step',.6)],[10.5,X => X.snd('seam_windup')],[11.3,X => X.snd('seam_pounce')],
    [11.75,X => { X.emit('poof', V3(2.4,.12,1.1), {n:16, flat:true, v:[0,.25,0], sp:2.2, r:.3, size:.45, life:.7, col:'#cfc9a0', add:false, op:.7}); X.bits('end_stone', V3(2.4,.1,1.1), 8, {sp:3}); X.shake(.7); }],
    [13.03,X => { X.snd('seam_hurt'); X.emit('crit', low(X.C,.5), {n:14, sp:3.2, v:[0,1.4,0], size:.24, life:.5, g:5}); X.shake(.4); }],
    [15.7,X => X.snd('seam_windup')],[16.5,X => X.snd('seam_pounce')],
    [16.92,X => { X.shake(1); X.flash(V3(1.5,1.2,2.2),'#8a5cff',.6,.35); }],
    ...[17,17.2,17.4,17.6,17.9,18.2,18.5].map(a => [a, X => X.emit('effect', X.P.g.position.clone().add(V3(0,.9,0)), {n:5, r:.5, v:[0,.8,0], sp:.3, life:1, size:.26, col:'#8fb0d8'})]),
    [18.3,X => X.snd('seam_step',.8)],[21.8,X => X.snd('seam_ambient',.5)]],
  still:8.9});

// ---------- Chime Crawler: the pack circles, one rings its crystals and bursts; a good hit breaks the note ----------
trailer('chime-crawler', {title:'Chime Crawler', dur:26, biome:'crystal_hollow', haze:'#3a2352', hazeK:.55, top:'#120820', fog:[10,34], amb:.42, ambCol:'#c9b4ff', key:.3, keyCol:'#e9d6ff', rim:.45, rimCol:'#c58cff', moteN:60, moteCol:'#d9a8ff', bloom:1.15,
  sounds:['chime_ambient','chime_step','chime_chime','chime_hum','chime_burst','chime_break','chime_hurt'],
  set(X){
    SET.cave(X, {R:12, H:9, back:-5, bumpy:false, wall:n => n < .17 ? 'amethyst_block' : n < .3 ? 'calcite' : n < .42 ? 'smooth_basalt' : 'end_stone', floor:n => n < .1 ? 'amethyst_block' : n < .2 ? 'calcite' : 'end_stone'});
    [[-7,-3,3],[8,-2,4],[-9,2,2]].forEach(([x,z,n]) => SET.spike(X, x, 1, z, n, 'amethyst_block', true));
    [[-5,-4,3],[4,-4,2],[1,-4,4]].forEach(([x,z,n]) => SET.spike(X, x, 9, z, n, 'amethyst_block'));
    [[-6,1,-3],[-3,1,-4],[5,1,-4],[7,1,-3],[9,1,1],[-8,1,3],[-9,1,0],[6,1,4]].forEach(([x,y,z]) => { let q = y; while (X.has(x,q,z)) q++; X.put(x, q, z, 'amethyst_cluster'); });
    X.nest = V3(-5, 0, -3); let q = 1; while (X.has(-5,q,-3)) q++; X.put(-5, q, -3, 'chime_nest'); X.nest.y = q;
    X.B = X.mob('chime-crawler'); X.D = [0,1,2].map(() => X.mob('chime-crawler', {s:.94})); X.P = X.player();
    X.sw = X.P.hold('sword', .05);
    X.glow = X.lamp(V3(), '#c98aff', .6, 9); X.rings = [0,1,2].map(() => X.ring('#e2b0ff')); X.warn = X.ring('#c88cff', .55); X.boom = X.ring('#ffffff');
    X.lamp(V3(-6,3,-2), '#b06cff', .5, 9); X.lamp(V3(7,3,-1), '#8f7dff', .5, 9);
  },
  upd(t, X){
    const B = X.B, P = X.P, C0 = V3(1,0,.8);
    // the player walks to the middle, is ringed; leaps back from the first burst; breaks the second
    P.path([[0,9.5,0,3.4],[4.2,9.5,0,3.4],[7.6,1,0,.8],[11.8,1,0,.8],[12.0,1.2,0,.9],[12.55,4.0,0,2.7],[17.6,4.0,0,2.7],[18.5,1.1,0,.9],[26,1.1,0,.9]], t);
    if (t > 7.6) P.face(t < 9.5 || t < 21 ? B.g.position : X.D[0].g.position);
    P.look(low(t < 9.6 ? X.D[0] : B));
    if (t > 12 && t < 12.5) P.g.position.y = Math.sin((t-12)/.5*Math.PI)*.6;
    P.parts.right_arm.rotation.x = -.35; const sw = seg(t,19.0,19.2) - seg(t,19.25,19.7); if (sw > 0) P.arm(.35 + 2*sw, .3*sw);
    // three of the pack
    X.D.forEach((D, i) => {
      const a0 = 1.2 + i*2.05, spin = t < 7 ? 0 : (t-7)*.42, r = 4.1 - (i === 0 ? seg(t, 8.6, 9.2)*2.6 - seg(t, 9.8, 10.5)*2.6 : 0) + seg(t, 11.4, 12.2)*1.5 - seg(t,14.6,16)*1.3, a = a0 + spin;
      const st = [[-.2,0,-3],[-6.6,0,-1.2],[3.8,0,-2.6]][i], e = seg(t, 5, 7.4), p = V3(C0.x + Math.cos(a)*r, 0, C0.z + Math.sin(a)*r*.8).lerp(V3(...st), 1-e);
      const face = t < 5 ? [.6,.3,-.5][i] : t < 7.4 ? yaw(p, V3(C0.x + Math.cos(a+.3)*r, 0, C0.z + Math.sin(a+.3)*r*.8)) : (i === 0 && t > 8.5 && t < 10.5) || t > 12.2 && t < 14.6 ? yaw(p, P.g.position) : Math.atan2(-Math.sin(a), Math.cos(a)*.8);
      D.at(p, face); D.hurt(0);
      D.seq2(i === 0 ? [[0,'idle_groom'],[5,'walk',.8],[8.6,'walk'],[9.15,'attack'],[9.7,'walk'],[12.2,'freeze'],[14.6,'walk',.8]] : [[0,i === 1 ? 'idle' : 'idle_taste'],[5+i*.2,'walk',.8],[12.2,'freeze'],[14.6+i*.2,'walk',.8]], t);
    });
    P.hurt(t > 9.35 && t < 9.75 ? 1 : 0);
    // the one that rings
    const bp = kf([[0,-2,0,-1.2],[5,-2,0,-1.2],[7.6,-1.1,0,-.9],[10.6,-1.1,0,-.9],[11.2,-.5,0,.1],[15.2,-.5,0,.1],[16.4,-1.2,0,-.5],[19.15,-1.2,0,-.5],[19.45,-2,0,-1],[22.4,-2,0,-1],[24.2,-5.6,0,-.6],[26,-5.6,0,-.6]], t);
    B.at(bp, t < 5 ? .9 : t > 22.4 ? yaw(V3(-2,0,-1), V3(-5.6,0,-.6)) : yaw(bp, P.g.position)); B.hurt(t > 19.12 && t < 19.5 ? 1 : 0);
    B.seq2([[0,'idle'],[2.2,'idle_twitch'],[5,'walk',.8],[7.6,'freeze'],[10.6,'walk',.7],[11.2,'hum'],[12.7,'burst'],[13.4,'idle'],[15.2,'walk',.7],[16.4,'idle'],[17.6,'hum'],[19.1,'hurt'],[19.6,'idle_twitch'],[22.4,'walk'],[24.2,'idle']], t, .16);
    const h1 = seg(t,11.2,12.7)*(t < 13.05 ? 1 : 0), h2 = seg(t,17.6,19.1)*(t < 19.1 ? 1 : 0), k = Math.max(h1, h2);
    X.head = B.g.position.clone().add(V3(0,.6,0)); X.glow.position.copy(X.head).y += .5; X.glow.intensity = .3 + k*.75*(.8 + .2*Math.sin(t*40));
    // sound made visible: rings closing in as the note climbs, the four-block reach on the ground, then the wave
    X.rings.forEach((r, i) => { const u = (t*(1.2 + k) + i/3) % 1; r.visible = k > .02; r.position.copy(X.head).y += .3; r.scale.setScalar(.4 + (1-u)*1.7); r.material.opacity = k*u*.7; });
    X.warn.visible = k > .02; X.warn.position.set(bp.x,.06,bp.z); X.warn.scale.setScalar(4*Math.min(1,k*3)); X.warn.material.opacity = .25 + k*.5;
    const w = (t-12.72)/.5; X.boom.visible = w > 0 && w < 1; X.boom.position.set(bp.x,.35,bp.z); X.boom.scale.setScalar(.5 + Math.max(0,w)*4.6); X.boom.material.opacity = (1-w);
    X.pc = P.g.position.clone().add(V3(0,1.05,0)); X.mid = X.head.clone().lerp(X.pc, .5);
  },
  shots:[
    [0, {on:X => X.head.clone().add(V3(0,.3,0)), a:[58,24,8.5], b:[30,9,4.6], fov:44}],
    [4.4, {on:X => X.pc, a:[-24,14,8.4], b:[-10,16,7.6], fov:46, dy:-.3}],
    [8.2, {on:X => X.pc, a:[-52,14,5.8], b:[-32,17,5.8], fov:46, dy:-.4}],
    [11.0, {on:X => X.head, a:[14,9,3.6], b:[2,9,2.9], fov:42, dy:.1}],
    [11.95, {on:X => V3(1.5,.8,1.2), a:[6,18,8], b:[14,24,9], fov:46}],
    [15, {on:X => X.mid, a:[-6,15,7.8], b:[10,13,7], fov:44}],
    [17.6, {on:X => X.head, a:[8,8,3.4], b:[20,8,3], fov:42}],
    [18.65, {on:X => X.mid, a:[-22,10,5.4], b:[-14,12,4.8], fov:44}],
    [22, {on:X => X.head, a:[52,18,6.4], b:[40,12,4.6], fov:42}]],
  caps:[[4.8,'They hunt as a pack.'],[8,'Two bite. The rest circle.'],[11,'One starts to ring its crystals.'],[12.2,'Be out of the ring when the note breaks.'],[15.6,''],[17.6,'Or hit it hard enough'],[19.1,'and the note dies.'],[22.2,'They nest in the Crystal Hollows.']],
  cues:[[.8,X => X.snd('chime_ambient',.8)],[5.2,X => X.snd('chime_step',.7)],[6.4,X => X.snd('chime_chime',.7)],[7.2,X => X.snd('chime_step',.7)],[9.3,X => { X.shake(.4); }],
    [11.2,X => X.snd('chime_hum')],[17.6,X => X.snd('chime_hum')],
    ...[11.3,11.5,11.7,11.9,12.1,12.3,12.5,17.7,17.9,18.1,18.3,18.5,18.7,18.9].map(a => [a, X => X.emit('note', X.head.clone().add(V3(0,.5,0)), {n:2, r:.4, v:[0,1.1,0], sp:.5, life:.8, size:.26, col:'#d59bff'})]),
    [12.72,X => { X.snd('chime_burst'); X.shake(1.4); X.flash(X.head.clone().add(V3(0,.5,0)),'#e6b8ff',.9,.7); X.emit('end_rod', X.head, {n:46, flat:true, r:.5, shell:true, sp:7, v:[0,.4,0], drag:1.6, life:.8, size:.3}); X.emit('sonic_boom', X.head, {n:1, r:0, v:[0,0,0], sp:0, life:.55, size:2.6, col:'#e8c4ff'}); X.bits('amethyst_block', X.head, 22, {sp:7, up:4}); }],
    [19.15,X => { X.snd('chime_break'); X.shake(.7); X.flash(X.head.clone().add(V3(0,1,0)),'#e6c8ff',.7,.3); X.emit('crit', X.head, {n:18, sp:3.4, v:[0,1.5,0], size:.24, life:.55, g:5}); X.bits('amethyst_block', X.head, 9, {sp:4}); }],
    [22.6,X => X.snd('chime_step',.7)],[24.4,X => X.snd('chime_ambient',.7)]],
  still:11.9});
}
