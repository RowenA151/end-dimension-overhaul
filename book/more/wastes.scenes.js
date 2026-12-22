// Scenes for the wastes area: WK.SC.<id> = () => ({scene, labels, cam, update, film, picks, ...}) using the kit in window.WK.
{
const W = window.WK;
const {TH, C, rng, hn, M, bx, VB, island, lights, V3, SC, ss, seg, kf, person, burst, showBurst, clock, atmos, beamBetween, beamMesh, lab, itemModel, pickScene} = W;
const {blk, bgeo, btex} = W;
function mobSample(k, t){
  if (k.length === 1 || t <= k[0][0]) return k[0][1];
  const z = k[k.length-1]; if (t >= z[0]) return z[1];
  let i = 0; while (k[i+1][0] < t) i++;
  const a = k[i], b = k[i+1], p0 = (k[i-1] || a)[1], p3 = (k[i+2] || b)[1], u = (t - a[0])/(b[0] - a[0]), u2 = u*u, u3 = u2*u;
  if (a[2] === 2) return a[1];
  if (a[2] === 1 || b[2] === 1) return a[1].map((x,j) => x + (b[1][j] - x)*u);
  return a[1].map((x,j) => .5*(2*x + (-p0[j] + b[1][j])*u + (2*p0[j] - 5*x + 4*b[1][j] - p3[j])*u2 + (-p0[j] + 3*x - 3*b[1][j] + p3[j])*u3));
}
function rig(id, o={}){
  const g = new TH.Group(), fix = new TH.Group(), root = new TH.Group();
  fix.rotation.y = Math.PI; root.scale.setScalar(1/16); fix.add(root); g.add(fix);
  const R = {g, M:null, D:null, v:o.v, last:null};
  R.variant = v => { R.v = v; if (!R.M) return; for (const n in R.M.bones) if (n.startsWith('var_')) R.M.bones[n].visible = n === 'var_' + v; };
  R.pose = list => {
    R.last = list; if (!R.M) return;
    for (const n in R.M.bones){ const b = R.M.bones[n], r = R.M.rest[n]; b.position.copy(r.p); b.rotation.copy(r.r); b.scale.set(1,1,1); }
    const rad = TH.MathUtils.degToRad;
    for (const [name, t0, w=1] of list){
      const a = R.D.anims.find(x => x.n === name); if (!a) continue;
      const t = a.loop === 'loop' ? ((t0 % a.len) + a.len) % a.len : Math.max(0, Math.min(t0, a.len));
      for (const b of a.bones){ const g2 = R.M.bones[b.n]; if (!g2) continue;
        if (b.ch.rotation){ const v = mobSample(b.ch.rotation, t); g2.rotation.x += rad(v[0])*w; g2.rotation.y += rad(v[1])*w; g2.rotation.z += rad(v[2])*w; }
        if (b.ch.position){ const v = mobSample(b.ch.position, t); g2.position.x += v[0]*w; g2.position.y += v[1]*w; g2.position.z += v[2]*w; }
        if (b.ch.scale){ const v = mobSample(b.ch.scale, t); g2.scale.set(1+(Math.max(v[0],1e-4)-1)*w, 1+(Math.max(v[1],1e-4)-1)*w, 1+(Math.max(v[2],1e-4)-1)*w); }
      }
    }
  };
  R.play = (name, t) => R.pose([[name, t]]);
  R.len = name => { const a = R.D && R.D.anims.find(x => x.n === name); return a ? a.len : 1; };
  W.mobLoad(id.split('@')[0], D => { if (!D) return; R.M = W.mobBuild(D, id, root); R.D = D; if (R.v) R.variant(R.v); R.pose(R.last || []); });
  return R;
}

// ---------- shared helpers ----------
const ang = (dx, dz) => Math.atan2(dx, dz);
// kf with the First's gait: each step a slow reach (most of the time) and a fast follow
function kfs(keys, t){
  if (t <= keys[0][0] || t >= keys[keys.length-1][0]) return kf(keys, t);
  let i = 1; while (keys[i][0] < t) i++;
  const a = keys[i-1][0], b = keys[i][0], n = Math.max(1, Math.round((b-a)/1.3)), u = (t-a)/(b-a)*n, k = Math.floor(u), f = u - k;
  const g = f < .77 ? .3*f/.77 : .3 + .7*(f-.77)/.23;
  return kf(keys, a + (k + g)/n*(b-a));
}
// moves a rig or a person along keys and turns it the way it goes; true while it moves
function go(o, keys, t, opt={}){
  const g = o.g || o, p = opt.step ? kfs(keys, t) : kf(keys, t); g.position.copy(p);
  const d = kf(keys, t+.15).sub(kf(keys, t-.15)); d.y = 0;
  const mv = d.lengthSq() > 4e-4;
  if (mv) g.rotation.y = ang(d.x, d.z); else if (opt.face) g.rotation.y = ang(opt.face.x - p.x, opt.face.z - p.z);
  return mv;
}
const turnTo = (o, q) => { const g = o.g || o; g.rotation.y = ang(q.x - g.position.x, q.z - g.position.z); };
function env(s, o={}){ lights(s, o.a ?? .72, o.d ?? .85); atmos(s, Object.assign({R:26, y0:-4, h:20, n:120, seed:5}, o)); return s; }
function scn(o){ return env(new TH.Scene(), o); }
const L = n => Array.from({length:n}, () => ({t:'', p:V3(), hide:true}));
const hideAll = Ls => Ls.forEach(l => { if (!l.hud) l.hide = true; });
// the blocks a First well site is built of (FirstWellPiece): plain colours stay only for XP orbs and glows
const ORB = '#c6ff6a', SEEP = 'seeped_sculk', SEEPV = '#9a6bff', BRICK = 'end_stone_bricks', BRICK2 = 'cracked_end_stone_bricks', CRY = 'crying_obsidian', WORN = 'worn_end_stone';
// Void Tears as the game draws them (EndOverhaulClient): the still-water texture tinted with the biome's water colour
// (the Wastes' navy by default), on a box of any size, lit faintly from within (scale and visibility animate as before)
function tearBox(g, x, y, z, w, h, d, col='#0e2a3a'){ const t = btex('v:water_still', true);
  const m = new TH.Mesh(new TH.BoxGeometry(1,1,1), new TH.MeshLambertMaterial({map:t, color:col, emissive:new TH.Color(col), emissiveMap:t, emissiveIntensity:.55, transparent:true, opacity:.92}));
  m.position.set(x,y,z); m.scale.set(w,h,d); g.add(m); return m; }
// the breath storm as the mod draws it (BreathSky): each cloud box a see-through box whose every face is the soft
// square of its storm_puff sprite, so edges are soft and overlaps build up density (position, scale and opacity animate as before)
let CHIP = null;
function storm(list){
  if (!CHIP){ CHIP = new TH.BoxGeometry(1,1,1); const uv = CHIP.attributes.uv; for (let i=0;i<uv.count;i++) uv.setX(i, .5 + uv.getX(i)*.5); }
  list.forEach(m => { const o = m.material; m.geometry = CHIP; m.material = new TH.MeshBasicMaterial({map:W.btex('m:env/storm_puff'), color:o.color.clone(), transparent:true, opacity:Math.min(1, o.opacity*1.5), depthWrite:false}); m.material.userData.base = o.color.clone(); });
  return list;
}
// half a block (a slab) of a full block that sat as a 1 by 0.5 by 1 box centred at y
const SLAB = {end_stone_bricks:'end_stone_brick_slab', cracked_end_stone_bricks:'end_stone_brick_slab', purpur_block:'purpur_slab'};
const slab = (g, x, y, z, c) => blk(g, SLAB[c] || c, x, y + .25, z);
function orb(g, s=.26){ const o = new TH.Group(); bx(o,0,0,0,s,s,s,ORB,{glow:1}); bx(o,0,0,0,s*1.9,s*1.9,s*1.9,'#7cff3a',{glow:1,op:.25,add:1}); g.add(o); return o; }
// a Void Well: rim, the glowing pool, and its heart
function wellAt(vb, x, y, z){ for (let dx=-2;dx<=2;dx++) for (let dz=-2;dz<=2;dz++){ const d = Math.hypot(dx,dz); if (d < 2.6){ if (d > 1.8) vb.add(x+dx,y,z+dz,BRICK); else if (dx || dz) vb.add(x+dx,y,z+dz,'void_well'); } } }
// chorus the First have planted by their well over many days: three rows of cut stubs in furrowed End Stone, the rows'
// ends frayed and a stub here and there pulled, each row keeping its middle stub; some stubs carry a flower
const FURROW = WORN, STUB = 'chorus_plant', STUBF = 'chorus_flower', BONE = 'bone_block', SLATE = 'cobbled_void_slate';
function cropPatch(vb, g, cx, cz, seed=1, y=0){
  for (let v=-2; v<=2; v++) for (let u=-2; u<=2; u++){
    const x = cx+u, z = cz+v;
    if (v % 2) { vb.add(x,y,z,FURROW); continue; }
    if (Math.abs(u) === 2 && hn(u,v,seed+840) < .5) continue;
    const r = hn(u,v,seed+850);
    if (r < .25 && u !== 0) continue;
    bx(g, x, y+.85, z, .42, .7, .42, STUB);
    if (r > .7) blk(g, STUBF, x, y+1.48, z, {s:.55});
  }
}
// a whole First well site round its Heart (Heart at the origin), as the mod builds one since 1.0.0: the well in a
// worn rim with stones missing and a few stubs standing, a frayed apron, starter cairns (the first is its totem), a
// chorus they planted since, weathered fragments of something older, small markers and worn footpaths out to all of it.
// No houses. With build:false, only the island, the well and its Heart. Returns where things stand.
function village(s, o={}){
  const vb = new VB(), R = o.r || 13, seed = o.seed || 5, built = o.build !== false;
  const P = {well:V3(0,.5,0), totem:V3(-8,.5,-4), cairn:V3(2,.5,-7), patch:V3(6,.5,-7), waymark:V3(-5,.5,-10), apart:V3(9,.5,6)};
  const tops = new Map(), K = (x,z) => x+','+z, inWell = (x,z) => Math.max(Math.abs(x),Math.abs(z)) <= 2;
  if (built){
    // the apron: worn stone, cracked paving and a little void slate, fraying out within five blocks
    for (let x=-5; x<=5; x++) for (let z=-5; z<=5; z++){ const d = Math.hypot(x,z); if (inWell(x,z) || d > 5.2 || hn(x,z,seed+30) < (d-2.5)/3.2) continue; const r = hn(z,x,seed+31); if (r < .85) tops.set(K(x,z), r < .45 ? WORN : r < .7 ? BRICK2 : SLATE); }
    // worn footpaths from the rim to every cairn, fragment, marker and the patch
    for (const [ex,ez] of [[-8,-4],[2,-7],[-3,8],[5,-4],[-10,4],[9,2],[2,-10],[-7,-7],[10,-2],[-1,10],[-5,-10]]){
      const n = Math.ceil(Math.hypot(ex,ez)), w0 = (hn(ex,ez,seed) - .5)*1.6;
      for (let i=0; i<=n; i++){ const u = i/n, w = Math.sin(u*Math.PI)*w0, x = Math.round(ex*u - ez/n*w), z = Math.round(ez*u + ex/n*w); if (inWell(x,z) || tops.has(K(x,z))) continue; const r = hn(x,z,seed+40); tops.set(K(x,z), r < .45 ? WORN : r < .7 ? BRICK : r < .85 ? SLATE : WORN); }
    }
    // sculk where the First have stood: by the cairns and the patch
    for (const [x,z] of [[-7,-3],[-9,-5],[3,-6],[3,-9],[-2,7],[1,3],[7,-2]]) if (hn(x,z,seed+50) > .25) tops.set(K(x,z), C.sculk);
  }
  island(vb,0,0,0,R,(x,z,n,d) => inWell(x,z) ? null : tops.get(K(x,z)) || (hn(x,z,seed+3) > .97 && d < R-2 && d > 3.5 ? C.sculk : C.es),seed);
  // the well: a 3 by 3 pool on an obsidian floor, in a rim of end stone bricks with stones missing
  for (let x=-1; x<=1; x++) for (let z=-1; z<=1; z++){ vb.add(x,-1,z,C.obs); if (x || z) vb.add(x,0,z,'void_well'); }
  for (let x=-2; x<=2; x++) for (let z=-2; z<=2; z++){ if (!(Math.abs(x) === 2 || Math.abs(z) === 2)) continue; const r = hn(x,z,seed+60); vb.add(x,0,z, r < .18 ? C.es : r < .45 ? BRICK2 : BRICK); }
  for (const [x,z] of [[2,2],[-2,2],[2,-2],[-2,-2]]){ const r = hn(x,z,seed+70); if (r < .4) continue; vb.add(x,1,z, r < .7 ? 'end_stone_brick_wall' : C.pur2); if (r > .9) vb.add(x,2,z,'end_stone_brick_wall'); }
  if (built){
    // the starter cairns, the first of them its totem, topped with a withered chorus flower
    const stack = (x,z,h) => { const cols = [C.es, C.obs, C.pur, BONE, C.es, C.obs]; for (let k=0; k<h; k++) vb.add(x,1+k,z, cols[(k + Math.abs(x*7+z*3)) % cols.length]); };
    stack(-8,-4,o.totem ?? 4); stack(2,-7,3); stack(-3,8,2);
    cropPatch(vb, s, P.patch.x, P.patch.z, seed);
    // weathered fragments of something older: a broken wall, a fallen purpur pillar, an obsidian slab leaning on crying obsidian, old paving
    [[3,1],[4,2],[5,2],[6,1]].forEach(([z,h],k) => { for (let y=1; y<=h; y++) vb.add(-10,y,z, hn(k,y,seed+80) < .3 ? C.pur : hn(y,k,seed+81) < .5 ? BRICK2 : BRICK); });
    slab(s,-10,1.75,6,BRICK);
    vb.add(9,1,1,C.pur2); for (const z of [2,3,4]) vb.add(9,1,z,C.pur2);
    vb.add(-7,1,-7,C.obs); vb.add(-7,2,-7,CRY); const lean = bx(s,-6.3,1.6,-7,.5,2.2,1,C.obs); lean.rotation.z = .45;
    for (const [x,z] of [[1,-10],[2,-10],[3,-10],[2,-11]]) vb.add(x,0,z,BRICK); slab(s,2,.75,-10,BRICK2);
    // small markers: a brick pile under a purpur slab, a bone-capped stone, an End Rod waymark
    vb.add(10,1,-2,BRICK); slab(s,10,1.75,-2,C.pur);
    vb.add(-1,1,10,C.obs); vb.add(-1,2,10,BONE);
    vb.add(-5,1,-10,'end_stone_brick_wall'); blk(s,'end_rod',-5,2,-10);
  }
  if (o.vb) o.vb(vb);
  vb.build(s);
  // the totem's next block, for a scene that shows it raised (hidden until then)
  P.grow = bx(s, -8, 1 + (o.totem ?? 4), -4, 1, 1, 1, C.pur); P.grow.visible = false;
  P.heart = blk(s,'well_heart',0,.2,0);
  P.pulse = (T, k=0) => { const h = .9 + Math.sin(T*2)*.12 + k; P.heart.scale.set(.6*h,.6*h,.6*h); P.heart.rotation.y = T*.6; };
  return P;
}
// a First role on the mod's own model; a plain First when role is ''
const first = role => rig(role ? 'the-first@' + role : 'the-first');
// what a First does this frame: the reach-and-follow walk while it moves, else its idle
const firstAct = (R, mv, t, idle='idle') => R.play(mv ? 'stretch_walk' : idle, t);
// a Rift Gate half: a purpur frame round a pane, cracked or whole
function gateObj(g, x, y, z){ const G = new TH.Group(); G.position.set(x,y,z); g.add(G); bx(G,0,1,0,1.2,2.2,.4,C.pur); const pane = bx(G,0,1,.02,.8,1.8,.42,'#b77dff',{glow:1}); const cr = [bx(G,.1,1.3,.23,.06,.9,.02,'#1a1024'),bx(G,-.15,.7,.23,.5,.06,.02,'#1a1024'),bx(G,.2,.6,.23,.06,.5,.02,'#1a1024')]; G.userData.set = ok => { pane.material = M(ok ? '#b77dff' : '#3a2a4a', ok ? {glow:1} : {}); cr.forEach(c => c.visible = !ok); }; return G; }
const pop = (m, p, k, sz=.6) => { showBurst(m, p, k); m.scale.setScalar((.3 + k*1.6)*sz); };
const pour = (g, n, col) => Array.from({length:n}, () => bx(g,0,0,0,.14,.14,.14,col,{glow:1}));
const streamAt = (ps, a, b, t, T, on, wob=.15) => ps.forEach((p,i) => { const u = ((T*1.3 + i/ps.length) % 1); p.visible = on; p.position.copy(a).lerp(b,u); p.position.y += Math.sin(u*Math.PI)*.6; p.position.x += Math.sin(T*5+i)*wob; });

// ---------- the Wastes: the XP economy ----------
SC.wastes_xp = () => {
  const s = scn({seed:61, col:'#9ee35a', biome:'first_margin'});
  const altar = V3(6,1,8), gate = V3(8,.5,9);
  const P = village(s, {seed:12, vb: vb => { vb.add(altar.x,altar.y,altar.z,'xp_altar'); }});
  const altarTop = bx(s, altar.x, altar.y+.52, altar.z, .7,.06,.7, '#9ee35a', {glow:1});
  const G = gateObj(s, gate.x, gate.y, gate.z); G.rotation.y = -.8; G.userData.set(false);
  const wk = first('wellkeeper'), ga = first('gatherer'), me = first('mender'); [wk,ga,me].forEach(r => s.add(r.g));
  const pl = person(); s.add(pl);
  const xb = itemModel('xp-bottle',.05), xb2 = itemModel('xp-bottle',.05), fl = itemModel('first-liquid',.05), bp = itemModel('broken-portal',.05), rp = itemModel('portal',.05); s.add(xb, xb2, fl, bp, rp);
  const splash = burst(s,'#9ee35a'), splash2 = burst(s,'#58e2c8'), mend = burst(s,'#c58cff'), eat = burst(s,'#9ee35a');
  const stray = [[-7,8.6],[-6.2,9.3],[-7.6,9.6],[-6.6,8],[-5.8,8.8]].map(([x,z]) => { const o = orb(s); o.userData.h = V3(x,.75,z); return o; });
  const strm = pour(s, 14, ORB);
  const seep = [[5,6],[4,7],[4,8],[5,9],[6,10],[7,6],[3,8],[6,6]].map(([x,z],i) => { const m = new TH.Group(); m.position.set(x,.52,z); bx(m,0,0,0,1.01,.06,1.01,SEEP); s.add(m); m.userData.i = i; return m; });
  const drip = pour(s, 6, '#58e2c8');
  const Ls = L(6), hud = {t:'', p:V3(), hud:true}; Ls.push(hud);
  const plK = [[0,11,.5,11],[3,11,.5,11],[6,3.6,.5,3.4],[30,3.6,.5,3.4],[33,8,.5,-3.3],[36.5,8,.5,-3.3],[39,4.2,.5,6.6],[50,4.2,.5,6.6]];
  const gaK = [[0,-9,.5,-3],[16,-9,.5,-3],[21,-6.8,.5,7.6],[23.5,-6.8,.5,7.6],[28.5,-2.6,.5,2.2],[50,-2.6,.5,2.2]];
  return {scene:s, cam:{fov:50}, labels:Ls,
    film:{dur:50, steps:[
      [0,'No trading screens out here. The First’s lands run on experience, and you can watch it move.'],
      [4,'Throw a Bottle o’ Enchanting into the Void Well. Usually it is simply taken.'],
      [7.5,'One time in four the well answers with a bottle of First Liquid. A kinder well answers more often.'],
      [10.5,'Then the well rests for a day. Bottles thrown meanwhile float back out unspent, so an XP farm can’t mint liquid.'],
      [14,'Orbs left lying become strays: 2,400 ticks old, no player within 8 blocks, not a death drop.'],
      [16.5,'The Gatherer goes for them, anywhere within 32 blocks of its well.'],
      [21,'It takes them into its hands, where they glow green…'],
      [24,'…carries them home, and pours them into the well in a stream you can follow. Its well’s rest is halved.'],
      [30.5,'First Liquid is the currency. The Mender takes one bottle to repair a Broken Rift Gate.'],
      [36.5,'Or pour it within 6 blocks of an XP Altar: Seeped Sculk spreads over 8 connected blocks.'],
      [41,'The altar eats 8 sculk for a repair, so one bottle is one repair’s fuel.'],
      [45,'Bottles in, liquid out, sculk eaten, gates mended. The XP never leaves the Wastes; it changes shape.']],
      cam(t){ return {p:kf([[0,20,16,24],[4,10,7,14],[10,8,6,12],[14,-2,7,18],[17,-15,10,16],[23,-12,9,16],[29,-1,5,10],[31,12,7,4],[35,13,6,2],[37,12,7,14],[43,10,6,15],[46,16,16,22],[50,20,18,24]],t),
        t:kf([[0,0,1,0],[4,1,1,1],[10,2,1.5,2],[14,-6,1,8],[17,-7,1.5,5],[23,-5,2,5],[29,-1,1,1],[31,8,2,-4],[35,8,1.5,-4],[37,6,1,8],[43,6,1,8],[46,1,1,2],[50,0,1,0]],t)}; }},
    update(T){
      const t = this.ft; hideAll(Ls); P.pulse(T, (t>6.6&&t<7.6) || (t>28&&t<30) ? .5 : 0);
      // player
      const pm = go(pl, plK, t); pl.userData.walk(T, pm); if (!pm) turnTo(pl, t < 31 ? P.well : t < 37 ? me.g.position : altar);
      // the Wellkeeper keeps to its well
      const wa = T*.12; wk.g.position.set(Math.cos(wa)*3.4, .5, Math.sin(wa)*3.4); wk.g.rotation.y = ang(-wk.g.position.x, -wk.g.position.z); wk.play('idle', T);
      // bottle in
      const hand = pl.position.clone().add(V3(0,1.6,0));
      const u1 = seg(t,6,7.4); xb.visible = t > 5.8 && t < 7.4; xb.position.copy(hand).lerp(V3(0,.6,0),u1); xb.position.y += Math.sin(u1*Math.PI)*2.5; xb.rotation.set(T*4,T*3,0);
      showBurst(splash, V3(0,.3,0), (t-7.3)/.8);
      const u2 = seg(t,8,10); fl.visible = t > 7.8 && t < 36.6 || (t >= 36.6 && t < 38.6); 
      if (t < 10) { fl.position.copy(V3(0,.4,0)).lerp(hand,u2); fl.position.y += Math.sin(u2*Math.PI)*2.2; } else if (t < 36.6) fl.position.copy(pl.position).add(V3(.45,1.1,.2)); else { fl.position.copy(pl.position).add(V3(.6,1.7,.6)); fl.rotation.z = -seg(t,36.6,37.2)*1.8; fl.scale.setScalar(1 - seg(t,37.8,38.6)); }
      if (t < 36.6) fl.rotation.y = T;
      const u3 = seg(t,10.6,11.8), u4 = seg(t,12,13.6); xb2.visible = t > 10.6 && t < 14.5; xb2.rotation.set(T*4,T*3,0);
      if (t < 12) { xb2.position.copy(hand).lerp(V3(0,.6,0),u3); xb2.position.y += Math.sin(u3*Math.PI)*2.5; } else { xb2.position.copy(V3(0,.6,0)).lerp(V3(2.2,.8,2.8),u4); xb2.position.y += Math.sin(u4*Math.PI)*2; }
      // the Gatherer
      const gm = go(ga, gaK, t, {step:true, face:P.well}); firstAct(ga, gm, t, t > 28.5 && t < 30.5 ? 'offering' : 'consider');
      const gh = ga.g.position.clone().add(V3(Math.sin(ga.g.rotation.y)*.6, 2.3, Math.cos(ga.g.rotation.y)*.6));
      stray.forEach((o,i) => { const u = seg(t, 21+i*.35, 22+i*.35); o.visible = t < 28.6; if (t < 21+i*.35) { o.position.copy(o.userData.h); o.position.y += Math.sin(T*2+i)*.08; o.scale.setScalar(1 + (t > 14 ? Math.sin(T*6)*.15 : 0)); } else { o.position.copy(o.userData.h).lerp(gh, u); if (u >= 1) o.position.add(V3(Math.sin(T*3+i)*.3, Math.cos(T*2+i)*.2, Math.cos(T*3+i)*.3)); o.scale.setScalar(u >= 1 ? .7 : 1); } });
      streamAt(strm, gh, V3(0,.2,0), t, T, t > 28.4 && t < 30.6, .05);
      // the Mender
      me.g.position.set(8,.5,-5.6); me.g.rotation.y = 0; me.play(t > 33.4 && t < 35.4 ? 'offering' : 'idle', t > 33.4 ? t-33.4 : T);
      bp.visible = t > 32.4 && t < 34.6; bp.position.copy(pl.position).add(V3(0,1.5,0)).lerp(V3(8,2.4,-4.8), seg(t,33,34.2)); bp.rotation.y = T;
      showBurst(mend, V3(8,2.4,-4.8), (t-34.4)/.8);
      rp.visible = t > 34.6 && t < 37; rp.position.copy(V3(8,2.4,-4.8)).lerp(pl.position.clone().add(V3(0,1.6,0)), seg(t,34.8,35.8)); rp.rotation.y = T;
      // Seeped Sculk at the altar, then the altar eats it
      drip.forEach((d,i) => { const u = ((T*1.6 + i/6) % 1); d.visible = t > 37 && t < 38.6; d.position.copy(pl.position).add(V3(.8,1.4 - u*1.3,.8)); });
      seep.forEach((m,i) => { const k = seg(t, 37.4 + i*.22, 37.7 + i*.22), e = seg(t, 41 + i*.18, 42 + i*.18); m.visible = k > 0 && e < 1; m.scale.set(k*(1-e)+.001, 1, k*(1-e)+.001); m.position.y = .52 + e*.6; });
      showBurst(eat, altar.clone().add(V3(0,.8,0)), (t-42.6)/.9); altarTop.material = M(t > 41 && t < 44 ? '#efffb0' : '#9ee35a', {glow:1});
      G.userData.set(t > 43.4); pop(splash2, gate.clone().add(V3(0,1,0)), (t-43.4)/.9);
      // labels
      lab(Ls,0,'Void Well',0,2,-2.4); Ls[0].hide = t > 14 && t < 30;
      if (t > 7.8 && t < 14) lab(Ls,1, t < 10.5 ? 'First Liquid (1 in 4)' : 'Floats back: the well rests', t < 10.5 ? fl.position.clone().add(V3(0,.9,0)) : xb2.position.clone().add(V3(0,.9,0)));
      if (t > 13.5 && t < 21) lab(Ls,2,'Stray XP orbs', -6.6,2,8.8);
      if (t > 15.5 && t < 31) lab(Ls,3, t < 17 ? 'Gatherer, by the totem' : 'Gatherer', ga.g.position.clone().add(V3(0,4.7,0)));
      if (t < 4) lab(Ls,2,'Totem', P.totem.clone().add(V3(0,5.4,0)));
      if (t > 30 && t < 33) lab(Ls,2,'Planted chorus', P.patch.clone().add(V3(0,2.2,0)));
      if (t > 30 && t < 37) lab(Ls,3,'Mender', 8,5.2,-5.6);
      if (t > 33.8 && t < 36.5) lab(Ls,4,'Broken Rift Gate, mended', 8,3.6,-4.2);
      if (t > 37 && t < 41.5) lab(Ls,4,'Seeped Sculk', 4.5,1.4,8.5);
      if (t > 41 && t < 50) lab(Ls,5, t < 43.4 ? 'XP Altar eats 8 sculk' : 'Rift Gate repaired', t < 43.4 ? altar.clone().add(V3(0,1.4,0)) : gate.clone().add(V3(0,3,0)));
      if (t < 4) lab(Ls,4,'Wellkeeper', wk.g.position.clone().add(V3(0,4.7,0)));
      hud.t = t < 10.5 ? 'Well: ready' : t < 29.5 ? 'Well resting · 24,000 ticks' : t < 37 ? 'Well resting · 12,000 ticks (Gatherer)' : 'Bottles of First Liquid: ' + (t < 38.6 ? 1 : 0);
    }};
};


// a First well living one Overworld day
SC.wastes_day = () => {
  const s = scn({seed:71, col:'#7cf0d8', biome:'first_margin'});
  const tearP = V3(-11,.5,-7);
  const P = village(s, {seed:19, r:14});
  const tear = W.tearModel(); tear.position.copy(tearP); tear.rotation.y = .9; s.add(tear);
  const cloud = W.cloudBoxes(s, 7, 5, 1.2, '#2a8f80', .07, 5, 2.6);
  const R = {wk:first('wellkeeper'), me:first('mender'), ga:first('gatherer'), wf:first('wayfinder'), mo:first('mourner'), el:first('elder')};
  Object.values(R).forEach(r => s.add(r.g));
  const motes = [0,1,2,3,4].map(i => { const m = W.moteModel(); m.scale.setScalar(1.6); s.add(m); return m; });
  const riteMote = W.moteModel(); riteMote.scale.setScalar(1.6); s.add(riteMote);
  const glow = bx(s, P.totem.x, 2.6, P.totem.z, 1.6, 4.6, 1.6, '#7cf0d8', {glow:1, op:.2, add:1});
  const carry = bx(s, 0, 0, 0, .5, .5, .5, C.pur);
  const strays = [[-3,11],[-2,12],[-4,11.6]].map(([x,z]) => { const o = orb(s,.22); o.position.set(x,.75,z); return o; });
  // the Overworld clock the First keep: a dial over the well
  const dial = new TH.Group(); dial.position.set(0,15,-16); s.add(dial);
  for (let i=0;i<12;i++) bx(dial,Math.sin(i/12*6.283)*3.4,Math.cos(i/12*6.283)*3.4,0,.18,.18,.1,'#8a7ab8',{glow:1}); const arm = new TH.Group(); dial.add(arm);
  const sun = bx(arm,0,2.6,0,1.2,1.2,.2,'#ffd27a',{glow:1}), moon = bx(arm,0,-2.6,0,1,1,.2,'#e8e6ff',{glow:1});
  const K = {
    ga:[[0,-9,.5,-2.6],[6,-9,.5,-2.6],[11,-3,.5,11],[13,-3,.5,11],[17,-2.4,.5,2],[19,-2.4,.5,2],[23,-9,.5,-2.6],[40,-9,.5,-2.6]],
    wf:[[0,-4,.5,-8.5],[9,-4,.5,-8.5],[13.5,-9.5,.5,-5.4],[19,-9.5,.5,-5.4],[23,-4,.5,-8.5],[40,-4,.5,-8.5]],
    me:[[0,8.6,.5,-5],[29,8.6,.5,-5],[31,8.8,.5,-8.4],[35,8.8,.5,-8.4],[37,8.6,.5,-5],[40,8.6,.5,-5]],
    el:[[0,3,.5,-2.6],[19.5,3,.5,-2.6],[21.5,-6,.5,-2.6],[25.5,-6,.5,-2.6],[27.5,3,.5,-2.6],[40,3,.5,-2.6]]
  };
  // where they stepped: sculk left behind (about one block in twenty steps)
  const trail = [];
  for (const k of ['ga','wf','me']) for (let t=0.6; t<40; t+=.9){ const a = kfs(K[k],t), b = kfs(K[k],t+.3); if (a.distanceTo(b) < .05 || hn(t*7,k.length,3) > .55) continue; const vein = hn(t,k.length*9,5) > .3; const m = bx(s, Math.round(a.x), vein ? .52 : .5, Math.round(a.z), 1.01, vein ? .04 : 1.01, 1.01, C.sculk); m.visible = false; trail.push([t, m]); }
  const Ls = L(7), hud = {t:'', p:V3(), hud:true}; Ls.push(hud);
  return {scene:s, cam:{fov:48}, labels:Ls,
    film:{dur:40, steps:[
      [0,'Six First round their Void Well, one of each role. A new well starts with 2 to 5; a restored Hollow or a Peeled brings more. No houses: a worn rim, cairns and old stones.'],
      [5,'The Wellkeeper never goes more than 5 blocks from the well. Offerings only count while it is there.'],
      [9,'The Gatherer goes looking for orbs that have lain unclaimed, up to 32 blocks out, and pours them into the well.'],
      [13.5,'The Wayfinder walks out to a Dimensional Tear. Three wanders in ten head for a tear within 32 blocks, never past the First’s own bounds.'],
      [17,'Every step is a reach and a follow: the limbs stretch out slowly for 20 ticks, then the body catches up in 6.'],
      [20,'Every half day the Elder holds a rite at the well’s totem. It glows, and something comes: here, a Void Mote.'],
      [26,'Where they walk, sculk follows: veins mostly, and now and then a whole block of it.'],
      [28.5,'Night. The First are kinder after dark: generosity +0.3, and a full moon adds up to 0.2 more.'],
      [31,'The Mender tends the chorus they planted, and the Gatherer sets one more block on the totem. A well raises at most 4 blocks a day, so its cairns grow over days.'],
      [36.5,'Dawn again. Motes gather at the well, up to 8 within 32 blocks.']],
      cam(t){ return {p:kf([[0,22,18,26],[5,9,9,12],[9,-16,12,20],[13.5,-1,9,5],[17,-10,7,11],[20,-1,10,9],[25,-1,10,9],[26.5,4,20,18],[28.5,14,14,22],[31.5,15,17,6],[35.5,15,17,6],[36.5,24,18,24],[40,22,18,26]],t),
        t:kf([[0,0,2,0],[5,0,2,0],[9,-5,2,5],[13.5,-10,3,-7],[17,-3,2.5,3],[20,-7,2.5,-3.5],[25,-7,2.5,-3.5],[26.5,-3,0,2],[28.5,0,6,-5],[31.5,-1,1.5,-6],[35.5,-1,1.5,-6],[36.5,0,2,0],[40,0,2,0]],t)}; }},
    update(T){
      const t = this.ft; hideAll(Ls); P.pulse(T, t > 24.6 && t < 25.6 ? .4 : 0);
      const hour = (6 + t/40*24) % 24, night = hour > 19 || hour < 5;
      arm.rotation.z = -(hour - 12)/24*Math.PI*2; sun.material = M('#ffd27a',{glow:1});
      hud.t = `Overworld ${String(Math.floor(hour)).padStart(2,'0')}:00 · generosity ${night ? '+0.3 (night)' : '+0.0'}`;
      const wa = T*.1; R.wk.g.position.set(Math.cos(wa)*3.6,.5,Math.sin(wa)*3.6); R.wk.g.rotation.y = ang(-Math.sin(wa), Math.cos(wa)); R.wk.play('stretch_walk', T);
      const build = t > 31.5 && t < 34;
      for (const k of ['ga','wf','me']){ const mv = go(R[k], K[k], t, {step:true, face:k==='wf'?tearP:k==='ga'&&t>23?P.totem:k==='me'&&t>31?P.patch:P.well}); firstAct(R[k], mv, t, k==='ga' && (t > 17 && t < 19 || build) ? 'offering' : k==='wf' && t > 14 && t < 19 ? 'listen' : 'consider'); }
      const rite = t > 22 && t < 25.5, em = go(R.el, K.el, t, {step:true, face:t > 20 && t < 26 ? P.totem : P.well}); firstAct(R.el, em, t, rite ? 'offering' : 'consider');
      glow.visible = rite; glow.material.opacity = .12 + Math.sin(T*5)*.08;
      const ru = seg(t,23.2,24.4), rv = seg(t,24.4,27); riteMote.visible = t > 23.2 && t < 27; riteMote.position.copy(P.totem).add(V3(0,5.4 + ru*.8,0)).lerp(V3(0,2.4,0), rv); riteMote.userData.anim(T);
      carry.visible = t > 30.5 && t < 33.2; carry.position.copy(R.ga.g.position).add(V3(Math.sin(R.ga.g.rotation.y)*.6, 2.2, Math.cos(R.ga.g.rotation.y)*.6)).lerp(P.grow.position, seg(t,32.4,33.2));
      P.grow.visible = t > 33.2;
      R.mo.g.position.set(10,.5,6); R.mo.g.rotation.y = ang(1,.6); R.mo.play('mourn', T % 5);
      motes.forEach((m,i) => { const a = T*.2 + i*1.25, r = i < 2 ? 2.2 : 5 + Math.sin(T*.3+i); const c = i < 2 ? R.el.g.position : V3(0,0,0); m.position.set(c.x + Math.cos(a)*r, (i < 2 ? 4.4 : 2.4) + Math.sin(T+i)*.4, c.z + Math.sin(a)*r); m.userData.anim(T); m.visible = i < 2 || t > 30 || i < 3; });
      cloud.forEach(c => { c.position.x += Math.sin(T*.3 + c.position.z)*.004; });
      tear.userData.anim(T);
      strays.forEach((o,i) => { o.visible = t < 12.2 + i*.3; o.position.y = .75 + Math.sin(T*2+i)*.08; });
      trail.forEach(([ti,m]) => m.visible = t > ti);
      lab(Ls,0,'Wellkeeper', R.wk.g.position.clone().add(V3(0,4.6,0))); Ls[0].hide = t > 9 && t < 28.5;
      if (t > 8 && t < 17) lab(Ls,1,'Gatherer', R.ga.g.position.clone().add(V3(0,4.6,0)));
      if (t > 12.5 && t < 20) lab(Ls,2,'Wayfinder', R.wf.g.position.clone().add(V3(0,4.6,0)));
      if (t > 12.5 && t < 20) lab(Ls,3,'Dimensional Tear', tearP.clone().add(V3(0,5.2,0)));
      if (t > 20 && t < 26) { lab(Ls,1,'Elder: the rite', R.el.g.position.clone().add(V3(0,5.6,0))); lab(Ls,2,'Totem', P.totem.clone().add(V3(0,6,0))); }
      if (t > 23.4 && t < 26) lab(Ls,3,'A Void Mote comes', riteMote.position.clone().add(V3(0,1.2,0)));
      if (t > 26 && t < 28.5) lab(Ls,4,'Sculk trail', -5,1,5);
      if (t > 28.5 && t < 31) { lab(Ls,5,'Mourner, apart', 10,4.8,6); lab(Ls,4,'Overworld time, which the First keep', 0,19.2,-16); }
      if (t > 31 && t < 36) { lab(Ls,5,'Mender at the planted chorus', R.me.g.position.clone().add(V3(0,4.6,0))); lab(Ls,6, t < 33.2 ? 'Gatherer carries a block' : 'The totem, a block taller', t < 33.2 ? R.ga.g.position.clone().add(V3(0,4.6,0)) : P.totem.clone().add(V3(0,6.4,0))); }
      if (t < 5 || t > 36.5) lab(Ls,6,'Void Well', 0,1.8,-2.4);
    }};
};


// each role of the First as a short film
SC.wastes_roles = () => {
  const s = scn({seed:81, col:'#7cf0d8', biome:'first_margin'});
  const defs = {
    wellkeeper:{name:'Wellkeeper', cam:{t:V3(0,2,0), d:22}, build(g){
      this.P = village(g, {seed:3, r:10, build:false});
      this.wk = first('wellkeeper'); this.ga = first('gatherer'); this.nk = first('wellkeeper'); this.f2 = first('mender'); [this.wk,this.ga,this.nk,this.f2].forEach(r => g.add(r.g));
      this.pl = person(); g.add(this.pl); this.it = itemModel('debris',.05); this.it2 = itemModel('debris',.05); this.out = itemModel('first-liquid',.05); g.add(this.it, this.it2, this.out);
      this.b1 = burst(g,'#58e2c8'); this.b2 = burst(g,'#5ff2d6');
    }, film:{dur:24, steps:[[0,'One per well: the Wellkeeper, tallest of them, a bowl of First Liquid in its hands. It never strays more than 5 blocks from the well.'],[2.5,'Throw in an offering while it stands there and the well answers. Ancient Debris usually brings First Liquid.'],[7,'If the Wellkeeper dies, or turns Aberrant, the well goes quiet.'],[10,'For a day (24,000 ticks) every offering floats back out, unspent.'],[14.5,'Then another First takes the role: one holding a repeated role first, else one with none, never the Elder unless it is the last.'],[19.5,'Offerings count again.']],
      cam:t => ({p:kf([[0,9,8,13],[7,6,6,10],[14,-10,8,10],[19,7,7,12],[24,9,8,13]],t), t:kf([[0,0,2,0],[7,2,2,0],[14,-3,2,1],[24,0,2,0]],t)})},
    upd(t,T,Ls){ hideAll(Ls); this.P.pulse(T, t > 4 && t < 5 || t > 21 && t < 22 ? .5 : 0);
      const dead = t > 7, sw = t > 16.5;
      this.wk.g.position.set(2.6,.5,-1.5); turnTo(this.wk, V3(0,0,0)); this.wk.play(dead ? 'death' : 'idle', dead ? t-7 : T); this.wk.g.visible = t < 10.5;
      const gm = go(this.ga, [[0,-6,.5,4],[14.5,-6,.5,4],[16.5,-2.6,.5,1.6],[24,-2.6,.5,1.6]], t, {step:true, face:V3(0,0,0)}); firstAct(this.ga, gm, t-14.5, 'consider'); this.ga.g.visible = !sw;
      this.nk.g.visible = sw; this.nk.g.position.copy(this.ga.g.position); this.nk.g.rotation.y = this.ga.g.rotation.y; this.nk.play('idle', T);
      pop(this.b2, V3(-2.6,2,1.6), (t-16.5)/.8);
      this.f2.g.position.set(5,.5,4); turnTo(this.f2, V3(0,0,0)); this.f2.play(t > 7 && t < 12 ? 'mourn' : 'consider', T);
      this.pl.position.set(4,.5,-6); turnTo(this.pl, V3(0,0,0)); this.pl.userData.walk(T,false);
      const h = V3(4,2,-6), u = seg(t,2.8,4); this.it.visible = t > 2.8 && t < 4; this.it.position.copy(h).lerp(V3(0,.5,0),u); this.it.position.y += Math.sin(u*Math.PI)*2; this.it.rotation.set(T*3,T*2,0);
      pop(this.b1, V3(0,.4,0), (t-4)/.8);
      const v = seg(t,5,6.5); this.out.visible = t > 5 && t < 7.5; this.out.position.copy(V3(0,.5,0)).lerp(h,v); this.out.position.y += Math.sin(v*Math.PI)*2; this.out.rotation.y = T;
      const thr = t < 19.6 ? [10.6,11.6,12.4,14] : [19.6,20.6,0,0], u2 = seg(t,thr[0],thr[1]), u3 = seg(t,thr[2],thr[3]);
      this.it2.visible = (t > 10.6 && t < 14) || (t > 19.6 && t < 20.8); this.it2.rotation.set(T*3,T*2,0);
      if (t < 12.4 || t > 19.6) { this.it2.position.copy(h).lerp(V3(0,.5,0),u2); this.it2.position.y += Math.sin(u2*Math.PI)*2; } else { this.it2.position.copy(V3(0,.5,0)).lerp(V3(2.5,.8,-3.5),u3); this.it2.position.y += Math.sin(u3*Math.PI)*2; }
      if (t < 10.5) lab(Ls,0, dead ? 'Wellkeeper killed' : 'Wellkeeper', 2.6,4.8,-1.5);
      if (t > 10 && t < 16.5) lab(Ls,1,'Well quiet: offerings float back', 0,2.4,0);
      Ls[7].t = t < 7 ? 'Well: answering' : t < 16.5 ? 'Well quiet · 24,000 ticks' : 'Well: answering';
      if (t > 14.5) lab(Ls,2, sw ? 'The new Wellkeeper' : 'A Gatherer, its role repeated', this.ga.g.position.clone().add(V3(0,4.8,0)));
    }},
    mender:{name:'Mender', cam:{t:V3(0,2,0), d:16}, build(g){
      const vb = new VB(); island(vb,0,0,0,7,(x,z) => Math.abs(z+4) <= 2 && Math.abs(x) <= 2 ? null : C.es,7); cropPatch(vb,g,0,-4,7); vb.build(g);
      this.me = first('mender'); g.add(this.me.g); this.pl = person(); g.add(this.pl);
      this.gt = itemModel('broken-portal',.05); this.ok = itemModel('portal',.05); this.fl = itemModel('first-liquid',.05); g.add(this.gt, this.ok, this.fl); this.b = burst(g,'#c58cff');
      this.G = gateObj(g, 4.5,.5,2); this.G.rotation.y = -.6;
    }, film:{dur:18, steps:[[0,'The Mender: hands stained crying-obsidian purple. When nobody needs it, it tends the chorus planted by the well.'],[3,'Bring it a Broken Rift Gate, or a worn half, with a bottle of First Liquid anywhere in your inventory.'],[6.5,'Hand it the gate. The bottle is spent and the wear is cleared: the same repair the XP Altar makes for 8 sculk.'],[12,'Placed again, the pair works. Each move after the first cracks a gate a little; after six it breaks and comes back here.']],
      cam:t => ({p:kf([[0,5,5,10],[6,3,4,7],[11,4,4,8],[18,7,6,12]],t), t:kf([[0,0,2.5,-1],[6,0,2.5,0],[12,2,1.5,1],[18,2,1.5,1]],t)})},
    upd(t,T,Ls){ hideAll(Ls); this.me.g.position.set(0,.5,-1); this.me.g.rotation.y = 0; this.me.play(t > 6.5 && t < 9.9 ? 'offering' : 'idle', t > 6.5 ? t-6.5 : T);
      const m = go(this.pl, [[0,5,.5,6],[3,5,.5,6],[6,.8,.5,2.6],[11,.8,.5,2.6],[13,3,.5,3.6],[18,3,.5,3.6]], t, {face:t < 11 ? V3(0,0,-1) : V3(4.5,0,2)}); this.pl.userData.walk(T, m);
      const hand = this.pl.position.clone().add(V3(0,1.6,0)), mh = V3(0,2.6,0);
      this.gt.visible = t < 8.4 && t > 2; this.gt.position.copy(hand).lerp(mh, seg(t,6.5,7.6)); this.gt.rotation.y = T;
      this.fl.visible = t > 2 && t < 8.2; this.fl.position.copy(this.pl.position).add(V3(.5,1,.3)); this.fl.scale.setScalar(1 - seg(t,7.4,8.2)); this.fl.rotation.y = T;
      pop(this.b, mh, (t-8.2)/.8);
      this.ok.visible = t > 8.4 && t < 12.6; this.ok.position.copy(mh).lerp(hand, seg(t,9,10)); this.ok.rotation.y = T;
      this.G.visible = t > 12.6; this.G.userData.set(true);
      lab(Ls,0, t < 2 ? 'Mender, by the planted chorus' : 'Mender', 0,4.9,-1); Ls[7].t = `First Liquid in your inventory: ${t < 8.2 ? 1 : 0}`;
      if (t > 2 && t < 8.3) lab(Ls,1,'Broken Rift Gate', this.gt.position.clone().add(V3(0,.9,0)));
      if (t > 3 && t < 8.2) lab(Ls,2,'First Liquid (spent)', this.fl.position.clone().add(V3(.8,.2,0)));
      if (t > 8.4) lab(Ls,3, t < 12.6 ? 'Mended' : 'Placed: a working half', t < 12.6 ? this.ok.position.clone().add(V3(0,.9,0)) : V3(4.5,3.2,2));
    }},
    gatherer:{name:'Gatherer', cam:{t:V3(0,2,2), d:28}, build(g){
      this.P = village(g, {seed:9, r:12, build:false});
      this.ga = first('gatherer'); g.add(this.ga.g); this.pl = person(); g.add(this.pl);
      this.ring = new TH.Mesh(new TH.RingGeometry(7.7,8,64), new TH.MeshBasicMaterial({color:'#ff6a6a', transparent:true, opacity:.7, side:TH.DoubleSide})); this.ring.rotation.x = -Math.PI/2; g.add(this.ring);
      this.near = [[5,7],[6,8.5],[4,9]].map(([x,z]) => { const o = orb(g); o.userData.h = V3(x,.75,z); return o; });
      this.dd = [[-7,6],[-6.2,6.8]].map(([x,z]) => { const o = orb(g); o.position.set(x,.75,z); return o; });
      this.st = [[-5,-6],[-6,-5.4],[-4.6,-5]].map(([x,z]) => { const o = orb(g); o.userData.h = V3(x,.75,z); return o; });
      this.strm = pour(g, 12, ORB);
    }, film:{dur:26, steps:[[0,'The Gatherer: stooped, a green shimmer at its hands. It looks for stray orbs within 32 blocks of its well.'],[4,'Not these: you are within 8 blocks of them. Orbs near a player are never touched.'],[8,'Not these either: a player died here. Death drops are tagged, and never gathered.'],[11,'These have lain 2,400 ticks (orbs vanish at 6,000) with nobody near: strays.'],[17,'It carries them glowing to the well and pours them in.'],[21.5,'With a Gatherer at the well, its rest after a Bottle o’ Enchanting drops from a day to half a day. It also builds most of the cairns.']],
      cam:t => ({p:kf([[0,10,14,20],[3,10,14,20],[4,12,7,16],[7.5,12,7,16],[8.5,-12,6,13],[10.5,-12,6,13],[11.5,-11,7,-11],[16.5,-10,7,-10],[17.5,-7,6,5],[21,-7,6,5],[22,10,14,18],[26,10,14,20]],t), t:kf([[0,0,1,2],[3,0,1,2],[4,5,1,8],[7.5,5,1,8],[8.5,-6.5,1,6],[10.5,-6.5,1,6],[11.5,-4,1.5,-4],[16.5,-4,1.5,-4],[17.5,-1.5,2,0],[21,-1.5,2,0],[26,0,1,2]],t)})},
    upd(t,T,Ls){ hideAll(Ls); this.P.pulse(T, t > 19 && t < 21 ? .4 : 0);
      this.pl.position.set(5.5,.5,10.5); this.pl.rotation.y = Math.PI; this.pl.userData.walk(T,false);
      this.ring.position.set(5.5,.56,10.5);
      const gm = go(this.ga, [[0,-2,.5,-2],[11,-2,.5,-2],[14,-4.5,.5,-3.8],[16,-4.5,.5,-3.8],[19,-2.4,.5,-1.4],[26,-2.4,.5,-1.4]], t, {step:true, face:t < 11 ? V3(6,0,8) : V3(0,0,0)}); firstAct(this.ga, gm, t, t > 18.8 && t < 21 ? 'offering' : 'consider');
      const gh = this.ga.g.position.clone().add(V3(Math.sin(this.ga.g.rotation.y)*.6, 2.3, Math.cos(this.ga.g.rotation.y)*.6));
      this.near.forEach((o,i) => { o.position.copy(o.userData.h); o.position.y += Math.sin(T*2+i)*.08; });
      this.dd.forEach((o,i) => o.position.y = .75 + Math.sin(T*2+i)*.08);
      this.st.forEach((o,i) => { const u = seg(t, 15+i*.3, 16+i*.3); o.visible = t < 19.6; o.position.copy(o.userData.h).lerp(gh,u); if (u < 1) o.position.y += Math.sin(T*2+i)*.08; else o.position.add(V3(Math.sin(T*3+i)*.25,0,Math.cos(T*3+i)*.25)); });
      streamAt(this.strm, gh, V3(0,.2,0), t, T, t > 18.8 && t < 21, .05);
      if (t > 3 && t < 9) lab(Ls,0,'Within 8 blocks of you: left alone', 5,2.2,8);
      if (t > 7.5 && t < 12) lab(Ls,1,'A death drop: never gathered', -6.6,2,6.4);
      if (t > 10.5 && t < 16) lab(Ls,2,'Strays: 2,400 ticks old', -5,2,-5.4);
      lab(Ls,3,'Gatherer', this.ga.g.position.clone().add(V3(0,4.7,0))); Ls[7].t = `Orbs gathered: ${t < 15 ? 0 : t < 21 ? Math.min(3, Math.floor((t-15)/.3)+1) : 'poured in'}`;
      if (t > 21) lab(Ls,4,'Well rest after a bottle: 12,000 ticks, not 24,000', 0,2.2,0);
    }},
    wayfinder:{name:'Wayfinder', cam:{t:V3(14,2,0), d:44}, build(g){
      const vb = new VB(); island(vb,0,0,0,9,C.es,21); wellAt(vb,0,0,0); island(vb,34,0,0,8,C.es,22); island(vb,17,-2,9,3,C.es,23);
      wellAt(vb,35,0,0);
      vb.build(g); this.heart2 = blk(g,'well_heart',35,.2,0);
      this.wf = first('wayfinder'); g.add(this.wf.g); this.pl = person(); g.add(this.pl);
      this.mt = itemModel('mote',.05); g.add(this.mt); this.b = burst(g,'#c9b8ff'); this.b2 = burst(g,'#c9b8ff'); this.b3 = burst(g,'#7cf0d8');
      this.li = W.lithModel(); this.li.scale.setScalar(.7); g.add(this.li);
    }, film:{dur:34, steps:[[0,'The Wayfinder: thin, restless, always facing outward. It walks to the edge of its well’s ground and looks out toward the next well.'],[3,'Give it a Bottled Void Mote and it walks you to the next First well, never its own, within 4,096 blocks.'],[7,'If you fall more than 14 blocks behind, it stops and turns to wait for you.'],[12,'Where there is no ground to walk, it hops across out of phase, 10 to 32 blocks, as long as you are close.'],[16,'You cross your own way. Here, the lane’s Lith.'],[24,'Within 6 blocks of the well it chimes: here. It never leads you into a living domain.'],[28.5,'Then it goes home the way the First travel: out of phase, back beside its well.']],
      cam:t => ({p:kf([[0,8,7,13],[3,8,7,13],[5,0,9,18],[11,2,9,18],[12.5,17,16,36],[22,17,16,36],[23.5,40,9,16],[28,40,9,16],[29.5,8,8,14],[34,8,8,14]],t), t:kf([[0,2,2,0],[3,2,2,0],[5,0,2,0],[11,2,2,0],[12.5,17,0,0],[22,17,0,0],[23.5,32,3,0],[28,32,3,0],[29.5,2,2,-2],[34,2,2,-2]],t)})},
    upd(t,T,Ls){ hideAll(Ls);
      const ph1 = t > 13.4 && t < 13.9, at2 = t >= 13.9, home = t > 29;
      let wp; if (t < 13.4) { const mv = go(this.wf, [[0,2.5,.5,-2],[4.5,2.5,.5,-2],[7,6,.5,0],[10.5,6,.5,0],[12.5,7.6,.5,0],[13.4,7.6,.5,0]], t, {step:true, face:t > 7 && t < 10.5 ? this.pl.position : V3(30,0,0)}); firstAct(this.wf, mv, t, t > 12.5 ? 'phase_out' : 'listen'); if (t > 12.5) this.wf.play('phase_out', t-12.5); }
      else if (!home) { const mv = go(this.wf, [[13.9,27,.5,0],[23,27,.5,0],[25,31.5,.5,0],[29,31.5,.5,0]], t, {step:true, face:t < 23 ? this.pl.position : V3(35,1,0)}); firstAct(this.wf, mv, t, t < 14.6 ? 'phase_in' : 'consider'); if (t < 14.6) this.wf.play('phase_in', t-13.9); if (t > 28.5) this.wf.play('phase_out', t-28.5); }
      else { this.wf.g.position.set(2.5,.5,-2); this.wf.play('phase_in', t-29); turnTo(this.wf, V3(30,0,0)); }
      this.wf.g.visible = !ph1;
      const h2 = .9 + Math.sin(T*2)*.12; this.heart2.scale.setScalar(.6*h2); this.heart2.rotation.y = T*.6;
      pop(this.b, V3(7.6,2,0), (t-13.3)/.7); pop(this.b2, V3(27,2,0), (t-13.9)/.7); pop(this.b3, V3(31.5,2.5,0), (t-25)/.9);
      const lp = kf([[0,9,-3.5,0],[16.5,9,-3.5,0],[22,25,-3.5,0],[34,25,-3.5,0]],t); this.li.position.copy(lp); this.li.userData.anim(T);
      const riding = t > 15.8 && t < 22.2;
      const pm = go(this.pl, [[0,5,.5,3],[3,5,.5,3],[4,3.5,.5,-.5],[5,3.5,.5,-.5],[7,-14,.5,2],[7.01,-9,.5,2],[11,4,.5,1],[12.5,7,.5,1],[15.8,7,.5,1],[16.2,9,-2.8,0],[22,25,-2.8,0],[22.4,26,.5,1],[25,29.5,.5,1.5],[34,29.5,.5,1.5]], t);
      if (t > 5 && t < 7.01) this.pl.position.set(-8 + (t-5)*.5,.5,3);
      if (riding) this.pl.position.copy(lp).add(V3(0,.75,0));
      this.pl.userData.walk(T, pm && !riding);
      this.mt.visible = t > 3 && t < 4.6; this.mt.position.copy(this.pl.position).add(V3(0,1.6,0)).lerp(V3(2.5,2.6,-2), seg(t,3.4,4.4)); this.mt.rotation.y = T;
      Ls[7].t = t < 3.6 ? 'Wayfinder: by its well' : t < 25 ? 'Escort: up to 48,000 ticks' : t < 29 ? 'Arrived: within 6 blocks' : 'Gone home';
      lab(Ls,0,'Wayfinder', this.wf.g.position.clone().add(V3(0,4.7,0))); Ls[0].hide = ph1;
      if (t > 7 && t < 11) lab(Ls,1,'Waits: you are over 14 blocks behind', 6,5.6,0);
      if (t > 12 && t < 15) lab(Ls,2,'Phases across', 17,3,0);
      if (t > 16 && t < 22) lab(Ls,3,'You ride the Lith', this.pl.position.clone().add(V3(0,2.4,0)));
      lab(Ls,4,'The next well', 35,3.4,0); Ls[4].hide = t < 20;
      if (t > 29) lab(Ls,5,'Home, by its well', 2.5,5,-2);
    }},
    mourner:{name:'Mourner', cam:{t:V3(0,2,0), d:26}, build(g){
      this.P = village(g, {seed:13, r:11, build:false});
      this.mo = first('mourner'); this.a = first('gatherer'); this.b = first('wellkeeper'); this.c = first(''); [this.mo,this.a,this.b,this.c].forEach(r => g.add(r.g));
      this.ab = W.endermanModel('#120e18','#c58cff',{stripe:'#2fa38f'}); this.ab.scale.setScalar(1.05); g.add(this.ab);
      this.dome = new TH.Mesh(new TH.CylinderGeometry(40,40,30,48,1,true), new TH.MeshBasicMaterial({color:'#c58cff', transparent:true, opacity:.12, side:TH.DoubleSide, depthWrite:false})); g.add(this.dome);
      this.bu = burst(g,'#c58cff');
    }, film:{dur:28, steps:[[0,'A dragon is resummoned, and its domain closes over First who had settled in it once it died. The First need unstable space.'],[3,'One held inside an active domain for three checks in a row (leashed, or with nowhere to go) becomes an Aberrant Enderman.'],[7.5,'The others see it and stand in silence for 100 ticks. They mourn it.'],[12.5,'With a Mourner within 24 blocks, the rest wait for it to begin.'],[15,'The Mourner leads the hunt; the others follow. Apart from small prey and wild beasts, this is the only thing the First turn on, and never a player.'],[23,'There is one fewer of the First.']],
      cam:t => ({p:kf([[0,26,24,34],[3,6,6,12],[7.5,-8,7,12],[13,10,6,10],[17,4,8,14],[23,12,14,22],[28,14,16,24]],t), t:kf([[0,0,2,0],[3,4,2.5,4],[7.5,2,2.5,2],[13,-4,2.5,-3],[17,4,2,4],[28,2,1,2]],t)})},
    upd(t,T,Ls){ hideAll(Ls); this.P.pulse(T);
      const k = seg(t,0,3); this.dome.position.set(-40 + k*44, 8, 0); this.dome.visible = t < 26;
      const conv = t > 4.2, gone = t > 21.5;
      this.c.g.position.set(4,.5,4); this.c.g.rotation.y = 2.4; this.c.play(conv ? 'convert' : 'consider', conv ? t-4.2 : T); this.c.g.visible = t < 6.6;
      pop(this.bu, V3(4,2.5,4), (t-6.4)/.9);
      const ap = kf([[6.6,4,.5,4],[15,4,.5,4],[19,6,.5,7],[22,6,.5,7]],t); this.ab.position.copy(ap); this.ab.visible = t > 6.6 && !gone; this.ab.rotation.y = 2.4; this.ab.userData.anim(T);
      if (t > 20) this.ab.rotation.z = seg(t,20,21.5)*1.4;
      const hunt = (R, keys, lead) => { const mv = go(R, keys, t, {face:ap}); R.play(t > 7.5 && t < 12.5 ? 'mourn' : t > 15 && t < 21 && !mv ? 'attack' : mv ? 'stretch_walk' : 'idle', t > 7.5 && t < 12.5 ? t-7.5 : t > 15 && !mv ? (t*1.3)%1.3 : T); };
      hunt(this.mo, [[0,-6,.5,-3],[15,-6,.5,-3],[18,2.2,.5,4.8],[28,2.2,.5,4.8]]);
      hunt(this.a, [[0,-3,.5,3],[16,-3,.5,3],[19,3.2,.5,7.8],[28,3.2,.5,7.8]]);
      hunt(this.b, [[0,2.6,.5,-1.6],[16.5,2.6,.5,-1.6],[19,7.4,.5,3.8],[28,7.4,.5,3.8]]);
      if (t > 2 && t < 7) lab(Ls,0, t < 4.2 ? 'Held inside the domain' : 'Converting', 4,4.9,4);
      if (t > 6.6 && !gone) lab(Ls,1,'Aberrant Enderman', ap.clone().add(V3(0,3.6,0)));
      lab(Ls,2, t > 7.5 && t < 12.5 ? 'Mourning: 100 ticks' : 'Mourner', this.mo.g.position.clone().add(V3(0,4.8,0))); Ls[2].hide = t < 7;
      if (t > 1 && t < 3.5) lab(Ls,3,'The domain’s edge closes in', 0,10,0); Ls[7].t = t < 2 ? 'Domain checks: 0 of 3' : t < 4.2 ? `Domain checks: ${Math.min(3,1+Math.floor((t-2)/.8))} of 3` : t < 21.5 ? 'First: 4, one of them Aberrant' : 'First: 3';
    }},
    elder:{name:'Elder', cam:{t:V3(0,3,0), d:26}, build(g){
      this.P = village(g, {seed:17, r:10, build:false});
      this.el = first('elder'); g.add(this.el.g); this.m = W.moteModel(); this.m.scale.setScalar(2); g.add(this.m);
      this.rows = [['Night','+0.3',.3],['Full moon','+0.2',.2],['A mote released here','+0.25',.25],['The Elder','+0.3',.3],['A draining remembered','−0.15',-.15]];
      this.bars = this.rows.map((r,i) => bx(g,-6+i*2.6,0,-5,1.4,1,1.4, r[2] > 0 ? '#2fa38f' : '#a63d86',{glow:1,op:.85}));
    }, film:{dur:24, steps:[[0,'The Elder: longest limbs, motes circling it. It leads the rites at the totem. Only wells of 5 or more First may have one, and 4 in 10 of those do.'],[4,'Every offering is a roll. Generosity moves the odds, from −1 to +1.'],[6,'After dark it is +0.3. A full moon adds 0.2. A mote freed by the well adds 0.25 for a while.'],[11,'The Elder adds 0.3: one step kinder. Each draining the well remembers takes 0.15 away.'],[16.5,'For a Bottle o’ Enchanting the rarer answer is First Liquid: 25% at even generosity, moved by up to 15% either way.'],[20,'Here, at +0.9, a bottle brings First Liquid nearly 39 times in 100, and the 5% chance of nothing at all falls to under 3%.']],
      cam:t => ({p:kf([[0,6,7,12],[4,2,10,20],[11,4,10,18],[24,2,10,20]],t), t:kf([[0,2,3,1],[4,0,3,-4],[24,0,3,-4]],t)})},
    upd(t,T,Ls){ hideAll(Ls); this.P.pulse(T);
      this.el.g.position.set(3,.5,1.5); turnTo(this.el, V3(0,0,0)); this.el.play('consider', T); this.m.position.set(3,5.4,1.5); this.m.userData.anim(T);
      let sum = 0;
      this.rows.forEach((r,i) => { const k = seg(t, 6 + i*1.6, 7 + i*1.6), h = Math.abs(r[2])*14*k + .05; const b = this.bars[i]; b.scale.y = h; b.position.y = r[2] > 0 ? .5 + h/2 : .5 - h/2 + .01; if (r[2] < 0) b.position.y = .55 + h/2; sum += r[2]*k;
        if (k > 0) lab(Ls,i, `${r[0]} ${r[1]}`, -6+i*2.6, (r[2] > 0 ? .5 + h : .55 + h) + .9, -5); });
      lab(Ls,6,'Elder', 3,5.6+1.4,1.5); Ls[6].hide = t > 4;
      Ls[7].t = `Generosity ${sum >= 0 ? '+' : ''}${sum.toFixed(2)} · bottle → First Liquid ${(25 + 15*Math.max(-1,Math.min(1,sum))).toFixed(1)}% · nothing ${(5*(1-.5*Math.max(-1,Math.min(1,sum)))).toFixed(1)}%`;
    }}
  };
  const S = pickScene(s, defs, 'wellkeeper', 8); S.labels[7].hud = true; S.labels[7].hide = false;
  return S;
};


// draining a well, and bottling its cloud instead
SC.wastes_drain = () => {
  const s = scn({seed:91, col:'#7cf0d8', biome:'first_margin'});
  const P = village(s, {seed:23, r:11, build:false});
  const pool = []; s.traverse(o => { if (o.isInstancedMesh && o.material.color && o.material.color.getHexString() === '0f2b2a') pool.push(o); });
  const dark = bx(s,0,.05,0,3.2,.1,3.2,'#06040c'); 
  const fs = ['wellkeeper','gatherer','mender','wayfinder','mourner'].map(r => first(r)); fs.forEach(r => s.add(r.g));
  const home = [[2.6,-1.6],[-4,4],[5,4],[-5,-3],[0,6.5]].map(([x,z]) => V3(x,.5,z));
  const pl = person(); s.add(pl); const bt = itemModel('glass-bottle',.05), fl = itemModel('first-liquid',.05); s.add(bt, fl);
  const cloud = []; for (let i=0;i<14;i++){ const a = i/14*6.283, r = 3 + (i%3); cloud.push(bx(s,Math.cos(a)*r,1.4+(i%2)*.6,Math.sin(a)*r,1.6,.8,1.6,'#2fa38f',{op:.16,flat:1})); }
  const bu = burst(s,'#5ff2d6');
  const Ls = L(5), hud = {t:'', p:V3(), hud:true}; Ls.push(hud);
  const drains = [2.2, 9.6, 14.6, 17.6];
  return {scene:s, cam:{fov:50}, labels:Ls,
    film:{dur:34, steps:[
      [0,'Use a glass bottle on the well itself and it is drained: all of its First Liquid, in one bottle.'],
      [4.5,'A drained well fills again over a day (24,000 ticks).'],
      [9,'The well remembers each draining. At two remembered, the First drift toward whoever is near.'],
      [14,'At four, each further draining costs the well one First, for good. Never the Wellkeeper while another could go.'],
      [20,'Every draining remembered takes 0.15 off the well’s generosity. One is forgotten every 72,000 ticks, three days.'],
      [24.5,'The kind way: wave an empty bottle through the thin cloud round the well, one pass a second. Eight passes fill it.'],
      [30,'The cloud holds 2 bottles and gathers one back every half day. The well itself is left alone.']],
      cam(t){ return {p:kf([[0,7,6,9],[4,7,6,9],[6,12,14,18],[13,12,14,18],[15,14,16,20],[24,14,16,20],[25,5,5,9],[34,5,5,9]],t), t:kf([[0,0,1,0],[4,0,1,0],[6,0,1.5,1],[24,0,1.5,1],[25,0,2,1],[34,0,2,1]],t)}; }},
    update(T){
      const t = this.ft; hideAll(Ls); P.pulse(T);
      const nd = drains.filter(d => t > d).length, full = !drains.some(d => t > d && t < d + (d === 2.2 ? 5.5 : 1.8)) || t > 20;
      dark.visible = !full;
      const left = nd >= 4 ? 4 : 5;
      fs.forEach((r,i) => { const h = home[i]; const ins = nd >= 2 && t < 20 && i > 0; const tgt = ins ? h.clone().lerp(pl.position, .35) : h; r.g.position.lerp(tgt, .02); if (r.g.position.lengthSq() < .01 || t < .1) r.g.position.copy(h); turnTo(r, ins ? pl.position : V3(0,0,0)); r.play(ins ? 'stretch_walk' : 'idle', T + i); r.g.visible = !(i === 4 && t > 17.9); });
      pop(bu, home[4].clone().add(V3(0,2,0)), (t-17.8)/.8);
      const pm = go(pl, [[0,3.2,.5,3.2],[20,3.2,.5,3.2],[24.5,4.2,.5,1],[34,4.2,.5,1]], t, {face:V3(0,0,0)}); pl.userData.walk(T, pm);
      const wave = t > 24.5 && t < 30.5, hand = pl.position.clone().add(V3(-.6, 1.5 + (wave ? Math.sin(T*6)*.4 : 0), wave ? Math.sin(T*3)*.8 : -.2));
      const dr = drains.find(d => t > d - .6 && t < d + .8); bt.visible = !!dr || wave; bt.position.copy(dr ? pl.position.clone().lerp(V3(0,.4,0), .6).add(V3(0,1.2,0)) : hand); bt.rotation.y = T;
      fl.visible = (dr && t > dr) || t > 30.5; fl.position.copy(dr ? pl.position.clone().add(V3(.5,1.9 + (t-dr)*.3,.3)) : hand); fl.rotation.y = T;
      cloud.forEach((c,i) => { c.material.opacity = .16; c.position.y = 1.4 + (i%2)*.6 + Math.sin(T*.5+i)*.15; });
      lab(Ls,0,'Void Well', 0,2,-2.4);
      if (t > 9 && t < 20) lab(Ls,1,'Insistent: they drift toward you', home[1].clone().lerp(pl.position,.35).add(V3(0,4.8,0)));
      if (t > 17.8 && t < 21) lab(Ls,2,'One leaves for good', home[4].clone().add(V3(0,3,0)));
      if (t > 24.5) lab(Ls,3,'The well’s cloud', -3,3,-2);
      const g = Math.max(0, nd - (t > 20 ? Math.floor((t-20)/2) : 0));
      hud.t = t < 24.5 ? `Drainings remembered: ${g} · generosity −${(g*.15).toFixed(2)} · First ${t > 17.8 ? left : 5}` : `Cloud passes: ${Math.min(8, Math.max(0, Math.floor((t-24.8)/.7)))} of 8 · cloud holds ${t > 30.5 ? 1 : 2} bottles`;
    }};
};

// ---------- Brewers and the Ingestor ----------
SC.wastes_brew = () => {
  const s = scn({seed:101, col:'#e07fc2', biome:'end_wastes'});
  const floor = (g, col, col2, r=7) => { const vb = new VB(); island(vb,0,0,0,r,(x,z) => hn(x,z,4) > .5 ? col : col2,31); vb.build(g); };
  const defs = {
    brew:{name:'Brewing', cam:{t:V3(0,1,0), d:10}, build(g){ floor(g, C.pur, C.pur2);
      this.b = rig('end-brewer'); g.add(this.b.g); this.pl = person(); g.add(this.pl);
      this.ing = itemModel('phantom-membrane',.04); this.cl = [0,1,2].map(() => { const c = bx(g,0,0,0,.18,.18,.18,'#d9c6ff',{glow:1}); return c; }); this.bt = itemModel('glass-bottle',.04); this.pot = itemModel('potion-ascent',.04); g.add(this.ing, this.bt, this.pot); this.bu = burst(g,'#ffd6f1');
    }, film:{dur:24, steps:[[0,'An End Brewer is a living brewing stand. No base, no screen: feed it one ingredient.'],[3,'Here, Phantom Membrane. It brews for 400 ticks, twice as fast inside a living domain where breath is in the air.'],[10,'Done, it holds 3 sticky potion clumps. Take one with an empty hand: it is eaten like food.'],[14,'Or bottle a clump with a glass bottle: its lasting effects run 1.5 times longer.'],[19,'Sneak with an empty hand to pour it out. A brew in progress is lost; clumps it holds drop.']],
      cam:t => ({p:kf([[0,-1.2,2.8,4.6],[9,-.8,2.4,4],[10,-.4,2.2,3.4],[24,-1,2.6,4.4]],t), t:kf([[0,.8,.9,0],[24,.8,.9,0]],t)})},
    upd(t,T,Ls){ hideAll(Ls); const b = this.b; b.g.position.set(0,.5,0); b.g.rotation.y = .5;
      const st = t < 3 ? ['idle',T] : t < 4.4 ? ['feed',t-3] : t < 9.5 ? ['brewing',T] : t < 10.5 ? ['ready',T] : t < 11.5 ? ['take_clump',t-10.5] : t < 19 ? ['ready',T] : t < 20.5 ? ['hurt',t-19] : ['idle',T]; b.play(st[0], st[1]);
      this.pl.position.set(2.4,.5,.3); turnTo(this.pl, V3(0,0,0)); this.pl.userData.walk(T,false); this.pl.scale.y = t > 19 && t < 20.5 ? .85 : 1;
      this.ing.visible = t > 2.6 && t < 4; this.ing.position.copy(V3(2.2,1.8,.4)).lerp(V3(0,1.6,0), seg(t,3,3.8)); this.ing.rotation.y = T;
      const n = t < 9.5 ? 0 : t < 11.5 ? 3 : t < 15.6 ? 2 : t < 19.2 ? 1 : 0;
      this.cl.forEach((c,i) => { c.visible = i < n; c.position.set(-.35 + i*.35, 1.7 + Math.sin(T*2+i)*.05, .45); });
      this.bt.visible = t > 14 && t < 15.6; this.bt.position.set(1.8,1.6,.6);
      this.pot.visible = t > 15.6 && t < 19; this.pot.position.set(1.9,1.8,.7); this.pot.rotation.y = T;
      pop(this.bu, V3(0,1,0), (t-19.2)/.8, .5);
      Ls[7].t = t < 3 ? 'Empty' : t < 9.5 ? `Brewing ${Math.min(100, Math.round((t-3.4)/6*100))}% · 400 ticks (200 in a domain)` : `Clumps: ${n}` + (t > 15.6 && t < 19 ? ' · bottled: ×1.5 duration' : '');
      lab(Ls,0,'End Brewer', 0,2.4,0);
    }},
    bud:{name:'Budding', cam:{t:V3(0,1,0), d:10}, build(g){ floor(g, C.pur, C.pur2);
      this.b = rig('end-brewer'); this.k = rig('end-brewer'); g.add(this.b.g, this.k.g); this.pl = person(); g.add(this.pl);
      this.res = bx(g,0,0,0,.3,.3,.3,'#8a4ab0',{glow:1}); this.bu = burst(g,'#c58cff');
    }, film:{dur:22, steps:[[0,'Feed a Brewer its own Brewer Residue and it brews itself, its liquid turning violet.'],[6,'The brew ends in a bud, not clumps: a small Brewer splits off.'],[10,'The baby grows up over a day (24,000 ticks).'],[15,'A Brewer buds once a day. One caged city Brewer, brought home, becomes a whole brewing room. Ingestors never bud.']],
      cam:t => ({p:kf([[0,-.8,2.6,4.4],[10,-1.4,3,5],[22,-1.6,3.2,5.4]],t), t:kf([[0,.3,.8,0],[22,0,.7,.2]],t)})},
    upd(t,T,Ls){ hideAll(Ls); const b = this.b, k = this.k; b.g.position.set(0,.5,0); b.g.rotation.y = .5;
      b.play(t < 2 ? 'idle' : t < 3.4 ? 'feed' : t < 6 ? 'brewing' : 'idle', t < 2 ? T : t < 3.4 ? t-2 : T);
      this.pl.position.set(2.4,.5,-.6); turnTo(this.pl, V3(0,0,0)); this.pl.userData.walk(T,false);
      this.res.visible = t > 1.6 && t < 2.8; this.res.position.copy(V3(2.2,1.7,-.5)).lerp(V3(0,1.5,0), seg(t,1.8,2.7));
      const sp = seg(t,6,7.5), gr = .5 + .5*seg(t,10,15); k.g.visible = t > 6; k.g.position.set(-.2 - sp*1.3, .5, .2 + sp*.6); k.g.scale.setScalar(gr); k.g.rotation.y = 1.2; k.play(t < 8 ? 'idle' : 'walk', T*1.3);
      pop(this.bu, V3(-.6,1.1,.4), (t-6)/.8, .5);
      if (t > 6) lab(Ls,0, gr < 1 ? 'Bud: a baby Brewer' : 'Grown', k.g.position.clone().add(V3(0,1.6*gr+.3,0)));
      Ls[7].t = t < 6 ? 'Brewing itself' : t < 10 ? 'Next bud in: 24,000 ticks' : `Baby grown: ${Math.round(seg(t,10,15)*100)}%`;
    }},
    feral:{name:'Feral and calmed', cam:{t:V3(0,1,0), d:14}, build(g){ floor(g, 'crumbled_purpur', 'crumbled_purpur_pillar', 8);
      this.b = rig('end-brewer'); g.add(this.b.g); this.pl = person(); g.add(this.pl); this.fr = itemModel('chorus',.04); g.add(this.fr);
      this.ring = new TH.Mesh(new TH.RingGeometry(7.8,8,64), new TH.MeshBasicMaterial({color:'#ff9a6a', transparent:true, opacity:.6, side:TH.DoubleSide})); this.ring.rotation.x = -Math.PI/2; g.add(this.ring);
    }, film:{dur:20, steps:[[0,'In a Decaying City’s brewing room the Brewers have gone feral.'],[3,'Come within 8 blocks and one runs from you.'],[9,'A Chorus Fruit calms it: the fruit it grew among. So does a lead.'],[14,'Calmed, it is an ordinary Brewer: feed it, take its clumps, lead it home.']],
      cam:t => ({p:kf([[0,6,7,10],[9,2,4,7],[20,3,4,6]],t), t:kf([[0,0,1,0],[9,-2,1,-1],[20,-2,1,-1]],t)})},
    upd(t,T,Ls){ hideAll(Ls);
      const pm = go(this.pl, [[0,6,.5,6],[3,6,.5,6],[8,1,.5,1.5],[9.5,-.6,.5,.4],[20,-.6,.5,.4]], t, {face:this.b.g.position}); this.pl.userData.walk(T, pm);
      const bm = go(this.b, [[0,0,.5,-1],[3.5,0,.5,-1],[8,-3.6,.5,-2],[20,-3.6,.5,-2]], t, {face:this.pl.position}); this.b.play(bm ? 'walk' : t > 10 ? 'idle' : 'idle', T*1.6);
      this.ring.position.copy(this.pl.position).setY(.56); this.ring.visible = t < 10;
      this.fr.visible = t > 9 && t < 10.5; this.fr.position.copy(this.pl.position).add(V3(0,1.6,0)).lerp(this.b.g.position.clone().add(V3(0,1.4,0)), seg(t,9.3,10.3));
      lab(Ls,0, t < 10 ? 'Feral End Brewer' : 'Calmed', this.b.g.position.clone().add(V3(0,2,0)));
      Ls[7].t = t < 10 ? 'Feral: runs within 8 blocks' : 'Calmed by a Chorus Fruit';
    }},
    grow:{name:'Growing an Ingestor', cam:{t:V3(0,1.5,0), d:12}, build(g){ floor(g, C.es, C.es2, 8);
      this.b = rig('end-brewer'); this.i = rig('ingestor'); g.add(this.b.g, this.i.g); this.pl = person(); g.add(this.pl);
      this.cl = storm(W.cloudBoxes(g, 14, 9, 6, '#d78fcf', .2, 7)); this.br = itemModel('breath',.04); g.add(this.br); this.bu = burst(g,'#ff9ae6');
    }, film:{dur:24, steps:[[0,'Only where breath hangs: inside a living domain, or a Dragon Heart’s zone.'],[3,'Feed a Brewer bottles of Dragon’s Breath. It swells a little with each.'],[12,'The sixteenth needs room for what it grows into, and no cage round it.'],[14,'It grows into an Ingestor: three blocks of dark churning sac on short legs.'],[19,'Too big for a lead, it stays where it grew. It no longer brews; it cultivates.']],
      cam:t => ({p:kf([[0,-2,4,7],[12,-1.6,3.4,5.6],[14,-3,5.5,9],[24,-3.5,6,10]],t), t:kf([[0,0,1,0],[12,0,1,0],[14,0,1.8,0],[24,0,1.8,0]],t)})},
    upd(t,T,Ls){ hideAll(Ls);
      const n = Math.min(16, Math.max(0, Math.floor((t-3)/.6))); const sc = 1 + n/16*.6; const grown = t > 13.6;
      this.b.g.visible = !grown; this.b.g.position.set(0,.5,0); this.b.g.scale.setScalar(sc); this.b.g.rotation.y = .5; this.b.play(t > 3 && t < 13 ? 'feed' : 'idle', t > 3 ? (t-3)%.6*2.3 : T);
      this.i.g.visible = grown; this.i.g.position.set(0,.5,0); this.i.g.rotation.y = .5; this.i.g.scale.setScalar(.6 + .4*seg(t,13.6,14.6)); this.i.play(t < 18 ? 'idle' : 'walk', T);
      pop(this.bu, V3(0,1.5,0), (t-13.4)/.9, 1);
      this.pl.position.set(2.8,.5,-.8); turnTo(this.pl, V3(0,0,0)); this.pl.userData.walk(T,false);
      this.br.visible = t > 3 && t < 13; const u = ((t-3) % .6)/.6; this.br.position.copy(V3(2.4,1.8,-.6)).lerp(V3(0,1.4,0), u); this.br.rotation.y = T;
      this.cl.forEach(c => c.position.x += Math.sin(T*.4 + c.position.z)*.005);
      lab(Ls,0, grown ? 'Ingestor' : 'End Brewer', 0, grown ? 4.3 : 2.4*sc, 0);
      Ls[7].t = grown ? 'An Ingestor' : `Dragon’s Breath fed: ${n} of 16`;
    }},
    cultivate:{name:'The Ingestor cultivates', cam:{t:V3(0,1.5,0), d:12}, build(g){ floor(g, C.es, C.es2, 8);
      this.i = rig('ingestor'); g.add(this.i.g); this.pl = person(); g.add(this.pl);
      this.su = itemModel('sugar',.04); this.pm = itemModel('phantom-membrane',.04); this.cd = itemModel('coral-dust',.04); g.add(this.su, this.pm, this.cd);
      this.stock = Array.from({length:8}, () => itemModel('phantom-membrane',.03)); this.stock.forEach(m => g.add(m));
    }, film:{dur:30, steps:[[0,'An Ingestor takes seeds, not ingredients. Offer it anything else and it turns it down, naming what it takes.'],[4,'The seeds: Phantom Membrane, Coral Dust, Chorus Fruit, Stabilised Chorus Fruit, a Bottle of Void Tears, a Shelf Crystal.'],[7,'Seed it with Phantom Membrane. It churns the culture…'],[10,'…and grows one more every day (24,000 ticks), up to 8.'],[18,'Take them with an empty hand. Clicking with the seed it already grows never wipes the stock.'],[22,'Feed it a different seed and the old culture is lost: what it grew and the old seed spill out, never vanish.']],
      cam:t => ({p:kf([[0,-3,5,9],[18,-2.6,4.6,8.6],[22,-3.4,5.5,9.5],[30,-3.4,5.5,9.5]],t), t:kf([[0,.6,2,0],[30,.6,2,0]],t)})},
    upd(t,T,Ls){ hideAll(Ls); const I = this.i; I.g.position.set(0,.5,0); I.g.rotation.y = .6;
      const a = t < 1 ? ['idle',T] : t < 2.2 ? ['hurt',t-1] : t < 7 ? ['idle',T] : t < 8.8 ? ['feed',t-7] : t < 18 ? ['cultivate',T] : t < 19.2 ? ['give',t-18] : t < 22 ? ['cultivate',T] : t < 23.6 ? ['pour',t-22] : ['cultivate',T]; I.play(a[0], a[1]);
      this.pl.position.set(3.6,.5,-.6); turnTo(this.pl, V3(0,0,0)); this.pl.userData.walk(T,false);
      const h = V3(3.2,1.9,-.5), mo = V3(0,2.2,.6);
      this.su.visible = t > .4 && t < 3; const r = seg(t,.5,1.2) - seg(t,1.6,2.4); this.su.position.copy(h).lerp(mo, r); this.su.rotation.y = T;
      this.pm.visible = t > 6.6 && t < 8; this.pm.position.copy(h).lerp(mo, seg(t,6.8,7.8)); this.pm.rotation.y = T;
      const days = t < 9 ? 0 : Math.min(8, Math.floor((t-9)/1.1)+1), took = t > 18.6 ? 3 : 0, n = t > 23 ? 0 : Math.max(0, days - took);
      this.stock.forEach((m,i) => { m.visible = i < n; const a2 = i/8*6.283 + T*.3; m.position.set(Math.cos(a2)*2.2, 2.4 + Math.sin(T+i)*.1, Math.sin(a2)*2.2); m.rotation.y = T; });
      this.cd.visible = t > 21.4 && t < 23; this.cd.position.copy(h).lerp(mo, seg(t,21.6,22.4));
      if (t > .4 && t < 4) lab(Ls,0,'“It turns that down. An Ingestor cultivates only: …”', 0,4.4,0);
      if (t > 23 && t < 27) lab(Ls,1,'The old culture spills out', 1.4,1.4,1.4);
      Ls[7].t = t < 7 ? 'No culture' : t < 22.4 ? `Cultivating: Phantom Membrane (${n}/8) · day ${days}` : 'Cultivating: Coral Dust (0/8)';
    }},
    shrink:{name:'Shrinking back', cam:{t:V3(0,1.5,0), d:12}, build(g){ floor(g, C.es, C.es2, 8);
      this.i = rig('ingestor'); this.b = rig('end-brewer'); g.add(this.i.g, this.b.g); this.cl = storm(W.cloudBoxes(g, 14, 9, 6, '#d78fcf', .2, 9));
      this.sp = [itemModel('phantom-membrane',.03), itemModel('phantom-membrane',.03), itemModel('phantom-membrane',.03)]; this.sp.forEach(m => g.add(m)); this.bu = burst(g,'#c58cff');
    }, film:{dur:16, steps:[[0,'An Ingestor needs breath in the air, like the Grazers.'],[3,'Its dragon dies. The breath clears, and the domain is gone.'],[7,'Out of a living domain or a Heart’s zone for long, the Ingestor shrinks back into a Brewer.'],[10.5,'Its stock and its seed spill out. A Dragon Heart placed nearby would have kept it.']],
      cam:t => ({p:kf([[0,7,6,10],[16,6,5,9]],t), t:kf([[0,0,1.6,0],[16,0,1.2,0]],t)})},
    upd(t,T,Ls){ hideAll(Ls); const sh = t > 9.6;
      this.cl.forEach((c,i) => { c.visible = t < 3 + i*.15; });
      this.i.g.visible = !sh; this.i.g.position.set(0,.5,0); this.i.g.rotation.y = .6; this.i.g.scale.setScalar(1 - .4*seg(t,7.5,9.6)); this.i.play('cultivate', T);
      this.b.g.visible = sh; this.b.g.position.set(0,.5,0); this.b.g.rotation.y = .6; this.b.play('idle', T);
      pop(this.bu, V3(0,1.2,0), (t-9.5)/.8, .8);
      this.sp.forEach((m,i) => { m.visible = t > 10; const u = seg(t,10,11); m.position.set(Math.cos(i*2.1)*u*1.8, .8 + Math.sin(u*Math.PI)*1.2, Math.sin(i*2.1)*u*1.8); m.rotation.y = T; });
      lab(Ls,0, sh ? 'A Brewer again' : 'Ingestor', 0, sh ? 2.2 : 4.3, 0);
      Ls[7].t = t < 3 ? 'Domain: living' : 'Domain: dead · no Heart nearby';
    }}
  };
  const S = pickScene(s, defs, 'brew', 8); S.labels[7].hud = true; S.labels[7].hide = false;
  return S;
};


// ---------- the Lith ----------
function seaPlane(s, y=-14){ const c = document.createElement('canvas'); c.width = c.height = 64; const x = c.getContext('2d'), r = rng(3);
  for (let i=0;i<64;i++) for (let j=0;j<64;j++){ const v = r(); x.fillStyle = v > .985 ? '#8b6fd8' : `hsl(258,45%,${7+v*8}%)`; x.fillRect(i,j,1,1); }
  const t = new TH.CanvasTexture(c); t.wrapS = t.wrapT = TH.RepeatWrapping; t.repeat.set(12,12); t.magFilter = TH.NearestFilter;
  const m = new TH.Mesh(new TH.PlaneGeometry(300,300), new TH.MeshBasicMaterial({map:t})); m.rotation.x = -Math.PI/2; m.position.y = y; s.add(m); return t; }
const lithAt = (R, mode, T, t0) => R.pose(mode === 'dock' ? [['breathe',T],['dock',t0]] : mode === 'crumble' ? [['crumble',t0]] : mode === 'hurt' ? [['breathe',T],['drift',T],['hurt',t0]] : [['breathe',T],['drift',T]]);
SC.wastes_lane = () => {
  const s = scn({R:40, seed:111, y0:-14, h:26, biome:'end_wastes'});
  const vb = new VB(); island(vb,-24,0,0,9,C.es,51); island(vb,24,0,0,9,C.es,52); vb.build(s);
  const sea = seaPlane(s);
  const li = rig('lith'); s.add(li.g);
  const r1 = person(), r2 = person('#d06a3d'); s.add(r1, r2);
  const dr = [0,1,2].map(() => { const d = rig('void-drifter'); d.g.scale.setScalar(1.3); s.add(d.g); return d; });
  const sh = rig('shellless-shulker'); sh.g.scale.setScalar(1.6); s.add(sh.g);
  const shadow = new TH.Mesh(new TH.PlaneGeometry(5,5), new TH.MeshBasicMaterial({color:'#000000', transparent:true, opacity:.45, depthWrite:false})); shadow.rotation.x = -Math.PI/2; s.add(shadow);
  const Ls = L(5), hud = {t:'', p:V3(), hud:true}; Ls.push(hud);
  const X = t => t < 4 ? -13.5 : t < 17.5 ? -13.5 + (t-4)*2 : t < 26 ? 13.5 : t < 39.5 ? 13.5 - (t-26)*2 : -13.5;
  return {scene:s, cam:{fov:50}, labels:Ls,
    film:{dur:40, steps:[
      [0,'A Lith: a living slab of end stone, docked at the end of its lane. Two can ride it, like a boat.'],
      [4,'It casts off and crosses at 2 blocks a second. Lanes span gaps of 24 to 160 blocks, at most 24 blocks of climb.'],
      [8,'Void Drifters in the tears below follow its shadow along the lane.'],
      [17.5,'At each end it settles against the shore and waits 400 ticks, 20 seconds, before it goes back.'],
      [20.5,'A Shellless Shulker within 16 blocks sees a free pit on its back and makes for it.'],
      [23.5,'Lodged in the pit, it uses the Lith as a shell: it takes only 40% of damage, and a hit of 4 knocks it out. Its bite reaches a block further.'],
      [30,'Nobody owns a Lith. It is only a view of its lane: the lane keeps the clock, and the Lith is put where the clock says.']],
      cam(t){ return {p:kf([[0,-24,8,16],[4,-22,8,16],[8,-8,-4,20],[16,8,-3,22],[18,22,7,14],[21,20,5,10],[26,18,8,14],[30,0,14,34],[40,-10,10,28]],t), t:kf([[0,-14,1,0],[4,-12,1,0],[8,-4,-9,0],[16,8,-8,0],[18,16,1,0],[26,14,1,0],[30,0,0,0],[40,-8,0,0]],t)}; }},
    update(T){
      const t = this.ft; hideAll(Ls); sea.offset.set(T*.004, T*.002);
      const x = X(t), lp = V3(x, -.3, 0), docked = t < 4 || (t > 17.5 && t < 26) || t > 39.5;
      li.g.position.copy(lp); li.g.rotation.y = Math.PI/2; lithAt(li, docked ? 'dock' : 'drift', T, docked ? (t < 4 ? 3 : t < 26 ? t-17.5 : t-39.5) : 0);
      shadow.position.set(x, -13.9, 0);
      const ride = t > 2 && t < 19.5;
      const a = go(r1, [[0,-19,.5,1],[1.5,-19,.5,1],[2.5,-14.2,1.2,.8],[19.5,13,1.2,.8],[20.5,17,.5,1],[40,17,.5,1]], t), b = go(r2, [[0,-19,.5,-1.5],[1.8,-19,.5,-1.5],[2.8,-12.8,1.2,-.8],[19.8,14.5,1.2,-.8],[21,18,.5,-2],[40,18,.5,-2]], t);
      if (ride){ r1.position.set(x-.7, 1.2, .8); r2.position.set(x+.7, 1.2, -.8); }
      r1.userData.walk(T, a && !ride); r2.userData.walk(T, b && !ride);
      dr.forEach((d,i) => { const fol = t > 6 && !docked; const q = V3(x - 2 - i*2.2 + Math.sin(T+i)*.6, -13.4, -1.5 + i*1.5); if (t < 6.5) q.set(-6 + i*6 + Math.sin(T*.4+i)*3, -13.4, 8 + i*3); d.g.position.lerp(q, fol || t < 6.5 ? .04 : .01); if (t < .1) d.g.position.copy(q); d.g.rotation.y = fol ? (x > (t < 26 ? -99 : 99) && t < 26 ? Math.PI/2 : -Math.PI/2) : i; d.play('drift', T+i); });
      const lodged = t > 24.6;
      const sp = kf([[0,20,.5,6],[20.5,20,.5,6],[23.6,15.2,.5,2.4],[24.6,14.2,1.4,1.3]],t);
      if (lodged){ sh.g.position.set(x + .6, 1.05, 1.3); } else sh.g.position.copy(sp);
      sh.g.rotation.y = lodged ? -Math.PI/2 : ang(13.5 - sp.x, -sp.z); sh.play(t > 20.5 && t < 23.6 ? 'walk' : t > 23.6 && t < 25 ? 'leap' : 'idle', t > 23.6 && t < 25 ? t-23.6 : T*1.4);
      lab(Ls,0,'Lith', x, 5.2, 0);
      if (t > 7 && t < 17.5) lab(Ls,1,'Void Drifters follow its shadow', x-4, -10.5, 0);
      if (ride && t > 2.5) lab(Ls,2,'Two riders', x, 3.6, 0); Ls[2].hide = !(ride && t > 2.5 && t < 7);
      if (t > 20 && t < 32) lab(Ls,3, lodged ? 'Lodged in a pit' : 'Shellless Shulker', sh.g.position.clone().add(V3(0,1.8,0)));
      hud.t = docked ? 'Docked · waits 400 ticks (20 s)' : 'Crossing · 2 blocks a second';
    }};
};
// eight variants on one model, from the biomes at its lane's ends
SC.wastes_lithvars = () => {
  const s = scn({R:24, seed:121, y0:-10, biome:'end_wastes'});
  const V = {bare:['Bare','Plain pitted end stone: the common one, anywhere in the Wastes',C.es],grove:['Grove','A crown of small chorus: lanes ending in a Chorus Grove or the Margin','breath_moss'],shelf:['Shelf','Studded with crystal shards: Crystal Shelf lanes','shelf_crystal'],pooled:['Pooled','A crying-obsidian hollow on top, wet with tears: Kelp Forest edges',CRY],kelp:['Kelp-trailing','Void Tendrils trailing from its underside: the Void Kelp Forest','tendril_mat'],carved:['Carved','Worn First carvings on its flanks: First Margin lanes',BRICK],ruin:['Ruin-bearing','A broken purpur fragment, half a city wall: the Wastes, now and then',C.pur],pocked:['Pocked','Craters, obsidian scars and sheared edges: the deep Wastes',WORN]};
  const defs = {};
  for (const [k,[name,txt,col]] of Object.entries(V)) defs[k] = {name, cam:{t:V3(0,0,0), d:17, el:.25}, build(g){
      const vb = new VB(); island(vb,-12,-1,0,5,(x,z,n) => n > .6 ? col : C.es, 60 + name.length); vb.build(g);
      this.r = rig('lith', {v:k}); g.add(this.r.g); this.r.g.rotation.y = .5; },
    upd(t,T,Ls){ hideAll(Ls); this.r.g.position.y = Math.sin(T*.6)*.15; this.r.pose([['breathe',T],['drift',T]]); lab(Ls,0,name,0,5.6,0); lab(Ls,1,txt,0,-2.6,2.6); }};
  const S = pickScene(s, defs, 'grove', 2); S.cam = {target:V3(0,0,0), dist:17, el:.25, az:.7, min:6, max:60};
  S.update = function(T){ if (S.key) defs[S.key].upd.call(defs[S.key], 0, T, S.labels); };
  Object.defineProperty(S, 'film', {get:() => null});
  return S;
};
// brought down, it limps to shore and crumbles; the lane grows a new one
SC.wastes_lithlife = () => {
  const s = scn({R:40, seed:131, y0:-14, h:26, biome:'end_wastes'});
  const vb = new VB(); island(vb,-24,0,0,9,C.es,53); island(vb,24,0,0,9,C.es,54); vb.build(s); const sea = seaPlane(s);
  const li = rig('lith', {v:'bare'}), nu = rig('lith', {v:'bare'}); s.add(li.g, nu.g);
  const r1 = person(), mi = person('#d06a3d'); s.add(r1, mi); const pk = itemModel('pickaxe',.04); s.add(pk);
  const bits = Array.from({length:16}, (_,i) => bx(s,0,0,0,.5,.5,.5,i%3?C.es:C.es2)); const orbs = [0,1,2,3,4,5].map(() => orb(s,.3)); const bu = burst(s,'#d9d3a1');
  const Ls = L(4), hud = {t:'', p:V3(), hud:true}; Ls.push(hud);
  const X = t => t < 9 ? -6 + t*.6 : t < 15 ? -.6 - (t-9)*2.1 : -13.2;
  return {scene:s, cam:{fov:50}, labels:Ls,
    film:{dur:34, steps:[
      [0,'A Lith never fights back. It has 100 health, and only a pickaxe deals full damage; anything else does a fifth.'],
      [4.5,'Brought down mid-gap with a rider aboard, it doesn’t drop them in the void.'],
      [9,'It limps on at half speed to the nearer end of its lane…'],
      [15,'…and crumbles against the shore. The riders step off; end stone, its variant’s blocks and a lot of XP spill out.'],
      [21,'The lane stays. Five in-game days later it grows a new Lith.'],
      [26,'The new one starts small, at 0.3 of full size, and reaches full size over a day.']],
      cam(t){ return {p:kf([[0,0,8,14],[9,-2,7,16],[15,-14,8,14],[21,-6,14,26],[25,-4,6,12],[34,-3,7,14]],t), t:kf([[0,-4,1,0],[9,-6,1,0],[15,-14,0,0],[21,-8,0,0],[25,-12,1,0],[34,-12,1,0]],t)}; }},
    update(T){
      const t = this.ft; hideAll(Ls); sea.offset.set(T*.004, T*.002);
      const x = X(t), hp = Math.max(0, 100 - Math.floor(seg(t,1,6.5)*100)), crumbling = t > 15, gone = t > 18;
      li.g.visible = !gone; li.g.position.set(x, -.3, 0); li.g.rotation.y = -Math.PI/2;
      lithAt(li, crumbling ? 'crumble' : t > 1 && t < 6.5 && (t*2.5 % 1) < .3 ? 'hurt' : 'drift', T*(t > 9 && t < 15 ? .5 : 1), crumbling ? t-15 : (t*2.5 % 1)*.5);
      const ride = t < 16;
      r1.position.copy(ride ? V3(x+.8,1.2,.8) : kf([[16,-16,.5,1],[18,-18,.5,1]],t)); r1.userData.walk(T, t > 16 && t < 18);
      mi.position.copy(ride ? V3(x-.8,1.2,-.6) : kf([[16,-16,.5,-1.5],[18,-18.5,.5,-1.5]],t)); mi.rotation.y = ride ? 0 : -Math.PI/2; mi.userData.walk(T, t > 16 && t < 18);
      pk.visible = t > .5 && t < 7; pk.position.copy(mi.position).add(V3(.3,1.4,.6)); pk.rotation.x = Math.sin(T*10)*.8;
      bits.forEach((b,i) => { const u = seg(t, 16 + (i%5)*.1, 17.6); b.visible = t > 16 && t < 21; const a = i*2.4; b.position.set(-13.2 + Math.cos(a)*u*3.5, .4 + Math.sin(u*Math.PI)*2.2, Math.sin(a)*u*3.5); b.rotation.set(u*5, u*3, 0); });
      orbs.forEach((o,i) => { const u = seg(t, 16.2, 17.4); o.visible = t > 16.2 && t < 21; const a = i*1.05; o.position.set(-13.2 + Math.cos(a)*u*2.4, .8 + Math.sin(u*Math.PI)*2.6, Math.sin(a)*u*2.4); });
      pop(bu, V3(-13.2,0,0), (t-15.6)/1, 1.4);
      const days = t < 21 ? 0 : Math.min(6, (t-21)*1.1), gr = t < 26 ? .3 : .3 + .7*seg(t,26,32);
      nu.g.visible = t > 25.4; nu.g.position.set(-13.2, -.3 + Math.sin(T*.6)*.1, 0); nu.g.rotation.y = -Math.PI/2; nu.g.scale.setScalar(gr); lithAt(nu, 'dock', T, 3);
      lab(Ls,0, crumbling ? 'Crumbling' : t > 9 ? 'Limping to the nearer end' : 'Lith', x, 5.2, 0); Ls[0].hide = gone;
      if (t > 25.4) lab(Ls,1, `A new Lith, ${Math.round(gr*100)}% grown`, -13.2, 1.5 + 5*gr, 0);
      if (t > 16.5 && t < 21) lab(Ls,2,'End stone, its blocks, XP', -13.2, 3.4, 3);
      hud.t = t < 15 ? `Lith health ${hp} / 100 · pickaxe: full damage` : t < 21 ? 'Crumbled' : t < 26 ? `Lane empty · day ${days.toFixed(1)} of 5` : `Regrowing · ${Math.round(gr*100)}%`;
    }};
};
// a Lith Mooring: point a lane at it, call it with a bell, hold it with redstone
SC.wastes_mooring = () => {
  const s = scn({R:40, seed:141, y0:-14, h:26, biome:'end_wastes'});
  const vb = new VB(); island(vb,-22,0,0,8,C.es,55); island(vb,22,0,0,8,C.es,56); island(vb,10,0,26,7,C.es,57); vb.build(s); const sea = seaPlane(s);
  const MP = V3(10,1,20.5), MA = V3(-17,1,-3);
  const lode = blk(s,'lodestone',MP.x,MP.y,MP.z); bx(s,MP.x,MP.y+.51,MP.z,.6,.04,.6,'#d14f4f',{glow:1});
  const worn = [[1,0],[-1,0],[0,1],[0,-1]].map(([a,b]) => bx(s,MP.x+a,MP.y,MP.z+b,1,1,1,WORN));
  const loA = blk(s,'lodestone',MA.x,MA.y,MA.z); [[1,0],[-1,0],[0,1],[0,-1]].forEach(([a,b]) => bx(s,MA.x+a,MA.y,MA.z+b,1,1,1,WORN));
  const bell = new TH.Group(); bell.position.set(-18,1,2); bx(bell,0,.3,0,.1,1,.1,'dark_oak_planks'); bx(bell,0,1.1,0,.7,.6,.7,'gold_block'); s.add(bell);
  const lamp = blk(s,'redstone_lamp',-15,1,-5), lever = blk(s,'lever',-16,1,-3), dust = blk(s,'redstone_wire',-15.5,1,-4); dust.material = dust.material.clone();
  const li = rig('lith', {v:'carved'}); s.add(li.g); const pl = person(); s.add(pl); const cp = itemModel('lodestone-compass',.04); s.add(cp);
  const lane = beamMesh(s,'#c58cff',.08); const bu = burst(s,'#d14f4f');
  const A = V3(-13.5,-.3,0), B = V3(13.5,-.3,0), Cc = V3(10,-.3,15.5);
  const Ls = L(5), hud = {t:'', p:V3(), hud:true}; Ls.push(hud);
  return {scene:s, cam:{fov:50}, labels:Ls,
    film:{dur:40, steps:[
      [0,'A Lith Mooring is a vanilla Lodestone with Worn End Stone on all four sides, built beside open void.'],
      [5,'Link a Lodestone Compass to it, the ordinary way.'],
      [8.5,'Use the linked compass on a docked Lith. The end it is docked at stays; the other end moves to your Mooring.'],
      [12,'Only if the line is clear, the gap is 24 to 160 blocks, and both ends stay within 256 blocks of the Lith’s home.'],
      [14,'It crosses to the new end and docks beside the Mooring.'],
      [24,'Ring a bell within 8 blocks of a Mooring to call the Lith. It finishes any crossing first.'],
      [32,'While a Mooring has a redstone signal the Lith waits there. A comparator reads 15 while it is docked, so a station can light up.']],
      cam(t){ return {p:kf([[0,18,6,30],[5,16,5,28],[8,-4,12,16],[13,0,22,40],[24,-10,8,14],[31,-10,8,14],[32,-24,6,6],[40,-22,7,8]],t), t:kf([[0,10,1,20],[5,10,1.5,20],[8,-14,1,0],[13,0,0,8],[24,-16,1,0],[31,-16,1,0],[32,-15,1,-3],[40,-15,1,-3]],t)}; }},
    update(T){
      const t = this.ft; hideAll(Ls); sea.offset.set(T*.004, T*.002);
      worn.forEach((w,i) => { const k = seg(t, .8 + i*.7, 1.2 + i*.7); w.scale.setScalar(Math.max(.01,k)); });
      // where the lane's far end is: B, then the Mooring
      const far = t < 10 ? B : Cc;
      let p, dk; if (t < 14) { p = A; dk = true; } else if (t < 22) { p = A.clone().lerp(Cc, seg(t,14,22)); dk = false; } else if (t < 25) { p = Cc; dk = true; } else if (t < 31) { p = Cc.clone().lerp(A, seg(t,25,31)); dk = false; } else { p = A; dk = true; }
      li.g.position.copy(p); const d = (t < 22 ? Cc.clone().sub(A) : A.clone().sub(Cc)); li.g.rotation.y = ang(d.x, d.z); lithAt(li, dk ? 'dock' : 'drift', T, 3);
      beamBetween(lane, A.clone().setY(-1.5), (t < 10 ? B : t < 12 ? B.clone().lerp(Cc, seg(t,10,12)) : Cc).clone().setY(-1.5));
      pop(bu, MP.clone().add(V3(0,1,0)), (t-6)/.8);
      const pm = go(pl, [[0,12,.5,23],[5,12,.5,23],[7,11.3,.5,22],[7.9,11.3,.5,22],[8,-17,.5,1],[11,-15,.5,.6],[24,-15,.5,.6],[24.5,-17.6,.5,1.6],[31.8,-17.6,.5,1.6],[32.5,-16.5,.5,-2.4],[40,-16.5,.5,-2.4]], t, {face:t < 8 ? MP : t < 24 ? p : t < 32 ? bell.position : lever.position}); pl.userData.walk(T, pm);
      cp.visible = t > 5 && t < 12; cp.position.copy(pl.position).add(V3(.5,1.5,.3)); cp.rotation.y = T;
      bell.rotation.z = t > 24.5 && t < 26 ? Math.sin(T*20)*.3 : 0;
      const on = t > 33; lever.position.y = on ? 1.4 : 1; const lit = on || (dk && t > 31); lamp.material = lit ? M('#ffd27a', {glow:1}) : bgeo('redstone_lamp').mat; dust.material.color.set(on ? '#ffffff' : '#5a3a3a');
      lab(Ls,0,'Lith Mooring', MP.clone().add(V3(0,2,0))); Ls[0].hide = t > 8 && t < 22;
      if (t > 8 && t < 14) lab(Ls,1, t < 10 ? 'Lane: docked end stays…' : '…far end moves to the Mooring', 0,1,8);
      if (t > 23.5 && t < 31) lab(Ls,2,'Bell within 8 blocks', -18,3.4,2);
      if (t > 31.5) lab(Ls,3, on ? 'Signal: it waits · comparator 15' : 'Comparator reads 15 while docked', -15,2.6,-5);
      lab(Ls,4,'Lith', p.clone().add(V3(0,5.4,0))); Ls[4].hide = t < 8;
      hud.t = t < 10 ? 'Lane: A ↔ B' : t < 12 ? 'The Lith turns toward the Mooring' : t < 33 ? 'Lane: A ↔ Mooring' : 'Held by redstone';
    }};
};


// ---------- rough terrain ----------
// a land chunk cut open at z = 0: hfn gives the top at (x, z); the underside tapers like an island
function land(vb, r, hfn, o={}){
  const ox = o.x || 0, oy = o.y || 0, oz = o.z || 0, keep = o.keep || (() => true), cut = o.cut !== false;
  for (let x=-r;x<=r;x++) for (let z=-r;z<=(cut ? 0 : r);z++){
    const d = Math.hypot(x,z), n = hn(x+ox, z+oz, 7); if (d > r - .3 + (n-.5)*1.2) continue; if (!keep(x,z)) continue;
    const top = Math.round(hfn(x,z,d)), depth = Math.max(2, Math.round(Math.pow(1 - d/(r+1), 1.4)*r*.9 + n*2));
    for (let y=-depth; y<=top; y++){ if (o.hole && o.hole(x,y,z)) continue; const face = cut && z === 0; vb.add(ox+x, oy+y, oz+z, y === top ? (o.topc ? o.topc(x,z) : C.es) : face ? (hn(x,y,1) > .5 ? C.es2 : C.es) : (hn(x,y,z) > .55 ? C.es2 : C.es)); }
  }
}
function spireVB(vb, x0, y0, z0, h, base, seed, dir=1){ for (let k=0;k<h;k++){ const u = k/h, rr = Math.max(.4, base*Math.pow(1-u, 1.1)*(.8 + hn(k,seed,3)*.4)); const jx = Math.round((hn(k,seed,5)-.5)*u*2), jz = Math.round((hn(seed,k,6)-.5)*u*2); for (let a=-Math.ceil(rr);a<=Math.ceil(rr);a++) for (let b=-Math.ceil(rr);b<=0;b++) if (Math.hypot(a,b) <= rr) vb.add(x0+a+jx, y0+k*dir, z0+b+jz, hn(a,k,b) > .6 ? C.es2 : C.es); } }
SC.wastes_rough = () => {
  const s = scn({R:30, seed:151, y0:-12, h:26, biome:'end_wastes'});
  const R = 13, hill = (x,z,d) => 2.5*(1 - (d/R)*(d/R));
  const defs = {
    smooth:{name:'Domain: smooth', build(g){ const vb = new VB(); land(vb,R,hill); vb.build(g); },
      upd(T,Ls){ lab(Ls,0,'Inside a living domain: smooth. The dragon holds space together.',0,7,0); lab(Ls,1,'Roughness 0 · Margin 0.25 · Wastes and Shelf 0.6 · deep Wastes 1',0,-11,0); }},
    shear:{name:'Sheared', build(g){ const a = new VB(), b = new VB(); land(a,R,hill,{keep:(x,z) => x*.8 + z*.3 < 1}); land(b,R,hill,{keep:(x,z) => x*.8 + z*.3 >= 1}); a.build(g); this.hi = new TH.Group(); b.build(this.hi); g.add(this.hi); this.cutl = bx(g,1.2,2,0,.08,20,.08,'#ff6a6a',{glow:1}); },
      upd(T,Ls){ const c = T % 7, rise = c < 1.5 ? 0 : c < 3 ? seg(c,1.5,3)*5 : c < 5.5 ? 5 : 5*(1-seg(c,5.5,6.5)); this.hi.position.y = Math.round(rise); lab(Ls,0,`Sheared: one side slips up ${Math.round(rise)} blocks (2 to 6) along a straight cut`,0,9,0); lab(Ls,1,'A cell 96 blocks wide may hold one shear: 45% at full roughness, reaching 72 blocks from its centre',0,-11,0); }},
    step:{name:'Stepped', build(g){ const h = (x,z,d) => 9*(1 - d/R); this.a = new TH.Group(); this.b = new TH.Group(); const va = new VB(), vb2 = new VB(); land(va,R,h); land(vb2,R,(x,z,d) => Math.floor(h(x,z,d)/3)*3); va.build(this.a); vb2.build(this.b); g.add(this.a, this.b); },
      upd(T,Ls){ const on = (T % 6) > 3; this.a.visible = !on; this.b.visible = on; lab(Ls,0, on ? 'Stepped: each slope cut down to the step below, 3 blocks a step, never raised' : 'The same slope before it is stepped',0,12,0); lab(Ls,1,'Half the land comes out stepped at full roughness',0,-11,0); }},
    spire:{name:'Spires', build(g){ const vb = new VB(); land(vb,R,hill); vb.build(g); this.sp = [[-6,2.5,0,14,2.6,1],[4,2,0,9,2,2],[7,1.5,-4,18,2.2,3]].map(([x,y,z,h,b,sd]) => { const G = new TH.Group(), v = new VB(); spireVB(v,0,0,0,h,b,sd); v.build(G); G.position.set(x,y,z); g.add(G); return G; });
        this.hang = new TH.Group(); const hv = new VB(); spireVB(hv,0,0,0,11,2.4,9,-1); hv.build(this.hang); this.hang.position.set(-1,-9,0); g.add(this.hang); },
      upd(T,Ls){ const k = seg(T % 8, .5, 3.5); this.sp.forEach((G,i) => G.scale.y = Math.max(.02, seg(T % 8, .5 + i*.5, 3 + i*.5))); this.hang.scale.y = Math.max(.02, seg(T % 8, 3, 5)); lab(Ls,0,'Jagged spires, 7 to 20 blocks: 25% a chunk at full roughness',0,20,0); lab(Ls,1,'60% of spired islands also grow a hanging spire underneath',-1,-21,0); }},
    big:{name:'Big spire', build(g){ const vb = new VB(), Rb = 22; land(vb,Rb,(x,z,d) => 3*(1 - (d/Rb)*(d/Rb)), {}); const sv = new VB(); spireVB(sv,0,0,0,56,10,4); this.G = new TH.Group(); sv.build(this.G, .5); this.G.position.set(0,1.5,0); vb.build(g, .5); g.add(this.G); },
      upd(T,Ls){ this.G.scale.y = Math.max(.02, seg(T % 9, .5, 5)); lab(Ls,0,'Big spires are the island’s own shape: base radius 7 to 13, rising 34 to 62 blocks',0,30,0); lab(Ls,1,'One cell in 192 blocks, on its thickest land; never within 80 blocks of a city, a First well or a relay',0,-12,0); }},
    pocked:{name:'Pocked', build(g){ const cr = [[2,-1,5],[-6,-2,3.2]], dep = (x,z) => { let m = 0; for (const [cx,cz,r] of cr){ const d = Math.hypot(x-cx,z-cz); if (d < r) m = Math.max(m, 4*(1 - (d/r)*(d/r))); } return m; };
        this.a = new TH.Group(); this.b = new TH.Group(); const va = new VB(), vb2 = new VB(); land(va,R,hill); land(vb2,R,(x,z,d) => hill(x,z,d) - Math.round(dep(x,z)), {topc:(x,z) => dep(x,z) > .5 ? WORN : C.es}); va.build(this.a); vb2.build(this.b); g.add(this.a, this.b);
        this.pools = cr.map(([x,z,r]) => { const m = tearBox(this.b, x, -1.2, Math.min(0,z), r*1.1, .2, r*.9); return m; }); },
      upd(T,Ls){ const on = (T % 7) > 2.5; this.a.visible = !on; this.b.visible = on; this.pools.forEach((p,i) => p.scale.y = .2 + seg(T % 7, 3 + i*.4, 4.5)*.6); lab(Ls,0, on ? 'Pocked: craters 4 blocks deep, each with a void-tear pool' : 'Deep Wastes ground, before',0,8,0); lab(Ls,1,'Only in the deep Wastes (the Void Kelp Forest): 20% a chunk. Ground under structures is left alone.',0,-11,0); }}
  };
  for (const d of Object.values(defs)){ const u = d.upd; d.upd = function(t,T,Ls){ hideAll(Ls); u.call(this,T,Ls); }; d.cam = {t:V3(0,-1,0), d:50, el:.22}; }
  defs.big.cam = {t:V3(0,8,0), d:95, el:.12}; defs.spire.cam = {t:V3(0,1,0), d:66, el:.1};
  const S = pickScene(s, defs, 'shear', 2); S.cam = {target:V3(0,0,0), dist:38, el:.18, az:.35, min:10, max:140};
  S.update = function(T){ if (S.key) defs[S.key].upd.call(defs[S.key], 0, T, S.labels); };
  Object.defineProperty(S, 'film', {get:() => null});
  return S;
};
// roughness by zone: the same island rolls, multiplied by each zone's roughness
SC.wastes_roughdial = () => {
  const s = scn({R:40, seed:161, y0:-10, h:24});
  const Z = [['Domain',0],['First Margin',.25],['Wastes',.6],['Deep Wastes',1]];
  const spots = [[-16,-8],[0,-10],[16,-8],[-16,8],[0,10],[16,8]];
  const groups = Z.map(([name, ro], zi) => { const G = new TH.Group(), vb = new VB(), tags = [];
    spots.forEach(([cx,cz],i) => { const r = 6, roll = k => hn(i*3.1, k*7.7, 11);
      const shear = roll(1) < .45*ro, step = roll(2) < .5*ro, spire = roll(3) < .25*ro*2.2, crater = zi === 3 && roll(4) < .2*ro*2.5;
      const h0 = (x,z,d) => 3.5*(1 - d/r); let hf = step ? (x,z,d) => Math.floor(h0(x,z,d)/2)*2 : h0;
      const hf2 = crater ? (x,z,d) => hf(x,z,d) - (Math.hypot(x-1,z) < 2.5 ? 2 : 0) : hf;
      land(vb, r, shear ? (x,z,d) => hf2(x,z,d) + (x > 0 ? 3 : 0) : hf2, {x:cx, z:cz, cut:false, topc:(x,z) => crater && Math.hypot(x-1,z) < 1.5 ? C.obs : C.es});
      if (spire) spireVB(vb, cx-2, Math.round(hf2(-2,0,2))+1, cz, 8 + Math.round(roll(5)*8), 1.6, i+zi*9);
      tags.push([V3(cx, 9, cz), [shear && 'sheared', step && 'stepped', spire && 'spire', crater && 'crater'].filter(Boolean).join(', ') || 'smooth']); });
    vb.build(G); G.visible = false; s.add(G); return {G, tags, name, ro}; });
  const Ls = L(7); let cur = 2;
  const set = i => { cur = i; groups.forEach((g,k) => g.G.visible = k === i); };
  set(2);
  return {scene:s, labels:Ls, cam:{target:V3(0,0,0), dist:58, el:.55, az:.3, min:20, max:140},
    act(a){ if (a.startsWith('zone')) set(+a.slice(4)); },
    update(T){ const g = groups[cur]; g.tags.forEach(([p,tx],i) => lab(Ls,i,tx,p)); lab(Ls,6,`${g.name}: roughness ${g.ro}`,0,14,0); }};
};
// ---------- baby mobs ----------
SC.wastes_babies = () => {
  const s = scn({R:24, seed:171, y0:-6});
  const ground = (g, r=9, col=C.es) => { const vb = new VB(); island(vb,0,0,0,r,(x,z,n) => n > .9 ? C.es2 : col, 77); vb.build(g); };
  const mob = (g, id, sc, x, y, z, ry=0) => { const R = rig(id); R.g.scale.setScalar(sc); R.g.position.set(x,y,z); R.g.rotation.y = ry; g.add(R.g); return R; };
  const defs = {
    grazer:{name:'Breath Grazers', cam:{t:V3(0,4,0), d:22}, build(g){ ground(g); this.cl = storm(W.cloudBoxes(g, 10, 10, 7, '#d78fcf', .18, 3)); this.m = [[1,0],[1,2.1],[.5,1],[.5,3.1]].map(([sc,a]) => mob(g,'breath-grazer',sc*1.6,0,4,0)); this.a = [0,2.1,1,3.1]; },
      upd(T,Ls){ this.m.forEach((R,i) => { const a = T*.2 + this.a[i], r = i < 2 ? 5 : 3.4; R.g.position.set(Math.cos(a)*r, 4.5 + Math.sin(T+i)*.3, Math.sin(a)*r); R.g.rotation.y = -a; R.play('drift', T+i); }); lab(Ls,0,'Babies of a Grazer herd',this.m[2].g.position.clone().add(V3(0,2,0))); lab(Ls,1,'Herd size reads the domain’s age',0,9,0); }},
    drifter:{name:'Void Drifters', cam:{t:V3(0,-12,0), d:20}, build(g){ this.sea = seaPlane(g,-14); this.m = [[2.2,0],[1.2,2],[.6,1],[.5,3.5]].map(([sc]) => mob(g,'void-drifter',sc,0,-13.3,0)); this.sc = [5,3,2,4]; this.pod = itemModel('tendril-pod',.06); g.add(this.pod); },
      upd(T,Ls){ this.sea.offset.set(T*.004,0); this.m.forEach((R,i) => { const a = T*.15 + i*1.6, r = this.sc[i]; R.g.position.set(Math.cos(a)*r, -13.3, Math.sin(a)*r); R.g.rotation.y = -a; R.play('drift', T+i); }); this.pod.position.set(0,-12,0); this.pod.rotation.y = T; lab(Ls,0,'Large and small Drifters, and their babies',0,-9,0); lab(Ls,1,'Tendril Pods or Chorus Fruit breed them',0,-11,0); }},
    wyrm:{name:'Wyrm eggs', cam:{t:V3(0,8,0), d:26}, build(g){ ground(g); W.bigChorus(g,0,.5,0,11); this.egg = new TH.Group(); blk(this.egg,'wyrm_egg',0,.5,0); this.egg.position.set(0,11,0); g.add(this.egg); this.w = [mob(g,'wyrm',1.6,0,0,0), mob(g,'wyrm',1.6,0,0,0)]; this.h = mob(g,'wyrm',.7,0,0,0); },
      upd(T,Ls){ this.w.forEach((R,i) => { const a = T*.25 + i*Math.PI, r = 7; R.g.position.set(Math.cos(a)*r, 10 + Math.sin(T+i), Math.sin(a)*r); R.g.rotation.y = -a; R.play('swim', T); }); const k = T % 8, hatched = k > 4; this.egg.visible = !hatched; this.egg.rotation.z = k > 3 && k < 4 ? Math.sin(T*20)*.15 : 0; this.h.g.visible = hatched; this.h.g.position.set(Math.cos(T*.5)*2.5, 11.5 + (k-4)*.3, Math.sin(T*.5)*2.5); this.h.g.rotation.y = -T*.5; this.h.play('hover', T);
        lab(Ls,0, hatched ? 'A hatchling: a healthy domain' : 'An egg in the chorus crown', 0,13.5,0); lab(Ls,1,'Laid by two Wyrms sharing one large chorus tree in an old domain; no player breeding',0,-3,0); }},
    crawler:{name:'Chorus Crawler nymphs', cam:{t:V3(0,2,0), d:12}, build(g){ ground(g,7); W.chorusPlant(g,-2,.5,-1,1); W.chorusPlant(g,3,.5,-2,.9); const hv = new TH.Group(); blk(hv,'chorus_hive',0,0,0,{s:1.5}); hv.position.set(0,2.2,-2.6); g.add(hv); bx(g,0,1.2,-2.6,.2,1.4,.2,'chorus_plant');
        this.ad = [mob(g,'chorus-crawler',1.6,-1.6,.5,1), mob(g,'chorus-crawler',1.6,2.6,.5,.6)]; this.ny = [mob(g,'chorus-crawler',.8,-.5,.5,-.8), mob(g,'chorus-crawler',.8,.8,.5,-1)]; },
      upd(T,Ls){ this.ad.forEach((R,i) => R.play('tend', T+i)); this.ny.forEach((R,i) => { R.g.rotation.y = Math.sin(T*.5+i)*1.2; R.play(i ? 'idle' : 'walk', T); }); lab(Ls,0,'Nymphs: half size and pale, staying by the hive for a day',0,1.8,-.8); lab(Ls,1,'Adults tend chorus up to 8 blocks out',-1.6,1.9,1); }},
    brewer:{name:'Brewer buds', cam:{t:V3(0,1,0), d:7}, build(g){ ground(g,6,C.pur); this.a = mob(g,'end-brewer',1,-.6,.5,0,.4); this.b = mob(g,'end-brewer',.5,.9,.5,.6,-.4); },
      upd(T,Ls){ this.a.play('idle',T); this.b.play('walk',T); this.b.g.position.x = .9 + Math.sin(T*.5)*.4; lab(Ls,0,'Fed its own Residue, a Brewer buds once a day',-.6,2.1,0); lab(Ls,1,'The bud grows up over a day',.9,1.3,.6); }},
    seam:{name:'Seam Crawler hatchlings', cam:{t:V3(0,1,0), d:11}, build(g){ const vb = new VB(); for (let x=-6;x<=6;x++) for (let z=-5;z<=2;z++){ vb.add(x,0,z,C.es); if (z === -5) for (let y=1;y<=4;y++) vb.add(x,y,z, hn(x,y,1) > .8 ? 'pinstone' : C.es2); } vb.add(-3,2,-4,'crawler_sac'); vb.build(g); bx(g,-3,2,-3.48,.3,.3,.02,'#6a3fd0',{glow:1});
        this.ad = mob(g,'seam-crawler',1,-3,.5,-1.5,.4); this.h = [mob(g,'seam-crawler',.45,.5,.5,0), mob(g,'seam-crawler',.45,-1.2,.5,1)]; this.f = mob(g,'tear-frog',1.4,3,.5,.4,-1.6); },
      upd(T,Ls){ this.ad.play('idle',T); this.h.forEach((R,i) => { R.play('walk',T+i); R.g.rotation.y = Math.sin(T*.4+i)*1.5; }); const k = T % 4; this.f.play(k > 2.4 && k < 2.9 ? 'tongue' : 'idle', k > 2.4 ? k-2.4 : T); this.h[0].g.visible = !(k > 2.8 && k < 3.8);
        lab(Ls,0,'Hatchlings: 0.45 the size, 8 health',.5,1.4,0); lab(Ls,1,'Tear Frogs eat them until they grow up (12,000 ticks)',3,1.6,.4); }},
    frog:{name:'Tear Frogs', cam:{t:V3(0,.6,0), d:8}, build(g){ ground(g,6); tearBox(g,0,.45,-1.6,3,.1,2,'#1f7a80'); this.a = mob(g,'tear-frog',1.4,-1.8,.5,.8,1.2); this.b = mob(g,'tear-frog',1.4,1.8,.5,.8,-1.2); this.c = mob(g,'tear-frog',1.4,0,.5,2.6,0); this.fr = itemModel('chorus',.04); g.add(this.fr); },
      upd(T,Ls){ const k = T % 8; this.a.play(k > 2 && k < 3.6 ? 'croak' : 'idle', k > 2 ? k-2 : T); this.b.play('idle', T+1); this.c.g.visible = k > 4; this.c.g.scale.setScalar(1.4*seg(k,4,4.6)); this.c.play(k > 4.6 && k < 5.4 ? 'leap' : 'idle', k-4.6);
        this.fr.visible = k < 2; this.fr.position.set(0,1.2 + Math.sin(T*2)*.1,.6); this.fr.rotation.y = T; lab(Ls,0,'Two fed frogs make a new frog outright',0,2.4,.6); lab(Ls,1,'No frogspawn, no tadpoles',0,-1.6,1); }}
  };
  for (const d of Object.values(defs)){ const u = d.upd; d.upd = function(t,T,Ls){ hideAll(Ls); u.call(this,T,Ls); }; }
  const S = pickScene(s, defs, 'grazer', 2); S.cam = {target:V3(0,3,0), dist:22, el:.3, az:.6, min:4, max:80};
  S.update = function(T){ if (S.key) defs[S.key].upd.call(defs[S.key], 0, T, S.labels); };
  Object.defineProperty(S, 'film', {get:() => null});
  return S;
};


// ---------- End caves ----------
// a big island cut open at z = 0, with a crack in its side, two fissures, a chamber, a geode, veins and a pool
function caveIsland(s, o={}){
  const vb = new VB(), R = 22, H = 26, geo = V3(-13,-13,-1.4), ch = V3(2,-14.5,-3);
  const carve = (x,y,z) => {
    if (y > -5) return false;
    const crack = Math.abs(y+8.5) < 1.1 && x < -8.5 && x > -22 && z > -3;
    const f1 = Math.abs(x*.9 + Math.sin(y*.35)*1.6 - 4) < 1 && y > -18 && z > -9;
    const f2 = Math.abs(x + 9 + Math.sin(y*.3+1)*.8) < .95 && y > -17.5 && y < -6 && z > -6;
    const pas = Math.abs(y+15.5) < 1.6 && x > -10.5 && x < -2 && z > -5;
    const c = Math.pow((x-ch.x)/6.5,2) + Math.pow((y-ch.y)/3.4,2) + Math.pow((z-ch.z)/5,2) < 1;
    const under = Math.abs(x-6.5) < .8 && y < -17 && z > -3;
    return crack || f1 || f2 || pas || c || under; };
  const deco = [];
  for (let x=-R;x<=R;x++) for (let z=-R;z<=0;z++) for (let y=-H;y<=0;y++){
    const d = Math.hypot(x,z), lim = R*(1 - Math.pow(-y/H, 1.6)) - hn(x,z,3)*1.5; if (d > lim) continue;
    if (carve(x,y,z)) continue;
    const gd = Math.hypot(x-geo.x, y-geo.y, z-geo.z); if (gd < 2) continue;
    let c = hn(x,y*3,z) > .55 ? C.es2 : C.es, op;
    const wall = carve(x+1,y,z)||carve(x-1,y,z)||carve(x,y+1,z)||carve(x,y-1,z)||carve(x,y,z+1);
    if (gd < 3.2) c = gd < 2.7 ? (hn(x,y,z) > .85 ? 'budding_amethyst' : 'amethyst_block') : 'calcite';
    else if (y === 0) c = C.es;
    else if (Math.abs(x*.5 + y*.9 + 2) < .8 && x > 7) c = hn(x,y,z) > .7 ? CRY : C.obs;
    else if (wall && y < -15 && hn(x*3,y,z*5) > .85 && x < 8) c = BRICK;
    else if (wall) c = hn(x,y,z) > .5 ? C.es2 : C.es;
    if (z === 0 && !wall && c !== C.obs && c !== CRY && gd >= 3.2) c = hn(x,y,1) > .5 ? C.es2 : C.es;
    vb.add(x,y,z,c,op);
  }
  for (let x=-1;x<=5;x++) for (let z=-5;z<=0;z++) if (Math.pow((x-2)/3.6,2) + Math.pow((z+3)/2.6,2) < 1) tearBox(s,x,-17.6,z,1,.875,1,'#1f7a80');
  vb.build(s);
  return {geo, ch, carve};
}
function sacObj(g, x, y, z, ry=0){ const S = new TH.Group(); S.position.set(x,y,z); S.rotation.y = ry; blk(S,'crawler_sac',0,0,0,{s:.8}); const e = bx(S,0,0,.41,.3,.3,.02,'#6a3fd0',{glow:1}); g.add(S); S.userData.e = e; return S; }
SC.wastes_cavefly = () => {
  const s = new TH.Scene(); lights(s,.62,.7); atmos(s,{R:30, y0:-30, h:40, n:90, seed:181, col:'#8f7ad8', size:2});
  const K = caveIsland(s);
  const sacs = [[6.4,-12.6,-.6,-1.2],[-3,-15.5,-3.4,0],[-8,-12,-1,1.4]].map(([x,y,z,r]) => sacObj(s,x,y,z,r));
  const pl = person(); s.add(pl);
  const cr = [rig('seam-crawler'), rig('seam-crawler'), rig('seam-crawler')]; cr.forEach(c => s.add(c.g));
  const hat = rig('seam-crawler'); hat.g.scale.setScalar(.45); s.add(hat.g);
  const fl = blk(s,'teal_void_froglight',1,-17,-1); const lt = new TH.PointLight('#7cf0d8', 0, 14, 1.6); lt.position.set(1,-16,0); s.add(lt);
  const glow = new TH.Mesh(new TH.SphereGeometry(1,16,10), new TH.MeshBasicMaterial({color:'#7cf0d8', transparent:true, opacity:.08, depthWrite:false, blending:TH.AdditiveBlending})); glow.position.set(1,-16.5,-1); s.add(glow);
  const Ls = L(6);
  const burstMove = (t, a, b, t0, t1) => { const n = Math.floor((t1-t0)/1.3), u = (t-t0)/(t1-t0)*n, k = Math.floor(u), f = u-k; const g2 = f < .62 ? f/.62 : 1; return a.clone().lerp(b, Math.min(1,(k + g2)/n)); };
  return {scene:s, cam:{fov:55}, labels:Ls,
    film:{dur:46, steps:[
      [0,'End caves are cut only inside the big islands. A small island stays solid, so a cave is somewhere you go into, never a hole out of the bottom.'],
      [4.5,'Entrances are cracks in the side and the underside. The top keeps its vanilla look: at least 10 solid blocks over every cave.'],
      [9,'Tall, narrow fissures, about 44 blocks apart and three times taller than they are long.'],
      [13.5,'In the walls: amethyst geodes shelled in end stone…'],
      [17.5,'…and veins of obsidian and Crying Obsidian. No ore, on purpose.'],
      [21.5,'Rounded chambers, about 22 blocks across. No lava, no water.'],
      [25,'A Seam Crawler waits at the top of a fissure and lets go onto whoever passes below.'],
      [29,'Deep chambers, below Y 26, hold small void-tear pools and old First carvings: lore only, no sculk.'],
      [32.5,'Crawler Sacs on the walls hatch Seam Crawlers while it is dark and a player is near.'],
      [37,'Place a light. Seam Crawlers never step into light of 10 or more; one caught in it runs for the dark, and the sacs stop hatching.']],
      cam(t){ return {p:kf([[0,-38,-6,40],[3.5,-38,-6,40],[4.5,-30,-9,18],[8,-30,-9,18],[9,-11,-11,12],[12.5,-11,-11,12],[13.5,-15,-12,10],[16.5,-15,-12,10],[17.5,13,-6,13],[20.5,13,-6,13],[21.5,3,-12,16],[24,3,-12,16],[25,6,-12,10],[28,6,-12,10],[29,1,-14,10],[32,1,-14,10],[32.5,3,-12,9],[36,3,-12,9],[37,1,-12,13],[42,1,-12,13],[46,-10,-6,40]],t), t:kf([[0,-4,-10,-4],[3.5,-4,-10,-4],[4.5,-17,-9,-1],[8,-17,-9,-1],[9,-9,-12,-1],[12.5,-9,-12,-1],[13.5,-13,-13,-1],[16.5,-13,-13,-1],[17.5,11,-9,-1],[20.5,11,-9,-1],[21.5,2,-15,-3],[24,2,-15,-3],[25,4,-14,-1],[28,4,-14,-1],[29,2,-17,-3],[32,2,-17,-3],[32.5,6,-14,-1],[36,6,-14,-1],[37,0,-15,-2],[42,0,-15,-2],[46,-2,-12,-4]],t)}; }},
    update(T){
      const t = this.ft; hideAll(Ls);
      // you: in at the side crack, down the second fissure, through to the chamber
      const pk = [[0,-21,-9.5,-1],[4,-21,-9.5,-1],[9,-10,-9.5,-.5],[11,-9.2,-16.6,-.5],[13,-9.2,-17.5,-.5],[18,-4,-17.5,-.5],[22,1,-17.5,.2],[24.5,4,-17.5,.2],[28,4,-17.5,.2],[33,-.4,-17.5,.2],[46,-.4,-17.5,.2]];
      const pm = go(pl, pk, t); pl.userData.walk(T, pm && !(t > 9 && t < 13)); if (!pm) turnTo(pl, t < 33 ? V3(4,-12,-1) : V3(1,-17,-1));
      // a crawler on the first fissure's wall drops at 25.4
      const c0 = cr[0]; if (t < 25.4) { c0.g.position.copy(burstMove(T % 6 + 0, V3(3.2,-8,-.6), V3(3.2,-11,-.6), 0, 6)); c0.g.rotation.set(0,0,-Math.PI/2); c0.play((T*1.3 % 1.3) < .8 ? 'walk' : 'freeze', T); }
      else { const u = seg(t,25.4,26.2); c0.g.position.copy(V3(3.2,-11,-.6).lerp(V3(4.6,-17.5,.2), u)); c0.g.rotation.set(0,1.2,-Math.PI/2*(1-u)); c0.play(u < 1 ? 'leap' : 'attack', t-25.4); if (t > 27.4) { c0.g.position.lerp(V3(7,-17.5,-3), seg(t,27.4,28.4)); c0.play('walk', T); } }
      // one on the chamber wall, caught by the light
      const c1 = cr[1], lit = t > 37.4; const c1p = lit ? V3(-1.4,-15.5,-2).lerp(V3(-7.6,-16.5,-1.4), seg(t,37.8,40)) : burstMove(T % 7, V3(-1.6,-16.5,-2), V3(-.4,-16.5,-4), 0, 7);
      c1.g.position.copy(c1p); c1.g.rotation.set(0, lit ? -Math.PI/2 : .4, 0); c1.play(lit && t < 40 ? 'walk' : (T*1.3 % 1.3) < .8 ? 'walk' : 'freeze', T*(lit ? 2 : 1));
      cr[2].g.position.set(-8.6,-12 + Math.sin(Math.floor(T*1.2))*1.5,-1.2); cr[2].g.rotation.set(0,0,Math.PI/2); cr[2].play('idle', T);
      // the sac hatches in the dark, not once the light is down
      const hk = seg(t,33.4,34.4); sacs[0].scale.setScalar(1 + (t > 32.5 && t < 33.6 ? Math.sin(T*14)*.08 : 0)); sacs.forEach(q => q.userData.e.material = M(lit ? '#3a2a5a' : '#6a3fd0', lit ? {} : {glow:1}));
      hat.g.visible = t > 33.4; hat.g.position.copy(V3(5.8,-12.8,-.2).lerp(V3(6,-17.5,-.4), hk)); hat.g.rotation.set(0,-1.4,0); hat.play('walk', T);
      fl.visible = lit; lt.intensity = lit ? 1.6 : 0; glow.visible = lit; glow.scale.setScalar(lit ? 7 : 1);
      if (t < 9) { lab(Ls,0,'Side crack', -18,-6.5,0); lab(Ls,1,'Underside crack', 6.5,-22,0); }
      if (t > 8.5 && t < 13.5) lab(Ls,0,'Fissure', -9,-6.4,0);
      if (t > 13 && t < 17.5) lab(Ls,1,'Amethyst geode', K.geo.clone().add(V3(0,3.6,1)));
      if (t > 17 && t < 21.5) lab(Ls,2,'Obsidian and Crying Obsidian', 11,-6,0);
      if (t > 21 && t < 25) lab(Ls,3,'Chamber', 2,-10.5,0);
      if (t > 24.5 && t < 28.5) lab(Ls,4,'Seam Crawler drops', c0.g.position.clone().add(V3(0,1.4,0)));
      if (t > 28.5 && t < 32.5) { lab(Ls,0,'Void-tear pool', 2,-16.4,0); lab(Ls,1,'Old First carvings', -3,-15,0); }
      if (t > 32.5 && t < 37) lab(Ls,2,'Crawler Sac hatching', 6.4,-11.2,0);
      if (t > 37) { lab(Ls,3,'Void Froglight: light 15', 1,-15.5,0); lab(Ls,4,'Runs for the dark', c1.g.position.clone().add(V3(0,1.4,0))); Ls[4].hide = t > 41; }
    }};
};
// how a cave is cut: pick a layer
SC.wastes_cavegen = () => {
  const s = new TH.Scene(); lights(s,.55,.65); atmos(s,{R:30, y0:-30, h:40, n:80, seed:191, col:'#8f7ad8', size:2});
  const K = caveIsland(s);
  const mk = (col, op=.35) => new TH.MeshBasicMaterial({color:col, transparent:true, opacity:op, depthWrite:false, side:TH.DoubleSide});
  const defs = {
    big:{name:'Big islands only', build(g){ this.m = new TH.Mesh(new TH.RingGeometry(14,22.5,48), mk('#ffd27a',.25)); this.m.rotation.x = -Math.PI/2; this.m.position.y = .6; g.add(this.m); this.e = new TH.Mesh(new TH.CircleGeometry(14,48), mk('#2fa38f',.25)); this.e.rotation.x = -Math.PI/2; this.e.position.y = .62; g.add(this.e); },
      upd(T,Ls){ this.e.material.opacity = .2 + Math.sin(T*2)*.08; lab(Ls,0,'Caves only where the island’s height value (0 at the shore, 80 on a full plateau) is big enough',0,4,0); lab(Ls,1,'…and 24 blocks in from where it stops being big',17,2,0); }},
    shell:{name:'Roof and floor', build(g){ this.r = bx(g,0,-2.5,.1,40,5,.1,'#ffd27a',{glow:1,op:.3}); this.f = bx(g,6.5,-21,.1,3,4,.1,'#ff6a6a',{glow:1,op:.35}); this.lim = [bx(g,0,-5.5,.15,44,.12,.1,'#ffd27a',{glow:1}), bx(g,0,-19,.15,30,.12,.1,'#ff6a6a',{glow:1})]; },
      upd(T,Ls){ lab(Ls,0,'Roof: at least 10 solid blocks over a cave; the surface is never holed',0,-1,0); lab(Ls,1,'Floor: only 4, so a few cracks reach the underside',6.5,-24,0); lab(Ls,2,'Caves between Y 6 and Y 50',-16,-12,0); }},
    fissure:{name:'Fissures', build(g){ this.b = [bx(g,4,-11.5,.12,2.4,13,.1,'#7cf0d8',{glow:1,op:.35}), bx(g,-9,-11.5,.12,2.2,11,.1,'#7cf0d8',{glow:1,op:.35})]; },
      upd(T,Ls){ this.b.forEach((m,i) => m.material.opacity = .2 + Math.max(0,Math.sin(T*2 + i*1.5))*.3); lab(Ls,0,'Fissures: about 44 blocks apart, 0.055 of that wide, 3 times taller than long',0,-3,0); lab(Ls,1,'They run in half of a big island',-9,-19,0); }},
    chamber:{name:'Chambers', build(g){ this.c = new TH.Mesh(new TH.SphereGeometry(1,24,16), mk('#c58cff',.3)); this.c.scale.set(6.5,3.4,5); this.c.position.copy(K.ch); g.add(this.c); },
      upd(T,Ls){ const k = 1 + Math.sin(T*1.5)*.06; this.c.scale.set(6.5*k,3.4*k,5*k); lab(Ls,0,'Chambers: rounded, about 22 blocks; a threshold of 0.62 keeps them few',2,-9.5,0); lab(Ls,1,'Wall roughness 0.45; caves pinch shut softly toward their edges',2,-21,0); }},
    decor:{name:'Pools, carvings, sacs', build(g){ this.s = [[7.6,-11,-1.6],[-3,-15.5,-3.4],[-8,-12,-1]].map(([x,y,z]) => sacObj(g,x,y,z)); this.ring = bx(g,0,-17.9,.12,44,.08,.08,'#ffd27a',{glow:1}); },
      upd(T,Ls){ this.s.forEach((q,i) => q.scale.setScalar(1 + Math.sin(T*3+i)*.06)); lab(Ls,0,'Deep: chamber floors at or below Y 26',-14,-17,0); lab(Ls,1,'Floor spots: void-tear pool 25%',2,-16.2,0); lab(Ls,2,'Wall spots: carving 6%, Crawler Sac 8%',7.6,-9.4,0); lab(Ls,3,'24 spots tried per chunk',-8,-10.5,0); }}
  };
  for (const d of Object.values(defs)){ const u = d.upd; d.upd = function(t,T,Ls){ hideAll(Ls); u.call(this,T,Ls); }; d.cam = {t:V3(0,-11,0), d:52, el:.08}; }
  const S = pickScene(s, defs, 'fissure', 4); S.cam = {target:V3(0,-11,0), dist:52, el:.08, az:0, min:15, max:120};
  S.update = function(T){ if (S.key) defs[S.key].upd.call(defs[S.key], 0, T, S.labels); };
  Object.defineProperty(S, 'film', {get:() => null});
  return S;
};


// light and the Seam Crawler: a slider for a torch's light
SC.wastes_light = () => {
  const s = new TH.Scene(); lights(s,.5,.55); s.background = new TH.Color('#0b0716');
  const N = 15, cells = [];
  const vb = new VB(); for (let x=0;x<N;x++) for (let z=-2;z<=2;z++){ vb.add(x,-1,z,C.es); if (Math.abs(z) === 2) for (let y=0;y<=2;y++) vb.add(x,y,z*1.0, hn(x,y,z) > .85 ? 'pinstone' : C.es2); } vb.build(s);
  for (let x=0;x<N;x++){ const m = bx(s,x,-.48,0,.96,.04,2.9,'#ffd27a',{glow:1,op:.5}); cells.push(m); }
  const torch = new TH.Group(); blk(torch,'torch',0,.5,0); const fl = bx(torch,0,.72,0,.12,.12,.12,'#ffd27a',{glow:1}); torch.position.set(1,-.5,0); s.add(torch);
  const pl = new TH.PointLight('#ffd27a', 1, 12, 1.4); pl.position.set(1,1.2,0); s.add(pl);
  const sac = sacObj(s, 13.5, .6, -1.5, 0);
  const cr = [rig('seam-crawler'), rig('seam-crawler')]; cr.forEach(c => s.add(c.g));
  const Ls = L(3); let lvl = 14, cx = [12, 9];
  const lightAt = x => Math.max(0, lvl - Math.abs(x - 1));
  return {scene:s, labels:Ls, cam:{target:V3(7,0,0), dist:20, el:.75, az:.15, min:8, max:50},
    act(a, v){ if (a === 'light') lvl = +v; },
    update(T, dt){
      cells.forEach((m,x) => { const l = lightAt(x); m.material = M(l >= 10 ? '#ffd27a' : l > 0 ? '#5a4a2a' : '#1a1424', {glow:1, op:l >= 10 ? .5 : .35}); });
      fl.scale.setScalar(.3 + lvl/15); pl.intensity = lvl/10; torch.visible = lvl > 0;
      const dark = []; for (let x=0;x<N;x++) if (lightAt(x) < 10) dark.push(x);
      cr.forEach((c,i) => { const lo = dark.length ? dark[0] : N; const tgt = lo + (Math.sin(T*.3 + i*2)*.5 + .5)*(N-1-lo); const step = (T*1.3 + i*.4) % 1.3 < .8; if (step) cx[i] += Math.sign(tgt - cx[i])*Math.min(Math.abs(tgt-cx[i]), dt*2.4); if (lightAt(Math.round(cx[i])) >= 10) cx[i] += dt*6; cx[i] = Math.min(N-1, cx[i]);
        c.g.position.set(cx[i], -.5, i ? .9 : -.9); c.g.rotation.y = tgt > cx[i] ? Math.PI/2 : -Math.PI/2; c.play(step ? 'walk' : 'freeze', T); });
      const sl = lightAt(13.5); sac.userData.e.material = M(sl >= 10 ? '#3a2a5a' : '#6a3fd0', sl >= 10 ? {} : {glow:1});
      lab(Ls,0,`Torch light ${lvl}: it falls by 1 a block`,1,2.4,0); lab(Ls,1, sl >= 10 ? 'Sac lit: it doesn’t hatch' : 'Sac in the dark: it may hatch', 13.5,2.4,-1.5); lab(Ls,2,'Crawlers never step where light is 10 or more',8,3.6,0);
    }};
};
// ---------- bestiary films ----------
SC.wastes_beasts = () => {
  const s = scn({R:24, seed:201, y0:-4});
  const ground = (g, r=9, col=C.es, seed=7) => { const vb = new VB(); island(vb,0,0,0,r,(x,z,n) => n > .92 ? C.es2 : col, seed); vb.build(g); };
  const mob = (g, id, sc=1) => { const R = rig(id); R.g.scale.setScalar(sc); g.add(R.g); return R; };
  const hopY = (t, f=1, h=1) => Math.abs(Math.sin(t*Math.PI*f))*h;
  const defs = {
    tearcube:{name:'Tear Cube', build(g){ ground(g, 9, C.es, 3); tearBox(g,-4,.42,-3,4,.1,3,'#1f7a80');
      this.big = mob(g,'tear-cube',4); this.h = [mob(g,'tear-cube',2), mob(g,'tear-cube',2)]; this.sm = [mob(g,'tear-cube',1.2), mob(g,'tear-cube',1.2)]; this.m2 = mob(g,'tear-cube',2);
      this.pl = person(); g.add(this.pl); this.fr = mob(g,'tear-frog',1.4); this.fl = blk(g,'violet_void_froglight',3,1,-4); this.vt = itemModel('void-tears',.04); g.add(this.vt); this.b = burst(g,'#9b6bff'); this.b2 = burst(g,'#9b6bff');
      this.field = new TH.Mesh(new TH.SphereGeometry(3,16,10), new TH.MeshBasicMaterial({color:'#9fe3ff', transparent:true, opacity:.1, depthWrite:false})); this.field.position.set(-5,2,4); g.add(this.field); this.fc = mob(g,'tear-cube',1.2); },
      film:{dur:30, steps:[[0,'A Tear Cube: a cube of void tears with a turning black core, pulled up out of a pool. A slime in body.'],[3,'Its bite can shove you 2 to 4 blocks sideways through open air, never through a wall or off an edge.'],[7,'Killed, it always splits in two: sizes go 4, 2, 1.'],[11.5,'Two cubes of one size that touch merge into the next size up. Split pieces wait 600 ticks first, or they would fold straight back.'],[16.5,'Small ones are Tear Frog food. A frog that eats one leaves a Void Froglight in its own colour.'],[21,'Killed any other way, a small cube now and then (1 in 10) drops a Bottle of Void Tears.'],[25,'In a Drift field it bounces 1.3 times higher.']],
        cam:t => ({p:kf([[0,6,6,12],[7,4,6,11],[11.5,0,6,10],[16.5,6,4,4],[21,-1,4,8],[25,-8,5,12],[30,-6,6,13]],t), t:kf([[0,0,1,0],[11.5,0,1,0],[16.5,3,1,-3],[21,0,1,1],[25,-5,1.5,4],[30,-5,1.5,4]],t)})},
      upd(t,T,Ls){ hideAll(Ls); const B = this.big, dead = t > 7;
        B.g.visible = !dead; B.g.position.copy(kf([[0,-3,.5,-2],[2.6,0,.5,1],[7,0,.5,1]],t)); B.g.position.y += hopY(t,.8,1.2); B.play(t > 3 && t < 3.6 ? 'hurt' : 'idle', T);
        this.pl.position.copy(kf([[0,2.6,.5,3],[3.2,2.6,.5,3],[3.8,5.6,.5,3.6],[7,5.6,.5,3.6],[30,5.6,.5,3.6]],t)); turnTo(this.pl, V3(0,0,1)); this.pl.userData.walk(T,false);
        pop(this.b, V3(0,1,1), (t-7)/.8, 1);
        const mg = t > 14.2; this.h.forEach((R,i) => { R.g.visible = dead && !mg; R.g.position.copy(kf([[7,0,.5,1],[8,i ? 1.8 : -1.8,.5,1],[12,i ? 1.8 : -1.8,.5,1],[14.2,i ? .5 : -.5,.5,1]],t)); R.g.position.y += hopY(t,1.2,.6); R.play('idle', T); });
        this.m2.g.visible = false;
        const bb = mob; this.big.g.visible = this.big.g.visible || (mg && t < 16.5); if (mg && t < 16.5){ B.g.position.set(0,.5 + hopY(t,1,.4),1); }
        pop(this.b2, V3(0,1,1), (t-14.2)/.7, .8);
        this.fr.g.position.set(3,.5,-2.4); this.fr.g.rotation.y = Math.PI; const k = t-17.5; this.fr.play(k > 0 && k < .6 ? 'tongue' : 'idle', k > 0 ? k : T);
        this.sm[0].g.visible = t > 16.5 && t < 18; this.sm[0].g.position.set(3,.5 + hopY(t,1.5,.3),-3.6);
        this.fl.visible = t > 18;
        this.sm[1].g.visible = t > 20.5 && t < 22.2; this.sm[1].g.position.set(0,.5,2); this.sm[1].play(t > 21.6 ? 'death' : 'idle', t-21.6);
        this.vt.visible = t > 22.2 && t < 26; this.vt.position.set(0,.9 + Math.sin(T*2)*.1,2); this.vt.rotation.y = T;
        this.field.visible = t > 24; this.fc.g.visible = t > 24; this.fc.g.position.set(-5,.5 + hopY(t,.7,2.6),4);
        if (t < 7) lab(Ls,0, t > 3 ? 'Shoved sideways' : 'Tear Cube, size 4', t > 3 ? this.pl.position.clone().add(V3(0,2.6,0)) : B.g.position.clone().add(V3(0,2.8,0)));
        if (t > 7.5 && t < 14) lab(Ls,1,'Two of size 2', 0,2.6,1);
        if (t > 14.2 && t < 16.5) lab(Ls,1,'Merged: size 4 again', 0,3.4,1);
        if (t > 18) lab(Ls,2,'Void Froglight', 3,2.2,-4); Ls[2].hide = t < 18 || t > 24;
        if (t > 22.2 && t < 26) lab(Ls,3,'Bottle of Void Tears', 0,2,2);
        if (t > 24.5) lab(Ls,0,'Drift field: bounces 1.3× higher', -5,5.4,4);
      }},
    seam:{name:'Seam Crawler', build(g){ const vb = new VB(); for (let x=-7;x<=7;x++) for (let z=-4;z<=3;z++){ vb.add(x,0,z,C.es); if (z === -4) for (let y=1;y<=9;y++) vb.add(x,y,z, hn(x,y,4) > .88 ? 'pinstone' : y > 7 ? C.es2 : C.es); } vb.build(g);
        this.c = mob(g,'seam-crawler'); this.c2 = mob(g,'seam-crawler'); this.pl = person(); g.add(this.pl); this.st = [itemModel('string',.04), itemModel('string',.04)]; this.st.forEach(q => g.add(q)); this.tr = new TH.Group(); blk(this.tr,'torch',0,.5,0); bx(this.tr,0,.72,0,.12,.12,.12,'#ffd27a',{glow:1}); g.add(this.tr); this.lt = new TH.PointLight('#ffd27a',0,10,1.5); g.add(this.lt); },
      film:{dur:26, steps:[[0,'A Seam Crawler is a spider underneath: it climbs walls and leaps. It lives only in the End caves.'],[2.5,'It moves in short jerky bursts, 16 ticks, then freezes dead still for 10.'],[7,'It waits on a wall above. When you pass within 3 blocks to the side and at least 2 below, it lets go and drops on you.'],[11.5,'It bites for 3 and has 16 health. It falls 8 blocks before a fall hurts it.'],[15,'Set a torch by it: caught in light of 10 or more, it runs for the dark, up to 8 blocks away.'],[20.5,'It drops 0 to 2 String: the End’s own string.']],
        cam:t => ({p:kf([[0,0,5,12],[7,2,5,11],[11.5,3,3,8],[15,-2,4,10],[20.5,3,3,7],[26,0,5,12]],t), t:kf([[0,0,3,-3],[7,1,3,-3],[11.5,2,1,0],[15,0,1.5,-1],[20.5,2,.8,0],[26,0,2,-2]],t)})},
      upd(t,T,Ls){ hideAll(Ls); const c = this.c;
        if (t < 8){ const st = Math.floor(t/1.3), f = (t/1.3)%1, mv = f < .62; const y = 3 + Math.min(st*.8 + (mv ? f/.62*.8 : .8), 4.5); c.g.position.set(-1 + Math.sin(st)*.6, y, -3.3); c.g.rotation.set(Math.PI/2,0,0); c.play(mv ? 'walk' : 'freeze', T); }
        else if (t < 9) { const u = seg(t,8,9); c.g.position.copy(V3(-.6,7.5,-3.4).lerp(V3(1.8,.5,0), u)); c.g.position.y += Math.sin(u*Math.PI)*.6; c.g.rotation.set(Math.PI/2*(1-u),.8,0); c.play('leap', t-8); }
        else if (t < 15.4) { c.g.position.set(1.8,.5,0); c.g.rotation.set(0,1.2,0); c.play('attack', (t-9)%.9); }
        else if (t < 20.5) { c.g.position.copy(V3(1.8,.5,0).lerp(V3(6.4,.5,-1.6), seg(t,15.4,17))); c.g.rotation.set(0,Math.PI/2,0); c.play(t < 17 ? 'walk' : 'freeze', T*2); }
        else { c.g.position.set(6.4,.5,-1.6); c.play('death', t-20.5); }
        this.pl.position.copy(kf([[0,-6,.5,0],[6,-1,.5,0],[8.5,2.8,.5,.4],[26,2.8,.5,.4]],t)); this.pl.rotation.y = t < 8.5 ? Math.PI/2 : -1.8; this.pl.userData.walk(T, t < 8.5);
        this.c2.g.position.set(-4.5, 4.5 + Math.sin(Math.floor(T*1.5))*1.2, -3.4); this.c2.g.rotation.set(Math.PI/2,0,0); this.c2.g.position.z = -3.3; this.c2.play((T*1.3 % 1.3) < .8 ? 'walk' : 'freeze', T);
        this.tr.visible = t > 15; this.tr.position.set(2.2,.5,1.2); this.lt.position.set(2.2,1.4,1.2); this.lt.intensity = t > 15 ? 1.4 : 0;
        this.st.forEach((q,i) => { q.visible = t > 21.4; q.position.set(6.2 + i*.5, .9 + Math.sin(T*2+i)*.1, -1.4); q.rotation.y = T; });
        lab(Ls,0, t < 8 ? ((t/1.3)%1 < .62 ? 'Burst' : 'Freeze') : t < 15.4 ? 'Drop and bite' : t < 20.5 ? 'Runs from light' : 'String', c.g.position.clone().add(V3(0,1.4,.6)));
      }},
    chorus:{name:'Chorus Crawler', build(g){ ground(g, 9, C.es, 21); W.chorusPlant(g,-4,.5,-1,1.1); W.chorusPlant(g,3,.5,-3,1); W.chorusPlant(g,5,.5,2,.9);
        const st = bx(g,-4,3.4,-1,.5,1.6,.5,'chorus_plant'); this.nest = new TH.Group(); blk(this.nest,'chorus_nest',0,0,0,{s:1.5}); this.eyes = [0,1,2].map(i => bx(this.nest,-.4+i*.4,.1,.81,.14,.1,.02,'#e8d8ff',{glow:1})); this.nest.position.set(-3,3.6,-.2); g.add(this.nest);
        this.c = [mob(g,'chorus-crawler',1.6), mob(g,'chorus-crawler',1.6)]; this.lit = [0,1].map(i => blk(g,'chorus_litter',3.6 + i*2.6,1,-1.8 + i*4.6)); this.stab = bx(g,3,1.5,-3,1.06,1.06,1.061,'stabilised_chorus_plant'); this.pl = person(); g.add(this.pl); this.fr = [0,1,2].map(() => itemModel('chorus',.035)); this.fr.forEach(q => g.add(q)); },
      film:{dur:28, steps:[[0,'A Chorus Nest hangs off a chorus stem. Eyes show in its holes, one pair for each Crawler at home.'],[3,'They come out only while someone is within 32 blocks, and phase from stalk to stalk, up to 8 blocks a hop.'],[7.5,'Each feed is 60 ticks clinging to a plant. Now and then (15%) a Chorus Litter drops beneath it.'],[12,'Four feeds on one plant turn its lowest block into tended Stabilised Chorus, without any dragon.'],[16.5,'Full after 4 feeds, a Crawler goes home to deposit. A nest or hive fills over 5 deposits.'],[21,'Shear a full hive for 2 to 4 fruit. With no lit campfire beneath, they scatter for a day. They also leave when one of the First comes within 8 blocks.']],
        cam:t => ({p:kf([[0,-1,5,9],[3,-1,5,9],[3.5,4,6,12],[11.5,4,6,12],[12,5,4,6],[16,5,4,6],[16.5,-1,6,9],[20.5,-1,6,9],[21,-1,5,9],[28,-1,5,9]],t), t:kf([[0,-3,3,-0.5],[3,-3,3,-0.5],[3.5,2,3,0],[11.5,2,3,0],[12,3,2,-3],[16,3,2,-3],[16.5,-3,3,0],[20.5,-3,3,0],[21,-3,2.5,0.5],[28,-3,2.5,0.5]],t)})},
      upd(t,T,Ls){ hideAll(Ls);
        const home = V3(-3,2.6,.8), p1 = V3(4,5.6,-3), p2 = V3(5.9,5.1,2);
        this.c.forEach((R,i) => { const tgt = i ? p2 : p1; let pos, an = 'idle', ta = T;
          if (t < 3.5 + i*.6) { pos = home.clone(); R.g.visible = false; }
          else if (t < 4.6 + i*.6) { const u = seg(t,3.5+i*.6,4.6+i*.6); pos = home.clone().lerp(tgt,u); pos.y += Math.sin(u*Math.PI)*2; an = 'hop'; ta = (t-3.5-i*.6)*.4; R.g.visible = true; }
          else if (t < 16.5) { pos = tgt.clone(); an = 'tend'; R.g.visible = true; }
          else if (t < 17.6) { const u = seg(t,16.5,17.6); pos = tgt.clone().lerp(home,u); pos.y += Math.sin(u*Math.PI)*2; an = 'hop'; ta = (t-16.5)*.4; R.g.visible = true; }
          else { pos = home; an = 'enter_hive'; ta = t-17.6; R.g.visible = t < 18.4; }
          R.g.position.copy(pos); R.g.rotation.y = i ? -1 : 1; R.play(an, ta); });
        const home2 = t < 3.5 ? 3 : t < 4.1 ? 2 : t < 18.4 ? 1 : 3; this.eyes.forEach((e,i) => e.visible = i < home2);
        this.lit[0].visible = t > 9; this.lit[1].visible = t > 13; this.stab.visible = t > 12.6; this.stab.scale.setScalar(Math.max(.01, seg(t,12.6,13.4)));
        this.nest.scale.setScalar(1 + (t > 18 ? .15 : 0));
        this.pl.position.copy(kf([[0,6,.5,7],[21,6,.5,7],[23,-2,.5,1.8],[28,-2,.5,1.8]],t)); turnTo(this.pl, V3(-3,0,-.2)); this.pl.userData.walk(T, t > 21 && t < 23);
        this.fr.forEach((q,i) => { q.visible = t > 24; const u = seg(t,24,25); q.position.set(-3 + Math.cos(i*2)*u*1.4, 3 - u*2.2 + Math.sin(u*Math.PI), -.2 + 1 + Math.sin(i*2)*u*1.2); q.rotation.y = T; });
        lab(Ls,0, `Chorus Nest · ${home2} home`, -3,5.2,-.2);
        if (t > 12.6 && t < 21) lab(Ls,1,'Tended Stabilised Chorus', 3,2.6,-3);
        if (t > 9 && t < 12.5) lab(Ls,2,'Chorus Litter', 3.6,1.2,-1.8);
        if (t > 23.6) lab(Ls,3,'Sheared: 2 to 4 fruit', -2,3.6,1.8);
      }},
    shellless:{name:'Shellless Shulker', build(g){ ground(g, 9, C.es, 33);
        this.sh = W.shulkerModel({cracked:true, col:'#8a6e8a', col2:'#6a556a'}); this.sh.scale.setScalar(1.6); g.add(this.sh); this.lid = this.sh.userData.lid;
        this.shell = [itemModel('dragon-scale',.04)]; this.cs = new TH.Group(); bx(this.cs,0,.2,0,1.2,.4,1.2,'#8a6e8a'); bx(this.cs,.2,.45,.2,.5,.04,.04,'#2a1634'); g.add(this.cs);
        this.sl = mob(g,'shellless-shulker',2.4); this.pl = person(); g.add(this.pl); this.bul = bx(g,0,0,0,.3,.3,.3,'#f0f0ff',{glow:1}); this.b = burst(g,'#d9a9c2'); },
      film:{dur:24, steps:[[0,'Out in the Wastes, outside every domain and every Heart’s zone, a shulker’s shell stops making sense.'],[3,'Now and then it sheds. The cracked shell drops where it sat…'],[6,'…and the soft body comes out: a Shellless Shulker. Faster, and with no levitation bullet.'],[10.5,'It walks, leaps and bites. A shulker’s bullet out here may lose its lock and fall away.'],[15.5,'The cracked shell is a Cracked Shulker Shell. Two of them make one whole shell.'],[19.5,'Within 16 blocks of a Lith with a free pit, a Shellless makes for it and lodges there as a shell.']],
        cam:t => ({p:kf([[0,5,4,8],[6,3,3,6],[10.5,4,4,8],[15.5,2,3,5],[24,4,4,8]],t), t:kf([[0,0,1,0],[10.5,1,1,1],[15.5,0,.6,0],[24,1,1,1]],t)})},
      upd(t,T,Ls){ hideAll(Ls); const shed = t > 5.2;
        this.sh.visible = !shed; this.sh.position.set(0,.5,0); this.lid.position.y = .7 + (t > 3 && t < 5.2 ? Math.sin(T*25)*.05 + seg(t,4,5.2)*.3 : Math.max(0,Math.sin(T*.9))*.35);
        this.cs.visible = shed && t < 15.6; this.cs.position.set(0,.5,0);
        pop(this.b, V3(0,1,0), (t-5)/.8, .8);
        const sp = kf([[5.2,0,.5,0],[6.8,0,.5,.8],[10.5,0,.5,.8],[12.5,2.6,.5,2.2],[24,2.6,.5,2.2]],t);
        this.sl.g.visible = shed; this.sl.g.position.copy(sp); this.sl.g.rotation.y = .9; this.sl.play(t < 6.8 ? 'emerge' : t < 10.5 ? 'idle' : t < 12.5 ? 'walk' : t < 13.5 ? 'leap' : 'bite', t < 6.8 ? t-5.2 : t > 12.5 && t < 13.5 ? t-12.5 : (t*1.5)%.9);
        this.pl.position.set(4,.5,3.6); turnTo(this.pl, sp); this.pl.userData.walk(T,false);
        this.bul.visible = t > 10.5 && t < 13; const u = seg(t,10.5,12.2); this.bul.position.set(-3 + u*3, 2.5 - (t > 11.4 ? (t-11.4)*2.6 : 0), -2 + u*2);
        lab(Ls,0, shed ? 'Shellless Shulker' : 'A shulker in the Wastes', shed ? sp.clone().add(V3(0,2,0)) : V3(0,2.6,0));
        if (shed && t < 15.6) lab(Ls,1,'Cracked Shulker Shell', 0,1.4,-.4);
        if (t > 11 && t < 13.4) lab(Ls,2,'A bullet loses its lock', this.bul.position.clone().add(V3(0,.6,0)));
      }},
    aberrant:{name:'Aberrant hunt', build(g){ this.P = village(g, {seed:41, r:11, build:false}); this.ab = W.endermanModel('#120e18','#c58cff',{stripe:'#2fa38f'}); this.ab.scale.setScalar(1.05); g.add(this.ab);
        this.f = [first('mourner'), first('gatherer'), first('mender')]; this.f.forEach(r => g.add(r.g)); this.pl = person(); g.add(this.pl);
        this.pe = itemModel('pearl',.04); this.es = itemModel('echo-shard',.04); this.es2 = itemModel('echo-shard',.04); g.add(this.pe, this.es, this.es2);
        this.b1 = burst(g,'#c58cff'); this.b2 = burst(g,'#c58cff');
        this.mark = new TH.Mesh(new TH.RingGeometry(.5,.9,32), new TH.MeshBasicMaterial({color:'#c58cff', transparent:true, opacity:.8, side:TH.DoubleSide})); this.mark.rotation.x = -Math.PI/2; g.add(this.mark);
        this.reach = new TH.Mesh(new TH.RingGeometry(2.7,2.8,48), new TH.MeshBasicMaterial({color:'#c58cff', transparent:true, opacity:.35, side:TH.DoubleSide})); this.reach.rotation.x = -Math.PI/2; g.add(this.reach);
        this.shriek = new TH.Mesh(new TH.RingGeometry(.9,1,64), new TH.MeshBasicMaterial({color:'#1a1024', transparent:true, opacity:.6, side:TH.DoubleSide})); this.shriek.rotation.x = -Math.PI/2; g.add(this.shriek);
        this.motes = pour(g, 8, '#c58cff'); },
      film:{dur:30, steps:[[0,'An Aberrant Enderman is one of the First a domain closed over: an Enderman’s body in a First’s skin.'],[3,'It needs no stare. Any player it sees within 16 blocks, it hunts.'],[6,'A blink-strike: it marks a spot just behind you with motes and a scream, and crouches for 14 ticks…'],[8.6,'…step more than 2.8 blocks from the mark and it lands on nothing, dazed for 30 ticks and taking half as much damage again.'],[12.5,'Its wail rises for 30 ticks, then the shriek: Darkness for anyone within 8 blocks. Hold an Echo Shard, the First’s mourning token, and it passes you by.'],[18,'The First see it and stand 100 ticks in silence.'],[23,'Then they hunt it, the Mourner leading and the rest following.'],[26.5,'Laid to rest near them it leaves an Ender Pearl at most, half the time an Echo Shard too, and their well is kinder for a day.']],
        cam:t => ({p:kf([[0,8,6,12],[5.5,12,6,10],[12.5,14,5,15],[17,14,5,15],[18.5,-3,16,20],[23,-2,15,19],[26.5,9,5,12],[30,8,6,13]],t), t:kf([[0,3,2.5,2],[5.5,6,1.5,6],[12.5,7.6,1.8,8.4],[17,7.6,1.8,8.4],[18.5,3,1,3],[23,3.5,1,3.5],[26.5,6,1,7.4],[30,6,1,7.4]],t)})},
      upd(t,T,Ls){ hideAll(Ls); this.P.pulse(T);
        const pp = kf([[0,7,.5,7.4],[8.2,7,.5,7.4],[8.6,9.6,.5,5.4],[30,9.6,.5,5.4]],t); this.pl.position.copy(pp);
        const mk = V3(7.6,.56,8.8), blinkIn = t > 8.7, dazed = t > 8.8 && t < 11.5, wail = t > 12.5 && t < 14.5, fall = t > 26;
        const ap = t < 3 ? V3(-3,.5,4) : !blinkIn ? kf([[3,-3,.5,4],[5.5,1.5,.5,5]],t) : kf([[8.7,mk.x,.5,mk.z],[23,mk.x,.5,mk.z],[26,6.4,.5,7.6]],t);
        this.ab.position.copy(ap); this.ab.visible = t < 27.6; this.ab.userData.anim(T); this.ab.rotation.y = ang(pp.x - ap.x, pp.z - ap.z);
        this.ab.scale.set(1.05, t > 6 && t < 8.7 ? .85 : 1.05, 1.05); this.ab.rotation.z = dazed ? Math.sin(T*9)*.12 : fall ? seg(t,26,27.6)*1.4 : 0;
        pop(this.b1, V3(1.5,2,5), (t-8.6)/.5); pop(this.b2, mk.clone().add(V3(0,1.5,0)), (t-8.7)/.6);
        this.mark.visible = t > 6 && t < 8.8; this.mark.position.copy(mk); this.mark.scale.setScalar(1 + Math.sin(T*8)*.08);
        this.reach.visible = t > 6.6 && t < 8.8; this.reach.position.copy(mk);
        if (wail) streamAt(this.motes, ap.clone().add(V3(0,2.6,0)), ap.clone().add(V3(0,5.5,0)), t, T, true, .5); else streamAt(this.motes, V3(1.5,2,5), mk.clone().add(V3(0,.4,0)), t, T, t > 6 && t < 8.6, .2);
        turnTo(this.pl, ap); this.pl.userData.walk(T, t > 8.2 && t < 8.6);
        const sk = seg(t,14.5,15.6); this.shriek.visible = t > 14.5 && t < 16.2; this.shriek.position.copy(ap).setY(.6); this.shriek.scale.setScalar(.5 + sk*7.5); this.shriek.material.opacity = .6*(1 - seg(t,15.6,16.2));
        this.es.visible = t > 11.5 && t < 18; this.es.position.copy(pp).add(V3(.45,1.2,.25)); this.es.rotation.y = T;
        const keys = [[[0,-6,.5,-3],[23,-6,.5,-3],[25,5.8,.5,7.4],[30,5.8,.5,7.4]],[[0,-3,.5,-6],[23.4,-3,.5,-6],[25.4,7,.5,7],[30,7,.5,7]],[[0,1,.5,-6],[23.8,1,.5,-6],[25.8,7.2,.5,9.4],[30,7.2,.5,9.4]]];
        this.f.forEach((R,i) => { const mv = go(R, keys[i], t, {step:true, face:ap}); R.play(t > 18 && t < 23 ? 'mourn' : mv ? 'stretch_walk' : t > 25 && t < 27.6 ? 'attack' : 'idle', t > 18 && t < 23 ? t-18 : t > 25 ? (t*1.3)%1.3 : T); });
        this.pe.visible = t > 27.6; this.pe.position.set(6.4,.9 + Math.sin(T*2)*.1,7.6); this.pe.rotation.y = T;
        this.es2.visible = t > 27.6; this.es2.position.set(5.6,.9 + Math.cos(T*2)*.1,7.2); this.es2.rotation.y = -T;
        if (t < 26) lab(Ls,0, dazed ? 'Dazed: 30 ticks, ×1.5 damage' : wail ? 'The wail: 30 ticks' : t > 6 && t < 8.7 ? 'Marking: 14 ticks' : 'Aberrant Enderman', ap.clone().add(V3(0,3.6,0)));
        if (t > 3 && t < 6) lab(Ls,1,'Seen within 16 blocks: hunted', pp.clone().add(V3(0,2.4,0)));
        if (t > 6 && t < 8.8) lab(Ls,1,'The mark, behind you', mk.clone().add(V3(0,1.2,0)));
        if (t > 14.5 && t < 18) lab(Ls,1,'Darkness within 8 blocks; the Echo Shard spares you', pp.clone().add(V3(0,2.6,0)));
        lab(Ls,2, t < 23 ? 'Silence: 100 ticks' : 'Mourner leads', this.f[0].g.position.clone().add(V3(0,4.8,0))); Ls[2].hide = t < 18 || t > 26;
        if (t > 27.6) { lab(Ls,2,'Ender Pearl (0 to 1)', 6.4,2,7.6); lab(Ls,3,'Echo Shard (half the time)', 5.6,2.8,7.2); }
      }},
    hollow:{name:'Hollow fading', build(g){ ground(g, 11, C.es, 45); this.h = mob(g,'hollow'); this.h2 = mob(g,'hollow'); this.pl = person(); g.add(this.pl); this.flk = Array.from({length:18}, () => bx(g,0,0,0,.18,.18,.04,'#a8a0d0',{op:.6})); this.es = itemModel('echo-shard',.04); g.add(this.es);
        const vb = new VB(); wellAt(vb,7,0,-6); vb.build(g); this.mt = mob(g,'void-mote',3); this.f = first(''); g.add(this.f.g); this.b = burst(g,'#5ff2d6'); },
      film:{dur:30, steps:[[0,'A Hollow is a First that lost its well. It drifts one way through the Wastes, 0.04 blocks a tick, and notices nothing.'],[4,'It fades over 12,000 ticks. Past halfway it comes loose: flakes drift off it, more the further gone it is.'],[9.5,'Fully faded, it is gone. Whoever saw it go, within 32 blocks, is left an Echo Shard. Killing one gives nothing.'],[14,'Another, found in time. Free a Bottled Void Mote within 16 blocks and it steadies for 1,200 ticks…'],[18.5,'…tightens, and follows whoever freed the mote, at 0.12 blocks a tick.'],[23,'Within 4 blocks of a Void Well, inside that window, it is a First again, and keeps to that well.']],
        cam:t => ({p:kf([[0,-2,6,13],[9.5,-2,6,13],[10,4,5,11],[13,4,5,11],[14,-9,6,13],[18,-9,6,13],[19,-2,6,12],[22,-2,6,12],[23,9,6,4],[30,9,6,4]],t), t:kf([[0,-2,2,0],[9.5,-2,2,0],[10,2,1,0],[13,2,1,0],[14,-7,2,3],[18,-7,2,3],[19,0,2,0],[22,0,2,0],[23,6,2,-4],[30,6,2,-4]],t)})},
      upd(t,T,Ls){ hideAll(Ls);
        const H = this.h, fade = seg(t,0,11), hp = V3(-6 + t*.7, .5, 0); H.g.visible = t < 11; H.g.position.copy(hp); H.g.rotation.y = Math.PI/2; H.play(t < 4 ? 'drift' : t < 9.5 ? 'drift_loose' : 'fade_away', t < 9.5 ? T : t-9.5);
        this.flk.forEach((f,i) => { const u = ((T*.4 + i/18) % 1); f.visible = t > 4 && t < 11 && i < (t-4)*3; f.position.copy(hp).add(V3(-u*2.5 + Math.sin(i)*.4, 1.5 + (i%5)*.5 + u*1.2, Math.cos(i*1.7)*.5)); f.rotation.set(T+i, T*.7, 0); });
        this.es.visible = t > 11 && t < 14; this.es.position.set(hp.x,.9 + Math.sin(T*2)*.1,0); this.es.rotation.y = T;
        const p2 = kf([[13.5,-8,.5,4],[16,-7,.5,3.4],[18.5,-6,.5,3],[23,6.2,.5,-3.4],[30,6.2,.5,-3.4]],t); const H2 = this.h2; H2.g.visible = t > 13.5 && t < 25; H2.g.position.copy(p2); H2.g.rotation.y = 2; H2.play(t < 16 ? 'drift_loose' : t < 23.6 ? 'steady' : 'restore', t < 23.6 ? T : t-23.6);
        this.pl.position.copy(kf([[0,2,.5,4],[14,-3,.5,4.6],[18.5,-3,.5,4.6],[22.5,8,.5,-2],[30,8,.5,-2]],t)); turnTo(this.pl, t < 18.5 ? p2 : V3(7,0,-6)); this.pl.userData.walk(T, (t > 9.5 && t < 14) || (t > 18.5 && t < 22.5));
        this.mt.g.visible = t > 15.6 && t < 24; this.mt.g.position.copy(p2).add(V3(0,4.6,0)); this.mt.play('drift', T);
        pop(this.b, V3(6.2,2,-3.4), (t-24.6)/.8, .8);
        this.f.g.visible = t > 25; this.f.g.position.set(6.2,.5,-3.4); turnTo(this.f, V3(7,0,-6)); this.f.play('idle', T);
        if (t < 11) lab(Ls,0, `The Hollow · ${Math.round(fade*100)}% faded`, hp.clone().add(V3(0,4.8,0)));
        if (t > 11 && t < 14) lab(Ls,1,'Echo Shard, for a witness', hp.x,1.8,0);
        if (t > 15.6 && t < 25) lab(Ls,2, t < 18.5 ? 'Steadied by a mote' : 'Following you to the well', p2.clone().add(V3(0,4.8,0)));
        if (t > 25) lab(Ls,3,'A First again', 6.2,4.8,-3.4);
      }}
  };
  for (const d of Object.values(defs)){ const c = d.film.cam; d.film.cam = t => { const r = c(t); r.p = r.t.clone().add(r.p.clone().sub(r.t).multiplyScalar(1.4)); return r; }; }
  return pickScene(s, defs, 'tearcube', 4);
};

}
