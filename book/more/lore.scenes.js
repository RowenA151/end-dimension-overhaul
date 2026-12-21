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
const xpOrb = g => bx(g,0,0,0,.22,.22,.22,'#9dff5a',{glow:1});
const field = (g, col, r=6) => { const m = new TH.Mesh(new TH.SphereGeometry(r, 24, 14), new TH.MeshBasicMaterial({color:col, wireframe:true, transparent:true, opacity:.22, depthWrite:false})); g.add(m); return m; };
const disc = (g, col, r, op=.25) => { const m = new TH.Mesh(new TH.CircleGeometry(r, 48), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:op, depthWrite:false, side:TH.DoubleSide})); m.rotation.x = -Math.PI/2; g.add(m); return m; };
// a Rift Gate: the mod's rift_gate block, with a glow shell over it in the pane's colour (lit or dark)
const pane = (g, x, y, z, w, h, col, frame, ry=0) => { const p = new TH.Group(); p.position.set(x,y,z); p.rotation.y = ry; W.blk(p,'rift_gate',0,0,0,{s:w}); const f = bx(p,0,0,0,w*1.06,h*1.06,w*1.06,col,{glow:1, op:.3, add:1}); p.userData.pane = f; g.add(p); return p; };
const tear = (g, x, y, z, w, d) => { const vb = new VB(); for (let i=0;i<w;i++) for (let k=0;k<d;k++) vb.add(x+i, y, z+k, (i+k)%3 ? '#1a0f2e' : '#2b1650', {glow:1}); vb.build(g); };
const look = (m, p) => { m.rotation.y = Math.atan2(p.x - m.position.x, p.z - m.position.z); };
const arc = (a, b, h, u) => { const p = a.clone().lerp(b, u); p.y += Math.sin(Math.PI*u)*h; return p; };
const N0 = V3(0,0,0);
// ---------- real blocks (blocks.js): the mod's own blocks where they stand in game ----------
const BGb = new TH.BoxGeometry(1,1,1);
// a box wearing one texture tiled once per block (rx, ry: repeats); for liquids and rooms with no block of their own
const texMat = (key, rx=1, ry=1, o={}) => { const t = W.btex(key, true).clone(); t.needsUpdate = true; t.repeat.set(rx, ry);
  return new TH.MeshLambertMaterial(Object.assign({map:t}, o)); };
// a First well as FirstWellPiece builds it: the Heart in a 3x3 of Void Well inside a 5x5 rim of worn end stone bricks
const wellAt = (vb, x, y, z) => { for (let i=-2;i<=2;i++) for (let k=-2;k<=2;k++){ const e = Math.max(Math.abs(i),Math.abs(k));
  vb.add(x+i, y, z+k, !i && !k ? 'well_heart' : e < 2 ? 'void_well' : hn(i,k,5) > .7 ? 'cracked_end_stone_bricks' : 'end_stone_bricks'); } };
const setBlk = (m, id) => { const b = W.bgeo(id); if (m.geometry !== b.geo){ m.geometry = b.geo; m.material = b.mat; } };
// The mod's own GeckoLib creature, loaded from creatures/<id>.js. Returns a group at once; the model appears when it
// has loaded. g.userData.play(clip, time) poses it on a clip (looping clips wrap); g.userData.ready says it is there.
const mobSample = (k, t) => {
  if (k.length === 1 || t <= k[0][0]) return k[0][1];
  const z = k[k.length-1]; if (t >= z[0]) return z[1];
  let i = 0; while (k[i+1][0] < t) i++;
  const a = k[i], b = k[i+1], u = (t - a[0])/(b[0] - a[0]);
  if (a[2] === 2) return a[1];
  return a[1].map((x,j) => x + (b[1][j] - x)*u);
};
const realMob = (parent, id, size=1) => {
  const g = new TH.Group(), holder = new TH.Group(), root = new TH.Group(); holder.rotation.y = Math.PI; root.scale.setScalar(size/16);
  holder.add(root); g.add(holder); parent.add(g); g.userData.ready = false;
  let M = null;
  W.mobLoad(id, D => { if (!D) return; M = W.mobBuild(D, id, root); M.D = D; g.userData.ready = true; });
  g.userData.play = (clip, tm) => { if (!M) return; const rad = TH.MathUtils.degToRad;
    for (const n in M.bones){ const b = M.bones[n], r = M.rest[n]; b.position.copy(r.p); b.rotation.copy(r.r); b.scale.copy(r.s); }
    const a = M.D.anims.find(x => x.n === clip); if (!a) return; const info = ((window.MOBS || {})[id.split('@')[0]] || {anims:[]}).anims.find(x => x[0] === clip);
    const len = info ? info[1] : 1, t = info && info[2] !== 'loop' ? Math.min(tm, len) : tm % len;
    for (const b of a.bones){ const o = M.bones[b.n]; if (!o) continue;
      if (b.ch.rotation){ const v = mobSample(b.ch.rotation, t); o.rotation.x += rad(v[0]); o.rotation.y += rad(v[1]); o.rotation.z += rad(v[2]); }
      if (b.ch.position){ const v = mobSample(b.ch.position, t); o.position.x += v[0]; o.position.y += v[1]; o.position.z += v[2]; } } };
  return g;
};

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
      [14,'Then the dragons came. Wherever one roosted, space held still.'],
      [18,'For the First it was a slow catastrophe. Their wells decayed into void tears and they began to lose their shape.'],
      [22,'Before they finished, they built. The purpur cities are their last work: heavy and square, because for once they built in stable space.'],
      [31,'The ships carried them between islands, under a sky suddenly full of dragons.'],
      [38,'Then they lost themselves. Endermen are what they became, and shulkers stayed on as the cities’ defenders.'],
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

// What vanilla now means: five short vignettes.
SC.lore_vanilla = () => {
  const s = base({R:24, seed:65, y0:-2, h:18});
  const vb = new VB(); island(vb,0,0,0,11,(x,z,n) => n > .96 ? C.chorus : C.es, 65); vb.build(s);
  const defs = {
    speech:{name:'Reversed speech', build(g){
      this.e = W.endermanModel('#161018','#c58cff'); this.e.scale.setScalar(.55); this.e.position.set(-5,.5,0); this.e.rotation.y = Math.PI/2; g.add(this.e);
      this.f = W.firstModel(); this.f.scale.setScalar(.55); this.f.position.set(5,.5,0); this.f.userData.r0 = -Math.PI/2; g.add(this.f);
      this.bars = Array.from({length:17}, (_,i) => bx(g,-4 + i*.5,2.6,0,.3,1,.3,'#ffffff',{glow:1})); this.bars.forEach(b => b.material = b.material.clone());
    }, film:{dur:16, steps:[[0,'Enderman sounds have always been reversed speech.'],[3,'Here the First speak first. Their voice runs forward, the old language as it was.'],[8,'An Enderman answers with the same words played backwards: the language degraded, as everything about them is.'],[12.5,'In the mod the First’s voice is built from the Enderman’s own sound, so the two really are one language.']],
      cam:t => ({p:kf([[0,0,5,13],[16,2,4,11]],t), t:V3(0,2.4,0)})},
    upd(t,T,L){ const d = defs.speech, fw = (t % 9) < 4.5 || t > 12.5 && (t % 2) < 1;
      d.e.userData.anim(T); d.f.userData.anim(T);
      d.bars.forEach((b,i) => { const ph = fw ? T*7 - i*.6 : T*7 + i*.6, env = Math.sin(Math.PI*i/16); const h = .15 + Math.abs(Math.sin(ph))*1.6*env*(.6 + .4*Math.sin(ph*.37)); b.scale.y = h; b.material.color.set(fw ? '#5ff2d6' : '#c58cff'); });
      lab(L,0, fw ? 'The First: forward  →' : '←  Enderman: backwards', 0,4.6,0); lab(L,1,'Enderman',-5,3.6,0); lab(L,2,'The First',5,4,0);
    }},
    blocks:{name:'Carrying blocks', build(g){
      this.e = W.endermanModel('#161018','#c58cff'); this.e.scale.setScalar(.55); g.add(this.e);
      this.held = bx(g,0,0,0,.8,.8,.8,C.es); this.pile = [0,1,2,3,4].map(i => { const b = bx(g,-2 + (i%3)*1,.5 + Math.floor(i/3)*1 + .5,-4,1,1,1,C.es); b.visible = false; return b; });
      this.ghost = new TH.Group(); for (let y=0;y<6;y++) for (let x=-1;x<=1;x++) bx(this.ghost,x,y+.5,0,1,1,1,C.pur,{op:.18}); this.ghost.position.set(-1,.5,-5.2); g.add(this.ghost);
      this.srcs = [[5,3],[6,-1],[4,5],[7,1],[3,-3]].map(([x,z]) => bx(g,x,1,z,1,1,1,C.es2));
    }, film:{dur:20, steps:[[0,'Endermen pick up blocks and carry them about.'],[4,'In this End it is a building instinct that outlived the builder.'],[10,'Each one sets down what it carries where something used to stand, though it no longer knows what.'],[15,'The outline it is half remembering is a purpur tower.']],
      cam:t => ({p:kf([[0,8,6,12],[20,2,7,12]],t), t:V3(0,1.5,-1)})},
    upd(t,T,L){ const d = defs.blocks, cyc = 4, n = Math.min(5, Math.floor(t/cyc)), u = (t % cyc)/cyc, sr = d.srcs[Math.min(4,n)], dst = d.pile[Math.min(4,n)];
      const from = V3(sr.position.x - 1, .5, sr.position.z), to = V3(dst.position.x, .5, dst.position.z + 1.3);
      const p = u < .5 ? from.clone().lerp(to, ss(u*2)) : to.clone().lerp(from, ss((u-.5)*2));
      if (n >= 5) p.copy(V3(2,.5,0));
      d.e.position.copy(p); look(d.e, u < .5 ? to : from); d.e.userData.anim(T*(n<5?2:1));
      d.srcs.forEach((b,i) => b.visible = i > n || (i === n && u < .05));
      d.pile.forEach((b,i) => b.visible = i < n || (i === n && u >= .5));
      d.held.visible = n < 5 && u >= .05 && u < .5; d.held.position.copy(p).add(V3(0,2.3,0).add(V3(Math.sin(d.e.rotation.y)*.6,0,Math.cos(d.e.rotation.y)*.6)));
      d.ghost.visible = t > 14; d.ghost.children.forEach(c => c.material.opacity = .1 + .12*Math.sin(T*2));
      lab(L,0,'Enderman',p.clone().add(V3(0,3.6,0))); if (t > 14) lab(L,1,'What it half remembers',-1,7.4,-5.2); else L[1].hide = true;
    }},
    shard:{name:'Echo Shards', build(g){
      this.h = own(W.hollowModel()); this.h.scale.setScalar(.6); this.h.position.set(-4,.5,2); g.add(this.h);
      this.sh = itemModel('echo-shard',.06); g.add(this.sh); this.pl = person(); this.pl.scale.setScalar(.7); g.add(this.pl);
      const w = new VB(); wellAt(w,4,1,-3); w.build(g);
      this.fs = [0,1,2].map(i => { const f = W.firstModel(); f.scale.setScalar(.5); f.position.set(4 + Math.cos(i*2.1+.5)*3.6, .5, -3 + Math.sin(i*2.1+.5)*3.6); f.userData.r0 = Math.atan2(4 - f.position.x, -3 - f.position.z); g.add(f); return f; });
    }, film:{dur:22, steps:[[0,'A Hollow is a First that lost its well. Left alone, it comes apart.'],[5,'When it is gone, a player close by is left an Echo Shard: what a fading First leaves behind.'],[10,'Echo Shards are First things. It is why a Recovery Compass, made from them, finds what was lost.'],[14,'Offer one at a Void Well and the First stop what they are doing and stand mourning, for ten seconds.']],
      cam:t => ({p:kf([[0,-6,6,12],[10,0,7,13],[22,6,7,10]],t), t:kf([[0,-3,2,1],[10,0,1.5,0],[22,3,1.5,-2]],t)})},
    upd(t,T,L){ const d = defs.shard, f = 1 - seg(t,2,6);
      d.h.userData.amp = 1 + (1-f)*4; d.h.userData.anim(T); fade(d.h, f*.9); d.h.scale.setScalar(.6*(.4 + .6*f));
      const pp = kf([[0,0,.5,5],[7,-3,.5,3],[9,-3,.5,3],[13,2,.5,1],[22,2,.5,1]],t); d.pl.position.copy(pp); d.pl.rotation.y = t < 8 ? -2.4 : 2.4; d.pl.userData.walk(T, (t>6&&t<7)||(t>9&&t<13));
      const held = t > 8 && t < 14, thrown = (t - 14)/1.2;
      d.sh.visible = t > 6 && thrown < 1; d.sh.rotation.y = T;
      if (!held && t < 8) d.sh.position.set(-4, 1 + Math.sin(T*2)*.15, 2.4); else if (held) d.sh.position.copy(pp).add(V3(.4,1.3,0)); else d.sh.position.copy(arc(pp.clone().add(V3(.4,1.3,0)), V3(4,1.2,-3), 2, Math.min(1,thrown)));
      const mourn = t > 15 && t < 21.5;
      d.fs.forEach((x,i) => { x.userData.anim(T); x.rotation.x = mourn ? .35 : 0; });
      if (t < 6) lab(L,0,'Hollow, fading',-4,4,2); else if (t < 9) lab(L,0,'Echo Shard',-4,2.4,2.4); else L[0].hide = true;
      if (mourn) lab(L,1,'Mourning',4,4.4,-3); else L[1].hide = true; lab(L,2,'Void Well',4,2.4,-3);
    }},
    cats:{name:'Phantoms and cats', build(g){
      this.sh = W.shadowModel(); this.sh.scale.setScalar(1.3); g.add(this.sh); this.cat = W.catModel(); this.cat.scale.setScalar(1.5); this.cat.position.set(0,.5,0); g.add(this.cat);
      this.d = disc(g,'#ffd27a',6,.12); this.d.position.y = .56; this.pl = person(); this.pl.scale.setScalar(.7); this.pl.position.set(2,.5,1); g.add(this.pl);
    }, film:{dur:16, steps:[[0,'Phantoms were always strange: born of sleeplessness, afraid of cats.'],[4,'In this End they are Wyrm-shadows, bleeding through where the boundary is thin. In the End they need no insomnia.'],[9,'Cats sense presences. A tamed cat keeps them out of a base-sized circle around it.']],
      cam:t => ({p:kf([[0,0,10,16],[16,6,9,13]],t), t:V3(0,2,0)})},
    upd(t,T,L){ const d = defs.cats, a = T*.9, k = seg(t,8,10);
      const R = 9 - 0*k, wob = Math.sin(a*2)*2; let r = 3 + wob + (1-k)*0; r = r*(1-k) + (7 + wob*.3)*k;
      const p = V3(Math.cos(a)*r, 4 + Math.sin(a*1.7), Math.sin(a)*r); d.sh.position.copy(p); d.sh.lookAt(Math.cos(a+.2)*r, p.y, Math.sin(a+.2)*r); d.sh.userData.anim(T);
      d.cat.visible = t > 8; d.cat.userData.anim(T); d.d.visible = t > 8.5; d.d.material.opacity = .08 + .05*Math.sin(T*3);
      d.pl.userData.walk(T,false);
      lab(L,0,'Wyrm-shadow',p.clone().add(V3(0,1.2,0))); if (t > 8) lab(L,1,'Tamed cat',0,2,0); else L[1].hide = true;
    }},
    chorus:{name:'Chorus fruit', build(g){
      this.a = person('#3d7fd0'); this.a.scale.setScalar(.7); g.add(this.a); this.b = person('#c0503a'); this.b.scale.setScalar(.7); g.add(this.b);
      this.fa = burst(g,'#c58cff'); this.fb = burst(g,'#c58cff'); this.ga = disc(g,'#e07cf5',4.5,.1); this.ga.position.set(4,.56,0);
      this.tr = Array.from({length:5}, () => { const m = bx(g,0,1,0,.5,1.4,.3,'#c58cff',{op:.25,glow:1}); return m; });
    }, film:{dur:18, steps:[[0,'Chorus fruit teleports you: dimensional permeability, in a dimension where space is loose.'],[5,'Eaten anywhere, it throws you somewhere nearby, at random.'],[9,'Stabilised Chorus Fruit grows in a living domain, where a dragon holds space still. It takes you straight ahead, not anywhere.']],
      cam:t => ({p:V3(0,9,15), t:V3(0,1,0)})},
    upd(t,T,L){ const d = defs.chorus, r = rng(Math.floor(t/1.6) + 3);
      const ja = Math.floor(Math.max(0,t-4)/1.6), pa = ja ? V3(-4 + (r()-.5)*6, .5, (r()-.5)*6) : V3(-4,.5,0);
      d.a.position.copy(pa); d.a.userData.walk(T,false); showBurst(d.fa, pa.clone().add(V3(0,1,0)), ((t-4)%1.6)/.5);
      const jb = Math.floor(Math.max(0,t-9)/1.6), pb = V3(4, .5, -3 + Math.min(4,jb)*1.6); d.b.position.copy(pb); d.b.userData.walk(T,false);
      showBurst(d.fb, pb.clone().add(V3(0,1,0)), t > 9 ? ((t-9)%1.6)/.5 : -1);
      d.tr.forEach((m,i) => { m.visible = t > 9 && i < jb && i < 4; m.position.set(4, 1, -3 + i*1.6); });
      lab(L,0,'Chorus Fruit: anywhere',-4,4.2,0); lab(L,1,'Stabilised: straight ahead',4,4.2,0);
    }}
  };
  return pickScene(s, defs, 'speech', 4);
};

// The dimension ladder and the Sift's empty slot, then the Ancient City's two frames.
SC.lore_sift = () => {
  const s = base({R:40, seed:67, y0:-6, h:30});
  const plate = (w, y, col, x=0, o) => { const g = new TH.Group(); g.position.set(x,y,0); bx(g,0,0,0,w,.5,w,col,o); s.add(g); return g; };
  const ne = plate(2,0,'netherrack'), ow = plate(6,6,C.grass), en = plate(14,14,C.es);
  const sift = new TH.Mesh(new TH.BoxGeometry(6,.5,6), new TH.MeshBasicMaterial({color:'#ff9ad0', wireframe:true, transparent:true, opacity:.8})); sift.position.set(11,6,0); s.add(sift);
  const siftFill = bx(s,11,6,0,6,.5,6,'#ff9ad0',{op:.25,glow:1}); siftFill.material = siftFill.material.clone();
  const dl = plate(2.4,9,'deepslate_tiles',-9);
  const col = beamMesh(s,'#c58cff',.08); beamBetween(col, V3(.3*1,0,0), V3(.3*7,14,0));
  const items = [['debris',ne,V3(0,1.6,0)],['diamond',ow,V3(0,1.6,0)],['eye',en,V3(0,1.8,0)],['echo-shard',dl,V3(0,1.6,0)]].map(([n,p,o]) => { const m = itemModel(n,.07); m.position.copy(p.position).add(o); s.add(m); return m; });
  // the Ancient City frames, off to the right
  const vb = new VB();
  for (let x=-8;x<=8;x++) for (let z=-4;z<=4;z++) vb.add(40+x,-4,z, hn(x,z,1)>.7 ? 'deepslate_tiles' : 'polished_deepslate');
  for (let x=-4;x<=4;x++) for (let y=0;y<7;y++){ if (Math.abs(x) < 4 && y < 6) continue; vb.add(40+x,-3+y,-3,'reinforced_deepslate'); }
  for (let y=0;y<4;y++) for (const x of [-1,1]) vb.add(47+x*1.5,-3+y,-1,'polished_deepslate'); vb.add(47,0,-1,'polished_deepslate');
  vb.build(s);
  const sideP = bx(s,47,-1.5,-1,2,3,.2,'dead_portal',{op:.6}); sideP.material = sideP.material.clone();
  const L = [{t:'Nether · × 1/8',p:V3(0,1.4,0)},{t:'Overworld · × 1',p:V3(0,7.4,0)},{t:'End · × 8',p:V3(0,15.6,0)},{t:'',p:V3(11,8,0),hide:true},{t:'',p:V3(-9,10.6,0),hide:true},{t:'',p:V3(40,4.4,-3),hide:true},{t:'',p:V3(47,1.6,-1),hide:true}];
  return {scene:s, cam:{fov:46}, labels:L,
    film:{dur:34, steps:[[0,'Every dimension sits on one ladder. One rung up, coordinates multiply by eight; one rung down, they divide.'],[6,'Each rung has a tuning material that retargets a Rift Gate there: Ancient Debris, a diamond, an Eye of Ender, and an Echo Shard for the Dead Lattice.'],[13,'One slot is held open at Overworld tier, 1:1, with a pink sky colour and no tuning material yet.'],[18,'It is for the Sift, once Mojang ships it on the mod’s version. Until then it stays empty, and nothing in the mod’s text names it.'],[24,'In the Ancient City the great central frame is never touched. If Mojang opens it, it opens onto whatever Mojang chooses.'],[29,'The mod’s door is the small frame beside it, and that reaches only the Dead Lattice.']],
      cam(t){ if (t < 23) return {p:kf([[0,-14,14,30],[12,14,18,28],[22,20,12,22]],t), t:kf([[0,0,7,0],[12,3,8,0],[22,8,7,0]],t)}; return {p:kf([[23,30,6,18],[34,52,2,12]],t), t:kf([[23,40,0,-2],[34,45,-1,-1]],t)}; }},
    update(T){ const t = this.ft;
      items.forEach((m,i) => { m.visible = t > 6 + i*1.2; m.rotation.y = T; m.position.y += Math.sin(T*2+i)*.005; });
      const k = seg(t,13,16); sift.visible = t > 12.5; sift.material.opacity = .3 + .5*k*(.6 + .4*Math.sin(T*2)); siftFill.visible = t > 13; siftFill.material.opacity = .08 + .12*k + Math.sin(T*1.5)*.04; sift.rotation.y = siftFill.rotation.y = Math.sin(T*.3)*.05;
      L[3].hide = t < 13; L[3].t = t < 18 ? 'An empty slot · × 1 · pink sky' : 'Reserved: the Sift';
      L[4].hide = t < 9; L[4].t = 'Dead Lattice';
      L[5].hide = t < 24; L[5].t = 'Great frame: never touched'; L[6].hide = t < 28; L[6].t = 'Side frame → Dead Lattice';
      sideP.material.opacity = .45 + Math.sin(T*3)*.2;
    }};
};

// The breath tide: the domain's cloud layer rises and falls with the moon.
SC.lore_tide = () => {
  const s = base({R:30, seed:69, y0:0, h:24});
  const vb = new VB(); island(vb,0,0,0,12,(x,z,n,d) => n > .9 ? 'breath_moss' : C.es,69); vb.build(s);
  for (const [x,z] of [[-7,-4],[6,5],[2,-8]]) W.bigChorus(s,x,1,z,7);
  const blooms = [[-3,2],[3,-2],[0,4],[-5,-2],[5,1]].map(([x,z]) => W.bloomObj(s,x,.5,z));
  const cl = new TH.Group(); s.add(cl); cloudBoxes(cl, 50, 15, 0, '#d78fcf', .3, 4);
  const deck = new TH.Group(); s.add(deck); const dk = cloudBoxes(deck, 40, 18, 0, '#2a1a3e', .6, 9); dk.forEach(m => m.material = m.material.clone());
  const moon = bx(s,0,0,0,2.2,2.2,.3,'#f4f0dc',{glow:1}); const sh = bx(s,0,0,0,2.3,2.3,.25,'#0b0716');
  const mean = 12, amp = 4;
  const hud = {hud:true, t:''}, L = [{t:'',p:V3()},{t:'Breathblooms',p:V3(0,2.4,4)}];
  const names = ['New moon','Waxing crescent','First quarter','Waxing gibbous','Full moon','Waning gibbous','Last quarter','Waning crescent'];
  return {scene:s, cam:{fov:50}, labels:[hud, ...L],
    film:{dur:32, steps:[[0,'A living domain has a cloud layer of breath. Like the Sift’s shifting tides, it follows a rule of its own: the moon.'],[6,'At full moon the layer rides 16 blocks above its usual height, and the storm deck above it is at full strength.'],[14,'At new moon it sinks 16 blocks below, and the storm calms to a quarter.'],[22,'Breathblooms feel it too: a high tide adds up to 2 to the power a comparator reads from them.'],[27,'Grazers, Wyrms and the posts’ reach all live around that layer, so the moon changes where they are.']],
      cam:t => ({p:V3(Math.cos(t*.08)*30, 9, Math.sin(t*.08)*30), t:V3(0,9,0)})},
    update(T){ const t = this.ft, ph = (t/4) % 8, phase = Math.floor(ph), full = Math.cos((ph-4)/8*Math.PI*2); // 1 at full, -1 at new
      const y = mean + amp*full; cl.position.y = y; cl.rotation.y = T*.01; cl.children.forEach((c,i) => c.position.x += Math.sin(T*.3+i)*.004);
      const storm = .25 + .75*(full+1)/2; dk.forEach(m => m.material.opacity = .55*storm); deck.position.y = y + 7; deck.rotation.y = -T*.015;
      const ma = ph/8*Math.PI*2; moon.position.set(Math.cos(ma)*26, 22 + Math.sin(ma)*4, -18); moon.lookAt(0,9,0); sh.position.copy(moon.position).add(V3(-Math.cos(ma)*.05, 0, .2)); sh.lookAt(0,9,0);
      const lit = (full+1)/2; sh.scale.set(Math.max(.01,1-lit),1,1); sh.translateX(lit*1.15);
      const bonus = Math.round(2*(full+1)/2);
      blooms.forEach(b => b.userData.set(.6 + .4*(full+1)/2));
      hud.t = `${names[phase]} · cloud ${full >= 0 ? '+' : '−'}${Math.round(Math.abs(16*full))} · storm ${Math.round(storm*100)}% · blooms +${bonus}`;
      L[0].t = 'Breath cloud layer'; L[0].p.set(0,y+2,14);
    }};
};

// ======================================================================
// THE MAYBES (all Proposed: design only)
// ======================================================================
const seat = (v, k=5) => v.localToWorld(v.children[k].position.clone().add(V3(0,.45,0)));
const isl = (g, x, y, z, r, seed, top=C.es) => { const vb = new VB(); island(vb,x,y,z,r,top,seed); vb.build(g); };
const voidSea = (g, y=-14) => { const m = bx(g,0,y,0,160,.4,160,'#1a0f2e',{glow:1}); return m; };   // the void below: kept as a colour
const rider = (g, shirt) => { const p = person(shirt); p.scale.setScalar(.6); g.add(p); return p; };

// The Vaulter: the leap, the dark spine, chaining, taming, herds, and falling in.
SC.maybe_vaulter = () => {
  const s = base({R:40, seed:71, y0:-10, h:30});
  voidSea(s);
  const V = (g) => { const v = W.vaulterModel(); g.add(v); return v; };
  const leapAt = (v, a, b, h, u) => { v.position.copy(arc(a, b, h, u)); };
  const defs = {
    leap:{name:'The leap', build(g){ isl(g,0,0,0,7,3); isl(g,0,0,27,7,4); this.v = V(g); this.r = rider(g); }, cam:{t:V3(0,3,12), d:40},
      film:{dur:13, steps:[[0,'On the flat it inches along at about a horse’s walking pace (its speed is 0.2).'],[2,'Hold jump to charge. It draws up into an arch while the seven end-rod nubs on its spine light from tail to head: 30 ticks to a full charge.'],[5,'Let go and it snaps straight. A full charge is five normal jumps high, about 6 blocks, and carries about 20 across. A tap is one jump.'],[7,'Past the top it glides, falling no faster than 0.16 blocks a tick. No fall damage for it or its rider, from any height.']],
        cam:t => ({p:kf([[0,-16,9,2],[5,-22,10,10],[8,-18,8,24],[13,-14,7,26]],t), t:kf([[0,0,2,0],[5,0,4,10],[8,0,2,22],[13,0,1.5,24]],t)})},
      upd(t,T,L){ const d = defs.leap, v = d.v;
        if (t < 2){ v.position.set(0,.5,-3 + t*1.2); v.userData.pose(.08 + .08*Math.sin(T*6)); }
        else if (t < 5){ v.position.set(0,.5,-.6); v.userData.pose(seg(t,2,5)); }
        else if (t < 6.6){ leapAt(v, V3(0,.5,-.6), V3(0,.5,21), 6, (t-5)/1.6); v.userData.pose(0); }
        else { v.position.set(0,.5, 21 + seg(t,6.6,7.6)*1.6); v.userData.pose(0); }
        v.updateMatrixWorld(); d.r.position.copy(seat(v)); d.r.userData.walk(T,false);
        const f = t < 2 ? 0 : t < 5 ? seg(t,2,5) : 0;
        lab(L,0, t < 5 ? `Charge ${Math.round(f*100)}%` : t < 6.6 ? 'Snap!' : 'Landed: no fall damage', v.position.clone().add(V3(0,4.4,0)));
        if (t > 4.5) lab(L,1,'About 20 across · 6 up', 0, 7.5, 10.5); else L[1].hide = true;
      }},
    dark:{name:'A wild one looks first', build(g){ isl(g,0,0,0,7,5); isl(g,22,0,2,6,6); this.v = V(g); this.x = bx(g,0,0,0,.2,.2,.2,'#ff5a5a',{glow:1}); },
      film:{dur:15, steps:[[0,'Wild Vaulters hop about on their own: a 0.004 chance a tick on open ground, so now and then.'],[2.5,'Before it gathers itself it checks where the leap comes down: sturdy ground no more than 4 blocks below its feet and no higher than the leap. Facing open void, it stays put.'],[7,'Turned toward an island it can reach, its nubs light and it arches.'],[10,'Then it goes. A ridden one leaves that judgement to its rider: the spine lights whenever you hold jump.']],
        cam:t => ({p:kf([[0,-10,8,14],[7,-6,10,-8],[15,8,12,-14]],t), t:kf([[0,0,2,4],[7,4,2,2],[15,14,2,2]],t)})},
      upd(t,T,L){ const d = defs.dark, v = d.v; const yaw = t < 6 ? 0 : (Math.PI/2)*seg(t,6,7.5); v.rotation.y = yaw;
        if (t < 10){ v.position.set(0,.5,4.6); v.userData.pose(t < 7.5 ? .05 + .02*Math.sin(T*8) : .05 + seg(t,7.5,10)*.95); }
        else if (t < 11.4){ leapAt(v, V3(0,.5,4.6), V3(19,.5,3), 6, (t-10)/1.4); v.userData.pose(0); }
        else { v.position.set(19 + seg(t,11.4,12.2)*1.2,.5,3); v.userData.pose(0); }
        d.x.visible = t > 2.5 && t < 7; d.x.position.set(0,4,10); d.x.scale.setScalar(2 + Math.sin(T*6)*.5);
        if (t < 7) lab(L,0,'Nowhere to land: it stays', 0,5,7); else if (t < 10) lab(L,0,'Ground in reach: it gathers',v.position.clone().add(V3(0,4.6,0))); else L[0].hide = true;
      }},
    chain:{name:'Chained leaps', build(g){ isl(g,0,0,0,6,7); isl(g,0,2,22,5,8); isl(g,0,4,42,6,9); this.v = V(g); this.r = rider(g); }, 
      film:{dur:14, steps:[[0,'A good rider chains leaps across a broken island field.'],[4.5,'Land with jump still held and the next charge starts half full.'],[8.5,'So the second and third leaps come quicker than the first.']],
        cam:t => ({p:kf([[0,-24,14,0],[14,-26,18,40]],t), t:kf([[0,0,3,10],[14,0,4,34]],t)})},
      upd(t,T,L){ const d = defs.chain, v = d.v, P = [V3(0,.5,0), V3(0,2.5,19), V3(0,4.5,39)];
        // charge 0→1 over 3 s, fly 1.4 s, land with jump held, charge .5→1 over 1.5 s, fly, land
        const seq = [[0,3,0,1],[4.4,5.9,.5,1],[7.3,8.8,.5,1]]; let f = 0, lbl = '';
        if (t < 3){ v.position.copy(P[0]); f = seg(t,0,3); lbl = `Charge ${Math.round(f*100)}%`; }
        else if (t < 4.4){ leapAt(v,P[0],P[1],7,(t-3)/1.4); lbl = 'Leap 1'; }
        else if (t < 5.9){ v.position.copy(P[1]); f = .5 + .5*seg(t,4.4,5.9); lbl = `Landed, held: ${Math.round(f*100)}%`; }
        else if (t < 7.3){ leapAt(v,P[1],P[2],7,(t-5.9)/1.4); lbl = 'Leap 2'; }
        else { v.position.copy(P[2]).add(V3(0,0,seg(t,7.3,8)*1.5)); lbl = 'Two leaps, one charge’s wait'; }
        v.userData.pose(f); v.updateMatrixWorld(); d.r.position.copy(seat(v));
        lab(L,0,lbl,v.position.clone().add(V3(0,4.6,0)));
      }},
    tame:{name:'Taming', build(g){ isl(g,0,0,0,12,10); this.v = V(g); this.pl = person(); this.pl.scale.setScalar(.7); g.add(this.pl);
        this.gz = beamMesh(g,'#ff8a8a',.05); this.fr = itemModel('driftberries',.05); g.add(this.fr); this.h = [0,1,2].map(() => bx(g,0,0,0,.25,.25,.25,'#ff5a7a',{glow:1})); this.pk = bx(g,0,0,0,.55,.55,.55,'#e07a1a'); },
      film:{dur:24, steps:[[0,'A wild Vaulter is shy. Stand in front of it within 16 blocks and look it in the face, and it rears and backs away: the Enderman’s rule turned inside out.'],[4.5,'Offer it food under a stare and it turns away and refuses everything for five seconds.'],[7,'So come at it from the side or from behind, or wear a carved pumpkin, which is never a stare.'],[13,'Feed it Driftberries. Each one has a one in three chance to tame it.'],[19,'Tamed, it no longer minds being looked at. Crouch-use it with an empty hand and it stays put; Driftberries also breed it.']],
        cam:t => ({p:kf([[0,-6,10,16],[12,6,8,14],[24,4,6,10]],t), t:kf([[0,0,1,0],[24,2,1,-2]],t)})},
      upd(t,T,L){ const d = defs.tame, v = d.v;
        const vp = t < 3 ? V3(-2,.5,-3) : t < 4.6 ? V3(-2,.5,-3).lerp(V3(4,.5,-6), seg(t,3,4.6)) : V3(4,.5,-6);
        v.position.copy(vp); v.rotation.y = t < 3 ? Math.PI/2 : -.4; v.userData.pose(t > 15 ? 0 : t < 3 ? .1 + .08*Math.sin(T*6) : .06); v.scale.set(1, t > 15 ? .8 : 1, 1);
        const pp = kf([[0,-4,.5,8],[3,-4,.5,7],[7,-4,.5,7],[12,2.2,.5,-3],[24,2.2,.5,-3]],t); d.pl.position.copy(pp); d.pl.userData.walk(T,(t>7&&t<12));
        const tgt = v.position.clone().add(V3(0,1,0)), head = pp.clone().add(V3(0,1.25,0));
        const looking = t < 3.2, dir = looking ? tgt : head.clone().add(V3(5,-.6,-1));
        d.pl.rotation.y = Math.atan2(tgt.x - pp.x, tgt.z - pp.z) + (looking ? 0 : 1.2);
        beamBetween(d.gz, head, looking ? tgt : head.clone().add(V3(Math.sin(d.pl.rotation.y)*6, -.5, Math.cos(d.pl.rotation.y)*6))); d.gz.material.color.set(looking ? '#ff8a8a' : '#9a92a8');
        d.pk.visible = t > 7; d.pk.position.copy(pp).add(V3(0,1.3,0));
        d.fr.visible = t > 12.5 && t < 18; d.fr.position.copy(pp).lerp(v.position, .45).add(V3(0,1.6 + Math.sin(T*3)*.1,0)); d.fr.rotation.y = T;
        d.h.forEach((h,i) => { const u = ((t - 16 + i*.5) % 1.5)/1.5; h.visible = t > 16 && t < 22; h.position.copy(v.position).add(V3((i-1)*.6, 2.2 + u*2, 0)); });
        lab(L,0, t < 4.6 ? 'Stared at: it backs away' : t < 7 ? 'Wary: refuses food for 5 s' : t < 13 ? 'Wild' : t < 16 ? 'Driftberries: 1 in 3 each' : 'Tamed', v.position.clone().add(V3(0,4,0)));
        lab(L,1, looking ? 'Straight gaze' : 'Looking elsewhere, pumpkin on', pp.clone().add(V3(0,2.6,0)));
      }},
    herd:{name:'A herd', build(g){ isl(g,0,0,0,6,11); isl(g,0,1,22,5,12); isl(g,-20,2,30,5,13); isl(g,22,0,40,5,14);
        this.vs = [0,1,2].map(i => { const v = V(g); v.scale.setScalar(i ? .9 : 1); return v; }); this.route = new TH.Line(new TH.BufferGeometry().setFromPoints([V3(0,1,0),V3(0,2,20),V3(-19,3,28)]), new TH.LineDashedMaterial({color:'#5ff2d6', dashSize:1, gapSize:.6})); this.route.computeLineDistances(); g.add(this.route);
        this.no = bx(g,10,5,32,.3,.3,.3,'#ff5a5a',{glow:1}); },
      film:{dur:16, steps:[[0,'Wild Vaulters live in herds of two to four on the tops of the outer islands’ Chorus Grove, never in the Enhanced Grove on the Eyrie’s island. Up to six live within 48 blocks of a player.'],[4,'They only take gaps they can land.'],[9,'The wider gap is out of their reach, so none of them try it.'],[12,'A tip rather than a rule: a wild leap is never more than a full charge, so a gap a herd takes, a tamed one can take too.']],
        cam:t => ({p:kf([[0,24,26,-14],[16,26,30,50]],t), t:kf([[0,0,2,12],[16,-4,2,26]],t)})},
      upd(t,T,L){ const d = defs.herd, A = V3(0,.5,0), B = V3(0,1.5,19), Cc = V3(-18,2.5,28);
        d.vs.forEach((v,i) => { const o = V3((i-1)*2.4, 0, (i%2)*1.5), t1 = 2 + i*.8, t2 = 7 + i*.8;
          let p; if (t < t1) p = A.clone().add(o); else if (t < t1+1.3) p = arc(A.clone().add(o), B.clone().add(o), 6, (t-t1)/1.3); else if (t < t2) p = B.clone().add(o); else if (t < t2+1.3) p = arc(B.clone().add(o), Cc.clone().add(o), 6, (t-t2)/1.3); else p = Cc.clone().add(o);
          v.position.copy(p); v.rotation.y = t < t2 ? 0 : -1.1; const ch = (t > t1-1.2 && t < t1) || (t > t2-1.2 && t < t2); v.userData.pose(ch ? .6 : (t > t1 && t < t1+1.3) || (t > t2 && t < t2+1.3) ? 0 : .08 + .06*Math.sin(T*5+i)); });
        d.route.visible = t > 11; d.no.visible = t > 8.5; d.no.scale.setScalar(3 + Math.sin(T*5));
        lab(L,0,'The herd', d.vs[0].position.clone().add(V3(0,4,0))); if (t > 8.5) lab(L,1,'Too wide: never tried',10,7,32); else L[1].hide = true; if (t > 11) lab(L,2,'A gap they take',-8,6,20); else L[2].hide = true;
      }},
    fall:{name:'If it falls', build(g){ isl(g,0,0,0,7,15); this.v = V(g); this.r = rider(g); this.b = burst(g,'#ffe08a'); this.p = burst(g,'#c58cff'); this.sh = W.shulkerModel(); this.sh.position.set(-5,.5,-4); g.add(this.sh); this.bl = bx(g,0,0,0,.3,.3,.3,'#f0e8ff',{glow:1}); },
      film:{dur:15, steps:[[0,'A shulker bullet at the wrong moment: a tamed Vaulter is knocked off the edge.'],[4,'It falls into the void, or flounders in the void tears for 3 seconds, and throws its rider clear.'],[8,'A minute later (vaulter.returnTicks, 1,200 ticks) it comes back to the last solid ground it stood on, without its rider.'],[12,'Losing a mount to one shulker bullet would make nobody want one. A rider who gets off in the air gets 4 seconds of Slow Falling.']],
        cam:t => ({p:kf([[0,14,10,14],[15,16,8,12]],t), t:kf([[0,2,0,4],[15,0,0,2]],t)})},
      upd(t,T,L){ const d = defs.fall, v = d.v; d.sh.userData.anim(T);
        const bu = Math.min(1,(t-.5)/1.5); d.bl.visible = bu > 0 && bu < 1; d.bl.position.copy(V3(-5,1.5,-4).lerp(V3(3,1.5,5),Math.max(0,bu)));
        showBurst(d.b, V3(3,1.5,5), (t-2)/.6);
        let p; if (t < 2) p = V3(3,.5,5); else if (t < 6) p = V3(3 + (t-2)*1.2, .5 - Math.pow(t-2,2)*1.1, 5 + (t-2)*1.5); else p = V3(3,.5,5);
        v.position.copy(p); v.rotation.z = t > 2 && t < 6 ? (t-2)*.6 : 0; v.visible = t < 5.4 || t > 9; v.userData.pose(.05);
        v.scale.setScalar(t > 9 ? Math.min(1, (t-9)/.5) : 1); showBurst(d.p, V3(3,1.5,5), (t-9)/.8);
        v.updateMatrixWorld(); d.r.visible = t < 2.4; d.r.position.copy(seat(v));
        lab(L,0, t < 9 ? (t < 6 ? 'Knocked off' : 'In the void tears…') : 'Back, a minute later', t < 6 ? p.clone().add(V3(0,4,0)) : V3(3,4.5,5));
      }}
  };
  return pickScene(s, defs, 'leap', 4);
};

// The Custodian: watched and unwatched, two players, Pinning, healing, and coming loose.
SC.maybe_custodian = () => {
  const s = new TH.Scene(); lights(s,.85,.8); s.background = new TH.Color('#140b20');
  const vb = new VB();
  for (let x=-8;x<=8;x++) for (let z=-8;z<=8;z++) vb.add(x,0,z,(x+z)&1 ? C.pur : C.pur2);
  for (let x=-8;x<=8;x++) for (let y=1;y<=6;y++){ if (y>=3 && y<=4 && Math.abs(x)%5===2) continue; vb.add(x,y,-8, y===6 ? 'end_stone_bricks' : C.pur); }
  for (let z=-7;z<=8;z++) for (let y=1;y<=6;y++){ if (y>=3 && y<=4 && Math.abs(z)%5===2) continue; vb.add(-8,y,z, y===6 ? 'end_stone_bricks' : C.pur); }
  for (let i=0;i<5;i++) for (let x=6;x<=8;x++) vb.add(x,-i,4+i,C.pur2);
  vb.build(s);
  for (const [x,z] of [[-7,-5],[5,-7]]) for (const y of [3,4]) W.blk(s,'end_rod',x,y,z);
  const vault = new TH.Group(); W.blk(vault,'top_vault',0,.8,0,{s:1.6, ry:Math.PI}); vault.position.set(-5,.5,-6); s.add(vault);
  const CUST = (g) => { const c = W.custodianModel(); c.scale.setScalar(.8); g.add(c); return c; };
  const PL = (g, shirt) => { const p = person(shirt); p.scale.setScalar(.8); g.add(p); return p; };
  const gaze = (g) => beamMesh(g,'#5ff2d6',.04);
  const setGaze = (b, pl, tgt, on) => { const h = pl.position.clone().add(V3(0,1.45,0)); const dir = V3(Math.sin(pl.rotation.y),0,Math.cos(pl.rotation.y)); beamBetween(b, h, on ? tgt : h.clone().add(dir.multiplyScalar(7))); b.material.color.set(on ? '#5ff2d6' : '#8a8296'); };
  const dmg = (g) => { const d = {t:'',p:V3(),hide:true}; return d; };
  const bar = (g) => { const b = hbar(g,'#e05a8a',2.4); return b; };
  const open = (c, o, T) => c.userData.anim(o ? 1.745 : 0);
  const defs = {
    watched:{name:'Watched', build(g){ this.c = CUST(g); this.pl = PL(g); this.gz = gaze(g); this.hb = bar(g); },
      film:{dur:14, steps:[[0,'Keep your crosshair on it, within 32 blocks with a clear line, and it is slow and armoured.'],[3,'Watched, it walks at about a third of its pace with its plates shut, and takes 30% of every hit.'],[8,'Its slab hits for 11 at arm’s length (3 blocks) and throws you back, every 1.5 seconds. That is all it can do while you look.'],[11,'The careful way: never look away, and wear down its 80 health through the plates.']],
        cam:t => ({p:V3(10,7,12), t:V3(0,2.5,0)})},
      upd(t,T,L){ const d = defs.watched, cp = V3(0,.5, -4 + Math.min(t,9)*.3); d.c.position.copy(cp); open(d.c,0); look(d.c, V3(0,0,6));
        d.pl.position.set(0,.5, 4.5 - (t > 9 && t < 10 ? (t-9)*2 : 0) + (t >= 10 ? -2 : 0) + (t > 9.5 ? 0 : 0)); d.pl.rotation.y = Math.PI; d.pl.userData.walk(T,false);
        setGaze(d.gz, d.pl, cp.clone().add(V3(0,3,0)), true);
        const hits = Math.min(5, Math.floor(t/2.2)); d.hb.userData.set(1 - hits*.022); d.hb.position.copy(cp).add(V3(0,4.6,0));
        lab(L,0,'Watched: plates shut', cp.clone().add(V3(0,5.3,0))); if ((t % 2.2) < .8 && t > 2) lab(L,1,'−30%', cp.clone().add(V3(.8,3 + (t%2.2),0))); else L[1].hide = true;
      }},
    blink:{name:'Unwatched: the blink', build(g){ this.c = CUST(g); this.pl = PL(g); this.gz = gaze(g); this.hb = bar(g); this.b1 = burst(g,'#c58cff'); this.b2 = burst(g,'#c58cff'); this.arms = [0,1].map(i => bx(g,0,0,0,.2,2.4,.2,'#1a1024',{op:.7})); },
      film:{dur:16, steps:[[0,'Look away, or put a wall between you, and violet light leaks from its plates for 8 ticks. Look back in time and it stays where it is.'],[2.6,'Too late: it blinks. Its limbs arrive beside you first, then the body, with a crack. It only blinks to someone 3.5 blocks or more away, and at most once every 3 seconds.'],[4.5,'For 30 ticks after it lands its plates stand open, violet showing, and it takes full damage.'],[8,'Then they shut and it swings.'],[10,'The brave way: look away on purpose, turn back as it lands, hit it while it is open, and step out of reach.']],
        cam:t => ({p:V3(11,8,10), t:V3(0,2.5,1)})},
      upd(t,T,L){ const d = defs.blink, cyc = t < 10 ? t : (t-10) % 6 + 2, away = cyc > 1.5 && cyc < 3.6;
        const pp = V3(1,.5,4); d.pl.position.copy(pp); d.pl.rotation.y = away ? 0 : Math.PI; d.pl.userData.walk(T,false);
        const landed = cyc >= 3, cp = landed ? V3(1,.5,1.6) : V3(-1,.5,-5); d.c.position.copy(cp); look(d.c, pp); if (!d.glow){ d.glow = bx(d.c.parent,0,0,0,1.4,3.4,1,'#c58cff',{glow:1,op:.35}); d.glow.material = d.glow.material.clone(); } d.glow.visible = away && cyc > 2.1 && cyc < 2.65; d.glow.position.copy(cp).add(V3(0,2,0)); d.glow.material.opacity = .2 + .2*Math.sin(T*30);
        d.c.visible = !(cyc > 2.6 && cyc < 3.25); d.c.scale.set(.8*(cyc < 3.4 && landed ? seg(cyc,3.05,3.4) : 1), .8, .8);
        d.arms.forEach((a,i) => { a.visible = cyc > 2.6 && cyc < 3.25; a.position.set(1 + (i ? .7 : -.7), 2.2, 1.6); });
        showBurst(d.b1, V3(-1,3,-5), (cyc-2.5)/.6); showBurst(d.b2, V3(1,3,1.6), (cyc-3)/.6);
        const op = landed && cyc < 4.5 + 1.5; open(d.c, op && cyc > 3.2);
        setGaze(d.gz, d.pl, cp.clone().add(V3(0,3,0)), !away);
        d.hb.userData.set(1 - (cyc > 4.2 ? .18 : 0) - (t > 10 ? .18 : 0)); d.hb.position.copy(cp).add(V3(0,4.6,0)); d.hb.visible = d.c.visible;
        lab(L,0, away ? (cyc > 2.1 && cyc < 2.65 ? 'Unwatched: violet leaks' : 'Unwatched') : landed && op && cyc > 3.2 ? 'Open: full damage' : landed ? 'Shut: it swings' : 'Watched', cp.clone().add(V3(0,5.3,0)));
        lab(L,1, away ? 'Looking away' : 'Looking', pp.clone().add(V3(0,2.4,0)));
        if (cyc > 4.2 && cyc < 5.2) lab(L,2,'−100%', cp.clone().add(V3(.9,3.4 + (cyc-4.2),0))); else L[2].hide = true;
      }},
    pair:{name:'Two players', build(g){ this.c = CUST(g); this.a = PL(g,'#3d7fd0'); this.b = PL(g,'#c0503a'); this.ga = gaze(g); this.gb = gaze(g); this.hb = bar(g); this.b1 = burst(g,'#c58cff'); this.b2 = burst(g,'#c58cff'); this.sw = itemModel('sword',.06); g.add(this.sw); },
      film:{dur:18, steps:[[0,'Only the gaze of the player it is after holds its plates shut. A friend’s crosshair does nothing (custodian.anyWatcherShuts is off).'],[4,'So the one it hunts turns away on purpose. It blinks to them, limbs first, and stands open.'],[6.5,'The other player, already beside its landing spot, strikes the open plates for full damage.'],[11,'Then the plates shut, it swings at its quarry, and the two of them do it again.'],[14,'It is tougher in company: half again its health for each extra player on its floors, counted up to four.']],
        cam:t => ({p:V3(12,9,7), t:V3(0,2,0)})},
      upd(t,T,L){ const d = defs.pair, cyc = t < 4 ? 0 : (t - 4) % 7, away = t >= 4 && cyc < 2.6;
        const ap = V3(-1,.5,5.5), bp = V3(2.6,.5,2.4); d.a.position.copy(ap); d.b.position.copy(bp);
        const landed = t >= 4 && cyc > 1.4 && cyc < 6.4, cp = landed ? V3(-1,.5,3.2) : V3(0,.5,-3.5);
        d.c.position.copy(cp); look(d.c, ap); d.c.visible = !(t >= 4 && cyc > 1.05 && cyc < 1.45);
        const open = landed && cyc < 3.2; d.c.userData.anim(open ? 1.745 : 0);
        d.a.rotation.y = away ? 0 : Math.PI; d.a.userData.walk(T,false);
        d.b.rotation.y = Math.atan2(cp.x - bp.x, cp.z - bp.z); d.b.userData.walk(T,false);
        setGaze(d.ga, d.a, cp.clone().add(V3(0,3,0)), !away); setGaze(d.gb, d.b, cp.clone().add(V3(0,3,0)), true); d.gb.material.color.set('#c0a0a0');
        showBurst(d.b1, V3(0,3,-3.5), (cyc-1)/.5); showBurst(d.b2, V3(-1,3,3.2), (cyc-1.4)/.5);
        const swing = open && cyc > 1.6; d.sw.position.copy(bp).add(V3(-.4,1.2,.1)); d.sw.rotation.z = swing ? Math.sin(T*10)*.8 : .2;
        const hits = t < 4 ? 0 : Math.floor((t-4)/7)*2 + (cyc > 2.2 ? 1 : 0) + (cyc > 2.9 ? 1 : 0);
        d.hb.userData.set(1 - Math.min(.8, hits*.09)); d.hb.position.copy(cp).add(V3(0,4.6,0)); d.hb.visible = d.c.visible;
        lab(L,0, open ? 'Open: the friend strikes' : landed ? 'Shut: it swings at its quarry' : t < 4 ? 'Its quarry watches: shut' : 'Unwatched by its quarry', cp.clone().add(V3(0,5.3,0)));
        lab(L,1,'Its quarry', ap.clone().add(V3(0,2.4,0))); lab(L,2,'A friend: its gaze does not count', bp.clone().add(V3(0,2.6,0)));
        if (t > 14) lab(L,3,'Health ×1.5 with two', cp.clone().add(V3(0,6.1,0))); else L[3].hide = true;
      }},
    pinned:{name:'Pinning or Pinstone', build(g){ this.c = CUST(g); this.pl = PL(g); this.gz = gaze(g); this.hb = bar(g); this.ps = W.blk(g,'pinstone',4,1,-3); this.f = field(g,'#9b8cff',6); this.f.position.set(4,1,-3); this.sw = itemModel('sword',.06); g.add(this.sw); },
      film:{dur:14, steps:[[0,'A Custodian hit with Pinning cannot blink, and neither can one standing in a Pinstone field.'],[4,'Look away all you like: it is reduced to the slow walk, and its plates never open.'],[9,'Safer, and three times as long.']],
        cam:t => ({p:V3(10,8,12), t:V3(1,2,0)})},
      upd(t,T,L){ const d = defs.pinned, cp = V3(2,.5,-3 + Math.min(t,12)*.3); d.c.position.copy(cp); look(d.c, d.pl.position); open(d.c,0);
        d.pl.position.set(1,.5,4.5); d.pl.rotation.y = t > 4 && (t % 4) < 2 ? 0 : Math.PI; setGaze(d.gz, d.pl, cp.clone().add(V3(0,3,0)), d.pl.rotation.y > 1);
        d.hb.userData.set(1 - Math.min(.25, t*.012)); d.hb.position.copy(cp).add(V3(0,4.6,0));
        d.sw.position.copy(d.pl.position).add(V3(.5,1.2,-.3)); d.sw.rotation.z = Math.sin(T*4)*.4;
        lab(L,0,'Pinned: no blink, plates shut', cp.clone().add(V3(0,5.3,0))); lab(L,1,'Pinstone field', 4,7.4,-3);
      }},
    heal:{name:'Hurt it from below', build(g){ this.c = CUST(g); this.pl = PL(g); this.hb = bar(g); this.ar = bx(g,0,0,0,.08,.08,.7,'#d9d3a1'); },
      film:{dur:14, steps:[[0,'It turns on whoever comes onto its floors (11 blocks round the top vault, 14 below it) or opens anything in its tower, and follows no further than 4 blocks past them. It never leaves the city.'],[3,'Shoot it from the stair where it will not go, and its plates stay shut.'],[7,'While whoever hurts it is off its floors or out of reach, it heals 4 health a second.']],
        cam:t => ({p:V3(14,6,14), t:V3(3,1,2)})},
      upd(t,T,L){ const d = defs.heal, cp = V3(5.4,.5, 1 + Math.sin(T*.4)*.3); d.c.position.copy(cp); look(d.c, V3(7,0,8)); open(d.c,0);
        d.pl.position.set(7,-3.5,8); d.pl.rotation.y = Math.PI + .3;
        const au = (t % 2)/2; d.ar.visible = t < 6; d.ar.position.copy(V3(7,-2.2,8).lerp(cp.clone().add(V3(0,2.5,0)), au)); d.ar.lookAt(cp.clone().add(V3(0,2.5,0)));
        const hp = t < 6 ? 1 - t*.04 : Math.min(1, .76 + (t-6)*.06); d.hb.userData.set(hp); d.hb.position.copy(cp).add(V3(0,4.6,0));
        lab(L,0, t < 6 ? 'Hurt from off its floors' : 'Healing', cp.clone().add(V3(0,5.3,0))); lab(L,1,'Off its floors', 7,-1,8);
      }},
    loose:{name:'When the domain dies', build(g){ this.c = CUST(g); this.p = own(W.endermanModel('#6e6a76','#e8e2ff',{h:.85})); this.p.scale.setScalar(.7); g.add(this.p);
        this.fall = Array.from({length:8}, (_,i) => bx(g,0,0,0,.5,.6,.14,C.pur)); this.b = burst(g,'#e8e2ff'); },
      film:{dur:20, steps:[[0,'It is not destroyed when its domain dies. Without the dragon holding space still, it starts to come loose.'],[4,'Over the city’s ten days of decay its plates fall away.'],[12,'At the end of them it walks out of the tower as a Peeled.'],[16,'And a Peeled can be led to a Void Well, where it steps in and a First steps out. It has further to come home than anything else in the End.']],
        cam:t => ({p:kf([[0,9,7,10],[20,10,6,12]],t), t:kf([[0,0,2.5,0],[20,4,1.5,4]],t)})},
      upd(t,T,L){ const d = defs.loose, day = Math.min(10, t*10/12), cp = V3(0,.5,0);
        d.c.position.copy(cp); d.c.visible = t < 12; open(d.c, 0); d.c.scale.setScalar(.8*(1 - day*.02));
        d.fall.forEach((m,i) => { const t0 = 1 + i*1.3, u = (t - t0)/1.2; m.visible = u > 0; m.position.set(Math.sin(i*2.3)*.6, u < 1 ? 3.2 - u*2.6 : .6, Math.cos(i*2.3)*.6 + (u < 1 ? 0 : .5)); m.rotation.set(Math.min(u,1)*1.5, i, 0); });
        showBurst(d.b, V3(0,2.5,0), (t-12)/.8);
        d.p.visible = t > 12; const pu = seg(t,13,19); d.p.position.set(pu*6,.5,pu*6); look(d.p, V3(8,0,8)); d.p.userData.anim(T);
        lab(L,0, t < 12 ? `Day ${Math.floor(day)} after the kill` : 'A Peeled walks out', t < 12 ? V3(0,5.6,0) : d.p.position.clone().add(V3(0,3.4,0)));
      }}
  };
  return pickScene(s, defs, 'watched', 4);
};

// The Onlooker: the shared ledger, death cover, the warning look, keeping one nearby, stray XP.
SC.maybe_onlooker = () => {
  const s = base({R:30, seed:73, y0:-4, h:30});
  const vb = new VB(); island(vb,0,0,0,12,(x,z,n) => n > .9 ? 'worn_end_stone' : C.es,73); island(vb,30,-2,-12,6,C.es,74); vb.build(s);
  const ONL = (g, p) => { const o = W.onlookerModel(); o.position.copy(p); g.add(o); return o; };
  const eyeAt = (o, tgt, T) => { o.userData.anim(T); o.updateMatrixWorld(); o.userData.eye.lookAt(tgt); };
  const flow = (orbs, a, b, T, on, rev) => orbs.forEach((m,i) => { const u = (T*.8 + i/orbs.length) % 1; m.visible = on; m.position.copy(rev ? b : a).lerp(rev ? a : b, u); m.position.y += Math.sin(u*Math.PI)*1.2; });
  const defs = {
    pay:{name:'Paying in and out', build(g){ this.o = ONL(g, V3(0,7,-4)); this.pl = person(); this.pl.scale.setScalar(.75); this.pl.position.set(2,.5,6); g.add(this.pl); this.orbs = Array.from({length:10}, () => xpOrb(g)); this.gz = beamMesh(g,'#c58cff',.04); },
      film:{dur:22, steps:[[0,'Sneak and hold its gaze for three seconds, within 32 blocks, and it starts to draw your levels: about two a second, for as long as you keep looking.'],[10,'Hold its gaze the same three seconds standing, and it pays you back at the same rate until you look away or the ledger is empty.'],[18,'A glance does nothing either way. The ledger is yours alone, holds up to 50 levels, and charges no fee.']],
        cam:t => ({p:V3(10,6,12), t:V3(1,4,0)})},
      upd(t,T,L){ const d = defs.pay, head = d.pl.position.clone().add(V3(0,1.3,0)), eye = d.o.position.clone().add(V3(0,1.4,0));
        const sneak = t < 9.5; d.pl.scale.set(.75, sneak ? .62 : .75, .75); d.pl.rotation.y = Math.atan2(eye.x-head.x, eye.z-head.z);
        const looking = t < 8 || (t > 10 && t < 17.5); beamBetween(d.gz, head, looking ? eye : head.clone().add(V3(4,0,0))); d.gz.visible = looking;
        const inF = t > 3 && t < 8, outF = t > 13 && t < 17.5; flow(d.orbs, head, eye, T, inF || outF, outF);
        eyeAt(d.o, head, T);
        const lv = t < 3 ? 30 : t < 8 ? 30 - (t-3)*2 : t < 13 ? 20 : t < 17.5 ? 20 + (t-13)*2 : 29;
        lab(L,0,`Ledger: ${Math.max(0,Math.round(30 - lv))} levels`, eye.clone().add(V3(0,2,0))); lab(L,1,`You: level ${Math.round(lv)}${sneak ? ' · sneaking' : ''}`, head.clone().add(V3(0,1.4,0)));
        if ((t > .5 && t < 3) || (t > 10 && t < 13)) lab(L,2,`Holding its gaze… ${((t < 3 ? t-.5 : t-10)).toFixed(1)} s`, head.clone().lerp(eye,.5)); else L[2].hide = true;
      }},
    death:{name:'Death cover', build(g){ this.o = ONL(g, V3(-4,8,-6)); this.o2 = ONL(g, V3(28,6,-14)); this.pl = person(); this.pl.scale.setScalar(.75); g.add(this.pl); this.p2 = person(); this.p2.scale.setScalar(.75); this.p2.position.set(29,-1.5,-9); g.add(this.p2);
        this.orbs = Array.from({length:14}, () => xpOrb(g)); this.or2 = Array.from({length:8}, () => xpOrb(g)); this.b = burst(g,'#ff5a5a'); this.ln = line(g,'#c58cff'); },
      film:{dur:22, steps:[[0,'Die within an Onlooker’s sight, 48 blocks with a clear line to it…'],[3,'…and your whole XP bar goes to your ledger, not just the few levels vanilla drops on the ground.'],[9,'What one Onlooker has seen, all of them have seen.'],[13,'So you collect it from any Onlooker, anywhere in the End. Whatever does not fit under the 50-level cap is lost as usual.']],
        cam:t => ({p:kf([[0,8,8,14],[9,14,14,16],[13,36,6,0],[22,34,4,-2]],t), t:kf([[0,-1,3,0],[9,12,3,-6],[13,29,2,-11],[22,29,2,-11]],t)})},
      upd(t,T,L){ const d = defs.death, pp = V3(2,.5,4); d.pl.position.copy(pp); d.pl.rotation.z = t > 2 ? Math.min(1.5,(t-2)*3) : 0; d.pl.visible = t < 8;
        showBurst(d.b, pp.clone().add(V3(0,1,0)), (t-2)/.6);
        flow(d.orbs, pp.clone().add(V3(0,.6,0)), d.o.position.clone().add(V3(0,1.4,0)), T, t > 2.6 && t < 8, false);
        eyeAt(d.o, pp, T); eyeAt(d.o2, d.p2.position.clone().add(V3(0,1.3,0)), T);
        d.ln.visible = t > 9 && t < 13; d.ln.set(d.o.position.clone().add(V3(0,1.4,0)), d.o2.position.clone().add(V3(0,1.4,0)));
        d.p2.visible = t > 12; flow(d.or2, d.p2.position.clone().add(V3(0,1.3,0)), d.o2.position.clone().add(V3(0,1.4,0)), T, t > 15, true);
        lab(L,0,'Sight: 48 blocks', d.o.position.clone().add(V3(0,3.2,0))); if (t > 9) lab(L,1,'Any Onlooker pays it back', d.o2.position.clone().add(V3(0,3.2,0))); else L[1].hide = true;
        if (t > 2 && t < 8) lab(L,2,'Whole bar → ledger', pp.clone().add(V3(0,2.4,0))); else L[2].hide = true;
      }},
    warn:{name:'The warning look', build(g){ this.o = ONL(g, V3(0,8,-6)); this.pl = person(); this.pl.scale.setScalar(.75); this.pl.position.set(0,.5,3); this.pl.rotation.y = Math.PI; g.add(this.pl);
        this.e = W.endermanModel('#161018','#c58cff'); this.e.scale.setScalar(.5); g.add(this.e); this.r = disc(g,'#ff8a5a',8,.08); this.r.position.set(0,.56,3); this.gz = beamMesh(g,'#c58cff',.04); },
      film:{dur:16, steps:[[0,'An Onlooker watching you looks at you.'],[4,'When something hostile comes within 16 blocks of you, it looks at that instead.'],[8,'An eye that was on you and is now staring past your shoulder is the warning. No sound, no screen: just glance up.']],
        cam:t => ({p:kf([[0,6,4,12],[16,8,6,14]],t), t:V3(0,4,-1)})},
      upd(t,T,L){ const d = defs.warn, ep = V3(-2 + Math.min(t,12)*.2, .5, 16 - Math.min(t,12)*.9); d.e.position.copy(ep); look(d.e, d.pl.position); d.e.userData.anim(T);
        const near = ep.distanceTo(d.pl.position) < 8, tgt = near ? ep.clone().add(V3(0,2,0)) : d.pl.position.clone().add(V3(0,1.3,0));
        eyeAt(d.o, tgt, T); beamBetween(d.gz, d.o.position.clone().add(V3(0,1.4,0)), tgt); d.gz.material.color.set(near ? '#ff8a5a' : '#c58cff');
        lab(L,0, near ? 'Staring past you' : 'Watching you', d.o.position.clone().add(V3(0,3.2,0))); lab(L,1,'Enderman', ep.clone().add(V3(0,3.4,0))); lab(L,2,'16 blocks', 7,1.4,3);
      }},
    keep:{name:'Kept nearby', build(g){ this.o = ONL(g, V3(0,8,0)); this.pl = person(); this.pl.scale.setScalar(.75); this.pl.position.set(3,.5,4); g.add(this.pl); this.r = disc(g,'#c58cff',10,.08); this.r.position.set(0,.56,0);
        this.e = W.endermanModel('#161018','#c58cff'); this.e.scale.setScalar(.5); g.add(this.e); this.orb = xpOrb(g); const h = new VB(); for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++) if (Math.max(Math.abs(x),Math.abs(z))===2 && z!==2) for (let y=1;y<=2;y++) h.add(x-5,y,z-3,'end_stone_bricks'); h.build(g); },
      film:{dur:20, steps:[[0,'Pay one a level now and then and it stays within 32 blocks of where you paid, for a day. Each payment starts the day again.'],[7,'What that buys: the bank at the door, the death cover, the warning look…'],[11,'…and ground with no Endermen on it. An Enderman an Onlooker looks at turns and walks away.']],
        cam:t => ({p:V3(12,10,16), t:V3(0,3,0)})},
      upd(t,T,L){ const d = defs.keep, op = V3(Math.sin(T*.3)*4, 8, Math.cos(T*.3)*4); d.o.position.copy(op);
        const ou = (t%7)/1.2; d.orb.visible = ou < 1 && t < 7; d.orb.position.copy(d.pl.position.clone().add(V3(0,1.3,0)).lerp(op.clone().add(V3(0,1.4,0)), Math.min(1,ou)));
        const ep = t < 13 ? V3(14 - t*.6, .5, -6 + t*.2) : V3(14 - 13*.6 + (t-13)*.9, .5, -6 + 13*.2 - (t-13)*.3); d.e.position.copy(ep); look(d.e, t < 13 ? V3(0,0,0) : V3(30,0,-10)); d.e.userData.anim(T);
        eyeAt(d.o, t > 10 ? ep.clone().add(V3(0,2,0)) : d.pl.position.clone().add(V3(0,1.3,0)), T);
        lab(L,0,'Kept: a day, 32 blocks', op.clone().add(V3(0,3.2,0))); lab(L,1, t > 13 ? 'Turns away' : 'Enderman', ep.clone().add(V3(0,3.4,0))); lab(L,2,'Outpost', -5,3.6,-3);
      }},
    stray:{name:'Stray XP', build(g){ this.o = ONL(g, V3(0,7,0)); this.orbs = Array.from({length:9}, (_,i) => xpOrb(g)); this.pl = person(); this.pl.scale.setScalar(.75); this.pl.position.set(6,.5,6); g.add(this.pl); this.b = burst(g,'#c58cff'); this.spill = Array.from({length:5}, () => xpOrb(g)); },
      film:{dur:16, steps:[[0,'Orbs that fall in its view with no player within 8 blocks drift up into the eye. That pool belongs to the one eye.'],[7,'Hit it and it blinks 16 blocks away and spills a quarter.'],[11,'Kill it and the rest pours out. Killing one steals nothing from anyone’s ledger.']],
        cam:t => ({p:kf([[0,12,6,12],[16,14,8,16]],t), t:V3(3,3,0)})},
      upd(t,T,L){ const d = defs.stray, op = t < 7.5 ? V3(0,7,0) : V3(12,7,-8); d.o.position.copy(op); eyeAt(d.o, V3(0,0,3), T);
        d.orbs.forEach((m,i) => { const u = Math.max(0, Math.min(1, (t - 1 - i*.5)/2)); const st = V3(Math.cos(i*1.7)*5, .7, Math.sin(i*1.7)*5); m.position.copy(st).lerp(V3(0,8.4,0), u); m.visible = u < 1 && t < 7.5; });
        showBurst(d.b, V3(0,8.4,0), (t-7.3)/.6);
        d.spill.forEach((m,i) => { const u = Math.max(0,(t-7.5)/1.2); m.visible = t > 7.5; m.position.set(Math.cos(i*1.3)*u*2, Math.max(.7, 8.4 - u*u*6), Math.sin(i*1.3)*u*2); });
        d.pl.position.set(t < 7 ? 10 : 1.5, .5, t < 7 ? 9 : 2); d.pl.rotation.y = -2.5;
        lab(L,0, t < 7.5 ? 'Its own pool' : 'Blinked 16 blocks', op.clone().add(V3(0,3.2,0))); if (t > 7.5) lab(L,1,'A quarter spills', 0,2.4,0); else L[1].hide = true;
      }}
  };
  return pickScene(s, defs, 'pay', 4);
};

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
      film:{dur:16, steps:[[0,'Stability is what unmade the First. A First will not walk into a Pinstone field.'],[5,'One caught inside stops flickering and leaves by the shortest way.'],[9,'Pinstone thrown into a Void Well is an offering the First recoil from.'],[13,'Nothing punishes you beyond the First staying away, so a village walled out by accident is fixed by moving a block.']],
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

// The Elder Wyrm: slow vertical flight inside a living domain.
SC.maybe_elderwyrm = () => {
  const s = base({R:40, seed:75, y0:-4, h:44});
  const vb = new VB(); island(vb,0,0,0,16,(x,z,n,d) => n > .9 ? 'breath_moss' : C.es,75); vb.build(s);
  for (const [x,z,h] of [[-9,-6,12],[8,-9,10],[10,8,11]]) W.bigChorus(s,x,1,z,h);
  for (const [x,z] of [[-12,8],[13,-2]]){ for (let y=1;y<=22;y++) bx(s,x,y,z,1.6,1,1.6,C.obs); bx(s,x,23.3,z,1,1,1,'#ff7ad9',{glow:1}); }
  const cl = new TH.Group(); s.add(cl); cloudBoxes(cl, 50, 22, 0, '#d78fcf', .3, 5); cl.position.y = 18;
  const dome = new TH.Mesh(new TH.SphereGeometry(30, 32, 16, 0, Math.PI*2, 0, Math.PI/2), new TH.MeshBasicMaterial({color:'#c58cff', transparent:true, opacity:.07, side:TH.DoubleSide, depthWrite:false})); s.add(dome);
  const out = new VB(); island(out,44,0,0,7,C.es,76); out.build(s);
  const gz = [0,1].map(() => { const g = W.grazerModel(); s.add(g); return g; });
  const w = W.wyrmModel(); w.scale.setScalar(2.2); s.add(w);
  const ew = realMob(s, 'elder-wyrm', 1);
  const pl = person(); pl.scale.setScalar(.75); s.add(pl);
  const dust = itemModel('coral-dust',.05); s.add(dust); const stick = new TH.Group(); bx(stick,0,0,0,.08,1.2,.08,'oak_planks',{flat:1}); const bl = itemModel('breathbloom',.04); bl.position.y = .8; stick.add(bl); s.add(stick);
  const hearts = [0,1,2].map(() => bx(s,0,0,0,.3,.3,.3,'#ff5a7a',{glow:1}));
  const L = [{t:'',p:V3()},{t:'Breath cloud layer',p:V3(-14,20,-6)},{t:'',p:V3(),hide:true}];
  // path: [t, x, y, z]
  const path = [[0,-6,22,10],[6,-2,19,6],[9,0,2,4],[12,0,2,4],[16,0,10,2],[20,-1,19,-4],[23,-9,14,-6],[26,-12,25,8],[29,10,24,10],[33,30,10,2],[36,44,2.5,0],[40,44,2.5,0]];
  return {scene:s, cam:{fov:50}, labels:L,
    film:{dur:40, steps:[[0,'A rare, larger Wyrm of old domains (alive 10 days or more), drifting 14 to 40 blocks up over the heart of the domain. The only Wyrm you can ride.'],[4,'Climb on with an empty hand and ride it through breath, then feed it Coral Dust from its back. Three dust and it takes you as its rider.'],[9,'Steer it with a Breathbloom on a Stick: forward flies where you look at 4 blocks a second, jump climbs at 6, and let go it hovers.'],[15,'Up to the breath layer, where the Grazers feed…'],[22,'…the tops of chorus trees where Wyrms nest, and the Eyrie’s pillars.'],[29,'It flies only where the breath holds it up: a living domain or a Heart’s zone. Out over land it settles and slithers; over the void it turns back at the breath’s edge.'],[36,'The Dragonwing Elytra is the kill path into the sky. The Elder Wyrm is the path for those who keep the dragon alive.']],
      cam(t){ const p = kf(path.map(([a,x,y,z]) => [a,x,y,z]), t); return {p:p.clone().add(V3(16,7,20)), t:p.clone().add(V3(0,-1,0))}; }},
    update(T){ const t = this.ft, p = kf(path.map(([a,x,y,z]) => [a,x,y,z]), t), q = kf(path.map(([a,x,y,z]) => [a,x,y,z]), t+.5);
      w.position.copy(p); if (q.distanceTo(p) > .05) w.lookAt(q.x, p.y, q.z); w.userData.anim(T*(t > 36 ? .3 : 1)); w.updateMatrixWorld();
      pl.position.copy(w.localToWorld(w.children[2].position.clone().add(V3(0,.5,0)))); pl.rotation.y = w.rotation.y;
      ew.position.copy(p).add(V3(0,-.6,0)); ew.rotation.y = w.rotation.y; ew.visible = ew.userData.ready; w.visible = !ew.userData.ready;
      if (ew.userData.ready){ const up = q.y - p.y; ew.userData.play(t > 36 ? 'slither' : t > 34 ? 'land' : up > .25 ? 'rise' : up < -.25 ? 'descend' : t < 9 ? 'hover' : 'ridden', t > 34 && t < 36 ? t - 34 : T); pl.position.copy(p).add(V3(0, t > 36 ? .9 : 1.5, 0)); }
      dust.visible = t > 4 && t < 8; dust.position.copy(pl.position).add(V3(.5,1.4,0)); dust.rotation.y = T;
      stick.visible = t > 9; stick.position.copy(pl.position).add(V3(.5,1.6,.3)); stick.rotation.z = -.4;
      hearts.forEach((h,i) => { const u = ((t - 6.5 + i*.4) % 1.2)/1.2; h.visible = t > 6.5 && t < 9.5; h.position.copy(w.position).add(V3((i-1)*.8, 2 + u*2, 0)); });
      gz.forEach((g,i) => { const a = T*.2 + i*3; g.position.set(Math.cos(a)*10, 18.5, Math.sin(a)*10); g.rotation.y = -a; g.userData.anim(T); });
      cl.rotation.y = T*.01;
      L[0].t = t < 9 ? (t < 4 ? 'Elder Wyrm' : 'Coral Dust in the breath: 3 to tame') : t < 29 ? 'Steered with a Breathbloom' : t < 36 ? 'Leaving the domain' : 'Outside: landed, it slithers'; L[0].p.copy(p).add(V3(0,3.5,0));
      L[2].hide = t < 28; L[2].t = 'The domain’s edge'; L[2].p.set(28,8,6);
    }};
};

// A Peeled led into a Void Well comes out a full First, up to a village of eight.
SC.maybe_peeled = () => {
  const s = base({R:24, seed:77, y0:-2, h:20});
  const vb = new VB(); island(vb,0,0,0,12,(x,z,n,d) => d < 2.9 ? null : (n > .9 ? C.sculk : C.es),77); wellAt(vb,0,0,0); vb.build(s); const col = bx(s,0,4,0,2.6,8,2.6,'#5ff2d6',{glow:1,op:.25,add:1});
  for (const [x,z] of [[-8,-6],[7,-7]]){ const h = new TH.Group(); bx(h,0,1.5,0,3,2.999,3,'void_slate_bricks'); bx(h,0,3.2,0,3.4,.4,3.4,'polished_void_slate'); bx(h,0,1.2,1.51,.9,1.8,.04,'#0b0716'); h.position.set(x,.5,z); h.rotation.y = Math.atan2(-x,-z); s.add(h); }
  const vil = Array.from({length:8}, (_,i) => { const f = W.firstModel(); f.scale.setScalar(.5); const a = i*0.785 + .3; f.userData.home = V3(Math.cos(a)*6, .5, Math.sin(a)*6); f.position.copy(f.userData.home); f.userData.r0 = Math.atan2(-f.position.x, -f.position.z); s.add(f); return f; });
  const pe = own(W.endermanModel('#6e6a76','#e8e2ff',{h:.85})); pe.scale.setScalar(.5); s.add(pe);
  const pl = person(); pl.scale.setScalar(.7); s.add(pl);
  const lead = line(s,'#8a5a34'); const b = burst(s,'#5ff2d6');
  const hud = {hud:true, t:''}, L = [{t:'',p:V3()},{t:'',p:V3(),hide:true}];
  // trips: each [start] brings one Peeled in; village goes 4 → 8, then one more at the ceiling
  const trips = [0,10,13,16,19], dur = 26;
  return {scene:s, cam:{fov:50}, labels:[hud, ...L],
    film:{dur, steps:[[0,'Lead a Peeled on a lead to within 3 blocks of a living First well.'],[4,'The First gather and turn to watch. It steps in, and the well supercharges for five minutes (6,000 ticks), giving up to six bottles of First Liquid without emptying.'],[6.5,'Two seconds later a full First rises out of the well with the First’s own arrival and joins them for good. Every time, not a chance.'],[9.5,'It takes the role the well needs next, like any new First, but never Elder, so this is no way to farm generous offerings.'],[13,'One Peeled at a time, a well whose First have dwindled can be built back up. A well with no First left takes no Peeled at all.'],[19,'Eight is the ceiling (peeled.villageCap). At eight the Peeled still steps in and the well still supercharges, but nothing steps out.']],
      cam:t => ({p:V3(Math.cos(t*.1)*18, 12, Math.sin(t*.1)*18), t:V3(0,1.5,0)})},
    update(T){ const t = this.ft; let k = 0; for (let i=0;i<trips.length;i++) if (t >= trips[i]) k = i;
      const t0 = trips[k], u = t - t0, span = k === 0 ? 10 : 3, sp = k === 0 ? 1 : 2.6;
      const census = Math.min(8, 4 + k + (u > 6.5/sp ? 1 : 0) - (k === 4 ? (u > 6.5/sp ? 1 : 0) : 0));
      const ppos = kf([[0,-11,.5,6],[4/sp,-3,.5,2.2],[5.5/sp,0,.5,0]], u); pe.position.copy(ppos); pe.position.y -= Math.max(0, u - 5/sp)*1.6; pe.visible = u < 6/sp; pe.userData.anim(T); look(pe, V3(0,0,0));
      const hp = kf([[0,-12.5,.5,7.5],[4/sp,-5,.5,3.6]], u); pl.position.copy(hp); pl.rotation.y = 1; pl.userData.walk(T, u < 4/sp);
      lead.visible = u < 5/sp; lead.set(hp.clone().add(V3(.3,1,0)), ppos.clone().add(V3(0,1.4,0)));
      col.visible = u > 5.5/sp && u < 9/sp; col.scale.set(2.6 + Math.sin(T*5)*.2, 8, 2.6 + Math.sin(T*5)*.2);
      vil.forEach((f,i) => { f.visible = i < census;
        const newest = i === census - 1 && k < 4 && u > 6.5/sp, gather = u > 3/sp && u < 7/sp;
        const p = newest ? V3(0,.5,0).lerp(f.userData.home, seg(u, 6.5/sp, 8.5/sp)) : gather ? f.userData.home.clone().multiplyScalar(.7) : f.userData.home;
        f.position.lerp(p, .08); f.userData.r0 = gather ? Math.atan2(-f.position.x, -f.position.z) : f.userData.r0; f.userData.anim(T); });
      showBurst(b, V3(0,1.6,0), (u - 6.5/sp)/.8);
      hud.t = `At the well: ${census} / 8 First`;
      lab(L,0, k === 4 && u > 6.5/sp ? 'At the ceiling: nothing steps out' : u > 6.5/sp ? 'A First steps out' : 'The Peeled', u > 6.5/sp ? V3(0,5,0) : ppos.clone().add(V3(0,3.2,0)));
      if (u > 7/sp && u < 9.5/sp && k < 4) lab(L,1, census === 5 ? 'Wellkeeper' : 'A role from the pool', vil[census-1].position.clone().add(V3(0,3.4,0))); else L[1].hide = true;
    }};
};

// The four mounts, each with its own job.
SC.maybe_mounts = () => {
  const s = base({R:60, seed:79, y0:-6, h:40});
  const sea = bx(s,0,-4,0,140,.4,90,'#1a0f2e',{glow:1});
  const vb = new VB();
  island(vb,-30,6,-10,6,C.es,1); island(vb,-12,8,-14,5,C.es,2); island(vb,4,10,-12,5,C.es,3); // vaulter hops
  island(vb,-24,4,18,5,C.es,4); island(vb,6,4,22,5,C.es,5); // lith lane ends
  island(vb,34,4,0,10,(x,z,n) => n > .9 ? 'breath_moss' : C.es,6); vb.build(s);
  for (let y=5;y<=26;y++) bx(s,38,y,-3,1.6,1,1.6,C.obs);
  const dome = new TH.Mesh(new TH.SphereGeometry(16, 28, 14, 0, Math.PI*2, 0, Math.PI/2), new TH.MeshBasicMaterial({color:'#c58cff', transparent:true, opacity:.07, side:TH.DoubleSide, depthWrite:false})); dome.position.set(34,4.5,0); s.add(dome);
  const v = W.vaulterModel(); s.add(v); const d = W.drifterModel(); s.add(d); const li = W.lithModel(); li.scale.setScalar(.8); s.add(li); const w = W.wyrmModel(); w.scale.setScalar(1.6); s.add(w);
  const lane = new TH.Line(new TH.BufferGeometry().setFromPoints([V3(-24,5,18), V3(6,5,22)]), new TH.LineDashedMaterial({color:'#9b6bff', dashSize:1, gapSize:.8})); lane.computeLineDistances(); s.add(lane);
  const L = [{t:'Vaulter: leaps island tops',p:V3()},{t:'Void Drifter: the void ocean',p:V3()},{t:'Lith: fixed lanes, to a timetable',p:V3()},{t:'Elder Wyrm: straight up, in a domain',p:V3()}];
  const hops = [V3(-30,6.5,-10), V3(-12,8.5,-14), V3(4,10.5,-12)];
  return {scene:s, cam:{target:V3(4,6,4), dist:78, el:.42, az:.35, min:20, max:160}, labels:L,
    update(T){ const c = T % 9, seg3 = Math.min(2, Math.floor(c/3)), u = (c % 3)/3;
      if (seg3 < 2){ const a = hops[seg3], b = hops[seg3+1]; if (u < .55){ v.position.copy(a); v.userData.pose(u/.55); } else { v.position.copy(arc(a,b,6,(u-.55)/.45)); v.userData.pose(0); } v.rotation.y = Math.atan2(b.x-a.x, b.z-a.z); } else { v.position.copy(hops[2]); v.userData.pose(.05); }
      const da = T*.25; d.position.set(Math.cos(da)*22 - 4, -3.2, Math.sin(da)*10 + 6); d.rotation.y = -da; d.userData.anim(T);
      const lu = (Math.sin(T*.25)+1)/2; li.position.set(-24 + 30*lu, 3, 18 + 4*lu); li.userData.anim(T);
      const wy = 10 + (Math.sin(T*.3)+1)*7; w.position.set(34 + Math.cos(T*.2)*5, wy, Math.sin(T*.2)*5); w.rotation.y = -T*.2; w.userData.anim(T);
      L[0].p.copy(v.position).add(V3(0,5,0)); L[1].p.copy(d.position).add(V3(0,2.5,0)); L[2].p.copy(li.position).add(V3(0,3,0)); L[3].p.copy(w.position).add(V3(0,3,0));
    }};
};


// ======================================================================
// SOUND AND MUSIC
// ======================================================================
// A listener walks through every zone; three meters show what plays.
SC.sound_walk = () => {
  const s = base({R:110, seed:93, y0:-6, h:30, n:300});
  const SP = 26, vb = new VB();
  island(vb,0,0,0,11,(x,z,n) => n > .9 ? 'breath_moss' : C.es,1);
  island(vb,SP,0,0,11,C.es,2);
  island(vb,SP*2,0,0,11,(x,z,n) => n > .85 ? 'calcite' : C.es2,3);
  island(vb,SP*3,0,0,11,(x,z,n) => n > .8 ? 'worn_end_stone' : C.es,4);
  island(vb,SP*4,0,0,11,(x,z,n,d) => d < 2.9 ? null : (n > .9 ? C.sculk : C.es),5); wellAt(vb,SP*4,0,0);
  vb.build(s);
  for (const [x,z] of [[-5,-5],[4,-6],[-3,6]]) W.bigChorus(s,x,1,z,7);
  for (const [x,z] of [[SP*2-5,-5],[SP*2+5,-4]]){ const t = W.bigChorus(s,x,1,z,6); t.traverse(c => { if (c.isMesh){ c.material = c.material.clone(); c.material.color.set('#a8a0a8'); } }); }
  const cl = new TH.Group(); s.add(cl); cloudBoxes(cl, 40, 20, 12, '#d78fcf', .25, 3, 0); cl.position.x = SP*.5;
  const gz = W.grazerModel(); s.add(gz);
  for (let i=0;i<8;i++){ const a = i/8*Math.PI*2; for (let y=1;y<=8;y++) bx(s,SP + Math.cos(a)*7, y, Math.sin(a)*7, 1.2,1,1.2,C.obs); bx(s,SP + Math.cos(a)*7, 9.2, Math.sin(a)*7,.7,.7,.7,'#ff7ad9',{glow:1}); }
  const dr = W.dragonModel(); dr.scale.setScalar(.6); s.add(dr);
  const blo = [[-2,3],[2,-3]].map(([x,z]) => { const b = W.bloomObj(s,SP*2+x,.5,z); b.userData.set(0); return b; });
  const en = W.endermanModel('#161018','#c58cff'); en.scale.setScalar(.45); en.position.set(SP*3+6,.5,-6); s.add(en);
  const fs = [0,1,2].map(i => { const f = W.firstModel(); f.scale.setScalar(.45); f.position.set(SP*4 + Math.cos(i*2.1)*4.5,.5,Math.sin(i*2.1)*4.5); f.userData.r0 = -i*2.1 - Math.PI/2; s.add(f); return f; });
  // the Lattice: a black shell with constellations and the Eye; the Dead Lattice: a cold room
  const LX = SP*5 + 6, DX = SP*6 + 10;
  const shell = new TH.Mesh(new TH.SphereGeometry(13, 24, 16), new TH.MeshBasicMaterial({color:'#020104', side:TH.BackSide})); shell.position.set(LX,4,0); s.add(shell);
  const stars = []; const r = rng(4); for (let i=0;i<70;i++){ const a = r()*6.28, b = (r()-.3)*1.2; stars.push(bx(s, LX + Math.cos(a)*11*Math.cos(b), 4 + Math.sin(b)*11, Math.sin(a)*11*Math.cos(b), .18,.18,.18, i%9 ? '#cfc4ff' : '#5ff2d6', {glow:1})); }
  const eye = new TH.Group(); bx(eye,0,0,0,2.2,1,.2,'#c58cff',{glow:1}); bx(eye,0,0,.12,.8,.8,.1,'#2fd0b0',{glow:1}); bx(eye,0,0,.2,.2,.7,.05,'#020104',{glow:1}); eye.position.set(LX,11,-8); s.add(eye);
  const room = new TH.Mesh(new TH.BoxGeometry(8,6,8), texMat('v:deepslate_bricks', 8, 6, {side:TH.BackSide})); room.position.set(DX,3,0); s.add(room); bx(s,DX,.1,0,8,.2,8,'polished_deepslate');
  bx(s,DX,2,-3.9,1.6,2.6,.1,'dead_portal',{op:.8});
  const pl = person(); pl.scale.setScalar(.75); s.add(pl); const pop = burst(s,'#c58cff');
  // meters
  const MC = ['#ffd27a','#5ff2d6','#c58cff'], meters = MC.map((c,k) => Array.from({length:6}, (_,i) => { const m = bx(s,0,0,0,.18,1,.18,c,{glow:1}); return m; }));
  const zones = [
    ['Living domain', 'Domain theme, rare: every 10 to 30 minutes', .55, 'Low breath wind (a slowed soul sand valley loop)', .6, 'Wingbeats and chains far off', .35],
    ['The Roost', 'None while the dragon rests; its own track in the fight', 0, 'The domain’s wind', .6, 'Wingbeats and chains far off', .45],
    ['Cleared domain', 'Silence (the music timer keeps running)', 0, 'The low wind stays', .4, 'Quieted: no wingbeats, no chains', 0],
    ['The Wastes', 'Sparse piano, very rare: every 20 to 40 minutes', .3, 'Near silence', .05, 'Something calls, far away', .15],
    ['First village', 'Silence', 0, 'Near silence', .1, 'Wingbeats far off', .15],
    ['The Lattice', 'Nothing', 0, 'Nothing at all', 0, 'Only travel: a lock, a hum that rises with speed, the crouch chime', .5],
    ['The Dead Lattice', 'Nothing', 0, 'Nothing', 0, 'One cold tone as you arrive', .2]];
  const ZX = [0,SP,SP*2,SP*3,SP*4,LX,DX];
  const hud = {hud:true, t:''}, L = [{t:'Music',p:V3()},{t:'Ambient bed',p:V3()},{t:'One-shots',p:V3()},{t:'',p:V3(),hide:true}];
  const seg7 = 9.5, dur = seg7*7 + 2;
  return {scene:s, cam:{fov:50}, labels:[hud, ...L],
    film:{dur, steps:[[0,'Walk a listener through the End. Gold is music, teal the ambient bed, violet the one-shot sounds on top.'],[2,'A living domain: low wind, distant wingbeats and chains, and now and then the domain theme, low strings over the vanilla End drone.'],[seg7+1,'The Roost: no music while the dragon rests. When its bar goes up, the fight has its own track.'],[seg7*2+1,'A cleared domain goes quiet. The wind stays, so a dead grove still sounds like a place, just an emptier one.'],[seg7*3+1,'The Wastes: no bed at all, a far call about every 80 seconds, and very rarely a sparse piano.'],[seg7*4+1,'A First well in the First Margin: no music, a low crimson-forest bed at half pitch, and far wingbeats and sculk now and then.'],[seg7*5+1,'The Lattice, crossed on a Sealed First Liquid: nothing at all, no ambient, no music, no footsteps. Only the travel cues.'],[seg7*6+1,'The Dead Lattice: a single cold tone as you arrive, barely there.']],
      cam(t){ const z = Math.min(6, Math.floor(t/seg7)), u = (t - z*seg7)/seg7, x = ZX[z] - 4 + u*8; return {p:V3(x - 6, 8, 15), t:V3(x, 3.5, 0)}; }},
    update(T){ const t = this.ft, z = Math.min(6, Math.floor(t/seg7)), u = (t - z*seg7)/seg7, Z = zones[z];
      const x = ZX[z] - 4 + u*8, inside = z >= 5; pl.position.set(x, inside ? (z === 5 ? 4 : .2) : .5, 2); pl.rotation.y = Math.PI/2; pl.userData.walk(T, z < 5 || z === 6);
      showBurst(pop, V3(ZX[z]-4, 1.5, 2), z >= 5 ? u*seg7/.7 : -1);
      const fight = z === 1 && u > .5, lv = [z === 1 ? (fight ? .95 : 0) : Z[2], Z[4], Z[6]];
      if (z === 5) lv[2] = .2 + .6*Math.abs(Math.sin(T*.8));
      meters.forEach((bars,k) => bars.forEach((m,i) => { const h = .05 + lv[k]*(1.2 + Math.sin(T*(3+k) + i*1.3)*.6 + Math.sin(T*7.1 + i*2.7)*.4)*(k === 0 && lv[0] > 0 ? 1 : 1);
        m.scale.y = Math.max(.05, h); m.position.set(x - 2.4 + k*2.2 + i*.28, pl.position.y + 3.2 + m.scale.y/2, 2); }));
      L.slice(0,3).forEach((l,k) => l.p.set(x - 1.7 + k*2.2, pl.position.y + 3.05, 2));
      hud.t = `${Z[0]} · music: ${z === 1 ? (fight ? 'the fight track' : 'none, it rests') : Z[1]}`;
      L[3].hide = false; L[3].t = (Z[6] > 0 ? '♪ ' : '') + Z[5]; L[3].p.set(x + 1, pl.position.y + 6.4, 2);
      // life in the zones
      gz.position.set(Math.cos(T*.3)*7, 11, Math.sin(T*.3)*7); gz.rotation.y = -T*.3; gz.userData.anim(T);
      if (z === 1 && fight){ const a = T*.7; dr.position.set(SP + Math.cos(a)*9, 13, Math.sin(a)*9); dr.lookAt(SP + Math.cos(a+.2)*9, 13, Math.sin(a+.2)*9); dr.userData.anim(T); } else { dr.position.set(SP, 1.5, -2); dr.rotation.set(0,1,0); }
      en.userData.anim(T); fs.forEach(f => f.userData.anim(T)); eye.scale.y = (T % 5) < .15 ? .1 : 1; cl.rotation.y = T*.01;
    }};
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
    film:{dur:24, steps:[[0,'A goat horn blown in the End comes back twice through the void. Slowed four times here.'],[1,'The call, as in the Overworld.'],[base0+d1,'14 ticks later, the first echo: the same horn at pitch 0.8 and half the volume, with a faint amethyst ring under it.'],[base0+d1*2,'14 ticks after that, the second: pitch 0.65, a quarter of the volume.'],[9.5,'The echoes sound where the horn was blown, not where you are when they come back.'],[13,'In the Overworld the same horn has no echo.'],[19,'Both the echo and its delay are config values: sound.hornEcho and sound.hornEchoDelay.']],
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

// Signature sounds, each with its subtitle.
SC.sound_sig = () => {
  const s = base({R:26, seed:97, y0:-2, h:22});
  const vb = new VB(); island(vb,0,0,0,12,C.es,97); vb.build(s);
  const RS = (g, col, n=3) => Array.from({length:n}, () => ring(g, col));
  const play = (rs, p, t0, t, R=6, sp=.3, d=1.6, op=.9) => rs.forEach((m,i) => showRing(m, p, (t - t0 - i*sp)/d, R, op));
  const sub = (L, i, txt, p) => lab(L, i, '♪ ' + txt, p);
  const defs = {
    post:{name:'Chain Post', build(g){ this.p = W.postModel(); this.p.scale.setScalar(1.4); this.p.position.set(-3,.5,0); g.add(this.p); this.gl = W.glider(); g.add(this.gl); this.ch = [0,1,2].map(() => line(g,'#6a6a78')); this.r = RS(g,'#c9c9d4'); this.cl = new TH.Group(); g.add(this.cl); cloudBoxes(this.cl, 30, 14, 11, '#d78fcf', .22, 6); },
      film:{dur:12, steps:[[0,'Fly under the breath layer near a Chain Post and its chains whip out.'],[3,'The sound is a chain breaking, pitched down to half: a falling drag.'],[7,'Every sound in the mod has a subtitle, as vanilla’s do.']],
        cam:t => ({p:V3(8,7,14), t:V3(0,4,0)})},
      upd(t,T,L){ const d = defs.post; d.p.userData.anim(T); const gp = t < 3 ? V3(8 - t*2, 7, 2) : V3(2 - (t-3)*.5, Math.max(1.2, 7 - (t-3)*2.4), 2); d.gl.position.copy(gp); d.gl.rotation.set(t > 3 ? .4 : 0, -Math.PI/2, 0);
        d.ch.forEach((c,i) => { c.visible = t > 3; c.set(V3(-3,3.8,0).add(V3(0,i*.2,0)), gp); });
        play(d.r, V3(-3,3.5,0), 3, t, 7); if (t > 3 && t < 9) sub(L,0,'Chains drag a flier down', V3(-3,6.5,0)); else L[0].hide = true; lab(L,1,'Chain Post', -3,1,2);
      }},
    links:{name:'Links lighting', build(g){ this.ps = Array.from({length:6}, (_,i) => { const a = i/6*Math.PI*2; const p = pane(g, Math.cos(a)*8, 2, Math.sin(a)*8, 1.3, 1.3, '#2a1a3a', C.pur, -a + Math.PI/2); p.userData.pane.material = p.userData.pane.material.clone(); return p; });
        this.r = this.ps.map(() => RS(g,'#ffd27a',2)); this.c = this.ps.map(() => RS(g,'#c58cff',1)); },
      film:{dur:12, steps:[[0,'The dragon dies, and every Rift Gate link on the Eyrie snaps its chains.'],[2,'One by one, in sequence across the island: a chain breaking at pitch 0.8.'],[8,'And each frame lights.']],
        cam:t => ({p:V3(0,14,16), t:V3(0,1,0)})},
      upd(t,T,L){ const d = defs.links; d.ps.forEach((p,i) => { const t0 = 2 + i*.9; p.userData.pane.material.color.set(t > t0 + .3 ? '#b77dff' : '#2a1a3a'); play(d.r[i], p.position, t0, t, 4, .25, 1.2); play(d.c[i], p.position, t0 + .2, t, 3, .3, 1, .6); });
        const k = Math.min(5, Math.max(0, Math.floor((t-2)/.9))); if (t > 2) sub(L,0,'Rift Gate chains fall away', d.ps[k].position.clone().add(V3(0,2.4,0))); else L[0].hide = true;
      }},
    rift:{name:'Rift Gate travel', build(g){ this.a = pane(g,-6,2,0,1.3,1.3,'#b77dff',C.pur,Math.PI/2); this.b = pane(g,7,2,-3,1.3,1.3,'#b77dff',C.pur,-Math.PI/2); this.pl = person(); this.pl.scale.setScalar(.75); g.add(this.pl); this.pe = itemModel('pearl',.05); g.add(this.pe);
        this.ra = RS(g,'#c58cff'); this.rb = RS(g,'#e8d8ff'); },
      film:{dur:10, steps:[[0,'Throw an Ender Pearl into a Rift Gate: the pearl’s throw, pulled down to 0.6, is the gate taking hold.'],[4,'At the other end a beacon’s activation, pitched up to 1.6: you have arrived.']],
        cam:t => ({p:V3(0,8,14), t:V3(0,2,-1)})},
      upd(t,T,L){ const d = defs.rift, gone = t > 3.4; d.pl.position.copy(gone ? V3(5.6,.5,-3) : V3(-3,.5,0)); d.pl.rotation.y = gone ? -Math.PI/2 : -Math.PI/2; d.pl.userData.walk(T,false);
        const u = (t-1.5)/1.2; d.pe.visible = u > 0 && u < 1; d.pe.position.copy(arc(V3(-3,2,0), V3(-6,2,0), 1, Math.max(0,u)));
        play(d.ra, V3(-6,2,0), 2.7, t, 4); play(d.rb, V3(7,2,-3), 3.5, t, 5);
        if (t > 2.7 && t < 5) sub(L,0,'Rift Gate pulls', V3(-6,4.4,0)); else L[0].hide = true; if (t > 3.5) sub(L,1,'Rift Gate thrums', V3(7,4.4,-3)); else L[1].hide = true;
      }},
    well:{name:'Offerings', build(g){ const w = new VB(); wellAt(w,0,1,0); w.build(g);
        this.pl = person(); this.pl.scale.setScalar(.75); this.pl.position.set(0,.5,5); this.pl.rotation.y = Math.PI; g.add(this.pl); this.a = itemModel('bleached-fan',.05); this.b = itemModel('coral-fan',.05); g.add(this.a); g.add(this.b);
        this.ra = RS(g,'#5ff2d6'); this.rb = RS(g,'#ffd27a'); this.fs = [0,1].map(i => { const f = W.firstModel(); f.scale.setScalar(.45); f.position.set(i ? 4 : -4,.5,-2); f.userData.r0 = i ? -1 : 1; g.add(f); return f; }); },
      film:{dur:14, steps:[[0,'Throw an offering into a Void Well. Bleached coral is welcome.'],[3,'Accepted: a deep swallow, a bubble column pulled down to half pitch.'],[7,'Living coral makes the First recoil.'],[9.5,'Refused: a soft surfacing pop, and the offering comes back up.']],
        cam:t => ({p:V3(5,7,11), t:V3(0,1.5,0)})},
      upd(t,T,L){ const d = defs.well; d.fs.forEach((f,i) => { f.userData.anim(T); f.position.x = (i ? 4 : -4) + (t > 7.5 && t < 11 ? (i ? 1 : -1)*seg(t,7.5,8.5)*1.5 : 0); });
        const ua = (t-1)/1.4; d.a.visible = ua > 0 && t < 3.2; d.a.position.copy(t < 2.4 ? arc(V3(0,2,4.6), V3(0,1.3,0), 2, Math.max(0,ua)) : V3(0, 1.3 - (t-2.4)*1.2, 0));
        const ub = (t-6)/1.4; d.b.visible = ub > 0; d.b.position.copy(t < 7.4 ? arc(V3(0,2,4.6), V3(0,1.3,0), 2, Math.max(0,ub)) : t < 9.5 ? V3(0,1.1,0) : arc(V3(0,1.3,0), V3(1.5,.9,2.5), 2.5, Math.min(1,(t-9.5)/1)));
        play(d.ra, V3(0,1.5,0), 2.4, t, 3); play(d.rb, V3(0,1.5,0), 9.5, t, 3);
        if (t > 2.4 && t < 6) sub(L,0,'Well swallows an offering', V3(0,3.4,0)); else if (t > 9.5) sub(L,0,'Offering surfaces', V3(0,3.4,0)); else L[0].hide = true;
      }},
    heart:{name:'Well Heart', build(g){ this.h = W.wellHeartModel(); this.h.scale.setScalar(1.5); this.h.position.set(0,1,0); g.add(this.h); this.pl = person(); this.pl.scale.setScalar(.75); g.add(this.pl); this.b = burst(g,'#c58cff');
        this.r = RS(g,'#0b0716',4); this.r.forEach(m => { m.material.blending = TH.NormalBlending; m.material.color.set('#1a0a2e'); }); this.r2 = RS(g,'#5ff2d6',2); this.fs = [0,1,2].map(i => { const f = own(W.firstModel()); f.scale.setScalar(.45); f.position.set(Math.cos(i*2.1)*6,.5,Math.sin(i*2.1)*6); g.add(f); return f; }); },
      film:{dur:14, steps:[[0,'Strike a Well Heart and it answers.'],[3,'A sculk shrieker’s shriek, pulled down to 0.6: a muffled, warden-like pulse.'],[6,'Darkness falls on you, you are phased away, and the village is gone for a day.']],
        cam:t => ({p:V3(9,8,12), t:V3(0,1.5,0)})},
      upd(t,T,L){ const d = defs.heart; d.h.userData.anim(T*(t > 3 ? 3 : 1)); const away = t > 6;
        d.pl.position.copy(away ? V3(14,.5,10) : V3(1.6,.5,2)); d.pl.rotation.y = -2.5; showBurst(d.b, V3(1.6,1.5,2), (t-6)/.7);
        play(d.r, V3(0,1.2,0), 3, t, 14, .35, 2.2, .7); play(d.r2, V3(0,1.2,0), 3.1, t, 10, .5, 2, .4);
        d.fs.forEach(f => { f.userData.anim(T); fade(f, 1 - seg(t,7,9)); });
        if (t > 3) sub(L,0,'Well Heart pulses', V3(0,4,0)); else L[0].hide = true; lab(L,1,'Well Heart',0,2.6,0);
      }},
    tether:{name:'Recall', build(g){ this.a = pane(g,-5,2,0,1.3,1.3,'#b77dff',C.pur,Math.PI/2); this.t = itemModel('tether',.06); this.sv = itemModel('severed-tether',.06); g.add(this.t); g.add(this.sv); this.ra = RS(g,'#c58cff'); this.rb = RS(g,'#8a8296',2); this.pl = person(); this.pl.scale.setScalar(.75); this.pl.position.set(-3,.5,1.5); this.pl.rotation.y = -Math.PI/2; g.add(this.pl); },
      film:{dur:12, steps:[[0,'Sneak and use an Anchor whose partner is not placed: a fresh Tether is called home.'],[2,'A fishing bobber’s retrieve, pitched to 0.7: a sharp reel-in snap at the Anchor.'],[6,'Far away, the old Tether goes dull: a lodestone tapped at 0.6. It is a Severed Tether now, inert.']],
        cam:t => ({p:V3(2,6,12), t:V3(1,2,0)})},
      upd(t,T,L){ const d = defs.tether; d.pl.scale.y = t > 1.5 && t < 2.5 ? .65 : .75; d.t.visible = t > 2; d.t.position.set(-5, 2.6 + Math.min(1,(t-2))*.8, .8); d.t.rotation.y = T;
        d.sv.position.set(7, 1 + Math.sin(T*2)*.1, -2); d.sv.rotation.y = T*.3;
        play(d.ra, V3(-5,2,0), 2, t, 5); play(d.rb, V3(7,1.2,-2), 6, t, 3, .4, 1.8, .6);
        if (t > 2 && t < 6) sub(L,0,'Tether reels in', V3(-5,4.6,0)); else L[0].hide = true; if (t > 6) sub(L,1,'Tether goes dull', V3(7,3,-2)); else L[1].hide = true;
      }}
  };
  return pickScene(s, defs, 'post', 3);
};

// ======================================================================
// NAMING AND COMPATIBILITY
// ======================================================================
SC.naming_names = () => {
  const s = base({R:60, seed:81, y0:-4, h:24});
  const G = (i) => { const g = new TH.Group(); g.position.set(i*12, 0, 0); s.add(g); return g; };
  const objs = [];
  { const g = G(0), vb = new VB(); island(vb,0,0,0,4,C.es,1); vb.build(g); for (let y=1;y<=6;y++) bx(g,0,y,0,1,1,1,C.obs); bx(g,0,7,0,.7,.7,.7,'#ff7ad9',{glow:1}); objs.push(g); }
  { const g = G(1); pane(g,-1.5,2,0,1.3,1.3,'#b77dff',C.pur); const t = itemModel('tether',.07); t.position.set(2,2.2,0); g.add(t); g.userData.spin = t; objs.push(g); }
  { const g = G(2), vb = new VB(); for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++){ vb.add(x,0,z,C.grass); if (Math.max(Math.abs(x),Math.abs(z))===3 && hn(x,z,1)>.3) vb.add(x,1,z,C.brick); } vb.build(g); const k = W.keeperModel(); k.scale.setScalar(.6); k.position.y = .5; g.add(k); g.userData.anim = k; objs.push(g); }
  { const g = G(3); const c = itemModel('chart',.18); c.position.y = 2.5; g.add(c); g.userData.spin = c; objs.push(g); }
  { const g = G(4); bx(g,0,0,0,5,.5,5,'polished_void_slate'); for (let y=0;y<5;y++) for (const x of [-2,2]) bx(g,x,y+.75,0,1,1,1,'void_slate_bricks'); bx(g,0,5.25,0,5,1,1,'void_slate_bricks'); for (let i=0;i<7;i++) bx(g,Math.cos(i)*1.2,3 + Math.sin(i*1.7)*1.2,0,.18,.18,.18,'#5ff2d6',{glow:1}); objs.push(g); }
  { const g = G(5); const r = new TH.Mesh(new TH.BoxGeometry(5,5,5), texMat('v:deepslate_bricks', 5, 5, {transparent:true, opacity:.5, side:TH.BackSide})); r.position.y = 2.5; g.add(r); bx(g,0,.1,0,5,.2,5,'polished_deepslate'); bx(g,0,2,-2.4,1.4,2.4,.1,'dead_portal',{op:.8}); objs.push(g); }
  { const g = G(6); const d = W.dragonModel(); d.scale.setScalar(.7); d.position.y = 4; g.add(d); g.userData.anim = d; objs.push(g); }
  { const g = G(7); const bs = []; for (let i=0;i<5;i++){ const m = new TH.Mesh(new TH.SphereGeometry(.8 + i*.2, 12, 8), new TH.MeshLambertMaterial({color:'#b9a3d9', transparent:true, opacity:.7})); m.position.set((i-2)*1.4, 2 + (i%2)*1.5, 0); g.add(m); bs.push(m); } g.userData.balloons = bs; objs.push(g); }
  const names = [['Dragon Roost','The Eyrie'],['Phase Links','Rift Gate · Anchor and Tether'],['Rift Outposts','Threshold Strongholds'],['Dragon Roost Map','Cluster Chart'],['First Hub','Lattice Gate, then cut'],['Dead First Space','The Dead Lattice'],['Cluster dragon','The Eyrie Dragon'],['Balloon Fields, Still Reaches','Cut']];
  const L = names.map((n,i) => ({t:'',p:V3(i*12, 9, 0)}));
  return {scene:s, cam:{fov:46}, labels:L,
    film:{dur:40, steps:[[0,'Every name is final. Each one was something else first.'],[3,'The dragon’s island was a Roost; now the Roost is only the inner zone around the perch, and the island is the Eyrie.'],[8,'Phase Links became the Rift Gate: “rift” fits a door torn between places, and the Tether names the bound pair.'],[13,'The satellites were Rift Outposts, then Threshold Ruins, and since 1.0.0 Threshold Strongholds: they pair with their guard, the Threshold Keeper. The map says what it maps.'],[19,'“The First” is kept for the race. Their things are named for what they are, since “First” as a modifier reads badly in compounds. The Lattice Gate kept its name until it was cut on Dec 19; its stones are the arrival court now.'],[27,'Every cluster has its own dragon, so it is named for where it lives.'],[32,'And one name went with the thing it named: the floating-forms biome had nothing to do, so it was cut.']],
      cam:t => ({p:V3(Math.max(0, Math.min(84, (t-1)*2.4)) - 4, 8, 16), t:V3(Math.max(0, Math.min(84, (t-1)*2.4)), 3, 0)})},
    update(T){ const t = this.ft;
      objs.forEach((g,i) => { if (g.userData.spin) g.userData.spin.rotation.y = T; if (g.userData.anim) g.userData.anim.userData.anim(T); if (g.userData.balloons) g.userData.balloons.forEach((b,k) => { b.position.y = 2 + (k%2)*1.5 + Math.sin(T+k)*.3; b.material.opacity = .7*(1 - seg(t,34,37)); }); });
      names.forEach(([a,b],i) => { const flip = 2.6 + i*4.6; L[i].t = t < flip ? 'was: ' + a : b; });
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
// HOW IT WAS BUILT
// ======================================================================
// PR 144, the second playtest's fixes, in four short films.
SC.build_fixes = () => {
  const s = base({R:34, seed:85, y0:-2, h:24});
  const defs = {
    blooms:{name:'Breathbloom power', build(g){ const vb = new VB(); for (let x=-2;x<=26;x++) for (let z=-3;z<=3;z++) vb.add(x,0,z, x > 22 ? C.es2 : (hn(x,z,2) > .8 ? 'breath_moss' : C.es)); vb.build(g);
        this.b = Array.from({length:8}, (_,i) => W.bloomObj(g, i*3, .5, 0)); this.e = bx(g,-1,15,0,.1,30,.1,'#ff7ad9',{glow:1,op:.6}); this.edge = bx(g,22.5,3,0,.1,6,7,'#c58cff',{op:.15,glow:1}); this.moon = bx(g,10,14,-8,2,2,.3,'#f4f0dc',{glow:1}); },
      film:{dur:14, steps:[[0,'Before PR 144 a Breathbloom opened near the dragon. Now its power comes from where it stands in the living domain.'],[3,'15 at the domain’s centre, falling to 1 at its edge, and 0 outside. A comparator reads it, so a row of blooms points to the Eyrie.'],[9,'A high Breath Tide at full moon adds up to 2, never past 15.']],
        cam:t => ({p:V3(11,8,16), t:V3(11,1,0)})},
      upd(t,T,L){ const d = defs.blooms, tide = t > 9 ? Math.round(2*seg(t,9,10.5)) : 0; d.moon.visible = t > 9;
        d.b.forEach((b,i) => { const p = i === 7 ? 0 : Math.max(1, Math.round(15 - i*14/6)); const q = p ? Math.min(15, p + tide) : 0; b.userData.set(p ? .3 + .7*q/15 : 0); b.userData.p = q; });
        for (let i=0;i<4;i++) lab(L,i, `Power ${d.b[i*2+1].userData.p}`, (i*2+1)*3, 2.2, 0);
      }},
    orbs:{name:'Grazer orbs', build(g){ const vb = new VB(); island(vb,0,0,0,9,C.es,4); vb.build(g); this.g = W.grazerModel(); this.g.scale.setScalar(1.4); g.add(this.g);
        this.o = [0,1,2].map(() => { const m = new TH.Mesh(new TH.SphereGeometry(.5,12,8), new TH.MeshBasicMaterial({color:'#ff9ae6', transparent:true, opacity:.85})); g.add(m); return m; }); this.tl = [0,1,2].map(() => line(g,'#d9c8f0'));
        this.pl = person(); this.pl.scale.setScalar(.75); g.add(this.pl); this.bb = [0,1].map(() => burst(g,'#ff9ae6')); this.bulb = [0,1].map(() => itemModel('breath',.05)); this.bulb.forEach(m => g.add(m)); },
      film:{dur:20, steps:[[0,'A Breath Grazer trails three orbs of gathered breath on tethers.'],[3,'A player’s hit pops one. In PR 144 it dropped a Breath Bulb; since PR 156 it drops Breath Gel, and the Bulb is gone.'],[8,'The orb grows back in time: a stump that swells over the last fifth of its regrow time, and only where the Grazer is fed.'],[12,'With two gone it flees. Its last orb is never taken, so harvesting does not kill it.']],
        cam:t => ({p:V3(8,7,12), t:V3(0,4,0)})},
      upd(t,T,L){ const d = defs.orbs, flee = t > 12; const gp = V3(flee ? (t-12)*1.5 : 0, 4.5 + Math.sin(T)*.2, flee ? -(t-12) : 0); d.g.position.copy(gp); d.g.rotation.y = flee ? 2.2 : .3; d.g.userData.anim(T*(flee?2:1));
        const pops = [3, 11];
        d.o.forEach((m,i) => { const tail = gp.clone().add(V3((i-1)*1.3, -1.6 - (i===1 ? .8 : 0), -2.2)); m.position.copy(tail); let sc = 1;
          if (i < 2 && t > pops[i]){ const k = (t - pops[i])/(i === 0 ? 6 : 99); sc = k < .8 ? .25 : .25 + .75*seg(k,.8,1); }
          m.scale.setScalar(sc); d.tl[i].set(gp.clone().add(V3(0,-.4,-1.2)), tail); });
        d.bb.forEach((b,i) => showBurst(b, d.o[i].position, (t - pops[i])/.5));
        d.bulb.forEach((b,i) => { b.visible = t > pops[i] + .3; b.position.set(d.o[i].position.x, Math.max(.9, d.o[i].position.y - (t - pops[i] - .3)*6), d.o[i].position.z); b.rotation.y = T; });
        d.pl.position.set(0,.5,3.5); d.pl.rotation.y = Math.PI;
        lab(L,0, flee ? 'Two gone: it flees' : `Orbs: ${t > 11 ? 1 : t > 3 && t < 9 ? 2 : 3} / 3`, gp.clone().add(V3(0,2.4,0))); if (t > 3) lab(L,1,'Breath Gel (a Bulb in PR 144)', d.bulb[0].position.clone().add(V3(0,1,0))); else L[1].hide = true;
      }},
    lush:{name:'A lush domain', build(g){ const vb = new VB(), fl = new VB(), r = rng(3);
        for (let x=-20;x<=20;x++) for (let z=-20;z<=20;z++){ const q = Math.hypot(x,z); if (q > 20 + hn(x,z,1)*2) continue; vb.add(x,0,z, C.es); const lush = q < 15 ? 1 - .65*q/15 : 0; if (r() < lush*.5) vb.add(x,1,z, r() < .7 ? 'breath_moss_carpet' : 'grove_sprout'); else if (r() < lush*.15) vb.add(x,1,z,C.chorus); }
        vb.build(g);
        this.dome = new TH.Mesh(new TH.SphereGeometry(15, 32, 12, 0, Math.PI*2, 0, Math.PI/2), new TH.MeshBasicMaterial({color:'#c58cff', transparent:true, opacity:.06, side:TH.DoubleSide, depthWrite:false})); g.add(this.dome); },
      film:{dur:12, steps:[[0,'A living domain is now lush toward its Eyrie: lushness 1 at the centre, 0.35 at the edge, and nothing outside.'],[4,'Two new floor blocks carpet it as thick as the lushness allows: Breath Moss, faintly glowing, and Grove Sprout, a small chorus shoot.'],[8,'The Grove’s chorus stops at the domain’s edge, and so does the First Margin’s.']],
        cam:t => ({p:V3(Math.cos(t*.15)*30, 18, Math.sin(t*.15)*30), t:V3(0,0,0)})},
      upd(t,T,L){ lab(L,0,'Centre: lushness 1',0,3,0); lab(L,1,'Edge: 0.35',13,2,0); lab(L,2,'Outside: none',19,2,0); }},
    leap:{name:'Drifter leap', build(g){ voidSea(g, -.2); const vb = new VB(); island(vb,16,1,0,6,C.es,5); vb.build(g); this.d = W.drifterModel(); g.add(this.d); this.r = rider(g); this.sf = Array.from({length:6}, () => bx(g,0,0,0,.12,.12,.12,'#f0e8ff',{glow:1})); },
      film:{dur:12, steps:[[0,'A ridden Void Drifter charges its leap from the tears.'],[3,'A full leap covers 13 blocks and throws the rider ashore.'],[6,'The rider now gets 60 ticks of slow falling rather than 30, so the landing cannot hurt.']],
        cam:t => ({p:V3(6,8,16), t:V3(8,2,0)})},
      upd(t,T,L){ const d = defs.leap, a = V3(0,.2,0), b = V3(13,.2,0); const p = t < 3 ? a : t < 4.4 ? arc(a,b,5,(t-3)/1.4) : t < 6 ? arc(b, a.clone().add(V3(8,0,0)), 1, (t-4.4)/1.6) : V3(8,.2,0);
        d.d.position.copy(p); d.d.rotation.y = Math.PI/2; d.d.userData.anim(T);
        const rp = t < 4.4 ? p.clone().add(V3(0,.6,0)) : V3(13 + Math.min(1,(t-4.4)/2)*2, 1.5 + Math.max(0, 3 - (t-4.4)*1.2), 0); d.r.position.copy(rp); d.r.rotation.y = Math.PI/2;
        d.sf.forEach((m,i) => { m.visible = t > 4.4 && t < 7.4; m.position.copy(rp).add(V3(Math.sin(T*3+i)*.6, 1 + ((T + i*.3) % 1)*1.5, Math.cos(T*3+i)*.6)); });
        lab(L,0, t < 3 ? 'Charging' : t < 4.4 ? '13 blocks' : t < 7.4 ? 'Slow falling, 60 ticks' : 'Ashore', rp.clone().add(V3(0,2,0)));
      }}
  };
  return pickScene(s, defs, 'blooms', 4);
};

// Pull requests over time: the milestones, then every merge from PR 92 to 144.
SC.build_timeline = () => {
  const s = new TH.Scene(); lights(s,.85,.8); s.background = W.skyBg('#1c1030','#07050d');
  const PR = [[33.1,92,'Sky spread fix and Spyglass Improvements hotkey'],[33.6,93,'End Cities at the domain edge; Domain Cities in amethyst'],[33.8,94,'Design book: overnight refresh (PRs 90-93, writeup…'],[34.0,95,'The Brewer moves to the cities; the Ingestor'],[34.3,96,'Overcharge at spent Void Altars; Homing and Pinning'],[34.7,97,'Ender chest Relay panel; the Relay keeps items, not stacks'],[35.0,98,'Seeped Sculk: First Liquid feeds the XP Altars'],[35.3,99,'Guarded Vaults in Domain Cities'],[35.9,100,'Gravity: Drift Crystals, Potions of Drifting and…'],[36.4,101,'Void-tear sea: an alien sea floor and amethyst-topped…'],[36.7,102,'Eyrie: a full-size exit portal around the perch post,…'],[37.1,103,'The Eyrie’s perch stands on a generated hill'],[37.3,104,'Design book: PRs 95-102 marked built'],[37.7,105,'First villages: well court, role places, Wayfinder…'],[38.0,106,'Creative tab; JEI and REI information pages; Shelf…'],[38.4,107,'Decaying Cities keep their shulkers: cracked shells or…'],[38.7,108,'Void Drifter: ridden like a horse, with sprint, a…'],[39.1,109,'The Lith: living-island ferries between Wastes islands,…'],[39.4,110,'Design book: PRs 103-108 built, compat committed, full…'],[40.2,112,'Tear Frog and Tear Cube: the void-tear pool pair, with…'],[40.6,113,'Drifters follow a Lith’s shadow along its lane'],[41.4,114,'Chorus trees with amethyst cores, the Chorus Pith wood…'],[42.4,115,'EMI: information pages, per-kind Void Enchantments and…'],[42.9,116,'Chorus Crawler hives; End caves, the Seam Crawler and…'],[43.2,117,'The First take roles: Wellkeeper, Mender, Gatherer,…'],[43.2,120,'Aileron: the Dragonwing Elytra is an elytra to it, and…'],[43.6,131,'The Mender mends a Broken Rift Gate for a bottle of…'],[43.8,137,'Speed up CI: one run per commit, parallel smoke shards,…'],[43.9,121,'Final GeckoLib models: Brewer, Ingestor, Tear Frog,…'],[43.9,124,'Lattice Gates stand inside First villages'],[44.0,133,'The Wayfinder walks you to the nearest Lattice Gate for…'],[44.0,136,'Compat: Curios/Accessories, Farmer’s Delight, Create,…'],[44.0,123,'Polish: sounds and music, Jade and info pages, balance…'],[44.0,134,'The Gatherer carries stray XP to the well'],[44.1,135,'Well offerings: bleached coral is welcome, living coral…'],[44.1,128,'Eyrie Dragon flight and rounds, Wyrm eggs, Shellless in…'],[44.5,127,'Rough terrain in the Wastes: sheared islands, stepped…'],[44.5,132,'The dome: a faint shimmering wall marks a living…'],[44.6,118,'Breathbloom: opens near the dragon, comparator alarm,…'],[44.6,122,'Domain Coral fans, living and bleached, floor and wall;…'],[44.7,125,'Sculk veins recede inside a resummoned domain, one face…'],[44.7,130,'Top vault in each Domain City’s fat tower, with a…'],[44.8,119,'Void Kelp Forest: climbable tendrils, Tendril Pods,…'],[44.8,126,'Crystal Shelf: Shelf Crystal Buds and Suspended End Stone'],[44.9,129,'Decaying Cities: First architecture grown over the purpur'],[45.6,138,'Client tour opens its world on a fresh machine'],[45.9,139,'Big spires built into the Wastes islands’ terrain'],[47.9,140,'First roles get their own looks; final Void Mote and…'],[48.0,141,'Plan: Rowen’s verdicts on the maybes'],[49.5,142,'Plan: the Vaulter becomes the Looper'],[50.8,143,'Design book overhaul: match the mod as built'],[51.6,144,'Playtest fixes: nests, Grazer orbs, Drifter leap, void…']];
  const X = h => (h - 26)*1.6, Y = n => n*.11;
  bx(s,X(26) + (X(56)-X(26))/2 - 6, -.1, 0, X(56)-X(26) + 12, .2, 2,'#3a2a50');
  for (const h of [24,48]) bx(s,X(h),2,0,.06,4.4,.06,'#6a5a80');
  const ms = ['M0','M1','M2','M3','M4','M5','M6'].map((m,i) => { const n = 13*(i+1); const b = bx(s,X(26) - 10 + i*1.3, Y(n)/2, 0, 1.1, Y(n), 1.1, ['#4a7fd0','#3fae8f','#b77dff','#e07cf5','#a77ba7','#2fa38f','#5f9a45'][i]); b.userData.h = Y(n); return b; });
  const cols = PR.map(([h,n]) => { const c = bx(s, X(h), 0, 0, .28, 1, .28, n === 144 ? '#ffd27a' : '#5ff2d6', {glow:1}); c.userData = {h, n, H:Y(n)}; c.visible = false; return c; });
  const msL = ['M0','M1','M2','M3','M4','M5','M6'].map((m,i) => ({t:m, p:V3(X(26) - 10 + i*1.3, Y(13*(i+1)) + .6, 0)}));
  const hud = {hud:true, t:''}, L = [{t:'PRs 1–91: M0 to M6, then the first playtest', p:V3(X(26)-6, 12.4, 0)},{t:'',p:V3(),hide:true},{t:'Dec 15 (UTC)',p:V3(X(24),4.8,0)},{t:'Dec 16 (UTC)',p:V3(X(48),4.8,0)}];
  const t0 = 8, t1 = 38, h0 = 33, h1 = 51.7;
  return {scene:s, cam:{fov:46}, labels:[hud, ...L, ...msL],
    film:{dur:44, steps:[[0,'The plan was built in order, M0 to M6, each milestone testable on its own. About ninety pull requests in the first stretch.'],[8,'From PR 92 on, every merge is drawn where it landed in time, its height the PR number.'],[16,'Dec 15 brought cities and gear, the living End, the First’s roles, final models, polish and every integration.'],[30,'Then the design book overhaul (PR 143) and Rowen’s verdicts on the maybes.'],[36,'PR 144, merged in the early hours of Dec 16 (UTC), built the second playtest’s fixes.']],
      cam(t){ const h = t < t0 ? 26 : h0 + (h1-h0)*seg(t,t0,t1); const x = X(h); return {p:V3(t < t0 ? X(26)-6 : x - 6, 8, 22), t:V3(t < t0 ? X(26)-6 : x - 4, 5, 0)}; }},
    update(T){ const t = this.ft, nowH = t < t0 ? 0 : h0 + (h1-h0)*seg(t,t0,t1);
      ms.forEach((b,i) => { const k = seg(t, i*.9, i*.9 + .8); b.scale.y = Math.max(.001, b.userData.h*k); b.position.y = b.userData.h*k/2; });
      let last = -1, count = 91;
      cols.forEach((c,i) => { const on = c.userData.h <= nowH; c.visible = on; if (on){ const g = Math.min(1, (nowH - c.userData.h)/.6); c.scale.y = Math.max(.001, c.userData.H*g); c.position.y = c.userData.H*g/2; last = i; count++; } });
      const p = last >= 0 ? PR[last] : null;
      hud.t = t < t0 ? 'Milestones M0 to M6' : `Merged so far: about ${count} · latest #${p ? p[1] : 91}`;
      L[1].hide = !p || t < t0; if (p){ L[1].t = '#' + p[1] + ' ' + p[2]; L[1].p.set(X(p[0]), Y(p[1]) + 1.4, 0); }
    }};
};

// The test pipeline: build and unit tests, game tests, smoke seeds, the screenshot tour, review, merge.
SC.build_pipeline = () => {
  const s = new TH.Scene(); lights(s,.85,.8); s.background = W.skyBg('#1c1030','#07050d');
  const st = [['Pull request','#7b4f8c'],['build: compile + 421 unit tests','#4a7fd0'],['627 game tests','#3fae8f'],['Smoke test: 8 seeds','#b77dff'],['Screenshot tour','#e07cf5'],['Review by a separate agent','#d9a046'],['Merged to main','#5f9a45']];
  const xs = st.map((_,i) => i*7);
  bx(s, xs[6]/2, -.3, 0, xs[6] + 6, .4, 3, '#2a2040');
  const gates = st.map(([n,c],i) => { const g = new TH.Group(); g.position.set(xs[i],0,0); for (const sx of [-1,1]) bx(g,sx*1.6,1.6,0,.4,3.2,.4,c); bx(g,0,3.3,0,3.6,.4,.4,c); const l = bx(g,0,3.75,0,.6,.5,.6,'#666070',{glow:1}); l.material = l.material.clone(); g.userData.l = l; s.add(g); return g; });
  const crate = new TH.Group(); bx(crate,0,.6,0,1.2,1.2,1.2,'#a8804a'); bx(crate,0,.6,.61,.7,.7,.02,'#7b4f8c',{glow:1}); s.add(crate);
  const seeds = Array.from({length:8}, (_,i) => { const m = bx(s, xs[3] - 1.75 + (i%4)*1.15, 5 + Math.floor(i/4)*.9, 0, .9, .7, .3, '#3a2a50'); m.material = m.material.clone(); return m; });
  const shots = Array.from({length:4}, (_,i) => { const m = bx(s, xs[4] - 1.8 + i*1.2, 5.2, 0, 1, .7, .05, '#1a1430'); m.material = m.material.clone(); return m; });
  const fail = burst(s,'#ff5a5a');
  const L = st.map(([n],i) => ({t:n, p:V3(xs[i], 4.6 + (i===3||i===4 ? 2.2 : 0), 0)})); const cur = {t:'',p:V3(),hide:true};
  // the crate visits each gate; the smoke test fails once, goes back for a fix, then passes
  const keys = [[0,0],[3,7],[6,14],[9,21],[11,21],[12.5,14],[13.5,7],[15,7],[17,14],[19,21],[23,21],[25,28],[29,28],[31,35],[34,35],[36,42],[40,42]];
  const X = t => kf(keys.map(([a,b]) => [a,b,0,0]), t).x;
  return {scene:s, cam:{fov:46}, labels:[...L, cur],
    film:{dur:40, steps:[[0,'Every change is its own pull request.'],[2,'It has to compile, and the pure logic (lattice, scaling, the maths behind blooms and orbs) is unit tested without Minecraft.'],[5,'A headless server runs every game test, each in its own small structure template, and exits non-zero on any failure.'],[8,'World generation needs real worlds, so the smoke test builds fresh ones from eight seeds, in four parallel shards of two.'],[11,'Here one seed fails. The branch goes back for a fix, then runs the gates again.'],[24,'Anything visual is checked by a screenshot tour: a client under Xvfb flies to set stops and takes pictures.'],[30,'A separate agent reviews the change before it merges. Then it is on main.']],
      cam:t => { const x = X(t); return {p:V3(x + 3, 6, 15), t:V3(x + 1.5, 2.8, 0)}; }},
    update(T){ const t = this.ft, x = X(t); crate.position.set(x,0,0);
      const failing = t > 10.4 && t < 12.6;
      const passed = i => i === 3 ? t > 20.5 : i === 4 ? t > 27 : i === 5 ? t > 33 : i === 6 ? t > 36 : x >= xs[i] - .1 || t > 13;
      gates.forEach((g,i) => g.userData.l.material.color.set(i === 3 && failing ? '#ff5a5a' : passed(i) ? '#5ff26a' : '#666070'));
      seeds.forEach((m,i) => m.material.color.set(t < 8.5 ? '#3a2a50' : (failing && i === 5) ? '#ff5a5a' : (t > 8.5 + i*.25 && (t < 10.4 || t > 19 + i*.15)) ? '#5ff26a' : '#3a2a50'));
      shots.forEach((m,i) => m.material.color.set(t > 23.5 + i*.8 ? ['#2b1650','#3a6a3a','#c58cff','#d9d3a1'][i] : '#1a1430'));
      showBurst(fail, V3(xs[3],3.8,0), (t-10.6)/.8);
      cur.t = failing ? '✗ one seed’s smoke check failed' : t > 12.6 && t < 15.5 ? 'Fix pushed' : t > 36 ? '✓ On main' : ''; cur.p.set(x, 2.4, 0); cur.hide = !cur.t;
    }};
};

// ======================================================================
// CUT AND RESOLVED
// ======================================================================
SC.open_cut = () => {
  const s = base({R:40, seed:87, y0:-14, h:30});
  const vb = new VB(); island(vb,0,0,0,11,C.es,87); vb.build(s); voidSea(s,-16);
  const shelf = new TH.Group(); bx(shelf,0,0,0,7,.3,1.2,'#5a4030'); for (const sx of [-1,1]) bx(shelf,sx*3.3,-1,0,.3,2,1,'#5a4030'); shelf.position.set(0,4,-9); s.add(shelf);
  const items = [['dragon-scale','Dragonscale gear','Later'],['diamond','An End ore or gear tier','Dropped'],['void-enchantment','Crystal tempering','Dropped'],['tear-cube','Tear Glass, Tear Seep, Drifter Roe','Dropped'],['worn-end-stone','Void Lichen and other flair','Dropped'],['potion-anchoring','Spatial Anchoring’s extended tier','Dropped'],['portal','Lattice Gates (PR 306)','Dropped'],['void-tears','Tear pockets (PR 306)','Dropped'],['breath','Bottling a Grazer’s breath','Dropped'],['echo-shard','An Echo Shard that stalls a Warden','Dropped'],['eye','A Keeper staggered by an Eye','Dropped'],['ender-chest','Cracked shells as a container','Dropped']];
  const ped = items.map(([n],i) => { const a = (i/items.length)*Math.PI*2 + .3, p = V3(Math.cos(a)*7.5, .5, Math.sin(a)*7.5 + 1); bx(s,p.x,1,p.z,1,1,1,C.pur2); const m = itemModel(n,.07); s.add(m); m.userData.p = p.add(V3(0,2.2,0)); return m; });
  const vd = W.dragonModel(); vd.scale.setScalar(.6); s.add(vd);
  const balloons = [0,1,2].map(i => { const m = new TH.Mesh(new TH.SphereGeometry(1,12,8), new TH.MeshLambertMaterial({color:'#b9a3d9', transparent:true, opacity:.7})); s.add(m); return m; });
  const L = items.map(() => ({t:'',p:V3(),hide:true})); const L2 = [{t:'Later',p:V3(0,5.2,-9)},{t:'',p:V3(),hide:true},{t:'',p:V3(),hide:true}];
  return {scene:s, cam:{fov:48}, labels:[...L, ...L2],
    film:{dur:50, steps:[[0,'What was cut stays cut, and what was put off is on the shelf.'],[2,'Dragonscale armour and tools: not now, never ruled out. The Dragonwing Elytra is enough, and scales stay the Anchored upgrade.'],[7,'An End ingot, ore or gear tier: a hard no on anything that upgrades diamond or netherite. Overcharge is the End’s power path, and the Hoard Crystal is an ore that drops only XP.'],[11,'Crystal tempering: interesting, but bad to play. It asked you to park your best item on a pillar mid-fight.'],[15,'Tear Glass, Tear Seep and Drifter Roe, then the flair blocks with no use, then a potion tier with no job.'],[22,'The vanilla Ender Dragon: replaced by one Eyrie Dragon per cluster.'],[27,'Still Reaches, the floating-forms biome: nothing in it to do.'],[33,'Dec 19, PR 306: the Lattice Gates. Since 1.0.0 they had stood in the Wastes as dead ruins nobody could open. Their stones are the arrival court now.'],[36,'The tear pockets went with them: a Dimensional Tear framed in Crying Obsidian.'],[39,'And four promises the docs made that were never built, struck on Dec 19 (PR 312): bottling a Grazer for breath, an Echo Shard that makes the Warden hesitate, a Keeper staggered by an Eye of Ender, and cracked shells as a small container.']],
      cam:t => ({p:V3(Math.cos(t*.12)*20, 11, Math.sin(t*.12)*20 + 4), t:V3(0,1,0)})},
    update(T){ const t = this.ft, times = [2,7,11,15,17,19,33,36,39,40.5,42,43.5];
      ped.forEach((m,i) => { const t0 = times[i], u = Math.max(0, Math.min(1,(t - t0 - 1)/2.5)), later = items[i][2] === 'Later';
        m.rotation.y = T; const home = m.userData.p;
        if (later) m.position.copy(home.clone().lerp(V3(0,5,-9), seg(t,t0+.5,t0+2.5))); else { m.position.copy(home); if (t > t0 + 1){ m.position.x *= 1 + u*.6; m.position.z *= 1 + u*.6; m.position.y = home.y - u*u*20; } }
        m.visible = later || m.position.y > -15;
        if (t > t0 && (later || u < 1)) lab(L,i, items[i][1] + ' · ' + items[i][2], m.position.clone().add(V3(0,1.4,0))); else L[i].hide = true; });
      const du = Math.max(0,(t-22.5)/3); vd.position.set(Math.cos(T*.4)*12, 10 - du*du*20, Math.sin(T*.4)*12); vd.lookAt(Math.cos(T*.4+.2)*12, vd.position.y, Math.sin(T*.4+.2)*12); vd.userData.anim(T); vd.visible = t > 21 && vd.position.y > -14;
      L2[1].hide = !vd.visible || t < 22; L2[1].t = 'The vanilla dragon · Dropped'; L2[1].p.copy(vd.position).add(V3(0,3,0));
      balloons.forEach((b,i) => { b.visible = t > 26; b.position.set(-4 + i*4, 8 + Math.sin(T+i)*.5, 6); b.material.opacity = .7*(1 - seg(t,29,32)); b.scale.setScalar(1 + i*.3); });
      L2[2].hide = t < 26 || t > 32; L2[2].t = 'Still Reaches · Dropped'; L2[2].p.set(0,11,6);
    }};
};

// What replaced vanilla: six swaps.
SC.open_replaced = () => {
  const s = base({R:24, seed:89, y0:-2, h:20});
  const vb = new VB(); island(vb,0,0,0,10,C.es,89); vb.build(s);
  const swap = (name, mkA, mkB, la, lb, steps, cam) => { const d = {name, build(g){ d.a = mkA(g); d.b = mkB(g); d.f = burst(g,'#c58cff'); },
    film:{dur:10, steps, cam:cam || (t => ({p:V3(Math.cos(t*.2)*13, 8, Math.sin(t*.2)*13 + 2), t:V3(0,2.5,0)}))},
    upd(t,T,L){ const k = seg(t,3.5,5); d.a.scale.setScalar(Math.max(.001, 1-k)); d.a.visible = k < 1; d.b.visible = k > 0; d.b.scale.setScalar(Math.max(.001, k));
      if (d.a.userData.tick) d.a.userData.tick(T); if (d.b.userData.tick) d.b.userData.tick(T); showBurst(d.f, V3(0,2,0), (t-3.5)/1);
      lab(L,0, k < .5 ? 'Vanilla: ' + la : 'Now: ' + lb, 0, 7, 0); }}; return d; };
  const G = g => { const x = new TH.Group(); g.add(x); return x; };
  const defs = {
    dragon: swap('The dragon', g => { const x = G(g); const d = W.dragonModel(); x.add(d); x.userData.tick = T => { d.userData.anim(T); d.position.set(Math.cos(T*.5)*5, 5, Math.sin(T*.5)*5); d.lookAt(Math.cos(T*.5+.2)*5,5,Math.sin(T*.5+.2)*5); }; return x; },
      g => { const x = G(g); const ds = [0,1,2].map(i => { const v = new VB(); island(v,(i-1)*7,1,0,2.5,C.es,i+3); v.build(x); const d = W.dragonModel(); d.scale.setScalar(.35); x.add(d); return [d,(i-1)*7]; }); x.userData.tick = T => ds.forEach(([d,cx],i) => { const a = T*.7 + i*2; d.position.set(cx + Math.cos(a)*2.5, 4.5, Math.sin(a)*2.5); d.lookAt(cx + Math.cos(a+.2)*2.5, 4.5, Math.sin(a+.2)*2.5); d.userData.anim(T); }); return x; },
      'one Ender Dragon at the origin','an Eyrie Dragon in every cluster',[[0,'Vanilla has one dragon and one fight, at the origin.'],[5,'Now every cluster has its own Eyrie, its own dragon and its own fight.']]),
    gateway: swap('End gateways', g => { const x = G(g); bx(x,0,2,0,1,1,1,'#0b0716'); const b = bx(x,0,10,0,.3,16,.3,'#e8d8ff',{glow:1,op:.5}); b.material = b.material.clone(); x.userData.tick = T => b.material.opacity = .3 + Math.sin(T*3)*.15; return x; },
      g => { const x = G(g); pane(x,0,2,0,1.3,1.3,'#b77dff',C.pur); const ch = []; for (let i=0;i<4;i++){ const c = W.blk(x,'chain',-.9 + i*.6,2,.8,{s:1.8}); c.rotation.z = .5 - i*.3; ch.push(c); } x.userData.tick = T => ch.forEach((c,i) => c.position.y = 2 + Math.sin(T*2+i)*.05); return x; },
      'End gateways','the Eyrie’s Rift Gate links',[[0,'Vanilla’s gateways appear one per kill and fling you outward.'],[5,'The Eyrie’s Rift Gate links make the same promise physical: chained until a key or the kill lights them.']]),
    chest: swap('City chests', g => { const x = G(g); bx(x,0,1,0,1.4,1.2,1,'oak_planks'); bx(x,0,1.4,.51,.2,.3,.02,'iron_block',{flat:1}); return x; },
      g => { const x = G(g); W.blk(x,'guarded_vault',0,1.2,0,{s:1.6, ry:Math.PI}); return x; },
      'End City chests','vaults',[[0,'End City chests were opened once and done.'],[5,'Now cities have vaults: Guarded Vaults that open when their guards are gone, a top vault in each living city’s tallest tower, and Cracked Vaults once a domain has died.']]),
    brew: swap('Brewing stands', g => { const x = G(g); W.blk(x,'brewing_stand',0,1.2,0,{s:1.4}); return x; },
      g => { const x = G(g); const b = W.cagedBrewer(); b.position.y = .5; x.add(b); x.userData.tick = T => b.userData.anim(T); return x; },
      'the brewing stand on End ships','a caged End Brewer',[[0,'Every End ship carried a brewing stand.'],[5,'Now that room holds a living End Brewer in a cage. Feed it one ingredient: no screen, no awkward potion.']]),
    relay: swap('Ender chests', g => { const x = G(g); bx(x,0,1,0,1.2,1.1,1.2,'obsidian'); bx(x,0,1.3,.61,.3,.3,.02,'#3fd0b0',{glow:1}); return x; },
      g => { const x = G(g); const r = itemModel('ender-relay',.16); r.position.y = 2; x.add(r); x.userData.tick = T => r.rotation.y = T; return x; },
      'the End City ender chest','the Ender Relay',[[0,'The End City’s ender chest was a convenience.'],[5,'Now it is an Ender Relay: crouch to put your stack in, use to take the latest out, and in a living domain the pool can be shared.']]),
    ring: swap('The stronghold ring', g => { const x = G(g); for (let i=0;i<24;i++){ const a = i/24*Math.PI*2; bx(x,Math.cos(a)*7,1,Math.sin(a)*7,.6,.6,.6,C.brick); } return x; },
      g => { const x = G(g); for (const [cx,cz] of [[-4,-3],[4,2],[-2,5]]){ bx(x,cx,1,cz,.9,.9,.9,'#c58cff',{glow:1}); for (let i=0;i<6;i++){ const a = i/6*Math.PI*2 + cx; bx(x,cx + Math.cos(a)*2.2,1,cz + Math.sin(a)*2.2,.5,.5,.5,C.brick); } } return x; },
      'a ring of strongholds','stronghold clusters',[[0,'Vanilla puts its strongholds in rings around the world origin.'],[5,'Now they come in clusters: a main stronghold with 3 to 11 Threshold Strongholds around it (most often 5 to 7), placed by the same lattice that places the End’s islands.']], t => ({p:V3(0,18,12), t:V3(0,0,0)}))
  };
  return pickScene(s, defs, 'dragon', 2);
};

// The Destabilised timers after a kill, on a log clock.
SC.open_timers = () => {
  const s = base({R:30, seed:91, y0:-4, h:26});
  const vb = new VB(); island(vb,0,0,0,13,C.es,91); vb.build(s);
  const gz = [0,1].map(i => { const g = own(W.grazerModel()); g.position.set(-6 + i*3, 6, -4); s.add(g); return g; });
  const wy = own(W.wyrmModel()); s.add(wy);
  const coral = new VB(); [[2,1,5],[3,1,5],[3,2,5],[1,1,6],[4,1,4]].forEach(([x,y,z]) => coral.add(x,y,z,'domain_coral')); const cm = coral.build(s);
  const ing = own(W.brewerModel()); ing.scale.setScalar(1.6); ing.position.set(-6,.5,5); s.add(ing);
  const sh = W.shulkerModel(); sh.position.set(6,.5,-2); s.add(sh);
  const cv = new VB(); for (let y=1;y<=10;y++) for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++){ const e = Math.max(Math.abs(x),Math.abs(z)); if (e===2) cv.add(8+x,y,6+z, y%4===0 ? C.pur2 : C.pur); }
  const city = cv.build(s); city.forEach(m => m.userData.n = m.count);
  const ev = [[300,'Grazers: 5 minutes'],[86400,'Wyrms: 1 day'],[172800,'Ingestors and coral: 2 days'],[604800,'Shulkers: 7 days'],[864000,'Cities: 10 days']];
  const hud = {hud:true, t:''}, L = [{t:'',p:V3(-4.5,8,-4),hide:true},{t:'',p:V3(),hide:true},{t:'',p:V3(-2,4.5,5),hide:true},{t:'',p:V3(6,3,-2),hide:true},{t:'',p:V3(8,12.5,6),hide:true}];
  const T0 = 2, T1 = 30, lo = Math.log10(60), hi = Math.log10(1000000);
  const dd = x => x < 3600 ? `${Math.round(x/60)} min` : x < 86400 ? `${(x/3600).toFixed(1)} h` : `${(x/86400).toFixed(1)} days`;
  return {scene:s, cam:{fov:48}, labels:[hud, ...L],
    film:{dur:34, steps:[[0,'The dragon is dead. Its domain is Destabilised, and what lived on its breath runs out on a timer.'],[3,'Grazers go first: five minutes.'],[9,'Wyrms last a day.'],[14,'Ingestors and Domain Coral two days: the coral bleaches.'],[19,'Shulkers seven days.'],[24,'And the cities ten, as they decay. Every timer is a config value, and a Dragon Heart’s zone shelters what is inside it.']],
      cam:t => ({p:V3(Math.cos(t*.1)*26, 14, Math.sin(t*.1)*26), t:V3(0,3,0)})},
    update(T){ const t = this.ft, secs = t < T0 ? 0 : Math.pow(10, lo + (hi-lo)*seg(t,T0,T1)), done = i => secs >= ev[i][0];
      hud.t = `Since the kill: ${t < T0 ? '0 min' : dd(secs)}`;
      const gk = done(0) ? Math.min(1, Math.max(0, (Math.log10(secs) - Math.log10(300))*3)) : 0;
      gz.forEach((g,i) => { g.userData.anim(T); fade(g, 1-gk); g.position.y = 6 - gk*3; g.position.x = -6 + i*3 + (t > 3 && !done(0) ? Math.sin(T*40)*.08 : 0); });
      const a = T*.4; wy.position.set(Math.cos(a)*8, 9, Math.sin(a)*8); wy.lookAt(Math.cos(a+.2)*8, 9, Math.sin(a+.2)*8); wy.userData.anim(T); fade(wy, done(1) ? 0 : 1);
      cm.forEach(m => setBlk(m, done(2) ? 'bleached_domain_coral' : 'domain_coral')); ing.userData.anim(T); fade(ing, done(2) ? 0 : 1);
      sh.visible = !done(3); sh.userData.anim(T);
      const ck = done(4) ? 1 : Math.max(0, (Math.log10(Math.max(secs,1)) - Math.log10(86400))/(Math.log10(864000) - Math.log10(86400))); city.forEach(m => m.count = Math.round(m.userData.n*(1 - .7*ck)));
      ev.forEach(([sec,n],i) => { L[i].hide = t < 3 + i*5; L[i].t = (done(i) ? '✓ ' : '') + n; });
      L[1].p.copy(wy.position).add(V3(0,2,0));
    }};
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
    film:{dur:32, steps:[[0,'Hold a spyglass and hand one of the First a First Trinket. Instead of a gift, they enchant the spyglass with First-sight. It is the only way to get it.'],[6,'Raise it and the End changes colour: the violet grade. The sky goes deep violet, End Stone dark olive, chorus and crystal cold teal.'],[12,'Every gate within 160 blocks sends a line toward its pair: right to it when the pair is near, 64 blocks of it when it is far.'],[18,'A gate whose pair is in another dimension sends its line straight up, 192 blocks.'],[23,'Pulses run out along each line at 12 blocks a second, so you can see which way it points. Up to 48 lines at once, nearest first.'],[27,'It also took over Starsight’s work: hold it 10 ticks on a light in the Overworld’s night sky and the light is named and locked as your travel target.']],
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

// The First's table: horns, note blocks and a jukebox near a well sway how generous it is (PR 309).
SC.sound_well = () => {
  const s = base({R:28, seed:95, y0:-2, h:20});
  const vb = new VB(); island(vb,0,0,0,13,(x,z,n,d) => d < 2.9 ? null : (n > .88 ? C.sculk : C.es),95); wellAt(vb,0,0,0); vb.build(s);
  const ring24 = disc(s,'#5ff2d6',12,.06); ring24.position.y = .56;
  const firsts = Array.from({length:5}, (_,i) => { const f = W.firstModel(); f.scale.setScalar(.5); const a = i*1.256 + .4; f.position.set(Math.cos(a)*4.6, .5, Math.sin(a)*4.6); f.userData.r0 = Math.atan2(-f.position.x, -f.position.z); s.add(f); return f; });
  const meter = hbar(s,'#5ff2d6',4); meter.position.set(0,6.4,0);
  const faceAll = (p, on) => firsts.forEach(f => { const want = on ? Math.atan2(p.x - f.position.x, p.z - f.position.z) : f.userData.r0; f.rotation.y += (want - f.rotation.y)*.1; });
  const tick = (L, g, txt) => { lab(L,0, txt, 0, 7.4, 0); meter.userData.set(.5 + g); };
  const notes = (g) => Array.from({length:6}, () => { const n = bx(g,0,0,0,.25,.25,.25,'#ffd27a',{glow:1}); n.visible = false; return n; });
  const showNotes = (ns, at, T, col) => ns.forEach((n,i) => { const u = (T*.8 + i/ns.length) % 1; n.visible = true; n.position.copy(at).add(V3(Math.sin(i*2.1)*.6, 1.6 + u*3, Math.cos(i*2.1)*.6)); n.material.color.set(col); });
  const defs = {
    horn:{name:'Goat horns', build(g){ this.pl = person(); this.pl.scale.setScalar(.75); this.pl.position.set(9,.5,6); g.add(this.pl); this.ns = notes(g); },
      film:{dur:22, steps:[[0,'A goat horn blown within 24 blocks of a well’s heart is heard by its First. They stop and face the sound for 3 seconds.'],[4,'Each horn sways their generosity for 2 minutes (2,400 ticks), by its variant. Dream is the warmest at +0.4, then Yearn +0.35, Sing +0.3, Feel +0.25, Ponder +0.2, Seek +0.1.'],[12,'Admire cools them, −0.15, and Call, the war horn, −0.3. The last horn heard is the one that counts, never more than 0.5 either way.'],[18,'In the End each call also echoes back twice through the void.']],
        cam:t => ({p:V3(Math.cos(t*.12)*20, 11, Math.sin(t*.12)*20), t:V3(2,1.5,1)})},
      upd(t,T,L){ const d = defs.horn, blowing = (t > 1 && t < 4) || (t > 12.5 && t < 15.5); d.pl.rotation.y = Math.atan2(-d.pl.position.x, -d.pl.position.z); d.pl.userData.walk(T,false);
        faceAll(d.pl.position, blowing || (t > 4 && t < 4.5) || (t > 15.5 && t < 16)); firsts.forEach(f => f.userData.anim(T));
        if (blowing) showNotes(d.ns, d.pl.position, T, t < 12 ? '#ffd27a' : '#ff7a7a'); else d.ns.forEach(n => n.visible = false);
        const gv = t < 1 ? 0 : t < 12.5 ? .4*seg(t,1,2) : -.3*seg(t,12.5,13.5);
        tick(L, gv, t < 1 ? 'Generosity: as it was' : t < 12.5 ? 'Dream horn: +0.4 for 2 minutes' : 'Call horn: −0.3 for 2 minutes');
        lab(L,1, t < 12.5 ? 'Dream Goat Horn' : 'Call Goat Horn', d.pl.position.clone().add(V3(0,2.6,0))); lab(L,2,'24 blocks', 12,1.2,0);
      }},
    notes:{name:'Note blocks', build(g){ this.nb = [0,1,2].map(i => { return W.blk(g,'note_block',7 + i*1.2,1,-6); }); this.ns = notes(g); },
      film:{dur:20, steps:[[0,'Note blocks near a well are heard too. Each note adds or takes 0.04 by how it sits against the First’s own note, F sharp.'],[5,'F sharp itself and its fifth count fully. Fourths and thirds count half.'],[10,'A semitone against it, or the tritone, counts against them.'],[14,'Notes build up to 0.3 either way, and the sway is forgotten a minute (1,200 ticks) after the last note.']],
        cam:t => ({p:V3(16,9,8), t:V3(4,1.5,-2)})},
      upd(t,T,L){ const d = defs.notes, sour = t > 10 && t < 14, playing = t > .5 && t < 16;
        const at = d.nb[Math.floor(T*2) % 3].position; faceAll(at, playing); firsts.forEach(f => f.userData.anim(T));
        if (playing) showNotes(d.ns, V3(8.2,0,-6), T, sour ? '#ff7a7a' : t > 5 ? '#ffd27a' : '#9dff5a'); else d.ns.forEach(n => n.visible = false);
        const gv = Math.min(.3, seg(t,.5,10)*.3) - (sour ? seg(t,10,14)*.2 : t >= 14 ? .2 : 0);
        tick(L, gv, sour ? 'A semitone against F#: counts against' : t > 5 ? 'Fourths and thirds: half' : 'F# and its fifth: +0.04 each');
        lab(L,1,'Note blocks', 8.2,2.6,-6); L[2].hide = true;
      }},
    juke:{name:'A jukebox', build(g){ this.j = new TH.Group(); W.blk(this.j,'jukebox',0,0,0); this.j.position.set(-8,1,5); g.add(this.j); this.disc = itemModel('music-disc',.06); g.add(this.disc); this.ns = notes(g); },
      film:{dur:20, steps:[[0,'A jukebox playing near a well warms the First by 0.2 while it plays.'],[6,'Play the mod’s own disc, “Lattice”, and it is 0.4: a song of their own sky.'],[11,'The sway lingers 5 seconds after the last note. The disc is found now and then in a Keeper dungeon’s vault or the Eyrie Vault.'],[16,'The music disc is the one sound in the mod not built from vanilla: a slow synthesized track of cold strings and glass chimes.']],
        cam:t => ({p:V3(-14,8,16), t:V3(-3,1.5,2)})},
      upd(t,T,L){ const d = defs.juke, p = d.j.position, playing = t > .5;
        faceAll(p, playing && (t < 3.5 || (t > 6 && t < 9))); firsts.forEach(f => f.userData.anim(T));
        d.disc.position.copy(p).add(V3(0,1.2,0)); d.disc.rotation.y = T*2; d.disc.visible = t > 5.5 && t < 7 || t > 7;
        if (playing) showNotes(d.ns, p, T, t > 6 ? '#c58cff' : '#ffd27a'); else d.ns.forEach(n => n.visible = false);
        tick(L, t < .5 ? 0 : t < 6 ? .2 : .4, t < 6 ? 'Any disc: +0.2 while it plays' : 'The disc “Lattice”: +0.4');
        lab(L,1,'Jukebox', p.clone().add(V3(0,2.2,0))); L[2].hide = true;
      }},
    aberrant:{name:'An Aberrant laid to rest', build(g){ this.ab = own(W.endermanModel('#1a0a14','#ff4a6a')); this.ab.scale.setScalar(.55); g.add(this.ab); this.pl = person(); this.pl.scale.setScalar(.75); g.add(this.pl); this.b = burst(g,'#ff4a6a'); this.sh = itemModel('echo-shard',.05); g.add(this.sh); },
      film:{dur:18, steps:[[0,'Kill an Aberrant Enderman where a well’s First can see it, within 32 blocks.'],[5,'Their well is kinder for a day: +0.4 generosity at every well whose First saw it.'],[9,'Its Mourner bows.'],[12,'Half the time it leaves an Echo Shard, what a First leaves when it fades.']],
        cam:t => ({p:V3(14,9,14), t:V3(4,1.5,4)})},
      upd(t,T,L){ const d = defs.aberrant, ap = V3(8,.5,7); d.ab.position.copy(ap); look(d.ab, V3(0,0,0)); d.ab.userData.anim(T); fade(d.ab, t < 4 ? 1 : 1 - seg(t,4,5));
        d.pl.position.set(10.5,.5,9.5); look(d.pl, ap); d.pl.userData.walk(T,false); showBurst(d.b, ap.clone().add(V3(0,1.5,0)), (t-4)/.8);
        d.sh.visible = t > 12; d.sh.position.copy(ap).add(V3(0,.8 + Math.sin(T*3)*.1,0)); d.sh.rotation.y = T;
        faceAll(ap, t > 3 && t < 9); firsts.forEach((f,i) => { f.userData.anim(T); f.rotation.x = i === 0 && t > 9 && t < 12 ? -.35*Math.sin(seg(t,9,12)*Math.PI) : 0; });
        tick(L, t < 5 ? 0 : .4, t < 5 ? 'Generosity: as it was' : '+0.4 for a day');
        lab(L,1, t < 5 ? 'Aberrant Enderman' : t > 12 ? 'Echo Shard (half the time)' : 'Laid to rest', ap.clone().add(V3(0,3,0))); if (t > 9 && t < 12) lab(L,2,'The Mourner bows', firsts[0].position.clone().add(V3(0,3.2,0))); else L[2].hide = true;
      }}
  };
  return pickScene(s, defs, 'horn', 3);
};

// Every merge from PR 145 to PR 320, drawn where it landed (hours after Dec 16 00:00 UTC), its height the PR number.
SC.build_timeline2 = () => {
  const s = new TH.Scene(); lights(s,.85,.8); s.background = W.skyBg('#1c1030','#07050d');
  const PR = [[10.2, 145, 'Tickets and decision log for the overnight ecosystem build'], [10.4, 147, 'T1 Lith: carry riders standing on it, turned hitbox, sp…'], [10.6, 146, 'T5: small fixes (effect icons, Draconic Compass, creati…'], [10.7, 148, 'Portals: paired frames light and land you on them; 3x3…'], [10.8, 149, 'T3 Sky lights: seeded names, Name Tag naming, unknown l…'], [11.4, 150, 'T6: ground blocks (Chorus Loam, Void Slate, Scorched En…'], [11.5, 151, 'Atmosphere: star layer over the void tears, eased fog…'], [11.9, 152, 'T15: Gravity Lift (Lift Pad) and End Rod light columns'], [12.0, 153, 'T8: flora and set pieces (3D flora, Chain Post, Rift Ga…'], [12.2, 154, 'T7 Chorus: harvest, three chorus types, sprouts, pith t…'], [12.5, 156, 'T9: Materials (Breath Gel, Floating, Grazer Flank, Wyrm…'], [12.6, 155, 'T10: Breath Grazer and Wyrm behaviour and animations'], [12.9, 157, 'T13: the Eyrie (nest, pillars, Enhanced Grove, dragon a…'], [13.6, 159, 'T12: the Vaulter (the Looper), a chorus-husk inchworm m…'], [13.7, 160, 'T13a: idle variations and active states for the rest of…'], [13.8, 158, 'T11: Tear Frog remodel, Endermites, tear pools; Chorus…'], [14.2, 161, 'T16: Overcharge shimmer, altars in points of interest…'], [14.5, 162, 'T17: Chorus Saddle, Tether Lead, a working Brewer’s Cag…'], [15.0, 163, 'T14: domain weather (Dragon Storm, Ember Fall, Hush, Mo…'], [15.3, 164, 'T18: rare Void enchantments (Voidstep, Starsight, Voidb…'], [15.4, 165, 'T19: sounds for everything new; sculk in the First’s pl…'], [15.7, 166, 'T20: the Puffwisp, a drifting gas sac that lowers gravity'], [16.0, 167, 'T21: stability (smoke on every seed, flaky game tests)'], [16.3, 168, 'T22a: coverage sweep (lang, tooltips, eggs, loot, tool…'], [16.6, 169, 'T22c: systems check and leftovers'], [16.9, 170, 'T22b: visual pass in game (Puffwisp, Gel Block, Mote Li…'], [18.0, 171, 'T22d: polish (Puffwisp, Chorus Hive, curled Wyrm, storm…'], [18.3, 172, 'Design book: up to PR 170 (the Dec 16 ecosystem build)'], [18.8, 173, 'T22e: smoke fix (Chorus Nest check accepts pith-trunk h…'], [20.0, 174, 'Life layer: look, breath, blink and secondary motion fo…'], [20.6, 177, 'The First: Fresh Animations pass (stretch-phase walk on…'], [20.8, 175, 'Animation pass: Breath Grazer'], [20.8, 176, 'Chorus Crawler: fresh animations with planted feet'], [21.0, 178, 'Hollow: Fresh Animations pass (underwater drift, coming…'], [21.2, 180, 'Tear Frog: fresh animations (planted hops, jelly sacs)'], [21.3, 179, 'Animation pass: Void Drifter'], [21.5, 181, 'Peeled: fresh animations (IK-planted gait, new idles an…'], [21.5, 182, 'Vaulter: fresh animations (planted inchworm loop, charg…'], [21.7, 183, 'Animation pass: Wyrm'], [22.1, 185, 'Animation pass: Wyrm-shadow'], [22.2, 186, 'Threshold Keeper: fresh animations (IK-planted gaits, g…'], [22.4, 184, 'Seam Crawler: fresh animations (planted tripod burst, w…'], [22.4, 187, 'Animation pass: Void Mote'], [22.5, 189, 'End Brewer: fresh animations (planted tripod waddle, ne…'], [22.6, 188, 'Crusted End Stone: glazed amber plates that read at a d…'], [22.7, 190, 'Vaults: five distinct identities (faces, materials, glo…'], [22.7, 191, 'Animation pass: Puffwisp'], [22.7, 194, 'Ingestor: fresh animations (planted lumber, jelly follo…'], [22.8, 193, 'End Rod uses: Wayfinder stones, mote perches, Puffwisp…'], [23.1, 192, 'Shellless Shulker: fresh animations (planted trot and b…'], [23.4, 196, 'Cluster Dragon: fresh animations (S-neck, staged wing f…'], [23.5, 197, 'Tear Cube: fresh animations (hop anticipation, landing…'], [23.6, 195, 'Dungeons and Taverns compat: keep its End structures ou…'], [23.6, 198, 'Metal Bundles compat: an empty bundle crafts the Ender…'], [23.7, 200, 'Game tests: make five flaky tests deterministic'], [23.7, 201, 'Spelunkery compat: chisel and blast-miner immunity, gri…'], [23.8, 199, 'Wyrm: the curl at rest reads as a smooth round coil'], [23.8, 203, 'Field Guide compat: a written entry for every End creature'], [23.8, 204, 'Farmer’s Delight compat: End dishes and a feast'], [23.9, 205, 'Storm far wall: a dense, dark storm bank from a domain’…'], [23.9, 206, 'Eyrie Spire: three seeded variants, trimmed silhouette…'], [24.1, 207, 'Structures: First villages (houses, workplaces, camps…'], [24.2, 202, 'Lith: fresh animations (lagging chunks and kelp, dockin…'], [24.2, 208, 'Eyrie Arena: dais pattern, veined pillars on plinths, b…'], [24.3, 209, 'Design book: the fresh animations pass (PRs 174-202) an…'], [24.3, 211, 'Decaying End cities: gravity collapse, rubble, sag and…'], [24.4, 210, 'Eyrie landing and portal: gateway shrines on a paved ri…'], [24.4, 212, 'Chorus Hive: a stepped woven skep instead of a plain box'], [24.5, 213, 'Wyrm: no shedding while curled in its nook'], [24.6, 214, 'Book: the visual polish pass (crust, vaults, End Rods…'], [24.7, 215, 'Structures: Rift Gate shrines in three forms (canopy, a…'], [25.1, 216, 'Threshold Ruin: portico, side wings, murals and weathering'], [25.2, 217, 'XP Altar: ruined shrine sites with variants and slope fit'], [25.3, 218, 'Structures: Lattice Gate islands in three forms (arch…'], [25.6, 219, 'Structures: satellite arrival room as a ruined pilaster…'], [25.7, 220, 'Book: chain creature animations by state'], [28.4, 221, 'Add End Cobblestone, End Stone’s stone path and the End…'], [28.4, 222, 'Commands: structure locate with Overworld/End filter an…'], [28.6, 223, 'Ground: End Stone stays the ground, new soils/moss/crus…'], [29.0, 224, 'Lattice Gate henge: trilithon ring, horseshoe, avenue g…'], [29.0, 225, 'Clouds: layered soft square chips (Better Clouds-style…'], [29.6, 226, 'XP Altar: survey the whole site and step aside off brok…'], [29.7, 228, 'First villages: yards on empty sides, a hut for small v…'], [29.8, 227, 'Make the void read as void; Drifter breach ~110 blocks'], [30.1, 229, 'Clouds: see-through End-coloured boxes like Better Clou…'], [30.1, 230, 'Decaying End cities: broken towers lean on their stumps…'], [30.3, 231, 'Eyrie landing: one or two grand arches and light posts…'], [30.6, 232, 'Arrival room: a non-square plan (apse or bay, side chap…'], [30.6, 233, 'Breathblooms store XP; release near a player or on reds…'], [30.8, 234, 'Boss bar and fight music only once you attack the drago…'], [30.9, 235, 'Chain Posts: iron anchor with living chains'], [30.9, 236, 'Chorus trees: sparser, taller, closer to vanilla (cande…'], [31.0, 237, 'Add three prey mobs the First hunt: Scutter, Chorus Mot…'], [31.7, 240, 'Breath zone: a lifeless, scoured clearing round every p…'], [32.1, 238, 'Rift Gate stars, Tuning Fork reading, Enderman Overhaul…'], [32.1, 241, 'V1-B: Keeper dungeon in the End, Threshold Stronghold w…'], [32.5, 242, 'Eyrie Spire rework: a dragon-age Eyrie of the First, En…'], [32.7, 243, 'Dragon’s nest: a natural recessed hollow (no bedrock po…'], [32.8, 244, 'No Overworld furniture in End structures: a smoke guard…'], [34.2, 239, 'V1-A: life value, 3..11 satellites, wild dragons with t…'], [34.4, 246, 'V1-D: biomes by noise and rules, alive or quiet by the…'], [34.4, 247, 'V1-F: extra Rift Gates (waystones, shrines, crypts, Kee…'], [36.3, 245, 'V1-G: the First live around a well that is their portal'], [37.4, 248, 'V1-I: Obsidian Wastes and Duskcap Forest biomes (alive/…'], [37.4, 250, 'Smoke seed 4: stronghold camp moves to dry ground'], [37.8, 249, 'V1-J: the Ribbons biome and more vertical End terrain'], [40.2, 251, 'Book: bring the design book up to 1.0.0'], [41.3, 252, '1.0.0: version bump and smoke fixes for the eight CI seeds'], [44.9, 254, 'Keeper companions: Chainbound Crawler and Shellward'], [45.3, 253, 'Inverted Shelf biome: a hanging range of spires and she…'], [45.5, 255, 'Book: the Inverted Shelf is built (PR 253)'], [45.9, 256, 'Fix two flaky game tests: open-court catalyst bloom, fr…'], [46.1, 257, 'Feature audit: real uses for dead-end items, wider syst…'], [49.2, 261, 'Audit follow-up: aimed spyglass travel, sky rework, Spy…'], [49.3, 258, 'Scutter and Shardmole: Fresh-Animations-level models an…'], [49.3, 259, 'Shellward and Chainbound Crawler: Keeper-level models a…'], [49.4, 260, 'Chorus Moth: fresh-animations model and 15 clips'], [49.4, 262, 'Craftable Ender Relay as its own block; restore the Bre…'], [49.6, 263, 'Book: remade prey models, Keeper companion pages, craft…'], [50.0, 265, 'Amethyst accents on the End Stone bugs: Seam Crawler, C…'], [50.3, 264, 'Rare Peeled: Overworld Enderman stand-ins, domain spawn…'], [50.4, 266, 'Hoard Crystal: an End ore that drops only XP'], [51.7, 267, 'Book: everything merged since PR 257 (Dec 18 page, Peel…'], [52.8, 268, 'Stop XP Altars generating in the Overworld'], [52.9, 269, 'Wild dragons get their own model; new mobs in the book’…'], [53.2, 270, 'Threshold Stronghold: pillagers inside, four offshoot r…'], [53.9, 271, 'Stop the storm deck’s rebuild stalling the frame at the…'], [54.2, 272, 'Exact cloud build order and a cheaper XP Altar clearing…'], [67.7, 273, 'C2ME compatibility: world-gen thread-safety fixes and -…'], [67.8, 274, 'Client \'seen\' pass: screenshot every untested-in-client…'], [67.8, 275, 'Fix wellkeeper hop flake, scale wild dragon hit boxes…'], [70.1, 276, 'Heal-spill XP, Inverted Shelf in living domains, rounde…'], [70.1, 279, 'endoverhaul3d: optional 3D item resource pack (generato…'], [70.2, 277, 'Weak spots (visb): Guarded/Top Vaults apart at range, c…'], [70.3, 278, 'Visual weak spots: rugged nest hill, Spire back, radial…'], [70.3, 280, 'endoverhaul3d: hand-built 3D models for every item'], [70.5, 281, 'Tour stop pack3d: check the 3D item pack in a real client'], [71.1, 282, 'A First visits the Overworld: rare night pilgrims near…'], [71.2, 283, 'Compat pass: ETF variants for every mob (with GeckoLib…'], [71.3, 284, 'Maybes built: a Peeled in a Void Well becomes a First…'], [72.3, 287, 'Design: settle the last open questions (young dragons…'], [72.9, 285, 'Add the Elder Wyrm: the rare ridable Wyrm of old living…'], [72.9, 288, 'Build the Onlooker: a drifting eye that keeps your XP'], [73.0, 286, 'Build the Custodian: a First set rigid, keeping the top…'], [75.1, 290, 'Fix the well-site crop patch flake: every well gets its…'], [75.2, 289, 'Book: bring the design book up to PR 288 (Dec 18–19 fix…'], [76.2, 291, 'Young dragons and dragon ages (docs/20)'], [77.9, 292, 'Breath Fen: one biome anywhere, alive or extremely dead…'], [78.1, 293, 'Build First-sight, fold Starsight into it, End Crystal…'], [78.3, 294, 'Build the Ribbons’ crumbled edges: wider, flatter strip…'], [78.8, 295, 'Fix the young dragon flee flake: real-size box, a test…'], [79.5, 296, 'Remove Relay plots from villages and scaffolding from t…'], [79.9, 297, 'Speed up ridden Void Drifters and keep leap momentum'], [79.9, 298, 'Jade: drop the constant ’no Drift field here’ line on S…'], [82.2, 299, 'Elder Wyrm: one smooth serpent body instead of eight bl…'], [82.3, 300, 'Check First-sight and the storm deck under Iris: -Pwith…'], [82.5, 301, 'Make the Ribbons loose chunks read as rubble, not boxes'], [82.6, 302, 'Nest hill as a massif, not a cone: cliff, skirt, sub-pe…'], [88.6, 303, 'Elder Wyrm neck tapers smoothly into its skull; Custodi…'], [88.6, 304, 'Iris: draw the storm deck, void shade and dome edge aft…'], [88.7, 305, 'Nest hill never a lopsided pyramid: warped ridges, swel…'], [89.7, 307, 'Book: every mob in the bestiary and model chapter (Youn…'], [92.9, 306, 'Cut the Lattice Gates; their stones become an arrival c…'], [93.8, 309, 'The First’s table: End offerings, horns and music at a…'], [93.9, 308, 'Smoke and game test fixes: Wyrm spawn height, perch hil…'], [94.1, 310, 'Young draconics pay their way: fed young dragons shed W…'], [94.9, 311, 'Drift fields and Hoard Crystals at home: placed fields…'], [95.0, 312, 'Small life pulls its weight: fed Scutters dig, frogligh…'], [95.1, 313, 'Discovery: an End advancement tab (37 advancements, cus…'], [96.0, 314, 'Dragons fight fair: any attack wakes and is blamed, uno…'], [96.1, 316, 'Gates that say what they are + the First’s welcome (Kee…'], [96.5, 317, 'In-game guide book (Wayfarer’s Guide to the End) and se…'], [97.5, 315, 'Keeper hunt: Keeper’s Survey maps, a key and vault gate…'], [97.6, 319, 'Aberrants hunt: telegraphed blink-strike (dodge = daze)…'], [99.6, 318, 'Elder Wyrm turns back at the breath’s edge (never lost…'], [99.7, 320, 'Nothing generated is empty: crypt reliquary vault, Thre…']];
  const X = h => h*.62, Y = n => (n - 138)*.05;
  bx(s, X(52), -.1, 0, X(104) + 4, .2, 2, '#3a2a50');
  const days = [[0,'Dec 16'],[24,'Dec 17'],[48,'Dec 18'],[72,'Dec 19'],[96,'Dec 20']];
  for (const [h] of days) bx(s, X(h), 4.6, 0, .06, 9.4, .06, '#6a5a80');
  const hl = {157:1, 159:1, 221:1, 239:1, 245:1, 252:1, 253:1, 266:1, 276:1, 284:1, 285:1, 286:1, 288:1, 293:1, 306:1, 309:1, 313:1, 317:1, 320:1};
  const cols = PR.map(([h,n]) => { const c = bx(s, X(h), 0, 0, .22, 1, .22, hl[n] ? '#ffd27a' : '#5ff2d6', {glow:1}); c.userData = {h, n, H:Y(n)}; c.visible = false; return c; });
  const hud = {hud:true, t:''}, cur = {t:'', p:V3(), hide:true};
  const L = days.map(([h,n]) => ({t:n + ' (UTC)', p:V3(X(h) + 1.6, 9.8, 0)}));
  const t0 = 2, t1 = 50, h0 = 9, h1 = 100.5;
  return {scene:s, cam:{fov:46}, labels:[hud, cur, ...L],
    film:{dur:56, steps:[[0,'After PR 144, the next four days: 176 merges, PR 145 to PR 320. Gold marks the big ones.'],[3,'Dec 16: the overnight ecosystem build (tickets T1 to T22), the Vaulter, the Eyrie Spire, then a fresh-animations pass for every creature.'],[15,'Dec 17: structures rebuilt, End Cobblestone and the End Furnace, the life value and wild dragons, the First’s wells, new biomes, and version 1.0.0 (PR 252), then the Inverted Shelf.'],[27,'Dec 18: the feature audit, the Hoard Crystal, C2ME, heal-spill XP, the 3D item pack, and the first maybes built: Pinstone and a Peeled made whole.'],[36,'Dec 19: the Elder Wyrm, the Onlooker, the Custodian, young dragons, the Breath Fen, First-sight, the Lattice Gates cut, the First’s table, small life and the advancements.'],[46,'Dec 20: fairer dragon, Keeper and Aberrant fights, gates that say where they lead, the guide book and creative tabs, and PR 320: nothing generated is empty.']],
      cam(t){ const h = h0 + (h1-h0)*seg(t,t0,t1), x = X(h); return {p:V3(x - 4, 7, 20), t:V3(x - 2, 4.5, 0)}; }},
    update(T){ const t = this.ft, nowH = t < t0 ? 0 : h0 + (h1-h0)*seg(t,t0,t1);
      let last = -1, count = 0;
      cols.forEach((c,i) => { const on = c.userData.h <= nowH; c.visible = on; if (on){ const g = Math.min(1, (nowH - c.userData.h)/.8); c.scale.y = Math.max(.001, c.userData.H*g); c.position.y = c.userData.H*g/2; last = i; count++; } });
      const p = last >= 0 ? PR[last] : null;
      hud.t = `Merged since PR 144: ${count} · latest #${p ? p[1] : 144}`;
      cur.hide = !p; if (p){ cur.t = '#' + p[1] + ' ' + p[2]; cur.p.set(X(p[0]), Y(p[1]) + 1.2, 0); }
    }};
};
}
