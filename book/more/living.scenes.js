// Scenes for the living area: WK.SC.<id> = () => ({scene, labels, cam, update, film, picks, ...}) using the kit in window.WK.
// Chapters: Biomes, Ecology, The living End. Every scene id starts with living_.
{
const W = window.WK;
const {TH, C, rng, hn, M, bx, VB, island, lights, V3, SC, ss, seg, kf, person, burst, showBurst, atmos, chorusPlant, itemModel, lab, pickScene, clock, ntex, BG} = W;
const {isBlk, blk, bgeo, btex, tiledBox} = W;

// ---------- local kit ----------
// The mod's own blocks (and vanilla ones) by id, drawn with their real models and textures. Plain colours are left only
// for glows, tints and lit indicators (coralG, bleach, pod, red, redO).
const CL = {moss:'breath_moss', mossG:'#b47ae6', sprout:'grove_sprout', coral:'domain_coral', coralB:'bleached_domain_coral', fan:'domain_coral_fan', fanB:'bleached_domain_coral_fan',
  coralG:'#dba6ff', bleach:'#d8d4dc', shelf:'shelf_crystal', shelfG:'shelf_crystal', drift:'drift_crystal',
  tendril:'void_tendril', tendrilG:'#3fd0b0', pod:'#3fd0b0', mat:'tendril_mat', pith:'chorus_pith', joint:'pith_joint', strip:'stripped_chorus_pith', planks:'chorus_planks', litter:'chorus_litter', bale:'chorus_bale',
  hive:'chorus_hive', nest:'chorus_nest', sculk:'sculk', worn:'worn_end_stone', stab:'stabilised_chorus_plant', chorus:'chorus_plant', ame:'amethyst_block', obs:'obsidian', red:'#ff3b2f', redO:'#5a1410', grass:'#5f9a45'};
// A material of its own (never shared through the core cache), for anything whose colour or opacity animates.
function own(c, o={}){
  const m = o.glow ? new TH.MeshBasicMaterial({color:c}) : new TH.MeshLambertMaterial({color:c, map:ntex(o.j ?? .16)});
  if (o.op !== undefined && o.op < 1){ m.transparent = true; m.opacity = o.op; m.depthWrite = false; }
  if (o.add) m.blending = TH.AdditiveBlending;
  if (o.side) m.side = TH.DoubleSide;
  m.userData.base = new TH.Color(c); return m;
}
function obx(g,x,y,z,w,h,d,c,o){
  // a block id: its real model (a cube of any size) or its texture tiled (any other box), on a material of its own
  if (isBlk(c) && !(o && (o.glow || o.flat))){ const m = bx(g,x,y,z,w,h,d,c,o && o.op ? {op:o.op} : {}); m.material = m.material.clone(); m.material.userData.base = m.material.color.clone(); return m; }
  const m = new TH.Mesh(BG, own(c,o)); m.position.set(x,y,z); m.scale.set(w,h,d); g.add(m); return m; }
// a box wearing one block's texture tiled (for a recolourable or swappable texture on a non-model box)
function tbox(g, name, x, y, z, w, h, d){ const {geo, mat} = tiledBox(name, w, h, d), m = new TH.Mesh(geo, mat); m.position.set(x,y,z); m.scale.set(w,h,d); g.add(m); return m; }
// Void Tears as the game draws them (EndOverhaulClient): the still-water texture tinted with the biome's water colour,
// on blocks 14/16 deep, lit faintly from within. pts: [[x,y,z], ...]
function tears(g, pts, col='#1f7a80'){
  if (!pts.length) return null;
  const t = btex('v:water_still', true), geo = new TH.BoxGeometry(1,.875,1); geo.translate(0,-.0625,0);
  const im = new TH.InstancedMesh(geo, new TH.MeshLambertMaterial({map:t, color:col, emissive:new TH.Color(col), emissiveMap:t, emissiveIntensity:.55, transparent:true, opacity:.92}), pts.length), Mx = new TH.Matrix4();
  pts.forEach((p,i) => { Mx.makeTranslation(p[0], p[1], p[2]); im.setMatrixAt(i, Mx); }); im.frustumCulled = false; g.add(im); return im;
}
// a breath-storm cloud as the mod draws it (BreathSky): a see-through box lined up with the world, every face the
// soft square of its storm_puff sprite, so the edges are soft and overlaps build up density
let CHIP = null;
function puff(g, x, y, z, w, h, d, col, op){
  if (!CHIP){ CHIP = new TH.BoxGeometry(1,1,1); const uv = CHIP.attributes.uv; for (let i=0;i<uv.count;i++) uv.setX(i, .5 + uv.getX(i)*.5); }
  const m = new TH.Mesh(CHIP, new TH.MeshBasicMaterial({map:btex('m:env/storm_puff'), color:col, transparent:true, opacity:Math.min(1, op*1.5), depthWrite:false}));
  m.position.set(x,y,z); m.scale.set(w,h,d); g.add(m); return m;
}
// one real particle sprite (heart, end_rod, portal, ...), tinted col
function spr(g, kind, size, col='#ffffff'){ const ks = window.BLK.particles[kind] || window.BLK.particles.end_rod; const m = new TH.Sprite(new TH.SpriteMaterial({map:btex(ks[Math.min(ks.length-1, 2)]), color:col, transparent:true, depthWrite:false})); m.scale.setScalar(size); g.add(m); return m; }
const grp = (p, x=0, y=0, z=0) => { const g = new TH.Group(); g.position.set(x,y,z); p.add(g); return g; };
const ring = (g, r, c, op, y=0) => { const m = new TH.Mesh(new TH.RingGeometry(r-.12, r+.12, 72), new TH.MeshBasicMaterial({color:c, transparent:true, opacity:op, side:TH.DoubleSide, depthWrite:false})); m.rotation.x = -Math.PI/2; m.position.y = y; g.add(m); return m; };
// The void-tear sea. 'portal': the moving star-field surface the mod draws (PR 144); 'clear': the Kelp Forest's, where the floor shows through.
function voidSea(g, y, w, d, cx=0, cz=0, kind='portal', seed=19){
  const c = document.createElement('canvas'); c.width = c.height = 64; const x = c.getContext('2d'), r = rng(seed);
  for (let i=0;i<64;i++) for (let j=0;j<64;j++){ const v = r(); x.fillStyle = kind === 'portal' ? (v > .985 ? '#b9a0ff' : v > .97 ? '#3fd0b0' : `hsl(262,48%,${7+v*8}%)`) : `hsl(190,40%,${10+v*6}%)`; x.fillRect(i,j,1,1); }
  const t = new TH.CanvasTexture(c); t.wrapS = t.wrapT = TH.RepeatWrapping; t.repeat.set(w/16, d/16); t.magFilter = TH.NearestFilter;
  const m = new TH.Mesh(new TH.PlaneGeometry(w, d), new TH.MeshBasicMaterial(kind === 'portal' ? {map:t} : {map:t, transparent:true, opacity:.5, depthWrite:false}));
  m.rotation.x = -Math.PI/2; m.position.set(cx, y, cz); g.add(m);
  if (kind === 'clear'){ bx(g, cx, y-14.1, cz, w, .2, d, 'void_slate'); // the floor under clear tears: the deep layer's Void Slate
    const r2 = rng(seed+1), fv = new VB(); for (let i=0;i<w*d/40;i++) fv.add(Math.round(cx+(r2()-.5)*w), y-13.5, Math.round(cz+(r2()-.5)*d), r2() > .7 ? CL.ame : 'void_slate'); fv.build(g); }
  return t;
}
// The mod's own GeckoLib creature, posed by animation name and time (so films can seek). Empty until its model loads.
function mobSample(k, t){
  if (k.length === 1 || t <= k[0][0]) return k[0][1];
  const z = k[k.length-1]; if (t >= z[0]) return z[1];
  let i = 0; while (k[i+1][0] < t) i++;
  const a = k[i], b = k[i+1], p0 = (k[i-1] || a)[1], p3 = (k[i+2] || b)[1], u = (t - a[0])/(b[0] - a[0]), u2 = u*u, u3 = u2*u;
  if (a[2] === 2) return a[1];
  if (a[2] === 1 || b[2] === 1) return a[1].map((x,j) => x + (b[1][j] - x)*u);
  return a[1].map((x,j) => .5*(2*x + (-p0[j] + b[1][j])*u + (2*p0[j] - 5*x + 4*b[1][j] - p3[j])*u2 + (-p0[j] + 3*x - 3*b[1][j] + p3[j])*u3));
}
const rad = TH.MathUtils.degToRad;
function mob(id, s=1){
  const g = new TH.Group(), holder = new TH.Group(), root = new TH.Group(); holder.rotation.y = Math.PI; root.scale.setScalar(s/16); holder.add(root); g.add(holder);
  let Mb = null;
  const set = (name, t) => {
    g.userData.last = [name, t]; if (!Mb) return;
    for (const n in Mb.bones){ const b = Mb.bones[n], r = Mb.rest[n]; b.position.copy(r.p); b.rotation.copy(r.r); b.scale.set(1,1,1); }
    const a = Mb.D.anims.find(x => x.n === name); if (!a) return;
    const tm = a.loop === 'loop' ? ((t % a.len) + a.len) % a.len : Math.max(0, Math.min(t, a.len));
    for (const b of a.bones){
      const q = Mb.bones[b.n]; if (!q) continue;
      if (b.ch.rotation){ const v = mobSample(b.ch.rotation, tm); q.rotation.x += rad(v[0]); q.rotation.y += rad(v[1]); q.rotation.z += rad(v[2]); }
      if (b.ch.position){ const v = mobSample(b.ch.position, tm); q.position.x += v[0]; q.position.y += v[1]; q.position.z += v[2]; }
      if (b.ch.scale){ const v = mobSample(b.ch.scale, tm); q.scale.set(Math.max(v[0],1e-4), Math.max(v[1],1e-4), Math.max(v[2],1e-4)); }
    }
  };
  g.userData.set = set;
  W.mobLoad(id.split('@')[0], D => { if (!D) return; Mb = W.mobBuild(D, id, root); Mb.D = D; if (g.userData.last) set(...g.userData.last); });
  return g;
}
// Face a group along its direction of travel (models face +z).
const face = (m, from, to) => { const d = to.clone().sub(from); if (d.lengthSq() > 1e-6) m.rotation.y = Math.atan2(d.x, d.z); };
// A crafting grid drawn as a board: 9 cells of item icons, an arrow, the result. set(k) fills it in, 0 to 1.
function craft(g, x, y, z, cells, out){
  const G = grp(g, x, y, z), items = [];
  obx(G, .3, 0, -.08, 5.2, 3, .1, '#2a1d3b');
  cells.forEach((n,i) => { const sx = (i%3 - 1)*.86 - 1.1, sy = (1 - (i/3|0))*.86; obx(G, sx, sy, -.02, .78, .78, .04, '#8b8698'); if (n){ const m = itemModel(n, .04); m.position.set(sx, sy, .04); G.add(m); items.push(m); } });
  obx(G, .62, 0, 0, .55, .14, .04, '#f4efff'); obx(G, .95, 0, 0, .14, .4, .04, '#f4efff');
  obx(G, 1.75, 0, -.02, .95, .95, .04, '#8b8698'); const res = itemModel(out, .05); res.position.set(1.75, 0, .05); G.add(res);
  G.userData.set = k => { items.forEach((m,i) => m.visible = k > (i+.5)/(items.length+2)); res.visible = k > .97; };
  G.userData.set(0); return G;
}
// A Breathbloom: shut, the mod's own block model; open, its petals (the bloom's own texture) round a glowing core. set(f): 0 shut, 1 open.
// (Drawn here rather than with the core bloomObj, whose core grows to a block and a half when open.)
function bloomObj(g, x, y, z){
  const b = grp(g, x, y, z);
  const stem = bx(b,0,.2,0,.08,.4,.08,'breathbloom'); const bud = blk(b,'breathbloom',0,.5,0);
  const pet = [0,1,2,3].map(i => { const p = new TH.Group(); p.position.y = .48; p.rotation.y = i*Math.PI/2 + Math.PI/4; b.add(p); bx(p,0,0,.26,.2,.05,.52,'breathbloom'); return p; });
  const core = bx(b,0,.52,0,.16,.16,.16,'#c050f0',{glow:1});
  b.userData.set = f => { pet.forEach(p => { p.rotation.x = -1.3*(1-f); p.visible = f > .02; }); bud.visible = f < .5; stem.visible = f >= .5; core.visible = f > .3; core.scale.setScalar(.12 + f*.12); };
  b.userData.set(0); return b;
}
const lushness = (f, edge=.35) => f < 0 || f > 1 ? 0 : 1 - (1 - edge)*f;
// A grove floor patch of Breath Moss (flat glowing carpet) and Grove Sprouts (small forked shoots).
function moss(g, x, y, z, k=1){ return bx(g, x, y+.52, z, 1, .06*k, 1, CL.moss); }
function sprout(g, x, y, z){ const s = grp(g, x, y+.5, z); blk(s, CL.sprout, 0, .5, 0); return s; }
function fan(g, x, y, z, c, glow=true){ const t = grp(g, x, y+.5, z); blk(t, glow ? CL.fan : CL.fanB, 0, .5, 0, {ry:(x*7+z*3)%3}); return t; }
// A Void Tendril strand: a column of the mod's Void Tendril blocks hanging from y.
function tendril(g, x, y, z, len){ const v = new VB(); for (let q=0;q<len;q++) v.add(x, y-.5-q, z, CL.tendril); v.build(g); }
// a First well as FirstWellPiece builds it: Void Well blocks round the Heart's place, in a rim of End Stone Bricks
function well(vb, x, y, z, live=true){ for (let dx=-2;dx<=2;dx++) for (let dz=-2;dz<=2;dz++){ const d = Math.hypot(dx,dz); if (d < 2.6 && d > 1.6) vb.add(x+dx, y, z+dz, hn(dx,dz,x) < .3 ? 'cracked_end_stone_bricks' : 'end_stone_bricks'); else if (d <= 1.6) vb.add(x+dx, y, z+dz, live ? 'void_well' : C.obs); } }

// ---------- Biomes: the flyover film ----------

// ---------- Biomes: lushness, a slider from the Eyrie to the edge ----------

// ---------- Biomes: five dioramas, each with its life moving ----------

// ---------- Ecology: three biospheres over one domain's life (film) ----------

// ---------- Ecology: the census, by the domain's age (slider) ----------

// ---------- Ecology: the ethereal rule (film) ----------

// ---------- Ecology: the food web, animated (picker) ----------

// ---------- Ecology: Destabilised fates (picker, each loops) ----------

// ---------- Ecology: vanilla synergies (picker, each loops) ----------

// ---------- The living End: films of every new block ----------
// A floating item that pops out of something and settles: returns set(k) where k 0..1 runs the arc.
function popItem(g, name, from, to, sc=.05){ const m = itemModel(name, sc); g.add(m); m.visible = false;
  return (k, T=0) => { m.visible = k > 0; if (k <= 0) return; const u = Math.min(1, k); m.position.lerpVectors(from, to, u); m.position.y += Math.sin(u*Math.PI)*1.2 + (u >= 1 ? Math.sin(T*2)*.1 : 0); m.rotation.y = T*1.5; }; }
// A board that faces the camera (crafting grids, furnaces): call keep(v) in update.
const faceCam = (G, v) => { if (v && v.cam) G.lookAt(v.cam.position); };

// A Pith candelabra as ChorusTreeFeature.great draws it, built from single blocks so a film can raise it a step at a time.
// h: ground to the top of the centre leader; legs: side leader directions [dx,dz,height]. Returns {all, parts} (parts by name).
function candelabra(g, x, y, z, o={}){
  const H = o.h || 19, CORE = 5, TR = CORE + 2, G = grp(g, x, y, z), P = {trunk:[], flare:[], geode:[], buds:[], cluster:[], leader:[], legs:[], joints:[], chorus:[], vines:[], roots:[], perch:[], front:[]};
  const add = (k, dx, dy, dz, c, op) => { const m = obx(G, dx, dy, dz, 1, 1, 1, c, op); m.userData.y = dy; P[k].push(m); if (k !== 'buds' && dz >= 1 && dy >= 1 && dy <= CORE + 1 && Math.abs(dx) <= 1) P.front.push(m); return m; };
  const budAt = o.buds || [[0,1],[1,0]];
  for (let dy=0; dy<TR; dy++) for (let dx=-1;dx<=1;dx++) for (let dz=-1;dz<=1;dz++){
    const mid = dx === 0 && dz === 0, wall = !mid && (dx === 0 || dz === 0), inGeode = dy >= 1 && dy <= CORE;
    if (inGeode && mid){ if (dy === 1 || dy === CORE) add('geode', 0, dy, 0, CL.ame); else if (dy === 2){ const c = blk(G, 'amethyst_cluster', 0, dy-.2, 0); c.userData.y = dy; P.cluster.push(c); } continue; }
    if (inGeode && wall && dy > 1 && dy < CORE && budAt.some(([a,b]) => a === dx && b === dz) && dy === 3){ add('buds', dx, dy, dz, 'budding_amethyst'); continue; }
    add('trunk', dx, dy, dz, CL.pith);
  }
  for (const [dx,dz] of [[2,-1],[2,0],[2,1],[-2,-1],[-2,0],[-2,1],[-1,2],[0,2],[1,2],[-1,-2],[0,-2],[1,-2]]) add('flare', dx, 0, dz, CL.pith);
  for (let dy=TR; dy<H; dy++) add('leader', 0, dy, 0, CL.pith);
  const tip = (k, dx, dy, dz, s) => { add('joints', dx, dy, dz, CL.joint); const c = chorusPlant(G, dx, dy + .5, dz, s); c.userData.y = dy + 1; P.chorus.push(c); };
  tip('joints', 0, H, 0, .62);
  (o.legs || [[1,0,H-5],[-1,0,H-7],[0,-1,H-9]]).forEach(([ax,az,top]) => {
    for (let k=2;k<=3;k++){ add('legs', ax*k, TR-1, az*k, CL.pith); if (k === 3 || ax) { const v = blk(G, 'driftvine', ax*k, TR-2, az*k); v.userData.y = TR-1; P.vines.push(v); } }
    for (let dy=TR; dy<top; dy++) add('legs', ax*3, dy, az*3, CL.pith);
    tip('joints', ax*3, top, az*3, .5);
  });
  add('perch', 0, H-2, 1, CL.pith);
  for (const [dx,dz] of [[3,1],[-3,-1],[1,-3],[-1,3]]) add('roots', dx, 0, dz, CL.pith);
  return {G, P, H, TR};
}

SC.living_litter = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:18, y0:-4, h:20, n:120, seed:211, biome:'chorus_grove'});
  const vb = new VB(); island(vb,0,0,0,9,C.es,212); vb.build(s); voidSea(s,-14,100,100,0,0,'portal',213);
  const plants = [[-4,0,-2],[-1,0,-4],[-6,0,1]].map(([x,y,z]) => chorusPlant(s,x,.5,z,.8));
  const cr = mob('chorus-crawler'); s.add(cr);
  const pl = person(); s.add(pl);
  const drops = Array.from({length:9}, (_,i) => popItem(s,'chorus-litter', V3(-4 + (i%3)-1, 2.5, -2 + ((i/3)|0)-1), V3(-2 + (i%3)*.6, .7, -1 + ((i/3)|0)*.6), .035));
  const carpet = Array.from({length:6}, (_,i) => blk(s, CL.litter, -5 + i, 1, 2 + (i%2)));
  const b1 = craft(s, 3, 4, 0, Array(9).fill('chorus-litter'), 'chorus-bale');
  const bale = obx(s, 3, 1, 3, 1, 1, 1, CL.bale);
  const b2 = craft(s, 3, 4, 0, ['chorus-bale',null,null,null,null,null,null,null,null], 'chorus-planks');
  const fur = grp(s, 6.5, .5, -2); blk(fur,'furnace',0,.5,0); const fire = obx(fur,0,.35,.51,.5,.3,.02,'#ff9a3a',{glow:1}); const coal = popItem(s,'chorus-litter', V3(4,1.4,-1), V3(6.5,1.2,-1.4), .035);
  const comp = grp(s, 6.5, .5, 2.5); blk(comp,'composter',0,.5,0); const fill = obx(comp,0,.2,0,.8,.1,.8,'#5a7a3a');
  const hud = {t:'', hud:true};
  const L = [hud, {t:'', p:V3()}, {t:'', p:V3()}, {t:'', p:V3()}];
  return {scene:s, labels:L, cam:{fov:48},
    film:{dur:40, steps:[
      [0,'Chorus Litter is dropped chorus husk. World gen lays it beside chorus everywhere, thickest in the Groves (35% of the bare End Stone beside a plant, 10% elsewhere).'],
      [4,'Break a chorus plant block: 20% of the time it drops a Litter, 40% inside a living domain. A chorus farm is also a litter farm.'],
      [11,'Chorus Crawlers drop it too: 15% of their feeds leave one under the plant. Each chorus type has its own litter, and all three press the same way.'],
      [16,'Nine Litter press into a Chorus Bale.'],
      [22,'A Bale makes four Chorus Planks: the End’s renewable wood. A Bale between two Wyrm Scales or Leather makes a Chorus Saddle.'],
      [28,'Litter and Bales are fuel: one Litter burns 100 ticks, like a stick, and an End Furnace burns any chorus fuel twice as long. Three Litter also make three paper.'],
      [34,'And it composts, like grass.']],
      cam(t){ return {p:kf([[0,8,9,16],[11,2,7,14],[16,4,6,14],[28,8,6,10],[40,6,7,14]],t), t:kf([[0,-3,1.5,0],[11,-3,1,0],[16,3,3,0],[28,6,1.5,0],[40,4,2,0]],t)}; }},
    update(T, dt, LL, v){
      const t = this.ft;
      pl.position.copy(kf([[0,-1,.5,3],[4,-2.5,.5,0],[11,-2.5,.5,0],[13,1,.5,2],[40,1,.5,2]],t)); pl.rotation.y = t < 11 ? Math.PI : Math.PI/2; pl.userData.walk(T, (t>3&&t<4.5)||(t>11&&t<13));
      const br = seg(t,5,10); plants[0].scale.setScalar(.8*(1 - br) + .001); plants[0].visible = br < 1;
      let n = 0; drops.forEach((d,i) => { const k = i < 4 ? seg(t, 5 + i*1.2, 6 + i*1.2) : seg(t, 11.5 + (i-4)*.8, 12.3 + (i-4)*.8); d(t < 16 ? k : 0, T); if (k >= 1) n++; });
      const c = (T*.3) % 1; cr.position.set(-1 + Math.sin(T*.3)*.3, 1.6 + Math.sin(c*6.28)*.2, -4.4); cr.userData.set('chew', T); cr.visible = t > 10.5 && t < 16;
      b1.visible = t > 16 && t < 22; b1.userData.set(seg(t,16.5,20)); faceCam(b1, v);
      b2.visible = t > 22 && t < 28; b2.userData.set(seg(t,22.5,25)); faceCam(b2, v);
      bale.visible = t > 20 && t < 22.5;
      fire.visible = t > 28; fire.scale.y = .3 + Math.abs(Math.sin(T*8))*.2; coal(t < 32.2 ? seg(t,30,32) : 0, T);
      fill.position.y = .2 + seg(t,34,38)*.5;
      hud.t = t < 16 ? `Chorus Litter: ${n}` : t < 22 ? '9 Litter → 1 Chorus Bale' : t < 28 ? '1 Bale → 4 Chorus Planks' : t < 34 ? 'Fuel: Litter burns 100 ticks' : 'Litter composts';
      lab(LL,1,'Furnace',6.5,2.2,-2); LL[1].hide = t < 28; lab(LL,2,'Composter',6.5,2,2.5); LL[2].hide = t < 34; lab(LL,3,'Chorus Crawler feeding',-1,3,-4.4); LL[3].hide = !(t > 10.5 && t < 16);
    }};
};

SC.living_hive = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:20, y0:-4, h:20, n:120, seed:221, biome:'chorus_grove'});
  const vb = new VB(); island(vb,0,0,0,11,C.es,222); vb.build(s); voidSea(s,-14,120,120,0,0,'portal',223);
  // two stems: a wild nest hanging beside one, and the player's hive
  chorusPlant(s,-7,.5,-3,1); const nest = grp(s,-6.2,3.3,-3); obx(nest,0,0,0,.9,.9,.9,CL.nest); const nEyes = [0,1,2].map(k => obx(nest,-.25+k*.25,.05,.46,.1,.1,.02,'#ffe27a',{glow:1})); obx(nest,-.4,.6,0,.1,.5,.1,CL.chorus);
  chorusPlant(s,1,.5,-1,1); const hive = grp(s,1.85,3,-1); const hb = obx(hive,0,0,0,.9,.9,.9,CL.hive); const hEyes = [0,1,2].map(k => obx(hive,.46,.05,-.25+k*.25,.02,.1,.1,'#ffe27a',{glow:1}));
  const pips = [0,1,2,3,4].map(k => obx(hive,.46,-.35+k*.0,-.36+k*.18,.02,.12,.12,'#3a2a4a')); obx(hive,-.42,.55,0,.1,.3,.1,CL.chorus);
  const camp = grp(s,1.85,.5,-1); blk(camp,'campfire',0,.5,0); const flame = obx(camp,0,.45,0,.4,.5,.4,'#ff9a3a',{glow:1});
  // the chorus the colony tends; the lowest block of the near one settles into Stabilised Chorus
  const field = [[5,0,3],[-2,0,5],[6,0,-4]].map(([x,y,z]) => chorusPlant(s,x,.5,z,.7)); const stabB = [1,2,3].map(k => tbox(s,C.chorus,5,.5 + k*.7,3,.72,.72,.721));
  const cr = [0,1,2].map(() => { const m = mob('chorus-crawler'); s.add(m); return m; }); const ny = mob('chorus-crawler', .6); s.add(ny);
  const cloud = Array.from({length:8}, (_,i) => puff(s,0,0,0,2+i%3,.6,2+(i*7)%3,'#d78fcf',.2));
  const fruit = [0,1,2].map(i => popItem(s, i === 2 ? 'stabilised-chorus' : 'chorus', V3(1.85,3,-1), V3(3 + i*.6,.7,0), .04));
  const board = craft(s, -4, 4.5, 4, ['chorus-planks','chorus-planks','chorus-planks','popped-chorus','popped-chorus','popped-chorus','chorus-planks','chorus-planks','chorus-planks'], 'chorus-hive');
  const pl = person(); s.add(pl); const shears = bx(pl,.45,1.15,.4,.3,.08,.3,'#c9d6e8');
  const hud = {t:'', hud:true};
  const L = [hud, {t:'Wild Chorus Nest', p:V3(-6.2,4.6,-3)}, {t:'Chorus Hive', p:V3(1.85,4.3,-1)}, {t:'', p:V3()}, {t:'', p:V3()}];
  const HOME = V3(1.85,3,-1), NEST = V3(-6.2,3.3,-3), TG = [V3(5.4,2.6,3), V3(4.6,1.6,3), V3(5.4,3.4,3)];
  // where crawler i is at film time t: moving in from the nest (a phase hop: the gap is over 3 blocks), then walking and climbing to the one plant the hive tends
  const path = (tg) => [HOME, V3(1.6,.6,-.6), V3(4.6,.6,2.6), V3(tg.x - .3, .6, tg.z), tg];
  const along = (pts, u) => { const n = pts.length - 1, k = Math.min(n - 1, Math.floor(u*n)), f = u*n - k; return {p:pts[k].clone().lerp(pts[k+1], f), leg:k}; };
  const at = (i, t, T) => {
    if (t < 9.5 + i) return {p:NEST.clone(), a:'idle', vis:false};
    if (t < 11 + i){ const u = seg(t, 9.5+i, 11+i); const p = NEST.clone().lerp(HOME, u); p.y += Math.sin(u*Math.PI)*2; return {p, a:'hop', at:u*.4, vis:true}; }
    if (t < 13) return {p:HOME.clone(), a:'idle', vis:false};
    const cyc = ((t - 13 + i*2) % 6)/6, pts = path(TG[i]);
    if (cyc < .25){ const q = along(pts, cyc/.25); return {p:q.p, a:q.leg === 1 || q.leg === 2 ? 'walk' : 'climb', at:T*1.5, vis:true, to:pts[Math.min(4, q.leg+1)]}; }
    if (cyc < .7) return {p:TG[i].clone().add(V3(-.35,0,0)), a:'chew', at:T, vis:true};
    if (cyc < .95){ const q = along(pts.slice().reverse(), (cyc-.7)/.25); return {p:q.p, a:q.leg === 1 || q.leg === 2 ? 'walk' : 'climb', at:T*1.5, vis:true}; }
    return {p:HOME.clone(), a:'enter_hive', at:(cyc-.95)*16, vis:true}; };
  return {scene:s, labels:L, cam:{fov:48},
    film:{dur:56, steps:[
      [0,'A wild Chorus Nest hangs beside a chorus stem, 2 to 5 blocks up, with 2 or 3 Chorus Crawlers: one pair of eyes for each Crawler at home.'],
      [4,'Craft a Chorus Hive: six Chorus Planks round three Popped Chorus Fruit. Set against the side of a stem, it hangs off it.'],
      [9,'A hive with room draws in nest-dwellers and homeless Crawlers within 16 blocks, up to three.'],
      [13,'A hive tends one plant, the nearest within 8 blocks. Its Crawlers walk and climb out to it (they phase only over a gap of more than 3 blocks), cling and chew for 6 seconds a feed, and come home full after 4 feeds. 15% of feeds drop a Litter.'],
      [20,'Outside a domain, every 4 feeds one of them weaves the plant’s lowest plain block into Stabilised Chorus, a slow 20 seconds. Wild nest Crawlers only speed chorus up; they never stabilise it.'],
      [26,'A breath cloud drifting over speeds the hive up: each feed counts double for a minute.'],
      [32,'Each load fills the hive a level. At level 5 it is full and its look changes.'],
      [37,'A lit campfire beneath keeps them calm. Shears take 2 to 4 fruit: Stabilised Chorus Fruit when they fed on Stabilised Chorus.'],
      [44,'Without a campfire, shearing with Crawlers home scatters them for a day.'],
      [48,'Feed two Crawlers a Chorus Flower each and a nymph appears. It stays by the hive for a day before it works.']],
      cam(t){ return {p:kf([[0,-10,8,10],[4,-4,8,16],[9,-6,9,14],[13,8,10,16],[20,10,7,12],[26,4,12,18],[32,6,6,6],[37,6,5,6],[48,-2,6,10],[56,4,10,16]],t), t:kf([[0,-6,3,-3],[4,-4,4,4],[9,-2,3,-2],[13,2,2,0],[20,5,2,3],[26,2,4,0],[32,1.8,3,-1],[37,2,2,-1],[48,2,2,0],[56,1,2,0]],t)}; }},
    update(T, dt, LL, v){
      const t = this.ft;
      hive.visible = t > 7.5; board.visible = t > 4 && t < 8.5; board.userData.set(seg(t,4.5,7.5)); faceCam(board, v);
      const homeN = t < 9.5 ? 3 : t < 12 ? 3 - Math.floor(seg(t,9.5,12.01)*3) : 0; nEyes.forEach((e,i) => e.visible = i < homeN);
      const inHive = t < 9.5 ? 0 : t < 13 ? Math.min(3, Math.floor((t-9.5)/1 + .01)) : 1; hEyes.forEach((e,i) => e.visible = i < inHive || (t > 37 && t < 44));
      cr.forEach((m,i) => { const q = at(i, t, T); m.visible = q.vis && !(t > 44 && t < 47 && i > 0); const pv = m.userData.pv || q.p.clone(); if (q.a === 'walk') face(m, pv, q.p); else if (q.a === 'chew' || q.a === 'climb') m.rotation.y = Math.PI/2; m.userData.pv = q.p.clone(); m.position.copy(q.p); m.userData.set(q.a, q.at); if (t > 44 && t < 47){ m.position.add(V3((i-1)*seg(t,44,46)*8, seg(t,44,46)*3, 0)); } });
      const lvl = t < 13 ? 0 : Math.min(5, Math.floor((t - 13)/4.4) + (t > 26 ? 1 : 0)); pips.forEach((p,i) => p.material.color.set(i < lvl ? '#ffd27a' : '#3a2a4a'));
      hb.material.color.set(lvl >= 5 ? '#e2cdf2' : '#ffffff');
      stabB.forEach((b,i) => b.material = tiledBox(t > 20 + i*2.2 ? CL.stab : C.chorus, .72, .72, .721).mat);
      cloud.forEach((c,i) => { const k = seg(t,25,31); c.visible = t > 25 && t < 32; c.position.set(-8 + k*14 + (i%3)*1.5, 5.5 + (i%2)*.5, -2 + ((i*5)%4)); });
      camp.visible = t > 36; flame.visible = t > 36.5 && t < 44; flame.scale.y = .5 + Math.abs(Math.sin(T*9))*.4;
      fruit.forEach((f,i) => f(t > 40 && t < 44 ? seg(t, 40 + i*.4, 41.2 + i*.4) : 0, T));
      pl.visible = t > 35; pl.position.set(3.4,.5,.6); pl.rotation.y = -2.2; shears.visible = t > 39; pl.userData.walk(T, false);
      ny.visible = t > 49; ny.position.set(2.8 + Math.sin(T)*.4, .6, -1.8); ny.userData.set('walk', T);
      hud.t = t < 9.5 ? 'Nest: 3 home' : `Hive: ${t < 13 ? inHive : '3'} Crawlers · level ${lvl} of 5${t > 25 && t < 32 ? ' · breath boost ×2' : ''}`;
      lab(LL,3, t < 26 ? 'Settled from the bottom up: Stabilised Chorus' : t > 44 && t < 48 ? 'No campfire: they scatter for a day' : '', t < 26 ? V3(5,4.6,3) : V3(2,6,-1)); LL[3].hide = !((t > 20 && t < 26) || (t > 44 && t < 48));
      lab(LL,4,'Nymph',2.8,1.8,-1.8); LL[4].hide = t < 49;
    }};
};



SC.living_pods = () => {
  const s = new TH.Scene(); lights(s,.72,.8); atmos(s,{R:24, y0:-16, h:28, n:140, seed:251, col:'#6ff0d8', biome:'void_kelp_forest'});
  const vb = new VB(); island(vb,0,8,0,7,(x,z,n) => n > .45 ? CL.mat : C.es,252); island(vb,9,-14.5,6,3,C.es,253);
  const tp = []; for (let dx=-2;dx<=2;dx++) for (let dz=-2;dz<=2;dz++) if (Math.hypot(dx,dz) < 2.4) tp.push([-9+dx,-15.4,-5+dz]);
  island(vb,-9,-15,-5,4,(x,z,n,d) => d < 2.5 ? null : C.es,254); vb.build(s); tears(s, tp, '#0e2a3a');
  voidSea(s,-16,120,120,0,0,'clear',255);
  const r = rng(256); for (let k=0;k<16;k++){ const dx = Math.round((r()-.5)*9), dz = Math.round((r()-.5)*9); if (Math.hypot(dx,dz) > 5.5 || (dx === 2 && dz === 0)) continue; tendril(s, dx, 5, dz, 8 + (r()*10|0)); }
  tendril(s, 2, 5, 0, 19);
  const pods = [0,1,2].map(k => obx(s, 2.3, 5 - 5 - k*4, 0, .38, .38, .38, CL.pod, {glow:1}));
  const pl = person(); s.add(pl); const hp = obx(pl,.45,1.15,.35,.25,.25,.25,CL.pod,{glow:1});
  const dr = [0,1].map(() => { const m = mob('void-drifter', 1.4); s.add(m); return m; }); const baby = mob('void-drifter', .6); s.add(baby);
  const fr = [0,1].map(() => { const m = mob('tear-frog', 1.1); s.add(m); return m; });
  const hearts = Array.from({length:10}, () => spr(s,'heart',.4));
  const hang = grp(s, 9, -13.5, 6); blk(hang,CL.tendril,0,-.5,0); obx(hang,.15,-1,0,.35,.35,.35,CL.pod,{glow:1});
  const fallP = person('#c0503d'); s.add(fallP);
  const hud = {t:'', hud:true}; const L = [hud, {t:'', p:V3()}, {t:'', p:V3()}, {t:'Tendril Mat', p:V3(-3,9.6,-3)}];
  const ring10 = ring(s, 6, '#3fd0b0', .35, -15.6);
  return {scene:s, labels:L, cam:{fov:50},
    film:{dur:46, steps:[
      [0,'Void Tendrils hang from every island of the Void Kelp Forest, and they climb like vines.'],
      [3,'6% of tendril blocks carry Tendril Pods. Pick them by hand, like glow berries.'],
      [10,'Eat one: 2 hunger. Thin food on purpose, but enough that you won’t starve far out.'],
      [13,'Hold pods and any Void Drifter within 10 blocks turns and follows you.'],
      [19,'Feed two Drifters a pod each and they breed.'],
      [25,'Tear Frogs breed on pods too (and on Chorus Fruit). A bred frog is kept; wild ones fade when no one is near.'],
      [31,'Placed under a block, a pod hangs as a podded tendril that glows faintly (light 4): a lamp you grow.'],
      [36,'Tendril Mat on the island tops cuts fall damage by 80%, like a hay bale: the way down to the tears.']],
      cam(t){ return {p:kf([[0,14,4,18],[10,10,-6,14],[13,16,-10,18],[25,-4,-10,14],[31,14,-10,14],[36,10,8,18],[46,14,6,22]],t), t:kf([[0,2,-2,0],[10,2,-10,0],[13,6,-14,4],[25,-9,-14,-5],[31,9,-14,6],[36,-1,4,-2],[46,0,0,0]],t)}; }},
    update(T, dt, LL){
      const t = this.ft;
      const py = kf([[0,0,8.5,0],[1,1.6,8.5,0],[2.5,2.6,4,0],[9,2.6,-12,0],[10,2.6,-14,0],[12,7,-14,4],[19,7,-14,4],[20,7,-14,3],[25,-5,-14,-3],[30,-5,-14,-3],[32,8,-14,4]],t);
      pl.position.copy(py); const climbing = t > 2.5 && t < 10; pl.rotation.y = climbing ? -Math.PI/2 : t < 25 ? -2.4 : 2; pl.userData.walk(T, climbing || (t>10&&t<12) || (t>20&&t<25) || (t>30&&t<32));
      pods.forEach((p,k) => p.visible = t < 4 + k*2.6); const got = pods.filter(p => !p.visible).length; hp.visible = t > 12.5 && t < 30;
      dr.forEach((m,i) => { const follow = t > 13 && t < 25, base = V3(14 + i*3, -15.8, 12 - i*4), tgt = V3(py.x + 2.5 + i*2.2, -15.8, py.z + 1 - i*2.4);
        const k = seg(t,13,17); const p = follow ? base.clone().lerp(tgt, k) : t >= 25 ? tgt.clone() : base.clone().add(V3(Math.sin(T*.3+i)*2,0,0)); m.position.copy(p); m.rotation.y = follow ? Math.atan2(tgt.x-base.x, tgt.z-base.z) : T*.2; m.userData.set(t > 19 && t < 24 ? 'love' : 'drift', T+i); });
      baby.visible = t > 23; baby.position.set(py.x + 3.6, -15.8, py.z - .4); if (t > 25) baby.position.set(10.6, -15.8, 5.2); baby.userData.set('drift', T);
      fr.forEach((m,i) => { m.position.set(-9 + (i ? 2.6 : -2.6), -14.5, -5 + i); m.lookAt(-9, -14.5, -5); m.userData.set(t > 26 && t < 30 ? 'croak' : 'idle', t > 26 ? (t-26) % 1.6 : T); });
      hearts.forEach((h,i) => { const set = i < 5 ? (t > 19 && t < 24) : (t > 26 && t < 30); h.visible = set; const c = i < 5 ? V3(py.x + 3.6, -14, py.z - .4) : V3(-9, -12.8, -5); const u = ((T*.6 + i*.2) % 1); h.position.set(c.x + Math.sin(i*2)*1.2, c.y + u*2, c.z + Math.cos(i*3)*1.2); });
      hang.visible = t > 31; ring10.position.set(py.x, -15.6, py.z); ring10.visible = t > 13 && t < 19;
      const fu = seg(t,37,40); fallP.visible = t > 36; fallP.position.set(-3, 8.5 + 10*(1 - fu*fu) + (t < 37 ? 10 : 0) - (t < 37 ? 10 : 0), -3); fallP.rotation.y = 1;
      hud.t = t < 10 ? `Climbing · pods picked: ${got}` : t < 13 ? 'Ate a pod: +2 hunger' : t < 25 ? 'Holding pods: Drifters within 10 follow' : t < 31 ? 'Frogs fed pods' : t < 36 ? 'A pod hung under a block' : (fu >= 1 ? 'A 10-block fall onto Tendril Mat: 7 damage becomes about 1.5' : 'Jumping down to the mat');
      LL[1].hide = !(t > 19 && t < 25); LL[1].t = 'Drifters breed'; LL[1].p.set(py.x + 3.6, -12, py.z);
      LL[2].hide = !(t > 31 && t < 36); LL[2].t = 'Podded tendril: light 4'; LL[2].p.set(9, -12.4, 6);
    }};
};
}
