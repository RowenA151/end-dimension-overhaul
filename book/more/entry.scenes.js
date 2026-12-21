// Scenes for the entry area: WK.SC.<id> = () => ({scene, labels, cam, update, film, picks, ...}) using the kit in window.WK.
// Stronghold clusters (the Threshold Stronghold, the Keeper's dungeon, its Keeper, vault, frame, arrival room and court) and Getting around (the Lith, the
// Drifter, gravity, Dimensional Phase). Every id starts with entry_.
{
const W = window.WK;
const {blk, bcol, btex, bgeo, pfx} = W;
const {TH, C, rng, hn, M, bx, VB, island, lights, V3, kf, seg, person, burst, showBurst, clock, atmos, itemModel, beamMesh, beamBetween, pickScene, dragonModel, postModel, cloudBoxes, chorusPlant, mitesModel} = W;

// ---------- shared helpers ----------
// The GeckoLib sampler from world.js (not exported), so a scene can pose the mod's own models.
function mobSample(k, t){
  if (k.length === 1 || t <= k[0][0]) return k[0][1];
  const z = k[k.length-1]; if (t >= z[0]) return z[1];
  let i = 0; while (k[i+1][0] < t) i++;
  const a = k[i], b = k[i+1], p0 = (k[i-1] || a)[1], p3 = (k[i+2] || b)[1], u = (t - a[0])/(b[0] - a[0]), u2 = u*u, u3 = u2*u;
  if (a[2] === 2) return a[1];
  if (a[2] === 1 || b[2] === 1) return a[1].map((x,j) => x + (b[1][j] - x)*u);
  return a[1].map((x,j) => .5*(2*x + (-p0[j] + b[1][j])*u + (2*p0[j] - 5*x + 4*b[1][j] - p3[j])*u2 + (-p0[j] + 3*x - 3*b[1][j] + p3[j])*u3));
}
// A creature on its real model. r.g faces +Z; r.pose(anim, t) plays one animation at time t (loops loop, one-shots hold).
function rig(id, sc=1, fallback){
  const g = new TH.Group(), holder = new TH.Group(), root = new TH.Group();
  holder.rotation.y = Math.PI; root.scale.setScalar(sc/16); holder.add(root); g.add(holder);
  let fb = null; if (fallback){ fb = fallback(); g.add(fb); }
  const r = {g, M:null, a:null, t:0, show(n, on){ if (r.M && r.M.bones[n]) r.M.bones[n].visible = on; },
    pose(name, t){
      r.a = name; r.t = t; if (!r.M) return;
      const B = r.M.bones;
      for (const n in B){ const q = B[n], s = r.M.rest[n]; q.position.copy(s.p); q.rotation.copy(s.r); q.scale.set(1,1,1); }
      const a = r.M.D.anims.find(x => x.n === name); if (!a) return;
      const tm = a.loop === 'loop' ? t % a.len : Math.min(Math.max(0,t), a.len), rad = TH.MathUtils.degToRad;
      for (const b of a.bones){
        const q = B[b.n]; if (!q) continue;
        if (b.ch.rotation){ const v = mobSample(b.ch.rotation, tm); q.rotation.x += rad(v[0]); q.rotation.y += rad(v[1]); q.rotation.z += rad(v[2]); }
        if (b.ch.position){ const v = mobSample(b.ch.position, tm); q.position.x += v[0]; q.position.y += v[1]; q.position.z += v[2]; }
        if (b.ch.scale){ const v = mobSample(b.ch.scale, tm); q.scale.set(Math.max(v[0],1e-4), Math.max(v[1],1e-4), Math.max(v[2],1e-4)); }
      }
    }};
  W.mobLoad(id, D => { if (!D) return; r.M = W.mobBuild(D, id, root); r.M.D = D; if (fb) fb.visible = false; if (r.onload) r.onload(r); r.pose(r.a || D.anims[0].n, r.t); });
  return r;
}
// Which animation is playing at t: list of [start, name]; returns [name, time since it started].
function track(list, t){ let k = list[0]; for (const e of list) if (t >= e[0]) k = e; return [k[1], t - k[0]]; }
// A value keyed over time: [[t, v], ...], smooth between keys.
function kv(keys, t){ return kf(keys.map(([a,v]) => [a,v,0,0]), t).x; }
const face = (o, from, to) => { o.rotation.y = Math.atan2(to.x - from.x, to.z - from.z); };
function ringMesh(s, col, r0, r1, op=.6){ const m = new TH.Mesh(new TH.RingGeometry(r0, r1, 48), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:op, side:TH.DoubleSide, depthWrite:false, blending:TH.AdditiveBlending})); m.rotation.x = -Math.PI/2; s.add(m); return m; }
function discMesh(s, col, r, op=.3){ const m = new TH.Mesh(new TH.CircleGeometry(r, 48), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:op, side:TH.DoubleSide, depthWrite:false})); m.rotation.x = -Math.PI/2; s.add(m); return m; }
function glowBall(s, col, r=.3){ const m = new TH.Mesh(new TH.SphereGeometry(r, 12, 8), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:.9, depthWrite:false, blending:TH.AdditiveBlending})); s.add(m); return m; }
function line(s, col){ const l = new TH.Line(new TH.BufferGeometry().setFromPoints([V3(),V3()]), new TH.LineBasicMaterial({color:col})); s.add(l); l.set = (a,b) => { const p = l.geometry.attributes.position.array; p[0]=a.x;p[1]=a.y;p[2]=a.z;p[3]=b.x;p[4]=b.y;p[5]=b.z; l.geometry.attributes.position.needsUpdate = true; l.geometry.computeBoundingSphere(); }; return l; }
// A length of the game's chain block (its own model, texture repeated down its length), centred, along y.
const CHM = {};
function chainRod(g, len=1, x=0, y=0, z=0){
  const k = len.toFixed(2); if (!CHM[k]){ const geo = bgeo('chain').geo.clone(), uv = geo.attributes.uv; for (let i=0;i<uv.count;i++) uv.setY(i, 1 - (1 - uv.getY(i))*len); geo.scale(1, len, 1); CHM[k] = geo; }
  const m = new TH.Mesh(CHM[k], new TH.MeshLambertMaterial({map:btex('v:chain', 1), alphaTest:.5, side:TH.DoubleSide})); m.position.set(x,y,z); g.add(m); return m;
}
// A chain drawn as links between two points: lengths of the real chain, each laid along its own z so lookAt aims it.
function chainLinks(s, n=14){ const L = []; for (let i=0;i<n;i++){ const h = new TH.Group(); chainRod(h, .55).rotation.x = Math.PI/2; s.add(h); L.push(h); } L.set = (a,b,u=1) => { const d = b.clone().sub(a); L.forEach((m,i) => { const k = (i+.5)/n; m.visible = k <= u; m.position.copy(a).addScaledVector(d,k); m.lookAt(b); }); }; L.hide = () => L.forEach(m => m.visible = false); return L; }
function tearsSea(s, y=0, size=220, rep=12){
  const oc = document.createElement('canvas'); oc.width = oc.height = 64; const ox = oc.getContext('2d'), rr = rng(9);
  for (let i=0;i<64;i++) for (let j=0;j<64;j++){ const v = rr(); ox.fillStyle = v > .985 ? '#8b6fd8' : `hsl(258,45%,${8+v*9}%)`; ox.fillRect(i,j,1,1); }
  const ot = new TH.CanvasTexture(oc); ot.wrapS = ot.wrapT = TH.RepeatWrapping; ot.repeat.set(rep,rep); ot.magFilter = TH.NearestFilter;
  const sea = new TH.Mesh(new TH.PlaneGeometry(size,size), new TH.MeshBasicMaterial({map:ot})); sea.rotation.x = -Math.PI/2; sea.position.y = y; s.add(sea);
  (s.userData.tick = s.userData.tick || []).push(T => ot.offset.set(T*.004, T*.002));
  return sea;
}
function pixTex(w, h, draw){ const c = document.createElement('canvas'); c.width = w; c.height = h; const x = c.getContext('2d'); draw(x, w, h); const t = new TH.CanvasTexture(c); t.magFilter = t.minFilter = TH.NearestFilter; t.generateMipmaps = false; return t; }
function plane(s, tex, w, h, o={}){ const m = new TH.Mesh(new TH.PlaneGeometry(w, h), new TH.MeshBasicMaterial({map:tex, transparent:!!o.tr, side:TH.DoubleSide, depthWrite:!o.tr})); s.add(m); return m; }
// One sprite of a real particle (the Eye of Ender's portal trail and the like); .material.opacity works as before.
function spark(s, col='#c58cff', kind='portal', size=.35){ const ks = window.BLK.particles[kind]; const m = new TH.Sprite(new TH.SpriteMaterial({map:btex(ks[Math.min(ks.length-1,2)]), color:col, transparent:true, opacity:.9, depthWrite:false, blending:TH.AdditiveBlending})); m.scale.setScalar(size); s.add(m); return m; }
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
// Piece coordinates: x 0..22 across, z 0..47 inward from the stair, y 0..16 up from the floor. Drawn cut away: no roof,
// and the walls on the +x side are kept two blocks high so the camera can look in.
function ruinVB(vb, o={}){
  const B = C.es, B2 = 'end_stone_bricks', OB = C.obs, PU = C.pur, PI = C.pur2;
  const wall = (x,y,z) => vb.add(x,y,z, hn(x,y,z) > .62 ? B2 : B);
  const room = (x0,y0,z0,x1,y1,z1, cut) => { for (let x=x0;x<=x1;x++) for (let z=z0;z<=z1;z++) for (let y=y0;y<=y1;y++){ const e = x===x0||x===x1||z===z0||z===z1; if (y===y0) vb.add(x,y,z,B); else if (e && !(x===x1 && y > 2 && cut) && !(z===z0 && z0>0 && x>=10 && x<=12 && y<=3) && !(z===z1 && x>=10 && x<=12 && y<=3)) wall(x,y,z); } };
  // stair
  for (let z=0;z<=14;z++){ const f = Math.max(0, 14-z); for (let y=Math.max(0,f-1); y<=f+5; y++){ wall(9,y,z); if (y <= f+1) wall(13,y,z); } vb.add(10,f,z,B2); vb.add(11,f,z,B2); vb.add(12,f,z,B2); if (z%4===2) vb.add(11,f+4,z,'end_rod'); }
  // hall
  room(1,0,15,21,9,31, true);
  for (let x=2;x<=20;x++) for (let z=16;z<=30;z++) vb.add(x,0,z,(x+z)%2===0 ? OB : B);
  for (const [cx,cz] of [[5,19],[17,19],[5,27],[17,27]]){ for (let x=cx;x<=cx+1;x++) for (let z=cz;z<=cz+1;z++) for (let y=1;y<=8;y++) vb.add(x,y,z, y%3===0 ? PU : PI); vb.add(cx,6,cz-1,'end_rod'); vb.add(cx,6,cz+2,'end_rod'); }
  // vault room
  room(6,0,31,16,6,37, true);
  for (let x=7;x<=15;x++) for (let z=32;z<=36;z++) vb.add(x,0,z,PU);
  for (let x=9;x<=13;x++) for (let y=1;y<=4;y++){ if (x>=10 && x<=12 && y<=3) continue; vb.add(x,y,36.6,PU); }
  for (let x=10;x<=12;x++) vb.add(x,4,36.4,OB);
  vb.add(10,1,36,PI); vb.add(12,1,36,PI); vb.add(10,2,35,'end_rod'); vb.add(12,2,35,'end_rod');
  // frame room
  room(6,0,37,16,7,47, true);
  for (let x=7;x<=15;x++) for (let z=38;z<=46;z++) vb.add(x,0,z,OB);
  vb.add(7,5,38,'end_rod'); vb.add(15,5,46,'end_rod');
  // surface over the stair top
  if (o.surface !== false) for (let x=-4;x<=26;x++) for (let z=-10;z<=2;z++){ if (x>=9 && x<=13 && z>=-1) continue; vb.add(x,15,z,C.grass); vb.add(x,14,z,C.dirt); }
}
// The Keeper's hall alone, centred: the Keeper's post at (0, .5, 0), the stair door at z -8, the vault door at z +8.
function hallVB(vb){
  // KeeperDungeonPiece: end stone bricks (cracked and mossy in patches), an obsidian checker floor, purpur pillars banded with obsidian
  const B = 'end_stone_bricks', B2 = 'cracked_end_stone_bricks', OB = C.obs, PI = C.pur2, PU = C.obs;
  for (let x=-10;x<=10;x++) for (let z=-8;z<=8;z++){
    const e = Math.abs(x)===10 || Math.abs(z)===8;
    vb.add(x,0,z, e ? B : ((x+z)%2===0 ? OB : B));
    if (!e) continue;
    const door = Math.abs(x) <= 1 && Math.abs(z) === 8;
    const hmax = x === 10 || z === -8 ? 2 : 9;
    for (let y=1;y<=hmax;y++) if (!(door && y <= 3)) vb.add(x,y,z, hn(x,y,z) > .8 ? B2 : hn(z,x,y) > .84 ? 'mossy_end_stone_bricks' : B);
  }
  for (const [cx,cz] of [[-6,-4],[6,-4],[-6,4],[6,4]]) for (let x=cx;x<=cx+1;x++) for (let z=cz;z<=cz+1;z++) for (let y=1;y<=8;y++) vb.add(x,y,z, y%3===0 ? PU : PI);
  for (let z=-14;z<=-9;z++){ const f = Math.max(0, -8 - z); for (let x=-1;x<=1;x++) vb.add(x,f,z,B2); for (let y=f;y<=f+2;y++) vb.add(-2,y,z,B); }
}
const PILLARS = [[-5.5,-3.5],[6.5,-3.5],[-5.5,4.5],[6.5,4.5]];
function hangChains(s, seed){ const r = rng(seed); for (let i=0;i<9;i++){ const x = -8 + Math.floor(r()*17), z = -6 + Math.floor(r()*13), len = 1 + Math.floor(r()*4); chainRod(s, len, x, 9.5 - len/2, z); if (i%3 === 0) blk(s,'soul_lantern',x,9 - len,z); } }
function ruinLights(s){ lights(s,.62,.7); const p = new TH.PointLight('#e8dcff', .8, 30); p.position.set(0,8,0); s.add(p); }
// HUD boss bar, as the game draws it: name, notched bar, and the phase.
const PHASES = ['Dormant','Guard','Unbound','Bared Eye'];
const bar = (hp, ph) => { const n = Math.round(hp/10); return `Threshold Keeper  ${'▰'.repeat(n)}${'▱'.repeat(10-n)}  ${Math.round(hp)}% · ${PHASES[ph]}`; };

// ---------- the Keeper fight, start to finish ----------
W.SC.entry_keeper_fight = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#120c1c'); ruinLights(s);
  const vb = new VB(); hallVB(vb); vb.build(s); hangChains(s, 5);
  const K = rig('threshold-keeper', 1, W.keeperModel); s.add(K.g); K.g.position.set(0,.5,0);
  const pl = person(); s.add(pl);
  const sw = itemModel('sword',.05); s.add(sw);
  const sweep = ringMesh(s,'#ff5a4a',4.3,4.5,.8), sweepD = discMesh(s,'#ff5a4a',4.5,.18);
  const slam = ringMesh(s,'#b98cff',4.8,5,.8), slamD = discMesh(s,'#8b5cff',5,.16);
  const pull = chainLinks(s, 20), glare = beamMesh(s,'#fff2c0',.09), eye = glowBall(s,'#bff5e2',.28);
  const hit = burst(s,'#ffffff'), fall = [], drop = [itemModel('trial-key',.07), itemModel('pearl',.04)]; drop.forEach(d => s.add(d));
  for (let i=0;i<10;i++) fall.push(chainRod(s,.6));
  const orbs = []; for (let i=0;i<8;i++) orbs.push(bx(s,0,0,0,.22,.22,.22,'#b8f04a',{glow:1}));
  const hud = {t:'', hud:true}, Lp = {t:'You', p:V3()}, Lk = {t:'', p:V3(), hide:true}, Lx = {t:'', p:V3(), hide:true};
  const KA = [[0,'dormant'],[4,'emerge'],[7,'idle'],[8,'chain_pull'],[9.8,'idle'],[11,'sweep'],[12.4,'vulnerable'],[15.4,'idle'],[16,'hurt'],[16.6,'idle'],[18,'sweep'],[19.2,'sweep'],[20,'vulnerable'],[23,'idle'],[25.5,'sweep'],[26.9,'vulnerable'],[29.6,'hurt'],[30.2,'idle'],[37,'sweep'],[38.4,'vulnerable'],[42,'death']];
  const HP = [[0,100],[9.6,100],[10.6,94],[12.6,94],[15.2,64],[15.9,59],[20.1,59],[22.8,45],[27,45],[29.5,25],[38.5,25],[41.8,0]];
  const PP = [[0,0,3.6,-13],[3,0,.5,-8.6],[4.2,0,.5,-8],[8.3,0,.5,-8],[8.9,0,.5,-3.2],[11.2,0,.5,-3.2],[11.9,0,.5,-5.6],[12.6,0,.5,-5.6],[13.2,0,.5,-2],[17.8,0,.5,-2.2],[18.4,0,.5,-5.8],[20.1,0,.5,-5.8],[20.6,0,.5,-2],[23.3,0,.5,-2.4],[25.6,0,.5,-2.4],[26.2,0,.5,-5.6],[27.1,0,.5,-5.6],[27.6,0,.5,-2],[30.6,0,.5,-2],[31.8,-2,.5,-8],[32.8,-2,.5,-8],[33.8,-9,.5,-6.4],[35.4,-9,.5,-6.4],[36.6,-1,.5,-2.4],[37.2,-1,.5,-2.4],[37.9,-1.5,.5,-5.8],[38.6,-1.5,.5,-5.8],[39.1,-.8,.5,-2],[50,-.8,.5,-2]];
  const SW = [10.2,13.4,13.9,14.4,14.9,15.6,20.8,21.4,22,22.6,27.9,28.4,28.9,29.4,39.4,39.9,40.4,40.9,41.5];
  return {scene:s, cam:{fov:48}, labels:[hud, Lp, Lk, Lx],
    film:{dur:50, steps:[
      [0,'The hall is quiet. The Keeper lies sunk into the floor at its post, and no boss bar shows yet.'],
      [3.6,'Come within 8 blocks, or strike it, and it wakes. The blow that wakes it glances off.'],
      [4.6,'It rises for 2 seconds, invulnerable, and its Shellwards wake with it. The bar shows only to players who have hit it.'],
      [7.2,'Guard. Stand 6 to 16 blocks away and the chain pull yanks you in. It does it every 5 seconds.'],
      [11,'The chain sweep: it stands still and rattles for 1.2 seconds. Step back past 4.5 blocks.'],
      [12.4,'After the sweep its Eye opens for 3 seconds. Every hit now does double damage.'],
      [15.9,'At 60% it sheds its chains: one second of invulnerability, then the Unbound phase.'],
      [18,'Unbound, the sweep comes twice, the second in half the wind-up, before the Eye opens.'],
      [23.4,'It gains the Chain Slam: a ring marks the floor for one second. Anyone standing in it is hurt and thrown up. Jump.'],
      [25.5,'Sweep, step out, punish the opening. No single blow can skip a phase: the Bared Eye is always fought.'],
      [29.6,'At 25% the Eye is bared: it moves a quarter faster and every opening lasts 4.5 seconds.'],
      [31.6,'The Eye’s Glare: a line of light grows toward you for 1.5 seconds and burns only if you are still in sight.'],
      [33.8,'The hall’s banded columns are the cover. Behind one, the Glare hisses out against the stone.'],
      [37,'One more sweep and a long opening finish it.'],
      [42,'It sinks into the floor over 4 seconds. It leaves a Threshold Key for each fighter, 2 to 6 chains, 4 to 10 end stone and 120 XP.']],
      cam(t){
        if (t < 4) return {p:kf([[0,6,9,-20],[4,7,7,-15]],t), t:kf([[0,0,2,-9],[4,0,1.5,-3]],t)};
        if (t < 7.5) return {p:kf([[4,7,5,-12],[7.5,9,7,-13]],t), t:V3(0,2,0)};
        if (t < 31) return {p:kf([[7.5,11,9,-15],[12,13,10,-12],[16,10,11,-15],[20,13,9,-11],[24,12,12,-14],[29,11,10,-14],[31,4,15,-17]],t), t:kf([[7.5,0,1.8,-3],[16,0,2,-2],[31,-2,1.5,-3]],t)};
        if (t < 36) return {p:kf([[31,4,15,-17],[33,-1,17,-17],[36,3,14,-16]],t), t:kf([[31,-3,1.5,-3],[33,-5,1,-4],[36,-1,1.5,-2]],t)};
        return {p:kf([[36,8,8,-12],[42,7,6,-9],[50,6,5,-8]],t), t:kf([[36,0,1.8,-2],[42,0,1.5,0],[50,0,1,0]],t)};
      }},
    update(T){
      const t = this.ft, hp = kv(HP, t), ph = t < 4 ? 0 : t < 15.9 ? 1 : t < 29.6 ? 2 : 3;
      const [an, at] = track(KA, t); K.pose(an, at);
      const p = kf(PP, t); const jump = t > 24.2 && t < 24.9 ? Math.sin((t-24.2)/.7*Math.PI)*1.2 : 0;
      pl.position.set(p.x, p.y + jump, p.z); face(pl, p, V3(0,0,0)); pl.userData.walk(T, kf(PP, t+.05).distanceTo(p) > .01);
      face(K.g, K.g.position, p);
      const swing = SW.some(x => t > x && t < x + .3);
      sw.position.copy(pl.position).add(V3(.25,1.3,.35)); sw.rotation.set(swing ? -1.2 : -.3, pl.rotation.y, .6); sw.visible = t > 4 && t < 42;
      hud.t = t < 6 || t > 46 ? 'The Keeper’s hall' : bar(hp, ph);
      // telegraphs
      const sweepOn = (t > 11 && t < 12.2) || (t > 18 && t < 19.2) || (t > 19.2 && t < 19.8) || (t > 25.5 && t < 26.7) || (t > 37 && t < 38.2);
      const sweepHit = [12.2,19.2,19.8,26.7,38.2].find(x => t > x && t < x + .25);
      sweep.visible = sweepD.visible = sweepOn || !!sweepHit; sweep.position.set(0,.53,0); sweepD.position.set(0,.52,0);
      sweep.material.opacity = sweepHit ? 1 : .5 + Math.sin(T*18)*.3; sweepD.material.opacity = sweepHit ? .5 : .15;
      const slamOn = t > 23.4 && t < 24.4, slamHit = t > 24.4 && t < 24.8;
      slam.visible = slamD.visible = slamOn || slamHit; slam.position.set(0,.54,0); slamD.position.set(0,.53,0); slam.material.opacity = slamHit ? 1 : .5 + Math.sin(T*14)*.3; slamD.material.opacity = slamHit ? .45 : .14;
      const kp = K.g.position.clone().add(V3(0,2.3,0));
      if (t > 8.3 && t < 9) pull.set(kp, pl.position.clone().add(V3(0,1.1,0)), Math.min(1,(t-8.3)/.25)); else pull.hide();
      // the opening: the Eye glows
      const open = (t > 12.4 && t < 15.4) || (t > 20 && t < 23) || (t > 26.9 && t < 29.9) || (t > 38.4 && t < 42);
      eye.visible = open || (ph === 3 && t < 42); eye.position.copy(K.g.position).add(V3(Math.sin(K.g.rotation.y)*.45, 2.35, Math.cos(K.g.rotation.y)*.45)); eye.scale.setScalar(open ? 1 + Math.sin(T*8)*.25 : .7);
      // the Glare: from the Eye toward the player; stops at the pillar it meets
      glare.visible = t > 32.3 && t < 34.1;
      if (glare.visible){ const u = Math.min(1,(t-32.3)/1.5), tgt = pl.position.clone().add(V3(0,1,0)), end = eye.position.clone().lerp(tgt, u);
        const pil = V3(-5.5,end.y,-3.5); if (t > 33.4 && end.distanceTo(eye.position) > pil.distanceTo(eye.position) - 1) end.copy(eye.position.clone().lerp(tgt, (pil.distanceTo(eye.position)-1)/tgt.distanceTo(eye.position)));
        beamBetween(glare, eye.position, end); glare.material.opacity = t > 33.8 ? .95 : .45 + u*.3; }
      showBurst(hit, V3(-4.6,1.6,-3.1), (t-33.8)/.6);
      // chains shed at 60%
      fall.forEach((m,i) => { const u = (t - 15.9 - i*.05)/1.1; m.visible = u > 0 && u < 1.6; m.position.set(Math.cos(i*2.4)*(.6+u*.8), 2.6 - Math.min(1,u)*2 + .3, Math.sin(i*2.4)*(.6+u*.8)); m.rotation.set(u*4+i, i, u*3); });
      // the drops
      const d = Math.min(1, Math.max(0,(t-46)/1.2));
      drop.forEach((m,i) => { m.visible = t > 46; m.position.set(-.6 + i*1.2, .9 + d*.6 + Math.sin(T*2+i)*.1, -.4); m.rotation.y = T; });
      orbs.forEach((m,i) => { const u = Math.max(0, t - 46 - i*.12); m.visible = t > 46 && u < 2.4; const a = i*.8; m.position.set(Math.cos(a)*(1+u*.4) + (p.x - Math.cos(a))*Math.max(0,u-1.4)/1, .8 + Math.sin(u*3)*.3, Math.sin(a)*(1+u*.4) + (p.z - Math.sin(a))*Math.max(0,u-1.4)/1); });
      Lp.p.copy(pl.position).add(V3(0,2.6,0)); Lp.hide = t > 42;
      Lk.hide = !(t > 12.4 && t < 15.4 || t > 20 && t < 23 || t > 26.9 && t < 29.9 || t > 38.4 && t < 42 || t > 15.9 && t < 16.9 || t > 29.6 && t < 30.6);
      Lk.t = t > 15.9 && t < 16.9 ? 'Sheds its chains · invulnerable' : t > 29.6 && t < 30.6 ? 'The Eye is bared · invulnerable' : t > 38.4 ? 'Opening · ×2 damage · 4.5 s' : 'Opening · ×2 damage'; Lk.p.copy(K.g.position).add(V3(0,3.6,0));
      Lx.hide = !(t > 24.3 && t < 25.3 || t > 33.8 && t < 35 || t > 3.6 && t < 6.5 || t > 46);
      Lx.t = t > 46 ? 'Threshold Key' : t > 33.8 ? 'Out of sight: the Glare hisses out' : t > 24 ? 'In the air: the slam misses' : 'Waking: invulnerable for 2 s';
      Lx.p.copy(t > 46 ? V3(-.6,2.6,-.4) : t > 33.8 ? V3(-5.5,9.2,-3.5) : t > 24 ? pl.position.clone().add(V3(0,3.3,0)) : V3(0,4,0));
    }};
};

// ---------- shared props ----------
// The Keeper's vault: the mod's Ruin Vault block, its front toward -z; core is the glow it gives while it opens.
function vaultBlock(s, x, y, z){ const g = new TH.Group(); g.position.set(x,y,z); blk(g,'ruin_vault',0,0,0,{ry:Math.PI}); const core = bx(g,0,0,0,1.08,1.08,1.08,'#ffe7a8',{glow:1,op:.35}); core.material.blending = TH.AdditiveBlending; core.material.depthWrite = false; core.visible = false; g.core = core; s.add(g); return g; }
function chartTex(){ return pixTex(64,64,(x,w,h) => {
  x.fillStyle = '#e9e2b6'; x.fillRect(0,0,w,h); const r = rng(4);
  for (let i=0;i<260;i++){ x.fillStyle = r() > .5 ? '#c9d49a' : '#b9c98a'; x.fillRect(Math.floor(r()*w), Math.floor(r()*h), 2, 2); }
  x.fillStyle = '#8fb0c8'; for (let i=0;i<40;i++) x.fillRect(44+Math.floor(r()*14), 6+Math.floor(r()*12), 2, 2);
  x.strokeStyle = '#8f875a'; x.strokeRect(.5,.5,w-1,h-1);
  for (let i=0;i<6;i++){ const a = i/6*Math.PI*2 + .3, d = 17 + (i%2)*5, px = 32 + Math.cos(a)*d, py = 32 + Math.sin(a)*d; x.fillStyle = '#ffffff'; x.fillRect(px-1.5,py-1.5,3,3); x.fillStyle = '#4a4040'; x.fillRect(px-.5,py-.5,1,1); }
  x.fillStyle = '#c8302a'; for (let k=-3;k<=3;k++){ x.fillRect(32+k-.5,32+k-.5,1.5,1.5); x.fillRect(32+k-.5,32-k-.5,1.5,1.5); }
}); }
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
// Piece coordinates: x 0..22 across, z 0..40 inward from the shaft, y up from the floor; the island's top at y 16.
function dungeonVB(vb){
  // KeeperDungeonPiece: end stone bricks, cracked and mossy in patches; obsidian and crying obsidian; purpur
  const B = 'end_stone_bricks', B2 = 'mossy_end_stone_bricks', CR = 'cracked_end_stone_bricks', OB = C.obs, CO = 'crying_obsidian', PU = C.pur;
  const wall = (x,y,z) => vb.add(x,y,z, hn(x,y,z) > .82 ? CR : hn(z,x,y) > .82 ? B2 : B);
  const room = (x0,z0,x1,z1,h,fl) => { for (let x=x0;x<=x1;x++) for (let z=z0;z<=z1;z++){ const e = x===x0||x===x1||z===z0||z===z1; vb.add(x,0,z, fl ? fl(x,z) : B); if (!e) continue; const hh = (x===x1) ? 2 : h; for (let y=1;y<=hh;y++) wall(x,y,z); } };
  // the island the dungeon is cut into: a rough slab under it, and its top round the shaft
  for (let x=-3;x<=25;x++) for (let z=-4;z<=42;z++){ const r = Math.hypot((x-11)/15, (z-19)/24); if (r > 1) continue; const d = Math.round(3 + (1-r)*6 + hn(x,z,4)*2); for (let k=1;k<=d;k++) vb.add(x,-k,z, hn(x,k,z) > .6 ? C.es2 : C.es); }
  for (let x=1;x<=21;x++) for (let z=-4;z<=6;z++){ if (x>=10 && x<=12 && z>=1 && z<=3) continue; if (Math.hypot(x-11,z-1) > 10) continue; vb.add(x,16,z,C.es); for (let y=12;y<=15;y++) vb.add(x,y,z, hn(x,y,z)>.6?C.es2:C.es); }
  // the broken parapet round the shaft's mouth
  for (let x=9;x<=13;x++) for (const z of [0,4]){ const h = Math.floor(hn(x,z,9)*3); for (let y=17;y<=17+h;y++) wall(x,y,z); }
  for (let z=1;z<=3;z++) for (const x of [9,13]){ const h = Math.floor(hn(x,z,7)*3); for (let y=17;y<=17+h;y++) wall(x,y,z); }
  // the shaft down: walls round x 10..12, z 1..3, a ladder on its back wall
  for (let y=1;y<=15;y++){ for (let z=0;z<=4;z++){ wall(9,y,z); } for (let x=9;x<=13;x++) wall(x,y,0); vb.add(11,y,.06,'ladder'); }
  for (let x=9;x<=13;x++) for (let z=0;z<=4;z++) vb.add(x,0,z,B);
  // corridor and the spawner alcove
  room(9,4,13,14,4); room(13,7,16,11,3); vb.add(15,1,9,'spawner');
  // the hall: banded columns, murals, an obsidian and crying obsidian floor in places
  room(1,15,21,31,10,(x,z) => hn(x,z,3) > .86 ? CO : (x+z)%2 ? B : OB);
  for (const [cx,cz] of [[5,19],[16,19],[5,27],[16,27]]) for (let x=cx;x<=cx+1;x++) for (let z=cz;z<=cz+1;z++) for (let y=1;y<=9;y++) vb.add(x,y,z, y%3===0 ? OB : C.pur2);
  const MU = [["..Q.Q..","..Q.Q..",".PPPPP.",".POCOP.",".PPPPP."],[".PPPPP.","PWOOOWP","POCCCOP","PWOOOWP",".PPPPP."]];
  MU.forEach((m,k) => m.forEach((r,j) => [...r].forEach((c,i) => vb.add(1, 8-j, 17+i+k*8, c==='O'?OB:c==='C'?CO:c==='Q'?C.pur2:c==='W'?'worn_end_stone':c==='P'?PU:C.es))));
  // the reward room
  room(6,31,16,39,6,(x,z) => (x+z)%2 ? PU : C.pur2);
  for (let x=9;x<=13;x++) for (let y=1;y<=4;y++){ if (x>=10 && x<=12 && y<=3) continue; vb.add(x,y,39,PU); }
}
// a builders' urn: the game's decorated pot (drawn: it is a block-entity model), in terracotta
function urn(g, x, y, z, col='terracotta'){ const u = new TH.Group(); bx(u,0,0,0,.7,.6,.7,col); bx(u,0,.38,0,.45,.16,.45,col); bx(u,0,.48,0,.55,.06,.55,col); u.position.set(x,y,z); g.add(u); return u; }
function soulLamp(g, x, y, z){ chainRod(g, 1, x, y+.85, z); blk(g,'soul_lantern',x,y+.05,z); }
W.SC.entry_dungeon = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#140e20'); lights(s,.6,.7); atmos(s,{R:60, y0:-14, h:40, seed:52, biome:'end_wastes'});
  const pt = new TH.PointLight('#cfe8ff', .9, 40); pt.position.set(0,8,0); s.add(pt);
  const g = new TH.Group(); g.position.set(-11,0,-22); s.add(g);
  const vb = new VB(); dungeonVB(vb); vb.build(g);
  for (const [x,z] of [[3,17],[19,17],[3,29],[19,29],[11,23]]) soulLamp(g, x, 8.5, z);
  const K = rig('threshold-keeper', 1, W.keeperModel); K.g.position.set(11,.5,23); K.g.rotation.y = Math.PI; g.add(K.g); K.pose('dormant',0);
  const SW = [[8,17],[14,17]].map(([x,z]) => { const r = rig('shellward', 1, () => { const b = new TH.Group(); bx(b,0,.6,0,1,1,1,'end_stone_bricks'); return b; }); r.g.position.set(x,.5,z); r.g.rotation.y = Math.PI; g.add(r.g); r.pose('dormant',0); return r; });
  const CB = rig('chainbound-crawler', 1, W.crawlerModel); CB.g.position.set(14,.5,10); CB.g.rotation.y = -Math.PI/2; g.add(CB.g);
  const V = vaultBlock(g, 11, 1, 38); [[8,1,36],[14,1,36],[8,1,33],[14,1,33]].forEach(([x,y,z],i) => urn(g,x,y,z));
  const ch = []; const r = rng(7); for (let i=0;i<9;i++){ const x = 3 + Math.floor(r()*17), z = 17 + Math.floor(r()*13), len = 1 + Math.floor(r()*4); ch.push(chainRod(g, len, x, 10.5 - len/2, z)); }
  const pl = person(); g.add(pl);
  const P = [[0,11,17.5,-6],[3,11,17.5,2],[3.5,11,17.5,2],[7,11,.5,2],[9,11,.5,6],[12,12,.5,9],[14,11,.5,14],[17,11,.5,17],[20,11,.5,20],[24,11,.5,30],[27,11,.5,34],[34,11,.5,35]];
  const L = [{t:'A broken parapet on the island’s top', p:V3(0,21,-22)},{t:'The shaft, a ladder down its back', p:V3(4,10,-20)},{t:'Corridor; a Chainbound Crawler spawner in its alcove', p:V3(5,5,-13)},{t:'The Keeper’s hall: four banded columns, murals, soul lanterns', p:V3(-10,13,1)},{t:'The Keeper, sunk into the floor at its post', p:V3(0,4.5,1)},{t:'Shellwards shut at their posts', p:V3(0,3.5,-5)},{t:'Reward room: the Keeper’s vault and four urns', p:V3(0,7,14)},{t:'You', p:V3(), hide:true}];
  return {scene:s, cam:{fov:50}, labels:L,
    film:{dur:36, steps:[
      [0,'A Keeper’s dungeon, far out in the Wastes: an island thick enough to hold it, and a broken parapet on its top.'],
      [3.5,'A shaft drops from the parapet to the dungeon’s floor, at least four blocks of rock over the hall.'],
      [8,'A corridor in cracked end stone brick. Off one side, an alcove with a spawner: Chainbound Crawlers, by default.'],
      [14,'The Keeper’s hall, 19 blocks by 16 and ten high: four banded columns for cover from the Glare, murals of the Eye and the Keeper, chains and soul lanterns.'],
      [18,'Two Shellwards stand shut by the way in. The Keeper lies sunk into the floor in the middle. Nothing moves until you come within 8 blocks.'],
      [24,'Behind the hall, the reward room: the Keeper’s vault, and four of the builders’ urns. No chests, no barrels: nothing in the End opens a screen.'],
      [30,'The vault takes a Threshold Key once from each player. The film after the fight shows what it gives.']],
      cam(t){ return {p:kf([[0,26,40,-50],[4,18,30,-38],[8,22,20,-24],[14,26,22,-8],[19,18,16,-12],[24,22,18,10],[30,16,14,20],[36,26,30,-24]],t), t:kf([[0,0,16,-22],[4,0,10,-20],[8,2,2,-12],[14,0,2,0],[19,0,1,-2],[24,0,1,12],[30,0,1,14],[36,0,4,0]],t)}; }},
    update(T,dt){ const t = this.ft; const p = kf(P, t); pl.position.copy(p); pl.userData.walk(T, kf(P,t+.05).distanceTo(p) > .01 && !(t > 3.5 && t < 7)); face(pl, p, V3(11,p.y,40));
      CB.pose('idle', T); L[7].hide = false; L[7].p.copy(p).add(V3(-11,2.8,-22));
      L.forEach((l,i) => { if (i < 7) l.hide = !((i===0 && t < 4) || (i===1 && t > 3 && t < 8.5) || (i===2 && t > 8 && t < 14) || (i===3 && t > 14 && t < 19) || (i===4 && t > 17 && t < 24) || (i===5 && t > 18 && t < 24) || (i===6 && t > 24)); });
      V.core.visible = t > 30 && Math.sin(T*3) > 0; }
  };
};

// ---------- the arrival court (ArrivalCourtPiece and its three forms) ----------
function courtFloor(vb, form){
  for (let a=-10;a<=10;a++) for (let c=-10;c<=10;c++){ const r = Math.hypot(a-.5,c); if (r > 10.5 + (hn(a,c,3)-.5)*1.6) continue;
    const way = a >= -1 && a <= 2 && r <= 8.5;
    vb.add(a,-1,c, way ? 'void_slate_bricks' : r < 3 ? 'polished_void_slate' : r < 5 ? 'end_stone_bricks' : r < 6 ? C.pur : r < 8 ? (hn(a,c,1)>.5?C.es:'cracked_end_stone_bricks') : 'worn_end_stone');
    const d = Math.round(2 + (10.5-r)*.7 + hn(a,c,5)*2); for (let k=2;k<=d;k++) vb.add(a,-k,c, hn(a,k,c)>.6?C.es2:C.es); }
  // the old frame, fallen flat into the paving
  for (let a=-1;a<=2;a++) for (let c=-2;c<=2;c++) if (a===-1||a===2||c===-2||c===2) vb.add(a,-.6,c,(a===-1||a===2)&&(c===-2||c===2)?'void_slate_bricks':C.obs);
  // the avenue's far end: the Wayfinder stone (obsidian, crying obsidian)
  vb.add(0,0,8,C.obs); vb.add(0,1,8,'crying_obsidian');
  if (form === 'arch'){ for (const a of [-3,4]) for (let y=0;y<=6;y++) vb.add(a,y,0, y%2?C.pur:C.pur2); for (let a=-3;a<=4;a++) vb.add(a,7,0,C.pur); vb.add(-3,8,0,'ochre_froglight'); vb.add(4,8,0,'ochre_froglight'); vb.add(0,8,0,'ochre_froglight'); vb.add(1,8,0,'ochre_froglight'); }
  if (form === 'henge'){ for (let i=0;i<14;i++){ const an = i/14*Math.PI*2, x = Math.round(Math.cos(an)*7.2+.5), z = Math.round(Math.sin(an)*7.2); if (x>=-1 && x<=2 && Math.abs(z) > 5) continue; const broken = hn(i,1,2) > .78; for (let y=0;y<=(broken?1:3);y++) vb.add(x,y,z, y===0 ? 'void_slate_bricks' : 'polished_void_slate'); if (!broken && i%2===0){ const an2 = (i+1)/14*Math.PI*2; vb.add(Math.round((x+Math.cos(an2)*7.2+.5)/2),4,Math.round((z+Math.sin(an2)*7.2)/2),'void_slate_bricks'); vb.add(x,4,z,'void_slate_bricks'); } }
    for (const [a,c] of [[-3,-2],[-3,2],[4,-2]]) { for (let y=0;y<=4;y++){ vb.add(a,y,c,'polished_void_slate'); vb.add(a,y,c+1,'polished_void_slate'); } vb.add(a,5,c,'void_slate_bricks'); vb.add(a,5,c+1,'void_slate_bricks'); } }
  if (form === 'ruin'){ for (let y=0;y<=4;y++) vb.add(-3,y,0, y%2?C.pur:C.pur2); for (let y=0;y<=1;y++) vb.add(4,y,0,C.pur2); for (let i=0;i<5;i++) vb.add(5+i,0,1+Math.round(i*.4), i%2?'crumbled_purpur':'crumbled_purpur_pillar'); vb.add(-3,5,0,'crumbled_purpur'); }
}
function courtRoom(vb){ // a small arrival room, 30 blocks back along the avenue
  for (let x=-6;x<=6;x++) for (let z=-36;z<=-24;z++){ vb.add(x,-1,z,'end_stone_bricks'); for (let k=2;k<=5;k++) vb.add(x,-k,z,C.es); const e = Math.abs(x)===6||z===-36||z===-24; if (e && !(z===-24 && Math.abs(x)<=1)){ const h = 1 + Math.floor(hn(x,z,3)*3); for (let y=0;y<h;y++) vb.add(x,y,z, (x+z)%3===0 ? C.pur2 : 'end_stone_bricks'); } }
  for (let z=-23;z<=-11;z++) for (let x=-1;x<=2;x++) if (hn(x,z,8) > .25) vb.add(x,-1,z,'worn_end_stone');
  for (let x=-3;x<=3;x++) for (let z=-20;z<=-14;z++) vb.add(x-12,-1,z,'polished_void_slate'); // the waystone's dais off to one side
}
W.SC.entry_court = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:50, y0:-16, h:30, seed:66});
  const defs = {};
  const forms = {arch:'The arch of pylons', henge:'The henge', ruin:'The fallen arch'};
  Object.entries(forms).forEach(([k,name]) => { defs[k] = {name, cam:{t:V3(0,1,-6), d:46, el:.5},
    build(g){ const vb = new VB(); courtFloor(vb, k); courtRoom(vb); vb.build(g);
      this.rod = new TH.Group(); blk(this.rod,'end_rod',0,.5,0); this.rod.position.set(.5,2,8); g.add(this.rod);
      this.urn = urn(g, 1.6, .3, 8.4); this.frs = [0,1,2].map(() => { const m = itemModel('chart',.035); g.add(m); return m; });
      this.fr = frameRing(g, -1.5, -.1, -4.5, [0,2,4,6]); [0,2,4,6].forEach(i => this.fr.eyes[i].visible = true); this.fr.lit(true);
      this.wg = gateHalf(g, -12, 2, -17, 0); this.wg.lit(true);
      this.pl = person(); g.add(this.pl); this.arrow = bx(g,0,0,0,.2,.2,1.6,'#5ff2d6',{glow:1}); },
    film:{dur:20, steps:[[0,'You arrive in the arrival room. Out past the waystone, about 30 blocks along a worn path, a ledge of its own: the arrival court.'],[4,'Rings of void slate, end stone bricks and purpur, an avenue back toward the room, and over it '+(k==='arch'?'an arch of purpur pylons crowned in ochre light.':k==='henge'?'a henge of trilithons round the court, some broken.':'what is left of an arch, half of it lying in the paving.')],[8,'The old frame lies flat in the paving where it fell. Nothing standing looks like a door, and nothing here is a portal.'],[12,'At the avenue’s far end, the Wayfinder stone: its End Rod already points toward the nearest First well.'],[16,'At its foot, a builders’ urn: 2 to 4 Architectural Fragments, often pearls or chorus fruit.']],
      cam:t => ({p:kf([[0,6,10,-48],[4,18,16,-14],[8,10,9,-10],[12,-8,7,14],[16,6,5,15],[20,14,12,22]],t), t:kf([[0,0,0,-30],[4,0,2,0],[8,0,0,-2],[12,0,2,8],[16,1,1,8],[20,0,2,4]],t)})},
    upd(t,T,L){ const d = defs[k];
      const p = kf([[0,0,0,-30],[3,0,0,-30],[8,.5,0,-6],[12,.5,0,4],[16,1,0,6.6],[20,1,0,6.6]], t); d.pl.position.copy(p); d.pl.userData.walk(T, (t > 3 && t < 12) || (t > 12 && t < 16)); face(d.pl, p, V3(.5,0,9));
      const well = Math.atan2(40, 60), ang = t < 12 ? Math.PI/2*.2 : well; d.rod.rotation.z = -.9; d.rod.rotation.y = ang; 
      d.arrow.visible = t > 12; d.arrow.position.set(.5 + Math.sin(ang)*3, 3, 8 + Math.cos(ang)*3); d.arrow.rotation.y = ang; d.arrow.material.opacity = .5 + Math.sin(T*4)*.3;
      d.frs.forEach((m,i) => { const u = Math.max(0, Math.min(1, (t - 16.6 - i*.4)/.6)); m.visible = u > 0; m.position.set(1.6 + (i-1)*.5*u, .9 + u*.8 + Math.sin(T*2+i)*.08, 8.4 - u*.8); m.rotation.y = T; });
      L[0].hide = false; L[0].t = name; L[0].p.set(.5, k==='arch'?10:7, 0);
      L[1].hide = !(t > 8 && t < 12.5); L[1].t = 'The old frame, fallen flat'; L[1].p.set(.5,1.5,-4.5);
      L[2].hide = t < 12; L[2].t = 'Wayfinder stone: toward the nearest well'; L[2].p.set(.5,4.6,8);
      L[3].hide = t < 16; L[3].t = 'Builders’ urn · fragments'; L[3].p.set(1.6,2.6,9);
      L[4].hide = t > 5; L[4].t = 'Arrival room · waystone'; L[4].p.set(-4,4,-30); }};
  });
  return pickScene(s, defs, 'arch', 5);
};

// ---------- the Drifting Ender Eye ----------
W.SC.entry_drifting_eye = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:70, y0:-12, h:40, seed:71});
  const vb = new VB(); island(vb,-36,0,0,9,C.es,3); island(vb,-8,4,14,5,C.es,7); island(vb,16,2,-6,6,C.es,8); island(vb,44,0,4,10,(x,z,n,d) => d < 2.5 ? null : d < 3.6 ? (n > .5 ? 'end_stone_bricks' : 'cracked_end_stone_bricks') : n > .8 ? C.sculk : d < 5 && n < .3 ? 'worn_end_stone' : C.es,9);
  // the First well: a 3×3 Void Well round its Heart
  for (let x=-1;x<=1;x++) for (let z=-1;z<=1;z++) vb.add(44+x,0,4+z, x||z ? 'void_well' : 'well_heart');
  vb.build(s);
  const pool = pfx(s,'portal',{n:30,r:1.6,size:.3,col:'#b77dff',seed:9}); pool.position.set(44,1.2,4); pool.material = pool.userData.mats[0];
  const F = [0,1,2].map(i => { const f = W.firstModel(); f.position.set(44 + Math.cos(i*2.1)*5, .5, 4 + Math.sin(i*2.1)*5); f.rotation.y = -i*2.1 - Math.PI/2; s.add(f); return f; });
  const grid = new TH.Group(); grid.position.set(-36,4,0); s.add(grid);
  const cells = [['shelf-bud','chart','shelf-bud'],['chart','eye','chart'],['shelf-bud','chart','shelf-bud']].map((row,j) => row.map((n,i) => { const m = itemModel(n,.05); m.position.set((i-1)*1.1, (1-j)*1.1, 0); grid.add(m); bx(grid,(i-1)*1.1,(1-j)*1.1,-.2,1,1,.05,'#3a3346',{op:.6}); return m; }));
  const eye = itemModel('eye',.07); s.add(eye); const tr = []; for (let i=0;i<10;i++) tr.push(spark(s,'#c58cff','portal',.4));
  const pl = person(); pl.position.set(-36,.5,2); s.add(pl);
  const curve = new TH.CatmullRomCurve3([V3(-36,3,0),V3(-20,9,6),V3(-8,10,14),V3(10,9,2),V3(30,8,2),V3(42,5,4)]);
  const L = [{t:'Four fragments, four Shelf Crystals, an Eye', p:V3(-36,7.4,0)},{t:'The Drifting Ender Eye', p:V3(), hide:true},{t:'A First well', p:V3(44,6,4)},{t:'', p:V3(), hide:true}];
  return {scene:s, cam:{fov:50}, labels:L,
    film:{dur:26, steps:[[0,'Four Architectural Fragments round an Eye of Ender, a Shelf Crystal in each corner: one Drifting Ender Eye.'],[4,'Throw it in the End. It does not look for strongholds: it drifts toward the nearest First well.'],[8,'It is slower than a vanilla Eye, and it carries on over the void, past islands, a long way.'],[16,'Over the well it stops. You know which way to go.'],[19,'Then it comes back to your hand. It never shatters. Far from you, it settles where it stopped, hanging if only void lies below.']],
      cam(t){ return {p:kf([[0,-30,8,10],[4,-28,10,14],[10,-6,18,30],[16,22,22,36],[20,22,22,36],[26,-20,18,30]],t), t:kf([[0,-36,4,0],[4,-34,5,0],[10,-6,8,10],[16,40,4,4],[20,36,4,4],[26,-30,4,0]],t)}; }},
    update(T){ const t = this.ft;
      cells.forEach((row,j) => row.forEach((m,i) => { const u = Math.max(0, Math.min(1, (t-2.4)/1.2)); m.position.set((i-1)*1.1*(1-u), (1-j)*1.1*(1-u), 0); m.visible = t < 3.6 || (i===1 && j===1 && t < 4); m.rotation.y = T; }));
      grid.visible = t < 4;
      const fly = t < 4 ? -1 : t < 16 ? (t-4)/12 : t < 19 ? 1 : t < 23 ? 1 - (t-19)/4 : -1;
      eye.visible = fly >= 0 || t < 4; if (t < 4) eye.position.set(-36, 4, 0); else if (fly >= 0) eye.position.copy(curve.getPoint(Math.max(0,Math.min(1,fly)))); else eye.position.copy(pl.position).add(V3(.4,1.4,.3));
      if (t >= 23) eye.visible = true; eye.rotation.y = T*2;
      tr.forEach((m,i) => { const q = fly - (i+1)*.012; m.visible = t > 4 && t < 23 && q > 0; if (m.visible) m.position.copy(curve.getPoint(Math.min(1,q))); });
      pl.rotation.y = Math.PI/2; F.forEach((f,i) => { if (f.userData.anim) f.userData.anim(T + i); });
      pool.material.opacity = .8 + Math.sin(T*2)*.1;
      L[0].hide = t > 4; L[1].hide = !(t > 4 && t < 23) || (t > 15.5 && t < 19.5); L[1].p.copy(eye.position).add(V3(0,1.4,0)); L[3].hide = !(t > 19); L[3].t = 'Back in the hand · never shatters'; L[3].p.copy(pl.position).add(V3(0,3,0)); }};
};

// ---------- the Keeper's moves, one at a time ----------
W.SC.entry_keeper_moves = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#120c1c'); ruinLights(s);
  const vb = new VB(); hallVB(vb); vb.build(s); hangChains(s, 9);
  const K = rig('threshold-keeper', 1, W.keeperModel); s.add(K.g); K.g.position.set(0,.5,0);
  const pl = person(), p2 = person('#d04f4f'); s.add(pl, p2);
  const sweep = ringMesh(s,'#ff5a4a',4.3,4.5,.8), sweepD = discMesh(s,'#ff5a4a',4.5,.18), slam = ringMesh(s,'#b98cff',4.8,5,.8), slamD = discMesh(s,'#8b5cff',5,.16);
  const range = ringMesh(s,'#5ff2d6',5.9,6.05,.5), range2 = ringMesh(s,'#5ff2d6',15.9,16.05,.5);
  const pull = chainLinks(s, 24), glare = beamMesh(s,'#fff2c0',.09), eye = glowBall(s,'#bff5e2',.28), b1 = burst(s,'#ffd27a'), b2 = burst(s,'#ffffff');
  const arrow = bx(s,0,0,0,.06,.06,.9,'#d8d2c0');
  const hud = {t:'', hud:true}, L1 = {t:'', p:V3(), hide:true}, L2 = {t:'', p:V3(), hide:true};
  const reset = () => { [sweep,sweepD,slam,slamD,range,range2,glare,eye,arrow].forEach(m => m.visible = false); pull.hide(); p2.visible = false; L1.hide = L2.hide = true; [sweep,sweepD,slam,slamD,range,range2].forEach(m => m.position.y = .53); };
  const place = (o, P, t, T) => { const p = kf(P, t); o.position.copy(p); face(o, p, V3()); o.userData.walk(T, kf(P,t+.05).distanceTo(p) > .01); return p; };
  const kp = () => K.g.position.clone().add(V3(Math.sin(K.g.rotation.y)*.45, 2.35, Math.cos(K.g.rotation.y)*.45));
  const C0 = {t:V3(0,1.5,-3), d:22, el:.6};
  const defs = {
    pull:{name:'Chain pull', cam:C0, build(){}, film:{dur:10, steps:[[0,'The pull reaches anyone between 6 and 16 blocks away who the Keeper can see.'],[2.2,'A chain whips out and yanks you toward it, a preview of a domain’s grounding.'],[5,'Up close it can’t pull. Unbound or later it pulls every 3.5 seconds instead of 5.']], cam:t => ({p:V3(12,14,-18), t:V3(0,1,-5)})},
      upd(t,T){ reset(); hud.t = 'Chain pull · 6 to 16 blocks · every 5 s'; range.visible = range2.visible = t < 2.4;
        const p = place(pl, [[0,1,.5,-12],[2.2,1,.5,-12],[2.8,.6,.5,-3.5],[10,.6,.5,-3.5]], t, T); face(K.g, K.g.position, p);
        const [a,at] = track([[0,'idle'],[1.8,'chain_pull'],[3.6,'idle']], t); K.pose(a,at);
        if (t > 2 && t < 2.9) pull.set(kp(), p.clone().add(V3(0,1.1,0)), Math.min(1,(t-2)/.25));
        L1.hide = false; L1.t = t < 2.4 ? 'You: 12 blocks out' : 'Pulled in'; L1.p.copy(p).add(V3(0,2.6,0)); }},
    sweep:{name:'Chain sweep', cam:C0, build(){}, film:{dur:10, steps:[[0,'Close in and it plants its feet and rattles: 1.2 seconds of wind-up, smoke at its feet.'],[1.2,'Step back past 4.5 blocks. Inside the ring the sweep does 10 damage and throws you out.'],[3,'Your friend stayed in. Then it goes still: the opening.']], cam:t => ({p:V3(10,12,-12), t:V3(0,1,-1)})},
      upd(t,T){ reset(); hud.t = 'Chain sweep · radius 4.5 · 10 damage · every 8 s';
        const p = place(pl, [[0,.5,.5,-2.5],[.4,.5,.5,-2.5],[1.2,.5,.5,-6],[10,.5,.5,-6]], t, T); p2.visible = true;
        const q = place(p2, [[0,3,.5,1],[1.7,3,.5,1],[2.2,5.6,.5,2.6],[3,6.2,.5,3],[10,6.2,.5,3]], t, T); face(K.g, K.g.position, p);
        const [a,at] = track([[0,'sweep'],[2.4,'vulnerable'],[5.4,'idle']], t); K.pose(a,at);
        sweep.visible = sweepD.visible = t < 1.6; sweep.material.opacity = t > 1.2 ? 1 : .5 + Math.sin(T*18)*.3; sweepD.material.opacity = t > 1.2 ? .5 : .15;
        showBurst(b1, V3(3.5,1.4,1.4), (t-1.2)/.6);
        L1.hide = false; L1.t = 'Out of reach'; L1.p.copy(p).add(V3(0,2.6,0)); L2.hide = !(t > 1.2 && t < 4); L2.t = 'Hit: 10 damage, thrown back'; L2.p.copy(q).add(V3(0,2.6,0)); }},
    slam:{name:'Chain Slam', cam:C0, build(){}, film:{dur:10, steps:[[0,'From 60% down. A ring of portal light marks the floor for one second, 5 blocks across from its feet.'],[1,'Everyone standing on the ground inside takes 9 damage and is thrown up.'],[3,'Jump as it lands and it misses: the slam only takes those on the ground. Or step out. Once every 7 seconds.']], cam:t => ({p:V3(9,10,-11), t:V3(0,1,0)})},
      upd(t,T){ reset(); hud.t = 'Chain Slam · radius 5 · 9 damage · every 7 s';
        const j = t > .8 && t < 1.5 ? Math.sin((t-.8)/.7*Math.PI)*1.3 : 0;
        const p = place(pl, [[0,-1,.5,-3],[10,-1,.5,-3]], t, T); pl.position.y += j; p2.visible = true;
        const up = t > 1 && t < 2.2 ? Math.sin((t-1)/1.2*Math.PI)*3.5 : 0; const q = place(p2, [[0,3,.5,1.5],[10,3,.5,1.5]], t, T); p2.position.y += up; p2.rotation.z = up*.15;
        face(K.g, K.g.position, p); K.pose(t < 1.2 ? 'hurt' : 'idle', t);
        slam.visible = slamD.visible = t < 1.3; slam.material.opacity = t > 1 ? 1 : .5 + Math.sin(T*14)*.3; slamD.material.opacity = t > 1 ? .45 : .14;
        L1.hide = false; L1.t = t > .8 && t < 1.6 ? 'Jumped: missed' : 'You'; L1.p.copy(pl.position).add(V3(0,2.6,0)); L2.hide = !(t > 1); L2.t = 'Thrown up · 9 damage'; L2.p.copy(p2.position).add(V3(0,2.6,0)); }},
    glare:{name:'Eye’s Glare', cam:C0, build(){}, film:{dur:12, steps:[[0,'Bared Eye only. A target 4.5 to 20 blocks away, in sight: a line of light grows toward it for 1.5 seconds.'],[1.5,'Still in sight when it lands: 8 damage, as magic.'],[5,'Again, every 6 seconds. This time step behind a 2×2 pillar before the line arrives.'],[7.5,'Out of sight, it hisses out. The pillars were made 2×2 for this.']], cam:t => ({p:V3(-2,18,-18), t:V3(-4,1,-4)})},
      upd(t,T){ reset(); hud.t = 'Eye’s Glare · 20 blocks · 8 damage · every 6 s';
        const p = place(pl, [[0,-2,.5,-8],[6,-2,.5,-8],[7,-9,.5,-6.4],[12,-9,.5,-6.4]], t, T); face(K.g, K.g.position, p); K.pose('idle', t);
        eye.visible = true; eye.position.copy(kp()); eye.scale.setScalar(.8 + Math.sin(T*6)*.15);
        const u1 = Math.min(1,t/1.5), u2 = Math.min(1,(t-5.8)/1.5);
        if (t < 2){ glare.visible = true; beamBetween(glare, eye.position, eye.position.clone().lerp(p.clone().add(V3(0,1,0)), u1)); glare.material.opacity = t > 1.5 ? 1 : .5; }
        if (t > 5.8 && t < 7.6){ glare.visible = true; const tg = p.clone().add(V3(0,1,0)), d0 = V3(-5.5,eye.position.y,-3.5).distanceTo(eye.position) - 1.2, lim = Math.min(u2, d0/tg.distanceTo(eye.position)); beamBetween(glare, eye.position, eye.position.clone().lerp(tg, t > 6.6 ? lim : u2)); glare.material.opacity = t > 7.3 ? 1 : .5; }
        showBurst(b1, p.clone().add(V3(0,1,0)), (t-1.5)/.6); showBurst(b2, V3(-4.6,1.6,-3.1), (t-7.3)/.6);
        L1.hide = false; L1.t = t < 3 && t > 1.5 ? 'Burned: 8 damage' : t > 7.3 ? 'Behind the pillar: safe' : 'You'; L1.p.copy(p).add(V3(0,2.6,0)); }},
    open:{name:'The opening', cam:C0, build(){}, film:{dur:10, steps:[[0,'After every sweep the Eye opens. For 3 seconds (4.5 once bared) every hit does double damage.'],[3,'Outside an opening, arrows and other projectiles do half damage, so the fight is fought in the hall, not from the stair.'],[6.5,'In an opening, arrows land at full damage, doubled.']], cam:t => ({p:V3(10,10,-12), t:V3(0,1.5,-2)})},
      upd(t,T){ reset(); const op = t < 3 || t > 6.5; hud.t = op ? 'Opening · every hit ×2' : 'No opening · projectiles ×0.5';
        const p = place(pl, [[0,0,.5,-2.2],[3,0,.5,-2.2],[3.6,2,.5,-10],[10,2,.5,-10]], t, T); face(K.g, K.g.position, p);
        K.pose(op ? 'vulnerable' : 'idle', op ? (t > 6.5 ? t-6.5 : t) : t); eye.visible = op; eye.position.copy(kp()); eye.scale.setScalar(1 + Math.sin(T*8)*.25);
        arrow.visible = t > 3.8; const u = ((t-3.8) % 1.4)/1.1; arrow.position.copy(p.clone().add(V3(0,1.4,0)).lerp(V3(0,1.8,0), Math.min(1,u))); arrow.lookAt(0,1.8,0); arrow.visible = t > 3.8 && u < 1;
        L2.hide = !(t > 3.8 && u > .8 && u < 1.4); L2.t = op ? 'Arrow: 9 ×2 = 18' : 'Arrow: 9 ×½ = 4.5'; L2.p.set(0,4.2,0);
        L1.hide = !(t < 3); L1.t = 'Sword: 7 ×2 = 14'; L1.p.set(0,4.2,0); }}
  };
  const S = pickScene(s, defs, 'pull', 0); S.labels.push(hud, L1, L2);
  return S;
};

// ---------- walking away: the reset ----------
W.SC.entry_keeper_reset = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#120c1c'); ruinLights(s);
  const vb = new VB(); hallVB(vb); vb.build(s); hangChains(s, 3);
  const K = rig('threshold-keeper', 1, W.keeperModel); s.add(K.g);
  const pl = person(); s.add(pl); const leash = ringMesh(s,'#5ff2d6',9.85,10,.45); leash.position.y = .53;
  const hud = {t:'', hud:true};
  const HP = [[0,48],[11.5,48],[12.4,50],[19,60],[30,60]];
  return {scene:s, cam:{fov:48}, labels:[hud,{t:'Home: its post', p:V3(0,4.2,0)},{t:'Leash: 10 blocks', p:V3(9,1.5,-4)},{t:'You', p:V3(), hide:true}],
    film:{dur:30, steps:[
      [0,'Unbound, at 48%. You’re low on health, so you run for the shaft.'],
      [3,'It follows to the edge of its leash, 10 blocks from home, and no further.'],
      [5,'Out of its hall, you’re no longer its target. It waits: 10 seconds with no one to fight.'],
      [11,'Then it walks home and heals 5% of its health a second.'],
      [13,'But only to the top of its current phase: 60%. Phases never reset.'],
      [21,'Come back and the fight picks up where it left off, Unbound, with the Chain Slam waiting.']],
      cam(t){ return {p:kf([[0,12,12,-16],[10,10,14,-18],[20,12,12,-14],[30,10,10,-14]],t), t:kf([[0,0,1,-4],[10,0,2,-6],[20,0,1.5,-2],[30,0,1.5,-3]],t)}; }},
    update(T,dt,L){ const t = this.ft;
      const P = kf([[0,0,.5,-3],[3.5,0,.5,-8.6],[5,0,3,-12],[21,0,3,-12],[23,0,.5,-8.4],[25,0,.5,-5],[30,0,.5,-5]], t); pl.position.copy(P); face(pl, P, V3(0,P.y,t<21?-20:0)); pl.userData.walk(T, (t<5)||(t>21&&t<25));
      const Kp = kf([[0,0,.5,0],[1,0,.5,-1],[4,0,.5,-7.6],[11,0,.5,-7.6],[14,0,.5,0],[30,0,.5,0]], t); K.g.position.copy(Kp);
      face(K.g, Kp, t < 11 ? P : t < 14 ? V3(0,0,10) : P); K.pose((t>1&&t<4)||(t>11&&t<14) ? 'walk' : 'idle', T);
      const hp = kv(HP, t); hud.t = bar(hp, 2) + (t > 5 && t < 11.5 ? `  · no target ${clock(t-5)} / 0:10` : t > 11.5 && t < 19 ? '  · healing' : '');
      leash.visible = t > 2.5 && t < 12; L[3].hide = false; L[3].p.copy(P).add(V3(0,2.6,0)); }};
};

// ---------- the vault, and the Chart unfolding into the cluster ----------
W.SC.entry_vault = () => {
  const s = new TH.Scene(); lights(s,.75,.85); atmos(s,{R:30, y0:4, h:20, seed:33, top:'#1c1430'});
  const vb = new VB();
  for (let x=-5;x<=5;x++) for (let z=-3;z<=3;z++) vb.add(x,0,z, Math.abs(x)<=4 && Math.abs(z)<=2 ? C.pur : C.es);
  for (let x=-2;x<=2;x++) for (let y=1;y<=4;y++){ if (Math.abs(x)<=1 && y<=3) continue; vb.add(x,y,3,C.pur); } for (let x=-1;x<=1;x++) vb.add(x,4,2.8,C.obs);
  for (let x=-5;x<=5;x++) for (let y=1;y<=5;y++) vb.add(x,y,4, hn(x,y,4)>.6?'cracked_end_stone_bricks':'end_stone_bricks');
  vb.add(-1,1,3,C.pur2); vb.add(1,1,3,C.pur2); vb.add(-1,2,2,'end_rod'); vb.add(1,2,2,'end_rod');
  vb.build(s);
  const V = vaultBlock(s, 0, 1, 2);
  const p1 = person(), p2 = person('#d04f4f'); s.add(p1, p2);
  const key = itemModel('trial-key',.06); s.add(key);
  const loot = [['chart','Keeper’s Survey: the next dungeon'],['portal','Rift Gate (you fought it)'],['trial-key','Threshold Key, back unbound'],['pearl','Ender Pearls ×4']].map(([n,l]) => { const m = itemModel(n,.06); s.add(m); return [m,l]; });
  const loot2 = [['trial-key','Their own key, unbound'],['eye','Eyes of Ender ×2']].map(([n,l]) => { const m = itemModel(n,.06); s.add(m); return [m,l]; });
  const mapM = plane(s, chartTex(), 1, 1); mapM.rotation.x = -Math.PI/2;
  const pins = SATS.map(() => bx(s,0,0,0,.35,1.2,.35,'#ffffff',{glow:1})); const xpin = bx(s,0,0,0,.6,1.6,.6,'#c8302a',{glow:1});
  const vb2 = new VB(); island(vb2,0,0,0,4,C.es,3); SATS.forEach(([x,z],i) => island(vb2,Math.round(x*1.6),0,Math.round(z*1.6),2.2,C.es,10+i)); const isl = new TH.Group(); vb2.build(isl); s.add(isl);
  const dr = dragonModel(); dr.scale.setScalar(.5); s.add(dr);
  const lines = SATS.map(() => line(s,'#c58cff'));
  const fl = burst(s,'#ffcf6a');
  const labs = Array.from({length:6}, () => ({t:'', p:V3(), hide:true}));
  return {scene:s, cam:{fov:50}, labels:labs,
    film:{dur:40, steps:[
      [0,'The vault in the Keeper’s reward room wakes when you come near holding a Threshold Key. Each fighter got a key of their own.'],
      [2.5,'Put the key in. It turns, glows, and ejects its loot one item at a time.'],
      [5,'A Keeper’s Survey that leads to the next dungeon, a Rift Gate for anyone who fought this Keeper, and the key back, unbound.'],
      [9,'Your friend opens it once too, with their own key: the same share, and one or two rolls of pearls, Eyes, chorus fruit or a diamond.'],
      [14,'The Cluster Chart comes from a stronghold’s storeroom. A map you read in your hand, never a screen, centred exactly on the main stronghold.'],
      [18,'A red X for the main stronghold, where the Eyrie stands eight times out in the End. A white point for every satellite.'],
      [24,'Read it as the End: the same layout ×8. The X is the Eyrie under its dragon; each point is a satellite island with its arrival room.'],
      [31,'So the Chart is how you find the main stronghold, and later, which satellites you haven’t keyed yet.']],
      cam(t){ return {p:kf([[0,5,7,-10],[9,4,7,-10],[13,3,16,-14],[18,0,26,-16],[24,8,36,-40],[40,30,38,-38]],t), t:kf([[0,0,1.5,1],[9,0,1.5,1],[13,0,8,0],[18,0,9,0],[24,0,14,0],[40,0,14,0]],t)}; }},
    update(T){ const t = this.ft;
      const a = kf([[0,-3,.5,-3],[1.5,-.5,.5,-.6],[14,-.5,.5,-.6]], t); p1.position.copy(a); face(p1, a, V3(0,0,2)); p1.userData.walk(T, t < 1.5); p1.visible = t < 14;
      const b = kf([[0,6,.5,-3],[8.5,6,.5,-3],[9.5,.6,.5,-.8],[14,.6,.5,-.8]], t); p2.position.copy(b); face(p2, b, V3(0,0,2)); p2.userData.walk(T, t > 8.5 && t < 9.5); p2.visible = t < 14;
      key.visible = t > 2 && t < 3.2; key.position.copy(kf([[2,-.3,1.8,-.2],[3,0,1.2,1.4]], t)); key.rotation.y = T*2;
      V.core.visible = (t > 3 && t < 8.5) || (t > 9.6 && t < 13);
      const shoot = (m, t0, i, dir) => { const u = Math.max(0, Math.min(1,(t-t0)/.6)); m.visible = t > t0 && t < 14; m.position.copy(V3(0,1.3,1.4).lerp(V3(dir*(-.9 + i*.6), .7, -.3 - i*.25), u)); m.position.y += Math.sin(u*Math.PI)*1.2; m.rotation.y = T; };
      loot.forEach(([m],i) => shoot(m, 4 + i*.9, i, 1)); loot2.forEach(([m],i) => shoot(m, 10.2 + i*.9, i, -1));
      labs.forEach(l => l.hide = true);
      if (t > 4 && t < 13.5) loot.forEach(([m,l],i) => { if (t > 4.6 + i*.9 && i < 3){ labs[i].hide = false; labs[i].t = l; labs[i].p.copy(m.position).add(V3(0,.6,0)); } });
      if (t > 10.8 && t < 14) { labs[3].hide = false; labs[3].t = 'Second fighter: the same share'; labs[3].p.copy(b).add(V3(0,2.7,0)); }
      // the Chart grows into a table-sized map, then the cluster rises out of it
      const u = Math.max(0, Math.min(1,(t-14)/3));
      mapM.visible = t > 14; mapM.position.set(0, 1.4 + u*6.6, 0); mapM.scale.setScalar(.6 + u*29.4); mapM.rotation.z = (1-u)*3;
      pins.forEach((m,i) => { const k = Math.max(0, Math.min(1,(t-18.5-i*.3)/.6)); m.visible = k > 0; m.scale.y = k; m.position.set((SATS[i][0]/64*30), 8 + .6*k, (SATS[i][1]/64*30)); });
      const kx = Math.max(0, Math.min(1,(t-18)/.6)); xpin.visible = kx > 0; xpin.scale.y = kx; xpin.position.set(0, 8 + .8*kx, 0);
      const ki = Math.max(0, Math.min(1,(t-24)/3)); isl.visible = ki > 0; isl.position.set(0, 9 + ki*8, 0); isl.scale.setScalar(Math.max(.01, ki));
      lines.forEach((l,i) => { l.visible = ki >= 1; l.set(V3(0,18,0), V3(SATS[i][0]*1.6, 18, SATS[i][1]*1.6)); });
      dr.visible = ki >= 1; const an = T*.5; dr.position.set(Math.cos(an)*5, 23, Math.sin(an)*5); dr.lookAt(Math.cos(an+.2)*5, 23, Math.sin(an+.2)*5); dr.userData.anim(T);
      showBurst(fl, V3(0,1.2,1.4), (t-3)/.7);
      if (t > 18 && t < 24){ labs[4].hide = false; labs[4].t = 'Main stronghold'; labs[4].p.set(0,10.2,0); labs[5].hide = false; labs[5].t = 'Satellite'; labs[5].p.set(SATS[0][0]/64*30, 9.8, SATS[0][1]/64*30); }
      if (t > 27){ labs[4].hide = false; labs[4].t = 'The Eyrie (End, ×8)'; labs[4].p.set(0,21,0); labs[5].hide = false; labs[5].t = 'Satellite island · arrival room'; labs[5].p.set(SATS[0][0]*1.6, 20, SATS[0][1]*1.6); }
    }};
};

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
W.SC.entry_eyrie_ring = () => {
  const s = new TH.Scene(); lights(s,.72,.85); atmos(s,{R:60, y0:-10, h:40, seed:61, top:'#2a1440'});
  const vb = new VB(); island(vb,0,0,0,15,sprouts(vb,0,0,0,.92,(x,z) => Math.abs(x) <= 3 && Math.abs(z) <= 3),12);
  for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++) vb.add(x,1,z,'end_stone_bricks');
  const N = 6, H = [];
  for (let i=0;i<N;i++){ const a = i/N*Math.PI*2 + .3, x = Math.round(Math.cos(a)*9), z = Math.round(Math.sin(a)*9); for (let dx=-1;dx<=1;dx++) for (let dz=-1;dz<=1;dz++) vb.add(x+dx,1,z+dz,C.pur); H.push([x,z,a]);
    const sx = Math.cos(a)*44, sz = Math.sin(a)*44; island(vb, Math.round(sx), -4, Math.round(sz), 4, C.es, 30+i); }
  for (let i=0;i<5;i++){ const a = i/5*6.28+.6, x = Math.round(Math.cos(a)*13), z = Math.round(Math.sin(a)*13); for (let y=1;y<=12+i%3*2;y++) vb.add(x,y,z,C.obs); }
  vb.build(s);
  const fr = frameRing(s, -.5, 1.9, -.5, [0,2,4,6]); [0,2,4,6].forEach(k => fr.eyes[k].visible = true); fr.lit(true);
  const G = H.map(([x,z,a]) => gateHalf(s, x, 2.4, z, Math.PI/2 - a));
  const S = H.map(([x,z,a]) => gateHalf(s, Math.cos(a)*44, -2.6, Math.sin(a)*44, Math.PI/2 - a + Math.PI));
  const beams = H.map(() => beamMesh(s,'#c58cff',.1));
  const dr = dragonModel(); s.add(dr); const db = burst(s,'#ff7ad9');
  const order = [[0,4],[3,9],[1,14]], lightAt = i => { const k = order.find(o => o[0] === i); return k ? k[1] : 20.5 + i*.35; };
  return {scene:s, cam:{fov:50}, labels:[{t:'The Eyrie’s portal, always lit', p:V3(0,4.6,0)},{t:'One half per satellite, chained on this side', p:V3(H[2][0],6,H[2][1])},{t:'', p:V3(), hide:true}],
    film:{dur:30, steps:[
      [0,'The Eyrie’s landing: the lit portal in the Spire’s forecourt, ringed by one chained Rift Gate half per satellite, each in its shrine facing its own island.'],
      [4,'A satellite whose own gate a Threshold Key has opened can pearl in here. A second key frees a link’s way back: the half here lights and its chain column goes.'],
      [9,'Freed links are two-way spokes of the hub. Until then the way home is the lit portal.'],
      [14,'A Threshold Key is unbound: each fighter gets one, the vault hands it back, and it frees any one link they choose.'],
      [19,'When the dragon dies, every remaining link on the island lights at once.'],
      [24,'From then on every satellite is one pearl from the Eyrie, and the Eyrie one pearl from each of them.']],
      cam(t){ return {p:kf([[0,20,22,26],[10,-26,30,24],[19,10,40,40],[30,30,36,-30]],t), t:kf([[0,0,2,0],[10,0,2,0],[19,0,6,0],[30,0,2,0]],t)}; }},
    update(T,dt,L){ const t = this.ft;
      G.forEach((g,i) => { const on = t > lightAt(i); g.lit(on); g.col.forEach(c => c.visible = !on); S[i].lit(on); S[i].col.forEach(c => c.visible = !on);
        const b = beams[i]; b.visible = on && t < lightAt(i) + 2.5; if (b.visible){ beamBetween(b, V3(H[i][0],2.4,H[i][1]), V3(Math.cos(H[i][2])*44,-2.6,Math.sin(H[i][2])*44)); b.material.opacity = .9 - (t-lightAt(i))*.3; } });
      const alive = t < 19.6, a = T*.4; dr.visible = t < 20.4;
      if (alive){ dr.position.set(Math.cos(a)*16, 20, Math.sin(a)*16); dr.lookAt(Math.cos(a+.2)*16, 20, Math.sin(a+.2)*16); dr.rotation.z = 0; } else { dr.position.y = 20 - (t-19.6)*12; dr.rotation.z += .02; }
      dr.userData.anim(T); showBurst(db, V3(dr.position.x, 12, dr.position.z), (t-19.8)/1);
      const lit = G.filter((g,i) => t > lightAt(i)).length; L[2].hide = false; L[2].t = `${lit} of ${N} links lit` + (t > 19.6 ? ' · the dragon is dead' : ''); L[2].p.set(0,9,0); }};
};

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
W.SC.entry_eyes = () => {
  const s = new TH.Scene(); s.background = new TH.Color('#9fc4e8'); s.fog = new TH.Fog('#9fc4e8', 90, 180); lights(s,.7,.9);
  const R = 34, r = rng(21), sats = [];
  for (let i=0;i<6;i++){ const a = i/6*Math.PI*2 + (r()-.5)*.5, d = 17 + r()*9; sats.push(V3(Math.round(Math.cos(a)*d),0,Math.round(Math.sin(a)*d))); }
  const tint = ['#6fae4f','#5f9a45','#78b356','#68a44c','#5a9440','#73ac52'];
  const vb = new VB();
  for (let x=-R;x<=R;x++) for (let z=-R;z<=R;z++){ if (Math.hypot(x,z) > R - hn(x,z,2)*2) continue; let k = 0, best = 1e9; sats.forEach((p,i) => { const d = Math.hypot(p.x-x,p.z-z); if (d < best){ best = d; k = i; } }); vb.add(x,0,z,tint[k]); vb.add(x,-1,z,C.dirt); }
  for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++){ const e = Math.max(Math.abs(x),Math.abs(z)); vb.add(x,1,z, e===3 ? C.brick : C.brick2); }
  sats.forEach(p => { for (let dx=-2;dx<=2;dx++) for (let dz=-2;dz<=2;dz++) vb.add(p.x+dx,1,p.z+dz,'cobblestone'); for (let y=2;y<=4;y++){ vb.add(p.x-2,y,p.z-2,C.es); vb.add(p.x+2,y,p.z+2,C.es); } vb.add(p.x,2,p.z,C.frame); });
  vb.build(s);
  const pl = person(); pl.scale.setScalar(1.6); s.add(pl);
  const eye = itemModel('eye',.1), trail = []; s.add(eye); for (let i=0;i<12;i++) trail.push(spark(s,'#c58cff','portal',.6));
  const ln = line(s,'#ffffff');
  const spots = {n:V3(-4,1,-30), e:V3(30,1,4), c:V3(4,1,6), sw:V3(-26,1,22)};
  let from = spots.c, to = sats[0], t0 = 0, view = null, fig = null, curve = null;
  const L = [{t:'Main stronghold: Eyes never lead here', p:V3(0,4,0)},{t:'', p:V3()},{t:'Ground tinted by its nearest satellite', p:V3(-20,2,-20)}];
  const set = k => { from = spots[k]; to = sats.reduce((a,b) => a.distanceTo(from) < b.distanceTo(from) ? a : b); t0 = 0;
    const m = from.clone().lerp(to,.5).add(V3(0,10,0)); curve = new TH.QuadraticBezierCurve3(from.clone().add(V3(0,3,0)), m, to.clone().add(V3(0,3,0)));
    if (fig) fig.querySelectorAll('[data-act=thr]').forEach(b => b.setAttribute('aria-pressed', b.dataset.k === k)); };
  set('c');
  return {scene:s, cam:{target:V3(0,0,0), dist:78, el:.85, az:.4, min:30, max:140}, labels:L,
    init(v){ view = v; fig = v.el.closest('figure'); set('c'); },
    act(a,k){ if (a === 'thr' && spots[k]) set(k); },
    update(T,dt){ t0 += dt || .02; const u = Math.min(1, t0/2.4);
      pl.position.copy(from); pl.position.y = .5; face(pl, from, to);
      eye.position.copy(curve.getPoint(u)); eye.rotation.set(T*2,T*3,0); trail.forEach((m,i) => { const q = Math.max(0,u-(i+1)*.03); m.position.copy(curve.getPoint(q)); m.visible = u - (i+1)*.03 > 0; });
      ln.set(from.clone().add(V3(0,.8,0)), to.clone().add(V3(0,.8,0)));
      L[1].t = `Nearest satellite: ${Math.round(from.distanceTo(to)*25)} blocks`; L[1].p.copy(to).add(V3(0,6,0)); }};
};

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

// ================= Getting around =================
function mooringAt(g, x, y, z){ blk(g,'lodestone',x,y,z); for (const [dx,dz] of [[1,0],[-1,0],[0,1],[0,-1]]) blk(g,'worn_end_stone',x+dx,y,z+dz); }
function bellAt(g, x, y, z){ const b = new TH.Group(); b.position.set(x,y,z); bx(b,0,1,0,.15,2,.15,bcol('dark_oak_log'),{flat:1}); bx(b,0,2.05,0,1,.15,.15,bcol('dark_oak_log'),{flat:1}); const h = new TH.Group(); h.position.set(0,1.95,0); bx(h,0,-.4,0,.5,.6,.5,'gold_block'); bx(h,0,-.72,0,.62,.08,.62,'gold_block'); b.add(h); b.h = h; g.add(b); return b; }
function lampAt(g, x, y, z){ const l = blk(g,'redstone_lamp',x,y,z), off = l.material, on = off.clone(); on.emissive = new TH.Color('#ffcf6a'); on.emissiveMap = off.map; on.emissiveIntensity = .9; l.on = v => l.material = v ? on : off; return l; }
// The ferry scene's ground: two shores across a gap of void tears. A at x -24, B at x +24; the Lith docks 3.5 blocks out.
function lithShores(s, o={}){
  tearsSea(s, -6, 240, 14);
  const vb = new VB(); island(vb,-34,0,0,11,(x,z,n)=> n>.9?C.chorus:C.es, o.sa || 3); island(vb,34,0,0,11,C.es, o.sb || 4);
  for (let x=-26;x<=-23;x++) for (let z=-3;z<=3;z++) vb.add(x,0,z,'worn_end_stone'); for (let x=23;x<=26;x++) for (let z=-3;z<=3;z++) vb.add(x,0,z,'worn_end_stone');
  vb.build(s); const g = new TH.Group(); s.add(g); mooringAt(g,-27,1,0); mooringAt(g,27,1,0); return g;
}
const DOCK_A = -19.5, DOCK_B = 19.5, LITH_Y = -.6;

W.SC.entry_lith_ride = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:50, y0:-6, h:24, seed:83});
  const g = lithShores(s); const bell = bellAt(g,-25,.5,3), lamp = lampAt(g,-27,1,-2.2); blk(g,'comparator',-27,1,-1.2);
  const Lt = rig('lith', 1, W.lithModel); s.add(Lt.g); Lt.g.rotation.y = Math.PI/2;
  const dr = [0,1,2].map(() => { const d = rig('void-drifter', 3, W.drifterModel); s.add(d.g); return d; });
  const p1 = person(), p2 = person('#d04f4f'); s.add(p1, p2);
  const hud = {t:'', hud:true}, wave = burst(s,'#ffe9a0');
  // Lith x over time (film seconds; the crossing is shown four times faster than the game's 2 blocks a second)
  const LX = [[0,DOCK_B],[3,DOCK_B],[12,DOCK_A],[23,DOCK_A],[32,DOCK_B],[40,DOCK_B]];
  return {scene:s, cam:{fov:50}, labels:[hud,{t:'Lith Mooring: a Lodestone in Worn End Stone', p:V3(-27,3.2,0)},{t:'Bell, within 8 blocks', p:V3(-25,4,3)},{t:'Comparator and lamp', p:V3(-27,3,-2.2)},{t:'Lith', p:V3(), hide:false}],
    film:{dur:40, steps:[
      [0,'The Lith waits at the far end of its lane. On this side, a Mooring: a Lodestone with Worn End Stone on all four sides.'],
      [1.5,'Ring a bell within 8 blocks of a Mooring and its Lith comes. One already crossing finishes the crossing first.'],
      [3,'It casts off and grinds across at 2 blocks a second. Wild Drifters gather in its shadow and follow it along the lane.'],
      [12,'It docks against the shore, flush with the last ground. A comparator on the frame reads 15 while it is docked.'],
      [14,'Two riders at most. Step on; it waits 20 seconds at each end before it casts off.'],
      [23,'Across the gap. Step off mid-gap and you step off where you are, as from a boat: into the tears.'],
      [32,'At the end you are put on the shore beside it. Then it waits again, and goes back.']],
      cam(t){ return {p:kf([[0,-40,14,26],[4,-30,12,30],[12,-26,8,18],[16,-20,9,16],[24,-4,12,22],[32,18,10,20],[40,30,14,24]],t), t:kf([[0,0,0,0],[4,-6,0,0],[12,-22,1,0],[16,-20,1,0],[24,-2,0,0],[32,20,1,0],[40,24,1,0]],t)}; }},
    update(T,dt,L){ const t = this.ft, x = kv(LX, t), moving = kv(LX, t+.1) !== x;
      Lt.g.position.set(x, LITH_Y + Math.sin(T*.8)*.08, 0); Lt.pose(moving ? 'drift' : (t > 12 && t < 23) || t > 32 ? 'dock' : 'breathe', moving ? T : (t > 32 ? t-32 : t-12));
      dr.forEach((d,i) => { d.g.position.set(x - 4 - i*4.5, -6.3, (i-1)*3.2 + Math.sin(T*.7+i)*.6); d.g.rotation.y = x < kv(LX,t-.3) ? -Math.PI/2 : Math.PI/2; d.pose('drift', T + i); d.g.visible = t > 3; });
      bell.h.rotation.x = t > 1.5 && t < 3 ? Math.sin((t-1.5)*14)*.5*(3-t) : 0; showBurst(wave, V3(-25,2.6,3), (t-1.5)/.8);
      lamp.on((t > 12 && t < 23));
      const ride = t > 15.5 && t < 32.5;
      const a = ride ? V3(x-.8, 1.3, -.8) : t < 15.5 ? kf([[0,-30,.5,-1],[13,-30,.5,-1],[15.5,DOCK_A-.8,1.3,-.8]], t) : kf([[32.5,DOCK_B+4,.5,-1],[34,DOCK_B+8,.5,-1]], t);
      const b = ride ? V3(x+.8, 1.3, .8) : t < 15.5 ? kf([[0,-31,.5,2],[13.5,-31,.5,2],[15.5,DOCK_A+.8,1.3,.8]], t) : kf([[32.5,DOCK_B+4,.5,2],[34,DOCK_B+8,.5,2]], t);
      p1.position.copy(a); p2.position.copy(b); p1.rotation.y = p2.rotation.y = Math.PI/2; p1.userData.walk(T, (t > 13 && t < 15.5) || (t > 32.5 && t < 34)); p2.userData.walk(T, (t > 13.5 && t < 15.5) || (t > 32.5 && t < 34));
      hud.t = moving ? 'Lith: crossing · 2 blocks a second (shown ×4)' : t < 3 ? 'Lith: docked at the far end' : `Lith: docked · casts off in ${Math.max(0, Math.ceil((t < 23 ? 23 - t : 40 - t)*20/ (t < 23 ? 11 : 8)))} s`;
      L[4].p.set(x, 3.6, 0); L[4].t = ride ? 'Lith · 2 riders' : 'Lith'; }};
};

// ---------- the Lith's schedule, by bell, redstone and compass ----------
W.SC.entry_lith_modes = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:50, y0:-6, h:24, seed:84});
  const g0 = lithShores(s);
  const Lt = rig('lith', 1, W.lithModel); s.add(Lt.g); Lt.g.rotation.y = Math.PI/2;
  const pl = person(); s.add(pl);
  const hud = {t:'', hud:true};
  const setL = (x, mv, T) => { Lt.g.position.set(x, LITH_Y + Math.sin(T*.8)*.08, 0); Lt.pose(mv ? 'drift' : 'breathe', T); };
  const defs = {
    bell:{name:'Bell call', cam:{t:V3(0,0,0), d:60}, build(g){ this.b = bellAt(g,-25,.5,3); this.w = burst(g,'#ffe9a0'); }, film:{dur:16, steps:[[0,'The Lith is halfway across, heading away from you. You ring the bell beside your Mooring.'],[2,'It finishes the crossing it is on: a call never turns it back mid-gap.'],[6,'Then it comes straight back for you, without its usual 20-second wait.'],[12,'A bell calls only the Liths whose lanes end at a Mooring within 8 blocks of it.']], cam:t => ({p:V3(-10,20,40), t:V3(0,0,0)})},
      upd(t,T,L){ hud.t = 'Bell call'; const x = kv([[0,0],[6,DOCK_B],[6.6,DOCK_B],[16,DOCK_A]], t); setL(x, t < 6 || (t > 6.6 && x > DOCK_A+.1), T);
        this.b.h.rotation.x = t > .8 && t < 2.4 ? Math.sin((t-.8)*14)*.5 : 0; showBurst(this.w, V3(-25,2.6,3), (t-.8)/.8);
        pl.position.set(-25,.5,1.6); pl.rotation.y = Math.PI/2; pl.userData.walk(T,false);
        L[0].hide = false; L[0].t = t < 6 ? 'Finishing its crossing' : t < 15 ? 'Called back' : 'Docked'; L[0].p.set(x,4,0); }},
    time:{name:'Daylight timetable', cam:{t:V3(-14,0,0), d:44}, build(g){ this.d = blk(g,'daylight_detector',-27,2,1.4); this.lamp = lampAt(g,-27,1,-2.2); blk(g,'comparator',-27,1,-1.2); this.sun = glowBall(g,'#ffe08a',2); },
      film:{dur:18, steps:[[0,'While a Mooring’s Lodestone has a redstone signal, the Lith that docks there waits. Here, a daylight sensor.'],[1,'All day the Lith sits at your Mooring. The comparator on the frame reads 15 while it is docked, so the lamp is lit.'],[8,'At dusk the signal drops. The Lith casts off and runs its lane until morning.'],[14,'A clock, a button or any circuit sets the schedule. On a public server only the Mooring’s builder can hold a Lith with redstone.']], cam:t => ({p:V3(-30,14,30), t:V3(-10,0,0)})},
      upd(t,T,L){ const day = t < 8 || t > 16; const a = (t/18)*Math.PI*2 + Math.PI/2; this.sun.position.set(Math.cos(a)*60, Math.sin(a)*40, -40); this.sun.material.color.set(Math.sin(a) > 0 ? '#ffe08a' : '#d8d8ff');
        const x = day ? DOCK_A : kv([[8,DOCK_A],[11.5,DOCK_B],[12.5,DOCK_B],[16,DOCK_A]], t); setL(x, !day && Math.abs(x - DOCK_B) > .1 && x > DOCK_A + .1, T);
        const docked = Math.abs(x - DOCK_A) < .2; this.lamp.on(docked);
        hud.t = `${day ? 'Day: signal on · held at the Mooring' : 'Night: no signal · running its lane'} · comparator ${docked ? 15 : 0}`;
        pl.position.set(-31,.5,-3); pl.userData.walk(T,false); L[0].hide = false; L[0].t = 'Daylight sensor'; L[0].p.set(-27,3.4,1.4); }},
    block:{name:'Blocked lane', cam:{t:V3(0,0,0), d:56}, build(g){ this.w = []; for (let y=0;y<4;y++) for (let z=-3;z<=3;z++) this.w.push(bx(g,4,-.3+y,z,1,1,1,C.es2)); },
      film:{dur:14, steps:[[0,'Something built across a lane, here a wall of end stone, stops the Lith.'],[3,'It holds where it is until the way is clear. The time it was held is added to its clock, so its timetable just shifts.'],[8,'Break the wall and it carries on.']], cam:t => ({p:V3(10,16,36), t:V3(0,0,0)})},
      upd(t,T,L){ hud.t = 'Blocked lane'; const held = t > 2.4 && t < 8.6; const x = t < 2.4 ? kv([[0,-12],[2.4,-1]], t) : held ? -1 : kv([[8.6,-1],[14,DOCK_B]], t); setL(x, !held, T);
        this.w.forEach((m,i) => m.visible = t < 8 + (i%7)*.08); pl.position.set(6.5,1.5,-5); pl.visible = false;
        L[0].hide = false; L[0].t = held ? 'Held: the way is blocked' : 'Lith'; L[0].p.set(x,4,0); }},
    compass:{name:'Pointing it elsewhere', cam:{t:V3(0,0,10), d:60}, build(g){ const vb = new VB(); island(vb,30,1,34,8,C.es,9); for (let x=23;x<=25;x++) for (let z=31;z<=37;z++) vb.add(x,1,z,'worn_end_stone'); vb.build(g); mooringAt(g,27,2,34); this.c = itemModel('draconic-compass',.05); g.add(this.c); this.ln = line(g,'#c58cff'); this.ln2 = line(g,'#c58cff'); },
      film:{dur:16, steps:[[0,'A Lodestone Compass linked to a Mooring, used on a docked Lith, moves the lane’s far end to that Mooring.'],[3,'The end it is docked at stays. The new line must be clear, 24 to 160 blocks long, at most 24 blocks of climb, and within 256 blocks of the Lith’s home.'],[7,'The Lith turns toward the new Mooring and runs the new lane from then on.'],[12,'Wrong Mooring? It tells you why: not docked, not a Mooring, someone else’s, no open void beside it, too far, blocked, or taken.']], cam:t => ({p:V3(-40,30,40), t:V3(0,0,12)})},
      upd(t,T,L){ hud.t = 'Lodestone Compass on a docked Lith';
        const B2 = V3(21,LITH_Y,30.5); const u = Math.max(0, Math.min(1,(t-7)/7)), pos = V3(DOCK_A,LITH_Y,0).lerp(B2, u);
        Lt.g.position.copy(pos); Lt.g.position.y += Math.sin(T*.8)*.08; Lt.g.rotation.y = t > 6.5 ? Math.atan2(B2.x-DOCK_A, B2.z) : Math.PI/2; Lt.pose(u > 0 && u < 1 ? 'drift' : 'breathe', T);
        pl.position.set(-22.5,.5,-2); face(pl, pl.position, pos); pl.userData.walk(T,false);
        this.c.visible = t > 1 && t < 6.5; this.c.position.set(-21.8,2,-1.5); this.c.rotation.y = T*2;
        this.ln.visible = t < 7; this.ln.set(V3(DOCK_A,.6,0), V3(DOCK_B,.6,0)); this.ln2.visible = t > 5; this.ln2.set(V3(DOCK_A,.7,0), V3(B2.x,.7,B2.z));
        L[0].hide = false; L[0].t = t < 7 ? 'Old far end' : 'Lane redrawn'; L[0].p.set(t < 7 ? DOCK_B : B2.x, 4, t < 7 ? 0 : B2.z);
        Lt.g.rotation.y = t < 6.5 ? Math.PI/2 : Math.atan2(B2.x - DOCK_A, B2.z - 0); }}
  };
  const S = pickScene(s, defs, 'bell', 2); S.labels.push(hud); return S;
};

// ---------- bringing a Lith down ----------
W.SC.entry_lith_down = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:50, y0:-6, h:24, seed:85});
  lithShores(s);
  const Lt = rig('lith', 1, W.lithModel); s.add(Lt.g); Lt.g.rotation.y = Math.PI/2;
  const p1 = person(), p2 = person('#d04f4f'); s.add(p1, p2); const pk = itemModel('pickaxe',.05); s.add(pk);
  const hits = burst(s,'#d9d3a1'), dust = []; for (let i=0;i<24;i++) dust.push(bx(s,0,0,0,.4,.4,.4, i%3 ? C.es : C.es2));
  const hud = {t:'', hud:true};
  const HP = [[0,100],[3,100],[10,4],[10.4,0]];
  return {scene:s, cam:{fov:50}, labels:[hud,{t:'', p:V3(), hide:true}],
    film:{dur:30, steps:[
      [0,'A Lith has 100 health and an armoured hide. Only a pickaxe deals full damage; anything else does a fifth.'],
      [3,'It never fights back. Your friend, riding it, has a problem.'],
      [10.4,'Brought down mid-gap, it does not drop its riders into the void. It limps on to the nearer end first.'],
      [16,'There it crumbles, putting everyone ashore. It drops end stone, its variant’s blocks and a lot of XP for whoever brought it down.'],
      [21,'The lane is what lasts, not the Lith. Five in-game days later a new one grows on it.'],
      [24,'A regrown Lith starts at under a third of full size and reaches full size over a day.']],
      cam(t){ return {p:kf([[0,-10,12,24],[10,-4,14,26],[16,-18,10,20],[21,-24,14,28],[30,-24,10,22]],t), t:kf([[0,-4,0,0],[10,-2,0,0],[16,-16,0,0],[21,-14,0,0],[30,-18,0,0]],t)}; }},
    update(T,dt,L){ const t = this.ft, hp = kv(HP, t);
      const x = t < 10.4 ? kv([[0,-14],[10.4,-4]], t) : kv([[10.4,-4],[15.5,DOCK_A]], t);
      const dead = t > 16 && t < 21, grow = t > 21 ? Math.min(1, .3 + Math.max(0,(t-23))*.7/6) : 1;
      Lt.g.visible = !(dead && t > 19); Lt.g.position.set(x, LITH_Y + Math.sin(T*.8)*.08 - (t > 10.4 && t < 16 ? .5 : 0), 0); Lt.g.scale.setScalar(t > 21 ? grow : 1);
      Lt.pose(t > 16 && t < 21 ? 'crumble' : t > 21 ? 'breathe' : 'drift', t > 16 && t < 21 ? t - 16 : T);
      if (t > 21) Lt.g.position.x = DOCK_A;
      p1.position.set(x - .8, 1.3, 0); if (t > 16) p1.position.set(-25, .5, -1); p1.rotation.y = Math.PI/2; p1.visible = t < 21;
      p2.position.copy(t < 11 ? V3(x+1.2,1.3,.9) : t < 16 ? V3(x+1.2,1.3,.9) : V3(-25,.5,1.5)); p2.rotation.y = -Math.PI/2; p2.visible = t < 21;
      pk.visible = t > 3 && t < 10.4; pk.position.copy(p2.position).add(V3(-.4,1.3,.3)); pk.rotation.z = Math.sin(T*10)*.8;
      showBurst(hits, V3(x,1,0), ((t-3) % 1)/.5);
      dust.forEach((m,i) => { const u = t - 16 - (i%6)*.1; m.visible = u > 0 && u < 3.5; m.position.set(DOCK_A + Math.cos(i)*2.5*(1+u*.3), -.5 - u*u*.6 + (i%4)*.3, Math.sin(i*1.7)*2.5); });
      hud.t = t < 16 ? `Lith  ${'▰'.repeat(Math.round(hp/10))}${'▱'.repeat(10-Math.round(hp/10))}  ${Math.round(hp)} / 100` + (t > 10.4 ? ' · limping to the nearer end' : ' · pickaxe: full damage') : t < 21 ? 'The Lith crumbles · riders put ashore' : `The lane regrows · day ${Math.min(5, Math.floor((t-21)*2.5))} of 5 · size ${Math.round(grow*100)}%`;
      L[1].hide = !(t > 21); L[1].t = 'New Lith, growing'; L[1].p.set(DOCK_A, 4, 0); }};
};

// ---------- eight Liths, one model ----------
W.SC.entry_lith_variants = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:20, y0:-6, h:16, seed:86});
  tearsSea(s, -4, 120, 8);
  const Lt = rig('lith', 1, W.lithModel); s.add(Lt.g);
  const VARS = ['bare','grove','shelf','pooled','kelp','carved','ruin','pocked'];
  const info = {bare:['Bare','Plain pitted end stone, the common one'],grove:['Grove','A crown of small chorus: lanes ending in Chorus Groves or Margins'],shelf:['Shelf','Studded with crystal shards: Crystal Shelf lanes'],pooled:['Pooled','A shallow hollow of crying obsidian, wet with tears: Kelp Forest edges'],kelp:['Kelp','Void Tendrils trailing from its underside: the Void Kelp Forest'],carved:['Carved','Worn First carvings on its flanks: First Margin lanes'],ruin:['Ruin','A broken purpur fragment, half a city wall: the Wastes, now and then'],pocked:['Pocked','Craters, obsidian scars and sheared edges: the deep Wastes']};
  const defs = {}; VARS.forEach(v => defs[v] = {name:info[v][0], cam:{t:V3(0,0,0), d:16, el:.35}, build(){},
    upd(t,T,L){ VARS.forEach(w => { if (w !== 'bare') Lt.show('var_' + w, w === v); }); Lt.g.rotation.y = T*.25; Lt.pose('breathe', T); L[0].hide = false; L[0].t = info[v][1]; L[0].p.set(0,5.5,0); }});
  return pickScene(s, defs, 'grove', 1);
};

// ---------- riding a Void Drifter ----------
W.SC.entry_drifter_ride = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:60, y0:-6, h:26, seed:87});
  tearsSea(s, -6, 300, 16);
  const vb = new VB(); island(vb,-40,0,0,9,C.es,5); island(vb,52,2,8,10,(x,z,n)=>n>.9?C.chorus:C.es,6); vb.build(s);
  const D = rig('void-drifter', 3, W.drifterModel); s.add(D.g); const sm = rig('void-drifter', 1, W.drifterModel); s.add(sm.g);
  const pl = person(); s.add(pl); const stick = itemModel('chorus',.04); s.add(stick);
  const sp1 = burst(s,'#8b6fd8'), sp2 = burst(s,'#8b6fd8'), sp3 = burst(s,'#8b6fd8'); const hud = {t:'', hud:true};
  // Drifter path: x, y, z over film time. The leap leaves the tears at 21 and comes down over land at 24.6.
  const DP = [[0,-26,-6.2,4],[4,-26,-6.2,4],[6,-29,-6.2,0],[11,-12,-6.2,-2],[15,4,-6.2,2],[18,18,-6.2,4],[21,30,-6.2,5]];
  const leap = t => { const u = (t-21)/3.6; return V3(30 + u*21, -6.2 + Math.sin(u*Math.PI)*13 + u*8.6 - (u > 1 ? 0 : 0), 5 + u*2); };
  return {scene:s, cam:{fov:50}, labels:[hud,{t:'', p:V3(), hide:true},{t:'Small Drifter: too small to ride', p:V3(), hide:true}],
    film:{dur:34, steps:[
      [0,'About two in five wild Drifters are the large kind. Jade says which: big enough to ride, or too small.'],
      [3,'Mount one. There is no saddle: a large Drifter can always be steered.'],
      [6,'Ride it like a horse. It turns toward where you look, a little slower than a horse: about 8.5 blocks a second.'],
      [11,'Sprint and it goes 1.6 times as fast, over 13 blocks a second. A Chorus Fruit on a Stick gives it a burst.'],
      [15,'It floats like a boat and never dives. Riding it, the tears never carry you off to the Overworld.'],
      [18,'Near a shore, hold jump. The bar charges like a horse’s: a tap is 40% of a leap, a full charge all of it.'],
      [21,'A full leap breaches: about 110 blocks up from the low sea, and the speed it had is kept the whole way. The harder the charge, the deeper its call.'],
      [24.6,'Coming down over solid ground, it throws you ashore with slow falling, then hops back to where it took off.'],
      [29,'Over tears it lands on its float line, not through it, and skims on above its top speed before it slows. You ride on.']],
      cam(t){ if (t < 21) { const p = kf(DP, t); return {p:V3(p.x-16, 6, p.z+18), t:V3(p.x+4, -5, p.z)}; } return {p:kf([[21,20,10,30],[25,34,14,34],[34,44,12,30]],t), t:kf([[21,36,0,5],[25,46,2,6],[34,48,2,6]],t)}; }},
    update(T,dt,L){ const t = this.ft;
      let p = t < 21 ? kf(DP, t) : t < 24.6 ? leap(t) : kf([[24.6,51,2.4,7],[26,40,-6.2,6],[34,36,-6.2,6]], t);
      D.g.position.copy(p); const q = t < 21 ? kf(DP, t+.2) : t < 24.6 ? leap(t+.05) : V3(p.x - 1, p.y, p.z); face(D.g, p, q);
      D.g.rotation.x = t > 21 && t < 24.6 ? -(Math.cos((t-21)/3.6*Math.PI))*.5 : 0;
      D.pose(t > 11 && t < 13 ? 'boost' : t > 3 && t < 24.6 ? 'ridden' : 'drift', T);
      sm.g.position.set(-20 + Math.sin(T*.3)*3, -6.4, 9); sm.g.rotation.y = T*.3; sm.pose('drift', T);
      const fl = t > 24.6 ? kf([[24.6,51,4,7],[25.4,54,6,7.5],[27,56,2.5,8]], t) : null;
      if (t < 3) pl.position.copy(kf([[0,-33,.5,2],[2,-30,.5,3],[3,p.x,p.y+1.4,p.z]], t)); else if (fl) pl.position.copy(fl); else pl.position.copy(p).add(V3(0,1.4,0));
      pl.rotation.y = D.g.rotation.y; pl.userData.walk(T, t < 2 || (t > 25.4 && t < 27));
      stick.visible = t > 9.5 && t < 13; stick.position.copy(pl.position).add(V3(.4,1.6,.4)); stick.rotation.y = T*3;
      showBurst(sp1, V3(30,-5.6,5), (t-21)/.8); showBurst(sp3, V3(44,-5.6,6), (t-26)/.8);
      const ch = t > 18 && t < 21 ? Math.min(1,(t-18)/2.4) : 0;
      hud.t = t < 21 && t > 18 ? `Jump bar  ${'▮'.repeat(Math.round(ch*10))}${'▯'.repeat(10-Math.round(ch*10))}  ${Math.round((.4 + .6*ch)*100)}% of a full leap` : t > 21 && t < 24.6 ? `Leap · a full one clears ~110 blocks (drawn small)` : t > 24.6 && t < 28 ? 'Thrown ashore · slow falling 3 s' : t > 11 && t < 15 ? 'Sprinting · ×1.6' : t > 3 ? 'Riding · about 8.5 blocks a second' : 'A large Void Drifter';
      L[1].hide = t > 24.6 && t < 30 ? false : true; L[1].t = 'The Drifter arcs back to its take-off point'; L[1].p.copy(p).add(V3(0,4,0));
      L[2].hide = t > 6; L[2].p.copy(sm.g.position).add(V3(0,2.4,0)); }};
};

// ---------- the charged leap, worked out (buttons) ----------
W.SC.entry_leap = () => {
  const s = new TH.Scene(); lights(s,.78,.85); atmos(s,{R:80, y0:-2, h:60, seed:88});
  tearsSea(s, 0, 400, 18);
  // An island 40 blocks over the sea, from 44 blocks out to 120.
  const vb = new VB(); for (let x=44;x<=120;x++) for (let z=-6;z<=6;z++){ if (Math.hypot((x-82)*.2,z) > 8.5) continue; vb.add(x,40,z,C.es); const d = Math.round(3 + (8.5-Math.abs(z))*.6 + hn(x,z,2)*3); for (let k=1;k<=d;k++) vb.add(x,40-k,z,C.es2); } vb.build(s);
  for (let x=0;x<=120;x+=10) bx(s,x,.05,-3,.2,.05,1.4,'#c9b8ff',{glow:1});
  const D = rig('void-drifter', 3, W.drifterModel); s.add(D.g); const pl = person(); s.add(pl); D.g.scale.setScalar(2); pl.scale.setScalar(2);
  const arc = new TH.Line(new TH.BufferGeometry().setFromPoints(new Array(220).fill(0).map(() => V3())), new TH.LineBasicMaterial({color:'#c58cff'})); s.add(arc);
  const sp = burst(s,'#8b6fd8');
  const lab = {t:'', p:V3()}, hud = {t:'', hud:true};
  let pts = [], c = 1, cruise = false, t0 = 0, fig = null, land = false;
  // DrifterLeap: launch up 3.0 and forward 1.25 (times the charge), gravity 0.04, the push fades 2% a tick, the carried speed is kept.
  const calc = k => { cruise = k === 'c'; c = cruise ? 1 : +k; const ch = .4 + .6*c, carry = cruise ? .425 : 0; let up = 3*ch, fw = 1.25*ch + carry, x = 0, y = 0; pts = [V3(0,0,0)]; land = false;
    for (let i=0;i<400;i++){ up -= .04; fw = carry + (fw - carry)*.98; if (up < 0 && y + up <= 0) break; y += up; x += fw; pts.push(V3(x,y,0)); if (up < 0 && x >= 44 && x <= 120 && y <= 41.5){ land = true; break; } }
    const a = arc.geometry.attributes.position.array; for (let i=0;i<220;i++){ const q = pts[Math.min(pts.length-1, i)]; a[i*3] = q.x; a[i*3+1] = q.y + .5; a[i*3+2] = 0; } arc.geometry.attributes.position.needsUpdate = true; arc.geometry.computeBoundingSphere(); t0 = 0;
    if (fig) fig.querySelectorAll('[data-act=lp]').forEach(b => b.setAttribute('aria-pressed', b.dataset.k === String(k))); };
  calc(1);
  return {scene:s, cam:{target:V3(60,58,0), dist:300, el:.1, az:.25, min:40, max:420}, labels:[lab, hud],
    init(v){ fig = v.el.closest('figure'); calc(cruise ? 'c' : c); }, act(a,k){ if (a === 'lp') calc(k === 'c' ? 'c' : +k); },
    update(T,dt){ t0 += (dt || .02)*2; const n = pts.length, i = Math.min(n-1, Math.floor(t0*20)), q = pts[i];
      const peak = Math.max(...pts.map(p => p.y)), far = pts[n-1].x;
      D.g.position.set(q.x, q.y - .4, 0); D.g.rotation.y = Math.PI/2; D.g.rotation.x = i < n-1 ? -Math.atan2(pts[Math.min(n-1,i+1)].y - q.y, 1)*.5 : 0; D.pose('ridden', T);
      const thrown = land && i >= n-1; pl.position.copy(thrown ? V3(Math.min(far + 4 + (t0 - n/20)*6, far+10), 41, 0) : V3(q.x, q.y + 2.4, 0)); pl.rotation.y = Math.PI/2;
      showBurst(sp, V3(0,.5,0), t0/.8);
      lab.t = `${cruise ? 'Full bar, cruising' : 'Bar ' + Math.round(c*100) + '% · power ' + Math.round((.4+.6*c)*100) + '%'} · ${peak.toFixed(0)} high · ${far.toFixed(0)} along · ${(n/20).toFixed(1)} s` + (land ? ' · thrown ashore' : ' · back on the tears');
      lab.p.set(58, Math.max(peak + 8, 52), 0); hud.t = 'The tears at Y −40 · an island 40 above them, from 44 blocks out (shown 2× time)'; if (t0 > n/20 + 3) t0 = 0; }};
};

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
  for (let y=1;y<=6;y++) vb.add(-10,y,-3,'shelf_crystal'); vb.build(s);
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
W.SC.entry_phase = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:40, y0:20, h:20, seed:91});
  const pl = person(); s.add(pl); const pot = itemModel('potion-phase',.05); s.add(pot); const b1 = burst(s,'#4c3aa0'), b2 = burst(s,'#4c3aa0'); const mite = mitesModel(); mite.scale.setScalar(.8); s.add(mite);
  const ow = g => { const vb = new VB(); for (let x=-6;x<=6;x++) for (let z=-4;z<=4;z++){ vb.add(x,0,z,C.grass); vb.add(x,-1,z,C.dirt); } vb.build(g); };
  const drink = (t, T, from, to, tag) => { const p = t < 2.2 ? from : to; pl.position.copy(p); pl.visible = !(t > 2 && t < 2.6); pl.rotation.y = .5; pl.userData.walk(T,false); pl.scale.y = tag === 'sneak' && t < 2.2 ? .85 : 1;
    pot.visible = t > .6 && t < 2; pot.position.copy(from).add(V3(.4,1.7,.3)); pot.rotation.y = T; showBurst(b1, from.clone().add(V3(0,1,0)), (t-2)/.7); showBurst(b2, to.clone().add(V3(0,1,0)), (t-2.5)/.7); mite.visible = false; };
  const defs = {
    isl:{name:'Up, onto an island', cam:{t:V3(0,14,0), d:46, el:.2}, build(g){ ow(g); const vb = new VB(); island(vb,6,28,0,6,C.es,4); vb.build(g); this.l = line(g,'#ffffff'); },
      film:{dur:8, steps:[[0,'Drink a Potion of Dimensional Phase at Overworld (1,000, 1,000). No portal: you shift one dimension up.'],[2.5,'You arrive at (8,000, 8,000) in the End, on the nearest island surface within 64 blocks of that point.']], cam:t => ({p:V3(-20,22,36), t:V3(2,14,0)})},
      upd(t,T,L){ drink(t, T, V3(-2,.5,0), V3(6,29.5,0)); this.l.set(V3(-2,1,0), V3(-2,29,0)); L[0].hide = false; L[0].t = 'Overworld (1,000, 1,000)'; L[0].p.set(-2,3,0); L[1].hide = false; L[1].t = 'End (8,000, 8,000): an island within 64 blocks'; L[1].p.set(6,33,0); }},
    voidp:{name:'Up, over open void', cam:{t:V3(0,14,0), d:46, el:.2}, build(g){ ow(g); this.pf = []; for (let x=-1;x<=1;x++) for (let z=-1;z<=1;z++) this.pf.push(bx(g,x,27,z,1,1,1,C.obs)); this.sea = tearsSea(g, 20, 80, 6); },
      film:{dur:8, steps:[[0,'Same potion, but no island lies within 64 blocks of the mapped point.'],[2.5,'You arrive on an obsidian platform at Y 49, as vanilla does for the End. Bring a way off it.']], cam:t => ({p:V3(-18,30,30), t:V3(0,20,0)})},
      upd(t,T,L){ drink(t, T, V3(-2,.5,0), V3(0,27.5,0)); this.pf.forEach(m => m.visible = t > 2.4); L[0].hide = false; L[0].t = 'Obsidian platform at Y 49'; L[0].p.set(0,31,0); L[1].hide = false; L[1].t = 'The void-tear ocean below'; L[1].p.set(-10,21,8); }},
    down:{name:'Down, into the Nether', cam:{t:V3(0,-8,0), d:46, el:.2}, build(g){ ow(g); const vb = new VB(); for (let x=-6;x<=6;x++) for (let z=-4;z<=4;z++){ vb.add(x,-24,z,'netherrack'); vb.add(x,-14,z,'netherrack'); if (Math.abs(x) > 2) for (let y=-23;y<=-15;y++) if (hn(x,y,z) > .55) vb.add(x,y,z,'netherrack'); } vb.add(0,-24,0,'lava'); vb.build(g); },
      film:{dur:8, steps:[[0,'Drink while sneaking and you shift one dimension down: coordinates ÷ 8.'],[2.5,'In the Nether the landing scans down from Y 120 for two blocks of air over a solid floor; failing that, it carves a pocket.']], cam:t => ({p:V3(-18,0,32), t:V3(0,-10,0)})},
      upd(t,T,L){ drink(t, T, V3(-1,.5,0), V3(0,-23.5,0), 'sneak'); L[0].hide = false; L[0].t = 'Sneak and drink'; L[0].p.set(-1,3,0); L[1].hide = false; L[1].t = 'Nether (125, 125): two air over a floor'; L[1].p.set(0,-20,0); }},
    charged:{name:'Charged: Amethyst ×24', cam:{t:V3(30,14,0), d:80, el:.2}, build(g){ ow(g); const vb = new VB(); island(vb,72,28,0,6,C.es,5); island(vb,24,28,0,4,C.es,6); vb.build(g); },
      film:{dur:8, steps:[[0,'Brewed with Amethyst, the potion is triple-charged: ×24 instead of ×8. Sugar halves it (×4), Glowstone doubles it (×16).'],[2.5,'From (1,000, 1,000) you land at End (24,000, 24,000), three times as far out as the standard potion.']], cam:t => ({p:V3(10,36,70), t:V3(36,14,0)})},
      upd(t,T,L){ drink(t, T, V3(-2,.5,0), V3(72,29.5,0)); L[0].hide = false; L[0].t = 'Standard ×8 would land here'; L[0].p.set(24,32,0); L[1].hide = false; L[1].t = 'Amethyst ×24 lands here'; L[1].p.set(72,33,0); }},
    fizzle:{name:'Fizzle, and residue', cam:{t:V3(0,1,0), d:20, el:.3}, build(g){ const vb = new VB(); island(vb,0,0,0,6,C.es,7); vb.build(g); },
      film:{dur:8, steps:[[0,'Shifting up from the top of the hierarchy, or down from the bottom, fizzles. The potion is spent either way.'],[3.5,'And every jump can leave residue behind: sometimes an Endermite where you stood.'],[6,'Only the drinker moves. Splash, lingering and tipped-arrow Phase can never send anyone else.']], cam:t => ({p:V3(8,7,14), t:V3(0,1.5,0)})},
      upd(t,T,L){ pl.position.set(0,.5,0); pl.visible = true; pl.scale.y = 1; pl.rotation.y = .5; pot.visible = t > .6 && t < 2; pot.position.set(.4,2.2,.3); showBurst(b1, V3(0,1.5,0), (t-2)/.5); b2.visible = false; mite.visible = t > 3.5; mite.position.set(2,.6,1.5); mite.rotation.y = T; if (mite.userData.anim) mite.userData.anim(T);
        L[0].hide = false; L[0].t = t < 3.5 ? 'Nothing above the End: fizzle' : 'Endermite: residue of the jump'; L[0].p.set(t < 3.5 ? 0 : 2, 3.4, t < 3.5 ? 0 : 1.5); }}
  };
  return pickScene(s, defs, 'isl', 2);
};

// ---------- one gap, every way across (race) ----------
W.SC.entry_gap = () => {
  const s = new TH.Scene(); lights(s,.8,.85); atmos(s,{R:60, y0:-6, h:24, seed:92});
  tearsSea(s, -6, 260, 14);
  const GAP = 60, Z = [-12,-6,0,6,12];
  const vb = new VB(); for (let x=-12;x<=0;x++) for (let z=-15;z<=15;z++){ vb.add(x,0,z,C.es); vb.add(x,-1,z,C.es2); } for (let x=GAP;x<=GAP+12;x++) for (let z=-15;z<=15;z++){ vb.add(x,0,z,C.es); vb.add(x,-1,z,C.es2); } vb.build(s);
  const ga = gateHalf(s,-3,1.4,Z[3],Math.PI/2), gb = gateHalf(s,GAP+3,1.4,Z[3],-Math.PI/2); ga.lit(true); gb.lit(true);
  const D1 = rig('void-drifter', 3, W.drifterModel), D2 = rig('void-drifter', 3, W.drifterModel), Lt = rig('lith', 1, W.lithModel); s.add(D1.g, D2.g, Lt.g); Lt.g.rotation.y = Math.PI/2;
  const P = Z.map((z,i) => { const p = person(['#3d7fd0','#d04f4f','#3fa35a','#e0a030','#8a6e9a'][i]); s.add(p); return p; });
  const pearl = itemModel('pearl',.04), b = burst(s,'#8b6fd8'), b2 = burst(s,'#c58cff'); s.add(pearl);
  // A gap of 120 blocks (drawn at half scale). Game seconds per film second: 4.
  const R = [['Large Drifter, cruising', 120/8.5],['Large Drifter, sprinting', 120/13.6],['Lith, 2 blocks a second', 120/2 + 20],['Rift Gate pair: one pearl', 1],['Swimming it', 3]];
  const labs = R.map(() => ({t:'', p:V3()})), hud = {t:'', hud:true};
  return {scene:s, cam:{fov:50}, labels:[hud, ...labs],
    film:{dur:24, steps:[[0,'One 120-block gap of void tears between two islands, and every way across it at once. Time runs four times fast.'],[1,'A gate pair you already built: one pearl, and you’re there.'],[2,'Swimming it is not crossing it: the tears carry you to the Overworld at ÷ 8.'],[5,'A ridden Drifter sprinting: about 9 seconds. Cruising: about 14.'],[16,'The Lith: a minute at 2 blocks a second, plus up to 20 seconds docked at each end. Slow, but free, and it carries two.']],
      cam(t){ return {p:kf([[0,-24,30,40],[12,10,34,50],[24,40,30,46]],t), t:kf([[0,10,0,0],[12,30,0,0],[24,40,0,0]],t)}; }},
    update(T,dt,L){ const t = this.ft, gs = t*4;
      hud.t = `Game time ${clock(gs)}`;
      R.forEach(([n,secs],i) => { const z = Z[i]; let x, done = gs >= secs, y = .5;
        if (i < 2){ const u = Math.min(1, gs/secs); x = u*GAP; const D = i ? D2 : D1; D.g.position.set(x, -6.2, z); D.g.rotation.y = Math.PI/2; D.pose(done ? 'drift' : 'ridden', T); y = -4.8; if (done){ x = GAP + 2; y = .5; } }
        else if (i === 2){ const u = Math.max(0, Math.min(1, (gs-20)/(secs-20))); x = u*GAP; Lt.g.position.set(x + 2.5*(1-u) - 2.5*u + (u>0&&u<1?0:0), LITH_Y-.4, z); Lt.pose(u > 0 && u < 1 ? 'drift' : 'breathe', T); y = .9; if (done){ x = GAP + 2; y = .5; } else if (gs < 20) x = 1.5; }
        else if (i === 3){ x = gs > 1 ? GAP + 2 : -1; pearl.visible = t < .3; pearl.position.set(-1 + t*-6, 1.6, z); showBurst(b2, V3(GAP+3,1.5,z), (t-.3)/.6); }
        else { x = Math.min(4, gs*2); y = gs < 2 ? .5 : .5 - (gs-2)*4; showBurst(b, V3(3,-5.6,z), (t-.6)/.8); }
        const p = P[i]; p.position.set(x, y, z); p.rotation.y = Math.PI/2; p.visible = !(i === 4 && y < -6); p.userData.walk(T, i === 4 && gs < 2);
        labs[i].t = `${n}: ${i === 4 ? (gs > 3 ? 'off to the Overworld' : '…') : done ? clock(secs) + ' ✓' : clock(gs)}`; labs[i].p.set(i === 4 ? 3 : Math.max(x, 0), 4.5, z); }); }};
};
}
