// Scenes for the intro area: WK.SC.<id> = () => ({scene, labels, cam, update, film, picks, ...}) using the kit in window.WK.
// Chapters: Where it stands, Design philosophy, A first session, Scale and geometry. Every id starts with intro_.
{
const W = window.WK;
const {TH, C, rng, hn, M, bx, VB, island, lights, V3, SC, ss, seg, kf, person, flag, burst, showBurst, clock, skyBg, atmos, beamBetween, beamMesh, pickScene, lab, itemModel, dragonModel, grazerModel, wyrmModel, postModel, drifterModel, firstModel, moteModel, chorusPlant, cloudBoxes, tearModel, wellHeartModel, endermanModel, lithModel, bigChorus, bloomObj, crawlerModel, keeperModel, shelllessModel, custodianModel, onlookerModel, vaulterModel, coralModel} = W;
const {blk, bcol, btex, bgeo, pfx} = W;
const rad = TH.MathUtils.degToRad;
const lerp = (a, b, u) => a + (b - a)*u;
const cl01 = x => Math.max(0, Math.min(1, x));
const fmt = n => Math.round(n).toLocaleString('en-GB');

// ---------- the mod's own GeckoLib models, posed from their animations ----------
function mobSample(k, t){
  if (k.length === 1 || t <= k[0][0]) return k[0][1];
  const z = k[k.length-1]; if (t >= z[0]) return z[1];
  let i = 0; while (k[i+1][0] < t) i++;
  const a = k[i], b = k[i+1], p0 = (k[i-1] || a)[1], p3 = (k[i+2] || b)[1], u = (t - a[0])/(b[0] - a[0]), u2 = u*u, u3 = u2*u;
  if (a[2] === 2) return a[1];
  if (a[2] === 1 || b[2] === 1) return a[1].map((x,j) => x + (b[1][j] - x)*u);
  return a[1].map((x,j) => .5*(2*x + (-p0[j] + b[1][j])*u + (2*p0[j] - 5*x + 4*b[1][j] - p3[j])*u2 + (-p0[j] + 3*x - 3*b[1][j] + p3[j])*u3));
}
// rig(id, size): a group holding the creature at size × its true block size; pose([[anim, seconds], ...]) layers animations.
function rig(id, size=1, fallback){
  const g = new TH.Group(), root = new TH.Group(); root.scale.setScalar(size/16); g.add(root);
  const R = {g, M:null, D:null, fb:null};
  if (fallback){ R.fb = fallback(); g.add(R.fb); }
  R.pose = list => {
    if (R.fb && R.fb.visible && R.fb.userData.anim) R.fb.userData.anim(list[0] ? list[0][1] : 0);
    if (!R.M) return; const {bones, rest} = R.M;
    for (const n in bones){ const b = bones[n], r = rest[n]; b.position.copy(r.p); b.rotation.copy(r.r); b.scale.set(1,1,1); }
    for (const [name, t0] of list){
      const a = R.D.anims.find(x => x.n === name); if (!a || t0 < 0) continue;
      const tm = a.loop === 'loop' ? t0 % a.len : Math.min(t0, a.len);
      for (const b of a.bones){ const bn = bones[b.n]; if (!bn) continue;
        if (b.ch.rotation){ const v = mobSample(b.ch.rotation, tm); bn.rotation.x += rad(v[0]); bn.rotation.y += rad(v[1]); bn.rotation.z += rad(v[2]); }
        if (b.ch.position){ const v = mobSample(b.ch.position, tm); bn.position.x += v[0]; bn.position.y += v[1]; bn.position.z += v[2]; }
        if (b.ch.scale){ const v = mobSample(b.ch.scale, tm); bn.scale.multiply(V3(Math.max(v[0],1e-4), Math.max(v[1],1e-4), Math.max(v[2],1e-4))); } }
    }
  };
  R.at = (n, out=V3()) => { g.updateMatrixWorld(true); return R.M && R.M.bones[n] ? R.M.bones[n].getWorldPosition(out) : g.getWorldPosition(out); };
  R.face = (dx, dz) => { g.rotation.y = Math.atan2(dx, dz) + Math.PI; };
  // after pose is defined: a cached model calls back at once
  W.mobLoad(id, D => { if (!D) return; R.D = D; R.M = W.mobBuild(D, id, root); if (R.fb) R.fb.visible = false; R.pose([]); });
  return R;
}

// ---------- small builders ----------
function starTex(seed, n, col){
  const c = document.createElement('canvas'); c.width = c.height = 128; const x = c.getContext('2d'), r = rng(seed);
  for (let i=0;i<n;i++){ x.fillStyle = col[(r()*col.length)|0]; const s = r() > .9 ? 2 : 1; x.fillRect((r()*128)|0, (r()*128)|0, s, s); }
  const t = new TH.CanvasTexture(c); t.wrapS = t.wrapT = TH.RepeatWrapping; t.magFilter = TH.NearestFilter; return t;
}
function line(g, col, op=1){ const l = new TH.Line(new TH.BufferGeometry().setFromPoints([V3(),V3()]), new TH.LineBasicMaterial({color:col, transparent:op<1, opacity:op})); g.add(l); return l; }
function setLine(l, a, b){ const p = l.geometry.attributes.position.array; p[0]=a.x; p[1]=a.y; p[2]=a.z; p[3]=b.x; p[4]=b.y; p[5]=b.z; l.geometry.attributes.position.needsUpdate = true; }
function ringLine(g, r, col, y=0, op=1, n=96){ const pts = []; for (let i=0;i<=n;i++){ const a = i/n*Math.PI*2; pts.push(V3(Math.cos(a)*r, y, Math.sin(a)*r)); } const l = new TH.Line(new TH.BufferGeometry().setFromPoints(pts), new TH.LineBasicMaterial({color:col, transparent:true, opacity:op})); g.add(l); return l; }
function disc(g, r, col, y, op=.25){ const m = new TH.Mesh(new TH.CircleGeometry(r, 64), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:op, depthWrite:false, side:TH.DoubleSide})); m.rotation.x = -Math.PI/2; m.position.y = y; g.add(m); return m; }
function ringBand(g, r0, r1, col, y, op=.3){ const m = new TH.Mesh(new TH.RingGeometry(r0, r1, 72), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:op, depthWrite:false, side:TH.DoubleSide})); m.rotation.x = -Math.PI/2; m.position.y = y; g.add(m); return m; }
function dome(g, r, col='#c9a8ff', op=.08){ const m = new TH.Mesh(new TH.SphereGeometry(r, 36, 14, 0, Math.PI*2, 0, Math.PI/2), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:op, side:TH.DoubleSide, depthWrite:false})); g.add(m); return m; }
// a Rift Gate half: purpur frame, pane, crossed chains while chained
function riftGate(g, x, y, z, ry=0, col=C.pur){
  const h = new TH.Group(); h.position.set(x,y,z); h.rotation.y = ry; g.add(h);
  // the mod's Rift Gate core block (drawn 1.6× so it reads at this distance; a broken one darkened), a lit glow, crossed chains
  const core = blk(h,'rift_gate',0,0,0,{s:1.6}); if (col !== C.pur){ core.material = core.material.clone(); core.material.color.set('#8a8090'); core.material.emissiveIntensity = 0; }
  const pane = bx(h,0,0,0,1.7,1.7,1.7,'#b77dff',{glow:1,op:.35}); pane.material.blending = TH.AdditiveBlending; pane.material.depthWrite = false;
  const ch = []; for (const zz of [.82,-.82]) for (const rz of [.78,-.78]){ const c = chainRod(h, 2.2, 0, 0, zz); c.rotation.z = rz; ch.push(c); }
  h.userData.set = (lit, chained) => { pane.visible = !!lit; ch.forEach(c => c.visible = !!chained); };
  return h;
}
// A length of the game's chain block (its own model, texture repeated down its length), centred, along y.
const CHM = {};
function chainRod(g, len=1, x=0, y=0, z=0){
  const k = len.toFixed(2); if (!CHM[k]){ const geo = bgeo('chain').geo.clone(), uv = geo.attributes.uv; for (let i=0;i<uv.count;i++) uv.setY(i, 1 - (1 - uv.getY(i))*len); geo.scale(1, len, 1); CHM[k] = geo; }
  const m = new TH.Mesh(CHM[k], new TH.MeshLambertMaterial({map:btex('v:chain', 1), alphaTest:.5, side:TH.DoubleSide})); m.position.set(x,y,z); g.add(m); return m;
}
// One sprite of a real particle; .material.opacity / .color work as on a box.
function spark(g, col='#c58cff', kind='portal', size=.35){ const ks = window.BLK.particles[kind]; const m = new TH.Sprite(new TH.SpriteMaterial({map:btex(ks[Math.min(ks.length-1,2)]), color:col, transparent:true, opacity:.9, depthWrite:false, blending:TH.AdditiveBlending})); m.scale.setScalar(size); g.add(m); return m; }
// An island top of end stone with Grove Sprouts standing on it here and there (the speckles a living domain's islands show).
const sprouts = (vb, cx, cy, cz, k=.93, base=C.es, keep) => (x,z,n) => { if (n > k && !(keep && keep(x,z))) vb.add(cx+x, cy+1, cz+z, 'grove_sprout'); return base; };
// the 2×2 End frame of a satellite ruin, with its eyes
function frame22(g, x, y, z){
  const f = new TH.Group(); f.position.set(x,y,z); g.add(f); const eyes = [];
  for (const [dx,dz] of [[-.5,-.5],[.5,-.5],[-.5,.5],[.5,.5]]){ blk(f,'threshold_frame',dx,.0875,dz); eyes.push(bx(f,dx,.52,dz,.38,.22,.38,'#3fae8f',{glow:1})); }
  const pane = bx(f,0,.7,0,1.9,.06,1.9,'#6a3fd0',{glow:1,op:.85}); pane.visible = false;
  f.userData.set = (n, open) => { eyes.forEach((e,i) => e.visible = i < n); pane.visible = !!open; };
  return f;
}
// a constellation: n stars around a lead star, joined by their shortest tree, on a dome of radius D at azimuth az and elevation el
function figure(g, az, el, D, rad0, n, col, seed){
  const r = rng(seed), grp = new TH.Group(), pts = [V3(0,0,0)];
  for (let i=1;i<n;i++){ const a = r()*Math.PI*2, d = rad0*(.35 + r()*.65); pts.push(V3(Math.cos(a)*d, Math.sin(a)*d, 0)); }
  const ms = pts.map((p,i) => { const m = new TH.Mesh(new TH.SphereGeometry(i ? rad0*.07 : rad0*.12, 8, 6), new TH.MeshBasicMaterial({color:i ? '#ffffff' : col, transparent:true})); m.position.copy(p); grp.add(m); return m; });
  const halo = new TH.Mesh(new TH.SphereGeometry(rad0*.32, 10, 8), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:.2, blending:TH.AdditiveBlending, depthWrite:false})); grp.add(halo);
  const inT = [0], segs = [];
  while (inT.length < n){ let best = null; for (const a of inT) for (let b=0;b<n;b++){ if (inT.includes(b)) continue; const d = pts[a].distanceTo(pts[b]); if (!best || d < best[2]) best = [a,b,d]; } inT.push(best[1]); segs.push(pts[best[0]], pts[best[1]]); }
  const lm = new TH.LineBasicMaterial({color:'#c9c4ff', transparent:true, opacity:.22});
  grp.add(new TH.LineSegments(new TH.BufferGeometry().setFromPoints(segs), lm));
  const ce = Math.cos(el); grp.position.set(Math.sin(az)*ce*D, Math.sin(el)*D, -Math.cos(az)*ce*D); grp.lookAt(0,0,0);
  g.add(grp);
  grp.userData = {ms, lm, halo, set(op, lines){ ms.forEach(m => m.material.opacity = op); halo.material.opacity = .2*op; lm.opacity = lines*op; }};
  return grp;
}
function nightSky(s, top='#050818', bot='#1a2246', n=1400, seed=31){
  s.background = skyBg(top, bot); const r = rng(seed), sp = new Float32Array(n*3);
  for (let i=0;i<n;i++){ const th = r()*Math.PI*2, ph = Math.acos(r()), d = 600; sp[i*3] = Math.sin(ph)*Math.cos(th)*d; sp[i*3+1] = Math.cos(ph)*d; sp[i*3+2] = Math.sin(ph)*Math.sin(th)*d; }
  const sg = new TH.BufferGeometry(); sg.setAttribute('position', new TH.BufferAttribute(sp,3));
  const p = new TH.Points(sg, new TH.PointsMaterial({color:'#c8ccff', size:1.3, sizeAttenuation:false, fog:false})); s.add(p); return p;
}
function grassDisc(vb, R, y=0, seed=1){
  for (let x=-R;x<=R;x++) for (let z=-R;z<=R;z++){ if (Math.hypot(x,z) > R - hn(x,z,seed)*2) continue; vb.add(x,y,z,C.grass); if (hn(x,z,seed+4) > .9) vb.add(x,y+1,z, hn(x,z,seed+5) > .85 ? 'fern' : 'short_grass'); vb.add(x,y-1,z,C.dirt); }
}
function tree(vb, x, y, z, h=4, leaf='oak_leaves'){ for (let k=1;k<=h;k++) vb.add(x,y+k,z,'oak_log'); for (let dx=-1;dx<=1;dx++) for (let dz=-1;dz<=1;dz++) for (let k=h;k<=h+1;k++) vb.add(x+dx,y+k,z+dz,leaf); vb.add(x,y+h+2,z,leaf); }
// an Eyrie: island, perch hill, pillar ring with crystals; returns pillar tops and the perch
function eyrie(g, R=14, ring=9, n=10, seed=5){
  const vb = new VB(); const spr = sprouts(vb,0,0,0,.93); island(vb,0,0,0,R,(x,z,nn,d) => Math.hypot(x, z+3) < 7.5 ? (nn > .5 ? 'scorched_end_stone' : 'crusted_end_stone') : spr(x,z,nn), seed); // the breath's burn round the perch
  const perch = V3(0,0,-3);
  for (let x=-5;x<=5;x++) for (let z=-5;z<=5;z++){ const d = Math.hypot(x,z), h = Math.round(Math.max(0, 5 - d*1.05 + hn(x,z,seed)*.8)); for (let y=1;y<=h;y++) vb.add(x+perch.x,y,z+perch.z, hn(x,y,z) > .5 ? C.es2 : C.es); }
  for (let y=6;y<=7;y++) vb.add(perch.x,y,perch.z,'bedrock');
  const tops = [];
  for (let i=0;i<n;i++){ const a = i/n*Math.PI*2 + (hn(i,1,seed)-.5)*.4, rr = ring + hn(i,2,seed)*ring*.45, px = Math.round(perch.x + Math.cos(a)*rr), pz = Math.round(perch.z + Math.sin(a)*rr), h = 6 + (i%3)*2; for (let y=1;y<=h;y++) vb.add(px,y,pz,C.obs); tops.push(V3(px,h+1.3,pz)); }
  vb.build(g);
  const cr = tops.map(p => bx(g,p.x,p.y,p.z,.8,.8,.8,'#ff7ad9',{glow:1}));
  return {tops, cr, perch:V3(perch.x,8,perch.z)};
}
function bolt(g){ const lg = new TH.BufferGeometry(); lg.setAttribute('position', new TH.Float32BufferAttribute(new Array(24).fill(0),3)); const b = new TH.Line(lg, new TH.LineBasicMaterial({color:'#f2e6ff'})); b.visible = false; g.add(b);
  b.userData.strike = (p, top=30) => { const a = lg.attributes.position.array; for (let i=0;i<8;i++){ a[i*3] = p.x + (i&&i<7?(Math.random()-.5)*2.5:0); a[i*3+1] = top - i*(top-p.y)/7; a[i*3+2] = p.z + (i&&i<7?(Math.random()-.5)*2.5:0); } lg.attributes.position.needsUpdate = true; };
  return b; }

// ======================================================================
// WHERE IT STANDS
// ======================================================================









// ======================================================================
// A FIRST SESSION, told end to end in seven films
// ======================================================================
function hudBar(hp, max=120){ const n = Math.round(hp/max*20); return `Threshold Keeper  ${'■'.repeat(Math.max(0,n))}${'□'.repeat(20-Math.max(0,n))}  ${Math.max(0,Math.round(hp))}/${max}`; }

// 1. The Eye leads to a satellite, a Threshold Stronghold with a pillager camp
function tent(vb, x, z, col){ for (let k=0;k<3;k++) for (let dz=-1;dz<=1;dz++){ vb.add(x-k,k+1,z+dz, k===2 ? 'dark_oak_planks' : col); vb.add(x+k,k+1,z+dz, k===2 ? 'dark_oak_planks' : col); } for (let dz=-1;dz<=1;dz++) vb.add(x,3,z+dz,'dark_oak_log'); }
SC.intro_fs_eye = () => {
  const s = new TH.Scene(); s.background = skyBg('#6f9fd8','#d8e8f4'); s.fog = new TH.Fog('#c9dcef', 60, 150); lights(s,.75,.95);
  const vb = new VB(), lid = new VB(), R = 40;
  for (let x=-R;x<=R;x++) for (let z=-R;z<=R;z++){ if (Math.hypot(x,z) > R - hn(x,z,2)*2) continue; const over = x >= -6 && x <= 24 && z >= -6 && z <= 6; (over ? lid : vb).add(x,0,z,C.grass); if (hn(x,z,6) > .92) (over ? lid : vb).add(x,1,z, hn(x,z,7) > .8 ? 'fern' : 'short_grass'); (over ? lid : vb).add(x,-1,z,C.dirt); if (!over) vb.add(x,-2,z,C.dirt); }
  for (const [x,z,h] of [[-20,-14,4],[-26,10,5],[14,-22,4],[24,16,5],[-8,26,4],[30,-6,4],[-32,-4,5]]) tree(vb,x,0,z,h);
  // the dug-out gatehouse over the stair's mouth
  for (let x=-5;x<=-1;x++) for (let z=-2;z<=2;z++) if (x===-5||z===-2||z===2) for (let y=1;y<=(hn(x,z,3) > .4 ? 3 : 2);y++) vb.add(x,y,z, (x+y+z)%4===0 ? C.brick2 : C.brick);
  // the pillagers' survey camp
  tent(vb,-12,-7,'white_wool'); tent(vb,-13,6,'light_gray_wool'); vb.add(-9,1,0,'campfire'); vb.add(-15,1,0,'barrel'); vb.add(-15,2,0,'barrel');
  // underground: stair, corridor, library, storeroom, portal room
  const room = (x0,x1,z0,z1,y0,y1,col) => { for (let x=x0;x<=x1;x++) for (let z=z0;z<=z1;z++){ vb.add(x,y0,z,col); if (z===z0) for (let y=y0+1;y<=y1;y++) vb.add(x,y,z,col); if (x===x1) for (let y=y0+1;y<=y1;y++) vb.add(x,y,z,col); } };
  for (let k=0;k<7;k++) vb.add(-3+k,-1-k,0,C.brick2);
  room(3,6,-2,2,-8,-4,C.brick2); room(7,12,-4,4,-9,-3,C.brick); room(13,17,-3,3,-8,-4,C.brick2); room(18,24,-4,4,-9,-3,C.brick);
  for (let x=8;x<=11;x++) for (let y=-8;y<=-5;y++) vb.add(x,y,-3,'bookshelf');
  for (const [x,z] of [[19,-3],[23,-3],[19,3],[23,3]]) vb.add(x,-9,z,'lava');
  vb.build(s); const lidG = new TH.Group(); lid.build(lidG); s.add(lidG);
  const chests = [[14.5,-2.2],[16,-2.2]].map(([x,z]) => bx(s,x,-7.5,z,.9,.8,.9,'oak_planks')); // chests (drawn: the game draws them as an entity)
  const fr = frame22(s, 21, -8.4, 0); fr.userData.set(2, false);
  const pl = person(); s.add(pl);
  const pil = [[-10,-3],[-7,3],[-14,-1],[-11,4]].map(([x,z],i) => { const p = person(i === 0 ? '#4a4a52' : '#5f6660'); p.position.set(x,.5,z); s.add(p); p.userData.home = V3(x,.5,z); return p; });
  const ban = flag('#e8e8e8'); ban.position.set(-9,.5,-4); s.add(ban); bx(ban,.45,2.1,.04,.3,.3,.02,'black_wool');
  const fire = pfx(s,'large_smoke',{n:8,r:.4,size:.45,add:false,col:'#c8c8c8',seed:4}); fire.position.set(-9,2,0);
  const eye = itemModel('eye',.045), trail = Array.from({length:8}, () => spark(s,'#c58cff','portal',.4)); s.add(eye);
  const mainP = V3(150,-20,-210), beacon = beamMesh(s,'#e0a0ff',.3); beamBetween(beacon, mainP, mainP.clone().setY(60));
  const pa = V3(-30,1,26), pb = V3(-6,1,6);
  const ep = t => {
    if (t < 1) return null;
    if (t < 4.5){ const u = cl01((t-1)/2.2); return pa.clone().lerp(V3(-18,1,14), u).add(V3(0, 2 + Math.sin(u*Math.PI)*5 + (t > 3.2 ? -(t-3.2)*1.2 : 0), 0)); }
    if (t < 7) return null;
    if (t < 10){ const u = cl01((t-7)/2.4); return V3(-10,3,9).lerp(V3(-3,1,0), u).add(V3(0, Math.sin(u*Math.PI)*4, 0)); }
    return null;
  };
  return {scene:s, cam:{fov:50}, labels:[{t:'Eye of Ender', p:V3(), hide:true},{t:'Threshold Stronghold (a satellite)', p:V3(-3,6,0)},{t:'Main stronghold · 250–750 blocks on', p:mainP.clone().setY(30)},{t:'Pillagers’ survey camp', p:V3(-12,6,0), hide:true},{t:'Survey library', p:V3(9.5,-2.4,0), hide:true},{t:'Storeroom · chest', p:V3(15,-3.4,0), hide:true},{t:'Portal room · 2×2 frame', p:V3(21,-2.4,0), hide:true}],
    film:{dur:24, steps:[
      [0,'You throw an Eye of Ender. It does not lead you to a stronghold yet.'],
      [4.5,'It leads to the nearest satellite: a Threshold Stronghold, a few hundred blocks short of the main one. Pillagers are camped at its stair.'],
      [10,'Four hold the camp, a captain with the banner among them, and four more hold the rooms below. One stronghold in four is the deep kind they never found.'],
      [14.5,'Cut away, it runs stair, corridor, survey library, storeroom, portal room, with four small rooms off them.'],
      [19.5,'The main stronghold lies 250 to 750 blocks further on, under the Eyrie. Its portal goes straight there. The small one is the safe door.']],
      cam(t){ return {p:kf([[0,-38,8,36],[4.5,-30,10,26],[10,-22,8,14],[14.5,10,14,20],[19.5,-30,30,40],[24,-40,40,50]],t), t:kf([[0,-24,4,18],[4.5,-14,3,10],[10,-10,1,0],[14.5,12,-6,0],[19.5,40,-5,-60],[24,60,0,-90]],t)}; }},
    update(T){ const t = this.ft, L = this.labels;
      const p = kf([[0,-30,1,26],[4.5,-30,1,26],[7,-18,1,12],[14,-18,1,12]],t); pl.position.copy(p); pl.userData.walk(T, t>4.5&&t<7); pl.rotation.y = Math.atan2(30,-26);
      const alert = t > 7;
      pil.forEach((q,i) => { const h = q.userData.home, a = T*.4 + i*1.7, go = alert ? V3(lerp(h.x, -15, cl01((t-7)/3)*.5), .5, lerp(h.z, 10, cl01((t-7)/3)*.4)) : V3(h.x + Math.cos(a)*1.2, .5, h.z + Math.sin(a)*1.2); q.position.copy(go); q.rotation.y = alert ? Math.atan2(p.x - go.x, p.z - go.z) : -a; q.userData.walk(T, true); });
      fire.scale.y = 1 + Math.sin(T*9)*.2;
      const e = ep(t); eye.visible = !!e; if (e){ eye.position.copy(e); eye.rotation.set(T*2,T*3,0); }
      trail.forEach((m,i) => { const q = ep(t - (i+1)*.06); m.visible = !!q && !!e; if (q) m.position.copy(q); });
      lidG.visible = t < 14;
      if (e){ L[0].hide = false; L[0].p.copy(e).add(V3(0,1,0)); } else L[0].hide = true;
      L[1].hide = t > 14 && t < 19; L[2].hide = t < 18; L[3].hide = !(t > 5 && t < 14);
      [4,5,6].forEach(i => L[i].hide = !(t > 14.5 + (i-4)*.5 && t < 19.5));
    }};
};

// 4. The Threshold Keeper in its dungeon, on the mod's own model
SC.intro_fs_keeper = () => {
  const s = new TH.Scene(); s.background = skyBg('#1a1426','#07050c'); s.fog = new TH.Fog('#0e0a16', 30, 70); lights(s,.7,.85);
  const vb = new VB();
  // KeeperDungeonPiece's hall: an obsidian checker floor, end stone brick walls, murals, purpur pillars banded with obsidian
  for (let x=-9;x<=9;x++) for (let z=-11;z<=13;z++){ vb.add(x,0,z, (x+z)%2 ? 'end_stone_bricks' : C.obs); if (x===-9) for (let y=1;y<=7;y++) vb.add(x,y,z, y===7 || (z%6===0) ? C.pur2 : hn(x,y,z) > .82 ? 'cracked_end_stone_bricks' : 'end_stone_bricks'); if (z===-11) for (let y=1;y<=7;y++) vb.add(x,y,z, (x%4===0 && y>2 && y<6) ? (y===4 ? 'crying_obsidian' : C.obs) : hn(x,y,z) > .82 ? 'cracked_end_stone_bricks' : 'end_stone_bricks'); }
  const pil = [V3(-5,0,4), V3(5,0,4), V3(-5,0,-6), V3(5,0,-6)]; for (const p of pil) for (let y=1;y<=6;y++) vb.add(p.x,y,p.z, y===6 ? C.pur : y%3===0 ? C.obs : C.pur2);
  vb.build(s);
  const K = rig('threshold-keeper', 1.2, () => { const m = keeperModel(); m.scale.setScalar(.75); return m; }); K.g.position.set(0,.5,-4); s.add(K.g);
  const pl = person(); s.add(pl);
  const chain = line(s,'#c9c9d6'); const sweep = ringLine(s, 1, '#ff6b6b', .6, .9), slam = ringLine(s, 1, '#ffb36b', .6, .9);
  const eye = bx(s,0,0,0,.5,.5,.5,'#5ff2d6',{glow:1}); const glare = beamMesh(s,'#5ff2d6',.08);
  const links = Array.from({length:6}, () => chainRod(s,.4));
  const key = itemModel('trial-key',.08); s.add(key); const key2 = itemModel('trial-key',.08); s.add(key2); const hit = burst(s,'#ffffff'), die = burst(s,'#3fae8f');
  const ally = person('#d04f4f'); s.add(ally);
  const vault = new TH.Group(); vault.position.set(0,1.1,-9.6); s.add(vault); blk(vault,'ruin_vault',0,0,0,{s:1.3, ry:Math.PI}); const vf = bx(vault,0,0,.66,.8,.8,.02,'#5ff2d6',{glow:1});
  const pay = ['portal','chart','portal'].map(n => { const m = itemModel(n,.06); s.add(m); return m; }); const vb2 = burst(s,'#5ff2d6');
  const hud = {t:' ', hud:true};
  const hp = t => kf([[0,120,0,0],[8.6,120,0,0],[9.2,112,0,0],[11.6,112,0,0],[14.6,84,0,0],[18,72,0,0],[19,72,0,0],[22,52,0,0],[23,30,0,0],[26,30,0,0],[28,0,0,0]],t).x;
  return {scene:s, cam:{fov:50}, labels:[{t:'',p:V3(),hide:true},{t:'',p:V3(),hide:true},hud,{t:'The Keeper’s vault',p:V3(0,2.6,-9.6),hide:true}],
    film:{dur:37, steps:[
      [0,'Far out in the Wastes, under a broken parapet and down a shaft, the Keeper stands dormant in its hall: end stone and chains, held together by one Eye of Ender.'],
      [3,'Come within 8 blocks or strike it and it rises, untouchable for 2 seconds. Its boss bar shows to whoever attacks it, and two fighters give it half again its health.'],
      [6,'Stand off between 6 and 16 blocks and it pulls you in on its chain.'],
      [10,'Its sweep is telegraphed: a wind-up of just over a second, then 10 damage within 4.5 blocks. Step out of it.'],
      [11.6,'After a sweep it is open for 3 seconds and takes double damage. That is your window.'],
      [18,'At 60% health it sheds its chains: now a double sweep, and the Chain Slam.'],
      [23,'At 25% its Eye is bared. It moves faster, its openings last longer, and it charges the Glare: a beam that lands only if you are still in its sight.'],
      [28,'It falls and leaves a Threshold Key for each player who fought it, each one only its fighter can pick up. Arrows did half damage all along, unless it was exposed.'],
      [31.5,'In the reward room the vault takes each key once and gives it back, with a Rift Gate for every fighter and a Keeper’s Survey to the next dungeon.']],
      cam(t){ return {p:kf([[0,6,5,16],[3,7,6,13],[6,10,7,10],[10,8,6,8],[14,-7,5,8],[18,8,8,10],[23,-8,5,4],[26,-9,6,8],[28,5,4,7],[31,4,3,6],[32,4,4,-1],[37,3,4,-2]],t), t:kf([[0,0,2,-2],[6,0,2,0],[10,0,1.5,-1],[23,0,2,-2],[28,0,1,-2],[31,0,1,-2],[32,0,1.4,-9.6],[37,0,1.4,-9.6]],t)}; }},
    update(T){ const t = this.ft, L = this.labels;
      let pp = kf([[0,0,.5,12],[3,0,.5,5],[5,0,.5,9],[6,0,.5,9],[7.6,0,.5,-1.2],[10.3,0,.5,-1.2],[11,0,.5,2],[11.8,0,.5,2],[12.4,0,.5,-1.3],[14.6,0,.5,-1.3],[15.5,1.5,.5,1.5],[18,1.5,.5,1.5],[19,3.5,.5,2],[22,3.5,.5,2.4],[24,-2,.5,1.5],[25.4,-4.2,.5,4.5],[26,-4.2,.5,4.5],[26.8,-1,.5,-1.2],[32,-1,.5,-1.6]],t);
      pl.position.copy(pp); const kpos = K.g.position; pl.rotation.y = Math.atan2(kpos.x - pp.x, kpos.z - pp.z); pl.userData.walk(T, true);
      pl.rotation.x = (t > 12.4 && t < 14.6) || (t > 26.8 && t < 28) ? Math.sin(T*14)*.2 : 0;
      K.face(pp.x - kpos.x, pp.z - kpos.z);
      let a = 'idle', at = T;
      if (t < 3) a = 'dormant'; else if (t < 5) { a = 'emerge'; at = t - 3; }
      else if (t < 6) a = 'idle'; else if (t < 7.8) { a = 'chain_pull'; at = t - 6; }
      else if (t < 10) a = 'walk'; else if (t < 11.6) { a = 'sweep'; at = (t - 10)*.9; }
      else if (t < 14.6) { a = 'vulnerable'; at = t - 11.6; } else if (t < 18) a = 'walk';
      else if (t < 19) { a = 'hurt'; at = t - 18; } else if (t < 20.5) { a = 'sweep'; at = (t - 19)*1.2; } else if (t < 22) { a = 'sweep'; at = (t - 20.5)*1.2; }
      else if (t < 24) a = 'walk'; else if (t < 26) a = 'idle'; else if (t < 28) { a = 'vulnerable'; at = t - 26; } else { a = 'death'; at = t - 28; }
      K.pose([[a, at]]);
      if (t > 23 && t < 28) K.g.position.x = Math.sin((t-23)*.8)*1.2;
      const hand = K.at('hand_right'), head = K.at('head');
      chain.visible = t > 6 && t < 7.8; setLine(chain, hand, pp.clone().add(V3(0,1.2,0)));
      sweep.visible = (t > 10 && t < 11.8) || (t > 19 && t < 22); const sw = t < 12 ? (t - 10)/1.4 : ((t - 19) % 1.5)/1.2; sweep.position.set(kpos.x, .6, kpos.z); sweep.scale.setScalar(.5 + cl01(sw)*4.5); sweep.material.color.set(sw > .85 ? '#ffffff' : '#ff6b6b');
      slam.visible = t > 21 && t < 22.5; slam.position.set(kpos.x, .6, kpos.z); slam.scale.setScalar(1 + cl01((t-21)/1.2)*5);
      links.forEach((l,i) => { const u = cl01((t - 18.2 - i*.08)/.8); l.visible = t > 18 && t < 19.5; l.position.copy(hand).add(V3((i-3)*.2, -u*3, .2)); l.rotation.z = u*3 + i; });
      eye.visible = t > 23 && t < 28; eye.position.copy(head).add(V3(0,.1,0)); eye.scale.setScalar(1 + Math.sin(T*6)*.15);
      const gl = t > 24 && t < 26, aim = t < 25.4 ? pp.clone().add(V3(0,1.3,0)) : V3(-5,2,4); glare.visible = gl; beamBetween(glare, head, aim); glare.scale.x = glare.scale.z = t < 25.2 ? .4 : 2;
      key.visible = t > 29 && t < 32.5; key.position.set(kpos.x - .6, 1 + Math.max(0, 1.5 - (t-29)*1.5) + Math.sin(T*2)*.1, kpos.z + 1); key.rotation.y = T*2;
      key2.visible = t > 29 && t < 32.5; key2.position.set(kpos.x + .6, 1 + Math.max(0, 1.5 - (t-29)*1.5) + Math.sin(T*2+1)*.1, kpos.z + 1); key2.rotation.y = -T*2;
      const ap = t < 3 ? V3(4,.5,11) : V3(3.2 + Math.sin(T*.7)*.4, .5, kpos.z + 4.5); ally.position.copy(ap); ally.rotation.y = Math.atan2(kpos.x - ap.x, kpos.z - ap.z); ally.userData.walk(T, true); ally.visible = t < 32;
      vf.material = t > 33 ? M('#d8fff6',{glow:1}) : M('#5ff2d6',{glow:1}); showBurst(vb2, V3(0,1.4,-8.8), (t-33)/.8);
      pay.forEach((m,i) => { const t0 = 33.3 + i*.6, u = cl01((t-t0)/.8); m.visible = t > t0; m.position.set((i-1)*.9, 1.2 + u*1.4 + Math.sin(T*2+i)*.08, -8.8 + u*1.2); m.rotation.y = T*1.5; });
      L[3].hide = !(t > 32);
      showBurst(hit, pp.clone().lerp(kpos, .5).add(V3(0,1.6,0)), ((t*2.5) % 1) / .6 * ((t > 12.4 && t < 14.6) || (t > 26.8 && t < 28) ? 1 : -1));
      showBurst(die, kpos.clone().add(V3(0,1.5,0)), (t-29.2)/1);
      const h = hp(t); hud.t = t < 3 ? 'Dormant' : t > 33 ? 'Vault: key back · a Rift Gate each · the next Survey' : t > 29 ? 'A Threshold Key for each fighter' : hudBar(h*1.5, 180);
      L[0].hide = false; L[0].t = t < 3 ? 'Dormant' : t < 5 ? 'Rising · invulnerable' : t < 7.8 && t > 6 ? 'Chain pull · 6–16 blocks' : t > 10 && t < 11.6 ? 'Sweep wind-up' : t > 11.6 && t < 14.6 ? 'Open · double damage' : t > 18 && t < 19 ? 'Sheds its chains' : t > 19 && t < 22 ? (t > 21 ? 'Chain Slam' : 'Double sweep') : t > 23 && t < 28 ? (gl ? (t < 25.4 ? 'The Glare: charging' : 'Out of sight: the Glare misses') : 'Eye bared · faster') : t > 28 ? 'Falls' : 'Threshold Keeper';
      L[0].p.copy(kpos).add(V3(0,4.4,0));
      L[1].hide = !(t > 29 && t < 32.5); L[1].t = 'Two fighters, two keys'; L[1].p.set(kpos.x, 2.6, kpos.z + 1);
    }};
};

// 3. Vault, Chart and frame
function chartCanvas(){
  const c = document.createElement('canvas'); c.width = c.height = 256; const x = c.getContext('2d');
  x.fillStyle = '#e9e2b6'; x.fillRect(0,0,256,256); x.strokeStyle = '#8f875a'; x.lineWidth = 6; x.strokeRect(3,3,250,250);
  x.fillStyle = 'rgba(80,50,120,.12)'; x.beginPath(); x.arc(128,128,110,0,7); x.fill();
  x.setLineDash([4,5]); x.strokeStyle = '#93338f'; x.lineWidth = 2; x.beginPath(); x.arc(128,128,112,0,7); x.stroke();
  const sats = []; for (let i=0;i<6;i++){ const a = i/6*Math.PI*2 + .4, d = 62 + (i%3)*14; sats.push([128 + Math.cos(a)*d, 128 + Math.sin(a)*d]); }
  x.lineWidth = 1.5; for (const [sx,sy] of sats){ x.beginPath(); x.moveTo(128,128); x.lineTo(sx,sy); x.stroke(); }
  x.setLineDash([]); x.fillStyle = '#b8ad7c'; x.beginPath(); x.arc(128,128,24,0,7); x.fill(); for (const [sx,sy] of sats){ x.beginPath(); x.arc(sx,sy,9,0,7); x.fill(); }
  const px = window.ICONPIX ? window.ICONPIX('dragon-head') : []; for (const [ix,iy,col] of px){ x.fillStyle = col; x.fillRect(112 + ix*2, 112 + iy*2, 2, 2); }
  const [yx,yy] = sats[2]; x.strokeStyle = '#c0392b'; x.lineWidth = 3; x.beginPath(); x.moveTo(yx-6,yy-6); x.lineTo(yx+6,yy+6); x.moveTo(yx+6,yy-6); x.lineTo(yx-6,yy+6); x.stroke();
  x.fillStyle = '#5a4a2a'; x.font = 'bold 13px sans-serif'; x.fillText('N', 122, 22); x.font = '11px sans-serif'; x.fillText('32:1', 214, 244);
  const t = new TH.CanvasTexture(c); t.magFilter = TH.NearestFilter; return t;
}
function surveyCanvas(){
  const c = document.createElement('canvas'); c.width = c.height = 256; const x = c.getContext('2d'), r = rng(315);
  x.fillStyle = '#e9e2b6'; x.fillRect(0,0,256,256); x.fillStyle = '#2b2440'; x.fillRect(10,10,236,236);
  for (let i=0;i<26;i++){ const cx = 20 + r()*216, cy = 20 + r()*216, rr = 4 + r()*14; x.fillStyle = r() > .5 ? '#cfc79a' : '#bdb487'; x.beginPath(); x.ellipse(cx,cy,rr,rr*.7,r()*3,0,7); x.fill(); }
  x.fillStyle = '#d9d0a0'; x.beginPath(); x.ellipse(150,110,26,18,.4,0,7); x.fill();
  x.strokeStyle = '#d0302a'; x.lineWidth = 5; x.beginPath(); x.moveTo(140,100); x.lineTo(160,120); x.moveTo(160,100); x.lineTo(140,120); x.stroke();
  x.strokeStyle = '#8f875a'; x.lineWidth = 6; x.strokeRect(3,3,250,250);
  const t = new TH.CanvasTexture(c); t.magFilter = TH.NearestFilter; return t;
}
SC.intro_fs_vault = () => {
  const s = new TH.Scene(); s.background = skyBg('#1a1426','#07050c'); lights(s,.75,.85);
  const vb = new VB();
  for (let x=-4;x<=16;x++) for (let z=-5;z<=5;z++){ vb.add(x,0,z, (x+z)%6===0 ? C.brick2 : C.brick); if (z===-5) for (let y=1;y<=5;y++) vb.add(x,y,z, (x+y)%5===0 ? C.brick2 : C.brick); }
  for (let z=-4;z<=1;z++) for (let y=1;y<=5;y++) vb.add(6,y,z, C.brick2);
  for (const [x,z] of [[-3,-4],[-3,-3],[-2,-4]]) { vb.add(x,1,z,'barrel'); if (z===-4 && x===-3) vb.add(x,2,z,'barrel'); }
  for (const [x,z] of [[9,-3],[13,-3],[9,3],[13,3]]) { vb.add(x,0,z,'lava'); vb.add(x,1,z+(z<0?-1:1),'iron_bars'); }
  vb.add(11,4,-4,'lantern'); vb.build(s);
  const chest = new TH.Group(); chest.position.set(0,.5,-2.5); s.add(chest); bx(chest,0,.4,0,1.1,.8,1,'oak_planks'); const lid = new TH.Group(); lid.position.set(0,.8,-.5); chest.add(lid); bx(lid,0,.12,.5,1.12,.25,1.02,'spruce_planks'); bx(chest,0,.6,.51,.18,.24,.04,'#c9c9c9');
  const altar = blk(s,'void_altar',2,.5,-3.5);
  const fr = frame22(s, 11, .4, 0);
  const pl = person(); s.add(pl);
  const chart = itemModel('chart',.07), surv = itemModel('chart',.07); s.add(chart, surv);
  const map = new TH.Mesh(new TH.PlaneGeometry(4,4), new TH.MeshBasicMaterial({map:chartCanvas(), side:TH.DoubleSide})); map.position.set(2,3.4,1); s.add(map);
  const smap = new TH.Mesh(new TH.PlaneGeometry(4,4), new TH.MeshBasicMaterial({map:surveyCanvas(), side:TH.DoubleSide})); smap.position.set(2,3.4,1); s.add(smap);
  const ey = [0,1].map(() => { const m = itemModel('eye',.035); s.add(m); return m; });
  const b1 = burst(s,'#ffe2a0'), b2 = burst(s,'#6a3fd0');
  return {scene:s, cam:{fov:50}, labels:[{t:'Storeroom chest', p:V3(0,2.4,-2.5)},{t:'Cluster Chart', p:V3(), hide:true},{t:'The main stronghold: where the Eyrie stands', p:V3(2,3.6,1.1), hide:true},{t:'Your satellite', p:V3(), hide:true},{t:'', p:V3(11,2.2,0), hide:true},{t:'Keeper’s Survey · follow the X', p:V3(2,5.8,1.1), hide:true},{t:'A spent Void Altar', p:V3(2,2.2,-3.5), hide:true}],
    film:{dur:24, steps:[
      [0,'In the storeroom stands the chest the stronghold builders left.'],
      [2.5,'It holds the Cluster Chart and a Keeper’s Survey, beside a spent Void Altar. Barrels round it hold supplies.'],
      [6.5,'The Chart is a 32:1 map drawn round the main stronghold, which stands under the Eyrie. Every satellite is a dot, and you are one of them.'],
      [10,'The Survey is a map of the End with a red X on the nearest Keeper’s hall, the islands round it drawn in from the seed.'],
      [14,'In the portal room the 2×2 frame sits on a dais between lava pools and some of its Eyes are already in. Two are always missing.'],
      [18,'Add two more and it opens. Step in.']],
      cam(t){ return {p:kf([[0,3,3,6],[6.5,2.5,3.5,5.5],[13.5,2,3.4,4.6],[14,8,4,7],[18,11,5,6],[24,12,4,8]],t), t:kf([[0,0,1.2,-2.5],[6.5,2,3,1],[13.5,2,3.4,1],[14,11,1,0],[24,11,1,0]],t)}; }},
    update(T){ const t = this.ft, L = this.labels;
      const pp = kf([[0,0,.5,2],[14,0,.5,2],[15.5,9,.5,2.5],[20.5,9,.5,2.5],[21.5,11,.5,0]],t); pl.position.copy(pp); pl.rotation.y = t < 14 ? Math.PI : t < 21 ? -2.4 : Math.PI; pl.userData.walk(T, (t>14&&t<15.5)||(t>20.5&&t<21.5)); pl.visible = t < 21.8;
      lid.rotation.x = -1.3*cl01((t-1.5)/.8); showBurst(b1, V3(0,1.6,-2.3), (t-2.2)/.8);
      const cu = cl01((t-3)/1.4); chart.visible = t > 2.9 && t < 6.6; chart.position.set(lerp(0,.4,cu), 1.6 + Math.sin(cu*Math.PI)*1.2 - cu*.4, lerp(-2.3,.8,cu)); chart.rotation.y = T;
      const su = cl01((t-3.6)/1.4); surv.visible = t > 3.5 && t < 10.2; surv.position.set(lerp(0,-.5,su), 1.6 + Math.sin(su*Math.PI)*1.4 - su*.4, lerp(-2.3,.9,su)); surv.rotation.y = -T;
      const mu = cl01((t-6.4)/.8); map.visible = t > 6.4 && t < 10; map.scale.setScalar(.1 + mu*.9);
      const mu2 = cl01((t-10)/.8); smap.visible = t > 10 && t < 14; smap.scale.setScalar(.1 + mu2*.9);
      ey.forEach((e,i) => { const u = cl01((t - 16 - i*1.2)/.8); e.visible = t > 16 + i*1.2 && u < 1; e.position.set(lerp(9.6,10.5+i,u), lerp(2.2,1.2,u), lerp(2.2,.5,u)); });
      fr.userData.set(t < 16.8 ? 2 : t < 18 ? 3 : 4, t > 18.2); showBurst(b2, V3(11,1.3,0), (t-21.5)/.8);
      L[0].hide = t > 3; L[1].hide = !(t > 3 && t < 6.5); L[1].p.copy(chart.position).add(V3(0,.8,0)); L[6].hide = !(t > 2.5 && t < 6.5);
      L[2].hide = !(t > 7 && t < 10); L[3].hide = !(t > 7.5 && t < 10); L[3].p.set(2 + (75*Math.cos(2/6*Math.PI*2+.4)/256)*4*.98, 3.4 - (75*Math.sin(2/6*Math.PI*2+.4)/256)*4, 1.1);
      L[5].hide = !(t > 10.5 && t < 14);
      L[4].hide = !(t > 14); L[4].t = t < 18 ? `Eyes: ${t < 16.8 ? 2 : t < 18 ? 3 : 4} of 4` : 'Open';
    }};
};

// 3. Arrival on the satellite island: the room, its waystones and the arrival court
SC.intro_fs_arrival = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:40, y0:4, h:26, seed:91});
  const vb = new VB(); island(vb,0,9,0,12,sprouts(vb,0,9,0,.95,C.es,(x,z) => Math.abs(x)<=4 && Math.abs(z)<=4),92);
  for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++){ vb.add(x,10,z,(x+z)%2 ? C.pur2 : C.pur); if (z===-3 || x===-3) for (let y=11;y<=13;y++) if (hn(x,y,z) > .15) vb.add(x,y,z, y===13 ? C.pur2 : C.pur); if (x===3 && z<0) for (let y=11;y<=12;y++) vb.add(x,y,z,C.pur); }
  // waystones 15 out (drawn nearer)
  const ws = [V3(7,11,4), V3(-6,11,7)];
  ws.forEach((w,i) => { for (const [dx,dz] of [[-1,-1],[1,-1],[-1,1],[1,1]]) { vb.add(w.x+dx,w.y,w.z+dz, i ? C.pur : C.brick); vb.add(w.x+dx,w.y+1,w.z+dz, i ? C.pur : C.brick); } vb.add(w.x,w.y-1,w.z, i ? 'polished_void_slate' : C.brick2); });
  // the arrival court on its ledge, 30 out
  const CT = V3(-12,10,-10); island(vb,CT.x,9,CT.z,4.4,C.es,94); for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++) vb.add(CT.x+x,10,CT.z+z, (x+z)%2 ? C.es2 : 'worn_end_stone');
  for (const [dx,dz] of [[-3,-3],[3,-3],[-3,3],[3,3],[0,-4]]) for (let y=11;y<=13 + (dx===0?1:0);y++) vb.add(CT.x+dx,y,CT.z+dz, y===11 ? 'void_slate_bricks' : 'polished_void_slate');
  for (let x=-1;x<=1;x++) vb.add(CT.x+x,10.2,CT.z+1,'obsidian'); vb.add(CT.x+2,11,CT.z-1,C.es2); vb.add(CT.x+2,12,CT.z-1,C.es2);
  const E = V3(110, 12, -110), stones = [];
  for (let k=1;k<=12;k++){ const u = k/13, x = Math.round(lerp(12, E.x - 14, u)), z = Math.round(lerp(-12, E.z + 14, u)); island(vb,x,9 + Math.round(Math.sin(k)*1.5),z,1.6,C.es,200+k); stones.push(V3(x,10,z)); }
  island(vb,E.x,E.y,E.z,14,C.es,93); for (let i=0;i<8;i++){ const a = i/8*Math.PI*2; for (let y=1;y<=8+(i%2)*3;y++) vb.add(E.x + Math.round(Math.cos(a)*(8 + (i%3)*3)), E.y + y, E.z + Math.round(Math.sin(a)*(8 + (i%3)*3)), C.obs); }
  vb.build(s);
  const fr = frame22(s, 0, 10.5, -1.5); fr.userData.set(4, true);
  const g1 = riftGate(s, -2.2, 12, 1.6, Math.PI/2); g1.userData.set(false, true);
  const br = riftGate(s, 1.2, 12, -2.6, 0, '#5a4a5a'); br.userData.set(false, false); bx(br,.2,-.2,.82,.9,.06,.04,'#1a1024').rotation.z = .6; bx(br,-.3,.3,.82,.06,.7,.04,'#1a1024');
  const wg = ws.map((w,i) => { const g = riftGate(s, w.x, w.y + 3.2, w.z, i ? .9 : -.6); g.userData.set(true, false); return g; });
  const lan = [-1,1].map(sx => { const l = blk(s,'soul_lantern', ws[1].x + sx*1.4, 13.2, ws[1].z); l.material = l.material.clone(); l.material.transparent = true; return l; });
  const urn = bx(s, CT.x+2, 13.3, CT.z-1, .5,.6,.5,'terracotta');
  const rod = new TH.Group(); rod.position.set(CT.x-1.5, 11, CT.z-1.5); s.add(rod); bx(rod,0,.6,0,.6,1.2,.6,'obsidian'); const rr = blk(rod,'end_rod',0,1.7,0,{s:1.6}); rr.position.set(.4,1.6,-.4); rr.rotation.set(-.6,0,.7);
  cloudBoxes(s, 120, 90, 22, '#c9a3e0', .16, 4, 8).forEach(c => c.position.add(V3(50,0,-50)));
  dome(s, 210, '#c9a8ff', .045).position.copy(E).setY(-20);
  const dr = dragonModel(); dr.scale.setScalar(.8); s.add(dr);
  const pl = person(); s.add(pl);
  const b1 = burst(s,'#6a3fd0'), bo = bolt(s);
  return {scene:s, cam:{fov:50}, labels:[{t:'Frame home', p:V3(0,12.6,-1.5)},{t:'The island’s chained Rift Gate', p:V3(-2.2,13.6,1.6)},{t:'Broken Rift Gate: gates move', p:V3(1.2,13.6,-2.6)},{t:'Stepping stones', p:stones[5].clone().add(V3(0,3,0))},{t:'The Eyrie, 2,000–6,000 off', p:E.clone().add(V3(0,16,0))},{t:'Waystone · to a shrine or crypt', p:ws[0].clone().add(V3(0,5.4,0)), hide:true},{t:'Keeper’s waystone · blue lanterns', p:ws[1].clone().add(V3(0,5.4,0)), hide:true},{t:'Arrival court · the cut gates’ stones', p:CT.clone().add(V3(0,6,0)), hide:true},{t:'Wayfinder rod: toward a First well', p:CT.clone().add(V3(-1.5,4,-1.5)), hide:true}],
    film:{dur:28, steps:[
      [0,'You land at eight times your Overworld position, in a ruined hall on the matching satellite island.'],
      [3.5,'The room holds the frame home, the island’s chained Rift Gate, and a broken one: a hint that gates move.'],
      [8,'Just outside stand waystones with lit gates. Each hops you far out into the Wastes, to a shrine or a crypt. The one with blue soul lanterns reaches a Keeper’s hall.'],
      [13,'Further out on a ledge is the arrival court, built from the First’s old landing stones: the old frame flat in the paving, a cairn and urn, and a Wayfinder rod pointing at the nearest First well.'],
      [18.5,'No hostile mobs spawn here. Breath clouds drift at mid-height and the horizon shimmers like the inside of a dome.'],
      [23,'Stepping stones run toward the Eyrie, one every 64 blocks. It is a long walk. The chained gate is quicker, once you have a key.']],
      cam(t){ return {p:kf([[0,5,15,8],[3.5,4,15,7],[8,10,17,16],[12.5,4,17,16],[13,-4,16,4],[18,-4,15,2],[18.5,-6,16,16],[22.5,-14,22,22],[23,-12,18,12],[28,-8,16,10]],t), t:kf([[0,0,11.5,-1],[3.5,-.5,12,0],[8,2,12,5],[12.5,-4,12,6],[13,-12,11,-10],[18,-12,11,-10],[18.5,0,13,0],[22.5,20,16,-20],[23,60,12,-60],[28,100,16,-100]],t)}; }},
    update(T){ const t = this.ft, L = this.labels;
      const pp = kf([[0,0,10.5,0],[1,0,10.5,0],[2,0,10.5,1.5],[8,0,10.5,1.5],[10,3,10.5,4],[12.5,-2,10.5,5],[14,-6,10.5,-4],[18,-9,10.5,-7],[20,-2,10.5,-1],[28,-2,10.5,-1]],t);
      pl.position.copy(pp); pl.rotation.y = t < 9 ? 0 : t < 13 ? Math.PI : -2.4; pl.userData.walk(T, (t>1&&t<2)||(t>8&&t<10)||(t>10.5&&t<12.5)||(t>13&&t<18)||(t>18&&t<20)); pl.visible = t > .6;
      showBurst(b1, V3(0,11.5,-1.5), t/.9);
      lan.forEach((m,i) => m.material.opacity = 1); rr.scale.y = 1 + Math.sin(T*2)*.03;
      const a = T*.25; dr.position.set(E.x + Math.cos(a)*16, E.y + 18, E.z + Math.sin(a)*16); dr.lookAt(E.x + Math.cos(a+.2)*16, E.y + 18, E.z + Math.sin(a+.2)*16); dr.userData.anim(T);
      if (Math.random() < .02){ bo.userData.strike(E.clone().add(V3(8,10,0)), E.y + 36); bo.visible = true; } else if (Math.random() < .3) bo.visible = false;
      L[0].hide = t > 8; L[1].hide = !(t > 3.5 && t < 8) && !(t > 23); L[2].hide = !(t > 3.5 && t < 8);
      L[5].hide = L[6].hide = !(t > 8 && t < 13); L[7].hide = L[8].hide = !(t > 13 && t < 18.5);
      L[3].hide = !(t > 23); L[4].hide = !(t > 18.5);
    }};
};


// 6. The kill
SC.intro_fs_kill = () => {
  const s = new TH.Scene(); lights(s,.55,.65); atmos(s,{R:30, y0:0, h:24, seed:97, top:'#0c0618', bot:'#030207', col:'#ff9ae6'});
  const g = new TH.Group(); s.add(g); const E = eyrie(g, 16, 9, 10, 97);
  const co = []; for (let i=0;i<70;i++){ const a = i*2.4, d = 3 + Math.sqrt(i/70)*11; const c = new TH.Group(), k = i%4 ? 'domain_coral' : 'domain_coral_fan'; c.position.set(Math.cos(a)*d,.5,Math.sin(a)*d - 3); s.add(c); const live = blk(c,k,0,0,0,{ry:a}), dead = blk(c,'bleached_'+k,0,0,0,{ry:a}); dead.visible = false; c.userData.bleach = b => { live.visible = !b; dead.visible = b; }; co.push(c); }
  const D = rig('cluster-dragon', .42, () => { const m = dragonModel(); m.scale.setScalar(.8); return m; }); s.add(D.g);
  const pls = ['#3d7fd0','#d04f4f','#3fa35a'].map(c => { const p = person(c); s.add(p); return p; });
  const bc = E.cr.map(() => burst(s,'#ffd0f4')), bd = burst(s,'#ff9ae6'), bd2 = burst(s,'#e07cf5');
  const clouds = cloudBoxes(s, 100, 24, 17, '#d78fcf', .2, 5, 4); clouds.forEach(c => c.userData.y0 = c.position.y);
  const gates = [0,1,2,3].map(i => { const a = i/4*Math.PI*2 + .6; const gg = riftGate(s, Math.cos(a)*14, 2, Math.sin(a)*14 - 3, -a + Math.PI/2); gg.userData.set(false, true); return gg; });
  const gb = gates.map(() => burst(s,'#b77dff'));
  const ring = new TH.Group(); ring.position.copy(E.perch).setY(5.6); s.add(ring); for (let i=0;i<16;i++){ const a = i/16*Math.PI*2; bx(ring,Math.cos(a)*2.4,0,Math.sin(a)*2.4,.8,.6,.8,'bedrock'); }
  const pane = new TH.Mesh(new TH.CircleGeometry(2.1, 24), new TH.MeshBasicMaterial({map:starTex(8, 300, ['#9b7dff','#ffffff','#6fd8ff'])})); pane.rotation.x = -Math.PI/2; pane.position.y = .05; ring.add(pane); pane.visible = false;
  const loot = ['portal','drifting-eye','dragon-scale'].map(n => { const m = itemModel(n,.05); s.add(m); return m; });
  const heart = itemModel('dragon-heart',.07); s.add(heart);
  const gz = [0,1].map(() => { const m = grazerModel(); m.scale.setScalar(.7); s.add(m); return m; });
  const xo = Array.from({length:14}, (_,i) => bx(s,0,0,0,.28,.28,.28, i%2 ? '#b7ff5a' : '#e5ff8a', {glow:1}));
  const hud = {t:' ', hud:true};
  return {scene:s, cam:{fov:52}, labels:[{t:'',p:V3(),hide:true},{t:'',p:V3(),hide:true},{t:'',p:V3(),hide:true},hud],
    film:{dur:32, steps:[
      [0,'You come back with friends, at night. First the crystals: while they stand they heal the dragon, and each heal spills 3 XP at its pillar’s foot.'],
      [6,'Then the dragon, its health raised by a share for each friend. When it dies its storm collapses into a fog you can bottle.'],
      [13,'Every Rift Gate on the island snaps its chains and lights, one after another, half a second apart.'],
      [16.5,'The Eyrie Vault, high in the Spire, opens once for each of you with a Dragon Scale: a Rift Gate, a Drifting Ender Eye and a Sealed First Liquid every time, and two rolls more.'],
      [21.5,'The Heart is in your hand. A cluster’s first kill also leaves the egg.'],
      [25.5,'And everything starts to shiver: the domain’s life fades over three days. Grazers have five minutes, Wyrms a day; coral starts to bleach after two.']],
      cam(t){ return {p:kf([[0,20,12,18],[6,14,8,16],[9,6,10,14],[13,0,22,26],[16.5,6,9,6],[21.5,4,8,6],[25.5,16,10,14],[32,20,14,18]],t), t:kf([[0,0,6,-3],[6,0,10,-3],[9,0,7,-3],[13,0,2,-3],[16.5,0,5,-3],[21.5,1,6,-1],[25.5,0,3,-3]],t)}; }},
    update(T){ const t = this.ft, L = this.labels;
      E.cr.forEach((c,i) => { const tc = 1 + i*.5; c.visible = t < tc; c.rotation.set(T,T,0); showBurst(bc[i], E.tops[i], (t-tc)/.6); });
      xo.forEach((o,i) => { const k = i % 10, tc = 1 + k*.5, u = ((T*.7 + i*.13) % 1); o.visible = t < tc && t < 6; const tp = E.tops[k]; o.position.set(tp.x + Math.cos(i*2.3)*1.4*u, tp.y - u*(tp.y - .8), tp.z + Math.sin(i*2.3)*1.4*u); });
      const alive = t < 8.5, a = T*.35;
      if (alive){ D.g.position.set(Math.cos(a)*9, 11, Math.sin(a)*9 - 3); D.face(-Math.sin(a), Math.cos(a)); D.pose([['fly', T]]); }
      else { const u = t - 8.5; D.g.position.set(0, 11 + Math.min(u,6)*.8, -3); D.g.rotation.y += .01; D.pose([['death', u*1.6]]); }
      D.g.visible = t < 15; D.g.scale.setScalar(t > 13.5 ? Math.max(.01, 1 - (t-13.5)/1.4) : 1);
      showBurst(bd, D.g.position, (t-8.5)/1); showBurst(bd2, V3(0,16,-3), (t-14)/1.2);
      clouds.forEach(c => { const u = cl01((t-9.5)/3); c.position.y = lerp(c.userData.y0, 3 + (c.userData.v+.2)*3, ss(u)); c.material = u > .5 ? M('#8a8494',{op:.28,flat:1}) : M('#d78fcf',{op:.2,flat:1}); c.position.x += c.userData.v*.016; });
      gates.forEach((gg,i) => { const tl = 13.4 + i*.5; gg.userData.set(t > tl, t < tl); showBurst(gb[i], gg.position, (t-tl)/.7); });
      pane.visible = false;
      pls.forEach((p,i) => { const ang = i*2.1 + .4, r0 = 6 + i; const pp = t < 16.5 ? V3(Math.cos(ang)*r0, 1, Math.sin(ang)*r0 - 3) : V3(Math.cos(ang)*3.4, 1, Math.sin(ang)*3.4 - 3 + 4); p.position.copy(pp); p.rotation.y = Math.atan2(-pp.x, -3 - pp.z); p.userData.walk(T, t > 15.5 && t < 16.5); });
      loot.forEach((m,i) => { const t0 = 17.5 + i*1.1; m.visible = t > t0 && t < 21.5; const u = cl01((t-t0)/.8); m.position.set(lerp(0, Math.cos(i*2.1+.4)*2.4, u), 6.4 + Math.sin(u*Math.PI)*1.5, -3 + lerp(0, Math.sin(i*2.1+.4)*2.4 + 2, u)); m.rotation.y = T*2; });
      heart.visible = t > 21.5; const hu = cl01((t-21.5)/1.2); heart.position.copy(pls[0].position.clone().add(V3(.4, 1.5 + (1-hu)*2, .3))); heart.rotation.y = T;
      co.forEach(c => { const dd = Math.hypot(c.position.x, c.position.z + 3), w = (t - 26)*3; c.userData.bleach(w > dd); });
      gz.forEach((m,i) => { const b = T*.15 + i*3; m.position.set(Math.cos(b)*8 + (t > 25.5 ? Math.sin(T*40+i)*.07 : 0), 6 + i, Math.sin(b)*8 - 3); m.rotation.y = -b; m.userData.anim(T); if (t > 26) m.traverse(o => { if (o.isMesh) o.material = M('#8a8494'); }); });
      L[0].hide = !(t < 8.5); L[0].t = 'Eyrie Dragon'; L[0].p.copy(D.g.position).add(V3(0,3,0));
      L[1].hide = !(t > 10 && t < 13); L[1].t = 'The storm collapses into fog'; L[1].p.set(-8,5,6);
      L[2].hide = !(t > 16.5 && t < 21.5); L[2].t = 'Eyrie Vault open'; L[2].p.copy(E.perch).add(V3(0,1,0));
      hud.t = t < 6 ? `Crystals ${Math.max(0, 10 - Math.max(0, Math.floor((t-1)/.5) + 1))} of 10` : t < 13 ? 'The dragon falls' : t < 16.5 ? `Rift Gates lit ${Math.max(0, Math.min(4, Math.floor((t-13.4)/.5) + 1))} of 4` : t < 25.5 ? 'Heart · head · wings · vault' : 'Destabilised: the life fades over three days';
    }};
};

// 7. The sky from home
SC.intro_fs_home = () => {
  const s = new TH.Scene(); nightSky(s, '#040612', '#18203f', 1200, 77); lights(s,.35,.3);
  const vb = new VB(); grassDisc(vb, 40, 0, 7);
  for (let x=-3;x<=3;x++) for (let z=-3;z<=2;z++){ for (let y=1;y<=3;y++) if (x===-3||x===3||z===-3||z===2) vb.add(x,y,z, y===2 && x===0 && z===2 ? '#f0c060' : (Math.abs(x)===3 && (z===-3||z===2)) ? 'oak_log' : 'oak_planks', y===2 && x===0 && z===2 ? {glow:1} : undefined); vb.add(x,4,z,'dark_oak_planks'); }
  for (const [x,z,h] of [[-12,-8,5],[10,-14,4],[14,8,5],[-16,10,4],[-6,-20,5]]) tree(vb,x,0,z,h);
  vb.build(s);
  const pls = ['#3d7fd0','#d04f4f','#3fa35a'].map((c,i) => { const p = person(c); p.position.set(-2 + i*2, .5, 6 + (i%2)); p.rotation.y = Math.PI; s.add(p); return p; });
  const D = 260, figs = [], center = [0, .62];
  // one merged star for the Eyrie's gates, one star per satellite, a dimmer cluster lower down
  figs.push(figure(s, center[0], center[1], D, 14, 7, '#d8c0ff', 501));
  for (let i=0;i<6;i++){ const a = i/6*Math.PI*2 + .3, el = center[1] + Math.sin(a)*.16, az = center[0] + Math.cos(a)*.28; figs.push(figure(s, az, el, D, 5, 3 + (i%3), '#ffffff', 510+i)); }
  figs.push(figure(s, .95, .26, D, 9, 5, '#d8c0ff', 531));
  for (let i=0;i<4;i++){ const a = i/4*Math.PI*2, el = .26 + Math.sin(a)*.08, az = .95 + Math.cos(a)*.14; figs.push(figure(s, az, el, D, 3.5, 3, '#ffffff', 540+i)); }
  figs.forEach(f => f.userData.set(0, 0));
  // constellation lines: stars within 6,000 blocks are joined
  const links = [];
  for (let i=1;i<=6;i++) links.push([0,i]);
  for (let i=8;i<=11;i++) links.push([7,i]);
  const lm = new TH.LineBasicMaterial({color:'#c9c4ff', transparent:true, opacity:0, depthWrite:false});
  const lp = []; links.forEach(([a,b]) => lp.push(figs[a].position, figs[b].position));
  s.add(new TH.LineSegments(new TH.BufferGeometry().setFromPoints(lp), lm));
  const wash = new TH.Mesh(new TH.SphereGeometry(200, 24, 16), new TH.MeshBasicMaterial({color:'#5a2aa0', transparent:true, opacity:0, side:TH.BackSide, depthWrite:false})); s.add(wash);
  const chained = [3,5];  // two satellite links still in chains: dim until the dragon is gone
  const hud = {t:' ', hud:true};
  const lp0 = (f, dy) => f.position.clone().multiplyScalar(.95).add(V3(0,dy,0));
  return {scene:s, cam:{fov:55}, labels:[{t:'Your Eyrie: its gates as one star', p:lp0(figs[0],-20), hide:true},{t:'Its satellites', p:lp0(figs[2],-10), hide:true},{t:'A link still in chains', p:lp0(figs[chained[0]],-9), hide:true},{t:'Another cluster', p:lp0(figs[7],-14), hide:true},{t:'Named through First-sight', p:lp0(figs[0],22), hide:true},hud],
    film:{dur:28, steps:[
      [0,'Back home in the Overworld, night falls.'],
      [4,'Every Rift Gate is a star, lit or not. Gates within 256 blocks of each other merge, so the Eyrie end of all its links shows as one bright purple star.'],
      [9,'Direction in the sky is compass direction in the End, and the higher a star sits, the nearer it is.'],
      [13,'Each satellite’s star is joined by a faint line to its own Eyrie’s: the Eyrie with its satellites round it. A link still in chains shows dim and steady; the ones you lit are brighter.'],
      [18,'Another cluster sits lower and fainter, further off. By eye it is all faint.'],
      [22,'Through a First-sight spyglass the view goes violet and the stars take names. Everyone on the server sees the same sky.']],
      cam(t){ return {p:kf([[0,0,6,26],[4,0,4,22],[9,0,2,14],[28,0,2,12]],t), t:kf([[0,0,3,0],[4,0,40,-60],[9,0,120,-170],[13,0,150,-175],[18,60,110,-190],[22,0,140,-200],[28,10,140,-200]],t)}; }},
    update(T){ const t = this.ft, L = this.labels, first = t > 22;
      figs.forEach((f,i) => { const t0 = i === 0 ? 5 : i < 7 ? 6 + i*.5 : 18 + (i-7)*.3; const u = cl01((t - t0)/1.2);
        const base = i === 0 ? .95 : i < 7 ? (chained.includes(i) ? .3 : .7) : .4;
        f.userData.set(u*Math.min(1, base*(first ? 1.35 : 1) + Math.sin(T*2+i)*.05), .22); });
      lm.opacity = cl01((t-13)/1.5)*(first ? .55 : .3);
      wash.material.opacity = first ? .16*cl01((t-22)/1) : 0;
      L[0].hide = !(t > 5.5 && t < 22); L[1].hide = !(t > 13 && t < 22); L[2].hide = !(t > 14.5 && t < 22); L[3].hide = !(t > 18.5); L[4].hide = !first;
      hud.t = first ? 'First-sight spyglass · names' : t > 4 ? 'Naked eye · faint' : ' ';
    }};
};

// ======================================================================
// SCALE AND GEOMETRY
// ======================================================================
// A small stand-in for the mod's ClusterLattice: same rules and numbers (not the same random stream).
// Satellite counts 3 to 11: 5 to 7 weigh 1, each step further out weighs half the one before.
function satCount(u){ const w = []; let tot = 0; for (let n=3;n<=11;n++){ const x = Math.pow(.5, Math.max(0, Math.abs(n-6)-1)); w.push([n,x]); tot += x; } let pick = u*tot; for (const [n,x] of w){ pick -= x; if (pick < 0) return n; } return 11; }
// Wild nests: half the clusters hold 1 or 2, centred 157.5 to 307.5 past the domain's edge, each with a domain of 150.
function latticeOf(seed, spacing=4000, lo=-3, hi=3){
  const out = [];
  for (let i=lo;i<hi;i++) for (let j=lo;j<hi;j++){
    const r = rng((seed*73856093) ^ (i*19349663) ^ (j*83492791)); let cx, cz;
    if (i === 0 && j === 0){ const a = r()*Math.PI*2, d = 600 + r()*600; cx = Math.cos(a)*d; cz = Math.sin(a)*d; }
    else { cx = (i + .5)*spacing + (r()*2-1)*.2*spacing; cz = (j + .5)*spacing + (r()*2-1)*.2*spacing; }
    const n = satCount(r()), sats = []; let far = 0;
    for (let k=0;k<n;k++){ const a = k/n*Math.PI*2 + (r()-.5)*.6 + r()*.3, d = 250 + r()*500; sats.push([cx + Math.cos(a)*d, cz + Math.sin(a)*d]); far = Math.max(far, d); }
    const dom = far + 250, wild = [];
    if (r() < .5){ const want = 1 + Math.floor(r()*2);
      for (let k=0;k<want;k++) for (let t=0;t<8;t++){ const a = r()*Math.PI*2, d = dom + 157.5 + r()*150, x = cx + Math.cos(a)*d, z = cz + Math.sin(a)*d;
        if (wild.some(w => Math.hypot(w.x - x, w.z - z) < 315)) continue; wild.push({x, z, r:150}); break; } }
    out.push({i, j, cx, cz, cell:[(i+.5)*spacing, (j+.5)*spacing], sats, dom, wild});
  }
  return out;
}
const SEED = 20261214;

SC.intro_sc_lattice = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#0d0a16'); lights(s,.85,.7);
  const U = 100, SP = 4000/U, LO = -2, HI = 2, cl = latticeOf(SEED, 4000, LO, HI);
  const ow = new TH.Group(), end = new TH.Group(); s.add(end, ow); end.position.y = -1;
  const gp = []; for (let k=LO;k<=HI;k++){ gp.push(V3(k*SP,0,LO*SP), V3(k*SP,0,HI*SP), V3(LO*SP,0,k*SP), V3(HI*SP,0,k*SP)); }
  const grid = new TH.LineSegments(new TH.BufferGeometry().setFromPoints(gp), new TH.LineBasicMaterial({color:'#6a5a8a', transparent:true, opacity:0})); ow.add(grid);
  const ground = new TH.Mesh(new TH.PlaneGeometry(SP*(HI-LO), SP*(HI-LO)), new TH.MeshBasicMaterial({color:'#24402a', transparent:true, opacity:.6})); ground.rotation.x = -Math.PI/2; ground.position.y = -.2; ow.add(ground);
  const origin = flag('#f0b648'); origin.scale.setScalar(1.4); ow.add(origin); const spawnBand = ringBand(ow, 6, 12, '#f0b648', .05, .25);
  const C0 = cl.map(c => { const m = bx(ow,0,0,0,1.4,1.4,1.4,'#e8e0ff',{glow:1}); const cc = bx(ow,c.cell[0]/U,.2,c.cell[1]/U,.6,.2,.6,'#6a5a8a'); m.userData = c; return m; });
  const SAT = cl.map(c => c.sats.map(([x,z]) => { const m = bx(ow,x/U,.3,z/U,.8,.8,.8,'#9fd0ff',{glow:1}); return m; }));
  const SPK = cl.map(c => { const pts = []; c.sats.forEach(([x,z]) => pts.push(V3(c.cx/U,.3,c.cz/U), V3(x/U,.3,z/U))); const l = new TH.LineSegments(new TH.BufferGeometry().setFromPoints(pts), new TH.LineBasicMaterial({color:'#9fd0ff', transparent:true, opacity:.6})); ow.add(l); return l; });
  const DOM = cl.map(c => { const r = ringLine(ow, c.dom/U, '#c58cff', .4, .9); r.position.set(c.cx/U, 0, c.cz/U); return r; });
  // the End copy: the same picture, eight times larger
  const eg = new TH.Group(); end.add(eg);
  const ebg = new TH.Mesh(new TH.PlaneGeometry(SP*(HI-LO), SP*(HI-LO)), new TH.MeshBasicMaterial({color:'#140c26'})); ebg.rotation.x = -Math.PI/2; ebg.position.y = -.3; eg.add(ebg);
  cl.forEach(c => { disc(eg, c.dom/U, '#7b4f8c', 0, .35).position.set(c.cx/U, 0, c.cz/U); bx(eg,c.cx/U,.2,c.cz/U,.9,.3,.9,'#ff7ad9',{glow:1}); c.sats.forEach(([x,z]) => bx(eg,x/U,.2,z/U,.45,.3,.45,C.es)); });
  const WILD = []; cl.forEach(c => c.wild.forEach(w => { const d = disc(eg, w.r/U, '#b04a6a', .05, .5); d.position.set(w.x/U, 0, w.z/U); const rr = ringLine(eg, w.r/U, '#ff9ab8', .3, .9); rr.position.set(w.x/U, 0, w.z/U); const m = bx(eg, w.x/U, .25, w.z/U, .5, .35, .5, '#ff9ab8', {glow:1}); WILD.push(d, rr, m); }));
  const wildOne = cl.filter(c => c.wild.length).sort((a,b) => Math.hypot(a.cx,a.cz) - Math.hypot(b.cx,b.cz))[0];
  const hud = {t:' ', hud:true};
  const spawn = cl.find(c => c.i === 0 && c.j === 0);
  return {scene:s, cam:{fov:45}, labels:[{t:'(0, 0)', p:V3(0,4,0), hide:true},{t:'Spawn cluster', p:V3(), hide:true},{t:'Cell: 4,000 × 4,000', p:V3(-SP*1.5, 2, -SP*1.5), hide:true},{t:'Domain: farthest satellite + 250', p:V3(), hide:true},{t:'Wild nest · its own domain', p:V3(), hide:true},{t:'The Overworld copy, for size', p:V3(0,6,0), hide:true},hud],
    film:{dur:36, steps:[
      [0,'Everything starts from the world seed. The Overworld is cut into square cells, 4,000 blocks a side.'],
      [4.5,'Each cell holds one cluster. Its centre is the cell’s centre moved by up to a fifth of the spacing.'],
      [9,'The spawn cell is special: its cluster sits 600 to 1,200 blocks from 0, 0, so one is always near spawn.'],
      [13,'Each cluster gets 3 to 11 satellites, most often 5 to 7, each 250 to 750 blocks from its centre. Strongholds go there.'],
      [18,'A domain’s radius is its farthest satellite plus 250. Spacing, jitter and margin are checked so domains never overlap.'],
      [22,'The End reads the same lattice times 8: Eyries 32,000 apart, satellites 2,000 to 6,000 out, domains up to 8,000 across.'],
      [28.5,'Half the clusters also hold one or two wild dragons’ nests just past the domain’s edge, each with a small domain of its own, kept clear of every other.']],
      cam(t){ const z = t < 22 ? 1 : lerp(1, 8, ss(cl01((t-22)/5))); const zz = t > 28 ? lerp(z, 5, ss(cl01((t-28)/3))) : z;
        return {p:kf([[0,0,150,110],[9,0,70,50],[13,30,90,70],[18,0,150,110],[22,0,150,110]],t).multiplyScalar(t < 22 ? 1 : zz), t:V3(0,0,0)}; }},
    update(T){ const t = this.ft, L = this.labels;
      grid.material.opacity = cl01(t/2)*.8;
      C0.forEach(m => { const c = m.userData, k = c.i === 0 && c.j === 0 ? ss(cl01((t-9.5)/2)) : ss(cl01((t-5)/2.5)); const sx = c.i === 0 && c.j === 0 ? lerp(c.cell[0], c.cx, k) : lerp(c.cell[0], c.cx, k), sz = c.i === 0 && c.j === 0 ? lerp(c.cell[1], c.cz, k) : lerp(c.cell[1], c.cz, k); m.position.set(sx/U, .6, sz/U); m.visible = t > 4; m.rotation.y = T; });
      spawnBand.visible = t > 9 && t < 13.5; origin.visible = t > 8.5 && t < 22;
      SAT.forEach((ss2,ci) => ss2.forEach((m,k) => { const u = cl01((t - 13 - k*.25 - ci*.05)/.5); m.visible = u > 0; m.scale.setScalar(.8*u); }));
      SPK.forEach(l => l.visible = t > 14);
      DOM.forEach((r,i) => { const u = ss(cl01((t - 18 - i*.05)/2)); r.visible = u > 0; r.scale.setScalar(Math.max(.01,u)); });
      const ek = ss(cl01((t-22)/5)); end.visible = t > 22; end.scale.set(lerp(1,8,ek), 1, lerp(1,8,ek)); eg.visible = t > 22;
      ow.position.y = t > 22 ? 2 : 0; ground.visible = t < 22;
      WILD.forEach(m => m.visible = t > 28.5);
      L[0].hide = !(t > 8.5 && t < 22); L[1].hide = !(t > 10 && t < 18); L[1].p.set(spawn.cx/U, 4, spawn.cz/U);
      L[2].hide = !(t > 1 && t < 9); L[3].hide = !(t > 19 && t < 22); L[3].p.set(spawn.cx/U + spawn.dom/U, 2, spawn.cz/U);
      L[4].hide = !(t > 29.5 && wildOne); if (wildOne){ const w = wildOne.wild[0]; L[4].p.set(w.x/U*8, 4, w.z/U*8); } L[5].hide = !(t > 24 && t < 28.5);
      hud.t = t < 22 ? 'Overworld · spacing 4,000 · 1 square = 4,000 blocks' : `End · ×8 · spacing 32,000${t > 28.5 ? ' · wild domain radius 1,200' : ''}`;
    }};
};

// Roll the lattice for a new seed, switch spacing and dimension
SC.intro_sc_seed = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#0d0a16'); lights(s,.85,.7);
  const g = new TH.Group(); s.add(g); const hud = {t:' ', hud:true}, L = [{t:'Spawn cluster', p:V3()},{t:'(0, 0)', p:V3(0,4,0)},{t:'', p:V3()}, hud];
  let seed = SEED, sp = 4000, dim = 'ow', marks = [];
  const build = () => {
    while (g.children.length) g.remove(g.children[0]);
    const U = sp/40, cl = latticeOf(seed, sp, -3, 4), W2 = 7*40;
    const bg = new TH.Mesh(new TH.PlaneGeometry(W2, W2), new TH.MeshBasicMaterial({color: dim === 'ow' ? '#24402a' : '#120a22'})); bg.rotation.x = -Math.PI/2; bg.position.set(20,-.3,20); g.add(bg);
    const gp = []; for (let k=-3;k<=4;k++){ gp.push(V3(k*40,0,-120), V3(k*40,0,160), V3(-120,0,k*40), V3(160,0,k*40)); }
    g.add(new TH.LineSegments(new TH.BufferGeometry().setFromPoints(gp), new TH.LineBasicMaterial({color: dim === 'ow' ? '#4f7a55' : '#3a2a5a'})));
    marks = []; let ns = 0, nw = 0;
    cl.forEach(c => { const x = c.cx/U, z = c.cz/U; ns += c.sats.length; nw += c.wild.length;
      c.wild.forEach(w => { const wx = w.x/U, wz = w.z/U; if (dim === 'ow'){ bx(g,wx,.4,wz,.9,.8,.9,'#b04a6a'); ringLine(g, w.r/U, '#ff9ab8', .2, .5).position.set(wx,0,wz); } else { disc(g, w.r/U, '#b04a6a', .01, .45).position.set(wx,0,wz); ringLine(g, w.r/U, '#ff9ab8', .3, .9).position.set(wx,0,wz); const m = bx(g,wx,.4,wz,1.1,.8,1.1,'#ff9ab8',{glow:1}); marks.push(m); } });
      if (dim === 'ow'){ bx(g,x,.6,z,2.2,1.2,2.2,C.brick); c.sats.forEach(([sx,sz]) => bx(g,sx/U,.4,sz/U,1.1,.8,1.1,'#8a8a90')); ringLine(g, c.dom/U, '#9fd0ff', .2, .35).position.set(x,0,z); }
      else { disc(g, c.dom/U, '#7b4f8c', 0, .32).position.set(x,0,z); ringLine(g, c.dom/U, '#c58cff', .3, .8).position.set(x,0,z); const e = bx(g,x,.5,z,2.2,1,2.2,'#ff7ad9',{glow:1}); marks.push(e); c.sats.forEach(([sx,sz]) => bx(g,sx/U,.3,sz/U,1,.6,1,C.es)); }
      if (c.i === 0 && c.j === 0) L[0].p.set(x, 5, z); });
    const fl = flag('#f0b648'); fl.scale.setScalar(1.5); g.add(fl);
    const k = dim === 'ow' ? 1 : 8;
    hud.t = `Seed ${seed} · ${dim === 'ow' ? 'Overworld' : 'End'} · clusters ${fmt(sp*k)} apart · ${cl.length} clusters, ${ns} satellites, ${nw} wild nests`;
    L[2].t = dim === 'ow' ? `Satellites ${fmt(250)}–${fmt(750)} out` : `Satellites ${fmt(2000)}–${fmt(6000)} out`; const c3 = cl[cl.length - 10]; L[2].p.set(c3.cx/U, 4, c3.cz/U);
  };
  build();
  return {scene:s, labels:L, cam:{target:V3(20,0,20), dist:330, el:1.1, az:.2, min:60, max:600},
    act(a){ if (a === 'seed') seed = 1 + Math.floor(Math.random()*99999999); if (a === 'space') sp = sp === 4000 ? 6000 : 4000; if (a === 'dim') dim = dim === 'ow' ? 'end' : 'ow'; build(); },
    update(T){ marks.forEach(m => m.rotation.y = T); }};
};






}
