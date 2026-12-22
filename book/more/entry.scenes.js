// Scenes for the entry area: WK.SC.<id> = () => ({scene, labels, cam, update, film, picks, ...}) using the kit in window.WK.
// Stronghold clusters (the Threshold Stronghold, the Keeper's dungeon, its Keeper, vault, frame, arrival room and court) and Getting around (the Lith, the
// Drifter, gravity, Dimensional Phase). Every id starts with entry_.
{
const W = window.WK;
const {blk, bcol, btex, bgeo, pfx} = W;
const {TH, C, rng, hn, M, bx, VB, island, lights, V3, kf, seg, person, burst, showBurst, clock, atmos, itemModel, beamMesh, beamBetween, pickScene, dragonModel, postModel, cloudBoxes, chorusPlant, mitesModel} = W;

// ---------- shared helpers ----------
const face = (o, from, to) => { o.rotation.y = Math.atan2(to.x - from.x, to.z - from.z); };
function glowBall(s, col, r=.3){ const m = new TH.Mesh(new TH.SphereGeometry(r, 12, 8), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:.9, depthWrite:false, blending:TH.AdditiveBlending})); s.add(m); return m; }
// A length of the game's chain block (its own model, texture repeated down its length), centred, along y.
const CHM = {};
function chainRod(g, len=1, x=0, y=0, z=0){
  const k = len.toFixed(2); if (!CHM[k]){ const geo = bgeo('chain').geo.clone(), uv = geo.attributes.uv; for (let i=0;i<uv.count;i++) uv.setY(i, 1 - (1 - uv.getY(i))*len); geo.scale(1, len, 1); CHM[k] = geo; }
  const m = new TH.Mesh(CHM[k], new TH.MeshLambertMaterial({map:btex('v:chain', 1), alphaTest:.5, side:TH.DoubleSide})); m.position.set(x,y,z); g.add(m); return m;
}
function tearsSea(s, y=0, size=220, rep=12){
  const oc = document.createElement('canvas'); oc.width = oc.height = 64; const ox = oc.getContext('2d'), rr = rng(9);
  for (let i=0;i<64;i++) for (let j=0;j<64;j++){ const v = rr(); ox.fillStyle = v > .985 ? '#8b6fd8' : `hsl(258,45%,${8+v*9}%)`; ox.fillRect(i,j,1,1); }
  const ot = new TH.CanvasTexture(oc); ot.wrapS = ot.wrapT = TH.RepeatWrapping; ot.repeat.set(rep,rep); ot.magFilter = TH.NearestFilter;
  const sea = new TH.Mesh(new TH.PlaneGeometry(size,size), new TH.MeshBasicMaterial({map:ot})); sea.rotation.x = -Math.PI/2; sea.position.y = y; s.add(sea);
  (s.userData.tick = s.userData.tick || []).push(T => ot.offset.set(T*.004, T*.002));
  return sea;
}
// An island top of end stone with Grove Sprouts standing on it here and there (the speckles a living domain's islands show).
const sprouts = (vb, cx, cy, cz, k=.93, keep) => (x,z,n) => { if (n > k && !(keep && keep(x,z))) vb.add(cx+x, cy+1, cz+z, 'grove_sprout'); return C.es; };
// A Rift Gate half standing upright: frame, pane, and the chain cross while it is chained.
function gateHalf(s, x, y, z, ry=0){
  const g = new TH.Group(); g.position.set(x,y,z); g.rotation.y = ry;
  // the mod's Rift Gate core block (drawn 1.6× so it reads at this distance), a lit glow round it, crossed chains while chained
  blk(g,'rift_gate',0,0,0,{s:1.6}); const p = bx(g,0,0,0,1.7,1.7,1.7,'#b77dff',{glow:1,op:.35}); p.material.blending = TH.AdditiveBlending; p.material.depthWrite = false;
  const cr = []; for (const zz of [.82,-.82]) for (const rz of [.78,-.78]){ const c = chainRod(g, 2.2, 0, 0, zz); c.rotation.z = rz; cr.push(c); }
  const col = []; for (let k=0;k<9;k++) col.push(chainRod(g, .32, 0, 1.1+k*.32, 0));
  s.add(g);
  g.lit = on => { p.visible = on; cr.forEach(c => c.visible = !on); };
  g.chains = u => col.forEach((c,k) => { c.visible = u > 0; c.position.y = 1.1 + k*.32 - (1-u)*0; c.position.x = (1-u)*0; }) ;
  g.col = col; g.lit(false); return g;
}
// The 2×2 Threshold frame: a ring of eight around a 2×2 opening, flat on the floor. sockets: ring indices with sockets.
const RING = [[-1,0],[-1,1],[2,0],[2,1],[0,-1],[1,-1],[0,2],[1,2]];
function frameRing(s, x, y, z, sockets){
  const g = new TH.Group(); g.position.set(x,y,z); s.add(g);
  const eyes = [];
  RING.forEach(([dx,dz],i) => {
    blk(g,'threshold_frame',dx,.0875,dz);
    if (sockets.includes(i)){ bx(g,dx,.42,dz,.5,.04,.5,'#1d3a33'); const e = bx(g,dx,.52,dz,.42,.22,.42,'#3fae8f',{glow:1}); e.visible = false; eyes[i] = e; }
  });
  const pane = bx(g,.5,.15,.5,2,.1,2,'#1c0f3a',{glow:1}); pane.visible = false;
  const stars = []; const r = rng(x*7+z); for (let i=0;i<14;i++) stars.push(bx(g,.5+(r()-.5)*1.8,.22,.5+(r()-.5)*1.8,.08,.02,.08,'#c9b8ff',{glow:1}));
  g.eyes = eyes; g.pane = pane; g.lit = on => { pane.visible = on; stars.forEach(m => m.visible = on); }; g.lit(false);
  return g;
}

// ---------- the old Threshold Ruin's plan (kept for the hall helpers below) ----------
function ruinLights(s){ lights(s,.62,.7); const p = new TH.PointLight('#e8dcff', .8, 30); p.position.set(0,8,0); s.add(p); }
// HUD boss bar, as the game draws it: name, notched bar, and the phase.
const PHASES = ['Dormant','Guard','Unbound','Bared Eye'];
const bar = (hp, ph) => { const n = Math.round(hp/10); return `Threshold Keeper  ${'▰'.repeat(n)}${'▱'.repeat(10-n)}  ${Math.round(hp)}% · ${PHASES[ph]}`; };

// ---------- the Keeper fight, start to finish ----------

// ---------- shared props ----------
const SATS = [0,1,2,3,4,5].map(i => { const a = i/6*Math.PI*2 + .3, d = 17 + (i%2)*5; return [Math.cos(a)*d, Math.sin(a)*d]; });

// ---------- the Threshold Stronghold (ThresholdStrongholdPiece, to scale) ----------
// Piece coordinates: x across, z inward from the stair, y up from the floor; the surface at y 15. Cut away: walls on the
// camera's side are kept one block high.
function strongVB(vb){
  const SB = C.brick, S2 = C.brick2, MO = 'mossy_stone_bricks', CR = 'polished_andesite';
  const st = (x,y,z) => vb.add(x,y,z, hn(x,y,z) > .78 ? MO : hn(z,x,y) > .82 ? CR : (hn(x+1,y,z) > .5 ? SB : S2));
  const room = (x0,z0,x1,z1,h,floor) => { for (let x=x0;x<=x1;x++) for (let z=z0;z<=z1;z++){ const e = x===x0||x===x1||z===z0||z===z1; vb.add(x,0,z, floor || (hn(x,0,z)>.7?S2:SB)); if (!e) continue; const hh = (x===x1 || z===z0) ? 1 : h; for (let y=1;y<=hh;y++) st(x,y,z); } };
  // stair down from y 15 to y 1, walls each side
  for (let z=0;z<=14;z++){ const f = Math.max(1, 15-z); vb.add(10,f-1,z,S2); vb.add(11,f-1,z,S2); vb.add(12,f-1,z,S2); for (let y=f;y<=f+3;y++) st(9,y,z); st(13,f,z); }
  room(9,15,13,21,3);
  room(3,21,19,31,4);
  for (let x=4;x<=18;x++) for (let y=1;y<=3;y++) if (x%3) vb.add(x,y,30,'bookshelf'); // shelves along the back of the library
  for (let z=23;z<=29;z+=2) for (let y=1;y<=3;y++) vb.add(4,y,z,'bookshelf');
  vb.add(11,1,26,'lectern');
  room(6,31,16,37,3);
  room(4,37,18,49,5, C.brick2);
  for (let x=8;x<=15;x++) for (let z=39;z<=46;z++) vb.add(x,1,z,C.brick); // the dais
  for (const x0 of [5,16]) for (let x=x0;x<=x0+1;x++) for (let z=40;z<=45;z++){ vb.add(x,0,z,'lava'); if (x===x0) vb.add(x-1,1,z,'iron_bars'); }
  // the mural over the far wall: the frame with an Eye set in it
  const MU = ["QQQQQQQ","Q.OOO.Q","Q.OCO.Q","Q.OOO.Q","QQQQQQQ"]; MU.forEach((r,j) => [...r].forEach((c,i) => vb.add(8+i, 6-j, 50, c==='O'?C.obs:c==='C'?'crying_obsidian':c==='Q'?C.pur2:c==='P'?C.pur:C.es)));
  // offshoots: guardroom, cistern, map room, cells
  room(-8,13,2,19,4); for (let x=3;x<=8;x++) vb.add(x,0,16,SB);
  room(-12,22,-2,30,4); for (let x=-11;x<=-3;x++) for (let z=23;z<=29;z++) vb.add(x,0,z,'water'); for (let x=-1;x<=2;x++) vb.add(x,0,24,SB);
  room(24,22,32,30,4); for (let x=19;x<=23;x++) vb.add(x,0,28,SB); vb.add(28,0,26,'cartography_table'); vb.add(28,0,25,C.obs); vb.add(28,0,27,C.obs); vb.add(27,0,26,C.obs); vb.add(29,0,26,C.obs);
  room(22,32,32,42,4); for (let x=15;x<=21;x++) vb.add(x,0,34,SB); for (let z=33;z<=41;z+=3) for (let x=23;x<=31;x++) if (x%2) vb.add(x,1,z,'iron_bars');
  // the surface in front of the stair, and the camp's ground
  for (let x=-14;x<=36;x++) for (let z=-22;z<=-1;z++){ if (x>=9 && x<=13 && z>=-1) continue; vb.add(x,15,z, hn(x,z,5)>.85?'coarse_dirt':C.grass); vb.add(x,14,z,C.dirt); }
  for (let x=8;x<=14;x++){ st(x,16,-1); st(x,17,-1); if (x===8||x===14) for (let y=18;y<=19;y++) st(x,y,-1); } // the gatehouse
}
// StrongholdCampPiece: wool tents on dark oak, a white banner on a dark oak post
function tent(g, x, y, z, ry, col='white_wool'){ const t = new TH.Group(); t.position.set(x,y,z); t.rotation.y = ry; for (let i=0;i<4;i++) bx(t,0,.5+i*.5,0,4-i*1.2,.5,4.2,i%2?'light_gray_wool':col); bx(t,0,1.2,2.15,1,1.4,.05,'dark_oak_planks'); g.add(t); return t; }
function banner(g, x, y, z){ bx(g,x,y+1.5,z,.12,3,.12,bcol('dark_oak_log'),{flat:1}); bx(g,x,y+2.2,z+.1,.9,1.8,.05,'white_wool'); bx(g,x,y+2.4,z+.13,.5,.5,.03,'black_wool'); }
W.SC.entry_stronghold = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#9fc4e8'); s.fog = new TH.Fog('#9fc4e8', 110, 230); ruinLights(s);
  const g = new TH.Group(); g.position.set(-11,0,-26); s.add(g);
  const vb = new VB(); strongVB(vb); vb.build(g);
  tent(g,-2,15.5,-12,.4); tent(g,24,15.5,-14,-.5); banner(g,4,15.5,-6); banner(g,19,15.5,-7);
  blk(g,'campfire',11,16,-12); const fire = pfx(g,'large_smoke',{n:10,r:.5,size:.5,add:false,col:'#c8c8c8',seed:3}); fire.position.set(11,17.4,-12); bx(g,9,15.8,-12,1.6,.4,.5,'dark_oak_log'); bx(g,13,15.8,-12,1.6,.4,.5,'dark_oak_log');
  blk(g,'barrel',30,16,-4); blk(g,'barrel',31,16,-4); blk(g,'hay_block',26,16,-18); blk(g,'fletching_table',27,16,-17); blk(g,'cartography_table',29,16,-5);
  const pil = [[2,-8],[20,-10],[7,-16],[16,-3],[27,-9]].map(([x,z],i) => { const p = person(i === 4 ? '#3a3a40' : '#5a6470'); p.position.set(x,15.5,z); g.add(p); return p; });
  const fr = frameRing(g, 11, 2, 42, [0,4,6]); fr.eyes[0].visible = true;
  blk(g,'spawner',11,1.5,38.5); // the silverfish spawner
  const chest = new TH.Group(); bx(chest,0,0,0,.9,.8,.9,'oak_planks'); bx(chest,0,.42,0,.92,.1,.92,'spruce_planks'); chest.position.set(8,1.4,35); g.add(chest); // a chest (drawn: the game draws chests as an entity)
  const alt = new TH.Group(); blk(alt,'void_altar',0,-.3,0); alt.position.set(14,1.3,33); g.add(alt);
  [[7,1.4,32],[15,1.4,36],[25,1.4,41],[-7,1.4,18],[31,1.4,23],[25,1.4,23]].forEach(([x,y,z]) => blk(g,'barrel',x,1,z));
  const chart = itemModel('chart',.06), surv = itemModel('chart',.06); g.add(chart, surv);
  const pl = person(); g.add(pl);
  const P = [[0,11,15.5,-20],[3,11,15.5,-4],[4,11,15.5,-.5],[9,11,1.5,14],[11,11,1,18],[14,11,1,24],[17,11,1,28],[19,11,1,32],[22,9,1,34],[25,9,1,34],[27,11,1,37],[30,10,2,40],[36,10,2,40]];
  const L = [{t:'The pillagers’ survey camp: tents, campfire, banners', p:V3(0,22,-38)},{t:'Corridor; the guardroom off its side', p:V3(-14,6,-8)},{t:'Survey library and its lectern', p:V3(0,8,0)},{t:'Cistern', p:V3(-18,6,0)},{t:'Map room', p:V3(17,6,0)},{t:'Storeroom: the chest, a spent Void Altar', p:V3(0,6,8)},{t:'Cells', p:V3(16,6,11)},{t:'Portal room: the 2×2 frame between lava pools', p:V3(0,11,17)},{t:'You', p:V3(), hide:true},{t:'', p:V3(), hide:true}];
  return {scene:s, cam:{fov:50}, labels:L,
    film:{dur:40, steps:[
      [0,'A Threshold Stronghold from the surface. Pillagers found it first: two tents, a campfire with benches, crates, banners, four of them and a captain.'],
      [4,'The stair goes down 15 blocks from a dug-out gatehouse. Where the ground stands higher, a ladder shaft runs up to it.'],
      [9,'A corridor in old stone brick, mossy and cracked, with the guardroom off one side: arrows and sometimes a worn crossbow in its barrels.'],
      [13,'The survey library. Its lectern holds one of the builders’ five survey books. The cistern lies off one side, the map room off the other.'],
      [18,'The storeroom: the chest with the Cluster Chart and a Keeper’s Survey, and a spent Void Altar. Its barrels and the cells’ hold supplies.'],
      [25,'The cells beyond, behind iron bars. Pillagers hold a few of these rooms, so the way in is never quite empty.'],
      [28,'The portal room: the 2×2 frame on a dais between railed lava pools, a silverfish spawner, and the builders’ mural of the frame over the far wall.'],
      [34,'One stronghold in four is the deep kind they never found: 56 blocks down, its stair caved in, unlit and infested, with no camp at all.']],
      cam(t){ return {p:kf([[0,30,40,-62],[5,22,34,-44],[9,-12,32,-32],[13,0,40,-26],[18,12,34,-14],[25,32,32,-4],[29,4,32,-4],[34,34,56,-46],[40,34,60,-50]],t), t:kf([[0,0,14,-36],[5,0,8,-20],[9,-6,0,-8],[13,0,0,0],[18,0,0,8],[25,14,0,10],[29,0,0,17],[34,0,0,2],[40,0,0,0]],t)}; }},
    update(T,dt,L2){ const t = this.ft; const p = kf(P, t); pl.position.copy(p); pl.userData.walk(T, kf(P,t+.05).distanceTo(p) > .01); face(pl, p, kf(P,t+.3));
      pil.forEach((q,i) => { q.rotation.y = T*.2 + i; });
      fire.scale.y = 1 + Math.sin(T*9)*.2;
      L[8].hide = false; L[8].p.copy(p).add(V3(-11,2.8,-26));
      chart.visible = surv.visible = t > 19 && t < 26; chart.position.set(7.6,2.6 + Math.sin(T*2)*.1,35); surv.position.set(8.6,2.6 + Math.cos(T*2)*.1,35); chart.rotation.y = surv.rotation.y = T;
      L[9].hide = !(t > 19 && t < 26); L[9].t = 'Cluster Chart · Keeper’s Survey'; L[9].p.set(-3,4.4,9);
      L.forEach((l,i) => { if (i < 8) l.hide = !((i===0 && t < 5) || (i===1 && t > 8 && t < 13) || (i===2 && t > 12 && t < 18) || (i===3 && t > 13 && t < 18) || (i===4 && t > 14 && t < 18) || (i===5 && t > 18 && t < 25) || (i===6 && t > 24 && t < 29) || (i===7 && t > 28)); }); }
  };
};

// ---------- the Keeper's dungeon (KeeperDungeonPiece, to scale) ----------
// a builders' urn: the game's decorated pot (drawn: it is a block-entity model), in terracotta
function urn(g, x, y, z, col='terracotta'){ const u = new TH.Group(); bx(u,0,0,0,.7,.6,.7,col); bx(u,0,.38,0,.45,.16,.45,col); bx(u,0,.48,0,.55,.06,.55,col); u.position.set(x,y,z); g.add(u); return u; }

// ---------- the arrival court (ArrivalCourtPiece and its three forms) ----------

// ---------- the Drifting Ender Eye ----------

// ---------- the Keeper's moves, one at a time ----------

// ---------- walking away: the reset ----------

// ---------- the vault, and the Chart unfolding into the cluster ----------

// ---------- the 2×2 frame ----------
W.SC.entry_frame = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#140e20'); ruinLights(s);
  const base = () => { const vb = new VB(); for (let x=-5;x<=6;x++) for (let z=-5;z<=6;z++) vb.add(x,0,z, Math.max(Math.abs(x-.5),Math.abs(z-.5)) > 5 ? C.es : C.obs); return vb; };
  const variant = (name, socks, pre) => ({name, cam:{t:V3(.5,1,.5), d:13, el:.75}, build(g){ base().build(g); this.f = frameRing(g, 0, .9, 0, socks); this.pl = person(); g.add(this.pl); this.eye = itemModel('eye',.05); g.add(this.eye); this.b = burst(g,'#7f5cff'); },
    film:{dur:12, steps:[[0,`This ring has ${socks.length} sockets, ${pre ? (pre === 1 ? 'one Eye already in place' : 'two Eyes already in place') : 'all of them empty'}. Every stronghold leaves exactly two to fill.`],[2,'Use an Eye of Ender on an empty socket: vanilla’s placing sound and sparkle.'],[5.5,'The last Eye completes the ring and the 2×2 opening fills with portal.'],[8,'Step in. You land in the arrival room on the matching satellite island, 8 times as far out.']], cam:t => ({p:kf([[0,6,9,-8],[8,5,7,-7],[12,3,10,-9]],t), t:V3(.5,.8,.5)})},
    upd(t,T,L){ const d = this, empty = socks.slice(pre), f = d.f;
      socks.forEach((k,i) => { f.eyes[k].visible = i < pre || (i === pre && t > 3) || (i === pre+1 && t > 5.5); });
      f.lit(t > 5.6); showBurst(d.b, V3(.5,1.4,.5), (t-5.6)/.8);
      const tg = (k) => { const [dx,dz] = RING[k]; return V3(dx*1.6 - .3, .5, dz*1.6 - .3); };
      const A = tg(empty[0]), B = tg(empty[1]);
      const p = t < 3 ? V3(-3,.5,-4).lerp(A, Math.min(1,t/2.4)) : t < 5.5 ? A.clone().lerp(B, Math.min(1,(t-3)/2)) : t < 8 ? B : B.clone().lerp(V3(.5,.5,.5), Math.min(1,(t-8)/1));
      d.pl.position.copy(p); d.pl.visible = t < 9; face(d.pl, p, V3(.5,0,.5)); d.pl.userData.walk(T, t < 2.4 || (t > 3 && t < 5.4) || (t > 8 && t < 9));
      d.eye.visible = (t > 1.8 && t < 3) || (t > 4.4 && t < 5.5); d.eye.position.copy(p).add(V3(0,1.6,0)); d.eye.rotation.y = T*2;
      L[0].hide = false; L[0].t = `${socks.length} sockets · ${pre} prefilled · 2 to add`; L[0].p.set(.5,3.6,.5); }});
  const defs = {
    s2:variant('Two sockets', [0,6], 0), s3:variant('Three sockets', [2,4,7], 1), s4:variant('Four sockets', [0,2,4,6], 2),
    back:{name:'The way back', cam:{t:V3(0,-4,0), d:30, el:.3}, build(g){ const vb = new VB();
        for (let x=-6;x<=6;x++) for (let z=-4;z<=4;z++) vb.add(x,4,z,'end_stone_bricks'); island(vb,0,3,0,6,null,5);
        for (let x=-8;x<=8;x++) for (let z=-4;z<=4;z++){ vb.add(x,-13,z,C.obs); for (let y=-12;y<=-6;y++) if (z===4 && (x===-8||x===8)) vb.add(x,y,z,C.brick); }
        for (let x=-10;x<=10;x++) for (let z=-5;z<=5;z++){ vb.add(x,-5,z,C.grass); vb.add(x,-6,z,C.dirt); }
        vb.build(g); this.top = frameRing(g, 2, 4.9, -1, [0,2,4,6]); this.bot = frameRing(g, -.5, -12.1, -.5, [0,4,6]);
        [0,2,4,6].forEach(k => this.top.eyes[k].visible = true); [0,4,6].forEach(k => this.bot.eyes[k].visible = true); this.top.lit(true); this.bot.lit(true);
        this.pl = person(); g.add(this.pl); this.b1 = burst(g,'#7f5cff'); this.b2 = burst(g,'#7f5cff'); },
      film:{dur:12, steps:[[0,'Going home, step into the lit return frame in the arrival room.'],[2,'You come out at ÷ 8 in the Overworld. Not on the surface above, but beside the stronghold’s frame, deep underground.'],[6,'The trip back looks for a lit frame within 24 blocks of the mapped point at any depth and stands you two or three blocks out from its opening.'],[9.5,'With no frame there, you come out on the surface as before. Items and mobs dropping through always do.']], cam:t => ({p:kf([[0,10,10,16],[3,10,-2,18],[12,12,-4,18]],t), t:kf([[0,2,5,0],[3,0,-9,0],[12,0,-10,0]],t)})},
      upd(t,T,L){ const d = this; const p = t < 1.6 ? V3(-1.5,4.5,-.5).lerp(V3(2.5,4.5,-.5), t/1.6) : t < 2.2 ? V3(2.5,4.5,-.5) : V3(-3,-12.5,0);
        d.pl.position.copy(p); d.pl.visible = !(t > 1.8 && t < 2.4); d.pl.rotation.y = Math.PI/2; d.pl.userData.walk(T, t < 1.6);
        showBurst(d.b1, V3(2.5,5.5,-.5), (t-1.7)/.7); showBurst(d.b2, V3(-3,-11.5,0), (t-2.3)/.7);
        L[0].hide = false; L[0].t = 'End: arrival room'; L[0].p.set(0,8,0); L[1].hide = false; L[1].t = 'Overworld: the stronghold’s portal room, 15 blocks down'; L[1].p.set(0,-8.5,0); L[2].hide = !(t > 2.4); L[2].t = 'You, beside the frame'; L[2].p.copy(p).add(V3(0,2.6,0)); }}
  };
  return pickScene(s, defs, 's3', 4);
};

// ---------- the arrival room ----------
function arrivalVB(vb, o={}){
  const R = 6;
  island(vb,0,-1,0,o.isl || 12,sprouts(vb,0,-1,0,.93,(x,z) => Math.abs(x) <= R && Math.abs(z) <= R), o.seed || 21);
  for (let x=-R;x<=R;x++) for (let z=-R;z<=R;z++){ vb.add(x,0,z,hn(x,z,6) > .8 ? 'cracked_end_stone_bricks' : 'end_stone_bricks'); }
  for (let i=-R;i<=R;i++) for (const [x,z] of [[i,-R],[i,R],[-R,i],[R,i]]){ const h = Math.floor(hn(x*31+z*7,1,3)*4); for (let y=1;y<=h;y++) vb.add(x,y,z, (x+z)%3===0 ? C.pur2 : 'end_stone_bricks'); }
  vb.add(-R,3.6,-R,'end_rod'); vb.add(R,3.6,R,'end_rod');
  if (!o.eyrie){ vb.add(-5,1,4,'end_stone_brick_slab'); }
}
W.SC.entry_arrival = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:40, y0:-10, h:30, seed:44});
  const vb = new VB(); arrivalVB(vb); island(vb,70,10,-50,11,C.es,8); for (let i=0;i<4;i++){ const a = i*Math.PI/2+.4; for (let y=11;y<=22;y++) vb.add(70+Math.round(Math.cos(a)*7),y,-50+Math.round(Math.sin(a)*7),C.obs); } vb.build(s);
  const fr = frameRing(s, 2, .9, -1, [0,2,4,6]); [0,2,4,6].forEach(k => fr.eyes[k].visible = true); fr.lit(true);
  const br = new TH.Group(); blk(br,'threshold_frame',-4,.9,3); blk(br,'threshold_frame',-3,.9,4); s.add(br);
  const G = gateHalf(s, -4, 1.4, -4, Math.PI/4), E = gateHalf(s, 66, 12.4, -46, Math.PI/4 + Math.PI);
  for (let x=-1;x<=1;x++) for (let z=-1;z<=1;z++) blk(s,'polished_void_slate_slab',9+x,.75,8+z); for (const [x,z] of [[-1,-1],[1,1]]){ blk(s,C.pur2,9+x,1.5,8+z); blk(s,'soul_lantern',9+x,2.5,8+z); } const WS = gateHalf(s, 9, 2.6, 8, -.6); WS.lit(true);
  const pl = person(); s.add(pl); const key = itemModel('trial-key',.06); s.add(key);
  const fl = burst(s,'#7f5cff'), f2 = burst(s,'#c58cff'), beam = beamMesh(s,'#c58cff',.12), pearl = itemModel('pearl',.04); s.add(pearl);
  const dr = dragonModel(); dr.scale.setScalar(.7); s.add(dr);
  return {scene:s, cam:{fov:50}, labels:[{t:'Return frame: lit, four Eyes', p:V3(2.5,3,-.5)},{t:'A broken frame', p:V3(-3.5,3,3.5)},{t:'The island’s Rift Gate half: open out, chained on the Eyrie’s side', p:V3(-4,5.4,-4)},{t:'The Eyrie, 2,000 to 6,000 blocks away', p:V3(70,26,-50)},{t:'You', p:V3(), hide:true},{t:'The waystone: an extra gate, already lit', p:V3(9,5,8)}],
    film:{dur:30, steps:[
      [0,'You arrive inside a ruined, roofless hall at the middle of a satellite island: walls one to three blocks high, with gaps. Its plan differs on every island.'],
      [4,'Behind you, the return frame, already lit with four Eyes. It takes you back beside the stronghold’s frame at home.'],
      [8,'In one corner a broken frame, two blocks of it and a slab: a hint that frames are just objects.'],
      [11.5,'In another, the island’s own Rift Gate half, pre-paired with a half on the Eyrie. It stays wrapped in chains until a Threshold Key from a dungeon opens it.'],
      [15,'A Threshold Key frees the link both ways: the chains fall, and its partner on the Eyrie lets you back.'],
      [20,'Throw an ender pearl into it. One pearl per trip, and you’re standing on the Eyrie.'],
      [25,'No hostile mob spawns in the arrival room. Outside stand a lit waystone and, farther out, the arrival court. Nobody arrives with elytra, so the first visit is on foot.']],
      cam(t){ return {p:kf([[0,9,9,13],[5,-2,10,13],[9,-10,8,9],[13,-12,8,-6],[17,-2,10,-14],[21,10,20,-14],[26,50,24,-24],[30,58,26,-28]],t), t:kf([[0,0,1,0],[5,2,1,-.5],[9,-3,1,3],[13,-4,2,-4],[17,-4,2,-4],[21,20,8,-20],[26,66,14,-46],[30,68,14,-48]],t)}; }},
    update(T,dt,L){ const t = this.ft;
      const p = t < 20.6 ? kf([[0,0,.5,0],[1,0,.5,0],[4,.5,.5,.3],[8,-1.5,.5,1.5],[11,-2,.5,-1],[14,-3,.5,-2.6],[20,-3,.5,-2.6]], t) : kf([[20.6,64.5,11.5,-44],[22,65,11.5,-44],[25,68,11.5,-48]], t);
      pl.position.copy(p); pl.visible = !(t > 20.2 && t < 20.7); pl.userData.walk(T, (t > 1 && t < 14) || (t > 22 && t < 25)); face(pl, p, t < 15 ? V3(-4,0,-4) : t < 20.6 ? V3(-4,0,-4) : V3(70,0,-50));
      showBurst(fl, V3(0,1.5,0), t/.8);
      key.visible = t > 15 && t < 16.4; key.position.set(-3.5, 2 + (t-15)*.3, -3.4); key.rotation.y = T*2;
      const lit = t > 16.2; G.lit(lit); E.lit(t > 17.2); G.col.forEach((c,k) => { c.visible = !lit || (t < 17 && c.position.y > 0); if (lit && t < 17){ c.position.y = 1.1 + k*.32 - (t-16.2)*6; } });
      E.col.forEach(c => c.visible = t < 17.2);
      beam.visible = t > 16.5 && t < 19; if (beam.visible){ beam.material.opacity = Math.max(0, .9 - (t-16.5)*.35); beamBetween(beam, V3(-4,1.4,-4), V3(66,12.4,-46)); }
      pearl.visible = t > 19.4 && t < 20.2; pearl.position.copy(kf([[19.4,-2.8,2,-2.4],[20.2,-3.9,1.6,-3.8]], t));
      showBurst(f2, V3(65,12.5,-45), (t-20.4)/.8);
      const a = T*.3; dr.position.set(70+Math.cos(a)*12, 30, -50+Math.sin(a)*12); dr.lookAt(70+Math.cos(a+.2)*12, 30, -50+Math.sin(a+.2)*12); dr.userData.anim(T);
      L[4].hide = false; L[4].p.copy(p).add(V3(0,2.6,0)); }};
};

// ---------- the Eyrie's ring of halves ----------

// ---------- the main stronghold's portal ----------
W.SC.entry_main_portal = () => {
  const s = new TH.Scene(); lights(s,.72,.85); atmos(s,{R:40, y0:30, h:24, seed:72, top:'#2a1440'});
  const vb = new VB();
  for (let x=-7;x<=7;x++) for (let z=-7;z<=7;z++){ vb.add(x,0,z, hn(x,z,2)>.7?'mossy_stone_bricks':C.brick); if (x===-7 || z===-7) for (let y=1;y<=5;y++) vb.add(x,y,z, hn(x,y,z)>.6?C.brick2:C.brick); }
  for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++){ const e = Math.max(Math.abs(x),Math.abs(z)); if (e===2 && Math.abs(x)!==Math.abs(z)) vb.add(x,1,z,C.frame); if (e===2) vb.add(x,.6,z,C.brick2); }
  for (let x=-1;x<=1;x++) vb.add(x,0,6,'lava'); for (let x=-2;x<=2;x++) for (let k=0;k<3;k++) vb.add(x,1+k,-6+k,C.brick2);
  island(vb,0,40,0,13,(x,z,n,d)=> d<3?null:sprouts(vb,0,40,0,.92,(a,b) => Math.abs(a) <= 3 && Math.abs(b) <= 3)(x,z,n),12); for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++) vb.add(x,41,z,'end_stone_bricks');
  for (let i=0;i<5;i++){ const a = i/5*6.28+.6, x = Math.round(Math.cos(a)*11), z = Math.round(Math.sin(a)*11); for (let y=41;y<=52+i%3*2;y++) vb.add(x,y,z,C.obs); }
  vb.build(s);
  const eyes = []; for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++){ const e = Math.max(Math.abs(x),Math.abs(z)); if (e===2 && Math.abs(x)!==Math.abs(z)) eyes.push(bx(s,x,1.5,z,.4,.2,.4,'#3fae8f',{glow:1})); }
  const pane = bx(s,0,.75,0,3,.1,3,'#1c0f3a',{glow:1});
  const rr = []; for (let i=0;i<6;i++){ const a = i/6*Math.PI*2+.3; rr.push(gateHalf(s, Math.cos(a)*9, 42.4, Math.sin(a)*9, Math.PI/2 - a)); }
  const fr = frameRing(s, -.5, 41.9, -.5, [0,2,4,6]); [0,2,4,6].forEach(k => fr.eyes[k].visible = true); fr.lit(true);
  const chest = new TH.Group(); bx(chest,0,0,0,.9,.7,.9,'oak_planks'); const lid = bx(chest,0,.4,0,.92,.12,.92,'spruce_planks'); chest.position.set(5,1,-5); s.add(chest);
  const it = [['portal','A Rift Gate'],['pearl','2 to 6 pearls'],['tuning-fork','maybe a Tuning Fork']].map(([n]) => { const m = itemModel(n,.05); s.add(m); return m; });
  const pl = person(); s.add(pl); const dr = dragonModel(); s.add(dr);
  const posts = [0,1,2].map(i => { const p = postModel(); const a = i*2.1+1; p.position.set(Math.cos(a)*7, 41.5, Math.sin(a)*7); s.add(p); return p; });
  const cl = cloudBoxes(s, 40, 22, 58, '#c9a3e0', .25, 3);
  const fl = burst(s,'#7f5cff'), f2 = burst(s,'#7f5cff');
  return {scene:s, cam:{fov:50}, labels:[{t:'Main stronghold: the portal room', p:V3(0,5,0)},{t:'Chest: a Rift Gate, pearls, Eyes', p:V3(5,3,-5)},{t:'The Eyrie, inside the dragon’s domain', p:V3(0,48,0)},{t:'Chain Posts: no flying under the clouds', p:V3(posts[0].position.x,46,posts[0].position.z)}],
    film:{dur:28, steps:[
      [0,'The Chart’s red X: the main stronghold, a full vanilla-style stronghold at the cluster’s centre.'],
      [3,'Its portal room has twelve frames, as in vanilla, and one new thing: a chest with a loose Rift Gate, pearls and Eyes.'],
      [8,'Fill the frames and the portal lights. It goes straight to the cluster’s Eyrie, however far the room sits from the cluster’s centre.'],
      [13,'You land at the Eyrie’s portal in the Spire’s forecourt, under the dragon and its storm. This is the high-risk door, for players who know what they’re doing.'],
      [19,'The way home is the lit portal you landed beside. Every link to the satellites is still chained.'],
      [23,'No credits roll, ever: End frames mark you as having seen them, since the vanilla dragon is cut.']],
      cam(t){ return {p:kf([[0,14,12,14],[7,10,8,10],[12,9,10,12],[13,14,52,20],[20,20,58,26],[28,-22,56,30]],t), t:kf([[0,0,1,0],[7,3,1,-3],[12,0,1,0],[13,0,42,0],[28,0,44,0]],t)}; }},
    update(T,dt,L){ const t = this.ft;
      eyes.forEach((e,i) => e.visible = t > 8 + i*.25); pane.visible = t > 11; showBurst(fl, V3(0,1.5,0), (t-11)/.8);
      lid.rotation.x = t > 4 ? -1.1 : 0; lid.position.z = t > 4 ? -.35 : 0; lid.position.y = t > 4 ? .65 : .4;
      it.forEach((m,i) => { m.visible = t > 4.4 + i*.5 && t < 12; m.position.set(4.4 + i*.6, 2.2 + Math.sin(T*2+i)*.1, -4.4); m.rotation.y = T; });
      const p = t < 12.5 ? kf([[0,-4,.5,5],[3,3.6,.5,-3.6],[7.5,3.6,.5,-3.6],[10,2.6,.5,.4],[11.6,0,.5,0],[12.5,0,.5,0]], t) : kf([[12.5,1,42.5,1.5],[13.5,1,42.5,1.5],[18,4,42.5,4]], t);
      pl.position.copy(p); pl.visible = !(t > 11.8 && t < 13); pl.userData.walk(T, (t < 3) || (t > 7.5 && t < 11.6) || (t > 13.5 && t < 18)); pl.rotation.y = t < 12 ? -.8 : .5;
      showBurst(f2, V3(1,43.5,1.5), (t-12.8)/.8);
      const a = T*.35; dr.position.set(Math.cos(a)*14, 56, Math.sin(a)*14); dr.lookAt(Math.cos(a+.2)*14, 56, Math.sin(a+.2)*14); dr.userData.anim(T);
      posts.forEach(q => q.userData.anim(T)); cl.forEach(c => c.position.x += c.userData.v*.02); }};
};

// ---------- Eyes of Ender in a cluster (buttons) ----------

// ---------- the builders' murals (RuinBuild.mural: five designs in blocks) ----------
W.SC.entry_murals = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#140e20'); lights(s,.55,.5);
  const MU = [
    [".PPPPP.","PWOOOWP","POCCCOP","PWOOOWP",".PPPPP."],
    ["O.....O",".O...O.","..OCO..",".WWWWW.","..WWW.."],
    ["C.....C","...O...",".C.OO.C","...O...","C.....C"],
    ["..Q.Q..","..Q.Q..",".PPPPP.",".POCOP.",".PPPPP."],
    ["QQQQQQQ","Q.OOO.Q","Q.OCO.Q","Q.OOO.Q","QQQQQQQ"]];
  const caps = ['The Eye','Dragon over its island','The cluster','Keeper in chains','Frame with an Eye'];
  const col = c => c==='O' ? C.obs : c==='C' ? 'crying_obsidian' : c==='P' ? C.pur : c==='Q' ? C.pur2 : c==='W' ? 'worn_end_stone' : C.es;
  const vb = new VB();
  for (let x=-22;x<=22;x++) for (let y=0;y<=9;y++) vb.add(x,y,0, hn(x,y,0)>.8?'cracked_end_stone_bricks':'end_stone_bricks');
  for (let x=-22;x<=22;x++) for (let z=1;z<=6;z++) vb.add(x,-1,z,(x+z)%2?C.obs:C.es);
  MU.forEach((m,k) => { const x0 = -20 + k*9;
    m.forEach((r,j) => [...r].forEach((c,i) => vb.add(x0+i, 7-j, .5, hn(x0+i,7-j,19) < .08 ? 'worn_end_stone' : col(c))));
    for (let i=-1;i<=7;i++){ vb.add(x0+i, 2.5, .7, 'end_stone_brick_slab'); vb.add(x0+i, 8.5, .7, 'end_stone_brick_stairs'); } });
  vb.build(s);
  const torch = new TH.PointLight('#ffd9a0', 1.6, 14); s.add(torch); const tb = glowBall(s,'#ffd9a0',.15);
  return {scene:s, cam:{target:V3(0,5,0), dist:64, el:.12, az:0, min:10, max:90}, labels:caps.map((c,i) => ({t:c, p:V3(-17 + i*9, i%2 ? 1.4 : 9.6, .8)})),
    update(T){ const x = Math.sin(T*.3)*19; torch.position.set(x, 5, 3); tb.position.set(x, 5, 3); }};
};

const DOCK_A = -19.5, DOCK_B = 19.5, LITH_Y = -.6;


// ---------- the Lith's schedule, by bell, redstone and compass ----------

// ---------- bringing a Lith down ----------

// ---------- eight Liths, one model ----------

// ---------- riding a Void Drifter ----------

// ---------- the charged leap, worked out (buttons) ----------

// ---------- jumping under different gravity (picker) ----------
W.SC.entry_gravity = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:40, y0:-4, h:20, seed:89});
  tearsSea(s, -8, 200, 12);
  const vb = new VB(); for (let x=-6;x<=0;x++) for (let z=-3;z<=3;z++){ vb.add(x,0,z,C.es); vb.add(x,-1,z,C.es2); } for (let x=6;x<=30;x++) for (let z=-3;z<=3;z++){ vb.add(x,0,z,C.es); vb.add(x,-1,z,C.es2); } vb.build(s);
  for (let x=6;x<=30;x+=2) bx(s,x,.52,3.2,.1,.04,.6,'#5a4a6a');
  const pl = person(); s.add(pl);
  const arc = new TH.Line(new TH.BufferGeometry().setFromPoints(new Array(200).fill(0).map(() => V3())), new TH.LineBasicMaterial({color:'#5ff2d6'})); s.add(arc);
  const field = new TH.Mesh(new TH.SphereGeometry(12, 24, 16), new TH.MeshBasicMaterial({color:'#8ff0ff', transparent:true, opacity:.08, depthWrite:false})); s.add(field);
  const cry = blk(s,'drift_crystal',3,3,-6,{s:2});
  // Jump physics per tick: vy starts at the jump strength, then (vy - g) × 0.98; sprint-jumping keeps about 0.28 blocks a tick sideways.
  const G = {normal:['No effect',.42,.08,'Vanilla: about 1.25 blocks up'], drift:['Drifting',.504,.052,'Gravity −35%, jump +20%, no fall damage'], drift2:['Drifting II',.588,.024,'Gravity −70%, jump +40%, no fall damage'], weight:['Weight',.357,.12,'Gravity +50%, jump −15%, knockback resisted'], field:['In a Drift field',.42,.02,'A quarter of normal gravity, no fall damage']};
  const defs = {}; Object.entries(G).forEach(([k,[n,v0,g,txt]]) => defs[k] = {name:n, cam:{t:V3(6,3,0), d:34, el:.25}, build(){ const P = []; let y = 0, x = 0, vy = v0; for (let i=0;i<199;i++){ y += vy; x += .28; vy = (vy - g)*.98; P.push(V3(x,y,0)); if (y < -.01 && i > 2) break; } this.P = P; this.peak = Math.max(...P.map(p => p.y)); },
    upd(t,T,L){ const P = this.P, a = arc.geometry.attributes.position.array; for (let i=0;i<200;i++){ const q = P[Math.min(P.length-1,i)]; a[i*3] = q.x; a[i*3+1] = q.y + .5; a[i*3+2] = 0; } arc.geometry.attributes.position.needsUpdate = true; arc.geometry.computeBoundingSphere();
      field.visible = cry.visible = k === 'field'; field.position.set(3,3,-6);
      const u = (t % (P.length/20 + 1.5))*20, q = P[Math.min(P.length-1, Math.floor(u))]; pl.position.set(q.x, Math.max(q.y,0) + .5, 0); pl.rotation.y = Math.PI/2; pl.userData.walk(T, false);
      L[0].hide = false; L[0].t = `${n}: ${this.peak.toFixed(2)} blocks up · ${P[P.length-1].x.toFixed(1)} blocks along · ${(P.length/20).toFixed(2)} s in the air`; L[0].p.set(P[P.length-1].x/2, this.peak + 2.5, 0);
      L[1].hide = false; L[1].t = txt; L[1].p.set(P[P.length-1].x/2, -1.5, 3); }});
  return pickScene(s, defs, 'drift', 2);
};

// ---------- Drift fields and Suspended End Stone ----------
W.SC.entry_suspended = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:40, y0:-4, h:24, seed:90, biome:'crystal_shelf'});
  tearsSea(s, -14, 200, 12);
  const vb = new VB(); island(vb,-10,0,0,6,(x,z,n)=> n>.85?'shelf_crystal':C.es,11); island(vb,16,0,2,5,C.es,12);
  for (let y=1;y<=6;y++) vb.add(-10,y,-3,'shelf_crystal_'+(y===1?'foot':y===6?'tip':'shaft')); vb.build(s);
  const cry = blk(s,'drift_crystal',-10,7.3,-3,{s:1.6}), lever = new TH.Group(); lever.position.set(-9,.5,-2); blk(lever,'lever',0,.5,0); s.add(lever);
  const cryOn = cry.material, cryOff = cryOn.clone(); cryOff.color.set('#6a7a84'); cryOff.emissiveIntensity = 0;
  const field = new TH.Mesh(new TH.SphereGeometry(12, 28, 18), new TH.MeshBasicMaterial({color:'#8ff0ff', transparent:true, opacity:.07, depthWrite:false})); field.position.set(-10,7,-3); s.add(field);
  const fw = new TH.Mesh(new TH.SphereGeometry(12, 16, 10), new TH.MeshBasicMaterial({color:'#8ff0ff', wireframe:true, transparent:true, opacity:.15})); fw.position.copy(field.position); s.add(fw);
  const br = []; for (let i=0;i<12;i++) br.push(blk(s,'suspended_end_stone',-3+i,0,0)); br.forEach(m => { m.add(new TH.Mesh(BGEO, M('#8ff0ff',{glow:1,op:.25}))); });
  const pl = person(); s.add(pl); const pot = itemModel('en-drifting',.05); s.add(pot); const hud = {t:'', hud:true};
  return {scene:s, cam:{fov:50}, labels:[hud,{t:'Drift Crystal: a field 12 blocks around it', p:V3(-10,10,-3)},{t:'', p:V3(), hide:true}],
    film:{dur:30, steps:[
      [0,'Out on the Crystal Shelf, a Drift Crystal holds a sphere of low gravity 12 blocks around it: a quarter of normal, and no fall damage.'],
      [3,'Suspended End Stone, eight end stone around a Shelf Crystal, stays exactly where you place it inside a natural field.'],
      [9,'Lay it out over the void and it hangs there: a bridge with no scaffolding.'],
      [13,'Past the field’s edge it falls like sand. The bridge can only go as far as the field reaches.'],
      [17,'So for the last gap, drink a Potion of Drifting: lighter gravity and longer jumps, in any dimension, for 3 minutes.'],
      [22,'Power the crystal with redstone and its field goes. A random tick later, each block left hanging falls.'],
      [27,'A Drift Crystal works only in the End, and never inside a dragon’s domain.']],
      cam(t){ return {p:kf([[0,-20,14,26],[9,-4,10,24],[17,8,8,22],[22,-2,12,26],[30,-6,14,30]],t), t:kf([[0,-8,3,0],[9,0,0,0],[17,8,0,0],[22,0,0,0],[30,-2,0,0]],t)}; }},
    update(T,dt,L){ const t = this.ft, off = t > 22;
      field.visible = fw.visible = !off; cry.material = off ? cryOff : cryOn; lever.rotation.z = off ? .7 : -.7;
      br.forEach((m,i) => { const placed = t > 3.5 + i*.8, x = -3 + i, out = x > 1.8; let y = 0;
        if (placed && out && i === 5) y = -Math.pow(Math.max(0,t - 3.5 - i*.8),2)*3;
        if (off) y = -Math.pow(Math.max(0, t - 22.2 - (i*.37 % 1.6)),2)*4;
        m.visible = placed && i <= 5 && y > -16; m.position.set(x, y, 0); });
      const p = kf([[0,-12,.5,1],[3,-7,.5,0],[6,-3,.5,0],[13,1,.5,0],[17,1.2,.5,0],[18.2,1.2,.5,0],[19.8,9,6,0],[21,13,.5,1],[30,14,.5,1]], t);
      pl.position.copy(p); pl.rotation.y = Math.PI/2; pl.userData.walk(T, (t < 13) || (t > 21 && t < 22));
      pot.visible = t > 16.8 && t < 18.2; pot.position.copy(p).add(V3(.4,1.6,.3)); pot.rotation.y = T;
      hud.t = t > 17.5 && t < 22 ? 'Potion of Drifting · gravity −35% · jump +20% · no fall damage' : off ? 'Crystal powered · no field' : 'Drift field · gravity ×0.25';
      L[2].hide = !(t > 13 && t < 16); L[2].t = 'Outside the field: falls like sand'; L[2].p.set(2,3,0); }};
};
const BGEO = new TH.BoxGeometry(1.04,1.04,1.04);

// ---------- Dimensional Phase: where you land (picker) ----------

// ---------- one gap, every way across (race) ----------
}
