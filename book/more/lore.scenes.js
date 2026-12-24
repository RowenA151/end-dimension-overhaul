// Who built what, and how the End answers a horn, filmed in the real places (places.js).
{
const {film, place, TH, V3, ss, seg, cl, lerp, hn, DR, SV} = window.TR, {walk, reach, mood} = window.KIT, {air, banks} = window.TRSETS;
const LAND = {...window.TRSETS.AIR, biome:'chorus_grove', haze:'#3f6e86', hazeK:.7, top:'#0c2036', fog:[36,120], shadow:26, amb:.42, ambCol:'#dfe4ff', key:.42, keyCol:'#fff0e2', keyAt:[16,24,14], rim:.65, rimCol:'#a9c8ff', cave:true, dig:true, motes:4, moteN:14, expo:1.18};

// ---------- four builders ----------
const C = 700, E = 1500, S = 2300, ST = [0, 7, 14, 21, 28];
const AIRS = [{top:'#0a1c30', haze:'#2f6f86', fog:[28,95], key:.38, keyCol:'#ffe6cf', amb:.36, ambCol:'#c4dcff', rim:.7}, {top:'#141a3c', haze:'#5a5f9e', fog:[70,240], key:.46, amb:.42, ambCol:'#e4dcff', rim:.7}, {top:'#0a1b3c', haze:'#2f6f80', fog:[60,210], key:.46, amb:.42, rim:.7}, {top:'#0b0a10', haze:'#1a1620', fog:[12,40], key:.12, keyCol:'#ffe8d0', amb:.34, ambCol:'#b9bfe0', rim:.35}];
film('lr-arch', ['well','city','eyrie','stronghold'], {...LAND, title:'Four builders', dur:28, still:4.6,
  set(X){ place(X, 'well'); place(X, 'city', {at:[C,0,0]}); place(X, 'eyrie', {at:[E,0,0]}); place(X, 'stronghold', {at:[S,0,0], keep:(x, y, z, b) => y < 20 && b !== 'cobweb'});
    X.sky4 = [['#0a1c30','#2f6f86',-40,0],['#141a3c','#6a6fae',-58,C],['#0a1b3c','#2f6f80',-40,E]].map(([top, haze, y, x]) => { const n = X.s.children.length; air(X, {top, haze, y, near:90, far:270}); return X.s.children.slice(n); });
    X.P = X.player('noor'); X.F = X.mob('the-first@elder'); X.D = X.mob('cluster-dragon'); X.D.still = true; X.wl = X.lamp(V3(0,1,0), '#86cfff', .4, 9); X.torch = X.lamp(V3(), '#ffb866', 0, 11); X.nest = X.lamp(V3(E-2,6,3), '#cfe4ff', .35, 14); },
  upd(t, X){ const i = t < ST[1] ? 0 : t < ST[2] ? 1 : t < ST[3] ? 2 : 3, P = X.P; X.sky4.forEach((L, n) => L.forEach(m => { m.visible = n === i; })); mood(X, 'b' + i, AIRS[i]);
    const at = [V3(-2,1.6,-8), V3(C-2,54.4,8), V3(E-6,5.6,6), V3(S+11,2,26)][i], hand = [3.1, 9.8, 17.4, 25][i];
    const p = X.focus = walk(P, [[0,3.6,0,-3.4],[2.6,-.9,0,-6.4],[3.1,-1.2,0,-6.8],[6.98,-1.2,0,-6.8],
      [7,C+3.2,52,13],[9.4,C-1.4,52,10.2],[9.8,C-1.7,52,9.4],[13.98,C-1.7,52,9.4],[14,E+.4,2,-1],[16.8,E-3.8,3,3.6],[17.4,E-4.6,4,4.4],[20.98,E-4.6,4,4.4],[21,S+11,0,14.6],[24.6,S+11.1,0,24.2],[25,S+11.1,0,24.7],[28,S+11.1,0,24.7]], t, X,
      {look:t > hand + 1.9 ? at.clone().add(V3(0,[2.4,9,7,3.6][i],0)) : at, face:t > hand - .3 ? at : null}); if (i < 3) reach(P, ss(seg(t, hand, hand + .6) - seg(t, hand + 1.7, hand + 2.3)), 1.45);
    X.torch.position.set(p.x + .3, p.y + 1.8, p.z + .2); X.torch.intensity = i === 3 ? .5 + Math.sin(t*12)*.04 + Math.sin(t*19)*.03 : 0;
    X.F.g.visible = i === 0; X.F.at(V3(-4.6,0,-10.4), Math.atan2(p.x + 4.6, p.z + 10.4)); X.F.seq2([[0,'idle_elder_rest'],[3,'consider']], t);
    X.D.g.visible = i === 2; if (i === 2) SV.fly(X.D, t, {id:'n', K:[[14,E+36,30,40],[16.6,E+16,25,20],[18.4,E-4,22,6],[20,E-22,25,-8],[21,E-32,28,-14]], st:[[14,'FLY']]}); },
  shots:[[0,{on:X => X.P.g.position.clone().add(V3(-.5,1.2,-.6)), at:(X, t, u) => V3(lerp(3.6,2.9,u), lerp(1.2,1.4,u), lerp(-8.4,-8,u)), fov:56}],
    [3.6,{on:() => V3(-1.6,1.9,-7.4), at:(X, t, u) => V3(lerp(1.4,1.7,u), lerp(.8,.6,u), lerp(-4.6,-4.9,u)), fov:58}],
    [ST[1],{on:X => X.P.g.position.clone().add(V3(-.4,1.6,-.6)), at:(X, t, u) => V3(C + lerp(3.8,3.2,u), lerp(53.3,53,u), lerp(16.2,15.6,u)), fov:58}],
    [10.4,{on:() => V3(C-1.8,57,8.6), at:(X, t, u) => V3(C + lerp(-5.6,-6.4,u), lerp(52.7,52.5,u), lerp(13.6,14.2,u)), fov:66}],
    [ST[2],{on:X => X.P.g.position.clone().add(V3(-.6,1.4,.6)), at:(X, t, u) => V3(E + lerp(2.6,1.6,u), lerp(4.8,5.6,u), lerp(-3.6,-2,u)), fov:60}],
    [17.8,{on:() => V3(E-5.2,8.6,4.8), at:(X, t, u) => V3(E + lerp(-1.6,-1.2,u), lerp(5.2,5,u), lerp(1.4,1,u)), fov:70}],
    [ST[3],{on:X => X.P.g.position.clone().add(V3(0,1.3,.6)), at:(X, t, u) => V3(S+11, lerp(2.2,1.9,u), X.P.g.position.z + lerp(3.6,3.2,u)), fov:60}],
    [24.6,{on:() => V3(S+11,1.9,25.4), at:(X, t, u) => V3(S + lerp(6.6,7.2,u), lerp(1.5,1.3,u), lerp(29,28.6,u)), fov:60}]],
  cues:[[.3,X => X.snd('well/pulse', .5)],[3.5,X => { X.snd('end_stone/place', .5, .8); X.emit('portal', V3(-2,1.4,-7.4), {n:14, r:.3, v:[0,.4,0], sp:.3, size:.12, life:1.2, col:'#c9a4ff'}); }],[4.6,X => X.snd('the_first/ambient', .6)],[10.2,X => X.snd('end_stone/place', .5, .7)],[17.9,X => { X.snd('end_stone/place', .4, 1.2); X.snd('cluster_dragon/murmur', .7); }],[ST[3]+3.4,X => X.snd('chain/snap', .25, .8)]],
  caps:[[.6,'The First stood stones on end round their wells.'],[ST[1]+.5,'Near the end they built square and heavy, and as high as they could.'],[ST[2]+.5,'The dragons’ own ground is ribs, furrows and growth.'],[ST[3]+.5,'And the last ones came with corridors, brick and chains.']]});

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
    [7,{on:() => V3(-33,2.4,-30), at:(X, t, u) => V3(lerp(-30.6,-31.4,u), lerp(.6,1.4,u), lerp(-15,-16.6,u)), fov:60}],
    [10,{on:X => X.P.g.position.clone().add(V3(.2,1.25,0)), at:(X, t, u) => V3(lerp(-31.6,-31.2,u), lerp(-2.6,-2.5,u), lerp(-10,-9.6,u)), fov:50}],
    [13.6,{on:() => V3(-28.6,-2.8,-7.6), at:(X, t, u) => V3(lerp(-33.6,-34.2,u), lerp(-2,-1.7,u), lerp(-3.4,-3,u)), fov:50}]],
  cues:[[BLOW,X => { X.snd('goat_horn/void_echo', 1, 1.5); X.shake(.12); }],[E1,X => X.snd('goat_horn/void_echo', .6, 1.2)],[E2,X => X.snd('goat_horn/void_echo', .35, .98)]],
  caps:[[.6,'Take a goat horn with you.'],[4.2,''],[7.4,'The End sends it back.'],[10.2,'And once more, lower.'],[13.8,'Small things look round. So do the First, if they are near.']]});
}
