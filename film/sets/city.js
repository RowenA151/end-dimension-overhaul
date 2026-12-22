// The lore saga's city: an End City going up in the clear End, just after the dragons came. The towers, bridge and ship are
// the game's own pieces, stacked as the game stacks them. The towers stand along z and are seen from +x; no houses, no streets.
// X.ct.build 0..1 lifts the last courses of the second tower into place, one after another. Needs kit.js and structures.js.
window.SETS = window.SETS || {};
{
const {SET, TH, V3, hn, rng, ss, cl, lerp} = window.TR, ZB = 27, OPEN_AT = 14;
SETS.city = {
  look:{top:'#0a0616', hor:'#4b3a78', low:'#07050e', glow:'#a894e8', hemi:.3, hemiSky:'#a99ce0', hemiGnd:'#4e4266', key:1.45, keyCol:'#e4e2ff', keyAt:[34,40,-18], rim:.75, rimCol:'#b48aff', rimAt:[-16,8,14], shadow:44, far:150, fog:[45,260], stars:1.2, neb:.35, shaft:'#7a6ab8', shLen:60, ex:1.05, bloom:.15, motes:160, moteR:20, moteH:12, moteCol:'#d8ccff', moteSize:.045, ap:.35},
  build(X){
    SET.isle(X, 46, {hill:2.4, flat:33, deep:22, seed:61, top:() => 'end_stone'});
    const T = (n, x, y, z, q) => SET.tpl(X, n, x, y+1, z, q);
    // the first tower, finished: base, two floors, roof, then the shaft and its crown
    T('base_floor', 0, 0, 0); T('second_floor_1', -1, 0, -1); T('third_floor_1', -2, 4, -2); T('third_roof', -3, 12, -3); T('tower_base', 1, 9, 1); for (const y of [16,20,24]) T('tower_piece', 1, y, 1); T('tower_top', 0, 28, 0);
    // the second: its courses above OPEN_AT are still to come
    const loose = [], low = {keep:null}; const part = (n, x, y, z) => { T(n, x, y, z, {keep:(a, b) => y+b < OPEN_AT}); T(n, x, y, z, {keep:(a, b) => y+b >= OPEN_AT, into:loose}); }; part('base_floor', 0, 0, ZB); part('second_floor_2', -1, 0, ZB-1); part('second_roof', -2, 8, ZB-2); part('tower_base', 1, 5, ZB+1); for (const y of [12,16,20]) part('tower_piece', 1, y, ZB+1); part('tower_top', 0, 24, ZB);
    // the lowest open course is ragged, some of its blocks set already
    const rows = {}; for (const c of loose){ if (c[1] === OPEN_AT+1 && hn(c[0], c[2], 4) > .45){ X.put(...c); continue; } (rows[c[1]] = rows[c[1]] || []).push(c); }
    // the bridge between them at the finished tower's first landing, and a doorway cut at each end
    const BY = 10; for (let z=8;z<ZB;z+=4) T('bridge_piece', 2, BY, z, {keep:(a, b, c) => z+c < ZB+1}); for (const z of [7, ZB+1]) for (let x=3;x<=5;x++) for (let y=1;y<=3;y++) X.put(x, BY+1+y, z, null);
    // the ship, moored at the tall tower by its own short bridge
    T('ship', -2, 17, -39); const MY = 22; for (const z of [-3, -7]) T('bridge_piece', 2, MY, z); for (let x=3;x<=5;x++) for (let y=1;y<=3;y++) X.put(x, MY+1+y, 1, null);
    // what the builders work from: purpur in stacks, glass, rods, beside the lane
    for (const [x, y, z, b] of [[12,1,6,'purpur_block'],[12,1,7,'purpur_block'],[12,2,7,'purpur_block'],[11,1,7,'purpur_pillar'],[12,1,17,'purpur_block'],[11,1,17,'purpur_block'],[11,2,17,'purpur_block'],[11,1,18,'purpur_slab'],[12,1,26,'end_stone_bricks'],[12,1,27,'end_stone_bricks'],[12,2,26,'end_stone_bricks'],[11,1,34,'purpur_pillar'],[12,1,34,'purpur_pillar'],[11,1,35,'magenta_stained_glass'],[21,1,1,'purpur_block'],[22,1,1,'purpur_block'],[21,2,1,'purpur_slab']]) X.put(x, y, z, b);
    for (const [x, z, k] of [[-20,8,1],[-16,34,1.2],[30,-14,1.1],[27,42,1],[-24,-14,1.3],[36,20,.9]]) SET.chorus(X, x, z, k); SET.far(X, [[-90,-6,-40,22],[-70,2,70,18],[110,-10,-30,20],[40,-14,-120,26],[-20,-4,-130,16],[20,-8,130,22]]);
    const courses = Object.keys(rows).map(Number).sort((a, b) => a-b).map(y => { const g = SET.loose(X, rows[y]); return {y, g}; });
    const glow = [[9.6,3.4,5],[9.6,3.4,ZB+5],[4,32,4]].map(([x, y, z], i) => X.lamp(V3(x, y, z), '#f0dcff', i === 2 ? .22 : .16, 14));
    X.ct = {build:0, courses, glow, set:-1}; X.key.target.position.set(4, 8, 14); X.key.position.set(38, 48, -4);
    const top = (x, z, y=48) => { while (y > 0 && !X.has(x, y, z)) y--; return y; };
    return {lane:[[15,0,5],[15,0,29]], builders:[5,10.5,17,23,29].map(z => [15,0,z, -Math.PI/2]), stacks:[[12,2,7],[11,2,17],[12,2,26],[12,1,34]], ender:[23,0,17, -Math.PI/2], doorA:[10,0,4.5], doorB:[10,0,ZB+4.5], bridge:[4,BY+2,18], ledge:[4,top(4, 4),4, Math.PI/2], openTop:[4,OPEN_AT+1,ZB+4], ship:[4,26,-24],
      cams:{lane:[27,2.2,3], laneLow:[18.5,1,33], up:[22,.7,13], ender:[26,2.6,19.5], wide:[46,9,38], ledge:[10.5,36,11], work:[15,17,ZB+13], ship:[26,20,-30]}};
  },
  // X.ct.set is the course that landed in this frame, else -1: use it for the sound
  tick(t, X){ const C = X.ct, n = C.courses.length; let done = 0; C.courses.forEach((c, i) => { const u = cl(C.build*(n+1.5) - i, 0, 1.5)/1.5, k = ss(cl(u)); c.g.visible = u > 0; c.g.position.y = (1-k)*3.2; if (u >= 1) done++; }); C.set = done > (C.done ?? 0) ? done-1 : -1; C.done = done; if (C.set >= 0 && X.emit) X.emit('end_rod', V3(4, C.courses[C.set].y+.5, ZB+4), {n:14, r:3.6, flat:true, v:[0,.3,0], sp:.4, size:.12, life:.9}); C.glow.forEach((l, i) => { l.intensity = 9*(i === 2 ? .22 : .16)*(1 + .05*Math.sin(t*1.1+i*2)); }); }
};
}
