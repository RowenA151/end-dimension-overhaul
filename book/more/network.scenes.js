// Scenes for the network area (Rift Gates and the sky, the First and the Lattice, the void, potions):
// WK.SC.network_* = () => ({scene, labels, cam, update, film, picks, ...}) using the kit in window.WK.
{
const W = window.WK;
const {TH, C, rng, hn, M, bx, VB, island, lights, V3, SC, blk, tiledBox, isBlk, btex, ss, kf, person, burst, showBurst, clock, skyBg, atmos, beamBetween, beamMesh, itemModel, pickScene, lab, firstModel, moteModel, wellHeartModel, tearModel, drifterModel, mitesModel, endermanModel, cloudBoxes, chorusPlant} = W;
const RM = W.RM;
const PI = Math.PI;
const cl = (x, a=0, b=1) => Math.max(a, Math.min(b, x));
const lerp = (a, b, u) => a + (b - a)*u;
const fmt = n => Math.round(n).toLocaleString('en-GB');

// ---------- shared pieces ----------
// The mod's void tears fluid (its own texture, tinted the sea's near-black violet as the game tints it), one tile a block.
function tearTex(rep=1){ const t = btex('m:void_tears_content', true).clone(); t.needsUpdate = true; t.repeat.set(rep, rep); return t; }
const TEARS = '#3a1462';
// The void-tear sea: the void tears fluid, slowly moving.
function nwSea(g, y, size=220, rep=10, seed=5){
  const t = tearTex(size);
  const m = new TH.Mesh(new TH.PlaneGeometry(size,size), new TH.MeshBasicMaterial({map:t, color:TEARS})); m.rotation.x = -PI/2; m.position.y = y; g.add(m);
  m.userData.tick = T => t.offset.set(T*.4, T*.2);
  return m;
}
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
// A First village well: the mod's 3×3 Void Well in a polished void slate rim, flush with the ground (top y .5 at the
// default y), with the Well Heart floating in it. The island under it must leave its 5×5 top open (see vTop).
function nwWell(g, x=0, y=.6, z=0){
  const w = new TH.Group(), vb = new VB(); w.position.set(x, y - .6, z); g.add(w);
  for (let i=-2;i<=2;i++) for (let k=-2;k<=2;k++) vb.add(i,0,k, Math.max(Math.abs(i),Math.abs(k)) === 2 ? 'polished_void_slate' : 'void_well');
  vb.build(w); const h = blk(w,'well_heart',0,.35,0,{s:.55});
  w.userData.anim = t => { const q = .9 + Math.sin(t*2)*.12; h.scale.setScalar(.55*q); h.rotation.y = t*.5; };
  return w;
}
// A First village's ground round its well: open where the well goes, a polished void slate apron, sculk in patches.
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
// Shortest tree over points (Prim's): for each point the index it joins, -1 for the first.
function mst(pts){ const n = pts.length, inT = [true], par = [-1], best = [], bi = []; for (let i=1;i<n;i++){ inT[i] = false; best[i] = pts[i].distanceTo(pts[0]); bi[i] = 0; par[i] = -1; }
  for (let k=1;k<n;k++){ let j = -1; for (let i=1;i<n;i++) if (!inT[i] && (j < 0 || best[i] < best[j])) j = i; inT[j] = true; par[j] = bi[j]; for (let i=1;i<n;i++) if (!inT[i]){ const d = pts[i].distanceTo(pts[j]); if (d < best[i]){ best[i] = d; bi[i] = j; } } }
  return par; }
// A sky constellation as the mod draws one: 4-7 stars from a seed, the lead star at the centre, joined by the shortest tree.
// dir: unit direction; deg: radius in degrees; R: sphere radius. Returns a group placed on the sphere, facing the centre.
function nwFigure(dir, seed, deg, col, o={}){
  const r = rng(seed), n = o.n || (4 + Math.floor(r()*4)), pts = [V3(0,0,0)], sz = [1];
  for (let i=1;i<n;i++){ let best = null, bd = -1; for (let k=0;k<6;k++){ const a = r()*PI*2, d = .35 + Math.sqrt(r())*.65, p = V3(Math.cos(a)*d, Math.sin(a)*d, 0); const m = Math.min(...pts.map(q => q.distanceTo(p))); if (m > bd){ bd = m; best = p; } } pts.push(best); sz.push(.35 + r()*.45); }
  const R = o.R || 260, rad = Math.tan(deg*PI/180)*R, g = new TH.Group();
  const par = mst(pts), seg = [];
  pts.forEach((p,i) => { if (par[i] >= 0) seg.push(V3(p.x*rad,p.y*rad,0), V3(pts[par[i]].x*rad,pts[par[i]].y*rad,0)); });
  const lm = new TH.LineBasicMaterial({color:col, transparent:true, opacity:o.lines ?? .35, depthWrite:false, fog:false});
  const lines = new TH.LineSegments(new TH.BufferGeometry().setFromPoints(seg), lm); g.add(lines);
  const stars = pts.map((p,i) => { const s = (o.size || 1.4)*sz[i]*(R/260); const m = new TH.Mesh(new TH.CircleGeometry(s, 12), new TH.MeshBasicMaterial({color:i ? (o.col2 || col) : col, transparent:true, opacity:1, depthWrite:false, fog:false})); m.position.set(p.x*rad, p.y*rad, .1); g.add(m);
    const h = new TH.Mesh(new TH.CircleGeometry(s*2.6, 12), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:.16, blending:TH.AdditiveBlending, depthWrite:false, fog:false})); h.position.copy(m.position); g.add(h); return m; });
  g.position.copy(dir.clone().normalize().multiplyScalar(R)); g.lookAt(0,0,0);
  g.userData = Object.assign(g.userData, {stars, lines, lm, rad, deg, dir:dir.clone().normalize(), col});
  g.userData.color = c => { lm.color.set(c); g.children.forEach(ch => { if (ch.isMesh) ch.material.color.set(c); }); };
  g.userData.alpha = a => { lm.opacity = (o.lines ?? .35)*a; stars.forEach(s => s.material.opacity = a); g.children.forEach(c => { if (c.material && c.material.blending === TH.AdditiveBlending) c.material.opacity = .16*a; }); g.visible = a > .01; };
  return g;
}
// Direction on the sky from azimuth (radians, 0 = north, clockwise) and elevation (radians).
const skyDir = (az, el) => V3(Math.cos(el)*Math.sin(az), Math.sin(el), -Math.cos(el)*Math.cos(az));
// Overworld night: grass disc, a few trees, a star dome and a moon.
function nwNight(s, seed=31, R=30){
  s.background = skyBg('#03050f','#141b3a'); lights(s,.3,.25);
  const vb = new VB(), r = rng(seed);
  for (let x=-R;x<=R;x++) for (let z=-R;z<=R;z++){ if (Math.hypot(x,z) > R) continue; vb.add(x,-1,z, hn(x,z,1)>.93?'moss_block':C.grass); }
  for (let i=0;i<12;i++){ const a = r()*PI*2, d = 9 + r()*18, x = Math.round(Math.cos(a)*d), z = Math.round(Math.sin(a)*d); for (let y=0;y<4;y++) vb.add(x,y,z,'oak_log'); for (let dx=-1;dx<=1;dx++) for (let dz=-1;dz<=1;dz++) for (let y=4;y<=5;y++) vb.add(x+dx,y,z+dz,'azalea_leaves'); }
  vb.build(s);
  const sp = new Float32Array(1800*3); for (let i=0;i<1800;i++){ const th = r()*PI*2, ph = Math.acos(r()*.98), d = 300; sp[i*3] = Math.sin(ph)*Math.cos(th)*d; sp[i*3+1] = Math.cos(ph)*d; sp[i*3+2] = Math.sin(ph)*Math.sin(th)*d; }
  const sg = new TH.BufferGeometry(); sg.setAttribute('position', new TH.BufferAttribute(sp,3)); s.add(new TH.Points(sg, new TH.PointsMaterial({color:'#c8ccff', size:1.3, sizeAttenuation:false, fog:false})));
  const moon = bx(s,-130,150,90,18,18,2,'#e8e6d0',{glow:1}); moon.lookAt(0,0,0);
}

// ================= Rift Gates =================

// Crafting a Rift Gate and placing the pair.
SC.network_craft = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:26, y0:-4, h:20, seed:211});
  const vb = new VB(); island(vb,10,0,0,7,(x,z,n) => n > .95 ? C.chorus : C.es,212); vb.build(s);
  chorusPlant(s,14,.5,-4,.7); chorusPlant(s,5,.5,-3,.5);
  const grid = new TH.Group(); grid.position.set(-9,7,0); s.add(grid);
  bx(grid,0,0,-.2,3.9,3.9,.12,'#2a2238'); const slots = [];
  for (let i=0;i<9;i++){ const cx = (i%3-1)*1.25, cy = (1-Math.floor(i/3))*1.25; bx(grid,cx,cy,-.1,1.1,1.1,.08,'#4a4258'); slots.push(V3(cx,cy,0)); }
  bx(grid,3.2,0,-.1,.9,.25,.05,'#8a7aa0'); bx(grid,3.6,0,-.1,.25,.6,.05,'#8a7aa0');
  bx(grid,5.2,0,-.2,1.5,1.5,.12,'#2a2238'); bx(grid,5.2,0,-.1,1.25,1.25,.08,'#4a4258');
  const pat = ['nw-crying','nw-shell','nw-crying','nw-lodestone','nw-star','nw-lodestone','nw-crying','nw-shell','nw-crying'];
  const order = [0,2,6,8,1,7,3,5,4], arrive = [1.5,2,2.5,3,4,4.5,6,6.5,8];
  const items = pat.map(n => { const m = itemModel(n,.07); grid.add(m); return m; });
  const out = itemModel('portal',.08); grid.add(out);
  const held = itemModel('portal',.06); s.add(held);
  const tether = itemModel('tether',.06); s.add(tether);
  const pl = person(); s.add(pl);
  const gate = nwGate(); gate.position.set(10,1.8,0); s.add(gate);
  const b1 = burst(s,'#c58cff'), b2 = burst(s,'#3fd0b0'), pearl = itemModel('pearl',.025); s.add(pearl);
  const L = [{t:'Crafting grid', p:V3(-9,9.6,0)},{t:'', p:V3(), hide:true},{t:'', p:V3(), hide:true}];
  return {scene:s, cam:{fov:48}, labels:L,
    film:{dur:24, steps:[
      [0,'A Rift Gate can be found, or crafted at a price only the End pays.'],
      [1.5,'Four Crying Obsidian in the corners,'],
      [4,'two Shulker Shells top and bottom,'],
      [6,'two Lodestones at the sides,'],
      [8,'and a Nether Star in the middle. A gate is a way back, never a way in.'],
      [10,'Out comes one Rift Gate: a whole pair, one item until it is placed.'],
      [13,'Place it. The Anchor goes into the world and the Tether is handed to you.'],
      [17.5,'A pearl into the Anchor does nothing yet: its partner is not placed. Carry the Tether and place it where you want the other end.']],
      cam(t){ return {p:kf([[0,-9,8,13],[10,-6,8,13],[12.5,4,6,14],[24,13,6,13]],t), t:kf([[0,-8,7,0],[10,-6,7,0],[12.5,8,2.5,0],[24,10,2,0]],t)}; }},
    update(T){
      const t = this.ft;
      items.forEach((m,i) => { const k = order.indexOf(i), a = arrive[k], u = ss((t-a+1)/1); m.visible = t > a-1 && t < 10.2; m.position.copy(slots[i]).lerp(V3(-6+slots[i].x*.2,-1+slots[i].y*.2,1.5), 1-u); m.position.z += .1; m.rotation.y = (1-u)*3; });
      out.visible = t > 10 && t < 12.5; out.position.set(5.2, 0, .15 + (t>10?0:0)); out.scale.setScalar(t < 10.5 ? (t-10)*2+.01 : 1); out.rotation.y = T*.8;
      const pp = kf([[0,6,1,5],[12,6,1,5],[13,7.5,1,2.6],[24,7.5,1,2.6]],t); pl.position.copy(pp); face(pl,10,0); pl.userData.walk(T, t > 12 && t < 13);
      held.visible = t > 12 && t < 14; held.position.copy(hand(pl)); held.rotation.y = T;
      gate.visible = t > 14; gate.scale.setScalar(t < 14.6 ? Math.max(.01,(t-14)/.6) : 1); gate.userData.set({lit:false}); gate.userData.tick(T);
      showBurst(b1, V3(10,1.8,0), (t-14)/.8);
      tether.visible = t > 15; tether.position.copy(t < 16 ? V3(10,3.2-(t-15)*.3,.5).lerp(hand(pl),ss(t-15)) : hand(pl)); tether.rotation.y = T;
      pearl.visible = t > 18.5 && t < 19.6; pearl.position.copy(kf([[18.5,7.6,2.4,2.4],[19.5,10,1.8,.4]],t));
      showBurst(b2, V3(10,1.8,.4), (t-19.5)/.6);
      L[0].hide = t > 12; lab(L,1, t < 14 ? 'Rift Gate (a pair)' : 'Anchor', t < 14 ? V3(-3.8,8.5,0) : V3(10,3.4,0)); L[1].hide = t < 10;
      lab(L,2,'Tether: the loose half', hand(pl).add(V3(0,1,0))); L[2].hide = t < 15.5;
    }};
};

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

// The Mender: repair for one bottle of First Liquid.
SC.network_mender = () => {
  const s = new TH.Scene(); lights(s,.7,.8); atmos(s,{R:22, y0:-2, h:16, n:100, seed:231, col:'#5ff2d6', top:'#0e1a2a', bot:'#05060c'});
  const vb = new VB(); island(vb,0,0,0,12,(x,z,n,d) => vTop(d,n,.86),232);
  // the Mender's alcove: a low shelter with a crying-obsidian bench
  for (let x=5;x<=9;x++) for (let z=-2;z<=2;z++){ const e = x===5||x===9||Math.abs(z)===2; vb.add(x,1,z,'end_stone_bricks'); if (e && !(x===5 && Math.abs(z)<1)) for (let y=2;y<=3;y++) vb.add(x,y,z, (x+z+y)%3 ? ((x*7+z+y)%4 ? 'end_stone_bricks' : 'cracked_end_stone_bricks') : C.pur2); }
  for (let z=-1;z<=1;z++) vb.add(8,2,z,'crying_obsidian'); vb.add(8,3,0,'end_rod');
  vb.build(s);
  nwWell(s,0,.6,0);
  const mender = nwFirst('mender'); mender.position.set(7,1.5,0); mender.scale.setScalar(.95); s.add(mender);
  const keeper = nwFirst('wellkeeper'); keeper.position.set(-2.6,.5,-2.6); keeper.rotation.y = .8; s.add(keeper);
  const pl = person(); s.add(pl);
  const bk = itemModel('broken-portal',.07), ok = itemModel('portal',.07), fl = itemModel('first-liquid',.06); s.add(bk, ok, fl);
  const b = burst(s,'#58e2c8'), cm = cloudBoxes(s, 10, 5, 1.1, '#2a8f80', .12, 233, 2.2);
  const L = [{t:'Mender', p:V3(7,6.4,0)},{t:'Void Well', p:V3(0,2.6,-1.5)},{t:'', p:V3(), hide:true},{t:'', p:V3(), hide:true, hud:true}];
  return {scene:s, cam:{fov:48}, labels:L,
    film:{dur:24, steps:[
      [0,'Most First villages have a Mender, in an alcove with a crying-obsidian bench, out on one side of the well.'],
      [3,'It is the second way to mend a Rift Gate, and the only one in the End.'],
      [5,'Bring the Broken Rift Gate, or any worn half, with a bottle of First Liquid anywhere in your inventory.'],
      [8,'Use the gate on the Mender. The bottle is spent and the wear is cleared, the same repair the XP Altar makes for eight sculk.'],
      [14,'With no bottle it only says: “The Mender needs a bottle of First Liquid.” A Mender in mourning doesn’t listen at all.'],
      [19,'First Liquid comes from the same village’s well, so the round trip can be a short one.']],
      cam(t){ return {p:kf([[0,-8,8,14],[6,0,6,10],[12,2,5,8],[24,-4,7,13]],t), t:kf([[0,2,2,0],[6,5,2.5,0],[12,6,2.8,0],[24,3,2.5,0]],t)}; }},
    update(T,dt,L2){
      const t = this.ft;
      const pp = kf([[0,-5,1,6],[4,-5,1,6],[7,4,1,1.4],[24,4,1,1.4]],t); pl.position.copy(pp); face(pl, t < 4 ? -5 : 7, t < 4 ? 0 : 0); if (t > 4) face(pl,7,0); pl.userData.walk(T, t > 4 && t < 7);
      mender.userData.play(t > 8 && t < 11.4 ? 'offering' : 'idle', t > 8 && t < 11.4 ? t - 8 : T); face(mender, pp.x, pp.z);
      keeper.userData.play('idle', T + 1);
      bk.visible = t < 10; bk.position.copy(t < 8 ? hand(pl) : hand(pl).lerp(V3(6.4,3.2,.4), ss((t-8)/1.2))); bk.rotation.y = T;
      fl.visible = t > 8 && t < 9.6; fl.position.copy(hand(pl).add(V3(0,.6,0)).lerp(V3(6.4,3.6,.2), ss((t-8)/1.4))); fl.rotation.y = T*2;
      ok.visible = t >= 10; ok.position.copy(t < 12 ? V3(6.4,3.2,.4).lerp(hand(pl), ss((t-10)/2)) : hand(pl)); ok.rotation.y = T;
      showBurst(b, V3(6.4,3.2,.4), (t-9.6)/.9);
      cm.forEach(c => { c.position.x += c.userData.v*dt*.4; if (Math.hypot(c.position.x,c.position.z) > 6) c.position.x *= .6; });
      L2[2].hide = false; L2[2].t = t < 10 ? 'Broken Rift Gate' : 'Mended'; L2[2].p.copy(t < 10 ? bk.position : ok.position).add(V3(0,1,0));
      L2[3].t = t < 9.6 ? 'In your inventory: First Liquid ×1' : 'In your inventory: First Liquid ×0';
    }};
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

// Re-pairing two orphans with the fork.
SC.network_orphan = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:34, y0:-10, h:26, seed:251});
  const g = s, vb = new VB(); island(vb,-16,0,-6,5,C.es,252); island(vb,16,0,-6,5,C.es,253); island(vb,0,0,6,6,C.es,254); vb.build(s);
  const sea = nwSea(s,-14,240,10,255);
  const A = nwGate({col:'#3d7fd0'}), B = nwGate({col:'#e0a030'}); A.position.set(-16,1.8,-6); B.position.set(16,1.8,-6); s.add(A,B);
  const tA = itemModel('tether',.06), tB = itemModel('tether',.06), sv = itemModel('severed-tether',.07); s.add(tA,tB,sv);
  const pl = person(); s.add(pl); const fork = itemModel('tuning-fork',.06); s.add(fork);
  const rings = [0,1,2].map(() => nwRing(s,'#e8dcff',1,.05)), b1 = burst(s,'#c58cff');
  const chest = new TH.Group(); bx(chest,0,.4,0,.9,.8,.9,'oak_planks'); bx(chest,0,.85,0,.92,.12,.92,'spruce_planks'); blk(chest,'tripwire_hook',0,.62,.5,{s:.6}); chest.position.set(4,.5,9); s.add(chest);
  const L = [{t:'', p:V3(), hide:true},{t:'', p:V3(), hide:true},{t:'', p:V3(), hide:true},{t:'', p:V3(), hide:true}];
  const posA = t => t < 9 ? V3(-16,1.8,-6) : t < 12 ? V3(-16,1.8,-6).lerp(V3(-.9,1.8,6),ss((t-9)/3)).add(V3(0,Math.sin(cl((t-9)/3)*PI)*5,0)) : V3(-.9,1.8,6);
  const posB = t => t < 9 ? V3(16,1.8,-6) : t < 12 ? V3(16,1.8,-6).lerp(V3(.9,1.8,6),ss((t-9)/3)).add(V3(0,Math.sin(cl((t-9)/3)*PI)*5,0)) : V3(.9,1.8,6);
  return {scene:s, cam:{fov:48}, labels:L,
    film:{dur:28, steps:[
      [0,'Two pairs. The blue one’s Tether is lost in the void; the gold one’s sits forgotten in a chest.'],
      [4,'An Anchor whose partner isn’t placed is an orphan. Lose both loose halves of a pair and that pair is gone.'],
      [8,'Mine the two orphans and place them side by side.'],
      [13,'Strike one with the Tuning Fork, with nothing in your other hand.'],
      [15,'“The two orphans ring as one pair.” Their old pairs are dissolved…'],
      [18,'…so any Tether still out for them is severed, wherever it is. The one in the chest turns grey.'],
      [22,'The new pair keeps the struck half’s tuning and, if it had one, its Dead Lattice pocket. Moving them counts as a move as usual.']],
      cam(t){ return {p:kf([[0,0,16,34],[8,0,14,30],[13,4,6,14],[18,8,6,16],[28,0,9,20]],t), t:kf([[0,0,0,-2],[8,0,2,0],[13,0,2,6],[18,2,2,7],[28,0,2,5]],t)}; }},
    update(T){
      const t = this.ft; sea.userData.tick(T);
      A.position.copy(posA(t)); B.position.copy(posB(t)); [A,B].forEach(x => { x.userData.set({lit: t > 15}); x.userData.tick(T); x.rotation.y = 0; });
      tA.visible = t < 6; tA.position.copy(kf([[0,-12,3,0],[2,-11,1,2],[5.5,-10,-13,4]],t)); tA.rotation.y = T;
      tB.visible = t < 18; tB.position.set(4,1.8 + Math.sin(T*2)*.08,9); tB.rotation.y = T;
      sv.visible = t >= 18; sv.position.set(4,1.8,9); sv.rotation.y = T*.4;
      pl.position.copy(kf([[0,3,1,11],[12,3,1,11],[13,1.4,1,8.4],[28,1.4,1,8.4]],t)); face(pl,0,6); pl.userData.walk(T, t > 12 && t < 13);
      fork.visible = t > 12; fork.position.copy(hand(pl)); fork.rotation.z = t > 13.6 && t < 14.2 ? -1.2 : 0;
      rings.forEach((r,i) => showRing(r, V3(0,1.8,6.3), (t - 14.1 - i*.3)/1.4, 4)); showBurst(b1, V3(0,2,6), (t-14.4)/.8);
      lab(L,0, t < 15 ? 'Orphan (its Tether lost)' : 'A new pair', t < 12 ? posA(t).add(V3(0,1.6,0)) : V3(0,4.3,6));
      lab(L,1, 'Orphan (its Tether in a chest)', posB(t).add(V3(0,1.6,0))); L[1].hide = t > 12;
      lab(L,2, t < 18 ? 'Old Tether' : 'Severed Tether', V3(4,3,9));
      lab(L,3, 'Lost in the void', tA.position.clone().add(V3(0,1,0))); L[3].hide = !tA.visible || t < 1.5;
    }};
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

// ================= The sky from home =================
// Since 1.0.0 every Rift Gate is one star: a plain glow that differs only in size, brightness and colour. Gates within
// 256 End blocks are one star, 30% larger for each doubling of what it holds; stars within 6,000 blocks are joined
// by faint lines along their shortest tree. Links not lit yet show from the start, dim and grey.
const KIND = {satellite:{col:'#e6e6ff', size:.75, name:'A satellite link'}, eyrie:{col:'#bf59ff', size:.95, name:'An Eyrie link'}, sift:{col:'#ff73bf', size:.75, name:'A link tuned to the Sift'}};
const TINT = {overworld:['#59ff66',.55,'set in the Overworld'], domain:['#999aa6',.5,'inside a living domain'], orphan:['#ff4040',.6,'orphaned'], dormant:['#b3b3bf',.45,'not lit yet']};
const HALF = 8000, RANGE = {eye:32000, spy:40000, ame:56000};
const kindCol = (k, tint) => { const c = new TH.Color(KIND[k].col); if (tint && TINT[tint]) c.lerp(new TH.Color(TINT[tint][0]), TINT[tint][1]); return '#' + c.getHexString(); };
const elevOf = d => Math.atan(HALF / Math.max(1, d));
const grow = n => 1 + .3*Math.log2(Math.max(1, Math.min(32, n)));
// One light: a single glowing star at (azimuth, End distance) from where you stand.
function nwLight(k, tint, az, d, seed, count=1){
  const K = KIND[k], el = elevOf(d), near = cl(1 + .35*(HALF/d - 1)*.5, .55, 1.35);
  const f = nwFigure(skyDir(az, el), seed, 1, kindCol(k, tint), {n:1, size:K.size*3*grow(count)*near});
  Object.assign(f.userData, {kind:k, tint, el, az, d, count, ex:Math.sin(az)*d, ez:-Math.cos(az)*d, dim:tint === 'dormant' ? .45 : tint === 'domain' ? .75 : 1});
  return f;
}
// Faint lines between lights closer than 6,000 End blocks to each other, along their shortest tree.
function nwLinks(s, ls, maxD=6000){
  const pts = ls.map(l => V3(l.userData.ex, 0, l.userData.ez)), par = mst(pts), pairs = [];
  par.forEach((j,i) => { if (j >= 0 && pts[i].distanceTo(pts[j]) <= maxD) pairs.push([i,j]); });
  const geo = new TH.BufferGeometry().setFromPoints(pairs.flatMap(([i,j]) => [ls[i].position.clone().multiplyScalar(.995), ls[j].position.clone().multiplyScalar(.995)]));
  const m = new TH.LineSegments(geo, new TH.LineBasicMaterial({color:'#b8b8e0', transparent:true, opacity:.22, depthWrite:false, fog:false})); s.add(m);
  m.userData.pairs = pairs; return m;
}
const NAMES = ['Thulir’yx','Vaelthar the Pale','Veil of Lorael','Ossaran','Ithe’ven','Corrow the Low','Siln’ae','Maruveth','Ekkaros','Hollen’s Seat','Yrrith','Tavel the Far','Quorn’ath','Lisseran','Vey’nor','Ammaral'];

// The Overworld sky as the network grows.
SC.network_skyfill = () => {
  const s = new TH.Scene(); nwNight(s, 301);
  const L = [], items = [];
  const add = (k, tint, az, d, seed, label, count=1) => { const f = nwLight(k, tint, az, d, seed, count); s.add(f); const lb = {t:label, p:f.position.clone().multiplyScalar(.96).add(V3(0,-6,0)), hide:true}; L.push(lb); items.push({f, lb}); return f; };
  // a cluster to the north-east: its Eyrie (six halves within 256 blocks, so one star) and six satellites round it
  const eyr = add('eyrie','dormant', .35, 8000, 11, '', 6);
  const sats = [[.08,7000],[.2,10400],[.55,10800],[.62,6400],[.18,5800],[.48,6200]].map(([az,d],i) => add('satellite','dormant', az, d, 20+i, ''));
  const links = nwLinks(s, [eyr, ...sats]);
  // a second cluster further off, still asleep
  const far = [[-.95,26000,'eyrie',6],[-1.05,28500,'satellite',1],[-.82,29000,'satellite',1],[-1.12,24500,'satellite',1]].map(([az,d,k,c],i) => add(k,'dormant',az,d,60+i,'',c));
  const links2 = nwLinks(s, far);
  const ow = add('satellite','overworld', -.62, 22000, 41, 'Your pair: the half set in the Overworld');
  const own = add('satellite', null, -.38, 9000, 42, 'Its partner in the End');
  const hud = {t:'', hud:true}; L.push(hud);
  return {scene:s, cam:{fov:62}, labels:L,
    film:{dur:38, steps:[
      [0,'Night in the Overworld. Every Rift Gate already shows, explored or not. Links not lit yet are dim, greyed points.'],
      [4,'A Threshold Key frees one satellite’s link. Its star wakes, and so does the Eyrie’s, but while the dragon lives both are tinted grey: inside a living domain.'],
      [9,'Kill the dragon and every link on the island lights in turn, and the grey lifts.'],
      [13,'The Eyrie holds six halves within 256 blocks of each other, so they are one star, larger and brighter for each doubling of what it holds.'],
      [17,'Stars within 6,000 blocks are joined by faint lines along their shortest tree, so a cluster draws a constellation round its Eyrie.'],
      [21,'Your own pair, tuned to the Overworld: the half standing there is tinted green and sits where its spot × 8 falls in End space.'],
      [25,'Mine the End half and carry it: the one left standing flickers while its partner is loose.'],
      [29,'Lose the carried half for good, and the one left is an orphan, tinted red.'],
      [33,'Direction is compass direction in the End and height is distance. Everyone sees the same network, each from where they stand.']],
      cam(t){ const yaw = kf([[0,.3,0,0],[12,.32,0,0],[19,.3,0,0],[22,-.3,0,0],[32,-.45,0,0],[38,-.2,0,0]],t).x, el = kf([[0,.7,0,0],[19,.72,0,0],[24,.55,0,0],[38,.62,0,0]],t).x; return {p:V3(0,1.6,0), t:skyDir(yaw, el).multiplyScalar(50).add(V3(0,1.6,0))}; }},
    update(T){
      const t = this.ft, key = t > 4, dead = t > 9;
      const satT = i => i === 0 ? (key ? (dead ? null : 'domain') : 'dormant') : (t > 9 + i*.6 ? null : 'dormant');
      sats.forEach((f,i) => { const tn = satT(i); f.userData.color(kindCol('satellite', tn)); f.userData.alpha(tn === 'dormant' ? .45 : tn === 'domain' ? .75 : 1); });
      const et = key ? (dead ? null : 'domain') : 'dormant'; eyr.userData.color(kindCol('eyrie', et)); eyr.userData.alpha(et === 'dormant' ? .45 : et === 'domain' ? .8 : 1 + .1*Math.sin(T*2));
      far.forEach(f => f.userData.alpha(.4));
      links.material.opacity = (dead ? .32 : .14)*(t > 16.5 ? 1.4 : 1); links2.material.opacity = .1;
      own.userData.alpha(t > 25.3 ? 0 : cl((t-21)/1)); ow.userData.color(kindCol('satellite', t > 29 ? 'orphan' : 'overworld'));
      const flick = t > 25 && t < 29 ? (Math.sin(T*9 + Math.sin(T*3.1)*2) > -.2 ? 1 : .25) : 1;
      ow.userData.alpha(cl((t-21)/1)*flick);
      items[0].lb.t = t > 12.5 ? 'One Eyrie star: six halves' : key ? (dead ? 'Eyrie link' : 'Eyrie link, inside a living domain') : 'Eyrie link, not lit yet';
      items[1].lb.t = key ? (dead ? 'Satellite link' : 'Satellite link, inside a living domain') : 'Satellite link, not lit yet';
      const io = items.findIndex(x => x.f === ow); L[io].t = t > 29 ? 'Orphaned: its partner is lost' : t > 25 ? 'Flickering: its partner is loose' : 'Your pair: the half set in the Overworld';
      items.forEach(({f, lb}) => lb.hide = !lb.t || f.userData.stars[0].material.opacity < .3);
      items[1].lb.hide = t > 12.5;
      hud.t = t < 4 ? 'All links dormant' : t < 9 ? 'One link lit, in a living domain' : t < 21 ? 'Dragon dead: the cluster is lit' : t < 25 ? 'A pair tuned home' : t < 29 ? 'A half carried' : 'An orphan';
    }};
};

// Eye, spyglass, First-sight and the Amethyst Spyglass.
SC.network_spy = () => {
  const s = new TH.Scene(); nwNight(s, 311);
  const lights_ = [];
  const spec = [['eyrie',null,.1,9000,6],['satellite',null,.02,7500],['satellite',null,.22,11000],['satellite',null,.16,6800],['satellite','domain',-.5,10000],['eyrie','domain',-.42,14000,4],['satellite','overworld',.6,20000],['satellite','orphan',-.18,16000],['eyrie',null,1.2,22000,5],['satellite',null,1.05,30000],['satellite',null,-1.1,26000],['satellite','dormant',.9,28000],
    // past the naked eye's 32,000 blocks: a spyglass reaches 40,000, the Amethyst Spyglass 56,000
    ['satellite',null,-.3,36000],['eyrie',null,.4,38000,3],['satellite',null,.75,46000],['eyrie',null,-.7,50000,6],['satellite','dormant',.25,54000]];
  spec.forEach(([k,tn,az,d,c],i) => { const f = nwLight(k,tn,az,d,500+i,c||1); f.userData.nm = NAMES[i % NAMES.length]; f.userData.seen = i % 3 === 0; s.add(f); lights_.push(f); });
  const near = lights_.filter(f => f.userData.d < 13000); const links = nwLinks(s, near);
  const L = lights_.map(() => ({t:'', p:V3(), hide:true}));
  const hud = {t:'', hud:true}; L.push(hud);
  const FIL = [null,'satellite','sift','eyrie'], FN = ['every light','satellite links','Sift links','Eyrie links'];
  let mode = 'eye', fil = 0, view = null, held = null, hold = 0, tour = 0, tourT = 0, aimed = '';
  const setMode = m => { mode = m; if (view){ view.cam.fov = m === 'eye' ? 62 : 16; view.cam.updateProjectionMatrix(); } held = null; hold = 0; tourT = 0; };
  const what = f => `${KIND[f.userData.kind].name.replace(/^An? /,'an ').replace(/^an satellite/,'a satellite')}${f.userData.tint && f.userData.tint !== 'dormant' ? ', ' + TINT[f.userData.tint][2] : ''}`;
  return {scene:s, cam:{mode:'look', yaw:-.05, pitch:.55, fov:62}, labels:L,
    init(v){ view = v; },
    act(a, k){ if (a === 'nwspy') setMode(k); if (a === 'nwfil'){ fil = (fil + 1) % FIL.length; if (mode !== 'ame') setMode('ame'); } },
    update(T, dt, LL, v){
      if (!v) return; view = v;
      const range = mode === 'eye' ? RANGE.eye : mode === 'ame' ? RANGE.ame : RANGE.spy, named = mode === 'fs' || mode === 'ame';
      const fade = d => cl((range - d)/(.3*range));
      const vis = f => f.userData.d < range && (mode !== 'ame' || !FIL[fil] || f.userData.kind === FIL[fil]);
      lights_.forEach(f => { const on = vis(f); f.visible = on; if (on){ f.userData.alpha(fade(f.userData.d)*f.userData.dim*(mode === 'eye' ? .45 : 1)); f.children.forEach(m => { if (m.isMesh) m.scale.setScalar(mode === 'eye' ? 1 : .3); }); } });
      links.material.opacity = mode === 'eye' ? .1 : .3; links.visible = mode !== 'ame' || !FIL[fil];
      const pool = lights_.filter(vis);
      if (mode !== 'eye' && v.idle > 1.5 && pool.length){ tourT += dt; if (tourT > 3.4){ tourT = 0; tour = (tour + 1) % pool.length; } const d = pool[tour % pool.length].userData.dir; const ty = Math.atan2(-d.x, -d.z), tp = Math.asin(d.y); let dy = ty - v.yaw; dy = Math.atan2(Math.sin(dy), Math.cos(dy)); v.yaw += dy*Math.min(1, dt*3); v.pitch += (tp - v.pitch)*Math.min(1, dt*3); }
      const fw = V3(0,0,-1).applyQuaternion(v.cam.quaternion);
      let best = null, bd = 1e9; pool.forEach(f => { const a = fw.angleTo(f.userData.dir)*180/PI; if (a < bd){ bd = a; best = f; } });
      const within = named && best && bd < 1.5;
      if (within && best === held) hold += dt; else { held = within ? best : null; hold = 0; }
      const need = mode === 'ame' ? .5 : 1;
      if (held && hold >= need) aimed = `Aimed at ${held.userData.nm}, ${fmt(held.userData.d)} blocks away`; else if (!within) aimed = '';
      lights_.forEach((f,i) => { L[i].hide = !(named && f.visible); L[i].t = f.userData.seen ? `${f.userData.nm}: ${what(f)}` : f.userData.nm; L[i].p.copy(f.position).multiplyScalar(.97).sub(V3(0, 3, 0)); });
      hud.t = (mode === 'eye' ? 'By eye: faint lights out to 32,000 End blocks, no names' : mode === 'spy' ? 'Spyglass: clear, out to 40,000, still nameless' : mode === 'fs' ? 'First-sight spyglass: the lights in view are named; hold one for 1 s to aim at it' : `Amethyst Spyglass with First-sight: out to 56,000 · showing ${FN[fil]} · holds in 0.5 s`) + (aimed ? `  ·  ${aimed}` : held ? '  ·  holding…' : '');
    }};
};

// Height in the sky is distance; how far each glass reaches.
SC.network_elev = () => {
  const s = new TH.Scene(); s.background = skyBg('#050818','#1a2246'); lights(s,.6,.5);
  const R = 20, vb = new VB(); for (let x=-22;x<=22;x++) for (let z=-22;z<=22;z++) if (Math.hypot(x,z) <= 22) vb.add(x,-.5,z, hn(x,z,2) > .93 ? 'moss_block' : C.grass); vb.build(s);
  const dome = new TH.Mesh(new TH.SphereGeometry(R,32,12,0,PI*2,0,PI/2), new TH.MeshBasicMaterial({color:'#6a6ab0', wireframe:true, transparent:true, opacity:.13})); s.add(dome);
  const pl = person(); s.add(pl);
  const AZ = .9, arcPts = []; for (let i=0;i<=40;i++){ const el = i/40*PI/2; arcPts.push(skyDir(AZ, el).multiplyScalar(R)); }
  s.add(new TH.Line(new TH.BufferGeometry().setFromPoints(arcPts), new TH.LineDashedMaterial({color:'#9b8fd8', dashSize:.6, gapSize:.4})).computeLineDistances());
  const ringAt = (el, col) => { const p = []; for (let i=0;i<=64;i++) p.push(skyDir(i/64*PI*2, el).multiplyScalar(R)); const m = new TH.Line(new TH.BufferGeometry().setFromPoints(p), new TH.LineBasicMaterial({color:col, transparent:true, opacity:.6})); s.add(m); return m; };
  ringAt(PI/4,'#c9a8ff'); const rings = {eye:ringAt(elevOf(RANGE.eye),'#ff9a6a'), spy:ringAt(elevOf(RANGE.spy),'#e6c86a'), ame:ringAt(elevOf(RANGE.ame),'#b98cff')};
  const lt = new TH.Mesh(new TH.SphereGeometry(.55,12,8), new TH.MeshBasicMaterial({color:'#bf59ff', transparent:true})); s.add(lt);
  const halo = new TH.Mesh(new TH.SphereGeometry(1.4,12,8), new TH.MeshBasicMaterial({color:'#bf59ff', transparent:true, opacity:.2, blending:TH.AdditiveBlending, depthWrite:false})); s.add(halo);
  const ray = beamMesh(s,'#bf59ff',.04);
  let glass = 'eye', manual = false, v0 = 500;
  const L = [{t:'', p:V3()},{t:'Halfway, 8,000 blocks: 45°', p:skyDir(-1.2,PI/4).multiplyScalar(R).add(V3(0,1,0))},{t:'By eye: 32,000 (14°)', p:skyDir(2.9,elevOf(RANGE.eye)).multiplyScalar(R).add(V3(0,.6,0))},{t:'Spyglass: 40,000 (11°)', p:skyDir(1.9,elevOf(RANGE.spy)).multiplyScalar(R).add(V3(0,.4,0))},{t:'Amethyst Spyglass: 56,000 (8°)', p:skyDir(.1,elevOf(RANGE.ame)).multiplyScalar(R).add(V3(0,-.8,0))},{t:'Zenith: your position × 8', p:V3(0,R+1.5,0)},{t:'', hud:true}];
  return {scene:s, cam:{target:V3(0,7,0), dist:50, el:.32, az:1.9, min:20, max:90}, labels:L,
    act(a, val){ if (a === 'nwdist'){ manual = true; v0 = +val; } if (a === 'nwglass') glass = val; },
    update(T){
      const v = manual ? v0 : 500 + Math.sin(T*.25)*480;
      const d = Math.pow(10, 2 + v/1000*4), el = elevOf(d), rg = RANGE[glass], a = cl((rg - d)/(.3*rg));
      const p = skyDir(AZ, el).multiplyScalar(R); lt.position.copy(p); halo.position.copy(p);
      lt.material.opacity = .1 + .9*a; halo.material.opacity = .2*a; halo.visible = a > 0;
      Object.entries(rings).forEach(([k,m]) => m.material.opacity = k === glass ? .9 : .25);
      beamBetween(ray, V3(0,1.7,0), p); ray.visible = a > 0;
      L[0].p.copy(p).add(V3(0,1.6,0)); L[5].hide = el > 1.1;
      L[0].t = `${(el*180/PI).toFixed(1)}° up · ${fmt(d)} End blocks (${fmt(d/8)} in the Overworld)` + (a <= 0 ? ' · below this glass’s horizon' : a < 1 ? ' · fading toward the edge' : '');
      L[6].t = `${glass === 'eye' ? 'By eye' : glass === 'spy' ? 'Through a spyglass' : 'Through an Amethyst Spyglass'} · ${manual ? 'slider' : 'sweeping: drag the slider'}`;
    }};
};

// ================= The First and the Lattice =================

// The Eye above the Lattice's origin: corona, violet almond, teal iris, slit pupil.
function nwEye(){
  const g = new TH.Group(), add = (geo, col, op, sx, sy, z, blend) => { const m = new TH.Mesh(geo, new TH.MeshBasicMaterial({color:col, transparent:true, opacity:op, depthWrite:false, fog:false, blending:blend ? TH.AdditiveBlending : TH.NormalBlending})); m.scale.set(sx, sy, 1); m.position.z = z; g.add(m); return m; };
  const C1 = new TH.CircleGeometry(1, 48);
  add(C1,'#6a3fd0',.18,2.2,1.5,0,true); add(C1,'#9b6bff',.22,1.35,.75,.01,true);
  const lid = add(C1,'#2a1450',1,1,.42,.02), iris = add(C1,'#2fa38f',1,.36,.36,.03), rim = add(new TH.RingGeometry(.34,.4,40),'#a6fff0',.8,1,1,.031,true);
  const pupil = add(C1,'#000000',1,.06,.3,.04), glint = add(C1,'#ffffff',.9,.05,.05,.05);
  glint.position.set(.1,.12,.05);
  g.userData.blink = k => { const o = 1 - k; lid.scale.y = .42*Math.max(.02,o); iris.scale.y = .36*Math.max(.02,o); rim.scale.y = Math.max(.02,o); pupil.scale.y = .3*Math.max(.02,o); glint.visible = o > .5; };
  return g;
}

// The guided trip a First well (stepped into) or a Sealed First Liquid (drunk) opens: a 2 s hold, then one eased flight of 8 to 16 s.
SC.network_flight = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#020106');
  const r = rng(401), N = 900, sp = new Float32Array(N*3);
  for (let i=0;i<N;i++){ const th = r()*PI*2, ph = Math.acos(r()*2-1); sp[i*3] = Math.sin(ph)*Math.cos(th)*420; sp[i*3+1] = Math.cos(ph)*420; sp[i*3+2] = Math.sin(ph)*Math.sin(th)*420; }
  const sg = new TH.BufferGeometry(); sg.setAttribute('position', new TH.BufferAttribute(sp,3)); s.add(new TH.Points(sg, new TH.PointsMaterial({color:'#6f6898', size:1.6, sizeAttenuation:false})));
  const RS = 300, EL = 8*PI/180;
  const G = {x:0, z:-48000}; G.fig = nwFigure(V3(0,0,-1), 410, 10, '#ffb840', {R:RS, size:2.2, lines:.5}); s.add(G.fig); G.base = Math.tan(10*PI/180);
  const glow = new TH.Mesh(new TH.CircleGeometry(1,40), new TH.MeshBasicMaterial({color:'#ffb840', transparent:true, opacity:0, blending:TH.AdditiveBlending, depthWrite:false})); s.add(glow);
  const eye = nwEye(); s.add(eye); const ORIGIN = {x:-60000, z:90000};
  const flash = new TH.Mesh(new TH.SphereGeometry(5,16,12), new TH.MeshBasicMaterial({color:'#ffffff', transparent:true, opacity:0, side:TH.BackSide, depthWrite:false})); s.add(flash);
  // the trip: a 2 s hold (film 4 to 6), then one eased flight; 48,000 blocks take the longest flight, 16 s (drawn in 10.6 film seconds)
  const ease = u => u*u*(3-2*u), dease = u => 6*u*(1-u), FL = 16;
  const sim = []; { for (let k=0;k<=840;k++){ const t = k*.05; let d = 48000, v = 0; if (t >= 6 && t < 19){ const u = Math.min(1, (t-6)/10.6); d = u >= 1 ? 0 : 48000*(1-ease(u)); v = u >= 1 ? 0 : 48000*dease(u)/FL; } else if (t >= 19){ d = 30000; v = 0; } sim.push([d, v]); } }
  const at = t => sim[Math.min(sim.length-1, Math.max(0, Math.round(t/.05)))];
  const gaze = t => kf([[0,0,.1,0],[7.5,0,.12,0],[9.2,-2.65,.42,0],[11,-2.7,.42,0],[12.4,0,.12,0],[13.4,0,.12,0],[14.4,1.6,.3,0],[15.4,2.4,-.15,0],[16.3,0,.12,0],[30,0,.12,0]],t);
  const hud = {t:'', hud:true}, nm = {t:'', p:V3(), hide:true}, ey = {t:'The Eye', p:V3(), hide:true};
  return {scene:s, cam:{fov:70}, labels:[hud, nm, ey],
    film:{dur:30, steps:[
      [0,'Step into a full First well, or drink a Sealed First Liquid anywhere in the End. With a star aimed through a First-sight spyglass it carries you there; with none, down the well road: a well 768 to 3,072 blocks off, the way you face.'],
      [3,'A dark void. No HUD, no hand, no hotbar, no mobs, no hunger, nobody else. (The counter at the top is the book’s.)'],
      [5.5,'Where you are bound is one amber constellation low on the horizon, glowing softly, with its name under it. (Since Dec 20 the wells you pass show too, as small teal figures; this film predates them.)'],
      [7.5,'High over the End’s origin, 60,000 blocks up, hangs the Eye. It never follows you or reacts; about every forty seconds it blinks.'],
      [11,'After a 2-second hold, space speeds that way in one eased flight: 8 seconds for a short trip, up to 16 for the longest. A low hum rises with speed.'],
      [13.4,'Look wherever you like. A guided trip does not steer by gaze, so looking away never stops it.'],
      [16.6,'Then you are out: at a star, on the nearest island surface there (or a small obsidian platform); at a well, on its rim, never in its liquid.'],
      [19,'Another trip. Changed your mind? Let go of crouch, then crouch again and hold it.'],
      [21,'A chime rises while you hold it. After 3 seconds you step out where you went in. Only a crouch begun in here counts. The bottle, or the well’s liquid, is spent either way.']],
      cam(t){ const g = gaze(t); return {p:V3(0,0,0), t:skyDir(g.x, g.y).multiplyScalar(10)}; }},
    update(T){
      const t = this.ft, [d, v] = at(t), trip1 = t < 19, pz = trip1 ? -(48000 - d) : 0, inside = (t > 1.6 && t < 16.8) || (t > 19.4 && t < 24.4);
      const gz = trip1 ? G.z : -30000, dx = G.x, dz = gz - pz, dist = Math.hypot(dx, dz), az = Math.atan2(dx, -dz);
      const deg = cl(Math.atan(1500/(Math.max(1,dist)/8))*180/PI, 1.2, 18), dir = skyDir(az, EL), f = G.fig;
      f.position.copy(dir.clone().multiplyScalar(RS)); f.lookAt(0,0,0); f.scale.setScalar(Math.tan(deg*PI/180)/G.base);
      const fa_ = inside && (t > 4.5 || t > 19) ? 1 : 0; f.userData.alpha((.8 + .2*Math.sin(T*7))*fa_); f.visible = inside && dist > 60 && fa_ > 0;
      nm.t = trip1 ? 'Vaelthar the Pale (aimed)' : 'A far well, the way you faced'; nm.p.copy(dir).multiplyScalar(RS*.98).add(V3(0,-RS*Math.tan(deg*PI/180)*1.15 - 8,0)); nm.hide = !(f.visible && t > 5.5);
      glow.position.copy(dir.clone().multiplyScalar(RS*1.01)); glow.lookAt(0,0,0); glow.scale.setScalar(RS*Math.tan(deg*PI/180)*.9); glow.material.opacity = f.visible ? .07 + .04*Math.sin(T*1.6) : 0;
      const ox = ORIGIN.x, oz = ORIGIN.z - pz, od = Math.hypot(ox, oz), eel = Math.atan2(60000, od), eaz = Math.atan2(ox, -oz), er = cl(Math.atan(9000/od), 2.5*PI/180, 14*PI/180);
      eye.visible = inside; eye.position.copy(skyDir(eaz, eel).multiplyScalar(RS*.95)); eye.lookAt(0,0,0); eye.scale.setScalar(RS*Math.tan(er));
      const bl = (t > 10.2 && t < 10.7) ? Math.sin(cl((t-10.2)/.5)*PI) : ((T % 40) > 39.5 ? Math.sin(cl(((T % 40) - 39.5)/.5)*PI) : 0); eye.userData.blink(bl);
      ey.p.copy(eye.position).multiplyScalar(.98).add(V3(0,-RS*Math.tan(er)*1.3,0)); ey.hide = !(t > 8.8 && t < 11.6);
      const fa = t < 2 ? 1 - t/2 : t > 16.2 && t < 17.8 ? 1 - Math.abs(t-17)*1.3 : t > 18.6 && t < 20 ? 1 - Math.abs(t-19.3)*1.4 : t > 23.8 && t < 25.4 ? 1 - Math.abs(t-24.6)*1.3 : 0;
      flash.material.color.set(t > 23 ? '#59f2d9' : t > 16 ? '#ffd27a' : '#2fa38f'); flash.material.opacity = cl(fa)*.9;
      if (t < 4) hud.t = 'Drinking a Sealed First Liquid…';
      else if (t < 6) hud.t = 'Held still · 2 seconds';
      else if (t < 19) hud.t = d <= 0 ? 'Out on the nearest island' : `To the target: ${fmt(d)} blocks · ${fmt(v)} blocks a second (16 s, shown faster)`;
      else hud.t = t < 21 ? 'A new trip, 30,000 blocks' : t < 24.4 ? `Crouching: ${(Math.min(3, t-21)).toFixed(1)} of 3 seconds` : 'Out where you drank';
    }};
};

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
    living: mk('Living coral or a Breathbloom','coral-fan','recoil',[],[[0,'Living domain coral, or a Breathbloom: the dragons’ own life.'],[2.2,'They recoil: each draws back out of phase, and the gift floats back.'],[6,'For half a day the village is cool toward you and offerings are meaner.']]),
    scale: mk('Dragon Scale','dragon-scale','gift',['nw-fragment'],[[0,'A Dragon Scale, shed by a living dragon or dropped by a dead one.'],[2.2,'Swallowed.'],[4,'Usually: an Architectural Fragment. One time in ten: a First Trinket.'],[9,'A well takes four scales a day. The fifth floats back until the day is out.']]),
    hoard: mk('Hoard Crystal','hoard-crystal','gift',['first-liquid','first-liquid','first-liquid'],[[0,'A Hoard Crystal, the End ore that holds only experience.'],[2.2,'Swallowed, and the village’s sculk catalyst blooms: the XP in it is spent there (40 charge).'],[4,'Usually: three First Liquid. One time in four: a Sealed First Liquid instead.'],[10,ODDS]]),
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

// The Well Heart shrieks.
SC.network_shriek = () => {
  const s = new TH.Scene(); lights(s,.68,.8); atmos(s,{R:30, y0:-4, h:20, n:120, seed:441, col:'#7cf0d8', top:'#0e1a2a', bot:'#05060c'});
  const vb = new VB(); island(vb,0,0,0,10,(x,z,n,d) => vTop(d,n,.86),442); island(vb,30,-2,14,5,C.es,443); vb.build(s);
  const well = nwWell2(s);
  const fs = [['wellkeeper',-2.2,-2.6],[null,-5,2],['gatherer',3,-5],['mender',-4.5,-3.6],['wayfinder',5.5,-1]].map(([r,x,z]) => { const f = nwFirst(r); f.position.set(x,.5,z); s.add(f); return f; });
  const pl = person(); s.add(pl);
  const rings = [0,1,2,3].map(() => nwRing(s,'#bff5ff',1,.08)), boom = burst(s,'#e8fbff'), arr = burst(s,'#58e2c8'), back = fs.map(() => burst(s,'#58e2c8'));
  const LT = s.children.filter(c => c.isLight), base = LT.map(l => l.intensity), fog = new TH.Fog('#000000', 6, 40);
  const hud = {t:'', hud:true};
  return {scene:s, cam:{fov:50}, labels:[{t:'Well Heart', p:V3(0,2.4,0)}, hud, {t:'Phased about 32 blocks away', p:V3(30,3,14), hide:true}],
    film:{dur:26, steps:[
      [0,'The Well Heart can’t be mined, pushed or blown up. It keeps the well and the village’s number.'],
      [3,'Strike it, and it shrieks: a warden-like pulse.'],
      [4.5,'You get 10 seconds of Darkness, and you are phased about 32 blocks away, unharmed.'],
      [10,'Every First of the village is gone, the Wellkeeper too.'],
      [14,'They stay gone until the next morning in the Overworld’s day.'],
      [19,'Then they come back, the same number, and take up their roles again. Nothing was taken from you; the village just wasn’t there.']],
      cam(t){ return {p:kf([[0,9,7,12],[4,8,8,13],[5,20,9,30],[9,22,8,32],[11,8,12,18],[26,-4,11,16]],t), t:kf([[0,0,2,0],[4,0,2,0],[5,24,1,10],[9,26,1,10],[11,0,1.5,0],[26,0,1.5,0]],t)}; }},
    update(T){
      const t = this.ft; well.userData.tick(T);
      const phased = t > 4.6;
      pl.position.copy(phased ? V3(29,-1,13.5) : kf([[0,5,1,5],[2.5,2.4,1,2.4]],t)); face(pl, phased ? 0 : 0, 0); pl.userData.walk(T, t < 2.5);
      pl.rotation.x = 0; if (t > 2.6 && t < 3.2) pl.rotation.y += Math.sin((t-2.6)*10)*.4;
      rings.forEach((r,i) => showRing(r, V3(0,1,0), (t - 3.1 - i*.18)/1.1, 9)); showBurst(boom, V3(0,1,0), (t-3.1)/.7); showBurst(arr, V3(29,0,13.5), (t-4.6)/.8);
      const dark = t > 4.6 && t < 14.6 ? Math.min(1,(t-4.6)*2, (14.6-t)) : 0;
      LT.forEach((l,i) => l.intensity = base[i]*(1 - .75*dark)); s.fog = dark > .05 ? fog : null; fog.far = 40 - dark*28;
      const morning = t > 18;
      fs.forEach((f,i) => { const gone = t > 4.2 && !morning; f.visible = !gone || t < 4.7; f.userData.play(t > 3.4 && t < 4.7 ? 'phase_out' : morning && t < 19 ? 'phase_in' : 'idle', t > 3.4 && t < 4.7 ? (t-3.4)*.5 : morning && t < 19 ? t-18 : T + i); showBurst(back[i], f.position.clone().add(V3(0,2,0)), (t-18)/.8); });
      const hh = t < 10 ? 14 : t < 18 ? 14 + (t-10)/8*16 : 6 + (t-18)*.05; const hm = ((hh % 24) + 24) % 24;
      hud.t = (t > 4.6 && t < 14.6 ? 'Darkness · ' : '') + `Overworld time ${String(Math.floor(hm)).padStart(2,'0')}:${String(Math.floor((hm%1)*60)).padStart(2,'0')}` + (t > 4.2 && !morning ? ' · the First are gone' : '');
    }};
};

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
    drain:{name:'Drain the well', film:{dur:16, steps:[[0,'A glass bottle used on the well itself takes all of it, in one bottle.'],[3,'The surface goes dark. The Well Heart refills it over one in-game day, twenty minutes.'],[11,'Every draining is remembered: the next page’s village shows what that costs.']], cam:t => ({p:kf([[0,8,8,10],[16,-3,9,11]],t), t:V3(0,1,0)})}, build(){},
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
    shrink:{name:'Drained again and again', film:{dur:28, steps:[[0,'A village of five First, Wellkeeper among them.'],[2,'Drain the well. Then drain it again when it has refilled.'],[7,'With two drainings remembered, the First drift toward whoever is near: they insist.'],[13,'From four drainings remembered, every further draining costs the village one First for good. It phases out and does not come back.'],[19,'Never the Wellkeeper while another could go.'],[22,'Each draining is forgotten after three days, and each one remembered makes offerings meaner. Bottle the cloud instead and none of this happens.']], cam:t => ({p:kf([[0,9,10,13],[28,-6,10,13]],t), t:V3(0,1.5,0)})}, build(){},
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
        L[2].hud = true; L[2].hide = false; L[2].t = `Village: ${pop} First · offerings ${drains ? '−' + (drains*.15).toFixed(2) : '±0'} generosity`;
      }}
  };
  const S = pickScene(s, defs, 'drain', 3); S.labels[2].hud = true; S.cam = {fov:48};
  const up = S.update; S.update = (T,dt) => { well.userData.tick(T); cloud.forEach(c => { c.position.x += c.userData.v*dt*.4; if (Math.hypot(c.position.x,c.position.z) > 5.5) c.position.x *= .6; }); up(T,dt); };
  return S;
};

// How the First move: the stretch-phase walk, standing in thought, a hurt First, the pull of a tear.
SC.network_firststep = () => {
  const s = new TH.Scene(); lights(s,.72,.85); atmos(s,{R:26, y0:-3, h:18, n:110, seed:461, col:'#5ff2d6'});
  const vb = new VB(); island(vb,0,0,0,13,(x,z,n) => n > .94 ? C.sculk : C.es,462); vb.build(s);
  const f = nwFirst(); s.add(f);
  const pl = person(); s.add(pl);
  const veins = Array.from({length:10}, (_,i) => { const m = bx(s,0,.52,0,.9,.04,.9,'#0f4a4a',{glow:1}); m.visible = false; return m; });
  const out = burst(s,'#5ff2d6'), inn = burst(s,'#5ff2d6');
  const tear = tearModel(); tear.position.set(8,.5,-5); tear.visible = false; s.add(tear);
  // one stride: reach (1 s, slow) then follow (0.3 s, fast)
  const stride = t => { const c = 1.3, n = Math.floor(t/c), u = t - n*c; return n*1.3*.92 + (u < 1 ? u*.3*.9 : .27 + (u-1)/.3*(.92-.27)); };
  const defs = {
    walk:{name:'The stretch-phase walk', film:{dur:16, steps:[[0,'A First walks in strides. Its limbs reach ahead first, slowly, for a second…'],[2.6,'…then the body follows fast, in about a third of a second, as if it arrived late.'],[7,'Now and then, where it steps, it leaves sculk: mostly veins, sometimes whole blocks of sculk. Their trails show where they go.'],[12,'Between steps they flicker out of phase for a moment. Nothing about it is quick, and none of it is hostile.']], cam:t => ({p:kf([[0,-2,5,12],[16,8,5,12]],t), t:kf([[0,-6,2.5,0],[16,4,2.5,0]],t)})}, build(){},
      upd(t,T,L){ const x = -9 + stride(t)*1.2; f.visible = true; f.position.set(x,.5,0); f.rotation.y = PI/2; f.userData.play('stretch_walk', t % 2.6); pl.visible = false; tear.visible = false;
        veins.forEach((v,i) => { const vx = -8 + i*1.9; v.visible = x > vx + .6 && (i % 3 !== 1); v.position.set(vx,.52,(i%2)*.6-.3); v.material = M(i % 4 === 0 ? C.sculk : '#0f4a4a', {glow: i % 4 !== 0 ? 1 : 0}); v.scale.y = i % 4 === 0 ? 25 : 1; v.position.y = i % 4 === 0 ? .02 : .52; });
        const u = t % 1.3; lab(L,0, u < 1 ? 'Reach: slow, a second' : 'Follow: fast, a third of a second', x, 5.4, 0);
      }},
    stand:{name:'Standing in thought', film:{dur:16, steps:[[0,'Between walks a First stands considering, about twelve seconds on average.'],[6,'Sometimes it listens, head turned to something you can’t hear.'],[11,'A First is old enough that you don’t register as a threat. Walk right up; it carries on.']], cam:t => ({p:kf([[0,6,5,9],[16,-5,5,9]],t), t:V3(0,2.4,0)})}, build(){},
      upd(t,T,L){ f.visible = true; f.position.set(0,.5,0); f.rotation.y = .4; f.userData.play(t < 6 ? 'consider' : t < 11 ? 'listen' : 'idle', t < 6 ? t : t < 11 ? t - 6 : T); pl.visible = t > 10; pl.position.copy(kf([[10,6,1,6],[13,2,1,2.2]],t)); face(pl,0,0); pl.userData.walk(T, t > 10 && t < 13); tear.visible = false; veins.forEach(v => v.visible = false);
        lab(L,0, t < 6 ? 'Considering' : t < 11 ? 'Listening' : 'The First', 0, 5.4, 0); }},
    hurt:{name:'A hurt First phases away', film:{dur:14, steps:[[0,'Hit a First and it does not fight back.'],[2,'It flinches, flickers out of phase…'],[3.2,'…and reappears somewhere up to 16 blocks away. It keeps its distance and carries on.'],[8,'The only thing the First ever attack is an Aberrant Enderman, one of their own the domain took back.']], cam:t => ({p:kf([[0,2,6,12],[14,10,8,16]],t), t:kf([[0,0,2,0],[4,4,2,-3],[14,4,2,-3]],t)})}, build(){},
      upd(t,T,L){ const away = t > 3.2; f.visible = !(t > 2.8 && t < 3.3); f.position.copy(away ? V3(10,.5,-8) : V3(0,.5,0)); face(f, away ? 0 : 3, away ? 0 : 2);
        f.userData.play(t > 1.5 && t < 2.1 ? 'hurt' : t > 2.1 && t < 2.8 ? 'phase_out' : t > 3.2 && t < 3.9 ? 'phase_in' : 'consider', t > 1.5 && t < 2.1 ? t-1.5 : t > 2.1 && t < 2.8 ? t-2.1 : t > 3.2 && t < 3.9 ? t-3.2 : T);
        pl.visible = true; pl.position.set(2.2,1,1.6); face(pl,0,0); pl.userData.walk(T,false); pl.rotation.y += t > 1.3 && t < 1.7 ? .5 : 0;
        showBurst(out, V3(0,2.4,0), (t-2.6)/.6); showBurst(inn, V3(10,2.4,-8), (t-3.1)/.6); tear.visible = false; veins.forEach(v => v.visible = false);
        lab(L,0,'The First', f.position.clone().add(V3(0,5,0))); L[0].hide = !f.visible; lab(L,1,'Up to 16 blocks', 5,1.2,-4); L[1].hide = t < 3.2; }},
    tear:{name:'The pull of a tear', film:{dur:16, steps:[[0,'Dimensional Tears pull at the First.'],[2,'About one wander in three heads for a tear within 32 blocks, instead of anywhere.'],[9,'So tears gather First, and Void Motes gather at the tears. A tear in the Wastes is a sign a village is near.']], cam:t => ({p:kf([[0,-6,6,14],[16,6,6,14]],t), t:V3(3,2.5,-2)})}, build(){},
      upd(t,T,L){ tear.visible = true; tear.userData.anim(T); const k = cl((t-2)/6); f.visible = true; const x = lerp(-5, 6.4, ss(k)), z = lerp(3, -3.6, ss(k)); f.position.set(x,.5,z); face(f, 8, -5); f.userData.play(t > 2 && t < 8 ? 'stretch_walk' : 'consider', t > 2 && t < 8 ? t % 2.6 : T);
        pl.visible = false; veins.forEach(v => v.visible = false); lab(L,0,'Dimensional Tear',8,6.4,-5); lab(L,1,'The First', f.position.clone().add(V3(0,5,0))); }}
  };
  const S = pickScene(s, defs, 'walk', 2); S.cam = {fov:48};
  return S;
};

// The Gatherer carries stray XP to the well.
SC.network_gatherer = () => {
  const s = new TH.Scene(); lights(s,.7,.82); atmos(s,{R:26, y0:-3, h:18, n:110, seed:471, col:'#c6ff6a', top:'#0e1a2a', bot:'#05060c'});
  const vb = new VB(); island(vb,0,0,0,16,(x,z,n,d) => vTop(d,n,.9),472);
  for (let x=-10;x<=-8;x++) for (let z=-2;z<=2;z++) for (let y=1;y<=3;y++) if (x===-10 || Math.abs(z)===2) vb.add(x,y,z, (x+y+z)%4 ? 'end_stone_bricks' : 'cracked_end_stone_bricks');
  vb.build(s);
  for (let i=0;i<4;i++) bx(s,-9.6,1.6+i*.35,-1+i*.6,.2,.2,.2,'#c6ff6a',{glow:1});
  const well = nwWell2(s);
  const g = nwFirst('gatherer'); s.add(g);
  const orbs = [[9,6],[11,-5],[-4,10]].map(([x,z]) => { const m = itemModel('xp-orb',.025); m.position.set(x,.8,z); s.add(m); m.userData.p = V3(x,.8,z); return m; });
  const glow = bx(s,0,0,0,.5,.5,.5,'#c6ff6a',{glow:1,op:.8,add:1});
  const stream = Array.from({length:14}, () => bx(s,0,0,0,.14,.14,.14,'#c6ff6a',{glow:1}));
  const pl = person(); pl.position.set(-6,1,9); s.add(pl);
  const near = itemModel('xp-orb',.025); near.position.set(-5,.8,7.5); s.add(near);
  const pile = [itemModel('sword',.05), itemModel('pickaxe',.05)]; pile.forEach((m,i) => { m.position.set(7 + i*.8, 1, 10); s.add(m); });
  const dorb = itemModel('xp-orb',.022); dorb.position.set(7.4,.8,9); s.add(dorb);
  const P = t => t < 2 ? V3(-7,.5,0) : t < 7 ? kf([[2,-7,.5,0],[7,8,.5,5.4]],t) : t < 8 ? V3(8,.5,5.4) : t < 12.5 ? kf([[8,8,.5,5.4],[12.5,2.6,.5,1.6]],t) : t < 15 ? V3(2.6,.5,1.6) : t < 20 ? kf([[15,2.6,.5,1.6],[20,10,.5,-4.4]],t) : t < 21 ? V3(10,.5,-4.4) : t < 25 ? kf([[21,10,.5,-4.4],[25,2.6,.5,-1.6]],t) : V3(2.6,.5,-1.6);
  return {scene:s, cam:{fov:50}, labels:[{t:'Gatherer', p:V3()},{t:'Stray XP', p:V3(11,2.2,-5)},{t:'Near a player: theirs, left alone', p:V3(-5,2.4,7.5)},{t:'A death drop: never gathered', p:V3(7.4,2.6,9.5)},{t:'', hud:true}],
    film:{dur:30, steps:[
      [0,'A village’s Gatherer looks for stray XP orbs within 32 blocks of its well.'],
      [2,'Only orbs that have lain for two minutes, with no player within 8 blocks, outside any living domain, and never a player’s death drop.'],
      [7,'It takes the orb into its hands, where it glows…'],
      [8.5,'…carries it home…'],
      [12.5,'…and pours it into the well: a stream of green you can watch.'],
      [15,'And again, for as long as strays lie about. Half of what it brings is the well’s gift back to the village.'],
      [25,'A well fed by a Gatherer rests only half as long after answering a Bottle o’ Enchanting: half a day instead of a whole one.']],
      cam(t){ const p = P(t); return {p:V3(p.x*.5 - 2, 12, p.z*.5 + 16), t:V3(p.x*.5, 1.5, p.z*.5)}; }},
    update(T){
      const t = this.ft, p = P(t); well.userData.tick(T);
      g.position.copy(p); const walking = (t > 2 && t < 7) || (t > 8 && t < 12.5) || (t > 15 && t < 20) || (t > 21 && t < 25);
      const tgt = t < 7 ? orbs[0].userData.p : t < 8 ? orbs[0].userData.p : t < 15 ? V3(0,0,0) : t < 21 ? orbs[1].userData.p : V3(0,0,0);
      face(g, tgt.x, tgt.z); g.userData.play(walking ? 'stretch_walk' : (t > 7 && t < 8) || (t > 20 && t < 21) ? 'offering' : 'idle', walking ? t % 2.6 : (t > 7 && t < 8) ? (t-7)*2 : (t > 20 && t < 21) ? (t-20)*2 : T);
      orbs[0].visible = t < 7.6; orbs[1].visible = t < 20.6; orbs.forEach((o,i) => o.position.y = .8 + Math.sin(T*2 + i)*.1);
      const carrying = (t > 7.5 && t < 13) || (t > 20.5 && t < 26);
      glow.visible = carrying; glow.position.copy(p).add(V3(0,2.4,0).add(V3(Math.sin(g.rotation.y)*.6,0,Math.cos(g.rotation.y)*.6))); glow.scale.setScalar(1 + Math.sin(T*6)*.15);
      const pouring = (t > 12.5 && t < 15) || (t > 25 && t < 27.5);
      stream.forEach((m,i) => { const k = ((T*1.5 + i/14) % 1); m.visible = pouring; m.position.copy(glow.position.clone().lerp(V3(0,.4,0), k)); });
      pl.userData.walk(T,false); face(pl,0,0); near.position.y = dorb.position.y = .8 + Math.sin(T*2)*.1;
      W.SC && 0;
      this.labels[0].p.copy(p).add(V3(0,5,0)); this.labels[1].hide = t > 20.6;
      this.labels[4].t = `Poured into the well: ${t > 14 ? (t > 26.5 ? 2 : 1) : 0} orb${t > 26.5 ? 's' : ''}`;
    }};
};

// ---------- The void, death and respawn ----------
const DS = {rd:'reinforced_deepslate', rd2:'reinforced_deepslate', brick:'deepslate_bricks', tile:'deepslate_tiles', pol:'polished_deepslate', black:'black_concrete', cold:'#7fa6ad'};
// A Dead Lattice room as the mod builds it: 9 wide, 17 long and 5 high inside; deepslate brick walls, a tiled ceiling
// (left off here so you can see in), a reinforced shell, two hanging soul lanterns, six cold sculk blocks. A pair's room
// has a cold doorway in each end wall; a city room has one, a mural on the far wall, side columns and a Cracked Vault.
function nwRoom(g, o={}){
  const vb = new VB(), w = 5, l = 9, design = o.design ?? -1, r = rng(o.seed || 77);
  for (let x=-w;x<=w;x++) for (let z=-l;z<=l;z++){
    const edge = Math.abs(x) === w || Math.abs(z) === l;
    vb.add(x,0,z, edge || Math.abs(x) === 4 || Math.abs(z) === 8 ? DS.tile : DS.pol);
    if (edge) for (let y=1;y<=5;y++){ if (o.cut && x === w && y > 1) continue; vb.add(x,y,z, Math.abs(x) === w && Math.abs(z) === l ? DS.tile : DS.brick); }
  }
  const sc = []; for (let i=0;i<6;i++){ const x = Math.floor(r()*7)-3, z = Math.floor(r()*13)-6; sc.push([x,z]); }
  const g2 = new TH.Group(); vb.build(g2); g.add(g2);
  sc.forEach(([x,z]) => bx(g,x,0,z,1.01,1.01,1.01,C.sculk));
  const doors = [];
  for (let side=0; side < (design < 0 ? 2 : 1); side++){
    const z = side === 0 ? -l : l;
    for (let x=-2;x<=2;x++) for (let y=0;y<=4;y++){ if (Math.abs(x) <= 1 && y >= 1 && y <= 3) continue; bx(g,x,y,z,1.01,1.01,1.01,DS.rd); }
    const pane = bx(g,0,2,z,3,3,.6,'#5d8a93',{glow:1}); doors.push(pane);
  }
  for (const x of [-2,2]){ blk(g,'chain',x,5.2,0); blk(g,'soul_lantern',x,4.4,0,{s:1.2}); const pl = new TH.PointLight('#7fe7ff', 1.2, 10); pl.position.set(x,4.2,0); g.add(pl); }
  const murals = [];
  if (design >= 0){
    const MU = [["RRRR.....","R..R..B..","R..R.BB.B","R..R..B.B","RRRR..B.B"],[".B.....B.","..BBBBB..","....B....","..SSSSS..",".SSSSSSS."],["....B....","...BB....","....B....","..RSSSR..","..RRRRR.."]];
    MU.forEach((m,k) => { const mg = new TH.Group(); m.forEach((row,ry) => [...row].forEach((ch,i) => bx(mg,i-4,5-ry,l-.45,1,1,.12, ch === 'R' ? DS.rd2 : ch === 'B' ? DS.black : ch === 'S' ? C.sculk : DS.pol))); mg.visible = k === design; g.add(mg); murals.push(mg); });
    for (let z=-6; z<=6; z+=4) for (let y=1;y<=5;y++) for (const x of [-4,4]) bx(g,x,y,z,1,1,1, design === 2 ? DS.tile : DS.pol);
  }
  g.userData = {doors, murals};
  return g;
}
// A Cracked Vault: its front panel hangs open, so it needs no key.
function nwVault(g){ const v = new TH.Group(); blk(v,'cracked_vault',0,.5,0,{ry:PI}); g.add(v); return v; }

// The Dead Lattice: the city's small frame, a pair's private room, and shifting out of a pocket.
SC.network_dead = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#05060a'); s.fog = new TH.Fog('#05060a', 30, 90); lights(s,.55,.5);
  const defs = {};
  defs.city = {name:'An Ancient City’s small frame', build(g){
      const vb = new VB();
      for (let x=-10;x<=8;x++) for (let z=-14;z<=14;z++) vb.add(x,0,z, hn(x,z,61) > .86 ? C.sculk : hn(x,z,62) > .5 ? 'deepslate_tiles' : 'deepslate_bricks');
      for (let z=-12;z<=12;z++) for (let y=14;y<=21;y++) if (Math.abs(z) >= 11 || y === 14 || y === 21 || (Math.abs(z) >= 9 && y >= 19)) vb.add(-6,y,z,DS.rd2);
      for (let y=1;y<=13;y++) for (const z of [-11,11]) vb.add(-6,y,z,'deepslate_bricks');
      for (let z=-3;z<=3;z++) for (let y=1;y<=6;y++) vb.add(6,y,z,'polished_deepslate');
      vb.build(g);
      for (let z=-1;z<=1;z++) for (let y=0;y<=3;y++){ if (z === 0 && (y === 1 || y === 2)) continue; bx(g,5,y,z,1.01,1.01,1.01,DS.rd); }
      this.pane = bx(g,5,1.5,0,.5,2,1,'#5d8a93',{glow:1});
      this.room = nwRoom(new TH.Group(), {design:0, seed:81}); this.room.position.set(80,0,0); g.add(this.room);
      this.vault = nwVault(this.room); this.vault.position.set(0,.5,7);
      this.pl = person('#6a4fa0'); g.add(this.pl); this.b = burst(g,'#7fe7ff');
      this.loot = ['echo-shard','first-liquid','void-tears','potion-phase'].map(n => { const m = itemModel(n,.05); this.room.add(m); return m; });
    },
    film:{dur:34, steps:[
      [0,'Every Ancient City has a great frame in its centre. The mod leaves it untouched.'],
      [4,'Under it, in a side bay of the lower hall, stands the First’s small frame: reinforced deepslate round a doorway one wide and two tall. Only cities made after the mod is added have one.'],
      [9,'Step in. Each frame leads to that city’s own cold room, and you arrive just inside its one door.'],
      [13,'Nine blocks wide, seventeen long, five high. Two soul lanterns, a little sculk that never spreads, and a mural on the far wall.'],
      [17,'There are three designs. They leave by the frame…'],[19.5,'…a dragon over the island…'],[22,'…one kneels at the well.'],
      [24.5,'A Cracked Vault stands under the mural. It opens once for each player, by hand, with no screen.'],
      [27,'Inside: sculk, candles, bones, maybe an Echo Shard; often chorus, void tears or nether wart; and one time in eight or so, a Potion of Dimensional Phase.'],
      [31,'The door takes you back out beside the city’s frame.']],
      cam(t){ return t < 4 ? {p:kf([[0,14,12,22],[4,12,8,10]],t), t:V3(-4,10,0)} : t < 9.2 ? {p:kf([[4,12,8,10],[9.2,1,3.4,3]],t), t:kf([[4,-2,8,0],[9.2,5,1.6,0]],t)} : t < 31 ? {p:kf([[9.2,82.5,4,-7],[16,82.5,4.2,-5],[24,81.5,3.6,1],[30,81,2.8,3]],t), t:kf([[9.2,80,2.4,4],[16,80,3,9],[24,80,2.5,9],[30,80,1,7]],t)} : {p:V3(1,3.4,4), t:V3(4,1.5,0)}; }},
    upd(t,T,L){ const d = defs.city;
      const inRoom = t > 9.4 && t < 31;
      const P = !inRoom ? (t < 31 ? kf([[0,-2,.5,6],[5,-2,.5,6],[9,4.4,.5,0]],t) : V3(3.6,.5,0)) : kf([[9.4,80,.5,-7.4],[13,80,.5,-3],[24,80,.5,5.6],[28,80,.5,5.6],[30.5,80,.5,-7.6]],t);
      d.pl.position.copy(P); d.pl.rotation.y = inRoom ? (t > 28 ? PI : 0) : t > 31 ? -PI/2 : PI/2; d.pl.userData.walk(T, (t > 5 && t < 9) || (t > 9.4 && t < 24) || (t > 28 && t < 30.5));
      showBurst(d.b, t < 20 ? V3(4.6,1.6,0) : V3(4,1.6,0), t < 20 ? (t-8.9)/.8 : (t-30.8)/.8);
      const des = t < 19.5 ? 0 : t < 22 ? 1 : 2; d.room.userData.murals.forEach((m,i) => m.visible = i === des);
      d.loot.forEach((m,i) => { m.visible = t > 26.5; m.position.set(-1.2 + i*.8, 1.6 + Math.sin(T*2+i)*.08, 6.2); m.rotation.y = T; });
      if (!inRoom && t < 31){ lab(L,0,'The great frame: untouched',-6,23,0); lab(L,1,'The First’s small frame',5,4.8,0); L[1].hide = t < 3.5; L[2].hide = true; L[3].hide = true; }
      else if (inRoom){ L[0].hide = L[1].hide = true; lab(L,2,['Mural: they leave by the frame','Mural: a dragon over the island','Mural: one kneels at the well'][des],80,7,9); L[2].hide = t < 16.5; lab(L,3, t < 26.5 ? 'Cracked Vault' : 'Phase potion: 12% · chorus, tears or wart: 30% · sculk, candles, bones, echo shard', 80,2.6,7); L[3].hide = t < 24; }
      else { lab(L,1,'Back beside the city’s frame',4,4.6,0); L[0].hide = L[2].hide = L[3].hide = true; }
    }};
  defs.pair = {name:'An echo-tuned pair’s room', build(g){
      const vb = new VB(); island(vb,0,-8,-34,6,(x,z,n) => n > .9 ? C.chorus : C.es,83); island(vb,0,-8,34,6,(x,z,n) => n > .92 ? C.chorus : C.es,84); vb.build(g);
      this.ga = nwGate({seed:3}); this.ga.position.set(0,-6.2,-31); g.add(this.ga); this.gb = nwGate({seed:4}); this.gb.position.set(0,-6.2,31); this.gb.rotation.y = PI; g.add(this.gb);
      [this.ga,this.gb].forEach(x => x.userData.set({paneCol:'#1f6d73'}));
      this.room = nwRoom(new TH.Group(), {design:-1, seed:85, cut:true}); this.room.position.set(0,6,0); g.add(this.room);
      this.pl = person(); g.add(this.pl); this.pearl = (() => { const p = itemModel('pearl',.025); g.add(p); return p; })(); this.b1 = burst(g,'#7fe7ff'); this.b2 = burst(g,'#7fe7ff');
      this.fork = itemModel('tuning-fork',.06); this.shard = itemModel('echo-shard',.05); g.add(this.fork, this.shard);
    },
    film:{dur:30, steps:[
      [0,'Strike one half of a pair with the Tuning Fork, an Echo Shard in your other hand. The shard is spent and the pair is tuned to the Dead Lattice.'],
      [5,'Now a pearl at either half, in the End, takes you into a private room of the pair’s own, built the first time anyone goes in.'],
      [10,'You arrive just inside that half’s door. The room is the same shape as a city’s, with a cold doorway in each end wall.'],
      [15,'Each door leads back out to its own half, so the room also joins the two.'],
      [22,'Out by the far door, beside the other half. Rooms keep what you leave in them, and every pair’s room is its own, 1,024 blocks from the next.']],
      cam(t){ return t < 9.5 ? {p:kf([[0,8,-2,-24],[9.5,6,-3,-22]],t), t:V3(0,-6,-31)} : t < 22 ? {p:kf([[9.5,9,14,-14],[16,10,15,0],[21.9,9,14,12]],t), t:kf([[9.5,0,6,-6],[21.9,0,6,6]],t)} : {p:kf([[22,7,-2,22],[30,8,0,20]],t), t:V3(0,-6,31)}; }},
    upd(t,T,L){ const d = defs.pair; d.ga.userData.tick(T); d.gb.userData.tick(T);
      const P = t < 9.6 ? V3(2.2,-6.5,-27) : t < 21.8 ? kf([[9.6,0,6.5,-7.4],[12,0,6.5,-6],[20.5,0,6.5,7],[21.8,0,6.5,8.2]],t) : kf([[22,0,-6.5,28],[24,1.6,-6.5,26]],t);
      d.pl.position.copy(P); d.pl.rotation.y = t < 9.6 ? PI + .4 : t < 21.8 ? 0 : 0; if (t < 9.6) face(d.pl,0,-31); d.pl.userData.walk(T, (t > 12 && t < 21.8) || (t > 22 && t < 24));
      d.fork.visible = t < 4.5; d.fork.position.copy(hand(d.pl)); d.fork.rotation.z = t > 2 && t < 3 ? Math.sin(T*20)*.6 : 0;
      d.shard.visible = t < 3; d.shard.position.copy(hand(d.pl,-.45)); d.shard.rotation.y = T;
      if (t > 2.6 && t < 4.4) [d.ga,d.gb].forEach(x => x.userData.set({paneCol: Math.sin(T*14) > 0 ? '#77f0e6' : '#1f6d73'})); else [d.ga,d.gb].forEach(x => x.userData.set({paneCol:'#1f6d73'}));
      d.pearl.visible = t > 6.5 && t < 8; d.pearl.position.copy(kf([[6.5,2,-5,-27.5],[8,0,-6,-31]],t));
      showBurst(d.b1, V3(0,-6,-31), (t-8)/.8); showBurst(d.b2, V3(0,-6,31), (t-21.8)/.8);
      lab(L,0,'Half A',0,-3.6,-31); lab(L,1,'Half B',0,-3.6,31); lab(L,2,'Door to half A',0,11,-9); L[2].hide = t < 10; lab(L,3,'Door to half B',0,11,9); L[3].hide = t < 10;
    }};
  defs.out = {name:'Shifting out of a pocket', build(g){
      this.room = nwRoom(new TH.Group(), {design:-1, seed:88, cut:true}); g.add(this.room);
      const vb = new VB(); nwGround(vb,-10,10,-10,10,0,(x,z) => hn(x,z,9) > .9 ? 'moss_block' : C.grass, C.dirt); const og = new TH.Group(); vb.build(og); og.position.set(70,0,0); g.add(og); this.og = og;
      this.pl = person(); g.add(this.pl); this.pot = itemModel('potion-phase',.05); g.add(this.pot);
      this.smoke = Array.from({length:10}, (_,i) => spr(g,'large_smoke',.5,'#c8c8d0',{f:i, op:.7})); this.b = burst(g,'#b77dff');
    },
    film:{dur:26, steps:[
      [0,'A pocket of the Dead Lattice counts as End-tier, but it has no place of its own in the End.'],
      [3,'So a Potion of Dimensional Phase drunk inside measures from where you came in. Up has nowhere to go: smoke, a hiss, and the potion is spent.'],
      [10,'Sneak as you drink and you shift down, as if from the End above the spot you entered by.'],
      [15,'In by a half at End 48,000, −16,000: out in the Overworld at 6,000, −2,000. In by a city’s frame: out near that city.'],
      [21,'Spatial Anchoring works the same way, keeping X and Z instead of dividing them.']],
      cam(t){ return t < 15 ? {p:kf([[0,6,9,-4],[14.8,5,8,4]],t), t:V3(0,2,0)} : {p:V3(76,6,7), t:V3(70,1.5,0)}; }},
    upd(t,T,L,dt){ const d = defs.out;
      const out = t > 15; d.pl.position.copy(out ? V3(70,.5,0) : V3(0,.5,0)); d.pl.rotation.y = .6; d.pl.userData.walk(T,false);
      const sneak = t > 10 && t < 15; d.pl.scale.y = sneak ? .88 : 1;
      const drinking = (t > 3.5 && t < 5.5) || (t > 11 && t < 13.5); d.pot.visible = drinking; d.pot.position.copy(hand(d.pl,.2,1.7,.3)); d.pot.rotation.z = 1.2;
      d.smoke.forEach((m,i) => { const k = (t - 5.5 - i*.08); m.visible = k > 0 && k < 1.6; m.position.set(Math.sin(i*2.1)*.5, 2 + k*1.4, Math.cos(i*1.7)*.5); m.material.opacity = .7*(1-k/1.6); });
      showBurst(d.b, out ? V3(70,1.5,0) : V3(0,1.5,0), out ? (t-15)/.8 : (t-13.6)/.8);
      L[4].t = t < 5.5 ? 'In a pocket · came in at End 48,000, −16,000' : t < 10 ? 'Up: fizzled, potion spent' : t < 15 ? 'Sneaking: down, from the End above where you came in' : 'Overworld 6,000, −2,000 (End ÷ 8)';
      lab(L,1, out ? 'On the surface' : 'Pocket', out ? V3(70,3,0) : V3(0,3.2,0));
    }};
  const S = pickScene(s, defs, 'city', 5); S.labels[4].hud = true; S.cam = {fov:52};
  const pk = S.pick; S.pick = k => { S.labels[4].t = ''; pk(k); };
  return S;
};

// The void-tear sea: falling in, riding a Drifter over it, a shallow seep, an Anchored item.
SC.network_fall = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#0b0716'); s.fog = new TH.Fog('#0b0716', 40, 120); lights(s,.7,.8);
  const sea = nwSea(s,-.5,260,12,501);
  const defs = {};
  defs.fall = {name:'Falling into the void', build(g){
      const vb = new VB(); island(vb,0,12,0,7,(x,z,n) => n > .93 ? C.chorus : C.es,502); vb.build(g);
      const og = new TH.Group(), ov = new VB(); nwGround(ov,-12,12,-12,12,0,(x,z) => hn(x,z,5) > .9 ? 'moss_block' : C.grass, C.dirt); ov.build(og);
      for (const [x,z] of [[-6,-5],[5,-7],[-8,6]]){ const tv = new VB(); for (let y=1;y<=5;y++) tv.add(x,y,z,'oak_log'); for (let dx=-2;dx<=1;dx++) for (let dz=-2;dz<=1;dz++) for (let y=5;y<=7;y++) if (!(y === 7 && (Math.abs(dx + .5) > 1 || Math.abs(dz + .5) > 1))) tv.add(x+dx+.5,y,z+dz+.5,'azalea_leaves'); tv.build(og); }
      og.position.set(0,-60,0); g.add(og); this.og = og;
      this.sky = bx(g,0,-40,0,60,.1,60,'#8fb4e8',{flat:1}); this.sky.visible = false;
      this.pl = person(); g.add(this.pl); this.sp = burst(g,'#b77dff');
    },
    film:{dur:26, steps:[
      [0,'Below the islands lies the void-tear ocean. Step off an edge and you fall into it.'],
      [5,'It is not a death. The tears carry you to the Overworld at your End position divided by eight, and you come up on the surface.'],
      [12,'From End 48,000, −16,000 you arrive at Overworld 6,000, −2,000: a long way from a base at 200, 150.'],
      [18,'That landing is the price of the fall. Your items come with you, and nothing is spent.']],
      cam(t){ return t < 11 ? {p:kf([[0,16,18,18],[5,12,10,14],[10.8,8,2,10]],t), t:kf([[0,4,12,0],[5,7,4,0],[10.8,7,-1,0]],t)} : {p:kf([[11,10,-50,14],[26,-8,-50,16]],t), t:V3(0,-58,0)}; }},
    upd(t,T,L){ const d = defs.fall;
      const P = t < 3.5 ? kf([[0,-2,12.5,0],[3.5,6.6,12.5,0]],t) : t < 9.8 ? V3(7.4 + (t-3.5)*.15, 12.5 - 9.8*(t-3.5)*(t-3.5)/4.5, 0) : V3(0,-59.5,1);
      d.pl.position.copy(P); d.pl.rotation.y = t < 9.8 ? PI/2 : .3; d.pl.userData.walk(T, t < 3.5);
      d.pl.visible = !(t > 9.8 && t < 11);
      showBurst(d.sp, t < 10.5 ? V3(8.3,0,0) : V3(0,-58.5,1), t < 10.5 ? (t-9.6)/.9 : (t-11)/.8);
      L[4].t = t < 11 ? 'End 48,000, −16,000' : 'Overworld 6,000, −2,000 · home at 200, 150 is 6,100 blocks away';
      lab(L,0,'Void-tear sea',14,1,-6); L[0].hide = t > 11; lab(L,1,'Surfaced in the Overworld',0,-56,1); L[1].hide = t < 11.5;
    }};
  defs.ride = {name:'Riding a Void Drifter', build(g){
      this.big = drifterModel(); g.add(this.big); this.small = drifterModel(); this.small.scale.setScalar(.45); g.add(this.small);
      this.r1 = person('#c0503a'); g.add(this.r1); this.r2 = person('#3a8a50'); g.add(this.r2); this.sp = burst(g,'#b77dff');
    },
    film:{dur:22, steps:[
      [0,'One mount is let through. A large Void Drifter carries its rider over the tears untouched…'],
      [6,'…for as long as the rider’s head stays above the surface.'],
      [10,'A rider on a small Drifter sits under the surface. Head under: taken home like anyone on foot.'],
      [16,'Any other mount that wanders in carries its riders down with it, even if their feet were dry.']],
      cam(t){ return {p:kf([[0,-6,5,16],[22,10,6,14]],t), t:kf([[0,-2,0,0],[22,8,0,-2]],t)}; }},
    upd(t,T,L){ const d = defs.ride;
      const x1 = -10 + t*1.1; d.big.position.set(x1,-.3 + Math.sin(T*1.2)*.08,0); d.big.rotation.y = PI/2; if (d.big.userData.anim) d.big.userData.anim(T);
      d.r1.position.set(x1,.05,0); d.r1.rotation.y = PI/2;
      const x2 = -6 + t*.9; d.small.position.set(x2,-1.2,-5); d.small.rotation.y = PI/2; if (d.small.userData.anim) d.small.userData.anim(T);
      d.r2.visible = t < 12.4; d.r2.position.set(x2,-2.4 + (t > 10 ? -(t-10)*.4 : 0),-5); d.r2.rotation.y = PI/2;
      showBurst(d.sp, V3(x2+.3*(12.4-10),-.5,-5), (t-12.2)/.9);
      lab(L,0,'Large Void Drifter: head above, spared', V3(x1,3,0)); lab(L,1, t < 12.4 ? 'Small Drifter: head under' : 'Taken home', V3(x2,1.6,-5)); L[1].hide = t < 9.5;
      L[4].t = '';
    }};
  defs.pool = {name:'A shallow seep', build(g){
      const vb = new VB();
      for (let x=-8;x<=8;x++) for (let z=-4;z<=4;z++){ const hole = x > 3 && x < 7 && Math.abs(z) < 2; if (hole) continue; vb.add(x,4,z, (x+z)%3 ? C.pur : C.pur2); }
      vb.build(g);
      const tm = new TH.MeshBasicMaterial({map:tearTex(1), color:'#3fe6d2'}); this.pool = []; for (let x=-4;x<=-2;x++) for (let z=-1;z<=0;z++){ const m = new TH.Mesh(new TH.BoxGeometry(1,.12,1), tm); m.position.set(x,4.45,z); g.add(m); this.pool.push(m); }
      this.pl = person(); g.add(this.pl); this.sp = burst(g,'#b77dff'); this.drips = Array.from({length:8}, (_,i) => spr(g,'dripping_water',.25,'#7fe8d8',{f:i}));
    },
    film:{dur:20, steps:[
      [0,'A Decaying City’s floor seeps void tears in places, one block deep with solid purpur under them.'],
      [3,'A shallow pool like that is only wet. There is nothing under it to fall into.'],
      [10,'Where the floor has fallen away and there is open void below, the tears take you as usual.']],
      cam(t){ return {p:kf([[0,-6,10,10],[20,8,10,10]],t), t:V3(0,4,0)}; }},
    upd(t,T,L){ const d = defs.pool;
      const P = t < 9 ? kf([[0,-7,4.5,-.5],[9,1,4.5,-.5]],t) : t < 12.5 ? kf([[9,1,4.5,-.5],[12.5,5,4.5,-.5]],t) : V3(5,4.5 - (t-12.5)*3,-.5);
      d.pl.position.copy(P); d.pl.rotation.y = PI/2; d.pl.userData.walk(T, t < 12.5); d.pl.visible = t < 14.5;
      d.drips.forEach((m,i) => { const k = (T*1.4 + i/8) % 1, on = P.x > -4.6 && P.x < -1.2; m.visible = on; m.position.set(P.x + Math.sin(i*2)*.3, 5.2 - k*.8, P.z + Math.cos(i*3)*.3); });
      showBurst(d.sp, V3(5,-.3,-.5), (t-14.2)/.9);
      lab(L,0,'Shallow seep: only wet',-3,6,-.5); lab(L,1,'Open void below',5,6,-.5); L[1].hide = t < 9; L[4].t = '';
    }};
  defs.anchored = {name:'An Anchored item', build(g){
      const vb = new VB(); island(vb,-6,6,0,5,(x,z,n) => C.es,503); vb.build(g);
      this.a = itemModel('sword',.07); this.b = itemModel('pickaxe',.07); g.add(this.a, this.b); this.sp = burst(g,'#b77dff');
    },
    film:{dur:24, steps:[
      [0,'Drop two tools off an island: an ordinary pickaxe and a sword smithed with the Anchored upgrade.'],
      [5,'The pickaxe is gone into the tears.'],
      [7,'The Anchored sword sinks, then rises back through them at a little over a block a second…'],
      [14,'…and floats on the surface, where you can pick it up. In the End it never despawns.']],
      cam(t){ return {p:kf([[0,6,9,14],[24,12,6,12]],t), t:kf([[0,0,4,0],[24,4,0,0]],t)}; }},
    upd(t,T,L){ const d = defs.anchored;
      const ya = t < 2 ? 7 : t < 5 ? 7 - (t-2)*(t-2)*1.6 : t < 7 ? Math.max(-5, 7 - 14.4 - (t-5)*2) : t < 14 ? lerp(-5,-.2,ss((t-7)/7)) : -.2 + Math.sin(T*1.5)*.08;
      d.a.position.set(t < 2 ? -1 : -1 + Math.min(3,(t-2))*1.4, ya, 0); d.a.rotation.set(0,T*.6,t > 14 ? PI/2 : 0);
      const yb = t < 2 ? 7 : 7 - (t-2)*(t-2)*1.6; d.b.visible = yb > -1.2; d.b.position.set(t < 2 ? -1.5 : -1.5 + Math.min(3,(t-2))*1.1, yb, 1.4); d.b.rotation.y = T;
      showBurst(d.sp, V3(1.8,-.3,1.4), (t-4.2)/.8);
      lab(L,0,'Anchored sword',d.a.position.clone().add(V3(0,1.2,0))); lab(L,1,'Ordinary pickaxe: lost',d.b.position.clone().add(V3(0,1.2,0))); L[1].hide = !d.b.visible; L[4].t = '';
    }};
  const S = pickScene(s, defs, 'fall', 5); S.labels[4].hud = true; S.cam = {fov:52};
  const up = S.update; S.update = (T,dt) => { sea.userData.tick(T); up(T,dt); };
  return S;
};

// The End Respawn Anchor: charging it, dying with it charged, uncharged, and a bottle of void tears.
function nwAnchor(){
  const g = new TH.Group(); blk(g,'end_respawn_anchor',0,.5,0);
  const faces = []; for (const [x,z,ry] of [[0,.505,0],[0,-.505,0],[.505,0,PI/2],[-.505,0,PI/2]]){ const f = bx(g,x,.5,z,.5,.5,.02,'#1f2a30'); f.rotation.y = ry; faces.push(f); }
  const pips = [0,1,2,3].map(i => bx(g,-.3 + i*.2,1.03,0,.12,.04,.12,'#25303a'));
  g.userData.set = n => { pips.forEach((p,i) => p.material = M(i < n ? '#5ff2d6' : '#25303a', i < n ? {glow:1} : undefined)); faces.forEach(f => { f.visible = n > 0; f.material = M('#2a8f80', {glow:1, op:.55}); }); };
  g.userData.set(0); return g;
}
SC.network_anchor = () => {
  const s = new TH.Scene(); lights(s,.75,.8); atmos(s,{R:26, y0:-4, h:18, n:90, seed:511, col:'#7cf0d8', top:'#120d22', bot:'#06050c'});
  const vb = new VB(); island(vb,0,0,0,9,(x,z,n) => n > .9 ? C.sculk : C.es,512); island(vb,40,0,0,8,(x,z,n) => n > .92 ? C.chorus : C.es2,513); vb.build(s);
  const anc = nwAnchor(); anc.position.set(0,.5,0); anc.scale.setScalar(1.4); s.add(anc);
  const pl = person(); s.add(pl); const ghost = burst(s,'#5ff2d6'), b2 = burst(s,'#5ff2d6');
  const em = endermanModel('#120d1a','#c58cff'); em.position.set(43,.5,-2); s.add(em);
  const kit = ['sword','pickaxe','eye','first-liquid','echo-shard','diamond'].map(n => { const m = itemModel(n,.05); s.add(m); return m; });
  const sculk = bx(s,0,0,0,.4,.4,.4,C.sculk), bottle = itemModel('first-liquid',.05), mote = itemModel('mote',.05), tears = itemModel('void-tears',.05); s.add(bottle, mote, tears);
  const orbs = Array.from({length:8}, () => { const m = itemModel('xp-orb',.016); s.add(m); return m; });
  const souls = Array.from({length:10}, (_,i) => spr(s,'soul_fire_flame',.22,'#ffffff',{f:i}));
  const defs = {};
  const base = (t,T) => { em.visible = false; kit.forEach(m => m.visible = false); [sculk,bottle,mote,tears].forEach(m => m.visible = false); orbs.forEach(o => o.visible = false); souls.forEach((m,i) => { const k = (T*.5 + i/10) % 1; m.position.set(Math.sin(i*2.3)*.5, 1.6 + k*1.2, Math.cos(i*1.9)*.5); }); };
  defs.charge = {name:'Charging it', build(){},
    film:{dur:30, steps:[
      [0,'Use the anchor with an empty hand to wake there. It is a respawn point in any dimension and never explodes.'],
      [3,'Its charges do not pay for waking. They pay for a death. It holds four.'],
      [5,'Sculk: one block, one charge. Seeped Sculk does not count.'],
      [10,'Sneak with an empty hand to pour in experience: 100 points a charge.'],
      [16,'First Liquid or Bottled Void Motes are the slow fuel: four bottles a charge, and you get the glass bottles back.'],
      [26,'Full. It will spend all four at once.']],
      cam:t => ({p:kf([[0,6,5,8],[30,-6,5,8]],t), t:V3(0,1.2,0)})},
    upd(t,T,L){ base(t,T);
      pl.visible = true; pl.position.set(2,.5,2); face(pl,0,0); pl.scale.y = t > 10 && t < 16 ? .88 : 1; pl.userData.walk(T,false);
      const n = (t > 6.5 ? 1 : 0) + (t > 13 ? 1 : 0) + (t > 21 ? 1 : 0) + (t > 25.5 ? 1 : 0); anc.userData.set(n); souls.forEach(m => m.visible = n > 0);
      sculk.visible = t > 5 && t < 6.5; sculk.position.copy(hand(pl).lerp(V3(0,1.6,0), cl((t-5.6)/.9)));
      orbs.forEach((o,i) => { const k = ((t-10)*1.2 + i/8) % 1; o.visible = t > 10 && t < 13; o.position.copy(V3(2,1.4,2).lerp(V3(0,1.5,0), k)); });
      const pours = t > 16 && t < 26 ? Math.floor((t-16)/1.25) : -1; bottle.visible = pours >= 0 && pours < 4; mote.visible = pours >= 4 && pours < 8; [bottle,mote].forEach(m => { m.position.copy(hand(pl)); m.rotation.z = ((t-16) % 1.25) < .5 ? .9 : 0; });
      showBurst(ghost, V3(0,1.6,0), Math.max((t-6.5)/.6, -1) > 0 && t < 7.2 ? (t-6.5)/.6 : t > 13 && t < 13.6 ? (t-13)/.6 : t > 21 && t < 21.6 ? (t-21)/.6 : t > 25.5 && t < 26.1 ? (t-25.5)/.6 : -1);
      lab(L,0,`End Respawn Anchor · ${n} of 4 charges`,0,3.2,0); lab(L,1, t < 5 ? 'Respawn point set' : t < 10 ? 'Sculk' : t < 16 ? 'XP: 100 points a charge' : pours < 4 ? `First Liquid: ${Math.max(0,pours)+1} of 4` : `Bottled Void Motes: ${Math.min(4,pours-3)} of 4`, hand(pl).add(V3(0,1,0)));
    }};
  defs.death = {name:'Dying with it charged', build(){},
    film:{dur:28, steps:[
      [0,'The anchor is charged and set. You are on an island forty blocks away, carrying everything.'],
      [4,'You die there.'],
      [6,'Everything you carried is returned to the anchor, not dropped where you fell.'],
      [12,'Every charge is spent at once, with the anchor’s depleting sound.'],
      [15,'You wake at the anchor. The items wait there and do not despawn.'],
      [21,'A grave mod or another handler that keeps your drops wins; the anchor steps aside.']],
      cam:t => ({p:kf([[0,46,8,12],[5,40,10,16],[8,20,12,20],[14,4,6,10],[28,-4,6,9]],t), t:kf([[0,42,1,0],[5,40,1,0],[8,20,1,0],[14,0,1,0],[28,0,1,0]],t)})},
    upd(t,T,L){ base(t,T);
      em.visible = t < 8; em.position.set(43,.5,-2); face(em,40,1);
      pl.visible = t < 4.6 || t > 15; pl.position.copy(t < 15 ? V3(40,.5,1) : V3(1.8,.5,1.8)); pl.rotation.z = t > 4 && t < 4.6 ? (t-4)*2 : 0; face(pl, t < 15 ? 43 : 0, t < 15 ? -2 : 0); pl.userData.walk(T,false);
      anc.userData.set(t < 12 ? 4 : 0); souls.forEach(m => m.visible = t < 12);
      showBurst(ghost, V3(40,1.4,1), (t-4.4)/.8); showBurst(b2, V3(0,1.6,0), (t-12)/.8);
      kit.forEach((m,i) => { m.visible = t > 4.6; const k = ss(cl((t-6-i*.4)/3)), dest = V3(-1.4 + (i%3)*1.4, 1.6 + Math.sin(T*2+i)*.08, 1.4 + Math.floor(i/3)*.8);
        const arc = V3(40,1.5,1).lerp(dest,k); arc.y += Math.sin(k*PI)*8; m.position.copy(arc); m.rotation.y = T + i; });
      lab(L,0,`End Respawn Anchor · ${t < 12 ? 4 : 0} of 4 charges`,0,3.2,0); lab(L,1,'Where you fell: nothing left',40,3,1); L[1].hide = t < 8 || t > 15;
    }};
  defs.empty = {name:'Uncharged', build(){},
    film:{dur:16, steps:[
      [0,'An uncharged anchor protects nothing: it is only a place to wake.'],
      [3,'Die on that far island and your things drop where you fell, as usual.'],
      [8,'You wake at the anchor and walk back for them. Setting the anchor never touches the sleep timer, so phantoms still come.']],
      cam:t => ({p:kf([[0,46,8,12],[7,40,10,16],[16,10,14,22]],t), t:kf([[0,42,1,0],[7,40,1,0],[16,14,1,0]],t)})},
    upd(t,T,L){ base(t,T); anc.userData.set(0); souls.forEach(m => m.visible = false);
      em.visible = t < 6; face(em,40,1);
      pl.visible = t < 3.6 || t > 8; pl.position.copy(t < 8 ? V3(40,.5,1) : V3(1.8,.5,1.8)); pl.rotation.z = t > 3 && t < 3.6 ? (t-3)*2 : 0; pl.userData.walk(T,false);
      showBurst(ghost, V3(40,1.4,1), (t-3.4)/.8);
      kit.forEach((m,i) => { m.visible = t > 3.6; m.position.set(39 + (i%3)*.9, .8 + Math.sin(T*2+i)*.08, .4 + Math.floor(i/3)*.9); m.rotation.y = T + i; });
      lab(L,0,'Uncharged anchor',0,3.2,0); lab(L,1,'Your things, where you fell',40,2.6,1); L[1].hide = t < 4;
    }};
  defs.tears = {name:'A bottle of void tears', build(){},
    film:{dur:16, steps:[
      [0,'Far from home and in trouble, drink a bottle of void tears.'],
      [3,'It sends you to your spawn point, the anchor, at once: a panic escape.'],
      [8,'It is not a death. Nothing is dropped and the anchor keeps every charge.']],
      cam:t => ({p:kf([[0,46,6,10],[5,40,8,14],[8,6,6,10],[16,-4,6,9]],t), t:kf([[0,40,1.5,0],[5,40,1.5,0],[8,0,1.2,0],[16,0,1.2,0]],t)})},
    upd(t,T,L){ base(t,T); anc.userData.set(3); souls.forEach(m => m.visible = true);
      pl.visible = t < 4.4 || t > 5; pl.position.copy(t < 5 ? V3(40,.5,1) : V3(1.8,.5,1.8)); pl.rotation.z = 0; face(pl, t < 5 ? 46 : 0, 0); pl.userData.walk(T,false);
      tears.visible = t > 1.4 && t < 4.4; tears.position.copy(hand(pl,.2,1.7,.3)); tears.rotation.z = 1.2;
      showBurst(ghost, V3(40,1.4,1), (t-4.2)/.6); showBurst(b2, V3(1.8,1.4,1.8), (t-5)/.7);
      lab(L,0,'End Respawn Anchor · 3 of 4 charges, kept',0,3.2,0); lab(L,1,'Bottle of Void Tears',40,3,1); L[1].hide = t < 1 || t > 4.4;
    }};
  const S = pickScene(s, defs, 'charge', 2); S.cam = {fov:50};
  return S;
};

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

// Phantom wings on a person: two pale membranes on the back. open(k) 0..1.
function nwWings(p){ const ws = [-1,1].map(sx => { const w = new TH.Group(); w.position.set(sx*.2,1.45,-.2); const m = new TH.Mesh(new TH.BoxGeometry(1.6,.04,.9), new TH.MeshLambertMaterial({color:'#b9c7cf', transparent:true, opacity:.8})); m.position.set(sx*.8,0,-.2); w.add(m); p.add(w); return w; });
  p.userData.wings = k => ws.forEach((w,i) => { w.visible = k > .01; w.rotation.z = (i ? -1 : 1)*(1-k)*1.2; w.scale.setScalar(Math.max(.01,k)); }); p.userData.wings(0); }
// Potion of Ascent: from the Overworld, under a roof, in the Nether, and over a domain.
SC.network_ascent = () => {
  const s = new TH.Scene(); lights(s,.85,.9);
  const pl = person(); s.add(pl); nwWings(pl);
  const pot = nwItem('potion-ascent',.05); s.add(pot);
  const b = burst(s,'#cfe3ff');
  const defs = {};
  const hudY = (L, y, extra) => { L[3].t = `Y ${Math.round(y)}${extra ? '  ·  ' + extra : ''}`; };
  defs.over = {name:'Overworld', build(g){
      const vb = new VB(); nwGround(vb,-14,60,-8,8,0,(x,z) => hn(x,z,7) > .9 ? 'moss_block' : C.grass, C.dirt); vb.build(g);
      this.cl = cloudBoxes(g, 40, 30, 32, '#ffffff', .55, 601, 0);
      g.userData.bg = skyBg('#6b93d6','#bcd4f0');
    },
    film:{dur:30, steps:[
      [0,'Drink a Potion of Ascent standing in a field at Y 64. (Heights here are drawn a quarter size.)'],
      [2,'A hidden Levitation lifts you about thirty blocks a second, to the cloud layer at Y 192 and forty above it: Y 232.'],
      [8,'At the top the phantom wings open. They use the same flag an elytra does, so your chestplate stays on.'],
      [11,'Glide. There is no fall damage while the effect lasts, ninety seconds for a plain potion.'],
      [19,'When it runs out in the air, Slow Falling takes over and carries you down.'],
      [26,'It ends the moment you touch down.']],
      cam:t => { const p = defs.over.P(t); return {p:V3(p.x - 6, p.y + 4, 22), t:V3(p.x + 2, p.y + 1, 0)}; }},
    P(t){ return t < 2 ? V3(0,.5,0) : t < 7.6 ? V3(0, .5 + Math.min(42, (t-2)*7.5), 0) : t < 19 ? V3((t-7.6)*3, 42.5 - (t-7.6)*1.2, 0) : V3(34.2 + (t-19)*.6, Math.max(.5, 28.8 - (t-19)*4.2), 0); },
    upd(t,T,L){ const d = defs.over; s.background = d.g.userData.bg; s.fog = null;
      const p = d.P(t); pl.position.copy(p); pl.rotation.set(t > 7.6 && t < 19 ? .9 : 0, PI/2, 0); pl.userData.walk(T,false);
      pl.userData.wings(t > 7.6 && t < 19 ? cl((t-7.6)/.6) : 0);
      pot.visible = t > .4 && t < 2; pot.position.copy(hand(pl,.2,1.7,.3)); pot.rotation.z = 1.2; showBurst(b, V3(0,1.5,0), (t-2)/.8);
      const Y = 64 + (p.y - .5)*4; hudY(L, Y, t < 2 ? 'drinking' : t < 7.6 ? 'launch' : t < 19 ? `Ascent ${clock(Math.max(0, 90 - (t-7.6)*8))} left (sped up)` : p.y > .6 ? 'Slow Falling' : 'touched down');
      lab(L,0,'Cloud layer · Y 192',-6,33.5,-6); lab(L,1,'Y 232: cloud + 40',3,44,0); L[1].hide = t < 6;
    }};
  defs.roof = {name:'Under a roof', build(g){
      const vb = new VB(); nwGround(vb,-8,12,-6,6,0,(x,z) => hn(x,z,4) > .8 ? 'cobblestone' : 'stone','dirt'); for (let x=-4;x<=4;x++) for (let z=-3;z<=3;z++) vb.add(x,6,z,'oak_planks'); for (const [x,z] of [[-4,-3],[4,-3],[-4,3],[4,3]]) for (let y=1;y<=5;y++) vb.add(x,y,z,'oak_log'); vb.build(g);
      g.userData.bg = skyBg('#6b93d6','#bcd4f0');
    },
    film:{dur:18, steps:[
      [0,'Drink it with a roof over your head.'],
      [2,'The launch starts, hits the ceiling and stops climbing.'],
      [4,'After a second without climbing it gives up. The wings still open, and there is still no fall damage.'],
      [9,'Walk out from under it and glide off whatever edge you like. In the Nether, which has a ceiling, Ascent never launches at all.']],
      cam:t => ({p:kf([[0,9,6,14],[18,14,8,14]],t), t:kf([[0,0,3,0],[18,8,2,0]],t)})},
    upd(t,T,L){ const d = defs.roof; s.background = d.g.userData.bg; s.fog = null;
      const y = t < 2 ? .5 : t < 3 ? .5 + (t-2)*3.7 : 4.2; const x = t < 9 ? 0 : (t-9)*1.5;
      pl.position.set(x, t < 9 ? y : Math.max(.5, 4.2 - (t-9)*.9), 0); pl.rotation.set(0, PI/2, 0); pl.userData.walk(T, false);
      pl.userData.wings(t > 4 ? cl((t-4)/.6) : 0); pot.visible = t > .4 && t < 2; pot.position.copy(hand(pl,.2,1.7,.3)); pot.rotation.z = 1.2;
      showBurst(b, V3(0,5.4,0), (t-3)/.6);
      hudY(L, 64 + (pl.position.y - .5), t < 2 ? 'drinking' : t < 4 ? 'launch: stalled against the roof' : 'wings, no launch');
      lab(L,0,'Ceiling',0,7.2,0); L[1].hide = true;
    }};
  defs.nether = {name:'In the Nether', build(g){
      const vb = new VB(); for (let x=-8;x<=2;x++) for (let z=-4;z<=4;z++) for (let y=-14;y<=0;y++) vb.add(x,y,z, hn(x,y,z) > .8 ? 'soul_soil' : 'netherrack'); for (let x=3;x<=24;x++) for (let z=-4;z<=4;z++) vb.add(x,-14,z, (x+z)%4 ? 'netherrack' : 'magma_block'); for (let x=-8;x<=24;x++) for (let z=-4;z<=4;z++) vb.add(x,9,z,'netherrack'); vb.build(g);
      g.userData.bg = skyBg('#3a0e0e','#1a0606');
    },
    film:{dur:16, steps:[
      [0,'The Nether has a ceiling, so Ascent gives no launch there.'],
      [2,'You get the wings at once instead, and no fall damage for as long as it lasts.'],
      [6,'Step off a ledge and glide down to the far shore.']],
      cam:t => ({p:kf([[0,-2,4,18],[16,16,0,20]],t), t:kf([[0,0,0,0],[16,14,-10,0]],t)})},
    upd(t,T,L){ const d = defs.nether; s.background = d.g.userData.bg; s.fog = new TH.Fog('#3a0e0e', 20, 60);
      const x = t < 6 ? Math.min(1.6, t*.4) : 1.6 + (t-6)*2.2, y = t < 6.5 ? .5 : Math.max(-13.5, .5 - (t-6.5)*1.5);
      pl.position.set(x,y,0); pl.rotation.set(t > 6.5 && y > -13.4 ? .9 : 0, PI/2, 0); pl.userData.walk(T, t < 4 || y <= -13.4); pl.userData.wings(t > 2 ? cl((t-2)/.6) : 0);
      pot.visible = t > .3 && t < 1.8; pot.position.copy(hand(pl,.2,1.7,.3)); pot.rotation.z = 1.2; b.visible = false;
      hudY(L, 70 + y, t < 2 ? 'drinking' : 'wings, no launch, no fall damage');
      lab(L,0,'Ceiling: no launch',4,8,0); L[1].hide = true;
    }};
  defs.end = {name:'Over a domain', build(g){
      const vb = new VB(); island(vb,0,0,0,14,(x,z,n) => { if (n > .9) vb.add(x,1,z, n > .96 ? 'domain_coral_fan' : 'domain_coral'); return C.es; },602); vb.build(g);
      this.cl = cloudBoxes(g, 34, 26, 22, '#e07fc2', .3, 603, 0);
      this.posts = [[-8,-6],[6,-8],[9,7]].map(([x,z]) => { const p = new TH.Group(); blk(p,'chain_post',0,.75,0,{s:1.5}); p.position.set(x,.5,z); g.add(p); return p; });
      g.userData.bg = skyBg('#24123c','#06040c');
    },
    film:{dur:20, steps:[
      [0,'Over a dragon’s domain the cloud layer is the breath tide, and it rises and falls.'],
      [2,'Ascent launches you to wherever the tide is now, plus forty.'],
      [8,'Above the clouds no Chain Post can ground you. That is what the potion is for in the End.'],
      [14,'Drop back below the clouds within a post’s reach and grounding returns.']],
      cam:t => { const p = defs.end.P(t); return {p:V3(p.x - 10, p.y + 6, 24), t:V3(p.x + 2, p.y - 2, 0)}; }},
    P(t){ return t < 2 ? V3(-4,.5,0) : t < 6 ? V3(-4, .5 + Math.min(32, (t-2)*8), 0) : t < 14 ? V3(-4 + (t-6)*2.4, 32.5 - (t-6)*.4, 0) : V3(15.2 + (t-14)*1.5, Math.max(15, 29.3 - (t-14)*3), 0); },
    upd(t,T,L){ const d = defs.end; s.background = d.g.userData.bg; s.fog = null;
      const p = d.P(t); pl.position.copy(p); pl.rotation.set(t > 6 ? .9 : 0, PI/2, 0); pl.userData.wings(t > 6 ? cl((t-6)/.6) : 0); pl.userData.walk(T,false);
      d.cl.forEach((c,i) => c.position.y = 22 + Math.sin(T*.3)*1.5);
      pot.visible = t > .4 && t < 2; pot.position.copy(hand(pl,.2,1.7,.3)); pot.rotation.z = 1.2; showBurst(b, V3(-4,1.5,0), (t-2)/.8);
      hudY(L, 60 + p.y*4, t < 6 ? 'launch' : t < 14 ? 'above the tide: no grounding' : 'below the tide: posts reach again');
      lab(L,0,'Breath tide',-14,24,-6); lab(L,1,'Chain Post',d.posts[2].position.clone().add(V3(0,4.5,0)));
    }};
  const S = pickScene(s, defs, 'over', 4); S.labels[3].hud = true; S.cam = {fov:52};
  return S;
};

// Only you: Phase and Ascent move only whoever drank, threw or shot them; and where a shift puts you down.
SC.network_own = () => {
  const s = new TH.Scene(); lights(s,.85,.85); atmos(s,{R:22, y0:-2, h:14, n:80, seed:701});
  const vb = new VB(); island(vb,0,0,0,10,(x,z,n) => n > .93 ? C.chorus : C.es,702); vb.build(s);
  const me = person('#3d7fd0'), fr = person('#d0803d'); s.add(me, fr);
  const zb = endermanModel('#1a1226','#c58cff'); zb.scale.setScalar(.8); s.add(zb);
  const bottle = nwItem('potion-phase',.05), arrow = nwItem('nw-arrow',.05); s.add(bottle, arrow);
  const splash = burst(s,'#6a3fd0'), b1 = burst(s,'#b77dff'), b2 = burst(s,'#b77dff');
  const cloud = new TH.Mesh(new TH.CylinderGeometry(2.6,2.6,.5,24), new TH.MeshBasicMaterial({color:'#6a3fd0', transparent:true, opacity:.35, depthWrite:false})); s.add(cloud);
  const pts = Array.from({length:14}, (_,i) => spr(s,'effect',.3,'#b77dff',{f:i, add:1}));
  const defs = {};
  const reset = () => { [me,fr,zb].forEach(x => { x.visible = true; x.rotation.set(0,0,0); }); bottle.visible = arrow.visible = cloud.visible = false; pts.forEach(p => p.visible = false); };
  defs.splash = {name:'A splash', build(){},
    film:{dur:14, steps:[[0,'Throw a Splash Potion of Dimensional Phase at your own feet, with a friend and a mob beside you.'],[3,'It shifts you, and only you. Your friend and the mob are splashed and stay exactly where they were.'],[9,'It could never send another player or a mob across dimensions. Ascent follows the same rule.']], cam:t => ({p:kf([[0,6,6,10],[14,-6,6,10]],t), t:V3(0,1.4,0)})},
    upd(t,T,L){ reset(); me.position.set(0,.5,0); fr.position.set(2,.5,1); zb.position.set(-2,.5,1.2); face(me,0,4); face(fr,0,0); face(zb,0,0); me.userData.walk(T,false); fr.userData.walk(T,false);
      bottle.visible = t > 1 && t < 2.6; bottle.position.copy(kf([[1,.5,2.4,.6],[1.8,.2,3,2],[2.6,0,.6,1.5]],t)); bottle.rotation.z = T*6;
      showBurst(splash, V3(0,.8,1.2), (t-2.6)/.8); showBurst(b1, V3(0,1.5,0), (t-3)/.8); me.visible = t < 3.4;
      lab(L,0,'You: shifted',0,3.2,0); L[0].hide = t < 3.4; lab(L,1,'Friend: stays',2,2.8,1); lab(L,2,'Mob: stays',-2,3.6,1.2); L[1].hide = L[2].hide = t < 3.6;
    }};
  defs.linger = {name:'A lingering cloud', build(){},
    film:{dur:20, steps:[[0,'A lingering cloud of Phase, left by you.'],[2,'A mob wanders through it: nothing happens.'],[7,'So does a friend: nothing.'],[12,'You step in, and it shifts you. The cloud is yours alone.']], cam:t => ({p:kf([[0,7,7,10],[20,-7,7,10]],t), t:V3(0,1,0)})},
    upd(t,T,L){ reset(); cloud.visible = true; cloud.position.set(0,.8,0); pts.forEach((p,i) => { p.visible = true; const a = i/14*PI*2 + T*.4; p.position.set(Math.cos(a)*2.2, .9 + ((T*.6 + i/14) % 1)*1.2, Math.sin(a)*2.2); });
      zb.position.set(lerp(-7,7,cl((t-1)/6)),.5,.4); zb.rotation.y = PI/2; fr.position.set(lerp(7,-7,cl((t-6)/6)),.5,-.6); fr.rotation.y = -PI/2; fr.userData.walk(T, t > 6 && t < 12);
      me.visible = t < 14.6; me.position.set(lerp(0,0,0), .5, lerp(7,0,cl((t-11)/3))); me.rotation.y = PI; me.userData.walk(T, t > 11 && t < 14);
      showBurst(b1, V3(0,1.5,0), (t-14.4)/.8);
      lab(L,0,'Your lingering cloud',0,3.4,0); lab(L,1, zb.position.x > -2.6 && zb.position.x < 2.6 ? 'Mob in the cloud: nothing' : 'Mob', zb.position.clone().add(V3(0,3.4,0))); L[1].hide = t > 7.5;
      lab(L,2, fr.position.x > -2.6 && fr.position.x < 2.6 ? 'Friend in the cloud: nothing' : 'Friend', fr.position.clone().add(V3(0,2.6,0))); L[2].hide = t < 6 || t > 12.5;
    }};
  defs.arrow = {name:'A tipped arrow', build(){},
    film:{dur:16, steps:[[0,'Shoot an Arrow of Dimensional Phase at a mob. It takes the arrow and nothing else: it is not shifted.'],[6,'The only one an arrow can move is the archer who shot it.'],[8,'Shoot it straight up and let it come down on you, and you are shifted.']], cam:t => ({p:kf([[0,4,5,12],[16,-4,7,12]],t), t:V3(0,2,0)})},
    upd(t,T,L){ reset(); me.position.set(-3,.5,0); face(me,4,0); zb.position.set(4,.5,0); face(zb,-3,0); fr.visible = false;
      arrow.visible = (t > 1.5 && t < 2.4) || (t > 8 && t < 11.2); arrow.position.copy(t < 3 ? kf([[1.5,-2.5,1.6,0],[2.4,3.8,2,0]],t) : kf([[8,-3,2,0],[9.6,-3,9,0],[11.2,-3,2,0]],t)); arrow.rotation.z = t < 3 ? -PI/4 : t < 9.6 ? PI/4 : -3*PI/4;
      showBurst(b2, V3(4,2,0), (t-2.4)/.5); showBurst(b1, V3(-3,1.5,0), (t-11.2)/.8); me.visible = t < 11.6;
      lab(L,0,'Mob: hit, not shifted',4,3.8,0); L[0].hide = t < 2.6; lab(L,1,'Archer: shifted',-3,3,0); L[1].hide = t < 11.4;
    }};
  const S = pickScene(s, defs, 'splash', 3); S.cam = {fov:50};
  return S;
};

// Where a shift puts you down: the End, the Nether and the Overworld.
SC.network_land = () => {
  const s = new TH.Scene(); lights(s,.85,.85); s.background = skyBg('#1a1430','#07060c');
  const vb = new VB();
  // End: an island within 64 blocks; elsewhere, a small obsidian platform at Y 49.
  island(vb,-30,0,-8,5,(x,z,n) => C.es,801);
  for (let x=-1;x<=1;x++) for (let z=-1;z<=1;z++) vb.add(-30+x,0,12+z,C.obs);
  // Nether: a cave scanned down from Y 120 to open floor.
  for (let x=-4;x<=4;x++) for (let z=-3;z<=3;z++){ vb.add(x,-6,z, hn(x,z,6) > .75 ? 'soul_sand' : 'netherrack'); vb.add(x,6,z,'netherrack'); if (Math.abs(x) === 4) for (let y=-5;y<=5;y++) vb.add(x,y,z,'netherrack'); }
  // Overworld: forest canopy.
  nwGround(vb,24,38,-6,6,-6,(x,z) => C.grass, C.dirt);
  for (const [x,z] of [[27,-3],[31,2],[35,-2],[29,4]]){ for (let y=-5;y<=-1;y++) vb.add(x,y,z,'oak_log'); for (let dx=-2;dx<=2;dx++) for (let dz=-2;dz<=2;dz++) for (let y=0;y<=1;y++) if (Math.abs(dx)+Math.abs(dz) < 4) vb.add(x+dx,y,z+dz,'azalea_leaves'); }
  vb.build(s);
  const ps = [V3(-30,.5,-8), V3(-30,.5,12), V3(0,-5.5,0), V3(31,2.5,2)].map((p,i) => { const m = person(['#3d7fd0','#d0803d','#6a4fa0','#3fa35a'][i]); m.userData.p = p; s.add(m); return m; });
  const bs = ps.map(() => burst(s,'#b77dff'));
  const scan = bx(s,0,0,0,7,.08,5,'#ffd27a',{glow:1});
  return {scene:s, cam:{fov:50}, labels:[{t:'End: the nearest island within 64 blocks', p:V3(-30,4,-8)},{t:'No island near: an obsidian platform at Y 49', p:V3(-30,3.4,12)},{t:'Nether: scanning down from Y 120 for open floor', p:V3(0,9,0)},{t:'Overworld: on the canopy, the surface', p:V3(31,5,2)}],
    film:{dur:24, steps:[
      [0,'A dimensional potion always sets you down on a surface, never inside rock or over a drop.'],
      [2,'In the End: on the nearest island within 64 blocks, else on a small obsidian platform built at Y 49.'],
      [9,'In the Nether: the first open floor found scanning down from Y 120, so not on the roof.'],
      [15,'In the Overworld: the top of whatever is there, tree canopy included.']],
      cam(t){ return {p:kf([[0,-22,12,24],[7,-24,12,22],[11,4,8,20],[16,28,12,22],[24,36,12,20]],t), t:kf([[0,-30,0,2],[7,-30,0,2],[11,0,-2,0],[16,31,0,0],[24,31,0,0]],t)}; }},
    update(T){ const t = this.ft;
      const at = [3,6,10,16];
      ps.forEach((m,i) => { const k = t - at[i]; m.visible = k > 0; m.position.copy(m.userData.p).add(V3(0, k < .5 ? (.5-k)*2 : 0, 0)); m.rotation.y = T*.2 + i; showBurst(bs[i], m.userData.p.clone().add(V3(0,1.4,0)), k/.8); });
      scan.visible = t > 9 && t < 10.2; scan.position.set(0, lerp(5.4,-5.4,cl((t-9)/1.2)), 0);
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
    film:{dur:26, steps:[[0,'Place a worn Rift Gate half within 12 blocks of a well’s heart. This one has moved five times: cracked, stage two.'],[4,'While the well is heard (not gone quiet, not emptied by a shriek) and its First are about, they mend it.'],[7,'One move of wear comes off every five minutes, with sculk souls and a soft bloom.'],[14,'With a Mender in the village it is every two and a half minutes. No First Liquid is spent.'],[20,'It stops at a whole gate. Carry a worn Tether to a friendly well and leave it there a while.']],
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
      [0,'A Peeled is an Enderman unwinding back toward what it was. Lead one on a lead to a village’s Void Well.'],
      [8,'Within three blocks it steps in. The First gather and turn to watch.'],
      [10.5,'The well supercharges: for five minutes it gives six bottles of First Liquid without emptying.'],
      [12.5,'Two seconds after the Peeled went in, a First rises out of the well: full grown, nothing young about it.'],
      [15,'It takes the village’s next role, never Elder, and joins for good: counted, kept, never despawned.'],
      [20,'Villages start with two to five First and hold eight at most. Here is one with eight.'],
      [27,'The Peeled still steps in and the well still supercharges, but nothing steps out.'],
      [32,'An empty or quiet village takes no Peeled at all. A Custodian, after its city decays, walks out as one.']],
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
      hud.t = t < 20 ? `Village: ${t > 15 ? 5 : 4} First (ceiling 8)` : `Village: 8 First (ceiling 8)${t > 28.5 ? ' · nothing steps out' : ''}`;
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
    film:{dur:26, steps:[[0,'At night, near an Ancient City, a lit Threshold Stronghold portal or an Ender Relay, one roll every five minutes: a 4% chance.'],[3,'A lone First comes up 16 to 32 blocks away. Never two near one player.'],[7,'It walks slowly, at about six tenths of a First’s pace, toward the nearest sculk or the place it came to.'],[13,'Now and then it stops and stands looking up at the sky.'],[18,'Mobs take no notice of it, and its steps wake no sculk sensor.'],[22,'It has a faint sculk tint and no role. No village counts it.']],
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
