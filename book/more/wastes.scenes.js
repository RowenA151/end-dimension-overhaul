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







// ---------- Brewers and the Ingestor ----------


// ---------- the Lith ----------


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
// ---------- baby mobs ----------


// ---------- End caves ----------


// ---------- bestiary films ----------

}
