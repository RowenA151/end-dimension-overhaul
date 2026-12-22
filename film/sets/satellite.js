// A satellite's stronghold in the Overworld, laid out as the mod builds it (structure/ThresholdStrongholdPiece and
// StrongholdCampPiece): x is the game's x less 11, z the same, so z- is the way out and z+ the way in.
//   SETS.satellite_out, satellite_out_dusk   the hillside, the gatehouse stub over the stair, the pillagers' camp; ground at y 0
//   SETS.satellite                           the rooms, from the stair (floor y 0 at z 14) to the portal room; ground is at y 14
// X.st.lit 0..1 lights the frame; X.st.eye.visible is its last Eye. Needs kit.js, blocks.js and overworld.js.
window.SETS = window.SETS || {};
{
const {SET, TH, V3, hn, rng, ss, cl, lerp} = window.TR, W = window.WK, G = 14; // the surface is 14 over the floors
// the frame's surface: drifting stars behind a dark pane (the same as scene 1's)
const pane = SET.pane = (w, h) => new TH.Mesh(new TH.PlaneGeometry(w, h), new TH.ShaderMaterial({uniforms:{t:{value:0}, k:{value:0}}, transparent:true, vertexShader:'varying vec3 p; varying vec3 v; void main(){ p = position; vec4 q = modelMatrix*vec4(position,1.); v = q.xyz-cameraPosition; gl_Position = projectionMatrix*viewMatrix*q; }',
  fragmentShader:`varying vec3 p, v; uniform float t, k; float h(vec2 q){ return fract(sin(dot(q, vec2(127.1,311.7)))*43758.5453); }
  void main(){ vec3 c = vec3(.004,.02,.03); vec2 q = p.xy; for (int i=1;i<9;i++){ float d = float(i)*.32; vec2 u = (q + v.xz/max(abs(v.y),.3)*d*.35)*(3.+float(i)*.9)+vec2(t*.13*float(i%3-1), t*.1)+float(i)*7.3; vec2 g = floor(u*1.6); float r = h(g); float s = step(.72, r)*smoothstep(.5,.1,length(fract(u*1.6)-.5)); c += s*mix(vec3(.1,.9,.85), vec3(.55,.3,1.), h(g+3.))*(1.3/float(i)+.15)*(.6+.4*sin(t*3.+r*40.)); }
  float e = smoothstep(.0,.35,k); gl_FragColor = vec4(c*2.6*k + vec3(.15,1.2,1.3)*pow(max(1.-abs(k-.5)*2.,0.),2.)*2., e); }`}));
const patch = (x, y, z, s) => SET.vein(x*1.3 + z*2.1, y*1.4 + z*.7, s, 2.3), roll = (x, y, z, s) => hn(x*7 + y*3, z*5 + y, s);
const wall = (x, y, z) => { const r = patch(x, y, z, 11); return r < .2 ? 'mossy_stone_bricks' : r > .76 ? 'cracked_stone_bricks' : 'stone_bricks'; };
const trim = (x, y, z) => patch(x, y, z, 13) < .28 ? 'mossy_stone_bricks' : 'polished_andesite', pillar = (x, y, z) => y % 3 === 0 ? 'chiseled_stone_bricks' : patch(x, y, z, 14) < .28 ? 'mossy_stone_bricks' : 'stone_bricks';

// writes in the stronghold's own coordinates, dy lower
const kit = (X, dy) => { const set = (x, y, z, b) => X.put(x, y+dy, z, b), fill = (x0, y0, z0, x1, y1, z1, b) => { for (let x=x0;x<=x1;x++) for (let y=y0;y<=y1;y++) for (let z=z0;z<=z1;z++) set(x, y, z, typeof b === 'function' ? b(x, y, z) : b); };
  const shell = (x0, y0, z0, x1, y1, z1) => { for (let x=x0;x<=x1;x++) for (let y=y0;y<=y1;y++) for (let z=z0;z<=z1;z++) set(x, y, z, x === x0 || x === x1 || y === y0 || y === y1 || z === z0 || z === z1 ? wall(x, y, z) : null); };
  const floor = (x0, z0, x1, z1) => { for (let x=x0;x<=x1;x++) for (let z=z0;z<=z1;z++) set(x, 0, z, x === x0 || x === x1 || z === z0 || z === z1 ? trim(x, 0, z) : wall(x, 0, z)); };
  const doorway = z => { fill(-1, 1, z, 1, 3, z, null); for (let y=1;y<=3;y++) for (const x of [-2, 2]) set(x, y, z, pillar(x, y, z)); set(-1, 3, z, 'stone_brick_stairs_tw'); set(1, 3, z, 'stone_brick_stairs_te'); for (let x=-2;x<=2;x++) set(x, 4, z, 'chiseled_stone_bricks'); };
  const corbels = (x0, z0, x1, z1, y) => { for (let x=x0;x<=x1;x++){ set(x, y, z0, 'stone_brick_stairs_tn'); set(x, y, z1, 'stone_brick_stairs_ts'); } for (let z=z0+1;z<z1;z++){ set(x0, y, z, 'stone_brick_stairs_tw'); set(x1, y, z, 'stone_brick_stairs_te'); } };
  const webs = (x0, z0, x1, z1, y, c) => { for (let x=x0;x<=x1;x++) for (let z=z0;z<=z1;z++){ const ex = x === x0 || x === x1, ez = z === z0 || z === z1; if (!X.has(x, y+dy, z) && roll(x, y, z, 23) < c*(ex && ez ? 3 : ex || ez ? 1 : .25)) set(x, y, z, 'web_plant'); } };
  const roots = (x0, z0, x1, z1, y, c) => { for (let x=x0;x<=x1;x++) for (let z=z0;z<=z1;z++) if (!X.has(x, y+dy, z) && roll(x, y, z, 29) < c) set(x, y, z, 'roots_plant'); };
  return {set, fill, shell, floor, doorway, corbels, webs, roots}; };

// the stair and corridor, shared by both sets
function wayIn(X, dy, st){
  const {set, fill, webs, doorway} = kit(X, dy), torch = (x, y, z, f, i=.2, d=9) => { set(x, y, z, 'wall_torch_' + f); const l = X.lamp(V3(x + (f === 'e' ? .1 : f === 'w' ? -.1 : 0), y+dy+.1, z + (f === 's' ? .1 : f === 'n' ? -.1 : 0)), '#ffa24d', i, d); st.torches.push([l, i]); return l; };
  for (let z=0;z<=14;z++){ const f = Math.max(0, 14-z); for (let x=-2;x<=2;x++) for (let y=Math.max(0, f-1);y<=f+5;y++) set(x, y, z, wall(x, y, z)); fill(-1, f+1, z, 1, f+4, z, null);
    for (let x=-1;x<=1;x++) set(x, f, z, f ? (x === 0 && roll(x, f, z, 41) < .3 ? 'stone_brick_slab_b' : roll(x, f, z, 42) < .25 ? 'mossy_stone_brick_stairs_n' : 'stone_brick_stairs_n') : wall(x, f, z));
    if (z % 4 === 1){ for (let y=f+1;y<=f+4;y++) for (const x of [-2, 2]) set(x, y, z, pillar(x, y, z)); set(-1, f+4, z, 'stone_brick_stairs_tw'); set(1, f+4, z, 'stone_brick_stairs_te'); } }
  fill(-1, G, 0, 1, G+5, 1, null); for (let x=-1;x<=1;x++) set(x, G, 0, 'stone_brick_stairs_n'); set(0, G-1, 1, 'mossy_stone_brick_stairs_n'); set(-1, G-1, 1, 'stone_brick_stairs_n'); set(1, G-1, 1, 'stone_brick_stairs_n');
  for (let z=0;z<=1;z++) for (const x of [-2, 2]) for (let y=G+1;y<=G+5;y++) set(x, y, z, null);
  for (let z=15;z<=20;z++){ for (let x=-2;x<=2;x++) for (let y=0;y<=5;y++) set(x, y, z, Math.abs(x) === 2 || !y || y === 5 ? wall(x, y, z) : null); set(-1, 4, z, 'stone_brick_stairs_tw'); set(1, 4, z, 'stone_brick_stairs_te'); if (roll(0, 0, z, 47) > .2) set(0, 0, z, 'smooth_stone'); }
  for (const x of [-2, 2]) for (const y of [2, 3]){ set(x, y, 17, 'iron_bars_wall_5'); set(x*1.5, y, 17, 'stone'); set(x*1.5, y, 16, 'stone'); set(x*1.5, y, 18, 'stone'); }
  torch(-1, f7(3), 11, 'e'); torch(1, 3, 18, 'w', .22, 10); webs(-1, 15, 1, 20, 4, .16); }
const f7 = y => y + 3;

// a frame of eight round a 2x2 hole at y 1; sockets on four of them, three with Eyes; the last Eye sits on the near side
function frame(X, dy, cx, cz, st, near=-1){
  const ring = [[-1,0],[-1,1],[2,0],[2,1],[0,-1],[1,-1],[0,2],[1,2]], last = near < 0 ? [0,-1] : [0,2], eyes = [[-1,1],[2,0], near < 0 ? [1,2] : [1,-1]]; const same = (a, b) => a[0] === b[0] && a[1] === b[1];
  for (const c of ring) X.put(cx+c[0], 1+dy, cz+c[1], same(c, last) ? 'frame_plain_slab' : eyes.some(e => same(e, c)) ? 'frame_eye_slab' : 'threshold_frame');
  st.eye = new TH.Group(); const e = X.blk('frame_eye_slab', 0, 0, 0, {g:st.eye}); e.scale.setScalar(1.002); st.eye.position.set(cx+last[0], .5+dy, cz+last[1]); st.eye.visible = false; X.s.add(st.eye); st.eyeAt = [cx+last[0], 1.1+dy, cz+last[1]];
  st.pane = pane(2, 2); st.pane.rotation.x = -Math.PI/2; st.pane.position.set(cx+.5, .72+dy, cz+.5); X.s.add(st.pane); st.light = X.lamp(V3(cx+.5, 1.6+dy, cz+.5), '#5ff0ea', 0, 17); st.c = V3(cx+.5, .9+dy, cz+.5); }
const frameTick = (t, X, st) => { const k = cl(st.lit), u = st.pane.material.uniforms; u.k.value = k; u.t.value = t; st.light.intensity = (st.power || 1)*(Math.sin(k*Math.PI)*4 + ss(k)*1.5)*(1 + .06*Math.sin(t*7)); st.pane.visible = k > .01; if (k > .2 && X.pour) X.pour('frame', 26*k, n => X.emit('reverse_portal', st.c, {n, r:1, flat:true, v:[0,1.3,0], sp:.25, size:.09, life:1.7, col:'#8ff4ee'})); };
const burn = (t, st) => st.torches.forEach(([l, i], j) => { l.intensity = 9*i*st.fire*(1 + .13*Math.sin(t*9+j*2) + .08*Math.sin(t*23+j)); });
const banner = (X, x, y, z, d) => X.put(x, y, z, 'illager_banner_wall_' + d);

function rooms(X){
  const st = X.st = {lit:0, fire:1, torches:[]}, K = kit(X, 0), {set, fill, shell, floor, doorway, corbels, webs, roots} = K;
  const hang = (x, y, z, up, i=0, d=10) => { set(x, y, z, 'lantern_hang'); for (let k=y+1;k<=up;k++) set(x, k, z, 'chain'); if (i) st.torches.push([X.lamp(V3(x, y-.7, z), '#ffbf78', i, d), i]); }, torch = (x, y, z, f, i=0, d=9) => { set(x, y, z, 'wall_torch_' + f); if (i) st.torches.push([X.lamp(V3(x, y+.1, z), '#ffa24d', i, d), i]); };
  // passages to the side rooms, then the side rooms: guardroom, cistern, map room, cells
  shell(-8, 0, 15, -2, 4, 17); shell(-12, 0, 23, -7, 4, 25); shell(7, 0, 27, 12, 4, 29); shell(5, 0, 33, 10, 4, 35);
  shell(-20, 0, 12, -8, 6, 20); floor(-19, 13, -9, 19); corbels(-19, 13, -9, 19, 5); for (const x of [-18, -15, -12]){ set(x, 1, 13, 'bed_slab_red_head_n'); set(x, 1, 14, 'bed_slab_red_foot_n'); } for (let x=-16;x<=-14;x++) set(x, 1, 16, 'spruce_slab_t'); set(-17, 1, 16, 'spruce_stairs_w'); set(-13, 1, 16, 'spruce_stairs_e'); hang(-15, 4, 16, 5, .22, 12); for (const [x, y] of [[-18,1],[-17,1],[-18,2]]) set(x, y, 19, 'barrel'); set(-14, 1, 19, 'smithing_table'); set(-11, 1, 19, 'fletching_table'); banner(X, -12, 3, 19, 'n'); torch(-19, 3, 16, 'e');
  shell(-24, -3, 21, -12, 6, 31); floor(-23, 22, -13, 30); fill(-23, -2, 22, -13, -1, 30, wall); fill(-20, 0, 24, -16, 0, 28, null); SET.water(X, -20, 24, -16, 28, -.12); for (let x=-21;x<=-15;x++) for (let z=23;z<=29;z++) if ((x === -21 || x === -15 || z === 23 || z === 29) && !(x === -18 && z === 29) && !(x === -15 && z === 24)) set(x, 1, z, 'stone_brick_wall_' + ((z === 23 || z === 29 ? (x > -21 ? 8 : 0) | (x < -15 ? 2 : 0) : 0) | (x === -21 || x === -15 ? (z > 23 ? 1 : 0) | (z < 29 ? 4 : 0) : 0))); for (let y=-1;y<=5;y++) set(-18, y, 26, pillar(-18, y, 26)); corbels(-23, 22, -13, 30, 5); hang(-14, 4, 23, 5, .16, 11); hang(-22, 4, 29, 5); roots(-22, 23, -14, 29, 5, .09); webs(-22, 23, -14, 29, 5, .06);
  shell(12, 0, 21, 22, 6, 31); floor(13, 22, 21, 30); for (let i=-2;i<=2;i++){ set(17+i, 0, 26, 'polished_andesite'); set(17, 0, 26+i, 'polished_andesite'); } set(17, 0, 26, 'chiseled_stone_bricks'); for (let x=15;x<=19;x++) set(x, 1, 29, 'spruce_slab_t'); set(17, 1, 23, 'lectern_s'); set(14, 1, 22, 'cartography_table'); set(20, 1, 22, 'cartography_table'); set(13, 1, 30, 'barrel'); set(21, 1, 30, 'barrel'); corbels(13, 22, 21, 30, 5); hang(17, 4, 26, 5, .24, 13); banner(X, 17, 3, 30, 'n'); webs(14, 23, 20, 29, 5, .08);
  { const M = ['.PPPPP.','PWOOOWP','POCCCOP','PWOOOWP','.PPPPP.']; const mural = (f, w, h) => { for (let r=0;r<h;r++) for (let c=0;c<w;c++){ const q = M[r*5/h|0][c*7/w|0]; f(c, r, hn(c, r, 19) < .08 ? 'worn_end_stone' : {O:'obsidian', C:'crying_obsidian', P:'end_stone', W:'worn_end_stone', '.':'purpur_block'}[q]); } }; mural((c, r, b) => set(22, 5-r, 23+c, b), 7, 5); st.mural = mural; }
  shell(10, 0, 31, 22, 5, 43); floor(11, 32, 21, 42); for (let x=11;x<=21;x++) for (let y=1;y<=4;y++) set(x, y, 36, x === 14 || x === 18 ? pillar(x, y, 36) : 'iron_bars_wall_10'); for (let z=37;z<=42;z++) for (let y=1;y<=4;y++){ set(14, y, z, wall(14, y, z)); set(18, y, z, wall(18, y, z)); } fill(12, 1, 36, 12, 2, 36, null); set(11, 1, 42, 'bone_block'); set(13, 1, 41, 'web_plant'); set(21, 1, 42, 'hay_block'); set(21, 1, 32, 'barrel'); set(20, 1, 32, 'crafting_table'); torch(11, 3, 33, 'e', .2, 11); torch(21, 3, 34, 'w');
  wayIn(X, 0, st);
  // the survey library
  shell(-8, 0, 21, 8, 7, 31); for (let x=-7;x<=7;x++) for (let z=22;z<=30;z++) set(x, 0, z, Math.abs(x) === 7 || z === 22 || z === 30 ? trim(x, 0, z) : (x+z) % 2 ? wall(x, 0, z) : 'stone_bricks'); corbels(-7, 22, 7, 30, 6); doorway(21); doorway(31);
  for (let z=23;z<=29;z++) for (const x of [-7, 7]){ if (z === 26){ for (let y=1;y<=6;y++) set(x, y, z, pillar(x, y, z)); continue; } for (let y=1;y<=3;y++){ const r = roll(x, y, z, 61); set(x, y, z, r < .12 ? null : r < .2 ? 'web_plant' : 'bookshelf'); } set(x - Math.sign(x), 4, z, 'stone_brick_slab_t'); set(x, 4, z, 'stone_bricks'); }
  // (the mod stands the reading table across the middle; here it is moved west so four can run abreast)
  for (let z=25;z<=27;z++) set(-4, 1, z, z === 26 ? 'lectern_e' : 'spruce_slab_t'); set(-5, 1, 25, 'spruce_stairs_w'); set(-3, 1, 28, 'spruce_stairs_s'); hang(0, 5, 26, 6, .21, 15); for (const [x, z] of [[-4,23],[4,23],[-4,29],[4,29]]) hang(x, 5, z, 6); webs(-6, 23, 6, 29, 6, .1); roots(-6, 23, 6, 29, 6, .06); banner(X, -4, 4, 22, 's'); banner(X, 4, 4, 22, 's'); for (const [x, z] of [[5,24],[5,25],[-5,29]]) set(x, 1, z, 'bookshelf');
  // the storeroom: the chest with the Cluster Chart
  shell(-5, 0, 31, 5, 5, 37); floor(-4, 32, 4, 36); doorway(31); doorway(37); set(-3, 1, 35, 'chest_wall_e'); set(-3, 1, 33, 'barrel'); set(-3, 2, 33, 'barrel_e'); set(-3, 1, 34, 'barrel_e'); set(3, 1, 36, 'barrel'); set(3, 1, 35, 'web_plant'); set(3, 1, 33, 'void_altar'); torch(-3, 3, 32, 's', .2, 9); torch(3, 3, 36, 'n'); webs(-4, 32, 4, 36, 4, .12);
  // the portal room
  shell(-7, 0, 37, 7, 9, 49); floor(-6, 38, 6, 48); doorway(37); for (const [a, b, rail] of [[-5,-4,-3],[5,6,4]]){ for (let x=a;x<=b;x++){ for (let z=40;z<=45;z++){ set(x, -1, z, wall(x, -1, z)); set(x, 0, z, 'lava'); } set(x, 1, 39, 'stone_brick_wall_10'); set(x, 1, 46, 'stone_brick_wall_10'); } for (let z=39;z<=46;z++) set(rail, 1, z, z === 39 || z === 46 ? 'stone_brick_wall_' + (z === 39 ? 4 : 1) : 'stone_brick_wall_5'); }
  for (let x=-1;x<=2;x++){ set(x, 1, 40, 'stone_brick_slab_b'); set(x, 1, 45, 'stone_brick_slab_b'); } for (let z=41;z<=44;z++){ set(-2, 1, z, 'stone_brick_slab_b'); set(3, 1, z, 'stone_brick_slab_b'); } set(0, 1, 39, 'stone_brick_stairs_s'); set(1, 1, 39, 'stone_brick_stairs_s'); for (const [x, z] of [[-1,41],[2,41],[-1,44],[2,44]]) set(x, 1, z, 'chiseled_stone_bricks'); for (const x of [0, 1]) for (const z of [42, 43]) set(x, 0, z, 'black_concrete');
  frame(X, 0, 0, 42, st); for (const [x, z] of [[-6,38],[6,38],[-6,48],[6,48]]) for (let y=1;y<=8;y++) set(x, y, z, pillar(x, y, z)); corbels(-6, 38, 6, 48, 8); st.mural((c, r, b) => set(-3+c, 7-r, 49, b), 7, 5); for (let c=-3;c<=3;c++) set(c, 2, 48, 'end_stone_brick_slab');
  for (const z of [41, 44]) for (const x of [-7, 7]){ set(x, 4, z, 'iron_bars_wall_5'); set(x + Math.sign(x), 4, z, 'stone'); } torch(-6, 4, 42, 'e'); torch(6, 4, 43, 'w'); torch(-4, 4, 48, 'n', .16, 10); torch(4, 4, 48, 'n'); hang(0, 6, 46, 8); set(5, 1, 47, 'spawner'); webs(-5, 39, 5, 47, 8, .07); for (const [x, z, n] of [[-3,40,3],[4,45,2],[-4,46,4]]) for (let k=0;k<n;k++) set(x, 8-k, z, 'chain');
  st.lava = [-4.5, 5.5].map(x => X.lamp(V3(x, 1.1, 42.5), '#ff7a2a', .25, 12));
  // cut the openings last
  fill(-8, 1, 16, -2, 3, 16, null); fill(-12, 1, 24, -7, 3, 24, null); fill(7, 1, 28, 12, 3, 28, null); fill(5, 1, 34, 10, 3, 34, null); fill(-1, 1, 21, 1, 2, 21, null);
  // what has fallen
  for (const [x, z, b] of [[-1,19,'stone_brick_slab_b'],[3,29,'cobblestone'],[2,30,'stone_brick_slab_b'],[-6,46,'web_plant'],[1,33,'brown_carpet'],[-3,47,'cobblestone'],[-4,47,'mossy_cobblestone']]) set(x, 1, z, b);
  // round the mouth of the stair, enough of the hill to see from below
  for (let x=-9;x<=9;x++) for (let z=-12;z<=3;z++) if (Math.abs(x) > 1 || z < 0) if (!X.has(x, G, z)){ X.put(x, G, z, 'grass_block'); X.put(x, G-1, z, 'dirt'); } for (const [x, z] of [[-4,-4],[4,-6],[-6,-9]]) SET.tree(X, x, G, z, 'spruce');
  X.key.target.position.set(0, 7, 22); X.key.position.set(X.look.keyAt[0], X.look.keyAt[1]+7, X.look.keyAt[2]+22);
  const run = []; for (let z=39;z>=14;z--) run.push([0, 0, z]); for (let z=13;z>=0;z--) run.push([0, 14-z, z]); run.push([0, 14, -3]);
  return {stairTop:[0,14,-1], stairFoot:[0,0,14.5], corridor:[0,0,17.5], library:[[0,0,24],[-1.8,0,25.6],[1.8,0,25],[3.4,0,27]], lectern:[-4,1,26], guardroom:[-11,0,16], cistern:[-14.2,0,25], mapRoom:[14,0,27], cells:[12,0,34], chest:[-3,0,35], atChest:[-1.7,0,35, -Math.PI/2], store:[[-1.7,0,35],[.2,0,33.6],[1.6,0,34.6],[1.2,0,36]], altar:[3,0,33],
    portal:st.c.toArray(), eyeAt:st.eyeAt, atFrame:[0,.95,39.9,0], room:[[0,0,38.8],[-1.6,0,38.6],[2,0,38.7],[3,0,38.4]], behind:[.5,0,47], crawler:[.5,0,46.6], run, lanes:[-1.05,-.35,.35,1.05],
    cams:{stairUp:[.8,1.3,16.5], stairDown:[.5,15.2,1.4], corridor:[-.8,1.6,20.4], library:[5.6,3.4,29.4], libraryLow:[1,.9,22.4], lectern:[-1.4,1.9,28.4], map:[13.8,2.6,29], cistern:[-13.6,2.6,29.4], store:[3.4,2.6,35.6], chest:[-.6,1.9,33], portal:[-2.4,3.4,38.6], portalSide:[5.2,3.2,47.4], frame:[1.8,2.5,46.6], runBack:[0,1,13], runHead:[.4,1.6,24]}};
}

function outside(X, o){
  const st = X.st = {lit:0, fire:1, torches:[], smoke:V3(0, .7, -9)}, K = kit(X, -G), r = rng(17), E = 62;
  // a dell: flat round the camp, the hill the stronghold lies under rising to the south, woods all round
  const high = (x, z) => { const d = Math.hypot(x*.9, z+9), v = SET.vein(x+20, z, 55, 7); let h = ss(cl((d-17)/24))*6 + ss(cl((d-16)/10))*(v-.4)*4; const s = cl((z-3 - Math.max(0, 3-Math.abs(x))*.2)/17); h = Math.max(h, ss(s)*(10+v*4) * ss(cl((40-Math.abs(x))/22))); if (z < 3 && Math.abs(x) < 4 && z > -20) h = 0; return cl(Math.round(h), 0, 13); };
  const trail = (x, z) => Math.abs(x - Math.sin(z*.13)*2.2*cl((-z-6)/8)) + (hn(x, z, 4)-.5)*1.4 < 1.3 && z < 0;
  for (let x=-E;x<=E;x++) for (let z=-64;z<=52;z++){ if (Math.hypot(x, z+6) > E) continue; if (Math.abs(x) <= 1 && z >= 0 && z <= 1) continue; const h = high(x, z), n = hn(x, z, 12), lo = Math.min(high(x+1,z), high(x-1,z), high(x,z+1), high(x,z-1)), w = SET.vein(x, z, 33, 6); X.put(x, h, z, trail(x, z) ? (n > .7 ? 'coarse_dirt' : 'path_slab') : w > .74 ? 'podzol' : w < .16 ? 'moss_block' : 'grass_block'); for (let y=h-1;y>=Math.min(lo, h-1);y--) X.put(x, y, z, y < h-2 ? (hn(x, y, z) > .8 ? 'mossy_cobblestone' : 'stone') : 'dirt'); }
  wayIn(X, -G, st); { const {set} = K; for (let z=0;z<=1;z++) for (const x of [-2, 2]) set(x, G, z, wall(x, 0, z)); for (let x=-2;x<=2;x++) if (!X.has(x, 1, 2)) set(x, G+1, 2, null); }
  // the gatehouse the pillagers dug out: a broken arch round the mouth, its columns, and what still stands of its walls
  const P = (x, y, z, b) => X.put(x, y, z, b); for (const [x, z, h] of [[-3,-3,5],[3,-3,5],[-3,3,6],[3,3,3]]){ const g = high(x, z); P(x, g, z, 'chiseled_stone_bricks'); for (let y=1;y<h;y++) P(x, g+y, z, pillar(x, y, z)); P(x, g+h, z, z > 0 || h < 5 ? 'mossy_stone_brick_wall' : 'chiseled_stone_bricks'); } for (let x=-2;x<=2;x++) if (x !== 1) P(x, 5, -3, x % 2 ? 'stone_brick_stairs_tn' : 'stone_brick_stairs_ts'); P(-2, 6, -3, 'stone_brick_slab_b'); P(-3, 6, -3, 'mossy_stone_brick_wall');
  for (let y=1;y<=6;y++) for (let x=-6;x<=6;x++){ if (Math.abs(x) < 2 && y < 4 || Math.hypot(x*.8, y*1.05) > 5.4 - hn(x, y, 8)*1.8) continue; if (high(x, 3) < y) P(x, y, 3, y === 4 && Math.abs(x) < 2 ? 'chiseled_stone_bricks' : wall(x, y, 3)); } for (const x of [-6, 6]) for (let z=4;z<=9;z++) for (let y=1;y<=5-(z>>2)+hn(x,z,3)*2;y++) if (high(x, z) < y) P(x, y, z, wall(x, y, z));
  for (let x=-1;x<=1;x++) for (let z=-4;z<=-1;z++) if (hn(x, z, 45) > .25) P(x, 0, z, hn(x, z, 46) < .35 ? 'mossy_cobblestone' : wall(x, 0, z)); for (const [x, z, b] of [[4,-1,'cracked_stone_bricks'],[5,-2,'stone_brick_slab_b'],[-4,-1,'mossy_stone_brick_stairs_e'],[1,-5,'stone_brick_slab_b'],[-5,1,'mossy_cobblestone'],[4,1,'mossy_stone_bricks'],[4,-5,'cobblestone']]) if (!X.has(x, high(x,z)+1, z)) P(x, high(x, z)+1, z, b); for (const [x, y] of [[-4,3],[-3,2],[4,2],[3,1],[5,1]]) if (!X.has(x, y, 2)) P(x, y, 2, 'vine');
  // the camp
  const at = (x, z) => high(x, z)+1, tent = (x0, z0, w, len, wool) => { const half = w>>1; for (let z=z0;z<z0+len;z++) for (let d=0;d<w;d++){ const x = x0+d, h = half - Math.abs(d-half); if (!h) P(x, 1, z, wool); P(x, h+2, z, d === half ? 'dark_oak_log_z' : (z-z0) % 2 === 0 && h === 1 ? 'gray_wool' : wool); } for (const z of [z0-1, z0+len]){ for (let y=0;y<=half;y++) P(x0+half, y+1, z, 'dark_oak_fence_wall_0'); P(x0+half, half+2, z, 'dark_oak_log_z'); } P(x0+half, 1, z0+1, 'brown_carpet'); P(x0+half, 1, z0+2, 'brown_carpet'); };
  if (!X.noCamp){ tent(6, -13, 5, 5, 'white_wool'); tent(-11, -12, 5, 4, 'light_gray_wool'); P(0, 1, -9, 'campfire_plant_n'); for (const [x, z, a] of [[-1,-11,'x'],[0,-11,'x'],[2,-9,'z'],[2,-8,'z'],[-2,-10,'z']]) P(x, 1, z, 'stripped_dark_oak_log_' + a); for (const [x, z] of [[-6,-4],[7,-17]]){ P(x, 1, z, 'barrel'); P(x+1, 1, z, 'barrel'); P(x, 2, z, 'barrel_n'); P(x, 1, z-1, 'dark_oak_planks'); } P(-3, 1, -5, 'cartography_table'); P(3, 1, -16, 'fletching_table'); P(4, 1, -7, 'hay_block'); for (const [x, z, d] of [[-7,-5,'n'],[7,-5,'n'],[0,-19,'n']]){ P(x, 1, z, 'dark_oak_fence_wall_0'); P(x, 2, z, 'dark_oak_fence_wall_0'); P(x, 3, z, 'dark_oak_fence_wall_0'); banner(X, x, 3, z-1 < -20 ? z : z, d); P(x, 2, z, 'dark_oak_fence_wall_0'); } st.fireL = X.lamp(V3(0, 1.2, -9), '#ff9440', .24, 14); }
  // woods, undergrowth
  const T = []; for (let i=0;i<1600 && T.length<130;i++){ const x = Math.round((r()-.5)*2*E), z = Math.round(-64 + r()*114), y = high(x, z); if (Math.hypot(x, z+6) > E-3 || Math.hypot(x*.85, z+9) < 15.5 || z > -2 && Math.abs(x) < 9 && z < 16 || Math.abs(x) < 4 && z < 0 && z > -46 || T.some(t => Math.hypot(t[0]-x, t[1]-z) < 3.9)) continue; T.push([x, z]); SET.tree(X, x, y, z, r() > .22 ? 'spruce' : r() > .5 ? 'oak' : 'birch'); }
  for (let x=-E;x<=E;x++) for (let z=-62;z<=50;z++){ const y = high(x, z), n = hn(x, z, 21), c = X.cell(x, y, z); if (!/grass_block|podzol|moss_block/.test(c || '') || X.has(x, y+1, z)) continue; const v = SET.vein(x, z, 14, 4), camp = Math.hypot(x, z+9) < 11; if (n > 1 - v*(camp ? .1 : .42)) X.put(x, y+1, z, n > .9 || c === 'podzol' ? 'fern_plant' : 'grass_plant'); else if (n < .012) X.put(x, y+1, z, 'brown_mushroom_plant'); }
  SET.plants(); SET.farHills(X, {z:-6, R:E, a:'#34502f', b:'#4a6b3c', up:20, woods:.4}); st.clouds = SET.flatClouds(X, {cover:.55, col:o.cloud}); st.look = o;
  X.key.target.position.set(0, 0, -6); X.key.position.set(X.look.keyAt[0], X.look.keyAt[1], X.look.keyAt[2]-6); X.floorOf = high;
  const M = (x, z, w) => [x, high(Math.round(x), Math.round(z)), z, w], walk = []; for (let z=-46;z<=-1;z++) walk.push([Math.sin(z*.13)*2.2*cl((-z-6)/8), high(Math.round(Math.sin(z*.13)*2.2*cl((-z-6)/8)), z), z]); const down = []; for (let z=0;z<=14;z++) down.push([0, -z, z]);
  return {trail:walk, down, mouth:[0,0,-1.4], group:[M(-1.4,-4.6),M(.2,-5.4),M(1.6,-4.4),M(-.2,-6.8)], fire:[0,1,-9], seats:[[-.5,1,-11,0],[2,1,-8.5,-Math.PI/2],[-2,1,-10,Math.PI/2]], tents:[[8,1,-10.5],[-9,1,-10]], posts:[M(0,-12),M(-7,-7),M(7,-6),M(-3,-2),M(4,-14)], ridge:M(-15,-27), hide:[M(-14,-20),M(-12.6,-21),M(-15.4,-21.4),M(-13.6,-22.6)],
    cams:{front:[-2.8,1.9,-17], low:[-1.8,.7,-8.4], mouth:[0,2.1,-6.4], fromStair:[.7,-3.4,5], ridge:M(-16,-26).map((v, i) => i === 1 ? v+2.6 : v), side:[-8.5,2.4,-3.4], over:[20,17,-34], trail:[1.8,1.1,-27]}};
}
function tickOut(t, X){ const st = X.st; burn(t, st); st.clouds.position.x = (t*.5) % 40; if (st.fireL){ st.fireL.intensity = 9*.24*st.fire*st.look.glow*(1 + .12*Math.sin(t*8.3) + .1*Math.sin(t*19)); if (X.pour){ X.pour('cf', 6, n => X.emit('cloud', st.smoke, {n, r:.2, v:[.25,1.3,.1], sp:.15, drag:.1, life:5, size:.45, grow:2.4, add:false, op:.24, col:st.look.smoke})); X.pour('fl', 5, n => X.emit('flame', st.smoke, {n, r:.25, v:[0,1.1,0], sp:.3, life:.7, size:.12})); } } }

const WOOD = {hemi:.6, hemiSky:'#a8c4dc', hemiGnd:'#5c5a3e', shadow:46, far:170, neb:0, shLen:52, bloom:.12, motes:220, moteR:17, moteH:9, moteSize:.035, moteK:1, ap:.45};
const out = (look, o) => ({look:{...WOOD, ...look}, build:X => outside(X, o), tick:tickOut});
SETS.satellite_out = out({top:'#5c86a8', hor:'#b9c4a8', low:'#4c5a44', glow:'#ffe2ac', key:2.7, keyCol:'#ffe0a8', keyAt:[-40,44,-30], rim:.3, rimCol:'#a8c8f0', rimAt:[18,14,20], stars:0, fog:[28,190], shaft:'#a89a6c', ex:.95, moteCol:'#fff0c0'}, {glow:.7, cloud:'#f4ecdc', smoke:'#c8c4b8'});
SETS.satellite_out_dusk = out({top:'#0b1c3c', hor:'#5a6484', low:'#141a28', glow:'#d08a62', hemi:.34, hemiSky:'#6484c4', hemiGnd:'#2c2c40', key:.7, keyCol:'#9ab4ec', keyAt:[36,40,-26], rim:.45, rimCol:'#ff9c6a', rimAt:[-20,6,-10], stars:.8, fog:[18,130], shaft:'#5c74a8', ex:1.08, bloom:.17, moteCol:'#a8c4f0'}, {glow:1.5, cloud:'#4a5274', smoke:'#5c6078'});
SETS.satellite = {
  look:{top:'#7fa4bc', hor:'#1a1c1e', low:'#050506', glow:'#ffe6b8', stars:0, neb:0, hemi:.13, hemiSky:'#90a8c4', hemiGnd:'#4a3c34', key:3.4, keyCol:'#ffe9c4', keyAt:[3,30,-31], rim:.08, rimCol:'#8fb0e8', rimAt:[-6,8,-10], shadow:42, far:110, fog:[16,85], shaft:'#c8b68c', shLen:30, ex:1.12, bloom:.15, motes:260, moteR:9, moteH:7, moteCol:'#ffe6c0', moteK:1.1, moteSize:.03, ap:.5},
  build:rooms,
  // X.st.fire 0..1: the torches; X.st.lit 0..1: the frame
  tick(t, X){ const st = X.st; burn(t, st); frameTick(t, X, st); st.lava.forEach((l, i) => { l.intensity = 9*.25*(1 + .1*Math.sin(t*1.7+i*2) + .05*Math.sin(t*5+i)); }); if (X.pour) X.pour('ember', 3, n => X.emit('flame', V3(Math.random() > .5 ? -4.5 : 5.5, .1, 40.5+Math.random()*4), {n, r:.6, flat:true, v:[0,.9,0], sp:.3, life:1.4, size:.07})); }
};
Object.assign(SET, {frame, frameTick});
}
