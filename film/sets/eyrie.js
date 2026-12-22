// Scenes 8 and 9, The Eyrie: the dragon's island. Five obsidian Spires round a scarred field, their crystals still burning,
// five chains from the Chain Posts to the perch in the middle, and the storm wall round the horizon. z+ is the way the
// hero comes. SETS.eyrie is the bright, cold day of scene 8; SETS.eyrie_storm the same place with the storm closed in.
window.SETS = window.SETS || {};
{
const {SET, TH, V3, hn, rng, ss, cl, lerp, blk} = window.TR;
const TOWERS = [[-26,-15,32],[24,-20,44],[31,11,27],[-31,14,24],[-2,-35,38]], POSTS = [[16,15],[21,-6],[2,-21],[-20,-4],[-15,16]];
function tower(X, x, z, h, i){ let y = 0; for (let a=-3;a<=3;a++) for (let b=-3;b<=3;b++) y = Math.min(y, X.floor(x+a, z+b)); const w = 3.35;
  for (let k=-1;k<=h;k++) for (let a=-5;a<=5;a++) for (let b=-5;b<=5;b++){ const d = Math.hypot(a,b), band = k > 3 && (k % 11 === 6 || k === h-3), lip = k >= h-1, r = w + (k < 2 ? 1.2 : k < 5 ? .7 : 0) + (band ? .8 : lip ? 1.2 : 0); if (d > r || (lip && k === h && d < w-.3)) continue; if (k === h && hn(a+x, b+z, 5) < .4) continue; const v = SET.vein(a*2+b*3+i*20, k*.6, 9, 3), t = Math.round(Math.atan2(b,a)/6.283*16);
    const win = !band && !lip && d > w-.9 && k > 6 && k % 11 === 1 && (a === 0 || b === 0); X.put(x+a, y+k, z+b, win ? 'teal_void_froglight' : band ? (v > .5 ? 'polished_blackstone_bricks' : 'void_slate_bricks') : k < 5 && d > w-.4 ? 'blackstone' : v > .86 && hn(a*5+b, k, 6) > .5 ? 'crying_obsidian' : 'obsidian'); }
  for (const k of [0,1,2]) X.put(x, y+h+k, z, k ? 'bedrock' : 'obsidian'); const c = SET.crystal(X, V3(x, y+h+2, z), 1.5); c.traverse(m => { if (m.isMesh){ m.material.color.multiplyScalar(2.4); m.castShadow = null; } });
  const s = Math.sign(-x) || 1; for (const [a,b,k] of [[s*5,0,1],[s*5,1,0]]) X.put(x+a, X.floor(x+a, z+b)+1, z+b, k ? 'drift_crystal' : 'end_cobblestone'); return {c, top:[x, y+h+2, z], lift:[x+s*5, y+1, z]}; }
function build(X, storm){
  const scar = (x, z) => { const a = Math.atan2(x, z), d = Math.hypot(x, z); let k = 0; for (const [b, l, w] of [[.5,27,2.6],[1.9,22,2],[3.2,25,2.4],[4.4,28,2.2],[5.5,20,1.8]]){ const off = Math.abs(Math.atan2(Math.sin(a-b-Math.sin(d*.18+b)*.1), Math.cos(a-b-Math.sin(d*.18+b)*.1)))*d; if (d > 6 && d < l) k = Math.max(k, 1 - off/(w*(1-d/l*.4))); } return k; };
  X.land(47, (x, z, d, n) => { const v = SET.vein(x, z, 5, 7), s = scar(x, z), open = cl((d-29)/8), n2 = SET.vein(x, z, 21, 2.4), h = Math.round(open*(v-.35)*6*(1-cl((d-41)/6))) - (s > .45 && d < 30 ? 1 : 0);
    return {h, b:s > .12 && n2 > .25 ? 'scorched_end_stone' : d < 30 && n2 > .92 ? 'scorched_end_stone' : n2 < .09 ? 'worn_end_stone' : 'end_stone'}; }, {deep:22, seed:7});
  const T = TOWERS.map(([x,z,h], i) => tower(X, x, z, h, i));
  // the perch: a worn ring and a stub of bedrock that five chains meet on
  for (let a=-5;a<=5;a++) for (let b=-5;b<=5;b++){ const d = Math.hypot(a,b); if (d < 5.4){ X.put(a, 0, b, d > 4.3 ? 'obsidian' : hn(a,b,3) > .7 ? 'cracked_end_stone_bricks' : 'end_stone_bricks'); if (d < 2.5) X.put(a, 1, b, d < 1.5 ? 'bedrock' : 'chiseled_end_stone_bricks'); if (d < 1.5){ X.put(a, 2, b, 'bedrock'); if (d < 1.1) X.put(a, 3, b, d < .5 ? 'bedrock' : 'chain_anchor'); } } } X.put(0, 4, 0, 'bedrock');
  // Chain Posts, their footings, and the great chains
  const chains = POSTS.map(([x, z], i) => { const y = X.floor(x, z); for (let a=-1;a<=1;a++) for (let b=-1;b<=1;b++) X.put(x+a, y, z+b, 'void_slate_bricks'); X.put(x, y+1, z, 'void_slate_bricks'); X.put(x, y+2, z, 'chain_post'); const d = Math.hypot(x,z); return SET.chain(X, [x, y+2.4, z], [x/d*.9, 3.2, z/d*.9], {size:1.5, sag:.07, seed:i}); });
  // cover: a fallen length of Spire, and a rock the hero can put its back to
  for (let k=0;k<9;k++) for (let a=-2;a<=2;a++) for (let b=0;b<=3;b++) if (Math.hypot(a, b-1.4) < 2.3 && !(k > 6 && hn(k,a,b) < .5)) X.put(-9-k, 1+b-(k>5?1:0), 10+a+Math.round(k*.45), k % 6 === 4 ? 'polished_blackstone_bricks' : hn(k,a+3,b) > .9 ? 'crying_obsidian' : 'obsidian');
  for (const [a,b,h] of [[0,0,4],[1,0,3],[-1,0,3],[2,0,2],[0,1,2],[1,1,1],[-1,-1,2],[0,-1,3],[-2,0,1]]) for (let y=1;y<=h;y++) X.put(9+a, y, 12-b, y === h && hn(a,b,2) > .5 ? 'worn_end_stone' : 'end_stone');
  for (const [x,z,b] of [[5,8,'end_cobblestone'],[-5,17,'end_cobblestone'],[12,3,'obsidian'],[13,3,'obsidian'],[13,4,'end_cobblestone'],[-12,-9,'obsidian'],[-13,-9,'end_cobblestone'],[7,-13,'end_cobblestone'],[-8,26,'obsidian'],[17,24,'end_cobblestone']]) X.put(x, X.floor(x,z)+1, z, b);
  SET.strew(X, [['chorus_litter',10],['end_cobblestone_slab',12],['spore_puff',6]], 42, {seed:40, clear:(x,z) => Math.hypot(x,z) < 31 || TOWERS.some(([a,b]) => Math.hypot(x-a,z-b) < 6)});
  SET.far(X, [[-78,-14,-70,14],[86,-8,-60,13],[20,-22,-118,20],[-104,4,10,12],[108,-16,30,16]]);
  // the storm: a wall all round, and a torn deck that races over
  const wall = SET.clouds(X, {seed:5, heaps:storm ? 74 : 84, per:storm ? 20 : 26, op:.62, low:storm ? '#07080f' : '#1c2140', mid:storm ? '#171a30' : '#40407a', top:storm ? '#2b3450' : '#a9cfc4', place:(r, i) => { const a = i*2.39996, d = (storm ? 92 : 150) + r()*(storm ? 40 : 46), R = storm ? 24 : 36; return [Math.cos(a)*d, -34+r()*12, Math.sin(a)*d, R, (storm ? 105 : 96)*(.6+r()*.7)]; }});
  const deck = SET.clouds(X, {seed:9, heaps:storm ? 60 : 30, per:storm ? 14 : 12, op:storm ? .6 : .44, low:storm ? '#0a0c16' : '#39406e', mid:storm ? '#141828' : '#8f95bd', top:storm ? '#1b2136' : '#c9e2dc', order:2, place:r => { const a = r()*6.283, d = Math.sqrt(r())*130; return [Math.cos(a)*d, (storm ? 60 : 74)+r()*10, Math.sin(a)*d, storm ? 26 : 15+r()*8, 9]; }});
  const bolts = storm ? [0,1].map(() => SET.bolt(X)) : [], glow = storm ? X.lamp(V3(0,6,0), '#8fe9ff', 0, 40) : null;
  X.ey = {T, chains, wall, deck, bolts, glow, key:X.key.intensity, rim:X.rim.intensity, wind:1};
  const f = (x, z) => [x, X.floor(x, z), z];
  return {start:f(0,42), path:[f(0,42), f(1,32), f(3,24), f(9,15), f(5,9), f(0,7)], cover:[9,0,14], cover2:[-13,0,15], perch:[0,4,0], perchFoot:f(0,6.2), spires:T.map(q => q.top), lifts:T.map(q => q.lift), crystals:T.map(q => q.c), chains, posts:POSTS.map(([x,z]) => f(x,z)), runs:[[f(18,18), f(-8,22)], [f(-24,2), f(-4,20)], [f(14,-10), f(18,14)]], cams:{low:[4,1.2,30], cover:[13,1.4,18], ground:[-6,.8,12], high:[-18,22,34], spire:[26.5,48.5,-15]}};
}
const base = {glow:'#7fe0ea', shadow:44, far:170, moteR:26, moteH:16, moteV:1.6, shLen:70, ap:.18};
SETS.eyrie = {
  look:{...base, top:'#08243c', hor:'#4aa3b8', low:'#06121a', stars:.6, neb:.7, hemi:.4, hemiSky:'#a6d8f0', hemiGnd:'#6a5a90', key:1.75, keyCol:'#eaf4ff', keyAt:[52,62,-44], rim:.6, rimCol:'#9a8cff', rimAt:[-20,12,20], fog:[60,330], shaft:'#7fbccb', ex:.9, bloom:.13, motes:260, moteCol:'#dff2f4', moteSize:.06},
  build:X => build(X, false),
  tick(t, X){ const e = X.ey; e.wall.rotation.y = t*.004*e.wind; e.deck.rotation.y = t*.03*e.wind; e.chains.forEach((c, i) => { if (!c.held) c.pose({t:t+i*2, tight:.45 + .15*Math.sin(t*.5+i)}); }); }
};
// Lightning keeps its own time unless the scene sets X.ey.strikes = [[t, x, z], ...] (where each stroke lands).
// X.ey.heat 0..1 lights the middle from the straining chain; set c.held = true on a chain to pose it yourself.
const auto = t => { const n = Math.floor(t/2.6), s = n*2.6 + hn(n, 3, 1)*1.3; return s <= t ? [s, n] : [s - 9, n]; };
SETS.eyrie_storm = {
  look:{...base, top:'#02060c', hor:'#12303c', low:'#010306', glow:'#1e4a58', stars:0, neb:.15, hemi:.11, hemiSky:'#7fa8cc', hemiGnd:'#3a3258', key:.38, keyCol:'#cfeaff', keyAt:[-46,70,-38], rim:.35, rimCol:'#7f8cff', rimAt:[20,10,-20], fog:[40,210], shaft:'#3d6470', ex:1.15, bloom:.17, motes:420, moteCol:'#a8c8d8', moteV:4.5, moteSize:.055},
  build:X => build(X, true),
  tick(t, X){ const e = X.ey, heat = e.heat || 0; e.wall.rotation.y = t*.012*e.wind; e.deck.rotation.y = t*.06*e.wind; let F = 0;
    const list = e.strikes ? e.strikes.filter(s => s[0] <= t).slice(-2).map((s, i) => [s[0], s[1], s[2], i+s[0]]) : (() => { const [s, n] = auto(t), a = hn(n,1,4)*6.283, d = 46+hn(n,2,4)*34; return [[s, Math.cos(a)*d, Math.sin(a)*d, n]]; })();
    e.bolts.forEach((b, i) => { const s = list[i]; if (!s) return b.pose(0); const u = t-s[0], k = u < 0 ? 0 : Math.max(Math.exp(-u*13), u > .12 ? .8*Math.exp(-(u-.12)*8) : 0); F = Math.max(F, k); const p = V3(s[1], 0, s[2]), y = Math.hypot(s[1], s[2]) < 47 ? Math.max(0, X.floor(s[1], s[2])) : -20; b.pose(u < .34 ? k : 0, V3(s[1]*1.1+8, 66, s[2]*1.1-6), p.setY(y), Math.round(s[3]*10)+1); });
    e.flash = F; X.key.intensity = e.key*(1 + F*4.6); X.rim.intensity = e.rim*(1 + F*2.5); e.wall.shine(1 + F*5, '#d6ecff'); e.deck.shine(1 + F*6, '#d6ecff'); e.glow.intensity = 9*heat*1.4*(1+.15*Math.sin(t*23)); e.chains.forEach((c, i) => { if (!c.held) c.pose({t:t+i*2, tight:.6 + .3*heat, shiver:.03+.1*heat, glow:heat*2.2}); }); }
};
}
