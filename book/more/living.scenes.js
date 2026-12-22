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
// turn a block mesh into another block of the same shape (coral into bleached coral, chorus into stabilised chorus)
function setBlk(m, name){ if (m.userData.blk === name) return; m.userData.blk = name; const b = bgeo(name); m.geometry = b.geo; m.material = b.mat; }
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
// a Wyrm Egg (the mod's block) sitting on the surface whose old egg box was centred at y
const wyrmEgg = (g, x, y, z) => blk(g, 'wyrm_egg', x, y + .2, z);
const grp = (p, x=0, y=0, z=0) => { const g = new TH.Group(); g.position.set(x,y,z); p.add(g); return g; };
const fadeIn = (m, k) => { m.visible = k > .001; m.scale.setScalar(Math.max(.001, ss(k))); };
const tint = (m, c, k) => m.material.color.copy(m.material.userData.base).lerp(new TH.Color(c), k);
const sphere = (g, r, c, op, x=0, y=0, z=0) => { const m = new TH.Mesh(new TH.SphereGeometry(r, 28, 18), new TH.MeshBasicMaterial({color:c, transparent:true, opacity:op, depthWrite:false, side:TH.DoubleSide})); m.position.set(x,y,z); g.add(m); return m; };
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
// Stars of light that drift up from something (breath, XP, a sparkle): returns tick(T, on).
function motes(g, n, c, at, spread=1, rise=1.6, size=.16){
  // the game's own particle sprites (end_rod for pale light, portal for violet, dragon_breath for pink)
  const ms = Array.from({length:n}, (_,i) => spr(g, W.burstKind(c), size, c));
  ms.forEach(m => m.material.blending = TH.AdditiveBlending);
  return (T, on=true, p=at) => ms.forEach((m,i) => { const u = ((T*.5 + i/n) % 1); m.visible = on; m.position.set(p.x + Math.sin(i*2.4 + T*.7)*spread*(.4+u*.6), p.y + u*rise, p.z + Math.cos(i*1.7 + T*.6)*spread*(.4+u*.6)); m.scale.setScalar((size*(1-u)+.02)*3); });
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
// The bloom power maths, as DomainLife.bloomPower and withTide in the mod.
const bloomPower = f => f < 0 || f > 1 ? 0 : Math.max(1, Math.min(15, 1 + Math.floor(14*(1 - f) + 1e-9)));
const withTide = (p, tide, bonus=2) => p <= 0 ? 0 : Math.min(15, p + Math.round(bonus*Math.max(0, Math.min(1, tide))));
const lushness = (f, edge=.35) => f < 0 || f > 1 ? 0 : 1 - (1 - edge)*f;
// A grove floor patch of Breath Moss (flat glowing carpet) and Grove Sprouts (small forked shoots).
function moss(g, x, y, z, k=1){ return bx(g, x, y+.52, z, 1, .06*k, 1, CL.moss); }
function sprout(g, x, y, z){ const s = grp(g, x, y+.5, z); blk(s, CL.sprout, 0, .5, 0); return s; }
// Domain Coral (or, with glow false, Bleached Domain Coral) and its fans: the mod's blocks
function coralTuft(g, x, y, z, c=CL.coral, glow=true){ const t = grp(g, x, y+.5, z); blk(t, glow ? CL.coral : CL.coralB, 0, .5, 0); return t; }
function fan(g, x, y, z, c, glow=true){ const t = grp(g, x, y+.5, z); blk(t, glow ? CL.fan : CL.fanB, 0, .5, 0, {ry:(x*7+z*3)%3}); return t; }
// A Void Tendril strand: a column of the mod's Void Tendril blocks hanging from y.
function tendril(g, x, y, z, len){ const v = new VB(); for (let q=0;q<len;q++) v.add(x, y-.5-q, z, CL.tendril); v.build(g); }
// a First well as FirstWellPiece builds it: Void Well blocks round the Heart's place, in a rim of End Stone Bricks
function well(vb, x, y, z, live=true){ for (let dx=-2;dx<=2;dx++) for (let dz=-2;dz<=2;dz++){ const d = Math.hypot(dx,dz); if (d < 2.6 && d > 1.6) vb.add(x+dx, y, z+dz, hn(dx,dz,x) < .3 ? 'cracked_end_stone_bricks' : 'end_stone_bricks'); else if (d <= 1.6) vb.add(x+dx, y, z+dz, live ? 'void_well' : C.obs); } }

// ---------- Biomes: the flyover film ----------
SC.living_flyover = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:150, y0:-14, h:46, n:320, seed:71, biome:'end_wastes'}); s.children[s.children.length-1].position.x = 125;
  s.fog = new TH.Fog('#160b26', 55, 140);
  const vb = new VB(), r = rng(5), sea1 = voidSea(s, -16, 236, 90, 74, 0, 'portal', 23), sea2 = voidSea(s, -16, 110, 90, 247, 0, 'clear', 29);
  // the Eyrie
  island(vb,0,0,0,8,C.es,1); for (let y=1;y<=3;y++) vb.add(0,y,0,C.obs);
  const cry = [];
  for (let i=0;i<6;i++){ const a = i/6*Math.PI*2, px = Math.round(Math.cos(a)*6), pz = Math.round(Math.sin(a)*6), h = 6 + (i%3)*2; for (let y=1;y<=h;y++) vb.add(px,y,pz,C.obs); cry.push(bx(s,px,h+1.2,pz,.8,.8,.8,'#ff7ad9',{glow:1})); }
  // the Chorus Grove: lush toward the Eyrie
  const GI = [[16,-1,-7,6],[29,0,7,8],[43,-1,-6,7],[57,0,6,6.5],[70,-1,-5,5]];
  const blooms = [], grz = [];
  GI.forEach(([x,y,z,rr],i) => { const lu = lushness(x/84);
    if (i === 2){ island(vb,x,y,z,rr,C.es,10+i); return; } // plain End Wastes between two Grove pockets
    island(vb,x,y,z,rr,(a,b,n,d) => n < lu*.18 ? CL.moss : C.es,10+i);
    for (let k=0;k<Math.round(lu*9);k++){ const a = r()*6.28, d = 1 + r()*(rr-2); chorusPlant(s, x+Math.cos(a)*d, y+.5, z+Math.sin(a)*d, .4 + r()*.3); }
    for (let k=0;k<Math.round(lu*6);k++){ const a = r()*6.28, d = 1 + r()*(rr-2); const b = bloomObj(s, Math.round(x+Math.cos(a)*d), y+.5, Math.round(z+Math.sin(a)*d)); b.userData.set(1); blooms.push(b); }
    for (let k=0;k<Math.round(lu*5);k++){ const a = r()*6.28, d = 1 + r()*(rr-2); coralTuft(s, Math.round(x+Math.cos(a)*d), y, Math.round(z+Math.sin(a)*d)); }
  });
  candelabra(s, 29, .5, 7, {h:17});
  const clouds = [];
  for (let i=0;i<70;i++){ const m = puff(s, -8 + r()*92, 13 + r()*3, (r()-.5)*40, 3+r()*5, .7+r()*.7, 3+r()*5, '#d78fcf', .17); m.userData.v = .3 + r()*.5; clouds.push(m); }
  for (let i=0;i<4;i++){ const m = W.grazerModel(); m.userData.c = V3(18 + i*12, 9 + (i%2)*1.5, (i%2 ? 5 : -5)); s.add(m); grz.push(m); }
  const wy = W.wyrmModel(); s.add(wy);
  const dr = W.dragonModel(); dr.scale.setScalar(.6); s.add(dr);
  // the First Margin, astride the domain's edge
  island(vb,99,-1,0,7,(a,b,n) => Math.hypot(a,b) < 2.6 ? null : n > .72 ? C.sculk : C.es,40); well(vb,99,-1,0);
  const edge = new TH.Mesh(new TH.PlaneGeometry(70, 44), new TH.MeshBasicMaterial({color:'#e07fc2', transparent:true, opacity:.07, side:TH.DoubleSide, depthWrite:false})); edge.rotation.y = Math.PI/2; edge.position.set(84, 4, 0); s.add(edge);
  const fi = W.firstModel(); fi.scale.setScalar(.7); s.add(fi); edge.material.opacity = .09;
  const mt = [0,1,2].map(i => { const m = W.moteModel(); m.scale.setScalar(1.2); s.add(m); return m; });
  // the End Wastes: sparse, rougher, with a Decaying City's stump and a Lith lane
  const WI = [[111,2,-8,4.5],[119,-6,9,2.5],[129,0,-2,4.5],[138,-3,8,3],[145,-1,-6,3]];
  WI.forEach(([x,y,z,rr],i) => { island(vb,x,y,z,rr,C.es,50+i); for (let k=0;k<3;k++){ const dx = Math.round((r()-.5)*rr), dz = Math.round((r()-.5)*rr), h = 1 + (r()*3|0); for (let q=1;q<=h;q++) vb.add(x+dx,y+q,z+dz, q===h ? C.es2 : C.es); } });
  for (let y=1;y<=6;y++) for (const [dx,dz] of [[0,0],[1,0],[0,1],[1,1]]) if (y < 6 - (dx+dz)*2) vb.add(110+dx,2+y,-9+dz, y%3 ? C.pur : C.pur2);
  for (const [x,y,z] of [[119,-6,9],[138,-3,8]]){ for (const [dx,dz] of [[1,0],[-1,0],[0,1],[0,-1]]) vb.add(x+dx, y, z+dz, CL.worn); vb.add(x, y, z, 'lodestone'); }
  // a Ribbon: a long strip of End Stone snaking through the outer Wastes
  for (let x=104;x<=148;x++){ const zc = -17 + Math.sin(x*.16)*2.4, yc = Math.round(-4 + Math.sin(x*.09)*1.5); for (let dz=-2;dz<=2;dz++) vb.add(x, yc, Math.round(zc)+dz, Math.abs(dz) === 2 && hn(x,dz,7) > .5 ? C.es2 : C.es); }
  const li = W.lithModel(); li.scale.setScalar(.7); s.add(li);
  const dfs = [0,1,2].map(() => { const m = W.drifterModel(); s.add(m); return m; });
  // the Crystal Shelf: crusted islands, spires, hanging teeth, a Drift field
  const SI = [[151,-1,-5,6],[165,1,6,7],[179,-2,-4,6]];
  SI.forEach(([x,y,z,rr],i) => { island(vb,x,y,z,rr,(a,b,n) => n > .55 ? CL.shelf : C.es,60+i);
    for (let k=0;k<4;k++){ const dx = Math.round((r()-.5)*rr*1.2), dz = Math.round((r()-.5)*rr*1.2), h = 3 + (r()*6|0), lean = r() > .5 ? 1 : -1; for (let q=1;q<=h;q++) vb.add(x+dx+(q>h/2?lean:0), y+q, z+dz, CL.shelf); }
    for (let k=0;k<6;k++){ const dx = Math.round((r()-.5)*rr), dz = Math.round((r()-.5)*rr), h = 1 + (r()*3|0); for (let q=1;q<=h;q++) vb.add(x+dx, y-rr-q+1, z+dz, CL.shelf); } });
  for (let q=1;q<=9;q++) vb.add(165, 1+q, 6, CL.shelf); const dc = blk(s,CL.drift,165,11,6);
  const field = sphere(s, 7, '#8ff0ff', .07, 165, 8, 6);
  const sus = Array.from({length:7}, (_,i) => { const m = bx(s, 165 + (r()-.5)*9, 6 + r()*6, 6 + (r()-.5)*9, 1, 1, 1, 'suspended_end_stone'); m.userData.y = m.position.y; return m; });
  const cube = W.tearCubeModel(.8); cube.position.set(179,-1.5,-4); s.add(cube);
  // the Void Kelp Forest: the deep Wastes, roughest, with craters and long tendrils
  const KI = [[201,2,-6,7],[219,4,6,8],[237,1,-5,7],[254,3,5,6]];
  KI.forEach(([x,y,z,rr],i) => { island(vb,x,y,z,rr,(a,b,n,d) => d < 2 && i%2 ? null : n > .6 ? CL.mat : C.es,70+i);
    for (let k=0;k<16;k++){ const dx = Math.round((r()-.5)*rr*1.5), dz = Math.round((r()-.5)*rr*1.5); if (Math.hypot(dx,dz) > rr-1) continue; tendril(s, x+dx, y-rr*.6, z+dz, 6 + (r()*10|0)); } });
  vb.build(s);
  const pods = Array.from({length:14}, (_,i) => { const [x,y,z,rr] = KI[i%4]; return bx(s, x + (r()-.5)*rr*1.2, y - rr - 2 - r()*6, z + (r()-.5)*rr*1.2, .35, .35, .35, CL.pod, {glow:1}); });
  const kd = [0,1,2,3].map(i => { const m = W.drifterModel(); m.scale.setScalar(i%2 ? 1.3 : .7); s.add(m); return m; });
  const hud = {t:'', hud:true};
  const L = [hud, {t:'The Eyrie: its clearing stays End Wastes', p:V3(0,12,0)}, {t:'A Chorus Grove pocket', p:V3(29,15,7)}, {t:'Breath storm overhead', p:V3(48,17.5,0)}, {t:'Domain edge', p:V3(84,13,0)}, {t:'First Margin round a well', p:V3(99,6,0)},
    {t:'End Wastes', p:V3(129,8,-2)}, {t:'Lith', p:V3()}, {t:'Crystal Shelf patches', p:V3(165,15,6)}, {t:'Drift field', p:V3(171,5,6)}, {t:'Void Kelp Forest', p:V3(219,10,6)}, {t:'Drifters among the tendrils', p:V3(228,-11,0)}, {t:'A Ribbon', p:V3(126,-1,-17)}, {t:'Plain Wastes between pockets', p:V3(43,6,-6)}];
  // scene x to End blocks from the Eyrie's centre, for a typical 8,000-block domain
  const DX = [[0,0],[84,8000],[150,13600],[195,16000],[262,20000]];
  const dist = x => { for (let i=1;i<DX.length;i++){ const [a,da] = DX[i-1], [b,db] = DX[i]; if (x <= b) return da + (db-da)*Math.max(0,(x-a)/(b-a)); } return 20000; };
  const zone = x => x < 10 ? 'End Wastes (the Eyrie’s clearing)' : x < 84 ? (Math.abs(x-43) < 7 ? 'End Wastes between pockets' : 'Chorus Grove pockets') : x < 92 ? 'End Wastes past the edge' : x < 106 ? 'First Margin' : x < 150 ? 'End Wastes, with Ribbons' : x < 195 ? 'Crystal Shelf patches' : 'Void Kelp Forest';
  const camP = [[0,-20,16,32],[5,0,8,24],[13,32,8,24],[19,66,15,32],[26,98,13,34],[34,140,17,34],[42,182,11,36],[50,222,8,38],[58,262,26,46]];
  const camT = [[0,0,3,0],[5,18,3,0],[13,48,3,0],[19,84,1,0],[26,118,0,0],[34,163,5,2],[42,207,-3,0],[50,236,-6,0],[58,244,-2,0]];
  return {scene:s, cam:{fov:52}, labels:L,
    film:{dur:58, steps:[
      [0,'Start at the Eyrie, the dragon’s island at the centre of its domain. Biomes are fixed at world gen by seeded noise and a few rules. The Eyrie and 128 blocks round it stay End Wastes, the vanilla look.'],
      [5,'Chorus Grove pockets: noise patches about 224 blocks across, commonest where the dragon’s life would be full (out to 70% of the radius). Inside one it is lush: dense chorus, open Breathblooms, coral, Grazers under the breath storm.'],
      [13,'Pockets cover at most 60% of the land, so plain End Wastes lies between them. Inside a pocket the flora thins with lushness, from 1 near the nest to 0.35 at the edge, and no pocket crosses the edge.'],
      [19,'Past the domain’s edge lies End Wastes, most of the End. The First’s wells stand only out here, at most one to a 256-block square, and a First Margin rings each one for about 112 blocks.'],
      [26,'The Wastes: sparse, rough islands over the void-tear sea, Lith lanes between Moorings, and a Ribbon snaking past.'],
      [34,'A Crystal Shelf patch, which could as well stand inside a domain. Crusted islands, pale crystal spires, and Drift fields of low gravity round the natural crystals.'],
      [42,'A Void Kelp Forest, always alive. Out here its islands are the roughest: islands, craters, tendrils into clear tears full of Drifters, and still some Shelf.'],
      [51,'Most biomes can be anywhere on this line, inside the domain or out past it; life decides whether each one looks alive or quiet. Distances are End blocks for a domain 8,000 blocks in radius.']],
      cam(t){ return {p:kf(camP,t), t:kf(camT,t)}; }},
    update(T){
      const t = this.ft, tx = kf(camT,t).x;
      hud.t = `${(Math.round(dist(tx)/10)*10).toLocaleString('en-GB')} blocks from the Eyrie · ${zone(tx)}`;
      sea1.offset.set(T*.004, T*.002); sea2.offset.set(T*.002, 0);
      cry.forEach((c,i) => c.rotation.set(T+i, T*1.3, 0));
      const a = T*.35; dr.position.set(Math.cos(a)*13, 17, Math.sin(a)*13); dr.lookAt(Math.cos(a+.2)*13, 17, Math.sin(a+.2)*13); dr.userData.anim && dr.userData.anim(T);
      grz.forEach((g,i) => { const c = g.userData.c; g.position.set(c.x + Math.sin(T*.3+i)*3, c.y + Math.sin(T*.8+i)*.4, c.z + Math.cos(T*.3+i)*2); g.rotation.y = T*.2+i; g.userData.anim(T+i); });
      const wa = T*.5; wy.position.set(28.5 + Math.cos(wa)*6, 14 + Math.sin(T)*.6, 8.5 + Math.sin(wa)*6); wy.lookAt(28.5 + Math.cos(wa+.2)*6, wy.position.y, 8.5 + Math.sin(wa+.2)*6); wy.userData.anim && wy.userData.anim(T);
      clouds.forEach(c => { c.position.x += c.userData.v*.02; if (c.position.x > 84) c.position.x = -8; });
      const fu = (T*.08) % 2, fx = 96 + (fu < 1 ? fu : 2-fu)*5; fi.position.set(fx, -.5, 2.5); fi.rotation.y = fu < 1 ? Math.PI/2 : -Math.PI/2; fi.userData.anim && fi.userData.anim(T);
      mt.forEach((m,i) => { m.position.set(99 + Math.sin(T*.4+i*2)*3, 2 + Math.sin(T*.7+i), Math.cos(T*.3+i*2)*3); m.userData.anim && m.userData.anim(T+i); });
      const lu = (T*.04) % 2, lx = 119 + (lu < 1 ? ss(lu) : 1 - ss(lu-1))*19; li.position.set(lx, 1.5, 9 - (lx-119)/19); li.userData.anim && li.userData.anim(T);
      L[7].p.copy(li.position).add(V3(0,4,0));
      dfs.forEach((m,i) => { m.position.set(lx - 3 + i*2.5, -15.2, li.position.z + (i-1)*2); m.rotation.y = lu < 1 ? Math.PI/2 : -Math.PI/2; m.userData.anim(T+i); });
      dc.rotation.y = T; field.scale.setScalar(1 + Math.sin(T*1.4)*.03);
      sus.forEach((m,i) => { m.position.y = m.userData.y + Math.sin(T*.6+i)*.6; m.rotation.y = Math.sin(T*.2+i)*.3; });
      cube.userData.anim(T);
      pods.forEach((p,i) => p.scale.setScalar(.35 + Math.sin(T*2+i)*.05));
      kd.forEach((m,i) => { const k = T*.18 + i*1.6, R = 10 + i*2; m.position.set(228 + Math.cos(k)*R, -15.1, Math.sin(k)*R*.7); m.lookAt(228 + Math.cos(k+.1)*R, -15.1, Math.sin(k+.1)*R*.7); m.userData.anim(T+i); });
    }};
};

// ---------- Biomes: lushness, a slider from the Eyrie to the edge ----------
SC.living_lush = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:16, y0:-2, h:16, n:120, seed:73, col:'#c9a0ff', biome:'chorus_grove'});
  const vb = new VB(); for (let x=-11;x<=11;x++) for (let z=-11;z<=11;z++){ vb.add(x,0,z, hn(x,z,3) > .5 ? C.es : C.es2); vb.add(x,-1,z,C.es); if (hn(x,z,5) > .3) vb.add(x,-2,z,C.es2); if (hn(x,z,6) > .7) vb.add(x,-3,z,C.es); }
  // the comparator and its 15 blocks of redstone dust, along the front edge
  for (let i=0;i<16;i++) vb.add(-8+i, .5, 10, 'smooth_stone'); vb.build(s);
  const r = rng(77), P = (rr=10) => [Math.round((r()-.5)*2*rr), Math.round((r()-.5)*2*rr)];
  // Breath Moss is a full block set into the End Stone, in small patches (0.6 a chunk at the centre, 10 tries each); this floor is about two chunks
  const mossP = Array.from({length:2}, (_,i) => { const [cx,cz] = P(7), g = grp(s); for (let k=0;k<10;k++){ const x = Math.max(-11,Math.min(11,cx + Math.round((r()-.5)*4))), z = Math.max(-11,Math.min(9,cz + Math.round((r()-.5)*4))); obx(g,x,0,z,1.02,1.02,1.02,CL.moss); } return g; });
  const spr = Array.from({length:8}, () => { const [x,z] = P(); return sprout(s,x,0,Math.min(8,z)); });
  const cho = Array.from({length:9}, () => { const [x,z] = P(9); return chorusPlant(s,x,.5,Math.min(7,z),.42 + r()*.25); });
  const blo = Array.from({length:10}, () => { const [x,z] = P(8); const b = bloomObj(s,x,.5,Math.min(7,z)); return b; });
  const cor = Array.from({length:9}, (_,i) => { const [x,z] = P(9); return i%3 ? coralTuft(s,x,0,Math.min(7,z)) : fan(s,x,0,Math.min(7,z)); });
  // blooms and sprouts root only in Breath Moss: each brings its own block of it
  [...spr, ...blo].forEach(o => obx(o, 0, -.49, 0, 1.02, 1.02, 1.02, CL.moss));
  const tree = candelabra(s,-6,.5,-6,{h:16}).G;
  const bloom = bloomObj(s,-9,.5,9); const cmp = grp(s,-9,.5,10); blk(cmp,'comparator',0,.5,0,{ry:Math.PI/2}); const tor = obx(cmp,0,.35,.3,.16,.3,.16,CL.red,{glow:1});
  // redstone dust: the real wire, its tinted texture darkened when unpowered (each its own material)
  const dust = Array.from({length:15}, (_,i) => { const d = blk(s,'redstone_wire',-7.5+i+.5,1.5,10); d.material = d.material.clone(); d.material.userData.base = d.material.color.clone(); return d; });
  const st = {d:0, moon:50};
  const hud = {t:'', hud:true};
  const L = [hud, {t:'', p:V3(-6,13,-6)}, {t:'', p:V3(-9,2.4,9)}, {t:'', p:V3(4,1.2,10)}, {t:'', p:V3(3,2.6,0)}, {t:'', p:V3(-1,1.4,-1)}];
  let k = 0;
  return {scene:s, labels:L, cam:{target:V3(0,1,1), dist:50, el:.6, az:.5, min:10, max:90},
    act(a, v){ if (a === 'dist') st.d = +v; if (a === 'moon') st.moon = +v; },
    update(T, dt){
      const f = st.d/100, lu = lushness(f), tide = st.moon/100, base = bloomPower(f), pw = withTide(base, tide);
      const coralC = f > 1 ? 0 : .5 + (.04 - .5)*f, bloomC = f > 1 ? 0 : .5 + (.12 - .5)*f, treeC = f > 1 ? 0 : .12 + (.05 - .12)*f;
      const show = (arr, n, fn) => arr.forEach((o,i) => { o.visible = i < n; if (fn) fn(o,i); });
      show(mossP, f > 1 ? 0 : Math.round(2*lu*.6 + .45));
      show(spr, f > 1 ? 0 : Math.round(8*lu), (o,i) => o.rotation.z = Math.sin(T*1.3+i)*.08);
      show(cho, f > 1 ? 0 : Math.round(9*lu));
      show(blo, Math.round(10*bloomC/.5), (o,i) => o.userData.set(pw > 0 ? .9 + Math.sin(T*1.6+i)*.1 : 0));
      show(cor, Math.round(9*coralC/.5));
      tree.visible = treeC >= .085;
      bloom.userData.set(pw > 0 ? 1 : 0);
      dust.forEach((d,i) => d.material.color.set(i < pw ? CL.red : CL.redO)); tor.material.color.set(pw > 0 ? CL.red : CL.redO);
      const zone = f <= 1 ? 'a Grove pocket' : 'End Wastes', life = f <= .7 ? 1 : f > 1.05 ? 0 : Math.pow(.5, (f - .7)/.05);
      hud.t = `${Math.round(f*100)}% of the way to the edge · ${zone} · lushness ${lu.toFixed(2)} · life ${life.toFixed(2)}`;
      L[1].t = tree.visible ? `Pith tree: ${Math.round(treeC*100)}% of Grove chunks here` : f > 1 ? 'No Grove flora outside a domain' : `Pith trees thin out: ${Math.round(treeC*100)}% of chunks`;
      L[2].t = pw > 0 ? `Breathbloom power ${base}${pw > base ? ` + ${pw-base} tide` : ''} = ${pw}` : 'Breathbloom shut: no living domain';
      L[3].t = `Comparator: signal ${pw}, dust lit ${pw} blocks`;
      L[4].t = f > 1 ? 'No Breath Moss or Sprouts outside a domain' : `Breath Moss ${(.6*lu).toFixed(2)} patches a chunk · Grove Sprouts ${(4*lu).toFixed(1)}`;
      L[5].t = `Coral patch ${Math.round(coralC*100)}% · bloom patch ${Math.round(bloomC*100)}% a chunk`;
      L.forEach((l,i) => { if (i) l.hide = !l.t; });
    }};
};

// ---------- Biomes: five dioramas, each with its life moving ----------
SC.living_grove = () => {
  const s = new TH.Scene(); s.fog = new TH.Fog('#2a1838', 50, 120); lights(s,.78,.8); atmos(s,{R:20, y0:-4, h:22, n:160, seed:81, col:'#e7a8ff', biome:'chorus_grove'});
  const vb = new VB(), r = rng(83);
  island(vb,0,0,0,13,(x,z,n,d) => n < .16 ? CL.moss : C.es,82); // End Stone stays the ground; moss only in patches
  for (let i=0;i<10;i++){ const a = r()*6.28, d = 3 + r()*9; coralTuft(s, Math.round(Math.cos(a)*d), 0, Math.round(Math.sin(a)*d)); }
  vb.build(s);
  voidSea(s, -18, 120, 120, 0, 0, 'portal', 41);
  const tree = candelabra(s, -3, .5, -2, {h:16}); const egg = wyrmEgg(s, -3, 15.3, -1); const eggG = obx(s, -3, 15.35, -.73, .18, .18, .05, '#d86bf0', {glow:1});
  for (let i=0;i<16;i++){ const a = r()*6.28, d = 3 + r()*9; chorusPlant(s, Math.cos(a)*d, .5, Math.sin(a)*d, .45 + r()*.35); }
  for (let i=0;i<8;i++){ const a = r()*6.28, d = 4 + r()*8; obx(sprout(s, Math.round(Math.cos(a)*d), 0, Math.round(Math.sin(a)*d)), 0, -.49, 0, 1.02, 1.02, 1.02, CL.moss); }
  const blooms = Array.from({length:10}, () => { const a = r()*6.28, d = 4 + r()*8; const b = bloomObj(s, Math.round(Math.cos(a)*d), .5, Math.round(Math.sin(a)*d)); obx(b, 0, -.49, 0, 1.02, 1.02, 1.02, CL.moss); return b; });
  // a wild Chorus Nest hanging beside a stem, with its colony out at work
  const stem = chorusPlant(s, 6, .5, 4, .9); const nest = grp(s, 6.9, 2.6, 4); obx(nest,0,0,0,.9,.9,.9,CL.nest); for (let k=0;k<3;k++) obx(nest,-.2+k*.2,.05,.46,.08,.08,.02,'#ffe27a',{glow:1}); obx(nest,0,.6,0,.1,.4,.1,CL.chorus);
  const cr = [0,1,2].map(() => { const m = mob('chorus-crawler'); s.add(m); return m; });
  const gz = [0,1,2].map(() => { const m = mob('breath-grazer', .8); s.add(m); return m; });
  const wy = mob('wyrm', .9); s.add(wy);
  const clouds = Array.from({length:40}, () => { const m = puff(s, (r()-.5)*34, 15 + r()*3, (r()-.5)*34, 3+r()*5, .7+r()*.6, 3+r()*5, '#d78fcf', .16); m.userData.v = .2 + r()*.4; return m; });
  const L = [{t:'Wyrm egg on a candelabra’s perch', p:V3(-3,16.6,-1)}, {t:'Chorus Nest', p:V3(6.9,4.2,4)}, {t:'Chorus Crawler', p:V3()},
    {t:'Breath Grazers', p:V3()}, {t:'Breathblooms, moss, sprouts', p:V3(4,1.6,-8)}, {t:'Wyrm', p:V3()}, {t:'The breath storm', p:V3(0,19,-8)}];
  const hops = [[6,3,4],[3,4,7],[9,4,0],[4,3,1]].map(a => V3(...a));
  return {scene:s, labels:L, cam:{target:V3(0,5,0), dist:58, el:.36, az:.7, min:12, max:110},
    update(T){
      blooms.forEach((b,i) => b.userData.set(.85 + Math.sin(T*1.3+i)*.15)); eggG.scale.setScalar(.8 + Math.sin(T*2)*.2);
      cr.forEach((m,i) => { const c = (T*.35 + i*.33) % 1, ph = c*hops.length, k = ph|0, u = ph - k, a = hops[k], b = hops[(k+1)%hops.length];
        const hop = u > .8; const p = hop ? a.clone().lerp(b, (u-.8)/.2) : a.clone().add(V3(Math.sin(i)*.4,0,Math.cos(i)*.4)); if (hop) p.y += Math.sin((u-.8)/.2*Math.PI)*1.5; m.position.copy(p); m.userData.set(hop ? 'hop' : 'tend', hop ? (u-.8)*2 : T); face(m, a, b); });
      L[2].p.copy(cr[1].position).add(V3(0,1.2,0));
      gz.forEach((m,i) => { const a = T*.12 + i*2.1, ph = (T*.05 + i*.2) % 1, up = ss(Math.min(1, ph*4)) * (1 - ss(Math.max(0,(ph-.7)/.3))); m.position.set(Math.cos(a)*(7+i*1.5), 5 + up*9 + Math.sin(T*.8+i)*.3, Math.sin(a)*(7+i*1.5)); m.rotation.y = -a; m.userData.set(up > .5 ? 'feed' : 'drift', T+i); });
      L[3].p.copy(gz[0].position).add(V3(0,2.4,0));
      const wa = -T*.4; wy.position.set(-3 + Math.cos(wa)*7, 13 + Math.sin(T*.7), -2 + Math.sin(wa)*7); face(wy, wy.position, V3(-3 + Math.cos(wa-.2)*7, wy.position.y, -2 + Math.sin(wa-.2)*7)); wy.userData.set('drift', T); L[5].p.copy(wy.position).add(V3(0,1.6,0));
      clouds.forEach(c => { c.position.x += c.userData.v*.02; if (c.position.x > 18) c.position.x = -18; });
    }};
};
SC.living_margin = () => {
  const s = new TH.Scene(); lights(s,.72,.8); atmos(s,{R:20, y0:-4, h:20, n:120, seed:85, col:'#8fe0d0', biome:'first_margin'});
  const vb = new VB();
  island(vb,0,0,0,12,(x,z,n) => Math.hypot(x+4,z-1) < 2.6 ? null : n > .86 ? CL.worn : C.es,84); well(vb,-4,0,1); vb.build(s);
  voidSea(s, -18, 120, 120, 0, 0, 'portal', 43);
  const r = rng(86);
  // the sculk the First leave, and the vein front that moves both ways
  const veins = []; for (let x=-11;x<=11;x++) for (let z=-11;z<=11;z++){ if (Math.hypot(x,z) > 11.3 || r() > .55) continue; const m = obx(s,x,.52,z,1,.04,1, CL.sculk); r(); m.userData.x = x + r()*1.5; veins.push(m); }
  for (let i=0;i<6;i++){ const a = r()*6.28, d = 3 + r()*7; if (Math.cos(a) > 0) chorusPlant(s, 2 + Math.cos(a)*d*.8, .5, Math.sin(a)*d, .35 + r()*.2); }
  const bl = Array.from({length:6}, (_,i) => coralTuft(s, 4 + (i%3)*2, 0, -6 + (i/3|0)*3, CL.bleach, false));
  const fi = [0,1].map(() => { const m = mob('the-first', .75); s.add(m); return m; });
  const mt = [0,1,2,3].map(() => { const m = mob('void-mote', 1.4); s.add(m); return m; });
  const edge = new TH.Mesh(new TH.PlaneGeometry(30, 18), new TH.MeshBasicMaterial({color:'#e07fc2', transparent:true, opacity:.08, side:TH.DoubleSide, depthWrite:false})); edge.rotation.y = Math.PI/2; edge.position.set(2.5, 7, 0); edge.visible = false; bl.forEach(b => b.visible = false); // a Margin rings a well out in the Wastes: no domain edge here
  const st = {t:0};
  const L = [{t:'', p:V3(2.5,15,0)}, {t:'A First well', p:V3(-4,2.2,1)}, {t:'The First', p:V3()}, {t:'Void Motes', p:V3()}, {t:'Margin chorus', p:V3(6,3.4,-1)}, {t:'', p:V3(-1,1.6,-9)}];
  L[0].hide = true;
  return {scene:s, labels:L, cam:{target:V3(0,2,0), dist:52, el:.5, az:.4, min:10, max:100},
    update(T){
      L[0].hide = true; const front = -2 + Math.sin(T*.25)*5, adv = Math.cos(T*.25) > 0;
      veins.forEach(m => { const on = m.userData.x < front; m.visible = on; });
      L[5].t = adv ? 'The First walk: sculk spreads' : 'In a resummoned domain: sculk recedes';
      fi.forEach((m,i) => { const a = T*.18*(i ? -1 : 1) + i*3, R = 5 + i*2, p = V3(-4 + Math.cos(a)*R*.7, .5, 1 + Math.sin(a)*R); m.position.copy(p); face(m, p, V3(-4 + Math.cos(a+.1*(i?-1:1))*R*.7, .5, 1 + Math.sin(a+.1*(i?-1:1))*R)); m.userData.set('stretch_walk', T); });
      L[2].p.copy(fi[0].position).add(V3(0,3.8,0));
      mt.forEach((m,i) => { m.position.set(-4 + Math.sin(T*.4+i*1.6)*4, 2 + Math.sin(T*.7+i)*.8, 1 + Math.cos(T*.33+i*1.6)*4); m.userData.set('drift', T+i); });
      L[3].p.copy(mt[1].position).add(V3(0,.9,0));
    }};
};
SC.living_wastes = () => {
  const s = new TH.Scene(); s.fog = new TH.Fog('#0e0818', 50, 120); lights(s,.7,.8); atmos(s,{R:40, y0:-10, h:30, n:120, seed:87, col:'#bcb0d8', biome:'end_wastes'});
  const vb = new VB(), r = rng(88);
  const IS = [[-14,0,0,6],[14,1,2,6],[0,-6,-14,3.5],[4,4,13,3],[-6,-9,12,2.5],[22,-5,-12,3]];
  IS.forEach(([x,y,z,rr],i) => { island(vb,x,y,z,rr,C.es,90+i); for (let k=0;k<4;k++){ const dx = Math.round((r()-.5)*rr*1.2), dz = Math.round((r()-.5)*rr*1.2), h = 1 + (r()*4|0); for (let q=1;q<=h;q++) vb.add(x+dx,y+q,z+dz, q === h ? C.es2 : C.es); } });
  for (let y=1;y<=7;y++) for (const [dx,dz] of [[0,0],[1,0],[0,1],[1,1]]) if (y < 7 - (dx+dz)*2) vb.add(14+dx,1+y,3+dz, y%3 ? C.pur : C.pur2);
  for (const [x,y,z] of [[-14,0,0],[14,1,2]]){ for (const [dx,dz] of [[1,0],[-1,0],[0,1],[0,-1]]) vb.add(x+dx-3*Math.sign(x)*-1, y, z+dz, CL.worn); vb.add(x+3*Math.sign(-x), y, z, 'lodestone'); }
  for (let q=1;q<=15;q++) for (const [dx,dz] of q < 9 ? [[0,0],[1,0],[0,1]] : [[0,0]]) vb.add(-7 + dx + (q>10?1:0), -19+q, -11 + dz, q > 13 ? 'amethyst_block' : q%3 ? (hn(q,dx,dz) > .8 ? 'crying_obsidian' : C.obs) : 'amethyst_block'); // a tear spire (TearSpireFeature): obsidian banded with amethyst
  blk(s, 'amethyst_cluster', -6, -3, -11); // its crown
  vb.build(s);
  const sea = voidSea(s, -18, 140, 140, 0, 0, 'portal', 47);
  const li = mob('lith', .8); s.add(li);
  const df = [0,1,2].map(() => { const m = mob('void-drifter', 1); s.add(m); return m; });
  const gt = mob('the-first@gatherer', .7); s.add(gt); const orb = obx(s,0,0,0,.3,.3,.3,'#c6ff7a',{glow:1});
  const mt = mob('void-mote', 1.4); s.add(mt);
  const L = [{t:'Lith', p:V3()}, {t:'Drifters in its shadow', p:V3()}, {t:'Decaying City stump', p:V3(14.5,10,3.5)}, {t:'Gatherer with stray XP', p:V3()}, {t:'Tear spire', p:V3(-6,-2,-11)}, {t:'Mooring', p:V3(-11,2,0)}];
  return {scene:s, labels:L, cam:{target:V3(0,-3,0), dist:78, el:.34, az:.8, min:16, max:140},
    update(T){
      sea.offset.set(T*.004, T*.002);
      const u = (T*.045) % 2, k = u < 1 ? ss(u) : 1 - ss(u-1), p = V3(-9 + 18*k, 2.5, 1 + k);
      li.position.copy(p); li.rotation.y = Math.PI/2; li.userData.set(k > .02 && k < .98 ? 'drift' : 'breathe', T); L[0].p.copy(p).add(V3(0,5,0));
      df.forEach((m,i) => { m.position.set(p.x - 2 + i*2 + Math.sin(T+i)*.4, -17.6, p.z + (i-1)*1.8); m.rotation.y = u < 1 ? Math.PI/2 : -Math.PI/2; m.userData.set('drift', T+i); }); L[1].p.copy(df[1].position).add(V3(0,2,0));
      const g = (T*.06) % 1, gp = V3(4 + Math.cos(g*6.28)*2.5, 5, 13 + Math.sin(g*6.28)*2.5); gt.position.copy(gp); gt.rotation.y = -g*6.28; gt.userData.set('stretch_walk', T); orb.position.copy(gp).add(V3(.6, 2.2 + Math.sin(T*3)*.1, 0)); L[3].p.copy(gp).add(V3(0,4,0));
      mt.position.set(-12 + Math.sin(T*.5)*2, 3 + Math.sin(T*.8), Math.cos(T*.4)*2); mt.userData.set('drift', T);
    }};
};
SC.living_kelp = () => {
  const s = new TH.Scene(); lights(s,.68,.75); atmos(s,{R:30, y0:-20, h:30, n:160, seed:89, col:'#6ff0d8', biome:'void_kelp_forest'});
  const vb = new VB(), r = rng(90);
  const IS = [[0,4,0,8],[16,6,-6,6],[-15,5,7,6],[6,8,15,4]];
  IS.forEach(([x,y,z,rr],i) => { island(vb,x,y,z,rr,(a,b,n,d) => (i===0 && Math.hypot(a-2,b+1) < 2.2) || (i===2 && Math.hypot(a,b) < 2.4) ? null : n > .55 ? CL.mat : C.es,100+i);
    if (i === 0) for (let dx=-2;dx<=2;dx++) for (let dz=-2;dz<=2;dz++) if (Math.hypot(dx,dz) < 2.2) vb.add(2+dx, y-1, -1+dz, C.es2);
    for (let k=0;k<20;k++){ const dx = Math.round((r()-.5)*rr*1.6), dz = Math.round((r()-.5)*rr*1.6); if (Math.hypot(dx,dz) > rr-1) continue; tendril(s, x+dx, y-rr*.5, z+dz, 8 + (r()*14|0)); } });
  const tp = []; for (let dx=-2;dx<=2;dx++) for (let dz=-2;dz<=2;dz++) if (Math.hypot(dx,dz) < 2.4) tp.push([-15+dx, 5, 7+dz]); // a void-tear pool
  vb.build(s); tears(s, tp, '#0e2a3a');
  const sea = voidSea(s, -20, 150, 150, 0, 0, 'clear', 51);
  const pods = Array.from({length:24}, () => { const [x,y,z,rr] = IS[(r()*4)|0]; return obx(s, x + (r()-.5)*rr*1.3, y - rr - 3 - r()*7, z + (r()-.5)*rr*1.3, .38, .38, .38, CL.pod, {glow:1}); });
  const dl = [0,1,2,3,4].map(i => { const m = mob('void-drifter', i < 2 ? 1.6 : .8); s.add(m); return m; });
  const fr = [0,1].map(() => { const m = mob('tear-frog', 1.1); s.add(m); return m; });
  const pl = person(); pl.scale.setScalar(.9); s.add(pl);
  const L = [{t:'Climbing a Void Tendril', p:V3()}, {t:'Large Drifters', p:V3()}, {t:'Clear tears, floor below', p:V3(-26,-20,-26)}, {t:'Teal Tear Frogs', p:V3(-15,8,7)}, {t:'Tendril Mat', p:V3(-4,5.5,-4)}, {t:'Crater', p:V3(2,6,-1)}, {t:'Tendril Pods', p:V3()}];
  return {scene:s, labels:L, cam:{target:V3(0,-5,0), dist:84, el:.26, az:.7, min:14, max:140},
    update(T){
      sea.offset.set(T*.002, 0);
      pods.forEach((p,i) => tint(p, '#0a3a33', .5 + Math.sin(T*1.5+i)*.5));
      dl.forEach((m,i) => { const k = T*.14*(i%2 ? 1 : -1) + i*1.3, R = 9 + i*3; const p = V3(Math.cos(k)*R, -19.4, Math.sin(k)*R); m.position.copy(p); face(m, p, V3(Math.cos(k+.1*(i%2?1:-1))*R, -19.4, Math.sin(k+.1*(i%2?1:-1))*R)); m.userData.set('drift', T+i); });
      L[1].p.copy(dl[0].position).add(V3(0,2.4,0));
      fr.forEach((m,i) => { const a = i*3 + T*.1; m.position.set(-15 + Math.cos(a)*2.8, 6, 7 + Math.sin(a)*2.8); m.lookAt(-15, 6, 7); m.userData.set(((T+i*2) % 6) < 1.6 ? 'croak' : 'idle', (T+i*2) % 6); });
      const c = (T*.1) % 1; pl.position.set(3.4, 1 - c*16, 2); pl.rotation.y = -Math.PI/2; pl.userData.walk(T*.5, true); L[0].p.copy(pl.position).add(V3(0,2.4,0)); L[6].p.copy(pods[3].position).add(V3(0,.8,0));
    }};
};
SC.living_shelf = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:24, y0:-6, h:24, n:160, seed:91, col:'#bff6ff', biome:'crystal_shelf'});
  const vb = new VB(), r = rng(92);
  const IS = [[0,0,0,9],[17,3,-4,5],[-14,-2,8,4]];
  IS.forEach(([x,y,z,rr],i) => { island(vb,x,y,z,rr,(a,b,n,d) => n > (i ? .3 : .6) ? CL.shelf : C.es,110+i);
    for (let k=0;k<rr*1.2;k++){ const dx = Math.round((r()-.5)*rr*1.2), dz = Math.round((r()-.5)*rr*1.2), h = 1 + (r()*3|0); for (let q=1;q<=h;q++) vb.add(x+dx, y-q-1-(rr>6?3:1), z+dz, CL.shelf); } });
  const spire = (x,y,z,h,lean) => { for (let q=1;q<=h;q++) vb.add(x+(q>h/2?lean:0), y+q, z, CL.shelf); };
  spire(-4,0,-3,7,1); spire(3,0,4,5,-1); spire(5,0,-4,6,0); spire(17,3,-4,5,1);
  for (let q=1;q<=10;q++) vb.add(0,q,0,CL.shelf);
  vb.build(s);
  voidSea(s, -18, 120, 120, 0, 0, 'portal', 53);
  const dc = blk(s,CL.drift,0,11,0); const field = sphere(s, 12, '#8ff0ff', .06, 0, 8, 0); const fieldW = new TH.LineSegments(new TH.EdgesGeometry(new TH.IcosahedronGeometry(12,1)), new TH.LineBasicMaterial({color:'#8ff0ff', transparent:true, opacity:.18})); fieldW.position.set(0,8,0); s.add(fieldW);
  const sus = Array.from({length:10}, (_,i) => { const m = bx(s, (r()-.5)*14, 4 + r()*8, (r()-.5)*14, 1, 1, 1, 'suspended_end_stone'); m.userData.y = m.position.y; return m; });
  const buds = [[-1,4,0],[1,6,0],[0,8,-1],[0,3,1],[-1,9,0]].map(([x,y,z],i) => { const b = grp(s, x*.9, y, z*.9); blk(b,'large_shelf_crystal_bud',0,0,0); return b; });
  const cb = [mob('tear-cube', 1.6), mob('tear-cube', .9)]; cb.forEach(m => s.add(m));
  const pl = person('#c0503d'); s.add(pl); const ar = obx(s,0,0,0,.08,.08,.7,'#c9a27a');
  const L = [{t:'Drift Crystal', p:V3(0,12.6,0)}, {t:'Field: 12 blocks, ¼ gravity', p:V3(0,20.5,0)}, {t:'Suspended End Stone', p:V3()}, {t:'Shelf buds', p:V3(1,7,1)}, {t:'Tear Cube bounces high', p:V3()}, {t:'A floating jump', p:V3()}, {t:'A flat arrow', p:V3()}, {t:'Crust and hanging teeth', p:V3(17,-1,-4)}];
  return {scene:s, labels:L, cam:{target:V3(0,5,0), dist:64, el:.3, az:.6, min:12, max:120},
    update(T){
      dc.rotation.y = T; fieldW.rotation.y = T*.05;
      sus.forEach((m,i) => { m.position.y = m.userData.y + Math.sin(T*.5+i)*.5; m.rotation.y = Math.sin(T*.2+i)*.2; }); L[2].p.copy(sus[0].position).add(V3(0,1.2,0));
      buds.forEach((b,i) => b.scale.setScalar(.4 + ((T*.12 + i*.21) % 1)*.9));
      cb.forEach((m,i) => { const u = ((T*.5 + i*.5) % 1.4)/1.4, h = Math.sin(Math.min(1,u*1.25)*Math.PI)*(i ? 3.2 : 2.4)*1.3; m.position.set(-5 + i*9, .5 + h, 5 - i*2); m.userData.set('idle', T); }); L[4].p.copy(cb[0].position).add(V3(0,2.6,0));
      const j = (T*.22) % 1, jh = Math.sin(j*Math.PI)*7; pl.position.set(6 - j*12, .5 + jh, -6); pl.rotation.y = -Math.PI/2; pl.userData.walk(T, j < .05 || j > .95); L[5].p.copy(pl.position).add(V3(0,2.6,0));
      const a = (T*.3) % 1; ar.position.set(-8 + a*18, 3 + Math.sin(a*Math.PI)*2.2 - a*.5, 8); ar.rotation.y = Math.PI/2; ar.rotation.x = -Math.cos(a*Math.PI)*.3; L[6].p.copy(ar.position).add(V3(0,1,0));
    }};
};

// ---------- Ecology: three biospheres over one domain's life (film) ----------
SC.living_life = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:30, y0:-6, h:26, n:160, seed:121, biome:'end_wastes'});
  const vb = new VB(), r = rng(122);
  island(vb,0,0,0,9,C.es,123); island(vb,15,0,-6,6,C.es,124); island(vb,-14,2,7,5.5,C.es,125); island(vb,4,-1,16,6,C.es,126);
  for (let y=1;y<=3;y++) vb.add(0,y,0,C.obs);
  const pil = [0,1,2,3].map(i => { const a = i*Math.PI/2 + .4, x = Math.round(Math.cos(a)*6), z = Math.round(Math.sin(a)*6); for (let y=1;y<=7;y++) vb.add(x,y,z,C.obs); return V3(x,8.2,z); });
  for (let y=1;y<=5;y++) for (const [dx,dz] of [[0,0],[1,0],[0,1],[1,1]]) vb.add(-14+dx,2+y,6+dz, y%2 ? C.pur : C.pur2);
  vb.build(s);
  voidSea(s, -16, 140, 140, 0, 0, 'portal', 127);
  const cry = pil.map(p => obx(s,p.x,p.y,p.z,.8,.8,.8,'#ff7ad9',{glow:1}));
  const heart = blk(s,'dragon_heart',0,4.5,0);
  const tree = candelabra(s,15,.5,-7,{h:16}).G; const egg = wyrmEgg(s, 15, 15.3, -6);
  // coral and blooms on every island, ordered by distance from the Eyrie so bleaching can run outward
  const coral = []; [[0,0,7],[15,-6,5],[-14,7,4],[4,16,5]].forEach(([cx,cz,rr],k) => { for (let i=0;i<(k?9:7);i++){ const a = r()*6.28, d = 2 + r()*(rr-1.5); const x = Math.round(cx+Math.cos(a)*d), z = Math.round(cz+Math.sin(a)*d); const t = grp(s,x,k===2?2.5:k===3?-.5:.5,z); const m = blk(t,CL.coral,0,.5,0); const tip = obx(t,0,.86,0,.1,.1,.1,CL.coralG,{glow:1}); coral.push({t,m,tip,d:Math.hypot(x,z)}); } });
  const blooms = Array.from({length:8}, (_,i) => { const a = i*.8, d = 3 + (i%3); return bloomObj(s, Math.round(15 + Math.cos(a)*d*.8), .5, Math.round(-6 + Math.sin(a)*d*.8)); });
  const gz = Array.from({length:6}, (_,i) => { const m = W.grazerModel(); m.scale.setScalar(.8); s.add(m); return m; });
  const wy = [0,1,2].map(() => { const m = W.wyrmModel(); s.add(m); return m; });
  const dr = W.dragonModel(); dr.scale.setScalar(.6); s.add(dr); const boom = burst(s,'#ff9ae6'), boom2 = burst(s,'#ff7ad9');
  const shul = W.shulkerModel(); shul.position.set(-13.5,8,6.5); shul.scale.setScalar(.8); s.add(shul); const shl = W.shelllessModel(); shl.position.set(-13.5,8,6.5); shl.scale.setScalar(.8); s.add(shl);
  const fi = [0,1,2,3].map(() => { const m = W.firstModel(); m.scale.setScalar(.55); s.add(m); return m; });
  const ab = [0,1,2,3].map(() => { const m = W.endermanModel('#120e18','#c58cff',{stripe:'#2fa38f'}); m.scale.setScalar(.5); s.add(m); return m; });
  const sculk = []; for (let i=0;i<70;i++){ const a = r()*6.28, d = Math.sqrt(r())*5.5, x = Math.round(4 + Math.cos(a)*d), z = Math.round(16 + Math.sin(a)*d); const m = obx(s,x,-.47,z,1,.06,1, CL.sculk); r(); m.userData.k = r(); sculk.push(m); }
  for (let i=0;i<40;i++){ const a = r()*6.28, d = Math.sqrt(r())*7, x = Math.round(Math.cos(a)*d), z = Math.round(Math.sin(a)*d); const m = obx(s,x,.53,z,1,.06,1, CL.sculk); r(); m.userData.k = 1 + r(); sculk.push(m); }
  const clouds = Array.from({length:40}, () => puff(s,(r()-.5)*40,12 + r()*2,(r()-.5)*40,3+r()*4,.6,3+r()*4,'#d78fcf',.16));
  // three gauges at the back: how strong each sphere is
  const GA = [['#2fa38f','Sphere 1 · The Origin'],['#7b4f8c','Sphere 2 · The Corruption'],['#e07fc2','Sphere 3 · The Domain']].map(([c,t],i) => { const g = grp(s,-22 + i*2.4,-4,-12); obx(g,0,-.1,0,1.8,.2,1.8,'#2a2238'); const b = obx(g,0,0,0,1.4,1,1.4,c,{glow:1}); return {b, t, g}; });
  const DAY = [[0,0],[9,6],[13,6.004],[17,7],[25,9],[36,12],[40,13],[44,15],[52,15.6],[62,18]];
  const day = t => { for (let i=1;i<DAY.length;i++){ const [a,da] = DAY[i-1], [b,db] = DAY[i]; if (t <= b) return da + (db-da)*(t-a)/(b-a); } return 18; };
  const D = 6, R = 15;
  const hud = {t:'', hud:true};
  const L = [hud, {t:'', p:V3()}, {t:'', p:V3()}, {t:'', p:V3()}, ...GA.map(x => ({t:x.t, p:V3()})), {t:'', p:V3()}, {t:'', p:V3()}];
  return {scene:s, labels:L, cam:{fov:48},
    film:{dur:62, steps:[
      [0,'Day 0: a living domain. Sphere 3 runs it: Grazers under the breath, Wyrms, coral, open Breathblooms. The First keep out.'],
      [4,'Density reads the domain’s age: 2 Grazers around you at first, half a Grazer more each day; Wyrms 1, a quarter more a day.'],
      [7,'Day 5: the domain is old enough. Two Wyrms sharing a big pith tree lay an egg on its perch.'],
      [9,'Day 6: the dragon is killed. Every creature of Sphere 3 is Destabilised and starts its grace.'],
      [11,'Blooms shut on their next check. The storm goes, and the life value (haze, ambience, spawns) fades to nothing over 3 days. Grazers have 5 minutes: then they die.'],
      [15,'Wyrms have a day. Then they fall from the sky.'],
      [18,'Two days after the kill the coral starts to bleach at the Eyrie, and the bleaching reaches the edge a day later.'],
      [25,'Day 9, three days dead: the First begin to come in. One colonist around you at first, one more each day up to 4, and 16 in the whole domain.'],
      [30,'They green the stone as they walk: 4% of steps leave sculk. Sphere 1 has reached the old boundary.'],
      [37,'Day 13, seven days dead: shulkers shed their shells and become Shellless Shulkers. Sphere 2 lives on in both worlds.'],
      [41,'Day 15: four End Crystals on the pillars and the Heart on the perch’s post. The dragon is resummoned.'],
      [45,'Colonists caught inside become Aberrant Endermen, and their kin hunt them.'],
      [49,'The sculk recedes one face at a time, bleached coral slowly wakes, blooms open, Grazers return at the fresh-domain count. The clock starts again.']],
      cam(t){ return {p:kf([[0,34,28,42],[9,30,24,38],[17,14,22,46],[25,-10,22,46],[36,-34,20,32],[40,-38,22,22],[45,-12,24,44],[62,34,28,42]],t), t:kf([[0,2,3,2],[9,2,5,0],[17,8,2,0],[25,4,0,10],[36,-10,4,7],[40,-10,5,4],[45,2,2,8],[62,2,3,2]],t)}; }},
    update(T){
      const t = this.ft, d = day(t), dead = d >= D && d < R, since = dead ? d - D : 0, after = d >= R ? d - R : 0;
      hud.t = `Day ${d < 6.1 && d > 5.99 ? d.toFixed(3) : d.toFixed(1)} · ${d < D ? 'living domain' : d < R ? `dead for ${since.toFixed(1)} days` : `resummoned ${after.toFixed(1)} days ago`}`;
      // the dragon
      const dk = seg(t,9,10.5); dr.visible = d < D + .002 || d >= R; const a = T*.4;
      if (d < D) { dr.position.set(Math.cos(a)*10, 14, Math.sin(a)*10); dr.lookAt(Math.cos(a+.2)*10, 14, Math.sin(a+.2)*10); }
      else if (d >= R) { const u = seg(t,41,44); dr.position.set(Math.cos(a)*10*u, 4 + u*10, Math.sin(a)*10*u); dr.lookAt(Math.cos(a+.2)*10, dr.position.y, Math.sin(a+.2)*10); }
      dr.userData.anim && dr.userData.anim(T); if (t > 9 && t < 10.5) { dr.visible = true; dr.position.set(2, 14 - dk*10, 0); dr.rotation.z = dk*1.2; }
      showBurst(boom, V3(2,4,0), (t-10.2)/1.2); showBurst(boom2, V3(0,5,0), (t-41.5)/1.2);
      cry.forEach((c,i) => { c.visible = d < D || t > 41 + i*.5; c.rotation.set(T,T*1.3,0); }); heart.visible = t > 41 && d >= R; heart.rotation.y = T;
      // Grazers: count by age, then the 5-minute grace, then the fresh count again
      const gc = d < D ? Math.min(8, Math.floor(2 + .5*d)) : d < R ? (t < 12.5 ? 5 : 0) : 2;
      gz.forEach((g,i) => { g.visible = i < Math.min(6,gc); const sick = dead && t < 12.5 ? seg(t,10.5,12.5) : 0; const q = T*.2 + i*1.05; g.position.set(Math.cos(q)*(8+i%3*3), 8 + Math.sin(T*.7+i)*.4 - sick*5, Math.sin(q)*(8+i%3*3)); g.rotation.y = -q; g.rotation.z = Math.sin(T*30)*.08*sick; g.userData.anim(T*(1-sick*.8)); });
      // Wyrms: a day's grace, then they fall
      const wc = d < D ? Math.min(3, Math.floor(1 + .25*d)) : d < D + 1 ? 3 : d >= R ? 1 : 0;
      const fall = dead ? seg(t,15.5,17) : 0;
      wy.forEach((w,i) => { w.visible = i < wc || (dead && t < 17 && i < 3); const q = T*.35*(i%2?1:-1) + i*2; w.position.set(15 + Math.cos(q)*5, 10 + i - fall*fall*14, -6 + Math.sin(q)*5); w.lookAt(15 + Math.cos(q+.2*(i%2?1:-1))*5, w.position.y, -6 + Math.sin(q+.2*(i%2?1:-1))*5); w.userData.anim(T); });
      egg.visible = d >= 5 && d < D + 1; egg.rotation.y = T*.5;
      clouds.forEach((c,i) => { c.visible = d < D + .002 || d >= R + .3; c.position.x += .01; if (c.position.x > 20) c.position.x = -20; });
      blooms.forEach((b,i) => b.userData.set(d < D || d >= R + .2 ? .9 + Math.sin(T*1.4+i)*.1 : 0));
      // coral: bleach starts at the Eyrie 2 days after the kill and reaches the edge a day later; regrows slowly after
      coral.forEach(c => { const reach = (since - 2)*22, b = dead ? (c.d < reach ? 1 : 0) : 0; const wake = d >= R ? (hn(c.d,1,3) < (after/3.5) ? 1 : 0) : 0, k = Math.max(0, b - wake) || (d >= R ? 1 - wake : 0);
        setBlk(c.m, k > .5 ? CL.coralB : CL.coral); c.tip.material.color.set(k > .5 ? CL.bleach : CL.coralG); c.tip.visible = k <= .5; });
      // the First: colonists from day 3 after the kill; Aberrant if caught by the resummon
      const nf = dead && since >= 3 ? Math.min(4, Math.floor(1 + (since - 3))) : 0;
      fi.forEach((f,i) => { f.visible = i < nf && d < R + .05; const q = T*.15 + i*1.6; f.position.set(4 + Math.cos(q)*3.5, -.5, 16 + Math.sin(q)*3.5); f.rotation.y = -q; f.userData.anim && f.userData.anim(T); });
      ab.forEach((e,i) => { e.visible = d >= R + .05 && i < 4 && t < 52; const q = T*.6 + i*1.6; e.position.set(4 + Math.cos(q)*3.5, -.5, 16 + Math.sin(q)*3.5); e.rotation.y = -q; e.userData.anim && e.userData.anim(T); });
      sculk.forEach(m => { const grow = dead ? Math.max(0, since - 3)/3 : 0, rec = d >= R ? Math.max(0, 1.2 - after*.6) : 0; m.visible = d >= R ? m.userData.k < rec : m.userData.k < grow; });
      // shulkers shed after 7 days
      const shed = dead && since >= 7; shul.visible = !shed && d < R; shl.visible = shed || d >= R; shul.userData.anim && shul.userData.anim(T); shl.userData.anim && shl.userData.anim(T);
      // gauges
      const s3 = d < D ? .55 + Math.min(.45, d*.07) : d < R ? Math.max(.05, .9 - since*.35) : .3 + after*.12;
      const s1 = dead ? Math.min(1, Math.max(.05, (since - 2.5)*.25)) : d >= R ? Math.max(.08, .7 - after*.3) : .08;
      const s2 = .45 + (dead ? .3 : 0) - (d >= R ? .15 : 0);
      [s1, s2, s3].forEach((v,i) => { const b = GA[i].b; b.scale.y = v*8; b.position.y = v*4; L[4+i].hide = true; });
      const bar = v => '▮'.repeat(Math.max(1, Math.round(v*6))) + '▯'.repeat(6 - Math.max(1, Math.round(v*6)));
      hud.t += `  ·  Origin ${bar(s1)}  Corruption ${bar(s2)}  Domain ${bar(Math.min(1,s3))}`;
      L[1].hide = !(d >= 4.8 && d < D + 1); L[1].t = 'Wyrm egg on the perch'; L[1].p.set(15,16.6,-6);
      L[2].hide = !(nf > 0 || (d >= R && t < 52)); L[2].t = d >= R ? 'Aberrant Endermen' : `Colonists: ${nf}`; L[2].p.set(4,4,16);
      L[3].hide = !(dead && since > 1.8 && since < 4); L[3].t = 'Coral bleaching outward'; L[3].p.set(6,3,-2);
      L[7].hide = !(t > 36 && t < 44); L[7].t = shed ? 'Shellless Shulker' : 'Shulker, 7 days of grace'; L[7].p.set(-13.5,11,6.5);
      L[8].hide = !(t > 9.5 && t < 17); L[8].t = t < 13 ? 'Grazers: 5 minutes' : 'Wyrms: one day'; L[8].p.copy(t < 13 ? gz[0].position : wy[0].position).add(V3(0,2.2,0));
    }};
};

// ---------- Ecology: the census, by the domain's age (slider) ----------
SC.living_census = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:26, y0:-4, h:24, n:140, seed:131, biome:'chorus_grove'});
  const vb = new VB(), r = rng(132); island(vb,0,0,0,12,(x,z,n) => n < .25 ? CL.moss : C.es,133); vb.build(s);
  voidSea(s, -16, 120, 120, 0, 0, 'portal', 134);
  const tree = candelabra(s,-2,.5,-2,{h:16}).G; for (let i=0;i<10;i++){ const a = r()*6.28, d = 4 + r()*7; chorusPlant(s, Math.cos(a)*d, .5, Math.sin(a)*d, .45 + r()*.3); }
  const egg = wyrmEgg(s, -2, 15.3, -1); const eggG = obx(s,-2,15.35,-.73,.18,.18,.05,'#d86bf0',{glow:1});
  const elder = mob('elder-wyrm', 1); s.add(elder);
  const hat = [0,1].map(() => { const m = W.wyrmModel(); m.scale.setScalar(.4); s.add(m); return m; });
  const gz = Array.from({length:8}, () => { const m = W.grazerModel(); m.scale.setScalar(.75); s.add(m); return m; });
  const wy = Array.from({length:4}, () => { const m = W.wyrmModel(); s.add(m); return m; });
  const ring1 = ring(s, 24, '#e07fc2', .35, 1), ring2 = ring(s, 8, '#e07fc2', .25, 1);
  const st = {d:0}; const hud = {t:'', hud:true};
  const L = [hud, {t:'', p:V3(-2,16.6,-1)}, {t:'', p:V3()}, {t:'Grazers counted within 48 blocks', p:V3(0,1.6,24)}, {t:'none spawn nearer than a third', p:V3(0,1.6,8)}, {t:'Day 10: an Elder Wyrm can appear', p:V3()}];
  return {scene:s, labels:L, cam:{target:V3(0,5,0), dist:62, el:.55, az:.6, min:16, max:120},
    act(a, v){ if (a === 'age') st.d = +v; },
    update(T){
      const d = st.d, g = Math.min(8, Math.floor(2 + .5*d)), w = Math.min(4, Math.floor(1 + .25*d));
      gz.forEach((m,i) => { m.visible = i < g; const q = T*.15 + i*.78, R = 10 + (i%3)*3; m.position.set(Math.cos(q)*R, 6 + (i%2)*2 + Math.sin(T*.8+i)*.3, Math.sin(q)*R); m.rotation.y = -q; m.userData.anim(T+i); });
      wy.forEach((m,i) => { m.visible = i < w; const q = T*.35*(i%2?1:-1) + i*1.6, R = 5 + i; m.position.set(-1.5 + Math.cos(q)*R, 11 + i*1.5, -1.5 + Math.sin(q)*R); m.lookAt(-1.5 + Math.cos(q+.2*(i%2?1:-1))*R, m.position.y, -1.5 + Math.sin(q+.2*(i%2?1:-1))*R); m.userData.anim(T); });
      egg.visible = eggG.visible = d >= 5 && d < 6; eggG.scale.setScalar(.8 + Math.sin(T*3)*.2);
      hat.forEach((m,i) => { m.visible = d >= 6 && d < 7; const q = T*.8 + i*3; m.position.set(-1.5 + Math.cos(q)*1.6, 4 + i*3, -1.5 + Math.sin(q)*1.6); m.lookAt(-1.5 + Math.cos(q+.3)*1.6, m.position.y, -1.5 + Math.sin(q+.3)*1.6); m.userData.anim(T); });
      hud.t = `Day ${d} of a living domain · ${g} Grazers, ${w} Wyrm${w>1?'s':''} around you`;
      L[1].hide = !(d >= 5 && d < 7); L[1].t = d < 6 ? 'Day 5: an egg on the perch (two Wyrms share the tree)' : 'Hatchlings coil round the tree for a day';
      L[2].hide = d < 12; L[2].t = d >= 12 && g >= 8 ? 'The oldest domains: 8 Grazers, 4 Wyrms' : ''; L[2].p.set(0,22,0);
      elder.visible = d >= 10; const eq = T*.08; elder.position.set(Math.cos(eq)*18, 20 + Math.sin(T*.4)*.6, Math.sin(eq)*18); face(elder, elder.position, V3(Math.cos(eq+.1)*18, elder.position.y, Math.sin(eq+.1)*18)); elder.userData.set('glide', T);
      L[5].hide = d < 10; L[5].p.copy(elder.position).add(V3(0,3.5,0));
    }};
};

// ---------- Ecology: the ethereal rule (film) ----------
SC.living_ethereal = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:40, y0:-4, h:24, n:140, seed:141, biome:'end_wastes'});
  const pools = [[-14,-3],[8,4],[27,2]], inPool = (x,z) => pools.some(([a,b]) => Math.hypot(x-a,z-b) < 2.3);
  const vb = new VB(); [[-14,0,9,142],[6,2,8,143],[26,-1,9,144]].forEach(([cx,cz,rr,sd]) => island(vb,cx,0,cz,rr,(x,z) => inPool(cx+x,cz+z) ? null : C.es,sd));
  const tp = []; pools.forEach(([x,z]) => { for (let dx=-2;dx<=2;dx++) for (let dz=-2;dz<=2;dz++) if (Math.hypot(dx,dz) < 2.3) tp.push([x+dx,0,z+dz]); });
  vb.build(s); tears(s, tp, '#0e2a3a'); voidSea(s, -14, 160, 120, 6, 0, 'portal', 145);
  const R = 14, IN = R/4;
  const pl = person(); s.add(pl); const lead = new TH.Line(new TH.BufferGeometry().setFromPoints([V3(),V3()]), new TH.LineBasicMaterial({color:'#8a5a34'})); s.add(lead);
  const pet = W.grazerModel(); pet.scale.setScalar(.6); s.add(pet);
  const spots = [];
  const add = (m, p, kind) => { m.position.copy(p); s.add(m); spots.push({m, p:p.clone(), kind, k:0}); return m; };
  pools.forEach(([x,z],i) => { add(W.tearFrogModel(i ? '#a8a6bc' : '#7a4fd0'), V3(x-2.6,.5,z), 'frog'); add(W.tearFrogModel(i ? '#a8a6bc' : '#7a4fd0'), V3(x+2.4,.5,z+1), 'frog'); });
  [[-20,-14,6],[-8,-14,-7],[0,-14,9],[12,-14,-8],[20,-14,8],[32,-14,-6],[38,-14,5]].forEach(([x,y,z]) => add(W.drifterModel(), V3(x,y,z), 'drift'));
  add(W.tearCubeModel(.8), V3(9,.5,5), 'cube');
  const named = spots[0]; named.named = true;
  const rg = ring(s, R, '#ffd27a', .45, .7), rgi = ring(s, IN, '#ffd27a', .25, .7);
  const hud = {t:'', hud:true};
  const L = [hud, {t:'Named frog: kept', p:V3()}, {t:'Leashed Grazer: kept', p:V3()}, {t:'Spawn range', p:V3()}];
  const px = t => -20 + Math.max(0, Math.min(1, (t-1)/22))*56;
  return {scene:s, labels:L, cam:{fov:50},
    film:{dur:30, steps:[
      [0,'The ethereal rule: no ambient End creature is saved. Each player carries their own little world of life with them.'],
      [3,'Within the spawn range (48 blocks for Drifters and frogs) creatures fade in, never nearer than a quarter of it, up to the cap.'],
      [9,'Walk on and they fade out behind you. Nothing waits in an unloaded chunk; nothing piles up while you are away.'],
      [15,'Numbers come from the world’s state at spawn time: a domain’s age, whether it lives, which biome.'],
      [20,'What you keep stays: a leashed Grazer, a tamed Drifter, a named or bred frog, Brewers, Liths, the First and Crawlers in a hive.']],
      cam(t){ const x = px(t); return {p:V3(x - 4, 26, 30), t:V3(x + 3, -2, 0)}; }},
    update(T, dt){
      const t = this.ft, x = px(t), walking = t > 1 && t < 23; pl.position.set(x, .5, 0); pl.rotation.y = Math.PI/2; pl.userData.walk(T, walking);
      rg.position.set(x, .7, 0); rgi.position.set(x, .7, 0);
      pet.position.set(x - 3.5, 4 + Math.sin(T)*.3, -1.5); pet.rotation.y = Math.PI/2; pet.userData.anim(T); pet.visible = t > 19;
      lead.visible = pet.visible; const la = lead.geometry.attributes.position.array; la.set([x+.3,1.6,0, pet.position.x, pet.position.y-.6, pet.position.z]); lead.geometry.attributes.position.needsUpdate = true;
      let n = 0;
      spots.forEach(sp => { const dd = Math.hypot(sp.p.x - x, sp.p.z), want = dd < R && (sp.k > .01 || dd > IN) ? 1 : 0, keep = sp.named && sp.k > .5;
        const goal = keep ? 1 : want; sp.k += Math.sign(goal - sp.k)*Math.min(Math.abs(goal - sp.k), 1.6*(dt || .016)); fadeIn(sp.m, sp.k);
        if (sp.kind === 'drift'){ sp.m.position.x = sp.p.x + Math.sin(T*.4 + sp.p.z)*1.5; sp.m.userData.anim(T); if (sp.k > .5) n++; } else sp.m.userData.anim && sp.m.userData.anim(T); });
      hud.t = `Drifters around you: ${n} (cap 6)`;
      L[1].hide = !(named.k > .5 && Math.abs(named.p.x - x) > 10); L[1].p.copy(named.p).add(V3(0,2,0));
      L[2].hide = !pet.visible; L[2].p.copy(pet.position).add(V3(0,2.2,0));
      L[3].p.set(x, 1, R); L[3].t = 'Spawn range';
    }};
};

// ---------- Ecology: the food web, animated (picker) ----------
SC.living_web = () => {
  const s = new TH.Scene(); lights(s,.85,.8); atmos(s,{R:30, y0:-6, h:16, n:120, seed:151});
  const N = {
    dragon:['dragon-head','Eyrie Dragon',0,0], breath:['breath','Breath clouds',7,-3], grazer:['breath-gel','Breath Grazers',13,-7], bloom:['breathbloom','Breathblooms',5,6],
    coral:['coral-fan','Domain Coral',14,1], dust:['coral-dust','Coral Dust',19,6], bleach:['bleached-fan','Bleached coral',20,-3], meal:['bone-meal','Bone Meal',24,-8],
    wyrm:['phantom-membrane','Wyrms (membrane)',-4,-8], chorus:['chorus','Chorus',-7,4], litter:['chorus-litter','Chorus Litter',-13,9], bale:['chorus-bale','Chorus Bale',-19,6],
    planks:['chorus-planks','Chorus Planks',-23,0], hive:['chorus-hive','Crawlers, hives',-13,-1], stab:['stabilised-chorus','Stabilised Chorus',-19,-7],
    pod:['tendril-pod','Tendril Pods',-12,-14], drifter:['void-tears','Void Drifters',-19,-17], frog:['froglight-violet','Tear Frogs',-6,-19], cube:['tear-cube','Tear Cubes',1,-22], light:['froglight-teal','Void Froglights',-11,-23],
    sac:['crawler-sac','Crawler Sacs',6,-15], string:['string','String',11,-20], xp:['mote','Stray XP',16,-13], first:['first-liquid','Gatherer, well',22,-17],
    drift:['drift-crystal','Drift fields',8,12], bud:['shelf-bud','Shelf buds',14,15], susp:['suspended-stone','Suspended stone',20,13], heart:['dragon-heart','Placed Heart',0,13], hoard:['hoard-crystal','Hoard Crystal',4,19]};
  const E = [
    ['dragon','breath','breathes','breath'],['breath','grazer','feeds','breath'],['grazer','breath','exhales more','breath'],['breath','coral','grows','breath'],['coral','dust','fan crafts','breath'],
    ['coral','bleach','domain dies','breath'],['bleach','meal','grinds to 3','breath'],['dragon','bloom','keeps open','breath'],['grazer','bloom','eats (shut a day)','breath'],['wyrm','coral','membrane: 3 more','breath'],['breath','wyrm','feeds','breath'],
    ['chorus','litter','drops','chorus'],['litter','bale','9 press','chorus'],['bale','planks','4 planks','chorus'],['hive','chorus','tend and grow','chorus'],['hive','stab','settle, lowest first','chorus'],['hive','litter','feeds drop','chorus'],['wyrm','chorus','eggs on pith trees','chorus'],
    ['pod','drifter','lures, breeds','pools'],['pod','frog','breeds','pools'],['cube','frog','small ones eaten','pools'],['drifter','frog','small ones eaten','pools'],['frog','light','leaves','pools'],['sac','frog','hatchlings eaten','pools'],
    ['sac','string','hatches Seam Crawlers','xp'],['dragon','xp','trails','xp'],['bloom','xp','condenses, holds','xp'],['xp','first','carried to the well','xp'],
    ['drift','bud','grows','shelf'],['bud','susp','crystal makes 8','shelf'],['heart','drift','powers 3 placed','shelf'],['heart','bloom','keeps open','shelf'],['hoard','drift','30 XP, four times','shelf']];
  const nodes = {}; for (const [k,[ic,name,x,z]] of Object.entries(N)){ const g = grp(s,x,0,z); obx(g,0,-.15,0,2.4,.3,2.4,'#2a1d3b'); const m = itemModel(ic,.13); m.position.y = 1.3; g.add(m); g.userData.m = m; nodes[k] = {g, name, p:V3(x,1.2,z), m}; }
  const edges = E.map(([a,b,v,ch]) => { const A = nodes[a].p, B = nodes[b].p, dir = B.clone().sub(A).normalize(); const a2 = A.clone().add(dir.clone().multiplyScalar(1.4)), b2 = B.clone().sub(dir.clone().multiplyScalar(1.4)); const m = W.beamMesh(s,'#c58cff',.07); W.beamBetween(m, a2, b2);
    const head = obx(s,0,0,0,.35,.35,.35,'#c58cff',{glow:1}); head.position.copy(b2); const pul = [0,1,2].map(() => obx(s,0,0,0,.28,.28,.28,'#ffd27a',{glow:1})); return {a,b,v,ch,a2,b2,m,head,pul}; });
    const CH = {all:['Everything',null, V3(0,0,-3), 62], breath:['Breath and coral','breath',V3(11,0,-1),38], chorus:['Chorus and wood','chorus',V3(-14,0,1),36], pools:['Void pools','pools',V3(-8,0,-18),32], shelf:['Crystal and gravity','shelf',V3(9,0,11),30], xp:['XP and string','xp',V3(12,0,-13),30]};
  const defs = {}; for (const [k,[name,ch,c,dd]] of Object.entries(CH)) defs[k] = {name, cam:{t:c, d:dd, el:.9}, build(){}, ch};
  const NL = 40, S = pickScene(s, defs, 'all', NL);
  S.cam = {target:V3(0,0,-3), dist:62, el:.9, az:.3, min:14, max:120};
  S.update = function(T){
    const ch = defs[S.key] ? defs[S.key].ch : null; let li = 0;
    const on = new Set();
    edges.forEach((e,i) => { const hot = !ch || e.ch === ch; e.m.material.opacity = hot ? .85 : .08; e.head.visible = hot; if (hot){ on.add(e.a); on.add(e.b); }
      e.pul.forEach((p,j) => { p.visible = hot; const u = ((T*.35 + j/3 + i*.13) % 1); p.position.lerpVectors(e.a2, e.b2, u); });
      if (hot && ch && li < NL){ const l = S.labels[li++]; l.hide = false; l.t = e.v; l.p.lerpVectors(e.a2, e.b2, .5).add(V3(0,.6,0)); } });
    for (const [k,n] of Object.entries(nodes)){ const hot = on.has(k); n.m.visible = hot || !ch; n.g.scale.setScalar(hot && ch ? 1.15 : 1); n.m.rotation.y = Math.sin(T*.8 + n.p.x)*.4;
      if ((hot || !ch) && li < NL){ const l = S.labels[li++]; l.hide = false; l.t = n.name; l.p.copy(n.p).add(V3(0,1.6,0)); } }
    for (; li < NL; li++) S.labels[li].hide = true;
  };
  Object.defineProperty(S, 'film', {get:() => null});
  return S;
};

// ---------- Ecology: Destabilised fates (picker, each loops) ----------
SC.living_fates = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:16, y0:-4, h:18, n:110, seed:161});
  const base = new VB(); island(base,0,0,0,6.5,C.es,162); base.build(s); voidSea(s,-14,100,100,0,0,'portal',163);
  const GREY = '#77737e';
  const greyAll = (g, k) => g.traverse(o => { if (o.isMesh && o.material && o.material.userData.base){ if (!o.userData.own){ o.material = o.material.clone(); o.material.userData.base = o.material.color.clone(); o.userData.own = 1; } o.material.color.copy(o.material.userData.base).lerp(new TH.Color(GREY), k); } });
  const defs = {
    grazer:{name:'Grazers: 5 minutes, then die', cam:{t:V3(0,4,0), d:26, el:.25}, build(g){ this.m = W.grazerModel(); g.add(this.m); this.b = burst(g,'#d6d2dc'); },
      upd(T,L){ const u = (T % 9)/9, sick = seg(u,.2,.55), die = seg(u,.6,.8); this.m.visible = u < .8; this.m.position.set(Math.sin(T*.5)*2, 6 - sick*2 - die*4, 0); this.m.rotation.y = T*.3; this.m.rotation.z = Math.sin(T*28)*.1*sick; greyAll(this.m, sick); this.m.userData.anim(T*(1-sick*.8));
        showBurst(this.b, V3(0,1.5,0), (u-.78)/.15); lab(L,0, u < .2 ? 'A Grazer, living domain' : u < .8 ? `Destabilised: ${Math.max(0, Math.round((1 - (u-.2)/.6)*300))} s of grace left` : 'Dead',0,9,0); }},
    wyrm:{name:'Wyrms: a day, then fall', cam:{t:V3(0,5,0), d:30, el:.3}, build(g){ this.m = W.wyrmModel(); this.m.scale.setScalar(1.2); g.add(this.m); this.b = burst(g,'#ffffff'); },
      upd(T,L){ const u = (T % 8)/8, f = seg(u,.45,.7), a = T*.6; this.m.visible = u < .85; const p = V3(Math.cos(a)*5*(1-f), 9 - f*f*8.5, Math.sin(a)*5*(1-f)); this.m.position.copy(p); this.m.lookAt(Math.cos(a+.2)*5, p.y - f*3, Math.sin(a+.2)*5); greyAll(this.m, seg(u,.1,.45)); this.m.userData.anim(T*(1-f));
        showBurst(this.b, V3(0,1,0), (u-.7)/.15); lab(L,0, u < .45 ? 'Destabilised Wyrm: a day of grace' : u < .72 ? 'It falls from the sky' : 'Its drops lie where it hit',0,12,0); }},
    ingestor:{name:'Ingestors: 2 days, then shrink', cam:{t:V3(0,3,0), d:20}, build(g){ this.m = W.brewerModel(); g.add(this.m); this.p = burst(g,'#c050f0'); },
      upd(T,L){ const u = (T % 8)/8, k = seg(u,.35,.65); this.m.scale.setScalar(2.4 - k*1.4); this.m.position.y = .5; this.m.rotation.y = T*.2; this.m.userData.anim && this.m.userData.anim(T); showBurst(this.p, V3(0,2,0), (u-.35)/.3);
        lab(L,0, k < .5 ? 'An Ingestor, grown on 16 bottles of breath' : 'Shrunk back into an End Brewer: a kept one too, reduced, not lost',0,7.5 - k*3,0); }},
    shulker:{name:'Shulkers: 7 days, then shed', cam:{t:V3(0,2,0), d:16}, build(g){ const vb = new VB(); for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++) vb.add(x,.5,z,(x+z)%2 ? C.pur : C.pur2); vb.build(g); this.sh = W.shulkerModel(); this.sh.position.y = 1; g.add(this.sh); this.sl = W.shelllessModel(); this.sl.position.y = 1; g.add(this.sl);
        this.bits = Array.from({length:8}, (_,i) => obx(g,0,0,0,.4,.15,.4,'#8f638f')); },
      upd(T,L){ const u = (T % 8)/8, c = seg(u,.4,.5); this.sh.visible = u < .45; this.sl.visible = u >= .45; this.sh.userData.anim && this.sh.userData.anim(T); this.sl.userData.anim && this.sl.userData.anim(T);
        this.bits.forEach((b,i) => { const a = i/8*6.28; b.visible = u > .45 && u < .9; const k = seg(u,.45,.8); b.position.set(Math.cos(a)*k*3, 1.5 + Math.sin(k*Math.PI)*2 - k*1.2, Math.sin(a)*k*3); b.rotation.set(k*5+i, k*3, 0); });
        lab(L,0, u < .45 ? 'A city shulker: 7 days of grace' : 'Its shell cracks off: a Shellless Shulker, which looks for a Lith’s pit',0,4,0); }},
    coral:{name:'Coral: bleaches outward', cam:{t:V3(-1,1,0), d:30, el:.6}, build(g){ const r = rng(164); this.c = []; for (let i=0;i<40;i++){ const a = r()*6.28, d = 1 + Math.sqrt(r())*4.6, x = Math.round(Math.cos(a)*d), z = Math.round(Math.sin(a)*d); const t = grp(g,x,.5,z); const m = blk(t,CL.coral,0,.5,0), tip = obx(t,0,.86,0,.1,.1,.1,CL.coralG,{glow:1}); this.c.push({m,tip,d:Math.hypot(x+6,z)}); }
        for (let y=1;y<=4;y++) bx(g,-6,y,0,1,1,1,C.obs); this.e = bx(g,-6,5.2,0,.8,.8,.8,'#ff7ad9',{glow:1}); },
      upd(T,L){ const u = (T % 10)/10, front = u < .3 ? -1 : (u-.3)/.5*12; this.e.visible = u < .1; this.c.forEach(c => { const k = c.d < front ? 1 : 0; setBlk(c.m, k ? CL.coralB : CL.coral); c.tip.material.color.set(k ? CL.bleach : CL.coralG); c.tip.visible = !k; });
        lab(L,0, u < .1 ? 'The dragon dies' : u < .3 ? 'Two days of nothing' : u < .8 ? 'Bleaching spreads from the Eyrie, reaching the edge in a day' : 'Bleached: no light, but grinds to bone meal',0,5,0); lab(L,1,'Toward the Eyrie',-6,6.6,0); }}
  };
  const S = pickScene(s, defs, 'grazer'); S.cam = {target:V3(0,4,0), dist:26, el:.25, az:.6, min:8, max:70};
  S.update = function(T){ if (S.key && defs[S.key].upd) defs[S.key].upd.call(defs[S.key], T, S.labels); };
  Object.defineProperty(S, 'film', {get:() => null});
  return S;
};

// ---------- Ecology: vanilla synergies (picker, each loops) ----------
SC.living_synergy = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:16, y0:-4, h:18, n:110, seed:171});
  const defs = {
    frog:{name:'Frog and cube', cam:{t:V3(0,1,0), d:14}, build(g){ const vb = new VB(); island(vb,0,0,0,6,(x,z,n,d) => d < 2.5 ? null : C.es,172); const tp = []; for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++) if (Math.hypot(x,z) < 2.5) tp.push([x,-.3,z]); vb.build(g); tears(g, tp);
        this.f = mob('tear-frog', 1.4); this.f.position.set(-3.6,.5,0); this.f.rotation.y = Math.PI/2; g.add(this.f); this.v = W.tearFrogModel('#6a8a3a'); this.v.position.set(3.6,.5,0); this.v.rotation.y = -Math.PI/2; g.add(this.v);
        this.c1 = mob('tear-cube', 1); g.add(this.c1); this.c2 = mob('tear-cube', 1); g.add(this.c2);
        this.l1 = blk(g,'violet_void_froglight',-3.6,1,2.2); this.l2 = blk(g,'pale_void_froglight',3.6,1,2.2); },
      upd(T,L){ const u = (T % 6)/6, eat = seg(u,.4,.5);
        [[this.c1,-1,this.l1],[this.c2,1,this.l2]].forEach(([c,sx,l]) => { c.visible = u < .48; c.position.set(sx*(1 - eat*1.6), .2 + Math.abs(Math.sin(T*3))*.5, 0); c.userData.set('idle', T); fadeIn(l, seg(u,.55,.7)); });
        this.f.userData.set(u > .38 && u < .5 ? 'tongue' : 'idle', u > .38 && u < .5 ? (u-.38)*4 : T); const tg = this.v.userData.tongue; tg.scale.z = u > .38 && u < .5 ? 1 + Math.sin((u-.38)/.12*Math.PI)*25 : 1; tg.position.z = .7 + (tg.scale.z-1)*.05;
        lab(L,0,'Tear Frog: violet froglight in the Grove',-3.6,2.4,0); lab(L,1,'A vanilla frog: the pale one',3.6,2,0); lab(L,2,'Small Tear Cubes',0,1.8,0); }},
    stick:{name:'Chorus Fruit on a Stick', cam:{t:V3(0,1,0), d:18}, build(g){ voidSea(g,0,80,80,0,0,'portal',173); this.d = W.drifterModel(); this.d.scale.setScalar(1.6); g.add(this.d); this.p = person(); g.add(this.p); this.st = bx(this.p,.5,1.3,.5,.08,.08,1.2,'#8a5a34'); this.fr = itemModel('chorus',.03); g.add(this.fr); this.tk = motes(g, 10, '#d8b8e8', V3(), .6, 1.2, .14); },
      upd(T,L){ const u = (T % 6)/6, boost = u > .35 && u < .65, x = -10 + ((T*2 + (boost ? 0 : 0)) % 20); const sp = boost ? 1.6 : 1; this.d.position.set(Math.sin(T*.4)*8*sp*.5, .3, Math.cos(T*.4)*4); this.d.rotation.y = T*.4 + Math.PI/2; this.d.userData.anim(T*sp);
        this.p.position.copy(this.d.position).add(V3(0,.9,0)); this.p.rotation.y = this.d.rotation.y; this.fr.position.copy(this.p.position).add(V3(Math.sin(this.p.rotation.y)*1.6,1.3,Math.cos(this.p.rotation.y)*1.6)); this.fr.rotation.y = T; this.tk(T, boost, this.d.position.clone().add(V3(0,.2,0)));
        lab(L,0, boost ? 'Urged on: a burst of speed (like a strider’s fungus)' : 'Steering a ridden Drifter over the tears', this.p.position.clone().add(V3(0,2.6,0))); }},
    cat:{name:'Cats and Wyrm-shadows', cam:{t:V3(0,3,0), d:30}, build(g){ const vb = new VB(); island(vb,0,0,0,10,C.es,174); vb.build(g); this.c = W.catModel(); this.c.position.set(0,.5,0); this.c.scale.setScalar(1.6); g.add(this.c); this.sh = W.shadowModel(); g.add(this.sh); ring(g, 7, '#ffd27a', .4, .6); this.p = person(); this.p.position.set(1.5,.5,1); g.add(this.p); },
      upd(T,L){ const a = T*.5, R = 11 + Math.sin(T*1.3)*1.2; this.sh.position.set(Math.cos(a)*R, 6 + Math.sin(T)*1.5, Math.sin(a)*R); this.sh.lookAt(Math.cos(a+.2)*R, this.sh.position.y, Math.sin(a+.2)*R); this.sh.userData.anim && this.sh.userData.anim(T); this.c.userData.anim(T);
        lab(L,0,'A tamed cat: no Wyrm-shadow appears within 32 blocks',0,2.4,0); lab(L,1,'Wyrm-shadow, kept to the edge',this.sh.position.clone().add(V3(0,1.5,0))); }},
    horn:{name:'Goat horn echo', cam:{t:V3(0,2,0), d:34}, build(g){ const vb = new VB(); island(vb,0,0,0,5,C.es,175); vb.build(g); voidSea(g,-14,120,120,0,0,'portal',176); this.p = person(); this.p.position.set(0,.5,0); g.add(this.p); this.h = bx(this.p,.35,1.6,.4,.15,.15,.5,'#c9b89a');
        this.rs = [0,1,2].map(i => { const m = ring(g, 1, i ? '#c58cff' : '#ffd27a', .6, 2); return m; }); },
      upd(T,L){ const u = (T % 7), k = [u, u - 1.4, u - 2.8 - .7]; this.rs.forEach((m,i) => { const q = k[i]; m.visible = q > 0 && q < 2.4; const R = i === 0 ? 1 + q*14 : 34 - q*12; m.scale.setScalar(Math.max(.1, R)); m.material.opacity = (i ? .45 : .7)*(1 - q/2.4); });
        lab(L,0, u < 1.4 ? 'A goat horn blown in the End' : u < 2.8 ? 'The void answers: an echo, lower and longer' : u < 4.6 ? 'A second, twice as late' : 'Blow it again',0,3.6,0); }},
    lead:{name:'Leads and feral Brewers', cam:{t:V3(0,1,0), d:20}, build(g){ const vb = new VB(); for (let x=-7;x<=7;x++) for (let z=-4;z<=4;z++) vb.add(x,0,z,(x+z)%2 ? C.pur : C.pur2); vb.build(g); this.b = W.brewerModel(); g.add(this.b); this.p = person(); g.add(this.p);
        this.ln = new TH.Line(new TH.BufferGeometry().setFromPoints([V3(),V3()]), new TH.LineBasicMaterial({color:'#8a5a34'})); g.add(this.ln); },
      upd(T,L){ const u = (T % 8)/8, led = u > .45; const px = -6 + Math.min(1, u/.45)*7; this.p.position.set(led ? 1 - (u-.45)*8 : px, .5, 0); this.p.rotation.y = led ? -Math.PI/2 : Math.PI/2; this.p.userData.walk(T, true);
        const bxp = led ? this.p.position.x + 2.4 : Math.min(6, px + 4 + (u < .45 ? u*4 : 0)); this.b.position.set(bxp, .5, Math.sin(T*3)*(led ? 0 : .3)); this.b.userData.anim && this.b.userData.anim(T);
        this.ln.visible = led; const a = this.ln.geometry.attributes.position.array; a.set([this.p.position.x+.3,1.4,0, this.b.position.x,1.2,0]); this.ln.geometry.attributes.position.needsUpdate = true;
        lab(L,0, led ? 'On a lead it calms and follows, like a llama' : 'A feral Brewer runs from anyone within 8 blocks', this.b.position.clone().add(V3(0,2.6,0))); }}
  };
  const S = pickScene(s, defs, 'frog'); S.cam = {target:V3(0,1,0), dist:14, el:.35, az:.6, min:6, max:60};
  S.update = function(T){ if (S.key && defs[S.key].upd) defs[S.key].upd.call(defs[S.key], T, S.labels); };
  Object.defineProperty(S, 'film', {get:() => null});
  return S;
};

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
// A Pith stalk (ChorusTreeFeature.fork): one wide, knees at its foot, stubs two blocks out, a tall chorus crown.
function pithStalk(g, x, y, z, o={}){
  const H = o.h || 13, G = grp(g, x, y, z), P = {trunk:[], knees:[], stubs:[], joints:[], chorus:[], vines:[]};
  const add = (k, dx, dy, dz, c, op) => { const m = obx(G, dx, dy, dz, 1, 1, 1, c, op); m.userData.y = dy; P[k].push(m); return m; };
  for (let dy=0; dy<H; dy++) add('trunk', 0, dy, 0, CL.pith);
  for (const [dx,dz] of [[1,0],[0,-1]]) add('knees', dx, 0, dz, CL.pith);
  const tip = (dx, dy, dz, s) => { add('joints', dx, dy, dz, CL.joint); const c = chorusPlant(G, dx, dy + .5, dz, s); c.userData.y = dy + 1; P.chorus.push(c); };
  for (const [ax,az,dy] of (o.stubs || [[-1,0,H-5],[0,1,H-3]])){ add('stubs', ax, dy, az, CL.pith); add('stubs', ax*2, dy, az*2, CL.pith); tip(ax*2, dy+1, az*2, .38); const v = blk(G, 'driftvine', ax*2, dy-1, az*2); v.userData.y = dy; P.vines.push(v); }
  tip(0, H, 0, .66);
  return {G, P, H};
}
SC.living_tree = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:22, y0:-4, h:30, n:150, seed:201, biome:'chorus_grove'});
  const vb = new VB(); island(vb,0,0,0,12,(x,z,n) => n < .16 ? CL.moss : C.es,202); vb.build(s); voidSea(s,-16,130,130,0,0,'portal',203);
  const T1 = candelabra(s, -2, .5, 0, {h:19}), T2 = pithStalk(s, 7, .5, -4, {h:13}), T3 = pithStalk(s, 6, .5, 6, {h:11, stubs:[[1,0,7]]}), r = rng(204);
  const litter = Array.from({length:14}, () => { const a = r()*6.28, d = 3.5 + r()*4.5; r(); return blk(s, CL.litter, -2 + Math.round(Math.cos(a)*d), 1, Math.round(Math.sin(a)*d)); });
  const sprouts = [[5,5],[6,5],[5,6],[6,6]].map(([x,z]) => { const m = sprout(s, x, 0, z); return m; }); const sMoss = [[5,5],[6,5],[5,6],[6,6]].map(([x,z]) => obx(s, x, .52, z, 1, .06, 1, CL.moss));
  const egg = wyrmEgg(s, -2, .5 + T1.H - 1.1, 1); const eggG = obx(s, -2, .5 + T1.H - 1.05, 1.27, .18, .18, .05, '#d86bf0', {glow:1});
  const wy = mob('wyrm', .9); s.add(wy);
  const pl = person(); s.add(pl); const axe = bx(pl,.45,1.2,.35,.12,.7,.12,'#6b3d2a'); bx(axe,0,.3,.2,.1,.2,.5,'#9a9aa6');
  const plank = popItem(s,'chorus-planks', V3(-3,1.2,3), V3(-1.6,1.3,4.6), .05);
  const hud = {t:'', hud:true};
  const L = [hud, {t:'', p:V3()}, {t:'', p:V3()}, {t:'', p:V3()}, {t:'', p:V3()}];
  const rise = (arr, top) => arr.forEach(m => m.visible = m.userData.y <= top);
  return {scene:s, labels:L, cam:{fov:48},
    film:{dur:50, steps:[
      [0,'Pith trees grow only in the Chorus Grove’s pockets: one fixed roll per chunk, 12% near a nest falling to 5% at the domain’s edge. Every chorus type grows two shapes.'],
      [3,'The great one is the Pith candelabra. A 3×3 trunk of Chorus Pith, flared one block wider at its foot, rises 16 to 22 blocks to the top of its centre leader.'],
      [10,'Up the middle runs a 5-block geode: an amethyst floor with a cluster on it, a hollow, an amethyst roof. Each Pith block walling the hollow is Budding Amethyst 15% of the time, and one always is, so it shows on the trunk’s face.'],
      [17,'At the top the trunk splits: two or three legs reach out to 3 blocks and turn upward, each shorter than the centre. Every leader ends in a Pith Joint with chorus on it, branching no more than 3 sideways.'],
      [23,'Driftvine hangs under the legs, roots lie out from the foot and 14 tries scatter litter round it. A short perch limb just under the top is where a Wyrm lays its egg.'],
      [30,'The small shape is the Pith stalk: one wide and 11 to 15 tall, with knees at its foot, a stub or two reaching 2 blocks out (so their chorus stands clear of the trunk) and a tall chorus crown.'],
      [37,'Four Grove Sprouts of one type in a square, bone mealed, grow a new tree of that type (four times in ten a stalk). Sprouts root only in Breath Moss.'],
      [43,'An axe strips the pith, and any Chorus Pith log makes 4 Chorus Planks.']],
      cam(t){ return {p:kf([[0,14,12,26],[3,12,10,22],[10,-1,5,10],[16,1,6,11],[17,12,22,22],[23,6,16,16],[29,8,20,22],[30,14,10,10],[36,18,12,14],[37,12,6,14],[43,1,5,13],[50,12,12,24]],t),
        t:kf([[0,0,4,0],[3,-2,5,0],[10,-2,3,1],[16,-2,3,1],[17,-2,15,0],[23,-2,10,0],[29,-2,17,1],[30,7,7,-4],[36,7,10,-4],[37,5.5,1,5.5],[43,-2.5,1.5,3.5],[50,0,8,0]],t)}; }},
    update(T, dt, LL, v){
      const t = this.ft, ty = -1 + seg(t,3,9.5)*(T1.TR + .5), cut = t > 10 && t < 17, P = T1.P;
      P.flare.forEach(m => m.visible = t > 3.5 && !(cut && m.position.z > 1.5)); rise(P.trunk, ty); rise(P.geode, ty); rise(P.buds, ty); rise(P.cluster, ty);
      P.front.forEach(m => { if (cut) m.visible = false; });
      P.cluster.forEach(c => c.scale.set(.45, .6*(.8 + Math.sin(T*2)*.15), .45));
      const ly = T1.TR - 1 + seg(t,17,21)*(T1.H - T1.TR + 2);
      rise(P.leader, t < 17 ? -1 : ly); rise(P.legs, t < 17 ? -1 : ly); rise(P.joints, t < 17 ? -1 : ly); P.chorus.forEach(c => c.visible = t > 17 && c.userData.y <= ly);
      P.vines.forEach((m,i) => m.visible = t > 23 + i*.3); P.roots.forEach((m,i) => m.visible = t > 23.5 + i*.3); P.perch.forEach(m => m.visible = t > 24);
      litter.forEach((m,i) => m.visible = t > 24 + i*.15);
      const sy = -1 + seg(t,30,33)*(T2.H + 1); rise(T2.P.trunk, sy); rise(T2.P.knees, t > 30 ? 9 : -1); rise(T2.P.stubs, sy); rise(T2.P.joints, sy); T2.P.chorus.forEach(c => c.visible = c.userData.y <= sy); T2.P.vines.forEach((m,i) => m.visible = t > 33.5 + i*.4);
      T2.G.visible = t > 29.5;
      egg.visible = eggG.visible = t > 26; eggG.scale.setScalar(.9 + Math.sin(T*2)*.15);
      wy.visible = t > 24 && t < 30; const a = T*.5; wy.position.set(-2 + Math.cos(a)*6, T1.H + 1.5, Math.sin(a)*6); face(wy, wy.position, V3(-2 + Math.cos(a+.2)*6, T1.H + 1.5, Math.sin(a+.2)*6)); wy.userData.set('swim', T);
      sprouts.forEach(m => { m.visible = t > 36.5; m.scale.setScalar(t > 40.5 ? Math.max(.001, 1 - seg(t,40.5,41.5)) : 1); }); sMoss.forEach(m => m.visible = t > 36.5);
      const pp = kf([[0,10,.5,9],[37,10,.5,9],[38.5,8,.5,7.6],[41,8,.5,7.6],[43,-3,.5,5.2],[50,-3,.5,5.2]],t); pl.position.copy(pp); pl.rotation.y = t < 41 ? -2.2 : t < 43 ? -Math.PI/2 - .3 : Math.PI; pl.userData.walk(T, (t>37&&t<38.5)||(t>41&&t<43)); pl.visible = t > 36.5;
      pl.children[5] && (pl.children[5].rotation.x = t > 39 && t < 40.5 ? -1 + Math.sin(T*10)*.4 : 0);
      axe.visible = t > 43; axe.rotation.x = t > 43.5 && t < 46 ? Math.sin(T*10)*.6 : 0; plank(seg(t,46,47.5), T);
      hud.t = t < 10 ? `Candelabra trunk: ${Math.max(0, Math.min(T1.TR, Math.floor(ty) + 1))} of ${T1.TR} rows (3×3)` : t < 17 ? 'Cut away: the geode inside' : t < 23 ? `Leaders: centre ${T1.H} tall, three side legs` : t < 30 ? 'Driftvine, roots, litter, a perch' : t < 37 ? `Pith stalk: ${T2.H} tall` : t < 43 ? 'Four sprouts in a square + bone meal' : 'Chorus Pith → 4 Chorus Planks';
      lab(LL,1, 'Budding Amethyst', V3(-2,4.7,1.6)); LL[1].hide = !cut;
      lab(LL,2, 'Amethyst cluster in the hollow', V3(-2,2.2,1.4)); LL[2].hide = !cut;
      lab(LL,3, 'Wyrm egg on the perch', V3(-2,T1.H + .8,1.4)); LL[3].hide = !(t > 26 && t < 30);
      lab(LL,4, t < 43 ? 'A 2×2 of Grove Sprouts on Breath Moss' : 'Chorus Planks', t < 43 ? V3(5.5,1.6,5.5) : V3(-1.6,2.4,4.6)); LL[4].hide = !(t > 36.5 && t < 41) && !(t > 46.5);
      const gy = -1 + seg(t,41,43)*(T3.H + 1); T3.G.visible = t > 41; rise(T3.P.trunk, gy); rise(T3.P.knees, gy); rise(T3.P.stubs, gy); rise(T3.P.joints, gy); T3.P.chorus.forEach(c => c.visible = c.userData.y <= gy); T3.P.vines.forEach(m => m.visible = t > 43);
    }};
};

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
      const c = (T*.3) % 1; cr.position.set(-1 + Math.sin(T*.3)*.3, 1.6 + Math.sin(c*6.28)*.2, -4.4); cr.userData.set('tend', T); cr.visible = t > 10.5 && t < 16;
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

SC.living_bloom = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:24, y0:-4, h:18, n:120, seed:231, biome:'chorus_grove'});
  const vb = new VB(); for (let x=-17;x<=17;x++) for (let z=-3;z<=5;z++){ vb.add(x,0,z, hn(x,z,2) < .2 ? CL.moss : (hn(x,z,1) > .5 ? C.es : C.es2)); vb.add(x,-1,z,C.es); if (hn(x,z,4) > .5) vb.add(x,-2,z,C.es2); }
  for (let y=1;y<=7;y++) vb.add(-19,y-1,0,C.obs); for (let x=-19;x<=-18;x++) for (let z=-1;z<=1;z++) vb.add(x,-1,z,C.es); vb.build(s);
  voidSea(s,-14,120,120,0,0,'portal',232);
  const eyr = bx(s,-19,6.8,0,.8,.8,.8,'#ff7ad9',{glow:1});
  const edge = new TH.Mesh(new TH.PlaneGeometry(14, 14), new TH.MeshBasicMaterial({color:'#e07fc2', transparent:true, opacity:.1, side:TH.DoubleSide, depthWrite:false})); edge.rotation.y = Math.PI/2; edge.position.set(17.5,5,1); s.add(edge);
  const N = 8, ST = Array.from({length:N}, (_,i) => { const x = -14 + i*4, f = i/(N-1); const b = bloomObj(s,x,.5,0); b.scale.setScalar(1.6);
    const c = grp(s,x,.5,1.2); blk(c,'comparator',0,.5,0); const torch = obx(c,0,.32,.3,.14,.24,.14,CL.redO,{glow:1});
    const dust = Array.from({length:15}, (_,k) => obx(s, x, .54, 2 + k*.2, .5, .04, .18, CL.redO, {glow:1}));
    const orb = obx(s, x, 2.6, 0, .32, .32, .32, '#9cff5a', {glow:1, op:.85}); orb.visible = false;
    return {x, f, b, torch, dust, k:1, spent:0, xp:0, orb, out:-1e9}; });
  const gz = W.grazerModel(); gz.scale.setScalar(.7); s.add(gz);
  const heart = blk(s, 'dragon_heart', 10, 1, -2); const hz = sphere(s, 4.2, '#d14fc8', .06, 10, 1, -1);
  const st = {moon:50, alive:true, heart:false, graze:-1e9, rel:false}; let T0 = 0, acc = 0;
  const hud = {t:'', hud:true};
  const L = [hud, ...ST.map(q => ({t:'', p:V3(q.x, 3.2, 0)})), {t:'The Eyrie', p:V3(-19,8.4,0)}, {t:'Domain edge', p:V3(17.5,11,1)}, {t:'', p:V3()}];
  return {scene:s, labels:L, cam:{target:V3(0,1,1), dist:44, el:.5, az:.25, min:12, max:90},
    act(a, v){ if (a === 'moon') st.moon = +v; if (a === 'kill') st.alive = false; if (a === 'resummon') st.alive = true; if (a === 'heart') st.heart = !st.heart; if (a === 'graze') st.graze = T0; if (a === 'release') st.rel = true; },
    update(T, dt){
      T0 = T; const tide = st.moon/100, gt = T - st.graze;
      heart.visible = hz.visible = st.heart; heart.rotation.y = T; eyr.visible = st.alive; eyr.rotation.set(T, T*1.3, 0);
      // a Grazer drifts onto the bloom at station 2 and eats it; it then stays shut "a day"
      const tgt = ST[2]; if (gt >= 0 && gt < 6){ const u = seg(gt,0,2.5); gz.visible = true; gz.position.set(tgt.x - 8 + u*8, 4.5 - u*2.2, -1 + u); gz.rotation.y = Math.PI/2; gz.userData.anim(T); if (gt > 2.6) tgt.spent = 1; } else gz.visible = false;
      if (gt > 14) tgt.spent = 0;
      acc += dt || .016; const tick = acc > 1.2; if (tick) acc = 0; // one orb’s worth every 2 minutes, sped up to 1.2 s here
      ST.forEach((q,i) => { const inHeart = st.heart && Math.abs(q.x - 10) < 4.5; const base = st.alive ? bloomPower(q.f) : 0, pw = st.alive ? withTide(base, tide) : 0, open = (pw > 0 || inHeart) && !q.spent;
        q.k += ((open ? 1 : 0) - q.k)*Math.min(1, (dt || .016)*3); q.b.userData.set(q.k);
        const sig = open ? pw : 0; q.torch.material.color.set(sig > 0 ? CL.red : CL.redO); q.dust.forEach((d,k) => d.material.color.set(k < sig ? CL.red : CL.redO));
        if (open && tick && q.xp < 8) q.xp++; if (st.rel && q.xp > 0){ q.out = T; q.give = q.xp*2; q.xp = 0; }
        const ou = T - q.out; q.orb.visible = ou < 1.6; if (q.orb.visible){ q.orb.position.set(q.x, 2.4 + ou*1.4, ou*1.6); q.orb.scale.setScalar(.6 + Math.min(1, q.give/16)*.9); }
        L[1+i].t = q.spent ? 'eaten: shut a day' : !open ? `shut · 0${q.xp ? ` · holds ${q.xp*2} XP` : ''}` : `${sig}${!st.alive || pw === 0 ? ' (Heart: open, no power)' : ''} · ${q.xp*2} XP`; });
      st.rel = false;
      hud.t = `${st.alive ? 'Living domain' : 'Dragon slain: every bloom shuts'} · Breath Tide ${Math.round(tide*100)}% (+${st.alive ? Math.round(2*tide) : 0})${st.heart ? ' · a Heart placed' : ''}`;
      L[L.length-1].hide = !st.heart; L[L.length-1].t = 'A placed Heart’s zone'; L[L.length-1].p.set(10,3.4,-2);
    }};
};

SC.living_coral = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:24, y0:-4, h:20, n:130, seed:241, biome:'chorus_grove'});
  const vb = new VB(); island(vb,-4,0,0,10,C.es,242); island(vb,16,-1,2,5,C.es,243); vb.build(s); voidSea(s,-14,130,110,4,0,'portal',244);
  const edge = new TH.Mesh(new TH.PlaneGeometry(26, 18), new TH.MeshBasicMaterial({color:'#e07fc2', transparent:true, opacity:.09, side:TH.DoubleSide, depthWrite:false})); edge.rotation.y = Math.PI/2; edge.position.set(9.5,4,1); s.add(edge);
  // a Grazer pen: fence posts round two leashed Grazers that breathe out clouds
  for (let i=0;i<16;i++){ const a = i/16*6.28; blk(s, 'chorus_fence', -7 + Math.cos(a)*4, 1, -2 + Math.sin(a)*4); }
  const gz = [0,1].map(() => { const m = W.grazerModel(); m.scale.setScalar(.7); s.add(m); return m; });
  const cl = Array.from({length:10}, (_,i) => puff(s, -7 + (i%4) - 1.5, 4 + (i%2)*.5, -2 + ((i*3)%4) - 1.5, 2 + (i%3), .6, 2, '#d78fcf', .2));
  // coral grows outward from three seed tufts, faster toward the breath, in patches (never more than 8 in 3 blocks)
  const r = rng(245), C0 = [V3(-3,0,3), V3(0,0,-1), V3(-8,0,4)], cells = [];
  for (let x=-12;x<=4;x++) for (let z=-8;z<=8;z++){ if (Math.hypot(x+4,z) > 9) continue; if (Math.hypot(x+7, z+2) < 4.6) continue; const dSeed = Math.min(...C0.map(c => Math.hypot(x-c.x, z-c.z))), dPen = Math.hypot(x+7, z+2);
    if (dSeed > 4.2 || r() > .55) continue; const time = dSeed*2.2*(dPen < 8 ? .45 : 1) + r()*2; const fanQ = r() < .25; const g = grp(s,x,.5,z);
    const m = blk(g,fanQ ? CL.fan : CL.coral,0,.5,0); if (fanQ) m.rotation.y = r()*3; const tip = obx(g,0,.86,0,.1,.1,.1,CL.coralG,{glow:1}); cells.push({g, m, tip, time, fan:fanQ}); }
  const pl = person(); s.add(pl); const held = grp(pl, .45, 1.2, .35); const bottle = itemModel('breath', .035); held.add(bottle); const mem = itemModel('phantom-membrane', .035); held.add(mem); const fanI = itemModel('coral-fan', .035); held.add(fanI);
  const surge = burst(s, '#dba6ff'), surge2 = burst(s, '#dba6ff');
  const placed = grp(s, 15, .5, 2); const pm = blk(placed,CL.fan,0,.5,0); const ptip = obx(placed,0,.86,0,.1,.1,.1,CL.coralG,{glow:1});
  const b1 = craft(s, 4, 4.5, 6, ['coral-fan',null,null,null,null,null,null,null,null], 'coral-dust'); const b2 = craft(s, 15, 4.5, 6, ['bleached-fan',null,null,null,null,null,null,null,null], 'bone-meal');
  const hud = {t:'', hud:true};
  const L = [hud, {t:'Grazer pen', p:V3(-7,7,-2)}, {t:'', p:V3()}, {t:'Outside the domain', p:V3(16,4,2)}];
  return {scene:s, labels:L, cam:{fov:48},
    film:{dur:46, steps:[
      [0,'Domain Coral grows on End Stone in a living domain and glows while the dragon lives.'],
      [3,'Fed coral spreads to bare End Stone nearby: 4% a random tick, four times that within 8 blocks of a Breath Grazer. So it grows toward a Grazer pen.'],
      [10,'It grows in patches, not carpets: no more than 8 within 3 blocks. A quarter of what spreads comes up as fans (light 4).'],
      [15,'Use a bottle of dragon’s breath on coral: one more grows at once. A Phantom Membrane makes three surge, and a Wyrm Scale feeds it too.'],
      [22,'Shears take a fan. One fan crafts one Coral Dust: it stretches a triple Potion of Ascent, feeds a tamed Elder Wyrm, and wakes bleached coral at once where coral can live.'],
      [28,'Carry a fan out of the domain and place it: it bleaches. Coral and fans bleach outside a domain, or when the domain dies.'],
      [35,'A bleached fan or coral block grinds into three Bone Meal: the End’s only bone meal. Grow it by a Grazer pen, carry it out, grind.'],
      [42,'After a resummon, bleached coral in a fed spot slowly wakes: 1% a random tick, four times faster near breath.']],
      cam(t){ return {p:kf([[0,6,16,22],[10,0,14,20],[15,-2,8,12],[22,2,7,12],[28,10,9,14],[35,14,7,14],[46,4,16,24]],t), t:kf([[0,-4,1,0],[10,-4,1,0],[15,-3,1,2],[22,2,2,3],[28,12,1,2],[35,15,2,3],[46,2,1,0]],t)}; }},
    update(T, dt, LL, v){
      const t = this.ft, grow = t < 3 ? 0 : (t-3)*1.1;
      gz.forEach((g,i) => { const a = T*.3 + i*3; g.position.set(-7 + Math.cos(a)*1.8, 3 + Math.sin(T+i)*.3, -2 + Math.sin(a)*1.8); g.rotation.y = -a; g.userData.anim(T); });
      cl.forEach((c,i) => { c.position.x += Math.sin(T*.5+i)*.004; });
      let n = 0, nf = 0;
      cells.forEach((c,i) => { let vis = c.time < grow || (t > 15.5 && i % 9 === 0) || (t > 18.5 && i % 5 === 1); const took = c.fan && t > 22.5 && i === cells.findIndex(q => q.fan); c.g.visible = vis && !took; if (c.g.visible){ n++; if (c.fan) nf++; } c.tip.material.color.set(CL.coralG); });
      showBurst(surge, V3(-3,1.4,3), (t-15.5)/.8); showBurst(surge2, V3(-1,1.4,2), (t-18.5)/.8);
      pl.position.copy(kf([[0,0,.5,6],[14,0,.5,6],[15,-2,.5,4.5],[22,0,.5,2],[24,0,.5,2],[28,13,.5,3.5],[46,13,.5,3.5]],t)); pl.rotation.y = t < 24 ? Math.PI : Math.PI/2; pl.userData.walk(T, (t>14&&t<15)||(t>21&&t<22)||(t>24&&t<28));
      bottle.visible = t > 15 && t < 18; mem.visible = t > 18 && t < 21.5; fanI.visible = t > 22.5 && t < 29;
      placed.visible = t > 29; const bl = seg(t, 30, 33); setBlk(pm, bl > .5 ? CL.fanB : CL.fan); ptip.material.color.set(bl > .5 ? CL.bleach : CL.coralG); ptip.visible = bl <= .5;
      b1.visible = t > 23 && t < 28; b1.userData.set(seg(t,23.5,26)); faceCam(b1, v); b2.visible = t > 35 && t < 42; b2.userData.set(seg(t,35.5,38)); faceCam(b2, v);
      hud.t = t < 22 ? `Coral ${n} · fans ${nf}` : t < 28 ? 'Fan → Coral Dust' : t < 35 ? 'Carried out: it bleaches' : 'Bleached fan → 3 Bone Meal';
      LL[2].hide = !(t > 15 && t < 22); LL[2].t = t < 18.5 ? 'Bottle of breath: +1' : 'Phantom Membrane: +3'; LL[2].p.set(-2,3,3);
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
