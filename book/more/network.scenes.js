// Scenes for the network area (Rift Gates and the sky, the First and the Lattice, the void, potions):
// WK.SC.network_* = () => ({scene, labels, cam, update, film, picks, ...}) using the kit in window.WK.
{
const W = window.WK;
const {TH, C, rng, hn, M, bx, VB, island, lights, V3, SC, blk, tiledBox, isBlk, btex, ss, kf, person, burst, showBurst, clock, skyBg, atmos, beamBetween, beamMesh, itemModel, pickScene, lab, firstModel, moteModel, wellHeartModel, tearModel, drifterModel, mitesModel, endermanModel, cloudBoxes, chorusPlant} = W;
const PI = Math.PI;
const cl = (x, a=0, b=1) => Math.max(a, Math.min(b, x));
const lerp = (a, b, u) => a + (b - a)*u;
const fmt = n => Math.round(n).toLocaleString('en-GB');

// ---------- shared pieces ----------
// A Rift Gate block: the mod's own block (drawn 1.6 blocks big so it reads; its base rests on the ground under the
// group's origin), the lit core glowing in its window, crack marks, chains. set({lit, stage 0-4, chained, col}).
function nwGate(o={}){
  const g = new TH.Group(), r = rng(o.seed || 7), q = new TH.Group(); q.position.y = -.5; g.add(q);
  const frame = blk(q,'rift_gate',0,0,0,{s:1.6}); frame.material = frame.material.clone();
  const pane = bx(q,0,0,0,.82,.82,1.64,'#b77dff',{glow:1});
  const cracks = [];
  for (let i=0;i<20;i++){ const side = i%2 ? -1 : 1; const c = bx(q,(r()-.5)*1.45,(r()>.5?1:-1)*(.6+r()*.15)*(r()>.5?1:.2),side*.815,.1+r()*.3,.05,.02,'#140d1c'); c.rotation.z = r()*PI; c.visible = false; cracks.push(c); }
  for (let i=0;i<10;i++){ const c = cracks[i]; c.position.set((r()>.5?1:-1)*(.62+r()*.1),(r()-.5)*1.4,c.position.z); }
  const chains = [0,1].map(i => { const c = blk(q,'chain',0,0,.86); c.scale.set(1.6,1.8,1.6); c.rotation.z = i ? PI/4 : -PI/4; return c; });
  const motes = Array.from({length:6}, () => bx(q,0,0,.9,.08,.08,.08,'#e8dcff',{glow:1}));
  const st = {lit:true, stage:0, chained:false, col:o.col || C.pur, paneCol:'#b77dff'};
  g.userData.st = st;
  g.userData.set = (p) => {
    Object.assign(st, p);
    const broken = st.stage >= 4;
    frame.material.color.set(broken ? '#6e6a70' : isBlk(st.col) ? '#ffffff' : new TH.Color(st.col).lerp(new TH.Color('#ffffff'), .3));
    pane.visible = !broken && st.lit && !st.chained; if (pane.visible) pane.material = M(st.paneCol,{glow:1});
    const n = [0,6,12,20,20][Math.min(4, st.stage)]; cracks.forEach((c,i) => c.visible = i < n);
    chains.forEach(c => c.visible = !!st.chained);
    g.rotation.z = broken ? .05 : 0;
  };
  g.userData.tick = T => motes.forEach((m,i) => { const on = st.lit && !st.chained && st.stage < 4; m.visible = on; if (on){ const a = T*1.3 + i*1.05; m.position.set(Math.cos(a)*.4, Math.sin(a*1.3)*.4, .9 + Math.sin(a*2)*.05); } });
  g.userData.set({});
  return g;
}
// A First well: the mod's 3×3 Void Well in a polished void slate rim, flush with the ground (top y .5 at the
// default y), with the Well Heart floating in it. The island under it must leave its 5×5 top open (see vTop).
function nwWell(g, x=0, y=.6, z=0){
  const w = new TH.Group(), vb = new VB(); w.position.set(x, y - .6, z); g.add(w);
  for (let i=-2;i<=2;i++) for (let k=-2;k<=2;k++) vb.add(i,0,k, Math.max(Math.abs(i),Math.abs(k)) === 2 ? 'polished_void_slate' : 'void_well');
  vb.build(w); const h = blk(w,'well_heart',0,.35,0,{s:.55});
  w.userData.anim = t => { const q = .9 + Math.sin(t*2)*.12; h.scale.setScalar(.55*q); h.rotation.y = t*.5; };
  return w;
}
// A First well's ground round its well: open where the well goes, a polished void slate apron, sculk in patches.
const vTop = (d, n, k=.88) => d < 2.9 ? null : d < 3.7 && n > .3 ? 'polished_void_slate' : n > k ? C.sculk : C.es;
// One real particle sprite of a vanilla or mod particle (its own material, so its opacity and colour can change).
function spr(g, kind, size=.3, col='#ffffff', o={}){
  const ks = window.BLK.particles[kind] || window.BLK.particles.portal, k = ks[(o.f || 0) % ks.length];
  const m = new TH.Sprite(new TH.SpriteMaterial({map:btex(k), color:col, transparent:true, opacity:o.op ?? 1, depthWrite:false, blending:o.add ? TH.AdditiveBlending : TH.NormalBlending}));
  m.scale.setScalar(size); g.add(m); return m;
}
// A real block that can be swapped for another in place (sculk burnt to deepslate): m.userData.alt is the other.
function swapBlk(g, a, b, x, y, z, s){ const m = blk(g, a, x, y, z, s ? {s} : {}), m2 = blk(g, b, x, y, z, s ? {s} : {}); m2.visible = false; m.userData.alt = m2; return m; }
// Where a person's right hand is, in world space.
function hand(p, dx=.45, dy=1.25, dz=.35){ p.updateMatrixWorld(); return p.localToWorld(V3(dx,dy,dz)); }
// Faces object o toward (x, z).
const face = (o, x, z) => { o.rotation.y = Math.atan2(x - o.position.x, z - o.position.z); };
// A blocky farm animal (cow-ish or sheep-ish).
function nwAnimal(col='#f0ece4', head='#d9d2c6'){
  const g = new TH.Group(), legs = [];
  bx(g,0,1,0,.8,.7,1.3,col); bx(g,0,1.25,.8,.5,.5,.5,head); bx(g,0,1.2,1.06,.3,.2,.04,'#3a2a2a');
  for (const [x,z] of [[-.25,-.45],[.25,-.45],[-.25,.45],[.25,.45]]) legs.push(bx(g,x,.33,z,.2,.66,.2,'#5a4a40'));
  g.userData.walk = (t,on) => legs.forEach((l,i) => l.rotation.x = on ? Math.sin(t*8 + (i%2)*PI + (i>1?PI:0))*.5 : 0);
  return g;
}
// A lead from a to b, as a sagging line.
function nwLead(g){ const L = new TH.Line(new TH.BufferGeometry().setFromPoints(new Array(9).fill(0).map(() => V3())), new TH.LineBasicMaterial({color:'#9a6a3a'})); L.frustumCulled = false; g.add(L);
  L.userData.set = (a,b) => { const p = L.geometry.attributes.position.array; for (let i=0;i<9;i++){ const u = i/8; p[i*3] = lerp(a.x,b.x,u); p[i*3+1] = lerp(a.y,b.y,u) - Math.sin(u*PI)*.5; p[i*3+2] = lerp(a.z,b.z,u); } L.geometry.attributes.position.needsUpdate = true; };
  return L; }
// An expanding ring (a chime, a pulse).
function nwRing(g, col, r=1, w=.06){ const m = new TH.Mesh(new TH.TorusGeometry(r, w, 6, 48), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:0, blending:TH.AdditiveBlending, depthWrite:false})); g.add(m); m.visible = false; return m; }
const showRing = (m, p, k, R=4) => { m.visible = k > 0 && k < 1; if (!m.visible) return; m.position.copy(p); m.scale.setScalar(.3 + k*R); m.material.opacity = (1-k)*.9; };
// Flat ground of blocks: (x0..x1, z0..z1) at y with a top colour and a sub colour.
function nwGround(vb, x0, x1, z0, z1, y, top, sub, seed=1){ for (let x=x0;x<=x1;x++) for (let z=z0;z<=z1;z++){ vb.add(x,y,z, typeof top === 'function' ? top(x,z) : top); if (sub) vb.add(x,y-1,z,sub); } }
// A simple Overworld island chunk: grass over dirt in a rough disc.
function nwGrass(vb, cx, cy, cz, r, seed=3){ for (let x=-r;x<=r;x++) for (let z=-r;z<=r;z++){ const d = Math.hypot(x,z); if (d > r - hn(x,z,seed)*1.5) continue; vb.add(cx+x,cy,cz+z, hn(x,z,seed+1) > .93 ? 'moss_block' : C.grass); for (let k=1;k<=Math.max(1,Math.round((r-d)*.6));k++) vb.add(cx+x,cy-k,cz+z, k > 2 ? 'stone' : C.dirt); } }
// The real GeckoLib creature (e.g. 'the-first@mender'), with a blocky stand-in until it loads. g.userData.play(anim, t).
const mobS = (k, t) => {
  if (k.length === 1 || t <= k[0][0]) return k[0][1];
  const z = k[k.length-1]; if (t >= z[0]) return z[1];
  let i = 0; while (k[i+1][0] < t) i++;
  const a = k[i], b = k[i+1], p0 = (k[i-1] || a)[1], p3 = (k[i+2] || b)[1], u = (t - a[0])/(b[0] - a[0]), u2 = u*u, u3 = u2*u;
  if (a[2] === 2) return a[1];
  if (a[2] === 1 || b[2] === 1) return a[1].map((x,j) => x + (b[1][j] - x)*u);
  return a[1].map((x,j) => .5*(2*x + (-p0[j] + b[1][j])*u + (2*p0[j] - 5*x + 4*b[1][j] - p3[j])*u2 + (-p0[j] + 3*x - 3*b[1][j] + p3[j])*u3));
};
function nwMob(id, fallback){
  const g = new TH.Group(), holder = new TH.Group(), root = new TH.Group(); holder.rotation.y = PI; root.scale.setScalar(1/16); holder.add(root); g.add(holder);
  const fb = fallback ? fallback() : null; if (fb) g.add(fb);
  let Mo = null;
  W.mobLoad(id.split('@')[0], D => { if (!D) return; Mo = W.mobBuild(D, id, root); Mo.D = D; if (fb) fb.visible = false; });
  g.userData.play = (name, t) => {
    if (!Mo){ if (fb && fb.userData.anim) fb.userData.anim(t); return; }
    for (const n in Mo.bones){ const b = Mo.bones[n], r = Mo.rest[n]; b.position.copy(r.p); b.rotation.copy(r.r); b.scale.set(1,1,1); }
    const a = Mo.D.anims.find(x => x.n === name); if (!a) return;
    const tm = a.loop === 'loop' ? ((t % a.len) + a.len) % a.len : cl(t, 0, a.len), rad = TH.MathUtils.degToRad;
    for (const b of a.bones){
      const o = Mo.bones[b.n]; if (!o) continue;
      if (b.ch.rotation){ const v = mobS(b.ch.rotation, tm); o.rotation.x += rad(v[0]); o.rotation.y += rad(v[1]); o.rotation.z += rad(v[2]); }
      if (b.ch.position){ const v = mobS(b.ch.position, tm); o.position.x += v[0]; o.position.y += v[1]; o.position.z += v[2]; }
      if (b.ch.scale){ const v = mobS(b.ch.scale, tm); o.scale.set(Math.max(v[0],1e-4), Math.max(v[1],1e-4), Math.max(v[2],1e-4)); }
    }
  };
  return g;
}
const nwFirst = (role) => { const f = nwMob(role ? 'the-first@' + role : 'the-first', () => { const m = firstModel(); m.scale.setScalar(.75); return m; }); return f; };

// ================= Rift Gates =================


// One half's life: moves, crack stages, and the break.
SC.network_moves = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:30, y0:-6, h:22, seed:221});
  const vb = new VB(), X = [-15,0,15];
  X.forEach((x,i) => island(vb,x,0,i===1?-3:0,5,(xx,zz,n) => n > .96 ? C.chorus : C.es,222+i)); vb.build(s);
  const spot = i => V3(X[i], 1.8, i===1?-3:0);
  const gate = nwGate({seed:9}); s.add(gate);
  const pl = person(); s.add(pl);
  const it = itemModel('portal',.07), bk = itemModel('broken-portal',.09); s.add(it, bk);
  const arc = new TH.Line(new TH.BufferGeometry().setFromPoints(new Array(30).fill(0).map(() => V3())), new TH.LineDashedMaterial({color:'#c9b8ff', dashSize:.5, gapSize:.4})); arc.frustumCulled = false; s.add(arc);
  const b = burst(s,'#c58cff'), bb = burst(s,'#ff8a6a');
  const seq = [0,1,2,1,0,1,2];
  const names = ['New','New','Lightly cracked','Lightly cracked','Cracked','Cracked','Badly cracked: one more move breaks it'];
  const hud = {t:'', hud:true}, L1 = {t:'', p:V3(), hide:true};
  // cycle k (1..6): starts at 2 + (k-1)*4; mined at +0..1, flies +1..2.6, placed at +2.6..3.2
  const state = t => {
    if (t < 2) return {at:0, moves:0, phase:'placed', u:1};
    const k = Math.min(6, Math.floor((t-2)/4) + 1), c = t - 2 - (k-1)*4;
    if (t >= 26) return {at:seq[6], moves:6, phase: t < 27 ? 'mining' : 'broken', u:t-26};
    if (c < 1) return {at:seq[k-1], to:seq[k], moves:k-1, phase:'mining', u:c};
    if (c < 2.6) return {at:seq[k-1], to:seq[k], moves:k-1, phase:'flying', u:(c-1)/1.6};
    return {at:seq[k], moves:k, phase:'placed', u:(c-2.6)/.6};
  };
  return {scene:s, cam:{fov:48}, labels:[hud, L1, {t:'Island A', p:V3(-15,4.6,0)},{t:'Island B', p:V3(0,4.6,-3)},{t:'Island C', p:V3(15,4.6,0)}],
    film:{dur:34, steps:[
      [0,'A placed half. Its first placement is free.'],
      [2,'Mine it with a diamond pickaxe and it comes away as an item, ready to carry.'],
      [3.2,'Every placement after the first is a move. Moves are counted on each half separately.'],
      [10,'Two moves: lightly cracked. The tooltip says so, and so does the block.'],
      [18,'Four moves: cracked. A cracked gate draws more Endermites when you cross.'],
      [22,'Six moves: badly cracked. It still works; one more move breaks it.'],
      [26,'Mine it now and it breaks under the strain: a Broken Rift Gate. It is never destroyed, only unusable until mended.'],
      [30,'Recalling a Tether adds no wear. Only moving a placed half does.']],
      cam(t){ const s0 = state(t), a = spot(s0.to !== undefined && s0.phase === 'flying' ? s0.to : s0.at); return {p:kf([[0,-6,12,26],[34,6,12,26]],t), t:V3(lerp(-2,2,t/34)*.5 + a.x*.25, 2, 0)}; }},
    update(T){
      const t = this.ft, S = state(t), a = spot(S.at), b2 = S.to !== undefined ? spot(S.to) : a;
      const stage = Math.min(3, Math.floor(S.moves*3/6));
      gate.userData.set({lit:true, stage}); gate.userData.tick(T);
      gate.visible = S.phase === 'placed' || (S.phase === 'mining' && S.u < .5);
      gate.position.copy(S.phase === 'placed' ? a : a); gate.scale.setScalar(S.phase === 'placed' ? (S.u < 1 && t >= 2 ? Math.max(.01,S.u) : 1) : Math.max(.01, 1 - S.u*2));
      if (S.phase === 'placed' && t >= 2 && S.u < 1) showBurst(b, a, S.u); else b.visible = false;
      const fly = S.phase === 'flying', pp = fly ? a.clone().lerp(b2, ss(S.u)).add(V3(0, Math.sin(S.u*PI)*5, 0)) : a.clone();
      it.visible = (S.phase === 'mining' && S.u >= .5) || fly; it.position.copy(S.phase === 'mining' ? a.clone().add(V3(0,(S.u-.5)*2,0)) : pp); it.rotation.y = T*2;
      arc.visible = fly; if (fly){ const p = arc.geometry.attributes.position.array; for (let i=0;i<30;i++){ const u = i/29, q = a.clone().lerp(b2,u).add(V3(0,Math.sin(u*PI)*5,0)); p[i*3]=q.x; p[i*3+1]=q.y; p[i*3+2]=q.z; } arc.geometry.attributes.position.needsUpdate = true; arc.computeLineDistances(); }
      const where = fly ? b2 : a; pl.position.set(where.x + 2.2, 1, where.z + 2); face(pl, where.x, where.z); pl.userData.walk(T, false);
      pl.visible = !(fly && S.u > .3 && S.u < .7);
      const broken = S.phase === 'broken';
      bk.visible = broken; bk.position.copy(a).add(V3(0, 1 + Math.sin(T*2)*.15, 0)); bk.rotation.y = T;
      showBurst(bb, a, t > 26.4 ? (t-26.4)/.8 : -1);
      if (broken) gate.visible = false;
      hud.t = broken ? 'Broken Rift Gate · mend it at an XP Altar or with a Mender' : `Moves: ${S.moves} of 6 · ${names[S.moves]}`;
      L1.hide = !(it.visible || broken); L1.t = broken ? 'Broken Rift Gate' : `Rift Gate half · ${S.moves} move${S.moves===1?'':'s'}`; L1.p.copy(broken ? bk.position : it.position).add(V3(0,1.3,0));
    }};
};

// The XP Altar: repair with sculk, too little sculk, and Seeped Sculk from First Liquid.
SC.network_altar = () => {
  const s = new TH.Scene(); lights(s,.85,.85); s.background = skyBg('#5b7fc0','#a9c4e8'); s.fog = new TH.Fog('#a9c4e8', 40, 90);
  const base = new VB(); nwGround(base,-11,11,-11,11,0,(x,z) => hn(x,z,4) > .9 ? 'moss_block' : C.grass, C.dirt); base.build(s);
  const altar = new TH.Group(); blk(altar,'xp_altar',0,.5,0); altar.position.set(0,.5,0); s.add(altar);
  const ringG = new TH.Mesh(new TH.RingGeometry(5.9,6.1,64), new TH.MeshBasicMaterial({color:'#9ee35a', transparent:true, opacity:.55, side:TH.DoubleSide})); ringG.rotation.x = -PI/2; ringG.position.y = .52; s.add(ringG);
  const defs = {};
  const mkSculk = (g, cells) => cells.map(([x,z]) => { const m = swapBlk(g,C.sculk,'deepslate',x,.5,z,1.002); m.userData.p = V3(x,.5,z); m.userData.hi = bx(g,x,.5,z,1.06,1.06,1.06,'#5ff2d6',{glow:1, op:.45}); m.userData.hi.visible = false; return m; });
  const common = (g) => { const pl = person(); g.add(pl); const it = itemModel('broken-portal',.07); g.add(it); const ok = itemModel('portal',.07); g.add(ok); const bm = beamMesh(g,'#9ee35a',.08); bm.visible = false; const b = burst(g,'#9ee35a'); return {pl, it, ok, bm, b}; };
  const near = [[2,1],[-2,2],[1,-3],[-3,-1],[3,3],[-1,4],[4,-2],[-4,3],[5,1],[-3,-4]];
  defs.repair = {name:'Mend with sculk', build(g){ this.sc = mkSculk(g, near); Object.assign(this, common(g)); },
    film:{dur:20, steps:[[0,'The XP Altar is a rare Overworld structure, and can be crafted. It mends a Broken Rift Gate, or any worn half, by burning sculk.'],[3,'Use the gate on the altar. It reaches 6 blocks round and draws sculk, nearest first.'],[5,'It takes eight blocks for one repair. Each spent block turns to deepslate.'],[13,'The wear is cleared: no cracks, six fresh moves. No screen; the altar says what it lacks.']],
      cam:t => ({p:kf([[0,8,9,12],[20,-6,10,12]],t), t:V3(0,1,0)})},
    upd(t,T,L){ const d = defs.repair;
      d.pl.position.set(2.5,1,2.5); face(d.pl,0,0); d.pl.userData.walk(T,false);
      const order = d.sc.map((m,i) => [m.userData.p.length(), i]).sort((a,b) => a[0]-b[0]).map(x => x[1]);
      let n = 0; order.forEach((i,k) => { const m = d.sc[i], at = 5 + k*.95, used = k < 8 && t > at + .5; m.visible = !used; m.userData.alt.visible = used; if (used) n++; });
      const k = Math.floor((t-5)/.95); d.bm.visible = t > 5 && k < 8 && ((t-5) % .95) < .6; if (d.bm.visible){ const m = d.sc[order[k]]; beamBetween(d.bm, m.userData.p.clone().add(V3(0,.5,0)), V3(0,1.6,0)); }
      d.it.visible = t > 1 && t < 13; d.it.position.copy(t < 3 ? hand(d.pl) : V3(0,2.3 + Math.sin(T*2)*.1,0)); d.it.rotation.y = T;
      d.ok.visible = t >= 13; d.ok.position.copy(t < 15 ? V3(0,2.3,0).lerp(hand(d.pl), ss((t-13)/2)) : hand(d.pl)); d.ok.rotation.y = T;
      showBurst(d.b, V3(0,1.8,0), (t-12.6)/.8);
      lab(L,0,'XP Altar', 0,3.6,0); lab(L,1,`Sculk burned: ${Math.min(8,n)} of 8`, -5,3,-5); L[1].hide = t < 4.5;
      lab(L,2, t < 13 ? 'Broken Rift Gate' : 'Mended: moves 0', (t < 13 ? d.it.position : d.ok.position).clone().add(V3(0,1,0))); L[2].hide = t < 1;
      lab(L,3,'Reach: 6 blocks', 4.3,1.4,-4.3);
    }};
  defs.short = {name:'Not enough sculk', build(g){ this.sc = mkSculk(g, [[2,1],[-2,2],[1,-3],[8,6],[-9,2],[7,-8]]); Object.assign(this, common(g)); },
    film:{dur:14, steps:[[0,'Only three sculk blocks lie inside the altar’s reach; three more are too far out to count.'],[3,'Use the gate on it and nothing burns: the altar says “The altar needs more sculk nearby (3 of 8)”.'],[8,'The gate comes back as it was. Bring sculk, or grow some (next).']],
      cam:t => ({p:kf([[0,9,12,14],[14,-4,13,14]],t), t:V3(0,1,0)})},
    upd(t,T,L){ const d = defs.short;
      d.pl.position.set(2.5,1,2.5); face(d.pl,0,0); d.pl.userData.walk(T,false);
      d.it.visible = true; d.it.position.copy(t > 3 && t < 7 ? V3(0,2.3,0).lerp(hand(d.pl), cl((t-5.5)/1.5)) : hand(d.pl)); d.it.rotation.y = T;
      d.sc.forEach((m,i) => m.userData.hi.visible = i < 3 && t > 3 && t < 6 && Math.sin(T*12) > 0);
      lab(L,0,'XP Altar',0,3.6,0); lab(L,1,'The altar needs more sculk nearby (3 of 8)',0,5,0); L[1].hide = t < 3.5;
      lab(L,2,'Outside the reach: not counted',8,2.4,6); lab(L,3,'Reach: 6 blocks',4.3,1.4,-4.3);
    }};
  defs.seep = {name:'Seeped Sculk from First Liquid', build(g){
      const cells = []; for (let x=-5;x<=5;x++) for (let z=-5;z<=5;z++){ const d = Math.hypot(x-1.5,z-2); if ((x||z) && Math.hypot(x,z) < 6) cells.push([x,z,d]); }
      cells.sort((a,b) => a[2]-b[2]); this.cells = cells.slice(0,24).map(([x,z]) => { const m = swapBlk(g,'seeped_sculk','deepslate',x,.5,z,1.004); m.visible = false; return m; });
      Object.assign(this, common(g)); this.bt = itemModel('first-liquid',.06); g.add(this.bt); this.bt2 = itemModel('first-liquid',.06); g.add(this.bt2); this.drip = burst(g,'#58e2c8'); },
    film:{dur:22, steps:[[0,'No sculk in the Overworld? Bring First Liquid from a Void Well.'],[2,'Pour a bottle on plain ground inside an altar’s reach. It soaks in and grows Seeped Sculk on eight connected exposed blocks.'],[8,'A second bottle grows the patch on past the first. Seeped Sculk is the altar’s own fuel.'],[13,'It only takes to ground (stone, earth, end stone), never ores, builds or a respawn anchor, and away from an altar it does nothing.'],[17,'With eight grown, the altar can mend a gate.']],
      cam:t => ({p:kf([[0,7,9,11],[22,-5,10,11]],t), t:V3(1,1,1)})},
    upd(t,T,L){ const d = defs.seep;
      d.pl.position.set(3.5,1,4.2); face(d.pl,1.5,2); d.pl.userData.walk(T,false);
      d.it.visible = t > 17 && t < 19; d.it.position.copy(hand(d.pl)); d.ok.visible = t >= 19; d.ok.position.copy(hand(d.pl)); d.it.rotation.y = d.ok.rotation.y = T;
      d.bt.visible = t > 1 && t < 3; d.bt.position.copy(hand(d.pl)); d.bt.rotation.z = t > 2 ? -1.6 : 0;
      d.bt2.visible = t > 7.5 && t < 9.2; d.bt2.position.copy(hand(d.pl)); d.bt2.rotation.z = t > 8.2 ? -1.6 : 0;
      showBurst(d.drip, V3(1.5,.6,2), (t-2.6)/.8);
      const n1 = cl(Math.floor((t-3)*2.2), 0, 8), n2 = cl(Math.floor((t-9)*2.2), 0, 8), n = n1 + n2;
      d.cells.forEach((m,i) => { const used = t > 17.3 && i < 8; m.visible = i < n && !used; m.userData.alt.visible = i < n && used; });
      lab(L,0,'XP Altar',0,3.6,0); lab(L,1,`Seeped Sculk: ${n}`,1.5,2.4,2); L[1].hide = t < 3;
      lab(L,2,'First Liquid',hand(d.pl).add(V3(0,1,0))); L[2].hide = !(d.bt.visible || d.bt2.visible);
      lab(L,3,'Reach: 6 blocks',4.3,1.4,-4.3);
    }};
  const S = pickScene(s, defs, 'repair', 4);
  S.cam = {fov:48};
  return S;
};


// Tuning with each material.
SC.network_tune = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:30, y0:-6, h:22, seed:241});
  const vb = new VB(); island(vb,-6,0,0,6,C.es,242); vb.build(s);
  const gate = nwGate(); gate.position.set(-6,1.8,0); s.add(gate);
  const pl = person(); s.add(pl);
  const fork = itemModel('tuning-fork',.07); s.add(fork);
  const ring = [0,1,2].map(() => nwRing(s,'#ffffff',1,.05));
  const beam = new TH.Line(new TH.BufferGeometry().setFromPoints(new Array(40).fill(0).map(() => V3())), new TH.LineDashedMaterial({color:'#ffffff', dashSize:.6, gapSize:.4, transparent:true, opacity:.8})); beam.frustumCulled = false; s.add(beam);
  const P = V3(14,1.8,0);
  const mk = (key, name, mat, col, dim, build, lines) => ({name, mat, col, dim, build(g){ this.mt = itemModel(mat,.06); g.add(this.mt); this.half = nwGate(); this.half.position.copy(P); g.add(this.half); const v = new VB(); build(v, g); v.build(g); this.lines = lines; },
    film:{dur:15, steps:[[0, lines[0]],[3,'Strike either placed half with the fork.'],[4.5, lines[1]],[9, lines[2]]], cam:t => ({p:kf([[0,-2,7,15],[15,6,9,19]],t), t:V3(3,2,0)})},
    upd(t,T,L){ const d = this;
      pl.position.copy(kf([[0,-2.8,1,3.2],[2.5,-2.8,1,3.2],[3.2,-4.2,1,1.8],[5,-3.4,1,2.6]],t)); face(pl,-6,0); pl.userData.walk(T,false);
      fork.position.copy(hand(pl)); fork.rotation.set(0, T*.5, t > 3 && t < 3.6 ? -1.2 : 0);
      d.mt.visible = mat !== null && (dim ? t < 4.6 : true); d.mt.position.copy(hand(pl, -.45)); d.mt.rotation.y = T;
      const ok = !!dim && t > 4.5;
      gate.userData.set({lit:true, paneCol: ok ? col : '#b77dff'}); gate.userData.tick(T);
      d.half.userData.set({lit: ok || key === 'end', paneCol: ok ? col : '#b77dff'}); d.half.userData.tick(T);
      ring.forEach((r,i) => { r.material.color.set(dim ? col : '#888888'); showRing(r, V3(-6,1.8,.3), (t - 3.4 - i*.35)/(dim ? 1.4 : .6), dim ? 5 : 1.5); });
      beam.visible = ok; if (ok){ const p = beam.geometry.attributes.position.array, A = V3(-6,1.8,0); for (let i=0;i<40;i++){ const u = i/39, q = A.clone().lerp(P,u).add(V3(0,Math.sin(u*PI)*7,0)); p[i*3]=q.x; p[i*3+1]=q.y; p[i*3+2]=q.z; } beam.geometry.attributes.position.needsUpdate = true; beam.computeLineDistances(); beam.material.color.set(col); }
      lab(L,0, dim ? (t > 4.5 ? `The pair hums, tuned to ${dim}` : 'Anchor') : (t > 4 ? 'That does not tune anything' : 'Anchor'), -6,4,0);
      lab(L,1, name.replace(/ ·.*/,'') + ' in the other hand', hand(pl,-.45).add(V3(0,1.2,0))); L[1].hide = !d.mt.visible;
      lab(L,2, d.lines[3], P.clone().add(V3(0,3.4,0)));
    }});
  const defs = {
    overworld: mk('overworld','Diamond · Overworld','diamond','#7ce08a','the Overworld', (v) => nwGrass(v,14,0,0,5,3), ['Hold a Diamond in the other hand to tune for the Overworld.','The diamond is spent. The pair hums, tuned to the Overworld.','Now one half can stand in the Overworld and the other in the End: this is how a base gets its link home.','The Tether placed in the Overworld']),
    nether: mk('nether','Ancient Debris · Nether','debris','#ff7a5a','the Nether', (v) => { for (let x=-5;x<=5;x++) for (let z=-4;z<=4;z++){ if (Math.hypot(x,z) > 5) continue; v.add(14+x,0,z, hn(x,z,2) > .85 ? 'soul_soil' : 'netherrack'); v.add(14+x,-1,z,'netherrack'); } }, ['Ancient Debris tunes a pair for the Nether.','The debris is spent. The pair hums, tuned to the Nether.','One half in the Nether, one in the End. A Nether half shows in the sky at Nether × 64 in End space.','The Tether placed in the Nether']),
    end: mk('end','Eye of Ender · End','eye','#b77dff','the End', (v) => island(v,14,0,0,5,C.es,243), ['An Eye of Ender tunes a pair back to the End: the default.','The eye is spent. Retuning always overwrites; the old material is not returned.','A pair works in the End and in the one dimension it is tuned to. The Eye resets it to the End alone.','Partner in the End']),
    dead: mk('dead','Echo Shard · Dead Lattice','echo-shard','#2fa38f','the Dead Lattice', (v, g) => { for (let x=-3;x<=3;x++) for (let z=-5;z<=5;z++) for (let y=-1;y<=3;y++){ const e = Math.abs(x)===3||Math.abs(z)===5||y===-1||y===3; if (e && !(y===3 && Math.abs(x)<3 && Math.abs(z)<5)) v.add(14+x,y,z, Math.abs(z)===5 && Math.abs(x)<=1 && y>=0 && y<=2 ? 'dead_portal' : y === -1 || y === 3 ? 'deepslate_tiles' : 'deepslate_bricks'); } }, ['An Echo Shard tunes a pair to the Dead Lattice.','The shard is spent. The pair hums, tuned to the Dead Lattice.','A pearl at either half now takes you into the pair’s own cold pocket room, not to its partner. Only your own pair can hold a pocket.','The pair’s own pocket room']),
    none: mk('none','Anything else','nw-dirt','#888888',null, () => {}, ['Anything that isn’t a tuning material…','“That does not tune anything.” Nothing is spent and nothing changes.','The four materials are config entries (item = dimension), so a pack can add its own dimensions.','Partner: unchanged'])
  };
  const S = pickScene(s, defs, 'overworld', 3); S.cam = {fov:48};
  return S;
};


// Pearls, leads and the mobs that cross.
SC.network_leash = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:30, y0:-6, h:22, seed:261});
  const vb = new VB(); island(vb,-10,0,0,7,(x,z,n) => n > .96 ? C.chorus : C.es,262); island(vb,12,0,0,7,C.es,263); vb.build(s);
  const GA = nwGate(), GB = nwGate(); GA.position.set(-10,1.8,-1); GB.position.set(12,1.8,-1); s.add(GA, GB);
  const defs = {};
  defs.leashed = {name:'Leashed animals', build(g){ this.pl = person(); g.add(this.pl); this.an = [nwAnimal(), nwAnimal('#6a4a3a','#4a3a2a')]; this.an.forEach(a => g.add(a)); this.ld = this.an.map(() => nwLead(g)); this.pe = (() => { const p = itemModel('pearl',.025); g.add(p); return p; })(); this.b1 = burst(g,'#c58cff'); this.b2 = burst(g,'#c58cff'); },
    film:{dur:16, steps:[[0,'Two animals on leads, and three ender pearls.'],[3,'Throw one pearl into the gate. You cross, and so does every mob on your lead within 10 blocks…'],[6,'…each for one more pearl from your inventory. Three pearls: one for you, one each for them.'],[10,'On the far side the leads are still in your hand. Pearls are the toll; the gate never charges anything else.']],
      cam:t => ({p:kf([[0,-4,7,15],[5,1,8,17],[16,6,7,14]],t), t:kf([[0,-9,1.5,1],[5,1,1.5,0],[16,11,1.5,1]],t)})},
    upd(t,T,L){ const d = defs.leashed, go = t > 5.2;
      d.pl.position.copy(go ? V3(12,1,2.4) : kf([[0,-6,1,6],[3,-9.5,1,2.8]],t)); face(d.pl, go ? 12 : -10, go ? 6 : -1); if (go) d.pl.rotation.y = PI*.1; d.pl.userData.walk(T, t < 3);
      d.an.forEach((a,i) => { a.position.copy(go ? V3(10.5 + i*3.2, .5, 4.5) : kf([[0,-4 + i*2.5,.5,9],[3,-12 + i*4,.5,5]],t)); face(a, d.pl.position.x, d.pl.position.z); a.userData.walk(T, t < 3); d.ld[i].userData.set(hand(d.pl), a.position.clone().add(V3(0,1.3,.7))); });
      d.pe.visible = t > 4 && t < 5.1; d.pe.position.copy(kf([[4,-9.2,2.6,2.6],[5,-10,1.8,-.6]],t));
      showBurst(d.b1, V3(-10,1.8,0), (t-5)/.7); showBurst(d.b2, V3(12,1.8,1), (t-5.3)/.7);
      lab(L,0, `Ender pearls: ${t < 4 ? 3 : t < 5.3 ? 2 : 0}`, d.pl.position.clone().add(V3(0,3,0)));
      lab(L,1,'Gate A',-10,3.6,-1); lab(L,2,'Gate B',12,3.6,-1);
    }};
  defs.short = {name:'Short of pearls', build(g){ this.pl = person(); g.add(this.pl); this.an = [nwAnimal(), nwAnimal('#f0ece4'), nwAnimal('#6a4a3a','#4a3a2a')]; this.an.forEach(a => g.add(a)); this.ld = this.an.map(() => nwLead(g)); this.pe = (() => { const p = itemModel('pearl',.025); g.add(p); return p; })(); this.b1 = burst(g,'#c58cff'); this.b2 = burst(g,'#c58cff'); },
    film:{dur:16, steps:[[0,'Three on leads, but only two pearls.'],[3,'The thrown pearl takes you. The first animal takes the second pearl.'],[6,'There is nothing left for the third: its lead drops and it stays behind, at the gate you left.'],[10,'Count pearls before you cross with a herd. A creative player pays nothing.']],
      cam:t => ({p:kf([[0,-4,7,15],[6,0,9,20],[16,2,8,18]],t), t:kf([[0,-9,1.5,1],[6,0,1.5,0],[16,1,1.5,1]],t)})},
    upd(t,T,L){ const d = defs.short, go = t > 5.2;
      d.pl.position.copy(go ? V3(12,1,2.4) : kf([[0,-6,1,6],[3,-9.5,1,2.8]],t)); face(d.pl, go ? 12 : -10, go ? 6 : -1); d.pl.userData.walk(T, t < 3);
      d.an.forEach((a,i) => { const left = i === 2; a.position.copy(go && !left ? V3(10.5 + i*3.2, .5, 4.5) : kf([[0,-4 + i*2.2,.5,9],[3,-13 + i*3,.5,5.5]],t)); face(a, left && go ? -12 : d.pl.position.x, left && go ? 9 : d.pl.position.z); a.userData.walk(T, t < 3);
        d.ld[i].visible = !(left && go); d.ld[i].userData.set(hand(d.pl), a.position.clone().add(V3(0,1.3,.7))); });
      d.pe.visible = t > 4 && t < 5.1; d.pe.position.copy(kf([[4,-9.2,2.6,2.6],[5,-10,1.8,-.6]],t));
      showBurst(d.b1, V3(-10,1.8,0), (t-5)/.7); showBurst(d.b2, V3(12,1.8,1), (t-5.3)/.7);
      lab(L,0, `Ender pearls: ${t < 4 ? 2 : t < 5.3 ? 1 : 0}`, d.pl.position.clone().add(V3(0,3,0)));
      lab(L,1,'Left behind: its lead dropped', d.an[2].position.clone().add(V3(0,2.4,0))); L[1].hide = !go;
    }};
  defs.walkers = {name:'Mobs walk through', build(g){ this.sh = nwAnimal(); g.add(this.sh); this.z = endermanModel('#3f7a3f','#1a1a1a',{h:.4}); g.add(this.z); this.b1 = burst(g,'#c58cff'); this.b2 = burst(g,'#c58cff'); },
    film:{dur:16, steps:[[0,'A lit gate lets animals and other passive mobs walk through on their own, free.'],[4,'It steps out beside the partner, not on top of it, so it doesn’t walk straight back. It can’t pass again for 5 seconds.'],[9,'Monsters don’t pass by default (config: ALL, PASSIVE or NONE). Bosses never do, whatever the setting.'],[13,'Leashed mobs always follow their player, whatever the setting.']],
      cam:t => ({p:kf([[0,-4,6,13],[4,8,6,13],[9,-6,6,12],[16,0,8,18]],t), t:kf([[0,-10,1.5,1],[4,11,1.5,1],[9,-10,1.5,1],[16,1,1.5,0]],t)})},
    upd(t,T,L){ const d = defs.walkers;
      const sp = t < 3.4 ? kf([[0,-10,.5,6],[3.4,-10,.5,.2]],t) : kf([[3.5,13.6,.5,1.2],[8,15,.5,5]],t); d.sh.position.copy(sp); d.sh.rotation.y = t < 3.4 ? PI : .3; d.sh.userData.walk(T, t < 3.4 || (t > 3.6 && t < 8));
      showBurst(d.b1, V3(-10,1.8,.3), (t-3.3)/.6); showBurst(d.b2, V3(12,1.8,.5), (t-3.5)/.6);
      d.z.visible = t > 8.5; d.z.position.copy(kf([[8.5,-13,.5,6],[11,-10,.5,1.2],[13,-10.6,.5,1.6],[16,-10.2,.5,1.3]],t)); d.z.rotation.y = PI; d.z.userData.anim(T);
      lab(L,0,'Sheep',d.sh.position.clone().add(V3(0,2.4,0))); lab(L,1,'Zombie: stays (PASSIVE)',d.z.position.clone().add(V3(0,3,0))); L[1].hide = !d.z.visible;
      lab(L,2,'Gate A',-10,3.6,-1); lab(L,3,'Gate B',12,3.6,-1);
    }};
  defs.mites = {name:'Endermite residue', build(g){
      this.gs = [0,1,2,3].map(i => { const q = nwGate({seed:20+i}); q.position.set(-15 + i*10, 1.8, 18); q.userData.set({stage:i}); g.add(q); return q; });
      const v = new VB(); for (let x=-20;x<=20;x++) for (let z=15;z<=21;z++) v.add(x,0,z,(x+z)%2 ? C.es : C.es2); v.build(g);
      this.m = []; for (let i=0;i<4;i++) for (let k=0;k<5;k++){ const m = mitesModel(); m.scale.setScalar(1.3); g.add(m); this.m.push([i,k,m]); }
      this.pe = (() => { const p = itemModel('pearl',.025); g.add(p); return p; })(); this.eye = itemModel('eye',.05); g.add(this.eye); },
    film:{dur:18, steps:[[0,'Crossing leaves residue. Now and then an Endermite appears at the half you left.'],[3,'4% a crossing at a fresh gate, and 6% more for each crack stage: 10%, 16%, 22%.'],[8,'They are kept, so mites gather at a gate that keeps wearing: a crowd is the sign it wants mending.'],[12,'They chase thrown pearls within 16 blocks, so you can herd them. Killed, one in five drops an Ender Pearl, and now and then an Eye of Ender.']],
      cam:t => ({p:kf([[0,-6,7,30],[10,6,6,29],[18,0,9,33]],t), t:V3(0,1,18)})},
    upd(t,T,L){ const d = defs.mites, ch = [.04,.10,.16,.22];
      d.gs.forEach(q => q.userData.tick(T));
      d.m.forEach(([i,k,m]) => { const n = Math.round(cl((t-1)/9)*[0,1,3,5][i]); m.visible = k < n; let a = T*1.2 + k*1.3 + i, x = -15 + i*10 + Math.cos(a)*1.6, z = 20.2 + Math.sin(a)*.8; if (t > 12.5){ const u = cl((t-12.5)/3); x = lerp(x, 5, u*.85); z = lerp(z, 23, u*.85); } m.position.set(x,.5,z); m.lookAt(x+Math.cos(a+1),.5,z+Math.sin(a+1)); m.userData.anim(T); });
      d.pe.visible = t > 12 && t < 16; d.pe.position.copy(kf([[12,0,4,26],[13.2,5,1.6,23.5]],t));
      d.eye.visible = t > 15.5; d.eye.position.set(-5,.9 + Math.sin(T*2)*.1,22); d.eye.rotation.y = T;
      for (let i=0;i<4;i++) lab(L,i,`Stage ${i}: ${Math.round(ch[i]*100)}% a crossing`, -15 + i*10, 3.8, 18);
    }};
  const S = pickScene(s, defs, 'leashed', 4); S.cam = {fov:48};
  const up = S.update; S.update = (T,dt) => { GA.userData.tick(T); GB.userData.tick(T); up(T,dt); };
  return S;
};

const HALF = 8000, RANGE = {eye:32000, spy:40000, ame:56000};
const grow = n => 1 + .3*Math.log2(Math.max(1, Math.min(32, n)));




// ================= The First and the Lattice =================



// A Wayfinder walks you to the next First well.
SC.network_wayfinder = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:50, y0:-8, h:26, n:160, seed:421, col:'#5ff2d6'});
  const vb = new VB(); island(vb,0,0,0,8,(x,z,n,d) => d < 2.9 ? null : n > .85 ? C.sculk : C.es,422); island(vb,26,0,1,7,C.es,423); island(vb,54,0,-1,9,(x,z,n) => Math.hypot(x-4,z-1) < 2.9 ? null : n > .9 ? C.sculk : C.es,424);
  // the Wayfinder stone: crying obsidian over a purpur pillar on obsidian, its End Rod turned east, toward the next well
  for (let y=1;y<=2;y++) vb.add(4,y,-4,C.obs); vb.add(4,3,-4,C.pur2); vb.add(4,4,-4,'crying_obsidian');
  vb.build(s);
  blk(s,'end_rod',4.98,4,-4).rotation.z = -PI/2;
  nwWell(s,0,.6,0); const well2 = nwWell(s,58,.6,0);
  const kin = [nwFirst('wellkeeper'), nwFirst()]; kin.forEach((f,i) => { f.position.set(58 + (i ? 2.6 : -2.4), .5, i ? 2.4 : -2.6); f.rotation.y = -PI/2; s.add(f); });
  const wf = nwFirst('wayfinder'); s.add(wf);
  const pl = person(); s.add(pl);
  const mote = itemModel('mote',.06); s.add(mote);
  const bridge = []; for (let x=8;x<=19;x++) bridge.push(blk(s,'cobblestone',x,.5,1));
  const pearl = (() => { const p = itemModel('pearl',.025); s.add(p); return p; })();
  const b1 = burst(s,'#5ff2d6'), b2 = burst(s,'#5ff2d6'), b3 = burst(s,'#5ff2d6'), b4 = burst(s,'#5ff2d6'), ch = nwRing(s,'#5ff2d6',1,.06);
  const L = [{t:'Wayfinder', p:V3()},{t:'Wayfinder stone: its rod points to the next well', p:V3(4,6,-4)},{t:'The next well', p:V3(58,6,0)},{t:'', hud:true}];
  // Wayfinder path: walk, phase over the first gap, wait, walk, phase over the second, walk to the gate, phase home
  const wfP = t => t < 5 ? V3(2.5,.5,-2) : t < 8.4 ? kf([[5,2.5,.5,-2],[8.4,7,.5,0]],t) : t < 9.2 ? V3(7,.5,0) : t < 15 ? V3(20.5,.5,1) : t < 20 ? kf([[15,20.5,.5,1],[20,31,.5,1]],t) : t < 21 ? V3(31,.5,1) : t < 27 ? kf([[21,46,.5,0],[27,53.5,.5,0]],t) : t < 30.6 ? V3(53.5,.5,0) : V3(-2,.5,-3);
  const plP = t => t < 5 ? kf([[0,-4,1,5],[3,1,1,1.5]],t) : t < 8.5 ? kf([[5,1,1,1.5],[8.5,6,1,1.3]],t) : t < 15 ? kf([[8.5,6,1,1.3],[9,7,1,1.3],[15,19,1,1.3]],t) : t < 20.5 ? kf([[15,19,1,1.3],[20.5,30,1,1.6]],t) : t < 24 ? V3(30,1,1.6) : t < 25 ? kf([[24,30,1,1.6],[25,45,1,1]],t).add(V3(0,Math.sin(cl(t-24)*PI)*6,0)) : kf([[25,45,1,1],[29,51.5,1,1.5]],t);
  return {scene:s, cam:{fov:50}, labels:L,
    film:{dur:34, steps:[
      [0,'A well’s Wayfinder keeps a Wayfinder stone. Its End Rod points to the nearest other First well, ignoring any within 96 blocks.'],
      [3,'Give the Wayfinder a Bottled Void Mote. You keep the glass bottle.'],
      [5,'It sets off for the next well within 4,096 blocks, never its own, and you follow. It only does this in the End.'],
      [8.4,'Where there is no ground to walk it hops across out of phase, as long as you are close.'],
      [9.5,'Fall more than 14 blocks behind and it stops, turns and waits. Cross however you like: build, pearl or ride.'],
      [20.5,'Another gap: another hop. It never walks into a living domain.'],
      [27,'At the well: a chime and “The Wayfinder has brought you to another well”. Its First take no notice; you are simply a visitor.'],
      [30.6,'Then it phases home to its well. Leave it more than 96 blocks behind, or let the walk run past two in-game days, and it gives up and goes home too.']],
      cam(t){ const w = wfP(t), p = plP(t), c = w.clone().lerp(p,.5); return {p:V3(c.x - 4, 13, c.z + 24), t:V3(c.x + 3, 1.5, c.z)}; }},
    update(T){
      const t = this.ft, w = wfP(t), p = plP(t);
      wf.position.copy(w); const walking = (t > 5 && t < 8.4) || (t > 15 && t < 20) || (t > 21 && t < 27);
      const phasing = (t > 7.8 && t < 9.4) || (t > 19.6 && t < 21.2) || (t > 29.8 && t < 31.4);
      wf.visible = !((t > 8.4 && t < 8.9) || (t > 20 && t < 20.5) || (t > 30.6 && t < 31));
      const waitP = t > 9.2 && t < 14.6;
      face(wf, waitP ? p.x : walking ? w.x + 5 : t > 30.6 ? 0 : p.x, waitP ? p.z : walking ? w.z : t > 30.6 ? 0 : p.z);
      wf.userData.play(t > 3 && t < 5 ? 'offering' : walking ? 'stretch_walk' : (t > 7.8 && t < 8.4) || (t > 19.6 && t < 20) || (t > 30 && t < 30.6) ? 'phase_out' : (t > 8.9 && t < 9.5) || (t > 20.5 && t < 21.1) || (t > 31 && t < 31.6) ? 'phase_in' : waitP ? 'listen' : 'idle',
        t > 3 && t < 5 ? (t-3)*1.7 : (t > 7.8 && t < 8.4) ? t-7.8 : (t > 19.6 && t < 20) ? t-19.6 : (t > 30 && t < 30.6) ? t-30 : (t > 8.9 && t < 9.5) ? t-8.9 : (t > 20.5 && t < 21.1) ? t-20.5 : (t > 31 && t < 31.6) ? t-31 : T);
      pl.position.copy(p); face(pl, p.x + 5, p.z); pl.userData.walk(T, (t > 0 && t < 3) || (t > 5 && t < 8.5) || (t > 9 && t < 20.5) || (t > 25 && t < 29));
      mote.visible = t > 2 && t < 4; mote.position.copy(hand(pl).lerp(w.clone().add(V3(0,2.5,0)), ss((t-2.6)/1.2))); mote.rotation.y = T;
      bridge.forEach((m,i) => m.visible = t > 9 + i*.45);
      pearl.visible = t > 23.6 && t < 24.4; pearl.position.copy(kf([[23.6,30.3,2.5,1.6],[24.4,45,2,1]],t)).add(V3(0,Math.sin(cl((t-23.6)/.8)*PI)*5,0));
      showBurst(b1, V3(7,2,0), (t-8.3)/.6); showBurst(b2, V3(20.5,2,1), (t-8.8)/.6); showBurst(b3, V3(31,2,1), (t-20)/.6); showBurst(b4, V3(53.5,2,0), (t-30.5)/.6);
      showRing(ch, V3(55,3,0), (t-27)/1.5, 6);
      well2.userData.anim(T); kin.forEach((f,i) => f.userData.play(i ? 'idle_sway' : 'idle_wellkeeper_watch', T + i));
      L[0].p.copy(w).add(V3(0,5,0)); L[0].hide = !wf.visible;
      L[3].t = t > 27 && t < 31 ? 'The Wayfinder has brought you to another well' : waitP ? 'Behind by more than 14 blocks: it waits' : '';
    }};
};

// Offerings, one item at a time.
SC.network_offer = () => {
  const s = new TH.Scene(); lights(s,.68,.8); atmos(s,{R:20, col:'#7cf0d8', seed:431, top:'#0e1a2a', bot:'#05060c'});
  const vb = new VB(); island(vb,0,0,0,10,(x,z,n,d) => vTop(d,n,.88),432); vb.build(s);
  nwWell(s,0,.6,0);
  const fs = [['wellkeeper',-1.9,-2.9],[null,-4.4,1.6],['gatherer',2.8,-4.6],['mender',-3.6,-3.2]].map(([r,x,z]) => { const f = nwFirst(r); f.position.set(x,.5,z); f.userData.home = V3(x,.5,z); s.add(f); return f; });
  const pl = person(); pl.position.set(5,1,4.2); face(pl,0,0); s.add(pl);
  const splash = burst(s,'#58e2c8'), ash = Array.from({length:14}, (_,i) => spr(s,'white_ash',.22,'#ffffff',{f:i}));
  const souls = Array.from({length:8}, (_,i) => spr(s,'sculk_soul',.45,'#ffffff',{f:i, add:1, op:.9}));
  const ODDS = 'The rarer answer comes 20% of the time, nudged up to 15 points either way by the First’s mood; 1 in 20 brings nothing.';
  const mk = (name, icon, kind, gifts, lines) => ({name, build(g){ this.it = itemModel(icon,.06); g.add(this.it); this.gs = gifts.map(n => { const m = itemModel(n,.06); g.add(m); return m; }); },
    film:{dur:15, steps:lines, cam:t => ({p:kf([[0,9,8,12],[6,6,6,9],[15,9,8,12]],t), t:V3(0,2,0)})},
    upd(t,T,L){ const d = this;
      pl.userData.walk(T,false); pl.position.set(5,1,4.2); face(pl,0,0);
      const u = cl((t-.6)/1.4), thrown = t < 2, back = (kind === 'mourn' || kind === 'recoil' || kind === 'float') && t > 2.6;
      d.it.visible = t < 2.05 || (back && t < 8);
      if (thrown) d.it.position.copy(hand(pl).lerp(V3(0,.9,0), u).add(V3(0,Math.sin(u*PI)*2.4,0)));
      else if (back){ const k = cl((t-2.6)/1.6); d.it.position.copy(V3(0,.9,0).lerp(V3(3.6,.9,3),k).add(V3(0,Math.sin(k*PI)*2,0))); }
      d.it.rotation.set(T*3,T*2,0);
      showBurst(splash, V3(0,.6,0), (t-2)/.8);
      const act = kind === 'gift' || kind === 'nothing' || kind === 'welcome' ? 'offering' : kind === 'mourn' ? 'mourn' : kind === 'recoil' ? 'flicker' : 'idle';
      fs.forEach((f,i) => { let p = f.userData.home.clone(); if (kind === 'recoil' && t > 2.4){ const away = p.clone().setY(0).normalize().multiplyScalar(4*cl((t-2.4)*3)); p.add(away); }
        f.position.copy(p); face(f, t > 2.1 && kind !== 'float' ? 0 : 5, t > 2.1 && kind !== 'float' ? 0 : 4); f.visible = !(kind === 'recoil' && t > 2.4 && t < 2.7);
        f.userData.play(t > 2.1 && t < (kind === 'mourn' ? 12.1 : 5.6) ? act : 'idle', t > 2.1 && t < 12.1 ? t - 2.1 : T + i); });
      d.gs.forEach((m,i) => { const a = 4 + i*.35, k = cl((t-a)/1.6); m.visible = t > a; m.position.copy(V3(0,.9,0).lerp(V3(3 + i*.6,.9,2.4 - i*.4),k).add(V3(0, Math.sin(k*PI)*2.6 + (k >= 1 ? Math.sin(T*2+i)*.1 : 0), 0))); m.rotation.y = T; });
      ash.forEach((a,i) => { const k = ((t - 2.2)*.35 + i/14) % 1; a.visible = kind === 'welcome' && t > 2.2 && t < 9; a.position.set(Math.cos(i*2.4)*(1 + k*1.5), .8 + k*4, Math.sin(i*2.4)*(1 + k*1.5)); });
      souls.forEach((a,i) => { const k = cl((t - 2.1 - i*.08)/1.4); a.visible = (kind === 'gift' || kind === 'nothing' || kind === 'welcome') && k > 0 && k < 1; a.position.set(Math.cos(i*.8)*.6, .8 + k*2.4, Math.sin(i*.8)*.6); });
      lab(L,0,'Void Well',0,2.6,-1.8); lab(L,1,'Wellkeeper',fs[0].position.clone().add(V3(0,4.6,0)));
      lab(L,2,name,d.it.position.clone().add(V3(0,.8,0))); L[2].hide = !d.it.visible;
      const gl = {'first-liquid':'First Liquid','nw-sealed':'Sealed First Liquid','nw-fragment':'Architectural Fragment','respawn-anchor':'End Respawn Anchor','drifting-eye':'Drifting Ender Eye','mote':'Bottled Void Mote','nw-trinket':'First Trinket'};
      lab(L,3, gifts.length > 1 && gifts[0] === gifts[1] ? `${gl[gifts[0]]} ×${gifts.length}` : gifts.length ? gl[gifts[0]] : '', d.gs.length ? d.gs[0].position.clone().add(V3(0,1,0)) : V3()); L[3].hide = !d.gs.length || t < 5;
    }});
  const defs = {
    debris: mk('Ancient Debris','debris','gift',['first-liquid'],[[0,'Throw Ancient Debris into the well while the Wellkeeper stands at it.'],[2.2,'The well swallows it, and the First turn toward it and answer.'],[4,'Usually: First Liquid. Sometimes: a Drifting Ender Eye, which drifts toward the nearest First well when thrown.'],[9,ODDS]]),
    star: mk('Nether Star','nw-star','gift',['first-liquid','first-liquid','first-liquid'],[[0,'A Nether Star, the richest offering.'],[2.2,'The well swallows it.'],[4,'Usually: three bottles of First Liquid. Sometimes: an uncharged End Respawn Anchor.'],[9,'One item of a stack is taken at a time; the rest floats back out.']]),
    netherite: mk('Netherite','nw-netherite','gift',['nw-fragment'],[[0,'A Netherite Ingot, or even a scrap.'],[2.2,'Swallowed.'],[4,'Usually: an Architectural Fragment, a piece of First geometry that doesn’t sit quite flat. Sometimes: a Drifting Ender Eye.'],[9,'Fragments craft the XP Altar and the Drifting Ender Eye, and a well takes them back as a small kindness.']]),
    skull: mk('Wither Skeleton Skull','nw-skull','gift',['nw-fragment'],[[0,'A Wither Skeleton Skull.'],[2.2,'Swallowed.'],[4,'Usually: an Architectural Fragment. Sometimes: First Liquid.'],[9,ODDS]]),
    heart: mk('Heart of the Sea','nw-heart-sea','gift',['nw-sealed'],[[0,'A Heart of the Sea.'],[2.2,'Swallowed.'],[4,'Usually: Sealed First Liquid, stoppered the old way. It brews Spatial Anchoring just like the open kind. Sometimes: a Drifting Ender Eye.'],[9,ODDS]]),
    xp: mk('Bottle o’ Enchanting','nw-xp','nothing',[],[[0,'A Bottle o’ Enchanting.'],[2.2,'Usually it is taken and nothing comes back: the sculk only clicks.'],[5,'One time in four it brings First Liquid. Then the well refuses Bottles o’ Enchanting for a day (half a day with a Gatherer), so no XP farm can make First Liquid without end.'],[11,'Refused bottles simply float back, unspent.']]),
    echo: mk('Echo Shard','echo-shard','mourn',[],[[0,'An Echo Shard: the residue of First who went down to the Deep Dark.'],[2.2,'The First go still and mourn, for ten seconds.'],[6,'The shard comes back to you. There is no trade here, only grief.']]),
    bleached: mk('Bleached coral','bleached-fan','welcome',[],[[0,'Bleached coral, from a domain whose dragon died.'],[2.2,'Welcome: a domain died and their space came back. The coral is taken, white ash rises, and nothing is given.'],[7,'For half a day the First are pleased, and every offering here is kinder.']]),
    living: mk('Living coral or a Breathbloom','coral-fan','recoil',[],[[0,'Living domain coral, or a Breathbloom: the dragons’ own life.'],[2.2,'They recoil: each draws back out of phase, and the gift floats back.'],[6,'For half a day the well is cool toward you and offerings are meaner.']]),
    scale: mk('Dragon Scale','dragon-scale','gift',['nw-fragment'],[[0,'A Dragon Scale, shed by a living dragon or dropped by a dead one.'],[2.2,'Swallowed.'],[4,'Usually: an Architectural Fragment. One time in ten: a First Trinket.'],[9,'A well takes four scales a day. The fifth floats back until the day is out.']]),
    hoard: mk('Hoard Crystal','hoard-crystal','gift',['first-liquid','first-liquid','first-liquid'],[[0,'A Hoard Crystal, the End ore that holds only experience.'],[2.2,'Swallowed, and the well’s sculk catalyst blooms: the XP in it is spent there (40 charge).'],[4,'Usually: three First Liquid. One time in four: a Sealed First Liquid instead.'],[10,ODDS]]),
    cluster: mk('Shelf Crystal Cluster','nw-shelf-crystal','gift',['mote'],[[0,'A Shelf Crystal Cluster from a Drift field.'],[2.2,'Swallowed.'],[4,'Usually: a Bottled Void Mote. Sometimes (15%): a Drifting Ender Eye.'],[9,'Release the mote by the well and the First are more receptive for two minutes.']]),
    crystal: mk('End Crystal','nw-end-crystal','gift',['first-liquid'],[[0,'An End Crystal.'],[2.2,'Swallowed.'],[4,'Usually: First Liquid. One time in five: a Sealed First Liquid.'],[9,ODDS]]),
    eye: mk('Eye of Ender','eye','nothing',[],[[0,'An Eye of Ender.'],[2.2,'Usually it is simply taken, for nothing.'],[5,'About one time in seven (15%) it comes back as a Drifting Ender Eye, which leads to the nearest well instead of shattering.'],[10,'Four fragments and four Shelf Crystals round an Eye of Ender also craft one.']]),
    fragment: mk('Architectural Fragment','nw-fragment','nothing',[],[[0,'An Architectural Fragment given back: the First’s own stone, from an arrival court, a shrine or a city.'],[2.2,'It is taken. Usually nothing comes back.'],[5,'The well is warmer for two minutes (+0.1), and one time in thirty-three a First Trinket rises instead.'],[10,'A well takes sixteen fragments a day.']]),
    small: mk('A small End gift','wyrm-scale','nothing',[],[[0,'Something small from the End: a Wyrm Scale, Breath Gel, a fillet, a shell.'],[2.2,'Taken, and the well is kinder for two minutes (+0.15). Another gift refreshes it rather than adding.'],[6,'One time in twenty a Bottled Void Mote comes back.']]),
    dirt: mk('Anything else','nw-dirt','float',[],[[0,'Anything with no energy in it, like a block of dirt.'],[2.2,'It just floats back up and out over the rim. Hoppers and droppers get nothing either: only what a player throws counts.'],[7,'Nothing is ever taken from your inventory. If no First is near, or the Wellkeeper is away from the well, everything floats back.']])
  };
  const S = pickScene(s, defs, 'debris', 4); S.cam = {fov:48};
  return S;
};

// A well with a surface that can be emptied: rim, surface, heart.
function nwWell2(g, x=0, z=0){
  const w = new TH.Group(); w.position.set(x,0,z); g.add(w);
  const vb = new VB(); for (let i=-2;i<=2;i++) for (let k=-2;k<=2;k++) if (Math.max(Math.abs(i),Math.abs(k)) === 2) vb.add(i,0,k,'polished_void_slate'); else vb.add(i,-1,k,'polished_void_slate'); vb.build(w);
  const full = tiledBox('void_well',1,.2,1).mat, empty = tiledBox('void_slate',1,.2,1).mat;
  const surf = []; for (let i=-1;i<=1;i++) for (let k=-1;k<=1;k++){ const m = new TH.Mesh(new TH.BoxGeometry(1,1,1), full); m.position.set(i,0,k); w.add(m); surf.push(m); }
  const fl = Array.from({length:6}, (_,i) => bx(w,0,0,0,.12,.02,.12,'#58e2c8',{glow:1}));
  const heart = blk(w,'well_heart',0,.3,0,{s:.55});
  w.userData.full = 1;
  w.userData.set = f => { w.userData.full = f; surf.forEach(m => { m.material = f > .02 ? full : empty; m.scale.y = .1 + .7*f; m.position.y = -.5 + m.scale.y/2; }); fl.forEach(m => { m.visible = f > .5; m.position.y = -.4 + .7*f; }); };
  w.userData.tick = T => { const h = .9 + Math.sin(T*2)*.12; heart.scale.setScalar(.55*h); heart.rotation.y = T*.5; fl.forEach((m,i) => m.position.set(Math.sin(T*.4+i*1.7)*1.1, m.position.y, Math.cos(T*.3+i*2.1)*1.1)); };
  return w;
}


// The well: draining it, bottling the cloud, and a village that gets smaller.
SC.network_well = () => {
  const s = new TH.Scene(); lights(s,.68,.8); atmos(s,{R:22, y0:-2, h:18, n:110, seed:451, col:'#7cf0d8', top:'#0e1a2a', bot:'#05060c'});
  const vb = new VB(); island(vb,0,0,0,11,(x,z,n,d) => vTop(d,n,.88),452); vb.build(s);
  const well = nwWell2(s);
  const cloud = cloudBoxes(s, 26, 5, 1.6, '#2a8f80', .16, 453, 2.4);
  const fs = [['wellkeeper',-2.2,-2.6],[null,-5.5,1.8],['gatherer',3.4,-5.6],['mender',-4.6,-4.2],['wayfinder',6,-2.4]].map(([r,x,z]) => { const f = nwFirst(r); f.position.set(x,.5,z); f.userData.home = V3(x,.5,z); s.add(f); return f; });
  const pl = person(); s.add(pl);
  const bottle = itemModel('nw-bottle',.06), full = itemModel('first-liquid',.06); s.add(bottle, full);
  const gone = fs.map(() => burst(s,'#58e2c8'));
  const defs = {
    drain:{name:'Drain the well', film:{dur:16, steps:[[0,'A glass bottle used on the well itself takes all of it, in one bottle.'],[3,'The surface goes dark. The Well Heart refills it over one in-game day, twenty minutes.'],[11,'Every draining is remembered: the last film here shows what that costs.']], cam:t => ({p:kf([[0,8,8,10],[16,-3,9,11]],t), t:V3(0,1,0)})}, build(){},
      upd(t,T,L){ pl.position.set(2.6,1,2.6); face(pl,0,0); pl.userData.walk(T,false);
        const f = t < 2.6 ? 1 : cl((t-3.5)/7.5); well.userData.set(t < 2.6 ? 1 : t < 3.5 ? 0 : f);
        bottle.visible = t < 2.6; full.visible = t >= 2.6; bottle.position.copy(hand(pl)); full.position.copy(hand(pl)); bottle.rotation.y = full.rotation.y = T;
        fs.forEach((x,i) => { x.visible = true; x.position.copy(x.userData.home); face(x,0,0); x.userData.play('idle', T+i); });
        lab(L,0,'Void Well',0,2.6,-2); lab(L,1, t < 2.6 ? 'Glass bottle' : 'First Liquid', hand(pl).add(V3(0,1,0)));
        L[2].hud = true; L[2].hide = false; L[2].t = t < 3.5 ? '' : f < 1 ? `Refilling: ${Math.round(f*100)}% of a day` : 'Full again';
      }},
    cloud:{name:'Bottle the cloud', film:{dur:24, steps:[[0,'A thin cloud hangs round the well, five blocks out.'],[2,'Wave a glass bottle through it: one pass a second gathers a little. Eight passes fill a bottle with First Liquid.'],[10,'The well itself is left whole, and nobody minds.'],[11,'The cloud holds two bottles at most and gathers one again every half day.'],[18,'Thin now: the bottle stays one pass short until the cloud thickens again.']], cam:t => ({p:kf([[0,0,10,13],[24,9,9,9]],t), t:V3(0,1.5,0)})}, build(){},
      upd(t,T,L){ const a = T*.6; pl.position.set(Math.cos(a)*3.6,1,Math.sin(a)*3.6); pl.rotation.y = -a; pl.userData.walk(T,true);
        well.userData.set(1);
        const passes = t < 2 ? 0 : Math.floor(t-2) + 1, b1 = Math.min(8, passes), b2 = cl(passes - 8, 0, 8), b3 = cl(passes - 16, 0, 7);
        const store = 2 - (b1 >= 8 ? 1 : 0) - (b2 >= 8 ? 1 : 0);
        bottle.visible = true; full.visible = b1 >= 8; bottle.position.copy(hand(pl)); bottle.rotation.z = Math.sin(T*8)*.6; full.position.copy(pl.position).add(V3(0,3.2,0)); full.rotation.y = T;
        fs.forEach((x,i) => { x.visible = true; x.position.copy(x.userData.home); face(x,0,0); x.userData.play('idle', T+i); });
        lab(L,0,'The thin cloud',0,4.2,0); lab(L,1, passes > 16 ? `Third bottle: ${b3} of 8 passes` : passes > 8 ? `Second bottle: ${b2} of 8 passes` : `Passes: ${b1} of 8`, hand(pl).add(V3(0,1.2,0)));
        L[2].hud = true; L[2].hide = false; L[2].t = `The cloud holds ${store} bottle${store === 1 ? '' : 's'}`;
      }},
    shrink:{name:'Drained again and again', film:{dur:28, steps:[[0,'A well with five First, Wellkeeper among them.'],[2,'Drain the well. Then drain it again when it has refilled.'],[7,'With two drainings remembered, the First drift toward whoever is near: they insist.'],[13,'From four drainings remembered, every further draining costs the well one First for good. It phases out and does not come back.'],[19,'Never the Wellkeeper while another could go.'],[22,'Each draining is forgotten after three days, and each one remembered makes offerings meaner. Bottle the cloud instead and none of this happens.']], cam:t => ({p:kf([[0,9,10,13],[28,-6,10,13]],t), t:V3(0,1.5,0)})}, build(){},
      upd(t,T,L){ pl.position.set(2.8,1,2.8); face(pl,0,0); pl.userData.walk(T,false);
        const drains = [2,6,10,14,18,22].filter(x => t > x).length, last = [2,6,10,14,18,22].filter(x => t > x).pop() || 0;
        well.userData.set(t < 2 ? 1 : t - last < .4 ? 0 : cl((t - last - .4)/3));
        bottle.visible = true; bottle.position.copy(hand(pl)); bottle.rotation.y = T; full.visible = false;
        const leave = [14.2, 18.2, 22.2]; // fourth, fifth and sixth drainings each cost one
        fs.forEach((x,i) => { const order = [4,1,3,2,0], k = order.indexOf(i), out = k < 3 && t > leave[k] + .6; x.visible = !out;
          let p = x.userData.home.clone(); if (drains >= 2) p.lerp(V3(2.8,.5,2.8), cl((t-6.5)/3)*.45);
          x.position.copy(p); face(x, drains >= 2 ? 2.8 : 0, drains >= 2 ? 2.8 : 0);
          const goingOut = k < 3 && t > leave[k] && t < leave[k] + .6; x.userData.play(goingOut ? 'phase_out' : drains >= 2 ? 'listen' : 'idle', goingOut ? t - leave[k] : T+i);
          showBurst(gone[i], x.position.clone().add(V3(0,2,0)), k < 3 ? (t - leave[k] - .4)/.8 : -1); });
        const pop = 5 - [14.8,18.8,22.8].filter(x => t > x).length;
        lab(L,0,'Void Well',0,2.6,-2); lab(L,1,`Drainings remembered: ${drains}`, 2.8,4.4,2.8);
        L[2].hud = true; L[2].hide = false; L[2].t = `At this well: ${pop} First · offerings ${drains ? '−' + (drains*.15).toFixed(2) : '±0'} generosity`;
      }}
  };
  const S = pickScene(s, defs, 'drain', 3); S.labels[2].hud = true; S.cam = {fov:48};
  const up = S.update; S.update = (T,dt) => { well.userData.tick(T); cloud.forEach(c => { c.position.x += c.userData.v*dt*.4; if (Math.hypot(c.position.x,c.position.z) > 5.5) c.position.x *= .6; }); up(T,dt); };
  return S;
};



// ---------- The void, death and respawn ----------




// ---------- Potions ----------
// An item model that never fails: a plain cube if the icon is missing.
const nwItem = (n, s=.05, col='#c9b8ff') => window.ICONPIX && window.ICONPIX(n) ? itemModel(n, s) : (() => { const g = new TH.Group(); bx(g,0,0,0,s*10,s*10,s*10,col); return g; })();
// A brewing stand: base, rod, three bottles on arms, the ingredient bowl on top. setCol(c) recolours the liquid.
function nwStand(g){
  const st = new TH.Group(); g.add(st);
  blk(st,'brewing_stand',0,1.2,0,{s:2.4});
  const liq = [], fl = []; const mat = new TH.MeshLambertMaterial({color:'#3f76e4'});
  [0, 2*PI/3, 4*PI/3].forEach(a => { const x = Math.cos(a)*.75, z = Math.sin(a)*.75;
    const b = new TH.Group(); b.position.set(x,.55,z); st.add(b);
    bx(b,0,.32,0,.5,.62,.5,'#cfe3ea',{op:.35}); bx(b,0,.75,0,.18,.22,.18,'#cfe3ea',{op:.5}); bx(b,0,.9,0,.2,.08,.2,'#8a5a34');
    const l = new TH.Mesh(BGx, mat); l.position.set(0,.26,0); l.scale.set(.42,.46,.42); b.add(l); liq.push(l); fl.push(b); });
  const bubbles = Array.from({length:9}, (_,i) => spr(st,'bubble',.12,'#ffffff',{f:i}));
  const fuel = bx(st,-.9,.3,.9,.3,.3,.3,'#f0b030',{glow:1});
  st.userData = {liq, bottles:fl, bubbles, fuel, setCol:c => mat.color.set(c), mat};
  return st;
}
const BGx = new TH.BoxGeometry(1,1,1);
const WATER = '#3f76e4';
SC.network_brew = () => {
  const s = new TH.Scene(); lights(s,.85,.85); s.background = skyBg('#241a30','#0c0910');
  const vb = new VB(); nwGround(vb,-6,6,-6,6,0,(x,z) => hn(x,z,3) > .8 ? 'oak_planks' : 'spruce_planks'); vb.build(s);
  const st = nwStand(s); st.position.set(0,.5,0); st.scale.setScalar(1.3);
  const arrows = Array.from({length:8}, (_,i) => { const a = nwItem('nw-arrow',.04); s.add(a); return a; });
  const chains = {
    phase:{name:'Dimensional Phase', start:[WATER,'Water Bottle'], steps:[['nw-wart','#4f6fd8','Awkward Potion'],['chorus','#b07ad0','Potion of Shifting: no effect of its own'],['void-tears','#3a1466','Potion of Dimensional Phase']],
      say:['Water bottles in, Nether Wart on top: Awkward Potion, as always.','Chorus Fruit makes the Potion of Shifting. It does nothing yet; it is the step between.','A bottle of void tears finishes it. Void tears can only be bottled in the End, so this potion is never a first way in.']},
    charge:{name:'Ascent’s charges', start:['#9fb4d8','Potion of Ascent · 1:30'], steps:[['nw-sugar','#b4c4e0','Half charge (Sugar) · 0:45'],['nw-glowstone','#8aa2d0','Double charge (Glowstone) · 3:00'],['amethyst','#7f9ac8','Triple charge (Amethyst Shard) · 4:30']], reset:true,
      say:['Sugar makes the half charge: the same launch, half as long in the air.','Glowstone, the double charge: twice as long.','An Amethyst Shard, the triple charge: three times. Charges stretch only how long Ascent lasts, never how high it lifts. Phase has no charges any more: you aim it at a star instead.']},
    anchor:{name:'Spatial Anchoring', start:['#4f6fd8','Awkward Potion'], steps:[['stabilised-chorus','#c79ae0','Shifting (Anchored)'],['void-tears','#4c3aa0','Dimensional Phase (Anchored)'],['breath','#7a3aa0','Dimensional Phase (Charged)'],['first-liquid','#1f8a7a','Potion of Spatial Anchoring']],
      say:['Start with Awkward. Stabilised Chorus Fruit, which grows only in a domain, makes Shifting (Anchored).','Void tears: Dimensional Phase (Anchored). The void.','Dragon’s Breath: Dimensional Phase (Charged). A dragon.','First Liquid, or Sealed First Liquid: Spatial Anchoring. The First. The recipe is the End’s history in four steps.']},
    ascent:{name:'Ascent', start:['#4f6fd8','Awkward Potion'], steps:[['phantom-membrane','#c8d8e0','Potion of Slow Falling (vanilla)'],['phantom-membrane','#9fb4d8','Potion of Ascent · 1:30'],['amethyst','#7f9ac8','Ascent, triple charge · 4:30'],['coral-dust','#5fd0c0','Ascent with Coral Dust · 6:00']],
      say:['One Phantom Membrane on Awkward is vanilla’s Slow Falling, unchanged.','A second membrane, on Slow Falling or long Slow Falling, gives the wings: Potion of Ascent, 90 seconds.','Charges stretch how long it lasts, not how high it goes: half 0:45, double 3:00, triple 4:30.','Coral Dust from a living domain stretches a triple-charged Ascent to four times: six minutes, the longest flight.']},
    drift:{name:'Drifting and Weight', start:['#22ff4c','Potion of Leaping (vanilla)'], steps:[['nw-shelf-crystal','#9fe3f0','Potion of Drifting · 3:00'],['nw-redstone','#8fd3e8','Long Drifting · 8:00'],['nw-spider-eye','#4e3f66','Long Potion of Weight · 8:00']],
      say:['Shelf Crystal on Leaping makes Drifting: a third less gravity, a higher jump and no fall damage. Glowstone instead gives Drifting II for 1:30.','Redstone makes it last eight minutes, as with vanilla potions.','A Fermented Spider Eye corrupts it into Weight: half again as much gravity, knockback resisted, a lower jump, and Levitation wearing off twice as fast. It keeps you on an island.']},
    forms:{name:'Splash, lingering, arrows', start:['#3a1466','Potion of Dimensional Phase'], steps:[['nw-gunpowder','#3a1466','Splash Potion of Dimensional Phase'],['breath','#3a1466','Lingering Potion of Dimensional Phase'],['nw-arrow','#3a1466','Arrows of Dimensional Phase ×8']],
      say:['Gunpowder makes a splash potion, as in vanilla.','Dragon’s Breath on the splash makes a lingering one.','A lingering potion in the middle of eight arrows at a crafting table makes eight tipped arrows. All three only ever move whoever threw or shot them: see “Only you”.']}
  };
  const defs = {};
  Object.entries(chains).forEach(([k,c]) => {
    const n = c.steps.length, dur = 2 + n*5 + 2;
    defs[k] = {name:c.name, build(){},
      film:{dur, steps:[[0,`Start: three of ${c.start[1]}.`], ...c.steps.map((x,i) => [1.5 + i*5, c.say[i]])], cam:t => ({p:kf([[0,5,6,7],[dur,-5,6.5,7]],t), t:V3(0,2.2,0)})},
      upd(t,T,L){
        const i = Math.floor((t - 1.5)/5), u = (t - 1.5) - i*5, cur = Math.min(n-1, i);
        let col = c.start[0], name = c.start[1];
        for (let j=0;j<n;j++){ const done = t > 1.5 + j*5 + 4; if (done){ col = c.steps[j][1]; name = c.steps[j][2]; } else if (c.reset){ break; } }
        if (c.reset && i >= 0 && i < n && u < 4) { col = c.start[0]; name = c.start[1]; }
        const brewing = i >= 0 && i < n && u > 1 && u < 4;
        const from = new TH.Color(i >= 0 && i < n && !c.reset ? (i ? c.steps[i-1][1] : c.start[0]) : c.reset ? c.start[0] : col), to = new TH.Color(i >= 0 && i < n ? c.steps[i][1] : col);
        st.userData.setCol(brewing ? '#' + from.clone().lerp(to, cl((u-1)/3)).getHexString() : col);
        if (!this.ing){ this.ing = c.steps.map(x => { const m = nwItem(x[0],.05); s.add(m); return m; }); }
        this.ing.forEach((m,j) => { m.visible = j === i && u < 4; if (!m.visible) return; m.position.set(0, u < 1 ? 5.2 - u*2.1 : 3.1 - (u-1)*.2, 0); m.rotation.y = T; m.scale.setScalar(u > 1 ? Math.max(.05, 1 - (u-1)/3) : 1); });
        st.userData.bubbles.forEach((b,j) => { const k = (T*1.2 + j/9) % 1, bt = st.userData.bottles[j%3]; b.visible = brewing; b.position.set(bt.position.x + Math.sin(j)*.1, .6 + k*.5, bt.position.z + Math.cos(j)*.1); });
        st.userData.fuel.material = M(brewing ? '#ffd050' : '#a07020', brewing ? {glow:1} : undefined);
        const showArrows = k === 'forms' && t > 1.5 + 2*5 + 3;
        arrows.forEach((a,j) => { a.visible = showArrows; const ang = j/8*PI*2 + T*.3; a.position.set(Math.cos(ang)*2.2, 2.4 + Math.sin(T*2 + j)*.1, Math.sin(ang)*2.2); a.rotation.set(0, -ang, PI/4); });
        lab(L,0,name,0,4.6,0); lab(L,1, brewing ? `Brewing: ${Math.round(cl((u-1)/3)*20)} of 20 seconds` : i >= 0 && i < n && u < 1 ? `Adding: ${c.steps[i][0].replace('nw-','').replace(/-/g,' ')}` : '', 2.6,1,1.6); L[1].hide = !(i >= 0 && i < n && u < 4);
        L[2].t = `Step ${Math.max(0, Math.min(n, i + (u >= 4 ? 1 : 0)))} of ${n}`;
      }};
  });
  const S = pickScene(s, defs, 'phase', 3); S.labels[2].hud = true; S.cam = {fov:46};
  const pk = S.pick; S.pick = k => { Object.values(defs).forEach(d => (d.ing || []).forEach(m => m.visible = false)); pk(k); };
  const up = S.update; S.update = (T,dt) => { up(T,dt); };
  return S;
};

// The dimension ladder: Phase divides or multiplies by eight; Spatial Anchoring keeps X and Z.
SC.network_shift = () => {
  const s = new TH.Scene(); lights(s,.85,.85); s.background = skyBg('#1a1430','#07060c');
  const LX = c => 4 + Math.log10(Math.max(1,c))*6;   // log scale: every ×8 is the same step
  const lv = [['Nether','netherrack',0],['Overworld',C.grass,9],['End',C.es,18]];
  lv.forEach(([n,c,y]) => { bx(s,22,y,0,40,.4,5,c); for (const v of [100,1000,10000,100000,1000000]) bx(s,LX(v),y+.3,2.2,.08,.2,.6,'#ffffff',{glow:1}); });
  const pl = person(); s.add(pl); pl.scale.setScalar(1.3);
  const pot = nwItem('potion-phase',.05), anc = nwItem('potion-anchoring',.05); s.add(pot, anc);
  const b1 = burst(s,'#b77dff'), b2 = burst(s,'#b77dff'), smoke = Array.from({length:8}, (_,i) => spr(s,'large_smoke',.6,'#c8c8d0',{f:i, op:.7}));
  const trail = new TH.Line(new TH.BufferGeometry().setFromPoints([V3(),V3()]), new TH.LineDashedMaterial({color:'#c9b8ff', dashSize:.4, gapSize:.3})); trail.frustumCulled = false; s.add(trail);
  // [time, level, coordinate, what happens]
  const K = [[0,1,1000],[3,2,8000],[8,1,1000],[12,0,125],[16,0,125],[20,1,1000],[24,2,8000],[28,2,200000],[31,1,25000],[34,2,200000],[37,1,200000]];
  const posAt = t => { let a = K[0], b = K[0]; for (let i=0;i<K.length;i++){ if (K[i][0] <= t) a = K[i]; if (K[i][0] > t){ b = K[i]; break; } b = K[i]; } return {a, b}; };
  const hud = {t:'', hud:true};
  const L = [{t:'Nether', p:V3(1,1.6,0)},{t:'Overworld', p:V3(1,10.6,0)},{t:'End', p:V3(1,19.6,0)},{t:'100',p:V3(LX(100),-.6,2.6)},{t:'1,000',p:V3(LX(1000),-.6,2.6)},{t:'10,000',p:V3(LX(10000),-.6,2.6)},{t:'100,000',p:V3(LX(100000),-.6,2.6)},{t:'1,000,000',p:V3(LX(1e6),-.6,2.6)}, hud];
  return {scene:s, cam:{fov:48}, labels:L,
    film:{dur:42, steps:[
      [0,'Distances drawn on a log scale, so every ×8 is the same step. You stand in the Overworld at X 1,000.'],
      [1.5,'Drink a Potion of Dimensional Phase: up one dimension, coordinates ×8. End, 8,000.'],
      [6,'Drink one sneaking: down one, ÷8. Back to Overworld 1,000.'],
      [10,'Sneaking again: down to the Nether at 125. You arrive on open floor, scanning down from Y 120.'],
      [14,'Down from the Nether there is nothing. The potion fizzles with smoke and a hiss, and is spent.'],
      [18,'Up, and up again: End 8,000.'],
      [24.3,'Up from the End fizzles too: nothing sits above it on the ladder.'],
      [26.7,'A Sealed First Liquid and a trip through the Lattice later, you are at End 200,000.'],
      [29,'Phase down from there lands at Overworld 25,000, an eighth of the way out.'],
      [32,'Phase back up: End 200,000 again.'],
      [35,'Now drink Spatial Anchoring, sneaking. It keeps X and Z: End 200,000 becomes Overworld 200,000. That is what the potion is for.']],
      cam(t){ const {a, b} = posAt(t), k = b === a ? 0 : ss(cl((t - b[0] + 1.2)/1.2)), x = lerp(LX(a[2]), LX(b[2]), k); return {p:V3(x*.5 + 9, 13, 31), t:V3(x*.5 + 11, 9, 0)}; }},
    update(T){
      const t = this.ft, {a, b} = posAt(t);
      const k = b === a ? 1 : ss(cl((t - b[0] + 1.2)/1.2));
      const fizzle = (t > 14 && t < 16.5) || (t > 24.5 && t < 26.6);
      const A = V3(LX(a[2]), lv[a[1]][2] + .2, 0), B = V3(LX(b[2]), lv[b[1]][2] + .2, 0);
      const moving = b !== a && t > b[0] - 1.2 && !(b[1] === a[1] && b[2] === a[2]);
      const P = moving ? A.clone().lerp(B, k).add(V3(0, Math.sin(k*PI)*2, 0)) : A;
      pl.position.copy(P); pl.rotation.y = PI/2; pl.userData.walk(T,false);
      const sneaking = moving && b[1] < a[1] || (t > 14 && t < 16.5); pl.scale.y = 1.3*(sneaking ? .88 : 1);
      const anchoring = t > 35.3; pot.visible = !anchoring && ((moving && k < .2) || fizzle); anc.visible = anchoring && t < 37; [pot, anc].forEach(m => { m.position.copy(hand(pl,.2,1.7,.3)); m.rotation.z = 1.2; });
      showBurst(b1, A.clone().add(V3(0,1.6,0)), moving ? k*1.2 : -1); showBurst(b2, B.clone().add(V3(0,1.6,0)), moving ? (k - .6)/.5 : -1);
      smoke.forEach((m,i) => { const f = ((t > 24 ? t - 24.6 : t - 14.4) - i*.07); m.visible = fizzle && f > 0 && f < 1.6; m.position.copy(P).add(V3(Math.sin(i*2.1)*.6, 2.2 + f*1.6, Math.cos(i*1.7)*.6)); m.material.opacity = .7*(1 - f/1.6); });
      const tp = trail.geometry.attributes.position.array; tp[0] = A.x; tp[1] = A.y + .2; tp[2] = 0; tp[3] = B.x; tp[4] = B.y + .2; tp[5] = 0; trail.geometry.attributes.position.needsUpdate = true; trail.computeLineDistances(); trail.visible = moving;
      hud.t = `${lv[a[1]][0]} X ${fmt(a[2])}` + (moving ? `  →  ${lv[b[1]][0]} X ${fmt(b[2])}` : fizzle ? '  ·  fizzled, potion spent' : '') + (t > 35.3 ? '  ·  Spatial Anchoring' : '');
    }};
};




// ================= The First's table (PR 309), a Peeled comes home (PR 284), a pilgrim (PR 282) =================
// A generosity meter: a bar from −1 to 1 with a marker, drawn as boxes. set(v) moves it.
function nwMeter(g, x, y, z){
  const m = new TH.Group(); m.position.set(x,y,z); g.add(m);
  bx(m,0,0,0,6,.25,.12,'#2a2238'); bx(m,0,0,.07,.06,.5,.04,'#e8e8f0');
  const fill = bx(m,0,0,.08,1,.2,.04,'#58e2c8',{glow:1});
  m.userData.set = v => { v = cl(v,-1,1); fill.scale.x = Math.max(.01, Math.abs(v)*3); fill.position.x = v*1.5; fill.material = M(v >= 0 ? '#58e2c8' : '#d05a5a',{glow:1}); };
  m.userData.set(0); return m;
}
// Horns, notes and music at a well, an Aberrant laid to rest, and a worn gate mended beside a well.
SC.network_table = () => {
  const s = new TH.Scene(); lights(s,.68,.8); atmos(s,{R:26, col:'#7cf0d8', seed:451, top:'#0e1a2a', bot:'#05060c'});
  const vb = new VB(); island(vb,0,0,0,12,(x,z,n,d) => vTop(d,n,.88),452); vb.build(s);
  const well = nwWell2(s);
  const fs = [['wellkeeper',-1.9,-2.9],['mourner',-4.4,1.6],['gatherer',2.8,-4.6],['mender',-3.6,-3.2]].map(([r,x,z]) => { const f = nwFirst(r); f.position.set(x,.5,z); f.userData.home = V3(x,.5,z); s.add(f); return f; });
  const pl = person(); s.add(pl);
  const meter = nwMeter(s, 0, 7.2, -3);
  const notes = Array.from({length:10}, () => spr(s,'note',.4,'#9be36a'));
  const rings = [0,1,2].map(() => nwRing(s,'#c8d8ff',1,.05));
  const playFirst = (t, T, act, t0, t1, face0) => fs.forEach((f,i) => { f.position.copy(f.userData.home); if (face0 && t > t0) face(f, face0.x, face0.z); else face(f, 0, 0); f.userData.play(t > t0 && t < t1 ? act : 'idle', t > t0 && t < t1 ? t - t0 : T + i); });
  const defs = {};
  const HORNS = [['Dream',.4],['Yearn',.35],['Sing',.3],['Feel',.25],['Ponder',.2],['Seek',.1],['Admire',-.15],['Call',-.3]];
  defs.horn = {name:'Goat horns', build(g){ this.h = itemModel('nw-horn',.06); g.add(this.h); },
    film:{dur:26, steps:[[0,'Blow a goat horn within 24 blocks of a well’s heart.'],[2,'Its First stop what they are doing, stand still and face the sound for three seconds.'],[6,'Each horn sways them differently. Dream pleases them most (+0.4), then Yearn and Sing.'],[12,'Call and Admire make them flicker back: they count against you.'],[17,'Only the last horn heard counts, for two minutes. Blowing more does not stack it.'],[21,'Like every sway, it only tilts the odds of the rarer answer. It never buys one.']],
      cam:t => ({p:kf([[0,13,11,17],[13,-7,11,18],[26,13,11,17]],t), t:V3(1,4,0)})},
    upd(t,T,L){ const d = defs.horn; pl.position.set(6,1,5); face(pl,0,0); pl.userData.walk(T,false);
      const hn_ = HORNS[t < 6 ? 0 : t < 12 ? Math.min(2, Math.floor((t-6)/2)) : 7];
      const blowing = (t > 1 && t < 2.5) || (t > 6 && t < 7) || (t > 8 && t < 9) || (t > 10 && t < 11) || (t > 12 && t < 13.5);
      d.h.position.copy(hand(pl,.2,1.75,.4)); d.h.rotation.set(0,T*.2,blowing ? -.8 : -.2);
      rings.forEach((r,i) => showRing(r, V3(6,1.8,5), blowing ? ((T*.9 + i/3) % 1) : 0, 7));
      const flick = t > 12.5 && t < 15;
      fs.forEach((f,i) => { f.position.copy(f.userData.home); if (flick) f.position.add(f.userData.home.clone().setY(0).normalize().multiplyScalar(1.5)); face(f, t > 1.5 ? 6 : 0, t > 1.5 ? 5 : 0); f.userData.play(flick ? 'flicker' : t > 1.5 && t < 4.5 ? 'listen' : 'idle', flick ? t - 12.5 : t > 1.5 && t < 4.5 ? t - 1.5 : T + i); });
      meter.userData.set(t < 1.5 ? 0 : hn_[1]); well.userData.tick(T);
      lab(L,0,`${hn_[0]} Goat Horn: ${hn_[1] > 0 ? '+' : ''}${hn_[1]}`, 0, 8.3, -3); lab(L,1,'Generosity at this well, −1 to +1', 0, 6.4, -3); lab(L,2,'Facing the sound', fs[1].position.clone().add(V3(0,4.6,0))); L[2].hide = !(t > 1.5 && t < 5);
    }};
  defs.notes = {name:'Note blocks', build(g){ const v = new VB(); v.add(5,1,4,'note_block'); v.build(g); }},
  defs.notes.film = {dur:24, steps:[[0,'Play a note block near the well. The First hear it note by note.'],[3,'F♯ is their note: the note block’s lowest note and its fifth (C♯) count fully, +0.04 each.'],[9,'Fourths and thirds count half.'],[13,'A semitone or the tritone against F♯ (C) counts against them.'],[17,'Notes build up to +0.3 at most and are forgotten a minute after the last one.']],
    cam:t => ({p:kf([[0,13,10,17],[24,-5,10,18]],t), t:V3(2,4,1)})};
  defs.notes.upd = (t,T,L) => { pl.position.set(6.5,1,5.8); face(pl,5,4); pl.userData.walk(T,false); well.userData.tick(T);
    const seq = [[1,'F♯',.04],[3.5,'F♯',.04],[5,'C♯',.04],[6.5,'C♯',.04],[9.5,'B (a fourth)',.02],[11,'A♯ (a third)',.02],[13.5,'C (the tritone)',-.04],[15,'G (a semitone)',-.04],[17.5,'F♯',.04],[18.5,'C♯',.04]];
    let v = 0, last = null; seq.forEach(([at,n,dv]) => { if (t > at){ v = Math.min(.3, Math.max(-.3, v + dv)); last = [n,dv]; } });
    notes.forEach((m,i) => { const at = seq[i][0], k = cl((t - at)/1.6); m.visible = k > 0 && k < 1; m.position.set(5 + Math.sin(i)*.3, 2 + k*3, 4); m.material.color.set(seq[i][2] > 0 ? '#9be36a' : '#e05a5a'); });
    playFirst(t, T, 'listen', .8, 4, V3(5,0,4));
    meter.userData.set(v*3); lab(L,0, last ? `${last[0]}: ${last[1] > 0 ? '+' : ''}${last[1]} · total ${v >= 0 ? '+' : ''}${v.toFixed(2)} (shown ×3)` : 'Note block', 0, 8.3, -3); lab(L,1,'Note block', 5, 2.4, 4); L[2].hide = true;
  };
  defs.jukebox = {name:'A jukebox', build(g){ const v = new VB(); v.add(5,1,4,'jukebox'); v.build(g); this.disc = itemModel('music-disc',.05); g.add(this.disc); },
    film:{dur:20, steps:[[0,'A jukebox playing within 24 blocks warms the First while it plays: +0.2.'],[6,'The mod’s own disc, Lattice, a song of their own sky, warms them twice as much: +0.4.'],[13,'They stand and face it when it starts. The warmth lingers five seconds after the last note.']],
      cam:t => ({p:kf([[0,13,10,17],[20,-5,10,18]],t), t:V3(2,4,1)})},
    upd(t,T,L){ const d = defs.jukebox; pl.position.set(7,1,6.5); face(pl,5,4); pl.userData.walk(T,false); well.userData.tick(T);
      d.disc.position.set(5, t < .8 || (t > 5.6 && t < 6.4) ? 3 : 1.65, 4); d.disc.rotation.set(-PI/2, 0, T*3);
      notes.forEach((m,i) => { const k = ((T*.5 + i/10) % 1); m.visible = t > 1 && t < 18.5; m.position.set(5 + Math.sin(i*2.3 + k*3)*1.2, 2 + k*4, 4 + Math.cos(i*1.7)*1.2); m.material.color.set(t > 6 ? '#b98cff' : '#9be36a'); });
      playFirst(t, T, 'listen', t < 6 ? 1 : 6.5, t < 6 ? 4 : 9.5, V3(5,0,4));
      const v = t < 1 ? 0 : t < 6 ? .2 : t < 18.5 ? .4 : t < 23.5 ? .4 : 0; meter.userData.set(v);
      lab(L,0, t < 6 ? 'Any disc: +0.2 while it plays' : 'Lattice: +0.4 while it plays', 0, 8.3, -3); lab(L,1,'Jukebox', 5, 2.6, 4); L[2].hide = true;
    }};
  defs.aberrant = {name:'An Aberrant laid to rest', build(g){ this.ab = endermanModel('#2a1238','#ff3a5a',{h:.95}); g.add(this.ab); this.shard = itemModel('echo-shard',.05); g.add(this.shard); this.b = burst(g,'#d05aff'); },
    film:{dur:24, steps:[[0,'An Aberrant Enderman, one of their own the domain took back, comes near the well.'],[4,'Kill it within 32 blocks of one of the First who can see it.'],[8,'They bow toward where it fell. The Mourner bows longest.'],[12,'Half the time it leaves an Echo Shard, what a First leaves when it fades.'],[16,'Every well whose First saw it is kinder for a whole day: +0.4.']],
      cam:t => ({p:kf([[0,16,10,16],[12,6,9,18],[24,14,10,16]],t), t:V3(4,3,2)})},
    upd(t,T,L){ const d = defs.aberrant; well.userData.tick(T);
      const ap = kf([[0,13,.5,8],[4,9,.5,5],[7,8,.5,4.6]],t); d.ab.position.copy(ap); face(d.ab, 0, 0); d.ab.userData.anim(T); d.ab.visible = t < 7.2; d.ab.rotation.z = t > 6.6 ? -(t-6.6)*2 : 0;
      pl.position.copy(kf([[0,14,1,1],[4,11.5,1,2.4],[24,11.5,1,2.4]],t)); face(pl, ap.x, ap.z); pl.userData.walk(T, t < 4);
      showBurst(d.b, V3(8,1.4,4.6), (t-7)/.8);
      d.shard.visible = t > 12; d.shard.position.set(8, .9 + Math.sin(T*2)*.1, 4.6); d.shard.rotation.y = T;
      fs.forEach((f,i) => { f.position.copy(f.userData.home); face(f, 8, 4.6); const bow = t > 8 && t < (i === 1 ? 16 : 12); f.userData.play(bow ? 'mourn' : 'idle', bow ? t - 8 : T + i); });
      meter.userData.set(t > 16 ? .4 : 0);
      lab(L,0, t > 16 ? 'Kinder for a day: +0.4' : 'Aberrant Enderman', t > 16 ? V3(0,8.3,-3) : ap.clone().add(V3(0,3.6,0))); L[0].hide = t > 7.2 && t < 16;
      lab(L,1,'Echo Shard (50%)', 8, 2, 4.6); L[1].hide = t < 12; lab(L,2,'The Mourner bows longest', fs[1].position.clone().add(V3(0,4.6,0))); L[2].hide = !(t > 8 && t < 16);
    }};
  defs.mend = {name:'A gate mended by a well', build(g){ this.gate = nwGate({seed:31}); this.gate.position.set(7,1.3,-3); this.gate.rotation.y = -.6; g.add(this.gate); this.souls = Array.from({length:6}, (_,i) => spr(g,'sculk_soul',.45,'#ffffff',{f:i, add:1, op:.9})); this.b = burst(g,'#58e2c8'); },
    film:{dur:26, steps:[[0,'Place a worn Rift Gate half within 12 blocks of a well’s heart. This one has moved five times: cracked, stage two.'],[4,'While the well is heard (not gone quiet, not emptied by a shriek) and its First are about, they mend it.'],[7,'One move of wear comes off every five minutes, with sculk souls and a soft bloom.'],[14,'With a Mender at the well it is every two and a half minutes. No First Liquid is spent.'],[20,'It stops at a whole gate. Carry a worn Tether to a friendly well and leave it there a while.']],
      cam:t => ({p:kf([[0,15,8,8],[26,11,9,13]],t), t:V3(3,2,-2)})},
    upd(t,T,L){ const d = defs.mend; well.userData.tick(T); d.gate.userData.tick(T);
      const steps = [7,10.5,14,16.5,19], moves = 5 - steps.filter(x => t > x).length, stage = moves >= 6 ? 3 : moves >= 4 ? 2 : moves >= 2 ? 1 : 0;
      d.gate.userData.set({stage});
      const last = steps.filter(x => t > x).pop() || -9, k = cl((t - last)/1.4);
      d.souls.forEach((m,i) => { m.visible = k > 0 && k < 1; m.position.set(7 + Math.cos(i)*.5, 1.3 + k*2.4, -3 + Math.sin(i)*.5); }); showBurst(d.b, V3(7,1.3,-3), k);
      pl.position.set(9,1,2); face(pl,7,-3); pl.userData.walk(T,false);
      fs.forEach((f,i) => { f.position.copy(f.userData.home); face(f, i === 3 ? 7 : 0, i === 3 ? -3 : 0); f.userData.play(i === 3 ? 'idle_mender_lens' : 'idle', T + i); });
      meter.visible = false;
      lab(L,0,`Moves: ${moves} · ${['whole','lightly cracked','cracked','badly cracked'][stage]}`, 7, 3.6, -3); lab(L,1, t < 14 ? 'Every 5 minutes (the book is faster)' : 'With a Mender: every 2.5 minutes', 0, 6.4, -3); L[2].hide = true;
    }};
  const S = pickScene(s, defs, 'horn', 3); S.cam = {fov:48};
  const pk = S.pick; S.pick = k => { meter.visible = k !== 'mend'; notes.forEach(m => m.visible = false); rings.forEach(r => r.visible = false); pk(k); };
  return S;
};

// A Peeled led into a Void Well, and a First stepping out.
SC.network_peeled = () => {
  const s = new TH.Scene(); lights(s,.7,.8); atmos(s,{R:28, col:'#7cf0d8', seed:461, top:'#0e1a2a', bot:'#05060c'});
  const vb = new VB(); island(vb,0,0,0,13,(x,z,n,d) => vTop(d,n,.88),462); vb.build(s);
  const well = nwWell2(s), glow = bx(s,0,.6,0,3.2,.3,3.2,'#7ff7e6',{glow:1,op:.0,add:1}); glow.material = glow.material.clone(); glow.material.transparent = true;
  const pe = nwMob('peeled', () => { const m = endermanModel('#3a3044','#d8d0ff',{h:.9}); return m; }); s.add(pe);
  const nf = nwFirst('gatherer'); s.add(nf);
  const fs = [['wellkeeper',-2.4,-2.6],[null,-4.2,1.6],['mender',2.6,-4.2],['wayfinder',-3.6,-3.6]].map(([r,x,z]) => { const f = nwFirst(r); f.position.set(x,.5,z); f.userData.home = V3(x,.5,z); s.add(f); return f; });
  const more = [['gatherer',4.2,1.2],['mourner',1.2,4.6],['elder',-1.4,4.4],[null,4.6,-1.6]].map(([r,x,z]) => { const f = nwFirst(r); f.position.set(x,.5,z); face(f,0,0); s.add(f); return f; });
  const pl = person(); s.add(pl); const lead = nwLead(s);
  const b1 = burst(s,'#7ff7e6'), b2 = burst(s,'#7ff7e6'), bt = Array.from({length:6}, () => itemModel('first-liquid',.04)); bt.forEach(m => s.add(m));
  const hud = {t:'', hud:true};
  const pP = t => t < 9 ? kf([[0,12,.5,9],[9,2.6,.5,2.2]],t) : t < 10.5 ? kf([[9,2.6,.5,2.2],[10.5,0,-.6,0]],t) : t < 20 ? V3(0,-3,0) : t < 27 ? kf([[20,11,.5,9],[27,2.6,.5,2.2]],t) : t < 28.5 ? kf([[27,2.6,.5,2.2],[28.5,0,-.6,0]],t) : V3(0,-3,0);
  return {scene:s, cam:{fov:50}, labels:[{t:'Peeled, on a lead', p:V3()},{t:'', p:V3()},{t:'', p:V3()}, hud],
    film:{dur:36, steps:[
      [0,'A Peeled is an Enderman unwinding back toward what it was. Lead one on a lead to a Void Well.'],
      [8,'Within three blocks it steps in. The First gather and turn to watch.'],
      [10.5,'The well supercharges: for five minutes it gives six bottles of First Liquid without emptying.'],
      [12.5,'Two seconds after the Peeled went in, a First rises out of the well: full grown, nothing young about it.'],
      [15,'It takes the well’s next role, never Elder, and joins for good: counted, kept, never despawned.'],
      [20,'A well starts with two to five First and holds eight at most. Here is one with eight.'],
      [27,'The Peeled still steps in and the well still supercharges, but nothing steps out.'],
      [32,'An empty or quiet well takes no Peeled at all. A Custodian, after its city decays, walks out as one.']],
      cam(t){ return t < 20 ? {p:kf([[0,14,9,16],[9,10,8,13],[13,8,7,12],[20,10,8,13]],t), t:kf([[0,6,1.5,5],[9,1,1.5,1],[20,0,2,0]],t)} : {p:kf([[20,15,9,15],[28,7,6,9],[36,10,8,12]],t), t:kf([[20,6,1.5,5],[28,0,1.5,0]],t)}; }},
    update(T){
      const t = this.ft, p = pP(t); well.userData.tick(T);
      pe.position.copy(p); face(pe, 0, 0); pe.visible = !((t > 10.5 && t < 20) || t > 28.5);
      pe.userData.play((t > 8.6 && t < 10.5) || (t > 26.6 && t < 28.5) ? 'step_in' : 'led', (t > 8.6 && t < 10.5) ? t - 8.6 : (t > 26.6 && t < 28.5) ? t - 26.6 : T);
      const pp = t < 9 ? p.clone().add(V3(2.4,.5,1.8)) : t < 20 ? V3(5,1,4) : t < 27 ? p.clone().add(V3(2.4,.5,1.8)) : V3(5,1,4);
      pl.position.copy(pp); face(pl, p.x, p.z); pl.userData.walk(T, (t < 9) || (t > 20 && t < 27));
      lead.visible = (t < 9.5) || (t > 20 && t < 27.5); lead.userData.set(hand(pl), p.clone().add(V3(0,2.2,0)));
      const sc = (t > 10.5 && t < 20) || t > 28.5; glow.material.opacity = sc ? .35 + .15*Math.sin(T*3) : 0;
      showBurst(b1, V3(0,1,0), (t-10.4)/.9); showBurst(b2, V3(0,1.5,0), (t-12.4)/.9);
      const up = t > 12.5 && t < 20; nf.visible = up;
      if (up){ const k = cl((t-12.5)/1.5); nf.position.set(lerp(0,3.4,cl((t-15)/2)), lerp(-2.5,.5,k), lerp(0,2.8,cl((t-15)/2))); face(nf, 5, 4); nf.userData.play(t < 14 ? 'phase_in' : t < 15 ? 'idle' : t < 17 ? 'stretch_walk' : 'idle', t < 14 ? t - 12.5 : t - 15); }
      more.forEach((f,i) => { f.visible = t > 20; f.userData.play('idle', T + i); });
      fs.forEach((f,i) => { f.position.copy(f.userData.home); face(f, 0, 0); f.userData.play(sc || (t > 8 && t < 10.5) || (t > 26 && t < 28.5) ? 'consider' : 'idle', T + i); });
      bt.forEach((m,i) => { m.visible = sc && t < 20 && t > 11 + i*.4; m.position.set(Math.cos(i*1.05)*1.3, 1.4 + Math.sin(T*2 + i)*.15, Math.sin(i*1.05)*1.3); m.rotation.y = T; });
      const L = this.labels; L[0].p.copy(p).add(V3(0,3.8,0)); L[0].hide = !pe.visible || t > 8.5 && t < 20;
      lab(L,1,'Supercharged: six bottles without emptying', 0, 4.4, 0); L[1].hide = !sc;
      lab(L,2,'A new First: the next role, never Elder', nf.position.clone().add(V3(0,4.8,0))); L[2].hide = !(up && t > 14);
      hud.t = t < 20 ? `At this well: ${t > 15 ? 5 : 4} First (ceiling 8)` : `At this well: 8 First (ceiling 8)${t > 28.5 ? ' · nothing steps out' : ''}`;
    }};
};

// A First visiting the Overworld at night.
SC.network_pilgrim = () => {
  const s = new TH.Scene(), bg = new TH.Color('#03050f'); s.background = bg; lights(s,.6,.55); s.fog = new TH.Fog('#03050f', 50, 120); const moonL = new TH.DirectionalLight('#aab8ff', .5); moonL.position.set(-30,40,20); s.add(moonL);
  const vb = new VB(), r = rng(471);
  for (let x=-26;x<=26;x++) for (let z=-26;z<=26;z++){ if (Math.hypot(x,z) > 26) continue; vb.add(x,-1,z, hn(x,z,1) > .93 ? 'moss_block' : C.grass); vb.add(x,-2,z,C.dirt); }
  for (let i=0;i<10;i++){ const a = r()*PI*2, d = 12 + r()*12, x = Math.round(Math.cos(a)*d), z = Math.round(Math.sin(a)*d); if (x > 2 && z > -6 && z < 6) continue; for (let y=0;y<4;y++) vb.add(x,y,z,'oak_log'); for (let dx=-1;dx<=1;dx++) for (let dz=-1;dz<=1;dz++) for (let y=4;y<=5;y++) vb.add(x+dx,y,z+dz,'azalea_leaves'); }
  // an Ender Relay on a little stone base, and a patch of sculk by it
  vb.add(-6,0,-4,'cobblestone'); vb.build(s);
  const relay = blk(s,'ender_relay',-6,1,-4);
  const sculk = [[-4,-2],[-5,-3],[-4,-3],[-3,-2]].map(([x,z]) => bx(s,x,-1,z,1.01,1.01,1.01,C.sculk));
  const sensor = blk(s,'sculk_sensor',-2,0,-1); const sTop = bx(s,-2,.25,-1,.6,.3,.6,'#1a6a70',{glow:1, op:.6}); sTop.material = sTop.material.clone();
  const sp = new Float32Array(1500*3); for (let i=0;i<1500;i++){ const th = r()*PI*2, ph = Math.acos(r()*.98); sp[i*3] = Math.sin(ph)*Math.cos(th)*300; sp[i*3+1] = Math.cos(ph)*300; sp[i*3+2] = Math.sin(ph)*Math.sin(th)*300; }
  const sg = new TH.BufferGeometry(); sg.setAttribute('position', new TH.BufferAttribute(sp,3)); const stars = new TH.Points(sg, new TH.PointsMaterial({color:'#c8ccff', size:1.3, sizeAttenuation:false, fog:false, transparent:true})); s.add(stars);
  const sun = bx(s,120,-10,-60,16,16,2,'#ffd27a',{glow:1}); sun.lookAt(0,0,0); sun.visible = false;
  const f = nwFirst(); s.add(f);
  const fadeTo = a => f.traverse(o => { if (o.isMesh && o.material){ if (!o.userData.own){ o.material = o.material.clone(); o.userData.own = 1; } o.material.transparent = true; o.material.opacity = a; } });
  const pl = person(); s.add(pl); const z = endermanModel('#3f7a3f','#1a1a1a',{h:.4}); s.add(z);
  const trinket = itemModel('nw-trinket',.05), gift = itemModel('diamond',.05), shard = itemModel('echo-shard',.05); s.add(trinket, gift, shard);
  const b = burst(s,'#58e2c8'), patch = Array.from({length:8}, (_,i) => bx(s,0,-1,0,1.02,1.02,1.02,C.sculk));
  const defs = {};
  const FP = t => t < 3 ? V3(14,-3,6) : t < 4.5 ? kf([[3,14,-2.5,6],[4.5,14,.5,6]],t) : kf([[4.5,14,.5,6],[13,1,.5,1],[17.5,1,.5,1],[22,-3.5,.5,-2.4]],t);
  defs.visit = {name:'A night visit', build(){},
    film:{dur:26, steps:[[0,'At night, near an Ancient City, a lit Threshold Stronghold portal or an Ender Relay, one roll every five minutes: a 4% chance.'],[3,'A lone First comes up 16 to 32 blocks away. Never two near one player.'],[7,'It walks slowly, at about six tenths of a First’s pace, toward the nearest sculk or the place it came to.'],[13,'Now and then it stops and stands looking up at the sky.'],[18,'Mobs take no notice of it, and its steps wake no sculk sensor.'],[22,'It has a faint sculk tint and no role. No well counts it.']],
      cam:t => { const q = FP(Math.max(3.2, t)); return {p:q.clone().add(V3(7,5,9)), t:q.clone().add(V3(-1,2.4,0))}; }},
    upd(t,T,L){ const fp = FP(t);
      f.position.copy(fp); f.visible = t > 3; const gaze = t > 13 && t < 17.5; face(f, gaze ? fp.x - 1 : -4, gaze ? fp.z : -2.5);
      f.userData.play(t < 4.5 ? 'phase_in' : gaze ? 'idle_glance' : t < 22 ? 'stretch_walk' : 'idle', t < 4.5 ? t - 3 : gaze ? t - 13 : T); f.rotation.x = 0;
      pl.position.set(6,1,10); face(pl, fp.x, fp.z); pl.userData.walk(T,false);
      z.visible = true; z.position.copy(kf([[0,-14,.5,10],[26,10,.5,-14]],t)); z.rotation.y = 2.4; z.userData.anim(T);
      sTop.material.color.set('#1a6a70');
      lab(L,0,'A First, far from its well', fp.clone().add(V3(0,4.8,0))); L[0].hide = t < 4; lab(L,1,'Sculk sensor: silent', -2, 1.6, -1); L[1].hide = t < 17; lab(L,2,'Zombie: takes no notice', z.position.clone().add(V3(0,3,0))); L[2].hide = t < 17;
      lab(L,3,'Ender Relay', -6, 2.6, -4); L[3].hide = false;
    }};
  defs.trinket = {name:'A First Trinket', build(){},
    film:{dur:18, steps:[[0,'Hand it a First Trinket.'],[3,'It takes it and gives a gift: a Diamond, Emeralds, Ender Pearls, a Golden Apple, a Sealed First Liquid and the like.'],[9,'Once. Offer it another trinket and it does not take it.']],
      cam:t => ({p:kf([[0,5,4,-5],[18,6,5,-1]],t), t:V3(-1.5,2.2,0)})},
    upd(t,T,L){ f.visible = true; f.position.set(-3,.5,-2); face(f, 0, 2); f.userData.play(t > 2 && t < 5 ? 'offering' : 'idle', t > 2 && t < 5 ? t - 2 : T);
      pl.position.set(0,1,2); face(pl,-3,-2); pl.userData.walk(T,false); z.visible = false;
      trinket.visible = t < 3 || (t > 9 && t < 14); trinket.position.copy(t < 3 ? hand(pl).lerp(V3(-2.2,2.6,-1.4), cl((t-1.5)/1.5)) : hand(pl)); trinket.rotation.y = T;
      gift.visible = t > 4.5; gift.position.copy(V3(-2.2,2.6,-1.4).lerp(hand(pl), cl((t-4.5)/1.5))); gift.rotation.y = T;
      lab(L,0, t < 9 ? 'One gift' : 'Not again', -3, 5, -2); lab(L,1,'Diamond', gift.position.clone().add(V3(0,.7,0))); L[1].hide = !gift.visible; L[2].hide = L[3].hide = true;
    }};
  defs.dawn = {name:'Fading at dawn', build(){},
    film:{dur:20, steps:[[0,'It stays a day at most. If the sun rises while it stands under the open sky, it fades.'],[4,'A slow dissolve, about five seconds.'],[10,'It leaves one Echo Shard where it stood, and a little sculk round it: some of the ground within two blocks.'],[15,'So an Ancient City’s surface gathers sculk and shards over many nights.']],
      cam:t => ({p:kf([[0,7,4,8],[20,-3,5,9]],t), t:V3(-2,1.5,-1)})},
    upd(t,T,L){ z.visible = false; pl.position.set(4,1,-3); face(pl,-2,-1); pl.userData.walk(T,false);
      const day = cl((t-1)/6); bg.set('#03050f').lerp(new TH.Color('#e8a070'), day*.65); s.fog.color.copy(bg); stars.material.opacity = 1 - day; sun.visible = true; sun.position.set(120, -10 + day*40, -60);
      const fade = cl((t-4)/5); f.visible = fade < 1; f.position.set(-2,.5,-1); f.scale.setScalar(1); f.userData.play('idle_glance', T);
      fadeTo(1 - fade);
      showBurst(b, V3(-2,1.5,-1), (t-8.6)/1);
      shard.visible = t > 9; shard.position.set(-2, .9 + Math.sin(T*2)*.1, -1); shard.rotation.y = T;
      const cells = [[0,0],[1,0],[-1,1],[0,-1],[2,1],[-2,0],[1,-2],[-1,-1]]; patch.forEach((m,i) => { m.visible = t > 9.5 + i*.2; m.position.set(-2 + cells[i][0], -1, -1 + cells[i][1]); });
      lab(L,0, t < 9 ? 'Fading at sunrise' : 'One Echo Shard and a little sculk', -2, 4.6, -1); L[1].hide = L[2].hide = L[3].hide = true;
    }};
  defs.hurt = {name:'Hurt', build(){},
    film:{dur:14, steps:[[0,'Hit it and it does not fight back.'],[2,'It simply blinks away, and leaves nothing: no shard, no sculk.'],[8,'The only way to have what it leaves is to let it go home with the sunrise.']],
      cam:t => ({p:kf([[0,7,4,8],[14,0,4,9]],t), t:V3(-2,1.5,-1)})},
    upd(t,T,L){ z.visible = false; bg.set('#03050f'); s.fog.color.copy(bg); stars.material.opacity = 1; sun.visible = false;
      fadeTo(1);
      pl.position.copy(kf([[0,2,1,3],[1.4,-.6,1,.2]],t)); face(pl,-2,-1); pl.userData.walk(T, t < 1.4); pl.rotation.z = 0;
      f.visible = t < 2.2; f.position.set(-2,.5,-1); f.userData.play(t > 1.6 ? 'phase_out' : 'idle', t > 1.6 ? t - 1.6 : T);
      showBurst(b, V3(-2,1.6,-1), (t-2.1)/.6); patch.forEach(m => m.visible = false); shard.visible = false;
      lab(L,0, t < 2.2 ? 'Struck' : 'Gone: nothing left', -2, 4.6, -1); L[1].hide = L[2].hide = L[3].hide = true;
    }};
  const S = pickScene(s, defs, 'visit', 4); S.cam = {fov:50};
  const pk = S.pick; S.pick = k => { bg.set('#03050f'); s.fog.color.copy(bg); stars.material.opacity = 1; sun.visible = false; fadeTo(1); trinket.visible = gift.visible = shard.visible = false; patch.forEach(m => m.visible = false); pk(k); };
  return S;
};

}
