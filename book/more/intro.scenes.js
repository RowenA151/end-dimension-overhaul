// The first session, filmed where it happens: a Threshold Stronghold in a snowy wood, its frame, the arrival island, the
// Keeper's hall and the Eyrie, all out of one generated world (places.js).
{
const {film, place, stars, TH, V3, ss, seg, cl, lerp, hn} = window.TR, T = window.TR, HP = T.HEAP, SV = T.SV, DR = T.DR, DF = T.DF, {glide, walk, reach, swap, chest, thing, keep, face} = window.KIT;
const NIGHT = {biome:'end_wastes', cave:true, dig:true, top:'#0a1330', haze:'#3a4f86', hazeK:.55, fog:[14,62], amb:.44, ambCol:'#b4c4ff', skyCol:'#8fb0ff', bounce:'#4a4e6c', key:.5, keyCol:'#bcd0ff', keyAt:[-9,17,-6], rim:.5, rimCol:'#a9c0ff', shadow:22, far:70, motes:2, moteN:2, tint:'#eef2ff', lift:'#070b1c', expo:1.2, glowK:.95};
const snow = (X, at, R=9, n=34) => X.pour('snow', n, k => { for (let i=0;i<k;i++) X.emit('poof', at.clone().add(V3((Math.random()-.5)*2*R, 3 + Math.random()*4, (Math.random()-.5)*2*R)), {n:1, r:0, v:[.35,-1.3,.2], sp:.15, size:.09, life:5, drag:0, add:false, col:'#f4f7ff', op:.9}); });
const eyeTrail = (X, e, k=26) => X.pour('eye', k, n => X.emit('portal', e.position, {n, r:.16, v:[0,.05,0], sp:.4, size:.12, life:.8, col:'#8fffe0'}));
// a thrown Eye of Ender as it hangs in the air: turning, bobbing
const eyeAt = (m, p, t, on=true) => { m.visible = on; m.position.copy(p).y += Math.sin(t*3.1)*.06; m.rotation.y = t*1.9; };

const HOLE = [22.4, 27], LY = 130, CAMK = t => [glide([[0,16,LY+374,-16],[6.8,2,LY+358,-24],[10,0,LY+302,-40],[13,0,LY+96,-52],[19,4,LY+72,-46],[27,-4,LY+20,-46],[33,2,LY-22,-44],[39,-4,LY-40,-36],[46,-4,LY-49,-26]], t), glide([[0,24,LY+372,30],[6.8,14,LY+352,30],[10,4,LY+296,30],[13,0,LY+66,30],[19,0,LY+58,30],[27,0,LY+18,30],[33,0,LY-34,30],[39,0,LY-48,24],[46,0,LY-58,30]], t)];
// ---------- the cover: a dragon over its island ----------
const {air, banks} = window.TRSETS;
film('cover', ['eyrie'], {...window.TRSETS.AIR, biome:'chorus_grove', title:'', haze:'#35637e', hazeK:.8, top:'#0a1b33', fog:[60,210], shadow:46, amb:.42, ambCol:'#dfe0ff', key:.5, keyCol:'#fff0e2', keyAt:[30,36,22], rim:.9, rimCol:'#8fd4ff', cave:true, dig:true, expo:1.14, motes:20, moteN:60, dur:36, still:7.5,
  set(X){ place(X, 'eyrie'); air(X, {top:'#0a1b3c', haze:'#3f7a96', y:-31, pale:'#8fb4d6', deep:'#16305c', glow:'#6a3fa8', near:90, far:260}); X.D = X.mob('cluster-dragon'); X.D.still = true;
    X.R = Array.from({length:19}, (_, i) => { const a = -i/16*6.283 + .8, k = i % 2 ? 1.05 : .95; return [i*36/16, 6 + Math.cos(a)*34*k, 27 + Math.sin(a*2 + 1)*4, 6 + Math.sin(a)*36*k]; }); X.W = [0,1].map(i => { const w = X.mob('wyrm'); w.still = true; return w; });
    banks(X, [[-60,48,-50,16],[30,56,-80,18],[70,50,10,15],[-50,58,40,16],[10,62,0,14],[60,46,70,16],[-90,40,0,18],[0,-34,-40,18],[40,-40,40,16],[-40,-36,30,16],[90,-30,-30,18]], {col:'#a9c4ee', op:.1, near:14}); },
  upd(t, X){ SV.fly(X.D, t, {id:'cv', K:X.R, st:[[0,'FLY']], calls:[[6.6,'look_back']]}); X.W.forEach((w, i) => { if (!w.ready) return; const K = Array.from({length:19}, (_, j) => { const a = j/16*6.283 + i*2.6; return [j*36/16, 6 + Math.cos(a)*(22 + i*9), 13 + i*9 + Math.sin(a*2)*3, 2 + Math.sin(a)*(25 + i*7)]; }); T.SM.go(w, t, {id:'w' + i, K, st:[[-1,'SWIM']]}); }); },
  shots:[[0,{on:X => X.D.c.clone().lerp(V3(4,4,0), .55), at:(X, t, u) => V3(lerp(52,64,u), lerp(4,10,u), lerp(62,44,u)), fov:56, follow:1.2}],[12,{on:X => X.D.c.clone().lerp(V3(-8,12,-24), .55), at:(X, t, u) => V3(lerp(26,8,u), lerp(-6,-2,u), lerp(-66,-72,u)), fov:60, follow:1.2}],[24,{on:X => X.D.c.clone().lerp(V3(0,6,0), .5), at:(X, t, u) => V3(lerp(-34,-56,u), lerp(18,24,u), lerp(62,48,u)), fov:54, follow:1.2}]],
  cues:[[6.8,X => X.snd('cluster_dragon/growl', .5)]], caps:[]});

// ---------- from the sky to the sea ----------
const LAY = [[0,'#34589a'],[8,'#4a74a6'],[11.4,'#5f86a8'],[14,'#2b6472'],[21,'#1d4650'],[27,'#10242e'],[31,'#0b2233'],[37,'#0a1a2a'],[44,'#1a1238']].map(([t, c]) => [t, new TH.Color(c)]);
film('layers', ['column'], {...window.TRSETS.AIR, biome:'hanging_waters', title:'From the sky to the sea', haze:'#22376b', hazeK:1, fog:[40,150], shadow:40, amb:.42, ambCol:'#dfe4ff', key:.46, keyCol:'#fff2e6', keyAt:[-24,34,-30], rim:.5, cave:true, dur:46, still:17.5, expo:1.16, motes:22, moteN:90, tint:'#f2f4ff',
  set(X){ place(X, 'column', {at:[0,LY,0], water:'2fa9bc'}); X.s.background = new TH.Color(); X.sea = window.WK.tearSea(500, '#4a2a86'); X.sea.rotation.x = -Math.PI/2; X.sea.position.set(0, LY - 56.2, 40); X.s.add(X.sea);
    banks(X, [[-30,LY+306,60,22,16],[40,LY+300,50,22,16],[0,LY+296,100,26,16],[-70,LY+302,20,20,14],[70,LY+304,20,20,14],[10,LY+290,10,16,14],[0,LY+282,20,26,18],[-20,LY+270,40,28,18],[24,LY+258,10,24,16],[0,LY+240,30,30,18]], {col:'#dceaf8', op:.2, near:6}); X.sun = X.shaft(V3(-8,LY-6,20), V3(-8,LY-46,24), 9, '#7fd8e6', .12); X.glow = X.lamp(V3(0,LY-48,18), '#6fe0f0', .7, 40);
    X.V = X.mob('sky-dragon'); X.V.still = true; X.Q = [0,1].map(() => X.mob('chime-crawler')); X.cave = [[40,21,55,'#9fe8ff'],[30,20,60,'#c9a4ff']].map(([x, y, z, c]) => X.lamp(V3(x, LY+y, z), c, 0, 22)); },
  upd(t, X){ { const c = t >= HOLE[0] && t < HOLE[1]; window.KIT.mood(X, c ? 'cave' : 'open', c ? {top:'#0a1a20', haze:'#16323c', fog:[12,60], key:.1, amb:.2, rim:.2} : {top:'#22376b', haze:'#22376b', fog:[40,150], key:.46, amb:.42, rim:.5}); } let i = 0; while (i < LAY.length - 2 && LAY[i+1][0] <= t) i++; const c = LAY[i][1].clone().lerp(LAY[i+1][1], ss(seg(t, LAY[i][0], LAY[i+1][0]))); X.s.fog.color.copy(c); X.s.background.copy(c).multiplyScalar(.8);
    const in_ = t >= HOLE[0] && t < HOLE[1]; X.focus = in_ ? V3(36,LY+20,57) : CAMK(t)[1]; if (in_){ X.s.fog.color.set('#16323c'); X.s.background.set('#0a1a20'); } X.s.fog.near = in_ ? 12 : 40; X.s.fog.far = in_ ? 60 : 150; X.cave.forEach((l, k) => { l.intensity = in_ ? [.42,.34][k] : 0; });
    X.V.g.visible = t < 12; if (t < 12) SV.fly(X.V, t, {id:'v', K:[[0,34,LY+368,3],[2.4,22,LY+368,5],[4.8,9,LY+359,9],[7,-3,LY+351,18],[9,-16,LY+338,34],[12,-50,LY+322,50]], st:[[0,'FLY']]});
    X.Q.forEach((q, k) => { q.g.visible = in_; const p = glide([[HOLE[0],[36,41][k],LY+19,[58,56][k]],[HOLE[1],[33.4,38.6][k],LY+19,[57,57.6][k]]], t); p.y = window.KIT.ground(X, p.x, p.z, LY+19.4); q.at(p, -1.9 + k*.5); q.seq2([[0,'walk']], t); }); X.sea.material.map.offset.set(t*.004, t*.006); },
  shots:[[0,{on:(X, t) => CAMK(t)[1], at:(X, t) => CAMK(t)[0], fov:58, dy:0, hand:.5}],
    [HOLE[0],{on:() => V3(38,LY+19.6,56), at:(X, t, u) => V3(lerp(26.4,28.4,u), LY + lerp(21.8,21,u), lerp(61.6,60.6,u)), fov:64}],
    [HOLE[1],{on:(X, t) => CAMK(t)[1], at:(X, t) => CAMK(t)[0], fov:58, dy:0, hand:.5}]],
  cues:[[1.6,X => X.snd('sky_dragon/flap', .8)],[3,X => X.snd('sky_dragon/growl', .8)],[4.6,X => X.snd('sky_dragon/flap', .7)],[HOLE[0]+.8,X => X.snd('chime_crawler/ambient', .8)]], caps:[[.8,'The sky: the dragons’ own islands.'],[8,'The Starveil.'],[13,'The islands, where most of the End’s life is.'],[HOLE[0]+.2,'Under them, caves.'],[28,'The deep: dark shoals, and lakes with nothing under them.'],[37.6,'And at the bottom, a sea of tears. Fall in, and you are home.'],[44.6,'']]});

// ---------- following the Eye ----------
film('fs-eye', ['stronghold'], {...NIGHT, title:'Following the Eye', dur:28, still:13.4,
  set(X){ place(X, 'stronghold', {keep:(x, y, z, b) => y > 9 && !((/spruce/.test(b) || y > 34 && /snow/.test(b)) && (x > 8 && x < 21 && z > -8 && z < 6 || Math.hypot(x - 8, z + 25) < 4 || Math.hypot(x - 13.5, z + 22) < 6.5))});
    X.P = X.player(); X.eye = thing(X, 'eye', .034); X.inHand = X.P.hold('eye', .03);
    X.pil = [[13.6,33,-10.6],[9.2,34,-10.4],[16,33,-5.4]].map(p => { const m = X.mob('pillager'); m.home = V3(...p); return m; }); X.fire = V3(11,33.4,-9); X.lampF = X.lamp(V3(11,34.6,-9), '#ff9a4c', .8, 13); X.air = 'meadow'; },
  upd(t, X){ const P = X.P, e = X.eye; X.air = 'meadow';
    const K = [[0,14.6,30,-27.4],[3.6,14.6,30,-27.4],[5,14.8,30,-26],[10,15,31,-19.2],[10.8,15,31,-18.7],[18.4,15,31,-18.7],[18.5,14.4,32,-4.4],[19.4,14.4,32,-4.4],[21.6,11.3,33,-1.9],[24.2,11.3,33,-1.9],[25.4,11.2,33,-1.05],[28,11.2,33,-1]];
    const E = [[1.62,14.9,31.8,-26.8],[3,14.4,34.4,-22],[5.6,14.6,33.4,-20.4],[10,14.6,34.4,-13.6],[13,14,35.8,-11],[18,12.6,35,-4],[20.4,11.2,34.2,.2],[22.6,11,34,.3],[24.6,11,30.6,.4],[26.4,11,24,.4]], ep = glide(E, t);
    X.focus = walk(P, K, t, X, {look:t < 1.5 ? V3(14.6,34,-14) : t < 22.8 ? ep : V3(11,29,.4), face:t < 4 ? V3(14.6,0,-10) : t > 10.4 && t < 18.4 ? V3(12,0,-9) : t > 21.4 ? V3(11,0,.4) : null}); 
    const th = seg(t, .7, 1.3) - seg(t, 1.55, 1.9); if (t < 2.2) reach(P, th, lerp(2.4, 1.2, seg(t, 1.45, 1.7))); if (t < 1.62) P.swing(t, 1.5); X.inHand.visible = t < 1.6; P.sneak = t > 10.2 && t < 18.45 ? 1 : 0; if (P.sneak) P.g.position.y -= .12;
    eyeAt(e, ep, t, t > 1.62 && t < 26.4); if (e.visible) eyeTrail(X, e, t < 3 ? 60 : 26);
    X.pil.forEach((m, i) => { const h = m.home, r = i === 2 ? 1 : 0, w = i === 2 ? Math.sin(t*.42 + 1) : 0; m.g.position.set(h.x + w*2.2, h.y - .9 + .02, h.z); if (i === 2){ m.g.rotation.y = Math.cos(t*.42 + 1) > 0 ? Math.PI/2 : -Math.PI/2; m.seq2([[0,'walk',.55]], t); } else { m.g.rotation.y = Math.atan2(X.fire.x - h.x, X.fire.z - h.z) + Math.sin(t*.5 + i*2)*.25; m.seq2([[0,'idle',1,i*2.3]], t); } });
    X.lampF.intensity = .75 + Math.sin(t*11)*.09 + Math.sin(t*17.3)*.07; X.pour('smoke', 5, n => X.emit('poof', V3(11,33.9,-9), {n, r:.2, v:[.15,1.1,.1], sp:.15, size:.5, life:4, drag:.15, grow:1.6, add:false, col:'#8b8794', op:.34})); X.pour('spark', 7, n => X.emit('flame', V3(11,33.4,-9), {n, r:.25, v:[0,.7,0], sp:.25, size:.13, life:.8}));
    snow(X, S(t, X)); },
  shots:[[0,{on:X => X.P.g.position.clone().add(V3(-.1,1.5,.6)), a:[158,-4,3.7], b:[172,-10,3.1], fov:52, hand:1.4}],
    [4.3,{on:X => X.P.g.position.clone().add(V3(0,1.2,1.1)), a:[-62,10,6], b:[-92,7,5.2], fov:46}],
    [10.1,{on:() => V3(12.4,33.7,-9.6), at:(X, t, u) => V3(lerp(17,16.7,u), lerp(33.1,32.9,u), lerp(-21.8,-21.2,u)), fov:46, fov2:38, hand:1.2, focus:() => V3(12,33.5,-9.5)}],
    [15,{on:X => V3(11,33.9,-9.6), at:(X, t, u) => V3(lerp(14.2,13.7,u), 33.4, lerp(-5.6,-6,u)), fov:46, focus:() => V3(11,34,-9.6)}],
    [18.5,{on:X => V3(11.7,34,-1), at:(X, t, u) => V3(lerp(15.6,15,u), lerp(33.3,33.9,u), lerp(1.9,1.4,u)), fov:52}],
    [23.4,{on:() => V3(11.4,33.3,-.6), at:(X, t, u) => V3(11.35, lerp(28.6,25.6,u), .75), fov:62, hand:.6}]],
  cues:[[1.5,X => X.snd('player/swing')]],
  caps:[[.8,'Throw an Eye of Ender, and follow it.'],[10.4,'It does not lead to a stronghold. It leads to something smaller, and pillagers got here first.'],[18.8,'Over the old stair, it drops.'],[24.6,'And down you go.'],[27.4,'']]});
const S = (t, X) => X.focus || V3(12,32,-12);
let dot = null; const DOT = () => { if (dot) return dot; const c = document.createElement('canvas'); c.width = c.height = 32; const g = c.getContext('2d'), r = g.createRadialGradient(16,16,0,16,16,16); r.addColorStop(0,'#fff'); r.addColorStop(.16,'rgba(255,255,255,.75)'); r.addColorStop(.4,'rgba(255,255,255,.16)'); r.addColorStop(1,'rgba(255,255,255,0)'); g.fillStyle = r; g.fillRect(0,0,32,32); return dot = new TH.CanvasTexture(c); };

// ---------- the map and the frame ----------
const CELLAR = {biome:'end_wastes', cave:true, top:'#0b0a10', haze:'#1a1620', hazeK:.6, fog:[10,34], amb:.3, ambCol:'#b9bfe0', key:.12, keyCol:'#ffe8d0', keyAt:[3,14,5], shadow:14, rim:.35, rimCol:'#7f96e0', fill:.34, fillCol:'#dfe4ff', motes:7, moteN:40, moteCol:'#ffdcae', tint:'#f1f2ff', lift:'#0a0a16', expo:1.2, glowK:1.05, bloom:.9};
const EMPTY = 'threshold_frame#stronghold2', FULL = 'threshold_frame#stronghold1', SOCK = [[11,1,41],[13,1,42]];
film('fs-frame', ['stronghold'], {...CELLAR, title:'The map and the frame', dur:33, still:27.6,
  set(X){ place(X, 'stronghold', {keep:(x, y, z, b) => z > 20 && y < 12 && y > -4 && keep([8,1,35], ...SOCK)(x, y, z) && b !== 'cobweb'});
    X.P = X.player(); X.box = chest(X, 8, 1, 35, Math.PI/2, 'chest#stronghold1'); X.socks = SOCK.map(c => swap(X, ...c, EMPTY, FULL)); X.map = X.P.hold('chart', .05); X.eyeH = X.P.hold('eye', .03); X.prize = thing(X, 'chart', .042);
    X.stars = stars(X, V3(11.5,.76,42.5), 2, 2); X.up = X.lamp(V3(11.5,1.8,42.5), '#7ff0e0', 0, 11); X.shaft1 = X.shaft(V3(11.5,.8,42.5), V3(11.5,6.4,42.5), 2.1, '#6fe8dc', 0); },
  upd(t, X){ const P = X.P, K = [[0,11.2,0,28.6],[2.8,10.6,0,34.6],[3.4,9.75,0,35],[9.8,9.75,0,35],[10.4,10.4,0,35.4],[13.4,11.3,0,38.2],[15,11.35,1,39.8],[19.4,11.35,1,39.8],[20.4,13.4,1,39.7],[21.6,14.45,.5,41.3],[25.6,14.45,.5,41.3],[27.2,13.4,.5,40.3],[28.6,11.5,1,39.9],[30.5,11.5,1,39.9],[31.3,11.5,1.6,41.9],[31.7,11.5,.4,42.4],[33,11.5,-2,42.5]];
    const p = walk(P, K, t, X, {ground:t < 30.4, look:t < 2.4 ? V3(8,1,35) : t < 5.6 ? V3(8,.9,35) : t < 9.8 ? V3(9.1,1.1,35) : t < 14.4 ? V3(11.5,4,49) : t < 18.8 ? V3(11,.9,41) : t < 21 ? V3(12.4,1,42) : t < 24.6 ? V3(13,.9,42) : V3(11.5,.6,42.6), face:t > 2.9 && t < 9.9 ? V3(8,0,35) : t > 14.4 && t < 19.4 ? V3(11,0,42) : t > 21 && t < 25.6 ? V3(13,0,42) : t > 28.4 ? V3(11.5,0,43) : null}); X.focus = p;
    const op = seg(t, 3.6, 4.3) - seg(t, 9.2, 9.8); X.box.open(ss(op)); reach(P, Math.max(seg(t, 3.4, 3.8) - seg(t, 5.1, 5.6), 0), 1.25);
    X.prize.visible = t > 4 && t < 5.5; const g = ss(seg(t, 4.3, 5.4)); X.prize.position.set(lerp(8,9.1,g), lerp(.55,1.25,g) + Math.sin(g*3.14)*.3, 35); X.prize.rotation.y = Math.PI/2 + g*.6; X.prize.rotation.x = -.5;
    X.map.visible = t >= 5.5 && t < 13; if (X.map.visible) reach(P, 1, 1.05); X.eyeH.visible = t > 13.4 && t < 17.1 || t > 19.8 && t < 23.6;
    reach(P, seg(t, 16, 16.8) - seg(t, 17.6, 18.2), 1.1); reach(P, seg(t, 22.5, 23.3) - seg(t, 24.1, 24.7), 1.1);
    X.socks[0](t > 17.05); X.socks[1](t > 23.55); const lit = t > 24.3 ? .15 + .85*ss(seg(t, 24.3, 25.6)) : 0, wv = lit*(1 + Math.sin(t*2.3)*.12);
    X.stars.k(lit); X.up.intensity = wv*1.15; X.shaft1.material.uniforms.o.value = wv*.2; if (lit) X.pour('rise', 26*lit, n => X.emit('portal', V3(11.5,.9,42.5), {n, r:1.1, flat:true, v:[0,1.3,0], sp:.2, size:.13, life:1.7, col:'#9ff5e6'})); },
  shots:[[0,{on:X => X.P.g.position.clone().add(V3(-.4,1.2,1.4)), at:(X, t, u) => V3(lerp(14.3,13.8,u), lerp(2.6,2.2,u), lerp(35.6,35.2,u)), fov:54}],
    [3.3,{on:() => V3(8.2,.95,35), at:(X, t, u) => V3(lerp(9.2,8.9,u), lerp(1.9,1.75,u), lerp(33.2,33.5,u)), fov:46, focus:() => V3(8.4,.9,35)}],
    [5.8,{on:X => V3(9.35,1.32,35), at:(X, t, u) => V3(lerp(8.5,8.7,u), lerp(2,1.85,u), lerp(33.9,34.1,u)), fov:44, fov2:38, hand:.5}],
    [10,{on:X => X.P.g.position.clone().add(V3(0,1.3,2)), at:(X, t, u) => V3(lerp(11.9,11.7,u), lerp(2.2,2.1,u), lerp(33.2,34.6,u)), fov:56}],
    [14,{on:() => V3(11.2,1.7,40.8), at:(X, t, u) => V3(lerp(8.7,9,u), lerp(2.5,2.2,u), lerp(43.4,43,u)), fov:50}],
    [19.4,{on:() => V3(12.8,1.3,42), at:(X, t, u) => V3(lerp(9.5,10,u), lerp(2.1,1.6,u), lerp(45,44.6,u)), fov:46}],
    [24.3,{on:() => V3(11.6,1.1,42), at:(X, t, u) => V3(lerp(8.9,9.3,u), lerp(4.6,3.9,u), lerp(47.4,46.6,u)), fov:54}],
    [28.4,{on:() => V3(11.5,.9,42.2), at:(X, t, u) => V3(11.5, lerp(3,2.4,u), lerp(47.2,45.6,u)), fov:50, fov2:62}],
    [31,{on:() => V3(11.5,.5,42.6), at:(X, t, u) => V3(11.6, lerp(6,3.2,u), 42.2), fov:56, roll2:22}]],
  cues:[[17.05,X => { X.flash(V3(11,1.4,41), '#8fffe0', 1.6, .5); X.emit('portal', V3(11,1.1,41), {n:16, r:.2, v:[0,.8,0], sp:.9, size:.14, life:.9, col:'#9ff5e6'}); X.snd('threshold_frame/eye'); }],
    [23.55,X => { X.flash(V3(13,1.4,42), '#8fffe0', 1.6, .5); X.emit('portal', V3(13,1.1,42), {n:16, r:.2, v:[0,.8,0], sp:.9, size:.14, life:.9, col:'#9ff5e6'}); X.snd('threshold_frame/eye'); }],
    [24.4,X => { X.flash(V3(11.5,1.6,42.5), '#aef8ea', 3.2, 1.1); X.shake(.5); X.snd('threshold_frame/light'); X.emit('portal', V3(11.5,.9,42.5), {n:60, r:1, flat:true, v:[0,2.6,0], sp:1.2, size:.16, life:1.5, col:'#9ff5e6'}); }],
    [31.6,X => { X.flash(V3(11.5,1.2,42.5), '#d8fff6', 4, .8); X.emit('portal', V3(11.5,.9,42.5), {n:50, r:.8, v:[0,3,0], sp:2, size:.16, life:1, col:'#c9fff2'}); }]],
  caps:[[.8,'In the storeroom, a chest.'],[5.4,'A chart: a ring of strongholds. Over the middle one, in the End, lives a dragon.'],[10.4,'Next door stands the frame. Someone left two Eyes in it.'],[16,'It wants two more.'],[24.5,'The way is open.'],[31,'']]});

// ---------- a quiet room ----------
const OPEN = {...window.TRSETS.AIR, biome:'end_wastes', haze:'#2c6a74', hazeK:.55, top:'#071c22', shadow:20, amb:.4, ambCol:'#e4dcfa', key:.42, keyCol:'#fff0ea', keyAt:[14,22,12], cave:true, dig:true, fog:[24,96], moteN:60, motes:14};
const SHUT = 'rift_gate#arrival2', LIT = 'rift_gate#arrival1';
film('fs-arrival', ['arrival'], {...OPEN, title:'A quiet room', dur:32, still:16.4,
  set(X){ place(X, 'arrival', {keep:keep([-2,4,-2])}); X.P = X.player(); X.gate = swap(X, -2, 4, -2, SHUT, LIT); X.pearl = X.P.hold('pearl', .03); X.fly1 = thing(X, 'pearl', .03);
    X.frame = stars(X, V3(4.5,2.76,1.5), 2, 2); X.up = X.lamp(V3(4.5,4,1.5), '#7ff0e0', .5, 9); T.gate(X, -9, 5, -9); X.gl = X.lamp(V3(-9,4.6,-7.6), '#b98cff', .35, 8); },
  upd(t, X){ const P = X.P, K = [[0,4.5,2.4,1.5],[.7,4.5,2.9,1.5],[1.5,2.3,2,1.8],[4.4,1.4,2,2.6],[8.6,1.4,2,2.6],[10.6,-2,2,1.5],[15.4,-2,2,1.5],[16.2,0,2,3],[18.4,2.9,2,7],[21.6,3,3,14.4],[23.8,3,3,14.6],[23.81,-9,3,-3.4],[25.6,-9,3,-5],[33,-9,3,-5]];
    const g = V3(-2,3.6,-2), far = V3(-9,4.6,-9), gone = t > 28.35; X.focus = walk(P, K, t, X, {ground:t > .9, look:t < 2 ? V3(-2,4,8) : t < 4.6 ? V3(3,lerp(4,12,seg(t,3,4.4)),-9) : t < 6.4 ? V3(9,11,-4) : t < 16 ? g : t < 22 ? V3(3,2.6,30) : t < 23.8 ? V3(20,9,40) : far, face:t > 2 && t < 8.6 ? V3(lerp(2,-1,seg(t,6.4,7.4)),0,-9) : t > 10.4 && t < 15.5 ? g : t > 24 ? far : null});
    P.g.visible = !gone; if (t < .9) P.g.position.y = lerp(1.2, 2.78, ss(seg(t, 0, .7)));
    const r = (seg(t, 11.4, 12) - seg(t, 14.6, 15.2)); if (t > 11.3 && t < 15.3) reach(P, r, 1.35 + Math.sin(t*9)*.05*seg(t,12.2,12.4)); X.gate(false);
    X.gate.m[0].position.set(-2 + (t > 12.2 && t < 13 ? Math.sin(t*46)*.02 : 0), 3.5, -2);
    X.pearl.visible = t > 24.2 && t < 26.62; if (t > 25.4 && t < 27.2){ reach(P, seg(t,25.6,26.3) - seg(t,26.55,26.9), lerp(2.5, 1.1, seg(t,26.45,26.7))); P.swing(t, 26.5); }
    const f = seg(t, 26.62, 27.5); X.fly1.visible = f > 0 && f < 1; X.fly1.position.set(-9, lerp(4.5,4.5,f) + Math.sin(f*3.14)*.7, lerp(-5.4,-8.4,f)); X.fly1.rotation.y = t*9; if (X.fly1.visible) X.pour('tr', 40, n => X.emit('portal', X.fly1.position, {n, r:.1, sp:.2, size:.12, life:.6, col:'#8fffe0'}));
    X.up.intensity = .5*(1 - .7*seg(t,2,6)); X.pour('fr', t < 2 ? 40 : 9, n => X.emit('portal', V3(4.5,2.8,1.5), {n, r:.9, flat:true, v:[0,.9,0], sp:.2, size:.12, life:1.5, col:'#9ff5e6'})); X.pour('gt', 10, n => X.emit('portal', far, {n, r:.7, v:[0,-.2,0], sp:.3, size:.12, life:1.4, col:'#c39bff'})); X.gl.intensity = .35 + (t > 27.4 ? Math.max(0, 1.6 - (t - 27.4)*1.1) : 0); },
  shots:[[0,{on:X => V3(4.1,3.7,1.7), at:(X, t, u) => V3(lerp(.7,.2,u), lerp(3,3.2,u), lerp(5.4,5.9,u)), fov:52}],
    [2.8,{on:X => X.P.g.position.clone().add(V3(0,1.6,-.6)), at:(X, t, u) => V3(lerp(2.6,2.2,u), lerp(3.1,2.7,u), lerp(5.4,5.9,u)), fov:64, fov2:72, dy:1.1}],
    [6.5,{on:() => V3(0,3,-.6), at:(X, t, u) => V3(lerp(4.6,3.2,u), lerp(6.8,5.4,u), lerp(6.6,5.8,u)), fov:52}],
    [10.6,{on:() => V3(-1.9,3.6,-1.2), at:(X, t, u) => V3(lerp(-.1,-.5,u), lerp(4.5,4.2,u), lerp(3.7,3.3,u)), fov:50, focus:() => V3(-2,3.6,-1.6)}],
    [13.2,{on:() => V3(-1.9,3.5,-1.8), at:(X, t, u) => V3(lerp(-.4,-.6,u), lerp(3.9,3.8,u), lerp(-.5,-.6,u)), fov:46, focus:() => V3(-1.8,3.6,-1.6)}],
    [15.5,{on:X => X.P.g.position.clone().add(V3(0,1.2,0)), at:(X, t, u) => V3(lerp(6.4,7.4,u), lerp(4.6,5.4,u), lerp(17.6,19,u)), fov:50}],
    [19.6,{on:X => V3(1,4,6), at:(X, t, u) => V3(lerp(9,15,u), lerp(6,13,u), lerp(23,33,u)), fov:52}],
    [23.8,{on:() => V3(-9,4.6,-7.4), at:(X, t, u) => V3(lerp(-6.4,-6.9,u), lerp(4.6,4.4,u), lerp(-.6,-1.2,u)), fov:50}],
    [28.2,{on:() => V3(-9,4.6,-8.6), at:(X, t, u) => V3(-9, lerp(4.9,4.7,u), lerp(-3.4,-6.6,u)), fov:48, fov2:40}]],
  cues:[[.25,X => { X.snd('rift/arrive'); X.flash(V3(4.5,3.4,1.5), '#aef8ea', 1.6, .8); X.emit('portal', V3(4.5,3,1.5), {n:40, r:.8, flat:true, v:[0,2,0], sp:1, size:.15, life:1.2, col:'#9ff5e6'}); }],[12.2,X => { X.shake(.25); X.emit('crit', V3(-1.6,3.6,-1.5), {n:9, r:.2, sp:1.2, g:4, size:.1, life:.5, col:'#ffd98a'}); X.snd('threshold_keeper/pull', .5, 1.4); }],
    [26.5,X => X.snd('player/swing')],[27.5,X => { X.snd('rift/wake'); X.flash(V3(-9,4.6,-8), '#c9a4ff', 2.4, .9); X.emit('portal', V3(-9,4.6,-8.4), {n:46, r:.4, sp:2.4, size:.16, life:1, col:'#d3b4ff'}); }],[28.35,X => { X.snd('rift/travel'); X.emit('portal', V3(-9,4,-5), {n:70, r:.5, v:[0,.5,-2], sp:1.4, size:.16, life:1, col:'#d3b4ff'}); X.flash(V3(-9,4.2,-5), '#c9a4ff', 1.6, .5); }]],
  caps:[[1,'A roofless room on an island in the dark.'],[6.6,'One gate leads to the dragon. It is chained.'],[13.4,'It wants a key.'],[15.8,''],[23.9,'The gate outside is open. Throw a pearl.'],[28.6,'']]});

// ---------- the Keeper ----------
const TOMB = {biome:'end_wastes', cave:true, haze:'#141226', hazeK:.55, top:'#07060d', fog:[12,44], amb:.24, ambCol:'#c4b8ee', skyCol:'#8f96d8', bounce:'#40354e', key:.4, keyCol:'#e8dcff', keyAt:[-3,16,5], fixKey:true, shadow:17, rim:.35, rimCol:'#93a4ff', fill:.2, fillCol:'#dccdf4', tint:'#f6f0ff', lift:'#080814', motes:9, moteN:70, moteCol:'#b9cfe0', expo:1.22, bloom:.95};
const HITS = [20.2,20.8,21.4,24.5];
film('fs-keeper', ['keeper'], {...TOMB, title:'The Keeper', dur:36, still:9.7, slow:[[24.35,24.65,.4]],
  set(X){ place(X, 'keeper', {keep:(x, y, z) => y > -4 && y < 12 && z > -16 && z < 17}); X.K = X.mob('threshold-keeper'); X.K.still = X.K.stiff = true; X.P = X.player(); X.sw = X.P.hold('sword', .05); X.key2 = thing(X, 'trial-key', .045); X.inKey = X.P.hold('trial-key', .04);
    X.key2.traverse(m => { if (m.isMesh){ m.material = m.material.clone(); m.material.emissive = m.material.color.clone().multiplyScalar(.5); if (m.material.map) m.material.emissiveMap = m.material.map; } });
    X.lans = [[4,5,1],[-4,5,1],[0,5.4,-5]].map(p => X.lamp(V3(...p), '#a9c0ff', .55, 11)); X.eye = X.lamp(V3(), '#6fffd6', 0, 8); X.sun = X.shaft(V3(-1.5,9.4,2.6), V3(0,0,0), 2.4, '#a9b9ff', .16); },
  upd(t, X, dt){ const K = X.K, P = X.P;
    const PK = [[0,0,0,-13.4],[4.4,.1,0,-7.6],[6.2,.1,0,-7.2],[8.8,-.1,0,-7.2],[9.8,-.6,0,-7.6],[12.4,2.4,0,-4.8],[13.5,2.6,0,-4.4],[14,4.4,0,-1.2],[15.6,4.4,0,-.6],[16.6,2,0,3.6],[17.1,2,0,3.6],[17.75,3,0,6],[19.2,3,0,6],[19.95,1.2,0,2],[22,1.2,0,2],[22.8,2.2,0,4.4],[23.8,2.2,0,4.4],[24.5,1,0,1.9],[25.4,1.8,0,3.5],[29.8,1.8,0,3.5],[31.4,.7,0,2.2],[36,.7,0,2.2]];
    const kp = V3(0, 0, 0), pp = glide(PK, t), yawTo = p => Math.atan2(p.x - kp.x, p.z - kp.z), want = t < 9.6 ? Math.PI : yawTo(pp); K.fa = dt > 0 && K.fa !== undefined ? K.fa + Math.atan2(Math.sin(want-K.fa), Math.cos(want-K.fa))*(1 - Math.exp(-dt*(t > 13 && t < 14.6 || t > 16.8 && t < 18.4 ? .5 : 4.5))) : want;
    K.at(kp, K.fa); if (K.ready && !X.lie){ X.lie = HP.rig(K, HP.HEAP); X.wreck = HP.rig(K, HP.HEAP.map(h => [h[0], h[1]*1.1, h[2]+.3, h[3]+.2, h[4]-.7, h[5]])); } K.seq2([[0,'emerge',1e-6],[9.3,'combat_stance'],[9.7,'glare',1.4],[11,'combat_stance'],[12.65,'slam'],[14.9,'combat_stance'],[16.1,'sweep'],[17.7,'combat_stance'],[18.6,'vulnerable',.85],[21.6,'phase_shift'],[22.8,'combat_stance'],[23.4,'vulnerable'],[24.6,'death']], t, .18);
    if (K.ready && (t < 9.3 || t > 24.6)){ K.M.bones.root.position.y = K.M.rest.root.p.y; K.g.position.y = 0;
      if (t < 9.3) HP.loose(K, X.lie, (n, p, q, L) => { const a = (HP.ASM[n] - 4.95) + 5.4, u = cl((t - a)/HP.AT), j = t > 4 && u < 1 ? seg(t,4,5.4)*.028 : 0; if (u >= 1) return null; const e = u*u*u; return {p:L.p.clone().lerp(p, e).add(V3(Math.sin(t*41+a*9)*j, Math.abs(Math.sin(t*37+a*5))*j + Math.sin(Math.PI*Math.sqrt(u))*.7*(1-u*.4), Math.sin(t*43+a*3)*j)), q:L.q.clone().slerp(q, Math.pow(u,1.4))}; });
      else HP.loose(K, X.wreck, (n, p, q, L) => { const u = t - 24.6 - HP.FALL[n]; if (u <= 0) return null; const h = Math.max(.1, p.y - L.p.y), D = Math.sqrt(2*h/13), v = u/D; if (v < 1) return {p:V3(lerp(p.x,L.p.x,v), p.y - h*v*v, lerp(p.z,L.p.z,v)), q:q.clone().slerp(L.q, v*v*.85)}; const w = u - D; return {p:L.p.clone().add(V3(0, Math.exp(-w*7)*Math.abs(Math.sin(w*13))*.16, 0)), q:q.clone().slerp(L.q, 1 - .15*Math.exp(-w*9)*Math.cos(w*20))}; });
      K.g.updateMatrixWorld(true); } K.hurt(HITS.some(h => t > h && t < h + .2) ? .6 : 0);
    const eye = K.ready ? K.wpos('head').add(V3(Math.sin(K.fa)*.6, .1, Math.cos(K.fa)*.6)) : V3(0,3,0), lit = t < 8.9 ? 0 : t < 9.3 ? (hn(t*18|0,2,2) > .5 ? 1 : .1) : t < 27 ? 1 : Math.max(0, 1 - (t-27)/1.4)*(hn(t*14|0,3,3) > .4 ? 1 : .3); X.eye.position.copy(eye); X.eye.intensity = lit*.8;
    X.focus = walk(P, PK, t, X, {look:t < 24.6 ? eye : t < 29.4 ? V3(0,lerp(2.4,.4,seg(t,25,27)),0) : X.key2.position, face:t > 8.2 && t < 29.4 ? kp : t > 31.2 ? V3(0,0,1) : null}); X.sw.visible = t > 9 && t < 29.6;
    if (t > 13.55 && t < 14.05){ const u = seg(t,13.55,14.05); P.g.rotation.x = 6.283*ss(u); P.g.position.y += Math.sin(u*Math.PI)*.75; } // out from under the fists
    if (t > 17.1 && t < 18.9){ const u = cl((t-17.1)/.65), w = cl((t-17.95)/.8); P.g.rotation.x = -1.35*(u < 1 ? ss(u) : 1 - ss(w)); P.g.position.y += Math.sin(u*Math.PI)*1.3 + (u < 1 ? 0 : .2*(1 - ss(w))); P.parts.right_arm.rotation.x = -2.2*(1 - ss(w)); P.parts.left_arm.rotation.x = -1.9*(1 - ss(w)); }
    for (const h of HITS){ const u = (t - h + .32)/.56; if (u > 0 && u < 1){ P.g.position.y += Math.sin(u*Math.PI)*(h > 24 ? 1.2 : .4); if (h > 24) P.parts.right_arm.rotation.x = -2.6*(1 - seg(t, h - .1, h + .02)) - .6; } if (h < 24) P.swing(t, h - .13); }
    X.lans.forEach((l, i) => { l.intensity = .55 + Math.sin(t*2.1 + i*2)*.05; });
    if (t > 5.3 && t < 9) X.pour('dst', 22, n => { for (let i=0;i<n;i++) X.emit('poof', V3((Math.random()-.5)*2, .4 + Math.random()*3.4, (Math.random()-.5)*1.6), {n:1, r:0, v:[0,-.7,0], sp:.3, size:.36, life:1.1, add:false, op:.42, col:'#cfc6b4'}); });
    for (const [a, b] of [[12.6,13.5],[16.2,17.05]]) if (t > a && t < b) X.pour('jmp', 20 + 60*seg(t,a,b), n => { for (let i=0;i<n;i++){ const q = Math.random()*6.283, r = Math.sqrt(Math.random())*4.4; X.bits('end_stone_bricks', V3(Math.cos(q)*r, .1, Math.sin(q)*r), 1, {sp:.5, up:1.2 + seg(t,a,b)*2}); } });
    if (t > 13.55 && t < 14.1 || t > 17.1 && t < 17.5) X.pour('swp', 120, n => { for (let i=0;i<n;i++){ const q = Math.random()*6.283, r = 1.4 + Math.random()*3; X.emit('poof', V3(Math.cos(q)*r, .2, Math.sin(q)*r), {n:1, r:.1, v:[Math.cos(q)*3,.8,Math.sin(q)*3], sp:.4, size:.6, life:.8, add:false, op:.55, col:'#d3ccba'}); } });
    if (t > 9.7 && t < 11) X.pour('gz', 60, n => { for (let i=0;i<n;i++){ const o = V3(Math.random()-.5, Math.random()-.5, Math.random()-.5).normalize().multiplyScalar(1.8); X.emit('end_rod', eye.clone().add(o), {n:1, r:0, v:o.multiplyScalar(-2.6).toArray(), sp:0, size:.11, life:.38, col:'#8fffe0'}); } });
    const up = seg(t, 32, 32.7), ku = cl((t - 28.4)/.55); X.key2.visible = t > 28.4 && t < 32.7; X.key2.position.set(0, .55 + Math.sin(ku*Math.PI)*1 + Math.sin(t*2.6)*.06, 1.2); X.key2.rotation.y = t*2.2; if (X.key2.visible) X.pour('ky', 9, n => X.emit('end_rod', X.key2.position, {n, r:.25, v:[0,.4,0], sp:.3, size:.09, life:.7, col:'#ffe9a8'}));
    if (t > 31.8) reach(P, seg(t,31.8,32.4), lerp(.9, 1.5, up)); X.inKey.visible = t >= 32.7; },
  shots:[[0,{on:() => V3(0,2,0), at:(X, t, u) => V3(lerp(.7,.5,u), lerp(2.6,2.2,u), lerp(-15,-11.6,u)), fov:54, focus:() => V3(0,2,0)}],
    [4.4,{on:() => V3(0,1.5,0), at:(X, t, u) => V3(lerp(-3,-2.6,u), lerp(1.1,1.5,u), lerp(-4.4,-4.9,u)), fov:56, dy:.3}],
    [8.7,{on:X => V3(.1,2.1,-2), at:(X, t, u) => V3(lerp(.9,.8,u), lerp(1.75,1.6,u), lerp(-9.6,-9.3,u)), fov:54, hand:2}],
    [12.2,{on:X => V3(1.2,1.6,-1.8), at:(X, t, u) => V3(lerp(-2.4,-2,u), lerp(3.1,2.7,u), lerp(-6.2,-6,u)), fov:64, hand:3}],
    [15.4,{on:X => V3(.8,1.7,2), at:(X, t, u) => V3(lerp(-1.6,-1.2,u), lerp(1.4,1.6,u), lerp(6.2,6.4,u)), fov:66, hand:3}],
    [19,{on:X => V3(.5,1.9,.9), at:(X, t, u) => V3(lerp(-3.6,-3,u), lerp(1.5,1.7,u), lerp(4.4,4.8,u)), fov:54, hand:2}],
    [23.2,{on:X => V3(.5,2,.9), at:(X, t, u) => V3(lerp(4.6,4.2,u), lerp(1,.9,u), lerp(.4,0,u)), fov:62, hand:2.4}],
    [25,{on:() => V3(0,1.4,.4), at:(X, t, u) => V3(lerp(-2.6,-2,u), lerp(2.2,1.8,u), lerp(5.9,5.7,u)), fov:60}],
    [29.4,{on:X => V3(.3,1,1.6), at:(X, t, u) => V3(lerp(-2,-1.7,u), lerp(1.1,1.4,u), lerp(3.9,3.6,u)), fov:46, focus:X => X.key2.position}]],
  cues:[[5.3,X => X.snd('threshold_keeper/awaken')],[8.9,X => { X.snd('threshold_keeper/eye_opens'); X.shake(.7); }],[13.5,X => { X.snd('threshold_keeper/slam'); X.shake(3); X.bits('end_stone_bricks', V3(1.1,.3,-2.1), 26, {sp:7, up:6}); }],[17.1,X => { X.snd('threshold_keeper/attack'); X.shake(1.6); }],
    ...HITS.map(h => [h, X => { X.snd('player/swing'); X.snd('threshold_keeper/hurt', .8); X.emit('crit', X.K.g.position.clone().add(V3(.3,2,.7)), {n:14, r:.3, sp:4, g:6, size:.14, life:.5, col:'#fff2c0'}); X.shake(.6); }]),[24.7,X => X.snd('threshold_keeper/death')],...[25.9,26.6,27.3].map(a => [a, X => { X.shake(1); X.emit('poof', V3(0,.4,0), {n:26, flat:true, r:1, v:[0,.6,0], sp:2.6, size:.6, life:1.1, add:false, op:.5, col:'#cfc6b4'}); }]),[28.4,X => { X.flash(V3(0,1,1.2), '#ffe9a8', .9, .6); X.snd('hoard_crystal/form', .6); }]],
  caps:[[1,'At the bottom of the shaft, a tiled hall and a heap of stone.'],[6,'It gets up.'],[12.4,'It slams. Get clear.'],[16.2,'It swings its chain low. Keep back.'],[18.8,'After a sweep its Eye lies bare. Strike now.'],[25.2,''],[29.6,'What it kept: the key.']]});

// ---------- the kill ----------
const EYRIE = {...window.TRSETS.AIR, biome:'chorus_grove', haze:'#2f6f80', hazeK:.7, top:'#0a2233', fog:[50,170], shadow:34, amb:.42, ambCol:'#dfe0ff', key:.44, keyCol:'#fff0e2', keyAt:[22,34,16], rim:.7, rimCol:'#8fd4ff', cave:true, dig:true, expo:1.16, motes:3, moteN:16};
const RING = [[-1,-12,-65],[7,-12,-61],[8,-12,-52],[-7,-12,-51],[1,-12,-47]];
film('fs-kill', ['eyrie'], {...EYRIE, title:'The kill', dur:37, still:12.2, slow:[[12.1,12.5,.35]],
  set(X){ place(X, 'eyrie', {keep:keep(...RING)}); X.D = X.mob('cluster-dragon'); X.D.still = true; X.P = X.player(); X.P2 = X.player('ari'); X.P3 = X.player('zuri'); X.sw = X.P.hold('sword', .05); X.P2.hold('sword', .05); X.P3.hold('sword', .05);
    DF.kit(X); X.gates = RING.map(c => swap(X, ...c, 'rift_gate#eyrie1', 'rift_gate#eyrie2')); X.win = RING.map(([a, b, c]) => { const L = []; for (const [x, y, z, f] of [[.505,0,0,'x'],[-.505,0,0,'x'],[0,0,.505,'z'],[0,0,-.505,'z'],[0,.505,0,'up']]) L.push(stars(X, V3(a+x, b-.5+y, c+z), .375, .375, f)); return L; });
    X.heart = X.lamp(V3(), '#aef6ff', 0, 26); X.lines = [0,1,2,3,4].map(i => { const a = i*2.51 + .4; return {d:V3(Math.cos(a)*.7, .5 + (i%3)*.25, Math.sin(a)*.7), m:X.shaft(V3(), V3(0,1,0), .5, '#bff8ff', 0)}; }); },
  upd(t, X){ const D = X.D, P = X.P; DF.quiet(X); const nest = V3(22,-14,44); P.on = P.g.position.clone();
    SV.fly(D, t, t < 6 ? {id:'k0', K:[[0,-34,34,-46],[3,2,31,-26],[6,34,22,4]], st:[[0,'FLY']]} : {id:'k1', K:[[6,16,16,-4],[7.6,20,-3,26],[8.6,21.6,-11,42],[9.4,22,-14,44],[40,22,-14,44]], face:[[6,null],[8,.3],[9.4,.55]], st:[[6,'FLY'],[7.3,'HANG'],[8.4,'LAND'],[10.6,'ROAR'],[12.4,'DEATH']]}); SV.heads(X, D);
    D.hurt(t > 11.3 && t < 11.5 || t > 11.8 && t < 12 || t > 12.35 && t < 12.65 ? .6 : 0);
    const R = [[P,[[0,29,-14,58],[9.8,28.6,-14,57.4],[11.2,26.6,-14,52.6],[12.3,25,-14,50],[13.6,26,-14,52],[15.6,27.6,-14,55.4],[21,27.6,-14,55.4]],12.35],[X.P2,[[0,18,-14,57],[9.9,18.4,-14,56],[11.5,20.6,-14,50.4],[12.6,20.4,-14,50.6],[15,18.6,-14,55],[21,18.6,-14,55]],11.8],[X.P3,[[0,34,-14,50],[9.7,33.4,-14,50],[11,28,-14,46.4],[12,28.4,-14,46.6],[14.6,33,-14,49.6],[21,33,-14,49.6]],11.3]];
    for (const [q, K, h] of R){ q.g.visible = t < 21; walk(q, K, t, X, {look:X.hd, face:nest}); q.swing(t, h - .12); if (q === P){ const u = (t - h + .4)/.7; if (u > 0 && u < 1){ q.g.position.y += Math.sin(u*Math.PI)*1.9; q.parts.right_arm.rotation.x = -2.7*(1 - seg(t, h - .1, h + .03)) - .6; } } }
    X.focus = P.g.position.clone(); const die = seg(t, 13.4, 19), gone = t > 21.6; D.g.visible = !gone;
    X.heart.position.copy(X.ct); X.heart.intensity = die*2.2*(1 - seg(t, 20.8, 22)); X.lines.forEach((l, i) => { const k = seg(t, 14 + i*.55, 15 + i*.55)*(1 - seg(t, 20.6, 21.6)); l.m.visible = k > .01; if (k > .01){ l.m.set(X.ct, X.ct.clone().addScaledVector(l.d, 26), .42*k); } });
    if (t > 13.6 && t < 21.4) X.pour('go', 60*die, n => X.emit('end_rod', X.ct, {n, r:1.8, v:[0,2.6,0], sp:2.6, life:1.6, size:.26, col:'#c9fbff'}));
    // the storm comes down as fog
    const f = seg(t, 21.6, 23)*(1 - seg(t, 30, 34)); if (f > 0) X.pour('fog', 90*f, n => { for (let i=0;i<n;i++){ const c = t < 27.4 ? V3(14,-6,34) : V3(0,-8,-56), a = Math.random()*6.283, r = Math.sqrt(Math.random())*(t < 27.4 ? 34 : 15); X.emit('poof', c.clone().add(V3(Math.cos(a)*r, t < 27.4 ? 2 + Math.random()*24 : 2 + Math.random()*5, Math.sin(a)*r)), {n:1, r:0, v:[.3,-3.6,.2], sp:.4, drag:.25, size:3.2, life:4.4, grow:.7, add:false, op:.24, col:'#9adfe6'}); } });
    X.gates.forEach((g, i) => { const on = t > 28.6 + i*.95; g(on); X.win[i].forEach(w => w.k(on ? 1 : 0)); }); },
  shots:[[0,{on:X => X.D.c.clone().lerp(V3(0,10,0), .25), at:(X, t, u) => V3(lerp(30,26,u), lerp(15,18,u), lerp(50,46,u)), fov:62, follow:4}],
    [6,{on:X => X.D.c.clone().lerp(X.pc, .3), at:(X, t, u) => V3(lerp(31.4,30.6,u), lerp(-12.7,-12.4,u), lerp(62,61,u)), fov:62, follow:8, hand:2}],
    [10.5,{on:X => X.hd.clone().lerp(X.pc, .5), at:(X, t, u) => V3(lerp(18.6,20.6,u), lerp(-11.8,-12.2,u), lerp(59,57,u)), fov:64, follow:9, hand:2.4}],
    [13.2,{on:X => X.D.c.clone().add(V3(0,.6,0)), at:(X, t, u) => V3(lerp(33.6,36,u), lerp(-12.4,-10.4,u), lerp(56,59,u)), fov:56, follow:5}],
    [17.6,{on:() => V3(16,-4,34), at:(X, t, u) => V3(lerp(40,46,u), lerp(-10,-7,u), lerp(70,76,u)), fov:54}],
    [21.9,{on:() => V3(6,2,10), at:(X, t, u) => V3(lerp(44,38,u), lerp(-7,-9,u), lerp(70,64,u)), fov:56}],
    [27.4,{on:() => V3(0,-11.4,-56), at:(X, t, u) => V3(lerp(13,10,u), lerp(-5.4,-7,u), lerp(-42,-44,u)), fov:52}],
    [30.9,{on:() => V3(-7,-12.4,-51), at:(X, t, u) => V3(lerp(-4.2,-4.6,u), lerp(-11,-11.3,u), lerp(-48.4,-48.8,u)), fov:50}],
    [33.4,{on:() => V3(0,-6,-40), at:(X, t, u) => V3(lerp(14,20,u), lerp(-6,2,u), lerp(-70,-80,u)), fov:60}]],
  cues:[[.6,X => X.snd('cluster_dragon/growl', .7)],[2.4,X => X.snd('cluster_dragon/flap', .7)],[7.2,X => X.snd('cluster_dragon/flap')],[8.4,X => { X.snd('cluster_dragon/flap', 1, .9); DR.dust(X, V3(22,-13.8,44), 40, 10, 1.1); X.shake(1.4); }],[9.4,X => { X.shake(2.4); DR.dust(X, V3(22,-13.8,45), 50, 10, 1.3); X.bits('end_stone', V3(22,-13.6,46), 18, {sp:7, up:6}); }],[10.65,X => X.snd('cluster_dragon/roar')],
    ...[11.3,11.8,12.35].map(h => [h, X => { X.snd('player/swing'); X.emit('crit', X.ct, {n:18, r:1.2, sp:5, g:6, size:.2, life:.5, col:'#fff2c0'}); X.shake(.7); }]),[12.5,X => X.snd('cluster_dragon/death')],
    [21.5,X => { X.flash(V3(22,-9,44), '#d6fdff', 5, 1.4); X.shake(3); X.emit('end_rod', V3(22,-10,44), {n:120, r:2, v:[0,3,0], sp:13, life:1.8, size:.34, col:'#d6fdff'}); }],
    ...RING.map(([a, b, c], i) => [28.6 + i*.95, X => { const p = V3(a, b - .5, c); X.snd('rift/unchain'); X.bits('chain', p, 14, {sp:4.5, up:4}); X.emit('crit', p, {n:16, r:.5, sp:3.4, g:7, size:.13, life:.7, col:'#e6d3ff'}); X.flash(p, '#c9a4ff', 1.8, .6); X.shake(.5); }])],
  caps:[[1,'You come back with friends.'],[10.4,''],[13.6,'It takes a while to die.'],[21.8,'The storm falls out of the sky as fog.'],[27.8,'On the island, the chains snap, one gate after another.'],[34,'']]});

// ---------- from home ----------
film('fs-home', ['stronghold'], {...NIGHT, title:'From home', dur:17, still:11.6, haze:'#223766', fog:[20,80],
  set(X){ place(X, 'stronghold', {keep:(x, y, z, b) => y > 26 && !((/spruce/.test(b) || y > 34 && /snow/.test(b)) && x > -2 && x < 32 && z > -36 && z < 12)}); X.P = X.player('makena'); X.Q = X.player('kai'); X.lan = X.lamp(V3(11,34.6,-9), '#ff9a4c', .7, 13); X.near = X.lamp(V3(15.4,34.4,-28.4), '#ffc890', .3, 8); X.air = 'meadow';
    // stars that were not there yesterday: a domain's lights, seen from very far
    const col = ['#3fe6d2','#8ff5e8','#b98cff','#ffe2a0','#c9fbff','#7fd8ff']; X.st = Array.from({length:34}, (_, i) => { const a = i*2.399, r = 1.2 + Math.sqrt(i)*2.2, big = i < 7, m = new TH.Sprite(new TH.SpriteMaterial({map:DOT(), color:col[i%6], transparent:true, blending:TH.AdditiveBlending, depthWrite:false, fog:false, opacity:0})); m.position.set(9 + Math.cos(a)*r*1.25, 58 + Math.sin(a)*r*.75, 26); m.userData = {s:big ? 2.6 + (i%3)*.8 : .8 + (i%4)*.25, t:3.4 + i*.17}; X.s.add(m); return m; }); },
  upd(t, X){ X.air = 'meadow'; const sky = V3(9,58,26), K = [[0,15.4,30,-28.6],[2.4,14.9,30,-26.6],[20,14.9,30,-26.6]], Q = [[0,17.6,30,-28.8],[3.4,17.6,30,-28.8],[5.4,16.6,30,-26.8],[20,16.6,30,-26.8]];
    X.focus = walk(X.P, K, t, X, {look:t < 2.2 ? V3(15,33,-10) : sky, face:V3(12,0,20)}); walk(X.Q, Q, t, X, {look:t < 3.6 ? V3(15,31.5,-26) : sky, face:t < 3.4 ? V3(14.9,0,-26) : V3(12,0,20)}); const pt = seg(t,4,4.8) - seg(t,8.4,9.4); reach(X.P, pt, 2.2);
    X.st.forEach((m, i) => { const d = m.userData, k = ss(seg(t, d.t, d.t + .9)), tw = .82 + .18*Math.sin(t*(1.7 + i%5*.4) + i*2); m.material.opacity = k*tw; m.scale.setScalar(d.s*(1 + (1 - k)*1.6)*2.2); }); X.lan.intensity = .7 + Math.sin(t*11)*.07; snow(X, X.focus, 8, 20); },
  shots:[[0,{on:X => V3(15.4,31.7,-26.4), at:(X, t, u) => V3(lerp(12.6,13,u), lerp(31.4,31.2,u), lerp(-22.6,-22.9,u)), fov:50}],
    [3.4,{on:() => V3(12,44,0), at:(X, t, u) => V3(lerp(17.2,16.6,u), lerp(33.4,33.1,u), lerp(-31.4,-31,u)), fov:62}],
    [9.4,{on:() => V3(9.4,55,20), at:(X, t, u) => V3(15.8, lerp(33,33.4,u), lerp(-30.2,-29,u)), fov:44, fov2:34}],
    [13.6,{on:X => V3(15.7,31.8,-26.6), at:(X, t, u) => V3(lerp(14.4,14.7,u), lerp(31.9,32,u), lerp(-23.4,-23.8,u)), fov:44}]],
  cues:[],
  caps:[[.6,'Back in the Overworld, people look up.'],[4.2,'There are new lights among the stars.'],[13.8,'']]});
}
