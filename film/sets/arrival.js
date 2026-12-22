// The far side of a satellite's frame: the quiet arrival room on its End island, as structure/ArrivalRoomRuin builds it. A
// roofless hall 13 across, the return frame at its heart, a door in the south wall (z+) under an arch, a porch, and the
// Wastes beyond. X.st.lit 0..1 lights the frame, X.st.eye.visible its last Eye, as in SETS.satellite. Needs kit.js, blocks.js,
// overworld.js and satellite.js.
window.SETS = window.SETS || {};
{
const {SET, TH, V3, hn, rng, ss, cl} = window.TR, R = 6, DX = 1; // the door's middle is x 1; the frame's hole is x 2..3, z -1..0
SETS.arrival = {
  look:{top:'#061226', hor:'#2a7488', low:'#04080e', glow:'#7fd4e0', hemi:.26, hemiSky:'#9ab8e8', hemiGnd:'#5a4a7a', key:1.25, keyCol:'#dfeaff', keyAt:[-20,26,20], rim:.55, rimCol:'#9a86ff', rimAt:[14,8,-12], shadow:24, far:100, fog:[26,190], stars:1, neb:1, shaft:'#7fbccc', shLen:50, ex:1, bloom:.15, motes:260, moteR:16, moteH:10, moteSize:.045, ap:.45},
  build(X){
    const st = X.st = {lit:0, fire:1, torches:[]}, put = X.put, rnd = (x, z, s) => hn(x, z, s);
    SET.isle(X, 34, {hill:4, flat:11, deep:18, seed:23, top:(n, m) => n > .93 ? 'ashen_moss' : n < .13 ? 'worn_end_stone' : 'end_stone'});
    // the floor: a purpur border, a way of slate from the door to the frame's medallion
    for (let x=-R;x<=R;x++) for (let z=-R;z<=R;z++){ const n = rnd(x, z, 80), w = Math.abs(x) === R || Math.abs(z) === R, b = Math.abs(x) === R-1 || Math.abs(z) === R-1; put(x, 0, z, w ? 'void_slate_bricks' : x >= 1 && x <= 4 && z >= -2 && z <= 1 ? 'polished_void_slate' : x >= 0 && x <= 5 && z >= -3 && z <= 2 ? (n < .12 ? 'cobbled_void_slate' : 'void_slate_bricks') : b ? (n < .18 ? 'crumbled_purpur' : 'purpur_block') : Math.abs(x-DX) <= 1 && z > 2 ? (n < .15 ? 'worn_end_stone' : 'polished_void_slate') : n < .2 ? 'worn_end_stone' : n < .27 ? 'crusted_end_stone' : 'end_stone_bricks'); }
    // the walls: pilasters every third block with End Rods, broken panels between
    const rods = []; for (let i=-R;i<=R;i++) for (const [x, z] of [[i,-R],[i,R],[-R,i],[R,i]]){ const corner = Math.abs(x) === R && Math.abs(z) === R, along = Math.abs(z) === R ? x : z, door = z === R && Math.abs(x-DX) <= 3, back = z === -R; if (z === R && Math.abs(x-DX) < 2) continue; if (X.has(x, 1, z)) continue;
      if (corner || ((along % 3)+3) % 3 === 0 || door && Math.abs(x-DX) === 2){ const h = Math.min(6, (corner || door ? 5 : 3 + (rnd(x, z, 31)*2.2|0)) + (back ? 1 : 0)); put(x, 1, z, 'polished_void_slate'); for (let y=2;y<h;y++) put(x, y, z, 'purpur_pillar'); if (corner || door || rnd(x, z, 32) < .7){ put(x, h, z, 'end_stone_bricks'); put(x, h+1, z, 'end_rod'); rods.push([x, h+1, z]); } else put(x, h, z, 'crumbled_purpur'); continue; }
      const h = door ? 4 : back ? 3 + (rnd(x, z, 33)*2|0) : 1 + (rnd(x, z, 33)*3.4|0); put(x, 1, z, 'void_slate_bricks'); for (let y=2;y<=h;y++){ const m = rnd(x*3+y, z, 34); put(x, y, z, m < .15 ? 'worn_end_stone' : m < .22 ? 'crumbled_purpur' : 'end_stone_bricks'); } if (door || rnd(x, z, 35) < .55) put(x, h+1, z, 'end_stone_brick_slab'); if (h >= 3 && rnd(x, z, 36) < .5) put(x, 2, z, 'void_slate_brick_wall'); }
    // the door's arch and porch, and the step down to the ground
    put(DX, 4, R, 'purpur_block'); for (const s of [-1, 1]){ put(DX+s, 5, R, 'end_stone_brick_slab'); put(DX+s, 4, R, 'end_stone_bricks'); } put(DX, 5, R, 'end_stone_bricks'); put(DX, 6, R, 'end_rod'); rods.push([DX, 6, R]);
    for (let x=DX-2;x<=DX+2;x++) for (let z=R+1;z<=R+2;z++) put(x, 0, z, Math.abs(x-DX) === 2 ? 'void_slate_bricks' : rnd(x, z, 95) < .2 ? 'cobbled_void_slate' : 'polished_void_slate'); for (const s of [-2, 2]){ put(DX+s, 1, R+2, 'polished_void_slate'); put(DX+s, 2, R+2, 'purpur_pillar'); put(DX+s, 3, R+2, s < 0 ? 'purpur_pillar' : 'crumbled_purpur'); if (s < 0) put(DX+s, 4, R+2, 'end_stone_bricks'); } put(DX+1, 1, R+4, 'end_cobblestone'); put(DX+3, 1, R+3, 'purpur_block');
    SET.frame(X, 0, 2, -1, st, 1); for (const [x, z] of [[1,-2],[4,-2],[1,1],[4,1]]) put(x, 1, z, 'void_slate_tiles');
    st.light.color.set('#a9c4ff'); st.power = .55; // blue-white: teal would turn the End Stone green
    // the broken frame in the corner, and what has fallen
    put(-4, 1, 3, 'threshold_frame'); put(-3, 1, 4, 'frame_plain_slab'); put(-5, 1, 4, 'end_stone_brick_slab'); for (const [x, z, b] of [[-4,-4,'end_cobblestone'],[-5,-3,'mossy_end_cobblestone'],[5,4,'end_stone_brick_slab'],[-2,-5,'breath_moss_carpet'],[0,4,'breath_moss_carpet'],[-3,0,'breath_moss_carpet']]) put(x, 1, z, b);
    // outside: chorus, litter, and islands away into the haze with an Eyrie among them
    for (const [x, z, k] of [[-13,9,1.1],[14,6,1.2],[-17,-4,.9],[12,-14,1],[-8,20,.9],[17,17,1.1]]) SET.chorus(X, x, z, k); SET.strew(X, [['chorus_litter',10],['spore_puff',6],['end_cobblestone',6],['breath_moss_carpet',8]], 30, {clear:(x, z) => Math.abs(x) < 9 && Math.abs(z) < 11 || Math.abs(x-DX) < 2.5 && z > 0});
    SET.far(X, [[-62,-6,74,17],[48,-12,86,20],[92,4,40,14],[-96,8,30,16],[4,-22,120,26],[-50,2,-60,15],[70,-4,-50,18]]);
    st.rods = rods; st.rl = [[-R,5,R],[R,5,-R],[-R,5,-R],[DX+2,5,R]].map(([x, y, z]) => X.lamp(V3(x*.9, y, z*.9), '#f2e6ff', .11, 9));
    X.key.target.position.set(0, 0, 4); X.key.position.set(-20, 26, 24);
    return {portal:st.c.toArray(), eyeAt:st.eyeAt, arrive:[2.5,1,2.6, 0], landed:[[2.5,0,3],[1,0,3.6],[3.8,0,3.8],[.2,0,4.6]], room:[-2,0,1], door:[DX,0,R], porch:[[DX,0,R+1.5],[DX-1.2,0,R+2.6],[DX+1.2,0,R+2.4],[DX,0,R+3.6]], out:[DX,0,R+7], broken:[-3.5,1,3.5],
      cams:{room:[-4.4,2.2,4.6], back:[1.4,2.4,-4.6], door:[.4,1.7,1.4], porch:[-1.6,1.5,4.4], outside:[5,2.2,17], over:[-14,10,19], portal:[4.9,2.6,3.9]}};
  },
  tick(t, X){ SET.frameTick(t, X, X.st); X.st.rl.forEach((l, i) => { l.intensity = 9*.11*(1 + .04*Math.sin(t*1.3+i)); }); }
};
}
