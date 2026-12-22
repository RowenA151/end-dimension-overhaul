// Scenes for the lore area: WK.SC.<id> = () => ({scene, labels, cam, update, film, picks, ...}) using the kit in window.WK.
// Chapters: the maybes, lore and the Sift, sound, naming and compatibility, how it was built, cut and resolved.
{
const W = window.WK;
const {TH, C, rng, hn, M, bx, VB, island, lights, V3, SC, ss, seg, kf, person, burst, showBurst, atmos, beamBetween, beamMesh, itemModel, pickScene, lab, clock, cloudBoxes} = W;

// ---------- small helpers ----------
const base = (o={}) => { const s = new TH.Scene(); lights(s, o.a ?? .8, o.d ?? .85); atmos(s, Object.assign({R:30, seed:7}, o)); return s; };
// a flat sound ring; showRing grows it from p over k in 0..1
const ring = (g, col, flat=true) => { const m = new TH.Mesh(new TH.TorusGeometry(1, .05, 6, 56), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:0, depthWrite:false, blending:TH.AdditiveBlending})); if (flat) m.rotation.x = Math.PI/2; m.visible = false; g.add(m); return m; };
const showRing = (m, p, k, R=8, op=.9) => { m.visible = k > 0 && k < 1; if (!m.visible) return; m.position.copy(p); const r = .3 + k*R; m.scale.set(r, r, 1); m.material.opacity = (1-k)*op; };
// own materials so fading one object does not fade every box of that colour
const own = m => { m.traverse(c => { if (c.isMesh){ c.material = c.material.clone(); c.material.transparent = true; c.userData.op0 = c.material.opacity; } }); return m; };
const fade = (m, o) => { m.traverse(c => { if (c.isMesh) c.material.opacity = (c.userData.op0 ?? 1)*o; }); m.visible = o > .01; };
const line = (g, col) => { const l = new TH.Line(new TH.BufferGeometry().setFromPoints([V3(),V3()]), new TH.LineBasicMaterial({color:col})); l.frustumCulled = false; g.add(l);
  l.set = (a,b) => { const p = l.geometry.attributes.position.array; p[0]=a.x;p[1]=a.y;p[2]=a.z;p[3]=b.x;p[4]=b.y;p[5]=b.z; l.geometry.attributes.position.needsUpdate = true; }; return l; };
// a health or charge bar that floats in the world
const hbar = (g, col, w=2) => { const b = new TH.Group(); bx(b,0,0,0,w+.12,.3,.12,'#140c1e',{flat:1}); const f = bx(b,0,0,.03,w,.2,.12,col,{glow:1}); g.add(b);
  b.userData.set = k => { k = Math.max(0, Math.min(1, k)); f.scale.x = Math.max(.001, w*k); f.position.x = -w/2 + w*k/2; }; b.userData.set(1); return b; };
const field = (g, col, r=6) => { const m = new TH.Mesh(new TH.SphereGeometry(r, 24, 14), new TH.MeshBasicMaterial({color:col, wireframe:true, transparent:true, opacity:.22, depthWrite:false})); g.add(m); return m; };
// a Rift Gate: the mod's rift_gate block, with a glow shell over it in the pane's colour (lit or dark)
const pane = (g, x, y, z, w, h, col, frame, ry=0) => { const p = new TH.Group(); p.position.set(x,y,z); p.rotation.y = ry; W.blk(p,'rift_gate',0,0,0,{s:w}); const f = bx(p,0,0,0,w*1.06,h*1.06,w*1.06,col,{glow:1, op:.3, add:1}); p.userData.pane = f; g.add(p); return p; };
const look = (m, p) => { m.rotation.y = Math.atan2(p.x - m.position.x, p.z - m.position.z); };
const arc = (a, b, h, u) => { const p = a.clone().lerp(b, u); p.y += Math.sin(Math.PI*u)*h; return p; };
const N0 = V3(0,0,0);
// ---------- real blocks (blocks.js): the mod's own blocks where they stand in game ----------

// ======================================================================
// LORE AND THE SIFT
// ======================================================================

// The history film: the Origin, the dragons, the purpur cities, the escape to the Deep Dark, the Overworld builders.
SC.lore_history = () => {
  const s = base({R:80, seed:61, y0:-40, h:60, n:320});
  const vb = new VB();
  island(vb,0,0,0,9,(x,z,n,d) => d < 2.6 ? null : 'void_slate',61);
  island(vb,44,0,0,10,C.es,62);
  // the Deep Dark floor, far below and to the side
  for (let x=-10;x<=10;x++) for (let z=-7;z<=6;z++){ vb.add(96+x,-30,z, hn(x,z,3)>.7 ? 'deepslate_tiles' : 'polished_deepslate'); vb.add(96+x,-31,z,'deepslate'); }
  for (let x=-5;x<=5;x++) for (let y=0;y<8;y++){ if (Math.abs(x) < 5 && y < 7 && y > 0) continue; vb.add(96+x,-29+y,-5,'reinforced_deepslate'); }
  for (let y=0;y<5;y++) for (const x of [-1,1]){ vb.add(104+x*1.5,-29+y,-3,'polished_deepslate'); } vb.add(104,-25,-3,'polished_deepslate');
  // the Overworld survey ruin
  for (let x=-11;x<=11;x++) for (let z=-8;z<=8;z++){ vb.add(150+x,0,z, hn(x,z,9)>.15 ? C.grass : C.dirt); vb.add(150+x,-1,z,C.dirt); }
  for (let x=-4;x<=4;x++) for (let z=-4;z<=4;z++){ const e = Math.max(Math.abs(x),Math.abs(z)); if (e===4 && hn(x,z,2) > .3) for (let y=1;y<=2+((x+z)&1);y++) vb.add(150+x,y,z, hn(x,y,z)>.5 ? C.brick : C.brick2); }
  vb.build(s);
  const sculk = new VB(), rs = rng(9);
  for (let i=0;i<40;i++){ const a = rs()*6.28, d = 3 + rs()*5; sculk.add(Math.round(Math.cos(a)*d), .52, Math.round(Math.sin(a)*d), C.sculk); }
  const sk = sculk.build(s); sk.forEach(m => { m.scale.y = .05; m.position.y = .5; });
  const deep = new VB(); for (let i=0;i<70;i++){ const x = Math.round((rs()-.5)*19), z = Math.round((rs()-.5)*12); deep.add(96+x,-29.45,z, rs()>.8 ? 'sculk_catalyst' : C.sculk, (rs(), undefined)); }
  deep.build(s).forEach(m => m.scale.y = .1);
  // well, fragments, First
  const well = bx(s,0,.35,0,4.4,.3,4.4,'void_well'); well.material = well.material.clone();
  const frags = [];
  for (let i=0;i<16;i++){ const m = bx(s,(rs()-.5)*12, 3+rs()*8, (rs()-.5)*12, .7+rs()*1.4, .7+rs()*1.4, .7+rs()*1.4, i%3 ? 'void_slate' : 'breathing_slate', {op:i%3 ? .75 : .8}); m.userData.p0 = m.position.clone(); m.userData.r0 = rs()*6; frags.push(m); }
  const firsts = [0,1,2].map(i => { const f = W.firstModel(); f.scale.setScalar(.5); f.position.set(Math.cos(i*2.1)*4.2, .5, Math.sin(i*2.1)*4.2); f.userData.r0 = -i*2.1 - Math.PI/2; s.add(f); return f; });
  const dr = W.dragonModel(); dr.scale.setScalar(.9); s.add(dr);
  const wave = new TH.Mesh(new TH.SphereGeometry(1,24,14), new TH.MeshBasicMaterial({color:'#e07cf5', transparent:true, opacity:0, depthWrite:false, blending:TH.AdditiveBlending, side:TH.DoubleSide})); s.add(wave);
  // the city: one instanced mesh per colour, revealed bottom-up by count
  const cv = new VB();
  for (let y=1;y<=16;y++) for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++){ const e = Math.max(Math.abs(x),Math.abs(z)); if (e===2 || y%5===0) cv.add(44+x,y,z, y%5===0 ? C.pur2 : C.pur); }
  for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++) if (Math.max(Math.abs(x),Math.abs(z))===3) cv.add(44+x,17,z,'end_stone_bricks');
  const city = cv.build(s); city.forEach(m => m.userData.n = m.count);
  const ship = new TH.Group(); for (let i=-3;i<=3;i++) bx(ship,i,0,0,1,1,2.2-Math.abs(i)*.25,C.pur); bx(ship,0,1.4,0,.2,2.4,.2,'dark_oak_planks',{flat:1}); bx(ship,0,1.8,0,.1,1.2,1.6,'white_wool'); bx(ship,-3.6,0,0,.4,.4,.4,'#e07cf5',{glow:1}); s.add(ship);
  const builders = [0,1].map(i => { const f = W.firstModel(); f.scale.setScalar(.5); f.position.set(40 + i*7, .5, 5); s.add(f); return f; });
  const enders = [0,1].map(i => { const e = W.endermanModel('#161018','#c58cff'); e.scale.setScalar(.5); e.position.set(40 + i*7, .5, 5); e.visible = false; s.add(e); return e; });
  const shulk = [[46.6,8,1],[41.4,12,-1]].map(([x,y,z]) => { const m = W.shulkerModel(); m.position.set(x,y,z); m.visible = false; s.add(m); return m; });
  const pops = [0,1].map(() => burst(s,'#c58cff'));
  // the escape
  const side = bx(s,104,-27.5,-3,2,3.2,.2,'dead_portal',{op:.6});
  const exiles = [0,1,2].map(i => { const f = W.firstModel(); f.scale.setScalar(.45); s.add(f); return f; });
  const shard = itemModel('echo-shard',.06); s.add(shard);
  const ward = W.humanoid('#0b3a40','#5ff2d6',{h:.9, body:'#0f4a52', headW:1.1}); ward.scale.setScalar(.55); ward.position.set(90,-29.5,2); s.add(own(ward));
  // the builders
  const kp = W.keeperModel(); kp.position.set(152,.5,-2); kp.scale.setScalar(.8); s.add(kp);
  const fr = new TH.Group(); for (const [x,z] of [[0,0],[1,0],[0,1],[1,1]]) W.blk(fr,'threshold_frame',x,.2,z); fr.position.set(146,.5,1); s.add(fr);
  const eyes = [0,1,2,3].map(i => bx(fr,(i&1),.75,(i>>1),.35,.12,.35,'#3fae8f',{glow:1}));
  const vault = new TH.Group(); W.blk(vault,'ruin_vault',0,1,0,{s:2, ry:Math.PI}); bx(vault,0,1.2,1.03,.8,.25,.03,'#e07cf5',{glow:1}); vault.position.set(154,0,-6.4); s.add(vault);
  const folk = [0,1,2].map(i => { const p = person(['#3d7fd0','#c0503a','#5a8a3a'][i]); p.scale.setScalar(.5); s.add(p); return p; });
  const eye = itemModel('eye',.07); s.add(eye); const chart = itemModel('chart',.07); s.add(chart);
  const hud = {hud:true, t:''}, L = [{t:'',p:V3()},{t:'',p:V3(),hide:true},{t:'',p:V3(),hide:true}];
  const eras = [[0,'I · The Origin'],[14,'II · The dragons'],[22,'III · The last work'],[38,'III · Endermen'],[46,'IV · The escape'],[64,'V · The builders']];
  return {scene:s, cam:{fov:48}, labels:[hud, ...L],
    film:{dur:80, steps:[
      [0,'Before the dragons. The First lived at wells of their own liquid, in an End where space was never quite reliable.'],
      [5,'They exist in slightly more dimensions than we do. What they built was phased and impossible.'],
      [9,'Wherever they walked, sculk grew, the way we leave footprints.'],
      [14,'Then a dragon’s egg fell from above, and the dragons’ whole world came down after it, with nearly every creature that lives here now.'],
      [18,'Wherever a dragon roosted, space held still. For the First that was an illness. Their wells decayed into void tears and they began to lose their shape.'],
      [22,'Before they finished, they built. The purpur cities are their last work: heavy and square, because for once they built in stable space.'],
      [31,'The ships carried them between islands, under a sky suddenly full of dragons.'],
      [38,'Then they lost themselves, and the dragons kept what was left. Those are the Endermen. Shulkers stayed on as the cities’ defenders.'],
      [46,'Some escaped. They reached the Deep Dark of the Overworld and built the Ancient Cities.'],
      [51,'At the centre of each stands a great frame pointing somewhere further than the End. The story never says whether anyone arrived.'],
      [56,'Beside it they kept a small frame of their own. It reaches only the Dead Lattice.'],
      [60,'Sculk is their residue, the Warden is residue given shape, and an Echo Shard is what a First leaves when it fades.'],
      [64,'Much later, Overworld people learned where Eyes of Ender point.'],
      [69,'They mapped a cluster and left survey stations: a chart of the islands, and a dragon on the vault door, because they knew what was there.'],
      [74,'The strongholds are theirs, and the Threshold Keepers are the guards they left, out in halls of their own in the Wastes. Every era is still out there to be read.']],
      cam(t){
        if (t < 14) return {p:kf([[0,16,11,20],[14,-12,9,18]],t), t:V3(0,2.5,0)};
        if (t < 22) return {p:kf([[14,-8,20,34],[22,10,26,40]],t), t:V3(4,8,0)};
        if (t < 46) return {p:kf([[22,64,12,30],[37,30,20,32],[46,50,9,16]],t), t:kf([[22,44,7,0],[37,44,9,0],[46,44,4,2]],t)};
        if (t < 64) return {p:kf([[46,112,-18,22],[56,92,-22,18],[64,86,-24,12]],t), t:kf([[46,96,-26,-2],[56,100,-27,-2],[64,94,-28,0]],t)};
        return {p:kf([[64,166,10,20],[80,140,9,16]],t), t:V3(150,2,-1)};
      }},
    update(T){
      const t = this.ft;
      let era = ''; for (const [a,n] of eras) if (t >= a) era = n; hud.t = era;
      // origin
      const still = seg(t,15,20);
      frags.forEach(m => { const q = m.userData.p0; m.position.set(q.x + Math.sin(T*.6+m.userData.r0)*.5*(1-still), q.y + Math.sin(T*.8+m.userData.r0)*.4*(1-still), q.z);
        if ((T*.5 + m.userData.r0) % 4 < .1 && still < .5) m.position.x += .8; m.position.x = m.position.x*(1-still) + Math.round(q.x)*still; m.position.y = m.position.y*(1-still) + Math.round(q.y)*still;
        m.rotation.set((T*.2+m.userData.r0)*(1-still), T*.3*(1-still), 0); });
      well.material.color.set('#ffffff').lerp(new TH.Color('#5a2a8a'), seg(t,17,22));
      sk.forEach(m => m.count = Math.round(40*seg(t,8,13)));
      firsts.forEach((f,i) => { f.userData.anim(T); f.scale.set(.5, .5*(1 + seg(t,17,22)*.35), .5); f.visible = f.visible && !(t > 17 && (T*3+i)%1 < .12*seg(t,17,22)); });
      // dragon: arrives over the origin, then patrols over the city
      let dp;
      if (t < 13) dp = V3(-60, 40, -40);
      else if (t < 23) { const a = (t-13)*.5; dp = arc(V3(-50,30,-30), V3(Math.cos(a)*10, 14, Math.sin(a)*10), 0, seg(t,13,16)); }
      else { const a = (t-23)*.35; dp = V3(44 + Math.cos(a)*18, 26, Math.sin(a)*18); }
      const dn = dp.clone().add(V3(t < 23 ? -Math.sin((t-13)*.5) : -Math.sin((t-23)*.35), 0, t < 23 ? Math.cos((t-13)*.5) : Math.cos((t-23)*.35)));
      dr.position.copy(dp); dr.lookAt(dn); dr.userData.anim(T); dr.visible = t > 12 && t < 46;
      const wk = (t-15)/4; wave.visible = wk > 0 && wk < 1; wave.position.copy(dp); wave.scale.setScalar(1 + wk*30); wave.material.opacity = (1-Math.max(0,wk))*.35;
      // city rises
      const k = seg(t,23,31); city.forEach(m => m.count = Math.round(m.userData.n*k));
      ship.visible = t > 30 && t < 46; ship.position.set(44 + Math.sin((t-30)*.25)*14, 10 + Math.sin(T)*.3, 9); ship.rotation.y = Math.cos((t-30)*.25) > 0 ? 0 : Math.PI;
      const turn = t >= 39.5;
      builders.forEach((f,i) => { f.visible = t > 22 && !turn; f.userData.anim(T); f.position.x = 40 + i*7 + Math.sin(T*.4+i)*.6; });
      enders.forEach((e,i) => { e.visible = turn && t < 46; e.position.x = 40 + i*7 + Math.sin(T*.5+i)*.8; e.userData.anim(T); showBurst(pops[i], e.position.clone().add(V3(0,1.5,0)), (t-39.3)/.9); });
      shulk.forEach(m => { m.visible = t > 41 && t < 46; m.userData.anim(T); });
      // the escape
      side.material.opacity = .4 + Math.sin(T*3)*.2;
      exiles.forEach((f,i) => { const u = Math.max(0, Math.min(1, (t - 47 - i*1.5)/7)); f.position.set(104 - u*12 + i*.8, -29.5, -2.4 + u*(3 + i)); f.visible = t > 47 + i*1.5 && t < 64; f.userData.r0 = -Math.PI/2 + .3; f.userData.anim(T); });
      shard.visible = t > 60 && t < 64; shard.position.set(97, -28.6 + Math.sin(T*2)*.15, 1); shard.rotation.y = T;
      ward.visible = t > 59 && t < 64; fade(ward, seg(t,59,61)*.85); ward.position.y = -29.5 + Math.sin(T)*.05;
      // the builders
      kp.userData.anim(T);
      eyes.forEach((e,i) => e.visible = t > 72 + i*.6);
      folk.forEach((p,i) => { const u = seg(t,65+i,70+i); p.position.set(140 + u*(6 + i*2), .5, 6 - u*(3 + i*1.5)); p.rotation.y = 2.3; p.userData.walk(T, u > 0 && u < 1); });
      const eu = (t - 64)/5; eye.visible = eu > 0 && eu < 1; eye.position.copy(arc(V3(141,2,6), V3(150,2,-1), 6, Math.max(0,Math.min(1,eu)))); eye.rotation.y = T*3;
      chart.visible = t > 69 && t < 80; chart.position.set(154, 3.4 + Math.sin(T*2)*.1, -5.6); chart.rotation.y = T*.8;
      // labels
      L.forEach(l => l.hide = true);
      if (t < 14) lab(L,0,'Void Well', 0,2.4,0);
      else if (t < 22) { lab(L,0,'Void tears where the well was', 0,2,0); lab(L,1,'Stable space spreading', dp.x, dp.y+3, dp.z); }
      else if (t < 46) { lab(L,0, t < 39.5 ? 'A purpur city, rising' : 'Shulkers keep the city', 44, 20, 0); if (ship.visible) lab(L,1,'An End ship', ship.position.clone().add(V3(0,3.5,0))); if (turn) lab(L,2,'Endermen', 43.5, 4.6, 5); }
      else if (t < 64) { lab(L,0,'The great frame: left untouched', 96,-20.5,-5); lab(L,1,'A side frame to the Dead Lattice', 104,-23.5,-3); if (t > 60) lab(L,2,'Echo Shard', 97,-27,1); }
      else { lab(L,0,'Threshold Keeper', 152,5,-2); lab(L,1,'Vault, dragon on the door', 154,3.2,-6.4); if (t > 72) lab(L,2,'2×2 frame', 146.5,2,1.5); }
    }};
};

// Three architectures, one set of blocks: First geometry, purpur, then the dragon era, morphing.
SC.lore_arch = () => {
  const s = base({R:30, seed:63});
  const vb = new VB(); island(vb,0,-1,0,10,C.es,63); vb.build(s);
  const r = rng(5), N = 180, F = [], P = [], D = [];
  for (let i=0;i<N;i++){
    const a = i%3, u = Math.floor(i/3)/(N/3), ang = u*Math.PI, ry = a*Math.PI/3 + .2;
    const x = Math.cos(ang)*5, y = Math.sin(ang)*7 + .5 + (a===1 ? 1.5 : 0);
    F.push([V3(Math.cos(ry)*x + (r()-.5)*.7, y + (r()-.5)*.5, Math.sin(ry)*x + (r()-.5)*.7), i%4 ? 'void_slate' : 'breathing_slate', i%4 ? 0 : .9, .7]);
    const ly = Math.floor(i/16), id = i%16, sq = [[-2,-2],[-1,-2],[0,-2],[1,-2],[2,-2],[2,-1],[2,0],[2,1],[2,2],[1,2],[0,2],[-1,2],[-2,2],[-2,1],[-2,0],[-2,-1]][id];
    P.push([V3(sq[0], ly + .5, sq[1]), ly >= 11 ? 'end_stone_bricks' : (ly%4===3 ? C.pur2 : C.pur), 0, 1]);
    if (i < 60){ const k = i%4; D.push([V3((k&1) - .5, Math.floor(i/4) + .5, (k>>1) - .5), C.obs, 0, 1]); }
    else if (i < 150){ const j = Math.floor((i-60)/15), q = (i-60)%15, an = q/14*Math.PI; D.push([V3(Math.cos(an)*4.2, Math.sin(an)*6.5 + .5, -5 + j*2), 'bone_block', 0, 1]); }
    else D.push([V3((r()-.5)*9, .5 + (r() < .3 ? 1 : 0), (r()-.5)*9), r() < .5 ? 'domain_coral_block' : 'chorus_flower', .4, 1]);
  }
  // each voxel wears its block's side texture, swapped half way through a morph
  const sideTex = id => { const f = window.BLK.blocks[id].e[0].fc, k = (f.n || f.s || f.u).t; return W.btex(k); };
  const vx = F.map(([p,c,g,o]) => { const m = new TH.Mesh(W.BG, new TH.MeshLambertMaterial({map:sideTex(c), emissiveMap:sideTex(c), transparent:true, opacity:o, alphaTest:.1})); m.position.copy(p); s.add(m); return m; });
  const cry = bx(s,0,16,0,1,1,1,'#ff7ad9',{glow:1}); cry.material = cry.material.clone(); cry.material.transparent = true;
  const ST = [F,P,D], cA = new TH.Color(), cB = new TH.Color();
  const tl = [[0,0,0],[6,0,1],[17,1,2],[27,2,0]]; // [start, from, to]; each morph takes 4 s
  const L = [{t:'',p:V3(0,15,0)}];
  return {scene:s, cam:{fov:46}, labels:L,
    film:{dur:32, steps:[[0,'The First: phased arches that do not quite meet, pieces that skip sideways and back. Teal light, dark stone.'],[6,'The same blocks, rebuilt in stable space: purpur. Heavy, square and finished.'],[11,'Purpur is the First’s last work. It looks crude next to their old geometry because they were building where space held still.'],[17,'The dragon era is organic: obsidian pillars, crystals, ribs of bone-pale stone, coral that glows.'],[23,'Players read architecture before anything else, so the three never blur. Any ruin tells you which era made it.'],[27,'And back to where it began.']],
      cam(t){ return {p:V3(Math.cos(t*.12)*24, 10 + Math.sin(t*.2)*2, Math.sin(t*.12)*24), t:V3(0,5.5,0)}; }},
    update(T){
      const t = this.ft; let a = 0, b = 0, t0 = 0;
      for (const [s0,f,to] of tl) if (t >= s0){ a = f; b = to; t0 = s0; }
      vx.forEach((m,i) => {
        const k = a === b ? 1 : ss((t - t0 - (i%60)/60*1.2)/2.8), A = ST[a][i], B = ST[b][i];
        m.position.copy(A[0]).lerp(B[0], k);
        const phased = (a === 0 ? 1-k : 0) + (b === 0 ? k : 0);
        if (phased > .5 && (T*.6 + i*.37) % 3 < .08) m.position.x += .9;
        m.position.y += Math.sin(T*.8 + i)*.12*phased;
        m.rotation.set(Math.sin(T*.3+i)*.3*phased, 0, 0);
        const tx = sideTex(k < .5 ? A[1] : B[1]); if (m.material.map !== tx){ m.material.map = m.material.emissiveMap = tx; m.material.needsUpdate = true; }
        m.material.emissive.setScalar(A[2] + (B[2]-A[2])*k);
        m.material.opacity = A[3] + (B[3]-A[3])*k;
      });
      const dk = b === 2 ? seg(t, t0+2, t0+4) : a === 2 ? 1 - seg(t, t0, t0+1.5) : 0;
      cry.visible = dk > .02; cry.material.opacity = dk; cry.rotation.set(T, T*1.3, 0);
      L[0].t = (a === b ? ['The First: phased and impossible','Purpur: heavy and stable','Dragon era: organic'][a] : ['First','Purpur','Dragon era'][a] + ' → ' + ['First','Purpur','Dragon era'][b]);
      L[0].p.y = b === 2 || a === 2 ? 18 : 14;
    }};
};




const voidSea = (g, y=-14) => { const m = bx(g,0,y,0,160,.4,160,'#1a0f2e',{glow:1}); return m; };   // the void below: kept as a colour




// Pinstone: a still rock that stops teleports within 6 blocks.
SC.maybe_pinstone = () => {
  const s = new TH.Scene(); lights(s,.8,.8); s.background = new TH.Color('#120b1c');
  const vb = new VB();
  for (let x=-12;x<=12;x++) for (let z=-9;z<=9;z++){ vb.add(x,0,z, hn(x,z,4) > .6 ? C.es2 : C.es); if (hn(x,z,7) > .82) vb.add(x,7 + Math.floor(hn(z,x,2)*2),z,C.es2); }
  vb.build(s);
  const PS = 'pinstone';
  const motes = (g, c, n, still) => { const r = rng(n), m = Array.from({length:n}, () => { const b = bx(g,0,0,0,.1,.1,.1,'#e8d8ff',{glow:1}); b.userData.p = V3(c.x + (r()-.5)*16, 1 + r()*5, c.z + (r()-.5)*12); return b; });
    return T => m.forEach((b,i) => { const p = b.userData.p, inF = p.distanceTo(c) < 6; b.position.copy(p); if (!(still && inF)){ b.position.y += ((T*.4 + i*.13) % 1)*1.5; b.position.x += Math.sin(T+i)*.3; } }); };
  const pin = (g, x, z) => { const p = W.blk(g,PS,x,1,z); const f = field(g,'#9b8cff',6); f.position.set(x,1,z); return f; };
  const ender = (g) => { const e = W.endermanModel('#161018','#c58cff'); e.scale.setScalar(.5); g.add(e); return e; };
  const defs = {
    ender:{name:'Endermen', build(g){ this.f = pin(g,0,0); this.a = ender(g); this.b = ender(g); this.ba = burst(g,'#c58cff'); this.bb = burst(g,'#c58cff'); this.m = motes(g, V3(0,1,0), 50, true); this.pl = person(); this.pl.scale.setScalar(.75); this.pl.position.set(2,.5,7); g.add(this.pl); },
      film:{dur:14, steps:[[0,'Nothing teleports within 6 blocks of a placed Pinstone block, in or out.'],[3,'An Enderman inside the field cannot blink away: it flickers, and stays.'],[7,'One outside teleports as it always has.'],[10,'The tell is in the air: grit and spores near Pinstone hang where they are instead of drifting.']],
        cam:t => ({p:V3(4,9,18), t:V3(2,2,0)})},
      upd(t,T,L){ const d = defs.ender; d.m(T); d.a.position.set(-2,.5,2); d.a.userData.anim(T); d.b.userData.anim(T);
        const fl = (t % 2.5) < .3 && t > 3; d.a.visible = !fl || (T*20 % 2) < 1; showBurst(d.ba, V3(-2,2,2), t > 3 ? ((t-3) % 2.5)/.4 : -1);
        const jb = Math.floor(Math.max(0,t-7)/1.6) % 3, bp = [V3(10,.5,3), V3(8,.5,-5), V3(11,.5,-1)][jb]; d.b.position.copy(bp); showBurst(d.bb, bp.clone().add(V3(0,1.5,0)), t > 7 ? ((t-7)%1.6)/.4 : -1);
        lab(L,0,'Pinstone',0,2.4,0); lab(L,1,'Inside: stuck',-2,3.6,2); lab(L,2,'Outside: teleports', bp.clone().add(V3(0,3.4,0)));
      }},
    pearl:{name:'Pearls and chorus', build(g){ this.f = pin(g,-2,0); this.pl = person(); this.pl.scale.setScalar(.75); g.add(this.pl); this.pe = itemModel('pearl',.05); g.add(this.pe); this.b = burst(g,'#3fd0b0'); this.ch = itemModel('chorus',.05); g.add(this.ch); },
      film:{dur:14, steps:[[0,'Throw an Ender Pearl out of the field: the pearl lands, and you stay where you are.'],[6,'Chorus Fruit inside the field is plain food.'],[10,'So nobody pearls through a Pinstone wall, and a safe floor at an island’s edge stays safe.']],
        cam:t => ({p:V3(4,8,16), t:V3(2,2,0)})},
      upd(t,T,L){ const d = defs.pearl, pp = V3(0,.5,2); d.pl.position.copy(pp); d.pl.rotation.y = Math.PI/2; d.pl.userData.walk(T,false);
        const u = (t - 1)/1.6; d.pe.visible = u > 0 && u < 1; d.pe.position.copy(arc(pp.clone().add(V3(0,1.6,0)), V3(11,1,2), 4, Math.max(0,Math.min(1,u)))); showBurst(d.b, V3(11,1.2,2), (t-2.6)/.6);
        d.ch.visible = t > 6 && t < 9; d.ch.position.copy(pp).add(V3(.4,1.5,.2)); d.ch.rotation.y = T;
        lab(L,0, t < 6 ? 'You stay' : 'Just food', pp.clone().add(V3(0,2.4,0))); if (t > 2.6 && t < 6) lab(L,1,'The pearl lands', 11,2.2,2); else L[1].hide = true;
      }},
    gates:{name:'Portals still work', build(g){ this.f = pin(g,0,0); this.ga = pane(g,-3,2,-2,1.3,1.3,'#b77dff',C.pur); this.gb = pane(g,9,2,-2,1.3,1.3,'#b77dff',C.pur); this.pl = person(); this.pl.scale.setScalar(.75); g.add(this.pl); this.pe = itemModel('pearl',.05); g.add(this.pe); this.b1 = burst(g,'#c58cff'); this.b2 = burst(g,'#c58cff'); },
      film:{dur:12, steps:[[0,'Rift Gates, End frames, void tears and the Cold Doorways are unaffected. Portals are doors, not teleports.'],[4,'A pearl thrown into a Rift Gate inside the field crosses as usual.'],[8,'The potions that shift dimensions are doors too, and a Tether’s recall always works.']],
        cam:t => ({p:V3(3,7,14), t:V3(3,2,-1)})},
      upd(t,T,L){ const d = defs.gates, crossed = t > 5; d.pl.position.copy(crossed ? V3(9,.5,0) : V3(-3,.5,1.6)); d.pl.rotation.y = Math.PI;
        const u = (t-3)/1.4; d.pe.visible = u > 0 && u < 1; d.pe.position.copy(V3(-3,1.7,1.4).lerp(V3(-3,2,-2), Math.max(0,u))); showBurst(d.b1, V3(-3,2,-1.6), (t-4.4)/.6); showBurst(d.b2, V3(9,2,-1.6), (t-5)/.6);
        lab(L,0,'Rift Gate inside the field',-3,3.8,-2); lab(L,1,'Its partner',9,3.8,-2);
      }},
    red:{name:'A redstone switch', build(g){ this.f = pin(g,0,0); this.lv = new TH.Group(); bx(this.lv,0,0,0,.6,.2,.4,'cobblestone'); this.arm = bx(this.lv,0,.3,0,.1,.6,.1,'oak_planks',{flat:1}); this.lv.position.set(1,1.6,0); g.add(this.lv);
        this.dust = bx(g,1,1.52,0,.3,.04,.3,'#ff2a2a',{glow:1}); this.e = ender(g); this.b = burst(g,'#c58cff'); },
      film:{dur:12, steps:[[0,'A redstone signal switches a block’s field off.'],[4,'Flip the lever and the field is gone. The Enderman that was stuck is gone a moment later.'],[8,'Several blocks overlap to cover a larger space, each on its own switch.']],
        cam:t => ({p:V3(6,8,14), t:V3(0,2,0)})},
      upd(t,T,L){ const d = defs.red, on = t > 4; d.arm.rotation.z = on ? -.7 : .7; d.dust.visible = on; d.f.material.opacity = on ? Math.max(0,.22 - (t-4)*.3) : .22; d.f.visible = d.f.material.opacity > .01;
        d.e.visible = t < 5.2; d.e.position.set(-3,.5,2); d.e.userData.anim(T); showBurst(d.b, V3(-3,2,2), (t-5)/.5);
        lab(L,0, on ? 'Powered: field off' : 'Field on', 0,3.2,0);
      }},
    first:{name:'The First keep away', build(g){ this.f = pin(g,-4,0); this.fi = W.firstModel(); this.fi.scale.setScalar(.5); g.add(this.fi);
        const w = new VB(); for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++){ const q = Math.hypot(x,z); if (q<2.5) w.add(x+8,1,z+3, q>1.7?'#2a2238':'#0f2b2a', q>1.7?undefined:{glow:1}); } w.build(g); this.st = bx(g,0,0,0,.4,.4,.4,PS); this.sp = burst(g,'#5ff2d6'); },
      film:{dur:16, steps:[[0,'Stability is what unmade the First. A First will not walk into a Pinstone field.'],[5,'One caught inside stops flickering and leaves by the shortest way.'],[9,'Pinstone thrown into a Void Well is an offering the First recoil from.'],[13,'Nothing punishes you beyond the First staying away, so a well walled out by accident is fixed by moving a block.']],
        cam:t => ({p:kf([[0,0,9,16],[16,6,8,16]],t), t:V3(1,2,1)})},
      upd(t,T,L){ const d = defs.first; d.fi.userData.anim(T);
        const fp = t < 5 ? V3(5 - t*.6, .5, -2) : V3(2 + (t-5)*.4, .5, -2 - (t-5)*.2); d.fi.position.copy(fp); d.fi.userData.r0 = t < 5 ? -Math.PI/2 : 1.2;
        const u = (t-9)/1.2; d.st.visible = u > 0 && u < 1; d.st.position.copy(arc(V3(4,2,6), V3(8,1.2,3), 2, Math.max(0,u))); showBurst(d.sp, V3(8,1.5,3), (t-10.2)/.7);
        lab(L,0, t < 5 ? 'Walking…' : 'Turns aside', fp.clone().add(V3(0,3.2,0))); lab(L,1,'Pinstone field',-4,7.4,0);
      }},
    veins:{name:'Where it is found', build(g){ g.position.y = 0; const w = new VB(), r = rng(8);
        const isls = [[-16,0,7,1],[0,0,5,.5],[12,0,4,.2],[22,0,3,0]];
        for (const [x,y,R,k] of isls) for (let i=-R;i<=R;i++) for (let j=-R;j<=0;j++){ if (i*i + j*j*2.2 > R*R) continue; const deep = j < -1, ps = deep && r() < k*.45; w.add(x+i, 10 + j, 0, ps ? PS : (j===0 ? C.es : C.es2)); }
        w.build(g); this.ar = bx(g,0,16,0,.1,.1,.1,'#fff'); },
      film:{dur:12, steps:[[0,'Veins of three to nine blocks run through the End caves under the islands.'],[3,'Thickest under a cluster’s central island and its near satellites, thinner toward the domain’s edge.'],[6,'Each chunk’s cave band gets 4 tries: half of them set a vein at a domain’s centre, 8% at its edge, 1% in the Wastes, none in the deep Wastes. Getting a lot of it means mining under a dragon’s own island.'],[9,'An iron pickaxe or better, about as slow as deepslate. It drops itself, and Fortune does nothing.']],
        cam:t => ({p:kf([[0,-6,12,34],[12,4,10,32]],t), t:V3(2,6,0)})},
      upd(t,T,L){ lab(L,0,'Central island: thickest',-16,12,0); lab(L,1,'Near satellite',0,12,0); lab(L,2,'Wastes: rare',12,12,0); lab(L,3,'Deep Wastes: none',22,12,0); }}
  };
  return pickScene(s, defs, 'ender', 4);
};






// A goat horn in End air echoes back twice through the void.
SC.sound_horn = () => {
  const s = base({R:40, seed:95, y0:-10, h:30});
  const vb = new VB(); island(vb,0,0,0,8,C.es,95); vb.build(s); voidSea(s,-18);
  const ow = new TH.Group(); ow.position.set(40,0,0); s.add(ow); const ov = new VB(); for (let x=-8;x<=8;x++) for (let z=-8;z<=8;z++){ ov.add(x,0,z,C.grass); ov.add(x,-1,z,C.dirt); } ov.build(ow);
  const pl = person(); pl.scale.setScalar(.8); s.add(pl);
  const horn = new TH.Group(); bx(horn,0,0,0,.18,.18,.6,'#d9cfa8'); bx(horn,0,.08,.35,.26,.3,.2,'#d9cfa8'); s.add(horn);
  const call = [0,1,2,3].map(() => ring(s,'#ffffff')), e1 = [0,1,2].map(() => ring(s,'#ffd27a')), am = [0,1].map(() => ring(s,'#c58cff')), e2 = [0,1].map(() => ring(s,'#ff9a5a'));
  const hud = {hud:true, t:''}, L = [{t:'',p:V3(),hide:true},{t:'',p:V3(),hide:true},{t:'',p:V3(),hide:true},{t:'',p:V3(),hide:true}];
  const K = 4, d1 = .7*K, base0 = 1; // slowed four times: 14 ticks is 0.7 s, shown as 2.8 s
  return {scene:s, cam:{fov:50}, labels:[hud, ...L],
    film:{dur:24, steps:[[0,'A goat horn blown in the End comes back twice through the void. Slowed four times here.'],[1,'The call, as in the Overworld.'],[base0+d1,'14 ticks later, the first echo: the same horn at pitch 0.8 and half the volume, with a faint amethyst ring under it.'],[base0+d1*2,'14 ticks after that, the second: pitch 0.65, a quarter of the volume.'],[9.5,'The echoes sound where the horn was blown, not where you are when they come back.'],[13,'In the Overworld the same horn has no echo.'],],
      cam:t => t < 13 ? {p:kf([[0,6,5,10],[12,12,10,18]],t), t:V3(0,2,0)} : {p:V3(46,5,10), t:V3(40,2,0)}},
    update(T){ const t = this.ft, ow_ = t >= 13, o = ow_ ? V3(40,.5,0) : V3(0,.5,0), tt = ow_ ? t - 14 : t - base0;
      pl.position.copy(o); pl.rotation.y = .6; horn.position.copy(o).add(V3(.35,1.3,.35)); horn.rotation.set(-.6, .6, 0); horn.visible = (tt > -.4 && tt < .9);
      const src = o.clone().add(V3(0,1.4,0));
      call.forEach((m,i) => showRing(m, src, (tt - i*.25)/2.2, 12, .9));
      e1.forEach((m,i) => showRing(m, src, ow_ ? -1 : (tt - d1 - i*.35)/2.6, 10, .45));
      am.forEach((m,i) => showRing(m, src, ow_ ? -1 : (tt - d1 - .1 - i*.5)/2.6, 8, .4));
      e2.forEach((m,i) => showRing(m, src, ow_ ? -1 : (tt - 2*d1 - i*.45)/3, 9, .25));
      const tick = Math.max(0, Math.round(tt/K*20));
      hud.t = ow_ ? 'Overworld: no echo' : `End, slowed 4× · tick ${Math.min(tick, 40)}`;
      if (!ow_){ if (tt > 0 && tt < 2.2) lab(L,0,'Call · volume 1 · pitch 1', o.clone().add(V3(0,4,0))); else L[0].hide = true;
        if (tt > d1 && tt < d1 + 2.6) lab(L,1,'Echo 1 · tick 14 · volume ½ · pitch 0.8', o.clone().add(V3(4,3,2))); else L[1].hide = true;
        if (tt > d1 + .1 && tt < d1 + 2.6) lab(L,2,'+ amethyst resonance', o.clone().add(V3(-4,2,2))); else L[2].hide = true;
        if (tt > 2*d1 && tt < 2*d1 + 3) lab(L,3,'Echo 2 · tick 28 · volume ¼ · pitch 0.65', o.clone().add(V3(3,5,-2))); else L[3].hide = true; }
      else { L.forEach(l => l.hide = true); if (tt > 0 && tt < 2.2) lab(L,0,'Call · then nothing', o.clone().add(V3(0,4,0))); }
    }};
};



// Compatibility vignettes: Aileron, Curios, Create, Farmer's Delight, Jade.
SC.compat_mods = () => {
  const s = base({R:30, seed:83, y0:-2, h:24});
  const vb = new VB(); island(vb,0,0,0,12,C.es,83); vb.build(s);
  const ITEM = (g, n, sc=.06) => { const m = itemModel(n, sc); g.add(m); return m; };
  const defs = {
    aileron:{name:'Aileron', build(g){ const cf = new TH.Group(); W.blk(cf,'campfire',0,0,0); this.fire = bx(cf,0,.1,0,.3,.2,.3,'#ffd27a',{glow:1, op:.5, add:1}); cf.position.set(-6,.5,0); g.add(cf);
        this.smoke = Array.from({length:14}, () => { const m = bx(g,0,0,0,.8,.8,.8,'#bdb8c8',{op:.35}); m.material = m.material.clone(); return m; }); this.gl = W.glider(); g.add(this.gl); this.cl = new TH.Group(); g.add(this.cl); cloudBoxes(this.cl, 18, 10, 0, '#d78fcf', .3, 2); this.cl.position.set(8,10,0); },
      film:{dur:16, steps:[[0,'With Aileron installed, the Dragonwing Elytra counts as an elytra.'],[3,'So it gets Aileron’s flight physics, and the campfire launches: ride a smoke column up.'],[8,'Its Cloudskipper and Smokestack enchantments go on it too.'],[12,'A living domain’s breath still wears it four times faster, as without Aileron.']],
        cam:t => ({p:kf([[0,6,5,14],[8,4,12,18],[16,12,14,16]],t), t:kf([[0,-4,3,0],[8,0,8,0],[16,8,10,0]],t)})},
      upd(t,T,L){ const d = defs.aileron; d.fire.scale.y = 1 + Math.sin(T*12)*.3;
        d.smoke.forEach((m,i) => { const u = (T*.4 + i/14) % 1; m.position.set(-6 + Math.sin(T+i)*.2, 1 + u*12, 0); m.material.opacity = .35*(1-u); });
        const p = t < 3 ? V3(-6,1.5,1.5) : t < 7 ? V3(-6, 1.5 + (t-3)*2.8, 0) : V3(-6 + (t-7)*2.2, 12.7 - (t-7)*.25 + (t > 10 && t < 11 ? Math.sin((t-10)*Math.PI)*1.2 : 0), 0);
        d.gl.position.copy(p); d.gl.rotation.set(t < 7 ? -1.2 : 0, t < 7 ? 0 : Math.PI/2, 0);
        lab(L,0, t < 7 ? 'Campfire launch' : t < 10 ? 'Gliding' : 'Cloudskipper', p.clone().add(V3(0,1.6,0))); lab(L,1,'Smoke column',-6,1.6,0);
      }},
    curios:{name:'Curios and Accessories', build(g){ this.pl = person(); g.add(this.pl); this.wings = [-1,1].map(sx => bx(g,0,0,0,.9,1.6,.08,'#3e2e4c'));
        this.slots = [0,1,2].map(i => { const f = new TH.Group(); bx(f,0,0,0,1.2,1.2,.1,'#8b8b8b'); bx(f,0,0,.06,1,1,.02,'#5a5a5a'); f.position.set(-3 + i*1.6, 5.5, 0); g.add(f); return f; });
        this.items = [ITEM(g,'draconic-compass',.05), ITEM(g,'spyglass',.05), ITEM(g,'wing',.05)]; this.post = W.postModel(); this.post.position.set(5,.5,-3); g.add(this.post); this.hb = hbar(g,'#c58cff',2); },
      film:{dur:16, steps:[[0,'With Curios or Accessories, the Draconic Compass and the Amethyst Spyglass go in charm slots.'],[5,'With Elytra Slot as well, the Dragonwing Elytra flies from the back slot.'],[10,'It still burns in a domain: the slot changes where it is worn, not what the breath does to it.']],
        cam:t => ({p:V3(6,6,12), t:V3(0,3,0)})},
      upd(t,T,L){ const d = defs.curios; d.pl.position.set(0,.5,0); d.pl.rotation.y = Math.sin(T*.5)*.6;
        d.items.forEach((m,i) => { const t0 = 1.2 + i*2.2 + (i === 2 ? 1.5 : 0), u = seg(t,t0,t0+1.2), slot = d.slots[i].position; m.position.copy(V3(0,1.4,1).lerp(slot.clone().add(V3(0,0,.2)), u)); m.rotation.y = u < 1 ? T*2 : 0; });
        d.wings.forEach((w,i) => { w.visible = t > 6.5; w.position.set((i ? .35 : -.35), 1.3, -.25); w.rotation.z = (i ? -.25 : .25) + Math.sin(T*3)*.05; });
        d.post.userData.anim(T); d.hb.position.set(0,3.4,0); d.hb.visible = t > 10; d.hb.userData.set(1 - Math.max(0,(t-10))*.12);
        lab(L,0,'Charm',-3,6.6,0); lab(L,1,'Charm',-1.4,6.6,0); lab(L,2,'Back',.2,6.6,0); if (t > 10) lab(L,3,'Durability, ×4 in a domain',0,4.2,0); else L[3].hide = true;
      }},
    create:{name:'Create', build(g){
        this.mill = new TH.Group(); bx(this.mill,0,0,0,1.6,.8,1.6,'#9a948a'); this.mtop = bx(this.mill,0,.7,0,1.2,.6,1.2,'#b8b0a2'); this.mill.position.set(-5,1,0); g.add(this.mill);
        this.wh = [-1,1].map(sx => { const w = new TH.Mesh(new TH.CylinderGeometry(1.4,1.4,.8,10), W.M('#7a7470')); w.rotation.x = Math.PI/2; w.position.set(sx*1.45,2,0); g.add(w); return w; });
        this.saw = new TH.Group(); bx(this.saw,0,0,0,1.4,.8,1,'#8a6a3a'); this.blade = new TH.Mesh(new TH.CylinderGeometry(.6,.6,.06,12), W.M('#d0d0d8')); this.blade.rotation.z = Math.PI/2; this.blade.position.y = .5; this.saw.add(this.blade); this.saw.position.set(5,1,0); g.add(this.saw);
        this.ins = [ITEM(g,'coral-fan'), ITEM(g,'coral-fan'), ITEM(g,'chorus-pith')]; this.outs = [ITEM(g,'coral-dust'), ITEM(g,'coral-dust'), ITEM(g,'chorus-planks')]; },
      film:{dur:14, steps:[[0,'Create gets recipes for the End’s new materials.'],[3,'Millstone: Domain Coral grinds to Coral Dust, one and a half on average; bleached coral grinds to Bone Meal; a Chorus Bale to nine Chorus Litter.'],[7,'Crushing wheels: a Domain Coral Block gives three Coral Dust, plus one at even odds.'],[10.5,'The saw strips and cuts the chorus wood. Deployers count as players for drops.']],
        cam:t => ({p:V3(0,7,13), t:V3(0,1.8,0)})},
      upd(t,T,L){ const d = defs.create; d.mtop.rotation.y = T*2; d.wh[0].rotation.y = T*2; d.wh[1].rotation.y = -T*2; d.blade.rotation.x = T*8;
        [V3(-5,1,0), V3(0,2,0), V3(5,1,0)].forEach((m,i) => { const u = ((T*.35) + i*.3) % 1; d.ins[i].position.copy(m).add(V3(0, 3.2 - Math.min(u,.5)*4, 0)); d.ins[i].visible = u < .5; d.ins[i].rotation.y = T;
          d.outs[i].visible = u >= .5; d.outs[i].position.copy(m).add(V3(0,-.4, 1.5 + (u-.5)*2)); d.outs[i].rotation.y = T; });
        lab(L,0,'Millstone: 1 + 50%',-5,3.8,0); lab(L,1,'Crushing: 3 + 50%',0,4.6,0); lab(L,2,'Saw: chorus wood',5,3.8,0);
      }},
    fd:{name:'Farmer’s Delight', build(g){ this.bd = new TH.Group(); bx(this.bd,0,0,0,2.4,.2,1.6,'#a8804a'); bx(this.bd,0,-.5,0,2.2,.8,1.4,'#8a6a3a'); this.bd.position.set(0,1.1,0); g.add(this.bd);
        this.knife = new TH.Group(); bx(this.knife,0,0,0,.08,.08,1.2,'#d0d0d8'); bx(this.knife,0,0,-.8,.1,.1,.5,'#5a4030'); g.add(this.knife);
        this.src = [ITEM(g,'chorus-bale',.07), ITEM(g,'chorus-pith',.07), ITEM(g,'coral-fan',.07)]; this.out = Array.from({length:9}, () => ITEM(g,'chorus-litter',.04)); },
      film:{dur:15, steps:[[0,'Farmer’s Delight gets cutting board recipes.'],[1,'A knife cuts a Chorus Bale into nine Chorus Litter.'],[6,'An axe strips Chorus Pith and leaves Tree Bark.'],[11,'A pickaxe breaks a Domain Coral Block into four Domain Coral. Stabilised Chorus Fruit counts as fruit.']],
        cam:t => ({p:V3(3,5,6), t:V3(0,1.4,0)})},
      upd(t,T,L){ const d = defs.fd, k = Math.min(2, Math.floor(t/5)), u = (t % 5)/5, cut = u > .35;
        d.src.forEach((m,i) => { m.visible = i === k && !cut; m.position.set(0,1.7,0); m.rotation.y = 0; });
        const n = [9,2,4][k]; d.out.forEach((m,i) => { m.visible = cut && i < n; const a = i/n*Math.PI*2; m.position.set(Math.cos(a)*.7*seg(u,.35,.6), 1.5 + seg(u,.35,.5)*.2, Math.sin(a)*.4*seg(u,.35,.6)); });
        d.knife.position.set(.2, 2 + Math.max(0, Math.sin(Math.min(u,.35)/.35*Math.PI*3))*.5, .2); d.knife.rotation.y = .6;
        lab(L,0, ['Knife: 9 Chorus Litter','Axe: stripped + Tree Bark','Pickaxe: 4 Domain Coral'][k], 0,3.2,0);
      }},
    jade:{name:'Jade', build(g){ this.pl = person(); this.pl.position.set(0,.5,6); g.add(this.pl); this.gz = beamMesh(g,'#ffffff',.03);
        this.br = W.brewerModel(); this.br.position.set(-6,.5,-1); g.add(this.br); this.gr = W.grazerModel(); this.gr.position.set(-2,4,-5); g.add(this.gr);
        this.rg = pane(g,3,2,-5,1.3,1.3,'#b77dff',C.pur); this.bl = W.bloomObj(g,6,.5,-1); this.bl.userData.set(1); this.fi = W.firstModel(); this.fi.scale.setScalar(.5); this.fi.position.set(8,.5,3); this.fi.userData.r0 = -2; g.add(this.fi); },
      film:{dur:20, steps:[[0,'Jade names what you look at, and the mod adds a line for every new block and creature.'],[4,'The lines say what matters about that thing right now: a brew’s progress, a Grazer’s orbs, a gate’s cracks.'],[12,'Its config page lists each one by name, so any line can be turned off.']],
        cam:t => ({p:V3(0,7,15), t:V3(1,2,-1)})},
      upd(t,T,L){ const d = defs.jade, k = Math.floor(t/3.3) % 6; d.br.userData.anim(T); d.gr.userData.anim(T); d.fi.userData.anim(T);
        const tg = [V3(-6,2,-1), V3(-2,4,-5), V3(3,2,-5), V3(6,1,-1), V3(8,3,3), V3(-6,2,-1)][k];
        const lines = [['End Brewer','Brewing: 62%'],['Breath Grazer','Orbs: 2 / 3'],['Rift Gate','Cracks: 2/6'],['Breathbloom','Open: fed by its domain'],['The First','Wellkeeper: judges the well’s offerings'],['End Brewer','Feral: a lead or a Chorus Fruit calms it']][k];
        const h = d.pl.position.clone().add(V3(0,1.5,0)); beamBetween(d.gz, h, tg); d.pl.rotation.y = Math.atan2(tg.x-h.x, tg.z-h.z);
        lab(L,0, lines[0] + '  ·  ' + lines[1], tg.clone().add(V3(0,2.2,0))); lab(L,1,'End Overhaul', tg.clone().add(V3(0,1.5,0)));
      }}
  };
  return pickScene(s, defs, 'aileron', 4);
};







// ======================================================================
// ADDED FOR PR 320 (Dec 20): First-sight, the First listening at a well, and PRs 145 to 320
// ======================================================================

// First-sight: a First enchants a spyglass for a Trinket; through it, the violet grade and a line from every gate.
SC.maybe_firstsight = () => {
  const s = base({R:40, seed:93, y0:-6, h:30});
  const mk = (cols, seed) => { const g = new TH.Group(); const v = new VB(); island(v,0,0,0,12,cols[0],seed); island(v,-24,2,-10,6,cols[0],seed+1); island(v,22,-1,-14,5,cols[0],seed+2); v.build(g);
    for (const [x,z,h] of [[-6,-5,8],[7,4,7]]) W.bigChorus(g,x,1,z,h); s.add(g); return g; };
  const plain = mk([C.es], 93), graded = mk(['#4a4a22'], 93);
  graded.traverse(o => { if (o.isMesh && o.material){ o.material = o.material.clone(); const c = o.material.color; if (c){ const h = {}; c.getHSL(h); if (h.s > .2 && (h.h > .7 || h.h < .1)) c.setHSL(.47, .55, .45); } } });
  graded.visible = false;
  const gates = [[-4,2,6],[4,2,-3],[-24,4.2,-10],[22,1.2,-14],[9,2,8]].map(([x,y,z]) => { const p = pane(s,x,y,z,1.3,1.3,'#b77dff',C.pur); p.lookAt(0,y,30); return p; });
  // pairs: 0-1 near (right to it), 2-3 far (64 blocks of it), 4 in another dimension (straight up)
  const lines = [[0,1],[1,0],[2,3],[3,2],[4,-1]].map(([a,b]) => { const m = beamMesh(s,'#d6a8ff',.07); m.material = m.material.clone(); m.material.transparent = true; return {a, b, m, pulses:[0,1,2].map(() => bx(s,0,0,0,.35,.35,.35,'#ffffff',{glow:1}))}; });
  const fi = W.firstModel(); fi.scale.setScalar(.55); fi.position.set(-2,.5,-1); s.add(fi);
  const pl = person(); pl.scale.setScalar(.75); pl.position.set(2,.5,10); s.add(pl);
  const tr = itemModel('first-liquid',.05); s.add(tr); const sg = itemModel('spyglass',.05); s.add(sg); const bk = itemModel('book-firstsight',.05); s.add(bk);
  const b = burst(s,'#c58cff');
  const hud = {hud:true, t:''}, L = [{t:'',p:V3(),hide:true},{t:'',p:V3(),hide:true},{t:'',p:V3(),hide:true},{t:'',p:V3(),hide:true}];
  const sky0 = s.background ? s.background.clone() : new TH.Color('#140b20'), sky1 = new TH.Color('#2a0f4a');
  return {scene:s, cam:{fov:52}, labels:[hud, ...L],
    film:{dur:32, steps:[[0,'Hold a spyglass and hand one of the First a First Trinket. Instead of a gift, they enchant the spyglass with First-sight. It is the only way to get it.'],[6,'Raise it and the End changes colour: the violet grade. The sky goes deep violet, End Stone dark olive, chorus and crystal cold teal.'],[12,'Every gate within 160 blocks sends a line toward its pair: right to it when the pair is near, 64 blocks of it when it is far.'],[18,'A gate whose pair is in another dimension sends its line straight up, 192 blocks.'],[23,'Pulses run out along each line at 12 blocks a second, so you can see which way it points. Up to 48 lines at once, nearest first.'],[27,'It also took over the old star glass’s work: hold it 10 ticks on a light in the Overworld’s night sky and the light is named and locked as your travel target.']],
      cam(t){ if (t < 6) return {p:V3(10,7,16), t:V3(0,1.5,3)}; const k = seg(t,6,8); return {p:V3(10,7,16).lerp(V3(2,3.2,10.5),k), t:V3(0,1.5,3).lerp(V3(-2,3,-6),k).add(V3(0, t > 17 && t < 23 ? seg(t,17,19)*6 : t >= 23 ? 6 - seg(t,23,25)*6 : 0, 0))}; }},
    update(T){ const t = this.ft, gr = t >= 7.5;
      plain.visible = !gr; graded.visible = gr; if (s.background && s.background.isColor) s.background.copy(gr ? sky1 : sky0);
      fi.userData.anim(T); fi.rotation.y = Math.atan2(pl.position.x - fi.position.x, pl.position.z - fi.position.z);
      pl.rotation.y = gr ? Math.PI : Math.PI + .25; pl.userData.walk(T,false);
      const hand = pl.position.clone().add(V3(.4,1.2,-.3));
      tr.visible = t > .5 && t < 3.5; tr.position.copy(hand.clone().lerp(fi.position.clone().add(V3(0,1.6,0)), seg(t,1,3))); tr.rotation.y = T;
      sg.visible = t < 6; sg.position.copy(hand).add(V3(-.8,0,0)); sg.rotation.z = .6;
      bk.visible = t > 3.5 && t < 6; bk.position.copy(hand).add(V3(-.8,.8 + Math.sin(T*3)*.1,0)); bk.rotation.y = T;
      showBurst(b, hand.clone().add(V3(-.8,0,0)), (t-3.6)/.8);
      lines.forEach((l,i) => { const on = gr && t > 12 + (l.b < 0 ? 6 : i*.4); l.m.visible = on; l.pulses.forEach(p => p.visible = on && t > 23);
        if (!on) return; const A = gates[l.a].position.clone(); let B;
        if (l.b < 0) B = A.clone().add(V3(0, 26*seg(t,18,20), 0));
        else { const P = gates[l.b].position.clone(), far = A.distanceTo(P) > 30; B = far ? A.clone().lerp(P, Math.min(1, 16/A.distanceTo(P))) : P; B = A.clone().lerp(B, seg(t,12 + i*.4, 13.5 + i*.4)); }
        beamBetween(l.m, A, B); l.m.material.opacity = .55 + .2*Math.sin(T*4 + i);
        l.pulses.forEach((p,k) => { const u = ((T*.6 + k/3) % 1); p.position.copy(A.clone().lerp(B, u)); p.scale.setScalar(1 - u*.5); }); });
      hud.t = t < 6 ? 'A spyglass in one hand, a Trinket in the other' : gr ? 'Through a First-sight spyglass' : 'Enchanted';
      lab(L,0, t < 6 ? (t < 3.5 ? 'First Trinket' : 'Spyglass of First-sight') : '', t < 3.5 ? tr.position.clone().add(V3(0,.8,0)) : hand.clone().add(V3(-.8,1.4,0))); L[0].hide = t >= 6;
      if (t > 13) lab(L,1,'Near pair: right to it', gates[0].position.clone().lerp(gates[1].position,.5).add(V3(0,1.6,0))); else L[1].hide = true;
      if (t > 15) lab(L,2,'Far pair: 64 blocks of it', gates[2].position.clone().add(V3(4,2.5,0))); else L[2].hide = true;
      if (t > 19) lab(L,3,'Pair in another dimension: straight up', gates[4].position.clone().add(V3(0,12,0))); else L[3].hide = true;
    }};
};


}
