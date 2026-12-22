// Trailers for the Wastes: the First and their six roles, Void Mote, Hollow, End Brewer, Ingestor, Scutter, Peeled, Aberrant Enderman, Shardmole.
{
const {trailer, SET, TH, V3, ss, seg, cl, lerp, kf, line, yaw, arc, hn} = window.TR, {WASTE, wastes} = window.TRSETS, item = (X, n, s=.035) => { const i = window.WK.itemModel(n, s); X.s.add(i); i.visible = false; return i; };
const at = (A, y=.6) => A.g.position.clone().add(V3(0,y,0));
// a Void Well as it stands in the Wastes: a low worn ring round the heart, four broken posts
const well = (X, x=0, z=0) => { for (let a=-3;a<=3;a++) for (let b=-3;b<=3;b++){ const d = Math.hypot(a,b); if (d < 3.5) X.put(x+a, 0, z+b, hn(a,b,4) > .7 ? 'cracked_end_stone_bricks' : hn(a,b,5) > .8 ? 'worn_end_stone' : 'end_stone_bricks'); if (d > 1.1 && d < 1.9) X.put(x+a, 1, z+b, hn(a,b,8) > .6 ? 'mossy_end_stone_bricks' : 'end_stone_bricks'); }
  X.put(x, 1, z, 'well_heart'); for (const [a,b,h] of [[-3,-3,4],[3,-3,3],[-3,3,2],[3,3,1]]) for (let k=1;k<=h;k++) X.put(x+a, k, z+b, k === h && h > 2 ? 'chiseled_end_stone_bricks' : 'purpur_pillar'); X.wl = X.lamp(V3(x,3,z), '#c79aff', .25, 9); };
const face = (A, p) => { A.g.rotation.y = yaw(A.g.position, p); };

// ---------- the First, and what each of the six does ----------
// an old well as FirstWellPiece builds it: the Heart in its 3x3 basin, a slab rim on a slate plinth, worn paving, purpur columns, what is left of older walls
const FIRST = {
  isle(X, R=20, flat=14){ SET.isle(X, R, {hill:2.4, flat, deep:9, top:n => n < .3 ? 'worn_end_stone' : n > .97 ? 'pebbled_loam' : 'end_stone'}); SET.far(X, [[-38,3,-44,10],[-4,14,-80,14],[36,-9,40,9]]); },
  well(X, x, z, o={}){ const p = (a, y, b, n) => X.put(x+a, y, z+b, n), S = o.seed || 7;
    for (let a=-6;a<=6;a++) for (let b=-6;b<=6;b++){ const r = Math.max(Math.abs(a), Math.abs(b)), d = Math.hypot(a,b), n = hn(a+x, b+z, S);
      if (r <= 1){ p(a, 0, b, a || b ? 'void_well' : 'well_heart'); p(a, -1, b, 'obsidian'); p(a, -2, b, 'end_stone'); }
      else if (r === 2){ p(a, 0, b, 'void_slate_bricks'); if (Math.abs(a) === 2 && Math.abs(b) === 2) p(a, 1, b, 'polished_void_slate'); else if (n > .12) p(a, 1, b, 'end_stone_brick_slab'); }
      else if (r === 3) p(a, 0, b, (a+b)&1 ? 'void_slate_bricks' : 'polished_void_slate');
      else if (d < 6.3 && n > (d-3.4)/3.2) p(a, 0, b, hn(a,b,S+1) < .4 ? 'worn_end_stone' : hn(a,b,S+2) < .5 ? 'cracked_end_stone_bricks' : 'cobbled_void_slate'); }
    for (const [a,b,h] of o.cols || []) for (let k=1;k<=h;k++) p(a, k, b, k === 1 ? 'polished_void_slate' : k === h && h > 3 ? 'end_rod' : 'purpur_pillar');
    for (let i=0;i<14;i++){ const a = Math.round(Math.cos(i*2.4+S)*(4+hn(i,3,S)*5)), b = Math.round(Math.sin(i*2.4+S)*(4+hn(i,3,S)*5)); if (X.cell(x+a,0,z+b) && !X.cell(x+a,1,z+b) && !(o.clear && o.clear(a,b))) p(a, 0, b, 'sculk'); }
    X.wl = X.lamp(V3(x,.9,z), '#86cfff', .3, 9); },
  // walking: the clip is wound on by the ground covered, so no foot slides. v is the clip's own pace in blocks a second
  trod(K, t){ let s = 0; for (let i=1;i<K.length;i++) s += Math.hypot(K[i][1]-K[i-1][1], K[i][3]-K[i-1][3])*seg(t, K[i-1][0], K[i][0]); return s; },
  step(t0, clip, K, t, v=2.05, off=0){ return [t0, clip, 1e-9, FIRST.trod(K, t)/v + off]; },
  turn(Y, t){ let y = Y[0][1]; for (let i=1;i<Y.length;i++){ const d = Y[i][1]-y; y += Math.atan2(Math.sin(d), Math.cos(d))*seg(t, Y[i][0]-(Y[i][2] || .7), Y[i][0]); } return y; },
  way(a, b){ return Math.atan2(b[1]-a[1], b[3]-a[3]); } };
trailer('the-first', {...WASTE, biome:'first_margin', title:'The First', dur:40, still:4.4, haze:'#3a7c92', hazeK:.62, top:'#0a1c2a', key:.36, keyCol:'#ffe6cf', amb:.36, rim:.75, rimCol:'#8fc4ff', shadow:15, slow:[[30.42,30.8,.35]],
  set(X){ FIRST.isle(X, 21, 15); FIRST.well(X, 0, 0, {cols:[[-6,-3,4],[4,-7,4],[-6,3,3],[8,-1,4]], clear:(a,b) => a > 4 && b > 2});
    // the totem they build, a block a day; a wall and a pillar from before
    ['obsidian','purpur_pillar','bone_block','purpur_pillar','obsidian'].forEach((b, i) => X.put(0, 1+i, -7, b)); for (const [x,z,h] of [[9,-6,1],[10,-6,2],[11,-6,1],[-11,-3,2],[-11,-4,1]]) for (let k=1;k<=h;k++) X.put(x, k, z, k > 1 ? 'cracked_end_stone_bricks' : 'end_stone_bricks');
    for (const [x,z,h] of [[-8,-7,3],[-7,-8,1]]) for (let k=1;k<=h;k++) X.put(x, k, z, k === h && h > 2 ? 'bone_block' : 'end_stone'); X.put(4,1,8,'purpur_pillar'); for (let k=0;k<3;k++) X.blk('purpur_pillar', 5+k, .5, 8, {rz:Math.PI/2});
    for (const [x,z] of [[7,-14],[-14,-10],[-15,8]]) SET.chorus(X, x, z, 1);
    for (let k=0;k<5;k++) for (const x of [-11,-7]) X.put(x, 1+k, 5, k === 4 ? 'chiseled_end_stone_bricks' : hn(x,k,3) > .6 ? 'cracked_end_stone_bricks' : 'end_stone_bricks'); for (let x=-10;x<=-8;x++) X.put(x, 6, 5, x === -9 ? 'cracked_end_stone_bricks' : 'end_stone_bricks');
    // the next well, two islands on, with its lamp lit
    X.land(5, (x, z, d, n) => ({h:n > .8 ? 1 : 0, b:'end_stone'}), {x:30, y:-1, z:-27, deep:6, seed:9}); for (let k=0;k<9;k++) X.put(30, k, -27, k < 2 ? 'void_slate' : k === 7 ? 'pale_void_froglight' : k === 8 ? 'polished_void_slate' : 'purpur_pillar'); X.far = X.orb('#bfeee6', .9); X.far.position.set(30,6.5,-27); X.far.visible = true; X.far.material.color.multiplyScalar(2.6);
    X.R = {}; for (const r of ['wellkeeper','mender','gatherer','wayfinder','mourner','elder']) X.R[r] = X.mob('the-first@'+r); X.P = X.player(); X.bt = X.P.hold('mote', .04); X.A = X.mob('enderman@aberrant'); X.A.still = true; X.mote = X.mob('void-mote', {s:2});
    X.gate = new TH.Mesh(new TH.PlaneGeometry(3,5), new TH.MeshBasicMaterial({map:window.WK.btex('v:water_still'), color:'#a58aff', transparent:true, opacity:0, side:TH.DoubleSide, blending:TH.AdditiveBlending, depthWrite:false})); X.gate.position.set(-9,3,5); X.s.add(X.gate);
    X.off = item(X, 'echo-shard', .03); X.xp = [0,1,2,3,4,5].map(() => { const q = new TH.Sprite(new TH.SpriteMaterial({map:window.WK.btex(window.BLK.particles.glow[0]), color:'#c4ff62', transparent:true, depthWrite:false, blending:TH.AdditiveBlending})); q.material.color.multiplyScalar(1.6); q.scale.setScalar(.42); X.s.add(q); return q; }); X.glow = X.lamp(V3(), '#a07aff', 0, 9); X.up = X.shaft(V3(0,-.4,0), V3(0,9,0), 2.6, '#8ff0e6', 0); },
  upd(t, X){
    const {wellkeeper:w, mender:m, gatherer:g, wayfinder:y, mourner:o, elder:e} = X.R, P = X.P, F = FIRST, H = V3(0,.2,0), way = F.way;
    // the Wellkeeper rises out of the well, steps up on its rim, and answers
    const wk = [[0,-.2,-.45,-.1],[2.1,-.2,-.45,-.1],[3.1,-2.5,.5,-.9],[40,-2.5,.5,-.9]]; const wp = kf(wk, t); if (t < 2.1) wp.y = lerp(-3.4, -.45, seg(t,.5,1.9)); w.at(wp, F.turn([[0,.1],[2.5,-1.9,.5],[3.75,.62,.75],[7.4,1.2],[34,1.3]], t)); w.g.visible = t > .45;
    w.seq2([[0,'phase_in'],[.5,'phase_in'],[1.1,'idle_shift'],F.step(2.1,'stretch_walk',wk,t),[3.1,'listen',1,1],[6.1,'offering'],[9.4,'idle_wellkeeper_vessel',1,1.5],[15,'idle_wellkeeper_watch'],[34,'idle_wellkeeper_vessel',1,2]], t, .45);
    e.at(V3(.2,0,-4), F.turn([[0,0],[35,.05]], t)); e.seq2([[0,'listen'],[5.4,'consider'],[9,'idle_elder_rest'],[32.6,'idle_elder_tendrils',1,2.2],[36,'offering',.8]], t, .5);
    m.at(V3(-9,0,t < 33 ? 7.2 : 6.6), t < 33 ? Math.PI : 2.1); m.seq2([[0,'idle_mender_brace'],[10.8,'idle_mender_lens',1,1.5],[13,'idle_mender_brace',1.2,2],[16,'idle_mender_lens']], t, .4); if (t > 33) m.at(V3(-3.6,0,2.6), way([0,-3.6,0,2.6],[0,0,0,0])); m.g.visible = t < 27.3 || t > 32.9;
    const gk = [[0,8,0,3.4],[19.2,8,0,3.4],[22.4,3.9,0,.6],[40,3.9,0,.6]], gp = kf(gk, t); g.at(gp, F.turn([[0,-.5],[19.4,way(gk[1],gk[2])],[23,way(gk[2],[0,0,0,0])]], t)); g.seq2([[0,'idle_gatherer_forage',1,1],[8,'idle_gatherer_basket'],[16,'idle_gatherer_forage',1,2],F.step(19.2,'stretch_walk',gk,t),[22.4,'idle_gatherer_basket',1,1]], t, .4);
    const yk = [[0,5,0,-3.6],[23.2,5,0,-3.6],[27.6,12.6,0,-9.4],[33,12.6,0,-9.4],[33.01,3,0,-2.9],[40,3,0,-2.9]], yp = kf(yk, t), yw = way(yk[1],yk[2]); y.at(yp, t < 33 ? F.turn([[0,1.9],[21.4,.55],[23.5,yw]], t) : way([0,3,0,-2.9],[0,0,0,0])); y.seq2([[0,'idle_wayfinder_point'],[20.6,'idle_wayfinder_lantern',1,1.2],F.step(23.2,'stretch_walk',yk.slice(0,3),t),[33,'idle_wayfinder_lantern']], t, .4);
    // the hunt: the Mourner has the lost one's scent
    const ok = [[0,-8,0,-5],[27.3,-8,0,-5],[27.31,4,0,6.3],[29.8,-2.3,0,9.2],[33,-2.3,0,9.2],[33.01,-2,0,-3.4],[40,-2,0,-3.4]], op = kf(ok, t), ay = way(ok[2],ok[3]); o.at(op, t < 27.3 ? -2.4 : t < 33 ? ay : way(ok[5],[0,0,0,0])); o.seq2([[0,'idle_mourner_vigil'],F.step(27.3,'stalk',ok.slice(2,4),t,2.1),[29.85,'attack',1],[31.2,'idle_mourner_grieve',1,1.6],[33,'mourn']], t, .3);
    const ak = [[27,-.6,0,8.4],[29.4,-4.4,0,10.2],[30.6,-4.4,0,10.2],[31.1,-5.6,0,10.7]], kn = seg(t,30.7,31.7), A = X.A; A.g.visible = t > 26.9 && t < 32.2; A.at(kf(ak, t), F.turn([[27,way(ak[0],ak[1])],[29.8,ay+Math.PI,.45]], t)); A.seq2([F.step(26,'walk',ak.slice(0,2),t,2.6),[29.4,'idle_aberrant']], t); A.hurt(t > 30.6 && t < 31.1 ? 1 : 0); A.g.rotation.x = -1.25*kn; A.fade(t < 31.2 ? 1 : 1-seg(t,31.2,32.1));
    // the player: comes up the paving, gives, is startled, follows the light, stands with them at the end
    const pk = t < 20 ? [[0,3.4,0,12],[4.6,1,0,4.4],[7.5,1,0,4.4],[8,1.5,0,5.6],[20,1.5,0,5.6]] : t < 33 ? [[20,5.4,0,-.4],[23.7,5.4,0,-.4],[25,7.6,0,-3.6],[27.8,12,0,-6.4],[33,12,0,-6.4]] : [[33,2,0,4.6],[40,2,0,4.6]]; P.path(t > 25.5 && t < 33 ? yk.slice(0,3).map(k => [k[0], k[1]-1.7, 0, k[3]-1.3]) : pk, t); if (t > 4.5 && t < 20 || t > 33) P.face(H); if (t > 20 && t < 23.6) P.face(yp); P.look(t < 6 ? at(w,3) : t < 20 ? V3(0,2+seg(t,7,8),0) : t < 33 ? at(y,3.2) : t < 37 ? at(e,3) : V3(0,4,-3));
    if (t > 5.2 && t < 6.3) P.arm(1.7-1.1*seg(t,5.6,5.9)); if (t > 7.3 && t < 9){ const q = seg(t,7.3,7.6)*(1-seg(t,8.4,9)); P.parts.right_arm.rotation.set(-1.9*q,0,-.5*q); P.parts.left_arm.rotation.set(-1.7*q,0,.5*q); } if (t > 20.6 && t < 22.6) P.arm(1.75*seg(t,20.6,21)); P.g.visible = !(t > 10.4 && t < 20.2 || t > 27.3 && t < 33); X.bt.visible = t > 20 && t < 21.7;
    const u = seg(t,5.75,6.9); X.off.visible = t > 4.6 && t < 6.95; X.off.position.copy(t < 5.75 ? V3(.72,1.3,3.75) : arc(V3(.72,1.5,3.7), V3(0,-.3,.6), u, 1.5)); X.off.rotation.y = t*4;
    // light: the well breathes, answers, and opens for the rite
    const rise = seg(t,.2,1.4)*(1-seg(t,2.4,3.6)), ans = seg(t,7,7.4)*(1-seg(t,9.2,11)), rite = seg(t,33.4,36.6), gl = Math.max(rise*.8, ans, rite*.85); X.wl.intensity = .2+.07*Math.sin(t*1.7)+.5*gl+.35*rite; X.up.set(V3(0,-.4,0), V3(0,5+6*gl,0), .3*gl+.22*rite);
    if (gl > .15) X.pour('w', 10+36*gl, n => X.emit('reverse_portal', V3(0,-.2,0), {n, r:1.2, flat:true, v:[0,2.4+2*gl,0], sp:.3, size:.2, life:1.4, col:'#a8fff2'})); X.pour('w0', 5, n => X.emit('end_rod', V3(0,-.3,0), {n, r:1.3, flat:true, v:[0,.6,0], sp:.1, size:.1, life:1.8, col:'#a8fff2'}));
    // the Mender's work
    const mh = m.wpos('hand_right').clone(), gt = V3(-9,3,5), wake = seg(t,13.6,14.6); X.gate.material.opacity = .5*wake; X.gate.material.map.offset && 0; if (t > 11 && t < 13.7) X.pour('mend', 30, n => { for (let i=0;i<n;i++){ const c = V3(-9+(Math.random() < .5 ? -1.6 : 1.6), 1+Math.random()*4.4, 5); X.emit('witch', c, {n:1, r:.2, v:mh.clone().sub(c).multiplyScalar(-.1).toArray(), sp:.3, size:.2, life:.8}); } });
    if (t > 14 && t < 16.4) X.pour('gw', 16, n => X.emit('portal', gt, {n, r:1.6, v:[0,.2,1.4], sp:.5, size:.16, life:1})); X.glow.color.set(t < 18 ? '#a07aff' : t < 27.3 ? '#8fd0ff' : t < 31 ? '#c05cff' : '#b8a0ff');
    // stray experience: it drifts to the hand, then into the basket on its back
    const hand = g.wpos('hand_right').clone(), bk = g.wpos('role_gatherer_0').clone(); bk.y += .4; X.xp.forEach((q, i) => { const t0 = 16.5+i*.62, u1 = seg(t,t0,t0+.7), u2 = seg(t,t0+.7,t0+1.5), a = i*1.35, h = V3(8+Math.cos(a)*(1+i*.12), .3+Math.sin(t*3+i)*.06, 3.6+Math.sin(a)*1.1); q.visible = t > 15.5 && t < t0+1.5; q.position.copy(h.lerp(hand,u1).lerp(bk,u2)); q.position.y += Math.sin(u2*Math.PI)*.6; q.material.rotation = t*1.4+i; });
    if (t > 16.4 && t < 23) X.pour('xp', 9, n => X.emit('glow', bk, {n, r:.35, v:[0,.4,0], sp:.3, size:.12, life:.8, col:'#c8ff6a'}));
    // the mote goes from the bottle to the Wayfinder's lantern
    const la = y.wpos('role_wayfinder_1').clone(), mv = seg(t,21.7,22.6), orb = V3(Math.sin(t*3.2)*.45, .35+Math.sin(t*4)*.12, Math.cos(t*3.2)*.45), mp = t < 33 ? V3(5.3,1.35,-1.2).lerp(la.clone().add(orb), mv) : V3(0,1,0).lerp(V3(0,6.9,-7), seg(t,35.4,38)).add(V3(Math.sin(t*2.6)*.9*(1-seg(t,37,38.4)), 0, Math.cos(t*2.6)*.9*(1-seg(t,37,38.4)))); X.mote.at(mp, t*1.5); X.mote.seq2([[0,'released'],[21.7,'released'],[22.7,'follow'],[37,'drift_pulse']], t); X.mote.g.visible = t > 21.7 && t < 27.3 || t > 35.3;
    if (X.mote.mats) X.mote.mats.forEach(q => { q.color.setScalar(1.5); q.depthWrite = true; }); if (X.mote.g.visible) X.pour('mt', 9, n => X.emit('end_rod', mp, {n, r:.15, v:[0,-.2,0], sp:.2, size:.09, life:.8, col:'#d8ccff'}));
    X.glow.intensity = t < 13.2 ? 1.5*seg(t,10.6,11.4) : t < 18 ? 1.1*wake*(1-seg(t,16.4,17.6)) : t < 27.3 ? .8*seg(t,20.6,21.2) : t < 31 ? .7 : t < 32.9 ? 2.6 : .9*seg(t,37,38.2); X.glow.position.copy(t < 13.2 ? V3(-7.8,2.5,5.7) : t < 18 ? V3(-9,3,6) : t < 27.3 ? la : t < 31 ? at(A,2.4).add(V3(.5,0,-.4)) : t < 32.9 ? V3(-3.5,2.4,10.3) : V3(0,6,-6));
    X.w = w.wpos('head').clone().add(V3(0,.2,0)); X.m = m.wpos('head').clone().add(V3(0,.2,0)); X.g = g.wpos('head').clone().add(V3(0,.1,0)); X.gh = hand; X.y = y.wpos('head').clone().add(V3(0,.2,0)); X.la = la; X.o = o.wpos('head').clone().add(V3(0,.2,0)); X.e = e.wpos('head').clone().add(V3(0,.2,0)); X.a = at(A,2.3); },
  shots:[[0, {on:X => V3(0,1.7,0), a:[0,0,4], at:(X,t,u) => V3(lerp(1.9,1.3,u),lerp(.75,1.15,u),lerp(6.4,4.9,u)), fov:52}],
    [3, {on:X => X.w, a:[34,-26,2.5], b:[24,-20,2], fov:42}],
    [5.1, {on:X => V3(-.5,1.5,.6), a:[0,0,4], at:(X,t,u) => V3(lerp(2.4,2.2,u),2.15,lerp(7,6.5,u)), fov:46, focus:(X,t) => t < 5.8 ? V3(.8,1.4,4) : V3(0,1.4,0)}],
    [7, {on:X => V3(-.9,1.9,-.2), a:[96,-4,6], b:[82,1,6.6], fov:50}],
    [8.8, {on:X => X.w, a:[62,-8,2.2], b:[74,-4,2.6], fov:42}],
    [10.8, {on:X => X.m, a:[0,0,4], at:(X,t,u) => V3(lerp(-7.9,-8.2,u),lerp(2.3,2.7,u),lerp(3.9,4.35,u)), fov:46}],
    [13.2, {on:X => V3(-9,2.5,5.4), a:[0,0,4], at:(X,t,u) => V3(lerp(-5.6,-5.9,u),lerp(1,.8,u),lerp(12.4,11.6,u)), fov:46}],
    [16.2, {on:X => X.g.clone().lerp(X.gh,.35), a:[52,-10,4], b:[34,-4,3.5], fov:48}],
    [19.4, {on:X => X.g.clone().add(V3(0,-.5,0)), a:[0,0,4], at:(X,t,u) => X.g.clone().add(V3(-3.3,-1.2,lerp(1,.2,u))), fov:46}],
    [21, {on:X => X.y.clone().lerp(X.la,.45), a:[-28,-10,3.2], b:[-10,-4,3.3], fov:46}],
    [23.4, {on:X => X.y.clone().add(V3(0,-.9,0)), a:[0,0,4], at:(X,t,u) => V3(9.9,.8,-3.9), fov:54, follow:9}],
    [25.5, {focus:(X,t) => X.y.clone().lerp(V3(30,5,-27), seg(t,25.8,26.8)), on:X => X.y.clone().lerp(V3(30,5,-27),.3), a:[0,0,4], at:(X,t,u) => X.y.clone().add(V3(-4.6,-.8,1.6+.8*u)), fov:48}],
    [27.3, {follow:20, on:X => X.a.clone().lerp(X.o,.4), a:[0,0,4], at:(X,t,u) => X.a.clone().add(V3(-2.5,-.5,.1)), fov:50, focus:(X,t) => X.a.clone().lerp(X.o, seg(t,27.8,28.6))}],
    [29.2, {on:X => X.a.clone().lerp(X.o,.5).add(V3(0,-.5,0)), a:[22,-8,4.6], b:[30,-11,4], fov:52}],
    [31.1, {on:X => X.o, a:[-98,-20,3], b:[-78,-15,2.6], fov:42}],
    [32.9, {on:X => X.e, a:[-34,-22,2.7], b:[-14,-14,2.2], fov:42}],
    [35.4, {on:X => V3(0,lerp(2,3.2,seg(X.t,36,39)),-1.6), a:[8,3,9], b:[-14,13,12.6], fov:48}]],
  caps:[[1.2,'They keep to their wells, far from any living domain.'],[4.6,'The Wellkeeper hears your offering, and the well answers.'],[10.9,'The Mender wakes a broken Rift Gate.'],[16.3,'The Gatherer carries stray experience home.'],[21.1,'Give the Wayfinder a mote: it walks you to the next well.'],[27.4,'The Mourner hunts the ones they have lost.'],[32.9,'And the Elder leads the rites.'],[37.8,'']],
  cues:[[.5,X => { X.snd('the_first/arrive'); X.emit('reverse_portal', V3(0,0,0), {n:26, r:.7, sp:1.2, v:[0,2.6,0], size:.26, life:1.3, col:'#a8fff2'}); }],[2.9,X => X.snd('the_first/step')],[3.5,X => X.snd('the_first/step',.8,.95)],[3.9,X => X.snd('the_first/ambient',.8)],[5.75,X => X.P.swing(X.t,X.t)],[6.95,X => { X.emit('reverse_portal', V3(0,-.2,.4), {n:16, r:.3, sp:1.6, v:[0,1.6,0], size:.2, life:.7, col:'#a8fff2'}); }],[7.15,X => { X.snd('the_first/answer'); X.shake(.7); X.flash(V3(0,1.6,0),'#a4d4ff',2,.8); X.emit('reverse_portal', V3(0,0,0), {n:50, r:.9, sp:2, v:[0,5,0], size:.32, life:1.4, col:'#a8fff2'}); }],
    [13.7,X => { X.snd('the_first/arrive',1,1.1); X.shake(.5); X.flash(V3(-9,3,6),'#a07aff',2,.8); X.bits('cracked_end_stone_bricks', V3(-9,5.6,5.6), 8, {sp:2}); X.emit('portal', V3(-9,3,5.2), {n:40, r:1.4, sp:2, v:[0,0,1.6], size:.24, life:1}); }],[19.9,X => X.snd('the_first/step')],[20.9,X => X.snd('the_first/step')],[21.7,X => { X.snd('void_mote/ambient'); X.emit('end_rod', V3(5.3,1.5,-1.2), {n:12, r:.1, sp:1, v:[0,.6,0], size:.12, life:.6, col:'#d8ccff'}); }],[24.1,X => X.snd('the_first/step')],[25.1,X => X.snd('the_first/step')],[26,X => X.snd('the_first/step')],[26.9,X => X.snd('the_first/step')],
    [27.5,X => X.snd('aberrant/ambient')],[28.3,X => X.snd('the_first/step')],[29.1,X => X.snd('the_first/step')],[29.5,X => X.snd('aberrant/stare',.8)],[30.6,X => { X.snd('aberrant/hurt'); X.shake(1.1); X.flash(X.a,'#e0b0ff',1.4,.3); X.emit('crit', X.a, {n:22, sp:4, v:[-1,1,.4], size:.24, life:.5, g:5}); }],[31.2,X => { X.snd('aberrant/death',.8); X.emit('portal', at(X.A,1), {n:40, r:.9, sp:1.2, v:[0,1,0], size:.26, life:1.4}); }],[33.4,X => X.snd('the_first/ambient',1,.85)],[36.4,X => { X.snd('the_first/answer',.8,.9); X.emit('reverse_portal', V3(0,0,0), {n:40, r:1, sp:1.4, v:[0,4.4,0], size:.3, life:1.5, col:'#a8fff2'}); }],[38,X => { X.snd('void_mote/ambient'); X.flash(V3(0,6,-6),'#d8ccff',1.4,1); }]]});

// ---------- Void Mote ----------
trailer('void-mote', {...WASTE, title:'Void Mote', dur:24, still:5.1, biome:'first_margin', haze:'#33708a', hazeK:.55, top:'#0a1a28', key:.24, amb:.34, rim:.7, rimCol:'#8fc4ff', bloom:1.15, slow:[[3.46,3.72,.4],[10.18,10.5,.35]],
  set(X){ FIRST.isle(X, 16, 10); FIRST.well(X, -7, -7, {cols:[[-4,3,4]]}); for (const [x,z,b] of [[2,-1,'end_stone'],[3,-1,'cracked_end_stone_bricks'],[3,-2,'end_stone_bricks']]) X.put(x,1,z,b); X.put(3,2,-2,'purpur_pillar'); X.put(-3,1,2,'end_stone'); X.put(-3,2,2,'end_rod'); X.put(-4,1,2,'end_stone_brick_slab'); SET.chorus(X, 7, -7, 1); SET.chorus(X, -2, -12, 1);
    X.M = X.mob('void-mote', {s:2.4}); X.o = [0,1,2,3].map(i => X.mob('void-mote', {s:1.7})); X.P = X.player('#4a8f4a'); X.bt = X.P.hold('mote', .042); X.em = X.bt.clone(); X.P.parts.right_arm.add(X.em); X.em.traverse(m => { if (m.isMesh) m.material = new TH.MeshLambertMaterial({color:'#cfe6f2', transparent:true, opacity:.5}); }); // the same bottle, empty: clear glass
    X.glow = X.lamp(V3(), '#b8a8ff', .5, 7); X.gl2 = X.lamp(V3(-3,2.9,2), '#fff0ff', .22, 5); },
  upd(t, X){
    const P = X.P, M = X.M, hand = () => { const h = P.parts.right_arm; h.updateWorldMatrix(true, true); return h.localToWorld(V3(0,-.72,.3)); };
    // a lively line: it darts, stops dead, hangs, darts again; round the rod, under the player's nose, away, and back
    const K = [[0,-6.2,.2,-6.4],[.9,-5.2,2.6,-4],[1.7,-1.2,1.1,-.6],[2.3,1.6,1.2,1.2],[2.7,3.2,3.1,-1.1],[3.3,2.5,2,-.4],[4.2,1.2,1.5,1.5],[5.2,1.1,1.6,1.7],[5.6,-2.2,2.7,1.2],[6,-3.9,2.9,1.7],[6.4,-3.2,2.9,2.9],[6.8,-2.1,2.8,2],[7.3,.2,1.6,1.4],[8,1.15,1.78,2.95],[9.3,1.2,1.75,2.98],[9.55,.55,2,2.3]], sp = K.length;
    P.path([[0,3.6,0,8.4],[2.6,1.7,0,5],[3.3,1.6,0,4.6],[6.4,1.6,0,4.6],[7.2,1.45,0,4.15],[24,1.45,0,4.15]], t); if (t > 3) P.face(V3(lerp(1.4,1,seg(t,3,4)),0,0));
    let p = line(K, Math.min(t,9.55)); const c = P.g.position;
    // caught: the player steps, sweeps the bottle, and it is in; then it is let go again
    if (t > 6.9 && t < 9.4){ const q = seg(t,6.9,7.5); P.parts.right_arm.rotation.set(-1.25*q,0,-.12*q); } if (t > 9.4 && t < 15){ const sw = seg(t,9.5,9.95), hold = seg(t,10.2,10.7), dn = seg(t,14.2,14.9); P.parts.right_arm.rotation.set(lerp(-1.25,lerp(-2.05,-1.42,hold),sw)*(1-dn),lerp(0,-.18,hold)*(1-dn),-.1*(1-dn)); P.parts.left_arm.rotation.x = -.35*seg(t,10.3,10.8)*(1-dn); }
    const h = hand(), u = seg(t,9.75,10.2), v = seg(t,13.4,14.3), W2 = [[13.4,h.x,h.y,h.z],[14.1,h.x-.2,h.y+1.1,h.z-.2],[15,.1,2.3,2.2],[16,1.7,2.5,2.4],[16.9,2.5,1.7,3.3],[17.8,1.2,1.6,2.7],[19,1,1.75,2.6],[20.4,.5,2.4,1.8],[22.4,-.2,3.6,.4]]; if (t > 9.55 && t < 13.4) p = p.lerp(h, u); if (t >= 13.4){ if (!X.w2 || t < 13.55) X.w2 = W2; p = line(X.w2, t); }
    X.em.visible = t < 10.18 && t > 6.7 || t > 13.4 && t < 15; X.bt.visible = t > 10.18 && t <= 13.4; const caught = t > 10.18 && t < 13.4, bob = t > 3.4 && t < 9.5 || t > 14 ? Math.sin(t*4.2)*.05 : 0; p.y += bob;
    M.at(p, 0); const vel = V3().copy(p).sub(X.lp || p).divideScalar(Math.max(X.dt,.02)); X.lp = p.clone(); X.yw = X.yw || 0; if (Math.hypot(vel.x,vel.z) > .7) X.ty = Math.atan2(vel.x,vel.z); else X.ty = yaw(p, c); X.yw += Math.atan2(Math.sin((X.ty||0)-X.yw), Math.cos((X.ty||0)-X.yw))*(1-Math.exp(-X.dt*9)); M.g.rotation.set(cl(vel.y*-.07,-.5,.5), X.yw, 0, 'YXZ');
    M.g.visible = !caught && t < 22.4; const sq = cl(vel.length()*.03,0,.3); M.g.scale.set((1-sq*.6)*(1-.75*u*u*(t < 13 ? 1 : 0)), (1-sq*.6)*(1-.75*u*u*(t < 13 ? 1 : 0)), (1+sq*1.3)*(1-.75*u*u*(t < 13 ? 1 : 0))); if (t >= 13.4) M.g.scale.multiplyScalar(.3+.7*v);
    if (M.mats) [M].concat(X.o).forEach(q => q.mats && q.mats.forEach(m => { m.color.setScalar(1.5); m.depthWrite = true; })); // it is the light here
    M.seq2([[0,'follow'],[2.9,'drift_play',1.4],[4,'drift_peer',1.3,1],[5.3,'follow',1.5],[7.3,'drift_flutter',1.5,2],[9.4,'startle'],[13.4,'released'],[14.6,'follow',1.4],[17.6,'drift_play',1.2,1],[20.3,'fade']], t, .25);
    // the others: one wakes behind it, two chase each other round the well's column, one watches from the wall
    X.o.forEach((m, i) => { const a = t*(i < 2 ? 1.5 : .5)+i*(i < 2 ? .7 : 2), q = i < 2 ? V3(-7+Math.cos(a)*2.4, 2.6+Math.sin(t*1.3+i)*.7, -6+Math.sin(a)*2.4) : i === 2 ? V3(3.1+Math.sin(t*.9)*.25, 3.5+Math.sin(t*2)*.12, -1.9) : V3(-3+Math.cos(t*.8)*1.1, 2.7+Math.sin(t*1.6)*.25, 2+Math.sin(t*.8)*1.1), w = seg(t,14.6,17), z = V3(1.2+Math.cos(t*.9+i*1.57)*(1.9+i*.2), 1.6+i*.45+Math.sin(t*2+i)*.15, 3.4+Math.sin(t*.9+i*1.57)*(1.7+i*.2)); m.at(q.lerp(z, i > 1 ? w : 0), -a); m.seq2([[0,['follow','follow','drift_flutter','drift_gyre'][i],1.2],[9.3,['follow','follow','drift_peer','drift_play'][i]],[18.8,'follow']], t+i*.3); });
    P.look(t < 1.6 ? V3(-4,2,-3) : caught ? h : p); if (t > 5 && t < 6.4) P.g.rotation.y += .0;
    X.glow.position.copy(p).add(V3(.1,.1,.35)); X.glow.intensity = (caught ? .55+.1*Math.sin(t*9) : .42)*(1-seg(t,20.8,22.3)); const tr = Math.min(26, 6+vel.length()*3.5); if (t < 22) X.pour('s', caught ? 5 : tr, n => X.emit('end_rod', caught ? h : p.clone().add(V3(0,.3,0)), {n, r:.12, v:[0,caught ? .25 : -.1,0], sp:.22, size:.085, life:caught ? .5 : .95, g:caught ? 0 : .25, col:'#d8ccff'})); if (t > 20.6 && t < 22.4) X.pour('f', 26, n => X.emit('end_rod', p.clone().add(V3(0,.3,0)), {n, r:.35, v:[0,.7,0], sp:.3, size:.09, life:1.4, col:'#bfeaff'}));
    X.m = p.clone().add(V3(0,.38,0)); X.h = h; X.hd = c.clone().add(V3(0,1.62,0)); },
  shots:[[0, {follow:11, on:X => X.m, a:[0,0,4], at:(X,t,u) => V3(lerp(1.4,2.2,u), lerp(.7,.9,u), lerp(3.4,2.6,u)), fov:54, fov2:46}],
    [2.95, {follow:10, on:X => X.m, a:[-34,4,2.3], b:[-12,0,1.7], fov:42}],
    [5.2, {follow:5, on:X => X.m.clone().lerp(V3(-2.6,2.3,2),.4), a:[22,-4,4.6], b:[40,-8,4], fov:48}],
    [7, {on:X => X.m.clone().lerp(X.hd,.5), a:[-72,-3,3.7], b:[-84,1,2.3], fov:44, follow:14}],
    [9.35, {on:X => X.h.clone().lerp(X.hd,.4).lerp(X.m,.4*(1-seg(X.t,9.9,10.3))), a:[152,-6,3.5], b:[136,-2,2.7], fov:46, follow:9}],
    [10.6, {on:X => X.h.clone().lerp(X.hd,.3).add(V3(0,.05,0)), a:[-104,4,1.75], b:[-84,0,1.4], fov:42, focus:X => X.h}],
    [13.2, {follow:7, on:X => X.m.clone().lerp(X.hd,.35), a:[-52,-6,4], b:[-22,-2,3.8], fov:50}],
    [17.2, {follow:14, on:X => X.m, a:[-66,2,2], b:[-40,-4,1.8], fov:42}],
    [19.8, {follow:4, on:X => X.m.clone().lerp(X.hd,.55), a:[150,-10,3.6], b:[128,2,4.6], fov:46}]],
  caps:[[.8,'A spark that got loose from the void.'],[5.4,'It will play with anything.'],[9.2,'It goes into a glass bottle,'],[13.3,'and comes out again.'],[18.4,'Left alone, it fades.'],[22.2,'']],
  cues:[[.35,X => X.snd('void_mote/ambient',.8)],[2.5,X => X.snd('void_mote/ambient',.7,1.25)],[4.2,X => X.snd('void_mote/ambient',.9,1.1)],[5.9,X => { X.snd('void_mote/ambient',.7,1.4); X.emit('end_rod', V3(-3,2.6,2), {n:8, r:.1, sp:1, v:[0,.3,0], size:.09, life:.6}); }],[8.1,X => X.snd('void_mote/ambient',.8,1.2)],[9.5,X => X.snd('void_mote/hurt',.5,1.2)],[10.18,X => { X.snd('void_mote/hurt',.8); X.flash(X.h,'#cfc0ff',1.2,.35); X.emit('end_rod', X.h, {n:18, r:.1, sp:1.6, v:[0,.4,0], size:.12, life:.6, col:'#d8ccff'}); }],[13.4,X => { X.snd('void_mote/ambient',1,1.3); X.flash(X.h,'#cfc0ff',1.2,.4); X.emit('end_rod', X.h, {n:18, r:.1, sp:1.3, v:[0,1.2,0], size:.12, life:.7, col:'#d8ccff'}); }],[16.9,X => X.snd('void_mote/ambient',.7,1.35)],[20.6,X => X.snd('void_mote/death')]]});

// ---------- the Hollow: lost its well; a mote steadies it, a well makes it whole ----------
trailer('hollow', {...WASTE, title:'The Hollow', dur:29, still:10.8, haze:'#33708a', hazeK:.55, top:'#0a1826', key:.24, keyCol:'#dfe6ff', amb:.32, rim:.8, rimCol:'#9fc4ff', shadow:15, slow:[[20.95,21.3,.35]],
  set(X){ FIRST.isle(X, 20, 14); FIRST.well(X, 5, -4, {cols:[[5,3,4],[-2,-6,4],[5,-5,3]]}); X.put(-7,1,5,'purpur_pillar'); for (let k=0;k<3;k++) X.blk('purpur_pillar', -6+k, .5, 5, {rz:Math.PI/2}); X.put(-9,1,-4,'end_stone_bricks'); X.put(-9,2,-4,'cracked_end_stone_bricks'); X.put(-8,1,-4,'end_stone_brick_slab'); X.put(-6,1,-6,'end_stone'); X.put(-6,2,-6,'bone_block'); SET.chorus(X, -12, -8, 1); SET.chorus(X, 12, 7, 1);
    X.H = X.mob('hollow'); X.F = X.mob('the-first@wellkeeper'); X.M = X.mob('void-mote', {s:2}); X.P = X.player(); X.bt = X.P.hold('mote', .042); X.glow = X.lamp(V3(), '#b9a0ff', .25, 9); X.up = X.shaft(V3(5,-.4,-4), V3(5,8,-4), 2.4, '#8ff0e6', 0); },
  upd(t, X){
    const H = X.H, F = X.F, P = X.P, S = FIRST, hk = [[0,-10,0,3.4],[6.4,-3.4,0,1.6],[12.4,-3.1,0,1.4],[17.4,3.4,0,-.5],[29,3.4,0,-.5]], W0 = V3(5,0,-4), hp = kf(hk, t); hp.y = .12+Math.sin(t*1.1)*.1+(t > 17.4 ? .5*seg(t,18,20.6) : 0);
    const pk = [[0,1.6,0,12],[2.6,1.6,0,12],[6.6,-1.5,0,5.2],[12,-1.5,0,5.2],[17,.7,0,1.4],[29,.7,0,1.4]]; P.path(pk, t); if (t > 6.3 && t < 12.2 || t > 16.8) P.face(t > 24 ? F.g.position : hp); P.look(t > 12.4 && t < 16.8 ? (Math.sin(t*1.6) > .2 ? at(H,3) : W0) : at(H,t > 21 ? 3.1 : 2.8));
    H.at(hp, S.turn([[0,1.75],[8.8,yaw(V3(-3.4,0,1.6),V3(-1.5,0,5.2)),1.6],[13.4,yaw(V3(-3.1,0,1.4),V3(3.4,0,-.5)),1.2],[18.4,yaw(V3(3.4,0,-.5),W0),1.2]], t)); H.g.rotation.z = .07*Math.sin(t*.8)*(1-seg(t,11.6,12.4));
    H.seq2([[0,'drift_loose'],[2.6,'drift_look',1,.6],[6,'drift_curl',1,1.6],[9.3,'drift_reach',1,1.9],[11.7,'restore'],[14.3,'steady'],[18.2,'restore',.85]], t, .6); H.g.visible = t < 21; if (t > 20.7) H.g.position.x += Math.sin(t*70)*.03;
    F.g.visible = t >= 21; F.at(V3(3.4,0,-.5), S.turn([[0,yaw(V3(3.4,0,-.5),W0)],[26.2,yaw(V3(3.4,0,-.5),V3(.7,0,1.4)),1.3]], t)); F.seq2([[0,'phase_in'],[21,'phase_in'],[21.6,'idle_hands',1,1.8],[24.6,'consider',1,1.6]], t, .3);
    [H, X.M].forEach(q => q.mats && q.mats.forEach(m => { m.depthWrite = true; })); if (X.M.mats) X.M.mats.forEach(m => m.color.setScalar(1.5)); // see-through, but the lens must know where it is
    // the bottle is opened, the mote crosses over, and comes to rest over its hand, then its heart
    if (t > 7 && t < 9.3) P.arm(1.5*seg(t,7,7.6)*(1-seg(t,8.7,9.3))); X.bt.visible = t < 8.3; const hd = H.wpos('hand_right').clone(), hl = H.wpos('hand_left'), h = hl.y > hd.y ? hl.clone() : hd, ch = H.wpos('chest').clone(), m0 = V3(-1.8,1.5,4.4), a = seg(t,8.5,10), b = seg(t,11.1,11.7);
    const mp = m0.clone().lerp(h.clone().add(V3(0,.25+Math.sin(t*3)*.06,0)), a).add(V3(Math.sin(t*2.6)*.35*Math.sin(a*Math.PI), Math.sin(a*Math.PI)*.7, 0)).lerp(ch, b); X.M.at(mp, t*1.6); X.M.g.visible = t > 8.3 && t < 11.75; X.M.g.scale.setScalar((.3+.7*seg(t,8.3,8.9))*(1-.6*b)); X.M.seq2([[0,'released'],[8.3,'released'],[9.5,'follow']], t); if (X.M.g.visible) X.pour('mt', 14, n => X.emit('end_rod', mp, {n, r:.12, v:[0,-.15,0], sp:.2, size:.09, life:.9, col:'#d8ccff'}));
    // it sheds itself as it goes, until it is held together
    const loose = t < 11.6 ? 1 : 0; if (loose) X.pour('loose', 20, n => { for (let i=0;i<n;i++) X.emit('white_ash', hp.clone().add(V3((Math.random()-.5)*.9, .6+Math.random()*2.8, (Math.random()-.5)*.6)), {n:1, r:.1, v:[-.5,-.35,0], sp:.25, size:.16, life:1.8, col:'#c9b8e6'}); });
    const pull = seg(t,18,20.8)*(t < 21 ? 1 : 0), aft = t >= 21 ? 1-seg(t,21.4,24) : 0; if (pull > .05) X.pour('back', 24+44*pull, n => { for (let i=0;i<n;i++){ const s = V3(5+(Math.random()-.5)*2.4, -.2, -4+(Math.random()-.5)*2.4), q = at(H, .5+Math.random()*2.8); X.emit('reverse_portal', s, {n:1, r:.1, v:q.sub(s).multiplyScalar(1.25).toArray(), sp:.2, drag:.2, size:.2, life:.8, col:'#a8fff2'}); } });
    X.pour('w0', 6, n => X.emit('end_rod', V3(5,-.3,-4), {n, r:1.3, flat:true, v:[0,.6,0], sp:.1, size:.1, life:1.8, col:'#a8fff2'})); X.wl.intensity = .2+.06*Math.sin(t*1.7)+.55*pull+.5*aft+.3*seg(t,23,25); X.up.set(V3(5,-.4,-4), V3(5,5+4*Math.max(pull,aft),-4), .3*Math.max(pull,aft)+.17*seg(t,24,26));
    X.key.intensity = 1.42*(.2+.14*seg(t,21,23)); X.glow.color.set(t < 17.8 ? '#b9a0ff' : t < 21 ? '#8ff0e6' : '#c8e8ff'); X.glow.position.copy(t < 8.3 ? at(H,2.2).add(V3(.8,0,.9)) : t < 11.7 ? mp : t < 17.8 ? ch.clone().add(V3(.5,.2,.6)) : V3(4.4,2.2,-1.7)); X.glow.intensity = t < 8.3 ? .22 : t < 11.7 ? .8*a+.2 : t < 17.8 ? .5 : t < 21 ? .3+1.1*pull : .5+1.2*aft;
    X.h = H.wpos('head').clone().add(V3(0,.2,0)); X.f = F.wpos('head').clone().add(V3(0,.2,0)); X.hand = h; X.mp = mp; X.c = ch; X.pp = P.g.position.clone().add(V3(0,1.4,0)); },
  shots:[[0, {on:X => X.c.clone().add(V3(0,-.1,0)), a:[0,0,4], at:(X,t,u) => V3(lerp(-3.9,-4.3,u),lerp(.55,.75,u),lerp(7.6,6.9,u)), fov:46, follow:5}],
    [3.5, {on:X => X.h, a:[74,-18,2.5], b:[98,-10,2], fov:42, follow:8}],
    [6.2, {on:X => X.c, a:[0,0,4], at:(X,t,u) => V3(lerp(.7,.3,u),2,lerp(8.3,7.5,u)), fov:44, focus:(X,t) => X.pp.clone().lerp(X.c, seg(t,6.6,7.3))}],
    [8.3, {on:X => X.mp.clone().lerp(X.c,.35), a:[112,-6,4.6], b:[98,-8,3.7], fov:46, follow:6}],
    [10.2, {on:X => X.hand.clone().lerp(X.h,.5+.45*seg(X.t,11.1,11.9)), a:[34,-12,2.6], b:[50,-8,2.4], fov:46, focus:(X,t) => X.hand.clone().lerp(X.h, seg(t,11,11.5)), follow:9}],
    [12.6, {on:X => X.pp.clone().lerp(X.c,.6), a:[56,-8,5.6], b:[74,-5,4.8], fov:46, follow:7}],
    [15.2, {on:X => V3(2.4,1.6,-.6), a:[0,0,4], at:(X,t,u) => V3(lerp(9.6,9,u),lerp(2,2.5,u),lerp(-6.9,-6.6,u)), fov:50}],
    [18, {on:X => X.h, a:[128,-24,2.7], b:[146,-16,2.2], fov:42}],
    [19.9, {on:X => V3(3.4,2.35,-1), a:[62,-10,6.4], b:[70,-8,5.8], fov:50}],
    [22, {on:X => X.f, a:[134,-18,2.5], b:[112,-10,2.2], fov:44}],
    [24.7, {on:X => V3(lerp(2.6,3.2,seg(X.t,25,28)),1.9,-.6), a:[-14,-3,5.4], b:[6,6,8.4], fov:46}]],
  caps:[[1.2,'One of the First that lost its well.'],[3.8,'It is coming apart.'],[7,'Set a Bottled Void Mote free beside it.'],[11.4,'It steadies.'],[12.6,'Lead it to a well,'],[18.4,'and it is whole again.'],[27,'']],
  cues:[[.8,X => X.snd('hollow/ambient')],[4.4,X => X.snd('hollow/ambient',.9,.9)],[8.3,X => { X.snd('void_mote/ambient'); X.emit('end_rod', X.mp, {n:12, r:.1, sp:1, v:[0,.6,0], size:.11, life:.6, col:'#d8ccff'}); }],[10.6,X => X.snd('void_mote/ambient',.7,1.2)],[11.7,X => { X.snd('the_first/answer',.6,1.3); X.H.jolt(.6); X.flash(X.c,'#cdb8ff',1.6,.7); X.emit('end_rod', X.c, {n:30, r:.5, sp:1.4, v:[0,.4,0], size:.14, life:1.1, col:'#d8c0ff'}); }],[14,X => X.snd('hollow/step')],[16,X => X.snd('hollow/step')],[18.1,X => X.snd('the_first/arrive')],[21,X => { X.snd('the_first/answer'); X.shake(.8); X.flash(V3(3.6,2.4,.4),'#a4d4ff',2,.8); X.emit('reverse_portal', V3(3.4,2,-.5), {n:56, r:.7, sp:3.6, v:[0,.8,0], drag:1.6, size:.28, life:1.2, col:'#c8fff6'}); }],[25.4,X => X.snd('the_first/ambient',.9)]]});

// ---------- End Brewer: tools for its two trailers (only these two use them) ----------
const BK = (() => {
  const ang = a => Math.atan2(Math.sin(a), Math.cos(a)), {bx} = window.TR;
  // the liquid's colours, as the mod tints it: the potion it brews, the culture it grows
  const LQ = {empty:'#5f93d6', bud:'#9a6bd0', drift:'#5fdcec', fall:'#f0b98a', fire:'#ff9a1e', leap:'#dfe85a', regen:'#e25cb4', gel:'#e89bf0', shelf:'#6fe6d8', berry:'#6fa8f0'};
  // path(K, t): K = [[t, x, z, via], ...]; eases from stop to stop, runs smoothly through the keys marked via
  const path = (K, t) => { const n = K.length, P = K.map(k => [k[0], k[1], 0, k[2]]); if (t <= K[0][0]) return V3(K[0][1],0,K[0][2]); if (t >= K[n-1][0]) return V3(K[n-1][1],0,K[n-1][2]);
    let i = 0, j; for (let k=0;k<n;k++) if (!K[k][3] && K[k][0] <= t) i = k; j = i+1; while (j < n-1 && K[j][3]) j++; const a = K[i][0], b = K[j][0]; return line(P.slice(i, j+1), a + ss((t-a)/(b-a))*(b-a)); };
  // roam(A, K, t, {idle, face, run}): a creature on such a path. Its steps are counted by the ground it covers, so feet never slide; it turns into its way, and stands idle (a seq2 list) facing `face`
  const roam = (A, K, t, o={}) => { const p = path(K, t), v = path(K, t+.05).sub(path(K, t-.05)).divideScalar(.1), sp = Math.hypot(v.x, v.z), dt = t - (A.rt ?? -1), f = o.face && (o.face.isVector3 ? yaw(p, o.face) : o.face), w = cl(sp/.45);
    const want = sp > .12 ? Math.atan2(v.x, v.z) : f ?? A.hy ?? 0; if (dt < 0 || dt > .4 || !A.rp || A.rp.distanceTo(p) > .8){ A.dist = 0; A.hy = f ?? want; } else { A.dist += A.rp.distanceTo(p); A.hy += ang(want - A.hy)*(1 - Math.exp(-dt*(sp > 1.6 ? 13 : 8))); }
    A.rp = p.clone(); A.rt = t; A.g.position.copy(p); if (o.y) A.g.position.y = o.y; A.g.rotation.y = A.hy; const S = o.idle || [[0,'idle']];
    if (w <= 0) A.seq2(S, t, .3); else { let i = 0; while (i+1 < S.length && S[i+1][0] <= t) i++; const c = S[i], run = o.run && t > o.run[0] && t < o.run[1]; A.cur = 'walk'; A.pose(run ? 'flee' : 'walk', A.dist/(run ? 2.08 : .6), c[1], Math.max(0, t - c[0])*(c[2] || 1) + (c[3] || 0), w); } return p; };
  // go(P, K, t, face): the same for a player
  const go = (P, K, t, f) => { const p = path(K, t), v = path(K, t+.08).sub(path(K, t-.08)).divideScalar(.16), sp = Math.hypot(v.x, v.z), dt = t - (P.rt ?? -1), want = sp > .3 ? Math.atan2(v.x, v.z) : f ? yaw(p, f) : P.hy ?? 0;
    if (dt < 0 || dt > .4 || !P.rp || P.rp.distanceTo(p) > .9) P.hy = want; else P.hy += ang(want - P.hy)*(1 - Math.exp(-dt*9)); P.rp = p.clone(); P.rt = t; P.at(p.x, p.y, p.z, P.hy); P.walk(t, cl(sp/3)); return p; };
  // the crouch, as the game poses it; k 0..1
  const crouch = (P, k) => { const b = P.parts; P.b0 = P.b0 || Object.fromEntries(Object.keys(b).map(n => [n, b[n].position.clone()])); for (const n in b) b[n].position.copy(P.b0[n]); b.body.rotation.x = .5*k; if (!k) return;
    for (const n of ['head','hat','body']) if (b[n]) b[n].position.y -= (n === 'body' ? 3.2 : 4.2)/16*k; for (const n of ['right_arm','left_arm']){ b[n].position.y -= 3.2/16*k; b[n].rotation.x += .3*k; } for (const n of ['right_leg','left_leg']){ b[n].position.z -= 4/16*k; b[n].position.y -= .2/16*k; } };
  const reach = (P, x, k, z=0) => { if (k <= 0) return; const r = P.parts.right_arm.rotation; r.x = lerp(r.x, -x, k); r.z = lerp(r.z, -z, k); };
  const hand = P => { P.g.updateMatrixWorld(true); return P.parts.right_arm.localToWorld(V3(0,-.66,.16)); };
  // offer(P, it, to, t, t0, o): the item is held out, then goes over to `to` (or, with back, comes from there into the hand) and lands at t0
  const offer = (P, it, to, t, t0, o={}) => { const d = o.d || .42, h0 = o.hold ?? 1, a = seg(t, t0-d-h0, t0-d-h0+.3)*(1 - seg(t, t0+.05+(o.keep || 0), t0+.4+(o.keep || 0))); reach(P, o.arm || 1.3, a); const h = hand(P);
    if (o.back){ it.visible = t > t0-d && t < t0 + (o.keep || .6); it.position.copy(arc(to, h, seg(t, t0-d, t0), o.h ?? .35)); } else { it.visible = t > t0-d-h0+.08 && t < t0; it.position.copy(arc(h, to, seg(t, t0-d, t0), o.h ?? .4)); it.scale.setScalar(1 - .45*seg(t, t0-d*.4, t0)); } it.rotation.y = P.g.rotation.y + (t > t0-d && t < t0 ? (t - t0 + d)*9 : Math.sin(t*1.7)*.25); };
  // its liquid, tinted and lit from inside: dye(A, colour, glow)
  const Q = new TH.Color(), dye = (A, c, k=.35, c2, u=0) => { if (!A.ready) return; if (!A.lq){ A.lq = []; const L = A.bone('liquid'); let m = null; if (L) L.traverse(q => { if (!q.isMesh || q.material.userData.lq) return; if (!m){ m = q.material.clone(); m.userData.lq = 1; m.emissive = new TH.Color(); m.emissiveMap = m.map; } q.material = m; q.renderOrder = .5; q.castShadow = false; }); if (m) A.lq.push(m);
      // the bubbles and the breath turning in it are the same colour, paler, drawn over it so they show
      if (m){ A.lb = m.clone(); A.lb.userData = {lq:1, t0:true}; for (const n of ['bubble_1','bubble_2','bubble_3','bubble_4','swirl_1','swirl_2','swirl_3']) if (A.bone(n)) A.bone(n).traverse(q => { if (q.isMesh){ q.material = A.lb; q.renderOrder = .6; } }); }
      // glass writes no depth, so the lens would blur it as the far wall behind it: an unseen copy of each pane, drawn last, tells it where the glass is
      const no = new TH.MeshBasicMaterial({colorWrite:false, transparent:true, side:TH.DoubleSide}), P = []; A.g.traverse(q => { if (q.isMesh && q.material.transparent) P.push(q); }); const thin = new Map(); for (const q of P) if (!q.material.userData.lq){ if (!thin.has(q.material)){ const c = q.material.clone(); c.opacity = .74; thin.set(q.material, c); A.mats.push(c); } q.material = thin.get(q.material); } for (const q of P){ const d = new TH.Mesh(q.geometry, no); d.position.copy(q.position); d.renderOrder = 6; d.castShadow = false; q.parent.add(d); } }
    Q.set(c); if (c2 && u > 0) Q.lerp(HX.set(c2), cl(u)); for (const m of A.lq){ m.color.copy(Q); m.emissive.copy(Q).multiplyScalar(k); } if (A.lb){ A.lb.color.copy(Q).lerp(WH, .6); A.lb.emissive.copy(A.lb.color).multiplyScalar(k*.8+.1); } A.lc = '#' + Q.getHexString(); }; const HX = new TH.Color(), WH = new TH.Color('#ffffff');
  // clips that move the head themselves: it doesn't glance about in these. And between them it blinks
  const MOOD = /doze|wake|perk|look_up|cower|greet|play|shrunk|swell|catch|demonstrate/;
  const life = (A, t, s=0) => { if (!A.ready) return; if (MOOD.test(A.cur)){ A.still = true; if (!/greet|demonstrate/.test(A.cur)) return; } const p = 2.3 + hn(s, 4, 8)*1.3, u = (t + s*.77) % p, k = u < .22 ? Math.sin(u/.22*Math.PI) : u > .3 && u < .48 && hn(t/p|0, s, 3) > .6 ? Math.sin((u-.3)/.18*Math.PI) : 0; if (k > 0) for (const q of ['right','left']){ const e = A.bone('eye_'+q), l = A.bone('lid_'+q); if (e.scale.y < .7) continue; e.scale.y *= 1 - .88*k; if (l) l.position.y -= 2*k; } };
  const top = (A, y=1.36) => A.g.position.clone().add(V3(0, y*A.g.scale.y, 0));
  // turn its head to look at p; k how far
  const gaze = (A, p, k=1) => { if (MOOD.test(A.cur)) return; A.still = k > 0; const h = A.bone('head'); if (!h || !(k > 0)) return; const e = top(A, 1.1), y = cl(ang(Math.atan2(p.x-e.x, p.z-e.z) - A.g.rotation.y), -1, 1), q = cl(Math.atan2(p.y-e.y, Math.hypot(p.x-e.x, p.z-e.z)), -.55, .55); h.rotation.y = lerp(h.rotation.y, y, k); h.rotation.x = lerp(h.rotation.x, q, k); };
  // how many clumps still hang under it
  const clumps = (A, n) => { if (A.ready) for (let i=1;i<4;i++) A.bone('clump_'+i).visible = i > 3-n; };
  // brewing: potion-coloured fizz, bubbles and a thread of steam from its neck
  const fizz = (X, A, key, r=1) => { const at = top(A, 1.02), s = A.g.scale.y; X.pour(key+'f', 7*r, n => X.emit('effect', at, {n, r:.4*s, shell:true, v:[0,.75,0], sp:.3, size:.17*s, life:1, col:A.lc, add:false})); X.pour(key+'b', 6*r, n => X.emit('bubble_pop', at, {n, r:.36*s, shell:true, v:[0,.5,0], sp:.3, size:.13*s, life:.5, add:false})); X.pour(key+'s', 5*r, n => X.emit('cloud', top(A, 1.3), {n, r:.08, v:[.1,.85,0], sp:.12, size:.2*s, life:1.3, grow:1.2, op:.3, add:false})); };
  const splash = (X, at, col, n=14, k=1) => { X.emit('effect', at, {n, r:.14*k, v:[0,1.3*k,0], sp:1.3*k, size:.2*k, life:.7, g:3, col, add:false}); X.emit('bubble_pop', at, {n:n/2|0, r:.16*k, v:[0,.8*k,0], sp:.7*k, size:.14*k, life:.45, add:false}); };
  const steam = (X, at, n=16, k=1, o={}) => X.emit('cloud', at, {n, r:.3*k, v:[0,.7*k,0], sp:1.3*k, size:.42*k, life:1.2, grow:1.3, drag:1.8, op:.55, add:false, ...o});
  // a lead, sagging between two hands
  const lead = X => { const g = new TH.Group(), b = [...Array(12)].map(() => { const m = bx(g, 0, 0, 0, .045, .045, 1, '#8a6a45'); m.castShadow = true; return m; }); X.s.add(g); g.visible = false; g.set = (a, z) => { const q = i => { const u = i/12, p = a.clone().lerp(z, u); p.y = Math.max(.05, p.y - Math.sin(u*Math.PI)*cl(1.5 - a.distanceTo(z)*.3, .12, .7)); return p; }; b.forEach((m, i) => { const p = q(i), r = q(i+1); m.position.copy(p).lerp(r, .5); m.scale.z = p.distanceTo(r)*1.04; m.lookAt(r); }); }; return g; };
  // something kept inside a sac: drawn between the liquid and the glass, so it can be seen
  const inside = it => it.traverse(m => { if (m.isMesh){ const f = q => { const c = q.clone(); c.transparent = true; if (c.color) c.color.multiplyScalar(2.6); return c; }; m.material = Array.isArray(m.material) ? m.material.map(f) : f(m.material); m.renderOrder = .7; m.castShadow = false; } });
  const hop = (A, t, t0, h=.3, d=.42) => { const u = (t - t0)/d; if (u > 0 && u < 1) A.g.position.y += Math.sin(u*Math.PI)*h; };
  return {ang, LQ, life, path, roam, go, crouch, reach, hand, offer, dye, top, gaze, clumps, fizz, splash, steam, lead, hop, inside};
})();
// a brewing room gone to ruin at the edge of the Wastes: purpur floor, a broken back wall, a cage with its bars torn
const brewroom = X => { SET.isle(X, 19, {hill:2.4, flat:9.5, deep:9, top:n => n < .14 ? 'worn_end_stone' : n > .97 ? 'pebbled_loam' : 'end_stone'}); SET.far(X, [[-36,4,-40,9],[34,-6,-46,10],[4,12,-72,13]]);
  for (let x=-4;x<=4;x++) for (let z=-7;z<=-1;z++){ const e = Math.max(Math.abs(x)-2, z+3), r = hn(x,z,6); if (r < e*.28) continue; X.put(x, 0, z, r > .8 ? 'crumbled_purpur' : r > .55 ? 'cracked_end_stone_bricks' : 'end_stone_bricks'); }
  [4,3,3,1,1,2,4,5,3].forEach((h, i) => { const x = i-4; for (let y=1;y<=h;y++) X.put(x, y, -8, y === 1 ? 'crumbled_purpur' : hn(x,y,3) > .7 ? 'cracked_end_stone_bricks' : 'end_stone_bricks'); }); X.put(2, 3, -8, null);
  for (const [x,z,h] of [[-5,-8,5],[5,-8,6],[-5,-4,2],[5,-3,1]]) for (let y=1;y<=h;y++) X.put(x, y, z, 'crumbled_purpur_pillar'); for (const [z,h] of [[-7,3],[-6,2],[-5,1]]) for (let y=1;y<=h;y++) X.put(-5, y, z, y === 1 ? 'crumbled_purpur' : 'end_stone_bricks');
  for (const [x,z] of [[5,-1],[-6,-2]]) X.put(x, 1, z, 'crumbled_purpur_slab'); for (const [x,z,h] of [[8,4,3],[9,3,2],[9,5,1],[-9,3,2],[-9,-4,4],[-10,-3,2]]) SET.spike(X, x, X.floor(x,z)+1, z, h, hn(x,z,2) > .5 ? 'worn_end_stone' : 'end_stone', true);
  SET.strew(X, [['chorus_litter',10],['grove_sprout',7]], 13, {seed:40, clear:(x,z) => Math.hypot(x, z+1) < 6.4}); SET.chorus(X, 7, -6, 1.1); SET.chorus(X, -8, 6, .9);
  X.put(4, 1, -7, 'mote_light'); X.rm = X.lamp(V3(3.4,2.3,-6), '#ffb27a', .34, 10); };

// ---------- End Brewer trailer: found wild, tamed, carried, fed, drunk from, broken, budded: a dead brewing room comes back to life ----------
trailer('end-brewer', {...WASTE, title:'End Brewer', dur:62.5, still:60.2, fog:[20,64], fill:.42, key:.25, amb:.34, keyAt:[9,14,7], rim:.62, shadow:15, slow:[[33.2,33.9,.4],[45.2,45.45,.35]],
  set(X){
    brewroom(X); X.B = X.mob('end-brewer'); X.R = [0,1,2,3].map(() => X.mob('end-brewer')); X.P = X.player(); X.sw = X.P.hold('sword', .05); X.rope = BK.lead(X);
    X.cg = new TH.Group(); window.TR.blk(X.cg, 'brewer_cage', 0, .5, 0); X.s.add(X.cg); X.cg.traverse(m => { if (m.isMesh) m.castShadow = true; });
    X.it = {}; for (const [n, i, s] of [['fruit','chorus',.026],['shelf','nw-shelf-crystal',.026],['cl','ct-clump',.024],['cl2','ct-clump',.024],['cl3','ct-clump',.024],['cl4','ct-clump',.024],['bt','glass-bottle',.028],['pot','ct-potion',.032],['res','ct-residue',.028],['res2','ct-residue',.026],['res3','ct-residue',.026],['gel','breath-gel',.028]]) X.it[n] = item(X, i, s);
    X.glow = X.lamp(V3(), BK.LQ.drift, .2, 6);
  },
  upd(t, X){
    const {B, P, R, it} = X, H = V3(.2,0,-1.7), L = BK.LQ, p2 = V3(2,0,-.1); let v;
    // ---- the Brewer: hides, runs, is calmed, led home, caged, set down, then lives at H ----
    const K = [[0,-.9,-3.2],[3.75,-.9,-3.2],[4.8,1.6,-.9,1],[5.7,4,1,1],[6.8,6,3],[8.1,6,3],[9.1,5.5,2.6],[11.2,5.5,2.6]];
    const away = t < 11.2 ? K : t < 14.7 ? [[11.2,4.4,2.2],[14.7,.9,-1]] : [[14.7,.9,-1]], who = P.g.position.clone().add(V3(0,1.4,0));
    const idle = [[0,'doze'],[1.35,'wake'],[2.5,'idle_look',1.4,1],[3.2,'perk'],[3.75,'idle'],[6.8,'cower'],[8.1,'idle_look',1.3,1.2],[9.1,'feed',1],[9.8,'demonstrate'],[10.6,'greet'],[11.7,'idle'],[14.7,'idle_shake',1.4,2.2],[16.3,'idle_settle',.9,2.6],
      [18,'idle_stir',1.2,1.2],[19.75,'feed'],[21.1,'brewing',1.25],[26.4,'ready',1.5],[28.75,'take_clump'],[29.75,'ready'],[31.2,'idle_look',1.2,1],[31.55,'look_up',.9],[34.6,'idle_look',1.1,3.2],[36.2,'perk'],[36.8,'play'],[38.6,'ready',1.2],[40.55,'hurt'],[41,'idle_shake',1.6,2.3],[42.3,'idle_look',1.2,1],[43.36,'perk'],[43.85,'cower'],[47.15,'idle_look',1.4,1],
      [48.35,'feed'],[49.75,'brewing',2.1],[51.9,'hurt'],[52.35,'idle_look',1.2,3],[53.55,'greet'],[54.75,'brewing'],[57.55,'feed'],[58.9,'demonstrate'],[60.6,'greet'],[61.7,'demonstrate']];
    if (t < 18) BK.roam(B, away, t, {idle, face:t > 6.8 && t < 14.7 || t > 2.6 && t < 3.75 ? P.g.position : t < 2.6 ? .1 : t > 14.7 ? .5 : undefined, run:[3.7,7]}); else { const hide = seg(t,43.3,44)*(1-seg(t,46.2,46.7)); B.at(H.clone().add(V3(-1.6*hide,0,-1.2*hide)), t > 42.4 && t < 46.7 ? 1 : yaw(H, p2)*.75); B.seq2(idle, t, .22); }
    // ---- the player ----
    const PK = t < 11.2 ? [[0,3.8,9],[3.3,1.2,1.2],[3.9,1.2,1.2],[5.5,2.2,1.9,1],[6.8,3.9,4],[11.2,3.9,4]] : t < 14.7 ? [[11.2,2.6,1.7],[14.7,-.9,-1.6]] : t < 18 ? [[14.7,2.2,.6],[18,2.2,.6]] : t < 31 ? [[18,p2.x,p2.z],[31,p2.x,p2.z]] : t < 34.6 ? [[31,p2.x,p2.z],[31.8,1.6,1.5]] : t < 42.4 ? [[34.6,1.8,-.1],[42.4,1.8,-.1]] : t < 46.6 ? [[42.4,4.8,4.4],[43.1,3.7,3],[44.3,3.7,3],[45.2,3,2.3],[46.6,3,2.3]] : [[46.6,p2.x,p2.z],[50.4,p2.x,p2.z],[51.4,2.7,.5],[61,2.7,.5]];
    BK.go(P, PK, t, t < 14.7 ? B.g.position : t < 18 ? V3(.9,0,-1) : t > 42.4 && t < 46.6 ? R[2].g.position : H); let cr = seg(t,7,7.4)*(1-seg(t,10.2,10.6)) + seg(t,39.3,39.6)*(1-seg(t,41.2,41.6)); BK.crouch(P, cr);
    // ---- calmed: a Chorus Fruit held low, then a lead ----
    if (t < 11.2) BK.offer(P, it.fruit, BK.top(B, 1.25), t, 9.45, {hold:1.9, arm:1.15, h:.3});
    const led = t > 11.2 && t < 14.7; X.rope.visible = led; if (led){ BK.reach(P, .5, 1); X.rope.set(BK.hand(P), BK.top(B, .82)); }
    // ---- caged: it is drawn into the cage in the hand, and the cage set down on the floor with it inside ----
    const cg = X.cg, C = V3(.7,0,-1.1); cg.visible = t > 14.7 && !(t > 42.4 && t < 44.7); // (out of the way of the shot from behind it)
    if (t > 14.7 && t < 18){ BK.reach(P, 1.2, seg(t,14.8,15.1)*(1-seg(t,16.5,16.9))); const h = BK.hand(P).add(V3(0,-.05,0)), u = seg(t,15.35,15.75), d = seg(t,16.05,16.45), s = lerp(.42,1,d), y0 = arc(h, C, d, .45); cg.position.copy(y0); cg.position.y -= .21*(1-d); cg.scale.setScalar(s); cg.rotation.y = lerp(P.g.rotation.y, .5, d);
      const inn = cg.position.clone().add(V3(0,.125*s,0)); B.g.position.lerp(inn, u); B.g.position.y += Math.sin(u*Math.PI)*.3; B.g.scale.setScalar(.86*lerp(1/.86, .42, Math.sqrt(u))*(d > 0 ? s/.42 : 1)); B.g.rotation.y += u*(1-d)*4; B.g.position.add(V3(.15*d,0,-.08*d)); } else { cg.position.set(-2.7,.06,-3.7); cg.scale.setScalar(1); cg.rotation.y = .35; B.g.scale.setScalar(1); }
    if (t > 16.6 && t < 18) BK.gaze(B, who, seg(t,16.6,16.9));
    // ---- fed, brewing, ready ----
    if (t > 18 && t < 21) BK.offer(P, it.shelf, BK.top(B, 1.3), t, 20.1, {hold:1.35});
    const ready = t > 26.4 && t < 40.6; v = !ready ? 0 : t < 29 ? 3 : t < 35 ? 2 : 1; BK.clumps(B, v);
    if (t > 28 && t < 31.6){ BK.offer(P, it.cl, BK.top(B, .3), t, 29.35, {back:1, hold:.5, keep:.75, h:.25}); const e = seg(t,30.05,30.4)*(1-seg(t,31,31.3)); BK.reach(P, 1.9, e, .35); it.cl.position.copy(BK.hand(P)); if (t < 29.35) it.cl.position.lerpVectors(BK.top(B, .3), BK.hand(P), seg(t,28.93,29.35)); it.cl.visible = t > 28.93 && t < 30.95; it.cl.scale.setScalar(1 - .6*seg(t,30.3,30.95)); }
    // ---- a Drifting clump: light as a mote, the player leaps the camera ----
    if (t > 31.7 && t < 34.6){ const u = cl((t-31.8)/2.5), a = seg(t,31.65,31.8); P.g.position.set(lerp(1.6,.2,u), Math.sin(Math.PI*u)*2.7, lerp(1.5,8.6,u)); P.g.rotation.y = yaw(V3(1.6,0,1.5), V3(.2,0,8.6)); P.parts.right_arm.rotation.set(-.5-1.5*Math.sin(u*3.1),0,-.5*a); P.parts.left_arm.rotation.set(-.3-1.3*Math.sin(u*3.1),0,.6*a); P.parts.right_leg.rotation.x = .75*Math.sin(u*3.1); P.parts.left_leg.rotation.x = -.7*Math.sin(u*3.1); X.pour('dr', 26, n => X.emit('effect', P.g.position.clone().add(V3(0,.8,0)), {n, r:.45, v:[0,-.2,0], sp:.25, size:.2, life:1.1, col:L.drift, add:false})); }
    // ---- bottled: a clump pressed into a glass bottle ----
    if (t > 34.6 && t < 38.6){ BK.reach(P, 1.45, 1); P.parts.left_arm.rotation.set(-1.45*seg(t,34.7,35),.35,0); const h = BK.hand(P), g = P.parts.left_arm.localToWorld(V3(0,-.66,.16)), u = seg(t,35.6,36.2); it.cl2.visible = t < 36.2; it.cl2.position.copy(arc(h, g, u, .4)); it.cl2.rotation.y = t*2; it.cl2.scale.setScalar(1-.5*u); it.bt.visible = t < 36.2; it.bt.position.copy(g); it.bt.rotation.y = P.g.rotation.y; it.pot.visible = t >= 36.2; it.pot.position.copy(g).add(V3(0,.12*seg(t,36.2,36.8),0)); it.pot.rotation.y = P.g.rotation.y + (t-36.2)*1.4; it.pot.scale.setScalar(1 + .35*Math.exp(-(t-36.2)*5)); } else it.cl2.visible = it.bt.visible = it.pot.visible = false;
    // ---- emptied: crouch, empty hand, and what it held is on the floor ----
    if (t > 38.6 && t < 42.4) BK.reach(P, .95, seg(t,39.8,40.1)*(1-seg(t,40.7,41))); v = t > 40.6 && t < 42.4; it.cl3.visible = v; if (v){ const u = cl((t-40.6)/.5); it.cl3.position.copy(BK.top(B, .5).lerp(V3(1,.22,-.9), u)).y += Math.sin(u*Math.PI)*.5 + Math.abs(Math.sin(cl((t-41.1)/.35)*Math.PI))*.14; it.cl3.rotation.y = t*1.5; }
    // ---- broken: a wild one, two blows, and it leaves its Residue; the others see it ----
    const V = R[2], hit = t > 42.4 && t < 46.6; X.sw.visible = t > 42.4 && t < 46.6; if (hit){ BK.roam(V, [[42.4,2.6,1.9],[43.7,2.6,1.9],[44.9,1.7,.9],[46.6,1.7,.9]], t, {idle:[[42.4,'idle_stir',1,1],[43.36,'hurt'],[43.8,'idle'],[45.2,'death',1.5]], face:t < 44.9 ? 2.6 : P.g.position, run:[43.6,45]}); P.swing(t, 43.2); P.swing(t, 45.05); V.hurt(t > 43.36 && t < 43.8 || t > 45.2 && t < 45.6 ? 1 : 0); BK.dye(V, L.empty, .1); BK.clumps(V, 0); } V.g.scale.setScalar(hit && t > 46.1 ? .001 : 1);
    for (const [i, k] of [['res2',0],['res3',1]]){ const u = cl((t-45.7-k*.06)/.5); it[i].visible = t > 45.7 && t < 46.6; it[i].position.set(1.6+(k ? .7 : -.2)*u, .2+Math.sin(u*Math.PI)*.8, .9+(k ? .1 : .8)*u); it[i].rotation.y = t*4; }
    // ---- budded: fed its own leavings it brews itself, violet, and a small one tears loose ----
    if (t > 46.6 && t < 50) BK.offer(P, it.res, BK.top(B, 1.3), t, 48.7, {hold:1.4}); const bud = seg(t,49.6,51.9)*(t < 51.9 ? 1 : 0); if (bud) { const q = Math.sin(t*(18+bud*14))*.05*bud; B.g.scale.set(1+.22*bud+q, 1+.06*bud-q, 1+.22*bud+q); } else if (t > 51.9 && t < 53){ const q = Math.exp(-(t-51.9)*5)*Math.cos((t-51.9)*22); B.g.scale.set(1-.16*q, 1+.2*q, 1-.16*q); }
    const Y = R[3], bk = [[51.9,-.3,-1.1],[52.4,-1,-.1],[53.2,-1,-.1],[54.5,.7,.5],[58,.7,.5],[59.1,1.95,-.8]]; Y.g.visible = t > 51.9; BK.roam(Y, bk, t, {idle:[[51.9,'hurt'],[52.4,'wake',1.1],[53.2,'perk'],[53.7,'greet'],[54.9,'idle_look',1.4,1],[56,'play'],[59.3,'greet'],[60.5,'demonstrate',1.2]], face:t < 53.2 ? .8 : t < 55 ? H : t < 58 ? -.3 : P.g.position}); const gr = .5+.5*seg(t,55,55.9); Y.g.scale.setScalar(gr); if (t < 52.4) Y.g.position.y = Math.sin(cl((t-51.9)/.5)*Math.PI)*.75; if (t > 55 && t < 55.9) Y.g.scale.multiplyScalar(1+.07*Math.sin(t*30)*(1-seg(t,55.6,55.9)));
    // ---- the room wakes: each one brews a colour of its own ----
    const spots = [[-2.7,-3.7,.35],[2.7,-3.9,-.5],[-.9,-4.6,.1]], cols = [L.fire, L.regen, L.leap]; [R[0], R[1], hit ? null : R[2]].forEach((A, i) => { if (!A) return; const on = t > [18,18,55][i]; A.g.visible = on && (i || cg.visible); A.at(V3(spots[i][0], i ? 0 : .19, spots[i][1]), spots[i][2]); const st = i*1.7+18; A.seq2(t < 42.4 || t > 46.6 ? (i === 1 ? [[0,'doze'],[22.9,'wake'],[24.1,'idle_look',1.2,1],[28.2,'play'],[30.3,'brewing',1.1],[55,'brewing',1.1],[58.6,'play'],[60.6,'brewing',1.1]] : [[0,'brewing',1.1,i*.7],[st+6,'ready',1.1],[st+9,'feed'],[st+10.4,'brewing',1.1],[54.9,'brewing',1.15,i*.6],[59.4,i ? 'greet' : 'brewing'],[60.6,'brewing',1.1]]) : [[0,'idle_look',1.3,1+i],[43.36,'perk'],[43.9,'cower']], t); BK.dye(A, cols[i], (t > 55 ? 1.25 : .8) + .15*Math.sin(t*5+i)); BK.clumps(A, 3); if (on && (t > 55 || t < 27)) BK.fizz(X, A, 'r'+i, .5); });
    X.R[2].g.visible = hit || t > 55; if (t < 6.5){ R[0].g.visible = true; BK.roam(R[0], [[0,3.4,-5],[.4,3.4,-5],[2.6,1.5,-5.3],[3.5,1.5,-5.3],[6.4,9,-7.5]], t, {idle:[[0,'idle_stir',1.2,1],[2.6,'idle_look',1.3,1],[3.3,'perk']], face:.4, run:[3.4,7]}); BK.dye(R[0], L.empty, .1); BK.clumps(R[0], 0); BK.life(R[0], t, 1); } BK.dye(Y, L.empty, .15, L.fall, seg(t,56.4,57)); BK.clumps(Y, 0);
    // ---- the last scene: Breath Gel, and the first of the swelling ----
    if (t > 56) BK.offer(P, it.gel, BK.top(B, 1.3), t, 57.85, {hold:1.1}); if (t > 57.9){ const s = 1 + .1125*(1 - Math.exp(-(t-57.9)*4)*Math.cos((t-57.9)*13)); B.g.scale.setScalar(s); }
    // its liquid
    const [c0, c1, u, k] = t < 20.2 ? [L.empty, L.empty, 0, .1] : t < 40.6 ? [L.empty, L.drift, seg(t,20.2,21.4), .1+.8*seg(t,20.2,21.4)+(t < 26.4 ? .25*Math.sin(t*7)*seg(t,21,22) : 0)] : t < 48.8 ? [L.drift, L.empty, seg(t,40.6,40.9), .12] : t < 51.9 ? [L.empty, L.bud, seg(t,48.8,49.8), .2+1.1*seg(t,48.8,51.8)] : t < 55 ? [L.bud, L.empty, seg(t,51.9,52.4), .12] : [L.drift, L.gel, seg(t,57.9,58.6), 1.05]; BK.dye(B, c0, k, c1, u);
    [B, ...R].forEach((A, i) => BK.life(A, t, i)); const brewing = t > 21 && t < 26.4 || t > 49.7 && t < 51.9 || t > 55; if (brewing) BK.fizz(X, B, 'b', t > 49 && t < 52 ? 2 : 1.2); if (t < 3.6 || t > 18 && t < 19.5) X.pour('idl', 1.6, n => X.emit('bubble_pop', BK.top(B, 1), {n, r:.1, v:[0,.4,0], sp:.1, size:.1, life:.5, add:false}));
    if (t > 26.4 && t < 31) X.pour('rdy', 7, n => X.emit('glow', BK.top(B, .3), {n, r:.5, shell:true, v:[0,.1,0], sp:.1, size:.13, life:.7, col:'#c8fbff'}));
    X.glow.color.set(B.lc || L.empty); X.glow.position.copy(BK.top(B, .5)).add(V3(.3,0,.5)); X.glow.intensity = t > 20.4 && t < 40.6 || t > 49 && t < 52 || t > 55 ? .34 : .04; if (t > 16.4 && t < 18){ X.glow.color.set('#ffd9b0'); X.glow.position.set(1.5,.75,.2); X.glow.intensity = .45; } X.rm.intensity = t > 55 ? .5 : .3; const dusk = 1 - .5*seg(t,56,58.5); X.key.intensity = .25*1.42*dusk;
    if (t < 7 || t > 34.6 && t < 42 || t > 48) P.look(BK.top(B, 1)); else if (t < 31) P.look(BK.top(B, .8)); if (hit) P.look(BK.top(V, .6));
    if (t > 7 && t < 9.2) BK.gaze(B, it.fruit.position, seg(t,7.3,7.7)); else if (t > 18 && t < 19.7) BK.gaze(B, it.shelf.position, seg(t,18.4,18.7));  else if (t > 35 && t < 38.4) BK.gaze(B, it.pot.visible ? it.pot.position : it.cl2.position, seg(t,35.2,35.6)); else if (hit) BK.gaze(B, BK.top(V, .8), 1); else if (t > 46.9 && t < 48.3) BK.gaze(B, it.res.position, seg(t,47.2,47.5)); else if (t > 52.4 && t < 54.9) BK.gaze(B, BK.top(Y), seg(t,52.4,52.7)); else if (!(t > 16.6 && t < 18)) B.still = false;
    X.b = BK.top(B, .72); X.p = P.g.position.clone().add(V3(0,1.2,0)); X.v = BK.top(V, .6); X.y = BK.top(Y, .7); X.hd = BK.top(B, 1.12 - .42*seg(t,6.4,6.8)*(1-seg(t,8,8.4)));
  },
  shots:[
    [0, {on:X => X.b.clone().add(V3(.3,.1,0)), a:[-12,2,2.7], b:[4,5,2.4], fov:46, follow:5, hand:1.6}],
    [3.55, {on:X => X.b.clone().add(V3(0,-.1,0)), a:[0,0,4], at:(X, t, u) => X.b.clone().add(V3(lerp(2.3,.5,u),-.25,lerp(1.2,2.7,u))), fov:54, follow:12, hand:3}],
    [6.7, {on:X => X.hd.clone().lerp(X.it.fruit.visible ? X.it.fruit.position : X.p, .3), a:[-8,2,2.7], b:[4,0,2.1], fov:42, follow:4}],
    [9.7, {on:X => X.b.clone().lerp(X.p, .3), a:[40,12,3.4], b:[24,7,3], fov:46}],
    [11.2, {on:X => X.b.clone().lerp(X.p, .4).add(V3(0,-.1,0)), a:[50,4,4.2], b:[20,8,3.8], fov:44, follow:7, hand:1.6}],
    [14.7, {on:X => V3(1.4,.85,-.3), a:[-34,10,3.9], b:[-22,6,3.3], fov:44}],
    [16.55, {on:X => X.hd.clone().add(V3(0,-.2,0)), a:[16,-9,2], b:[8,-12,1.5], fov:40}],
    [18, {on:X => X.hd.clone().lerp(X.p, .28), a:[-44,8,3.4], b:[-34,5,2.8], fov:44}],
    [20.15, {on:X => X.b.clone().add(V3(0,-.1,0)), a:[30,2,1.9], b:[8,-3,1.5], fov:44}],
    [22.4, {on:X => X.b.clone().add(V3(0,.1,0)), a:[-52,5,2.4], b:[-14,16,3.2], fov:46}],
    [26.3, {on:X => V3(.2,.42,-1.7), a:[0,0,4], at:(X, t, u) => V3(lerp(1.1,.75,u),.36,lerp(-.35,-.45,u)), fov:54, fov2:50}],
    [28.4, {on:X => X.b.clone().lerp(X.p, .4), a:[-40,5,3], b:[-26,3,2.8], fov:44}],
    [31.45, {on:X => X.hd.clone().add(V3(.2,-.1,0)), a:[14,24,2.7], b:[6,30,2.2], fov:46, focus:X => X.hd}],
    [32.5, {on:X => X.p.clone().lerp(V3(.4,1,0), .12), a:[0,0,4], at:(X, t, u) => V3(lerp(-1.8,-2.2,u),lerp(.6,.45,u),lerp(7,7.8,u)), fov:58, follow:16, focus:X => X.p, hand:1.5}],
    [34.6, {on:X => X.p.clone().add(V3(-.35,.02,-.3)), a:[-128,4,2.3], b:[-108,9,2], fov:42}],
    [38.6, {on:X => X.b.clone().lerp(X.p, .5), a:[-20,16,4.2], b:[-6,8,3.7], fov:46}],
    [42.4, {on:X => X.v.clone().lerp(X.p, .35), a:[0,0,4], at:(X, t, u) => V3(lerp(-2.9,-2.75,u),lerp(1.25,1.15,u),lerp(-3.7,-3.55,u)), focus:X => X.v, fov:42, fov2:38, follow:6, dof:1.3}],
    [44.7, {on:X => X.v.clone().lerp(X.p, .33).add(V3(0,-.15,.1)), a:[-40,6,3.7], b:[-24,4,3.2], fov:48, hand:2}],
    [46.05, {on:X => X.b.clone().add(V3(0,-.05,0)), a:[50,5,2], b:[42,3,1.8], fov:44, follow:12}],
    [47.3, {on:X => X.hd.clone().lerp(X.p, .28), a:[78,17,3.8], b:[70,12,3], fov:44}],
    [49.3, {on:X => X.b.clone().add(V3(-.2,-.1,.1)), a:[-24,1,2.5], b:[-6,3,3], fov:46, hand:2}],
    [52.35, {on:X => X.y.clone().lerp(X.b, .42), a:[58,6,3], b:[44,4,2.7], fov:46, follow:6}],
    [54.9, {on:X => X.y.clone().lerp(X.b, .4), a:[-62,3,3.2], b:[-46,5,3.4], fov:46}],
    [57.1, {on:X => V3(lerp(.5,.1,seg(X.t,57.5,61)),.75,-2.4), a:[-26,4,3.1], b:[-6,8,5], fov:48}]],
  caps:[[.7,'A brewing stand that lives. In dead cities it runs wild.'],[3.7,'It wants nothing to do with you.'],[7.3,'A Chorus Fruit calms it.'],[11.4,'So does a lead.'],[14.9,'A cage carries it home,'],[16.7,'and it will brew through the bars.'],[18.3,'Feed it one ingredient. No base, no fuel.'],[21.4,'Twenty seconds to brew. Ten in a living domain.'],[26.5,'Three sticky clumps of potion.'],[28.6,'An empty hand takes one at a time.'],[30.4,'Eat it, and it works at once.'],[34.8,'Or press it into a bottle. It lasts half again as long.'],[38.8,'Crouch with an empty hand to pour it out.'],[42.6,'Break one, and it leaves its Residue.'],[46.8,'Feed that to another,'],[49.5,'and it brews itself.'],[51.9,'A bud, once a day.'],[54.9,'By tomorrow it is grown.'],[56.5,'Breath Gel makes it swell. That is another story.'],[61.2,'']],
  cues:[[.5,X => X.snd('end_brewer/brew',.4,.7)],[1.4,X => { X.snd('end_brewer/ambient',.9,1.3); X.B.jolt(.5); }],[1.75,X => X.snd('chime_crawler/step',.5,1.5)],[2.3,X => X.snd('chime_crawler/step',.3,1.6)],[3.22,X => { X.B.jolt(1); X.snd('end_brewer/ambient',1,1.5); X.emit('bubble_pop', BK.top(X.B), {n:8, r:.1, sp:.9, v:[0,1,0], size:.13, life:.5, add:false}); }],
    ...[3.95,4.2,4.45,4.7,4.95,5.2,5.45,5.7,5.95,6.2].map((s, i) => [s, X => { X.snd('chime_crawler/step',.55,1.6+(i%3)*.1); X.emit('poof', X.B.g.position.clone(), {n:3, r:.15, v:[0,.4,0], sp:.4, size:.18, life:.5, op:.5, add:false}); }]),[6.9,X => X.snd('end_brewer/ambient',.8,1.8)],
    [9.45,X => { X.snd('end_brewer/drink',1,1.15); BK.splash(X, BK.top(X.B), '#c58cd8', 8, .7); }],[9.8,X => { X.snd('end_brewer/ready',.8,1.2); X.emit('heart', BK.top(X.B, 1.5), {n:4, r:.35, v:[0,.7,0], sp:.3, size:.24, life:1.2, add:false}); }],[12,X => X.snd('chime_crawler/step',.4,1.5)],[13,X => X.snd('chime_crawler/step',.4,1.6)],[13.8,X => X.snd('chime_crawler/step',.4,1.5)],
    [15.35,X => { X.snd('chainbound_crawler/clank',.8,1.3); BK.steam(X, BK.top(X.B, .6), 8, .6); }],[16.45,X => { X.snd('chainbound_crawler/clank',1,.9); X.shake(.35); X.B.jolt(1); X.emit('poof', V3(.7,.1,-1.1), {n:10, r:.5, flat:true, v:[0,.2,0], sp:1.2, size:.24, life:.5, op:.6, add:false}); }],[17.2,X => X.snd('end_brewer/ambient',1,1.2)],
    [20.1,X => { X.snd('end_brewer/drink'); X.B.jolt(.8); BK.splash(X, BK.top(X.B, 1.05), BK.LQ.drift, 12); }],[21,X => X.snd('end_brewer/start')],[22.6,X => X.snd('end_brewer/brew')],[24.6,X => X.snd('end_brewer/brew',1,1.1)],[26.4,X => { X.snd('end_brewer/ready'); X.B.jolt(1); BK.steam(X, BK.top(X.B, 1.2), 10, .6); X.flash(BK.top(X.B, .7).add(V3(.5,0,.7)), BK.LQ.drift, .8, .5); }],
    [28.93,X => { X.snd('end_brewer/give'); X.B.jolt(.6); BK.splash(X, BK.top(X.B, .3), BK.LQ.drift, 6, .6); }],[30.6,X => { X.snd('vaulter/eat',.7,1.3); X.emit('effect', BK.hand(X.P), {n:6, r:.08, v:[0,.2,0], sp:.6, size:.13, life:.5, g:3, col:BK.LQ.drift, add:false}); }],[30.95,X => X.emit('effect', X.P.g.position.clone().add(V3(0,1,0)), {n:26, r:.5, v:[0,.9,0], sp:.6, size:.22, life:1, col:BK.LQ.drift, add:false})],[31.8,X => { X.snd('vaulter/leap',.8,1.2); X.emit('poof', X.P.g.position.clone(), {n:12, r:.3, flat:true, v:[0,.3,0], sp:1.6, size:.26, life:.6, op:.7, add:false}); }],[34.3,X => { X.snd('vaulter/land',.5,1.3); X.shake(.3); X.emit('poof', V3(.2,.1,8.6), {n:10, r:.3, flat:true, v:[0,.2,0], sp:1.2, size:.24, life:.5, op:.6, add:false}); }],
    [36.2,X => { X.snd('end_brewer/start',.8,1.4); const g = X.it.bt.position.clone(); BK.splash(X, g, BK.LQ.drift, 10, .7); X.emit('glow', g, {n:10, r:.25, shell:true, v:[0,.1,0], sp:.5, size:.13, life:.7, col:'#c8fbff'}); X.flash(g.clone().add(V3(0,.2,.3)), BK.LQ.drift, .6, .4); }],
    [40.6,X => { X.snd('void_drifter/splash',.8,1.3); X.snd('end_brewer/give',.7); X.B.jolt(1); BK.splash(X, BK.top(X.B, .4), BK.LQ.drift, 26, 1.3); X.emit('effect', V3(.4,.15,-1.3), {n:14, r:.3, flat:true, v:[0,.2,0], sp:1.6, size:.2, life:.9, col:BK.LQ.drift, add:false}); }],
    [43.36,X => { X.snd('skyray/hurt',.5,1.5); X.R[2].jolt(1.2); X.B.jolt(.8); X.shake(.4); X.emit('crit', BK.top(X.R[2], .7), {n:12, sp:2.6, v:[0,1,0], size:.2, life:.45, g:5}); }],[45.2,X => { X.snd('chime_crawler/break'); X.R[2].jolt(1.4); X.shake(.7); X.emit('crit', BK.top(X.R[2], .7), {n:14, sp:3, v:[0,1,0], size:.22, life:.45, g:5}); }],[45.7,X => { X.snd('chime_crawler/burst',.8,1.2); BK.splash(X, BK.top(X.R[2], .3), BK.LQ.empty, 12, .9); X.bits('glass', X.R[2].g.position.clone().add(V3(-.5,.3,0)), 14, {sp:3.4}); }],
    [48.7,X => { X.snd('end_brewer/drink',1,.9); X.B.jolt(.9); BK.splash(X, BK.top(X.B, 1.05), BK.LQ.bud, 12); }],[49.7,X => X.snd('end_brewer/start',1,.85)],[50.7,X => X.snd('end_brewer/swell',.6,1.3)],[51.9,X => { X.snd('end_brewer/bud'); X.shake(.5); X.flash(V3(-.9,.9,-.4), '#c79aff', .7, .5); BK.steam(X, V3(-.5,.6,-1.3), 9, .7); BK.splash(X, V3(-.4,.6,-1.1), BK.LQ.bud, 26, 1.2); }],[52.4,X => { X.R[3].jolt(1.2); X.snd('chime_crawler/step',.6,1.9); }],[53.3,X => X.snd('end_brewer/ambient',.8,1.8)],
    [55,X => X.snd('end_brewer/swell',.5,1.7)],[55.9,X => { X.R[3].jolt(1); X.snd('end_brewer/ready',.8); X.emit('glow', BK.top(X.R[3], .6), {n:14, r:.5, shell:true, v:[0,.3,0], sp:.4, size:.14, life:.8, col:'#ffe0c0'}); }],[56.8,X => X.snd('end_brewer/brew')],[57.85,X => { X.snd('end_brewer/drink'); X.B.jolt(1); X.emit('dragon_breath', BK.top(X.B, .8), {n:14, r:.4, v:[0,.4,0], sp:.7, size:.34, life:1.1, col:'#ff9ae8', op:.6}); }],[58.3,X => X.snd('end_brewer/swell',.7,1.2)],[59.4,X => X.snd('end_brewer/brew',.9,.9)]]});

// ---------- Ingestor trailer: eight Breath Gel, the great change, what it takes and refuses, its days, the pour, and the way back ----------
// The three big moments play the game's own clips; everything about them hangs on these times (seconds after t0 are the clip's own).
// GROW: end-brewer swell_up (2.4 s, drawn 1.9 times its size: pulses .66 1.08 1.56) > swap > ingestor grow_out (bursts .14, front legs .46, back legs .68, burp 1.55)
const GROW = {t0:9.1, swap:11.5, k:1.9, end:13.5};
// POUR: ingestor pour_into with end-brewer catch_pour, begun together (stream leaves .9 to 2.1, lands 1.15 to 2.3, gulps 1.22 1.46 1.70 1.94 2.16). One Brewer at a time: at[i] = when, to[i] = where it stands
const POUR = {at:[33,36.9,40.8], to:[[-2.5,3],[.35,3.9],[2.7,2.85]], out:.9, stop:2.1, fall:.25, land:1.15, gulps:[1.22,1.46,1.7,1.94,2.16], len:3};
// SHRINK: ingestor shrink_down (blows .6 1.0 1.4, caves in 1.6 to 2.6) > swap at 3.0 > end-brewer shrunk_out (lands .56, eyes .62 and .78)
const SHRINK = {t0:57.1, swap:60.1, blows:[.6,1,1.4]};
const GEL = [3.2,4.3,5.25,6.05,6.75,7.4,7.95,8.45], DAYS = [22.7,23.4,24,24.5,24.95,25.35,25.7,26], DAYS2 = [52.9,53.5,54.1];
// Blaze Powder, a glass bottle and a Bottled Culture grown from it: their real art, in the form tex.js keeps its icons
Object.assign(window.TEX.icons, {"tr-blaze":[["","953300","ffffb5","fffe31","ffa300","e78500","ffff6e","ca8c09","ffd942","fbbf31","ffcb00","ffe000","a84f00","f8a300","d28003","ffd842","cd5600","ca7600","ffdf46","c86100","ab3e00","fb8c00","cd6500","ffea4d","ea8a00","a84900"],"######################$##############$%$###########$##$####$######$&$#####$'$######$###$###$######$###$'$$#######$($###$'%$######$%$#$$)$*$#$####$+,$)$-*.%$/$###$'0*.%*%'&'1$####$%-2.3-4'567$####$8$3-9:;/<$######$#$97</7$##########$$$$$####################"], "tr-glass":[["","d46d49","a94725","d4e5f7","ccafa5","b3cfec","973716","5d8fc2","8badd0"],"#######################################$$%############&'''(###########(%%)(############(#*#############(#*############&###*##########&#(###*########&#(#####*#######&#(#####*#######(#####+#*#######*#####+#*########*###+#*##########*****#####################"], "tr-culture":[["","c9a0d8","8a5ea0","d4e5f7","c4b4dc","b3cfec","6a4280","5d8fc2","eba41b","b98115","966811","cd8f18","ffb21e","be8416","b47d15","8badd0","5d400a","724f0d","7f580e","9e6e12"],"#######################################$$%############&'''(###########(%%)(############(#*#############(#*############&###*##########&+(,,-*########&-(+./,-*#######&,(+0..,*#######(,..1.20*#######*3456423*########*34423*##########*****#####################"]});
// a scene cut into the Ingestor's trailer at its second T, L seconds long: it holds its own timeline, and everything after it moves back
const cutIn = (o, T, L, c) => { const late = f => typeof f !== 'function' ? f : (X, t, u) => { const k = X.t; X.t = k - L; const r = f(X, t - L, u); X.t = k; return r; }, move = (l, w) => l.map(e => e[0] < T ? e : [e[0]+L, w ? w(e[1]) : e[1], ...e.slice(2)]), here = l => l.map(e => [e[0]+T, ...e.slice(1)]);
  return {...o, dur:o.dur+L, slow:o.slow.map(([a, b, k]) => a < T ? [a, b, k] : [a+L, b+L, k]),
    set(X){ o.set(X); c.set(X); }, upd(t, X){ const q = t - T; if (q >= 0 && q < L){ if (!X.cut){ o.upd(T, X); X.cut = true; } c.upd(q, X); } else { if (X.cut !== false) c.off(X); X.cut = false; o.upd(q < 0 ? t : t - L, X); } },
    shots:[...move(o.shots, q => ({...q, on:late(q.on), at:q.at && late(q.at), focus:q.focus && late(q.focus)})), ...here(c.shots)].sort((a, b) => a[0]-b[0]), caps:[...move(o.caps), ...here(c.caps)].sort((a, b) => a[0]-b[0]), cues:[...move(o.cues), ...here(c.cues)]}; };
// Blaze Powder in, a golden culture out: poured into a cauldron, bottled, and brewed with
const KET = V3(.9,0,3.6), CULT = {pour:4.6, dip:8.35, feed:11.2};
const CULTURE = {
  set(X){ X.ke = new TH.Group(); X.ke.position.copy(KET); X.blk('cauldron', 0, .5, 0, {g:X.ke}); X.kl = new TH.Mesh(new TH.PlaneGeometry(.75,.75), new TH.MeshLambertMaterial({color:'#ffb21e', emissive:'#ff9a1e', emissiveIntensity:.45})); X.kl.rotation.x = -Math.PI/2; X.kl.receiveShadow = true; X.ke.add(X.kl); X.s.add(X.ke); X.ke.visible = false;
    X.cd = X.dr.clone(); X.cd.material = X.kl.material; X.cd.count = 0; X.s.add(X.cd); X.bz = item(X, 'tr-blaze', .03); X.bi = item(X, 'tr-blaze', .05); BK.inside(X.bi); X.gb = item(X, 'tr-glass', .03); X.bc = item(X, 'tr-culture', .03); X.kg = X.lamp(V3(), '#ffae3a', 0, 6); },
  off(X){ X.ke.visible = X.bz.visible = X.bi.visible = X.gb.visible = X.bc.visible = false; X.cd.count = 0; X.kg.intensity = 0; },
  upd(q, X){
    const {I, R, P} = X, L = BK.LQ, O = V3(0,0,0), KY = yaw(O, KET), pt = q - CULT.pour, IY = lerp(.42, KY, seg(q,3.6,4.5)) + (.3 - KY)*seg(q,8,9), B = R[2];
    // ---- it eats, grows it gold, and tips up over the cauldron
    I.at(O.clone(), IY); I.g.rotation.x = 0; I.seq2([[0,'idle'],[.82,'feed'],[2.5,'cultivate'],[CULT.pour,'pour_into'],[CULT.pour+3,'idle'],[8.4,'cultivate'],[11.2,'idle_look',1.3,1]], q, .14); BK.life(I, q, 5);
    const day = [2.9,3.4,3.9].reduce((a, d) => q > d ? Math.max(a, Math.exp(-(q-d)*6)) : a, 0); BK.dye(I, '#9a6bd0', .4 + .3*seg(q,1.6,3) + .3*day, L.fire, seg(q,1.5,2.9));
    I.g.updateMatrixWorld(true); const MO = I.ready ? I.wpos('mouth', V3()).add(V3(0,.25,0)) : V3(0,3.2,.2), sac = (x, y, z) => I.bone('body') ? I.bone('body').localToWorld(V3(-x*16, y*16-12, -z*16)) : V3(x,y,z);
    X.bi.visible = q > 1.55; X.bi.position.copy(sac(0, 1.6 + Math.sin(q*1.6)*.1 + 1.5*Math.pow(1-cl((q-1.55)/.8),2), 0)); X.bi.rotation.y = q*1.5;
    const spout = I.ready ? I.bone('lip_front').localToWorld(V3(0,4.6,-1.6)) : V3(0,2.2,2.4), lv = (q < 4.2 ? 0 : q < CULT.pour+1.15 ? 2 : 2 + seg(q,CULT.pour+1.15,CULT.pour+2.25)) - seg(q,CULT.dip,CULT.dip+.2), sy = .26 + .19*lv, rim = KET.clone().setY(sy), way = u => arc(spout, rim, u, .3);
    X.ke.visible = true; X.kl.visible = lv > .01; X.kl.position.y = sy + (lv > .01 ? Math.sin(q*9)*.004*(1 + 3*seg(pt,1.1,1.3)*(1-seg(pt,2.2,2.8))) : 0);
    let k = 0; if (pt > POUR.out && pt < POUR.stop + POUR.fall) for (let j=0;j<30;j++){ const u = (pt/POUR.fall + j/30) % 1, born = pt - u*POUR.fall; if (born < POUR.out || born > POUR.stop) continue; X.dm.position.copy(way(u)).add(V3((hn(j,1,2)-.5)*.05,(hn(j,2,2)-.5)*.04,(hn(j,3,2)-.5)*.05)); X.dm.rotation.set(0, IY, 0); X.dm.scale.setScalar((.2 - .06*u)*(.8 + .4*hn(j,1,5))); X.dm.updateMatrix(); X.cd.setMatrixAt(k++, X.dm.matrix); } X.cd.count = k; X.cd.instanceMatrix.needsUpdate = true;
    if (pt > POUR.land && pt < 2.3) X.pour('kp', 30, n => X.emit('effect', rim, {n, r:.18, v:[0,1.1,0], sp:.9, size:.13, life:.45, g:4, col:L.fire, add:false})); if (lv > .5) X.pour('ks', 5, n => X.emit('bubble_pop', rim, {n, r:.28, flat:true, v:[0,.3,0], sp:.1, size:.1, life:.5, add:false}));
    X.kg.position.copy(KET).add(V3(0,1.25,0)); X.kg.intensity = .1*lv;
    // ---- the player: feeds it, steps round to the cauldron, dips a bottle, carries it over
    const pk = [[0,1.6,2.9],[2.4,1.6,2.9],[3.5,2.9,4.1],[7.2,2.9,4.1],[7.9,1.95,4.0],[9.1,1.95,4.0],[10.3,2.95,2.35],[16,2.95,2.35]], face = q < 3.6 ? O : q < 9.1 ? KET : B.g.position; BK.go(P, pk, q, face); BK.crouch(P, .55*seg(q,8.0,8.25)*(1-seg(q,8.6,8.95))); P.g.rotation.x = 0;
    P.look(q < 2.4 ? V3(0,2,0) : q < 4.2 ? V3(0,2.2,0) : q < 7 ? (pt > .7 && pt < 1.2 ? spout : rim) : q < 9.1 ? rim : BK.top(B, 1));
    BK.offer(P, X.bz, MO, q, 1.5, {hold:.8, d:.55, h:.9, arm:1.7});
    if (q > 7.3 && q < 9.3) BK.reach(P, 1.1 - .45*seg(q,8.05,8.3)*(1-seg(q,8.5,8.8)), seg(q,7.3,7.6)*(1-seg(q,9,9.3))); const has = q > CULT.dip && q < CULT.feed; if (q > 9.2) BK.reach(P, 1.35, seg(q,10.1,10.5)*(1-seg(q,12.6,13)));
    X.gb.visible = q > 7.35 && q < CULT.dip || q > CULT.feed + .55 && q < 13; X.bc.visible = has; const hnd = BK.hand(P); for (const o of [X.gb, X.bc]){ o.position.copy(hnd).add(V3(0,.16,0)); o.rotation.set(0, q < 9.3 ? -.1 : 1.15, 0); } X.it.old.visible = false;
    { const u = seg(q, CULT.feed-.45, CULT.feed-.1), dn = seg(q, CULT.feed+.5, CULT.feed+.8), at = BK.top(B, 1.42).add(P.g.position.clone().sub(B.g.position).setY(0).setLength(.24)).add(V3(0,.12,0)); if (u > 0 && q < CULT.feed){ X.bc.position.lerp(at, u); X.bc.rotation.order = 'YXZ'; X.bc.rotation.z = -1.9*u; } }
    // ---- the Brewers: the near one leans in, drinks, brews and bears; the rest look on
    R.forEach((A, i) => { const p = [[-2.5,3],[-1.1,4.6],[3.9,1.35],[5.6,.4]][i]; BK.roam(A, [[0,...p],[20,...p]], q, {face:i === 2 ? (q < 9.4 ? KET : P.g.position) : KET, idle:i === 2 ? [[0,'idle_look',1.2,1],[4.7,'perk'],[5.3,'idle_look',1,2],[9.6,'greet'],[CULT.feed-.33,'feed'],[CULT.feed+.9,'brewing',1.2],[13.6,'ready',1.2]] : [[0,['idle_stir','idle_look','brewing','idle_look'][i],1.1,i],[4.6+i*.1,'perk'],[5.3,'idle_look',1.2,1+i],[8.6+i*.5,['play','idle_shake','','doze_in'][i]],[10.6+i*.5,['idle_look','idle_stir','','doze'][i],1.2,.5]] });
      if (i === 2){ const f = seg(q,CULT.feed,CULT.feed+.8); BK.dye(A, L.empty, .12 + f*(.6+.2*Math.sin(q*6)), L.fire, f); BK.clumps(A, q > 13.5 ? 3 : 0); if (f > .5 && q < 13.5) BK.fizz(X, A, 'cu', 1.1); } else BK.clumps(A, 0); BK.life(A, q, i); });
    X.G.seq2([[0,'idle_loll']], q); X.mo = MO; X.bl = sac(0,1.6,0); X.sp = spout; X.lid = rim; X.p = P.g.position.clone().add(V3(0,1.2,0)); X.fc = I.ready ? I.wpos('eye_right').add(I.wpos('eye_left', V3())).multiplyScalar(.5) : V3(0,2,1.3); X.rb = BK.top(B, .85); X.hn = hnd; },
  shots:[
    [0, {on:X => X.mo.clone().lerp(X.p, .28).add(V3(0,-.2,0)), a:[-34,9,4.9], b:[-24,5,4.6], fov:48}],
    [2.35, {on:X => X.fc.clone().lerp(X.bl, .4), a:[-16,0,4.2], b:[14,4,3.8], fov:48, focus:X => X.fc}],
    [4.2, {on:X => V3(.45,1.35,1.9), a:[-52,8,6.4], b:[-40,5,5.8], fov:50}],
    [5.45, {on:X => X.lid.clone().add(V3(0,.12,0)), a:[-62,34,2.6], b:[-76,27,2.2], fov:46, focus:X => X.lid}],
    [7.1, {on:X => KET.clone().add(V3(.4,.95,.1)), a:[-6,14,3.2], b:[-14,16,2.7], fov:48, focus:(X, t) => X.hn}],
    [9.35, {on:X => X.rb.clone().lerp(X.p, .42), a:[62,6,4], b:[74,3,3.3], fov:46, focus:X => X.rb}],
    [12.9, {on:X => X.rb.clone().add(V3(-.6,.25,0)), a:[38,4,3.4], b:[28,9,5.6], fov:50, focus:X => X.rb}]],
  caps:[[0,'Now give it something you brew with.'],[2.4,'It grows that as a liquid,'],[4.5,'and pours it into a cauldron, day after day.'],[7.4,'Each level fills a bottle.'],[9.5,'A Brewer takes it like the real thing,'],[11.7,'and gives the bottle back.'],[13.3,'One Blaze Powder. Strength for days.']],
  cues:[[1.5,X => { X.snd('ingestor/gulp'); X.shake(.2); BK.splash(X, X.mo, BK.LQ.fire, 16, 1.4); X.emit('flame', X.mo, {n:8, r:.2, v:[0,1.4,0], sp:.8, size:.14, life:.6}); }],...[2.9,3.4,3.9].map((d, i) => [d, X => { X.snd('ingestor/grow',.45,1+i*.1); X.I.jolt(.3); }]),
    [CULT.pour+.2,X => X.snd('ingestor/ambient',.7,.9)],[CULT.pour+.58,X => X.snd('ingestor/give',1,.85)],[CULT.pour+1.15,X => { X.snd('void_drifter/splash',.7,.9); BK.splash(X, X.lid, BK.LQ.fire, 12, 1); }],[CULT.pour+2.75,X => X.snd('ingestor/gulp',.35,1.4)],
    [CULT.dip,X => { X.snd('void_drifter/splash',.5,1.5); BK.splash(X, X.lid, BK.LQ.fire, 7, .7); }],[9.6,X => X.snd('end_brewer/ambient',.9,1.3)],[CULT.feed,X => { X.snd('end_brewer/drink'); BK.splash(X, BK.top(X.R[2], 1.4), BK.LQ.fire, 10, .8); X.R[2].jolt(.6); }],[CULT.feed+.9,X => { X.snd('end_brewer/start'); BK.steam(X, BK.top(X.R[2], 1.3), 7, .6); }],[13.5,X => X.snd('end_brewer/ready')]]};
trailer('ingestor', cutIn({...WASTE, title:'Ingestor', dur:67, still:42.4, biome:'chorus_grove', haze:'#2c5a66', hazeK:.7, top:'#0a262c', fog:[20,72], moteN:130, motes:16, moteCol:'#ffc8f4', mote:'end_rod', moteSize:1.8, key:.27, amb:.34, rim:.6, rimCol:'#c58cff', keyAt:[10,17,9], shadow:16, fill:.42, slow:[[11.6,11.95,.4],[34.05,34.35,.5],[37.85,38.3,.4],[60.34,60.62,.45]],
  set(X){
    SET.isle(X, 17, {hill:2.2, flat:8, deep:7, top:n => n > .93 ? 'chorus_loam' : n < .06 ? 'breath_moss' : 'end_stone'}); SET.parasol(X, -8, -8, 13, {seed:3}); SET.parasol(X, 9, -9, 17, {seed:9, limbs:4, crown:4}); SET.parasol(X, -13, 3, 12, {seed:14}); SET.chorus(X, 6, -6, 1); SET.chorus(X, -4, -10, 1.1); SET.chorus(X, 10, 4, .9);
    SET.strew(X, [['grove_sprout',12],['chorus_litter',12],['domain_coral',8],['breathbloom',7]], 14, {seed:7, clear:(x,z) => Math.hypot(x,z) < 6}); SET.far(X, [[-34,2,-40,8],[30,-6,-46,9],[2,10,-64,10]]);
    X.b = X.mob('end-brewer'); X.R = [0,1,2,3].map(() => X.mob('end-brewer')); X.I = X.mob('ingestor'); X.G = X.mob('breath-grazer'); X.P = X.player();
    const T = [['g0','breath-gel',.026],['g1','breath-gel',.026],['no','nw-sugar',.026],['seed','nw-shelf-crystal',.028],['berry','driftberries',.03],['old','nw-shelf-crystal',.028],['po','nw-shelf-crystal',.03]]; X.it = Object.fromEntries(T.map(([n, i, s]) => [n, item(X, i, s)]));
    X.cu = item(X, 'nw-shelf-crystal', .05); X.cb = item(X, 'driftberries', .05); X.st = [...Array(8)].map(() => item(X, 'nw-shelf-crystal', .034)); X.sb = [0,1,2].map(() => item(X, 'driftberries', .036)); X.fl = [...Array(5)].map(() => item(X, 'nw-shelf-crystal', .026));
    // the stream it pours: blocks of brew running down an arc
    X.dr = new TH.InstancedMesh(new TH.BoxGeometry(1,1,1), new TH.MeshLambertMaterial({color:BK.LQ.shelf, emissive:BK.LQ.shelf, emissiveIntensity:.5}), 40); X.dr.count = 0; X.s.add(X.dr); X.dm = new TH.Object3D();
    [X.cu, X.cb, ...X.st, ...X.sb].forEach(BK.inside); X.ring1 = X.ring('#ffb0f4', .7); X.glow = X.lamp(V3(0,1.6,1.4), BK.LQ.gel, .2, 9); X.glo2 = X.lamp(V3(), BK.LQ.shelf, 0, 9);
    X.hz = []; X.s.traverse(m => { if (m.material && m.material.uniforms && m.material.uniforms.HazeColor) X.hz.push(m.material.uniforms.HazeColor.value); if (m.isPoints && m.material.size < 4.1 && m.material.fog) X.mt = m; }); X.f0 = X.s.fog.color.clone(); X.h0 = X.hz.map(c => c.clone()); X.dead = new TH.Color('#23222e');
  },
  upd(t, X){
    const {b, I, R, P, G, it} = X, L = BK.LQ, O = V3(0,0,0), big = t >= GROW.swap && t < SHRINK.swap, TO = POUR.to.map(q => V3(q[0],0,q[1])), PY = TO.map(q => yaw(O, q)), win = (a, b2, c, d) => seg(t,a,b2)*(1-seg(t,c,d));
    // ---- the domain: alive, then its dragon dies (54.9) and the breath clears ----
    const gone = seg(t,55,57.4); X.s.fog.color.copy(X.f0).lerp(X.dead, gone); X.hz.forEach((c, i) => c.copy(X.h0[i]).lerp(X.dead, gone)); X.key.intensity = 1.42*(.27 - .09*gone); if (X.mt) X.mt.visible = t < 56.4;
    G.at(line([[0,-13,4.4,-8],[12,-12,5,-9],[20,-13,6.4,-3],[25.4,-6.6,5.7,.2],[27.7,-.1,5.75,.8],[30,6.4,6.2,.2],[36,12,6,-7],[46,8,5.5,-12],[55,3,5.6,-11],[58,14,9,-26],[64,26,14,-46]], t), t < 30 ? 1.75+.2*Math.sin(t*.2) : t < 36 ? lerp(1.75,2.6,seg(t,30,34)) : t < 55 ? lerp(2.6,-1.7,seg(t,36,41)) : 2.5); G.seq2([[0,'drift'],[8,'idle_loll'],[18,'graze'],[24,'drift'],[36,'graze'],[46,'idle_loll'],[55,'startled'],[55.8,'flee']], t, .6); G.g.visible = t < 60;
    // ---- fed: eight Breath Gel, quicker and quicker; it swells with each ----
    let n = 0; while (n < 8 && t >= GEL[n]) n++; const s0 = 1 + .1125*Math.max(0, n-1), s1 = 1 + .1125*n, lt = n ? t - GEL[n-1] : 9, sw = n ? lerp(s1, s0, Math.exp(-lt*6)*Math.cos(lt*17)) : 1;
    // ---- the player ----
    const PK = [[0,3.4,6.2],[2.3,1.5,1.9],[8.7,1.7,2.1],[10,1.9,2.4],[11,2.6,3.2],[12.1,3.9,4.7],[16.6,3.9,4.7],[17.9,1.9,3.1],[21.6,1.9,3.1],[22.6,3.7,2.2],[30.4,3.7,2.2],[31.6,4.9,3.7],[44.6,4.9,3.7],[45.4,3,4.1,1],[46.1,1.6,2.9],[51.9,1.6,2.9],[53.2,3.5,3.7],[55.2,3.5,3.7],[56.6,4.1,4.4],[62.8,4.1,4.4],[64.3,1.9,1.5],[67,1.9,1.5]];
    BK.go(P, PK, t, O); if (t > 10 && t < 12.6 || t > 55.2 && t < 56.8) P.g.rotation.y = yaw(P.g.position, O); // it backs away, eyes on the thing
    P.look(t > 26.4 && t < 29.2 ? G.g.position : V3(0, t < 3 ? .6 : t < 9 ? 1.2 : t < 59.5 ? 2 : .9, 0)); BK.crouch(P, win(47.9,48.3,50,50.3) + seg(t,64.4,64.8)); { const k = win(11.45,11.7,12.4,13); if (k > 0){ BK.reach(P, 1.9, k, -.5); P.parts.left_arm.rotation.x -= 1.7*k; } }
    it.g0.visible = it.g1.visible = false; GEL.forEach((q, i) => { if (t > q - .85 && t < q + .5) BK.offer(P, i%2 ? it.g1 : it.g0, BK.top(b, 1.3), t, q, {hold:i ? .35 : 1.5, d:i > 3 ? .28 : .4, h:.35}); }); GEL.forEach((q, i) => { const o = i%2 ? it.g1 : it.g0; if (t > q - (i ? .7 : 1.8) && t < q) o.visible = true; });
    if (t > 63.9) BK.reach(P, 1, seg(t,64.7,65.1)*(.85+.15*Math.sin(t*7)), .1); // a hand held down to it

    // which way the Ingestor faces: to the player, away from what it won't have, then to each Brewer in turn
    const Y = [[0,.12],[14.9,.12],[15.7,.55],[17.9,.5],[18.35,-.1],[19.3,-.1],[19.9,.42],[26.2,.42],[26.6,.1],[31.5,.1],[32.75,PY[0]],[36,PY[0]],[36.8,PY[1]],[39.9,PY[1]],[40.7,PY[2]],[43.8,PY[2]],[45,.42],[54.6,.42],[56,.12]]; let IY = .12; for (let i=1;i<Y.length;i++) IY += (Y[i][1]-Y[i-1][1])*seg(t, Y[i-1][0], Y[i][0]);
    // ================= GROW: Brewer to Ingestor =================
    b.g.visible = !big; I.g.visible = big; const q0 = t - GROW.t0;
    if (t < GROW.swap){ b.at(O.clone(), lerp(lerp(-.3, .55, seg(t,1.9,2.5)), IY, seg(t,8.4,9.1))); b.g.scale.setScalar(sw); b.seq2([[0,'doze'],[1.5,'wake'],[2.6,'idle_look',1.4,1],...GEL.map((q, i) => [q-.33,'feed',i > 3 ? 1.9 : 1.2]),[GROW.t0,'swell_up']], t, .12);
      if (q0 > .3) X.pour('leak', 6+18*seg(q0,.3,2), n => X.emit('cloud', BK.top(b, .95).add(V3((Math.random() < .5 ? -1 : 1)*.7,0,-.3)), {n, r:.2, v:[0,1.2,-.3], sp:1.5, size:.3, life:.8, grow:1.2, op:.42, add:false})); }
    // ---- the Ingestor's own days ----
    if (big){ I.at(O.clone(), IY + win(18.3,18.5,19.2,19.4)*.09*Math.sin((t-18.3)*13)); I.g.rotation.x = -.09*win(18.1,18.4,19.4,19.8);
      I.seq2([[GROW.swap,'grow_out'],[GROW.end,'idle'],[13.7,'play'],[15.7,'greet'],[16.9,'idle_look',1.4,1],[19.9,'idle'],[20.45,'feed'],[22.2,'cultivate'],[26.6,'look_up'],[29.1,'cultivate'],[31.4,'walk',2.2],[32.8,'idle'],...POUR.at.flatMap((a, i) => [[a,'pour_into'],[a+POUR.len,'walk',2.4]]),[45,'cultivate'],[46.4,'give'],[47.6,'cultivate'],[48.6,'pour',.8],[50.6,'idle'],[51.05,'feed'],[52.8,'cultivate'],[55.05,'perk'],[55.6,'idle_look',1.6,1],[56.05,'cower'],[SHRINK.t0,'shrink_down']], t, .14);
      const sour = win(18.1,18.4,19.4,19.8); if (I.ready) for (const s of ['right','left']){ I.bone('eye_'+s).scale.y *= 1-.62*sour; I.bone('lid_'+s).position.y -= 1.3*sour; } }
    BK.life(I, t, 5);
    // a point of its sac, in blocks from its own middle, wherever the sac has tipped to
    const sac = (x, y, z) => { const B = I.bone('body'); if (!B) return V3(x,y,z); return B.localToWorld(V3(-x*16, y*16-12, -z*16)); };
    I.g.updateMatrixWorld(true); const M = V3(); if (big && I.ready) I.wpos('mouth', M); else M.set(0,2.95,.2); const MO = M.clone().add(V3(0,.25,0)), belly = big ? sac(0,1.6,0) : V3(0,1.6,0);
    // the wrong thing: it turns its face away. The right one: down it goes
    if (t > 17.6 && t < 20){ BK.reach(P, 1.55, win(17.8,18.1,19.4,19.8)); it.no.visible = t > 17.95 && t < 19.65; it.no.position.copy(BK.hand(P)); it.no.rotation.y = P.g.rotation.y; } else it.no.visible = false;
    if (t > 19.6 && t < 22) BK.offer(P, it.seed, MO, t, 21.12, {hold:.7, d:.55, h:.9, arm:1.7}); else it.seed.visible = false; if (t > 50 && t < 52.4) BK.offer(P, it.berry, MO, t, 51.72, {hold:.8, d:.55, h:.9, arm:1.7}); else it.berry.visible = false;
    // what turns in its sac, and what it has grown: one more each day, up to eight
    const up = u => 1.5*Math.pow(1-cl(u),2); X.cu.visible = big && t > 21.2 && t < 48.95; X.cu.position.copy(sac(0, 1.6 + Math.sin(t*1.6)*.1 + up((t-21.15)/.8), 0)); X.cu.rotation.y = t*1.5; const cave = 1-.6*seg(t,SHRINK.t0+1.6,SHRINK.t0+2.6); X.cb.visible = big && t > 51.8; X.cb.scale.setScalar(cave); X.cb.position.copy(sac(0, 1.6 + Math.sin(t*1.6)*.1*cave + up((t-51.75)/.8), 0)); X.cb.rotation.y = t*1.3;
    X.st.forEach((o, i) => { const q = t - DAYS[i], left = i < 3 ? t < POUR.at[i] + .85 : t < 46.7 + (i-3)*.13; o.visible = big && q > 0 && left; const a = i*.785 + t*.7, r = .98 + (i%2)*.1; o.position.copy(sac(Math.cos(a)*r, 1.3 + (i%3)*.32 + Math.sin(t*1.8+i)*.08, Math.sin(a)*r)); o.rotation.y = 1.571 - a + IY; o.scale.setScalar(cl(q/.22)*(1 + .9*Math.exp(-q*7))); });
    X.sb.forEach((o, i) => { const q = t - DAYS2[i], a = i*2.1 + t*.7, z = SHRINK.t0 + SHRINK.blows[i], u = (t - z)/.75; o.visible = big && q > 0 || t >= SHRINK.swap && t < 64; o.scale.setScalar(cl(q/.22)*(1+.9*Math.exp(-q*7))); if (u < 0) o.position.copy(sac(Math.cos(a)*.8, 1.45 + i*.25, Math.sin(a)*.8)); o.rotation.y = 1.571 - a;
      if (u >= 0){ if (!o.p0 || u < .05) o.p0 = V3(0, 3-.35*i, .1); const e = V3([1.5,-1.4,.7][i], .22, [1.9,1.5,2.7][i]); o.position.copy(arc(o.p0, e, cl(u), 1.5)); if (u > 1) o.position.y += Math.abs(Math.sin(cl((u-1)/.5)*Math.PI))*.2; o.rotation.y = u < 1 ? t*9 : z*9 + t; o.scale.setScalar(.85); } });

    // ================= POUR: into one Brewer after another =================
    const spout = V3(); if (big && I.ready){ const l = I.bone('lip_front'); spout.copy(l.localToWorld(V3(0,4.6,-1.6))); } else spout.set(0,2.18,2.41);
    let pi = 0; while (pi < 2 && t > POUR.at[pi+1] - .35) pi++; const pt = t - POUR.at[pi], RB = R[pi]; let k = 0;

    // ---- the other Brewers: they shy from the change, doze, wake to the smell, gather for the pour, brew, and come back to the small one ----
    const [T0, T1, T2] = POUR.to, RK = [
      [[0,-3.1,.4],[9.7,-3.1,.4],[10.8,-3.8,-.4],[30.6,-3.8,-.4],[32.3,...T0],[60.8,...T0],[62.4,-1,1.05]],
      [[0,-1.9,-2.4],[4,-1.9,-2.4],[6,-2.3,2.9],[9,-2.3,2.9],[10.4,-3.3,4.6],[31,-3.3,4.6],[32.8,...T1],[44.4,...T1],[45.6,-1.1,4.6],[60.8,-1.1,4.6],[62,-2.9,2.4,1],[63.4,-2.6,.1]],
      [[0,2.8,-1.6],[7,2.8,-1.6],[8.6,3.4,-2],[31.1,3.4,-2],[32.3,5,.2,1],[33.4,4.2,2,1],[34.4,...T2],[44.1,...T2],[45.3,3.7,1.3],[60.9,3.7,1.3],[62.9,1.35,-.35]],
      [[0,4.4,.2],[9.6,4.4,.2],[10.7,5.6,.4]]];
    const day = i => [[0,['idle_stir','idle_look','brewing','doze'][i],1.1,i],[6,['idle_look','idle_shake','idle_stir','doze'][i],1.2,1+i*.4],[9.2+i*.07,i === 3 ? 'wake' : 'perk'],[i === 3 ? 10.6 : 9.9,'idle_look',1.3,1+i],[11.52,'cower'],[13-i*.13,'wake',1.2],[14.26,'perk'],[14.88,'perk'],[15.5,'idle_look',1.2,1+i]];
    const D = [
      [[17,'idle_stir',1,1.2],[23,'play'],[25,'idle_look',1.1,1],[26.7,'look_up'],[29.2,'idle_look',1.2,1.4],[30,'perk'],[30.6,'idle_look',1.3,1],[32.5,'idle_look',1.4,1.4]],
      [[17,'idle_look',1,1.5],[18.6,'doze_in'],[20.2,'doze'],[29.75,'wake',.9],[31,'idle_look',1.3,1],[33.4,'play'],[35.4,'idle_look',1.3,1.2]],
      [[17,'idle_look',1,2],[19.4,'doze_in'],[21,'doze'],[30,'wake',.9],[31.2,'idle_look',1.3,1],[35.4,'idle_shake',1.3,1.8],[37.4,'perk'],[38,'play'],[40,'idle_look',1.3,1.2]],
      [[17,'idle_look',1,2],[18,'doze_in'],[19.6,'doze'],[43.9,'wake'],[45.1,'idle_look',1.1,1]]];
    const E = [
      [[52.6,'idle_stir',1.1,1],[55.05,'perk'],[55.65,'cower'],[57.2,'idle_look',1.2,1],[57.7,'perk'],[58.1,'perk'],[58.5,'perk'],[59.1,'idle_look',1.2,1],[62.55,'greet'],[63.75,'play'],[65.75,'idle_look',1.2,1]],
      [[52.6,'idle_settle',1,2],[55.1,'perk'],[55.7,'cower'],[58.9,'idle_look',1.2,1],[63.5,'greet'],[64.7,'play']],
      [[52.6,'idle_look',1.1,3],[55.08,'perk'],[55.68,'cower'],[58.2,'idle_look',1.2,2],[63.1,'greet'],[64.3,'demonstrate']],
      [[52.6,'idle_look',1.1,2],[55.12,'perk'],[55.72,'cower'],[60.9,'idle_look',1.2,1],[64,'play']]];
    R.forEach((A, i) => { const a = i < 3 ? POUR.at[i] : 99, z = a + POUR.len, fedT = i < 3 ? [[a,'catch_pour'],[z,'brewing',1.15,i*.5],[48.2,'ready',1.2,i*.6]] : [];
      BK.roam(A, RK[i], t, {face:O, idle:[...day(i),...D[i],...fedT,...E[i]]});
      const fed = seg(t, a+1.2, a+2.3); BK.dye(A, L.empty, .12 + (fed > 0 ? .85 + .2*Math.sin(t*6+i) : 0)*fed*(t < 55 ? 1 : .6), L.drift, fed); BK.clumps(A, i < 3 && t > 48.2 && t < 55 ? 3 : 0); if (t > z && t < 48.2) BK.fizz(X, A, 'r'+i, .8); if (A.cur === 'doze') X.pour('zz'+i, .9, n => X.emit('bubble_pop', BK.top(A, 1.1), {n:1, r:.06, v:[0,.4,0], sp:.05, size:.16, life:.8, add:false}));
      const w = t > 9.8 && t < 11.5 || t > 15.5 && t < 17 || t > 31 && t < a || t > 57 && t < 62.4; if (w) BK.gaze(A, t < 17 || t < SHRINK.swap ? V3(0,t < SHRINK.t0+1.6 ? 2.2 : 1.2,0) : BK.top(b, .9), 1); else A.still = false; BK.life(A, t, i); });

    // the stream, from the lip as it is to the open collar as it is
    const rim = V3(); if (RB.ready){ RB.g.updateMatrixWorld(true); rim.copy(RB.bone('neck').localToWorld(V3(0,2,0))); } const way = u => arc(spout, rim, u, .26);
    if (big && pt > POUR.out && pt < POUR.stop + POUR.fall){ for (let j=0;j<30;j++){ const u = (pt/POUR.fall + j/30) % 1, born = pt - u*POUR.fall; if (born < POUR.out || born > POUR.stop) continue; const p = way(u), w = (.2 - .06*u)*(.8 + .4*hn(j,pi,5)); X.dm.position.copy(p).add(V3((hn(j,1,2)-.5)*.05,(hn(j,2,2)-.5)*.04,(hn(j,3,2)-.5)*.05)); X.dm.rotation.set(0, IY, 0); X.dm.scale.setScalar(w); X.dm.updateMatrix(); X.dr.setMatrixAt(k++, X.dm.matrix); } }
    X.dr.count = k; X.dr.instanceMatrix.needsUpdate = true;
    { const u = (pt - .95)/.62; it.po.visible = big && u > 0 && u < 1; it.po.position.copy(way(cl(u))).y += .13; it.po.rotation.set(t*5, t*8, 0); it.po.scale.setScalar(1 - .35*seg(u,.8,1)); }
    if (big && pt > POUR.land && pt < 2.3) X.pour('sp', 34, n => X.emit('effect', rim, {n, r:.13, v:[0,1,0], sp:1, size:.14, life:.45, g:4, col:L.shelf, add:false})); if (big && pt > .85 && pt < 2.15) X.pour('lp', 10, n => X.emit('bubble_pop', spout, {n, r:.25, v:[0,.4,0], sp:.4, size:.13, life:.4, add:false}));
    // =====================================================================

    // the smell of what it has grown goes round, and finds the sleepers
    if (t > 29 && t < 30.9) X.pour('smell', 26, n => { for (let i=0;i<n;i++){ const to = BK.top(R[1+(Math.random()*1.4|0)], 1.2).sub(MO).multiplyScalar(.62); X.emit('effect', MO, {n:1, r:.3, v:[to.x, to.y+.55, to.z], sp:.25, drag:.25, size:.24, life:1.5, col:L.shelf, op:.8, add:false}); } });
    // ---- taken by hand: all it has left leaps out to you ----
    if (t > 45.4 && t < 48.2) BK.reach(P, 1.5, win(45.7,46.1,47.8,48.1)); const h0 = BK.hand(P); X.fl.forEach((o, i) => { const u = (t - 46.8 - i*.13)/.6; o.visible = u > 0 && u < 1; if (o.visible){ o.position.copy(arc(MO, h0, u, 1)); o.rotation.y = t*9+i; } });
    // ---- emptied: crouch, and it pours itself out, seed and all ----
    { const u = cl((t-49)/.55), d = V3(Math.sin(IY)*3.1,.24,Math.cos(IY)*3.1); it.old.visible = t > 49 && t < 52.6; if (t < 49.1) X.o0 = spout.clone(); it.old.position.copy(arc(X.o0 || spout, d, u, .5)); if (t > 49.55) it.old.position.y += Math.abs(Math.sin(cl((t-49.55)/.4)*Math.PI))*.25; it.old.rotation.y = t*2; if (t > 48.95 && t < 49.8) X.pour('out', 90, n => X.emit('effect', spout, {n, r:.3, v:[Math.sin(IY)*1.6,-.4,Math.cos(IY)*1.6], sp:.8, size:.32, life:.7, g:7, col:L.shelf, add:false})); }

    // ================= SHRINK: Ingestor back to Brewer =================
    if (t >= SHRINK.swap){ const hx = seg(t,61.8,62.4); b.g.scale.setScalar(1); b.at(O.clone(), lerp(lerp(.12, yaw(O, V3(-1,0,1.05)), hx), .5, seg(t,63.6,64.2))); b.seq2([[SHRINK.swap,'shrunk_out'],[61.7,'idle_look',1.3,1.2],[62.65,'greet'],[63.85,'play'],[65.85,'demonstrate']], t, .14); }
    // ===================================================================
    BK.gaze(b, P.g.position.clone().add(V3(0,1.3,0)), t > 2.7 && t < 2.95 || t > 65.9 ? 1 : 0); BK.life(b, t, 7);
    // colours of the sacs
    BK.dye(b, L.empty, t < GROW.swap ? .12 + .8*cl(n/8) + .35*seg(t,GROW.t0,GROW.swap) : .1 + .3*(1-seg(t,60.3,61.8)), t < GROW.swap ? L.gel : L.berry, t < GROW.swap ? cl(n/5) : 1-seg(t,60.4,61.8));
    const ic = t < 21.2 ? ['#9a6bd0',L.gel,.6*(1-seg(t,12,13.4)),.4+.5*(1-seg(t,11.6,13))] : t < 48.9 ? ['#9a6bd0',L.shelf,seg(t,21.2,22.2),.35+.35*seg(t,26,27)+.1*Math.sin(t*3)] : t < 51.8 ? [L.shelf,'#9a6bd0',seg(t,48.9,49.6),.4] : ['#9a6bd0',L.berry,seg(t,51.8,52.7),.5*(1-.5*gone)]; let dayK = 0; DAYS.concat(DAYS2).forEach(d => { if (t > d) dayK = Math.max(dayK, Math.exp(-(t-d)*6)); }); BK.dye(I, ic[0], ic[3] + .3*dayK, ic[1], ic[2]);
    if (t < GROW.t0 && n) BK.fizz(X, b, 'bb', .7 + n*.08); if (big && t < SHRINK.t0 && !(t > 32.8 && t < 44)) X.pour('ib', 6, n => X.emit('bubble_pop', MO, {n, r:.4, v:[0,.5,0], sp:.3, size:.18, life:.6, add:false})); if (t > 22 && t < 26.4) X.pour('iv', 10, n => X.emit('glow', belly, {n, r:1.35, shell:true, v:[0,.2,0], sp:.1, size:.16, life:.7, col:'#c8fff4'}));
    { const q = (t - GROW.swap - .46)/.8; X.ring1.visible = q > 0 && q < 1; X.ring1.position.set(0,.06,0); X.ring1.scale.setScalar(1.5+5*Math.sqrt(cl(q))); X.ring1.material.opacity = .6*(1-cl(q)); }
    const fd = V3(Math.sin(IY),0,Math.cos(IY)); X.glow.color.set(t < GROW.end ? L.gel : t > SHRINK.swap ? '#ffd2b0' : I.lc || L.gel); X.glow.position.copy(fd).multiplyScalar(2.3).setY(t < GROW.swap ? 1.2 : 1.6); X.glow.intensity = t < GROW.end ? .06 + .3*cl(n/8) : t < 55 ? .26 + .2*dayK : t < SHRINK.swap ? .26 - .12*gone : .32*seg(t,60.4,61.2); if (t > 26 && t < 30){ X.glo2.position.copy(G.g.position).add(V3(-.6,-1.4,1.6)); X.glo2.intensity = .7*win(26.2,26.8,28.8,29.2); } else { X.glo2.position.copy(rim).add(V3(0,.5,0)); X.glo2.intensity = big ? .5*win(POUR.at[pi]+1.1,POUR.at[pi]+1.3,POUR.at[pi]+2.5,POUR.at[pi]+3.2) : 0; }
    X.mo = MO; X.bl = belly; X.bh = BK.top(b, 1.12); X.bm = BK.top(b, .75); X.p = P.g.position.clone().add(V3(0,1.2,0)); X.r1 = BK.top(R[1], .75); X.r0 = BK.top(R[0], .75); X.fc = big && I.ready ? I.wpos('eye_right').add(I.wpos('eye_left', V3())).multiplyScalar(.5).add(fd.clone().multiplyScalar(.1)) : V3(0,2.05,1.35); X.sp = spout; X.lid = rim; X.rb = BK.top(RB, .8); X.way = way; X.ip = way(cl((pt-.95)/.62)); },
  shots:[
    [0, {on:X => X.bh.clone().lerp(X.p, .12).add(V3(0,-.25,0)), a:[-34,5,3.1], b:[-18,2,2.2], fov:42, follow:4}],
    [2.75, {on:X => X.bm.clone().lerp(X.p, .32), a:[96,10,3.8], b:[80,6,3.8], fov:46}],
    [5.5, {on:X => X.bm.clone().add(V3(0,.15,0)), a:[16,-3,3], b:[4,-7,4], fov:48}],
    [8.75, {on:X => V3(.05, lerp(1.4,1.65,seg(X.t,11.5,12)), .1), at:(X, t, u) => { const d = lerp(lerp(5.2,4.5,seg(t,8.8,11.4)), 6.5, seg(t,11.55,12)), a = lerp(-.3,-.06,u); return V3(Math.sin(a)*d, lerp(.95,.7,u), Math.cos(a)*d); }, fov:52, hand:2, follow:9}],
    [12.45, {on:X => X.fc.clone().add(V3(0,.1,0)), a:[-22,-2,3.1], b:[-8,0,2.7], fov:46, focus:X => X.fc, follow:9}],
    [13.6, {on:X => V3(.1,1.55,0), a:[-22,-5,6.6], b:[-6,-3,7], fov:50, hand:2}],
    [15.5, {on:X => X.fc.clone().add(V3(.35,-.15,0)), a:[55,3,5.6], b:[50,1,4.9], fov:42, focus:X => X.fc}],
    [17.1, {on:X => X.fc.clone().lerp(X.p, .42), a:[-34,0,4.4], b:[-26,2,4.1], fov:48, focus:X => X.fc}],
    [19.9, {on:X => X.mo.clone().lerp(X.p, .25).add(V3(0,-.2,0)), a:[-4,10,5.3], b:[4,5,4.9], fov:48}],
    [22.1, {on:X => X.fc.clone().lerp(X.bl, .4), a:[-16,0,4.2], b:[44,5,3.9], fov:48, focus:X => X.fc}],
    [26.35, {on:X => V3(lerp(-.1,.35,seg(X.t,27,28.4)),3.55,.5), at:(X, t, u) => V3(lerp(-1.7,-1.1,u), .5, lerp(4.7,4.5,u)), fov:70, focus:X => X.fc, dof:.5}],
    [29.1, {on:X => X.r1.clone().add(V3(0,.05,0)), a:[118,5,2.3], b:[134,9,2.5], fov:44}],
    [31.1, {on:X => V3(0,1.3,1.6), a:[34,13,7.2], b:[20,6,6.4], fov:50}],
    [33.78, {on:X => X.sp.clone().add(V3(.1,-.02,-.1)), a:[22,10,2.5], b:[14,2,2.2], fov:46, focus:X => X.sp, follow:14}],
    [34.42, {on:X => X.lid.clone().add(V3(.12,-.2,-.1)), a:[72,3,2.3], b:[84,6,2.2], fov:46, focus:X => X.lid, follow:14}],
    [36.05, {on:X => X.fc.clone().add(V3(.1,-.35,.5)), a:[-24,-5,4.6], b:[-16,-4,4.4], fov:48, focus:X => X.fc}],
    [37.8, {on:X => X.ip.clone().add(V3(0,-.05,0)), at:(X, t, u) => X.ip.clone().add(V3(lerp(-1.25,-1.5,u), lerp(.4,.2,u), lerp(.5,-.35,u))), fov:54, focus:X => X.ip, follow:30}],
    [38.5, {on:X => X.lid.clone().add(V3(0,-.12,0)), a:[-126,-2,2.2], b:[-140,3,2.3], fov:48, focus:X => X.lid, follow:14}],
    [39.5, {on:X => V3(.8,1.4,1.2), a:[-40,2,6.7], b:[-26,5,6.2], fov:50}],
    [41.95, {on:X => X.fc.clone().add(V3(.35,-.1,.35)), a:[4,-6,3], b:[-4,-3,2.9], fov:48, focus:X => X.fc}],
    [43.05, {on:X => V3(.2,1.2,1.9), a:[4,14,7.2], b:[-8,5,6.3], fov:50}],
    [45.6, {on:X => X.fc.clone().lerp(X.p, .22).add(V3(0,.2,0)), a:[-42,3,5.2], b:[-32,5,5], fov:48}],
    [48.15, {on:X => V3(1,1.3,1.8), a:[-62,6,5.2], b:[-46,4,5.4], fov:50}],
    [50.3, {on:X => X.mo.clone().lerp(X.p, .28).add(V3(0,-.2,0)), a:[-34,9,4.9], b:[-24,5,4.6], fov:48}],
    [52.5, {on:X => V3(-.3,1.6,.8), a:[-30,5,6.6], b:[-12,2,6.2], fov:48}],
    [54.85, {on:X => X.fc.clone().add(V3(0,.12,0)), a:[-4,-3,3.3], b:[4,-1,3], fov:46, focus:X => X.fc, follow:7}],
    [57.45, {on:X => V3(0, lerp(1.9,.66,seg(X.t,58.55,59.8)) + .32*seg(X.t,60.32,60.46), .1), at:(X, t, u) => { const d = lerp(6.6, 2.7, seg(t,58.6,59.9)), a = lerp(.3,.05,u); return V3(Math.sin(a)*d, lerp(1.3,.72,u), Math.cos(a)*d); }, fov:48, hand:2}],
    [60.66, {on:X => X.bh.clone().add(V3(0,-.22,.05)), a:[14,1,2], b:[4,5,1.75], fov:42, follow:9}],
    [61.75, {on:X => X.bm.clone().add(V3(-.3,-.02,.4)), a:[42,3,3.6], b:[24,9,5], fov:48}],
    [64.4, {on:X => X.bm.clone().add(V3(.2,.1,.3)), a:[2,2,3.9], b:[12,8,5.4], fov:48}]],
  caps:[[.6,'In a living domain, a Brewer will wake for Breath Gel.'],[3.6,'It swells with every one.'],[6.4,'Eight is too many.'],[9.1,''],[12.4,'An Ingestor.'],[13.9,'It is done with brewing.'],[15.7,'Too heavy for a lead, it stays where it grew.'],[17.8,'It turns most things down.'],[19.9,'Give it a seed, something the End grows.'],[22.4,'It makes one more each day,'],[25,'up to eight.'],[26.8,''],[29.3,'Keep your Brewers close.'],[31.3,'It tips up and pours what it grew'],[34.4,'into a Brewer beside it,'],[36.1,'then turns to the next,'],[39.6,'and the next.'],[43.1,'And they all brew at once.'],[45.7,'An empty hand takes the rest.'],[48.1,'Crouch, and it pours itself out, seed and all.'],[50.45,'Or give it a seed again.'],[52.7,'Every day, a little more.'],[54.95,'It lives on breath. If the dragon dies,'],[57.2,'the breath goes out of it.'],[60.3,'Two days on, it is a Brewer again.'],[65.4,'']],
  cues:[[1.55,X => { X.snd('end_brewer/ambient',1,1.2); X.b.jolt(.6); X.emit('bubble_pop', BK.top(X.b, 1.2), {n:6, r:.1, sp:.8, v:[0,.8,0], size:.13, life:.5, add:false}); }],
    ...GEL.map((q, i) => [q, X => { X.snd('end_brewer/drink',1,1.1 - i*.045); if (i > 2) X.snd('end_brewer/swell',.35+.06*i,1.5-i*.06); X.b.jolt(.7+i*.07); X.emit('dragon_breath', BK.top(X.b, .8), {n:8+i, r:.4, v:[0,.6,0], sp:.8, size:.3, life:.9, col:'#ff9ae8', op:.6}); if (i > 4) X.shake(.12*i-.4); }]),
    [GROW.t0+.07,X => X.snd('end_brewer/ambient',.8,1.7)],[GROW.t0+.38,X => X.snd('end_brewer/drink',1,.7)],...[.66,1.08,1.56].map((q, i) => [GROW.t0+q-.06, X => { X.snd('end_brewer/swell',.8+.1*i,1.25-.18*i); X.shake(.25+.2*i); for (const s of [-1,1]) BK.steam(X, BK.top(X.b, .95).add(V3(s*.75,0,-.3)), 4+2*i, .7+.15*i, {v:[s*1.6,1.1,-.2]}); X.emit('dragon_breath', BK.top(X.b, .75), {n:8+4*i, r:1, shell:true, v:[0,.6,0], sp:1.2, size:.32, life:.8, col:'#ff9ae8', op:.6}); }]),[GROW.t0+1.95,X => X.snd('end_brewer/brew',1,1.7)],
    [GROW.swap,X => { X.snd('end_brewer/bud',.6,.6); X.flash(V3(0,1.6,2.6),'#ffb6f2',.8,.35); X.emit('dragon_breath', V3(0,1.2,.5), {n:26, r:1.1, shell:true, v:[0,.5,0], sp:1.8, size:.5, life:.7, col:'#ff9ae8', op:.6}); BK.steam(X, V3(0,1.2,.7), 14, 1.8); }],
    [GROW.swap+.14,X => { X.snd('ingestor/grow',1,.9); X.snd('chime_crawler/burst',.6,.7); X.shake(1.2); X.emit('effect', V3(0,1.7,0), {n:30, r:1, shell:true, sp:5, v:[0,2.2,0], size:.4, life:1, g:3, col:BK.LQ.gel, add:false}); BK.steam(X, V3(0,3,0), 12, 1.6); }],
    [GROW.swap+.46,X => { X.snd('ingestor/step',1,.8); X.snd('vaulter/land',.8,.6); X.shake(1.4); X.emit('poof', V3(0,.15,1), {n:22, r:1.3, flat:true, v:[0,.3,0], sp:4.2, size:.5, life:.8, op:.7, add:false}); X.bits('end_stone', V3(0,.3,1.5), 14, {sp:5}); }],[GROW.swap+.68,X => { X.snd('ingestor/step',1,.7); X.shake(.9); X.emit('poof', V3(0,.15,-.9), {n:16, r:1.2, flat:true, v:[0,.3,0], sp:3.4, size:.45, life:.7, op:.6, add:false}); }],
    [GROW.swap+.92,X => X.snd('ingestor/gulp',.6,1.3)],[GROW.swap+1.55,X => { X.snd('ingestor/ambient',1,1.5); X.shake(.3); X.emit('dragon_breath', X.mo.clone().add(V3(0,.2,.2)), {n:14, r:.25, v:[0,1.6,.7], sp:.7, size:.42, life:1, grow:1, col:'#ff9ae8', op:.6}); BK.steam(X, X.mo.clone(), 6, .9); }],
    ...[[.56,.6],[1.18,1.1],[1.58,.5]].map(([q, k]) => [13.7+q, X => { X.snd('ingestor/step',.7+.3*k,1.05-.25*k); if (k > 1) X.snd('vaulter/land',.7,.6); X.shake(k); X.R.forEach(A => A.jolt(.8*k)); X.emit('poof', V3(0,.12,.4), {n:10+10*k|0, r:1.4, flat:true, v:[0,.25,0], sp:2+1.6*k, size:.4, life:.6, op:.6, add:false}); }]),[15.75,X => X.snd('ingestor/ambient',.9,.9)],
    [18.2,X => X.snd('vaulter/refuse',.8,.6)],[21.12,X => { X.snd('ingestor/gulp'); X.shake(.2); BK.splash(X, X.mo, BK.LQ.shelf, 16, 1.4); }],
    ...DAYS.map((q, i) => [q, X => { X.snd('ingestor/grow',.45,1.1+i*.07); X.I.jolt(.3); }]),[26.9,X => X.snd('breath_grazer/ambient',.8,1)],[28,X => X.snd('breath_grazer/exhale',.6,1)],
    [29.8,X => X.snd('end_brewer/ambient',.9,1.25)],[30.1,X => X.snd('end_brewer/ambient',.6,1.45)],[31.7,X => X.snd('ingestor/step',.6,1.05)],[32.3,X => X.snd('ingestor/step',.6,.95)],
    ...POUR.at.flatMap((a, i) => [[a+.2, X => X.snd('ingestor/ambient',.7,.85+i*.06)],[a+.58, X => X.snd('ingestor/give',1,.8+i*.04)],[a+.9, X => { X.snd('void_drifter/splash',.7,.8+i*.05); X.shake(.15); }],
      ...POUR.gulps.map((g, j) => [a+g, X => { X.snd('end_brewer/drink',.6+.08*j,1.3-.07*j+i*.04); BK.splash(X, X.lid, BK.LQ.shelf, 5, .8); }]),[a+2.44, X => X.snd('end_brewer/ambient',.8,1.6)],[a+2.75, X => X.snd('ingestor/gulp',.35,1.4)],[a+3.05, X => { X.snd('end_brewer/start',.8,1+i*.1); BK.steam(X, BK.top(X.R[i], 1.3), 7, .6); }]]),
    ...[36.25,36.6,40.15,40.5,44.1,44.6].map((q, i) => [q, X => { X.snd('ingestor/step',.6,1.05-(i%2)*.1); X.shake(.2); }]),[43.95,X => X.snd('end_brewer/ambient',.5,.9)],[44.3,X => X.snd('end_brewer/brew')],
    [46.45,X => X.snd('ingestor/give')],[47.5,X => X.emit('glow', BK.hand(X.P), {n:12, r:.3, shell:true, v:[0,.1,0], sp:.5, size:.13, life:.6, col:'#c8fff4'})],[48.2,X => [0,1,2].forEach(i => X.snd('end_brewer/ready',.5,1+i*.06))],
    [49,X => { X.snd('void_drifter/splash',1,.8); X.shake(.4); }],[49.4,X => { X.emit('effect', V3(1.1,.2,2.6), {n:26, r:.5, flat:true, v:[0,.5,0], sp:2.2, size:.3, life:.9, g:2, col:BK.LQ.shelf, add:false}); }],[51.72,X => { X.snd('ingestor/gulp',1,1.05); X.shake(.2); BK.splash(X, X.mo, BK.LQ.berry, 16, 1.4); }],
    ...DAYS2.map((q, i) => [q, X => { X.snd('ingestor/grow',.45,1.2+i*.08); X.I.jolt(.3); }]),
    [54.9,X => X.snd('cluster_dragon/roar',.6,.7)],[55.3,X => { X.snd('breath_grazer/ambient',.7,.8); X.shake(.5); }],[56.1,X => X.snd('ingestor/ambient',.8,1.3)],[SHRINK.t0+.05,X => X.snd('ingestor/ambient',1,.6)],
    ...SHRINK.blows.map((q, i) => [SHRINK.t0+q, X => { const m = X.mo.clone(); X.snd('breath_grazer/exhale',1,.8+i*.15); X.snd('end_brewer/give',.6,.9+i*.1); X.shake(.5); X.emit('dragon_breath', m, {n:16, r:.3, v:[0,5.4,0], sp:1.8, drag:1.6, size:.55, life:1.1, grow:1, col:'#d884d0', op:.32}); X.emit('cloud', m, {n:14, r:.25, v:[0,4.6,0], sp:1.4, drag:1.8, size:.45, life:1.2, grow:1.4, op:.5, add:false}); }]),
    [SHRINK.t0+1.66,X => X.snd('end_brewer/swell',.8,.8)],...[1.72,1.91,2.1,2.29].map((q, i) => [SHRINK.t0+q, X => { X.snd('end_brewer/give',.5,.8+i*.12); X.emit('poof', V3([-.6,.6,.6,-.6][i],.12,[.6,-.6,.6,-.6][i]), {n:5, r:.2, flat:true, v:[0,.2,0], sp:.9, size:.26, life:.5, op:.6, add:false}); }]),[SHRINK.t0+2.45,X => X.snd('end_brewer/brew',.7,1.7)],
    [SHRINK.swap,X => { X.snd('end_brewer/swell',.5,1.6); X.emit('dragon_breath', V3(0,.45,.1), {n:18, r:.55, shell:true, v:[0,.3,0], sp:1.3, size:.34, life:.45, col:'#e0a0ff', op:.55}); BK.steam(X, V3(0,.4,-.35), 6, .7, {life:.45}); }],[SHRINK.swap+.27,X => { X.snd('end_brewer/bud',1,1.1); BK.splash(X, V3(0,.8,0), BK.LQ.bud, 14, 1.1); X.flash(V3(.4,1,1.6),'#d8c8ff',.5,.35); }],[SHRINK.swap+.56,X => { X.snd('chime_crawler/step',.8,1.4); X.shake(.35); X.emit('poof', V3(0,.08,0), {n:12, r:.3, flat:true, v:[0,.2,0], sp:1.4, size:.24, life:.5, op:.6, add:false}); }],[SHRINK.swap+1,X => X.snd('end_brewer/ambient',.9,1.6)],
    [62.65,X => X.snd('end_brewer/ambient',.9,1.2)],[63.1,X => X.snd('end_brewer/ambient',.6,1.4)],...[.5,.88,1.5].map((q, i) => [63.85+q, X => { X.snd('chime_crawler/step',.6,1.5-(i > 1 ? .2 : 0)); X.emit('poof', V3(0,.06,0), {n:4+3*i, r:.2, flat:true, v:[0,.2,0], sp:.8, size:.2, life:.45, op:.5, add:false}); }]),[65.4,X => { X.snd('end_brewer/ready',.8); X.emit('heart', BK.top(X.b, 1.45), {n:4, r:.35, v:[0,.45,0], sp:.2, size:.3, life:1.1, add:false}); }]]}, 50.3, 15.6, CULTURE));

// ---------- Scutter ----------
trailer('scutter', {...WASTE, title:'Scutter', dur:28, still:15.4, haze:'#2f6f78', key:.62, keyCol:'#ffe8cc', keyAt:[-4,9,9], amb:.36, rim:.6, fill:.5, rimCol:'#8fd8ff', bloom:.8, slow:[[7.72,7.98,.35]],
  set(X){
    SET.isle(X, 17, {hill:2.6, flat:11, deep:9, top:n => n < .2 ? 'worn_end_stone' : n > .97 ? 'pebbled_loam' : 'end_stone'}); SET.far(X, [[-36,4,-40,9],[34,-6,-46,10],[40,6,10,8]]);
    for (const [x,z,h] of [[-8,-7,3],[-7,-8,2],[-9,-7,1],[4,-9,4],[5,-9,2],[4,-10,2]]) SET.spike(X, x, X.floor(x,z)+1, z, h, hn(x,z,2) > .5 ? 'worn_end_stone' : 'end_stone', true);
    // the rock the ball finds, and stones for the lens to hide behind
    for (const [x,y,z] of [[10,1,-2],[10,1,-3],[11,1,-2],[11,2,-2],[11,1,-3],[11,1,-1]]) X.put(x, y, z, y > 1 ? 'worn_end_stone' : 'end_stone'); X.put(9,1,-3,'end_stone_slab'); X.put(12,1,-1,'end_stone_slab'); X.put(-3,1,4,'worn_end_stone'); X.put(-4,1,4,'end_stone_slab');
    // moss in one soft patch, and bare worn stone beside it
    for (let a=-2;a<=2;a++) for (let b=-2;b<=2;b++){ const d = Math.hypot(a,b), n = hn(a,b,6); if (d < 1.7 + n*.6) X.put(9+a, 0, 3+b, 'breath_moss'); else if (d < 2.9 && n > .5) X.put(9+a, 1, 3+b, 'breath_moss_carpet'); }
    for (const [x,z] of [[11,4],[10,5],[8,5]]) X.put(x,1,z,'breathbloom'); for (const [x,z] of [[5,3],[5,4],[6,3],[6,4],[6,5],[5,5]]) X.put(x,0,z,'worn_end_stone');
    SET.chorus(X, -5, -4, .9); SET.chorus(X, 13, 5, .9);
    X.S = X.mob('scutter', {s:1.2}); X.o = [X.mob('scutter', {s:1.05}), X.mob('scutter', {s:.72})]; X.P = X.player(); X.f = X.P.hold('chorus', .032); X.bite = item(X, 'chorus', .032); X.g = [item(X, 'driftberries', .028), item(X, 'pearl', .028)];
    const b = X.P.parts, r0 = Object.fromEntries(Object.keys(b).map(n => [n, b[n].position.clone()]));
    X.crouch = k => { for (const n in b) b[n].position.copy(r0[n]); b.body.rotation.x = .5*k; b.body.position.y -= .2*k; b.head.position.y -= .26*k; if (b.hat) b.hat.position.y -= .26*k; b.right_arm.position.y -= .2*k; b.left_arm.position.y -= .2*k; b.right_leg.position.z -= .25*k; b.left_leg.position.z -= .25*k; b.left_arm.rotation.x += .4*k; };
    X.hand = () => { X.P.g.updateMatrixWorld(true); return b.right_arm.localToWorld(V3(0,-.66,.2)); };
    X.head = (K, t, y) => { const v = line(K, t+.06).sub(line(K, t-.06)); return Math.hypot(v.x, v.z) > .012 ? Math.atan2(v.x, v.z) : y; }; },
  upd(t, X){
    const S = X.S, P = X.P, [a, b] = X.o, H = Math.PI/2;
    // the leader: in from the left, away, hit, a ball, a friend
    const K = t < 6.2 ? [[0,-4.6,0,.9],[3.4,.2,0,.6],[6.2,.2,0,.6]] : t < 16.8 ? [[6.2,.2,0,.6],[6.35,.2,0,.6],[6.9,1.6,0,.9],[7.75,4.6,0,.9],[8.1,5.7,0,.5],[9.25,9.1,0,-1.5],[9.6,8.5,0,-.9],[10.3,7.5,0,0],[10.7,7.3,0,.1],[14.3,7.3,0,.1],[15,6.95,0,.45],[16.8,6.95,0,.45]] : [[16.8,6.95,0,.45],[17.9,8.1,0,2.1],[19.9,8.1,0,2.1],[21,6.3,0,3.2],[23.1,6.3,0,3.2],[23.8,6.3,0,3.2]];
    let p = line(K, t), y = t < 6.2 ? X.head(K, t, H) : t < 7.8 ? X.head(K, t, H-.1) : t < 9.25 ? X.head(K, t, 2.4) : t < 10.7 ? 2.35 : t < 13.35 ? 2.35 : t < 16.7 ? -.8 : t < 17.9 ? -.8 + 1.35*seg(t,16.7,17.3) : t < 19.9 ? .55 : t < 21 ? X.head(K, t, -1) : -.75;
    if (t > 23.6){ const W = [[23.6,-1,0,-2.95],[28,5.1,0,-1.05]]; p = line(W, t); y = X.head(W, t, H); }
    if (t > 7.72 && t < 8.35) p.y = .75*Math.sin(Math.PI*cl((t-7.72)/.6)); if (t > 9.25 && t < 9.65) p.y = .34*Math.sin(Math.PI*(t-9.25)/.4); if (t > 10.7 && t < 11.2) p.x += Math.sin((t-10.7)*20)*.03*(11.2-t)*2;
    S.at(p, y); S.seq2([[0,'walk',1.05],[3.3,'idle_sniff',1.1],[5.1,'idle',.4],[6.3,'run',1.35],[7.7,'curl_in',2.4],[7.92,'curled_roll',1.5],[9.25,'curled_roll',.8],[10.2,'curled',.9],[11.75,'uncurl',.95],[12.7,'curl_in',2.8],[12.88,'curled'],[13.6,'uncurl',.8],[14.6,'idle_sniff',1.2],[15.2,'eat'],[16.7,'walk',1.3],[17.9,'forage'],[19.9,'walk',1.5],[21,'forage'],[23.05,'idle_ripple'],[23.6,'walk',1.05]], t, .14); S.hurt(t > 7.7 && t < 8 ? 1 : 0);
    // the other two: a stroll, a scatter, and back for the parade
    const ka = t < 23.6 ? [[0,-6.3,0,.5],[3.8,-1.7,0,-1.1],[6.2,-1.7,0,-1.1],[6.35,-1.7,0,-1.1],[8,1.4,0,-5.6]] : [[23.6,-2.7,0,-3.4],[28,3.4,0,-1.5]], kb = t < 23.6 ? [[0,-8,0,1.2],[1.6,-5.8,0,1.3],[2.3,-5.4,0,1.2],[3.9,-1.3,0,2],[6.2,-1.3,0,2],[6.3,-1.3,0,2],[7.8,-4.4,0,5.4]] : [[23.6,-4.4,0,-3.6],[25.6,-2.5,0,-3.4],[26.3,-1.6,0,-3.1],[28,1.9,0,-1.9]];
    a.at(line(ka, t), X.head(ka, t, t < 23 ? 1.2 : H)); a.seq2([[0,'walk',1.05],[3.8,'idle_groom'],[5.3,'idle',.5],[6.3,'run',1.6],[8.2,'idle_ripple'],[23.6,'walk',1.2]], t, .15);
    b.at(line(kb, t), X.head(kb, t, t < 23 ? .9 : H)); b.seq2([[0,'walk',1.7],[1.6,'idle_ripple'],[2.3,'run',1.5],[3.9,'idle_sniff',1.3,1],[5.2,'idle',.5],[6.25,'run',1.9],[8,'curled'],[23.6,'walk',1.8],[24.9,'idle_ripple'],[25.6,'run',1.4],[26.6,'walk',2]], t, .15); if (t > 25.55 && t < 25.9) b.g.position.y = .2*Math.sin(Math.PI*(t-25.55)/.35);
    // the player: too eager, then sorry, then kind
    const cr = seg(t,11.55,12.05), k = t < 6.3 ? [[4.1,-7,0,-1.9],[5.5,-3.1,0,-.4],[6.2,-2.9,0,-.3],[6.3,-2.9,0,-.3]] : t < 23.6 ? [[6.3,-2.9,0,-.3],[7.62,3.2,0,.75],[8,3.6,0,.8],[9.4,3.7,0,.8],[11,6,0,1.35],[11.2,6,0,1.35],[16.8,6,0,1.35],[18.2,6.6,0,1.5],[19.9,6.6,0,1.5],[20.9,5,0,1.6],[23.6,5,0,1.6]] : [[23.6,.8,0,-2.6],[28,7,0,-.5]];
    P.g.visible = t > 4; P.path(k, t); if (t > 8 && t < 9.2 || t > 11 && t < 16.9 || t > 18 && t < 19.9 || t > 20.7 && t < 23.6) P.g.rotation.y = yaw(P.g.position, p); if (t < 6.3 && t > 5.4 || t >= 6.3 && t < 6.5) P.g.rotation.y = H-.2;
    P.look(at(S, .3)); if (t < 5.3) P.look(at(a, .2)); if (t > 23.6) P.look(at(S, .2), .7); X.crouch(t < 23.6 ? Math.max(cr, .9*seg(t,7.1,7.5)*(1-seg(t,7.95,8.3))) : 1); if (t > 11.6) P.g.position.y = 0;
    P.swing(t, 7.52, 1.3); const of = seg(t,13.1,13.5)*(1-seg(t,16.2,16.8)); if (of > 0) P.arm((.8 - .2*seg(t,14.7,15.1))*of + Math.sin(t*2)*.03*of); if (t > 12.68 && t < 13.2) P.parts.head.rotation.x -= .6*Math.sin(Math.PI*(t-12.68)/.52); if (t > 23.6){ P.arm(1.2 + Math.sin(t*9)*.05, .35); }
    if (t > 22.72 && t < 23.4) P.parts.head.rotation.x -= .55*Math.sin(Math.PI*cl((t-22.72)/.6)); const bu = cl((t-15.2)/.3); X.bite.visible = t > 15.2 && t < 16.3; if (X.bite.visible){ if (bu < 1 && !X.b0) X.b0 = X.hand(); X.bite.position.copy(arc(X.b0 || X.hand(), S.ready ? S.wpos('head').add(V3(-.28,.0,.28)) : p, bu, .1)); X.bite.rotation.set(0, .8, bu*1.4); X.bite.scale.setScalar(1 - .3*(Math.floor(cl((t-15.5)/.8)*3))); } else X.b0 = null; X.f.visible = t > 13 && t < 15.2 || t > 23.6;
    // what it turns up: berries out of moss, a pearl out of worn stone (off his nose, too)
    const [g, o] = X.g; g.visible = t > 19 && t < 23.6; const u = cl((t-19)/.7); g.position.copy(arc(V3(8.3,.1,2.5), V3(8.9,.24,3.3), u, .95)); g.rotation.set(0, t*1.7, 0); o.visible = t > 22.4 && t < 23.6; const nose = V3(5.3,1.42,1.95), u1 = cl((t-22.4)/.34), u2 = cl((t-22.74)/.55); o.position.copy(u2 > 0 ? arc(nose, V3(5.7,.26,2.7), u2, .35) : arc(V3(5.95,.15,3.55), nose, u1, .5)); o.rotation.set(t*7, t*4, 0);
    for (const [t0, x, z, bk] of [[18.2,8.45,2.6,'breath_moss'],[21.3,6,3.5,'worn_end_stone']]) if (t > t0 && t < t0+1.5) X.pour('d'+t0, 26, n => { for (let i=0;i<n;i++) X.bits(bk, V3(x, .12, z), 1, {sp:3.2, up:3.4}); });
    if (t > 8 && t < 9.2) X.pour('du', 26, n => X.emit('poof', p.clone().add(V3(0,.06,0)), {n, r:.15, sp:.4, v:[0,.3,0], size:.16, life:.6, add:false, op:.5, col:'#d9d2a8'}));
    X.s0 = at(S, .28); X.hd = S.ready ? S.wpos('head') : X.s0; X.p = P.g.position.clone(); },
  shots:[
    // the procession, from behind a stone at antenna height
    [0, {on:X => X.s0.clone().add(V3(.1,.08,0)), a:[0,5,3], at:(X,t,u) => V3(-1.9+3.1*u, .36, 2.9-.75*u), fov:42, fov2:36, follow:9, dof:1.1}],
    // its face; then what is behind it
    [3.5, {on:(X,t) => V3(.95,.36,.7).lerp(V3(.5,.42,.4), seg(t,5,5.6)), a:[0,5,3], at:(X,t,u) => V3(2.5-.12*u, .4, 1.5-.2*u), fov:33, dof:1.5, focus:(X,t) => X.hd.clone().lerp(X.p.clone().add(V3(0,.2,0)), seg(t,4.7,5)*(1-seg(t,5.6,5.8)))}],
    [6.2, {on:X => X.s0.clone().lerp(X.p, .3).add(V3(0,.3,0)), a:[0,5,3], at:(X,t,u) => V3(5.6+.7*u, 1.5-.7*u, 4.4-.4*u), fov:44, follow:9, hand:2}],
    // riding along behind the ball
    [8, {on:X => X.s0.clone().add(V3(.5,0,-.4)), a:[0,5,3], at:(X,t,u) => line([[8,3.4,.8,2],[9.25,7.2,.5,.5],[10.6,7.5,.55,2.1]], t), fov:44, follow:14, hand:2.5}],
    // nothing. nothing. a face.
    [10.6, {on:(X,t) => V3(7.1,.3,.2).lerp(V3(6.8,.55,.55), seg(t,11.5,12.1)), a:[0,5,3], at:(X,t,u) => V3(9.25-.15*u, .32, -1.4), fov:40, dof:.8, hand:.4, focus:X => X.s0}],
    [13.35, {on:(X,t) => V3(6.75,.62,.75), a:[34,7,2.8], b:[52,5,2.4], fov:40, follow:4, dof:.9, focus:X => X.hd.clone().add(V3(0,.1,.1))}],
    // the dig, from the wrong end of it
    [17.5, {on:X => X.hd.clone().add(V3(0,.15,-.1)), a:[0,5,3], at:(X,t,u) => V3(9.5-.2*u, .3, 4.3-.2*u), fov:36, follow:5, dof:1.3}],
    [19.85, {on:X => V3(5.75,.72,2.6), a:[84,10,3.8], b:[62,6,3.1], fov:42, dof:.9}],
    [23.6, {on:(X,t) => X.s0.clone().add(V3(.35+.55*seg(t,25,27),.42,0)), a:[0,5,3], at:(X,t,u) => V3(X.s0.x+2.0-.7*u, .36+.8*u*u, X.s0.z+2.9+1.5*u), fov:46, follow:7}]],
  caps:[[.6,'Small, plated, and shy.'],[5.2,''],[6.3,'It runs from anyone standing tall.'],[7.9,'Hurt, it rolls.'],[10.4,''],[13.2,'So crouch, and offer a Chorus Fruit.'],[17.4,'For five minutes it digs for you.'],[20.6,'Worn stone hides the pearls.'],[23.8,'Keep a fruit in hand, and you have company.'],[27.2,'']],
  cues:[[.5,X => X.snd('scutter/ambient')],[1.2,X => X.snd('scutter/step',.7)],[2.4,X => X.snd('scutter/step',.7,1.2)],[3.9,X => X.snd('scutter/ambient',.8,1.15)],[4.75,X => X.emit('poof', X.p, {n:5, r:.2, flat:true, sp:.7, v:[0,.2,0], size:.16, life:.5, add:false, op:.5})],[5.4,X => X.emit('poof', X.p, {n:5, r:.2, flat:true, sp:.7, v:[0,.2,0], size:.16, life:.5, add:false, op:.5})],[6.35,X => { X.snd('scutter/ambient',1,1.5); X.bits('end_stone', V3(.2,.1,.6), 5, {sp:2}); X.bits('end_stone', V3(-1.7,.1,-1.1), 4, {sp:2}); }],[6.7,X => X.snd('scutter/step',1,1.4)],[7.1,X => X.snd('scutter/step',1,1.4)],[7.7,X => { X.snd('scutter/curl'); X.shake(.5); X.emit('crit', X.s0, {n:9, sp:2.2, v:[0,1,0], size:.18, life:.45, g:5}); }],[8.33,X => { X.shake(.25); X.emit('poof', X.s0, {n:6, r:.2, flat:true, sp:.9, v:[0,.2,0], size:.18, life:.5, add:false, op:.6}); }],
    [9.25,X => { X.snd('scutter/curl',1,.75); X.shake(.7); X.bits('end_stone', V3(9.5,.4,-1.8), 10, {sp:2.6}); X.emit('crit', V3(9.4,.4,-1.7), {n:7, sp:1.8, v:[0,.8,0], size:.18, life:.4, g:4}); }],[12.2,X => X.snd('scutter/ambient',.5,1.4)],[12.7,X => X.snd('scutter/curl',.9,1.3)],[14.6,X => X.snd('scutter/ambient',.8,1.1)],[15.5,X => X.snd('scutter/step',.6,.8)],[15.75,X => X.emit('portal', X.hd.clone().add(V3(-.2,0,.2)), {n:6, r:.1, sp:.7, v:[0,.4,0], size:.1, life:.4, col:'#c79aff', add:false, g:3})],[16.3,X => { X.snd('scutter/ambient',1,1.3); X.emit('happy_villager', X.s0, {n:7, r:.5, v:[0,.5,0], sp:.3, size:.16, life:1}); }],[18.2,X => X.snd('scutter/dig')],[18.9,X => X.snd('scutter/dig',1,1.1)],[21.3,X => X.snd('scutter/dig',1,.95)],[22.0,X => X.snd('scutter/dig',1,1.1)],[22.74,X => X.emit('crit', V3(5.4,1.45,2.05), {n:5, sp:1.2, v:[0,.4,0], size:.14, life:.35, g:4})],[24.2,X => X.snd('scutter/step',.6)],[25.55,X => X.snd('scutter/ambient',1,1.5)],[26.6,X => X.snd('scutter/step',.6,1.2)]]});

// ---------- the Peeled ----------
trailer('peeled', {...WASTE, title:'The Peeled', dur:28, still:7.9, biome:'first_margin', haze:'#2e6a80', hazeK:.55, top:'#081420', key:.22, keyCol:'#dfe8ff', amb:.3, rim:.95, fill:.55, rimCol:'#9fd0ff', shadow:15, slow:[[9.86,10.2,.3],[21.0,21.3,.4]],
  set(X){ FIRST.isle(X, 20, 14); FIRST.well(X, 5, -4, {cols:[[5,-4,4],[-5,-4,3],[5,4,4]]}); X.put(-9,1,3,'end_stone_bricks'); X.put(-9,2,3,'cracked_end_stone_bricks'); X.put(-10,1,3,'cracked_end_stone_bricks'); X.put(-6,1,-6,'end_stone'); X.put(-6,2,-6,'bone_block'); SET.chorus(X, -14, 2, 1); SET.chorus(X, -7, -14, 1);
    X.D = X.mob('peeled'); X.D.still = true; X.F = X.mob('the-first@wayfinder'); X.P = X.player(); X.P.g.rotation.order = 'YXZ'; X.rope = [0,1,2,3,4,5].map(() => { const b = X.beam('#c8a878', .04); b.material.blending = TH.NormalBlending; return b; }); X.glow = X.lamp(V3(), '#c79aff', .15, 8); X.up = X.shaft(V3(5,-.4,-4), V3(5,9,-4), 2.8, '#8ff0e6', 0); },
  upd(t, X){
    const D = X.D, F = X.F, P = X.P, S = FIRST, W0 = V3(5,0,-4), k1 = [[0,-8.4,0,-2.4],[3.6,-2.6,0,.4]], k2 = [[8.35,-2.6,0,.4],[9.45,.6,0,4.6]], k3 = [[13.3,.6,0,4.6],[17.9,4.6,0,-1.1]], dp = t < 8 ? kf(k1,t) : t < 13 ? kf(k2,t) : kf(k3,t);
    // the player: comes over the rise, meets its eyes, can't look away; is thrown; gets up with a lead in hand
    const p1 = [[0,3.6,0,10],[3.4,1.3,0,5.4],[8.3,1.3,0,5.4],[9.2,1.6,0,6]], p2 = [[13.1,3.9,0,8.4],[17.8,8.2,0,-.9],[28,8.2,0,-.9]], air = seg(t,9.92,10.55); if (t < 9.9) P.path(p1, t); else if (t < 13.1){ P.path([[9.9,1.6,0,6],[10.55,3.7,0,8.2],[11.9,3.9,0,8.4],[13.1,3.9,0,8.4]], t); P.g.position.y = Math.sin(cl((t-9.92)/.6)*Math.PI)*.9; } else P.path(p2, t);
    const vic = t < 13.1 || t > 17.7; if (vic && t > 3.2) P.face(t < 20.4 ? dp : W0); if (t > 9.92 && t < 12){ const lie = seg(t,9.95,10.5)*(1-seg(t,11.2,11.9)); P.g.rotation.x = -1.2*lie; if (t > 10.5) P.g.position.y = .18*lie; P.parts.right_arm.rotation.x = -1.6*lie; P.parts.left_arm.rotation.x = -1.3*lie; P.parts.right_leg.rotation.x = -.5*lie; } else P.g.rotation.x = 0;
    P.look(t > 13.1 && t < 17.7 && Math.sin(t*1.9) < 0 ? W0 : t > 20.4 ? V3(5,2+seg(t,20.6,22.6),-4) : at(D,2.6)); P.hurt(t > 9.92 && t < 10.4 ? 1 : 0); if (t > 9.3 && t < 9.92){ const q = seg(t,9.3,9.6); P.parts.right_arm.rotation.set(-1.9*q,0,-.5*q); P.parts.left_arm.rotation.set(-1.7*q,0,.5*q); } if (t > 12.2 && t < 13.2) P.arm(2.3*(1-seg(t,12.5,12.8))); if (t > 13.1 && t < 19.2) P.parts.right_arm.rotation.x = -.7;
    // it: walks as if it had learned how; picks itself apart; feels the look; gives it back
    const yd = S.turn([[0,S.way(k1[0],k1[1])],[8.2,yaw(V3(-2.6,0,.4),V3(1.3,0,5.4)),.5],[12.9,yaw(V3(.6,0,4.6),V3(3.9,0,8.4)),.6],[13.9,S.way(k3[0],k3[1]),.8],[18.6,yaw(V3(4.6,0,-1.1),W0),.8]], t), sk = seg(t,18.5,21); D.at(dp, yd); if (t > 18.4){ D.g.position.z = lerp(-1.1,-2.5,seg(t,18.4,19.6)); D.g.position.x = lerp(4.6,5,seg(t,18.4,19.6)); D.g.position.y = .5*seg(t,18.7,19)*(1-seg(t,19.3,19.7)); }
    D.seq2([S.step(0,'walk',k1,t,2.43),[3.6,'idle_pick',1.4,2.2],[5.6,'idle_twitch',1.2,1],[7.55,'provoked'],S.step(8.35,'run',k2,t,6.4),[9.32,'swipe_windup'],[9.77,'swipe'],[10.45,'idle_look',1.3,1],[12.75,'stretch_glimpse'],S.step(13.3,'led',k3,t,1.25),[17.9,'idle_twitch'],[18.5,'step_in']], t, t > 9 && t < 10 ? .1 : .22); D.g.visible = t < 21.3;
    // its head: hanging off to one side, then round to the lens in three jerks, and there it stays
    const hb = D.bone('head'); if (hb && t > 5.1 && t < 8.35){ const j = .3*seg(t,5.95,6.03)+.32*seg(t,6.45,6.53)+.38*seg(t,6.95,7.05), e = V3(1.3,1.62,5.4), a = yaw(dp, e)-yd, q = seg(t,5.1,5.5)*(1-seg(t,8,8.35)); hb.rotation.y += q*lerp(.75, a, j); hb.rotation.z += q*(.55*(1-j) - .28*seg(t,7,7.5)); hb.rotation.x += q*(.35*(1-j)+.04*Math.sin(t*37)*seg(t,7.1,7.5)); }
    const F0 = V3(5,0,-2.7), up = seg(t,22.6,24.1); F.g.visible = t > 22.6; F.at(V3(5,lerp(-3.6,.5,up),lerp(-3.4,-1.95,seg(t,24.1,25))), S.turn([[0,.1],[26.4,yaw(F0,V3(8.2,0,-.9)),1]], t)); if (t > 24.6) F.g.position.y = lerp(.5,0,seg(t,24.7,25)); if (t > 24.6) F.g.position.z = lerp(-1.95,-1.2,seg(t,24.6,25.2)); F.seq2([[0,'phase_in'],[22.6,'phase_in'],[23.2,'idle_shift'],[24.9,'idle_shift',1,1],[26.6,'idle_wayfinder_lantern',1,1]], t, .5);
    // the lead: thrown, caught, and slack between them
    const hnd = P.parts.right_arm.localToWorld(V3(0,-.7,.1)), nk = D.wpos('neck').clone(), fl = seg(t,12.55,12.85), tip = fl < 1 ? hnd.clone().lerp(nk, fl).add(V3(0,Math.sin(fl*Math.PI)*.8,0)) : nk, sag = fl < 1 ? .1 : .5+.12*Math.sin(t*5), rp = u => hnd.clone().lerp(tip, u).add(V3(0,-Math.sin(u*Math.PI)*sag,0)); X.rope.forEach((b, i) => { b.visible = false; if (t > 12.55 && t < 18.7) b.set(rp(i/6), rp((i+1)/6), 1); });
    // bits of it come away; the well takes it, and burns twice as bright
    if (t < 20) X.pour('p', t > 7 && t < 10 ? 16 : 6, n => X.emit('portal', at(D,.4+Math.random()*2.2), {n, r:.5, v:[0,-.35,0], sp:.3, size:.15, life:.9})); const e = seg(t,20.6,21.1), f2 = e*(1-.35*seg(t,25,28)), pre = seg(t,18.6,20.6)*.35; X.wl.intensity = .2+.06*Math.sin(t*1.7)+.4*pre+.75*f2; X.up.set(V3(5,-.4,-4), V3(5,5+6*f2,-4), .34*Math.max(f2,pre)); X.pour('w', 6+20*pre+64*f2, n => X.emit('reverse_portal', V3(5,-.3,-4), {n, r:1.2, flat:true, v:[0,.7+4*f2,0], sp:.35, size:.2, life:1.5, col:'#a8fff2'}));
    if (t > 23 && t < 24.8) X.pour('dr', 20, n => X.emit('dripping_water', at(F,1+Math.random()*2.5), {n, r:.35, v:[0,-.4,0], sp:.2, g:5, size:.12, life:.6, col:'#7fe6e0'}));
    X.d = at(D,1.8); X.hd = D.wpos('head').clone().add(V3(0,.25,0)); X.p = P.g.position.clone().add(V3(0,1.3,0)); X.f = F.wpos('head').clone().add(V3(0,.2,0)); X.gp = V3(Math.sin(yd),0,Math.cos(yd)); X.dl = D.wpos('foot') && D.wpos('shin_right').clone();
    X.glow.color.set(t < 20.6 ? '#c79aff' : '#8ff0e6'); X.glow.position.copy(t < 20.6 ? X.hd.clone().addScaledVector(X.gp, t > 2.7 && t < 5.1 ? -1.5 : 1.1).add(V3(.3,-.4,0)) : V3(6,2,-1)); X.glow.intensity = t < 20.6 ? (t > 2.7 && t < 5.1 ? 3.4 : .28)+.5*seg(t,6.9,7.1)*(1-seg(t,8.4,9)) : .9*f2; },
  shots:[[0, {on:X => at(X.D,lerp(1.45,2.35,seg(X.t,.8,2.4))), a:[0,0,4], at:(X,t,u) => V3(-3.3,.42,1.7), fov:52, follow:12}],
    [2.7, {on:X => X.hd.clone().add(V3(0,-.5,0)), a:[-160,6,3.6], b:[-146,2,2.8], fov:46, focus:(X,t) => X.hd.clone().lerp(X.p, seg(t,3,3.5)*(1-seg(t,4.1,4.6)))}],
    [5.1, {lin:true, on:X => X.hd.clone().add(V3(0,-.12,0)), a:[0,0,4], at:(X,t,u) => V3(lerp(1.3,-1.2,seg(t,5,7.4)),lerp(1.62,2.35,seg(t,5,7.4)),lerp(5.4,2.2,seg(t,5,7.4))), fov:34, fov2:36, hand:1.6}],
    [8.25, {on:X => X.d.clone().lerp(X.p,.2), a:[0,0,4], at:(X,t,u) => V3(lerp(3.8,4,u),1.6,lerp(6.4,6.9,u)), fov:52, hand:3, follow:16}],
    [9.35, {on:X => X.d.clone().lerp(X.p,.45), a:[-70,-2,5.4], b:[-62,4,6], fov:50, follow:14}],
    [10.9, {focus:X => X.hd, on:X => X.hd.clone().lerp(X.p,.35).add(V3(0,-.3,0)), a:[0,0,4], at:(X,t,u) => V3(lerp(7.1,6.8,u),lerp(.9,1.4,u),lerp(9.5,9.2,u)), fov:50, hand:2}],
    [12.3, {on:X => X.d.clone().lerp(X.p,.5), a:[134,2,6], b:[126,4,5.6], fov:46, follow:8}],
    [13.9, {on:X => X.p.clone().lerp(X.hd,.5), a:[104,-3,6], b:[70,-2,5.2], fov:48, follow:8}],
    [16.7, {on:X => V3(5.2,1.7,-1.6), a:[0,0,4], at:(X,t,u) => V3(lerp(1.6,1.9,u),lerp(2.6,2.2,u),lerp(-8.6,-8,u)), fov:50}],
    [18.9, {on:X => X.hd.clone().lerp(V3(5,.6,-3),.35), a:[-60,4,3.8], b:[-40,14,3.6], fov:46, follow:8}],
    [20.7, {on:X => V3(5.4,2.4,-3.2), a:[14,-2,8.4], b:[6,0,8.8], fov:50}],
    [23, {on:X => X.f.clone().add(V3(0,-.3,0)), a:[-30,8,4], b:[-10,-8,2.8], fov:44, follow:9}],
    [25.6, {on:X => V3(6,1.9,-1.8), a:[-38,-2,5.6], b:[-22,8,8.6], fov:48}]],
  caps:[[1,'An Enderman, unwinding into what it came from.'],[5.3,'Hold its eyes, and it looks back.'],[8.3,'Then it comes for you.'],[12.4,'Put a lead on it instead,'],[16.8,'and give it to a well.'],[20.9,'The well burns twice as bright for it.'],[23.3,'And a First steps out.'],[26.6,'']],
  cues:[[.5,X => X.snd('peeled/step')],[1.05,X => X.snd('peeled/step',1,.9)],[1.6,X => X.snd('peeled/step')],[2.15,X => X.snd('peeled/step',.9,1.05)],[2.9,X => X.snd('peeled/ambient')],[5.99,X => { X.snd('peeled/step',.8,1.5); X.D.jolt(.35); }],[6.49,X => { X.snd('peeled/step',.8,1.6); X.D.jolt(.35); }],[7,X => { X.snd('peeled/stare'); X.D.jolt(.5); }],[7.65,X => { X.snd('peeled/scream'); X.shake(.7); }],[9.32,X => X.snd('peeled/windup')],[9.77,X => X.snd('peeled/swipe')],[9.92,X => { X.shake(1.2); X.flash(X.p,'#ffd0e0',1.4,.25); X.emit('crit', X.p, {n:16, sp:3, v:[1,1.4,1], size:.22, life:.5, g:5}); }],[10.5,X => { X.shake(.4); X.bits('end_stone', V3(3.7,.1,8.2), 10, {sp:2.4}); }],[11.3,X => X.snd('peeled/ambient',.8,.9)],[12.85,X => { X.D.jolt(.9); X.snd('peeled/stare',.5,1.3); }],[14.4,X => X.snd('peeled/step',.8)],[15.3,X => X.snd('peeled/step',.8,.9)],[16.2,X => X.snd('peeled/step',.8)],[17.1,X => X.snd('peeled/step',.8,.9)],[18.9,X => X.snd('peeled/ambient',.7,.8)],[20.9,X => { X.snd('the_first/answer'); X.snd('peeled/teleport',.7); X.shake(1.2); X.flash(V3(5,2,-2.6),'#a4d4ff',2.2,.8); X.emit('reverse_portal', V3(5,0,-4), {n:60, r:.9, sp:2.4, v:[0,5.4,0], size:.32, life:1.5, col:'#a8fff2'}); }],[22.7,X => X.snd('the_first/arrive')],[24.7,X => X.snd('the_first/step')],[25.8,X => X.snd('the_first/ambient',.8)]]});

// ---------- Aberrant Enderman ----------
trailer('enderman-aberrant', {...WASTE, title:'Aberrant Enderman', dur:29, still:14.7, haze:'#7d6fae', hazeK:.52, top:'#141028', fog:[5,27], ambCol:'#c9bcff', amb:.42, key:.38, keyCol:'#d8d0ff', keyAt:[8,9,-7], rim:.8, rimCol:'#b58cff', fill:.34, bloom:1.1, grade:1.15, lift:'#120a24', moteCol:'#b06cff', moteN:50, slow:[[8.98,9.3,.3],[20.42,20.7,.3]],
  set(X){
    SET.isle(X, 19, {hill:2.4, flat:9, deep:8, top:n => n < .13 ? 'scorched_end_stone' : n > .9 ? 'worn_end_stone' : 'end_stone'});
    // the well it kept, before: broken, and dark
    well(X, 4, -6); X.wl.intensity = 0; X.put(5,1,-5,null); X.put(3,1,-7,null); X.put(1,4,-9,null); X.put(1,3,-9,null); X.put(1,2,-3,null); X.put(1,3,-3,null); X.put(1,4,-3,null); X.put(1,1,-3,null); X.put(-1,1,5,'end_stone_brick_slab'); X.put(-2,1,5,'cracked_end_stone_bricks'); X.put(-2,1,6,'end_stone_bricks'); X.put(-2,2,6,'end_stone_brick_wall'); X.put(-7,1,-4,'cracked_end_stone_bricks'); X.put(-7,2,-4,'purpur_pillar'); X.put(-7,3,-4,'purpur_pillar'); X.put(-6,1,-4,'end_stone_brick_slab');
    SET.chorus(X, 9, 1, .9); SET.chorus(X, -9, 3, .8);
    X.A = X.mob('enderman@aberrant'); X.F = X.mob('the-first@mourner'); X.P = X.player(); X.sw = X.P.hold('sword', .05); X.P.parts.left_arm.add(X.sh = window.WK.itemModel('echo-shard', .034)); X.sh.position.set(0,-.68,.16); X.sh.rotation.set(0,Math.PI/2,0); X.drop = item(X, 'echo-shard', .03);
    X.warn = [X.ring('#c05cff'), X.ring('#c05cff'), X.ring('#e6b0ff')]; X.keep = [X.ring('#8fd0ff'), X.ring('#8fd0ff')]; X.wave = [X.ring('#7a5cff'), X.ring('#7a5cff'), X.ring('#7a5cff')]; X.col = X.shaft(V3(0,3.4,0), V3(0,0,0), 1.05, '#b04cff', 0); X.ws = X.shaft(V3(0,0,0), V3(0,6,0), 1.7, '#c79aff', 0); X.glow = X.lamp(V3(), '#b04cff', .3, 7); X.sl = X.lamp(V3(), '#6aa8ff', 0, 5);
    X.dim = []; X.s.traverse(l => { if (l.isAmbientLight || l.isHemisphereLight || l === X.key || l === X.rim) X.dim.push([l, l.intensity]); }); X.fog0 = X.s.fog.color.clone();
    const b = X.P.parts, r0 = Object.fromEntries(Object.keys(b).map(n => [n, b[n].position.clone()])); X.bend = (k, lean) => { for (const n in b) b[n].position.copy(r0[n]); b.body.rotation.x = -lean; if (k){ b.body.rotation.x = .5*k; b.body.position.y -= .2*k; b.head.position.y -= .26*k; b.hat.position.y -= .26*k; b.right_arm.position.y -= .2*k; b.left_arm.position.y -= .2*k; b.right_leg.position.z -= .25*k; b.left_leg.position.z -= .25*k; } };
    X.arm2 = (x, z=0) => b.left_arm.rotation.set(-x, 0, z); },
  upd(t, X){
    const A = X.A, P = X.P, M = V3(.35,0,3.75), N = V3(.6,0,3.2);
    // where it stands. It never walks up to anyone: it is far, then it is not.
    const B = [[0,2.2,-9.5],[1.7,-2.6,-6.4],[2.75,-.6,-3.1],[3.3,-.9,-1.6],[9,M.x,M.z],[14.05,-1.6,-.6]]; let i = 0; while (i+1 < B.length && B[i+1][0] <= t) i++; const p = V3(B[i][1], 0, B[i][2]);
    if (t > 9 && t < 14){ const s = seg(t,9.7,10.3); p.x += .35*s; } if (t > 14.05) p.add(V3(.7,0,.8).multiplyScalar(cl((t-18.4)/1.15))); A.g.visible = !(i && t - B[i][0] < .05 && i !== 4) && t < 21.5 && !(t > 8.86 && t < 9);
    A.at(p, yaw(p, P.g.position)); A.seq2([[0,'idle_aberrant'],[18.4,'walk',.8],[19.55,'idle_aberrant']], t);
    // the player: looking down a dead well's ring, then very much not
    P.path(t < 9.2 ? [[0,3,0,5.4],[2.9,.55,0,2.45],[4.3,.5,0,2.4],[5.6,.5,0,2.4],[6.6,.6,0,2.5],[8.72,.62,0,2.5],[9.12,3.3,0,3.5],[9.2,3.4,0,3.5]] : [[9.2,3.4,0,3.5],[9.5,3.75,0,3.5],[10.6,3.75,0,3.5],[11.3,2.2,0,3.35],[13.3,2.15,0,3.3],[14.2,2.6,0,3.6],[15.6,2.6,0,3.7],[17.5,2.75,0,3.85],[18.8,2.7,0,3.8],[19.9,1.4,0,2.4],[20.35,.35,0,1.35],[21.5,.4,0,1.45],[29,.4,0,1.45]], t);
    if (t > 3.05 && t < 9.2) P.g.rotation.y = lerp(2.7+3.14, yaw(P.g.position, V3(-.9,0,-1.6))+6.283, seg(t,3.3,3.75)); if (t < 2.9) P.look(V3(.4,.2,1)); if (t > 9.35) P.g.rotation.y = yaw(P.g.position, p); if (t > 23) P.g.rotation.y = lerp(yaw(P.g.position, V3(-.9,0,.2)), yaw(P.g.position, V3(3,0,-3.4))+6.283, seg(t,23,23.8));
    const H = A.bone('head'), hat = A.bone('hat'), ra = A.bone('right_arm'), la = A.bone('left_arm'), bd = A.bone('body'), tw = (n, k) => (hn(Math.floor(t*n), 7, k) - .5)*2, open = k => { if (H){ H.position.y += 5*k; hat.position.y -= 5*k; } };
    if (H && A.g.visible){
      // it does not hold still so much as fail to: a jerk of the head, held, then another
      const g = tw(3.2,1), j = hn(Math.floor(t*3.2),5,2) > .55 ? 1 : 0; if (t < 7.2){ H.rotation.z += g*.32*j; H.rotation.y += tw(3.2,3)*.12*j; p.x += tw(24,4)*.03*(hn(Math.floor(t*5),1,1) > .6 ? 1 : 0); A.g.position.x = p.x; }
      if (t > 5.4 && t < 7.2) open(.35*seg(t,5.4,6));
      // marking: down, arms swept back, head shaking
      const c = seg(t,7.2,7.55)*(t < 9 ? 1 : 0); if (c){ A.g.position.y = -.28*c; A.g.rotation.x = .22*c; ra.rotation.x -= 1.15*c; la.rotation.x -= 1.15*c; ra.rotation.z += .35*c; la.rotation.z -= .35*c; H.rotation.y += Math.sin(t*46)*.3*c; H.rotation.x += .25*c; open(.8*c); }
      // the swing through empty air, and the stagger
      const s = t >= 9 && t < 9.75 ? seg(t,9.02,9.14)*(1-seg(t,9.35,9.75)) : 0; if (t >= 9 && t < 9.75){ const w = 1-seg(t,9.02,9.16); ra.rotation.x += 2.7*w + .5*s; la.rotation.x += 2.2*w + .5*s; A.g.rotation.x = .38*s; open(.8*(1-seg(t,9.4,9.7))); }
      const z = seg(t,9.6,10)*(1-seg(t,13.7,14)); if (z){ A.g.rotation.z = Math.sin(t*2.6)*.1*z; A.g.rotation.x = (.1+.05*Math.sin(t*1.9))*z; H.rotation.z += Math.sin(t*2.6+.8)*.5*z; H.rotation.x -= .4*z; ra.rotation.x += Math.sin(t*2.6)*.25*z; la.rotation.x += Math.sin(t*2.6+2)*.25*z; ra.rotation.z += .16*z; la.rotation.z -= .16*z; }
      // the shriek: head back, arms wide
      const w = seg(t,14.35,15.5)*(1-seg(t,17.9,18.4)), v = t > 15.9 && t < 17.6 ? 1 : 0; if (w){ H.rotation.x += (.75 - .6*v)*w; open((.35+.65*w)*w); ra.rotation.z += 1.25*w; la.rotation.z -= 1.25*w; ra.rotation.x -= .3*w; la.rotation.x -= .3*w; A.g.position.x += tw(30,5)*(.015 + .04*v)*w; H.rotation.y += tw(26,6)*.12*w; A.g.rotation.x = (-.12 + .3*v)*w; }
      // laid to rest
      const d = seg(t,20.7,21.5); if (t > 20.45){ const r = seg(t,20.45,20.7); A.g.rotation.x = -.3*r + .1*d; A.g.position.y = -1.1*d; H.rotation.x -= .7*d - .3*r; ra.rotation.x += .3*r; la.rotation.x += .3*r; ra.rotation.z += .3*r; la.rotation.z -= .3*r; }
      if (A.ready) A.fade(t > 21 ? 1-seg(t,21,21.5) : 1);
    }
    const hit = [11.62,12.62,20.45]; A.hurt(hit.some(k => t > k && t < k+.35) ? 1 : 0);
    // the player's hands
    const hd = at(A, 2.5); if (t > 3.3 && t < 22) P.look(hd); else if (t > 22) P.look(t < 23.4 ? V3(-.6,.3,.3) : at(X.F, 2.2)); P.parts.right_arm.rotation.x -= .25; if (t > 6.3 && t < 9) P.arm(lerp(.25,1.15,seg(t,6.3,6.6)), -.25*seg(t,6.3,6.6));
    const back = seg(t,4.9,5.4)*(1-seg(t,8.7,8.9)); X.bend(seg(t,8.62,8.76)*(1-seg(t,9.2,9.9)) + .8*seg(t,15.4,15.9)*(1-seg(t,17.6,18.3)) + .9*seg(t,24.6,25.6), .08*back); if (t > 8.72 && t < 9.12) P.g.position.y = .42*Math.sin(Math.PI*(t-8.72)/.4);
    P.swing(t, 11.45, 1.35); P.swing(t, 12.45, 1.35); P.swing(t, 20.28, 1.5); const sh = seg(t,14.7,15.3)*(1-seg(t,18.1,18.7)); X.sh.visible = t > 13.4 && t < 19; if (sh > 0) X.arm2(1.62*sh, -.25*sh); X.sw.visible = t > 3.9 && t < 24.4;
    // the mark: seen behind him before he sees it
    const mk = t > 7.4 && t < 9.1 ? seg(t,7.4,7.8)*(1-seg(t,8.95,9.1)) : 0; X.warn.forEach((r, k) => { r.visible = mk > 0; r.position.set(M.x, .06+k*.012, M.z); r.scale.setScalar((k < 2 ? 1.15-k*.12 : 1.15*(1 - (t*2.2 % 1)))*Math.max(mk,.01)); r.material.opacity = (.6+.35*Math.sin(t*22+k))*mk; }); X.col.set(V3(M.x,.02,M.z), V3(M.x,2.7,M.z), .75*mk); X.col.visible = mk > 0;
    if (mk > .1) X.pour('mk', 60, n => X.emit('reverse_portal', V3(M.x,.1,M.z), {n, r:1, flat:true, shell:true, v:[0,2.6,0], sp:.15, size:.18, life:.9, col:'#c98aff'}));
    if (t > 9.8 && t < 13.7) X.pour('dz', 9, n => { const a = t*5; X.emit('electric_spark', hd.clone().add(V3(Math.cos(a)*.5, .55, Math.sin(a)*.5)), {n, r:.05, v:[0,.1,0], sp:.3, size:.17, life:.5, col:'#ffe9a8'}); });
    if (A.g.visible) X.pour('ab', t < 7 ? 9 : 14, n => X.emit('portal', at(A,1.6), {n, r:.8, v:[0,.1,0], sp:.5, size:.13, life:.7, col:'#b06cff'}));
    // the dark it throws, and what the shard keeps out
    const dk = seg(t,15.85,16.1)*(1-seg(t,17.7,19.2)); X.dim.forEach(([l, v]) => { l.intensity = v*(1 - .82*dk); }); X.fill.intensity = .34*(1-.5*dk); X.s.fog.color.copy(X.fog0).multiplyScalar(1-.8*dk); X.keep.forEach((r, k) => { r.visible = dk > .02; r.position.copy(P.g.position).y = .05; r.scale.setScalar(1.5 - k*.16 + Math.sin(t*9+k)*.03); r.material.opacity = (.75-.35*k)*dk; }); X.wave.forEach((r, k) => { const u = (t - 15.9 - k*.28)/1.1; r.visible = u > 0 && u < 1; r.position.copy(hd).y -= .1 + u*.7; r.scale.setScalar(.4+u*9); r.material.opacity = .9*(1-u); });
    const sp = X.sh.visible ? (P.g.updateMatrixWorld(true), P.parts.left_arm.localToWorld(V3(0,-.8,.16))) : V3(0,-5,0); X.shp = sp; X.sl.position.copy(sp).add(V3(-.2,.25,-.2)); X.sl.intensity = 1.2*sh*(1-dk) + 2.2*dk*(1+.15*Math.sin(t*31)); if (dk > .3) X.pour('sg', 26, n => X.emit('sculk_soul', sp, {n, r:.7, shell:true, v:[0,.15,0], sp:.25, size:.2, life:.8}));
    X.glow.position.copy(hd).add(V3(Math.sin(A.g.rotation.y)*.8, .1, Math.cos(A.g.rotation.y)*.8)); X.glow.intensity = A.g.visible ? .22+.2*mk : 0;
    // one of the First, who saw; and the well answers
    const F = X.F; F.g.visible = t > 21.6; const fk = [[21.6,2.4,0,-4.6],[25,.6,0,-1.9],[29,.6,0,-1.9]], fp = kf(fk, t); F.at(fp, yaw(fp, V3(-.9,0,.4))); F.seq2([[0,'stretch_walk'],[24.7,'mourn']], t, .5); X.wl.intensity = 1.1*seg(t,25.6,27.2); X.ws.set(V3(4,1.4,-6), V3(4,7.5,-6), .5*seg(t,25.6,27.2)); X.ws.visible = t > 25.6; if (t > 25.8) X.pour('wl', 10, n => X.emit('reverse_portal', V3(4,1.6,-6), {n, r:.8, v:[0,1.8,0], sp:.3, size:.22, life:1.3}));
    X.drop.visible = t > 21.2; X.drop.position.set(-.55,.42+Math.sin(t*2.2)*.06,.35); X.drop.rotation.y = t*1.3; X.h0 = at(A, 2.55); X.p = P.g.position.clone(); X.m = M; },
  shots:[
    // someone is alone out here. Watch the fog.
    [0, {on:X => X.p.clone().add(V3(-.5,1.35,-1)), a:[18,2,6.4], b:[8,3,4.2], fov:40, dof:.5, focus:(X,t) => X.p.clone().add(V3(0,1.2,0)), hand:.7}],
    [3.5, {on:X => X.h0.clone().add(V3(.1,-.15,0)), a:[0,5,3], at:(X,t,u) => V3(1.62-.12*u,1.72,3.1-.2*u), fov:42, fov2:30, dof:1.2, hand:.5}],
    [5.3, {on:X => X.h0.clone().add(V3(0,.02,0)), a:[24,-9,1.75], b:[16,-11,1.3], fov:40, dof:.45, hand:.6}],
    [6.35, {on:X => X.h0.clone().add(V3(0,-.3,0)), a:[-34,-3,3.6], b:[-26,0,2.7], fov:44, hand:2}],
    // his face, and what is opening behind him
    [7.65, {on:X => V3(.75,1.3,2.9), a:[0,5,3], at:(X,t,u) => V3(-.35+.1*u, 1.3, .55), fov:46, dof:1, focus:(X,t) => X.p.clone().add(V3(0,1.5,0)).lerp(X.m.clone().add(V3(0,.8,.6)), seg(t,8,8.3)), hand:1.4}],
    [8.66, {on:X => V3(1.7,1.35,3.3), a:[196,6,5], b:[208,9,4.6], fov:46, dof:.5, hand:1.5}],
    [10.3, {on:X => X.h0.clone().lerp(X.p.clone().add(V3(0,1.4,0)), .4), a:[-24,-6,3.8], b:[-6,-3,3.4], fov:44, dof:.5, follow:4}],
    [13.9, {on:X => X.h0.clone().add(V3(0,-.25,0)), a:[64,-13,3.1], b:[50,-17,2.5], fov:46, dof:.4, hand:1.5}],
    [15.15, {on:X => X.shp.clone().lerp(X.h0, .22), a:[0,5,3], at:(X,t,u) => X.p.clone().add(V3(-.05-.2*u, 1.55-.12*u, 1.25-.2*u)), fov:44, fov2:40, dof:1.1, focus:(X,t) => X.shp.clone().lerp(X.h0, seg(t,15.6,15.9)), hand:1}],
    [16.35, {on:X => V3(.8,1.6,2), a:[118,13,8.2], b:[104,9,6.2], fov:44, dof:.4, hand:1.6}],
    [18.55, {on:X => X.h0.clone().lerp(X.p.clone().add(V3(0,1.3,0)), .45), a:[-58,3,6.2], b:[-74,-2,3.4], fov:46, dof:.5, follow:12, hand:1.6}],
    [21.55, {on:(X,t) => V3(-.55,.42,.35).lerp(X.F.g.position.clone().add(V3(0,1.9,0)), .5*seg(t,22.5,24)), a:[0,5,3], at:(X,t,u) => V3(-1.5,.62,1.85), fov:44, dof:1.3, hand:.5, focus:(X,t) => X.drop.position.clone().lerp(X.F.g.position.clone().add(V3(0,1.8,0)), seg(t,22.5,23.1))}],
    [24.3, {on:X => V3(.6,1.5,-1.2), a:[-28,6,6.4], b:[-46,13,9.6], fov:46, dof:.4, hand:.6}]],
  caps:[[.7,'Something is out here that used to be kind.'],[3.7,'One of the First, twisted by a dragon’s return.'],[6.3,''],[7.5,'It marks the ground behind you.'],[8.9,'Step aside, and it lands dazed.'],[13.8,'Then it shrieks, and the dark comes in.'],[16.1,'An Echo Shard in hand keeps it out.'],[18.7,''],[21.7,'Lay it to rest where the First can see.'],[25.6,'Their well remembers.'],[28,'']],
  cues:[[.5,X => X.snd('aberrant/ambient',.7,.9)],[1.7,X => { X.snd('aberrant/blink',.35,.8); X.emit('reverse_portal', V3(-2.6,1.6,-6.4), {n:18, r:.6, sp:1.4, v:[0,.3,0], size:.2, life:.8}); }],[2.75,X => { X.snd('aberrant/blink',.6,.85); X.emit('reverse_portal', V3(-.6,1.6,-3.1), {n:22, r:.6, sp:1.6, v:[0,.3,0], size:.2, life:.8}); }],[3.3,X => { X.snd('aberrant/blink',.8); X.shake(.4); X.emit('reverse_portal', V3(-.9,1.6,-1.6), {n:24, r:.6, sp:1.8, v:[0,.3,0], size:.2, life:.8}); }],[3.9,X => X.snd('aberrant/stare')],[7.45,X => X.snd('aberrant/wail')],
    [8.86,X => X.emit('portal', V3(-.9,1.5,-1.6), {n:34, r:.7, sp:1.8, v:[0,.2,0], size:.22, life:.8, col:'#c07aff'})],[9,X => { X.snd('aberrant/blink'); X.shake(.9); X.emit('reverse_portal', V3(.35,1.5,3.75), {n:36, r:.5, sp:2.8, v:[0,.4,0], size:.24, life:.8}); X.flash(V3(.6,1.9,2.8),'#c05cff',.5,.4); }],[9.14,X => { X.shake(.7); X.bits('end_stone', V3(.4,.1,2.8), 14, {sp:3.4}); X.emit('poof', V3(.4,.15,2.8), {n:9, r:.4, flat:true, sp:1.4, v:[0,.3,0], size:.26, life:.6, add:false, op:.5}); }],[9.25,X => X.emit('poof', V3(3.5,.1,3.5), {n:7, r:.3, flat:true, sp:.9, v:[0,.2,0], size:.2, life:.5, add:false, op:.5})],[10,X => X.snd('aberrant/ambient',.8,.8)],
    ...[11.62,12.62].map(k => [k, X => { X.snd('aberrant/hurt'); X.shake(.45); X.emit('crit', X.h0.clone().add(V3(.3,-.9,-.1)), {n:14, sp:2.8, v:[0,1,0], size:.2, life:.5, g:5}); }]),[14,X => { X.snd('aberrant/blink',.7,.9); X.emit('reverse_portal', V3(-1.6,1.6,-.6), {n:26, r:.6, sp:1.8, v:[0,.3,0], size:.22, life:.8}); X.emit('portal', V3(.7,1.5,3.75), {n:22, r:.7, sp:1.2, v:[0,.2,0], size:.2, life:.8, col:'#c07aff'}); }],[14.4,X => X.snd('aberrant/wail',.9,1.2)],
    [15.9,X => { X.snd('aberrant/shriek'); X.shake(1.5); X.emit('sculk_soul', X.h0, {n:18, r:.3, sp:3.4, v:[0,.2,0], size:.3, life:1}); }],[16.2,X => X.shake(.8)],[16.5,X => X.shake(.6)],[20.45,X => { X.snd('aberrant/hurt'); X.shake(.8); X.emit('crit', X.h0.clone().add(V3(.4,-.9,.4)), {n:22, sp:3.4, v:[0,1,0], size:.24, life:.6, g:5}); }],[20.8,X => X.snd('aberrant/death')],[21.25,X => { X.emit('portal', X.h0.clone().add(V3(0,-1.6,0)), {n:44, r:.6, sp:1, v:[0,1.2,0], size:.2, life:1.4, col:'#c07aff'}); X.emit('poof', V3(-.9,.5,.2), {n:14, r:.5, sp:.7, v:[0,.5,0], size:.34, life:1, add:false, op:.6}); }],[23,X => X.snd('the_first/step',.7)],[24.8,X => X.snd('the_first/ambient',.9,.85)],[26.2,X => X.snd('the_first/answer',.7)]]});

// ---------- Shardmole ----------
trailer('shardmole', {...WASTE, biome:'crystal_shelf', title:'Shardmole', dur:28, still:10.4, haze:'#2f6c98', hazeK:.62, top:'#081a30', fog:[9,44], ambCol:'#d6ccff', amb:.36, key:.34, keyCol:'#ffeadc', keyAt:[7,10,-4], rim:.6, rimCol:'#7fd0ff', fill:.5, bloom:.8, tint:'#fff0f6', lift:'#081226',
  set(X){
    SET.isle(X, 17, {hill:2.6, flat:9, deep:9, top:n => n < .24 ? 'void_slate' : n > .95 ? 'shelf_crystal' : 'end_stone'}); SET.far(X, [[-30,4,-36,9],[32,-4,-44,10]]);
    // the Shelf's own crystals, in clumps round a few stubs of Shelf Crystal
    const clear = (x, z) => Math.hypot(x, z) < 2.6 || Math.abs(x) < 2 && z > 0 || X.has(x, 1, z);
    for (const [cx,cz,h] of [[-6,-4,3],[5,-6,4],[7,2,2],[-7,4,2],[0,-9,3]]){ SET.spike(X, cx, X.floor(cx,cz)+1, cz, h, 'shelf_crystal', true); SET.spike(X, cx+1, X.floor(cx+1,cz)+1, cz, Math.max(1,h-2), 'shelf_crystal', true); for (let a=-2;a<=3;a++) for (let b=-2;b<=2;b++){ const x = cx+a, z = cz+b, n = hn(x,z,12); if (n > .42 || clear(x,z)) continue; const y = X.floor(x,z); if (y < -2 || y > 3 || !/end_stone|slate|crystal$/.test(X.cell(x,y,z))) continue; X.put(x, y+1, z, n < .16 ? 'shelf_crystal_cluster' : n < .28 ? 'large_shelf_crystal_bud' : 'medium_shelf_crystal_bud'); } }
    X.put(3,1,3,'shelf_crystal_cluster'); X.put(4,1,3,'large_shelf_crystal_bud'); X.put(5,1,2,'shelf_crystal_cluster'); X.S = X.mob('shardmole', {s:1.3});
    // [x, z, faces, size, comes up at]: every one of them has been in the picture from the start
    X.H = [[-2.5,-2.3,.5,1.15,13.9],[2.7,-2.6,-.4,1.2,14.25],[3.2,1.4,-2.0,.9,14.6]]; X.o = X.H.map(h => X.mob('shardmole', {s:h[3]}));
    X.P = X.player(); X.pk = X.P.hold('pickaxe', .048); X.glow = X.lamp(V3(0,1.1,0), '#6fd0ff', .5, 5); X.l2 = X.lamp(V3(-5,2,-4), '#6fbcff', .35, 9);
    const b = X.P.parts, r0 = Object.fromEntries(Object.keys(b).map(n => [n, b[n].position.clone()])); X.crouch = k => { for (const n in b) b[n].position.copy(r0[n]); b.body.rotation.x = .5*k; b.body.position.y -= .2*k; b.head.position.y -= .26*k; b.hat.position.y -= .26*k; b.right_arm.position.y -= .2*k; b.left_arm.position.y -= .2*k; b.right_leg.position.z -= .25*k; b.left_leg.position.z -= .25*k; b.left_arm.rotation.x += .4*k; }; },
  upd(t, X){
    const S = X.S, P = X.P, all = [S, ...X.o]; if (!X.cool && all.every(m => m.ready)){ X.cool = true; all.forEach(m => m.mats.forEach(q => q.emissive.set('#78c4ee'))); }
    // the star: a clump of crystals, until it isn't
    const K = [[14.6,0,0,0],[17.3,1.15,0,1]], walk = t > 14.6 && t < 17.3; let p = line(K, t), y = walk ? .85 : t < 14.6 ? .1 + .75*seg(t,14,14.6) : .85 - .6*seg(t,17.4,17.8); if (t > 22.4){ y = .05; }
    S.at(p, y); S.seq2([[0,'burrowed'],[5.35,'burrowed',2.6],[6.4,'burrowed'],[8.7,'dig_out',.8],[10.2,'idle_sniff',1.2],[12.4,'idle_shake',1.15],[14.6,'walk',.8],[17.3,'idle'],[18.55,'dig_in',1.35],[19.6,'burrowed'],[24.1,'dig_out',.75],[25.7,'idle_sniff',1.1],[27.2,'idle']], t, .2);
    X.o.forEach((o, i) => { const [x, z, a, , up] = X.H[i], dn = 18.65+i*.16, w = Math.min(t, 17.5)-up-1.3, v = [.5,.55,.5][i], d = t > up+1.3 ? Math.max(0, w)*v : 0; o.at(V3(x+Math.sin(a)*d, 0, z+Math.cos(a)*d), a); o.g.position.y = X.floor(o.g.position.x, o.g.position.z) > 0 ? 1 : 0;
      o.seq2([[0,'burrowed',1,i*1.1],[up,'dig_out',.95],[up+1.3,'walk',v/.53/o.g.scale.x/X.H[i][3]],[17.5,'idle',1,i],[dn,'dig_in',1.4],[dn+1,'burrowed',1,i],[25.2+i*.5,i === 1 ? 'dig_out' : 'burrowed',.8,i === 1 ? 0 : i]], t, .2);
      if (t > up && t < up+.8 || t > dn+.1 && t < dn+.8) X.pour('b'+i, 12, n => { for (let k=0;k<n;k++) X.bits('end_stone', o.g.position.clone().add(V3(0,.1,0)), 1, {sp:2.6, up:2.4}); }); });
    if (t > 8.75 && t < 9.7 || t > 18.65 && t < 19.4 || t > 24.15 && t < 25) X.pour('bs', 20, n => { for (let k=0;k<n;k++) X.bits('end_stone', at(S,.1), 1, {sp:2.8, up:2.6}); });
    // the prospector
    P.path(t < 20.6 ? [[0,-5.2,0,-7.4],[3.3,-2.6,0,-.6],[3.4,-3.6,0,4.2],[5,-.55,0,1.75],[6.05,-.55,0,1.75],[6.25,-.7,0,2.05],[16.9,-.7,0,2.05],[19.9,-.7,0,2.05],[20.6,.1,0,1.85]] : [[20.6,.1,0,1.85],[21.9,.1,0,1.85],[23.1,-.7,0,-.6],[26.4,-1,0,-7.6]], t); if (t > 3.3 && t < 3.42) P.g.position.set(-3.6,0,4.2);
    if (t > 4.8 && t < 21.9) P.g.rotation.y = yaw(P.g.position, t > 14.5 && t < 17.4 ? V3(.1,0,-.3) : p); const hd = S.ready ? S.wpos('head') : at(S,.4);
    P.look(t < 3.4 ? V3(-2+t*1.2,.4,-3) : t < 5.6 ? at(S,.5) : t < 7.9 ? V3(t < 6.9 ? -3.2 : 3, .5, -1.6) : t < 13.9 ? hd : t < 14.8 ? X.o[0].g.position : t < 15.7 ? X.o[1].g.position.clone().add(V3(0,.6,0)) : t < 18.6 ? hd : t < 19.8 ? X.o[2].g.position : t < 21.9 ? at(S,.3) : V3(-1,1.5,-14));
    const lean = seg(t,4.7,5.2)*(1-seg(t,5.42,5.6)), cr = seg(t,7.4,8.3)*(1-seg(t,17.45,17.75)); X.crouch(Math.max(.75*lean, cr, .9*seg(t,20.7,20.95)*(1-seg(t,21.3,21.45)))); if (t > 5.42 && t < 5.8) P.g.position.y = .22*Math.sin(Math.PI*(t-5.42)/.38);
    P.parts.right_arm.rotation.x -= .25; if (cr > 0) P.arm(.15); const joy = seg(t,17.6,17.85)*(1-seg(t,18.75,19.2)); if (joy > 0){ P.parts.right_arm.rotation.set(-2.9*joy, 0, -.3*joy); P.parts.left_arm.rotation.set(-2.9*joy, 0, .3*joy); if (t < 18.5) P.g.position.y = .16*Math.abs(Math.sin((t-17.7)*9)); }
    P.swing(t, 21.02, 1.4); if (t > 21.18 && t < 21.7){ const k = Math.sin((t-21.18)*48)*Math.exp(-(t-21.18)*6); P.parts.right_arm.rotation.z += k*.4; P.parts.head.rotation.z = k*.12; P.parts.body.rotation.z = k*.06; } else P.parts.body.rotation.z = P.parts.head.rotation.z = 0;
    X.glow.position.copy(at(S,1)); X.glow.intensity = .42 + .08*Math.sin(t*1.7) + .5*Math.max(0, 1-Math.abs(t-21.3)*3); const mid = X.o[0].g.position; X.l2.position.set(mid.x-.6, 1.4, mid.z);
    if (t > 12.5 && t < 14.2) X.pour('sp', 16, n => X.emit('end_rod', at(S,.9), {n, r:.4, v:[0,.7,0], sp:.9, size:.09, life:1, col:'#a8e8ff', g:1.2})); X.s0 = at(S,.45); X.hd = hd; X.p = P.g.position.clone(); },
  shots:[
    [0, {on:(X,t,u) => V3(-1.1,.75,-1.6), a:[0,5,3], at:(X,t,u) => V3(4.4-1.3*u, .5, 5.0-.4*u), fov:46, dof:.7, hand:.6}],
    // through the crystals, up at him
    [3.4, {on:(X,t) => V3(-.3,.85,.9).lerp(V3(-.35,1.0,.95), seg(t,4.4,5.2)), a:[0,5,3], at:(X,t,u) => V3(.72-.12*u,.42,-1.75+.1*u), fov:46, dof:.9, focus:(X,t) => X.p.clone().add(V3(0,1.4,0)).lerp(V3(0,.5,0), seg(t,4.9,5.2)*(1-seg(t,5.6,5.9)))}],
    [6.05, {on:X => V3(-.42,.85,1.25), a:[104,4,3.5], b:[88,2,3], fov:44, dof:.8, hand:.5}],
    // up it comes
    [8.45, {on:(X,t) => V3(0,.5,.25).lerp(X.hd, seg(t,9.2,10.2)), a:[30,10,2.7], b:[14,3,1.75], fov:42, dof:1.1, follow:5}],
    [12.2, {on:X => X.s0.clone().add(V3(-.2,.35,.6)), a:[70,3,3.1], b:[52,6,2.8], fov:44, dof:1}],
    // and the rest of the field
    [14, {on:(X,t) => V3(.55,.95,-.6).lerp(X.s0.clone().add(V3(.1,.35,0)), seg(t,15.4,17)*.5), a:[0,5,3], at:(X,t,u) => V3(1.9-.35*u, .36+.12*u, 3.9-.55*u), fov:52, dof:.5, hand:.6}],
    [17.42, {on:X => V3(-.2,.95,.2), a:[202,14,5.6], b:[214,18,6.4], fov:48, dof:.4}],
    [20.1, {on:X => V3(.7,.7,1.4), a:[52,4,3.2], b:[40,3,2.8], fov:44, dof:.9, hand:.7}],
    [22.5, {on:(X,t) => V3(.75,.62,1).lerp(X.hd, seg(t,24.7,25.7)*.75), a:[0,5,3], at:(X,t,u) => V3(1.6-.1*u, .32, 3.7-.15*u), fov:44, fov2:36, dof:1, focus:(X,t) => X.p.clone().lerp(X.hd, seg(t,23.9,24.3)), hand:.5}]],
  caps:[[.6,'The Crystal Shelf. Nothing out here but crystals.'],[4.9,''],[6.5,'Crouch, and keep still.'],[9.6,'It wears the Shelf on its back.'],[14.2,'So do its neighbours.'],[17.7,'Stand up, and they are gone.'],[20.3,'Dug in, it is hard as crystal.'],[22.7,'Leave it be, and up it comes.'],[27,'']],
  cues:[[5.3,X => { X.snd('chime_crawler/chime',.35,1.5); X.emit('end_rod', V3(0,.7,0), {n:9, r:.25, sp:.8, v:[0,.6,0], size:.09, life:.7, col:'#a8e8ff'}); }],[5.62,X => X.emit('poof', X.p, {n:5, r:.2, flat:true, sp:.7, v:[0,.2,0], size:.16, life:.5, add:false, op:.5})],[8.7,X => { X.snd('shardmole/emerge'); X.shake(.35); }],[10.5,X => X.snd('shardmole/ambient')],[12.6,X => X.snd('chime_crawler/chime',.3,1.8)],[13.9,X => X.snd('shardmole/emerge',.8,1.1)],[14.25,X => X.snd('shardmole/emerge',.7,.92)],[14.6,X => X.snd('shardmole/emerge',.6,1.2)],[15.9,X => X.snd('shardmole/ambient',1,1.12)],[16.8,X => X.snd('shardmole/ambient',.7,.9)],[18.55,X => { X.snd('shardmole/burrow'); X.shake(.4); }],[18.85,X => X.snd('shardmole/burrow',.8,1.12)],[19.15,X => X.snd('shardmole/burrow',.7,.9)],
    [21.2,X => { X.snd('chime_crawler/chime',.8); X.shake(.45); X.flash(V3(1,1.1,1.6),'#7f9cff',.4,.35); X.emit('crit', X.s0.clone().add(V3(-.2,.12,.15)), {n:14, sp:2.4, v:[0,.2,.3], size:.16, life:.45, g:5}); X.emit('end_rod', X.s0.clone().add(V3(-.1,.15,.1)), {n:8, r:.1, sp:1.4, v:[0,.8,0], size:.09, life:.8, col:'#a8e8ff', g:2}); }],[24.1,X => X.snd('shardmole/emerge')],[25.9,X => X.snd('shardmole/ambient',1,1.1)]]});
Object.assign(window.TRSETS, {well, item, at, face});
}
