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
// a glowing projectile
const orb = (g, col, s=.22) => bx(g,0,0,0,s,s,s,col,{glow:1});
// a floating text-free marker ring on the ground
function ringMesh(g, r, col, op=.5, w=.12){ const m = new TH.Mesh(new TH.RingGeometry(r - w, r + w, 64), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:op, side:TH.DoubleSide, depthWrite:false})); m.rotation.x = -Math.PI/2; g.add(m); return m; }
// the player with a held item
function holder(shirt){ const p = person(shirt); const hand = new TH.Group(); hand.position.set(.42,1.05,.25); p.add(hand); p.userData.hand = hand; return p; }
function hold(p, m){ const h = p.userData.hand; while (h.children.length) h.remove(h.children[0]); if (m) h.add(m); }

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
  for (const [dx,dz] of [[-2,-2],[2,-2],[-2,2],[2,2]]){ put(-11+dx,24,dz,'pil','fatTop'); put(-11+dx,25,dz,'pil','fatTop'); put(-11+dx,26,dz,'rod','fatTop'); } // the lit posts round the altar
  return V;
}
const PLAN = cityPlan(5);
const PLAN_AT = new Map(PLAN.map(v => [v.x+','+v.y+','+v.z, v]));
// a rod falls with whatever it stood on
const cityStands = (v, st) => { if (!cityLook(v, st)) return false; const u = v.k === 'rod' && PLAN_AT.get(v.x+','+(v.y-1)+','+v.z); return !u || cityStands(u, st); };
const lightK = k => k === 'glass' || k === 'rod';
// What a block looks like: null when it has fallen away. st = {am: dressed in amethyst, front: chunks behind it are decayed, gen: generated decayed}
function cityLook(v, st){
  const ship = v.pc === 'ship', dec = st.gen || v.c < st.front;
  const base = () => v.k === 'pil' ? (st.am ? [P.am] : [P.pil]) : v.k === 'glass' ? [st.am ? P.glP : P.gl] : v.k === 'rod' ? [P.rod] : v.k === 'trim' ? [P.trim] : [P.pur];
  if (!dec) return base();
  if (st.gen && (v.pc === 'topA' || v.pc === 'br1')) return null;           // a tower top lost, a bridge span gone
  if (!ship && v.q < .15 && !lightK(v.k)){ const r2 = hn(v.x, v.y, v.z + 9); return r2 < .05 ? [P.cry] : r2 < .35 ? [P.obs] : [P.esb]; } // First patches
  const sc = ship ? 1.8 : 1, holes = v.pc === 'fat' || v.pc === 'fatTop' ? 0 : .07*sc, cr = Math.min(1, .35*sc);
  if (v.k === 'pur' || v.k === 'pil'){ if (v.r < holes) return null; if (v.r < holes + cr) return [v.k === 'pil' ? P.crum2 : P.crum]; }
  else if (v.k === 'trim'){ if (v.r < holes*2) return null; if (v.r < holes*2 + cr) return [P.crum]; }
  else if (lightK(v.k)){ if (v.r < .7 && !(v.pc === 'fatTop' && v.x === -13 && v.z === 2)) return null; } // the altar's tower keeps its floors and one lit post
  return base();
}
function cityGroup(st, cache){
  const key = `${st.am?1:0}|${st.front}|${st.gen?1:0}`;
  if (cache[key]) return cache[key];
  const g = new TH.Group(), vb = new VB();
  for (const v of PLAN){ const lk = cityLook(v, st); if (lk && cityStands(v, st)) vb.add(v.x, v.y, v.z, lk[0], lk[1] && (lk[1].op || lk[1].glow) ? lk[1] : undefined); }
  if (st.gen){
    for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++) if (!(Math.abs(x)<=1 && Math.abs(z)<=1) && hn(x>>1, z>>1, 77) < .2) tears(g,x,.02,z);
    for (const [x,z] of [[-6,2],[-2,-3],[6,1],[3,3],[-13,-1],[12,-2]]) vb.add(x,1,z,'fragment_rubble');
  }
  if (st.gen || st.front > 0) for (const v of PLAN) if (v.k === 'pur' && v.q < .15 && v.pc !== 'ship' && (st.gen || v.c < st.front) && hn(v.x,v.z,v.y+3) < .3 && !PLAN.some(o => o.x === v.x && o.z === v.z && o.y === v.y + 1)) vein(g, v.x, v.y + .5, v.z);
  vb.build(g);
  return cache[key] = g;
}
// the places in the city things stand (block tops)
const SPOT = {altar:V3(-11,23.5,0), vaultA:V3(10,8,-1), topVault:V3(-11,20,-2), cage:V3(10,7.5,21), elytra:V3(10,9,27.4), fatDoor:V3(-11,1,4), bridge:V3(10,7.5,9)};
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
  const fr = new TH.Group(), ely = new TH.Group(); fr.add(ely); W.blk(ely,'moth_cocoon',0,0,.65,{s:1.3, ry:Math.PI});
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
    [0,'A Domain City stands inside a living domain, well away from the Eyrie. Vanilla’s layout, dressed in amethyst pillars and purple glass.'],
    [5,'The Void Altar stands on the roof of the tallest tower, among four lit posts you can see from below. The crystal’s colour names its rune.'],
    [10,'Every chest is a vault now. This tower room’s Guarded Vault stays chained while any shulker lives within 12 blocks of it.'],
    [18,'Under the altar, the tower’s top room keeps the top vault: the city’s best table and a sure Void Enchantment. A hatch and a Chorus Ladder lead on up to the roof.'],
    [26,'Over the bridge, the ship. Its brewing stand is gone: a caged End Brewer stands in its place and brews through the bars.'],
    [32,'The Elytra hangs in the open cocoon it grew in. In a living domain shulkers aim true, so the walk out is the hard part.'],
    [38,'No chests, no brewing stand, no ender chest: nothing a city generates opens a screen.']],
    t => ({p:kf([[0,34,30,48],[3,30,28,44],[5.5,-10,28.4,9],[8.5,-13,28,8.6],[10,15,4,10],[11.5,16,12,8],[16,16,12,8],[18,-3,26,12],[25,-4,25,10],[27.5,18,14,16],[31,16,11,15],[34,14,12,21],[37,13,11,22],[40,34,30,48],[44,36,32,50]],t),
            t:kf([[0,-1,8,6],[3,-1,8,6],[5.5,-11,24.6,0],[8.5,-11,24.6,0],[10,10,6,0],[11.5,10,8,-1],[16,10,8,-1],[18,-11,20,-2],[25,-11,20,-2],[27.5,10,8,21],[31,10,8,21],[34,10,9,27],[37,10,9,27],[40,-1,8,6],[44,-1,8,6]],t)}),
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
      if (t > 4 && t < 10) lab(L,0,'Void Altar · its rune: Sharpness VI',-11,27,0);
      if (t > 9 && t < 18) { lab(L,1,'Guarded Vault · 3 guards within 12 blocks',10,9.4,-1); lab(L,2,'Shulker',10,9,1.5); }
      if (t > 17 && t < 26) lab(L,3,'Top vault · the fat tower’s top room',-11,21.6,-2);
      if (t > 26 && t < 32) lab(L,4,'Caged End Brewer',10,9.6,21);
      if (t > 31 && t < 38) lab(L,5,'Elytra in its cocoon',10,10.4,27.2);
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
    [31,'The Guarded Vaults rust through and become Cracked Vaults.'],
    [36,'First architecture has grown over 15% of the purpur in 4-block patches: End Stone Bricks, obsidian, a little crying obsidian, sculk veins where they walked. The altar’s tower crumbles but never falls.'],
    [42,'A city that first generates after day 10 is born decayed, and worse: 60% of tower tops lost (never the altar’s), 30% of bridge spans gone, void tears seeping up through the base floor.'],
    [49,'Its ship keeps the elytra only half the time, at about a fifth of its durability.']],
    t => t < 42 ? {p:kf([[0,30,26,42],[6,26,24,40],[8,8,9,16],[13,8,9,16],[14.5,6,8,14],[18.5,6,8,14],[21,28,24,38],[28,26,22,36],[30,16,13,9],[34,16,13,9],[36,0,27,17],[41,0,27,17]],t), t:kf([[0,-1,8,4],[6,-1,10,4],[8,-1,1,1],[13,-1,1,1],[14.5,-2,1,1],[18.5,-2,1,1],[21,0,6,4],[28,-1,8,4],[30,10,8,-1],[34,10,8,-1],[36,-11,21,0],[41,-11,21,0]],t)}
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
      if (t > 29 && t < 37) { lab(L,3, K.vA.st === 'cracked' ? 'Cracked Vault: chains rusted through' : 'Still chained',10,9.4,-1); }
      if (t > 35 && t < 42){ lab(L,5,'First stonework over the purpur',-11,14,3.5); lab(L,4,'The altar is left as it was',-11,26,0); }
      if (gen) { lab(L,0,'Tower top lost',10,15,0); lab(L,1,'A bridge span gone',10,9,11); lab(L,2,'Void tears seeping up',2,1.2,-2); lab(L,3,'Fragment Rubble',-6,2,2); lab(L,4,'Cracked shell, poor aim',K.sh[1].p.clone().add(V3(0,2.4,0))); }
      H.t = gen ? 'Generated after day 10 · Decaying End City' : `Day ${d}` + (t < 4 ? ' · dragon alive' : t < 7 ? ' · the kill' : t < 13 ? ' · shulkers lose their aim' : t < 19 ? ' · shulkers shed' : ' · the city decays');
    });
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



}
