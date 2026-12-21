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
const walkTime = blocks => clock(blocks/4.317);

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
function seaTex(seed=9, rep=12, star=.985){
  const c = document.createElement('canvas'); c.width = c.height = 64; const x = c.getContext('2d'), r = rng(seed);
  for (let i=0;i<64;i++) for (let j=0;j<64;j++){ const v = r(); x.fillStyle = v > star + .01 ? '#3a2c5a' : `hsl(262,35%,${2+v*4}%)`; x.fillRect(i,j,1,1); }
  const t = new TH.CanvasTexture(c); t.wrapS = t.wrapT = TH.RepeatWrapping; t.repeat.set(rep,rep); t.magFilter = TH.NearestFilter; return t;
}
function voidSea(g, size, y, seed, rep){ const t = seaTex(seed, rep); const m = new TH.Mesh(new TH.PlaneGeometry(size,size), new TH.MeshBasicMaterial({map:t})); m.rotation.x = -Math.PI/2; m.position.y = y; g.add(m); return t; }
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
const ghost = (m, col='#c9a8ff') => { m.traverse(o => { if (o.isMesh) o.material = M(col, {op:.5, glow:1, flat:1}); }); return m; };
const hudOf = S => { const h = S.labels[S.labels.length-1]; h.hud = true; h.t = ' '; return h; };

// ======================================================================
// WHERE IT STANDS
// ======================================================================

// The second playtest's fixes, each a short film (PR 144).
SC.intro_fixes = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:30, y0:-4, h:24, seed:144});
  const bg0 = s.background;
  const defs = {
    orbs:{name:'Grazer orbs', build(g){
      const vb = new VB(); island(vb,0,0,0,9,(x,z,n) => n > .7 ? 'breath_moss' : C.es,44); vb.build(g);
      cloudBoxes(g, 12, 12, 9.5, '#d78fcf', .12, 7);
      this.gz = rig('breath-grazer', 1.6, grazerModel); g.add(this.gz.g);
      this.pl = person(); g.add(this.pl);
      this.b = [0,1].map(() => { const m = itemModel('breath-gel',.06); g.add(m); return m; });
      this.fx = [burst(g,'#ff9ae6'), burst(g,'#ff9ae6')];
      this.bottle = itemModel('gel-block',.07); g.add(this.bottle);
    }, film:{dur:20, steps:[
      [0,'Each Breath Grazer trails three orbs of breath on tethers behind it.'],
      [3.5,'Hit an orb to pop it. It drops Breath Gel, and the Grazer flinches. In PR 144 this was a Breath Bulb; since PR 262 it is gel.'],
      [7.5,'Pop a second one and it is startled: it flees for ten seconds, rising and drifting away.'],
      [12,'The last orb is never taken. The others grow back one at a time, five minutes each, and only while the Grazer is fed.'],
      [16,'Breath Gel is a brewing base, and nine make a Breath Gel Block you never take fall damage on. Dragon’s Breath comes only from the dragon.']],
      cam:t => ({p:kf([[0,-9,8,10],[7,-8,8,9],[9,2,12,18],[12,-6,9,11],[16,-6,5,8],[20,-5,5,7]],t), t:kf([[0,0,5,0],[7,0,5,0],[9,6,7,0],[12,0,5,0],[16,-3,3,1],[20,-3,3,1]],t)})},
    upd(t,T,L){ const d = defs.orbs, G = d.gz;
      const flee = t > 8.3 && t < 12, fu = flee ? t - 8.3 : 0;
      G.g.position.set(Math.sin(T*.4)*.6 + fu*2.6, 5 + Math.sin(T*.9)*.3 + fu*1.3, Math.cos(T*.3)*.4); G.face(flee ? 1 : -.6, flee ? 0 : .8);
      const list = [[t > 12 ? 'feed' : flee ? 'flee' : 'drift', T]];
      if (t > 3.8 && t < 12) list.push(['pop_left', t-3.8]);
      if (t > 7.8) list.push(['pop_right', t > 12 ? 9 : t-7.8]);
      if (t > 7.8 && t < 8.6) list.push(['startled', t-7.8]);
      if (t >= 12) list.push(['pop_left', 1.4*(1 - cl01((t-12)/3))]);
      G.pose(list);
      d.pl.position.set(-3, 1, 2.5); d.pl.rotation.y = .9; d.pl.userData.walk(T, false); d.pl.rotation.x = (t > 3.4 && t < 3.9) || (t > 7.4 && t < 7.9) ? -.25 : 0;
      const sl = G.at('sac_left'), sr = G.at('sac_right');
      showBurst(d.fx[0], sl, (t-3.8)/.6); showBurst(d.fx[1], sr, (t-7.8)/.6);
      d.b.forEach((b,i) => { const t0 = i ? 7.9 : 3.9; b.visible = t > t0; const u = cl01((t-t0)/1.2); const from = i ? V3(2,6,0) : V3(-1.5,6,1); b.position.set(lerp(from.x, -1.6 + i*.7, u), lerp(from.y, 1.6, u) + (u >= 1 ? Math.sin(T*2+i)*.12 : 0), lerp(from.z, 1.8, u)); b.rotation.y = T + i; });
      d.bottle.visible = t > 16; d.bottle.position.set(-1.2, 2.1 + Math.sin(T*2)*.1, 1.8); d.bottle.rotation.y = -T;
      const orbs = t < 3.8 ? 3 : t < 7.8 ? 2 : t < 15 ? 1 : 2;
      lab(L,0, t < 12 ? `Orbs ${orbs} / 3` : t < 15 ? `Next orb in ${clock(300*(1 - cl01((t-12)/3)))}` : 'Orbs 2 / 3', G.g.position.clone().add(V3(0,2.4,0)));
      L[1].hide = t < 4; lab(L,1, t < 16 ? 'Breath Gel' : '9 Breath Gel = a Breath Gel Block', V3(-1.2,2.6,1.8));
      L[2].hide = !flee; lab(L,2,'Startled: flees 10 s', G.g.position.clone().add(V3(0,3.4,0))); L[2].hide = !flee;
      L[5].t = 'PR 144 · Breath Gel since PR 262';
    }},
    leap:{name:'Drifter leap', fog:['#130b22',40,120], build(g){
      this.tx = voidSea(g, 200, 0, 7, 16);
      const vb = new VB(); island(vb,26,2,0,8,C.es,61); vb.build(g);
      this.dr = rig('void-drifter', 2.2, () => { const m = drifterModel(); m.scale.setScalar(1.3); return m; }); g.add(this.dr.g);
      this.pl = person(); g.add(this.pl); this.sp = burst(g,'#9fe3ff'); this.fl = [];
      for (let i=0;i<10;i++) this.fl.push(spark(g,'#e8f6ff','effect',.35));
      this.arc = new TH.Line(new TH.BufferGeometry().setFromPoints(Array.from({length:40}, (_,i) => { const u = i/39; return V3(-8 + u*26, 1 + 13*4*u*(1-u), 0); })), new TH.LineDashedMaterial({color:'#9fe3ff', dashSize:.6, gapSize:.4, transparent:true, opacity:.6})); this.arc.computeLineDistances(); g.add(this.arc);
    }, film:{dur:20, steps:[
      [0,'A large Void Drifter carries a rider over the tears like a horse, at about 8.5 blocks a second since PR 297: steer, sprint, rise.'],
      [3,'Hold jump to charge a leap, as on a horse. A tap gives 0.4 of a full leap.'],
      [6,'Let go. In PR 144 a full leap rose about 13 blocks. Since PR 227 a full breach clears about 110, from the sea up onto the islands, and carries about 60 forward.'],
      [9.5,'If it comes down over land, you are thrown ashore.'],
      [12,'A rider flung from a full leap gets three seconds of Slow Falling, so the landing cannot hurt.'],
      [15.5,'The Drifter never dives. A rider taken under the tears is carried home like anyone else.']],
      cam:t => ({p:kf([[0,-22,5,14],[5,-14,4,12],[7,-6,12,26],[11,6,10,26],[15,10,8,24],[20,6,7,24]],t), t:kf([[0,-14,1,0],[5,-8,2,0],[7,2,6,0],[11,14,4,0],[15,20,3,0],[20,14,2,0]],t)})},
    upd(t,T,L){ const d = defs.leap; d.tx.offset.set(T*.004, T*.002);
      let p, a = 'ridden', up = 0;
      if (t < 3) p = V3(lerp(-26, -8, t/3), 1, 0);
      else if (t < 6){ p = V3(-8, 1 - (t-3)/3*.5, 0); }
      else if (t < 9.2){ const u = (t-6)/3.2; p = V3(-8 + u*24, 1 + 13*4*u*(1-u) + (u>.9?-.5:0), 0); a = 'boost'; }
      else if (t < 15){ p = V3(16 - (t-9.2)*.6, 1, Math.sin(t)*.3); a = 'drift'; }
      else p = V3(12.5 - (t-15)*2, 1, 0);
      d.dr.g.position.copy(p); d.dr.face(t < 15 ? 1 : -1, 0); d.dr.pose([[a, T]]);
      const leapPart = t > 6 && t < 9.2 ? (t-6)/3.2 : 0; d.dr.g.rotation.z = t > 6 && t < 9.2 ? (leapPart < .5 ? .25 : -.25) : 0;
      d.arc.visible = t > 5 && t < 9.5;
      let q;
      if (t < 8.6) q = p.clone().add(V3(0, .9, 0));
      else if (t < 12.5){ const u = cl01((t-8.6)/3.9); q = V3(lerp(15, 23.5, u), lerp(9.6, 3, ss(u)) + Math.sin(u*Math.PI)*1.2, 0); }
      else q = V3(23.5, 3, 0);
      d.pl.position.copy(q); d.pl.rotation.y = Math.PI/2; d.pl.userData.walk(T, false);
      d.fl.forEach((f,i) => { f.visible = t > 8.6 && t < 13.5; f.position.copy(q).add(V3(Math.sin(T*3+i)*.6, 1 + ((T*.8 + i*.1) % 1)*1.6, Math.cos(T*2+i)*.6)); });
      showBurst(d.sp, V3(16,1,0), (t-9.2)/.8);
      const ch = cl01((t-3)/3);
      lab(L,0, t < 3 ? 'Ridden large Void Drifter' : t < 6 ? `Charging leap ${Math.round(ch*100)}%` : t < 9.2 ? 'Full breach · ~110 up · ~60 forward (drawn short)' : t < 15 ? 'Back in the tears' : 'Off to find the next rider', p.clone().add(V3(0,4,0)));
      L[1].hide = !(t > 9.5); lab(L,1, t < 13.5 ? 'Flung ashore · Slow Falling 3 s' : 'Ashore, unhurt', q.clone().add(V3(0,2.6,0))); L[1].hide = !(t > 9.5);
      L[5].t = 'breachPower 3.0 · leapForward 1.25 · leapGravity 0.04';
    }},
    sea:{name:'The void', fog:['#0b0618',60,160], build(g){
      const vb = new VB(); island(vb,0,4,0,7,C.es,71);
      for (let i=0;i<60;i++){ const x = Math.round((hn(i,1,3)-.5)*70), z = Math.round((hn(i,2,3)-.5)*70); vb.add(x,-12,z,'amethyst_cluster'); vb.add(x+1,-12,z,'amethyst_block'); vb.add(x,-13,z,'budding_amethyst'); }
      for (let x=-40;x<=40;x+=2) for (let z=-40;z<=40;z+=2) if (hn(x,z,9) > .4) vb.add(x,-13,z,'void_slate');
      vb.build(g);
      this.old = new TH.Mesh(new TH.PlaneGeometry(160,160), new TH.MeshBasicMaterial({color:'#7a5ad0', transparent:true, opacity:.28, depthWrite:false})); this.old.rotation.x = -Math.PI/2; g.add(this.old);
      this.base = new TH.Mesh(new TH.PlaneGeometry(160,160), new TH.MeshBasicMaterial({color:'#160c2c'})); this.base.rotation.x = -Math.PI/2; g.add(this.base);
      this.st = [starTex(3, 260, ['#9b7dff','#ffffff','#6fd8ff']), starTex(4, 180, ['#c58cff','#5ff2d6'])].map((tx,i) => { tx.repeat.set(10+i*3, 10+i*3); const m = new TH.Mesh(new TH.PlaneGeometry(160,160), new TH.MeshBasicMaterial({map:tx, transparent:true, opacity:.9, blending:TH.AdditiveBlending, depthWrite:false})); m.rotation.x = -Math.PI/2; m.position.y = .02 + i*.02; g.add(m); return m; });
      this.pl = person(); this.pl.position.set(1,5,1); g.add(this.pl);
    }, film:{dur:20, steps:[
      [0,'The first playtest saw pale shoals in the void-tear sea. They were the sea floor’s amethyst seen through translucent tears.'],
      [5,'PR 144 drew the surface like the End portal’s star field, washed toward dark violet, so nothing under it showed.'],
      [10.5,'Since PR 227 the sea lies at Y −40 under a near-black shade, with no stars by default. From the islands the void reads as vanilla’s void again.'],
      [15,'With distance it fades into a dimmed fog, so it has no edge. It is never drawn from inside the tears. Config: voidSurfaceShade 0.94, voidSurfaceStars 0.']],
      cam:t => ({p:kf([[0,14,10,16],[6,14,9,16],[11,30,12,30],[15,10,14,22],[20,8,11,18]],t), t:kf([[0,0,-4,0],[6,0,0,0],[11,0,0,-10],[15,0,2,0],[20,0,3,0]],t)})},
    upd(t,T,L){ const d = defs.sea, k = cl01((t-5)/1.5), k2 = cl01((t-10.5)/1.5);
      d.old.visible = k < 1; d.old.material.opacity = .28*(1-k);
      d.base.visible = k > 0; d.base.material.transparent = k < 1; d.base.material.opacity = k; d.base.material.color.set(k2 > 0 ? '#' + new TH.Color('#160c2c').lerp(new TH.Color('#030205'), k2).getHexString() : '#160c2c');
      d.st.forEach((m,i) => { m.visible = k > 0 && k2 < 1; m.material.opacity = .9*k*(1-k2); m.material.map.offset.set(T*.003*(i?-1:1), T*.002*(i+1)); });
      if (s.fog){ s.fog.near = t > 15 ? 20 : 60; s.fog.far = t > 15 ? 70 : 160; }
      lab(L,0, k < 1 ? 'Dec 15: the floor showing through' : k2 < 1 ? 'PR 144: a star-field surface' : 'PR 227 on: near-black, the void again', V3(-6,1.5,6));
      lab(L,1, 'The tears’ surface', V3(10,.8,-6)); L[2].hide = !(t > 15); lab(L,2,'Fades into a dimmed fog', V3(0,2,-34)); L[2].hide = !(t > 15);
      L[5].t = k < 1 ? 'Before PR 144' : k2 < 1 ? 'PR 144' : 'PR 227 to today';
    }},
    storm:{name:'The storm deck', build(g){
      const vb = new VB(); island(vb,0,0,0,4,C.es,81); for (let i=0;i<6;i++){ const a = i/6*Math.PI*2; for (let y=1;y<=4;y++) vb.add(Math.round(Math.cos(a)*3), y, Math.round(Math.sin(a)*3), C.obs); } vb.build(g);
      ringLine(g, 34, '#e07fc2', 0, .5); dome(g, 34, '#c9a8ff', .05);
      const r = rng(5); this.c = [];
      for (let i=0;i<220;i++){ const m = bx(g,0,0,0,1,1,1,'#c9a3e0',{op:.55,flat:1}); m.userData = {p:r(), a:r()*Math.PI*2, w:1.6 + r()*2.4, h:.5 + r()*.6, y:9 + r()*1.5, k:r()}; this.c.push(m); }
      this.dr = dragonModel(); this.dr.scale.setScalar(.35); g.add(this.dr);
      this.pl = person(); this.pl.scale.setScalar(1.2); g.add(this.pl); this.near = ringLine(g, 9, '#5ff2d6', 9.5, .7);
    }, film:{dur:24, steps:[
      [0,'Over a living domain the breath storm is a deck of cloud bodies, each drifting in from the rim to the Eyrie.'],
      [5,'Since PR 144 it has slowed: a cell now takes 72,000 ticks, three days, to drift in, at an even speed, spiralling a little as it goes.'],
      [10,'It gathers over the first 110 blocks inside the rim and thins to nothing over the last 140 before the centre. There is no clear eye any more: from below one read as a black hole.'],
      [14,'In a strong storm cells glow from inside now and then. Strength follows the Breath Tide: a full storm at full moon, a quarter of one at new moon.'],
      [19,'Only cells near you are worked out, up to 80,000 per domain, and the boxes stay on the graphics card between rebuilds.']],
      cam:t => ({p:kf([[0,0,46,40],[10,30,30,30],[14,-20,40,30],[19,-6,34,34],[24,-8,38,38]],t), t:kf([[0,0,4,0],[10,0,6,0],[19,4,8,3],[24,4,8,3]],t)})},
    upd(t,T,L){ const d = defs.storm, R = 34, eye = 0, rateT = T*.02;
      const moon = t < 14 ? 1 : .25 + .75*(.5 + .5*Math.cos((t-14)*.6)), pp = d.pl.position.set(8, 9.6, 6);
      d.near.position.set(pp.x, 0, pp.z); d.near.visible = t > 19;
      for (const c of d.c){ const u = c.userData, f = (u.p + rateT) % 1, r = R*(1-f), a = u.a + .35*(1 - r/R)*2.2;
        const al = cl01((R - r)/5)*cl01((r - eye)/7)*(u.k < moon ? 1 : 0); const far = t > 19 && Math.hypot(Math.cos(a)*r - pp.x, Math.sin(a)*r - pp.z) > 9;
        c.position.set(Math.cos(a)*r, u.y, Math.sin(a)*r); c.scale.set(u.w*al*(far?.25:1), u.h*al*(far?.4:1), u.w*al*.8*(far?.25:1)); c.visible = al > .02;
        const flash = t > 14 && moon > .7 && Math.sin(T*3 + u.a*40) > .985; c.material = flash ? M('#fff0ff',{glow:1,op:.9}) : (far ? M('#6a5a80',{op:.35,flat:1}) : M('#c9a3e0',{op:.55,flat:1})); }
      const b = T*.2; d.dr.position.set(Math.cos(b)*7, 6.5, Math.sin(b)*7); d.dr.lookAt(Math.cos(b+.2)*7, 6.5, Math.sin(b+.2)*7); d.dr.userData.anim(T);
      lab(L,0,'Cells thin out over the Eyrie',0,7,0); lab(L,1,'Cells gather in from the rim',0,11,-R+3); lab(L,2,'Domain edge',R,4,0);
      L[3].hide = !(t > 19); lab(L,3,'Near you: worked out',pp.clone().add(V3(0,3,0))); L[3].hide = !(t > 19);
      L[5].t = t < 14 ? 'Breath Tide: full' : `Breath Tide: ${moon > .7 ? 'high' : moon < .4 ? 'new moon, calm' : 'falling'} · storm ${Math.round(moon*100)}%`;
    }},
    sky:{name:'Sky stars', build(g){
      const vb = new VB(); grassDisc(vb, 26, -2, 3); tree(vb,-8,-2,-6); tree(vb,9,-2,-9,5); tree(vb,-12,-2,6); vb.build(g);
      this.f = [[-.6,.55,6,'#d8c0ff',11,'Your Eyrie'],[-.3,.35,5,'#ffffff',12,'A satellite’s link'],[-.85,.4,4,'#ffffff',13,''],[.5,.3,7,'#ffffff',14,'Your base'],[.9,.62,5,'#d8c0ff',15,'Another Eyrie'],[.25,.75,4,'#9fe3ff',16,'A gate in the Overworld']].map(([az,el,n,c,sd,nm],i) => { const fg = figure(g, az, el, 220, 22 + el*24, n, c, sd); fg.userData.nm = nm; return fg; });
      this.far = [[-.15,.1,5,'#d8c0ff',21],[.7,.08,4,'#ffffff',22],[1.1,.12,6,'#ffffff',23]].map(([az,el,n,c,sd]) => figure(g, az, el, 220, 14, n, c, sd));
      this.wash = new TH.Mesh(new TH.SphereGeometry(120, 24, 16), new TH.MeshBasicMaterial({color:'#5a2aa0', transparent:true, opacity:0, side:TH.BackSide, depthWrite:false})); g.add(this.wash);
    }, film:{dur:24, steps:[
      [0,'Since PR 238 every Rift Gate is one star in the Overworld night sky. Gates within 256 blocks of each other merge into one star, larger and brighter the more it holds.'],
      [5,'Each satellite’s star is joined by a faint line to its own Eyrie’s. By eye it is all faint: about a fifth as bright as through a glass.'],
      [9,'Raise a plain spyglass and nothing moves. The stars brighten, but none is named.'],
      [14,'The Amethyst Spyglass reaches further, out to 56,000 blocks, and only adds stars near the horizon.'],
      [18.5,'Through a First-sight spyglass (PR 293) the view goes violet, and the star you hold on is named and locked as your travel target for ten minutes.']],
      cam:t => ({p:V3(0,0,0), t:kf([[0,-.6,.6,-1],[5,-.2,.45,-1],[9,-.55,.6,-1],[14,.3,.15,-1],[18.5,-.55,.62,-1],[24,-.5,.6,-1]],t)})},
    upd(t,T,L,dt){ const d = defs.sky, S = this.S, v = S.view;
      const spy = t > 9, first = t > 18.5, fov = spy ? (t < 14 ? 26 : first ? 24 : 30) : 62;
      if (v){ v.cam.fov += (fov - v.cam.fov)*Math.min(1, (dt||.016)*4); }
      const eyeK = spy ? 1 : .32;
      d.f.forEach((f,i) => { const near = .55 + f.position.y/220*.6; f.userData.set(Math.min(1, near*eyeK*(spy?1.15:1)), (t > 5 ? (spy ? .7 : .35) : 0)); const sc = 1 + (i === 0 && first ? Math.sin(T*2)*.08 : 0); f.scale.setScalar(sc); });
      d.far.forEach(f => f.visible = t > 14 && t < 18.5);
      d.far.forEach(f => f.userData.set(.6, .6));
      d.wash.material.opacity = first ? .18*cl01((t-18.5)/1) : 0;
      d.f.forEach((f,i) => { if (i < 5){ L[i].hide = !(first && i === 0); if (f.userData.nm) lab(L,i, i === 0 ? 'Your Eyrie · locked for 10 min' : f.userData.nm, f.position.clone().multiplyScalar(.97).add(V3(0,-14,0))); L[i].hide = !(first && i === 0); } });
      L[5].t = first ? 'First-sight spyglass' : spy ? (t < 14 ? 'Spyglass: brighter, no names' : 'Amethyst Spyglass') : 'Naked eye · faint';
    }, S:null},
    grove:{name:'Lush toward the Eyrie', fog:['#140a22',40,110], build(g){
      const vb = new VB(), lush = x => x <= 20 ? 1 - (x + 30)/50*.65 : 0;
      this.lush = lush;
      for (let x=-32;x<=34;x++) for (let z=-5;z<=5;z++){ if (Math.abs(z) > 4 + hn(x,z,2)*1.5) continue; const L0 = lush(x);
        vb.add(x,0,z, hn(x,z,3) < L0*.7 ? 'breath_moss' : C.es); vb.add(x,-1,z,C.es2); vb.add(x,-2,z,C.es);
        if (hn(x,z,5) < L0*.28) vb.add(x,1,z,'grove_sprout'); }
      vb.build(g);
      for (let x=-30;x<=18;x+=7) if (hn(x,1,9) < lush(x)*.9) bigChorus(g, x, .5, -3 + (hn(x,2,9) > .5 ? 6 : 0), 4 + Math.round(lush(x)*5));
      this.bl = []; for (let x=-30;x<=32;x+=6){ const m = blk(g,'breathbloom',x,1,4.6); this.bl.push([m,x]); }
      this.blOn = this.bl[0][0].material; this.blOff = this.blOn.clone(); this.blOff.color.set('#6a5a70'); this.blOff.emissiveIntensity = 0;
      const wall = new TH.Mesh(new TH.PlaneGeometry(14, 16), new TH.MeshBasicMaterial({color:'#c9a8ff', transparent:true, opacity:.12, side:TH.DoubleSide, depthWrite:false})); wall.rotation.y = Math.PI/2; wall.position.set(20.5, 7, 0); g.add(wall);
      this.pl = person(); g.add(this.pl);
    }, film:{dur:22, steps:[
      [0,'A living domain is lushest toward its Eyrie. Walk outward and its Grove pockets thin.'],
      [4,'Breath Moss, a faintly glowing carpet, and Grove Sprouts, small chorus shoots, cover the floor as thick as the lushness allows.'],
      [9,'At the domain’s edge lushness is down to 0.35 of the Eyrie’s. Outside a domain no chorus grows at all.'],
      [14,'Breathblooms take their power from the same place: 15 at the centre falling to 1 at the edge, more at a high Breath Tide, 0 outside. Since PR 233 an open bloom also holds XP and lets it go as you come near.']],
      cam:t => { const x = lerp(-30, 30, cl01(t/18)); return {p:V3(x-8, 15, 22), t:V3(x+3, 1, 0)}; }},
    upd(t,T,L){ const d = defs.grove, x = lerp(-30, 30, cl01(t/18));
      d.pl.position.set(x, .5, 0); d.pl.rotation.y = Math.PI/2; d.pl.userData.walk(T, t < 18);
      const pw = xx => xx > 20 ? 0 : Math.round(15 - (xx + 30)/50*14);
      d.bl.forEach(([m,bxx]) => { const p = pw(bxx); m.scale.setScalar(p ? .3 + p/15*.6 : .25); m.material = p ? d.blOn : d.blOff; });
      const L0 = d.lush(x), mx = Math.min(30, x);
      lab(L,0, x <= 20 ? `Lushness ${L0.toFixed(2)}` : 'Outside the domain: bare', V3(x,4,0));
      lab(L,1, `Breathbloom power ${pw(Math.round(x/6)*6)}`, V3(Math.round(x/6)*6, 2.6, 4.6));
      lab(L,2,'Domain edge', 20.5, 13, 0); lab(L,3,'Eyrie side', -30, 8, -3);
      L[5].t = `${fmt((x+30)/50*8000)} blocks from the Eyrie`;
    }},
    nests:{name:'Nests on chorus', build(g){
      const vb = new VB(); island(vb,0,0,0,8,C.es,91);
      // a chorus plant (stems drawn as posts in the chorus plant's own texture), its flowers, Chorus Litter on the ground
      const CS = .625; bx(g,0,5,0,CS,9,CS,C.chorus); for (const [dx,dz] of [[1,0],[-1,0],[0,1]]) { bx(g,dx*2,7,dz*2,CS,3,CS,C.chorus); bx(g,dx,6,dz,dx?2:CS,CS,dz?2:CS,C.chorus); vb.add(dx*2,9,dz*2,C.chfl); }
      vb.add(0,10,0,C.chfl); vb.add(4,1,2,'chorus_litter'); vb.add(-3,1,-4,'chorus_litter'); vb.add(5,1,-3,'chorus_litter'); vb.build(g);
      this.nest = new TH.Group(); this.nest.position.set(.95,4.2,0); g.add(this.nest); bx(this.nest,.15,.9,0,.12,.5,.12,bcol(C.chorus),{flat:1});
      blk(this.nest,'chorus_nest',.45,0,0,{s:1.15}); this.eyes = [0,1,2].map(i => { const e = new TH.Group(); bx(e,-.1,0,0,.08,.08,.02,'#efe4ff',{glow:1}); bx(e,.1,0,0,.08,.08,.02,'#efe4ff',{glow:1}); e.position.set(.45 + (i-1)*.3, .1 - (i%2)*.3, .56); this.nest.add(e); return e; });
      this.cr = [0,1,2].map(() => { const c = crawlerModel(); c.scale.setScalar(.55); g.add(c); return c; });
      this.pl = person(); g.add(this.pl);
    }, film:{dur:18, steps:[
      [0,'A Chorus Nest hangs beside a chorus stem on a short stalk, so no side branch has to hold it and topple the plant.'],
      [4,'Two or three Chorus Crawlers live inside. Eyes show in its holes, one pair for each Crawler at home.'],
      [8.5,'They come out only while someone is near, and go back in when you leave.'],
      [13,'Chorus Litter they drop no longer culls the ground beneath it. Silk Touch takes the nest with its Crawlers.']],
      cam:t => ({p:kf([[0,9,9,14],[8,8,8,13],[13,12,10,16],[18,11,9,15]],t), t:kf([[0,1,4.2,0],[8,1,4,0],[13,1,3,0]],t)})},
    upd(t,T,L){ const d = defs.nests, near = t > 8.5 && t < 13.5;
      d.pl.position.copy(kf([[0,10,1,8],[8,10,1,8],[9.5,4,1,4],[12.5,4,1,4],[14,10,1,9]],t)); d.pl.rotation.y = t < 12.5 ? -2.4 : .8; d.pl.userData.walk(T, (t>8&&t<9.5)||(t>12.5&&t<14));
      const out = near ? cl01((t-8.8)/1.2) : t > 13.5 ? 1 - cl01((t-13.5)/1) : 0;
      d.eyes.forEach((e,i) => e.visible = (i < 3 - Math.round(out*3)) && Math.sin(T*1.3 + i*2) > -.9);
      d.cr.forEach((c,i) => { c.visible = out > 0; const a = T*.5 + i*2.1, r = out*(1.2 + i*.4); c.position.set(1.4 + Math.cos(a)*r*.6, 4 - out*(1 + i) + Math.sin(T*2+i)*.1, Math.sin(a)*r*.6); c.rotation.y = -a; c.userData.anim(T); });
      lab(L,0,'Chorus Nest on its stalk', V3(1.4,5.6,0)); L[1].hide = !(t > 4 && t < 8.5); lab(L,1, `${3 - Math.round(out*3)} pairs of eyes: Crawlers home`, V3(1.4,3.2,.6)); L[1].hide = !(t > 4 && t < 8.5);
      L[2].hide = !(t > 13); lab(L,2,'Chorus Litter on intact ground', V3(4,2,2)); L[2].hide = !(t > 13);
      L[5].t = 'Built · PR 144';
    }}
  };
  const S = pickScene(s, defs, 'orbs', 6); hudOf(S); defs.sky.S = S;
  const p0 = S.pick; S.pick = k => { p0(k); const d = defs[k]; s.fog = d && d.fog ? new TH.Fog(...d.fog) : null; if (S.view) S.view.cam.fov = 42; };
  return S;
};

// What is in the mod: a cluster as a map you can tour.
SC.intro_map = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:90, y0:-6, h:30, n:260, seed:4});
  const sea = voidSea(s, 420, -9, 11, 26);
  const vb = new VB();
  // Eyrie and pillars
  island(vb,0,0,0,9,sprouts(vb,0,0,0,.9),1);
  for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++){ const h = Math.round(Math.max(0, 3.6 - Math.hypot(x,z))); for (let y=1;y<=h;y++) vb.add(x,y,z-2,C.es2); }
  const tops = []; for (let i=0;i<10;i++){ const a = i/10*Math.PI*2; const px = Math.round(Math.cos(a)*6), pz = Math.round(Math.sin(a)*6) - 2; for (let y=1;y<=5+(i%2)*2;y++) vb.add(px,y,pz,C.obs); tops.push(V3(px,6.8+(i%2)*2,pz)); }
  // satellites and stepping stones
  const sats = []; for (let i=0;i<6;i++){ const a = i/6*Math.PI*2 + .25, d = 26 + (i%3)*4, x = Math.round(Math.cos(a)*d), z = Math.round(Math.sin(a)*d); island(vb,x,-1,z,3.2,C.es,10+i); for (let dx=-1;dx<=1;dx++) for (let dz=-1;dz<=1;dz++) vb.add(x+dx,0,z+dz,C.pur); sats.push(V3(x,0,z)); for (let k=2;k<d/4-1;k++){ const sx = Math.round(Math.cos(a)*k*4), sz = Math.round(Math.sin(a)*k*4); vb.add(sx,-1,sz,C.es); vb.add(sx+1,-1,sz,C.es2); } }
  // a domain city at the outer edge
  island(vb,40,-2,-18,4,C.es,30); for (let y=-1;y<=12;y++) for (const [dx,dz] of [[-1,-1],[1,-1],[-1,1],[1,1],[0,-1],[0,1],[-1,0],[1,0]]) vb.add(40+dx,y,-18+dz, y%4===0 ? 'amethyst_block' : C.pur);
  // a First well out in the Wastes, with its cairns
  island(vb,-50,-3,10,6,C.es,31); for (let x=-1;x<=1;x++) for (let z=-1;z<=1;z++) vb.add(-50+x,-3,10+z, x||z ? 'void_well' : 'well_heart'); for (const [x,z] of [[-54,7],[-46,13],[-53,14]]) { for (let y=-2;y<=0;y++) { vb.add(x,y,z,'polished_void_slate'); vb.add(x+1,y,z,'void_slate_bricks'); } vb.add(x,1,z,C.sculk); }
  // a Decaying City stump in the Wastes
  island(vb,-30,-4,-58,4,C.es,32); for (let y=-3;y<=3;y++) for (const [dx,dz] of [[-1,0],[1,0],[0,-1],[0,1]]) if (hn(dx,y,dz) > .25) vb.add(-30+dx,y,-58+dz, hn(dx,y,4) > .5 ? 'crumbled_purpur' : 'crumbled_purpur_pillar');
  // a Keeper's dungeon: a thick island far out, a broken parapet over its shaft
  island(vb,78,-3,58,6,C.es,33); for (let i=0;i<12;i++){ const a = i/12*Math.PI*2; if (i%4 === 3) continue; const x = 78 + Math.round(Math.cos(a)*2.4), z = 58 + Math.round(Math.sin(a)*2.4); vb.add(x,-2,z,'end_stone_bricks'); if (i%3) vb.add(x,-1,z,'cracked_end_stone_bricks'); }
  for (let y=-8;y<=-3;y++) for (const [dx,dz] of [[-2,0],[2,0],[0,-2],[0,2]]) vb.add(78+dx,y,58+dz,'end_stone_bricks');
  // the Eyrie Spire beside the perch
  for (let y=1;y<=14;y++) for (const [dx,dz] of [[0,0],[1,0],[0,1],[1,1]]) vb.add(5+dx,y,3+dz, y%5===0 ? C.pur2 : C.pur);
  // a wild dragon's nest out past the edge
  island(vb,-22,-2,54,4,C.es,36); for (let i=0;i<10;i++){ const a = i/10*Math.PI*2; vb.add(-22 + Math.round(Math.cos(a)*2), -1, 54 + Math.round(Math.sin(a)*2), i%2 ? 'scale_pile' : 'scorched_end_stone'); }
  // a satellite's waystone and its arrival court
  { const s0x = sats[0].x, s0z = sats[0].z, ox = Math.sign(s0x)||1; vb.add(s0x+ox*2,0,s0z+2,C.pur2); vb.add(s0x+ox*2,1,s0z+2,'end_rod');
    island(vb,s0x+ox*6,-1,s0z-3,2.4,C.es,37); for (let dx=-1;dx<=1;dx++) for (let dz=-1;dz<=1;dz++) vb.add(s0x+ox*6+dx,0,s0z-3+dz,C.es2); for (const [dx,dz] of [[-2,-2],[2,-2],[-2,2],[2,2]]) { vb.add(s0x+ox*6+dx,1,s0z-3+dz,'polished_void_slate'); vb.add(s0x+ox*6+dx,2,s0z-3+dz,'void_slate_bricks'); } }
  // Crystal Shelf spires and Void Kelp tendrils
  island(vb,80,-4,-40,5,C.es,34); for (let k=0;k<5;k++){ const x = 78 + k*1.4|0, z = -40 + (k%2)*3; for (let y=-3;y<=2+k;y++) vb.add(x,y,z,'shelf_crystal'); }
  island(vb,-80,-4,-30,5,C.es,35); const tend = []; for (let k=0;k<6;k++) tend.push(V3(-83 + k*1.3, -5, -32 + (k%3)*2));
  vb.build(s);
  for (const t of tend) bx(s,t.x,t.y-3,t.z,.25,6,.25,'void_tendril');
  const cr = tops.map(p => bx(s,p.x,p.y,p.z,.6,.6,.6,'#ff7ad9',{glow:1}));
  const lat = bx(s,78,-2.2,58,2.2,.2,2.2,'#05030a'); const wd = dragonModel(); wd.scale.setScalar(.3); s.add(wd); const wdom = ringLine(s, 12, '#c9a8ff', -2, .45); wdom.position.set(-22,0,54);
  dome(s, 36, '#c9a8ff', .06); ringLine(s, 36, '#c9a8ff', -1, .5);
  const clouds = cloudBoxes(s, 70, 34, 9, '#c9a3e0', .14, 8, 8);
  const dr = dragonModel(); dr.scale.setScalar(.55); s.add(dr);
  const gz = [0,1].map(() => { const g = grazerModel(); g.scale.setScalar(.6); s.add(g); return g; });
  const li = lithModel(); li.scale.setScalar(.6); s.add(li);
  const drf = drifterModel(); drf.scale.setScalar(.8); s.add(drf);
  const fs = [0,1].map(i => { const f = firstModel(); f.scale.setScalar(.35); f.position.set(-52 + i*4, -2.5, 9 + i*3); s.add(f); return f; });
  const tear = tearModel(); tear.scale.setScalar(.6); tear.position.set(-44,-3,-4); s.add(tear);
  const mo = moteModel(); mo.position.set(-44,-2,-4); s.add(mo);
  const defs = {};
  const add = (k, name, t, d, el, labs) => defs[k] = {name, cam:{t, d, el}, build(){}, upd(T,L){ labs.forEach((x,i) => lab(L,i,x[0],x[1])); }};
  add('all','Everything', V3(0,0,0), 190, .75, [['The Eyrie',V3(0,12,-2)],['Satellites',sats[1].clone().add(V3(0,4,0))],['First well',V3(-50,4,10)],['Keeper’s dungeon',V3(78,4,58)],['Domain edge',V3(36,8,0)],['Crystal Shelf',V3(80,8,-40)],['Void Kelp Forest',V3(-80,2,-30)],['Wild nest',V3(-22,6,54)]]);
  add('eyrie','The Eyrie', V3(0,4,-2), 40, .45, [['Eyrie Dragon',V3()],['Ten pillars, ten crystals',tops[3].clone().add(V3(0,2,0))],['Nest on its hill',V3(0,6,-2)],['Breath storm',V3(-10,11,8)],['Eyrie Spire',V3(5.5,16,3.5)]]);
  add('sats','Satellites and courts', sats[0].clone(), 40, .5, [['Arrival room · chained gate',sats[0].clone().add(V3(0,4,0))],['Waystone',sats[0].clone().add(V3((Math.sign(sats[0].x)||1)*2,3.4,2))],['Arrival court',sats[0].clone().add(V3((Math.sign(sats[0].x)||1)*6,4,-3))],['Stepping stones every 64 blocks',sats[0].clone().multiplyScalar(.5).add(V3(0,2,0))]]);
  add('city','Cities', V3(6,2,-34), 100, .5, [['Domain City, near the edge',V3(40,15,-18)],['Decaying City, in the Wastes',V3(-30,6,-58)]]);
  add('first','A First well', V3(-50,-2,10), 30, .4, [['Void Well: their portal',V3(-50,0,10)],['The First, cairns and totems',V3(-50,1,11)],['Dimensional tear and Motes',V3(-44,3,-4)]]);
  add('keeper','Keeper’s dungeon', V3(78,-2,58), 26, .35, [['Broken parapet over the shaft',V3(78,1,58)],['The hall, cut into the island',V3(78,-6,61)],['At least 384 past any domain',V3(70,2,50)]]);
  add('wild','A wild dragon', V3(-22,0,54), 34, .45, [['Wild dragon',V3()],['Its nest',V3(-22,1,54)],['Its own small domain',V3(-10,0,54)]]);
  add('wastes','The far Wastes', V3(0,-4,-10), 190, .6, [['Crystal Shelf and Drift fields',V3(80,6,-40)],['Void Kelp Forest',V3(-80,0,-30)],['A Lith ferry lane',V3()],['Void Drifter',V3()],['The void, black below',V3(-20,-8,-80)]]);
  const S = pickScene(s, defs, 'all', 8);
  S.cam = {target:V3(0,0,0), dist:190, el:.75, az:.6, min:15, max:320};
  S.update = function(T){
    sea.offset.set(T*.003, T*.002);
    const a = T*.25; dr.position.set(Math.cos(a)*7, 9 + Math.sin(T*.7), Math.sin(a)*7 - 2); dr.lookAt(Math.cos(a+.2)*7, 9, Math.sin(a+.2)*7 - 2); dr.userData.anim(T);
    gz.forEach((g,i) => { const b = -T*.15 + i*3; g.position.set(Math.cos(b)*14, 6, Math.sin(b)*14); g.rotation.y = -b; g.userData.anim(T); });
    cr.forEach((c,i) => c.rotation.set(T+i, T*1.3, 0));
    const u = (Math.sin(T*.12)+1)/2; li.position.set(lerp(-30,-50,u), -5, lerp(-50,4,u)); li.userData.anim(T);
    const b2 = T*.3; drf.position.set(-60 + Math.cos(b2)*10, -8.6, -40 + Math.sin(b2)*10); drf.rotation.y = -b2; drf.userData.anim(T);
    fs.forEach(f => f.userData.anim(T)); tear.userData.anim(T); mo.userData.anim(T);
    clouds.forEach(c => c.position.x += c.userData.v*.016);
    const wa = T*.5; wd.position.set(-22 + Math.cos(wa)*5, 4, 54 + Math.sin(wa)*5); wd.lookAt(-22 + Math.cos(wa+.2)*5, 4, 54 + Math.sin(wa+.2)*5); wd.userData.anim(T);
    if (S.key && defs[S.key]) defs[S.key].upd(T, S.labels);
    if (S.key === 'eyrie') S.labels[0].p.copy(dr.position).add(V3(0,2,0));
    if (S.key === 'wild') S.labels[0].p.copy(wd.position).add(V3(0,2,0));
    if (S.key === 'wastes'){ S.labels[2].p.copy(li.position).add(V3(0,3,0)); S.labels[3].p.copy(drf.position).add(V3(0,2.5,0)); }
  };
  Object.defineProperty(S, 'film', {get:() => null});
  return S;
};

// The mod at PR 320 as a lineup: the old maybes built, the Dec 19-20 newcomers, what was cut, what is wanted later.
SC.intro_status = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:20, y0:-2, h:16, seed:19});
  const plinth = (g, x, z, col='#3a2f48') => { bx(g,x,-.25,z,2.4,.5,2.4,col); };
  const row = (g, list, col, ghostCol) => list.map(([n,f,sc,y],i) => { const x = (i - (list.length-1)/2)*6; plinth(g,x,0,col); let m = f(); if (ghostCol) m = ghost(m, ghostCol); m.scale.setScalar(sc); m.position.set(x, y||0, 0); m.userData.n = n; m.userData.x = x; g.add(m); return m; });
  const defs = {
    maybes:{name:'The maybes, built', cam:{t:V3(0,2,0), d:52, el:.18}, build(g){
      this.m = row(g, [['Vaulter · PR 159',vaulterModel,.7],['Custodian · 286',custodianModel,.6],['Onlooker · 288',onlookerModel,.6,1.4],['Elder Wyrm · 285',wyrmModel,1.3,2.2],['A Peeled made a First · 284',firstModel,.45]], '#2f6d3a'); },
      upd(T,L){ this.m.forEach((m,i) => { m.rotation.y = Math.sin(T*.5 + i)*.6; m.userData.anim && m.userData.anim(T); lab(L,i,m.userData.n, m.userData.x, 4.6 + (i%2)*1.6, 0); }); L[5].hide = true; }},
    newer:{name:'Dec 19–20', cam:{t:V3(0,2,0), d:50, el:.22}, build(g){
      const young = () => { const d = dragonModel(); return d; };
      this.m = row(g, [['Young dragon · 291',young,.18,1.6],['Tended Wyrm · 310',wyrmModel,.6,1.6],['Scutter, fed · 312',() => crawlerModel(),.7],['Keeper’s Survey · 315',() => itemModel('chart',.08),1,1.2],['Wayfarer’s Guide · 317',() => itemModel('book-homing',.08),1,1.2]], '#2f5a6d'); },
      upd(T,L){ this.m.forEach((m,i) => { m.rotation.y = T*.5 + i; m.userData.anim && m.userData.anim(T); lab(L,i,m.userData.n, m.userData.x, 4.2 + (i%2)*1.4, 0); }); L[5].hide = true; }},
    cut:{name:'Cut', cam:{t:V3(0,3,0), d:44, el:.25}, build(g){
      const vb = new VB(); island(vb,-6,0,0,4,C.es,3); vb.build(g); this.gate = new TH.Group(); g.add(this.gate);
      this.st = []; for (let i=0;i<9;i++){ const a = i/9*Math.PI*2; const m = bx(this.gate,-6 + Math.cos(a)*3, 2.5, Math.sin(a)*3, .9, 4, .9, 'polished_void_slate'); this.st.push(m); }
      this.pane = bx(this.gate,-6,2.6,0,2.4,3.6,.2,'#f0b648',{glow:1,op:.6});
      this.court = new TH.Group(); g.add(this.court); for (let i=0;i<5;i++){ const a = i/5*Math.PI*2; bx(this.court, 7 + Math.cos(a)*2.6, 1.2, Math.sin(a)*2.6, .7, 2.4, .7, 'polished_void_slate'); } bx(this.court,7,.1,0,3,.2,3,'end_stone_bricks'); bx(this.court,7,.25,0,2,.1,1.2,'void_slate_bricks');
      plinth(g,7,0,'#2f6d3a'); },
      upd(T,L){ const u = (T*.15) % 1, k = cl01((u - .3)/.4);
        this.st.forEach((m,i) => { m.position.y = 2.5 - k*(1.5 + (i%3)*.6); m.rotation.z = k*(i%2 ? .5 : -.4); m.material.opacity = 1; });
        this.pane.visible = k < .2; this.pane.material.opacity = .6*(1 - k*5);
        this.court.visible = k > .7; this.court.scale.setScalar(.2 + .8*cl01((k-.7)/.3));
        lab(L,0,'Lattice Gates · cut Dec 19 (PR 306)',-6,7.5,0); lab(L,1,'Their stones: the arrival court',7,4.5,0);
        lab(L,2,'Tear pockets · cut with them',-6,1.4,4); lab(L,3,'Starsight · folded into First-sight',0,6,-4); lab(L,4,'Relay plots in villages · removed',0,1,5); L[5].hide = true; }},
    later:{name:'Later', cam:{t:V3(0,1,0), d:36, el:.3}, build(g){
      this.ar = new TH.Group(); bx(this.ar,0,1.1,0,.9,1,.5,'#2c2036'); for (const sx of [-1,1]) bx(this.ar,sx*.6,1.4,0,.4,.5,.5,'#3e2e4c'); bx(this.ar,0,1.1,.26,.5,.6,.02,'#e07cf5',{glow:1}); ghost(this.ar,'#e07cf5'); this.ar.position.set(-6,0,0); g.add(this.ar);
      this.vault = ghost(itemModel('guarded-vault',.09), '#8fa0d8'); this.vault.position.set(0,1.4,0); g.add(this.vault);
      this.sky = new TH.Mesh(new TH.SphereGeometry(2.2, 20, 14), new TH.MeshBasicMaterial({color:'#9fd0ff', transparent:true, opacity:.2})); this.sky.position.set(6,3,0); g.add(this.sky);
      for (const x of [-6,0,6]) plinth(g,x,0,'#2a3350'); },
      upd(T,L){ this.ar.rotation.y = T*.5; this.vault.rotation.y = -T*.4; this.sky.material.opacity = .15 + Math.sin(T*1.5)*.06;
        lab(L,0,'Dragonscale gear, ore and armour upgrades',-6,3.4,0); lab(L,1,'Guarded Vaults in Dead Lattice rooms',0,3.4,0); lab(L,2,'An air biome, a higher build limit',6,6,0); L[3].hide = true; L[4].hide = true; L[5].hide = true; }}
  };
  const S = pickScene(s, defs, 'maybes', 6);
  S.cam = {target:V3(0,2,0), dist:52, el:.2, az:.4, min:8, max:80};
  S.update = function(T){ if (S.key) defs[S.key].upd.call(defs[S.key], T, S.labels); };
  Object.defineProperty(S, 'film', {get:() => null});
  return S;
};

// Dec 19–20 in 3D: six of the late changes as short films
SC.intro_dec20 = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:30, y0:-4, h:22, seed:320});
  const scutterM = (W.BEASTS && W.BEASTS.scutter) ? W.BEASTS.scutter[1] : crawlerModel;
  const rise = (m, x, y, z, k, h=1.5) => { m.visible = k > 0; m.position.set(x, y + h*ss(cl01(k)), z); };
  const defs = {
    keeper:{name:'The Keeper hunt', build(g){
      const vb = new VB(); island(vb,-9,0,0,4,C.es2,11); island(vb,5,0,0,8,C.es,12);
      for (let x=-1;x<=1;x++) vb.add(-9+x,1,0,'oak_planks'); vb.add(-9,2,0,'spruce_planks'); // the storeroom chest (drawn: the game draws chests as an entity)
      for (let i=0;i<8;i++){ const a = i/8*Math.PI*2; if (i%2) for (let y=1;y<=4;y++) vb.add(5 + Math.round(Math.cos(a)*6), y, Math.round(Math.sin(a)*6), y === 4 ? C.obs : C.pur2); }
      for (let y=1;y<=3;y++) for (const dx of [0,1]) vb.add(11+dx,y,-3,'end_stone_bricks');
      vb.build(g);
      this.lid = bx(g,-9,2.1,0,3,.2,1,'spruce_planks'); this.survey = itemModel('chart',.07); g.add(this.survey);
      this.K = rig('threshold-keeper', 1.2, () => { const m = keeperModel(); m.scale.setScalar(.75); return m; }); this.K.g.position.set(5,.5,0); g.add(this.K.g);
      this.pl = ['#3d7fd0','#d04f4f','#3fa35a'].map((c,i) => { const p = person(c); g.add(p); return p; });
      this.keys = [0,1,2].map(() => { const m = itemModel('trial-key',.05); g.add(m); return m; });
      blk(g,'ruin_vault',11.5,1,-2.4,{ry:Math.PI}); this.vault = bx(g,11.5,1,-2.4,1.1,1.1,1.1,'#5fd0ff',{glow:1,op:.7}); this.vault.material.blending = TH.AdditiveBlending; this.vault.material.depthWrite = false;
      this.pay = [0,1,2].map(() => { const m = itemModel('portal',.05); g.add(m); return m; }); this.next = itemModel('chart',.05); g.add(this.next);
      this.fx = burst(g,'#7fe08a');
    }, film:{dur:18, steps:[
      [0,'Every Threshold Stronghold storeroom chest now holds a Keeper’s Survey (PR 315): a map to the nearest Keeper’s dungeon.'],
      [4.5,'Bring friends. Each extra fighter adds half the Keeper’s health, up to four.'],
      [9,'When it falls it leaves a Threshold Key for each player who fought it, and only they can pick theirs up.'],
      [12.5,'The vault takes each key once and gives it back, with a Rift Gate for every fighter and a Survey to the next Keeper.']],
      cam:t => ({p:kf([[0,-14,5,9],[4,-6,7,14],[9,2,6,12],[12.5,14,6,7],[18,15,6,5]],t), t:kf([[0,-9,2,0],[4,4,2,0],[9,5,1,0],[12.5,10,2,-2],[18,10,2,-2]],t)})},
    upd(t,T,L){ const d = defs.keeper, dead = t > 9;
      d.lid.rotation.x = -ss(cl01(t/1.2))*1.2; d.lid.position.set(-9, 2.1 + .4*ss(cl01(t/1.2)), -.4*ss(cl01(t/1.2)));
      rise(d.survey, -9, 2.2, 0, t/2, 1.6); d.survey.visible = t < 4.5; d.survey.rotation.y = T;
      d.K.pose(dead ? [['death', t - 9]] : t > 5 ? [['combat_stance', T], ['sweep', (t - 5) % 2.4]] : [['idle_vigil', T]]); d.K.face(0, 1);
      d.pl.forEach((p,i) => { const a = Math.PI*.5 + (i-1)*.8, r = t < 4.5 ? 0 : t < 12.5 ? 4 : 0; p.visible = t > 4.5; p.position.set(5 + Math.cos(a)*r, .5, Math.sin(a)*r); p.rotation.y = Math.atan2(-Math.cos(a), -Math.sin(a)); if (t > 12.5){ p.position.set(9 + i*1.2, .5, 1); p.rotation.y = Math.PI; } p.userData.walk(T, t > 4.5 && t < 5.5); });
      d.keys.forEach((k,i) => { const u = t - 9.3; k.visible = u > 0 && t < 13.4; k.position.set(5 + (i-1)*1.2, .8 + Math.max(0, 1.4 - u*1.5) + Math.sin(T*3+i)*.08, 1.2); k.rotation.y = T + i; });
      d.pay.forEach((m,i) => { rise(m, 9 + i*1.2, 1, -1.5, (t - 13.5 - i*.4)/1.2, 1.6); m.rotation.y = T; });
      rise(d.next, 12.6, 1, -1.5, (t - 15)/1.2, 1.6); d.next.rotation.y = -T;
      d.vault.material.opacity = t > 12.5 ? .5 + Math.sin(T*4)*.3 : .25;
      showBurst(d.fx, V3(5,2,0), (t-9)/.8);
      lab(L,0,'Storeroom chest · Keeper’s Survey',-9,5.2,0); L[0].hide = t > 4.5;
      lab(L,1,`Threshold Keeper · fighters ${t > 4.5 ? 3 : 0}`,5,5.6,0); L[1].hide = !(t > 4.5 && t < 9);
      lab(L,2,'A Threshold Key each',5,3.4,1.2); L[2].hide = !(t > 9.5 && t < 12.5);
      lab(L,3,'Vault: a Rift Gate per fighter, the next Survey',11,5,-2); L[3].hide = !(t > 13);
      L[4].hide = true; L[5].t = 'Built · PR 315'; }},
    court:{name:'The arrival court', build(g){
      const vb = new VB(); island(vb,0,0,0,9,C.es,21);
      for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++) if (Math.hypot(x,z) < 3.6) vb.add(x,0,z,Math.hypot(x,z) < 2.5 ? 'polished_void_slate' : 'end_stone_bricks');
      for (let x=-1;x<=1;x++) for (const z of [-1,1]) vb.add(x,0,z,C.pur2); for (const x of [-1,1]) vb.add(x,0,0,C.pur2);
      this.st = []; for (let i=0;i<7;i++){ const a = i/7*Math.PI*2 + .2, x = Math.round(Math.cos(a)*5.5), z = Math.round(Math.sin(a)*5.5), h = i === 3 ? 1 : 3 + (i%2); for (let y=1;y<=h;y++) vb.add(x,y,z, y === h && h > 1 ? 'void_slate_bricks' : 'polished_void_slate'); }
      for (let y=1;y<=2;y++) vb.add(4,y,-1,C.obs); vb.add(4,3,-1,'crying_obsidian');
      for (let y=1;y<=2;y++) vb.add(-3,y,3,'cobbled_void_slate');
      vb.build(g);
      this.urn = bx(g,-3,3.3,3,.6,.6,.6,'terracotta'); this.frags = [0,1,2].map(i => { const m = itemModel('debris',.04); g.add(m); return m; });
      this.rod = new TH.Group(); this.rod.position.set(4,3.6,-1); g.add(this.rod); blk(this.rod,'end_rod',0,0,.5).rotation.x = Math.PI/2;
      const wv = new VB(); island(wv,26,-6,-22,4,C.sculk,23); wv.build(g); for (let x=-1;x<=1;x++) for (let z=-1;z<=1;z++){ const m = blk(g,'void_well',26+x,-5,-22+z); if (!x && !z) this.well = m; }
      this.wellP = V3(26,-5,-22);
      this.room = new TH.Group(); g.add(this.room); for (let x=-2;x<=2;x++) for (let y=1;y<=3;y++) bx(this.room,-14+x,y,-6,1,1,1,y===3 && Math.abs(x)<2 ? C.pur2 : C.pur);
      this.pl = person(); g.add(this.pl);
    }, film:{dur:14, steps:[
      [0,'Since PR 306 the Lattice Gates are gone. Their stones stand on a ledge 30 blocks from every arrival room: the arrival court.'],
      [5,'The old frame lies flat in the paving. A cairn holds a builders’ urn of Architectural Fragments.'],
      [9,'The Wayfinder stone’s rod points at the nearest First well. Nothing here is a portal.']],
      cam:t => ({p:kf([[0,-20,10,6],[5,-6,7,9],[9,-3,7,9],[14,-4,8,8]],t), t:kf([[0,-6,1,-2],[5,-2,1,1],[9,8,0,-6],[14,12,-1,-10]],t)})},
    upd(t,T,L){ const d = defs.court;
      d.pl.position.copy(kf([[0,-12,.5,-4],[4,-4,.5,-1],[8,2,.5,0],[14,2.6,.5,-.4]],t)); d.pl.rotation.y = t < 8 ? Math.atan2(1, .4) : Math.PI*.6; d.pl.userData.walk(T, t < 8);
      const dir = d.wellP.clone().sub(d.rod.position); d.rod.rotation.y = Math.atan2(dir.x, dir.z) + Math.sin(T*3)*.02; d.rod.rotation.x = -Math.atan2(dir.y, Math.hypot(dir.x, dir.z));
      d.frags.forEach((f,i) => { f.position.set(-3 + (i-1)*.5, 4 + Math.sin(T*2+i)*.1 + (t > 5 ? .4 : 0), 3); f.rotation.y = T + i; f.visible = t > 5; });
      d.well.material.opacity = 1;
      lab(L,0,'The arrival room',-14,5,-6); L[0].hide = t > 5;
      lab(L,1,'Standing stones of the cut gates',0,5.5,-5.5); L[1].hide = !(t > 1.5 && t < 9);
      lab(L,2,'The old frame, flat in the paving',0,1.6,0); L[2].hide = !(t > 5 && t < 9);
      lab(L,3,'Cairn and builders’ urn',-3,5,3); L[3].hide = !(t > 5.5 && t < 9.5);
      lab(L,4,'Wayfinder rod → nearest First well',4,5.4,-1); L[4].hide = !(t > 9);
      L[5].t = 'Built · PR 306'; }},
    drift:{name:'A Drift field at home', build(g){
      const vb = new VB(); island(vb,0,0,0,8,(x,z,n) => { if (n > .8) vb.add(x,1,z,'short_grass'); return C.grass; },31); vb.build(g);
      blk(g,'smooth_stone_slab',0,1,0); this.cr = blk(g,'drift_crystal',0,1.95,0,{s:1.4});
      this.field = new TH.Mesh(new TH.SphereGeometry(4.5, 28, 16), new TH.MeshBasicMaterial({color:'#bfe8ff', transparent:true, opacity:0, depthWrite:false, side:TH.DoubleSide})); this.field.position.set(0,2,0); g.add(this.field);
      this.stones = []; for (let i=0;i<6;i++) this.stones.push(blk(g,'suspended_end_stone',-3.5 + i*1, 3.4, 2));
      this.buds = [0,1,2].map(i => { const m = new TH.Group(); m.position.set(2 + i*.9, 1, -1.8); g.add(m); const st = ['small_shelf_crystal_bud','medium_shelf_crystal_bud','large_shelf_crystal_bud'].map(k => blk(m,k,0,0,0,{s:.8})); m.userData.stage = u => st.forEach((b,j) => b.visible = j === Math.min(2, Math.floor(u*3))); return m; });
      this.hoard = blk(g,'hoard_crystal',1.1,1,0,{s:.8});
      this.motes = Array.from({length:8}, () => bx(g,0,0,0,.14,.14,.14,'#d8ff70',{glow:1}));
      this.xp = Array.from({length:6}, () => bx(g,0,0,0,.18,.18,.18,'#b8ff5a',{glow:1}));
      this.pl = person('#3fa35a'); this.pl.position.set(-3,.5,-3); g.add(this.pl);
    }, film:{dur:16, steps:[
      [0,'A Drift Crystal you place holds a small field while it has XP to spend, and for free in a Heart’s zone or beside an End Crystal you set down (PR 311).'],
      [4.5,'Inside it, Suspended End Stone stays where you put it: bridges and platforms with no scaffolding.'],
      [8.5,'Shelf Crystal Buds grow there slowly, the crystal paying 5 of its stored XP a stage.'],
      [12,'A Hoard Crystal touching it tops it up when it runs low: a slow XP battery.']],
      cam:t => ({p:kf([[0,-15,10,16],[4.5,-11,9,18],[8.5,14,9,-12],[12,14,8,12],[16,11,10,18]],t), t:kf([[0,0,2,0],[4.5,-1,3,2],[8.5,3,1,-1.8],[12,1,1.6,0],[16,0,2,0]],t)})},
    upd(t,T,L){ const d = defs.drift;
      d.field.material.opacity = t > 1 ? .08 + Math.sin(T*2)*.02 : 0; d.cr.rotation.y = T*.6;
      d.stones.forEach((m,i) => { m.visible = t > 4.8 + i*.4; m.position.y = 3.4 + Math.sin(T*1.5 + i)*.03; });
      d.buds.forEach((b,i) => { const st = cl01((t - 8.5 - i*.6)/3); b.userData.stage(st); b.visible = t > 8.5; });
      d.xp.forEach((m,i) => { const u = ((T*.7 + i/6) % 1); m.visible = t > 8.5 && t < 12; m.position.set(lerp(0, 2.9, u), 1.8 + Math.sin(u*Math.PI)*.8, lerp(0, -1.8, u)); });
      d.hoard.visible = t > 11.5;
      d.motes.forEach((m,i) => { const u = ((T*.9 + i/8) % 1); m.visible = t > 12; m.position.set(lerp(1.1, 0, u), 1.6 + Math.sin(u*Math.PI)*.4, 0); });
      d.pl.rotation.y = Math.PI*.25; d.pl.userData.walk(T, false);
      lab(L,0,'Placed Drift Crystal',0,3.6,0); L[0].hide = t > 4.5;
      lab(L,1,'Suspended End Stone',0,4.8,2); L[1].hide = !(t > 5 && t < 8.5);
      lab(L,2,'Shelf Crystal Buds · 5 XP a stage',2.9,3.4,-1.8); L[2].hide = !(t > 9 && t < 12);
      lab(L,3,'Hoard Crystal feeding it',1.1,3,0); L[3].hide = !(t > 12.3);
      L[4].hide = true; L[5].t = 'Built · PR 311'; }},
    young:{name:'A young dragon fed by hand', build(g){
      const vb = new VB(); island(vb,0,0,0,6,C.es,41); for (let x=-1;x<=1;x++) for (let z=-1;z<=1;z++) vb.add(x,1,z,C.es2); vb.build(g);
      this.D = rig('cluster-dragon', .12, () => { const m = dragonModel(); m.scale.setScalar(.25); return m; }); this.D.g.position.set(0,1.5,0); g.add(this.D.g);
      this.pl = person('#d04f4f'); g.add(this.pl);
      this.meat = itemModel('grazer-flank',.04); g.add(this.meat);
      this.wing = itemModel('wing',.05); g.add(this.wing);
      this.par = dragonModel(); this.par.scale.setScalar(.7); g.add(this.par);
    }, film:{dur:16, steps:[
      [0,'Young dragons perch on islands at the rim of an old wild dragon’s domain. They glide and flee; they never fight (PR 291).'],
      [4,'Crouch on its perch and hold out a Grazer Flank, and it takes the meat from your hand (PR 310).'],
      [8.5,'Fed, it calms, and about once a day it sheds a Wing Membrane. Two line an elytra into a Dragonwing Elytra.'],
      [12.5,'Hurt one instead, and its parent comes after you.']],
      cam:t => ({p:kf([[0,-8,4,9],[4,-4,3,6],[8.5,3,3,6],[12.5,5,6,12],[16,6,6,13]],t), t:kf([[0,0,2,0],[4,0,2,1.5],[8.5,0,1.5,1.5],[12.5,-6,6,-10],[16,-4,6,-8]],t)})},
    upd(t,T,L){ const d = defs.young, crouch = t > 4 && t < 12;
      d.pl.position.copy(kf([[0,-5,.5,5],[3.5,-.8,.5,2.6],[16,-.8,.5,2.6]],t)); d.pl.scale.set(1, crouch ? .82 : 1, 1); d.pl.rotation.y = Math.atan2(.8, -2.6) + Math.PI; d.pl.userData.walk(T, t < 3.5);
      d.D.face(-.8, 2.6); d.D.pose(t < 4 ? [['perch_idle', T]] : t < 8.5 ? [['perch_look', t - 4]] : t < 11 ? [['shed_scale', t - 8.5]] : [['perch_idle', T]]);
      d.meat.visible = t > 4 && t < 7.5; d.meat.position.set(lerp(-.6, -.2, cl01((t-5.5)/2)), 1.6, lerp(2.1, 1.2, cl01((t-5.5)/2))); d.meat.rotation.y = T;
      const w = t - 9.5; d.wing.visible = w > 0; d.wing.position.set(.8, Math.max(1.4, 2.6 - w*1.2) + Math.sin(T*2)*.05, 1.2); d.wing.rotation.y = T*.8;
      const pk = cl01((t - 12.5)/3.5); d.par.visible = t > 12.5; d.par.position.set(lerp(-40, -4, pk), lerp(22, 9, pk), lerp(-40, -6, pk)); d.par.lookAt(0, 3, 0); d.par.userData.anim(T);
      lab(L,0,'Young dragon on its perch',0,4,0); L[0].hide = t > 4;
      lab(L,1,'Grazer Flank, from a crouch',-.6,2.6,2.4); L[1].hide = !(t > 4.5 && t < 8.5);
      lab(L,2,'Wing Membrane · about once a day',.8,3.2,1.2); L[2].hide = !(t > 9.5 && t < 12.5);
      lab(L,3,'The parent',d.par.position.clone().add(V3(0,3,0))); L[3].hide = !(t > 13);
      L[4].hide = true; L[5].t = 'Built · PR 291, 310'; }},
    scutter:{name:'A fed Scutter digging', build(g){
      const vb = new VB(); island(vb,0,0,0,8,C.es,51); vb.build(g);
      this.S = rig('scutter', 1, () => { const m = scutterM(); return m; }); g.add(this.S.g);
      this.pl = person('#3d7fd0'); g.add(this.pl);
      this.fruit = itemModel('chorus',.02); g.add(this.fruit);
      this.finds = ['chorus','shelf-bud','pearl','debris'].map(n => { const m = itemModel(n,.022); g.add(m); return m; });
      this.dust = Array.from({length:10}, () => bx(g,0,0,0,.12,.12,.12,C.es));
    }, film:{dur:16, steps:[
      [0,'Scutters forage the Wastes in small groups, and scuttle off from anyone who is not sneaking.'],
      [4,'Sneak up and feed one a Chorus Fruit. For five minutes it stops shying from you (PR 312).'],
      [8,'It noses the ground and digs up two finds, sniffer-style: popped chorus, Pebbled Loam, Small Shelf Crystal Buds, now and then an Ender Pearl.'],
      [12.5,'Rarely it turns up an Architectural Fragment or a Pinstone. Once it has dug up its meal, it takes another fruit.']],
      cam:t => ({p:kf([[0,-4,4,8],[4,-1,3,6],[8,3,2.5,5],[16,4,3,6]],t), t:kf([[0,0,.5,0],[4,0,.5,.6],[8,1.5,.3,0],[16,1.5,.3,0]],t)})},
    upd(t,T,L){ const d = defs.scutter, fed = t > 6;
      const sp = t < 3 ? V3(-2 + t*.4, .5, 0) : t < 4 ? V3(-.8 + (t-3)*1.2, .5, -.4) : t < 8 ? V3(.4, .5, -.4) : V3(lerp(.4, 1.6, cl01((t-8)/4)), .5, lerp(-.4, 0, cl01((t-8)/4)));
      d.S.g.position.copy(sp); d.S.face(t < 4 ? 1 : -.6, t < 4 ? 0 : 1);
      d.S.pose(t < 3 ? [['walk', T]] : t < 4 ? [['run', T]] : t < 6 ? [['idle_sniff', T]] : t < 8 ? [['eat', t - 6]] : [['forage', T]]);
      d.pl.position.copy(kf([[0,-5,.5,-3],[3,-3,.5,-2],[4,-1.8,.5,-1.4],[16,-1.8,.5,-1.4]],t)); d.pl.scale.set(1, t > 3.5 ? .82 : 1, 1); d.pl.rotation.y = Math.atan2(1.8, 1.2) + Math.PI; d.pl.userData.walk(T, t < 4);
      d.fruit.visible = t > 4.5 && t < 6.5; d.fruit.position.set(lerp(-1.4, .2, cl01((t-5)/1.2)), 1.1, lerp(-1.1, -.4, cl01((t-5)/1.2))); d.fruit.rotation.y = T;
      d.finds.forEach((f,i) => { const at = [9, 11, 13, 14.5][i], u = t - at; f.visible = u > 0; f.position.set(1.6 + (i-1.5)*.7, .9 + Math.max(0, 1 - u)*1.2 + Math.sin(T*2+i)*.05, .8); f.rotation.y = T + i; });
      d.dust.forEach((m,i) => { const u = ((T*1.4 + i/10) % 1); m.visible = t > 8.5; m.position.set(sp.x + .3 + Math.cos(i*2.4)*u*.6, .55 + Math.sin(u*Math.PI)*.4, sp.z + .6 + Math.sin(i*2.4)*u*.6); });
      lab(L,0, t < 4 ? 'Scutter, shy' : fed ? 'Fed · trusts you for five minutes' : 'Chorus Fruit', sp.clone().add(V3(0,1.6,0))); L[0].hide = t > 8.5;
      lab(L,1,'Two finds per meal',1.6,2.6,.8); L[1].hide = !(t > 9);
      L[2].hide = true; L[3].hide = true; L[4].hide = true; L[5].t = 'Built · PR 312'; }},
    coop:{name:'The dragon fight with friends', build(g){
      const vb = new VB(); island(vb,0,0,0,12,C.es,61); for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++){ const h = Math.round(Math.max(0, 3 - Math.hypot(x,z)*.8)); for (let y=1;y<=h;y++) vb.add(x,y,z,C.es2); } vb.build(g);
      this.D = rig('cluster-dragon', .3, () => { const m = dragonModel(); m.scale.setScalar(.6); return m; }); this.D.g.position.set(0,3,0); g.add(this.D.g);
      this.pl = ['#3d7fd0','#d04f4f','#3fa35a','#c7a23a'].map(c => { const p = person(c); g.add(p); return p; });
      this.arrow = bx(g,0,0,0,.08,.08,.9,'#e8e0c8'); this.fx = burst(g,'#ffffff');
    }, film:{dur:18, steps:[
      [0,'The Eyrie dragon rests curled on its perch and lets you be.'],
      [3.5,'Any attack wakes it, and every blow is blamed on someone. A blast nobody owns hits softer (PR 314).'],
      [8,'Only the players who have attacked it see its health bar.'],
      [11.5,'Its health grows with every fighter who joins, and so do the XP and the scales it gives.']],
      cam:t => ({p:kf([[0,-10,8,14],[3.5,-7,7,14],[8,4,8,15],[11.5,10,9,13],[18,12,10,10]],t), t:kf([[0,0,3,3],[18,0,3,3]],t)})},
    upd(t,T,L){ const d = defs.coop, awake = t > 4.6, n = t < 3.5 ? 1 : t < 11.5 ? 2 : t < 13.5 ? 3 : 4;
      d.D.face(-1, 1); d.D.pose(!awake ? [['rest_curled', T]] : t < 7 ? [['wake_up', t - 4.6]] : [['perch_roar', (t - 7) % 3]]);
      d.pl.forEach((p,i) => { const a = Math.PI*.5 + (i-1.5)*.5; p.visible = i < n; const r = 6; p.position.set(Math.cos(a)*r, .5, Math.sin(a)*r); p.rotation.y = Math.atan2(-Math.cos(a), -Math.sin(a)) + Math.PI; p.userData.walk(T, false); });
      const ak = cl01((t - 3.8)/.8), a0 = V3(Math.cos(Math.PI*.5 - .75)*6, 1.6, Math.sin(Math.PI*.5 - .75)*6), a1 = V3(0,3.5,0);
      d.arrow.visible = ak > 0 && ak < 1; d.arrow.position.copy(a0.clone().lerp(a1, ak)); d.arrow.lookAt(a1);
      showBurst(d.fx, a1, (t - 4.6)/.6);
      lab(L,0,'Resting curled',0,7,0); L[0].hide = t > 4.6;
      lab(L,1,'An arrow: blame goes to its archer',a0.clone().add(V3(0,2,0))); L[1].hide = !(t > 3.5 && t < 8);
      lab(L,2,'Sees the bar: attacked it',d.pl[0].position.clone().add(V3(0,2.6,0))); L[2].hide = !(t > 8 && t < 11.5);
      lab(L,3,'Not attacked yet: no bar',d.pl[1].position.clone().add(V3(0,2.6,0))); L[3].hide = !(t > 8 && t < 11.5);
      lab(L,4,`Fighters: ${n}`,0,9,0); L[4].hide = !(t > 11.5);
      L[5].t = awake ? `Built · PR 314 · ${n} fighting · health grows with each` : 'Built · PR 314'; }}
  };
  const S = pickScene(s, defs, 'keeper', 6); hudOf(S);
  const p0 = S.pick; S.pick = k => { p0(k); if (S.view) S.view.cam.fov = 55; };
  return S;
};

// ======================================================================
// DESIGN PHILOSOPHY: each principle as a short film
// ======================================================================
function miniEyrie(g, x, seed){
  const vb = new VB(); island(vb,x,0,0,7,sprouts(vb,x,0,0,.8), seed);
  const tops = []; for (let i=0;i<5;i++){ const a = i/5*Math.PI*2; const px = x + Math.round(Math.cos(a)*4), pz = Math.round(Math.sin(a)*4); for (let y=1;y<=4+(i%2);y++) vb.add(px,y,pz,C.obs); tops.push(V3(px,5.6+(i%2),pz)); }
  vb.build(g); return tops;
}
SC.intro_phil_a = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:30, y0:-4, h:22, seed:81});
  const defs = {
    choice:{name:'Choice over gates', build(g){
      this.tL = miniEyrie(g,-12,3); this.tR = miniEyrie(g,12,4);
      this.cL = this.tL.map(p => bx(g,p.x,p.y,p.z,.6,.6,.6,'#ff7ad9',{glow:1})); this.cR = this.tR.map(p => bx(g,p.x,p.y,p.z,.6,.6,.6,'#ff7ad9',{glow:1}));
      this.dL = dragonModel(); this.dL.scale.setScalar(.35); g.add(this.dL); this.dR = dragonModel(); this.dR.scale.setScalar(.35); g.add(this.dR);
      this.xp = Array.from({length:10}, () => bx(g,0,0,0,.25,.25,.25,'#b7ff5a',{glow:1}));
      this.sc = itemModel('dragon-scale',.05); g.add(this.sc); this.bt = itemModel('breath',.05); g.add(this.bt);
      this.items = ['dragon-heart','dragon-head','wing','dragon-scale'].map(n => { const m = itemModel(n,.06); g.add(m); return m; });
      this.bR = burst(g,'#ff9ae6'); this.bC = this.cR.map(() => burst(g,'#ffd0f4'));
      // Domain Coral round the Eyrie; it bleaches as the domain dies
      this.coral = []; for (let i=0;i<26;i++){ const a = i*2.4, d = 1.5 + (i%6)*.9, c = new TH.Group(); c.position.set(12 + Math.cos(a)*d,1,Math.sin(a)*d); g.add(c); const live = blk(c,'domain_coral',0,0,0,{ry:a}), dead = blk(c,'bleached_domain_coral',0,0,0,{ry:a}); dead.visible = false; c.userData.bleach = b => { live.visible = !b; dead.visible = b; }; this.coral.push(c); }
      this.gz = grazerModel(); this.gz.scale.setScalar(.45); g.add(this.gz); this.gzR = grazerModel(); this.gzR.scale.setScalar(.45); g.add(this.gzR);
      this.pane = bx(g,12,1.6,0,2.4,.08,2.4,'#05030a',{glow:1});
    }, film:{dur:22, steps:[
      [0,'The same Eyrie, two choices. Nothing in the mod is locked behind the kill.'],
      [3,'Leave it alive and it pays out services: XP falling over the Roost, a scale each perch cycle, breath to bottle, Grazers to farm.'],
      [8,'Kill it and it pays out objects: the Heart, the Head, two Wings, the vault, scales, and every link on the island lit.'],
      [14,'The price of the kill is visible: the domain dies around you. Coral bleaches, Grazers shiver, cities decay.'],
      [18.5,'Both are real choices with different rewards. A server should argue about it.']],
      cam:t => ({p:kf([[0,0,18,30],[3,-12,17,19],[8,12,17,19],[14,13,14,18],[18.5,0,18,30]],t), t:kf([[0,0,3,0],[3,-12,4,0],[8,12,4,0],[14,12,2,0],[18.5,0,3,0]],t)})},
    upd(t,T,L){ const d = defs.choice;
      const a = T*.5; d.dL.position.set(-12 + Math.cos(a)*5, 8, Math.sin(a)*5); d.dL.lookAt(-12 + Math.cos(a+.2)*5, 8, Math.sin(a+.2)*5); d.dL.userData.anim(T);
      d.xp.forEach((x,i) => { const u = (T*.6 + i/10) % 1, b = a - i*.15; x.position.set(-12 + Math.cos(b)*5, 8 - u*7, Math.sin(b)*5); x.visible = u < .95; });
      d.sc.position.set(-10, 1.2 + Math.sin(T*2)*.1, 2); d.sc.rotation.y = T; d.bt.position.set(-14, 1.2 + Math.sin(T*2+1)*.1, 2); d.bt.rotation.y = -T;
      const gb = T*.3; d.gz.position.set(-12 + Math.cos(gb)*3, 4, Math.sin(gb)*3); d.gz.rotation.y = -gb; d.gz.userData.anim(T);
      const dead = t > 9.5, fall = cl01((t-9.5)/1.5);
      const b = T*.6, dp = dead ? V3(12 + Math.cos(9.5*.6)*5*(1-fall), 8 - fall*7, Math.sin(9.5*.6)*5*(1-fall)) : V3(12 + Math.cos(b)*5, 8, Math.sin(b)*5);
      d.dR.position.copy(dp); if (!dead) d.dR.lookAt(12 + Math.cos(b+.2)*5, 8, Math.sin(b+.2)*5); d.dR.userData.anim(dead ? 0 : T); d.dR.visible = t < 11.2;
      d.cR.forEach((c,i) => { const tc = 4 + i*.9; c.visible = t < tc; showBurst(d.bC[i], d.tR[i], (t-tc)/.6); c.rotation.set(T,T,0); });
      d.cL.forEach(c => c.rotation.set(T,T,0));
      showBurst(d.bR, dp, (t-10.8)/.9);
      d.items.forEach((m,i) => { m.visible = t > 11 + i*.5; const u = cl01((t - 11 - i*.5)/1); m.position.set(12 + (i-1.5)*1.2, 1 + u*2.2 + Math.sin(T*2+i)*.1, 2.5); m.rotation.y = T; });
      d.pane.material = t > 11.5 ? M('#6a3fd0',{glow:1}) : M('#05030a',{glow:1});
      const bw = (t - 14)*1.4; d.coral.forEach(c => { const dd = Math.hypot(c.position.x - 12, c.position.z); c.userData.bleach(bw > dd); });
      const gb2 = T*.3 + 2; d.gzR.position.set(12 + Math.cos(gb2)*3 + (t > 14 ? Math.sin(T*30)*.06 : 0), 4, Math.sin(gb2)*3); d.gzR.rotation.y = -gb2; d.gzR.userData.anim(T);
      d.gzR.traverse(o => { if (o.isMesh && t > 14) o.material = M('#8a8494'); });
      lab(L,0,'Alive: services',-12,10,0); lab(L,1,'Killed: objects',12,10,0);
      L[2].hide = !(t > 3 && t < 8.5); lab(L,2,'Falling XP · a scale · breath',-12,2.5,3); L[2].hide = !(t > 3 && t < 8.5);
      L[3].hide = !(t > 11); lab(L,3,'Heart · Head · Wings · Scales',12,4.8,2.5); L[3].hide = !(t > 11);
      L[4].hide = !(t > 14); lab(L,4,'Coral bleaching, Grazers shiver',12,1.5,-3); L[4].hide = !(t > 14);
      L[6].t = 'Choice over gates';
    }},
    infra:{name:'Infrastructure as gameplay', build(g){
      const vb = new VB(); island(vb,-14,0,0,5,C.es,11); island(vb,2,0,3,5,C.es,12); island(vb,16,0,-2,4,C.es,13);
      for (let x=-16;x<=-12;x++) for (let z=-2;z<=2;z++) if (Math.abs(x+14)===2 || Math.abs(z)===2) { vb.add(x,1,z,C.pur); if (hn(x,z,1) > .4) vb.add(x,2,z,'end_stone_bricks'); }
      for (let x=0;x<=4;x++) for (let z=1;z<=5;z++){ if (x===0||x===4||z===1||z===5){ for (let y=1;y<=3;y++) if (!(z===1 && x===2 && y<3)) vb.add(x,y,z,(x===0||x===4)&&(z===1||z===5) ? 'oak_log' : 'oak_planks'); } }
      for (let x=0;x<=4;x++) for (let z=1;z<=5;z++) vb.add(x,4,z,'dark_oak_planks');
      vb.add(16,1,-2,'xp_altar'); vb.build(g);
      this.sk = []; for (let i=0;i<8;i++){ const a = i/8*Math.PI*2; this.sk.push(bx(g,16 + Math.cos(a)*2.4,.95,-2 + Math.sin(a)*2.4,.9,.9,.9,C.sculk)); }
      this.gate = new TH.Group(); g.add(this.gate); blk(this.gate,'rift_gate',0,0,0,{s:1.4}); this.pane = bx(this.gate,0,0,0,1.5,1.5,1.5,'#b77dff',{glow:1,op:.35}); this.pane.material.blending = TH.AdditiveBlending; this.pane.material.depthWrite = false;
      this.cracks = [[-.3,.2,.4,.06,.2],[.25,-.25,.06,.45,-.4],[-.1,-.45,.5,.06,.7]].map(([x,y,w,h,r]) => { const c = bx(this.gate,x,y,.72,w,h,.04,'#1a1024'); c.rotation.z = r; return c; });
      this.item = itemModel('portal',.06); g.add(this.item); this.pl = person(); g.add(this.pl);
      this.fx = burst(g,'#b77dff'); this.fx2 = burst(g,'#5ff2d6'); this.lf = itemModel('first-liquid',.05); g.add(this.lf);
    }, film:{dur:22, steps:[
      [0,'A Rift Gate is a thing in the world. You win one from a Keeper’s vault, find a loose pair in a main stronghold’s portal room, or take one from the Eyrie Vault.'],
      [3,'Mine it with a diamond pickaxe and it is an item. Carry it home, trade it, place it anywhere.'],
      [8,'Each move after the first adds a crack, three stages like an anvil.'],
      [12.5,'After six moves it breaks. A Broken Rift Gate is never destroyed, only unusable until repaired.'],
      [16,'Repair it at an XP Altar, which eats eight sculk blocks around it, or pay a First Mender one bottle of First Liquid. Since PR 309 the First also mend a worn gate set near their well.']],
      cam:t => ({p:kf([[0,-14,6,10],[3,-8,8,-12],[8,2,6,-11],[12.5,2,5,-10],[16,16,7,8],[22,14,6,9]],t), t:kf([[0,-14,1.5,0],[3,-6,1.5,1],[8,2,2,1],[16,16,1.5,-2]],t)})},
    upd(t,T,L){ const d = defs.infra;
      const moves = t < 8 ? 0 : Math.min(6, 1 + Math.floor((t-8)/.9));
      const gp = t < 3 ? V3(-14,2.2,-.5) : t < 7 ? null : t < 15.2 ? V3(2 + (moves%2 ? .6 : -.6), 1.9, .8) : V3(16,1.9,-2);
      d.gate.visible = !!gp; if (gp) d.gate.position.copy(gp);
      const broken = moves >= 6;
      d.pane.visible = !(broken && t < 18.5);
      d.cracks.forEach((c,i) => c.visible = moves > i + 1 && !(t > 18.5) || (broken && t < 18.5));
      const pp = kf([[0,-11,1,2],[3,-11,1,2],[7,0,1,-.5],[15,0,1,-.5],[16,13,1,0],[22,13,1,0]],t); d.pl.position.copy(pp); d.pl.rotation.y = Math.PI/2; d.pl.userData.walk(T, (t>3&&t<7)||(t>15&&t<16));
      d.item.visible = t > 3 && t < 7; d.item.position.copy(pp).add(V3(.5,1.6,.3)); d.item.rotation.y = T;
      showBurst(d.fx, V3(-14,2.2,0), (t-3)/.7);
      d.sk.forEach((k,i) => { const u = cl01((t - 16.5 - i*.2)/.6); k.scale.setScalar(.9*(1-u)); k.visible = u < 1; });
      showBurst(d.fx2, V3(16,2,-2), (t-18.5)/.9);
      d.lf.visible = t > 19.5; d.lf.position.set(14, 2.4 + Math.sin(T*2)*.1, 1); d.lf.rotation.y = T;
      lab(L,0, t < 3 ? 'Won from a Keeper’s vault' : t < 7 ? 'Carried as an item' : t < 15.2 ? (broken ? 'Broken Rift Gate' : `Moves: ${moves} of 6`) : t < 18.5 ? 'At the XP Altar' : 'Repaired', (gp || pp).clone().add(V3(0,2,0)));
      L[1].hide = !(t > 16); lab(L,1,'Eight sculk blocks, eaten',16,2.5,1.5); L[1].hide = !(t > 16);
      L[2].hide = !(t > 19.5); lab(L,2,'or one First Liquid, to a Mender',14,3.4,1); L[2].hide = !(t > 19.5);
      L[6].t = 'Infrastructure as gameplay';
    }},
    nets:{name:'Two parallel networks', build(g){
      const vb = new VB(), cl = (cx, cz, sd) => { island(vb,cx,0,cz,2.6,'#38d9c0',sd); const ss2 = []; for (let i=0;i<5;i++){ const a = i/5*Math.PI*2 + sd, x = Math.round(cx + Math.cos(a)*9), z = Math.round(cz + Math.sin(a)*9); island(vb,x,-1,z,1.6,C.es,sd+i); ss2.push(V3(x,0,z)); } return ss2; };
      this.A = cl(-24,4,1); this.B = cl(22,-8,7); island(vb,-6,-1,18,2,C.grass,30);
      this.G = [V3(-40,0,-20), V3(44,0,22)]; this.G.forEach((p,i) => island(vb,p.x,-1,p.z,2.2,C.es,40+i));
      vb.build(g); bx(g,this.G[0].x,1.2,this.G[0].z,.6,.9,.6,'#3fd0b0',{glow:1}); for (let i=0;i<5;i++){ const a = i/5*Math.PI*2; bx(g,this.G[1].x + Math.cos(a)*1.6,.6,this.G[1].z + Math.sin(a)*1.6,.5,1.2 + (i%2),.5,'polished_void_slate'); } bx(g,this.G[1].x,.1,this.G[1].z,1.4,.2,1.4,'void_well');
      const lm = new TH.LineBasicMaterial({color:'#b77dff'}), segs = [];
      for (const [hub, sat] of [[V3(-24,0,4), this.A],[V3(22,0,-8), this.B]]) for (const p of sat) segs.push(hub.clone().setY(1), p.clone().setY(1));
      segs.push(V3(-24,1,4), V3(-6,1,18), V3(-6,1,18), V3(22,1,-8)); this.R = new TH.LineSegments(new TH.BufferGeometry().setFromPoints(segs), lm); g.add(this.R); this.segs = segs;
      this.lat = line(g,'#5ff2d6'); setLine(this.lat, V3(-40,3,-20), V3(44,3,22));
      this.pr = Array.from({length:8}, () => bx(g,0,0,0,.5,.5,.5,'#e8d0ff',{glow:1})); this.pa = Array.from({length:3}, () => bx(g,0,0,0,.8,.8,.8,'#bff5e2',{glow:1}));
    }, film:{dur:18, steps:[
      [0,'Two networks sit on top of the End, and neither gates the other.'],
      [3,'Rift Gates are yours: pairs you carry and place, for local and regional trips. One pearl a crossing.'],
      [9,'The Lattice is the First’s. Step into a First well, or drink a Sealed First Liquid anywhere in the End, and it carries you in seconds to the star you locked through First-sight, or down the well road the way you face.'],
      [14,'Use either, both or neither. The Lattice crosses what no gate of yours reaches yet; a Rift Gate takes you home again.']],
      cam:t => ({p:kf([[0,0,70,40],[3,-14,36,30],[9,10,60,50],[14,0,70,44]],t), t:kf([[0,0,0,0],[3,-14,0,6],[9,2,0,0],[14,0,0,0]],t)})},
    upd(t,T,L){ const d = defs.nets;
      d.R.material.opacity = 1; d.lat.visible = t > 8;
      d.pr.forEach((p,i) => { const k = (i*2) % (d.segs.length); const a = d.segs[k], b = d.segs[k+1], u = (T*.6 + i*.37) % 1; p.position.lerpVectors(a, b, u); });
      d.pa.forEach((p,i) => { p.visible = t > 8; const u = (T*.9 + i/3) % 1; p.position.lerpVectors(V3(-40,3,-20), V3(44,3,22), ss(u)); });
      lab(L,0,'Rift Gates: a cluster’s spokes',-24,4,4); lab(L,1,'Your base',-6,3,18); lab(L,2,'Another cluster',22,4,-8);
      L[3].hide = !(t > 8.5); lab(L,3,'Drink a Sealed First Liquid',-40,4,-20); L[3].hide = !(t > 8.5); L[4].hide = !(t > 8.5); lab(L,4,'A First well, or your locked star',44,5,22); L[4].hide = !(t > 8.5);
      L[6].t = 'Two parallel networks';
    }}
  };
  const S = pickScene(s, defs, 'choice', 7); hudOf(S);
  return S;
};

SC.intro_phil_b = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:34, y0:-4, h:22, seed:82});
  const defs = {
    nav:{name:'Navigation as a skill', build(g){
      this.tx = voidSea(g, 240, -6, 21, 20);
      const vb = new VB(); island(vb,0,0,0,5,C.es,21); island(vb,-30,-2,-36,4,C.es,22); island(vb,34,-3,-30,4,C.es,23); for (let i=0;i<5;i++){ const a = i/5*Math.PI*2; for (let y=-2;y<=-1+(i%2);y++) vb.add(34 + Math.round(Math.cos(a)*2.5), y, -30 + Math.round(Math.sin(a)*2.5), 'polished_void_slate'); } vb.build(g);
      for (let x=-1;x<=1;x++) for (let z=-1;z<=1;z++){ const m = blk(g, x||z ? 'void_well' : 'well_heart', 34+x, -2, -30+z); if (!x && !z) this.gate = m; }
      const r = rng(3); this.cl = []; for (let i=0;i<120;i++){ const x = -70 + r()*60, z = -80 + r()*50, dens = cl01((-x - 10)/50); if (r() > dens) continue; this.cl.push(bx(g,x,10 + r()*2,z,2+r()*4,.6+r()*.6,2+r()*4,'#c9a3e0',{op:.18 + dens*.12,flat:1})); }
      const w = new TH.Mesh(new TH.CylinderGeometry(70,70,30,64,1,true,Math.PI*.2,Math.PI*.6), new TH.MeshBasicMaterial({color:'#c9a8ff', transparent:true, opacity:.07, side:TH.DoubleSide, depthWrite:false})); w.position.set(-78,8,-70); g.add(w); this.w = w;
      this.eye = itemModel('eye',.06); g.add(this.eye); this.tear = tearModel(); this.tear.position.set(-6,-1,-8); this.tear.scale.setScalar(.6); g.add(this.tear);
      this.mo = moteModel(); this.mo.position.set(-6,-1,-8); g.add(this.mo); this.pl = person(); this.pl.position.set(1,1,1); g.add(this.pl);
      this.bm = itemModel('mote',.05); g.add(this.bm);
    }, film:{dur:22, steps:[
      [0,'Nothing in the End points the way for you. The world does, if you learn to read it.'],
      [3,'Breath clouds thicken toward an Eyrie, and a living domain’s edge shimmers like the inside of a dome.'],
      [8,'A Drifting Ender Eye drifts toward the nearest First well, and comes back instead of shattering.'],
      [12.5,'Void Motes gather where dimensional tears stand. Shake a bottled one and it feels for a First well too.'],
      [17.5,'And at home, the night sky is the map: every Rift Gate is a star, placed by direction and distance.']],
      cam:t => ({p:kf([[0,8,5,12],[3,10,6,14],[8,-4,8,10],[12.5,2,4,4],[17.5,10,8,16],[22,10,10,18]],t), t:kf([[0,0,2,0],[3,-30,8,-40],[8,20,2,-20],[12.5,-6,1,-8],[17.5,0,6,-30]],t)})},
    upd(t,T,L){ const d = defs.nav; d.tx.offset.set(T*.004, T*.002);
      const u = cl01((t-8.2)/4); d.eye.visible = t > 8 && t < 12.6; d.eye.position.set(lerp(1, 20, u), 2.5 + Math.sin(T*2)*.2 + u*2, lerp(0, -18, u)); d.eye.rotation.set(T,T*1.3,0);
      d.tear.userData.anim(T); d.mo.userData.anim(T); d.w.material.opacity = .05 + Math.sin(T*1.2)*.025;
      d.bm.visible = t > 14; d.bm.position.set(1.5 + Math.sin(T*18)*(t > 14.5 && t < 16 ? .12 : 0), 2.4, 1.3); d.bm.rotation.y = T;
      lab(L,0,'Breath clouds: thicker toward an Eyrie',-40,13,-50); lab(L,1,'Domain edge, shimmering',-50,16,-40);
      L[2].hide = !(t > 8); lab(L,2,'A First well',34,1,-30); L[2].hide = !(t > 8);
      L[3].hide = !(t > 12); lab(L,3,'Motes at a tear',-6,4,-8); L[3].hide = !(t > 12);
      L[4].hide = !(t > 14.5 && t < 18); lab(L,4,'A bottled Mote, shaken: a well is that way',1.5,3.4,1.3); L[4].hide = !(t > 14.5 && t < 18);
      L[6].t = 'Navigation as a skill';
    }},
    nogui:{name:'No screens', build(g){
      const vb = new VB(); island(vb,0,0,0,9,(x,z,n,dd) => dd < 2.6 ? null : n > .9 ? C.sculk : C.es, 31);
      for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++){ const dd = Math.hypot(x,z); if (dd < 2.6){ if (dd > 1.8) vb.add(x,0,z,'polished_void_slate'); else vb.add(x,0,z, dd < .5 ? 'well_heart' : 'void_well'); } }
      vb.add(6,1,-3,'void_slate_bricks'); vb.build(g);
      this.relay = blk(g,'ender_relay',6,2,-3);
      this.f = firstModel(); this.f.scale.setScalar(.5); this.f.position.set(-3,.5,-3); g.add(this.f);
      this.pl = person(); g.add(this.pl); this.off = itemModel('diamond',.06); g.add(this.off); this.dep = itemModel('dragon-scale',.06); g.add(this.dep);
      this.sp = burst(g,'#5ff2d6'); this.sp2 = burst(g,'#3fd0b0');
    }, film:{dur:20, steps:[
      [0,'Nothing the mod adds opens a screen. You use items, creatures and structures.'],
      [3,'An offering goes into a Void Well by throwing it in, never from an inventory screen.'],
      [9,'An Ender Relay takes what you hand it: crouch and use. No chest opens.'],
      [14,'Every item says what it does in one line of tooltip. There are two exceptions: the Relay panel beside the ender chest at home, and the Wayfarer’s Guide, a book.']],
      cam:t => ({p:kf([[0,6,7,12],[9,10,6,6],[14,6,6,10],[20,6,7,12]],t), t:kf([[0,0,1,0],[9,5,2,-2],[14,2,2,0]],t)})},
    upd(t,T,L){ const d = defs.nogui; d.f.userData.anim(T);
      const pp = kf([[0,3,1,3],[8,3,1,3],[9.5,5,1,-1],[20,5,1,-1]],t); d.pl.position.copy(pp); d.pl.rotation.y = t < 9 ? -2.4 : 3.1; d.pl.userData.walk(T, t > 8 && t < 9.5); d.pl.scale.y = t > 10.5 && t < 12.5 ? .82 : 1;
      const u = cl01((t-4.5)/1.2); d.off.visible = t > 3.5 && t < 5.8; d.off.position.set(lerp(3,0,u), 2.2 + Math.sin(u*Math.PI)*2 - u*2, lerp(3,0,u)); d.off.rotation.y = T*3;
      showBurst(d.sp, V3(0,.2,0), (t-5.7)/.8);
      const v = cl01((t-11)/1); d.dep.visible = t > 10 && t < 12.1; d.dep.position.set(lerp(5.3,6,v), lerp(2.2,2.7,v), lerp(-1.2,-3,v)); d.dep.rotation.y = T;
      showBurst(d.sp2, V3(6,2.7,-3), (t-12)/.7);
      lab(L,0,'Void Well',0,1.5,0); lab(L,1,'The First',-3,3.4,-3); L[2].hide = !(t > 9); lab(L,2,'Ender Relay',6,3.5,-3); L[2].hide = !(t > 9);
      L[3].hide = !(t > 14); lab(L,3,'Rift Gate · “Place the Anchor, carry the Tether”',pp.clone().add(V3(0,2.8,0))); L[3].hide = !(t > 14);
      L[6].t = 'No screens';
    }},
    vanilla:{name:'Vanilla plus', build(g){
      const vb = new VB(); island(vb,0,0,0,9,C.es,41); vb.build(g);
      const P = (i) => { const a = i/6*Math.PI*2; return V3(Math.cos(a)*5.5, 1, Math.sin(a)*5.5); };
      this.P = [0,1,2,3,4,5].map(P); this.P.forEach(p => bx(g,p.x,p.y-.25,p.z,1.6,.5,1.6,'polished_void_slate'));
      this.o = [];
      { const c = new TH.Group(); bx(c,0,.6,0,.7,.7,.7,'#ff7ad9',{glow:1}); bx(c,0,.6,0,1,1,1,'#ffd0f4',{op:.25,glow:1}); c.position.copy(this.P[0]); g.add(c); this.o.push(c); }
      { const c = new TH.Group(); blk(c,'eyrie_vault',0,.5,0,{ry:Math.PI}); c.position.copy(this.P[1]); g.add(c); this.o.push(c); }
      { const c = new TH.Group(); const gz = grazerModel(); gz.scale.setScalar(.35); gz.position.y = 1.6; c.add(gz); const l = line(c,'#8a5a34'); setLine(l, V3(.5,.3,0), V3(0,1.2,0)); c.position.copy(this.P[2]); c.userData.anim = gz.userData.anim; g.add(c); this.o.push(c); }
      { const c = drifterModel(); c.scale.setScalar(.4); c.position.copy(this.P[3]).add(V3(0,.5,0)); g.add(c); this.o.push(c); }
      { const c = endermanModel('#120e18','#c58cff',{stripe:'#2fa38f'}); c.scale.setScalar(.3); c.position.copy(this.P[4]); g.add(c); this.o.push(c); }
      { const c = itemModel('dragon-scale',.08); c.position.copy(this.P[5]).add(V3(0,1,0)); g.add(c); this.o.push(c); }
      this.n = ['End Crystals: the pillars, and they heal the dragon','Vaults: the Threshold Key and the Eyrie Vault','Leads: walk a Grazer herd to a Heart','Striders: the Void Drifter rides over tears as they ride lava','Piglins: Destabilised runs on a timer the same way','Turtle scutes: the dragon sheds Dragon Scales'];
    }, film:{dur:21, steps:[
      [0,'Every mechanic should look like something Mojang could have shipped. Each one leans on something vanilla already has.'],
      [3,'End Crystals and vaults.'],[9,'Leads and striders.'],[15,'Piglin conversion and scutes.']],
      cam:t => { const k = cl01((t-2.5)/18)*5, a = k/6*Math.PI*2 + .5; return {p:V3(Math.cos(a)*14, 6, Math.sin(a)*14), t:V3(Math.cos(a)*4, 1.5, Math.sin(a)*4)}; }},
    upd(t,T,L){ const d = defs.vanilla, k = Math.min(5, Math.floor(cl01((t-2.5)/18)*6));
      d.o.forEach((o,i) => { o.rotation.y = T*.6 + i; o.userData.anim && o.userData.anim(T); });
      for (let i=0;i<6;i++){ L[i].hide = true; }
      lab(L, 0, d.n[k], d.P[k].clone().add(V3(0,3.2,0))); if (k > 0){ lab(L, 1, d.n[k-1], d.P[k-1].clone().add(V3(0,3.2,0))); }
      L[6].t = 'Vanilla plus';
    }}
  };
  const S = pickScene(s, defs, 'nav', 7); hudOf(S);
  return S;
};

SC.intro_phil_c = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:34, y0:-4, h:22, seed:83});
  const defs = {
    cons:{name:'Readable consequences', build(g){
      const vb = new VB(); island(vb,0,0,0,12,C.es,51); for (let i=0;i<6;i++){ const a = i/6*Math.PI*2; for (let y=1;y<=5;y++) vb.add(Math.round(Math.cos(a)*7), y, Math.round(Math.sin(a)*7), C.obs); } vb.build(g);
      // Domain Coral and its fans round the Eyrie; they bleach outward as the domain dies
      this.co = []; for (let i=0;i<90;i++){ const a = i*2.39996, d = 1.5 + Math.sqrt(i/90)*9.5, c = new TH.Group(), k = i%4 ? 'domain_coral' : 'domain_coral_fan'; c.position.set(Math.cos(a)*d,1,Math.sin(a)*d); g.add(c); const live = blk(c,k,0,0,0,{ry:a, s:.8 + (i%3)*.2}), dead = blk(c,'bleached_'+k,0,0,0,{ry:a, s:.8 + (i%3)*.2}); dead.visible = false; c.userData.bleach = b => { live.visible = !b; dead.visible = b; }; this.co.push(c); }
      this.posts = [V3(9,1,3), V3(-8,1,-5), V3(2,1,-10)].map(p => { const m = postModel(); m.position.copy(p).add(V3(0,-.5,0)); m.scale.setScalar(.8); g.add(m); return m; });
      this.gz = [0,1].map(() => { const m = grazerModel(); m.scale.setScalar(.6); g.add(m); return m; });
      this.dr = dragonModel(); this.dr.scale.setScalar(.45); g.add(this.dr); this.fx = burst(g,'#ff9ae6');
      this.sky = [0,1,2].map(i => figure(g, -.6 + i*.6, .9 - (i%2)*.12, 80, 5, 5, i === 1 ? '#b77dff' : '#ffffff', 60+i));
    }, film:{dur:22, steps:[
      [0,'When something changes, the world shows it. No message box tells you.'],
      [4,'Kill the dragon and its life fades over three days; after two, coral starts to bleach outward from the Eyrie. Here it takes seconds.'],
      [10,'Chain Posts go inert and crumble. Grazers shiver and turn grey.'],
      [15.5,'Light a link and its star in the night sky at home, dim while chained, burns brighter.']],
      cam:t => ({p:kf([[0,16,14,22],[10,10,8,12],[15.5,0,6,22],[22,0,4,24]],t), t:kf([[0,0,2,0],[10,6,2,0],[15.5,0,20,-30],[22,0,24,-40]],t)})},
    upd(t,T,L){ const d = defs.cons, dead = t > 4;
      const a = T*.5; if (!dead){ d.dr.position.set(Math.cos(a)*6, 9, Math.sin(a)*6); d.dr.lookAt(Math.cos(a+.2)*6, 9, Math.sin(a+.2)*6); d.dr.userData.anim(T); }
      d.dr.visible = t < 4.4; showBurst(d.fx, d.dr.position, (t-4)/.9);
      const wave = (t - 4.5)*2.2; d.co.forEach(c => { const dd = Math.hypot(c.position.x, c.position.z); c.userData.bleach(dead && wave > dd); });
      d.posts.forEach((p,i) => { const u = cl01((t - 10 - i*.6)/1.5); p.scale.set(.8, .8*(1 - u*.85), .8); p.rotation.z = u*.3; p.userData.anim(dead ? 0 : T); });
      d.gz.forEach((g,i) => { const b = T*.3 + i*3; g.position.set(Math.cos(b)*5 + (t > 10 ? Math.sin(T*40+i)*.08 : 0), 5 + i, Math.sin(b)*5); g.rotation.y = -b; g.userData.anim(T); g.traverse(o => { if (o.isMesh && t > 10.5) o.material = M('#8a8494'); }); });
      d.sky.forEach((f,i) => { const u = cl01((t - 16 - i*1.5)/1.2); f.userData.set(.25 + .75*u, .22); });
      L[0].hide = !(t > 4.5 && t < 15); lab(L,0,'Coral bleaching outward',6,3,6); L[0].hide = !(t > 4.5 && t < 15);
      L[1].hide = !(t > 10 && t < 15.5); lab(L,1,'Chain Posts crumble',9,4,3); L[1].hide = !(t > 10 && t < 15.5);
      L[2].hide = !(t > 17); lab(L,2,'A star brightens',d.sky[1].position.clone().multiplyScalar(.95)); L[2].hide = !(t > 17);
      L[6].t = 'Readable consequences';
    }},
    aust:{name:'Austerity', build(g){
      this.tx = voidSea(g, 600, -8, 33, 40);
      const vb = new VB(); island(vb,0,0,0,3,C.es,61); const r = rng(9); for (let i=0;i<9;i++){ const a = r()*Math.PI*2, d = 40 + r()*140; island(vb, Math.round(Math.cos(a)*d), -2 + Math.round(r()*4), Math.round(Math.sin(a)*d), 2 + r()*4, C.es, 70+i); }
      for (let y=1;y<=26;y++){ const w = Math.max(0, Math.round((26-y)/7)); for (let dx=-w;dx<=w;dx++) vb.add(-60+dx+Math.round(y*.15), y-2, -90, C.es2); }
      vb.build(g); this.pl = person(); this.pl.position.set(0,.5,0); g.add(this.pl);
      this.mo = moteModel(); this.mo.position.set(2,0,1); g.add(this.mo);
    }, film:{dur:16, steps:[
      [0,'The End is the cold, lonely dimension.'],
      [5,'Mojang’s Sift is pastel, crowded and alive. The End wins by contrast, so whimsy is cut rather than dressed up.'],
      [10.5,'Vast, lonely and geometrically coherent. It should gather a story rather than tell one.']],
      cam:t => ({p:kf([[0,3,3,6],[5,10,10,24],[10.5,60,60,120],[16,90,90,170]],t), t:kf([[0,0,1.5,0],[5,0,1,0],[16,-20,0,-40]],t)})},
    upd(t,T,L){ const d = defs.aust; d.tx.offset.set(T*.002, T*.001); d.mo.userData.anim(T); d.pl.rotation.y = Math.sin(T*.2)*.6;
      lab(L,0, t < 10 ? 'You' : 'You, somewhere', V3(0,3,0)); L[6].t = 'Austerity'; }},
    eth:{name:'Ethereal ecology', build(g){
      const vb = new VB(); for (let x=-34;x<=34;x++) for (let z=-6;z<=6;z++){ if (Math.abs(z) > 5 + hn(x,z,2)*1.5) continue; vb.add(x,0,z,C.es); if (hn(x,z,4) > .93) vb.add(x,1,z,'grove_sprout'); vb.add(x,-1,z,C.es2); } vb.build(g);
      this.pl = person(); g.add(this.pl); this.ring = ringLine(g, 9, '#5ff2d6', .6, .7);
      const r = rng(4); this.amb = []; for (let i=0;i<28;i++){ const k = i%3, m = k === 0 ? grazerModel() : k === 1 ? moteModel() : wyrmModel(); m.scale.setScalar(k === 0 ? .5 : k === 1 ? .9 : .35); m.userData.p = V3(-34 + r()*68, k === 1 ? 0 : 3 + r()*3, (r()-.5)*10); m.userData.s = k === 0 ? .5 : k === 1 ? .9 : .35; g.add(m); this.amb.push(m); }
      this.keep = grazerModel(); this.keep.scale.setScalar(.5); g.add(this.keep); this.lead = line(g,'#8a5a34');
    }, film:{dur:20, steps:[
      [0,'Ambient End life is worked out from the world’s state, around whoever is there to see it.'],
      [5,'It appears as you come, capped per player, and it is never saved. Walk on and it is gone.'],
      [11,'Only what you deliberately keep persists: something on a lead, something tamed, and the First.'],
      [16,'So a huge dimension stays cheap, and what you meet tells you where you are.']],
      cam:t => { const x = lerp(-28, 28, cl01(t/19)); return {p:V3(x-4, 12, 18), t:V3(x+2, 1, 0)}; }},
    upd(t,T,L){ const d = defs.eth, x = lerp(-28, 28, cl01(t/19)), P = V3(x,.5,0);
      d.pl.position.copy(P); d.pl.rotation.y = Math.PI/2; d.pl.userData.walk(T, t < 19); d.ring.position.set(x,0,0);
      let n = 0; d.amb.forEach(m => { const q = m.userData.p, dd = Math.hypot(q.x - x, q.z), k = cl01((9 - dd)/2); m.visible = k > 0; if (k > 0) n++; m.scale.setScalar(m.userData.s*k); m.position.copy(q).add(V3(0, Math.sin(T + q.x)*.3, 0)); m.userData.anim && m.userData.anim(T); });
      d.keep.visible = t > 10.5; const kp = V3(x - 3, 3.5 + Math.sin(T)*.3, 1.5); d.keep.position.copy(kp); d.keep.rotation.y = Math.PI/2; d.keep.userData.anim(T);
      d.lead.visible = t > 10.5; setLine(d.lead, P.clone().add(V3(.3,1.2,0)), kp.clone().add(V3(0,-.4,0)));
      lab(L,0,'Observed radius',x,2,9); L[1].hide = !(t > 10.5); lab(L,1,'On a lead: saved',kp.clone().add(V3(0,1.4,0))); L[1].hide = !(t > 10.5);
      L[6].t = `Ambient: ${n} · never saved${t > 10.5 ? ' · kept: 1' : ''}`;
    }}
  };
  const S = pickScene(s, defs, 'cons', 7); hudOf(S);
  return S;
};

// Why the void is cheap: the performance budget as a film.
SC.intro_budget = () => {
  const s = new TH.Scene(); lights(s,.8,.85); s.background = new TH.Color('#0b0716');
  const N = 26, tiles = [], r = rng(7), land = new Set();
  for (let k=0;k<7;k++){ const cx = 3 + (r()*20|0), cz = 3 + (r()*20|0), rr = 1 + (r()*2|0); for (let i=-rr;i<=rr;i++) for (let j=-rr;j<=rr;j++) if (i*i+j*j <= rr*rr+1) land.add((cx+i)+','+(cz+j)); }
  const g = new TH.Group(); s.add(g);
  for (let i=0;i<N;i++) for (let j=0;j<N;j++){ const m = bx(g, i - N/2 + .5, 0, j - N/2 + .5, .94, .1, .94, '#1a1430'); m.userData = {i, j, land:land.has(i+','+j), gen:0}; tiles.push(m); }
  const isl = []; for (const k of land){ const [i,j] = k.split(',').map(Number); const m = bx(g, i - N/2 + .5, .45, j - N/2 + .5, .8, .7, .8, C.es); m.visible = false; m.userData = {i,j}; isl.push(m); }
  const pl = person(); pl.scale.setScalar(.5); s.add(pl); const ring = ringLine(s, 6, '#5ff2d6', .2, .8);
  const pulse = ringLine(s, 1, '#ff9ae6', .3, .9); const posts = [[-6,4],[2,-7],[8,6]].map(([x,z]) => { const p = postModel(); p.scale.setScalar(.35); p.position.set(x,.05,z); s.add(p); return p; });
  const gl = W.glider(); gl.scale.setScalar(.5); s.add(gl);
  const amb = Array.from({length:8}, () => { const m = moteModel(); m.scale.setScalar(.4); s.add(m); return m; });
  const hud = {t:' ', hud:true};
  return {scene:s, cam:{fov:48}, labels:[{t:'',p:V3(),hide:true},{t:'',p:V3(),hide:true},{t:'',p:V3(),hide:true},hud],
    film:{dur:24, steps:[
      [0,'A dimension this size only works if the void is cheap. Each square here is one chunk.'],
      [4,'Most End chunks are empty air over the void-tear sea at Y −40: no features, no structure checks beyond one lattice lookup.'],
      [9,'Which cluster, which domain, how old: that is arithmetic on the seeded grid, never a search.'],
      [13,'Chain Posts are checked only for players fall-flying, at most every 4 ticks, against posts indexed per chunk.'],
      [18,'Ambient life spawns when observed, capped per player, never saved. At most 4,096 sky lights are sent.']],
      cam(t){ return {p:kf([[0,0,26,20],[9,4,20,16],[13,2,12,12],[18,0,22,18],[24,0,26,20]],t), t:kf([[0,0,0,0],[13,0,0,0],[24,0,0,0]],t)}; }},
    update(T,dt,L){ const t = this.ft;
      const px = lerp(-9, 9, cl01(t/22)), pz = Math.sin(t*.3)*4, fly = t > 13 && t < 18;
      pl.position.set(px, .1, pz); pl.visible = !fly; gl.visible = fly; gl.position.set(px, 2.5, pz); gl.rotation.y = Math.PI/2;
      ring.position.set(px, 0, pz);
      for (const m of tiles){ const x = m.position.x, z = m.position.z, near = Math.hypot(x-px, z-pz) < 6; if (near && t > 2) m.userData.gen = 1;
        m.material = !m.userData.gen ? M('#1a1430') : m.userData.land ? M('#3a3450') : M('#120c24'); }
      isl.forEach(m => { const t0 = tiles[m.userData.i*N + m.userData.j]; m.visible = t0.userData.gen === 1; });
      const q = (t*20) % 4 < 1 && fly; pulse.visible = fly; pulse.position.set(px, 0, pz); pulse.scale.setScalar(fly ? 1 + ((t*5) % 1)*5 : 1); pulse.material.opacity = q ? .9 : .3;
      posts.forEach(p => p.userData.anim(T));
      amb.forEach((m,i) => { const a = i/8*Math.PI*2 + T*.2, ok = t > 18; m.visible = ok; m.position.set(px + Math.cos(a)*3.5, .2, pz + Math.sin(a)*3.5); m.userData.anim(T); });
      lab(L,0,'Generated: empty void',px + 4, .5, pz - 3); L[0].hide = !(t > 4 && t < 13);
      L[1].hide = !(t > 9 && t < 13); lab(L,1,'cell = floor(x / spacing)',px, 3, pz); L[1].hide = !(t > 9 && t < 13);
      L[2].hide = !fly; lab(L,2,'Post check every 4 ticks',px, 4.5, pz); L[2].hide = !fly;
      L[3].t = `Chunks seen: ${tiles.filter(m => m.userData.gen).length} · with land: ${tiles.filter(m => m.userData.gen && m.userData.land).length}`;
    }};
};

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
      [14,'In the portal room the 2×2 frame sits on a dais between lava pools and already holds two Eyes. It takes two to four.'],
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

// 5. The Eyrie: the key frees the gate; the dragon rests until provoked
SC.intro_fs_eyrie = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:30, y0:0, h:24, seed:95, col:'#ff9ae6'});
  const g = new TH.Group(); s.add(g); const E = eyrie(g, 16, 9, 10, 95);
  const vb = new VB(); for (let i=0;i<70;i++){ const a = i*2.4, d = 9 + Math.sqrt(i/70)*6; vb.add(Math.round(Math.cos(a)*d), 1, Math.round(Math.sin(a)*d) - 3, i%3 ? 'domain_coral' : 'domain_coral_fan'); } vb.build(s);
  const D = rig('cluster-dragon', .3, () => { const m = dragonModel(); m.scale.setScalar(.6); return m; }); s.add(D.g); D.g.position.copy(E.perch).add(V3(0,-.6,0)); D.face(0, 1);
  const gz = [0,1,2].map(() => { const m = grazerModel(); m.scale.setScalar(.7); s.add(m); return m; });
  const wy = [0,1].map(() => { const m = wyrmModel(); m.scale.setScalar(.6); s.add(m); return m; });
  const clouds = cloudBoxes(s, 90, 26, 17, '#d78fcf', .18, 5, 4);
  const posts = [V3(13,1,4), V3(-12,1,6)].map(p => { const m = postModel(); m.position.copy(p).add(V3(0,-.2,0)); s.add(m); return m; });
  const gate = riftGate(s, 12, 2, 8, -.8); gate.userData.set(false, true);
  const key = itemModel('trial-key',.07); s.add(key);
  const pl = person(); s.add(pl); const wing = [-1,1].map(sx => { const w = bx(pl,sx*.9,1.2,-.2,1.6,.06,1,'#b9c7cf',{op:.7}); w.rotation.z = sx*.2; return w; });
  const ch = line(s,'#c9c9d6'); const fr = W.glider(); fr.scale.setScalar(.8); s.add(fr);
  const bo = [bolt(s), bolt(s)]; const b1 = burst(s,'#b77dff');
  return {scene:s, cam:{fov:52}, labels:[{t:'Eyrie Dragon', p:V3()},{t:'Nest on its hill', p:E.perch.clone().add(V3(0,3,0)), hide:true},{t:'Pillars scattered round it, each with a crystal', p:E.tops[2].clone().add(V3(0,2,0)), hide:true},{t:'The Roost', p:V3(), hide:true},{t:'Chain Post', p:V3(13,5,4), hide:true},{t:'', p:V3(), hide:true},{t:'Above the clouds: free', p:V3(), hide:true},{t:'Breath zone: scoured bare', p:V3(0,3,2), hide:true}],
    film:{dur:30, steps:[
      [0,'Back at the satellite, one pearl through the island’s Rift Gate crosses to the Eyrie. Its chains came off with the Threshold Key from a dungeon; a second key frees the way back.'],
      [4.5,'On the Eyrie the dragon lies curled in the hollow of its hill. Left alone, it lets you be. Any attack wakes it.'],
      [9,'Pillars stand scattered round the hill, each with an End Crystal, and lightning walks across them. Its breath has scoured the ground bare round the nest.'],
      [13.5,'Past that the Roost is alive: Grazers feeding in the breath, Wyrms coiling through it, coral glowing.'],
      [18,'Try to glide off the hill and a Chain Post’s chains reach out and drag you to the ground: Grounded. The dragon only lifts its head.'],
      [24,'Short hops work; sustained flight below the cloud layer does not. Above the clouds there is no grounding.']],
      cam(t){ return {p:kf([[0,16,5,14],[4,14,5,12],[4.5,6,14,18],[9,16,18,16],[13.5,6,6,12],[17,-6,5,10],[18,16,10,14],[24,10,18,26],[30,0,30,34]],t), t:kf([[0,12,2,8],[4,12,2,8],[4.5,0,6,-3],[9,0,7,-3],[13.5,0,4,-2],[17,-2,4,0],[18,8,5,4],[24,2,10,0],[30,0,20,0]],t)}; }},
    update(T){ const t = this.ft, L = this.labels;
      const look = t > 18.5 && t < 21.5; D.pose([[look ? 'perch_look' : 'rest_curled', look ? t - 18.5 : T]]);
      gz.forEach((m,i) => { const b = T*.15 + i*2.1; m.position.set(Math.cos(b)*12, 7 + Math.sin(T+i)*.5, Math.sin(b)*12 - 3); m.rotation.y = -b; m.userData.anim(T); });
      wy.forEach((m,i) => { const b = -T*.35 + i*3; m.position.set(Math.cos(b)*14, 10 + i*2, Math.sin(b)*14 - 3); m.lookAt(Math.cos(b-.2)*14, 10 + i*2, Math.sin(b-.2)*14 - 3); m.userData.anim(T); });
      clouds.forEach(c => c.position.x += c.userData.v*.016); posts.forEach(p => p.userData.anim(T));
      E.cr.forEach((c,i) => c.rotation.set(T+i, T*1.3, 0));
      bo.forEach((b,i) => { if (Math.random() < .03){ b.userData.strike(E.tops[(Math.random()*10)|0], 30); b.visible = true; } else if (Math.random() < .25) b.visible = false; });
      key.visible = t > .8 && t < 2.6; key.position.set(11.4, 2.4, 9.2); key.rotation.y = T*2;
      gate.userData.set(t > 2.5, t < 2.5); showBurst(b1, V3(12,2,8), (t-2.5)/.9);
      let pp, gl = false;
      if (t < 18) pp = kf([[0,11,1,9.6],[4.5,11,1,9.6],[6,11,1,6.5],[15,8,1,4],[17,3,4.5,-1]],t);
      else if (t < 20){ gl = true; pp = kf([[18,3,5,-1],[19.4,9,6,2]],t); }
      else pp = kf([[20,9,6,2],[21.6,12,1,4],[30,12,1,4]],t);
      pl.position.copy(pp); pl.rotation.y = t < 17 ? -2.3 : .9; pl.rotation.z = gl ? -.2 : 0; pl.userData.walk(T, t < 17 && t > 4.5); wing.forEach(w => w.visible = gl || (t > 17.6 && t < 21.4));
      const pull = t > 19 && t < 21.6; ch.visible = pull; setLine(ch, V3(13,3,4), pp.clone().add(V3(0,1.2,0)));
      fr.visible = t > 24; const b = T*.3; fr.position.set(Math.cos(b)*20, 22, Math.sin(b)*20); fr.lookAt(Math.cos(b+.1)*20, 22, Math.sin(b+.1)*20);
      L[0].p.copy(D.g.position).add(V3(0,3.2,0)); L[0].t = look ? 'It lifts its head' : 'Eyrie Dragon · resting'; L[0].hide = t < 4.5;
      L[1].hide = !(t > 6 && t < 9); L[2].hide = !(t > 9 && t < 13.5); L[7].hide = !(t > 10 && t < 13.5); L[3].hide = !(t > 13.5 && t < 18); L[3].p.set(0,9,-3);
      L[4].hide = !(t > 18 && t < 24); L[5].hide = !(t > 19 && t < 24); L[5].t = 'Grounded'; L[5].p.copy(pp).add(V3(0,3,0));
      L[6].hide = !(t > 24); L[6].p.copy(fr.position).add(V3(0,1.5,0));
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

// Distances growing: a zoom out from the Roost to a Lattice trip
SC.intro_sc_dist = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#0b0716'); lights(s,.85,.7);
  const G = new TH.Group(); s.add(G);
  const c0 = latticeOf(SEED,4000,0,1)[0];
  const cl = latticeOf(SEED, 4000, -4, 4).map(c => ({...c, ex:(c.cx - c0.cx)*8, ez:(c.cz - c0.cz)*8}));
  const home = cl.find(c => c.i === 0 && c.j === 0), R = home.dom*8;
  const vb = new VB(); island(vb,0,0,0,40,C.es,3); vb.build(G);
  for (let i=0;i<10;i++){ const a = i/10*Math.PI*2 + (hn(i,1,4)-.5)*.4, d = 26 + hn(i,2,4)*8; bx(G,Math.cos(a)*d,6,Math.sin(a)*d,3,12,3,C.obs); }
  const pl = person(); pl.scale.setScalar(2); pl.position.set(10,.5,10); G.add(pl);
  const rings = [], add = (r, col, op=.9, cx=0, cz=0) => { const l = ringLine(G, r, col, 1, op, 160); l.position.set(cx,0,cz); rings.push(l); return l; };
  const roost = add(80,'#ff9ae6');
  home.sats.forEach(([x,z]) => { const ex = (x - home.cx)*8, ez = (z - home.cz)*8; const m = new TH.Mesh(new TH.CircleGeometry(96, 24), new TH.MeshBasicMaterial({color:W.bcol(C.es), side:TH.DoubleSide})); m.rotation.x = -Math.PI/2; m.position.set(ex,0,ez); G.add(m); });
  const satBand = ringBand(G, 2000, 6000, '#9fd0ff', 0, .12);
  const dom = add(R, '#c58cff');
  // a wild nest past the edge: the stand-in's own if it rolled one, else one at the middle of the allowed band
  const w0 = home.wild[0], wa = w0 ? Math.atan2(w0.z - home.cz, w0.x - home.cx) : .7, wd = w0 ? Math.hypot(w0.x - home.cx, w0.z - home.cz)*8 : R + 1860;
  const wn = V3(Math.cos(wa)*wd, 0, Math.sin(wa)*wd);
  disc(G, 1200, '#b04a6a', .2, .35).position.set(wn.x, 0, wn.z); add(1200, '#ff9ab8', .9, wn.x, wn.z);
  const wdot = bx(G, wn.x, 0, wn.z, 1, 1, 1, '#ff9ab8', {glow:1});
  const shelf = ringBand(G, R + 5600, R + 8000, '#cfeff5', .1, .22);
  const kelp = ringBand(G, R + 8000, R + 12000, '#5a4fa8', .1, .25);
  const dots = cl.map(c => { const m = bx(G,c.ex,0,c.ez,1,1,1,'#ff7ad9',{glow:1}); disc(G, c.dom*8, '#7b4f8c', -.5, .25).position.set(c.ex,0,c.ez); return m; });
  const far = bx(G, 140000, 0, -140000, 1, 1, 1, '#2fd0b0', {glow:1}); const trip = line(G,'#2fd0b0'); setLine(trip, V3(0,0,0), far.position);
  const hud = {t:' ', hud:true};
  const Zk = [[0,1.6],[3.5,2.4],[7,110],[11,200],[15,320],[19,480],[23,1100],[27,1500],[31,4600],[38,4600]];
  const Zof = t => { if (t <= Zk[0][0]) return Zk[0][1]; for (let i=1;i<Zk.length;i++){ const a = Zk[i-1], b = Zk[i]; if (t <= b[0]){ const u = ss((t-a[0])/(b[0]-a[0])); return Math.pow(10, lerp(Math.log10(a[1]), Math.log10(b[1]), u)); } } return Zk[Zk.length-1][1]; };
  const P = (x,y,z,Z) => V3(x/Z, y, z/Z);
  return {scene:s, cam:{fov:45}, labels:[{t:'',p:V3(),hide:true},{t:'',p:V3(),hide:true},{t:'',p:V3(),hide:true},{t:'',p:V3(),hide:true},hud],
    film:{dur:38, steps:[
      [0,'Start on the Eyrie. The Roost, the dragon’s inner ground, reaches 80 blocks round the perch.'],
      [3.5,'A satellite island is 96 blocks across its radius, and the first walk is to its Eyrie: 2,000 to 6,000 blocks.'],
      [11,'The domain reaches past the farthest satellite: up to about 8,000 blocks from the Eyrie. Past that edge, life fades to nothing.'],
      [15,'Just outside, about 1,300 to 2,500 blocks past the edge, a wild dragon may keep its nest, with a domain of 1,200 of its own.'],
      [19,'Crystal Shelf and Kelp Forest patches can turn up anywhere along the way, in a domain or out in the Wastes.'],
      [23,'Neighbouring Eyries are 32,000 blocks apart, with about 16,000 blocks of Wastes between domains.'],
      [27,'And a Lattice trip through a First well, to a locked star, crosses 200,000 blocks or more in 18 seconds. On foot that is over 12 hours.']],
      cam(){ return {p:V3(0,62,70), t:V3(0,0,0)}; }},
    update(T){ const t = this.ft, L = this.labels, Z = Zof(t);
      G.scale.set(1/Z, 1/Z, 1/Z);
      const big = Z*1.4; dots.forEach(d => d.scale.setScalar(big)); wdot.scale.setScalar(big); far.scale.setScalar(big*1.4);
      trip.visible = t > 27;
      L.forEach((l,i) => { if (i < 4) l.hide = true; });
      const show = (i, txt, x, z) => { L[i].hide = false; L[i].t = txt; L[i].p.copy(P(x, 0, z, Z)).add(V3(0,3,0)); };
      let span = 80;
      if (t < 3.5){ show(0,'The Roost · 80',80*.7,-80*.7); span = 80; }
      else if (t < 11){ const [sx,sz] = home.sats[0]; show(0,'Satellite · 2,000–6,000 out', (sx-home.cx)*8, (sz-home.cz)*8); show(1,'Eyrie',0,0); span = 6000; }
      else if (t < 15){ show(0,`Domain edge · ${fmt(R)}`, R*.7, -R*.7); span = R; }
      else if (t < 19){ show(0,'Wild nest · domain 1,200', wn.x, wn.z); show(1,'Domain edge', -R*.7, R*.7); span = Math.round(wd + 1200); }
      else if (t < 23){ show(0,'Crystal Shelf: anywhere', -(R + 6800)*.7, -(R + 6800)*.7); show(1,'Void Kelp Forest: anywhere', (R + 10000)*.7, (R + 10000)*.7); span = R + 8000; }
      else if (t < 27){ const n = cl.find(c => c.i === 1 && c.j === 0); show(0,'Next Eyrie · ~32,000', n.ex, n.ez); show(1,'Wastes',(n.ex)*.5, n.ez*.5 + 3000); span = 32000; }
      else { show(0,'You drink here', 0, 0); show(1,'200,000 blocks on', far.position.x, far.position.z); span = 200000; }
      hud.t = `${fmt(span)} blocks · on foot ${walkTime(span)}`;
    }};
};

// Coordinates in three dimensions, side by side
SC.intro_sc_conv = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#0d0a16'); lights(s,.85,.7);
  const cl = latticeOf(SEED, 4000, -3, 3), K = 1000;
  const lay = (y, r, col, op) => { const m = disc(s, r, col, y, op); return m; };
  lay(0, 48, '#140c26', .95); lay(14, 6, '#24402a', .95); lay(26, .75, '#5a1f1f', .95);
  cl.forEach(c => { if (Math.hypot(c.cx, c.cz) > 6200) return; ringLine(s, c.dom*8/K, '#c58cff', .05, .8).position.set(c.cx*8/K, 0, c.cz*8/K); disc(s, c.dom*8/K, '#7b4f8c', .02, .3).position.set(c.cx*8/K, 0, c.cz*8/K);
    ringLine(s, c.dom/K, '#9fd0ff', 14.05, .7).position.set(c.cx/K, 0, c.cz/K); bx(s, c.cx/K, 14.2, c.cz/K, .25, .3, .25, C.brick);
    c.wild.forEach(w => { ringLine(s, w.r*8/K, '#ff9ab8', .06, .9).position.set(w.x*8/K, 0, w.z*8/K); disc(s, w.r*8/K, '#b04a6a', .03, .35).position.set(w.x*8/K, 0, w.z*8/K); }); });
  const mk = (col, sz) => bx(s,0,0,0,sz,sz,sz,col,{glow:1}); const mE = mk('#ff7ad9',1.2), mO = mk('#7ce08a',.35), mN = mk('#ff7a5a',.12);
  const l1 = line(s,'#e8e0ff'), l2 = line(s,'#e8e0ff');
  let X = 1400, Z = -900; const hud = {t:' ', hud:true};
  const L = [{t:'',p:V3()},{t:'',p:V3()},{t:'',p:V3()},{t:'Nether',p:V3(-1.6,27,0)},{t:'Overworld',p:V3(-7,15,0)},{t:'End',p:V3(-50,1,0)},hud];
  // every domain, main and wild, in End blocks
  const doms = []; cl.forEach(c => { doms.push({x:c.cx*8, z:c.cz*8, r:c.dom*8, main:true}); c.wild.forEach(w => doms.push({x:w.x*8, z:w.z*8, r:w.r*8, main:false})); });
  const lifeOf = f => f <= .7 ? 1 : f >= 1.05 ? 0 : Math.pow(.5, (f - .7)/.05);
  const where = () => { const ex = X*8, ez = Z*8; let best = null, life = 0, eyrie = Infinity;
    for (const o of doms){ const r = Math.hypot(ex - o.x, ez - o.z), d = r - o.r; if (!best || d < best[0]) best = [d, o]; life = Math.max(life, lifeOf(r/o.r)); if (o.main) eyrie = Math.min(eyrie, r); }
    const d = best[0]; let band;
    if (eyrie < 128) band = 'End Wastes only, round the Eyrie';
    else if (d < 0) band = 'Chorus Grove pockets and any other biome, in their alive look';
    else band = 'any biome but the Chorus Grove, in its quiet look';
    return {d, band, life, c:best[1]}; };
  const place = () => { mE.position.set(X*8/K, .8, Z*8/K); mO.position.set(X/K, 14.3, Z/K); mN.position.set(X/8/K, 26.1, Z/8/K); setLine(l1, mN.position, mO.position); setLine(l2, mO.position, mE.position);
    const w = where(); L[0].t = `Nether ${fmt(X/8)}, ${fmt(Z/8)}`; L[0].p.copy(mN.position).add(V3(0,.5,0)); L[1].t = `Overworld ${fmt(X)}, ${fmt(Z)}`; L[1].p.copy(mO.position).add(V3(0,.8,0));
    L[2].t = `End ${fmt(X*8)}, ${fmt(Z*8)}`; L[2].p.copy(mE.position).add(V3(0,1.6,0));
    hud.t = `Life ${w.life.toFixed(2)} · ${w.d < 0 ? fmt(-w.d) + ' inside' : fmt(w.d) + ' past'} the nearest domain’s edge · can be: ${w.band}`; };
  place();
  return {scene:s, labels:L, cam:{target:V3(0,10,0), dist:90, el:.42, az:.5, min:10, max:200},
    act(a, v){ if (a === 'cx') X = +v; if (a === 'cz') Z = +v; place(); },
    update(T){ mE.rotation.y = T; mO.rotation.y = T; mN.rotation.y = T; }};
};

// The tour: fly across one cluster at its true scale, out to the Void Kelp Forest
SC.intro_sc_tour = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:80, y0:-6, h:30, n:260, seed:301}); s.fog = new TH.Fog('#120a20', 70, 230);
  const U = 50, sea = voidSea(s, 1400, -10, 41, 80); sea.repeat.set(80,80);
  const vb = new VB(), r = rng(12), EY = 80;
  island(vb,0,0,0,5,C.es,1); for (let x=-2;x<=2;x++) for (let z=-2;z<=2;z++){ vb.add(x,1,z,C.pur2); if (Math.abs(x)===2||Math.abs(z)===2) vb.add(x,2,z,C.pur); }
  // the satellite's waystone ring and its arrival court (drawn close: 15 and 30 blocks)
  for (let i=0;i<3;i++){ const a = i/3*Math.PI*2 + .5; vb.add(Math.round(Math.cos(a)*4), 1, Math.round(Math.sin(a)*4), C.brick); vb.add(Math.round(Math.cos(a)*4), 2, Math.round(Math.sin(a)*4), 'end_rod'); }
  for (let k=1;k*64/U < EY-10;k++){ const x = Math.round(k*64/U*1.0) + 4, z = Math.round(Math.sin(k*.7)*1.2); if (k%2) vb.add(x,-1,z,C.es); else { vb.add(x,-1,z,C.es2); vb.add(x+1,-1,z,C.es); } }
  island(vb,EY,0,0,10,sprouts(vb,EY,0,0,.9),2);
  for (let x=-4;x<=4;x++) for (let z=-4;z<=4;z++){ const h = Math.round(Math.max(0, 4.5 - Math.hypot(x,z))); for (let y=1;y<=h;y++) vb.add(EY+x,y,z-3,C.es2); }
  const tops = []; for (let i=0;i<10;i++){ const a = i/10*Math.PI*2 + (hn(i,3,7)-.5)*.5, d = 6 + hn(i,4,7)*2.5; const px = EY + Math.round(Math.cos(a)*d), pz = Math.round(Math.sin(a)*d) - 3; for (let y=1;y<=6+(i%2)*2;y++) vb.add(px,y,pz,C.obs); tops.push(V3(px,7.6+(i%2)*2,pz)); }
  for (let y=1;y<=13;y++) for (const [dx,dz] of [[0,0],[1,0],[0,1],[1,1]]) vb.add(EY+4+dx,y,4+dz, y%5===0 ? C.pur2 : C.pur);
  for (let i=0;i<6;i++){ const a = i/6*Math.PI*2 + .3, d = 40 + r()*80; island(vb, EY + Math.round(Math.cos(a)*d), -1, Math.round(Math.sin(a)*d), 3.5, C.es, 20+i); }
  const EDGE = EY + 160, WN = EDGE + 30, WL = EDGE + 50;
  // a wild dragon's nest: its own small island and domain
  island(vb, WN, -2, -10, 5, C.es, 31); for (let i=0;i<8;i++){ const a = i/8*Math.PI*2; for (let y=-1;y<=2;y++) vb.add(WN + Math.round(Math.cos(a)*3.5), y, -10 + Math.round(Math.sin(a)*3.5), C.obs); }
  // a First well in its Margin: Seeped Sculk round the well
  island(vb, WL, -2, 8, 6, (x,z,n) => n > .55 ? 'seeped_sculk' : C.es, 30); for (let x=-1;x<=1;x++) for (let z=-1;z<=1;z++) vb.add(WL+x,-2,8+z, x||z ? 'void_well' : 'well_heart');
  for (const [x,z] of [[WL-4,5],[WL+4,11],[WL-2,13]]){ for (let y=-1;y<=1;y++) vb.add(x,y,z,'polished_void_slate'); vb.add(x,2,z,'cobbled_void_slate'); }
  for (let i=0;i<26;i++){ const x = EDGE + 12 + r()*260, z = (r()-.5)*90; if (Math.abs(x - WN) < 8 || Math.abs(x - WL) < 8) continue; island(vb, Math.round(x), -2 - Math.round(r()*3), Math.round(z), 2 + r()*4, C.es, 40+i); }
  island(vb, EDGE + 72, -3, -14, 4, C.es, 60); for (let y=-2;y<=6;y++) for (const [dx,dz] of [[-1,0],[1,0],[0,-1],[0,1]]) if (hn(dx,y,dz) > .3) vb.add(EDGE+72+dx,y,-14+dz, hn(dx,y,3) > .5 ? 'void_slate_bricks' : 'void_slate');
  const SH0 = EDGE + 5600/U, KF = EDGE + 8000/U, END = KF + 40;
  for (let i=0;i<14;i++){ const x = Math.round(SH0 + r()*(KF-SH0)), z = Math.round((r()-.5)*60); island(vb, x, -2, z, 3 + r()*2, C.es, 70+i); for (let y=-1;y<=3 + (r()*7|0);y++) vb.add(x, y, z, 'shelf_crystal'); }
  for (let i=0;i<8;i++){ const x = Math.round(KF + 2 + r()*(END - KF - 4)), z = Math.round((r()-.5)*50); island(vb, x, -3, z, 2 + r()*3, C.es, 90+i); }
  vb.build(s);
  const tend = []; for (let i=0;i<40;i++){ const x = KF + 2 + r()*(END - KF), z = (r()-.5)*70; tend.push(bx(s, x, -6, z, .4, 8 + r()*6, .4, 'void_tendril')); }
  const cr = tops.map(p => bx(s,p.x,p.y,p.z,.6,.6,.6,'#ff7ad9',{glow:1}));
  const dm = dome(s, 160, '#c9a8ff', .05); dm.position.set(EY,-6,0);
  const wdm = dome(s, 24, '#ff9ab8', .05); wdm.position.set(WN,-6,-10);
  const clouds = cloudBoxes(s, 220, 150, 16, '#c9a3e0', .14, 5, 14); clouds.forEach(c => c.position.x += EY);
  const dr = dragonModel(); dr.scale.setScalar(.6); s.add(dr);
  const wd = dragonModel(); wd.scale.setScalar(.35); s.add(wd);
  const fs = [0,1].map(i => { const f = firstModel(); f.scale.setScalar(.4); f.position.set(WL - 2 + i*4, -1.5, 6 + i*3); s.add(f); return f; });
  const li = lithModel(); li.scale.setScalar(.7); s.add(li);
  const hud = {t:' ', hud:true};
  const zones = [[0,'Satellite island'],[6,'Stepping stones, every 64 blocks'],[EY-10,'The Eyrie and its Roost'],[EY+20,'Inside the domain, under the storm'],[EDGE-10,'The domain’s edge'],[EDGE+12,'The End Wastes'],[WN-8,'A wild dragon’s nest'],[WL-8,'A First well in its Margin'],[WL+12,'The End Wastes'],[SH0,'The Crystal Shelf'],[KF,'The Void Kelp Forest']];
  const camX = t => kf([[0,-6,0,0],[3,4,0,0],[10,EY-14,0,0],[14,EY+6,0,0],[19,EDGE-12,0,0],[22,WN-14,0,0],[26,WL-12,0,0],[30,EDGE+70,0,0],[34,SH0+4,0,0],[39,KF+6,0,0],[44,KF+16,0,0]],t).x;
  return {scene:s, cam:{fov:55}, labels:[{t:'',p:V3(),hide:true},{t:'Domain edge',p:V3(EDGE,12,-30),hide:true},{t:'Wild nest',p:V3(WN,9,-10),hide:true},{t:'First well',p:V3(WL,6,8),hide:true},hud],
    film:{dur:44, steps:[
      [0,'A tour of one cluster at its true scale. You start where the waystone put you: a satellite island, 4,000 blocks from its Eyrie.'],
      [3,'Stepping stones lead toward the Eyrie, one every 64 blocks.'],
      [10,'The Eyrie: the Spire, scattered pillars, the nest on its hill, the dragon. Its domain reaches 8,000 blocks on every side, under the storm.'],
      [19,'At the edge the dome shimmers and life fades to nothing. The Wastes begin.'],
      [22,'About 1,500 blocks out, a wild dragon on its own island, with a small domain of its own.'],
      [26,'A First well stands in its Margin, 112 blocks round: Seeped Sculk, cairns, the First.'],
      [30,'Out in the Wastes the islands thin out and roughen: shears, spires, Decaying City stumps, Lith ferries.'],
      [34,'A Crystal Shelf patch: crystal spires and low-gravity Drift fields. It could as well have stood inside the domain.'],
      [39,'Then a Void Kelp Forest: tendrils hanging into the void. From the satellite on foot, that is well over an hour.']],
      cam(t){ const x = camX(t), h = t < 10 ? 8 : t < 19 ? 22 : 12; return {p:V3(x - 16, h, 26), t:V3(x + 10, 0, 0)}; }},
    update(T){ const t = this.ft, L = this.labels, x = camX(t) + 10;
      sea.offset.set(T*.003, T*.002);
      const a = T*.25; dr.position.set(EY + Math.cos(a)*9, 12, Math.sin(a)*9 - 3); dr.lookAt(EY + Math.cos(a+.2)*9, 12, Math.sin(a+.2)*9 - 3); dr.userData.anim(T);
      const b = T*.35; wd.position.set(WN + Math.cos(b)*6, 6, -10 + Math.sin(b)*6); wd.lookAt(WN + Math.cos(b+.2)*6, 6, -10 + Math.sin(b+.2)*6); wd.userData.anim(T);
      cr.forEach((c,i) => c.rotation.set(T+i, T*1.3, 0)); fs.forEach(f => f.userData.anim(T));
      const u = (Math.sin(T*.15)+1)/2; li.position.set(EDGE + 90 + u*40, -4, 10 - u*20); li.userData.anim(T);
      tend.forEach((m,i) => m.rotation.z = Math.sin(T*.6 + i)*.06);
      let z = zones[0][1]; for (const [zx, name] of zones) if (x >= zx) z = name;
      const end = Math.max(0, x*U); hud.t = `${z} · ${fmt(end)} blocks · on foot ${walkTime(end)}`;
      L[1].hide = !(t > 17 && t < 22); L[2].hide = !(t > 21 && t < 26.5); L[3].hide = !(t > 25 && t < 30);
    }};
};

// The race: 48,000 blocks, every way across
SC.intro_sc_race = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#0b0716'); lights(s,.85,.8);
  const LEN = 40, lanes = [['Walking',4.317,'#3d7fd0'],['Sprinting',5.612,'#3fa35a'],['Elytra with rockets, outside domains',30,'#b9c7cf'],['The Lattice, through a First well',0,'#2fd0b0'],['A Rift Gate pair, once placed',-1,'#b77dff']];
  const vb = new VB(); lanes.forEach((_,i) => { for (let x=0;x<=LEN;x++) vb.add(x, 0, i*4, (x>>2)%2 ? C.es : C.es2); }); vb.build(s);
  const ps = lanes.map(([n,v,c],i) => { const p = person(c); p.position.set(0,.5,i*4); p.rotation.y = Math.PI/2; s.add(p); const f = flag(c); f.position.set(LEN,.5,i*4-1.2); s.add(f); return p; });
  const wings = [-1,1].map(sx => { const w = bx(ps[2],sx*.9,1.2,-.2,1.6,.06,1,'#b9c7cf',{op:.7}); w.rotation.z = sx*.2; return w; });
  const gA = riftGate(s, 1.5, 1.4, 16+1.6, 0), gB = riftGate(s, LEN-1.5, 1.4, 16+1.6, 0); gA.userData.set(true,false); gB.userData.set(true,false);
  const fx = burst(s,'#b77dff'), fx2 = burst(s,'#2fd0b0');
  const trail = Array.from({length:10}, () => bx(s,0,0,0,.3,.3,.3,'#ffe6a0',{glow:1,op:.7}));
  const L = lanes.map(() => ({t:'', p:V3(), al:1})); const hud = {t:' ', hud:true}; L.push(hud);
  const D = 48000;
  const sim = t => t < 2 ? 0 : Math.pow(10, lerp(0, Math.log10(12500), cl01((t-2)/24)));
  const done = (i, S) => { const v = lanes[i][1]; if (v === -1) return S > 0 ? 1 : 0; if (v === 0) return ss(cl01(S/18)); return Math.min(1, S*v/D); };
  const tot = i => { const v = lanes[i][1]; return v === -1 ? 'one pearl, instant' : v === 0 ? '18 s' : clock(D/v); };
  return {scene:s, cam:{fov:50}, labels:L,
    film:{dur:30, steps:[
      [0,'Take 48,000 End blocks, about an Eyrie and a half. Here is every way over it, on a clock that speeds up as it runs.'],
      [2.5,'A Rift Gate pair you have already placed: one pearl, and you are there.'],
      [4,'The Lattice: lock a star through First-sight and step into a First well. A 2-second hold, then a 16-second flight: 18 seconds.'],
      [12,'An elytra with rockets manages about 30 blocks a second, and only where no Chain Post grounds it: about 27 minutes.'],
      [19,'On foot it is over two hours sprinting, and over three walking.'],
      [26.5,'The End is fast only through its networks, never on foot.']],
      cam(t){ return {p:kf([[0,14,40,46],[12,20,46,50],[30,20,48,52]],t), t:kf([[0,16,0,8],[12,20,0,8],[30,20,0,8]],t)}; }},
    update(T){ const t = this.ft, S = sim(t);
      ps.forEach((p,i) => { const k = done(i, S); p.position.x = k*LEN; p.userData.walk(T, k > 0 && k < 1 && i < 2); if (i === 2) p.position.y = .5 + (k > 0 && k < 1 ? 2.5 : 0); if (i === 4) p.visible = !(t > 1.8 && t < 2.3); if (i === 4 && S > 0) p.position.x = LEN-2.5;
        L[i].p.set(0, 2.2, i*4 - 1.6); L[i].t = `${lanes[i][0]} · ${k >= 1 ? tot(i) + ' ✓' : clock(S)}`; });
      wings.forEach(w => w.visible = true);
      showBurst(fx, V3(LEN-2.5, 1.5, 16), (t-2)/.7); showBurst(fx2, V3(LEN, 1.5, 12), (t - 2 - Math.log10(18)/Math.log10(12500)*24)/.8);
      trail.forEach((m,i) => { const q = done(3, sim(t - (i+1)*.03)); m.position.set(q*LEN, 1.2, 12); m.visible = q > 0 && done(3,S) < 1; });
      hud.t = `Elapsed ${clock(S)}`;
    }};
};

// The well road (Dec 20, PRs 325 and 326): step into a First well and the Lattice takes you to a far well the way you face.
// Drawn from above at 1 unit = 50 End blocks; the rings are roadMinHop (768) and roadMaxHop (3,072), the fan is roadConeDegrees (35).
SC.intro_wellroad = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#0b0716'); lights(s,.85,.8);
  const K = 50, WL = {A:[0,0], B:[1240,180], C:[500,-100], D:[2000,-900], E:[3600,200], F:[-900,1400], G:[300,2200]};
  const P = k => V3(WL[k][0]/K, 0, WL[k][1]/K);
  const ground = new TH.Mesh(new TH.CircleGeometry(95, 48), new TH.MeshBasicMaterial({color:'#15101f'})); ground.rotation.x = -Math.PI/2; ground.position.set(10,-.6,8); s.add(ground);
  const wells = {}; Object.keys(WL).forEach(k => { const g = new TH.Group(), p = P(k); g.position.copy(p);
    const rim = new TH.Mesh(new TH.CylinderGeometry(1.6,1.6,.5,16), new TH.MeshBasicMaterial({color:'#2a2238'})); g.add(rim);
    const liq = new TH.Mesh(new TH.CylinderGeometry(1.2,1.2,.55,16), new TH.MeshBasicMaterial({color:'#2fd0b0'})); g.add(liq); g.userData.liq = liq; s.add(g); wells[k] = g; });
  const ringAt = (r, col) => { const m = new TH.Mesh(new TH.RingGeometry(r-.25, r+.25, 96), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:.55, side:TH.DoubleSide})); m.rotation.x = -Math.PI/2; m.position.y = -.4; s.add(m); return m; };
  const r1 = ringAt(768/K, '#9b8fd8'), r2 = ringAt(3072/K, '#9b8fd8');
  const fanGeo = a => new TH.RingGeometry(768/K, 3072/K, 32, 1, a - rad(35), rad(70));
  const fan = new TH.Mesh(fanGeo(0), new TH.MeshBasicMaterial({color:'#2fd0b0', transparent:true, opacity:.16, side:TH.DoubleSide, depthWrite:false})); fan.rotation.x = -Math.PI/2; fan.position.y = -.3; s.add(fan);
  let fanA = 0; const setFan = a => { if (a === fanA) return; fan.geometry.dispose(); fan.geometry = fanGeo(a); fanA = a; };
  const pl = person(); pl.scale.setScalar(2.2); s.add(pl);
  const road = beamMesh(s, '#ffe6a0', .35), fx = burst(s, '#2fd0b0'), fx2 = burst(s, '#2fd0b0');
  const hud = {t:' ', hud:true};
  const L = [{t:'Your well, full', p:V3()},{t:'768 blocks', p:V3()},{t:'3,072 blocks', p:V3()},{t:'', p:V3(), hide:true},{t:'', p:V3(), hide:true}, hud];
  const at = (k, dx=0) => P(k).add(V3(dx, 1.2, 0));
  return {scene:s, cam:{fov:50}, labels:L,
    film:{dur:32, steps:[
      [0,'You stand at a full First well, facing east. Drawn from above, to scale.'],
      [3,'The road looks only at standing wells between 768 and 3,072 blocks away: no short hops.'],
      [7,'Of those, it takes the one closest to the way you face, within 35° either side.'],
      [11,'Step into the liquid. You sink for a moment, and the action bar says “The well pulls you east, about 1,240 blocks”. Crouch or step out to stay.'],
      [15,'A 2-second hold in the Lattice, then an 8-second flight. You land on the far well’s rim, never in it. The well you left stands dry for a day.'],
      [21,'Turn round and step in again. The well you came from would be straight back, so the road skips it and takes the next one in the fan.'],
      [27,'No well in the fan? It takes the nearest one past 768 blocks, any way; with none of those, the nearest well. A star locked through First-sight beats all of it.']],
      cam(t){ return {p:kf([[0,14,105,85],[11,16,110,88],[21,0,115,92],[32,0,115,92]],t), t:kf([[0,16,0,0],[11,18,0,0],[21,2,0,10],[32,2,0,10]],t)}; }},
    update(T){ const t = this.ft;
      const second = t >= 21, from = second ? 'B' : 'A', to = second ? 'F' : 'B', o = P(from);
      r1.position.set(o.x, -.4, o.z); r2.position.set(o.x, -.4, o.z); fan.position.set(o.x, -.3, o.z);
      setFan(second ? Math.PI : 0); fan.visible = (t > 7 && t < 19) || t > 23;
      r1.visible = r2.visible = (t > 3 && t < 19) || t > 22;
      // the sinking and the trip
      const sink = second ? cl01((t-24)/1.5) : cl01((t-11)/1.5), fly = second ? cl01((t-25.5)/1.5) : cl01((t-15)/2.5);
      const p = o.clone().lerp(P(to), ss(fly)); p.y = fly > 0 && fly < 1 ? 6*Math.sin(fly*Math.PI) : 1 - sink*1.6 + (fly >= 1 ? 1.6 : 0);
      if (fly >= 1){ const d = o.clone().sub(P(to)).setY(0).normalize().multiplyScalar(2.6); p.add(d); p.y = 1; }
      pl.position.copy(p); pl.rotation.y = second ? -Math.PI/2 : Math.PI/2; pl.userData.walk(T, false);
      const dryA = t > 13, dryB = t > 25.5; wells.A.userData.liq.visible = !dryA; wells.B.userData.liq.visible = !dryB;
      Object.entries(wells).forEach(([k,g]) => { g.userData.liq.material.color.set(k === to && ((t > 9 && t < 19) || t > 23.5) ? '#ffe6a0' : '#2fd0b0'); });
      road.visible = (t > 9 && t < 17.5) || (t > 23.5 && t < 27); beamBetween(road, o.clone().setY(.8), P(to).setY(.8));
      showBurst(fx, at(from), ((second ? 24 : 11.8) - t)*-1/.8); showBurst(fx2, at(to), (t - (second ? 27 : 17.5))/.8);
      L[0].p.copy(at(from)).add(V3(-6,0,5)); L[0].t = second ? 'Now here; the well you left is skipped' : (dryA ? 'Your well: dry for a day' : 'Your well, full');
      L[1].p.set(o.x + 768/K*.72, .5, o.z - 768/K*.72); L[1].hide = !r1.visible; L[2].p.set(o.x + 3072/K*.72, .5, o.z - 3072/K*.72); L[2].hide = !r2.visible;
      L[3].hide = !(t > 7); L[3].p.copy(at(to)).add(V3(0,2.5,0)); L[3].t = second ? 'Picked: in the fan, 2,460 blocks' : 'Picked: 8° off your facing, 1,240 blocks';
      L[4].hide = !(t > 3 && t < 7); L[4].p.copy(at('C')).add(V3(2,0,3.5)); L[4].t = 'Too near: 510 blocks';
      hud.t = t < 11 ? 'Facing east' : t < 15 ? 'The well pulls you east, about 1,240 blocks' : t < 17.5 ? (t < 15.8 ? 'Lattice · held 2 s' : 'Lattice · flight 8 s') : t < 21 ? 'Out on the rim · the well behind you is dry' : t < 24 ? 'Facing west' : t < 27 ? 'The well pulls you southwest, about 2,460 blocks' : 'Never straight back';
    }};
};

// Turning aside in the Lattice (Dec 20, PR 333): passing wells within latticeSky.wellRange (1,200) are drawn as you go,
// the far end shows its signs (glimpseRange 384), and a gaze held on a nearer well plus a jump bends the trip to it.
// Drawn from above at 1 unit = 50 End blocks.
SC.intro_divert = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#0b0716'); lights(s,.85,.8);
  const K = 50, WL = {S:[0,0], T:[3000,0], A:[700,650], B:[1250,-900], D:[2100,-500], E:[2550,800], F:[3900,-700], G:[-800,500]};
  const P = k => V3(WL[k][0]/K, 0, WL[k][1]/K);
  const ground = new TH.Mesh(new TH.CircleGeometry(95, 48), new TH.MeshBasicMaterial({color:'#15101f'})); ground.rotation.x = -Math.PI/2; ground.position.set(30,-.6,0); s.add(ground);
  const wells = {}; Object.keys(WL).forEach(k => { const g = new TH.Group(); g.position.copy(P(k));
    const rim = new TH.Mesh(new TH.CylinderGeometry(1.6,1.6,.5,16), new TH.MeshBasicMaterial({color:'#2a2238'})); g.add(rim);
    const liq = new TH.Mesh(new TH.CylinderGeometry(1.2,1.2,.55,16), new TH.MeshBasicMaterial({color:'#1d5a52'})); g.add(liq); g.userData.liq = liq;
    const fig = new TH.Group(); [[-.5,0,.2],[.4,.3,-.3],[.1,.7,.4]].forEach(q => { const st = new TH.Mesh(new TH.SphereGeometry(.32,8,6), new TH.MeshBasicMaterial({color:'#5fe3c8', transparent:true, opacity:.8})); st.position.set(...q); fig.add(st); });
    fig.visible = false; g.add(fig); g.userData.fig = fig; s.add(g); wells[k] = g; });
  const range = new TH.Mesh(new TH.RingGeometry(1200/K - .2, 1200/K + .2, 96), new TH.MeshBasicMaterial({color:'#5fe3c8', transparent:true, opacity:.45, side:TH.DoubleSide})); range.rotation.x = -Math.PI/2; s.add(range);
  const glim = new TH.Mesh(new TH.RingGeometry(384/K - .15, 384/K + .15, 64), new TH.MeshBasicMaterial({color:'#ffe6a0', transparent:true, opacity:.5, side:TH.DoubleSide})); glim.rotation.x = -Math.PI/2; glim.position.copy(P('T')).setY(-.35); s.add(glim);
  const city = new TH.Mesh(new TH.BoxGeometry(1.2,3,1.2), new TH.MeshBasicMaterial({color:'#6b4f8f'})); city.position.copy(P('T')).add(V3(4.5,1.5,-3)); s.add(city);
  const signs = ['#b48cff','#c0404a'].map(c => { const m = new TH.Mesh(new TH.SphereGeometry(.45,10,8), new TH.MeshBasicMaterial({color:c})); s.add(m); return m; });
  const pl = person(); pl.scale.setScalar(2.2); s.add(pl);
  const road = beamMesh(s, '#ffe6a0', .3), gaze = beamMesh(s, '#5fe3c8', .12), fx = burst(s, '#2fd0b0'), fx2 = burst(s, '#ffe6a0');
  const hud = {t:' ', hud:true};
  const L = [{t:'Start well', p:V3()},{t:'Bound for: 3,000 blocks', p:V3()},{t:'Seen: within 1,200 blocks', p:V3(), hide:true},{t:'', p:V3(), hide:true},{t:'An End City', p:V3(), hide:true}, hud];
  // the first leg runs t 5..27 at an even pace; the jump at 18.5 starts a new leg to D, landing at 22.5
  const JUMP = 18.5, LAND = 22.5, leg1 = t => P('S').lerp(P('T'), cl01((t-5)/22));
  return {scene:s, cam:{fov:50}, labels:L,
    film:{dur:32, steps:[
      [0,'You step into a well. With no star locked, the road binds you for a far well 3,000 blocks east. Drawn from above, to scale.'],
      [4,'A 2-second hold, then the flight. Every half second the server finds the standing wells within 1,200 blocks of where you are, at most 24.'],
      [7,'Each is drawn as a small dim teal figure, a quarter the size of the bound one. They rise from the horizon as you near them, sweep past and sink behind.'],
      [10,'The far end shows what lies within 384 blocks of it: each sign adds a coloured star to the bound figure. “First Margin well, by an End City.”'],
      [14,'Hold your gaze within 6° of a passing well for half a second. Its figure lights, and the action bar says “Jump to come out at this well”.'],
      [JUMP,'Jump. The trip turns aside from where you are: a new leg, timed afresh, with no new hold. You land on that well’s rim, 4 blocks out.'],
      [24,'Only a well nearer than where you are bound can be picked, never one within 48 blocks of where you began or where you are bound. At most two a trip, and no well is drained by it.']],
      cam(t){ return {p:kf([[0,28,112,80],[14,36,110,78],[32,36,110,78]],t), t:kf([[0,30,0,2],[14,36,0,2],[32,36,0,2]],t)}; }},
    update(T){ const t = this.ft;
      const D = P('D'), at = leg1(Math.min(t, JUMP)), jp = leg1(JUMP), u = cl01((t-JUMP)/(LAND-JUMP));
      let v = t < JUMP ? at : jp.clone().lerp(D, ss(u));
      if (t >= LAND){ v = D.clone().add(jp.clone().sub(D).setY(0).normalize().multiplyScalar(2.6)); }
      const flying = t > 5 && t < LAND;
      pl.position.copy(v).setY(flying ? 3 + (t > JUMP && t < JUMP + .6 ? 1.6*Math.sin((t-JUMP)/.6*Math.PI) : 0) : 1);
      pl.rotation.y = t < JUMP ? Math.PI/2 : Math.atan2(D.x - jp.x, D.z - jp.z); pl.userData.walk(T, false);
      range.visible = flying; range.position.set(v.x, -.4, v.z);
      Object.entries(wells).forEach(([k,g]) => { const d = g.position.distanceTo(V3(v.x,0,v.z))*K, seen = flying && d <= 1200 && k !== 'S' && k !== 'T';
        g.userData.fig.visible = seen; g.userData.fig.position.y = 1.5 + 4*(1 - d/1200);
        const lit = k === 'D' && t > 15 && t < LAND + 1;
        g.userData.fig.children.forEach(c => c.material.color.set(lit ? '#ffe6a0' : '#5fe3c8'));
        g.userData.liq.material.color.set(k === 'S' && t > 4 ? '#2a2238' : seen || k === 'T' ? '#2fd0b0' : '#1d5a52'); });
      const bound = t < JUMP ? P('T') : D;
      road.visible = flying; beamBetween(road, v.clone().setY(.8), bound.clone().setY(.8));
      gaze.visible = t > 14 && t < JUMP; beamBetween(gaze, pl.position.clone().add(V3(0,1.5,0)), D.clone().setY(2.5));
      glim.visible = t > 10 && t < JUMP; city.visible = true;
      signs.forEach((m,i) => { m.visible = t > 10 + i*.8 && t < JUMP; m.position.copy(P('T')).add(V3(-1 + i*2, 4, 0)); });
      showBurst(fx, P('S').setY(1.2), (t - 4)/.8); showBurst(fx2, D.clone().setY(1.2), (t - LAND)/.8);
      L[0].p.copy(P('S')).add(V3(-2,2,5)); L[1].p.copy(P('T')).add(V3(0,6.5,0)); L[1].t = t > 10 ? 'First Margin well, by an End City' : 'Bound for: 3,000 blocks'; L[1].hide = t > JUMP;
      L[2].hide = !flying; L[2].p.set(v.x, .5, v.z + 1200/K*.8);
      L[3].hide = !(t > 15); L[3].p.copy(D).add(V3(0,6.5,0)); L[3].t = t < JUMP ? 'Held in your gaze · 6°' : t < LAND ? 'The road bends toward the well' : 'Out on its rim';
      L[4].hide = !(t > 10) || t < JUMP; L[4].p.copy(city.position).add(V3(0,3,0));
      hud.t = t < 4 ? 'The well pulls you east, about 3,000 blocks' : t < 5 ? 'Lattice · held 2 s' : t < 14 ? 'Lattice · passing wells' : t < 15 ? 'Looking at a passing well' : t < JUMP ? 'Jump to come out at this well' : t < LAND ? 'The road bends toward the well · diverts 1 of 2' : 'Out on the passing well’s rim';
    }};
};
}
