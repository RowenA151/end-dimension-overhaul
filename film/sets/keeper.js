// Scene 7, The Keeper: a drum of End Stone brick under a broken dome. One cold shaft falls on the Keeper's post; the dead
// great portal stands behind it, a few of its Eyes still lit. z+ is the way in, z- the portal.
window.SETS = window.SETS || {};
{
const {SET, TH, V3, hn, cl} = window.TR;
const R = 13, PIL = [[-6,-5],[6,-5],[-6,5],[6,5]], ALC = [38, 142, 218, 322]; // degrees from +z, clockwise from above
const brick = n => n < .16 ? 'cracked_end_stone_bricks' : n > .84 ? 'worn_end_stone' : 'end_stone_bricks';
const slate = n => n < .2 ? 'cobbled_void_slate' : n > .82 ? 'void_slate_tiles' : 'void_slate_bricks';
const roof = d => d > 11.4 ? 11 : d > 9 ? 12 : d > 6.6 ? 13 : 14;
SETS.keeper = {
  look:{top:'#0a2230', hor:'#0c2731', low:'#04080c', glow:'#2a6a78', stars:.4, neb:.4, hemi:.15, hemiSky:'#8fb4e6', hemiGnd:'#4a3a66', key:2.9, keyCol:'#d3e6ff', keyAt:[5,34,3.5], rim:.1, rimCol:'#7f9cff', rimAt:[-8,10,-12], shadow:18, far:64, fog:[16,80], shaft:'#9cc8f4', shLen:24, ex:1.16, bloom:.14, motes:260, moteR:7, moteH:13, moteCol:'#d6f2fa', moteK:1.2, moteSize:.04, ap:.45},
  build(X){
    const at = (a, d) => [Math.sin(a*Math.PI/180)*d, Math.cos(a*Math.PI/180)*d];
    // floor: rings and spokes; the post in the middle
    for (let x=-18;x<=18;x++) for (let z=-18;z<=20;z++){ const d = Math.hypot(x,z); if (d > 17.5 && Math.abs(x) > 4) continue; const n = SET.vein(x, z, 6, 2.2), r = Math.round(d), spoke = d > 4.6 && d < 11.4 && (x === 0 || z === 0);
      X.put(x, 0, z, d < 1.2 ? 'chiseled_end_stone_bricks' : r === 4 ? 'crying_obsidian' : r === 12 ? 'polished_void_slate' : spoke ? 'void_slate_tiles' : brick(n)); X.put(x, -1, z, 'end_stone'); }
    // the drum, with pilasters and courses
    for (let x=-18;x<=18;x++) for (let z=-18;z<=18;z++){ const d = Math.hypot(x,z); if (d < R+.4 || d > R+4.4) continue; const a = Math.atan2(x,z)*180/Math.PI, near = Math.abs(((a+375)%30)-15) < 2.6 && d < R+1.4;
      for (let y=1;y<=12;y++) X.put(x, y, z, near ? (y === 1 || y === 8 ? 'chiseled_end_stone_bricks' : y > 8 ? 'polished_void_slate' : 'end_stone_bricks') : y === 8 ? 'purpur_block' : y > 8 ? slate(SET.vein(a*.22, y, 8, 2.4)) : y === 1 ? 'polished_void_slate' : brick(SET.vein(a*.22, y, 7, 2.4))); }
    // the dome, open at the crown, and the rock over it
    const hole = (x, z) => Math.hypot((x-2)*.95, z-1.5) + hn(x, z, 5)*1.3 - .4 < 3.7;
    for (let x=-15;x<=15;x++) for (let z=-15;z<=15;z++){ const d = Math.hypot(x,z); if (d > R+1.2 || hole(x,z)) continue; const y = roof(d); for (let k=y;k<=y+3;k++) X.put(x, k, z, k === y ? (Math.round(d) === 9 ? 'polished_void_slate' : slate(SET.vein(x, z, 9, 2.2))) : 'end_stone'); }
    // four alcoves for the Shellwards, each with a lantern
    const wards = [], lan = []; for (const a of ALC){ for (let x=-18;x<=18;x++) for (let z=-18;z<=18;z++){ const [ux, uz] = at(a, 1), f = x*ux + z*uz, s = Math.abs(x*uz - z*ux); if (f < R-1 || f > R+3 || s > 1.7) continue; for (let y=1;y<=(s > 1 ? 3 : 4);y++) X.put(x, y, z, null); X.put(x, 0, z, 'obsidian'); }
      const [x, z] = at(a, R+1.1); wards.push([+x.toFixed(2), 0, +z.toFixed(2)]); const [lx, lz] = at(a, R+.8); X.put(lx, 4, lz, 'soul_lantern'); lan.push(X.lamp(V3(lx, 3.4, lz), '#6fe6ee', .2, 8)); }
    // the way in: a passage and two broad steps down
    for (let z=9;z<=20;z++) for (let x=-3;x<=3;x++){ const e = Math.abs(x) === 3, h = z >= 11 ? 2 : z >= 10 ? 1 : 0; if (z > 12) for (let y=1;y<=8;y++) X.put(x, y, z, e || y > 6 ? (e && z % 3 === 1 ? 'polished_void_slate' : brick(SET.vein(z, y, 4))) : null); if (!e || z < 13) for (let y=1;y<=h;y++) X.put(x, y, z, y === h && z === 11 ? 'chiseled_end_stone_bricks' : 'end_stone_bricks'); if (z === 9 && !e) X.put(x, 1, z, 'end_stone_brick_slab'); }
    for (const x of [-3,3]) X.put(x, 3, 11, 'end_stone_brick_wall'); const door = X.lamp(V3(0,5.4,17), '#8fb8ff', .12, 11);
    // the dead great portal: a tall frame of Threshold Frames on a dais, black inside, its Eyes failing
    for (let x=-5;x<=5;x++) for (let z=-13;z<=-9;z++) for (let y=1;y<=(z < -9 ? 2 : 1);y++) if (Math.hypot(x,z) < R+1) X.put(x, y, z, z === -9 || Math.abs(x) === 5 ? 'end_stone_bricks' : 'void_slate_tiles');
    for (let x=-5;x<=5;x++) for (let y=1;y<=11;y++) for (let z=-15;z<=-12;z++){ const f = Math.abs(x) === 4 || y === 3 || y === 11, i = Math.abs(x) < 4 && y > 3 && y < 11; if (z > -13){ X.put(x, y, z, y < 3 ? 'void_slate_tiles' : null); continue; } if (Math.abs(x) === 5) X.put(x, y, -13, 'obsidian'); else if (z === -13) X.put(x, y, z, f && y > 2 ? 'threshold_frame' : i ? null : 'void_slate_tiles'); else X.put(x, y, z, i ? 'black_concrete' : 'obsidian'); }
    const eyes = []; [[-4,5],[-4,7],[-4,9],[4,5],[4,7],[4,9],[-2,11],[0,11],[2,11],[-2,3],[0,3],[2,3]].forEach(([x,y], i) => { if (i === 1 || i === 5 || i === 9) return; const e = SET.eye(X, x, y-.5, -12.46, '#6ff5cf', 1); e.dead = i % 4 === 0; eyes.push(e); });
    const pl = X.lamp(V3(0,6.2,-7.6), '#6cbcf2', .2, 14);
    // four pillars: the stump and the capital are fixed, the shaft between them can be knocked out
    const plus = [[0,0],[1,0],[-1,0],[0,1],[0,-1]], sq = []; for (let a=-1;a<=1;a++) for (let b=-1;b<=1;b++) sq.push([a,b]);
    const pillars = PIL.map(([x, z], i) => { const top = roof(Math.hypot(x,z)), sh = []; for (const [a,b] of sq){ X.put(x+a, 1, z+b, 'chiseled_end_stone_bricks'); X.put(x+a, top, z+b, 'polished_void_slate'); }
      for (const [a,b] of plus) for (let y=2;y<top;y++){ const id = y === 7 ? 'purpur_block' : y > 7 ? 'void_slate_bricks' : hn(a*3+i, y, b+4) < .14 ? 'cracked_end_stone_bricks' : 'end_stone_bricks', stump = y <= 2 + (hn(a+i, b, 3) > .45 ? 1 : 0); if (stump || y === top-1) X.put(x+a, y, z+b, id); else sh.push([x+a, y, z+b, id]); }
      return Object.assign(SET.breakable(X, sh, {seed:11+i*5}), {at:[x,0,z]}); });
    // what has fallen, what still hangs
    for (const [x,y,z,b] of [[-3,1,-2,'end_cobblestone'],[-4,1,-2,'mossy_end_cobblestone'],[3,1,3,'end_cobblestone_slab'],[-10,1,0,'end_cobblestone'],[-11,1,0,'end_cobblestone'],[-11,2,0,'mossy_end_cobblestone'],[-11,1,1,'end_cobblestone_slab'],[10,1,1,'end_cobblestone'],[11,1,1,'end_stone_bricks'],[11,1,2,'mossy_end_cobblestone'],[2,1,-7,'end_cobblestone_slab'],[-6,1,9,'end_cobblestone_slab'],[6,1,-9,'end_cobblestone']]) X.put(x,y,z,b);
    for (const [x,z,n] of [[-5,1,5],[5,-1,6],[2,-5,4],[-3,-5,3],[-9,3,3],[9,3,4]]){ const y = roof(Math.hypot(x,z)); for (let k=1;k<=n;k++) X.put(x, y-k, z, 'chain'); }
    for (const [x,z,n] of [[-4,0,3],[4,1,4],[0,-4,2],[1,4,3],[-3,3,2]]){ const y = roof(Math.hypot(x,z)); if (X.has(x,y,z)) for (let k=1;k<=n;k++) X.put(x, y-k, z, k === n ? 'driftvine' : 'driftvine_plant'); }
    const bounce = X.lamp(V3(0,2.6,0), '#93b8ff', .22, 18); // the pool of light, thrown back up at the room
    X.kp = {lan, door, pl, eyes, bounce, wake:0};
    return {entrance:[0,2,15], step:[0,2,11], floor:[0,0,8], centre:[0,0,0], portal:[0,2,-10], wards, wardFace:ALC.map(a => (a+180)*Math.PI/180), pillars, pillarAt:PIL.map(([x,z]) => [x,0,z]),
      hide:PIL.map(p => off(p, 2.3, 0)), cams:PIL.map(p => off(p, 4.3, 3.2, .8)), wide:[0,4.6,17], high:[-9.5,9.5,6]};
  },
  // X.kp.wake 0..1: the Keeper wakes, and the portal's Eyes with it
  tick(t, X){ const k = X.kp, w = k.wake, f = (i, a=.08) => 1 + a*Math.sin(t*7.3+i*2.1) + a*.6*Math.sin(t*17+i);
    k.lan.forEach((l, i) => { l.intensity = 9*.2*f(i)*(1+.5*w); }); k.pl.intensity = 9*(.2 + .26*w)*f(5, .04); k.door.intensity = 9*.12; k.bounce.intensity = 9*.22*(1 + .04*Math.sin(t*.9));
    k.eyes.forEach((e, i) => { const s = e.dead ? .06 + .5*Math.max(0, Math.sin(t*3.1+i*4)*Math.sin(t*11+i)-.55) : 1; e.light((.9 + .3*Math.sin(t*1.3+i))*(e.dead ? lerp(s, 1, w) : s)*(1 + 2.2*w)); }); }
};
// out from the middle past a pillar by o, and sideways by s toward the way in
const off = ([x, z], o, s, y=0) => { const d = Math.hypot(x,z), u = x/d, v = z/d, k = Math.sign(x)*-1; return [+(x+u*o+v*s*k).toFixed(2), y, +(z+v*o-u*s*k).toFixed(2)]; };
const lerp = (a, b, u) => a + (b-a)*u;
}
