// The lore saga, "What Happened Here" (scenes l01 to l06): the End before the dragons, when it was pale stone in black air
// and the islands drifted. Islands here are groups that move, so whoever stands on one is made with {on:island}.
window.SETS = window.SETS || {};
{
const {SET, TH, V3, hn, rng, ss, seg, cl, lerp, line} = window.TR, W = window.WK;
const LORE = window.LORE = {};
// the look of the old End: no sky yet, one pale light, violet in the shade
LORE.old = {top:'#04030a', hor:'#17122a', low:'#020105', glow:'#2a2148', stars:.12, neb:.1, hemi:.2, hemiSky:'#a9a4d8', hemiGnd:'#3c2f5e', key:1.15, keyCol:'#e9e6e0', keyAt:[-26,20,14], rim:1.5, rimCol:'#7d6ae0', rimAt:[14,8,-16], shadow:30, far:120, fog:[24,150], shaft:'#2c2546', shLen:34, ex:1.08, bloom:.17, motes:150, moteR:18, moteH:10, moteSize:.04, moteCol:'#c9bcff', moteK:.8, ap:.35};
const kSort = (x,y,z) => x + ',' + y + ',' + z;
// an island's cells round 0,0 with its flat top at y 0. o: seed, hill, flat (radius kept level), deep, top(x,z,n) block, add: more cells
LORE.rock = (R, o={}) => { const m = new Map(), sd = o.seed || 5, H = LORE.H = (x, z) => { const d = Math.hypot(x,z); return d < (o.flat ?? 5) ? 0 : Math.max(0, Math.round((SET.vein(x+sd*7, z, sd, 5)-.45)*(o.hill ?? 3)*cl((d-(o.flat ?? 5))/4))) - (d > R*.88 ? 1 : 0); };
  for (let x=-R-2;x<=R+2;x++) for (let z=-R-2;z<=R+2;z++){ const a = Math.atan2(z,x), d = Math.hypot(x,z) + (SET.vein(Math.cos(a)*3+9, Math.sin(a)*3+9, sd, 1.3)-.5)*R*.34; if (d > R) continue; const u = d/R, h = H(x,z), low = -Math.round(Math.pow(1-u,.75)*(o.deep || R*.8)*(.7+.6*SET.vein(x,z,sd+3,2.6)) + 1 + hn(x,z,sd)*1.4);
    for (let y=h;y>=low;y--) m.set(kSort(x,y,z), [x,y,z, y === h ? (o.top ? o.top(x,z,hn(x,z,sd+1)) : hn(x,z,sd+1) > .93 ? 'worn_end_stone' : 'end_stone') : o.core && y < h-3 ? o.core : 'end_stone']); }
  const cells = [...m.values()].filter(([x,y,z]) => !(m.has(kSort(x+1,y,z)) && m.has(kSort(x-1,y,z)) && m.has(kSort(x,y+1,z)) && m.has(kSort(x,y-1,z)) && m.has(kSort(x,y,z+1)) && m.has(kSort(x,y,z-1)))); cells.top = (x,z) => { for (let y=9;y>-40;y--) if (m.has(kSort(Math.round(x),y,Math.round(z)))) return y; return -40; }; return cells; };
// a well: a low ring of brick, its paving, and the dark light in the middle
LORE.well = (x, z, y=0, q={}) => { const c = []; for (let a=-3;a<=3;a++) for (let b=-3;b<=3;b++){ const d = Math.hypot(a,b); if (d < 3.4) c.push([x+a, y+.02, z+b, hn(a+x,b+z,4) > .72 ? 'cracked_end_stone_bricks' : 'end_stone_bricks']); if (d > 1.1 && d < 1.9) c.push([x+a, y+1, z+b, 'end_stone_bricks']); } c.push([x, y+1, z, 'well_heart']); if (q.posts !== false) for (const [a,b,h] of [[-3,-3,3],[3,-3,2],[-3,3,2],[3,3,3]]) for (let k=1;k<=h;k++) c.push([x+a, y+k, z+b, k === h ? 'chiseled_end_stone_bricks' : 'end_stone_bricks']); return c; };
// an island that can move: LORE.isle(X, R, [x,y,z], {..rock, well:[x,z], cells}) -> group with .top(x,z), .home
LORE.isle = (X, R, at, o={}) => { const c = LORE.rock(R, o), top = c.top; let all = c.slice(); if (o.well) all = all.concat(LORE.well(o.well[0], o.well[1], 0, o)); if (o.cells) all = all.concat(typeof o.cells === 'function' ? o.cells(top) : o.cells); const g = SET.loose(X, all); g.position.set(...at); g.home = g.position.clone(); g.top = top; g.R = R;
  if (o.chorus) for (const [x,z,s] of o.chorus) W.chorusPlant(g, x, top(x,z), z, s); if (o.well){ g.lamp = X.lamp(V3(), o.lampCol || '#b48cff', o.lamp ?? .3, o.lampR || 10); X.s.remove(g.lamp); g.lamp.position.set(o.well[0], 2.6, o.well[1]); g.add(g.lamp); } return g; };
// the slow swing every loose island has
LORE.drift = (g, t, k=1, i=0) => { g.position.set(g.home.x + Math.sin(t*.13+i*2.1)*1.4*k, g.home.y + Math.sin(t*.21+i)*.7*k, g.home.z + Math.cos(t*.11+i*1.3)*1.4*k); g.rotation.set(Math.sin(t*.17+i)*.012*k, Math.sin(t*.05+i)*.06*k, Math.cos(t*.15+i)*.012*k); };
LORE.field = (X, list, o={}) => list.map(([x,y,z,R,c], i) => LORE.isle(X, R, [x,y,z], {seed:20+i*3, flat:3, hill:2, chorus:c ? [[Math.round(R*.2),0,1.1],[-Math.round(R*.4),Math.round(R*.2),.9]] : null, ...o}));
// the First walk a line: where it goes, how it faces, one stride to the clip. K: [[t,x,y,z],...]; face: a point to look at when it stands
LORE.go = (A, K, t, q={}, X) => { const p = line(K, t), v = line(K, t+.15).sub(line(K, t-.15)); v.y = 0; const sp = v.length()/.3; let y = sp > .12 ? Math.atan2(v.x, v.z) : q.face ? Math.atan2(q.face.x-p.x, q.face.z-p.z) : q.yaw ?? A.yw ?? 0; if (A.yw === undefined || Math.abs(X.dt) > .3 || !X.dt) A.yw = y; else A.yw += Math.atan2(Math.sin(y-A.yw), Math.cos(y-A.yw))*(1-Math.exp(-X.dt*(q.turn || 2.2))); if (q.yaw === undefined && sp <= .12 && !q.face) y = A.yw; A.at(p, A.yw); A.sp = sp; return p; };
// bones turned by hand after the clip is posed: LORE.bend(A, {upper_arm_left:[x,y,z]}, k)
LORE.bend = (A, b, k=1) => { if (!A.ready) return; for (const n in b){ const g = A.bone(n); if (g){ g.rotation.x += b[n][0]*k; g.rotation.y += b[n][1]*k; g.rotation.z += b[n][2]*k; } } };
LORE.armsUp = {shoulder_right:[-2.6,0,.45], shoulder_left:[-2.6,0,-.45]};
// a dragon egg with its own warmth. Returns a group; .glow(k)
LORE.egg = (X, on, s=1) => { const g = new TH.Group(); X.blk('dragon_egg', 0, .5, 0, {g}); g.scale.setScalar(s); (on || X.s).add(g); const l = X.lamp(V3(), '#c78cff', 0, 9); X.s.remove(l); l.position.set(0,1.1,0); g.add(l); g.glow = k => { l.intensity = 9*k; }; g.lamp = l; return g; };
// thin First hands holding a jar
LORE.jar = (X, A, bone='hand_right') => { const j = W.itemModel('first-liquid', .062); j.visible = false; j.traverse(m => { if (m.isMesh) m.castShadow = true; }); X.s.add(j); j.hold = () => { if (!A.ready) return; j.visible = true; const a = A.wpos('hand_right', V3()), b = A.wpos('hand_left', V3()); j.position.copy(a).lerp(b, .5).add(V3(Math.sin(A.g.rotation.y)*.34, .1, Math.cos(A.g.rotation.y)*.34)); j.rotation.y = A.g.rotation.y; }; return j; };
}
