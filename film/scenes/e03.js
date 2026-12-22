// Food chain film 3, the Obsidian Wastes by a cave mouth: Scutters that turn the ground over, a Shardmole the First can't find,
// and the Seam Crawler that comes out of the dark for one of the herd and then leaves the rest alone.
{
const {scene, SET, TH, V3, ss, seg, cl, lerp, line, yaw, hn, arc, kf} = window.TR, k = Math.sin;
const at = (A, dy=0) => A.g.position.clone().add(V3(0, dy, 0)), angl = a => Math.atan2(Math.sin(a), Math.cos(a));
const look = {top:'#06111f', hor:'#2a6076', low:'#03070c', glow:'#6fb8c8', hemi:.26, hemiSky:'#9cc4ea', hemiGnd:'#5a4670', key:1.05, keyCol:'#ffe4c4', keyAt:[14,15,8], rim:.7, rimCol:'#8f86ff', rimAt:[-12,6,-12], shadow:20, far:90, fog:[24,150], shaft:'#7fb4c8', shLen:40, ex:1.1, bloom:.14, motes:150, moteR:14, moteH:7, moteSize:.04, moteCol:'#ffe9d0', ap:.4};
// walk(A, X, keys, t, faces): along the keys on the ground, turning rather than snapping; gives how fast it goes
const walk = (A, X, K, t, y, rate=9) => { const p = kf(K, t), v = kf(K, t+.05).sub(kf(K, t-.05)), sp = Math.hypot(v.x, v.z)/.1, want = sp > .25 ? Math.atan2(v.x, v.z) : typeof y === 'number' ? y : y ? yaw(p, y) : A.hd ?? 0; A.hd = A.hd === undefined || !X.dt ? want : A.hd + angl(want-A.hd)*(1-Math.exp(-X.dt*rate)); A.at(p, A.hd); return sp; };
const dig = (X, key, A, b='end_stone', rate=16) => X.pour(key, rate, n => { const f = V3(k(A.g.rotation.y), 0, Math.cos(A.g.rotation.y)); for (let i=0;i<n;i++) X.bits(b, at(A,.1).addScaledVector(f, .5), 1, {sp:2.2, up:2.2}); });
const wastes = X => {
  SET.isle(X, 32, {hill:2.8, flat:10, deep:15, seed:22, top:n => n < .13 ? 'worn_end_stone' : n > .88 ? 'obsidian' : 'end_stone'});
  // the cave: a hump of End Stone with a black way in
  for (let x=-17;x<=15;x++) for (let z=-24;z<=-7;z++){ const d = Math.hypot((x+1)/(x < 0 ? 15 : 12.5), (z+15)/8.4), h = Math.round((1-d*d*d)*7.4 + (SET.vein(x>>1, z>>1, 17, 2.4)-.5)*4.6); if (h < 1) continue; const inn = y => Math.hypot(x/3.6, (y-1)/3.7) < 1 && z > -16; for (let y=0;y<=h;y++) if (y < 1 || !inn(y)) X.put(x, y, z, SET.vein(x+z*2, y*1.4+z, 8, 4) < .05 ? 'void_slate' : SET.vein(x*.6+z, y*2, 29, 3) > .94 ? 'worn_end_stone' : 'end_stone'); }
  for (let x=-3;x<=3;x++) for (let y=1;y<=4;y++) X.put(x, y, -16, 'void_slate');
  for (const [x,z,h] of [[-10,-2,5],[-11,-3,3],[-9,-3,2],[9,-3,6],[10,-4,4],[10,-2,2],[12,4,3],[-13,5,4]]) SET.spike(X, x, X.floor(x,z)+1, z, h, 'obsidian', true);
  for (const [x,z] of [[6,3],[7,3],[7,4],[-7,3]]){ const y = X.floor(x,z)+1; X.put(x, y, z, hn(x,z,2) > .5 ? 'shelf_crystal_cluster' : 'large_shelf_crystal_bud'); }
  SET.chorus(X, 14, -9, 1.1); SET.chorus(X, -15, -9, 1.2); SET.far(X, [[-50,-6,-54,15],[-14,12,-100,18],[60,-10,-40,13]]); X.cl = X.lamp(V3(0,2.4,-11), '#7a5cff', .1, 9); };

scene('e03a', {dur:22, biome:'obsidian_wastes', flat:.06, look,
  set(X){ wastes(X); X.S = X.mob('scutter', {s:1.2}); X.o = [X.mob('scutter', {s:1.05}), X.mob('scutter', {s:.7}), X.mob('scutter', {s:.62})]; X.K = X.mob('seam-crawler', {s:1.1}); X.eye = X.lamp(V3(), '#a25cff', 0, 4); },
  upd(t, X){
    const S = X.S, [a,b,c] = X.o;
    walk(S, X, [[0,-6.4,0,3.4],[4.6,-.6,0,2.2],[10.4,-.6,0,2.2],[11.6,.8,0,1.4],[22,.8,0,1.4]], t, t < 10.4 ? .7 : .4); S.seq2([[0,'walk',1],[4.6,'idle_sniff',1.3],[6.4,'forage'],[8.4,'eat'],[10.4,'walk',1.1],[11.6,'forage'],[13.6,'idle_groom'],[18,'perk'],[18.8,'idle']], t, .18);
    walk(a, X, [[0,-8.2,0,2],[5,-2.6,0,.4],[22,-2.6,0,.4]], t, 1.9); a.seq2([[0,'walk',1],[5,'idle_ripple'],[7,'greet'],[8.4,'forage'],[12.4,'forage'],[14.4,'idle_sniff'],[18.2,'perk'],[19,'idle']], t, .18);
    walk(b, X, [[0,-9.4,0,4],[1.6,-6.8,0,3.8],[2.2,-6.4,0,3.7],[4.2,-2.4,0,3.9],[7,-1.7,0,3.6],[9.4,-1.7,0,3.6],[10.6,.8,0,4.6],[11.8,2.6,0,3.4],[22,2.6,0,3.4]], t, 2.2); b.seq2([[0,'walk',1.8],[1.6,'idle_ripple'],[2.2,'run',1.4],[4.2,'walk',1.4],[7,'play'],[9.4,'run',1.2],[11.8,'curl_in',1.8],[12.1,'curled_roll'],[13.3,'uncurl'],[14.2,'idle_groom'],[18.1,'perk'],[18.9,'idle']], t, .15);
    walk(c, X, [[0,-10,0,3],[4.6,-1.6,0,4.9],[7,-1,0,4.4],[9.6,-1,0,4.4],[10.9,1.4,0,5.2],[12.2,3.5,0,3.9],[22,3.5,0,3.9]], t, -1.2); c.seq2([[0,'walk',2],[4.6,'idle_ripple'],[7.1,'play'],[9.6,'run',1.3],[12.2,'idle_ripple'],[13.4,'play'],[15.6,'idle_sniff'],[18.3,'perk'],[19.1,'idle']], t, .15);
    if (t > 6.5 && t < 8.2 || t > 11.8 && t < 13.4) dig(X, 'ds', S); if (t > 8.6 && t < 10.2 || t > 12.6 && t < 14.2) dig(X, 'da', a, 'end_stone', 12);
    // something in the cave
    X.K.g.visible = t > 14; X.K.at(V3(-.6,0,-11.4+.8*seg(t,19.6,20.2)), .14); X.K.seq2([[0,'idle_taste'],[19.6,'walk'],[20.2,'freeze']], t, .1); X.kh = X.K.ready ? X.K.wpos('head') : at(X.K,.6); X.eye.position.copy(X.kh).add(V3(.3,.6,1)); X.eye.intensity = 9*.16*seg(t,16.4,18.4); X.cl.intensity = 9*.05; X.s = at(S,.35); X.w = S.g.position.clone().lerp(b.g.position,.4).add(V3(0,.3,0)); },
  shots:[
    [0, {eye:[[-2,.45,5.2],[-.1,.5,5]], at:[X => X.w.clone().add(V3(0,.35,-.4)), X => X.w.clone().add(V3(-.1,.3,-.4))], fov:50, ap:.3, fi:1.4, foc:X => X.s}],
    [6.3, {eye:[[1.5,.65,4.2],[1.2,.6,4]], at:[[-.6,.35,2.3],[-.5,.35,2.3]], fov:42, ap:.45, foc:X => X.s}],
    [9.3, {eye:[[3.4,.8,6.8],[4.2,.9,6.3]], at:[[.4,.4,3.2],[1.4,.4,3]], fov:46, ap:.2, foc:X => X.w}],
    [14.6, {eye:[[1.9,.62,4.6],[1.2,.8,2.6]], at:[[.6,.8,-2],[-.1,.9,-8]], fov:44, fov2:26, ap:.35, foc:(X, t) => X.s.clone().lerp(X.kh, seg(t,16.2,17.6))}]],
  cues:[[.8,X => X.snd('scutter/ambient',.7)],[2.4,X => X.snd('scutter/ambient',.6,1.3)],[5,X => X.snd('scutter/ambient',.6,.95)],[6.5,X => X.snd('scutter/dig',.8)],[7.4,X => X.snd('scutter/ambient',.6,1.35)],[8.5,X => X.snd('scutter/dig',.8)],[9.7,X => X.snd('scutter/ambient',.7,1.4)],[11.9,X => X.snd('scutter/curl',.7,1.2)],[12.4,X => X.snd('scutter/dig',.6)],[13.6,X => X.snd('scutter/ambient',.6,1.3)],[17.4,X => X.snd('seam_crawler/ambient',.8)],[18.1,X => X.snd('scutter/ambient',.5,1.1)],[19.7,X => X.snd('seam_crawler/step',.8)]]});

scene('e03b', {dur:27, biome:'obsidian_wastes', flat:.06, look,
  set(X){ wastes(X); X.M = X.mob('shardmole', {s:1.3}); X.m = X.mob('shardmole', {s:1}); X.F = X.mob('the-first@gatherer'); X.ml = X.lamp(V3(), '#7fd0ff', .14, 6); X.el = X.lamp(V3(), '#c9a8ff', .18, 7); const y = 1; for (const [x,z,b] of [[-2,4,'large_shelf_crystal_bud'],[-3,4,'shelf_crystal_cluster'],[-4,2,'shelf_crystal_cluster'],[-4,1,'medium_shelf_crystal_bud'],[5,0,'large_shelf_crystal_bud'],[2,-1,'shelf_crystal_cluster']]) X.put(x, y, z, b); },
  upd(t, X){
    const {M, m, F} = X; M.ready && !X.cool && (X.cool = true, M.mats.forEach(q => q.emissive.set('#78c4ee')));
    walk(M, X, [[0,-2.6,0,3.4],[4,.4,0,2.6],[23,.4,0,2.6],[27,1.7,0,3.6]], t, .5); M.seq2([[0,'walk',1.1],[4,'idle_scratch',1.2],[7.6,'dig_in',1.3],[8.7,'burrowed'],[20.6,'dig_out'],[21.8,'idle_shake'],[23,'walk',1]], t, .16); walk(m, X, [[0,4.6,0,-.6],[3,3,0,.4],[27,3,0,.4]], t, -.8); m.seq2([[0,'walk'],[3,'idle_sniff'],[7.2,'dig_in',1.4],[8.3,'burrowed']], t, .16);
    if (t > 7.7 && t < 8.6 || t > 20.7 && t < 21.6) dig(X, 'dm', M, 'end_stone', 24); if (t > 7.3 && t < 8.1) dig(X, 'dn', m, 'end_stone', 18);
    // it comes, it bends down, it is looking straight at it
    walk(F, X, [[0,-12,0,-6],[8.6,-3.2,0,-.4],[9.4,-1.5,0,1.1],[17.6,-1.5,0,1.1],[27,-9,0,8]], t, V3(.4,0,2.6), 4); F.seq2([[0,'stalk',1.1],[9.4,'idle_glance'],[11.2,'idle_gatherer_forage'],[15.4,'consider'],[17.6,'stretch_walk']], t, .5); const bend = seg(t,10.4,11.6)*(1-seg(t,14.6,15.6)); if (F.ready && bend > 0){ const h = F.bone('head'), sp = F.bone('chest'); if (h){ h.rotation.x -= .5*bend; h.rotation.y += .5*k((t-11)*1.5)*bend; } if (sp) sp.rotation.x -= .45*bend; }
    X.s = at(M,.5); X.f = F.ready ? F.wpos('head') : at(F,3.2); X.ml.position.copy(at(M,1.1)); X.el.position.copy(X.f).add(V3(1.2,.2,1.4)); X.cl.intensity = 0; },
  shots:[
    [0, {eye:[[1.8,.6,5.8],[2.4,.55,5]], at:[X => X.s.clone().add(V3(.5,0,0)), X => X.s.clone()], fov:46, ap:.35, foc:X => X.s}],
    [5.2, {eye:[[2.9,.75,5.2],[2.8,.7,5]], at:[[-.4,1.2,1],[-.3,1.1,1.2]], fov:52, ap:.25, foc:(X, t) => X.f.clone().lerp(X.s, seg(t,6.6,7.3))}],
    [10, {eye:[[1.9,.5,4.6],[1.6,.45,4.4]], at:[[-.6,1.5,1.6],[-.5,1.5,1.7]], fov:56, ap:.2, foc:(X, t) => X.s.clone().lerp(X.f, seg(t,11,11.8))}],
    [15.2, {eye:[[4.4,1.3,6.4],[4.8,1.2,6]], at:[[-1.4,1.4,2],[-1,1,2.8]], fov:48, ap:.2, foc:(X, t) => X.f.clone().lerp(X.s, seg(t,19.6,20.4))}],
    [20.4, {eye:[[1.7,.6,5.2],[2.4,.6,5.6]], at:[X => X.s, X => X.s.clone().add(V3(0,-.05,0))], fov:42, ap:.4, foc:X => X.s}]],
  cues:[[.6,X => X.snd('shardmole/ambient',.7)],[3.6,X => X.snd('shardmole/ambient',.6,1.15)],[4.8,X => X.snd('the_first/step',.4)],[6,X => X.snd('the_first/step',.6)],[6.9,X => X.snd('shardmole/ambient',.6,1.3)],[7.3,X => X.snd('the_first/step',.7)],[7.7,X => X.snd('shardmole/burrow',.9)],[8.7,X => X.snd('the_first/step',.8)],[9.4,X => X.snd('the_first/step',.8)],[12.2,X => X.snd('the_first/ambient',.6)],[15.6,X => X.snd('the_first/ambient',.45,.85)],[18.4,X => X.snd('the_first/step',.7)],[19.6,X => X.snd('the_first/step',.55)],[20.7,X => X.snd('shardmole/emerge',.8,1.1)],[21.9,X => X.snd('shardmole/ambient',.7,1.1)],[24,X => X.snd('shardmole/ambient',.6,1.2)]]});

scene('e03c', {dur:27, biome:'obsidian_wastes', flat:.06, look,
  set(X){ wastes(X); X.S = X.mob('scutter', {s:1.2}); X.o = [X.mob('scutter', {s:1.05}), X.mob('scutter', {s:.7}), X.mob('scutter', {s:.95})]; X.K = X.mob('seam-crawler', {s:1.15}); X.eye = X.lamp(V3(), '#a25cff', .15, 5); },
  upd(t, X){
    const S = X.S, [a,b,v] = X.o, K = X.K, hit = 16.9, V0 = V3(-1.9,0,-1.2);
    // nearer in short rushes, stock still between them
    const KK = [[0,.4,0,-11.4],[1.6,.4,0,-11.4],[2.2,.2,0,-9.2],[4.4,.2,0,-9.2],[4.9,-.6,0,-7.5],[8.6,-.6,0,-7.5],[9.1,-1.5,0,-6.1],[12.4,-1.5,0,-6.1],[12.8,-1.7,0,-5],[16.3,-1.7,0,-5]];
    if (t < 16.3) walk(K, X, KK, t, V0, 16); else if (t < hit+.06){ const u = cl((t-16.3)/(hit-16.3)); K.at(arc(V3(-1.7,0,-5), V3(-1.88,.1,-1.75), u, 1.1), yaw(V3(-1.7,0,-5), V0)); } else walk(K, X, [[hit,-1.88,0,-1.75],[20.2,-1.88,0,-1.75],[24.4,-.4,0,-10.4],[27,-.4,0,-11]], t, .05, 7);
    K.seq2([[0,'idle_taste'],[1.6,'walk',1.2],[2.2,'freeze'],[4.4,'walk',1.2],[4.9,'freeze'],[8.6,'walk',1.2],[9.1,'freeze'],[12.4,'stalk',1.3],[13,'freeze'],[15.55,'pounce_windup'],[16.3,'leap',1.25],[hit+.06,'bite'],[17.7,'idle_twitch'],[20.2,'walk',.8]], t, .1);
    v.g.visible = t < 18.9; walk(v, X, [[0,-1,0,.6],[3,V0.x,0,V0.z],[hit,V0.x,0,V0.z],[hit+.4,-2.1,0,-.8],[27,-2.1,0,-.8]], t, .6); v.seq2([[0,'walk'],[3,'forage'],[7,'eat'],[8.4,'forage'],[10.4,'look_up'],[12.6,'forage'],[hit,'hurt'],[hit+.3,'death']], t, .12); v.hurt(t > hit && t < hit+.35 ? 1 : 0); v.fade(1-seg(t,18.2,18.9));
    walk(S, X, [[0,1.6,0,1.6],[hit+.1,1.6,0,1.6],[18.4,5.6,0,4.6],[27,5.6,0,4.6]], t, t < 9.2 ? -.6 : -2.4); S.seq2([[0,'forage'],[4,'idle_sniff'],[9.4,'perk'],[10.2,'look_up'],[12.7,'idle_sniff'],[hit+.05,'run',1.4],[18.4,'curl_in'],[18.9,'curled'],[25,'uncurl']], t, .15);
    walk(a, X, [[0,3.4,0,.2],[hit+.15,3.4,0,.2],[18.6,7,0,2.6],[27,7,0,2.6]], t, t < 10 ? .4 : -2); a.seq2([[0,'idle_groom'],[9.6,'perk'],[10.4,'idle'],[12.8,'forage'],[hit+.1,'run',1.5],[18.6,'curl_in'],[19.1,'curled'],[25.6,'uncurl']], t, .15);
    walk(b, X, [[0,.6,0,3],[6,1.4,0,3.4],[hit+.1,1.4,0,3.4],[18.2,3.4,0,6.6],[27,3.4,0,6.6]], t, t < 10 ? -1 : -2.7); b.seq2([[0,'walk'],[6,'play'],[9.5,'perk'],[10.3,'idle_ripple'],[hit+.05,'run',1.7],[18.2,'curl_in',1.4],[18.6,'curled']], t, .15);
    if (t > 3.2 && t < 5 || t > 8.6 && t < 10.2 || t > 12.8 && t < 14.6) dig(X, 'dv', v, 'end_stone', 14); if (t < 1.8) dig(X, 'ds', S);
    X.k = K.ready ? K.wpos('head') : at(K,.6); X.v = at(v,.35); X.s = at(S,.35); X.kb = at(K,.6); X.eye.position.copy(X.k).add(V3(.4,.8,.8)); X.cl.intensity = 9*.05; },
  shots:[
    [0, {under:1, eye:[[-2.6,1.1,-13.4],[-1.9,1,-12.6]], at:[X => V3(.2,.8,-7), X => V3(-.4,.7,-5)], fov:50, ap:.3, foc:(X, t) => X.k.clone().lerp(X.v, seg(t,2.8,3.8))}],
    [4.3, {eye:[[-3.4,.55,.8],[-3.1,.5,.5]], at:[[-1.4,.6,-3.4],[-1.4,.65,-3.6]], fov:44, ap:.3, foc:(X, t) => X.v.clone().lerp(X.kb, seg(t,5,5.8))}],
    [9.3, {eye:[[4.4,.8,4.4],[4,.8,4.1]], at:[[1.2,.5,.2],[.6,.6,-1.2]], fov:46, ap:.35, foc:X => X.s}],
    [12.3, {eye:[[-4.5,.75,-6.2],[-4.2,.7,-5.6]], at:[X => X.k.clone().add(V3(.2,-.05,.3)), X => X.k.clone().add(V3(.15,-.05,.3))], fov:42, ap:.45, foc:X => X.k}],
    [15.5, {eye:[[1.5,.75,-.7],[1,.7,-.4]], at:[[-1.7,.7,-3.2],[-1.9,.5,-1.9]], fov:54, ap:.15, foc:X => X.kb}],
    [19.9, {eye:[[2.6,1.2,2.6],[3.2,1.6,4]], at:[X => X.kb.clone().add(V3(.4,.1,0)), X => X.kb.clone().add(V3(.6,.3,0))], fov:44, ap:.2, foc:X => X.kb}]],
  cues:[[.5,X => X.snd('seam_crawler/ambient',.6)],[1.6,X => X.snd('seam_crawler/step',.8)],[4.4,X => X.snd('seam_crawler/step',.8,1.05)],[3.4,X => X.snd('scutter/dig',.5)],[6.8,X => X.snd('scutter/ambient',.5)],[8.6,X => X.snd('seam_crawler/step',.7)],[9.5,X => X.snd('scutter/ambient',.8,1.25)],[10.9,X => X.snd('scutter/ambient',.5,1.1)],[12.4,X => X.snd('seam_crawler/step',.7,.95)],[13.4,X => X.snd('scutter/dig',.5)],[15.55,X => X.snd('seam_crawler/windup',.8)],[16.3,X => X.snd('seam_crawler/pounce',1)],[16.9,X => { X.snd('seam_crawler/bite',1); X.snd('scutter/hurt',.8); X.shake(.7); X.bits('end_stone', V3(-1.9,.1,-1.3), 14, {sp:4, up:3}); }],[17.2,X => X.snd('scutter/death',.7)],[17.1,X => X.snd('scutter/ambient',.9,1.4)],[18.4,X => X.snd('scutter/curl',.8)],[18.3,X => X.emit('poof', V3(-2.1,.3,-.8), {n:12, r:.4, sp:.5, v:[0,.4,0], size:.26, life:.9, add:false, op:.5, col:'#d9d2c0'})],[20.3,X => X.snd('seam_crawler/step',.8)],[22,X => X.snd('seam_crawler/step',.6)]]});

scene('e03d', {dur:17, biome:'obsidian_wastes', flat:.06, look,
  set(X){ wastes(X); X.S = X.mob('scutter', {s:1.2}); X.o = [X.mob('scutter', {s:1.05}), X.mob('scutter', {s:.7})]; X.K = X.mob('seam-crawler', {s:1.15}); X.M = X.mob('shardmole', {s:1.1}); X.eye = X.lamp(V3(), '#a25cff', .12, 5); },
  upd(t, X){
    const S = X.S, [a,b] = X.o, K = X.K; K.at(V3(-1.1,0,-10.6), .45); K.seq2([[0,'idle_groom'],[4.2,'doze_in'],[6.1,'doze']], t, .3);
    walk(S, X, [[0,1.4,0,1],[8.4,1.4,0,1],[17,-1.8,0,2.6]], t, -.7); S.seq2([[0,'uncurl'],[.9,'look_up'],[3.4,'idle_sniff'],[6,'forage'],[8.4,'walk',.7]], t, .2); walk(a, X, [[0,3.4,0,2.6],[4,2.9,0,2.1],[17,2.9,0,2.1]], t, -.4); a.seq2([[0,'walk'],[4,'forage'],[6,'idle_groom'],[12,'forage']], t, .2); walk(b, X, [[0,2.4,0,4.2],[3.2,.6,0,2.3],[8.8,.6,0,2.3],[17,-2.2,0,3.8]], t, .9); b.seq2([[0,'run',1.1],[3.2,'greet'],[4.6,'idle_ripple'],[8.8,'walk',1.4]], t, .2); X.M.at(V3(5.2,0,-.6), -.4); X.M.seq2([[0,'burrowed'],[7.4,'dig_out'],[8.7,'idle_sniff']], t, .2);
    if (t > 6.2 && t < 8) dig(X, 'ds', S); if (t > 4.2 && t < 5.8) dig(X, 'da', a); if (t > 7.5 && t < 8.4) dig(X, 'dm', X.M, 'end_stone', 22); X.s = at(S,.35); X.k = K.ready ? K.wpos('head') : at(K,.6); X.eye.position.copy(at(K,1.5)).add(V3(.5,0,.8)); X.cl.intensity = 9*.05; },
  shots:[
    [0, {eye:[[3.7,.6,4.6],[3.4,.6,4.3]], at:[[1.6,.4,1.6],[1.4,.4,1.5]], fov:44, ap:.35, foc:X => X.s}],
    [3.6, {under:1, eye:[[1.3,1.75,-12.9],[1,1.6,-12.6]], at:[[-.6,.6,-9],[-.3,.6,-8]], fov:48, ap:.3, foc:(X, t) => X.k.clone().lerp(X.s, seg(t,6.6,7.6))}],
    [8.6, {eye:[[4.6,1.2,7.4],[8.4,5.2,14.4]], at:[[.6,.6,0],[0,2,-4]], fov:48, ap:.12, fo:2.2, foc:X => X.s}]],
  cues:[[.2,X => X.snd('scutter/curl',.7)],[1.6,X => X.snd('scutter/ambient',.6,1.2)],[3.3,X => X.snd('scutter/ambient',.7,1.35)],[4.4,X => X.snd('seam_crawler/ambient',.5,.85)],[6.3,X => X.snd('scutter/dig',.5)],[7.5,X => X.snd('shardmole/emerge',.6)],[9,X => X.snd('shardmole/ambient',.6)],[10.8,X => X.snd('scutter/ambient',.6)],[13.4,X => X.snd('scutter/ambient',.5,1.3)]]});
}
