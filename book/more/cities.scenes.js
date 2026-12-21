// Scenes for the cities area: WK.SC.<id> = () => ({scene, labels, cam, update, film, picks, ...}) using the kit in window.WK.
// Chapters: End Cities, loot, storage · Structures · Vaults and keys · End gear. Numbers are the mod's config defaults.
{
const W = window.WK;
const {TH, C, rng, hn, M, bx, VB, island, lights, V3, SC, ss, seg, kf, person, burst, showBurst, clock, atmos, beamMesh, beamBetween, itemModel, pickScene, lab,
  shulkerModel, shelllessModel, brewerModel, cagedBrewer, dragonModel, keeperModel, firstModel, endermanModel, moteModel, wellHeartModel, chorusPlant} = W;

// ---------- shared pieces ----------
// real blocks, as the mod's city code places them (CityDecayProcessor, FirstGrowth): purpur, amethyst for a Domain City's
// pillars, magenta glass (purple in a domain), crumbled purpur, First stonework, sculk veins
const P = {pur:'purpur_block', pur2:'purpur_block', trim:'purpur_slab', pil:'purpur_pillar', am:'amethyst_block', crum:'crumbled_purpur', crum2:'crumbled_purpur_pillar', gl:'magenta_stained_glass', glP:'purple_stained_glass', rod:'end_rod',
  esb:'end_stone_bricks', obs:'obsidian', cry:'crying_obsidian', tear:'void_tears', sculk:'sculk_vein'};
// Void Tears (the mod's fluid): a box wearing its still texture, one texture per block
function tears(g, x, y, z, w=1, h=1, d=1, op=.92){
  const t = W.btex('m:void_tears_content', true).clone(); t.needsUpdate = true; t.repeat.set(Math.max(1,Math.round(w)), Math.max(1,Math.round(d)));
  const m = new TH.Mesh(BGb, new TH.MeshLambertMaterial({map:t, transparent:true, opacity:op, depthWrite:false, emissive:new TH.Color('#1f6f6c'), emissiveIntensity:.3}));
  m.position.set(x,y,z); m.scale.set(w,h,d); g.add(m); return m;
}
const BGb = new TH.BoxGeometry(1,1,1);
// a sculk vein lying on the floor whose top is at y (the mod's FirstGrowth places them on the DOWN face)
function vein(g, x, y, z, ry=0){ const m = W.blk(g,'sculk_vein',x,y+.5+.01,z); m.rotation.set(-Math.PI/2,0,ry); return m; }
// a block material in place of a colour (for scenes that swap materials)
const BM = id => W.bgeo(id).mat;
function setBlk(m, id){ const b = W.bgeo(id); if (m.geometry !== b.geo){ m.geometry = b.geo; m.material = b.mat; } }
const hudL = t => ({t, hud:true});
const cl = x => x < 0 ? 0 : x > 1 ? 1 : x;
const lerp = (a, b, u) => a + (b - a)*u;
const L5 = n => Array.from({length:n}, () => ({t:'', p:V3(), hide:true}));
const vlerp = (a, b, u) => V3(lerp(a.x,b.x,u), lerp(a.y,b.y,u), lerp(a.z,b.z,u));
const arc = (a, b, u, h) => { const p = vlerp(a, b, u); p.y += Math.sin(u*Math.PI)*h; return p; };
// a film that is only a scene with a camera path; labels are the scene's own
const filmOf = (s, labels, dur, steps, cam, update, extra) => Object.assign({scene:s, cam:{fov:50}, labels, film:{dur, steps, cam}, update}, extra || {});
// pick-scene helper: S.update calls each def's upd with (ft, T, L, dt)
function picker(s, defs, first, n=6, huds=0, Z=1.45){
  for (const d of Object.values(defs)) if (d.film && d.film.cam && Z !== 1){ const f = d.film.cam, z = d.film.zoom || Z; d.film.cam = t => { const c = f(t); c.p = c.t.clone().add(c.p.clone().sub(c.t).multiplyScalar(z)); return c; }; }
  const S = pickScene(s, defs, first, n);
  const H = Array.from({length:huds}, () => hudL(''));
  S.labels.push(...H); S.hud = H;
  return S;
}

// A vault: sealed (chains), open (glow), cracked (panel hanging, cracks), spent (dark).
function vaultObj(g, x, y, z, ry=0, kind='guarded_vault'){
  const v = new TH.Group(); v.position.set(x, y, z); v.rotation.y = ry; g.add(v);
  // the mod's own vault block (guarded, top, eyrie, ruin), turned to face +z; a cracked one swaps to the Cracked Vault model
  const body = W.blk(v, kind, 0, 0, 0, {ry:Math.PI}), crackedB = W.blk(v, 'cracked_vault', 0, 0, 0, {ry:Math.PI}); crackedB.visible = false;
  const glow = bx(v,0,0,.53,.42,.42,.02,'#ffd27a',{glow:1});
  const halo = bx(v,0,0,.2,1.5,1.5,1.5,'#ffe9a0',{glow:1, op:.16, add:1});
  const chains = new TH.Group(); v.add(chains);
  for (const a of [.72,-.72]){ const c = W.blk(chains,'chain',0,0,.6,{s:1.4}); c.rotation.z = a + Math.PI/2; }
  W.blk(chains,'iron_block',0,0,.62,{s:.24});
  const panel = new TH.Group(); panel.position.set(0,-.36,.55); v.add(panel);
  const cracks = [];
  const api = {g:v, glow, halo, chains, panel, cracks, st:'',
    set(st, k=1){ api.st = st;
      chains.visible = st === 'sealed' || (st === 'falling' && k < 1); chains.position.y = st === 'falling' ? -k*1.2 : 0; chains.rotation.z = st === 'falling' ? k*.4 : 0;
      glow.visible = st === 'open' || st === 'falling'; halo.visible = st === 'open';
      body.visible = st !== 'cracked'; crackedB.visible = st === 'cracked'; panel.visible = false;
      if (st === 'spent'){ glow.visible = false; } }};
  api.set('sealed');
  return api;
}
// items flying out of a vault face (u in 0..1 along a fountain)
function ejectPos(v, i, n, u){
  const o = v.g.position, a = (i/n - .5)*1.6 + v.g.rotation.y;
  return V3(o.x + Math.sin(a)*u*2.2, o.y + .3 + Math.sin(u*Math.PI)*1.6 - u*.6, o.z + Math.cos(a)*u*2.2);
}
// a glowing projectile
const orb = (g, col, s=.22) => bx(g,0,0,0,s,s,s,col,{glow:1});
// a floating text-free marker ring on the ground
function ringMesh(g, r, col, op=.5, w=.12){ const m = new TH.Mesh(new TH.RingGeometry(r - w, r + w, 64), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:op, side:TH.DoubleSide, depthWrite:false})); m.rotation.x = -Math.PI/2; g.add(m); return m; }
function disc(g, r, col, op=.3){ const m = new TH.Mesh(new TH.CircleGeometry(r, 64), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:op, side:TH.DoubleSide, depthWrite:false})); m.rotation.x = -Math.PI/2; g.add(m); return m; }
// the player with a held item
function holder(shirt){ const p = person(shirt); const hand = new TH.Group(); hand.position.set(.42,1.05,.25); p.add(hand); p.userData.hand = hand; return p; }
function hold(p, m){ const h = p.userData.hand; while (h.children.length) h.remove(h.children[0]); if (m) h.add(m); }
// the void-tear sea used under scenes that need one
function tearSea(s, y=-9, R=160){
  const c = document.createElement('canvas'); c.width = c.height = 64; const x = c.getContext('2d'), r = rng(19);
  for (let i=0;i<64;i++) for (let j=0;j<64;j++){ const v = r(); x.fillStyle = v > .985 ? '#8b6fd8' : `hsl(258,45%,${8+v*9}%)`; x.fillRect(i,j,1,1); }
  const t = new TH.CanvasTexture(c); t.wrapS = t.wrapT = TH.RepeatWrapping; t.repeat.set(R/16, R/16); t.magFilter = TH.NearestFilter;
  const m = new TH.Mesh(new TH.PlaneGeometry(R, R), new TH.MeshBasicMaterial({map:t})); m.rotation.x = -Math.PI/2; m.position.y = y; s.add(m);
  (s.userData.tick = s.userData.tick || []).push(T => t.offset.set(T*.004, T*.002));
  return m;
}

// ---------- the End City model: one plan, drawn in any state ----------
// Pieces as vanilla names them: base floor, fat tower and its top room, a tower with its top, bridge spans, the ship.
// Each block keeps a seeded roll (like CityState.roll) so the same block decays the same way every time it is drawn.
function cityPlan(seed=5){
  const V = [], S = new Set(), r = rng(seed);
  const put = (x,y,z,k,pc) => { const key = x+','+y+','+z; if (S.has(key)) return; S.add(key); V.push({x,y,z,k,pc, r:r(), q:hn(Math.floor(x/4)+.5, Math.floor(z/4)+.5, Math.floor(y/4)*3.1+seed), c:Math.floor((x+17)/5)}); };
  for (let x=-15;x<=13;x++) for (let z=-4;z<=4;z++){ put(x,0,z,'pur','base'); if ((Math.abs(z)===4) && (x%3) && x > -6 && x < 6) put(x,1,z,'trim','base'); }
  for (const [x,z] of [[-4,-4],[4,-4],[-4,4],[4,4]]) for (let y=1;y<=3;y++) put(x,y,z,'pil','base');
  const tower = (cx,cz,w,y0,h,pc) => { for (let y=y0;y<y0+h;y++) for (let dx=-w;dx<=w;dx++) for (let dz=-w;dz<=w;dz++){ const e = Math.max(Math.abs(dx),Math.abs(dz));
      if (e === w){ if (dz === w && y > y0 + 1 && (y - y0) % 6 !== 0) continue; // cutaway: the front wall is left open
        const corner = Math.abs(dx) === w && Math.abs(dz) === w; put(cx+dx,y,cz+dz, corner ? 'pil' : ((y-y0)%6 === 3 && (dx === 0 || dz === 0)) ? 'glass' : 'pur', pc); }
      else if ((y - y0) % 6 === 0) put(cx+dx,y,cz+dz,'pur',pc); } };
  const top = (cx,cz,w,y,pc) => { for (let dx=-w-1;dx<=w+1;dx++) for (let dz=-w-1;dz<=w+1;dz++){ const e = Math.max(Math.abs(dx),Math.abs(dz)); if (e === w+1) put(cx+dx,y,cz+dz,'trim',pc); else put(cx+dx,y,cz+dz,'pur',pc);
      if (e === w && !(dz === w)) for (let k=1;k<=3;k++) put(cx+dx,y+k,cz+dz, Math.abs(dx) === w && Math.abs(dz) === w ? 'pil' : k === 2 && (dx === 0 || dz === 0) ? 'glass' : 'pur', pc);
      if (e <= w+1) put(cx+dx,y+4,cz+dz, e === w+1 ? 'trim' : 'pur', pc); }
    for (const [dx,dz] of [[-w-1,-w-1],[w+1,-w-1],[-w-1,w+1],[w+1,w+1]]) { put(cx+dx,y+5,cz+dz,'rod',pc); put(cx+dx,y+6,cz+dz,'rod',pc); } };
  tower(-11,0,3,1,18,'fat'); top(-11,0,3,19,'fatTop');
  tower(10,0,2,1,12,'towerA'); top(10,0,2,13,'topA');
  for (let z=3;z<=15;z++){ const pc = 'br' + Math.min(2, Math.floor((z-3)/4)); for (let x=9;x<=11;x++) put(x,7,z,'pur',pc); put(8,8,z,'trim',pc); put(12,8,z,'trim',pc); }
  for (let z=16;z<=29;z++){ const hw = z < 18 || z > 27 ? 1 : 2; for (let dx=-hw;dx<=hw;dx++){ put(10+dx,7,z,'pur','ship'); if (Math.abs(dx) === hw) { put(10+dx,8,z,'trim','ship'); put(10+dx,6,z,'pur','ship'); } if (Math.abs(dx) < hw) put(10+dx,5,z,'pur','ship'); } }
  for (let y=8;y<=15;y++) put(10,y,22,'pil','ship'); for (let x=7;x<=13;x++) put(x,13,22,'trim','ship');
  for (let x=8;x<=12;x++) for (let y=8;y<=10;y++) if (!(x>8 && x<12 && y<10)) put(x,y,28,'pur','ship');
  put(10,9,15,'rod','ship'); put(10,16,22,'rod','ship');
  return V;
}
const PLAN = cityPlan(5);
const lightK = k => k === 'glass' || k === 'rod';
// What a block looks like: null when it has fallen away. st = {am: dressed in amethyst, front: chunks behind it are decayed, gen: generated decayed}
function cityLook(v, st){
  const ship = v.pc === 'ship', dec = st.gen || v.c < st.front;
  const base = () => v.k === 'pil' ? (st.am ? [P.am] : [P.pil]) : v.k === 'glass' ? [st.am ? P.glP : P.gl] : v.k === 'rod' ? [P.rod] : v.k === 'trim' ? [P.trim] : [P.pur];
  if (!dec) return base();
  if (st.gen && (v.pc === 'topA' || v.pc === 'br1')) return null;           // a tower top lost, a bridge span gone
  if (!ship && v.q < .15 && !lightK(v.k)){ const r2 = hn(v.x, v.y, v.z + 9); return r2 < .05 ? [P.cry] : r2 < .35 ? [P.obs] : [P.esb]; } // First patches
  const sc = ship ? 1.8 : 1, holes = .07*sc, cr = Math.min(1, .35*sc);
  if (v.k === 'pur' || v.k === 'pil'){ if (v.r < holes) return null; if (v.r < holes + cr) return [v.k === 'pil' ? P.crum2 : P.crum]; }
  else if (v.k === 'trim'){ if (v.r < holes*2) return null; if (v.r < holes*2 + cr) return [P.crum]; }
  else if (lightK(v.k)){ if (v.r < .7) return null; }
  return base();
}
function cityGroup(st, cache){
  const key = `${st.am?1:0}|${st.front}|${st.gen?1:0}`;
  if (cache[key]) return cache[key];
  const g = new TH.Group(), vb = new VB();
  for (const v of PLAN){ const lk = cityLook(v, st); if (lk) vb.add(v.x, v.y, v.z, lk[0], lk[1] && (lk[1].op || lk[1].glow) ? lk[1] : undefined); }
  if (st.gen){
    for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++) if (!(Math.abs(x)<=1 && Math.abs(z)<=1) && hn(x>>1, z>>1, 77) < .2) tears(g,x,.02,z);
    for (const [x,z] of [[-6,2],[-2,-3],[6,1],[3,3],[-13,-1],[12,-2]]) vb.add(x,1,z,'fragment_rubble');
  }
  if (st.gen || st.front > 0) for (const v of PLAN) if (v.k === 'pur' && v.q < .15 && v.pc !== 'ship' && (st.gen || v.c < st.front) && hn(v.x,v.z,v.y+3) < .3 && !PLAN.some(o => o.x === v.x && o.z === v.z && o.y === v.y + 1)) vein(g, v.x, v.y + .5, v.z);
  vb.build(g);
  return cache[key] = g;
}
// the places in the city things stand (block tops)
const SPOT = {altar:V3(0,.5,0), vaultA:V3(10,8,-1), topVault:V3(-11,20,-2), cage:V3(10,7.5,21), elytra:V3(10,9,27.4), fatDoor:V3(-11,1,4), bridge:V3(10,7.5,9)};
const SHULK = [V3(-6,.5,3), V3(3,.5,-3), V3(10,7.5,1), V3(-9,19.5,1), V3(9,7.5,25), V3(-13,.5,-3)];
// the Void Altar: a dais with a crystal whose colour names its rune
function altarObj(g, col){
  const a = new TH.Group(); g.add(a);
  W.blk(a,'void_altar',0,.5,0);   // the mod's Void Altar block; the glint over its crystal is the rune's colour
  const cr = bx(a,0,1.3,0,.16,.24,.16,col,{glow:1}); const halo = bx(a,0,1.25,0,.7,.8,.7,col,{glow:1, op:.18, add:1});
  a.userData = {cr, halo, setCol(c){ cr.material = M(c,{glow:1}); halo.material = M(c,{glow:1, op:.18, add:1}); }};
  return a;
}
const RUNE = {sharpness:['Sharpness','#e0383e',5], efficiency:['Efficiency','#f2c230',5], protection:['Protection','#4a7cf0',4], fire_protection:['Fire Protection','#f07a2a',4],
  blast_protection:['Blast Protection','#8c8c8c',4], projectile_protection:['Projectile Protection','#3fc7c2',4], unbreaking:['Unbreaking','#9b6b3e',3], power:['Power','#b548e0',5],
  looting:['Looting','#3fcf5a',3], fortune:['Fortune','#2fb8f0',3], piercing:['Piercing','#e6e6f0',4], pinning:['Pinning','#49f2e1',3]};
const WORN = '#8a7f99', SPENT = '#2b2433';
const roman = n => ['','I','II','III','IV','V','VI','VII','VIII'][n] || n;

// common city dressing: island, ship's fittings, shulkers. Returns handles.
function cityScene(s, o={}){
  const vb = new VB(); island(vb,-1,-1,0,18,(x,z,n) => n > .93 ? C.chorus : C.es, 41); vb.build(s);
  const cache = {};
  let cur = null;
  const show = st => { const g = cityGroup(st, cache); if (g !== cur){ if (cur) s.remove(cur); s.add(g); cur = g; } };
  const alt = altarObj(s, o.rune || RUNE.sharpness[1]); alt.position.copy(SPOT.altar);
  const vA = vaultObj(s, SPOT.vaultA.x, SPOT.vaultA.y, SPOT.vaultA.z);
  const vT = vaultObj(s, SPOT.topVault.x, SPOT.topVault.y, SPOT.topVault.z, 0, 'top_vault');
  const cage = cagedBrewer(); cage.scale.setScalar(.62); cage.position.copy(SPOT.cage); s.add(cage);
  const fr = new TH.Group(); W.blk(fr,'item_frame',0,0,-.6,{s:1.3}); const ely = new TH.Group(); fr.add(ely);
  const em = itemModel('ct-elytra',.06); em.position.z = .06; ely.add(em);
  fr.position.copy(SPOT.elytra); fr.rotation.y = Math.PI; s.add(fr);
  const sh = SHULK.map((p,i) => { const m = shulkerModel(); m.position.copy(p); m.rotation.y = i*1.3; s.add(m); const c = shulkerModel({cracked:true, col:'#8a6e8a', col2:'#6a556a'}); c.position.copy(p); c.rotation.y = i*1.3; c.visible = false; s.add(c); const b = shelllessModel(); b.scale.setScalar(.8); b.position.copy(p); b.visible = false; s.add(b); return {m, c, b, p}; });
  return {show, alt, vA, vT, cage, fr, ely, sh, cache};
}
SC.cities_tour = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:40, y0:-6, h:34, seed:61});
  const K = cityScene(s); K.show({am:true, front:0, gen:false});
  const dr = dragonModel(); dr.scale.setScalar(1.6); s.add(dr);
  const pl = holder(); s.add(pl);
  const bl = [0,1,2].map(() => orb(s,'#f2e6ff',.25));
  const L = L5(6), H = hudL('');
  const P_ = [[0,-2,.5,7],[5,1.5,.5,3],[9,8,.5,4],[11,9.5,7.5,3],[16,9.5,7.5,3],[18,-11,1,5],[20,-11,19.5,1],[25,-10,19.5,1],[26,10,7.5,10],[31,10,7.5,19],[33,10,7.5,24],[44,10,7.5,24]];
  return filmOf(s, [...L, H], 44, [
    [0,'A Domain City stands at the outer edge of a living domain. Vanilla’s layout, dressed in amethyst pillars and purple glass.'],
    [5,'The middle of the base floor holds the city’s Void Altar. The crystal’s colour names its rune before you read it.'],
    [10,'Every chest is a vault now. This tower room’s Guarded Vault stays chained while any shulker lives within 12 blocks of it.'],
    [18,'The fat tower is the tallest. Its top room keeps the top vault: the city’s best table and a sure Void Enchantment.'],
    [26,'Over the bridge, the ship. Its brewing stand is gone: a caged End Brewer stands in its place and brews through the bars.'],
    [32,'The elytra still hangs in its frame. In a living domain shulkers aim true, so the walk out is the hard part.'],
    [38,'No chests, no brewing stand, no ender chest: nothing a city generates opens a screen.']],
    t => ({p:kf([[0,34,30,48],[3,30,28,44],[5.5,5,4.5,8],[8.5,6,5,9],[10,15,4,10],[11.5,16,12,8],[16,16,12,8],[18,-3,26,12],[25,-4,25,10],[27.5,18,14,16],[31,16,11,15],[34,14,12,21],[37,13,11,22],[40,34,30,48],[44,36,32,50]],t),
            t:kf([[0,-1,8,6],[3,-1,8,6],[5.5,0,1.2,0],[8.5,0,1.2,0],[10,10,6,0],[11.5,10,8,-1],[16,10,8,-1],[18,-11,20,-2],[25,-11,20,-2],[27.5,10,8,21],[31,10,8,21],[34,10,9,27],[37,10,9,27],[40,-1,8,6],[44,-1,8,6]],t)}),
    function(T){
      const t = this.ft, a = T*.25;
      dr.position.set(Math.cos(a)*55, 42, Math.sin(a)*55 - 10); dr.rotation.y = -a; dr.userData.anim(T);
      const p = kf(P_.map(k => [k[0], k[1], k[2], k[3]]), t); const pp = kf(P_.map(k => [k[0]-.3, k[1], k[2], k[3]]), t);
      pl.position.copy(p); pl.rotation.y = Math.atan2(p.x - pp.x, p.z - pp.z) || pl.rotation.y; pl.userData.walk(T, p.distanceTo(pp) > .01);
      K.sh.forEach((o,i) => o.m.userData.anim(T + i));
      K.cage.userData.anim && K.cage.userData.anim(T);
      K.alt.userData.cr.rotation.y = T; K.alt.userData.halo.scale.setScalar(1 + Math.sin(T*2)*.08);
      bl.forEach((b,i) => { const src = K.sh[[2,3,4][i]].p, u = ((T*.35 + i*.33) % 1); const to = pl.position.clone().add(V3(0,1.2,0)); const q = vlerp(src.clone().add(V3(0,.9,0)), to, u); q.y += Math.sin(u*Math.PI)*1.5; b.position.copy(q); b.visible = src.distanceTo(pl.position) < 14; });
      L.forEach(l => l.hide = true);
      if (t > 4 && t < 10) lab(L,0,'Void Altar · its rune: Sharpness VI',0,2.6,0);
      if (t > 9 && t < 18) { lab(L,1,'Guarded Vault · 3 guards within 12 blocks',10,9.4,-1); lab(L,2,'Shulker',10,9,1.5); }
      if (t > 17 && t < 26) lab(L,3,'Top vault · the fat tower’s top room',-11,21.6,-2);
      if (t > 26 && t < 32) lab(L,4,'Caged End Brewer',10,9.6,21);
      if (t > 31 && t < 38) lab(L,5,'Elytra in its frame',10,10.4,27.2);
      if (t < 4 || t > 38) { lab(L,0,'Fat tower',-11,26,0); lab(L,1,'Tower',10,20,0); lab(L,2,'Ship',10,17,22); lab(L,3,'Base floor',0,1.5,-4); }
      H.t = 'Domain End City · dragon alive';
    });
};
SC.cities_decay = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:40, y0:-6, h:34, seed:62});
  const K = cityScene(s);
  const dr = dragonModel(); dr.scale.setScalar(1.6); s.add(dr);
  const boom = burst(s,'#c58cff'), shedB = burst(s,'#e6bcd0');
  const pl = holder('#3d7fd0'); s.add(pl);
  const bl = [0,1,2,3].map(() => orb(s,'#f2e6ff',.25));
  const shells = SHULK.map(() => { const g = new TH.Group(); const m = itemModel('ct-cracked-shell',.05); m.rotation.set(-1.2,0,.3); g.add(m); s.add(g); g.visible = false; return g; });
  const fog = new TH.Mesh(new TH.SphereGeometry(60,16,10), new TH.MeshBasicMaterial({color:'#9a5ad0', transparent:true, opacity:0, side:TH.BackSide, depthWrite:false})); s.add(fog);
  const L = L5(6), H = hudL('');
  const day = t => t < 7 ? 0 : t < 13 ? Math.floor(1 + (t-7)/6*6) : t < 19 ? 7 + Math.floor((t-13)/6*3) : 10;
  return filmOf(s, [...L, H], 54, [
    [0,'Day 0. A Domain City while its dragon lives: amethyst on the purpur, shulkers on the walls, the vaults chained.'],
    [4,'The dragon dies. The domain is dead from this moment, and every clock below starts now.'],
    [7,'Days 1 to 6: outside a living domain an unnamed shulker loses its aim. About a third of its bullets lose their lock and fall away.'],
    [13,'Day 7: the shulkers’ grace runs out. Each sheds a Cracked Shulker Shell, and a Shellless Shulker crawls out of it. A placed Dragon Heart within 48 blocks would have sheltered them.'],
    [19,'Day 10: the city decays where it stands, a couple of chunks at a time, wherever a player comes near.'],
    [25,'Purpur crumbles (35%) or falls away (7%), most lights go out (70%), the ship crumbles 1.8 times as hard. The amethyst crumbles with the purpur.'],
    [31,'The Guarded Vaults rust through and become Cracked Vaults. The altar is left as it was.'],
    [36,'First architecture has grown over 15% of the purpur in 4-block patches: End Stone Bricks, obsidian, a little crying obsidian, sculk veins where they walked.'],
    [42,'A city that first generates after day 10 is born decayed, and worse: 60% of tower tops lost, 30% of bridge spans gone, void tears seeping up through the base floor.'],
    [49,'Its ship keeps the elytra only half the time, at about a fifth of its durability.']],
    t => t < 42 ? {p:kf([[0,30,26,42],[6,26,24,40],[8,8,9,16],[13,8,9,16],[14.5,6,8,14],[18.5,6,8,14],[21,28,24,38],[28,26,22,36],[30,16,13,9],[34,16,13,9],[36,-2,26,14],[41,-2,26,14]],t), t:kf([[0,-1,8,4],[6,-1,10,4],[8,-1,1,1],[13,-1,1,1],[14.5,-2,1,1],[18.5,-2,1,1],[21,0,6,4],[28,-1,8,4],[30,10,8,-1],[34,10,8,-1],[36,-11,17,0],[41,-11,17,0]],t)}
      : {p:kf([[42,32,28,44],[48,22,16,34],[54,30,26,42]],t), t:kf([[42,-1,8,4],[48,6,6,10],[54,-1,8,4]],t)},
    function(T){
      const t = this.ft, d = day(t), gen = t >= 42;
      const front = t < 19 ? 0 : Math.min(7, Math.floor((t-19)/2.2) + 1);
      K.show({am:true, front: gen ? 0 : front, gen});
      const a = T*.25, fall = cl((t-4)/2.5);
      dr.visible = t < 6.5; dr.position.set(Math.cos(a)*40*(1-fall*.3), 40 - fall*30, Math.sin(a)*40 - 10); dr.rotation.set(fall*.8, -a, fall*.5); dr.userData.anim(T*(1-fall));
      showBurst(boom, dr.position, (t-6)/1.2);
      fog.material.opacity = t > 4 && t < 9 ? Math.sin(cl((t-4)/5)*Math.PI)*.18 : 0;
      // the player walks the floor, and in the decay the chunks near them go
      const px = t < 19 ? -2 : t < 37 ? lerp(-15, 13, cl((t-19)/16)) : 2;
      pl.position.set(px, .5, t < 19 ? 2.5 : 2); pl.rotation.y = t >= 19 && t < 37 ? Math.PI/2 : .6; pl.userData.walk(T, t >= 19 && t < 37); pl.visible = !gen;
      // shulkers: true aim, then wild, then shed
      const shed = t >= 15, cracked = gen;
      K.sh.forEach((o,i) => { const sheds = t > 14 + i*.35; o.m.visible = !gen && !sheds; o.b.visible = gen ? i % 2 === 0 : sheds; o.c.visible = gen && i % 2 === 1;
        o.m.userData.anim(T+i); o.c.userData.anim(T+i); o.b.userData.anim(T+i);
        const sp = shells[i]; sp.visible = (!gen && sheds) || (gen && i % 2 === 0); sp.position.copy(o.p).add(V3(.9,.1,-.5)); });
      showBurst(shedB, K.sh[0].p.clone().add(V3(0,.6,0)), (t-14)/.8);
      bl.forEach((b,i) => { const src = K.sh[[0,1,5,0][i]].p.clone().add(V3(0,.9,0)), u = ((T*.4 + i*.25) % 1), to = pl.position.clone().add(V3(0,1.2,0));
        const miss = t > 7 && (i === 1 || i === 3);
        const q = vlerp(src, to, Math.min(u, miss ? .55 : 1)); q.y += Math.sin(Math.min(u,.55)*Math.PI)*1.2; if (miss && u > .55) q.y -= (u-.55)*12; b.position.copy(q); b.visible = t < 15 && !gen; b.material = M(miss ? '#9a8aa6' : '#f2e6ff',{glow:1}); });
      // vaults rust through as their chunk decays
      const vaDec = gen || SPOT.vaultA.x + 17 < front*5, vtDec = gen || SPOT.topVault.x + 17 < front*5;
      K.vA.set(vaDec ? 'cracked' : 'sealed'); K.vT.set(vtDec ? 'cracked' : 'sealed');
      K.alt.userData.cr.rotation.y = T;
      K.ely.visible = !(gen && Math.floor(T*.4) % 2); 
      L.forEach(l => l.hide = true);
      if (t < 4) { lab(L,0,'Amethyst pillars',-4,3.6,4); lab(L,1,'Guarded Vault, chained',10,9.4,-1); }
      if (t > 7 && t < 13) lab(L,0,'Bullets lose their lock and fall away',K.sh[1].p.clone().add(V3(0,3,0)));
      if (t > 13 && t < 19) { lab(L,0,'Cracked Shulker Shell',K.sh[0].p.clone().add(V3(.9,1,-.5))); lab(L,1,'Shellless Shulker',K.sh[1].p.clone().add(V3(0,2,0))); }
      if (t > 19 && t < 37) lab(L,2,'You: chunks near you decay',pl.position.clone().add(V3(0,2.6,0)));
      if (t > 29 && t < 37) { lab(L,3, K.vA.st === 'cracked' ? 'Cracked Vault: chains rusted through' : 'Still chained',10,9.4,-1); lab(L,4,'The altar is left as it was',0,2.6,0); }
      if (t > 35 && t < 42) lab(L,5,'First stonework over the purpur',-11,14,3.5);
      if (gen) { lab(L,0,'Tower top lost',10,15,0); lab(L,1,'A bridge span gone',10,9,11); lab(L,2,'Void tears seeping up',2,1.2,-2); lab(L,3,'Fragment Rubble',-6,2,2); lab(L,4,'Cracked shell, poor aim',K.sh[1].p.clone().add(V3(0,2.4,0))); }
      H.t = gen ? 'Generated after day 10 · Decaying End City' : `Day ${d}` + (t < 4 ? ' · dragon alive' : t < 7 ? ' · the kill' : t < 13 ? ' · shulkers lose their aim' : t < 19 ? ' · shulkers shed' : ' · the city decays');
    });
};

// Where an End City may start, drawn as a map of one domain (1 unit = 400 End blocks).
SC.cities_where = () => {
  const s = new TH.Scene(); lights(s,.9,.6); atmos(s,{R:60, y0:-4, h:20, n:120, seed:63});
  const U = 400, R = 8000/U, IN = R*.8, ED = R*1.15;
  disc(s, 52, '#120a22', .9).position.y = -.05;
  const dom = disc(s, R, '#5a2a8a', .35); dom.position.y = 0;
  const band = new TH.Mesh(new TH.RingGeometry(IN, ED, 96), new TH.MeshBasicMaterial({color:'#b48ee8', transparent:true, opacity:.22, side:TH.DoubleSide, depthWrite:false})); band.rotation.x = -Math.PI/2; band.position.y = .02; s.add(band);
  const rIn = ringMesh(s, IN, '#ff7a7a', .8, .1), rEd = ringMesh(s, ED, '#e8d8ff', .8, .1), rR = ringMesh(s, R, '#c58cff', .5, .06); [rIn, rEd, rR].forEach(m => m.position.y = .04);
  const ey = new TH.Group(); bx(ey,0,.4,0,1.6,.8,1.6,C.es); bx(ey,0,1.1,0,.5,.6,.5,'#3a3a3a'); s.add(ey);
  const dr = dragonModel(); dr.scale.setScalar(.35); s.add(dr);
  const sats = [0,1,2,3,4,5].map(i => { const a = i/6*Math.PI*2 + .3, d = 7 + (i%3)*3.5, g = new TH.Group(); bx(g,0,.25,0,1.2,.5,1.2,C.es2); const c = ringMesh(g, 1.1, '#ff7a7a', .55, .05); c.position.y = .06; g.position.set(Math.cos(a)*d, 0, Math.sin(a)*d); s.add(g); return g; });
  const r = rng(64), sites = [];
  for (let i=0;i<220;i++){ const a = r()*Math.PI*2, d = 4 + Math.sqrt(r())*44, x = Math.cos(a)*d, z = Math.sin(a)*d;
    let why = d < IN ? 'inner' : d <= ED ? 'domain' : 'wastes';
    if (sats.some(g => Math.hypot(g.position.x - x, g.position.z - z) < 1.7)) why = 'clear';
    if (why === 'wastes' && r() > .45) continue;
    const g = new TH.Group(); const b = bx(g,0,1,0,.8,2,.8,'#ffffff'); bx(g,0,2.1,0,1.2,.25,1.2,'#ffffff').material = b.material; g.position.set(x,0,z); g.userData = {why, b, t0: why === 'inner' ? 3 + r()*4 : why === 'domain' ? 8 + r()*4 : why === 'wastes' ? 12 + r()*4 : 17 + r()*3, late: r() < .35}; g.visible = false; s.add(g); sites.push(g); }
  const mat = c => new TH.MeshLambertMaterial({color:c});
  const MA = {am:mat('#b07ce8'), dec:mat('#8a7a86'), no:new TH.MeshBasicMaterial({color:'#ff5a5a', transparent:true, opacity:.8}), late:mat('#6f6270')};
  const L = L5(6), H = hudL('');
  return filmOf(s, [...L, H], 34, [
    [0,'One domain seen from above: the Eyrie in the middle, its satellites around it, the domain edge 8,000 blocks out.'],
    [3,'No End City starts inside 0.8 of the domain radius: never on the Eyrie, never among its satellites.'],
    [8,'Between 0.8 and 1.15 of the radius, the domain’s outer edge, cities generate as Domain Cities while the dragon lives.'],
    [12,'Beyond 1.15, out in the Wastes, every city is a Decaying City.'],
    [17,'None starts within 200 blocks of a satellite island’s edge. A First well site gives way instead: where a city took the ground, the well is not there.'],
    [21,'Kill the dragon and the band changes. For 10 days new cities there still come out as Domain Cities.'],
    [26,'After that, new ones generate decayed, and the ones already standing decay when a player comes near.']],
    t => ({p:kf([[0,0,84,46],[8,16,74,42],[16,0,84,46],[22,-14,72,40],[34,0,84,46]],t), t:V3(0,0,4)}),
    function(T){
      const t = this.ft, dead = t > 21, late = t > 26;
      dr.visible = !dead; dr.position.set(Math.cos(T*.6)*3, 3, Math.sin(T*.6)*3); dr.rotation.y = -T*.6; dr.userData.anim(T);
      dom.material.opacity = dead ? .12 : .35;
      sites.forEach(g => { const u = g.userData; g.visible = t > u.t0 && !(u.why === 'inner' && t > u.t0 + 1.6) && !(u.why === 'clear' && t > u.t0 + 1.6);
        g.scale.setScalar(Math.min(1, (t - u.t0)*3));
        const m = u.why === 'inner' || u.why === 'clear' ? MA.no : u.why === 'wastes' ? MA.dec : late && u.late ? MA.late : late ? MA.dec : MA.am;
        g.children.forEach(c => c.material = m); });
      L.forEach(l => l.hide = true);
      lab(L,0,'Eyrie',0,3,0);
      if (t > 3) lab(L,1,'0.8 × radius: no cities inside',0,.3,IN);
      if (t > 8) lab(L,2, dead ? (late ? 'The band: Decaying from day 10' : 'The band: Domain Cities for 10 more days') : '0.8 to 1.15: Domain Cities',ED*.7,.3,ED*.72);
      if (t > 12) lab(L,3,'The Wastes: Decaying Cities',-38,.3,20);
      if (t > 17) lab(L,5,'Satellite: 200 clear',sats[0].position.clone().add(V3(0,1.4,0)));
      H.t = dead ? (late ? 'Dragon dead · day 10 and after' : 'Dragon dead · days 0 to 10') : 'Dragon alive';
    }, {cam:{fov:45}});
};

// Decay up close: five short films.
SC.cities_bits = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:20, y0:-4, h:16, n:90, seed:65});
  const floor = (g, w, d, col) => { const vb = new VB(); for (let x=-w;x<=w;x++) for (let z=-d;z<=d;z++){ const r = hn(x,z,5); vb.add(x,0,z, col ? col(x,z,r) : r < .35 ? P.crum : r < .4 ? P.crum2 : P.pur); vb.add(x,-1,z,P.pur2); } vb.build(g); };
  const heap = g => { const h = new TH.Group(); W.blk(h,'fragment_rubble',0,.5,0); g.add(h); return h; };
  const defs = {
    rubble:{name:'Fragment Rubble', cam:{t:V3(0,1,0), d:14}, build(g){ floor(g,4,3); this.h1 = heap(g); this.h1.position.set(-1.5,.5,0); this.h2 = heap(g); this.h2.position.set(2,.5,0);
        this.hole = bx(g,2,0,0,1.02,1.02,1.02,'#0b0716'); this.pl = holder(); g.add(this.pl);
        this.loot = ['amethyst','breath','first-liquid'].map(n => { const m = itemModel(n === 'amethyst' ? 'ct-fragment' : n === 'breath' ? 'ct-xpbottle' : 'ct-glowstone', .045); g.add(m); return m; }); this.b = burst(g,'#c9b6d8'); },
      film:{dur:18, steps:[[0,'Fragment Rubble: a low heap on a Decaying City floor. About 1 open floor spot in 100 holds one.'],[3,'Break it and it gives what the city left behind: one or two rolls of fragments, XP bottles, glowstone, redstone, chorus, now and then breath or sealed First Liquid.'],[9,'It needs floor under it. Knock the floor away and the heap tumbles, giving up its loot once.'],[14,'An explosion that destroys it gives nothing. A city’s loot lies in the world as blocks, never as loose items.']],
        cam:t => ({p:kf([[0,5,5,9],[8,1,4,7],[12,6,4,6],[18,5,6,9]],t), t:kf([[0,0,.5,0],[8,-1.5,.5,0],[12,2,0,0],[18,0,.5,0]],t)})},
      upd(t,T,L){ const k = this.pl; k.position.copy(kf([[0,-4,.5,2],[3,-2.4,.5,1.2],[9,-2.4,.5,1.2],[11,1.2,.5,1.4],[18,1.2,.5,1.4]],t)); k.rotation.y = t < 9 ? 2.4 : 3.6; k.userData.walk(T, (t>1&&t<3)||(t>9&&t<11));
        this.h1.visible = t < 4; showBurst(this.b, V3(-1.5,.8,0), (t-4)/.6);
        this.loot.forEach((m,i) => { m.visible = t > 4 && t < 8.5; const u = cl((t-4)/1.2); m.position.copy(arc(V3(-1.5,.6,0), V3(-1.5 + (i-1)*.9, .6, .9), u, 1.2)); m.position.y += Math.sin(T*2+i)*.06; m.rotation.y = T; });
        const fallU = cl((t-11.5)/1.2); this.hole.visible = t > 11; this.h2.position.y = .5 - fallU*6; this.h2.rotation.z = fallU*2; this.h2.visible = fallU < 1;
        lab(L,0, t < 9 ? 'Fragment Rubble' : 'Floor knocked away: the heap tumbles', t < 9 ? V3(-1.5,1.4,0) : V3(2,1.6,0)); L[1].hide = !(t > 4 && t < 8.5); if (!L[1].hide) lab(L,1,'Fragment, XP bottle, glowstone',-1.5,2.4,.9); }},
    pools:{name:'Tear pools', cam:{t:V3(0,0,0), d:14}, build(g){ floor(g,4,4,(x,z,r) => r < .35 ? P.crum : P.pur); this.pool = []; for (const [x,z] of [[0,0],[1,0],[0,1],[1,1]]){ const m = tears(g,x,0,z,1.01,1.01,1.01,1); this.pool.push(m); }
        this.surf = tears(g,.5,.4,.5,2,.04,2,.6); this.alt = altarObj(g, RUNE.efficiency[1]); this.alt.position.set(-2.5,.5,-2.5); this.alt.scale.setScalar(.8); this.hp = heap(g); this.hp.position.set(3,.5,-2); this.pl = holder(); g.add(this.pl); this.bot = itemModel('void-tears',.05); g.add(this.bot); },
      film:{dur:16, steps:[[0,'On a Decaying City’s base floor, about one 2×2 patch in eight has void tears seeping up through it.'],[4,'Only where the floor holds them: floor on all four sides and solid ground or floor below, so a pool never spills.'],[8,'Never beside the altar, and rubble and sculk veins never sit on a pool.'],[11,'A pool is a source: fill a bottle with Void Tears, the brewing base for Dimensional Phase.']],
        cam:t => ({p:kf([[0,6,6,8],[8,2,5,8],[16,6,6,8]],t), t:V3(.5,0,.5)})},
      upd(t,T,L){ const u = cl(t/3); this.pl.visible = t > 9.5; this.pool.forEach((m,i) => { m.scale.y = .2 + u*.81; m.position.y = -.4 + u*.4; }); this.surf.visible = u > .9; this.surf.position.y = .52 + Math.sin(T*2)*.02; this.alt.userData.cr.rotation.y = T;
        this.pl.position.copy(kf([[0,4,.5,-3],[10,4,.5,-3],[11.5,2.4,.5,-.4],[16,2.4,.5,-.4]],t)); this.pl.rotation.y = -1.2; this.pl.userData.walk(T, t > 10 && t < 11.5);
        this.bot.visible = t > 12.5; this.bot.position.copy(this.pl.position).add(V3(.3,1.5,.2)); this.bot.rotation.y = T;
        lab(L,0,'Void tears, a 2×2 pool',.5,1.4,.5); lab(L,1,'The altar stays on dry floor',-2.5,2.2,-2.5); lab(L,2,'Rubble: never on a pool',3,1.4,-2); }},
    first:{name:'First stonework', cam:{t:V3(0,2,0), d:16}, build(g){ floor(g,5,3,() => P.pur);
        this.blocks = []; for (let x=-4;x<=3;x++) for (let y=1;y<=4;y++){ const inP = x >= 0; const r2 = hn(x,y,9); const m = W.blk(g,P.pur,x,y,-2); m.userData = {inP, to: r2 < .08 ? P.cry : r2 < .38 ? P.obs : P.esb, d:(x+5)*.2 + y*.15}; this.blocks.push(m); }
        this.patch = bx(g,1.5,2.5,-2,4.1,4.1,1.1,'#5ff2d6',{op:.15, glow:1}); this.veins = [0,1,2,3].map(i => vein(g,i*.9 - .2,.5,-.6 + (i%2)*.7)); this.f = firstModel(); this.f.scale.setScalar(.42); g.add(this.f); },
      film:{dur:18, steps:[[0,'A Decaying City’s purpur, in whole 4-block patches, has been built over by the First: 15% of patches.'],[4,'They build low, in what the End gives them: End Stone Bricks, obsidian (30%) and a few crying obsidian accents (5%). Stairs and slabs keep their shape.'],[10,'What they built stands whole: a First patch has no holes and never crumbles.'],[13,'Sculk veins lie on the floor where they walked: 30% of open spots in a patch. A ship is wreck, not a place they build.']],
        cam:t => ({p:kf([[0,-2,5,10],[9,4,6,9],[18,-2,5,10]],t), t:V3(0,2,-2)})},
      upd(t,T,L){ this.blocks.forEach(m => { const on = m.userData.inP && t > 4 + m.userData.d; setBlk(m, on ? m.userData.to : P.pur); });
        this.patch.visible = t > 2 && t < 10; this.veins.forEach((v,i) => v.visible = t > 13 + i*.5);
        this.f.position.copy(kf([[0,6,.5,.5],[12,6,.5,.5],[18,-1,.5,.5]],t)); this.f.rotation.y = -Math.PI/2; this.f.userData.anim(T);
        lab(L,0,'One 4×4×4 patch',1.5,5,-2); L[0].hide = !(t > 2 && t < 10); lab(L,1,'Plain purpur',-2.5,5,-2); lab(L,2,'A First',this.f.position.clone().add(V3(0,2.6,0))); L[2].hide = t < 12; }},
    shed:{name:'Shells crack and shed', cam:{t:V3(0,1,0), d:13}, build(g){ floor(g,4,3);
        this.a = shulkerModel({cracked:true, col:'#8a6e8a', col2:'#6a556a'}); this.a.position.set(-1.5,.5,0); g.add(this.a); this.b = shelllessModel(); this.b.scale.setScalar(.8); g.add(this.b);
        this.c = shulkerModel({cracked:true, col:'#8a6e8a', col2:'#6a556a'}); this.c.position.set(2,.5,-1); g.add(this.c);
        this.sh = [itemModel('ct-cracked-shell',.05), itemModel('ct-cracked-shell',.05), itemModel('ct-cracked-shell',.05)]; this.sh.forEach(m => g.add(m)); this.whole = itemModel('ct-shell',.06); g.add(this.whole);
        this.pl = holder(); g.add(this.pl); hold(this.pl, itemModel('sword',.04)); this.bk = burst(g,'#e6bcd0'); },
      film:{dur:22, steps:[[0,'A Decaying City’s shulkers wear cracked shells. Half of them have already shed when the city generates.'],[4,'Shedding: the cracked shell falls where it sat, and the soft body squeezes out as a Shellless Shulker. It walks and leaps, and bites instead of shooting.'],[11,'Kill one still in its cracked shell and it drops a Cracked Shulker Shell, never a whole one. The shulkers it splits into are cracked too.'],[17,'Two cracked shells make one whole Shulker Shell, for boxes and Rift Gates.']],
        cam:t => ({p:kf([[0,4,4,7],[10,0,4,7],[16,5,4,5],[22,0,3,5]],t), t:kf([[0,-1,1,0],[10,0,1,0],[16,2,1,-1],[22,0,1.5,1]],t)})},
      upd(t,T,L){ const sh = t > 4.5; this.a.visible = !sh; this.a.userData.anim(T);
        const u = cl((t-4.5)/1.5); this.b.visible = sh; this.b.position.set(-1.5 + u*1.2, .5, u*.8); this.b.userData.anim(T); if (t > 6.5) this.b.position.y = .5 + Math.abs(Math.sin(T*3))*.4;
        this.sh[0].visible = sh && t < 17; this.sh[0].position.set(-1.8,.7 + Math.sin(T*2)*.05,-.2); this.sh[0].rotation.y = T;
        this.pl.position.copy(kf([[0,4,.5,2],[11,4,.5,2],[12.5,3,.5,.3],[16,3,.5,.3],[17,.6,.5,1.4],[22,.6,.5,1.4]],t)); this.pl.rotation.y = t < 16 ? -2.4 : 3.6; this.pl.userData.walk(T, (t>11&&t<12.5)||(t>16&&t<17));
        this.c.visible = t < 14; this.c.userData.anim(T); showBurst(this.bk, V3(2,1,-1), (t-14)/.6);
        this.sh[1].visible = t > 14.2 && t < 17; this.sh[1].position.set(2,.7,-1); this.sh[1].rotation.y = T;
        const m = cl((t-17.5)/1.5); [this.sh[0], this.sh[1]].forEach((x,i) => { if (t > 17){ x.visible = m < 1; x.position.copy(vlerp(i ? V3(2,.7,-1) : V3(-1.8,.7,-.2), V3(.2,2.6,1), m)); } });
        this.whole.visible = m >= 1; this.whole.position.set(.2,2.6 + Math.sin(T*2)*.08,1); this.whole.rotation.y = T;
        L.forEach(l => l.hide = true); if (t < 4.5) lab(L,0,'Cracked shell',-1.5,2.2,0); if (sh && t < 11) { lab(L,0,'Shellless Shulker',this.b.position.clone().add(V3(0,1.8,0))); lab(L,1,'Cracked Shulker Shell',-1.8,1.6,-.2); }
        if (t > 11 && t < 17) lab(L,2,'Killed in its cracked shell: a cracked shell',2,2.4,-1); if (t > 19) lab(L,3,'2 cracked = 1 Shulker Shell',.2,3.6,1); }},
    crumbled:{name:'Crumbled Purpur', cam:{t:V3(0,1,0), d:12}, build(g){ floor(g,4,2,() => P.pur);
        const sh = [['purpur_block','crumbled_purpur',[.5]],['purpur_pillar','crumbled_purpur_pillar',[.5,1.5]],['purpur_stairs','crumbled_purpur_stairs',[.5]],['purpur_slab','crumbled_purpur_slab',[.5]]];
        this.p = sh.map(([a,b,ys],i) => { const gg = new TH.Group(); gg.position.set(-3 + i*2,.5,0); ys.forEach(y => W.blk(gg,a,0,y,0,{ry:Math.PI})); gg.userData = {a, b}; g.add(gg); return gg; }); },
      film:{dur:12, steps:[[0,'Purpur left too long without a dragon: blocks, pillars, stairs and slabs.'],[3,'Each crumbles into the same shape: Crumbled Purpur, Crumbled Purpur Pillar, Stairs and Slab. Rowen’s playtest asked for the trim to wear like the walls.'],[8,'Crumbled Purpur breaks and builds like any block. Its tooltip: “Purpur left too long without a dragon”.']],
        cam:t => ({p:kf([[0,-3,4,7],[12,3,4,7]],t), t:V3(0,1,0)})},
      upd(t,T,L){ this.p.forEach((gg,i) => { const on = t > 3 + i*.8; gg.children.forEach(c => setBlk(c, on ? gg.userData.b : gg.userData.a)); }); ['Block','Pillar','Stairs','Slab'].forEach((n,i) => lab(L,i,(t > 3 + i*.8 ? 'Crumbled ' : 'Purpur ') + n,-3 + i*2,i===1?3.2:2.2,0)); }}
  };
  return picker(s, defs, 'rubble', 6);
};

// Brewers in the cities: caged, feral, budding.
SC.cities_brewer = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:20, y0:-4, h:16, n:90, seed:66});
  const deck = (g, dec) => { const vb = new VB(); for (let x=-3;x<=3;x++) for (let z=-6;z<=6;z++){ if (Math.abs(x) > 3 - Math.max(0, Math.abs(z)-3)*.8) continue; const r = hn(x,z,3); if (dec && r < .1) continue; vb.add(x,0,z, dec && r < .5 ? P.crum : (x+z)&1 ? P.pur : P.pur2); } vb.build(g); };
  // the mod's Brewer Cage block; a broken one keeps its purpur base and a few bent bars
  const cage = (g, broken) => { const c = new TH.Group(), I = 'iron_bars';
    if (!broken) W.blk(c,'brewer_cage',0,.5,0);
    else { bx(c,0,.0625,0,1,.125,1,P.pil); [[-.47,-.47,.6],[.47,-.47,.9],[-.47,.47,.4],[0,-.47,.7]].forEach(([x,z,h]) => bx(c,x,h/2,z,.06,h,.06,I,{flat:1})); const b = bx(c,.7,.1,.3,.06,.06,.9,I,{flat:1}); b.rotation.y = .6; }
    c.scale.setScalar(1.3); g.add(c); return c; };
  const defs = {
    caged:{name:'Caged, on a Domain City ship', cam:{t:V3(0,1,0), d:9}, build(g){ deck(g); this.c = cage(g); this.b = brewerModel(); this.b.scale.setScalar(.66); this.b.position.y = .1; g.add(this.b);
        this.pl = holder(); this.pl.position.set(2.3,.5,-.9); this.pl.rotation.y = -1.95; g.add(this.pl); this.in = itemModel('ct-sugar',.04); g.add(this.in); this.cl = [0,1,2].map(() => { const m = itemModel('ct-clump',.04); g.add(m); return m; }); this.bt = itemModel('ct-potion',.045); g.add(this.bt); },
      film:{dur:24, steps:[[0,'A Domain City’s ship keeps its End Brewer in a cage where the brewing stand stood. Using the cage uses the Brewer inside: it brews through the bars.'],[3,'Feed it one ingredient. No awkward base, no fuel: it mixes the ingredient into an awkward potion itself.'],[6,'A brew takes 400 ticks, 20 seconds. In a living domain, with breath in the air, it brews twice as fast.'],[13,'Then it holds three sticky clumps of the potion. An empty hand takes one at a time.'],[18,'A clump bottled with a glass bottle becomes a potion whose lasting effects last 1.5 times as long. Break the cage and the Brewer is free.']],
        cam:t => ({p:kf([[0,4,3,5],[12,-3,3,5],[24,4,3,5]],t), t:V3(0,.9,0)})},
      upd(t,T,L){ this.b.userData.anim(T*(t > 4 && t < 13 ? 3 : 1)); this.pl.userData.walk(T,false);
        this.in.visible = t > 3 && t < 4.5; this.in.position.copy(vlerp(V3(1.9,1.5,-.6), V3(0,.8,0), cl((t-3)/1.4))); this.in.rotation.y = T*3;
        const p = cl((t-4.5)/8.5), n = t < 13 ? 0 : 3 - Math.min(3, Math.floor((t-14)/1.4));
        this.cl.forEach((m,i) => { m.visible = t > 13 && i < n; m.position.set(Math.cos(T + i*2.1)*.35, 1.2 + i*.12, Math.sin(T + i*2.1)*.35); m.rotation.y = T; });
        this.bt.visible = t > 18.5; this.bt.position.set(1.9,1.6,-.5); this.bt.rotation.y = T;
        lab(L,0, t < 4.5 ? 'Caged End Brewer: feed one ingredient' : t < 13 ? `Brewing: ${Math.round(p*100)}% (in a domain, 10 s)` : t < 18.5 ? `Clumps: ${n}` : 'Bottled: effects last 1.5×',0,2.2,0); lab(L,1,'You',this.pl.position.clone().add(V3(0,2.4,0))); }},
    feral:{name:'Feral, in a Decaying City', cam:{t:V3(0,1,0), d:12}, build(g){ deck(g, true); cage(g, true); this.b = brewerModel(); this.b.scale.setScalar(.62); g.add(this.b); this.r = ringMesh(g, 8, '#ff7a7a', .5, .06); this.r.position.y = .55;
        this.pl = holder(); g.add(this.pl); this.fr = itemModel('chorus',.04); hold(this.pl, this.fr); this.hb = burst(g,'#ffd6f1'); },
      film:{dur:22, steps:[[0,'A Decaying City’s cage is broken open, and its Brewer has gone feral.'],[3,'A feral Brewer runs from any player within 8 blocks.'],[9,'A Chorus Fruit calms it: it settles, and shows off its bulb to whoever calmed it. A lead does it too, once it is led home.'],[16,'Calm, it brews like any Brewer. Feral, it will not take an ingredient at all.']],
        cam:t => ({p:kf([[0,7,8,10],[10,3,6,8],[22,6,7,9]],t), t:kf([[0,0,.5,-1],[10,0,.5,-2],[22,0,.5,-1]],t)})},
      upd(t,T,L){ const pp = kf([[0,0,.5,7],[3,0,.5,5],[8,0,.5,1],[10,0,.5,-.5],[22,0,.5,-.5]],t); this.pl.position.copy(pp); this.pl.rotation.y = Math.PI; this.pl.userData.walk(T, t > 3 && t < 10);
        const flee = t > 3 && t < 10.5, bz = flee ? lerp(-1, -4.6, cl((t-3)/4)) : t < 3 ? 0 : -4.6; this.b.position.set(Math.sin(T*4)*(flee ? .25 : 0), .1 + (t > 11 && t < 13 ? Math.abs(Math.sin(T*6))*.4 : 0), bz); this.b.userData.anim(T*(flee?3:1));
        this.r.position.set(pp.x, .55, pp.z); this.r.visible = t < 10.5; this.fr.visible = t < 10.6; showBurst(this.hb, V3(0,1,-4.6), (t-10.6)/.8);
        lab(L,0, t < 10.5 ? (flee ? 'Feral: it runs from you' : 'Feral End Brewer') : 'Calmed: it shows off its bulb', this.b.position.clone().add(V3(0,1.6,0))); lab(L,1,'8 blocks',pp.x + 5.6,.8,pp.z + 5.6); L[1].hide = t > 10.5; lab(L,2,'Broken cage',.4,1.4,.4); }},
    bud:{name:'Budding', cam:{t:V3(0,1,0), d:9}, build(g){ deck(g); this.b = brewerModel(); this.b.scale.setScalar(.66); g.add(this.b); this.baby = brewerModel(); g.add(this.baby); this.res = itemModel('ct-residue',.04); g.add(this.res); this.pl = holder(); this.pl.position.set(2.3,.5,-.9); this.pl.rotation.y = -1.95; g.add(this.pl); },
      film:{dur:18, steps:[[0,'Every brew leaves Brewer Residue. With a glass bottle it makes an Awkward Potion.'],[4,'Feed a Brewer its own residue and it brews itself: the brew ends in a bud, not clumps.'],[9,'A baby Brewer buds off beside it. It is too small to brew, and grows up in a day.'],[14,'A Brewer buds once a day at most, so a ship’s Brewer can become a whole cellar.']],
        cam:t => ({p:kf([[0,3,3,5],[18,-3,3,5]],t), t:V3(0,.8,0)})},
      upd(t,T,L){ this.b.userData.anim(T*(t>5&&t<9?3:1)); this.pl.userData.walk(T,false); this.res.visible = t > 4 && t < 5.5; this.res.position.copy(vlerp(V3(1.9,1.5,-.6), V3(0,.8,0), cl((t-4)/1.4)));
        const g2 = cl((t-9)/1.5); this.baby.visible = t > 9; this.baby.scale.setScalar(.12 + g2*.12 + cl((t-14)/4)*.1); this.baby.position.set(.9*g2,.05,-.4*g2); this.baby.userData.anim(T*1.5);
        lab(L,0, t < 9 ? (t < 5 ? 'Brewer Residue' : 'Brewing itself') : 'A bud: young, too small to brew', t < 9 ? V3(0,2,0) : V3(.9,1.2,-.4)); }}
  };
  return picker(s, defs, 'caged', 4);
};

// The loot tables, as fountains out of a vault. Shares are "at least one in a vault" from the mod's tables.
SC.cities_loot = () => {
  const s = new TH.Scene(); lights(s,.85,.8); atmos(s,{R:16, y0:-2, h:12, n:80, seed:67});
  const vb = new VB(); island(vb,0,-1,0,6,C.es,68); vb.build(s);
  const T_ = {
    domain:['Domain City vault',[['void-enchantment','Void Enchantment 24%'],['ct-xpbottle','XP bottles 31%'],['pearl','Ender Pearls 20%'],['smithing','Spire trim 13%'],['ct-shell','Shulker Shell 17%'],['book-homing','Homing 8.5%'],['book-pinning','Pinning I–III 8.5%'],['drifting-eye','Drifting Eye, bonus 20%'],['ct-book','Enchanted book, bonus 8%']], 'guarded'],
    top:['Top vault',[['void-enchantment','Void Enchantment, sure'],['void-enchantment','+ another 36%'],['ct-xpbottle','XP bottles 45%'],['pearl','Ender Pearls 31%'],['smithing','Anchored template 13%'],['book-homing','Homing 13%'],['book-pinning','Pinning 13%'],['drifting-eye','Drifting Eye, bonus 20%'],['ct-book','Enchanted book, bonus 25%']], 'guarded'],
    decaying:['Cracked Vault (Decaying City)',[['ct-xpbottle','XP bottles 30%'],['ct-glowstone','Glowstone 24%'],['chorus','Chorus Fruit 15%'],['breath','Dragon’s Breath 12%'],['ct-fragment','Architectural Fragment 12%'],['first-liquid','Sealed First Liquid 9%'],['void-enchantment','Void Enchantment 6%'],['respawn-anchor','End Respawn Anchor, bonus 8%'],['ct-book','Enchanted book, bonus 5%']], 'cracked'],
    rubble:['Fragment Rubble',[['ct-xpbottle','XP bottles 33%'],['ct-fragment','Fragment 28%'],['ct-glowstone','Glowstone 28%'],['ct-redstone','Redstone 23%'],['chorus','Chorus Fruit 17%'],['breath','Dragon’s Breath 6%'],['first-liquid','Sealed First Liquid 6%']], 'rubble'],
    eyrie:['Eyrie Vault',[['portal','Rift Gate, sure'],['drifting-eye','Drifting Ender Eye, sure'],['first-liquid','Sealed First Liquid, sure'],['void-enchantment','Void Enchantment 64%'],['dragon-scale','Dragon Scales ×2–4, 64%'],['smithing','Spire trim 36%'],['ct-book','Enchanted book 50%'],['music-disc','Music disc Lattice 12%']], 'eyrie'],
    ruin:['The Keeper’s vault',[['chart','Keeper’s Survey, sure'],['trial-key','Threshold Key back, unbound'],['portal','Rift Gate, sure'],['pearl','Ender Pearls'],['eye','An Eye of Ender'],['diamond','A diamond, rarely'],['book-voidstep','Rare Void book 15%'],['music-disc','Music disc Lattice 8%']], 'ruin'],
    crypt:['A crypt’s reliquary',[['ct-xpbottle','XP bottles 34%'],['void-enchantment','Void Enchantment 26%'],['ct-fragment','Fragments ×2–4, 26%'],['ct-shell','Shulker Shell 26%'],['first-liquid','Sealed First Liquid 18%'],['pearl','Pearls 43% (or First Liquid, popped chorus)'],['drifting-eye','Drifting Eye, bonus 10%'],['ct-book','Enchanted book, bonus 5%']], 'cracked']
  };
  const defs = {};
  for (const [k,[name, items, kind]] of Object.entries(T_)) defs[k] = {name, cam:{t:V3(0,2,0), d:13, el:.3}, build(g){
      if (kind === 'rubble'){ const h = new TH.Group(); W.blk(h,'fragment_rubble',0,.5,0,{s:1.4}); h.position.y = .5; g.add(h); this.v = {g:h}; }
      else { this.v = vaultObj(g,0,1,0,0,{eyrie:'eyrie_vault', ruin:'ruin_vault'}[kind] || (name === 'Top vault' ? 'top_vault' : 'guarded_vault')); this.v.set(kind === 'cracked' ? 'cracked' : 'open'); }
      this.it = items.map(([ic]) => { const m = itemModel(ic,.075); g.add(m); return m; }); },
    upd(t,T,L){ const n = this.it.length; this.it.forEach((m,i) => { const a = i/n*Math.PI*2 + T*.25, u = cl(((T*.5 - i*.18) % 4)/1.2); const r = 3 + (i%2)*1.6;
        m.position.set(Math.cos(a)*r*u, 1.4 + Math.sin(u*Math.PI)*1.2 + (i%3)*.9, Math.sin(a)*r*u); m.rotation.y = T + i; m.visible = true;
        lab(L,i,items[i][1],m.position.clone().add(V3(0,.8,0))); });
      for (let i=n;i<9;i++) L[i].hide = true; lab(L,9,name,0,3.4,0); }};
  const S = picker(s, defs, 'domain', 10); S.cam = {target:V3(0,2,0), dist:13, el:.3, az:.6, min:5, max:40}; return S;
};

// The Custodian on its own model (the GeckoLib rig, loaded like the models chapter's), keeping a Domain City's top vault.
function cuSample(k, t){
  if (k.length === 1 || t <= k[0][0]) return k[0][1];
  const z = k[k.length-1]; if (t >= z[0]) return z[1];
  let i = 0; while (k[i+1][0] < t) i++;
  const a = k[i], b = k[i+1], u = (t - a[0])/(b[0] - a[0]);
  if (a[2] === 2) return a[1];
  return a[1].map((x,j) => x + (b[1][j] - x)*u);
}
function cuRig(id, fallback){
  const g = new TH.Group(), hold_ = new TH.Group(), root = new TH.Group(); hold_.rotation.y = Math.PI; root.scale.setScalar(1/16); hold_.add(root); g.add(hold_);
  const fb = fallback ? fallback() : null; if (fb) g.add(fb);
  const r = {g, M:null, a:null, t:0, pose(name, t){ r.a = name; r.t = t; if (!r.M) return; const B = r.M.bones;
      for (const n in B){ const q = B[n], s0 = r.M.rest[n]; q.position.copy(s0.p); q.rotation.copy(s0.r); q.scale.set(1,1,1); }
      const a = r.M.D.anims.find(x => x.n === name); if (!a) return;
      const tm = a.loop === 'loop' ? t % a.len : Math.min(Math.max(0,t), a.len), rad = TH.MathUtils.degToRad;
      for (const b of a.bones){ const q = B[b.n]; if (!q) continue;
        if (b.ch.rotation){ const v = cuSample(b.ch.rotation, tm); q.rotation.x += rad(v[0]); q.rotation.y += rad(v[1]); q.rotation.z += rad(v[2]); }
        if (b.ch.position){ const v = cuSample(b.ch.position, tm); q.position.x += v[0]; q.position.y += v[1]; q.position.z += v[2]; }
        if (b.ch.scale){ const v = cuSample(b.ch.scale, tm); q.scale.set(Math.max(v[0],1e-4), Math.max(v[1],1e-4), Math.max(v[2],1e-4)); } } }};
  W.mobLoad(id, D => { if (!D) return; r.M = W.mobBuild(D, id, root); r.M.D = D; if (fb) fb.visible = false; r.pose(r.a || D.anims[0].n, r.t); });
  return r;
}
SC.cities_custodian = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#140e20'); lights(s,.75,.8);
  const vb = new VB();
  for (let x=-7;x<=7;x++) for (let z=-7;z<=7;z++){ vb.add(x,0,z, (x+z)&1 ? P.pur : P.pur2); if (z === -7 || x === -7) for (let y=1;y<=4;y++) if (!(y > 1 && y < 4 && (x === 0 || z === 0))) vb.add(x,y,z, y === 4 ? P.pil : P.pur); }
  vb.build(s);
  for (const [x,z] of [[-7,0],[0,-7]]) bx(s,x,2.5,z,x ? .2 : 1,2,x ? 1 : .2,P.glP);
  const v = vaultObj(s,0,1,-5.6,0,'top_vault'); const fall = burst(s,'#ffd27a');
  const K = cuRig('custodian', () => { const f = W.custodianModel(); return f; }); s.add(K.g);
  const A = holder('#3d7fd0'), B = holder('#d0703d'); s.add(A, B); hold(B, itemModel('sword',.04));
  const glowP = bx(s,0,0,0,1.2,2.6,1.2,'#b57cff',{glow:1, op:.25, add:1});
  const sight = beamMesh(s,'#fff2c0',.04), bl = burst(s,'#c58cff'), hit = burst(s,'#ffffff');
  const L = L5(4), H = hudL('');
  const KP = [[0,0,.5,-3.6],[5,0,.5,-3.6],[8.5,0,.5,-1.6],[9.6,0,.5,-1.6],[9.7,3.6,.5,2.4],[17,3.6,.5,2.4],[20,2.6,.5,.8],[28,2.6,.5,.8]];
  const seq = [[0,'idle_tend'],[4,'idle_watched'],[5,'walk'],[8.5,'idle_watched'],[9,'windup'],[9.4,'blink_out'],[9.7,'arrive'],[10.45,'open'],[12,'attack'],[13.2,'idle_watched'],[17,'walk'],[20,'windup'],[20.4,'blink_out'],[20.6,'arrive'],[21.3,'open'],[22.6,'death']];
  return filmOf(s, [...L, H], 28, [
    [0,'The top room of a Domain City’s tallest tower. The Custodian tends its vault: a First its city set rigid.'],
    [3,'Open anything in its tower and it turns on you. Its vault stays chained while it lives.'],
    [4.5,'While the one it hunts watches it, its plates stay shut: it walks at about a third of its speed and takes only 30% of any damage.'],
    [8.5,'Look away and violet light leaks from its plates for 8 ticks. Miss that, and it blinks to you…'],
    [9.7,'…and lands with its plates open for 30 ticks. Now it takes full damage. A friend strikes.'],
    [12,'Then its slab arm swings: 11 damage, and a shove.'],
    [13.2,'Only its quarry’s gaze holds it shut. Keep watching while your friend works round it; it has half its health again for each extra player.'],
    [22.6,'It crumbles: 40 XP, nothing else, and the top vault’s chains fall away.']],
    t => ({p:kf([[0,8,7,9],[9,9,6,10],[13,6,5,11],[22,7,6,10],[28,6,7,10]],t), t:kf([[0,0,1.6,-3],[9,1.5,1.6,0],[22,1,1.6,-1],[28,0,1.4,-3]],t)}),
    function(T){
      const t = this.ft, p = kf(KP, t); K.g.position.copy(p);
      let k = seq[0]; for (const e of seq) if (t >= e[0]) k = e; K.pose(k[1], t - k[0]);
      const ap = V3(4.2,.5,4.2), bp = kf([[0,-5,.5,5],[9,-5,.5,5],[10.2,2.2,.5,3.6],[13,1.6,.5,1.6],[22,1.6,.5,1.6],[28,1.6,.5,1.6]],t);
      A.position.copy(ap); B.position.copy(bp);
      const watching = !(t > 8.4 && t < 9.8) && !(t > 19.6 && t < 20.7) && t > 3;
      A.rotation.y = watching ? Math.atan2(p.x - ap.x, p.z - ap.z) : Math.atan2(p.x - ap.x, p.z - ap.z) + 1.8; B.rotation.y = Math.atan2(p.x - bp.x, p.z - bp.z);
      if (t > 3) K.g.rotation.y = Math.atan2(ap.x - p.x, ap.z - p.z);
      A.userData.walk(T, false); B.userData.walk(T, t > 9 && t < 13);
      K.g.visible = t < 25.6 && !(t > 9.55 && t < 9.7) && !(t > 20.5 && t < 20.6);
      glowP.visible = (t > 9 && t < 9.5) || (t > 20 && t < 20.5); glowP.position.copy(p).add(V3(0,1.6,0));
      sight.visible = watching && t < 22.6; beamBetween(sight, ap.clone().add(V3(0,1.6,0)), p.clone().add(V3(0,1.8,0)));
      showBurst(bl, p.clone().add(V3(0,1.4,0)), (t - 9.7)/.6); showBurst(hit, p.clone().add(V3(0,1.4,0)), (t - 11)/.5);
      v.set(t > 23.5 ? (t < 24.5 ? 'falling' : 'open') : 'sealed', cl(t - 23.5)); showBurst(fall, V3(0,1.4,-5), (t - 23.6)/.8);
      L.forEach(l => l.hide = true);
      lab(L,0, t < 3 ? 'The Custodian, tending' : t > 22.6 ? 'It crumbles · 40 XP' : (t > 9.7 && t < 12) || (t > 20.6 && t < 22.6) ? 'Open: full damage' : (t > 8.4 && t < 9.7) ? 'Unwatched: plates glowing' : 'Watched: shut, slow, 30% damage', p.clone().add(V3(0,3.6,0)));
      lab(L,1, t > 24 ? 'Top vault: free' : 'Top vault: “its Custodian still keeps it”',0,2.4,-5.6);
      if (t > 3 && t < 22.6) lab(L,2, watching ? 'Its quarry: watching' : 'Its quarry: looking away', ap.clone().add(V3(0,2.6,0)));
      if (t > 9.7 && t < 13) lab(L,3,'A friend strikes',bp.clone().add(V3(0,2.6,0)));
      H.t = 'A Domain City’s top room';
    }, {cam:{fov:50}});
};

// Relays: deposit and take, shared in a domain, a fallen domain, the panel at home, the Ender Bundle.
SC.cities_relay = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:24, y0:-4, h:16, n:100, seed:69});
  const shrine = (g, x, z) => { const vb = new VB(); island(vb,x,-1,z,5,C.es,70+x); for (let dx=-2;dx<=2;dx++) for (let dz=-2;dz<=2;dz++) vb.add(x+dx,0,z+dz,P.esb); vb.add(x,0,z,P.obs); vb.build(g);
    const r = new TH.Group(); W.blk(r,'ender_relay',0,0,0,{ry:Math.PI}); r.position.set(x,1,z); g.add(r);   // the mod's Ender Relay block
    for (const [dx,dz] of [[-2,-2],[2,2]]) for (const y of [1,2]) W.blk(g,P.rod,x+dx,y,z+dz); return r; };
  const list = (L, i0, x, y, z, rows, head) => { lab(L,i0,head,x,y + rows.length*.55 + .1,z); for (let k=0;k<5;k++){ const r = rows[rows.length-1-k]; if (r) lab(L,i0+1+k,r,x,y + (rows.length-1-k)*.55,z); else L[i0+1+k].hide = true; } };
  const fly = (m, a, b, u, h=1.2) => { m.position.copy(arc(a, b, u, h)); m.visible = u > 0 && u < 1; };
  const defs = {
    wastes:{name:'A Relay in the Wastes', build(g){ this.r = shrine(g,0,0); this.pl = holder(); g.add(this.pl); this.it = ['pearl','chorus','dragon-scale'].map(n => { const m = itemModel(n,.045); g.add(m); return m; }); this.b = burst(g,'#3fd0b0'); },
      film:{dur:22, steps:[[0,'Ender Relays generate on End islands, in domains and the Wastes alike, never within 256 blocks of an Eyrie: a dais of end stone bricks, an obsidian heart, two end rods to find it by.'],[4,'Crouch and use it: the held stack goes in. Out here it goes to your own Relay store.'],[11,'A store keeps kinds of item with counts, not slots: up to 1,728 items and 256 kinds. A kind you add again moves to the top.'],[15,'Use it without crouching and it hands back up to a stack of the latest kind. No screen at the Relay.'],[19,'It refuses a shulker box or bundle with things inside.']],
        cam:t => ({p:kf([[0,8,6,10],[10,4,4,7],[22,7,5,9]],t), t:V3(0,1.6,0)})},
      upd(t,T,L){ const pl = this.pl; pl.position.set(2,.5,2); pl.rotation.y = -2.36; pl.scale.y = (t > 4 && t < 12) ? .85 : 1; pl.userData.walk(T,false);
        const R0 = V3(1.6,1.6,1.6), RR = V3(0,1.6,0); [[5,'pearl'],[7.5,'chorus'],[10,'dragon-scale']].forEach(([at],i) => fly(this.it[i], R0, RR, cl((t-at)/1)));
        if (t > 15) fly(this.it[2], RR, R0, cl((t-15)/1)); showBurst(this.b, RR, (t-6)/.5);
        const rows = []; if (t > 6) rows.push('Ender Pearl × 16'); if (t > 8.5) rows.push('Chorus Fruit × 40'); if (t > 11 && t < 16) rows.push('Dragon Scale × 3');
        const tot = (t > 6 ? 16 : 0) + (t > 8.5 ? 40 : 0) + (t > 11 && t < 16 ? 3 : 0);
        list(L,0,-2.6,1.6,0,rows,`Your Relay: ${tot} of 1,728`); lab(L,6, t < 15 ? 'Crouch + use: in' : 'Use: the latest kind out',0,3.2,0); }},
    domain:{name:'Shared in a living domain', build(g){ this.r1 = shrine(g,-6,0); this.r2 = shrine(g,6,0); this.a = holder('#3d7fd0'); this.b2 = holder('#d0703d'); g.add(this.a, this.b2); this.m = itemModel('breath',.05); g.add(this.m); this.dr = dragonModel(); this.dr.scale.setScalar(.7); g.add(this.dr); this.bm = beamMesh(g,'#3fd0b0',.06); },
      film:{dur:18, steps:[[0,'Inside a living domain every Relay shares one communal store, the domain’s. That is the default on a private server (relay.communal).'],[3,'One player puts Dragon’s Breath in at one Relay…'],[8,'…and another takes it out at a different Relay, anywhere in the same domain.'],[12,'The communal store holds 1,728 items too, for everyone in the domain together. The Ender Bundle never reaches it.']],
        cam:t => ({p:kf([[0,0,10,18],[18,0,9,16]],t), t:V3(0,1.5,0)})},
      upd(t,T,L){ this.a.position.set(-4.2,.5,1.5); this.a.rotation.y = -2.2; this.b2.position.set(4.2,.5,1.5); this.b2.rotation.y = 2.2; this.a.scale.y = t > 3 && t < 5 ? .85 : 1; [this.a,this.b2].forEach(p => p.userData.walk(T,false));
        fly(this.m, V3(-4.6,1.6,1.4), V3(-6,1.6,0), cl((t-3.5)/1)); if (t > 8.5) fly(this.m, V3(6,1.6,0), V3(4.6,1.6,1.4), cl((t-8.5)/1));
        this.bm.visible = t > 4.5 && t < 8.8; beamBetween(this.bm, V3(-6,2.2,0), V3(6,2.2,0));
        this.dr.position.set(Math.cos(T*.4)*14, 12, Math.sin(T*.4)*8 - 6); this.dr.rotation.y = -T*.4; this.dr.userData.anim(T);
        list(L,0,0,3.4,0, t > 4.5 && t < 9.4 ? ['Dragon’s Breath × 6'] : [], `The domain’s Relay, shared by all here`); lab(L,6,'Dragon alive',this.dr.position.clone().add(V3(0,2,0))); }},
    fallen:{name:'When the domain falls', build(g){ this.r = shrine(g,0,0); this.pl = holder(); g.add(this.pl); this.it = [itemModel('breath',.045), itemModel('pearl',.045)]; this.it.forEach(m => g.add(m)); this.boom = burst(g,'#c58cff'); },
      film:{dur:20, steps:[[0,'The domain’s dragon dies. Its Relays stop sharing: from now on each is personal, like one in the Wastes.'],[5,'What was left in the communal store is not lost. Use a Relay there and the fallen domain’s leftovers come out first, to whoever asks.'],[12,'Once they are gone, the same Relay hands you your own store. A crouch-use always puts into your own.']],
        cam:t => ({p:kf([[0,7,6,9],[20,5,5,8]],t), t:V3(0,1.5,0)})},
      upd(t,T,L){ this.pl.position.set(2,.5,2); this.pl.rotation.y = -2.36; this.pl.userData.walk(T,false); showBurst(this.boom, V3(0,8,-6), (t-.5)/1.2);
        fly(this.it[0], V3(0,1.6,0), V3(1.6,1.6,1.6), cl((t-6)/1)); fly(this.it[1], V3(0,1.6,0), V3(1.6,1.6,1.6), cl((t-12.5)/1));
        list(L,0,-2.6,1.6,0, t < 6.5 ? ['Dragon’s Breath × 6','Amethyst × 30'] : t < 9 ? ['Amethyst × 30'] : [], 'Left in the fallen domain’s Relay');
        lab(L,6, t < 12 ? 'Left behind in the fallen domain’s Relay' : 'From your Relay', 0, 3.2, 0); }},
    home:{name:'The panel at home', build(g){ const vb = new VB(); for (let x=-4;x<=4;x++) for (let z=-3;z<=3;z++){ vb.add(x,0,z,'spruce_planks'); } for (let x=-4;x<=4;x++) for (let y=1;y<=3;y++) vb.add(x,y,-3,'oak_planks'); vb.build(g);
        this.ec = new TH.Group(); bx(this.ec,0,0,0,.9,.7,.9,'obsidian'); this.lid = new TH.Group(); this.lid.position.set(0,.35,-.45); this.ec.add(this.lid); bx(this.lid,0,.1,.45,.92,.2,.92,'obsidian'); bx(this.ec,0,.1,.46,.15,.2,.04,'#3fd0b0',{glow:1}); this.ec.position.set(0,.85,0); g.add(this.ec);
        this.panel = new TH.Group(); bx(this.panel,0,0,0,2.2,1.4,.05,'#c6c6c6'); bx(this.panel,1.35,0,0,.5,1.4,.05,'#2a1838'); for (let i=0;i<9;i++) for (let j=0;j<3;j++) bx(this.panel,-.95+i*.22,.4-j*.25,.04,.18,.18,.02,'#8b8b8b'); this.panel.position.set(0,2.6,0); g.add(this.panel);
        this.pl = holder(); this.pl.position.set(-1.5,.5,1.7); this.pl.rotation.y = 2.42; g.add(this.pl); this.sc = itemModel('dragon-scale',.045); g.add(this.sc); },
      film:{dur:16, steps:[[0,'Back home, in any dimension: open an ender chest. The vanilla grid is unchanged.'],[3,'Beside it is the Relay panel: your own Relay store, kept through death, listed newest first. The one screen the End adds, and Rowen’s call.'],[8,'Click an entry to take a stack; click with an item to put it in. What you sent from the End is waiting.'],[12,'The server checks every click against the open menu, and the panel keeps clear of JEI, REI and EMI.']],
        cam:t => ({p:kf([[0,3,3,7],[16,2,3,6]],t), t:V3(0,1.8,0)})},
      upd(t,T,L){ this.lid.rotation.x = -cl((t-1)/1)*1.2; this.panel.visible = t > 2; this.panel.scale.setScalar(cl((t-2)/.6)); this.pl.userData.walk(T,false);
        fly(this.sc, V3(1.35,2.4,.1), V3(-1.1,1.6,1.9), cl((t-9)/1));
        list(L,0,1.35,2.1,.2, t > 3 ? (t < 9.5 ? ['Bottled Mote × 2','First Liquid × 4','Dragon Scale × 3'] : ['Bottled Mote × 2','First Liquid × 4']) : [], 'Relay'); L[0].hide = t < 3; lab(L,6,'The vanilla ender chest grid',-.3,3.6,0); L[6].hide = t < 3; }},
    bundle:{name:'The Ender Bundle', build(g){ const vb = new VB(); island(vb,0,-1,0,7,C.es,72); vb.build(g); this.pl = holder(); this.pl.position.set(0,.5,0); g.add(this.pl); hold(this.pl, itemModel('ct-bundle',.035));
        this.off = itemModel('chorus',.035); g.add(this.off); this.b = burst(g,'#3fd0b0'); },
      film:{dur:18, steps:[[0,'The Ender Bundle is a Relay you carry, on your own store. Hold it in your main hand.'],[3,'Crouch and use: the stack in your other hand goes into your Relay store. It stops putting in once the store holds 1,152 items.'],[9,'Use: the latest kind comes back out, even when the store is fuller than that. Half a second between uses.'],[13,'It never reaches a domain’s communal store, only your own. Out mining, the haul goes home without a trip.']],
        cam:t => ({p:kf([[0,4,3,6],[18,-4,3,6]],t), t:V3(0,1.4,0)})},
      upd(t,T,L){ this.pl.userData.walk(T,false); this.pl.scale.y = t > 3 && t < 8 ? .85 : 1; this.off.position.set(-.45,1.5,.3); this.off.visible = t < 4 || t > 10; this.off.rotation.y = T;
        showBurst(this.b, V3(.4,1.6,.3), t < 8 ? (t-4)/.5 : (t-10)/.5);
        lab(L,0, t < 9 ? `Your Relay: ${t > 4 ? 1104 : 1040} items (bundle fills to 1,152)` : 'From your Relay: Chorus Fruit × 64',0,3.2,0); }}
  };
  return picker(s, defs, 'wastes', 7);
};

// =====================================================================
// STRUCTURES: cutaway flythroughs
// =====================================================================
const GR = C.grass, DI = C.dirt;
// The Threshold Stronghold under an Overworld satellite, cut open from the side (z inward): the camp at the stair,
// the corridor and guardroom, the library with its lecterns, the storeroom chest, the portal room and its frame.
// (Once the Threshold Ruin, whose Keeper moved to its own dungeon in the End; the id stays struct_ruin.)
SC.struct_ruin = () => {
  const s = new TH.Scene(); s.background = W.skyBg('#5a7ab0','#1a1430'); lights(s,.85,.85);
  const vb = new VB(), F = -12, SB = 'stone_bricks', SB2 = 'cracked_stone_bricks', MOS = 'mossy_stone_bricks', OAK = 'oak_planks';
  for (let x=-8;x<=8;x++) for (let z=-14;z<=50;z++){ if (x > 0 && z > -1) continue; vb.add(x,0,z,GR); vb.add(x,-1,z,DI); }   // the surface, cut open
  for (let z=0;z<=14;z++){ const y = Math.round(-z*12/14); for (let x=-2;x<=2;x++) vb.add(x,y,z, hn(x,z,1) > .5 ? SB : SB2); for (let k=1;k<=4;k++) vb.add(-3,y+k,z, hn(z,k,4) > .8 ? MOS : SB2); for (let k=1;k<=Math.max(0,-y-1);k++) if (z % 3 === 0) vb.add(-3,y+4+k,z,DI); }
  const room = (z0, z1, hw, h, fl) => { for (let z=z0;z<=z1;z++) for (let x=-hw;x<=hw;x++){ vb.add(x,F,z, fl ? fl(x,z) : (x+z)&1 ? SB : SB2); vb.add(x,F+h+1,z, SB2); }
    for (let z=z0;z<=z1;z++) for (let y=F+1;y<=F+h;y++) vb.add(-hw-1,y,z, hn(z,y,7) > .82 ? MOS : (z % 4 === 0 ? SB2 : SB)); };
  room(15,20,2,4); room(22,30,6,6,(x,z) => (x+z)&1 ? OAK : 'spruce_planks'); room(32,36,4,4); room(38,48,6,7);
  for (let z=22;z<=30;z+=2) for (let y=F+1;y<=F+4;y++) vb.add(-6,y,z,'bookshelf');            // shelves on the far wall
  for (const zz of [21,31,37]) for (let x=-6;x<=6;x++) for (let y=F+1;y<=F+7;y++) if (Math.abs(x) > 1 || y > F+3) vb.add(x,y,zz,SB2);   // walls with doors
  for (let x=-5;x<=-3;x++) for (let z=16;z<=19;z++) vb.add(x,F,z,SB2);                          // the guardroom's floor, off the corridor's west side
  for (const [x,z] of [[-1,42],[0,42],[-1,43],[0,43]]) vb.add(x,F,z,'#05030a');
  for (const [x,z] of [[-2,42],[1,42],[-2,43],[1,43],[-1,41],[0,41],[-1,44],[0,44]]) vb.add(x,F+.6,z,'threshold_frame');
  for (const [x,z] of [[-4,40],[-4,45],[3,40],[3,45]]) vb.add(x,F,z,'lava');                 // lava pools either side
  for (let x=-3;x<=2;x++) for (let y=F+4;y<=F+7;y++) vb.add(x,y,48, (hn(x,y,9) > .55 ? P.obs : hn(x,y,3) > .5 ? P.pur : C.es));   // the mural over the frame
  vb.build(s);
  // the camp at the stair's mouth
  const tent = (x, z, ry) => { const t = new TH.Group(); t.position.set(x,.5,z); t.rotation.y = ry; for (let k=0;k<3;k++) bx(t,0,.4+k*.5,0,3-k*.9,.5,3.2,'white_wool'); s.add(t); };
  tent(-5,-8,.5); tent(4,-11,-.4); W.blk(s,'campfire',0,1,-9); bx(s,6,1.4,-5,.12,2.8,.12,'dark_oak_planks',{flat:1}); bx(s,6,2,-4.9,.8,1.6,.05,'white_wool');
  const pils = [[-3,-5],[2,-7],[-6,-11],[5,-3],[1,-12]].map(([x,z],i) => { const p = person(i === 4 ? '#3a3a40' : '#5a6470'); p.position.set(x,.5,z); s.add(p); return p; });
  const ins = [[-4,17.5],[3,26]].map(([x,z]) => { const p = person('#5a6470'); p.position.set(x,F+.5,z); s.add(p); return p; });
  const lect = [[-3,24],[2,28]].map(([x,z]) => { W.blk(s,'lectern',x,F+1,z); return bx(s,x,F+1.53,z,.5,.04,.4,'#efe6c8'); });
  const chest = new TH.Group(); bx(chest,0,0,0,.9,.8,.9,'oak_planks'); bx(chest,0,.42,0,.92,.1,.92,'spruce_planks'); chest.position.set(0,F+.9,34); s.add(chest);
  W.blk(s,'barrel',2.5,F+1,35); W.blk(s,'barrel',-2.5,F+1,33);
  W.blk(s,'spawner',4,F+1,39);   // the silverfish spawner
  const pl = holder(); s.add(pl);
  const eye = itemModel('eye',.05); s.add(eye);
  const chart = itemModel('chart',.05), surv = itemModel('chart',.05); s.add(chart, surv);
  const eyes = [0,1].map(() => bx(s,0,0,0,.4,.4,.4,'#3fae8f',{glow:1}));
  const lit = burst(s,'#7cf0d8');
  const L = L5(6), H = hudL('');
  const PP = [[0,6,.5,-14],[3,3,.5,-2],[4,0,.5,0],[8,0,F+.5,14],[10,0,F+.5,19],[13,0,F+.5,23],[16,-2,F+.5,25],[19,1,F+.5,29],[21,0,F+.5,33],[25,0,F+.5,33],[28,0,F+.5,39],[31,-.5,F+.5,41.2],[33,-.5,F+.5,42.5]];
  return filmOf(s, [...L, H], 38, [
    [0,'An Eye of Ender leads to the nearest satellite of a stronghold cluster: a small Threshold Stronghold, and pillagers have found it first. Four camp round the stair with a captain and his banner.'],
    [4,'The stair runs down from the surface to a corridor. Off its west side is the guardroom, and four more pillagers stray through the rooms.'],
    [10,'The library: shelves, and lecterns each carrying one of the builders’ five survey books. A cistern lies to one side, a map room to the other.'],
    [19,'The storeroom. Its chest always holds the Cluster Chart and a Keeper’s Survey, a map with a red X on the nearest Keeper’s dungeon out in the End.'],
    [26,'The portal room: the 2×2 frame between lava pools, the mural of the frame and its Eye above it, and a silverfish spawner, as old strongholds have.'],
    [31,'Two to four Eyes light it. Step in: you land at 8× this position, in the arrival room on the matching satellite island.'],
    [35,'One stronghold in four is the deep kind: sealed 56 blocks down, unlit and decayed, with no camp and no pillagers.']],
    t => ({p:kf([[0,24,16,-24],[4,14,4,-4],[8,12,-4,12],[10,16,-5,22],[19,14,-6,30],[21,8,-7,33],[26,12,-5,38],[31,9,-7,42],[38,14,-6,44]],t), t:kf([[0,0,-1,-6],[4,0,-4,6],[8,0,-10,16],[10,0,-9,25],[19,0,-10,30],[21,0,-11,34],[26,0,-9,44],[31,-.5,-11,42.5],[38,-.5,-10,44]],t)}),
    function(T){
      const t = this.ft, p = kf(PP, t), pp = kf(PP, t - .2);
      pl.position.copy(p); const dx = p.x - pp.x, dz = p.z - pp.z; if (Math.abs(dx) + Math.abs(dz) > .005) pl.rotation.y = Math.atan2(dx, dz); pl.userData.walk(T, Math.abs(dx) + Math.abs(dz) > .005);
      eye.visible = t < 3; eye.position.copy(arc(V3(14,3,-20), V3(0,2,0), cl(t/3), 6)); eye.rotation.y = T*3;
      pils.forEach((q,i) => { q.rotation.y = Math.sin(T*.4 + i)*1.2; q.userData.walk(T, false); });
      ins.forEach((q,i) => { q.position.z = (i ? 26 : 17.5) + Math.sin(T*.5 + i)*1.2; q.rotation.y = Math.cos(T*.5 + i) > 0 ? 0 : Math.PI; q.userData.walk(T, true); });
      lect.forEach((b,i) => b.material = M(t > 11 && t < 19 && Math.sin(T*3 + i) > 0 ? '#fff6d8' : '#efe6c8', {glow:t > 11 && t < 19 ? 1 : 0}));
      [chart, surv].forEach((m,i) => { m.visible = t > 20.5 && t < 27; m.position.set(i ? .6 : -.6, F + 2 + cl((t-20.5)/1)*.8 + Math.sin(T*2+i)*.05, 34); m.rotation.y = T; });
      eyes.forEach((m,i) => { m.visible = t > 31 + i*.6; m.position.set(i ? 0 : -1, F + 1.05, 41.5 + (i ? 0 : 1)); });
      showBurst(lit, V3(-.5,F+.6,42.5), (t-32.5)/1); pl.visible = t < 34;
      L.forEach(l => l.hide = true);
      if (t < 8) lab(L,0,'Threshold Stronghold · the pillagers’ camp',0,4,-8);
      if (t > 4 && t < 10) lab(L,1,'Guardroom',-4,F+3,17.5);
      if (t > 10 && t < 19) lab(L,0,'Library: a survey book on every lectern',0,F+6,26);
      if (t > 19 && t < 27) { lab(L,2,'Storeroom chest',0,F+2.8,34); lab(L,3,'Cluster Chart · Keeper’s Survey',chart.position.clone().add(V3(0,1,0))); }
      if (t > 26) { lab(L,4,`2×2 frame · ${t > 32.5 ? 'lit' : (t > 31.6 ? 2 : t > 31 ? 1 : 0) + ' Eyes'}`,-.5,F+2.4,42.5); lab(L,1,'Mural: the frame and its Eye',-.5,F+8.6,47.5); }
      if (t > 26 && t < 31) lab(L,2,'Silverfish spawner',4,F+2.8,39);
      H.t = t < 4 ? 'Overworld · a satellite of the cluster' : t < 10 ? 'The stair and corridor' : t < 19 ? 'The library' : t < 26 ? 'The storeroom' : t < 35 ? 'The portal room' : 'Deep strongholds: sealed, unlit, nobody home';
    });
};

// The Eyrie (1.0.0): the nest hill with its hollow and flush bedrock socket, pillars scattered round it (the side toward
// the Spire left open), the Eyrie Spire with its always-lit 3×3 portal in the forecourt, and the Eyrie Vault in its pod.
SC.struct_eyrie = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:56, y0:-6, h:44, seed:74});
  const vb = new VB(), HT = 9, SZ = -30, r = rng(75);
  // the mod's EyrieArenaPiece ground: scorched and crusted end stone in the breath zone, worn end stone round it, void slate tors
  island(vb,0,-1,-6,40,(x,z,n) => Math.hypot(x,z) < 11 ? (n > .5 ? 'scorched_end_stone' : 'crusted_end_stone') : Math.hypot(x,z) < 14 ? 'worn_end_stone' : n > .95 ? 'cobbled_void_slate' : C.es, 75);
  // the nest hill: terraced, lobed, with a sub-peak; the hollow three deep on top
  for (let x=-15;x<=15;x++) for (let z=-15;z<=15;z++){ const d = Math.hypot(x*1.1, z*.9) + (hn(x,z,5) - .5)*3, sub = Math.hypot(x-5,z-4) < 4 ? 2 : 0;
    let h = Math.min(HT + sub, Math.round(HT + 1 - Math.max(0, d - 4)*.9)); if (Math.hypot(x,z) <= 3.2) h = Math.min(h, HT-3); if (h <= 0) continue; h -= h % 2 === 1 && d > 7 ? 1 : 0;
    for (let y=0;y<h;y++) vb.add(x,y,z, y === h-1 ? (hn(x,z,8) > .75 ? 'void_slate' : C.es) : (y % 3 === 0 ? 'void_slate' : C.es2)); }
  for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++){ const d = Math.hypot(x,z); if (d > 3.2) continue; vb.add(x,HT-3,z, !x && !z ? 'bedrock' : hn(x,z,2) > .7 ? 'crusted_end_stone' : 'scorched_end_stone'); }
  for (const [x,z,h] of [[3,2,3],[-3,1,2],[1,-3,3],[-2,3,2]]) for (let y=0;y<h;y++) vb.add(x,HT+y,z,(x+y)&1 ? 'cobbled_void_slate' : 'void_slate');   // slate fangs round the lip
  // the pillars, scattered 14 to 34 out, nearer likelier, none toward the Spire (north)
  const PIL = []; for (let i=0;i<10;i++){ const a = -Math.PI/2 + .8 + (i + .5)/10*(Math.PI*2 - 1.6), R = 16 + Math.pow(r(), 1.6)*18, px = Math.round(Math.cos(a)*R), pz = Math.round(Math.sin(a)*R), h = 12 + (i*7 % 5)*3, cg = i === 2 || i === 7; PIL.push([px,h,pz,cg]);
    for (let y=0;y<h;y++) for (let dx=-1;dx<=1;dx++) for (let dz=-1;dz<=1;dz++) if (Math.abs(dx)+Math.abs(dz) < 2 || y % 3) vb.add(px+dx,y,pz+dz, y % 5 === 4 ? P.cry : C.obs); vb.add(px,h,pz,'bedrock'); }
  // the Spire: a slate root, a gap, the upper tower floating on its keel, a horn; its forecourt and the 3×3 portal
  for (let x=-3;x<=3;x++) for (let z=SZ-3;z<=SZ+3;z++){ if (Math.hypot(x,z-SZ) > 3.4) continue; const top = 9 + Math.round(hn(x,z,6)*3); for (let y=0;y<top;y++) vb.add(x,y,z, y < 2 ? 'cobbled_void_slate' : hn(x,y,z) > .3 ? 'void_slate' : 'cobbled_void_slate'); }
  for (let x=-3;x<=3;x++) for (let z=SZ-3;z<=SZ+3;z++){ if (Math.hypot(x,z-SZ) > 3.4) continue; for (let y=15;y<=23;y++) vb.add(x,y,z, y === 15 ? 'void_slate_bricks' : hn(x,y,z) > .5 ? P.pur : 'void_slate_bricks'); }
  for (let y=24;y<=29;y++) vb.add(Math.round((y-24)*.3),y,SZ, y > 27 ? P.obs : 'polished_void_slate');
  for (let x=-5;x<=5;x++) for (let z=SZ-12;z<=SZ-5;z++) vb.add(x,0,z, (x+z)&1 ? P.esb : 'polished_void_slate');
  vb.build(s);
  const portal = []; for (let x=-1;x<=1;x++) for (let z=-1;z<=1;z++) portal.push(bx(s,x,.6,SZ-8.5+z,1,.1,1,'#6a3fd0',{glow:1}));
  const pstar = Array.from({length:18}, () => bx(s,0,0,0,.12,.12,.12,'#b7a0ff',{glow:1}));
  const keel = bx(s,0,13.5,SZ,1.4,3,1.4,'#c8a0ff',{glow:1, op:.5});   // the lift column through the gap
  const pod = new TH.Group(); pod.position.set(4.6,18,SZ); s.add(pod); bx(pod,0,0,0,3.4,2.4,4,'void_slate_bricks'); bx(pod,0,-1.6,0,2,.8,2.6,'polished_void_slate');
  const cr = PIL.map(([x,h,z,cg]) => { const g = new TH.Group(); g.position.set(x,h+1.4,z); s.add(g); const c = bx(g,0,0,0,.9,.9,.9,'#ff7ad9',{glow:1}); const f = bx(g,0,0,0,1.4,1.4,1.4,'#ffffff',{op:.25}); if (cg) for (const [a,b,c2,w,hh,d] of [[-.9,0,0,.08,2.2,2],[.9,0,0,.08,2.2,2],[0,0,-.9,2,2.2,.08],[0,0,.9,2,2.2,.08],[0,1.1,0,2,.08,2]]) bx(g,a,b,c2,w,hh,d,'iron_bars'); return {g,c,f}; });
  const dr = dragonModel(); dr.scale.setScalar(1.3); s.add(dr);
  const heart = itemModel('dragon-heart',.07); s.add(heart);
  const loot = ['dragon-scale','wing','dragon-head','dragon-scale'].map(n => { const m = itemModel(n,.06); s.add(m); return m; });
  const fog = new TH.Mesh(new TH.SphereGeometry(40,20,12), new TH.MeshBasicMaterial({color:'#b07ae0', transparent:true, opacity:0, side:TH.BackSide, depthWrite:false})); fog.position.y = 12; s.add(fog);
  const vlt = vaultObj(pod,0,1.7,-1,0,'eyrie_vault'); const pl = holder(); s.add(pl); const sc = itemModel('dragon-scale',.045); s.add(sc);
  const boom = burst(s,'#e07cf5'), beams = PIL.map(() => beamMesh(s,'#ff9ae8',.08));
  const L = L5(6), H = hudL('');
  return filmOf(s, [...L, H], 46, [
    [0,'Every cluster’s centre island, the Eyrie. The dragon’s nest is a rough natural hill, 16 blocks high, with terraces, shoulders and slate tors.'],
    [6,'On top, a hollow three deep with a scorched floor and one block of bedrock, flush: the dragon lies there. Round the hill a breath zone where nothing grows.'],
    [12,'Ten obsidian pillars with End Crystals, scattered from 38 to 190 blocks out, nearer likelier, none on the side toward the Spire. Each is a crystal tower: a guarded Watchtower, open rune pillars and caged ladder spires.'],
    [17,'Toward the island’s centre stands the Eyrie Spire: a slate root, a gap, and the upper tower floating on its keel round a column of Lift Pads. Its forecourt holds the 3×3 portal, always lit: the way in from the satellites and the way home.'],
    [24,'The kill. The rewards land by the perch: the Heart, the head, two Wing Membranes, a pile of Dragon Scales, and the XP. No exit portal opens.'],
    [30,'The Roost’s air collapses into a breath storm: bottle the clouds.'],
    [35,'The Eyrie Vault is in the Spire’s floating pod. While the dragon lived it was sealed: “The dragon sits on its hoard”.'],
    [39,'Now a Dragon Scale opens it, once for each player: a Rift Gate, a Drifting Ender Eye, a Sealed First Liquid, two rolls of Void Enchantments, scales and the spire trim, a book half the time.']],
    t => ({p:kf([[0,64,44,58],[6,-4,21,-19],[12,52,34,30],[17,9,18,-13],[24,-5,22,-20],[30,-8,26,-26],[35,16,22,-18],[39,13,21,-22],[46,16,23,-18]],t), t:kf([[0,0,6,-6],[6,0,7,0],[12,10,12,6],[17,0,12,SZ],[24,0,8,0],[30,0,8,0],[35,4,18,SZ],[39,4,18,SZ],[46,4,18,SZ]],t)}),
    function(T){
      const t = this.ft, dead = t > 24;
      const a = T*.35; dr.visible = !dead || t < 25; dr.position.copy(t < 21 ? V3(Math.cos(a)*16, 22 + Math.sin(T)*2, Math.sin(a)*16) : vlerp(V3(Math.cos(a)*16,22,Math.sin(a)*16), V3(0,HT+3,0), cl((t-21)/3))); dr.rotation.y = -a; dr.userData.anim(T);
      if (t > 24) dr.scale.setScalar(1.3*(1 - cl((t-24)/1)));
      showBurst(boom, V3(0,HT+3,0), (t-24)/1.4);
      cr.forEach((c,i) => { c.g.visible = !(t > 20 && (i === 2 || i === 7) && t > 21 + i*.1) || t > 44; c.c.rotation.set(T + i, T*1.3, 0); c.f.rotation.set(-T, T*.7, i); });
      beams.forEach((b,i) => { b.visible = !dead && cr[i].g.visible && t > 12 && t < 21; beamBetween(b, cr[i].g.position, dr.position); });
      pstar.forEach((m,i) => { const u = (T*.3 + i/18) % 1; m.position.set(Math.cos(i*2.4)*1.2*(1-u*.3), .6 + u*1.6, SZ - 8.5 + Math.sin(i*2.4)*1.2*(1-u*.3)); });
      keel.material.opacity = .35 + Math.sin(T*2)*.15;
      heart.visible = dead; heart.position.set(0,HT-1.6 + Math.sin(T*2)*.1,0); heart.rotation.y = T;
      loot.forEach((m,i) => { m.visible = dead && t < 35; m.position.set(Math.cos(i*1.6)*2, HT - 1.9 + Math.sin(T*2+i)*.08, Math.sin(i*1.6)*2); m.rotation.y = T; });
      fog.material.opacity = t > 30 && t < 36 ? Math.sin(cl((t-30)/6)*Math.PI)*.22 : 0;
      vlt.set(t > 40 ? 'open' : 'sealed');
      pl.visible = t > 34; pl.position.copy(kf([[34,3.6,19.2,SZ+1.6],[38,4.6,19.2,SZ+.6],[46,4.6,19.2,SZ+.6]],t)); pl.rotation.y = Math.PI; pl.userData.walk(T, t > 34.5 && t < 38);
      sc.visible = t > 38.6 && t < 40; sc.position.copy(vlerp(V3(4.6,20.4,SZ+.4), V3(4.6,19.9,SZ-.4), cl((t-38.6)/1)));
      L.forEach(l => l.hide = true);
      if (t > 5 && t < 12) { lab(L,0,'The hollow and its bedrock socket',0,HT+2.4,0); lab(L,1,'Slate fangs on the lip',3,HT+4,2); }
      if (t > 11 && t < 24) { lab(L,2,'Caged crystal',cr[2].g.position.clone().add(V3(0,1.8,0))); lab(L,3,'Scattered pillars, none toward the Spire',PIL[5][0],PIL[5][1]+3,PIL[5][2]); }
      if (t > 16 && t < 24) { lab(L,0,'The Eyrie Spire',0,31,SZ); lab(L,1,'Eyrie portal: 3×3, always lit',0,2.4,SZ-8.5); }
      if (dead && t < 35) { lab(L,0,'Rewards by the perch',0,HT+1.4,0); lab(L,1,'No exit portal',0,HT+4,-3); }
      if (t > 34) lab(L,4, t > 40 ? 'Eyrie Vault: open, once for each player' : 'Eyrie Vault: sealed while the dragon lived',4.6,21.6,SZ-1);
      H.t = dead ? 'The Eyrie · dragon dead' : 'The Eyrie · dragon alive';
    });
};

// The arrival room and the arrival court beside it (the cut Lattice Gates' stones).
SC.struct_more = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:24, y0:-4, h:18, n:110, seed:76});
  const defs = {
    arrival:{name:'Arrival room', build(g){ const vb = new VB(); island(vb,0,-1,0,9,C.es,31);
        for (let x=-4;x<=4;x++) for (let z=-4;z<=4;z++){ vb.add(x,0,z, P.esb); const e = Math.max(Math.abs(x),Math.abs(z)); if (e === 4 && !(z === 4 && Math.abs(x) < 2) && !(x === 4)) for (let y=1;y<=4;y++) if (hn(x,y,z) > .12 || y < 3) vb.add(x,y,z, (x+z)%3 === 0 ? C.pur2 : P.esb); }
        for (const [x,z] of [[-2,-1],[-1,-1],[-2,0],[-1,0]]) vb.add(x,.6,z,'threshold_frame'); for (const [x,z] of [[2,-2],[3,-2]]) vb.add(x,1,z,'threshold_frame'); vb.add(2,1,-1,'end_stone_brick_slab'); vb.build(g);
        this.rf = [[-2,-1],[-1,-1],[-2,0],[-1,0]].map(([x,z]) => bx(g,x,.75,z,.9,.04,.9,'#1c0f3a',{glow:1}));
        this.half = new TH.Group(); W.blk(this.half,'rift_gate',0,0,0,{s:1.2}); this.pane = bx(this.half,0,0,.02,1.26,1.26,1.26,'#1a1622',{op:.01}); this.ch = new TH.Group(); this.half.add(this.ch); for (const r of [.78,-.78]){ const c = W.blk(this.ch,'chain',0,0,.7,{s:1.9}); c.rotation.z = r + Math.PI/2; }
        this.half.position.set(1.5,1.9,-3.4); g.add(this.half); this.pl = holder(); g.add(this.pl); this.k = itemModel('trial-key',.04); g.add(this.k); this.fl = burst(g,'#c58cff'); this.bm = beamMesh(g,'#b77dff',.15); },
      film:{dur:20, steps:[[0,'A frame lands you at 8× its position, in the middle of the satellite island, in an open ruined room: no roof, so you always arrive inside it.'],[4,'The lit 2×2 frame you came through is the way home. No hostile mob spawns in the room.'],[8,'A broken frame lies in the corner: a hint that frames, and portals, are objects that can move.'],[11,'The island’s Rift Gate half (drawn chained, as before Dec 20; it is lit now and takes you out to the Eyrie with no key). The chain is on the Eyrie’s side: a Threshold Key frees it.'],[15,'Its partner on the Eyrie lets you back from then on. One key frees one link; killing the dragon frees them all.']],
        cam:t => ({p:kf([[0,9,8,11],[11,5,5,5],[20,9,8,11]],t), t:kf([[0,0,1,0],[11,1,2,-3],[20,0,2,-1]],t)})},
      upd(t,T,L){ this.rf.forEach(m => m.material = M(t > .3 ? '#6a3fd0' : '#1c0f3a',{glow:1}));
        const p = kf([[0,-1.5,.6,-.5],[1,-1.5,.6,-.5],[3,-.5,.5,1.5],[10,-.5,.5,1.5],[12,1.5,.5,-1.6],[20,1.5,.5,-1.6]],t); this.pl.position.copy(p); this.pl.rotation.y = t < 11 ? 0 : Math.PI; this.pl.userData.walk(T,(t>1&&t<3)||(t>10&&t<12)); this.pl.visible = t > .5;
        showBurst(this.fl, V3(-1.5,1.2,-.5), t/.8);
        this.k.visible = t > 12 && t < 13.2; this.k.position.copy(vlerp(V3(1.5,1.8,-1.2), V3(1.5,1.9,-3.2), cl((t-12)/1)));
        const op = t > 13.2; this.ch.visible = !op || t < 14; this.ch.position.y = op ? -cl((t-13.2)/.8)*1.5 : 0; this.pane.material = M(op ? '#b77dff' : '#1a1622', op ? {glow:1, op:.35, add:1} : {op:.01});
        this.bm.visible = t > 15; beamBetween(this.bm, V3(1.5,2.6,-3.4), V3(30,40,-60));
        lab(L,0,'Return frame home',-1.5,2.2,-.5); lab(L,1, op ? 'Rift Gate half: lit' : 'Chained Rift Gate half',1.5,3.4,-3.4); lab(L,2,'A broken frame',2.5,3.2,-2); if (t > 15) lab(L,3,'Its partner on the Eyrie: the way back, freed',12,14,-24); else L[3].hide = true; }},
    court:{name:'The arrival court', build(g){ const vb = new VB(); island(vb,0,-1,0,12,C.es,77);
        for (let x=-7;x<=7;x++) for (let z=-7;z<=7;z++){ const d = Math.hypot(x,z); if (d > 7.4) continue; vb.add(x,0,z, d < 2.6 ? 'polished_void_slate' : d < 4.6 ? ((x+z)&1 ? P.esb : 'worn_end_stone') : d < 5.6 ? P.pur : (hn(x,z,4) > .3 ? P.esb : C.es)); }
        for (let x=-12;x<=-8;x++) for (let z=-1;z<=1;z++) vb.add(x,0,z, (x&1) ? P.esb : 'void_slate_bricks');             // the avenue back to the room
        for (const [x,z] of [[-1,-1],[0,-1],[1,-1],[-1,1],[0,1],[1,1],[-1,0],[1,0]]) vb.add(x,.55,z,'threshold_frame');  // the old frame, lying flat
        for (const xx of [-3,3]) for (let y=1;y<=6;y++) vb.add(xx,y,-5,P.pil); for (let x=-3;x<=3;x++) vb.add(x,7,-5,P.pur); for (const x of [-3,0,3]) vb.add(x,8,-5,'ochre_froglight');   // the arch
        for (let y=1;y<=2;y++) vb.add(-13,y,0,P.obs); vb.add(-13,3,0,P.cry);                                       // the Wayfinder stone
        vb.build(g);
        this.rod = new TH.Group(); this.rod.position.set(-13,3.55,0); W.blk(this.rod,P.rod,0,.45,0,{s:.9}); g.add(this.rod);
        this.urn = new TH.Group(); bx(this.urn,0,.35,0,.7,.7,.7,'#b0603a'); bx(this.urn,0,.8,0,.45,.2,.45,'#8a4a2a'); this.urn.position.set(-12,.5,1.6); g.add(this.urn);
        this.fr = itemModel('ct-fragment',.04); g.add(this.fr); this.pl = holder(); g.add(this.pl); this.lt = [-3,0,3].map(x => bx(g,x,8,-5,1.05,1.05,1.05,'#f0b648',{glow:1, op:.4})); },
      film:{dur:22, steps:[[0,'About 30 blocks from the arrival room, on ground near its height, stands the court where the First once arrived. Its stones are the cut Lattice Gates’.'],[5,'Rings of void slate, end stone bricks and purpur, an avenue back toward the room, and over it an arch of purpur pylons crowned in ochre light. Others have a henge, or the ruin of an arch.'],[10,'The old frame lies flat in the paving, where it fell. Nothing in the court takes anyone anywhere.'],[14,'At the avenue’s end, the Wayfinder stone: obsidian and crying obsidian with an End Rod already turned toward the nearest First well.'],[18,'At its foot a builders’ urn: two to four Architectural Fragments, often pearls or chorus.']],
        cam:t => ({p:kf([[0,6,12,18],[10,2,10,12],[14,-6,6,8],[22,-8,6,9]],t), t:kf([[0,0,2,-1],[10,0,1,0],[14,-12,2,0],[22,-12,1.5,.8]],t)})},
      upd(t,T,L){ this.rod.rotation.z = -.9; this.rod.rotation.y = .6 + Math.sin(T*.4)*.03; this.lt.forEach((m,i) => m.material = M('#f0b648',{glow:1, op:.3 + .15*Math.sin(T*2 + i)}));
        this.pl.position.copy(kf([[0,-6,.5,3],[13,-6,.5,3],[16,-11.4,.5,2.4],[22,-11.4,.5,2.4]],t)); this.pl.rotation.y = t < 16 ? -1.6 : Math.PI; this.pl.userData.walk(T, t > 13 && t < 16);
        this.fr.visible = t > 18.6; this.fr.position.set(-12,1.4 + cl((t-18.6)/1)*.9,1.6); this.fr.rotation.y = T;
        lab(L,0,'Arch of purpur pylons',0,9.4,-5); lab(L,1,'The old frame, lying flat',0,1.6,0); L[1].hide = t < 9; lab(L,2,'Wayfinder stone: toward the nearest well',-13,5.4,0); L[2].hide = t < 13; lab(L,3,'Builders’ urn · fragments',-12,2.6,1.6); L[3].hide = t < 17.5; }}
  };
  return picker(s, defs, 'arrival', 5, 0, 1.2);
};

// Small First pieces: the XP Altar, the End Respawn Anchor, the Dead Lattice's cold doorway.
SC.struct_small = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:20, y0:-4, h:16, n:90, seed:78});
  const grass = (g, R) => { const vb = new VB(); for (let x=-R;x<=R;x++) for (let z=-R;z<=R;z++){ if (Math.hypot(x,z) > R + .3) continue; vb.add(x,-1,z,GR); vb.add(x,-2,z,DI); } vb.build(g); };
  const defs = {
    altar:{name:'XP Altar', build(g){ grass(g,9); const vb = new VB(); for (let x=-4;x<=4;x++) for (let z=-4;z<=4;z++) vb.add(x,-.9,z,(x+z)&1 ? 'deepslate_tiles' : 'polished_deepslate'); vb.build(g);
        this.a = new TH.Group(); W.blk(this.a,'xp_altar',0,.5,0); this.core = bx(this.a,0,1.06,0,.3,.12,.3,'#9ee35a',{glow:1, op:.6}); g.add(this.a); this.a.position.y = -.5;
        this.sk = []; const r = rng(4); for (let i=0;i<12;i++){ const a = i/12*Math.PI*2 + r()*.3, d = 2.2 + r()*3.4; this.sk.push(bx(g,Math.round(Math.cos(a)*d),-.4,Math.round(Math.sin(a)*d),1.01,.2,1.01,'sculk')); }
        this.orbs = this.sk.map(() => bx(g,0,0,0,.2,.2,.2,'#c6ff6a',{glow:1})); this.bp = itemModel('broken-portal',.05); g.add(this.bp); this.pl = holder(); this.pl.position.set(2,-.5,2.4); this.pl.rotation.y = -2.4; g.add(this.pl);
        this.fl = itemModel('first-liquid',.045); g.add(this.fl); },
      film:{dur:22, steps:[[0,'The XP Altar, crafted from Architectural Fragments round a Sculk Catalyst on Polished Void Slate, here set on deepslate tiles with sculk round it. Since Dec 18 none generate in the Overworld.'],[3,'A Rift Gate that has been moved six times breaks. Use the Broken Rift Gate on the altar.'],[6,'It burns 8 sculk blocks within 6 blocks of it, nearest first, and the gate’s wear is gone. Burnt sculk turns to sculk-scarred deepslate.'],[12,'Short of fuel, it says so: “The altar needs more sculk nearby (5 of 8)”. No screen.'],[15,'Bring a bottle of First Liquid from the End and pour it near the altar: it seeps into the ground and grows 8 Seeped Sculk, the altar’s own fuel.']],
        cam:t => ({p:kf([[0,8,7,10],[12,-6,6,9],[22,8,7,10]],t), t:V3(0,0,0)})},
      upd(t,T,L){ this.pl.userData.walk(T,false); this.bp.visible = t > 3 && t < 12; this.bp.position.copy(t < 4.5 ? vlerp(V3(1.6,1.4,2), V3(0,1.6,0), cl((t-3)/1.4)) : V3(0,1.6 + Math.sin(T)*.1,0)); this.bp.rotation.y = T;
        this.sk.forEach((m,i) => { const burnt = t > 6 + i*.45 && i < 8, grown = t > 16 + (i-8)*.5 && i >= 8; m.material = W.tiledBox(burnt ? 'deepslate' : 'sculk',1.01,.2,1.01).mat; m.visible = i < 8 || grown || t < 15; });
        this.orbs.forEach((o,i) => { const u = cl((t - 6 - i*.45)/.6); o.visible = i < 8 && u > 0 && u < 1; o.position.copy(vlerp(this.sk[i].position.clone().add(V3(0,.3,0)), V3(0,1.2,0), u)); });
        this.core.scale.setScalar(1 + (t > 6 && t < 10 ? Math.sin(T*8)*.3 : 0));
        this.fl.visible = t > 15 && t < 16.5; this.fl.position.set(-2.5,.6 + (16.5-t)*.4,-2.5);
        lab(L,0, t < 10 ? 'XP Altar' : t < 15 ? 'Repaired: the gate’s wear is gone' : 'Seeped Sculk grows from First Liquid',0,2.6,0); lab(L,1,'Sculk: the fuel',this.sk[3].position.clone().add(V3(0,1,0))); }},
    anchor:{name:'End Respawn Anchor', build(g){ const vb = new VB(); island(vb,0,-1,0,7,C.es,79); vb.build(g);
        const b = new TH.Group(); W.blk(b,'end_respawn_anchor',0,0,0,{s:1.2}); this.fc = [0,1,2,3].map(i => bx(b,-.42+i*.28,.62,0,.2,.06,.2,'#2fa38f',{glow:1})); this.core = bx(b,0,0,.61,.5,.5,.02,'#2fa38f',{glow:1, op:.55}); b.position.set(0,.6,0); g.add(b);
        this.pl = holder(); g.add(this.pl); this.items = ['sword','pickaxe','pearl','dragon-scale','first-liquid'].map(n => { const m = itemModel(n,.04); g.add(m); return m; }); this.f = [itemModel('first-liquid',.04), itemModel('mote',.04)]; this.f.forEach(m => g.add(m)); this.boom = burst(g,'#ff6b6b'); this.sk = bx(g,0,0,0,.5,.5,.5,'sculk'); },
      film:{dur:24, steps:[[0,'The End Respawn Anchor: a First-made respawn point that works in any dimension and never explodes. Use it to wake here.'],[3,'Charge it: a block of sculk is one charge, four bottles of First Liquid or Bottled Void Motes are one, or crouch with an empty hand to pour in 100 XP points for one. Up to 4.'],[11,'Its charges do not pay for respawning. They pay for a death: charged, it pulls everything you carried back to itself when you die.'],[17,'That death spends every charge. Uncharged, it is only a place to wake. It never touches the sleep timer, so phantoms still come.'],[21,'Craft one, or get one now and then from a Void Well or a Decaying City vault. ']],
        cam:t => ({p:kf([[0,5,4,8],[11,0,5,10],[24,5,4,8]],t), t:V3(0,1,0)})},
      upd(t,T,L){ const ch = t < 4 ? 0 : t < 6 ? 1 : t < 8 ? 2 : t < 10 ? 3 : t < 17.5 ? 4 : 0; this.fc.forEach((f,i) => f.visible = i < ch); this.core.scale.setScalar(.4 + ch*.15);
        this.sk.visible = t > 3.5 && t < 4.2; this.sk.position.copy(vlerp(V3(1.5,1.6,1.4), V3(0,1.4,.6), cl((t-3.5)/.6)));
        this.f.forEach((m,i) => { const t0 = 5.4 + i*2; m.visible = t > t0 && t < t0 + .7; m.position.copy(vlerp(V3(1.5,1.6,1.4), V3(0,1.4,.6), cl((t-t0)/.6))); });
        const deadAt = 12; this.pl.visible = t < deadAt || t > 18; this.pl.position.copy(t < deadAt ? kf([[0,1.8,.5,1.8],[11,1.8,.5,1.8],[12,6,.5,-1]],t) : V3(1.8,.5,1.8)); this.pl.rotation.y = t < 11 ? -2.3 : 1.2; this.pl.userData.walk(T, t > 11 && t < 12); this.pl.scale.y = t > 9.5 && t < 10.5 ? .85 : 1;
        showBurst(this.boom, V3(6,1.2,-1), (t-12)/.8);
        this.items.forEach((m,i) => { const u = cl((t - 13 - i*.3)/1.6); m.visible = t > 12.6 && t < 19; m.position.copy(t < 13 ? V3(6,1,-1) : arc(V3(6 + i*.2,1,-1), V3(-.6 + i*.3,1.6,1.1), u, 3)); m.rotation.y = T; });
        lab(L,0,`End Respawn Anchor · charges ${ch} of 4`,0,2.4,0); if (t > 12 && t < 17) lab(L,1,'You die out here…',6,3,-1); else L[1].hide = true; if (t > 14 && t < 19) lab(L,2,'…everything comes back',-.5,3,1.3); else L[2].hide = true; }},
    dead:{name:'The Dead Lattice frame', build(g){ const vb = new VB(); for (let x=-6;x<=8;x++) for (let z=-6;z<=6;z++) vb.add(x,0,z,(x+z)&1 ? 'deepslate_tiles' : 'polished_deepslate');
        for (let y=1;y<=12;y++) for (let z=-6;z<=6;z++) if (z % 6 || y > 9) vb.add(-6,y,z,'deepslate_bricks');
        for (let y=1;y<=8;y++){ vb.add(-5,y,-3,'reinforced_deepslate'); vb.add(-5,y,3,'reinforced_deepslate'); } for (let z=-3;z<=3;z++) vb.add(-5,9,z,'reinforced_deepslate');
        for (let y=1;y<=5;y++) for (let z=-1;z<=1;z++) if (z || y > 3) vb.add(6,y,z,'polished_deepslate'); for (let y=1;y<=3;y++) vb.add(7,y,0,'deepslate_bricks');
        vb.build(g); for (let i=0;i<10;i++) vein(g,Math.round(hn(i,1,2)*12-4),.5,Math.round(hn(i,2,3)*12-6));
        this.door = []; for (let y=1;y<=2;y++) this.door.push(W.blk(g,'dead_portal',6,y,0,{ry:Math.PI/2}));
        this.pl = holder(); g.add(this.pl); this.cold = new TH.Group(); g.add(this.cold); const cb = new VB(); for (let x=12;x<=18;x++) for (let z=-3;z<=3;z++){ cb.add(x,0,z,'polished_deepslate'); if (Math.abs(z) === 3 || x === 18) for (let y=1;y<=4;y++) cb.add(x,y,z,'deepslate_bricks'); } cb.build(this.cold);
        this.pot = itemModel('potion-phase',.05); this.pot.position.set(17,1.6,-2); this.cold.add(this.pot); this.can = W.blk(this.cold,'candle',15,1,2); this.fl = bx(this.cold,15,.98,2,.08,.14,.08,'#ffd27a',{glow:1}); },
      film:{dur:20, steps:[[0,'Every Ancient City generated with the mod has one more frame: the First’s small one, in the lower hall behind vanilla’s great frame, never inside it.'],[5,'It stands against the back wall of a side bay, one block wide and two tall. Vanilla’s frame and the bay’s lamp post are left alone.'],[9,'It is a Cold Doorway, the Dead Lattice’s door. Step through and you are in the city’s own cold room.'],[13,'Candles, bones, sculk and once in a while an echo shard; three times in ten some chorus, a bottle of Void Tears or nether wart; about one room in eight a ready Potion of Dimensional Phase.'],[17,'Its door back leads into the city. No constellations, no Eye: the Dead Lattice is a dead end, and Rift Gates tuned with an Echo Shard make private rooms of their own.']],
        cam:t => ({p:kf([[0,0,10,18],[8,12,6,8],[10,14,6,9],[20,14,8,12]],t), t:kf([[0,-2,5,0],[8,6,2,0],[10,15,1.5,0],[20,15,1.5,0]],t)})},
      upd(t,T,L){ this.door.forEach(d => d.material.opacity = 1); const p = kf([[0,0,.5,4],[8,4.6,.5,0],[9.5,6,.5,0],[9.6,13,.5,0],[13,15,.5,0],[20,15,.5,0]],t); this.pl.position.copy(p); this.pl.rotation.y = t < 9.5 ? (p.x > 0 ? 1.57 : 1) : 1.57; this.pl.userData.walk(T, t < 9.5 || (t > 9.6 && t < 13));
        this.pot.rotation.y = T; this.fl.scale.y = 1 + Math.sin(T*9)*.2;
        lab(L,0,'Vanilla’s great frame',-5,10.5,0); lab(L,1,'The First’s small frame: a Cold Doorway',6,4,0); if (t > 9) lab(L,2,'The city’s cold room',15,5,0); else L[2].hide = true; if (t > 12) lab(L,3,'Dimensional Phase, about 1 in 8',17,2.8,-2); else L[3].hide = true; }}
  };
  return picker(s, defs, 'altar', 5, 0, 1.3);
};
}
