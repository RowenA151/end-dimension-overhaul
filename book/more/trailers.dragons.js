// Trailers for the End's dragons and Wyrms.
{
const {trailer, SET, TH, V3, ss, seg, cl, lerp, kf, line, yaw, arc, hn, rng} = window.TR;
const AIR = {haze:'#2f7480', top:'#0a2a30', fog:[34,150], moteN:120, motes:30, amb:.44, ambCol:'#cfe2ff', key:.36, keyCol:'#eafcff', rim:.4, rimCol:'#7fd8ff', shadow:30, far:110, keyAt:[18,42,20]};
const jaw = D => D.ready ? D.wpos('jaw') : D.g.position.clone();
const fwd = D => V3(0,0,1).applyQuaternion(D.g.quaternion);
const RUBBLE = (x, z) => Math.hypot(x, z) < 5;

// ---------- Eyrie Dragon: rounds its towers, mends from a crystal, charges, breathes from its perch ----------
trailer('cluster-dragon', {...AIR, title:'Eyrie Dragon', dur:29, biome:'chorus_grove', haze:'#33466e', hazeK:.6, top:'#0b1226', still:21.4,
  set(X){
    SET.isle(X, 27, {hill:2, flat:9, deep:8, top:n => n < .1 ? 'scorched_end_stone' : n > .97 ? 'breath_moss' : 'end_stone'});
    SET.far(X, [[-46,-6,-50,9],[52,4,-58,11],[10,-14,-78,14]]);
    X.cr = [[15,-11,15],[-14,-12,19],[-18,6,12],[-11,19,11],[1,-19,24]].map(([x,z,h]) => SET.tower(X, x, z, h));
    for (let a=-3;a<=3;a++) for (let b=-3;b<=3;b++){ const d = Math.hypot(a,b); if (d < 3.4) X.put(a, 1, b, d > 2.5 ? 'end_stone_bricks' : 'bedrock'); } for (let y=2;y<=4;y++) X.put(0, y, 0, 'bedrock');
    SET.strew(X, [['breathbloom',7],['chorus_litter',8]], 22, {clear:RUBBLE});
    X.D = X.mob('cluster-dragon'); X.P = X.player(); X.sw = X.P.hold('sword', .05); X.heal = X.beam('#ff9af0', .16); X.heal2 = X.beam('#ffffff', .06);
    X.glow = X.lamp(V3(), '#7ff4ff', 0, 22); X.warn = X.ring('#7ff4ff', .7);
  },
  upd(t, X){
    const D = X.D, P = X.P, F = [[0,-34,17,-26],[2.2,-14,15,-6],[4.4,8,13,7],[6.4,22,15,-3],[8,17,20,-18],[9.6,-1,22,-13],[11,-14,18,2],[12.4,-16,13,14],[13.6,-12,8,20],[14.8,3,1.6,14.5],[16,14,6,6],[17,-2,6,-7],[18.4,0,9.5,-6],[19.6,0,5,-1.2]];
    if (t < 19.6){ D.fly(F, t, {mid:3, bank:1.4, pitch:.7, yaw:t > 18.6 ? lerp(D.fy || 0, .35, 0) : undefined}); }
    else { D.inner.position.y = 0; D.g.rotation.set(0, .35, 0); D.g.position.set(0, 4.5, -.6); }
    if (t > 18.4 && t < 19.6){ const u = seg(t,18.4,19.6); D.g.rotation.set(0, .35 + (1-u)*.5, 0); }
    D.seq2([[0,'soar'],[2.4,'bank_left'],[5.6,'glide'],[7,'crystal_heal'],[10.4,'fly'],[12.4,'charge_windup'],[13.8,'charge'],[16.4,'fly'],[18.4,'land'],[20.3,'breath'],[23.6,'perch_look'],[25.2,'roar'],[27.4,'perch_idle']], t, .4);
    D.hurt(0);
    P.path([[0,5,0,19],[12.8,6,0,13],[14.4,6,0,13],[15.1,9.6,0,13.4],[19.5,7,0,13],[21.2,7,0,13],[22.3,12.6,0,10.6],[29,12.6,0,10.6]], t); if (t < 12 || t > 15.1 && t < 21.1 || t > 22.4) P.face(D.g.position); P.look(D.g.position, t > 14.4 && t < 15.1 ? 0 : 1);
    P.parts.right_arm.rotation.x = -.35; if (t > 14.5 && t < 15) P.g.position.y = Math.sin((t-14.5)/.5*Math.PI)*.8;
    const h = D.ready ? D.wpos('chest') : D.g.position, c = X.cr[1].heart, k = seg(t,7,7.5)*(1-seg(t,10.1,10.5)); X.heal.visible = X.heal2.visible = false; if (k > .02){ X.heal.set(c, h, k*(.45+.15*Math.sin(t*22))); X.heal2.set(c, h, k*.8); X.pour('heal', 26, n => X.emit('end_rod', c.clone().lerp(h, Math.random()), {n, r:.4, v:[0,.4,0], sp:.5, life:.6, size:.4, col:'#ffb8f4'})); }
    const br = t > 21 && t < 23.4; if (br || t > 12.6 && t < 13.7){ const j = jaw(D), aim = V3(7,.3,12.6).lerp(V3(9.5,.3,10.8), seg(t,21.6,23.4)), dir = aim.clone().sub(j).normalize(); if (br){ X.breath('b', j, dir, {rate:42, speed:16, wide:2, size:1, life:1}); X.pour('pool', 9, n => X.emit('dragon_breath', aim, {n, flat:true, r:2.6, v:[0,.25,0], sp:.7, life:1.8, size:.9, col:'#7ff4ff', op:.6})); X.glow.position.copy(aim).y = 2; } else X.glow.position.copy(j); }
    X.glow.intensity = br ? .6 : (t > 12.4 && t < 13.8 ? seg(t,12.4,13.6)*1.2 : 0);
    X.warn.visible = t > 20.3 && t < 23.4; X.warn.position.set(7,.1,12.6); X.warn.scale.setScalar(3.4); X.warn.material.opacity = .5+.3*Math.sin(t*9);
    X.d = D.g.position.clone().add(V3(0,1,0)); X.hd = D.ready ? D.wpos('head') : X.d; X.pc = P.g.position.clone().add(V3(0,1.2,0));
  },
  shots:[
    [0, {on:X => X.d, a:[-52,-9,20], b:[-10,2,22], fov:46, follow:9}],
    [4.9, {on:X => X.d, a:[38,14,26], b:[62,8,24], fov:46, follow:8}],
    [7.2, {on:X => X.d.clone().lerp(X.cr[1].heart, .35), a:[38,-6,28], b:[12,-2,26], fov:48}],
    [10.6, {on:X => X.d, a:[-70,4,22], b:[-86,3,19], fov:46, follow:9}],
    [13.2, {on:X => X.pc.clone().lerp(X.d, .35), a:[52,7,15], b:[96,9,16], fov:54, follow:8}],
    [15.7, {on:X => X.d, a:[24,16,26], b:[10,10,22], fov:46}],
    [20.1, {on:X => V3(3,3.6,6), a:[74,14,20], b:[52,16,18], fov:48}],
    [23.5, {on:X => X.hd, a:[38,-8,11], b:[8,-12,13], fov:46, follow:4}]],
  caps:[[4.4,'Every Eyrie has its dragon.'],[7.2,'While a crystal stands, it mends.'],[10.8,'Its heart brightens before a charge.'],[14.6,'Get off the line.'],[17.6,''],[20.2,'From its perch it breathes. Step out of the light.'],[24.6,'Its death opens the sky.'],[28,'']],
  cues:[[.8,X => X.snd('cluster_dragon/growl')],[3,X => X.snd('cluster_dragon/flap',.8)],[4.2,X => X.snd('cluster_dragon/flap',.8)],[10.8,X => X.snd('cluster_dragon/flap')],[12.4,X => X.snd('cluster_dragon/growl')],
    [14.9,X => { X.snd('cluster_dragon/flap'); X.shake(1.6); X.emit('poof', V3(4,.2,13), {n:40, flat:true, v:[0,1,0], sp:7, r:2, size:1.1, life:1, col:'#d8dcb4', add:false, op:.6}); X.bits('end_stone', V3(4,.2,13), 14, {sp:7, up:4}); }],
    [18.6,X => X.snd('cluster_dragon/flap')],[19.6,X => { X.shake(1.2); X.emit('poof', V3(0,1.6,0), {n:30, flat:true, v:[0,.6,0], sp:6, r:2, size:1, life:.9, col:'#d8dcb4', add:false, op:.55}); }],
    [21,X => { X.snd('cluster_dragon/shoot'); X.shake(.6); }],[25.5,X => { X.snd('cluster_dragon/roar'); X.shake(1.4); }],[26,X => X.shake(1.2)],[26.5,X => X.shake(.8)]]});

// ---------- Wild Dragon: smaller, on a nest of its own; scans, scratches, spits ----------
trailer('wild-dragon', {...AIR, title:'Wild Dragon', dur:24, biome:'end_wastes', still:13.6,
  set(X){
    SET.isle(X, 20, {hill:4, flat:7, deep:9, top:n => n < .12 ? 'ashen_moss' : n > .84 ? 'worn_end_stone' : 'end_stone'});
    SET.far(X, [[-40,-4,-44,8],[44,8,-40,7],[14,-10,-70,12]]);
    for (let a=-6;a<=6;a++) for (let b=-6;b<=6;b++){ const d = Math.hypot(a,b), n = hn(a,b,4); if (d < 5.8 && d > 4.1) { X.put(a, 1, b, n > .6 ? 'end_cobblestone' : 'chorus_pith'); if (n > .55) X.put(a, 2, b, n > .8 ? 'bone_block' : 'chorus_pith'); } else if (d <= 4.1) X.put(a, 1, b, n > .7 ? 'chorus_litter_block' : 'end_stone'); }
    X.put(2, 2, 2, 'scale_pile'); [[5,2],[-5,-2],[2,-5],[-3,5]].forEach(([x,z], i) => { for (let k=2;k<5+i%2;k++) X.put(x, k, z, 'bone_block'); });
    SET.strew(X, [['chorus_litter',8],['spore_puff',5]], 18, {clear:(x,z) => Math.hypot(x,z) < 7});
    X.D = X.mob('wild-dragon', {s:.75}); X.P = X.player(); X.ball = X.orb('#c9fdff', .5); X.glow = X.lamp(V3(), '#7ff4ff', 0, 16);
  },
  upd(t, X){
    const D = X.D, P = X.P, F = [[0,30,16,-30],[2,16,14,-14],[4,-6,12,-10],[5.6,-14,11,2],[7,-6,9,11],[8.2,3,6,5],[9.2,0,1.2,0]], G = [[15.4,0,1.2,0],[16.6,0,7,1],[18,-3,8,-1],[20.6,-3,8,-1],[22,-10,11,-10],[24,-28,17,-26]];
    if (t < 9.2) D.fly(F, t, {mid:2, bank:1.5}); else if (t < 15.4){ D.inner.position.y = 0; D.g.position.set(0,1.1,0); const y = lerp(D.fy ?? 0, .5, 0); D.g.rotation.set(0, .5, 0); } else { D.fly(G, t, {mid:2, yaw:t < 20.6 ? .5 : undefined, bank:1.4}); }
    if (t > 8.2 && t < 9.2) D.g.rotation.set(0, lerp(D.fy, .5, seg(t,8.2,9.1)), 0);
    D.seq2([[0,'fly_loose'],[2,'soar'],[4,'bank_left'],[7,'glide'],[8,'land'],[10,'perch_scratch',1.4,2],[12.6,'roar'],[15.2,'takeoff'],[17,'hover'],[18,'spit'],[18.9,'hover'],[20.6,'fly']], t, .4);
    P.path([[0,12,0,14],[9,12,0,14],[12.4,7.5,0,11.5],[19,7.5,0,11.5],[19.5,10.4,0,10.4],[24,10.4,0,10.4]], t); if (t > 12.4 && (t < 19 || t > 19.5)) P.face(D.g.position); P.look(D.g.position);
    const a = jaw(D), u = (t-18.45)/.75, b = V3(7.5,.4,11.5); X.ball.visible = u > 0 && u < 1; if (X.ball.visible){ X.from = X.from || a; X.ball.position.copy(X.from.clone().lerp(b, u)); X.pour('trail', 70, n => X.emit('dragon_breath', X.ball.position, {n, r:.4, v:[0,0,0], sp:.6, life:.6, size:.6, col:'#7ff4ff'})); } else if (u < 0) X.from = null;
    X.glow.position.copy(X.ball.visible ? X.ball.position : V3(b.x,1.5,b.z)); X.glow.intensity = X.ball.visible ? 1.2 : u > 1 && u < 3.4 ? .9*(1-(u-1)/2.4) : 0;
    if (u > 1 && u < 4) X.pour('pool', 34, n => X.emit('dragon_breath', b, {n, flat:true, r:2.4, v:[0,.3,0], sp:.8, life:1.5, size:.8, col:'#7ff4ff', op:.6}));
    X.d = D.g.position.clone().add(V3(0,1,0)); X.hd = D.ready ? D.wpos('head') : X.d; X.pc = P.g.position.clone().add(V3(0,1.2,0));
  },
  shots:[
    [0, {on:X => X.d, a:[60,-6,17], b:[24,4,18], fov:46, follow:9}],
    [4.6, {on:X => X.d, a:[-40,12,20], b:[-8,14,18], fov:46, follow:8}],
    [9.6, {on:X => V3(0,3.4,0), a:[-34,12,15], b:[-12,14,13], fov:46}],
    [12.5, {on:X => X.hd, a:[52,-10,9], b:[36,-14,10], fov:46, follow:4}],
    [15.3, {on:X => X.d, a:[18,-4,19], b:[4,4,20], fov:48}],
    [18.2, {on:X => X.pc.clone().lerp(X.d, .4), a:[78,12,17], b:[64,14,16], fov:52}],
    [20.6, {on:X => X.d, a:[10,-6,16], b:[-20,-14,20], fov:46, follow:5}]],
  caps:[[4.6,'It hatched outside the Eyries and answers to none.'],[9.8,'It keeps a nest of its own.'],[12.6,'Come too close and it tells you.'],[18.1,'Then it spits.'],[21,'']],
  cues:[[.8,X => X.snd('cluster_dragon/growl',1,1.15)],[2.2,X => X.snd('cluster_dragon/flap',.8,1.15)],[9.1,X => { X.shake(.9); X.emit('poof', V3(0,1.3,0), {n:26, flat:true, v:[0,.5,0], sp:5, r:2, size:.9, life:.9, col:'#d8dcb4', add:false, op:.55}); }],
    [10.6,X => X.bits('end_stone', V3(-1,1.4,-2), 8)],[11.4,X => X.bits('end_stone', V3(-1,1.4,-2), 8)],[12.9,X => { X.snd('cluster_dragon/roar',1,1.12); X.shake(1.2); }],[13.6,X => X.shake(.9)],[15.6,X => { X.snd('cluster_dragon/flap',1,1.15); X.emit('poof', V3(0,1.3,0), {n:30, flat:true, v:[0,.4,0], sp:7, r:2, size:.9, life:.9, col:'#d8dcb4', add:false, op:.5}); }],
    [18.45,X => X.snd('cluster_dragon/shoot',1,1.1)],[19.2,X => { X.shake(1); X.flash(V3(7.5,1.4,11.5),'#9ff6ff',1.8,.5); X.emit('dragon_breath', V3(7.5,.6,11.5), {n:44, r:.5, sp:6, v:[0,2,0], life:.9, size:1, col:'#9ff6ff'}); }],[21,X => X.snd('cluster_dragon/growl',1,1.15)]]});

// ---------- Sky Dragon: soars past, perches, sheds a scale; hurt, it stoops ----------
trailer('wild-dragon-sky', {...AIR, title:'Sky Dragon', dur:26, biome:'high_roost', haze:'#3f97a6', hazeK:.75, top:'#0b3038', still:3.4,
  set(X){
    // the main crag and the Elder Perch's crown
    X.land(13, (x,z,d,n) => ({h: d < 6 ? 0 : (n-.5)*2, b: n > .82 ? 'cobbled_void_slate' : 'end_stone'}), {deep:16, core:'obsidian'});
    for (let k=1;k<=9;k++) for (let a=-5;a<=5;a++) for (let b=-5;b<=5;b++){ const d = Math.hypot(a,b), R = k < 7 ? 4.6-k*.33 : 2.6+(k-6)*.9; if (d < R) X.put(a, k, b, k < 7 ? (hn(a,k,b+3) > .75 ? 'crying_obsidian' : 'obsidian') : 'end_stone_bricks'); }
    for (let i=0;i<9;i++){ const a = i/9*6.283, x = Math.round(Math.cos(a)*5), z = Math.round(Math.sin(a)*5), h = 2+(i%3); if (Math.cos(a-.6) > .7) continue; for (let k=0;k<h;k++) X.put(x, 9+k, z, k === h-1 ? 'end_stone_brick_wall' : 'bone_block'); }
    X.put(2,10,-2,'scale_pile'); X.put(-2,10,-1,'scale_pile');
    [[9,-3],[-8,6],[8,6],[-9,-5]].forEach(([x,z]) => { const y = X.floor(x,z); if (y > -9){ X.put(x,y+1,z,'stormglass'); if (hn(x,z,1) > .4) X.put(x,y+2,z,'stormglass'); } });
    SET.far(X, [[-34,2,-36,8],[38,-6,-34,9],[-16,16,-60,7],[30,14,-64,8],[4,-20,-50,12],[-50,-10,4,8]]);
    X.D = X.mob('wild-dragon@sky', {s:.9}); X.E = X.mob('wild-dragon@sky', {s:.9}); X.P = X.player('#aa4422');
    X.scale = window.WK.itemModel('dragon-scale', .07); X.s.add(X.scale); X.glow = X.lamp(V3(), '#7ff4ff', 0, 16);
  },
  upd(t, X){
    const D = X.D, P = X.P, F = [[0,-40,24,-30],[2.2,-17,20,-10],[4.2,2,18,10],[6,18,17,3],[7.6,12,17,-12],[9,1,14,-4],[10,0,10,0]], G = [[15.2,0,10,0],[16.6,3,17,3],[18.2,13,22,12],[19.8,20,22,0],[21,15,13,-2],[21.9,9.5,2.6,3.4],[23,2,8,14],[26,-24,26,34]];
    if (t < 10) D.fly(F, t, {mid:2.4, bank:1.4}); else if (t < 15.2){ D.inner.position.y = 0; D.g.position.set(0,9.6,0); D.g.rotation.set(0,.6,0); } else D.fly(G, t, {mid:2.4, bank:1.4, pitch:1});
    if (t > 8.8 && t < 10) D.g.rotation.set(0, lerp(D.fy, .6+(D.fy > 2 ? 0 : 0), seg(t,8.8,9.9)), 0);
    D.seq2([[0,'soar'],[2.6,'bank_left'],[6.4,'glide'],[8.6,'land'],[10.6,'perch_wing_stretch',1.6,1.5],[14.8,'takeoff'],[17,'fly'],[19.4,'glide'],[20.4,'charge'],[22.4,'fly']], t, .4);
    X.E.fly([[0,30,8,-46],[8,-4,14,-52],[16,-34,10,-34],[26,-10,18,-60]], t, {mid:2.4}); X.E.seq2([[0,'soar'],[9,'glide'],[15,'soar']], t);
    P.path([[0,8,0,5],[12,8,0,5],[16.4,8,0,5],[21.5,8.6,0,4.2],[21.9,8.6,0,4.2],[22.4,9.4,0,.6],[26,9.4,0,.6]], t); P.g.position.y = X.floor(Math.round(P.g.position.x), Math.round(P.g.position.z)); if (P.g.position.y < -5) P.g.position.y = 0; if (t < 21.4) P.face(D.g.position); P.look(D.g.position);
    P.hurt(t > 21.95 && t < 22.4 ? 1 : 0);
    const u = cl((t-15.4)/3), b = V3(6.4,.6,6.6); X.scale.visible = t > 15.4 && t < 25; X.scale.position.set(lerp(1,b.x,u)+Math.sin(u*13)*1.1*(1-u), lerp(9.8,b.y,u), lerp(1,b.z,u)+Math.cos(u*10)*(1-u)); X.scale.rotation.set(Math.sin(u*12)*.7*(1-u), t*1.6, 0);
    X.d = D.g.position.clone().add(V3(0,1,0)); X.hd = D.ready ? D.wpos('head') : X.d; X.pc = P.g.position.clone().add(V3(0,1.2,0));
  },
  shots:[
    [0, {on:X => X.d, a:[-34,-12,20], b:[8,-4,19], fov:46, follow:9}],
    [4.8, {on:X => X.d, a:[20,16,24], b:[44,8,26], fov:48, follow:8}],
    [9.3, {on:X => V3(0,12,0), a:[8,2,20], b:[34,-2,17], fov:46}],
    [15, {on:X => X.d.clone().lerp(X.scale.position, .5), a:[40,4,20], b:[52,6,18], fov:50}],
    [17.6, {on:X => X.scale.position, a:[60,16,6], b:[40,14,5], fov:44, follow:9}],
    [19.4, {on:X => X.pc.clone().lerp(X.d, .45), a:[-64,2,22], b:[-46,8,13], fov:54, follow:8}],
    [22.5, {on:X => X.d, a:[196,10,18], b:[180,4,24], fov:48, follow:5}]],
  caps:[[4.8,'They rule the sky biomes.'],[10,'Leave one alone and it only looks you over.'],[15.4,'Sometimes it leaves a Dragon Scale where it sat.'],[19.4,'Hurt it, and it hunts you.'],[23,'']],
  cues:[[.8,X => X.snd('sky_dragon/growl')],[3,X => X.snd('sky_dragon/flap',.7)],[7,X => X.snd('sky_dragon/flap',.7)],[9.9,X => { X.shake(.8); X.emit('poof', V3(0,10,0), {n:24, flat:true, v:[0,.5,0], sp:5, r:2, size:.9, life:.9, col:'#cfe6dc', add:false, op:.5}); }],[12,X => X.snd('sky_dragon/growl',.8)],[15.3,X => X.snd('sky_dragon/flap')],[19.3,X => X.snd('sky_dragon/growl')],
    [20.4,X => X.snd('sky_dragon/flap')],[21.95,X => { X.shake(1.8); X.flash(X.pc,'#aef6ff',1,.35); X.emit('crit', X.pc, {n:18, sp:4, v:[0,2,0], size:.3, life:.6, g:5}); X.emit('poof', V3(8.6,.3,4.2), {n:34, flat:true, v:[0,.8,0], sp:6, r:1, size:1, life:.9, col:'#cfe6dc', add:false, op:.55}); X.bits('end_stone', V3(8.6,.3,4.2), 12, {sp:6, up:4}); }]]});

// ---------- Young Dragon: shy on its own islet, fed for a membrane; hurt it and the parent comes ----------
trailer('wild-dragon-young', {...AIR, title:'Young Dragon', dur:22, biome:'end_wastes', still:7.6,
  set(X){
    SET.isle(X, 12, {hill:2, flat:5, deep:7, top:n => n > .8 ? 'worn_end_stone' : n < .1 ? 'ashen_moss' : 'end_stone'});
    SET.far(X, [[-30,-2,-34,9],[34,4,-40,8],[6,-8,-60,13]]);
    SET.strew(X, [['chorus_litter',6],['spore_puff',4]], 10, {clear:(x,z) => Math.hypot(x,z) < 4}); SET.chorus(X, -7, -4, .9);
    X.D = X.mob('wild-dragon@young', {s:.25}); X.M = X.mob('wild-dragon@old', {s:.8}); X.P = X.player(); X.flank = X.P.hold('grazer-flank', .04); X.wing = window.WK.itemModel('wing', .05); X.s.add(X.wing);
  },
  upd(t, X){
    const D = X.D, P = X.P, F = [[0,-15,7,-10],[1.6,-5,6,-2],[3.2,5,5.4,1],[4.4,6,4,-4],[5.6,1,1.4,-3],[6.2,0,.05,-.5]], G = [[13.2,0,.05,-.5],[14.2,-2,3,-3],[15.6,-7,7,-9],[17.5,-16,10,-20],[22,-34,12,-40]];
    if (t < 6.2) D.fly(F, t, {mid:.6, bank:1.6, min:1}); else if (t < 13.2){ D.inner.position.y = 0; D.g.position.set(0,0,-.5); D.g.rotation.set(0,.75,0); } else D.fly(G, t, {mid:.6, bank:1.4, min:1});
    if (t > 5.4 && t < 6.2) D.g.rotation.set(0, lerp(D.fy, .75, seg(t,5.4,6.1)), 0);
    D.seq2([[0,'glide'],[1.4,'fly'],[3,'glide'],[5.4,'hover'],[6.2,'perch_idle'],[7.4,'perch_sniff',1.5],[10.4,'perch_shake',1.4],[12.8,'hurt'],[13.2,'fly']], t, .3); D.hurt(t > 12.8 && t < 13.25 ? 1 : 0);
    X.M.g.visible = t > 14.6; X.M.fly([[14.6,46,20,-52],[17,20,12,-20],[18.6,8,7.4,-4],[20,2,8,8],[22,-14,14,24]], t, {mid:2.4, bank:1.3}); X.M.seq2([[14.6,'fly'],[17,'glide'],[18,'roar'],[20,'fly']], t, .4);
    P.path([[0,5,0,6],[6.4,5,0,6],[8.6,1.7,0,1.1],[12.9,1.7,0,1.1],[14.6,1.7,0,1.1],[17,4,0,3],[22,4,0,3]], t); if (t > 8.4) P.face(t < 14.4 ? D.g.position : X.M.g.position); P.look(t < 14.4 ? D.g.position.clone().add(V3(0,.6,0)) : X.M.g.position); P.g.position.y = t > 6.4 && t < 13 ? -.12 : 0;
    P.parts.right_arm.rotation.x = t > 7 && t < 9.6 ? -1.35 : t > 12.65 && t < 12.9 ? -2 : -.3; X.flank.visible = t < 9.6;
    X.wing.visible = t > 10.9 && t < 12.6; X.wing.position.copy(arc(V3(.4,.8,0), V3(1.2,.35,1), cl((t-10.9)/.5), .7)).y += t > 11.4 ? Math.sin(t*3)*.06 : 0; X.wing.rotation.y = t*1.8;
    X.d = D.g.position.clone().add(V3(0,.7,0)); X.pc = P.g.position.clone().add(V3(0,1.1,0)); X.m = X.M.g.position.clone();
  },
  shots:[[0, {on:X => X.d, a:[-20,2,8], b:[20,6,7], fov:44, follow:9}],[5, {on:X => V3(.8,.9,0), a:[-50,10,6.4], b:[-26,11,5.4], fov:44}],[10.2, {on:X => V3(.7,.7,.3), a:[-10,16,4.6], b:[14,18,4.4], fov:42}],[13.3, {on:X => X.d.clone().lerp(X.pc,.6), a:[24,-4,7], b:[40,-8,9], fov:50}],[15.6, {on:X => X.pc.clone().lerp(X.m,.62), a:[-38,3,9], b:[-22,5,12], fov:58, follow:6}],[19.4, {on:X => X.m, a:[-60,-4,20], b:[-30,-2,24], fov:48}]],
  caps:[[3.4,'An old wild dragon raises one or two.'],[7,'Crouch, and feed it a Grazer Flank.'],[10.5,'Once a day it sheds a Wing Membrane for you.'],[12.9,'Hurt it, though,'],[15.8,'and its parent comes.'],[20.6,'']],
  cues:[[.8,X => X.snd('young_dragon/ambient')],[2,X => X.snd('young_dragon/flap',.7)],[6.2,X => X.emit('poof', V3(0,.1,-.5), {n:8, flat:true, v:[0,.2,0], sp:1.6, size:.35, life:.5, col:'#d8dcb4', add:false, op:.5})],[9.4,X => { X.snd('young_dragon/eat'); X.emit('heart', X.d.clone().add(V3(0,.5,0)), {n:5, r:.4, v:[0,.8,0], sp:.3, life:1, size:.24, add:false}); }],
    [12.8,X => { X.snd('young_dragon/hurt'); X.emit('crit', X.d, {n:10, sp:2.4, v:[0,1,0], size:.2, life:.5, g:5}); }],[13.4,X => X.snd('young_dragon/flap')],[18.1,X => { X.snd('cluster_dragon/roar',1,1.1); X.shake(1.3); }],[18.8,X => X.shake(1)]]});

// ---------- Wyrm: a skein in a grove, a shed scale, and what a blow brings ----------
const GROVE = {biome:'chorus_grove', haze:'#2c5a66', hazeK:.7, top:'#0a262c', fog:[20,80], moteN:110, motes:18, moteCol:'#fff2c0', mote:'end_rod', moteSize:1.6, amb:.44, ambCol:'#d8e2ff', key:.33, keyCol:'#fff6e8', rim:.45, rimCol:'#c58cff', shadow:20, far:80, keyAt:[12,30,16]};
const grove = (X, R=16) => { SET.isle(X, R, {hill:2.4, flat:6, deep:7, top:n => n > .92 ? 'chorus_loam' : n < .05 ? 'breath_moss' : 'end_stone'}); SET.parasol(X, -8, -7, 13, {seed:3}); SET.parasol(X, 8, -9, 17, {seed:9, limbs:4, crown:4}); SET.parasol(X, -13, 3, 12, {seed:14}); SET.chorus(X, 5, -4, 1); SET.chorus(X, -4, -10, 1.1);
  SET.strew(X, [['grove_sprout',9],['chorus_litter',12],['domain_coral',6],['breathbloom',4]], R-2, {clear:(x,z) => Math.hypot(x,z) < 5}); SET.far(X, [[-34,2,-40,8],[30,-6,-46,9],[2,10,-64,10]]); };
window.TRSETS = {AIR, GROVE, grove};
trailer('wyrm', {...GROVE, title:'Wyrm', dur:24, still:9.2,
  set(X){ grove(X); X.W = X.mob('wyrm', {s:1.15}); X.E = [X.mob('wyrm'), X.mob('wyrm', {s:.9})]; X.P = X.player(); X.sw = X.P.hold('sword', .05); X.scale = window.WK.itemModel('wyrm-scale', .05); X.s.add(X.scale); X.glow = X.lamp(V3(), '#6ff0ff', 0, 8); },
  upd(t, X){
    const D = X.W, P = X.P, F = [[0,-16,6,-14],[2.4,-5,4.6,-3],[4.4,2,3.4,3],[6,5,3,0],[7.4,2,2.6,-2],[8.6,.4,2.2,-.6],[13.6,.4,2.2,-.6],[14.6,-1.2,2.8,-1.6],[16.4,-1.2,2.8,-1.6],[17.1,2.4,1.3,2.2],[18.2,5,3.4,2],[19.8,1,4.6,-5],[21.6,-6,5,-4],[24,-18,9,-14]];
    D.fly(F, t, {mid:.5, bank:1.6, min:.8, yaw:t > 7.8 && t < 16.4 ? lerp(t < 8.6 ? D.fy || 0 : t < 14 ? .5 : .5, t < 14 ? .5 : .78, t < 8.6 ? seg(t,7.8,8.6) : seg(t,14,15)) : undefined});
    D.seq2([[0,'swim'],[4.4,'drift'],[7.8,'hover'],[8.8,'shed'],[11,'hover'],[13.6,'hurt'],[14.1,'anger'],[15.1,'hunt'],[16.4,'swoop'],[17,'bite'],[17.6,'swim'],[20,'drift'],[21.6,'swim']], t, .3); D.hurt(t > 13.55 && t < 14 ? 1 : 0);
    X.E.forEach((e, i) => { const o = i ? 1.8 : 1, q = [[0,-19-i*3,7+i,-13-i*3],[3,-7,6.4+i,-6-i*2],[6,3+i*3,6+i*1.5,-5-i],[10,10+i,7+i,-7],[15,2,8+i,-13],[20,-9-i*2,8,-9],[24,-20,10+i,-18]]; e.fly(q.map(k => [k[0]+o, k[1], k[2], k[3]]), t, {mid:.5, min:.8}); e.seq2([[0,'swim'],[6,'drift'],[14,'swim']], t+i*.4); });
    P.path([[0,6,0,6],[10.2,6,0,6],[12.8,2.1,0,1.9],[13.3,2.1,0,1.9],[16.9,2.1,0,1.9],[17.5,3.4,0,3.2],[24,3.4,0,3.2]], t); if (t > 12.6) P.face(D.g.position); P.look(D.g.position); P.parts.right_arm.rotation.x = -.35; const sw = seg(t,13.4,13.56)-seg(t,13.6,13.95); if (sw > 0) P.arm(.35+2*sw,.3*sw); P.hurt(t > 17 && t < 17.45 ? 1 : 0);
    const u = cl((t-10.1)/2.3); X.scale.visible = t > 10.1 && t < 13; X.scale.position.set(.3+Math.sin(u*12)*.6*(1-u), lerp(2.6,.3,u), .2+u*.9+Math.cos(u*9)*.4*(1-u)); X.scale.rotation.set(Math.sin(u*12)*.7*(1-u), t*1.4, 0);
    X.d = D.g.position.clone(); X.hd = D.ready ? D.wpos('head') : X.d; X.pc = P.g.position.clone().add(V3(0,1.1,0)); X.glow.position.copy(X.hd); X.glow.intensity = t > 14.1 && t < 17 ? .8 : .25;
  },
  shots:[[0, {on:X => X.d, a:[-6,8,9], b:[34,12,7.6], fov:46, follow:8}],[5, {on:X => X.d, a:[60,4,6], b:[40,2,5.4], fov:44, follow:6}],[8.6, {on:X => X.d, a:[10,10,5], b:[28,6,4.4], fov:42}],[10.2, {on:X => X.scale.position.clone().lerp(X.d,.35), a:[-14,8,5], b:[4,14,5.4], fov:44}],[13.2, {on:X => X.d.clone().lerp(X.pc,.5), a:[-34,8,6.4], b:[-24,8,5.6], fov:46}],[15, {on:X => X.hd, a:[24,-8,3.4], b:[34,-6,2.6], fov:44, follow:8}],[16.35, {on:X => X.d.clone().lerp(X.pc,.6), a:[-30,12,7], b:[-10,14,7.6], fov:48}],[18.6, {on:X => X.d, a:[20,-4,10], b:[0,-10,12], fov:48}]],
  caps:[[4.4,'Dragon-kin without wings, and peaceful.'],[8.8,'Well fed, it sheds a Wyrm Scale.'],[13.6,'Strike it and it rears up.'],[15.2,'You have a second.'],[16.6,''],[20,'In the sky they fly in skeins.'],[23,'']],
  cues:[[.8,X => X.snd('wyrm/ambient')],[6,X => X.snd('wyrm/ambient',.6,1.1)],[9.8,X => X.snd('wyrm/shed')],[12.4,X => X.emit('end_rod', V3(.5,.35,1.1), {n:8, sp:.6, v:[0,.5,0], size:.16, life:.8})],[13.55,X => { X.snd('wyrm/hurt'); X.shake(.4); X.emit('crit', X.d, {n:12, sp:2.6, v:[0,1,0], size:.22, life:.5, g:5}); }],[14.4,X => X.snd('wyrm/spit',.9)],...[14.3,14.6,14.9,15.2,15.5,15.8].map(a => [a, X => X.emit('dragon_breath', X.hd, {n:5, r:.15, v:[.5,-.1,.5], sp:.4, size:.3, life:.7, col:'#4fc6d6', op:.6})]),[17,X => { X.shake(1); X.emit('crit', X.pc, {n:12, sp:2.6, v:[0,1,0], size:.22, life:.5, g:5}); }]]});

// ---------- Elder Wyrm: tamed, ridden up through the clouds, glides home and coils ----------
trailer('elder-wyrm', {...AIR, title:'Elder Wyrm', dur:26, biome:'wyrm_cradle', haze:'#3f8f9c', hazeK:.75, still:13.4,
  set(X){
    SET.isle(X, 13, {hill:2.4, flat:6, deep:9, top:n => n > .92 ? 'breath_moss' : n < .1 ? 'worn_end_stone' : 'end_stone'}); SET.strew(X, [['breathbloom',8],['domain_coral',7],['stormglass',3]], 11, {clear:(x,z) => Math.hypot(x,z) < 5 || x > 0 && z > 0});
    SET.far(X, [[-34,4,-30,9],[36,14,-26,8],[-10,22,-54,10],[24,-10,-60,12],[-44,-8,14,8],[46,2,20,8]]);
    X.W = X.mob('elder-wyrm', {s:1.25}); X.P = X.player(); X.st = X.P.hold('coral-dust', .035);
  },
  upd(t, X){
    const D = X.W, P = X.P, F = [[0,-26,12,-22],[2.4,-10,7,-8],[4.6,0,1.5,-.6],[5.4,.2,.25,0],[9.4,.2,.25,0],[10.8,1.6,3,3],[12.4,10,10,8],[14.4,22,17,-4],[16.4,10,22,-22],[18.4,-12,21,-16],[20.4,-14,13,4],[22,-4,4,6],[23.2,.4,.3,1],[26,.4,.3,1]];
    const still = t > 4.8 && t < 9.6 || t > 22.8; D.fly(F, t, {mid:.6, bank:1.3, pitch:.9, min:1.4, yaw:still ? lerp(D.fy || 0, t > 20 ? .9 : .7, t > 20 ? seg(t,22.8,23.6) : seg(t,4.8,5.5)) : undefined});
    D.seq2([[0,'glide'],[3.6,'descend'],[4.8,'land'],[6.6,'eat'],[8,'tame'],[9.6,'rise'],[12.4,'ridden'],[14.4,'glide'],[16.2,'ridden'],[18.6,'descend'],[22.4,'land'],[24,'coil',1.2]], t, .4);
    const ride = t > 9 && t < 23.6, sd = D.ready ? D.wpos('body_4') : D.g.position;
    if (!ride){ P.path(t < 12 ? [[0,4.6,0,4],[5.6,4.6,0,4],[6.6,1.9,0,2],[8.4,1.9,0,2],[9,1,0,.6]] : [[23.6,1.4,0,2.2],[24.4,3.2,0,3.4],[26,3.2,0,3.4]], t); if (t > 6.4 && t < 8.6 || t > 24.4) P.face(D.g.position); if (t < 9) P.look(D.g.position); P.parts.right_arm.rotation.x = t > 6.2 && t < 7.6 ? -1.3 : -.3; }
    else { const q = D.g.quaternion, up = V3(0,1,0).applyQuaternion(q); P.g.position.copy(sd).addScaledVector(up, -.32); P.g.quaternion.copy(q); for (const [n,x,z] of [['right_leg',-1.35,.35],['left_leg',-1.35,-.35],['right_arm',-.9,0],['left_arm',-.9,0]]) P.parts[n].rotation.set(x,0,z); P.parts.head.rotation.set(0,0,0); P.parts.hat.rotation.set(0,0,0); }
    if (!ride) { P.g.rotation.x = 0; P.g.rotation.z = 0; }
    X.st.visible = t < 7.4; X.d = D.g.position.clone(); X.hd = D.ready ? D.wpos('head') : X.d; X.pc = P.g.position.clone().add(V3(0,1.1,0));
    if (t > 10 && t < 22) X.pour('w', 10, n => X.emit('cloud', X.d.clone().add(V3((Math.random()-.5)*12,(Math.random()-.5)*7,(Math.random()-.5)*12)), {n:1, r:0, v:[0,0,0], sp:.2, life:1.2, size:.5, col:'#bfeef2', op:.35}));
  },
  shots:[[0, {on:X => X.d, a:[-20,6,15], b:[26,10,12], fov:46, follow:8}],[4.8, {on:X => X.hd.clone().lerp(X.pc,.5), a:[-34,10,6.4], b:[-20,11,5.4], fov:46}],[9.5, {on:X => X.d, a:[80,-4,11], b:[52,-8,13], fov:50, follow:7}],[12.6, {on:X => X.pc, a:[62,14,9], b:[40,6,10], fov:50, follow:9}],[15.8, {on:X => X.pc, a:[196,16,8], b:[230,18,10], fov:58, follow:9}],[19, {on:X => X.d, a:[-40,12,18], b:[-10,16,14], fov:48, follow:6}],[22.8, {on:X => X.d, a:[-20,18,9], b:[4,16,8], fov:46}]],
  caps:[[3.4,'The only Wyrm that carries a rider.'],[6.2,'Coral Dust, a few times over, tames it.'],[9.6,'Forward flies where you look. Jump climbs.'],[15.8,'It needs breath, or the open sky.'],[20.4,''],[23.6,'Crouch, and it rests where you leave it.']],
  cues:[[.9,X => X.snd('elder_wyrm/ambient')],[6.9,X => X.snd('elder_wyrm/eat')],[8.1,X => { X.snd('elder_wyrm/tame'); X.emit('heart', X.hd.clone().add(V3(0,.5,0)), {n:8, r:.7, v:[0,.8,0], sp:.4, life:1.1, size:.28, add:false}); }],[10,X => { X.snd('elder_wyrm/boost'); X.emit('poof', V3(.4,.2,0), {n:22, flat:true, v:[0,.4,0], sp:4, r:1, size:.7, life:.8, col:'#d8f0e8', add:false, op:.5}); }],[17,X => X.snd('elder_wyrm/ambient',.7)],[23.2,X => X.emit('poof', V3(.4,.2,1), {n:14, flat:true, v:[0,.3,0], sp:2.6, r:1, size:.5, life:.7, col:'#d8f0e8', add:false, op:.5})]]});

// ---------- Wyrm Shadow: circles in the dark, stoops, bites; a cat sees it off ----------
trailer('wyrm-shadow', {...GROVE, title:'Wyrm Shadow', dur:20, still:8.3, amb:.42, key:.4, rim:.9, haze:'#3b7a86', top:'#123c44',
  set(X){ grove(X, 14); X.S = [0,1,2].map(i => X.mob('wyrm-shadow', {s:1+i*.05})); X.P = X.player('#4a8f4a'); X.cat = X.mob('cat', {s:.8}); X.lan = X.lamp(V3(1.6,1.2,1.4), '#8fd8ff', .3, 9); X.put(1, 1, 1, 'soul_lantern'); },
  upd(t, X){
    const P = X.P, ring = (a, r, y) => [Math.cos(a)*r, y, Math.sin(a)*r];
    X.S.forEach((S, i) => { const K = []; for (let k=0;k<=26;k++){ const tt = k*.8, a = tt*.75 + i*2.1; K.push([tt, ...ring(a, 7+i, 6.4+i*.8+Math.sin(tt*.6+i)*.5)]); }
      if (i === 0){ for (let q=K.length-1;q>=0;q--) if (K[q][0] > 6.6 && K[q][0] < 12) K.splice(q,1); K.push([8.6,-1.4,4.6,-4],[9.35,.1,1.5,-.5],[10.2,2.4,3.2,3.6],[11.3,7,6,3]); }
      K.sort((a,b) => a[0]-b[0]); if (t > 14.6){ const k = seg(t,14.6,18); K.forEach(q => { q[1] *= 1+k*2.2; q[2] += k*5; q[3] *= 1+k*2.2; }); }
      S.fly(K, t, {mid:.2, bank:1.5, min:1}); S.seq2(i === 0 ? [[0,'circle_left'],[6.8,'glide'],[7.9,'swoop'],[9.25,'bite'],[9.8,'climb'],[11.6,'circle_left'],[14.6,'recoil'],[15.8,'climb']] : [[0,'circle_left'],[14.6+i*.2,'recoil'],[15.8+i*.2,'climb']], t, .25); });
    P.path([[0,-7,0,6],[4.6,0,0,1.2],[9.35,0,0,1.2],[9.8,-.5,0,1.9],[20,-.5,0,1.9]], t); if (t > 5) P.face(X.S[0].g.position); P.look(X.S[0].g.position); P.hurt(t > 9.35 && t < 9.8 ? 1 : 0);
    X.cat.path([[0,9,0,8],[11.4,9,0,8],[13.6,1.6,0,2.6],[20,1.6,0,2.6]], t); if (t > 13.6) X.cat.face(-2.6); X.cat.seq2([[0,'walk'],[13.6,'idle']], t); X.cat.g.visible = t > 11.2;
    X.d = X.S[0].g.position.clone(); X.pc = P.g.position.clone().add(V3(0,1.2,0)); X.c = X.cat.g.position.clone().add(V3(0,.5,0));
  },
  shots:[[0, {on:X => V3(0,6,0), a:[10,-16,15], b:[40,-20,13], fov:48}],[3.4, {on:X => X.pc, a:[-40,4,6], b:[-20,-4,6], fov:48}],[6.4, {on:X => X.d, a:[30,-10,7], b:[70,-2,6], fov:46, follow:9}],[8.6, {on:X => X.pc, a:[112,6,6.4], b:[128,8,6], fov:50}],[11.6, {on:X => X.c, a:[-30,8,4.6], b:[0,6,3], fov:44, follow:7}],[14.4, {on:X => X.c.clone().add(V3(0,1.6,0)), a:[14,-10,6.4], b:[26,-16,8], fov:54}]],
  caps:[[4.2,'They gather where Wyrms fly.'],[7,'One folds, and stoops.'],[11.8,'A tamed cat'],[14.6,'keeps them off.'],[18,'']],
  cues:[[.8,X => X.snd('wyrm_shadow/ambient')],[4,X => X.snd('wyrm_shadow/flap',.8)],[7.9,X => X.snd('wyrm_shadow/swoop')],[9.35,X => { X.snd('wyrm_shadow/bite'); X.shake(.8); X.emit('crit', X.pc, {n:12, sp:2.6, v:[0,1,0], size:.22, life:.5, g:5}); }],[14.7,X => X.snd('wyrm_shadow/hurt')],[15.4,X => X.snd('wyrm_shadow/flap')]]});
}
