// Who built what, and how the End answers a horn, filmed in the real places (places.js).
{
const {film, place, TH, V3, ss, seg, cl, lerp, hn, DR, SV} = window.TR, {glide, walk, reach, mood} = window.KIT, {air, banks} = window.TRSETS;
const LAND = {...window.TRSETS.AIR, biome:'chorus_grove', haze:'#3f6e86', hazeK:.7, top:'#0c2036', fog:[36,120], shadow:26, amb:.42, ambCol:'#dfe4ff', key:.42, keyCol:'#fff0e2', keyAt:[16,24,14], rim:.65, rimCol:'#a9c8ff', cave:true, dig:true, motes:4, moteN:14, expo:1.18};

// ---------- four builders ----------
const C = 700, E = 1500, S = 2300, ST = [0, 7, 14, 21, 28];
const AIRS = [{top:'#0a1c30', haze:'#2f6f86', fog:[28,95], key:.38, keyCol:'#ffe6cf', amb:.36, ambCol:'#c4dcff', rim:.7}, {top:'#141a3c', haze:'#5a5f9e', fog:[70,240], key:.46, amb:.42, ambCol:'#e4dcff', rim:.7}, {top:'#0a1b3c', haze:'#2f6f80', fog:[60,210], key:.46, amb:.42, rim:.7}, {top:'#0b0a10', haze:'#1a1620', fog:[12,40], key:.12, keyCol:'#ffe8d0', amb:.34, ambCol:'#b9bfe0', rim:.35}];
film('lr-arch', ['well','city','eyrie','stronghold'], {...LAND, title:'Four builders', dur:28, still:9,
  set(X){ place(X, 'well'); place(X, 'city', {at:[C,0,0]}); place(X, 'eyrie', {at:[E,0,0]}); place(X, 'stronghold', {at:[S,0,0], keep:(x, y, z, b) => y < 20});
    X.sky4 = [['#0a1c30','#2f6f86',-40,0],['#141a3c','#6a6fae',-58,C],['#0a1b3c','#2f6f80',-40,E]].map(([top, haze, y, x]) => { const n = X.s.children.length; air(X, {top, haze, y, near:90, far:270}); return X.s.children.slice(n); });
    X.F = X.mob('the-first@elder'); X.D = X.mob('cluster-dragon'); X.D.still = true; X.G = X.mob('pillager'); X.wl = X.lamp(V3(0,1,0), '#86cfff', .4, 9); X.gl = X.lamp(V3(S+11.5,2.4,42.5), '#8fe0d4', .5, 10); X.fl = X.lamp(V3(S+10,3,35), '#ffb866', .4, 11); },
  upd(t, X){ const i = t < ST[1] ? 0 : t < ST[2] ? 1 : t < ST[3] ? 2 : 3; X.sky4.forEach((L, n) => L.forEach(m => { m.visible = n === i; })); mood(X, 'b' + i, AIRS[i]);
    X.F.g.visible = i === 0; X.F.at(V3(3,0,1.2), -1.9); X.F.seq2([[0,'idle_elder_rest'],[3.6,'consider']], t); X.G.g.visible = i === 3; X.G.at(V3(S+10.4,0,40), .3); X.G.seq2([[0,'idle']], t);
    X.D.g.visible = i === 2; if (i === 2){ const a = 1.9 - (t - ST[2])*.13, c = V3(E + Math.cos(a)*44, 17 + Math.sin(t*.7)*1.4, Math.sin(a)*44); X.D.at(c, Math.atan2(Math.sin(a), -Math.cos(a))); X.D.seq2([[0,'fly']], t); X.dc = c; }
    X.focus = i === 0 ? V3(0,0,0) : i === 1 ? V3(C+4,44,0) : i === 2 ? V3(E+10,-6,30) : V3(S+11,0,40); },
  shots:[[0,{on:() => V3(.2,2.4,-1), at:(X, t, u) => V3(lerp(15,11,u), lerp(3,2.4,u), lerp(15,17.6,u)), fov:52}],
    [ST[1],{on:() => V3(C+4,52,-2), at:(X, t, u) => V3(C + lerp(66,48,u), lerp(44,60,u), lerp(62,72,u)), fov:54}],
    [ST[2],{on:() => V3(E+8,3,12), at:(X, t, u) => V3(E + lerp(48,38,u), lerp(-9,-4,u), lerp(70,74,u)), fov:58}],
    [ST[3],{on:() => V3(S+11.5,2.6,44), at:(X, t, u) => V3(S + lerp(9.8,11,u), lerp(2,2.6,u), lerp(31.6,36,u)), fov:62}]],
  cues:[[.3,X => X.snd('well/pulse', .5)],[ST[2]+1.4,X => X.snd('cluster_dragon/murmur', .6)],[ST[3]+.6,X => X.snd('chain/snap', .25, .8)]],
  caps:[[.6,'The First stood stones on end round their wells.'],[ST[1]+.5,'Near the end they built square and heavy, to be held down.'],[ST[2]+.5,'The dragons’ own ground is ribs, pillars and growth.'],[ST[3]+.5,'And the last ones came with corridors, brick and chains.']]});

// ---------- the horn ----------
const BLOW = 5, E1 = BLOW + 2.6, E2 = BLOW + 5.4;
film('sn-horn', ['shelf'], {...LAND, title:'The horn', biome:'crystal_shelf', dur:19, still:5.8, haze:'#2f8c96', top:'#0a2a3c', fog:[50,170], key:.34, keyCol:'#eaf6ff', amb:.36, ambCol:'#c8ecf4',
  set(X){ place(X, 'shelf', {keep:(x, y) => y > -24}); air(X, {top:'#0a2a3c', haze:'#2f8c96', y:-40, near:80, far:240}); X.P = X.player('zuri'); X.hn = X.P.hold('nw-horn', .045); X.Q = [0,1,2].map(i => X.mob('scutter')); },
  upd(t, X){ const P = X.P, up = seg(t,BLOW-.8,BLOW-.1)*(1 - seg(t,BLOW+1.9,BLOW+2.5)); const p = walk(P, [[0,-23.8,-4,-8.6],[3.6,-29.6,-4,-6.6],[19,-29.6,-4,-6.6]], t, X, {look:t < 3 ? null : V3(-36, t > E1 - .2 ? 4 : 0, -32), face:t > 3.2 ? V3(-36,0,-32) : null}); X.focus = p;
    X.hn.visible = true; if (up > 0){ const r = P.parts.right_arm.rotation; r.x = lerp(r.x, -1.75, up); r.y = lerp(r.y, -.45, up); P.parts.head.rotation.x -= .12*up; }
    if (t > BLOW && t < BLOW + 1.8) X.pour('br', 18, n => { const d = V3(-6.4,1.6,-25.4).normalize(), h = p.clone().add(V3(-.1,1.75,-.5)); X.emit('poof', h, {n, r:.06, v:[d.x*7,d.y*7+.3,d.z*7], sp:.8, size:.16, life:.9, drag:1.6, add:true, op:.16, grow:1.6, col:'#d9f6f2'}); });
    X.Q.forEach((q, i) => { const at = V3([-26.4,-28.4,-25.6][i], 0, [-9.8,-11.4,-6.4][i]); at.y = window.KIT.ground(X, at.x, at.z, -3); const w = [BLOW + .1, E1, E2].reduce((a, k) => t > k ? k : a, -1), jump = w > 0 ? Math.max(0, Math.sin(cl((t - w - i*.12)/.34, 0, 1)*Math.PI))*.28 : 0; at.y += jump; q.at(at, w > 0 && t > w + .3 ? (w === BLOW + .1 ? -1.1 : 2.9) + i*.2 : 2.2 + i*1.4); q.seq2([[0,'idle']], t); });
    // the far crystals ring as it reaches them, and again
    for (const [k, far, op] of [[E1 - .5, -40, 1], [E2 - .5, -44, .5]]) if (t > k && t < k + 1.3) X.pour('cr' + k, 110*op, n => { for (let i=0;i<n;i++){ const a = Math.random(); X.emit('end_rod', V3(lerp(-39,-27,a), lerp(-3,11,Math.random()), lerp(-38,-22,Math.random())), {n:1, r:.4, v:[0,.4,0], sp:.3, size:.34, life:1, col:'#c8fbff'}); } }); },
  shots:[[0,{on:X => X.P.g.position.clone().add(V3(0,1.2,0)), at:(X, t, u) => V3(lerp(-34.6,-34,u), lerp(-1.8,-2.1,u), lerp(-3,-3.4,u)), fov:54}],
    [4,{on:() => V3(-30.4,-2.3,-6.8), at:(X, t, u) => V3(lerp(-33.6,-33.2,u), lerp(-2.3,-2.4,u), lerp(-9.6,-9.8,u)), fov:48}],
    [7.2,{on:() => V3(-32.6,-.4,-18), at:(X, t, u) => V3(lerp(-29.1,-29,u), lerp(-2,-1.9,u), lerp(-4.5,-4.2,u)), fov:62}],
    [13.6,{on:() => V3(-28.6,-2.8,-7.6), at:(X, t, u) => V3(lerp(-33.6,-34.2,u), lerp(-2,-1.7,u), lerp(-3.4,-3,u)), fov:50}]],
  cues:[[BLOW,X => { X.snd('goat_horn/void_echo', 1, 1.5); X.shake(.12); }],[E1,X => X.snd('goat_horn/void_echo', .6, 1.2)],[E2,X => X.snd('goat_horn/void_echo', .35, .98)]],
  caps:[[.6,'Take a goat horn with you.'],[4.2,''],[7.4,'The End sends it back.'],[10.2,'And once more, lower.'],[13.8,'Small things look round. So do the First, if they are near.']]});
}
