// Getting there, filmed: down through a Threshold Stronghold, the builders' murals where they hang, and the main
// stronghold's own door. Real rooms of one generated world (places.js).
{
const {film, place, stars, TH, V3, ss, seg, cl, lerp, SV} = window.TR, {glide, walk, reach, swap, keep, mood} = window.KIT, {air, banks} = window.TRSETS;
const DOWN = {biome:'end_wastes', cave:true, dig:true, top:'#0b0a10', haze:'#1a1620', hazeK:.6, fog:[12,40], amb:.3, ambCol:'#b9bfe0', key:.12, keyCol:'#ffe8d0', keyAt:[3,14,5], shadow:16, rim:.35, rimCol:'#7f96e0', fill:.34, fillCol:'#dfe4ff', motes:7, moteN:40, moteCol:'#ffdcae', tint:'#f1f2ff', lift:'#0a0a16', expo:1.22, glowK:1.05, bloom:.9};
const near = (X, k, dy=1.2) => X.P.g.position.clone().add(V3(0, dy, k || 0));

// ---------- down the old stair ----------
film('in-stronghold', ['stronghold'], {...DOWN, title:'Inside a Threshold Stronghold', dur:42, still:12.4,
  set(X){ place(X, 'stronghold', {keep:(x, y, z, b) => y < 20 && !(b === 'cobweb' && z > 21 && z < 31) && !(x === 11 && y > 5 && z === 46)}); X.P = X.player(); X.torch = X.lamp(V3(), '#ffb866', .5, 11); X.sword = X.P.hold('sword', .05);
    X.G = X.mob('pillager'); X.G2 = X.mob('pillager'); X.jail = X.mob('pillager'); X.up = X.lamp(V3(11.5,2.4,42.5), '#8fe0d4', .3, 9); X.cis = X.lamp(V3(-7,2.4,26), '#7fb8d8', .45, 12); X.map = X.lamp(V3(30,3.4,26), '#ffe2b4', .4, 10); },
  upd(t, X){ const P = X.P; const K = [[0,11,7.4,8],[3.6,11,3,12.4],[5.2,11,.5,14.6],[6.2,11,0,15.4],[7.4,10.8,0,16.2],[8.2,9.4,0,16],[11,9,0,16],[11.05,11,0,20],[12.6,11.2,0,24],[13.2,11.1,0,24.7],[16.6,11.1,0,24.7],[16.65,-.6,0,24],[18,-3,0,24.2],[20.2,-3,0,27.2],[21,-3,0,27.4],[21.05,24,0,28],[22.6,27,0,27.4],[26.4,27.2,0,27],[26.45,20,0,34],[28.2,24,0,34],[31,30.6,0,34],[31.05,11.5,0,34.6],[33.6,11.5,0,38.6],[35.4,11.5,0,39.2],[42,11.5,0,39.2]];
    P.sneak = t > 7.8 && t < 11 ? 1 : 0;
    const p = X.focus = walk(P, K, t, X, {look:t < 6 ? null : t < 11 ? V3(-4,1.4,16.4) : t < 13.4 ? V3(11,1,26) : t < 16.6 ? V3(11,.9,26) : t < 21 ? V3(-7,-1,26) : t < 26.4 ? V3(34,4,26) : t < 31 ? V3(28,1.5,39) : t < 34 ? V3(11.5,1,42) : V3(11.5,5,50), face:t > 8.4 && t < 11 ? V3(-4,0,16) : t > 13 && t < 16.6 ? V3(11,0,26) : t > 18 && t < 21 ? V3(-7,0,26) : t > 23 && t < 26.4 ? V3(34,0,26) : t > 35 ? V3(11.5,0,50) : null});
    if (P.sneak) P.g.position.y -= .12; reach(P, ss(seg(t, 13.6, 14.2) - seg(t, 15.6, 16.2)), 1); X.sword.visible = t < 13; X.torch.position.set(p.x + .3, p.y + 1.7, p.z + .2); X.torch.intensity = .5 + Math.sin(t*12)*.04 + Math.sin(t*19)*.03;
    X.G.g.position.set(-5.6, 0, 15.2); X.G.g.rotation.y = -Math.PI*.6 + Math.sin(t*.7)*.2; X.G.seq2([[0,'idle',1]], t); X.G2.g.position.set(-3.4, 0, 18.2); X.G2.g.rotation.y = Math.PI*.8; X.G2.seq2([[0,'idle',1,1.6]], t);
    X.jail.g.position.set(26.3, 0, 38.6); X.jail.g.rotation.y = Math.PI + Math.sin(t*.6)*.3; X.jail.seq2([[0,'idle',1,.8]], t);
    if (t > 16 && t < 22) X.pour('drip', 6, n => { for (let i=0;i<n;i++) X.emit('splash', V3(-11 + Math.random()*8, 0, 23 + Math.random()*6), {n:1, r:0, v:[0,.6,0], sp:.3, g:3, size:.1, life:.5, col:'#a8d8f0'}); });
    X.up.intensity = t > 31 ? .4 : .1; },
  shots:[[0,{on:X => near(X, .4), at:(X, t, u) => V3(11, lerp(2.2,1.6,u), lerp(16.6,18.4,u)), fov:50}],
    [6.2,{on:X => V3(4,1.2,16.1), at:(X, t, u) => V3(lerp(-7.2,-6.6,u), lerp(2.3,2.1,u), lerp(16.9,16.6,u)), fov:56}],
    [11.05,{on:X => V3(11,1.3,25.2), at:(X, t, u) => V3(lerp(6.4,7.4,u), lerp(2.7,2.2,u), lerp(29.4,28.6,u)), fov:56}],
    [13.4,{on:() => V3(11,1.1,25.6), at:(X, t, u) => V3(lerp(12.7,12.2,u), lerp(2.2,2.05,u), lerp(28.2,27.8,u)), fov:44, focus:() => V3(11,1,26)}],
    [16.65,{on:() => V3(-3.6,.9,25.4), at:(X, t, u) => V3(lerp(-7.4,-6.8,u), lerp(2.6,2.3,u), lerp(29.6,29.8,u)), fov:60}],
    [21.05,{on:() => V3(32,2.8,26), at:(X, t, u) => V3(lerp(24.4,25.4,u), lerp(2.2,1.9,u), lerp(29.2,28.8,u)), fov:62}],
    [26.45,{on:() => V3(27.1,1.3,34), at:(X, t, u) => V3(lerp(27.7,27.4,u), 1.75, lerp(41.7,41.1,u)), fov:58, focus:X => near(X)}],
    [31.05,{on:() => V3(11.5,2.4,44), at:(X, t, u) => V3(lerp(10.4,10.2,u), lerp(2.2,2.4,u), lerp(32.8,35.8,u)), fov:64}],
    [36.4,{on:() => V3(11.5,4.3,50), at:(X, t, u) => V3(lerp(13.4,11.8,u), lerp(1.7,3.4,u), lerp(37.8,41.2,u)), fov:58}]],
  cues:[], caps:[[.8,'Fifteen blocks down, in the dark.'],[6.6,'The pillagers never got past the first rooms. Some of them are still in here.'],[13.2,'In the library lies a book by the people who surveyed this place.'],[17,'A cistern off one side.'],[21.4,'A map room off the other, with their charts still on the tables.'],[26.8,'Cells, not all of them empty.'],[31.6,'And the room it was all built for.'],[37,'Look up. They drew what they were waiting for.']]});

// ---------- the murals ----------
// each picture, then the thing it is a picture of
const FAR = 600, SOCKS = [[11,1,41],[13,1,42]], CUT = [0, 3, 6.4, 9.2, 13, 15.6, 19.2, 21.8, 26, 28.4];
const HALL = {top:'#0b0a10', haze:'#1a1620', fog:[12,40], key:.12, keyCol:'#ffe8d0', amb:.42, ambCol:'#b9bfe0', rim:.35}, OPENAIR = {top:'#0a2233', haze:'#2f6f80', fog:[60,220], key:.46, keyCol:'#fff0e2', amb:.42, ambCol:'#dfe0ff', rim:.7};
film('in-murals', ['stronghold', 'keeper', 'eyrie'], {...DOWN, title:'The murals', dur:32, still:11.4, amb:.42, shadow:22,
  set(X){ place(X, 'stronghold', {keep:(x, y, z, b) => y < 12 && z > 20 && b !== 'cobweb' && keep(...SOCKS)(x, y, z)}); place(X, 'keeper', {at:[200,0,0]}); place(X, 'eyrie', {at:[FAR,0,0]});
    { const n = X.s.children.length; air(X, {top:'#0a2233', haze:'#2f6f80', y:-40, near:90, far:270}); X.sky = X.s.children.slice(n); }
    X.P = X.player('noor'); X.eye = X.P.hold('eye', .03); X.socks = SOCKS.map(c => swap(X, ...c, 'threshold_frame#stronghold2', 'threshold_frame#stronghold1')); X.K = X.mob('threshold-keeper'); X.K.still = X.K.stiff = true; X.D = X.mob('cluster-dragon'); X.D.still = true;
    X.st = stars(X, V3(11.5,.76,42.5), 2, 2); X.torch = X.lamp(V3(), '#ffb866', .6, 9); X.torch2 = X.lamp(V3(), '#ffd9a8', .45, 12); X.kl = X.lamp(V3(203,3,4), '#a9c0ff', .5, 12); X.up = X.lamp(V3(11.5,1.8,42.5), '#7ff0e0', 0, 10); X.dl = X.lamp(V3(), '#cfeaff', 0, 40); },
  upd(t, X){ let i = 0; while (i < 9 && t >= CUT[i+1]) i++; const out = i === 5 || i === 7, P = X.P; X.sky.forEach(m => { m.visible = out; }); mood(X, out ? 'out' : 'in', out ? OPENAIR : HALL);
    const at = [V3(11.5,5,50), V3(11,1.4,41), V3(205,5,-9), V3(200,2.4,0), V3(211,5,-6), V3(FAR,0,0), V3(189,5,6), V3(FAR,0,0), V3(189,5,-6), V3(11.5,.6,42.6)][i];
    const p = X.focus = walk(P, [[0,9,0,40],[1.8,10.4,0,45.4],[2.98,10.6,0,45.8],[3,11.1,1,39.2],[4,11.3,1,39.8],[6.38,11.3,1,39.8],[6.4,204.6,1,-3.4],[8,205,1,-5.6],[9.18,205,1,-5.8],[9.2,201.6,0,6.4],[11.2,201.2,0,4],[12.98,201.2,0,4],[13,207.6,1,-4],[14.6,208.4,1,-5.8],[19.18,208.4,1,-5.8],[19.2,192.4,1,4.4],[20.8,191.6,1,6],[25.98,191.6,1,6],[26,192.4,1,-4.4],[27.4,191.6,1,-6],[28.38,191.6,1,-6],[28.4,11.5,1,39.4],[32,11.5,1,39.7]], t, X, {look:at, face:i === 3 && t < 11 ? null : at});
    reach(P, i === 1 ? ss(seg(t, 3.9, 4.7) - seg(t, 5.3, 5.9)) : i === 0 || i === 2 || i === 4 || i === 6 || i === 8 ? .9 : 0, i === 1 ? 1.1 : 2.1); X.eye.visible = i === 1 && t < 4.95; X.socks[0](t > 4.95 && i === 1 || i === 9); X.socks[1](i === 9);
    X.torch.position.set(p.x, p.y + 2.3, p.z).lerp(at, i === 9 ? 0 : .25); X.torch.intensity = out ? 0 : .6 + Math.sin(t*12)*.05 + Math.sin(t*19)*.04; X.torch2.position.copy(p).lerp(at, .35).add(V3(0,1,0)); X.torch2.intensity = out || i === 3 ? 0 : .45;
    const lit = i === 9 ? 1 : 0; X.st.k(lit); X.up.intensity = lit*(1.1 + Math.sin(t*2.3)*.12); if (lit) X.pour('rise', 26, n => X.emit('portal', V3(11.5,.9,42.5), {n, r:1.1, flat:true, v:[0,1.3,0], sp:.2, size:.13, life:1.7, col:'#9ff5e6'}));
    X.K.g.visible = i === 3; X.K.at(V3(200,0,0), Math.atan2(p.x - 200, p.z)); X.K.seq2([[0,'combat_stance'],[9.8,'glare',1.2],[11.6,'combat_stance']], t);
    X.D.g.visible = i === 7; X.dl.intensity = i === 7 ? .7 : 0; if (i === 7){ SV.fly(X.D, t, {id:'u', K:[[21.8,FAR+3,30,2],[24,FAR,31,0],[26,FAR-3,30,-2]], face:[[21.8,.7],[26,.4]], st:[[21.8,'HANG']]}); if (X.D.c) X.dl.position.copy(X.D.c).add(V3(8,-2,14)); } },
  shots:[[0,{on:() => V3(11.4,4.4,50), at:(X, t, u) => V3(lerp(13.6,12.8,u), lerp(1.8,2.2,u), lerp(41,42.2,u)), fov:52}],
    [CUT[1],{on:() => V3(11.2,1.7,40.6), at:(X, t, u) => V3(lerp(8.9,9.2,u), lerp(2.4,2.1,u), lerp(43.2,42.8,u)), fov:46}],
    [CUT[2],{on:() => V3(205,4.6,-9), at:(X, t, u) => V3(lerp(203.4,203.8,u), lerp(2.8,3,u), lerp(-2.6,-3.2,u)), fov:58}],
    [CUT[3],{on:() => V3(200.6,2.5,.6), at:(X, t, u) => V3(lerp(197.2,197.5,u), lerp(2,1.8,u), lerp(6.4,5.9,u)), fov:62}],
    [CUT[4],{on:() => V3(211,4.6,-6), at:(X, t, u) => V3(lerp(205.4,206,u), lerp(3,3.2,u), lerp(-4.7,-5,u)), fov:58}],
    [CUT[5],{on:() => V3(FAR+2,0,2), at:(X, t, u) => V3(FAR + lerp(62,50,u), lerp(46,42,u), lerp(48,60,u)), fov:62}],
    [CUT[6],{on:() => V3(189,4.6,6), at:(X, t, u) => V3(lerp(195,194.4,u), lerp(3,3.2,u), lerp(6.3,6.1,u)), fov:58}],
    [CUT[7],{on:X => X.D.c ? X.D.c.clone().add(V3(0,-3,0)) : V3(FAR,28,0), at:(X, t, u) => V3(FAR + lerp(11,8.6,u), lerp(16.6,18,u), lerp(17.4,15.6,u)), fov:66}],
    [CUT[8],{on:() => V3(189,4.6,-6), at:(X, t, u) => V3(lerp(194.6,193.8,u), lerp(3,3.3,u), lerp(-4.6,-5,u)), fov:58}],
    [CUT[9],{on:() => V3(11.5,1.1,42), at:(X, t, u) => V3(lerp(8.9,9.6,u), lerp(4.4,3.6,u), lerp(47.2,46.2,u)), fov:54}]],
  cues:[[4.95,X => { X.flash(V3(11,1.4,41), '#8fffe0', 1.6, .5); X.emit('portal', V3(11,1.1,41), {n:16, r:.2, v:[0,.8,0], sp:.9, size:.14, life:.9, col:'#9ff5e6'}); X.snd('threshold_frame/eye'); }],[10,X => { X.snd('threshold_keeper/eye_opens', .8); X.shake(.4); }],[22.2,X => X.snd('cluster_dragon/growl', .8)],[24.2,X => X.snd('cluster_dragon/flap', .8)],[28.5,X => { X.flash(V3(11.5,1.6,42.5), '#aef8ea', 2.6, .9); X.snd('threshold_frame/light', .8); }]],
  caps:[[.5,'An Eye.'],[3.2,'It hangs over the frame that wants one.'],[6.7,'In the Keeper’s hall, something held in chains.'],[9.5,'You are standing in front of it.'],[13.3,'A shape in the middle, and four round it.'],[16,'The Eyrie, and its islets.'],[19.5,'Wings up, over an island.'],[22.1,'You have seen that one.'],[26.3,'And the last: a ring, with its Eye set in.'],[28.8,'They were telling you the way.']]});

// ---------- the main stronghold ----------
const F12 = [[35,7],[36,6],[37,6],[38,6],[39,7],[39,8],[39,9],[38,10],[37,10],[36,10],[35,9],[35,8]];
const ROOF = {top:'#0a2233', haze:'#1f5563', fog:[40,150], key:.44, amb:.42, rim:.8}, ROOM = {top:'#0b0a10', haze:'#140f16', fog:[14,44], key:.12, keyCol:'#ffe8d0', amb:.34, ambCol:'#c4c4e0', rim:.35}, OFF = 400;
film('in-main', ['main', 'eyrie'], {...DOWN, title:'The main stronghold', dur:35, still:14.6, shadow:26, motes:6,
  set(X){ const at = F12.map(([x, z]) => [x, 14, z]); place(X, 'main', {keep:(x, y, z, b) => x > 18 && x < 50 && z > -10 && z < 24 && y > 8 && y < 20 && keep(...at)(x, y, z)}); place(X, 'eyrie', {at:[OFF,0,0]});
    const B = window.BLK.blocks, full = (x, z) => 'end_portal_frame#main' + (z === 6 ? 1 : z === 10 ? 4 : x === 35 ? 2 : 3); F12.forEach(c => { B[full(...c) + '~e'] = {...B[full(...c)], e:B[full(...c)].e.slice(0, 1)}; });
    X.eyes = F12.map(([x, z]) => swap(X, x, 14, z, full(x, z) + '~e', full(x, z)));
    X.P = X.player(); X.eyeH = X.P.hold('eye', .03); X.win = stars(X, V3(37,13.75,8), 3, 3); X.win2 = stars(X, V3(OFF,-13.25,-54), 3, 3); X.lava = X.lamp(V3(37,13.2,8), '#ff8a3c', .8, 8); X.lava2 = X.lamp(V3(29.6,13,4.6), '#ff8a3c', .5, 7); X.glow = X.lamp(V3(37,15,8), '#7ff0e0', 0, 12); X.torch = X.lamp(V3(), '#ffb866', .45, 9);
    X.D = X.mob('cluster-dragon'); X.D.still = true; X.up = X.shaft(V3(37,13.8,8), V3(37,17,8), 2.4, '#6fe8dc', 0); },
  upd(t, X){ const P = X.P, there = t > 21.4; mood(X, there ? 'eyrie' : 'room', there ? ROOF : ROOM); const r = 13.8;
    const K = [[0,28.6,11,8.4],[2.6,31,11,8.2],[4.2,34,13,8],[5,34,13,8],[6,35,r,8.6],[7.4,35,r,6.4],[8.2,36.4,r,6],[9.8,38.6,r,6.1],[11,39,r,7.4],[12,39,r,9],[13,38,r,10],[14.2,36.2,r,10],[15,35.1,r,9.2],[18.4,35.1,r,9.2],[19,36,r+.6,8.6],[19.4,36.7,r,8.2],[20.2,37,8,8],[21.4,37,8,8],[21.45,OFF,-13.2,-54],[23,OFF,-13.2,-54],[24.2,OFF+.6,-12.6,-52],[25.4,OFF+1.4,-14,-49.6],[27,OFF+1.6,-14,-47.4],[35,OFF+1.6,-14,-47.4]];
    const p = X.focus = walk(P, K, t, X, {ground:t < 4.4 || t > 24.8, look:t < 4 ? V3(37,14,8) : t < 14.4 ? V3(37,12.4,8) : t < 19 ? V3(37,13.6,8) : !there ? null : X.D.c && t > 26 ? X.D.c : V3(OFF,-6,-40), face:t > 15 && t < 18.6 ? V3(37,0,8) : null});
    X.torch.position.set(p.x, p.y + 1.8, p.z); X.torch.intensity = there ? 0 : .45 + Math.sin(t*13)*.05; X.eyeH.visible = t > 4 && t < 14.6;
    const T0 = i => 5.2 + i*.82; X.eyes.forEach((f, i) => f(t > T0(i))); let h = 0; for (let i=0;i<12;i++) h = Math.max(h, 1 - Math.abs(t - T0(i))/.26); reach(P, ss(cl(h)), .8);
    const lit = ss(seg(t, 14.6, 15.6)); X.win.k(lit); X.win2.k(there ? 1 : 0); X.glow.intensity = lit*1.1; X.up.material.uniforms.o.value = lit*(there ? 0 : .16)*(1 + Math.sin(t*2)*.15); X.lava.intensity = .8*(1 - lit) + .15;
    if (lit && !there) X.pour('rise', 26*lit, n => X.emit('portal', V3(37,13.9,8), {n, r:1.5, flat:true, v:[0,1.3,0], sp:.2, size:.13, life:1.7, col:'#9ff5e6'}));
    const R = Array.from({length:12}, (_, i) => { const a = -i/11*6.5 + 2.2; return [21 + i*14/11, OFF + 4 + Math.cos(a)*30, 14 + Math.sin(i)*3, -40 + Math.sin(a)*24]; }); SV.fly(X.D, t, {id:'m', K:R, st:[[0,'FLY']]}); X.D.g.visible = there; },
  shots:[[0,{on:X => V3(36,13.2,8), at:(X, t, u) => V3(lerp(27.8,28.6,u), lerp(15,14.4,u), lerp(11.6,11,u)), fov:62}],
    [5,{on:X => V3(36.6,13.9,7.6), at:(X, t, u) => V3(lerp(40.3,40.2,u), lerp(16.2,16,u), lerp(11.6,11.2,u)), fov:60}],
    [8.4,{on:X => V3(38,14,6.6), at:(X, t, u) => V3(lerp(33.8,34.4,u), lerp(15.8,15.4,u), lerp(10.8,10.2,u)), fov:54}],
    [11.6,{on:X => V3(37,14,8.6), at:(X, t, u) => V3(lerp(39.6,39,u), lerp(16.4,16.2,u), lerp(4.8,5,u)), fov:60}],
    [15,{on:() => V3(37,13.6,8), at:(X, t, u) => V3(lerp(40.2,39.4,u), lerp(16.2,16.4,u), lerp(11.4,10.6,u)), fov:62}],
    [18.7,{on:() => V3(37,13.4,8), at:(X, t, u) => V3(37.1, lerp(16.6,14.6,u), 8.05), fov:66, roll2:20}],
    [21.45,{on:() => V3(OFF+.3,-12,-53), at:(X, t, u) => V3(OFF + lerp(4.6,3.8,u), lerp(-11.6,-12.2,u), lerp(-47.4,-46.8,u)), fov:58}],
    [25.6,{on:X => X.D.c ? X.D.c.clone().lerp(V3(OFF,0,-34), .55) : near(X), at:(X, t, u) => V3(OFF + lerp(-.6,-.2,u), lerp(-12.6,-12.8,u), lerp(-49.6,-49.2,u)), fov:72, follow:3}],
    [30.4,{on:() => V3(OFF,4,-36), at:(X, t, u) => V3(OFF + lerp(16,26,u), lerp(-6,4,u), lerp(-74,-88,u)), fov:58}]],
  cues:[...F12.map((c, i) => [5.2 + i*.82, X => { X.snd('threshold_frame/eye'); X.flash(V3(c[0],14.6,c[1]), '#8fffe0', 1, .35); X.emit('portal', V3(c[0],14.4,c[1]), {n:10, r:.2, v:[0,.7,0], sp:.8, size:.13, life:.8, col:'#9ff5e6'}); }]),
    [14.7,X => { X.flash(V3(37,15,8), '#aef8ea', 3.4, 1.1); X.shake(.7); X.snd('threshold_frame/light'); X.emit('portal', V3(37,13.9,8), {n:80, r:1.5, flat:true, v:[0,2.6,0], sp:1.3, size:.16, life:1.5, col:'#9ff5e6'}); }],
    [19.6,X => X.emit('portal', V3(37,13.9,8), {n:50, r:.8, v:[0,3,0], sp:2, size:.16, life:1, col:'#c9fff2'})],[21.5,X => { X.flash(V3(OFF,-12.4,-54), '#c9fff2', 2.6, .8); X.emit('portal', V3(OFF,-13,-54), {n:50, r:1, v:[0,2.6,0], sp:1.6, size:.16, life:1.3, col:'#9ff5e6'}); }],[27,X => X.snd('cluster_dragon/growl', .8)],[30.2,X => X.snd('cluster_dragon/roar', .7)]],
  caps:[[.8,'Under the red X on the chart is a stronghold like the ones you know.'],[5.2,'Twelve frames. You bring the Eyes.'],[14.8,''],[18.8,'It does not stop at an arrival room.'],[21.8,'It puts you down in front of the Spire.'],[26,'Under the dragon.']]});
}
